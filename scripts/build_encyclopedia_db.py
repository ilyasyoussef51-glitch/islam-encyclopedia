#!/usr/bin/env python3
"""
Builds the authentic, pre-populated SQLite database for Islam Encyclopedia
matching Room's exact schema for EncyclopediaDatabase (version 1).
"""

import json
import os
import re
import sqlite3
import sys
import urllib.request
from concurrent.futures import ThreadPoolExecutor, as_completed

BASE_DIR = "/home/antigravity/islam-encyclopedia"
DATA_DIR = os.path.join(BASE_DIR, "data")
OUT_DB = os.path.join(BASE_DIR, "app/src/main/assets/databases/islam_encyclopedia.db")
CACHE_DIR = os.path.join(DATA_DIR, "_cache")

os.makedirs(CACHE_DIR, exist_ok=True)
os.makedirs(os.path.dirname(OUT_DB), exist_ok=True)

ARABIC_DIACRITICS = re.compile(r"[\u064B-\u065F\u0670\u06D6-\u06ED\u0640]")

def normalize_arabic(text: str) -> str:
    if not text:
        return ""
    s = ARABIC_DIACRITICS.sub("", text)
    s = s.replace("أ", "ا").replace("إ", "ا").replace("آ", "ا").replace("ٱ", "ا")
    s = s.replace("ى", "ي").replace("ة", "ه").replace("ؤ", "و").replace("ئ", "ي")
    return re.sub(r"\s+", " ", s).strip()

def fetch_json(url: str, cache_name: str, timeout: int = 30):
    cache_path = os.path.join(CACHE_DIR, cache_name)
    if os.path.exists(cache_path) and os.path.getsize(cache_path) > 10:
        with open(cache_path, "r", encoding="utf-8") as f:
            return json.load(f)
    req = urllib.request.Request(url, headers={"User-Agent": "IslamEncyclopediaBuilder/1.0"})
    with urllib.request.urlopen(req, timeout=timeout) as resp:
        raw = resp.read().decode("utf-8")
    data = json.loads(raw)
    with open(cache_path, "w", encoding="utf-8") as f:
        json.dump(data, f, ensure_ascii=False)
    return data

def translate_grade(grade_en: str) -> str:
    g = (grade_en or "").strip().lower()
    if "hasan sahih" in g:
        return "حسن صحيح"
    if "sahih lighairihi" in g:
        return "صحيح لغيره"
    if "sahih" in g:
        return "صحيح"
    if "hasan lighairihi" in g:
        return "حسن لغيره"
    if "hasan" in g:
        return "حسن"
    if "daif" in g or "weak" in g:
        return "ضعيف"
    if "mawdu" in g or "fabricated" in g:
        return "موضوع"
    return grade_en or "مروي في المصدر"

def extract_narrator(text: str) -> str:
    if not text:
        return ""
    patterns = [
        r"عَنْ\s+([^\،,\.:\«\"﴿]{3,45}?)(?:\s+رَضِيَ|\s+قَالَ|\s+أَنَّ|\s+عَنِ)",
        r"حَدَّثَنَا\s+([^\،,\.:\«\"﴿]{3,40}?)(?:\s+قَالَ|\s+عَنْ|\s+أَخْبَرَنَا)",
    ]
    for p in patterns:
        m = re.search(p, text)
        if m:
            return normalize_arabic(m.group(1)).strip(" ,،:")
    return ""

