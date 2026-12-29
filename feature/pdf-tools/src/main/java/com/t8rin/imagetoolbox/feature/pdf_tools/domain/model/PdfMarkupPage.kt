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

package com.t8rin.imagetoolbox.feature.pdf_tools.domain.model

import com.t8rin.imagetoolbox.core.domain.model.OffsetModel
import com.t8rin.imagetoolbox.core.domain.model.RectModel
import com.t8rin.imagetoolbox.feature.draw.domain.DrawPathMode

data class PdfMarkupPage(
    val index: Int,
    val removed: Set<Int>,
    val image: Any,
    val width: Float,
    val height: Float,
    val pageCount: Int,
    val words: List<Word>,
    val annotations: List<Annotation>
) {
    data class Word(
        val topLeft: OffsetModel,
        val topRight: OffsetModel,
        val bottomLeft: OffsetModel,
        val bottomRight: OffsetModel
    ) {
        val centerLeft: OffsetModel
            get() = OffsetModel(
                x = (topLeft.x + bottomLeft.x) / 2f,
                y = (topLeft.y + bottomLeft.y) / 2f
            )

        val centerRight: OffsetModel
            get() = OffsetModel(
                x = (topRight.x + bottomRight.x) / 2f,
                y = (topRight.y + bottomRight.y) / 2f
            )

        val bounds = RectModel(
            left = minOf(topLeft.x, topRight.x, bottomLeft.x, bottomRight.x),
            top = minOf(topLeft.y, topRight.y, bottomLeft.y, bottomRight.y),
            right = maxOf(topLeft.x, topRight.x, bottomLeft.x, bottomRight.x),
            bottom = maxOf(topLeft.y, topRight.y, bottomLeft.y, bottomRight.y)
        )
    }

    data class Annotation(
        val index: Int,
        val bounds: RectModel,
        val mode: PdfMarkupMode = PdfMarkupMode.Draw,
        val pathMode: DrawPathMode = DrawPathMode.Free,
        val text: String,
        val size: Float,
        val color: Int?,
        val paths: List<List<OffsetModel>>,
        val regions: List<Word>
    )
}