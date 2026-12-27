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

import com.t8rin.imagetoolbox.feature.video_tools.domain.model.CameraPath.Sample
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.PI

class CameraPathTest {

    @Test
    fun smoothingAndInterpolationStopAtSceneChanges() = runBlocking {
        val path = CameraPath(
            listOf(
                Sample(
                    timeUs = 0,
                    x = 0f,
                    y = 0f,
                    angle = 0f,
                    scene = 0
                ),
                Sample(
                    timeUs = 100_000,
                    x = 0.2f,
                    y = 0f,
                    angle = 0f,
                    scene = 0
                ),
                Sample(
                    timeUs = 200_000,
                    x = 0f,
                    y = 0f,
                    angle = 0f,
                    scene = 0
                ),
                Sample(
                    timeUs = 250_000,
                    x = 0f,
                    y = 0f,
                    angle = 0f,
                    scene = 1
                )
            )
        ).smooth(
            windowMs = 500,
            aspect = 1f
        )

        val start = path.at(0).x
        val middle = path.at(100_000).x
        assertTrue(start > 0f)
        assertTrue(middle < -0.1f)
        assertEquals((start + middle) / 2, path.at(50_000).x, 0.0001f)
        assertEquals(start, path.at(225_000).x, 0.0001f)
        assertEquals(0f, path.at(250_000).x, 0.0001f)
        assertEquals(path.samples.last(), path.at(300_000))
    }

    @Test
    fun smoothingPreservesAnUnevenlySampledPanAtBothEnds() = runBlocking {
        val timestamps = listOf(0L, 33_333, 100_000, 144_000, 216_000, 254_000, 318_000, 700_000)
        val path = CameraPath(
            timestamps.map { timeUs ->
                val distance = timeUs / 4_000_000f
                Sample(
                    timeUs = timeUs,
                    x = distance,
                    y = -distance,
                    angle = distance / 3,
                    scene = 0
                )
            }
        ).smooth(
            windowMs = 500,
            aspect = 0.5625f
        )

        for (sample in path.samples) {
            assertEquals(0f, sample.x, 0.00001f)
            assertEquals(0f, sample.y, 0.00001f)
            assertEquals(0f, sample.angle, 0.00001f)
        }
        assertEquals(1f, path.cropScale(0.5625f), 0.00001f)
    }

    @Test
    fun smoothingRemovesShakeWithoutSuppressingThePan() = runBlocking {
        val samples = List(60) { index ->
            val shake = if (index % 2 == 0) 0.01f else -0.01f
            Sample(
                timeUs = index * 33_333L,
                x = index * 0.002f + shake,
                y = 0f,
                angle = 0f,
                scene = 0
            )
        }
        val path = CameraPath(samples).smooth(
            windowMs = 500,
            aspect = 1.5f
        )
        for (index in 8..51) {
            val sample = samples[index]
            assertEquals(index * 0.002f, sample.x + path.at(sample.timeUs).x, 0.0005f)
        }
    }

    @Test
    fun correctionsFollowTheCurrentFrameAxesAfterARoll() = runBlocking {
        val samples = List(31) { index ->
            val shake = if (index % 2 == 0) 0.01f else -0.01f
            Sample(
                timeUs = index * 33_333L,
                x = shake,
                y = 0f,
                angle = (PI / 2).toFloat(),
                scene = 0
            )
        }
        val path = CameraPath(samples).smooth(
            windowMs = 500,
            aspect = 1.5f
        )
        val correction = path.samples[15]
        assertEquals(0f, correction.x, 0.00001f)
        assertEquals(-samples[15].x * 1.5f, correction.y, 0.0005f)
        assertEquals(0f, correction.angle, 0.00001f)
    }

    @Test
    fun cropAccountsForRotationAndBothAxes() {
        val still = Sample(
            timeUs = 0,
            x = 0f,
            y = 0f,
            angle = 0f,
            scene = 0
        )
        assertEquals(1f, CameraPath(listOf(still)).cropScale(2f), 0f)
        val motion = CameraPath(
            listOf(
                still.copy(
                    x = -0.05f,
                    y = 0.05f,
                    angle = -0.1f
                )
            )
        )
        assertTrue(motion.cropScale(2f) > 1.3f)
        assertEquals(motion.cropScale(0.5f), motion.cropScale(2f), 0.0001f)
    }
}