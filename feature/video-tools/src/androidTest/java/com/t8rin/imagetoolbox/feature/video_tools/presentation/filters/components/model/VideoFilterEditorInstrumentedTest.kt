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

package com.t8rin.imagetoolbox.feature.video_tools.presentation.filters.components.model

import com.t8rin.imagetoolbox.core.filters.presentation.model.UiFilter
import com.t8rin.imagetoolbox.feature.video_tools.data.effects.transformation
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class VideoFilterEditorInstrumentedTest {

    @Test
    fun eachCategoryHasAtLeastFifteenDistinctFilters() {
        val groups = UiVideoFilter.groups
        val registrations = GeneratedVideoFilterCatalog.registrations.groupBy { it.group }
        assertEquals(15, groups.size)
        assertEquals(registrations.keys, groups.keys.map { it.group }.toSet())
        groups.forEach { [category, filters] ->
            val group = requireNotNull(category.group)
            val titles = filters.map { it.title }.toSet()
            assertTrue(group, titles.size >= 15)
            assertEquals(group, filters.size, titles.size)
            assertEquals(
                group,
                registrations.getValue(group).map { it.key }.toSet(),
                filters.map { it.serializationKey }.toSet()
            )
        }
    }

    @Test
    fun videoLutsMatchThePhotoCollection() {
        val lut = UiFilter.Group.LUT
        val photo = lut.filters(canAddTemplates = true).map { it.title }.toSet()
        val video = GeneratedVideoFilterCatalog.registrations.filter { it.group == lut.group }
        assertEquals(photo, video.map { it.create(null).title }.toSet())
    }

    @Test
    fun sharedEditorsKeepPhotoCategoriesControlsAndDefaults() {
        val photos = UiFilter.groups.flatMap { group ->
            group.filters(canAddTemplates = true).map { it.title to (group to it) }
        }.toMap()
        var shared = 0
        for (registration in GeneratedVideoFilterCatalog.registrations) {
            val filter = registration.create(null).transformation
            val video = filter.toUiFilter()
            assertEquals(registration.key, filter.value.javaClass, video.value.javaClass)
            val restored = video.transformation
            assertEquals(registration.key, filter::class, restored::class)
            assertEquals(registration.key, filter.value, restored.value)
            assertEquals(registration.key, filter.isVisible, video.isVisible)
            assertEquals(registration.key, filter.value, video.newInstance().value)

            val [category, photo] = photos[video.title] ?: continue
            if (photo.value.javaClass.interfaces.none { it.isInstance(video.value) }) continue

            shared++
            assertEquals(registration.key, category.group, registration.group)
            assertEquals(registration.key, photo.info, video.info)
            assertEquals(
                registration.key,
                photo.schema.parameters?.controls,
                video.schema.parameters?.controls
            )
            assertEquals(registration.key, photo.singleNumber, video.singleNumber)
            assertEquals(registration.key, photo.value, photo.copy(video.value).value)
        }
        assertEquals(222, shared)
    }
}