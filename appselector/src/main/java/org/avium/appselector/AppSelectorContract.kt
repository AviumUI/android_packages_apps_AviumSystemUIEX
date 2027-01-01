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

import android.app.Activity
import android.content.Context
import android.content.Intent
import androidx.activity.result.contract.ActivityResultContract

/**
 * Serializable request passed to [AppSelectorContract] or [AppSelectorActivity.createIntent].
 */
data class AppSelectorRequest(
    val title: String = "",
    val style: AppSelectorStyle = AppSelectorStyle.FULLSCREEN,
    val singlePick: Boolean = false,
    val singleSelect: Boolean = false,
    val maxSelection: Int? = null,
    val allowReorder: Boolean = false,
    val matchByPackageName: Boolean? = null,
    val profiles: List<AppProfileTab> = AppProfileTab.ALL,
    val showPackageName: Boolean? = null,
    val showSearchBar: Boolean = true,
    val showAlphabetRail: Boolean = true,
    val floatingHeaderIconRes: Int? = null,
    val selectedSectionTitle: String? = null,
    val allSectionTitle: String? = null,
    val searchHint: String? = null,
    val emptySelectedText: String? = null,
    val emptyListText: String? = null,
    val initialSelection: List<String> = emptyList(),
)

/**
 * Selection result returned by [AppSelectorActivity] / [FloatingAppSelectorActivity].
 */
data class AppSelectorResult(
    val selectedKeys: List<String> = emptyList(),
    val pickedKey: String? = null,
    val pickedPackageName: String? = null,
)

/**
 * Ready-to-use [ActivityResultContract] for launching the universal app selector from any Activity
 * or Fragment without subclassing.
 */
class AppSelectorContract : ActivityResultContract<AppSelectorRequest, AppSelectorResult?>() {

    override fun createIntent(context: Context, input: AppSelectorRequest): Intent {
        return AppSelectorActivity.createIntent(context, input)
    }

    override fun parseResult(resultCode: Int, intent: Intent?): AppSelectorResult? {
        if (resultCode != Activity.RESULT_OK || intent == null) return null
        return AppSelectorResult(
            selectedKeys = intent.getStringArrayListExtra(AppSelectorActivity.EXTRA_RESULT_SELECTED_KEYS)
                ?: emptyList(),
            pickedKey = intent.getStringExtra(AppSelectorActivity.EXTRA_RESULT_PICKED_KEY),
            pickedPackageName = intent.getStringExtra(AppSelectorActivity.EXTRA_RESULT_PICKED_PACKAGE),
        )
    }
}

/**
 * Ready-to-use universal Activity launched via [AppSelectorContract] or [createIntent].
 */
open class AppSelectorActivity : BaseAppSelectorActivity() {

    private val isSinglePick: Boolean
        get() = intent.getBooleanExtra(EXTRA_SINGLE_PICK, false)

    private val isSingleSelect: Boolean
        get() = intent.getBooleanExtra(EXTRA_SINGLE_SELECT, false)

    private val isSingleAction: Boolean
        get() = isSinglePick || isSingleSelect

