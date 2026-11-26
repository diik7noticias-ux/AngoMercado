package com.example.data

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.Base64
import com.example.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.concurrent.TimeUnit

data class ReceiptAiResult(
    val duplicate: Boolean = false,
    val duplicateMessage: String = "",
    val isValidReceipt: Boolean = true,
    val aiAvailable: Boolean = false,
    val tamperRisk: String = ReceiptAiRisk.PENDING,
    val tamperReason: String = "",
    val amountDt: Long = 0L,
    val payerName: String = "",
    val txDateTime: String = "",
    val extractedOpRef: String = "",
    val bankChannel: String = "",
    val destinationMatches: Boolean = false,
    val txFingerprint: String = "",
    val dossierSummary: String = "",
)

interface AiReceiptAnalyzer {
    suspend fun analyzeReceipt(
        imageFile: File,
        fileSha256: String,
        planType: String,
        expectedExpress: String,
        expectedIban: String,
        expectedBeneficiary: String,
    ): ReceiptAiResult
}

/**
 * Fallback analyzer used when no cloud AI key is active or reachable.
 * Never fabricates OCR data or low-risk stamps; forwards the receipt cleanly
 * through Supabase SQL anti-reuse checks into the Admin verification queue.
 */
class PlaceholderAiReceiptAnalyzer(
    private val customSummary: String = "Dossiê registado via Supabase SQL; leitura automática de IA inativa — aguarda conferência manual do Administrador.",
) : AiReceiptAnalyzer {
    override suspend fun analyzeReceipt(
        imageFile: File,
        fileSha256: String,
        planType: String,
        expectedExpress: String,
        expectedIban: String,
        expectedBeneficiary: String,
    ): ReceiptAiResult = ReceiptAiResult(
        duplicate = false,
        isValidReceipt = true,
        aiAvailable = false,
        tamperRisk = ReceiptAiRisk.PENDING,
        dossierSummary = customSummary,
    )
}

/**
 * Automatic receipt OCR + authenticity analyzer powered by Gemini 2.5 Flash
 * using BuildConfig.GEMINI_API_KEY configured via the AI Studio Secrets panel.
 */
