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

package com.t8rin.imagetoolbox.feature.assistant.domain

import com.t8rin.imagetoolbox.core.domain.model.AssistantModel
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonPrimitive

internal object AssistantHelpSelection {
    fun prompt(
        request: AssistantRequest,
        task: String,
        references: List<AssistantReference>,
        model: AssistantModel
    ): String = assistantPrompt(
        grounding = "Choose the tool that can perform the requested task. Reply with its letter.",
        history = emptyList(),
        question = buildString {
            appendLine("Which tool can I use to $task?")
            appendLine(request.query)
            references.forEachIndexed { index, reference ->
                appendLine()
                appendLine("${'A' + index}. ${reference.title}")
                appendLine(reference.text.take(1200))
            }
            appendLine()
            append("Answer:")
        },
        hasImage = false,
        model = model
    )

    fun grammar(count: Int): String {
        require(count in 2..3)
        val letters = List(count) { ('A' + it).toString() }
        return """{"type":"string","enum":${Json.encodeToString(letters)}}"""
    }

    fun parse(text: String, references: List<AssistantReference>): AssistantReference =
        references[Json.parseToJsonElement(text).jsonPrimitive.content.single() - 'A']
}
