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

package org.avium.appselector

import android.content.Context
import android.content.pm.LauncherApps
import android.icu.text.Transliterator
import android.os.Process
import android.os.UserHandle
import android.os.UserManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.Locale

/**
 * Profile-aware app resolver and loader shared across Avium apps.
 */
object AppSelectorRepository {

    private val romanizer by lazy {
        Transliterator.getInstance("Han-Latin; Latin-ASCII")
    }

    @Synchronized
    fun sortKey(label: CharSequence): String =
        romanizer.transliterate(label.toString().trim()).lowercase(Locale.ROOT)

    val appComparator: Comparator<SelectableApp> =
        compareBy<SelectableApp> { it.initial == "#" }
            .thenBy { it.sortKey }
            .thenBy { it.packageName }
            .thenBy { it.selectionKey }

    fun profileType(context: Context, user: UserHandle): String {
        if (user == Process.myUserHandle()) return UserManager.USER_TYPE_FULL_SYSTEM
        return try {
            val users = context.createContextAsUser(user, 0)
                .getSystemService(UserManager::class.java)
            when {
                users.isCloneProfile -> UserManager.USER_TYPE_PROFILE_CLONE
                users.isPrivateProfile -> UserManager.USER_TYPE_PROFILE_PRIVATE
                else -> UserManager.USER_TYPE_FULL_SYSTEM
            }
        } catch (_: SecurityException) {
            UserManager.USER_TYPE_FULL_SYSTEM
        }
    }

    /**
     * Builds a stable selection key for an app in [user].
     * Current user uses plain packageName; other profiles prefix the user serial number.
     */
    fun key(context: Context, packageName: String, user: UserHandle): String {
        if (user == Process.myUserHandle()) return packageName
        val users = context.getSystemService(UserManager::class.java)
        return "${users.getSerialNumberForUser(user)}:$packageName"
    }

    private fun isUserAvailable(users: UserManager, user: UserHandle): Boolean {
        if (user == Process.myUserHandle()) return true
        return try {
            !users.isQuietModeEnabled(user) && users.isUserUnlocked(user)
        } catch (_: SecurityException) {
            false
        }
    }

    fun resolveUser(context: Context, selection: String): UserHandle? {
        if (!selection.contains(':')) return Process.myUserHandle()
        val serial = selection.substringBefore(':').toLongOrNull() ?: return null
        val users = context.getSystemService(UserManager::class.java)
        val user = try {
            users.getUserForSerialNumber(serial)
        } catch (_: SecurityException) {
            null
        } ?: return null
        val launcher = context.getSystemService(LauncherApps::class.java)
        return user.takeIf {
            launcher.profiles.contains(it) && isUserAvailable(users, it)
        }
    }

    fun keepSelection(context: Context, selection: String): Boolean {
        val users = context.getSystemService(UserManager::class.java)
        val user = if (selection.contains(':')) {
            val serial = selection.substringBefore(':').toLongOrNull() ?: return false
            try {
                users.getUserForSerialNumber(serial) ?: return false
            } catch (_: SecurityException) {
                return true
            }
        } else {
            Process.myUserHandle()
        }
        // Keep temporarily unavailable profiles, but reclaim slots for uninstalled apps.
        if (!isUserAvailable(users, user)) return true
        return try {
            context.getSystemService(LauncherApps::class.java)
                .getActivityList(selection.substringAfter(':'), user).isNotEmpty()
        } catch (_: SecurityException) {
            true
        } catch (_: IllegalStateException) {
            true
        }
    }

    fun resolveApp(context: Context, selection: String): SelectableApp? =
        try {
            resolveAvailableApp(context, selection)
        } catch (_: SecurityException) {
            null
        } catch (_: IllegalStateException) {
            null
        }

    private fun resolveAvailableApp(context: Context, selection: String): SelectableApp? {
        val user = resolveUser(context, selection) ?: return null
        val launcher = context.getSystemService(LauncherApps::class.java)
        val activity =
            launcher.getActivityList(selection.substringAfter(':'), user).firstOrNull()
                ?: return null
        return SelectableApp(
            appName = context.packageManager.getUserBadgedLabel(activity.label, user).toString(),
            packageName = activity.componentName.packageName,
            icon = activity.getBadgedIcon(context.resources.displayMetrics.densityDpi),
            selectionKey = key(context, activity.componentName.packageName, user),
            profileType = profileType(context, user),
            sortKey = sortKey(activity.label),
        )
    }

    suspend fun getLaunchableApps(context: Context): List<SelectableApp> =
        withContext(Dispatchers.IO) {
            val launcher = context.getSystemService(LauncherApps::class.java)
            val users = context.getSystemService(UserManager::class.java)
            launcher.profiles
                .filter { isUserAvailable(users, it) }
                .flatMap { user ->
                    val activities = try {
                        launcher.getActivityList(null, user)
                    } catch (_: SecurityException) {
                        emptyList()
                    } catch (_: IllegalStateException) {
                        emptyList()
                    }
                    val type = profileType(context, user)
                    activities.map { activity ->
                        SelectableApp(
                            appName = context.packageManager
                                .getUserBadgedLabel(activity.label, user)
                                .toString(),
                            packageName = activity.componentName.packageName,
                            icon = activity.getBadgedIcon(context.resources.displayMetrics.densityDpi),
                            selectionKey = key(context, activity.componentName.packageName, user),
                            profileType = type,
                            sortKey = sortKey(activity.label),
                        )
                    }
                }
                .distinctBy { it.selectionKey }
                .sortedWith(appComparator)
        }

    fun findPrivateProfile(context: Context): UserHandle? {
        val launcher = context.getSystemService(LauncherApps::class.java)
        return launcher.profiles.firstOrNull { user ->
            try {
                context.createContextAsUser(user, 0)
                    .getSystemService(UserManager::class.java)
                    .isPrivateProfile
            } catch (_: SecurityException) {
                false
            }
        }
    }

    fun getPrivateSpaceState(context: Context, activeTab: AppProfileTab): PrivateSpaceState {
        if (activeTab != AppProfileTab.PRIVATE) return PrivateSpaceState.NOT_APPLICABLE
        val user = findPrivateProfile(context) ?: return PrivateSpaceState.NOT_CREATED
        val users = context.getSystemService(UserManager::class.java)
        return try {
            if (users.isQuietModeEnabled(user) || !users.isUserUnlocked(user)) {
                PrivateSpaceState.LOCKED
            } else {
                PrivateSpaceState.UNLOCKED
            }
        } catch (_: SecurityException) {
            PrivateSpaceState.LOCKED
        }
    }

    suspend fun requestPrivateSpaceLock(context: Context, lock: Boolean, user: UserHandle) {
        val users = context.getSystemService(UserManager::class.java)
        withContext(Dispatchers.IO) {
            users.requestQuietModeEnabled(lock, user)
        }
    }
}
