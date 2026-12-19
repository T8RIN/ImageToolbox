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

package oupson.apng.exceptions

class BadCRCException : Exception()

class BadApngException(override val message: String? = null) : Exception()

class InvalidFrameSizeException(
    animationWidth: Int,
    animationHeight: Int,
    frameWidth: Int,
    frameHeight: Int,
    isFirstFrame: Boolean
) : Exception() {
    override val message: String = when {
        animationWidth != frameWidth && isFirstFrame -> {
            "Width of first frame must be equal to width of APNG ($animationWidth != $frameWidth)."
        }

        animationHeight != frameHeight && isFirstFrame -> {
            "Height of first frame must be equal to height of APNG ($animationHeight != $frameHeight)."
        }

        frameWidth > animationWidth -> {
            "Frame width must be inferior or equal at the animation width ($animationWidth < $frameWidth)."
        }

        frameHeight > animationHeight -> {
            "Frame height must be inferior or equal at the animation height ($animationHeight < $frameHeight)."
        }

        else -> {
            "Frame offsets place the frame outside the APNG canvas."
        }
    }
}

class BadBitmapsDiffSize(
    firstBitmapWidth: Int,
    firstBitmapHeight: Int,
    secondBitmapWidth: Int,
    secondBitmapHeight: Int
) : Exception() {
    override val message: String =
        "${firstBitmapWidth}x${firstBitmapHeight} must be bigger than or equal to ${secondBitmapWidth}x${secondBitmapHeight}"
}

class BadParameterException(message: String) : Exception(message)