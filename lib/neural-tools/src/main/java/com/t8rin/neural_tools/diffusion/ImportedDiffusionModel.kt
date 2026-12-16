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

import ai.onnxruntime.NodeInfo
import ai.onnxruntime.OnnxJavaType
import ai.onnxruntime.OrtException
import ai.onnxruntime.OrtSession
import ai.onnxruntime.TensorInfo
import com.t8rin.neural_tools.openImageSession
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject
import java.io.File
import java.security.MessageDigest

private const val MANIFEST = "model.json"
private const val PREFIX = "imported-"
private val graphs = setOf("text_encoder", "unet", "vae_encoder", "vae_decoder")
private val tokenizer = setOf("tokenizer/vocab.json", "tokenizer/merges.txt")
private val graphFiles =
    setOf("model.onnx", "model.onnx.data", "model_int8.onnx.data", "weights.pb")

internal fun isDiffusionFile(path: String): Boolean {
    if (path in tokenizer) return true
    val folder = path.substringBefore('/')
    return (folder in graphs || folder == "text_encoder_2") && path.substringAfter('/') in graphFiles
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
    require(files.keys.containsAll(tokenizer) && graphs.all { "$it/model.onnx" in files })
    val sdxl = "text_encoder_2/model.onnx" in files
    val channels = try {
        ClipBpeTokenizer(directory.resolve("tokenizer")).encode("a photo")
        checkGraphs(directory, sdxl)
    } catch (e: OrtException) {
        throw IllegalArgumentException(e)
    } catch (e: JSONException) {
        throw IllegalArgumentException(e)
    }

    // A renamed or repacked ZIP with identical graphs and weights is the same model.
    val digest = MessageDigest.getInstance("SHA-256")
    val entries = JSONArray()
    for ((path, file) in files.toSortedMap()) {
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
    // Load one graph at a time so ONNX Runtime also checks its external weights.
    suspend fun <T> inspect(name: String, block: OrtSession.() -> T): T {
        currentCoroutineContext().ensureActive()
        return openImageSession(directory.resolve("$name/model.onnx")) {
            setOptimizationLevel(OrtSession.SessionOptions.OptLevel.NO_OPT)
        }.use(block)
    }

    fun OrtSession.input(name: String): NodeInfo? {
        require(numInputs == 1L)
        return inputInfo[name]
    }

    val ids = if (sdxl) OnnxJavaType.INT32 else OnnxJavaType.INT64
    inspect("text_encoder") {
        input("input_ids").checkTensor(1, 77, type = ids)
        outputInfo.values.firstOrNull().checkTensor(1, 77, 768)
    }
    if (sdxl) inspect("text_encoder_2") {
        input("input_ids").checkTensor(1, 77, type = ids)
        val outputs = outputInfo.values.toList()
        outputs.getOrNull(0).checkTensor(1, 77, 1280)
        outputs.getOrNull(1).checkTensor(1, 1280)
    }
    inspect("vae_encoder") {
        input("sample").checkTensor(1, 3, -1, -1)
        outputInfo.values.firstOrNull().checkTensor(1, 8, -1, -1)
    }
    inspect("vae_decoder") {
        input("latent_sample").checkTensor(1, 4, -1, -1)
        outputInfo.values.firstOrNull().checkTensor(1, 3, -1, -1)
    }
    return inspect("unet") {
        val inputs = inputInfo
        require(inputs.size == if (sdxl) 5 else 3)
        if (sdxl) {
            inputs["text_embeds"].checkTensor(1, 1280)
            inputs["time_ids"].checkTensor(1, 6)
        }
        inputs["timestep"].checkTensor()
        inputs["encoder_hidden_states"].checkTensor(1, 77, if (sdxl) 2048 else 768)
        outputInfo.values.firstOrNull().checkTensor(1, 4, -1, -1)
        val sample = inputs["sample"]
        val channels = (sample?.info as? TensorInfo)?.shape?.getOrNull(1)
        require(channels != null && (channels == 4L || channels == 9L))
        sample.checkTensor(1, channels, -1, -1)
        channels.toInt()
    }
}

private fun NodeInfo?.checkTensor(
    vararg shape: Long,
    type: OnnxJavaType = OnnxJavaType.FLOAT
) {
    val tensor = requireNotNull(this?.info as? TensorInfo)
    val dimensions = tensor.shape
    require(tensor.type == type && dimensions.size == shape.size)
    require(shape.indices.all { dimensions[it] == shape[it] || dimensions[it] == -1L })
}