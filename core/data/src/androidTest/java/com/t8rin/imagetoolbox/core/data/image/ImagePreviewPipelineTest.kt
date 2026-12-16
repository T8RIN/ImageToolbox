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

package com.t8rin.imagetoolbox.core.data.image

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorSpace
import android.graphics.Gainmap
import android.graphics.ImageDecoder
import android.graphics.Paint
import androidx.core.graphics.createBitmap
import androidx.core.graphics.get
import androidx.core.graphics.set
import androidx.test.filters.SdkSuppress
import androidx.test.platform.app.InstrumentationRegistry
import coil3.Extras
import coil3.decode.DataSource
import coil3.decode.ImageSource
import coil3.fetch.SourceFetchResult
import coil3.request.Options
import coil3.request.bitmapConfig
import coil3.size.Size
import coil3.toBitmap
import com.awxkee.jxlcoder.JxlCoder
import com.t8rin.imagetoolbox.core.data.coil.HeifDecoder
import com.t8rin.imagetoolbox.core.domain.coroutines.DispatchersHolder
import com.t8rin.imagetoolbox.core.domain.image.ImageCompressor
import com.t8rin.imagetoolbox.core.domain.image.ImageGetter
import com.t8rin.imagetoolbox.core.domain.image.ImageScaler
import com.t8rin.imagetoolbox.core.domain.image.ImageTransformer
import com.t8rin.imagetoolbox.core.domain.image.model.ImageFormat
import com.t8rin.imagetoolbox.core.domain.image.model.ImageInfo
import com.t8rin.imagetoolbox.core.domain.image.model.ImageScaleMode
import com.t8rin.imagetoolbox.core.domain.image.model.Quality
import com.t8rin.imagetoolbox.core.domain.image.model.ResizeAnchor
import com.t8rin.imagetoolbox.core.domain.image.model.ResizeType
import com.t8rin.imagetoolbox.core.domain.model.Position
import com.t8rin.imagetoolbox.core.settings.domain.SettingsProvider
import com.t8rin.imagetoolbox.core.settings.domain.model.FilenameBehavior
import com.t8rin.imagetoolbox.core.settings.domain.model.SettingsState
import com.t8rin.tiff_coder.TiffCoder
import com.t8rin.trickle.Trickle
import com.t8rin.trickle.TrickleUtils.checkHasAlpha
import com.t8rin.trickle.VvcDecoder
import com.t8rin.trickle.colorProfile
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import okio.Buffer
import okio.ByteString.Companion.toByteString
import okio.FileSystem
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runners.model.MultipleFailureException
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.IOException
import java.lang.reflect.Proxy
import java.nio.ByteBuffer
import java.nio.IntBuffer

class ImagePreviewPipelineTest {
    private val bitmap = Bitmap.createBitmap(32, 32, Bitmap.Config.ARGB_8888).apply {
        eraseColor(0xff123456.toInt())
    }
    private val info = ImageInfo(width = 32, height = 32, imageFormat = ImageFormat.Png.Lossless)
    private val settings = object : SettingsProvider {
        override val settingsState = MutableStateFlow(
            SettingsState.Default.copy(
                generatePreviews = true,
                filenameBehavior = FilenameBehavior.None()
            )
        )

        override suspend fun getSettingsState() = settingsState.value
    }
    private val scaler = proxy<ImageScaler<Bitmap>> { _, args -> args[0] }
    private val transformer = proxy<ImageTransformer<Bitmap>> { _, args -> args[0] }
    private val realScaler = AndroidImageScaler(
        settings, transformer, proxy { name, _ -> error(name) }, Dispatchers
    )
    private val getter = proxy<ImageGetter<Bitmap>> { _, args ->
        val bytes = args[0] as ByteArray
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
    }

