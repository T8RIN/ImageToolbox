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

package com.t8rin.imagetoolbox.feature.pdf_tools.presentation.print

import android.os.Bundle
import android.os.CancellationSignal
import android.os.OperationCanceledException
import android.os.ParcelFileDescriptor
import android.print.PageRange
import android.print.PrintAttributes
import android.print.PrintDocumentAdapter
import android.print.PrintDocumentInfo
import android.print.PrintManager
import androidx.activity.ComponentActivity
import androidx.core.content.getSystemService
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.lifecycleScope
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.feature.pdf_tools.data.utils.safeOpenPdf
import com.tom_roush.pdfbox.printing.PDFPageable
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

internal fun ComponentActivity.printDocument(
    uri: String,
    name: String,
    pageCount: Int,
    booklet: Boolean,
    releaseFile: () -> Unit
) {
    val info = PrintDocumentInfo.Builder(name)
        .setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT)
        .setPageCount(pageCount)
        .build()
    val options = if (booklet) {
        PrintAttributes.Builder()
            .setMediaSize(PrintAttributes.MediaSize.UNKNOWN_LANDSCAPE)
            .setDuplexMode(PrintAttributes.DUPLEX_MODE_SHORT_EDGE)
            .build()
    } else null

    val adapter = object : PrintDocumentAdapter(), DefaultLifecycleObserver {
        private lateinit var attributes: PrintAttributes

        override fun onFinish() {
            lifecycle.removeObserver(this)
            releaseFile()
        }

        override fun onDestroy(owner: LifecycleOwner) {
            onFinish()
        }

        override fun onLayout(
            oldAttributes: PrintAttributes?,
            newAttributes: PrintAttributes,
            cancellationSignal: CancellationSignal,
            callback: LayoutResultCallback,
            extras: Bundle?
        ) {
            if (cancellationSignal.isCanceled) {
                callback.onLayoutCancelled()
                return
            }
            attributes = newAttributes
            callback.onLayoutFinished(info, oldAttributes != newAttributes)
        }

        override fun onWrite(
            pages: Array<out PageRange>,
            destination: ParcelFileDescriptor,
            cancellationSignal: CancellationSignal,
            callback: WriteResultCallback
        ) {
            val layout = attributes
            lifecycleScope.launch(Dispatchers.IO) {
                try {
                    val written =
                        ParcelFileDescriptor.AutoCloseOutputStream(destination).use { out ->
                            cancellationSignal.throwIfCanceled()
                            safeOpenPdf(
                                uri = uri,
                                password = null
                            ).use { document ->
                                PDFPageable(document).writeTo(
                                    applicationContext,
                                    layout,
                                    pages,
                                    out,
                                    cancellationSignal
                                )
                            }
                        }
                    callback.onWriteFinished(written)
                } catch (_: OperationCanceledException) {
                    callback.onWriteCancelled()
                } catch (e: Exception) {
                    if (cancellationSignal.isCanceled) callback.onWriteCancelled()
                    else callback.onWriteFailed(e.localizedMessage)
                }
            }
        }
    }
    getSystemService<PrintManager>()?.print(name, adapter, options)
        ?: error(getString(R.string.processing_failed))
    lifecycle.addObserver(adapter)
}