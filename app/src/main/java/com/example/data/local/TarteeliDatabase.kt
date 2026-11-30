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
                        CoroutineScope(Dispatchers.IO).launch {
                            INSTANCE?.let { database ->
                                populateInitialData(database.tarteeliDao())
                            }
                        }
                    }
                })
                .fallbackToDestructiveMigration()
                .build()
                INSTANCE = instance
                instance
            }
        }

        private suspend fun populateInitialData(dao: TarteeliDao) {
            // New users start with their own real progress, not demo activity.
            dao.insertOrUpdateUserStats(UserStatsEntity(streakDays = 0))
        }
    }
}
