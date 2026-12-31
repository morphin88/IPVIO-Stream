package com.ipvio.stream

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/** T-740: reads and switches the icon and TV banner on the home screen of the device. Which icons there are: [AppIconLogic]. */
internal object AppIcon {
    /** Id of the icon in use, known after [load]. */
    var current by mutableStateOf(AppIconLogic.DEFAULT.id)
        private set

    /** The class names carry the package of the code, also in the test build with its own app ID. */
    private fun name(c: Context, i: AppIconLogic.Icon) = ComponentName(c.packageName, "com.ipvio.stream.${i.alias}")

    private fun isOn(c: Context, i: AppIconLogic.Icon): Boolean = when (c.packageManager.getComponentEnabledSetting(name(c, i))) {
        PackageManager.COMPONENT_ENABLED_STATE_ENABLED -> true
        PackageManager.COMPONENT_ENABLED_STATE_DEFAULT -> i == AppIconLogic.DEFAULT   // as in the manifest
        else -> false
    }

    fun load(c: Context) {
        runCatching { AppIconLogic.current { isOn(c, it) } }.onSuccess { current = it.id }
    }

    /** Switches at once; the app keeps running. The home screen follows when it reads the change. */
    fun set(c: Context, id: String) {
        val target = AppIconLogic.byId(id)
        runCatching {
            for ((icon, on) in AppIconLogic.steps(target)) {
                if (isOn(c, icon) == on) continue
                val state = when {
                    // "Default" = as in the manifest: the original on, all others off
                    on == (icon == AppIconLogic.DEFAULT) -> PackageManager.COMPONENT_ENABLED_STATE_DEFAULT
                    on -> PackageManager.COMPONENT_ENABLED_STATE_ENABLED
                    else -> PackageManager.COMPONENT_ENABLED_STATE_DISABLED
                }
                c.packageManager.setComponentEnabledSetting(name(c, icon), state, PackageManager.DONT_KILL_APP)
            }
        }
        load(c)   // what really is on, also when the device refused
    }

    /** Small picture for the list. */
    fun picture(id: String): Int = when (id) {
        "gold" -> R.drawable.icon_pic_gold
        "platinum" -> R.drawable.icon_pic_platinum
        "crimson" -> R.drawable.icon_pic_crimson
        "ice" -> R.drawable.icon_pic_ice
        "light" -> R.drawable.icon_pic_light
        "soft" -> R.drawable.icon_pic_soft
        "night" -> R.drawable.icon_pic_night
        else -> R.drawable.icon_pic_original
    }
}
