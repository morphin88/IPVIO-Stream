package androidx.compose.ui.text.font

import androidx.compose.ui.text.platform.Font as PlatformFont
import com.ipvio.stream.R

/** Android resource font: the TV app's `Font(R.font.x, weight)` loads the same file from the class path. */
fun Font(resId: Int, weight: FontWeight = FontWeight.Normal, style: FontStyle = FontStyle.Normal): Font =
    PlatformFont(R.path(resId).let { p -> p }, weight, style)

/** Android lets an app name a system font. The desktop app has no such list; it uses the bundled Inter font instead. */
class DeviceFontFamilyName(val name: String)

fun Font(name: DeviceFontFamilyName, weight: FontWeight = FontWeight.Normal, style: FontStyle = FontStyle.Normal): Font =
    Font(R.font.inter_regular, weight, style)
