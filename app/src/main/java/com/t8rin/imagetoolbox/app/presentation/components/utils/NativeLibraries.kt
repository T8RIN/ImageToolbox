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

package com.t8rin.imagetoolbox.app.presentation.components.utils

import android.annotation.SuppressLint
import android.app.Application
import android.os.Build
import android.os.Process
import com.t8rin.imagetoolbox.core.resources.utils.openDecodedAsset
import com.t8rin.logger.Logger
import com.t8rin.logger.makeLog
import java.io.File
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream
import java.security.MessageDigest

internal object NativeLibraries {

    private lateinit var application: Application

    fun init(app: Application) {
        application = app
    }

    private val libraries by lazy {
        val assets = application.assets
        val abis = if (Process.is64Bit()) {
            Build.SUPPORTED_64_BIT_ABIS
        } else {
            Build.SUPPORTED_32_BIT_ABIS
        }

        val packed = assets.list("native").orEmpty()
        val abi = abis.firstOrNull { it in packed } ?: return@lazy emptyMap()
        val directory = "native/$abi"
        assets.open("$directory/index").bufferedReader().useLines { lines ->
            lines.associate { line ->
                val fields = line.split(' ')
                val name = fields.first()
                name to Library(
                    asset = "$directory/$name.xz",
                    checksum = fields[1],
                    dependencies = fields.drop(2)
                )
            }
        }
    }

    @JvmStatic
    @Synchronized
    fun loadLibrary(name: String) {
        try {
            val filename = System.mapLibraryName(name)
            val library = libraries[filename] ?: return System.loadLibrary(name)
            load(filename, library)
        } catch (error: IOException) {
            throw UnsatisfiedLinkError("Failed to load $name").apply { initCause(error) }
        }
    }

    @SuppressLint("UnsafeDynamicallyLoadedCode")
    private fun load(name: String, library: Library) {
        if (library.loaded) return
        library.dependencies.forEach { load(it, libraries.getValue(it)) }

        // LiteRT and LiteRT-LM can open the GPU backend by name outside DT_NEEDED.
        if (name == "liblitert_jni.so" || name == "liblitertlm_jni.so") {
            loadLibrary("LiteRt")
            try {
                loadLibrary("LiteRtClGlAccelerator")
            } catch (error: UnsatisfiedLinkError) {
                // The CPU backend can still run on devices without GPU support.
                error.makeLog("LiteRT", Logger.Level.Warn)
            }
        }

        val directory = application.codeCacheDir.resolve("native/${library.checksum}")
        val file = directory.resolve(name)
        if (!file.isFile || file.canWrite() || file.inputStream()
                .use { it.checksum() } != library.checksum
        ) {
            directory.mkdirs()
            val temp = File.createTempFile(name, null, directory)
            try {
                val checksum = temp.outputStream().use { output ->
                    if (!temp.setReadOnly()) throw IOException("Cannot make $name read-only")
                    application.assets.openDecodedAsset(library.asset).use { it.checksum(output) }
                }
                if (checksum != library.checksum) throw IOException("Invalid checksum for $name")
                if (!temp.renameTo(file)) throw IOException("Cannot install $name")
            } finally {
                temp.delete()
            }
        }
        System.load(file.absolutePath)
        library.loaded = true
    }

    private fun InputStream.checksum(output: OutputStream? = null): String {
        val digest = MessageDigest.getInstance("SHA-256")
        val buffer = ByteArray(64 * 1024)
        while (true) {
            val count = read(buffer)
            if (count == -1) break
            digest.update(buffer, 0, count)
            output?.write(buffer, 0, count)
        }
        return digest.digest().toHexString()
    }

    private class Library(
        val asset: String,
        val checksum: String,
        val dependencies: List<String>
    ) {
        var loaded = false
    }

}