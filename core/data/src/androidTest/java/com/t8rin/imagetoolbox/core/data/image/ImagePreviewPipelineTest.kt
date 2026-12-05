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
import android.graphics.Color
import android.graphics.ColorSpace
import android.graphics.Gainmap
import android.graphics.ImageDecoder
import androidx.core.graphics.createBitmap
import androidx.core.graphics.get
import androidx.core.graphics.set
import androidx.test.filters.SdkSuppress
import androidx.test.platform.app.InstrumentationRegistry
import coil3.decode.DataSource
import coil3.decode.ImageSource
import coil3.fetch.SourceFetchResult
import coil3.request.Options
import coil3.size.Size
import coil3.toBitmap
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
import com.t8rin.imagetoolbox.core.domain.image.model.ResizeType
import com.t8rin.imagetoolbox.core.domain.model.Position
import com.t8rin.imagetoolbox.core.settings.domain.SettingsProvider
import com.t8rin.imagetoolbox.core.settings.domain.model.FilenameBehavior
import com.t8rin.imagetoolbox.core.settings.domain.model.SettingsState
import com.t8rin.tiff_coder.TiffCoder
import com.t8rin.trickle.Trickle
import com.t8rin.trickle.TrickleUtils.checkHasAlpha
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
import okio.FileSystem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayOutputStream
import java.io.File
import java.lang.reflect.Proxy
import kotlin.math.abs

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
    fun centerCropKeepsThePixelsAtTheSelectedAnchor() = runBlocking {
        val source = createBitmap(8, 6, hasAlpha = false)
        val realScaler = AndroidImageScaler(
            settings, transformer, proxy { name, _ -> error(name) }, Dispatchers
        )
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
            for ((position, offset) in offsets) {
                val cropped = realScaler.scaleImage(
                    image = source,
                    width = 4,
                    height = 4,
                    resizeType = ResizeType.CenterCrop(canvasColor = Color.WHITE, position = position)
                )
                try {
                    assertEquals(4, cropped.width)
                    assertEquals(4, cropped.height)
                    val (left, top) = offset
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
        val realScaler = AndroidImageScaler(
            settings, transformer, proxy { name, _ -> error(name) }, Dispatchers
        )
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
        val realScaler = AndroidImageScaler(
            settings, transformer, proxy { name, _ -> error(name) }, Dispatchers
        )
        val scaled =
            realScaler.scaleImage(source, 256, 192, imageScaleMode = ImageScaleMode.Bicubic())
        val scaledMap = checkNotNull(scaled.gainmap).gainmapContents
        try {
            assertEquals(p3, scaled.colorSpace)
            assertEquals(64, scaledMap.width)
            assertEquals(48, scaledMap.height)
            val context = InstrumentationRegistry.getInstrumentation().targetContext
            val compressor = AndroidImageCompressor(
                context = context,
                imageTransformer = transformer,
                imageScaler = realScaler,
                imageGetter = getter,
                settingsProvider = settings,
                dispatchersHolder = Dispatchers
            )
            val jpegAndPng = listOf(
                ImageFormat.Jpeg, ImageFormat.MozJpeg, ImageFormat.Jpegli, ImageFormat.Jhm17,
                ImageFormat.Png.Lossless, ImageFormat.Png.Lossy, ImageFormat.Png.OxiPNG,
                ImageFormat.Png.ImageQuant
            )
            for (format in jpegAndPng + listOf(
                ImageFormat.Webp.Lossless, ImageFormat.Webp.Lossy, ImageFormat.Tiff,
                ImageFormat.Avif.LossyAv1, ImageFormat.Heic.Lossy
            )) {
                if (format is ImageFormat.Heic) scaled.gainmap = null
                val encoded = compressor.compress(scaled, format, Quality.Base())
                val file =
                    File.createTempFile("color-profile", ".${format.extension}", context.cacheDir)
                val decoded = try {
                    file.writeBytes(encoded)
                    if (format == ImageFormat.Tiff) {
                        checkNotNull(TiffCoder.decode(file))
                    } else {
                        ImageDecoder.decodeBitmap(ImageDecoder.createSource(file)) { decoder, _, _ ->
                            decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                        }
                    }
                } finally {
                    file.delete()
                }
                try {
                    assertEquals(format.title, p3, decoded.colorSpace)
                    for (shift in listOf(16, 8, 0)) {
                        val actual = (decoded[8, 8] shr shift) and 255
                        val expected = (source[8, 8] shr shift) and 255
                        assertTrue(format.title, abs(actual - expected) <= 3)
                    }
                    if (format !is ImageFormat.Heic && format !is ImageFormat.Webp && format != ImageFormat.Tiff) {
                        assertTrue(format.title, decoded.hasGainmap())
                    }
                    if (format in jpegAndPng) {
                        val gainmap = checkNotNull(decoded.gainmap)
                        assertEquals(format.title, scaledMap.width, gainmap.gainmapContents.width)
                        assertEquals(format.title, scaledMap.height, gainmap.gainmapContents.height)
                        assertEquals(format.title, 4f, gainmap.displayRatioForFullHdr, 0.001f)
                        assertEquals(format.title, 3.5f, gainmap.ratioMax[1], 0.001f)
                        assertEquals(format.title, 0.9f, gainmap.gamma[0], 0.001f)
                    }
                    if (format is ImageFormat.Heic || format == ImageFormat.Avif.LossyAv1) {
                        for (size in listOf(Size.ORIGINAL, Size(128, 96))) {
                            ImageSource(
                                Buffer().write(encoded),
                                FileSystem.SYSTEM
                            ).use { imageSource ->
                                val reader = HeifDecoder(
                                    SourceFetchResult(
                                        imageSource,
                                        "image/${format.extension}",
                                        DataSource.MEMORY
                                    ),
                                    Options(context = context, size = size)
                                )
                                val result = checkNotNull(reader.decode())
                                val reopened = result.image.toBitmap()
                                try {
                                    val label = "${format.title} $size"
                                    assertEquals(label, size != Size.ORIGINAL, result.isSampled)
                                    assertEquals(label, p3, reopened.colorSpace)
                                    assertEquals(
                                        label,
                                        format == ImageFormat.Avif.LossyAv1,
                                        reopened.hasGainmap()
                                    )
                                } finally {
                                    reopened.gainmap?.gainmapContents?.recycle()
                                    reopened.recycle()
                                }
                            }
                        }
                    }
                } finally {
                    decoded.gainmap?.gainmapContents?.recycle()
                    decoded.recycle()
                }
            }
        } finally {
            if (scaledMap !== map) scaledMap.recycle()
            if (scaled !== source) scaled.recycle()
            source.recycle()
            map.recycle()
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
