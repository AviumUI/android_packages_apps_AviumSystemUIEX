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

import android.graphics.drawable.Drawable
import android.os.UserManager

/**
 * Profile space tabs supported by [AppSelectorScreen].
 */
enum class AppProfileTab(val userType: String) {
    MAIN(UserManager.USER_TYPE_FULL_SYSTEM),
    CLONE(UserManager.USER_TYPE_PROFILE_CLONE),
    PRIVATE(UserManager.USER_TYPE_PROFILE_PRIVATE),
    ;

    fun matches(app: SelectableApp): Boolean = when (this) {
        CLONE -> app.profileType == UserManager.USER_TYPE_PROFILE_CLONE
        PRIVATE -> app.profileType == UserManager.USER_TYPE_PROFILE_PRIVATE
        MAIN -> app.profileType != UserManager.USER_TYPE_PROFILE_CLONE &&
            app.profileType != UserManager.USER_TYPE_PROFILE_PRIVATE
    }

    companion object {
        val ALL: List<AppProfileTab> = listOf(MAIN, CLONE, PRIVATE)
    }
}

/**
 * Presentation state of the system Private Space.
 */
enum class PrivateSpaceState {
    NOT_APPLICABLE,
    NOT_CREATED,
    LOCKED,
    UNLOCKED,
}

/**
 * Immutable representation of a launchable app across user profiles.
 */
data class SelectableApp(
    val appName: String,
    val packageName: String,
    val icon: Drawable,
    val selectionKey: String = packageName,
    val profileType: String = UserManager.USER_TYPE_FULL_SYSTEM,
    val sortKey: String = appName,
) {
    val initial: String
        get() = sortKey.firstOrNull()?.uppercaseChar()?.takeIf { it in 'A'..'Z' }?.toString() ?: "#"
}
