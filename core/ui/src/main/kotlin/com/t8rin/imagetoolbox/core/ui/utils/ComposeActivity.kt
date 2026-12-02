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

package com.t8rin.imagetoolbox.core.ui.utils

import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.material3.windowsizeclass.calculateWindowSizeClass
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.MotionDurationScale
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.createLifecycleAwareWindowRecomposer
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.lifecycleScope
import com.google.android.material.color.DynamicColors
import com.google.android.material.color.DynamicColorsOptions
import com.t8rin.imagetoolbox.core.di.entryPoint
import com.t8rin.imagetoolbox.core.domain.coroutines.DispatchersHolder
import com.t8rin.imagetoolbox.core.domain.model.SystemBarsVisibility
import com.t8rin.imagetoolbox.core.domain.remote.AnalyticsManager
import com.t8rin.imagetoolbox.core.domain.resource.ResourceManager
import com.t8rin.imagetoolbox.core.domain.saving.FileController
import com.t8rin.imagetoolbox.core.domain.saving.FileController.Companion.toMetadataProvider
import com.t8rin.imagetoolbox.core.domain.saving.KeepAliveService
import com.t8rin.imagetoolbox.core.domain.utils.smartJob
import com.t8rin.imagetoolbox.core.settings.di.SettingsStateEntryPoint
import com.t8rin.imagetoolbox.core.settings.domain.FontLibrary
import com.t8rin.imagetoolbox.core.settings.domain.SettingsManager
import com.t8rin.imagetoolbox.core.settings.domain.model.SettingsState
import com.t8rin.imagetoolbox.core.settings.domain.toSimpleSettingsInteractor
import com.t8rin.imagetoolbox.core.settings.presentation.model.asColorTuple
import com.t8rin.imagetoolbox.core.settings.presentation.provider.LocalFontLibrary
import com.t8rin.imagetoolbox.core.settings.presentation.provider.LocalSimpleSettingsInteractor
import com.t8rin.imagetoolbox.core.ui.utils.ComposeApplication.Companion.wrap
import com.t8rin.imagetoolbox.core.ui.utils.content_pickers.LocalImagePickerEventEmitter
import com.t8rin.imagetoolbox.core.ui.utils.content_pickers.rememberImagePickerEventEmitter
import com.t8rin.imagetoolbox.core.ui.utils.helper.ReviewHandler
import com.t8rin.imagetoolbox.core.ui.utils.provider.LocalKeepAliveService
import com.t8rin.imagetoolbox.core.ui.utils.provider.LocalMetadataProvider
import com.t8rin.imagetoolbox.core.ui.utils.provider.LocalResourceManager
import com.t8rin.imagetoolbox.core.ui.utils.provider.LocalWindowSizeClass
import com.t8rin.imagetoolbox.core.ui.utils.state.update
import com.t8rin.imagetoolbox.core.utils.Logger
import com.t8rin.imagetoolbox.core.utils.makeLog
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch
import kotlinx.coroutines.plus
import javax.inject.Inject

@AndroidEntryPoint
abstract class ComposeActivity : AppCompatActivity() {

    @Inject
    lateinit var analyticsManager: AnalyticsManager

    @Inject
    lateinit var dispatchersHolder: DispatchersHolder

    @Inject
    lateinit var fileController: FileController

    @Inject
    lateinit var keepAliveService: KeepAliveService

    @Inject
    lateinit var resourceManager: ResourceManager

    @Inject
    lateinit var fontLibrary: FontLibrary

    private lateinit var settingsManager: SettingsManager

    private val activityScope: CoroutineScope
        get() = lifecycleScope + dispatchersHolder.defaultDispatcher

    private val windowInsetsController: WindowInsetsControllerCompat?
        get() = window?.let {
            WindowCompat.getInsetsController(it, it.decorView)
        }

    private val _settingsState = mutableStateOf(SettingsState.Default)
    protected val settingsState: SettingsState by _settingsState

    @Composable
    abstract fun Content()

    open fun onFirstLaunch() = handleIntent(intent)

