package io.github.agaruppa.minislauncher.util

import android.app.Activity
import android.content.ComponentName
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.Paint
import android.graphics.PixelFormat
import android.graphics.PorterDuff
import android.graphics.Rect
import android.graphics.RectF
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.Message
import android.os.Messenger
import android.os.ParcelUuid
import android.os.UserHandle
import android.view.SurfaceHolder
import android.view.SurfaceView
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.annotation.RequiresApi
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.staticCompositionLocalOf
import io.github.agaruppa.minislauncher.data.model.AppInfo
import java.util.UUID
import kotlin.math.roundToInt

val LocalIconTransitionHost = staticCompositionLocalOf<HomeIconTransitionHost?> { null }
val LocalIsHomeSurface = compositionLocalOf { false }

class IconBoundsTarget(
    val appKeys: Set<String>,
    val components: List<ComponentName>,
    val userHandle: UserHandle,
    val isHomeSurface: Boolean,
    val isFolder: Boolean,
    val view: View,
    val boundsInWindow: Rect = Rect(),
    var thumbnailProvider: () -> Bitmap? = { null },
) {
    fun screenBoundsRectF(): RectF? {
        if (!view.isAttachedToWindow || boundsInWindow.isEmpty) return null
        val viewInWindow = IntArray(2)
        val viewOnScreen = IntArray(2)
        view.getLocationInWindow(viewInWindow)
        view.getLocationOnScreen(viewOnScreen)
        val screenRect = computeScreenBounds(
            boundsInWindow = boundsInWindow,
            viewInWindowX = viewInWindow[0],
            viewInWindowY = viewInWindow[1],
            viewOnScreenX = viewOnScreen[0],
            viewOnScreenY = viewOnScreen[1],
        )
        val rectF = RectF(screenRect)
        return rectF.takeIf {
            !it.isEmpty &&
                it.left.isFinite() &&
                it.top.isFinite() &&
                it.right.isFinite() &&
                it.bottom.isFinite()
        }
    }
}

internal fun selectReturnTarget(
    targets: Collection<IconBoundsTarget>,
    component: ComponentName,
    user: UserHandle,
): IconBoundsTarget? = targets
    .asSequence()
    .filter {
        it.isHomeSurface &&
            it.userHandle == user &&
            !it.boundsInWindow.isEmpty &&
            it.view.isAttachedToWindow
    }
    .mapNotNull { target ->
        val exact = component in target.components
        val samePackage = target.components.any { it.packageName == component.packageName }
        if (!samePackage) {
            null
        } else {
            val score = (if (target.isFolder) 0 else 4) + (if (exact) 2 else 1)
            target to score
        }
    }
    .maxByOrNull { it.second }
    ?.first

internal fun selectLaunchTarget(
    targets: Collection<IconBoundsTarget>,
    appKey: String,
    preferHome: Boolean,
): IconBoundsTarget? {
    val matching = targets.filter {
        appKey in it.appKeys &&
            !it.isFolder &&
            !it.boundsInWindow.isEmpty &&
            it.view.isAttachedToWindow
    }
    if (matching.isEmpty()) return null
    return if (preferHome) {
        matching.lastOrNull { it.isHomeSurface } ?: matching.lastOrNull()
    } else {
        matching.lastOrNull { !it.isHomeSurface } ?: matching.lastOrNull()
    }
}

/**
 * Tracks currently positioned app/folder icons so app launches animate from their icon
 * and Android 11+ gesture-navigation returns settle cleanly onto the matching Home icon.
 */
class HomeIconTransitionHost(private val activity: Activity) {
    private val targets = LinkedHashSet<IconBoundsTarget>()
    private val returnController =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) ReturnOverlayController(activity) else null

    fun register(target: IconBoundsTarget) {
        targets.add(target)
    }

    fun unregister(target: IconBoundsTarget) {
        targets.remove(target)
    }

    fun buildTransitionFor(app: AppInfo, preferHome: Boolean): AppLaunchTransition? {
        if (app.isPrivateSpace) return null
        val target = selectLaunchTarget(targets, app.appKey, preferHome) ?: return null
        return AppLauncher.buildLaunchTransition(
            hostView = target.view,
            boundsInWindow = Rect(target.boundsInWindow),
            thumbnail = target.thumbnailProvider(),
        )
    }

    fun onHomeIntent(intent: Intent) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) return
        val contract = GestureNavContract.fromIntent(intent) ?: return
        val target = selectReturnTarget(targets, contract.component, contract.user) ?: return
        val screenBounds = target.screenBoundsRectF() ?: return
        returnController?.showFor(
            contract = contract,
            target = target,
            screenBounds = screenBounds,
        )
    }

    fun release() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            returnController?.clear()
        }
        targets.clear()
    }
}

