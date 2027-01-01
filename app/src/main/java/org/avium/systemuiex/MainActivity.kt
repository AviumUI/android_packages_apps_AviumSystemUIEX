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

package org.avium.systemuiex

import android.content.ComponentName
import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import org.avium.systemuiex.ui.selection.AppSelectionActivity
import org.avium.systemuiex.ui.settings.MainSettingsScreen
import org.avium.systemuiex.ui.theme.SystemUIEXTheme

class MainActivity : ComponentActivity() {

    private var refreshTick by mutableIntStateOf(0)

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        title = getString(R.string.app_name)
        setContent {
            SystemUIEXTheme {
                MainSettingsScreen(
                    refreshTick = refreshTick,
                    onBack = { finish() },
                    onOpenAppSelection = {
                        startActivity(Intent(this, AppSelectionActivity::class.java))
                    },
                    onOpenBlacklist = {
                        val intent = Intent(this, AppSelectionActivity::class.java).apply {
                            putExtra(
                                AppSelectionActivity.EXTRA_MODE,
                                AppSelectionActivity.MODE_BLACKLIST,
                            )
                        }
                        startActivity(intent)
                    },
                    onOpenGlobalSidebar = { openMiFreeform() },
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        refreshTick++
    }

    private fun openMiFreeform() {
        val intent = Intent().apply {
            component = ComponentName(
                "org.avium.smartsidebar",
                "org.avium.smartsidebar.SidebarSettingsActivity",
            )
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        try {
            startActivity(intent)
        } catch (_: Exception) {
            Toast.makeText(this, R.string.global_sidebar_unavailable, Toast.LENGTH_SHORT).show()
        }
    }
}