    open fun handleIntent(intent: Intent) = Unit

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleIntent(intent)
    }

    override fun attachBaseContext(newBase: Context) {
        newBase.entryPoint<SettingsStateEntryPoint> {
            this@ComposeActivity.settingsManager = this.settingsManager
            _settingsState.value = settingsManager.settingsState.value
        }
        settingsState.fontScale?.let { scale ->
            applyOverrideConfiguration(
                Configuration().apply { fontScale = scale }
            )
        }
        super.attachBaseContext(newBase)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        wrap(application)?.runSetup()

        observeReview()

        updateFirebaseParams()
        handleSystemBarsBehavior()
        handleSecureMode()
        applyDynamicColors()

        settingsManager.settingsState.onEach { state ->
            val previous = settingsState
            _settingsState.update { state }
            if (previous.systemBarsVisibility != state.systemBarsVisibility ||
                previous.isSystemBarsVisibleBySwipe != state.isSystemBarsVisibleBySwipe
            ) handleSystemBarsBehavior()
            if (previous.isSecureMode != state.isSecureMode) handleSecureMode()
            if (previous.allowCollectCrashlytics != state.allowCollectCrashlytics) updateFirebaseParams()
            if (previous.appColorTuple != state.appColorTuple) applyDynamicColors()
        }.launchIn(lifecycleScope)

        if (savedInstanceState == null) onFirstLaunch()

        setContent(
            parent = window.decorView.createLifecycleAwareWindowRecomposer(
                coroutineContext = object : MotionDurationScale {
                    override val scaleFactor: Float get() = settingsState.motionDurationScale
                },
                lifecycle = lifecycle
            )
        ) {
            CompositionLocalProvider(
                LocalFontLibrary provides fontLibrary,
                LocalSimpleSettingsInteractor provides settingsManager.toSimpleSettingsInteractor(),
                LocalMetadataProvider provides fileController.toMetadataProvider(),
                LocalKeepAliveService provides keepAliveService,
                LocalImagePickerEventEmitter provides rememberImagePickerEventEmitter(),
                LocalResourceManager provides resourceManager,
                LocalWindowSizeClass provides calculateWindowSizeClass(this),
                content = ::Content
            )
        }
    }

    private fun applyDynamicColors() {
        val colorTuple = settingsState.appColorTuple.asColorTuple()
        runCatching {
            DynamicColors.applyToActivityIfAvailable(
                this@ComposeActivity,
                DynamicColorsOptions.Builder()
                    .setContentBasedSource(colorTuple.primary.toArgb())
                    .build()
            )
        }.onFailure {
            it.makeLog(
                tag = "applyDynamicColors",
                level = Logger.Level.Warn
            )
        }
    }

    private fun updateFirebaseParams() = analyticsManager.apply {
        updateAllowCollectCrashlytics(settingsState.allowCollectCrashlytics)
        updateAnalyticsCollectionEnabled(settingsState.allowCollectCrashlytics)
    }

    private var recreationJob: Job? by smartJob()

    override fun recreate() {
        recreationJob = activityScope.launch {
            delay(200L)
            runOnUiThread { super.recreate() }
        }
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) handleSystemBarsBehavior()
        handleSecureMode()
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        handleSecureMode()
    }

    private fun handleSystemBarsBehavior() = runOnUiThread {
        windowInsetsController?.apply {
            when (settingsState.systemBarsVisibility) {
                SystemBarsVisibility.Auto -> {
                    val orientation = resources.configuration.orientation

                    show(STATUS_BARS)

                    if (orientation == Configuration.ORIENTATION_LANDSCAPE) {
                        hide(NAV_BARS)
                    } else {
                        show(NAV_BARS)
                    }
                }

                SystemBarsVisibility.HideAll -> {
                    hide(SYSTEM_BARS)
                }

                SystemBarsVisibility.ShowAll -> {
                    show(SYSTEM_BARS)
                }

                SystemBarsVisibility.HideNavigationBar -> {
                    show(STATUS_BARS)
                    hide(NAV_BARS)
                }

                SystemBarsVisibility.HideStatusBar -> {
                    show(NAV_BARS)
                    hide(STATUS_BARS)
                }
            }

            systemBarsBehavior = if (settingsState.isSystemBarsVisibleBySwipe) {
                WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            } else WindowInsetsControllerCompat.BEHAVIOR_DEFAULT
        }
    }

    private fun handleSecureMode() = runOnUiThread {
        if (settingsState.isSecureMode) {
            window?.setFlags(
                WindowManager.LayoutParams.FLAG_SECURE,
                WindowManager.LayoutParams.FLAG_SECURE
            )
        } else {
            window?.clearFlags(
                WindowManager.LayoutParams.FLAG_SECURE
            )
        }
    }

    private fun observeReview() {
        activityScope.launch {
            ReviewHandler.current.apply {
                reviewRequests.collect {
                    makeLog("collect reviewRequests")
                    showReview(this@ComposeActivity)
                }
            }
        }
    }

    companion object {
        private val NAV_BARS = WindowInsetsCompat.Type.navigationBars()
        private val SYSTEM_BARS = WindowInsetsCompat.Type.systemBars()
        private val STATUS_BARS = WindowInsetsCompat.Type.statusBars()
    }
}