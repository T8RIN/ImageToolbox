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

package com.t8rin.imagetoolbox.feature.video_tools.presentation.repair.screenLogic

import android.graphics.Bitmap
import android.net.Uri
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import com.arkivanov.decompose.ComponentContext
import com.t8rin.imagetoolbox.core.domain.coroutines.DispatchersHolder
import com.t8rin.imagetoolbox.core.domain.image.ImageShareProvider
import com.t8rin.imagetoolbox.core.domain.saving.FileController
import com.t8rin.imagetoolbox.core.domain.utils.runSuspendCatching
import com.t8rin.imagetoolbox.core.domain.utils.smartJob
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.core.ui.utils.helper.AppToastHost
import com.t8rin.imagetoolbox.core.ui.utils.navigation.Screen
import com.t8rin.imagetoolbox.core.utils.filename
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoParams
import com.t8rin.imagetoolbox.feature.video_tools.presentation.common.BaseVideoToolComponent
import com.t8rin.imagetoolbox.feature.video_tools.presentation.common.VideoToolManager
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext

class RepairVideoToolComponent @AssistedInject internal constructor(
    @Assisted screen: Screen.VideoTools.Repair,
    @Assisted componentContext: ComponentContext,
    @Assisted onGoBack: () -> Unit,
    @Assisted onNavigate: (Screen) -> Unit,
    videoManager: VideoToolManager,
    shareProvider: ImageShareProvider<Bitmap>,
    fileController: FileController,
    dispatchersHolder: DispatchersHolder
) : BaseVideoToolComponent<VideoParams.Repair>(
    screen = screen,
    initialUris = null,
    initialParams = VideoParams.Repair,
    multiple = false,
    componentContext = componentContext,
    onGoBack = onGoBack,
    onNavigate = onNavigate,
    videoManager = videoManager,
    shareProvider = shareProvider,
    fileController = fileController,
    dispatchersHolder = dispatchersHolder
) {

    override val initiallyPicked get() = input != null

    private var input: Uri? = null

    private val _inputName = mutableStateOf<String?>(null)
    val inputName by _inputName

    private val _referenceName = mutableStateOf<String?>(null)
    val referenceName by _referenceName

    private val _repairProgress = mutableStateOf<Float?>(null)
    val repairProgress by _repairProgress

    private var repairJob by smartJob()

    init {
        screen.uri?.let { setUris(listOf(it)) }
    }

    override fun setUris(files: List<Uri>) {
        if (isSaving) return
        super.setUris(emptyList())
        input = files.firstOrNull()
        _inputName.value = null
        _referenceName.value = null
        repair(null)
    }

    fun repair(reference: Uri?) {
        if (isSaving) return
        cancelRepair()
        val uri = input ?: return
        _repairProgress.value = 0f
        repairJob = componentScope.launch {
            runSuspendCatching {
                val [name, sample] = withContext(ioDispatcher) {
                    uri.filename() to reference?.filename()
                }
                _inputName.value = name ?: uri.lastPathSegment ?: uri.toString()
                val [file, info] = videoManager.repair(
                    uri = uri.toString(),
                    reference = reference?.toString(),
                    onProgress = { if (isActive) _repairProgress.value = it }
                )
                _referenceName.value = sample ?: reference?.lastPathSegment ?: reference?.toString()
                setPreparedSource(uri, file, info)
            }.onFailure {
                if (reference == null) {
                    super.setUris(emptyList())
                    _referenceName.value = null
                    AppToastHost.showFailureToast(R.string.video_repair_auto_failed)
                } else {
                    AppToastHost.showFailureToast(R.string.video_repair_failed)
                }
            }
            _repairProgress.value = null
        }
    }

    fun cancelRepair() {
        repairJob = null
        _repairProgress.value = null
    }

    @AssistedFactory
    fun interface Factory {
        operator fun invoke(
            screen: Screen.VideoTools.Repair,
            componentContext: ComponentContext,
            onGoBack: () -> Unit,
            onNavigate: (Screen) -> Unit
        ): RepairVideoToolComponent
    }
}