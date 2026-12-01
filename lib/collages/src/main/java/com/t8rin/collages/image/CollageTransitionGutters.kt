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

package com.t8rin.collages.image

import android.graphics.Matrix
import android.graphics.Path
import android.graphics.PathMeasure
import android.graphics.RectF
import android.graphics.Region
import kotlin.math.ceil
import kotlin.math.hypot
import kotlin.math.min
import kotlin.math.roundToInt

internal class CollageTransitionGutters private constructor(
    private val slots: Array<Region?>,
    private val extensions: Region,
    private val pairWidths: FloatArray,
    private val toCanvas: Matrix,
    private val fillsBounds: Boolean
) {
    fun extends(index: Int) = slots[index] != null

    fun width(a: Int, b: Int): Float = pairWidths[(a - 1) * slots.size + b - 1]

    fun extent(index: Int): RectF? = slots[index]?.let {
        RectF(it.bounds).also(toCanvas::mapRect)
    }

    fun contour(index: Int): Path? = slots[index]?.boundaryPath?.let {
        smoothGutterContour(it).apply { transform(toCanvas) }
    }

    fun closeOutline(outline: Path, bounds: RectF) {
        if (fillsBounds) {
            outline.rewind()
            outline.addRect(bounds, Path.Direction.CW)
        } else {
            val strip = extensions.boundaryPath
            strip.transform(toCanvas)
            val limits = Path().apply { addRect(bounds, Path.Direction.CW) }
            strip.op(limits, Path.Op.INTERSECT)
            outline.op(strip, Path.Op.UNION)
        }
    }

    companion object {
        // Look for short spans of background bounded by different photos. Their nearest
        // neighbours own the two halves, including where three or more corridors meet.
        fun fill(
            owners: IntArray, w: Int, h: Int, sx: Float, sy: Float,
            bounds: RectF, slotCount: Int, allow: (Int, Int) -> Boolean
        ): CollageTransitionGutters? {
            if (slotCount < 2 || bounds.isEmpty) return null
            val distance = FloatArray(owners.size)
            val nearest = IntArray(owners.size)
            val widths = FloatArray(slotCount * slotCount)
            val samples = IntArray(widths.size)
            val hairlineCrossings = IntArray(widths.size)
            var found = false
            fun scan(start: Int, stride: Int, count: Int, unit: Float, pixels: Float) {
                val limit = (.03f / unit + .5f).toInt()
                var previous = 0
                var gap = 0
                var pixel = start
                for (i in 0 until count) {
                    val id = owners[pixel]
                    if (id == 0) {
                        gap++
                    } else {
                        if (previous != 0 && previous != id && gap in 1..limit && allow(
                                previous,
                                id
                            )
                        ) {
                            val pair = (min(id, previous) - 1) * slotCount + maxOf(id, previous) - 1
                            if (gap >= 2) {
                                found = true
                                widths[pair] += gap * pixels
                                samples[pair]++
                            } else if (++hairlineCrossings[pair] >= 8) {
                                // At export resolution one mask texel can span several photo pixels.
                                // Keep the normal blend width on these narrow joins.
                                found = true
                            }
                            for (j in 1..gap) {
                                val p = pixel - (gap + 1 - j) * stride
                                val d = min(j, gap + 1 - j) * unit
                                if (distance[p] == 0f || d < distance[p]) {
                                    distance[p] = d
                                    nearest[p] = if (2 * j <= gap + 1) previous else id
                                }
                            }
                        }
                        previous = id
                        gap = 0
                    }
                    pixel += stride
                }
            }

            val dx = 1f / sx
            val dy = 1f / sy
            val column = dx / bounds.width()
            val row = dy / bounds.height()
            val diagonal = hypot(column, row)
            val diagonalPixels = hypot(dx, dy)
            for (x in 0 until w) {
                scan(x, w, h, row, dy)
                scan(x, w + 1, min(w - x, h), diagonal, diagonalPixels)
                scan(x, w - 1, min(x + 1, h), diagonal, diagonalPixels)
            }
            for (y in 0 until h) {
                scan(y * w, 1, w, column, dx)
                if (y == 0) continue
                scan(y * w, w + 1, min(w, h - y), diagonal, diagonalPixels)
                scan(y * w + w - 1, w - 1, min(w, h - y), diagonal, diagonalPixels)
            }
            if (!found) return null
            if (slotCount >= 3) fillGutterJunctions(owners, nearest, distance, w, h)
            for (i in widths.indices) if (samples[i] > 0) {
                widths[i] /= samples[i]
                widths[(i % slotCount) * slotCount + i / slotCount] = widths[i]
            }
            val slots = arrayOfNulls<Region>(slotCount)
            val extensions = Region()
            val left = (bounds.left * sx).roundToInt().coerceIn(0, w)
            val top = (bounds.top * sy).roundToInt().coerceIn(0, h)
            val right = (bounds.right * sx).roundToInt().coerceIn(left, w)
            val bottom = (bounds.bottom * sy).roundToInt().coerceIn(top, h)
            var fillsBounds = true
            for (y in 0 until h) {
                var x = 0
                while (x < w) {
                    val from = x++
                    val id = nearest[y * w + from]
                    if (id == 0) continue
                    while (x < w && nearest[y * w + x] != 0) x++
                    // Overlap the two original vector edges by a grid pixel to cover rounding.
                    extensions.op(from - 1, y - 1, x + 1, y + 2, Region.Op.UNION)
                    for (i in from until x) {
                        val owner = nearest[y * w + i]
                        owners[y * w + i] = owner
                        if (slots[owner - 1] == null) slots[owner - 1] = Region()
                    }
                }
            }
            for (y in 0 until h) {
                var x = 0
                while (x < w) {
                    val from = x++
                    val id = owners[y * w + from]
                    while (x < w && owners[y * w + x] == id) x++
                    if (id != 0) slots[id - 1]?.op(from, y, x, y + 1, Region.Op.UNION)
                    else if (y in top until bottom && x > left && from < right) fillsBounds = false
                }
            }
            return CollageTransitionGutters(
                slots,
                extensions,
                widths,
                Matrix().apply { setScale(dx, dy) },
                fillsBounds
            )
        }
    }
}

