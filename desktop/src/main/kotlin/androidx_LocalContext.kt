package androidx.compose.ui.platform

import android.content.Context
import androidx.compose.runtime.staticCompositionLocalOf

/** The TV app's composables read their settings through `LocalContext.current`; here it is the desktop [Context]. */
val LocalContext = staticCompositionLocalOf { Context() }
