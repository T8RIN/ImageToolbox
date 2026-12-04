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

package com.t8rin.imagetoolbox.core.ui.utils.provider

import android.os.Build
import coil3.BitmapImage
import coil3.Image
import com.t8rin.imagetoolbox.core.domain.model.MimeType

data class ImageColorInfo(
    val colorSpace: String?,
    val gainmap: GainmapInfo?
)

data class GainmapInfo(
    val maxGain: Float,
    val fullHdrRatio: Float,
    val gamma: List<Float>
)

fun Image.colorInfo(): ImageColorInfo? {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return null
    val bitmap = (this as? BitmapImage)?.bitmap ?: return null
    return ImageColorInfo(
        colorSpace = bitmap.colorSpace?.name,
        gainmap = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            bitmap.gainmap?.let {
                GainmapInfo(
                    maxGain = it.ratioMax.max(),
                    fullHdrRatio = it.displayRatioForFullHdr,
                    gamma = it.gamma.toList()
                )
            }
        } else null
    )
}

internal val PhotoMimeTypes = setOf(
    MimeType.Jpeg.entry,
    MimeType.Jpg.entry,
    MimeType.StaticPng.entry,
    MimeType.Webp.entry,
    MimeType.Heic.entry,
    MimeType.Heif.entry,
    MimeType.Avif.entry,
    MimeType.Jxl.entry,
    MimeType.Tiff.entry
)
