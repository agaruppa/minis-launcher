package io.github.agaruppa.minislauncher.data.widget

import android.appwidget.AppWidgetProviderInfo
import android.view.View
import android.view.ViewGroup

/**
 * Packages whose home-screen widget is allowed to draw outside its own bounds.
 *
 * This is the single source of truth for the exception: a widget may overflow only when its
 * provider package is listed here (exact match). Every other package keeps the stock launcher
 * behaviour — the host view and its ancestors clip their children, so a third-party widget
 * cannot paint over its neighbours.
 *
 * `io.github.agaruppa.minisweather` — the Minis Weather widget paints a big weather glyph that
 * deliberately sticks out of the widget box; with the default clipping the glyph is cut off at
 * the widget edge.
 */
internal val WIDGET_OVERFLOW_ALLOWLIST: Set<String> = setOf(
    "io.github.agaruppa.minisweather",
)

/** `true` when a widget of [packageName] is allowed to draw outside its own bounds. */
internal fun widgetAllowsOverflow(packageName: String?): Boolean =
    packageName != null && packageName in WIDGET_OVERFLOW_ALLOWLIST

/** `true` when the provider of [info] is allowed to draw outside its own bounds. */
internal fun widgetAllowsOverflow(info: AppWidgetProviderInfo?): Boolean =
    widgetAllowsOverflow(info?.provider?.packageName)

/**
 * Z translation of an overflowing widget chain, so the part outside the widget box paints above
 * the neighbouring cells. Children of one [ViewGroup] are drawn in Z order, so `1px` is enough to
 * win the order; the shadow follows `elevation + translationZ`, so a 1px value adds no visible
 * shadow (a big one would).
 */
internal const val WIDGET_OVERFLOW_TRANSLATION_Z = 1f

/**
 * How many ancestors above the host view belong to the widget chain that must stop clipping:
 * 0 = the host view itself, 1 = the widget container of the Compose `AndroidView`, 2 = the
 * Compose `AndroidViewHolder`, 3 = the Compose `AndroidViewsHandler`. The walk never enters the
 * Compose root view.
 */
internal const val WIDGET_OVERFLOW_MAX_ANCESTORS = 3

private const val COMPOSE_ROOT_CLASS_SUFFIX = "AndroidComposeView"

/** `true` for the Compose host view (`AndroidComposeView`) or Activity content root, where the ancestor walk stops. */
internal fun isComposeRootView(view: View): Boolean =
    view.id == android.R.id.content || view.javaClass.name.endsWith(COMPOSE_ROOT_CLASS_SUFFIX)

/**
 * Applies the overflow policy to [hostView] and to its ancestor chain.
 *
 * [allowOverflow] `true`: `clipChildren` / `clipToPadding` are turned off on the host view and on
 * every ancestor up to and including the widget container (plus the Compose interop wrappers in
 * between), and a small `translationZ` lifts the chain above its neighbours.
 * [allowOverflow] `false`: the stock values are restored (`clipChildren` / `clipToPadding` on,
 * `translationZ` 0), so every other widget is clipped exactly as before.
 *
 * The call is idempotent: it returns the number of properties that actually changed, `0` meaning
 * the policy was already in place, so it is cheap to repeat on rebind, resize or recomposition.
 */
internal fun applyWidgetOverflowPolicy(
    hostView: View,
    allowOverflow: Boolean,
    maxAncestors: Int = WIDGET_OVERFLOW_MAX_ANCESTORS,
): Int {
    val clip = !allowOverflow
    val z = if (allowOverflow) WIDGET_OVERFLOW_TRANSLATION_Z else 0f
    var changed = 0
    var current: View? = hostView
    var depth = 0
    while (current != null) {
        if (current is ViewGroup) {
            if (current.clipChildren != clip) {
                current.clipChildren = clip
                changed += 1
            }
            if (current.clipToPadding != clip) {
                current.clipToPadding = clip
                changed += 1
            }
        }
        if (current.translationZ != z) {
            current.translationZ = z
            changed += 1
        }
        if (depth >= maxAncestors) break
        val parent = current.parent as? ViewGroup ?: break
        if (isComposeRootView(parent)) break
        current = parent
        depth += 1
    }
    return changed
}