@RequiresApi(Build.VERSION_CODES.R)
private class ReturnOverlayController(
    private val activity: Activity,
) {
    private val handler = Handler(Looper.getMainLooper())
    private var activeToken: ParcelUuid? = null
    private var activeSurfaceView: SurfaceView? = null
    private var surfaceCallback: SurfaceHolder.Callback? = null

    private val finishMessenger = Messenger(
        Handler(Looper.getMainLooper()) { message ->
            if (activeToken != null && message.obj == activeToken) {
                clear()
            }
            true
        },
    )

    private val safetyTimeout = Runnable { clear() }

    fun showFor(
        contract: GestureNavContract,
        target: IconBoundsTarget,
        screenBounds: RectF,
    ) {
        clear()
        val bitmap = target.thumbnailProvider()?.takeIf { !it.isRecycled }
        if (bitmap == null) {
            contract.sendEndPosition(bounds = screenBounds)
            return
        }

        val root = activity.findViewById<ViewGroup>(android.R.id.content) ?: run {
            contract.sendEndPosition(bounds = screenBounds)
            return
        }
        val width = screenBounds.width().roundToInt().coerceAtLeast(1)
        val height = screenBounds.height().roundToInt().coerceAtLeast(1)
        val rootOnScreen = IntArray(2)
        root.getLocationOnScreen(rootOnScreen)

        val token = ParcelUuid(UUID.randomUUID())
        activeToken = token

        val surfaceView = SurfaceView(activity).apply {
            setZOrderOnTop(true)
            holder.setFormat(PixelFormat.TRANSLUCENT)
        }
        val params = FrameLayout.LayoutParams(width, height).apply {
            leftMargin = (screenBounds.left - rootOnScreen[0]).roundToInt()
            topMargin = (screenBounds.top - rootOnScreen[1]).roundToInt()
        }

        val callback = object : SurfaceHolder.Callback {
            private var sent = false

            override fun surfaceCreated(holder: SurfaceHolder) {
                if (activeToken != token || sent) return
                sent = true
                drawIcon(holder, bitmap, width, height)
                val onFinish = Message.obtain().apply {
                    replyTo = finishMessenger
                    obj = token
                }
                val delivered = contract.sendEndPosition(
                    bounds = screenBounds,
                    surface = surfaceView.surfaceControl,
                    onFinish = onFinish,
                )
                if (!delivered) {
                    clear()
                }
            }

            override fun surfaceChanged(holder: SurfaceHolder, format: Int, width: Int, height: Int) = Unit

            override fun surfaceDestroyed(holder: SurfaceHolder) = Unit
        }
        surfaceCallback = callback
        surfaceView.holder.addCallback(callback)
        activeSurfaceView = surfaceView
        root.addView(surfaceView, params)
        handler.postDelayed(safetyTimeout, CLEANUP_TIMEOUT_MS)
    }

    private fun drawIcon(
        holder: SurfaceHolder,
        bitmap: Bitmap,
        width: Int,
        height: Int,
    ) {
        val canvas = runCatching { holder.lockHardwareCanvas() }.getOrNull() ?: return
        try {
            canvas.drawColor(Color.TRANSPARENT, PorterDuff.Mode.CLEAR)
            if (!bitmap.isRecycled) {
                val dst = Rect(0, 0, width, height)
                canvas.drawBitmap(bitmap, null, dst, Paint(Paint.FILTER_BITMAP_FLAG))
            }
        } finally {
            runCatching { holder.unlockCanvasAndPost(canvas) }
        }
    }

    fun clear() {
        handler.removeCallbacks(safetyTimeout)
        activeToken = null
        val sv = activeSurfaceView
        val cb = surfaceCallback
        activeSurfaceView = null
        surfaceCallback = null
        if (sv != null) {
            if (cb != null) {
                sv.holder.removeCallback(cb)
            }
            (sv.parent as? ViewGroup)?.removeView(sv)
        }
    }

    private companion object {
        const val CLEANUP_TIMEOUT_MS = 1000L
    }
}
