package com.example

import com.example.data.AccountType
import com.example.data.ChatIdentityHelper
import com.example.data.MessageDeliveryStatus
import com.example.ui.components.SmartMediaType
import com.example.ui.components.detectSmartMediaType
import com.example.util.ChatAttachment
import com.example.util.ChatAttachmentCodec
import com.example.util.FilebinUploadHelper
import com.example.util.InputSanitizer
import com.example.util.PublishAttachmentCodec
import com.example.util.PublishFileAttachment
import com.example.util.ShareHelper
import okhttp3.Interceptor
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import okio.Buffer
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File
import java.io.FileOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class FilebinAndChatMediaTest {

    @Test
    fun `isDangerousFile blocks exe apk and bat extensions and dangerous mimes`() {
        assertTrue(FilebinUploadHelper.isDangerousFile("malware.exe"))
        assertTrue(FilebinUploadHelper.isDangerousFile("AppRelease.APK"))
        assertTrue(FilebinUploadHelper.isDangerousFile("script.BaT"))
        assertTrue(
            FilebinUploadHelper.isDangerousFile(
                "arquivo_sem_extensao",
                "application/vnd.android.package-archive",
            ),
        )

        assertFalse(FilebinUploadHelper.isDangerousFile("contrato.pdf", "application/pdf"))
        assertFalse(FilebinUploadHelper.isDangerousFile("proposta.docx"))
        assertFalse(FilebinUploadHelper.isDangerousFile("nota_voz.m4a", "audio/mp4"))
        assertFalse(FilebinUploadHelper.isDangerousFile("foto.jpg", "image/jpeg"))
    }

    @Test
    fun `parseAndValidateFilebinResponse builds final URL from server bin id and file filename`() {
        val serverJson = """
            {
              "bin": {
                "id": "server-bin-9942",
                "files": 1
              },
              "file": {
                "filename": "contrato_final.pdf",
                "bytes": 24576
              }
            }
        """.trimIndent()

        val result = FilebinUploadHelper.parseAndValidateFilebinResponse(
            responseBody = serverJson,
            expectedFileSize = 24576L,
        )

        assertTrue(result.isSuccess)
        assertEquals(
            "https://filebin.net/server-bin-9942/contrato_final.pdf",
            result.getOrNull(),
        )
    }

    @Test
    fun `parseAndValidateFilebinResponse rejects zero bytes or size mismatch`() {
        val zeroBytesJson = """
            {
              "bin": { "id": "bin-1" },
              "file": { "filename": "vazio.pdf", "bytes": 0 }
            }
        """.trimIndent()
        assertTrue(
            FilebinUploadHelper.parseAndValidateFilebinResponse(zeroBytesJson, 1024L).isFailure,
        )

        val mismatchJson = """
            {
              "bin": { "id": "bin-1" },
              "file": { "filename": "parcial.pdf", "bytes": 512 }
            }
        """.trimIndent()
        assertTrue(
            FilebinUploadHelper.parseAndValidateFilebinResponse(mismatchJson, 1024L).isFailure,
        )
    }

    @Test
    fun `chunkedProgressRequestBody streams exact bytes in 8KB chunks and reports progress`() {
        val tempFile = File.createTempFile("chunk_test_", ".bin")
        try {
            val payload = ByteArray(25 * 1024) { idx -> (idx % 251).toByte() } // > 3 chunks de 8KB
            tempFile.writeBytes(payload)

            val reportedProgress = mutableListOf<Float>()
            val body = FilebinUploadHelper.ChunkedProgressRequestBody(
                file = tempFile,
                contentTypeMedia = "application/octet-stream".toMediaTypeOrNull(),
                onProgress = { reportedProgress.add(it) },
            )

            val sink = Buffer()
            body.writeTo(sink)

            assertArrayEquals(payload, sink.readByteArray())
            assertTrue("Deve emitir múltiplos updates de 8KB", reportedProgress.size >= 4)
            assertEquals(1.0f, reportedProgress.last(), 0.0001f)
        } finally {
            tempFile.delete()
        }
    }

    @Test
    fun `chatAttachmentCodec round trips audio and file payloads safely under InputSanitizer`() {
        val audioPayload = ChatAttachmentCodec.encodeAudio(
            url = "https://filebin.net/konexao_123/audio.m4a",
            durationSec = 17,
            sizeBytes = 64_200L,
            fileName = "audio_17s.m4a",
        )
        assertEquals(audioPayload, InputSanitizer.requireSafeText(audioPayload, "Mensagem", 600))
        val decodedAudio = ChatAttachmentCodec.decode(audioPayload) as? ChatAttachment.Audio
        assertEquals("https://filebin.net/konexao_123/audio.m4a", decodedAudio?.url)
        assertEquals(17, decodedAudio?.durationSec)
        assertEquals(64_200L, decodedAudio?.sizeBytes)
        assertEquals("🎤 Áudio (0:17)", ChatAttachmentCodec.friendlyPreviewText(audioPayload))

        val filePayload = ChatAttachmentCodec.encodeFile(
            url = "https://filebin.net/bin_x/fatura.pdf",
            fileName = "fatura_angola.pdf",
            mimeType = "application/pdf",
            sizeBytes = 128_500L,
        )
        assertEquals(filePayload, InputSanitizer.requireSafeText(filePayload, "Mensagem", 600))
        val decodedFile = ChatAttachmentCodec.decode(filePayload) as? ChatAttachment.FileItem
        assertEquals("https://filebin.net/bin_x/fatura.pdf", decodedFile?.url)
        assertEquals("fatura_angola.pdf", decodedFile?.fileName)
        assertEquals("application/pdf", decodedFile?.mimeType)
        assertEquals("📎 fatura_angola.pdf", ChatAttachmentCodec.friendlyPreviewText(filePayload))
    }

    @Test
    fun `containsDangerousZipContent blocks zip with hidden apk or exe but allows safe zip`() {
        val dangerousZip = File.createTempFile("bad_", ".zip")
        val safeZip = File.createTempFile("good_", ".zip")
        try {
            ZipOutputStream(FileOutputStream(dangerousZip)).use { zos ->
                zos.putNextEntry(ZipEntry("documentos/fatura.pdf"))
                zos.write("%PDF-1.4".toByteArray())
                zos.closeEntry()
                zos.putNextEntry(ZipEntry("extras/app_falso.apk"))
                zos.write(byteArrayOf(0x50, 0x4B))
                zos.closeEntry()
            }
            ZipOutputStream(FileOutputStream(safeZip)).use { zos ->
                zos.putNextEntry(ZipEntry("contrato.pdf"))
                zos.write("%PDF-1.7".toByteArray())
                zos.closeEntry()
            }

            assertTrue(FilebinUploadHelper.containsDangerousZipContent(dangerousZip, "pacote.zip"))
            assertFalse(FilebinUploadHelper.containsDangerousZipContent(safeZip, "contrato.zip"))
        } finally {
            dangerousZip.delete()
            safeZip.delete()
        }
    }

    @Test
    fun `isHtmlInterstitialFile catches HTML warning pages disguised as documents`() {
        val htmlFakePdf = File.createTempFile("interstitial_", ".pdf")
        val validPdf = File.createTempFile("real_", ".pdf")
        try {
            htmlFakePdf.writeText("<!DOCTYPE html><html><head><title>Filebin</title></head><body>Aviso</body></html>")
            validPdf.writeText("%PDF-1.7\n1 0 obj\n<< /Type /Catalog >>\nendobj")

            assertTrue(FilebinUploadHelper.isHtmlInterstitialFile(htmlFakePdf, "fatura.pdf"))
            assertFalse(FilebinUploadHelper.isHtmlInterstitialFile(validPdf, "fatura.pdf"))
            assertFalse(FilebinUploadHelper.isHtmlInterstitialFile(htmlFakePdf, "pagina.html"))
        } finally {
            htmlFakePdf.delete()
            validPdf.delete()
        }
    }

    @Test
    fun `buildSymmetricConversationId is order-independent and normalizes Angola phones`() {
        val convFromUser1 = ChatIdentityHelper.buildSymmetricConversationId(
            myDeviceId = "dev_alpha",
            myPhone = "+244 923 456 789",
            myName = "Maria",
            peerId = "dev_beta",
            peerPhone = "912000111",
            peerName = "Loja Zaire",
        )
        val convFromUser2 = ChatIdentityHelper.buildSymmetricConversationId(
            myDeviceId = "dev_beta",
            myPhone = "912000111",
            myName = "Loja Zaire",
            peerId = "dev_alpha",
            peerPhone = "923456789",
            peerName = "Maria",
        )
        assertEquals(convFromUser1, convFromUser2)
        assertTrue(convFromUser1.startsWith("chat_v2_"))

        val phoneOnlyA = ChatIdentityHelper.buildSymmetricConversationId(
            myDeviceId = "",
            myPhone = "+244 923 456 789",
            myName = "Ana",
            peerId = "",
            peerPhone = "911222333",
            peerName = "Loja",
        )
        val phoneOnlyB = ChatIdentityHelper.buildSymmetricConversationId(
            myDeviceId = "",
            myPhone = "911 222 333",
            myName = "Loja",
            peerId = "",
            peerPhone = "923456789",
            peerName = "Ana",
        )
        assertEquals(phoneOnlyA, phoneOnlyB)
    }

    @Test
    fun `chatIdentityHelper distinguishes commercial vs person accounts and delivery status ranks`() {
        assertTrue(ChatIdentityHelper.isCommercialAccount(AccountType.STORE, ""))
        assertTrue(ChatIdentityHelper.isCommercialAccount(AccountType.PERSON, "Empresa Verificada"))
        assertTrue(ChatIdentityHelper.isCommercialAccount(AccountType.PERSON, "Loja Oficial"))
        assertFalse(ChatIdentityHelper.isCommercialAccount(AccountType.PERSON, "Verificado"))

        assertEquals(MessageDeliveryStatus.SENT, MessageDeliveryStatus.maxOfStatus(MessageDeliveryStatus.SENDING, MessageDeliveryStatus.SENT))
        assertEquals(MessageDeliveryStatus.DELIVERED, MessageDeliveryStatus.maxOfStatus(MessageDeliveryStatus.SENT, MessageDeliveryStatus.DELIVERED))
        assertEquals(MessageDeliveryStatus.READ, MessageDeliveryStatus.maxOfStatus(MessageDeliveryStatus.READ, MessageDeliveryStatus.DELIVERED))
    }

    @Test
    fun `publishAttachmentCodec composes extracts legacy and structured links safely`() {
        val videoAttachment = PublishFileAttachment(
            kind = "VIDEO",
            fileName = "AQOojbdKiNRuRv8zdKhZ0xAOv7ys_Mfw.mp4",
            mimeType = "video/mp4",
            sizeBytes = 6_815_744L,
            url = "https://filebin.net/konexao_1796939350675/1796939350580_AQOoj.mp4",
        )
        val composedOnlyAttachment = PublishAttachmentCodec.composeDescription("", listOf(videoAttachment))
        val sanitizedOnlyAttachment = InputSanitizer.sanitizeText(composedOnlyAttachment, 2400, allowNewlines = false)
        val extractedOnly = PublishAttachmentCodec.extract(sanitizedOnlyAttachment)
        assertEquals("", extractedOnly.cleanText)
        assertEquals(1, extractedOnly.attachments.size)
        assertEquals(videoAttachment.url, extractedOnly.attachments.first().url)
        assertEquals("VIDEO", extractedOnly.attachments.first().kind)
        assertEquals("", PublishAttachmentCodec.cleanTitleIfAutoAttachment("🎬 Vídeo: AQOojbdKiNRu", extractedOnly))
        assertEquals("🎬 ${videoAttachment.fileName}", PublishAttachmentCodec.friendlyPreviewText(sanitizedOnlyAttachment))

        val composedWithCaption = PublishAttachmentCodec.composeDescription(
            "Vejam este vídeo importante https://konexao.ao",
            listOf(videoAttachment),
        )
        val sanitizedWithCaption = InputSanitizer.sanitizeText(composedWithCaption, 2400, allowNewlines = false)
        val extractedWithCaption = PublishAttachmentCodec.extract(sanitizedWithCaption)
        assertEquals("Vejam este vídeo importante https://konexao.ao", extractedWithCaption.cleanText)
        assertEquals(1, extractedWithCaption.attachments.size)
        assertEquals("Vejam este vídeo importante https://konexao.ao", PublishAttachmentCodec.friendlyPreviewText(sanitizedWithCaption))

        val legacyDescription = "🎬 Vídeo: aula_angola.mp4 (6.5 MB) — https://filebin.net/konexao_1/aula_angola.mp4"
        val extractedLegacy = PublishAttachmentCodec.extract(legacyDescription)
        assertEquals("", extractedLegacy.cleanText)
        assertEquals(1, extractedLegacy.attachments.size)
        assertEquals("aula_angola.mp4", extractedLegacy.attachments.first().fileName)
        assertEquals("6.5 MB", extractedLegacy.attachments.first().sizeLabel)
        assertEquals("https://filebin.net/konexao_1/aula_angola.mp4", extractedLegacy.attachments.first().url)
    }

    @Test
    fun `detectSmartMediaType classifies video audio document and photo accurately`() {
        assertEquals(SmartMediaType.VIDEO, detectSmartMediaType("clip_luanda.mp4"))
        assertEquals(SmartMediaType.VIDEO, detectSmartMediaType("video_sem_ext", "video/mp4"))
        assertEquals(SmartMediaType.AUDIO, detectSmartMediaType("voz.m4a"))
        assertEquals(SmartMediaType.AUDIO, detectSmartMediaType("musica.mp3", "audio/mpeg"))
        assertEquals(SmartMediaType.DOCUMENT, detectSmartMediaType("contrato.pdf"))
        assertEquals(SmartMediaType.DOCUMENT, detectSmartMediaType("proposta.docx"))
        assertEquals(SmartMediaType.DOCUMENT, detectSmartMediaType("ficheiros.zip"))
        assertEquals(SmartMediaType.PHOTO, detectSmartMediaType("capa.jpg", "image/jpeg"))
    }

    @Test
    fun `publishAttachmentCodec preserves video thumbnailUrl round-trip`() {
        val videoWithThumb = PublishFileAttachment(
            kind = "VIDEO",
            fileName = "demo_konexao.mp4",
            mimeType = "video/mp4",
            sizeBytes = 4_200_000L,
            url = "https://filebin.net/konexao_123/demo_konexao.mp4",
            thumbnailUrl = "https://filebin.net/konexao_123/thumb_demo.jpg",
        )
        val encoded = PublishAttachmentCodec.composeDescription("Vídeo com capa", listOf(videoWithThumb))
        val sanitized = InputSanitizer.sanitizeText(encoded, 2400, allowNewlines = false)
        val extracted = PublishAttachmentCodec.extract(sanitized)

        assertEquals("Vídeo com capa", extracted.cleanText)
        assertEquals(1, extracted.attachments.size)
        assertEquals("https://filebin.net/konexao_123/thumb_demo.jpg", extracted.attachments.first().thumbnailUrl)
    }

    @Test
    fun `shareHelper buildPostShareUrl uses invite code and Konexao fallback`() {
        assertEquals(
            "https://bit.ly/KonexaoOficial?ref=KNX7788&post=post_42",
            ShareHelper.buildPostShareUrl(" knx7788 ", "post_42"),
        )
        assertEquals(
            "https://bit.ly/KonexaoOficial?ref=KONEXAO&post=prod_9",
            ShareHelper.buildPostShareUrl("   ", "prod_9"),
        )
    }

    @Test
    fun `filebinUploadHelper validation errors never expose external hostnames to user`() {
        val badJson = FilebinUploadHelper.parseAndValidateFilebinResponse("{", 1024L)
        assertTrue(badJson.isFailure)
        val errMsg = badJson.exceptionOrNull()?.message.orEmpty()
        assertFalse("Mensagem de erro não pode mencionar Filebin: $errMsg", errMsg.contains("filebin", ignoreCase = true))
        assertTrue(errMsg.contains("Konexão", ignoreCase = true))

        val scrubbed = FilebinUploadHelper.sanitizeServerErrorText(
            "Timeout connecting to https://pomf2.lain.la/upload.php via filebin.net and temp.sh",
        )
        assertFalse(scrubbed.contains("filebin", ignoreCase = true))
        assertFalse(scrubbed.contains("pomf2", ignoreCase = true))
        assertFalse(scrubbed.contains("lain.la", ignoreCase = true))
        assertFalse(scrubbed.contains("temp.sh", ignoreCase = true))
        assertFalse(scrubbed.contains("https://", ignoreCase = true))
        assertTrue(scrubbed.contains("Konexão"))
    }

    @Test
    fun `parseAndValidatePomf2Response and parseAndValidateTempShResponse validate payloads safely`() {
        val pomfJson = """{"success":true,"files":[{"hash":"abc","name":"nota.pdf","url":"https:\/\/pomf2.lain.la\/f\/nota123.pdf","size":2048}]}"""
        val pomfOk = FilebinUploadHelper.parseAndValidatePomf2Response(pomfJson, 2048L)
        assertTrue(pomfOk.isSuccess)
        assertEquals("https://pomf2.lain.la/f/nota123.pdf", pomfOk.getOrNull())

        val pomfMismatch = FilebinUploadHelper.parseAndValidatePomf2Response(pomfJson, 4096L)
        assertTrue(pomfMismatch.isFailure)
        assertFalse(pomfMismatch.exceptionOrNull()?.message.orEmpty().contains("pomf", ignoreCase = true))

        val pomfFailed = FilebinUploadHelper.parseAndValidatePomf2Response("""{"success":false}""", 2048L)
        assertTrue(pomfFailed.isFailure)

        val tempOk = FilebinUploadHelper.parseAndValidateTempShResponse("https://temp.sh/AbCdE/nota.pdf\n")
        assertTrue(tempOk.isSuccess)
        assertEquals("https://temp.sh/AbCdE/nota.pdf", tempOk.getOrNull())

        val tempHtml = FilebinUploadHelper.parseAndValidateTempShResponse("<!DOCTYPE html><html></html>")
        assertTrue(tempHtml.isFailure)
        assertFalse(tempHtml.exceptionOrNull()?.message.orEmpty().contains("temp.sh", ignoreCase = true))
    }

    @Test
    fun `uploadWithCascadeSync falls back silently from filebin 507 to pomf2 and tempSh`() {
        val tempFile = File.createTempFile("cascade_test_", ".pdf")
        try {
            tempFile.writeText("PDF_CONTENT_1234567890")
            val size = tempFile.length()

            // Cenário 1: Servidor principal devolve HTTP 507 -> Fallback 1 responde com sucesso
            val attemptedHosts1 = mutableListOf<String>()
            val clientFallback1 = OkHttpClient.Builder()
                .addInterceptor(
                    Interceptor { chain ->
                        val req = chain.request()
                        attemptedHosts1 += req.url.host
                        when (req.url.host) {
                            "filebin.net" -> Response.Builder()
                                .request(req)
                                .protocol(Protocol.HTTP_1_1)
                                .code(507)
                                .message("Insufficient Storage")
                                .body("Insufficient storage".toResponseBody("text/plain".toMediaType()))
                                .build()
                            "pomf2.lain.la" -> Response.Builder()
                                .request(req)
                                .protocol(Protocol.HTTP_1_1)
                                .code(200)
                                .message("OK")
                                .body("""{"success":true,"files":[{"name":"f.pdf","url":"https://pomf2.lain.la/f/ok99.pdf","size":$size}]}""".toResponseBody("application/json".toMediaType()))
                                .build()
                            else -> error("Unexpected host ${req.url.host}")
                        }
                    },
                )
                .build()

            val res1 = FilebinUploadHelper.uploadWithCascadeSync(
                file = tempFile,
                mimeType = "application/pdf",
                client = clientFallback1,
            )
            assertTrue(res1.isSuccess)
            assertEquals("https://pomf2.lain.la/f/ok99.pdf", res1.getOrNull())
            assertEquals(listOf("filebin.net", "pomf2.lain.la"), attemptedHosts1)

            // Cenário 2: Principal (507) e Fallback 1 (502) falham -> Fallback 2 responde com sucesso
            val attemptedHosts2 = mutableListOf<String>()
            val clientFallback2 = OkHttpClient.Builder()
                .addInterceptor(
                    Interceptor { chain ->
                        val req = chain.request()
                        attemptedHosts2 += req.url.host
                        when (req.url.host) {
                            "filebin.net" -> Response.Builder()
                                .request(req)
                                .protocol(Protocol.HTTP_1_1)
                                .code(507)
                                .message("Insufficient Storage")
                                .body("Insufficient storage".toResponseBody("text/plain".toMediaType()))
                                .build()
                            "pomf2.lain.la" -> Response.Builder()
                                .request(req)
                                .protocol(Protocol.HTTP_1_1)
                                .code(502)
                                .message("Bad Gateway")
                                .body("Bad Gateway".toResponseBody("text/plain".toMediaType()))
                                .build()
                            "temp.sh" -> Response.Builder()
                                .request(req)
                                .protocol(Protocol.HTTP_1_1)
                                .code(200)
                                .message("OK")
                                .body("https://temp.sh/zz88/cascade.pdf".toResponseBody("text/plain".toMediaType()))
                                .build()
                            else -> error("Unexpected host ${req.url.host}")
                        }
                    },
                )
                .build()

            val res2 = FilebinUploadHelper.uploadWithCascadeSync(
                file = tempFile,
                mimeType = "application/pdf",
                client = clientFallback2,
            )
            assertTrue(res2.isSuccess)
            assertEquals("https://temp.sh/zz88/cascade.pdf", res2.getOrNull())
            assertEquals(listOf("filebin.net", "pomf2.lain.la", "temp.sh"), attemptedHosts2)

            // Cenário 3: Todos os 3 falham -> erro final sem expor nomes internos
            val clientAllFail = OkHttpClient.Builder()
                .addInterceptor(
                    Interceptor { chain ->
                        val req = chain.request()
                        Response.Builder()
                            .request(req)
                            .protocol(Protocol.HTTP_1_1)
                            .code(503)
                            .message("Unavailable")
                            .body("Down".toResponseBody("text/plain".toMediaType()))
                            .build()
                    },
                )
                .build()
            val resAllFail = FilebinUploadHelper.uploadWithCascadeSync(
                file = tempFile,
                mimeType = "application/pdf",
                client = clientAllFail,
            )
            assertTrue(resAllFail.isFailure)
            val errText = resAllFail.exceptionOrNull()?.message.orEmpty()
            assertTrue(errText.contains("Konexão"))
            assertFalse(errText.contains("filebin", ignoreCase = true))
            assertFalse(errText.contains("pomf", ignoreCase = true))
            assertFalse(errText.contains("temp.sh", ignoreCase = true))
        } finally {
            tempFile.delete()
        }
    }

    @Test
    fun `downloadFileWithRetry uses POST for tempSh urls and GET for filebin or pomf2 urls`() {
        assertTrue(FilebinUploadHelper.isTempShDownloadUrl("https://temp.sh/AbC12/voz.m4a"))
        assertFalse(FilebinUploadHelper.isTempShDownloadUrl("https://pomf2.lain.la/f/voz.m4a"))
        assertFalse(FilebinUploadHelper.isTempShDownloadUrl("https://filebin.net/b1/voz.m4a"))

        val recordedMethods = mutableListOf<String>()
        val mockDownloadClient = OkHttpClient.Builder()
            .addInterceptor(
                Interceptor { chain ->
                    val req = chain.request()
                    recordedMethods += req.method
                    Response.Builder()
                        .request(req)
                        .protocol(Protocol.HTTP_1_1)
                        .code(200)
                        .message("OK")
                        .header("Content-Type", "audio/mp4")
                        .body("AUDIO_BYTES_OK".toResponseBody("audio/mp4".toMediaType()))
                        .build()
                },
            )
            .build()

        val destTempSh = File.createTempFile("dl_tempsh_", ".m4a")
        val destPomf2 = File.createTempFile("dl_pomf2_", ".m4a")
        try {
            val resTempSh = FilebinUploadHelper.downloadFileWithRetryInternal(
                url = "https://temp.sh/abc/voz.m4a",
                destFile = destTempSh,
                expectedFileName = "voz.m4a",
                expectedMimeType = "audio/mp4",
                client = mockDownloadClient,
            )
            val resPomf2 = FilebinUploadHelper.downloadFileWithRetryInternal(
                url = "https://pomf2.lain.la/f/voz.m4a",
                destFile = destPomf2,
                expectedFileName = "voz.m4a",
                expectedMimeType = "audio/mp4",
                client = mockDownloadClient,
            )
            assertTrue(resTempSh.isSuccess)
            assertTrue(resPomf2.isSuccess)
            assertEquals("AUDIO_BYTES_OK", destTempSh.readText())
            assertEquals("AUDIO_BYTES_OK", destPomf2.readText())
            assertEquals(listOf("POST", "GET"), recordedMethods)
        } finally {
            destTempSh.delete()
            destPomf2.delete()
        }
    }
}
