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

package com.t8rin.imagetoolbox.core.ui.theme

import android.content.res.Configuration
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.Typography
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontSynthesis
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.sp
import com.t8rin.imagetoolbox.core.settings.presentation.model.UiFontFamily

@Composable
fun rememberFontDensity(fontScale: Float?): Density {
    val density = LocalDensity.current
    val context = LocalContext.current
    val configuration = LocalConfiguration.current
    val scale = fontScale?.takeIf { it > 0f }
        ?: context.applicationContext.resources.configuration.fontScale
    return if (density.fontScale == scale) density else remember(context, configuration, scale) {
        Density(context.createConfigurationContext(Configuration().apply {
            this.fontScale = scale
        }))
    }
}

@Composable
fun rememberTypography(
    fontRes: UiFontFamily
): Typography = remember(fontRes) {
    derivedStateOf {
        Typography(
            fontFamily = fontRes.fontFamily,
            displayLarge = TextStyle(
                fontFamily = fontRes.fontFamily,
                fontWeight = FontWeight.Normal,
                fontSize = 57.sp,
                lineHeight = 64.sp,
                letterSpacing = (-0.25).sp,
                fontSynthesis = FontSynthesis.All
            ),
            displayMedium = TextStyle(
                fontFamily = fontRes.fontFamily,
                fontWeight = FontWeight.Normal,
                fontSize = 45.sp,
                lineHeight = 52.sp,
                letterSpacing = 0.sp,
                fontSynthesis = FontSynthesis.All
            ),
            displaySmall = TextStyle(
                fontFamily = fontRes.fontFamily,
                fontWeight = FontWeight.Normal,
                fontSize = 36.sp,
                lineHeight = 44.sp,
                letterSpacing = 0.sp,
                fontSynthesis = FontSynthesis.All
            ),
            headlineLarge = TextStyle(
                fontFamily = fontRes.fontFamily,
                fontWeight = FontWeight.Normal,
                fontSize = 32.sp,
                lineHeight = 40.sp,
                letterSpacing = 0.sp,
                fontSynthesis = FontSynthesis.All
            ),
            headlineMedium = TextStyle(
                fontFamily = fontRes.fontFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = 28.sp,
                lineHeight = 36.sp,
                letterSpacing = 0.sp,
                fontSynthesis = FontSynthesis.All
            ),
            headlineSmall = TextStyle(
                fontFamily = fontRes.fontFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = 24.sp,
                lineHeight = 32.sp,
                letterSpacing = 0.sp,
                textAlign = TextAlign.Center,
                fontSynthesis = FontSynthesis.All
            ),
            titleLarge = TextStyle(
                fontFamily = fontRes.fontFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = 22.sp,
                lineHeight = 28.sp,
                letterSpacing = 0.sp,
                fontSynthesis = FontSynthesis.All
            ),
            titleMedium = TextStyle(
                fontFamily = fontRes.fontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 18.sp,
                lineHeight = 24.sp,
                letterSpacing = 0.1.sp,
                fontSynthesis = FontSynthesis.All
            ),
            titleSmall = TextStyle(
                fontFamily = fontRes.fontFamily,
                fontWeight = FontWeight.Medium,
                fontSize = 14.sp,
                lineHeight = 20.sp,
                letterSpacing = 0.1.sp,
                fontSynthesis = FontSynthesis.All
            ),
            bodyLarge = TextStyle(
                fontFamily = fontRes.fontFamily,
                fontWeight = FontWeight.Normal,
                fontSize = 16.sp,
                lineHeight = 24.sp,
                letterSpacing = 0.5.sp,
                fontSynthesis = FontSynthesis.All
            ),
            bodyMedium = TextStyle(
                fontFamily = fontRes.fontFamily,
                fontWeight = FontWeight.Normal,
                fontSize = 14.sp,
                lineHeight = 20.sp,
                letterSpacing = 0.25.sp,
                textAlign = TextAlign.Center,
                fontSynthesis = FontSynthesis.All
            ),
            bodySmall = TextStyle(
                fontFamily = fontRes.fontFamily,
                fontWeight = FontWeight.Normal,
                fontSize = 12.sp,
                lineHeight = 16.sp,
                letterSpacing = 0.4.sp,
                fontSynthesis = FontSynthesis.All
            ),
            labelLarge = TextStyle(
                fontFamily = fontRes.fontFamily,
                fontWeight = FontWeight.Medium,
                fontSize = 14.sp,
                lineHeight = 20.sp,
                letterSpacing = 0.1.sp,
                fontSynthesis = FontSynthesis.All
            ),
            labelMedium = TextStyle(
                fontFamily = fontRes.fontFamily,
                fontWeight = FontWeight.Medium,
                fontSize = 12.sp,
                lineHeight = 16.sp,
                letterSpacing = 0.5.sp,
                fontSynthesis = FontSynthesis.All
            ),
            labelSmall = TextStyle(
                fontFamily = fontRes.fontFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = 10.sp,
                lineHeight = 16.sp,
                letterSpacing = 0.sp,
                fontSynthesis = FontSynthesis.All
            ),
        )
    }
}.value

@Composable
fun ProvideTypography(
    fontRes: UiFontFamily,
    content: @Composable () -> Unit
) {
    MaterialExpressiveTheme(
        typography = rememberTypography(fontRes),
        content = content
    )
}