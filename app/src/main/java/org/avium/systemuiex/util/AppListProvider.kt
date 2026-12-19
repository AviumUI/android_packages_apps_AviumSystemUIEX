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

package org.avium.systemuiex.util

import android.content.Context
import android.os.UserHandle
import org.avium.appselector.AppSelectorRepository
import org.avium.appselector.SelectableApp
import org.avium.systemuiex.model.AppInfo

object AppListProvider {

    val appComparator: Comparator<AppInfo> = compareBy<AppInfo> { it.initial == "#" }
        .thenBy { it.sortKey }
        .thenBy { it.packageName }
        .thenBy { it.selectionKey }

    fun key(context: Context, packageName: String, user: UserHandle): String =
        AppSelectorRepository.key(context, packageName, user)

    fun resolveUser(context: Context, selection: String): UserHandle? =
        AppSelectorRepository.resolveUser(context, selection)

    fun keepSelection(context: Context, selection: String): Boolean =
        AppSelectorRepository.keepSelection(context, selection)

    fun resolveApp(context: Context, selection: String): AppInfo? =
        AppSelectorRepository.resolveApp(context, selection)?.toAppInfo()

    suspend fun getLaunchableApps(context: Context): List<AppInfo> =
        AppSelectorRepository.getLaunchableApps(context).map { it.toAppInfo() }

    private fun SelectableApp.toAppInfo(): AppInfo = AppInfo(
        appName = appName,
        packageName = packageName,
        icon = icon,
        selectionKey = selectionKey,
        profileType = profileType,
        sortKey = sortKey,
    )
}
