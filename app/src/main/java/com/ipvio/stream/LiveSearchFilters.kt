package com.ipvio.stream

import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** T-649: which filters of "Search channels" are on; kept like the typed text while the Live TV tab is open. */
internal class LiveSearchFilterState {
    var categoriesOnly by mutableStateOf(false)
    var catchupOnly by mutableStateOf(false)
}

/** The two filters above the input field. [categories] = false while an own list is filled: only channels can be added. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun LiveSearchFilterRow(state: LiveSearchFilterState, categories: Boolean, modifier: Modifier = Modifier) {
    KeyGroup { group ->
        FlowRow(modifier.then(group), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            if (categories) FilterPill("Nur Kategorien", state.categoriesOnly, aicon = AIcon.Categories) { state.categoriesOnly = !state.categoriesOnly }
            FilterPill("Nur Catch-up", state.catchupOnly, aicon = AIcon.Catchup) { state.catchupOnly = !state.catchupOnly }
        }
    }
}

/** The input field of the search: one button high (before: 62 dp, which was larger than the keys below it). */
@Composable
internal fun LiveSearchField(value: String, onChange: (String) -> Unit, hint: String, modifier: Modifier, inner: Modifier) = Field(
    value, onChange, hint, modifier, inner = inner, height = touchHeight(46.dp), textSize = 17.sp, padStart = 14.dp,
    leading = { AppIcon(AIcon.Search, Muted, size = 18.dp) }, phone = PhoneKeyboardLogic.Mode.SHARED_ON_SCREEN
)
