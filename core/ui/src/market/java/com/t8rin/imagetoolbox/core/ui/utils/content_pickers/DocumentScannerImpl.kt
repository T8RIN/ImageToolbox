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

package com.t8rin.imagetoolbox.core.ui.utils.content_pickers

import android.app.Activity
import android.content.IntentSender
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts.StartIntentSenderForResult
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import com.google.android.gms.common.ConnectionResult
import com.google.android.gms.common.GoogleApiAvailabilityLight
import com.google.android.gms.common.moduleinstall.InstallStatusListener
import com.google.android.gms.common.moduleinstall.ModuleInstall
import com.google.android.gms.common.moduleinstall.ModuleInstallRequest
import com.google.android.gms.common.moduleinstall.ModuleInstallStatusUpdate.InstallState
import com.google.mlkit.vision.documentscanner.GmsDocumentScanner
import com.google.mlkit.vision.documentscanner.GmsDocumentScannerOptions
import com.google.mlkit.vision.documentscanner.GmsDocumentScanning
import com.google.mlkit.vision.documentscanner.GmsDocumentScanningResult
import com.t8rin.imagetoolbox.core.domain.utils.runSuspendCatching
import com.t8rin.imagetoolbox.core.ui.utils.helper.ScanResult
import com.t8rin.imagetoolbox.core.ui.utils.provider.LocalComponentActivity
import com.t8rin.imagetoolbox.core.ui.widget.dialogs.LoadingDialog
import com.t8rin.imagetoolbox.core.utils.appContext
import com.t8rin.imagetoolbox.core.utils.isNetworkAvailable
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.time.Duration.Companion.seconds

private var scannerAvailable by mutableStateOf<Boolean?>(null)

internal suspend fun checkDocumentScannerAvailability(): Boolean {
    val available = appContext.runSuspendCatching {
        withTimeoutOrNull(15.seconds) {
            val status = GoogleApiAvailabilityLight.getInstance()
                .isGooglePlayServicesAvailable(appContext)
            if (status != ConnectionResult.SUCCESS) return@withTimeoutOrNull false

            // Missing optional filters shouldn't prevent scanning.
            getScanner(GmsDocumentScannerOptions.SCANNER_MODE_BASE).awaitInstall()
        }
    }.getOrNull() == true
    scannerAvailable = available
    return available
}

private suspend fun Activity.getScanIntent(): IntentSender? = runSuspendCatching {
    withTimeoutOrNull(15.seconds) {
        getScanner(GmsDocumentScannerOptions.SCANNER_MODE_FULL)
            .getStartScanIntent(this@getScanIntent).await()
    }
}.getOrNull()

private fun getScanner(mode: Int) = GmsDocumentScanning.getClient(
    GmsDocumentScannerOptions.Builder()
        .setGalleryImportAllowed(true)
        .setResultFormats(
            GmsDocumentScannerOptions.RESULT_FORMAT_JPEG,
            GmsDocumentScannerOptions.RESULT_FORMAT_PDF
        )
        .setScannerMode(mode)
        .build()
)

private suspend fun GmsDocumentScanner.awaitInstall(): Boolean {
    val client = ModuleInstall.getClient(appContext)
    if (client.areModulesAvailable(this).await().areModulesAvailable()) return true
    if (!appContext.isNetworkAvailable()) return false

    val installed = CompletableDeferred<Boolean>()
    val listener = InstallStatusListener { update ->
        when (update.installState) {
            InstallState.STATE_COMPLETED -> installed.complete(true)
            InstallState.STATE_CANCELED,
            InstallState.STATE_FAILED -> installed.complete(false)
        }
    }
    val request = ModuleInstallRequest.newBuilder()
        .addApi(this)
        .setListener(listener)
        .build()

    return try {
        client.installModules(request).await().areModulesAlreadyInstalled() || installed.await()
    } finally {
        client.unregisterListener(listener)
    }
}

@Composable
internal fun rememberDocumentScannerImpl(
    onSuccess: (ScanResult) -> Unit
): DocumentScanner {
    val context = LocalComponentActivity.current
    val localScanner = rememberLocalDocumentScanner(onSuccess)
    val available = scannerAvailable
    var loading by rememberSaveable { mutableStateOf(false) }
    if (!loading && available == false) return localScanner

    fun scanLocally() {
        scannerAvailable = false
        localScanner.scan()
    }

    val scannerLauncher = rememberLauncherForActivityResult(
        contract = StartIntentSenderForResult()
    ) { result ->
        val launchFailed = result.data?.hasExtra(
            StartIntentSenderForResult.EXTRA_SEND_INTENT_EXCEPTION
        ) == true
        when {
            result.resultCode == Activity.RESULT_OK -> {
                val scan = runCatching {
                    GmsDocumentScanningResult.fromActivityResultIntent(result.data)
                }.getOrNull() ?: return@rememberLauncherForActivityResult scanLocally()

                onSuccess(
                    ScanResult(
                        imageUris = scan.pages.orEmpty().map { it.imageUri },
                        pdfUri = scan.pdf?.uri
                    )
                )
            }

            launchFailed || result.resultCode != Activity.RESULT_CANCELED -> scanLocally()
        }
    }

    if (loading && available != null) {
        LaunchedEffect(Unit) {
            val intent = if (available) context.getScanIntent() else null
            loading = false
            if (intent == null) return@LaunchedEffect scanLocally()

            runCatching {
                scannerLauncher.launch(IntentSenderRequest.Builder(intent).build())
            }.onFailure { scanLocally() }
        }
    }

    LoadingDialog(
        visible = loading,
        onCancelLoading = { loading = false },
        isForSaving = false
    )

    return remember {
        object : DocumentScanner {
            override fun scan() {
                loading = true
            }
        }
    }
}