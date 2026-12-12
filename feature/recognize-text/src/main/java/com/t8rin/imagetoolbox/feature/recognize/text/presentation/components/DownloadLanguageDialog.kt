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

package com.t8rin.imagetoolbox.feature.recognize.text.presentation.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.t8rin.imagetoolbox.core.domain.remote.DownloadProgress
import com.t8rin.imagetoolbox.core.domain.utils.humanFileSize
import com.t8rin.imagetoolbox.core.resources.Icons
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.core.resources.icons.Download
import com.t8rin.imagetoolbox.core.ui.utils.helper.AppToastHost
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.BasicEnhancedAlertDialog
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.EnhancedAlertDialog
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.EnhancedButton
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.EnhancedLoadingIndicator
import com.t8rin.imagetoolbox.core.ui.widget.text.AutoSizeText
import com.t8rin.imagetoolbox.core.utils.isNetworkAvailable

@Composable
internal fun DownloadLanguageDialog(
    visible: Boolean,
    canCancelDownload: Boolean,
    title: Int,
    description: String,
    onDownloadRequest: ((DownloadProgress) -> Unit) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    var downloadStarted by rememberSaveable(visible) { mutableStateOf(false) }
    var progress by rememberSaveable { mutableFloatStateOf(0f) }
    var dataRemaining by rememberSaveable { mutableStateOf("") }

    EnhancedAlertDialog(
        visible = visible && !downloadStarted,
        icon = {
            Icon(
                imageVector = Icons.Rounded.Download,
                contentDescription = null
            )
        },
        title = { Text(stringResource(id = title)) },
        text = { Text(description) },
        onDismissRequest = {},
        confirmButton = {
            EnhancedButton(
                onClick = {
                    if (!visible || downloadStarted) return@EnhancedButton
                    if (context.isNetworkAvailable()) {
                        progress = 0f
                        dataRemaining = ""
                        downloadStarted = true
                        onDownloadRequest { (percent, size) ->
                            progress = percent
                            dataRemaining = humanFileSize(size)
                        }
                    } else {
                        onDismiss()
                        AppToastHost.showNoConnection()
                    }
                }
            ) {
                Text(stringResource(R.string.download))
            }
        },
        dismissButton = {
            EnhancedButton(
                containerColor = MaterialTheme.colorScheme.secondaryContainer,
                onClick = { if (visible && !downloadStarted) onDismiss() }
            ) {
                Text(stringResource(R.string.close))
            }
        }
    )

    BasicEnhancedAlertDialog(
        onDismissRequest = { if (visible && canCancelDownload) onDismiss() },
        dismissOnClickOutside = false,
        visible = visible && downloadStarted,
        modifier = Modifier.fillMaxSize()
    ) {
        Column(
            modifier = Modifier.align(Alignment.Center),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(Modifier.size(108.dp)) {
                EnhancedLoadingIndicator(
                    progress = progress,
                    loaderSize = 64.dp
                ) {
                    AutoSizeText(
                        text = dataRemaining,
                        maxLines = 1,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.width(it * 0.8f),
                        textAlign = TextAlign.Center,
                        style = LocalTextStyle.current.copy(
                            fontSize = 12.sp,
                            lineHeight = 12.sp
                        )
                    )
                }
            }
            if (canCancelDownload) {
                EnhancedButton(onClick = onDismiss) {
                    Text(stringResource(R.string.cancel))
                }
            }
        }
    }
}
