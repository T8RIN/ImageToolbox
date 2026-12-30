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

import org.jetbrains.kotlin.gradle.tasks.KotlinCompile

buildscript {
    repositories {
        gradlePluginPortal()
        google()
        mavenCentral()
        maven { setUrl("https://jitpack.io") }
    }

    dependencies {
        classpath(libs.kotlin.serialization.gradle)
        classpath(libs.ksp.gradle)
        classpath(libs.android.tools.r8)
        classpath(libs.android.tools.gradle)
        classpath(libs.kotlin.gradle)
        classpath(libs.hilt.gradle)
        classpath(libs.google.services.gradle)
        classpath(libs.firebase.crashlytics.gradle)
        classpath(libs.androidx.benchmark.baselineProfile.gradle)
        classpath(libs.detekt.gradle)
        classpath(libs.aboutlibraries.gradle)
        classpath(libs.kotlin.compose.compiler.gradle)
    }
}

allprojects {
    tasks.withType<KotlinCompile>().configureEach {
        compilerOptions.freeCompilerArgs.add("-Xreturn-value-checker=disable")
    }

    dependencies.modules {
        module("androidx.core:core-ktx") {
            replacedBy("androidx.core:core", "Core has included the KTX APIs since 1.19.0")
        }
    }

    configurations.configureEach {
        resolutionStrategy.dependencySubstitution {
            substitute(module("com.caverock:androidsvg-aar:1.4"))
                .using(module("com.github.deckerst:androidsvg:cc9d59a88f"))

            listOf(
                "org.bouncycastle:bcpkix",
                "org.bouncycastle:bcprov",
                "org.bouncycastle:bcutil"
            ).forEach { dependency ->
                substitute(module("${dependency}-jdk15to18"))
                    .using(module("${dependency}-jdk18on:${libs.versions.bouncyCastle.get()}"))
            }
        }
    }
}

tasks.register("clean", Delete::class) {
    delete(rootProject.layout.buildDirectory)
}