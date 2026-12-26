package com.islamencyclopedia.app.data.db

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface QuranDao {
    @Query("SELECT * FROM surahs ORDER BY number ASC")
    fun getAllSurahs(): Flow<List<SurahEntity>>

    @Query("SELECT * FROM surahs WHERE number = :number LIMIT 1")
    suspend fun getSurah(number: Int): SurahEntity?

    @Query("SELECT * FROM ayahs WHERE surahNumber = :surahNumber ORDER BY ayahNumber ASC")
    suspend fun getAyahsBySurah(surahNumber: Int): List<AyahEntity>

    @Query("SELECT * FROM ayahs WHERE id = :globalId LIMIT 1")
    suspend fun getAyahByGlobalId(globalId: Int): AyahEntity?

    @Query("SELECT * FROM ayahs WHERE textClean LIKE '%' || :query || '%' LIMIT 80")
    suspend fun searchAyahs(query: String): List<AyahEntity>

    @Query("SELECT * FROM ayahs WHERE juz = :juz ORDER BY id ASC")
    suspend fun getAyahsByJuz(juz: Int): List<AyahEntity>

    @Query("SELECT * FROM warsh_ayahs WHERE surahNumber = :surahNumber ORDER BY ayahNumber ASC")
    suspend fun getWarshAyahsBySurah(surahNumber: Int): List<WarshAyahEntity>

    @Query("SELECT * FROM warsh_ayahs WHERE page = :page ORDER BY id ASC")
    suspend fun getWarshAyahsByPage(page: Int): List<WarshAyahEntity>

    @Query("SELECT * FROM warsh_ayahs WHERE textClean LIKE '%' || :query || '%' LIMIT 80")
    suspend fun searchWarshAyahs(query: String): List<WarshAyahEntity>

    @Query("SELECT page FROM warsh_ayahs WHERE surahNumber = :surahNumber ORDER BY ayahNumber ASC LIMIT 1")
    suspend fun getWarshStartPageForSurah(surahNumber: Int): Int?

    @Query("SELECT COUNT(*) FROM warsh_ayahs")
    suspend fun countWarshAyahs(): Int

    @Query("SELECT * FROM tafsir_entries WHERE sourceKey = :sourceKey AND surahNumber = :surahNumber AND ayahNumber = :ayahNumber LIMIT 1")
    suspend fun getTafsir(sourceKey: String, surahNumber: Int, ayahNumber: Int): TafsirEntryEntity?

    @Query("SELECT COUNT(*) FROM tafsir_entries WHERE sourceKey = :sourceKey AND surahNumber = :surahNumber")
    suspend fun countTafsirForSurah(sourceKey: String, surahNumber: Int): Int

    @Query("SELECT COUNT(DISTINCT surahNumber) FROM tafsir_entries WHERE sourceKey = :sourceKey")
    suspend fun countCachedSurahsForTafsir(sourceKey: String): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTafsirEntries(entries: List<TafsirEntryEntity>)

    @Query("DELETE FROM tafsir_entries WHERE sourceKey = :sourceKey AND sourceKey != 'ar-tafsir-muyassar'")
    suspend fun deleteTafsirBook(sourceKey: String)

    @Query("SELECT * FROM asbab_nuzul WHERE surahNumber = :surahNumber AND (ayahNumber = :ayahNumber OR ayahNumber = 1) ORDER BY CASE WHEN ayahNumber = :ayahNumber THEN 0 ELSE 1 END LIMIT 3")
    suspend fun getAsbabForAyah(surahNumber: Int, ayahNumber: Int): List<AsbabNuzulEntity>

    @Query("SELECT * FROM asbab_nuzul WHERE surahNumber = :surahNumber ORDER BY ayahNumber ASC")
    suspend fun getAsbabForSurah(surahNumber: Int): List<AsbabNuzulEntity>

    @Query("SELECT COUNT(*) FROM ayahs")
    suspend fun countAyahs(): Int

    @Query("SELECT COUNT(*) FROM tafsir_entries")
    suspend fun countTafsirs(): Int
}

@Dao
interface HadithDao {
    @Query("SELECT * FROM hadith_collections ORDER BY CASE WHEN slug='ara-nawawi' THEN 0 ELSE 1 END, slug ASC")
    fun getCollections(): Flow<List<HadithCollectionEntity>>

    @Query("SELECT * FROM hadiths WHERE collectionSlug = :slug ORDER BY hadithNumber ASC")
    suspend fun getHadithsByCollection(slug: String): List<HadithEntity>

