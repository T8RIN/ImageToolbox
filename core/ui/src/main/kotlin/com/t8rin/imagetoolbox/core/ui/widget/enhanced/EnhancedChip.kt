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

package com.t8rin.imagetoolbox.core.ui.widget.enhanced

import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.contentColorFor
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.t8rin.imagetoolbox.core.resources.utils.animation.animateColorAsState
import com.t8rin.imagetoolbox.core.resources.utils.compositeOverSafe
import com.t8rin.imagetoolbox.core.ui.theme.outlineVariant
import com.t8rin.imagetoolbox.core.ui.utils.provider.LocalContainerShape
import com.t8rin.imagetoolbox.core.ui.widget.modifier.ShapeDefaults
import com.t8rin.imagetoolbox.core.ui.widget.modifier.container
import com.t8rin.imagetoolbox.core.ui.widget.modifier.selectableContainerColor
import com.t8rin.imagetoolbox.core.ui.widget.modifier.shapeByInteraction

@Composable
fun EnhancedChip(
    selected: Boolean,
    onClick: (() -> Unit)?,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(6.dp),
    selectedColor: Color,
    selectedContentColor: Color = MaterialTheme.colorScheme.contentColorFor(selectedColor),
    unselectedColor: Color = MaterialTheme.colorScheme.surfaceContainerHigh,
    unselectedContentColor: Color = MaterialTheme.colorScheme.onSurface,
    shape: Shape = ShapeDefaults.small,
    pressedShape: Shape = ShapeDefaults.extraSmall,
    interactionSource: MutableInteractionSource? = null,
    defaultMinSize: Dp = 36.dp,
    onLongClick: (() -> Unit)? = null,
    useAppBackground: Boolean = false,
    label: @Composable () -> Unit
) {
    val scrollAnchor = if (onClick != null) rememberScrollAnchor() else null
    val color = selectableContainerColor(
        selected = selected,
        selectedColor = selectedColor,
        unselectedColor = unselectedColor,
        useAppBackground = useAppBackground
    )
    val contentColor by animateColorAsState(
        if (selected) selectedContentColor
        else unselectedContentColor
    )

    val realInteractionSource = interactionSource ?: remember { MutableInteractionSource() }
    val resultShape = shapeByInteraction(
        shape = shape,
        pressedShape = pressedShape,
        interactionSource = realInteractionSource
    )

    CompositionLocalProvider(
        LocalTextStyle provides MaterialTheme.typography.labelLarge.copy(
            fontWeight = FontWeight.SemiBold,
            color = contentColor
        ),
        LocalContentColor provides contentColor,
        LocalContainerShape provides null
    ) {
        Box(
            modifier = modifier
                .scrollAnchor(scrollAnchor)
                .defaultMinSize(defaultMinSize, defaultMinSize)
                .container(
                    color = color,
                    resultPadding = 0.dp,
                    borderColor = if (!selected) MaterialTheme.colorScheme.outlineVariant()
                    else selectedColor
                        .copy(alpha = 0.9f)
                        .compositeOverSafe(Color.Black),
                    shape = resultShape,
                    autoShadowElevation = 0.5.dp,
                    useAppBackground = useAppBackground
                )
                .then(
                    onClick?.let { action ->
                        val anchoredOnClick = {
                            scrollAnchor?.activate()
                            action()
                        }
                        if (onLongClick == null) {
                            Modifier.hapticsClickable(
                                indication = LocalIndication.current,
                                interactionSource = realInteractionSource,
                                onClick = anchoredOnClick
                            )
                        } else {
                            Modifier.hapticsCombinedClickable(
                                indication = LocalIndication.current,
                                interactionSource = realInteractionSource,
                                onClick = anchoredOnClick,
                                onLongClick = onLongClick
                            )
                        }
                    } ?: Modifier
                ),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier.padding(contentPadding),
                contentAlignment = Alignment.Center
            ) {
                label()
            }
        }
    }
}