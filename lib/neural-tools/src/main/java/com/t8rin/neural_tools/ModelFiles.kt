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
import com.t8rin.imagetoolbox.core.domain.HF_LITERT_PATH
import com.t8rin.imagetoolbox.core.domain.HF_ORIGIN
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
import java.util.concurrent.ConcurrentHashMap

internal class ModelFiles(
    private val folder: String,
    private vararg val models: Model,
    private val directoryOverride: File? = null,
    override val name: String = folder
) : NeuralTool(), DownloadableModel {

    data class Model(
        val name: String,
        val size: Long,
        val sha256: String
    )

    private val directory get() = directoryOverride ?: File(context.filesDir, "ai_models/$folder")
    override val fileCount get() = models.size
    override val totalSize = models.sumOf(Model::size)
    private val lock = Mutex()
    private val verified = ConcurrentHashMap<Model, Long>()

    private val modelUrl: String
        get() = "$HF_ORIGIN$HF_LITERT_PATH"

    override val pointerLink: String
        get() = if (models.size == 1) {
            modelUrl.replace("/resolve/", "/blob/").replace("*", "$folder/${models.first().name}")
        } else {
            modelUrl.replace("/resolve/", "/tree/").replace("*", folder)
        }

    private val missingBytes = lazy { MutableStateFlow(missingSize()) }
    override val remainingBytes: StateFlow<Long> get() = missingBytes.value

    private fun missingSize(): Long =
        models.filterNot {
            val file = file(it.name)
            // Verify hashes during installation off the UI thread.
            file.isFile && file.length() == it.size
        }.sumOf(Model::size)

    private fun updateMissingSize() {
        if (missingBytes.isInitialized()) missingBytes.value.value = missingSize()
    }

    fun file(name: String) = File(directory, name)

    fun model(name: String): Model = models.single { it.name == name }

    fun isDownloaded(): Boolean = models.all(::isValid)

    fun isValid(model: Model): Boolean {
        val file = file(model.name)
        if (!file.isFile || file.length() != model.size) return false
        val modified = file.lastModified()
        if (verified[model] == modified) return true
        if (file.modelSha256() != model.sha256) return false
        verified[model] = modified
        return true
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
                if (!isValid(model)) {
                    val temporary = File.createTempFile(model.name, ".download", directory)
                    try {
                        downloader.download(
                            url = modelUrl.replace("*", "$folder/${model.name}?download=true"),
                            destinationPath = temporary.absolutePath,
                            onProgress = {
                                currentCoroutineContext().ensureActive()
                                val downloaded = it.currentPercent.coerceIn(0f, 1f) * model.size
                                onProgress((completedSize + downloaded) / totalSize)
                            }
                        )
                        currentCoroutineContext().ensureActive()
                        val checksum =
                            temporary.modelSha256 { currentCoroutineContext().ensureActive() }
                        check(temporary.length() == model.size && checksum == model.sha256) {
                            "Invalid model: ${model.name}"
                        }
                        currentCoroutineContext().ensureActive()
                        install(model, temporary)
                        updateMissingSize()
                    } finally {
                        temporary.delete()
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
                val imported = mutableMapOf<Model, File>()
                for (uri in uris) {
                    val temporary = File.createTempFile("model_", ".tmp", directory)
                    files += temporary
                    val model = copyModel(uri, temporary, maxSize)
                    require(model !in imported) { "The same model file was selected twice" }
                    imported[model] = temporary
                }
                val missing = models.filter { it !in imported && !isValid(it) }
                require(missing.isEmpty()) { "Missing model files: ${missing.joinToString { it.name }}" }
                currentCoroutineContext().ensureActive()
                imported.forEach { [model, temporary] ->
                    install(model, temporary)
                }
            } finally {
                files.forEach(File::delete)
                updateMissingSize()
            }
        }
    }

    private fun install(model: Model, temporary: File) {
        val destination = file(model.name)
        check(temporary.renameTo(destination)) { "Cannot install model: ${model.name}" }
        verified[model] = destination.lastModified()
    }

    private suspend fun copyModel(uri: String, temporary: File, maxSize: Long): Model {
        val source = uri.toUri()
        val extension = source.filename(context)?.substringAfterLast('.')
        require(
            models.any { it.name.substringAfterLast('.').equals(extension, true) }
        ) { "Select a compatible $name model file" }
        val input =
            context.contentResolver.openInputStream(source) ?: error("Unable to open model file")
        val digest = MessageDigest.getInstance("SHA-256")
        var size = 0L
        input.use {
            temporary.outputStream().use { output ->
                val buffer = ByteArray(256 * 1024)
                while (true) {
                    currentCoroutineContext().ensureActive()
                    val count = input.read(buffer)
                    if (count < 0) break
                    size += count
                    require(size <= maxSize) { "This is not a compatible $name model" }
                    output.write(buffer, 0, count)
                    digest.update(buffer, 0, count)
                }
            }
        }
        val checksum = digest.digest().toHexString()
        return models.singleOrNull { it.size == size && it.sha256 == checksum }
            ?: error("This is not a compatible $name model")
    }

    override suspend fun deleteModel() = withContext(Dispatchers.IO) {
        lock.withLock { delete() }
    }

    fun delete() {
        check(!directory.exists() || directory.deleteRecursively())
        verified.clear()
        updateMissingSize()
    }
}

fun File.isValidModel(expectedSize: Long, expectedChecksum: String): Boolean =
    isFile && length() == expectedSize && modelSha256() == expectedChecksum

internal inline fun File.modelSha256(checkCancelled: () -> Unit = {}): String {
    val digest = MessageDigest.getInstance("SHA-256")
    inputStream().use { input ->
        val buffer = ByteArray(256 * 1024)
        while (true) {
            checkCancelled()
            val count = input.read(buffer)
            if (count < 0) break
            digest.update(buffer, 0, count)
        }
    }
    return digest.digest().toHexString()
}