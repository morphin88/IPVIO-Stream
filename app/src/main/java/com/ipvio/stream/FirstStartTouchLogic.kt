package com.ipvio.stream

/**
 * T-224c: decisions of the first-start screens (Add playlist, loading, language and content choice) for touch devices,
 * without Android, testable. TV never changes: every function returns the TV behaviour for [SizeClass.TV].
 */
object FirstStartTouchLogic {
    /**
     * Density factor of the Add playlist screen. Before T-224c a touch device drew the screen a second time smaller
     * (x0.92 narrow, x0.85 wide) on top of the app factor (phone: 0.72), so 16 sp text was about 10 real sp. Touch now keeps
     * the density, like TV since T-140.
     */
    @Suppress("UNUSED_PARAMETER")
    fun addPlaylistDensity(c: SizeClass, compact: Boolean): Float = 1f

    /** A visible "Cancel" / "Back" button: the remote has a Back key, a touch device may only have a gesture (not discoverable). */
    fun showBackButton(c: SizeClass): Boolean = c != SizeClass.TV

    /** The heading and button block of a choice screen scrolls with its list on touch, so a 360 dp high screen still shows the list. */
    fun headerScrollsWithList(c: SizeClass): Boolean = c != SizeClass.TV

    /** The loading column scrolls on touch, so the slow-load hint and its buttons can never be pushed off the screen. */
    fun loadingColumnScrolls(c: SizeClass): Boolean = c != SizeClass.TV
}
