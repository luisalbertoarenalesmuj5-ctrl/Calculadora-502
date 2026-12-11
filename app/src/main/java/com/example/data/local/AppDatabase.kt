package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        CalcHistoryEntity::class,
        VaultFolderEntity::class,
        VaultItemEntity::class,
        PrivateNoteEntity::class,
        PrivateAppEntity::class
    ],
    version = 4,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun calcHistoryDao(): CalcHistoryDao
    abstract fun vaultFolderDao(): VaultFolderDao
    abstract fun vaultItemDao(): VaultItemDao
    abstract fun privateNoteDao(): PrivateNoteDao
    abstract fun privateAppDao(): PrivateAppDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `private_apps` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `folderId` INTEGER,
                        `packageName` TEXT NOT NULL,
                        `displayName` TEXT NOT NULL,
                        `isWebApp` INTEGER NOT NULL,
                        `webUrl` TEXT NOT NULL,
                        `createdAt` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
            }
        }

        private val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "ALTER TABLE `private_apps` ADD COLUMN `shouldHideInSystem` INTEGER NOT NULL DEFAULT 1"
                )
            }
        }

        private val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "ALTER TABLE `private_apps` ADD COLUMN `lastVerifiedStatus` TEXT NOT NULL DEFAULT 'AGREGADA'"
                )
                db.execSQL(
                    "ALTER TABLE `private_apps` ADD COLUMN `lastVerifiedAt` INTEGER NOT NULL DEFAULT 0"
                )
            }
        }

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "calculator_vault.db"
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
