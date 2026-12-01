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

package com.t8rin.imagetoolbox.collage_maker.presentation.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.interaction.DragInteraction
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.lazy.staggeredgrid.LazyHorizontalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.lazy.staggeredgrid.items
import androidx.compose.foundation.lazy.staggeredgrid.rememberLazyStaggeredGridState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.t8rin.collages.components.preview.CollageTransitionPreview
import com.t8rin.collages.model.CollageTransition
import com.t8rin.imagetoolbox.core.resources.Icons
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.core.resources.icons.Gradient
import com.t8rin.imagetoolbox.core.resources.icons.Straighten
import com.t8rin.imagetoolbox.core.resources.packedStringResource
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.EnhancedChip
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.EnhancedSliderItem
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.enhancedFlingBehavior
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.scrollAnchor
import com.t8rin.imagetoolbox.core.ui.widget.modifier.ShapeDefaults
import com.t8rin.imagetoolbox.core.ui.widget.modifier.container
import com.t8rin.imagetoolbox.core.ui.widget.modifier.fadingEdges
import com.t8rin.imagetoolbox.core.ui.widget.text.TitleItem
import kotlinx.coroutines.flow.first
import kotlin.math.roundToInt

@Composable
internal fun CollageTransitionSelector(
    transition: CollageTransition,
    width: () -> Float,
    onTransitionChange: (CollageTransition) -> Unit,
    onWidthChange: (Float) -> Unit,
    onWidthChangeFinished: () -> Unit,
    grouped: Boolean = false
) {
    val hasTransition = transition != CollageTransition.None
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .scrollAnchor()
                .container(
                    shape = when {
                        grouped && hasTransition -> ShapeDefaults.center
                        grouped -> ShapeDefaults.bottom
                        hasTransition -> ShapeDefaults.top
                        else -> ShapeDefaults.extraLarge
                    },
                    resultPadding = 0.dp
                )
        ) {
            var expanded by rememberSaveable { mutableStateOf(false) }
            val state = rememberLazyStaggeredGridState()
            var collapsedPosition by rememberSaveable { mutableStateOf<Pair<Int, Int>?>(null) }
            LaunchedEffect(state) {
                state.interactionSource.interactions.collect {
                    if (it is DragInteraction.Start) collapsedPosition = null
                }
            }
            TitleItem(
                text = stringResource(R.string.transition),
                icon = Icons.Outlined.Gradient,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, top = 8.dp, end = 8.dp),
                endContent = {
                    CollageExpandButton(expanded) {
                        val position =
                            state.firstVisibleItemIndex to state.firstVisibleItemScrollOffset
                        if (!expanded) {
                            collapsedPosition = position
                        } else if (collapsedPosition == null) {
                            collapsedPosition = if (state.canScrollForward) position
                            else CollageTransition.entries.lastIndex to 0
                        }
                        expanded = !expanded
                    }
                }
            )
            val rows = if (expanded) 3 else 1
            val labelHeight =
                with(LocalDensity.current) { MaterialTheme.typography.labelSmall.lineHeight.toDp() }
            val rowHeight = 48.dp + 4.dp + labelHeight + 12.dp
            val height by animateDpAsState(rowHeight * rows + 6.dp * (rows - 1) + 20.dp)
            LaunchedEffect(expanded) {
                if (expanded) return@LaunchedEffect
                val (index, offset) = collapsedPosition ?: return@LaunchedEffect
                // Restoring before the single row is measured uses the old three-lane indices.
                snapshotFlow { state.layoutInfo.visibleItemsInfo }.first { items ->
                    items.isNotEmpty() && items.all { it.lane == 0 }
                }
                state.animateScrollToItem(index, offset)
                collapsedPosition = null
            }
            var lastTransition by rememberSaveable { mutableStateOf<CollageTransition?>(null) }
            LaunchedEffect(transition) {
                if (lastTransition == transition) return@LaunchedEffect
                lastTransition = transition
                collapsedPosition = if (expanded) transition.ordinal to 0 else null
                val visible =
                    snapshotFlow { state.layoutInfo.visibleItemsInfo }.first { it.isNotEmpty() }
                if (visible.none { it.index == transition.ordinal }) {
                    state.scrollToItem(transition.ordinal)
                }
            }
            LazyHorizontalStaggeredGrid(
                state = state,
                rows = StaggeredGridCells.Adaptive(rowHeight - 1.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(height)
                    .fadingEdges(state, isVertical = false, spanCount = rows),
                verticalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterVertically),
                horizontalItemSpacing = 6.dp,
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                flingBehavior = enhancedFlingBehavior()
            ) {
                items(CollageTransition.entries, key = { it.name }) { item ->
                    TransitionChip(
                        transition = item,
                        selected = item == transition,
                        onClick = { onTransitionChange(item) },
                        modifier = Modifier.animateItem()
                    )
                }
            }
        }
        AnimatedVisibility(hasTransition) {
            val currentWidth by remember(width) { derivedStateOf(width) }
            DisposableEffect(onWidthChangeFinished) { onDispose(onWidthChangeFinished) }
            EnhancedSliderItem(
                value = currentWidth,
                title = stringResource(R.string.collage_transition_width),
                icon = Icons.Outlined.Straighten,
                valueRange = 1f..100f,
                isAnimated = false,
                valueSuffix = "%",
                internalStateTransformation = { it.roundToInt() },
                onValueChange = { onWidthChange(it.roundToInt().toFloat()) },
                onValueChangeFinished = { onWidthChangeFinished() },
                modifier = Modifier.fillMaxWidth(),
                shape = ShapeDefaults.bottom
            )
        }
    }
}

