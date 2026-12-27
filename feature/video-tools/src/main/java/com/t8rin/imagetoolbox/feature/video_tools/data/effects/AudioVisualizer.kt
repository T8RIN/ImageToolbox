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

package com.t8rin.imagetoolbox.feature.video_tools.data.effects

import android.opengl.GLES20
import androidx.annotation.OptIn
import androidx.media3.common.util.GlUtil
import androidx.media3.common.util.Size
import androidx.media3.common.util.UnstableApi
import androidx.media3.effect.BaseGlShaderProgram
import androidx.media3.effect.GlEffect
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.AudioAnalysis.Companion.BANDS
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.AudioAnalysis.Companion.WAVE_POINTS
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoParams.Visualizer
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoPreviewFrame
import java.nio.ByteBuffer
import kotlin.math.abs
import kotlin.math.roundToInt

@OptIn(UnstableApi::class)
internal fun Visualizer.audioVisualization(
    preview: (() -> VideoPreviewFrame)?
) = GlEffect { _, hdr ->
    object : BaseGlShaderProgram(hdr, 1) {
        private val program = previewProgram(VISUALIZER_SHADER)
        private val signal = ByteBuffer.allocateDirect(WAVE_POINTS * 4)
        private val texture = GlUtil.createTexture(WAVE_POINTS, 1, false)
        private val source = requireNotNull(analysis)
        private var previous: Visualizer? = null

        override fun configure(inputWidth: Int, inputHeight: Int): Size {
            program.setFloatsUniform(
                "uSize",
                floatArrayOf(inputWidth.toFloat(), inputHeight.toFloat())
            )
            program.setFloatUniform("uSamples", WAVE_POINTS.toFloat())
            return Size(inputWidth, inputHeight)
        }

        override fun drawFrame(inputTexId: Int, presentationTimeUs: Long) {
            val frame = preview?.invoke()
            val params = frame?.params as? Visualizer ?: this@audioVisualization
            val time = frame?.pausedPositionMs ?: (presentationTimeUs / 1000)
            val waveform = params.mode == Visualizer.Mode.Waveform
            val count = if (waveform) WAVE_POINTS else params.bands
            if (params !== previous) {
                previous = params
                program.setFloatUniform("uCount", count.toFloat())
                program.setFloatUniform("uWave", if (waveform) 1f else 0f)
                program.setFloatUniform(
                    "uCircle",
                    if (params.mode == Visualizer.Mode.Circle) 1f else 0f
                )
                program.setFloatUniform(
                    "uAurora",
                    if (params.style == Visualizer.Style.Aurora) 1f else 0f
                )
                program.setFloatUniform(
                    "uClassic",
                    if (params.style == Visualizer.Style.Classic) 1f else 0f
                )
                program.setFloatUniform("uThickness", params.thickness / 100f)
                program.setFloatUniform("uGlow", params.glow / 100f)
                program.setFloatsUniform("uColor", params.color.rgb())
                program.setFloatsUniform("uSecond", params.secondColor.rgb())
                program.setFloatsUniform("uBackground", params.background.rgb())
            }

            var peak = 0f
            signal.clear()
            for (i in 0 until count) {
                val level = if (waveform) {
                    source.sample(
                        positionMs = time,
                        index = i,
                        waveform = true,
                        smoothing = 0
                    )
                } else {
                    var magnitude = 0f
                    for (bin in i * BANDS / count until (i + 1) * BANDS / count) {
                        val value = source.sample(
                            positionMs = time,
                            index = bin,
                            waveform = false,
                            smoothing = params.smoothing
                        )
                        magnitude = maxOf(value, magnitude)
                    }
                    magnitude
                }
                val value = (level * params.amplitude / 100f).coerceIn(-1f, 1f)
                peak = maxOf(peak, abs(value))
                signal.putInt((128 + (value * 127).roundToInt()) shl 24)
            }
            signal.flip()
            GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, texture)
            GLES20.glTexSubImage2D(
                GLES20.GL_TEXTURE_2D, 0, 0, 0, count, 1,
                GLES20.GL_RGBA, GLES20.GL_UNSIGNED_BYTE, signal
            )
            program.setFloatUniform("uPeak", peak)
            program.setFloatUniform("uTime", time / 1000f)
            program.bind(texture)
            GLES20.glDrawArrays(GLES20.GL_TRIANGLE_STRIP, 0, 4)
            GlUtil.checkGlError()
        }

        override fun release() {
            super.release()
            program.delete()
            GlUtil.deleteTexture(texture)
        }
    }
}

