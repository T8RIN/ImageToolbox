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

package com.t8rin.neural_tools

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class ModelFilesTest {

    @get:Rule
    val directory = TemporaryFolder()

    private val model = ModelFiles.Model(
        name = "model.tflite",
        size = 3,
        sha256 = "ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad"
    )

    @Test
    fun rejectsAnotherChecksumForTheSameFile() {
        val files = ModelFiles("test", model, directoryOverride = directory.root)
        files.file(model.name).writeText("abc")

        assertTrue(files.isDownloaded())
        assertFalse(files.isValid(model.copy(sha256 = "0".repeat(64))))
    }

    @Test
    fun rechecksReplacedAndDeletedModels() {
        val files = ModelFiles("test", model, directoryOverride = directory.root)
        val file = files.file(model.name)
        file.writeText("abc")
        assertTrue(files.isDownloaded())

        val modified = file.lastModified()
        file.writeText("xyz")
        assertTrue(file.setLastModified(modified + 2000))
        assertFalse(files.isDownloaded())

        file.writeText("abc")
        assertTrue(files.isDownloaded())
        files.delete()
        assertFalse(files.isDownloaded())
    }
}