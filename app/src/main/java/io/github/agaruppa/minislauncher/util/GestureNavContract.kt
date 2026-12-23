package io.github.agaruppa.minislauncher.util

import android.content.ComponentName
import android.content.Intent
import android.graphics.RectF
import android.os.Bundle
import android.os.Message
import android.os.Parcelable
import android.os.RemoteException
import android.os.UserHandle
import androidx.core.os.BundleCompat

/**
 * Decodes Android's Quickstep gesture-navigation contract from a HOME intent and sends
 * back the target icon bounds (and optional surface) for closing task animations.
 */
class GestureNavContract private constructor(
    val component: ComponentName,
    val user: UserHandle,
    private val callback: Message,
) {
    fun sendEndPosition(
        bounds: RectF,
        surface: Parcelable? = null,
        onFinish: Message? = null,
    ): Boolean {
        val reply = Message.obtain().apply {
            copyFrom(this@GestureNavContract.callback)
            data = Bundle().apply {
                putParcelable(EXTRA_ICON_POSITION, RectF(bounds))
                if (surface != null) {
                    putParcelable(EXTRA_ICON_SURFACE, surface)
                }
                if (onFinish != null) {
                    putParcelable(EXTRA_ON_FINISH_CALLBACK, onFinish)
                }
            }
        }
        return try {
            callback.replyTo.send(reply)
            true
        } catch (e: RemoteException) {
            AppLogger.w(TAG, "Gesture navigation callback unavailable", e)
            false
        }
    }

    companion object {
        const val EXTRA_CONTRACT = "gesture_nav_contract_v1"
        const val EXTRA_ICON_POSITION = "gesture_nav_contract_icon_position"
        const val EXTRA_ICON_SURFACE = "gesture_nav_contract_surface_control"
        const val EXTRA_REMOTE_CALLBACK = "android.intent.extra.REMOTE_CALLBACK"
        const val EXTRA_ON_FINISH_CALLBACK = "gesture_nav_contract_finish_callback"
        private const val TAG = "GestureNavContract"

        fun fromIntent(intent: Intent): GestureNavContract? {
            if (intent.action != Intent.ACTION_MAIN || !intent.hasCategory(Intent.CATEGORY_HOME)) {
                return null
            }
            return try {
                val extras = intent.getBundleExtra(EXTRA_CONTRACT) ?: return null
                // Strip the Binder callback at once so Activity recreation or future intents never replay it.
                intent.removeExtra(EXTRA_CONTRACT)
                val component = BundleCompat.getParcelable(
                    extras,
                    Intent.EXTRA_COMPONENT_NAME,
                    ComponentName::class.java,
                )
                val user = BundleCompat.getParcelable(
                    extras,
                    Intent.EXTRA_USER,
                    UserHandle::class.java,
                )
                val callback = BundleCompat.getParcelable(
                    extras,
                    EXTRA_REMOTE_CALLBACK,
                    Message::class.java,
                )
                if (component == null || user == null || callback?.replyTo == null) {
                    null
                } else {
                    GestureNavContract(
                        component = component,
                        user = user,
                        callback = Message.obtain().apply { copyFrom(callback) },
                    )
                }
            } catch (e: RuntimeException) {
                intent.removeExtra(EXTRA_CONTRACT)
                AppLogger.w(TAG, "Ignoring malformed gesture contract", e)
                null
            }
        }
    }
}
