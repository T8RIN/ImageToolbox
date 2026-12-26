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

package com.t8rin.imagetoolbox.feature.video_tools.domain.model

import org.junit.Assert.assertEquals
import org.junit.Test

class VideoPlaylistTest {

    @Test
    fun boundaryBelongsToTheNextClip() {
        val playlist = VideoPlaylist(listOf(1250, 500, 2500))
        assertEquals(4250L, playlist.durationMs)
        assertEquals(listOf(0L, 1250L, 1750L), playlist.starts)
        assertEquals(0 to 1249L, playlist.positionAt(1249))
        assertEquals(1 to 0L, playlist.positionAt(1250))
        assertEquals(1 to 499L, playlist.positionAt(1749))
        assertEquals(2 to 0L, playlist.positionAt(1750))
        assertEquals(2 to 2499L, playlist.positionAt(4250))
    }

    @Test
    fun clipsLastingOneMillisecondAreReachable() {
        val playlist = VideoPlaylist(listOf(1, 1, 1))
        assertEquals(0 to 0L, playlist.positionAt(-1))
        assertEquals(1 to 0L, playlist.positionAt(1))
        assertEquals(2 to 0L, playlist.positionAt(2))
        assertEquals(2 to 0L, playlist.positionAt(10))
        assertEquals(0 to 0L, VideoPlaylist(listOf(1)).positionAt(1))
    }

    @Test(expected = IllegalArgumentException::class)
    fun emptyPlaylistIsInvalid() {
        VideoPlaylist(emptyList())
    }
}