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
import android.util.LruCache
import android.util.TypedValue
import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import com.t8rin.imagetoolbox.core.resources.utils.openDecodedRawResource
import org.json.JSONArray

private val helpStrings = LruCache<Pair<Int, String>, JSONArray>(4)
private val textureStrings = LruCache<Pair<Int, String>, JSONArray>(4)

fun Context.getPackedString(
    @StringRes id: Int
): String = resources.getPackedString(id)

fun Context.getPackedString(
    @StringRes id: Int,
    vararg formatArgs: Any
): String = String.format(resources.configuration.locales[0], getPackedString(id), *formatArgs)

private fun Resources.getPackedString(
    @StringRes id: Int
): String {
    val value = getString(id)
    val raw = when {
        value.startsWith("help_text_") -> R.raw.help_texts
        value.startsWith("texture_text_") -> R.raw.texture_texts
        else -> return value
    }
    val index = value.substringAfterLast('_').toIntOrNull() ?: return value

    val resource = TypedValue().also { getValue(raw, it, true) }
    val key = resource.assetCookie to resource.string.toString()
    val cache = if (raw == R.raw.help_texts) helpStrings else textureStrings
    val strings = synchronized(cache) {
        cache[key] ?: openDecodedRawResource(raw).bufferedReader().use {
            JSONArray(it.readText())
        }.also { cache.put(key, it) }
    }

    return strings.getString(index)
}

@Composable
fun packedStringResource(
    @StringRes id: Int
): String {
    val context = LocalContext.current
    val configuration = LocalConfiguration.current
    return remember(context, configuration, id) {
        context.getPackedString(id)
    }
}