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

package com.t8rin.imagetoolbox.feature.erase_background.data

import android.graphics.Bitmap
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import com.t8rin.imagetoolbox.core.data.image.utils.healAlpha
import com.t8rin.imagetoolbox.core.domain.coroutines.AppScope
import com.t8rin.imagetoolbox.core.domain.utils.runSuspendCatching
import com.t8rin.imagetoolbox.feature.erase_background.domain.AutoBackgroundRemover
import com.t8rin.imagetoolbox.feature.erase_background.domain.AutoBackgroundRemoverBackendFactory
import com.t8rin.imagetoolbox.feature.erase_background.domain.model.BgModelType
import com.t8rin.logger.makeLog
import com.t8rin.neural_tools.LiteRtSession
import com.t8rin.neural_tools.bgremover.BgRemover
import com.t8rin.neural_tools.bgremover.ViTMatte
import com.t8rin.trickle.TrickleUtils
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.job
import kotlinx.coroutines.launch
import javax.inject.Inject

internal class AndroidAutoBackgroundRemover @Inject constructor(
    private val backendFactory: AutoBackgroundRemoverBackendFactory<Bitmap>,
    private val appScope: AppScope
) : AutoBackgroundRemover<Bitmap> {

    override suspend fun trimEmptyParts(
        image: Bitmap,
        emptyColor: Int?
    ): Bitmap = coroutineScope {
        val transparent = emptyColor ?: Color.Transparent.toArgb()

        runCatching {
            TrickleUtils.trimEmptyParts(
                bitmap = image,
                transparent = transparent
            )
        }.onFailure {
            "trimEmptyParts".makeLog("Failed to crop image ${it.message}")
        }.getOrNull() ?: image
    }

    override fun removeBackgroundFromImage(
        image: Bitmap,
        modelType: BgModelType,
        refineEdges: Boolean,
        onSuccess: (Bitmap) -> Unit,
        onFailure: (Throwable) -> Unit
    ) {
        appScope.launch {
            LiteRtSession.deferGpuVerificationUntil(coroutineContext.job)
            runSuspendCatching {
                val backend = backendFactory.create(modelType)
                val cutout = backend.performBackgroundRemove(image).getOrThrow()
                fun recycleCutout() {
                    if (cutout !== image && !cutout.isRecycled) cutout.recycle()
                }

                try {
                    if (refineEdges) {
                        backend.close()
                        ViTMatte.refine(
                            source = image,
                            cutout = cutout,
                            onTrimapReady = ::recycleCutout
                        )
                    } else {
                        null
                    } ?: cutout.healAlpha(image)
                } finally {
                    recycleCutout()
                }
            }.onSuccess(onSuccess).onFailure {
                onFailure(it.makeLog())
            }
        }
    }

    override fun cleanup() = BgRemover.closeAll()

}