private const val VISUALIZER_SHADER = """
precision highp float;
uniform sampler2D uTexSampler;
varying vec2 vTexSamplingCoord;
uniform vec2 uSize;
uniform float uSamples;
uniform float uCount;
uniform float uWave;
uniform float uCircle;
uniform float uAurora;
uniform float uClassic;
uniform float uThickness;
uniform float uGlow;
uniform float uPeak;
uniform float uTime;
uniform vec3 uColor;
uniform vec3 uSecond;
uniform vec3 uBackground;

const float TAU = 6.2831853;

float level(float index) {
    float x = (clamp(index, 0.0, uCount - 1.0) + 0.5) / uSamples;
    return (texture2D(uTexSampler, vec2(x, 0.5)).r * 255.0 - 128.0) / 127.0;
}

float segment(vec2 p, vec2 a, vec2 b) {
    vec2 edge = b - a;
    float t = clamp(dot(p - a, edge) / dot(edge, edge), 0.0, 1.0);
    return length(p - a - edge * t);
}

vec3 palette(float t) {
    vec3 colors = mix(uColor, uSecond, t);
    return colors * (1.0 + 0.4 * t * (1.0 - t)) +
        vec3(0.07, 0.0, 0.44) * uAurora * sin(t * TAU * 0.5);
}

float dust(vec2 p, float time) {
    vec2 cell = floor(p);
    vec3 seed = fract(cell.xyx * vec3(0.1031, 0.11369, 0.13787));
    seed += dot(seed, seed.yzx + 19.19);
    vec3 rnd = fract((seed.xxy + seed.yzz) * seed.zyx);
    vec2 q = fract(p) - mix(vec2(0.15), vec2(0.85), rnd.xy);
    float spark = 0.6 + 0.4 * sin(time * 2.0 + TAU * rnd.z);
    return smoothstep(0.6, 1.0, rnd.z) * spark * exp(-dot(q, q) * 360.0);
}

void main() {
    float side = min(uSize.x, uSize.y);
    vec2 p = (vTexSamplingCoord - 0.5) * uSize / side;
    float radius = length(p);
    bool radial = uCircle > 0.5;
    float angle = radial ? atan(p.x, p.y + 0.000001) : 0.0;
    float t = radial ? fract(angle / TAU + 1.0) : (vTexSamplingCoord.x - 0.05) / 0.9;
    float x = clamp(t, 0.0, 1.0);
    float width = 0.9 * uSize.x / side;
    float height = uSize.y / side;
    float distanceToLine;
    float power;
    float weight;
    float band;
    float base = 0.163 + (1.0 - uClassic) * uPeak * 0.022;

    if (uWave > 0.5) {
        float index = min(floor(x * (uCount - 1.0)), uCount - 2.0);
        float dx = width / (uCount - 1.0);
        vec2 a = vec2(index * dx - width * 0.5, -level(index) * 0.4 * height);
        vec2 b = vec2(a.x + dx, -level(index + 1.0) * 0.4 * height);
        distanceToLine = segment(p, a, b);
        if (index > 0.0) {
            vec2 prev = vec2(a.x - dx, -level(index - 1.0) * 0.4 * height);
            distanceToLine = min(distanceToLine, segment(p, prev, a));
        }
        if (index < uCount - 2.0) {
            vec2 next = vec2(b.x + dx, -level(index + 2.0) * 0.4 * height);
            distanceToLine = min(distanceToLine, segment(p, b, next));
        }
        power = max(abs(a.y), abs(b.y)) / height;
        weight = 0.006 * uThickness;
        band = p.y;
    } else {
        float bucket = min(floor(x * uCount), uCount - 1.0);
        float spacing = (radial ? TAU * base : width) / uCount;
        distanceToLine = 10.0;
        band = radial ? radius - base : p.y;
        power = max(0.0, level(bucket));
        for (int i = -2; i <= 2; i++) {
            float bin = bucket + float(i);
            if (!radial && (bin < 0.0 || bin >= uCount)) continue;
            float strength = max(0.0, level(mod(bin, uCount)));
            float offset = t * uCount - bin - 0.5;
            vec2 q;
            if (radial) {
                float delta = offset * TAU / uCount;
                q = vec2(radius * sin(delta), radius * cos(delta) - base);
                q.y -= clamp(q.y, 0.0, strength * 0.222);
            } else {
                q = vec2(offset * spacing, max(abs(p.y) - 0.393 * height * strength, 0.0));
            }
            distanceToLine = min(distanceToLine, length(q));
        }
        weight = 0.5 * min(spacing, 0.11 * height) * uThickness;
    }

    float edge = distanceToLine - max(weight, 0.55 / side);
    float line = 1.0 - smoothstep(-0.75 / side, 0.75 / side, edge);
    if (uClassic > 0.5) {
        gl_FragColor = vec4(mix(uBackground, uColor, line), 1.0);
        return;
    }

    float phase = TAU * x;
    float hue = radial ? 0.5 + 0.5 * sin(angle + 0.35 * uTime) : x;
    vec3 tint = palette(hue);
    float fade = radial ? 1.0 : smoothstep(-0.055, 0.09, min(t, 1.0 - t));
    float balance = radial ? 1.0 : height;
    float glow = exp(-max(edge, 0.0) * 115.0) + 0.33 * exp(-distanceToLine * 25.0);
    vec3 color = uBackground + uGlow * tint * (0.18 + 0.5 * uPeak) * glow;
    if (uAurora > 0.5) {
        float energy = sqrt(uPeak);
        float spread = (radial ? 0.075 : 0.185) * energy;
        float y = band / balance;
        float drift = 0.8 * sin(phase * 2.0 + uTime) + 0.35 * cos(phase * 3.0 - uTime * 0.8);
        vec3 veil = vec3(0.0);
        for (int i = 0; i < 3; i++) {
            float layer = float(i);
            float a = phase * (1.0 + layer) + drift + layer * 2.1 + uTime * (0.8 - 0.59 * layer);
            float center = spread * (0.72 * sin(a) + 0.28 * sin(phase * 4.0 - a));
            float d = abs(y - center);
            float light = exp(-d * 18.0) + 0.82 * exp(-d * 110.0);
            float silk = 0.5 + 0.5 * cos(380.0 * d + 2.0 * a);
            vec3 thread = palette(0.5 + 0.5 * sin(phase - layer + 0.42 * uTime));
            veil += thread * light * (0.2 + 0.18 * silk);
        }
        color += fade * uGlow * energy * (veil + 0.26 * tint * exp(-abs(y) * 5.0));
        vec2 space = p * 17.0 - vec2(0.24, 0.47) * uTime;
        color += (tint + 0.4) * dust(space, uTime) * uGlow * energy;
        color += tint * 0.09 * uGlow * exp(-radius * 2.1);
    }
    vec3 core = mix(tint, vec3(1.0), uGlow * (0.19 + 0.46 * power));
    gl_FragColor = vec4(mix(color, core, line), 1.0);
}
"""