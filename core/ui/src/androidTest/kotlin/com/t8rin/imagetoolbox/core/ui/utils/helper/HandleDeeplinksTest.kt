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

package com.t8rin.imagetoolbox.core.ui.utils.helper

import android.content.ClipData
import android.content.Intent
import android.net.Uri
import androidx.core.net.toUri
import androidx.test.platform.app.InstrumentationRegistry
import com.t8rin.imagetoolbox.core.domain.model.ExtraDataType
import com.t8rin.imagetoolbox.core.ui.utils.navigation.Screen
import org.junit.Assert.assertEquals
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

        assertRoute(intent, screen = Screen.ImagePreview(listOf(image)))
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
    fun sharingGifOffersGifTools() {
        val gif = "content://external.provider/animation.gif".toUri()
        val intent = Intent(Intent.ACTION_SEND).setType("image/gif")
            .putExtra(Intent.EXTRA_STREAM, gif)

        assertRoute(intent, uris = listOf(gif), extraData = ExtraDataType.Gif)
    }

    @Test
    fun openingPdfShowsPreviewAndSharingPdfsOffersPdfTools() {
        val first = "content://external.provider/first.pdf".toUri()
        val second = "content://external.provider/second.pdf".toUri()
        val open = Intent(Intent.ACTION_VIEW).setDataAndType(first, "application/pdf")
        val share = Intent(Intent.ACTION_SEND_MULTIPLE).setType("application/pdf")
            .putParcelableArrayListExtra(Intent.EXTRA_STREAM, arrayListOf(first, second))

        assertRoute(open, screen = Screen.PdfTools.Preview(first))
        assertRoute(share, uris = listOf(first, second), extraData = ExtraDataType.Pdf)
    }

    @Test
    fun openingOldProjectAndTemplateKeepsTheirImportRoutes() {
        val project = "content://external.provider/layers.itp".toUri()
        val template = "content://external.provider/colors.imtbx_template".toUri()

        assertRoute(
            intent = Intent(Intent.ACTION_VIEW).setDataAndType(project, "application/octet-stream"),
            screen = Screen.MarkupLayers(project)
        )
        assertRoute(
            intent = Intent(Intent.ACTION_VIEW).setDataAndType(template, "application/octet-stream"),
            extraData = ExtraDataType.Template(template.toString())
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

        assertRoute(share(markup), screen = Screen.MarkupLayers(markup))
        assertRoute(share(collage), screen = Screen.CollageMaker(projectUri = collage))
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