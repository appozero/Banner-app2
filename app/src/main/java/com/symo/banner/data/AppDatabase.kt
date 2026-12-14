package com.symo.banner.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.symo.banner.data.dao.CropPresetDao
import com.symo.banner.data.dao.ProjectDao
import com.symo.banner.data.entity.BannerProjectEntity
import com.symo.banner.data.entity.CropPresetEntity

@Database(
    entities = [BannerProjectEntity::class, CropPresetEntity::class],
    version = 4,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun projectDao(): ProjectDao
    abstract fun cropPresetDao(): CropPresetDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE banner_projects ADD COLUMN centerLastRow INTEGER NOT NULL DEFAULT 1")
                db.execSQL("ALTER TABLE banner_projects ADD COLUMN textOverlayMode TEXT NOT NULL DEFAULT 'NONE'")
                db.execSQL("ALTER TABLE banner_projects ADD COLUMN unifiedText TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE banner_projects ADD COLUMN bannerTextPosition TEXT NOT NULL DEFAULT 'BOTTOM_FOOTER'")
                db.execSQL("ALTER TABLE banner_projects ADD COLUMN perImageTextPosition TEXT NOT NULL DEFAULT 'BOTTOM_STRIP'")
                db.execSQL("ALTER TABLE banner_projects ADD COLUMN textBadgeColorHex TEXT NOT NULL DEFAULT '#18181B'")
                db.execSQL("ALTER TABLE banner_projects ADD COLUMN textScale REAL NOT NULL DEFAULT 1.0")
                db.execSQL("ALTER TABLE banner_projects ADD COLUMN perImageTextsJson TEXT NOT NULL DEFAULT ''")
            }
        }

        private val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE banner_projects ADD COLUMN isTextBold INTEGER NOT NULL DEFAULT 1")
            }
        }

        private val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE banner_projects ADD COLUMN badgePosX REAL NOT NULL DEFAULT 0.5")
                db.execSQL("ALTER TABLE banner_projects ADD COLUMN badgePosY REAL NOT NULL DEFAULT 0.9")
            }
        }

        fun getDatabase(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "store_banner_maker_db"
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4)
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
