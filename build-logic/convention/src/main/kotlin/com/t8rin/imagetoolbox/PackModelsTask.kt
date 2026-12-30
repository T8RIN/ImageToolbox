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
import org.gradle.api.tasks.CacheableTask
import org.gradle.api.tasks.InputDirectory
import org.gradle.api.tasks.OutputDirectory
import org.gradle.api.tasks.PathSensitive
import org.gradle.api.tasks.PathSensitivity
import org.gradle.api.tasks.TaskAction
import java.io.DataOutputStream
import javax.inject.Inject

@CacheableTask
abstract class PackModelsTask : DefaultTask() {

    @get:InputDirectory
    @get:PathSensitive(PathSensitivity.RELATIVE)
    abstract val sourceDirectory: DirectoryProperty

    @get:OutputDirectory
    abstract val outputDirectory: DirectoryProperty

    @get:Inject
    abstract val fileSystemOperations: FileSystemOperations

    @TaskAction
    fun pack() {
        fileSystemOperations.sync {
            from(sourceDirectory)
            exclude("u2netp.tflite")
            into(outputDirectory)
        }

        // Group corresponding bytes of nearby weights so Deflate can compress them together.
        val model = sourceDirectory.file("u2netp.tflite").get().asFile.readBytes()
        check(model.size % Float.SIZE_BYTES == 0)
        val target = outputDirectory.file("u2netp.pack").get().asFile
        DataOutputStream(target.outputStream().buffered()).use { output ->
            val blockSize = 256 * 1024
            output.writeInt(blockSize)
            for (start in model.indices step blockSize) {
                val end = minOf(start + blockSize, model.size)
                for (offset in 0 until Float.SIZE_BYTES) {
                    for (index in start + offset until end step Float.SIZE_BYTES) {
                        output.writeByte(model[index].toInt())
                    }
                }
            }
        }
    }
}