    @Test
    fun previewIsPublishedWhileSizeCalculationIsStillRunning() = runBlocking {
        val releaseSize = CompletableDeferred<Unit>()
        val preview = CompletableDeferred<Bitmap?>()
        val counts = mutableListOf<Int>()
        val creator = creator(FakeCompressor { releaseSize.await(); 123L })
        val job = launch {
            creator.createPreview(
                bitmap, info,
                onGetByteCount = { counts += it },
                onGetPreview = { preview.complete(it) })
        }
        assertSame(bitmap, withTimeout(5000) { preview.await() })
        assertTrue(job.isActive)
        releaseSize.complete(Unit)
        job.join()
        assertEquals(listOf(0, 123), counts)
    }

    @Test
    fun cancellingPreviewCancelsPendingSizeCalculation() = runBlocking {
        val started = CompletableDeferred<Unit>()
        val cancelled = CompletableDeferred<Unit>()
        val creator = creator(FakeCompressor {
            started.complete(Unit)
            try {
                awaitCancellation()
            } finally {
                cancelled.complete(Unit)
            }
        })
        val job =
            launch { creator.createPreview(bitmap, info, onGetByteCount = {}, onGetPreview = {}) }
        withTimeout(5000) { started.await() }
        job.cancelAndJoin()
        assertTrue(cancelled.isCompleted)
    }

    @Test
    fun previewWithoutSizeConsumerSkipsFullSizeEncodingAndBoundsLargeDimensions() = runBlocking {
        val compressor = FakeCompressor { error("Unused size calculation") }
        val creator = creator(compressor)
        assertNotNull(
            creator.createPreview(
                bitmap,
                info.copy(width = Int.MAX_VALUE, height = Int.MAX_VALUE)
            )
        )
        val encodedInfo = requireNotNull(compressor.encodedInfo)
        assertTrue(encodedInfo.width in 1..1500)
        assertTrue(encodedInfo.height in 1..1500)
    }

    @Test
    fun normalResizeDoesNotDecodeOriginalAndByteCountMatchesEncodedData() = runBlocking {
        val compressor = AndroidImageCompressor(
            context = InstrumentationRegistry.getInstrumentation().targetContext,
            imageTransformer = transformer,
            imageScaler = scaler,
            imageGetter = proxy { name, _ -> error("Unexpected source access: $name") },
            settingsProvider = settings,
            dispatchersHolder = Dispatchers
        )
        val imageInfo =
            info.copy(originalUri = "content://unused/source", resizeType = ResizeType.Flexible)
        val bytes = compressor.compressAndTransform(bitmap, imageInfo, { it }, true)
        assertEquals(bytes.size.toLong(), compressor.calculateImageSize(bitmap, imageInfo))
        assertTrue(bitmap.sameAs(BitmapFactory.decodeByteArray(bytes, 0, bytes.size)))
    }

    @Test
    fun disabledPreviewsStillReportSizeAndReturnNullPreview() = runBlocking {
        settings.settingsState.value = settings.settingsState.value.copy(generatePreviews = false)
        var previewCalled = false
        var size = 0
        creator(FakeCompressor { 321L }).createPreview(
            bitmap, info,
            onGetByteCount = { size = it },
            onGetPreview = { previewCalled = true; assertNull(it) }
        )
        assertTrue(previewCalled)
        assertEquals(321, size)
    }

