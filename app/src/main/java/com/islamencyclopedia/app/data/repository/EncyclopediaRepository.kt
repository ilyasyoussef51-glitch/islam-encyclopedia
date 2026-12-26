package com.islamencyclopedia.app.data.repository

import com.islamencyclopedia.app.data.db.*
import com.islamencyclopedia.app.data.download.ContentDownloadManager
import com.islamencyclopedia.app.domain.ArabicTextNormalizer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

data class GlobalSearchResult(
    val id: String,
    val type: String, // quran, hadith, article, prophet, dhikr, qa
    val typeLabelArabic: String,
    val title: String,
    val snippet: String,
    val routeTarget: String
)

data class EncyclopediaStats(
    val ayahs: Int = 6236,
    val warshAyahs: Int = 6214,
    val tafsirs: Int = 0,
    val hadiths: Int = 0,
    val aqeedah: Int = 0,
    val fiqh: Int = 0,
    val fiqhComparisons: Int = 0,
    val seerah: Int = 0,
    val history: Int = 0,
    val prophets: Int = 0,
    val allahNames: Int = 0,
    val lessons: Int = 0,
    val adhkar: Int = 0,
    val qa: Int = 0,
    val quiz: Int = 0
)

class EncyclopediaRepository(
    val db: EncyclopediaDatabase,
    val downloadManager: ContentDownloadManager
) {
    private val quranDao = db.quranDao()
    private val hadithDao = db.hadithDao()
    private val contentDao = db.contentDao()
    private val userDataDao = db.userDataDao()

    // Quran (Hafs & Warsh)
    fun observeSurahs(): Flow<List<SurahEntity>> = quranDao.getAllSurahs()
    suspend fun getSurah(number: Int): SurahEntity? = quranDao.getSurah(number)
    suspend fun getAyahsBySurah(number: Int): List<AyahEntity> = quranDao.getAyahsBySurah(number)
    suspend fun getAyahByGlobalId(id: Int): AyahEntity? = quranDao.getAyahByGlobalId(id)
    suspend fun getAyahsByJuz(juz: Int): List<AyahEntity> = quranDao.getAyahsByJuz(juz)
    suspend fun searchAyahs(query: String): List<AyahEntity> =
        quranDao.searchAyahs(ArabicTextNormalizer.normalize(query))

    suspend fun getWarshAyahsBySurah(number: Int): List<WarshAyahEntity> =
        quranDao.getWarshAyahsBySurah(number)
    suspend fun getWarshAyahsByPage(page: Int): List<WarshAyahEntity> =
        quranDao.getWarshAyahsByPage(page)
    suspend fun getWarshStartPageForSurah(number: Int): Int =
        quranDao.getWarshStartPageForSurah(number) ?: 1
    suspend fun searchWarshAyahs(query: String): List<WarshAyahEntity> =
        quranDao.searchWarshAyahs(ArabicTextNormalizer.normalize(query))

    suspend fun getTafsirWithOnDemandFetch(sourceKey: String, surah: Int, ayah: Int): String? {
        quranDao.getTafsir(sourceKey, surah, ayah)?.let { return it.text }
        val fetched = downloadManager.fetchAndCacheTafsirSurah(sourceKey, surah)
        return if (fetched) quranDao.getTafsir(sourceKey, surah, ayah)?.text else null
    }

    suspend fun countCachedSurahsForTafsir(sourceKey: String): Int =
        quranDao.countCachedSurahsForTafsir(sourceKey)

    suspend fun getAsbabForAyah(surah: Int, ayah: Int): List<AsbabNuzulEntity> =
        quranDao.getAsbabForAyah(surah, ayah)

    // Hadith
    fun observeHadithCollections(): Flow<List<HadithCollectionEntity>> = hadithDao.getCollections()
    suspend fun getHadithsByCollection(slug: String): List<HadithEntity> =
        hadithDao.getHadithsByCollection(slug)
    suspend fun getHadithById(id: Int): HadithEntity? = hadithDao.getHadithById(id)
    suspend fun countHadithsInCollection(slug: String): Int = hadithDao.countHadithsInCollection(slug)
    suspend fun searchHadiths(query: String): List<HadithEntity> =
        hadithDao.searchHadiths(ArabicTextNormalizer.normalize(query))

    // Encyclopedia Content
    fun observeArticles(sectionKey: String): Flow<List<ArticleEntity>> =
        contentDao.getArticlesBySection(sectionKey)
    fun observeUserArticles(): Flow<List<ArticleEntity>> = contentDao.getUserArticles()
    suspend fun addArticle(article: ArticleEntity): Long = contentDao.insertArticle(article)
    suspend fun deleteUserArticle(id: Int) = contentDao.deleteUserArticle(id)

    fun observeAllahNames(): Flow<List<AllahNameEntity>> = contentDao.getAllAllahNames()
    fun observeLessons(): Flow<List<LearningLessonEntity>> = contentDao.getAllLessons()
    fun observeFiqhComparisons(): Flow<List<FiqhComparisonEntity>> = contentDao.getAllFiqhComparisons()
    fun observeProphetStories(): Flow<List<ProphetStoryEntity>> = contentDao.getAllProphetStories()
    fun observeAdhkar(): Flow<List<DhikrEntity>> = contentDao.getAllAdhkar()
    fun observeQaItems(): Flow<List<QaItemEntity>> = contentDao.getAllQaItems()
    fun observeUserQaItems(): Flow<List<QaItemEntity>> = contentDao.getUserQaItems()
    suspend fun addQaItem(item: QaItemEntity): Long = contentDao.insertQaItem(item)
    suspend fun deleteUserQa(id: Int) = contentDao.deleteUserQa(id)

    fun observeUserQuizQuestions(): Flow<List<QuizQuestionEntity>> = contentDao.getUserQuizQuestions()
    suspend fun getQuizSession(categoryKey: String, difficulty: String, limit: Int): List<QuizQuestionEntity> =
        contentDao.getQuizSession(categoryKey, difficulty, limit)
    suspend fun addQuizQuestion(q: QuizQuestionEntity): Long = contentDao.insertQuizQuestion(q)
    suspend fun deleteUserQuiz(id: Int) = contentDao.deleteUserQuiz(id)

    // User State
    fun observeBookmarks(): Flow<List<BookmarkEntity>> = userDataDao.getBookmarks()
    suspend fun isBookmarked(itemType: String, itemKey: String): Boolean =
        userDataDao.findBookmark(itemType, itemKey) != null

    suspend fun toggleBookmark(itemType: String, itemKey: String, title: String, subtitle: String): Boolean {
        val existing = userDataDao.findBookmark(itemType, itemKey)
        return if (existing != null) {
            userDataDao.deleteBookmark(existing)
            false
        } else {
            userDataDao.insertBookmark(
                BookmarkEntity(
                    itemType = itemType,
                    itemKey = itemKey,
                    title = title,
                    subtitle = subtitle,
                    createdAt = System.currentTimeMillis()
                )
            )
            if (itemType == "ayah") {
                userDataDao.unlockAchievement("quran_reader", System.currentTimeMillis())
            }
            if (userDataDao.countBookmarks() >= 5) {
                userDataDao.unlockAchievement("bookmark_collector", System.currentTimeMillis())
            }
            true
        }
    }

    suspend fun removeBookmark(item: BookmarkEntity) = userDataDao.deleteBookmark(item)

    fun observeHistory(): Flow<List<ReadingHistoryEntity>> = userDataDao.getHistory()
    suspend fun recordHistory(itemType: String, itemKey: String, title: String, subtitle: String) {
        userDataDao.deleteHistoryByKey(itemType, itemKey)
        userDataDao.insertHistory(
            ReadingHistoryEntity(
                itemType = itemType,
                itemKey = itemKey,
                title = title,
                subtitle = subtitle,
                visitedAt = System.currentTimeMillis()
            )
        )
    }
    suspend fun clearHistory() = userDataDao.clearHistory()

    fun observeProgress(): Flow<List<UserProgressEntity>> = userDataDao.getAllProgress()
    suspend fun markLessonCompleted(lessonId: Int, levelNumber: Int) {
        val now = System.currentTimeMillis()
        userDataDao.upsertProgress(
            UserProgressEntity(
                progressKey = "lesson_$lessonId",
                itemType = "lesson",
                completedCount = 1,
                targetCount = 1,
                isCompleted = 1,
                updatedAt = now
            )
        )
        userDataDao.unlockAchievement("first_lesson", now)
        if (levelNumber == 1) {
            val allLessons = contentDao.getAllLessons().first().filter { it.levelNumber == 1 }
            val prog = userDataDao.getAllProgress().first().filter { it.itemType == "lesson" && it.isCompleted == 1 }
                .map { it.progressKey }.toSet()
            if (allLessons.isNotEmpty() && allLessons.all { "lesson_${it.id}" in prog }) {
                userDataDao.unlockAchievement("level_1_complete", now)
            }
        }
    }

    suspend fun unlockDhikrAchievementIfEligible(totalTasbih: Int) {
        if (totalTasbih >= 100) {
            userDataDao.unlockAchievement("dhikr_habit", System.currentTimeMillis())
        }
    }

    fun observeQuizAttempts(): Flow<List<QuizAttemptEntity>> = userDataDao.getQuizAttempts()
    fun observeTotalQuizPoints(): Flow<Int> = userDataDao.getTotalQuizPoints()
    fun observeAchievements(): Flow<List<AchievementEntity>> = userDataDao.getAchievements()
    fun observeDownloadRecords(): Flow<List<DownloadRecordEntity>> = userDataDao.getDownloadRecords()

    suspend fun saveQuizAttempt(categoryKey: String, difficulty: String, score: Int, total: Int): Int {
        val multiplier = when (difficulty) {
            "advanced" -> 20
            "intermediate" -> 15
            else -> 10
        }
        val points = score * multiplier
        val now = System.currentTimeMillis()
        userDataDao.insertQuizAttempt(
            QuizAttemptEntity(
                categoryKey = categoryKey,
                difficulty = difficulty,
                score = score,
                totalQuestions = total,
                pointsEarned = points,
                attemptedAt = now
            )
        )
        userDataDao.unlockAchievement("quiz_starter", now)
        if (difficulty == "advanced" && total > 0 && score.toFloat() / total >= 0.8f) {
            userDataDao.unlockAchievement("quiz_master", now)
        }
        return points
    }

    suspend fun getStats(): EncyclopediaStats = withContext(Dispatchers.IO) {
        EncyclopediaStats(
            ayahs = quranDao.countAyahs(),
            warshAyahs = quranDao.countWarshAyahs(),
            tafsirs = quranDao.countTafsirs(),
            hadiths = hadithDao.countAllHadiths(),
            aqeedah = contentDao.countArticles("aqeedah"),
            fiqh = contentDao.countArticles("fiqh"),
            fiqhComparisons = contentDao.countFiqhComparisons(),
            seerah = contentDao.countArticles("seerah"),
            history = contentDao.countArticles("history"),
            prophets = contentDao.countProphets(),
            allahNames = contentDao.countAllahNames(),
            lessons = contentDao.countLessons(),
            adhkar = contentDao.countAdhkar(),
            qa = contentDao.countQa(),
            quiz = contentDao.countQuiz()
        )
    }

    suspend fun globalSearch(rawQuery: String): List<GlobalSearchResult> = withContext(Dispatchers.IO) {
        val q = rawQuery.trim()
        if (q.length < 2) return@withContext emptyList()
        val norm = ArabicTextNormalizer.normalize(q)
        val results = mutableListOf<GlobalSearchResult>()

        val surahMap = quranDao.getAllSurahs().first().associateBy { it.number }

        quranDao.searchAyahs(norm).take(20).forEach { a ->
            val sname = surahMap[a.surahNumber]?.nameArabic ?: "سورة ${a.surahNumber}"
            results.add(
                GlobalSearchResult(
                    id = "q_${a.id}",
                    type = "quran",
                    typeLabelArabic = "القرآن الكريم",
                    title = "$sname — آية ${a.ayahNumber}",
                    snippet = a.textUthmani,
                    routeTarget = "surah/${a.surahNumber}/${a.ayahNumber}"
                )
            )
        }

        hadithDao.searchHadiths(norm).take(20).forEach { h ->
            results.add(
                GlobalSearchResult(
                    id = "h_${h.id}",
                    type = "hadith",
                    typeLabelArabic = "الحديث النبوي",
                    title = "${h.referenceText} (${h.gradeArabic})",
                    snippet = h.textArabic.take(160),
                    routeTarget = "hadith/${h.collectionSlug}"
                )
            )
        }

        contentDao.searchArticles(q).take(20).forEach { art ->
            val label = when (art.sectionKey) {
                "aqeedah" -> "العقيدة الإسلامية"
                "fiqh" -> "الفقه الإسلامي"
                "seerah" -> "السيرة النبوية"
                else -> "التاريخ الإسلامي"
            }
            results.add(
                GlobalSearchResult(
                    id = "a_${art.id}",
                    type = "article",
                    typeLabelArabic = label,
                    title = art.titleArabic,
                    snippet = art.summaryArabic,
                    routeTarget = art.sectionKey
                )
            )
        }

        contentDao.searchProphets(q).take(10).forEach { p ->
            results.add(
                GlobalSearchResult(
                    id = "p_${p.id}",
                    type = "prophet",
                    typeLabelArabic = "قصص الأنبياء",
                    title = "${p.nameArabic} — ${p.titleArabic}",
                    snippet = p.summaryArabic,
                    routeTarget = "prophets"
                )
            )
        }

        contentDao.searchAdhkar(q).take(15).forEach { d ->
            results.add(
                GlobalSearchResult(
                    id = "d_${d.id}",
                    type = "dhikr",
                    typeLabelArabic = "الأذكار والأدعية",
                    title = "${d.categoryArabic}: ${d.titleArabic}",
                    snippet = d.textArabic.take(140),
                    routeTarget = "adhkar/${d.categoryKey}"
                )
            )
        }

        contentDao.searchQa(q).take(15).forEach { qa ->
            results.add(
                GlobalSearchResult(
                    id = "qa_${qa.id}",
                    type = "qa",
                    typeLabelArabic = "الأسئلة والأجوبة",
                    title = qa.questionArabic,
                    snippet = qa.answerArabic.take(150),
                    routeTarget = "qa"
                )
            )
        }

        results
    }

    suspend fun exportBackupJson(userName: String, userEmail: String): String = withContext(Dispatchers.IO) {
        val root = JSONObject()
        root.put("app", "IslamEncyclopedia")
        root.put("version", 1)
        root.put("exportedAt", System.currentTimeMillis())
        root.put("userName", userName)
        root.put("userEmail", userEmail)

        val bmArr = JSONArray()
        userDataDao.getBookmarks().first().forEach {
            bmArr.put(JSONObject().apply {
                put("itemType", it.itemType); put("itemKey", it.itemKey)
                put("title", it.title); put("subtitle", it.subtitle); put("createdAt", it.createdAt)
            })
        }
        root.put("bookmarks", bmArr)

        val progArr = JSONArray()
        userDataDao.getAllProgress().first().forEach {
            progArr.put(JSONObject().apply {
                put("progressKey", it.progressKey); put("itemType", it.itemType)
                put("completedCount", it.completedCount); put("targetCount", it.targetCount)
                put("isCompleted", it.isCompleted); put("updatedAt", it.updatedAt)
            })
        }
        root.put("progress", progArr)

        val artArr = JSONArray()
        contentDao.getUserArticles().first().forEach {
            artArr.put(JSONObject().apply {
                put("sectionKey", it.sectionKey); put("categoryArabic", it.categoryArabic)
                put("level", it.level); put("titleArabic", it.titleArabic)
                put("summaryArabic", it.summaryArabic); put("contentArabic", it.contentArabic)
                put("evidenceArabic", it.evidenceArabic); put("sourceReference", it.sourceReference)
            })
        }
        root.put("userArticles", artArr)

        val qaArr = JSONArray()
        contentDao.getUserQaItems().first().forEach {
            qaArr.put(JSONObject().apply {
                put("categoryArabic", it.categoryArabic); put("questionArabic", it.questionArabic)
                put("answerArabic", it.answerArabic); put("evidenceArabic", it.evidenceArabic)
                put("differencesArabic", it.differencesArabic); put("sourceReference", it.sourceReference)
            })
        }
        root.put("userQa", qaArr)

        root.toString(2)
    }

    suspend fun importBackupJson(jsonText: String): Int = withContext(Dispatchers.IO) {
        val root = JSONObject(jsonText)
        var imported = 0
        root.optJSONArray("bookmarks")?.let { arr ->
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                val type = o.getString("itemType")
                val key = o.getString("itemKey")
                if (userDataDao.findBookmark(type, key) == null) {
                    userDataDao.insertBookmark(
                        BookmarkEntity(
                            itemType = type, itemKey = key,
                            title = o.getString("title"), subtitle = o.optString("subtitle", ""),
                            createdAt = o.optLong("createdAt", System.currentTimeMillis())
                        )
                    )
                    imported++
                }
            }
        }
        root.optJSONArray("progress")?.let { arr ->
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                userDataDao.upsertProgress(
                    UserProgressEntity(
                        progressKey = o.getString("progressKey"),
                        itemType = o.getString("itemType"),
                        completedCount = o.optInt("completedCount", 1),
                        targetCount = o.optInt("targetCount", 1),
                        isCompleted = o.optInt("isCompleted", 1),
                        updatedAt = o.optLong("updatedAt", System.currentTimeMillis())
                    )
                )
                imported++
            }
        }
        root.optJSONArray("userArticles")?.let { arr ->
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                contentDao.insertArticle(
                    ArticleEntity(
                        sectionKey = o.getString("sectionKey"),
                        categoryArabic = o.optString("categoryArabic", "إضافة المستخدم"),
                        level = o.optString("level", "beginner"),
                        orderIndex = 999,
                        titleArabic = o.getString("titleArabic"),
                        summaryArabic = o.optString("summaryArabic", ""),
                        contentArabic = o.getString("contentArabic"),
                        evidenceArabic = o.optString("evidenceArabic", ""),
                        sourceReference = o.getString("sourceReference"),
                        isUserCreated = 1
                    )
                )
                imported++
            }
        }
        root.optJSONArray("userQa")?.let { arr ->
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                contentDao.insertQaItem(
                    QaItemEntity(
                        categoryArabic = o.optString("categoryArabic", "عام"),
                        questionArabic = o.getString("questionArabic"),
                        answerArabic = o.getString("answerArabic"),
                        evidenceArabic = o.optString("evidenceArabic", ""),
                        differencesArabic = o.optString("differencesArabic", ""),
                        sourceReference = o.getString("sourceReference"),
                        isUserCreated = 1
                    )
                )
                imported++
            }
        }
        imported
    }
}
