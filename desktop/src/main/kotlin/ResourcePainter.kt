package androidx.compose.ui.res

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.painter.BitmapPainter
import androidx.compose.ui.graphics.painter.Painter
import com.ipvio.stream.R

/** Android `painterResource(R.drawable.x)`: reads the PNG from the class path. */
@Composable
fun painterResource(id: Int): Painter = remember(id) {
    val s = Thread.currentThread().contextClassLoader.getResourceAsStream(R.path(id)) ?: error("Missing resource ${R.path(id)}")
    BitmapPainter(s.use { loadImageBitmap(it) })
}
