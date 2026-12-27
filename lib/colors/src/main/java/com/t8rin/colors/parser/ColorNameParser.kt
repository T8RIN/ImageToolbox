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

package com.t8rin.colors.parser

import android.content.Context
import android.util.JsonReader
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import com.t8rin.colors.util.ColorUtil
import com.t8rin.colors.util.HexUtil
import com.t8rin.imagetoolbox.core.resources.utils.openDecodedAsset
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import kotlin.math.sqrt

interface ColorNameParser {
    val colorNames: Map<String, ColorWithName>
    val customColors: Map<Int, ColorWithName>

    fun parseColorName(color: Color): String
    fun parseColorFromName(name: String): List<ColorWithName>
    fun parseColorFromNameSingle(name: String): Color

    suspend fun init(
        context: Context,
        colorsAsset: String = "color_names.json",
        customColors: () -> Map<Int, ColorWithName> = { emptyMap() }
    )

    companion object : ColorNameParser by ColorNameParserImpl
}

/**
 * Parses color name from [Color]
 */
private object ColorNameParserImpl : ColorNameParser {

    private class ColorNames(
        val builtIn: Map<String, ColorWithName> = emptyMap(),
        val custom: () -> Map<Int, ColorWithName> = { emptyMap() }
    )

    private val colors = mutableStateOf(ColorNames())

    override val colorNames get() = colors.value.builtIn
    override val customColors get() = colors.value.custom()

    private val allColors get() = customColors.values.asSequence() + colorNames.values

    /**
     * Parse name of [Color]
     */
    override fun parseColorName(color: Color): String {
        customColors[color.toArgb()]?.let { return it.name }

        val hex = ColorUtil.colorToHex(color).uppercase().replace("#", "#FF")
        return colorNames[hex]?.name ?: run {
            val red = color.red
            val green = color.green
            val blue = color.blue

            colorNames.values.minByOrNull { color ->
                sqrt(
                    (color.red - red) * (color.red - red) +
                            (color.green - green) * (color.green - green) +
                            (color.blue - blue) * (color.blue - blue)
                )
            }?.name ?: "?????"
        }
    }

    override fun parseColorFromName(
        name: String
    ): List<ColorWithName> = allColors.filter {
        it.name.contains(
            other = name,
            ignoreCase = true
        ) || name.contains(
            other = it.name,
            ignoreCase = true
        )
    }.toList().ifEmpty {
        listOf(
            ColorWithName(
                color = Color.Black,
                name = "Black"
            )
        )
    }

    override fun parseColorFromNameSingle(name: String): Color {
        val normalizedName = name.trim().lowercase()
        val values = allColors

        return values.firstOrNull { color ->
            color.name.lowercase() == normalizedName
        }?.color ?: values.firstOrNull { color ->
            color.name.lowercase().contains(normalizedName)
                    || normalizedName.contains(color.name.lowercase())
        }?.color ?: Color.Black
    }

    override suspend fun init(
        context: Context,
        colorsAsset: String,
        customColors: () -> Map<Int, ColorWithName>
    ) = withContext(Dispatchers.IO) {
        try {
            val names = colorNames.toMutableMap()
            val asset = if (colorsAsset == "color_names.json") "$colorsAsset.xz" else colorsAsset
            JsonReader(context.assets.openDecodedAsset(asset).bufferedReader()).use { reader ->
                reader.beginObject()

                while (reader.hasNext()) {
                    ensureActive()
                    val hex = reader.nextName()
                    val name = reader.nextString()
                    val color = HexUtil.hexToColor(hex)

                    names[hex] = ColorWithName(
                        color = color,
                        name = name
                    )
                }

                reader.endObject()
            }
            ensureActive()
            colors.value = ColorNames(names, customColors)
        } catch (t: Throwable) {
            ensureActive()
            t.printStackTrace()
        }
    }

}

data class ColorWithName(
    val color: Color,
    val name: String,
    val isCustom: Boolean = false
) {
    val red get() = color.red
    val green get() = color.green
    val blue get() = color.blue
}