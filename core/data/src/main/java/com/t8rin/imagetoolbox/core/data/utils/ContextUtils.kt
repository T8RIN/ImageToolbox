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

package com.t8rin.imagetoolbox.core.data.utils

import android.Manifest
import android.app.usage.StorageStatsManager
import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Process
import android.os.StatFs
import androidx.compose.ui.unit.Density
import androidx.core.content.ContextCompat
import androidx.core.content.getSystemService
import com.t8rin.imagetoolbox.core.domain.saving.model.StorageSize
import com.t8rin.imagetoolbox.core.domain.utils.FileMode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import java.io.File
import java.io.OutputStream

fun Context.isExternalStorageWritable(): Boolean {
    return Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU || ContextCompat.checkSelfPermission(
        this,
        Manifest.permission.WRITE_EXTERNAL_STORAGE
    ) == PackageManager.PERMISSION_GRANTED
}

fun Context.openWriteableStream(
    uri: Uri?,
    onFailure: (Throwable) -> Unit = {}
): OutputStream? = uri?.let {
    runCatching {
        openOutputStream(
            uri = uri,
            mode = FileMode.ReadWrite
        )
    }.getOrElse {
        runCatching {
            openOutputStream(
                uri = uri,
                mode = FileMode.Write
            )
        }.onFailure(onFailure).getOrNull()
    }
}

fun Context.openFileDescriptor(uri: Uri, mode: FileMode = FileMode.Read) =
    contentResolver.openFileDescriptor(uri, mode.mode)

fun Context.openOutputStream(uri: Uri, mode: FileMode) =
    contentResolver.openOutputStream(uri, mode.mode)

internal suspend fun Context.clearCache() = coroutineScope {
    runCatching {
        cacheDir?.deleteRecursively()
        codeCacheDir?.deleteRecursively()
        externalCacheDir?.deleteRecursively()
        externalCacheDirs?.forEach {
            it.deleteRecursively()
        }
    }
}

internal fun Context.cacheSize(): Long = runCatching {
    val cache =
        cacheDir?.walkTopDown()?.sumOf { if (it.isFile) it.length() else 0 } ?: 0
    val code =
        codeCacheDir?.walkTopDown()?.sumOf { if (it.isFile) it.length() else 0 } ?: 0
    var size = cache + code
    externalCacheDirs?.forEach { file ->
        size += file?.walkTopDown()?.sumOf { if (it.isFile) it.length() else 0 } ?: 0
    }

    size
}.getOrNull() ?: 0

internal suspend fun Context.storageSize(): StorageSize = withContext(Dispatchers.IO) {
    val info = applicationInfo
    val free = StatFs(filesDir.absolutePath).availableBytes
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        runCatching {
            getSystemService<StorageStatsManager>()?.queryStatsForPackage(
                info.storageUuid,
                packageName,
                Process.myUserHandle()
            )
        }.getOrNull()?.let {
            return@withContext StorageSize(
                app = it.appBytes,
                data = it.dataBytes,
                free = free
            )
        }
    }

    StorageSize(
        app = File(info.sourceDir).length() + info.splitSourceDirs.orEmpty().sumOf {
            File(it).length()
        },
        data = dataDir.sizeOnDisk() +
                getExternalFilesDirs(null).filterNotNull().sumOf(File::sizeOnDisk) +
                externalCacheDirs.filterNotNull().sumOf(File::sizeOnDisk),
        free = free
    )
}

fun Context.isInstalledFromPlayStore(): Boolean = verifyInstallerId(
    listOf(
        "com.android.vending",
        "com.google.android.feedback"
    )
)

private fun Context.verifyInstallerId(
    validInstallers: List<String>,
): Boolean = validInstallers.contains(getInstallerPackageName(packageName))

private fun Context.getInstallerPackageName(
    packageName: String
): String? = runCatching {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
        packageManager.getInstallSourceInfo(packageName).installingPackageName
    } else {
        @Suppress("DEPRECATION")
        packageManager.getInstallerPackageName(packageName)
    }
}.getOrNull()

val Context.density: Density
    get() = object : Density {
        override val density: Float
            get() = resources.displayMetrics.density
        override val fontScale: Float
            get() = resources.configuration.fontScale
    }