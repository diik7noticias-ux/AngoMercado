package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.AccountType
import com.example.data.AngoMercadoDatabase
import com.example.data.ChatContextType
import com.example.data.ChatConversationEntity
import com.example.data.ChatMessageEntity
import com.example.data.ConnectionStatus
import com.example.data.MessageDeliveryStatus
import com.example.data.SellerProfileEntity
import com.example.data.SocialAndChatRepository
import com.example.data.UserConnectionEntity
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ChatAndConnectionDeduplicationTest {

    private fun createRepo(db: AngoMercadoDatabase): SocialAndChatRepository =
        SocialAndChatRepository(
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

    @Test
    fun `mutual connection request auto accepts incoming request instead of creating duplicate`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, AngoMercadoDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        try {
            db.sellerProfileDao().saveProfile(
                SellerProfileEntity(
                    deviceId = "AGO-ME001",
                    name = "Tereve Oficiall",
                    contact = "925373797",
                    originProvince = "Luanda",
                    originMunicipality = "Luanda",
                    targetProvince = "Luanda",
                    targetMunicipality = "Luanda",
                ),
            )

            // Teresa already sent us a connection request (PENDING_INCOMING)
            db.userConnectionDao().upsert(
                UserConnectionEntity(
                    id = "creq__AGO-TERESA__AGO-ME001",
                    peerName = "Teresa Depeta",
                    peerPhone = "925021254",
                    peerLocation = "Luanda",
                    peerBadge = "Básico",
                    status = ConnectionStatus.PENDING_INCOMING,
                    createdAt = 1_700_000_000_000L,
                ),
            )

            val repo = createRepo(db)

            // When we also tap "Conectar" on Teresa (even without targetDeviceId, matched via phone)
            val result = repo.requestOrAcceptConnection(
                peerName = "Teresa Depeta",
                peerPhone = "925021254",
                peerLocation = "Luanda",
                targetDeviceId = "",
                isAgentFollow = false,
            )

            assertEquals("creq__AGO-TERESA__AGO-ME001", result.id)
            assertEquals(ConnectionStatus.ACCEPTED, result.status)

            val allConnections = db.userConnectionDao().getAllSnapshot()
            assertEquals(1, allConnections.size)
            assertNull(db.userConnectionDao().getById("creq__AGO-ME001__AGO-TERESA"))
        } finally {
            db.close()
        }
    }

    @Test
    fun `phone keyed mercado chat merges into canonical id conversation without duplicating user or losing messages`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, AngoMercadoDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        try {
            db.sellerProfileDao().saveProfile(
                SellerProfileEntity(
                    deviceId = "AGO-ME001",
                    name = "Tereve Oficiall",
                    contact = "925373797",
                    originProvince = "Luanda",
                    originMunicipality = "Luanda",
                    targetProvince = "Luanda",
                    targetMunicipality = "Luanda",
                ),
            )

            val repo = createRepo(db)

            // 1. User opens chat from Mercado listing where only phone is known
            val phoneConv = repo.openOrCreateTextConversation(
                contextType = ChatContextType.COMMERCIAL,
                contextTitle = "Produto Teste",
                peerId = "",
                peerName = "Teresa Depeta",
                peerPhone = "925021254",
                peerAccountType = AccountType.PERSON,
                peerBadge = "Básico",
            )
            assertTrue(phoneConv.id.contains("ph_925021254"))

            val firstMsg = ChatMessageEntity(
                id = "msg_1",
                conversationId = phoneConv.id,
                senderId = "AGO-ME001",
                senderName = "Tereve Oficiall",
                text = "Olá",
                deliveryStatus = MessageDeliveryStatus.SENT,
                createdAt = 1_700_000_001_000L,
            )
            db.chatDao().upsertMessage(firstMsg)

            // 2. Later, a second chat entry for the same person with resolved peerId exists or gets opened
            val secondConv = ChatConversationEntity(
                id = "chat_v2_id_agome001__id_agoteresa",
                contextType = ChatContextType.PERSONAL,
                peerId = "AGO-TERESA",
                peerName = "Teresa Depeta",
                peerPhone = "925021254",
                initiatorId = "AGO-ME001",
                initiatorName = "Tereve Oficiall",
                initiatorPhone = "925373797",
                lastMessageText = "Tudo bem?",
                lastMessageAt = 1_700_000_002_000L,
            )
            db.chatDao().upsertConversation(secondConv)
            db.chatDao().upsertMessage(
                ChatMessageEntity(
                    id = "msg_2",
                    conversationId = secondConv.id,
                    senderId = "AGO-TERESA",
                    senderName = "Teresa Depeta",
                    text = "Tudo bem?",
                    deliveryStatus = MessageDeliveryStatus.SENT,
                    createdAt = 1_700_000_002_000L,
                ),
            )

            // Opening conversation for Teresa with resolved peerId merges duplicates and preserves both messages
            val merged = repo.openOrCreateTextConversation(
                contextType = ChatContextType.PERSONAL,
                contextTitle = "",
                peerId = "AGO-TERESA",
                peerName = "Teresa Depeta",
                peerPhone = "925021254",
            )

            val allConvs = db.chatDao().getAllConversationsSnapshot()
            assertEquals(1, allConvs.size)
            assertEquals(merged.id, allConvs.first().id)

            val allMsgs = db.chatDao().getMessagesSnapshot(merged.id)
            assertEquals(2, allMsgs.size)
            assertTrue(allMsgs.any { it.id == "msg_1" && it.text == "Olá" })
            assertTrue(allMsgs.any { it.id == "msg_2" && it.text == "Tudo bem?" })
        } finally {
            db.close()
        }
    }
}
