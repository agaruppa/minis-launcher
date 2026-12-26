package io.github.agaruppa.minislauncher.util

import android.annotation.SuppressLint
import android.app.ActivityOptions
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.LauncherApps
import android.graphics.Bitmap
import android.graphics.Rect
import android.os.Build
import android.os.Bundle
import android.os.Process
import android.os.UserHandle
import android.view.View
import android.window.SplashScreen
import androidx.core.graphics.scale

data class AppLaunchTransition(
    val sourceBounds: Rect,
    val options: Bundle,
)

internal fun computeScreenBounds(
    boundsInWindow: Rect,
    viewInWindowX: Int,
    viewInWindowY: Int,
    viewOnScreenX: Int,
    viewOnScreenY: Int,
): Rect = Rect(boundsInWindow).apply {
    offset(viewOnScreenX - viewInWindowX, viewOnScreenY - viewInWindowY)
}

object AppLauncher {

    private const val TAG = "AppLauncher"

    @SuppressLint("NewApi")
    fun buildLaunchTransition(
        hostView: View,
        boundsInWindow: Rect,
        thumbnail: Bitmap? = null,
        sdkInt: Int = Build.VERSION.SDK_INT,
    ): AppLaunchTransition? {
        if (!hostView.isAttachedToWindow || boundsInWindow.isEmpty) return null

        val viewInWindow = IntArray(2)
        val viewOnScreen = IntArray(2)
        hostView.getLocationInWindow(viewInWindow)
        hostView.getLocationOnScreen(viewOnScreen)

        val sourceBounds = computeScreenBounds(
            boundsInWindow = boundsInWindow,
            viewInWindowX = viewInWindow[0],
            viewInWindowY = viewInWindow[1],
            viewOnScreenX = viewOnScreen[0],
            viewOnScreenY = viewOnScreen[1],
        )
        val localX = boundsInWindow.left - viewInWindow[0]
        val localY = boundsInWindow.top - viewInWindow[1]

        val options = if (thumbnail != null && !thumbnail.isRecycled) {
            val targetW = boundsInWindow.width().coerceAtLeast(1)
            val targetH = boundsInWindow.height().coerceAtLeast(1)
            val scaled = if (thumbnail.width == targetW && thumbnail.height == targetH) {
                thumbnail
            } else {
                thumbnail.scale(targetW, targetH)
            }
            ActivityOptions.makeThumbnailScaleUpAnimation(hostView, scaled, localX, localY)
        } else {
            ActivityOptions.makeScaleUpAnimation(
                hostView,
                localX,
                localY,
                boundsInWindow.width(),
                boundsInWindow.height(),
            )
        }
        hostView.display?.let { options.launchDisplayId = it.displayId }
        if (sdkInt >= Build.VERSION_CODES.TIRAMISU) {
            options.setSplashScreenStyle(SplashScreen.SPLASH_SCREEN_STYLE_ICON)
        }
        return AppLaunchTransition(sourceBounds = sourceBounds, options = options.toBundle())
    }

    fun launch(
        context: Context,
        packageName: String,
        activityClassName: String? = null,
        userHandle: UserHandle = Process.myUserHandle(),
        transition: AppLaunchTransition? = null,
    ): Boolean {
        if (packageName.isBlank()) return false

        val launcherApps = context.getSystemService(Context.LAUNCHER_APPS_SERVICE) as LauncherApps

        return try {
            if (activityClassName != null) {
                val componentName = ComponentName(packageName, activityClassName)
                launcherApps.startMainActivity(
                    componentName,
                    userHandle,
                    transition?.sourceBounds,
                    transition?.options,
                )
                true
            } else {
                val activities = launcherApps.getActivityList(packageName, userHandle)
                if (activities.isNotEmpty()) {
                    launcherApps.startMainActivity(
                        activities[0].componentName,
                        userHandle,
                        transition?.sourceBounds,
                        transition?.options,
                    )
                    true
                } else if (userHandle == android.os.Process.myUserHandle()) {
                    // Fallback: use PackageManager only for the primary profile so paused Work
                    // Profile or locked Private Space apps never accidentally launch the personal copy.
                    val intent = context.packageManager.getLaunchIntentForPackage(packageName)
                    if (intent != null) {
                        context.startActivity(intent, transition?.options)
                        true
                    } else {
                        false
                    }
                } else {
                    false
                }
            }
        } catch (e: Exception) {
            AppLogger.e(TAG, "launch failed: $packageName", e)
            false
        }
    }
}
