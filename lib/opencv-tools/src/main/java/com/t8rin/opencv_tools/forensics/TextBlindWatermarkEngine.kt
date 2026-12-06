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

package com.t8rin.opencv_tools.forensics

import java.security.SecureRandom

/**
 * Pure Kotlin port of guofei9987/text_blind_watermark (v0.4.2) + crypt_tool.
 * Compatible with Python `TextBlindWatermark(pwd=...)` using zero-width chars U+2060 and U+FEFF,
 * with fallback extraction for deprecated U+200C format.
 */
object TextBlindWatermarkEngine {

    private const val CHR_0 = '\u2060'
    private const val CHR_1 = '\uFEFF'
    private const val CHR_DEPRECATED = '\u200C'

    private class Lcg(private var state: Long) {
        private val a = 1664525L
        private val c = 1013904223L
        private val mask = (2L shl 30) - 1L // 0x7FFFFFFF

        fun next(): Long {
            state = (a * state + c) and mask
            return state
        }

        fun nextU8(): Int = (next() % 256L).toInt()

        companion object {
            fun fromSeed(seed: ByteArray): Lcg {
                var acc = 0L
                for (b in seed) {
                    acc = (acc * 31L + (b.toInt() and 0xFF)) and 0xFFFFFFFFL
                }
                return Lcg(acc)
            }
        }
    }

    private fun xorBytes(data: ByteArray, password: ByteArray): ByteArray {
        val rng = Lcg.fromSeed(password)
        return ByteArray(data.size) { i ->
            ((data[i].toInt() and 0xFF) xor rng.nextU8()).toByte()
        }
    }

    fun embed(
        coverText: String,
        watermark: String,
        password: String,
        atIndex: Int? = null,
        randomPosition: Boolean = false
    ): String {
        val clean = remove(coverText)
        val encrypted = xorBytes(
            watermark.toByteArray(Charsets.UTF_8),
            password.toByteArray(Charsets.UTF_8)
        )
        val hidden = buildString(encrypted.size * 8) {
            for (b in encrypted) {
                val v = b.toInt() and 0xFF
                for (bitIdx in 7 downTo 0) {
                    append(if (((v ushr bitIdx) and 1) == 0) CHR_0 else CHR_1)
                }
            }
        }
        val idx = when {
            atIndex != null -> atIndex.coerceIn(0, clean.length)
            randomPosition && clean.isNotEmpty() -> SecureRandom().nextInt(clean.length + 1)
            else -> clean.length
        }
        return clean.substring(0, idx) + hidden + clean.substring(idx)
    }

    fun extract(
        textWithWatermark: String,
        password: String
    ): String? {
        val bits = ArrayList<Int>()
        var foundLeft = false
        for (c in textWithWatermark) {
            if (c == CHR_0 || c == CHR_1) {
                foundLeft = true
                bits.add(if (c == CHR_0) 0 else 1)
            } else if (foundLeft) {
                break
            }
        }

        if (bits.size >= 8) {
            val byteCount = bits.size / 8
            val encrypted = ByteArray(byteCount) { i ->
                var acc = 0
                for (b in 0 until 8) {
                    acc = (acc shl 1) or bits[i * 8 + b]
                }
                acc.toByte()
            }
            val decrypted = xorBytes(encrypted, password.toByteArray(Charsets.UTF_8))
            return decrypted.toString(Charsets.UTF_8)
        }

        return extractDeprecated(textWithWatermark)
    }

    private fun extractDeprecated(textEmbed: String): String? {
        if (!textEmbed.contains(CHR_DEPRECATED)) return null
        val bin = StringBuilder()
        var idx = 0
        while (idx < textEmbed.length) {
            if (textEmbed[idx] != CHR_DEPRECATED) {
                idx++
                bin.append('0')
            } else {
                idx += 2
                bin.append('1')
            }
        }
        val firstOne = bin.indexOf('1')
        val lastOne = bin.lastIndexOf('1')
        if (firstOne < 0 || lastOne <= firstOne) return null
        val payload = bin.substring(firstOne + 1, lastOne)
        val byteCount = payload.length / 8
        if (byteCount == 0) return null
        val bytes = ByteArray(byteCount) { i ->
            payload.substring(i * 8, i * 8 + 8).toInt(2).toByte()
        }
        return bytes.toString(Charsets.UTF_8)
    }

    fun remove(text: String): String = buildString(text.length) {
        for (c in text) {
            if (c != CHR_0 && c != CHR_1 && c != CHR_DEPRECATED) {
                append(c)
            }
        }
    }
}
