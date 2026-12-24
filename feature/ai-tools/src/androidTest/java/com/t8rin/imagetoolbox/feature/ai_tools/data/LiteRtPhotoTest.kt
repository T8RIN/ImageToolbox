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

package com.t8rin.imagetoolbox.feature.ai_tools.data

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import androidx.core.graphics.createBitmap
import androidx.core.graphics.scale
import androidx.core.net.toUri
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import coil3.ImageLoader
import coil3.request.allowHardware
import com.t8rin.imagetoolbox.core.data.testImageGetter
import com.t8rin.imagetoolbox.core.domain.coroutines.AppScope
import com.t8rin.imagetoolbox.core.domain.coroutines.DispatchersHolder
import com.t8rin.imagetoolbox.core.domain.remote.DownloadManager
import com.t8rin.imagetoolbox.core.domain.saving.KeepAliveService
import com.t8rin.imagetoolbox.feature.ai_tools.domain.AiProgressListener
import com.t8rin.imagetoolbox.feature.ai_tools.domain.model.NeuralModel
import com.t8rin.imagetoolbox.feature.ai_tools.domain.model.NeuralParams
import com.t8rin.neural_tools.LiteRtSession
import com.t8rin.neural_tools.bgremover.BgRemover
import com.t8rin.neural_tools.bgremover.MobileSAM
import com.t8rin.neural_tools.bgremover.ViTMatte
import com.t8rin.neural_tools.compare.Lpips
import com.t8rin.neural_tools.faces.ArcFace
import com.t8rin.neural_tools.faces.UltraFaceDetector
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.lang.reflect.Proxy

@RunWith(AndroidJUnit4::class)
class LiteRtPhotoTest {

    private val context = InstrumentationRegistry.getInstrumentation().targetContext

    private val dispatchers = object : DispatchersHolder {
        override val uiDispatcher = Dispatchers.Default
        override val ioDispatcher = Dispatchers.IO
        override val encodingDispatcher = Dispatchers.Default
        override val decodingDispatcher = Dispatchers.Default
        override val defaultDispatcher = Dispatchers.Default
    }
    private val listener = object : AiProgressListener {
        override fun onError(error: String) = throw AssertionError(error)
        override fun onProgress(currentChunkIndex: Int, totalChunks: Int) = Unit
    }

    @Test
    fun builtInMaskWorksOfflineAfterReopening() {
        val source = createBitmap(113, 79)
        source.eraseColor(Color.rgb(85, 100, 145))
        val remover = BgRemover.getRemover(BgRemover.Type.U2NetP)
        assertEquals("u2netp.tflite", remover.modelFile.name)
        repeat(2) {
            val result = remover.removeBackground(source)
            assertEquals(source.width, result.width)
            assertEquals(source.height, result.height)
            assertTrue(result.hasAlpha())
            result.recycle()
            remover.close()
        }
        source.recycle()
    }

    @Test
    fun lpipsDistinguishesDifferentPhotos() = runBlocking {
        val style = File(context.filesDir, "neural-tests/portrait.png")
        assumeTrue(
            style.isFile && File(
                context.filesDir,
                "ai_models/lpips/lpips_alexnet_v01.tflite"
            ).isFile
        )
        val image = BitmapFactory.decodeFile(style.absolutePath)
        val blank = createBitmap(67, 55)
        try {
            Lpips.open().use { session ->
                assertEquals(0f, session.distance(image, image), 0.00001f)
                assertTrue(session.distance(image, blank) > 0.1f)
            }
        } finally {
            blank.recycle()
            image.recycle()
        }
    }

    @Test
    fun styleTransferWorksOfflineAtDifferentSizes() = runBlocking {
        val style = File(context.filesDir, "neural-tests/portrait.png")
        assumeTrue(style.isFile)
        val loader = ImageLoader.Builder(context).allowHardware(false).build()
        val scope = object : AppScope {
            override val coroutineContext = SupervisorJob() + Dispatchers.Default
        }
        val getter = testImageGetter(context, loader, scope, dispatchers)
        val downloads = Proxy.newProxyInstance(
            DownloadManager::class.java.classLoader,
            arrayOf(DownloadManager::class.java)
        ) { _, method, _ -> error("Unexpected download: $method") } as DownloadManager
        val processor = StyleTransferProcessor(context, downloads, getter, dispatchers)
        val optimization =
            OptimizationStyleTransferProcessor(context, downloads, getter, dispatchers)
        val photo = BitmapFactory.decodeFile(style.absolutePath)
        try {
            val models = NeuralModel.entries.filter(NeuralModel::isStyleTransfer)
            assertEquals(4, models.size)
            for (model in models) {
                val vgg = model.isOptimizationStyleTransfer
                assumeTrue(
                    if (vgg) optimization.isDownloaded(model) else processor.isDownloaded(
                        model
                    )
                )
                for (width in if (vgg) listOf(32) else listOf(103, 87)) {
                    val source = photo.scale(width, width + 10)
                    val params = NeuralParams(
                        strength = if (width == 87) 100f else 65f,
                        chunkSize = 128,
                        overlap = 16,
                        enableChunking = false,
                        auxiliaryImage = style.toUri().toString()
                    )
                    val result = requireNotNull(
                        if (vgg) optimization.process(source, params, listener)
                        else processor.process(source, model, params, listener)
                    )
                    assertEquals(source.width, result.width)
                    assertEquals(source.height, result.height)
                    assertTrue(model.name, !source.sameAs(result))
                    result.recycle()
                    source.recycle()
                }
            }
        } finally {
            photo.recycle()
            processor.close()
            optimization.close()
            loader.shutdown()
            scope.cancel()
        }
    }

