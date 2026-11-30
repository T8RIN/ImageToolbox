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

package com.t8rin.imagetoolbox.feature.pdf_tools.presentation.common

import android.net.Uri
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.core.net.toUri
import com.arkivanov.decompose.ComponentContext
import com.arkivanov.essenty.lifecycle.doOnDestroy
import com.t8rin.imagetoolbox.core.domain.coroutines.DispatchersHolder
import com.t8rin.imagetoolbox.core.domain.utils.smartJob
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.core.ui.utils.helper.AppToastHost
import com.t8rin.imagetoolbox.core.ui.utils.navigation.Screen
import com.t8rin.imagetoolbox.core.utils.filename
import com.t8rin.imagetoolbox.core.utils.getString
import com.t8rin.imagetoolbox.feature.pdf_tools.domain.PdfManager
import com.t8rin.imagetoolbox.feature.pdf_tools.domain.model.PdfCheckResult
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext
import java.io.IOException

abstract class MultiPdfToolComponent internal constructor(
    onGoBack: () -> Unit,
    onNavigate: (Screen) -> Unit,
    dispatchersHolder: DispatchersHolder,
    componentContext: ComponentContext,
    protected val pdfManager: PdfManager
) : BasePdfToolComponent(
    onGoBack = onGoBack,
    onNavigate = onNavigate,
    dispatchersHolder = dispatchersHolder,
    componentContext = componentContext,
    pdfManager = pdfManager,
    usesMasterPassword = false
) {
    abstract val uris: List<Uri>

    protected data class CheckedPdf(
        val originalUri: Uri,
        val pageCount: Int,
        val readableUri: Uri = originalUri
    )

    private val checkedPdfs = mutableStateMapOf<Uri, CheckedPdf>()
    protected val selectedPdfs by derivedStateOf {
        uris.map { checkedPdfs[it] ?: return@derivedStateOf emptyList() }
    }
    open val canProcess: Boolean get() = selectedPdfs.isNotEmpty()

    private val _passwordUri = mutableStateOf<Uri?>(null)
    val passwordUri by _passwordUri
    override val showPasswordRequestDialog: Boolean get() = passwordUri != null

    private var checkJob: Job? by smartJob()

    init {
        doOnDestroy { clearRemovedPdfs(emptySet()) }
    }

    fun previewUri(uri: Uri?): Uri? = checkedPdfs[uri]?.readableUri

    fun pageCount(uri: Uri?): Int = checkedPdfs[uri]?.pageCount ?: 0

    protected abstract fun removeFromSelection(uri: Uri)

    protected fun checkPdfs(password: String? = null) {
        val lockedUri = passwordUri
        val selection = uris.toSet()
        checkJob = null
        _passwordUri.value = null
        clearRemovedPdfs(selection)

        val pending = selection - checkedPdfs.keys
        _isImageLoading.value = pending.isNotEmpty()
        if (pending.isEmpty()) return

        checkJob = componentScope.launch {
            for (uri in pending) {
                when (val result = readPdf(uri, password.takeIf { uri == lockedUri })) {
                    is PdfCheckResult.Open -> checkedPdfs[uri] = CheckedPdf(uri, result.pageCount)
                    is PdfCheckResult.Protected.Unlocked -> {
                        checkedPdfs[uri] = CheckedPdf(
                            originalUri = uri,
                            pageCount = result.pageCount,
                            readableUri = result.decryptedUri.toUri()
                        )
                    }

                    is PdfCheckResult.Failure -> {
                        AppToastHost.showFailureToast(pdfFailure(uri, result.throwable))
                        removeFromSelection(uri)
                    }

                    PdfCheckResult.Protected.NeedsPassword -> {
                        _passwordUri.value = uri
                        break
                    }
                }
            }
            _isImageLoading.value = false
        }
    }

    private suspend fun readPdf(uri: Uri, password: String?): PdfCheckResult {
        // Keep the decrypted URI long enough to clean it up if the selection changes.
        val result = withContext(NonCancellable) { pdfManager.checkPdf(uri.toString(), password) }
        val context = currentCoroutineContext()
        if (!context.isActive) {
            if (result is PdfCheckResult.Protected.Unlocked) pdfManager.clearPdfCache(result.decryptedUri)
            context.ensureActive()
        }
        return result
    }

    override fun setPassword(password: String) {
        if (passwordUri != null) checkPdfs(password)
    }

    override fun dismissPassword() {
        val uri = passwordUri ?: return
        removeFromSelection(uri)
        checkPdfs()
    }

    private fun clearRemovedPdfs(selection: Set<Uri>) {
        (checkedPdfs.keys - selection).forEach { original ->
            val readable = checkedPdfs.remove(original)?.readableUri
            if (readable != null && readable != original) pdfManager.clearPdfCache(readable.toString())
        }
    }

    protected suspend fun pdfFailure(uri: Uri, cause: Throwable): IOException =
        withContext(ioDispatcher) {
            val name = uri.filename() ?: uri.toString()
            val reason = cause.localizedMessage ?: getString(R.string.processing_failed)
            IOException("$name\n$reason", cause)
        }
}