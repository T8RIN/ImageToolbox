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

package com.t8rin.imagetoolbox.feature.assistant

import android.os.Debug
import com.google.ai.edge.litertlm.Backend
import com.google.ai.edge.litertlm.ConversationConfig
import com.google.ai.edge.litertlm.Engine
import com.google.ai.edge.litertlm.EngineConfig
import com.google.ai.edge.litertlm.ExperimentalApi
import com.google.ai.edge.litertlm.ExperimentalFlags
import com.google.ai.edge.litertlm.SamplerConfig
import com.google.ai.edge.litertlm.ThinkingConfig
import com.t8rin.neural_tools.assistant.AssistantModels
import org.json.JSONObject
import java.io.File

@OptIn(ExperimentalApi::class)
internal fun File.openAssistantEngine(threads: Int = 4): Engine {
    ExperimentalFlags.enableBenchmark = true
    val config = EngineConfig(
        modelPath = resolve("model.litertlm").absolutePath,
        backend = Backend.CPU(threadCount = threads),
        maxNumTokens = AssistantModels.MAX_PROMPT_TOKENS + AssistantModels.MAX_OUTPUT_TOKENS,
        cacheDir = ":nocache"
    )
    return Engine(config).apply { initialize() }
}

@OptIn(ExperimentalApi::class)
internal suspend fun Engine.profileGeneration(
    prompt: String,
    report: JSONObject,
    outputTokens: Int = 32
): Int {
    val config = ConversationConfig(
        samplerConfig = SamplerConfig(topK = 1, topP = 1.0, temperature = 0.0),
        maxOutputToken = outputTokens,
        thinkingConfig = ThinkingConfig(enableThinking = false),
        chatTemplate = "{% for message in messages %}{% if message.content is string %}" +
                "{{ message.content }}{% else %}{{ message.content[0].text }}{% endif %}{% endfor %}"
    )
    return createConversation(config).use { conversation ->
        val reply = StringBuilder()
        try {
            conversation.sendMessageStream(prompt).collect { reply.append(it) }
        } catch (error: Throwable) {
            conversation.cancelProcess()
            throw error
        }
        val stats = conversation.getBenchmarkInfo()
        report.put("promptTokens", stats.lastPrefillTokenCount)
            .put("firstTokenSeconds", stats.timeToFirstTokenInSecond)
            .put("prefillTokensPerSecond", stats.lastPrefillTokensPerSecond)
            .put("outputTokens", stats.lastDecodeTokenCount)
            .put("decodeTokensPerSecond", stats.lastDecodeTokensPerSecond)
            .put("reply", reply.toString())
            .put("pssDuringKb", Debug.getPss())
        stats.lastPrefillTokenCount
    }
}
