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

package com.t8rin.imagetoolbox.core.utils

data class LogLineReference(
    val number: Int,
    val start: Long,
    val end: Long,
    internal val generation: Long
) {
    val key: String get() = "$number:$start:$end"
}

class LogLinesSnapshot internal constructor(
    internal val ends: LogPositions = LogPositions(),
    internal val matches: LogPositions? = null,
    internal val query: String = "",
    internal val endOffset: Long = 0L,
    internal val generation: Long = 0L,
    internal val complete: Boolean = true
) {
    val lines: List<LogLineReference> = object : AbstractList<LogLineReference>() {
        override val size: Int get() = matches?.size ?: ends.size

        override fun get(index: Int): LogLineReference {
            val line = matches?.get(index)?.toInt() ?: index
            return LogLineReference(
                number = line + 1,
                start = if (line == 0) 0 else ends[line - 1] + 1,
                end = ends[line],
                generation = generation
            )
        }
    }

    companion object {
        val Empty = LogLinesSnapshot()
    }
}

// One bit per delimiter. Resolve byte offsets only for the rows the list actually displays.
internal class LogPositions private constructor(
    private val blocks: MutableList<Block>,
    size: Int
) {
    constructor() : this(mutableListOf(), 0)

    var size: Int = size
        private set

    private class Block(val offset: Long, val firstIndex: Int, val bits: LongArray)

    fun copyForAppend(): LogPositions {
        val copy = blocks.toMutableList()
        if (copy.isNotEmpty()) {
            val last = copy.last()
            copy[copy.lastIndex] = Block(last.offset, last.firstIndex, last.bits.copyOf())
        }
        return LogPositions(copy, size)
    }

    fun add(position: Long) {
        val bit = (position % BLOCK_SIZE).toInt()
        val offset = position - bit
        val last = blocks.lastOrNull()
        val block = if (last?.offset == offset) last else {
            Block(offset, size, LongArray(BLOCK_SIZE / Long.SIZE_BITS)).also(blocks::add)
        }
        val word = bit / Long.SIZE_BITS
        block.bits[word] = block.bits[word] or (1L shl (bit % Long.SIZE_BITS))
        size++
    }

    operator fun get(index: Int): Long {
        if (index !in 0 until size) throw IndexOutOfBoundsException(index.toString())
        val result = blocks.binarySearchBy(index) { it.firstIndex }
        val block = blocks[if (result >= 0) result else -result - 2]
        var remaining = index - block.firstIndex
        block.bits.forEachIndexed { word, bits ->
            val count = bits.countOneBits()
            if (remaining < count) {
                var value = bits
                repeat(remaining) { value = value and (value - 1) }
                return block.offset + word * Long.SIZE_BITS + value.countTrailingZeroBits()
            }
            remaining -= count
        }
        error("Missing log position")
    }

    private companion object {
        const val BLOCK_SIZE = 8192
    }
}