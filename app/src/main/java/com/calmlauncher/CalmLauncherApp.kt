package com.calmlauncher

import android.app.Application
import com.calmlauncher.data.db.LauncherDatabase
import com.calmlauncher.data.prefs.SettingsDataStore
import com.calmlauncher.data.repo.AppRepository
import com.calmlauncher.service.LauncherNotificationListenerService

class CalmLauncherApp : Application() {

    lateinit var database: LauncherDatabase
        private set

    lateinit var settingsDataStore: SettingsDataStore
        private set

    lateinit var appRepository: AppRepository
        private set

    override fun onCreate() {
        super.onCreate()
        database = LauncherDatabase.getInstance(this)
        settingsDataStore = SettingsDataStore(this)
        appRepository = AppRepository(
            context = this,
            dao = database.appOverrideDao(),
            unreadCountsFlow = LauncherNotificationListenerService.unreadCounts
        )
    }
}
