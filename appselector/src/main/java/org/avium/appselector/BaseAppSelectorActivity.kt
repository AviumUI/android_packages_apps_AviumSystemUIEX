/*
 * Copyright (C) 2026 The AviumUI Project
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package org.avium.appselector

import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.content.res.Configuration
import android.view.Gravity
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.OnBackPressedCallback
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import java.util.function.Consumer
import org.avium.motion.blur.AviumBlurMaterialPresets
import org.avium.motion.blur.AviumWindowBlurBehindHelper

/**
 * Reusable Activity base class that hosts [AppSelectorScreen] with automatic handling for:
 * - Edge-to-edge layout in [AppSelectorStyle.FULLSCREEN]
 * - Centered rounded window sizing & cross-window blur in [AppSelectorStyle.FLOATING_BLUR]
 * - Soft-input resize behavior and dynamic MD3 Expressive theming
 */
abstract class BaseAppSelectorActivity : ComponentActivity() {

    private var selectorConfig by mutableStateOf(AppSelectorConfig())
    private var selectedKeysState by mutableStateOf<List<String>>(emptyList())
    private var blurActive by mutableStateOf(false)
    private var refreshKey by mutableIntStateOf(0)
    private var hasStartedOnce = false

    private var floatingBlurState: Boolean? = null
    private val floatingBackground = GradientDrawable()
    private val blurListener = Consumer<Boolean> { enabled ->
        updateFloatingBackground(enabled)
    }

    protected abstract fun provideSelectorConfig(): AppSelectorConfig

    protected open fun loadInitialSelection(): List<String> = emptyList()

    protected open fun onSelectionChanged(selectedKeys: List<String>) {}

    protected open fun onAppPicked(app: SelectableApp) {
        finish()
    }

    protected open fun onSelectorClosed() {
        finish()
    }

    protected fun currentSelectedKeys(): List<String> = selectedKeysState

    protected fun updateSelectedKeys(keys: List<String>) {
        selectedKeysState = keys
    }

    protected fun refreshSelectorConfig() {
        val next = provideSelectorConfig()
        selectorConfig = next
        if (next.title.isNotBlank()) {
            title = next.title
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val initialConfig = provideSelectorConfig()
        selectorConfig = initialConfig
        if (initialConfig.style != AppSelectorStyle.FLOATING_BLUR &&
            initialConfig.style != AppSelectorStyle.DIALOG
        ) {
            enableEdgeToEdge()
        }

        if (initialConfig.title.isNotBlank()) {
            title = initialConfig.title
        }

        if (initialConfig.style == AppSelectorStyle.FLOATING_BLUR) {
            overrideActivityTransition(OVERRIDE_TRANSITION_OPEN, 0, 0)
            updateFloatingBackground(windowManager.isCrossWindowBlurEnabled)
            setFinishOnTouchOutside(true)
        } else if (initialConfig.style == AppSelectorStyle.DIALOG) {
            overrideActivityTransition(OVERRIDE_TRANSITION_OPEN, 0, 0)
            setFinishOnTouchOutside(true)
        }

        window.setSoftInputMode(
            WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE or
                WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_HIDDEN,
        )

        selectedKeysState = loadInitialSelection().distinct()

        onBackPressedDispatcher.addCallback(
            this,
            object : OnBackPressedCallback(true) {
                override fun handleOnBackPressed() {
                    onSelectorClosed()
                }
            },
        )

        setContent {
            AppSelectorTheme {
                AppSelectorScreen(
                    config = selectorConfig,
                    selectedKeys = selectedKeysState,
                    blurActive = blurActive,
                    refreshKey = refreshKey,
                    onSelectionChanged = { updated ->
                        selectedKeysState = updated
                        onSelectionChanged(updated)
                    },
                    onAppPicked = { app ->
                        onAppPicked(app)
                    },
                    onClose = {
                        onSelectorClosed()
                    },
                )
            }
        }
    }

    override fun onStart() {
        super.onStart()
        refreshSelectorConfig()
        if (hasStartedOnce) {
            refreshKey++
        } else {
            hasStartedOnce = true
        }
        if (selectorConfig.style == AppSelectorStyle.FLOATING_BLUR) {
            val bounds = windowManager.currentWindowMetrics.bounds
            val density = resources.displayMetrics.density
            window.setLayout(
                minOf((bounds.width() * 0.92f).toInt(), (560 * density).toInt()),
                (bounds.height() * 0.68f).toInt(),
            )
            window.setGravity(Gravity.CENTER)
            windowManager.addCrossWindowBlurEnabledListener(mainExecutor, blurListener)
        } else if (selectorConfig.style == AppSelectorStyle.DIALOG) {
            val bounds = windowManager.currentWindowMetrics.bounds
            val density = resources.displayMetrics.density
            window.setLayout(
                minOf((bounds.width() * 0.92f).toInt(), (420 * density).toInt()),
                minOf((bounds.height() * 0.76f).toInt(), (600 * density).toInt()),
            )
            window.setGravity(Gravity.CENTER)
        }
    }

    override fun onStop() {
        if (selectorConfig.style == AppSelectorStyle.FLOATING_BLUR) {
            windowManager.removeCrossWindowBlurEnabledListener(blurListener)
        }
        super.onStop()
    }

    private fun updateFloatingBackground(blurEnabled: Boolean) {
        if (floatingBlurState == blurEnabled) return
        floatingBlurState = blurEnabled
        blurActive = blurEnabled
        val density = resources.displayMetrics.density
        val isNight = (resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
            Configuration.UI_MODE_NIGHT_YES
        val surfaceColor = getColor(
            if (isNight) {
                android.R.color.system_surface_container_dark
            } else {
                android.R.color.system_surface_container_light
            },
        )
        floatingBackground.cornerRadius = 28 * density
        floatingBackground.setColor(
            (surfaceColor and 0x00ffffff) or ((if (blurEnabled) 120 else 255) shl 24),
        )
        window.setBackgroundDrawable(floatingBackground)
        window.setBackgroundBlurRadius(0)
        AviumWindowBlurBehindHelper.apply(
            window = window,
            blurEnabled = blurEnabled,
            radiusDp = AviumBlurMaterialPresets.STANDARD_BLUR_RADIUS_DP,
            style = AviumBlurMaterialPresets.Style.PANEL,
        )
        window.setDimAmount(if (blurEnabled) 0.10f else 0.25f)
    }
}
