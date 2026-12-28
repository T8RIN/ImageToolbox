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

package com.t8rin.histogram

import android.graphics.Bitmap
import com.t8rin.trickle.HistogramGenerator
import kotlinx.coroutines.runInterruptible
import java.nio.ByteBuffer
import java.nio.ByteOrder

enum class ImageScopeType {
    Waveform,
    Vectorscope
}

class ImageScope private constructor(
    val type: ImageScopeType,
    val size: Int,
    val data: ByteBuffer
) {

    companion object {
        const val ChannelCount = 4

        suspend fun from(
            bitmap: Bitmap,
            type: ImageScopeType,
            size: Int = 256
        ): ImageScope = runInterruptible {
            val safeSize = size.coerceIn(64, 512)
            val data = ByteBuffer
                .allocateDirect(safeSize * safeSize * ChannelCount)
                .order(ByteOrder.nativeOrder())
            check(
                HistogramGenerator.generateScope(
                    bitmap = bitmap,
                    type = type.ordinal,
                    size = safeSize,
                    outputBuffer = data
                )
            ) {
                "Unable to generate image scope"
            }
            ImageScope(
                type = type,
                size = safeSize,
                data = data
            )
        }
    }
}