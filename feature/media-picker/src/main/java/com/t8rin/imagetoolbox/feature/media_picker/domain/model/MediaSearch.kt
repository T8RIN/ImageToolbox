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

internal fun String.isFilenameOnlyQuery() = isBlank() || startsWith("*") || endsWith("*")

internal fun List<Media>.searchByName(query: String): List<Media> {
    if (query.isBlank()) return this
    val matches = nameMatcher(query)
    return filter { matches(it.label) }
}

internal fun List<Media>.searchByPeople(
    query: String,
    categories: List<SemanticSearchCategoryResult>
): List<Media> {
    if (query.isBlank()) return emptyList()
    val matches = nameMatcher(query)
    val uris = categories.asSequence().filter {
        val person = it.category as? SemanticSearchCategory.Person
        person != null && !person.hidden && person.name.isNotBlank() && matches(person.name)
    }.flatMap { it.media.asSequence() }.mapTo(hashSetOf(), Media::uri)
    if (uris.isEmpty()) return emptyList()
    return filter { uris.remove(it.uri) }
}

private fun nameMatcher(query: String): (String) -> Boolean {
    if (query.startsWith('*')) {
        val suffix = query.drop(1)
        return { it.endsWith(suffix, ignoreCase = true) }
    }
    if (query.endsWith('*')) {
        val prefix = query.dropLast(1)
        return { it.startsWith(prefix, ignoreCase = true) }
    }
    return { it.contains(query, ignoreCase = true) }
}

internal fun mergeMediaSearchResults(
    nameMatches: List<Media>,
    contentMatches: List<Media>
): List<Media> = buildList(nameMatches.size + contentMatches.size) {
    val seen = HashSet<String>(nameMatches.size + contentMatches.size)
    nameMatches.filterTo(this) { seen.add(it.uri) }
    contentMatches.filterTo(this) { seen.add(it.uri) }
}