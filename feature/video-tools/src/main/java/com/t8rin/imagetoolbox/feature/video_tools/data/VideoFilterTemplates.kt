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

import com.t8rin.imagetoolbox.core.domain.TEMPLATE_EXT
import com.t8rin.imagetoolbox.core.filters.domain.model.TemplateFilter
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.core.utils.createZip
import com.t8rin.imagetoolbox.core.utils.getString
import com.t8rin.imagetoolbox.core.utils.putEntry
import com.t8rin.imagetoolbox.feature.filters.data.utils.serialization.archiveEntryName
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoFilter
import com.t8rin.imagetoolbox.feature.video_tools.presentation.filters.components.model.GeneratedVideoFilterCatalog
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import java.io.ByteArrayOutputStream
import java.io.InputStream
import java.io.OutputStream
import java.util.zip.ZipInputStream

private const val MAX_TEMPLATES_SIZE = 2 * 1024 * 1024

internal val TemplateFilter.canExportTemplate: Boolean
    get() = filters.none { it is VideoFilter.ChromaKey && it.value.background.uri.isNotEmpty() }

internal fun writeVideoFilterTemplates(
    templates: List<TemplateFilter>,
    output: OutputStream
) {
    require(templates.isNotEmpty() && templates.all { it.canExportTemplate })
    output.createZip { zip ->
        var size = 0
        templates.forEachIndexed { index, template ->
            val content =
                GeneratedVideoFilterCatalog.encodeTemplateFilter(template).encodeToByteArray()
            size += content.size
            require(size <= MAX_TEMPLATES_SIZE) { getString(R.string.file_is_too_large) }
            zip.putEntry(
                name = template.archiveEntryName(index),
                input = content.inputStream()
            )
        }
    }
}

internal suspend fun readVideoFilterTemplates(
    input: InputStream
): List<TemplateFilter> = ZipInputStream(input.buffered()).use { zip ->
    val templates = mutableListOf<TemplateFilter>()
    var remaining = MAX_TEMPLATES_SIZE
    while (true) {
        currentCoroutineContext().ensureActive()
        val entry = zip.nextEntry ?: break
        require(entry.name.endsWith(".$TEMPLATE_EXT"))
        val content = zip.readTemplateContent(remaining)
        remaining -= content.size
        templates.add(GeneratedVideoFilterCatalog.decodeTemplateFilter(content.decodeToString()))
    }
    require(templates.isNotEmpty())
    templates
}

internal suspend fun InputStream.readTemplateContent(
    limit: Int = MAX_TEMPLATES_SIZE
): ByteArray {
    val output = ByteArrayOutputStream()
    val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
    val context = currentCoroutineContext()
    while (true) {
        context.ensureActive()
        val count = read(buffer)
        if (count < 0) break
        require(output.size() + count <= limit) { getString(R.string.file_is_too_large) }
        output.write(buffer, 0, count)
    }
    return output.toByteArray()
}