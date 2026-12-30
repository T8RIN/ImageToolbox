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

package com.t8rin.imagetoolbox.core.ksp.processor

import com.google.devtools.ksp.impl.KotlinSymbolProcessing
import com.google.devtools.ksp.processing.KSPJvmConfig
import com.google.devtools.ksp.processing.KSPLogger
import com.google.devtools.ksp.processing.SymbolProcessorProvider
import com.google.devtools.ksp.symbol.KSNode
import org.jetbrains.kotlin.cli.common.ExitCode
import org.jetbrains.kotlin.cli.jvm.K2JVMCompiler
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.rules.TemporaryFolder
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.PrintStream

internal class KspFixture(
    temporary: TemporaryFolder,
    private val processor: SymbolProcessorProvider,
    vararg dependencies: File
) {
    private val root = temporary.newFolder()
    private val sources = root.resolve("sources").apply { mkdirs() }
    private val generated = root.resolve("generated")
    val classes = root.resolve("classes")
    private val errors = mutableListOf<String>()
    private val libraries = listOf(
        File(Unit::class.java.protectionDomain.codeSource.location.toURI())
    ) + dependencies

    val generatedSources
        get() = generated.walkTopDown().filter { it.extension == "kt" }.toList()

    fun source(name: String, text: String) {
        sources.resolve(name).writeText(text.trimIndent())
    }

    fun removeSource(name: String) {
        assertTrue(sources.resolve(name).delete())
    }

    fun processSuccessfully(vararg changed: String) {
        val result = process(changed)
        assertEquals(errors.joinToString("\n"), KotlinSymbolProcessing.ExitCode.OK, result)
        assertTrue(errors.joinToString("\n"), errors.isEmpty())
    }

    fun assertError(message: String, vararg changed: String) {
        assertEquals(KotlinSymbolProcessing.ExitCode.PROCESSING_ERROR, process(changed))
        assertTrue(errors.joinToString("\n"), errors.any { message in it })
    }

    private fun process(changed: Array<out String>): KotlinSymbolProcessing.ExitCode {
        val files = changed.map { sources.resolve(it) }
        val config = KSPJvmConfig.Builder().apply {
            moduleName = "ksp-fixture"
            sourceRoots = listOf(sources)
            incremental = files.isNotEmpty()
            modifiedSources = files.filter(File::isFile)
            removedSources = files.filterNot(File::isFile)
            libraries = this@KspFixture.libraries
            projectBaseDir = root
            outputBaseDir = generated
            cachesDir = root.resolve("cache")
            classOutputDir = generated.resolve("classes")
            kotlinOutputDir = generated.resolve("kotlin")
            javaOutputDir = generated.resolve("java")
            resourceOutputDir = generated.resolve("resources")
            jdkHome = File(System.getProperty("java.home"))
            jvmTarget = "17"
            languageVersion = KotlinVersion.CURRENT.let { "${it.major}.${it.minor}" }
            apiVersion = languageVersion
        }.build()
        val logger = object : KSPLogger {
            override fun logging(message: String, symbol: KSNode?) = Unit
            override fun info(message: String, symbol: KSNode?) = Unit
            override fun warn(message: String, symbol: KSNode?) = Unit
            override fun error(message: String, symbol: KSNode?) {
                errors += message
            }

            override fun exception(e: Throwable) {
                errors += e.stackTraceToString()
            }
        }
        // Match KspAAWorkerAction so only unchanged outputs are restored from the incremental cache.
        generated.deleteRecursively()
        return KotlinSymbolProcessing(
            config,
            listOf(processor),
            logger
        ).execute()
    }

    fun compile(generated: List<File> = generatedSources) {
        val output = ByteArrayOutputStream()
        val args = listOf(
            "-no-stdlib", "-no-reflect", "-jvm-target", "17",
            "-classpath", libraries.joinToString(File.pathSeparator),
            "-d", classes.path
        ) + (sources.listFiles().orEmpty().toList() + generated).map(File::getPath)
        val result = K2JVMCompiler().exec(PrintStream(output), *args.toTypedArray())
        assertEquals(output.toString(), ExitCode.OK, result)
    }
}