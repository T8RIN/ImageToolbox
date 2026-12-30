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

package com.t8rin.imagetoolbox.feature.root.presentation

import android.content.Intent
import android.net.Uri
import android.provider.MediaStore
import com.t8rin.imagetoolbox.collage_maker.presentation.CollageMakerScreen
import com.t8rin.imagetoolbox.core.domain.BACKUP_FILE_EXT
import com.t8rin.imagetoolbox.core.domain.LEGACY_CAMERA_ACTION_REVIEW
import com.t8rin.imagetoolbox.core.domain.TEMPLATE_EXT
import com.t8rin.imagetoolbox.core.domain.THEME_FILE_EXT
import com.t8rin.imagetoolbox.core.domain.model.ExtraDataType
import com.t8rin.imagetoolbox.core.resources.Icons
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.core.resources.icons.Error
import com.t8rin.imagetoolbox.core.ui.utils.helper.AppToastHost
import com.t8rin.imagetoolbox.core.ui.utils.helper.ContextUtils.getScreenExtra
import com.t8rin.imagetoolbox.core.ui.utils.helper.ContextUtils.getScreenOpeningShortcut
import com.t8rin.imagetoolbox.core.ui.utils.helper.IntentUtils.parcelable
import com.t8rin.imagetoolbox.core.ui.utils.helper.IntentUtils.parcelableArrayList
import com.t8rin.imagetoolbox.core.ui.utils.helper.clipList
import com.t8rin.imagetoolbox.core.ui.utils.navigation.Screen
import com.t8rin.imagetoolbox.core.utils.appContext
import com.t8rin.imagetoolbox.core.utils.extraImageExtension
import com.t8rin.imagetoolbox.core.utils.filename
import com.t8rin.imagetoolbox.feature.archive_tools.presentation.ArchiveToolsScreen
import com.t8rin.imagetoolbox.feature.image_preview.presentation.ImagePreviewScreen
import com.t8rin.imagetoolbox.feature.markup_layers.presentation.MarkupLayersScreen
import com.t8rin.imagetoolbox.feature.palette_tools.presentation.PaletteToolsScreen
import com.t8rin.imagetoolbox.feature.pdf_tools.presentation.PdfToolsScreen
import com.t8rin.imagetoolbox.feature.pick_color.presentation.PickColorFromImageScreen
import com.t8rin.imagetoolbox.feature.theme_editor.presentation.ThemeEditorScreen
import com.t8rin.logger.makeLog

