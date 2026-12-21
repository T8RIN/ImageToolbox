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

package com.t8rin.neural_tools.diffusion.dit

import android.util.JsonReader
import com.t8rin.neural_tools.diffusion.DiffusionModel
import java.io.File
import java.text.Normalizer

internal class QwenTokenizer(directory: File) {

    private val vocabulary = HashMap<String, Long>(200_000)

    init {
        JsonReader(directory.resolve("tokenizer/tokenizer.json").bufferedReader()).use { reader ->
            reader.beginObject()
            while (reader.nextName() != "model") reader.skipValue()
            reader.beginObject()
            while (reader.nextName() != "vocab") reader.skipValue()
            reader.beginObject()
            while (reader.hasNext()) vocabulary[reader.nextName()] = reader.nextLong()
        }
    }

    fun encode(model: DiffusionModel, prompt: String, edit: Boolean): LongArray {
        val tokens = mutableListOf<Long>()
        val qwen = model == DiffusionModel.QwenImage || model == DiffusionModel.QwenImageTurbo
        val klein = model == DiffusionModel.Flux2Klein4B || model == DiffusionModel.Flux2Klein9B
        if (qwen || model == DiffusionModel.Krea2Turbo) {
            tokens += START
            tokens.append(
                if (qwen) "system\nComprehend and analyze the provided prompt."
                else "system\nDescribe the image by detailing the color, shape, size, texture, " +
                        "quantity, text, spatial relationships of the objects and background:"
            )
            tokens += END
            tokens.append("\n")
        }
        tokens += START
        tokens.append("user\n")
        if (qwen && edit) {
            tokens.append("Picture 1: ")
            tokens += listOf(151652L, IMAGE, 151653L)
        }
        tokens.append(Normalizer.normalize(prompt, Normalizer.Form.NFC), limit = 500)
        tokens += END
        tokens.append("\n")
        tokens += START
        tokens.append("assistant\n")
        if (klein || model == DiffusionModel.ZImageTurbo) {
            tokens += 151667L
            tokens.append(if (klein) "\n\n" else "\n")
            if (klein) {
                tokens += 151668L
                tokens.append("\n\n")
            }
        }
        val length = when {
            klein -> 512
            model == DiffusionModel.Flux3Klein -> (tokens.size + 79) / 80 * 80
            else -> tokens.size
        }
        return LongArray(length) { tokens.getOrNull(it) ?: PAD }
    }

    private fun MutableList<Long>.append(text: String, limit: Int = Int.MAX_VALUE) {
        for (match in token.findAll(text)) {
            val parts = match.value.toByteArray().map { bytes[it.toInt() and 255] }.toMutableList()
            // In the Qwen vocabulary the ID of a merged token is its BPE rank.
            while (parts.size > 1) {
                var best = Long.MAX_VALUE
                var index = -1
                for (i in 0 until parts.lastIndex) {
                    val rank = vocabulary[parts[i] + parts[i + 1]] ?: continue
                    if (rank < best) {
                        best = rank
                        index = i
                    }
                }
                if (index == -1) break
                parts[index] += parts.removeAt(index + 1)
            }
            for (part in parts) {
                add(vocabulary.getValue(part))
                if (size >= limit) return
            }
        }
    }

    companion object {
        const val PAD = 151643L
        const val IMAGE = 151655L
        private const val START = 151644L
        private const val END = 151645L
        private val token = Regex(
            """(?i:'s|'t|'re|'ve|'m|'ll|'d)|[^\r\n\p{L}\p{N}]?\p{L}+|\p{N}| ?[^\s\p{L}\p{N}]+[\r\n]*|\s*[\r\n]+|\s+(?!\S)|\s+"""
        )
        private val bytes = run {
            var next = 256
            Array(256) {
                when (it) {
                    in 33..126, in 161..172, in 174..255 -> it
                    else -> next++
                }.toChar().toString()
            }
        }
    }
}