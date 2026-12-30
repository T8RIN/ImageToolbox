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

package com.t8rin.imagetoolbox.feature.video_tools.data.effects.filters.model

import com.t8rin.imagetoolbox.core.filters.domain.model.Filter
import com.t8rin.imagetoolbox.feature.video_tools.domain.VideoFilterFactory
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoFilter
import java.util.concurrent.ConcurrentHashMap
import kotlin.reflect.KClass

internal class VideoFilterRegistration<F : VideoFilter<*>>(
    val type: KClass<out VideoFilter<*>>,
    val implementation: KClass<F>,
    val transformationKey: String,
    val storedKey: String,
    val paramsKey: String? = null,
    val encodeParams: ((Any) -> String?)? = null,
    val cacheParams: ((Any) -> String?)? = null,
    val decodeParams: ((String) -> Filter.ParameterValue)? = null,
    val createTransformation: (Any?) -> F
)

internal object GeneratedVideoFilterRegistry {
    val registrations = videoFilterRegistrations()
    private val byStoredKey = registrations.associateBy { it.storedKey }
    private val byClass = registrations.associateByTo(ConcurrentHashMap()) { it.implementation }

    private fun registrationFor(filter: VideoFilter<*>): VideoFilterRegistration<*> =
        byClass.getOrPut(filter::class) {
            registrations.first { it.type.isInstance(filter) }
        }

    fun transform(filter: VideoFilter<*>): VideoFilter<*> {
        val entry = registrationFor(filter)
        if (filter::class == entry.implementation) return filter
        return entry.createTransformation(filter.value)
    }

    fun cacheKey(filter: VideoFilter<*>): String {
        val entry = registrationFor(filter)
        if (filter.value is Filter.EmptyValue) return entry.transformationKey
        val parameters = requireNotNull(entry.cacheParams?.invoke(filter.value))
        return "${entry.transformationKey}:$parameters"
    }

    fun storedKey(filter: VideoFilter<*>): String = registrationFor(filter).storedKey

    fun encodeParams(filter: VideoFilter<*>): Pair<String, String> {
        if (filter.value is Filter.EmptyValue) return "Unit" to "Unit"
        val entry = registrationFor(filter)
        val payload = requireNotNull(entry.encodeParams?.invoke(filter.value))
        return requireNotNull(entry.paramsKey) to payload
    }

    fun restoreStored(
        key: String,
        params: Pair<String, String>?,
        factory: VideoFilterFactory
    ): VideoFilter<*>? {
        val entry = byStoredKey[key] ?: return null
        requireNotNull(params)
        val value = if (entry.paramsKey == null) {
            require(params == ("Unit" to "Unit"))
            null
        } else {
            require(params.first == entry.paramsKey)
            requireNotNull(entry.decodeParams).invoke(params.second)
        }
        return factory.restore(key, value)
    }
}