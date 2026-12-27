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

@file:OptIn(UnstableApi::class)

package com.t8rin.imagetoolbox.feature.video_tools.data.audio

import androidx.annotation.OptIn
import androidx.media3.common.C
import androidx.media3.common.audio.AudioProcessor
import androidx.media3.common.audio.BaseAudioProcessor
import androidx.media3.common.audio.ChannelMixingAudioProcessor
import androidx.media3.common.audio.ChannelMixingMatrix
import androidx.media3.common.audio.GainProcessor
import androidx.media3.common.audio.SonicAudioProcessor
import androidx.media3.common.util.UnstableApi
import androidx.media3.common.util.Util
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoFade
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoParams
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoPreviewFrame
import java.nio.ByteBuffer
import kotlin.math.pow

internal fun VideoParams.audioEffects(
    durationMs: Long,
    sampleRate: Int,
    previewParams: (() -> VideoPreviewFrame)? = null
): List<AudioProcessor> = buildList {
    when (val params = this@audioEffects) {
        is VideoParams.Volume -> {
            if (params.channels > 0) add(channelMixer(params.channels))
            addAll(
                soundEffects(
                    volume = params.volume,
                    pitch = params.pitch,
                    fade = params.fade,
                    durationMs = durationMs,
                    previewParams = previewParams
                )
            )
        }

        is VideoParams.ExtractAudio -> if (params.channels > 0) add(channelMixer(params.channels))
        is VideoParams.Fade ->
            addAll(
                soundEffects(
                    volume = 1f,
                    pitch = 0,
                    fade = params.audioFade,
                    durationMs = durationMs,
                    previewParams = previewParams
                )
            )

        else -> Unit
    }
    if (sampleRate > 0) add(SonicAudioProcessor().apply { setOutputSampleRateHz(sampleRate) })
}

private fun channelMixer(channels: Int) = ChannelMixingAudioProcessor().apply {
    for (input in 1..6) {
        putChannelMixingMatrix(
            if (input <= 2) ChannelMixingMatrix.createForConstantGain(input, channels)
            else ChannelMixingMatrix.createForConstantPower(input, channels)
        )
    }
}

internal fun VideoParams.ReplaceAudio.soundtrackEffects(
    durationMs: Long,
    elapsedMs: Long
) = soundEffects(
    volume = volume,
    pitch = pitch,
    fade = fade,
    durationMs = durationMs,
    elapsedMs = elapsedMs
)

internal fun soundEffects(
    volume: Float,
    pitch: Int,
    fade: VideoFade = VideoFade(),
    durationMs: Long = 0,
    elapsedMs: Long = 0,
    previewParams: (() -> VideoPreviewFrame)? = null
): List<AudioProcessor> = buildList {
    if (pitch != 0) add(SonicAudioProcessor().apply { setPitch(2f.pow(pitch / 12f)) })
    if (previewParams != null || volume != 1f || fade.isEnabled) {
        add(
            VideoGainProcessor(
                gain = FadeGain(
                    volume = volume,
                    fade = fade,
                    durationMs = durationMs,
                    elapsedMs = elapsedMs
                ),
                previewParams = previewParams
            )
        )
    }
}

private class VideoGainProcessor(
    private var gain: FadeGain,
    private val previewParams: (() -> VideoPreviewFrame)?
) : BaseAudioProcessor() {

    private var position = 0L

    override fun onConfigure(inputAudioFormat: AudioProcessor.AudioFormat): AudioProcessor.AudioFormat {
        return when (inputAudioFormat.encoding) {
            C.ENCODING_PCM_16BIT, C.ENCODING_PCM_FLOAT -> inputAudioFormat
            else -> throw AudioProcessor.UnhandledAudioFormatException(inputAudioFormat)
        }
    }

    override fun onFlush(streamMetadata: AudioProcessor.StreamMetadata) {
        position = Util.durationUsToSampleCount(
            streamMetadata.positionOffsetUs,
            inputAudioFormat.sampleRate
        )
    }

    override fun queueInput(inputBuffer: ByteBuffer) {
        if (!inputBuffer.hasRemaining()) return
        previewParams?.let { gain = gain.updated(it().params) }
        val format = inputAudioFormat
        val output = replaceOutputBuffer(inputBuffer.remaining())
        val end = position + inputBuffer.remaining() / format.bytesPerFrame
        val unityUntil = gain.isUnityUntil(position, format.sampleRate)
        if (unityUntil == C.TIME_END_OF_SOURCE || unityUntil >= end) {
            output.put(inputBuffer)
            position = end
        } else {
            while (position < end) {
                val factor = gain.getGainFactorAtSamplePosition(position++, format.sampleRate)
                repeat(format.channelCount) {
                    if (format.encoding == C.ENCODING_PCM_FLOAT) {
                        output.putFloat((inputBuffer.float * factor).coerceIn(-1f, 1f))
                    } else {
                        val sample = (inputBuffer.short * factor).toInt()
                        output.putShort(
                            sample.coerceIn(
                                Short.MIN_VALUE.toInt(),
                                Short.MAX_VALUE.toInt()
                            ).toShort()
                        )
                    }
                }
            }
        }
        output.flip()
    }
}

internal data class FadeGain(
    private val volume: Float,
    private val fade: VideoFade,
    private val durationMs: Long,
    private val elapsedMs: Long
) : GainProcessor.GainProvider {

    private val total = fade.inMs.toLong() + fade.outMs
    private val scale = if (total > durationMs) durationMs.toDouble() / total else 1.0
    private val fadeIn = fade.inMs * scale
    private val fadeOut = fade.outMs * scale

    fun updated(params: VideoParams): FadeGain = when (params) {
        is VideoParams.Volume if (params.volume != volume || params.fade != fade) ->
            copy(
                volume = params.volume,
                fade = params.fade
            )

        is VideoParams.Fade if params.audioFade != fade -> copy(fade = params.audioFade)
        else -> this
    }

    override fun getGainFactorAtSamplePosition(samplePosition: Long, sampleRate: Int): Float {
        val time = elapsedMs + samplePosition * 1000.0 / sampleRate
        return when {
            time < fadeIn -> volume * (time / fadeIn).toFloat()
            fadeOut > 0 && time > durationMs - fadeOut ->
                volume * ((durationMs - time).coerceAtLeast(0.0) / fadeOut).toFloat()

            else -> volume
        }
    }

    override fun isUnityUntil(samplePosition: Long, sampleRate: Int): Long {
        if (volume != 1f || getGainFactorAtSamplePosition(samplePosition, sampleRate) != 1f) {
            return C.TIME_UNSET
        }
        if (fadeOut == 0.0) return C.TIME_END_OF_SOURCE
        val end = ((durationMs - elapsedMs - fadeOut) * sampleRate / 1000).toLong()
        return maxOf(samplePosition + 1, end)
    }
}