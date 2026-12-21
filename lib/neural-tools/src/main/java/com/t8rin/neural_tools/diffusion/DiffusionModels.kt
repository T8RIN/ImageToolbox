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

package com.t8rin.neural_tools.diffusion

import android.net.Uri
import com.t8rin.imagetoolbox.core.domain.HF_DIFFUSION_PATH
import com.t8rin.imagetoolbox.core.domain.HF_ORIGIN
import com.t8rin.imagetoolbox.core.domain.utils.Flavor
import com.t8rin.neural_tools.DownloadProgress
import com.t8rin.neural_tools.NeuralTool
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File
import java.io.InputStream
import java.security.MessageDigest
import java.util.zip.ZipInputStream

object DiffusionModels : NeuralTool() {

    private val root get() = File(context.filesDir, "ai_models/diffusion")
    private val importedLock = Mutex()
    private val locks =
        DiffusionModel.entries.associateWith { Mutex() }.withDefault { importedLock }
    private val installLock = Mutex()

    private fun directory(model: DiffusionModel) = root.resolve(model.id)

    private fun installed(model: DiffusionModel): Boolean {
        val directory = directory(model)
        return model.files.all { directory.resolve(it.path).length() == it.size }
    }

    private val ready = MutableStateFlow(
        (DiffusionModel.entries + root.listFiles().orEmpty().mapNotNull(::readImportedModel))
            .filter(::installed).toSet()
    )
    val downloaded = ready.asStateFlow()

    private val addon = DiffusionModel.PowerPaintV2
    private val _powerPaintBytes = MutableStateFlow(
        if (addon in ready.value) 0L else addon.downloadSize
    )
    val powerPaintBytes = _powerPaintBytes.asStateFlow()

    fun occupiedSize(): Long = downloaded.value.sumOf { occupiedSize(it) }

    fun occupiedSize(model: DiffusionModel): Long =
        model.size + directory(model).resolve(nsfwModel.path).length()

    fun download(model: DiffusionModel) = channelFlow {
        val archive = File.createTempFile(model.id, ".zip", context.cacheDir)
        val total = model.downloadSize
        try {
            send(DownloadProgress(0f, total))
            downloader.download(model.downloadUrl, archive.path) {
                trySend(DownloadProgress(it.currentPercent * model.archiveSize / total, total))
            }
            check(archive.length() == model.archiveSize)
            archive.inputStream().use { input ->
                install(input, model) { staging ->
                    if (!Flavor.isFoss()) {
                        val file = staging.resolve(nsfwModel.path)
                        downloader.download(
                            url = "$HF_ORIGIN$HF_DIFFUSION_PATH".replace(
                                "*",
                                "diffusion/${nsfwModel.path}"
                            ),
                            destinationPath = file.path
                        ) {
                            val bytes = model.archiveSize + it.currentPercent * nsfwModel.size
                            trySend(DownloadProgress(bytes / total, total))
                        }
                        check(file.length() == nsfwModel.size)
                        check(file.inputStream().use { it.sha256() } == nsfwModel.sha256)
                    }
                }
            }
            send(DownloadProgress(1f, total))
        } finally {
            archive.delete()
        }
    }.flowOn(Dispatchers.IO)

    suspend fun importModel(
        uri: Uri,
        filename: String? = null,
        expected: DiffusionModel? = null,
        validate: (DiffusionModel) -> Unit = {}
    ): DiffusionModel = withContext(Dispatchers.IO) {
        checkNotNull(context.contentResolver.openInputStream(uri)).use { input ->
            install(input, expected, filename, validate)
        }
    }

