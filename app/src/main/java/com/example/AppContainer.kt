package com.example

import android.content.Context
import com.example.ai.GeminiAiService
import com.example.ai.ImageSanitizer
import com.example.data.MictionRepository
import com.example.data.PreferencesRepository
import com.example.data.UrosnapDatabase
import com.example.notifications.ReminderScheduler

class AppContainer(context: Context) {
    val appContext: Context = context.applicationContext
    val database: UrosnapDatabase by lazy { UrosnapDatabase.getInstance(appContext) }
    val preferencesRepository: PreferencesRepository by lazy { PreferencesRepository(appContext) }
    val mictionRepository: MictionRepository by lazy {
        MictionRepository(database.urosnapDao(), preferencesRepository)
    }
    val geminiAiService: GeminiAiService by lazy { GeminiAiService() }

    init {
        ReminderScheduler.ensureChannel(appContext)
        // Safety sweep: ensure no stray temp scan photos remain between sessions
        ImageSanitizer.purgeAllTempScans(appContext)
    }
}
