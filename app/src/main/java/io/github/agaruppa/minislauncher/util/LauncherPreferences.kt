package io.github.agaruppa.minislauncher.util

import android.net.Uri
import androidx.compose.runtime.Immutable

/**
 * Range of the Home content shift, in dp: the clock, the date and every app/folder row move
 * together, while the list padding and the safe areas stay where they are.
 */
const val MIN_HOME_OFFSET_X_DP = -60
const val MAX_HOME_OFFSET_X_DP = 60
const val MIN_HOME_OFFSET_Y_DP = -120
const val MAX_HOME_OFFSET_Y_DP = 120

fun clampHomeOffsetXDp(dp: Int): Int = dp.coerceIn(MIN_HOME_OFFSET_X_DP, MAX_HOME_OFFSET_X_DP)

fun clampHomeOffsetYDp(dp: Int): Int = dp.coerceIn(MIN_HOME_OFFSET_Y_DP, MAX_HOME_OFFSET_Y_DP)

/**
 * Extra vertical step between the rows of the Home list (favorite apps, folders, shortcuts),
 * in dp. Every row already pads itself 10 dp above and below, so the step is split in half and
 * added to both sides: 0 keeps today's look, negative values tighten the list, positive values
 * loosen it. The list padding, the clock, the widget carousel and the Home shift are untouched.
 */
const val MIN_HOME_ROW_SPACING_DP = -28
const val MAX_HOME_ROW_SPACING_DP = 32
const val DEFAULT_HOME_ROW_SPACING_DP = 0
const val HOME_ROW_SPACING_STEP_DP = 2

/** Vertical padding a Home row has always carried, top and bottom. */
const val BASE_HOME_ROW_VERTICAL_PADDING_DP = 10f

/**
 * Floor for the padding of a row that still shows an icon: 2 dp above and below leave 4 dp
 * between two rows, so icons never touch and the ripple keeps its own band even at -28 dp.
 */
const val MIN_HOME_ROW_VERTICAL_PADDING_DP = 2f

fun clampHomeRowSpacingDp(dp: Int): Int =
    dp.coerceIn(MIN_HOME_ROW_SPACING_DP, MAX_HOME_ROW_SPACING_DP)

/**
 * Padding above and below an icon Home row in dp: the built-in 10 dp plus half of the extra
 * step, floored at [MIN_HOME_ROW_VERTICAL_PADDING_DP] (6 dp at -8 dp, 2 dp from -16 dp down).
 */
fun homeRowVerticalPaddingDp(extraSpacingDp: Int): Float =
    (BASE_HOME_ROW_VERTICAL_PADDING_DP + clampHomeRowSpacingDp(extraSpacingDp) / 2f)
        .coerceAtLeast(MIN_HOME_ROW_VERTICAL_PADDING_DP)

/**
 * Padding above and below a text-only Home row (icons hidden): unlike an icon row it may
 * collapse all the way to 0 dp, because there the glyph line alone sets the row height and any
 * leftover padding would stop the list from getting tighter.
 */
fun homeTextRowVerticalPaddingDp(extraSpacingDp: Int): Float =
    (BASE_HOME_ROW_VERTICAL_PADDING_DP + clampHomeRowSpacingDp(extraSpacingDp) / 2f)
        .coerceAtLeast(0f)

/**
 * A text-only Home row (icons hidden: Settings > Appearance > Favorites display) has no icon to
 * set its height, so it carried a fixed 48 dp minimum. The minimum now follows the spacing
 * (48 dp + the step) so the slider works in both directions, down to a 20 dp floor reached at
 * -28 dp (no 44 dp tap-target floor any more: the owner asked to be able to go tighter).
 * The floor only guards against a tiny font scale — the label (bodyLarge, 24 sp line height) is
 * taller than 20 dp, so the row never gets shorter than its glyphs and the text is not clipped.
 */
const val BASE_HOME_TEXT_ROW_MIN_HEIGHT_DP = 48f
const val MIN_HOME_TEXT_ROW_MIN_HEIGHT_DP = 20f

