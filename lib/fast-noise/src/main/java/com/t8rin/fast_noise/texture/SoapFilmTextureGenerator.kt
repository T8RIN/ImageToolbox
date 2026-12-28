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

package com.t8rin.fast_noise.texture

import com.t8rin.fast_noise.texture.internal.TextureType

data class SoapFilmTextureParameters(
    override val seed: Int = 1337,
    val scale: Float = 0.007f,
    val bands: Float = 0.68f,
    val flow: Float = 0.72f,
    val filmSharpness: Float = 0.55f,
    val shine: Float = 0.72f,
    val contrast: Float = 1.25f,
    val backgroundColor: Int = 0xFF10182B.toInt(),
    val primaryColor: Int = 0xFF20CDE2.toInt(),
    val secondaryColor: Int = 0xFFF45CB4.toInt(),
    val highlightColor: Int = 0xFFFFE66D.toInt()
) : ProceduralTextureParameters

class SoapFilmTextureGenerator :
    NativeProceduralTextureGenerator<SoapFilmTextureParameters>(TextureType.SOAP_FILM) {
    override fun colors(parameters: SoapFilmTextureParameters) = intArrayOf(
        parameters.backgroundColor,
        parameters.primaryColor,
        parameters.secondaryColor,
        parameters.highlightColor
    )

    override fun values(parameters: SoapFilmTextureParameters) = floatArrayOf(
        parameters.scale,
        parameters.bands,
        parameters.flow,
        parameters.filmSharpness,
        parameters.shine,
        parameters.contrast
    )
}