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

package com.t8rin.imagetoolbox

import com.android.aaptcompiler.XmlStringBuilder
import org.gradle.api.DefaultTask
import org.gradle.api.file.DirectoryProperty
import org.gradle.api.file.FileSystemOperations
import org.gradle.api.tasks.CacheableTask
import org.gradle.api.tasks.InputDirectory
import org.gradle.api.tasks.OutputDirectory
import org.gradle.api.tasks.PathSensitive
import org.gradle.api.tasks.PathSensitivity
import org.gradle.api.tasks.TaskAction
import org.w3c.dom.Element
import javax.inject.Inject
import javax.xml.parsers.DocumentBuilderFactory
import javax.xml.transform.TransformerFactory
import javax.xml.transform.dom.DOMSource
import javax.xml.transform.stream.StreamResult

@CacheableTask
abstract class GenerateHelpResourcesTask : DefaultTask() {

    @get:InputDirectory
    @get:PathSensitive(PathSensitivity.RELATIVE)
    abstract val sourceDirectory: DirectoryProperty

    @get:OutputDirectory
    abstract val outputDirectory: DirectoryProperty

    @get:Inject
    abstract val fileSystemOperations: FileSystemOperations

    @TaskAction
    fun generate() {
        fileSystemOperations.sync {
            from(sourceDirectory)
            into(outputDirectory)
        }

        val directory = outputDirectory.get().asFile
        val parser = DocumentBuilderFactory.newInstance().apply {
            setFeature("http://apache.org/xml/features/disallow-doctype-decl", true)
        }.newDocumentBuilder()
        val translations = directory.listFiles().orEmpty()
            .filter { it.isDirectory && (it.name == "values" || it.name.startsWith("values-")) }
            .mapNotNull { folder ->
                val file = folder.resolve("strings.xml").takeIf { it.isFile }
                    ?: return@mapNotNull null
                val document = parser.parse(file)
                val strings = document.getElementsByTagName("string")
                val packed = (0 until strings.length)
                    .map { strings.item(it) as Element }
                    .filterNot { it.getAttribute("translatable") == "false" }
                    .groupBy { PackedStrings.forName(it.getAttribute("name")) }
                val values = PackedStrings.entries.associateWith { group ->
                    val elements = packed[group].orEmpty()
                    val texts = elements.associate { element ->
                        val builder = XmlStringBuilder().append(element.textContent)
                        val value = builder.getFlattenedXml()
                        check(value.success) { "${file.path}: ${builder.error}" }
                        element.getAttribute("name") to value.styleString.str
                    }

                    elements.forEachIndexed { index, element ->
                        if (folder.name == "values") {
                            // Keep R.string IDs for texts stored in raw resources.
                            element.textContent = group.marker(index)
                            element.setAttribute("translatable", "false")
                            element.removeAttribute("formatted")
                        } else {
                            element.parentNode.removeChild(element)
                        }
                    }
                    texts
                }
                TransformerFactory.newInstance().newTransformer().transform(
                    DOMSource(document),
                    StreamResult(file)
                )
                folder.name to values
            }.toMap()

        val fallback = checkNotNull(translations["values"])
        translations.forEach { (qualifiers, values) ->
            val raw = directory.resolve(qualifiers.replaceFirst("values", "raw"))
            raw.mkdirs()
            fallback.forEach { (group, defaults) ->
                val localized = values.getValue(group)
                val texts = defaults.map { (name, text) -> localized[name] ?: text }
                check(texts.none { '\u0000' in it })
                raw.resolve(group.fileName).writeText(texts.joinToString("\u0000"))
            }
        }
    }

    internal enum class PackedStrings(val fileName: String, private val prefix: Char) {
        Ui("ui_texts.txt", '\uE000'),
        Help("help_texts.txt", '\uE001'),
        Texture("texture_texts.txt", '\uE002'),
        Reference("reference_texts.txt", '\uE003');

        // Two private-use characters let the runtime read the table and index without parsing.
        fun marker(index: Int): String {
            check(index < 0x1900) { "Too many strings in $fileName" }
            return "$prefix${'\uE000' + index}"
        }

        companion object {
            fun forName(name: String): PackedStrings? = when {
                // Framework labels, layout attributes and Toast bypass getString calls in our code.
                name in frameworkStrings -> null
                name.startsWith("help_tip_") || name.startsWith("filter_help_") -> Help
                name == "texture_generation" || name == "texture_generation_sub" -> Ui
                name.startsWith("texture_") -> Texture
                name.startsWith("filename_pattern_help_") || name.startsWith("search_keywords_") -> Reference
                name == "model_already_downloaded" || name == "model_successfully_imported" ||
                        name == "model_download_required_sub" || name.startsWith("model_ram_") -> Ui

                name.startsWith("model_") -> Reference
                else -> Ui
            }

            private val frameworkStrings = setOf(
                "pick_color", "edit_screenshot", "screenshot", "qr_code", "document_scanner",
                "recognize_text", "resize_and_convert", "generate_palette", "image_with_cropper",
                "media_picker_selection_too_large",
                // The separate benchmark APK looks these up through PackageManager.
                "app_background", "app_background_photo", "app_theme_colors", "app_themes",
                "app_theme_add", "app_theme_start_from_scratch", "close", "customization",
                "dismiss_forever", "donation", "edit", "group", "image_toolbox_in_telegram",
                "ok", "pick_image", "settings", "single_edit", "single_edit_sub", "understood",
                "zoom", "create", "image", "tools"
            )
        }
    }
}