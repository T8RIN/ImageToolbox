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

package com.t8rin.imagetoolbox.core.ui.widget.other

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.t8rin.imagetoolbox.core.domain.model.ModelSource
import com.t8rin.imagetoolbox.core.resources.Icons
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.core.resources.icons.License
import com.t8rin.imagetoolbox.core.resources.icons.Link
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.EnhancedAlertDialog
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.EnhancedButton
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.enhancedVerticalScroll
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.hapticsClickable
import com.t8rin.imagetoolbox.core.ui.widget.modifier.ShapeDefaults
import com.t8rin.imagetoolbox.core.ui.widget.modifier.container
import com.t8rin.imagetoolbox.core.ui.widget.modifier.fadingEdges

@Composable
fun ModelSourceActions(
    shape: Shape,
    url: String,
    source: ModelSource?,
    onDismiss: () -> Unit
) {
    val uriHandler = LocalUriHandler.current
    var showLicense by rememberSaveable { mutableStateOf(false) }

    Row(
        modifier = Modifier
            .fillMaxSize()
            .clip(shape),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Icon(
            imageVector = Icons.Rounded.Link,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onTertiaryContainer,
            modifier = Modifier
                .fillMaxHeight()
                .then(if (source == null) Modifier.fillMaxSize() else Modifier.width(58.dp))
                .container(
                    color = MaterialTheme.colorScheme.tertiaryContainer.copy(0.5f),
                    shape = ShapeDefaults.center,
                    autoShadowElevation = 0.dp,
                    resultPadding = 0.dp
                )
                .hapticsClickable {
                    onDismiss()
                    uriHandler.openUri(url)
                }
                .wrapContentSize(Alignment.CenterStart)
                .padding(start = if (source == null) 24.dp else 17.dp)
        )
        if (source != null) {
            Icon(
                imageVector = Icons.Outlined.License,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSecondaryContainer,
                modifier = Modifier
                    .fillMaxSize()
                    .container(
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        shape = ShapeDefaults.center,
                        autoShadowElevation = 0.dp,
                        resultPadding = 0.dp
                    )
                    .hapticsClickable {
                        onDismiss()
                        showLicense = true
                    }
                    .wrapContentSize(Alignment.CenterStart)
                    .padding(start = 17.dp)
            )
        }
    }

    if (source != null) {
        EnhancedAlertDialog(
            visible = showLicense,
            onDismissRequest = { showLicense = false },
            title = { Text(source.license.title) },
            icon = { Icon(Icons.Outlined.License, null) },
            text = {
                val scrollState = rememberScrollState()
                Text(
                    text = stringResource(source.license.description),
                    modifier = Modifier
                        .fadingEdges(
                            scrollableState = scrollState,
                            isVertical = true
                        )
                        .enhancedVerticalScroll(scrollState)
                )
            },
            confirmButton = {
                EnhancedButton(
                    onClick = { showLicense = false }
                ) {
                    Text(stringResource(R.string.close))
                }
            },
            dismissButton = {
                EnhancedButton(
                    containerColor = MaterialTheme.colorScheme.secondaryContainer,
                    onClick = { uriHandler.openUri(source.url) }
                ) {
                    Text(stringResource(R.string.model_source))
                }
            }
        )
    }
}