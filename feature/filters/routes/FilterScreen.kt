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

package com.t8rin.imagetoolbox.feature.filters.presentation

import androidx.annotation.StringRes
import androidx.compose.ui.graphics.vector.ImageVector
import com.t8rin.imagetoolbox.core.resources.Icons
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.core.resources.icons.AutoFixHigh
import com.t8rin.imagetoolbox.core.resources.icons.Texture
import com.t8rin.imagetoolbox.core.ui.utils.navigation.Group
import com.t8rin.imagetoolbox.core.ui.utils.navigation.Screen
import com.t8rin.imagetoolbox.core.ui.utils.navigation.ScreenInput
import com.t8rin.imagetoolbox.core.ui.utils.navigation.Uri
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class FilterScreen(
    @SerialName("dataType") override val type: Type? = null
) : Screen.Tool(
    id = 4,
    title = R.string.filter,
    subtitle = R.string.filter_sub
) {
    override val group get() = Group.Create
    override val order get() = 1
    override val simpleName get() = "Filter"
    override val icon get() = Icons.Outlined.AutoFixHigh
    override val twoToneIcon get() = Icons.TwoTone.AutoFixHigh
    override val searchKeywordsRes get() = listOf(R.string.search_keywords_filter)

    override fun ScreenInput.addScreens() {
        images(single = 7, multiple = 4) { FilterScreen(Type.Basic(uris)) }
        singleImage?.add(12, FilterScreen(Type.Masking(firstUri)))
    }

    override fun withSelection(target: Screen): Screen {
        val original = type as? Type.Basic ?: return target
        val selected = target.type as? Type.Basic ?: return target
        return copy(type = selected.copy(filterKey = original.filterKey))
    }

    @Serializable
    sealed class Type(
        @StringRes override val title: Int,
        @StringRes override val subtitle: Int
    ) : Screen.Mode {

        override val icon: ImageVector
            get() = when (this) {
                is Masking -> Icons.Outlined.Texture
                is Basic -> Icons.Outlined.AutoFixHigh
            }

        @Serializable
        data class Masking(
            val uri: Uri? = null
        ) : Type(
            title = R.string.mask_filter,
            subtitle = R.string.mask_filter_sub
        )

        @Serializable
        data class Basic(
            val uris: List<Uri>? = null,
            val filterKey: String? = null
        ) : Type(
            title = R.string.full_filter,
            subtitle = R.string.full_filter_sub
        )

        companion object {
            val entries by lazy {
                listOf(
                    Basic(),
                    Masking()
                )
            }
        }
    }
}