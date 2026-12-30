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

import android.graphics.Bitmap
import android.graphics.Color
import android.net.Uri
import androidx.core.graphics.createBitmap
import androidx.core.net.toUri
import androidx.test.filters.SdkSuppress
import androidx.test.platform.app.InstrumentationRegistry
import com.arkivanov.decompose.DefaultComponentContext
import com.arkivanov.essenty.lifecycle.Lifecycle
import com.arkivanov.essenty.lifecycle.LifecycleRegistry
import com.arkivanov.essenty.lifecycle.destroy
import com.t8rin.imagetoolbox.core.domain.coroutines.DispatchersHolder
import com.t8rin.imagetoolbox.core.domain.image.ImageCompressor
import com.t8rin.imagetoolbox.core.domain.image.ImageGetter
import com.t8rin.imagetoolbox.core.domain.image.ImageShareProvider
import com.t8rin.imagetoolbox.core.domain.image.ShareProvider
import com.t8rin.imagetoolbox.core.domain.image.model.ImageFormat
import com.t8rin.imagetoolbox.core.domain.image.model.ImageInfo
import com.t8rin.imagetoolbox.core.domain.model.MimeType
import com.t8rin.imagetoolbox.core.domain.model.OffsetModel
import com.t8rin.imagetoolbox.core.domain.saving.FileController
import com.t8rin.imagetoolbox.core.domain.saving.io.Writeable
import com.t8rin.imagetoolbox.core.domain.saving.model.ImageSaveTarget
import com.t8rin.imagetoolbox.core.domain.saving.model.SaveResult
import com.t8rin.imagetoolbox.core.domain.saving.model.SaveTarget
import com.t8rin.imagetoolbox.core.ui.utils.navigation.Screen
import com.t8rin.imagetoolbox.core.utils.initAppContext
import com.t8rin.imagetoolbox.feature.draw.domain.DrawPathMode
import com.t8rin.imagetoolbox.feature.pdf_tools.domain.PdfManager
import com.t8rin.imagetoolbox.feature.pdf_tools.domain.model.ExtractPagesAction
import com.t8rin.imagetoolbox.feature.pdf_tools.domain.model.PdfCheckResult
import com.t8rin.imagetoolbox.feature.pdf_tools.domain.model.PdfCompareParams
import com.t8rin.imagetoolbox.feature.pdf_tools.domain.model.PdfExtractPagesParams
import com.t8rin.imagetoolbox.feature.pdf_tools.domain.model.PdfMarkup
import com.t8rin.imagetoolbox.feature.pdf_tools.domain.model.PdfMarkupMode
import com.t8rin.imagetoolbox.feature.pdf_tools.domain.model.PdfMarkupPage
import com.t8rin.imagetoolbox.feature.pdf_tools.domain.model.PdfPageEdits
import com.t8rin.imagetoolbox.feature.pdf_tools.domain.model.PdfPageRenderMode
import com.t8rin.imagetoolbox.feature.pdf_tools.domain.model.PrintPdfParams
import com.t8rin.imagetoolbox.feature.pdf_tools.presentation.common.BasePdfToolComponent
import com.t8rin.imagetoolbox.feature.pdf_tools.presentation.compare.screenLogic.ComparePdfToolComponent
import com.t8rin.imagetoolbox.feature.pdf_tools.presentation.compress.screenLogic.CompressPdfToolComponent
import com.t8rin.imagetoolbox.feature.pdf_tools.presentation.extract_images.screenLogic.ExtractImagesPdfToolComponent
import com.t8rin.imagetoolbox.feature.pdf_tools.presentation.extract_pages.screenLogic.ExtractPagesPdfToolComponent
import com.t8rin.imagetoolbox.feature.pdf_tools.presentation.markup.screenLogic.MarkupPdfToolComponent
import com.t8rin.imagetoolbox.feature.pdf_tools.presentation.merge.screenLogic.MergePdfToolComponent
import com.t8rin.imagetoolbox.feature.pdf_tools.presentation.ocr.screenLogic.OCRPdfToolComponent
import com.t8rin.imagetoolbox.feature.pdf_tools.presentation.preview.screenLogic.PreviewPdfToolComponent
import com.t8rin.imagetoolbox.feature.pdf_tools.presentation.print.screenLogic.PrintPdfToolComponent
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.job
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.IOException
import java.lang.reflect.Proxy

class PdfSelectionTest {

