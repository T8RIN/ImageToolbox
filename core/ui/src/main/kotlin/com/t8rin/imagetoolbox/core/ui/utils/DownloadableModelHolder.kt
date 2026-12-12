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
 */package com.t8rin.imagetoolbox.core.ui.utils

import android.net.Uri
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.t8rin.imagetoolbox.core.domain.remote.DownloadableModel
import com.t8rin.imagetoolbox.core.domain.utils.runSuspendCatching
import com.t8rin.imagetoolbox.core.resources.Icons
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.core.resources.icons.Check
import com.t8rin.imagetoolbox.core.ui.utils.helper.AppToastHost
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

interface DownloadableModelHolder {
    val name: String
    val pointerLink: String
    val fileCount: Int
    val totalSize: Long
    val remainingBytes: StateFlow<Long>
    val isDownloaded: Boolean
    val availability: Flow<Boolean>
    val progress: Float?
    val isBusy: Boolean

    fun download(onComplete: () -> Unit)
    fun cancelDownload()
    fun importModels(uris: List<Uri>, onComplete: () -> Unit)
    fun delete(onComplete: () -> Unit)

    companion object {
        operator fun invoke(
            scope: CoroutineScope,
            model: DownloadableModel
        ): DownloadableModelHolder = DownloadableModelHolderImpl(
            scope = scope,
            model = model
        )
    }
}

private class DownloadableModelHolderImpl(
    private val scope: CoroutineScope,
    private val model: DownloadableModel
) : DownloadableModelHolder {
    override val name get() = model.name
    override val pointerLink get() = model.pointerLink
    override val remainingBytes = model.remainingBytes
    override val fileCount get() = model.fileCount
    override val totalSize get() = model.totalSize
    override val isDownloaded get() = remainingBytes.value == 0L
    override val availability = remainingBytes.map { it == 0L }.distinctUntilChanged()

    override var progress by mutableStateOf<Float?>(null)
        private set
    override var isBusy by mutableStateOf(false)
        private set

    private var job: Job? = null

    override fun download(onComplete: () -> Unit) = launchModelJob {
        progress = 0f
        model.download { progress = it }
        if (isDownloaded) onComplete()
    }

    override fun cancelDownload() {
        if (progress != null) job?.cancel()
    }

    override fun importModels(uris: List<Uri>, onComplete: () -> Unit) = launchModelJob {
        model.importModels(uris.map(Uri::toString))
        if (isDownloaded) {
            onComplete()
            AppToastHost.showToast(
                message = R.string.model_successfully_imported,
                icon = Icons.Rounded.Check
            )
        }
    }

    override fun delete(onComplete: () -> Unit) = launchModelJob {
        model.deleteModel()
        if (!isDownloaded) onComplete()
    }

    private fun launchModelJob(block: suspend () -> Unit) {
        if (job?.isCompleted == false) return
        job = scope.launch {
            isBusy = true
            try {
                runSuspendCatching { block() }.onFailure(AppToastHost::showFailureToast)
            } finally {
                progress = null
                isBusy = false
            }
        }
    }
}