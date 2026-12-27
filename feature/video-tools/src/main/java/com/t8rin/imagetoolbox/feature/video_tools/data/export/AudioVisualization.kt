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

@file:OptIn(UnstableApi::class)

package com.t8rin.imagetoolbox.feature.video_tools.data.export

import android.graphics.Bitmap
import android.net.Uri
import android.util.Base64
import androidx.annotation.OptIn
import androidx.core.graphics.createBitmap
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.common.util.UnstableApi
import androidx.media3.effect.Presentation
import androidx.media3.transformer.Composition
import androidx.media3.transformer.EditedMediaItem
import androidx.media3.transformer.EditedMediaItemSequence
import androidx.media3.transformer.Effects
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.core.utils.getString
import com.t8rin.imagetoolbox.feature.video_tools.data.effects.audioVisualization
import com.t8rin.imagetoolbox.feature.video_tools.data.input.maxMediaBufferSize
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoInfo
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoParams.Visualizer
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoPreviewFrame
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.canvasSize
import java.io.ByteArrayOutputStream
import kotlin.math.roundToInt

private val blankFrame by lazy {
    val png = ByteArrayOutputStream()
    createBitmap(2, 2).compress(Bitmap.CompressFormat.PNG, 100, png)
    "data:image/png;base64," + Base64.encodeToString(png.toByteArray(), Base64.NO_WRAP)
}

internal fun Visualizer.visualization(
    input: Uri,
    info: VideoInfo,
    preview: (() -> VideoPreviewFrame)?
): Composition {
    val [targetWidth, targetHeight] = info.canvasSize(
        width = width,
        height = height
    )
    val scale = if (preview == null) 1f else minOf(1f, 960f / maxOf(targetWidth, targetHeight))
    val w = (targetWidth * scale).roundToInt().coerceAtLeast(2)
    val h = (targetHeight * scale).roundToInt().coerceAtLeast(2)
    require(w.toLong() * h <= maxMediaBufferSize() / 4) { getString(R.string.oom_description) }
    val canvas = MediaItem.Builder()
        .setUri(blankFrame)
        .setMimeType(MimeTypes.IMAGE_PNG)
        .setImageDurationMs(info.durationMs)
        .build()
    val presentation = Presentation.createForWidthAndHeight(w, h, Presentation.LAYOUT_STRETCH_TO_FIT)
    val image = EditedMediaItem.Builder(canvas)
        .setDurationUs(info.durationMs * 1000)
        .setFrameRate(fps)
        .setEffects(Effects(emptyList(), listOf(presentation, audioVisualization(preview))))
        .build()
    val audio = input.item(info.durationMs).build()
    return Composition.Builder(
        EditedMediaItemSequence.withVideoFrom(listOf(image)),
        EditedMediaItemSequence.withAudioFrom(listOf(audio))
    ).build()
}