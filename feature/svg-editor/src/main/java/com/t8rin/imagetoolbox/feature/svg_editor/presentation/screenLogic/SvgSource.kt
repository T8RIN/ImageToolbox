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

package com.t8rin.imagetoolbox.feature.svg_editor.presentation.screenLogic

import java.nio.ByteBuffer
import java.nio.CharBuffer
import java.nio.charset.Charset

private val declaredEncoding = Regex("""^<\?xml\s[^?>]*?\bencoding\s*=\s*["']([^"']+)["']""")

private fun String.svgCharset(): Charset = declaredEncoding.find(this)
    ?.groupValues?.get(1)?.let(Charset::forName) ?: Charsets.UTF_8

internal fun decodeSvgSource(bytes: ByteArray): String {
    fun startsWith(vararg prefix: Int) = bytes.size >= prefix.size &&
            prefix.indices.all { (bytes[it].toInt() and 0xff) == prefix[it] }

    val charset = when {
        startsWith(0, 0, 0xfe, 0xff) || startsWith(0, 0, 0, 0x3c) -> charset("UTF-32BE")
        startsWith(0xff, 0xfe, 0, 0) || startsWith(0x3c, 0, 0, 0) -> charset("UTF-32LE")
        startsWith(0xfe, 0xff) || startsWith(0, 0x3c) -> Charsets.UTF_16BE
        startsWith(0xff, 0xfe) || startsWith(0x3c, 0) -> Charsets.UTF_16LE
        startsWith(0x3c, 0x3f) -> {
            val headerSize = bytes.indexOf('>'.code.toByte()) + 1
            String(bytes, 0, headerSize, Charsets.ISO_8859_1).svgCharset()
        }

        else -> Charsets.UTF_8
    }
    return charset.newDecoder().decode(ByteBuffer.wrap(bytes)).toString().removePrefix("\uFEFF")
}

internal fun String.encodeSvgSource(): ByteArray {
    val source = removePrefix("\uFEFF")
    val buffer = source.svgCharset().newEncoder().encode(CharBuffer.wrap(source))
    return ByteArray(buffer.remaining()).also { buffer.get(it) }
}