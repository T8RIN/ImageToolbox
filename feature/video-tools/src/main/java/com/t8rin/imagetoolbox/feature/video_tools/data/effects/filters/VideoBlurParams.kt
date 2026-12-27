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

package com.t8rin.imagetoolbox.feature.video_tools.data.effects.filters

import android.opengl.GLES20
import com.t8rin.imagetoolbox.core.domain.utils.roundToNearestOdd
import com.t8rin.imagetoolbox.core.filters.domain.model.Filter
import com.t8rin.imagetoolbox.core.filters.domain.model.enums.BlurEdgeMode
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoFilter
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoFilter.Type
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.roundToInt
import kotlin.math.sin

internal fun VideoGpuImageFilter.bindBlur(
    layer: VideoFilter,
    vertical: Boolean
) {
    fun center(x: Float, y: Float) {
        GLES20.glUniform2f(uniform("blurCenter"), x, if (isThumbnail) y else 1f - y)
    }

    fun edge(mode: BlurEdgeMode) {
        GLES20.glUniform1i(uniform("edgeMode"), mode.ordinal)
    }

    fun kernel(radius: Float, sigma: Float) {
        set("radius", radius)
        set("decay", exp(-0.5f / (sigma * sigma)))
    }

    if (layer.type.twoPass) {
        GLES20.glUniform2f(
            uniform("stepSize"),
            if (vertical) 0f else 1f / outputWidth,
            if (vertical) 1f / outputHeight else 0f
        )
    }

    when (layer.type) {
        Type.GaussianBlur -> with(layer.parameters as Filter.GaussianBlur.Value) {
            kernel(radius.toInt().toFloat(), sigma)
            edge(edgeMode)
        }

        Type.BoxBlur -> {
            set("radius", layer.amount.toFloat())
            set("decay", 1f)
        }

        Type.HighPass -> {
            val radius = layer.amount / 100f
            kernel(radius.toInt().toFloat(), radius / 3f)
        }

        Type.Glow, Type.Unsharp -> {
            kernel(radius = 2f, sigma = if (layer.type == Type.Glow) 2f / 3f else 4f)
            if (vertical) set("strength", layer.amount / 100f)
        }

        Type.BilateralBlur -> with(layer.parameters as Filter.BilaterialBlur.Value) {
            kernel(radius.toFloat(), spatialSigma)
            set("rangeScale", -0.5f * 255f * 255f / (rangeSigma * rangeSigma))
            edge(edgeMode)
        }

        Type.MotionBlur -> with(layer.parameters as Filter.MotionBlur.Value) {
            val radians = angle * PI / 180.0
            val y = sin(radians).toFloat() / outputHeight
            GLES20.glUniform2f(
                uniform("stepSize"),
                cos(radians).toFloat() / outputWidth,
                if (isThumbnail) y else -y
            )
            set("radius", (roundToNearestOdd(kernelSize.toFloat()) - 1f) / 2f)
            edge(edgeMode)
        }

        Type.TiltShift -> with(layer.parameters as Filter.RadialTiltShift.Value) {
            kernel(blurRadius.roundToInt().toFloat(), sigma)
            center(anchorX, anchorY)
            set("holeRadius", holeRadius)
        }

        Type.ZoomBlur -> with(layer.parameters as Filter.ZoomBlur.Value) {
            center(blurCenterX, blurCenterY)
            set("blurSize", blurSize)
        }

        else -> error(layer.type)
    }
}