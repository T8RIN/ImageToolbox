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

package com.t8rin.imagetoolbox.feature.ai_tools.data.model

import com.t8rin.imagetoolbox.feature.ai_tools.data.utils.AiExtensions.MODEL_ALIGNMENT
import com.t8rin.imagetoolbox.feature.ai_tools.data.utils.roundedUpTo
import kotlin.math.ceil

internal data class TileGrid(
    val imageWidth: Int,
    val imageHeight: Int,
    val overlap: Int,
    val step: Int,
    val columns: Int,
    val rows: Int
) {
    fun squareSize(size: TensorSize): TensorSize? {
        val side = maxOf(size.width, size.height)
        if (side > imageWidth || side > imageHeight) return null
        return TensorSize(side, side)
    }

    fun readArea(area: TileArea, size: TensorSize): TileArea {
        if (area.width == size.width && area.height == size.height) return area
        return TileArea(
            x = (area.x - (size.width - area.width) / 2).coerceIn(0, imageWidth - size.width),
            y = (area.y - (size.height - area.height) / 2).coerceIn(0, imageHeight - size.height),
            width = size.width,
            height = size.height
        )
    }

    fun tiles(balance: Boolean): List<Tile> = buildList {
        fun offsets(size: Int, count: Int): IntArray {
            if (count == 1) return intArrayOf(0, size - overlap)
            val units = (size - overlap).roundedUpTo(MODEL_ALIGNMENT) / MODEL_ALIGNMENT
            val base = units / count
            val extra = units % count
            return IntArray(count + 1) { index ->
                when {
                    index == count -> size - overlap
                    balance && step % MODEL_ALIGNMENT == 0 ->
                        (index * base + minOf(index, extra)) * MODEL_ALIGNMENT

                    else -> index * step
                }
            }
        }

        val horizontal = offsets(imageWidth, columns)
        val vertical = offsets(imageHeight, rows)
        for (row in 0 until rows) {
            for (column in 0 until columns) {
                val x = horizontal[column]
                val y = vertical[row]
                val width = horizontal[column + 1] + overlap - x
                val height = vertical[row + 1] + overlap - y

                if (width > 0 && height > 0) {
                    add(
                        Tile(
                            index = size,
                            area = TileArea(
                                x = x,
                                y = y,
                                width = width,
                                height = height
                            ),
                            position = TilePosition(
                                column = column,
                                row = row
                            )
                        )
                    )
                }
            }
        }
    }

    companion object {
        fun from(
            imageWidth: Int,
            imageHeight: Int,
            tileLimit: Int,
            overlap: Int
        ): TileGrid {
            val step = tileLimit - overlap

            fun count(size: Int) = if (size <= tileLimit) 1 else {
                ceil((size - overlap).toFloat() / step).toInt()
            }

            return TileGrid(
                imageWidth = imageWidth,
                imageHeight = imageHeight,
                overlap = overlap,
                step = step,
                columns = count(imageWidth),
                rows = count(imageHeight)
            )
        }
    }
}