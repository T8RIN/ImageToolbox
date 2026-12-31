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

import com.android.build.api.dsl.LibraryExtension
import com.android.build.gradle.internal.scope.InternalArtifactType
import com.android.build.gradle.tasks.MergeResources
import com.t8rin.imagetoolbox.CompressReleaseResourcesTask
import com.t8rin.imagetoolbox.GenerateHelpResourcesTask
import com.t8rin.imagetoolbox.PackStringsTask

plugins {
    alias(libs.plugins.image.toolbox.library)
    alias(libs.plugins.image.toolbox.compose)
}

val helpResourcesDirectory = layout.buildDirectory.dir("generated/helpResources/res")
val generateHelpResources = tasks.register<GenerateHelpResourcesTask>("generateHelpResources") {
    description = "Generates localized string tables from Weblate strings."
    sourceDirectory.set(layout.projectDirectory.dir("src/main/res"))
    outputDirectory.set(helpResourcesDirectory)
    markersFile.set(layout.buildDirectory.file("generated/helpResources/markers.properties"))
}

androidComponents.onVariants { variant ->
    val variantName = variant.name.replaceFirstChar(Char::uppercase)
    val packStrings = tasks.register<PackStringsTask>("pack${variantName}Strings") {
        sourceDirectory.set(
            tasks.named<MergeResources>("package${variantName}Resources").flatMap { it.outputDir }
        )
        markersFile.set(generateHelpResources.flatMap { it.markersFile })
    }

    // Studio and Lint need the original strings. Only packaged resources use markers.
    variant.artifacts.use(packStrings)
        .wiredWith(PackStringsTask::outputDirectory)
        .toCreate(InternalArtifactType.PACKAGED_RES)
}

androidComponents.onVariants(androidComponents.selector().withBuildType("release")) { variant ->
    val compressResources = tasks.register<CompressReleaseResourcesTask>(
        "compress${variant.name.replaceFirstChar(Char::uppercase)}Resources"
    ) {
        description = "Compresses localized texts and the PDF font for ${variant.name}."
        sourceDirectory.set(generateHelpResources.flatMap { it.outputDirectory })
        pdfFont.set(layout.projectDirectory.file("src/main/res/raw/image_toolbox_universal_bold.xz"))
        outputDirectory.set(layout.buildDirectory.dir("generated/compressedResources/${variant.name}"))
    }
    variant.sources.res?.addGeneratedSourceDirectory(
        compressResources,
        CompressReleaseResourcesTask::outputDirectory
    )
}

extensions.configure<LibraryExtension> {
    namespace = "com.t8rin.imagetoolbox.core.resources"

    defaultConfig.vectorDrawables.useSupportLibrary = true

    sourceSets.named("main") {
        res.directories.add(helpResourcesDirectory.get().asFile.path)
    }

    buildFeatures {
        buildConfig = true
    }

    buildTypes {
        getByName("release") {
            buildConfigField("String", "VERSION_NAME", "\"${libs.versions.versionName.get()}\"")
            buildConfigField("int", "VERSION_CODE", libs.versions.versionCode.get())
        }
        getByName("debug") {
            buildConfigField("String", "VERSION_NAME", "\"${libs.versions.versionName.get()}\"")
            buildConfigField("int", "VERSION_CODE", libs.versions.versionCode.get())
        }
    }
}

tasks.named("preBuild") {
    dependsOn(generateHelpResources)
}

dependencies {
    implementation(libs.xz)
    implementation(libs.google.material)
    implementation(libs.androidx.appcompat)
    implementation(libs.androidx.splashscreen)
    implementation(libs.kotlinx.collections.immutable)
}