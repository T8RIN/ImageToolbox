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

package com.t8rin.imagetoolbox.core.data.image.utils

import oupson.apng.utils.Utils
import java.io.DataInputStream
import java.io.InputStream

private const val MAX_GIF_LOOP_COUNT = 65_535

data class ApngAnimationInfo(
    val width: Int,
    val height: Int,
    val loopCount: Int,
    val frameDelaysMillis: List<Int>
)

fun ByteArray.apngAnimationInfo(): ApngAnimationInfo = inputStream().apngAnimationInfo()

fun InputStream.apngAnimationInfo(minFrameDelayMillis: Int = 10): ApngAnimationInfo {
    val stream = DataInputStream(this)
    val type = ByteArray(4)
    var loopCount = 0
    var width = 0
    var height = 0
    val frameDelays = mutableListOf<Int>()
    val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
    stream.readFully(buffer, 0, Utils.pngSignature.size)
    require(Utils.isPng(buffer))

    do {
        val length = stream.readInt()
        require(length >= 0)
        stream.readFully(type)
        when {
            type.contentEquals(Utils.IHDR) -> {
                require(length == 13)
                stream.readFully(buffer, 0, length)
                width = Utils.uIntFromBytesBigEndian(buffer)
                height = Utils.uIntFromBytesBigEndian(buffer, 4)
            }

            type.contentEquals(Utils.acTL) -> {
                require(length == 8)
                stream.readInt() // Frame count
                loopCount =
                    stream.readInt().toUInt().coerceAtMost(MAX_GIF_LOOP_COUNT.toUInt()).toInt()
            }

            type.contentEquals(Utils.fcTL) -> {
                require(length == 26)
                stream.readFully(buffer, 0, length)
                val numerator = Utils.uShortFromBytesBigEndian(buffer, 20)
                val denominator =
                    Utils.uShortFromBytesBigEndian(buffer, 22).takeIf { it != 0 } ?: 100
                frameDelays += ((numerator * 1000L + denominator / 2) / denominator)
                    .toInt()
                    .coerceAtLeast(minFrameDelayMillis)
            }

            type.contentEquals(Utils.IEND) -> require(length == 0)

            else -> {
                var left = length - stream.skipBytes(length)
                while (left > 0) {
                    val count = minOf(left, buffer.size)
                    stream.readFully(buffer, 0, count)
                    left -= count
                }
            }
        }
        stream.readInt() // Chunk CRC
    } while (!type.contentEquals(Utils.IEND))

    return ApngAnimationInfo(
        width = width,
        height = height,
        loopCount = loopCount,
        frameDelaysMillis = frameDelays
    )
}