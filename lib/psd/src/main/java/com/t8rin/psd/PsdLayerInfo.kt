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

package com.t8rin.psd

import android.graphics.Color
import android.graphics.Path
import android.graphics.Rect
import androidx.core.graphics.ColorUtils
import java.nio.ByteBuffer
import kotlin.math.abs
import kotlin.math.round
import kotlin.math.roundToInt

internal class PsdLayerInfo {
    var name = ""
    var user: PsdDocument.Mask? = null
    var vector: PsdDocument.Mask? = null
    var mask: Rect? = null
    var maskDefault = 0
    var maskInverted = false
    var maskDensity = 255
    var maskFeather = 0.0
    var vectorDensity = 255
    var vectorFeather = 0.0
    var combinedMask = false
    var realMask = false
    var artboard: Rect? = null
    var referenceX = 0.0
    var referenceY = 0.0
    var background = Color.TRANSPARENT
    var isText = false
    var path: Path? = null
    var effects: PsdDescriptor? = null
    var fillOpacity = 255
    var section = 0
    var adjustmentKey: String? = null
    var adjustment: PsdAdjustment? = null
    var smartObject: PsdDescriptor? = null
    var ranges: PsdBlendRanges? = null
    var vectorStroke: PsdDescriptor? = null
    var fillStyle: PsdDescriptor? = null
    var groupBlend: String? = null
    var restrictedChannels = emptyList<Int>()
    var transparencyShapesLayer = true
    private var legacyOverlay: Int? = null
    val overlay: Int?
        get() {
            val style = effects ?: return legacyOverlay
            if (!style.flag("masterFXSwitch", true)) return null
            val fill = style.child("SoFi") ?: return null
            if (!fill.flag("enab")) return null
            val alpha = (fill.number("Opct", 100.0).coerceIn(0.0, 100.0) * 255 / 100).roundToInt()
            return ColorUtils.setAlphaComponent(fill.color() ?: return null, alpha)
        }

    fun canTint(): Boolean {
        if (fillOpacity != 255 && !blendInterior || !transparencyShapesLayer) return false
        val style = effects ?: return true
        val mode = style.child("SoFi")?.text("Md  ")
        return (mode == null || mode == "Nrml") && style.child("GrFl")?.flag("enab") != true &&
                style.child("patternFill")?.flag("enab") != true &&
                style.list("gradientFillMulti").none { it.flag("enab") } &&
                style.list("solidFillMulti").isEmpty()
    }

    var blendClipped = true
    var blendInterior = false

    fun read(key: String, data: ByteBuffer, width: Int, height: Int, mode: Int) {
        when (key) {
            "artb", "artd", "abdd" -> {
                val board = PsdDescriptor.read(data) ?: return
                val bounds = board.child("artboardRect") ?: return
                artboard = Rect(
                    bounds.number("Left").roundToInt(), bounds.number("Top ").roundToInt(),
                    bounds.number("Rght").roundToInt(), bounds.number("Btom").roundToInt()
                )
                background = when (board.number("artboardBackgroundType").toInt()) {
                    1 -> Color.WHITE
                    2 -> Color.BLACK
                    4 -> board.color() ?: Color.TRANSPARENT
                    else -> Color.TRANSPARENT
                }
            }

            "fxrp" -> if (data.remaining() >= 16) {
                referenceX = data.double.takeIf { it.isFinite() } ?: 0.0
                referenceY = data.double.takeIf { it.isFinite() } ?: 0.0
            }

            "luni" -> if (data.remaining() >= 4) {
                val length = data.int
                if (length in 1..data.remaining() / 2) {
                    name = ByteArray(length * 2).also(data::get).toString(Charsets.UTF_16BE)
                        .trimEnd('\u0000')
                }
            }

            "vstk" -> vectorStroke = PsdDescriptor.read(data)?.takeIf { it.flag("strokeEnabled") }
            "SoCo", "GdFl", "PtFl" -> fillStyle = PsdDescriptor.read(data)
            "SoLd", "SoLE" -> if (data.remaining() >= 12 && data.int == 0x736f4c44) {
                smartObject = PsdDescriptor.read(data, effects = true)
            }

            "brst" -> if (data.remaining() <= 56 * 4) {
                restrictedChannels = List(data.remaining() / 4) { data.int }.filter { it in 0..2 }
            }

            "tsly" -> transparencyShapesLayer = data.get().toInt() != 0
            "clbl" -> blendClipped = data.get().toInt() != 0
            "infx" -> blendInterior = data.get().toInt() != 0
            "iOpa" -> fillOpacity = data.get().toInt() and 255
            "lsct", "lsdk" -> if (data.remaining() >= 4) {
                section = data.int
                if (data.remaining() >= 8 && data.int == 0x3842494d) {
                    groupBlend = ByteArray(4).also(data::get).decodeToString()
                }
            }
            "lfx2", "lmfx", "lfxs" -> PsdDescriptor.read(data, effects = true)?.let {
                effects = it
            }

            "lrFX" -> legacyOverlay = data.colorOverlay()
            "vmsk", "vsms" -> path = data.vectorMask(width, height)
            else -> PsdAdjustment.read(key, data, mode)?.let {
                adjustment = it
                adjustmentKey = key
            }
        }
    }

