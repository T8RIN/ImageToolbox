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

package com.t8rin.psd

import android.graphics.Color
import androidx.core.graphics.get
import androidx.test.platform.app.InstrumentationRegistry
import coil3.ImageLoader
import coil3.decode.DataSource
import coil3.decode.ImageSource
import coil3.fetch.SourceFetchResult
import coil3.request.Options
import coil3.size.Scale
import coil3.size.Size
import coil3.toBitmap
import com.t8rin.psd.coil.PsdDecoder
import kotlinx.coroutines.runBlocking
import okio.Buffer
import okio.FileSystem
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.io.ByteArrayOutputStream
import java.io.DataOutputStream
import java.util.zip.DeflaterOutputStream

class PsdDecoderTest {
    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private val loader = ImageLoader.Builder(context).build()

    @After
    fun tearDown() = loader.shutdown()

    @Test
    fun extraChannelIsNotTransparency() {
        val psd = image(channels = 4) {
            write(byteArrayOf(-1, 0, 0, -1, 0, 0, 0, 0))
        }
        val bitmap = checkNotNull(decode(psd))
        assertEquals(Color.RED, bitmap[0, 0])
        assertEquals(Color.GREEN, bitmap[1, 0])
    }

    @Test
    fun mergedAlphaRemovesWhiteMatteAndSkipsLayers() {
        val psd = image(channels = 4, alpha = true) {
            write(byteArrayOf(-1, -1, 127, -1, 127, -1, -128, 0))
        }
        val bitmap = checkNotNull(decode(psd))
        assertEquals(Color.argb(128, 255, 0, 0), bitmap[0, 0])
        assertEquals(Color.TRANSPARENT, bitmap[1, 0])
    }

    @Test
    fun psbPackBitsHandlesNoOpAndRejectsOverlongRuns() {
        val psb = image(version = 2, compression = 1) {
            repeat(3) { writeInt(3) }
            for (value in listOf(255, 0, 255)) write(byteArrayOf(-128, -1, value.toByte()))
        }
        assertEquals(Color.MAGENTA, checkNotNull(decode(psb))[1, 0])
        psb[psb.size - 2] = -2
        assertNull(decode(psb))
    }

    @Test
    fun zipPredictionRestoresSixteenBitDeltasAndWraparound() {
        val psd = image(depth = 16, compression = 3) {
            writeShort(65535)
            writeShort(1)
            writeShort(0)
            writeShort(65535)
            writeInt(0)
        }
        val bitmap = checkNotNull(decode(psd))
        assertEquals(Color.RED, bitmap[0, 0])
        assertEquals(Color.GREEN, bitmap[1, 0])
    }

    @Test
    fun floatingPointPredictionRestoresBytePlanes() {
        val psd = image(depth = 32, compression = 3) {
            write(byteArrayOf(63, -63, -128, -128, 0, 0, 0, 0))
            writeLong(0)
            write(byteArrayOf(0, 63, -63, -128, -128, 0, 0, 0))
        }
        val bitmap = checkNotNull(decode(psd))
        assertEquals(Color.RED, bitmap[0, 0])
        assertEquals(Color.BLUE, bitmap[1, 0])
    }

    @Test
    fun zipPreviewAveragesAdjacentSamples() {
        val psd = image(compression = 2) { write(byteArrayOf(-1, 0, 0, -1, 0, 0)) }
        val bitmap = checkNotNull(decode(psd, Size(1, 1)))
        assertEquals(1, bitmap.width)
        assertEquals(Color.rgb(128, 128, 0), bitmap[0, 0])
        assertNull(decode(psd.copyOf(30)))
    }

    @Test
    fun linearRgbRemovesWhiteMatteButPreservesOpacity() {
        val psd = image(channels = 4, depth = 32, alpha = true) {
            repeat(3) {
                writeFloat(0.5f)
                writeFloat(1f)
            }
            writeFloat(0.5f)
            writeFloat(1f)
        }
        val bitmap = checkNotNull(decode(psd))
        assertEquals(Color.argb(128, 0, 0, 0), bitmap[0, 0])
        assertEquals(Color.WHITE, bitmap[1, 0])
    }

