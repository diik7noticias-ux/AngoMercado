package com.example.util

import android.content.Context
import android.content.Intent
import com.example.data.ProductEntity
import com.example.data.ProductMediaType
import com.example.data.ProductRepository
import com.example.i18n.AppI18n

object ShareHelper {

    private const val WEB_BASE_URL = "https://konexao.vercel.app"

    fun shareProduct(
        context: Context,
        product: ProductEntity,
        repository: ProductRepository,
        boostedMessage: Boolean = false,
    ) {
        val priceText = FormatUtils.formatPrice(
            product.priceKwanza,
            product.priceOnRequest,
            product.isNegotiable,
        )

        val caption = buildString {
            if (boostedMessage || product.isFeatured) {
                append("🔥 *${AppI18n.get("ANÚNCIO EM DESTAQUE NA KONEXÃO")}* 🔥\n\n")
            }
            append("🛍️ *${product.title}*\n")
            append("💰 ${AppI18n.get("Preço")}: $priceText\n")
            append("🏷️ ${AppI18n.get("Categoria")}: ${AppI18n.categoryDisplay(product.category)}\n")
            if (product.sellerName.isNotBlank()) {
                append("👤 ${AppI18n.get("Vendedor/Loja")}: ${product.sellerName}\n")
            }
            if (product.originProvince.isNotBlank()) {
                append("📍 ${AppI18n.get("Localização")}: ${product.originMunicipality}, ${product.originProvince}\n")
            }
            if (product.targetProvince.isNotBlank() && product.targetProvince != product.originProvince) {
                append("🚚 ${AppI18n.get("Destino/Entrega")}: ${product.targetMunicipality}, ${product.targetProvince}\n")
            }
            if (product.sellerContact.isNotBlank()) {
                append("📞 ${AppI18n.get("Contacto / WhatsApp")}: ${product.sellerContact}\n")
            }
            val parsedDesc = PublishAttachmentCodec.extract(product.description)
            if (parsedDesc.cleanText.isNotBlank()) {
                append("\n📝 *${AppI18n.get("Descrição:")}*\n${parsedDesc.cleanText}\n")
            }
            if (parsedDesc.attachments.isNotEmpty()) {
                append("\n📎 *${AppI18n.get("Anexos:")}*\n")
                parsedDesc.attachments.forEach { att ->
                    append("• ${att.fileName}: ${att.url}\n")
                }
            }
            val pubUrl = buildPostShareUrl(inviteCode = null, postId = product.id, isProduct = true)
            append("\n🔗 ${AppI18n.get("Abrir na Konexão ou na web:")}\n$pubUrl")
        }

        val filenames = product.mediaFilenames()
        val mediaType = product.mediaTypeEnum()

        val intent = if (mediaType == ProductMediaType.VIDEO && filenames.isNotEmpty()) {
            val uri = repository.resolveShareUri(filenames.first())
            Intent(Intent.ACTION_SEND).apply {
                if (uri != null) {
                    type = "video/mp4"
                    putExtra(Intent.EXTRA_STREAM, uri)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                } else {
                    type = "text/plain"
                }
                putExtra(Intent.EXTRA_TEXT, caption)
            }
        } else if (filenames.size > 1) {
            val uris = ArrayList(filenames.mapNotNull { repository.resolveShareUri(it) })
            if (uris.isNotEmpty()) {
                Intent(Intent.ACTION_SEND_MULTIPLE).apply {
                    type = "image/jpeg"
                    putParcelableArrayListExtra(Intent.EXTRA_STREAM, uris)
                    putExtra(Intent.EXTRA_TEXT, caption)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
            } else {
                Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_TEXT, caption)
                }
            }
        } else {
            val uri = filenames.firstOrNull()?.let { repository.resolveShareUri(it) }
            Intent(Intent.ACTION_SEND).apply {
                if (uri != null) {
                    type = "image/jpeg"
                    putExtra(Intent.EXTRA_STREAM, uri)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                } else {
                    type = "text/plain"
                }
                putExtra(Intent.EXTRA_TEXT, caption)
            }
        }

        val title = AppI18n.get(if (boostedMessage) "Impulsionar produto" else "Partilhar produto")
        context.startActivity(Intent.createChooser(intent, title))
    }

    fun shareServerUrl(context: Context, url: String) {
        val text = AppI18n.format(
            "🛍️ Veja os meus produtos na Konexão (servidor direto do meu telemóvel):\n%s\n\nConecte-se ao meu Wi-Fi/Hotspot para abrir a vitrine completa com fotos e vídeos!",
            url,
        )
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, text)
        }
        context.startActivity(Intent.createChooser(intent, AppI18n.get("Partilhar link da vitrine local")))
    }

    fun shareInviteCode(context: Context, sellerName: String, inviteCode: String) {
        val cleanCode = inviteCode.trim().uppercase()
        val text = buildString {
            append("🇦🇴 ${AppI18n.get("Vem vender e comprar na *Konexão*!")}\n\n")
            if (sellerName.isNotBlank()) {
                append("${AppI18n.format("Fui convidado por *%s*.", sellerName)}\n")
            }
            append("${AppI18n.get("Ao criar a sua conta de vendedor (Básico ou Verificado), use o meu Código de Convite:")}\n")
            append("🎟️ *$cleanCode*\n\n")
            append(AppI18n.get("Comece com 7 dias grátis para publicar em toda Angola!"))
        }
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, text)
        }
        context.startActivity(Intent.createChooser(intent, AppI18n.get("Convidar amigo para a Konexão")))
    }

    fun buildPostShareUrl(
        inviteCode: String?,
        postId: String,
        isProduct: Boolean = false,
    ): String {
        val cleanId = postId.trim()
        val encodedId = java.net.URLEncoder.encode(cleanId, "UTF-8")
        val pathSegment = if (isProduct) "produto" else "post"
        val cleanCode = inviteCode?.trim()?.uppercase()?.takeIf { it.isNotBlank() }
        val refQuery = if (cleanCode != null) {
            "?ref=" + java.net.URLEncoder.encode(cleanCode, "UTF-8")
        } else {
            ""
        }
        return "$WEB_BASE_URL/$pathSegment/$encodedId$refQuery"
    }

    fun sharePostLink(context: Context, title: String, shareUrl: String) {
        val cleanTitle = title.trim()
        val text = buildString {
            if (cleanTitle.isNotBlank()) {
                append("📢 $cleanTitle\n\n")
            }
            append("${AppI18n.get("Veja esta publicação na Konexão:")}\n")
            append(shareUrl)
        }
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, text)
        }
        context.startActivity(Intent.createChooser(intent, AppI18n.get("Partilhar publicação")))
    }
}
