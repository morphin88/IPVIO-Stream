package com.ipvio.stream

import android.os.SystemClock
import android.util.Log
import androidx.annotation.OptIn
import androidx.media3.common.C
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.analytics.AnalyticsListener
import androidx.media3.exoplayer.source.LoadEventInfo
import androidx.media3.exoplayer.source.MediaLoadData

/**
 * T-342b (b1): how long a channel open takes, step by step (test builds only: debug and bench, see [TestBuildLogic]). In the
 * build for users every call returns at once and nothing is logged. One line per open to logcat (tag [StartPerfLogic.TAG]),
 * rules in [ChannelOpenPerfLogic]. Nothing here changes what the app or the player does.
 *
 * Marks: [begin] when OK is pressed (`MainActivity.start`), [mark] BUILT when `PlayerScreen` has its player, RESOLVED when the
 * address is known, LOAD and MEDIA from [watch] (first completed load, first completed media load), FRAME from the first rendered frame.
 */
object ChannelOpenPerf {
    private val on: Boolean get() = TestBuildLogic.allowed(BuildConfig.DEBUG, BuildConfig.BUILD_TYPE)

    private var trace: ChannelOpenPerfLogic.Trace? = null

    /** OK was pressed for a stream; [tab] is the shown tab ([NavState.tab]). Starts a new open and drops an unfinished one. */
    @Synchronized fun begin(tab: Int) {
        if (!on) return
        trace = ChannelOpenPerfLogic.Trace(ChannelOpenPerfLogic.source(tab), SystemClock.uptimeMillis())
    }

    /** One stage of the open that runs now (see [ChannelOpenPerfLogic.ORDER]); the line is written with the last one, FRAME. */
    @Synchronized fun mark(stage: String) {
        if (!on) return
        val t = trace ?: return
        t.mark(stage, SystemClock.uptimeMillis())
        if (t.finished) {
            trace = null
            Log.d(StartPerfLogic.TAG, t.summary())
        }
    }

    /** The Home preview of [itemId] showed a picture (test builds only): the device script waits for this line before it presses OK. */
    fun previewFrame(itemId: String) {
        if (!on) return
        Log.d(StartPerfLogic.TAG, "preview-frame item=" + itemId.take(40))
    }

    /** Which player the running open uses (`new`, `handover`, `kept`). */
    @Synchronized fun path(path: String) {
        if (!on) return
        trace?.path = path
    }

    /** Listens on [player] for the first answer (completed load or first parsed data), the first media and the first frame. Lives as long as the player. */
    @OptIn(UnstableApi::class)
    fun watch(player: ExoPlayer) {
        if (!on) return
        player.addAnalyticsListener(object : AnalyticsListener {
            override fun onLoadCompleted(eventTime: AnalyticsListener.EventTime, loadEventInfo: LoadEventInfo, mediaLoadData: MediaLoadData) {
                if (PlayerHandover.isPreviewing(player)) return   // the Home preview is not the open
                mark(ChannelOpenPerfLogic.LOAD)
                if (mediaLoadData.dataType == C.DATA_TYPE_MEDIA) mark(ChannelOpenPerfLogic.MEDIA)
            }
            // A live MPEG-TS stream is one load that never completes, so onLoadCompleted does not come: the first data that the
            // player parsed (its format is known) counts as the first answer, the first video format as the first media.
            override fun onDownstreamFormatChanged(eventTime: AnalyticsListener.EventTime, mediaLoadData: MediaLoadData) {
                if (PlayerHandover.isPreviewing(player)) return
                mark(ChannelOpenPerfLogic.LOAD)
                if (mediaLoadData.trackType == C.TRACK_TYPE_VIDEO) mark(ChannelOpenPerfLogic.MEDIA)
            }
        })
        player.addListener(object : Player.Listener {
            override fun onRenderedFirstFrame() { if (!PlayerHandover.isPreviewing(player)) mark(ChannelOpenPerfLogic.FRAME) }
        })
    }
}