    private val lifecycle = LifecycleRegistry(Lifecycle.State.CREATED)
    private val plain = "file:///plain.pdf".toUri()
    private val checks = mutableListOf<Pair<Uri, String?>>()
    private val cleared = mutableListOf<String?>()
    private val comparisons = mutableListOf<Pair<String, String>>()
    private var mergedInputs = emptyList<String>()
    private val report = "file:///comparison.pdf".toUri()
    private val stroke = PdfMarkup(
        mode = PdfMarkupMode.Draw,
        color = Color.BLUE,
        size = 2f,
        points = listOf(
            OffsetModel(
                x = 10f,
                y = 20f
            ),
            OffsetModel(
                x = 40f,
                y = 30f
            )
        )
    )
    private val manager = object : PdfManager by unused<PdfManager>() {
        override suspend fun checkPdf(uri: String, password: String?): PdfCheckResult {
            val file = uri.toUri()
            checks += file to password
            if (file == plain) return PdfCheckResult.Open(1)
            return if (password != null && password == file.lastPathSegment) {
                PdfCheckResult.Protected.Unlocked("$uri-unlocked", 1)
            } else PdfCheckResult.Protected.NeedsPassword
        }

        override suspend fun compressPdf(
            uri: String,
            quality: Float,
            maxDpi: Int,
            lossless: Boolean
        ): String = "$uri-compressed"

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
                screen = Screen.PdfTools.Compress(listOf(first, plain, skip, last)),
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
            screen = Screen.PdfTools.ComparePdf(listOf(first)),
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
            screen = Screen.PdfTools.Merge(),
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

            val assistant = component.assistantScreen()
            assertEquals(Screen.PdfTools.Merge(), assistant.source)
            assertEquals(listOf(plain, locked), assistant.selectedUris)
            assertEquals("PdfTools_Merge", assistant.parameters["toolKey"])
            assertEquals("true", assistant.parameters["haveChanges"])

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
    fun replacingPdfsCancelsUnlockAndDiscardsALateCopy() = runBlocking(Dispatchers.Main) {
        val locked = "file:///locked".toUri()
        val pending = CompletableDeferred<Job>()
        val finish = CompletableDeferred<Unit>()
        lateinit var component: MergePdfToolComponent
        component = MergePdfToolComponent(
            screen = Screen.PdfTools.Merge(listOf(locked)),
            componentContext = DefaultComponentContext(lifecycle),
            onGoBack = {},
            onNavigate = {},
            pdfManager = object : PdfManager by manager {
                override suspend fun checkPdf(
                    uri: String,
                    password: String?
                ): PdfCheckResult {
                    if (password == "pending") {
                        pending.complete(currentCoroutineContext().job)
                        awaitCancellation()
                    }
                    val result = manager.checkPdf(uri, password)
                    if (result is PdfCheckResult.Protected.Unlocked) {
                        finish.await()
                        component.setUris(listOf(plain))
                    }
                    return result
                }
            },
            shareProvider = unused(),
            fileController = unused(),
            dispatchersHolder = unused()
        )
        try {
            await { component.passwordUri == locked }
            component.setPassword("pending")
            val job = withTimeout(5_000) { pending.await() }
            component.setUris(listOf(plain))
            await { job.isCancelled && component.previewUri(plain) == plain }
            assertTrue(cleared.isEmpty())

            component.setUris(listOf(locked))
            await { component.passwordUri == locked }
            component.setPassword("locked")
            await { checks.last().second == "locked" }
            finish.complete(Unit)
            await { component.previewUri(plain) == plain && cleared.isNotEmpty() }
            assertNull(component.previewUri(locked))
            assertEquals(listOf("$locked-unlocked"), cleared)
        } finally {
            lifecycle.destroy()
        }
    }

    @Test
    @SdkSuppress(minSdkVersion = 28)
    fun replacingAndClosingPreviewClearsOnlyTemporaryCopies() = runBlocking(Dispatchers.Main) {
        val marked = "file:///marked.pdf".toUri()
        val preview = "file:///preview.pdf".toUri()
        val broken = "file:///broken.pdf".toUri()
        val slow = "file:///slow.pdf".toUri()
        val pending = CompletableDeferred<Job>()
        val component = PreviewPdfToolComponent(
            screen = Screen.PdfTools.Preview(marked),
            componentContext = DefaultComponentContext(lifecycle),
            onGoBack = {},
            onNavigate = {},
            pdfManager = object : PdfManager by manager {
                override fun setMasterPassword(password: String?) = Unit

                override suspend fun checkPdf(uri: String) = if (uri == broken.toString()) {
                    PdfCheckResult.Failure(IOException())
                } else PdfCheckResult.Open(1)

                override suspend fun getPdfPreview(uri: String): String = when (uri) {
                    marked.toString() -> preview.toString()
                    slow.toString() -> {
                        pending.complete(currentCoroutineContext().job)
                        awaitCancellation()
                    }

                    else -> uri
                }
            },
            shareProvider = unused(),
            fileController = unused(),
            dispatchersHolder = unused()
        )
        try {
            await { component.previewUri == preview }
            assertEquals(marked, component.uri)
            component.setUri(slow)
            await { pending.isCompleted }
            assertTrue(component.isImageLoading)
            component.setUri(broken)
            await { component.componentScope.coroutineContext.job.children.none() }
            assertTrue(pending.await().isCancelled)
            assertFalse(component.isImageLoading)
            assertNull(component.previewUri)
            component.setUri(plain)
            await { component.previewUri == plain }
            assertEquals(listOf(plain), component.assistantScreen().selectedUris)
            assertEquals(listOf(preview.toString()), cleared)
            component.setUri(marked)
            await { component.previewUri == preview }
            assertEquals(listOf(preview.toString()), cleared)
        } finally {
            lifecycle.destroy()
        }
        assertEquals(listOf(preview.toString(), preview.toString()), cleared)
    }

    @Test
    fun markupHistoryFollowsPagesAndRestoresClearedAnnotations() = runBlocking(Dispatchers.Main) {
        val first = PdfPageEdits(added = listOf(stroke))
        val second = PdfPageEdits(
            added = listOf(stroke.copy(color = Color.RED)),
            removed = setOf(0)
        )
        val both = mapOf(0 to first, 1 to second)
        val component = markupComponent()
        try {
            component.awaitPage(0)
            component.addMark(stroke)
            component.updateDrawPathMode(DrawPathMode.OutlinedStar())
            component.updateDrawMode(PdfMarkupMode.Text)
            component.selectPage(1)
            component.awaitPage(1)
            assertEquals(PdfMarkupMode.Text, component.drawMode)
            component.updateDrawMode(PdfMarkupMode.Marker)
            assertEquals(DrawPathMode.OutlinedStar(), component.drawPathMode)
            component.updatePage(second)
            component.awaitPage(1)
            assertEquals(both, component.edits)
            assertTrue(component.haveChanges)
            assertTrue(component.canUndo)

            component.clearPage()
            component.awaitPage(1)
            assertEquals(mapOf(0 to first), component.edits)
            component.undo()
            component.awaitPage(1)
            assertEquals(both, component.edits)
            assertTrue(component.canRedo)

            component.undo()
            component.awaitPage(1)
            assertEquals(mapOf(0 to first), component.edits)
            component.undo()
            component.awaitPage(0)
            assertTrue(component.edits.isEmpty())
            assertFalse(component.haveChanges)
            assertFalse(component.canUndo)

            component.redo()
            assertEquals(mapOf(0 to first), component.edits)
            component.redo()
            component.awaitPage(1)
            assertEquals(both, component.edits)
            component.redo()
            component.awaitPage(1)
            assertEquals(mapOf(0 to first), component.edits)
            assertFalse(component.canRedo)
            assertTrue(component.haveChanges)
        } finally {
            lifecycle.destroy()
        }
    }

    @Test
    fun openingAnotherPdfClearsMarkupAndIgnoresAnOlderRender() = runBlocking(Dispatchers.Main) {
        val slow = "file:///slow.pdf".toUri()
        val latest = "file:///latest.pdf".toUri()
        val checking = CompletableDeferred<Unit>()
        val checked = CompletableDeferred<Unit>()
        val rendering = CompletableDeferred<Job>()
        val component = markupComponent(
            pdfManager = object : PdfManager by manager {
                override suspend fun checkPdf(
                    uri: String,
                    password: String?
                ): PdfCheckResult {
                    if (uri == slow.toString()) {
                        checking.complete(Unit)
                        checked.await()
                    }
                    return PdfCheckResult.Open(2)
                }
            },
            beforeRender = { uri, _ ->
                if (uri == slow.toString()) {
                    rendering.complete(currentCoroutineContext().job)
                    awaitCancellation()
                }
            }
        )
        try {
            component.awaitPage(0)
            component.addMark(stroke)
            component.setUri(plain)
            assertEquals(listOf(stroke), component.pageEdits.added)

            component.setUri(slow)
            await { checking.isCompleted }
            assertEquals(slow, component.uri)
            assertNull(component.page)
            assertTrue(component.edits.isEmpty())
            assertFalse(component.haveChanges)
            assertFalse(component.canUndo)
            assertFalse(component.canRedo)
            component.addMark(stroke)
            assertTrue(component.edits.isEmpty())

            checked.complete(Unit)
            await { rendering.isCompleted }
            assertTrue(component.isImageLoading)
            component.setUri(latest)
            withTimeout(5_000) { rendering.await().join() }
            assertTrue(rendering.await().isCancelled)
            component.awaitPage(0)
            assertEquals(latest, component.uri)
            assertTrue(component.edits.isEmpty())
            assertFalse(component.canUndo)
            assertFalse(component.canRedo)
        } finally {
            lifecycle.destroy()
        }
    }

    @Test
    fun pageSelectionAndUndoCancelPendingMarkupRenders() = runBlocking(Dispatchers.Main) {
        var pending = CompletableDeferred<Job>()
        var pause = false
        val component = markupComponent(
            beforeRender = { _, index ->
                if (pause && index == 1) {
                    pending.complete(currentCoroutineContext().job)
                    awaitCancellation()
                }
            }
        )
        try {
            val edit = PdfPageEdits(added = listOf(stroke))
            component.awaitPage(0)
            component.updatePage(edit)
            component.selectPage(1)
            component.awaitPage(1)
            component.updatePage(edit)
            component.selectPage(0)
            component.awaitPage(0)

            pause = true
            component.selectPage(1)
            await { pending.isCompleted }
            assertEquals(1, component.targetPage)
            assertEquals(0, component.pageIndex)
            component.selectPage(0)
            assertEquals(0, component.targetPage)
            withTimeout(5_000) { pending.await().join() }
            component.awaitPage(0)

            pending = CompletableDeferred()
            component.undo()
            await { pending.isCompleted }
            component.undo()
            withTimeout(5_000) { pending.await().join() }
            component.awaitPage(0)
            assertTrue(component.edits.isEmpty())
            assertFalse(component.haveChanges)
            assertTrue(component.canRedo)
        } finally {
            lifecycle.destroy()
        }
    }

    @Test
    fun markupRetriesTheSelectedPdfWithTheEnteredPassword() = runBlocking(Dispatchers.Main) {
        val locked = "file:///locked".toUri()
        val component = markupComponent(pdfManager = manager)
        try {
            component.awaitPage(0)
            component.setUri(locked)
            await { component.showPasswordRequestDialog }
            assertEquals(locked, component.uri)
            assertNull(component.page)

            component.setPassword("wrong")
            component.setUri(component.uri)
            await { component.showPasswordRequestDialog }
            assertEquals(locked to "wrong", checks.last())

            component.setPassword("locked")
            component.setUri(component.uri)
            component.awaitPage(0)
            assertEquals("$locked-unlocked".toUri(), component.uri)
            component.selectPage(1)
            component.awaitPage(1)

            val next = "file:///next".toUri()
            component.setUri(next)
            await { component.showPasswordRequestDialog }
            assertEquals(next to null, checks.last())
        } finally {
            lifecycle.destroy()
        }
    }

    @Test
    fun dismissingMarkupPasswordClosesTheTool() = runBlocking(Dispatchers.Main) {
        var closed = false
        val component = markupComponent(
            pdfManager = manager,
            onGoBack = { closed = true }
        )
        try {
            component.awaitPage(0)
            component.setUri("file:///locked".toUri())
            await { component.showPasswordRequestDialog }
            component.dismissPassword()
            assertTrue(closed)
            assertFalse(component.showPasswordRequestDialog)
        } finally {
            lifecycle.destroy()
        }
    }

    @Test
    fun lateUnlockDoesNotReplaceTheSelectedPdf() = runBlocking(Dispatchers.Main) {
        val locked = "file:///locked".toUri()
        val finish = CompletableDeferred<Unit>()
        val component = markupComponent(
            pdfManager = object : PdfManager by manager {
                override suspend fun checkPdf(
                    uri: String,
                    password: String?
                ): PdfCheckResult {
                    val result = manager.checkPdf(
                        uri = uri,
                        password = password
                    )
                    if (result is PdfCheckResult.Protected.Unlocked) finish.await()
                    return result
                }
            }
        )
        try {
            component.awaitPage(0)
            component.setUri(locked)
            await { component.showPasswordRequestDialog }
            component.setPassword("locked")
            component.setUri(component.uri)
            await { checks.last().second == "locked" }
            component.setUri(plain)
            component.awaitPage(0)
            component.addMark(stroke)
            finish.complete(Unit)
            await { component.componentScope.coroutineContext.job.children.none() }
            assertEquals(plain, component.uri)
            assertEquals(listOf(stroke), component.pageEdits.added)
            assertEquals(listOf("$locked-unlocked"), cleared)
        } finally {
            finish.complete(Unit)
            lifecycle.destroy()
        }
    }

    @Test
    fun failedReplacementLeavesNoPreviousPageOrEdits() = runBlocking(Dispatchers.Main) {
        val broken = "file:///broken.pdf".toUri()
        val component = markupComponent(
            pdfManager = object : PdfManager by manager {
                override suspend fun checkPdf(
                    uri: String,
                    password: String?
                ) = if (uri == plain.toString()) {
                    PdfCheckResult.Open(2)
                } else PdfCheckResult.Failure(IOException())
            }
        )
        try {
            component.awaitPage(0)
            component.addMark(stroke)
            component.setUri(broken)
            await { component.componentScope.coroutineContext.job.children.none() }
            assertEquals(broken, component.uri)
            assertNull(component.page)
            assertFalse(component.isImageLoading)
            assertTrue(component.edits.isEmpty())
            component.setUri(plain)
            component.awaitPage(0)
            assertFalse(component.canUndo)
        } finally {
            lifecycle.destroy()
        }
    }

    @Test
    fun failedPageChangeRestoresThePreviewAfterErasingAnAnnotation() =
        runBlocking(Dispatchers.Main) {
            var failed = false
            val component = markupComponent(
                beforeRender = { _, index ->
                    if (index == 1) {
                        failed = true
                        throw IOException()
                    }
                }
            )
            try {
                component.awaitPage(0)
                val edits = PdfPageEdits(removed = setOf(1))
                component.updatePage(edits)
                component.selectPage(1)
                await { failed }
                component.awaitPage(0)
                assertEquals(edits.removed, component.page?.removed)
            } finally {
                lifecycle.destroy()
            }
        }

    @Test
    fun unchangedMarkupCopiesThePdfWithoutRewritingTheSource() = runBlocking(Dispatchers.Main) {
        InstrumentationRegistry.getInstrumentation().targetContext.initAppContext()
        val saved = mutableListOf<Pair<String, String>>()
        val copied = mutableListOf<String>()
        val component = markupComponent(
            fileController = object : FileController by unused<FileController>() {
                override suspend fun transferBytes(
                    fromUri: String,
                    toUri: String
                ): SaveResult {
                    saved += fromUri to toUri
                    return SaveResult.Success(savingPath = toUri)
                }

                override suspend fun transferBytes(
                    fromUri: String,
                    to: Writeable
                ): SaveResult {
                    copied += fromUri
                    return SaveResult.Success(savingPath = "")
                }
            },
            shareProvider = object :
                ImageShareProvider<Bitmap> by unused<ImageShareProvider<Bitmap>>() {
                override suspend fun cacheDataOrThrow(
                    filename: String,
                    writeData: suspend (Writeable) -> Unit
                ): String {
                    writeData(unused())
                    return "content://cache/$filename"
                }
            }
        )
        try {
            component.awaitPage(0)
            val target = "file:///output.pdf".toUri()
            listOf(plain, "file:/plain.pdf".toUri(), target).forEach {
                component.saveTo(it)
                await { component.componentScope.coroutineContext.job.children.none() }
            }
            assertEquals(listOf(plain.toString() to target.toString()), saved)

            component.addMark(stroke)
            component.undo()
            val output = withTimeout(5_000) { component.prepareOutput().await() }
            assertEquals(listOf("content://cache/plain.pdf".toUri()), output)
            assertEquals(listOf(plain.toString()), copied)
            assertFalse(component.haveChanges)
            assertTrue(component.canRedo)
        } finally {
            lifecycle.destroy()
        }
        assertTrue(cleared.isEmpty())
    }

    @Test
    fun cancellingMarkupExportClearsItsPendingFile() = runBlocking(Dispatchers.Main) {
        lateinit var component: MarkupPdfToolComponent
        component = markupComponent(
            pdfManager = object : PdfManager by markupManager {
                override suspend fun markupPdf(
                    uri: String,
                    edits: Map<Int, PdfPageEdits>
                ): String {
                    component.cancelSaving()
                    return "$uri-marked"
                }
            }
        )
        try {
            component.awaitPage(0)
            component.updatePage(PdfPageEdits(added = listOf(stroke)))
            val output = component.prepareOutput()
            await { cleared.isNotEmpty() }
            assertEquals(listOf("$plain-marked"), cleared)
            assertFalse(component.isSaving)
            assertFalse(output.isCompleted)
            assertTrue(component.haveChanges)
        } finally {
            lifecycle.destroy()
        }
    }

    @Test
    fun savingMarkupDoesNotMarkTheNextPdfAsSaved() = runBlocking(Dispatchers.Main) {
        val saved = CompletableDeferred<Unit>()
        val next = "file:///next.pdf".toUri()
        val edits = PdfPageEdits(added = listOf(stroke))
        val component = markupComponent(
            pdfManager = object : PdfManager by markupManager {
                override suspend fun markupPdf(
                    uri: String,
                    edits: Map<Int, PdfPageEdits>
                ): String = "$uri-marked"
            },
            fileController = object : FileController by unused<FileController>() {
                override suspend fun transferBytes(
                    fromUri: String,
                    toUri: String
                ): SaveResult {
                    saved.await()
                    return SaveResult.Success(savingPath = toUri)
                }
            }
        )
        try {
            component.awaitPage(0)
            component.updatePage(edits)
            component.saveTo("file:///output.pdf".toUri())
            await { component.isSaving }
            component.setUri(next)
            component.awaitPage(0)
            assertEquals(next, component.uri)
            component.updatePage(edits)
            saved.complete(Unit)
            await { !component.isSaving }
            assertEquals(listOf("$plain-marked"), cleared)
            assertTrue(component.haveChanges)
            component.undo()
            component.redo()
            assertTrue(component.haveChanges)
        } finally {
            saved.complete(Unit)
            lifecycle.destroy()
        }
    }

    @Test
    fun sharingMarkupKeepsSharedAndLaterStrokesUnsaved() = runBlocking(Dispatchers.Main) {
        val first = PdfPageEdits(added = listOf(stroke))
        val latest = PdfPageEdits(added = listOf(stroke, stroke.copy(color = Color.RED)))
        var rendered = emptyMap<Int, PdfPageEdits>()
        val shared = CompletableDeferred<List<String>>()
        val finish = CompletableDeferred<Unit>()
        val result = CompletableDeferred<Unit>()
        val component = markupComponent(
            pdfManager = object : PdfManager by markupManager {
                override suspend fun markupPdf(
                    uri: String,
                    edits: Map<Int, PdfPageEdits>
                ): String {
                    rendered = edits
                    return "$uri-marked"
                }
            },
            shareProvider = object :
                ImageShareProvider<Bitmap> by unused<ImageShareProvider<Bitmap>>() {
                override suspend fun shareUris(uris: List<String>) {
                    shared.complete(uris)
                    finish.await()
                }
            }
        )
        try {
            component.awaitPage(0)
            component.updatePage(first)
            component.performSharing(
                onSuccess = { result.complete(Unit) },
                onFailure = { result.completeExceptionally(it) }
            )
            assertEquals(listOf("$plain-marked"), withTimeout(5_000) { shared.await() })
            component.updatePage(latest)
            finish.complete(Unit)
            withTimeout(5_000) { result.await() }
            assertEquals(mapOf(0 to first), rendered)
            assertEquals(mapOf(0 to latest), component.edits)
            assertTrue(component.haveChanges)

            component.undo()
            assertEquals(rendered, component.edits)
            assertTrue(component.haveChanges)
            component.undo()
            assertFalse(component.haveChanges)
            component.redo()
            assertTrue(component.haveChanges)
        } finally {
            lifecycle.destroy()
        }
    }

    @Test
    fun printingABatchKeepsOnlyTheMergedPdfUntilTheDialogCloses() = runBlocking(Dispatchers.Main) {
        val inputs = listOf(plain, "file:///second.pdf".toUri())
        val component = PrintPdfToolComponent(
            screen = Screen.PdfTools.Print(inputs),
            componentContext = DefaultComponentContext(lifecycle),
            onGoBack = {},
            onNavigate = {},
            pdfManager = object : PdfManager by manager {
                override suspend fun checkPdf(
                    uri: String,
                    password: String?
                ) = PdfCheckResult.Open(5)

                override fun createTempName(
                    key: String,
                    uri: String?
                ) = "$key.pdf"

                override suspend fun printPdf(
                    uri: String,
                    params: PrintPdfParams
                ): String = "$uri-printed"
            },
            shareProvider = unused(),
            fileController = unused(),
            dispatchersHolder = object : DispatchersHolder by unused<DispatchersHolder>() {
                override val uiDispatcher = Dispatchers.Main
            }
        )
        try {
            await { component.canProcess }
            component.updateParams(PrintPdfParams(booklet = true))
            val finish = CompletableDeferred<() -> Unit>()
            component.prepareForPrinting { uri, name, pageCount, onFinish ->
                assertEquals("file:///merged.pdf", uri)
                assertEquals("printed.pdf", name)
                assertEquals(8, pageCount)
                finish.complete(onFinish)
            }
            await { finish.isCompleted && cleared.size == 2 }
            assertEquals(inputs.map { "$it-printed" }, mergedInputs)
            assertEquals(mergedInputs, cleared)
            finish.await().invoke()
            assertEquals(mergedInputs + "file:///merged.pdf", cleared)
        } finally {
            lifecycle.destroy()
        }
    }

    @Test
    fun exportedPagesNeverOverwriteThePdfOrInheritItsFormat() = runBlocking(Dispatchers.Main) {
        InstrumentationRegistry.getInstrumentation().targetContext.initAppContext()
        val bitmap = createBitmap(16, 8)
        val encoded = mutableListOf<ImageInfo>()
        val saved = mutableListOf<Pair<SaveTarget, Boolean>>()
        val shared = mutableListOf<ImageInfo>()
        val component = ExtractPagesPdfToolComponent(
            screen = Screen.PdfTools.ExtractPages(plain),
            componentContext = DefaultComponentContext(lifecycle),
            onGoBack = {},
            onNavigate = {},
            pdfManager = object : PdfManager by manager {
                override fun setMasterPassword(password: String?) = Unit

                override suspend fun checkPdf(uri: String) = PdfCheckResult.Open(2)

                override fun extractPages(
                    uri: String,
                    params: PdfExtractPagesParams
                ) = flowOf(
                    ExtractPagesAction.PagesCount(2),
                    ExtractPagesAction.Progress(0, bitmap),
                    ExtractPagesAction.Progress(1, bitmap)
                )
            },
            imageGetter = object : ImageGetter<Bitmap> by unused<ImageGetter<Bitmap>>() {
                override suspend fun getImage(
                    data: Any,
                    originalSize: Boolean
                ) = data as Bitmap
            },
            imageCompressor = object :
                ImageCompressor<Bitmap> by unused<ImageCompressor<Bitmap>>() {
                override suspend fun compressAndTransform(
                    image: Bitmap,
                    imageInfo: ImageInfo,
                    onImageReadyToCompressInterceptor: suspend (Bitmap) -> Bitmap,
                    applyImageTransformations: Boolean
                ): ByteArray {
                    encoded += imageInfo
                    return byteArrayOf(1)
                }
            },
            fileController = object : FileController by unused<FileController>() {
                override suspend fun save(
                    saveTarget: SaveTarget,
                    keepOriginalMetadata: Boolean,
                    oneTimeSaveLocationUri: String?,
                    allowOverwrite: Boolean,
                    replaceExif: Boolean
                ): SaveResult {
                    saved += saveTarget to allowOverwrite
                    return if (saved.size == 2) SaveResult.Error.MissingPermissions
                    else SaveResult.Success(savingPath = "Pictures")
                }
            },
            shareProvider = object :
                ImageShareProvider<Bitmap> by unused<ImageShareProvider<Bitmap>>() {
                override suspend fun cacheImage(
                    image: Bitmap,
                    imageInfo: ImageInfo,
                    filename: String?
                ): String? {
                    shared += imageInfo
                    return if (shared.size == 2) null else "file:///page${shared.size}.png"
                }
            },
            dispatchersHolder = unused()
        )
        try {
            component.updateMode(PdfPageRenderMode.Transparent)
            component.save(null)
            await { saved.size == 2 && !component.isSaving }
            assertTrue(component.haveChanges)
            saved.forEach { [target, overwrite] ->
                assertFalse(overwrite)
                assertEquals("", target.originalUri)
                assertEquals(ImageFormat.Png.Lossless, (target as ImageSaveTarget).imageFormat)
            }

            val failed = component.prepareOutput()
            await { failed.isCompleted && !component.isSaving }
            assertTrue(failed.isCancelled)
            assertTrue(component.haveChanges)
            val output = withTimeout(5_000) { component.prepareOutput().await() }
            await { !component.isSaving }
            assertFalse(component.haveChanges)
            assertEquals(listOf("page3.png", "page4.png"), output.map { it.lastPathSegment })
            assertEquals(2, encoded.size)
            (encoded + shared).forEach {
                assertNull(it.originalUri)
                assertEquals(ImageFormat.Png.Lossless, it.imageFormat)
            }
        } finally {
            bitmap.recycle()
            lifecycle.destroy()
        }
    }

    @Test
    fun extractedArchivesFollowSelectionOrderAndSaveWithOriginalNames() =
        runBlocking(Dispatchers.Main) {
            InstrumentationRegistry.getInstrumentation().targetContext.initAppContext()
            val locked = "file:///scan.01.pdf".toUri()
            val extracted = mutableListOf<String>()
            val transfers = mutableListOf<Pair<String, String>>()
            val component = ExtractImagesPdfToolComponent(
                screen = Screen.PdfTools.ExtractImages(),
                componentContext = DefaultComponentContext(lifecycle),
                onGoBack = {},
                onNavigate = {},
                pdfManager = object : PdfManager by manager {
                    override suspend fun extractImagesFromPdf(uri: String): String {
                        extracted += uri
                        return "file:///cache/${uri.toUri().lastPathSegment}.zip"
                    }
                },
                shareProvider = unused(),
                fileController = object : FileController by unused<FileController>() {
                    override suspend fun transferBytes(
                        fromUri: String,
                        toUri: String
                    ): SaveResult {
                        transfers += fromUri to toUri
                        return SaveResult.Success(savingPath = toUri)
                    }
                },
                dispatchersHolder = unused()
            )
            try {
                component.setUris(listOf(locked, plain, locked))
                await { component.passwordUri == locked }
                component.setPassword("scan.01.pdf")
                await { component.canProcess }
                assertEquals(MimeType.Zip, component.mimeType)
                assertEquals(listOf(locked, plain), component.uris)
                component.selectUri(plain)
                assertEquals("plain_extracted.zip", component.createTargetFilename())

                val output = withTimeout(5_000) { component.prepareOutput().await() }
                await { !component.isSaving }
                assertEquals(listOf("$locked-unlocked", plain.toString()), extracted)
                assertEquals(
                    listOf("scan.01.pdf-unlocked.zip", "plain.pdf.zip"),
                    output.map { it.lastPathSegment }
                )
                assertEquals(2, component.done)
                assertTrue(cleared.isEmpty())

                component.uris.forEachIndexed { index, uri ->
                    component.setUris(listOf(uri))
                    await { component.canProcess }
                    val name = component.createTargetFilename()
                    component.saveTo("file:///saved/$name".toUri())
                    await { transfers.size == index + 1 && !component.isSaving }
                }
                assertEquals(
                    output.map(Uri::toString),
                    cleared.filter { it?.endsWith(".zip") == true }
                )
                assertEquals(
                    listOf(
                        output.first().toString() to "file:///saved/scan.01_extracted.zip",
                        output.last().toString() to "file:///saved/plain_extracted.zip"
                    ),
                    transfers
                )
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
            screen = Screen.PdfTools.ExtractImages(listOf("file:///empty.pdf".toUri(), plain)),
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
            screen = Screen.PdfTools.OCR(
                listOf(
                    "file:///first/temp.scan.pdf",
                    "file:///notes.pdf",
                    "file:///second/temp.scan.pdf",
                    "file:///Notes.pdf"
                ).map(String::toUri)
            ),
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

    private val markupManager = object : PdfManager by manager {
        override suspend fun checkPdf(
            uri: String,
            password: String?
        ) = PdfCheckResult.Open(2)
    }

    private fun markupComponent(
        pdfManager: PdfManager = markupManager,
        fileController: FileController = unused(),
        shareProvider: ImageShareProvider<Bitmap> = unused(),
        onGoBack: () -> Unit = {},
        beforeRender: suspend (String, Int) -> Unit = { _, _ -> }
    ) = MarkupPdfToolComponent(
        screen = Screen.PdfTools.Markup(plain),
        componentContext = DefaultComponentContext(lifecycle),
        onGoBack = onGoBack,
        onNavigate = {},
        pdfManager = object : PdfManager by pdfManager {
            private var password: String? = null

            override fun setMasterPassword(password: String?) {
                this.password = password
            }

            override suspend fun checkPdf(uri: String) = pdfManager.checkPdf(uri, password)

            override suspend fun getMarkupPage(
                uri: String,
                index: Int,
                removed: Set<Int>
            ): PdfMarkupPage {
                beforeRender(uri, index)
                return PdfMarkupPage(
                    index = index,
                    removed = removed,
                    image = Triple(uri, index, removed),
                    width = 100f,
                    height = 100f,
                    pageCount = 2,
                    words = emptyList(),
                    annotations = emptyList()
                )
            }
        },
        shareProvider = shareProvider,
        fileController = fileController,
        dispatchersHolder = unused()
    )

    private suspend fun MarkupPdfToolComponent.awaitPage(index: Int) = await {
        val removed = edits[index]?.removed.orEmpty()
        pageIndex == index && page?.image == Triple(uri.toString(), index, removed) &&
                !isImageLoading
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