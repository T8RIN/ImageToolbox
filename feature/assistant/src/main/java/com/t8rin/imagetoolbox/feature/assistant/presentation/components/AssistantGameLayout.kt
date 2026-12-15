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
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.unit.dp
import com.t8rin.imagetoolbox.core.games.domain.model.ArcadeGame
import com.t8rin.imagetoolbox.core.games.presentation.ArcadeGameContent

@Composable
internal fun AssistantGameLayout(
    modifier: Modifier,
    game: ArcadeGame?,
    gameVisible: Boolean,
    isPaused: Boolean,
    isLandscape: Boolean,
    keyboardVisible: Boolean,
    content: @Composable (Modifier) -> Unit
) {
    val gameState = rememberSaveableStateHolder()
    LaunchedEffect(gameVisible) {
        if (!gameVisible) gameState.removeState("game")
    }

    BoxWithConstraints(
        modifier = modifier.clipToBounds()
    ) {
        val hasRoom = if (isLandscape) maxHeight >= 204.dp else maxHeight >= 440.dp
        val displayGame = game != null && gameVisible && (!keyboardVisible || hasRoom)
        val gameWidth = if (isLandscape) minOf(420.dp, maxWidth / 2) else maxWidth
        val gameHeight = if (isLandscape) {
            maxHeight.coerceAtLeast(204.dp)
        } else {
            (maxHeight / 2).coerceIn(204.dp, 304.dp)
        }
        val endPadding by animateDpAsState(
            targetValue = if (displayGame && isLandscape) gameWidth else 0.dp,
            animationSpec = tween(220)
        )
        val bottomPadding by animateDpAsState(
            targetValue = if (displayGame && !isLandscape) gameHeight else 0.dp,
            animationSpec = tween(220)
        )
        content(
            Modifier
                .fillMaxSize()
                .padding(end = endPadding, bottom = bottomPadding)
        )
        AnimatedVisibility(
            visible = displayGame,
            modifier = Modifier.align(
                if (isLandscape) Alignment.CenterEnd else Alignment.BottomCenter
            ),
            enter = fadeIn(tween(220)) + if (isLandscape) {
                slideInHorizontally(tween(220)) { it / 12 }
            } else {
                slideInVertically(tween(220)) { it / 12 }
            },
            exit = fadeOut(tween(120))
        ) {
            Box(
                modifier = Modifier
                    .width(gameWidth)
                    .padding(12.dp),
                contentAlignment = Alignment.Center
            ) {
                gameState.SaveableStateProvider("game") {
                    ArcadeGameContent(
                        game = game ?: return@SaveableStateProvider,
                        modifier = Modifier.widthIn(max = 420.dp),
                        height = gameHeight - 24.dp,
                        isPaused = !displayGame || isPaused
                    )
                }
            }
        }
    }
}