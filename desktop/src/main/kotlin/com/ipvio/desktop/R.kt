package com.ipvio.stream

/**
 * Desktop stand-in for the generated Android `R` class: resource ids the shared files use, mapped to files that the
 * build copies from `app/src/main/res` onto the class path (see [ResourceShims.kt]). Not Android.
 */
object R {
    object font {
        const val outfit_regular = 1; const val outfit_bold = 2
        const val inter_regular = 3; const val inter_medium = 4; const val inter_semibold = 5; const val inter_bold = 6; const val inter_extrabold = 7
    }
    object drawable { const val ic_brand_mark = 100 }

    /** Class-path location of a resource id. */
    internal fun path(id: Int): String = when (id) {
        font.outfit_regular -> "font/outfit_regular.ttf"; font.outfit_bold -> "font/outfit_bold.ttf"
        font.inter_regular -> "font/inter_regular.otf"; font.inter_medium -> "font/inter_medium.otf"
        font.inter_semibold -> "font/inter_semibold.otf"; font.inter_bold -> "font/inter_bold.otf"
        font.inter_extrabold -> "font/inter_extrabold.otf"
        drawable.ic_brand_mark -> "drawable/ic_brand_mark.png"
        else -> error("Unknown resource id $id")
    }
}
