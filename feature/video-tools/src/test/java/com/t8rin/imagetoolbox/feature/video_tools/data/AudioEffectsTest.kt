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

package com.t8rin.imagetoolbox.feature.video_tools.data

import com.t8rin.imagetoolbox.core.domain.image.model.ImageFormat
import com.t8rin.imagetoolbox.feature.video_tools.data.audio.FadeGain
import com.t8rin.imagetoolbox.feature.video_tools.data.effects.alpha
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.AudioFormat
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoCodec
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoExportParams
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoFade
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoInfo
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoParams
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.fadeDurationMs
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.originalAudioOutput
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.output
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AudioEffectsTest {

    @Test
    fun fadeFollowsTheEntireSoundtrackAcrossRepeatBoundaries() {
        val fade = VideoFade(
            inMs = 800,
            outMs = 400
        )
        val first = FadeGain(
            volume = 0.8f,
            fade = fade,
            durationMs = 2_000,
            elapsedMs = 0
        )
        val second = FadeGain(
            volume = 0.8f,
            fade = fade,
            durationMs = 2_000,
            elapsedMs = 400
        )
        val last = FadeGain(
            volume = 0.8f,
            fade = fade,
            durationMs = 2_000,
            elapsedMs = 1_700
        )
        assertEquals(0f, first.getGainFactorAtSamplePosition(0, 48_000), 0f)
        assertEquals(0.4f, second.getGainFactorAtSamplePosition(0, 48_000), 0.001f)
        assertEquals(0.8f, second.getGainFactorAtSamplePosition(24_000, 48_000), 0.001f)
        assertEquals(0.6f, last.getGainFactorAtSamplePosition(0, 48_000), 0.001f)
        assertEquals(0f, last.getGainFactorAtSamplePosition(14_400, 48_000), 0f)
    }

    @Test
    fun fadesScaleToFitShortVideosAndDoNotOverlap() {
        val gain = FadeGain(
            volume = 1f,
            fade = VideoFade(
                inMs = 500,
                outMs = 500
            ),
            durationMs = 200,
            elapsedMs = 0
        )
        assertEquals(0.5f, gain.getGainFactorAtSamplePosition(2_400, 48_000), 0.001f)
        assertEquals(1f, gain.getGainFactorAtSamplePosition(4_800, 48_000), 0f)
        assertTrue(gain.isUnityUntil(4_800, 48_000) > 4_800)
        assertEquals(0.5f, gain.getGainFactorAtSamplePosition(7_200, 48_000), 0.001f)
    }

    @Test
    fun optionalAudioFadeTracksTheVideoThroughTheLastFrame() {
        val info = VideoInfo(
            width = 320,
            height = 240,
            durationMs = 2_000,
            fps = 10f
        )
        val params = VideoParams.Fade(
            fade = VideoFade(
                inMs = 300,
                outMs = 600
            )
        )
        val gain = FadeGain(
            volume = 1f,
            fade = params.audioFade,
            durationMs = info.fadeDurationMs,
            elapsedMs = 0
        )
        assertEquals(1f, gain.getGainFactorAtSamplePosition(0, 48_000), 0f)
        val synced = gain.updated(params.copy(syncAudio = true))
        for (ms in 0L..1_900L step 100) {
            assertEquals(
                params.fade.alpha(
                    timeUs = ms * 1000,
                    durationMs = info.fadeDurationMs
                ),
                synced.getGainFactorAtSamplePosition(ms * 48, 48_000),
                0.001f
            )
        }
        assertEquals(0f, synced.getGainFactorAtSamplePosition(1_900L * 48, 48_000), 0f)
        assertEquals(gain, synced.updated(params))
    }

    @Test
    fun boostedFadeDoesNotStayAtUnityWhenCrossingIt() {
        val gain = FadeGain(
            volume = 2f,
            fade = VideoFade(inMs = 1_000),
            durationMs = 2_000,
            elapsedMs = 0
        )
        assertEquals(1f, gain.getGainFactorAtSamplePosition(24_000, 48_000), 0f)
        assertTrue(gain.isUnityUntil(24_000, 48_000) < 0)
        assertEquals(2f, gain.getGainFactorAtSamplePosition(48_000, 48_000), 0f)
    }

    @Test
    fun passthroughUsesTheSelectedTracksContainer() {
        val video = VideoInfo(
            width = 320,
            height = 240,
            durationMs = 1_000,
            audioCodecs = listOf("audio/mp4a-latm", "audio/mpeg", "audio/opus", "audio/raw")
        )
        assertEquals("m4a", video.originalAudioOutput(0)?.extension)
        assertEquals("mp3", video.originalAudioOutput(1)?.extension)
        assertEquals("ogg", video.originalAudioOutput(2)?.extension)
        assertNull(video.originalAudioOutput(3))
        assertNull(video.originalAudioOutput(4))

        val params = VideoParams.ExtractAudio(format = AudioFormat.Original)
        val opus = video.copy(audioCodecs = listOf("audio/opus"))
        assertEquals(
            "m4a",
            params.output(
                imageFormat = ImageFormat.Jpg,
                info = video
            ).extension
        )
        assertEquals(
            "ogg",
            params.output(
                imageFormat = ImageFormat.Jpg,
                info = opus
            ).extension
        )
        assertEquals(
            "mp3",
            params.copy(track = 1).output(
                imageFormat = ImageFormat.Jpg,
                info = video
            ).extension
        )
        assertEquals(
            "m4a",
            params.copy(track = 1).output(
                imageFormat = ImageFormat.Jpg,
                info = opus
            ).extension
        )
        assertEquals(
            "m4a",
            params.output(
                imageFormat = ImageFormat.Jpg,
                info = null
            ).extension
        )
    }

    @Test
    fun opusIsOptionalForMp4RequiredForWebmAndDisabledForThreeGp() {
        val settings = VideoExportParams()
        assertFalse(settings.opus)
        assertTrue(settings.copy(useOpus = true).opus)
        assertTrue(settings.copy(codec = VideoCodec.Vp9).opus)
        assertFalse(
            settings.copy(
                codec = VideoCodec.ThreeGpAvc,
                useOpus = true
            ).opus
        )
    }
}