class GeminiReceiptAnalyzer(
    private val apiKeyProvider: () -> String = { BuildConfig.GEMINI_API_KEY },
) : AiReceiptAnalyzer {

    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(35, TimeUnit.SECONDS)
        .writeTimeout(25, TimeUnit.SECONDS)
        .build()

    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

    override suspend fun analyzeReceipt(
        imageFile: File,
        fileSha256: String,
        planType: String,
        expectedExpress: String,
        expectedIban: String,
        expectedBeneficiary: String,
    ): ReceiptAiResult = withContext(Dispatchers.IO) {
        val apiKey = apiKeyProvider().trim().trim('"', '\'')
        if (apiKey.isBlank() ||
            apiKey.equals("MY_GEMINI_API_KEY", ignoreCase = true) ||
            apiKey.contains("DEFAULT_VALUE", ignoreCase = true)
        ) {
            return@withContext PlaceholderAiReceiptAnalyzer(
                customSummary = "Chave GEMINI_API_KEY não configurada nos Secrets — aguarda conferência manual do Administrador.",
            ).analyzeReceipt(
                imageFile = imageFile,
                fileSha256 = fileSha256,
                planType = planType,
                expectedExpress = expectedExpress,
                expectedIban = expectedIban,
                expectedBeneficiary = expectedBeneficiary,
            )
        }

        if (!imageFile.exists() || imageFile.length() <= 0L) {
            return@withContext PlaceholderAiReceiptAnalyzer(
                customSummary = "Ficheiro de comprovativo ilegível — aguarda conferência manual.",
            ).analyzeReceipt(
                imageFile = imageFile,
                fileSha256 = fileSha256,
                planType = planType,
                expectedExpress = expectedExpress,
                expectedIban = expectedIban,
                expectedBeneficiary = expectedBeneficiary,
            )
        }

        runCatching {
            val base64Jpeg = encodeReceiptImageBase64(imageFile)
            val expectedGoal = when (planType) {
                SellerPlanType.MONTHLY -> "Plano Mensal (450 DT / 450 Kz)"
                SellerPlanType.WEEKLY -> "Plano Semanal (150 DT / 150 Kz)"
                SellerPlanType.DAILY -> "Plano Diário (50 DT / 50 Kz)"
                else -> "Carregamento de Carteira (mínimo 100 DT / 100 Kz, 1 DT = 1 Kwanza)"
            }

            val prompt = """
                És um auditor financeiro especializado em comprovativos bancários e carteiras digitais de Angola
                (Multicaixa Express, BAI Directo, BFA Net, Banco Atlântico, BIC, Millennium Atlântico, Sol, Unitel Money, Afrimoney).

                Analisa a imagem submetida para: $expectedGoal.
                Dados esperados do destinatário AngoMercado:
                - Express / Carteira: ${expectedExpress.ifBlank { "Não informado" }}
                - IBAN: ${expectedIban.ifBlank { "Não informado" }}
                - Titular: ${expectedBeneficiary.ifBlank { "Não informado" }}

                Responde EXCLUSIVAMENTE com um objeto JSON válido (sem markdown) com estas chaves exatas:
                {
                  "is_valid_receipt": true/false,
                  "amount_dt": número inteiro em Kwanzas/DT (ex: 1000, ou 0 se não legível),
                  "payer_name": "nome completo do pagador/ordenante ou vazio",
                  "tx_date_time": "data e hora da operação (ex: 24/11/2026 14:20) ou vazio",
                  "extracted_op_ref": "código/referência/Nº transação da operação ou vazio",
                  "bank_channel": "banco ou canal (ex: Multicaixa Express, BAI Directo, Unitel Money)",
                  "destination_matches": true/false (true se o IBAN, Express ou Titular do destinatário na imagem corresponder aos dados esperados),
                  "tamper_risk": "LOW" | "MEDIUM" | "HIGH",
                  "tamper_reason": "motivo de alerta caso haja risco de edição, corte suspeito, baixa nitidez ou divergência (vazio se tudo normal)",
                  "dossier_summary": "resumo objetivo em português (2 a 3 frases) para o Administrador com valor lido, ordenante, canal, validação de destino e parecer de autenticidade."
                }
            """.trimIndent()

            val requestJson = JSONObject().apply {
                put(
                    "contents",
                    JSONArray().put(
                        JSONObject().put(
                            "parts",
                            JSONArray()
                                .put(JSONObject().put("text", prompt))
                                .put(
                                    JSONObject().put(
                                        "inline_data",
                                        JSONObject()
                                            .put("mime_type", "image/jpeg")
                                            .put("data", base64Jpeg),
                                    ),
                                ),
                        ),
                    ),
                )
                put(
                    "generationConfig",
                    JSONObject()
                        .put("temperature", 0.1)
                        .put("response_mime_type", "application/json"),
                )
            }

            val req = Request.Builder()
                .url("https://generativelanguage.googleapis.com/v1beta/models/gemini-2.5-flash:generateContent?key=$apiKey")
                .post(requestJson.toString().toRequestBody(jsonMediaType))
                .build()

            val rawResponse = client.newCall(req).execute().use { resp ->
                val body = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) {
                    throw IllegalStateException("Gemini API HTTP ${resp.code}: ${body.take(180)}")
                }
                body
            }

            val modelText = extractCandidateTextFromGeminiResponse(rawResponse)
            ReceiptAiParser.parseGeminiReceiptJson(modelText)
        }.getOrElse { err ->
            ReceiptAiResult(
                duplicate = false,
                isValidReceipt = true,
                aiAvailable = false,
                tamperRisk = ReceiptAiRisk.PENDING,
                dossierSummary = "Leitura automática de IA indisponível (${err.message?.take(70) ?: "sem ligação"}) — encaminhado para conferência do Administrador.",
            )
        }
    }

    private fun encodeReceiptImageBase64(imageFile: File): String {
        val rawBytes = imageFile.readBytes()
        val decoded = BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size)
            ?: return Base64.encodeToString(rawBytes, Base64.NO_WRAP)

        val maxDim = 1280
        val scaled = if (decoded.width > maxDim || decoded.height > maxDim) {
            val ratio = minOf(maxDim.toFloat() / decoded.width, maxDim.toFloat() / decoded.height)
            val targetW = (decoded.width * ratio).toInt().coerceAtLeast(1)
            val targetH = (decoded.height * ratio).toInt().coerceAtLeast(1)
            Bitmap.createScaledBitmap(decoded, targetW, targetH, true).also {
                if (it !== decoded) decoded.recycle()
            }
        } else {
            decoded
        }

        val out = ByteArrayOutputStream()
        scaled.compress(Bitmap.CompressFormat.JPEG, 85, out)
        scaled.recycle()
        return Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
    }

    private fun extractCandidateTextFromGeminiResponse(rawBody: String): String {
        val root = JSONObject(rawBody)
        val candidates = root.optJSONArray("candidates") ?: return ""
        if (candidates.length() == 0) return ""
        val content = candidates.optJSONObject(0)?.optJSONObject("content") ?: return ""
        val parts = content.optJSONArray("parts") ?: return ""
        for (i in 0 until parts.length()) {
            val partText = parts.optJSONObject(i)?.optString("text").orEmpty()
            if (partText.isNotBlank()) return partText
        }
        return ""
    }
}

