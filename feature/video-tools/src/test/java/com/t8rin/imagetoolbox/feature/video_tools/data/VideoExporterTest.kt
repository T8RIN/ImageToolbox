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

import com.t8rin.imagetoolbox.core.domain.model.DomainAspectRatio
import com.t8rin.imagetoolbox.core.domain.model.IntegerSize
import com.t8rin.imagetoolbox.feature.video_tools.data.export.motionCoverSize
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoCodec
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoExportParams
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoInfo
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoParams
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoRange
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoScale
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.cropSize
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.outputSize
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.ranges
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

class VideoExporterTest {

    private val info = VideoInfo(
        width = 1920,
        height = 1080,
        durationMs = 8_000,
        audioTracks = listOf("aac")
    )

    @Test
    fun motionCoverBoundsPreservePanoramasWithoutUpscalingSmallPhotos() {
        val budget = 8L * 1000 * 1000
        val bounds = IntegerSize(
            width = 2000,
            height = 2000
        )
        assertEquals(
            bounds,
            IntegerSize(
                width = 4000,
                height = 1000
            ).motionCoverSize(budget)
        )
        assertEquals(
            bounds,
            IntegerSize(
                width = 1000,
                height = 4000
            ).motionCoverSize(budget)
        )
        assertEquals(
            IntegerSize(
                width = 640,
                height = 640
            ),
            IntegerSize(
                width = 640,
                height = 480
            ).motionCoverSize(budget)
        )
        assertEquals(
            IntegerSize(
                width = 1000,
                height = 1000
            ),
            null.motionCoverSize(budget)
        )
        assertEquals(
            IntegerSize(
                width = 4096,
                height = 4096
            ),
            IntegerSize(
                width = 12000,
                height = 120
            ).motionCoverSize(budget)
        )
    }

    @Test
    fun trimKeepsBothSidesOfRemovedSectionAndSkipsEmptySegments() {
        val trim = VideoParams.Trim(
            range = VideoRange(
                startMs = 2_000,
                endMs = 4_000
            ),
            remove = true
        )
        assertEquals(
            listOf(
                VideoRange(
                    startMs = 0,
                    endMs = 2_000
                ),
                VideoRange(4_000)
            ),
            trim.ranges(info.durationMs)
        )
        assertEquals(
            listOf(VideoRange(4_000)),
            trim.copy(range = VideoRange(endMs = 4_000)).ranges(info.durationMs)
        )
        assertEquals(
            listOf(
                VideoRange(
                    startMs = 0,
                    endMs = 2_000
                )
            ),
            trim.copy(range = VideoRange(startMs = 2_000)).ranges(info.durationMs)
        )
    }

    @Test(expected = IllegalArgumentException::class)
    fun removingEntireClipIsInvalid() {
        VideoParams.Trim(remove = true).ranges(info.durationMs)
    }

    @Test
    fun overlappingTrimIntervalsAreMergedBeforeKeepingOrRemoving() {
        val trim = VideoParams.Trim(
            range = VideoRange(
                startMs = 3000,
                endMs = 5000
            ),
            intervals = listOf(
                VideoRange(
                    startMs = 6000,
                    endMs = 8000
                ),
                VideoRange(
                    startMs = 1000,
                    endMs = 4000
                )
            )
        )
        assertEquals(
            listOf(
                VideoRange(
                    startMs = 1000,
                    endMs = 5000
                ),
                VideoRange(
                    startMs = 6000,
                    endMs = 8000
                )
            ),
            trim.ranges(8000)
        )
        assertEquals(
            listOf(
                VideoRange(
                    startMs = 0,
                    endMs = 1000
                ),
                VideoRange(
                    startMs = 5000,
                    endMs = 6000
                )
            ),
            trim.copy(remove = true).ranges(8000)
        )
    }

    @Test
    fun switchingBackToConstantSpeedIgnoresTheSelectedRange() {
        val speed = VideoParams.Speed(
            speed = 1.5f,
            variable = true,
            range = VideoRange(
                startMs = 100L,
                endMs = 500L
            )
        ).copy(variable = false)

        assertEquals(1.5f, speed.speedAt(0))
        assertEquals(1.5f, speed.speedAt(400))
        assertNull(speed.nextChange(0))
    }

    @Test
    fun speedChangesStayWithinTheSelectedInterval() {
        val ramp = VideoParams.Speed(
            variable = true,
            range = VideoRange(
                startMs = 135,
                endMs = 1530
            ),
            startSpeed = 0.5f,
            endSpeed = 3f
        )
        assertEquals(135L, ramp.nextChange(0))
        assertEquals(0.5f, ramp.speedAt(135))
        assertEquals(235L, ramp.nextChange(135))
        assertEquals(3f, ramp.speedAt(1529))
        assertEquals(1530L, ramp.nextChange(1529))
        assertEquals(1f, ramp.speedAt(1530))
        assertNull(ramp.nextChange(1530))
    }

    @Test
    fun speedRampShorterThanOneStepUsesTheAverageSpeed() {
        val ramp = VideoParams.Speed(
            variable = true,
            range = VideoRange(
                startMs = 0,
                endMs = 35
            ),
            startSpeed = 2f,
            endSpeed = 1f
        )
        assertEquals(1.5f, ramp.speedAt(12))
        assertEquals(35L, ramp.nextChange(12))
    }

