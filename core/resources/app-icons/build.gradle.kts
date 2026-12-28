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

import com.t8rin.imagetoolbox.GenerateAppIconsTask

plugins {
    id("image.toolbox.library")
}

val icons = layout.projectDirectory.dir("src/main/icons")
val appIconsDirectory = layout.buildDirectory.dir("generated/appIcons/res")
val generateAppIcons = tasks.register<GenerateAppIconsTask>("generateAppIcons") {
    description = "Generates adaptive and themed launcher icons."
    sourceDirectory.set(icons)
    outputDirectory.set(appIconsDirectory)
}

android {
    namespace = "com.t8rin.imagetoolbox.core.resources.app_icons"

    sourceSets.named("main") {
        res.directories.add(appIconsDirectory.get().asFile.path)
        res.directories.addAll(
            icons.asFile.listFiles().orEmpty()
                .filter { it.isDirectory && it.name != "common" }
                .map(File::getPath)
        )
    }
}

tasks.named("preBuild") {
    dependsOn(generateAppIcons)
}

dependencies {
    implementation(projects.core.resources)
}