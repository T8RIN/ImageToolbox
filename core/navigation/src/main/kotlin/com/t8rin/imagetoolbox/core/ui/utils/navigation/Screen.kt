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

package com.t8rin.imagetoolbox.core.ui.utils.navigation

import androidx.annotation.StringRes
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.Stable
import androidx.compose.ui.graphics.vector.ImageVector
import kotlinx.serialization.Serializable

@Serializable
@Stable
@Immutable
sealed class Screen(
    open val id: Int,
    @StringRes val title: Int,
    @StringRes val subtitle: Int
) {

    interface Mode {
        val title: Int
        val subtitle: Int
        val icon: ImageVector
    }

    abstract val simpleName: String

    open val type: Mode? get() = null
    open val icon: ImageVector? get() = null
    open val twoToneIcon: ImageVector? get() = null
    open val isBetaFeature: Boolean get() = false
    open val canExpandSettings: Boolean get() = id >= 0
    open val isStackRoot: Boolean get() = false
    open val replaceOnNavigate: Boolean get() = group?.replaceOnNavigate == true

    open val isAvailable: Boolean get() = true
    open val acceptsImages: Boolean get() = false
    open val group: Group? get() = null
    open val order: Int get() = Int.MAX_VALUE
    open val searchKeywordsRes: List<Int> get() = emptyList()

    open fun ScreenInput.addScreens() = Unit

    open fun withSelection(target: Screen): Screen = target

    /**
     * Declare a serializable data class with default arguments or a data object in the feature's routes/ directory.
     * Use the image.toolbox.shared.feature plugin when another feature needs the route type.
     * KSP uses the matching [ScreenComponent] to register the route, factory and serializer.
     * Keep [id] unique for shortcuts and [simpleName] stable for the assistant.
     * For the image picker, override [acceptsImages] and declare `uri: Uri?` or `uris: List<Uri>?`.
     */
    @Serializable
    abstract class Tool : Screen {
        abstract override val group: Group

        constructor(
            id: Int,
            @StringRes title: Int,
            @StringRes subtitle: Int
        ) : super(id, title, subtitle)
    }

    @Serializable
    abstract class Page : Screen {
        constructor(
            id: Int,
            @StringRes title: Int,
            @StringRes subtitle: Int
        ) : super(id, title, subtitle)
    }

    companion object {
        val entries: List<Screen> get() = screenRegistry.entries
        val typedEntries: List<ScreenGroup> get() = screenRegistry.typedEntries
        val FEATURES_COUNT: Int get() = screenRegistry.featuresCount

        fun inGroup(group: Group): List<Screen> = screenRegistry.inGroup(group)
    }
}

data class ScreenGroup(
    val entries: List<Screen>,
    @StringRes val title: Int,
    val selectedIcon: ImageVector,
    val baseIcon: ImageVector
) {
    fun icon(isSelected: Boolean) = if (isSelected) selectedIcon else baseIcon
}