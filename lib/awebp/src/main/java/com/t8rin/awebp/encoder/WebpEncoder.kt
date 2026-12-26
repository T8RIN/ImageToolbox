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

package com.t8rin.awebp.encoder

import android.graphics.Bitmap
import android.graphics.Bitmap.CompressFormat
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Rect
import android.os.Build
import androidx.annotation.WorkerThread
import androidx.core.graphics.createBitmap
import com.github.penfeizhou.animation.gif.decode.ApplicationExtension
import com.github.penfeizhou.animation.gif.decode.ColorTable
import com.github.penfeizhou.animation.gif.decode.GifFrame
import com.github.penfeizhou.animation.gif.decode.GifParser
import com.github.penfeizhou.animation.gif.decode.GraphicControlExtension
import com.github.penfeizhou.animation.gif.decode.ImageDescriptor
import com.github.penfeizhou.animation.gif.decode.LogicalScreenDescriptor
import com.github.penfeizhou.animation.gif.io.GifReader
import com.github.penfeizhou.animation.gif.io.GifWriter
import com.github.penfeizhou.animation.io.ByteBufferReader
import com.github.penfeizhou.animation.loader.Loader
import com.github.penfeizhou.animation.webp.decode.BaseChunk
import com.github.penfeizhou.animation.webp.decode.ICCPChunk
import com.github.penfeizhou.animation.webp.decode.VP8XChunk
import com.github.penfeizhou.animation.webp.decode.WebPParser
import com.github.penfeizhou.animation.webp.io.WebPReader
import com.github.penfeizhou.animation.webp.io.WebPWriter
import com.t8rin.logger.Logger.Level
import com.t8rin.logger.makeLog
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.IOException
import java.nio.ByteBuffer
import java.util.concurrent.CancellationException

/**
 * @Description: com.github.penfeizhou.animation.awebpencoder
 * @Author: pengfei.zhou
 * @CreateDate: 2019-08-02
 */
internal class WebpEncoder {
    private var bgColor = 0
    private var loopCount = 0
    private val writer = WebPWriter()
    private val frameInfoList = ArrayList<FrameInfo>()
    private var quality = 80
    private val outputStream = ByteArrayOutputStream()
    private var width = 0
    private var height = 0

    private fun loadGif(loader: Loader) {
        try {
            val reader = GifReader(loader.obtain())
            val blocks = GifParser.parse(reader)
            var globalColorTable: ColorTable? = null
            val frames = ArrayList<GifFrame>()
            var graphicControlExtension: GraphicControlExtension? = null
            var bgColorIndex = -1
            for (block in blocks) {
                if (block is LogicalScreenDescriptor) {
                    width = block.screenWidth
                    height = block.screenHeight
                    if (block.gColorTableFlag()) {
                        bgColorIndex = block.bgColorIndex.toInt() and 0xff
                    }
                } else if (block is ColorTable) {
                    globalColorTable = block
                } else if (block is GraphicControlExtension) {
                    graphicControlExtension = block
                } else if (block is ImageDescriptor) {
                    val gifFrame =
                        GifFrame(reader, globalColorTable, graphicControlExtension, block)
                    frames.add(gifFrame)
                } else if (block is ApplicationExtension && "NETSCAPE2.0" == block.identifier) {
                    loopCount = block.loopCount
                }
            }
            if (globalColorTable != null && bgColorIndex > 0) {
                val abgr = globalColorTable.colorTable[bgColorIndex]
                this.bgColor =
                    Color.rgb(abgr and 0xff, (abgr shr 8) and 0xff, (abgr shr 16) and 0xff)
            }
            val writer = GifWriter()
            for (frame in frames) {
                writer.reset(frame.frameWidth * frame.frameHeight)
                val pixels = writer.asIntArray()
                frame.encode(pixels, 1)
                val bitmap = createBitmap(frame.frameWidth, frame.frameHeight)
                bitmap.copyPixelsFromBuffer(writer.asBuffer().rewind())
                frameInfoList.add(
                    FrameInfo(
                        bitmap = bitmap,
                        frameX = frame.frameX,
                        frameY = frame.frameY,
                        duration = frame.frameDuration,
                        disposal = frame.disposalMethod in 2..3,
                        blending = frame.disposalMethod in 0..3
                    )
                )
            }
        } catch (e: IOException) {
            e.makeLog(TAG)
        }
    }