@Composable
private fun TransitionChip(
    transition: CollageTransition,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    EnhancedChip(
        modifier = modifier
            .wrapContentHeight()
            .width(IntrinsicSize.Max),
        selected = selected,
        onClick = onClick,
        selectedColor = MaterialTheme.colorScheme.secondaryContainer,
        unselectedColor = MaterialTheme.colorScheme.surfaceContainerLowest,
        contentPadding = PaddingValues(6.dp)
    ) {
        Column(
            modifier = Modifier
                .widthIn(min = 76.dp)
                .fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            CollageTransitionPreview(
                transition = transition,
                firstImage = R.drawable.filter_preview_source_2,
                secondImage = R.drawable.filter_preview_source_3,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .clip(ShapeDefaults.extraSmall)
            )
            Text(
                text = packedStringResource(transition.title),
                style = MaterialTheme.typography.labelSmall,
                textAlign = TextAlign.Center,
                maxLines = 1,
                softWrap = false
            )
        }
    }
}

private val CollageTransition.title: Int
    get() = when (this) {
        CollageTransition.None -> R.string.collage_transition_none
        CollageTransition.Smooth -> R.string.crossfade
        CollageTransition.Comic -> R.string.collage_transition_comic
        CollageTransition.Rgb -> R.string.rgb
        CollageTransition.Hearts -> R.string.collage_transition_hearts
        CollageTransition.Sparkles -> R.string.sparkle
        CollageTransition.Stars -> R.string.texture_stars
        CollageTransition.Butterflies -> R.string.collage_transition_butterflies
        CollageTransition.Frosted -> R.string.gmic_filter_frosted_glass
        CollageTransition.Ripple -> R.string.texture_ripples
        CollageTransition.Halftone -> R.string.collage_transition_halftone
        CollageTransition.StainedGlass -> R.string.texture_stained_glass
        CollageTransition.TornPaper -> R.string.collage_transition_torn_paper
        CollageTransition.LightLeak -> R.string.collage_transition_light_leak
        CollageTransition.Dissolve -> R.string.collage_transition_dissolve
        CollageTransition.Blinds -> R.string.collage_transition_blinds
        CollageTransition.Brush -> R.string.collage_transition_brush
        CollageTransition.Honeycomb -> R.string.texture_honeycomb
        CollageTransition.Checkerboard -> R.string.texture_checkerboard
        CollageTransition.Chevron -> R.string.collage_transition_chevron
        CollageTransition.Bubbles -> R.string.collage_transition_bubbles
        CollageTransition.Lightning -> R.string.texture_lightning
        CollageTransition.Pinwheel -> R.string.collage_transition_pinwheel
        CollageTransition.Pixels -> R.string.collage_transition_pixels
        CollageTransition.Scales -> R.string.collage_transition_scales
        CollageTransition.Jigsaw -> R.string.texture_jigsaw
        CollageTransition.Weave -> R.string.weave
        CollageTransition.Rings -> R.string.rings
        CollageTransition.Marble -> R.string.texture_marble
        CollageTransition.Diamonds -> R.string.collage_transition_diamonds
        CollageTransition.Drips -> R.string.collage_transition_drips
        CollageTransition.Zipper -> R.string.collage_transition_zipper
        CollageTransition.Filmstrip -> R.string.collage_transition_filmstrip
        CollageTransition.Embroidery -> R.string.collage_transition_embroidery
        CollageTransition.NeonArc -> R.string.collage_transition_neon_arc
        CollageTransition.Wildflowers -> R.string.collage_transition_wildflowers
        CollageTransition.FilmBurn -> R.string.collage_transition_film_burn
        CollageTransition.Watercolor -> R.string.texture_watercolor
        CollageTransition.LiquidGlass -> R.string.liquid_glass
        CollageTransition.Glitch -> R.string.glitch
        CollageTransition.Cyanotype -> R.string.collage_transition_cyanotype
        CollageTransition.Lace -> R.string.collage_transition_lace
        CollageTransition.BarbedWire -> R.string.collage_transition_barbed_wire
        CollageTransition.Pearls -> R.string.collage_transition_pearls
        CollageTransition.Bamboo -> R.string.collage_transition_bamboo
        CollageTransition.Soundwave -> R.string.collage_transition_soundwave
        CollageTransition.Thermal -> R.string.collage_transition_thermal
        CollageTransition.Lenticular -> R.string.lenticular_print
        CollageTransition.PhotoNegative -> R.string.negative
        CollageTransition.Tusche -> R.string.collage_transition_india_ink
        CollageTransition.Constellations -> R.string.collage_transition_constellations
    }