object ReceiptAiParser {
    fun buildReceiptFingerprint(amountDt: Long, txDateTime: String, payerName: String): String {
        if (amountDt <= 0L) return ""
        val cleanDate = txDateTime.filter { it.isLetterOrDigit() }
        val cleanPayer = payerName.lowercase().filter { it.isLetterOrDigit() }
        if (cleanDate.isBlank() || cleanPayer.isBlank()) return ""
        return "$amountDt|$cleanDate|$cleanPayer"
    }

    fun parseGeminiReceiptJson(rawText: String): ReceiptAiResult {
        val cleaned = stripMarkdownCodeFences(rawText)
        val startIdx = cleaned.indexOf('{')
        val endIdx = cleaned.lastIndexOf('}')
        if (startIdx < 0 || endIdx <= startIdx) {
            return ReceiptAiResult(
                isValidReceipt = true,
                aiAvailable = false,
                tamperRisk = ReceiptAiRisk.PENDING,
                dossierSummary = "A IA não devolveu JSON estruturado; aguarda conferência do Administrador.",
            )
        }
        val jsonBody = cleaned.substring(startIdx, endIdx + 1)
        val fields = parseFlatJsonObject(jsonBody)

        val isValid = fields["is_valid_receipt"]?.toBooleanStrictOrNull() ?: true
        val rawAmount = fields["amount_dt"].orEmpty()
            .replace(" ", "")
            .replace(".", "")
            .replace(",", "")
            .filter { it.isDigit() }
            .toLongOrNull() ?: 0L
        val payerName = fields["payer_name"].orEmpty().trim()
        val txDateTime = fields["tx_date_time"].orEmpty().trim()
        val extractedOpRef = fields["extracted_op_ref"].orEmpty().trim().uppercase()
        val bankChannel = fields["bank_channel"].orEmpty().trim()
        val destinationMatches = fields["destination_matches"]?.toBooleanStrictOrNull() ?: false
        val riskRaw = fields["tamper_risk"].orEmpty().trim().uppercase()
        val risk = when (riskRaw) {
            ReceiptAiRisk.LOW, ReceiptAiRisk.MEDIUM, ReceiptAiRisk.HIGH -> riskRaw
            else -> ReceiptAiRisk.MEDIUM
        }
        val tamperReason = fields["tamper_reason"].orEmpty().trim()
        val dossierSummary = fields["dossier_summary"].orEmpty().trim().ifBlank {
            buildFallbackSummary(
                amountDt = rawAmount,
                payerName = payerName,
                bankChannel = bankChannel,
                destinationMatches = destinationMatches,
                risk = risk,
            )
        }

        return ReceiptAiResult(
            duplicate = false,
            isValidReceipt = isValid,
            aiAvailable = true,
            tamperRisk = risk,
            tamperReason = tamperReason,
            amountDt = rawAmount,
            payerName = payerName,
            txDateTime = txDateTime,
            extractedOpRef = extractedOpRef,
            bankChannel = bankChannel,
            destinationMatches = destinationMatches,
            txFingerprint = buildReceiptFingerprint(rawAmount, txDateTime, payerName),
            dossierSummary = dossierSummary,
        )
    }

