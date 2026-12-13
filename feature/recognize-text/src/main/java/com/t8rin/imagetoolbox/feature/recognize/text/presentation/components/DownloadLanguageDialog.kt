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

import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.t8rin.imagetoolbox.core.domain.remote.DownloadProgress
import com.t8rin.imagetoolbox.core.resources.Icons
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.core.resources.icons.Download
import com.t8rin.imagetoolbox.core.ui.utils.helper.AppToastHost
import com.t8rin.imagetoolbox.core.ui.utils.helper.ImageUtils.rememberHumanFileSize
import com.t8rin.imagetoolbox.core.ui.widget.dialogs.LoadingDialog
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.EnhancedAlertDialog
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.EnhancedButton
import com.t8rin.imagetoolbox.core.ui.widget.text.AutoSizeText
import com.t8rin.imagetoolbox.core.utils.isNetworkAvailable

@Composable
internal fun DownloadLanguageDialog(
    visible: Boolean,
    progress: DownloadProgress?,
    title: Int,
    description: String,
    onDownloadRequest: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current

    EnhancedAlertDialog(
        visible = visible && progress == null,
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
                    if (context.isNetworkAvailable()) {
                        onDownloadRequest()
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
                onClick = onDismiss
            ) {
                Text(stringResource(R.string.close))
            }
        }
    )

    LoadingDialog(
        visible = visible && progress != null,
        progress = { progress?.currentPercent ?: 0f },
        onCancelLoading = onDismiss,
        isForSaving = false,
        loaderSize = 64.dp,
        switchToIndicator = progress == null || progress.currentTotalSize <= 0L
    ) {
        AutoSizeText(
            text = rememberHumanFileSize(progress?.currentTotalSize ?: 0L),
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