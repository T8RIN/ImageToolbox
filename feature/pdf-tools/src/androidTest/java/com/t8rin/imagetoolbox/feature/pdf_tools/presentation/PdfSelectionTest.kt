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

package com.t8rin.imagetoolbox.feature.pdf_tools.presentation

import android.net.Uri
import androidx.core.net.toUri
import androidx.test.platform.app.InstrumentationRegistry
import com.arkivanov.decompose.DefaultComponentContext
import com.arkivanov.essenty.lifecycle.Lifecycle
import com.arkivanov.essenty.lifecycle.LifecycleRegistry
import com.arkivanov.essenty.lifecycle.destroy
import com.t8rin.imagetoolbox.core.domain.coroutines.DispatchersHolder
import com.t8rin.imagetoolbox.core.domain.image.ShareProvider
import com.t8rin.imagetoolbox.core.domain.saving.io.Writeable
import com.t8rin.imagetoolbox.core.utils.initAppContext
import com.t8rin.imagetoolbox.feature.pdf_tools.domain.PdfManager
import com.t8rin.imagetoolbox.feature.pdf_tools.domain.model.PdfCheckResult
import com.t8rin.imagetoolbox.feature.pdf_tools.domain.model.PdfCompareParams
import com.t8rin.imagetoolbox.feature.pdf_tools.presentation.common.BasePdfToolComponent
import com.t8rin.imagetoolbox.feature.pdf_tools.presentation.compare.screenLogic.ComparePdfToolComponent
import com.t8rin.imagetoolbox.feature.pdf_tools.presentation.compress.screenLogic.CompressPdfToolComponent
import com.t8rin.imagetoolbox.feature.pdf_tools.presentation.extract_images.screenLogic.ExtractImagesPdfToolComponent
import com.t8rin.imagetoolbox.feature.pdf_tools.presentation.merge.screenLogic.MergePdfToolComponent
import com.t8rin.imagetoolbox.feature.pdf_tools.presentation.ocr.screenLogic.OCRPdfToolComponent
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test
import java.lang.reflect.Proxy

class PdfSelectionTest {

    private val lifecycle = LifecycleRegistry(Lifecycle.State.CREATED)
    private val plain = "file:///plain.pdf".toUri()
    private val checks = mutableListOf<Pair<Uri, String?>>()
    private val cleared = mutableListOf<String?>()
    private val comparisons = mutableListOf<Pair<String, String>>()
    private var mergedInputs = emptyList<String>()
    private val report = "file:///comparison.pdf".toUri()
    private val manager = object : PdfManager by unused<PdfManager>() {
        override suspend fun checkPdf(uri: String, password: String?): PdfCheckResult {
            val file = uri.toUri()
            checks += file to password
            if (file == plain) return PdfCheckResult.Open(1)
            return if (password != null && password == file.lastPathSegment) {
                PdfCheckResult.Protected.Unlocked("$uri-unlocked", 1)
            } else PdfCheckResult.Protected.NeedsPassword
        }

        override suspend fun compressPdf(uri: String, quality: Float): String = "$uri-compressed"

        override suspend fun mergePdfs(uris: List<String>): String {
            mergedInputs = uris
            return "file:///merged.pdf"
        }

        override suspend fun comparePdfs(
            firstUri: String,
            secondUri: String,
            params: PdfCompareParams
        ): String {
            comparisons += firstUri to secondUri
            return report.toString()
        }

        override fun clearPdfCache(uri: String?) {
            cleared += uri
        }
    }

