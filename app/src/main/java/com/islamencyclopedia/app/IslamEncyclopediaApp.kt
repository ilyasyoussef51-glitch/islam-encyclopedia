package com.islamencyclopedia.app

import android.app.Application
import com.islamencyclopedia.app.data.audio.QuranAudioPlayerManager
import com.islamencyclopedia.app.data.db.EncyclopediaDatabase
import com.islamencyclopedia.app.data.download.ContentDownloadManager
import com.islamencyclopedia.app.data.notifications.NotificationChannels
import com.islamencyclopedia.app.data.prefs.UserPreferencesRepository
import com.islamencyclopedia.app.data.repository.EncyclopediaRepository

class IslamEncyclopediaApp : Application() {
    lateinit var database: EncyclopediaDatabase
        private set
    lateinit var prefs: UserPreferencesRepository
        private set
    lateinit var downloadManager: ContentDownloadManager
        private set
    lateinit var audioPlayer: QuranAudioPlayerManager
        private set
    lateinit var repository: EncyclopediaRepository
        private set

    override fun onCreate() {
        super.onCreate()
        NotificationChannels.ensureCreated(this)
        database = EncyclopediaDatabase.getInstance(this)
        prefs = UserPreferencesRepository(this)
        downloadManager = ContentDownloadManager(this, database)
        audioPlayer = QuranAudioPlayerManager(this, downloadManager)
        repository = EncyclopediaRepository(database, downloadManager)
    }
}
