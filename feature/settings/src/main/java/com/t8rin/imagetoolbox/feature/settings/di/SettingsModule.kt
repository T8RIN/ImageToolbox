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

package com.t8rin.imagetoolbox.feature.settings.di

import androidx.datastore.core.DataMigration
import androidx.datastore.preferences.core.Preferences
import com.t8rin.imagetoolbox.core.domain.saving.StorageProvider
import com.t8rin.imagetoolbox.core.settings.domain.AutoCacheCleanupUseCase
import com.t8rin.imagetoolbox.core.settings.domain.SettingsInteractor
import com.t8rin.imagetoolbox.core.settings.domain.SettingsManager
import com.t8rin.imagetoolbox.core.settings.domain.SettingsProvider
import com.t8rin.imagetoolbox.feature.settings.data.AndroidSettingsManager
import com.t8rin.imagetoolbox.feature.settings.data.AppBackgroundPhotoImporterImpl
import com.t8rin.imagetoolbox.feature.settings.data.AppThemeRepositoryImpl
import com.t8rin.imagetoolbox.feature.settings.data.AutoCacheCleanupUseCaseImpl
import com.t8rin.imagetoolbox.feature.settings.data.SvgToolsMigration
import com.t8rin.imagetoolbox.feature.settings.data.keys.AppBackgroundPreferencesImpl
import com.t8rin.imagetoolbox.feature.settings.domain.AppBackgroundPhotoImporter
import com.t8rin.imagetoolbox.feature.settings.domain.AppBackgroundPreferences
import com.t8rin.imagetoolbox.feature.settings.domain.AppThemeRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import dagger.multibindings.IntoSet
import javax.inject.Singleton


@Module
@InstallIn(SingletonComponent::class)
internal interface SettingsModule {

    @Binds
    @IntoSet
    fun bindSvgToolsMigration(
        migration: SvgToolsMigration
    ): DataMigration<Preferences>

    @Singleton
    @Binds
    fun provideSettingsManager(
        repository: AndroidSettingsManager
    ): SettingsManager

    @Binds
    @IntoSet
    fun settingsStorage(impl: SettingsManager): StorageProvider

    @Singleton
    @Binds
    fun provideSettingsProvider(
        repository: SettingsManager
    ): SettingsProvider

    @Singleton
    @Binds
    fun provideSettingsInteractor(
        repository: SettingsManager
    ): SettingsInteractor

    @Singleton
    @Binds
    fun bindAppBackgroundPreferences(
        impl: AppBackgroundPreferencesImpl
    ): AppBackgroundPreferences

    @Singleton
    @Binds
    fun bindAppThemeRepository(
        impl: AppThemeRepositoryImpl
    ): AppThemeRepository

    @Binds
    fun bindAppBackgroundPhotoImporter(
        impl: AppBackgroundPhotoImporterImpl
    ): AppBackgroundPhotoImporter

    @Singleton
    @Binds
    fun useCase(
        impl: AutoCacheCleanupUseCaseImpl
    ): AutoCacheCleanupUseCase

}