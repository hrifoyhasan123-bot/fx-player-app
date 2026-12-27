package com.example

import android.app.Application
import android.content.Context
import com.example.data.importer.LocalMediaImporter
import com.example.data.local.SurOChobiDatabase
import com.example.data.preferences.UserPreferencesRepository
import com.example.data.repository.MediaRepository
import com.example.playback.PlaybackControllerManager

class AppContainer(context: Context) {
    private val database: SurOChobiDatabase = SurOChobiDatabase.build(context)
    private val importer: LocalMediaImporter = LocalMediaImporter(context)

    val mediaRepository: MediaRepository = MediaRepository(
        mediaDao = database.mediaDao(),
        playlistDao = database.playlistDao(),
        importer = importer
    )

    val userPreferencesRepository: UserPreferencesRepository = UserPreferencesRepository(context)

    val playbackControllerManager: PlaybackControllerManager = PlaybackControllerManager(
        context = context,
        mediaRepository = mediaRepository
    )
}

class SurOChobiApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}