    fun loopCount(loopCount: Int): WebpEncoder {
        this.loopCount = loopCount
        return this
    }

    fun addFrame(bitmap: Bitmap, duration: Int) {
        frameInfoList.add(FrameInfo(bitmap, duration))
        width = maxOf(width, bitmap.width)
        height = maxOf(height, bitmap.height)
    }

    fun quality(quality: Int): WebpEncoder {
        this.quality = quality
        return this
    }

    @WorkerThread
    fun build(): ByteArray {
        checkInterrupted()
        // 100M
        writer.reset(1000 * 1000 * 100)
        val colorProfile = this.sharedColorProfile
        writeHeader(colorProfile)

        //ANMF
        for (frameInfo in frameInfoList) {
            checkInterrupted()
            encodeFrame(frameInfo, colorProfile != null)
        }

        checkInterrupted()
        val bytes = writer.toByteArray()
        val size = writer.position() - 8
        bytes[4] = (size and 0xff).toByte()
        bytes[5] = ((size shr 8) and 0xff).toByte()
        bytes[6] = ((size shr 16) and 0xff).toByte()
        bytes[7] = ((size shr 24) and 0xff).toByte()
        return bytes.copyOf(writer.position())
    }

    suspend fun writeTo(
        file: File,
        width: Int,
        height: Int,
        writeFrames: suspend ((Bitmap, Int) -> Unit) -> Unit
    ) {
        this.width = width
        this.height = height
        file.outputStream().use { output ->
            writer.reset(44)
            writeHeader(null)
            output.write(writer.toByteArray(), 0, writer.position())
            writeFrames { bitmap, duration ->
                require(bitmap.width == width && bitmap.height == height)
                val size = encodeFrame(
                    frameInfo = FrameInfo(bitmap, duration),
                    preserveColorSpace = false,
                    resetWriter = true
                )
                check(size > 0)
                output.write(writer.toByteArray(), 0, writer.position())
            }
            val size = output.channel.position() - 8
            require(size <= UInt.MAX_VALUE.toLong())
            output.channel.position(4)
            writer.reset(4)
            writer.putUInt32(size.toInt())
            output.write(writer.toByteArray(), 0, writer.position())
        }
    }

    private fun writeHeader(colorProfile: ByteArray?) {
        val vp8xPayloadSize = 10

        //header
        writer.putFourCC("RIFF")
        writer.putUInt32(4)
        writer.putFourCC("WEBP")

        //VP8X
        writer.putFourCC("VP8X")
        writer.putUInt32(vp8xPayloadSize)
        writer.putByte((0x10 or 0x2 or (if (colorProfile == null) 0 else 0x20)).toByte())
        writer.putUInt24(0)
        writer.put1Based(width)
        writer.put1Based(height)
        if (colorProfile != null) {
            writer.putFourCC("ICCP")
            writer.putUInt32(colorProfile.size)
            colorProfile.copyInto(writer.toByteArray(), writer.position())
            writer.skip(colorProfile.size)
            if ((colorProfile.size and 1) != 0) writer.putByte(0.toByte())
        }
        //ANIM
        writer.putFourCC("ANIM")
        writer.putUInt32(6)
        writer.putUInt32(this.bgColor)
        writer.putUInt16(this.loopCount)
    }

