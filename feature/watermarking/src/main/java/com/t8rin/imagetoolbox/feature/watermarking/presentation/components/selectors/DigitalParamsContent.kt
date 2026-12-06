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

package com.t8rin.imagetoolbox.feature.watermarking.presentation.components.selectors

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.t8rin.imagetoolbox.core.resources.Icons
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.core.resources.icons.DisabledVisible
import com.t8rin.imagetoolbox.core.resources.icons.GraphicEq
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.EnhancedButtonGroup
import com.t8rin.imagetoolbox.core.ui.widget.modifier.ShapeDefaults
import com.t8rin.imagetoolbox.core.ui.widget.modifier.container
import com.t8rin.imagetoolbox.core.ui.widget.preferences.PreferenceRowSwitch
import com.t8rin.imagetoolbox.core.ui.widget.text.RoundedTextField
import com.t8rin.imagetoolbox.feature.watermarking.domain.InvisibleWatermarkMethod
import com.t8rin.imagetoolbox.feature.watermarking.domain.WatermarkParams
import com.t8rin.imagetoolbox.feature.watermarking.domain.WatermarkingType
import com.t8rin.imagetoolbox.feature.watermarking.domain.copy
import com.t8rin.imagetoolbox.feature.watermarking.domain.digitalParams
import com.t8rin.imagetoolbox.feature.watermarking.domain.isStamp
import com.t8rin.opencv_tools.forensics.BlindWatermarkCodec

@Composable
internal fun DigitalParamsContent(
    params: WatermarkParams,
    onValueChange: (WatermarkParams) -> Unit
) {
    val digitalParams = params.watermarkingType.digitalParams()
    val isInvisible = digitalParams?.isInvisible == true

    AnimatedVisibility(
        visible = !params.watermarkingType.isStamp(),
        enter = fadeIn() + expandVertically(),
        exit = fadeOut() + shrinkVertically()
    ) {
        Column {
            PreferenceRowSwitch(
                title = stringResource(id = R.string.invisible_mode),
                subtitle = stringResource(id = R.string.invisible_mode_sub),
                checked = isInvisible,
                startIcon = Icons.Rounded.DisabledVisible,
                onClick = {
                    onValueChange(
                        params.copy(
                            digitalParams = digitalParams?.copy(
                                isInvisible = !isInvisible
                            )
                        )
                    )
                },
                shape = if (isInvisible) {
                    ShapeDefaults.default
                } else {
                    ShapeDefaults.bottom
                },
                containerColor = MaterialTheme.colorScheme.surface
            )
            AnimatedVisibility(visible = isInvisible) {
                val method = digitalParams?.method ?: InvisibleWatermarkMethod.ANDROID_WM
                Column(
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.padding(top = 4.dp)
                ) {
                    EnhancedButtonGroup(
                        modifier = Modifier.container(
                            shape = ShapeDefaults.large,
                            color = MaterialTheme.colorScheme.surface
                        ),
                        enabled = true,
                        title = null,
                        items = listOf(
                            "AndroidWM",
                            stringResource(R.string.blind_watermark_dwt)
                        ),
                        selectedIndex = if (method == InvisibleWatermarkMethod.ANDROID_WM) 0 else 1,
                        onIndexChange = { idx: Int ->
                            val newMethod = if (idx == 0) {
                                InvisibleWatermarkMethod.ANDROID_WM
                            } else {
                                InvisibleWatermarkMethod.BLIND_WATERMARK
                            }
                            onValueChange(
                                params.copy(
                                    digitalParams = digitalParams?.copy(method = newMethod)
                                )
                            )
                        },
                        inactiveButtonColor = MaterialTheme.colorScheme.surfaceContainerHigh
                    )

                    if (method == InvisibleWatermarkMethod.ANDROID_WM) {
                        PreferenceRowSwitch(
                            title = stringResource(id = R.string.use_lsb),
                            subtitle = stringResource(id = R.string.use_lsb_sub),
                            checked = digitalParams?.isLSB ?: false,
                            startIcon = Icons.Outlined.GraphicEq,
                            onClick = {
                                onValueChange(
                                    params.copy(
                                        digitalParams = digitalParams?.copy(
                                            isLSB = !digitalParams.isLSB
                                        )
                                    )
                                )
                            },
                            shape = ShapeDefaults.large,
                            containerColor = MaterialTheme.colorScheme.surface
                        )
                    } else {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .container(
                                    shape = ShapeDefaults.large,
                                    color = MaterialTheme.colorScheme.surface
                                )
                                .padding(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                RoundedTextField(
                                    modifier = Modifier.weight(1f),
                                    value = (digitalParams?.passwordImg ?: 1).toString(),
                                    onValueChange = { raw ->
                                        val v = raw.filter(Char::isDigit).toIntOrNull() ?: 1
                                        onValueChange(
                                            params.copy(
                                                digitalParams = digitalParams?.copy(passwordImg = v)
                                            )
                                        )
                                    },
                                    label = stringResource(R.string.password_img),
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                                )
                                RoundedTextField(
                                    modifier = Modifier.weight(1f),
                                    value = (digitalParams?.passwordWm ?: 1).toString(),
                                    onValueChange = { raw ->
                                        val v = raw.filter(Char::isDigit).toIntOrNull() ?: 1
                                        onValueChange(
                                            params.copy(
                                                digitalParams = digitalParams?.copy(passwordWm = v)
                                            )
                                        )
                                    },
                                    label = stringResource(R.string.password_wm),
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                                )
                            }
                            val hintText = when (val type = params.watermarkingType) {
                                is WatermarkingType.Text -> stringResource(
                                    R.string.blind_wm_text_bits_hint,
                                    BlindWatermarkCodec.stringToBits(type.text).size
                                )
                                is WatermarkingType.Image -> stringResource(R.string.blind_wm_image_size_hint)
                                else -> null
                            }
                            hintText?.let {
                                Text(
                                    text = it,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 4.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}