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
    alias(libs.plugins.image.toolbox.hilt)
}

android.namespace = "com.t8rin.imagetoolbox.core.data"

dependencies {
    api(libs.coil)
    implementation(libs.coil.network.ktor3)
    api(libs.ktor.client.okhttp)
    api(libs.ktor.client.logging)
    implementation(libs.coil.gif)
    implementation(libs.coil.video)
    implementation(libs.coil.svg)
    implementation(libs.coil.resvg)
    implementation(libs.trickle)

    implementation(libs.androidx.compose.ui.graphics)

    api(libs.androidx.datastore.preferences)
    api(libs.androidx.datastore.core)

    implementation(libs.awxkee.avifCoder)
    implementation(libs.awxkee.jxlCoder)
    implementation(libs.awxkee.jixelCoder)

    implementation(libs.toolbox.openCv)
    implementation(libs.awxkee.aire)
    implementation(libs.awxkee.jpegliCoder)

    implementation(libs.moshi.kotlin)
    implementation(libs.moshi.adapters)

    api(libs.androidx.documentfile)

    implementation(libs.toolbox.gifConverter)
    implementation(projects.lib.exif)
    implementation(libs.toolbox.rawCoder)
    implementation(projects.lib.tiffCoder)
    implementation(libs.toolbox.qoiCoder)
    implementation(libs.toolbox.jp2decoder)
    implementation(projects.lib.awebp)
    implementation(projects.lib.psd)
    implementation(projects.lib.apng)
    implementation(libs.toolbox.djvuCoder)
    implementation(libs.pdfbox)

    implementation(projects.core.domain)
    implementation(projects.core.resources)

    implementation(projects.core.filters)

    implementation(projects.core.settings)
    implementation(projects.core.di)
    api(projects.core.utils)
}
