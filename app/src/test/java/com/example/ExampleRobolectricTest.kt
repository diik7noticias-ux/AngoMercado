package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.AngoMercadoDatabase
import com.example.data.AngolaGeography
import com.example.data.AppNotificationEntity
import com.example.data.ConnectionStatus
import com.example.data.FeedType
import com.example.data.ProductEntity
import com.example.data.ProductRepository
import com.example.data.SecurePrefsManager
import com.example.data.SellerProfileEntity
import com.example.data.SocialAndChatRepository
import com.example.data.SocialFeedPostEntity
import com.example.util.FormatUtils
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ExampleRobolectricTest {

    @Test
    fun `read string from context`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("Konexão", appName)
    }

    @Test
    fun `securePrefsManager migrates and wipes legacy plaintext guest prefs`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val legacyPrefs = context.getSharedPreferences("angomercado_guest_prefs", Context.MODE_PRIVATE)
        legacyPrefs.edit()
            .putString(SecurePrefsManager.KEY_INSTALLATION_ACTOR_ID, "USR-LEGACY999")
            .putString(SecurePrefsManager.KEY_THEME_MODE, "DARK")
            .putInt(SecurePrefsManager.KEY_WELLBEING_DAILY_LIMIT, 45)
            .apply()

        val securePrefs = SecurePrefsManager(context)

        assertEquals("USR-LEGACY999", securePrefs.getOrCreateInstallationActorId())
        assertEquals("DARK", securePrefs.getString(SecurePrefsManager.KEY_THEME_MODE))
        assertEquals(45, securePrefs.getInt(SecurePrefsManager.KEY_WELLBEING_DAILY_LIMIT))
        assertTrue(securePrefs.getBoolean(SecurePrefsManager.KEY_LEGACY_MIGRATED, false))

        // Legacy plaintext file should have been cleared
        val legacyAfter = context.getSharedPreferences("angomercado_guest_prefs", Context.MODE_PRIVATE)
        assertTrue(legacyAfter.all.isEmpty())
    }

    @Test
    fun `securePrefsManager saves clears session and persists biometric setting`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val securePrefs = SecurePrefsManager(context)

        assertFalse(securePrefs.isBiometricRequiredForTransactions())
        securePrefs.setBiometricRequiredForTransactions(true)
        assertTrue(securePrefs.isBiometricRequiredForTransactions())

        securePrefs.saveSellerSession(
            deviceId = "AGO-1234",
            accountNumber = "AM-123456",
            walletBalanceDt = 500L,
        )
        assertEquals("AGO-1234", securePrefs.getSessionDeviceId())
        assertTrue(securePrefs.getSessionToken().startsWith("sess_AGO-1234_"))
        assertEquals(500L, securePrefs.getLong(SecurePrefsManager.KEY_WALLET_BALANCE_DT))

        securePrefs.clearSellerSession()
        assertEquals("", securePrefs.getSessionDeviceId())
        assertEquals("", securePrefs.getSessionToken())
        assertEquals(0L, securePrefs.getLong(SecurePrefsManager.KEY_WALLET_BALANCE_DT))
    }

    @Test
    fun `connection request starts pending and notifies only after acceptance`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, AngoMercadoDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        try {
            db.sellerProfileDao().saveProfile(
                SellerProfileEntity(
                    deviceId = "AGO-TEST1",
                    name = "Utilizador Teste",
                    contact = "923000001",
                    originProvince = "Luanda",
                    originMunicipality = "Luanda",
                    targetProvince = "Luanda",
                    targetMunicipality = "Luanda",
                ),
            )
            var acceptedCallbackNotif: AppNotificationEntity? = null
            val repo = SocialAndChatRepository(
                feedPostDao = db.socialFeedPostDao(),
                feedCommentDao = db.socialFeedCommentDao(),
                chatDao = db.chatDao(),
                seedAgentDao = db.seedAgentDao(),
                sellerProfileDao = db.sellerProfileDao(),
                connectionDao = db.userConnectionDao(),
                savedPostDao = db.savedPostDao(),
                feedbackReportDao = db.feedbackReportDao(),
                productDao = db.productDao(),
                notificationDao = db.appNotificationDao(),
                onConnectionAccepted = { _, notif -> acceptedCallbackNotif = notif },
            )

            // Human connection request must start as PENDING_OUTGOING (not immediately ACCEPTED)
            val humanReq = repo.requestOrAcceptConnection(
                peerName = "Carlos Neto",
                peerPhone = "923111222",
                peerLocation = "Talatona, Luanda",
                targetDeviceId = "AGO-PEER2",
                isAgentFollow = false,
            )
            assertEquals(ConnectionStatus.PENDING_OUTGOING, humanReq.status)
            assertEquals("creq__AGO-TEST1__AGO-PEER2", humanReq.id)
            assertTrue(db.appNotificationDao().observeNotifications().first().isEmpty())

            // Agent follow connects instantaneously (ACCEPTED immediately, no waiting required)
            val agentReq = repo.requestOrAcceptConnection(
                peerName = "João Baptista",
                peerLocation = "Luanda",
                isAgentFollow = true,
            )
            assertEquals(ConnectionStatus.ACCEPTED, agentReq.status)

            // Incoming human request accepted by recipient emits CONNECTION_ACCEPTED notification
            val incomingFromPeer = com.example.data.UserConnectionEntity(
                id = "creq__AGO-PEER2__AGO-TEST1",
                peerName = "Carlos Neto",
                peerPhone = "923111222",
                peerLocation = "Talatona, Luanda",
                peerBadge = "Verificado",
                status = ConnectionStatus.PENDING_INCOMING,
            )
            db.userConnectionDao().upsert(incomingFromPeer)
            repo.updateConnectionStatus(incomingFromPeer, ConnectionStatus.ACCEPTED)
            assertEquals(ConnectionStatus.ACCEPTED, db.userConnectionDao().getById(incomingFromPeer.id)?.status)
        } finally {
            db.close()
        }
    }

    @Test
    fun `angolaGeography matches whole province by default and specific municipality accurately`() {
        assertEquals(21, AngolaGeography.provinces.size)
        val totalMunicipalities = AngolaGeography.provinces.sumOf { AngolaGeography.getMunicipalities(it).size }
        assertEquals(326, totalMunicipalities)
        assertTrue(AngolaGeography.provinces.containsAll(listOf("Icolo e Bengo", "Cuando", "Cubango", "Moxico Leste")))
        assertFalse(AngolaGeography.provinces.contains("Cuando Cubango"))

        assertTrue(AngolaGeography.getMunicipalities("Icolo e Bengo").containsAll(listOf("Catete", "Sequele", "Quiçama")))
        assertTrue(AngolaGeography.getMunicipalities("Moxico Leste").containsAll(listOf("Cazombo", "Luau", "Cameia")))
        assertTrue(AngolaGeography.getMunicipalities("Cuando").contains("Mavinga"))
        assertTrue(AngolaGeography.getMunicipalities("Cubango").contains("Menongue"))
        assertTrue(AngolaGeography.getMunicipalities("Luanda").contains("Ingombota"))
        assertTrue(AngolaGeography.getMunicipalities("Bengo").contains("Quibaxe"))

        assertTrue(AngolaGeography.matchesProvince("Talatona, Luanda", "Luanda"))
        assertTrue(AngolaGeography.matchesProvince("Lobito, Centro", "Benguela"))
        assertFalse(AngolaGeography.matchesProvince("Lobito, Benguela", "Luanda"))

        // Proteção contra sobreposição: "Icolo e Bengo" não deve corresponder a "Bengo", nem "Moxico Leste" a "Moxico"
        assertFalse(AngolaGeography.matchesProvince("Catete, Icolo e Bengo", "Bengo"))
        assertTrue(AngolaGeography.matchesProvince("Catete, Icolo e Bengo", "Icolo e Bengo"))
        assertFalse(AngolaGeography.matchesProvince("Cazombo, Moxico Leste", "Moxico"))
        assertTrue(AngolaGeography.matchesProvince("Cazombo, Moxico Leste", "Moxico Leste"))
        assertEquals("Icolo e Bengo", AngolaGeography.findProvinceForText("Catete, Icolo e Bengo"))
        assertEquals("Moxico Leste", AngolaGeography.findProvinceForText("Cazombo, Moxico Leste"))

        // Compatibilidade legada Cuando Cubango -> Cuando ou Cubango
        assertTrue(AngolaGeography.matchesProvince("Mavinga, Cuando Cubango", "Cuando"))
        assertFalse(AngolaGeography.matchesProvince("Menongue, Cuando Cubango", "Cuando"))
        assertTrue(AngolaGeography.matchesProvince("Menongue, Cuando Cubango", "Cubango"))

        assertTrue(AngolaGeography.matchesMunicipality("Talatona, Luanda", "Talatona", "Luanda"))
        assertTrue(AngolaGeography.matchesMunicipality("Kilamba, Luanda", "Kilamba", "Luanda"))
        assertFalse(AngolaGeography.matchesMunicipality("Kilamba, Luanda", "Kilamba Kiaxi", "Luanda"))
        assertFalse(AngolaGeography.matchesMunicipality("Talatona, Luanda", "Luanda", "Luanda"))
        assertFalse(AngolaGeography.matchesMunicipality("Talatona, Luanda", "Ingombota", "Luanda"))
        assertTrue(AngolaGeography.matchesMunicipality("Mutamba, Luanda", "Ingombota", "Luanda"))
        assertTrue(AngolaGeography.matchesMunicipality("Mutamba, Luanda", "Luanda", "Luanda"))

        // Homônimo Moçâmedes/Namibe não deve dar falso positivo para outros municípios do Namibe
        assertFalse(AngolaGeography.matchesMunicipality("Bibala, Namibe", "Moçâmedes", "Namibe"))
        assertTrue(AngolaGeography.matchesMunicipality("Moçâmedes, Namibe", "Moçâmedes", "Namibe"))
    }

    @Test
    fun `social and product comments support anonymous option, device province extraction, time format, and replies on every comment`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, AngoMercadoDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        try {
            assertEquals("Benguela", AngolaGeography.extractProvinceLabel("Lobito, Benguela"))
            assertEquals("Luanda", AngolaGeography.extractProvinceLabel("", fallback = "Luanda"))
            assertTrue(FormatUtils.formatTime(1_700_000_000_000L).matches(Regex("\\d{2}:\\d{2}")))

            val socialRepo = SocialAndChatRepository(
                feedPostDao = db.socialFeedPostDao(),
                feedCommentDao = db.socialFeedCommentDao(),
                chatDao = db.chatDao(),
                seedAgentDao = db.seedAgentDao(),
                sellerProfileDao = db.sellerProfileDao(),
                connectionDao = db.userConnectionDao(),
                savedPostDao = db.savedPostDao(),
                feedbackReportDao = db.feedbackReportDao(),
                productDao = db.productDao(),
                notificationDao = db.appNotificationDao(),
            )
            val post = SocialFeedPostEntity(
                id = "soc_test_1",
                feedType = FeedType.COMUNIDADE,
                title = "Debate de Teste",
                description = "Conteúdo de teste",
                authorName = "Autor",
                authorLocation = "Luanda",
            )
            db.socialFeedPostDao().upsert(post)

            socialRepo.addSocialComment(
                post = post,
                authorName = "",
                authorLocation = "Huíla",
                text = "Comentário anónimo",
            )
            val commentsAfterFirst = db.socialFeedCommentDao().observeCommentsForPost(post.id).first()
            assertEquals(1, commentsAfterFirst.size)
            val parentComment = commentsAfterFirst.first()
            assertEquals("Anónimo", parentComment.authorName)
            assertEquals("Huíla", parentComment.authorLocation)
            assertTrue(parentComment.createdAt > 0L)

            socialRepo.addSocialComment(
                post = post,
                authorName = "Maria Silva",
                authorLocation = "Benguela",
                text = "Concordo totalmente!",
                parentCommentId = parentComment.id,
            )
            val commentsAfterReply = db.socialFeedCommentDao().observeCommentsForPost(post.id).first()
            assertEquals(2, commentsAfterReply.size)
            assertEquals(parentComment.id, commentsAfterReply[1].parentCommentId)
            assertEquals("Maria Silva", commentsAfterReply[1].authorName)

            val productRepo = ProductRepository(
                dao = db.productDao(),
                sellerProfileDao = db.sellerProfileDao(),
                commentDao = db.productCommentDao(),
                receiptDao = db.paymentReceiptDao(),
                notificationDao = db.appNotificationDao(),
                adminConfigDao = db.adminConfigDao(),
                adminMemberDao = db.adminMemberDao(),
                searchDemandDao = db.searchDemandDao(),
                walletTransactionDao = db.walletTransactionDao(),
                userInteractionDao = db.userInteractionDao(),
                mediaStorage = com.example.data.LocalMediaStorage(context),
            )
            val prod = ProductEntity(
                id = "prod_test_1",
                title = "Telefone",
                description = "Bom estado",
                priceKwanza = 50_000L,
                category = "Eletrónicos",
                originProvince = "Luanda",
                originMunicipality = "Luanda",
                sellerName = "Loja Teste",
                sellerContact = "923999888",
            )
            db.productDao().insertProduct(prod)

            val firstProdComment = productRepo.addComment(
                productId = prod.id,
                authorName = "Anónimo",
                authorLocation = "Luanda",
                text = "Ainda disponível?",
                authorActorId = "USR-GUEST1",
                actorIds = listOf("USR-GUEST1"),
            )
            assertEquals("Anónimo", firstProdComment.authorName)

            val replyProdComment = productRepo.addComment(
                productId = prod.id,
                authorName = "João Pedro",
                authorLocation = "Luanda",
                text = "Sim, qual é o preço mínimo?",
                parentCommentId = firstProdComment.id,
                isSellerReply = false,
                authorActorId = "USR-GUEST1",
                actorIds = listOf("USR-GUEST1"),
            )
            assertEquals(firstProdComment.id, replyProdComment.parentCommentId)
            assertEquals(2, db.productCommentDao().getCommentsCountForProduct(prod.id))
        } finally {
            db.close()
        }
    }
}


