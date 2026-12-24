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
        internal lateinit var downloader: NeuralToolDownloader
            private set

        internal lateinit var application: Application
            private set

        internal lateinit var useGpu: () -> Boolean
            private set

        fun init(
            context: Application,
            useGpu: () -> Boolean,
            downloader: NeuralToolDownloader
        ) {
            this.useGpu = useGpu
            this.downloader = downloader
            application = context
        }
    }
}