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

package com.t8rin.imagetoolbox.feature.video_tools.data.effects.filters

import android.graphics.Bitmap
import android.graphics.Color
import android.opengl.GLES20
import androidx.core.graphics.createBitmap
import com.t8rin.imagetoolbox.core.domain.model.ColorModel
import com.t8rin.imagetoolbox.core.domain.model.GradientPalette
import com.t8rin.imagetoolbox.core.domain.model.OffsetModel
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoFilter
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoFilter.Type
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoParams.Filters.Lut
import com.t8rin.opencv_tools.color_map.ColorMap
import com.t8rin.opencv_tools.color_map.model.ColorMapType
import jp.co.cyberagent.android.gpuimage.filter.GPUImageFilter
import jp.co.cyberagent.android.gpuimage.util.OpenGlUtils
import java.nio.FloatBuffer

internal class VideoGpuImageFilter(
    private val type: Type,
    private val firstPass: VideoGpuImageFilter? = null,
    private val source: VideoGpuImageFilter? = null,
    private val previousFrame: Bitmap? = null,
    internal val isThumbnail: Boolean = false
) : GPUImageFilter(
    type.vertexShader,
    """
        #define main applyFilter
        ${type.fragmentShader(firstPass)}
        #undef main
        uniform highp float opacity;
        void main() {
            highp vec4 source = texture2D(inputImageTexture, textureCoordinate);
            if (opacity == 0.0) {
                gl_FragColor = source;
                return;
            }
            applyFilter();
            gl_FragColor = vec4(
                mix(source.rgb, gl_FragColor.rgb, opacity),
                ${if (type == Type.ChromaKey) "gl_FragColor.a" else "source.a"}
            );
        }
    """.trimIndent()
) {
    var layer: VideoFilter? = null
    var timeUs = 0L
    var previousTexture = 0

    internal val vertical: Boolean get() = firstPass != null

    private val lookupResource = type.lookupResource
    private var lookupTable: Lut.Table? = null
    private var lookupTexture = OpenGlUtils.NO_TEXTURE
    private val locations = mutableMapOf<String, Int>()
    private var last: VideoFilter? = null
    private var inputTexture = 0

    override fun onDraw(textureId: Int, cubeBuffer: FloatBuffer, textureBuffer: FloatBuffer) {
        val current = layer
        if (lookupResource != null && current != null) {
            val table = current.lut?.table
            if (lookupTexture == OpenGlUtils.NO_TEXTURE || table !== lookupTable) {
                val bitmap = table?.lookupBitmap() ?: lookupResource.decodeLookup()
                lookupTexture = OpenGlUtils.loadTexture(bitmap, lookupTexture)
                lookupTable = table
            }
        }
        inputTexture = textureId
        super.onDraw(source?.inputTexture ?: textureId, cubeBuffer, textureBuffer)
    }

    override fun onInit() {
        super.onInit()
        if (previousFrame != null) {
            previousTexture = OpenGlUtils.loadTexture(previousFrame, OpenGlUtils.NO_TEXTURE, false)
        }
        locations.clear()
        last = null
    }

    override fun onDestroy() {
        if (previousFrame != null) {
            GLES20.glDeleteTextures(1, intArrayOf(previousTexture), 0)
            previousTexture = 0
        }
        if (lookupTexture != OpenGlUtils.NO_TEXTURE) {
            GLES20.glDeleteTextures(1, intArrayOf(lookupTexture), 0)
            lookupTexture = OpenGlUtils.NO_TEXTURE
            lookupTable = null
        }
        super.onDestroy()
    }

    override fun onOutputSizeChanged(width: Int, height: Int) {
        super.onOutputSizeChanged(width, height)
        last = null
    }

    internal fun uniform(name: String) = locations.getOrPut(name) {
        GLES20.glGetUniformLocation(program, name)
    }

    internal fun set(name: String, value: Float) = GLES20.glUniform1f(uniform(name), value)

    internal fun set(name: String, value: OffsetModel) {
        GLES20.glUniform2f(uniform(name), value.x, value.y)
    }

    internal fun set(name: String, value: ColorModel) {
        val color = value.colorInt
        GLES20.glUniform4f(
            uniform(name),
            Color.red(color) / 255f,
            Color.green(color) / 255f,
            Color.blue(color) / 255f,
            Color.alpha(color) / 255f
        )
    }

    override fun onDrawArraysPre() {
        val current = layer
        if (current == null) {
            set(
                name = "opacity",
                value = 0f
            )
            last = null
            return
        }
        if (current !== last) {
            bindParameters(current)
            last = current
        }
        set(
            name = "seconds",
            value = timeUs / 1_000_000f
        )
        if (type.needsHistory) {
            GLES20.glUniform1i(uniform("hasPrevious"), if (previousTexture == 0) 0 else 1)
            if (previousTexture != 0) bindTexture(
                name = "previous",
                texture = previousTexture
            )
        } else if (lookupTexture != OpenGlUtils.NO_TEXTURE) {
            bindTexture(
                name = "inputImageTexture2",
                texture = lookupTexture
            )
        } else if (firstPass != null && uniform("original") >= 0) {
            bindTexture(
                name = "original",
                texture = (firstPass.source ?: firstPass).inputTexture
            )
            if (firstPass.source != null) {
                bindTexture(
                    name = "eroded",
                    texture = firstPass.inputTexture,
                    unit = 2
                )
            }
        }
    }

    internal fun bindColorMap(map: ColorMapType) {
        if (lookupTexture != OpenGlUtils.NO_TEXTURE) return

        val ramp = createBitmap(
            width = 256,
            height = 1
        )
        ramp.setPixels(IntArray(256) { Color.rgb(it, it, it) }, 0, 256, 0, 0, 256, 1)
        val table = ColorMap.apply(
            bitmap = ramp,
            map = map
        )
        ramp.recycle()

        uploadTable(table)
    }

    internal fun bindGradientMap(palette: GradientPalette) {
        val table = createBitmap(
            width = 256,
            height = 1
        )
        val samples = palette.sampleColors(256)
        val colors = IntArray(256) { samples[it].colorInt or Color.BLACK }
        table.setPixels(colors, 0, 256, 0, 0, 256, 1)
        uploadTable(table)
    }

    private fun uploadTable(table: Bitmap) {
        GLES20.glActiveTexture(GLES20.GL_TEXTURE1)
        lookupTexture = OpenGlUtils.loadTexture(table, lookupTexture)
        GLES20.glActiveTexture(GLES20.GL_TEXTURE0)
    }

    private fun bindTexture(name: String, texture: Int, unit: Int = 1) {
        GLES20.glActiveTexture(GLES20.GL_TEXTURE0 + unit)
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, texture)
        GLES20.glUniform1i(uniform(name), unit)
        GLES20.glActiveTexture(GLES20.GL_TEXTURE0)
    }

    private fun bindParameters(current: VideoFilter) {
        val dx = 1f / outputWidth
        val dy = 1f / outputHeight
        set(
            name = "opacity",
            value = 1f
        )
        if (lookupResource != null) {
            set(
                name = "intensity",
                value = current.amount / 100f
            )
            return
        }
        set(
            name = "aspectRatio",
            value = outputHeight.toFloat() / outputWidth
        )
        set(
            name = "imageWidthFactor",
            value = dx
        )
        set(
            name = "imageHeightFactor",
            value = dy
        )
        set(
            name = "texelWidth",
            value = dx
        )
        set(
            name = "texelHeight",
            value = dy
        )
        GLES20.glUniform2f(uniform("pixel"), dx, dy)
        GLES20.glUniform1i(uniform("flipY"), if (isThumbnail) 0 else 1)
        val registration = type.registration
        val pattern = (registration.effect as? VideoShader)?.pattern
        if (pattern != null && lookupTexture == OpenGlUtils.NO_TEXTURE) {
            val table = pattern()
            GLES20.glUniform2f(
                uniform("tileSize"),
                table.width.toFloat(),
                table.height.toFloat()
            )
            uploadTable(table)
        }
        registration.bind(this, current)
    }
}