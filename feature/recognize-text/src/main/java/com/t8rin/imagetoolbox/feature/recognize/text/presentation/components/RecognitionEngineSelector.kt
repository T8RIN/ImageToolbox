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

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.EnhancedButtonGroup
import com.t8rin.imagetoolbox.core.ui.widget.modifier.ShapeDefaults
import com.t8rin.imagetoolbox.core.ui.widget.modifier.container
import com.t8rin.imagetoolbox.core.ui.widget.other.ModelRamNotice
import com.t8rin.imagetoolbox.core.ui.widget.other.ModelRamWarningIcon
import com.t8rin.imagetoolbox.core.ui.widget.other.isBelowRecommendedRam
import com.t8rin.imagetoolbox.core.ui.widget.other.rememberDeviceRam
import com.t8rin.imagetoolbox.feature.recognize.text.domain.PaddleOCRModel
import com.t8rin.imagetoolbox.feature.recognize.text.domain.RecognitionEngine

@Composable
fun RecognitionEngineSelector(
    value: RecognitionEngine,
    onValueChange: (RecognitionEngine) -> Unit
) {
    val totalRam = rememberDeviceRam()
    val recommendedRamGb = value.recommendedRamGb?.takeIf(totalRam::isBelowRecommendedRam)
    Column {
        EnhancedButtonGroup(
            modifier = Modifier
                .fillMaxWidth()
                .container(shape = ShapeDefaults.extraLarge),
            entries = RecognitionEngine.entries,
            value = value,
            itemContent = { engine ->
                Row(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(engine.title),
                        maxLines = 1
                    )
                    if (engine.recommendedRamGb?.let(totalRam::isBelowRecommendedRam) == true) {
                        ModelRamWarningIcon()
                    }
                }
            },
            title = stringResource(R.string.provider),
            onValueChange = onValueChange,
            activeButtonColor = MaterialTheme.colorScheme.tertiaryContainer,
            buttonContentPadding = PaddingValues(horizontal = 10.dp)
        )
        if (recommendedRamGb != null) {
            ModelRamNotice(
                recommendedRamGb = recommendedRamGb,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp)
            )
        }
    }
}

private inline val RecognitionEngine.title: Int
    get() = when (this) {
        RecognitionEngine.Tesseract -> R.string.tesseract
        RecognitionEngine.PaddleOCRv5 -> R.string.paddle_ocr_v5
        RecognitionEngine.PaddleOCRv6 -> R.string.paddle_ocr_v6
        RecognitionEngine.LaTeX -> R.string.latex
    }

private val RecognitionEngine.recommendedRamGb: Int?
    get() = when (this) {
        RecognitionEngine.Tesseract -> null
        RecognitionEngine.PaddleOCRv5 -> PaddleOCRModel.CJK.recommendedRamGb
        RecognitionEngine.PaddleOCRv6 -> PaddleOCRModel.UniversalV6.recommendedRamGb
        RecognitionEngine.LaTeX -> 4
    }
