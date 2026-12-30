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

package com.t8rin.imagetoolbox.presentation.app_logs.screenLogic

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import com.arkivanov.decompose.ComponentContext
import com.t8rin.imagetoolbox.core.domain.coroutines.DispatchersHolder
import com.t8rin.imagetoolbox.core.domain.image.ShareProvider
import com.t8rin.imagetoolbox.core.domain.utils.runSuspendCatching
import com.t8rin.imagetoolbox.core.domain.utils.smartJob
import com.t8rin.imagetoolbox.core.settings.domain.SettingsManager
import com.t8rin.imagetoolbox.core.ui.utils.BaseComponent
import com.t8rin.imagetoolbox.core.ui.utils.navigation.ScreenComponent
import com.t8rin.imagetoolbox.core.ui.utils.state.update
import com.t8rin.imagetoolbox.presentation.app_logs.AppLogsContent
import com.t8rin.imagetoolbox.presentation.app_logs.AppLogsScreen
import com.t8rin.logger.LogLineReference
import com.t8rin.logger.LogLinesSnapshot
import com.t8rin.logger.Logger
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import kotlinx.coroutines.delay
import kotlinx.coroutines.runInterruptible
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

class AppLogsComponent @AssistedInject constructor(
    @Assisted componentContext: ComponentContext,
    @Assisted val onGoBack: () -> Unit,
    dispatchersHolder: DispatchersHolder,
    private val shareProvider: ShareProvider,
    private val settingsManager: SettingsManager
) : BaseComponent(dispatchersHolder, componentContext), ScreenComponent {

    override val screen get() = AppLogsScreen

    private val snapshot = mutableStateOf(LogLinesSnapshot.Empty)
    private val readMutex = Mutex()

    private val _searchQuery = mutableStateOf("")
    val searchQuery by _searchQuery

    private val _isRefreshing = mutableStateOf(true)
    val isRefreshing by _isRefreshing

    private val _isSearchLoading = mutableStateOf(false)
    val isSearchLoading by _isSearchLoading

    private val _isSendingLogs = mutableStateOf(false)
    val isSendingLogs by _isSendingLogs

    private var refreshJob by smartJob()
    private var searchJob by smartJob()
    private val activeLines: List<LogLineReference>
        get() = snapshot.value.lines

    val linesCount: Int
        get() = activeLines.size

    init {
        refreshLogs()
        observeLogs()
    }

    fun refreshLogs() {
        refreshJob = componentScope.launch {
            _isRefreshing.update { true }
            try {
                syncLogs()
            } finally {
                _isRefreshing.update { false }
            }
        }
    }

    fun updateSearchQuery(query: String) {
        _searchQuery.update { query }
        searchJob = componentScope.launch {
            _isSearchLoading.update { true }
            try {
                delay(400)
                syncLogs()
            } finally {
                if (query == searchQuery) _isSearchLoading.update { false }
            }
        }
    }

    fun lineAtOrNull(index: Int): LogLineReference? {
        val lines = activeLines
        return lines.getOrNull(lines.lastIndex - index)
    }

    fun lineKey(index: Int): String = lineAtOrNull(index)?.key ?: index.toString()

    fun shareLogs() {
        componentScope.launch {
            _isSendingLogs.update { true }
            runSuspendCatching {
                shareProvider.shareUri(
                    uri = settingsManager.createLogsExport(),
                    onComplete = {}
                )
            }
            _isSendingLogs.update { false }
        }
    }

    private fun observeLogs() {
        componentScope.launch {
            while (true) {
                delay(LOG_REFRESH_INTERVAL)
                if (!isRefreshing && !isSearchLoading) {
                    runSuspendCatching { syncLogs() }
                }
            }
        }
    }

    private suspend fun syncLogs() = readMutex.withLock {
        val query = searchQuery.takeUnless(String::isBlank).orEmpty()
        val previous = snapshot.value
        val updated = runInterruptible(ioDispatcher) {
            Logger.readLogLineReferences(previous, query)
        }
        if (query == searchQuery.takeUnless(String::isBlank).orEmpty()) {
            snapshot.value = updated
        }
    }

    @Composable
    override fun Content() = AppLogsContent(this)

    private companion object {
        const val LOG_REFRESH_INTERVAL = 2_000L
    }

}