package com.ipvio.stream

/** T-601: a removed favorite hands the cursor on ([beforeUnfav]) while its row is still there; adding moves nothing. Pure. */
fun toggleFavKeepingCursor(isFav: Boolean, beforeUnfav: () -> Unit, toggle: () -> Unit) {
    if (isFav) beforeUnfav()
    toggle()
}
