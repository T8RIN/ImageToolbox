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
import org.gradle.api.tasks.CacheableTask
import org.gradle.api.tasks.InputDirectory
import org.gradle.api.tasks.OutputDirectory
import org.gradle.api.tasks.PathSensitive
import org.gradle.api.tasks.PathSensitivity
import org.gradle.api.tasks.TaskAction

@CacheableTask
abstract class GenerateAppIconsTask : DefaultTask() {

    @get:InputDirectory
    @get:PathSensitive(PathSensitivity.RELATIVE)
    abstract val sourceDirectory: DirectoryProperty

    @get:OutputDirectory
    abstract val outputDirectory: DirectoryProperty

    @TaskAction
    fun generate() {
        val source = sourceDirectory.get().asFile
        val common = source.resolve("common")
        val output = outputDirectory.get().asFile
        output.deleteRecursively()

        val v26 = output.resolve("mipmap-anydpi-v26").apply { mkdirs() }
        val v33 = output.resolve("mipmap-anydpi-v33").apply { mkdirs() }
        val launcher = common.resolve("launcher.xml.template").readText()
        val monochrome = common.resolve("launcher_monochrome.xml.template").readText()
        val themed = common.resolve("themed.xml.template").readText()

        fun writeThemed(name: String, drawable: String) {
            v33.resolve("it_themed_$name.xml").writeText(
                themed.replace("@drawable/monochrome", drawable)
            )
        }

        val logo = "@drawable/it_logo_monochrome"
        writeThemed("plain", logo)
        source.listFiles().orEmpty().forEach { folder ->
            if (!folder.isDirectory || folder == common) return@forEach

            val name = folder.name
            val file = "it_launcher_$name.xml"
            val artwork = "@drawable/it_icon_$name"
            val mask = if (folder.resolve("drawable/it_mono_$name.xml").isFile) {
                "@drawable/it_mono_$name".also { writeThemed(name, it) }
            } else logo

            v26.resolve(file).writeText(launcher.replace("@drawable/artwork", artwork))
            v33.resolve(file).writeText(
                monochrome.replace("@drawable/artwork", artwork)
                    .replace("@drawable/monochrome", mask)
            )
        }
    }
}