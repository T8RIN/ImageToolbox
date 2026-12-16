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

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Rect
import androidx.core.graphics.ColorUtils
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.withSign

private const val PATCH = 16
private const val OVERLAP = 6

internal fun Bitmap.withoutBorderLines(margins: OutpaintMargins): Bitmap {
    if (width < 8 || height < 8) return this
    var result = this

    // A one-pixel matte in the source would otherwise appear twice in the reflected border.
    fun cleanEdge(left: Int, top: Int, length: Int, vertical: Boolean, reverse: Boolean) {
        val w = if (vertical) 4 else length
        val h = if (vertical) length else 4
        val edge = IntArray(w * h)
        result.getPixels(edge, 0, w, left, top, w, h)
        val stride = if (vertical) 1 else w
        val step = if (reverse) -stride else stride
        val start = if (reverse) 3 * stride else 0
        val along = if (vertical) w else 1

        var border = 0L
        var interior = 0L
        for (i in 0 until length) {
            val index = start + i * along
            if (Color.alpha(edge[index]) != 255) return
            border += difference(edge[index], edge[index + step])
            interior += difference(edge[index + step], edge[index + 2 * step])
            interior += difference(edge[index + 2 * step], edge[index + 3 * step])
        }
        // Only treat the outer row as a matte if its contrast exceeds the next two by 2.6x.
        if (border < 21L * length || border <= 1.3f * interior) return
        for (i in 0 until length) {
            val index = start + i * along
            edge[index] = edge[index + step]
        }
        if (result === this) result = copy(Bitmap.Config.ARGB_8888, true)
        result.setPixels(edge, 0, w, left, top, w, h)
    }
    if (margins.left > 0) cleanEdge(0, 0, height, true, false)
    if (margins.right > 0) cleanEdge(width - 4, 0, height, true, true)
    if (margins.top > 0) cleanEdge(0, 0, width, false, false)
    if (margins.bottom > 0) cleanEdge(0, height - 4, width, false, true)
    return result
}

