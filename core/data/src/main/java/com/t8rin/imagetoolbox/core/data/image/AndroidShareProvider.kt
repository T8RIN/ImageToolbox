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

package com.t8rin.imagetoolbox.core.data.image

import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.webkit.MimeTypeMap
import androidx.core.content.FileProvider
import androidx.core.net.toUri
import com.t8rin.imagetoolbox.core.data.saving.io.FileWriteable
import com.t8rin.imagetoolbox.core.data.saving.io.UriReadable
import com.t8rin.imagetoolbox.core.domain.PDF
import com.t8rin.imagetoolbox.core.domain.coroutines.DispatchersHolder
import com.t8rin.imagetoolbox.core.domain.history.AppHistoryRepository
import com.t8rin.imagetoolbox.core.domain.image.ImageCompressor
import com.t8rin.imagetoolbox.core.domain.image.ImageGetter
import com.t8rin.imagetoolbox.core.domain.image.ImageShareProvider
import com.t8rin.imagetoolbox.core.domain.image.ShareProvider
import com.t8rin.imagetoolbox.core.domain.image.model.ImageInfo
import com.t8rin.imagetoolbox.core.domain.model.MimeType
import com.t8rin.imagetoolbox.core.domain.model.toMimeType
import com.t8rin.imagetoolbox.core.domain.resource.ResourceManager
import com.t8rin.imagetoolbox.core.domain.saving.FailureNotifier
import com.t8rin.imagetoolbox.core.domain.saving.FilenameCreator
import com.t8rin.imagetoolbox.core.domain.saving.io.Writeable
import com.t8rin.imagetoolbox.core.domain.saving.io.use
import com.t8rin.imagetoolbox.core.domain.saving.model.ImageSaveTarget
import com.t8rin.imagetoolbox.core.domain.utils.runSuspendCatching
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.core.utils.fileSize
import com.t8rin.logger.makeLog
import dagger.Lazy
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.withContext
import java.io.File
import javax.inject.Inject
import kotlin.random.Random

