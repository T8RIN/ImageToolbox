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

import androidx.core.net.toUri
import com.t8rin.imagetoolbox.core.domain.remote.DownloadableModel
import com.t8rin.imagetoolbox.core.utils.filename
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File
import java.security.MessageDigest

internal class ModelFiles(
    private val folder: String,
    private vararg val models: Model,
    private val directoryOverride: File? = null,
    override val name: String = folder
) : NeuralTool(), DownloadableModel {

    data class Model(
        val name: String,
        val size: Long,
        val sha256: String? = null,
        val inputs: Set<String> = emptySet(),
        val outputs: List<String> = emptyList()
    )

    private val directory get() = directoryOverride ?: File(context.filesDir, "ai_models/$folder")
    override val fileCount get() = models.size
    override val totalSize = models.sumOf(Model::size)
    private val lock = Mutex()
    private val verified = mutableMapOf<String, Pair<Long, Long>>()

    override val pointerLink: String
        get() = if (models.size == 1) {
            baseUrl.replace("/resolve/", "/blob/").replace("*", "$folder/${models.first().name}")
        } else {
            baseUrl.replace("/resolve/", "/tree/").replace("*", folder)
        }

    private val hasExternalData = models.any { it.name.endsWith(".onnx_data") } &&
            models.all { it.sha256 != null }
    private val missingBytes = lazy { MutableStateFlow(missingSize()) }
    override val remainingBytes: StateFlow<Long> get() = missingBytes.value

    private fun missingSize(): Long =
        models.filterNot {
            val file = file(it.name)
            // External weights can be several GB. Verify their hashes during installation off the UI thread.
            if (hasExternalData) file.length() == it.size else isValid(it, file)
        }.sumOf(Model::size)

    private fun updateMissingSize() {
        if (missingBytes.isInitialized()) missingBytes.value.value = missingSize()
    }

    fun file(name: String) = File(directory, name)

    fun isDownloaded(): Boolean = models.all { isValid(it, file(it.name)) }

    private fun isValid(model: Model, file: File): Boolean {
        if (!file.isFile || file.length() != model.size) return false
        val checksum = model.sha256 ?: return true
        val signature = file.length() to file.lastModified()
        synchronized(verified) {
            if (verified[file.absolutePath] == signature) return true
        }
        val digest = MessageDigest.getInstance("SHA-256")
        file.inputStream().buffered().use { input ->
            val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
            var count = input.read(buffer)
            while (count >= 0) {
                digest.update(buffer, 0, count)
                count = input.read(buffer)
            }
        }
        val matches = digest.digest().joinToString("") { "%02x".format(it) } == checksum
        if (matches) synchronized(verified) { verified[file.absolutePath] = signature }
        return matches
    }

    override suspend fun download(
        onProgress: suspend (Float) -> Unit
    ) = withContext(Dispatchers.IO) {
        lock.withLock {
            check(directory.mkdirs() || directory.isDirectory)
            var completedSize = 0L
            onProgress(0f)
            models.forEach { model ->
                currentCoroutineContext().ensureActive()
                val destination = file(model.name)
                if (!isValid(model, destination)) {
                    val temporary = File.createTempFile(model.name, ".download", directory)
                    try {
                        downloader.download(
                            url = baseUrl.replace("*", "$folder/${model.name}?download=true"),
                            destinationPath = temporary.absolutePath,
                            onProgress = {
                                currentCoroutineContext().ensureActive()
                                val downloaded = it.currentPercent.coerceIn(0f, 1f) * model.size
                                onProgress((completedSize + downloaded) / totalSize)
                            }
                        )
                        currentCoroutineContext().ensureActive()
                        check(isValid(model, temporary)) { "Invalid model: ${model.name}" }
                        if (model.inputs.isNotEmpty() || model.outputs.isNotEmpty()) {
                            validateSession(model, temporary)
                        }
                        currentCoroutineContext().ensureActive()
                        check(temporary.renameTo(destination)) { "Cannot install model: ${model.name}" }
                        updateMissingSize()
                    } finally {
                        discardTemporaryFile(temporary)
                    }
                }
                completedSize += model.size
                onProgress(completedSize.toFloat() / totalSize)
            }
        }
    }

    override suspend fun importModels(uris: List<String>) = withContext(Dispatchers.IO) {
        require(uris.size in 1..fileCount) { "Select up to $fileCount model files" }
        lock.withLock {
            check(directory.mkdirs() || directory.isDirectory)
            val files = mutableListOf<File>()
            try {
                val maxSize = models.maxOf(Model::size)
                for (uri in uris) {
                    val temporary = File.createTempFile("model_", ".onnx", directory)
                    files += temporary
                    copyModel(uri, temporary, maxSize)
                }
                val imported = files.associateBy { temporary ->
                    models.singleOrNull { isValid(it, temporary) }
                        ?: error("This is not a compatible $name model")
                }
                require(imported.size == files.size) { "The same model file was selected twice" }
                val missing = models.filter { it !in imported && !isValid(it, file(it.name)) }
                require(missing.isEmpty()) { "Missing model files: ${missing.joinToString { it.name }}" }
                imported.forEach { [model, temporary] ->
                    currentCoroutineContext().ensureActive()
                    // A graph with external weights cannot be opened as a standalone temporary file.
                    if (!hasExternalData) validateSession(model, temporary)
                }
                currentCoroutineContext().ensureActive()
                imported.forEach { [model, temporary] ->
                    check(temporary.renameTo(file(model.name))) { "Cannot install model: ${model.name}" }
                }
            } finally {
                files.forEach(::discardTemporaryFile)
                updateMissingSize()
            }
        }
    }

    private fun validateSession(model: Model, file: File) {
        openImageSession(file).use { session ->
            check(
                (model.inputs.isEmpty() || session.inputNames == model.inputs) &&
                        (model.outputs.isEmpty() || session.outputNames.toList() == model.outputs)
            ) { "This is not a compatible ${model.name} model" }
        }
    }

    private fun discardTemporaryFile(file: File) {
        synchronized(verified) { verified.remove(file.absolutePath) }
        file.delete()
    }

    private suspend fun copyModel(uri: String, temporary: File, maxSize: Long) {
        val source = uri.toUri()
        require(
            hasExternalData || source.filename(context)
                ?.endsWith(".onnx", ignoreCase = true) == true
        ) { "Select an ONNX model file" }
        val input =
            context.contentResolver.openInputStream(source) ?: error("Unable to open model file")
        input.use {
            temporary.outputStream().use { output ->
                val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
                var size = 0L
                while (true) {
                    currentCoroutineContext().ensureActive()
                    val count = input.read(buffer)
                    if (count < 0) break
                    size += count
                    require(size <= maxSize) { "This is not a compatible $name model" }
                    output.write(buffer, 0, count)
                }
            }
        }
    }

    override suspend fun deleteModel() = withContext(Dispatchers.IO) {
        lock.withLock { delete() }
    }

    fun delete() {
        check(!directory.exists() || directory.deleteRecursively())
        synchronized(verified) { verified.clear() }
        updateMissingSize()
    }
}