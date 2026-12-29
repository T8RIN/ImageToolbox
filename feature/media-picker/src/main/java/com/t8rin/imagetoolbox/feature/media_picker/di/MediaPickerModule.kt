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

package com.t8rin.imagetoolbox.feature.media_picker.di

import android.content.Context
import com.t8rin.imagetoolbox.core.domain.coroutines.AppScope
import com.t8rin.imagetoolbox.core.domain.saving.FailureNotifier
import com.t8rin.imagetoolbox.core.domain.saving.StorageProvider
import com.t8rin.imagetoolbox.core.settings.domain.SettingsManager
import com.t8rin.imagetoolbox.feature.media_picker.data.AndroidGalleryIndexScheduler
import com.t8rin.imagetoolbox.feature.media_picker.data.AndroidGalleryOcrRepository
import com.t8rin.imagetoolbox.feature.media_picker.data.AndroidMediaActionsManager
import com.t8rin.imagetoolbox.feature.media_picker.data.AndroidMediaRetriever
import com.t8rin.imagetoolbox.feature.media_picker.data.AndroidSemanticSearchRepository
import com.t8rin.imagetoolbox.feature.media_picker.domain.GalleryIndexScheduler
import com.t8rin.imagetoolbox.feature.media_picker.domain.GalleryOcrRepository
import com.t8rin.imagetoolbox.feature.media_picker.domain.MediaActionsManager
import com.t8rin.imagetoolbox.feature.media_picker.domain.MediaRetriever
import com.t8rin.imagetoolbox.feature.media_picker.domain.SemanticSearchRepository
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import dagger.multibindings.IntoSet
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
internal interface MediaPickerModule {

    @Binds
    fun mediaActionsManager(impl: AndroidMediaActionsManager): MediaActionsManager

    @Binds
    @Singleton
    fun mediaRetriever(
        impl: AndroidMediaRetriever
    ): MediaRetriever

    @Binds
    fun galleryIndexScheduler(
        impl: AndroidGalleryIndexScheduler
    ): GalleryIndexScheduler

    @Binds
    @Singleton
    fun galleryOcrRepository(
        impl: AndroidGalleryOcrRepository
    ): GalleryOcrRepository

    @Binds
    @Singleton
    fun semanticSearchRepository(
        impl: AndroidSemanticSearchRepository
    ): SemanticSearchRepository

    @Binds
    @IntoSet
    fun galleryOcrStorage(impl: GalleryOcrRepository): StorageProvider

    @Binds
    @IntoSet
    fun semanticSearchStorage(impl: SemanticSearchRepository): StorageProvider

    companion object {
        @Provides
        @Singleton
        fun androidGalleryIndexScheduler(
            @ApplicationContext context: Context,
            appScope: AppScope,
            settingsManager: SettingsManager,
            failureNotifier: FailureNotifier,
            semantic: SemanticSearchRepository,
            ocr: GalleryOcrRepository
        ): AndroidGalleryIndexScheduler = AndroidGalleryIndexScheduler(
            context = context,
            appScope = appScope,
            settingsManager = settingsManager,
            failureNotifier = failureNotifier,
            semantic = semantic,
            ocr = ocr
        )
    }

}