    @Test
    fun unlockingRetryingAndSkippingKeepsReadableFilesInSelectionOrder() =
        runBlocking(Dispatchers.Main) {
            val first = "file:///first".toUri()
            val skip = "file:///skip".toUri()
            val last = "file:///last".toUri()
            val component = CompressPdfToolComponent(
                initialUris = listOf(first, plain, skip, last),
                componentContext = DefaultComponentContext(lifecycle),
                onGoBack = {},
                onNavigate = {},
                pdfManager = manager,
                shareProvider = unused(),
                fileController = unused(),
                dispatchersHolder = unused()
            )
            try {
                await { component.passwordUri == first }
                component.setPassword("wrong")
                await { checks.size == 2 && component.passwordUri == first }
                component.setPassword("first")
                await { component.passwordUri == skip }
                component.dismissPassword()
                await { component.passwordUri == last }
                component.setPassword("last")
                await { component.canProcess }
                assertEquals(listOf(first, plain, last), component.uris)

                component.setUris(listOf(last, plain, first))
                assertEquals(
                    listOf(
                        "$last-unlocked-compressed".toUri(),
                        "$plain-compressed".toUri(),
                        "$first-unlocked-compressed".toUri()
                    ),
                    withTimeout(5_000) { component.prepareOutput().await() }
                )
                await { !component.isSaving }
                component.removeUri(last)
                assertEquals(listOf("$last-unlocked"), cleared)
                assertEquals(
                    listOf(
                        first to null, first to "wrong", first to "first",
                        plain to null,
                        skip to null,
                        last to null, last to "last"
                    ),
                    checks
                )
            } finally {
                lifecycle.destroy()
            }
            assertEquals(listOf("$last-unlocked", "$first-unlocked"), cleared)
        }

    @Test
    fun compareRequestsEachPasswordAndComparesUnlockedFiles() = runBlocking(Dispatchers.Main) {
        val first = "file:///first".toUri()
        val second = "file:///second".toUri()
        val component = ComparePdfToolComponent(
            initialUris = listOf(first),
            componentContext = DefaultComponentContext(lifecycle),
            onGoBack = {},
            onNavigate = {},
            pdfManager = manager,
            shareProvider = unused(),
            fileController = unused(),
            dispatchersHolder = unused()
        )
        try {
            await { component.showPasswordRequestDialog && component.passwordUri == first }
            component.setPassword("first")
            await { component.previewUri(first) != null }

            val incomplete = component.prepareOutput()
            component.setSecondUri(second)
            await { component.showPasswordRequestDialog && component.passwordUri == second }
            assertFalse(component.canProcess)
            component.setPassword("second")
            await { component.canProcess }
            assertFalse(component.showPasswordRequestDialog)

            assertEquals(listOf(report), withTimeout(5_000) { component.prepareOutput().await() })
            assertEquals(listOf("$first-unlocked" to "$second-unlocked"), comparisons)
            assertFalse(incomplete.isCompleted)

            await { !component.isSaving }
            component.setFirstUri(null)
            assertEquals(second, component.secondUri)
            assertFalse(component.canProcess)

            component.setFirstUri(first)
            await { component.passwordUri == first }
            component.dismissPassword()
            assertEquals(listOf(second), component.uris)
            component.setFirstUri(plain)
            await { component.canProcess }
            withTimeout(5_000) { component.prepareOutput().await() }
            assertEquals(plain.toString() to "$second-unlocked", comparisons.last())
        } finally {
            lifecycle.destroy()
        }
    }

    @Test
    fun mergeChecksEachFileOnceAndKeepsDuplicatesInOrder() = runBlocking(Dispatchers.Main) {
        val locked = "file:///locked".toUri()
        val component = MergePdfToolComponent(
            initialUris = null,
            componentContext = DefaultComponentContext(lifecycle),
            onGoBack = {},
            onNavigate = {},
            pdfManager = manager,
            shareProvider = unused(),
            fileController = unused(),
            dispatchersHolder = unused()
        )
        try {
            component.setUris(listOf(plain, locked, plain))
            await { component.passwordUri == locked }
            val incomplete = component.prepareOutput()
            component.setPassword("locked")
            await { component.canProcess }

            val output = withTimeout(5_000) { component.prepareOutput().await() }
            assertEquals(listOf("file:///merged.pdf".toUri()), output)
            assertEquals(
                listOf(plain.toString(), "$locked-unlocked", plain.toString()),
                mergedInputs
            )
            assertEquals(listOf(plain to null, locked to null, locked to "locked"), checks)
            assertFalse(incomplete.isCompleted)
        } finally {
            lifecycle.destroy()
        }
    }

