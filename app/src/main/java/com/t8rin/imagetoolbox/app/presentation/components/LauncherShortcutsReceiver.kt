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

package com.t8rin.imagetoolbox.app.presentation.components

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.t8rin.imagetoolbox.app.presentation.components.functions.updatePinnedShortcuts
import kotlinx.coroutines.launch

internal class LauncherShortcutsReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_MY_PACKAGE_REPLACED) return

        val application = context.applicationContext as ImageToolboxApplication
        val result = goAsync()
        application.appScope.launch {
            try {
                val launcher = application.packageManager
                    .getLaunchIntentForPackage(application.packageName)
                launcher?.component?.let(application::updatePinnedShortcuts)
            } finally {
                result.finish()
            }
        }
    }

}