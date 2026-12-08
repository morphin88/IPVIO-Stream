package com.ipvio.stream

import androidx.compose.foundation.Image
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.runtime.Composable

/**
 * The IPVIO emblem (neon ring with a remote) as an image: res/drawable/ic_brand_mark.png.
 * Used in the sidebar, on the home screen, the playlist dialog and the loading screen.
 */
@Composable
fun BrandMark(modifier: Modifier = Modifier) {
    Image(
        painter = painterResource(R.drawable.ic_brand_mark),
        contentDescription = null,
        modifier = modifier,
        contentScale = ContentScale.Fit
    )
}

/**
 * The emblem with the bold "IPVIO" wordmark as one image: res/drawable/ic_brand_lockup.png (width : height 2.4 : 1).
 * Used on the loading screen. Give it a height; the width follows from the image.
 */
@Composable
fun BrandLockup(modifier: Modifier = Modifier) {
    Image(
        painter = painterResource(R.drawable.ic_brand_lockup),
        contentDescription = null,
        modifier = modifier,
        contentScale = ContentScale.Fit
    )
}

/**
 * The bold "IPVIO" wordmark alone: res/drawable/ic_brand_wordmark.png (white, transparent, width : height about 3.7 : 1).
 * Used on the loading screen next to the turning [BrandMark] (T-137). Give it a height; the width follows from the image.
 */
@Composable
fun BrandWordmark(modifier: Modifier = Modifier) {
    Image(
        painter = painterResource(R.drawable.ic_brand_wordmark),
        contentDescription = null,
        modifier = modifier,
        contentScale = ContentScale.Fit
    )
}
