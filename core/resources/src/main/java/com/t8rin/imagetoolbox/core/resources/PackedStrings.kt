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

package com.t8rin.imagetoolbox.core.resources

import android.content.Context
import android.content.res.Resources
import android.os.LocaleList
import android.util.LruCache
import android.util.SparseArray
import androidx.annotation.RawRes
import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.platform.LocalResources
import com.t8rin.imagetoolbox.core.resources.utils.openDecodedRawResource

private val translations = object : LruCache<LocaleList, Translations>(4) {
    override fun create(key: LocaleList) = Translations()
}

private class Translations {
    private val resolved = SparseArray<String>()
    private val ui = StringTable(R.raw.ui_texts)
    private val help = StringTable(R.raw.help_texts)
    private val texture = StringTable(R.raw.texture_texts)
    private val reference = StringTable(R.raw.reference_texts)

    fun get(resources: Resources, @StringRes id: Int): String {
        synchronized(resolved) { resolved[id] }?.let { return it }

        val value = resources.getText(id).toString()
        if (value.length != 2) return value
        val table = when (value[0]) {
            '\uE000' -> ui
            '\uE001' -> help
            '\uE002' -> texture
            '\uE003' -> reference
            else -> return value
        }
        val text = table.get(resources, value[1] - '\uE000')
        synchronized(resolved) { resolved.put(id, text) }
        return text
    }
}

private class StringTable(@RawRes private val raw: Int) {
    private var strings: List<String>? = null

    @Synchronized
    fun get(resources: Resources, index: Int): String {
        val texts = strings ?: resources.openDecodedRawResource(raw).use {
            it.readBytes().decodeToString().split('\u0000')
        }.also { strings = it }
        return texts[index]
    }
}

// Entry points for ImageToolboxPackedStringsPlugin. Keep the JVM signatures in sync.
internal fun Context.getPackedString(@StringRes id: Int): String =
    resources.getPackedString(id)

internal fun Context.getPackedString(@StringRes id: Int, args: Array<out Any?>): String =
    resources.getPackedString(id, args)

internal fun Resources.getPackedString(@StringRes id: Int): String =
    translations[configuration.locales].get(this, id)

internal fun Resources.getPackedString(@StringRes id: Int, args: Array<out Any?>): String =
    String.format(configuration.locales[0], getPackedString(id), *args)

@Composable
@ReadOnlyComposable
internal fun packedStringResource(@StringRes id: Int): String =
    LocalResources.current.getPackedString(id)

@Composable
@ReadOnlyComposable
internal fun packedStringResource(@StringRes id: Int, args: Array<out Any?>): String =
    LocalResources.current.getPackedString(id, args)