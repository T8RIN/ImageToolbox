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

package com.t8rin.crop.advanced.task

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.graphics.ColorSpace
import android.graphics.RectF
import android.net.Uri
import androidx.core.graphics.createBitmap
import androidx.core.graphics.get
import androidx.core.graphics.set
import androidx.core.net.toUri
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.filters.SdkSuppress
import androidx.test.platform.app.InstrumentationRegistry
import com.t8rin.crop.advanced.callback.BitmapCropCallback
import com.t8rin.crop.advanced.model.CropParameters
import com.t8rin.crop.advanced.model.ExifInfo
import com.t8rin.crop.advanced.model.ImageState
import com.t8rin.crop.advanced.util.BitmapLoadUtils
import com.t8rin.exif.ExifInterface
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import java.io.File

@RunWith(AndroidJUnit4::class)
class BitmapCropTaskTest {

    private val context = InstrumentationRegistry.getInstrumentation().targetContext

    @get:Rule
    val folder = TemporaryFolder(context.cacheDir)

    private val source = Bitmap.createBitmap(
        IntArray(16 * 12) { index -> Color.rgb(index % 16, index / 16, index) },
        16,
        12,
        Bitmap.Config.ARGB_8888
    )

    @After
    fun tearDown() {
        source.recycle()
    }

    @Test
    fun croppedRegionMatchesOriginalPixelsForAllExifOrientations() {
        assertCrop(ExifInterface.ORIENTATION_NORMAL) { x, y -> source[x, y] }
        assertCrop(ExifInterface.ORIENTATION_FLIP_HORIZONTAL) { x, y -> source[15 - x, y] }
        assertCrop(ExifInterface.ORIENTATION_ROTATE_180) { x, y -> source[15 - x, 11 - y] }
        assertCrop(ExifInterface.ORIENTATION_FLIP_VERTICAL) { x, y -> source[x, 11 - y] }
        assertCrop(ExifInterface.ORIENTATION_TRANSPOSE) { x, y -> source[y, x] }
        assertCrop(ExifInterface.ORIENTATION_ROTATE_90) { x, y -> source[y, 11 - x] }
        assertCrop(ExifInterface.ORIENTATION_TRANSVERSE) { x, y -> source[15 - y, 11 - x] }
        assertCrop(ExifInterface.ORIENTATION_ROTATE_270) { x, y -> source[15 - y, x] }
    }

    @Test
    fun horizontalFlipPrecedesUserRotation() {
        assertCrop(ExifInterface.ORIENTATION_NORMAL, flip = true, rotation = 90) { x, y ->
            source[15 - y, 11 - x]
        }
        assertCrop(ExifInterface.ORIENTATION_TRANSPOSE, flip = true, rotation = 270) { x, y ->
            source[x, y]
        }
    }

    @Test
    fun readsMirroredExifFromJpegHeader() {
        val jpeg = folder.newFile("source.jpg")
        jpeg.outputStream().use { source.compress(Bitmap.CompressFormat.JPEG, 100, it) }
        val orientation = ExifInterface.ORIENTATION_TRANSVERSE
        ExifInterface(jpeg.path).apply {
            setAttribute(ExifInterface.TAG_ORIENTATION, orientation.toString())
            saveAttributes()
        }
        assertEquals(orientation, BitmapLoadUtils.getExifOrientation(context, jpeg.toUri()))
    }

    @Test
    @SdkSuppress(minSdkVersion = 26)
    fun mirroredCropRetainsDisplayP3Profile() {
        val p3 = createBitmap(
            16,
            12,
            Bitmap.Config.ARGB_8888,
            colorSpace = ColorSpace.get(ColorSpace.Named.DISPLAY_P3)
        )
        p3.eraseColor(Color.BLACK)
        p3[11, 2] = Color.WHITE
        try {
            val result = crop(bitmap = p3, flip = true)
            try {
                assertTrue(result.colorSpace?.isWideGamut == true)
                assertEquals(Color.WHITE, result[0, 0])
                assertEquals(Color.BLACK, result[5, 3])
            } finally {
                result.recycle()
            }
        } finally {
            p3.recycle()
        }
    }

    @Test
    fun cancelledCropLeavesNoOutput() {
        val output = File(folder.root, "cancelled.png")
        assertThrows(CancellationException::class.java) {
            crop(output = output, cancel = true)
        }
        assertFalse(output.exists())
    }

    private fun assertCrop(
        orientation: Int,
        flip: Boolean = false,
        rotation: Int = 0,
        expected: (Int, Int) -> Int
    ) {
        val result = crop(orientation = orientation, flip = flip, rotation = rotation)
        try {
            assertEquals(6, result.width)
            assertEquals(4, result.height)
            repeat(result.height) { y ->
                repeat(result.width) { x ->
                    assertEquals(
                        "EXIF $orientation at ($x, $y)",
                        expected(x + 4, y + 2),
                        result[x, y]
                    )
                }
            }
        } finally {
            result.recycle()
        }
    }

    private fun crop(
        bitmap: Bitmap = source,
        orientation: Int = ExifInterface.ORIENTATION_NORMAL,
        flip: Boolean = false,
        rotation: Int = 0,
        output: File = folder.newFile(),
        cancel: Boolean = false
    ): Bitmap = runBlocking {
        val input = folder.newFile()
        input.outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }

        val exif = ExifInfo(orientation)
        val sideways = (exif.degrees + rotation) % 180 == 90
        val bounds = if (sideways) RectF(0f, 0f, 6f, 8f) else RectF(0f, 0f, 8f, 6f)
        val result = CompletableDeferred<CropBounds>()
        val task = BitmapCropTask(
            viewBitmap = bitmap,
            imageState = ImageState(RectF(2f, 1f, 5f, 3f), bounds, 0.5f, rotation.toFloat()),
            cropParameters = CropParameters(input.path, output.path, exif, rotation, flip),
            cropCallback = object : BitmapCropCallback {
                override fun onBitmapCropped(
                    resultUri: Uri,
                    offsetX: Int,
                    offsetY: Int,
                    imageWidth: Int,
                    imageHeight: Int
                ) {
                    result.complete(CropBounds(offsetX, offsetY, imageWidth, imageHeight))
                }

                override fun onCropFailure(t: Throwable) {
                    result.completeExceptionally(t)
                }
            },
            fixedAspectRatio = false
        )
        if (cancel) task.cancel()
        task.execute()

        assertEquals(CropBounds(4, 2, 6, 4), withTimeout(10_000) { result.await() })
        checkNotNull(BitmapFactory.decodeFile(output.path))
    }
}