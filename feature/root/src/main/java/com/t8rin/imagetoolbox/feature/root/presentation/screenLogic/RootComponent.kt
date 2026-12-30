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

package com.t8rin.imagetoolbox.feature.root.presentation.screenLogic

import android.content.Intent
import android.net.Uri
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import com.arkivanov.decompose.ComponentContext
import com.arkivanov.decompose.childContext
import com.arkivanov.decompose.router.stack.ChildStack
import com.arkivanov.decompose.router.stack.StackNavigation
import com.arkivanov.decompose.router.stack.childStack
import com.arkivanov.decompose.router.stack.items
import com.arkivanov.decompose.router.stack.navigate
import com.arkivanov.decompose.router.stack.pop
import com.arkivanov.decompose.router.stack.pushNew
import com.arkivanov.decompose.value.MutableValue
import com.arkivanov.decompose.value.Value
import com.arkivanov.essenty.lifecycle.doOnDestroy
import com.t8rin.imagetoolbox.core.domain.APP_CHANGELOG
import com.t8rin.imagetoolbox.core.domain.coroutines.DispatchersHolder
import com.t8rin.imagetoolbox.core.domain.history.AppHistoryRepository
import com.t8rin.imagetoolbox.core.domain.model.ExtraDataType
import com.t8rin.imagetoolbox.core.domain.model.ImageModel
import com.t8rin.imagetoolbox.core.domain.remote.AnalyticsManager
import com.t8rin.imagetoolbox.core.domain.resource.ResourceManager
import com.t8rin.imagetoolbox.core.domain.saving.FileControllerEventEmitter
import com.t8rin.imagetoolbox.core.domain.saving.KeepAliveService
import com.t8rin.imagetoolbox.core.domain.utils.smartJob
import com.t8rin.imagetoolbox.core.filters.domain.FilterParamsInteractor
import com.t8rin.imagetoolbox.core.resources.Icons
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.core.resources.icons.AutoFixHigh
import com.t8rin.imagetoolbox.core.resources.icons.DownloadOff
import com.t8rin.imagetoolbox.core.settings.domain.AutoCacheCleanupUseCase
import com.t8rin.imagetoolbox.core.settings.domain.SettingsManager
import com.t8rin.imagetoolbox.core.settings.domain.model.BackupProgress
import com.t8rin.imagetoolbox.core.settings.domain.model.SettingsState
import com.t8rin.imagetoolbox.core.ui.utils.BaseComponent
import com.t8rin.imagetoolbox.core.ui.utils.helper.AppToastHost
import com.t8rin.imagetoolbox.core.ui.utils.navigation.Screen
import com.t8rin.imagetoolbox.core.ui.utils.navigation.ScreenComponent
import com.t8rin.imagetoolbox.core.ui.utils.navigation.ScreenHost
import com.t8rin.imagetoolbox.core.ui.utils.navigation.ScreenRegistry
import com.t8rin.imagetoolbox.core.ui.utils.state.update
import com.t8rin.imagetoolbox.core.utils.parseChangelog
import com.t8rin.imagetoolbox.core.utils.toImageModel
import com.t8rin.imagetoolbox.feature.main.presentation.MainScreen
import com.t8rin.imagetoolbox.feature.root.presentation.components.utils.BackEventObserver
import com.t8rin.imagetoolbox.feature.root.presentation.handleDeeplinks
import com.t8rin.imagetoolbox.feature.settings.presentation.SettingsCategoryScreen
import com.t8rin.imagetoolbox.feature.settings.presentation.SettingsScreen
import com.t8rin.imagetoolbox.feature.settings.presentation.model.description
import com.t8rin.imagetoolbox.feature.settings.presentation.screenLogic.SettingsComponent
import com.t8rin.logger.makeLog
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import io.ktor.client.HttpClient
import io.ktor.client.request.get
import io.ktor.client.statement.bodyAsChannel
import io.ktor.utils.io.jvm.javaio.toInputStream
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.withContext

