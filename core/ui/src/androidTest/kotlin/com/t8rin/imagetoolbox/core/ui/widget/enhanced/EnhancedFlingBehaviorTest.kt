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

import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.unit.Density
import com.t8rin.imagetoolbox.core.settings.domain.model.FlingType
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class EnhancedFlingBehaviorTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun slowFlingsReturnFiniteVelocityForNestedScroll() {
        val velocities = mutableMapOf<FlingType, Float>()

        compose.setContent {
            CompositionLocalProvider(LocalDensity provides Density(3.5f)) {
                for (type in FlingType.entries) {
                    val behavior = enhancedFlingBehavior(type)
                    val state = rememberScrollState()

                    LaunchedEffect(behavior) {
                        state.scroll {
                            velocities[type] = with(behavior) { performFling(1.01f) }
                        }
                    }
                }
            }
        }

        compose.runOnIdle {
            FlingType.entries.forEach { type ->
                assertTrue(type.name, velocities.getValue(type).isFinite())
            }
        }
    }
}