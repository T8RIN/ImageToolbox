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

import androidx.core.content.FileProvider
import androidx.core.net.toUri
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.t8rin.imagetoolbox.core.di.entryPoint
import com.t8rin.imagetoolbox.core.domain.coroutines.AppScope
import com.t8rin.imagetoolbox.core.domain.coroutines.DispatchersHolder
import com.t8rin.imagetoolbox.core.domain.image.model.ImageFormat
import com.t8rin.imagetoolbox.core.domain.image.model.ImageInfo
import com.t8rin.imagetoolbox.core.domain.resource.ResourceManager
import com.t8rin.imagetoolbox.core.domain.saving.KeepAliveService
import com.t8rin.imagetoolbox.core.domain.saving.RandomStringGenerator
import com.t8rin.imagetoolbox.core.domain.saving.model.FileControllerEvent
import com.t8rin.imagetoolbox.core.domain.saving.model.ImageSaveTarget
import com.t8rin.imagetoolbox.core.domain.saving.track
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.core.settings.di.SettingsStateEntryPoint
import com.t8rin.imagetoolbox.core.settings.domain.SettingsManager
import com.t8rin.imagetoolbox.core.settings.domain.model.FilenameBehavior
import com.t8rin.imagetoolbox.core.settings.domain.model.SettingsState
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import kotlinx.coroutines.withTimeoutOrNull
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

@RunWith(AndroidJUnit4::class)
class SavingRegressionInstrumentedTest {

    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private val directory = File(context.cacheDir, "saving_regression_${System.nanoTime()}")
        .apply { check(mkdirs()) }
    private val appJob = SupervisorJob()
    private val dispatchers = object : DispatchersHolder {
        override val uiDispatcher = Dispatchers.Main
        override val ioDispatcher = Dispatchers.IO
        override val encodingDispatcher = Dispatchers.Default
        override val decodingDispatcher = Dispatchers.Default
        override val defaultDispatcher = Dispatchers.Default
    }
    private val deletionHelper = OriginalFileDeletionHelper(
        context = context,
        appScope = object : AppScope {
            override val coroutineContext = appJob + Dispatchers.Default
        },
        dispatchersHolder = dispatchers
    )

    private fun filenameCreator(
        settings: MutableStateFlow<SettingsState>
    ) = AndroidFilenameCreator(
        randomStringGenerator = object : RandomStringGenerator {
            override fun generate(length: Int) = "a".repeat(length)
        },
        context = context,
        settingsManager = object : SettingsManager by context
            .entryPoint<SettingsStateEntryPoint>().settingsManager {
            override val settingsState = settings
        },
        dispatchersHolder = dispatchers,
        resourceManager = object : ResourceManager {
            override fun getString(resId: Int) = context.getString(resId)
            override fun getString(resId: Int, vararg formatArgs: Any) =
                context.getString(resId, *formatArgs)

            override fun getStringLocalized(resId: Int, language: String) = getString(resId)
            override fun getStringLocalized(
                resId: Int,
                language: String,
                vararg formatArgs: Any
            ) =
                getString(resId, *formatArgs)
        }
    )

    @After
    fun tearDown() {
        appJob.cancel()
        directory.deleteRecursively()
    }

    @Test
    fun sharedImagesKeepOriginalNameAndSuffixInSingleAndBatchExports() {
        val settings = MutableStateFlow(
            SettingsState.Default.copy(
                addOriginalFilename = true,
                addTimestampToFilename = false,
                addSequenceNumber = false,
                filenamePrefix = "",
                filenameSuffix = "Cmp"
            )
        )
        val creator = filenameCreator(settings)
        listOf(
            "The Strand",
            "1 The Strand",
            "Date 1 The Strand",
            "_1 The Strand",
            "1+2 The Strand",
            "It doesn't seem to like numbers before The Strand",
            "IMG__1_",
            "20261209_74433AM65_305-4-1a1b - F012589225 - 8a Rugby Rd"
        ).forEach { name ->
            val uri = FileProvider.getUriForFile(
                context,
                context.getString(R.string.file_provider),
                File(directory, "$name.jpg")
            )
            val target = ImageSaveTarget(
                imageInfo = ImageInfo(imageFormat = ImageFormat.Jpg),
                originalUri = uri.toString(),
                sequenceNumber = null,
                data = byteArrayOf()
            )
            val expected = "${name}_Cmp.jpg"
            assertEquals(expected, creator.constructImageFilename(target))
            assertEquals(expected, creator.constructImageFilename(target.copy(sequenceNumber = 2)))
            assertEquals("$name.jpg", creator.constructImageFilename(target, pattern = "\\o.\\e"))
        }
    }

