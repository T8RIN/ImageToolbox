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

package com.t8rin.psd

import android.graphics.Color
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.asin
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

internal class PsdWarp(
    private val pixels: IntArray,
    private val w: Int,
    private val h: Int,
    private val scale: Double
) {
    private val source = pixels.copyOf()
    private var wrap = false

    fun apply(key: String, params: PsdDescriptor) {
        wrap = params.text("UndA") == "WrpA"
        val amount = params.number("Amnt").coerceIn(-999.0, 999.0) / 100
        val angle = -params.number("Angl").coerceIn(-9999.0, 9999.0) * PI / 180
        val ridges = params.number("NmbR")
        val mode = params.text("SphM")
        val style = params.text("ZZTy")
        val rectangular = params.text("Cnvr") == "RctP"
        val cx = w / 2.0
        val cy = h / 2.0
        when (key) {
            "LqFy" -> params.bytes("LqMe")?.let { liquify(ByteBuffer.wrap(it)) }
            "Wave" -> wave(params)
            "Shr " -> {
                val points = params.list("ShrP").sortedBy { it.number("Vrtc") }
                    .distinctBy { it.number("Vrtc") }
                if (points.size < 2) return
                val shifts = PsdAdjustment.spline(
                    points.map { it.number("Vrtc") },
                    points.map { it.number("Hrzn") * w / 128 },
                    h,
                    128.0 / h
                )
                remap { x, y -> sample(x - shifts[y.toInt()], y) }
            }

            "Rple" -> {
                val size = scale * when (params.text("RplS")) {
                    "Sml " -> 5
                    "Lrg " -> 50
                    else -> 15
                }
                val amplitude = amount * size / 24
                remap { x, y ->
                    sample(
                        x + amplitude * sin(2 * PI * y / size),
                        y + amplitude * sin(2 * PI * x / size)
                    )
                }
            }

            else -> remap { x, y ->
                val u = (x - cx) / cx
                val v = (y - cy) / cy
                val r = when {
                    key == "Sphr" && mode == "HrzO" -> abs(u)
                    key == "Sphr" && mode == "VrtO" -> abs(v)
                    else -> hypot(u, v)
                }
                when {
                    key == "Plr " && rectangular -> sample(
                        (0.75 - atan2(v, u) / (2 * PI)).mod(1.0) * w, r * h
                    )

                    key == "Plr " -> sample(
                        cx - sin(x * 2 * PI / w) * cx * y / h, cy - cos(x * 2 * PI / w) * y / 2
                    )

                    r >= 1 || r == 0.0 -> source[y.toInt() * w + x.toInt()]
                    key == "Sphr" -> {
                        val radius = if (amount > 0) asin(r) * 2 / PI else sin(r * PI / 2)
                        val factor = 1 + abs(amount) * (radius / r - 1)
                        sample(
                            if (mode == "VrtO") x else cx + u * cx * factor,
                            if (mode == "HrzO") y else cy + v * cy * factor
                        )
                    }

                    key == "Pnch" -> {
                        val factor = 1 + amount * (1 - r) * sqrt(1 - r * r)
                        sample(cx + u * cx * factor, cy + v * cy * factor)
                    }

                    else -> {
                        val phase = if (key == "Twrl") angle * (1 - r) * (1 - r)
                        else amount * sin(PI * r * ridges) * (1 - r)
                        if (key == "ZgZg" && style != "ArnC") {
                            val offset = phase * minOf(cx, cy)
                            if (style == "PndR") sample(x + offset, y + offset)
                            else sample(x + offset * u, y + offset * v)
                        } else {
                            val c = cos(phase)
                            val s = sin(phase)
                            sample(cx + cx * (u * c - v * s), cy + cy * (v * c + u * s))
                        }
                    }
                }
            }
        }
    }

    private fun wave(params: PsdDescriptor) {
        val random = Random(params.number("RndS").toInt())
        val count = params.number("NmbG").toInt().coerceIn(1, 999)
        val type = params.text("Wvtp")
        fun randomValue(min: String, max: String) =
            (params.number(min) + random.nextDouble() * (params.number(max) - params.number(min))) * scale

        fun offsets(size: Int, strength: Double): DoubleArray {
            val result = DoubleArray(size)
            repeat(count) {
                if (Thread.interrupted()) throw InterruptedException()
                val frequency = PI / randomValue("WLMn", "WLMx").coerceAtLeast(0.01)
                val amplitude =
                    randomValue("AmMn", "AmMx") * strength / 100 / sqrt(count.toDouble())
                val phase = random.nextDouble() * 2 * PI
                for (i in result.indices) {
                    val value = sin(i * frequency + phase)
                    result[i] += amplitude * when (type) {
                        "WvTr" -> asin(value) * 2 / PI
                        "WvSq" -> if (value > 0) 1.0 else -1.0
                        else -> value
                    }
                }
            }
            return result
        }

        val dx = offsets(h, params.number("SclH", 100.0))
        val dy = offsets(w, params.number("SclV", 100.0))
        remap { x, y -> sample(x + dx[y.toInt()], y + dy[x.toInt()]) }
    }

    // Version 4 uses a little-endian Mesh v2. Each row stores only [start, end) displacements.
    private fun liquify(data: ByteBuffer) {
        if (data.remaining() < 64 || data.int != 4) return
        data.order(ByteOrder.LITTLE_ENDIAN)
        if (data.int != 0x4c716679 || data.int != 0x4d657368 || data.int != 2) return
        val cols = data.int
        val rows = data.int
        if (cols <= 0 || rows <= 0 || cols.toLong() * rows > 2_097_152) return
        data.position(48)
        val top = data.int * scale
        val left = data.int * scale
        val dy = (data.int * scale - top) / rows
        val dx = (data.int * scale - left) / cols
        if (dx <= 0 || dy <= 0 || rows > data.remaining() / 8) return
        val mesh = FloatArray(cols * rows * 2)
        for (y in 0 until rows) {
            if (data.remaining() < 8) return
            val start = data.int
            val end = data.int
            if (start !in 0..cols || end !in start..cols || end - start > data.remaining() / 8) return
            for (i in 2 * (y * cols + start) until 2 * (y * cols + end)) {
                val value = data.float
                if (!value.isFinite()) return
                mesh[i] = value
            }
        }
        remap { x, y ->
            val u = ((x - left) / dx - 0.5).coerceIn(0.0, cols - 1.0)
            val v = ((y - top) / dy - 0.5).coerceIn(0.0, rows - 1.0)
            val a = 2 * (v.toInt() * cols + u.toInt())
            val b = if (u.toInt() == cols - 1) a else a + 2
            val stride = if (v.toInt() == rows - 1) 0 else cols * 2
            val fx = u - u.toInt()
            val fy = v - v.toInt()
            fun delta(i: Int) =
                (mesh[a + i] * (1 - fx) + mesh[b + i] * fx) * (1 - fy) +
                        (mesh[a + stride + i] * (1 - fx) + mesh[b + stride + i] * fx) * fy
            sample(x + delta(0) * dx, y + delta(1) * dy)
        }
    }

    private inline fun remap(color: (Double, Double) -> Int) {
        for (y in 0 until h) {
            if (Thread.interrupted()) throw InterruptedException()
            for (x in 0 until w) pixels[y * w + x] = color(x + 0.5, y + 0.5)
        }
    }

    // Interpolate premultiplied components to avoid dark fringes along transparent edges.
    private fun sample(x: Double, y: Double): Int {
        if (!x.isFinite() || !y.isFinite()) return 0
        val u = if (wrap) (x - 0.5).mod(w.toDouble()) else (x - 0.5).coerceIn(0.0, w - 1.0)
        val v = if (wrap) (y - 0.5).mod(h.toDouble()) else (y - 0.5).coerceIn(0.0, h - 1.0)
        val i = floor(u).toInt().coerceAtMost(w - 1)
        val j = floor(v).toInt().coerceAtMost(h - 1)
        val next = (i + 1) % w
        val row = (j + 1) % h
        val a = source[j * w + i]
        val b = source[j * w + next]
        val c = source[row * w + i]
        val d = source[row * w + next]
        val fx = u - i
        val fy = v - j
        val wa = Color.alpha(a) * (1 - fx) * (1 - fy)
        val wb = Color.alpha(b) * fx * (1 - fy)
        val wc = Color.alpha(c) * (1 - fx) * fy
        val wd = Color.alpha(d) * fx * fy
        val alpha = wa + wb + wc + wd
        if (alpha < 0.5) return 0
        fun channel(shift: Int) = (((a ushr shift and 255) * wa + (b ushr shift and 255) * wb +
                (c ushr shift and 255) * wc + (d ushr shift and 255) * wd) / alpha).roundToInt()
        return Color.argb(alpha.roundToInt(), channel(16), channel(8), channel(0))
    }

    companion object {
        val keys = setOf("LqFy", "Wave", "Shr ", "Rple", "Twrl", "ZgZg", "Sphr", "Pnch", "Plr ")
    }
}