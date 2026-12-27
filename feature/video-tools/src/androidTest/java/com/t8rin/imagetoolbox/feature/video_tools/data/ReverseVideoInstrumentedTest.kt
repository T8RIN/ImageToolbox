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

import android.content.Context
import androidx.core.net.toUri
import androidx.test.platform.app.InstrumentationRegistry
import com.t8rin.imagetoolbox.core.utils.initAppContext
import com.t8rin.imagetoolbox.feature.video_tools.data.codec.MediaDecoder
import com.t8rin.imagetoolbox.feature.video_tools.data.codec.VideoEncoder
import com.t8rin.imagetoolbox.feature.video_tools.data.codec.decodePcm
import com.t8rin.imagetoolbox.feature.video_tools.data.frames.ReverseVideo
import com.t8rin.imagetoolbox.feature.video_tools.data.input.videoInfo
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoParams
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import java.io.File
import java.nio.ByteOrder
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin

internal val videoTestContext: Context =
    InstrumentationRegistry.getInstrumentation().targetContext.apply {
        initAppContext()
    }

internal suspend fun Context.createTestVideo(
    withAudio: Boolean = true,
    width: Int = 320,
    height: Int = 240,
    durationMs: Int = 2_000,
    fps: Int = 10,
    rotation: Int = 0,
    variableFrameRate: Boolean = false,
    firstFrameMs: Int = 0,
    luma: ((frame: Int, x: Int, y: Int) -> Int)? = null
): File = withContext(Dispatchers.IO) {
    val file = File.createTempFile("video-input", ".mp4", cacheDir)
    val rate = 48_000
    val audio = if (withAudio) {
        VideoEncoder.Audio(
            sampleRate = rate,
            channels = 2,
            read = { start, frames, buffer ->
                buffer.order(ByteOrder.nativeOrder())
                repeat(frames) {
                    val time = (start + it).toDouble() / rate
                    val frequency = if (time * 2000 < durationMs) 300 else 900
                    buffer.putShort((12_000 * sin(2 * PI * frequency * time)).toInt().toShort())
                    buffer.putShort((12_000 * sin(2 * PI * 600 * time)).toInt().toShort())
                }
            }
        )
    } else null

    try {
        VideoEncoder(
            output = file,
            width = width,
            height = height,
            frameRate = fps,
            bitrate = 700_000,
            rotation = rotation,
            audio = audio
        ).use { encoder ->
            val durationUs = durationMs * 1000L
            val frames = (durationUs * fps / 1_000_000).toInt()
            repeat(frames) { frame ->
                val delayUs = when {
                    frame == 0 -> firstFrameMs * 1000L
                    variableFrameRate && frame % 2 == 1 -> 250_000L / fps
                    else -> 0L
                }
                encoder.queue(
                    ptsUs = frame * 1_000_000L / fps + delayUs,
                    draw = { image ->
                        image.planes.forEachIndexed { index, plane ->
                            val divisor = if (index == 0) 1 else 2
                            val value = if (index == 0) 24 + 200 * frame / frames else 128
                            val buffer = plane.buffer
                            for (y in 0 until height / divisor) {
                                for (x in 0 until width / divisor) {
                                    buffer.put(
                                        y * plane.rowStride + x * plane.pixelStride,
                                        if (index == 0 && luma != null) luma(frame, x, y).toByte()
                                        else value.toByte()
                                    )
                                }
                            }
                        }
                    }
                )
            }
            encoder.finish(durationUs)
        }
        file
    } catch (throwable: Throwable) {
        file.delete()
        throw throwable
    }
}

class ReverseVideoInstrumentedTest {

    private val context = videoTestContext

    @Test
    fun stopsReadingAudioAtVideoEnd() = runBlocking {
        val input = context.createTestVideo()
        try {
            var lastTimeUs = 0L
            decodePcm(
                input = input.toUri(),
                track = 0,
                endUs = 1_000_000,
                onFormat = { _, _ -> },
                onBuffer = { _, timeUs -> lastTimeUs = timeUs }
            )
            assertTrue(lastTimeUs in 950_000L until 1_000_000L)
        } finally {
            input.delete()
        }
    }

