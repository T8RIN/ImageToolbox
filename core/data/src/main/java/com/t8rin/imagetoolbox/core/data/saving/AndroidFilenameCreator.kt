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

package com.t8rin.imagetoolbox.core.data.saving

import android.content.ContentResolver
import android.content.Context
import android.net.Uri
import android.provider.MediaStore
import android.webkit.MimeTypeMap
import androidx.core.net.toUri
import androidx.documentfile.provider.DocumentFile
import com.t8rin.imagetoolbox.core.data.utils.computeFromByteArray
import com.t8rin.imagetoolbox.core.domain.coroutines.DispatchersHolder
import com.t8rin.imagetoolbox.core.domain.image.model.ImageScaleMode
import com.t8rin.imagetoolbox.core.domain.image.model.Preset
import com.t8rin.imagetoolbox.core.domain.image.model.title
import com.t8rin.imagetoolbox.core.domain.resource.ResourceManager
import com.t8rin.imagetoolbox.core.domain.saving.FilenameCreator
import com.t8rin.imagetoolbox.core.domain.saving.RandomStringGenerator
import com.t8rin.imagetoolbox.core.domain.saving.model.FilenamePattern
import com.t8rin.imagetoolbox.core.domain.saving.model.FilenamePattern.Companion.Date
import com.t8rin.imagetoolbox.core.domain.saving.model.FilenamePattern.Companion.DateUpper
import com.t8rin.imagetoolbox.core.domain.saving.model.FilenamePattern.Companion.Extension
import com.t8rin.imagetoolbox.core.domain.saving.model.FilenamePattern.Companion.ExtensionUpper
import com.t8rin.imagetoolbox.core.domain.saving.model.FilenamePattern.Companion.Height
import com.t8rin.imagetoolbox.core.domain.saving.model.FilenamePattern.Companion.OriginalName
import com.t8rin.imagetoolbox.core.domain.saving.model.FilenamePattern.Companion.OriginalNameUpper
import com.t8rin.imagetoolbox.core.domain.saving.model.FilenamePattern.Companion.ParentFolder
import com.t8rin.imagetoolbox.core.domain.saving.model.FilenamePattern.Companion.ParentFolderUpper
import com.t8rin.imagetoolbox.core.domain.saving.model.FilenamePattern.Companion.Prefix
import com.t8rin.imagetoolbox.core.domain.saving.model.FilenamePattern.Companion.PrefixUpper
import com.t8rin.imagetoolbox.core.domain.saving.model.FilenamePattern.Companion.PresetInfo
import com.t8rin.imagetoolbox.core.domain.saving.model.FilenamePattern.Companion.PresetInfoUpper
import com.t8rin.imagetoolbox.core.domain.saving.model.FilenamePattern.Companion.ScaleMode
import com.t8rin.imagetoolbox.core.domain.saving.model.FilenamePattern.Companion.ScaleModeUpper
import com.t8rin.imagetoolbox.core.domain.saving.model.FilenamePattern.Companion.Sequence
import com.t8rin.imagetoolbox.core.domain.saving.model.FilenamePattern.Companion.Suffix
import com.t8rin.imagetoolbox.core.domain.saving.model.FilenamePattern.Companion.SuffixUpper
import com.t8rin.imagetoolbox.core.domain.saving.model.FilenamePattern.Companion.Uuid
import com.t8rin.imagetoolbox.core.domain.saving.model.FilenamePattern.Companion.UuidUpper
import com.t8rin.imagetoolbox.core.domain.saving.model.FilenamePattern.Companion.Width
import com.t8rin.imagetoolbox.core.domain.saving.model.FilenamePattern.Companion.replace
import com.t8rin.imagetoolbox.core.domain.saving.model.FilenamePattern.Companion.replaceGeometry
import com.t8rin.imagetoolbox.core.domain.saving.model.FilenamePattern.Companion.replaceNameCases
import com.t8rin.imagetoolbox.core.domain.saving.model.ImageSaveTarget
import com.t8rin.imagetoolbox.core.domain.saving.model.RandomFilenamePattern
import com.t8rin.imagetoolbox.core.domain.utils.slice
import com.t8rin.imagetoolbox.core.domain.utils.timestamp
import com.t8rin.imagetoolbox.core.domain.utils.transliterate
import com.t8rin.imagetoolbox.core.settings.domain.SettingsManager
import com.t8rin.imagetoolbox.core.settings.domain.model.FilenameBehavior
import com.t8rin.imagetoolbox.core.utils.UriReplacements
import com.t8rin.imagetoolbox.core.utils.filename
import com.t8rin.imagetoolbox.core.utils.path
import com.t8rin.logger.makeLog
import dagger.hilt.android.qualifiers.ApplicationContext
import java.util.Date
import java.util.Locale
import javax.inject.Inject
import kotlin.uuid.Uuid as UUID

