package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

@Database(
    entities = [
        UserStatsEntity::class,
        BookmarkEntity::class,
        KhatmaEntity::class,
        FavoriteTrackEntity::class,
        TasbeehLogEntity::class,
        FavoriteHadithEntity::class,
        PrayerSettingsEntity::class,
        CachedPrayerTimesEntity::class
    ],
    version = 4,
    exportSchema = false
)
abstract class TarteeliDatabase : RoomDatabase() {
    abstract fun tarteeliDao(): TarteeliDao

    companion object {
        /** شيلنا قسم «الأسئلة الدينية» فبنمسح جدولينه بس، وباقي بيانات المستخدم زي ما هي. */
        private val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("DROP TABLE IF EXISTS community_questions")
                db.execSQL("DROP TABLE IF EXISTS community_answers")
            }
        }

        @Volatile
        private var INSTANCE: TarteeliDatabase? = null

        fun getDatabase(context: Context): TarteeliDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    TarteeliDatabase::class.java,
                    "tarteeli_database"
                )
                .addCallback(object : Callback() {
                    override fun onCreate(db: SupportSQLiteDatabase) {
                        super.onCreate(db)
                        db.execSQL("""INSERT OR IGNORE INTO user_stats
                            (id,totalTasbeehCount,totalPagesRead,streakDays,dailyWirdTargetPages,todayWirdPagesRead,lastReadSurahNumber,lastReadSurahName,lastReadAyahNumber,lastReadPageNumber,totalRadioListeningMinutes,totalKhatmatCount,lastActiveDateStr)
                            VALUES (1,0,0,0,10,0,1,'الفاتحة',1,1,0,0,'')""")
                    }
                })
                .addMigrations(MIGRATION_3_4)
                .fallbackToDestructiveMigration()
                .build()
                INSTANCE = instance
                instance
            }
        }

    }
}
