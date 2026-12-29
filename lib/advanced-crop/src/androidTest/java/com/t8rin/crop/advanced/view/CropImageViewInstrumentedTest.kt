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

package com.t8rin.crop.advanced.view

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Matrix
import android.graphics.Paint
import androidx.core.graphics.createBitmap
import androidx.core.graphics.get
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.android.awaitFrame
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class CropImageViewInstrumentedTest {

    private val context = InstrumentationRegistry.getInstrumentation().targetContext

    @Test
    fun rapidFlipsKeepTheCropMatrixAndRenderTheLastDirection() = runBlocking(Dispatchers.Main) {
        val source = createBitmap(600, 400)
        source.eraseColor(Color.RED)
        Canvas(source).drawRect(300f, 0f, 600f, 400f, Paint().apply { color = Color.BLUE })
        val view = CropImageView(context).apply {
            setImageBitmap(source)
            layout(0, 0, source.width, source.height)
        }
        val original = view.currentImageMatrix
        val preview = createBitmap(view.width, view.height)

        for (taps in listOf(5, 2, 3)) {
            repeat(taps) {
                val flipped = !view.isImageFlipHorizontally
                view.applyTargetTransform(0f, 0, flipped, 1.5f, false)
                awaitFrame()
                awaitFrame()
                assertEquals(flipped, view.isImageFlipHorizontally)
                assertEquals(original, view.currentImageMatrix)
            }
            view.prepareForCrop()
            preview.eraseColor(Color.TRANSPARENT)
            view.draw(Canvas(preview))
            assertEquals(
                if (view.isImageFlipHorizontally) Color.BLUE else Color.RED,
                preview[1, 200]
            )
            assertEquals(
                if (view.isImageFlipHorizontally) Color.RED else Color.BLUE,
                preview[598, 200]
            )
        }
    }

    @Test
    fun flipDuringQuarterTurnCropsTheRequestedOrientation() = runBlocking(Dispatchers.Main) {
        val source = createBitmap(400, 400)
        source.eraseColor(Color.RED)
        Canvas(source).drawRect(0f, 200f, 400f, 400f, Paint().apply { color = Color.BLUE })
        val view = CropImageView(context).apply {
            setImageBitmap(source)
            layout(0, 0, source.width, source.height)
        }

        view.applyTargetTransform(0f, -90, false, 1f, false)
        awaitFrame()
        awaitFrame()
        assertEquals(-90f, view.currentAngle, 0.001f)

        view.applyTargetTransform(0f, 90, true, 1f, false)
        view.prepareForCrop()
        assertEquals(90f, view.currentAngle, 0.001f)
        val preview = createBitmap(view.width, view.height)
        view.draw(Canvas(preview))
        assertEquals(Color.BLUE, preview[1, 200])
        assertEquals(Color.RED, preview[398, 200])
    }

    @Test
    fun flippingSidewaysTwicePreservesZoomPanAndFineRotation() = runBlocking(Dispatchers.Main) {
        val view = CropImageView(context).apply {
            setImageBitmap(createBitmap(400, 400))
            layout(0, 0, 400, 400)
            sourceRotationDegrees = 90
            setImageMatrix(Matrix().apply {
                setScale(2f, 2f, 200f, 200f)
                postRotate(107f, 200f, 200f)
                postTranslate(15f, -10f)
            })
        }
        val before = FloatArray(9).also { view.currentImageMatrix.getValues(it) }

        view.applyTargetTransform(17f, -90, true, 1f, false)
        awaitFrame()
        awaitFrame()
        assertEquals(-73f, view.currentAngle, 0.001f)
        assertEquals(2f, view.currentScale, 0.001f)

        view.applyTargetTransform(17f, 90, false, 1f, false)
        view.cancelAllAnimations()
        val after = FloatArray(9).also { view.currentImageMatrix.getValues(it) }
        assertArrayEquals(before, after, 0.001f)
    }
}