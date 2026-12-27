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

package com.t8rin.imagetoolbox.feature.video_tools.presentation.contact_sheet.components

import android.graphics.Bitmap
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import com.t8rin.imagetoolbox.core.domain.utils.runSuspendCatching
import com.t8rin.imagetoolbox.core.ui.utils.helper.AppToastHost
import com.t8rin.imagetoolbox.core.ui.utils.provider.LocalScreenSize
import com.t8rin.imagetoolbox.feature.video_tools.presentation.contact_sheet.screenLogic.ContactSheetVideoToolComponent
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.conflate

@Composable
internal fun rememberContactSheet(
    component: ContactSheetVideoToolComponent
): Bitmap? {
    val uri = component.selectedUri ?: return null
    val info = component.info ?: return null
    val params = component.params
    val screen = LocalScreenSize.current
    val size = minOf(screen.widthPx, screen.heightPx)
    var preview by remember(uri) { mutableStateOf<Bitmap?>(null) }

    LaunchedEffect(uri, info, size, params.range, params.columns, params.rows) {
        delay(150)
        runSuspendCatching {
            val frames =
                component.videoManager.contactSheetFrames(
                    uri = uri.toString(),
                    info = info,
                    params = params,
                    size = size
                )
            snapshotFlow { component.params }.conflate().collect {
                preview = component.videoManager.contactSheet(
                    info = info,
                    params = it,
                    frames = frames,
                    size = size
                )
            }
        }.onFailure {
            preview = null
            AppToastHost.showFailureToast(it)
        }
    }
    return preview
}