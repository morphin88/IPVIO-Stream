package androidx.compose.ui.platform

import androidx.compose.runtime.staticCompositionLocalOf

/** Android's `LocalView.current` gives the root view; the TV app only reads its height for one settings preview. */
class DesktopView { val height: Int = 0; val width: Int = 0 }
val LocalView = staticCompositionLocalOf { DesktopView() }
