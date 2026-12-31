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

package com.t8rin.collages.layout.catalog

import android.util.JsonReader
import android.util.JsonToken
import com.t8rin.collages.model.MaskPath
import org.json.JSONArray
import org.json.JSONObject
import java.io.DataInputStream

internal class SlotIndices {
    var nextShape = 0
    var nextMask = 0
}

internal fun JsonReader.readCollageLayout(indices: SlotIndices): CollageLayoutDefinition {
    var id: String? = null
    val slots = mutableListOf<CollageLayoutDefinition.Slot>()
    var parameters: FloatArray? = null
    var inset = Float.POSITIVE_INFINITY
    beginObject()
    while (hasNext()) {
        when (nextName()) {
            "id" -> id = nextString()
            "slots" -> {
                beginArray()
                while (hasNext()) slots.add(readSlot(indices))
                endArray()
            }

            "parameters" -> parameters = floats()
            "inset" -> inset = nextDouble().toFloat()
            else -> error("Unknown layout field")
        }
    }
    endObject()
    return CollageLayoutDefinition(checkNotNull(id), slots, parameters, inset)
}

internal fun JsonReader.readCollageMasks(): JSONArray = value() as JSONArray

internal fun DataInputStream.readCollageShapes(): List<FloatArray> = List(readInt()) {
    val coordinates = readCoordinates(readInt())
    FloatArray(coordinates.size) { Float.fromBits(coordinates[it]) }
}

internal fun DataInputStream.readMaskPaths(): List<MaskPath> = List(readInt()) {
    val commands = ByteArray(readInt()).also { readFully(it) }
    val size = commands.sumOf { it.coordinateCount() }
    val coordinates = readCoordinates(size, commands)
    MaskPath(commands, FloatArray(size) { (coordinates[it] / 10000.0).toFloat() })
}

private fun Byte.coordinateCount(): Int = when (toInt().toChar()) {
    'M', 'L' -> 2
    'Q' -> 4
    'C' -> 6
    'Z' -> 0
    else -> error("Invalid mask command")
}

// Each coordinate is a ZigZag-encoded delta from the previous value on the same axis.
private fun DataInputStream.readCoordinates(size: Int, commands: ByteArray? = null): IntArray {
    val values = IntArray(size)
    for (index in values.indices) {
        var encoded = 0
        var shift = 0
        do {
            val byte = readUnsignedByte()
            encoded = encoded or ((byte and 127) shl shift)
            shift += 7
        } while (byte >= 128)
        values[index] = (encoded ushr 1) xor -(encoded and 1)
    }
    if (commands != null) {
        // Undo the extra delta between consecutive cubic control points.
        var offset = 0
        var previousCubic = false
        for (command in commands) {
            val cubic = command.toInt().toChar() == 'C'
            if (cubic) {
                val start = if (previousCubic) offset else offset + 2
                for (index in start until offset + 6) values[index] += values[index - 2]
            }
            offset += command.coordinateCount()
            previousCubic = cubic
        }
    }
    for (index in 2 until size) values[index] += values[index - 2]
    return values
}

private fun JsonReader.readSlot(indices: SlotIndices): CollageLayoutDefinition.Slot {
    var bounds: FloatArray? = null
    var shape = -1
    var edges: IntArray? = null
    var xHandles = emptyList<Int>()
    var yHandles = emptyList<Int>()
    var mask = -1
    var properties: JSONObject? = null
    beginObject()
    while (hasNext()) {
        when (val name = nextName()) {
            "bound" -> bounds = floats()
            "shape" -> {
                shape = indices.nextShape + nextInt()
                indices.nextShape = shape + 1
            }

            "edges" -> edges = integers().toIntArray()
            "xHandles" -> xHandles = integers()
            "yHandles" -> yHandles = integers()
            "mask" -> {
                mask = indices.nextMask + nextInt()
                indices.nextMask = mask + 1
            }

            else -> {
                val target = properties ?: JSONObject().also { properties = it }
                target.put(name, value())
            }
        }
    }
    endObject()
    return CollageLayoutDefinition.Slot(
        bounds = checkNotNull(bounds), shape = shape, edges = edges,
        xHandles = xHandles, yHandles = yHandles, mask = mask, properties = properties
    )
}

private fun JsonReader.floats(): FloatArray {
    val result = mutableListOf<Float>()
    beginArray()
    while (hasNext()) result.add(nextDouble().toFloat())
    endArray()
    return result.toFloatArray()
}

private fun JsonReader.integers(): List<Int> {
    val result = mutableListOf<Int>()
    beginArray()
    while (hasNext()) result.add(nextInt())
    endArray()
    return result
}

private fun JsonReader.value(): Any = when (peek()) {
    JsonToken.BEGIN_OBJECT -> JSONObject().apply {
        beginObject()
        while (hasNext()) put(nextName(), value())
        endObject()
    }

    JsonToken.BEGIN_ARRAY -> JSONArray().apply {
        beginArray()
        while (hasNext()) put(value())
        endArray()
    }

    JsonToken.STRING -> nextString()
    JsonToken.NUMBER -> nextDouble()
    JsonToken.BOOLEAN -> nextBoolean()
    JsonToken.NULL -> {
        nextNull()
        JSONObject.NULL
    }

    else -> error("Unexpected catalog token: ${peek()}")
}