    private fun ByteBuffer.colorOverlay(): Int? {
        if (remaining() < 4) return null
        position(4)
        while (remaining() >= 12) {
            int // 8BIM
            val key = int
            val size = int
            if (size !in 0..remaining()) return null
            val start = position()
            if (key == 0x736f6669 && size >= 24 && get(start + 23).toInt() != 0 &&
                getShort(start + 12).toInt() == 0
            ) {
                fun component(offset: Int) = get(start + offset).toInt() and 255
                return Color.argb(component(22), component(14), component(16), component(18))
            }
            position(start + size)
        }
        return null
    }

    private fun ByteBuffer.vectorMask(width: Int, height: Int): Path? {
        if (remaining() < 8 || int != 3) return null
        val flags = int
        if (flags and 4 != 0) return null
        val path = Path()
        path.fillType = Path.FillType.EVEN_ODD
        if (flags and 1 != 0) path.toggleInverseFillType()

        // Each knot has incoming, anchor and outgoing points in signed 8.24 format.
        fun coordinate(offset: Int, extent: Int): Float {
            val value = getInt(offset) * (extent / 16777216.0)
            // A truncated 8.24 coordinate can land just short of a pixel boundary.
            val nearest = round(value)
            return if (abs(value - nearest) < extent / 16777216.0) {
                nearest.toFloat()
            } else value.toFloat()
        }

        fun x(offset: Int) = coordinate(offset + 4, width)
        fun y(offset: Int) = coordinate(offset, height)
        fun curve(from: Int, to: Int) {
            if (getLong(from + 8) == getLong(from + 16) && getLong(to) == getLong(to + 8)) {
                path.lineTo(x(to + 8), y(to + 8))
            } else {
                path.cubicTo(x(from + 16), y(from + 16), x(to), y(to), x(to + 8), y(to + 8))
            }
        }

        var filled = false
        var subtract = false
        var additive = true
        var contours = 0
        while (remaining() >= 26) {
            val type = short.toInt()
            val count = short.toInt() and 65535
            val operation = short.toInt()
            position(position() + 20)
            if (type == 8) filled = count == 1
            if (type != 0 && type != 3 || count == 0) continue
            if (count > remaining() / 26) return null
            contours++
            if (operation != 1) additive = false
            if (path.isEmpty) subtract = operation == 2
            val first = position() + 2
            path.moveTo(x(first + 8), y(first + 8))
            var previous = first
            repeat(count - 1) {
                curve(previous, previous + 26)
                previous += 26
            }
            // An open subpath is implicitly closed for fills, but not for strokes.
            if (type == 0) {
                curve(previous, first)
                path.close()
            }
            position(position() + count * 26)
        }
        if (additive && contours > 1) {
            path.fillType =
                if (flags and 1 == 0) Path.FillType.WINDING else Path.FillType.INVERSE_WINDING
        }
        if (filled && subtract) path.toggleInverseFillType()
        if (path.isEmpty && filled) path.addRect(
            0f,
            0f,
            width.toFloat(),
            height.toFloat(),
            Path.Direction.CW
        )
        return path.takeUnless { it.isEmpty }
    }
}