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

package com.t8rin.collages.image

import com.t8rin.collages.model.CollageTransition
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

internal val CollageTransition.usesPatternMask: Boolean
    get() = when (this) {
        CollageTransition.Dissolve, CollageTransition.Blinds,
        CollageTransition.Brush, CollageTransition.Honeycomb,
        CollageTransition.Checkerboard, CollageTransition.Chevron,
        CollageTransition.Bubbles, CollageTransition.Lightning,
        CollageTransition.Pinwheel, CollageTransition.Pixels,
        CollageTransition.Scales, CollageTransition.Jigsaw,
        CollageTransition.Weave, CollageTransition.Rings,
        CollageTransition.Marble, CollageTransition.Diamonds,
        CollageTransition.Drips -> true

        else -> false
    }

internal class CollageTransitionPattern(
    private val transition: CollageTransition,
    shortSide: Float
) {
    private val scale = 1f / shortSide
    private val softness = when (transition) {
        CollageTransition.Dissolve -> .14f
        CollageTransition.Brush -> .17f
        else -> .06f
    }

    fun weight(x: Float, y: Float, before: Int, after: Int, total: Int): Int {
        val threshold = threshold(x * scale, y * scale)
        return alpha(after.toFloat() / total, threshold) - alpha(
            before.toFloat() / total,
            threshold
        )
    }

    private fun alpha(coverage: Float, threshold: Float): Int {
        val t = ((coverage - threshold * (1f - softness)) / softness).coerceIn(0f, 1f)
        return (255f * smooth(t)).roundToInt()
    }

    private fun threshold(u: Float, v: Float): Float = when (transition) {
        CollageTransition.Dissolve -> {
            val x = (u + .36f * v) * 80f
            val y = (v - .36f * u) * 80f
            (.5f + (noise(x, y) - .5f) * 1.55f).coerceIn(0f, 1f)
        }

        CollageTransition.Blinds -> {
            val slat = (v + .21f * u) * 15f
            slat - floor(slat)
        }

        CollageTransition.Brush -> {
            val along = .96f * u + .28f * v
            val across = .96f * v - .28f * u
            val bend = .65f * sin(along * 11f) + .3f * sin(along * 23f)
            val stroke = noise(along * 7f, across * 37f + bend)
            val bristle = noise(along * 18f, across * 146f + bend * 4f)
            (.5f + (stroke - .5f) * 1.3f + (bristle - .5f) * .55f).coerceIn(0f, 1f)
        }

        CollageTransition.Honeycomb -> honeycomb(u * 13f, v * 13f)
        CollageTransition.Checkerboard -> checkerboard(u * 16f, v * 16f)
        CollageTransition.Chevron -> fraction(v * 10f + abs(fraction(u * 5f + .2f) - .5f) * 2f)
        CollageTransition.Bubbles -> bubbles((u + .24f * v) * 7f, (v - .24f * u) * 7f)
        CollageTransition.Lightning -> lightning((v + .42f * u) * 3.4f)
        CollageTransition.Pinwheel -> pinwheel(u * 5f + .25f, v * 5f + .25f)
        CollageTransition.Pixels -> pixels(floor(u * 32f).toInt(), floor(v * 32f).toInt())
        CollageTransition.Scales -> scales(u * 8f, v * 11f)
        CollageTransition.Jigsaw -> jigsaw(u * 8f + .21f, v * 8f + .12f)
        CollageTransition.Weave -> weave(u * 8f, v * 8f)
        CollageTransition.Rings -> {
            val x = fraction(u * 2f + .31f) - .5f
            val y = fraction(v * 2f + .17f) - .5f
            fraction(sqrt(x * x + y * y) * 6f)
        }

        CollageTransition.Marble -> {
            val bend = 2.6f * noise(u * 4f, v * 4f) + .4f * noise(u * 11f, v * 11f)
            abs(fraction(4f * u + 2.8f * v + bend) * 2f - 1f)
        }

        CollageTransition.Diamonds -> abs(fraction(u * 12f) - .5f) + abs(fraction(v * 8f) - .5f)
        CollageTransition.Drips -> {
            val x = u * 17f + .13f
            val column = floor(x).toInt()
            val dx = 2f * (x - column) - 1f
            val length = .2f + .75f * random(column, 14)
            fraction(v * 4f - length * sqrt((1f - dx * dx).coerceAtLeast(0f)))
        }

        else -> error("No transition pattern for $transition")
    }

    private fun checkerboard(x: Float, y: Float): Float {
        val column = floor(x).toInt()
        val row = floor(y).toInt()
        val edge = maxOf(abs(x - column - .5f), abs(y - row - .5f))
        return ((column + row) and 1) * .5f + edge
    }

    private fun bubbles(x: Float, y: Float): Float {
        val dx = abs(fraction(x) - .5f)
        val dy = abs(fraction(y) - .5f)
        val cornerX = .5f - dx
        val cornerY = .5f - dy
        return minOf(
            4.4f * (dx * dx + dy * dy),
            .1f + 9.2f * (cornerX * cornerX + cornerY * cornerY),
            1f
        )
    }

    private fun lightning(position: Float): Float {
        val segment = floor(position).toInt()
        val t = position - segment
        val knee = .24f + .32f * random(segment, 26)
        val strike = when {
            t < knee -> t / knee
            t < knee + .12f -> 1f - (t - knee) * (2f / .12f)
            else -> (t - 1f) / (.88f - knee)
        }
        return .5f + (.28f + .21f * random(segment, 36)) * strike
    }

    private fun pinwheel(x: Float, y: Float): Float {
        val dx = fraction(x) - .5f
        val dy = fraction(y) - .5f
        val radius = abs(dx) + abs(dy)
        val blade = if (dx * dy >= 0f) abs(dy) else abs(dx)
        return fraction(blade / radius.coerceAtLeast(.0001f) + radius * .65f)
    }

    private fun pixels(column: Int, row: Int): Float {
        val block = random(column shr 1, row shr 1)
        return if (block < .35f) block / .35f else random(column, row)
    }

    private fun scales(x: Float, y: Float): Float {
        val row = floor(y).toInt()
        val dx = abs(fraction(x + (row and 1) * .5f) - .5f) * 2f
        val other = 1f - dx
        val arc = .7f * (1f - dx * dx)
        val nextArc = .7f * (1f - other * other)
        val dy = y - row - arc
        return if (dy >= 0f) dy / (1f + nextArc - arc) else 1f + dy / (1f + arc - nextArc)
    }

    private fun jigsaw(x: Float, y: Float): Float {
        val column = floor(x).toInt()
        val row = floor(y).toInt()
        val dx = x - column - .5f
        val dy = y - row - .5f
        val horizontal = if (row and 1 == 0) 1 else -1
        val vertical = if (column and 1 == 0) 1 else -1
        val tabX = dx - .39f * horizontal
        val tabY = dy - .39f * vertical
        return when {
            tabX * tabX + dy * dy < .026f -> random(column + horizontal, row)
            dx * dx + tabY * tabY < .026f -> random(column, row + vertical)
            else -> random(column, row)
        }
    }

    private fun weave(x: Float, y: Float): Float {
        val column = floor(x).toInt()
        val row = floor(y).toInt()
        val dx = x - column
        val dy = y - row
        val horizontal = (column + row) and 1 == 0
        val strand = if (horizontal) dy else dx
        val cross = if (horizontal) dx else dy
        return .76f * abs(fraction(strand * 3f) * 2f - 1f) + .24f * abs(cross * 2f - 1f)
    }

    private fun fraction(value: Float) = value - floor(value)

    private fun honeycomb(x: Float, y: Float): Float {
        // The nearest centre on a triangular lattice determines the hexagonal cell.
        val row = floor(y / .8660254f).toInt()
        val offset = (row and 1) * .5f
        val nextOffset = .5f - offset
        val column = (x - offset).roundToInt()
        val nextColumn = (x - nextOffset).roundToInt()
        val dx = x - column - offset
        val nextDx = x - nextColumn - nextOffset
        val dy = y - row * .8660254f
        val nextDy = dy - .8660254f
        return if (dx * dx + dy * dy < nextDx * nextDx + nextDy * nextDy) {
            random(column, row)
        } else random(nextColumn, row + 1)
    }

    private fun noise(x: Float, y: Float): Float {
        val column = floor(x).toInt()
        val row = floor(y).toInt()
        val dx = smooth(x - column)
        val dy = smooth(y - row)
        val top = (1f - dx) * random(column, row) + dx * random(column + 1, row)
        val bottom = (1f - dx) * random(column, row + 1) + dx * random(column + 1, row + 1)
        return top + (bottom - top) * dy
    }

    private fun random(x: Int, y: Int): Float {
        val hash = transitionNoise(x, y) * 0x85ebca6b.toInt()
        return ((hash xor (hash ushr 16)) and 65535) / 65535f
    }

    private fun smooth(value: Float) = value * value * (3f - 2f * value)
}