    private suspend fun install(
        input: InputStream,
        expected: DiffusionModel? = null,
        filename: String? = null,
        validate: (DiffusionModel) -> Unit = {},
        beforeInstall: suspend (File) -> Unit = {}
    ): DiffusionModel = installLock.withLock install@{
        val staging = root.resolve(".install")
        staging.deleteRecursively()
        try {
            val model = extractDiffusionModel(input, staging, expected, filename)
            validate(model)
            locks.getValue(model).withLock {
                ready.value.find { it.id == model.id }?.let {
                    val needsFilter = expected != null && !Flavor.isFoss() &&
                            !directory(it).resolve(nsfwModel.path).exists()
                    if (!needsFilter) return@install it
                }
                beforeInstall(staging)
                currentCoroutineContext().ensureActive()
                val destination = directory(model)
                check(!destination.exists() || destination.deleteRecursively())
                check(staging.renameTo(destination))
                ready.update { it + model }
                if (model == addon) _powerPaintBytes.value = 0L
            }
            model
        } finally {
            staging.deleteRecursively()
        }
    }

    suspend fun delete(model: DiffusionModel) = withContext(Dispatchers.IO) {
        locks.getValue(model).withLock {
            val removed = directory(model).deleteRecursively()
            if (!installed(model)) {
                ready.update { it - model }
                if (model == addon) _powerPaintBytes.value = addon.downloadSize
            }
            check(removed)
        }
    }

    internal suspend fun <T> use(
        model: DiffusionModel,
        powerPaint: Boolean,
        block: suspend (File, File?) -> T
    ): T = locks.getValue(model).withLock {
        check(installed(model)) { "Download ${model.title} first" }
        if (!powerPaint) return@withLock block(directory(model), null)

        locks.getValue(addon).withLock {
            check(installed(addon)) { "Download ${addon.title} first" }
            block(directory(model), directory(addon))
        }
    }
}

internal suspend fun extractDiffusionModel(
    input: InputStream,
    staging: File,
    expected: DiffusionModel?,
    filename: String? = null
): DiffusionModel {
    var candidates = expected?.let(::listOf) ?: DiffusionModel.entries
    val files = mutableMapOf<String, ModelFile>()
    val importName = filename.takeIf { expected == null }
    var remaining = 12L * 1024 * 1024 * 1024
    val buffer = ByteArray(128 * 1024)
    ZipInputStream(input.buffered()).use { zip ->
        while (true) {
            val entry = zip.nextEntry ?: break
            if (entry.isDirectory) continue
            val path = entry.name
            val known = candidates.mapNotNull { model -> model.files.find { it.path == path } }
            val custom = importName != null && isDiffusionFile(path) &&
                    (candidates.isEmpty() || candidates.any { !it.isTransformer })
            if (known.isEmpty() && !custom) continue
            require(path !in files) { "Invalid diffusion archive" }
            val file = staging.resolve(path)
            file.parentFile?.mkdirs()
            val digest = MessageDigest.getInstance("SHA-256")
            val limit = when {
                !custom -> known.maxOf { it.size }
                path.startsWith("tokenizer/") -> 4L * 1024 * 1024
                else -> remaining
            }
            var size = 0L
            file.outputStream().use { stream ->
                val output = stream.buffered(buffer.size)
                while (true) {
                    currentCoroutineContext().ensureActive()
                    val count = zip.read(buffer)
                    if (count < 0) break
                    size += count
                    remaining -= count
                    require(size <= limit && remaining >= 0)
                    digest.update(buffer, 0, count)
                    output.write(buffer, 0, count)
                }
                output.flush()
                stream.fd.sync()
            }
            require(size > 0)
            val extracted = ModelFile(path, size, digest.digest().toHexString())
            files[path] = extracted
            candidates = candidates.filter { extracted in it.files }
            require(candidates.isNotEmpty() || custom) { "Incompatible diffusion model" }
        }
    }
    candidates.singleOrNull { it.files.size == files.size }?.let { return it }
    require(importName != null && files.keys.all(::isDiffusionFile)) { "Incomplete diffusion archive" }
    return importDiffusionModel(staging, importName, files)
}

private fun InputStream.sha256(): String {
    val digest = MessageDigest.getInstance("SHA-256")
    val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
    while (true) {
        val count = read(buffer)
        if (count < 0) break
        digest.update(buffer, 0, count)
    }
    return digest.digest().toHexString()
}