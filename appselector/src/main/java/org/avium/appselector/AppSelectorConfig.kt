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

/**
 * Visual container styles supported by [AppSelectorScreen] and [BaseAppSelectorActivity].
 */
enum class AppSelectorStyle {
    /** Full-screen MD3 Expressive page with collapsible LargeTopAppBar and AOSP back button. */
    FULLSCREEN,

    /** Centered rounded floating window with optional cross-window blur and header badge/close button. */
    FLOATING_BLUR,

    /** MD3 Expressive modal dialog with title header, search bar, app list, and cancel button. */
    DIALOG,

    /** Chrome-less embedded list body for placing inside custom Scaffolds, BottomSheets, or Tabs. */
    EMBEDDED,
}

/**
 * Selection interaction model for the app selector.
 */
sealed class AppSelectionBehavior {
    /**
     * Single-tap pick mode: tapping an app immediately invokes `onAppPicked`.
     * Commonly used with [AppSelectorStyle.FLOATING_BLUR] or pickers.
     */
    data object SinglePick : AppSelectionBehavior()

    /**
     * Single-choice selection mode: displays the currently selected app with a radio indicator
     * and highlighted container; tapping any app immediately invokes `onAppPicked`.
     *
     * @param matchByPackageName When true, deduplicates and highlights selections by `packageName`;
     *   when false, matches by profile-aware `selectionKey`.
     */
    data class SingleSelect(
        val matchByPackageName: Boolean = true,
    ) : AppSelectionBehavior()

    /**
     * Multi-select mode with "Selected Apps" and "All Apps" sections.
     *
     * @param maxCount Optional maximum number of selectable items (`null` means unlimited).
     * @param allowReorder Whether selected items can be dragged or reordered via accessibility actions.
     * @param matchByPackageName When true, deduplicates and tracks selections by `packageName`
     *   (useful for package-scoped blacklists); when false, tracks by profile-aware `selectionKey`.
     */
    data class MultiSelect(
        val maxCount: Int? = null,
        val allowReorder: Boolean = false,
        val matchByPackageName: Boolean = false,
    ) : AppSelectionBehavior()
}

/**
 * Complete declarative configuration for the universal Avium app selector.
 */
data class AppSelectorConfig(
    val title: String = "",
    val style: AppSelectorStyle = AppSelectorStyle.FULLSCREEN,
    val behavior: AppSelectionBehavior = AppSelectionBehavior.MultiSelect(),
    val profiles: List<AppProfileTab> = AppProfileTab.ALL,
    val showPackageName: Boolean = behavior !is AppSelectionBehavior.SinglePick,
    val showSearchBar: Boolean = true,
    val showAlphabetRail: Boolean = true,
    val showBackButton: Boolean = true,
    val floatingHeaderIconRes: Int? = null,
    val selectedSectionTitle: String? = null,
    val allSectionTitle: String? = null,
    val searchHint: String? = null,
    val emptySelectedText: String? = null,
    val emptyListText: String? = null,
    val limitExceededMessage: ((Int) -> String)? = null,
    val selectedBadgeFormatter: ((selectedCount: Int, maxCount: Int?) -> String?)? = null,
    val appFilter: ((SelectableApp) -> Boolean)? = null,
)
