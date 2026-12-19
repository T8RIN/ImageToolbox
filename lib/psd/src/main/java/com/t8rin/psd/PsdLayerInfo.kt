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
import java.nio.ByteBuffer
import kotlin.math.roundToInt

internal class PsdLayerInfo {
    var mask: Rect? = null
    var maskDefault = 0
    var maskInverted = false
    var path: Path? = null
    var fill: Int? = null
    var stroke: Stroke? = null
    var overlay: Int? = null
    var blendClipped = true
    var blendInterior = false

    fun read(key: String, data: ByteBuffer, width: Int, height: Int) {
        when (key) {
            "clbl" -> blendClipped = data.get().toInt() != 0
            "infx" -> blendInterior = data.get().toInt() != 0
            "SoCo" -> fill = data.solidColor()
            "lfx2" -> stroke = data.outsideStroke()
            "lrFX" -> overlay = data.colorOverlay()
            "vmsk", "vsms" -> path = data.vectorMask(width, height)
        }
    }

    class Stroke(val color: Int, val size: Double)

    // Only apply a single, opaque, solid RGB outside stroke in normal blend mode.
    private fun ByteBuffer.outsideStroke(): Stroke? {
        val descriptor = String(array(), arrayOffset(), limit(), Charsets.ISO_8859_1)
        val start = descriptor.indexOf("FrFXObjc")
        if (start < 0 || "masterFXSwitchbool\u0000" in descriptor) return null
        val end = descriptor.indexOf("Clr Objc", start)
        if (end < 0 || descriptor.indexOf("Objc", start + 8) != end + 4) return null
        val stroke = descriptor.substring(start, end)
        if ("enabbool\u0001" !in stroke || "OutF" !in stroke ||
            "SClr" !in stroke || "Nrml" !in stroke
        ) return null

        fun unit(key: String): Double? {
            val index = stroke.indexOf(key)
            if (index < 0 || index + key.length + 8 > stroke.length) return null
            return getDouble(start + index + key.length)
        }

        if (unit("OpctUntF#Prc") != 100.0) return null
        val size = unit("Sz  UntF#Pxl") ?: return null
        if (size !in 1.0..250.0) return null
        val rgb = descriptor.indexOf("RGBC", end)
        if (rgb !in end..end + 32) return null
        position(rgb)
        val color = slice().solidColor() ?: return null
        return Stroke(color, size)
    }

    // An RGB solid fill descriptor stores each component as a double.
    private fun ByteBuffer.solidColor(): Int? {
        var red: Int? = null
        var green: Int? = null
        var blue: Int? = null
        for (i in 0..limit() - 16) {
            if (getInt(i + 4) != 0x646f7562) continue // doub
            val value = getDouble(i + 8)
            if (!value.isFinite()) continue
            val component = value.roundToInt().coerceIn(0, 255)
            when (getInt(i)) {
                0x52642020 -> red = component // Rd
                0x47726e20 -> green = component // Grn
                0x426c2020 -> blue = component // Bl
            }
            if (red != null && green != null && blue != null) return Color.rgb(red, green, blue)
        }
        return null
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
        fun x(offset: Int) = getInt(offset + 4) / 16777216f * width
        fun y(offset: Int) = getInt(offset) / 16777216f * height
        fun curve(from: Int, to: Int) {
            path.cubicTo(x(from + 16), y(from + 16), x(to), y(to), x(to + 8), y(to + 8))
        }

        while (remaining() >= 26) {
            val type = short.toInt()
            val count = short.toInt() and 65535
            position(position() + 22)
            if (type != 0 || count == 0) continue
            if (count > remaining() / 26) return null
            val first = position() + 2
            path.moveTo(x(first + 8), y(first + 8))
            var previous = first
            repeat(count - 1) {
                curve(previous, previous + 26)
                previous += 26
            }
            curve(previous, first)
            path.close()
            position(position() + count * 26)
        }
        return path.takeUnless { it.isEmpty }
    }
}