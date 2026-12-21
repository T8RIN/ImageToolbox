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

package com.t8rin.neural_tools.diffusion

import org.json.JSONObject
import java.io.File

internal class ClipBpeTokenizer(directory: File) {
    private val vocabulary = JSONObject(directory.resolve("vocab.json").readText())
    private val ranks = directory.resolve("merges.txt").readLines()
        .drop(1).withIndex().associate { it.value to it.index }

    private val bytes = run {
        var next = 256
        Array(256) {
            when (it) {
                in 33..126, in 161..172, in 174..255 -> it
                else -> next++
            }.toChar().toString()
        }
    }

    fun encode(text: String, task: IntRange = IntRange.EMPTY): FloatArray {
        val ids = FloatArray(77) { 49407f }
        ids[0] = 49406f
        var index = 1
        val limit = ids.lastIndex - task.count()
        tokens@ for (match in token.findAll(text.lowercase())) {
            val parts = match.value.toByteArray().map { bytes[it.toInt() and 255] }.toMutableList()
            parts[parts.lastIndex] += "</w>"
            while (parts.size > 1) {
                val pair = parts.zipWithNext()
                    .minByOrNull { [a, b] -> ranks["$a $b"] ?: Int.MAX_VALUE } ?: break
                if ("${pair.first} ${pair.second}" !in ranks) break
                var i = 0
                while (i < parts.lastIndex) {
                    if (parts[i] == pair.first && parts[i + 1] == pair.second) {
                        parts[i] = pair.first + pair.second
                        parts.removeAt(i + 1)
                    }
                    i++
                }
            }
            for (part in parts) {
                ids[index++] = vocabulary.getInt(part).toFloat()
                if (index == limit) break@tokens
            }
        }
        for (id in task) ids[index++] = id.toFloat()
        return ids
    }

    private companion object {
        val token = Regex("""'s|'t|'re|'ve|'m|'ll|'d|\p{L}+|\p{N}|[^\s\p{L}\p{N}]+""")
    }
}