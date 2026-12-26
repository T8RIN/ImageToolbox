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

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class UpdateTest {

    private val feed = """
        <feed xmlns="http://www.w3.org/2005/Atom">
            <entry><title>4.4.0-alpha01</title><content>Alpha notes</content></entry>
            <entry><title>4.3.1</title><content>Stable notes</content></entry>
            <entry><title>4.3.0</title><content>Previous notes</content></entry>
        </feed>
    """.trimIndent()

    @Test
    fun skipsPrereleaseAndKeepsStableChangelog() {
        assertEquals(
            Changelog("4.3.1", "Stable notes"),
            feed.byteInputStream().parseChangelog(allowBetas = false, currentName = "4.3.0")
        )
    }

    @Test
    fun picksFirstEligibleReleaseWhenBetasAreAllowed() {
        assertEquals(
            Changelog("4.4.0-alpha01", "Alpha notes"),
            feed.byteInputStream().parseChangelog(allowBetas = true, currentName = "4.3.0")
        )
    }

    @Test
    fun keepsPrereleaseUpdatesForPrereleaseBuilds() {
        assertEquals(
            Changelog("4.4.0-alpha01", "Alpha notes"),
            feed.byteInputStream().parseChangelog(allowBetas = false, currentName = "4.3.0-rc09")
        )
    }

    @Test
    fun returnsNoUpdateWhenAlreadyOnLatestStable() {
        assertNull(
            feed.byteInputStream().parseChangelog(allowBetas = false, currentName = "4.3.1")
        )
    }
}