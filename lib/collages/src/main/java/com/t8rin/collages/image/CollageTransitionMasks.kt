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

import android.graphics.Bitmap
import android.graphics.BitmapShader
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ComposeShader
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PathMeasure
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.RectF
import android.graphics.Shader
import android.os.Build
import androidx.core.graphics.createBitmap
import androidx.core.graphics.withSave
import com.t8rin.collages.geometry.ImageTransform
import com.t8rin.collages.model.CollageSlotStyle
import com.t8rin.collages.model.CollageTransition
import com.t8rin.collages.model.blendFraction
import java.nio.ByteBuffer
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

internal class CollageTransitionMasks(
    width: Int,
    height: Int,
    paths: List<Path>,
    widthPercent: Float,
    transition: CollageTransition,
    quickPreview: Boolean = false,
    slotStyles: List<CollageSlotStyle> = emptyList()
) {
    private val seams: List<TransitionSeam>
    private val customized = slotStyles.any { it.transition != null }
    private val outline = Path()
    private val hardEdgesOnly: Boolean
    val masks: List<CollageTransitionMask?>

    fun release() = masks.forEach { it?.release() }

    fun finish(bitmap: Bitmap, cachePanOverlay: Boolean = false): Bitmap? {
        val overlay = if (cachePanOverlay && seams.any { it.hasEdges }) {
            bitmap.copy(Bitmap.Config.ARGB_8888, true)
        } else null
        for (seam in seams) seam.draw(bitmap)
        overlay?.let { extractPanOverlay(it, bitmap) }
        clipOutline(Canvas(bitmap))
        return overlay
    }

    fun clipOutline(canvas: Canvas) {
        if (!hardEdgesOnly) canvas.drawPath(outline, clearOutside)
    }

    init {
        // A fixed sampling grid keeps the transition identical at preview and export resolutions.
        val shortSide = min(width, height).toFloat()
        val longSide = max(width, height).toFloat()
        val gridSize = if (quickPreview) 192f else 512f
        val usesPattern =
            transition.usesPatternMask || slotStyles.any { it.transition?.usesPatternMask == true }
        val scale = if (usesPattern) {
            val patternSize = if (quickPreview) 72f else 192f
            val limit = if (quickPreview) 512f else 2048f
            max(gridSize / longSide, min(patternSize / shortSide, limit / longSide))
        } else {
            gridSize / longSide
        }
        val w = (width * scale).roundToInt().coerceAtLeast(1)
        val h = (height * scale).roundToInt().coerceAtLeast(1)
        val sx = w.toFloat() / width
        val sy = h.toFloat() / height
        val bitmap = createBitmap(w, h)
        val owners = IntArray(w * h)
        val canvas = Canvas(bitmap)
        canvas.scale(sx, sy)
        val paint = Paint().apply { isAntiAlias = false }
        paths.forEachIndexed { index, path ->
            outline.op(path, Path.Op.UNION)
            paint.color = Color.BLACK or (index + 1)
            canvas.drawPath(path, paint)
        }
        bitmap.getPixels(owners, 0, w, 0, 0, w, h)
        bitmap.recycle()
        val slotPixels = IntArray(paths.size + 1)
        for (i in owners.indices) {
            val id = owners[i] and 0xffffff
            owners[i] = id
            slotPixels[id]++
        }
        val slotBounds = paths.map { path -> RectF().also { path.computeBounds(it, true) } }
        // Area divided by the longer side gives the visible thickness of narrow or angled slots.
        var slotSize = shortSide
        for ((index, bounds) in slotBounds.withIndex()) {
            val pixels = slotPixels[index + 1]
            val length = max(bounds.width(), bounds.height())
            if (pixels > 0 && length > 0f) {
                slotSize = min(slotSize, pixels / (sx * sy * length))
            }
        }
        fun seam(type: CollageTransition, percent: Float) = TransitionSeam(
            type,
            if (type == CollageTransition.None) 0f else collageTransitionBand(slotSize, percent)
        )

        val global = seam(transition, widthPercent)
        val local = if (customized) paths.indices.map { index ->
            val style = slotStyles.getOrNull(index)
            style?.transition?.let { seam(it, style.transitionWidth ?: widthPercent) }
        } else emptyList()
        seams = (listOf(global) + local.filterNotNull()).distinct()
        val localIds =
            IntArray(local.size + 1) { id -> local.getOrNull(id - 1)?.let(seams::indexOf) ?: -1 }

        // A single override covers both faces. With two overrides each photo controls its own face.
        fun seamId(owner: Int, neighbor: Int): Int {
            val own = localIds[owner]
            return if (own >= 0) own else localIds[neighbor].coerceAtLeast(0)
        }

        fun owner(x: Float, y: Float): Int {
            val column = floor(x * sx).toInt()
            val row = floor(y * sy).toInt()
            return if (column in 0 until w && row in 0 until h) owners[row * w + column] else 0
        }

        val visiblePaths = arrayOfNulls<Path>(paths.size)
        fun visiblePath(index: Int): Path = visiblePaths[index] ?: Path(paths[index]).also { clip ->
            for (next in index + 1 until paths.size) {
                if (RectF.intersects(slotBounds[index], slotBounds[next])) clip.op(
                    paths[next],
                    Path.Op.DIFFERENCE
                )
            }
            visiblePaths[index] = clip
        }

        val collageBounds = RectF().also { outline.computeBounds(it, true) }
        if (!collageBounds.intersect(
                0f,
                0f,
                width.toFloat(),
                height.toFloat()
            )
        ) collageBounds.setEmpty()
        outline.toggleInverseFillType()
        val needsEdges = seams.any {
            !it.transition.usesPatternMask && it.transition != CollageTransition.None &&
                    it.transition != CollageTransition.Smooth
        }
        if (needsEdges) {
            paths.forEachIndexed { index, path ->
                val id = index + 1
                addSharedEdges(
                    path,
                    id,
                    1f / scale,
                    ::owner,
                    customized
                ) { neighbor, measure, start, end ->
                    val first = if (customized) seams[seamId(id, neighbor)] else global
                    val second = if (customized) seams[seamId(neighbor, id)] else global
                    if (first === second) first.add(measure, start, end)
                    else {
                        first.add(measure, start, end, visiblePath(index))
                        second.add(measure, start, end, visiblePath(neighbor - 1))
                    }
                }
            }
        }

        val slotBands = FloatArray(paths.size) { if (customized) 0f else global.blendBand }
        val neighbors =
            if (customized) Array(paths.size + 1) { IntArray(paths.size + 1) { -1 } } else null
        if (neighbors != null) {
            fun connect(a: Int, b: Int) {
                if (a == b || a == 0 || b == 0 || neighbors[a][b] >= 0) return
                val intoB = seamId(b, a)
                val intoA = seamId(a, b)
                neighbors[a][b] = intoB
                neighbors[b][a] = intoA
                slotBands[a - 1] = max(slotBands[a - 1], seams[intoB].blendBand)
                slotBands[b - 1] = max(slotBands[b - 1], seams[intoA].blendBand)
            }
            for (y in 0 until h) {
                for (x in 0 until w) {
                    val pixel = y * w + x
                    if (x > 0) connect(owners[pixel], owners[pixel - 1])
                    if (y > 0) connect(owners[pixel], owners[pixel - w])
                }
            }
        }

        hardEdgesOnly = slotBands.all { it == 0f }
        if (hardEdgesOnly) {
            masks = paths.indices.map { index ->
                val visible = visiblePath(index)
                val bounds = RectF().also { visible.computeBounds(it, true) }
                if (visible.isEmpty || !bounds.intersect(collageBounds)) null
                else CollageTransitionMask(bounds, slotBounds[index], shape = visible)
            }
        } else {
            // Integral images give the coverage of every neighbour in the same footprint.
            // Quantizing cumulative coverage keeps all masks summing to exactly 255 at junctions.
            val sums = IntArray((w + 1) * (h + 1))
            val area = IntArray(w * h)
            val accumulated = IntArray(w * h)
            val footprints = seams.map { seam -> TransitionFootprint(w, h, sx, sy, seam.blendBand) }
            val patterns = seams.map { seam ->
                if (seam.transition.usesPatternMask) {
                    CollageTransitionPattern(seam.transition, max(slotSize, shortSide * .4f))
                } else null
            }

            fun sumOwners(id: Int, x0: Int, y0: Int, x1: Int, y1: Int) {
                val stride = w + 1
                sums.fill(0, y0 * stride + x0, y0 * stride + x1 + 1)
                for (y in y0 until y1) {
                    sums[(y + 1) * stride + x0] = 0
                    var row = 0
                    for (x in x0 until x1) {
                        val value = owners[y * w + x]
                        if (if (id == 0) value != 0 else value == id) row++
                        sums[(y + 1) * stride + x + 1] = sums[y * stride + x + 1] + row
                    }
                }
            }

            sumOwners(0, 0, 0, w, h)
            val allSums = if (customized) sums.copyOf() else sums
            if (!customized) {
                for (y in 0 until h) {
                    for (x in 0 until w) {
                        area[y * w + x] = footprints[0].coverage(sums, x, y, 0, 0, w, h)
                    }
                }
            }
            val pending = mutableListOf<LocalTransitionMask>()
            val outputOwners = if (customized) extendOuterEdges(owners, w, h) else owners
            masks = paths.mapIndexed { index, path ->
                if (path.isEmpty) return@mapIndexed null
                val bounds = slotBounds[index]
                val band = slotBands[index]
                val imageBounds = RectF(bounds).apply { inset(-band / 2f, -band / 2f) }
                if (!imageBounds.intersect(collageBounds)) return@mapIndexed null
                val rx = max(.5f, band * sx / 2f)
                val ry = max(.5f, band * sy / 2f)
                val x0 = floor(bounds.left * sx - rx - 1).toInt().coerceIn(0, w - 1)
                val y0 = floor(bounds.top * sy - ry - 1).toInt().coerceIn(0, h - 1)
                val x1 = ceil(bounds.right * sx + rx + 1).toInt().coerceIn(x0 + 1, w)
                val y1 = ceil(bounds.bottom * sy + ry + 1).toInt().coerceIn(y0 + 1, h)
                val mask = createBitmap(x1 - x0, y1 - y0, Bitmap.Config.ALPHA_8)
                val rowBytes = mask.rowBytes
                val alpha = ByteArray(rowBytes * mask.height)
                sumOwners(index + 1, x0, y0, x1, y1)
                for (y in y0 until y1) {
                    for (x in x0 until x1) {
                        val pixel = y * w + x
                        val owner = outputOwners[pixel]
                        val seam = if (neighbors == null) 0 else neighbors[index + 1][owner]
                        if (seam < 0 || customized && seams[seam].blendBand == 0f) continue
                        val footprint = footprints[seam]
                        val covered = footprint.coverage(sums, x, y, x0, y0, x1, y1)
                        if (covered == 0) continue
                        val total = if (customized) footprint.coverage(allSums, x, y, 0, 0, w, h)
                        else area[pixel]
                        val before = if (customized) {
                            if (index + 1 < owner) 0 else total - covered
                        } else accumulated[pixel]
                        val after = before + covered
                        val pattern = patterns[seam]
                        val weight = when {
                            covered == total -> 255
                            pattern != null -> pattern.weight(
                                (x + .5f) / sx, (y + .5f) / sy, before, after, total
                            )

                            else -> (after * 255 + total / 2) / total - (before * 255 + total / 2) / total
                        }
                        if (customized) area[pixel] += weight else accumulated[pixel] = after
                        alpha[(y - y0) * rowBytes + x - x0] = weight.toByte()
                    }
                }
                if (customized) pending += LocalTransitionMask(index + 1, x0, y0, mask, alpha)
                else mask.copyPixelsFromBuffer(ByteBuffer.wrap(alpha))
                val destination = RectF(x0 / sx, y0 / sy, x1 / sx, y1 / sy)
                CollageTransitionMask(destination, imageBounds, mask = mask)
            }
            for (mask in pending) mask.finish(w, outputOwners, area, accumulated)
        }
    }
}

