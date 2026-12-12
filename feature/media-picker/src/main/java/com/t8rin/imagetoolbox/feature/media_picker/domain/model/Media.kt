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

package com.t8rin.imagetoolbox.feature.media_picker.domain.model

import androidx.core.net.toUri
import com.t8rin.imagetoolbox.core.domain.model.IntegerSize
import com.t8rin.imagetoolbox.core.domain.utils.humanFileSize
import com.t8rin.imagetoolbox.core.utils.fileSize

data class Media(
    val id: Long = 0,
    val label: String,
    val uri: String,
    val path: String,
    val relativePath: String,
    val albumID: Long,
    val albumLabel: String,
    val timestamp: Long,
    val expiryTimestamp: Long? = null,
    val takenTimestamp: Long? = null,
    val mimeType: String,
    val width: Int? = null,
    val height: Int? = null,
    val size: Long? = null,
    val isFavorite: Boolean = false,
    val isTrashed: Boolean = false,
    val volumeName: String = "external",
    val generationModified: Long? = null,
) {
    val fileSize: Long by lazy { size ?: uri.toUri().fileSize() ?: 0 }

    val humanFileSize: String by lazy { humanFileSize(fileSize) }

    val imageSize: IntegerSize?
        get() = if (width != null && width > 0 && height != null && height > 0) {
            IntegerSize(width, height)
        } else null

    val isRaw: Boolean
        get() = mimeType.startsWith("image/x-") || mimeType.startsWith("image/vnd.")

    val fileExtension: String
        get() = label.substringAfterLast('.')
}