fun homeTextRowMinHeightDp(extraSpacingDp: Int): Float =
    (BASE_HOME_TEXT_ROW_MIN_HEIGHT_DP + clampHomeRowSpacingDp(extraSpacingDp))
        .coerceAtLeast(MIN_HOME_TEXT_ROW_MIN_HEIGHT_DP)

/**
 * Side padding of the Home list, in dp: the left one lets the owner push the list to the right
 * like Niagara does, the right one trims the other side. 24 dp is the built-in look on both
 * sides, so the defaults change nothing. The stored values are clamped to the range, and
 * [homeContentPadding] additionally limits the pair to the room the screen actually has, so the
 * list can never slide off the right edge.
 */
const val MIN_HOME_CONTENT_PADDING_DP = 0
const val MAX_HOME_CONTENT_PADDING_DP = 96
const val DEFAULT_HOME_CONTENT_PADDING_START_DP = 24
const val DEFAULT_HOME_CONTENT_PADDING_END_DP = 24
const val HOME_CONTENT_PADDING_STEP_DP = 4

/**
 * The Home list keeps the alphabet rail readable: when the rail sits on Home it adds 16 dp to
 * that side (24 -> 40), exactly as before the padding became configurable.
 */
const val HOME_ALPHABET_RAIL_PADDING_EXTRA_DP = 16

/** Content narrower than this is unusable, so the paddings may never squeeze the list below it. */
const val MIN_HOME_CONTENT_WIDTH_DP = 120

fun clampHomeContentPaddingDp(dp: Int): Int =
    dp.coerceIn(MIN_HOME_CONTENT_PADDING_DP, MAX_HOME_CONTENT_PADDING_DP)

/** Resolved side padding of the Home list, in dp: both values are non-negative. */
@Immutable
data class HomeContentPadding(val startDp: Int, val endDp: Int)

/**
 * Where the Home list content actually starts and ends, in dp.
 *
 * [screenWidthDp] is the width available to the list (the window width minus the whole-content
 * shift), [extraStartDp]/[extraEndDp] carry the alphabet rail bump. Both sides are clamped to
 * the stored range first, then the pair is limited so that `start + end <= screenWidth - 120`
 * and the right padding never goes below zero: the list cannot be pushed off the right edge
 * whatever the owner sets.
 */
fun homeContentPadding(
    startDp: Int,
    endDp: Int,
    screenWidthDp: Int,
    extraStartDp: Int = 0,
    extraEndDp: Int = 0,
): HomeContentPadding {
    val room = (screenWidthDp - MIN_HOME_CONTENT_WIDTH_DP).coerceAtLeast(0)
    val start = (clampHomeContentPaddingDp(startDp) + extraStartDp.coerceAtLeast(0))
        .coerceAtMost(room)
    val end = (clampHomeContentPaddingDp(endDp) + extraEndDp.coerceAtLeast(0))
        .coerceAtMost(room - start)
    return HomeContentPadding(start, end.coerceAtLeast(0))
}

/**
 * Range of the Niagara Button shift, in dp, on top of the corner placement and the safe areas.
 * X moves the button sideways (left is negative), Y moves it up the screen (negative) — the
 * button starts in the bottom-right corner, so positive Y would push it off screen.
 */
const val MIN_NIAGARA_BUTTON_OFFSET_X_DP = -160
const val MAX_NIAGARA_BUTTON_OFFSET_X_DP = 160
const val MIN_NIAGARA_BUTTON_OFFSET_Y_DP = -600
const val MAX_NIAGARA_BUTTON_OFFSET_Y_DP = 0

fun clampNiagaraButtonOffsetXDp(dp: Int): Int =
    dp.coerceIn(MIN_NIAGARA_BUTTON_OFFSET_X_DP, MAX_NIAGARA_BUTTON_OFFSET_X_DP)

fun clampNiagaraButtonOffsetYDp(dp: Int): Int =
    dp.coerceIn(MIN_NIAGARA_BUTTON_OFFSET_Y_DP, MAX_NIAGARA_BUTTON_OFFSET_Y_DP)

