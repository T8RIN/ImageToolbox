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

import android.content.ContextWrapper
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.graphics.Rect
import android.util.DisplayMetrics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.createFontFamilyResolver
import androidx.compose.ui.text.intl.LocaleList
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import androidx.core.net.toUri
import androidx.test.platform.app.InstrumentationRegistry
import coil3.ImageLoader
import com.arkivanov.decompose.DefaultComponentContext
import com.arkivanov.essenty.lifecycle.LifecycleRegistry
import com.arkivanov.essenty.lifecycle.destroy
import com.t8rin.imagetoolbox.core.data.saving.io.FileWriteable
import com.t8rin.imagetoolbox.core.data.testJsonParser
import com.t8rin.imagetoolbox.core.domain.model.GradientPalette
import com.t8rin.imagetoolbox.core.domain.model.IntegerSize
import com.t8rin.imagetoolbox.core.domain.saving.io.use
import com.t8rin.imagetoolbox.core.settings.domain.SettingsManager
import com.t8rin.imagetoolbox.core.settings.presentation.model.UiFontFamily
import com.t8rin.imagetoolbox.core.utils.createZip
import com.t8rin.imagetoolbox.core.utils.putEntry
import com.t8rin.imagetoolbox.feature.markup_layers.data.AndroidMarkupLayersApplier
import com.t8rin.imagetoolbox.feature.markup_layers.data.project.MarkupMapper
import com.t8rin.imagetoolbox.feature.markup_layers.data.utils.LayersRenderer
import com.t8rin.imagetoolbox.feature.markup_layers.data.utils.MinTextBoxSize
import com.t8rin.imagetoolbox.feature.markup_layers.data.utils.justifiedText
import com.t8rin.imagetoolbox.feature.markup_layers.data.utils.withWordSpacing
import com.t8rin.imagetoolbox.feature.markup_layers.domain.LayerPosition
import com.t8rin.imagetoolbox.feature.markup_layers.domain.LayerType
import com.t8rin.imagetoolbox.feature.markup_layers.domain.MarkupLayer
import com.t8rin.imagetoolbox.feature.markup_layers.domain.MarkupProject
import com.t8rin.imagetoolbox.feature.markup_layers.domain.MarkupProjectHistorySnapshot
import com.t8rin.imagetoolbox.feature.markup_layers.domain.MarkupProjectResult
import com.t8rin.imagetoolbox.feature.markup_layers.domain.ProjectBackground
import com.t8rin.imagetoolbox.feature.markup_layers.presentation.MarkupLayersScreen
import com.t8rin.imagetoolbox.feature.markup_layers.presentation.components.model.UiMarkupLayer
import com.t8rin.imagetoolbox.feature.markup_layers.presentation.screenLogic.MarkupLayersComponent
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class MarkupProjectRegressionTest {

    @get:Rule
    val temporary = TemporaryFolder()

    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private val textBoxFontScale =
        DisplayMetrics.DENSITY_XXHIGH.toFloat() / context.resources.displayMetrics.densityDpi
    private val imageLoader = ImageLoader.Builder(context).build()
    private val isolatedContext = object : ContextWrapper(context) {
        override fun getFilesDir(): File = temporary.root
    }
    private val applier = AndroidMarkupLayersApplier(
        context = isolatedContext,
        dispatchersHolder = TestDispatchers,
        mapper = MarkupMapper(testProxy<SettingsManager> { name, _ -> error(name) }),
        renderer = LayersRenderer(isolatedContext, imageLoader, TestDispatchers),
        jsonParser = testJsonParser()
    )

    @After
    fun tearDown() = imageLoader.shutdown()

    @Test
    fun resizingTheCanvasBetweenEditsDoesNotAddAnUndoStep() = runBlocking {
        withContext(Dispatchers.Main) {
            val lifecycle = LifecycleRegistry()
            try {
                val editor = MarkupLayersComponent(
                    componentContext = DefaultComponentContext(lifecycle),
                    screen = MarkupLayersScreen(),
                    onGoBack = {},
                    onNavigate = {},
                    dispatchersHolder = TestDispatchers,
                    fileController = testProxy { _, _ -> null },
                    projectHistoryRepository = testProxy { name, _ ->
                        check(name == "observe")
                        emptyFlow<Nothing>()
                    },
                    imageCompressor = testProxy { name, _ -> error(name) },
                    imageGetter = testProxy { name, _ -> error(name) },
                    imageScaler = testProxy { name, _ -> error(name) },
                    shareProvider = testProxy { name, _ -> error(name) },
                    markupLayersApplier = applier,
                    imageTransformer = testProxy { name, _ -> error(name) },
                    imageDrawApplier = testProxy { name, _ -> error(name) },
                    settingsManager = testProxy { name, _ -> error(name) },
                    autoBackgroundRemover = testProxy { name, _ -> check(name == "cleanup") },
                    filterProvider = testProxy { name, _ -> error(name) },
                    addFiltersSheetComponentFactory = { error("Unexpected filter sheet") },
                    filterTemplateCreationSheetComponentFactory = { error("Unexpected template sheet") }
                )
                val shape = LayerType.Shape.Default
                val layer = UiMarkupLayer(type = shape)
                layer.state.syncCanvasGeometry(IntegerSize(800, 800), IntSize(280, 280))
                editor.addLayer(layer)
                editor.updateLayerAt(0, layer.copy(type = shape.copy(widthRatio = 0.4f)))
                layer.state.syncCanvasGeometry(IntegerSize(500, 500), IntSize(200, 175))
                editor.updateLayerAt(0, layer.copy(type = shape.copy(widthRatio = 0.5f)))

                editor.undo()
                assertEquals(shape.copy(widthRatio = 0.4f), editor.layers.single().type)
                editor.undo()
                assertEquals(shape, editor.layers.single().type)
                editor.redo()
                assertEquals(shape.copy(widthRatio = 0.4f), editor.layers.single().type)
                editor.redo()
                assertEquals(shape.copy(widthRatio = 0.5f), editor.layers.single().type)
            } finally {
                lifecycle.destroy()
            }
        }
    }

    @Test
    fun opens420ArchiveWithItsEmbeddedBackgroundAndTextLayer() = runBlocking {
        val archive = temporary.newFile("markup-4.2.0.itp")
        val bitmap = Bitmap.createBitmap(4, 3, Bitmap.Config.ARGB_8888).apply {
            eraseColor(Color.BLUE)
            setPixel(3, 2, Color.TRANSPARENT)
        }
        try {
            archive.outputStream().createZip { zip ->
                zip.putEntry("project.json") { it.write(projectJson().toByteArray()) }
                zip.putEntry("assets/background.png") {
                    assertTrue(bitmap.compress(Bitmap.CompressFormat.PNG, 100, it))
                }
            }
            val result = applier.openProject(archive.toUri().toString())
            assertTrue(result.toString(), result is MarkupProjectResult.Success)
            val project = (result as MarkupProjectResult.Success).project
            val background = project.background as ProjectBackground.Image
            val restored = checkNotNull(
                context.contentResolver.openInputStream(background.uri.toUri())?.use {
                    BitmapFactory.decodeStream(it)
                }
            )
            try {
                assertTrue(bitmap.sameAs(restored))
            } finally {
                restored.recycle()
            }

            assertEquals(2, project.layers.size)
            val [backgroundLayer, textLayer] = project.layers
            assertTrue(backgroundLayer.isBackground && backgroundLayer.isLocked)
            assertEquals(background.uri, (backgroundLayer.type as LayerType.Picture.Image).imageData.toString())
            val text = textLayer.type as LayerType.Text
            assertEquals("Photo caption", text.text)
            assertNull(text.widthRatio)
            assertNull(text.heightRatio)
            assertTrue(text.spans.isEmpty())
            assertEquals(1f, text.lineSpacing, 0f)
            assertEquals(1f, text.wordSpacing, 0f)
            assertEquals(0f, text.letterSpacing, 0f)
            assertEquals(0f, text.textPadding, 0f)
            assertEquals(15f, textLayer.position.rotation, 0f)
            assertEquals(0.75f, textLayer.position.alpha, 0f)
        } finally {
            bitmap.recycle()
        }
    }

    @Test
    fun keepsOriginalImageAfterMultipleEditsWithoutProjectHistory() = runBlocking {
        fun image(name: String, color: Int): File {
            val file = temporary.newFile(name)
            val bitmap = Bitmap.createBitmap(4, 3, Bitmap.Config.ARGB_8888)
            bitmap.eraseColor(color)
            file.outputStream().use {
                assertTrue(bitmap.compress(Bitmap.CompressFormat.PNG, 100, it))
            }
            bitmap.recycle()
            return file
        }

        val original = image("original.png", Color.BLUE)
        val filtered = image("filtered.png", Color.RED)
        val type = LayerType.Picture.Image(original.toUri())
            .withEditedImage(temporary.newFile("crop.png").toUri())
            .withEditedImage(filtered.toUri())
        val project = MarkupProject(
            background = ProjectBackground.Color(width = 400, height = 400, color = Color.WHITE),
            layers = listOf(textLayer(1f).copy(type = type)),
            lastLayers = emptyList(),
            undoneLayers = emptyList()
        )
        val archive = temporary.newFile("edited.itp")
        FileWriteable(archive).use { applier.saveProject(it, project) }

        val result = applier.openProject(archive.toUri().toString())
        assertTrue(result.toString(), result is MarkupProjectResult.Success)
        val restored = (result as MarkupProjectResult.Success).project
        val picture = restored.layers.single().type as LayerType.Picture.Image

        fun readImage(data: Any?): ByteArray = checkNotNull(
            context.contentResolver.openInputStream(data.toString().toUri())
        ).use { it.readBytes() }

        assertTrue(filtered.readBytes().contentEquals(readImage(picture.imageData)))
        assertTrue(original.readBytes().contentEquals(readImage(picture.originalImageData)))
    }

    @Test
    fun keepsTextBoxAndTypographyInGroupsAndProjectHistory() = runBlocking {
        val defaultLayer = textLayer(widthRatio = 0.35f, heightRatio = 0.4f)
        val text = (defaultLayer.type as LayerType.Text).copy(
            alignment = LayerType.Text.Alignment.Justify,
            lineSpacing = 1.65f,
            wordSpacing = 1.25f,
            letterSpacing = 0.08f,
            textPadding = 0.2f,
            spans = listOf(
                LayerType.Text.Span(
                    start = 5,
                    end = 9,
                    decorations = setOf(
                        LayerType.Text.Decoration.Bold,
                        LayerType.Text.Decoration.WavyUnderline
                    ),
                    color = Color.RED,
                    highlight = Color.YELLOW,
                    font = UiFontFamily.Caveat.type,
                    size = 0.3f,
                    letterSpacing = 0.15f
                )
            )
        )
        val layer = defaultLayer.copy(type = text)
        val resizedText =
            layer.copy(type = text.copy(size = 0.22f, widthRatio = 1.3f, heightRatio = 1.1f))
        val autoSize = layer.copy(type = text.copy(widthRatio = null, heightRatio = null))
        val group = layer.copy(groupedLayers = listOf(layer))
        val background = ProjectBackground.Color(width = 400, height = 400, color = Color.WHITE)
        val project = MarkupProject(
            background = background,
            layers = listOf(group),
            lastLayers = emptyList(),
            undoneLayers = emptyList(),
            history = listOf(MarkupProjectHistorySnapshot(background, listOf(autoSize))),
            redoHistory = listOf(MarkupProjectHistorySnapshot(background, listOf(resizedText)))
        )
        val archive = temporary.newFile("text-width.itp")
        FileWriteable(archive).use { applier.saveProject(it, project) }

        val result = applier.openProject(archive.toUri().toString())
        assertTrue(result.toString(), result is MarkupProjectResult.Success)
        val restored = (result as MarkupProjectResult.Success).project
        assertEquals(text, restored.layers.single().groupedLayers.single().type)
        assertEquals(autoSize.type, restored.history.single().layers.single().type)
        assertEquals(resizedText.type, restored.redoHistory.single().layers.single().type)
    }

    @Test
    fun highlightsLeaveLineSpacingClearAndUnderlinesIncludeTrailingSpaces() = runBlocking {
        val background = Bitmap.createBitmap(400, 400, Bitmap.Config.ARGB_8888)
        val value = "A      \nA      "
        val text = LayerType.Text.Default.copy(
            text = value,
            size = 0.3f,
            lineSpacing = 3f,
            spans = listOf(
                LayerType.Text.Span(
                    start = 0,
                    end = value.length,
                    decorations = setOf(LayerType.Text.Decoration.DoubleUnderline),
                    color = Color.BLUE,
                    highlight = Color.YELLOW
                )
            )
        )
        val image = applier.applyToImage(
            background,
            listOf(textLayer(1f).copy(type = text)),
            fontScale = 1f
        )
        try {
            val center = image.width / 2
            val column = (0 until image.height).map { image.getPixel(center, it) }
            assertTrue(column.any { it == Color.YELLOW })
            assertTrue(column.any { Color.blue(it) > 0 })
            assertEquals(Color.TRANSPARENT, column[image.height / 2])
        } finally {
            image.recycle()
            background.recycle()
        }
    }

    @Test
    fun keepsGradientLettersVisibleOnHighlightedText() = runBlocking {
        val background = Bitmap.createBitmap(400, 400, Bitmap.Config.ARGB_8888)
        val text = LayerType.Text.Default.copy(
            text = "Test",
            size = 0.24f,
            spans = listOf(
                LayerType.Text.Span(
                    start = 0,
                    end = 4,
                    decorations = emptySet(),
                    highlight = Color.YELLOW,
                    gradientPalette = GradientPalette.Ocean
                )
            )
        )
        val layer = textLayer(1f).copy(type = text)
        val image = applier.applyToImage(background, listOf(layer), fontScale = 1f)
        try {
            val pixels = IntArray(image.width * image.height)
            image.getPixels(pixels, 0, image.width, 0, 0, image.width, image.height)
            assertTrue(pixels.any { it == Color.YELLOW })
            assertTrue(pixels.any { Color.blue(it) > Color.red(it) })
        } finally {
            image.recycle()
            background.recycle()
        }
    }

    @Test
    fun exportsWrappedTextAtTheSavedWidthBeforeItHasBeenMeasuredInTheEditor() = runBlocking {
        val background = Bitmap.createBitmap(400, 400, Bitmap.Config.ARGB_8888)
        val narrow =
            applier.applyToImage(background, listOf(textLayer(0.35f)), fontScale = textBoxFontScale)
        val wide =
            applier.applyToImage(background, listOf(textLayer(0.85f)), fontScale = textBoxFontScale)
        try {
            assertEquals(
                140,
                (0 until narrow.width).count { narrow.getPixel(it, 200) != Color.TRANSPARENT })
            assertEquals(
                340,
                (0 until wide.width).count { wide.getPixel(it, 200) != Color.TRANSPARENT })
            assertTrue(narrow.textRowCount() > wide.textRowCount())
        } finally {
            background.recycle()
            narrow.recycle()
            wide.recycle()
        }
    }

    @Test
    fun justifiesWrappedLinesWithoutLosingLetterSpacing() = runBlocking {
        val background = Bitmap.createBitmap(400, 400, Bitmap.Config.ARGB_8888)
        val layer = textLayer(0.8f)
        val type = (layer.type as LayerType.Text).copy(
            text = "AAA BBB CCC DDD EEE FFF",
            size = 0.3f,
            alignment = LayerType.Text.Alignment.Justify,
            lineSpacing = 2.8f,
            wordSpacing = 0.77f,
            letterSpacing = 0.5f,
            textPadding = 0.12f
        )
        val result =
            applier.applyToImage(background, listOf(layer.copy(type = type)), fontScale = 1f)
        try {
            val lines = result.textLineBounds()
            assertTrue(lines.toString(), lines.size >= 2)
            assertTrue(lines.toString(), lines.first().right >= 332)
            assertTrue(lines.toString(), lines.last().right < lines.first().right)
        } finally {
            result.recycle()
            background.recycle()
        }
    }

    @Test
    fun preservesArabicLineBreaksWhenJustifying() {
        val text =
            "هذا مثال على تنسيق النص العربي وضبط المسافات بين السطور والكلمات داخل طبقة نصية."
        val density = Density(1f)
        val measurer = TextMeasurer(
            defaultFontFamilyResolver = createFontFamilyResolver(context),
            defaultDensity = density,
            defaultLayoutDirection = LayoutDirection.Ltr,
            defaultLocaleList = LocaleList("ar")
        )
        val style = TextStyle(
            fontSize = 66.sp,
            letterSpacing = 0.08.em,
            textDirection = TextDirection.Content
        )
        val wordSpacing = 1.68f
        for (width in listOf(650, 830, 930, 1030)) {
            fun lineEnds(value: AnnotatedString): List<Int> {
                val layout =
                    measurer.measure(value, style, constraints = Constraints(maxWidth = width))
                return List(layout.lineCount) { layout.getLineEnd(it) }
            }

            val justified = AnnotatedString(text).justifiedText(
                wordSpacing,
                measurer,
                style,
                width,
                density,
                LayoutDirection.Ltr
            )
            assertEquals(
                "Width $width",
                lineEnds(AnnotatedString(text).withWordSpacing(wordSpacing)),
                lineEnds(justified)
            )
        }
    }

    @Test
    fun appliesEachSpacingControlInExport() = runBlocking {
        val background = Bitmap.createBitmap(400, 400, Bitmap.Config.ARGB_8888)
        val layer = textLayer(0.8f, 0.8f)
        val type = (layer.type as LayerType.Text).copy(
            text = "HH HH\nHH HH",
            size = 0.28f,
            alignment = LayerType.Text.Alignment.Start
        )

        suspend fun render(text: LayerType.Text): List<Rect> {
            val bitmap =
                applier.applyToImage(background, listOf(layer.copy(type = text)), fontScale = 1f)
            return try {
                bitmap.textLineBounds().also { assertEquals(2, it.size) }
            } finally {
                bitmap.recycle()
            }
        }

        try {
            val normal = render(type)
            val spacedLines = render(type.copy(lineSpacing = 2f))
            assertTrue(spacedLines[1].top - spacedLines[0].top > normal[1].top - normal[0].top)
            assertTrue(render(type.copy(wordSpacing = 2f)).first().width() > normal.first().width())
            assertTrue(
                render(type.copy(letterSpacing = 0.2f)).first().width() > normal.first().width()
            )
            assertTrue(render(type.copy(textPadding = 0.5f)).first().left > normal.first().left)
        } finally {
            background.recycle()
        }
    }

    @Test
    fun exportsTextBoxLargerThanTheCanvasAtLayerScale() = runBlocking {
        val background = Bitmap.createBitmap(400, 400, Bitmap.Config.ARGB_8888)
        val layer = textLayer(widthRatio = 1.5f, heightRatio = 1.2f)
        val scaled = layer.copy(position = layer.position.copy(scale = 0.5f, alpha = 0.5f))
        val result = applier.applyToImage(background, listOf(scaled), fontScale = 1f)
        try {
            assertEquals(300, (0 until 400).count { result.getPixel(it, 200) != Color.TRANSPARENT })
            assertEquals(240, (0 until 400).count { result.getPixel(51, it) != Color.TRANSPARENT })
            assertTrue(Color.alpha(result.getPixel(51, 81)) in 127..128)
        } finally {
            result.recycle()
            background.recycle()
        }
    }

    @Test
    fun smallFontKeepsAMinimumBoxWithoutEnlargingTheGlyph() = runBlocking {
        val background = Bitmap.createBitmap(400, 400, Bitmap.Config.ARGB_8888)
        val layer = textLayer(0.5f)
        val type = (layer.type as LayerType.Text).copy(
            text = "A",
            size = LayerType.Text.FontScaleRange.start,
            widthRatio = null
        )
        val result =
            applier.applyToImage(background, listOf(layer.copy(type = type)), fontScale = 1f)
        try {
            val minimum = with(Density(context)) { MinTextBoxSize.roundToPx() }.coerceAtMost(400)
            assertEquals(
                minimum,
                (0 until 400).count { result.getPixel(it, 200) != Color.TRANSPARENT })
            assertEquals(
                minimum,
                (0 until 400).count { result.getPixel(200, it) != Color.TRANSPARENT })
            val inkRows = (0 until 400).count { y ->
                (0 until 400).any { x ->
                    result.getPixel(x, y).let { it != Color.WHITE && it != Color.TRANSPARENT }
                }
            }
            assertTrue(inkRows in 1 until minimum / 4)
        } finally {
            result.recycle()
            background.recycle()
        }
    }

    @Test
    fun exportsFixedTextBoxHeightWithTheSameCenteredText() = runBlocking {
        val background = Bitmap.createBitmap(400, 400, Bitmap.Config.ARGB_8888)
        val short =
            applier.applyToImage(
                background,
                listOf(textLayer(0.7f, 0.4f)),
                fontScale = textBoxFontScale
            )
        val tall =
            applier.applyToImage(
                background,
                listOf(textLayer(0.7f, 0.7f)),
                fontScale = textBoxFontScale
            )
        try {
            assertEquals(160, (0 until 400).count { short.getPixel(61, it) != Color.TRANSPARENT })
            assertEquals(280, (0 until 400).count { tall.getPixel(61, it) != Color.TRANSPARENT })
            assertTrue(short.textRowCount() > 0)
            for (y in 120 until 280) {
                for (x in 60 until 340) assertEquals(short.getPixel(x, y), tall.getPixel(x, y))
            }
        } finally {
            short.recycle()
            tall.recycle()
            background.recycle()
        }
    }

    private fun textLayer(widthRatio: Float, heightRatio: Float? = null) = MarkupLayer(
        type = LayerType.Text.Default.copy(
            text = "Keep this text in two lines",
            size = 0.14f,
            backgroundColor = Color.WHITE,
            alignment = LayerType.Text.Alignment.End,
            widthRatio = widthRatio,
            heightRatio = heightRatio
        ),
        position = LayerPosition(
            currentCanvasSize = IntegerSize(400, 400),
            coerceToBounds = true,
            isVisible = true
        )
    )

    private fun Bitmap.textRowCount(): Int = textLineBounds().size

    private fun Bitmap.textLineBounds(): List<Rect> = buildList {
        var line: Rect? = null
        for (y in 0 until height) {
            val left = (0 until width).firstOrNull { getPixel(it, y) == Color.BLACK }
            if (left == null) {
                line = null
            } else {
                val right = (left until width).last { getPixel(it, y) == Color.BLACK } + 1
                if (line == null) {
                    line = Rect(left, y, right, y + 1)
                    add(line)
                } else {
                    line.union(left, y, right, y + 1)
                }
            }
        }
    }

    @Test
    fun reportsFailureWhenProjectCannotBeSerialized() {
        val project = MarkupProject(
            background = ProjectBackground.Color(width = 400, height = 400, color = Color.WHITE),
            layers = listOf(textLayer(widthRatio = Float.NaN)),
            lastLayers = emptyList(),
            undoneLayers = emptyList()
        )
        val archive = temporary.newFile("invalid.itp")

        assertThrows(IllegalArgumentException::class.java) {
            runBlocking {
                FileWriteable(archive).use { applier.saveProject(it, project) }
            }
        }
    }

    @Test
    fun reportsInvalidProjectDataInsideAValidZip() = runBlocking {
        val archive = temporary.newFile("invalid.itp")
        archive.outputStream().createZip { zip ->
            zip.putEntry("project.json") { it.write("{}".toByteArray()) }
        }

        val result = applier.openProject(archive.toUri().toString())
        assertTrue(result.toString(), result is MarkupProjectResult.Error.InvalidProjectFile)
    }

    @Test
    fun reportsUnsupportedProjectVersion() = runBlocking {
        val archive = temporary.newFile("newer.itp")
        archive.outputStream().createZip { zip ->
            zip.putEntry("project.json") { it.write(projectJson(version = 99).toByteArray()) }
        }

        val result = applier.openProject(archive.toUri().toString())
        assertTrue(result.toString(), result is MarkupProjectResult.Error.UnsupportedVersion)
        assertEquals(99, (result as MarkupProjectResult.Error.UnsupportedVersion).version)
    }

    private companion object {
        fun projectJson(version: Int = 1) = """
            {"version":$version,"background":{"type":"Image","assetPath":"assets/background.png"},
             "layers":[{"type":"Text","text":{
                 "color":-1,"size":18,"backgroundColor":0,"text":"Photo caption",
                 "decorations":[],"alignment":"Center"
             },"position":{
                 "scale":1,"rotation":15,"offsetX":0,"offsetY":0,"alpha":0.75,
                 "canvasWidth":4,"canvasHeight":3,"coerceToBounds":true,"isVisible":true
             }}],"lastLayers":[],"undoneLayers":[]}
        """.trimIndent()
    }
}
