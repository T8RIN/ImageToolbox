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

@file:Suppress("UnstableApiUsage")

import com.android.build.api.artifact.SingleArtifact
import com.android.build.api.instrumentation.InstrumentationScope
import com.t8rin.imagetoolbox.NativeLibrariesVisitorFactory
import com.t8rin.imagetoolbox.OptimizeReleaseApksTask

plugins {
    alias(libs.plugins.image.toolbox.application)
    alias(libs.plugins.image.toolbox.hilt)
    id("androidx.baselineprofile")
}

android {
    val supportedAbi = arrayOf("armeabi-v7a", "arm64-v8a", "x86_64")

    namespace = "com.t8rin.imagetoolbox"
    ndkVersion = libs.versions.ndk.get()

    defaultConfig {
        vectorDrawables.useSupportLibrary = true

        //Maintained for compatibility with old version
        applicationId = "ru.tech.imageresizershrinker"

        versionCode = libs.versions.versionCode.get().toIntOrNull()
        versionName = System.getenv("VERSION_NAME") ?: libs.versions.versionName.get()

        ndk {
            abiFilters.clear()
            //noinspection ChromeOsAbiSupport
            abiFilters += supportedAbi.toSet()
        }
    }

    androidResources {
        generateLocaleConfig = true
        localeFilters += "en"
        val resources = rootProject.file("core/resources/src/main/res")
        for (directory in resources.listFiles().orEmpty()) {
            if (directory.name.startsWith("values-") && directory.resolve("strings.xml").isFile) {
                localeFilters += directory.name.removePrefix("values-")
            }
        }
    }

    flavorDimensions += "app"

    productFlavors {
        create("foss") {
            dimension = "app"
            versionNameSuffix = "-foss"
            extra.set("gmsEnabled", false)
        }
        create("market") {
            dimension = "app"
            extra.set("gmsEnabled", true)
        }
    }

    buildTypes {
        debug {
            applicationIdSuffix = ".debug"
            resValue("string", "app_launcher_name", "Image Toolbox DEBUG")
            resValue("string", "file_provider", "com.t8rin.imagetoolbox.fileprovider.debug")
        }
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
            resValue("string", "app_launcher_name", "Image Toolbox")
            resValue("string", "file_provider", "com.t8rin.imagetoolbox.fileprovider")
        }
        create("benchmark") {
            initWith(buildTypes.getByName("release"))
            signingConfig = signingConfigs.getByName("debug")
            matchingFallbacks += listOf("release")
        }
    }

    splits {
        abi {
            // Detect app bundle and conditionally disable split abis
            // This is needed due to a "Sequence contains more than one matching element" error
            // present since AGP 8.9.0, for more info see:
            // https://issuetracker.google.com/issues/402800800

            // AppBundle tasks usually contain "bundle" in their name
            //noinspection WrongGradleMethod
            val isBuildingBundle =
                gradle.startParameter.taskNames.any { it.lowercase().contains("bundle") }

            // Disable split abis when building appBundle
            isEnable = !isBuildingBundle
            reset()
            //noinspection ChromeOsAbiSupport
            include(*supportedAbi)
            isUniversalApk = true
        }
    }

    lint {
        disable += "Instantiatable"
    }

    packaging {
        jniLibs {
            keepDebugSymbols.add("**/*.so")
            pickFirsts.add("lib/*/libcoder.so")
            pickFirsts.add("**/libdatstore_shared_counter.so")
            excludes.add("**/libtiffconverter.so")
            useLegacyPackaging = true
        }
        resources {
            excludes += "META-INF/"
            excludes += "META-INF/LICENSE.md"
            excludes += "kotlin/"
            excludes += "org/"
            excludes += ".properties"
            excludes += ".bin"
            excludes += "META-INF/versions/9/OSGI-INF/MANIFEST.MF"
        }
    }

    buildFeatures {
        resValues = true
    }
}

base {
    archivesName = "image-toolbox-${android.defaultConfig.versionName}"
}

aboutLibraries {
    export.excludeFields.addAll("generated")
}

