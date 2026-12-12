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

import android.content.ContentResolver
import android.database.Cursor
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.MediaStore
import android.provider.MediaStore.MediaColumns
import com.t8rin.imagetoolbox.core.utils.makeLog
import com.t8rin.imagetoolbox.feature.media_picker.domain.model.Album
import com.t8rin.imagetoolbox.feature.media_picker.domain.model.AllowedMedia
import com.t8rin.imagetoolbox.feature.media_picker.domain.model.Media
import com.t8rin.imagetoolbox.feature.media_picker.domain.model.MediaOrder
import com.t8rin.imagetoolbox.feature.media_picker.domain.model.OrderType
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive

private val albumColumns = buildList {
    add(MediaColumns._ID)
    add(MediaColumns.BUCKET_ID)
    add(MediaColumns.BUCKET_DISPLAY_NAME)
    add(MediaColumns.DATA)
    add(MediaColumns.DISPLAY_NAME)
    add(MediaColumns.MIME_TYPE)
    add(MediaColumns.DATE_MODIFIED)
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
        add(MediaColumns.RELATIVE_PATH)
        add(MediaColumns.VOLUME_NAME)
    }
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) add(MediaColumns.IS_FAVORITE)
}.toTypedArray()

private val mediaColumns = albumColumns + buildList {
    add(MediaColumns.SIZE)
    add(MediaColumns.DATE_TAKEN)
    add(MediaColumns.WIDTH)
    add(MediaColumns.HEIGHT)
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
        add(MediaColumns.IS_TRASHED)
        add(MediaColumns.DATE_EXPIRES)
        add(MediaColumns.GENERATION_MODIFIED)
    }
}

private suspend fun ContentResolver.forEachMediaRow(
    allowedMedia: AllowedMedia,
    albumId: Long,
    projection: Array<String>,
    read: Cursor.() -> Unit
) {
    val context = currentCoroutineContext()
    fun readCollection(uri: Uri, extensions: List<String> = emptyList()) {
        context.ensureActive()
        val clauses = mutableListOf<String>()
        val args = mutableListOf<String>()
        if (extensions.isNotEmpty()) {
            clauses += extensions.joinToString(" OR ", "(", ")") { "${MediaColumns.DATA} LIKE ?" }
            args.addAll(extensions)
        }
        when (albumId) {
            Album.ALL_ID, Album.TRASH_ID -> Unit
            Album.FAVORITES_ID -> clauses += "${MediaColumns.IS_FAVORITE}=1"
            else -> {
                clauses += "${MediaColumns.BUCKET_ID}=?"
                args += albumId.toString()
            }
        }
        val selection = clauses.joinToString(" AND ").ifEmpty { null }
        val cursor = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val bundle = Bundle().apply {
                if (selection != null) {
                    putString(ContentResolver.QUERY_ARG_SQL_SELECTION, selection)
                    putStringArray(
                        ContentResolver.QUERY_ARG_SQL_SELECTION_ARGS,
                        args.toTypedArray()
                    )
                }
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    putInt(
                        MediaStore.QUERY_ARG_MATCH_TRASHED,
                        if (albumId == Album.TRASH_ID) MediaStore.MATCH_ONLY else MediaStore.MATCH_EXCLUDE
                    )
                }
            }
            query(uri, projection, bundle, null)
        } else {
            query(uri, projection, selection, args.toTypedArray(), null)
        }
        cursor?.use {
            while (it.moveToNext()) {
                context.ensureActive()
                try {
                    it.read()
                } catch (e: CancellationException) {
                    throw e
                } catch (e: RuntimeException) {
                    e.makeLog("MediaStore")
                }
            }
        }
    }

    if (allowedMedia !is AllowedMedia.Videos) {
        readCollection(MediaStore.Images.Media.EXTERNAL_CONTENT_URI)
    }
    val extensions = getSupportedFileSequence(allowedMedia).toList()
    if (extensions.isNotEmpty()) {
        readCollection(MediaStore.Files.getContentUri("external"), extensions)
    }
    if (allowedMedia !is AllowedMedia.Photos) {
        readCollection(MediaStore.Video.Media.EXTERNAL_CONTENT_URI)
    }
}

internal suspend fun ContentResolver.getMedia(
    allowedMedia: AllowedMedia,
    albumId: Long
): List<Media> {
    val media = mutableListOf<Media>()
    val seen = hashSetOf<String>()
    forEachMediaRow(allowedMedia, albumId, mediaColumns) {
        val item = getMediaFromCursor()
        if (allowedMedia is AllowedMedia.Photos && !allowedMedia.matches(
                item.mimeType,
                item.label
            )
        ) {
            return@forEachMediaRow
        }
        if (seen.add(item.uri)) media.add(item)
    }
    return MediaOrder.Date(OrderType.Descending).sortMedia(media)
}

internal suspend fun ContentResolver.getAlbums(
    allowedMedia: AllowedMedia,
    albumId: Long = Album.ALL_ID
): List<Album> {
    val albums = AlbumAccumulator()
    forEachMediaRow(allowedMedia, albumId, albumColumns) {
        val id = getLong(getColumnIndexOrThrow(MediaColumns._ID))
        val path = getString(getColumnIndexOrThrow(MediaColumns.DATA)) ?: return@forEachMediaRow
        val customFormat = SUPPORTED_FILES[path.substringAfterLast('.', "").lowercase()]
        val mimeType = customFormat?.first
            ?: getString(getColumnIndexOrThrow(MediaColumns.MIME_TYPE)).orEmpty()
        if (allowedMedia is AllowedMedia.Photos && allowedMedia.hasExtension) {
            val label = getString(getColumnIndexOrThrow(MediaColumns.DISPLAY_NAME)).orEmpty()
            if (!allowedMedia.matches(mimeType, label)) return@forEachMediaRow
        }
        albums.add(
            album = Album(
                id = getLong(getColumnIndexOrThrow(MediaColumns.BUCKET_ID)),
                label = getString(getColumnIndexOrThrow(MediaColumns.BUCKET_DISPLAY_NAME))
                    ?: Build.MODEL,
                uri = mediaStoreItemUri(id, mimeType, customFormat != null).toString(),
                pathToThumbnail = path,
                relativePath = getOptionalString(MediaColumns.RELATIVE_PATH) ?: path,
                timestamp = getLong(getColumnIndexOrThrow(MediaColumns.DATE_MODIFIED))
            ),
            isFavorite = getOptionalInt(MediaColumns.IS_FAVORITE) == 1
        )
    }
    return albums.result(MediaOrder.Date(OrderType.Descending))
}