    @Test
    fun edgeRefinementKeepsKnownAlphaOnPaddedImages() = runBlocking {
        assumeTrue(File(context.filesDir, "ai_models/vitmatte/vitmatte_small_int8.tflite").isFile)
        val source = createBitmap(233, 173).apply { eraseColor(Color.RED) }
        val cutout = createBitmap(source.width, source.height)
        try {
            assertEquals(null, ViTMatte.refine(source, cutout))
            val pixels = IntArray(source.width * source.height) { index ->
                if (index % source.width < 117) Color.RED else Color.TRANSPARENT
            }
            cutout.setPixels(pixels, 0, source.width, 0, 0, source.width, source.height)
            val refined = requireNotNull(ViTMatte.refine(source, cutout))
            assertEquals(source.width, refined.width)
            assertEquals(source.height, refined.height)
            assertEquals(Color.RED, refined.getPixel(12, 12))
            assertEquals(0, Color.alpha(refined.getPixel(200, 80)))
            refined.recycle()
        } finally {
            source.recycle()
            cutout.recycle()
        }
    }

    @Test
    fun mobileSamReusesEmbeddingForDifferentPointsAndSizes() {
        val file = File(context.filesDir, "neural-tests/portrait.png")
        assumeTrue(file.isFile && MobileSAM.isDownloaded())
        val source = BitmapFactory.decodeFile(file.absolutePath)
        val preview = source.scale(187, 157)
        val points = listOf(MobileSAM.Point(0.5f, 0.5f, true))
        try {
            MobileSAM.openSession(preview).use { session ->
                val first = session.segment(points)
                val repeat = session.segment(points)
                assertTrue(first.sameAs(repeat))
                repeat.recycle()
                val second = session.segment(
                    points + MobileSAM.Point(0.07f, 0.12f, false),
                    outputImage = source
                )
                assertEquals(source.width, second.width)
                assertEquals(source.height, second.height)
                val pixels = IntArray(second.width * second.height)
                second.getPixels(pixels, 0, second.width, 0, 0, second.width, second.height)
                assertTrue(pixels.any { Color.alpha(it) > 200 })
                assertTrue(pixels.any { Color.alpha(it) < 20 })
                second.recycle()
                val last = session.segment(points)
                assertTrue(first.sameAs(last))
                first.recycle()
                last.recycle()
            }
        } finally {
            preview.recycle()
            source.recycle()
        }
    }

    @Test
    fun segmentsPortraitWithBiRefNet() {
        checkPortraitMask(BgRemover.Type.BiRefNetTiny)
    }

    @Test
    fun segmentsPortraitWithYolo() {
        checkPortraitMask(BgRemover.Type.YOLO)
    }

    private fun checkPortraitMask(type: BgRemover.Type) {
        val remover = BgRemover.getRemover(type)
        val file = File(context.filesDir, "neural-tests/portrait.png")
        assumeTrue(file.isFile && remover.modelFile.isFile)
        val source = BitmapFactory.decodeFile(file.absolutePath)
        try {
            val result = remover.removeBackground(source)
            assertEquals(source.width, result.width)
            assertEquals(source.height, result.height)
            val pixels = IntArray(result.width * result.height)
            result.getPixels(pixels, 0, result.width, 0, 0, result.width, result.height)
            assertTrue(pixels.any { Color.alpha(it) == 255 })
            assertTrue(pixels.any { Color.alpha(it) == 0 })
            result.recycle()
        } finally {
            remover.close()
            source.recycle()
        }
    }

