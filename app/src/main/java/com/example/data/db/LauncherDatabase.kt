package com.example.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        LauncherPageEntity::class,
        FolderEntity::class,
        FolderItemEntity::class,
        HomeItemEntity::class,
        DrawerTabEntity::class,
        DrawerTabAppEntity::class,
        AppMetaEntity::class
    ],
    version = 6,
    exportSchema = false
)
abstract class LauncherDatabase : RoomDatabase() {
    abstract fun launcherDao(): LauncherDao

    companion object {
        @Volatile
        private var instance: LauncherDatabase? = null

        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE home_items ADD COLUMN appWidgetId INTEGER")
                db.execSQL("ALTER TABLE home_items ADD COLUMN spanX INTEGER NOT NULL DEFAULT 1")
                db.execSQL("ALTER TABLE home_items ADD COLUMN spanY INTEGER NOT NULL DEFAULT 1")
            }
        }

        private val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `drawer_tabs` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `title` TEXT NOT NULL, `sortOrder` INTEGER NOT NULL)"
                )
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `drawer_tab_apps` (`tabId` INTEGER NOT NULL, `componentKey` TEXT NOT NULL, PRIMARY KEY(`tabId`, `componentKey`), FOREIGN KEY(`tabId`) REFERENCES `drawer_tabs`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE )"
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_drawer_tab_apps_tabId` ON `drawer_tab_apps` (`tabId`)"
                )
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `app_meta` (`componentKey` TEXT NOT NULL, `customLabel` TEXT, `isFavorite` INTEGER NOT NULL, `isHidden` INTEGER NOT NULL, PRIMARY KEY(`componentKey`))"
                )
            }
        }

        private val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `app_meta` ADD COLUMN `customIconPackPkg` TEXT")
                db.execSQL("ALTER TABLE `app_meta` ADD COLUMN `customIconName` TEXT")
            }
        }

        private val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `app_meta` ADD COLUMN `swipeUpComponentKey` TEXT")
                db.execSQL("ALTER TABLE `app_meta` ADD COLUMN `launchCount` INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE `app_meta` ADD COLUMN `lastLaunchedAt` INTEGER NOT NULL DEFAULT 0")
            }
        }

        private val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `folders` ADD COLUMN `style` TEXT NOT NULL DEFAULT 'GRID'")
                db.execSQL("ALTER TABLE `folders` ADD COLUMN `tint` TEXT NOT NULL DEFAULT 'DEFAULT'")
                db.execSQL("ALTER TABLE `folders` ADD COLUMN `isCoverMode` INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE `folders` ADD COLUMN `isPinnedInSearch` INTEGER NOT NULL DEFAULT 0")
            }
        }

        fun getInstance(context: Context): LauncherDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    LauncherDatabase::class.java,
                    "slate_launcher.db"
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5, MIGRATION_5_6)
                    .build()
                    .also { instance = it }
            }
        }
    }
}
