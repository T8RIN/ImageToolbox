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

@file:OptIn(UnstableApi::class)

package com.t8rin.imagetoolbox.feature.video_tools.data.effects

import android.graphics.Bitmap
import android.graphics.Color
import androidx.annotation.OptIn
import androidx.core.graphics.ColorUtils
import androidx.core.graphics.createBitmap
import androidx.media3.common.util.GlProgram
import androidx.media3.common.util.GlUtil
import androidx.media3.common.util.UnstableApi
import androidx.media3.effect.GlEffect
import androidx.media3.effect.SingleColorLut
import com.t8rin.imagetoolbox.feature.video_tools.data.input.maxMediaBufferSize
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoParams.Filters.Lut
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.runInterruptible
import java.io.Reader
import java.util.StringTokenizer
import kotlin.coroutines.CoroutineContext
import kotlin.math.roundToInt

internal suspend fun Reader.readCubeLut(): Lut.Table {
    val context = currentCoroutineContext()
    return runInterruptible(Dispatchers.IO) {
        val min = FloatArray(3)
        val max = FloatArray(3) { 1f }
        var size = 0
        var data = FloatArray(0)
        var index = 0

        forEachCubeLine(
            context = context,
            action = { line ->
                val tokens = StringTokenizer(line.removePrefix("\uFEFF").substringBefore('#'))
                if (!tokens.hasMoreTokens()) return@forEachCubeLine
                when (val key = tokens.nextToken()) {
                    "TITLE" -> return@forEachCubeLine
                    "DOMAIN_MIN", "DOMAIN_MAX" -> {
                        val domain = if (key == "DOMAIN_MIN") min else max
                        for (i in domain.indices) domain[i] = tokens.nextToken().toFloat()
                    }

                    "LUT_3D_INPUT_RANGE" -> {
                        min.fill(tokens.nextToken().sample())
                        max.fill(tokens.nextToken().sample())
                    }

                    "LUT_3D_SIZE" -> {
                        require(size == 0)
                        size = tokens.nextToken().toInt()
                        require(size in 2..256)
                        val count = size * size * size * 3
                        require(count * Float.SIZE_BYTES <= maxMediaBufferSize())
                        data = FloatArray(count)
                    }

                    else -> {
                        require(index < data.size && tokens.countTokens() == 2)
                        data[index++] = key.sample()
                        data[index++] = tokens.nextToken().sample()
                        data[index++] = tokens.nextToken().sample()
                    }
                }
            }
        )
        require(size > 0 && index == data.size)
        require(min.indices.all { min[it].isFinite() && max[it].isFinite() && min[it] < max[it] })

        val length = minOf(size, 64)
        val positions = Array(3) { channel ->
            FloatArray(length) { value ->
                val input = value.toFloat() / (length - 1)
                ((input - min[channel]) / (max[channel] - min[channel])).coerceIn(
                    0f,
                    1f
                ) * (size - 1)
            }
        }
        val colors = IntArray(length * length * length)
        index = 0
        for (r in positions[0]) {
            context.ensureActive()
            for (g in positions[1]) {
                for (b in positions[2]) {
                    colors[index++] = data.sampleColor(
                        size = size,
                        r = r,
                        g = g,
                        b = b
                    )
                }
            }
        }
        Lut.Table(
            size = length,
            colors = colors
        )
    }
}

private fun String.sample(): Float = toFloat().also { require(it.isFinite()) }

private inline fun Reader.forEachCubeLine(
    context: CoroutineContext,
    action: (String) -> Unit
) {
    val buffer = CharArray(DEFAULT_BUFFER_SIZE)
    var length = 0
    while (true) {
        context.ensureActive()
        val count = read(buffer, length, buffer.size - length)
        if (count < 0) break
        val end = length + count
        var start = 0
        for (i in length until end) {
            if (buffer[i] != '\n' && buffer[i] != '\r') continue
            if (start < i) action(buffer.concatToString(start, i))
            start = i + 1
        }
        length = end - start
        require(length < buffer.size)
        buffer.copyInto(buffer, startIndex = start, endIndex = end)
    }
    if (length > 0) action(buffer.concatToString(0, length))
}

private fun FloatArray.sampleColor(size: Int, r: Float, g: Float, b: Float): Int {
    val x = r.toInt().coerceAtMost(size - 2)
    val y = g.toInt().coerceAtMost(size - 2)
    val z = b.toInt().coerceAtMost(size - 2)
    val row = 3 * size
    val plane = row * size
    val start = 3 * x + row * y + plane * z

    fun interpolate(a: Float, b: Float, t: Float) = a + (b - a) * t

    fun horizontal(i: Int) = interpolate(
        a = this[i],
        b = this[i + 3],
        t = r - x
    )

    fun vertical(i: Int) = interpolate(
        a = horizontal(i),
        b = horizontal(i + row),
        t = g - y
    )

    fun channel(i: Int): Int {
        val value = interpolate(
            a = vertical(i),
            b = vertical(i + plane),
            t = b - z
        )
        return (value.coerceIn(0f, 1f) * 255).roundToInt()
    }

    return Color.rgb(channel(start), channel(start + 1), channel(start + 2))
}

internal fun Lut.Table.effect(strength: Int): SingleColorLut =
    SingleColorLut.createFromBitmap(bitmap(strength))

internal fun Lut.Table.previewEffect(strength: (Long) -> Int) = GlEffect { _, hdr ->
    object : CompositingProgram(hdr, LUT_SHADER) {
        private var texture = 0

        override fun GlProgram.update(timeUs: Long) {
            if (texture == 0) {
                val bitmap = bitmap(100)
                texture = GlUtil.createTexture(bitmap)
                bitmap.recycle()
                setSamplerTexIdUniform("uLut", texture, 1)
                setFloatUniform("uSize", size.toFloat())
            }
            setFloatUniform("uStrength", strength(timeUs) / 100f)
        }

        override fun release() {
            super.release()
            if (texture != 0) GlUtil.deleteTexture(texture)
        }
    }
}

private fun Lut.Table.bitmap(strength: Int): Bitmap {
    val pixels = if (strength == 100) colors else {
        val ramp = IntArray(size) { (it * 255f / (size - 1)).roundToInt() }
        IntArray(colors.size) { i ->
            val original = Color.rgb(ramp[i / (size * size)], ramp[i / size % size], ramp[i % size])
            ColorUtils.blendARGB(original, colors[i], strength / 100f)
        }
    }
    return createBitmap(size, size * size).apply {
        setPixels(pixels, 0, width, 0, 0, width, height)
    }
}

private const val LUT_SHADER = """
precision highp float;
uniform sampler2D uTexSampler;
uniform sampler2D uLut;
uniform float uSize;
uniform float uStrength;
varying vec2 vTexSamplingCoord;

void main() {
    vec4 source = texture2D(uTexSampler, vTexSamplingCoord);
    vec3 position = clamp(source.rgb, 0.0, 1.0) * (uSize - 1.0);
    float slice = min(floor(position.r), uSize - 2.0);
    vec2 uv = (position.bg + 0.5) / uSize;
    uv.y = (uv.y + slice) / uSize;
    vec3 first = texture2D(uLut, uv).rgb;
    vec3 next = texture2D(uLut, uv + vec2(0.0, 1.0 / uSize)).rgb;
    vec3 color = mix(first, next, position.r - slice);
    gl_FragColor = vec4(mix(source.rgb, color, uStrength), source.a);
}
"""