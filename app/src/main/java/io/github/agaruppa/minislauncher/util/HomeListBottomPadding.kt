package io.github.agaruppa.minislauncher.util

/**
 * Bottom padding of the Home list of app, folder and shortcut rows, in pixels.
 *
 * The list lives above a bottom overlay (media widget, quick chips row, search/Gemini bar) and
 * the system navigation bar, so its last row has to be able to scroll clear of that overlay.
 * A fixed padding is wrong in both directions: on a short list it leaves a large empty gap that
 * can still be dragged into nothing, and on a long list it lets the scroll run past the rows.
 *
 * So the room is only handed out when the rows actually reach the overlay:
 *  - the rows already end above the overlay (`contentHeight + required <= viewport`): no padding
 *    at all, the list does not scroll and nothing empty shows under the last row;
 *  - the rows reach into the overlay: exactly `required` pixels, so the last row stops right on
 *    top of the overlay and never goes further;
 *  - nothing measured yet (`viewportHeightPx <= 0`) or the height is unknown
 *    (`contentHeightPx <= 0`, e.g. the first or the last row is not laid out yet): the full
 *    `required` room, the safe answer before the list has reported its geometry.
 *
 * The result is always between 0 and [requiredBottomPx], so a hidden overlay (required = 0) can
 * never add room.
 *
 * [viewportHeightPx] must be the height of the list itself, content padding excluded — its own
 * measured height. `LazyListLayoutInfo.viewportEndOffset - viewportStartOffset` is not that
 * value: it also counts the content padding, and since the padding is what this function
 * decides, feeding that number back turned the decision into a loop: with a padding of
 * `required` the test `content + required > viewport + required` reduced to `content > viewport`
 * and the padding flipped between 0 and `required` on every measuring pass for any list whose
 * rows end within `required` pixels of the viewport — the list then kept being scrollable by a
 * padding that appeared and disappeared ("I shortened the list, the screen still moves").
 */
fun homeListBottomPaddingPx(
    viewportHeightPx: Int,
    contentHeightPx: Int,
    requiredBottomPx: Int,
): Int {
    if (requiredBottomPx <= 0) return 0
    if (viewportHeightPx <= 0 || contentHeightPx <= 0) return requiredBottomPx
    return if (contentHeightPx + requiredBottomPx > viewportHeightPx) requiredBottomPx else 0
}

/** Gap kept between the last row and the top of the bottom overlay, in dp. */
const val HOME_LIST_BOTTOM_GAP_DP = 4f

/**
 * Room the list has to reserve for the bottom overlay, in pixels.
 *
 * [overlayClearancePx] is the height of the overlay node as laid out: it already contains the
 * system navigation bar inset and the overlay's own paddings, so it is exactly the distance from
 * the bottom of the screen to the top of the overlay's first visible pixel — nothing is counted
 * twice and a larger text scale moves the number with the text. A hidden or not yet measured
 * overlay reports 0, then only the starting guess [fallbackPx] is used.
 */
fun homeListBottomReservePx(
    overlayClearancePx: Int,
    gapPx: Int,
    fallbackPx: Int,
): Int {
    val measured = if (overlayClearancePx > 0) overlayClearancePx + gapPx.coerceAtLeast(0) else 0
    return maxOf(measured, fallbackPx.coerceAtLeast(0))
}
