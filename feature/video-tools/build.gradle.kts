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

android.namespace = "com.t8rin.imagetoolbox.feature.video_tools"

dependencies {
    implementation(projects.feature.watermarking)
    implementation(projects.feature.pickColor)
    implementation(projects.feature.compare)
    implementation(projects.feature.filters)
    implementation(projects.lib.opencvTools)
    implementation(libs.coil.video)
    implementation(libs.toolbox.gpuimage)
    implementation(libs.trickle)
    implementation(projects.core.filters)
    implementation(projects.core.ksp)
    implementation(projects.lib.cropper)
    implementation(projects.lib.curves)
    implementation(projects.lib.apng)
    implementation(projects.lib.awebp)
    implementation(projects.lib.exif)
    implementation(projects.lib.gifConverter)
    implementation(libs.awxkee.aire)
    implementation(libs.awxkee.jxlCoder)
    implementation(libs.androidx.media3.exoplayer)
    implementation(libs.androidx.media3.transformer)
    implementation(libs.androidx.media3.effect)
    implementation(libs.androidx.media3.muxer)
    implementation(libs.androidx.media3.extractor)
    implementation(libs.androidx.media3.inspector.frame)
    implementation(libs.androidx.media3.inspector)

    testImplementation(testFixtures(projects.core.data))
}