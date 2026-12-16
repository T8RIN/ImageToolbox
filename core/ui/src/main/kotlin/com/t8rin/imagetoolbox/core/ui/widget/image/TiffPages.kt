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

import android.graphics.Bitmap
import android.net.Uri
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.EaseInOut
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.PagerState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.asImage
import coil3.request.SuccessResult
import coil3.request.crossfade
import coil3.toBitmap
import com.t8rin.imagetoolbox.core.ui.utils.animation.FastInvokeEasing
import com.t8rin.imagetoolbox.core.ui.utils.animation.animate
import com.t8rin.imagetoolbox.core.ui.widget.modifier.AutoCornersShape
import com.t8rin.imagetoolbox.core.ui.widget.modifier.ShapeDefaults
import com.t8rin.imagetoolbox.core.ui.widget.modifier.fadingEdges
import com.t8rin.imagetoolbox.core.utils.appContext
import com.t8rin.imagetoolbox.core.utils.filename
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt

class TiffPages internal constructor(
    val document: TiffDocument,
    internal val listState: LazyListState,
    private val selectedPages: MutableMap<Uri, Int>
) {
    var page: Int
        get() = (selectedPages[document.uri] ?: 0).coerceAtMost(document.pageCount - 1)
        internal set(value) {
            selectedPages[document.uri] = value
        }

    private var bitmap by mutableStateOf<Bitmap?>(null)

    fun onLoaded(result: SuccessResult) {
        bitmap = result.image.toBitmap()
    }

    val model by derivedStateOf {
        document.request(page).newBuilder()
            .placeholder { bitmap?.asImage() }
            .crossfade(false)
            .build()
    }

    val histogramBitmap: Bitmap?
        get() = if (listState.isScrollInProgress) null else bitmap
}

@Composable
fun rememberTiffPages(
    pagerState: PagerState,
    uriAt: (Int) -> Uri?,
    mimeTypeAt: (Int) -> String? = { null }
): Map<Int, TiffPages> {
    val selectedPages = remember { mutableStateMapOf<Uri, Int>() }
    val current = pagerState.currentPage
    val pages = mutableMapOf<Int, TiffPages>()
    for (index in maxOf(0, current - 1)..minOf(current + 1, pagerState.pageCount - 1)) {
        val uri = uriAt(index)
        key(index, uri) {
            val mimeType = mimeTypeAt(index)
            val document by produceState<TiffDocument?>(null, mimeType) {
                if (uri == null) return@produceState
                withContext(Dispatchers.IO) {
                    val source = runCatching {
                        val type = mimeType ?: appContext.contentResolver.getType(uri)
                        if (type != "image/tiff" && type != "image/x-tiff") {
                            if (type?.startsWith("image/") == true) return@withContext
                            val extension = uri.filename()?.substringAfterLast('.', "")?.lowercase()
                            if (extension != "tif" && extension != "tiff") return@withContext
                        }
                        TiffDocument.open(uri)
                    }.getOrNull() ?: return@withContext
                    source.use {
                        if (it.pageCount > 1) {
                            value = it
                            awaitCancellation()
                        }
                    }
                }
            }
            document?.let { source ->
                val state = rememberLazyListState(selectedPages[source.uri] ?: 0)
                pages[index] = remember(source) { TiffPages(source, state, selectedPages) }
            }
        }
    }
    return pages
}

@Composable
fun TiffPageSelector(pages: TiffPages?) {
    AnimatedContent(
        targetState = pages,
        contentAlignment = Alignment.BottomCenter
    ) { current ->
        Box(Modifier.fillMaxWidth()) {
            if (current != null) TiffPageRow(current)
        }
    }
}

@Composable
private fun TiffPageRow(pages: TiffPages) {
    val state = pages.listState

    LaunchedEffect(state) {
        snapshotFlow {
            val layout = state.layoutInfo
            val item = layout.visibleItemsInfo.firstOrNull() ?: return@snapshotFlow null
            val step = item.size + layout.mainAxisItemSpacing
            val range = step * (layout.totalItemsCount - 1) + item.size - layout.viewportSize.width
            if (range <= 0 || !state.isScrollInProgress) return@snapshotFlow null

            val offset = state.firstVisibleItemIndex * step + state.firstVisibleItemScrollOffset
            (offset.toFloat() / range * (layout.totalItemsCount - 1)).roundToInt()
        }.collect { index ->
            if (index != null) pages.page = index
        }
    }

    LazyRow(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 12.dp)
            .fadingEdges(state),
        state = state,
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)
    ) {
        items(pages.document.pageCount) { index ->
            val selected by remember { derivedStateOf { index == pages.page } }
            val padding = (if (selected) 4.dp else 0.dp).animate(
                animationSpec = tween(200, easing = FastInvokeEasing)
            )
            Box(
                modifier = Modifier
                    .size(52.dp)
                    .clip(ShapeDefaults.extraSmall)
                    .background(
                        if (padding > 0.dp) MaterialTheme.colorScheme.primaryFixed
                        else Color.Transparent
                    )
                    .clickable {
                        pages.page = index
                    }
                    .padding(padding)
                    .clip(AutoCornersShape(padding * 2)),
                contentAlignment = Alignment.Center
            ) {
                Picture(
                    model = remember { pages.document.request(index, thumbnail = true) },
                    shimmerEnabled = false,
                    showTransparencyChecker = false,
                    modifier = Modifier.matchParentSize()
                )
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .background(MaterialTheme.colorScheme.scrim.copy(0.5f))
                )
                Text(
                    text = (index + 1).toString(),
                    color = Color.White,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Medium
                )
            }
        }
    }
}
