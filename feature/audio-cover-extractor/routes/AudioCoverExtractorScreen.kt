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

package com.t8rin.imagetoolbox.feature.audio_cover_extractor.ui

import com.t8rin.imagetoolbox.core.domain.model.ExtraDataType
import com.t8rin.imagetoolbox.core.resources.Icons
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.core.resources.icons.Album
import com.t8rin.imagetoolbox.core.ui.utils.navigation.Group
import com.t8rin.imagetoolbox.core.ui.utils.navigation.Screen
import com.t8rin.imagetoolbox.core.ui.utils.navigation.ScreenInput
import com.t8rin.imagetoolbox.core.ui.utils.navigation.Uri
import kotlinx.serialization.Serializable

@Serializable
data class AudioCoverExtractorScreen(
    val uris: List<Uri>? = null
) : Screen.Tool(
    id = 39,
    title = R.string.audio_cover_extractor,
    subtitle = R.string.audio_cover_extractor_sub
) {
    override val group get() = Group.Tools
    override val order get() = 18
    override val simpleName get() = "Audio_Cover_Extractor"
    override val icon get() = Icons.Outlined.Album
    override val twoToneIcon get() = Icons.TwoTone.Album
    override val searchKeywordsRes get() = listOf(R.string.search_keywords_audio_cover_extractor)

    override fun ScreenInput.addScreens() {
        if (extraDataType == ExtraDataType.Audio) {
            primary.add(1, AudioCoverExtractorScreen(uris))
        }
    }
}