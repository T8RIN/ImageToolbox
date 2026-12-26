/*
 * ImageToolbox is an image editor for android
 * Copyright (c) 2026 T8RIN (Malik Mukhametzyanov)
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 *
 * You should have received a copy of the Apache License
 * along with this program.  If not, see <http://www.apache.org/licenses/LICENSE-2.0>.
 */

package com.t8rin.imagetoolbox.feature.video_tools.domain.model

import com.t8rin.imagetoolbox.core.domain.model.DomainAspectRatio
import com.t8rin.imagetoolbox.core.settings.domain.model.FontType
import com.t8rin.imagetoolbox.core.settings.domain.model.MarkupLayerOutline
import com.t8rin.imagetoolbox.feature.watermarking.domain.WatermarkParams
import kotlin.math.ceil
import kotlin.math.roundToInt

sealed class VideoParams(
    val useComposition: Boolean = false,
    internal val allowWithoutPreview: Boolean = false
) {

    internal open val compositionKey: Any? get() = this
    internal open val multiVideo: Boolean get() = false

    data class Trim(
        val range: VideoRange = VideoRange(),
        val remove: Boolean = false,
        val fast: Boolean = false,
        val intervals: List<VideoRange> = emptyList()
    ) : VideoParams(allowWithoutPreview = true)

    sealed class Visual : VideoParams(useComposition = true) {
        override val compositionKey: Any? get() = Unit
    }

    data class Adjust(
        val brightness: Int = 0,
        val contrast: Int = 0,
        val saturation: Int = 0,
        val hue: Int = 0,
        val red: Int = 0,
        val green: Int = 0,
        val blue: Int = 0
    ) : Visual()

    data class Filters(
        val filter: Filter = Filter.Grayscale,
        val strength: Int = 100,
        val useLut: Boolean = false,
        val lut: Lut? = null
    ) : Visual() {

        override val compositionKey: Any? get() = if (useLut) lut else Unit

        enum class Filter {
            Grayscale, Sepia, Negative, Warm, Cool, Vintage, Pastel
        }

        data class Lut(val path: String, val table: Table) {
            class Table internal constructor(
                internal val size: Int,
                internal val colors: IntArray
            )
        }
    }

    data class Blur(
        val radius: Int = 10,
        val range: VideoRange = VideoRange()
    ) : Visual()

    data class Fade(
        val fade: VideoFade = VideoFade(500, 500),
        val color: Int = 0xFF000000.toInt(),
        val syncAudio: Boolean = false
    ) : Visual() {
        internal val audioFade = if (syncAudio) fade else VideoFade()
    }

    data class Crop(
        val left: Float = 0f,
        val top: Float = 0f,
        val right: Float = 1f,
        val bottom: Float = 1f,
        val aspectRatio: DomainAspectRatio = DomainAspectRatio.Free
    ) : VideoParams()

    data class MotionPhoto(val part: Part = Part.Both) : VideoParams() {
        enum class Part {
            Both, Photo, Video
        }
    }

    data class ExtractSubtitles(
        val track: Int = 0,
        val webVtt: Boolean = false
    ) : VideoParams(allowWithoutPreview = true)

    data class Speed(
        val speed: Float = 1f,
        val keepPitch: Boolean = true,
        val variable: Boolean = false,
        val range: VideoRange = VideoRange(),
        val startSpeed: Float = 1f,
        val endSpeed: Float = 2f
    ) : VideoParams() {
        fun speedAt(timeMs: Long): Float {
            if (!variable) return speed
            if (timeMs !in range.startMs until range.endMs) return 1f
            val step = (timeMs - range.startMs) / STEP_MS
            val steps = (range.endMs - range.startMs - 1) / STEP_MS
            if (steps == 0L) return (startSpeed + endSpeed) / 2f
            return startSpeed + (endSpeed - startSpeed) * step / steps
        }

        fun nextChange(timeMs: Long): Long? = when {
            !variable -> null
            timeMs < range.startMs -> range.startMs
            timeMs >= range.endMs -> null
            else -> minOf(range.endMs, timeMs + STEP_MS - (timeMs - range.startMs) % STEP_MS)
        }

        private companion object {
            const val STEP_MS = 100L
        }
    }

    data class Freeze(
        val positionMs: Long = 0,
        val durationMs: Long = 2000,
        val image: String? = null
    ) : VideoParams(useComposition = true) {
        override val compositionKey get() = takeIf { image != null }
    }

    sealed class Sequence : VideoParams(useComposition = true) {
        abstract val clips: List<VideoClip>
        abstract val width: Int
        abstract val height: Int
        abstract val fps: Int

        open val durationMs: Long get() = clips.sumOf { it.durationMs }
    }

    data class AudioToVideo(
        val soundtrack: ReplaceAudio = ReplaceAudio(),
        val width: Int = 0,
        val height: Int = 0,
        val fps: Int = 30
    ) : VideoParams(useComposition = true) {
        val durationMs: Long get() = soundtrack.audioDurationMs.takeIf { it > 0 } ?: 3000L
    }

    data class Overlay(
        val video: String? = null,
        val animation: Boolean = false,
        val info: VideoInfo? = null,
        val scale: Int = 35,
        val opacity: Int = 100,
        val x: Int = 90,
        val y: Int = -90,
        val startMs: Long = 0,
        val durationMs: Long = 0,
        val volume: Float = 0f,
        val originalVolume: Float = 1f
    ) : VideoParams(useComposition = true) {
        override val multiVideo: Boolean get() = video != null && !animation
    }

    data class Collage(
        override val width: Int = 0,
        override val height: Int = 0,
        override val fps: Int = 0,
        override val clips: List<VideoClip> = emptyList(),
        val columns: Int = 2,
        val crop: Boolean = true,
        val mute: Boolean = false
    ) : Sequence() {
        override val multiVideo: Boolean get() = clips.size > 1
        override val durationMs: Long get() = clips.minOfOrNull { it.durationMs } ?: 0L
    }

    data class Merge(
        override val width: Int = 0,
        override val height: Int = 0,
        override val fps: Int = 0,
        override val clips: List<VideoClip> = emptyList(),
        val mute: Boolean = false,
        val soundtrack: ReplaceAudio = ReplaceAudio(),
        val crop: Boolean = false,
        val zoom: Int = 0
    ) : Sequence() {
        override val compositionKey get() = copy(zoom = 0)
    }

    data class Split(
        val mode: VideoSplitMode = VideoSplitMode.Parts,
        val parts: Int = 2,
        val intervalMs: Long = 0,
        val sizeMb: Int = 0,
        val points: List<Long> = emptyList()
    ) : VideoParams()

    data class Compress(
        val targetSizeMb: Int = 0,
        val settings: VideoExportParams = VideoExportParams()
    ) : VideoParams() {

        private fun audioBitrate(info: VideoInfo): Int =
            if (settings.mute || info.audioTracks.isEmpty()) 0 else settings.audioBitrate

        fun minimumSizeMb(info: VideoInfo): Int =
            ceil((audioBitrate(info) + 1) * info.durationMs / PAYLOAD_BITS_PER_MB).toInt()

        fun targetBitrate(info: VideoInfo): Int {
            if (targetSizeMb == 0) {
                if (settings.bitrate > 0) return settings.bitrate
                return if (info.bitrate > 0) (info.bitrate / 2).coerceIn(100, 2000) else 2000
            }
            val totalKbps = targetSizeMb * PAYLOAD_BITS_PER_MB / info.durationMs
            return (totalKbps - audioBitrate(info)).roundToInt().coerceIn(1, Int.MAX_VALUE / 1000)
        }
    }

    data class Resize(
        val width: Int = 0,
        val height: Int = 0,
        val percent: Int = 100,
        val keepRatio: Boolean = true,
        val mode: VideoScale = VideoScale.Fit,
        val color: Int = 0xFF000000.toInt(),
        val blurred: Boolean = false,
        val radius: Int = 15,
        val lanczos: Boolean = false,
        val aspectRatio: DomainAspectRatio = DomainAspectRatio.Numeric(1f, 1f),
        val padding: Int = 5
    ) : VideoParams(useComposition = true) {
        internal val paddingPercent get() = if (mode == VideoScale.Padding) padding else 0

        override val compositionKey
            get() = copy(
                radius = 0,
                padding = 0,
                color = 0,
                blurred = false
            )
    }

    data class Rotate(
        val degrees: Float = 0f,
        val flipHorizontal: Boolean = false,
        val flipVertical: Boolean = false,
        val autoCrop: Boolean = false
    ) : VideoParams(useComposition = true)

    data class Reverse(
        val reverse: Boolean = true,
        val reverseAudio: Boolean = true,
        val boomerang: Boolean = false,
        val repeats: Int = 1,
        val loopPauseMs: Int = 0,
        val holdEndMs: Int = 0
    ) : VideoParams()

    data object Mute : VideoParams(allowWithoutPreview = true)

    data class Volume(
        val volume: Float = 1f,
        val pitch: Int = 0,
        val channels: Int = 0,
        val fade: VideoFade = VideoFade()
    ) : VideoParams(useComposition = true, allowWithoutPreview = true) {
        override val compositionKey get() = pitch to channels
    }

    data class ExtractAudio(
        val format: AudioFormat = AudioFormat.M4a,
        val track: Int = 0,
        val bitrate: Int = 192,
        val sampleRate: Int = 0,
        val channels: Int = 0
    ) : VideoParams(allowWithoutPreview = true)

    data class ReplaceAudio(
        val audio: String? = null,
        val audioDurationMs: Long = 0,
        val volume: Float = 1f,
        val originalVolume: Float = 0f,
        val offsetMs: Long = 0,
        val loop: Boolean = true,
        val pitch: Int = 0,
        val originalPitch: Int = 0,
        val fade: VideoFade = VideoFade()
    ) : VideoParams(useComposition = true, allowWithoutPreview = true)

    data class Watermark(
        val params: WatermarkParams = WatermarkParams.Default,
        val range: VideoRange = VideoRange(),
        val fade: VideoFade = VideoFade()
    ) : VideoParams(useComposition = true) {
        override val compositionKey get() = params
    }

    data class Metadata(
        val title: String = "",
        val artist: String = "",
        val album: String = "",
        val genre: String = "",
        val year: String = "",
        val comment: String = "",
        val clear: Boolean = false
    ) : VideoParams(allowWithoutPreview = true)

    data class Subtitles(
        val file: String? = null,
        val offsetMs: Long = 0,
        val color: Int = -1,
        val background: Int = 0x80000000.toInt(),
        val font: FontType? = null,
        val outline: MarkupLayerOutline? = null,
        val size: Float = 0.05f,
        val y: Float = 0.9f
    ) : VideoParams(useComposition = true)

    data class Convert(
        val settings: VideoExportParams = VideoExportParams()
    ) : VideoParams(useComposition = settings.toneMapHdr)

    data class Images(
        val mode: VideoFrameMode = VideoFrameMode.Selected,
        val range: VideoRange = VideoRange(),
        val intervalMs: Long = 1000,
        val positions: List<Long> = emptyList()
    ) : VideoParams()

    data class ContactSheet(
        val range: VideoRange = VideoRange(),
        val columns: Int = 3,
        val rows: Int = 4,
        val width: Int = 1920,
        val spacing: Int = 8,
        val margin: Int = 8,
        val background: Int = 0xFF000000.toInt(),
        val timestamps: Boolean = true
    ) : VideoParams()

    data class ToAnimation(
        val range: VideoRange = VideoRange(),
        val format: AnimationFormat = AnimationFormat.Gif,
        val fps: Int = 15,
        val width: Int = 480,
        val quality: Int = 90,
        val repeats: Int = 0
    ) : VideoParams()

    data class FromAnimation(
        val fps: Int = 0,
        val background: Int = 0xFF000000.toInt(),
        val repeats: Int = 1,
        val bitrate: Int = 4000,
        val soundtrack: ReplaceAudio? = null,
        val boomerang: Boolean = false
    ) : VideoParams()
}

internal fun VideoParams.Freeze.sourcePosition(timeMs: Long): Long = when {
    image == null || timeMs <= positionMs -> timeMs
    else -> (timeMs - durationMs).coerceAtLeast(positionMs)
}

private const val PAYLOAD_BITS_PER_MB = 0.98 * 1024 * 1024 * 8