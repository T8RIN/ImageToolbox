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

package com.t8rin.imagetoolbox.feature.widgets.domain.model

import kotlinx.serialization.Serializable
import kotlin.random.Random

@Serializable
data class WidgetConfig(
    val layout: WidgetLayout = WidgetLayout.Flower,
    val tools: List<WidgetTool> = emptyList(),
    val columns: Int = 3,
    val rows: Int = 2,
    val petals: Int = 6,
    val verticalFlower: Boolean = false,
    val triangleTools: Int = 5,
    val triangleAngle: Int = 195,
    val starPoints: Int = 5,
    val ovalTools: Int = 6,
    val capsuleTools: Int = 2,
    val polygon: PolygonShape = PolygonShape.Pentagon,
    val shape: Int = when (layout) {
        WidgetLayout.Photo -> 11
        WidgetLayout.Slideshow -> 1
        else -> 0
    },
    val shapeSeed: Int = 0,
    val background: Int? = null,
    val tint: Int? = null,
    val container: Int? = null,
    val opacity: Float = 1f,
    val buttonOpacity: Float = 1f,
    val scale: Float = 1f,
    val spacing: Float = 1f,
    val iconScale: Float = 1f,
    val rotation: Float = 0f,
    val borderWidth: Float = 0f,
    val borderColor: Int? = null,
    val photoUri: String? = null,
    val photos: List<WidgetPhoto> = emptyList(),
    val photoLayout: PhotoLayout = PhotoLayout.Left,
    val photoShape: Int = PhotoToolShape,
    val intervalMinutes: Int = 0,
    val zoom: Float = 1f,
    val offsetX: Float = 0f,
    val offsetY: Float = 0f,
    val photoRotation: Float = 0f,
    val saturation: Float = 1f,
    val brightness: Float = 0f,
    val contrast: Float = 1f,
    val fit: Boolean = false,
    val openPhoto: Boolean = true
) {
    private val shuffledShapes by lazy {
        ShapeIndices.shuffled(Random(shapeSeed))
    }

    internal fun resolveShape(
        selection: Int,
        index: Int
    ): Int = when (selection) {
        RandomShape -> shuffledShapes[index.mod(shuffledShapes.size)]
        in ShapeIndices -> selection
        else -> 0
    }

    internal fun photoIndex(page: Int): Int =
        if (layout == WidgetLayout.Slideshow && photos.isNotEmpty()) {
            page.mod(photos.size)
        } else page

    fun photoAt(index: Int): String? = if (layout.multiplePhotos) {
        photos.getOrNull(photoIndex(index))?.uri
    } else photoUri

    companion object {
        private val ShapeIndices = 0..PhotoToolShape
    }
}