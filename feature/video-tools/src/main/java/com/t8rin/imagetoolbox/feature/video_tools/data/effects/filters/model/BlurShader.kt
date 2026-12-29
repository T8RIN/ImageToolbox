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
import com.t8rin.imagetoolbox.core.filters.domain.model.enums.BlurEdgeMode
import com.t8rin.imagetoolbox.core.filters.domain.model.enums.TransferFunc
import com.t8rin.imagetoolbox.feature.video_tools.data.effects.filters.VideoGpuImageFilter
import kotlin.math.exp

internal fun blurShader(
    firstPass: VideoGpuImageFilter? = null,
    declarations: String = "",
    kernel: String = SEPARABLE_BLUR,
    combine: (String) -> String = { "" }
): String {
    val uv = if (firstPass?.isThumbnail == true) "vec2(uv.x, 1.0 - uv.y)" else "uv"
    return """
        precision highp float;
        varying highp vec2 textureCoordinate;
        uniform sampler2D inputImageTexture;
        uniform sampler2D original;
        uniform float strength;
        uniform vec2 pixel;
        uniform vec2 stepSize;
        uniform float radius;
        uniform float decay;
        uniform int edgeMode;

        vec3 readColor(vec2 uv) {
            return texture2D(inputImageTexture, uv).rgb;
        }

        vec2 reflect101(vec2 uv) {
            vec2 span = max(1.0 - pixel, pixel);
            vec2 p = mod(uv - 0.5 * pixel, 2.0 * span);
            return 0.5 * pixel + span - abs(p - span);
        }

        vec3 sampleAt(vec2 uv) {
            if (edgeMode == ${BlurEdgeMode.Clamp.ordinal} ||
                all(lessThanEqual(abs(uv - 0.5), 0.5 - 0.5 * pixel))) {
                return readColor(uv);
            }
            if (edgeMode == ${BlurEdgeMode.Wrap.ordinal}) {
                vec2 p = fract(uv);
                vec2 w = max(0.5 - min(p, 1.0 - p) / pixel, 0.0);
                vec3 a = readColor(p);
                if (w.x > 0.0) a = mix(a, readColor(vec2(1.0 - p.x, p.y)), w.x);
                if (w.y > 0.0) {
                    vec3 b = readColor(vec2(p.x, 1.0 - p.y));
                    if (w.x > 0.0) b = mix(b, readColor(1.0 - p), w.x);
                    a = mix(a, b, w.y);
                }
                return a;
            }
            if (edgeMode == ${BlurEdgeMode.Reflect.ordinal}) {
                return readColor(1.0 - abs(mod(uv, 2.0) - 1.0));
            }
            return readColor(reflect101(uv));
        }

        $declarations

        void main() {
            vec2 uv = textureCoordinate;
            vec4 src = texture2D(inputImageTexture, uv);
            vec3 sum = src.rgb;
            float total = 1.0;
            $kernel
            ${if (firstPass != null) combine("texture2D(original, $uv).rgb") else ""}
            gl_FragColor = vec4(color, src.a);
        }
    """
}

internal fun linearBlurShader(weight: String = "") = blurShader(
    declarations = """
        uniform int transferFunction;

        vec3 decodeColor(vec3 rgb) {
            if (transferFunction == ${TransferFunc.SRGB.ordinal}) {
                return mix(rgb / 12.92, pow((rgb + 0.055) / 1.055, vec3(2.4)), step(0.04045, rgb));
            }
            if (transferFunction == ${TransferFunc.REC709.ordinal}) {
                return mix(rgb / 4.5, pow((rgb + 0.099) / 1.099, vec3(1.0 / 0.45)), step(0.081, rgb));
            }
            return pow(rgb, vec3(transferFunction == ${TransferFunc.GAMMA2P2.ordinal} ? 2.2 : 2.8));
        }

        vec3 encodeColor(vec3 rgb) {
            if (transferFunction == ${TransferFunc.SRGB.ordinal}) {
                return mix(rgb * 12.92, 1.055 * pow(rgb, vec3(1.0 / 2.4)) - 0.055, step(0.0031308, rgb));
            }
            if (transferFunction == ${TransferFunc.REC709.ordinal}) {
                return mix(rgb * 4.5, 1.099 * pow(rgb, vec3(0.45)) - 0.099, step(0.018, rgb));
            }
            return pow(rgb, vec3(transferFunction == ${TransferFunc.GAMMA2P2.ordinal} ? 1.0 / 2.2 : 1.0 / 2.8));
        }
    """,
    kernel = """
        sum = decodeColor(src.rgb);
        float weight = 1.0;
        float ratio = decay;
        for (int i = 1; i <= 300; ++i) {
            if (float(i) > radius) break;
            $weight
            vec2 offset = stepSize * float(i);
            sum += weight * (decodeColor(sampleAt(uv + offset)) + decodeColor(sampleAt(uv - offset)));
            total += 2.0 * weight;
        }
        vec3 color = encodeColor(sum / total);
    """
)

internal fun VideoGpuImageFilter.bindBlurCenter(x: Float, y: Float) {
    GLES20.glUniform2f(uniform("blurCenter"), x, if (isThumbnail) y else 1f - y)
}

internal fun VideoGpuImageFilter.bindEdgeMode(mode: BlurEdgeMode) {
    GLES20.glUniform1i(uniform("edgeMode"), mode.ordinal)
}

internal fun VideoGpuImageFilter.bindTransferFunction(function: TransferFunc) {
    GLES20.glUniform1i(uniform("transferFunction"), function.ordinal)
}

internal fun VideoGpuImageFilter.bindBlurKernel(radius: Float, sigma: Float? = null) {
    GLES20.glUniform2f(
        uniform("stepSize"),
        if (vertical) 0f else 1f / outputWidth,
        if (vertical) 1f / outputHeight else 0f
    )
    set(
        name = "radius",
        value = radius
    )
    if (sigma != null) set(
        name = "decay",
        value = exp(-0.5f / (sigma * sigma))
    )
}

internal const val SEPARABLE_BLUR = """
    float weight = 1.0;
    float ratio = decay;
    float increment = decay * decay;
    for (int i = 1; i <= 100; i += 2) {
        if (float(i) > radius) break;
        weight *= ratio;
        ratio *= increment;
        float pair = float(i) < radius ? ratio : 0.0;
        vec2 offset = stepSize * (float(i) + pair / (1.0 + pair));
        float combined = weight * (1.0 + pair);
        sum += (sampleAt(uv + offset) + sampleAt(uv - offset)) * combined;
        total += 2.0 * combined;
        weight *= ratio;
        ratio *= increment;
    }
    vec3 color = sum / total;
"""