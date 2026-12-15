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

package com.t8rin.imagetoolbox.feature.assistant.presentation.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.interaction.DragInteraction
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.gigamole.composefadingedges.FadingEdgesGravity
import com.t8rin.imagetoolbox.core.resources.Icons
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.core.resources.icons.KeyboardArrowDown
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.EnhancedFloatingActionButton
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.EnhancedFloatingActionButtonType
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.EnhancedLoadingIndicator
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.enhancedFlingBehavior
import com.t8rin.imagetoolbox.core.ui.widget.modifier.fadingEdges
import com.t8rin.imagetoolbox.feature.assistant.presentation.screenLogic.AssistantComponent
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.filterNot
import kotlinx.coroutines.launch

@Composable
internal fun AssistantConversation(
    component: AssistantComponent,
    modifier: Modifier,
    modelReady: Boolean,
    showSetup: Boolean,
    onShowModels: () -> Unit,
    followLatest: Boolean,
    onFollowLatestChange: (Boolean) -> Unit
) {
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val busy = component.isGenerating
    val latestId = component.messages.lastOrNull()?.id
    val loading = component.isLoading
    val latestButtonHeight = with(LocalDensity.current) { 72.dp.roundToPx() }
    val showLatest by remember(listState, latestButtonHeight) {
        derivedStateOf {
            listState.canScrollForward && listState.layoutInfo.viewportSize.height >= latestButtonHeight
        }
    }

    LaunchedEffect(listState) {
        listState.interactionSource.interactions.collect {
            if (it is DragInteraction.Start) onFollowLatestChange(false)
        }
    }

    LaunchedEffect(listState) {
        snapshotFlow { listState.isScrollInProgress }
            .drop(1)
            .filterNot { it }
            .collect { onFollowLatestChange(!listState.canScrollForward) }
    }

    val viewportHeight by remember {
        derivedStateOf { listState.layoutInfo.viewportSize.height }
    }

    LaunchedEffect(component.messages, component.error, viewportHeight, followLatest) {
        if (followLatest && !listState.isScrollInProgress && component.messages.isNotEmpty()) {
            listState.scrollToItem(component.messages.size)
        }
    }

    Box(modifier) {
        if (loading && component.messages.isEmpty()) {
            EnhancedLoadingIndicator(
                Modifier
                    .align(Alignment.Center)
                    .sizeIn(maxWidth = 76.dp, maxHeight = 76.dp)
            )
        } else if (component.messages.isEmpty()) {
            AssistantPlaceholder(
                enabled = component.enabled,
                modelReady = modelReady,
                showSetup = showSetup,
                onShowModels = onShowModels,
                onDisable = component::disable,
                modifier = Modifier.align(Alignment.Center)
            )
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .fadingEdges(
                        scrollableState = listState,
                        isVertical = true,
                        gravity = FadingEdgesGravity.End
                    ),
                state = listState,
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                flingBehavior = enhancedFlingBehavior()
            ) {
                items(
                    items = component.messages,
                    key = { it.id },
                    contentType = { "message" }
                ) { message ->
                    AssistantMessageContent(
                        message = message,
                        component = component,
                        isGenerating = busy && message.id == latestId,
                        canRegenerate = component.enabled && !loading && !busy &&
                                message.id == latestId
                    )
                }
                item(key = "status", contentType = "status") {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        component.error?.let { error ->
                            Text(error, color = MaterialTheme.colorScheme.error)
                        }
                        if (!component.enabled) {
                            Text(stringResource(R.string.assistant_enabled_required))
                        }
                    }
                }
            }
        }
        if (component.messages.isEmpty()) {
            component.error?.let { error ->
                Text(
                    text = error,
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(16.dp)
                )
            }
        }
        AnimatedVisibility(
            visible = component.messages.isNotEmpty() && showLatest,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(12.dp)
        ) {
            EnhancedFloatingActionButton(
                onClick = {
                    scope.launch {
                        listState.animateScrollToItem(component.messages.size)
                        onFollowLatestChange(true)
                    }
                },
                type = EnhancedFloatingActionButtonType.Small,
                containerColor = MaterialTheme.colorScheme.tertiaryContainer
            ) {
                Icon(
                    imageVector = Icons.Rounded.KeyboardArrowDown,
                    contentDescription = stringResource(R.string.assistant_latest_message)
                )
            }
        }
        if (loading && component.messages.isNotEmpty()) {
            LinearProgressIndicator(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.TopCenter)
            )
        }
    }
}