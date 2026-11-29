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
            // Initial User Stats
            dao.insertOrUpdateUserStats(
                UserStatsEntity(
                    id = 1,
                    totalTasbeehCount = 245,
                    totalPagesRead = 148,
                    streakDays = 12,
                    dailyWirdTargetPages = 10,
                    todayWirdPagesRead = 4,
                    lastReadSurahNumber = 18,
                    lastReadSurahName = "الكهف",
                    lastReadAyahNumber = 1,
                    lastReadPageNumber = 293,
                    totalRadioListeningMinutes = 35,
                    totalKhatmatCount = 2,
                    lastActiveDateStr = "اليوم"
                )
            )

            // Initial Khatma
            dao.insertKhatma(
                KhatmaEntity(
                    id = 1,
                    title = "ختمة تدبر القرآن الكريم",
                    currentPagesRead = 293,
                    totalPages = 604,
                    startDate = System.currentTimeMillis() - (15L * 24 * 60 * 60 * 1000),
                    targetDays = 30,
                    isCompleted = false
                )
            )

            // Seed initial community questions and verified thoughtful answers
            val q1Id = dao.insertQuestion(
                CommunityQuestionEntity(
                    id = 1,
                    authorName = "أحمد عبد الله",
                    authorAvatarSeed = "ahmed",
                    title = "ما فضل قراءة سورة الكهف يوم الجمعة؟",
                    content = "السلام عليكم ورحمة الله، أرجو توضيح الأحاديث الواردة في فضل سورة الكهف يوم الجمعة ووقتها المستحب لقراءتها بالتفصيل وجزاكم الله خيراً.",
                    category = "تدبر قرآني",
                    timestamp = System.currentTimeMillis() - 3600000 * 5,
                    likesCount = 28,
                    isLikedByMe = true,
                    isSolved = true
                )
            )

            dao.insertAnswer(
                CommunityAnswerEntity(
                    id = 1,
                    questionId = q1Id,
                    authorName = "د. محمود الهلالي",
                    authorTitle = "أستاذ التفسير والحديث",
                    content = "وعليكم السلام ورحمة الله وبركاته.\nورد في فضلها أحاديث صحيحة منها قوله ﷺ: «من قرأ سورةَ الكهفِ في يومِ الجمعةِ أضاء له من النورِ ما بين الجمُعَتَينِ» (رواه الحاكم والبيهقي وصححه الألباني).\nويبدأ وقت قراءتها من غروب شمس يوم الخميس إلى غروب شمس يوم الجمعة.",
                    timestamp = System.currentTimeMillis() - 3600000 * 4,
                    likesCount = 34,
                    isLikedByMe = true,
                    isBestAnswer = true
                )
            )

            val q2Id = dao.insertQuestion(
                CommunityQuestionEntity(
                    id = 2,
                    authorName = "فاطمة الزهراء",
                    authorAvatarSeed = "fatima",
                    title = "كيف أحافظ على الخشوع وحضور القلب في صلاة الفجر؟",
                    content = "أواجه أحياناً تشتتاً في التركيز أثناء الصلاة بسبب النعاس أو الانشغال، ما هي النصائح العملية للحفاظ على السكينة والخشوع التام؟",
                    category = "فقه",
                    timestamp = System.currentTimeMillis() - 3600000 * 12,
                    likesCount = 42,
                    isLikedByMe = false,
                    isSolved = true
                )
            )

            dao.insertAnswer(
                CommunityAnswerEntity(
                    id = 2,
                    questionId = q2Id,
                    authorName = "الشيخ عبد الرحمن السالم",
                    authorTitle = "إمام وخطيب",
                    content = "بارك الله فيكِ حرصكِ. من أهم الأسباب:\n١. النوم المبكر وتجنب السهر.\n٢. إسباغ الوضوء والتأمل في معاني الأذكار قبيل الصلاة.\n٣. ترتيل الآيات بتمهل وتدبر معانيها.\n٤. استشعار الوقوف بين يدي الله عز وجل وأنها أول ما يُحاسب عليه العبد.",
                    timestamp = System.currentTimeMillis() - 3600000 * 10,
                    likesCount = 51,
                    isLikedByMe = true,
                    isBestAnswer = true
                )
            )

            val q3Id = dao.insertQuestion(
                CommunityQuestionEntity(
                    id = 3,
                    authorName = "محمد إبراهيم",
                    authorAvatarSeed = "mohamed",
                    title = "ما الفرق بين القراءات العشر والروايات؟",
                    content = "نسمع كثيراً عن رواية حفص عن عاصم، وورش عن نافع، والدوري عن أبي عمرو. هل هي قراءات مختلفة أم روايات من نفس القراءة؟",
                    category = "علوم القرآن",
                    timestamp = System.currentTimeMillis() - 3600000 * 24,
                    likesCount = 19,
                    isLikedByMe = false,
                    isSolved = false
                )
            )

            dao.insertAnswer(
                CommunityAnswerEntity(
                    id = 3,
                    questionId = q3Id,
                    authorName = "أ. ياسين التلمساني",
                    authorTitle = "مقرئ بالقراءات العشر",
                    content = "القراءة تنسب للإمام القارئ الأصلي (مثل الإمام نافع، أو الإمام عاصم)، والرواية تنسب للراوي الذي أخذ وتلقى عن القارئ (مثل قالون وورش عن نافع، وشعبة وحفص عن عاصم). فكل قارئ من الأئمة العشرة له راويان مشهوران.",
                    timestamp = System.currentTimeMillis() - 3600000 * 18,
                    likesCount = 22,
                    isLikedByMe = false,
                    isBestAnswer = false
                )
            )
        }
    }
}
