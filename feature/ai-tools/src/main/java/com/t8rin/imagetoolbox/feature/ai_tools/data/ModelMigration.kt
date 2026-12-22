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

package com.t8rin.imagetoolbox.feature.ai_tools.data

import android.content.Context
import androidx.core.content.edit
import com.t8rin.imagetoolbox.core.utils.appContext
import com.t8rin.imagetoolbox.feature.ai_tools.domain.model.NeuralConstants
import com.t8rin.logger.makeLog
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException

internal object ModelMigration {

    private val preferences = appContext.getSharedPreferences("litert", Context.MODE_PRIVATE)

    suspend fun shouldNotify(): Boolean = withContext(Dispatchers.IO) {
        if (preferences.contains(SHOW_MIGRATION)) {
            return@withContext preferences.getBoolean(SHOW_MIGRATION, false)
        }

        try {
            appContext.filesDir.removeLegacyModels().also { show ->
                preferences.edit { putBoolean(SHOW_MIGRATION, show) }
            }
        } catch (error: IOException) {
            error.makeLog()
            false
        }
    }

    fun dismiss() {
        preferences.edit { putBoolean(SHOW_MIGRATION, false) }
    }

    private const val SHOW_MIGRATION = "show_model_migration"
}

internal fun File.removeLegacyModels(): Boolean {
    val root = canonicalFile
    val models = root.resolve(NeuralConstants.DIR)
    val diffusion = models.resolve("diffusion")
    val directories = listOf(
        models,
        root.resolve("onnx"),
        root.resolve("gallery-ocr/0.1.0"),
        root.resolve("gallery-ocr/0.1.0.tmp")
    )
    var hadModels = false

    for (directory in directories) {
        val obsolete = directory != models
        directory.walkBottomUp()
            .onEnter { it != diffusion && it.canonicalFile == it }
            .onFail { _, error -> throw error }
            .forEach { file ->
                if (file.isDirectory) {
                    if (obsolete) file.delete()
                    return@forEach
                }

                val graph = file.extension.equals("onnx", ignoreCase = true) ||
                        file.extension.equals("ort", ignoreCase = true)
                if (!obsolete && !graph && !file.isLegacyWeight()) return@forEach

                val folder = file.parentFile
                if (graph && file.name != "u2netp.onnx" && file.length() > 0L &&
                    !directory.name.endsWith(".tmp") && folder?.name?.endsWith(".download") != true
                ) {
                    hadModels = true
                }

                if (!obsolete && folder != null && folder != models) {
                    folder.removeLegacyResources()
                }
                if (!file.delete() && file.exists()) throw IOException("Cannot remove ${file.name}")
            }
    }

    return hadModels
}

private fun File.isLegacyWeight(): Boolean = when (extension) {
    "data" -> name.endsWith(".onnx.data")
    "onnx_data" -> true
    "zip" -> name.endsWith("_onnx.zip")
    "tmp", "download" -> ".onnx" in name || ".ort" in name || "_onnx.zip" in name
    else -> false
}

private fun File.removeLegacyResources() {
    val files = listFiles() ?: return
    if (files.any { it.extension == "tflite" || it.extension == "litertlm" }) return

    files.forEach { file ->
        when (file.name) {
            ".verified", "vocab.txt", "tokens.bin", "tokenizer.json", "tokenizer_config.json",
            "genai_config.json", "generation_config.json", "config.json", "processor_config.json",
            "ppocrv5_dict.txt", "ppocrv6_dict.txt" -> file.delete()
        }
    }
}