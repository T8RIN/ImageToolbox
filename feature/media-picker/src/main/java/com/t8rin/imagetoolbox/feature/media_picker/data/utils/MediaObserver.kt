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

package com.t8rin.imagetoolbox.feature.media_picker.data.utils

import android.content.ContentUris
import android.content.Context
import android.database.ContentObserver
import android.database.Cursor
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import com.t8rin.imagetoolbox.feature.media_picker.domain.model.Media
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.onEach

internal fun Context.contentFlowObserver(uris: Array<Uri>) = callbackFlow {
    val observer = object : ContentObserver(null) {
        override fun onChange(selfChange: Boolean) {
            trySend(false)
        }
    }
    for (uri in uris) {
        contentResolver.registerContentObserver(uri, true, observer)
    }
    trySend(true)
    awaitClose {
        contentResolver.unregisterContentObserver(observer)
    }
}.conflate().onEach { if (!it) delay(1000) }

fun Cursor.getMediaFromCursor(): Media {
    val id: Long =
        getLong(getColumnIndexOrThrow(MediaStore.MediaColumns._ID))
    val path: String =
        getString(getColumnIndexOrThrow(MediaStore.MediaColumns.DATA))
    val relativePath = getOptionalString(MediaStore.MediaColumns.RELATIVE_PATH) ?: path
    val title: String =
        getString(getColumnIndexOrThrow(MediaStore.MediaColumns.DISPLAY_NAME))
    val albumID: Long =
        getLong(getColumnIndexOrThrow(MediaStore.MediaColumns.BUCKET_ID))
    val albumLabel = getOptionalString(MediaStore.MediaColumns.BUCKET_DISPLAY_NAME) ?: Build.MODEL
    val takenTimestamp = getOptionalLong(MediaStore.MediaColumns.DATE_TAKEN)
    val modifiedTimestamp: Long =
        getLong(getColumnIndexOrThrow(MediaStore.MediaColumns.DATE_MODIFIED))

    val expiryTimestamp = getOptionalLong(MediaStore.MediaColumns.DATE_EXPIRES)
    val width: Int? = getPositiveIntOrNull(MediaStore.MediaColumns.WIDTH)
    val height: Int? = getPositiveIntOrNull(MediaStore.MediaColumns.HEIGHT)

    val customFormat = SUPPORTED_FILES[path.substringAfterLast('.', "").lowercase()]
    val mimeType = customFormat?.first
        ?: getString(getColumnIndexOrThrow(MediaStore.MediaColumns.MIME_TYPE)).orEmpty()

    val uri = mediaStoreItemUri(id, mimeType, customFormat != null)

    return Media(
        id = id,
        label = title,
        uri = uri.toString(),
        path = path,
        relativePath = relativePath,
        albumID = albumID,
        albumLabel = albumLabel,
        timestamp = modifiedTimestamp,
        takenTimestamp = takenTimestamp,
        expiryTimestamp = expiryTimestamp,
        mimeType = mimeType,
        width = width,
        height = height,
        isFavorite = getOptionalInt(MediaStore.MediaColumns.IS_FAVORITE) == 1,
        isTrashed = getOptionalInt(MediaStore.MediaColumns.IS_TRASHED) == 1,
        volumeName = getOptionalString(MediaStore.MediaColumns.VOLUME_NAME) ?: "external",
        size = getOptionalLong(MediaStore.MediaColumns.SIZE),
        generationModified = getOptionalLong(MediaStore.MediaColumns.GENERATION_MODIFIED)
    )
}

private fun Cursor.getOptionalLong(column: String): Long? =
    getColumnIndex(column).takeIf { it != -1 && !isNull(it) }?.let(::getLong)

internal fun Cursor.getOptionalInt(column: String): Int =
    getColumnIndex(column).takeIf { it >= 0 && !isNull(it) }?.let(::getInt) ?: 0

internal fun Cursor.getOptionalString(column: String): String? =
    getColumnIndex(column).takeIf { it >= 0 && !isNull(it) }?.let(::getString)

internal fun Cursor.mediaStoreItemUri(id: Long, mimeType: String, customFormat: Boolean): Uri {
    val volume = getOptionalString(MediaStore.MediaColumns.VOLUME_NAME) ?: "external"
    val collection = when {
        customFormat -> MediaStore.Files.getContentUri(volume)
        mimeType.startsWith("image/") -> MediaStore.Images.Media.getContentUri(volume)
        mimeType.startsWith("video/") -> MediaStore.Video.Media.getContentUri(volume)
        else -> MediaStore.Files.getContentUri(volume)
    }
    return ContentUris.withAppendedId(collection, id)
}

private fun Cursor.getPositiveIntOrNull(column: String): Int? = runCatching {
    val index = getColumnIndex(column)
    if (index != -1 && !isNull(index)) getInt(index).takeIf { it > 0 } else null
}.getOrNull()