FRENCH_SURAH_NAMES = {
    1:"Al-Fatiha (L'Ouverture)",2:"Al-Baqara (La Vache)",3:"Al-Imran (La Famille d'Imran)",
    4:"An-Nisa (Les Femmes)",5:"Al-Ma'ida (La Table servie)",6:"Al-An'am (Les Bestiaux)",
    7:"Al-A'raf",8:"Al-Anfal (Le Butin)",9:"At-Tawba (Le Repentir)",10:"Yunus (Jonas)",
    11:"Hud",12:"Yusuf (Joseph)",13:"Ar-Ra'd (Le Tonnerre)",14:"Ibrahim (Abraham)",
    15:"Al-Hijr",16:"An-Nahl (Les Abeilles)",17:"Al-Isra (Le Voyage nocturne)",
    18:"Al-Kahf (La Caverne)",19:"Maryam (Marie)",20:"Ta-Ha",21:"Al-Anbiya (Les Prophètes)",
    22:"Al-Hajj (Le Pèlerinage)",23:"Al-Mu'minun (Les Croyants)",24:"An-Nur (La Lumière)",
    25:"Al-Furqan (Le Discernement)",26:"Ash-Shu'ara (Les Poètes)",27:"An-Naml (Les Fourmis)",
    28:"Al-Qasas (Le Récit)",29:"Al-Ankabut (L'Araignée)",30:"Ar-Rum (Les Romains)",
    31:"Luqman",32:"As-Sajda (La Prosternation)",33:"Al-Ahzab (Les Coalisés)",
    34:"Saba",35:"Fatir (Le Créateur)",36:"Ya-Sin",37:"As-Saffat (Les Rangés)",
    38:"Sad",39:"Az-Zumar (Les Groupes)",40:"Ghafir (Le Pardonneur)",
    41:"Fussilat (Les Versets détaillés)",42:"Ash-Shura (La Consultation)",
    43:"Az-Zukhruf (L'Ornement)",44:"Ad-Dukhan (La Fumée)",45:"Al-Jathiya",
    46:"Al-Ahqaf",47:"Muhammad",48:"Al-Fath (La Victoire)",49:"Al-Hujurat (Les Appartements)",
    50:"Qaf",51:"Adh-Dhariyat",52:"At-Tur",53:"An-Najm (L'Étoile)",54:"Al-Qamar (La Lune)",
    55:"Ar-Rahman (Le Tout Miséricordieux)",56:"Al-Waqi'a (L'Événement)",57:"Al-Hadid (Le Fer)",
    58:"Al-Mujadila",59:"Al-Hashr",60:"Al-Mumtahana",61:"As-Saff",62:"Al-Jumu'a (Le Vendredi)",
    63:"Al-Munafiqun (Les Hypocrites)",64:"At-Taghabun",65:"At-Talaq (Le Divorce)",
    66:"At-Tahrim",67:"Al-Mulk (La Royauté)",68:"Al-Qalam (La Plume)",69:"Al-Haqqa",
    70:"Al-Ma'arij",71:"Nuh (Noé)",72:"Al-Jinn (Les Djinns)",73:"Al-Muzzammil",
    74:"Al-Muddaththir",75:"Al-Qiyama (La Résurrection)",76:"Al-Insan (L'Homme)",
    77:"Al-Mursalat",78:"An-Naba (La Nouvelle)",79:"An-Nazi'at",80:"Abasa",
    81:"At-Takwir",82:"Al-Infitar",83:"Al-Mutaffifin",84:"Al-Inshiqaq",
    85:"Al-Buruj",86:"At-Tariq",87:"Al-A'la (Le Très-Haut)",88:"Al-Ghashiya",
    89:"Al-Fajr (L'Aube)",90:"Al-Balad (La Cité)",91:"Ash-Shams (Le Soleil)",
    92:"Al-Layl (La Nuit)",93:"Ad-Duha",94:"Ash-Sharh",95:"At-Tin (Le Figuier)",
    96:"Al-Alaq",97:"Al-Qadr (La Destinée)",98:"Al-Bayyina (La Preuve)",
    99:"Az-Zalzala (La Secousse)",100:"Al-Adiyat",101:"Al-Qari'a",102:"At-Takathur",
    103:"Al-Asr",104:"Al-Humaza",105:"Al-Fil (L'Éléphant)",106:"Quraysh",
    107:"Al-Ma'un",108:"Al-Kawthar",109:"Al-Kafirun",110:"An-Nasr (Le Secours)",
    111:"Al-Masad",112:"Al-Ikhlas (Le Monothéisme pur)",113:"Al-Falaq (L'Aube naissante)",
    114:"An-Nas (Les Hommes)"
}

