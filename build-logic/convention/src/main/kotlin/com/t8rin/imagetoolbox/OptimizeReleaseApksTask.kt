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

import com.android.apksig.ApkVerifier
import com.android.build.api.artifact.ArtifactTransformationRequest
import org.gradle.api.DefaultTask
import org.gradle.api.file.DirectoryProperty
import org.gradle.api.file.RegularFileProperty
import org.gradle.api.provider.Property
import org.gradle.api.tasks.CacheableTask
import org.gradle.api.tasks.InputDirectory
import org.gradle.api.tasks.InputFile
import org.gradle.api.tasks.Internal
import org.gradle.api.tasks.Optional
import org.gradle.api.tasks.OutputDirectory
import org.gradle.api.tasks.PathSensitive
import org.gradle.api.tasks.PathSensitivity
import org.gradle.api.tasks.TaskAction
import org.gradle.process.ExecOperations
import org.tukaani.xz.ARM64Options
import org.tukaani.xz.ARMThumbOptions
import org.tukaani.xz.FilterOptions
import org.tukaani.xz.LZMA2Options
import org.tukaani.xz.X86Options
import org.tukaani.xz.XZOutputStream
import java.io.ByteArrayOutputStream
import java.io.DataOutputStream
import java.io.File
import java.security.DigestInputStream
import java.security.MessageDigest
import java.util.zip.ZipFile
import javax.inject.Inject

@CacheableTask
abstract class OptimizeReleaseApksTask : DefaultTask() {

    @get:InputDirectory
    @get:PathSensitive(PathSensitivity.RELATIVE)
    abstract val inputDirectory: DirectoryProperty

    @get:OutputDirectory
    abstract val outputDirectory: DirectoryProperty

    @get:InputFile
    @get:PathSensitive(PathSensitivity.NONE)
    abstract val zipalign: RegularFileProperty

    @get:InputFile
    @get:PathSensitive(PathSensitivity.NONE)
    abstract val readElf: RegularFileProperty

    @get:Optional
    @get:InputFile
    @get:PathSensitive(PathSensitivity.NONE)
    abstract val sevenZip: RegularFileProperty

    @get:Internal
    abstract val transformationRequest: Property<ArtifactTransformationRequest<OptimizeReleaseApksTask>>

    @get:Inject
    abstract val execOperations: ExecOperations

    @TaskAction
    fun optimize() {
        val executable = sevenZip.orNull?.asFile
        if (executable == null) {
            logger.warn("7-Zip not found in PATH, skipping APK recompression")
        }

        transformationRequest.get().submit(this) { artifact ->
            val input = File(artifact.outputFile)
            val output = outputDirectory.file(input.name).get().asFile
            output.parentFile.mkdirs()

            // CI signs the optimized APKs afterwards. Preserve signatures from signed IDE builds.
            if (ApkVerifier.Builder(input).build().verify().isVerified) {
                logger.lifecycle("Preserving already signed APK: ${input.name}")
                input.copyTo(output, overwrite = true)
            } else {
                val directory = temporaryDir.resolve(input.nameWithoutExtension)
                try {
                    val apk = executable?.let { repack(input, directory, it) } ?: input
                    execOperations.exec {
                        commandLine(zipalign.get().asFile, "-P", "16", "-f", "4", apk, output)
                    }
                } finally {
                    directory.deleteRecursively()
                }
                logger.lifecycle("${input.name}: saved ${(input.length() - output.length()) / 1024} KiB")
            }
            output
        }
    }

