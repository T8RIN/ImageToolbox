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

package com.t8rin.imagetoolbox.core.data.image

import com.t8rin.exif.ExifInterface
import com.t8rin.imagetoolbox.core.data.image.utils.compressor.updateJpegPrimarySize
import com.t8rin.imagetoolbox.core.domain.image.Metadata
import com.t8rin.imagetoolbox.core.domain.image.clearAttribute
import com.t8rin.imagetoolbox.core.domain.image.model.MetadataTag
import com.t8rin.imagetoolbox.core.domain.image.toMap
import com.t8rin.imagetoolbox.core.utils.makeLog
import java.io.FileDescriptor

private data class ExifInterfaceMetadata(
    private val exifInterface: ExifInterface,
    private val fileDescriptor: FileDescriptor? = null
) : Metadata {

    override var shouldClearAllAttributes: Boolean = false
        private set

    override fun saveAttributes(): Metadata = apply {
        exifInterface.saveAttributes()
        runCatching { fileDescriptor?.updateJpegPrimarySize() }
            .onFailure { it.makeLog("updateJpegPrimarySize") }
    }

    override fun getAttribute(
        tag: MetadataTag
    ): String? = exifInterface.getAttribute(tag.key)

    override fun setAttribute(
        tag: MetadataTag,
        value: String?
    ): Metadata = apply {
        exifInterface.setAttribute(tag.key, value)
    }

    override fun clearAttributes(
        attributes: List<MetadataTag>
    ): Metadata = apply {
        attributes.forEach(::clearAttribute)

        if (attributes.containsAll(MetadataTag.entries)) {
            shouldClearAllAttributes = true
            exifInterface.clearAttributes()
        }
    }

    override fun toString(): String = "Android(${toMap()})"

}

internal fun ExifInterface.toMetadata(): Metadata = ExifInterfaceMetadata(this)

internal fun FileDescriptor.toMetadata(): Metadata =
    ExifInterfaceMetadata(ExifInterface(this), this)
