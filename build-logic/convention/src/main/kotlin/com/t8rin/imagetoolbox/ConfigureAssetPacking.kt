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

package com.t8rin.imagetoolbox

import com.android.build.api.dsl.LibraryExtension
import com.android.build.api.variant.LibraryAndroidComponentsExtension
import org.gradle.api.Project
import org.gradle.kotlin.dsl.getByType
import org.gradle.kotlin.dsl.register
import java.io.File
import java.nio.file.Files
import java.nio.file.attribute.PosixFilePermissions

private val zipFilePermissions = PosixFilePermissions.fromString("rw-r--r--")

internal fun File.normalizeZipPermissions() {
    if (File.separatorChar == '/') {
        Files.setPosixFilePermissions(toPath(), zipFilePermissions)
    }
}

internal fun Project.configureAssetPacking() {
    when (path) {
        ":lib:collages" -> configureCollageAssets()
        ":lib:neural-tools" -> configureModelAssets()
        ":core:resources" -> configureEmojiAssets()
    }
}

private fun Project.configureCollageAssets() {
    val packCollages = tasks.register<PackCollagesTask>("packCollages") {
        catalog.set(layout.projectDirectory.file("src/main/assets/collages/layouts.xz"))
        outputDirectory.set(layout.buildDirectory.dir("generated/collageAssets"))
    }
    extensions.getByType<LibraryExtension>().sourceSets.named("main") {
        assets.directories.clear()
    }
    extensions.getByType<LibraryAndroidComponentsExtension>().onVariants { variant ->
        variant.sources.assets?.addGeneratedSourceDirectory(
            packCollages,
            PackCollagesTask::outputDirectory
        )
    }
}

private fun Project.configureModelAssets() {
    val packModels = tasks.register<PackModelsTask>("packModels") {
        sourceDirectory.set(layout.projectDirectory.dir("src/main/assets"))
        outputDirectory.set(layout.buildDirectory.dir("generated/modelAssets"))
    }
    extensions.getByType<LibraryExtension>().sourceSets.named("main") {
        assets.directories.clear()
    }
    extensions.getByType<LibraryAndroidComponentsExtension>().onVariants { variant ->
        variant.sources.assets?.addGeneratedSourceDirectory(
            packModels,
            PackModelsTask::outputDirectory
        )
    }
}

private fun Project.configureEmojiAssets() {
    val executable = providers.environmentVariable("PATH").orNull
        ?.split(File.pathSeparator)
        ?.flatMap { directory -> listOf("7zz", "7z", "7z.exe").map { File(directory, it) } }
        ?.firstOrNull { it.isFile && it.canExecute() } ?: return
    val packEmoji = tasks.register<PackEmojiTask>("packEmoji") {
        sourceDirectory.set(layout.projectDirectory.dir("src/main/assets/lottie"))
        outputDirectory.set(layout.buildDirectory.dir("generated/emojiAssets"))
        sevenZip.set(executable)
    }
    val components = extensions.getByType<LibraryAndroidComponentsExtension>()
    components.onVariants(components.selector().withBuildType("release")) { variant ->
        variant.sources.assets?.addGeneratedSourceDirectory(
            packEmoji,
            PackEmojiTask::outputDirectory
        )
    }
}