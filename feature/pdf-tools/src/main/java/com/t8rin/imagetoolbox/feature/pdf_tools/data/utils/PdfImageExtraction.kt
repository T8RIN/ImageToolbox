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

import android.graphics.Bitmap
import com.t8rin.imagetoolbox.core.data.saving.io.StreamReadable
import com.t8rin.imagetoolbox.core.data.utils.computeFromReadable
import com.t8rin.imagetoolbox.core.domain.model.HashingType
import com.t8rin.imagetoolbox.core.utils.putEntry
import com.tom_roush.pdfbox.contentstream.PDContentStream
import com.tom_roush.pdfbox.contentstream.operator.Operator
import com.tom_roush.pdfbox.contentstream.operator.OperatorName
import com.tom_roush.pdfbox.cos.COSDictionary
import com.tom_roush.pdfbox.cos.COSName
import com.tom_roush.pdfbox.pdfparser.PDFStreamParser
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.pdmodel.PDResources
import com.tom_roush.pdfbox.pdmodel.graphics.form.PDFormXObject
import com.tom_roush.pdfbox.pdmodel.graphics.image.PDImage
import com.tom_roush.pdfbox.pdmodel.graphics.image.PDImageXObject
import com.tom_roush.pdfbox.pdmodel.graphics.image.PDInlineImage
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import java.io.ByteArrayOutputStream
import java.io.DataInputStream
import java.io.IOException
import java.io.InputStream
import java.security.DigestOutputStream
import java.security.MessageDigest
import java.util.zip.ZipOutputStream

private val ImageFilters = listOf(
    COSName.DCT_DECODE.name,
    COSName.DCT_DECODE_ABBREVIATION.name,
    COSName.JPX_DECODE.name
)

private val PdfWhitespace = byteArrayOf(0, 9, 10, 12, 13, 32)

private fun PDImage.encodedStream(): InputStream {
    if (this !is PDInlineImage) return createInputStream(ImageFilters)

    val bytes = data
    val end = bytes.indexOfLast { it !in PdfWhitespace }
    return if (end > 0 && bytes[end - 1] == 0xff.toByte() && bytes[end] == 0xd9.toByte()) {
        bytes.inputStream(0, end + 1)
    } else bytes.inputStream()
}

private inline fun <T> decodeInlineImage(block: () -> T): T? = try {
    block()
} catch (_: IOException) {
    null
}

internal suspend fun PDDocument.extractImages(zip: ZipOutputStream): Boolean {
    val seen = mutableSetOf<String>()
    for (image in getAllImages()) {
        currentCoroutineContext().ensureActive()
        if (image.isEmpty) continue

        val name = "extracted_${seen.size}"
        val suffix = image.suffix
        if ((suffix == "jpg" || suffix == "jpx") &&
            !image.cosObject.containsKey(COSName.SMASK) &&
            !image.cosObject.containsKey(COSName.MASK)
        ) {
            val hash = HashingType.MD5.computeFromReadable(StreamReadable(image.encodedStream()))
            if (!seen.add(hash)) continue

            val input = DataInputStream(image.encodedStream().buffered())
            input.use {
                val extension = if (suffix == "jpg") "jpg" else {
                    input.mark(4)
                    val signature = input.readInt()
                    input.reset()
                    if (signature == 0xff4fff51.toInt()) "j2k" else "jp2"
                }
                zip.putEntry(
                    name = "$name.$extension",
                    input = input
                )
            }
        } else {
            if (image.width <= 0 || image.height <= 0) continue

            val data = ByteArrayOutputStream()
            val digest = MessageDigest.getInstance(HashingType.MD5.digest)
            val bitmap = if (image is PDInlineImage) {
                decodeInlineImage { image.image } ?: continue
            } else image.image
            try {
                DigestOutputStream(data, digest).use {
                    if (!bitmap.compress(Bitmap.CompressFormat.PNG, 100, it)) continue
                }
            } finally {
                bitmap.recycle()
            }
            if (!seen.add(digest.digest().toHexString())) continue

            zip.putEntry(
                name = "$name.png",
                write = data::writeTo
            )
        }
    }
    return seen.isNotEmpty()
}

internal fun PDDocument.getAllImages(): Sequence<PDImage> = sequence {
    val images = mutableSetOf<COSDictionary>()
    val forms = mutableSetOf<Pair<COSDictionary, COSDictionary>>()

    suspend fun SequenceScope<PDImage>.readImages(
        content: PDContentStream,
        resources: PDResources?
    ) {
        val parser = PDFStreamParser(content)
        try {
            var previous: Any? = null
            while (true) {
                val token = parser.parseNextToken() ?: break
                if (token is Operator) {
                    when (token.name) {
                        OperatorName.BEGIN_INLINE_IMAGE -> {
                            val data = token.imageData ?: continue
                            if (data.isEmpty()) continue
                            val image = decodeInlineImage {
                                PDInlineImage(token.imageParameters, data, resources)
                            } ?: continue
                            yield(image)
                        }

                        OperatorName.DRAW_OBJECT -> {
                            val name = previous as? COSName ?: continue
                            val obj = resources?.getXObject(name) ?: continue
                            when (obj) {
                                is PDImageXObject -> if (images.add(obj.cosObject)) yield(obj)
                                is PDFormXObject -> {
                                    val nested = obj.resources ?: resources
                                    if (forms.add(obj.cosObject to nested.cosObject)) {
                                        readImages(
                                            content = obj,
                                            resources = nested
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
                previous = token
            }
        } finally {
            parser.close()
        }
    }

    for (page in pages) {
        readImages(
            content = page,
            resources = page.resources
        )
    }
}