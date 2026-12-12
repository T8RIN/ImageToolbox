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
import com.t8rin.imagetoolbox.feature.media_picker.domain.model.MediaDateGroup
import com.t8rin.imagetoolbox.feature.media_picker.domain.model.MediaOrder
import com.t8rin.imagetoolbox.feature.media_picker.domain.model.OrderType
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate
import java.util.Locale

class AlbumAccumulatorTest {
    private val newestFirst = MediaOrder.Date(OrderType.Descending)

    @Test
    fun countsDistinctUrisAndPicksTheNewestCoverForEachAlbum() {
        val first = Album(1, "Camera", "volumeA/1", "one", "", 1)
        val second = first.copy(uri = "volumeB/1", timestamp = 3)
        val third = first.copy(id = 2, uri = "volumeA/2", timestamp = 2)
        val albums = AlbumAccumulator()
        albums.add(first, true)
        albums.add(third, false)
        albums.add(second, true)
        albums.add(second, true)

        assertEquals(
            listOf(
                second.copy(id = Album.FAVORITES_ID, label = Album.Favorites.label, count = 2),
                second.copy(count = 2),
                third.copy(count = 1)
            ),
            albums.result(newestFirst)
        )
    }

    @Test
    fun equalTimestampsPreserveAlbumOrderAndNoEmptyFavoritesAreShown() {
        val first = Album(5, "A", "A/1", "one", "", 1)
        val second = first.copy(id = 2, uri = "B/1")
        val replacement = first.copy(uri = "A/2")
        val albums = AlbumAccumulator()
        albums.add(first, false)
        albums.add(second, false)
        albums.add(replacement, false)

        assertEquals(
            listOf(replacement.copy(count = 2), second.copy(count = 1)),
            albums.result(newestFirst)
        )
    }

    @Test
    fun relativeLabelsUseLocalDatesAcrossYearBoundaries() {
        val today = LocalDate.of(2026, 1, 1)
        val labels = MediaDateLabels("Today", "Yesterday", today, Locale.US)
        assertEquals("Today", labels.format(today, MediaDateGroup.Day))
        assertEquals("Yesterday", labels.format(today.minusDays(1), MediaDateGroup.Day))
        assertEquals("Tuesday", labels.format(today.minusDays(2), MediaDateGroup.Day))
        assertEquals("Fri, 26 December 2025", labels.format(today.minusDays(6), MediaDateGroup.Day))
        assertEquals("Fri, 2 January", labels.format(today.plusDays(1), MediaDateGroup.Day))
    }
}