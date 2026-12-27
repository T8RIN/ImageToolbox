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

package com.t8rin.imagetoolbox.feature.video_tools.presentation.common.preview

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.unit.dp
import com.t8rin.imagetoolbox.core.resources.Icons
import com.t8rin.imagetoolbox.core.resources.icons.AddCircle
import com.t8rin.imagetoolbox.core.resources.icons.Delete
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.EnhancedIconButton
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.enhancedFlingBehavior
import com.t8rin.imagetoolbox.core.ui.widget.modifier.ShapeDefaults
import com.t8rin.imagetoolbox.core.ui.widget.modifier.animateContentSizeNoClip
import com.t8rin.imagetoolbox.core.ui.widget.modifier.fadingEdges
import com.t8rin.imagetoolbox.core.ui.widget.preferences.PreferenceItem
import com.t8rin.imagetoolbox.core.ui.widget.preferences.PreferenceItemOverload
import com.t8rin.imagetoolbox.core.ui.widget.text.AutoSizeText

@Composable
internal fun <T : Any> VideoMarkers(
    title: String,
    icon: ImageVector,
    markers: List<T>,
    enabled: Boolean,
    label: (T) -> String,
    selected: (T) -> Boolean,
    onAdd: () -> Unit,
    onSelect: (T) -> Unit,
    onRemove: (T) -> Unit
) {
    Column(
        modifier = Modifier.animateContentSizeNoClip(),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        PreferenceItem(
            onClick = onAdd,
            enabled = enabled,
            title = title,
            startIcon = icon,
            endIcon = Icons.Outlined.AddCircle,
            modifier = Modifier.fillMaxWidth(),
            shape = ShapeDefaults.byIndex(0, markers.size + 1)
        )
        if (markers.isNotEmpty()) {
            val state = rememberLazyListState()
            LazyColumn(
                state = state,
                modifier = Modifier
                    .heightIn(max = LocalWindowInfo.current.containerDpSize.height * 0.4f)
                    .fadingEdges(
                        scrollableState = state,
                        isVertical = true
                    ),
                verticalArrangement = Arrangement.spacedBy(4.dp),
                flingBehavior = enhancedFlingBehavior()
            ) {
                itemsIndexed(
                    items = markers,
                    key = { _, point -> label(point) }
                ) { index, point ->
                    val color by animateColorAsState(
                        if (selected(point)) MaterialTheme.colorScheme.secondaryContainer
                        else MaterialTheme.colorScheme.surfaceContainer
                    )
                    PreferenceItemOverload(
                        onClick = { onSelect(point) },
                        title = label(point),
                        startIcon = {
                            AutoSizeText(
                                text = "${index + 1}",
                                style = MaterialTheme.typography.labelLarge,
                                modifier = Modifier
                                    .size(24.dp)
                                    .wrapContentSize()
                            )
                        },
                        endIcon = {
                            EnhancedIconButton(
                                onClick = { onRemove(point) },
                                containerColor = MaterialTheme.colorScheme.errorContainer.copy(0.4f),
                                contentColor = MaterialTheme.colorScheme.onErrorContainer
                            ) {
                                Icon(Icons.Outlined.Delete, null, Modifier.size(20.dp))
                            }
                        },
                        shape = ShapeDefaults.byIndex(index + 1, markers.size + 1),
                        containerColor = color,
                        modifier = Modifier
                            .fillMaxWidth()
                            .animateItem(),
                        resultModifier = Modifier.padding(
                            start = 16.dp,
                            end = 8.dp,
                            top = 4.dp,
                            bottom = 4.dp
                        )
                    )
                }
            }
        }
    }
}