internal fun collageTransitionBand(slotSize: Float, widthPercent: Float): Float {
    val fraction = widthPercent.coerceIn(1f, 100f) / 100f
    return slotSize * fraction * (.4f + .6f * fraction)
}

private data class TransitionSeam(val transition: CollageTransition, val band: Float) {
    val blendBand = band * transition.blendFraction
    private val edges = Path()
    private val clipped = mutableMapOf<Path, Path>()
    val hasEdges get() = !edges.isEmpty || clipped.isNotEmpty()

    fun add(measure: PathMeasure, start: Float, end: Float, clip: Path? = null) {
        val target = if (clip == null) edges else clipped.getOrPut(clip) { Path() }
        val segment = Path()
        if (measure.getSegment(start, end, segment, true)) target.addPath(segment)
    }

    fun draw(bitmap: Bitmap) {
        applyCollageTransitionEffect(bitmap, transition, edges, band)
        for ((clip, path) in clipped) applyCollageTransitionEffect(
            bitmap,
            transition,
            path,
            band,
            clip
        )
    }
}

private class TransitionFootprint(w: Int, h: Int, sx: Float, sy: Float, band: Float) {
    private val stride = w + 1
    private val rx = max(.5f, band * sx / 2f)
    private val ry = max(.5f, band * sy / 2f)
    private val left = IntArray(w) { floor(it + .5f - rx).toInt().coerceAtLeast(0) }
    private val right = IntArray(w) { ceil(it + .5f + rx).toInt().coerceAtMost(w) }
    private val innerLeft = IntArray(w) { floor(it + .5f - rx * .57f).toInt().coerceAtLeast(0) }
    private val innerRight = IntArray(w) { ceil(it + .5f + rx * .57f).toInt().coerceAtMost(w) }
    private val innerTop = IntArray(h) { floor(it + .5f - ry * .48f).toInt().coerceAtLeast(0) }
    private val innerBottom = IntArray(h) { ceil(it + .5f + ry * .48f).toInt().coerceAtMost(h) }
    private val top = IntArray(h) { floor(it + .5f - ry).toInt().coerceAtLeast(0) }
    private val bottom = IntArray(h) { ceil(it + .5f + ry).toInt().coerceAtMost(h) }

