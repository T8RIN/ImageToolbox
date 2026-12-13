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

package com.t8rin.documentscanner

import android.app.Activity
import android.app.Instrumentation
import android.content.Intent
import android.content.IntentFilter
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.graphics.PointF
import android.net.Uri
import android.os.SystemClock
import android.provider.MediaStore
import android.widget.ImageButton
import androidx.core.content.FileProvider
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.t8rin.documentscanner.constants.DocumentScannerExtra
import com.t8rin.documentscanner.models.Quad
import com.t8rin.documentscanner.ui.ImageCropView
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

@RunWith(AndroidJUnit4::class)
class DocumentScannerActivityTest {

    @Test
    fun importedImagesCanBeCroppedInSelectionOrderWithoutOpeningCamera() {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val context = instrumentation.targetContext
        val camera = instrumentation.addMonitor(
            IntentFilter(MediaStore.ACTION_IMAGE_CAPTURE),
            Instrumentation.ActivityResult(Activity.RESULT_CANCELED, null),
            true
        )
        val sourceFiles = mutableListOf<File>()
        val croppedFiles = mutableListOf<File>()
        try {
            val uris = listOf(Color.RED, Color.BLUE).mapTo(arrayListOf()) { color ->
                val file = File.createTempFile("scanner_input_", ".png", context.cacheDir)
                sourceFiles.add(file)
                Bitmap.createBitmap(160, 128, Bitmap.Config.ARGB_8888).apply {
                    eraseColor(color)
                    file.outputStream().use { compress(Bitmap.CompressFormat.PNG, 100, it) }
                    recycle()
                }
                FileProvider.getUriForFile(
                    context,
                    "${context.packageName}.DocumentScannerFileProvider",
                    file
                )
            }
            val intent = Intent(context, DocumentScannerActivity::class.java)
                .putParcelableArrayListExtra(DocumentScannerExtra.EXTRA_IMAGE_URIS, uris)

            ActivityScenario.launchActivityForResult<DocumentScannerActivity>(intent)
                .use { scanner ->
                    acceptCrop(scanner) { imageView ->
                        val bounds = imageView.imagePreviewBounds
                        imageView.setCropper(
                            Quad(
                                PointF(40f, 24f),
                                PointF(120f, 24f),
                                PointF(140f, 104f),
                                PointF(20f, 104f)
                            )
                                .mapOriginalToPreviewImageCoordinates(bounds, bounds.height() / 128)
                        )
                    }
                    acceptCrop(scanner) {}

                    val result = scanner.result
                    assertEquals(0, camera.hits)
                    assertEquals(Activity.RESULT_OK, result.resultCode)
                    assertNull(result.resultData.getStringExtra("error"))
                    result.resultData.getStringArrayListExtra("croppedImageResults").orEmpty()
                        .mapTo(croppedFiles) { File(checkNotNull(Uri.parse(it).path)) }
                    assertEquals(2, croppedFiles.size)

                    val first = BitmapFactory.decodeFile(croppedFiles[0].absolutePath)
                    val second = BitmapFactory.decodeFile(croppedFiles[1].absolutePath)
                    try {
                        assertTrue(first.width in 79..81)
                        assertTrue(first.height in 81..83)
                        assertTrue(Color.red(first.getPixel(40, 40)) > 240)
                        assertTrue(Color.blue(second.getPixel(40, 40)) > 240)
                        assertTrue(sourceFiles.all(File::exists))
                    } finally {
                        first.recycle()
                        second.recycle()
                    }
                }
        } finally {
            instrumentation.removeMonitor(camera)
            (sourceFiles + croppedFiles).forEach { it.delete() }
        }
    }

    private fun acceptCrop(
        scanner: ActivityScenario<DocumentScannerActivity>,
        adjustCrop: (ImageCropView) -> Unit
    ) {
        val deadline = SystemClock.uptimeMillis() + 5_000
        var accepted = false
        do {
            scanner.onActivity { activity ->
                val doneButton =
                    activity.findViewById<ImageButton>(R.id.complete_document_scan_button)
                if (doneButton.isEnabled) {
                    adjustCrop(activity.findViewById(R.id.image_view))
                    accepted = doneButton.performClick()
                }
            }
            if (accepted) return
            SystemClock.sleep(20)
        } while (SystemClock.uptimeMillis() < deadline)
        assertTrue("Cropper did not open", accepted)
    }

    @Test
    fun successfulCameraResultWithoutImageReturnsError() {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val camera = instrumentation.addMonitor(
            IntentFilter(MediaStore.ACTION_IMAGE_CAPTURE),
            Instrumentation.ActivityResult(Activity.RESULT_OK, null),
            true
        )
        try {
            val intent = Intent(
                instrumentation.targetContext,
                DocumentScannerActivity::class.java
            )
            ActivityScenario.launchActivityForResult<DocumentScannerActivity>(intent)
                .use { scanner ->
                    val result = scanner.result

                    assertEquals(1, camera.hits)
                    assertEquals(Activity.RESULT_OK, result.resultCode)
                    assertTrue(
                        result.resultData.getStringExtra("error")
                            .orEmpty()
                            .contains("unable to read captured image: Unable to decode image")
                    )
                    assertNull(result.resultData.getStringArrayListExtra("croppedImageResults"))
                }
        } finally {
            instrumentation.removeMonitor(camera)
        }
    }
}