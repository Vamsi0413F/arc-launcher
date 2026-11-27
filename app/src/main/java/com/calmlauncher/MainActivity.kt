package com.calmlauncher

import android.content.Intent
import android.content.pm.ActivityInfo
import android.content.res.Configuration
import android.graphics.Color
import android.os.Bundle
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.calmlauncher.data.model.GestureAction
import com.calmlauncher.data.model.GestureSlot
import com.calmlauncher.data.model.WeatherInfo
import com.calmlauncher.domain.GestureRouter
import com.calmlauncher.service.LauncherAccessibilityService
import com.calmlauncher.service.LauncherNotificationListenerService
import com.calmlauncher.service.WallpaperHelper
import com.calmlauncher.service.WallpaperPalette
import com.calmlauncher.service.WeatherBatteryUsageProvider
import com.calmlauncher.ui.hidden.HiddenAppsScreen
import com.calmlauncher.ui.home.HomeScreen
import com.calmlauncher.ui.pane.PaneAndNotificationsOverlay
import com.calmlauncher.ui.search.SearchOverlay
import com.calmlauncher.ui.settings.SettingsScreen
import com.calmlauncher.ui.setup.FirstTimeSetupScreen
import com.calmlauncher.ui.theme.ProvideLauncherTheme
import kotlinx.coroutines.launch

private enum class LauncherOverlay {
    NONE,
    PANE_OR_NOTIFICATIONS,
    SEARCH,
    HIDDEN_APPS,
    SETTINGS
}

class MainActivity : FragmentActivity() {