    private val webpFormat: CompressFormat
        get() = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            if (quality == 100) CompressFormat.WEBP_LOSSLESS else CompressFormat.WEBP_LOSSY
        } else CompressFormat.WEBP

    private val sharedColorProfile: ByteArray?
        get() {
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O || frameInfoList.isEmpty()) return null

            val space = frameInfoList[0].bitmap.colorSpace
            if (space == null || space.isSrgb) return null
            for (frame in frameInfoList) {
                if (space != frame.bitmap.colorSpace) return null
            }

            val sample = createBitmap(1, 1, hasAlpha = false, colorSpace = space)
            try {
                outputStream.reset()
                if (!sample.compress(webpFormat, quality, outputStream)) return null
                val data = outputStream.toByteArray()
                val reader = WebPReader(ByteBufferReader(ByteBuffer.wrap(data)))
                for (chunk in WebPParser.parse(reader)) {
                    if (chunk is ICCPChunk) {
                        val offset = chunk.offset + 8
                        if (offset !in 0..data.size || chunk.payloadSize !in 0..data.size - offset) {
                            throw IOException("Invalid ICC profile size")
                        }
                        return data.copyOfRange(offset, offset + chunk.payloadSize)
                    }
                }
            } catch (e: IOException) {
                e.makeLog(TAG, Level.Warn) { "Cannot read animation color profile" }
            } finally {
                sample.recycle()
            }
            return null
        }

    private fun encodeFrame(
        frameInfo: FrameInfo,
        preserveColorSpace: Boolean,
        resetWriter: Boolean = false
    ): Int {
        outputStream.reset()
        val source = frameInfo.bitmap
        var frame = source
        if (!preserveColorSpace && Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val colorSpace = source.colorSpace
            if (colorSpace != null && !colorSpace.isSrgb) {
                // Animation frame chunks share one color space. This writer uses sRGB.
                frame = createBitmap(source.width, source.height)
                Canvas(frame).drawBitmap(
                    source, null,
                    Rect(0, 0, source.width, source.height), null
                )
            }
        }
        try {
            if (!frame.compress(webpFormat, quality, outputStream)) {
                "error in encode frame".makeLog(TAG, Level.Error)
                return 0
            }
        } finally {
            if (frame != source) frame.recycle()
        }

        checkInterrupted()
        val byteBuffer = ByteBuffer.wrap(outputStream.toByteArray(), 0, outputStream.size())
        val reader = WebPReader(ByteBufferReader(byteBuffer))

        try {
            val chunks = WebPParser.parse(reader)

            var payLoadSize = 16
            var width = frameInfo.bitmap.width
            var height = frameInfo.bitmap.height
            for (chunk in chunks) {
                if (chunk is VP8XChunk) {
                    width = chunk.canvasWidth
                    height = chunk.canvasHeight
                    continue
                }
                if (chunk is ICCPChunk) {
                    continue
                }
                payLoadSize += chunk.payloadSize + 8
                payLoadSize += payLoadSize and 1
            }
            if (resetWriter) writer.reset(payLoadSize + 8)
            writer.putUInt32(BaseChunk.fourCCToInt("ANMF"))
            writer.putUInt32(payLoadSize)
            writer.putUInt24(frameInfo.frameX / 2)
            writer.putUInt24(frameInfo.frameY / 2)
            writer.put1Based(width)
            writer.put1Based(height)
            writer.putUInt24(frameInfo.duration)
            writer.putByte(((if (frameInfo.blending) 0x2 else 0) or (if (frameInfo.disposal) 0x1 else 0)).toByte())
            for (chunk in chunks) {
                if (chunk is VP8XChunk) {
                    continue
                }
                if (chunk is ICCPChunk) {
                    continue
                }
                writeChunk(writer, reader, chunk)
            }
            return payLoadSize
        } catch (e: IOException) {
            e.makeLog(TAG) { "error in encode frame" }
        }
        return 0
    }

    fun backgroundColor(backgroundColor: Int): WebpEncoder {
        this.bgColor = backgroundColor
        return this
    }

    @Throws(IOException::class)
    private fun writeChunk(writer: WebPWriter, reader: WebPReader, chunk: BaseChunk) {
        writer.putUInt32(chunk.chunkFourCC)
        writer.putUInt32(chunk.payloadSize)
        reader.reset()
        reader.skip((chunk.offset + 8).toLong())
        reader.read(writer.toByteArray(), writer.position(), chunk.payloadSize)
        writer.skip(chunk.payloadSize)
        if ((chunk.payloadSize and 1) == 1) {
            writer.putByte(0.toByte())
        }
    }

    private class FrameInfo(
        val bitmap: Bitmap,
        val duration: Int,
        val frameX: Int = 0,
        val frameY: Int = 0,
        val blending: Boolean = true,
        val disposal: Boolean = true
    )

    companion object {
        private val TAG: String = WebpEncoder::class.java.simpleName
        fun fromGif(loader: Loader): WebpEncoder {
            val webPEncoder = WebpEncoder()
            webPEncoder.loadGif(loader)
            return webPEncoder
        }

        private fun checkInterrupted() {
            if (Thread.currentThread().isInterrupted) {
                throw CancellationException("WebP encoding interrupted")
            }
        }
    }
}