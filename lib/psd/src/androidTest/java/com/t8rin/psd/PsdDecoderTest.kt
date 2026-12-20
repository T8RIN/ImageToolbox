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

import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.Rect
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
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.io.ByteArrayOutputStream
import java.io.DataOutputStream
import java.io.File
import java.nio.ByteBuffer
import java.util.zip.DeflaterOutputStream

class PsdDecoderTest {
    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private val loader = ImageLoader.Builder(context).build()

    @After
    fun tearDown() = loader.shutdown()

    @Test
    fun writtenLayersRetainNamesAndClipAtCanvasEdges() {
        val file = File.createTempFile("layers", ".psb", context.cacheDir)
        try {
            val writer =
                PsdWriter(2, 1, depth = 16, mode = PsdWriter.ColorMode.Grayscale, psb = true)
            val samples = PsdWriter.Channel(shortArrayOf(0, -1, 0))
            for (compression in PsdWriter.Compression.entries) {
                val layer = PsdWriter.Layer(
                    name = "Слой 🌄",
                    bounds = Rect(-1, 0, 2, 1),
                    channels = listOf(samples),
                    compression = compression
                )
                writer.write(file, layers = listOf(layer))
                val document = PsdDocument.read(file)
                assertEquals(false, document.hasComposite)
                val result = document.layers.single()
                assertEquals(layer.name, result.name)
                val canvas = FloatArray(2)
                result.channels.getValue(0).copyTo(canvas, width = 2, left = result.bounds.left)
                assertEquals(listOf(1f, 0f), canvas.toList())
            }
        } finally {
            file.delete()
        }
    }

    @Test
    fun writtenSpotChannelDoesNotReplaceTransparency() {
        val file = File.createTempFile("spot", ".psd", context.cacheDir)
        try {
            val red = PsdWriter.Channel(byteArrayOf(-1, 0))
            val green = PsdWriter.Channel(byteArrayOf(0, -1))
            val empty = PsdWriter.Channel(byteArrayOf(0, 0))
            val spot = PsdWriter.ExtraChannel("Краска", empty, PsdDocument.ExtraChannel.Mode.Spot)
            PsdWriter(2, 1).write(
                file = file,
                composite = listOf(red, green, empty),
                extraChannels = listOf(spot)
            )
            val document = PsdDocument.read(file)
            assertNull(document.transparencyChannel)
            assertEquals(spot.name, document.extraChannels.single().name)
            assertEquals(spot.mode, document.extraChannels.single().mode)
            val bitmap = checkNotNull(decode(file.readBytes()))
            assertEquals(Color.RED, bitmap[0, 0])
            assertEquals(Color.GREEN, bitmap[1, 0])
        } finally {
            file.delete()
        }
    }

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
    fun mergedGrayAndCmykRemoveWhiteBeforeConversion() {
        val gray = image(channels = 2, alpha = true, mode = 1) {
            write(byteArrayOf(127, -1, -128, 0))
        }
        val cmyk = image(channels = 5, alpha = true, mode = 4) {
            write(byteArrayOf(127, -1, -1, -1, -1, -1, -1, 127, -128, -128))
        }
        val grayBitmap = checkNotNull(decode(gray))
        val cmykBitmap = checkNotNull(decode(cmyk))
        assertEquals(Color.argb(128, 0, 0, 0), grayBitmap[0, 0])
        assertEquals(Color.TRANSPARENT, grayBitmap[1, 0])
        assertEquals(Color.argb(128, 0, 255, 255), cmykBitmap[0, 0])
        assertEquals(Color.argb(128, 0, 0, 0), cmykBitmap[1, 0])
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
                writeInt(0)
                writeInt(16)
                descriptor("null", 2)
                writeInt(14)
                writeBytes("masterFXSwitchbool")
                writeBoolean(master)
                writeInt(0)
                writeBytes("SoFiObjc")
                descriptor("SoFi", 3)
                writeInt(0)
                writeBytes("enabbool")
                writeBoolean(enabled)
                writeInt(0)
                writeBytes("Md  enum")
                writeInt(0)
                writeBytes("BlnM")
                writeInt(0)
                writeBytes("Nrml")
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

        fun checkStyle(data: ByteArray, expected: Int, blend: String = "norm") {
            val bitmap = styledLayer(data, blend)
            assertEquals(Color.TRANSPARENT, bitmap[0, 0])
            assertEquals(expected, bitmap[1, 0])
        }

        val red = Color.argb(128, 255, 0, 0)
        val green = Color.argb(128, 0, 255, 0)
        checkStyle(style(master = true, enabled = true), green)
        checkStyle(style(master = true, enabled = true), green, blend = "mul ")
        checkStyle(style(master = false, enabled = true), red)
        checkStyle(style(master = true, enabled = false), red)
        checkStyle(style(master = true, enabled = true).copyOf(30), red)
    }

