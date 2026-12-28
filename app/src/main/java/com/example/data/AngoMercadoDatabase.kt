package com.example.data

import android.content.Context
import android.util.Log
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        ProductEntity::class,
        SellerProfileEntity::class,
        ProductCommentEntity::class,
        PaymentReceiptEntity::class,
        AppNotificationEntity::class,
        AdminConfigEntity::class,
        AdminMemberEntity::class,
        SearchDemandEntity::class,
        WalletTransactionEntity::class,
        UserProductInteractionEntity::class,
        SocialFeedPostEntity::class,
        SocialFeedCommentEntity::class,
        ChatConversationEntity::class,
        ChatMessageEntity::class,
        SeedAgentConfigEntity::class,
        UserConnectionEntity::class,
        SavedPostEntity::class,
        FeedbackReportEntity::class,
        AdminAuditLogEntity::class,
    ],
    version = 31,
    exportSchema = false,
)
abstract class AngoMercadoDatabase : RoomDatabase() {
    abstract fun productDao(): ProductDao
    abstract fun sellerProfileDao(): SellerProfileDao
    abstract fun productCommentDao(): ProductCommentDao
    abstract fun paymentReceiptDao(): PaymentReceiptDao
    abstract fun appNotificationDao(): AppNotificationDao
    abstract fun adminConfigDao(): AdminConfigDao
    abstract fun adminMemberDao(): AdminMemberDao
    abstract fun searchDemandDao(): SearchDemandDao
    abstract fun walletTransactionDao(): WalletTransactionDao
    abstract fun userInteractionDao(): UserInteractionDao
    abstract fun socialFeedPostDao(): SocialFeedPostDao
    abstract fun socialFeedCommentDao(): SocialFeedCommentDao
    abstract fun chatDao(): ChatDao
    abstract fun seedAgentDao(): SeedAgentDao
    abstract fun userConnectionDao(): UserConnectionDao
    abstract fun savedPostDao(): SavedPostDao
    abstract fun feedbackReportDao(): FeedbackReportDao
    abstract fun adminAuditLogDao(): AdminAuditLogDao

