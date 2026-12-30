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

package com.t8rin.imagetoolbox.feature.widgets.domain

import android.graphics.Bitmap
import androidx.glance.GlanceId
import com.t8rin.imagetoolbox.feature.widgets.domain.model.WidgetConfig
import com.t8rin.imagetoolbox.feature.widgets.domain.model.WidgetState

internal interface WidgetStorage {

    suspend fun getState(id: GlanceId): WidgetState

    suspend fun awaitConfiguredState(id: GlanceId): WidgetState

    suspend fun loadPhotos(
        config: WidgetConfig,
        page: Int = 0,
        size: Int = 2048
    ): List<Bitmap?>

    suspend fun save(
        id: GlanceId,
        config: WidgetConfig
    )

    suspend fun changePage(
        id: GlanceId,
        step: Int
    )

    suspend fun delete(id: GlanceId)

}