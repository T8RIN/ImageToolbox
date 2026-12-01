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

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test
import java.nio.charset.UnmappableCharacterException

class SvgSourceTest {

    @Test
    fun incompleteUtf8SourceCanBeOpenedAndFixed() {
        val source = "<svg><!-- 作品 --><text>☀"
        assertEquals(source, decodeSvgSource(("\uFEFF" + source).encodeToByteArray()))

        val edited = source + "</text></svg>"
        assertArrayEquals(edited.encodeToByteArray(), edited.encodeSvgSource())
    }

    @Test
    fun utf16ByteOrderMarkStaysOutOfTheEditor() {
        val source = """<?xml version="1.0" encoding="UTF-16"?><svg><text>☀</text></svg>"""
        val bytes = ("\uFEFF" + source).toByteArray(Charsets.UTF_16LE)
        val opened = decodeSvgSource(bytes)
        assertEquals(source, opened)

        val edited = opened.replace('☀', '☂')
        assertEquals(edited, edited.encodeSvgSource().toString(Charsets.UTF_16))
    }

    @Test
    fun editsUseTheEncodingFromTheCurrentDeclaration() {
        val source =
            """<?xml version='1.0' encoding='windows-1251'?><svg><text>Привет</text></svg>"""
        val bytes = source.toByteArray(charset("windows-1251"))
        assertEquals(source, decodeSvgSource(bytes))
        assertArrayEquals(bytes, source.encodeSvgSource())

        val edited = source.replace("Привет", "☀")
        assertThrows(UnmappableCharacterException::class.java) { edited.encodeSvgSource() }
        val utf8 = edited.replace("windows-1251", "UTF-8")
        assertArrayEquals(utf8.encodeToByteArray(), utf8.encodeSvgSource())
    }
}