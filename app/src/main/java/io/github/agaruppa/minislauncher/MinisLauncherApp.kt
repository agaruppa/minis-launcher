package io.github.agaruppa.minislauncher

import android.app.Application
import android.content.Context
import io.github.agaruppa.minislauncher.util.AppIconCache
import io.github.agaruppa.minislauncher.util.AppLocale
import io.github.agaruppa.minislauncher.util.CrashHandler
import io.github.agaruppa.minislauncher.util.ShortcutIconCache
import dagger.hilt.android.HiltAndroidApp

@HiltAndroidApp
class MinisLauncherApp : Application() {
    override fun attachBaseContext(base: Context) {
        super.attachBaseContext(AppLocale.wrap(base))
    }

    override fun onCreate() {
        super.onCreate()
        Thread.setDefaultUncaughtExceptionHandler(
            CrashHandler(this, Thread.getDefaultUncaughtExceptionHandler())
        )
    }

    override fun onTrimMemory(level: Int) {
        super.onTrimMemory(level)
        AppIconCache.trimMemory(level)
        // TRIM_MEMORY_UI_VISIBLE is a hidden constant with the same value as TRIM_MEMORY_UI_HIDDEN
        // (20): either way the icons may have been trimmed, so ask for a background prewarm that
        // the next Home resume picks up.
        if (level == android.content.ComponentCallbacks2.TRIM_MEMORY_UI_HIDDEN) {
            AppIconCache.requestPrewarm()
        }
        if (level >= android.content.ComponentCallbacks2.TRIM_MEMORY_RUNNING_LOW) ShortcutIconCache.clear()
    }
}