    companion object {
        @Volatile
        private var INSTANCE: AngoMercadoDatabase? = null

        private fun execSqlSafely(db: SupportSQLiteDatabase, sql: String) {
            try {
                db.execSQL(sql)
            } catch (e: Exception) {
                Log.w("AngoMercadoDatabase", "Ignorando SQL de migração redundante ($sql): ${e.message}")
            }
        }

        private val MIGRATION_22_23 = object : Migration(22, 23) {
            override fun migrate(db: SupportSQLiteDatabase) {
                execSqlSafely(db, "ALTER TABLE social_feed_comments ADD COLUMN parentCommentId TEXT")
            }
        }

        private val MIGRATION_23_24 = object : Migration(23, 24) {
            override fun migrate(db: SupportSQLiteDatabase) {
                execSqlSafely(db, "ALTER TABLE social_feed_posts ADD COLUMN syncStatus TEXT NOT NULL DEFAULT 'SYNCED'")
                execSqlSafely(db, "ALTER TABLE wallet_transactions ADD COLUMN syncStatus TEXT NOT NULL DEFAULT 'SYNCED'")
            }
        }

        private val MIGRATION_24_25 = object : Migration(24, 25) {
            override fun migrate(db: SupportSQLiteDatabase) {
                execSqlSafely(db, "ALTER TABLE seller_profile ADD COLUMN accountType TEXT NOT NULL DEFAULT 'PERSON'")
                execSqlSafely(db, "ALTER TABLE products ADD COLUMN accountType TEXT NOT NULL DEFAULT 'STORE'")
                execSqlSafely(db, "ALTER TABLE products ADD COLUMN sponsorScope TEXT NOT NULL DEFAULT 'LOCAL'")
                execSqlSafely(db, "ALTER TABLE social_feed_posts ADD COLUMN accountType TEXT NOT NULL DEFAULT 'PERSON'")
                execSqlSafely(db, "ALTER TABLE social_feed_posts ADD COLUMN sponsorScope TEXT NOT NULL DEFAULT 'LOCAL'")
                execSqlSafely(db, "ALTER TABLE social_feed_posts ADD COLUMN expiresAt INTEGER NOT NULL DEFAULT 0")
                execSqlSafely(db, "ALTER TABLE search_demands ADD COLUMN municipality TEXT NOT NULL DEFAULT 'Todos'")
            }
        }

        private val MIGRATION_25_26 = object : Migration(25, 26) {
            override fun migrate(db: SupportSQLiteDatabase) {
                execSqlSafely(db, "ALTER TABLE products ADD COLUMN reactionsJson TEXT NOT NULL DEFAULT '{}'")
                execSqlSafely(db, "ALTER TABLE products ADD COLUMN userReactionEmoji TEXT NOT NULL DEFAULT ''")
                execSqlSafely(db, "ALTER TABLE social_feed_posts ADD COLUMN reactionsJson TEXT NOT NULL DEFAULT '{}'")
                execSqlSafely(db, "ALTER TABLE social_feed_posts ADD COLUMN userReactionEmoji TEXT NOT NULL DEFAULT ''")
            }
        }

        private val MIGRATION_26_27 = object : Migration(26, 27) {
            override fun migrate(db: SupportSQLiteDatabase) {
                execSqlSafely(db, "ALTER TABLE app_notifications ADD COLUMN productId TEXT")
                execSqlSafely(db, "ALTER TABLE app_notifications ADD COLUMN feedPostId TEXT")
            }
        }

        private val MIGRATION_27_28 = object : Migration(27, 28) {
            override fun migrate(db: SupportSQLiteDatabase) {
                execSqlSafely(db, "ALTER TABLE chat_conversations ADD COLUMN peerAccountType TEXT NOT NULL DEFAULT 'PERSON'")
                execSqlSafely(db, "ALTER TABLE chat_conversations ADD COLUMN peerBadge TEXT NOT NULL DEFAULT ''")
                execSqlSafely(db, "ALTER TABLE chat_conversations ADD COLUMN initiatorId TEXT NOT NULL DEFAULT ''")
                execSqlSafely(db, "ALTER TABLE chat_conversations ADD COLUMN initiatorName TEXT NOT NULL DEFAULT ''")
                execSqlSafely(db, "ALTER TABLE chat_conversations ADD COLUMN initiatorPhone TEXT NOT NULL DEFAULT ''")
                execSqlSafely(db, "ALTER TABLE chat_conversations ADD COLUMN initiatorAccountType TEXT NOT NULL DEFAULT 'PERSON'")
                execSqlSafely(db, "ALTER TABLE chat_conversations ADD COLUMN initiatorBadge TEXT NOT NULL DEFAULT ''")
                execSqlSafely(db, "ALTER TABLE chat_messages ADD COLUMN deliveryStatus TEXT NOT NULL DEFAULT 'SENT'")
            }
        }

        private val MIGRATION_28_29 = object : Migration(28, 29) {
            override fun migrate(db: SupportSQLiteDatabase) {
                // Schema alignment placeholder from v28 to v29
            }
        }

        private val MIGRATION_29_30 = object : Migration(29, 30) {
            override fun migrate(db: SupportSQLiteDatabase) {
                execSqlSafely(db, "ALTER TABLE seller_profile ADD COLUMN maritalStatus TEXT NOT NULL DEFAULT ''")
            }
        }

        private val MIGRATION_30_31 = object : Migration(30, 31) {
            override fun migrate(db: SupportSQLiteDatabase) {
                execSqlSafely(
                    db,
                    """
                    CREATE TABLE IF NOT EXISTS admin_audit_logs (
                        id TEXT NOT NULL PRIMARY KEY,
                        actorEmail TEXT NOT NULL,
                        actorRole TEXT NOT NULL,
                        actionType TEXT NOT NULL,
                        targetLabel TEXT NOT NULL,
                        details TEXT NOT NULL,
                        createdAt INTEGER NOT NULL
                    )
                    """.trimIndent(),
                )
            }
        }

        fun getInstance(context: Context): AngoMercadoDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: buildDatabase(context.applicationContext).also { INSTANCE = it }
            }
        }

        private fun buildDatabase(appContext: Context): AngoMercadoDatabase {
            return Room.databaseBuilder(
                appContext,
                AngoMercadoDatabase::class.java,
                "angomercado.db",
            )
                .addMigrations(
                    MIGRATION_22_23,
                    MIGRATION_23_24,
                    MIGRATION_24_25,
                    MIGRATION_25_26,
                    MIGRATION_26_27,
                    MIGRATION_27_28,
                    MIGRATION_28_29,
                    MIGRATION_29_30,
                    MIGRATION_30_31,
                )
                .fallbackToDestructiveMigration()
                .fallbackToDestructiveMigrationOnDowngrade()
                .build()
        }
    }
}
