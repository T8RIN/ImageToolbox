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

@file:OptIn(UnstableApi::class)

package com.t8rin.imagetoolbox.feature.video_tools.data.frames

import android.graphics.Bitmap
import android.graphics.Paint
import android.graphics.Rect
import android.net.Uri
import androidx.annotation.OptIn
import androidx.core.graphics.applyCanvas
import androidx.core.graphics.createBitmap
import androidx.media3.common.OverlaySettings
import androidx.media3.common.util.UnstableApi
import androidx.media3.effect.BitmapOverlay
import androidx.media3.effect.StaticOverlaySettings
import com.t8rin.imagetoolbox.feature.video_tools.domain.model.VideoInfo
import java.lang.ref.WeakReference
import kotlin.math.sqrt

internal class AnimatedSticker private constructor(
    private val frames: Frames,
    private val placement: OverlaySettings,
    private val startMs: Long,
    private val endMs: Long
) : BitmapOverlay() {

    private val hidden = StaticOverlaySettings.Builder().setAlphaScale(0f).build()

    override fun getOverlaySettings(presentationTimeUs: Long): OverlaySettings =
        if (presentationTimeUs / 1000 in startMs until endMs) placement else hidden

    override fun getBitmap(presentationTimeUs: Long): Bitmap {
        val time = (presentationTimeUs / 1000 - startMs).coerceAtLeast(0) % frames.info.durationMs
        val index = frames.ends.binarySearch(time + 1)
        return frames.images[if (index < 0) index.inv() else index]
    }

    private class Frames(
        val info: VideoInfo,
        count: Int
    ) {
        private val budget = minOf(Runtime.getRuntime().maxMemory() / 8, 48L * 1024 * 1024)
        private val scale =
            minOf(1.0, sqrt(budget.toDouble() / count / info.width / info.height / 4))
        private val width = (info.width * scale).toInt().coerceAtLeast(1)
        private val height = (info.height * scale).toInt().coerceAtLeast(1)
        private val rect = Rect(0, 0, width, height)
        private val paint = Paint(Paint.FILTER_BITMAP_FLAG)
        val ends = LongArray(count)
        val images = ArrayList<Bitmap>(count)

        fun add(bitmap: Bitmap, duration: Int) {
            val index = images.size
            ends[index] = (ends.getOrNull(index - 1) ?: 0L) + duration
            images += createBitmap(width, height).applyCanvas {
                drawBitmap(bitmap, null, rect, paint)
            }
        }
    }

    companion object {

        @Volatile
        private var cached = WeakReference<Frames>(null)

        suspend fun create(
            input: Uri,
            info: VideoInfo,
            startMs: Long,
            endMs: Long,
            placement: (Int, Int) -> OverlaySettings
        ): AnimatedSticker {
            val frames = cached.get()?.takeIf { it.info === info } ?: run {
                lateinit var result: Frames
                readAnimation(
                    input = input,
                    onInfo = { _, count ->
                        result = Frames(
                            info = info,
                            count = count
                        )
                    },
                    onFrame = {
                        result.add(
                            bitmap = it.bitmap,
                            duration = it.durationMillis
                        )
                    }
                )
                cached = WeakReference(result)
                result
            }
            val image = frames.images.first()
            return AnimatedSticker(
                frames = frames,
                placement = placement(image.width, image.height),
                startMs = startMs,
                endMs = endMs
            )
        }
    }
}