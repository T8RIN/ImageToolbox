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

package com.t8rin.imagetoolbox.feature.watermarking.presentation.model

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import androidx.core.net.toUri
import com.t8rin.imagetoolbox.core.domain.image.model.BlendingMode
import com.t8rin.imagetoolbox.core.domain.model.Position
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.core.settings.domain.model.DomainFontFamily
import com.t8rin.imagetoolbox.core.settings.presentation.model.asDomain
import com.t8rin.imagetoolbox.core.settings.presentation.model.asFontType
import com.t8rin.imagetoolbox.core.ui.utils.helper.ContextUtils.rememberFilename
import com.t8rin.imagetoolbox.core.ui.widget.controls.selection.translatedName
import com.t8rin.imagetoolbox.feature.watermarking.domain.DigitalParams
import com.t8rin.imagetoolbox.feature.watermarking.domain.TextParams
import com.t8rin.imagetoolbox.feature.watermarking.domain.WatermarkParams
import com.t8rin.imagetoolbox.feature.watermarking.domain.WatermarkingType
import com.t8rin.imagetoolbox.feature.watermarking.domain.digitalParams
import com.t8rin.imagetoolbox.feature.watermarking.presentation.components.translatedName
import kotlin.math.roundToInt

internal data class WatermarkStyles(
    val styles: Map<String, WatermarkStyle> = emptyMap()
)

internal data class WatermarkStyle(
    val type: Type,
    val data: String,
    val positionX: Float,
    val positionY: Float,
    val rotation: Int,
    val alpha: Float,
    val isRepeated: Boolean,
    val overlayMode: Int,
    val size: Float,
    val color: Int,
    val backgroundColor: Int,
    val font: String,
    val position: Position,
    val padding: Float,
    val digitalParams: DigitalParams
) {
    enum class Type(val default: WatermarkingType) {
        Text(WatermarkingType.Text.Default),
        Image(WatermarkingType.Image.Default),
        Stamp(WatermarkingType.Stamp.Text.Default),
        Time(WatermarkingType.Stamp.Time.Default)
    }

    fun toParams() = WatermarkParams(
        positionX = positionX,
        positionY = positionY,
        rotation = rotation,
        alpha = alpha,
        isRepeated = isRepeated,
        overlayMode = BlendingMode.newEntries[overlayMode],
        watermarkingType = when (type) {
            Type.Text -> WatermarkingType.Text(textParams(), data, digitalParams)
            Type.Image -> WatermarkingType.Image(data, size, digitalParams)
            Type.Stamp -> WatermarkingType.Stamp.Text(position, padding, textParams(), data)
            Type.Time -> WatermarkingType.Stamp.Time(position, padding, textParams(), data)
        }
    )

    private fun textParams() = TextParams(
        color = color,
        size = size,
        font = DomainFontFamily.fromString(font).asFontType(),
        backgroundColor = backgroundColor
    )
}

internal fun WatermarkParams.toStyle(): WatermarkStyle {
    val type = watermarkingType
    val stamp = type as? WatermarkingType.Stamp
    val text = (type as? WatermarkingType.Text)?.params ?: stamp?.params ?: TextParams.Default
    val [styleType, data] = when (type) {
        is WatermarkingType.Text -> WatermarkStyle.Type.Text to type.text
        is WatermarkingType.Image -> WatermarkStyle.Type.Image to type.imageData.toString()
        is WatermarkingType.Stamp.Text -> WatermarkStyle.Type.Stamp to type.text
        is WatermarkingType.Stamp.Time -> WatermarkStyle.Type.Time to type.format
    }
    return WatermarkStyle(
        type = styleType,
        data = data,
        positionX = positionX,
        positionY = positionY,
        rotation = rotation,
        alpha = alpha,
        isRepeated = isRepeated,
        overlayMode = overlayMode.value,
        size = (type as? WatermarkingType.Image)?.size ?: text.size,
        color = text.color,
        backgroundColor = text.backgroundColor,
        font = text.font.asDomain().asString(),
        position = stamp?.position ?: WatermarkingType.Stamp.Text.Default.position,
        padding = stamp?.padding ?: WatermarkingType.Stamp.Text.Default.padding,
        digitalParams = type.digitalParams() ?: DigitalParams.Default
    )
}

@Composable
internal fun WatermarkStyle.summary(): String {
    val title = type.default.translatedName
    if (digitalParams.isInvisible) {
        val method = if (digitalParams.isLSB) "LSB" else "FD"
        return "$title / ${stringResource(R.string.invisible_mode)} / $method"
    }

    val content = when (type) {
        WatermarkStyle.Type.Image -> rememberFilename(data.toUri())
        else -> data.lineSequence().firstOrNull { it.isNotBlank() }
    }
    val isStamp = type == WatermarkStyle.Type.Stamp || type == WatermarkStyle.Type.Time
    val placement = when {
        isStamp -> position.translatedName
        isRepeated -> stringResource(R.string.tile_mode_repeated)
        else -> null
    }

    return listOfNotNull(
        title,
        content,
        placement,
        "${rotation}°".takeUnless { isStamp },
        stringResource(R.string.size, "${(size * 100).roundToInt()}%"),
        "${stringResource(R.string.opacity)} ${(alpha * 100).roundToInt()}%"
    ).joinToString(" / ")
}