    private fun buildFallbackSummary(
        amountDt: Long,
        payerName: String,
        bankChannel: String,
        destinationMatches: Boolean,
        risk: String,
    ): String {
        val valStr = if (amountDt > 0L) "$amountDt DT" else "valor não lido"
        val payerStr = payerName.ifBlank { "pagador não identificado" }
        val channelStr = bankChannel.ifBlank { "canal bancário" }
        val destStr = if (destinationMatches) "destino confere com a conta AngoMercado" else "confirmar conta de destino"
        return "Leitura automática ($channelStr): $valStr por $payerStr; $destStr (risco $risk)."
    }

    private fun stripMarkdownCodeFences(raw: String): String {
        var s = raw.trim()
        if (s.startsWith("```")) {
            val firstNewline = s.indexOf('\n')
            if (firstNewline >= 0) s = s.substring(firstNewline + 1)
            if (s.endsWith("```")) s = s.dropLast(3)
        }
        return s.trim()
    }

    private fun parseFlatJsonObject(json: String): Map<String, String> {
        val result = linkedMapOf<String, String>()
        var i = 0
        val n = json.length

        fun skipWs() {
            while (i < n && (json[i].isWhitespace() || json[i] == ',')) i++
        }

        fun readQuotedString(): String {
            if (i >= n || json[i] != '"') return ""
            i++ // skip opening quote
            val sb = StringBuilder()
            while (i < n) {
                val c = json[i++]
                if (c == '\\' && i < n) {
                    val esc = json[i++]
                    when (esc) {
                        'n' -> sb.append('\n')
                        'r' -> sb.append('\r')
                        't' -> sb.append('\t')
                        '"', '\\', '/' -> sb.append(esc)
                        else -> sb.append(esc)
                    }
                } else if (c == '"') {
                    break
                } else {
                    sb.append(c)
                }
            }
            return sb.toString()
        }

        fun readPrimitive(): String {
            val start = i
            while (i < n && json[i] != ',' && json[i] != '}' && !json[i].isWhitespace()) {
                i++
            }
            return json.substring(start, i).trim()
        }

        if (i < n && json[i] == '{') i++
        while (i < n) {
            skipWs()
            if (i >= n || json[i] == '}') break
            if (json[i] != '"') {
                i++
                continue
            }
            val key = readQuotedString()
            while (i < n && json[i] != ':') i++
            if (i < n && json[i] == ':') i++
            while (i < n && json[i].isWhitespace()) i++
            if (i >= n) break
            val value = when (json[i]) {
                '"' -> readQuotedString()
                '{' -> {
                    var depth = 0
                    val start = i
                    while (i < n) {
                        if (json[i] == '{') depth++
                        else if (json[i] == '}') {
                            depth--
                            if (depth == 0) {
                                i++
                                break
                            }
                        }
                        i++
                    }
                    json.substring(start, i)
                }
                else -> readPrimitive()
            }
            if (key.isNotBlank()) {
                result[key] = if (value == "null") "" else value
            }
        }
        return result
    }
}
