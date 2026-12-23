package com.cs407.fridgelens.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.cs407.fridgelens.data.account.CurrentAccount

/**
 * The on-device copy of one account's fridge. Every account that signs in on
 * this phone gets its own database file, so signing out never deletes
 * anything (private items and changes not uploaded yet are still there when
 * that account signs back in) and a different account never sees them.
 */
@Database(
    entities = [ItemEntity::class, HouseholdEntity::class, MemberEntity::class, ActivityEntity::class],
    version = 4,
    exportSchema = true,
)
abstract class FridgeLensDatabase : RoomDatabase() {
    abstract fun itemDao(): ItemDao
    abstract fun householdDao(): HouseholdDao
    abstract fun activityDao(): ActivityDao

    companion object {
        /** Before accounts had their own files, everyone shared this one. */
        private const val SHARED_FILE = "fridgelens.db"

        private val instances = mutableMapOf<String, FridgeLensDatabase>()
        private var removedSharedFile = false

        /** Adds the activity table. Items and households are untouched, so nothing waiting to sync is lost. */
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `activity` (`id` TEXT NOT NULL, `householdId` TEXT, " +
                        "`actorUid` TEXT NOT NULL, `actorName` TEXT NOT NULL, `action` TEXT NOT NULL, " +
                        "`itemId` TEXT NOT NULL, `itemName` TEXT NOT NULL, `createdAt` INTEGER NOT NULL, " +
                        "`syncState` TEXT NOT NULL, PRIMARY KEY(`id`))"
                )
            }
        }

        /** Adds how many units Use one has taken off each item, so Insights can count them. */
        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `items` ADD COLUMN `usedUnits` INTEGER NOT NULL DEFAULT 0")
            }
        }

        /** Adds the version each item had when it last matched Firestore, so a clashing edit can be spotted. */
        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `items` ADD COLUMN `baseVersion` TEXT")
            }
        }

        fun fileName(uid: String): String = "fridgelens-$uid.db"

        /** The database of whoever is signed in right now. */
        fun get(context: Context): FridgeLensDatabase = forUser(context, CurrentAccount.uidOrSignedOut())

        @Synchronized
        fun forUser(context: Context, uid: String): FridgeLensDatabase {
            val app = context.applicationContext
            if (!removedSharedFile) {
                // Its rows could belong to any account that used the phone, so
                // nobody inherits them; shared items come back from Firestore.
                app.deleteDatabase(SHARED_FILE)
                removedSharedFile = true
            }
            return instances.getOrPut(uid) {
                Room.databaseBuilder(app, FridgeLensDatabase::class.java, fileName(uid))
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4)
                    .build()
            }
        }
    }
}
