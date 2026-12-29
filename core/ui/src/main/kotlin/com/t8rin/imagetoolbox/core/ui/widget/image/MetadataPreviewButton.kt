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

package com.t8rin.imagetoolbox.core.ui.widget.image

import android.net.Uri
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.t8rin.imagetoolbox.core.domain.image.Metadata
import com.t8rin.imagetoolbox.core.domain.image.model.MetadataTag
import com.t8rin.imagetoolbox.core.domain.image.toMap
import com.t8rin.imagetoolbox.core.domain.model.IntegerSize
import com.t8rin.imagetoolbox.core.domain.utils.humanFileSize
import com.t8rin.imagetoolbox.core.domain.utils.roundTo
import com.t8rin.imagetoolbox.core.domain.utils.timestamp
import com.t8rin.imagetoolbox.core.resources.Icons
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.core.resources.icons.ContentCopy
import com.t8rin.imagetoolbox.core.resources.icons.DataObject
import com.t8rin.imagetoolbox.core.resources.icons.Delete
import com.t8rin.imagetoolbox.core.resources.icons.EditCalendar
import com.t8rin.imagetoolbox.core.resources.icons.Event
import com.t8rin.imagetoolbox.core.resources.icons.Exif
import com.t8rin.imagetoolbox.core.resources.icons.File
import com.t8rin.imagetoolbox.core.resources.icons.FolderOpen
import com.t8rin.imagetoolbox.core.resources.icons.HdrOn
import com.t8rin.imagetoolbox.core.resources.icons.ImageResize
import com.t8rin.imagetoolbox.core.resources.icons.Info
import com.t8rin.imagetoolbox.core.resources.icons.Palette
import com.t8rin.imagetoolbox.core.resources.icons.Restore
import com.t8rin.imagetoolbox.core.resources.icons.Share
import com.t8rin.imagetoolbox.core.resources.icons.Star
import com.t8rin.imagetoolbox.core.resources.icons.Straighten
import com.t8rin.imagetoolbox.core.resources.icons.TextSearch
import com.t8rin.imagetoolbox.core.ui.theme.Yellow
import com.t8rin.imagetoolbox.core.ui.theme.errorContainerFixed
import com.t8rin.imagetoolbox.core.ui.theme.onErrorContainerFixed
import com.t8rin.imagetoolbox.core.ui.theme.onPrimaryContainerFixed
import com.t8rin.imagetoolbox.core.ui.theme.onSecondaryContainerFixed
import com.t8rin.imagetoolbox.core.ui.theme.onTertiaryContainerFixed
import com.t8rin.imagetoolbox.core.ui.theme.primaryContainerFixed
import com.t8rin.imagetoolbox.core.ui.theme.rememberCustomColorScheme
import com.t8rin.imagetoolbox.core.ui.theme.secondaryContainerFixed
import com.t8rin.imagetoolbox.core.ui.theme.tertiaryContainerFixed
import com.t8rin.imagetoolbox.core.ui.utils.helper.Clipboard
import com.t8rin.imagetoolbox.core.ui.utils.helper.ImageUtils.localizedName
import com.t8rin.imagetoolbox.core.ui.utils.provider.ImageColorInfo
import com.t8rin.imagetoolbox.core.ui.utils.provider.PhotoMimeTypes
import com.t8rin.imagetoolbox.core.ui.utils.provider.ProvideContainerDefaults
import com.t8rin.imagetoolbox.core.ui.utils.provider.rememberImageMetadataAsState
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.EnhancedButton
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.EnhancedIconButton
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.EnhancedModalBottomSheet
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.enhancedFlingBehavior
import com.t8rin.imagetoolbox.core.ui.widget.modifier.ShapeDefaults
import com.t8rin.imagetoolbox.core.ui.widget.modifier.container
import com.t8rin.imagetoolbox.core.ui.widget.other.ExpandableItem
import com.t8rin.imagetoolbox.core.ui.widget.preferences.PreferenceItem
import com.t8rin.imagetoolbox.core.ui.widget.preferences.PreferenceItemDefaults
import com.t8rin.imagetoolbox.core.ui.widget.text.TitleItem
import com.t8rin.imagetoolbox.core.utils.dateAdded
import com.t8rin.imagetoolbox.core.utils.fileSize
import com.t8rin.imagetoolbox.core.utils.filename
import com.t8rin.imagetoolbox.core.utils.getString
import com.t8rin.imagetoolbox.core.utils.imageSize
import com.t8rin.imagetoolbox.core.utils.lastModified
import com.t8rin.imagetoolbox.core.utils.mimeType
import com.t8rin.imagetoolbox.core.utils.path
import java.util.Locale

