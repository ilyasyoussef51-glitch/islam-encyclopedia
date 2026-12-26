package com.islamencyclopedia.app.data.download

import android.content.Context
import com.islamencyclopedia.app.data.db.*
import com.islamencyclopedia.app.domain.ArabicTextNormalizer
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

data class DownloadState(
    val key: String,
    val title: String,
    val progress: Float = 0f,
    val isDownloading: Boolean = false,
    val isCompleted: Boolean = false,
    val errorMessage: String? = null
)

data class ReciterInfo(
    val id: String,
    val nameArabic: String,
    val styleArabic: String,
    val riwayah: String = "hafs",
    val surahBaseUrl: String? = null
)

data class TafsirSourceInfo(
    val key: String,
    val titleArabic: String,
    val authorArabic: String,
    val canDownloadFull: Boolean = true
)

object IslamicCatalog {
    val RECITERS = listOf(
        ReciterInfo("ar.alafasy", "مشاري راشد العفاسي", "مرتل — حفص", "hafs"),
        ReciterInfo("ar.abdulbasitmurattal", "عبد الباسط عبد الصمد", "مرتل — حفص", "hafs"),
        ReciterInfo("ar.husary", "محمود خليل الحصري", "مرتل — حفص", "hafs"),
        ReciterInfo("ar.minshawi", "محمد صديق المنشاوي", "مرتل — حفص", "hafs"),
        ReciterInfo("ar.mahermuaiqly", "ماهر المعيقلي", "مرتل — حفص", "hafs"),
        ReciterInfo("ar.abdurrahmaansudais", "عبد الرحمن السديس", "مرتل — حفص", "hafs")
    )

    val WARSH_RECITERS = listOf(
        ReciterInfo("warsh.kazabri", "عمر القزابري", "المغرب — ورش عن نافع", "warsh", "https://cdn.mp3quran.net/audio/omar-kazabri/r1/"),
        ReciterInfo("warsh.kouchi", "العيون الكوشي", "المغرب — ورش عن نافع", "warsh", "https://cdn.mp3quran.net/audio/laayoun-kouchi/r1/"),
        ReciterInfo("warsh.husary", "محمود خليل الحصري", "مرتل — ورش عن نافع", "warsh", "https://cdn.mp3quran.net/audio/mahmoud-husary/r3/"),
        ReciterInfo("warsh.yassin", "القارئ ياسين الجزائري", "مرتل — ورش عن نافع", "warsh", "https://cdn.mp3quran.net/audio/yassen-jazairi/r1/"),
        ReciterInfo("warsh.dosari", "إبراهيم الدوسري", "مرتل — ورش عن نافع", "warsh", "https://cdn.mp3quran.net/audio/ibrahim-dosari/r1/"),
        ReciterInfo("warsh.abdulbasit", "عبد الباسط عبد الصمد", "مرتل — ورش عن نافع", "warsh", "https://cdn.mp3quran.net/audio/abdulbasit-abdulsamad/r2/")
    )

    val ALL_RECITERS = WARSH_RECITERS + RECITERS

    val TAFSIR_SOURCES = listOf(
        TafsirSourceInfo("ar-tafsir-muyassar", "التفسير الميسر", "مجمع الملك فهد (متاح كاملاً)", false),
        TafsirSourceInfo("ar-tafseer-al-saddi", "تفسير السعدي", "الشيخ عبد الرحمن السعدي"),
        TafsirSourceInfo("ar-tafsir-ibn-kathir", "تفسير ابن كثير", "الإمام ابن كثير"),
        TafsirSourceInfo("ar-tafsir-al-tabari", "تفسير الطبري", "الإمام الطبري"),
        TafsirSourceInfo("ar-tafseer-al-qurtubi", "تفسير القرطبي", "الإمام القرطبي"),
        TafsirSourceInfo("asseraj-fi-bayan-gharib-alquran", "معاني الكلمات", "السراج في بيان غريب القرآن")
    )
}