/**
 * Extra gap above and below the Home widget, in dp, added to the built-in 14 dp gap that
 * separates the widget from the clock and from the app list. 0 keeps the default look;
 * negative values tighten it, the floor is the built-in 14 dp so the widget never touches
 * the clock or the list.
 */
const val MIN_WIDGET_SPACING_DP = -120
const val MAX_WIDGET_SPACING_DP = 120
const val DEFAULT_WIDGET_SPACING_DP = 0

/**
 * The widget host view is stretched to the carousel box (128/184/252 dp), so for a one-line
 * widget most of the visible whitespace is inside that box, not in the 14 dp gap. Negative
 * spacing therefore also shrinks the box, down to this floor.
 */
const val MIN_WIDGET_CAROUSEL_HEIGHT_DP = 64

/** The gap the Home widget already had before the setting existed. */
const val BASE_WIDGET_SPACING_DP = 14

fun clampWidgetSpacingDp(dp: Int): Int = dp.coerceIn(MIN_WIDGET_SPACING_DP, MAX_WIDGET_SPACING_DP)

/**
 * Side inset of the Home folder card, in dp: the card is `screenWidth - 2 * inset` wide, so a
 * larger value narrows it. 40 dp is the default look; the card still has a fixed ceiling
 * (see `FolderCardMaxWidth`), so on a tablet it never stretches across the whole screen.
 */
const val MIN_FOLDER_CARD_SIDE_INSET_DP = 8
const val MAX_FOLDER_CARD_SIDE_INSET_DP = 120
const val DEFAULT_FOLDER_CARD_SIDE_INSET_DP = 40
const val FOLDER_CARD_SIDE_INSET_STEP_DP = 4

fun clampFolderCardSideInsetDp(dp: Int): Int =
    dp.coerceIn(MIN_FOLDER_CARD_SIDE_INSET_DP, MAX_FOLDER_CARD_SIDE_INSET_DP)

/** Total gap around the Home widget in dp: never below zero, whatever the stored value. */
fun widgetSpacingDp(extraDp: Int): Int =
    (BASE_WIDGET_SPACING_DP + clampWidgetSpacingDp(extraDp)).coerceAtLeast(0)

/**
 * How much the widget box shrinks, in dp (0 or negative): only negative spacing tightens the
 * box, positive spacing just adds whitespace around it.
 */
fun widgetBoxShrinkDp(topExtraDp: Int, bottomExtraDp: Int): Int =
    minOf(clampWidgetSpacingDp(topExtraDp), 0) + minOf(clampWidgetSpacingDp(bottomExtraDp), 0)

/**
 * Floor of the gap between the widget box and the Home list, in dp.
 *
 * A negative widget spacing is meant to tighten the widget box, but the list must never start
 * flush against it: with a zero gap a half scrolled row was cut right under the widget text and
 * looked like it crept under the widget. The list keeps this much air whatever the setting is;
 * the default 14 dp gap is bigger, so nothing changes for the default look.
 */
const val WIDGET_LIST_MIN_GAP_DP = 12

/** Gap between the widget box and the list: the owner's spacing, but never below the floor. */
fun widgetListGapDp(extraDp: Int): Int =
    maxOf(widgetSpacingDp(extraDp), WIDGET_LIST_MIN_GAP_DP)

/**
 * Horizontal shift of the Home widget box, in dp (left is negative). The Home list pads its
 * rows by 24 dp and every row adds its own inset, while the widget box starts at that list
 * padding and the widget brings its own inner padding, so the widget text sits a few dp to the
 * right of the date/list text. 0 keeps the current position; negative values slide the widget
 * box (and only the box, its size stays the same) to the left.
 */
const val MIN_WIDGET_OFFSET_X_DP = -32
const val MAX_WIDGET_OFFSET_X_DP = 32
const val DEFAULT_WIDGET_OFFSET_X_DP = 0

/** 2 dp steps: fine enough to land the widget edge on the text edge. */
const val WIDGET_OFFSET_X_STEP_DP = 2

fun clampWidgetOffsetXDp(dp: Int): Int =
    dp.coerceIn(MIN_WIDGET_OFFSET_X_DP, MAX_WIDGET_OFFSET_X_DP)

