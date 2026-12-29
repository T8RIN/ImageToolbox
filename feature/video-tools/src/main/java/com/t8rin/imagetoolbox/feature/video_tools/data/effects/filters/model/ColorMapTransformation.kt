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

import com.t8rin.imagetoolbox.feature.video_tools.data.effects.filters.GPUFilterTransformation
import com.t8rin.imagetoolbox.feature.video_tools.data.effects.filters.VideoGpuImageFilter
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoFilter
import com.t8rin.opencv_tools.color_map.model.ColorMapType

internal abstract class ColorMapTransformation(
    private val map: ColorMapType
) : GPUFilterTransformation() {

    abstract val value: VideoFilter.ColorMapValue

    override fun fragmentShader(firstPass: VideoGpuImageFilter?) = FRAGMENT_SHADER

    override fun VideoGpuImageFilter.configure() {
        bindColorMap(map)
        set(
            name = "filterOpacity",
            value = value.strength / 100f
        )
    }

    companion object {
        const val FRAGMENT_SHADER = """
            precision highp float;
            varying highp vec2 textureCoordinate;
            uniform sampler2D inputImageTexture;
            uniform sampler2D inputImageTexture2;
            uniform float gradient;

            void main() {
                vec3 source = texture2D(inputImageTexture, textureCoordinate).rgb;
                float gray = gradient > 0.5
                    ? floor(dot(floor(source * 255.0 + 0.5), vec3(77.0, 150.0, 29.0)) / 256.0)
                    : floor(dot(source, vec3(0.299, 0.587, 0.114)) * 255.0 + 0.5);
                gl_FragColor = texture2D(inputImageTexture2, vec2((gray + 0.5) / 256.0, 0.5));
            }
        """
    }
}