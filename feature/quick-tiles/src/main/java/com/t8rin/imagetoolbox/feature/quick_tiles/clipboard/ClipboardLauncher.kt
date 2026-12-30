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

package com.t8rin.imagetoolbox.feature.quick_tiles.clipboard

import android.content.ClipboardManager
import android.content.ContentResolver
import android.content.Intent
import android.os.TransactionTooLargeException
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.getSystemService
import androidx.lifecycle.lifecycleScope
import com.t8rin.imagetoolbox.core.domain.utils.runSuspendCatching
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.core.ui.utils.helper.AppActivityClass
import com.t8rin.imagetoolbox.core.ui.utils.helper.ContextUtils.buildIntent
import com.t8rin.imagetoolbox.core.ui.utils.helper.ContextUtils.getScreenExtra
import com.t8rin.imagetoolbox.core.ui.utils.helper.ContextUtils.postToast
import com.t8rin.imagetoolbox.core.ui.utils.helper.ContextUtils.putScreenExtra
import com.t8rin.imagetoolbox.core.ui.widget.utils.screensFor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class ClipboardLauncher : AppCompatActivity() {

    private var pasteJob: Job? = null

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (!hasFocus || isFinishing || pasteJob != null) return

        pasteJob = lifecycleScope.launch {
            runSuspendCatching {
                val input = withContext(Dispatchers.IO) { clipboardIntent() }
                if (input == null) postToast(R.string.clipboard_paste_invalid_empty)
                else startActivity(input)
            }.onFailure {
                postToast(
                    if (it is TransactionTooLargeException) R.string.clipboard_data_is_too_large
                    else R.string.clipboard_paste_invalid_empty
                )
            }
            finish()
        }
    }

    private fun clipboardIntent(): Intent? {
        val screen = intent.getScreenExtra() ?: return null
        val clip = getSystemService<ClipboardManager>()?.primaryClip ?: return null
        for (index in 0 until clip.itemCount) {
            val uri = clip.getItemAt(index).uri ?: continue
            if (uri.scheme != ContentResolver.SCHEME_CONTENT) continue

            val mime = contentResolver.getType(uri)
                ?: clip.description.filterMimeTypes("image/*")?.firstOrNull()
                ?: continue
            if (!mime.startsWith("image/")) continue
            if (listOf(uri).screensFor(null).none { it.id == screen.id }) continue

            return buildIntent(AppActivityClass) {
                action = Intent.ACTION_SEND
                type = mime
                putScreenExtra(screen)
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
        }
        return null
    }

}