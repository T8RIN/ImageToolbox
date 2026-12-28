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

package com.t8rin.logger

import android.app.Application
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import java.io.BufferedWriter
import java.io.File
import java.io.FileOutputStream
import java.io.RandomAccessFile
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

internal class LogsWriter(
    private val context: Application,
    private val logsFilename: String,
    isSyncCreate: Boolean,
    startupLog: Logger.Log = STARTUP_LOG,
    internal val errorHandler: (Throwable) -> Unit = {},
    private val logMapper: LogMapper = LogMapper.Default,
    private val maxFileSize: Int? = MAX_SIZE,
) {

    internal var logsFile: File? = null

    @Volatile
    private var generation = 0L

    init {
        val create = suspend {
            if (logsFile != null) throw IllegalStateException("LogWriter must be initialized only once")

            currentCoroutineContext().ensureActive()
            runCatching {
                logsFile = File(context.filesDir, logsFilename).apply {
                    if (!exists()) createNewFile()
                    trimLogs(this)
                }
                writeData { writer ->
                    writer.write(
                        logMapper.asMessage(startupLog)
                    )
                    writer.newLine()
                }
            }.onFailure {
                currentCoroutineContext().ensureActive()
                it.makeLog("LogsWriter", Logger.Level.Warn) { "Failed to initialize log file" }
            }
        }

        if (isSyncCreate) {
            runBlocking { create() }
        } else {
            CoroutineScope(Dispatchers.IO).launch {
                create()
            }
        }
    }

    @Synchronized
    private fun writeData(
        file: File? = logsFile,
        use: (BufferedWriter) -> Unit
    ) {
        runCatching {
            try {
                FileOutputStream(file, true)
                    .bufferedWriter()
                    .use(use)
            } finally {
                file?.let(::trimLogs)
            }
        }
    }

    @Synchronized
    private fun trimLogs(file: File) {
        val limit = maxFileSize?.toLong()?.coerceAtLeast(0L) ?: return
        if (file.length() <= limit) return

        val bytes = ByteArray(minOf(limit / 2, PREVIEW_SIZE.toLong()).toInt())
        RandomAccessFile(file, "rw").use { output ->
            output.seek(output.length() - bytes.size)
            output.readFully(bytes)

            val start = bytes.indexOf(NEW_LINE.toByte())
                .takeIf { it >= 0 }
                ?.plus(1)
                ?: bytes.size
            output.seek(0)
            output.write(bytes, start, bytes.size - start)
            output.setLength((bytes.size - start).toLong())
            generation++
        }
    }

    fun writeLog(log: Logger.Log) {
        writeData { writer ->
            writer.write(
                logMapper.asMessage(log)
            )
            writer.newLine()
        }
    }

    @Synchronized
    fun clearLogs() {
        logsFile?.outputStream()?.close()
        generation++
    }

    @Synchronized
    fun readLogs(maxBytes: Int = PREVIEW_SIZE): String {
        val file = logsFile?.takeIf { it.exists() } ?: return ""
        if (maxBytes <= 0 || file.length() <= maxBytes) return file.readText()

        val bytes = ByteArray(maxBytes)
        RandomAccessFile(file, "r").use { randomAccessFile ->
            randomAccessFile.seek(file.length() - maxBytes)
            randomAccessFile.readFully(bytes)
        }

        return bytes.toString(Charsets.UTF_8)
    }

    fun readLogLineReferences(
        previous: LogLinesSnapshot = LogLinesSnapshot.Empty,
        query: String = ""
    ): LogLinesSnapshot {
        val file = logsFile?.takeIf(File::exists) ?: return LogLinesSnapshot.Empty
        val version = generation
        val length = file.length()
        val base = previous.takeIf {
            it.generation == version && it.endOffset <= length && (it.complete || it.endOffset == length)
        } ?: LogLinesSnapshot.Empty
        val sameQuery = base.query == query
        if (base === previous && length == base.endOffset && sameQuery) return base

        val append = length > base.endOffset
        val ends = if (append) base.ends.copyForAppend() else base.ends
        val matches = when {
            query.isEmpty() -> null
            sameQuery -> base.matches?.copyForAppend() ?: LogPositions()
            else -> LogPositions()
        }
        val matcher = matches?.let { LogQuery(query) }
        var position = if (sameQuery || matches == null) base.endOffset else 0L
        var lineNumber = if (position == 0L) 0 else base.ends.size
        var complete = position == 0L || base.complete

        fun finishLine(end: Long) {
            if (append && end >= base.endOffset) ends.add(end)
            if (matcher?.finishLine() == true) matches.add(lineNumber.toLong())
            lineNumber++
        }

        RandomAccessFile(file, "r").use { input ->
            input.seek(position)
            val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
            while (position < length && generation == version) {
                if (Thread.interrupted()) throw InterruptedException()
                val count =
                    input.read(buffer, 0, minOf(buffer.size.toLong(), length - position).toInt())
                if (count < 0) break
                var start = 0
                for (i in 0 until count) {
                    if (buffer[i] == NEW_LINE.toByte()) {
                        matcher?.append(buffer, start, i)
                        finishLine(position + i)
                        start = i + 1
                    }
                }
                matcher?.append(buffer, start, count)
                complete = start == count
                position += count
            }
        }
        if (position != length || synchronized(this) { version != generation }) {
            return LogLinesSnapshot.Empty
        }
        if (!complete) finishLine(position)

        return LogLinesSnapshot(ends, matches, query, length, version, complete)
    }

    @Synchronized
    fun readLogLine(line: LogLineReference): String {
        val file = logsFile?.takeIf { it.exists() } ?: return ""
        if (line.generation != generation) return ""
        val availableBytes = (file.length() - line.start).coerceAtLeast(0L)
        val length = (line.end - line.start).coerceIn(0L, availableBytes)
        if (length == 0L) return ""

        val bytes = ByteArray(minOf(length, MAX_LINE_PREVIEW.toLong()).toInt())
        RandomAccessFile(file, "r").use { input ->
            input.seek(line.start)
            input.readFully(bytes)
        }

        val text = bytes.toString(Charsets.UTF_8)
        return if (length > bytes.size) "${text.trimEnd('�')}…" else text.removeSuffix("\r")
    }

    companion object {
        internal val STARTUP_LOG = Logger.Log(
            tag = "Logger_Launch",
            message = "* Application Launched *",
            level = Logger.Level.Info
        )
        internal const val MAX_SIZE = 128 * 1024 * 1024
        internal const val PREVIEW_SIZE = 512 * 1024
        private const val NEW_LINE = '\n'.code
        private const val MAX_LINE_PREVIEW = 16 * 1024
    }
}

