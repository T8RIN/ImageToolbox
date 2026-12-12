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

package com.t8rin.imagetoolbox.feature.media_picker.data

import android.content.ContentResolver
import android.content.Context
import android.os.Build
import android.provider.MediaStore
import androidx.annotation.RequiresApi
import com.t8rin.imagetoolbox.core.domain.coroutines.DispatchersHolder
import com.t8rin.imagetoolbox.core.domain.utils.runSuspendCatching
import com.t8rin.imagetoolbox.feature.media_picker.data.utils.contentFlowObserver
import com.t8rin.imagetoolbox.feature.media_picker.data.utils.getAlbums
import com.t8rin.imagetoolbox.feature.media_picker.data.utils.getMedia
import com.t8rin.imagetoolbox.feature.media_picker.domain.MediaRetriever
import com.t8rin.imagetoolbox.feature.media_picker.domain.model.Album
import com.t8rin.imagetoolbox.feature.media_picker.domain.model.AllowedMedia
import com.t8rin.imagetoolbox.feature.media_picker.domain.model.Media
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.mapLatest
import kotlinx.coroutines.flow.update
import javax.inject.Inject

@RequiresApi(26)
internal class AndroidMediaRetriever @Inject constructor(
    @ApplicationContext private val context: Context,
    dispatchersHolder: DispatchersHolder
) : DispatchersHolder by dispatchersHolder, MediaRetriever {

    private val revision = MutableStateFlow(0)

    override fun invalidate() {
        revision.update { it + 1 }
    }

    override fun getAlbumsWithType(
        allowedMedia: AllowedMedia
    ): Flow<Result<List<Album>>> = context.retrieve {
        val albums = it.getAlbums(allowedMedia)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val trashAlbums = it.getAlbums(allowedMedia, Album.TRASH_ID)
                .filter { album -> album.id != Album.FAVORITES_ID }
            val thumbnail = trashAlbums.maxByOrNull(Album::timestamp)
            val trash = Album.Trash.copy(
                count = trashAlbums.sumOf(Album::count),
                uri = thumbnail?.uri.orEmpty(),
                pathToThumbnail = thumbnail?.pathToThumbnail.orEmpty()
            )
            if (trash.count > 0) albums + trash else albums
        } else albums
    }

    override fun mediaFlowWithType(
        albumId: Long,
        allowedMedia: AllowedMedia
    ): Flow<Result<List<Media>>> = getMediaByAlbumIdWithType(albumId, allowedMedia)

    override fun getMediaByAlbumIdWithType(
        albumId: Long,
        allowedMedia: AllowedMedia
    ): Flow<Result<List<Media>>> {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R &&
            (albumId == Album.FAVORITES_ID || albumId == Album.TRASH_ID)
        ) return flowOf(Result.success(emptyList()))
        return context.retrieve { it.getMedia(allowedMedia, albumId) }
    }

    override fun getMediaByType(
        allowedMedia: AllowedMedia
    ): Flow<Result<List<Media>>> = getMediaByAlbumIdWithType(Album.ALL_ID, allowedMedia)

    private val uris = arrayOf(
        MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
        MediaStore.Video.Media.EXTERNAL_CONTENT_URI,
        MediaStore.Files.getContentUri("external")
    )

    private fun <T> Context.retrieve(
        dataBody: suspend (ContentResolver) -> List<T>
    ) = contentFlowObserver(uris)
        .combine(revision) { _, _ -> }
        .mapLatest { runSuspendCatching { dataBody(contentResolver) } }
        .conflate()
        .flowOn(ioDispatcher)

}