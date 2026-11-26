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
    ],
    version = 15,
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
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