    @Query("SELECT * FROM hadiths WHERE id = :id LIMIT 1")
    suspend fun getHadithById(id: Int): HadithEntity?

    @Query("SELECT COUNT(*) FROM hadiths WHERE collectionSlug = :slug")
    suspend fun countHadithsInCollection(slug: String): Int

    @Query("SELECT COUNT(*) FROM hadiths")
    suspend fun countAllHadiths(): Int

    @Query("SELECT * FROM hadiths WHERE textClean LIKE '%' || :query || '%' OR narratorArabic LIKE '%' || :query || '%' OR chapterArabic LIKE '%' || :query || '%' LIMIT 80")
    suspend fun searchHadiths(query: String): List<HadithEntity>

    @Query("DELETE FROM hadiths WHERE collectionSlug = :slug")
    suspend fun clearCollection(slug: String)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertHadiths(items: List<HadithEntity>)

    @Query("UPDATE hadith_collections SET isFullyDownloaded = :downloaded, totalCount = :count WHERE slug = :slug")
    suspend fun updateCollectionStatus(slug: String, downloaded: Int, count: Int)
}

@Dao
interface ContentDao {
    @Query("SELECT * FROM articles WHERE sectionKey = :sectionKey ORDER BY orderIndex ASC, id ASC")
    fun getArticlesBySection(sectionKey: String): Flow<List<ArticleEntity>>

    @Query("SELECT * FROM articles WHERE titleArabic LIKE '%' || :query || '%' OR summaryArabic LIKE '%' || :query || '%' OR contentArabic LIKE '%' || :query || '%' LIMIT 50")
    suspend fun searchArticles(query: String): List<ArticleEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertArticle(article: ArticleEntity): Long

    @Query("DELETE FROM articles WHERE id = :id AND isUserCreated = 1")
    suspend fun deleteUserArticle(id: Int)

    @Query("SELECT * FROM articles WHERE isUserCreated = 1 ORDER BY id DESC")
    fun getUserArticles(): Flow<List<ArticleEntity>>

    @Query("SELECT COUNT(*) FROM articles WHERE sectionKey = :sectionKey")
    suspend fun countArticles(sectionKey: String): Int

    @Query("SELECT * FROM allah_names ORDER BY id ASC")
    fun getAllAllahNames(): Flow<List<AllahNameEntity>>

    @Query("SELECT * FROM learning_lessons ORDER BY levelNumber ASC, orderIndex ASC")
    fun getAllLessons(): Flow<List<LearningLessonEntity>>

    @Query("SELECT * FROM fiqh_comparisons ORDER BY chapterKey ASC, id ASC")
    fun getAllFiqhComparisons(): Flow<List<FiqhComparisonEntity>>

    @Query("SELECT * FROM prophet_stories ORDER BY orderIndex ASC")
    fun getAllProphetStories(): Flow<List<ProphetStoryEntity>>

    @Query("SELECT * FROM prophet_stories WHERE nameArabic LIKE '%' || :query || '%' OR titleArabic LIKE '%' || :query || '%' OR summaryArabic LIKE '%' || :query || '%' LIMIT 25")
    suspend fun searchProphets(query: String): List<ProphetStoryEntity>

    @Query("SELECT * FROM adhkar ORDER BY orderIndex ASC")
    fun getAllAdhkar(): Flow<List<DhikrEntity>>

    @Query("SELECT * FROM adhkar WHERE categoryKey = :categoryKey ORDER BY orderIndex ASC")
    fun getAdhkarByCategory(categoryKey: String): Flow<List<DhikrEntity>>

    @Query("SELECT * FROM adhkar WHERE titleArabic LIKE '%' || :query || '%' OR textArabic LIKE '%' || :query || '%' LIMIT 40")
    suspend fun searchAdhkar(query: String): List<DhikrEntity>

    @Query("SELECT * FROM qa_items ORDER BY id DESC")
    fun getAllQaItems(): Flow<List<QaItemEntity>>

    @Query("SELECT * FROM qa_items WHERE questionArabic LIKE '%' || :query || '%' OR answerArabic LIKE '%' || :query || '%' LIMIT 40")
    suspend fun searchQa(query: String): List<QaItemEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertQaItem(item: QaItemEntity): Long

    @Query("DELETE FROM qa_items WHERE id = :id AND isUserCreated = 1")
    suspend fun deleteUserQa(id: Int)

    @Query("SELECT * FROM qa_items WHERE isUserCreated = 1 ORDER BY id DESC")
    fun getUserQaItems(): Flow<List<QaItemEntity>>

