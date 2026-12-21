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

import com.t8rin.neural_tools.openLiteRtInterpreter
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject
import org.tensorflow.lite.DataType
import org.tensorflow.lite.Interpreter
import org.tensorflow.lite.Tensor
import java.io.File
import java.security.MessageDigest

private const val MANIFEST = "model.json"
private const val PREFIX = "imported-"
private val graphs = setOf("text_encoder", "unet", "vae_encoder", "vae_decoder")
private val tokenizer = setOf("tokenizer/vocab.json", "tokenizer/merges.txt")

internal fun isDiffusionFile(path: String): Boolean {
    if (path in tokenizer) return true
    val folder = path.substringBefore('/')
    return (folder in graphs || folder == "text_encoder_2") && path.substringAfter('/') == "model.tflite"
}

internal fun readImportedModel(directory: File): DiffusionModel? {
    if (!directory.name.startsWith(PREFIX)) return null
    return runCatching {
        val data = JSONObject(directory.resolve(MANIFEST).readText())
        val files = data.getJSONArray("files")
        DiffusionModel(
            title = data.getString("title"),
            id = directory.name,
            archiveSize = 0,
            channels = data.getInt("channels"),
            files = List(files.length()) {
                val file = files.getJSONObject(it)
                ModelFile(file.getString("path"), file.getLong("size"), file.getString("sha256"))
            }
        )
    }.getOrNull()
}

internal suspend fun importDiffusionModel(
    directory: File,
    filename: String,
    files: Map<String, ModelFile>
): DiffusionModel {
    require(files.keys.containsAll(tokenizer) && graphs.all { "$it/model.tflite" in files })
    val sdxl = "text_encoder_2/model.tflite" in files
    val channels = try {
        ClipBpeTokenizer(directory.resolve("tokenizer")).encode("a photo")
        checkGraphs(directory, sdxl)
    } catch (e: JSONException) {
        throw IllegalArgumentException(e)
    }

    // A renamed or repacked ZIP with identical graphs and weights is the same model.
    val digest = MessageDigest.getInstance("SHA-256")
    val entries = JSONArray()
    for ([path, file] in files.toSortedMap()) {
        digest.update(path.toByteArray())
        digest.update(file.sha256.toByteArray())
        entries.put(
            JSONObject().put("path", path).put("size", file.size).put("sha256", file.sha256)
        )
    }
    val title = filename.substringBeforeLast('.').replace('_', ' ').trim().ifEmpty { filename }
    val data = JSONObject().put("title", title).put("channels", channels).put("files", entries)
    directory.resolve(MANIFEST).writeText(data.toString())
    return DiffusionModel(
        title = title,
        id = PREFIX + digest.digest().toHexString(),
        archiveSize = 0,
        channels = channels,
        files = files.values.toList()
    )
}

private suspend fun checkGraphs(directory: File, sdxl: Boolean): Int {
    suspend fun <T> inspect(name: String, block: Interpreter.() -> T): T {
        currentCoroutineContext().ensureActive()
        return openLiteRtInterpreter(directory.resolve("$name/model.tflite")).use(block)
    }

    inspect("text_encoder") {
        require(inputTensorCount == 1)
        getInputTensor(0).checkTensor(1, 1, 1, 77)
        getOutputTensor(0).checkTensor(1, 77, 768)
    }
    if (sdxl) inspect("text_encoder_2") {
        require(inputTensorCount == 1)
        getInputTensor(0).checkTensor(1, 1, 1, 77)
        getOutputTensor(0).checkTensor(1, 77, 1280)
        getOutputTensor(1).checkTensor(1, 1280)
    }
    inspect("vae_encoder") {
        require(inputTensorCount == 1)
        getInputTensor(0).checkTensor(1, 3, -1, -1)
        getOutputTensor(0).checkTensor(1, 8, -1, -1)
    }
    inspect("vae_decoder") {
        require(inputTensorCount == 1)
        getInputTensor(0).checkTensor(1, 4, -1, -1)
        getOutputTensor(0).checkTensor(1, 3, -1, -1)
    }
    return inspect("unet") {
        val channels = getInputTensor(0).shape().getOrNull(1)
        require(channels != null && (channels == 4 || channels == 9))
        getInputTensor(0).checkTensor(1, channels, -1, -1)
        getInputTensor(1).checkTensor()
        getInputTensor(2).checkTensor(1, 77, if (sdxl) 2048 else 768)
        if (sdxl) {
            require(inputTensorCount == 5)
            getInputTensor(3).checkTensor(1, 1280)
            getInputTensor(4).checkTensor(1, 6)
        } else if (inputTensorCount != 3) {
            require(channels == 4 && inputTensorCount == 31)
            for (index in 3 until inputTensorCount) {
                getInputTensor(index).checkTensor(1, 1, 1, 1)
            }
        }
        getOutputTensor(0).checkTensor(1, 4, -1, -1)
        channels
    }
}

private fun Tensor.checkTensor(vararg dimensions: Int) {
    val shape = shape()
    require(dataType() == DataType.FLOAT32 && shape.size == dimensions.size)
    require(dimensions.indices.all { dimensions[it] == -1 || dimensions[it] == shape[it] })
}