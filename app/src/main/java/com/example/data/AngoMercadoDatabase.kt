package com.example.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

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
    ],
    version = 22,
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

    companion object {
        @Volatile
        private var INSTANCE: AngoMercadoDatabase? = null

        fun getInstance(context: Context): AngoMercadoDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AngoMercadoDatabase::class.java,
                    "angomercado.db",
                )
                    .fallbackToDestructiveMigration()
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