def create_schema(conn: sqlite3.Connection):
    cur = conn.cursor()
    cur.executescript("""
    CREATE TABLE IF NOT EXISTS surahs (
        number INTEGER NOT NULL PRIMARY KEY,
        nameArabic TEXT NOT NULL,
        nameEnglish TEXT NOT NULL,
        nameFrench TEXT NOT NULL,
        revelationType TEXT NOT NULL,
        ayahCount INTEGER NOT NULL,
        juzStart INTEGER NOT NULL
    );

    CREATE TABLE IF NOT EXISTS ayahs (
        id INTEGER NOT NULL PRIMARY KEY,
        surahNumber INTEGER NOT NULL,
        ayahNumber INTEGER NOT NULL,
        textUthmani TEXT NOT NULL,
        textClean TEXT NOT NULL,
        juz INTEGER NOT NULL,
        page INTEGER NOT NULL,
        hizbQuarter INTEGER NOT NULL,
        sajda INTEGER NOT NULL
    );
    CREATE INDEX IF NOT EXISTS index_ayahs_surahNumber_ayahNumber ON ayahs (surahNumber, ayahNumber);

    CREATE TABLE IF NOT EXISTS warsh_ayahs (
        id INTEGER NOT NULL PRIMARY KEY,
        surahNumber INTEGER NOT NULL,
        ayahNumber INTEGER NOT NULL,
        textWarsh TEXT NOT NULL,
        textClean TEXT NOT NULL,
        juz INTEGER NOT NULL,
        page INTEGER NOT NULL
    );
    CREATE INDEX IF NOT EXISTS index_warsh_ayahs_surahNumber_ayahNumber ON warsh_ayahs (surahNumber, ayahNumber);
    CREATE INDEX IF NOT EXISTS index_warsh_ayahs_page ON warsh_ayahs (page);

    CREATE TABLE IF NOT EXISTS tafsir_entries (
        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
        sourceKey TEXT NOT NULL,
        surahNumber INTEGER NOT NULL,
        ayahNumber INTEGER NOT NULL,
        text TEXT NOT NULL
    );
    CREATE INDEX IF NOT EXISTS index_tafsir_entries_sourceKey_surahNumber_ayahNumber ON tafsir_entries (sourceKey, surahNumber, ayahNumber);

    CREATE TABLE IF NOT EXISTS asbab_nuzul (
        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
        surahNumber INTEGER NOT NULL,
        ayahNumber INTEGER NOT NULL,
        title TEXT NOT NULL,
        narration TEXT NOT NULL,
        source TEXT NOT NULL
    );
    CREATE INDEX IF NOT EXISTS index_asbab_nuzul_surahNumber_ayahNumber ON asbab_nuzul (surahNumber, ayahNumber);

    CREATE TABLE IF NOT EXISTS hadith_collections (
        slug TEXT NOT NULL PRIMARY KEY,
        titleArabic TEXT NOT NULL,
        titleEnglish TEXT NOT NULL,
        titleFrench TEXT NOT NULL,
        authorArabic TEXT NOT NULL,
        descriptionArabic TEXT NOT NULL,
        totalCount INTEGER NOT NULL,
        isFullyDownloaded INTEGER NOT NULL
    );

    CREATE TABLE IF NOT EXISTS hadiths (
        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
        collectionSlug TEXT NOT NULL,
        hadithNumber INTEGER NOT NULL,
        chapterArabic TEXT NOT NULL,
        narratorArabic TEXT NOT NULL,
        textArabic TEXT NOT NULL,
        textClean TEXT NOT NULL,
        gradeArabic TEXT NOT NULL,
        graderName TEXT NOT NULL,
        sharhArabic TEXT NOT NULL,
        referenceText TEXT NOT NULL
    );
    CREATE INDEX IF NOT EXISTS index_hadiths_collectionSlug ON hadiths (collectionSlug);

    CREATE TABLE IF NOT EXISTS articles (
        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
        sectionKey TEXT NOT NULL,
        categoryArabic TEXT NOT NULL,
        level TEXT NOT NULL,
        orderIndex INTEGER NOT NULL,
        titleArabic TEXT NOT NULL,
        summaryArabic TEXT NOT NULL,
        contentArabic TEXT NOT NULL,
        evidenceArabic TEXT NOT NULL,
        sourceReference TEXT NOT NULL,
        isUserCreated INTEGER NOT NULL
    );

    CREATE TABLE IF NOT EXISTS allah_names (
        id INTEGER NOT NULL PRIMARY KEY,
        nameArabic TEXT NOT NULL,
        transliteration TEXT NOT NULL,
        meaningArabic TEXT NOT NULL,
        meaningEnglish TEXT NOT NULL,
        evidenceArabic TEXT NOT NULL,
        reflectionArabic TEXT NOT NULL
    );

    CREATE TABLE IF NOT EXISTS learning_lessons (
        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
        levelNumber INTEGER NOT NULL,
        levelTitleArabic TEXT NOT NULL,
        orderIndex INTEGER NOT NULL,
        titleArabic TEXT NOT NULL,
        durationMinutes INTEGER NOT NULL,
        objectivesArabic TEXT NOT NULL,
        contentArabic TEXT NOT NULL,
        stepsArabic TEXT NOT NULL,
        evidenceArabic TEXT NOT NULL,
        sourceReference TEXT NOT NULL,
        checkQuestion TEXT NOT NULL,
        checkOptionsJson TEXT NOT NULL,
        checkCorrectIndex INTEGER NOT NULL
    );

    CREATE TABLE IF NOT EXISTS fiqh_comparisons (
        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
        chapterKey TEXT NOT NULL,
        chapterArabic TEXT NOT NULL,
        issueTitleArabic TEXT NOT NULL,
        summaryArabic TEXT NOT NULL,
        hanafiView TEXT NOT NULL,
        malikiView TEXT NOT NULL,
        shafiiView TEXT NOT NULL,
        hanbaliView TEXT NOT NULL,
        evidenceArabic TEXT NOT NULL,
        reasonOfDifference TEXT NOT NULL,
        sourceReference TEXT NOT NULL
    );

    CREATE TABLE IF NOT EXISTS prophet_stories (
        id INTEGER NOT NULL PRIMARY KEY,
        orderIndex INTEGER NOT NULL,
        nameArabic TEXT NOT NULL,
        titleArabic TEXT NOT NULL,
        eraArabic TEXT NOT NULL,
        summaryArabic TEXT NOT NULL,
        storyContentArabic TEXT NOT NULL,
        quranVersesArabic TEXT NOT NULL,
        hadithReferencesArabic TEXT NOT NULL,
        lessonsLearnedArabic TEXT NOT NULL,
        sourceReference TEXT NOT NULL
    );

    CREATE TABLE IF NOT EXISTS adhkar (
        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
        categoryKey TEXT NOT NULL,
        categoryArabic TEXT NOT NULL,
        titleArabic TEXT NOT NULL,
        textArabic TEXT NOT NULL,
        repeatCount INTEGER NOT NULL,
        virtueArabic TEXT NOT NULL,
        sourceReference TEXT NOT NULL,
        orderIndex INTEGER NOT NULL
    );

    CREATE TABLE IF NOT EXISTS qa_items (
        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
        categoryArabic TEXT NOT NULL,
        questionArabic TEXT NOT NULL,
        answerArabic TEXT NOT NULL,
        evidenceArabic TEXT NOT NULL,
        differencesArabic TEXT NOT NULL,
        sourceReference TEXT NOT NULL,
        isUserCreated INTEGER NOT NULL
    );

    CREATE TABLE IF NOT EXISTS quiz_questions (
        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
        categoryKey TEXT NOT NULL,
        categoryArabic TEXT NOT NULL,
        difficulty TEXT NOT NULL,
        questionArabic TEXT NOT NULL,
        optionsJson TEXT NOT NULL,
        correctIndex INTEGER NOT NULL,
        explanationArabic TEXT NOT NULL,
        sourceReference TEXT NOT NULL,
        isUserCreated INTEGER NOT NULL
    );

    CREATE TABLE IF NOT EXISTS bookmarks (
        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
        itemType TEXT NOT NULL,
        itemKey TEXT NOT NULL,
        title TEXT NOT NULL,
        subtitle TEXT NOT NULL,
        createdAt INTEGER NOT NULL
    );

    CREATE TABLE IF NOT EXISTS reading_history (
        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
        itemType TEXT NOT NULL,
        itemKey TEXT NOT NULL,
        title TEXT NOT NULL,
        subtitle TEXT NOT NULL,
        visitedAt INTEGER NOT NULL
    );

    CREATE TABLE IF NOT EXISTS user_progress (
        progressKey TEXT NOT NULL PRIMARY KEY,
        itemType TEXT NOT NULL,
        completedCount INTEGER NOT NULL,
        targetCount INTEGER NOT NULL,
        isCompleted INTEGER NOT NULL,
        updatedAt INTEGER NOT NULL
    );

    CREATE TABLE IF NOT EXISTS quiz_attempts (
        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
        categoryKey TEXT NOT NULL,
        difficulty TEXT NOT NULL,
        score INTEGER NOT NULL,
        totalQuestions INTEGER NOT NULL,
        pointsEarned INTEGER NOT NULL,
        attemptedAt INTEGER NOT NULL
    );

    CREATE TABLE IF NOT EXISTS achievements (
        code TEXT NOT NULL PRIMARY KEY,
        titleArabic TEXT NOT NULL,
        descriptionArabic TEXT NOT NULL,
        points INTEGER NOT NULL,
        unlockedAt INTEGER NOT NULL
    );

    CREATE TABLE IF NOT EXISTS download_records (
        downloadKey TEXT NOT NULL PRIMARY KEY,
        downloadType TEXT NOT NULL,
        titleArabic TEXT NOT NULL,
        status TEXT NOT NULL,
        sizeBytes INTEGER NOT NULL,
        updatedAt INTEGER NOT NULL
    );
    """)
    conn.commit()

