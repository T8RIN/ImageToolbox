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

import android.opengl.GLES20
import com.t8rin.imagetoolbox.feature.video_tools.data.effects.filters.GPUFilterTransformation
import com.t8rin.imagetoolbox.feature.video_tools.data.effects.filters.VideoGpuImageFilter

internal open class MorphologyTransformation(
    private val justSize: Float,
    private val useCircleKernel: Boolean,
    private val erode: Boolean = false,
    private val gradient: Boolean = false
) : GPUFilterTransformation() {

    override val multiPass get() = true

    protected fun pass(erode: Boolean) = MorphologyTransformation(justSize, useCircleKernel, erode)

    protected fun MutableList<VideoGpuImageFilter>.addOpening(isThumbnail: Boolean) {
        addPair(isThumbnail, pass(erode = true))
        addPair(isThumbnail, pass(erode = false))
    }

    protected fun MutableList<VideoGpuImageFilter>.addClosing(isThumbnail: Boolean) {
        addPair(isThumbnail, pass(erode = false))
        addPair(isThumbnail, pass(erode = true))
    }

    override fun fragmentShader(firstPass: VideoGpuImageFilter?) = morphologyShader(
        erode = erode,
        gradient = gradient,
        vertical = firstPass != null,
        flipY = firstPass?.isThumbnail == true
    )

    override fun VideoGpuImageFilter.configure() {
        val filter = currentFilter as MorphologyTransformation
        set(
            name = "kernelSize",
            value = filter.justSize.toInt().toFloat()
        )
        GLES20.glUniform1i(uniform("circle"), if (filter.useCircleKernel) 1 else 0)
    }
}

internal abstract class MorphologicalDifferenceTransformation(
    justSize: Float,
    useCircleKernel: Boolean,
    private val direction: Float
) : MorphologyTransformation(justSize, useCircleKernel) {

    override fun fragmentShader(firstPass: VideoGpuImageFilter?) = """
        precision highp float;
        varying highp vec2 textureCoordinate;
        uniform sampler2D inputImageTexture;
        uniform sampler2D original;
        uniform float direction;

        void main() {
            vec3 source = texture2D(original, textureCoordinate).rgb;
            vec3 filtered = texture2D(inputImageTexture, textureCoordinate).rgb;
            gl_FragColor = vec4(max((source - filtered) * direction, 0.0), 1.0);
        }
    """

    override fun VideoGpuImageFilter.configure() {
        set(
            name = "direction",
            value = direction
        )
    }
}

internal fun morphologyShader(
    erode: Boolean = false,
    gradient: Boolean = false,
    vertical: Boolean,
    flipY: Boolean
) = """
precision highp float;
varying highp vec2 textureCoordinate;
uniform sampler2D inputImageTexture;
uniform sampler2D original;
uniform sampler2D eroded;
uniform vec2 pixel;
uniform float kernelSize;
uniform bool circle;
#define combine ${if (erode) "min" else "max"}

vec2 reflect101(vec2 uv) {
    vec2 span = max(1.0 - pixel, pixel);
    vec2 p = mod(uv - 0.5 * pixel, 2.0 * span);
    return 0.5 * pixel + span - abs(p - span);
}

vec3 sampleAt(vec2 uv) {
    return texture2D(inputImageTexture, reflect101(uv)).rgb;
}

${if (vertical) circleRows(flipY) else ""}

vec3 morphology(vec2 uv, vec3 color) {
    float bar = floor((kernelSize + 3.0) / 9.0);
    ${if (vertical) CIRCLE else ""}
    vec2 stepSize = ${if (vertical) "vec2(0.0, -pixel.y)" else "vec2(pixel.x, 0.0)"};
    float width = circle ? 2.0 * bar + 1.0 : kernelSize;
    for (int i = 1; i <= 75; i++) {
        if (2.0 * float(i) > width) break;
        vec2 delta = stepSize * float(i);
        color = combine(color, sampleAt(uv - delta));
        if (2.0 * float(i) < width) color = combine(color, sampleAt(uv + delta));
    }
    return color;
}

void main() {
    vec2 uv = textureCoordinate;
    vec4 src = texture2D(inputImageTexture, uv);
    vec3 color = morphology(uv, src.rgb);
    ${if (vertical && gradient) "color -= texture2D(eroded, sourceUV(uv)).rgb;" else ""}
    gl_FragColor = vec4(color, src.a);
}
"""

private fun circleRows(flipY: Boolean) = """
vec2 sourceUV(vec2 uv) {
    return ${if (flipY) "vec2(uv.x, 1.0 - uv.y)" else "uv"};
}

vec3 readOriginal(vec2 uv) {
    return texture2D(original, reflect101(sourceUV(uv))).rgb;
}

vec3 row(vec2 uv, float extent, float bar) {
    if (extent < bar) {
        vec3 color = readOriginal(uv);
        for (int i = 1; i <= 16; i++) {
            if (float(i) > extent) break;
            vec2 offset = vec2(pixel.x * float(i), 0.0);
            color = combine(color, readOriginal(uv - offset));
            color = combine(color, readOriginal(uv + offset));
        }
        return color;
    }
    float shift = extent - bar;
    if (shift == 0.0) return sampleAt(uv);
    vec2 offset = vec2(shift * pixel.x, 0.0);
    vec3 color = combine(sampleAt(uv - offset), sampleAt(uv + offset));
    return shift > bar ? combine(color, sampleAt(uv)) : color;
}
"""

private const val CIRCLE = """
    if (circle) {
        float radius2 = floor(kernelSize * kernelSize / 9.0);
        color = row(uv, floor(kernelSize / 3.0), bar);
        for (int i = 1; i <= 50; i++) {
            float y = float(i);
            if (y * y > radius2) break;
            float extent = floor(sqrt(radius2 - y * y) + 0.0001);
            vec2 offset = vec2(0.0, y * pixel.y);
            color = combine(color, row(uv - offset, extent, bar));
            color = combine(color, row(uv + offset, extent, bar));
        }
        return color;
    }
"""