class ContentDownloadManager(
    private val context: Context,
    private val database: EncyclopediaDatabase
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val _states = MutableStateFlow<Map<String, DownloadState>>(emptyMap())
    val states: StateFlow<Map<String, DownloadState>> = _states.asStateFlow()
    private val activeJobs = mutableMapOf<String, Job>()

    fun audioDir(): File = File(context.filesDir, "quran_audio").apply { mkdirs() }

    fun getLocalAyahAudioFile(reciterId: String, surahNumber: Int, ayahNumber: Int): File {
        return File(audioDir(), "$reciterId/$surahNumber/$ayahNumber.mp3")
    }

    fun getLocalSurahAudioFile(reciterId: String, surahNumber: Int): File {
        return File(audioDir(), "$reciterId/$surahNumber/surah.mp3")
    }

    fun isWarshSurahAudioDownloaded(reciterId: String, surahNumber: Int): Boolean {
        val f = getLocalSurahAudioFile(reciterId, surahNumber)
        return f.exists() && f.length() > 10_000
    }

    fun isSurahAudioDownloaded(reciterId: String, surahNumber: Int, expectedAyahs: Int): Boolean {
        if (reciterId.startsWith("warsh.")) return isWarshSurahAudioDownloaded(reciterId, surahNumber)
        val dir = File(audioDir(), "$reciterId/$surahNumber")
        if (!dir.exists()) return false
        val files = dir.listFiles()?.count { it.extension == "mp3" && it.length() > 1000 } ?: 0
        return files >= expectedAyahs
    }

    fun totalAudioSizeBytes(): Long {
        return audioDir().walkTopDown().filter { it.isFile }.sumOf { it.length() }
    }

    fun deleteSurahAudio(reciterId: String, surahNumber: Int) {
        val dir = File(audioDir(), "$reciterId/$surahNumber")
        if (dir.exists()) dir.deleteRecursively()
        val key = "audio_${reciterId}_$surahNumber"
        scope.launch {
            database.userDataDao().deleteDownloadRecord(key)
            updateState(key) { it.copy(isCompleted = false, isDownloading = false, progress = 0f) }
        }
    }

    fun downloadSurahAudio(reciterId: String, surah: SurahEntity) {
        val key = "audio_${reciterId}_${surah.number}"
        if (activeJobs[key]?.isActive == true) return
        val reciter = IslamicCatalog.ALL_RECITERS.firstOrNull { it.id == reciterId }
        val job = scope.launch {
            val title = "تلاوة ${surah.nameArabic}"
            updateState(key) {
                DownloadState(key = key, title = title, progress = 0f, isDownloading = true)
            }
            try {
                val targetDir = File(audioDir(), "$reciterId/${surah.number}").apply { mkdirs() }
                var totalBytes = 0L
                if (reciter?.surahBaseUrl != null) {
                    val outFile = File(targetDir, "surah.mp3")
                    val url = "${reciter.surahBaseUrl}${"%03d".format(surah.number)}.mp3"
                    updateState(key) { it.copy(progress = 0.25f, isDownloading = true) }
                    downloadFile(url, outFile)
                    totalBytes = outFile.length()
                    updateState(key) { it.copy(progress = 1f, isDownloading = true) }
                } else {
                    val ayahs = database.quranDao().getAyahsBySurah(surah.number)
                    ayahs.forEachIndexed { idx, ayah ->
                        ensureActive()
                        val outFile = File(targetDir, "${ayah.ayahNumber}.mp3")
                        if (!outFile.exists() || outFile.length() < 1000) {
                            val url = "https://cdn.islamic.network/quran/audio/128/$reciterId/${ayah.id}.mp3"
                            downloadFile(url, outFile)
                        }
                        totalBytes += outFile.length()
                        val pct = (idx + 1).toFloat() / ayahs.size.coerceAtLeast(1)
                        updateState(key) { it.copy(progress = pct, isDownloading = true) }
                    }
                }
                database.userDataDao().upsertDownloadRecord(
                    DownloadRecordEntity(
                        downloadKey = key,
                        downloadType = "audio",
                        titleArabic = "$title (${reciter?.nameArabic ?: reciterId})",
                        status = "completed",
                        sizeBytes = totalBytes,
                        updatedAt = System.currentTimeMillis()
                    )
                )
                database.userDataDao().unlockAchievement("offline_ready", System.currentTimeMillis())
                updateState(key) {
                    it.copy(progress = 1f, isDownloading = false, isCompleted = true, errorMessage = null)
                }
            } catch (ce: CancellationException) {
                updateState(key) { it.copy(isDownloading = false, errorMessage = "تم الإلغاء") }
            } catch (e: Exception) {
                updateState(key) {
                    it.copy(isDownloading = false, errorMessage = "تعذر التحميل: تأكد من الاتصال بالإنترنت")
                }
            } finally {
                activeJobs.remove(key)
            }
        }
        activeJobs[key] = job
    }

    suspend fun fetchAndCacheTafsirSurah(sourceKey: String, surahNumber: Int): Boolean =
        withContext(Dispatchers.IO) {
            if (sourceKey == "ar-tafsir-muyassar") return@withContext true
            val existing = database.quranDao().countTafsirForSurah(sourceKey, surahNumber)
            if (existing > 0) return@withContext true
            return@withContext try {
                val url = "https://cdn.jsdelivr.net/gh/spa5k/tafsir_api@main/tafsir/$sourceKey/$surahNumber.json"
                val raw = httpGetString(url)
                val entries = parseTafsirEntries(sourceKey, surahNumber, raw)
                if (entries.isNotEmpty()) {
                    database.quranDao().insertTafsirEntries(entries)
                    true
                } else false
            } catch (_: Exception) {
                false
            }
        }

    fun downloadFullTafsir(sourceKey: String, titleArabic: String) {
        val key = "tafsir_$sourceKey"
        if (sourceKey == "ar-tafsir-muyassar" || activeJobs[key]?.isActive == true) return
        val job = scope.launch {
            updateState(key) { DownloadState(key, titleArabic, 0f, isDownloading = true) }
            try {
                var totalBytes = 0L
                for (surah in 1..114) {
                    ensureActive()
                    val existing = database.quranDao().countTafsirForSurah(sourceKey, surah)
                    if (existing == 0) {
                        val url = "https://cdn.jsdelivr.net/gh/spa5k/tafsir_api@main/tafsir/$sourceKey/$surah.json"
                        val raw = httpGetString(url)
                        totalBytes += raw.toByteArray().size
                        val entries = parseTafsirEntries(sourceKey, surah, raw)
                        if (entries.isNotEmpty()) {
                            database.quranDao().insertTafsirEntries(entries)
                        }
                    }
                    updateState(key) { it.copy(progress = surah / 114f, isDownloading = true) }
                }
                database.userDataDao().upsertDownloadRecord(
                    DownloadRecordEntity(
                        downloadKey = key,
                        downloadType = "tafsir",
                        titleArabic = titleArabic,
                        status = "completed",
                        sizeBytes = totalBytes.coerceAtLeast(100_000L),
                        updatedAt = System.currentTimeMillis()
                    )
                )
                database.userDataDao().unlockAchievement("offline_ready", System.currentTimeMillis())
                updateState(key) { it.copy(progress = 1f, isDownloading = false, isCompleted = true, errorMessage = null) }
            } catch (ce: CancellationException) {
                updateState(key) { it.copy(isDownloading = false, errorMessage = "تم الإلغاء") }
            } catch (_: Exception) {
                updateState(key) { it.copy(isDownloading = false, errorMessage = "انقطع الاتصال أثناء تنزيل التفسير") }
            } finally {
                activeJobs.remove(key)
            }
        }
        activeJobs[key] = job
    }

    fun deleteTafsirBook(sourceKey: String) {
        if (sourceKey == "ar-tafsir-muyassar") return
        scope.launch {
            database.quranDao().deleteTafsirBook(sourceKey)
            val key = "tafsir_$sourceKey"
            database.userDataDao().deleteDownloadRecord(key)
            updateState(key) { it.copy(isCompleted = false, progress = 0f) }
        }
    }

    fun downloadFullHadithCollection(collection: HadithCollectionEntity) {
        val key = "hadith_${collection.slug}"
        if (activeJobs[key]?.isActive == true) return
        val job = scope.launch {
            updateState(key) { DownloadState(key, collection.titleArabic, 0.05f, isDownloading = true) }
            try {
                val url = "https://cdn.jsdelivr.net/gh/fawazahmed0/hadith-api@1/editions/${collection.slug}.min.json"
                val raw = httpGetString(url, readTimeoutMs = 45000)
                updateState(key) { it.copy(progress = 0.55f, isDownloading = true) }
                val root = JSONObject(raw)
                val sectionMap = root.optJSONObject("metadata")?.optJSONObject("section")
                val arr = root.optJSONArray("hadiths") ?: JSONArray()
                val batch = ArrayList<HadithEntity>(arr.length())
                for (i in 0 until arr.length()) {
                    val h = arr.getJSONObject(i)
                    val text = h.optString("text", "").trim()
                    if (text.isEmpty()) continue
                    val hnum = h.optInt("hadithnumber", h.optInt("arabicnumber", i + 1))
                    val refObj = h.optJSONObject("reference")
                    val bookNum = refObj?.optInt("book", 1) ?: 1
                    val chapter = sectionMap?.optString(bookNum.toString(), collection.titleArabic)
                        ?: collection.titleArabic
                    val grades = h.optJSONArray("grades")
                    val (gradeAr, grader) = when {
                        collection.slug == "ara-bukhari" || collection.slug == "ara-muslim" ->
                            "صحيح" to "متفق على صحته في الصحيح"
                        grades != null && grades.length() > 0 -> {
                            val g = grades.getJSONObject(0)
                            translateGrade(g.optString("grade", "")) to g.optString("name", "")
                        }
                        collection.slug == "ara-malik" -> "موطأ مالك" to "تحقيق رواة الموطأ"
                        else -> "حسن / صحيح" to collection.titleArabic
                    }
                    batch.add(
                        HadithEntity(
                            collectionSlug = collection.slug,
                            hadithNumber = hnum,
                            chapterArabic = chapter,
                            narratorArabic = extractNarrator(text),
                            textArabic = text,
                            textClean = ArabicTextNormalizer.normalize(text),
                            gradeArabic = gradeAr,
                            graderName = grader,
                            sharhArabic = "",
                            referenceText = "${collection.titleArabic} — رقم $hnum (كتاب $bookNum)"
                        )
                    )
                }
                if (batch.isNotEmpty()) {
                    database.hadithDao().clearCollection(collection.slug)
                    batch.chunked(400).forEach { chunk ->
                        database.hadithDao().insertHadiths(chunk)
                    }
                    database.hadithDao().updateCollectionStatus(collection.slug, 1, batch.size)
                    database.userDataDao().upsertDownloadRecord(
                        DownloadRecordEntity(
                            downloadKey = key,
                            downloadType = "hadith",
                            titleArabic = collection.titleArabic,
                            status = "completed",
                            sizeBytes = raw.toByteArray().size.toLong(),
                            updatedAt = System.currentTimeMillis()
                        )
                    )
                    database.userDataDao().unlockAchievement("offline_ready", System.currentTimeMillis())
                }
                updateState(key) { it.copy(progress = 1f, isDownloading = false, isCompleted = true, errorMessage = null) }
            } catch (ce: CancellationException) {
                updateState(key) { it.copy(isDownloading = false, errorMessage = "تم الإلغاء") }
            } catch (_: Exception) {
                updateState(key) { it.copy(isDownloading = false, errorMessage = "تعذر تنزيل الكتاب: تحقق من الشبكة") }
            } finally {
                activeJobs.remove(key)
            }
        }
        activeJobs[key] = job
    }

    fun cancel(key: String) {
        activeJobs[key]?.cancel()
    }

    private fun parseTafsirEntries(sourceKey: String, surahNumber: Int, rawJson: String): List<TafsirEntryEntity> {
        val arr = if (rawJson.trimStart().startsWith("[")) {
            JSONArray(rawJson)
        } else {
            JSONObject(rawJson).optJSONArray("ayahs") ?: JSONArray()
        }
        val list = ArrayList<TafsirEntryEntity>(arr.length())
        for (i in 0 until arr.length()) {
            val obj = arr.getJSONObject(i)
            val ayahNum = obj.optInt("ayah", obj.optInt("ayahNumber", i + 1))
            val text = obj.optString("text", "").trim()
            if (text.isNotEmpty() && ayahNum > 0) {
                val safeText = if (text.length > 4000) text.take(4000) + "..." else text
                list.add(
                    TafsirEntryEntity(
                        sourceKey = sourceKey,
                        surahNumber = surahNumber,
                        ayahNumber = ayahNum,
                        text = safeText
                    )
                )
            }
        }
        return list
    }

    private fun translateGrade(en: String): String {
        val g = en.lowercase()
        return when {
            "hasan sahih" in g -> "حسن صحيح"
            "sahih lighairihi" in g -> "صحيح لغيره"
            "sahih" in g -> "صحيح"
            "hasan lighairihi" in g -> "حسن لغيره"
            "hasan" in g -> "حسن"
            "daif" in g || "weak" in g -> "ضعيف"
            "mawdu" in g -> "موضوع"
            else -> en.ifBlank { "مروي في المصدر" }
        }
    }

    private fun extractNarrator(text: String): String {
        val r = Regex("عَنْ\\s+([^\\،,.:]{3,40}?)(?:\\s+رَضِيَ|\\s+قَالَ|\\s+أَنَّ|\\s+عَنِ)")
        val m = r.find(text) ?: return ""
        return ArabicTextNormalizer.normalize(m.groupValues[1])
    }

    private fun updateState(key: String, transform: (DownloadState) -> DownloadState) {
        val current = _states.value.toMutableMap()
        val prev = current[key] ?: DownloadState(key = key, title = key)
        current[key] = transform(prev)
        _states.value = current
    }

    private fun httpGetString(urlStr: String, readTimeoutMs: Int = 25000): String {
        val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 15000
            readTimeout = readTimeoutMs
            setRequestProperty("User-Agent", "IslamEncyclopediaAndroid/1.0")
        }
        return try {
            val code = conn.responseCode
            if (code !in 200..299) throw IllegalStateException("HTTP $code")
            conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
        } finally {
            conn.disconnect()
        }
    }

    private fun downloadFile(urlStr: String, outFile: File) {
        val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 15000
            readTimeout = 25000
            setRequestProperty("User-Agent", "IslamEncyclopediaAndroid/1.0")
        }
        val tmp = File(outFile.parentFile, "${outFile.name}.tmp")
        try {
            if (conn.responseCode !in 200..299) throw IllegalStateException("HTTP ${conn.responseCode}")
            conn.inputStream.use { input ->
                tmp.outputStream().use { output ->
                    input.copyTo(output)
                }
            }
            tmp.renameTo(outFile)
        } catch (e: Exception) {
            tmp.delete()
            throw e
        } finally {
            conn.disconnect()
        }
    }
}
