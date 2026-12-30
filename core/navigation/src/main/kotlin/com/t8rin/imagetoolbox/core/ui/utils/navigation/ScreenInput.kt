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

package com.t8rin.imagetoolbox.core.ui.utils.navigation

import com.t8rin.imagetoolbox.core.domain.image.model.ImageFormatGroup
import com.t8rin.imagetoolbox.core.domain.model.ExtraDataType
import android.net.Uri as AndroidUri

class ScreenInput(
    val uris: List<AndroidUri>,
    val extraDataType: ExtraDataType?,
    val includeAllModes: Boolean,
    getExtension: (AndroidUri) -> String?
) {

    val firstUri = uris.firstOrNull()
    val text = (extraDataType as? ExtraDataType.Text)?.text
    val firstExtension by lazy { firstUri?.let(getExtension).orEmpty() }
    val extensions by lazy {
        uris.mapIndexed { index, uri ->
            if (index == 0) firstExtension else getExtension(uri).orEmpty()
        }
    }

    val firstFormat by lazy {
        when {
            "png" in firstExtension -> ImageFormatGroup.Png
            "jpg" in firstExtension || "jpeg" in firstExtension -> ImageFormatGroup.Jpg
            "jxl" in firstExtension -> ImageFormatGroup.Jxl
            "tif" in firstExtension -> ImageFormatGroup.Tiff
            "webp" in firstExtension -> ImageFormatGroup.Webp
            else -> null
        }
    }

    val commonFormat by lazy {
        when {
            extensions.all { "png" in it } -> ImageFormatGroup.Png
            extensions.all { "jxl" in it } -> ImageFormatGroup.Jxl
            extensions.all { "webp" in it } -> ImageFormatGroup.Webp
            else -> null
        }
    }

    val singleImage = if (extraDataType == null && (uris.size == 1 || includeAllModes)) {
        Options()
    } else null

    val multipleImages = if (extraDataType == null && (uris.size != 1 || includeAllModes)) {
        Options()
    } else null

    val files = if (text == null) Options() else null
    val primary = Options()
    val extra = Options()

    inline fun images(single: Int, multiple: Int, screen: () -> Screen) {
        singleImage?.add(single, screen())
        multipleImages?.add(multiple, screen())
    }

    val screens: List<Screen> = buildList {
        Screen.entries.forEach { screen ->
            with(screen) { this@ScreenInput.addScreens() }
            if (screen.acceptsImages) {
                singleImage?.add(15, screen.withInput(uris) ?: screen.withInput(uris.take(1)))
                multipleImages?.add(18, screen.withInput(uris))
            }
        }

        val fileScreens = files?.sorted().orEmpty()
        if (extraDataType == null) {
            singleImage?.addAll(44, fileScreens)
            multipleImages?.addAll(26, fileScreens)

            // The assistant can request both sets of modes. Prefer the actual selection.
            if (uris.size == 1) {
                addAll(singleImage?.sorted().orEmpty())
                addAll(multipleImages?.sorted().orEmpty())
            } else {
                addAll(multipleImages?.sorted().orEmpty())
                addAll(singleImage?.sorted().orEmpty())
            }
        } else {
            addAll(primary.sorted())
            addAll(fileScreens)
        }
        addAll(extra.sorted())
    }

    class Options internal constructor() {

        private val entries = mutableListOf<Pair<Int, Screen>>()

        fun add(order: Int, screen: Screen?) {
            if (screen != null) entries.add(order to screen)
        }

        fun addAll(order: Int, screens: List<Screen>) {
            screens.forEach { add(order, it) }
        }

        internal fun sorted(): List<Screen> {
            entries.sortBy { it.first }
            return entries.map { it.second }
        }

    }

}