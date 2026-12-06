package coil.compose

import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.DefaultAlpha
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.layout.ContentScale

/**
 * The TV app uses Coil 2 (`coil.compose.AsyncImage`); the desktop uses Coil 3, whose package is `coil3.compose`.
 * This wrapper keeps the TV app's files unchanged: same name, same parameters, Coil 3 inside.
 */
@Composable
fun AsyncImage(
    model: Any?,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    alpha: Float = DefaultAlpha,
    contentScale: ContentScale = ContentScale.Fit,
    alignment: Alignment = Alignment.Center,
    colorFilter: ColorFilter? = null
) {
    coil3.compose.AsyncImage(
        model = model, contentDescription = contentDescription, modifier = modifier, alpha = alpha,
        contentScale = contentScale, alignment = alignment, colorFilter = colorFilter
    )
}
