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

package com.t8rin.imagetoolbox.feature.watermarking.data

import android.graphics.Bitmap
import android.graphics.Paint
import android.graphics.PorterDuffXfermode
import android.os.Build
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.core.graphics.applyCanvas
import coil3.transform.RoundedCornersTransformation
import com.t8rin.imagetoolbox.core.data.image.utils.drawBitmap
import com.t8rin.imagetoolbox.core.data.image.utils.toAndroidBlendMode
import com.t8rin.imagetoolbox.core.data.image.utils.toPorterDuffMode
import com.t8rin.imagetoolbox.core.data.utils.asDomain
import com.t8rin.imagetoolbox.core.domain.coroutines.DispatchersHolder
import com.t8rin.imagetoolbox.core.domain.image.ImageGetter
import com.t8rin.imagetoolbox.core.domain.image.ImageScaler
import com.t8rin.imagetoolbox.core.domain.image.ImageShareProvider
import com.t8rin.imagetoolbox.core.domain.image.ImageTransformer
import com.t8rin.imagetoolbox.core.domain.image.model.BlendingMode
import com.t8rin.imagetoolbox.core.domain.image.model.ImageFormat
import com.t8rin.imagetoolbox.core.domain.image.model.ImageInfo
import com.t8rin.imagetoolbox.core.domain.image.model.ResizeType
import com.t8rin.imagetoolbox.core.domain.model.IntegerSize
import com.t8rin.imagetoolbox.core.domain.model.Position
import com.t8rin.imagetoolbox.core.domain.utils.runSuspendCatching
import com.t8rin.imagetoolbox.core.domain.utils.timestamp
import com.t8rin.imagetoolbox.core.utils.toTypeface
import com.t8rin.imagetoolbox.feature.watermarking.domain.DigitalParams
import com.t8rin.imagetoolbox.feature.watermarking.domain.HiddenWatermark
import com.t8rin.imagetoolbox.feature.watermarking.domain.TextParams
import com.t8rin.imagetoolbox.feature.watermarking.domain.WatermarkApplier
import com.t8rin.imagetoolbox.feature.watermarking.domain.WatermarkParams
import com.t8rin.imagetoolbox.feature.watermarking.domain.WatermarkingType
import com.t8rin.logger.makeLog
import com.watermark.androidwm.DetectedWatermark
import com.watermark.androidwm.Watermark
import com.watermark.androidwm.WatermarkBuilder
import com.watermark.androidwm.detectWatermark
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import javax.inject.Inject
import kotlin.math.roundToInt

private const val ERROR_PIXELS_NOT_ENOUGH =
    "The Pixels in background are too small to put the watermark in, " +
            "the data has been lost! Please make sure the maxImageSize is bigger enough!"

