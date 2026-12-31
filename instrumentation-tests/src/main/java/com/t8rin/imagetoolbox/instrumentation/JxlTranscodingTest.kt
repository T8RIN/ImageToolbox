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

import android.content.ContentUris
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.graphics.Gainmap
import android.net.Uri
import android.provider.MediaStore
import androidx.core.graphics.createBitmap
import androidx.core.net.toUri
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.filters.SdkSuppress
import androidx.test.platform.app.InstrumentationRegistry
import com.arkivanov.decompose.DefaultComponentContext
import com.arkivanov.essenty.lifecycle.LifecycleRegistry
import com.arkivanov.essenty.lifecycle.destroy
import com.arkivanov.essenty.lifecycle.resume
import com.t8rin.imagetoolbox.core.di.entryPoint
import com.t8rin.imagetoolbox.core.settings.di.SettingsStateEntryPoint
import com.t8rin.imagetoolbox.core.settings.domain.model.CopyToClipboardMode
import com.t8rin.imagetoolbox.core.settings.domain.model.FilenameBehavior
import com.t8rin.imagetoolbox.core.ui.utils.navigation.ScreenRegistryEntryPoint
import com.t8rin.imagetoolbox.feature.jxl_tools.presentation.JxlToolsScreen
import com.t8rin.imagetoolbox.feature.jxl_tools.presentation.screenLogic.JxlToolsComponent
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.io.ByteArrayOutputStream
import java.io.File

@RunWith(AndroidJUnit4::class)
@SdkSuppress(minSdkVersion = 33)
class JxlTranscodingTest {

    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val context = instrumentation.targetContext
    private val resolver = context.contentResolver
    private val collection = MediaStore.Files.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
    private val settings = context.entryPoint<SettingsStateEntryPoint>().settingsManager
    private val registry = context.entryPoint<ScreenRegistryEntryPoint>().screenRegistry

    @Test
    fun jpegWithMetadataRoundTripsByteForByte() = runBlocking {
        val jpeg = instrumentation.context.assets.open("metadata_round_trip/rich.jpeg").use {
            it.readBytes()
        }
        assertRoundTrip(jpeg)
    }

    @Test
    @SdkSuppress(minSdkVersion = 34)
    fun ultraHdrJpegRoundTripsByteForByte() = runBlocking {
        val bitmap = createBitmap(96, 72).apply { eraseColor(Color.RED) }
        val contents = createBitmap(24, 18).apply { eraseColor(Color.GRAY) }
        val jpeg = try {
            bitmap.gainmap = Gainmap(contents).apply {
                setRatioMax(3f, 3.5f, 4f)
                displayRatioForFullHdr = 4f
            }
            ByteArrayOutputStream().use { output ->
                assertTrue(bitmap.compress(Bitmap.CompressFormat.JPEG, 95, output))
                output.toByteArray()
            }
        } finally {
            bitmap.recycle()
            contents.recycle()
        }
        val decoded = checkNotNull(BitmapFactory.decodeByteArray(jpeg, 0, jpeg.size))
        try {
            assertTrue(decoded.hasGainmap())
        } finally {
            decoded.gainmap?.gainmapContents?.recycle()
            decoded.recycle()
        }
        assertRoundTrip(jpeg)
    }

    private suspend fun assertRoundTrip(jpeg: ByteArray) {
        val previous = settings.getSettingsState()
        val source = File.createTempFile("jxl-test-", ".jpg", context.cacheDir)
        val name = source.nameWithoutExtension
        try {
            source.writeBytes(jpeg)
            settings.setFilenamePattern(name)
            settings.setSaveFolderUri(null)
            settings.setCopyToClipboardMode(CopyToClipboardMode.Disabled)
            if (previous.saveToOriginalFolder) settings.toggleSaveToOriginalFolder()
            if (previous.deleteOriginalsAfterSave) settings.toggleDeleteOriginalsAfterSave()
            if (previous.filenameBehavior !is FilenameBehavior.None) {
                settings.setChecksumTypeForFilename(null)
            }
            await {
                val state = settings.settingsState.value
                state.filenamePattern == name && state.saveFolderUri.isNullOrEmpty() &&
                        state.copyToClipboardMode == CopyToClipboardMode.Disabled &&
                        !state.saveToOriginalFolder && !state.deleteOriginalsAfterSave &&
                        state.filenameBehavior is FilenameBehavior.None
            }

            val jxl = save(JxlToolsScreen.Type.JpegToJxl(listOf(source.toUri())), "$name.jxl")
            val restored = save(JxlToolsScreen.Type.JxlToJpeg(listOf(jxl)), "$name.jpg")
            assertArrayEquals(jpeg, resolver.openInputStream(restored)?.use { it.readBytes() })
        } finally {
            source.delete()
            resolver.delete(
                collection,
                "${MediaStore.MediaColumns.DISPLAY_NAME} IN (?, ?)",
                arrayOf("$name.jxl", "$name.jpg")
            )
            settings.setFilenamePattern(previous.filenamePattern)
            settings.setSaveFolderUri(previous.saveFolderUri)
            settings.setCopyToClipboardMode(previous.copyToClipboardMode)
            if (previous.saveToOriginalFolder) settings.toggleSaveToOriginalFolder()
            if (previous.deleteOriginalsAfterSave) settings.toggleDeleteOriginalsAfterSave()
            when (val behavior = previous.filenameBehavior) {
                is FilenameBehavior.Checksum -> settings.setChecksumTypeForFilename(behavior.hashingType)
                is FilenameBehavior.Overwrite -> settings.toggleOverwriteFiles()
                is FilenameBehavior.Random -> settings.toggleRandomizeFilename()
                is FilenameBehavior.None -> Unit
            }
        }
    }

    private suspend fun save(type: JxlToolsScreen.Type, filename: String): Uri {
        withContext(Dispatchers.Main) {
            val lifecycle = LifecycleRegistry()
            lifecycle.resume()
            try {
                val component = registry.createChild(
                    screen = JxlToolsScreen(),
                    host = testProxy { method, _ -> error(method) },
                    componentContext = DefaultComponentContext(lifecycle)
                ) as JxlToolsComponent
                component.setType(type)
                component.save(null)
                await { component.left == 1 && !component.isSaving }
                assertEquals(1, component.done)
            } finally {
                lifecycle.destroy()
            }
        }
        return checkNotNull(
            resolver.query(
                collection,
                arrayOf(MediaStore.MediaColumns._ID),
                "${MediaStore.MediaColumns.DISPLAY_NAME} = ?",
                arrayOf(filename),
                null
            )
        ).use { cursor ->
            assertEquals(filename, 1, cursor.count)
            check(cursor.moveToFirst())
            ContentUris.withAppendedId(collection, cursor.getLong(0))
        }
    }
}