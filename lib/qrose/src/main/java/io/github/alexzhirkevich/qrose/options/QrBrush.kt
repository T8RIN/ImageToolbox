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

package io.github.alexzhirkevich.qrose.options

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ImageShader
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.isUnspecified
import androidx.compose.ui.graphics.painter.Painter
import io.github.alexzhirkevich.qrose.options.QrBrushMode.Separate
import io.github.alexzhirkevich.qrose.toImageBitmap
import kotlin.random.Random

enum class QrBrushMode {

    /**
     * If applied to QR code pattern, the whole pattern will be combined to the single [Path]
     * and then painted using produced [Brush] with large size and [Neighbors.Empty].
     *
     * Balls and frames with [QrBrush.Unspecified] will also be joined with this path.
     * If balls or frames have specified [QrBrush] then [Neighbors] parameter will be passed
     * according to eye position
     * */
    Join,

    /**
     * If applied to QR code pattern, each QR code pixel will be painted separately and for each
     * pixel new [Brush] will be created. In this scenario [Neighbors] parameter for pixels will
     * be chosen according to the actual pixel neighbors.
     *
     * Balls and frames with [QrBrush.Unspecified] will be painted with [QrBrush.Default].
     * */
    Separate
}

/**
 * Color [Brush] factory for a QR code part.
 * */
interface QrBrush {

    /**
     * Brush [mode] indicates the way this brush is applied to the QR code part.
     * */
    val mode: QrBrushMode

    /**
     * Factory method of the [Brush] for the element with given [size] and [neighbors].
     * */
    fun brush(size: Float, neighbors: Neighbors): Brush

    companion object {

        /**
         * Delegates painting to other most suitable brush
         * */
        val Unspecified: QrBrush = solid(Color.Unspecified)

        /**
         * Default solid black brush
         * */
        val Default: QrBrush = solid(Color.Black)
    }
}


/**
 * Check if this brush is not specified
 * */
val QrBrush.isUnspecified
    get() = this === QrBrush.Unspecified || this is Solid && this.color.isUnspecified

/**
 * Check if this brush is specified
 * */
val QrBrush.isSpecified: Boolean
    get() = !isUnspecified

/**
 * [SolidColor] brush from [color]
 * */
fun QrBrush.Companion.solid(color: Color): QrBrush = Solid(color)

/**
 * Any Compose brush constructed in [builder] with specific QR code part size.
 * This can be gradient brushes like, shader brush or any other.
 *
 * Example:
 * ```
 * QrBrush.brush {
 *     Brush.linearGradient(
 *         0f to Color.Red,
 *         1f to Color.Blue,
 *         end = Offset(it,it)
 *     )
 * }
 * ```
 * */
fun QrBrush.Companion.brush(
    builder: (size: Float) -> Brush
): QrBrush = BrushColor(builder)

/**
 * Random solid color picked from given [probabilities].
 * Custom source of [random]ness can be used.
 *
 * Note: This brush uses [Separate] brush mode.
 *
 * Example:
 * ```
 *  QrBrush.random(
 *      0.05f to Color.Red,
 *      1f to Color.Black
 *  )
 * ```
 * */
fun QrBrush.Companion.random(
    vararg probabilities: Pair<Float, Color>,
    random: Random = Random(13)
): QrBrush = Random(probabilities.toList(), random)

/**
 * Shader brush that resizes the image [painter] to the required size.
 * [painter] resolution should be square for better result.
 * */
fun QrBrush.Companion.image(
    painter: Painter,
    alpha: Float = 1f,
    colorFilter: ColorFilter? = null
): QrBrush = Image(painter, alpha, colorFilter)


@Immutable
private class Image(
    private val painter: Painter,
    private val alpha: Float = 1f,
    private val colorFilter: ColorFilter? = null
) : QrBrush {

    override val mode: QrBrushMode
        get() = QrBrushMode.Join

    private var cachedBrush: Brush? = null
    private var cachedSize: Int = -1

    override fun brush(size: Float, neighbors: Neighbors): Brush {

        val intSize = size.toInt()

        if (cachedBrush != null && cachedSize == intSize) {
            return cachedBrush!!
        }

        val bmp = painter.toImageBitmap(intSize, intSize, alpha, colorFilter)

        cachedBrush = ShaderBrush(ImageShader(bmp, TileMode.Decal, TileMode.Decal))
        cachedSize = intSize

        return cachedBrush!!
    }
}

@Immutable
private class Solid(val color: Color) : QrBrush by BrushColor({ SolidColor(color) })

@Immutable
private class BrushColor(private val builder: (size: Float) -> Brush) : QrBrush {
    override val mode: QrBrushMode
        get() = QrBrushMode.Join

    override fun brush(size: Float, neighbors: Neighbors): Brush = this.builder(size)
}

@Immutable
private class Random(
    private val probabilities: List<Pair<Float, Color>>,
    private val random: Random
) : QrBrush {

    private val ranges = buildList {
        require(probabilities.isNotEmpty()) {
            "Random color list can't be empty"
        }
        var start = 0f
        probabilities.forEach { [weight, _] ->
            add(start..(start + weight))
            start += weight
        }
    }

    override val mode: QrBrushMode = Separate

    override fun brush(size: Float, neighbors: Neighbors): Brush {
        val random = random.nextFloat() * ranges.last().endInclusive

        val idx = ranges.binarySearch {
            when {
                random < it.start -> 1
                random > it.endInclusive -> -1
                else -> 0
            }
        }

        return SolidColor(probabilities[idx].second)
    }
}
