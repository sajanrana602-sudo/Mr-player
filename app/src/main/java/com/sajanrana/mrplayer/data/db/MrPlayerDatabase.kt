package com.sajanrana.mrplayer.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        LibraryItemEntity::class,
        BookmarkEntity::class,
        PlaylistEntity::class,
        PlaylistItemEntity::class
    ],
    version = 3,
    exportSchema = true
)
abstract class MrPlayerDatabase : RoomDatabase() {
    abstract fun libraryDao(): LibraryDao
    abstract fun bookmarkDao(): BookmarkDao
    abstract fun playlistDao(): PlaylistDao

    companion object {
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `library` ADD COLUMN `sourceType` TEXT NOT NULL DEFAULT 'MEDIASTORE'")
                db.execSQL("ALTER TABLE `library` ADD COLUMN `isOsHidden` INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE `library` ADD COLUMN `externalSubtitleUri` TEXT")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_library_sourceType` ON `library` (`sourceType`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_library_isOsHidden` ON `library` (`isOsHidden`)")
            }
        }

        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `library` ADD COLUMN `width` INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE `library` ADD COLUMN `height` INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE `library` ADD COLUMN `fps` REAL NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE `library` ADD COLUMN `extension` TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE `library` ADD COLUMN `addedAt` INTEGER NOT NULL DEFAULT 0")
            }
        }

        @Volatile
        private var INSTANCE: MrPlayerDatabase? = null

        fun get(context: Context): MrPlayerDatabase =
            INSTANCE ?: synchronized(this) {
                Room.databaseBuilder(
                    context.applicationContext,
                    MrPlayerDatabase::class.java,
                    "mr_player.db"
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3)
                    .build()
                    .also { INSTANCE = it }
            }
    }
}
