package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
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
        CommunityQuestionEntity::class,
        CommunityAnswerEntity::class,
        TasbeehLogEntity::class,
        FavoriteHadithEntity::class,
        PrayerSettingsEntity::class,
        CachedPrayerTimesEntity::class
    ],
    version = 3,
    exportSchema = false
)
abstract class TarteeliDatabase : RoomDatabase() {
    abstract fun tarteeliDao(): TarteeliDao

    companion object {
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
                .fallbackToDestructiveMigration()
                .build()
                INSTANCE = instance
                instance
            }
        }

    }
}