    private var activeOverlay by mutableStateOf(LauncherOverlay.NONE)
    private var initialPanePage by mutableIntStateOf(1)
    private var hiddenAppsUnlocked by mutableStateOf(false)
    private var privateSpaceUnlocked by mutableStateOf(false)
    private var homeButtonTrigger by mutableIntStateOf(0)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT)
        )

        val app = application as CalmLauncherApp

        // Immediately re-lock Hidden Apps and Private Space when leaving the launcher
        lifecycle.addObserver(LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP) {
                hiddenAppsUnlocked = false
                privateSpaceUnlocked = false
                if (activeOverlay == LauncherOverlay.HIDDEN_APPS) {
                    activeOverlay = LauncherOverlay.NONE
                }
            }
        })

        setContent {
            val settings by app.settingsDataStore.settingsFlow.collectAsState(
                initial = com.calmlauncher.data.model.LauncherSettings()
            )
            val apps by app.appRepository.appsFlow.collectAsState()
            val allNotifications by LauncherNotificationListenerService.notifications.collectAsState()
            val listenerConnected by LauncherNotificationListenerService.isConnected.collectAsState()
            val mediaState by LauncherNotificationListenerService.mediaState.collectAsState()

            val scope = rememberCoroutineScope()
            val listState = rememberLazyListState()

            var palette by remember { mutableStateOf(WallpaperPalette()) }
            var weather by remember {
                mutableStateOf(WeatherInfo(28, "Cloudy", settings.weatherFixedCity))
            }
            var batteryPercent by remember {
                mutableIntStateOf(WeatherBatteryUsageProvider.getBatteryPercent(this))
            }
            var screenTime by remember {
                mutableStateOf(WeatherBatteryUsageProvider.getScreenTimeTodayFormatted(this))
            }

            // Orientation: portrait by default, optional landscape on tablets
            LaunchedEffect(settings.allowLandscapeOnTablet) {
                val isTablet = resources.configuration.smallestScreenWidthDp >= 600
                requestedOrientation = if (settings.allowLandscapeOnTablet && isTablet) {
                    ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
                } else {
                    ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
                }
            }

            LaunchedEffect(settings.glassBlurRadius) {
                palette = WallpaperHelper.loadWallpaperPalette(this@MainActivity, settings.glassBlurRadius)
            }

            LaunchedEffect(settings.weatherAutoLocation, settings.weatherFixedCity) {
                weather = WeatherBatteryUsageProvider.fetchWeather(
                    context = this@MainActivity,
                    autoLocation = settings.weatherAutoLocation,
                    fixedCity = settings.weatherFixedCity
                )
                batteryPercent = WeatherBatteryUsageProvider.getBatteryPercent(this@MainActivity)
                screenTime = WeatherBatteryUsageProvider.getScreenTimeTodayFormatted(this@MainActivity)
            }

            // Home button press while already on clean Home scrolls list to top
            LaunchedEffect(homeButtonTrigger) {
                if (homeButtonTrigger > 0 && activeOverlay == LauncherOverlay.NONE) {
                    listState.animateScrollToItem(0)
                }
            }

            // Filter notifications: hidden apps' notifications never appear on the normal notifications page
            val hiddenPackages = remember(apps) {
                apps.filter { it.isHidden }.map { it.packageName }.toSet()
            }
            val visibleNotifications = remember(allNotifications, hiddenPackages) {
                allNotifications.filterNot { it.packageName in hiddenPackages }
            }
            val hiddenNotifications = remember(allNotifications, hiddenPackages) {
                allNotifications.filter { it.packageName in hiddenPackages }
            }

            // Back button / predictive back: closes top layer one at a time; does nothing on clean home
            BackHandler(enabled = true) {
                when (activeOverlay) {
                    LauncherOverlay.SEARCH,
                    LauncherOverlay.PANE_OR_NOTIFICATIONS,
                    LauncherOverlay.SETTINGS -> activeOverlay = LauncherOverlay.NONE
                    LauncherOverlay.HIDDEN_APPS -> {
                        hiddenAppsUnlocked = false
                        activeOverlay = LauncherOverlay.NONE
                    }
                    LauncherOverlay.NONE -> {
                        // Do nothing: a launcher never exits on Back
                    }
                }
            }

            fun executeGesture(slot: GestureSlot) {
                when (val action = GestureRouter.resolve(slot, settings.gestureMap)) {
                    GestureAction.OpenControlPane -> {
                        initialPanePage = 1
                        activeOverlay = LauncherOverlay.PANE_OR_NOTIFICATIONS
                    }
                    GestureAction.OpenNotifications -> {
                        initialPanePage = 0
                        activeOverlay = LauncherOverlay.PANE_OR_NOTIFICATIONS
                    }
                    GestureAction.OpenSearch -> {
                        activeOverlay = LauncherOverlay.SEARCH
                    }
                    GestureAction.OpenHiddenApps -> {
                        authenticateBiometric(
                            title = "Unlock Hidden Apps",
                            subtitle = "Verify your identity to view hidden apps",
                            onSuccess = {
                                hiddenAppsUnlocked = true
                                activeOverlay = LauncherOverlay.HIDDEN_APPS
                            }
                        )
                    }
                    GestureAction.LockScreen -> {
                        LauncherAccessibilityService.lockScreen()
                    }
                    GestureAction.OpenRecents -> {
                        LauncherAccessibilityService.openRecents()
                    }
                    is GestureAction.LaunchApp -> {
                        val target = apps.firstOrNull { it.packageName == action.packageName }
                        if (target != null) app.appRepository.launchApp(target)
                    }
                    GestureAction.Nothing -> Unit
                }
            }

            ProvideLauncherTheme(settings = settings, palette = palette) {
                Box(modifier = Modifier.fillMaxSize()) {
                    if (!settings.setupCompleted) {
                        FirstTimeSetupScreen(
                            settings = settings,
                            palette = palette,
                            allApps = apps,
                            onUpdateSettings = { transform ->
                                scope.launch { app.settingsDataStore.update(transform) }
                            },
                            onFinishSetup = {
                                scope.launch {
                                    app.settingsDataStore.update { it.copy(setupCompleted = true) }
                                }
                            }
                        )
                    } else {
                        HomeScreen(
                            apps = apps,
                            settings = settings,
                            palette = palette,
                            weather = weather,
                            batteryPercent = batteryPercent,
                            screenTimeFormatted = screenTime,
                            listState = listState,
                            privateSpaceUnlocked = privateSpaceUnlocked,
                            onUnlockPrivateSpace = {
                                authenticateBiometric(
                                    title = "Unlock Private Space",
                                    subtitle = "Verify your identity to view Private Space apps",
                                    onSuccess = { privateSpaceUnlocked = true }
                                )
                            },
                            onLaunchApp = { appInfo -> app.appRepository.launchApp(appInfo) },
                            onGestureTriggered = ::executeGesture,
                            onOpenSettings = { activeOverlay = LauncherOverlay.SETTINGS }
                        )

                        // Notifications & Control Pane overlay
                        AnimatedVisibility(
                            visible = activeOverlay == LauncherOverlay.PANE_OR_NOTIFICATIONS,
                            enter = slideInVertically { -it } + fadeIn(),
                            exit = slideOutVertically { -it } + fadeOut()
                        ) {
                            PaneAndNotificationsOverlay(
                                initialPage = initialPanePage,
                                settings = settings,
                                palette = palette,
                                notifications = visibleNotifications,
                                listenerConnected = listenerConnected,
                                mediaState = mediaState,
                                onDismissNotification = { key ->
                                    LauncherNotificationListenerService.dismissNotification(key)
                                },
                                onClearAllNotifications = {
                                    LauncherNotificationListenerService.clearNotifications(
                                        visibleNotifications.map { it.key }
                                    )
                                },
                                onOpenNotification = { key ->
                                    LauncherNotificationListenerService.openNotification(this@MainActivity, key)
                                },
                                onUpdateTiles = { tiles ->
                                    scope.launch {
                                        app.settingsDataStore.update { it.copy(controlPaneTiles = tiles) }
                                    }
                                },
                                onToggleReelsBlocker = {
                                    scope.launch {
                                        app.settingsDataStore.update {
                                            it.copy(reelsBlockerActive = !it.reelsBlockerActive)
                                        }
                                    }
                                },
                                onClose = { activeOverlay = LauncherOverlay.NONE }
                            )
                        }

                        // Search overlay
                        AnimatedVisibility(
                            visible = activeOverlay == LauncherOverlay.SEARCH,
                            enter = slideInVertically { it } + fadeIn(),
                            exit = slideOutVertically { it } + fadeOut()
                        ) {
                            SearchOverlay(
                                apps = apps,
                                settings = settings,
                                palette = palette,
                                onLaunchApp = { appInfo ->
                                    app.appRepository.launchApp(appInfo)
                                    activeOverlay = LauncherOverlay.NONE
                                },
                                onOpenLauncherSettings = {
                                    activeOverlay = LauncherOverlay.SETTINGS
                                },
                                onClose = { activeOverlay = LauncherOverlay.NONE }
                            )
                        }

                        // Hidden Apps overlay (re-locks immediately on leaving)
                        AnimatedVisibility(
                            visible = activeOverlay == LauncherOverlay.HIDDEN_APPS && hiddenAppsUnlocked,
                            enter = fadeIn(),
                            exit = fadeOut()
                        ) {
                            HiddenAppsScreen(
                                allApps = apps,
                                hiddenNotifications = hiddenNotifications,
                                settings = settings,
                                palette = palette,
                                onLaunchApp = { appInfo -> app.appRepository.launchApp(appInfo) },
                                onToggleHidden = { appInfo, hidden ->
                                    scope.launch { app.appRepository.setHidden(appInfo, hidden) }
                                },
                                onDismissNotification = { key ->
                                    LauncherNotificationListenerService.dismissNotification(key)
                                },
                                onClearAllNotifications = {
                                    LauncherNotificationListenerService.clearNotifications(
                                        hiddenNotifications.map { it.key }
                                    )
                                },
                                onOpenNotification = { key ->
                                    LauncherNotificationListenerService.openNotification(this@MainActivity, key)
                                },
                                onClose = {
                                    hiddenAppsUnlocked = false
                                    activeOverlay = LauncherOverlay.NONE
                                }
                            )
                        }

                        // Settings overlay
                        AnimatedVisibility(
                            visible = activeOverlay == LauncherOverlay.SETTINGS,
                            enter = fadeIn(),
                            exit = fadeOut()
                        ) {
                            SettingsScreen(
                                settings = settings,
                                allApps = apps,
                                onUpdateSettings = { transform ->
                                    scope.launch { app.settingsDataStore.update(transform) }
                                },
                                onApplyPreset = { preset ->
                                    scope.launch { app.settingsDataStore.applyPreset(preset) }
                                },
                                onExportJson = { app.settingsDataStore.exportJson(settings) },
                                onImportJson = { raw ->
                                    scope.launch { app.settingsDataStore.importJson(raw) }
                                },
                                onResetDefaults = {
                                    scope.launch {
                                        app.settingsDataStore.resetToDefaults(keepSetupCompleted = true)
                                        app.appRepository.resetAllOverrides()
                                    }
                                },
                                onSetAppHidden = { appInfo, hidden ->
                                    scope.launch { app.appRepository.setHidden(appInfo, hidden) }
                                },
                                onSetAppCustomLabel = { appInfo, label ->
                                    scope.launch { app.appRepository.setCustomLabel(appInfo, label) }
                                },
                                onBack = { activeOverlay = LauncherOverlay.NONE }
                            )
                        }
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        if (intent.action == Intent.ACTION_MAIN && intent.hasCategory(Intent.CATEGORY_HOME)) {
            if (activeOverlay != LauncherOverlay.NONE) {
                hiddenAppsUnlocked = false
                privateSpaceUnlocked = false
                activeOverlay = LauncherOverlay.NONE
            } else {
                homeButtonTrigger += 1
            }
        }
    }

    private fun authenticateBiometric(
        title: String,
        subtitle: String,
        onSuccess: () -> Unit
    ) {
        val bm = BiometricManager.from(this)
        val authenticators = BiometricManager.Authenticators.BIOMETRIC_STRONG or
            BiometricManager.Authenticators.BIOMETRIC_WEAK or
            BiometricManager.Authenticators.DEVICE_CREDENTIAL

        val canAuth = bm.canAuthenticate(authenticators)
        if (canAuth == BiometricManager.BIOMETRIC_ERROR_NONE_ENROLLED ||
            canAuth == BiometricManager.BIOMETRIC_ERROR_NO_HARDWARE
        ) {
            // Graceful fallback when device has no screen lock or biometric hardware
            onSuccess()
            return
        }

        val executor = ContextCompat.getMainExecutor(this)
        val prompt = BiometricPrompt(
            this,
            executor,
            object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                    super.onAuthenticationSucceeded(result)
                    onSuccess()
                }
            }
        )

        val info = BiometricPrompt.PromptInfo.Builder()
            .setTitle(title)
            .setSubtitle(subtitle)
            .setAllowedAuthenticators(authenticators)
            .build()

        prompt.authenticate(info)
    }
}