    @Test
    fun independentChannelsShowTheFirstPlate() {
        val psd = image(mode = 7) { write(byteArrayOf(0, -1, -1, 0, 0, 0)) }
        val bitmap = checkNotNull(decode(psd))
        assertEquals(Color.BLACK, bitmap[0, 0])
        assertEquals(Color.WHITE, bitmap[1, 0])
    }

    @Test
    fun indexedPreviewNeverAveragesPaletteIndices() {
        val palette = ByteArray(768).apply {
            this[0] = -1
            this[257] = -1
            this[514] = -1
        }
        val psd = image(mode = 2, channels = 1, palette = palette) {
            write(byteArrayOf(0, 2))
        }
        assertEquals(Color.RED, checkNotNull(decode(psd))[0, 0])
        assertEquals(Color.BLUE, checkNotNull(decode(psd, Size(1, 1)))[0, 0])
    }

    @Test
    fun layerWithoutCompositeRespectsMaskBoundsAndOpacity() {
        val bitmap = checkNotNull(decode(image(layers = maskedLayer()) {}))
        assertEquals(Color.TRANSPARENT, bitmap[0, 0])
        assertEquals(Color.argb(128, 255, 0, 0), bitmap[1, 0])
    }

    @Test
    fun colorOverlayRespectsStyleSwitchMaskAndLayerOpacity() {
        fun style(master: Boolean, enabled: Boolean) = ByteArrayOutputStream().apply {
            with(DataOutputStream(this)) {
                fun descriptor(type: String, count: Int) {
                    writeInt(0)
                    writeInt(0)
                    writeBytes(type)
                    writeInt(count)
                }

                writeInt(0)
                writeInt(16)
                descriptor("null", 2)
                writeInt(14)
                writeBytes("masterFXSwitchbool")
                writeBoolean(master)
                writeInt(0)
                writeBytes("SoFiObjc")
                descriptor("SoFi", 2)
                writeInt(0)
                writeBytes("enabbool")
                writeBoolean(enabled)
                writeInt(0)
                writeBytes("Clr Objc")
                descriptor("RGBC", 3)
                for (key in listOf("Rd  ", "Grn ", "Bl  ")) {
                    writeInt(0)
                    writeBytes("${key}doub")
                    writeDouble(if (key == "Grn ") 255.0 else 0.0)
                }
            }
        }.toByteArray()

        fun checkStyle(data: ByteArray, expected: Int) {
            val block = ByteArrayOutputStream().apply {
                with(DataOutputStream(this)) {
                    writeBytes("8BIMlfx2")
                    writeInt(data.size)
                    write(data)
                    if (data.size % 2 != 0) writeByte(0)
                }
            }
            val bitmap = checkNotNull(decode(image(layers = maskedLayer(block.toByteArray())) {}))
            assertEquals(Color.TRANSPARENT, bitmap[0, 0])
            assertEquals(expected, bitmap[1, 0])
        }

        val red = Color.argb(128, 255, 0, 0)
        checkStyle(style(master = true, enabled = true), Color.argb(128, 0, 255, 0))
        checkStyle(style(master = false, enabled = true), red)
        checkStyle(style(master = true, enabled = false), red)
        checkStyle(style(master = true, enabled = true).copyOf(30), red)
    }

    @Test
    fun adjustmentPreservesAlphaAndHonorsUnderlyingBlendIf() {
        fun adjusted(maximumRed: Int): Int {
            val layers = maskedLayer(maximumRed = maximumRed)
            val bitmap = checkNotNull(decode(image(layers = layers) {}))
            assertEquals(Color.TRANSPARENT, bitmap[0, 0])
            return bitmap[1, 0]
        }

        assertEquals(Color.argb(128, 255, 0, 0), adjusted(0))
        assertEquals(Color.argb(128, 0, 255, 255), adjusted(255))
    }