/**
 * Where the widget box actually lands: the stored shift, limited to the room the Home list
 * padding leaves on each side ([slackStartDp] on the left, [slackEndDp] on the right) so the
 * box never pokes out of the list and gets clipped at the screen edge.
 */
fun widgetBoxOffsetXDp(offsetDp: Int, slackStartDp: Int, slackEndDp: Int): Int {
    val shift = clampWidgetOffsetXDp(offsetDp)
    val left = slackStartDp.coerceAtLeast(0)
    val right = slackEndDp.coerceAtLeast(0)
    return shift.coerceIn(-left, right)
}

/**
 * Where the Quick chips row (Phone / Messages / Gmail / Hub ...) sits on Home.
 * [BOTTOM] keeps the row in the bottom overlay above the search / Gemini bar, exactly as
 * before; [UNDER_WEATHER] puts it right under the clock and weather block, above the widget
 * carousel; [UNDER_WIDGET] puts it under the widget carousel, above the app list.
 */
enum class QuickChipsPosition(val id: String) {
    BOTTOM("bottom"),
    UNDER_WEATHER("under_weather"),
    UNDER_WIDGET("under_widget");

    companion object {
        fun fromId(id: String?): QuickChipsPosition =
            entries.firstOrNull { it.id == id } ?: BOTTOM
    }
}

/** Horizontal shift of the Quick chips row, in dp: left is negative, 0 is the built-in look. */
const val MIN_QUICK_CHIPS_OFFSET_X_DP = -96
const val MAX_QUICK_CHIPS_OFFSET_X_DP = 96
const val DEFAULT_QUICK_CHIPS_OFFSET_X_DP = 0
const val QUICK_CHIPS_OFFSET_X_STEP_DP = 4

/** The row must keep at least this much on screen, so the shift can never push it away. */
const val MIN_QUICK_CHIPS_VISIBLE_WIDTH_DP = 96

fun clampQuickChipsOffsetXDp(dp: Int): Int =
    dp.coerceIn(MIN_QUICK_CHIPS_OFFSET_X_DP, MAX_QUICK_CHIPS_OFFSET_X_DP)

/**
 * Where the chips row actually lands: the stored shift, clamped to the range and then to the
 * room the screen leaves ([screenWidthDp] minus [MIN_QUICK_CHIPS_VISIBLE_WIDTH_DP]), the same
 * way [homeContentPadding] keeps the Home list on screen.
 */
fun quickChipsOffsetXDp(offsetDp: Int, screenWidthDp: Int): Int {
    val shift = clampQuickChipsOffsetXDp(offsetDp)
    val room = (screenWidthDp - MIN_QUICK_CHIPS_VISIBLE_WIDTH_DP).coerceAtLeast(0)
    return shift.coerceIn(-room, room)
}

/**
 * Size of the date line under the clock, in sp. The range is strictly positive so no text
 * style ever gets a zero or negative font size.
 */
const val MIN_DATE_TEXT_SIZE_SP = 10
const val MAX_DATE_TEXT_SIZE_SP = 32
const val DEFAULT_DATE_TEXT_SIZE_SP = 16

fun clampDateTextSizeSp(sp: Int): Int = sp.coerceIn(MIN_DATE_TEXT_SIZE_SP, MAX_DATE_TEXT_SIZE_SP)

/**
 * Size of the weather line under the date, in sp. Same range as the date line; the default
 * keeps the size the weather used to get from the date (16 sp * 0.82 = 13.12 sp, rounded to
 * 13 sp) so Home looks exactly as before until the slider is touched.
 */
const val MIN_WEATHER_TEXT_SIZE_SP = MIN_DATE_TEXT_SIZE_SP
const val MAX_WEATHER_TEXT_SIZE_SP = MAX_DATE_TEXT_SIZE_SP
const val DEFAULT_WEATHER_TEXT_SIZE_SP = 13

fun clampWeatherTextSizeSp(sp: Int): Int = sp.coerceIn(MIN_WEATHER_TEXT_SIZE_SP, MAX_WEATHER_TEXT_SIZE_SP)