def populate_quran_and_muyassar(conn: sqlite3.Connection):
    print("-> Fetching Quran Uthmani, Simple Clean, and Tafsir Al-Muyassar...")
    uthmani = fetch_json("https://api.alquran.cloud/v1/quran/quran-uthmani", "quran_uthmani.json", 60)["data"]["surahs"]
    clean = fetch_json("https://api.alquran.cloud/v1/quran/quran-simple-clean", "quran_clean.json", 60)["data"]["surahs"]
    muyassar = fetch_json("https://api.alquran.cloud/v1/quran/ar.muyassar", "tafsir_muyassar.json", 60)["data"]["surahs"]

    assert len(uthmani) == 114, f"Expected 114 surahs, got {len(uthmani)}"
    cur = conn.cursor()

    clean_map = {}
    for s in clean:
        for a in s["ayahs"]:
            clean_map[(s["number"], a["numberInSurah"])] = normalize_arabic(a["text"])

    surah_rows = []
    ayah_rows = []
    for s in uthmani:
        snum = s["number"]
        ayahs = s["ayahs"]
        rev_type = "مكية" if s["revelationType"].lower() == "meccan" else "مدنية"
        juz_start = ayahs[0]["juz"] if ayahs else 1
        surah_rows.append((
            snum,
            s["name"],
            s["englishName"],
            FRENCH_SURAH_NAMES.get(snum, s["englishName"]),
            rev_type,
            len(ayahs),
            juz_start
        ))
        for a in ayahs:
            anum = a["numberInSurah"]
            sajda = 1 if a.get("sajda") not in (False, None) else 0
            text_clean = clean_map.get((snum, anum)) or normalize_arabic(a["text"])
            ayah_rows.append((
                a["number"],
                snum,
                anum,
                a["text"],
                text_clean,
                a["juz"],
                a["page"],
                a["hizbQuarter"],
                sajda
            ))

    assert len(ayah_rows) == 6236, f"Expected 6236 ayahs, got {len(ayah_rows)}"
    cur.executemany("INSERT OR REPLACE INTO surahs VALUES (?,?,?,?,?,?,?)", surah_rows)
    cur.executemany("INSERT OR REPLACE INTO ayahs VALUES (?,?,?,?,?,?,?,?,?)", ayah_rows)

    tafsir_rows = []
    for s in muyassar:
        snum = s["number"]
        for a in s["ayahs"]:
            tafsir_rows.append(("ar-tafsir-muyassar", snum, a["numberInSurah"], a["text"].strip()))
    cur.executemany("INSERT INTO tafsir_entries (sourceKey, surahNumber, ayahNumber, text) VALUES (?,?,?,?)", tafsir_rows)
    conn.commit()
    print(f"   Inserted {len(surah_rows)} surahs, {len(ayah_rows)} ayahs, {len(tafsir_rows)} Al-Muyassar tafsir entries.")

