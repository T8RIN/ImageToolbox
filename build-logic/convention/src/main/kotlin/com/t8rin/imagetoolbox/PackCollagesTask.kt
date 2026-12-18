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

import groovy.json.JsonOutput
import groovy.json.JsonSlurper
import org.gradle.api.DefaultTask
import org.gradle.api.file.DirectoryProperty
import org.gradle.api.file.RegularFileProperty
import org.gradle.api.tasks.CacheableTask
import org.gradle.api.tasks.InputFile
import org.gradle.api.tasks.OutputDirectory
import org.gradle.api.tasks.PathSensitive
import org.gradle.api.tasks.PathSensitivity
import org.gradle.api.tasks.TaskAction
import org.tukaani.xz.LZMA2Options
import org.tukaani.xz.XZInputStream
import org.tukaani.xz.XZOutputStream
import java.io.ByteArrayOutputStream
import java.io.DataOutputStream
import java.util.zip.ZipInputStream

@CacheableTask
abstract class PackCollagesTask : DefaultTask() {

    @get:InputFile
    @get:PathSensitive(PathSensitivity.NONE)
    abstract val catalog: RegularFileProperty

    @get:OutputDirectory
    abstract val outputDirectory: DirectoryProperty

    @TaskAction
    fun pack() {
        val directory = outputDirectory.dir("collages").get().asFile
        directory.mkdirs()
        val source = catalog.get().asFile.inputStream().buffered()
        ZipInputStream(XZInputStream(source)).use { archive ->
            var count = 1
            // The first catalogs contain most of the masks. Keep them independently accessible.
            for (last in listOf(1, 2, 3, 4, 5, 10, 100)) {
                val file = directory.resolve("layouts_$last.xz")
                val stream = XZOutputStream(file.outputStream().buffered(), LZMA2Options(6))
                DataOutputStream(stream.buffered()).use { output ->
                    while (count <= last) {
                        check(archive.nextEntry?.name == "layouts_$count.json")
                        val bytes = packCatalog(archive.readBytes())
                        output.writeInt(bytes.size)
                        output.write(bytes)
                        count++
                    }
                }
            }
            check(archive.nextEntry == null)
        }
    }

    private fun packCatalog(json: ByteArray): ByteArray {
        val catalog = JsonSlurper().parse(json) as Map<*, *>
        val buffer = ByteArrayOutputStream()
        val output = DataOutputStream(buffer)
        val shapes = catalog["shapes"] as List<*>
        output.writeInt(shapes.size)
        for (shape in shapes) {
            val points = shape as List<*>
            output.writeInt(points.size)
            output.writeCoordinates(points.map { (it as Number).toDouble().toFloat().toBits() })
        }
        val definitions = catalog["masks"] as List<*>
        output.writeInt(definitions.size)
        val masks = definitions.map { mask ->
            val definition = mask as Map<*, *>
            val path = definition["path"] as String
            val commands = path.filter(Char::isLetter)
            val numbers = coordinate.findAll(path).map {
                it.value.toBigDecimal().movePointRight(4).intValueExact()
            }.toList()
            check(commands.fold(0) { size, command ->
                size + when (command) {
                    'M', 'L' -> 2
                    'Q' -> 4
                    'C' -> 6
                    'Z' -> 0
                    else -> error("Unsupported mask command $command")
                }
            } == numbers.size)
            output.writeInt(commands.length)
            output.writeBytes(commands)
            output.writeCoordinates(numbers)
            definition.filterKeys { it != "path" }
        }
        val entries = mapOf("masks" to masks, "layouts" to catalog["layouts"])
        output.write(JsonOutput.toJson(entries).toByteArray())
        return buffer.toByteArray()
    }

    private fun DataOutputStream.writeCoordinates(values: List<Int>) {
        var x = 0
        var y = 0
        for (value in values) {
            val delta = value - x
            x = y
            y = value
            var encoded = (delta shl 1) xor (delta shr 31)
            while (encoded ushr 7 != 0) {
                writeByte(encoded or 0x80)
                encoded = encoded ushr 7
            }
            writeByte(encoded)
        }
    }

    private companion object {
        val coordinate = Regex("-?\\d+(?:\\.\\d+)?")
    }
}