    @Test
    fun noiseGradientRespectsSeedRoughnessAndColorLimits() {
        fun overlay(
            seed: Int,
            transparency: Boolean,
            alpha: Int,
            roughness: Int = 2048,
            restrict: Boolean = false
        ): Int {
            val data = ByteArrayOutputStream().apply {
                with(DataOutputStream(this)) {
                    writeInt(0)
                    writeInt(16)
                    descriptor("null", 1)
                    writeInt(0)
                    writeBytes("GrFlObjc")
                    descriptor("GrFl", 3)
                    writeInt(0)
                    writeBytes("enabbool")
                    writeBoolean(true)
                    writeInt(0)
                    writeBytes("Md  enum")
                    writeInt(0)
                    writeBytes("BlnM")
                    writeInt(0)
                    writeBytes("Nrml")
                    writeInt(0)
                    writeBytes("GradObjc")
                    descriptor("Grdn", 8)
                    for ([key, value] in listOf("GrdF" to "ClNs", "ClrS" to "RGBC")) {
                        writeInt(0)
                        writeBytes("${key}enum")
                        writeInt(0)
                        writeBytes(key)
                        writeInt(0)
                        writeBytes(value)
                    }
                    writeInt(0)
                    writeBytes("RndSlong")
                    writeInt(seed)
                    writeInt(0)
                    writeBytes("Smthlong")
                    writeInt(roughness)
                    writeInt(0)
                    writeBytes("VctCbool")
                    writeBoolean(restrict)
                    writeInt(0)
                    writeBytes("ShTrbool")
                    writeBoolean(transparency)
                    for (key in listOf("Mnm ", "Mxm ")) {
                        writeInt(0)
                        writeBytes("${key}VlLs")
                        writeInt(4)
                        repeat(3) {
                            writeBytes("long")
                            writeInt(if (key == "Mnm ") 0 else 100)
                        }
                        writeBytes("long")
                        writeInt(alpha)
                    }
                }
            }
            return styledLayer(data.toByteArray())[1, 0]
        }

        // The visible pixel samples column 24 of the 32-pixel Photoshop ramps.
        // Allow for dithering and the layer's 50% opacity.
        fun checkColor(expected: Int, actual: Int) {
            assertEquals(128, Color.alpha(actual))
            assertEquals(Color.red(expected).toDouble(), Color.red(actual).toDouble(), 2.0)
            assertEquals(Color.green(expected).toDouble(), Color.green(actual).toDouble(), 2.0)
            assertEquals(Color.blue(expected).toDouble(), Color.blue(actual).toDouble(), 2.0)
        }

        checkColor(Color.rgb(245, 216, 132), overlay(9052369, false, 100))
        checkColor(Color.rgb(255, 255, 134), overlay(9052369, false, 100, 4096))
        checkColor(Color.rgb(235, 196, 129), overlay(9052369, false, 100, 4096, restrict = true))
        checkColor(Color.rgb(193, 177, 130), overlay(9052369, true, 100, restrict = true))
        val color = overlay(123, false, 100)
        assertEquals(color, overlay(123, true, 100))
        assertNotEquals(color, overlay(456, false, 100))
        assertEquals(Color.argb(128, 255, 0, 0), overlay(123, true, 0))
    }

    @Test
    fun blurKernelsKeepTransparentColorsOutOfVisiblePixels() {
        val data = ByteArrayOutputStream().apply {
            with(DataOutputStream(this)) {
                writeInt(16)
                descriptor("null", 0)
            }
        }
        val effect = checkNotNull(PsdDescriptor.read(ByteBuffer.wrap(data.toByteArray())))
        fun blur(key: String): IntArray {
            val pixels = IntArray(9) { 0x0000ff00 }
            pixels[4] = Color.RED
            PsdFilter(pixels, 3, 3, 1.0, effect).apply(key, 0)
            return pixels
        }

        val cross = blur("Blr ")
        assertEquals(0, cross[0])
        assertEquals(Color.argb(32, 255, 0, 0), cross[1])
        assertEquals(Color.argb(128, 255, 0, 0), cross[4])
        val more = blur("BlrM")
        assertEquals(Color.argb(18, 255, 0, 0), more[0])
        assertEquals(Color.argb(36, 255, 0, 0), more[4])
    }

