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
import org.gradle.process.ExecOperations
import java.io.File
import java.util.zip.ZipFile
import javax.inject.Inject

@CacheableTask
abstract class PackEmojiTask : DefaultTask() {

    @get:InputDirectory
    @get:PathSensitive(PathSensitivity.RELATIVE)
    abstract val sourceDirectory: DirectoryProperty

    @get:InputFile
    @get:PathSensitive(PathSensitivity.NONE)
    abstract val sevenZip: RegularFileProperty

    @get:OutputDirectory
    abstract val outputDirectory: DirectoryProperty

    @get:Inject
    abstract val fileSystemOperations: FileSystemOperations

    @get:Inject
    abstract val execOperations: ExecOperations

    @TaskAction
    fun pack() {
        fileSystemOperations.sync {
            from(sourceDirectory)
            into(outputDirectory.dir("lottie"))
        }

        val directory = outputDirectory.get().asFile.resolve("lottie")
        directory.walkTopDown().filter { it.extension == "lottie" }.forEach(::repack)
    }

    private fun repack(file: File) {
        val paths = ZipFile(file).use { archive ->
            val entries = archive.entries().asSequence().toList()
            if (entries.any { it.isDirectory || !it.name.endsWith(".json") }) return

            entries.map { entry ->
                val target = temporaryDir.resolve(entry.name).normalize()
                check(target.startsWith(temporaryDir))
                target.parentFile.mkdirs()
                archive.getInputStream(entry).use { input ->
                    target.outputStream().use { input.copyTo(it) }
                }
                target.normalizeZipPermissions()
                entry.name
            }
        }

        val packed = temporaryDir.resolve("packed.zip")
        packed.delete()
        execOperations.exec {
            workingDir(temporaryDir)
            commandLine(
                sevenZip.get().asFile,
                "a",
                "-bso0",
                "-tzip",
                "-mm=Deflate",
                "-mx=9",
                "-mtc=off",
                "-mtm=off",
                packed
            )
            args("--")
            args(paths)
        }
        if (packed.length() < file.length()) packed.copyTo(file, overwrite = true)
    }
}