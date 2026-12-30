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

package com.t8rin.imagetoolbox.feature.svg_tools.presentation

import com.t8rin.imagetoolbox.core.resources.Icons
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.core.resources.icons.Bolt
import com.t8rin.imagetoolbox.core.resources.icons.RebaseEdit
import com.t8rin.imagetoolbox.core.resources.icons.Svg
import com.t8rin.imagetoolbox.core.resources.icons.VectorPolyline
import com.t8rin.imagetoolbox.core.ui.utils.navigation.Group
import com.t8rin.imagetoolbox.core.ui.utils.navigation.Screen
import com.t8rin.imagetoolbox.core.ui.utils.navigation.ScreenInput
import com.t8rin.imagetoolbox.core.ui.utils.navigation.Uri
import com.t8rin.imagetoolbox.core.ui.utils.navigation.withInput
import kotlinx.serialization.Serializable
import android.net.Uri as AndroidUri

@Serializable
data object SvgToolsScreen : Screen.Tool(
    id = 91,
    title = R.string.svg_tools,
    subtitle = R.string.svg_tools_sub
) {
    override val group get() = Group.Tools
    override val order get() = 11
    override val simpleName get() = "SVG_Tools"
    override val icon get() = Icons.Outlined.Svg
    override val twoToneIcon get() = Icons.Outlined.Svg
    override val searchKeywordsRes get() = listOf(R.string.search_keywords_svg_tools)

    override fun ScreenInput.addScreens() {
        singleImage?.add(39, ImagesToSvg(uris))
        multipleImages?.add(27, ImagesToSvg(uris))

        files?.apply {
            if (firstExtension == "svg" && extensions.all { it == "svg" }) {
                addAll(2, options(uris))
            }
        }
    }

    val options: List<Screen> get() = Screen.inGroup(Group.Svg)

    fun options(uris: List<AndroidUri>?): List<Screen> {
        if (uris == null) return options

        return options.mapNotNull { screen ->
            when (screen) {
                is ImagesToSvg -> null
                is Editor -> uris.singleOrNull()?.let(::Editor)
                else -> screen.withInput(uris)
            }
        }
    }

    @Serializable
    data class ImagesToSvg(
        val uris: List<Uri>? = null
    ) : Screen.Tool(
        id = 24,
        title = R.string.images_to_svg,
        subtitle = R.string.images_to_svg_sub
    ) {
        override val group get() = Group.Svg
        override val order get() = 1
        override val simpleName get() = "Svg"
        override val icon get() = Icons.Outlined.VectorPolyline
        override val twoToneIcon get() = Icons.TwoTone.VectorPolyline
        override val searchKeywordsRes get() = listOf(R.string.search_keywords_svg_maker)
    }

    @Serializable
    data class Editor(
        val uri: Uri? = null
    ) : Screen.Tool(
        id = 89,
        title = R.string.svg_editor,
        subtitle = R.string.svg_editor_sub
    ) {
        override val group get() = Group.Svg
        override val order get() = 2
        override val simpleName get() = "SVG_Editor"
        override val icon get() = Icons.Outlined.RebaseEdit
        override val twoToneIcon get() = Icons.TwoTone.RebaseEdit
        override val searchKeywordsRes get() = listOf(R.string.search_keywords_svg_editor)
    }

    @Serializable
    data class Optimizer(
        val uris: List<Uri>? = null
    ) : Screen.Tool(
        id = 92,
        title = R.string.svg_optimizer,
        subtitle = R.string.svg_optimizer_sub
    ) {
        override val group get() = Group.Svg
        override val order get() = 3
        override val simpleName get() = "SVG_Optimizer"
        override val icon get() = Icons.Outlined.Bolt
        override val twoToneIcon get() = Icons.TwoTone.Bolt
        override val searchKeywordsRes get() = listOf(R.string.search_keywords_svg_optimizer)
    }
}