    @Query("SELECT * FROM quiz_questions ORDER BY id ASC")
    fun getAllQuizQuestions(): Flow<List<QuizQuestionEntity>>

    @Query("SELECT * FROM quiz_questions WHERE (:categoryKey = 'all' OR categoryKey = :categoryKey) AND (:difficulty = 'all' OR difficulty = :difficulty) ORDER BY RANDOM() LIMIT :limit")
    suspend fun getQuizSession(categoryKey: String, difficulty: String, limit: Int): List<QuizQuestionEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertQuizQuestion(q: QuizQuestionEntity): Long

    @Query("DELETE FROM quiz_questions WHERE id = :id AND isUserCreated = 1")
    suspend fun deleteUserQuiz(id: Int)

    @Query("SELECT * FROM quiz_questions WHERE isUserCreated = 1 ORDER BY id DESC")
    fun getUserQuizQuestions(): Flow<List<QuizQuestionEntity>>

    @Query("SELECT COUNT(*) FROM qa_items")
    suspend fun countQa(): Int

    @Query("SELECT COUNT(*) FROM quiz_questions")
    suspend fun countQuiz(): Int

    @Query("SELECT COUNT(*) FROM prophet_stories")
    suspend fun countProphets(): Int

    @Query("SELECT COUNT(*) FROM allah_names")
    suspend fun countAllahNames(): Int

    @Query("SELECT COUNT(*) FROM learning_lessons")
    suspend fun countLessons(): Int

    @Query("SELECT COUNT(*) FROM fiqh_comparisons")
    suspend fun countFiqhComparisons(): Int

    @Query("SELECT COUNT(*) FROM adhkar")
    suspend fun countAdhkar(): Int
}

@Dao
interface UserDataDao {
    @Query("SELECT * FROM bookmarks ORDER BY createdAt DESC")
    fun getBookmarks(): Flow<List<BookmarkEntity>>

    @Query("SELECT * FROM bookmarks WHERE itemType = :itemType AND itemKey = :itemKey LIMIT 1")
    suspend fun findBookmark(itemType: String, itemKey: String): BookmarkEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBookmark(b: BookmarkEntity)

    @Delete
    suspend fun deleteBookmark(b: BookmarkEntity)

    @Query("DELETE FROM bookmarks WHERE itemType = :itemType AND itemKey = :itemKey")
    suspend fun deleteBookmarkByKey(itemType: String, itemKey: String)

    @Query("SELECT COUNT(*) FROM bookmarks")
    suspend fun countBookmarks(): Int

    @Query("SELECT * FROM reading_history ORDER BY visitedAt DESC LIMIT 100")
    fun getHistory(): Flow<List<ReadingHistoryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertHistory(h: ReadingHistoryEntity)

    @Query("DELETE FROM reading_history WHERE itemType = :itemType AND itemKey = :itemKey")
    suspend fun deleteHistoryByKey(itemType: String, itemKey: String)

    @Query("DELETE FROM reading_history")
    suspend fun clearHistory()

    @Query("SELECT * FROM user_progress")
    fun getAllProgress(): Flow<List<UserProgressEntity>>

    @Query("SELECT * FROM user_progress WHERE progressKey = :key LIMIT 1")
    suspend fun getProgress(key: String): UserProgressEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertProgress(p: UserProgressEntity)

    @Query("SELECT * FROM quiz_attempts ORDER BY attemptedAt DESC")
    fun getQuizAttempts(): Flow<List<QuizAttemptEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertQuizAttempt(attempt: QuizAttemptEntity)

    @Query("SELECT COALESCE(SUM(pointsEarned), 0) FROM quiz_attempts")
    fun getTotalQuizPoints(): Flow<Int>

    @Query("SELECT * FROM achievements ORDER BY unlockedAt DESC, points ASC")
    fun getAchievements(): Flow<List<AchievementEntity>>

    @Query("SELECT * FROM achievements WHERE code = :code LIMIT 1")
    suspend fun getAchievement(code: String): AchievementEntity?

    @Query("UPDATE achievements SET unlockedAt = :unlockedAt WHERE code = :code AND unlockedAt = 0")
    suspend fun unlockAchievement(code: String, unlockedAt: Long)

    @Query("SELECT * FROM download_records ORDER BY updatedAt DESC")
    fun getDownloadRecords(): Flow<List<DownloadRecordEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertDownloadRecord(record: DownloadRecordEntity)

    @Query("DELETE FROM download_records WHERE downloadKey = :key")
    suspend fun deleteDownloadRecord(key: String)
}
