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

package com.t8rin.imagetoolbox.feature.video_tools.di

import android.graphics.Bitmap
import androidx.annotation.OptIn
import androidx.media3.common.util.UnstableApi
import androidx.media3.transformer.Composition
import com.t8rin.imagetoolbox.feature.video_tools.data.AndroidVideoFilterParamsInteractor
import com.t8rin.imagetoolbox.feature.video_tools.data.AndroidVideoFilterProvider
import com.t8rin.imagetoolbox.feature.video_tools.data.AndroidVideoManager
import com.t8rin.imagetoolbox.feature.video_tools.domain.VideoFilterFactory
import com.t8rin.imagetoolbox.feature.video_tools.domain.VideoFilterParamsInteractor
import com.t8rin.imagetoolbox.feature.video_tools.domain.VideoFilterProvider
import com.t8rin.imagetoolbox.feature.video_tools.domain.VideoManager
import com.t8rin.imagetoolbox.feature.video_tools.presentation.filters.components.model.GeneratedVideoFilterCatalog
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import java.io.File
import javax.inject.Singleton

@OptIn(UnstableApi::class)
@Module
@InstallIn(SingletonComponent::class)
internal interface VideoToolsModule {

    @Singleton
    @Binds
    fun provideVideoFilterParamsInteractor(
        interactor: AndroidVideoFilterParamsInteractor
    ): VideoFilterParamsInteractor

    @Singleton
    @Binds
    fun provideVideoFilterProvider(
        provider: AndroidVideoFilterProvider
    ): VideoFilterProvider<Bitmap>

    @Singleton
    @Binds
    fun provideVideoManager(
        manager: AndroidVideoManager
    ): VideoManager<Bitmap, Composition, File>

    companion object {
        @Singleton
        @Provides
        fun videoFilterFactory(): VideoFilterFactory = GeneratedVideoFilterCatalog
    }
}