    @Test
    fun detectsAndEncodesFace() = runBlocking {
        val file = File(context.filesDir, "neural-tests/portrait.png")
        assumeTrue(file.isFile && ArcFace.isDownloaded())
        val source = BitmapFactory.decodeFile(file.absolutePath)
        val faces = UltraFaceDetector().use { it.detect(source) }
        assertTrue(faces.isNotEmpty())
        ArcFace.openEncoder().use { encoder ->
            val vector = encoder.encode(source, faces.first())
            assertEquals(512, vector.size)
            assertEquals(1.0, vector.sumOf { it.toDouble() * it }, 0.0001)
        }
        source.recycle()
    }

    @Test
    fun rendersQuantizedDepthWithAndWithoutConfidence() = runBlocking {
        val folder = File(context.filesDir, "neural-tests")
        val photo = File(folder, "portrait.png")
        val models = listOf(
            "depth_anything_v2_vits_q4.tflite",
            "depth_anything_v3_base_int4.tflite",
            "depth_anything_v3_large_int4.tflite",
            "depth_anything_v3_mono_large_q4.tflite",
            "depth_anything_v3_small_int8.tflite"
        )
        assumeTrue(photo.isFile && models.all { File(folder, it).isFile })
        val loader = ImageLoader.Builder(context).build()
        val scope = object : AppScope {
            override val coroutineContext = SupervisorJob() + Dispatchers.Default
        }
        val processor = DepthProcessor(
            KeepAliveService.EMPTY,
            testImageGetter(context, loader, scope, dispatchers),
            dispatchers
        )
        val portrait = BitmapFactory.decodeFile(photo.absolutePath)
        val source = Bitmap.createBitmap(portrait, 0, 0, portrait.width, portrait.height * 3 / 4)
        portrait.recycle()
        try {
            for (name in models) {
                val model = requireNotNull(NeuralModel.find(name))
                LiteRtSession(File(folder, name), requireNotNull(model.checksum)).use { session ->
                    session.prepare(dynamicDepth = model.fixedTileSize == null)
                    val params = NeuralParams(
                        strength = 65f,
                        chunkSize = 128,
                        overlap = 16,
                        enableChunking = false
                    )
                    val result = requireNotNull(
                        processor.process(session, model, source, params, listener)
                    )
                    assertEquals(source.width, result.width)
                    assertEquals(source.height, result.height)
                    val pixels = IntArray(result.width * result.height)
                    result.getPixels(pixels, 0, result.width, 0, 0, result.width, result.height)
                    assertTrue(pixels.any { it != pixels.first() })
                    assertTrue(processor.hasDepthFor(model))
                    val repeated = requireNotNull(
                        processor.process(session, model, source, params, listener)
                    )
                    assertTrue(result.sameAs(repeated))
                    repeated.recycle()
                    result.recycle()
                }
            }
        } finally {
            source.recycle()
            loader.shutdown()
            scope.cancel()
        }
    }

    @Test
    fun overlappingTilesKeepAlphaAndMatchAcrossWorkerCounts() = runBlocking {
        val model = requireNotNull(NeuralModel.find("RealESRGAN-x4v3.tflite"))
        val file = File(context.filesDir, "neural-tests/${model.name}")
        assumeTrue(file.isFile)
        val processor = AiProcessor(KeepAliveService.EMPTY, dispatchers)
        val source = createBitmap(529, 523)
        val row = IntArray(source.width)
        for (y in 0 until source.height) {
            for (x in row.indices) {
                row[x] = Color.argb((x + y) % 256, x % 256, y % 256, (x * y) % 256)
            }
            source.setPixels(row, 0, row.size, 0, y, row.size, 1)
        }
        val progress = mutableListOf<Int>()
        val observer = object : AiProgressListener by listener {
            override fun onProgress(currentChunkIndex: Int, totalChunks: Int) {
                assertEquals(4, totalChunks)
                progress.add(currentChunkIndex)
            }
        }
        LiteRtSession(file, requireNotNull(model.checksum)).use { session ->
            suspend fun render(workers: Int): Bitmap {
                progress.clear()
                val result = checkNotNull(
                    processor.processImage(
                        session = session,
                        inputBitmap = source,
                        model = model,
                        params = NeuralParams(
                            strength = 65f,
                            chunkSize = 512,
                            overlap = 16,
                            enableChunking = true,
                            parallelWorkers = workers
                        ),
                        listener = observer
                    )
                )
                assertEquals(listOf(0, 1, 2, 3, 4), progress)
                assertEquals(source.width * 4, result.width)
                assertEquals(source.height * 4, result.height)
                for (y in listOf(0, 495, 496, 505, 511, 512, source.height - 1)) {
                    for (x in listOf(0, 495, 496, 505, 511, 512, source.width - 1)) {
                        assertEquals((x + y) % 256, Color.alpha(result.getPixel(4 * x + 3, 4 * y)))
                    }
                }
                return result
            }

            val single = render(1)
            val parallel = render(4)
            assertTrue(single.sameAs(parallel))
            single.recycle()
            parallel.recycle()
        }
        source.recycle()
    }

