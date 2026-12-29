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

package com.t8rin.imagetoolbox.feature.assistant.di

import com.t8rin.imagetoolbox.core.domain.saving.StorageProvider
import com.t8rin.imagetoolbox.feature.assistant.data.AndroidAssistantConversationStore
import com.t8rin.imagetoolbox.feature.assistant.data.AndroidAssistantGallerySearch
import com.t8rin.imagetoolbox.feature.assistant.data.AndroidAssistantKnowledge
import com.t8rin.imagetoolbox.feature.assistant.data.AndroidAssistantRepository
import com.t8rin.imagetoolbox.feature.assistant.domain.AssistantConversationStore
import com.t8rin.imagetoolbox.feature.assistant.domain.AssistantGallerySearch
import com.t8rin.imagetoolbox.feature.assistant.domain.AssistantKnowledge
import com.t8rin.imagetoolbox.feature.assistant.domain.AssistantRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import dagger.multibindings.IntoSet
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
internal interface AssistantModule {
    @Binds
    @Singleton
    fun repository(impl: AndroidAssistantRepository): AssistantRepository

    @Binds
    @IntoSet
    fun assistantStorage(impl: AssistantRepository): StorageProvider

    @Binds
    @Singleton
    fun knowledge(impl: AndroidAssistantKnowledge): AssistantKnowledge

    @Binds
    @Singleton
    fun conversationStore(impl: AndroidAssistantConversationStore): AssistantConversationStore

    @Binds
    @Singleton
    fun gallerySearch(impl: AndroidAssistantGallerySearch): AssistantGallerySearch
}