class RootComponent @AssistedInject internal constructor(
    @Assisted componentContext: ComponentContext,
    @Assisted initialSettingsState: SettingsState,
    private val settingsManager: SettingsManager,
    private val screenRegistry: ScreenRegistry,
    private val analyticsManager: AnalyticsManager,
    private val client: HttpClient,
    private val filterParamsInteractor: FilterParamsInteractor,
    internal val appHistoryRepository: AppHistoryRepository,
    autoCacheCleanupUseCase: AutoCacheCleanupUseCase,
    dispatchersHolder: DispatchersHolder,
    settingsComponentFactory: SettingsComponent.Factory,
    resourceManager: ResourceManager,
    fileControllerEventEmitter: FileControllerEventEmitter
) : BaseComponent(dispatchersHolder, componentContext),
    ScreenHost,
    ResourceManager by resourceManager,
    FileControllerEventEmitter by fileControllerEventEmitter {

    private var updatesJob: Job? by smartJob()

    private val _backupRestoredEvents: Channel<Boolean> = Channel(Channel.BUFFERED)
    val backupRestoredEvents: Flow<Boolean> = _backupRestoredEvents.receiveAsFlow()

    private val _isRestoringBackup = mutableStateOf(false)
    val isRestoringBackup by _isRestoringBackup

    private val _backupRestoreProgress = mutableStateOf(BackupProgress())
    val backupRestoreProgress by _backupRestoreProgress

    private val _isUpdateAvailable: MutableValue<Boolean> = MutableValue(false)
    override val isUpdateAvailable: Value<Boolean> = _isUpdateAvailable
    override val onTryGetUpdate: (Boolean) -> Unit = ::tryGetUpdate

    private val _concealBackdropChannel: Channel<Boolean> = Channel(Channel.BUFFERED)
    val concealBackdropFlow: Flow<Boolean> = _concealBackdropChannel.receiveAsFlow()

    val settingsComponent = settingsComponentFactory(
        componentContext = childContext("rootSettings"),
        onTryGetUpdate = onTryGetUpdate,
        onNavigate = ::navigateTo,
        isUpdateAvailable = isUpdateAvailable,
        onGoBack = {
            _concealBackdropChannel.trySend(true)
        },
        initialSearchQuery = ""
    )

    private val _settingsState = mutableStateOf(initialSettingsState)
    val settingsState: SettingsState by _settingsState

    private var isExternalLaunch = false

    private val navController = StackNavigation<Screen>()

    internal val childStack: Value<ChildStack<Screen, ScreenComponent>> by lazy {
        childStack(
            source = navController,
            initialStack = { listOf(MainScreen) },
            saveStack = screenRegistry::saveStack,
            restoreStack = screenRegistry::restoreStack,
            handleBackButton = true,
            childFactory = { screen, context ->
                screenRegistry.createChild(
                    host = this,
                    screen = screen,
                    componentContext = context
                )
            }
        ).also { stack ->
            val subscription = stack.subscribe { settingsManager.resetImageHeaderState() }
            lifecycle.doOnDestroy(subscription::cancel)
        }
    }

    private val _uris = mutableStateOf<List<Uri>?>(null)
    val uris by _uris

    private val _extraDataType = mutableStateOf<ExtraDataType?>(null)
    val extraDataType: ExtraDataType? by _extraDataType

    private val _showSelectDialog = mutableStateOf(false)
    val showSelectDialog by _showSelectDialog

    private val _showUpdateDialog = mutableStateOf(false)
    val showUpdateDialog by _showUpdateDialog

    private val _isUpdateCancelled = mutableStateOf(false)

    private val _shouldShowExitDialog = mutableStateOf(true)
    val shouldShowDialog by _shouldShowExitDialog

    private val _showGithubReviewDialog = mutableStateOf(false)
    val showGithubReviewDialog by _showGithubReviewDialog

    private val _showTelegramGroupDialog = mutableStateOf(false)
    val showTelegramGroupDialog by _showTelegramGroupDialog

    private val _tag = mutableStateOf("")
    val tag by _tag

    private val _changelog = mutableStateOf("")
    val changelog by _changelog

    private val _filterPreviewModel: MutableState<ImageModel> =
        mutableStateOf(R.drawable.filter_preview_source.toImageModel())
    val filterPreviewModel by _filterPreviewModel

    private val _canSetDynamicFilterPreview: MutableState<Boolean> =
        mutableStateOf(false)
    val canSetDynamicFilterPreview by _canSetDynamicFilterPreview

    init {
        autoCacheCleanupUseCase.clearCacheIfNeeded(initialSettingsState)

        settingsManager
            .settingsState
            .onEach { state ->
                _showTelegramGroupDialog.update {
                    state.appOpenCount % 6 == 0 && state.appOpenCount != 0 && !state.isTelegramGroupOpened
                }
                _settingsState.value = state
            }
            .launchIn(componentScope)

        if (settingsState.screenList.size != screenRegistry.entries.size) {
            componentScope.launch {
                settingsManager.reorderScreens(
                    screenIds = emptyList(),
                    defaultOrder = screenRegistry.entries.map { it.id }
                )
            }
        }

        filterParamsInteractor
            .getFilterPreviewModel().onEach { data ->
                _filterPreviewModel.update { data }
            }.launchIn(componentScope)

        filterParamsInteractor
            .getCanSetDynamicFilterPreview().onEach { value ->
                _canSetDynamicFilterPreview.update { value }
            }.launchIn(componentScope)
    }

    fun toggleShowUpdateDialog() {
        componentScope.launch {
            settingsManager.toggleShowUpdateDialogOnStartup()
        }
    }

    fun setPresets(newPresets: List<Int>) {
        componentScope.launch {
            settingsManager.setPresets(newPresets)
        }
    }

    fun cancelledUpdate(showAgain: Boolean = false) {
        if (!showAgain) _isUpdateCancelled.value = true
        _showUpdateDialog.value = false
    }

    fun tryGetUpdate(
        isNewRequest: Boolean = false,
        onNoUpdates: (() -> Unit)? = {
            AppToastHost.showToast(
                icon = Icons.Rounded.DownloadOff,
                message = getString(R.string.no_updates)
            )
        }
    ) {
        if (settingsState.appOpenCount < 2 && !isNewRequest) return
        val isInstalledFromMarket = settingsManager.isInstalledFromPlayStore()

        val showDialog = settingsState.showUpdateDialogOnStartup
        if (isInstalledFromMarket) {
            if (showDialog) {
                _showUpdateDialog.value = isNewRequest
            }
        } else {
            if (!_isUpdateCancelled.value || isNewRequest) {
                updatesJob = componentScope.launch {
                    checkForUpdates(
                        showDialog = showDialog,
                        isNewRequest = isNewRequest,
                        onNoUpdates = onNoUpdates ?: {}
                    )
                }
            }
        }
    }

    private suspend fun checkForUpdates(
        showDialog: Boolean,
        isNewRequest: Boolean,
        onNoUpdates: () -> Unit
    ) = withContext(defaultDispatcher) {
        "start updates check".makeLog("checkForUpdates")
        runCatching {
            val update = client
                .get(APP_CHANGELOG).bodyAsChannel().toInputStream()
                .use { it.parseChangelog(allowBetas = settingsState.allowBetas) }
                .makeLog("checkForUpdates") { "isNeedUpdate = ${it != null}" }

            withContext(uiDispatcher) {
                _isUpdateAvailable.value = update != null
                if (update != null) {
                    _tag.value = update.tag
                    _changelog.value = update.changelog
                    if (!_isUpdateCancelled.value || isNewRequest) {
                        _showUpdateDialog.value = showDialog
                    }
                } else {
                    _showUpdateDialog.value = false
                    onNoUpdates()
                }
            }
        }.onFailure {
            it.makeLog("checkForUpdates")
            if (isNewRequest) AppToastHost.showFailureToast(it)
        }
    }

    fun hideSelectDialog() {
        _showSelectDialog.value = false
        _uris.update { null }
    }

    override fun updateUris(uris: List<Uri>) {
        _uris.value = uris

        if (uris.isNotEmpty() || extraDataType != null) {
            _showSelectDialog.value = true
        }
    }

    fun updateExtraDataType(type: ExtraDataType?) {
        type.makeLog("updateExtraDataType")

        if (type is ExtraDataType.Backup) {
            if (isRestoringBackup) return
            _isRestoringBackup.update { true }
            _backupRestoreProgress.update { BackupProgress() }
            trackProgress {
                try {
                    updateOrStart(
                        title = getString(R.string.backup_restoring),
                        description = getString(R.string.preparing)
                    )
                    settingsManager.restoreFromBackupFile(
                        backupFileUri = type.uri.trim(),
                        onSuccess = {
                            _backupRestoredEvents.trySend(true)
                        },
                        onFailure = { throwable ->
                            AppToastHost.showFailureToast(throwable)
                            _backupRestoredEvents.trySend(false)
                        },
                        onProgress = { progress ->
                            _backupRestoreProgress.update { progress }
                            updateOrStart(
                                title = getString(R.string.backup_restoring),
                                description = progress.description(this@RootComponent),
                                progress = progress.fraction
                                    ?: KeepAliveService.PROGRESS_INDETERMINATE
                            )
                        }
                    )
                } finally {
                    _isRestoringBackup.update { false }
                }
            }
            return
        }

        if (type is ExtraDataType.Template) {
            componentScope.launch {
                filterParamsInteractor.addTemplateFiltersFromUris(listOf(type.uri))
                    .firstOrNull()
                    ?.let { templateFilter ->
                        AppToastHost.showToast(
                            message = getString(
                                R.string.added_filter_template,
                                templateFilter.name,
                                templateFilter.filters.size
                            ),
                            icon = Icons.Outlined.AutoFixHigh
                        )
                    }
            }
            return
        }

        _extraDataType.update { null }
        _extraDataType.update { type }
    }

    fun cancelShowingExitDialog() {
        _shouldShowExitDialog.update { false }
    }

    fun toggleAllowBetas() {
        componentScope.launch {
            settingsManager.toggleAllowBetas()
        }
    }

    fun onWantGithubReview() {
        _showGithubReviewDialog.update { true }
    }

    fun hideReviewDialog() {
        _showGithubReviewDialog.update { false }
    }

    fun hideTelegramGroupDialog() {
        _showTelegramGroupDialog.update { false }
    }

    fun adjustPerformance() {
        componentScope.launch {
            settingsManager.adjustPerformance()
        }
    }

    fun registerDonateDialogOpen() {
        componentScope.launch {
            settingsManager.registerDonateDialogOpen()
        }
    }

    fun notShowDonateDialogAgain() {
        componentScope.launch {
            settingsManager.setNotShowDonateDialogAgain()
        }
    }

    fun registerWeblateInfoDialogOpen() {
        componentScope.launch {
            settingsManager.registerWeblateInfoDialogOpen()
        }
    }

    fun notShowWeblateInfoDialogAgain() {
        componentScope.launch {
            settingsManager.setNotShowWeblateInfoDialogAgain()
        }
    }

    fun registerTelegramGroupOpen() {
        componentScope.launch {
            settingsManager.registerTelegramGroupOpen()
        }
    }

    override fun navigateTo(screen: Screen) = navigateTo(screen, delayMillis = 0)

    private fun navigateTo(screen: Screen, delayMillis: Long) {
        componentScope.launch {
            delay(delayMillis)
            registerScreenOpen(screen)
            navController.pushNew(screen)
            hideSelectDialog()
        }
    }

    override fun replaceTo(screen: Screen) {
        componentScope.launch {
            delay(100)
            registerScreenOpen(screen)
            navController.navigate(
                transformer = { stack ->
                    stack.dropLastWhile { !it.isStackRoot } + screen
                }
            )
            hideSelectDialog()
        }
    }

    override fun navigateToNew(screen: Screen) {
        val currentScreen = childStack.items.lastOrNull()?.configuration
        if (currentScreen != MainScreen && currentScreen !is SettingsScreen && currentScreen !is SettingsCategoryScreen) {
            navigateBack()
        }
        registerScreenOpen(screen)
        navController.pushNew(screen)
    }

    private val backEventsObservers: MutableList<BackEventObserver> = mutableListOf()

    override fun navigateBack() {
        val closedScreen = childStack.items.lastOrNull()?.configuration
        backEventsObservers.forEach { observer ->
            observer.onBack(closedScreen)
        }
        hideSelectDialog()
        "Pop ${closedScreen?.simpleName}".makeLog("Navigator")
        navController.pop()
    }

    fun addBackEventsObserver(
        observer: BackEventObserver
    ) {
        backEventsObservers.add(observer)
    }

    fun removeBackEventsObserver(
        observer: BackEventObserver
    ) {
        backEventsObservers.remove(observer)
    }

    fun handleDeeplinks(intent: Intent?) {
        if (intent?.action != null && intent.action != Intent.ACTION_MAIN) {
            isExternalLaunch = true
        }

        intent.handleDeeplinks(
            onStart = ::hideSelectDialog,
            onHasExtraDataType = ::updateExtraDataType,
            onColdStart = ::cancelShowingExitDialog,
            onGetUris = ::updateUris,
            onNavigate = { screen -> navigateTo(screen, delayMillis = 100) },
            isHasUris = !uris.isNullOrEmpty(),
            onWantGithubReview = ::onWantGithubReview,
            isOpenEditInsteadOfPreview = settingsState.openEditInsteadOfPreview
        )
    }

    fun shouldReturnToExternalAppAfterSave(): Boolean =
        isExternalLaunch && settingsState.returnToExternalAppAfterSave

    private fun registerScreenOpen(screen: Screen) {
        componentScope.launch(ioDispatcher) {
            screen.simpleName.makeLog("Navigator").also(analyticsManager::registerScreenOpen)
            if (screen.id >= 0) appHistoryRepository.pushLastTool(screen.id)
        }
    }


    @AssistedFactory
    fun interface Factory {
        operator fun invoke(
            componentContext: ComponentContext,
            initialSettingsState: SettingsState
        ): RootComponent
    }

}