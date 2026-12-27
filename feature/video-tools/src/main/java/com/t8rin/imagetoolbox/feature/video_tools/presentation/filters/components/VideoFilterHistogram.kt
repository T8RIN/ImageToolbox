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

package com.t8rin.imagetoolbox.feature.video_tools.presentation.filters.components

import android.graphics.Bitmap
import android.os.Handler
import android.os.Looper
import android.view.PixelCopy
import android.view.Surface
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.graphics.createBitmap
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import androidx.media3.common.Player
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.EnhancedLoadingIndicator
import com.t8rin.imagetoolbox.core.ui.widget.image.HistogramChart
import com.t8rin.imagetoolbox.core.ui.widget.modifier.ShapeDefaults
import com.t8rin.imagetoolbox.core.ui.widget.preferences.PreferenceItemOverload
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoParams
import com.t8rin.imagetoolbox.feature.video_tools.presentation.common.preview.VideoPlayback
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlin.coroutines.resume
import kotlin.math.roundToInt

@Composable
internal fun CaptureHistogramFrame(
    playback: VideoPlayback,
    params: VideoParams.Filters,
    onFrame: (Bitmap) -> Unit
) {
    val owner = LocalLifecycleOwner.current
    val player = playback.player
    val filters by rememberUpdatedState(params)
    var generation by remember(playback) { mutableIntStateOf(0) }
    DisposableEffect(player) {
        val listener = object : Player.Listener {
            override fun onRenderedFirstFrame() {
                generation++
            }
        }
        player.addListener(listener)
        onDispose { player.removeListener(listener) }
    }
    LaunchedEffect(playback, owner) {
        owner.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            snapshotFlow {
                if (playback.loading) null
                else Triple(playback.positionMs, filters, generation)
            }.filterNotNull().conflate().collect {
                delay(250)
                playback.surface?.filterFrame(
                    ratio = playback.ratio,
                    size = 192
                )?.let(onFrame)
            }
        }
    }
}

@Composable
internal fun VideoFilterHistogram(bitmap: Bitmap?) {
    PreferenceItemOverload(
        title = stringResource(R.string.histogram),
        subtitle = stringResource(R.string.histogram_sub),
        endIcon = {
            AnimatedContent(targetState = bitmap != null) { ready ->
                if (ready) {
                    HistogramChart(
                        model = bitmap,
                        modifier = Modifier
                            .size(
                                width = 100.dp,
                                height = 65.dp
                            )
                            .background(MaterialTheme.colorScheme.background)
                    )
                } else {
                    Box(modifier = Modifier.size(56.dp)) {
                        EnhancedLoadingIndicator()
                    }
                }
            }
        },
        shape = ShapeDefaults.extraLarge,
        modifier = Modifier.fillMaxWidth()
    )
}

internal suspend fun Surface.filterFrame(ratio: Float, size: Int): Bitmap? =
    withContext(Dispatchers.Default) {
        if (!isValid) return@withContext null
        val preview = createBitmap(size, size)
        val result = suspendCancellableCoroutine<Int> { continuation ->
            try {
                PixelCopy.request(
                    this@filterFrame,
                    preview,
                    { continuation.resume(it) },
                    Handler(Looper.getMainLooper())
                )
            } catch (_: IllegalArgumentException) {
                continuation.resume(PixelCopy.ERROR_SOURCE_INVALID)
            }
        }
        if (result != PixelCopy.SUCCESS) return@withContext null

        val width = (size * ratio).roundToInt().coerceIn(1, size)
        val height = (size / ratio).roundToInt().coerceIn(1, size)
        Bitmap.createBitmap(preview, (size - width) / 2, (size - height) / 2, width, height)
    }