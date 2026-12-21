package com.example.util

import android.content.Context
import android.content.Intent
import com.example.data.ProductEntity
import com.example.data.ProductMediaType
import com.example.data.ProductRepository

object ShareHelper {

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
                append("🔥 *ANÚNCIO EM DESTAQUE NO ANGOMERCADO* 🔥\n\n")
            }
            append("🛍️ *${product.title}*\n")
            append("💰 Preço: $priceText\n")
            append("🏷️ Categoria: ${product.category}\n")
            if (product.sellerName.isNotBlank()) {
                append("👤 Vendedor/Loja: ${product.sellerName}\n")
            }
            if (product.originProvince.isNotBlank()) {
                append("📍 Localização: ${product.originMunicipality}, ${product.originProvince}\n")
            }
            if (product.targetProvince.isNotBlank() && product.targetProvince != product.originProvince) {
                append("🚚 Destino/Entrega: ${product.targetMunicipality}, ${product.targetProvince}\n")
            }
            if (product.sellerContact.isNotBlank()) {
                append("📞 Contacto / WhatsApp: ${product.sellerContact}\n")
            }
            val parsedDesc = PublishAttachmentCodec.extract(product.description)
            if (parsedDesc.cleanText.isNotBlank()) {
                append("\n📝 *Descrição:*\n${parsedDesc.cleanText}\n")
            }
            if (parsedDesc.attachments.isNotEmpty()) {
                append("\n📎 *Anexos:*\n")
                parsedDesc.attachments.forEach { att ->
                    append("• ${att.fileName}: ${att.url}\n")
                }
            }
            val pubUrl = buildPostShareUrl(inviteCode = null, postId = product.id, isProduct = true)
            append("\n🔗 Abrir na Konexão ou na web:\n$pubUrl")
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

        val title = if (boostedMessage) "Impulsionar produto" else "Partilhar produto"
        context.startActivity(Intent.createChooser(intent, title))
    }

    fun shareServerUrl(context: Context, url: String) {
        val text = "🛍️ Veja os meus produtos na Konexão (servidor direto do meu telemóvel):\n$url\n\nConecte-se ao meu Wi-Fi/Hotspot para abrir a vitrine completa com fotos e vídeos!"
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, text)
        }
        context.startActivity(Intent.createChooser(intent, "Partilhar link da vitrine local"))
    }

    fun shareInviteCode(context: Context, sellerName: String, inviteCode: String) {
        val cleanCode = inviteCode.trim().uppercase()
        val text = buildString {
            append("🇦🇴 Vem vender e comprar na *Konexão*!\n\n")
            if (sellerName.isNotBlank()) {
                append("Fui convidado por *$sellerName*.\n")
            }
            append("Ao criar a sua conta de vendedor (Básico ou Verificado), use o meu Código de Convite:\n")
            append("🎟️ *$cleanCode*\n\n")
            append("Comece com 7 dias grátis para publicar em toda Angola!")
        }
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, text)
        }
        context.startActivity(Intent.createChooser(intent, "Convidar amigo para a Konexão"))
    }

    fun buildPostShareUrl(
        inviteCode: String?,
        postId: String,
        isProduct: Boolean = false,
    ): String {
        val cleanId = postId.trim()
        val encodedId = java.net.URLEncoder.encode(cleanId, "UTF-8")
        val typeParam = if (isProduct) "product" else "post"
        val cleanCode = inviteCode?.trim()?.uppercase()?.takeIf { it.isNotBlank() }
        val refQuery = if (cleanCode != null) {
            "&ref=" + java.net.URLEncoder.encode(cleanCode, "UTF-8")
        } else {
            ""
        }
        val supabaseBase = runCatching { com.example.BuildConfig.SUPABASE_URL.trim().trimEnd('/') }
            .getOrDefault("")
        return if (supabaseBase.startsWith("http://") || supabaseBase.startsWith("https://")) {
            "$supabaseBase/functions/v1/open-post?type=$typeParam&id=$encodedId$refQuery"
        } else {
            "konexao://open?type=$typeParam&id=$encodedId$refQuery"
        }
    }

    fun sharePostLink(context: Context, title: String, shareUrl: String) {
        val cleanTitle = title.trim()
        val text = buildString {
            if (cleanTitle.isNotBlank()) {
                append("📢 $cleanTitle\n\n")
            }
            append("Veja esta publicação na Konexão:\n")
            append(shareUrl)
        }
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, text)
        }
        context.startActivity(Intent.createChooser(intent, "Partilhar publicação"))
    }
}