internal class AndroidWatermarkApplier @Inject constructor(
    private val imageGetter: ImageGetter<Bitmap>,
    private val imageScaler: ImageScaler<Bitmap>,
    private val imageTransformer: ImageTransformer<Bitmap>,
    private val shareProvider: ImageShareProvider<Bitmap>,
    dispatchersHolder: DispatchersHolder,
) : DispatchersHolder by dispatchersHolder, WatermarkApplier<Bitmap> {

    override suspend fun applyWatermark(
        image: Bitmap,
        originalSize: Boolean,
        params: WatermarkParams
    ): Bitmap? = withContext(defaultDispatcher) {
        when (val type = params.watermarkingType) {
            is WatermarkingType.Text -> params.generateImage(
                image = image,
                originalSize = originalSize,
                watermark = type.params.toWatermark(type.text, params.alpha),
                digitalParams = type.digitalParams
            )

            is WatermarkingType.Image -> {
                imageGetter.getImage(
                    data = type.imageData,
                    size = IntegerSize(
                        (image.width * type.size).toInt(),
                        (image.height * type.size).toInt()
                    )
                )?.let { watermarkSource ->
                    params.generateImage(
                        image = image,
                        originalSize = originalSize,
                        watermark = Watermark.Image(watermarkSource, type.size),
                        digitalParams = type.digitalParams
                    )
                }
            }

            is WatermarkingType.Stamp.Text -> {
                drawStamp(
                    image = image,
                    alpha = params.alpha,
                    overlayMode = params.overlayMode,
                    position = type.position,
                    params = type.params,
                    text = type.text,
                    padding = type.padding
                )
            }

            is WatermarkingType.Stamp.Time -> {
                drawStamp(
                    image = image,
                    alpha = params.alpha,
                    overlayMode = params.overlayMode,
                    position = type.position,
                    params = type.params,
                    text = timestamp(type.format),
                    padding = type.padding
                )
            }
        }
    }

    override suspend fun checkHiddenWatermark(
        image: Bitmap
    ): HiddenWatermark? = runSuspendCatching {
        when (val watermark = withContext(defaultDispatcher) { image.detectWatermark() }) {
            is DetectedWatermark.Image -> shareProvider.cacheImage(
                image = watermark.bitmap,
                imageInfo = ImageInfo(
                    width = watermark.bitmap.width,
                    height = watermark.bitmap.height,
                    imageFormat = ImageFormat.Png.Lossless
                )
            )?.let(HiddenWatermark::Image)

            is DetectedWatermark.Text -> watermark.text
                .takeIf { it.isNotEmpty() }
                ?.let(HiddenWatermark::Text)

            null -> null
        }
    }.getOrNull()

    private suspend fun WatermarkParams.generateImage(
        image: Bitmap,
        originalSize: Boolean,
        watermark: Watermark,
        digitalParams: DigitalParams
    ): Bitmap? = runSuspendCatching {
        val builder = WatermarkBuilder(
            image = image,
            resizeBackgroundImg = !originalSize,
            watermark = watermark
        )
        if (digitalParams.isInvisible) {
            builder.embed(digitalParams.isLSB).also {
                if (it == null) {
                    (ERROR_PIXELS_NOT_ENOUGH to digitalParams).makeLog("WatermarkBuilder.generateImage")
                }
            }
        } else {
            builder.draw(
                positionX = positionX,
                positionY = positionY,
                rotation = rotation,
                isTileMode = isRepeated,
                paint = overlayMode.watermarkPaint().apply {
                    alpha = (this@generateImage.alpha * 255).roundToInt()
                }
            )
        }
    }.getOrNull()

    private fun TextParams.toWatermark(
        text: String,
        alpha: Float
    ) = Watermark.Text(
        text = text,
        size = size,
        alpha = (alpha * 255).roundToInt(),
        color = color,
        backgroundColor = backgroundColor,
        typeface = font.toTypeface()
    )

    private fun BlendingMode.watermarkPaint() = Paint().apply {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            blendMode = toAndroidBlendMode()
        } else {
            xfermode = PorterDuffXfermode(toPorterDuffMode())
        }
    }

    private suspend fun drawStamp(
        image: Bitmap,
        alpha: Float,
        overlayMode: BlendingMode,
        position: Position,
        padding: Float,
        params: TextParams,
        text: String,
    ): Bitmap = coroutineScope {
        image.copy(Bitmap.Config.ARGB_8888, true).applyCanvas {
            val verticalPadding = padding - (6f * padding / 20f)

            val processedText = params.toWatermark(text, alpha).asBitmap(image)
            val scaled = imageScaler.scaleImage(
                image = processedText,
                width = (processedText.width - 2 * padding).roundToInt(),
                height = (processedText.height - 2 * verticalPadding).roundToInt(),
                resizeType = ResizeType.Flexible
            )
            val textBitmap = if (params.backgroundColor != Color.Transparent.toArgb()) {
                imageTransformer.transform(
                    image = scaled,
                    transformations = listOf(
                        RoundedCornersTransformation(12f).asDomain()
                    )
                ) ?: scaled
            } else {
                scaled
            }

            drawBitmap(
                bitmap = textBitmap,
                position = position,
                paint = overlayMode.watermarkPaint(),
                verticalPadding = verticalPadding,
                horizontalPadding = padding
            )
        }
    }

}