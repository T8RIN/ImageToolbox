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

import android.graphics.Bitmap
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.absoluteOffset
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.BasicText
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.AbsoluteAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.text.style.TextAlign
import com.t8rin.imagetoolbox.core.resources.Icons
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.core.resources.icons.SelectAll
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.EnhancedLoadingIndicator
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.derivative.EnhancedZoomableModalBottomSheet
import com.t8rin.imagetoolbox.core.ui.widget.image.Picture
import com.t8rin.imagetoolbox.core.ui.widget.text.TitleItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
internal fun OCRImageTextSheet(
    bitmap: Bitmap,
    hocr: String,
    visible: Boolean,
    onDismiss: () -> Unit
) {
    EnhancedZoomableModalBottomSheet(
        visible = visible,
        onDismiss = onDismiss,
        selectable = true,
        title = {
            TitleItem(
                text = stringResource(R.string.select_text),
                icon = Icons.Outlined.SelectAll
            )
        }
    ) {
        val lines by produceState<List<OCRImageTextDocument.Line>?>(null, bitmap, hocr) {
            value = withContext(Dispatchers.Default) {
                OCRImageTextDocument.read(bitmap, hocr)
            }
        }

        val textLines = lines
        when {
            textLines == null -> EnhancedLoadingIndicator()
            textLines.isEmpty() -> Text(
                text = stringResource(R.string.picture_has_no_text),
                textAlign = TextAlign.Center
            )

            else -> SelectableOCRImage(bitmap, textLines)
        }
    }
}

@Composable
private fun SelectableOCRImage(
    bitmap: Bitmap,
    lines: List<OCRImageTextDocument.Line>
) {
    BoxWithConstraints(
        modifier = Modifier.aspectRatio(bitmap.width / bitmap.height.toFloat()),
        contentAlignment = AbsoluteAlignment.TopLeft
    ) {
        val imageWidth = maxWidth
        val imageHeight = maxHeight
        val density = LocalDensity.current

        Picture(
            model = remember(bitmap) { bitmap.asImageBitmap() },
            contentScale = ContentScale.FillBounds,
            showTransparencyChecker = false,
            modifier = Modifier.matchParentSize()
        )
        lines.forEach { line ->
            val bounds = line.bounds
            val height = imageHeight * bounds.height
            BasicText(
                text = line.text,
                modifier = Modifier
                    .absoluteOffset(
                        x = imageWidth * bounds.left,
                        y = imageHeight * bounds.top
                    )
                    .width(imageWidth * bounds.width),
                style = TextStyle(
                    color = Color.Transparent,
                    fontFamily = FontFamily.SansSerif,
                    fontSize = with(density) {
                        (height * OCRImageTextDocument.FONT_SIZE_RATIO).toSp()
                    },
                    lineHeight = with(density) { height.toSp() },
                    textDirection = line.direction,
                    platformStyle = PlatformTextStyle(includeFontPadding = false),
                    lineHeightStyle = LineHeightStyle(
                        alignment = LineHeightStyle.Alignment.Center,
                        trim = LineHeightStyle.Trim.None
                    )
                ),
                softWrap = false,
                maxLines = 1
            )
        }
    }
}