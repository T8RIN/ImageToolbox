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

package com.t8rin.imagetoolbox.app.presentation.components.functions

import android.app.Application
import android.content.res.AssetManager
import com.t8rin.imagetoolbox.core.resources.utils.readPackedAssets
import com.tom_roush.pdfbox.android.PDFBoxResourceLoader
import java.io.InputStream
import java.lang.ref.SoftReference

internal fun Application.initPdfBox() = PDFBoxResourceLoader.init(this)

private const val CMAPS = "com/tom_roush/fontbox/resources/cmap"
private var cachedMaps = SoftReference<Map<String, ByteArray>>(null)

// Called from PDFBoxResourceLoader in release builds.
internal fun AssetManager.openPdfAsset(path: String): InputStream {
    if (!path.startsWith("$CMAPS/") || path.startsWith("$CMAPS/Identity-")) return open(path)
    return cMaps()[path.removePrefix("$CMAPS/")]?.inputStream() ?: open(path)
}

@Synchronized
private fun AssetManager.cMaps(): Map<String, ByteArray> =
    cachedMaps.get() ?: readPackedAssets(CMAPS).orEmpty().also { cachedMaps = SoftReference(it) }