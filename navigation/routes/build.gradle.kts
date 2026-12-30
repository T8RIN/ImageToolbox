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

plugins {
    alias(libs.plugins.image.toolbox.library)
}

val sharedFeatures = rootProject.project(":feature").childProjects.values.filter {
    evaluationDependsOn(it.path).pluginManager.hasPlugin("image.toolbox.shared.feature")
}

android {
    namespace = "com.t8rin.imagetoolbox.navigation.routes"

    sourceSets.named("main") {
        kotlin.directories.addAll(sharedFeatures.map { it.file("routes").path })
    }
}

dependencies {
    api(projects.core.navigation)
    api(projects.core.settings)

    implementation(projects.core.games)
    implementation(projects.core.resources)
    implementation(projects.core.utils)
    implementation(projects.lib.palette)
    implementation(libs.kotlinx.serialization.json)
}