// A three-way junction can be wider than any of its arms along every scan direction.
// Fill only small enclosed islands next to a recovered gutter and at least three photos.
private fun fillGutterJunctions(
    owners: IntArray,
    nearest: IntArray,
    visited: FloatArray,
    w: Int,
    h: Int
) {
    val limit = (.03f * .03f * w * h).toInt().coerceAtLeast(4)
    val queue = IntArray(limit)
    val boundary = IntArray(limit * 4)
    val steps = intArrayOf(-1, 1, -w, w)
    for (y in 1 until h - 1) for (x in 1 until w - 1) {
        val seed = y * w + x
        if (owners[seed] != 0 || nearest[seed] != 0 || visited[seed] < 0f ||
            steps.none { nearest[seed + it] != 0 }
        ) continue
        var head = 0
        var tail = 1
        var count = 0
        var first = 0
        var second = 0
        var junction = false
        var enclosed = true
        queue[0] = seed
        visited[seed] = -1f
        while (head < tail && enclosed) {
            val p = queue[head++]
            if (p < w || p >= (h - 1) * w || p % w == 0 || p % w == w - 1) {
                enclosed = false
                break
            }
            for (step in steps) {
                val n = p + step
                val id = maxOf(owners[n], nearest[n])
                if (id != 0) {
                    boundary[count++] = n
                    if (first == 0) first = id
                    else if (first != id && second == 0) second = id
                    else if (id != first && id != second) junction = true
                } else if (visited[n] != -1f) {
                    if (tail == limit || visited[n] == -2f) {
                        enclosed = false
                        break
                    }
                    visited[n] = -1f
                    queue[tail++] = n
                }
            }
        }
        for (i in 0 until tail) {
            val p = queue[i]
            if (!enclosed || !junction) {
                visited[p] = -2f
                continue
            }
            var best = Float.POSITIVE_INFINITY
            for (j in 0 until count) {
                val n = boundary[j]
                val dx = (p % w - n % w).toFloat() / w
                val dy = (p / w - n / w).toFloat() / h
                val d = dx * dx + dy * dy
                if (d < best) {
                    best = d
                    nearest[p] = maxOf(owners[n], nearest[n])
                }
            }
        }
    }
}

private fun smoothGutterContour(path: Path): Path {
    val measure = PathMeasure(path, true)
    val result = Path()
    val sample = FloatArray(2)
    do {
        val count = ceil(measure.length).toInt()
        if (count < 3) continue
        val px = FloatArray(count)
        val py = FloatArray(count)
        for (i in 0 until count) {
            measure.getPosTan(measure.length * i / count, sample, null)
            px[i] = sample[0]
            py[i] = sample[1]
        }
        for (i in 0 until count) {
            var x = 0f
            var y = 0f
            for (j in -2..2) {
                val k = (i + j + count) % count
                x += px[k]
                y += py[k]
            }
            if (i == 0) result.moveTo(x / 5, y / 5) else result.lineTo(x / 5, y / 5)
        }
        result.close()
    } while (measure.nextContour())
    return result
}