    override fun provideSelectorConfig(): AppSelectorConfig {
        val styleName = intent.getStringExtra(EXTRA_STYLE)
        val style = styleName?.let { runCatching { AppSelectorStyle.valueOf(it) }.getOrNull() }
            ?: defaultStyle()
        val singlePick = isSinglePick
        val singleSelect = isSingleSelect
        val matchByPackage = intent.getBooleanExtra(EXTRA_MATCH_BY_PACKAGE, singleSelect)
        val maxRaw = intent.getIntExtra(EXTRA_MAX_SELECTION, -1)
        val behavior = when {
            singlePick -> AppSelectionBehavior.SinglePick
            singleSelect -> AppSelectionBehavior.SingleSelect(matchByPackageName = matchByPackage)
            else -> AppSelectionBehavior.MultiSelect(
                maxCount = maxRaw.takeIf { it > 0 },
                allowReorder = intent.getBooleanExtra(EXTRA_ALLOW_REORDER, false),
                matchByPackageName = matchByPackage,
            )
        }
        val profileNames = intent.getStringArrayListExtra(EXTRA_PROFILES)
        val profiles = profileNames
            ?.mapNotNull { runCatching { AppProfileTab.valueOf(it) }.getOrNull() }
            ?.ifEmpty { AppProfileTab.ALL }
            ?: AppProfileTab.ALL
        val iconRes = intent.getIntExtra(EXTRA_HEADER_ICON_RES, 0).takeIf { it != 0 }
        val showPkg = if (intent.hasExtra(EXTRA_SHOW_PACKAGE_NAME)) {
            intent.getBooleanExtra(EXTRA_SHOW_PACKAGE_NAME, !singlePick)
        } else {
            !singlePick
        }
        return AppSelectorConfig(
            title = intent.getStringExtra(EXTRA_TITLE).orEmpty(),
            style = style,
            behavior = behavior,
            profiles = profiles,
            showPackageName = showPkg,
            showSearchBar = intent.getBooleanExtra(EXTRA_SHOW_SEARCH_BAR, true),
            showAlphabetRail = intent.getBooleanExtra(EXTRA_SHOW_ALPHABET_RAIL, true),
            floatingHeaderIconRes = iconRes,
            selectedSectionTitle = intent.getStringExtra(EXTRA_SELECTED_SECTION_TITLE),
            allSectionTitle = intent.getStringExtra(EXTRA_ALL_SECTION_TITLE),
            searchHint = intent.getStringExtra(EXTRA_SEARCH_HINT),
            emptySelectedText = intent.getStringExtra(EXTRA_EMPTY_SELECTED_TEXT),
            emptyListText = intent.getStringExtra(EXTRA_EMPTY_LIST_TEXT),
        )
    }

    protected open fun defaultStyle(): AppSelectorStyle = AppSelectorStyle.FULLSCREEN

    override fun loadInitialSelection(): List<String> {
        return intent.getStringArrayListExtra(EXTRA_INITIAL_SELECTION) ?: emptyList()
    }

    override fun onSelectionChanged(selectedKeys: List<String>) {
        setResult(
            Activity.RESULT_OK,
            Intent().putStringArrayListExtra(EXTRA_RESULT_SELECTED_KEYS, ArrayList(selectedKeys)),
        )
    }

    override fun onAppPicked(app: SelectableApp) {
        setResult(
            Activity.RESULT_OK,
            Intent()
                .putExtra(EXTRA_RESULT_PICKED_KEY, app.selectionKey)
                .putExtra(EXTRA_RESULT_PICKED_PACKAGE, app.packageName),
        )
        finish()
    }

    override fun onSelectorClosed() {
        if (!isSingleAction) {
            setResult(
                Activity.RESULT_OK,
                Intent().putStringArrayListExtra(
                    EXTRA_RESULT_SELECTED_KEYS,
                    ArrayList(currentSelectedKeys()),
                ),
            )
        }
        finish()
    }

