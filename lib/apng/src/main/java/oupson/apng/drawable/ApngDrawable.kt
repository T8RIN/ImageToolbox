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

package oupson.apng.drawable

import android.graphics.Bitmap
import android.graphics.drawable.AnimationDrawable

/** APNG frames and their display durations. The optional cover is outside the animation. */
class ApngDrawable : AnimationDrawable() {
    var coverFrame: Bitmap? = null

    /** Total number of plays, or zero to loop indefinitely. */
    var repetitionCount = 0L
        internal set(value) {
            field = value
            isOneShot = value == 1L
        }

    private var completedPlays = 0L

    override fun start() {
        if (!isRunning) completedPlays = 0
        super.start()
    }

    override fun run() {
        if (repetitionCount > 1 && current === getFrame(numberOfFrames - 1)) {
            completedPlays++
            if (completedPlays == repetitionCount) {
                stop()
                return
            }
        }
        super.run()
    }
}