dependencies {
    debugImplementation(libs.androidx.compose.ui.test.manifest)
    baselineProfile(project(":benchmark"))

    rootProject.project(":feature").childProjects.keys
        .sorted()
        .forEach { implementation(project(":feature:$it")) }

    implementation(projects.lib.opencvTools)
    implementation(projects.lib.neuralTools)
    implementation(projects.lib.collages)

    implementation(libs.bouncycastle.pkix)
    implementation(libs.bouncycastle.provider)
    implementation(libs.pdfbox)

    implementation(libs.quickie.foss)
}

baselineProfile {
    automaticGenerationDuringBuild = false
    dexLayoutOptimization = true
    mergeIntoMain = true
}

androidComponents {
    val sevenZipExecutable = providers.environmentVariable("PATH").map { path ->
        path.split(File.pathSeparator)
            .flatMap { directory ->
                listOf("7zz", "7z", "7z.exe").map { File(directory, it) }
            }
            .firstOrNull { it.isFile && it.canExecute() }
    }

    onVariants { variant ->
        variant.sources.manifests.addStaticManifestFile("src/main/AppIconsManifest.xml")
        if (variant.flavorName == "market" && providers.gradleProperty("playStore").isPresent) {
            variant.sources.manifests.addStaticManifestFile("src/market/PlayStoreManifest.xml")
        }
    }

    onVariants(selector().withBuildType("release")) { variant ->
        variant.instrumentation.transformClassesWith(
            NativeLibrariesVisitorFactory::class.java,
            InstrumentationScope.ALL
        ) {}
        variant.packaging.jniLibs.keepDebugSymbols.set(emptySet())
        // R8 removes the phonetic encoders and certificate path reviewers, but leaves their data.
        variant.packaging.resources.excludes.addAll(
            "org/apache/commons/codec/language/bm/*.txt",
            "org/apache/commons/codec/language/dmrules.txt",
            "org/bouncycastle/pkix/CertPathReviewerMessages*.properties",
            "org/bouncycastle/x509/CertPathReviewerMessages*.properties"
        )

        val buildToolsVersion = android.buildToolsVersion
        val extension = if (System.getProperty("os.name").startsWith("Windows")) ".exe" else ""

        val optimizeApks = tasks.register<OptimizeReleaseApksTask>(
            "optimize${variant.name.replaceFirstChar(Char::uppercase)}Apks"
        ) {
            description = "Compresses and aligns unsigned ${variant.name} APKs before signing."
            sevenZip.fileProvider(sevenZipExecutable)
            zipalign.set(
                sdkComponents.sdkDirectory.map { sdk ->
                    sdk.file("build-tools/$buildToolsVersion/zipalign$extension")
                }
            )
            readElf.fileProvider(
                sdkComponents.ndkDirectory.map { ndk ->
                    ndk.dir("toolchains/llvm/prebuilt").asFile.listFiles().orEmpty()
                        .single { it.isDirectory }
                        .resolve("bin/llvm-readelf$extension")
                }
            )
            outputDirectory.set(layout.buildDirectory.dir("outputs/apk/${variant.flavorName}/release"))
        }
        val request = variant.artifacts.use(optimizeApks)
            .wiredWithDirectories(
                OptimizeReleaseApksTask::inputDirectory,
                OptimizeReleaseApksTask::outputDirectory
            )
            .toTransformMany(SingleArtifact.APK)
        optimizeApks.configure { transformationRequest.set(request) }
    }

    beforeVariants(selector().all()) { variantBuilder ->
        val flavorName = variantBuilder.productFlavors.firstOrNull()?.second.orEmpty()
        val flavorCap = flavorName.replaceFirstChar(Char::uppercase)

        val gmsEnabled = android.productFlavors
            .findByName(flavorName)
            ?.extra
            ?.get("gmsEnabled") == true

        tasks.configureEach {
            val isTargetTask = listOf("GoogleServices", "Crashlytics").any { marker ->
                name.contains(marker)
            } && name.contains(flavorCap)

            if (isTargetTask) {
                enabled = gmsEnabled
            }
        }
    }
}
