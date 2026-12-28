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

package com.t8rin.imagetoolbox.feature.emoji_kitchen.domain

import com.t8rin.imagetoolbox.core.domain.saving.StorageProvider
import kotlinx.coroutines.flow.StateFlow

interface EmojiKitchenRepository : StorageProvider {
    val state: StateFlow<EmojiKitchenState>
    val favorites: StateFlow<Set<EmojiKitchenFavorite>>

    fun downloadCollection()

    fun importCollection(uri: String)

    fun deleteCollection()

    fun cancel()

    suspend fun latestVariant(
        first: String,
        second: String
    ): EmojiKitchenVariant?

    suspend fun compatibleEmojis(id: String): Set<String>

    suspend fun explore(id: String): List<EmojiKitchenCombination>

    suspend fun randomPair(): Pair<String, String>?

    suspend fun toggleFavorite(
        first: String,
        second: String
    )

    suspend fun removeFavorite(
        first: String,
        second: String
    )

    suspend fun favoriteCombinations(): List<EmojiKitchenFavoriteCombination>

    suspend fun resolveVariant(
        first: String,
        second: String
    ): String?
}