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

import org.junit.Assert.assertEquals
import org.junit.Test

class TextBlindWatermarkEngineTest {

    @Test
    fun embedAndExtractMatchesPythonReferenceByteForByte() {
        val embedded = TextBlindWatermarkEngine.embed(
            coverText = "Hello World",
            watermark = "secret",
            password = "1234"
        )
        val hex = embedded.toByteArray(Charsets.UTF_8).joinToString("") { "%02x".format(it) }
        assertEquals(
            "48656c6c6f20576f726c64efbbbfefbbbfe281a0e281a0efbbbfe281a0efbbbfe281a0efbbbfe281a0efbbbfe281a0e281a0e281a0e281a0efbbbfe281a0e281a0efbbbfefbbbfe281a0e281a0e281a0e281a0efbbbfefbbbfefbbbfe281a0e281a0efbbbfe281a0e281a0efbbbfe281a0e281a0efbbbfefbbbfe281a0e281a0e281a0e281a0efbbbfe281a0e281a0efbbbfefbbbfe281a0e281a0",
            hex
        )
        assertEquals("secret", TextBlindWatermarkEngine.extract(embedded, "1234"))
        assertEquals("Hello World", TextBlindWatermarkEngine.remove(embedded))
    }

    @Test
    fun unicodeWatermarkRoundTripsCleanly() {
        val embedded = TextBlindWatermarkEngine.embed(
            coverText = "这是一段测试文本",
            watermark = "隐写水印2026",
            password = "pass"
        )
        assertEquals("隐写水印2026", TextBlindWatermarkEngine.extract(embedded, "pass"))
        assertEquals("这是一段测试文本", TextBlindWatermarkEngine.remove(embedded))
    }
}
