package com.islamencyclopedia.app.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        SurahEntity::class,
        AyahEntity::class,
        WarshAyahEntity::class,
        TafsirEntryEntity::class,
        AsbabNuzulEntity::class,
        HadithCollectionEntity::class,
        HadithEntity::class,
        ArticleEntity::class,
        AllahNameEntity::class,
        LearningLessonEntity::class,
        FiqhComparisonEntity::class,
        ProphetStoryEntity::class,
        DhikrEntity::class,
        QaItemEntity::class,
        QuizQuestionEntity::class,
        BookmarkEntity::class,
        ReadingHistoryEntity::class,
        UserProgressEntity::class,
        QuizAttemptEntity::class,
        AchievementEntity::class,
        DownloadRecordEntity::class
    ],
    version = 2,
    exportSchema = true
)
abstract class EncyclopediaDatabase : RoomDatabase() {
    abstract fun quranDao(): QuranDao
    abstract fun hadithDao(): HadithDao
    abstract fun contentDao(): ContentDao
    abstract fun userDataDao(): UserDataDao

    companion object {
        @Volatile
        private var INSTANCE: EncyclopediaDatabase? = null

        fun getInstance(context: Context): EncyclopediaDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    EncyclopediaDatabase::class.java,
                    "islam_encyclopedia.db"
                )
                    .createFromAsset("databases/islam_encyclopedia.db")
                    .fallbackToDestructiveMigration()
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