    @Test
    fun overwriteKeepsOriginalFormatAndCropKeepsOriginalDimensions() = runBlocking {
        val original = Bitmap.createBitmap(64, 48, Bitmap.Config.ARGB_8888)
        settings.settingsState.value =
            settings.settingsState.value.copy(filenameBehavior = FilenameBehavior.Overwrite())
        var extensionReads = 0
        var crop: ResizeType.CenterCrop? = null
        val compressor = AndroidImageCompressor(
            context = InstrumentationRegistry.getInstrumentation().targetContext,
            imageTransformer = transformer,
            imageScaler = proxy { _, args ->
                crop = args[3] as ResizeType.CenterCrop
                args[0]
            },
            imageGetter = proxy { name, _ ->
                when (name) {
                    "getImage" -> original
                    "getExtension" -> {
                        extensionReads++; "png"
                    }

                    else -> error(name)
                }
            },
            settingsProvider = settings,
            dispatchersHolder = Dispatchers
        )
        try {
            val bytes = compressor.compressAndTransform(
                bitmap,
                info.copy(
                    originalUri = "content://source/image",
                    imageFormat = ImageFormat.Jpg,
                    resizeType = ResizeType.CenterCrop()
                ),
                { it }, true
            )
            val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size, options)
            assertEquals("image/png", options.outMimeType)
            assertEquals(1, extensionReads)
            assertEquals(64, crop?.originalSize?.width)
            assertEquals(48, crop?.originalSize?.height)
        } finally {
            original.recycle()
        }
    }

    @Test
    fun cancelledEncodingCannotPublishAStaleByteCount() = runBlocking {
        val started = CompletableDeferred<Unit>()
        val release = CompletableDeferred<Unit>()
        val sizes = java.util.concurrent.ConcurrentLinkedQueue<Int>()
        val old = launch {
            creator(FakeCompressor {
                started.complete(Unit)
                withContext(NonCancellable) { release.await() }
                111L
            }).createPreview(bitmap, info, onGetByteCount = { sizes.add(it) }, onGetPreview = {})
        }
        withTimeout(5_000) { started.await() }
        old.cancel()
        try {
            creator(FakeCompressor { 222L }).createPreview(
                bitmap, info, onGetByteCount = { sizes.add(it) }, onGetPreview = {}
            )
        } finally {
            release.complete(Unit)
            old.join()
        }
        assertEquals(listOf(0, 0, 222), sizes.toList())
    }

    @Test
    @SdkSuppress(minSdkVersion = 26)
    fun backgroundChecksPixelsEvenWhenAlphaFlagDisagrees() = runBlocking {
        val source = createBitmap(8, 8)
        try {
            source.eraseColor(Color.BLUE)
            assertTrue(source.hasAlpha())
            assertTrue(Trickle.drawColorBehind(source, Color.RED) === source)

            source[4, 4] = Color.TRANSPARENT
            source.setHasAlpha(false)
            assertTrue(source.checkHasAlpha())
            val flattened = Trickle.drawColorBehind(source, Color.RED)
            try {
                assertEquals(Color.RED, flattened[4, 4])
                assertEquals(Color.BLUE, flattened[0, 0])
                assertTrue(!source.hasAlpha())
            } finally {
                if (flattened !== source) flattened.recycle()
            }
        } finally {
            source.recycle()
        }
    }

    @Test
    fun flexibleResizeKeepsExactProportionsForEachAnchor() = runBlocking {
        val source = createBitmap(1080, 900)
        try {
            for (anchor in ResizeAnchor.entries) {
                val result = realScaler.scaleImage(
                    image = source,
                    width = 540,
                    height = 300,
                    resizeType = ResizeType.Flexible(anchor)
                )
                try {
                    when (anchor) {
                        ResizeAnchor.Default, ResizeAnchor.Max,
                        ResizeAnchor.Width, ResizeAnchor.LongSide -> {
                            assertEquals(anchor.name, 540, result.width)
                            assertEquals(anchor.name, 450, result.height)
                        }

                        ResizeAnchor.Min, ResizeAnchor.Height, ResizeAnchor.ShortSide -> {
                            assertEquals(anchor.name, 360, result.width)
                            assertEquals(anchor.name, 300, result.height)
                        }
                    }
                } finally {
                    if (result !== source) result.recycle()
                }
            }
        } finally {
            source.recycle()
        }
    }

    @Test
    fun fitWithSolidBackgroundSkipsBlurAndKeepsTheSelectedAnchor() = runBlocking {
        val source = createBitmap(8, 4).apply { eraseColor(Color.BLUE) }
        try {
            val fitted = realScaler.scaleImage(
                image = source,
                width = 8,
                height = 8,
                resizeType = ResizeType.Fit(
                    canvasColor = Color.RED,
                    position = Position.BottomRight
                )
            )
            try {
                assertEquals(8, fitted.height)
                assertEquals(Color.RED, fitted[0, 3])
                assertEquals(Color.BLUE, fitted[0, 4])
                assertEquals(Color.BLUE, fitted[7, 7])
            } finally {
                if (fitted !== source) fitted.recycle()
            }
        } finally {
            source.recycle()
        }
    }

    @Test
    fun fitAndCropFillTransparencyEvenWhenDimensionsMatch() = runBlocking {
        val source = createBitmap(4, 4).apply { eraseColor(Color.TRANSPARENT) }
        try {
            for (type in listOf(ResizeType.Fit(Color.RED), ResizeType.CenterCrop(Color.RED))) {
                val result = realScaler.scaleImage(source, 4, 4, type)
                try {
                    assertEquals(Color.RED, result[0, 0])
                    assertEquals(Color.TRANSPARENT, source[0, 0])
                } finally {
                    if (result !== source) result.recycle()
                }
            }
        } finally {
            source.recycle()
        }
    }

    @Test
    fun centerCropKeepsThePixelsAtTheSelectedAnchor() = runBlocking {
        val source = createBitmap(8, 6, hasAlpha = false)
        try {
            for (y in 0 until source.height) {
                for (x in 0 until source.width) {
                    source[x, y] = Color.rgb(x * 23, y * 31, 80)
                }
            }
            val offsets = mapOf(
                Position.TopLeft to (0 to 0),
                Position.Center to (2 to 1),
                Position.BottomRight to (4 to 2)
            )
            for ([position, offset] in offsets) {
                val cropped = realScaler.scaleImage(
                    image = source,
                    width = 4,
                    height = 4,
                    resizeType = ResizeType.CenterCrop(canvasColor = Color.WHITE, position = position)
                )
                try {
                    assertEquals(4, cropped.width)
                    assertEquals(4, cropped.height)
                    val [left, top] = offset
                    for (y in 0 until cropped.height) {
                        for (x in 0 until cropped.width) {
                            assertEquals("$position ($x, $y)", source[x + left, y + top], cropped[x, y])
                        }
                    }
                } finally {
                    if (cropped !== source) cropped.recycle()
                }
            }
        } finally {
            source.recycle()
        }
    }

    @Test
    fun centerCropFillsTransparentPixelsWithTheSelectedColor() = runBlocking {
        val source = createBitmap(8, 6).apply {
            eraseColor(Color.BLUE)
            this[4, 2] = Color.TRANSPARENT
        }
        try {
            val cropped = realScaler.scaleImage(
                image = source,
                width = 4,
                height = 4,
                resizeType = ResizeType.CenterCrop(
                    canvasColor = Color.RED,
                    position = Position.BottomRight
                )
            )
            try {
                assertEquals(4, cropped.width)
                assertEquals(4, cropped.height)
                assertEquals(Color.RED, cropped[0, 0])
                assertEquals(Color.BLUE, cropped[1, 0])
                assertEquals(Color.TRANSPARENT, source[4, 2])
            } finally {
                if (cropped !== source) cropped.recycle()
            }
        } finally {
            source.recycle()
        }
    }

    @Test
    @SdkSuppress(minSdkVersion = 36)
    fun largeResizeUsesSelectedKernelsAndExportsWideGamutHdr() = runBlocking {
        val p3 = ColorSpace.get(ColorSpace.Named.DISPLAY_P3)
        val source = createBitmap(6001, 4000, colorSpace = p3, hasAlpha = false).apply {
            eraseColor(Color.pack(.72f, .31f, .22f, 1f, p3))
            Canvas(this).drawRect(3000f, 0f, width.toFloat(), height.toFloat(), Paint().apply {
                color = Color.BLACK
            })
        }
        val map = createBitmap(600, 400, hasAlpha = false).apply {
            eraseColor(Color.BLACK)
            Canvas(this).drawRect(300f, 0f, 600f, 400f, Paint().apply { color = Color.WHITE })
        }
        source.gainmap = Gainmap(map).apply {
            setRatioMax(3f, 3.5f, 4f)
            displayRatioForFullHdr = 4f
        }
        val bilinear = realScaler.scaleImage(
            source, 300, 200, imageScaleMode = ImageScaleMode.Bilinear()
        )
        val lanczos = realScaler.scaleImage(
            source, 300, 200, imageScaleMode = ImageScaleMode.Lanczos3()
        )
        val magic = realScaler.scaleImage(
            source, 300, 200, imageScaleMode = ImageScaleMode.MagicKernelSharp2021
        )
        try {
            for (scaled in listOf(bilinear, lanczos, magic)) {
                assertEquals(300, scaled.width)
                assertEquals(200, scaled.height)
                assertEquals(p3, scaled.colorSpace)
            }
            assertFalse(
                "Lanczos3 and Bilinear must retain distinct pixels",
                bilinear.sameAs(lanczos)
            )
            assertFalse(
                "Magic Kernel Sharp and Bilinear must retain distinct pixels",
                bilinear.sameAs(magic)
            )
            assertFalse(
                "Magic Kernel Sharp and Lanczos3 must retain distinct pixels",
                lanczos.sameAs(magic)
            )

            assertColorExports(lanczos, checkGainmapPixels = true)
        } finally {
            for (scaled in listOf(bilinear, lanczos, magic)) {
                if (scaled !== source) {
                    scaled.gainmap?.gainmapContents?.takeIf { it !== map }?.recycle()
                    scaled.recycle()
                }
            }
            source.recycle()
            map.recycle()
        }
    }

    @Test
    fun upscalingPast24MegapixelsUsesSelectedKernel() = runBlocking {
        val source = createBitmap(16, 8, hasAlpha = false).apply {
            eraseColor(Color.GRAY)
            Canvas(this).drawRect(8f, 0f, 16f, 8f, Paint().apply { color = Color.BLACK })
        }
        try {
            val rows = listOf(ImageScaleMode.Bilinear(), ImageScaleMode.Lanczos3()).map { mode ->
                val scaled = realScaler.scaleImage(source, 6001, 4000, imageScaleMode = mode)
                try {
                    assertEquals(6001, scaled.width)
                    assertEquals(4000, scaled.height)
                    IntArray(scaled.width).also {
                        scaled.getPixels(it, 0, scaled.width, 0, scaled.height / 2, scaled.width, 1)
                    }
                } finally {
                    if (scaled !== source) scaled.recycle()
                }
            }
            assertFalse(
                "Lanczos3 and Bilinear must retain distinct pixels",
                rows[0].contentEquals(rows[1])
            )
        } finally {
            source.recycle()
        }
    }

    @Test
    @SdkSuppress(minSdkVersion = 26)
    fun largeResizeKeepsExtendedRangePixels() = runBlocking {
        val colorSpace = ColorSpace.get(ColorSpace.Named.LINEAR_EXTENDED_SRGB)
        val source = createBitmap(6001, 4000, Bitmap.Config.RGBA_F16, false, colorSpace).apply {
            eraseColor(Color.pack(1.25f, .31f, .22f, 1f, colorSpace))
        }
        val scaled =
            realScaler.scaleImage(source, 300, 200, imageScaleMode = ImageScaleMode.Lanczos3())
        try {
            assertEquals(300, scaled.width)
            assertEquals(200, scaled.height)
            assertEquals(Bitmap.Config.RGBA_F16, scaled.config)
            assertEquals(colorSpace, scaled.colorSpace)
            assertEquals(1.25f, scaled.getColor(150, 100).red(), 0.001f)
        } finally {
            if (scaled !== source) scaled.recycle()
            source.recycle()
        }
    }

    @Test
    @SdkSuppress(minSdkVersion = 33)
    fun resizeKeepsTenBitSrgbPixels() = runBlocking {
        val colorSpace = ColorSpace.get(ColorSpace.Named.SRGB)
        val pixel = 513 or (277 shl 10) or (123 shl 20) or (3 shl 30)
        val source = createBitmap(32, 24, Bitmap.Config.RGBA_1010102, false, colorSpace).apply {
            copyPixelsFromBuffer(IntBuffer.wrap(IntArray(width * height) { pixel }))
        }
        try {
            for (mode in listOf(
                ImageScaleMode.Lanczos3(),
                ImageScaleMode.Nearest,
                ImageScaleMode.Base
            )) {
                val scaled = realScaler.scaleImage(source, 16, 12, imageScaleMode = mode)
                try {
                    assertEquals(16, scaled.width)
                    assertEquals(12, scaled.height)
                    assertEquals(Bitmap.Config.RGBA_1010102, scaled.config)
                    assertEquals(colorSpace, scaled.colorSpace)
                    val stride = scaled.rowBytes / Int.SIZE_BYTES
                    val pixels = IntBuffer.allocate(stride * scaled.height)
                    scaled.copyPixelsToBuffer(pixels)
                    assertEquals(pixel, pixels[6 * stride + 8])
                } finally {
                    if (scaled !== source) scaled.recycle()
                }
            }
        } finally {
            source.recycle()
        }
    }

    @Test
    @SdkSuppress(minSdkVersion = 36)
    fun resizeAndExportKeepDisplayP3AndSupportedGainmaps() = runBlocking {
        val p3 = ColorSpace.get(ColorSpace.Named.DISPLAY_P3)
        val source = createBitmap(512, 512, colorSpace = p3, hasAlpha = false).apply {
            eraseColor(Color.pack(.72f, .31f, .22f, 1f, p3))
        }
        val map = createBitmap(128, 128).apply { eraseColor(Color.GRAY) }
        source.gainmap = Gainmap(map).apply {
            setRatioMax(3f, 3.5f, 4f)
            setGamma(0.9f, 1f, 1.1f)
            displayRatioForFullHdr = 4f
        }
        val scaled =
            realScaler.scaleImage(source, 256, 192, imageScaleMode = ImageScaleMode.Bicubic())
        val scaledMap = checkNotNull(scaled.gainmap).gainmapContents
        try {
            assertEquals(64, scaledMap.width)
            assertEquals(48, scaledMap.height)
            assertColorExports(scaled)
        } finally {
            if (scaledMap !== map) scaledMap.recycle()
            if (scaled !== source) scaled.recycle()
            source.recycle()
            map.recycle()
        }
    }

    private suspend fun assertColorExports(scaled: Bitmap, checkGainmapPixels: Boolean = false) {
        val p3 = ColorSpace.get(ColorSpace.Named.DISPLAY_P3) as ColorSpace.Rgb
        assertEquals(p3, scaled.colorSpace)
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val compressor = AndroidImageCompressor(
            context, transformer, realScaler, getter, settings, Dispatchers
        )
        val originalGainmap = checkNotNull(scaled.gainmap)
        val appleGainmap = Gainmap(originalGainmap.gainmapContents).apply {
            setRatioMax(4f, 4f, 4f)
            displayRatioForFullHdr = 4f
        }
        val jpegAndPng = listOf(
            ImageFormat.Jpeg, ImageFormat.Jpg, ImageFormat.MozJpeg, ImageFormat.Jpegli,
            ImageFormat.Jhm17, ImageFormat.Png.Lossless, ImageFormat.Png.Lossy,
            ImageFormat.Png.OxiPNG, ImageFormat.Png.ImageQuant
        )
        val tiff = listOf(ImageFormat.Tiff, ImageFormat.Tif)
        val jixel = listOf(ImageFormat.Jxl.JixelLossy, ImageFormat.Jxl.JixelLossless)
        val heic = listOf(
            ImageFormat.Heic.Lossy, ImageFormat.Heic.Lossless,
            ImageFormat.Heic.HeifLossy, ImageFormat.Heic.HeifLossless
        )
        val vvc = listOf(ImageFormat.Heic.VvcLossy, ImageFormat.Heic.VvcLossless)
        val avif = listOf(
            ImageFormat.Avif.LossyAv1, ImageFormat.Avif.LosslessAv1,
            ImageFormat.Avif.LossyAv2, ImageFormat.Avif.LosslessAv2
        )
        val formats = jpegAndPng + tiff + jixel + heic + vvc + avif +
                listOf(ImageFormat.Webp.Lossless, ImageFormat.Webp.Lossy)
        val p3IccProfile = checkNotNull(scaled.colorProfile()).toByteString()
        val iccTransform =
            (ColorSpace.adapt(p3, ColorSpace.ILLUMINANT_D50) as ColorSpace.Rgb).transform
        val failures = mutableListOf<Throwable>()
        try {
            for (format in formats) {
                try {
                    val label = format.title
                    val embeddedGainmap = if (format in heic) appleGainmap else originalGainmap
                    scaled.gainmap = embeddedGainmap
                    val encoded = compressor.compress(scaled, format, Quality.Base())
                    if (format in vvc || format in heic ||
                        format == ImageFormat.Avif.LosslessAv1 || format == ImageFormat.Avif.LossyAv1
                    ) {
                        assertTrue(label, encoded.toByteString().indexOf(p3IccProfile) >= 0)
                    }
                    if (format in jpegAndPng && format !is ImageFormat.Png) {
                        assertTrue(
                            label,
                            encoded.toString(Charsets.ISO_8859_1).contains("ICC_PROFILE\u0000")
                        )
                    }
                    val decoded = when (format) {
                        in jixel -> JxlCoder.decode(encoded)
                        in vvc -> VvcDecoder.decode(encoded)
                        in tiff -> {
                            val file =
                                File.createTempFile("color-profile", ".tiff", context.cacheDir)
                            try {
                                file.writeBytes(encoded)
                                checkNotNull(TiffCoder.decode(file))
                            } finally {
                                file.delete()
                            }
                        }

                        in heic, ImageFormat.Avif.LossyAv2, ImageFormat.Avif.LosslessAv2,
                        ImageFormat.Avif.LosslessAv1 -> decodeHeif(encoded, format, Size.ORIGINAL)

                        else -> {
                            val source = ImageDecoder.createSource(ByteBuffer.wrap(encoded))
                            ImageDecoder.decodeBitmap(source) { decoder, _, _ ->
                                decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                            }
                        }
                    }
                    try {
                        assertEquals(label, scaled.width, decoded.width)
                        assertEquals(label, scaled.height, decoded.height)
                        // Jixel exposes the ICC transform. AV1 Lossless currently decodes to sRGB.
                        when {
                            format in jixel -> assertArrayEquals(
                                label,
                                iccTransform,
                                (decoded.colorSpace as ColorSpace.Rgb).transform,
                                0.005f
                            )

                            format != ImageFormat.Avif.LosslessAv1 -> assertEquals(
                                label,
                                p3,
                                decoded.colorSpace
                            )
                        }

                        if (format != ImageFormat.Avif.LosslessAv1) {
                            assertFalse(label, decoded.config == Bitmap.Config.HARDWARE)
                            val tolerance = when (format) {
                                ImageFormat.Png.Lossy, ImageFormat.Png.ImageQuant -> 12
                                in vvc, in avif, in jixel -> 8
                                else -> 3
                            }
                            for (shift in listOf(16, 8, 0)) {
                                val actual = (decoded[8, 8] shr shift) and 255
                                val expected = (scaled[8, 8] shr shift) and 255
                                assertEquals(
                                    "$label channel $shift",
                                    expected.toDouble(),
                                    actual.toDouble(),
                                    tolerance.toDouble()
                                )
                            }
                        }
                        val expectGainmap =
                            format in jpegAndPng || format in tiff || format in heic ||
                                    format in jixel || format == ImageFormat.Avif.LossyAv1
                        assertEquals(label, expectGainmap, decoded.hasGainmap())
                        if (expectGainmap) {
                            val gainmap = checkNotNull(decoded.gainmap)
                            val contents = gainmap.gainmapContents
                            assertEquals(
                                label,
                                embeddedGainmap.gainmapContents.width,
                                contents.width
                            )
                            assertEquals(
                                label,
                                embeddedGainmap.gainmapContents.height,
                                contents.height
                            )
                            assertEquals(
                                label,
                                embeddedGainmap.displayRatioForFullHdr,
                                gainmap.displayRatioForFullHdr,
                                0.001f
                            )
                            if (format in jpegAndPng || format in tiff || format == ImageFormat.Avif.LossyAv1) {
                                assertArrayEquals(
                                    label,
                                    embeddedGainmap.ratioMax,
                                    gainmap.ratioMax,
                                    0.001f
                                )
                                assertArrayEquals(
                                    label,
                                    embeddedGainmap.gamma,
                                    gainmap.gamma,
                                    0.001f
                                )
                            }
                            if (checkGainmapPixels) {
                                val channel =
                                    if (contents.config == Bitmap.Config.ALPHA_8) Color::alpha else Color::red
                                assertTrue(
                                    label,
                                    channel(contents[24, 10]) - channel(contents[5, 10]) > 200
                                )
                            }
                        }

                        if (format == ImageFormat.Heic.Lossy || format == ImageFormat.Avif.LossyAv1) {
                            for (size in listOf(Size.ORIGINAL, Size(128, 96))) {
                                val reopened = decodeHeif(encoded, format, size)
                                try {
                                    assertEquals("$label $size", p3, reopened.colorSpace)
                                    assertTrue("$label $size", reopened.hasGainmap())
                                } finally {
                                    reopened.gainmap?.gainmapContents?.recycle()
                                    reopened.recycle()
                                }
                            }
                        }
                    } finally {
                        decoded.gainmap?.gainmapContents?.recycle()
                        decoded.recycle()
                    }
                } catch (failure: AssertionError) {
                    failures += AssertionError(format.title, failure)
                } catch (failure: IOException) {
                    failures += AssertionError(format.title, failure)
                }
            }
        } finally {
            scaled.gainmap = originalGainmap
        }
        MultipleFailureException.assertEmpty(failures)
    }

    private suspend fun decodeHeif(encoded: ByteArray, format: ImageFormat, size: Size): Bitmap {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        return ImageSource(Buffer().write(encoded), FileSystem.SYSTEM).use { imageSource ->
            val reader = HeifDecoder(
                SourceFetchResult(imageSource, "image/${format.extension}", DataSource.MEMORY),
                Options(
                    context = context,
                    size = size,
                    extras = Extras.Builder().set(Extras.Key.bitmapConfig, Bitmap.Config.ARGB_8888)
                        .build()
                )
            )
            val result =
                checkNotNull(reader.decode()) { "Couldn't decode ${format.title} at $size" }
            assertEquals("${format.title} $size", size != Size.ORIGINAL, result.isSampled)
            result.image.toBitmap()
        }
    }

    private fun creator(compressor: ImageCompressor<Bitmap>) = AndroidImagePreviewCreator(
        compressor, getter, transformer, scaler, settings, Dispatchers
    )

    private class FakeCompressor(private val size: suspend () -> Long) :
        ImageCompressor<Bitmap> {
        var encodedInfo: ImageInfo? = null
        override suspend fun calculateImageSize(image: Bitmap, imageInfo: ImageInfo) = size()
        override suspend fun compress(image: Bitmap, imageFormat: ImageFormat, quality: Quality) =
            ByteArrayOutputStream().apply { image.compress(Bitmap.CompressFormat.PNG, 100, this) }
                .toByteArray()

        override suspend fun compressAndTransform(
            image: Bitmap, imageInfo: ImageInfo,
            onImageReadyToCompressInterceptor: suspend (Bitmap) -> Bitmap,
            applyImageTransformations: Boolean
        ): ByteArray {
            encodedInfo = imageInfo
            return compress(image, imageInfo.imageFormat, imageInfo.quality)
        }
    }

    private inline fun <reified T> proxy(crossinline call: (String, Array<out Any?>) -> Any?): T =
        Proxy.newProxyInstance(
            T::class.java.classLoader,
            arrayOf(T::class.java)
        ) { _, method, args ->
            call(method.name, args.orEmpty())
        } as T

    private object Dispatchers : DispatchersHolder {
        override val uiDispatcher = kotlinx.coroutines.Dispatchers.Main
        override val ioDispatcher = kotlinx.coroutines.Dispatchers.IO
        override val encodingDispatcher = kotlinx.coroutines.Dispatchers.Default
        override val decodingDispatcher = kotlinx.coroutines.Dispatchers.Default
        override val defaultDispatcher = kotlinx.coroutines.Dispatchers.Default
    }
}
