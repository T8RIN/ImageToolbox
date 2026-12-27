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

package com.t8rin.imagetoolbox.feature.video_tools.data

import android.graphics.Bitmap
import androidx.core.net.toUri
import com.t8rin.imagetoolbox.core.data.utils.compress
import com.t8rin.imagetoolbox.core.domain.json.JsonParser
import com.t8rin.imagetoolbox.core.filters.domain.model.Filter
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.core.utils.createZip
import com.t8rin.imagetoolbox.core.utils.getString
import com.t8rin.imagetoolbox.core.utils.putEntry
import com.t8rin.imagetoolbox.feature.video_tools.data.effects.filters.readLookupBitmap
import com.t8rin.imagetoolbox.feature.video_tools.data.effects.filters.validateLookupImage
import com.t8rin.imagetoolbox.feature.video_tools.data.effects.readCubeLut
import com.t8rin.imagetoolbox.feature.video_tools.data.input.maxMediaBufferSize
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoFilter
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoFilter.Type
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoFilterLibrary
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.InputStream
import java.io.OutputStream
import java.util.zip.ZipInputStream
import kotlin.coroutines.CoroutineContext

private const val MANIFEST = "video_filter_templates.json"
private const val MAX_MANIFEST_SIZE = 2L * 1024 * 1024

internal suspend fun JsonParser.writeVideoFilterTemplates(
    templates: Map<String, List<VideoFilter>>,
    output: OutputStream,
    openLut: (String) -> InputStream
) {
    require(templates.isNotEmpty())
    val assets = mutableMapOf<Pair<Type, String>, String>()
    val portable = templates.mapValues { [_, layers] ->
        layers.map { filter ->
            val layer = filter.forTemplate()
            require(layer.chromaKey?.backgroundUri == null) {
                getString(R.string.unsupported_type, getString(R.string.video_chroma_key))
            }
            layer.mapLutPath(
                assets = assets,
                resolve = { _, entry -> entry }
            )
        }
    }
    val json = requireNotNull(encodeVideoFilterLibrary(VideoFilterLibrary(templates = portable))) {
        getString(R.string.processing_failed)
    }.toByteArray()
    require(json.size <= MAX_MANIFEST_SIZE) { getString(R.string.file_is_too_large) }

    val context = currentCoroutineContext()
    var remaining = maxMediaBufferSize()
    output.createZip(
        block = { zip ->
            zip.putEntry(
                name = MANIFEST,
                input = json.inputStream()
            )
            for ([asset, name] in assets) {
                val [type, path] = asset
                val input = if (type == Type.LUT512x512) {
                    path.readLookupBitmap().compress(Bitmap.CompressFormat.PNG, 100).inputStream()
                } else openLut(path)
                input.use {
                    zip.putEntry(
                        name = name,
                        write = { stream ->
                            remaining -= input.copyLimitedTo(
                                output = stream,
                                limit = remaining,
                                context = context
                            )
                        }
                    )
                }
            }
        }
    )
}

internal suspend fun JsonParser.readVideoFilterTemplates(
    input: InputStream,
    createLut: (extension: String) -> File
): Map<String, List<VideoFilter>> = ZipInputStream(input.buffered()).use { zip ->
    require(zip.nextEntry?.name == MANIFEST)
    val context = currentCoroutineContext()
    val json = ByteArrayOutputStream()
    zip.copyLimitedTo(
        output = json,
        limit = MAX_MANIFEST_SIZE,
        context = context
    )
    val stored = requireNotNull(
        decodeVideoFilterLibrary(
            json = json.toString("UTF-8"),
            strict = true
        )
    )
    val assets = mutableMapOf<Pair<Type, String>, String>()
    var remaining = maxMediaBufferSize()
    stored.templates.mapValues { [name, layers] ->
        require(name.isNotBlank() && layers.isNotEmpty())
        layers.map { layer ->
            require(layer.amount in layer.type.limits && layer.detail in layer.type.detailLimits)
            require(layer.chromaKey?.backgroundUri == null)
            require((layer.type == Type.ChromaKey) == (layer.chromaKey != null))
            require((layer.type == Type.MotionHeatmap) == (layer.heatmap != null))
            when (layer.type) {
                Type.CubeLut -> require(!layer.enabled || layer.lut != null)
                Type.LUT512x512 -> Unit
                else -> require(layer.lut == null)
            }
            when (val value = layer.parameters) {
                is Filter.ColorBalance.Value -> require(value.adjustments.size == 9)
                is Filter.ColorMatrix3x3.Value -> require(value.matrix.size == 9)
                is Filter.Convolution3x3.Value -> require(value.kernel.size == 9)
                else -> Unit
            }

            layer.mapLutPath(
                assets = assets,
                resolve = { path, entry ->
                    require(path == entry && zip.nextEntry?.name == entry)
                    val file = createLut(entry.substringAfterLast('.'))
                    remaining -= file.outputStream().use {
                        zip.copyLimitedTo(
                            output = it,
                            limit = remaining,
                            context = context
                        )
                    }
                    if (layer.type == Type.LUT512x512) file.validateLookupImage()
                    else file.bufferedReader().use { it.readCubeLut() }
                    file.toUri().toString()
                }
            )
        }
    }
}

private inline fun VideoFilter.mapLutPath(
    assets: MutableMap<Pair<Type, String>, String>,
    resolve: (path: String, entry: String) -> String
): VideoFilter {
    val lut = lut ?: return this
    val path = assets.getOrPut(type to lut.path) {
        val extension = if (type == Type.LUT512x512) "png" else "cube"
        resolve(lut.path, "lut_${assets.size}.$extension")
    }
    return copy(lut = lut.copy(path = path))
}

private fun InputStream.copyLimitedTo(
    output: OutputStream,
    limit: Long,
    context: CoroutineContext
): Long {
    val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
    var remaining = limit
    while (true) {
        context.ensureActive()
        val count = read(buffer)
        if (count < 0) return limit - remaining
        remaining -= count
        require(remaining >= 0) { getString(R.string.file_is_too_large) }
        output.write(buffer, 0, count)
    }
}