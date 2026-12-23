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
