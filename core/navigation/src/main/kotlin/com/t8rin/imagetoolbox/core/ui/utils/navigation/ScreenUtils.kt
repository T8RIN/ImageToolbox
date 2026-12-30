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

import com.t8rin.imagetoolbox.core.resources.Icons
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.core.resources.icons.FileImage
import com.t8rin.imagetoolbox.core.resources.icons.MiniEditLarge
import com.t8rin.imagetoolbox.core.resources.icons.ServiceToolbox
import com.t8rin.imagetoolbox.core.resources.icons.WandShine
import android.net.Uri as AndroidUri

fun Screen.withInput(uris: List<AndroidUri>): Screen? = screenRegistry.withInput(this, uris)

internal fun ScreenRegistry.toScreenGroups(): List<ScreenGroup> =
    listOf(
        ScreenGroup(
            entries = inGroup(Group.Edit),
            title = R.string.edit,
            selectedIcon = Icons.Rounded.MiniEditLarge,
            baseIcon = Icons.Outlined.MiniEditLarge
        ),
        ScreenGroup(
            entries = inGroup(Group.Create),
            title = R.string.create,
            selectedIcon = Icons.Rounded.WandShine,
            baseIcon = Icons.Outlined.WandShine
        ),
        ScreenGroup(
            entries = inGroup(Group.Image),
            title = R.string.image,
            selectedIcon = Icons.Rounded.FileImage,
            baseIcon = Icons.Outlined.FileImage
        ),
        ScreenGroup(
            entries = inGroup(Group.Tools),
            title = R.string.tools,
            selectedIcon = Icons.Rounded.ServiceToolbox,
            baseIcon = Icons.Outlined.ServiceToolbox
        )
    )