    @Test
    fun cancellationReleasesPcmAndAllowsRetry() = runBlocking {
        fun pcmFiles() = context.cacheDir.listFiles().orEmpty()
            .filter { it.name.startsWith("audio") && it.extension == "pcm" }.toSet()

        val input = context.createTestVideo()
        val output = File.createTempFile("reverse-cancel", ".mp4", context.cacheDir)
        val before = pcmFiles()
        try {
            val job = launch {
                ReverseVideo.export(
                    input = input.toUri(),
                    params = VideoParams.Reverse(),
                    output = output,
                    onProgress = {
                        if (it >= 0.5f) cancel()
                    }
                )
                fail("Cancelled export completed")
            }
            job.join()
            assertTrue(job.isCancelled)
            assertEquals(before, pcmFiles())

            ReverseVideo.export(
                input = input.toUri(),
                params = VideoParams.Reverse(),
                output = output,
                onProgress = {}
            )
            assertEquals(20, frames(output).first.size)
        } finally {
            input.delete()
            output.delete()
        }
    }

    @Test
    fun reversesVideoIntervalsAndAudioWithoutSwappingChannels() = runBlocking {
        val input = context.createTestVideo(variableFrameRate = true)
        val output = File.createTempFile("reverse-video", ".mp4", context.cacheDir)
        try {
            ReverseVideo.export(
                input = input.toUri(),
                params = VideoParams.Reverse(),
                output = output,
                onProgress = {}
            )
            val [times, levels] = frames(output)
            assertEquals(20, levels.size)
            assertTrue(levels.first() > 190 && levels.last() < 45)
            assertTrue(levels.zipWithNext().all { [before, after] -> before > after })
            times.forEachIndexed { i, ptsUs ->
                val expectedUs = i * 100_000L - if (i % 2 == 1) 25_000L else 0L
                assertTrue("frame $i at $ptsUs", abs(ptsUs - expectedUs) < 2_000)
            }
            assertAudioOrder(
                file = output,
                reversed = true
            )
        } finally {
            input.delete()
            output.delete()
        }
    }

    @Test
    fun repeatsBoomerangWithoutReversingAudio() = runBlocking {
        val input = context.createTestVideo()
        val output = File.createTempFile("boomerang", ".mp4", context.cacheDir)
        try {
            ReverseVideo.export(
                input = input.toUri(),
                params = VideoParams.Reverse(
                    boomerang = true,
                    repeats = 2,
                    reverseAudio = false
                ),
                output = output,
                onProgress = {}
            )
            val [times, levels] = frames(output)
            assertEquals(80, times.size)
            repeat(2) {
                val start = it * 40
                assertTrue(levels[start] < 45)
                assertTrue(levels[start + 19] > 190)
                assertTrue(levels[start + 39] < 45)
            }
            assertAudioOrder(
                file = output,
                reversed = false,
                startUs = 2_000_000
            )
        } finally {
            input.delete()
            output.delete()
        }
    }

    @Test
    fun pausesOnlyBetweenCompleteBoomerangsAndHoldsLastFrameInSilence() = runBlocking {
        val input = context.createTestVideo(durationMs = 500)
        val output = File.createTempFile("boomerang-pauses", ".mp4", context.cacheDir)
        try {
            ReverseVideo.export(
                input = input.toUri(),
                params = VideoParams.Reverse(
                    boomerang = true,
                    repeats = 2,
                    loopPauseMs = 400,
                    holdEndMs = 600
                ),
                output = output,
                onProgress = {}
            )
            val [times, levels] = frames(output)
            assertEquals(20, times.size)
            assertTrue(abs(times[5] - 500_000L) < 2_000)
            assertTrue(abs(times[10] - 1_400_000L) < 2_000)
            assertTrue(levels[9] < 45 && levels.last() < 45)
            assertTrue(abs(output.toUri().videoInfo().durationMs - 3_000) < 60)
            var gap = -1
            var tail = -1
            var second = -1
            decodePcm(
                input = output.toUri(),
                track = 0,
                onFormat = { _, _ -> },
                onBuffer = { buffer, ptsUs ->
                    while (buffer.hasRemaining()) {
                        val sample = abs(buffer.short.toInt())
                        when (ptsUs) {
                            in 1_100_000..1_300_000 -> gap = maxOf(gap, sample)
                            in 1_500_000..2_300_000 -> second = maxOf(second, sample)
                            in 2_500_000..2_900_000 -> tail = maxOf(tail, sample)
                        }
                    }
                }
            )
            assertTrue(
                "gap=$gap second=$second tail=$tail",
                gap in 0..200 && second > 5000 && tail in 0..200
            )
        } finally {
            input.delete()
            output.delete()
        }
    }

