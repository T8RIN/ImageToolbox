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
    alias(libs.plugins.image.toolbox.shared.feature)
    alias(libs.plugins.image.toolbox.hilt)
    alias(libs.plugins.image.toolbox.compose)
}

android.namespace = "com.t8rin.imagetoolbox.feature.assistant"

dependencies {
    implementation(projects.core.games)
    implementation(libs.commonmark)
    implementation(libs.snowball.stemmer)
    implementation(libs.kotlinx.serialization.json)
    implementation(projects.feature.mediaPicker)
    implementation(projects.feature.help)
    implementation(projects.core.filters)
    implementation(projects.lib.neuralTools)

    androidTestImplementation(projects.feature.aiTools)
    androidTestImplementation(projects.feature.apngTools)
    androidTestImplementation(projects.feature.checksumTools)
    androidTestImplementation(projects.feature.codePreview)
    androidTestImplementation(projects.feature.compare)
    androidTestImplementation(projects.feature.compressionLab)
    androidTestImplementation(projects.feature.deleteExif)
    androidTestImplementation(projects.feature.editExif)
    androidTestImplementation(projects.feature.eraseBackground)
    androidTestImplementation(projects.feature.formatConversion)
    androidTestImplementation(projects.feature.gifTools)
    androidTestImplementation(projects.feature.imageStitch)
    androidTestImplementation(projects.feature.jxlTools)
    androidTestImplementation(projects.feature.svgTools)
    androidTestImplementation(projects.feature.textureGeneration)
    androidTestImplementation(projects.feature.tiffTools)
    androidTestImplementation(projects.feature.webpTools)
}