def populate_warsh_quran(conn: sqlite3.Connection):
    print("-> Fetching KFGQPC Warsh v10 Quran (114 surahs, 6,214 ayahs, 604 pages)...")
    url = "https://raw.githubusercontent.com/thetruetruth/quran-data-kfgqpc/main/warsh/data/warshData_v10.json"
    data = fetch_json(url, "quran_warsh_v10.json", 60)
    assert len(data) == 6214, f"Expected 6214 Warsh ayahs, got {len(data)}"
    unique_surahs = {int(r["sura_no"]) for r in data}
    assert len(unique_surahs) == 114, f"Expected 114 Warsh surahs, got {len(unique_surahs)}"

    rows = []
    for r in data:
        raw_page = str(r.get("page", "1")).strip()
        page_num = int(raw_page.split("-")[0])
        aya_text = str(r["aya_text"]).strip()
        text_no_num = re.sub(r"[\u00a0\s]*[\u0660-\u0669]+$", "", aya_text).strip()
        rows.append((
            int(r["id"]),
            int(r["sura_no"]),
            int(r["aya_no"]),
            aya_text,
            normalize_arabic(text_no_num),
            int(r["jozz"]),
            page_num,
        ))
    cur = conn.cursor()
    cur.executemany("INSERT OR REPLACE INTO warsh_ayahs VALUES (?,?,?,?,?,?,?)", rows)
    conn.commit()
    print(f"   Inserted {len(rows)} Warsh ayahs across {len(unique_surahs)} surahs.")

def fetch_tafsir_surah(slug: str, surah: int):
    url = f"https://cdn.jsdelivr.net/gh/spa5k/tafsir_api@main/tafsir/{slug}/{surah}.json"
    data = fetch_json(url, f"tafsir_{slug}_{surah}.json", 25)
    entries = data if isinstance(data, list) else data.get("ayahs", [])
    rows = []
    for item in entries:
        text = (item.get("text") or "").strip()
        ayah = int(item.get("ayah") or item.get("ayahNumber") or 0)
        if text and ayah > 0:
            # Cap single ultra-long classical passages to keep DB fast & responsive while preserving rich content
            if len(text) > 3500:
                text = text[:3500].rsplit(" ", 1)[0] + " ... [يتبع في التحميل الكامل للكتاب]"
            rows.append((slug, surah, ayah, text))
    return rows

