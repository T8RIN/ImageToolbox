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

import org.gradle.api.DefaultTask
import org.gradle.api.file.DirectoryProperty
import org.gradle.api.file.FileSystemOperations
import org.gradle.api.file.RegularFileProperty
import org.gradle.api.tasks.CacheableTask
import org.gradle.api.tasks.InputDirectory
import org.gradle.api.tasks.InputFile
import org.gradle.api.tasks.OutputDirectory
import org.gradle.api.tasks.PathSensitive
import org.gradle.api.tasks.PathSensitivity
import org.gradle.api.tasks.TaskAction
import org.w3c.dom.Element
import java.util.Properties
import javax.inject.Inject
import javax.xml.parsers.DocumentBuilderFactory
import javax.xml.transform.TransformerFactory
import javax.xml.transform.dom.DOMSource
import javax.xml.transform.stream.StreamResult

@CacheableTask
abstract class PackStringsTask : DefaultTask() {

    @get:InputDirectory
    @get:PathSensitive(PathSensitivity.RELATIVE)
    abstract val sourceDirectory: DirectoryProperty

    @get:InputFile
    @get:PathSensitive(PathSensitivity.NONE)
    abstract val markersFile: RegularFileProperty

    @get:OutputDirectory
    abstract val outputDirectory: DirectoryProperty

    @get:Inject
    abstract val fileSystemOperations: FileSystemOperations

    @TaskAction
    fun pack() {
        fileSystemOperations.sync {
            from(sourceDirectory)
            into(outputDirectory)
        }

        val markers = Properties().apply {
            markersFile.get().asFile.bufferedReader().use { load(it) }
        }
        val parser = DocumentBuilderFactory.newInstance().apply {
            setFeature("http://apache.org/xml/features/disallow-doctype-decl", true)
        }.newDocumentBuilder()
        val transformer = TransformerFactory.newInstance().newTransformer()
        outputDirectory.get().asFile.listFiles().orEmpty().forEach { folder ->
            if (folder.name != "values" && !folder.name.startsWith("values-")) return@forEach
            val file = folder.resolve("${folder.name}.xml")
            val document = parser.parse(file)
            val strings = document.getElementsByTagName("string")
            if (strings.length == 0) return@forEach
            val elements = (0 until strings.length).map { strings.item(it) as Element }
            for (element in elements) {
                val marker = markers.getProperty(element.getAttribute("name")) ?: continue
                if (folder.name == "values") {
                    element.textContent = marker
                    element.setAttribute("translatable", "false")
                    element.removeAttribute("formatted")
                } else {
                    element.parentNode.removeChild(element)
                }
            }
            transformer.transform(DOMSource(document), StreamResult(file))
        }
    }
}