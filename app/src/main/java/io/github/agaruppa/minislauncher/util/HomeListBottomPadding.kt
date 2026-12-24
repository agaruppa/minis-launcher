package io.github.agaruppa.minislauncher.util

/**
 * How far the rows may still overhang the list viewport and the list still counts as fitting.
 *
 * The owner's case: 12 rows measured 1316 px in a 1309 px viewport - 7 px (about 2.5 dp) too
 * tall. Neither answer is right there: treating it as an overflow handed the list the whole
 * 245 px bottom reserve, which made it scrollable by 252 px and parked it scrolled under the
 * widget; treating it as a fit left the last row cut by those 7 px. The overhang is small enough
 * to be taken out of the header's top step ([homeListFitTrimPx]), so the rows then really fit,
 * the reserve stays at 0 and there is nothing left to scroll. Anything past the tolerance is a
 * real long list and keeps the old behaviour: full reserve, scrolling, stop above the overlay.
 */
const val HOME_LIST_FIT_TOLERANCE_PX = 12

/** One extra pixel a trim takes, so the rows end inside the viewport and never on its edge. */
const val HOME_LIST_FIT_TRIM_SLACK_PX = 1

/**
 * Bottom padding of the Home list of app, folder and shortcut rows, in pixels.
 *
 * The list lives above a bottom overlay (media widget, quick chips row, search/Gemini bar) and
 * the system navigation bar, so its last row has to be able to scroll clear of that overlay.
 * A fixed padding is wrong in both directions: on a short list it leaves a large empty gap that
 * can still be dragged into nothing, and on a long list it lets the scroll run past the rows.
 *
 * So the room is only handed out when the rows actually overflow the viewport:
 *  - the rows fit in the viewport (`contentHeight <= viewport + tolerance`): no padding at all,
 *    the list does not scroll and nothing empty shows under the last row. Whether the overlay
 *    covers the bottom of the viewport does not matter here: a reserve that makes a list that
 *    fits scrollable is worse than a last row that sits low, because the list then never rests
 *    at its first row;
 *  - the rows run past the viewport by more than [tolerancePx]: exactly `required` pixels, so
 *    the last row stops right on top of the overlay and never goes further;
 *  - nothing measured yet (`viewportHeightPx <= 0`) or the height is unknown
 *    (`contentHeightPx <= 0`, e.g. the first or the last row is not laid out yet): the full
 *    `required` room, the safe answer before the list has reported its geometry.
 *
 * The result is always between 0 and [requiredBottomPx], so a hidden overlay (required = 0) can
 * never add room.
 *
 * [tolerancePx] is the small overhang that still counts as a fit. The caller is expected to have
 * taken that overhang out of the header's top step ([homeListFitTrimPx]), otherwise a list that
 * fits within the tolerance would have its last row cut by the very pixels it is allowed to
 * overhang. Pass 0 when the overhang could not be covered, so the list keeps its reserve and its
 * scroll.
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
    tolerancePx: Int = HOME_LIST_FIT_TOLERANCE_PX,
): Int {
    if (requiredBottomPx <= 0) return 0
    if (viewportHeightPx <= 0 || contentHeightPx <= 0) return requiredBottomPx
    // The rows already fit in the viewport, give or take the tolerance that the header top step
    // covers: the list gets no room and no scroll extent at all. A list that fits has no reason
    // to move, and every pixel of padding is a pixel it can be dragged by - which is how 12 rows
    // of ~110 px that fit in a 1371 px viewport still ended up scrolled by 190 px (1.0.11) and
    // were parked with the first row under the widget.
    if (contentHeightPx <= viewportHeightPx + tolerancePx.coerceAtLeast(0)) return 0
    // The rows run past the viewport: exactly the room the bottom elements need, so the last row
    // stops right on top of them and the scroll never runs past the rows.
    return requiredBottomPx
}

/**
 * How many pixels have to be taken out of the header's top step so a list that overhangs the
 * list viewport by a hair really fits, or 0 when nothing has to be trimmed.
 *
 * [viewportHeightPx] must be the untrimmed height of the list: the value the list measures with
 * the trim taken out again (`measured - appliedTrim`). Both inputs are then independent of the
 * trim, so the answer is the same on every measuring pass and the step never flickers: the trim
 * of 8 px on the owner's phone (7 px of overhang plus one pixel of slack) is found once and
 * stays.
 *
 * Only an overhang inside [tolerancePx] is trimmed. A longer list keeps the whole header step
 * and its scrolling, exactly as before.
 */
fun homeListFitTrimPx(
    viewportHeightPx: Int,
    contentHeightPx: Int,
    tolerancePx: Int = HOME_LIST_FIT_TOLERANCE_PX,
): Int {
    if (viewportHeightPx <= 0 || contentHeightPx <= 0) return 0
    val overhangPx = contentHeightPx - viewportHeightPx
    if (overhangPx <= 0) return 0
    if (overhangPx > tolerancePx.coerceAtLeast(0)) return 0
    return overhangPx + HOME_LIST_FIT_TRIM_SLACK_PX
}

/** Gap kept between the last row and the top of the bottom overlay, in dp. */
const val HOME_LIST_BOTTOM_GAP_DP = 4f

/**
 * Room the list has to reserve for the bottom overlay, in pixels.
 *
 * [overlayClearancePx] is the height of the overlay node as laid out: it already contains the
 * system navigation bar inset and the overlay's own paddings, so it is exactly the distance from
 * the bottom of the screen to the top of the overlay's first visible pixel — nothing is counted
 * twice and a larger text scale moves the number with the text.
 *
 * The measured overlay always wins: [fallbackPx] is only the starting guess for the frames before
 * the overlay has reported its height (or when there is no overlay at all, then it is 0 and only
 * the guess is left). Taking the larger of the two kept the guess alive forever whenever the real
 * overlay was smaller than it: the guess sums up every bottom element (media card, chips row,
 * bottom bar) whether or not it is on screen, so a Home without the media card still reserved
 * the 84 dp of it. On the owner's phone the measured node (235 px: navigation bar inset plus the
 * overlay's own paddings, nothing inside) was already smaller than that guess, so the reserve
 * there was the honest 245 px - the scroll came from how much of it the list was handed.
 */
fun homeListBottomReservePx(
    overlayClearancePx: Int,
    gapPx: Int,
    fallbackPx: Int,
): Int {
    if (overlayClearancePx > 0) return overlayClearancePx + gapPx.coerceAtLeast(0)
    return fallbackPx.coerceAtLeast(0)
}