/** Upper bound for a stored link, so a bad backup cannot put a huge string in prefs. */
const val MAX_BUTTON_URL_LENGTH = 2048
const val MAX_BUTTON_URL_LABEL_LENGTH = 60

/**
 * Normalises a link typed by the user: blank means "no link", a missing scheme becomes
 * `https://`, and anything without a host (e.g. a bare `https://`) is rejected as invalid.
 */
fun normalizeButtonUrl(raw: String?): String? {
    val trimmed = raw?.trim().orEmpty().take(MAX_BUTTON_URL_LENGTH)
    if (trimmed.isEmpty()) return null
    val lower = trimmed.lowercase()
    val alreadyHasScheme = HIERARCHICAL_SCHEME.containsMatchIn(trimmed) ||
        SPECIAL_SCHEMES.any { lower.startsWith(it) }
    val withScheme = if (alreadyHasScheme) trimmed else "https://$trimmed"
    val uri = runCatching { Uri.parse(withScheme) }.getOrNull() ?: return null
    val scheme = uri.scheme?.lowercase() ?: return null
    if (scheme == "http" || scheme == "https") {
        if (uri.host.isNullOrBlank()) return null
    } else if (withScheme.substringAfter(':').isBlank()) {
        return null
    }
    return withScheme
}

/** Label shown for a link: the stored name, or the host when the user left the name empty. */
fun buttonUrlLabel(url: String, label: String?): String {
    val trimmedLabel = label?.trim().orEmpty()
    if (trimmedLabel.isNotEmpty()) return trimmedLabel
    val host = runCatching { Uri.parse(url).host }.getOrNull()
    return host?.removePrefix("www.")?.takeIf { it.isNotBlank() } ?: url
}

private val HIERARCHICAL_SCHEME = Regex("^[a-zA-Z][a-zA-Z0-9+.\\-]*://")
private val SPECIAL_SCHEMES = listOf("mailto:", "tel:", "sms:", "geo:")

enum class HorizontalSwipeDirection {
    LEFT,
    RIGHT,
}

@Immutable
sealed interface HomeSwipeAction {
    data object Default : HomeSwipeAction
    data object None : HomeSwipeAction
    data object AllApps : HomeSwipeAction
    data class LaunchApp(val appKey: String) : HomeSwipeAction

    fun toStorageValue(): String? = when (this) {
        Default -> null
        None -> NONE_ID
        AllApps -> ALL_APPS_ID
        is LaunchApp -> "$APP_PREFIX$appKey"
    }

    companion object {
        private const val NONE_ID = "none"
        private const val ALL_APPS_ID = "all_apps"
        private const val APP_PREFIX = "app:"

        fun fromStorageValue(raw: String?): HomeSwipeAction {
            val trimmed = raw?.trim().orEmpty()
            return when {
                trimmed.isEmpty() -> Default
                trimmed == NONE_ID -> None
                trimmed == ALL_APPS_ID -> AllApps
                trimmed.startsWith(APP_PREFIX) -> {
                    val key = trimmed.removePrefix(APP_PREFIX).trim()
                    if (key.isEmpty()) Default else LaunchApp(key)
                }
                else -> Default
            }
        }
    }
}

fun resolveHomeSwipeAction(
    direction: HorizontalSwipeDirection,
    configured: HomeSwipeAction,
    leftHandMode: Boolean,
): HomeSwipeAction {
    if (configured != HomeSwipeAction.Default) return configured
    val isDefaultAllAppsDirection =
        (leftHandMode && direction == HorizontalSwipeDirection.RIGHT) ||
            (!leftHandMode && direction == HorizontalSwipeDirection.LEFT)
    return if (isDefaultAllAppsDirection) HomeSwipeAction.AllApps else HomeSwipeAction.None
}

/**
 * What a swipe up on Home does. [Default] keeps the historical behaviour (Recents) and stores
 * nothing, so an untouched install keeps reading null from DataStore.
 */