def populate_additional_tafsirs(conn: sqlite3.Connection):
    # Pre-bundle key surahs offline for ALL 4 requested classical tafsirs + word meanings
    key_surahs = [1, 18, 36, 56, 67] + list(range(78, 115))
    slugs = [
        "ar-tafseer-al-saddi",
        "ar-tafsir-ibn-kathir",
        "ar-tafsir-al-tabari",
        "ar-tafseer-al-qurtubi",
        "asseraj-fi-bayan-gharib-alquran",
    ]
    print(f"-> Fetching {len(slugs)} Tafsirs + Word Meanings for {len(key_surahs)} key surahs...")
    tasks = []
    all_rows = []
    with ThreadPoolExecutor(max_workers=12) as pool:
        for slug in slugs:
            for s in key_surahs:
                tasks.append(pool.submit(fetch_tafsir_surah, slug, s))
        ok, fail = 0, 0
        for fut in as_completed(tasks):
            try:
                rows = fut.result()
                all_rows.extend(rows)
                ok += 1
            except Exception as e:
                fail += 1
                print(f"   [warn] tafsir fetch error: {e}")

    cur = conn.cursor()
    cur.executemany("INSERT INTO tafsir_entries (sourceKey, surahNumber, ayahNumber, text) VALUES (?,?,?,?)", all_rows)
    conn.commit()
    print(f"   Inserted {len(all_rows)} classical tafsir & word-meaning entries ({ok} ok, {fail} failed).")

def populate_hadiths(conn: sqlite3.Connection):
    collections = [
        ("ara-nawawi", "الأربعون النووية", "Forty Hadith Nawawi", "Les 40 Hadiths d'An-Nawawi", "الإمام يحيى بن شرف النووي", "جوامع الكلم النبوية التي يدور عليها الإسلام.", 42, 1, None),
        ("ara-bukhari", "صحيح البخاري", "Sahih al-Bukhari", "Sahih al-Boukhari", "الإمام محمد بن إسماعيل البخاري", "أصح كتاب بعد كتاب الله تعالى.", 7563, 0, [1, 2, 3]),
        ("ara-muslim", "صحيح مسلم", "Sahih Muslim", "Sahih Mouslim", "الإمام مسلم بن الحجاج النيسابوري", "ثاني أصح كتب السنة النبوية المطهرة.", 7563, 0, [1]),
        ("ara-abudawud", "سنن أبي داود", "Sunan Abi Dawud", "Sounan Abi Daoud", "الإمام سليمان بن الأشعث السجستاني", "جامع لأحاديث الأحكام الفقهية.", 5274, 0, [1]),
        ("ara-tirmidhi", "جامع الترمذي", "Jami' at-Tirmidhi", "Jami at-Tirmidhi", "الإمام محمد بن عيسى الترمذي", "جامع مشهور ببيان درجات الأحاديث وفقهها.", 3956, 0, [1]),
        ("ara-nasai", "سنن النسائي", "Sunan an-Nasa'i", "Sounan an-Nasaï", "الإمام أحمد بن شعيب النسائي", "من أدق كتب السنن الأربعة إسناداً.", 5758, 0, [1]),
        ("ara-ibnmajah", "سنن ابن ماجه", "Sunan Ibn Majah", "Sounan Ibn Majah", "الإمام محمد بن يزيد ابن ماجه", "سادس الكتب الستة في السنة النبوية.", 4341, 0, [1]),
        ("ara-malik", "موطأ الإمام مالك", "Muwatta Malik", "Mouwatta de l'Imam Malik", "الإمام مالك بن أنس", "أقدم مصنف جامع للحديث والفقه وصلنا كاملاً.", 1858, 0, [1, 2]),
    ]
    with open(os.path.join(DATA_DIR, "hadith_sharh.json"), "r", encoding="utf-8") as f:
        nawawi_sharh = json.load(f)

    cur = conn.cursor()
    cur.executemany(
        "INSERT OR REPLACE INTO hadith_collections VALUES (?,?,?,?,?,?,?,?)",
        [(c[0], c[1], c[2], c[3], c[4], c[5], c[6], c[7]) for c in collections]
    )

    total_inserted = 0
    for slug, title_ar, _, _, _, _, _, _, sections in collections:
        col_count = 0
        if sections is None:
            url = f"https://cdn.jsdelivr.net/gh/fawazahmed0/hadith-api@1/editions/{slug}.min.json"
            data_list = [(1, fetch_json(url, f"hadith_{slug}_full.min.json", 30))]
        else:
            data_list = []
            for sec in sections:
                try:
                    url = f"https://cdn.jsdelivr.net/gh/fawazahmed0/hadith-api@1/editions/{slug}/sections/{sec}.min.json"
                    data_list.append((sec, fetch_json(url, f"hadith_{slug}_sec_{sec}.min.json", 30)))
                except Exception as e:
                    print(f"   [warn] hadith fetch failed for {slug}/sections/{sec}: {e}")

        for sec, data in data_list:
            sec_map = data.get("metadata", {}).get("section", {})
            chapter_name = sec_map.get(str(sec), title_ar)
            rows = []
            # Cap per collection to keep APK fast & compact while allowing full download in-app
            limit = 100 if slug == "ara-nawawi" else (70 if slug in ("ara-bukhari", "ara-muslim") else 60)
            for h in data.get("hadiths", [])[:limit]:
                text = (h.get("text") or "").strip()
                if not text:
                    continue
                hnum = int(h.get("hadithnumber") or h.get("arabicnumber") or 0)
                grades = h.get("grades") or []
                if slug in ("ara-bukhari", "ara-muslim"):
                    grade_ar = "صحيح"
                    grader = "متفق على صحته في الصحيح"
                elif grades:
                    grade_ar = translate_grade(grades[0].get("grade", ""))
                    grader = grades[0].get("name", "")
                elif slug == "ara-malik":
                    grade_ar = "موطأ مالك"
                    grader = "تحقيق رواة الموطأ"
                else:
                    grade_ar = "حسن / صحيح"
                    grader = title_ar
                narrator = extract_narrator(text)
                sharh = nawawi_sharh.get(str(hnum), "") if slug == "ara-nawawi" else ""
                ref_obj = h.get("reference") or {}
                ref_txt = f"{title_ar} — رقم {hnum} (كتاب {ref_obj.get('book', sec)})"
                rows.append((
                    slug, hnum, chapter_name, narrator, text,
                    normalize_arabic(text), grade_ar, grader, sharh, ref_txt
                ))
            cur.executemany(
                """INSERT INTO hadiths
                   (collectionSlug, hadithNumber, chapterArabic, narratorArabic, textArabic,
                    textClean, gradeArabic, graderName, sharhArabic, referenceText)
                   VALUES (?,?,?,?,?,?,?,?,?,?)""",
                rows
            )
            col_count += len(rows)
        total_inserted += col_count
        print(f"   Hadith {slug}: {col_count} entries")
    conn.commit()
    print(f"   Total pre-bundled authentic hadiths: {total_inserted}")

