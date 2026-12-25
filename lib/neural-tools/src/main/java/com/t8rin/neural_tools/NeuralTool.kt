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

package com.t8rin.neural_tools

import android.app.Application

abstract class NeuralTool {
    protected val context get() = application

    companion object {
        private var _downloader: NeuralToolDownloader? = null
        internal val downloader: NeuralToolDownloader get() = checkNotNull(_downloader)

        private var _context: Application? = null
        internal val application: Application
            get() = _context
                ?: throw NullPointerException("Call NeuralTool.init() in Application onCreate to use this feature")

        internal lateinit var useGpu: () -> Boolean
            private set

        fun init(
            context: Application,
            useGpu: () -> Boolean,
            downloader: NeuralToolDownloader
        ) {
            this.useGpu = useGpu
            _downloader = downloader
            _context = context
        }
    }
}