package com.ipvio.stream

/**
 * T-493: how the app gets the user to the "Display over other apps" permission that autostart needs from Android 10.
 * TV devices often answer the standard action with an empty placeholder activity that shows nothing, so a target is
 * checked before it is started and again shortly afterwards. Pure rules, no Android imports, JVM tests.
 */
object AutoStartLogic {
    const val OVERLAY_ACTION = "android.settings.action.MANAGE_OVERLAY_PERMISSION"

    /** A screen to try. [action] or [component] (package to class) is set; [withPackage] adds `package:<app>` as data. */
    data class Target(val action: String? = null, val withPackage: Boolean = false, val component: Pair<String, String>? = null)

    /**
     * Only screens on which the permission can actually be given, best first. The last one is the special app access
     * page of the Android TV settings (class name **unverified**; where it does not exist it is skipped).
     */
    val TARGETS = listOf(
        Target(OVERLAY_ACTION, withPackage = true),
        Target(OVERLAY_ACTION),
        Target(component = "com.android.tv.settings" to "com.android.tv.settings.device.apps.specialaccess.SpecialAppAccessActivity")
    )

    /** How long after a start the app must no longer be in front. */
    const val CHECK_AFTER_MS = 1500L

    /** False for the placeholder activities TV builds use for screens they do not have. */
    fun usable(packageName: String, className: String): Boolean =
        !packageName.contains("packagestubs", ignoreCase = true) &&
            !className.contains("packagestubs", ignoreCase = true) &&
            !className.substringAfterLast('.').contains("Stub")

    /** After [CHECK_AFTER_MS]: nothing opened (the app is still in front) and the permission is still missing. */
    fun tryNext(appInFront: Boolean, granted: Boolean): Boolean = appInFront && !granted

    /** The command that grants the permission from a computer, with the real package name of this install. */
    fun adbCommand(packageName: String): String = "adb shell appops set $packageName SYSTEM_ALERT_WINDOW allow"
}