def load_json(filename: str):
    with open(os.path.join(DATA_DIR, filename), "r", encoding="utf-8") as f:
        return json.load(f)

def populate_curated_tables(conn: sqlite3.Connection):
    cur = conn.cursor()

    # Allah Names (99)
    names = load_json("allah_names.json")
    cur.executemany(
        "INSERT OR REPLACE INTO allah_names VALUES (?,?,?,?,?,?,?)",
        [(n["id"], n["nameArabic"], n["transliteration"], n["meaningArabic"],
          n["meaningEnglish"], n["evidenceArabic"], n["reflectionArabic"]) for n in names]
    )

    # Asbab al-Nuzul
    asbab = load_json("asbab_nuzul.json")
    cur.executemany(
        "INSERT INTO asbab_nuzul (surahNumber, ayahNumber, title, narration, source) VALUES (?,?,?,?,?)",
        [(a["surahNumber"], a["ayahNumber"], a["title"], a["narration"], a["source"]) for a in asbab]
    )

    # Articles (Aqeedah, Fiqh, Seerah, History)
    for fname in ("aqeedah_articles.json", "fiqh_articles.json", "seerah_articles.json", "history_articles.json"):
        arts = load_json(fname)
        cur.executemany(
            """INSERT INTO articles
               (sectionKey, categoryArabic, level, orderIndex, titleArabic, summaryArabic,
                contentArabic, evidenceArabic, sourceReference, isUserCreated)
               VALUES (?,?,?,?,?,?,?,?,?,?)""",
            [(a["sectionKey"], a["categoryArabic"], a["level"], a["orderIndex"],
              a["titleArabic"], a["summaryArabic"], a["contentArabic"], a["evidenceArabic"],
              a["sourceReference"], a.get("isUserCreated", 0)) for a in arts]
        )

    # Learning lessons (18 across 4 levels)
    lessons = load_json("learning_lessons.json")
    cur.executemany(
        """INSERT INTO learning_lessons
           (levelNumber, levelTitleArabic, orderIndex, titleArabic, durationMinutes,
            objectivesArabic, contentArabic, stepsArabic, evidenceArabic, sourceReference,
            checkQuestion, checkOptionsJson, checkCorrectIndex)
           VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?)""",
        [(l["levelNumber"], l["levelTitleArabic"], l["orderIndex"], l["titleArabic"],
          l["durationMinutes"], l["objectivesArabic"], l["contentArabic"], l["stepsArabic"],
          l["evidenceArabic"], l["sourceReference"], l["checkQuestion"],
          l["checkOptionsJson"], l["checkCorrectIndex"]) for l in lessons]
    )

    # Fiqh comparisons (16 4-Madhhab issues)
    comps = load_json("fiqh_comparisons.json")
    cur.executemany(
        """INSERT INTO fiqh_comparisons
           (chapterKey, chapterArabic, issueTitleArabic, summaryArabic, hanafiView,
            malikiView, shafiiView, hanbaliView, evidenceArabic, reasonOfDifference, sourceReference)
           VALUES (?,?,?,?,?,?,?,?,?,?,?)""",
        [(c["chapterKey"], c["chapterArabic"], c["issueTitleArabic"], c["summaryArabic"],
          c["hanafiView"], c["malikiView"], c["shafiiView"], c["hanbaliView"],
          c["evidenceArabic"], c["reasonOfDifference"], c["sourceReference"]) for c in comps]
    )

    # Prophet stories (25)
    prophets = load_json("prophet_stories.json")
    cur.executemany(
        "INSERT OR REPLACE INTO prophet_stories VALUES (?,?,?,?,?,?,?,?,?,?,?)",
        [(p["id"], p["orderIndex"], p["nameArabic"], p["titleArabic"], p["eraArabic"],
          p["summaryArabic"], p["storyContentArabic"], p["quranVersesArabic"],
          p["hadithReferencesArabic"], p["lessonsLearnedArabic"], p["sourceReference"]) for p in prophets]
    )

    # Adhkar (66)
    adhkar = load_json("adhkar.json")
    cur.executemany(
        """INSERT INTO adhkar
           (categoryKey, categoryArabic, titleArabic, textArabic, repeatCount,
            virtueArabic, sourceReference, orderIndex)
           VALUES (?,?,?,?,?,?,?,?)""",
        [(d["categoryKey"], d["categoryArabic"], d["titleArabic"], d["textArabic"],
          d["repeatCount"], d["virtueArabic"], d["sourceReference"], d["orderIndex"]) for d in adhkar]
    )

    # Q&A (41)
    qa = load_json("qa_items.json")
    cur.executemany(
        """INSERT INTO qa_items
           (categoryArabic, questionArabic, answerArabic, evidenceArabic,
            differencesArabic, sourceReference, isUserCreated)
           VALUES (?,?,?,?,?,?,?)""",
        [(q["categoryArabic"], q["questionArabic"], q["answerArabic"], q["evidenceArabic"],
          q["differencesArabic"], q["sourceReference"], q.get("isUserCreated", 0)) for q in qa]
    )

    # Quiz questions (108)
    quizzes = load_json("quiz_questions.json")
    cur.executemany(
        """INSERT INTO quiz_questions
           (categoryKey, categoryArabic, difficulty, questionArabic, optionsJson,
            correctIndex, explanationArabic, sourceReference, isUserCreated)
           VALUES (?,?,?,?,?,?,?,?,?)""",
        [(q["categoryKey"], q["categoryArabic"], q["difficulty"], q["questionArabic"],
          q["optionsJson"], q["correctIndex"], q["explanationArabic"],
          q["sourceReference"], q.get("isUserCreated", 0)) for q in quizzes]
    )

    # Achievements (8)
    ach = load_json("achievements.json")
    cur.executemany(
        "INSERT OR REPLACE INTO achievements VALUES (?,?,?,?,?)",
        [(a["code"], a["titleArabic"], a["descriptionArabic"], a["points"], a["unlockedAt"]) for a in ach]
    )

    conn.commit()
    print("-> Curated tables populated successfully.")

