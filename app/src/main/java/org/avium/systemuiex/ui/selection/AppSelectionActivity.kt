/*
 * Copyright (C) 2025-2026 The AviumUI Project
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

package org.avium.systemuiex.ui.selection

import org.avium.appselector.AppSelectionBehavior
import org.avium.appselector.AppSelectorConfig
import org.avium.appselector.AppSelectorStyle
import org.avium.appselector.BaseAppSelectorActivity
import org.avium.appselector.SelectableApp
import org.avium.systemuiex.R
import org.avium.systemuiex.util.AppLaunchMode
import org.avium.systemuiex.util.AppLauncher
import org.avium.systemuiex.util.Config
import org.avium.systemuiex.util.PreferenceHelper

open class AppSelectionActivity : BaseAppSelectorActivity() {

    private val mode: Int
        get() = intent.getIntExtra(EXTRA_MODE, MODE_SELECTION)

    private val maxSelectionCount: Int = Config.MAX_ICONS - 1

    override fun provideSelectorConfig(): AppSelectorConfig = when (mode) {
        MODE_LAUNCH -> {
            val launchMode = PreferenceHelper.getAppLaunchMode(this)
            AppSelectorConfig(
                title = getString(launchModeTitleRes(launchMode)),
                style = AppSelectorStyle.FLOATING_BLUR,
                behavior = AppSelectionBehavior.SinglePick,
                showPackageName = false,
                floatingHeaderIconRes = launchModeIconRes(launchMode),
            )
        }

        MODE_BLACKLIST -> AppSelectorConfig(
            title = getString(R.string.popup_notification_blacklist_title),
            style = AppSelectorStyle.FULLSCREEN,
            behavior = AppSelectionBehavior.MultiSelect(
                maxCount = null,
                allowReorder = false,
                matchByPackageName = true,
            ),
            showPackageName = true,
            selectedBadgeFormatter = { count, _ ->
                if (count > 0) getString(R.string.blacklist_count_format, count) else null
            },
        )

        else -> AppSelectorConfig(
            title = getString(R.string.manage_apps),
            style = AppSelectorStyle.FULLSCREEN,
            behavior = AppSelectionBehavior.MultiSelect(
                maxCount = maxSelectionCount,
                allowReorder = true,
                matchByPackageName = false,
            ),
            showPackageName = true,
            limitExceededMessage = { max -> getString(R.string.selection_limit_toast, max) },
            selectedBadgeFormatter = { count, max ->
                if (max != null) getString(R.string.selected_count_format, count, max) else null
            },
        )
    }

    override fun loadInitialSelection(): List<String> = when (mode) {
        MODE_LAUNCH -> emptyList()
        MODE_BLACKLIST -> parseBlacklist(PreferenceHelper.getPopupNotificationBlacklist(this))
        else -> PreferenceHelper.getSelectedApps(this)
    }

    override fun onSelectionChanged(selectedKeys: List<String>) {
        when (mode) {
            MODE_BLACKLIST -> PreferenceHelper.setPopupNotificationBlacklist(
                this,
                selectedKeys.joinToString(";"),
            )
            MODE_SELECTION -> PreferenceHelper.saveSelectedApps(this, selectedKeys)
        }
    }

    override fun onAppPicked(app: SelectableApp) {
        if (mode == MODE_LAUNCH) {
            AppLauncher.launchApp(this, app.selectionKey)
            finish()
        }
    }

    private fun parseBlacklist(blacklist: String): List<String> {
        return if (blacklist.isBlank()) emptyList() else blacklist.split(";").filter { it.isNotBlank() }
    }

    private fun launchModeTitleRes(launchMode: AppLaunchMode): Int = when (launchMode) {
        AppLaunchMode.BUBBLE -> R.string.profile_launch_title_bubble
        AppLaunchMode.FREE_WINDOW -> R.string.profile_launch_title_window
        AppLaunchMode.NORMAL -> R.string.profile_launch_title_normal
    }

    private fun launchModeIconRes(launchMode: AppLaunchMode): Int = when (launchMode) {
        AppLaunchMode.BUBBLE -> R.drawable.ic_launch_mode_bubble
        AppLaunchMode.FREE_WINDOW -> R.drawable.ic_launch_mode_window
        AppLaunchMode.NORMAL -> R.drawable.ic_launch_mode_normal
    }

    companion object {
        const val EXTRA_MODE = "extra_mode"
        const val MODE_SELECTION = 0
        const val MODE_BLACKLIST = 1
        const val MODE_LAUNCH = 2
    }
}