    companion object {
        const val EXTRA_TITLE = "org.avium.appselector.EXTRA_TITLE"
        const val EXTRA_STYLE = "org.avium.appselector.EXTRA_STYLE"
        const val EXTRA_SINGLE_PICK = "org.avium.appselector.EXTRA_SINGLE_PICK"
        const val EXTRA_SINGLE_SELECT = "org.avium.appselector.EXTRA_SINGLE_SELECT"
        const val EXTRA_MAX_SELECTION = "org.avium.appselector.EXTRA_MAX_SELECTION"
        const val EXTRA_ALLOW_REORDER = "org.avium.appselector.EXTRA_ALLOW_REORDER"
        const val EXTRA_MATCH_BY_PACKAGE = "org.avium.appselector.EXTRA_MATCH_BY_PACKAGE"
        const val EXTRA_PROFILES = "org.avium.appselector.EXTRA_PROFILES"
        const val EXTRA_SHOW_PACKAGE_NAME = "org.avium.appselector.EXTRA_SHOW_PACKAGE_NAME"
        const val EXTRA_SHOW_SEARCH_BAR = "org.avium.appselector.EXTRA_SHOW_SEARCH_BAR"
        const val EXTRA_SHOW_ALPHABET_RAIL = "org.avium.appselector.EXTRA_SHOW_ALPHABET_RAIL"
        const val EXTRA_HEADER_ICON_RES = "org.avium.appselector.EXTRA_HEADER_ICON_RES"
        const val EXTRA_SELECTED_SECTION_TITLE = "org.avium.appselector.EXTRA_SELECTED_SECTION_TITLE"
        const val EXTRA_ALL_SECTION_TITLE = "org.avium.appselector.EXTRA_ALL_SECTION_TITLE"
        const val EXTRA_SEARCH_HINT = "org.avium.appselector.EXTRA_SEARCH_HINT"
        const val EXTRA_EMPTY_SELECTED_TEXT = "org.avium.appselector.EXTRA_EMPTY_SELECTED_TEXT"
        const val EXTRA_EMPTY_LIST_TEXT = "org.avium.appselector.EXTRA_EMPTY_LIST_TEXT"
        const val EXTRA_INITIAL_SELECTION = "org.avium.appselector.EXTRA_INITIAL_SELECTION"

        const val EXTRA_RESULT_SELECTED_KEYS = "org.avium.appselector.RESULT_SELECTED_KEYS"
        const val EXTRA_RESULT_PICKED_KEY = "org.avium.appselector.RESULT_PICKED_KEY"
        const val EXTRA_RESULT_PICKED_PACKAGE = "org.avium.appselector.RESULT_PICKED_PACKAGE"

        fun createIntent(context: Context, request: AppSelectorRequest): Intent {
            val targetClass = when (request.style) {
                AppSelectorStyle.FLOATING_BLUR -> FloatingAppSelectorActivity::class.java
                AppSelectorStyle.DIALOG -> DialogAppSelectorActivity::class.java
                else -> AppSelectorActivity::class.java
            }
            return Intent(context, targetClass).apply {
                putExtra(EXTRA_TITLE, request.title)
                putExtra(EXTRA_STYLE, request.style.name)
                putExtra(EXTRA_SINGLE_PICK, request.singlePick)
                putExtra(EXTRA_SINGLE_SELECT, request.singleSelect)
                request.maxSelection?.let { putExtra(EXTRA_MAX_SELECTION, it) }
                putExtra(EXTRA_ALLOW_REORDER, request.allowReorder)
                request.matchByPackageName?.let { putExtra(EXTRA_MATCH_BY_PACKAGE, it) }
                putStringArrayListExtra(
                    EXTRA_PROFILES,
                    ArrayList(request.profiles.map { it.name }),
                )
                request.showPackageName?.let { putExtra(EXTRA_SHOW_PACKAGE_NAME, it) }
                putExtra(EXTRA_SHOW_SEARCH_BAR, request.showSearchBar)
                putExtra(EXTRA_SHOW_ALPHABET_RAIL, request.showAlphabetRail)
                request.floatingHeaderIconRes?.let { putExtra(EXTRA_HEADER_ICON_RES, it) }
                request.selectedSectionTitle?.let { putExtra(EXTRA_SELECTED_SECTION_TITLE, it) }
                request.allSectionTitle?.let { putExtra(EXTRA_ALL_SECTION_TITLE, it) }
                request.searchHint?.let { putExtra(EXTRA_SEARCH_HINT, it) }
                request.emptySelectedText?.let { putExtra(EXTRA_EMPTY_SELECTED_TEXT, it) }
                request.emptyListText?.let { putExtra(EXTRA_EMPTY_LIST_TEXT, it) }
                putStringArrayListExtra(EXTRA_INITIAL_SELECTION, ArrayList(request.initialSelection))
            }
        }
    }
}

/**
 * Floating translucent variant of [AppSelectorActivity] backed by `Theme.AviumAppSelector.Floating`.
 */
class FloatingAppSelectorActivity : AppSelectorActivity() {
    override fun defaultStyle(): AppSelectorStyle = AppSelectorStyle.FLOATING_BLUR
}

/**
 * Modal dialog variant of [AppSelectorActivity] backed by `Theme.AviumAppSelector.Dialog`.
 */
class DialogAppSelectorActivity : AppSelectorActivity() {
    override fun defaultStyle(): AppSelectorStyle = AppSelectorStyle.DIALOG
}