def print_summary(conn: sqlite3.Connection):
    cur = conn.cursor()
    tables = [
        "surahs", "ayahs", "warsh_ayahs", "tafsir_entries", "asbab_nuzul",
        "hadith_collections", "hadiths", "articles", "allah_names",
        "learning_lessons", "fiqh_comparisons", "prophet_stories",
        "adhkar", "qa_items", "quiz_questions", "achievements"
    ]
    print("\n=== DATABASE SUMMARY ===")
    for t in tables:
        cnt = cur.execute(f"SELECT COUNT(*) FROM {t}").fetchone()[0]
        print(f"  {t:22s}: {cnt}")
    size_mb = os.path.getsize(OUT_DB) / (1024 * 1024)
    print(f"  DB File Size          : {size_mb:.2f} MB")

    # Tafsir breakdown
    print("\n=== TAFSIR BREAKDOWN ===")
    for k, c in cur.execute("SELECT sourceKey, COUNT(*) FROM tafsir_entries GROUP BY sourceKey").fetchall():
        print(f"  {k:36s}: {c}")

    # Articles breakdown
    print("\n=== ARTICLES BREAKDOWN ===")
    for k, c in cur.execute("SELECT sectionKey, COUNT(*) FROM articles GROUP BY sectionKey").fetchall():
        print(f"  {k:16s}: {c}")

def main():
    if os.path.exists(OUT_DB):
        os.remove(OUT_DB)
    conn = sqlite3.connect(OUT_DB)
    create_schema(conn)
    populate_quran_and_muyassar(conn)
    populate_warsh_quran(conn)
    populate_additional_tafsirs(conn)
    populate_hadiths(conn)
    populate_curated_tables(conn)
    conn.execute("VACUUM")
    conn.commit()
    print_summary(conn)
    conn.close()
    print("\nDONE: " + OUT_DB)

if __name__ == "__main__":
    main()