    @Test
    fun blendIfSplitSliderFadesSourceBeforeLayerOpacity() {
        val layers = maskedLayer(sourceRange = 0x009affff)
        val bitmap = checkNotNull(decode(image(layers = layers) {}))
        assertEquals(Color.TRANSPARENT, bitmap[0, 0])
        assertEquals(64.0, Color.alpha(bitmap[1, 0]).toDouble(), 1.0)
    }

    private fun maskedLayer(
        extra: ByteArray = byteArrayOf(),
        sourceRange: Int? = null,
        maximumRed: Int? = null
    ): ByteArray =
        ByteArrayOutputStream().apply {
            DataOutputStream(this).use {
                with(it) {
                    writeShort(if (maximumRed == null) 1 else 2)
                    writeInt(0)
                    writeInt(0)
                    writeInt(1)
                    writeInt(2)
                    writeShort(4)
                    for (id in listOf(0, 1, 2, -2)) {
                        writeShort(id)
                        writeInt(if (id == -2) 3 else 4)
                    }
                    writeBytes("8BIMnorm")
                    writeByte(128)
                    write(ByteArray(3))
                    writeInt(32 + extra.size + if (sourceRange == null) 0 else 8)
                    writeInt(20)
                    writeInt(0)
                    writeInt(1)
                    writeInt(1)
                    writeInt(2)
                    writeInt(0)
                    writeInt(if (sourceRange == null) 0 else 8)
                    if (sourceRange != null) {
                        writeInt(sourceRange)
                        writeInt(0xffff)
                    }
                    writeInt(0)
                    write(extra)
                    if (maximumRed != null) {
                        write(ByteArray(18))
                        writeBytes("8BIMnorm")
                        writeByte(255)
                        write(ByteArray(3))
                        writeInt(40)
                        writeInt(0)
                        writeInt(16)
                        writeInt(0xffff)
                        writeInt(0xffff)
                        writeInt(0xffff)
                        writeShort(0)
                        writeShort(maximumRed * 257)
                        writeInt(0)
                        writeBytes("8BIMnvrt")
                        writeInt(0)
                    }
                    writeInt(65535)
                    writeInt(0)
                    writeInt(0)
                    writeShort(0)
                    writeByte(255)
                    writeByte(0)
                }
            }
        }.toByteArray()

    private fun decode(bytes: ByteArray, size: Size = Size.ORIGINAL) = runBlocking {
        ImageSource(Buffer().write(bytes), FileSystem.SYSTEM).use { source ->
            PsdDecoder.Factory().create(
                result = SourceFetchResult(source, null, DataSource.MEMORY),
                options = Options(context, size = size, scale = Scale.FIT),
                imageLoader = loader
            )?.decode()?.image?.toBitmap()
        }
    }

    private fun image(
        version: Int = 1,
        channels: Int = 3,
        depth: Int = 8,
        compression: Int = 0,
        alpha: Boolean = false,
        mode: Int = 3,
        palette: ByteArray = byteArrayOf(),
        layers: ByteArray? = null,
        pixels: DataOutputStream.() -> Unit
    ): ByteArray = ByteArrayOutputStream().apply {
        val stream = DataOutputStream(this)
        with(stream) {
            writeBytes("8BPS")
            writeShort(version)
            write(ByteArray(6))
            writeShort(channels)
            writeInt(1)
            writeInt(2)
            writeShort(depth)
            writeShort(mode)
            writeInt(palette.size)
            write(palette)
            writeInt(0)
            if (layers != null) {
                writeInt(layers.size + 8)
                writeInt(layers.size)
                write(layers)
                writeInt(0)
                return@apply
            }
            if (version == 2) writeLong(0)
            else if (alpha) {
                writeInt(10)
                writeInt(2)
                writeShort(-1)
                writeInt(0)
            } else writeInt(0)
            writeShort(compression)
            if (compression >= 2) {
                DataOutputStream(DeflaterOutputStream(this)).use { it.pixels() }
            } else pixels()
        }
    }.toByteArray()
}