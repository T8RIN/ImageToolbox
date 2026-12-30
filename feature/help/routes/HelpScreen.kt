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

package com.t8rin.imagetoolbox.feature.help.presentation

import com.t8rin.imagetoolbox.core.ui.utils.navigation.Screen
import kotlinx.serialization.Serializable

@Serializable
data class HelpScreen(
    val categoryName: String? = null,
    val tipId: String? = null,
    val showButtonHint: Boolean = false
) : Screen.Page(
    id = -7,
    title = 0,
    subtitle = 0
) {
    override val simpleName get() = "Help_Tips"
}