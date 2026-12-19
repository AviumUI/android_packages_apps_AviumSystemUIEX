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

import android.app.ActivityOptions
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.pm.LauncherApps
import android.os.Process
import android.os.UserHandle
import android.widget.Toast
import org.avium.systemuiex.R

object AppLauncher {

    fun launchApp(context: Context, selection: String) {
        val user =
            AppListProvider.resolveUser(context, selection) ?: return showLaunchFailToast(context)
        val packageName = selection.substringAfter(':')
        val launchMode = PreferenceHelper.getAppLaunchMode(context)

        try {
            when (launchMode) {
                AppLaunchMode.BUBBLE -> launchAsBubble(context, packageName, user)
                AppLaunchMode.FREE_WINDOW -> launchAsFreeWindow(context, packageName, user)
                AppLaunchMode.NORMAL -> launchWithLauncher3Method(context, packageName, user)
            }
        } catch (_: SecurityException) {
            showLaunchFailToast(context)
        } catch (_: ActivityNotFoundException) {
            showLaunchFailToast(context)
        } catch (_: IllegalStateException) {
            showLaunchFailToast(context)
        }
    }

    private fun launchAsBubble(
        context: Context,
        packageName: String,
        user: UserHandle,
    ) {
        val intent = Intent("org.avium.LAUNCH_BUBBLE").apply {
            putExtra("package_name", packageName)
            putExtra(Intent.EXTRA_USER_HANDLE, user.identifier)
            setPackage("com.android.systemui")
            addFlags(Intent.FLAG_RECEIVER_INCLUDE_BACKGROUND)
        }
        context.sendBroadcast(intent)
    }

    private fun launchAsFreeWindow(
        context: Context,
        packageName: String,
        user: UserHandle,
    ) {
        val launcher = context.getSystemService(LauncherApps::class.java)
        val activity = launcher.getActivityList(packageName, user).firstOrNull()
        if (activity != null) {
            val miniWindowOptions =
                ActivityOptions.makeBasic().apply { setLaunchWindowingMode(102) }
            launcher.startMainActivity(
                activity.componentName,
                user,
                null,
                miniWindowOptions.toBundle(),
            )
        } else {
            showLaunchFailToast(context)
        }
    }

    /**
     * Mirrors Launcher3's ActivityContext.startActivitySafely / AppInfo.makeLaunchIntent:
     * builds a standard ACTION_MAIN + CATEGORY_LAUNCHER intent with NEW_TASK | RESET_TASK_IF_NEEDED
     * and MODE_BACKGROUND_ACTIVITY_START_ALLOWED, using startActivity for the current user
     * and LauncherApps.startMainActivity for other profiles.
     */
    private fun launchWithLauncher3Method(
        context: Context,
        packageName: String,
        user: UserHandle,
    ) {
        val launcher = context.getSystemService(LauncherApps::class.java)
        val activity = launcher.getActivityList(packageName, user).firstOrNull()
        if (activity == null) {
            showLaunchFailToast(context)
            return
        }

        val options = ActivityOptions.makeBasic().apply {
            setPendingIntentBackgroundActivityStartMode(
                ActivityOptions.MODE_BACKGROUND_ACTIVITY_START_ALLOWED,
            )
        }
        val optsBundle = options.toBundle()

        if (user == Process.myUserHandle()) {
            val intent = Intent(Intent.ACTION_MAIN)
                .addCategory(Intent.CATEGORY_LAUNCHER)
                .setComponent(activity.componentName)
                .setFlags(
                    Intent.FLAG_ACTIVITY_NEW_TASK or
                        Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED,
                )
            context.startActivity(intent, optsBundle)
        } else {
            launcher.startMainActivity(
                activity.componentName,
                user,
                null,
                optsBundle,
            )
        }
    }

    private fun showLaunchFailToast(context: Context) {
        Toast.makeText(context, context.getString(R.string.cannot_launch_app), Toast.LENGTH_SHORT)
            .show()
    }
}
