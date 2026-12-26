package com.islamencyclopedia.app.data.db

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "surahs")
data class SurahEntity(
    @PrimaryKey val number: Int,
    val nameArabic: String,
    val nameEnglish: String,
    val nameFrench: String,
    val revelationType: String,
    val ayahCount: Int,
    val juzStart: Int
)

@Entity(
    tableName = "ayahs",
    indices = [Index(value = ["surahNumber", "ayahNumber"])]
)
data class AyahEntity(
    @PrimaryKey val id: Int,
    val surahNumber: Int,
    val ayahNumber: Int,
    val textUthmani: String,
    val textClean: String,
    val juz: Int,
    val page: Int,
    val hizbQuarter: Int,
    val sajda: Int
)

@Entity(
    tableName = "warsh_ayahs",
    indices = [
        Index(value = ["surahNumber", "ayahNumber"]),
        Index(value = ["page"])
    ]
)
data class WarshAyahEntity(
    @PrimaryKey val id: Int,
    val surahNumber: Int,
    val ayahNumber: Int,
    val textWarsh: String,
    val textClean: String,
    val juz: Int,
    val page: Int
)

@Entity(
    tableName = "tafsir_entries",
    indices = [Index(value = ["sourceKey", "surahNumber", "ayahNumber"])]
)
data class TafsirEntryEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val sourceKey: String,
    val surahNumber: Int,
    val ayahNumber: Int,
    val text: String
)

@Entity(
    tableName = "asbab_nuzul",
    indices = [Index(value = ["surahNumber", "ayahNumber"])]
)
data class AsbabNuzulEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val surahNumber: Int,
    val ayahNumber: Int,
    val title: String,
    val narration: String,
    val source: String
)

@Entity(tableName = "hadith_collections")
data class HadithCollectionEntity(
    @PrimaryKey val slug: String,
    val titleArabic: String,
    val titleEnglish: String,
    val titleFrench: String,
    val authorArabic: String,
    val descriptionArabic: String,
    val totalCount: Int,
    val isFullyDownloaded: Int
)

@Entity(
    tableName = "hadiths",
    indices = [Index(value = ["collectionSlug"])]
)
data class HadithEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val collectionSlug: String,
    val hadithNumber: Int,
    val chapterArabic: String,
    val narratorArabic: String,
    val textArabic: String,
    val textClean: String,
    val gradeArabic: String,
    val graderName: String,
    val sharhArabic: String,
    val referenceText: String
)

@Entity(tableName = "articles")
data class ArticleEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val sectionKey: String,
    val categoryArabic: String,
    val level: String,
    val orderIndex: Int,
    val titleArabic: String,
    val summaryArabic: String,
    val contentArabic: String,
    val evidenceArabic: String,
    val sourceReference: String,
    val isUserCreated: Int
)

@Entity(tableName = "allah_names")
data class AllahNameEntity(
    @PrimaryKey val id: Int,
    val nameArabic: String,
    val transliteration: String,
    val meaningArabic: String,
    val meaningEnglish: String,
    val evidenceArabic: String,
    val reflectionArabic: String
)

@Entity(tableName = "learning_lessons")
data class LearningLessonEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val levelNumber: Int,
    val levelTitleArabic: String,
    val orderIndex: Int,
    val titleArabic: String,
    val durationMinutes: Int,
    val objectivesArabic: String,
    val contentArabic: String,
    val stepsArabic: String,
    val evidenceArabic: String,
    val sourceReference: String,
    val checkQuestion: String,
    val checkOptionsJson: String,
    val checkCorrectIndex: Int
)

@Entity(tableName = "fiqh_comparisons")
data class FiqhComparisonEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val chapterKey: String,
    val chapterArabic: String,
    val issueTitleArabic: String,
    val summaryArabic: String,
    val hanafiView: String,
    val malikiView: String,
    val shafiiView: String,
    val hanbaliView: String,
    val evidenceArabic: String,
    val reasonOfDifference: String,
    val sourceReference: String
)

@Entity(tableName = "prophet_stories")
data class ProphetStoryEntity(
    @PrimaryKey val id: Int,
    val orderIndex: Int,
    val nameArabic: String,
    val titleArabic: String,
    val eraArabic: String,
    val summaryArabic: String,
    val storyContentArabic: String,
    val quranVersesArabic: String,
    val hadithReferencesArabic: String,
    val lessonsLearnedArabic: String,
    val sourceReference: String
)

@Entity(tableName = "adhkar")
data class DhikrEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val categoryKey: String,
    val categoryArabic: String,
    val titleArabic: String,
    val textArabic: String,
    val repeatCount: Int,
    val virtueArabic: String,
    val sourceReference: String,
    val orderIndex: Int
)

@Entity(tableName = "qa_items")
data class QaItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val categoryArabic: String,
    val questionArabic: String,
    val answerArabic: String,
    val evidenceArabic: String,
    val differencesArabic: String,
    val sourceReference: String,
    val isUserCreated: Int
)

@Entity(tableName = "quiz_questions")
data class QuizQuestionEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val categoryKey: String,
    val categoryArabic: String,
    val difficulty: String,
    val questionArabic: String,
    val optionsJson: String,
    val correctIndex: Int,
    val explanationArabic: String,
    val sourceReference: String,
    val isUserCreated: Int
)

@Entity(tableName = "bookmarks")
data class BookmarkEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val itemType: String,
    val itemKey: String,
    val title: String,
    val subtitle: String,
    val createdAt: Long
)

@Entity(tableName = "reading_history")
data class ReadingHistoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val itemType: String,
    val itemKey: String,
    val title: String,
    val subtitle: String,
    val visitedAt: Long
)

@Entity(tableName = "user_progress")
data class UserProgressEntity(
    @PrimaryKey val progressKey: String,
    val itemType: String,
    val completedCount: Int,
    val targetCount: Int,
    val isCompleted: Int,
    val updatedAt: Long
)

@Entity(tableName = "quiz_attempts")
data class QuizAttemptEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val categoryKey: String,
    val difficulty: String,
    val score: Int,
    val totalQuestions: Int,
    val pointsEarned: Int,
    val attemptedAt: Long
)

@Entity(tableName = "achievements")
data class AchievementEntity(
    @PrimaryKey val code: String,
    val titleArabic: String,
    val descriptionArabic: String,
    val points: Int,
    val unlockedAt: Long
)

@Entity(tableName = "download_records")
data class DownloadRecordEntity(
    @PrimaryKey val downloadKey: String,
    val downloadType: String,
    val titleArabic: String,
    val status: String,
    val sizeBytes: Long,
    val updatedAt: Long
)
