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
import com.t8rin.imagetoolbox.feature.video_tools.data.effects.filters.registration
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoFilter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class VideoFilterEditorInstrumentedTest {

    @Test
    fun eachCategoryHasAtLeastFifteenDistinctFilters() {
        val groups = VideoFilter.Type.entries.groupBy { it.ui.group }
        assertEquals(15, groups.size)
        groups.forEach { [category, types] ->
            val titles = types.map { it.info.title }.toSet()
            assertTrue(category.toString(), titles.size >= 15)
            assertEquals(category.toString(), types.size, titles.size)
        }
    }

    @Test
    fun videoLutsMatchThePhotoCollection() {
        val group = UiFilter.Group.LUT
        val photo = group.filters(canAddTemplates = true).map { it.title }.toSet()
        val video = VideoFilter.Type.entries.filter { it.ui.group == group }
        assertEquals(photo, video.map { it.info.title }.toSet())
    }

    @Test
    fun sharedEditorsKeepPhotoCategoriesControlsAndDefaults() {
        val categories = buildMap {
            UiFilter.groups.forEach { group ->
                group.filters(canAddTemplates = true).forEach {
                    put(it.serializationKey, group)
                }
            }
        }

        for (type in VideoFilter.Type.entries) {
            val layer = type.newFilter()
            assertEquals(type.name, type.registration.parameterType, layer.parameters?.javaClass)
            val video = UiVideoFilter(layer)
            assertEquals(type.name, layer, video.newInstance().value)
            val editor = type.ui.editor(layer) ?: continue
            val photo = editor.newInstance()

            assertEquals(type.name, categories[photo.serializationKey], type.ui.group)
            assertEquals(type.name, photo.info, video.info)
            assertEquals(type.name, photo.schema.parameters?.controls, video.schema.parameters?.controls)
            assertEquals(type.name, photo.singleNumber, video.singleNumber)
            assertEquals(type.name, photo.value, editor.value)
            assertEquals(type.name, layer, type.ui.update(layer, photo.value))
        }
    }
}