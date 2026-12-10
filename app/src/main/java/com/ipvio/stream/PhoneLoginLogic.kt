package com.ipvio.stream

/**
 * T-170 (issue #227): change the login of an Xtream playlist from the phone page (Setup > Playlists). Pure logic, no Android
 * imports. An empty field keeps the stored value, so the phone never has to receive the password to leave it unchanged.
 */
object PhoneLoginLogic {
    /**
     * The new address of the Xtream playlist [oldUrl] with the given values; an empty value keeps the old one. Null = [oldUrl] is
     * not an Xtream address or the result is not valid. The old address itself when nothing really changes.
     */
    fun newAddress(oldUrl: String, server: String, user: String, pass: String): String? {
        val a = XtreamLogic.fromUrl(oldUrl) ?: return null
        val n = XtreamLogic.withLogin(
            oldUrl, server.trim().ifEmpty { a.base }, user.trim().ifEmpty { a.user }, pass.trim().ifEmpty { a.pass }
        ) ?: return null
        return if (PlaylistLogic.normalizeUrl(n) == PlaylistLogic.normalizeUrl(oldUrl)) oldUrl else n
    }

    /** True when [newUrl] differs from [oldUrl] after normalising. */
    fun isChange(oldUrl: String, newUrl: String): Boolean = PlaylistLogic.normalizeUrl(oldUrl) != PlaylistLogic.normalizeUrl(newUrl)
}