    fun coverage(sums: IntArray, x: Int, y: Int, x0: Int, y0: Int, x1: Int, y1: Int): Int {
        fun rectangle(l: Int, t: Int, r: Int, b: Int): Int =
            sums[b * stride + r] - sums[t * stride + r] - sums[b * stride + l] + sums[t * stride + l]

        val l = max(innerLeft[x], x0)
        val r = min(innerRight[x], x1)
        val t = max(innerTop[y], y0)
        val b = min(innerBottom[y], y1)
        // Three strips approximate a disk, keeping a diagonal join close to its selected width.
        return rectangle(max(left[x], x0), t, min(right[x], x1), b) +
                rectangle(l, max(top[y], y0), r, t) + rectangle(l, b, r, min(bottom[y], y1))
    }
}

// Extend edge colors by one mask texel so the vector outline alone antialiases the rim.
private fun extendOuterEdges(owners: IntArray, width: Int, height: Int): IntArray {
    val extended = owners.copyOf()
    for (y in 0 until height) {
        for (x in 0 until width) {
            val pixel = y * width + x
            if (owners[pixel] != 0) continue
            for (row in max(0, y - 1)..min(height - 1, y + 1)) {
                for (column in max(0, x - 1)..min(width - 1, x + 1)) {
                    val neighbor = owners[row * width + column]
                    if (neighbor != 0) extended[pixel] = neighbor
                }
            }
        }
    }
    return extended
}

