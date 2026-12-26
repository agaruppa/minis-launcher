package io.github.agaruppa.minislauncher.service

import android.app.Notification
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.LauncherApps
import android.content.res.Resources
import android.os.Build
import android.os.Handler
import android.os.HandlerThread
import android.os.PowerManager
import android.os.Process
import android.os.UserHandle
import android.os.UserManager
import android.provider.Settings
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import io.github.agaruppa.minislauncher.data.notification.NotificationPreviewStore
import io.github.agaruppa.minislauncher.data.notification.RawNotificationInfo
import io.github.agaruppa.minislauncher.data.notification.buildHubNotifications
import io.github.agaruppa.minislauncher.R
import io.github.agaruppa.minislauncher.data.notification.buildNotificationPreviews
import io.github.agaruppa.minislauncher.util.AppLocale
import java.util.concurrent.ConcurrentHashMap

/**
 * Minimal NotificationListenerService required by MediaSessionManager, ephemeral Home
 * notification count badges, the in-RAM Notification Hub and the inline lists under app rows. Stores zero data to disk,
 * and holds zero Bitmaps/PendingIntents.
 */
class MediaNotificationListener : NotificationListenerService() {

    private val syncThread = HandlerThread("MediaNotificationSync").apply { start() }
    private val syncHandler = Handler(syncThread.looper)
    private val syncRunnable = Runnable { syncActiveNotifications() }
    private val appLabelCache = ConcurrentHashMap<String, String>()

    private data class LocalizedResourcesCache(val tag: String, val resources: Resources)

    @Volatile
    private var localizedResourcesCache: LocalizedResourcesCache? = null

    /**
     * The service context is not wrapped with the saved language, so resolve
     * the resources once per language instead of on every notification.
     */
    private fun localizedResources(): Resources {
        val tag = AppLocale.selectedTag(this)
        val cached = localizedResourcesCache
        if (cached != null && tag == cached.tag) return cached.resources
        val resources = AppLocale.wrap(this).resources
        localizedResourcesCache = LocalizedResourcesCache(tag, resources)
        return resources
    }

    private fun scheduleSync(immediate: Boolean = false) {
        syncHandler.removeCallbacks(syncRunnable)
        if (!NotificationPreviewStore.shouldSyncLive) return
        if (immediate) {
            syncHandler.post(syncRunnable)
        } else {
            syncHandler.postDelayed(syncRunnable, SYNC_DEBOUNCE_MS)
        }
    }

    override fun onListenerConnected() {
        super.onListenerConnected()
        NotificationPreviewStore.registerRefreshHook { scheduleSync(immediate = true) }
        NotificationPreviewStore.registerDismissHook { key ->
            runCatching { cancelNotification(key) }
        }
        if (NotificationPreviewStore.shouldSyncLive) {
            scheduleSync(immediate = true)
        }
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        if (NotificationPreviewStore.shouldSyncLive && sbn?.packageName != packageName) {
            scheduleSync(immediate = false)
        }
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification?) {
        if (NotificationPreviewStore.shouldSyncLive && sbn?.packageName != packageName) {
            scheduleSync(immediate = false)
        }
    }

    override fun onListenerDisconnected() {
        super.onListenerDisconnected()
        syncHandler.removeCallbacks(syncRunnable)
        appLabelCache.clear()
        localizedResourcesCache = null
        NotificationPreviewStore.registerRefreshHook(null)
        NotificationPreviewStore.registerDismissHook(null)
        NotificationPreviewStore.clear()
    }

    override fun onDestroy() {
        syncHandler.removeCallbacks(syncRunnable)
        appLabelCache.clear()
        localizedResourcesCache = null
        NotificationPreviewStore.registerRefreshHook(null)
        NotificationPreviewStore.registerDismissHook(null)
        syncThread.quitSafely()
        super.onDestroy()
    }

