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

import androidx.compose.foundation.OverscrollEffect
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.gestures.FlingBehavior
import androidx.compose.foundation.gestures.ScrollScope
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import com.t8rin.imagetoolbox.core.settings.domain.model.FlingType
import com.t8rin.imagetoolbox.core.settings.presentation.provider.LocalSettingsState
import io.iamjosephmj.flinger.adaptive.AdaptiveMode
import io.iamjosephmj.flinger.behaviours.FlingPresets

@Composable
fun enhancedFlingBehavior(
    flingType: FlingType = LocalSettingsState.current.flingType
): FlingBehavior {
    val behavior = when (flingType) {
        FlingType.DEFAULT -> return FlingPresets.androidNative()
        FlingType.SMOOTH -> FlingPresets.smooth()
        FlingType.IOS_STYLE -> FlingPresets.iOSStyle()
        FlingType.SMOOTH_CURVE -> FlingPresets.smoothCurve()
        FlingType.QUICK_STOP -> FlingPresets.quickStop()
        FlingType.BOUNCY -> FlingPresets.bouncy()
        FlingType.FLOATY -> FlingPresets.floaty()
        FlingType.SNAPPY -> FlingPresets.snappy()
        FlingType.ULTRA_SMOOTH -> FlingPresets.ultraSmooth()
        FlingType.ADAPTIVE -> FlingPresets.adaptive(AdaptiveMode.Precision)
        FlingType.ACCESSIBILITY_AWARE -> FlingPresets.accessibilityAware()
        FlingType.REDUCED_MOTION -> FlingPresets.reducedMotion()
    }

    return remember(behavior) {
        object : FlingBehavior {
            override suspend fun ScrollScope.performFling(initialVelocity: Float): Float {
                if (!initialVelocity.isFinite()) return 0f

                // Flinger can return NaN when a slow fling rounds down to 0 ms.
                val remainingVelocity = with(behavior) { performFling(initialVelocity) }
                return if (remainingVelocity.isFinite()) remainingVelocity else 0f
            }
        }
    }
}

@Composable
fun Modifier.enhancedVerticalScroll(
    state: ScrollState,
    enabled: Boolean = true,
    flingBehavior: FlingBehavior? = null,
    reverseScrolling: Boolean = false,
) = verticalScroll(
    state = state,
    enabled = enabled,
    flingBehavior = flingBehavior ?: enhancedFlingBehavior(),
    reverseScrolling = reverseScrolling,
)

@Composable
fun Modifier.enhancedVerticalScroll(
    state: ScrollState,
    overscrollEffect: OverscrollEffect?,
    enabled: Boolean = true,
    flingBehavior: FlingBehavior? = null,
    reverseScrolling: Boolean = false,
) = verticalScroll(
    state = state,
    enabled = enabled,
    flingBehavior = flingBehavior ?: enhancedFlingBehavior(),
    reverseScrolling = reverseScrolling,
    overscrollEffect = overscrollEffect
)

@Composable
fun Modifier.enhancedHorizontalScroll(
    state: ScrollState,
    enabled: Boolean = true,
    flingBehavior: FlingBehavior? = null,
    reverseScrolling: Boolean = false,
) = horizontalScroll(
    state = state,
    enabled = enabled,
    flingBehavior = flingBehavior ?: enhancedFlingBehavior(),
    reverseScrolling = reverseScrolling,
)

@Composable
fun Modifier.enhancedHorizontalScroll(
    state: ScrollState,
    overscrollEffect: OverscrollEffect?,
    enabled: Boolean = true,
    flingBehavior: FlingBehavior? = null,
    reverseScrolling: Boolean = false,
) = horizontalScroll(
    state = state,
    enabled = enabled,
    flingBehavior = flingBehavior ?: enhancedFlingBehavior(),
    reverseScrolling = reverseScrolling,
    overscrollEffect = overscrollEffect
)