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

import android.net.Uri
import android.os.Build
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import coil3.BitmapImage
import coil3.imageLoader
import coil3.request.CachePolicy
import coil3.request.ImageRequest
import coil3.request.SuccessResult
import coil3.size.Precision
import com.t8rin.imagetoolbox.core.domain.model.MimeType

internal data class ImageColorInfo(
    val colorSpace: String?,
    val hasGainmap: Boolean?
)

@Composable
internal fun rememberImageColorInfoAsState(
    uri: Uri,
    mimeType: String?,
    enabled: Boolean
): State<ImageColorInfo?> {
    val context = LocalContext.current
    val info = remember(uri, mimeType) { mutableStateOf<ImageColorInfo?>(null) }
    LaunchedEffect(uri, mimeType, enabled) {
        if (!enabled || Build.VERSION.SDK_INT < Build.VERSION_CODES.O || mimeType !in PhotoMimeTypes) {
            return@LaunchedEffect
        }

        info.value = null
        val request = ImageRequest.Builder(context)
            .data(uri)
            .size(256)
            .precision(Precision.INEXACT)
            .memoryCachePolicy(CachePolicy.DISABLED)
            .build()
        val result = context.imageLoader.execute(request) as? SuccessResult ?: return@LaunchedEffect
        val bitmap = (result.image as? BitmapImage)?.bitmap ?: return@LaunchedEffect
        info.value = ImageColorInfo(
            colorSpace = bitmap.colorSpace?.name,
            hasGainmap = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                bitmap.hasGainmap()
            } else null
        )
    }
    return info
}

private val PhotoMimeTypes = setOf(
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