    @Test
    fun upscalersUseTwoTilesAcrossThe128PixelBoundary() = runBlocking {
        val processor = AiProcessor(KeepAliveService.EMPTY, dispatchers)
        val models = listOf(
            "4xRealWebPhoto_v4_dat2.tflite" to 4,
            "DAT_2_x3.tflite" to 3,
            "BSRGAN_SwinIR-M_x4_GAN.tflite" to 4
        )
        for ([name, scale] in models) {
            val model = requireNotNull(NeuralModel.find(name))
            val file = File(context.filesDir, "neural-tests/$name")
            assumeTrue(file.isFile)
            val progress = mutableListOf<Int>()
            val observer = object : AiProgressListener by listener {
                override fun onProgress(currentChunkIndex: Int, totalChunks: Int) {
                    assertEquals(2, totalChunks)
                    progress.add(currentChunkIndex)
                }
            }
            LiteRtSession(file, requireNotNull(model.checksum)).use { session ->
                val source = createBitmap(129, 97)
                source.eraseColor(Color.argb(159, 180, 95, 16))
                val result = checkNotNull(
                    processor.processImage(
                        session = session,
                        inputBitmap = source,
                        model = model,
                        params = NeuralParams(
                            strength = 65f,
                            chunkSize = 512,
                            overlap = 16,
                            enableChunking = true
                        ),
                        listener = observer
                    )
                )
                assertEquals(listOf(0, 1, 2), progress)
                assertEquals(source.width * scale, result.width)
                assertEquals(source.height * scale, result.height)
                for (x in listOf(0, 112, 120, 127, 128)) {
                    val pixel = result.getPixel(x * scale, result.height - 1)
                    assertEquals(159, Color.alpha(pixel))
                    assertTrue(Color.red(pixel) > Color.blue(pixel))
                }
                result.recycle()
                source.recycle()
            }
        }
    }

    @Test
    fun restorationKeepsAlphaAndImageBounds() = runBlocking {
        val processor = AiProcessor(
            KeepAliveService.EMPTY,
            dispatchers
        )
        val models = listOf(
            "1x-WB-Denoise-fp16.tflite" to 1,
            "zero_dcepp.tflite" to 1,
            "RealESRGAN-x4v3.tflite" to 4,
            "1xDeH264_realplksr.tflite" to 1,
            "scunet_gray_15_fp16.tflite" to 1,
            "fbcnn_grey_fp16.tflite" to 1,
            "ddcolor_paper_tiny.tflite" to 1,
            "DAT_2_x3.tflite" to 3,
            "x4-UltraSharpV2_Lite_fp16_op17.tflite" to 4,
            "x4-UltraSharpV2_fp32_op17.tflite" to 4,
            "4x-FrankendataPretrainer_SRFormer400K.tflite" to 4,
            "restormer_deraining.tflite" to 1,
            "BSRGAN_SwinIR-M_x4_GAN.tflite" to 4,
            "swin2SR-x4-bsrgan-psnr.tflite" to 4
        )
        for ([name, scale] in models) {
            val model = requireNotNull(NeuralModel.find(name))
            val file = File(context.filesDir, "neural-tests/$name")
            assumeTrue(file.isFile)
            LiteRtSession(file, requireNotNull(model.checksum)).use { session ->
                val colorize = name.startsWith("ddcolor_")
                val sizes =
                    if (colorize) listOf(128 to 96, 320 to 320) else listOf(101 to 59, 193 to 59)
                for ([width, height] in sizes) {
                    val source = createBitmap(width, height)
                    source.eraseColor(Color.argb(159, 180, 95, 16))
                    val result = requireNotNull(
                        processor.processImage(
                            session = session,
                            inputBitmap = source,
                            model = model,
                            params = NeuralParams(
                                strength = 65f,
                                chunkSize = 128,
                                overlap = 16,
                                enableChunking = true
                            ),
                            listener = listener
                        )
                    )
                    assertEquals(width * scale, result.width)
                    assertEquals(height * scale, result.height)
                    val color = result.getPixel(result.width - 1, result.height - 1)
                    assertEquals(159, Color.alpha(color))
                    if (colorize) {
                        assertTrue(Color.red(color) + Color.green(color) + Color.blue(color) in 210..390)
                    } else if (name.startsWith("scunet_gray") || name.startsWith("fbcnn_grey")) {
                        assertEquals(Color.red(color), Color.blue(color))
                        assertEquals(Color.red(color), Color.green(color))
                    } else {
                        assertTrue(Color.red(color) > Color.blue(color))
                    }
                    result.recycle()
                    source.recycle()
                }
            }
        }
    }
}