    @Test
    fun repeatsForwardWithoutChangingRotation() = runBlocking {
        val input = context.createTestVideo(
            withAudio = false,
            rotation = 90
        )
        val output = File.createTempFile("video-loop", ".mp4", context.cacheDir)
        try {
            ReverseVideo.export(
                input = input.toUri(),
                params = VideoParams.Reverse(
                    reverse = false,
                    repeats = 2
                ),
                output = output,
                onProgress = {}
            )
            val info = output.toUri().videoInfo()
            assertEquals(90, info.rotation)
            assertEquals(240, info.width)
            assertEquals(320, info.height)
            assertTrue(info.audioTracks.isEmpty())
            val [times, levels] = frames(output)
            assertEquals(40, times.size)
            assertTrue(abs(times[20] - 2_000_000L) < 2_000)
            levels.chunked(20).forEach { pass ->
                assertTrue(pass.zipWithNext().all { [before, after] -> before < after })
            }
        } finally {
            input.delete()
            output.delete()
        }
    }

    @Test
    fun reversesAcrossDecodeWindowsWithoutLosingFrames() = runBlocking {
        val input = context.createTestVideo(
            withAudio = false,
            width = 160,
            height = 120,
            durationMs = 5_000,
            fps = 20
        )
        val output = File.createTempFile("reverse-blocks", ".mp4", context.cacheDir)
        try {
            ReverseVideo.export(
                input = input.toUri(),
                params = VideoParams.Reverse(),
                output = output,
                onProgress = {}
            )
            val [times, levels] = frames(output)
            assertEquals(100, times.size)
            times.forEachIndexed { index, time ->
                assertTrue(abs(time - index * 50_000L) < 2_000)
                assertTrue(abs(levels[index] - (222 - 2 * index)) < 10)
            }
        } finally {
            input.delete()
            output.delete()
        }
    }

    private suspend fun frames(file: File): Pair<List<Long>, List<Int>> {
        val times = mutableListOf<Long>()
        val levels = mutableListOf<Int>()
        MediaDecoder(
            input = file.toUri(),
            video = true
        ).use { decoder ->
            decoder.frames(
                startUs = 0,
                endUs = Long.MAX_VALUE,
                onFrame = { image, ptsUs ->
                    times += ptsUs
                    levels += image.planes[0].buffer.get(0).toInt() and 0xff
                }
            )
        }
        return times to levels
    }

    private suspend fun assertAudioOrder(file: File, reversed: Boolean, startUs: Long = 0) {
        val crossings = IntArray(2)
        var afterCut = 0
        var previous = 0
        decodePcm(
            input = file.toUri(),
            track = 0,
            onFormat = { rate, channels ->
                assertEquals(48_000, rate)
                assertEquals(2, channels)
            },
            onBuffer = { buffer, ptsUs ->
                val time = ptsUs - startUs
                val half = (time / 1_000_000).toInt()
                var frame = 0
                while (buffer.hasRemaining()) {
                    val sample = buffer.short.toInt()
                    buffer.short
                    if (sample > 0 && previous <= 0) {
                        if (half in 0..1 && time % 1_000_000 in 200_000..800_000) crossings[half]++
                        val sampleUs = time + frame * 1_000_000L / 48_000
                        if (sampleUs in 1_010_000L until 1_040_000L) afterCut++
                    }
                    previous = sample
                    frame++
                }
            }
        )
        val faster = if (reversed) 0 else 1
        assertTrue(crossings[faster] > 450)
        assertTrue(crossings[1 - faster] in 140..220)
        val expected = if (reversed) 9 else 27
        assertTrue("crossings after cut = $afterCut", abs(afterCut - expected) <= 3)
    }
}
