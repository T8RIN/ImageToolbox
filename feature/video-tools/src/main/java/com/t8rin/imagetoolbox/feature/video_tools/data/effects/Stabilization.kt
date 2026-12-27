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

package com.t8rin.imagetoolbox.feature.video_tools.data.effects

import android.graphics.Matrix
import androidx.annotation.OptIn
import androidx.media3.common.util.UnstableApi
import androidx.media3.effect.MatrixTransformation
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.CameraPath
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoInfo
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoParams
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoPreviewFrame
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

@OptIn(UnstableApi::class)
internal suspend fun CameraPath.stabilization(
    params: VideoParams.Stabilizer,
    info: VideoInfo,
    preview: (() -> VideoPreviewFrame)?
): MatrixTransformation {
    val aspect = info.width.toFloat() / info.height
    val corrections = smooth(
        windowMs = params.smoothingMs,
        aspect = aspect
    )
    val crop = corrections.cropScale(aspect)
    val matrix = Matrix()
    val values = FloatArray(9)
    values[Matrix.MPERSP_2] = 1f
    return MatrixTransformation { timeUs ->
        val settings = preview?.invoke()?.params as? VideoParams.Stabilizer ?: params
        val sample = corrections.at(timeUs)
        var strength = settings.strength / 100f
        val scale = if (settings.autoCrop) 1 + (crop - 1) * strength else 1f
        if (settings.autoCrop) {
            val margin = maxOf(
                abs(sample.angle) / aspect + 2 * abs(sample.x) * scale,
                abs(sample.angle) * aspect + 2 * abs(sample.y) * scale
            )
            if (strength * margin > scale - 1) strength = (scale - 1) / margin
        }
        val c = cos(sample.angle * strength) * scale
        val s = sin(sample.angle * strength) * scale
        val x = 2 * sample.x * strength
        val y = -2 * sample.y * strength
        values[Matrix.MSCALE_X] = c
        values[Matrix.MSKEW_X] = s / aspect
        values[Matrix.MTRANS_X] = c * x + s * y / aspect
        values[Matrix.MSKEW_Y] = -s * aspect
        values[Matrix.MSCALE_Y] = c
        values[Matrix.MTRANS_Y] = c * y - s * x * aspect
        matrix.setValues(values)
        matrix
    }
}