internal class AndroidShareProvider @Inject constructor(
    @ApplicationContext private val context: Context,
    private val imageGetter: ImageGetter<Bitmap>,
    private val imageCompressor: ImageCompressor<Bitmap>,
    private val filenameCreator: Lazy<FilenameCreator>,
    private val appHistoryRepository: AppHistoryRepository,
    private val failureNotifier: FailureNotifier,
    resourceManager: ResourceManager,
    dispatchersHolder: DispatchersHolder
) : DispatchersHolder by dispatchersHolder,
    ResourceManager by resourceManager,
    ShareProvider, ImageShareProvider<Bitmap> {

    override suspend fun shareImages(
        uris: List<String>,
        imageLoader: suspend (String) -> Pair<Bitmap, ImageInfo>?,
        onProgressChange: (Int) -> Unit
    ) = withContext(ioDispatcher) {
        val cachedUris = uris.mapIndexedNotNull { index, uri ->
            imageLoader(uri)?.let { [image, imageInfo] ->
                cacheImage(
                    image = image,
                    imageInfo = imageInfo
                )?.also {
                    onProgressChange(index + 1)
                }
            }
        }
        onProgressChange(-1)
        shareUris(cachedUris)
    }

    override suspend fun cacheImage(
        image: Bitmap,
        imageInfo: ImageInfo,
        filename: String?
    ): String? = withContext(ioDispatcher) {
        runSuspendCatching {
            val saveTarget = ImageSaveTarget(
                imageInfo = imageInfo,
                originalUri = imageInfo.originalUri ?: "share",
                sequenceNumber = null,
                data = byteArrayOf()
            )

            val realFilename = filename ?: filenameCreator.get().constructImageFilename(saveTarget)
            val byteArray = imageCompressor.compressAndTransform(image, imageInfo)

            cacheByteArray(
                byteArray = byteArray,
                filename = realFilename
            )
        }.onFailure(failureNotifier::send).getOrNull()
    }

    override suspend fun shareImage(
        imageInfo: ImageInfo,
        image: Bitmap,
        onComplete: () -> Unit
    ) = withContext(ioDispatcher) {
        cacheImage(
            image = image,
            imageInfo = imageInfo
        )?.let {
            shareUri(
                uri = it,
                type = imageInfo.imageFormat.mimeType,
                onComplete = {}
            )
        }
        onComplete()
    }

    override suspend fun shareUri(
        uri: String,
        type: MimeType.Single?,
        onComplete: () -> Unit
    ) {
        withContext(defaultDispatcher) {
            runSuspendCatching {
                shareUriImpl(
                    uri = uri,
                    type = type
                )
                onComplete()
            }.onFailure {
                val newUri = cacheData(
                    writeData = { output ->
                        UriReadable(uri.toUri(), context).use { it.copyTo(output) }
                    },
                    filename = filenameCreator.get()
                        .constructRandomFilename(
                            extension = imageGetter.getExtension(uri) ?: ""
                        )
                )
                shareUriImpl(
                    uri = newUri ?: return@onFailure,
                    type = type
                )
                onComplete()
            }
        }
    }

    private fun shareUriImpl(
        uri: String,
        type: MimeType.Single?
    ) {
        val mimeType = type ?: MimeTypeMap.getSingleton()
            .getMimeTypeFromExtension(
                imageGetter.getExtension(uri)
            )?.toMimeType() ?: MimeType.All

        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            val contentUri = uri.toUri()
            putExtra(Intent.EXTRA_STREAM, contentUri)
            clipData = ClipData.newUri(context.contentResolver, null, contentUri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            this.type = mimeType.entry
        }
        val shareIntent = Intent.createChooser(sendIntent, getString(R.string.share))
        shareIntent.addFlags(
            Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_GRANT_READ_URI_PERMISSION
        )
        context.startActivity(shareIntent)
    }

    override suspend fun shareUris(
        uris: List<String>
    ) = shareImageUris(uris.map { it.toUri() })

    private suspend fun shareImageUris(
        uris: List<Uri>
    ) = withContext(defaultDispatcher) {
        if (uris.isEmpty()) return@withContext
        if (uris.size == 1) {
            shareUriImpl(
                uri = uris.first().toString(),
                type = null
            )
            return@withContext
        }

        val sendIntent = Intent(Intent.ACTION_SEND_MULTIPLE).apply {
            putParcelableArrayListExtra(Intent.EXTRA_STREAM, ArrayList(uris))
            clipData = ClipData.newUri(context.contentResolver, null, uris.first()).apply {
                uris.drop(1).forEach { uri ->
                    addItem(ClipData.Item(uri))
                }
            }
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            val mimeTypes = uris.map { uri ->
                MimeTypeMap.getSingleton()
                    .getMimeTypeFromExtension(imageGetter.getExtension(uri.toString()))
                    ?: "*/*"
            }.distinct()
            val mimeType = mimeTypes.singleOrNull()
                ?: mimeTypes
                    .map { it.substringBefore('/') }
                    .distinct()
                    .singleOrNull()
                    ?.let { "$it/*" }
                ?: "*/*"

            type = mimeType.makeLog("shareImageUris")
        }
        val shareIntent = Intent.createChooser(sendIntent, getString(R.string.share))
        shareIntent.addFlags(
            Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_GRANT_READ_URI_PERMISSION
        )
        context.startActivity(shareIntent)
    }

    override suspend fun cacheByteArray(
        byteArray: ByteArray,
        filename: String
    ): String? = withContext(ioDispatcher) {
        cacheData(
            writeData = { it.writeBytes(byteArray) },
            filename = filename,
        )
    }

    override suspend fun shareByteArray(
        byteArray: ByteArray,
        filename: String,
        onComplete: () -> Unit
    ) = withContext(ioDispatcher) {
        shareData(
            writeData = { it.writeBytes(byteArray) },
            filename = filename,
            onComplete = {}
        )
        onComplete()
    }

    override suspend fun cacheData(
        filename: String,
        writeData: suspend (Writeable) -> Unit
    ): String? = withContext(ioDispatcher) {
        runSuspendCatching {
            cacheDataOrThrow(
                filename = filename,
                writeData = writeData
            )
        }.onFailure {
            it.makeLog("cacheData")
            failureNotifier.send(it)
        }.getOrNull()
    }

    override suspend fun cacheDataOrThrow(
        filename: String,
        writeData: suspend (Writeable) -> Unit
    ): String {
        var folder: File? = null
        try {
            return withContext(ioDispatcher) {
                val imagesFolder = if (filename.startsWith("temp.")) {
                    File(context.cacheDir, "temp")
                } else if (filename.startsWith(PDF)) {
                    File(context.cacheDir, "$PDF${Random.nextInt()}")
                } else {
                    File(context.cacheDir, "cache/${Random.nextInt()}")
                }

                if (imagesFolder.mkdirs() && !filename.startsWith("temp.")) folder = imagesFolder
                val file = File(imagesFolder, filename.removePrefix(PDF))
                FileWriteable(file).use {
                    writeData(it)
                }

                getUriForFile(file.absolutePath).also { uri ->
                    if (filename.startsWith(PDF)) {
                        appHistoryRepository.registerSuccessfulSave(
                            savedBytes = uri.toUri().fileSize() ?: 0,
                            savedFormat = "PDF"
                        )
                    }
                }
            }
        } catch (throwable: Throwable) {
            folder?.deleteRecursively()
            throw throwable
        }
    }

    override suspend fun getUriForFile(path: String): String = withContext(ioDispatcher) {
        FileProvider.getUriForFile(
            context,
            getString(R.string.file_provider),
            File(path)
        ).also { uri ->
            runCatching {
                context.grantUriPermission(
                    context.packageName,
                    uri,
                    Intent.FLAG_GRANT_WRITE_URI_PERMISSION or Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
        }.toString()
    }

    override suspend fun shareData(
        writeData: suspend (Writeable) -> Unit,
        filename: String,
        onComplete: () -> Unit
    ) = withContext(ioDispatcher) {
        cacheData(
            writeData = writeData,
            filename = filename
        )?.let {
            val mimeType = MimeTypeMap.getSingleton()
                .getMimeTypeFromExtension(
                    imageGetter.getExtension(it)
                )?.toMimeType() ?: MimeType.All

            shareUri(
                uri = it,
                type = mimeType,
                onComplete = {}
            )
        }

        onComplete()
    }

    override fun shareText(
        value: String,
        onComplete: () -> Unit
    ) {
        val sendIntent = Intent().apply {
            action = Intent.ACTION_SEND
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, value)
        }
        val shareIntent = Intent.createChooser(sendIntent, getString(R.string.share))
        shareIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(shareIntent)

        onComplete()
    }

}