private class LocalTransitionMask(
    private val id: Int,
    private val x0: Int,
    private val y0: Int,
    private val mask: Bitmap,
    private val alpha: ByteArray
) {
    fun finish(width: Int, owners: IntArray, foreignWeights: IntArray, accumulated: IntArray) {
        val rowBytes = mask.rowBytes
        for (y in 0 until mask.height) {
            for (x in 0 until mask.width) {
                val pixel = (y0 + y) * width + x0 + x
                val offset = y * rowBytes + x
                val foreign = foreignWeights[pixel]
                // Keep whatever the neighbors did not cover. Overlapping patterns can exceed 255 at a junction.
                val weight = if (owners[pixel] == id) (255 - foreign).coerceAtLeast(0)
                else alpha[offset].toInt() and 255
                val total = max(255, foreign)
                val before = accumulated[pixel]
                val after = before + weight
                accumulated[pixel] = after
                alpha[offset] = if (foreign <= 255) weight.toByte() else {
                    ((after * 255 + total / 2) / total - (before * 255 + total / 2) / total).toByte()
                }
            }
        }
        mask.copyPixelsFromBuffer(ByteBuffer.wrap(alpha))
    }
}

private fun addSharedEdges(
    path: Path,
    id: Int,
    step: Float,
    owner: (Float, Float) -> Int,
    separateNeighbors: Boolean,
    segment: (Int, PathMeasure, Float, Float) -> Unit
) {
    val measure = PathMeasure(path, false)
    val mid = FloatArray(2)
    val tangent = FloatArray(2)
    do {
        val count = ceil(measure.length / (step * 2)).toInt().coerceAtLeast(1)
        val interval = measure.length / count
        var start = 0f
        var active = 0
        for (i in 0 until count) {
            if (!measure.getPosTan((i + .5f) * interval, mid, tangent)) continue
            val dx = tangent[1] * step * 1.25f
            val dy = -tangent[0] * step * 1.25f
            val a = owner(mid[0] - dx, mid[1] - dy)
            val b = owner(mid[0] + dx, mid[1] + dy)
            val next = if (a != 0 && b != 0 && a != b && max(a, b) == id) {
                if (separateNeighbors) min(a, b) else 1
            } else 0
            if (active != next) {
                if (active != 0) segment(active, measure, start, i * interval)
                start = i * interval
                active = next
            }
        }
        if (active != 0) segment(active, measure, start, measure.length)
    } while (measure.nextContour())
}