internal class AndroidFilenameCreator @Inject constructor(
    private val randomStringGenerator: RandomStringGenerator,
    @ApplicationContext private val context: Context,
    settingsManager: SettingsManager,
    dispatchersHolder: DispatchersHolder,
    resourceManager: ResourceManager
) : FilenameCreator,
    DispatchersHolder by dispatchersHolder,
    ResourceManager by resourceManager {

    private val _settingsState = settingsManager.settingsState
    private val settingsState get() = _settingsState.value

    override fun constructImageFilename(
        saveTarget: ImageSaveTarget,
        oneTimePrefix: String?,
        forceNotAddSizeInFilename: Boolean,
        pattern: String?
    ): String {
        val extension = saveTarget.extension

        return when (val behavior = settingsState.filenameBehavior) {
            is FilenameBehavior.Checksum -> "${behavior.hashingType.computeFromByteArray(saveTarget.data)}.$extension"
            is FilenameBehavior.Random -> "${randomStringGenerator.generate(32)}.$extension"
            is FilenameBehavior.Overwrite,
            is FilenameBehavior.None -> constructFilenameFromPattern(
                saveTarget = saveTarget,
                oneTimePrefix = oneTimePrefix,
                includeSize = settingsState.addSizeInFilename && !forceNotAddSizeInFilename,
                filenamePattern = (pattern ?: settingsState.filenamePattern).orEmpty()
            )
        }.makeLog("Filename")
    }

    private fun constructFilenameFromPattern(
        saveTarget: ImageSaveTarget,
        oneTimePrefix: String?,
        includeSize: Boolean,
        filenamePattern: String
    ): String {
        val extension = saveTarget.extension

        val originalUri = saveTarget.originalUri.toUri()
        val isOriginalEmpty = originalUri == Uri.EMPTY

        val size = saveTarget.imageInfo.takeIf { includeSize }
        val originalSize = size.takeUnless { isOriginalEmpty }

        val prefix = oneTimePrefix ?: settingsState.filenamePrefix
        val suffix = settingsState.filenameSuffix

        val originalName = if (settingsState.addOriginalFilename && !isOriginalEmpty) {
            originalUri.originalFilename()?.substringBeforeLast('.').orEmpty()
        } else ""

        val presetInfo =
            if (settingsState.addPresetInfoToFilename && saveTarget.presetInfo != null && saveTarget.presetInfo != Preset.None) {
                saveTarget.presetInfo?.asString().orEmpty()
            } else ""

        val scaleModeInfo =
            if (settingsState.addImageScaleModeInfoToFilename && saveTarget.imageInfo.imageScaleMode != ImageScaleMode.NotPresent) {
                getStringLocalized(
                    resId = saveTarget.imageInfo.imageScaleMode.title,
                    language = Locale.ENGLISH.language
                ).replace(" ", "-")
            } else ""

        val timestampString = if (settingsState.addTimestampToFilename) {
            if (settingsState.useFormattedFilenameTimestamp) {
                "${timestamp()}_${RandomFilenamePattern.Digits.generate()}"
            } else Date().time.toString()
        } else ""

        val sequenceNumber = if (settingsState.addSequenceNumber) {
            saveTarget.sequenceNumber?.toString().orEmpty()
        } else ""

        val pattern = filenamePattern.ifBlank {
            val useOriginal = if (saveTarget.sequenceNumber != null) {
                settingsState.addOriginalFilename
            } else {
                originalName.isNotEmpty() && !settingsState.addTimestampToFilename
            }
            if (useOriginal) FilenamePattern.ForOriginal else FilenamePattern.Default
        }
        var result = pattern

        runCatching {
            result = result.replace("""\\d\{(.*?)\}""".toRegex()) { match ->
                if (settingsState.addTimestampToFilename) {
                    timestamp(
                        format = match.groupValues[1]
                    )
                } else {
                    ""
                }
            }

            result = result.replace("""\\D\{(.*?)\}""".toRegex()) { match ->
                if (settingsState.addTimestampToFilename) {
                    timestamp(
                        format = match.groupValues[1]
                    ).uppercase()
                } else {
                    ""
                }
            }
        }.onFailure {
            it.makeLog("pattern date")
        }

        result = RandomFilenamePattern.replaceIn(result)

        runCatching {
            result = result.replace("""\\c\{([^}]*)\}""".toRegex()) { match ->
                if (!settingsState.addSequenceNumber) return@replace ""

                val params = match.groupValues[1].split(":")
                val start = if (params.size == 1) 1 else params[0].toIntOrNull() ?: 1
                val step = params.getOrNull(1)?.toIntOrNull() ?: 1
                val padding = params.getOrNull(2)?.toIntOrNull()
                    ?: if (params.size == 1) params[0].toIntOrNull() ?: 0 else 0

                val current = start + ((saveTarget.sequenceNumber ?: 1) - 1) * step
                current.toString().padStart(padding, '0')
            }
        }.onFailure {
            it.makeLog("pattern sequence")
        }

        result = result.replaceGeometry(size?.width, size?.height).replaceNameCases(originalName)

        runCatching {
            result = result.replace("""\\o\{(-?\d+)?:(-?\d+)?\}""".toRegex()) { match ->
                if (settingsState.addOriginalFilename && !isOriginalEmpty) {
                    val start = match.groupValues[1].toIntOrNull()
                    val end = match.groupValues[2].toIntOrNull()
                    originalName.slice(start, end)
                } else {
                    ""
                }
            }

            result = result.replace("""\\O\{(-?\d+)?:(-?\d+)?\}""".toRegex()) { match ->
                if (settingsState.addOriginalFilename && !isOriginalEmpty) {
                    val start = match.groupValues[1].toIntOrNull()
                    val end = match.groupValues[2].toIntOrNull()
                    originalName.uppercase().slice(start, end)
                } else {
                    ""
                }
            }

            result = result.replace("""\\o\{t\}""".toRegex()) {
                if (settingsState.addOriginalFilename && !isOriginalEmpty) {
                    originalName.transliterate()
                } else {
                    ""
                }
            }

            result = result.replace("""\\O\{t\}""".toRegex()) {
                if (settingsState.addOriginalFilename && !isOriginalEmpty) {
                    originalName.uppercase().transliterate()
                } else {
                    ""
                }
            }

            result = result.replace("""\\o\{s/(.*?)/(.*?)/\}""".toRegex()) { match ->
                if (settingsState.addOriginalFilename && !isOriginalEmpty) {
                    val old = match.groupValues[1]
                    val new = match.groupValues[2]
                    originalName.replace(old, new)
                } else {
                    ""
                }
            }

            result = result.replace("""\\O\{s/(.*?)/(.*?)/\}""".toRegex()) { match ->
                if (settingsState.addOriginalFilename && !isOriginalEmpty) {
                    val old = match.groupValues[1]
                    val new = match.groupValues[2]
                    originalName.uppercase().replace(old, new)
                } else {
                    ""
                }
            }
        }.onFailure {
            it.makeLog("pattern original slice")
        }

        if (originalName.isEmpty()) {
            result = result.replace(OriginalName, "", ignoreCase = true)
        }

        val parentFolder = if (isOriginalEmpty) ""
        else originalUri.path()?.let { path ->
            if ('/' in path) {
                path.substringBeforeLast('/').substringAfterLast('/')
            } else ""
        }.orEmpty()

        return result
            .replace(Width, originalSize?.width?.toString().orEmpty())
            .replace(Height, originalSize?.height?.toString().orEmpty())
            .replace(Prefix, prefix)
            .replace(Suffix, suffix)
            .replace(Sequence, sequenceNumber)
            .replace(PresetInfo, presetInfo)
            .replace(ScaleMode, scaleModeInfo)
            .replace(Extension, extension)
            .replace(Date, timestampString)
            .replace(ParentFolder, parentFolder)
            .replace(Uuid, UUID.random().toString())
            .replace(PrefixUpper, prefix.uppercase())
            .replace(SuffixUpper, suffix.uppercase())
            .replace(PresetInfoUpper, presetInfo.uppercase())
            .replace(ScaleModeUpper, scaleModeInfo.uppercase())
            .replace(ExtensionUpper, extension.uppercase())
            .replace(DateUpper, timestampString.uppercase())
            .replace(ParentFolderUpper, parentFolder.uppercase())
            .replace(UuidUpper, UUID.random().toString().uppercase())
            .clean()
            .replace(OriginalName, originalName)
            .replace(OriginalNameUpper, originalName.uppercase())
            .let { filename ->
                val filenameExtension = filename.substringAfterLast('.', "")
                val extensionInPattern = Extension.value in pattern ||
                        ExtensionUpper.value in pattern || pattern.endsWith(".$filenameExtension")
                val hasExtension = extensionInPattern && filenameExtension.isNotEmpty() &&
                        (filenameExtension.equals(extension, ignoreCase = true) ||
                                MimeTypeMap.getSingleton().getMimeTypeFromExtension(
                                    filenameExtension.lowercase()
                                ) == saveTarget.mimeType.entry)
                val name =
                    if (hasExtension) filename.substringBeforeLast('.') else filename.trimEnd('.')

                when {
                    name.isBlank() -> "image${RandomFilenamePattern.Digits.generate()}.$extension"
                    hasExtension -> filename
                    else -> "$name.$extension"
                }
            }
    }

    private fun Uri.originalFilename(): String? {
        val name = filename(context)
        if (scheme != ContentResolver.SCHEME_CONTENT || authority == MediaStore.AUTHORITY) return name

        // Digits in a shared filename can match another image's MediaStore ID.
        val pathName = lastPathSegment?.substringAfterLast('/') ?: return name
        if (pathName == name || '.' !in pathName) return name

        return DocumentFile.fromSingleUri(context, UriReplacements.resolve(this))?.name
            ?.takeIf { it == pathName } ?: name
    }

    private fun String.clean(): String = this
        .replace("[]", "")
        .replace("{}", "")
        .replace("()x()", "")
        .replace("()", "")
        .replace("___", "_")
        .replace("__", "_")
        .replace("_.", ".")
        .removePrefix("_")
        .removeSuffix("_")

    override fun constructRandomFilename(
        extension: String,
        length: Int
    ): String = "${randomStringGenerator.generate(length)}.${extension}"

    override fun getFilename(uri: String): String = uri.toUri().filename(context) ?: ""

}