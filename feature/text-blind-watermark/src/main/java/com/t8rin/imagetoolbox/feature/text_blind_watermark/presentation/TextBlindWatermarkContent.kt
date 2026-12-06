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

package com.t8rin.imagetoolbox.feature.text_blind_watermark.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.core.ui.utils.helper.Clipboard
import com.t8rin.imagetoolbox.core.ui.widget.AdaptiveLayoutScreen
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.EnhancedButton
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.EnhancedButtonGroup
import com.t8rin.imagetoolbox.core.ui.widget.modifier.ShapeDefaults
import com.t8rin.imagetoolbox.core.ui.widget.modifier.container
import com.t8rin.imagetoolbox.core.ui.widget.other.TopAppBarEmoji
import com.t8rin.imagetoolbox.core.ui.widget.text.RoundedTextField
import com.t8rin.imagetoolbox.core.ui.widget.text.marquee
import com.t8rin.imagetoolbox.feature.text_blind_watermark.presentation.screenLogic.TextBlindWatermarkComponent
import com.t8rin.opencv_tools.forensics.TextBlindWatermarkEngine

@Composable
fun TextBlindWatermarkContent(
    component: TextBlindWatermarkComponent
) {
    // 0 = Embed, 1 = Extract, 2 = Clear
    var selectedMode by rememberSaveable { mutableIntStateOf(0) }
    var coverText by rememberSaveable { mutableStateOf("") }
    var secretWatermark by rememberSaveable { mutableStateOf("") }
    var watermarkedInput by rememberSaveable { mutableStateOf("") }
    var password by rememberSaveable { mutableStateOf("1234") }
    var resultText by rememberSaveable { mutableStateOf("") }
    var notFound by rememberSaveable { mutableStateOf(false) }

    AdaptiveLayoutScreen(
        title = {
            Text(
                text = stringResource(R.string.text_blind_watermark),
                modifier = Modifier.marquee()
            )
        },
        shouldDisableBackHandler = true,
        onGoBack = component.onGoBack,
        actions = {},
        topAppBarPersistentActions = {
            TopAppBarEmoji()
        },
        imagePreview = {},
        controls = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                EnhancedButtonGroup(
                    modifier = Modifier.container(shape = ShapeDefaults.large),
                    enabled = true,
                    title = null,
                    items = listOf(
                        stringResource(R.string.embed),
                        stringResource(R.string.extract),
                        stringResource(R.string.clear)
                    ),
                    selectedIndex = selectedMode,
                    onIndexChange = {
                        selectedMode = it
                        notFound = false
                        resultText = ""
                    },
                    inactiveButtonColor = MaterialTheme.colorScheme.surfaceContainerHigh
                )

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .container(shape = ShapeDefaults.large)
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    when (selectedMode) {
                        0 -> {
                            RoundedTextField(
                                modifier = Modifier.fillMaxWidth(),
                                value = coverText,
                                onValueChange = { coverText = it },
                                label = stringResource(R.string.cover_text)
                            )
                            RoundedTextField(
                                modifier = Modifier.fillMaxWidth(),
                                value = secretWatermark,
                                onValueChange = { secretWatermark = it },
                                label = stringResource(R.string.watermark)
                            )
                            RoundedTextField(
                                modifier = Modifier.fillMaxWidth(),
                                value = password,
                                onValueChange = { password = it },
                                label = stringResource(R.string.password),
                                singleLine = true
                            )
                            EnhancedButton(
                                modifier = Modifier.fillMaxWidth(),
                                enabled = coverText.isNotEmpty() && secretWatermark.isNotEmpty(),
                                onClick = {
                                    notFound = false
                                    resultText = TextBlindWatermarkEngine.embed(
                                        coverText = coverText,
                                        watermark = secretWatermark,
                                        password = password
                                    )
                                }
                            ) {
                                Text(stringResource(R.string.embed))
                            }
                        }

                        1 -> {
                            RoundedTextField(
                                modifier = Modifier.fillMaxWidth(),
                                value = watermarkedInput,
                                onValueChange = { watermarkedInput = it },
                                label = stringResource(R.string.watermarked_text)
                            )
                            RoundedTextField(
                                modifier = Modifier.fillMaxWidth(),
                                value = password,
                                onValueChange = { password = it },
                                label = stringResource(R.string.password),
                                singleLine = true
                            )
                            EnhancedButton(
                                modifier = Modifier.fillMaxWidth(),
                                enabled = watermarkedInput.isNotEmpty(),
                                onClick = {
                                    val decoded = TextBlindWatermarkEngine.extract(
                                        textWithWatermark = watermarkedInput,
                                        password = password
                                    )
                                    if (decoded.isNullOrEmpty()) {
                                        resultText = ""
                                        notFound = true
                                    } else {
                                        resultText = decoded
                                        notFound = false
                                    }
                                }
                            ) {
                                Text(stringResource(R.string.extract))
                            }
                        }

                        else -> {
                            RoundedTextField(
                                modifier = Modifier.fillMaxWidth(),
                                value = watermarkedInput,
                                onValueChange = { watermarkedInput = it },
                                label = stringResource(R.string.watermarked_text)
                            )
                            EnhancedButton(
                                modifier = Modifier.fillMaxWidth(),
                                enabled = watermarkedInput.isNotEmpty(),
                                onClick = {
                                    notFound = false
                                    resultText = TextBlindWatermarkEngine.remove(watermarkedInput)
                                }
                            ) {
                                Text(stringResource(R.string.clear))
                            }
                        }
                    }

                    if (notFound) {
                        Text(
                            text = stringResource(R.string.no_hidden_watermark_found),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    if (resultText.isNotEmpty()) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .container(
                                    shape = ShapeDefaults.large,
                                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.35f)
                                )
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = resultText,
                                style = MaterialTheme.typography.bodyMedium
                            )
                            EnhancedButton(
                                onClick = { Clipboard.copy(resultText) },
                                modifier = Modifier.align(Alignment.End)
                            ) {
                                Text(stringResource(R.string.copy))
                            }
                        }
                    }
                }
            }
        },
        buttons = {},
        placeImagePreview = false,
        canShowScreenData = true
    )
}