// Keep enough UTF-8 bytes between windows for a case-insensitive match across a read boundary.
private class LogQuery(private val query: String) {
    private val overlap = query.length * 4 + 4
    private val bytes = ByteArray(overlap + maxOf(DEFAULT_BUFFER_SIZE, overlap))
    private var size = 0
    private var matched = false

    fun append(source: ByteArray, start: Int, end: Int) {
        var offset = start
        while (offset < end && !matched) {
            val count = minOf(end - offset, bytes.size - size)
            source.copyInto(bytes, size, offset, offset + count)
            offset += count
            size += count
            if (size == bytes.size) {
                var boundary = size - 1
                while (boundary > 0 && bytes[boundary].toInt() and 0xc0 == 0x80) boundary--
                matched =
                    String(bytes, 0, boundary, Charsets.UTF_8).contains(query, ignoreCase = true)
                var keep = size - overlap
                while (keep < size && bytes[keep].toInt() and 0xc0 == 0x80) keep++
                bytes.copyInto(bytes, 0, keep, size)
                size -= keep
            }
        }
    }

    fun finishLine(): Boolean {
        val length = if (size > 0 && bytes[size - 1] == '\r'.code.toByte()) size - 1 else size
        val result =
            matched || String(bytes, 0, length, Charsets.UTF_8).contains(query, ignoreCase = true)
        size = 0
        matched = false
        return result
    }
}

internal class LogsWriterNotInitialized : Throwable()

fun interface LogMapper {
    fun asMessage(log: Logger.Log): String

    companion object {
        val Default by lazy {
            LogMapper { [tag, message, level] ->
                val time =
                    SimpleDateFormat("dd-MM-yyyy HH:mm:ss", Locale.getDefault()).format(Date())
                "$time ($tag) [$level]: $message"
            }
        }
    }
}