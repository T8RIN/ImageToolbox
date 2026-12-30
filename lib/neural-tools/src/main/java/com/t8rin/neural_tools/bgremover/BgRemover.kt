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

package com.t8rin.neural_tools.bgremover

import android.graphics.Bitmap
import com.t8rin.neural_tools.DownloadProgress
import com.t8rin.neural_tools.NeuralTool
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.concurrent.ConcurrentHashMap

object BgRemover : NeuralTool() {

    enum class Type {
        RMBG1_4,
        InSPyReNet,
        U2NetP,
        U2Net,
        BiRefNetTiny,
        MODNet,
        ISNet,
        YOLO,
        MobileSAM,
        Selfie
    }

    val downloadedModels: StateFlow<List<Type>> = channelFlow {
        val map = ConcurrentHashMap<Type, Boolean>()

        Type.entries.forEach { type ->
            if (type == Type.U2NetP || type == Type.Selfie) {
                map[type] = true
                send(map.filterValues { it }.keys.toList())
            }

            launch {
                getRemover(type).isDownloaded.collectLatest { isDownloaded ->
                    map[type] = isDownloaded
                    send(map.filterValues { it }.keys.toList())
                }
            }
        }
    }.debounce(500).stateIn(
        scope = CoroutineScope(Dispatchers.IO),
        started = SharingStarted.Eagerly,
        initialValue = listOf(Type.U2NetP, Type.Selfie)
    )

    fun downloadModel(
        type: Type
    ): Flow<DownloadProgress> = getRemover(type).startDownload()

    fun removeBackground(
        image: Bitmap,
        type: Type
    ): Result<Bitmap> = runCatching {
        getRemover(type).removeBackground(image)
    }

    fun closeAll() {
        Type.entries.forEach {
            getRemover(it).close()
        }
    }

    fun getRemover(type: Type) = when (type) {
        Type.RMBG1_4 -> RMBGBackgroundRemover
        Type.InSPyReNet -> InSPyReNetBackgroundRemover
        Type.U2NetP -> U2NetPortableBackgroundRemover
        Type.U2Net -> U2NetFullBackgroundRemover
        Type.BiRefNetTiny -> BiRefNetTinyBackgroundRemover
        Type.MODNet -> MODNetBackgroundRemover
        Type.ISNet -> ISNetBackgroundRemover
        Type.YOLO -> YoloSegRemover
        Type.MobileSAM -> MobileSAMBackgroundRemover
        Type.Selfie -> SelfieBackgroundRemover
    }

}