internal suspend fun Bitmap.restorePhoto(
    source: Bitmap,
    bounds: Rect,
    paint: Paint,
    scale: Float
) {
    // Capture the decoder's edge before restoring the full-resolution photo.
    fun edge(x: Int, y: Int, vertical: Boolean): IntArray {
        val w = if (vertical) 1 else width
        val h = if (vertical) bounds.height() else 1
        return IntArray(w * h).also { getPixels(it, 0, w, x, y, w, h) }
    }

    val left = if (bounds.left > 0) edge(bounds.left, bounds.top, true) else null
    val right = if (bounds.right < width) edge(bounds.right - 1, bounds.top, true) else null
    val top = if (bounds.top > 0) edge(0, bounds.top, false) else null
    val bottom = if (bounds.bottom < height) edge(0, bounds.bottom - 1, false) else null
    Canvas(this).drawBitmap(source, null, bounds, paint)

    suspend fun blend(
        decoded: IntArray,
        x: Int,
        y: Int,
        vertical: Boolean,
        step: Int,
        margin: Int
    ) {
        val original = edge(x, y, vertical)
        val length = original.size
        val pixels = IntArray(length)
        val output = IntArray(length)
        val contrast = FloatArray(length)
        val fine = FloatArray(length * 3)
        val coarse = FloatArray(fine.size)
        for (i in original.indices) {
            var photoDetail = 0
            var decodedDetail = 0
            for (j in maxOf(1, i - 6)..minOf(length - 1, i + 6)) {
                photoDetail += difference(original[j], original[j - 1])
                decodedDetail += difference(decoded[j], decoded[j - 1])
            }
            contrast[i] = ((photoDetail + 32f) / (decodedDetail + 32f)).coerceIn(0.7f, 2f) - 1f
            val a = original[i]
            val b = decoded[i]
            fine[i] = (Color.red(a) - Color.red(b)).toFloat()
            fine[i + length] = (Color.green(a) - Color.green(b)).toFloat()
            fine[i + 2 * length] = (Color.blue(a) - Color.blue(b)).toFloat()
        }

        val depth = (64 * scale).roundToInt()
        val w = if (vertical) 1 else length
        val h = if (vertical) length else 1
        for (d in 1..minOf(margin, depth)) {
            currentCoroutineContext().ensureActive()
            val dx = if (vertical) x + step * d else x
            val dy = if (vertical) y else y + step * d
            getPixels(pixels, 0, w, dx, dy, w, h)
            // Fade between adjacent blur levels. Fine detail crosses only the first few
            // pixels, while the color correction reaches farther into the extension.
            val radius = Integer.highestOneBit(d)
            if (radius == d) {
                if (d > 1) coarse.copyInto(fine)
                for (i in original.indices) {
                    val prev = maxOf(0, i - radius)
                    val next = minOf(length - 1, i + radius)
                    repeat(3) { c ->
                        val k = c * length
                        coarse[k + i] = (fine[k + prev] + 2 * fine[k + i] + fine[k + next]) * 0.25f
                    }
                }
            }
            val fade = minOf(1f, (d - 1) / 4f)
            val level = (d - radius).toFloat() / radius
            val t = d.toFloat() / depth
            val weight = 1f - t * t * (3f - 2f * t)

            for (i in pixels.indices) {
                val color = pixels[i]
                val previous = pixels[maxOf(0, i - 2)]
                val next = pixels[minOf(i + 2, length - 1)]
                val amount = contrast[i] * fade
                fun match(k: Int, shift: Int): Int {
                    fun channel(pixel: Int) = pixel ushr shift and 255
                    val value = channel(color)
                    val texture =
                        (value - (channel(previous) + channel(next)) * 0.5f).coerceIn(-24f, 24f)
                    val adjustment = fine[k] + (coarse[k] - fine[k]) * level
                    return (value + weight * (adjustment + texture * amount))
                        .roundToInt().coerceIn(0, 255)
                }
                output[i] = if (d == 1 && original[i] == original[maxOf(0, i - 1)] &&
                    original[i] == original[minOf(i + 1, length - 1)]
                ) original[i] else Color.rgb(
                    match(i, 16),
                    match(i + length, 8),
                    match(i + 2 * length, 0)
                )
            }
            setPixels(output, 0, w, dx, dy, w, h)
        }
    }

    // The horizontal strips include the corrected corners of the vertical strips.
    left?.let { blend(it, bounds.left, bounds.top, true, -1, bounds.left) }
    right?.let { blend(it, bounds.right - 1, bounds.top, true, 1, width - bounds.right) }
    top?.let { blend(it, 0, bounds.top, false, -1, bounds.top) }
    bottom?.let { blend(it, 0, bounds.bottom - 1, false, 1, height - bounds.bottom) }
}

internal fun Bitmap.hasSmoothBackground(bounds: Rect): Boolean {
    val w = bounds.width()
    if (w < 2 || bounds.height() < 2) return false

    val rows = IntArray(w * 2)
    val stride = maxOf(2, maxOf(w, bounds.height()) / TILE_SIZE)
    var variation = 0L
    var count = 0
    for (y in bounds.top until bounds.bottom - 1 step stride) {
        getPixels(rows, 0, w, bounds.left, y, w, 2)
        for (x in 1 until w step stride) {
            variation += difference(rows[w + x], rows[w + x - 1]) + difference(rows[w + x], rows[x])
            count += 6
        }
    }
    // One percent of the RGB range, measured before filling the margins.
    return variation < count * 2.55f
}