    @Test
    fun sharingAfterOnePdfFailsSendsTheOtherAndReportsTheFailure() = runBlocking(Dispatchers.Main) {
        InstrumentationRegistry.getInstrumentation().targetContext.initAppContext()
        val archive = "file:///plain_extracted.zip"
        var shared = emptyList<String>()
        val failures = mutableListOf<Throwable>()
        var success = false
        val component = ExtractImagesPdfToolComponent(
            initialUris = listOf("file:///empty.pdf".toUri(), plain),
            componentContext = DefaultComponentContext(lifecycle),
            onGoBack = {},
            onNavigate = {},
            pdfManager = object : PdfManager by manager {
                override suspend fun checkPdf(uri: String, password: String?) =
                    PdfCheckResult.Open(1)

                override suspend fun extractImagesFromPdf(uri: String) =
                    archive.takeIf { uri == plain.toString() }
            },
            shareProvider = object : ShareProvider by unused<ShareProvider>() {
                override suspend fun shareUris(uris: List<String>) {
                    shared = uris
                }
            },
            fileController = unused(),
            dispatchersHolder = object : DispatchersHolder by unused<DispatchersHolder>() {
                override val ioDispatcher = Dispatchers.IO
            }
        )
        try {
            await { component.canProcess }
            component.performSharing(
                onSuccess = { success = true },
                onFailure = { failures += it }
            )
            await { shared.isNotEmpty() && !component.isSaving }
            assertEquals(listOf(archive), shared)
            assertEquals("empty.pdf", failures.single().message?.substringBefore('\n'))
            assertFalse(success)
        } finally {
            lifecycle.destroy()
        }
    }

    @Test
    fun sharingExtractedTextOnlyNumbersRepeatedNamesInEachBatch() = runBlocking(Dispatchers.Main) {
        InstrumentationRegistry.getInstrumentation().targetContext.initAppContext()
        val component = OCRPdfToolComponent(
            initialUris = listOf(
                "file:///first/temp.scan.pdf",
                "file:///notes.pdf",
                "file:///second/temp.scan.pdf",
                "file:///Notes.pdf"
            ).map(String::toUri),
            componentContext = DefaultComponentContext(lifecycle),
            onGoBack = {},
            onNavigate = {},
            pdfManager = object : PdfManager by manager {
                override suspend fun checkPdf(uri: String, password: String?) =
                    PdfCheckResult.Open(1)

                override suspend fun stripText(uri: String) = listOf(uri)
            },
            shareProvider = object : ShareProvider by unused<ShareProvider>() {
                override suspend fun cacheDataOrThrow(
                    filename: String,
                    writeData: suspend (Writeable) -> Unit
                ): String = "file:///cache/$filename"
            },
            fileController = unused(),
            dispatchersHolder = unused()
        )
        try {
            await { component.canProcess }
            repeat(2) {
                val output = withTimeout(5_000) { component.prepareOutput().await() }
                assertEquals(
                    listOf(
                        "temp.scan_extracted.txt",
                        "notes_extracted.txt",
                        "temp.scan_extracted (2).txt",
                        "Notes_extracted.txt"
                    ),
                    output.map { it.lastPathSegment }
                )
                await { !component.isSaving }
            }
        } finally {
            lifecycle.destroy()
        }
    }

    private fun BasePdfToolComponent.prepareOutput(): CompletableDeferred<List<Uri>> {
        val output = CompletableDeferred<List<Uri>>()
        prepareForSharing(
            onSuccess = { output.complete(it) },
            onFailure = { output.completeExceptionally(it) }
        )
        return output
    }

    private suspend fun await(condition: () -> Boolean) = withTimeout(5_000) {
        while (!condition()) delay(10)
    }

    private inline fun <reified T> unused(): T = Proxy.newProxyInstance(
        T::class.java.classLoader,
        arrayOf(T::class.java)
    ) { _, method, _ -> error("Unexpected call to ${method.name}") } as T
}