@Immutable
sealed interface HomeSwipeUpAction {
    data object Default : HomeSwipeUpAction
    data object Recents : HomeSwipeUpAction
    data object Search : HomeSwipeUpAction
    data object None : HomeSwipeUpAction

    fun toStorageValue(): String? = when (this) {
        Default -> null
        Recents -> RECENTS_ID
        Search -> SEARCH_ID
        None -> NONE_ID
    }

    companion object {
        private const val RECENTS_ID = "recents"
        private const val SEARCH_ID = "search"
        private const val NONE_ID = "none"

        fun fromStorageValue(raw: String?): HomeSwipeUpAction {
            val trimmed = raw?.trim().orEmpty()
            return when (trimmed) {
                "" -> Default
                RECENTS_ID -> Recents
                SEARCH_ID -> Search
                NONE_ID -> None
                else -> Default
            }
        }
    }
}

/** What the launcher should do when the owner swipes up on Home. */
enum class SwipeUpOutcome {
    /** Open the system Recents screen (needs the accessibility service). */
    OPEN_RECENTS,
    /** Open the launcher's own search. */
    OPEN_SEARCH,
    /** Recents was asked for but the accessibility service is off: explain it in a dialog. */
    SHOW_RECENTS_DIALOG,
    /** Swipe up is switched off. */
    NOTHING,
}

/**
 * Decides what a swipe up does. Recents needs the accessibility service; without it the owner
 * gets the dialog once per launch and, after declining it, the old fallback (search).
 */
fun resolveSwipeUpOutcome(
    action: HomeSwipeUpAction,
    accessibilityEnabled: Boolean,
    recentsDialogDismissed: Boolean,
): SwipeUpOutcome = when (action) {
    HomeSwipeUpAction.None -> SwipeUpOutcome.NOTHING
    HomeSwipeUpAction.Search -> SwipeUpOutcome.OPEN_SEARCH
    HomeSwipeUpAction.Default, HomeSwipeUpAction.Recents -> when {
        accessibilityEnabled -> SwipeUpOutcome.OPEN_RECENTS
        recentsDialogDismissed -> SwipeUpOutcome.OPEN_SEARCH
        else -> SwipeUpOutcome.SHOW_RECENTS_DIALOG
    }
}

enum class BottomBarMode(val id: String) {
    NONE("none"),
    SEARCH("search"),
    GEMINI("gemini");

    companion object {
        fun fromId(id: String?): BottomBarMode =
            entries.firstOrNull { it.id == id } ?: NONE
    }
}

enum class WebSearchEngine(
    val id: String,
    val label: String,
    val searchUrlTemplate: String,
) {
    DUCKDUCKGO("duckduckgo", "DuckDuckGo", "https://duckduckgo.com/?q=%s"),
    GOOGLE("google", "Google", "https://www.google.com/search?q=%s"),
    STARTPAGE("startpage", "Startpage", "https://www.startpage.com/sp/search?query=%s"),
    BRAVE("brave", "Brave Search", "https://search.brave.com/search?q=%s"),
    KAGI("kagi", "Kagi", "https://kagi.com/search?q=%s");

    fun buildSearchUrl(query: String): String =
        searchUrlTemplate.format(Uri.encode(query.trim()))

    companion object {
        fun fromId(id: String?): WebSearchEngine =
            entries.firstOrNull { it.id == id } ?: DUCKDUCKGO
    }
}

/** Theme for launcher-drawn surfaces (Settings, sheets, dialogs); Home follows the wallpaper. */
enum class ThemeMode(val id: String) {
    SYSTEM("system"),
    DARK("dark"),
    LIGHT("light");

    companion object {
        fun fromId(id: String?): ThemeMode = entries.firstOrNull { it.id == id } ?: SYSTEM
    }
}

/** How favorite items (apps, folders, shortcuts) are displayed on Home. */
enum class FavoritesDisplayMode(val id: String) {
    DEFAULT("default"),
    ICONS_ONLY("icons_only"),
    NAMES_ONLY("names_only");

    val showIcon: Boolean get() = this != NAMES_ONLY
    val showLabel: Boolean get() = this != ICONS_ONLY