internal class CollageTransitionMask(
    val bounds: RectF,
    private val imageBounds: RectF,
    private val mask: Bitmap? = null,
    private val shape: Path? = null
) {
    private val maskShader = mask?.let {
        BitmapShader(it, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP).apply {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                filterMode = BitmapShader.FILTER_MODE_LINEAR
            }
            setLocalMatrix(Matrix().apply {
                setRectToRect(
                    RectF(0f, 0f, it.width.toFloat(), it.height.toFloat()),
                    bounds,
                    Matrix.ScaleToFit.FILL
                )
            })
        }
    }

    private var drawnOnHardware = false

    fun release() {
        // A display list can still refer to this texture after the gesture finishes.
        if (!drawnOnHardware) mask?.recycle()
    }

    fun imageMatrix(
        image: Bitmap,
        matrix: Matrix,
        left: Float,
        top: Float,
        allowEmptySpace: Boolean
    ): Matrix {
        val transform = Matrix(matrix).apply { postTranslate(left, top) }
        if (!allowEmptySpace) {
            transform.setValues(
                ImageTransform.fit(
                    FloatArray(9).also(transform::getValues),
                    image.width.toFloat(), image.height.toFloat(),
                    floatArrayOf(
                        imageBounds.left,
                        imageBounds.top,
                        imageBounds.right,
                        imageBounds.bottom
                    )
                )
            )
        }
        return transform
    }

    fun draw(canvas: Canvas, image: Bitmap, matrix: Matrix, allowEmptySpace: Boolean) {
        if (canvas.isHardwareAccelerated) drawnOnHardware = true
        val shader = BitmapShader(image, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP)
        shader.setLocalMatrix(matrix)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
            this.shader =
                maskShader?.let { ComposeShader(shader, it, PorterDuff.Mode.DST_IN) } ?: shader
            xfermode = addColors
        }
        canvas.withSave {
            if (allowEmptySpace) {
                val imagePath = Path().apply {
                    addRect(
                        0f,
                        0f,
                        image.width.toFloat(),
                        image.height.toFloat(),
                        Path.Direction.CW
                    )
                    transform(matrix)
                }
                clipPath(imagePath)
            }
            if (shape == null) drawRect(bounds, paint) else drawPath(shape, paint)
        }
    }
}

// Keep just the ink, highlights and color changes of the last full preview. During a pan
// these can be composited onto the live photos without baking either photo into the seam.
private fun extractPanOverlay(original: Bitmap, finished: Bitmap) {
    val width = original.width
    val rows = min(32, original.height)
    val before = IntArray(width * rows)
    val after = IntArray(before.size)
    for (y in 0 until original.height step rows) {
        val height = min(rows, original.height - y)
        original.getPixels(before, 0, width, 0, y, width, height)
        finished.getPixels(after, 0, width, 0, y, width, height)
        for (i in 0 until width * height) {
            val base = before[i]
            val effect = after[i]
            before[i] = if (base == effect || Color.alpha(base) == 0) Color.TRANSPARENT else {
                // Find the smallest source-over alpha that can produce all three target channels.
                fun opacity(a: Int, b: Int): Int = when {
                    b > a -> ((b - a) * 255 + 254 - a) / (255 - a)
                    b < a -> ((a - b) * 255 + a - 1) / a
                    else -> 0
                }

                val r = Color.red(base)
                val g = Color.green(base)
                val b = Color.blue(base)
                val alpha = maxOf(
                    opacity(r, Color.red(effect)),
                    opacity(g, Color.green(effect)),
                    opacity(b, Color.blue(effect))
                ).coerceAtLeast(1)

                fun channel(a: Int, b: Int) = (a + (b - a) * 255 / alpha).coerceIn(0, 255)
                Color.argb(
                    alpha,
                    channel(r, Color.red(effect)),
                    channel(g, Color.green(effect)),
                    channel(b, Color.blue(effect))
                )
            }
        }
        original.setPixels(before, 0, width, 0, y, width, height)
    }
}

private val clearOutside = Paint(Paint.ANTI_ALIAS_FLAG).apply {
    xfermode = PorterDuffXfermode(PorterDuff.Mode.CLEAR)
}
private val addColors = PorterDuffXfermode(PorterDuff.Mode.ADD)