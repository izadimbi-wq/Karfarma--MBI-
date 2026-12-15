package com.izadimbi.karfarma.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [Worker::class, WorkEntry::class, Payment::class, WorkerAdvance::class, WorkerDocument::class, EquipmentItem::class, EquipmentMovement::class],
    version = 5,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {

    abstract fun dao(): AppDao

    companion object {

        @Volatile
        private var INSTANCE: AppDatabase? = null

        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL(
                    """
                    ALTER TABLE workers
                    ADD COLUMN insured INTEGER NOT NULL DEFAULT 0
                    """.trimIndent()
                )
            }
        }

        private val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL("ALTER TABLE workers ADD COLUMN maritalStatus TEXT NOT NULL DEFAULT 'نامشخص'")
                database.execSQL("ALTER TABLE workers ADD COLUMN childrenCount INTEGER NOT NULL DEFAULT 0")
                database.execSQL("ALTER TABLE workers ADD COLUMN address TEXT NOT NULL DEFAULT ''")
                database.execSQL("ALTER TABLE workers ADD COLUMN contractDuration TEXT NOT NULL DEFAULT ''")
                database.execSQL("ALTER TABLE workers ADD COLUMN contractNumber TEXT NOT NULL DEFAULT ''")
                database.execSQL("ALTER TABLE workers ADD COLUMN photoUri TEXT NOT NULL DEFAULT ''")
                database.execSQL("""
                    CREATE TABLE IF NOT EXISTS worker_advances (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        workerId INTEGER NOT NULL,
                        dateJalali TEXT NOT NULL,
                        amount INTEGER NOT NULL,
                        dueDateJalali TEXT NOT NULL,
                        note TEXT NOT NULL,
                        createdAt INTEGER NOT NULL
                    )
                """.trimIndent())
                database.execSQL("""
                    CREATE TABLE IF NOT EXISTS worker_documents (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        workerId INTEGER NOT NULL,
                        title TEXT NOT NULL,
                        uri TEXT NOT NULL,
                        createdAt INTEGER NOT NULL
                    )
                """.trimIndent())
            }
        }

        private val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL("""
                    CREATE TABLE IF NOT EXISTS equipment_items (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        name TEXT NOT NULL,
                        category TEXT NOT NULL,
                        unit TEXT NOT NULL,
                        quantity INTEGER NOT NULL,
                        minimumQuantity INTEGER NOT NULL,
                        description TEXT NOT NULL,
                        createdAt INTEGER NOT NULL
                    )
                """.trimIndent())
                database.execSQL("""
                    CREATE TABLE IF NOT EXISTS equipment_movements (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        equipmentId INTEGER NOT NULL,
                        movementType TEXT NOT NULL,
                        quantity INTEGER NOT NULL,
                        dateJalali TEXT NOT NULL,
                        receiver TEXT NOT NULL,
                        reason TEXT NOT NULL,
                        note TEXT NOT NULL,
                        createdAt INTEGER NOT NULL
                    )
                """.trimIndent())
            }
        }

        private val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL("ALTER TABLE payments ADD COLUMN receiptUri TEXT NOT NULL DEFAULT ''")
            }
        }

        fun get(context: Context): AppDatabase =
            INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "karfarma_mbi.db"
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5)
                    .build()
                    .also { INSTANCE = it }
            }
    }
}