    private fun repack(
        input: File,
        directory: File,
        executable: File
    ): File {
        directory.deleteRecursively()
        val apk = input.copyTo(directory.resolve(input.name))

        val themes = "assets/code-preview/themes"
        val cMaps = "assets/com/tom_roush/fontbox/resources/cmap"
        val packed = ZipFile(input).use { zip ->
            val css = zip.packAssets(directory, themes) { it.endsWith(".min.css") }
            // Identity is used by ordinary PDFs. Keep it accessible without unpacking CJK maps.
            val maps = zip.packAssets(directory, cMaps) { !it.startsWith("Identity-") }
            css + maps
        }

        // Code Preview ships its own themes. The built-in themes are also compiled into the library.
        execOperations.exec {
            commandLine(executable, "d", "-bso0", "-ssc", "-tzip", apk, "assets/compose-highlight/themes/*.css")
            args(packed)
        }

        val entries = listOf(
            "classes*.dex",
            "lib/*/*.so",
            "AndroidManifest.xml",
            "res/*.xml",
            "res/*/*.xml",
            "res/*.ttf",
            "res/*.txt",
            "assets/com/tom_roush/*/resources/*/*",
            "assets/compose-highlight/*.js",
            "assets/svg/*/*.svg",
            "assets/face_detection_yunet_2026may.tflite",
            "assets/selfie_segmenter.tflite",
            "assets/version-RFB-320.tflite",
            "assets/u2netp.pack"
        )

        execOperations.exec {
            workingDir(directory)
            commandLine(executable, "x", "-bso0", "-ssc", "-aos", apk)
            args(entries)
        }

        val libraries = packNativeLibraries(directory)
        if (libraries.isNotEmpty()) {
            execOperations.exec {
                commandLine(executable, "d", "-bso0", "-ssc", "-tzip", apk)
                args(libraries.map { it.relativeTo(directory).invariantSeparatorsPath })
            }
            libraries.forEach { check(it.delete()) }
        }

        directory.walkTopDown()
            .filter { it.isFile && it != apk }
            .forEach { it.normalizeZipPermissions() }

        execOperations.exec {
            workingDir(directory)
            commandLine(
                executable,
                "a",
                "-bso0",
                "-ssc",
                "-tzip",
                "-mm=Deflate",
                "-mx=9",
                "-mtc=off",
                "-mtm=off",
                apk
            )
            args(entries)
        }
        execOperations.exec {
            workingDir(directory)
            commandLine(
                executable,
                "a",
                "-bso0",
                "-ssc",
                "-tzip",
                "-mx=0",
                "-mtc=off",
                "-mtm=off",
                apk,
                "$themes.xz",
                "$cMaps.xz"
            )
            if (libraries.isNotEmpty()) args("assets/native/*/index", "assets/native/*/*.so.xz")
        }
        return apk
    }

    private fun ZipFile.packAssets(
        directory: File,
        path: String,
        include: (String) -> Boolean
    ): List<String> {
        val prefix = "$path/"
        val files = entries().asSequence()
            .filter {
                !it.isDirectory && it.name.startsWith(prefix) && include(
                    it.name.removePrefix(
                        prefix
                    )
                )
            }
            .sortedBy { it.name }
            .toList()
        check(files.isNotEmpty()) { "Missing assets in $path" }

        val target = directory.resolve("$path.xz")
        target.parentFile.mkdirs()
        val options = LZMA2Options(6).apply { dictSize = 1 shl 20 }
        val stream = XZOutputStream(target.outputStream().buffered(), options)
        DataOutputStream(stream.buffered()).use { output ->
            output.writeInt(files.size)
            for (file in files) {
                output.writeUTF(file.name.removePrefix(prefix))
                output.writeInt(file.size.toInt())
                getInputStream(file).use { it.copyTo(output) }
            }
        }
        return files.map { it.name }
    }

    private fun packNativeLibraries(directory: File): List<File> {
        // The player loads its shared libraries directly through the Android linker.
        val keep = setOf("libdlplayer.so", "libdotlottie_player.so", "libc++_shared.so")
        val libraries = directory.resolve("lib").walkTopDown()
            .filter { it.isFile && it.extension == "so" && it.name !in keep }
            .sortedBy { it.relativeTo(directory).invariantSeparatorsPath }
            .toList()
        libraries.groupBy { it.parentFile.name }.forEach { (abi, files) ->
            val options = LZMA2Options(6).apply {
                dictSize = 3 * 1024 * 1024
                niceLen = 273
            }
            val filter: FilterOptions = when (abi) {
                "arm64-v8a" -> {
                    options.setLcLp(2, 2)
                    ARM64Options()
                }

                "armeabi-v7a" -> {
                    options.setLcLp(3, 1)
                    ARMThumbOptions()
                }

                "x86_64" -> {
                    options.setLcLp(4, 0)
                    X86Options()
                }

                else -> error("Unsupported ABI: $abi")
            }
            val target = directory.resolve("assets/native/$abi")
            target.mkdirs()
            val names = files.mapTo(mutableSetOf()) { it.name }
            val index = files.joinToString("\n") { library ->
                val packed = target.resolve("${library.name}.xz")
                val digest = MessageDigest.getInstance("SHA-256")
                DigestInputStream(library.inputStream().buffered(), digest).use { input ->
                    XZOutputStream(
                        packed.outputStream().buffered(),
                        arrayOf(filter, options)
                    ).use { output -> input.copyTo(output) }
                }
                val dependencies = readDependencies(library).filter { it in names }.sorted()
                (listOf(
                    library.name,
                    digest.digest().toHexString()
                ) + dependencies).joinToString(" ")
            }
            target.resolve("index").writeText(index)
        }
        return libraries
    }

    private fun readDependencies(library: File): List<String> {
        val output = ByteArrayOutputStream()
        execOperations.exec {
            commandLine(readElf.get().asFile, "-d", library)
            standardOutput = output
        }
        return output.toString(Charsets.UTF_8).lineSequence()
            .filter { "(NEEDED)" in it }
            .map { it.substringAfter('[').substringBefore(']') }
            .toList()
    }
}