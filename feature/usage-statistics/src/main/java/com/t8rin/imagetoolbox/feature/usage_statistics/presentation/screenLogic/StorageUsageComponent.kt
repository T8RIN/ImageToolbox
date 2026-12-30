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

package com.t8rin.imagetoolbox.feature.usage_statistics.presentation.screenLogic

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import com.arkivanov.decompose.ComponentContext
import com.t8rin.imagetoolbox.core.domain.coroutines.DispatchersHolder
import com.t8rin.imagetoolbox.core.domain.resource.ResourceManager
import com.t8rin.imagetoolbox.core.domain.saving.FileController
import com.t8rin.imagetoolbox.core.domain.saving.StorageItem
import com.t8rin.imagetoolbox.core.domain.saving.StorageProvider
import com.t8rin.imagetoolbox.core.domain.saving.model.StorageSize
import com.t8rin.imagetoolbox.core.domain.utils.runSuspendCatching
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.core.ui.utils.BaseComponent
import com.t8rin.imagetoolbox.core.ui.utils.helper.AppToastHost
import com.t8rin.imagetoolbox.core.ui.utils.navigation.ScreenComponent
import com.t8rin.imagetoolbox.feature.usage_statistics.presentation.StorageUsageContent
import com.t8rin.imagetoolbox.feature.usage_statistics.presentation.StorageUsageScreen
import dagger.Lazy
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject

class StorageUsageComponent @AssistedInject internal constructor(
    @Assisted componentContext: ComponentContext,
    @Assisted val onGoBack: () -> Unit,
    private val fileController: FileController,
    private val providers: Lazy<Set<@JvmSuppressWildcards StorageProvider>>,
    resourceManager: ResourceManager,
    dispatchersHolder: DispatchersHolder
) : BaseComponent(dispatchersHolder, componentContext), ResourceManager by resourceManager, ScreenComponent {

    override val screen get() = StorageUsageScreen

    class Usage(
        val size: StorageSize,
        val items: Map<StorageItem.Group, List<StorageItem>>
    )

    private val _usage = mutableStateOf<Usage?>(null)
    val usage by _usage

    init {
        refresh()
    }

    private fun refresh() = componentScope.launch(ioDispatcher) {
        val items = providers.get().flatMap { provider ->
            runSuspendCatching { provider.getStorageItems() }
                .onFailure(AppToastHost::showFailureToast)
                .getOrDefault(emptyList())
        }
        val size = fileController.getStorageSize()
        val cache = fileController.getCacheSize()
        val other = size.data - cache - items.sumOf { it.size }
        val allItems = items + listOf(
            StorageItem(
                group = StorageItem.Group.Cache,
                title = getString(R.string.cache),
                size = cache
            ),
            StorageItem(
                group = StorageItem.Group.Other,
                title = getString(R.string.app_name),
                size = size.app
            ),
            StorageItem(
                group = StorageItem.Group.Other,
                title = getString(R.string.storage_other_data),
                size = other
            )
        )

        _usage.value = Usage(
            size = size,
            items = allItems.filter { it.size > 0 }
                .sortedWith(
                    compareByDescending<StorageItem> {
                        it.group == StorageItem.Group.Other && it.delete != null
                    }.thenByDescending { it.size }
                )
                .groupBy { it.group }
        )
    }

    fun delete(item: StorageItem) {
        if (item.group == StorageItem.Group.Cache) {
            fileController.clearCache { refresh() }
            return
        }
        componentScope.launch(ioDispatcher) {
            runSuspendCatching { item.delete?.invoke() }
                .onFailure(AppToastHost::showFailureToast)
            refresh()
        }
    }

    @Composable
    override fun Content() = StorageUsageContent(this)
}