    private fun isPrivateSpaceProfile(launcherApps: LauncherApps?, user: UserHandle): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.VANILLA_ICE_CREAM) return false
        val userType = runCatching { launcherApps?.getLauncherUserInfo(user)?.userType }.getOrNull()
        return userType == USER_TYPE_PROFILE_PRIVATE
    }

    private fun resolveAppLabel(
        launcherApps: LauncherApps?,
        pkg: String,
        user: UserHandle,
        serial: Long,
    ): String {
        val cacheKey = "$pkg|$serial"
        appLabelCache[cacheKey]?.let { return it }
        val resolved = runCatching {
            val ai = launcherApps?.getApplicationInfo(pkg, 0, user)
                ?: if (user == Process.myUserHandle()) packageManager.getApplicationInfo(pkg, 0) else null
            ai?.let { packageManager.getApplicationLabel(it).toString() }?.takeIf { it.isNotBlank() }
        }.getOrNull()
        if (resolved != null) {
            appLabelCache[cacheKey] = resolved
            return resolved
        }
        return pkg
    }

    private fun syncActiveNotifications() {
        val badgesEnabled = NotificationPreviewStore.isEnabled
        // Titles and texts are read only for the Hub or the inline lists under app rows.
        val detailsEnabled = NotificationPreviewStore.needsDetails
        if (!badgesEnabled && !detailsEnabled) {
            NotificationPreviewStore.clear()
            return
        }
        if (!NotificationPreviewStore.isHomeActive) return
        val powerManager = getSystemService(Context.POWER_SERVICE) as? PowerManager
        if (powerManager != null && !powerManager.isInteractive) return
        val active = runCatching { activeNotifications }.getOrNull().orEmpty()
        val userManager = getSystemService(Context.USER_SERVICE) as? UserManager
        val launcherApps = getSystemService(Context.LAUNCHER_APPS_SERVICE) as? LauncherApps
        val rawList = active.mapNotNull { sbn ->
            // Private Space notifications are never surfaced or persisted outside Private Space.
            if (isPrivateSpaceProfile(launcherApps, sbn.user)) return@mapNotNull null
            val notif = sbn.notification
            val serial = userManager?.getSerialNumberForUser(sbn.user)?.takeIf { it >= 0L } ?: 0L
            val extras = if (detailsEnabled) notif.extras else null
            val title = extras?.getCharSequence(Notification.EXTRA_TITLE)?.toString()
            val text = (extras?.getCharSequence(Notification.EXTRA_BIG_TEXT)
                ?: extras?.getCharSequence(Notification.EXTRA_TEXT))?.toString()
            RawNotificationInfo(
                packageName = sbn.packageName,
                userSerialNumber = serial,
                title = title,
                text = text,
                flags = notif.flags,
                category = notif.category,
                postTime = sbn.postTime,
                key = sbn.key.orEmpty(),
                appLabel = if (detailsEnabled) resolveAppLabel(launcherApps, sbn.packageName, sbn.user, serial) else "",
            )
        }
        if (badgesEnabled) {
            val resources = localizedResources()
            NotificationPreviewStore.update(
                buildNotificationPreviews(
                    notifications = rawList,
                    selfPackageName = packageName,
                    emptyMessage = { count ->
                        resources.getQuantityString(
                            R.plurals.notification_preview_count,
                            count,
                            count,
                        )
                    },
                ),
            )
        } else {
            NotificationPreviewStore.update(emptyMap())
        }
        if (detailsEnabled) {
            NotificationPreviewStore.updateHub(buildHubNotifications(rawList, packageName))
        } else {
            NotificationPreviewStore.updateHub(emptyList())
        }
    }

    companion object {
        private const val SYNC_DEBOUNCE_MS = 150L
        private const val USER_TYPE_PROFILE_PRIVATE = "android.os.usertype.profile.PRIVATE"

        fun componentName(context: Context): ComponentName =
            ComponentName(context, MediaNotificationListener::class.java)

        fun isEnabled(context: Context): Boolean {
            val enabled = Settings.Secure.getString(
                context.contentResolver,
                "enabled_notification_listeners",
            ) ?: return false
            val component = componentName(context)
            val full = component.flattenToString()
            val short = component.flattenToShortString()
            return enabled.split(':').any { it == full || it == short }
        }

        fun openSettings(context: Context) {
            runCatching {
                context.startActivity(
                    Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                )
            }
        }
    }
}
