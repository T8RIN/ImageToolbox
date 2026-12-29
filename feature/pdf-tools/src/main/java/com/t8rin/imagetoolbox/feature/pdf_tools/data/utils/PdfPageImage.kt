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

package com.t8rin.imagetoolbox.feature.pdf_tools.data.utils

import com.t8rin.exif.ExifInterface
import com.t8rin.exif.copyJpegWithoutMetadata
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.pdmodel.graphics.image.JPEGFactory
import com.tom_roush.pdfbox.pdmodel.graphics.image.PDImageXObject
import com.tom_roush.pdfbox.util.Matrix
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.InputStream

internal fun PDDocument.readPdfJpeg(input: InputStream): PdfPageImage {
    val bytes = object : ByteArrayOutputStream() {
        fun inputStream() = ByteArrayInputStream(buf, 0, count)
    }
    val [orientation, profile] = bytes.buffered().use(input::copyJpegWithoutMetadata)
    val image = JPEGFactory.createFromStream(this, bytes.inputStream())
    if (profile != null) {
        image.setColorProfile(
            document = this,
            icc = profile
        )
    }
    return PdfPageImage(
        image = image,
        orientation = orientation
    )
}

internal class PdfPageImage(
    val image: PDImageXObject,
    orientation: Int = ExifInterface.ORIENTATION_NORMAL
) {
    private val rotated =
        orientation in ExifInterface.ORIENTATION_TRANSPOSE..ExifInterface.ORIENTATION_ROTATE_270
    val width = if (rotated) image.height.toFloat() else image.width.toFloat()
    val height = if (rotated) image.width.toFloat() else image.height.toFloat()

    val matrix = when (orientation) {
        ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> Matrix(-width, 0f, 0f, height, width, 0f)
        ExifInterface.ORIENTATION_ROTATE_180 -> Matrix(-width, 0f, 0f, -height, width, height)
        ExifInterface.ORIENTATION_FLIP_VERTICAL -> Matrix(width, 0f, 0f, -height, 0f, height)
        ExifInterface.ORIENTATION_TRANSPOSE -> Matrix(0f, -height, -width, 0f, width, height)
        ExifInterface.ORIENTATION_ROTATE_90 -> Matrix(0f, -height, width, 0f, 0f, height)
        ExifInterface.ORIENTATION_TRANSVERSE -> Matrix(0f, height, width, 0f, 0f, 0f)
        ExifInterface.ORIENTATION_ROTATE_270 -> Matrix(0f, height, -width, 0f, width, 0f)
        else -> Matrix(width, 0f, 0f, height, 0f, 0f)
    }
}