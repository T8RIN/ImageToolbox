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

@file:OptIn(UnstableApi::class)

package com.t8rin.imagetoolbox.feature.video_tools.data.repair

import androidx.annotation.OptIn
import androidx.media3.common.util.ParsableBitArray
import androidx.media3.common.util.UnstableApi
import kotlin.math.abs

internal class AacFrames(
    val channels: Int,
    val averageSize: Int
) {
    fun split(data: ByteArray): List<Int> {
        if (channels !in 1..2 || averageSize !in 4..768 * channels) return emptyList()
        val bits = ParsableBitArray(data)
        if (!bits.startsFrame(0, channels)) return emptyList()

        // MP4 carries raw AAC without ADTS lengths. Check both sides of each boundary
        // and prefer the size closest to the reference if payload bits look like a header.
        val sizes = mutableListOf<Int>()
        val minimum = maxOf(4, averageSize / 3)
        val maximum = minOf(768 * channels, averageSize * 2 - 1)
        var start = 0
        var regular = 0
        while (start < data.size) {
            // A cut through a CBR packet may coincidentally leave ID_END in its payload.
            val tail = regular >= 4 && data.size - start < averageSize * 2
            if (tail && data.size - start < averageSize - 1) break
            val target = start + averageSize
            var next = -1
            for (end in start + minimum..minOf(start + maximum, data.size)) {
                if (next >= 0 && end - target >= abs(next - target)) break
                if (!data.endsFrame(end)) continue
                if (end == data.size || bits.startsFrame(end, channels)) {
                    next = end
                } else if (tail && abs(end - target) <= 1 && data.size - end < minimum) {
                    // Only the element tag of the next header may be left.
                    if (data[end].toInt() shr 1 == (channels - 1) shl 4) next = end
                }
            }
            if (next < 0) {
                if (sizes.size >= 2 && data.size - start < maximum) break
                return emptyList()
            }
            sizes.add(next - start)
            regular = if (abs(next - target) <= 1) regular + 1 else 0
            start = next
        }
        return sizes
    }

    companion object {
        fun detect(data: ByteArray): AacFrames? {
            if (data.isEmpty()) return null
            val channels = (data.first().toInt() shr 5) + 1
            val bits = ParsableBitArray(data)
            if (channels !in 1..2 || !bits.startsFrame(0, channels)) return null

            val sizes = mutableListOf<Int>()
            var start = 0
            for (end in 4..data.size) {
                if (end - start > 768 * channels) return null
                if (!data.endsFrame(end)) continue
                if (end < data.size && !bits.startsFrame(end, channels)) continue
                sizes.add(end - start)
                start = end
                if (sizes.size == 32) break
            }
            if (sizes.size < 4) return null
            sizes.sort()
            val frames = AacFrames(channels, sizes[sizes.size / 2])
            return frames.takeIf { it.split(data).size >= 4 }
        }
    }
}

private fun ByteArray.endsFrame(end: Int): Boolean {
    // ID_END (111) and up to seven zero bits to reach the next byte.
    val tail = (this[end - 2].toInt() shl 8) or (this[end - 1].toInt() and 255)
    val padding = tail.countTrailingZeroBits()
    return padding < 8 && (tail ushr padding) and 7 == 7
}

private fun ParsableBitArray.startsFrame(start: Int, channels: Int): Boolean {
    if (data.size - start < 4) return false
    position = start * 8
    // First single channel or channel pair, element_instance_tag = 0.
    if (readBits(7) != (channels - 1) shl 4) return false
    val commonWindow = channels == 2 && readBit()
    if (!commonWindow) skipBits(8) // global_gain
    if (readBit()) return false // ics_reserved_bit
    val short = readBits(2) == 2
    skipBit()
    val bands = readBits(if (short) 4 else 6)
    val groups = if (short) {
        8 - readBits(7).countOneBits()
    } else {
        if (bands > 51 || readBit()) return false // No prediction in AAC LC.
        1
    }
    if (commonWindow) {
        val mask = readBits(2)
        val count = if (mask == 1) bands * groups else 0
        if (mask == 3 || bitsLeft() < count + 8) return false
        skipBits(count + 8)
    }

    if (bands == 0) {
        if (bitsLeft() < 6 || readBits(3) != 0) return false
        if (commonWindow) {
            if (bitsLeft() < 14) return false
            skipBits(8)
            if (readBits(3) != 0) return false
        }
        return readBits(3) >= 6 // ID_FIL or ID_END
    }

    // Every section must end within its window group and cover all bands.
    val width = if (short) 3 else 5
    val escape = (1 shl width) - 1
    repeat(groups) {
        var remaining = bands
        while (remaining > 0) {
            if (bitsLeft() < 4) return false
            val book = readBits(4)
            if (book == 12 || channels == 1 && book >= 14) return false
            var length = 0
            do {
                if (bitsLeft() < width) return false
                val increment = readBits(width)
                length += increment
                if (length > remaining) return false
            } while (increment == escape)
            if (length == 0) return false
            remaining -= length
        }
    }
    return true
}