    @Test
    fun singleExportRespectsTimestampAndCustomPattern() {
        val settings = MutableStateFlow(
            SettingsState.Default.copy(
                addOriginalFilename = true,
                addTimestampToFilename = true,
                addSequenceNumber = true,
                filenamePrefix = "",
                filenameSuffix = "Cmp"
            )
        )
        val creator = filenameCreator(settings)
        val target = ImageSaveTarget(
            imageInfo = ImageInfo(imageFormat = ImageFormat.Jpg),
            originalUri = File(directory, "_1 The Strand.jpg").toUri().toString(),
            sequenceNumber = null,
            data = byteArrayOf()
        )

        val filename = creator.constructImageFilename(target)
        val expected = Regex("""_1 The Strand\d{4}-\d\d-\d\d_\d\d-\d\d-\d\d_\d{4}_Cmp\.jpg""")
        assertTrue(filename, filename.matches(expected))

        assertEquals(
            "_1 The Strand[2]_Cmp.jpg",
            creator.constructImageFilename(target.copy(sequenceNumber = 2))
        )

        settings.value = settings.value.copy(filenamePattern = "\\o_\\s.\\e")
        assertEquals("_1 The Strand_Cmp.jpg", creator.constructImageFilename(target))
        assertEquals(
            "_1 The Strand_XX.jpg",
            creator.constructImageFilename(target, pattern = "\\o_\\r{2:[X]}.\\e")
        )
    }

    @Test
    fun originalFilenameKeepsDotsAndExistingNumberWhenSequenceIsDisabled() {
        val settings = MutableStateFlow(
            SettingsState.Default.copy(
                addOriginalFilename = true,
                addSequenceNumber = false,
                addSizeInFilename = false,
                addTimestampToFilename = false,
                addPresetInfoToFilename = false,
                addImageScaleModeInfoToFilename = false,
                filenamePrefix = "",
                filenameSuffix = "",
                filenamePattern = null,
                filenameBehavior = FilenameBehavior.None()
            )
        )
        val creator = filenameCreator(settings)
        val target = ImageSaveTarget(
            imageInfo = ImageInfo(width = 16, height = 12, imageFormat = ImageFormat.Jpg),
            originalUri = File(directory, "Инструкция.RAW-01.COVER (4).webp").toUri().toString(),
            sequenceNumber = 3,
            data = byteArrayOf()
        )

        assertEquals("Инструкция.RAW-01.COVER (4).jpg", creator.constructImageFilename(target))
        assertEquals(
            "Инструкция.RAW-01.COVER (4).jpg",
            creator.constructImageFilename(target, pattern = "\\o")
        )
        assertEquals(
            "Инструкция.RAW-01.COVER (4).JPG",
            creator.constructImageFilename(target, pattern = "\\o.\\E")
        )
        assertEquals(
            "Инструкция.RAW-01.COVER (4).jpeg",
            creator.constructImageFilename(target, pattern = "\\o.jpeg")
        )
        assertEquals(
            "Инструкция.RAW-01.COVER (4).jpg",
            creator.constructImageFilename(target, pattern = "\\o[\\c{10:2:3}].\\e")
        )
        val nameEndingInExtension = target.copy(
            originalUri = File(directory, "photo.jpg.webp").toUri().toString()
        )
        assertEquals(
            "photo.jpg.jpg",
            creator.constructImageFilename(nameEndingInExtension, pattern = "\\o")
        )

        settings.value = settings.value.copy(addSequenceNumber = true)
        assertEquals("Инструкция.RAW-01.COVER (4)[3].jpg", creator.constructImageFilename(target))
        assertEquals(
            "Инструкция.RAW-01.COVER (4)[014].jpg",
            creator.constructImageFilename(target, pattern = "\\o[\\c{10:2:3}].\\e")
        )
    }