    companion object {
        fun fromId(id: String?): FavoritesDisplayMode =
            entries.firstOrNull { it.id == id } ?: DEFAULT
    }
}

/**
 * How a Home folder is drawn in the favorites list.
 *
 * [GRID] is the built-in look: a 2x2 preview of the apps inside. [CATEGORY] draws one icon per
 * folder — the glyph of the folder's category when its name matches one (the auto organiser
 * names folders after AppCategory.displayName), otherwise the first app of the folder.
 */
enum class FolderIconStyle(val id: String) {
    GRID("grid"),
    CATEGORY("category");

    companion object {
        fun fromId(id: String?): FolderIconStyle =
            entries.firstOrNull { it.id == id } ?: GRID
    }
}

/**
 * Side of the square box a Home folder icon is drawn in, in dp, at the built-in row spacing.
 * The 2x2 preview and the category icon share the box, so the badge offset, the row alignment
 * and the bounds the folder card is anchored to all stay the same for both styles.
 */
const val FOLDER_ICON_BOX_DP = 38f

/**
 * Floor of the folder box when the rows are tightened: 24 dp is the line height of the row
 * label (bodyLarge, 24 sp), so at the tightest setting the icon is no taller than its own text
 * line and never reads as a bigger block than the row. The 2x2 preview still works there: the
 * cells and the gap between them scale with the box (14 dp and 2 dp at 38 dp become 8.8 dp and
 * 1.3 dp at 24 dp), which leaves ~2.5 dp of inner padding inside the box.
 */
const val FOLDER_ICON_MIN_BOX_DP = 24f

/** Geometry of the 2x2 preview at the built-in 38 dp box; everything scales with the box. */
const val FOLDER_ICON_GRID_CELL_DP = 14f
const val FOLDER_ICON_GRID_GAP_DP = 2f
const val FOLDER_ICON_CORNER_DP = 14f

/**
 * Size of the folder icon box for a Home row spacing step, in dp.
 *
 * The rows already tighten through [homeRowVerticalPaddingDp] (which rests at its 2 dp floor
 * from -16 dp on), so the folder icon shrinks with the *second half* of the step: 38 dp keeps
 * the historical look at 0 dp and for every positive value, and negative spacing takes 1 dp of
 * box per 2 dp of spacing down to the [FOLDER_ICON_MIN_BOX_DP] floor at -28 dp (the bottom of
 * the slider). The box is always the smallest thing in a dense row: it is never clipped,
 * because the row is at least as tall as the box plus its padding, and the gap between two
 * folder boxes stays the row padding (4 dp at the floor) instead of collapsing.
 */
fun folderIconBoxDp(rowSpacingExtra: Int): Float =
    (FOLDER_ICON_BOX_DP + minOf(clampHomeRowSpacingDp(rowSpacingExtra), 0) / 2f)
        .coerceIn(FOLDER_ICON_MIN_BOX_DP, FOLDER_ICON_BOX_DP)

/** Proportion the folder icon (box, corner radius, cells, badge offset) keeps: 1 at 0 dp. */
fun folderIconScale(rowSpacingExtra: Int): Float =
    folderIconBoxDp(rowSpacingExtra) / FOLDER_ICON_BOX_DP

/** Corner radius of the folder box, in dp: 14 dp at the built-in size, 8.8 dp at the floor. */
fun folderIconCornerDp(rowSpacingExtra: Int): Float =
    FOLDER_ICON_CORNER_DP * folderIconScale(rowSpacingExtra)

/** Side of one cell of the 2x2 preview, in dp: 14 dp at the built-in size, 8.8 dp at the floor. */
fun folderIconCellDp(rowSpacingExtra: Int): Float =
    FOLDER_ICON_GRID_CELL_DP * folderIconScale(rowSpacingExtra)

/** Gap between the cells of the 2x2 preview, in dp: 2 dp at the built-in size, 1.3 dp at the floor. */
fun folderIconGapDp(rowSpacingExtra: Int): Float =
    FOLDER_ICON_GRID_GAP_DP * folderIconScale(rowSpacingExtra)
