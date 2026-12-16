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

package com.t8rin.neural_tools.diffusion

import com.t8rin.imagetoolbox.core.domain.model.IntegerSize

internal const val VAE_FACTOR = 8
internal const val TILE_SIZE = 512

/** Coordinates are in pixels. Both the encoder and the UNet downsample by 8. */
internal data class DiffusionTile(
    val left: Int,
    val top: Int,
    val width: Int,
    val height: Int,
    val overlapX: Int,
    val overlapY: Int
) {
    val columns = width / VAE_FACTOR
    val rows = height / VAE_FACTOR
    val area = columns * rows

    fun weight(x: Int, y: Int): Float {
        val horizontal = if (x < overlapX) (x + 0.5f) / overlapX else 1f
        val vertical = if (y < overlapY) (y + 0.5f) / overlapY else 1f
        return horizontal * vertical
    }

    companion object {
        private const val ALIGNMENT = 64

        fun grid(size: IntegerSize, tileSize: Int = TILE_SIZE): List<DiffusionTile> {
            val width = size.width.aligned()
            val height = size.height.aligned()
            val xs = offsets(width, tileSize)
            val ys = offsets(height, tileSize)
            return buildList {
                ys.forEachIndexed { row, y ->
                    xs.forEachIndexed { column, x ->
                        add(
                            DiffusionTile(
                                left = x,
                                top = y,
                                width = minOf(width, tileSize),
                                height = minOf(height, tileSize),
                                overlapX = if (column == 0) 0 else xs[column - 1] + tileSize - x,
                                overlapY = if (row == 0) 0 else ys[row - 1] + tileSize - y
                            )
                        )
                    }
                }
            }
        }

        private fun Int.aligned(): Int = (this + ALIGNMENT - 1) / ALIGNMENT * ALIGNMENT

        private fun offsets(size: Int, tileSize: Int): IntArray {
            val stride = tileSize - 128
            if (size <= tileSize) return intArrayOf(0)
            val distance = size - tileSize
            val count = (distance + stride - 1) / stride
            return IntArray(count + 1) { it * (distance / VAE_FACTOR) / count * VAE_FACTOR }
        }
    }
}

/** All windows see the same noise and exchange predictions after each denoising step. */
internal class DiffusionCanvas(tiles: List<DiffusionTile>) {
    private val width = tiles.maxOf { it.left + it.width } / VAE_FACTOR
    private val height = tiles.maxOf { it.top + it.height } / VAE_FACTOR
    private val area = width * height
    private val covered = BooleanArray(area)
    val values = FloatArray(4 * area)

    fun beginStep() {
        covered.fill(false)
    }

    fun read(tile: DiffusionTile, target: FloatArray) {
        for (c in 0 until 4) {
            for (y in 0 until tile.rows) {
                val start = c * area + (tile.top / VAE_FACTOR + y) * width + tile.left / VAE_FACTOR
                val offset = c * tile.area + y * tile.columns
                values.copyInto(target, offset, start, start + tile.columns)
            }
        }
    }

    fun write(tile: DiffusionTile, source: FloatArray) {
        for (y in 0 until tile.rows) {
            val start = (tile.top / VAE_FACTOR + y) * width + tile.left / VAE_FACTOR
            for (x in 0 until tile.columns) {
                // Empty windows are skipped. Only blend with pixels already written this step.
                val weight = if (covered[start + x]) {
                    tile.weight(x * VAE_FACTOR + VAE_FACTOR / 2, y * VAE_FACTOR + VAE_FACTOR / 2)
                } else 1f
                covered[start + x] = true
                for (c in 0 until 4) {
                    val index = c * area + start + x
                    val value = source[c * tile.area + y * tile.columns + x]
                    values[index] = if (weight == 1f) value
                    else values[index] + (value - values[index]) * weight
                }
            }
        }
    }
}