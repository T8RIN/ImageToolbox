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

package com.t8rin.imagetoolbox.feature.filters.data.utils.convolution

import android.graphics.Bitmap
import com.awxkee.aire.Aire
import com.awxkee.aire.EdgeMode
import com.awxkee.aire.MorphKernels
import com.awxkee.aire.MorphOp
import com.awxkee.aire.MorphOpMode
import com.awxkee.aire.Scalar
import com.t8rin.trickle.TrickleUtils.checkHasAlpha

internal fun Aire.morphology(
    input: Bitmap,
    size: Int,
    useCircleKernel: Boolean,
    morphOp: MorphOp
): Bitmap {
    val kernel = when {
        !useCircleKernel -> MorphKernels.box(size)
        size in 1..4 -> {
            val center = size / 2
            val radiusSquared = size * size / 9
            IntArray(size * size) { index ->
                val x = index % size - center
                val y = index / size - center
                if (x * x + y * y <= radiusSquared) 1 else 0
            }
        }

        else -> MorphKernels.circle(size)
    }
    return morphology(
        bitmap = input,
        kernel = kernel,
        morphOp = morphOp,
        morphOpMode = if (input.checkHasAlpha()) MorphOpMode.RGBA else MorphOpMode.RGB,
        borderMode = EdgeMode.REFLECT_101,
        kernelHeight = size,
        kernelWidth = size,
        borderScalar = Scalar.ZEROS
    )
}