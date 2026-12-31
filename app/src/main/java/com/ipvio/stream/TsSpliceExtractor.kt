package com.ipvio.stream

import android.net.Uri
import androidx.annotation.OptIn
import androidx.media3.common.C
import androidx.media3.common.util.UnstableApi
import androidx.media3.extractor.Extractor
import androidx.media3.extractor.ExtractorInput
import androidx.media3.extractor.ExtractorOutput
import androidx.media3.extractor.ExtractorsFactory
import androidx.media3.extractor.PositionHolder
import androidx.media3.extractor.TrackOutput
import androidx.media3.extractor.text.SubtitleParser
import androidx.media3.extractor.ts.TsExtractor

/**
 * T-268: continuous sample times for a live MPEG-TS stream (see [TsSpliceLogic]). Wraps Media3's [TsExtractor] and passes
 * every audio / video sample time through a [TsSpliceLogic.Timeline]; the bytes are not touched, so a healthy stream is read
 * exactly as before and only a time that jumps is moved.
 *
 * Ported (idea and maths) from VesperTV third_party/video_player_android/android/src/main/java/io/flutter/plugins/videoplayer/TsSplice.java
 * (GPL-3.0-only): the output side only. Not ported: the packet filter that follows a new program (other PIDs / codec) and
 * `TsResend`, see docs/tasks/T-268-ts-timestamp-splice.md.
 *
 * Active only when [TsSpliceSwitch] is on (a live channel, not catch-up) and the connection has no length (a progressive live
 * stream). A file served with a length, a movie and an episode pass through untouched. State lives in this extractor, which
 * Media3 creates for each connection, so the copy of T-267 starts clean and no state is kept per media item.
 */
@OptIn(UnstableApi::class)
class TsSpliceExtractor(private val delegate: Extractor, private val switch: TsSpliceSwitch) : Extractor {
    private val timeline = TsSpliceLogic.Timeline()
    private val notes = TsSpliceLogic.JumpNotes()   // R-18
    private var decided = false
    private var textNoted = false

    override fun sniff(input: ExtractorInput): Boolean = delegate.sniff(input)

    override fun init(output: ExtractorOutput) {
        delegate.init(object : ExtractorOutput by output {
            override fun track(id: Int, type: Int): TrackOutput {
                val inner = output.track(id, type)
                val track = timeline.addTrack(audio = type == C.TRACK_TYPE_AUDIO, video = type == C.TRACK_TYPE_VIDEO, text = type == C.TRACK_TYPE_TEXT)
                return object : TrackOutput by inner {
                    override fun sampleMetadata(timeUs: Long, flags: Int, size: Int, offset: Int, cryptoData: TrackOutput.CryptoData?) {
                        val out = timeline.map(track, timeUs)
                        timeline.takeJump()?.let { j -> notes.onJump(j)?.let { Diag.note(it) } }
                        track.textClock?.let { if (it.corrections == 1 && !textNoted) { textNoted = true; Diag.note("Live TS: subtitles had another clock than picture and sound, corrected") } }   // T-729
                        inner.sampleMetadata(out, flags, size, offset, cryptoData)
                    }
                }
            }
        })
    }

    override fun read(input: ExtractorInput, seekPosition: PositionHolder): Int {
        if (!decided) {
            decided = true
            timeline.active = switch.on && input.length == C.LENGTH_UNSET.toLong()
        }
        return delegate.read(input, seekPosition)
    }

    /** A load restarted from its start (a new connection of this item): the times start over. */
    override fun seek(position: Long, timeUs: Long) {
        notes.summary()?.let { Diag.note(it) }
        timeline.reset()
        delegate.seek(position, timeUs)
    }

    override fun release() {
        notes.summary()?.let { Diag.note(it) }
        delegate.release()
    }

    override fun getUnderlyingImplementation(): Extractor = delegate.underlyingImplementation

    /** Extractors as by default; only the TS one gets the wrapper. Settings are passed on to [inner]. */
    class Factory(private val inner: ExtractorsFactory, private val switch: TsSpliceSwitch) : ExtractorsFactory {
        override fun createExtractors(): Array<Extractor> = wrap(inner.createExtractors())
        override fun createExtractors(uri: Uri, responseHeaders: Map<String, List<String>>): Array<Extractor> =
            wrap(inner.createExtractors(uri, responseHeaders))
        override fun experimentalSetTextTrackTranscodingEnabled(enabled: Boolean): ExtractorsFactory {
            inner.experimentalSetTextTrackTranscodingEnabled(enabled); return this
        }
        override fun setSubtitleParserFactory(f: SubtitleParser.Factory): ExtractorsFactory {
            inner.setSubtitleParserFactory(f); return this
        }
        override fun experimentalSetCodecsToParseWithinGopSampleDependencies(codecs: Int): ExtractorsFactory {
            inner.experimentalSetCodecsToParseWithinGopSampleDependencies(codecs); return this
        }
        override fun setParseHagcMetadata(parse: Boolean): ExtractorsFactory {
            inner.setParseHagcMetadata(parse); return this
        }
        private fun wrap(a: Array<Extractor>) =
            Array(a.size) { i -> if (a[i].underlyingImplementation is TsExtractor) TsSpliceExtractor(a[i], switch) else a[i] }
    }
}

/**
 * Whether the stream on screen is a live channel (not a movie, an episode or catch-up). The player screen sets it before it opens
 * a stream, like [OnDemandLoadControl.setOnDemand]; the extractor reads it once per connection.
 */
class TsSpliceSwitch {
    @Volatile var on = false
}
