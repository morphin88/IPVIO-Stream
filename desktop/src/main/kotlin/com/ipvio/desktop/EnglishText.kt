package com.ipvio.desktop

import com.ipvio.stream.I18nCore
import com.ipvio.stream.Lang
import com.ipvio.stream.loadT247Texts

/**
 * The shared code words its messages in German (the German text is the translation key of the TV app). The Windows app is
 * English: this turns such a message into English with the dictionaries of the TV app. A text without a row stays as it is.
 */
object EnglishText {
    @Volatile private var ready = false

    fun of(message: String): String {
        if (!ready) synchronized(this) {
            if (!ready) {
                Lang.code()          // registers the dictionaries of the shared code
                loadT247Texts()      // the portal messages with the reason in brackets
                ready = true
            }
        }
        return I18nCore.translate(message, I18nCore.CODES.indexOf("en"))
    }
}