    @Test
    fun savesWithRandomFilenamePatternAndOutputExtension() {
        val settings = MutableStateFlow(
            SettingsState.Default.copy(
                addOriginalFilename = true,
                addSizeInFilename = true,
                addSequenceNumber = true,
                filenameBehavior = FilenameBehavior.None(),
                filenamePattern = "\\o{snake}_\\g_\\c{3}_\\r{9:alnum}-\\r{3:[Я]}"
            )
        )
        val creator = filenameCreator(settings)
        val target = ImageSaveTarget(
            imageInfo = ImageInfo(width = 1920, height = 1080, imageFormat = ImageFormat.Jpg),
            originalUri = File(directory, "Rome/Summer Trip.png").toUri().toString(),
            sequenceNumber = 4,
            data = byteArrayOf()
        )

        val filename = creator.constructImageFilename(target)
        val expected = Regex("""summer_trip_16x9_004_[a-zA-Z0-9]{9}-ЯЯЯ\.jpg""")
        assertTrue(filename, filename.matches(expected))
        assertEquals("Rome_ROME.jpg", creator.constructImageFilename(target, pattern = "\\f_\\F"))

        assertEquals(
            "16x9.jpg",
            creator.constructImageFilename(target.copy(originalUri = ""), pattern = "\\g")
        )

        assertEquals(
            "photo.jpg",
            creator.constructImageFilename(
                target,
                forceNotAddSizeInFilename = true,
                pattern = "photo\\w\\h\\g"
            )
        )

        settings.value = settings.value.copy(
            addOriginalFilename = false,
            addSizeInFilename = false,
            addSequenceNumber = false,
            addTimestampToFilename = false
        )
        assertEquals(
            "ЖЖ.JPG",
            creator.constructImageFilename(
                saveTarget = target,
                pattern = "\\o{snake}\\g\\c{3}\\d{yyyy}\\r{2:[Ж]}.\\E"
            )
        )
    }

    @Test
    fun reportsAllNineOriginalsAcrossFoldersAndResetsForNextBatch() = runBlocking {
        repeat(2) { batchIndex ->
            val count = if (batchIndex == 0) 9 else 1
            KeepAliveService.EMPTY.track {
                repeat(count) { index ->
                    val parent = File(directory, "$batchIndex/${index / 3}").apply { mkdirs() }
                    val original = File(parent, "source_$index.jpg").apply { writeText("original") }
                    val output = File(parent, "saved_$index.jpg").apply { writeText("saved") }
                    deletionHelper.deleteAfterSuccessfulSave(
                        original.toUri().toString(),
                        output.toUri()
                    )
                    assertFalse(original.exists())
                    assertEquals("saved", output.readText())
                    assertNull(withTimeoutOrNull(350) { deletionHelper.events.first() })
                }
            }
            assertEquals(
                FileControllerEvent.OriginalFilesDeleteResult(deleted = count, failed = 0),
                withTimeout(5_000) { deletionHelper.events.first() }
            )
        }
    }

    @Test
    fun reportsCompletedDeletionsWhenBatchIsCancelled() = runBlocking {
        val job = launch {
            KeepAliveService.EMPTY.track {
                repeat(3) { index ->
                    val original =
                        File(directory, "source_$index.jpg").apply { writeText("original") }
                    val output = File(directory, "saved_$index.jpg").apply { writeText("saved") }
                    deletionHelper.deleteAfterSuccessfulSave(
                        original.toUri().toString(),
                        output.toUri()
                    )
                }
                throw CancellationException()
            }
        }
        job.join()
        assertEquals(
            FileControllerEvent.OriginalFilesDeleteResult(deleted = 3, failed = 0),
            withTimeout(5_000) { deletionHelper.events.first() }
        )
    }
}