@Composable
fun MetadataPreviewButton(
    uri: Uri?,
    onShare: (Uri) -> Unit,
    dateModified: (Uri) -> Long? = { it.lastModified() },
    dateAdded: (Uri) -> Long? = { it.dateAdded() },
    path: (Uri) -> String? = { it.path() },
    name: (Uri) -> String? = { it.filename() },
    fileSize: (Uri) -> String? = { it.fileSize()?.let(::humanFileSize) },
    imageSize: (Uri) -> IntegerSize? = { it.imageSize() },
    mimeType: (Uri) -> String? = { it.mimeType() },
    isFavorite: Boolean = false,
    isTrashed: Boolean = false,
    onFavoriteChange: ((Uri, Boolean) -> Unit)? = null,
    onTrash: ((Uri) -> Unit)? = null,
    onDelete: ((Uri) -> Unit)? = null,
    loadRecognizedText: (suspend () -> String?)? = null,
    colorInfo: ImageColorInfo? = null
) {
    AnimatedContent(
        targetState = uri,
        contentKey = { it == null }
    ) { uri ->
        if (uri == null) return@AnimatedContent

        var showExif by rememberSaveable(uri) {
            mutableStateOf(false)
        }
        val fileInfo by remember(
            uri,
            dateModified,
            dateAdded,
            path,
            name,
            fileSize,
            imageSize,
            mimeType
        ) {
            derivedStateOf {
                UriInfo(
                    dateModified = dateModified(uri),
                    dateAdded = dateAdded(uri),
                    path = path(uri),
                    name = name(uri),
                    fileSize = fileSize(uri),
                    imageSize = imageSize(uri),
                    mimeType = mimeType(uri)
                )
            }
        }
        val isVideo = fileInfo.mimeType?.startsWith("video/") == true
        val title = stringResource(if (isVideo) R.string.metadata else R.string.image_info)
        val metadata = if (!isVideo && (showExif || fileInfo.data.isEmpty())) {
            rememberImageMetadataAsState(uri).value
        } else null
        val tagMap = remember(metadata) {
            metadata?.toMap().orEmpty().toList()
                .filter { it.second.isNotBlank() }
        }
        val info = remember(fileInfo, metadata) {
            metadata?.imageSize?.let { fileInfo.copy(imageSize = it) } ?: fileInfo
        }
        val hasInfo = tagMap.isNotEmpty() || info.data.isNotEmpty()

        Row(
            modifier = Modifier.height(32.dp),
            horizontalArrangement = Arrangement.spacedBy(2.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box {
                EnhancedButton(
                    onClick = { showExif = true },
                    modifier = Modifier.height(32.dp),
                    shape = if (hasInfo || !isTrashed) ShapeDefaults.smallStart else ShapeDefaults.small,
                    containerColor = MaterialTheme.colorScheme.primaryContainerFixed,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainerFixed,
                    contentPadding = PaddingValues(horizontal = 10.dp)
                ) {
                    Text(
                        text = info.fileSize?.takeIf { it.isNotBlank() } ?: "? kB",
                        style = MaterialTheme.typography.labelMedium,
                        fontSize = 13.sp
                    )
                }

                if (!hasInfo) {
                    Spacer(
                        Modifier
                            .matchParentSize()
                            .pointerInput(Unit) { detectTapGestures { } }
                    )
                }
            }
            if (hasInfo) {
                EnhancedIconButton(
                    onClick = { showExif = true },
                    modifier = Modifier.size(32.dp),
                    shape = if (isTrashed) ShapeDefaults.smallEnd else ShapeDefaults.center,
                    forceMinimumInteractiveComponentSize = false,
                    containerColor = MaterialTheme.colorScheme.secondaryContainerFixed,
                    contentColor = MaterialTheme.colorScheme.onSecondaryContainerFixed
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Info,
                        contentDescription = title,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
            if (!isTrashed) EnhancedIconButton(
                onClick = { onShare(uri) },
                modifier = Modifier.size(32.dp),
                shape = ShapeDefaults.smallEnd,
                forceMinimumInteractiveComponentSize = false,
                containerColor = MaterialTheme.colorScheme.tertiaryContainerFixed,
                contentColor = MaterialTheme.colorScheme.onTertiaryContainerFixed
            ) {
                Icon(
                    imageVector = Icons.Outlined.Share,
                    contentDescription = stringResource(R.string.share),
                    modifier = Modifier.size(20.dp)
                )
            }
            if (onFavoriteChange != null || onTrash != null || onDelete != null) {
                Spacer(Modifier.width(1.dp))
                if (onFavoriteChange != null) {
                    val favoriteColors = rememberCustomColorScheme(Yellow)
                    EnhancedIconButton(
                        onClick = { onFavoriteChange(uri, !isFavorite) },
                        modifier = Modifier.size(32.dp),
                        shape = if (onTrash != null) ShapeDefaults.smallStart else ShapeDefaults.small,
                        forceMinimumInteractiveComponentSize = false,
                        containerColor = favoriteColors.primaryContainerFixed,
                        contentColor = favoriteColors.onPrimaryContainerFixed
                    ) {
                        Icon(
                            imageVector = if (isFavorite) Icons.Rounded.Star else Icons.Outlined.Star,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                if (onTrash != null) {
                    EnhancedIconButton(
                        onClick = { onTrash(uri) },
                        modifier = Modifier.size(32.dp),
                        shape = when {
                            onFavoriteChange != null -> ShapeDefaults.smallEnd
                            onDelete != null -> ShapeDefaults.smallStart
                            else -> ShapeDefaults.small
                        },
                        forceMinimumInteractiveComponentSize = false,
                        containerColor = if (isTrashed) MaterialTheme.colorScheme.tertiaryContainerFixed
                        else MaterialTheme.colorScheme.errorContainerFixed,
                        contentColor = if (isTrashed) MaterialTheme.colorScheme.onTertiaryContainerFixed
                        else MaterialTheme.colorScheme.onErrorContainerFixed
                    ) {
                        Icon(
                            imageVector = if (isTrashed) Icons.Rounded.Restore else Icons.Outlined.Delete,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                if (onDelete != null) {
                    EnhancedIconButton(
                        onClick = { onDelete(uri) },
                        modifier = Modifier.size(32.dp),
                        shape = if (onTrash != null) ShapeDefaults.smallEnd else ShapeDefaults.small,
                        forceMinimumInteractiveComponentSize = false,
                        containerColor = MaterialTheme.colorScheme.errorContainerFixed,
                        contentColor = MaterialTheme.colorScheme.onErrorContainerFixed
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Delete,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }
        if (hasInfo) {
            EnhancedModalBottomSheet(
                visible = showExif,
                onDismiss = { showExif = false },
                title = {
                    TitleItem(
                        text = title,
                        icon = Icons.Rounded.Info
                    )
                },
                confirmButton = {
                    EnhancedButton(
                        onClick = { showExif = false }
                    ) {
                        Text(text = stringResource(R.string.close))
                    }
                },
            ) {
                val photoColorInfo = colorInfo?.takeIf { info.mimeType in PhotoMimeTypes }
                val gainmap = photoColorInfo?.gainmap
                val gainmapDetails = remember(gainmap, LocalConfiguration.current) {
                    gainmap?.let { gainmapInfo ->
                        val maxGain = gainmapInfo.maxGain.roundTo(2)
                        val fullHdrRatio = gainmapInfo.fullHdrRatio.roundTo(2)
                        val gamma = gainmapInfo.gamma.map { it.roundTo(2) }
                        val gammaValue = if (gamma.distinct().size == 1) {
                            gamma.first().toString()
                        } else {
                            "RGB ${gamma.joinToString(" / ")}"
                        }

                        listOfNotNull(
                            getString(R.string.hdr_gain_map_max_gain, maxGain),
                            if (maxGain != fullHdrRatio) {
                                getString(R.string.hdr_gain_map_full_hdr, fullHdrRatio)
                            } else null,
                            "${getString(R.string.tag_gamma)} $gammaValue"
                        ).joinToString(" · ")
                    }
                }
                val details = remember(info.data, photoColorInfo, gainmapDetails) {
                    info.data + listOfNotNull(
                        photoColorInfo?.colorSpace?.let {
                            Triple(
                                first = R.string.tag_color_space,
                                second = it,
                                third = Icons.Outlined.Palette
                            )
                        },
                        gainmapDetails?.let {
                            Triple(
                                first = R.string.hdr_gain_map,
                                second = it,
                                third = Icons.Outlined.HdrOn
                            )
                        }
                    )
                }
                val recognizedText = loadRecognizedText?.let { load ->
                    key(uri, load) {
                        produceState<String?>(null) { value = load() }.value
                    }
                }
                val hasExif = tagMap.isNotEmpty()
                val fieldCount = details.size + if (hasExif) 1 else 0

                LazyColumn(
                    contentPadding = PaddingValues(12.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    flingBehavior = enhancedFlingBehavior()
                ) {
                    if (recognizedText != null) {
                        item(key = R.string.image_ocr_text) {
                            RecognizedTextField(recognizedText)
                        }
                    }

                    itemsIndexed(
                        details,
                        key = { _, [name] -> name }) { index, [name, value, icon] ->
                        ValueField(
                            modifier = Modifier.animateItem(),
                            title = stringResource(name),
                            value = value,
                            icon = icon,
                            shape = ShapeDefaults.byIndex(
                                index = index,
                                size = fieldCount
                            )
                        )
                    }

                    if (hasExif) {
                        item(key = R.string.metadata) {
                            ExpandableItem(
                                modifier = Modifier.animateItem(),
                                initialState = true,
                                visibleContent = {
                                    TitleItem(
                                        icon = Icons.Outlined.Exif,
                                        text = stringResource(R.string.metadata),
                                        iconEndPadding = 14.dp,
                                        modifier = Modifier.padding(10.dp)
                                    )
                                },
                                expandableContent = {
                                    ProvideContainerDefaults(
                                        color = MaterialTheme.colorScheme.surfaceContainerLow
                                    ) {
                                        Column(
                                            verticalArrangement = Arrangement.spacedBy(4.dp),
                                            modifier = Modifier.padding(horizontal = 8.dp)
                                        ) {
                                            tagMap.forEachIndexed { index, [tag, value] ->
                                                ValueField(
                                                    title = tag.localizedName,
                                                    value = value,
                                                    icon = null,
                                                    shape = ShapeDefaults.byIndex(
                                                        index = index,
                                                        size = tagMap.size,
                                                        roundedCorner = 12.dp
                                                    )
                                                )
                                            }
                                        }
                                    }
                                },
                                shape = ShapeDefaults.bottom
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RecognizedTextField(text: String) {
    ExpandableItem(
        visibleContent = {
            TitleItem(
                icon = Icons.Outlined.TextSearch,
                text = stringResource(R.string.image_ocr_text),
                iconEndPadding = 14.dp,
                modifier = Modifier.padding(10.dp)
            )
        },
        expandableContent = {
            Row(
                modifier = Modifier
                    .padding(horizontal = 8.dp)
                    .fillMaxWidth()
                    .container(
                        shape = ShapeDefaults.small,
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        resultPadding = 12.dp
                    ),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                SelectionContainer(modifier = Modifier.weight(1f)) {
                    Text(
                        text = text,
                        modifier = Modifier.fillMaxWidth(),
                        textAlign = TextAlign.Start,
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
                EnhancedIconButton(onClick = { Clipboard.copy(text) }) {
                    Icon(
                        imageVector = Icons.Rounded.ContentCopy,
                        contentDescription = null
                    )
                }
            }
        }
    )
}

@Composable
private fun ValueField(
    title: String,
    value: String,
    icon: ImageVector?,
    shape: Shape,
    modifier: Modifier = Modifier
) {
    PreferenceItem(
        title = title,
        subtitle = value,
        startIcon = icon,
        shape = shape,
        subtitleFontStyle = PreferenceItemDefaults.SubtitleFontStyleMedium,
        onClick = { Clipboard.copy(value) },
        modifier = modifier.fillMaxWidth()
    )
}

private data class UriInfo(
    val dateModified: Long?,
    val dateAdded: Long?,
    val path: String?,
    val name: String?,
    val fileSize: String?,
    val imageSize: IntegerSize?,
    val mimeType: String?
) {
    val data: List<Triple<Int, String, ImageVector>> = buildList {
        name?.takeIf { it.isNotBlank() }?.let {
            add(
                Triple(
                    first = R.string.filename,
                    second = it,
                    third = Icons.Outlined.File
                )
            )
        }

        fileSize?.takeIf { it.isNotBlank() }?.let {
            add(
                Triple(
                    first = R.string.file_size,
                    second = it,
                    third = Icons.Outlined.Straighten
                )
            )
        }

        imageSize?.formatResolution()?.let {
            add(
                Triple(
                    first = R.string.resolution,
                    second = it,
                    third = Icons.Outlined.ImageResize
                )
            )
        }

        val dateAddedFormatted = dateAdded?.takeIf { it > 0 }?.let {
            timestamp(
                format = "d MMMM, yyyy • HH:mm",
                date = it
            )
        }

        val dateModifiedFormatted = dateModified?.takeIf { it > 0 }?.let {
            timestamp(
                format = "d MMMM, yyyy • HH:mm",
                date = it
            )
        }

        if (dateModifiedFormatted != dateAddedFormatted) {
            dateModifiedFormatted?.let {
                add(
                    Triple(
                        first = R.string.sort_by_date_modified,
                        second = it,
                        third = Icons.Outlined.EditCalendar
                    )
                )
            }
        }

        dateAddedFormatted?.let {
            add(
                Triple(
                    first = R.string.sort_by_date_added,
                    second = it,
                    third = Icons.Outlined.Event
                )
            )
        }

        path?.takeIf { it.isNotBlank() }
            ?.removeSuffix("/$name")
            ?.removeSuffix("/${name?.substringBeforeLast('.')}")
            ?.let {
                add(
                    Triple(
                        first = R.string.path,
                        second = it,
                        third = Icons.Outlined.FolderOpen
                    )
                )
            }

        mimeType?.takeIf { it.isNotBlank() }?.let {
            add(
                Triple(
                    first = R.string.mime_type,
                    second = it,
                    third = Icons.Outlined.DataObject
                )
            )
        }
    }
}

private val Metadata.imageSize: IntegerSize?
    get() {
        val width = getAttribute(MetadataTag.PixelXDimension)?.toIntOrNull()
        val height = getAttribute(MetadataTag.PixelYDimension)?.toIntOrNull()
        return IntegerSize(width ?: 0, height ?: 0).takeIf { it.width > 0 && it.height > 0 }
    }

private fun IntegerSize.formatResolution(): String? = takeIf {
    it.width > 0 && it.height > 0
}?.run {
    val megapixels = width.toLong() * height / 1_000_000f
    "$width × $height • ${String.format(Locale.US, "%.1f", megapixels)} MP"
}?.let {
    if ("0.0" !in it) it else it.substringBeforeLast("•").trim()
}