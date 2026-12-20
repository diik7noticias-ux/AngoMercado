package com.example

import com.example.data.AppNotificationEntity
import com.example.data.ChatIdentityHelper
import com.example.data.ConnectedPublicationMatcher
import com.example.data.ConnectionStatus
import com.example.data.RealtimeTable
import com.example.data.SupabaseRealtimeManager
import com.example.data.UserConnectionEntity
import com.example.ui.NotificationNavigationHelper
import com.example.ui.NotificationRouteTarget
import com.example.util.NotificationStateStore
import com.example.util.SearchDemandFilter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class RealtimeAndNotificationRoutingTest {

    @Test
    fun `matcher matches connected peer by deviceId even if name changed`() {
        val ownDeviceId = "dev_me"
        val conn = UserConnectionEntity(
            id = "creq__dev_me__dev_peer_1",
            peerName = "Nome Antigo",
            peerPhone = "923000111",
            status = ConnectionStatus.ACCEPTED,
            createdAt = 1_000_000L,
        )
        val index = ConnectedPublicationMatcher.Index(listOf(conn), ownDeviceId)

        val matched = index.match(
            authorId = "dev_peer_1",
            authorContact = "",
            authorName = "Nome Novo Atualizado",
        )
        assertNotNull(matched)
        assertEquals(conn.id, matched?.id)
    }

    @Test
    fun `matcher matches connected peer by phone digits when deviceId unavailable`() {
        val conn = UserConnectionEntity(
            id = "conn_joao",
            peerName = "João Silva",
            peerPhone = "+244 923 456 789",
            status = ConnectionStatus.ACCEPTED,
            createdAt = 1_000_000L,
        )
        val index = ConnectedPublicationMatcher.Index(listOf(conn), "dev_me")

        val matched = index.match(
            authorId = "",
            authorContact = "923456789",
            authorName = "Loja do João",
        )
        assertNotNull(matched)
        assertEquals(conn.id, matched?.id)
    }

    @Test
    fun `matcher matches connected peer by normalized name and respects grace window`() {
        val conn = UserConnectionEntity(
            id = "conn_agent_marta",
            peerName = "Marta Fernandes",
            peerPhone = "AGENT_FOLLOW",
            status = ConnectionStatus.ACCEPTED,
            createdAt = 10_000_000L,
        )
        val index = ConnectedPublicationMatcher.Index(listOf(conn), "dev_me")

        val matched = index.match(authorId = "", authorContact = "", authorName = "  marta fernandes ")
        assertNotNull(matched)

        assertTrue(ConnectedPublicationMatcher.isWithinPublicationWindow(10_000_000L - 1_800_000L, 10_000_000L))
        assertFalse(ConnectedPublicationMatcher.isWithinPublicationWindow(10_000_000L - 7_200_000L, 10_000_000L))
    }

    @Test
    fun `notification navigation resolves social posts, market products, connections, and suggestions`() {
        val social = NotificationNavigationHelper.resolve("SOCIAL:COMUNIDADE:soc_abc123", openComments = true)
        assertEquals(NotificationRouteTarget.SocialPost("soc_abc123", true), social)

        val mundo = NotificationNavigationHelper.resolve("SOCIAL:MUNDO:seed_marta_1", openComments = false)
        assertEquals(NotificationRouteTarget.SocialPost("seed_marta_1", false), mundo)

        val market = NotificationNavigationHelper.resolve("prod_999", openComments = true)
        assertEquals(NotificationRouteTarget.MarketProduct("prod_999", true), market)

        val connections = NotificationNavigationHelper.resolve("MENU:CONNECTIONS", openComments = false)
        assertEquals(NotificationRouteTarget.Connections, connections)

        val suggestion = NotificationNavigationHelper.resolve(null, openComments = false, suggestedTitle = "iPhone 15")
        assertEquals(NotificationRouteTarget.SuggestedPublish("iPhone 15"), suggestion)

        val directProd = NotificationNavigationHelper.resolve(null, openComments = false, productId = "prod_direct_1")
        assertEquals(NotificationRouteTarget.MarketProduct("prod_direct_1", false), directProd)

        val directFeedPost = NotificationNavigationHelper.resolve(null, openComments = true, feedPostId = "soc_direct_2")
        assertEquals(NotificationRouteTarget.SocialPost("soc_direct_2", true), directFeedPost)
    }

    @Test
    fun `realtime parser parses supabase postgres_changes v2 payloads`() {
        val json = """
            {
              "topic": "realtime:public",
              "event": "postgres_changes",
              "payload": {
                "data": {
                  "table": "feed_posts",
                  "type": "INSERT",
                  "record": {
                    "id": "soc_987",
                    "feed_type": "COMUNIDADE"
                  }
                }
              },
              "ref": null
            }
        """.trimIndent()
        val parsed = SupabaseRealtimeManager.parseRealtimeFrame(json)
        assertNotNull(parsed)
        assertEquals(RealtimeTable.FEED_POSTS, parsed?.table)
        assertEquals("INSERT", parsed?.eventType)
        assertEquals("soc_987", parsed?.recordId)
    }

    @Test
    fun `realtime parser extracts conversationId and productId for comments and messages`() {
        val msgJson = """
            {
              "topic": "realtime:public",
              "event": "postgres_changes",
              "payload": {
                "data": {
                  "table": "messages",
                  "type": "INSERT",
                  "record": {
                    "id": "msg_1",
                    "conversation_id": "chat_direct_dev1"
                  }
                }
              }
            }
        """.trimIndent()
        val parsedMsg = SupabaseRealtimeManager.parseRealtimeFrame(msgJson)
        assertEquals(RealtimeTable.MESSAGES, parsedMsg?.table)
        assertEquals("chat_direct_dev1", parsedMsg?.conversationId)

        val notifJson = """
            {
              "event": "postgres_changes",
              "payload": {
                "data": {
                  "table": "app_notifications",
                  "type": "INSERT",
                  "record": {
                    "id": "n_1",
                    "device_id": "dev_42",
                    "title": "Novo comentário",
                    "message": "Alguém comentou na tua publicação",
                    "category": "COMMENT",
                    "feed_post_id": "soc_555",
                    "open_comments": true
                  }
                }
              }
            }
        """.trimIndent()
        val parsedNotif = SupabaseRealtimeManager.parseRealtimeFrame(notifJson)
        assertEquals(RealtimeTable.APP_NOTIFICATIONS, parsedNotif?.table)
        assertEquals("dev_42", parsedNotif?.deviceId)
        assertNotNull(parsedNotif?.notificationRecord)
        assertEquals("soc_555", parsedNotif?.notificationRecord?.feedPostId)
        assertEquals("soc_555", parsedNotif?.notificationRecord?.resolveFeedPostId())
        assertTrue(parsedNotif?.notificationRecord?.openComments == true)
    }

    @Test
    fun `realtime parser extracts app_settings force_update and download_url`() {
        val settingsJson = """
            {
              "topic": "realtime:public",
              "event": "postgres_changes",
              "payload": {
                "data": {
                  "table": "app_settings",
                  "type": "UPDATE",
                  "record": {
                    "id": 1,
                    "force_update": true,
                    "download_url": "https://bit.ly/KonexaoOficial",
                    "updated_at": 1734100000000
                  }
                }
              }
            }
        """.trimIndent()
        val parsed = SupabaseRealtimeManager.parseRealtimeFrame(settingsJson)
        assertNotNull(parsed)
        assertEquals(RealtimeTable.APP_SETTINGS, parsed?.table)
        assertEquals("UPDATE", parsed?.eventType)
        assertNotNull(parsed?.appSettingsRecord)
        assertTrue(parsed?.appSettingsRecord?.forceUpdate == true)
        assertEquals("https://bit.ly/KonexaoOficial", parsed?.appSettingsRecord?.downloadUrl)
    }

    @Test
    fun `realtime parser parses supabase broadcast frames for messages and notifications`() {
        val msgBroadcastJson = """
            {
              "topic": "realtime:conversation:chat_v2_id_abc_xyz",
              "event": "broadcast",
              "payload": {
                "event": "INSERT",
                "type": "broadcast",
                "payload": {
                  "operation": "INSERT",
                  "schema": "public",
                  "table": "messages",
                  "record": {
                    "id": "msg_bc_1",
                    "conversation_id": "chat_v2_id_abc_xyz",
                    "sender_id": "dev_peer"
                  }
                }
              }
            }
        """.trimIndent()
        val parsedMsg = SupabaseRealtimeManager.parseRealtimeFrame(msgBroadcastJson)
        assertNotNull(parsedMsg)
        assertEquals(RealtimeTable.MESSAGES, parsedMsg?.table)
        assertEquals("INSERT", parsedMsg?.eventType)
        assertEquals("msg_bc_1", parsedMsg?.recordId)
        assertEquals("chat_v2_id_abc_xyz", parsedMsg?.conversationId)

        val userChatBroadcastJson = """
            {
              "topic": "realtime:user_chat:dev_42",
              "event": "broadcast",
              "payload": {
                "event": "INSERT",
                "payload": {
                  "id": "msg_bc_2",
                  "conversation_id": "chat_v2_id_new"
                }
              }
            }
        """.trimIndent()
        val parsedUserChat = SupabaseRealtimeManager.parseRealtimeFrame(userChatBroadcastJson)
        assertNotNull(parsedUserChat)
        assertEquals(RealtimeTable.MESSAGES, parsedUserChat?.table)
        assertEquals("chat_v2_id_new", parsedUserChat?.conversationId)

        val notifBroadcastJson = """
            {
              "topic": "realtime:notifications:dev_42",
              "event": "broadcast",
              "payload": {
                "event": "INSERT",
                "type": "broadcast",
                "payload": {
                  "operation": "INSERT",
                  "schema": "public",
                  "table": "app_notifications",
                  "record": {
                    "id": "n_bc_1",
                    "device_id": "dev_42",
                    "title": "Comprovativo aprovado",
                    "message": "O teu saldo foi creditado",
                    "category": "WALLET"
                  }
                }
              }
            }
        """.trimIndent()
        val parsedNotif = SupabaseRealtimeManager.parseRealtimeFrame(notifBroadcastJson)
        assertNotNull(parsedNotif)
        assertEquals(RealtimeTable.APP_NOTIFICATIONS, parsedNotif?.table)
        assertEquals("INSERT", parsedNotif?.eventType)
        assertEquals("dev_42", parsedNotif?.deviceId)
        assertNotNull(parsedNotif?.notificationRecord)
        assertEquals("Comprovativo aprovado", parsedNotif?.notificationRecord?.title)
    }

    @Test
    fun `search demand filter blocks emotional words and allows real commercial queries`() {
        assertFalse(SearchDemandFilter.isEligibleCommercialQuery("amor"))
        assertFalse(SearchDemandFilter.isEligibleCommercialQuery("meu amor"))
        assertFalse(SearchDemandFilter.isEligibleCommercialQuery("bom dia"))
        assertFalse(SearchDemandFilter.isEligibleCommercialQuery("kkkkkk"))
        assertFalse(SearchDemandFilter.isEligibleCommercialQuery("deus"))
        assertFalse(SearchDemandFilter.isEligibleCommercialQuery("12345"))

        assertTrue(SearchDemandFilter.isEligibleCommercialQuery("iPhone 15"))
        assertTrue(SearchDemandFilter.isEligibleCommercialQuery("tv"))
        assertTrue(SearchDemandFilter.isEligibleCommercialQuery("ps5"))
        assertTrue(SearchDemandFilter.isEligibleCommercialQuery("perfume amor"))
        assertTrue(SearchDemandFilter.isEligibleCommercialQuery("sapato social"))
    }

    @Test
    fun `notification state store permanently blocks dismissed and preserves read state`() {
        val store = NotificationStateStore(RuntimeEnvironment.getApplication())
        val connNotif = AppNotificationEntity(
            id = "conn_post_soc_99_AGO-123",
            title = "Nova publicação",
            message = "Teste",
            category = "CONNECTION_POST",
            targetProductId = "SOCIAL:COMUNIDADE:soc_99",
            feedPostId = "soc_99",
            createdAt = 1_000_000L,
        )

        assertFalse(store.isDismissed(connNotif))
        assertFalse(store.isRead(connNotif.id))

        store.markRead(listOf(connNotif.id))
        assertTrue(store.isRead(connNotif.id))

        store.markDismissed(listOf(connNotif))
        assertTrue(store.isDismissed(connNotif))
        assertTrue(
            store.isConnectionTargetDismissed(
                itemId = "soc_99",
                targetProductId = "SOCIAL:COMUNIDADE:soc_99",
                prefix = "conn_post_",
            ),
        )
    }

    @Test
    fun `chat identity helper detects own profile even across sessions and extracts peer hint`() {
        assertTrue(
            ChatIdentityHelper.isParticipantMe(
                myId = "dev_daniel_new",
                myPhone = "+244 924 111 222",
                myName = "Daniel",
                otherId = "dev_daniel_old",
                otherPhone = "",
                otherName = "daniel",
            ),
        )
        assertFalse(
            ChatIdentityHelper.isParticipantMe(
                myId = "dev_daniel_new",
                myPhone = "+244 924 111 222",
                myName = "Daniel",
                otherId = "dev_other",
                otherPhone = "+244 923 888 999",
                otherName = "Daniel",
            ),
        )

        val convId = ChatIdentityHelper.buildSymmetricConversationId(
            myDeviceId = "dev_daniel",
            myPhone = "924111222",
            myName = "Daniel",
            peerId = "dev_adriana",
            peerPhone = "923555444",
            peerName = "Adriana",
        )
        val hint = ChatIdentityHelper.extractOtherParticipantHint(
            conversationId = convId,
            myDeviceId = "dev_daniel",
            myPhone = "924111222",
            myName = "Daniel",
        )
        assertNotNull(hint)
        assertEquals("dev_adriana", hint?.deviceIdHint)
    }
}
