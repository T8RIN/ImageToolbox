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

import com.tom_roush.pdfbox.Loader
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.pdmodel.PDPage
import com.tom_roush.pdfbox.pdmodel.PDPageContentStream
import com.tom_roush.pdfbox.pdmodel.PDResources
import com.tom_roush.pdfbox.pdmodel.common.PDStream
import com.tom_roush.pdfbox.pdmodel.graphics.color.PDDeviceGray
import com.tom_roush.pdfbox.pdmodel.graphics.image.PDImageXObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayOutputStream

class PdfUtilsTest {

    @Test
    fun `split keeps only images drawn on selected pages with shared resources`() {
        val output = ByteArrayOutputStream()
        PDDocument().use { source ->
            val shared = PDResources()
            repeat(3) { index ->
                val page = PDPage().apply { resources = shared }
                source.addPage(page)
                val image = PDImageXObject(
                    source,
                    byteArrayOf(index.toByte()).inputStream(),
                    null,
                    1,
                    1,
                    8,
                    PDDeviceGray.INSTANCE
                )
                PDPageContentStream(source, page).use { it.drawImage(image, 0f, 0f) }
            }
            PDDocument().use { target ->
                target.importPagesForSplit(listOf(source.getPage(0), source.getPage(2)))
                target.save(output)
            }
            assertEquals(3, shared.xObjectNames.count())
        }

        Loader.loadPDF(output.toByteArray()).use { result ->
            assertEquals(2, result.numberOfPages)
            result.pages.forEachIndexed { index, page ->
                val name = page.resources.xObjectNames.single()
                val image = page.resources.getXObject(name) as PDImageXObject
                assertEquals(index * 2, image.createInputStream().use { it.read() })
            }
        }
    }

    @Test
    fun `appended page content resets inherited graphics state`() {
        PDDocument().use { document ->
            val page = PDPage()
            document.addPage(page)
            page.setContents(
                PDStream(document).apply {
                    createOutputStream().use {
                        it.write("BT 3 Tr ET".encodeToByteArray())
                    }
                }
            )

            document.writePage(page) {
                moveTo(0f, 0f)
                lineTo(1f, 1f)
                stroke()
            }

            val streams = page.contentStreams.asSequence().map { stream ->
                stream.createInputStream().use { it.readBytes().decodeToString() }
            }.toList()

            assertEquals(3, streams.size)
            assertTrue(streams.first().contains("q"))
            assertTrue(streams.last().startsWith("Q"))
        }
    }
}