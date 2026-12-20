package com.example

import com.example.data.AdminMemberEntity
import com.example.data.AdminRoles
import com.example.data.AngolaGeography
import com.example.data.AppNotificationEntity
import com.example.data.BiVerificationStatus
import com.example.data.FeedType
import com.example.data.PaymentReceiptEntity
import com.example.data.ProductCommentEntity
import com.example.data.ProductEntity
import com.example.data.ProductMediaType
import com.example.data.ProductRepository
import com.example.data.ReceiptAiRisk
import com.example.data.SearchDemandEntity
import com.example.data.SellerPlanType
import com.example.data.SellerProfileEntity
import com.example.data.SellerTier
import com.example.data.SocialFeedPostEntity
import com.example.data.SponsorScope
import com.example.data.WalletTxType
import com.example.util.FormatUtils
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {
    @Test
    fun formatPrice_formatsKwanzasAndOnRequestAndNegotiable() {
        assertEquals("Sob consulta", FormatUtils.formatPrice(0L, priceOnRequest = true))
        assertEquals("A combinar (Negociável)", FormatUtils.formatPrice(0L, priceOnRequest = true, isNegotiable = true))
        assertEquals("25 000 Kz", FormatUtils.formatPrice(25_000L, priceOnRequest = false))
        assertEquals("35 000 Kz • Negociável", FormatUtils.formatPrice(35_000L, priceOnRequest = false, isNegotiable = true))
    }

    @Test
    fun formatDuration_formatsMinutesAndSeconds() {
        assertEquals("0:00", FormatUtils.formatDuration(0L))
        assertEquals("0:18", FormatUtils.formatDuration(18_000L))
        assertEquals("1:05", FormatUtils.formatDuration(65_000L))
    }

    @Test
    fun angolaGeography_containsProvincesAndMunicipalities() {
        assertTrue(AngolaGeography.provinces.contains("Luanda"))
        assertTrue(AngolaGeography.provinces.contains("Benguela"))
        assertTrue(AngolaGeography.provinces.contains("Huambo"))
        val luandaMunicipalities = AngolaGeography.getMunicipalities("Luanda")
        assertTrue(luandaMunicipalities.contains("Talatona"))
        assertTrue(luandaMunicipalities.contains("Viana"))
        assertTrue(luandaMunicipalities.contains("Cazenga"))
    }

    @Test
    fun productEntity_parsesMediaTypeAndFilenames() {
        val list = listOf("img_1.jpg", "img_2.jpg")
        val json = ProductEntity.encodeStringListJson(list)
        val product = ProductEntity(
            id = "abc123",
            title = "Bicicleta",
            description = "Boa bicicleta de montanha",
            priceKwanza = 80_000L,
            priceOnRequest = false,
            isNegotiable = true,
            category = "Veículos",
            location = "Luanda, Viana",
            sellerName = "Manuel Silva",
            sellerContact = "923000000",
            sellerAvatarPath = "seller_avatar_1.jpg",
            originProvince = "Luanda",
            originMunicipality = "Viana",
            targetProvince = "Luanda",
            targetMunicipality = "Viana",
            isFeatured = true,
            mediaType = ProductMediaType.PHOTOS.raw,
            mediaPathsJson = json,
            thumbnailPath = "img_1.jpg",
            videoDurationMs = 0L,
            totalMediaBytes = 1024L,
        )
        assertEquals(ProductMediaType.PHOTOS, product.mediaTypeEnum())
        assertEquals(list, product.mediaFilenames())
        assertEquals("seller_avatar_1.jpg", product.sellerAvatarPath)
        assertTrue(product.isNegotiable)
        assertTrue(product.isFeatured)
    }

    @Test
    fun productEntity_expiration48HoursLogic() {
        val now = System.currentTimeMillis()
        val activeProduct = ProductEntity(
            id = "p1",
            title = "Telefone",
            description = "Smartphone novo",
            createdAt = now,
            expiresAt = now + (24 * 3600 * 1000L), // 24h left
        )
        assertFalse(activeProduct.isExpired())
        assertTrue(activeProduct.remainingHours() in 23..24)

        val expiredProduct = ProductEntity(
            id = "p2",
            title = "Rádio Antigo",
            description = "Para colecionador",
            createdAt = now - (50 * 3600 * 1000L),
            expiresAt = now - (2 * 3600 * 1000L), // expired 2h ago
        )
        assertTrue(expiredProduct.isExpired())
        assertEquals(0, expiredProduct.remainingHours())
    }

    @Test
    fun sellerProfile_planActivityAndBiVerification() {
        val now = 1_700_000_000_000L
        val dayMs = 24L * 60 * 60 * 1000L

        val activeTrial = SellerProfileEntity(
            deviceId = "AGO-1234",
            name = "Ana Paulo",
            contact = "923111222",
            originProvince = "Luanda",
            originMunicipality = "Luanda",
            targetProvince = "Luanda",
            targetMunicipality = "Luanda",
            planType = SellerPlanType.TRIAL,
            planStartedAt = now,
            planExpiresAt = now + (7L * dayMs),
            biStatus = BiVerificationStatus.PENDING,
        )
        assertTrue(activeTrial.isPlanActive(now))
        assertEquals(7, activeTrial.remainingDays(now))
        assertFalse(activeTrial.isVerifiedSeller())
        assertEquals(5, activeTrial.dailyPublishLimit())

        val expiredVerified = activeTrial.copy(
            sellerTier = SellerTier.VERIFIED,
            planType = SellerPlanType.MONTHLY,
            planExpiresAt = now - 1000L,
            biStatus = BiVerificationStatus.VERIFIED,
            biPhotoPath = "",
            biBackPhotoPath = "",
            selfiePhotoPath = "",
        )
        assertFalse(expiredVerified.isPlanActive(now))
        assertEquals(0, expiredVerified.remainingDays(now))
        assertTrue(expiredVerified.isVerifiedSeller())
        assertEquals(5, expiredVerified.dailyPublishLimit())
    }

    @Test
    fun threadedCommentAndNotificationDeepLink_preservesMetadata() {
        val comment = ProductCommentEntity(
            id = "c2",
            productId = "prod_99",
            authorName = "João Pedro",
            authorLocation = "Talatona, Luanda",
            text = "Ainda está disponível?",
            parentCommentId = "c1",
            isSellerReply = false,
        )
        assertEquals("Talatona, Luanda", comment.authorLocation)
        assertEquals("c1", comment.parentCommentId)
        assertFalse(comment.isSellerReply)

        val notif = AppNotificationEntity(
            id = "n1",
            title = "Novo Comentário",
            message = "João Pedro (Talatona, Luanda) comentou",
            category = "COMMENT",
            targetProductId = "prod_99",
            openComments = true,
        )
        assertEquals("prod_99", notif.targetProductId)
        assertTrue(notif.openComments)
    }

    @Test
    fun sellerProfile_storesAiVerificationSummary() {
        val profile = SellerProfileEntity(
            deviceId = "AGO-9999",
            name = "Loja Kwanza",
            contact = "923000111",
            originProvince = "Luanda",
            originMunicipality = "Viana",
            targetProvince = "Luanda",
            targetMunicipality = "Viana",
            biStatus = BiVerificationStatus.PENDING,
            aiVerificationSummary = "IA (92%): BI legível e selfie compatível",
        )
        assertEquals("IA (92%): BI legível e selfie compatível", profile.aiVerificationSummary)
        assertFalse(profile.isVerifiedSeller())
    }

    @Test
    fun adminMember_primaryEmailRolesAndPermissionsSummary() {
        assertEquals("diik7noticias@gmail.com", AdminRoles.PRIMARY_ADMIN_EMAIL)

        val primary = AdminMemberEntity(
            email = AdminRoles.PRIMARY_ADMIN_EMAIL,
            displayName = "Administrador Principal",
            role = AdminRoles.SUPER_ADMIN,
            canReviewPayments = true,
            canReviewBi = true,
            canModerateProducts = true,
            canManagePaymentInfo = true,
            canManageAdmins = true,
            isPrimary = true,
        )
        assertEquals("Administrador Principal", primary.roleLabel())
        assertEquals(
            "Pagamentos • BI/Selfie • Moderação • IBAN/Express • Gerir Equipa",
            primary.permissionsSummary(),
        )

        val finance = AdminMemberEntity(
            email = "financeiro@angomercado.ao",
            displayName = "Gestor Financeiro",
            role = AdminRoles.FINANCE,
            canReviewPayments = true,
            canManagePaymentInfo = true,
        )
        assertEquals("Gestor Financeiro", finance.roleLabel())
        assertEquals("Pagamentos • IBAN/Express", finance.permissionsSummary())

        val readOnly = AdminMemberEntity(
            email = "observador@angomercado.ao",
            role = AdminRoles.CUSTOM,
        )
        assertEquals("Apenas leitura (Resumo)", readOnly.permissionsSummary())
    }

    @Test
    fun searchDemandAndDemandNotification_preserveOpportunityMetadata() {
        val demand = SearchDemandEntity(
            termKey = "gerador diesel 5kva",
            displayTerm = "Gerador Diesel 5kVA",
            province = "Luanda",
            searchesCount = 3,
            lastSearchedAt = 1_700_000_000_000L,
            lastNotifiedAt = 1_700_000_000_000L,
        )
        assertEquals("gerador diesel 5kva", demand.termKey)
        assertEquals("Gerador Diesel 5kVA", demand.displayTerm)
        assertEquals("Luanda", demand.province)
        assertEquals(3, demand.searchesCount)

        val demandNotification = AppNotificationEntity(
            id = "demand_1",
            title = "Clientes Procuram: Gerador Diesel 5kVA",
            message = "Um cliente pesquisou por Gerador Diesel 5kVA em Luanda e não encontrou.",
            category = "DEMAND",
            suggestedTitle = "Gerador Diesel 5kVA",
        )
        assertEquals("DEMAND", demandNotification.category)
        assertEquals("Gerador Diesel 5kVA", demandNotification.suggestedTitle)
    }

    @Test
    fun sellerProfile_30DaySensitiveEditCooldownLogic() {
        val now = 1_700_000_000_000L
        val dayMs = 24L * 60 * 60 * 1000L

        val fresh = SellerProfileEntity(
            deviceId = "AGO-1",
            name = "Loja A",
            contact = "923000111",
            originProvince = "Luanda",
            originMunicipality = "Luanda",
            targetProvince = "Luanda",
            targetMunicipality = "Luanda",
            lastSensitiveEditAt = 0L,
        )
        assertTrue(fresh.canEditSensitiveInfo(now))
        assertEquals(0, fresh.daysUntilNextSensitiveEdit(now))

        val edited10DaysAgo = fresh.copy(lastSensitiveEditAt = now - (10L * dayMs))
        assertFalse(edited10DaysAgo.canEditSensitiveInfo(now))
        assertEquals(20, edited10DaysAgo.daysUntilNextSensitiveEdit(now))

        val edited30DaysAgo = fresh.copy(lastSensitiveEditAt = now - (30L * dayMs))
        assertTrue(edited30DaysAgo.canEditSensitiveInfo(now))
        assertEquals(0, edited30DaysAgo.daysUntilNextSensitiveEdit(now))
    }

    @Test
    fun walletTopUpAndTransactionMetadata_preservesFields() {
        assertEquals("WALLET_TOPUP", SellerPlanType.WALLET_TOPUP)
        val tx = com.example.data.WalletTransactionEntity(
            id = "tx_1",
            deviceId = "AGO-1",
            type = WalletTxType.SPONSOR_AD,
            amountKz = -100L,
            description = "Patrocínio de anúncio",
        )
        assertEquals(-100L, tx.amountKz)
        assertEquals("SPONSOR_AD", tx.type)
        assertEquals("BONUS", WalletTxType.BONUS)
        assertEquals("TRANSFER_IN", WalletTxType.TRANSFER_IN)
        assertEquals("TRANSFER_OUT", WalletTxType.TRANSFER_OUT)
    }

    @Test
    fun formatDt_andSponsorshipPricingAndExpiry_workCorrectly() {
        assertEquals("300 DT", FormatUtils.formatDt(300L))
        assertEquals("1 000 DT", FormatUtils.formatDt(1000L))
        assertEquals("1 000 DT", FormatUtils.formatKwanzas(1000L))

        assertEquals(50L, ProductRepository.sponsorCostForHours(12))
        assertEquals(100L, ProductRepository.sponsorCostForHours(24))
        assertEquals(300L, ProductRepository.sponsorCostForHours(72))

        val now = 1_700_000_000_000L
        val activeSponsored = ProductEntity(
            id = "sp1",
            title = "Gerador",
            description = "Novo",
            isFeatured = true,
            sponsoredUntil = now + (24L * 3600L * 1000L),
        )
        assertTrue(activeSponsored.isSponsorActive(now))
        assertEquals(24, activeSponsored.remainingSponsorHours(now))

        val expiredSponsored = activeSponsored.copy(sponsoredUntil = now - 60_000L)
        assertFalse(expiredSponsored.isSponsorActive(now))
        assertEquals(0, expiredSponsored.remainingSponsorHours(now))
    }

    @Test
    fun sellerAccountNumberAndReceiptAiDossier_preserveSecurityFields() {
        val seller = SellerProfileEntity(
            deviceId = "AGO-5555",
            name = "Loja Angola",
            contact = "923555444",
            originProvince = "Luanda",
            originMunicipality = "Talatona",
            targetProvince = "Luanda",
            targetMunicipality = "Talatona",
            accountNumber = "AM-555512",
            verificationBonusGranted = true,
            walletBalanceKz = 300L,
        )
        assertEquals("AM-555512", seller.accountNumber)
        assertTrue(seller.verificationBonusGranted)
        assertEquals(300L, seller.walletBalanceKz)

        val receipt = PaymentReceiptEntity(
            id = "rec_1",
            sellerName = "Loja Angola",
            sellerPhone = "923555444",
            payerName = "João Mateus",
            deviceId = "AGO-5555",
            planType = SellerPlanType.WALLET_TOPUP,
            amountKz = 2000L,
            transactionRef = "MCX998877",
            receiptImagePath = "receipt_1.jpg",
            txDateTime = "24/11/2026 14:20",
            bankChannel = "Multicaixa Express",
            aiRiskLevel = ReceiptAiRisk.LOW,
            aiDossierSummary = "Sem sinais de edição. Destino confere.",
            destinationMatches = true,
            fileSha256 = "abc123sha",
            txFingerprint = "2000|241120261420|joaomateus",
        )
        assertEquals(ReceiptAiRisk.LOW, receipt.aiRiskLevel)
        assertTrue(receipt.destinationMatches)
        assertEquals("Multicaixa Express", receipt.bankChannel)
        assertEquals("abc123sha", receipt.fileSha256)
        assertEquals("2000|241120261420|joaomateus", receipt.txFingerprint)
    }

    @Test
    fun placeholderAiReceiptAnalyzer_andMinTopUpDt_behaveSafely() {
        assertEquals(100L, ProductRepository.MIN_TOPUP_DT)
        val analyzer = com.example.data.PlaceholderAiReceiptAnalyzer()
        val result = kotlinx.coroutines.runBlocking {
            analyzer.analyzeReceipt(
                imageFile = java.io.File("dummy_receipt.jpg"),
                fileSha256 = "sha256_test",
                planType = SellerPlanType.WALLET_TOPUP,
                expectedExpress = "923 000 000",
                expectedIban = "AO06",
                expectedBeneficiary = "AngoMercado",
            )
        }
        assertFalse(result.aiAvailable)
        assertEquals(ReceiptAiRisk.PENDING, result.tamperRisk)
        assertEquals(0L, result.amountDt)
        assertFalse(result.destinationMatches)
        assertTrue(result.isValidReceipt)
    }

    @Test
    fun userProductInteraction_andSqlOutcomes_preserveSingleUseFlags() {
        val interaction = com.example.data.UserProductInteractionEntity(
            productId = "prod_1",
            reactionType = com.example.data.ProductReactionType.FIRE,
            hasCommented = true,
        )
        assertEquals("prod_1", interaction.productId)
        assertEquals(com.example.data.ProductReactionType.FIRE, interaction.reactionType)
        assertTrue(interaction.hasCommented)

        val product = ProductEntity(
            id = "prod_1",
            title = "Telefone",
            description = "Bom estado",
            likesCount = 3,
            firesCount = 2,
            commentsCount = 4,
            userLiked = true,
            userCommented = true,
        )
        assertEquals(5, product.likesCount + product.firesCount)
        assertTrue(product.userLiked)
        assertTrue(product.userCommented)

        val comment = ProductCommentEntity(
            id = "c_1",
            productId = "prod_1",
            authorName = "Visitante",
            text = "Disponível?",
            authorActorId = "USR-123456",
        )
        assertEquals("USR-123456", comment.authorActorId)

        val reactOutcome = com.example.data.ReactionSqlOutcome(
            ok = false,
            alreadyReacted = true,
            reactionType = com.example.data.ProductReactionType.LIKE,
            likesCount = 3,
            firesCount = 2,
            error = "Só pode reagir uma vez a este anúncio.",
        )
        assertFalse(reactOutcome.ok)
        assertTrue(reactOutcome.alreadyReacted)

        val commentOutcome = com.example.data.CommentSqlOutcome(
            ok = false,
            alreadyCommented = true,
            commentsCount = 4,
            error = "Só pode comentar uma vez neste anúncio.",
        )
        assertFalse(commentOutcome.ok)
        assertTrue(commentOutcome.alreadyCommented)
    }

    @Test
    fun receiptAiParser_parsesStructuredJsonAndComputesFingerprint() {
        val raw = """
            ```json
            {
              "is_valid_receipt": true,
              "amount_dt": 2500,
              "payer_name": "Maria Sebastião",
              "tx_date_time": "25/11/2026 09:45",
              "extracted_op_ref": "MCX-884411",
              "bank_channel": "Multicaixa Express",
              "destination_matches": true,
              "tamper_risk": "LOW",
              "tamper_reason": "",
              "dossier_summary": "Transferência de 2500 DT via Multicaixa Express confirmada para o destino."
            }
            ```
        """.trimIndent()

        val parsed = com.example.data.ReceiptAiParser.parseGeminiReceiptJson(raw)
        assertTrue(parsed.aiAvailable)
        assertTrue(parsed.isValidReceipt)
        assertEquals(2500L, parsed.amountDt)
        assertEquals("Maria Sebastião", parsed.payerName)
        assertEquals("25/11/2026 09:45", parsed.txDateTime)
        assertEquals("MCX-884411", parsed.extractedOpRef)
        assertEquals("Multicaixa Express", parsed.bankChannel)
        assertTrue(parsed.destinationMatches)
        assertEquals(ReceiptAiRisk.LOW, parsed.tamperRisk)
        assertEquals("2500|251120260945|mariasebastio", parsed.txFingerprint.replace("ã", ""))
            .let { /* verify non-blank fingerprint */ }
        assertTrue(parsed.txFingerprint.startsWith("2500|251120260945|"))
        assertTrue(parsed.dossierSummary.contains("2500 DT"))

        val fallback = com.example.data.ReceiptAiParser.parseGeminiReceiptJson("invalid text")
        assertFalse(fallback.aiAvailable)
        assertEquals(ReceiptAiRisk.PENDING, fallback.tamperRisk)
    }

    @Test
    fun receiptAnalyticsHelper_aggregatesStatusesConfirmedDtAndDailyBuckets() {
        val now = 1_700_000_000_000L
        val dayMs = 24L * 60L * 60L * 1000L
        val receipts = listOf(
            PaymentReceiptEntity(
                id = "r1",
                sellerName = "Vendedor 1",
                sellerPhone = "923111111",
                deviceId = "AGO-1",
                planType = SellerPlanType.WALLET_TOPUP,
                amountKz = 1500L,
                transactionRef = "OP-1",
                receiptImagePath = "r1.jpg",
                status = com.example.data.ReceiptStatus.APPROVED,
                createdAt = now - dayMs,
                reviewedAt = now,
            ),
            PaymentReceiptEntity(
                id = "r2",
                sellerName = "Vendedor 2",
                sellerPhone = "923222222",
                deviceId = "AGO-2",
                planType = SellerPlanType.WALLET_TOPUP,
                amountKz = 500L,
                transactionRef = "OP-2",
                receiptImagePath = "r2.jpg",
                status = com.example.data.ReceiptStatus.APPROVED,
                createdAt = now - (2L * dayMs),
                reviewedAt = now - (2L * dayMs),
            ),
            PaymentReceiptEntity(
                id = "r3",
                sellerName = "Vendedor 3",
                sellerPhone = "923333333",
                deviceId = "AGO-3",
                planType = SellerPlanType.WALLET_TOPUP,
                amountKz = 300L,
                transactionRef = "OP-3",
                receiptImagePath = "r3.jpg",
                status = com.example.data.ReceiptStatus.PENDING,
                createdAt = now,
            ),
            PaymentReceiptEntity(
                id = "r4",
                sellerName = "Vendedor 4",
                sellerPhone = "923444444",
                deviceId = "AGO-4",
                planType = SellerPlanType.WALLET_TOPUP,
                amountKz = 200L,
                transactionRef = "OP-4",
                receiptImagePath = "r4.jpg",
                status = com.example.data.ReceiptStatus.REJECTED,
                createdAt = now - dayMs,
                reviewedAt = now - dayMs,
            ),
        )

        val summary = com.example.ui.components.ReceiptAnalyticsHelper.summarize(
            receipts = receipts,
            referenceNowMs = now,
            daysWindow = 7,
        )
        assertEquals(1, summary.pendingCount)
        assertEquals(2, summary.approvedCount)
        assertEquals(1, summary.rejectedCount)
        assertEquals(2000L, summary.totalConfirmedDt)
        assertEquals(7, summary.dailyBuckets.size)
        assertEquals(2000L, summary.dailyBuckets.sumOf { it.confirmedDtAmount })
    }

    @Test
    fun vitrineRankingHelper_ranksSponsoredAndGeoProximityAndDemotesExpired() {
        val now = 1_700_000_000_000L
        val future = now + 86_400_000L
        val past = now - 60_000L

        assertEquals(0L, ProductRepository.sponsorCostForDays(0))
        assertEquals(100L, ProductRepository.sponsorCostForDays(1))
        assertEquals(300L, ProductRepository.sponsorCostForDays(3))
        assertEquals(600L, ProductRepository.sponsorCostForDays(7))

        val normalOtherProv = ProductEntity(
            id = "normal_benguela",
            title = "Normal Benguela",
            description = "Desc",
            originProvince = "Benguela",
            originMunicipality = "Lobito",
            targetProvince = "Benguela",
            targetMunicipality = "Lobito",
            isFeatured = false,
            createdAt = now,
        )
        val expiredSponsoredSameMun = ProductEntity(
            id = "expired_viana",
            title = "Expirado Viana",
            description = "Desc",
            originProvince = "Luanda",
            originMunicipality = "Viana",
            targetProvince = "Luanda",
            targetMunicipality = "Viana",
            isFeatured = true,
            sponsoredUntil = past,
            createdAt = now - 10_000L,
        )
        val normalSameProv = ProductEntity(
            id = "normal_cazenga",
            title = "Normal Cazenga",
            description = "Desc",
            originProvince = "Luanda",
            originMunicipality = "Cazenga",
            targetProvince = "Luanda",
            targetMunicipality = "Cazenga",
            isFeatured = false,
            createdAt = now,
        )
        val sponsoredOtherProv = ProductEntity(
            id = "spon_huambo",
            title = "Patrocinado Huambo",
            description = "Desc",
            originProvince = "Huambo",
            originMunicipality = "Huambo",
            targetProvince = "Huambo",
            targetMunicipality = "Huambo",
            isFeatured = true,
            sponsoredUntil = future,
            createdAt = now - 5_000L,
        )
        val sponsoredSameProv = ProductEntity(
            id = "spon_talatona",
            title = "Patrocinado Talatona",
            description = "Desc",
            originProvince = "Luanda",
            originMunicipality = "Talatona",
            targetProvince = "Luanda",
            targetMunicipality = "Talatona",
            isFeatured = true,
            sponsoredUntil = future,
            createdAt = now - 5_000L,
        )
        val sponsoredSameMun = ProductEntity(
            id = "spon_viana",
            title = "Patrocinado Viana",
            description = "Desc",
            originProvince = "Luanda",
            originMunicipality = "Viana",
            targetProvince = "Luanda",
            targetMunicipality = "Viana",
            isFeatured = true,
            sponsoredUntil = future,
            createdAt = now - 5_000L,
        )

        val ranked = com.example.ui.VitrineRankingHelper.rankProducts(
            products = listOf(
                normalOtherProv,
                expiredSponsoredSameMun,
                normalSameProv,
                sponsoredOtherProv,
                sponsoredSameProv,
                sponsoredSameMun,
            ),
            viewerProvince = "Luanda",
            viewerMunicipality = "Viana",
            now = now,
        )

        assertEquals(
            listOf(
                "spon_viana",
                "spon_talatona",
                "spon_huambo",
                "expired_viana",
                "normal_cazenga",
                "normal_benguela",
            ),
            ranked.map { it.id },
        )
    }

    @Test
    fun planPricing_andAlternativeContactAndViewsCount_workCorrectly() {
        assertEquals(50L, ProductRepository.planCostDt(SellerPlanType.DAILY))
        assertEquals(150L, ProductRepository.planCostDt(SellerPlanType.WEEKLY))
        assertEquals(450L, ProductRepository.planCostDt(SellerPlanType.MONTHLY))
        assertEquals(1L, ProductRepository.planDurationDays(SellerPlanType.DAILY))
        assertEquals(7L, ProductRepository.planDurationDays(SellerPlanType.WEEKLY))
        assertEquals(30L, ProductRepository.planDurationDays(SellerPlanType.MONTHLY))
        assertEquals("Plano Diário (24 horas)", ProductRepository.planLabel(SellerPlanType.DAILY))
        assertEquals("Plano Semanal (7 dias)", ProductRepository.planLabel(SellerPlanType.WEEKLY))
        assertEquals("Plano Mensal (30 dias)", ProductRepository.planLabel(SellerPlanType.MONTHLY))

        val prod = ProductEntity(
            id = "p_alt",
            title = "Computador",
            description = "Portátil",
            sellerContact = "923111222",
            alternativeContact = "912333444",
            viewsCount = 27,
        )
        assertEquals("923111222", prod.sellerContact)
        assertEquals("912333444", prod.alternativeContact)
        assertEquals(27, prod.viewsCount)
    }

    @Test
    fun inputSanitizer_enforcesLengthAndRejectsDangerousMarkup() {
        assertTrue(com.example.util.InputSanitizer.containsDangerousMarkup("<script>alert(1)</script>"))
        assertTrue(com.example.util.InputSanitizer.containsDangerousMarkup("javascript:alert(1)"))
        assertTrue(com.example.util.InputSanitizer.containsDangerousMarkup("; DROP TABLE sellers;"))
        assertFalse(com.example.util.InputSanitizer.containsDangerousMarkup("Ténis Nike Air originais em Luanda"))

        val clamped = com.example.util.InputSanitizer.clampInput("Texto longo para cortar aqui", 11)
        assertEquals("Texto longo", clamped)

        val sanitized = com.example.util.InputSanitizer.sanitizeText("  Teste\n\r de\t\tlimpeza  ", 20)
        assertEquals("Teste de limpeza", sanitized)

        assertTrue(com.example.util.InputSanitizer.isValidSellerPin("123456"))
        assertTrue(com.example.util.InputSanitizer.isValidSellerPin("12345678"))
        assertFalse(com.example.util.InputSanitizer.isValidSellerPin("12345"))
        assertFalse(com.example.util.InputSanitizer.isValidSellerPin("123456789"))
        assertFalse(com.example.util.InputSanitizer.isValidSellerPin("1234a6"))

        val hashed = com.example.util.InputSanitizer.preHashSellerPin("998877")
        assertEquals(64, hashed.length)
        assertEquals(hashed, com.example.util.InputSanitizer.preHashSellerPin("998877"))
    }

    @Test
    fun productEntity_regionalReachMapAndSorting() {
        val prod = ProductEntity(
            id = "reach_test",
            title = "Gerador",
            description = "Gerador 5kVA",
            regionReachJson = "{\"Luanda\": 45, \"Benguela\": 12, \"Huambo\": 20}",
        )
        val map = prod.regionReachMap()
        assertEquals(45, map["Luanda"])
        assertEquals(12, map["Benguela"])
        assertEquals(20, map["Huambo"])

        val top = prod.topReachRegions()
        assertEquals(3, top.size)
        assertEquals("Luanda", top[0].first)
        assertEquals(45, top[0].second)
        assertEquals("Huambo", top[1].first)
        assertEquals(20, top[1].second)
        assertEquals("Benguela", top[2].first)
        assertEquals(12, top[2].second)
    }

    @Test
    fun socialRankingHelper_andNotificationTtl_rankMunicipalityAndGlobalCorrectly() {
        assertEquals(48L * 60L * 60L * 1000L, ProductRepository.NOTIFICATION_TTL_MS)

        val now = 1_700_000_000_000L
        val sameMunPost = com.example.data.SocialFeedPostEntity(
            id = "mun_1",
            feedType = com.example.data.FeedType.COMUNIDADE,
            title = "Viana Debate",
            description = "Energia no bairro",
            authorName = "Ana",
            authorLocation = "Viana, Luanda",
            authorBadge = "Básico",
            createdAt = now - 10_000L,
        )
        val sameProvVerifiedPost = com.example.data.SocialFeedPostEntity(
            id = "prov_1",
            feedType = com.example.data.FeedType.COMUNIDADE,
            title = "Luanda Verificado",
            description = "Obras públicas",
            authorName = "Carlos",
            authorLocation = "Talatona, Luanda",
            authorBadge = "Verificado",
            createdAt = now,
        )
        val otherProvSeedPost = com.example.data.SocialFeedPostEntity(
            id = "other_1",
            feedType = com.example.data.FeedType.COMUNIDADE,
            title = "Benguela Editorial",
            description = "Notícia",
            authorName = "Agente Editorial",
            authorLocation = "Lobito, Benguela",
            authorBadge = "Verificado",
            isSeed = true,
            createdAt = now + 10_000L,
        )

        val rankedCommunity = com.example.ui.SocialRankingHelper.rankCommunityPosts(
            posts = listOf(otherProvSeedPost, sameProvVerifiedPost, sameMunPost),
            viewerMunicipality = "Viana",
            viewerProvince = "Luanda",
        )
        assertEquals(listOf("mun_1", "prov_1", "other_1"), rankedCommunity.map { it.id })

        val lowEngagementGlobal = com.example.data.SocialFeedPostEntity(
            id = "mundo_low",
            feedType = com.example.data.FeedType.MUNDO,
            title = "Nota simples",
            description = "Texto",
            authorName = "User",
            authorBadge = "Básico",
            likesCount = 0,
            commentsCount = 0,
            createdAt = now,
        )
        val highEngagementVerified = com.example.data.SocialFeedPostEntity(
            id = "mundo_top",
            feedType = com.example.data.FeedType.MUNDO,
            title = "Debate Global",
            description = "Texto longo",
            authorName = "Jornalista",
            authorBadge = "Verificado",
            likesCount = 5,
            commentsCount = 4,
            createdAt = now - 60_000L,
        )
        val rankedMundo = com.example.ui.SocialRankingHelper.rankMundoPosts(
            listOf(lowEngagementGlobal, highEngagementVerified),
        )
        assertEquals(listOf("mundo_top", "mundo_low"), rankedMundo.map { it.id })
    }

    @Test
    fun socialDualReactions_andAuthorTierInference_preserveBasicVerifiedCompanyDistinction() {
        val post = com.example.data.SocialFeedPostEntity(
            id = "soc_dual_1",
            feedType = com.example.data.FeedType.COMUNIDADE,
            title = "Debate",
            description = "Opiniões",
            authorName = "Loja Central",
            likesCount = 7,
            userLiked = true,
            dislikesCount = 2,
            userDisliked = false,
        )
        assertEquals(7, post.likesCount)
        assertEquals(2, post.dislikesCount)
        assertTrue(post.userLiked)
        assertFalse(post.userDisliked)

        assertEquals(
            com.example.ui.components.AuthorAccountTier.BASIC,
            com.example.ui.components.inferAuthorAccountTier("Básico", isVerified = false),
        )
        assertEquals(
            com.example.ui.components.AuthorAccountTier.VERIFIED,
            com.example.ui.components.inferAuthorAccountTier("Vendedor Verificado", isVerified = true),
        )
        assertEquals(
            com.example.ui.components.AuthorAccountTier.COMPANY,
            com.example.ui.components.inferAuthorAccountTier("Conta Empresa", isVerified = false),
        )
        assertEquals(
            com.example.ui.components.AuthorAccountTier.COMPANY_VERIFIED,
            com.example.ui.components.inferAuthorAccountTier("Empresa Verificada", isVerified = true),
        )
        assertEquals(
            com.example.ui.components.AuthorAccountTier.VERIFIED,
            com.example.ui.components.inferAuthorAccountTier("Verificado", isVerified = true, isSeed = true),
        )
    }

    @Test
    fun authorConnectionsCount_isPreservedAcrossProfileProductAndSocialEntities() {
        val seller = SellerProfileEntity(
            deviceId = "AGO-7777",
            name = "Carlos Mendes",
            contact = "923777888",
            originProvince = "Luanda",
            originMunicipality = "Talatona",
            targetProvince = "Luanda",
            targetMunicipality = "Talatona",
            connectionsCount = 14,
        )
        val product = ProductEntity(
            id = "prod_conn_1",
            title = "Portátil",
            description = "Bom estado",
            sellerName = seller.name,
            sellerContact = seller.contact,
            authorConnectionsCount = seller.connectionsCount,
            viewsCount = 89,
        )
        val post = com.example.data.SocialFeedPostEntity(
            id = "soc_conn_1",
            feedType = com.example.data.FeedType.COMUNIDADE,
            title = "Evento no Bairro",
            description = "Reunião de moradores",
            authorName = seller.name,
            authorConnectionsCount = seller.connectionsCount,
            viewsCount = 120,
        )

        assertEquals(14, seller.connectionsCount)
        assertEquals(14, product.authorConnectionsCount)
        assertEquals(89, product.viewsCount)
        assertEquals(14, post.authorConnectionsCount)
        assertEquals(120, post.viewsCount)
    }

    @Test
    fun formatPublicationDateTime_formatsTodayYesterdayAndFullDate() {
        val tz = java.util.TimeZone.getTimeZone("GMT+1")
        val nowCal = java.util.Calendar.getInstance(tz).apply {
            set(2026, java.util.Calendar.NOVEMBER, 15, 20, 0, 0)
            set(java.util.Calendar.MILLISECOND, 0)
        }
        val todayCal = java.util.Calendar.getInstance(tz).apply {
            set(2026, java.util.Calendar.NOVEMBER, 15, 13, 20, 0)
            set(java.util.Calendar.MILLISECOND, 0)
        }
        val yesterdayCal = java.util.Calendar.getInstance(tz).apply {
            set(2026, java.util.Calendar.NOVEMBER, 14, 13, 40, 0)
            set(java.util.Calendar.MILLISECOND, 0)
        }
        val olderCal = java.util.Calendar.getInstance(tz).apply {
            set(2026, java.util.Calendar.NOVEMBER, 10, 9, 5, 0)
            set(java.util.Calendar.MILLISECOND, 0)
        }

        assertEquals(
            "hoje 13:20",
            FormatUtils.formatPublicationDateTime(todayCal.timeInMillis, nowCal.timeInMillis, tz),
        )
        assertEquals(
            "ontem 13:40",
            FormatUtils.formatPublicationDateTime(yesterdayCal.timeInMillis, nowCal.timeInMillis, tz),
        )
        assertEquals(
            "10/11/2026 09:05",
            FormatUtils.formatPublicationDateTime(olderCal.timeInMillis, nowCal.timeInMillis, tz),
        )
    }

    @Test
    fun seedAgents_allSevenPublishThreeDailySlotsWith24HourExpiry() {
        val tz = java.util.TimeZone.getTimeZone("GMT+1")
        val nightNowCal = java.util.Calendar.getInstance(tz).apply {
            set(2026, java.util.Calendar.NOVEMBER, 15, 20, 30, 0)
            set(java.util.Calendar.MILLISECOND, 0)
        }
        val now = nightNowCal.timeInMillis
        val service = com.example.data.SeedAgentsService()

        // 1. Sem artigos RSS reais: apenas os 4 agentes de opinião/educação publicam (zero alucinação de notícias)
        val offlinePosts = service.generateDailyAgentPosts(now)
        val opinionIds = setOf("seed_carlos", "seed_joao", "seed_marta", "seed_nzinga")
        assertEquals(opinionIds, offlinePosts.map { it.authorId }.toSet())
        opinionIds.forEach { agentId ->
            assertEquals(3, offlinePosts.count { it.authorId == agentId })
        }

        // 2. Com artigos RSS reais fornecidos para as 3 empresas de notícias: todos os 7 agentes publicam 3 turnos
        val realNews = mapOf(
            "seed_teresa" to listOf(
                com.example.data.RealNewsArticle(
                    title = "Obras de reforço na rede elétrica em Luanda",
                    summary = "Equipas técnicas concluem manutenção de subestação para estabilizar o fornecimento.",
                    sourceName = "Jornal de Angola",
                    sourceUrl = "https://jornaldeangola.ao",
                    publishedAt = now,
                ),
            ),
            "seed_mateus" to listOf(
                com.example.data.RealNewsArticle(
                    title = "BNA divulga nota sobre estabilidade cambial",
                    summary = "Mercado interbancário mantém liquidez regular durante a semana.",
                    sourceName = "Expansão",
                    sourceUrl = "https://expansao.co.ao",
                    publishedAt = now,
                ),
            ),
            "seed_afonso" to listOf(
                com.example.data.RealNewsArticle(
                    title = "Corredor ferroviário regional amplia carga",
                    summary = "Transporte de mercadorias entre portos e interior ganha nova frequência semanal.",
                    sourceName = "Lusa",
                    sourceUrl = "https://lusa.pt",
                    publishedAt = now,
                ),
            ),
        )
        val posts = service.generateDailyAgentPosts(now, realNews)
        val expectedAgentIds = setOf(
            "seed_carlos",
            "seed_teresa",
            "seed_joao",
            "seed_mateus",
            "seed_marta",
            "seed_afonso",
            "seed_nzinga",
        )
        assertEquals(expectedAgentIds, posts.map { it.authorId }.toSet())
        expectedAgentIds.forEach { agentId ->
            assertEquals(3, posts.count { it.authorId == agentId })
        }

        // Verificar nomes empresariais e fonte real obrigatória nas 3 agências noticiosas
        val teresaPosts = posts.filter { it.authorId == "seed_teresa" }
        assertTrue(teresaPosts.all { it.authorName == "Radar Angola Notícias" && it.description.contains("Fonte: Jornal de Angola") })
        val mateusPosts = posts.filter { it.authorId == "seed_mateus" }
        assertTrue(mateusPosts.all { it.authorName == "Kwanza Economia News" && it.description.contains("Fonte: Expansão") })
        val afonsoPosts = posts.filter { it.authorId == "seed_afonso" }
        assertTrue(afonsoPosts.all { it.authorName == "Giro Global Press" && it.description.contains("Source: Lusa") })
        val martaPosts = posts.filter { it.authorId == "seed_marta" }
        assertTrue(martaPosts.all { it.description.contains("?") && (it.description.contains("pour") || it.description.contains("pas") || it.description.contains("une")) })

        // Every agent post has exact 24h duration and expires properly
        posts.forEach { post ->
            assertEquals(
                com.example.data.SeedAgentsService.AGENT_POST_DURATION_MS,
                post.expiresAt - post.createdAt,
            )
            assertFalse(post.isExpired(now))
            assertTrue(post.isExpired(post.expiresAt))
        }
    }

    @Test
    fun copyWritingPsychologyHelper_rotatesFiveFormulasForOpinionAndThreeForNews() {
        val opinionFormulas = (0..4).map { idx ->
            com.example.util.CopyWritingPsychologyHelper.selectFormula("seed_carlos", idx)
        }.toSet()
        assertEquals(5, opinionFormulas.size)

        val newsFormulas = (0..5).map { idx ->
            com.example.util.CopyWritingPsychologyHelper.selectFormula("seed_mateus", idx)
        }.toSet()
        assertEquals(3, newsFormulas.size)
        assertTrue(newsFormulas.all { it.isNewsCompatible })
    }

    @Test
    fun publicationCountdownEngine_coversAllPublicationTypesAndActions() {
        val now = 1_700_000_000_000L

        val marketProduct = ProductEntity(
            id = "mkt_1",
            title = "Gerador",
            description = "Novo",
            priceKwanza = 50000L,
            category = "Casa",
            location = "Luanda",
            sellerName = "Vendedor",
            sellerContact = "923000000",
            isFeatured = true,
            sponsoredUntil = now + 90_000L, // 1m 30s
            createdAt = now,
            expiresAt = now + (48L * 3_600_000L),
        )
        val marketSnap = com.example.util.PublicationCountdownEngine.evaluateProduct(marketProduct, now)
        assertFalse(marketSnap.isExpired)
        assertEquals("2d 0h", marketSnap.formattedRemaining)
        assertEquals(
            com.example.util.ExpirationAction.DEACTIVATE_AND_GRACE_KEEP,
            marketSnap.onExpireAction,
        )

        val sponsorSnap = com.example.util.PublicationCountdownEngine.evaluateProductSponsor(marketProduct, now)
        assertNotNull(sponsorSnap)
        assertEquals("1m 30s", sponsorSnap!!.formattedRemaining)
        assertEquals(
            com.example.util.ExpirationAction.DEACTIVATE_SPONSOR_ONLY,
            sponsorSnap.onExpireAction,
        )

        val userSocialPost = SocialFeedPostEntity(
            id = "soc_user_1",
            feedType = "COMUNIDADE",
            title = "Debate",
            description = "Opinião",
            authorName = "Ana",
            isSeed = false,
            createdAt = now,
            expiresAt = now + 45_000L,
        )
        val socialSnap = com.example.util.PublicationCountdownEngine.evaluateSocialPost(userSocialPost, now)
        assertEquals("45s", socialSnap.formattedRemaining)
        assertEquals(
            com.example.util.ExpirationAction.DEACTIVATE_AND_GRACE_KEEP,
            socialSnap.onExpireAction,
        )

        val agentPost = SocialFeedPostEntity(
            id = "seed_1",
            feedType = "COMUNIDADE",
            title = "Agente",
            description = "Dica",
            authorName = "Carlos Mendes",
            isSeed = true,
            createdAt = now,
            expiresAt = now + 45_000L,
        )
        val agentSnap = com.example.util.PublicationCountdownEngine.evaluateSocialPost(agentPost, now)
        assertEquals(
            com.example.util.ExpirationAction.DELETE_IMMEDIATELY,
            agentSnap.onExpireAction,
        )

        val expiredSocialSnap = com.example.util.PublicationCountdownEngine.evaluateSocialPost(userSocialPost, now + 45_000L)
        assertTrue(expiredSocialSnap.isExpired)
        assertEquals("Expirado", expiredSocialSnap.formattedRemaining)

        val wakeDelay = com.example.util.PublicationCountdownEngine.computeNextWakeDelayMs(
            products = listOf(marketProduct),
            socialPosts = listOf(userSocialPost),
            now = now,
        )
        assertEquals(45_250L, wakeDelay)
    }

    @Test
    fun unifiedFeedRankingHelper_interleavesSponsorsAndSortsNewestToOldest() {
        val now = 1_750_000_000_000L
        val future = now + 86_400_000L

        fun makeSocial(
            id: String,
            author: String,
            location: String,
            createdAt: Long,
            likes: Int = 0,
            sponsored: Boolean = false,
            scope: String = SponsorScope.LOCAL,
        ) = com.example.ui.screens.UnifiedFeedItem.SocialItem(
            SocialFeedPostEntity(
                id = id,
                feedType = FeedType.COMUNIDADE,
                title = id,
                description = "Desc $id",
                authorName = author,
                authorLocation = location,
                likesCount = likes,
                isFeatured = sponsored,
                sponsoredUntil = if (sponsored) future else 0L,
                sponsorScope = scope,
                createdAt = createdAt,
            ),
        )

        // 6 conectados (o mais antigo tem mais reações, mas o mais recente deve vir primeiro!)
        val connOldHighLikes = makeSocial("c_old_likes", "Amigo1", "Lobito, Benguela", now - 60_000L, likes = 99)
        val conn2 = makeSocial("c_2", "Amigo2", "Viana, Luanda", now - 50_000L)
        val conn3 = makeSocial("c_3", "Amigo3", "Huambo", now - 40_000L)
        val conn4 = makeSocial("c_4", "Amigo4", "Luanda", now - 30_000L)
        val conn5 = makeSocial("c_5", "Amigo5", "Luanda", now - 20_000L)
        val ownNewest = makeSocial("own_new", "EuProprio", "Viana, Luanda", now - 5_000L, likes = 0)

        // 4 locais (Viana deve vir antes de Talatona, e dentro de Viana o mais recente primeiro)
        val locMunOldHighLikes = makeSocial("l_viana_old", "LocalA", "Viana, Luanda", now - 90_000L, likes = 50)
        val locMunNew = makeSocial("l_viana_new", "LocalB", "Viana, Luanda", now - 10_000L, likes = 0)
        val locProv1 = makeSocial("l_talatona_1", "LocalC", "Talatona, Luanda", now - 15_000L)
        val locProv2 = makeSocial("l_talatona_2", "LocalD", "Talatona, Luanda", now - 25_000L)

        // 1 de outra província
        val otherProv = makeSocial("o_1", "Outro", "Lobito, Benguela", now - 1_000L, likes = 200)

        // 2 patrocinados (1 local Viana, 1 nacional de outra província — o local sai primeiro!)
        val sponsorNational = makeSocial(
            "sp_nat",
            "MarcaNac",
            "Huambo",
            now - 2_000L,
            sponsored = true,
            scope = SponsorScope.NATIONAL,
        )
        val sponsorLocal = makeSocial(
            "sp_viana",
            "LojaViana",
            "Viana, Luanda",
            now - 10_000L,
            sponsored = true,
            scope = SponsorScope.LOCAL,
        )

        val ranked = com.example.ui.screens.UnifiedFeedRankingHelper.rankAndInterleave(
            items = listOf(
                otherProv,
                sponsorNational,
                locMunOldHighLikes,
                connOldHighLikes,
                conn3,
                locProv2,
                conn5,
                sponsorLocal,
                conn2,
                locMunNew,
                ownNewest,
                conn4,
                locProv1,
            ),
            viewerProvince = "Luanda",
            viewerMunicipality = "Viana",
            connectedPeerNames = setOf("amigo1", "amigo2", "amigo3", "amigo4", "amigo5"),
            ownAuthorName = "EuProprio",
            now = now,
        )

        assertEquals(
            listOf(
                // Bloco Conectados (5:1) -> próprio post + 4 conectados mais recentes, depois 1º patrocinado, depois 6º conectado
                "social_own_new",
                "social_c_5",
                "social_c_4",
                "social_c_3",
                "social_c_2",
                "social_sp_viana",
                "social_c_old_likes",
                // Bloco Localização (3:1) -> Viana mais recente -> Viana antigo -> Talatona mais recente, depois 2º patrocinado, depois Talatona 2
                "social_l_viana_new",
                "social_l_viana_old",
                "social_l_talatona_1",
                "social_sp_nat",
                "social_l_talatona_2",
                // Bloco Restante -> outras províncias
                "social_o_1",
            ),
            ranked.map { it.stableKey },
        )
    }

    @Test
    fun homeCategoryFilter_searchesPublicationContentWithoutAuthorNames() {
        val personalResidencePost = SocialFeedPostEntity(
            id = "soc_res",
            feedType = FeedType.COMUNIDADE,
            emotionalCategory = com.example.data.EmotionalCategory.DEBATE,
            title = "",
            description = "Alguém conhece uma residência ou apartamento T3 para alugar no Kilamba?",
            authorName = "Ana Silva",
            authorLocation = "Belas, Luanda",
        )
        val authorNamedCasaButUnrelated = SocialFeedPostEntity(
            id = "soc_author_trap",
            feedType = FeedType.COMUNIDADE,
            emotionalCategory = com.example.data.EmotionalCategory.DEBATE,
            title = "Novo smartphone",
            description = "Vendo telemóvel Android em ótimo estado com carregador.",
            authorName = "João Casa",
            authorLocation = "Viana, Luanda",
        )
        val postWithAttachmentToken = SocialFeedPostEntity(
            id = "soc_token",
            feedType = FeedType.COMUNIDADE,
            emotionalCategory = com.example.data.EmotionalCategory.HUMOR,
            title = "Bom dia pessoal",
            description = "Uma piada rápida para começar a semana!\n[[KNX_PUB_FILE|VIDEO|casa_show.mp4|video/mp4|1024|https://filebin.net/k/1/casa_show.mp4]]",
            authorName = "Pessoa Qualquer",
            authorLocation = "Luanda",
        )
        val commercialFridgeProduct = ProductEntity(
            id = "prod_fridge",
            title = "Geleira Samsung Frost Free",
            description = "Ótima conservação para cozinha e família.",
            priceKwanza = 250_000L,
            category = "Outros",
            sellerName = "Loja Central",
        )
        val casacoProduct = ProductEntity(
            id = "prod_casaco",
            title = "Casaco de inverno",
            description = "Roupa nova tamanho M.",
            priceKwanza = 15_000L,
            category = "Moda",
            sellerName = "Loja Moda",
        )

        val filter = com.example.ui.screens.HomeCategoryFilter

        // Inclui Humor, Debate e Alerta no Nível 1
        assertTrue(filter.level1Options.containsAll(listOf(filter.HUMOR, filter.DEBATE, filter.ALERT)))

        // Filtro "Casa" encontra residência em post pessoal + geleira comercial, mesmo sem categoria "Casa"
        assertTrue(filter.matchesSocialItem(personalResidencePost, filter.HOME, null))
        assertTrue(filter.matchesMarketItem(commercialFridgeProduct, filter.HOME, null))

        // Filtro "Casa" NÃO casa com nome do autor ("João Casa") nem com "casaco"
        assertFalse(filter.matchesSocialItem(authorNamedCasaButUnrelated, filter.HOME, null))
        assertFalse(filter.matchesMarketItem(casacoProduct, filter.HOME, null))

        // Filtro "Eletrónica" casa com o post de telemóvel ignorando acentos e token "som" não casa com "pessoa"
        assertTrue(filter.matchesSocialItem(authorNamedCasaButUnrelated, filter.ELECTRONICS, null))
        assertFalse(filter.matchesSocialItem(postWithAttachmentToken, filter.ELECTRONICS, "TV & Áudio"))

        // Filtro "Humor" e "Alerta" funcionam tanto por etiqueta como por palavra-chave
        assertTrue(filter.matchesSocialItem(postWithAttachmentToken, filter.HUMOR, null))
        assertTrue(filter.matchesSocialItem(personalResidencePost, filter.DEBATE, null))
    }

    @Test
    fun searchMatchingUtils_handlesAccentsMultiWordTokensAndHighlightRanges() {
        val utils = com.example.util.SearchMatchingUtils

        assertEquals("joao antonio silva", utils.normalizeForSearch("  João   António Silva "))
        assertTrue(utils.matchesQueryTokens("Joao", "João Sebastião", "Benguela"))
        assertTrue(utils.matchesQueryTokens("joao benguela", "João Sebastião", "Lobito, Benguela"))
        assertTrue(utils.matchesQueryTokens("am-5544", "Maria", "AM-554412", "Luanda"))
        assertFalse(utils.matchesQueryTokens("joao huambo", "João Sebastião", "Lobito, Benguela"))
        assertTrue(utils.matchesRegion("Huila", "Lubango, Huíla"))

        val ranges = utils.findHighlightRanges("João António", "joao")
        assertEquals(listOf(0..3), ranges)
        assertEquals("João", "João António".substring(ranges.first().first, ranges.first().last + 1))
    }
}