// Match small overlapping patches to the existing edge before adding diffusion noise.
internal suspend fun Bitmap.extendBackground(
    bounds: Rect,
    matchEdge: Boolean,
    wideSearch: Boolean,
    smoothBackground: Boolean
) {
    if (bounds.isEmpty) return

    suspend fun extend(horizontal: Boolean, reverse: Boolean) {
        val depth = if (horizontal) bounds.width() else bounds.height()
        val length = if (horizontal) bounds.height() else width
        val edge = if (horizontal) {
            if (reverse) bounds.left else bounds.right
        } else {
            if (reverse) bounds.top else bounds.bottom
        }
        val margin = if (reverse) edge else (if (horizontal) width else height) - edge
        if (margin == 0 || depth < PATCH + OVERLAP) return

        // Look past foreground objects touching the border for a matching background.
        val context = minOf(if (wideSearch) 112 else 72, depth)
        val reach = if (wideSearch) 112 else 28
        val offsetCost = if (wideSearch) 3 else 10
        val band = context + margin
        val w = if (horizontal) band else length
        val h = if (horizontal) length else band
        val origin = if (reverse) 0 else edge - context
        val left = if (horizontal) origin else 0
        val top = if (horizontal) bounds.top else origin
        val pixels = IntArray(w * h)
        getPixels(pixels, 0, w, left, top, w, h)
        val step = if (horizontal) 1 else w
        val along = if (horizontal) w else 1
        val across = if (reverse) -step else step
        val start = if (reverse) (margin - 1) * step else context * step

        for (x in 0 until margin step PATCH) {
            currentCoroutineContext().ensureActive()
            val count = minOf(PATCH, margin - x)
            // Avoid repeating the same strip in every subsequent patch.
            val nearest = if (matchEdge && x > 0) {
                val size = if (wideSearch) PATCH else count
                minOf(size + OVERLAP, context - OVERLAP)
            } else count
            for (y in 0 until length step PATCH) {
                val lines = minOf(PATCH, length - y)
                val dst = start + x * across + y * along
                // A flat patch can match the edge color even when it loses all the texture.
                var texture = 0
                if (smoothBackground) {
                    for (j in 0 until lines step 2) {
                        val anchor = start + (y + j) * along
                        for (i in 1 until count step 4) {
                            val k = anchor - i * across
                            texture += minOf(96, difference(pixels[k], pixels[k - across]))
                        }
                    }
                }
                var best = Int.MAX_VALUE
                var src = 0
                val overlap = if (y == 0) 0 else OVERLAP
                for (offset in maxOf(overlap, y - reach)..minOf(length - lines, y + reach) step 2) {
                    // Sample distant candidates more sparsely, staggering adjacent rows.
                    val shift = abs(offset - y)
                    val stride = if (wideSearch && shift > 24) 6 else 2
                    val first =
                        if (stride == 2) nearest else nearest + (-offset - nearest).mod(stride)
                    for (distance in first..context - OVERLAP step stride) {
                        val candidate = start - distance * across + offset * along
                        var error = shift * offsetCost + distance
                        var detail = 0
                        for (j in -overlap until lines step 2) {
                            val end = if (j < 0) count else 0
                            for (i in -OVERLAP until end step 2) {
                                val index = i * across + j * along
                                error += difference(pixels[dst + index], pixels[candidate + index])
                            }
                            if (matchEdge && j >= 0) {
                                val guide = pixels[start - across + (y + j) * along]
                                for (i in 1 until count step 4) {
                                    val sample = candidate + i * across + j * along
                                    val mismatch = difference(pixels[sample], guide)
                                    // A single bright spot should not attract the same patch repeatedly.
                                    if (!wideSearch) {
                                        error += mismatch
                                        continue
                                    }
                                    val diff = difference(pixels[sample], pixels[sample - across])
                                    if (smoothBackground) {
                                        detail += minOf(96, diff)
                                        error += minOf(mismatch, 240)
                                    } else error += minOf(mismatch, 320) + diff
                                }
                            }
                            if (error >= best) break
                        }
                        if (smoothBackground) error += 5 * abs(texture - detail)
                        if (error < best) {
                            best = error
                            src = candidate
                        }
                    }
                }
                for (j in -overlap until lines) {
                    for (i in -minOf(x, OVERLAP) until count) {
                        val index = i * across + j * along
                        val color = pixels[src + index]
                        pixels[dst + index] = if (i >= 0 && j >= 0) color else {
                            val weight = (OVERLAP + minOf(i, j) + 1f) / (OVERLAP + 1f)
                            ColorUtils.blendARGB(pixels[dst + index], color, weight)
                        }
                    }
                }
            }
        }
        // Continue the local gradient into the patch instead of reflecting it back at the edge.
        for (j in 0 until length) {
            val anchor = start + j * along
            val outer = pixels[anchor - across]
            val inner = pixels[anchor - 4 * across]
            for (i in 0 until minOf(OVERLAP, margin)) {
                val weight = if (smoothBackground) {
                    minOf(1f, (i + 1) / 3f)
                } else i.toFloat() / OVERLAP
                fun channel(a: Int, b: Int) =
                    (a + ((a - b) * (i + 1) / 3).coerceIn(-24, 24)).coerceIn(0, 255)

                val sample = Color.rgb(
                    channel(Color.red(outer), Color.red(inner)),
                    channel(Color.green(outer), Color.green(inner)),
                    channel(Color.blue(outer), Color.blue(inner))
                )
                val index = anchor + i * across
                pixels[index] =
                    ColorUtils.blendARGB(sample, pixels[index], weight * weight * (3 - 2 * weight))
            }
        }
        setPixels(pixels, 0, w, left, top, w, h)
    }

    extend(horizontal = true, reverse = true)
    extend(horizontal = true, reverse = false)
    extend(horizontal = false, reverse = true)
    extend(horizontal = false, reverse = false)
}