    @Test
    fun hiddenColorsUseNearestVisiblePixelWithoutChangingAlpha() {
        val pixels = IntArray(15)
        pixels[0] = Color.RED
        pixels[4] = Color.BLUE
        pixels[12] = Color.argb(1, 0, 255, 0)
        pixels.extendColors(5, 3)
        assertEquals(0x00ff0000, pixels[1])
        assertEquals(0x000000ff, pixels[3])
        assertEquals(0x0000ff00, pixels[7])
        assertEquals(0x0000ff00, pixels[2])
        assertEquals(Color.argb(1, 0, 255, 0), pixels[12])
        assertEquals(Color.RED, pixels[0])

        val tied = intArrayOf(Color.RED, 0, 0, Color.BLUE)
        tied.extendColors(2, 2)
        assertEquals(0x00ff0000, tied[2])
        assertEquals(0x000000ff, tied[1])
    }

    @Test
    fun fibersFillCanvasUnlessSeededAndKeepTheSamePatternOnReplay() {
        fun render(seed: Int?): IntArray {
            val data = ByteArrayOutputStream().apply {
                with(DataOutputStream(this)) {
                    writeInt(16)
                    descriptor("Fbrs", if (seed == null) 0 else 1)
                    if (seed != null) {
                        writeInt(0)
                        writeBytes("RndSlong")
                        writeInt(seed)
                    }
                }
            }
            val effect = checkNotNull(PsdDescriptor.read(ByteBuffer.wrap(data.toByteArray())))
            val pixels = IntArray(16) { Color.argb(it * 17, 0, 0, 0) }
            PsdFilter(pixels, 4, 4, 1.0, effect).apply("Fbrs", 0)
            return pixels
        }

        val fill = render(null)
        val seeded = render(17)
        for (i in seeded.indices) {
            assertEquals(255, Color.alpha(fill[i]))
            assertEquals(i * 17, Color.alpha(seeded[i]))
        }
        assertEquals(seeded.toList(), render(17).toList())
        assertNotEquals(seeded.toList(), render(18).toList())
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
    fun colorBalanceUsesChannelGammaAndPreservesLayerAlpha() {
        val balance = ByteArrayOutputStream().apply {
            DataOutputStream(this).use {
                it.write(ByteArray(6))
                it.writeShort(100)
                it.writeShort(-100)
                it.writeShort(0)
                it.write(ByteArray(6))
                it.writeBoolean(true)
                it.writeByte(0)
            }
        }
        val layers = maskedLayer(maximumRed = 255, red = 128, balance = balance.toByteArray())
        val bitmap = checkNotNull(decode(image(layers = layers) {}))
        val color = bitmap[1, 0]
        assertEquals(128, Color.alpha(color))
        assertEquals(181.0, Color.red(color).toDouble(), 1.0)
        assertEquals(0, Color.green(color))
        assertEquals(0, Color.blue(color))
        assertEquals(Color.TRANSPARENT, bitmap[0, 0])
    }

    @Test
    fun blendIfSplitSliderFadesSourceBeforeLayerOpacity() {
        // Pure red has a composite slider value of 76.
        for (range in listOf(0x009affff, 0x4c4dffff, 0x00004b4c)) {
            val layers = maskedLayer(sourceRange = range)
            val bitmap = checkNotNull(decode(image(layers = layers) {}))
            assertEquals(Color.TRANSPARENT, bitmap[0, 0])
            assertEquals(64.0, Color.alpha(bitmap[1, 0]).toDouble(), 1.0)
        }
    }

    private fun DataOutputStream.descriptor(type: String, count: Int) {
        writeInt(0)
        writeInt(0)
        writeBytes(type)
        writeInt(count)
    }

    private fun styledLayer(data: ByteArray, blend: String = "norm"): Bitmap {
        val block = ByteArrayOutputStream().apply {
            with(DataOutputStream(this)) {
                writeBytes("8BIMlfx2")
                writeInt(data.size)
                write(data)
                if (data.size % 2 != 0) writeByte(0)
            }
        }
        val layers = maskedLayer(block.toByteArray(), blend = blend)
        return checkNotNull(decode(image(layers = layers) {}))
    }

    private fun maskedLayer(
        extra: ByteArray = byteArrayOf(),
        sourceRange: Int? = null,
        maximumRed: Int? = null,
        blend: String = "norm",
        red: Int = 255,
        balance: ByteArray? = null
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
                    writeBytes("8BIM$blend")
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
                        writeInt(40 + (balance?.size ?: 0))
                        writeInt(0)
                        writeInt(16)
                        writeInt(0xffff)
                        writeInt(0xffff)
                        writeInt(0xffff)
                        writeShort(0)
                        writeShort(maximumRed * 257)
                        writeInt(0)
                        writeBytes(if (balance == null) "8BIMnvrt" else "8BIMblnc")
                        writeInt(balance?.size ?: 0)
                        if (balance != null) write(balance)
                    }
                    writeInt(red * 257)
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