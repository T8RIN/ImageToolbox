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
import com.t8rin.imagetoolbox.core.filters.domain.model.enums.TransferFunc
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

    fun transfer(function: TransferFunc) {
        GLES20.glUniform1i(uniform("transferFunction"), function.ordinal)
    }

    fun kernel(radius: Float, sigma: Float) {
        set(
            name = "radius",
            value = radius
        )
        set(
            name = "decay",
            value = exp(-0.5f / (sigma * sigma))
        )
    }

    if (layer.type.multiPass) {
        GLES20.glUniform2f(
            uniform("stepSize"),
            if (vertical) 0f else 1f / outputWidth,
            if (vertical) 1f / outputHeight else 0f
        )
    }

    when (layer.type) {
        Type.GaussianBlur -> with(layer.parameters as Filter.GaussianBlur.Value) {
            kernel(
                radius = radius.toInt().toFloat(),
                sigma = sigma
            )
            edge(edgeMode)
        }

        Type.Isophotes -> kernel(
            radius = 3f * layer.detail,
            sigma = layer.detail.coerceAtLeast(1).toFloat()
        )

        Type.LinearGaussianBlur -> with(layer.parameters as Filter.LinearGaussianBlur.Value) {
            kernel(
                radius = (kernelSize / 2).toFloat(),
                sigma = sigma
            )
            edge(edgeMode)
            transfer(transferFunction)
        }

        Type.LinearBoxBlur -> with(layer.parameters as Filter.LinearBoxBlur.Value) {
            set(
                name = "radius",
                value = radius.toFloat()
            )
            transfer(transferFunction)
        }

        Type.LinearStackBlur -> with(layer.parameters as Filter.LinearStackBlur.Value) {
            set(
                name = "radius",
                value = radius.toFloat()
            )
            transfer(transferFunction)
        }

        Type.NativeStackBlur -> set(
            name = "radius",
            value = (layer.parameters as Filter.NativeStackBlur.Value).radius
        )

        Type.BoxBlur -> {
            set(
                name = "radius",
                value = layer.amount.toFloat()
            )
            set(
                name = "decay",
                value = 1f
            )
        }

        Type.HighPass -> {
            val radius = layer.amount / 100f
            kernel(
                radius = radius.toInt().toFloat(),
                sigma = radius / 3f
            )
        }

        Type.Glow, Type.Unsharp -> {
            kernel(
                radius = 2f,
                sigma = if (layer.type == Type.Glow) 2f / 3f else 4f
            )
            if (vertical) set(
                name = "strength",
                value = layer.amount / 100f
            )
        }

        Type.BilateralBlur -> with(layer.parameters as Filter.BilaterialBlur.Value) {
            kernel(
                radius = radius.toFloat(),
                sigma = spatialSigma
            )
            set(
                name = "rangeScale",
                value = -0.5f * 255f * 255f / (rangeSigma * rangeSigma)
            )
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
            set(
                name = "radius",
                value = (roundToNearestOdd(kernelSize.toFloat()) - 1f) / 2f
            )
            edge(edgeMode)
        }

        Type.TiltShift -> with(layer.parameters as Filter.RadialTiltShift.Value) {
            kernel(
                radius = blurRadius.roundToInt().toFloat(),
                sigma = sigma
            )
            center(anchorX, anchorY)
            set(
                name = "holeRadius",
                value = holeRadius
            )
        }

        Type.ZoomBlur -> with(layer.parameters as Filter.ZoomBlur.Value) {
            center(blurCenterX, blurCenterY)
            set(
                name = "blurSize",
                value = blurSize
            )
        }

        else -> error(layer.type)
    }
}