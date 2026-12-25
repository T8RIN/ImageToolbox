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

package com.t8rin.imagetoolbox.core.data.history

import android.content.Context
import android.os.FileObserver
import androidx.core.net.toFile
import androidx.core.net.toUri
import com.t8rin.imagetoolbox.core.data.saving.io.FileReadable
import com.t8rin.imagetoolbox.core.data.utils.observeHasChanges
import com.t8rin.imagetoolbox.core.domain.coroutines.DispatchersHolder
import com.t8rin.imagetoolbox.core.domain.history.ProjectHistoryRepository
import com.t8rin.imagetoolbox.core.domain.history.model.SavedProject
import com.t8rin.imagetoolbox.core.domain.saving.io.Writeable
import com.t8rin.imagetoolbox.core.domain.saving.io.use
import com.t8rin.imagetoolbox.core.domain.utils.runSuspendCatching
import com.t8rin.imagetoolbox.core.utils.filename
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.io.File
import javax.inject.Inject

internal class ProjectHistoryRepositoryImpl @Inject constructor(
    @ApplicationContext private val context: Context,
    dispatchersHolder: DispatchersHolder
) : ProjectHistoryRepository, DispatchersHolder by dispatchersHolder {

    private val historyDir by lazy {
        File(context.noBackupFilesDir, "project_history").apply(File::mkdirs)
    }

    private fun projects(extension: String) = historyDir.listFiles().orEmpty()
        .filter { it.extension.equals(extension, ignoreCase = true) }

    override fun observe(extension: String): Flow<List<SavedProject>> = flow {
        emitAll(historyDir.observeHasChanges(FileObserver.MOVED_TO or FileObserver.DELETE))
    }.map {
        projects(extension)
            .map {
                SavedProject(
                    uri = it.toUri().toString(),
                    name = it.name.substringAfter('_'),
                    date = it.lastModified(),
                    size = it.length()
                )
            }
            .sortedByDescending(SavedProject::date)
    }.flowOn(ioDispatcher)

    override suspend fun save(uri: String, extension: String) {
        withContext(ioDispatcher) {
            val source = uri.toUri()
            val id = System.currentTimeMillis()
            val pending = File(historyDir, "$id.part")
            try {
                runSuspendCatching {
                    val name = source.filename(context)?.substringAfterLast('/') ?: id.toString()
                    val filename =
                        if (name.endsWith(".$extension", true)) name else "$name.$extension"
                    context.contentResolver.openInputStream(source)?.use { input ->
                        pending.outputStream().use { output ->
                            input.copyTo(output)
                        }
                    }
                    currentCoroutineContext().ensureActive()
                    if (pending.length() > 0) pending.renameTo(File(historyDir, "${id}_$filename"))
                }
            } finally {
                pending.delete()
            }
        }
    }

    override suspend fun copyTo(uri: String, destination: Writeable) = withContext(ioDispatcher) {
        destination.use { output ->
            FileReadable(uri.toUri().toFile()).use { it.copyTo(output) }
        }
    }

    override suspend fun delete(uri: String) = withContext(ioDispatcher) {
        val file = uri.toUri().toFile()
        if (file.parentFile == historyDir) file.delete()
    }

    override suspend fun clear(extension: String) = withContext(ioDispatcher) {
        projects(extension).forEach(File::delete)
    }

}