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

import com.t8rin.imagetoolbox.implementation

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
    alias(libs.plugins.image.toolbox.compose)
}

android.namespace = "com.t8rin.imagetoolbox.core.ui"

dependencies {
    ksp(projects.core.ksp)
    api(projects.core.resources)
    api(projects.core.domain)
    api(projects.core.utils)
    implementation(projects.core.di)
    implementation(projects.core.settings)
    implementation(projects.core.games)

    implementation(libs.dotlottie.android)
    implementation(libs.compose.highlight)

    // Navigation
    api(libs.decompose.core)
    api(libs.decompose.compose)

    //AndroidX
    api(libs.androidx.activity.compose)
    api(libs.androidx.splashscreen)
    api(libs.androidx.appcompat)
    api(libs.androidx.documentfile)
    api(libs.androidx.graphics.path)

    //Konfetti
    api(libs.konfetti.compose)

    //Coil
    api(libs.coil.compose)
    api(libs.ktor.client.okhttp)

    //Modules
    api(projects.lib.dynamicTheme)
    api(projects.lib.colors)
    api(projects.lib.gesture)
    api(projects.lib.image)
    api(projects.lib.modalsheet)
    api(projects.lib.zoomable)
    api(projects.lib.snowfall)
    implementation(projects.lib.cropper)
    implementation(projects.lib.palette)
    api(projects.lib.histogram)
    implementation(projects.lib.tiffCoder)
    implementation(projects.lib.exif)
    implementation(libs.toolbox.jp2decoder)
    implementation(libs.toolbox.djvuCoder)

    api(libs.reorderable)

    api(libs.shadowGadgets)
    api(libs.shadowsPlus)

    api(libs.kotlinx.collections.immutable)

    api(projects.lib.fadingEdges)
    api(libs.scrollbar)

    implementation(libs.androidx.datastore.preferences)
    implementation(libs.androidx.datastore.core)
    api(libs.google.material)

    "marketImplementation"(platform(libs.firebase.bom))
    "marketImplementation"(libs.firebase.crashlytics)
    "marketImplementation"(libs.firebase.analytics)
    "marketImplementation"(libs.google.play.review)
    "marketImplementation"(libs.google.play.app.update)

    "marketImplementation"(libs.kotlinx.coroutines.play.services)
    "marketImplementation"(libs.mlkit.document.scanner)
    implementation(projects.lib.documentscanner)

    "marketImplementation"(libs.quickie.bundled)
    "fossImplementation"(libs.quickie.foss)
    implementation(libs.zxing.core)

    implementation(projects.lib.qrose)

    implementation(libs.jsoup)

    api(libs.backdrop)
    api(libs.capsule)
    api(libs.squircle.shape)

    api(projects.lib.evaluator)

    api(libs.flinger)
}