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

package com.t8rin.imagetoolbox.feature.video_tools.data.effects.filters.model

import android.graphics.Bitmap
import android.graphics.Color
import androidx.core.graphics.createBitmap

internal fun createDitheringPattern(
    width: Int,
    ranks: IntArray
): Bitmap {
    val height = ranks.size / width
    for (index in ranks.indices) {
        val rank = ranks[index]
        ranks[index] = Color.rgb(rank shr 8, rank and 255, 0)
    }
    return createBitmap(
        width = width,
        height = height
    ).apply {
        setPixels(ranks, 0, width, 0, 0, width, height)
    }
}