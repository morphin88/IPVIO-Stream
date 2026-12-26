package com.ipvio.stream

import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
import androidx.compose.ui.focus.FocusRequester

/**
 * T-614: the page's own Back ([SidePageBackLogic]). Call it before the content of the page: a Back handler composed later
 * (open episodes, the Discover questions, "My profile", a trailer) then comes first.
 */
@Composable
fun SidePageBack(inSidebar: Boolean, sideFocus: FocusRequester, onTab: (Int) -> Unit) {
    val touch = isTouch()
    BackHandler {
        // A menu that cannot take the cursor must not swallow the key: then Home
        val toMenu = SidePageBackLogic.step(touch, inSidebar) == SidePageBackLogic.Step.TO_MENU &&
            runCatching { sideFocus.requestFocus() }.getOrDefault(false)
        if (!toMenu) onTab(0)
    }
}
