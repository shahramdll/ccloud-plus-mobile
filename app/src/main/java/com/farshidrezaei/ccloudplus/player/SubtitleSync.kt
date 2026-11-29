package com.farshidrezaei.ccloudplus.player

import androidx.media3.common.Format
import androidx.media3.common.util.Consumer
import androidx.media3.extractor.text.CuesWithTiming
import androidx.media3.extractor.text.Subtitle
import androidx.media3.extractor.text.SubtitleParser

/**
 * Caption timing for the film that is playing.
 *
 * The offset is applied where the track is still being read, by
 * [SubtitleSyncParserFactory], because the alternative — holding cues back on
 * the player's listener — needs a player wrapper, and PlayerView loses the video
 * surface when it is handed a forwarding player. Late cues are simply parsed
 * later; early ones need the parse-time shift, so both signs use one path.
 *
 * The value belongs to the film in front of the viewer: it is never stored, and
 * a new video starts at zero.
 */
internal object SubtitleSync {

    /** Milliseconds added to every parsed cue; negative makes captions earlier. */
    @Volatile
    var offsetMs: Long = 0L
}

/**
 * Wraps the default subtitle parser and shifts every parsed cue set by
 * [SubtitleSync.offsetMs]. Formats the wrapped parser cannot read keep their
 * legacy decoder, which simply ignores the offset.
 */
internal class SubtitleSyncParserFactory(
    private val delegate: SubtitleParser.Factory
) : SubtitleParser.Factory {

    override fun supportsFormat(format: Format): Boolean = delegate.supportsFormat(format)

    override fun getCueReplacementBehavior(format: Format): Int =
        delegate.getCueReplacementBehavior(format)

    override fun create(format: Format): SubtitleParser = ShiftedParser(delegate.create(format))

    private class ShiftedParser(private val parser: SubtitleParser) : SubtitleParser {

        override fun getCueReplacementBehavior(): Int = parser.cueReplacementBehavior

        override fun reset() {
            parser.reset()
        }

        override fun parse(
            data: ByteArray,
            offset: Int,
            length: Int,
            outputOptions: SubtitleParser.OutputOptions,
            output: Consumer<CuesWithTiming>
        ) {
            val shiftUs = SubtitleSync.offsetMs * 1000L
            parser.parse(data, offset, length, outputOptions) { cues ->
                output.accept(
                    if (shiftUs == 0L) {
                        cues
                    } else {
                        CuesWithTiming(
                            cues.cues,
                            (cues.startTimeUs + shiftUs).coerceAtLeast(0L),
                            cues.durationUs
                        )
                    }
                )
            }
        }

        override fun parseToLegacySubtitle(data: ByteArray, offset: Int, length: Int): Subtitle =
            parser.parseToLegacySubtitle(data, offset, length)
    }
}