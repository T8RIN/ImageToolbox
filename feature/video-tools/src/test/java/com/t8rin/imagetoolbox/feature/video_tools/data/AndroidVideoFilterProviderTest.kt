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

package com.t8rin.imagetoolbox.feature.video_tools.data

import android.graphics.Bitmap
import com.t8rin.imagetoolbox.core.domain.transformation.EmptyTransformation
import com.t8rin.imagetoolbox.core.filters.domain.FilterProvider
import com.t8rin.imagetoolbox.core.filters.domain.model.Filter
import com.t8rin.imagetoolbox.feature.video_tools.data.effects.filters.VideoFilterThumbnail
import com.t8rin.imagetoolbox.feature.video_tools.presentation.filters.components.model.UiCubeLutFilter
import com.t8rin.imagetoolbox.feature.video_tools.presentation.filters.components.model.UiGlowFilter
import com.t8rin.imagetoolbox.feature.video_tools.presentation.filters.components.model.UiLUT512x512Filter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AndroidVideoFilterProviderTest {

    private val mapped = mutableListOf<Filter<*>>()
    private val provider = AndroidVideoFilterProvider(
        object : FilterProvider<Bitmap> {
            override fun filterToTransformation(filter: Filter<*>): EmptyTransformation<Bitmap> {
                mapped += filter
                return EmptyTransformation()
            }
        }
    )

    @Test
    fun customLutsUseThePhotoTransformationWithTheSameParameters() {
        val cube = UiCubeLutFilter()
        val image = UiLUT512x512Filter()
        provider.filterToTransformation(cube)
        provider.filterToTransformation(image)
        assertEquals(cube.value, (mapped.first() as Filter.CubeLut).value)
        assertEquals(image.value, (mapped.last() as Filter.LUT512x512).value)
    }

    @Test
    fun hiddenFiltersSkipThumbnailProcessing() {
        val filter = UiGlowFilter().apply { isVisible = false }
        assertTrue(provider.filterToTransformation(filter) is EmptyTransformation<*>)
    }

    @Test
    fun visibleFiltersUseVideoThumbnails() {
        assertTrue(provider.filterToTransformation(UiGlowFilter()) is VideoFilterThumbnail)
    }
}