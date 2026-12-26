package com.ipvio.stream

/**
 * T-070: setting "Device performance" (Settings > General). What each choice switches, from the choice and the memory tier
 * the app detects ([Mem.tier]: 0 = low, 1 = medium, 2 = high). Pure logic, no Android imports, covered by JVM tests.
 *
 * - Automatic (default): on devices with little memory (tier 0, about 1.5 GB or less) the plain look of "Weak device" (T-396, before
 *   only when chosen by hand), the work nobody sees starts later (genre detection, search index), cards use the smaller images and the
 *   home screen is not kept under a detail page (T-307c). Everything else as on a strong device.
 * - Weak device: no animations, no background picture behind the home rows, no running slideshow bar, no poster preview,
 *   no focus shadow, smaller card images, a small image cache, search index only when the search opens, the home screen is
 *   not kept under a detail page, genre detection later.
 * - Strong device: everything on, also on devices with little memory, larger image cache and more images decoded at once.
 *
 * The player buffer always follows the detected memory ([Mem.bufferPlan]), whatever is chosen here.
 */
object DevicePerfLogic {
    const val AUTO = 0
    const val WEAK = 1
    const val STRONG = 2

    /** Wait before the automatic genre detection starts after a list change (before T-070 always 8 s). */
    const val GENRE_DELAY_MS = 8_000L
    const val GENRE_DELAY_LIGHT_MS = 30_000L

    /** Wait before the search index is prepared on devices with little memory in "Automatic". */
    const val SEARCH_DELAY_LIGHT_MS = 8_000L

    class Profile(
        /** No animations, background picture, slideshow bar, poster preview or focus shadow. */
        val reduceVisuals: Boolean,
        /** Posters and landscape images of the cards in a lower resolution. */
        val smallImages: Boolean,
        /** The search index is built only when the search opens. */
        val searchOnDemand: Boolean,
        /** Wait before the search index is prepared after a list is shown (unless [searchOnDemand]). */
        val searchDelayMs: Long,
        /** The home screen may stay composed under a detail page (T-069b). */
        val keepHome: Boolean,
        /** Wait before the automatic genre detection starts after a list change. */
        val genreDelayMs: Long,
        /** Memory tier for the image cache ([Mem.imageCachePercent]). */
        val imageTier: Int,
        /** Images decoded at the same time. */
        val decoders: Int
    )

    fun profile(mode: Int, detectedTier: Int): Profile {
        val tier = detectedTier.coerceIn(0, 2)
        return when (mode) {
            WEAK -> Profile(
                reduceVisuals = true, smallImages = true, searchOnDemand = true, searchDelayMs = StartupLogic.SEARCH_INDEX_DELAY_MS,
                keepHome = false, genreDelayMs = GENRE_DELAY_LIGHT_MS, imageTier = 0, decoders = 2
            )
            STRONG -> Profile(
                reduceVisuals = false, smallImages = false, searchOnDemand = false, searchDelayMs = StartupLogic.SEARCH_INDEX_DELAY_MS,
                keepHome = true, genreDelayMs = GENRE_DELAY_MS, imageTier = maxOf(tier, 1), decoders = 4
            )
            else -> {
                val low = tier == 0
                Profile(
                    reduceVisuals = low, smallImages = low, searchOnDemand = false,
                    searchDelayMs = if (low) SEARCH_DELAY_LIGHT_MS else StartupLogic.SEARCH_INDEX_DELAY_MS,
                    keepHome = !low, genreDelayMs = if (low) GENRE_DELAY_LIGHT_MS else GENRE_DELAY_MS,
                    imageTier = tier, decoders = if (tier >= 2) 4 else 2
                )
            }
        }
    }

    /**
     * T-307g: default of the setting "Live preview on the home screen" while the viewer never changed it (no stored value).
     * It is off on a weak device (the preview opens a second connection and a second decoder next to Home): "Weak device"
     * chosen by hand and "Automatic" on memory tier 0. "Strong device" and the other tiers keep it on, as before.
     * A stored value (the viewer switched it) always wins over this default.
     */
    fun homePreviewDefault(mode: Int, detectedTier: Int): Boolean = when (mode) {
        WEAK -> false
        STRONG -> true
        else -> detectedTier.coerceIn(0, 2) > 0
    }

    /** The value the home preview uses: the stored one if there is one, otherwise [homePreviewDefault]. */
    fun homePreviewValue(stored: Boolean?, mode: Int, detectedTier: Int): Boolean = stored ?: homePreviewDefault(mode, detectedTier)

    /**
     * T-097: the Movies/Series view switches to the grid only when the viewer picks "Weak device" by hand (from Automatic or
     * Strong). "Automatic" on a weak device never changes the saved view, and leaving "Weak device" keeps the view as it is.
     */
    fun switchesToGrid(old: Int, new: Int): Boolean = new == WEAK && old != WEAK

    /** TMDB poster address for a card: w342 (as before), w185 with [small]. */
    fun cardPoster(url: String, small: Boolean): String =
        url.replace("/t/p/w500/", if (small) "/t/p/w185/" else "/t/p/w342/")

    /** TMDB landscape address for a small card (landscape cards, tiles): w780 (as before), w300 with [small]. */
    fun smallBackdrop(url: String, small: Boolean): String =
        url.replace("/t/p/w1280/", if (small) "/t/p/w300/" else "/t/p/w780/")
}
