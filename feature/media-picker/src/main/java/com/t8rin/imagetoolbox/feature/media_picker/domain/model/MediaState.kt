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

data class MediaState(
    val media: List<Media> = emptyList(),
    val mappedMedia: List<MediaItem> = emptyList(),
    val error: String = "",
    val isLoading: Boolean = true,
    val isRefreshing: Boolean = false
)

fun MediaState.updateMedia(uri: String, transform: (Media) -> Media?): MediaState =
    updateMedia(setOf(uri), transform)

fun MediaState.updateMedia(uris: Set<String>, transform: (Media) -> Media?): MediaState {
    if (uris.isEmpty()) return this
    val changes = mutableMapOf<String, Media?>()
    val updated = media.mapNotNullTo(ArrayList(media.size)) { item ->
        if (item.uri in uris) transform(item).also { changes[item.uri] = it } else item
    }
    if (changes.isEmpty()) return this

    return copy(
        media = updated,
        mappedMedia = mappedMedia.mapNotNullTo(ArrayList(mappedMedia.size)) { item ->
            when (item) {
                is MediaItem.Header -> if (item.data.none { it.uri in uris }) item else {
                    val data = item.data.mapNotNull { changes.getOrDefault(it.uri, it) }
                    if (data.isEmpty()) null else item.copy(data = data)
                }

                is MediaItem.MediaViewItem -> if (item.media.uri !in uris) item else {
                    changes[item.media.uri]?.let { item.copy(media = it) }
                }
            }
        }
    )
}

data class AlbumState(
    val albums: List<Album> = emptyList(),
    val error: String = ""
)