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

import com.t8rin.imagetoolbox.feature.media_picker.domain.model.Album
import com.t8rin.imagetoolbox.feature.media_picker.domain.model.MediaOrder

internal class AlbumAccumulator {
    private val seen = hashSetOf<String>()
    private val albums = linkedMapOf<Long, Album>()
    private var favorites = Album.Favorites

    fun add(album: Album, isFavorite: Boolean) {
        if (!seen.add(album.uri)) return

        val current = albums[album.id]
        val cover = if (current == null || album.timestamp >= current.timestamp) album else current
        albums[album.id] = cover.copy(count = (current?.count ?: 0) + 1)

        if (isFavorite) {
            val favorite = if (favorites.count == 0L || album.timestamp > favorites.timestamp) {
                album.copy(id = Album.FAVORITES_ID, label = Album.Favorites.label)
            } else favorites
            favorites = favorite.copy(count = favorites.count + 1)
        }
    }

    fun result(order: MediaOrder): List<Album> = buildList {
        if (favorites.count > 0) add(favorites)
        addAll(order.sortAlbums(albums.values.toList()))
    }
}