fun Intent?.handleDeeplinks(
    onStart: () -> Unit,
    onColdStart: () -> Unit,
    onNavigate: (Screen) -> Unit,
    onGetUris: (List<Uri>) -> Unit,
    onHasExtraDataType: (ExtraDataType) -> Unit,
    isHasUris: Boolean,
    onWantGithubReview: () -> Unit,
    isOpenEditInsteadOfPreview: Boolean,
) {
    val intent = this ?: return

    intent.makeLog("handleDeeplinks")

    onStart()

    val type = intent.type ?: runCatching {
        intent.resolveType(appContext)
    }.getOrNull()

    type.makeLog("handleDeeplinks")

    if (type != null && !isHasUris) onColdStart()

    val action = intent.action

    if (action == Intent.ACTION_BUG_REPORT) {
        onWantGithubReview()
        return
    }

    if (intent.getScreenOpeningShortcut(onNavigate)) return

    val data = intent.data
    val clipData = intent.clipData

    runCatching {
        fun String?.isEndsWith(ext: String): Boolean = this?.lowercase().orEmpty().endsWith(ext)

        fun Uri?.isMarkupProject(): Boolean = this?.toString().isEndsWith(".itp") ||
                this?.filename().isEndsWith(".itp")

        fun Uri?.isTemplate(): Boolean = this?.toString().isEndsWith(TEMPLATE_EXT) ||
                this?.filename().isEndsWith(TEMPLATE_EXT)

        fun Uri?.isCollageProject(): Boolean = this?.toString().isEndsWith(".itc") ||
                this?.filename().isEndsWith(".itc")

        fun Uri?.isTheme(): Boolean = this?.toString().isEndsWith(".$THEME_FILE_EXT") ||
                this?.filename().isEndsWith(".$THEME_FILE_EXT")

        fun Uri.isExtraImage(): Boolean = toString().extraImageExtension() != null ||
                filename()?.extraImageExtension() != null

        fun isImage() = type?.startsWith("image/") == true || data?.isExtraImage() == true ||
                clipData?.clipList(canMoveToCache = false)?.any { it.isExtraImage() } == true

        when {
            data.isCollageProject() -> onNavigate(CollageMakerScreen(projectUri = data))

            data.isTemplate() -> onHasExtraDataType(ExtraDataType.Template(data.toString()))

            data.isMarkupProject() -> onNavigate(MarkupLayersScreen(data))

            data.isTheme() -> onNavigate(ThemeEditorScreen(data.toString()))

            type?.startsWith("video/") == true -> {
                val streams = when (action) {
                    Intent.ACTION_SEND_MULTIPLE -> intent.parcelableArrayList<Uri>(Intent.EXTRA_STREAM)
                    Intent.ACTION_SEND -> listOfNotNull(intent.parcelable<Uri>(Intent.EXTRA_STREAM))
                    else -> null
                }
                val uris = streams.orEmpty()
                    .ifEmpty { clipData?.clipList(canMoveToCache = false).orEmpty() }
                    .ifEmpty { listOfNotNull(data) }

                if (uris.isNotEmpty()) {
                    onHasExtraDataType(ExtraDataType.Video)
                    onGetUris(uris)
                }
            }

            isImage() -> {
                when (action) {
                    Intent.ACTION_VIEW,
                    LEGACY_CAMERA_ACTION_REVIEW,
                    MediaStore.ACTION_REVIEW,
                    MediaStore.ACTION_REVIEW_SECURE -> {
                        val uris =
                            clipData?.clipList() ?: data?.let { listOf(it) } ?: return@runCatching

                        if (isOpenEditInsteadOfPreview) {
                            onGetUris(uris)
                        } else {
                            onNavigate(ImagePreviewScreen(uris))
                        }
                    }

                    Intent.ACTION_SEND -> {
                        intent.parcelable<Uri>(Intent.EXTRA_STREAM)?.let {
                            when (intent.getScreenExtra()) {
                                is PickColorFromImageScreen -> onNavigate(
                                    PickColorFromImageScreen(
                                        it
                                    )
                                )

                                is PaletteToolsScreen -> onNavigate(PaletteToolsScreen(it))
                                else -> {
                                    if (type?.contains("gif") == true) {
                                        onHasExtraDataType(ExtraDataType.Gif)
                                    }
                                    onGetUris(listOf(it))
                                }
                            }
                        }
                    }

                    Intent.ACTION_SEND_MULTIPLE -> {
                        intent.parcelableArrayList<Uri>(Intent.EXTRA_STREAM)?.let {
                            if (type?.contains("gif") == true) {
                                onHasExtraDataType(ExtraDataType.Gif)
                            }
                            onGetUris(it)
                        }
                    }

                    Intent.ACTION_EDIT,
                    Intent.ACTION_INSERT,
                    Intent.ACTION_INSERT_OR_EDIT -> {
                        val uris =
                            clipData?.clipList() ?: data?.let { listOf(it) } ?: return@runCatching
                        if (type?.contains("gif") == true) {
                            onHasExtraDataType(ExtraDataType.Gif)
                        }
                        onGetUris(uris)
                    }

                    else -> {
                        data?.let {
                            if (type?.contains("gif") == true) {
                                onHasExtraDataType(ExtraDataType.Gif)
                            }
                            onGetUris(listOf(it))
                        }
                    }
                }
            }

            type != null -> {
                val text = intent.getStringExtra(Intent.EXTRA_TEXT)

                if (text != null) {
                    onHasExtraDataType(ExtraDataType.Text(text))
                    onGetUris(listOf())
                } else {
                    val isPdf = type.contains("pdf")
                    val isAudio = type.startsWith("audio/")

                    when (action) {
                        Intent.ACTION_SEND_MULTIPLE -> {
                            intent.parcelableArrayList<Uri>(Intent.EXTRA_STREAM)?.let {
                                when {
                                    isAudio -> {
                                        onHasExtraDataType(ExtraDataType.Audio)
                                        onGetUris(it)
                                    }

                                    isPdf -> {
                                        onHasExtraDataType(ExtraDataType.Pdf)
                                        onGetUris(it)
                                    }

                                    else -> onNavigate(ArchiveToolsScreen(it))
                                }
                            }
                        }

                        Intent.ACTION_SEND -> {
                            intent.parcelable<Uri>(Intent.EXTRA_STREAM)?.let {
                                if (it.isCollageProject()) {
                                    onNavigate(CollageMakerScreen(projectUri = it))
                                    return
                                }

                                if (it.isMarkupProject()) {
                                    onNavigate(MarkupLayersScreen(it))
                                    return
                                }

                                if (it.isTemplate()) {
                                    onHasExtraDataType(ExtraDataType.Template(it.toString()))
                                    return
                                }

                                if (it.isTheme()) {
                                    onNavigate(ThemeEditorScreen(importUri = it.toString()))
                                    return
                                }

                                if (it.toString().contains(BACKUP_FILE_EXT, true)) {
                                    onHasExtraDataType(ExtraDataType.Backup(it.toString()))
                                    return
                                }
                                when {
                                    isAudio -> onHasExtraDataType(ExtraDataType.Audio)
                                    isPdf -> onHasExtraDataType(ExtraDataType.Pdf)
                                    else -> onHasExtraDataType(ExtraDataType.File)
                                }

                                onGetUris(listOf(it))
                            }
                        }

                        Intent.ACTION_VIEW,
                        LEGACY_CAMERA_ACTION_REVIEW,
                        MediaStore.ACTION_REVIEW,
                        MediaStore.ACTION_REVIEW_SECURE -> {
                            val uris =
                                clipData?.clipList() ?: data?.let { listOf(it) }
                                ?: listOfNotNull(intent.parcelable<Uri>(Intent.EXTRA_STREAM))

                            if (uris.size == 1) {
                                val uri = uris.first()

                                if (uri.isCollageProject()) {
                                    onNavigate(CollageMakerScreen(projectUri = uri))
                                    return
                                }

                                if (uri.isMarkupProject()) {
                                    onNavigate(MarkupLayersScreen(uri))
                                    return
                                }

                                if (uri.isTemplate()) {
                                    onHasExtraDataType(ExtraDataType.Template(uri.toString()))
                                    return
                                }

                                if (action == Intent.ACTION_VIEW && uri.isTheme()) {
                                    onNavigate(ThemeEditorScreen(importUri = uri.toString()))
                                    return
                                }

                                if (uri.toString().contains(BACKUP_FILE_EXT, true)) {
                                    onHasExtraDataType(ExtraDataType.Backup(uri.toString()))
                                    return
                                }

                                when {
                                    isPdf -> {
                                        onNavigate(PdfToolsScreen.Preview(uri))
                                        return
                                    }

                                    isAudio -> {
                                        onHasExtraDataType(ExtraDataType.Audio)
                                    }

                                    else -> {
                                        onHasExtraDataType(ExtraDataType.File)
                                    }
                                }

                                onGetUris(uris)
                            } else if (uris.isNotEmpty()) {
                                when {
                                    isPdf -> {
                                        onHasExtraDataType(ExtraDataType.Pdf)
                                        onGetUris(uris)
                                    }

                                    isAudio -> {
                                        onHasExtraDataType(ExtraDataType.Audio)
                                        onGetUris(uris)
                                    }

                                    else -> {
                                        onNavigate(ArchiveToolsScreen(uris))
                                    }
                                }
                            } else {
                                Unit
                            }
                        }

                        else -> null
                    } ?: AppToastHost.showToast(
                        message = appContext.getString(R.string.unsupported_type, type),
                        icon = Icons.Outlined.Error
                    )
                }
            }

            else -> Unit
        }
    }.getOrNull() ?: AppToastHost.showToast(
        message = appContext.getString(R.string.something_went_wrong),
        icon = Icons.Outlined.Error
    )
}