// Recover fine texture from the prepared background where its colors still match the result.
internal suspend fun DiffusionTile.restoreTexture(
    background: Bitmap,
    photo: Rect,
    rgb: FloatArray,
    scale: Float,
    lightning: Boolean
) {
    val w = minOf(width, background.width - left)
    val h = minOf(height, background.height - top)
    // Measure detail at the output pixel scale when a small photo was enlarged for SDXL.
    val radius = scale.roundToInt().coerceIn(1, 2)
    if (minOf(w, h) <= 2 * radius) return

    val area = width * height
    val luma = FloatArray(area) { i ->
        val value = (2 * rgb[i] + 5 * rgb[i + area] + rgb[i + 2 * area]) / 8f
        (value + 1f) * 127.5f
    }
    val rows = IntArray(w * (2 * radius + 1))
    fun light(i: Int): Float {
        val color = rows[i]
        return (2 * Color.red(color) + 5 * Color.green(color) + Color.blue(color)) / 8f
    }

    fun detail(i: Int, r: Int) = luma[i] - (luma[i - r] + luma[i + r] +
            luma[i - r * width] + luma[i + r * width]) * 0.25f

    for (y in radius until h - radius) {
        currentCoroutineContext().ensureActive()
        val dy = maxOf(photo.top - top - y, top + y - photo.bottom + 1)
        if (dy <= 0 && left >= photo.left && left + w <= photo.right) continue
        background.getPixels(rows, 0, w, left, top + y - radius, w, 2 * radius + 1)
        for (x in radius until w - radius) {
            val distance = maxOf(dy, photo.left - left - x, left + x - photo.right + 1)
            if (distance <= 0) continue

            val i = y * width + x
            val j = radius * w + x
            val center = light(j)
            val texture = center - (light(j - radius) + light(j + radius) +
                    light(j - w * radius) + light(j + w * radius)) * 0.25f

            val source = abs(texture)
            val decoded = abs(detail(i, radius))
            val missing = (source - decoded).coerceIn(0f, 16f).withSign(texture)
            val similarity = (1f - abs(center - luma[i]) / 48f).coerceAtLeast(0f)

            // Keep the decoder's edges and fade in the correction outside the photo.
            val spread = minOf(2, minOf(x, w - 1 - x), minOf(y, h - 1 - y))
            val boost = if (radius == 2) 0.7f else 0.5f * (source + 1) / (source + decoded + 2)
            val sharpen = boost * detail(i, spread).coerceIn(-16f, 16f)
            // Lightning can outline clouds and shadows with a bright rim after two steps.
            val correction = if (lightning) {
                val shift = luma[i] - center
                val excess = (abs(shift) - 20f - source).coerceAtLeast(0f).withSign(shift)
                sharpen * similarity - 0.72f * excess
            } else sharpen
            val delta = (correction + 0.75f * similarity * missing) *
                    minOf(1f, distance / 5f) / 127.5f
            rgb[i] += delta
            rgb[i + area] += delta
            rgb[i + 2 * area] += delta
        }
    }
}

private fun difference(a: Int, b: Int): Int =
    abs(Color.red(a) - Color.red(b)) +
            abs(Color.green(a) - Color.green(b)) +
            abs(Color.blue(a) - Color.blue(b))