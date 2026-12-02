package com.example

import com.example.data.ConnectedPublicationMatcher
import com.example.data.ConnectionStatus
import com.example.data.RealtimeTable
import com.example.data.SupabaseRealtimeManager
import com.example.data.UserConnectionEntity
import com.example.ui.NotificationNavigationHelper
import com.example.ui.NotificationRouteTarget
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
}
