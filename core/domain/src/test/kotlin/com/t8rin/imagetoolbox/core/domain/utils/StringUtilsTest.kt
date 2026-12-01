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

package com.t8rin.imagetoolbox.core.domain.utils

import com.t8rin.imagetoolbox.core.domain.DEFAULT_HF_HOST
import com.t8rin.imagetoolbox.core.domain.EMOJI_KITCHEN_HOME_URL
import com.t8rin.imagetoolbox.core.domain.HF_BASE_URL
import com.t8rin.imagetoolbox.core.domain.model.AssistantModel
import com.t8rin.imagetoolbox.core.domain.updateHuggingFaceHost
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class StringUtilsTest {

    @Test
    fun testHuggingFaceHostNormalization() {
        assertEquals("hf-mirror.com", " hf-mirror.com ".toHuggingFaceHostOrNull())
        assertEquals("127.0.0.1", "127.0.0.1".toHuggingFaceHostOrNull())
        assertNull("https://hf-mirror.com".toHuggingFaceHostOrNull())
        assertNull("hf-mirror.com:443".toHuggingFaceHostOrNull())
        assertNull("hf-mirror.com/repo".toHuggingFaceHostOrNull())
        assertNull("hf-mirror.com?download=true".toHuggingFaceHostOrNull())
        assertNull("user@hf-mirror.com".toHuggingFaceHostOrNull())
    }

    @Test
    fun testHuggingFaceUrlsReadCurrentHost() {
        val model = AssistantModel.Lite
        val mirror = "hf-mirror.com"
        val path = "/T8RIN/imagetoolbox-models/resolve/main/model.zip?download=true"

        try {
            assertEquals("https://$DEFAULT_HF_HOST/Qwen/Qwen3-0.6B", model.sourceUrl)
            updateHuggingFaceHost(mirror)
            assertEquals(
                "https://$mirror$path",
                HF_BASE_URL.replace("*", "model.zip?download=true")
            )
            assertEquals("https://$mirror/Qwen/Qwen3-0.6B", model.sourceUrl)
            assertEquals("https://$mirror/datasets/T8RIN/emoji-kitchen", EMOJI_KITCHEN_HOME_URL)
        } finally {
            updateHuggingFaceHost(DEFAULT_HF_HOST)
        }

        assertEquals(
            "https://$DEFAULT_HF_HOST$path",
            HF_BASE_URL.replace("*", "model.zip?download=true")
        )
    }

    @Test
    fun testSlice() {
        val s = "0123456789"
        assertEquals("0123456789", s.slice(null, null))
        assertEquals("01234", s.slice(0, 5))
        assertEquals("1234", s.slice(1, 5))
        assertEquals("56789", s.slice(5, null))
        assertEquals("01234", s.slice(null, 5))
        assertEquals("789", s.slice(-3, null))
        assertEquals("78", s.slice(-3, -1))
        assertEquals("012", s.slice(null, -7))
        assertEquals("", s.slice(5, 2))
        assertEquals("", s.slice(10, 15))
        assertEquals("9", s.slice(-1, null))
        assertEquals("", s.slice(-1, -1))
    }
}
