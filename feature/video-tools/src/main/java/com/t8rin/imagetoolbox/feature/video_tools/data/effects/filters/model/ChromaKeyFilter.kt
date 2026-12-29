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
import com.t8rin.imagetoolbox.core.domain.model.FileModel
import com.t8rin.imagetoolbox.core.filters.domain.model.Filter
import com.t8rin.imagetoolbox.core.filters.domain.model.FilterInfo
import com.t8rin.imagetoolbox.core.ksp.annotations.FilterDefinition
import com.t8rin.imagetoolbox.core.ksp.annotations.FilterGroups
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.feature.filters.data.model.structuredParameters
import com.t8rin.imagetoolbox.feature.video_tools.data.effects.filters.GPUFilterTransformation
import com.t8rin.imagetoolbox.feature.video_tools.data.effects.filters.VideoGpuImageFilter
import com.t8rin.imagetoolbox.feature.video_tools.data.effects.rgb
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoFilter
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoFilter.ChromaKey.Value

@FilterDefinition(group = FilterGroups.COLOR)
internal class ChromaKeyFilter(
    override val value: Value
) : GPUFilterTransformation(), VideoFilter.ChromaKey {

    override fun fragmentShader(firstPass: VideoGpuImageFilter?) = """
        precision highp float;
        varying highp vec2 textureCoordinate;
        uniform sampler2D inputImageTexture;
        uniform vec2 pixel;
        uniform vec3 uKey;
        uniform vec3 uBackground;
        uniform float uTolerance;
        uniform float uSoftness;
        uniform float uSpill;
        uniform float uUseAlpha;
        uniform bool uPremultiply;

        const vec3 luma = vec3(0.2126, 0.7152, 0.0722);

        float keyDistance(vec3 source, float saturation) {
            vec3 delta = source - uKey;
            float brightness = dot(luma, delta);
            vec2 chroma = (delta.rb - brightness) * vec2(0.539, 0.635);
            float keyLength = max(length(uKey), 0.001);
            float colored = smoothstep(0.02, 0.20, saturation / keyLength);
            float distanceUV = length(chroma) * max(1.0, 0.5 / max(saturation, 0.001));
            float sourceLength = length(source);
            float hueDistance = length(source / max(sourceLength, 0.001) - uKey / keyLength);
            float shade = smoothstep(0.05, 0.25, sourceLength) * smoothstep(0.0, 0.25, uTolerance);
            float colorDistance = mix(distanceUV, min(distanceUV, hueDistance), shade);
            return mix(length(chroma) + abs(brightness), colorDistance, colored);
        }

        float coverage(float difference) {
            return smoothstep(uTolerance, uTolerance + max(uSoftness, 0.001), difference);
        }

        float sampleMask(vec2 offset, float saturation) {
            vec3 sampleColor = texture2D(inputImageTexture, textureCoordinate + offset).rgb;
            return coverage(keyDistance(sampleColor, saturation));
        }

        void main() {
            vec3 source = texture2D(inputImageTexture, textureCoordinate).rgb;
            vec3 keyTint = uKey - dot(luma, uKey);
            float saturation = length(keyTint.rb * vec2(0.539, 0.635));
            float difference = keyDistance(source, saturation);
            float matte = coverage(difference);
            if (uSoftness > 0.0 && matte > 0.0 && matte < 1.0) {
                vec2 dx = vec2(pixel.x, 0.0);
                vec2 dy = vec2(0.0, pixel.y);
                float neighbors = sampleMask(dx, saturation) + sampleMask(-dx, saturation)
                                + sampleMask(dy, saturation) + sampleMask(-dy, saturation);
                float edge = 4.0 * matte * (1.0 - matte);
                matte = mix(matte, neighbors * 0.25, edge * min(uSoftness * 2.0, 0.4));
            }
            float spill = max(0.0, dot(source - dot(luma, source), keyTint)) / max(dot(keyTint, keyTint), 0.001);
            float fringe = 1.0 - smoothstep(uTolerance, uTolerance + max(uSoftness * 2.0, 0.10), difference);
            vec3 clean = clamp(source - keyTint * spill * uSpill * fringe, 0.0, 1.0);
            vec3 color = mix(uBackground, clean, mix(matte, 1.0, uUseAlpha));
            float alpha = mix(1.0, matte, uUseAlpha);
            gl_FragColor = vec4(uPremultiply ? color * alpha : color, alpha);
        }
    """

    override fun VideoGpuImageFilter.configure() {
        GLES20.glUniform3fv(uniform("uKey"), 1, value.key.rgb(), 0)
        GLES20.glUniform3fv(uniform("uBackground"), 1, value.color.rgb(), 0)
        set(
            name = "uTolerance",
            value = value.tolerance / 100f
        )
        set(
            name = "uSoftness",
            value = value.softness / 100f
        )
        set(
            name = "uSpill",
            value = value.spill / 100f
        )
        set(
            name = "uUseAlpha",
            value = if (value.background.uri.isEmpty()) 0f else 1f
        )
        GLES20.glUniform1i(uniform("uPremultiply"), if (isThumbnail) 1 else 0)
    }

    companion object : Filter.Schema.Custom<Value> {
        override val info = FilterInfo(
            title = R.string.video_chroma_key,
            help = R.string.video_chroma_key_sub
        )

        override val parameters = structuredParameters {
            Value::key.editor(encode = Int::toString, decode = String::toInt) { 0xFF00FF00.toInt() }
            Value::tolerance.int(R.string.tolerance, 30, 0..100)
            Value::softness.int(R.string.softness, 12, 0..100)
            Value::spill.int(R.string.video_chroma_spill, 35, 0..100)
            Value::color.editor(encode = Int::toString, decode = String::toInt) { 0xFF000000.toInt() }
            Value::crop.boolean(R.string.crop, true)
            Value::background.editor(
                encode = FileModel::uri,
                decode = ::FileModel
            ) { FileModel("") }
        }
    }
}