    @Test
    fun paddingUsesTheSelectedCanvasAndKeepsItsSizeDuringPreview() {
        val square = VideoParams.Resize(mode = VideoScale.Padding)
        assertEquals(1920 to 1920, square.outputSize(info))
        val portrait = square.copy(
            width = 720,
            height = 1280,
            aspectRatio = DomainAspectRatio.Numeric(
                widthProportion = 9f,
                heightProportion = 16f
            )
        )
        assertEquals(720 to 1280, portrait.outputSize(info))
        assertEquals(
            1280 to 720,
            portrait.copy(aspectRatio = DomainAspectRatio.Original).outputSize(info)
        )
        assertEquals(
            portrait.compositionKey,
            portrait.copy(
                padding = 90,
                radius = 1
            ).compositionKey
        )
        assertEquals(0, portrait.copy(mode = VideoScale.Fit).paddingPercent)
    }

    @Test
    fun resizeKeepsAspectRatioUnlessBothDimensionsAreSpecified() {
        assertEquals(960 to 540, VideoParams.Resize(percent = 50).outputSize(info))
        assertEquals(960 to 540, VideoParams.Resize(width = 960).outputSize(info))
        assertEquals(960 to 540, VideoParams.Resize(height = 540).outputSize(info))
        assertEquals(
            960 to 960,
            VideoParams.Resize(
                width = 960,
                height = 960
            ).outputSize(info)
        )
        assertEquals(336 to 190, VideoParams.Resize(width = 336).outputSize(info))
        assertEquals(
            336 to 190,
            VideoParams.Resize(percent = 35).outputSize(
                info.copy(
                    width = 960,
                    height = 540
                )
            )
        )
    }

    @Test
    fun rotationPreservesTheWholeFrameUnlessAutoCropIsNeeded() {
        assertNull(VideoParams.Rotate(degrees = 63.8f).cropSize(info))
        for (angle in -180..180 step 90) {
            assertNull(
                VideoParams.Rotate(
                    degrees = angle.toFloat(),
                    autoCrop = true
                ).cropSize(info)
            )
        }
        val diagonal = VideoParams.Rotate(
            degrees = 45f,
            autoCrop = true
        )
        assertEquals(762 to 762, diagonal.cropSize(info))
        assertEquals(762 to 762, diagonal.cropSize(info.copy(width = 1080)))
    }

    @Test
    fun autoCropKeepsAllFourCornersInsideTheRotatedFrame() {
        val portrait = info.copy(
            width = 480,
            height = 852
        )
        val square = info.copy(width = 1080)
        for (source in listOf(info, portrait, square)) {
            for (step in -1800..1800) {
                if (step % 900 == 0) continue
                val rotation = VideoParams.Rotate(
                    degrees = step / 10f,
                    autoCrop = true
                )
                val [width, height] = requireNotNull(rotation.cropSize(source))
                val radians = rotation.degrees * PI / 180
                val x = abs(cos(radians))
                val y = abs(sin(radians))
                assertTrue(width > 0 && height > 0 && width % 2 == 0 && height % 2 == 0)
                assertTrue(width * x + height * y <= source.width)
                assertTrue(width * y + height * x <= source.height)
            }
        }
    }

    @Test
    fun minimumSizeIncludesAudioOnlyWhenExported() {
        val compress = VideoParams.Compress(targetSizeMb = 1)
        val source = info.copy(durationMs = 180_000)
        assertEquals(3, compress.minimumSizeMb(source))
        assertEquals(1, compress.minimumSizeMb(source.copy(audioTracks = emptyList())))
        assertEquals(
            1,
            compress.copy(settings = VideoExportParams(removeAudio = true)).minimumSizeMb(source)
        )
        assertEquals(
            8,
            compress.copy(settings = VideoExportParams(audioBitrate = 320)).minimumSizeMb(source)
        )
    }

    @Test
    fun compressionUsesEachSourceBitrateUntilOverridden() {
        val compress = VideoParams.Compress()
        assertEquals(320, compress.targetBitrate(info.copy(bitrate = 640)))
        assertEquals(2000, compress.targetBitrate(info.copy(bitrate = 9000)))
        assertEquals(2000, compress.targetBitrate(info.copy(bitrate = 0)))
        val custom = compress.copy(settings = VideoExportParams(bitrate = 3000))
        assertEquals(3000, custom.targetBitrate(info.copy(bitrate = 640)))
    }

    @Test
    fun switchingBackFromWebmWithoutOpusRestoresAudioPreference() {
        val compress = VideoParams.Compress(targetSizeMb = 1)
        listOf(false, true).forEach { removeAudio ->
            val original = VideoExportParams(removeAudio = removeAudio)
            val webm = original.withCodec(
                codec = VideoCodec.Vp9,
                audioSupported = false
            )
            assertTrue(webm.mute)
            assertEquals(1028, compress.copy(settings = webm).targetBitrate(info))

            val mp4 = webm.withCodec(
                codec = VideoCodec.Avc,
                audioSupported = true
            )
            assertEquals(removeAudio, mp4.mute)
            assertEquals(
                compress.copy(settings = original).targetBitrate(info),
                compress.copy(settings = mp4).targetBitrate(info)
            )
        }
    }

    @Test
    fun targetBitrateReservesAudioAndContainerSpace() {
        val compress = VideoParams.Compress(
            targetSizeMb = 1,
            settings = VideoExportParams(audioBitrate = 128)
        )
        assertEquals(900, compress.targetBitrate(info))
        assertEquals(1028, compress.targetBitrate(info.copy(audioTracks = emptyList())))
        assertEquals(
            1028,
            compress.copy(settings = compress.settings.copy(removeAudio = true)).targetBitrate(info)
        )
    }
}