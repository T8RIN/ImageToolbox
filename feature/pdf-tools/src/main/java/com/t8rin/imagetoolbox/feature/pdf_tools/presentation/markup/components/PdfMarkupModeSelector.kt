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

package com.t8rin.imagetoolbox.feature.pdf_tools.presentation.markup.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.t8rin.imagetoolbox.core.resources.Icons
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.core.resources.icons.FormatStrikethrough
import com.t8rin.imagetoolbox.core.resources.icons.FormatUnderlined
import com.t8rin.imagetoolbox.core.resources.icons.Highlight
import com.t8rin.imagetoolbox.core.resources.icons.Highlighter
import com.t8rin.imagetoolbox.core.resources.icons.Pen
import com.t8rin.imagetoolbox.core.resources.icons.TextFormat
import com.t8rin.imagetoolbox.core.ui.widget.buttons.SupportingButton
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.EnhancedButton
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.EnhancedButtonGroup
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.EnhancedModalBottomSheet
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.enhancedVerticalScroll
import com.t8rin.imagetoolbox.core.ui.widget.modifier.ShapeDefaults
import com.t8rin.imagetoolbox.core.ui.widget.modifier.container
import com.t8rin.imagetoolbox.core.ui.widget.sheets.SelectableInfoSheetCard
import com.t8rin.imagetoolbox.core.ui.widget.text.AutoSizeText
import com.t8rin.imagetoolbox.core.ui.widget.text.TitleItem
import com.t8rin.imagetoolbox.feature.pdf_tools.domain.model.PdfMarkupMode

@Composable
internal fun PdfMarkupModeSelector(
    value: PdfMarkupMode,
    onValueChange: (PdfMarkupMode) -> Unit
) {
    var isSheetVisible by rememberSaveable { mutableStateOf(false) }
    val values = PdfMarkupMode.entries
    val title = stringResource(R.string.draw_mode)

    EnhancedButtonGroup(
        modifier = Modifier
            .fillMaxWidth()
            .container(ShapeDefaults.extraLarge)
            .padding(8.dp),
        itemCount = values.size,
        title = {
            Text(
                text = title,
                textAlign = TextAlign.Center,
                fontWeight = FontWeight.Medium
            )
            Spacer(modifier = Modifier.width(8.dp))
            SupportingButton(
                onClick = { isSheetVisible = true }
            )
        },
        selectedIndex = value.ordinal,
        itemContent = {
            Icon(values[it].getIcon(), null)
        },
        onIndexChange = {
            onValueChange(values[it])
        }
    )

    EnhancedModalBottomSheet(
        sheetContent = {
            Column(
                modifier = Modifier
                    .enhancedVerticalScroll(rememberScrollState())
                    .padding(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                values.forEachIndexed { index, item ->
                    SelectableInfoSheetCard(
                        title = stringResource(item.getTitle()),
                        subtitle = stringResource(item.getSubtitle()),
                        icon = item.getIcon(),
                        selected = value == item,
                        shape = ShapeDefaults.byIndex(index, values.size),
                        onClick = { onValueChange(item) }
                    )
                }
            }
        },
        visible = isSheetVisible,
        onDismiss = { isSheetVisible = it },
        title = {
            TitleItem(text = title)
        },
        confirmButton = {
            EnhancedButton(
                containerColor = MaterialTheme.colorScheme.secondaryContainer,
                onClick = { isSheetVisible = false }
            ) {
                AutoSizeText(stringResource(R.string.close))
            }
        }
    )
}

private fun PdfMarkupMode.getSubtitle(): Int = when (this) {
    PdfMarkupMode.Draw -> R.string.pen_sub
    PdfMarkupMode.Marker -> R.string.highlighter_sub
    PdfMarkupMode.Highlight -> R.string.pdf_highlight_text_sub
    PdfMarkupMode.Underline -> R.string.pdf_underline_sub
    PdfMarkupMode.Strikeout -> R.string.pdf_strikethrough_sub
    PdfMarkupMode.Text -> R.string.pdf_markup_text_sub
}

private fun PdfMarkupMode.getTitle(): Int = when (this) {
    PdfMarkupMode.Draw -> R.string.pen
    PdfMarkupMode.Marker -> R.string.highlighter
    PdfMarkupMode.Highlight -> R.string.pdf_highlight_text
    PdfMarkupMode.Underline -> R.string.pdf_underline
    PdfMarkupMode.Strikeout -> R.string.pdf_strikethrough
    PdfMarkupMode.Text -> R.string.text
}

private fun PdfMarkupMode.getIcon(): ImageVector = when (this) {
    PdfMarkupMode.Draw -> Icons.Outlined.Pen
    PdfMarkupMode.Marker -> Icons.Outlined.Highlighter
    PdfMarkupMode.Highlight -> Icons.Outlined.Highlight
    PdfMarkupMode.Underline -> Icons.Rounded.FormatUnderlined
    PdfMarkupMode.Strikeout -> Icons.Rounded.FormatStrikethrough
    PdfMarkupMode.Text -> Icons.Rounded.TextFormat
}