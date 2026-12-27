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

package com.t8rin.imagetoolbox.feature.video_tools.data.effects.filters

import android.graphics.Bitmap
import com.t8rin.imagetoolbox.core.filters.domain.model.Filter
import com.t8rin.imagetoolbox.core.filters.domain.model.FilterInfo
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoFilter
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoFilter.Type
import kotlin.reflect.KClass

@Target(AnnotationTarget.PROPERTY)
@Retention(AnnotationRetention.SOURCE)
internal annotation class VideoFilterDefinition(
    val group: String,
    val filter: KClass<out Filter<*>> = Filter::class,
    val scale: Int = 0,
    val offset: Int = 0
)

internal open class VideoEffect(
    val info: FilterInfo? = null,
    val amountTitle: Int? = null,
    val detailTitle: Int? = null,
    val animated: Boolean = false
)

internal class VideoShader(
    val body: String,
    val functions: String = "",
    val pattern: (() -> Bitmap)? = null,
    info: FilterInfo? = null,
    amountTitle: Int? = null,
    detailTitle: Int? = null,
    animated: Boolean = false
) : VideoEffect(
    info = info,
    amountTitle = amountTitle,
    detailTitle = detailTitle,
    animated = animated
)

internal class VideoGpuEffect(
    val fragment: Type.(VideoGpuImageFilter?) -> String,
    val configure: VideoGpuImageFilter.(VideoFilter) -> Unit,
    val vertex: String? = null,
    val multiPass: Boolean = false,
    info: FilterInfo? = null,
    amountTitle: Int? = null,
    detailTitle: Int? = null
) : VideoEffect(
    info = info,
    amountTitle = amountTitle,
    detailTitle = detailTitle
)

internal class VideoFilterRegistration(
    val effect: VideoEffect,
    val parameterType: Class<out Filter.ParameterValue>? = null,
    val uniforms: String = "",
    val bind: VideoGpuImageFilter.(VideoFilter) -> Unit = (effect as? VideoGpuEffect)?.configure
        ?: {
            set(
                name = "amount",
                value = it.amount.toFloat()
            )
            set(
                name = "detail",
                value = it.detail.toFloat()
            )
        }
)

internal val Type.registration: VideoFilterRegistration
    get() = videoFilterRegistrations.getValue(this)