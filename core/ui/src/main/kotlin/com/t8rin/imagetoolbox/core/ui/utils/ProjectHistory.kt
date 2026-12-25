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

package com.t8rin.imagetoolbox.core.ui.utils

import android.net.Uri
import com.t8rin.imagetoolbox.core.domain.history.ProjectHistoryRepository
import com.t8rin.imagetoolbox.core.domain.saving.FileController
import com.t8rin.imagetoolbox.core.domain.saving.io.Writeable
import com.t8rin.imagetoolbox.core.domain.saving.model.SaveResult
import com.t8rin.imagetoolbox.core.domain.utils.timestamp
import com.t8rin.imagetoolbox.core.ui.utils.helper.SaveResultHandler
import com.t8rin.imagetoolbox.core.ui.utils.state.savable
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

class ProjectHistory(
    private val extension: String,
    private val repository: ProjectHistoryRepository,
    private val fileController: FileController,
    private val scope: CoroutineScope
) {

    val projects = repository.observe(extension)

    private val _enabled = fileController.savable(
        scope = scope,
        initial = false,
        key = "saveToHistory_$extension"
    )
    val enabled by _enabled

    fun setEnabled(value: Boolean) {
        _enabled.set(value)
    }

    suspend fun saveProject(
        uri: Uri,
        write: suspend (Writeable) -> Unit
    ): SaveResult {
        val result = fileController.writeBytes(uri.toString(), write)
        if (enabled && result is SaveResult.Success) {
            repository.save(uri.toString(), extension)
        }
        return result
    }

    fun createCopyFilename(name: String): String =
        "${name.substringBeforeLast('.')} (${timestamp("HH-mm-ss")}).$extension"

    fun saveCopy(source: String, uri: Uri) {
        scope.launch {
            fileController.writeBytes(uri.toString()) { output ->
                repository.copyTo(source, output)
            }.let(SaveResultHandler::parseSaveResult)
        }
    }

    fun delete(uri: String) {
        scope.launch { repository.delete(uri) }
    }

    fun clear() {
        scope.launch { repository.clear(extension) }
    }

}