package com.calmlauncher.data.repo

import android.content.ComponentName
import android.content.Context
import android.content.pm.LauncherActivityInfo
import android.content.pm.LauncherApps
import android.os.Build
import android.os.Process
import android.os.UserHandle
import android.os.UserManager
import com.calmlauncher.data.db.AppOverrideDao
import com.calmlauncher.data.db.AppOverrideEntity
import com.calmlauncher.data.model.AppInfo
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class AppRepository(
    private val context: Context,
    private val dao: AppOverrideDao,
    unreadCountsFlow: StateFlow<Map<String, Int>>
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val launcherApps = context.getSystemService(Context.LAUNCHER_APPS_SERVICE) as LauncherApps
    private val userManager = context.getSystemService(Context.USER_SERVICE) as UserManager

    private val rawAppsFlow = MutableStateFlow<List<AppInfo>>(emptyList())

    val appsFlow: StateFlow<List<AppInfo>> = combine(
        rawAppsFlow,
        dao.observeAll(),
        unreadCountsFlow
    ) { rawApps, overrides, unreadCounts ->
        val overrideMap = overrides.associateBy { it.uniqueKey }
        val baseList = if (rawApps.isNotEmpty()) {
            rawApps
        } else {
            // Instant startup from Room cache before LauncherApps finishes loading
            overrides.map { entity ->
                AppInfo(
                    packageName = entity.packageName,
                    activityName = entity.activityName,
                    label = entity.cachedLabel,
                    userSerialNumber = entity.userSerialNumber,
                    isWorkProfile = entity.isWorkProfile,
                    isPrivateSpace = entity.isPrivateSpace
                )
            }
        }

        baseList.map { app ->
            val ov = overrideMap[app.uniqueKey]
            app.copy(
                customLabel = ov?.customLabel,
                customIconKey = ov?.customIconKey,
                isHidden = ov?.isHidden ?: false,
                launchCount = ov?.launchCount ?: 0,
                unreadCount = unreadCounts[app.packageName] ?: 0
            )
        }
    }.stateIn(scope, SharingStarted.Eagerly, emptyList())

    private val callback = object : LauncherApps.Callback() {
        override fun onPackageRemoved(packageName: String?, user: UserHandle?) {
            refreshApps()
        }

        override fun onPackageAdded(packageName: String?, user: UserHandle?) {
            refreshApps()
        }

        override fun onPackageChanged(packageName: String?, user: UserHandle?) {
            refreshApps()
        }

        override fun onPackagesAvailable(packageNames: Array<out String>?, user: UserHandle?, replacing: Boolean) {
            refreshApps()
        }

        override fun onPackagesUnavailable(packageNames: Array<out String>?, user: UserHandle?, replacing: Boolean) {
            refreshApps()
        }
    }

    init {
        launcherApps.registerCallback(callback)
        refreshApps()
    }

    fun refreshApps() {
        scope.launch {
            val myUser = Process.myUserHandle()
            val profiles = runCatching { userManager.userProfiles }.getOrDefault(listOf(myUser))
            val loaded = mutableListOf<AppInfo>()

            for (profile in profiles) {
                val serial = userManager.getSerialNumberForUser(profile)
                val isPrimary = profile == myUser
                val isPrivate = if (Build.VERSION.SDK_INT >= 35 && !isPrimary) {
                    runCatching {
                        val userInfo = launcherApps.getLauncherUserInfo(profile)
                        userInfo?.userType == UserManager.USER_TYPE_PROFILE_PRIVATE
                    }.getOrDefault(false)
                } else {
                    false
                }
                val isWork = !isPrimary && !isPrivate

                val activities: List<LauncherActivityInfo> = runCatching {
                    launcherApps.getActivityList(null, profile)
                }.getOrDefault(emptyList())

                for (info in activities) {
                    if (info.applicationInfo.packageName == context.packageName) continue
                    loaded.add(
                        AppInfo(
                            packageName = info.applicationInfo.packageName,
                            activityName = info.componentName.className,
                            label = info.label?.toString() ?: info.applicationInfo.packageName,
                            userSerialNumber = serial,
                            isWorkProfile = isWork,
                            isPrivateSpace = isPrivate
                        )
                    )
                }
            }

            rawAppsFlow.value = loaded

            // Sync Room cache for instant next startup
            val existing = dao.getAllSync().associateBy { it.uniqueKey }
            val entities = loaded.map { app ->
                val prev = existing[app.uniqueKey]
                AppOverrideEntity(
                    uniqueKey = app.uniqueKey,
                    packageName = app.packageName,
                    activityName = app.activityName,
                    userSerialNumber = app.userSerialNumber,
                    cachedLabel = app.label,
                    customLabel = prev?.customLabel,
                    customIconKey = prev?.customIconKey,
                    isHidden = prev?.isHidden ?: false,
                    launchCount = prev?.launchCount ?: 0,
                    isWorkProfile = app.isWorkProfile,
                    isPrivateSpace = app.isPrivateSpace
                )
            }
            if (entities.isNotEmpty()) {
                dao.upsertAll(entities)
                dao.deleteRemovedApps(entities.map { it.uniqueKey })
            }
        }
    }

    fun launchApp(app: AppInfo): Boolean {
        val user = userManager.getUserForSerialNumber(app.userSerialNumber) ?: Process.myUserHandle()
        val component = ComponentName(app.packageName, app.activityName)
        return runCatching {
            launcherApps.startMainActivity(component, user, null, null)
            scope.launch {
                dao.incrementLaunchCount(app.uniqueKey)
            }
            true
        }.getOrDefault(false)
    }

    suspend fun setHidden(app: AppInfo, hidden: Boolean) {
        ensureOverrideExists(app)
        dao.setHidden(app.uniqueKey, hidden)
    }

    suspend fun setCustomLabel(app: AppInfo, customLabel: String?) {
        ensureOverrideExists(app)
        dao.setCustomLabel(app.uniqueKey, customLabel?.takeIf { it.isNotBlank() })
    }

    suspend fun setCustomIcon(app: AppInfo, customIconKey: String?) {
        ensureOverrideExists(app)
        dao.setCustomIcon(app.uniqueKey, customIconKey)
    }

    suspend fun resetAllOverrides() {
        dao.resetAllOverrides()
    }

    private suspend fun ensureOverrideExists(app: AppInfo) {
        if (dao.getByKey(app.uniqueKey) == null) {
            dao.upsert(
                AppOverrideEntity(
                    uniqueKey = app.uniqueKey,
                    packageName = app.packageName,
                    activityName = app.activityName,
                    userSerialNumber = app.userSerialNumber,
                    cachedLabel = app.label,
                    customLabel = app.customLabel,
                    customIconKey = app.customIconKey,
                    isHidden = app.isHidden,
                    launchCount = app.launchCount,
                    isWorkProfile = app.isWorkProfile,
                    isPrivateSpace = app.isPrivateSpace
                )
            )
        }
    }

    fun unregister() {
        runCatching { launcherApps.unregisterCallback(callback) }
    }
}
