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

package com.t8rin.imagetoolbox.instrumentation

import android.content.ClipData
import android.content.Intent
import android.net.Uri
import androidx.core.content.FileProvider
import androidx.core.net.toUri
import androidx.test.platform.app.InstrumentationRegistry
import com.t8rin.imagetoolbox.collage_maker.presentation.CollageMakerScreen
import com.t8rin.imagetoolbox.core.domain.model.ExtraDataType
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.core.ui.utils.helper.ContextUtils.getScreenExtra
import com.t8rin.imagetoolbox.core.ui.utils.helper.ContextUtils.putScreenExtra
import com.t8rin.imagetoolbox.core.ui.utils.navigation.Screen
import com.t8rin.imagetoolbox.core.ui.widget.utils.screensFor
import com.t8rin.imagetoolbox.feature.image_preview.presentation.ImagePreviewScreen
import com.t8rin.imagetoolbox.feature.markup_layers.presentation.MarkupLayersScreen
import com.t8rin.imagetoolbox.feature.palette_tools.presentation.PaletteToolsScreen
import com.t8rin.imagetoolbox.feature.pdf_tools.presentation.PdfToolsScreen
import com.t8rin.imagetoolbox.feature.pick_color.presentation.PickColorFromImageScreen
import com.t8rin.imagetoolbox.feature.quick_tiles.clipboard.ClipboardLauncher
import com.t8rin.imagetoolbox.feature.quick_tiles.domain.model.TileSource
import com.t8rin.imagetoolbox.feature.quick_tiles.screenshot.ScreenshotLauncher
import com.t8rin.imagetoolbox.feature.quick_tiles.tiles.TileAction
import com.t8rin.imagetoolbox.feature.quick_tiles.tiles.tileSources
import com.t8rin.imagetoolbox.feature.resize_convert.presentation.ResizeAndConvertScreen
import com.t8rin.imagetoolbox.feature.root.presentation.handleDeeplinks
import com.t8rin.imagetoolbox.feature.theme_editor.presentation.ThemeEditorScreen
import com.t8rin.imagetoolbox.feature.video_tools.presentation.VideoToolsScreen
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class HandleDeeplinksTest {

    private val context = InstrumentationRegistry.getInstrumentation().targetContext

    @get:Rule
    val temporary = TemporaryFolder()

    @Test
    fun openingImageRespectsOpenInEditorPreference() {
        val image = "content://external.provider/photo.jpg".toUri()
        val intent = Intent(Intent.ACTION_VIEW).setDataAndType(image, "image/jpeg")

        assertRoute(intent, screen = ImagePreviewScreen(listOf(image)))
        assertRoute(intent, uris = listOf(image), openEditInsteadOfPreview = true)
    }

    @Test
    fun editingImagesUsesClipDataInOrder() {
        val directory = temporary.newFolder()
        val first = File.createTempFile("first-", ".jpg", directory).apply { writeText("first") }
        val second = File.createTempFile("second-", ".jpg", directory).apply { writeText("second") }
        val cachedFiles = listOf(first, second).map { File(context.cacheDir, it.name) }
        try {
            val intent = Intent(Intent.ACTION_EDIT).apply {
                setDataAndType(second.toUri(), "image/jpeg")
                clipData = ClipData.newRawUri("Images", first.toUri()).apply {
                    addItem(ClipData.Item(second.toUri()))
                }
            }

            assertRoute(intent, uris = cachedFiles.map { it.toUri() })
            assertEquals(listOf("first", "second"), cachedFiles.map(File::readText))
        } finally {
            cachedFiles.forEach(File::delete)
        }
    }

    @Test
    fun sharingImagesPreservesOrder() {
        val images = arrayListOf(
            "content://external.provider/2.png".toUri(),
            "content://external.provider/1.png".toUri()
        )
        val intent = Intent(Intent.ACTION_SEND_MULTIPLE).setType("image/png")
            .putParcelableArrayListExtra(Intent.EXTRA_STREAM, images)

        assertRoute(intent, uris = images)
    }

    @Test
    fun quickTileSourcesMatchTheToolsThatReceiveAScreenshot() {
        val image = FileProvider.getUriForFile(
            context,
            context.getString(R.string.file_provider),
            File(context.cacheDir, "screenshot.png")
        )
        assertEquals("image/png", context.contentResolver.getType(image))
        val handlers = listOf(image).screensFor(null)
        Screen.entries.forEach { tool ->
            val target = handlers.firstOrNull { it.id == tool.id }
            val sources = if (target == null) {
                listOf(TileSource.Tool)
            } else {
                listOf(TileSource.Tool, TileSource.Screenshot, TileSource.Clipboard)
            }
            assertEquals(tool.simpleName, sources, tool.tileSources())
            if (target != null) {
                assertRoute(
                    intent = Intent(Intent.ACTION_SEND)
                        .setType("image/png")
                        .putExtra(Intent.EXTRA_STREAM, image)
                        .putScreenExtra(tool),
                    screen = target
                )
            }
        }
    }

    @Test
    fun screenshotAndClipboardTilesKeepTheSelectedToolAndImage() {
        val image = "content://external.provider/photo.png".toUri()
        val targets = listOf(
            PickColorFromImageScreen(uri = image),
            PaletteToolsScreen(uri = image),
            ResizeAndConvertScreen(uris = listOf(image))
        )
        targets.forEach { target ->
            val tool = Screen.entries.first { it.id == target.id }
            val screenshot = TileAction.ScreenshotAndOpenScreen(tool).toIntent(context)
            val clipboard = TileAction.Clipboard(tool).toIntent(context)
            assertEquals(ScreenshotLauncher::class.java.name, screenshot.component?.className)
            assertEquals(ClipboardLauncher::class.java.name, clipboard.component?.className)
            listOf(screenshot, clipboard).forEach { launch ->
                assertEquals(tool, launch.getScreenExtra())
                assertRoute(
                    intent = Intent(Intent.ACTION_SEND)
                        .setType("image/png")
                        .putExtra(Intent.EXTRA_STREAM, image)
                        .putScreenExtra(launch.getScreenExtra()),
                    screen = target
                )
            }
        }
    }

    @Test
    fun ordinaryImageSharesAndToolLaunchesKeepTheirOwnRoutes() {
        val image = "content://external.provider/image.png".toUri()
        val share = Intent(Intent.ACTION_SEND)
            .setType("image/png")
            .putExtra(Intent.EXTRA_STREAM, image)

        assertRoute(intent = share, uris = listOf(image))
        assertRoute(
            intent = Intent(share).putScreenExtra(PdfToolsScreen.SanitizePdf()),
            uris = listOf(image)
        )
        assertRoute(
            intent = TileAction.OpenScreen(PaletteToolsScreen()).toIntent(context),
            screen = PaletteToolsScreen()
        )
    }

    @Test
    fun openingEditingAndSharingVideosOfferCompatibleToolsInOrder() {
        val videos = arrayListOf(
            "content://external.provider/second.mp4".toUri(),
            "content://external.provider/first.webm".toUri()
        )
        val single = listOf(videos.first())
        listOf(Intent.ACTION_VIEW, Intent.ACTION_EDIT).forEach { action ->
            val intent = Intent(action).setDataAndType(videos.first(), "video/mp4")
            assertRoute(intent, uris = single, extraData = ExtraDataType.Video)
        }
        val share = Intent(Intent.ACTION_SEND).setType("video/mp4")
            .putExtra(Intent.EXTRA_STREAM, videos.first())
        assertRoute(share, uris = single, extraData = ExtraDataType.Video)

        val multiple = Intent(Intent.ACTION_SEND_MULTIPLE).setType("video/*")
            .putParcelableArrayListExtra(Intent.EXTRA_STREAM, videos)
        assertRoute(multiple, uris = videos, extraData = ExtraDataType.Video)

        assertEquals(38, VideoToolsScreen.options.size)
        val singleTools = VideoToolsScreen.options(single)
        assertEquals(35, singleTools.size)
        assertTrue(VideoToolsScreen.Preview(single) in singleTools)
        assertTrue(VideoToolsScreen.DualCrop(videos.first()) in singleTools)
        assertTrue(VideoToolsScreen.Repair(videos.first()) in singleTools)
        assertEquals(
            listOf(
                VideoToolsScreen.Trim(videos.first()),
                VideoToolsScreen.Crop(videos.first()),
                VideoToolsScreen.Filters(single),
                VideoToolsScreen.Adjust(single)
            ),
            singleTools.take(4)
        )

        val pair = VideoToolsScreen.options(videos)
        assertEquals(22, pair.size)
        assertTrue(VideoToolsScreen.Preview(videos) in pair)
        assertTrue(VideoToolsScreen.Merge(videos) in pair)
        assertTrue(VideoToolsScreen.Filters(videos) in pair)
        assertEquals(VideoToolsScreen.Filters(videos), pair.first())

        val batch = videos + "content://external.provider/third.mp4".toUri()
        val tools = VideoToolsScreen.options(batch)
        assertTrue(VideoToolsScreen.Filters(batch) in tools)
        assertTrue(VideoToolsScreen.Silence(batch) in tools)
        assertTrue(VideoToolsScreen.Stabilizer(batch) in tools)
    }

    @Test
    fun editingAndSharingVideosKeepOriginalClipUris() {
        val first = "content://external.provider/1/video.mp4".toUri()
        val second = "content://external.provider/2/video.mp4".toUri()
        val edit = Intent(Intent.ACTION_EDIT).apply {
            setDataAndType(second, "video/mp4")
            clipData = ClipData.newRawUri("Videos", first).apply {
                addItem(ClipData.Item(second))
            }
        }
        assertRoute(edit, uris = listOf(first, second), extraData = ExtraDataType.Video)

        val share = Intent(Intent.ACTION_SEND).apply {
            type = "video/mp4"
            clipData = ClipData.newRawUri("Video", first)
        }
        assertRoute(share, uris = listOf(first), extraData = ExtraDataType.Video)
    }

    @Test
    fun sharingGifOffersGifTools() {
        val gif = "content://external.provider/animation.gif".toUri()
        val intent = Intent(Intent.ACTION_SEND).setType("image/gif")
            .putExtra(Intent.EXTRA_STREAM, gif)

        assertRoute(intent, uris = listOf(gif), extraData = ExtraDataType.Gif)

        val gifs = arrayListOf(gif, "content://external.provider/second.gif".toUri())
        val multiple = Intent(Intent.ACTION_SEND_MULTIPLE).setType("image/gif")
            .putParcelableArrayListExtra(Intent.EXTRA_STREAM, gifs)
        assertRoute(multiple, uris = gifs, extraData = ExtraDataType.Gif)
    }

    @Test
    fun openingPdfShowsPreviewAndSharingPdfsOffersPdfTools() {
        val first = "content://external.provider/first.pdf".toUri()
        val second = "content://external.provider/second.pdf".toUri()
        val open = Intent(Intent.ACTION_VIEW).setDataAndType(first, "application/pdf")
        val share = Intent(Intent.ACTION_SEND_MULTIPLE).setType("application/pdf")
            .putParcelableArrayListExtra(Intent.EXTRA_STREAM, arrayListOf(first, second))

        assertRoute(open, screen = PdfToolsScreen.Preview(first))
        assertRoute(share, uris = listOf(first, second), extraData = ExtraDataType.Pdf)
    }

    @Test
    fun openingOldProjectAndTemplateKeepsTheirImportRoutes() {
        val project = "content://external.provider/layers.itp".toUri()
        val template = "content://external.provider/colors.imtbx_template".toUri()

        assertRoute(
            intent = Intent(Intent.ACTION_VIEW).setDataAndType(project, "application/octet-stream"),
            screen = MarkupLayersScreen(project)
        )
        assertRoute(
            intent = Intent(Intent.ACTION_VIEW).setDataAndType(template, "application/octet-stream"),
            extraData = ExtraDataType.Template(template.toString())
        )
    }

    @Test
    fun openingAndSharingThemesPreservesTheImportUri() {
        val theme = "content://external.provider/colors.itt".toUri()
        val screen = ThemeEditorScreen(importUri = theme.toString())

        assertRoute(
            intent = Intent(Intent.ACTION_VIEW).setDataAndType(theme, "application/octet-stream"),
            screen = screen
        )
        assertRoute(
            intent = Intent(Intent.ACTION_SEND).apply {
                type = "application/octet-stream"
                putExtra(Intent.EXTRA_STREAM, theme)
                clipData = ClipData.newRawUri("Theme", theme)
            },
            screen = screen
        )
    }

    @Test
    fun sharingProjectsFromFileManagerOpensTheirEditors() {
        fun share(uri: Uri) = Intent(Intent.ACTION_SEND).apply {
            type = "application/octet-stream"
            putExtra(Intent.EXTRA_STREAM, uri)
            clipData = ClipData.newRawUri("Project", uri)
        }

        val markup = "content://external.provider/layers.itp".toUri()
        val collage = "content://external.provider/collage.itc".toUri()

        assertRoute(share(markup), screen = MarkupLayersScreen(markup))
        assertRoute(share(collage), screen = CollageMakerScreen(projectUri = collage))
    }

    private fun assertRoute(
        intent: Intent,
        screen: Screen? = null,
        uris: List<Uri>? = null,
        extraData: ExtraDataType? = null,
        openEditInsteadOfPreview: Boolean = false
    ) {
        intent.setPackage(context.packageName)
        val activity = intent.resolveActivity(context.packageManager)
        assertEquals("com.t8rin.imagetoolbox.app.presentation.AppActivity", activity?.className)

        val openedScreens = mutableListOf<Screen>()
        val receivedUris = mutableListOf<List<Uri>>()
        val receivedTypes = mutableListOf<ExtraDataType>()
        intent.handleDeeplinks(
            onStart = {},
            onColdStart = {},
            onNavigate = { openedScreens.add(it) },
            onGetUris = { receivedUris.add(it) },
            onHasExtraDataType = { receivedTypes.add(it) },
            isHasUris = false,
            onWantGithubReview = { error("Unexpected review") },
            isOpenEditInsteadOfPreview = openEditInsteadOfPreview
        )

        assertEquals(listOfNotNull(screen), openedScreens)
        assertEquals(listOfNotNull(uris), receivedUris)
        assertEquals(listOfNotNull(extraData), receivedTypes)
    }
}