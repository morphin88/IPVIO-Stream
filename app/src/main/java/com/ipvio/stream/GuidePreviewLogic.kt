package com.ipvio.stream

/** T-168 (issue #221): what OK on a channel in the TV guide does when the preview is on. No Android imports. */
object GuidePreviewLogic {
    enum class Action { PREVIEW, OPEN }

    /**
     * [enabled] = the setting is on and the device is not a weak one. [previewId] = the channel shown in the preview now (null =
     * none), [channelId] = the channel OK was pressed on, [currentId] = the channel that plays full screen now.
     * First OK on another channel: preview. OK on the channel that is already previewed, or on the one playing now, or with the
     * preview off: open it as before.
     */
    fun onOk(enabled: Boolean, previewId: String?, channelId: String, currentId: String): Action =
        if (!enabled || channelId == currentId || previewId == channelId) Action.OPEN else Action.PREVIEW
}
