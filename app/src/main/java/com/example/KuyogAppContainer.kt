package com.example

import android.content.Context
import com.example.data.ai.AiRepository
import com.example.data.explore.ExploreRepository
import com.example.data.local.KuyogDatabase
import com.example.data.local.LocalDataRepository
import com.example.data.prefs.UserPreferencesRepository
import com.example.data.voice.VoiceController

class KuyogAppContainer(context: Context) {
    private val appContext = context.applicationContext
    val database: KuyogDatabase by lazy { KuyogDatabase.getInstance(appContext) }
    val localRepo: LocalDataRepository by lazy { LocalDataRepository(database.kuyogDao()) }
    val prefsRepo: UserPreferencesRepository by lazy { UserPreferencesRepository(appContext) }
    val aiRepo: AiRepository by lazy { AiRepository() }
    val exploreRepo: ExploreRepository by lazy { ExploreRepository(appContext, localRepo) }
    val voiceController: VoiceController by lazy { VoiceController(appContext) }
}
