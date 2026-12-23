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

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TileGridTest {

    @Test
    fun balancedTilesKeepBoundsOverlapAndOrder() {
        for (limit in listOf(128, 256, 512, 1024, 2048)) {
            for (overlap in listOf(0, 15, 16, 32, 64, 128).filter { it < limit }) {
                for (width in listOf(1, limit - 1, limit, limit + 1, 352, 2048, 4097)) {
                    val height = limit + 7
                    val grid = TileGrid.from(width, height, limit, overlap)
                    val tiles = grid.tiles(balance = true)
                    val largest = tiles.first().area

                    assertEquals(grid.columns * grid.rows, tiles.size)
                    tiles.forEachIndexed { index, tile ->
                        val area = tile.area
                        assertEquals(index, tile.index)
                        assertTrue(area.width in 1..minOf(limit, largest.width))
                        assertTrue(area.height in 1..minOf(limit, largest.height))
                        val left = tiles.getOrNull(index - 1)?.area
                        val top = tiles.getOrNull(index - grid.columns)?.area
                        if (tile.position.column == 0) {
                            assertEquals(0, area.x)
                        } else {
                            assertEquals(overlap, left!!.x + left.width - area.x)
                        }
                        if (top == null) {
                            assertEquals(0, area.y)
                        } else {
                            assertEquals(overlap, top.y + top.height - area.y)
                        }
                        if (tile.position.column == grid.columns - 1) {
                            assertEquals(width, area.x + area.width)
                        }
                        if (tile.position.row == grid.rows - 1) {
                            assertEquals(height, area.y + area.height)
                        }
                    }
                }
            }
        }
    }

    @Test
    fun fixedTilesKeepTheirOriginalStep() {
        val grid = TileGrid.from(352, 231, 128, 16)
        val tiles = grid.tiles(balance = false)

        assertEquals(listOf(0, 112, 224, 0, 112, 224), tiles.map { it.area.x })
        assertEquals(listOf(0, 0, 0, 112, 112, 112), tiles.map { it.area.y })
    }
}