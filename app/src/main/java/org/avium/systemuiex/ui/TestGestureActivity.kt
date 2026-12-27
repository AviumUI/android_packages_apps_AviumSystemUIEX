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

package org.avium.systemuiex.ui

import android.content.Intent
import android.os.Bundle
import android.view.HapticFeedbackConstants
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import org.avium.systemuiex.MainActivity
import org.avium.systemuiex.R
import org.avium.systemuiex.service.GestureService
import org.avium.systemuiex.ui.components.SettingsCardGroup
import org.avium.systemuiex.ui.components.SettingsCardPosition
import org.avium.systemuiex.ui.components.SettingsPreferenceItem
import org.avium.systemuiex.ui.components.SystemUIEXScaffold
import org.avium.systemuiex.ui.theme.SystemUIEXTheme

class TestGestureActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        title = getString(R.string.gesture_test_title)
        setContent {
            SystemUIEXTheme {
                TestGestureScreen(
                    onBack = { finish() },
                    onSimulateGesture = { isLeft -> simulateGesture(isLeft) },
                    onOpenSettings = {
                        startActivity(Intent(this, MainActivity::class.java))
                    },
                )
            }
        }
    }

    private fun simulateGesture(isLeft: Boolean) {
        Toast.makeText(
            this,
            if (isLeft) R.string.gesture_test_toast_left else R.string.gesture_test_toast_right,
            Toast.LENGTH_SHORT,
        ).show()
        GestureService.startViaPendingIntent(this, isLeft)
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun TestGestureScreen(
    onBack: () -> Unit,
    onSimulateGesture: (Boolean) -> Unit,
    onOpenSettings: () -> Unit,
) {
    val view = LocalView.current

    SystemUIEXScaffold(
        title = stringResource(R.string.gesture_test_title),
        showBackButton = true,
        onBack = onBack,
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(top = 8.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            item(key = "test_card") {
                Surface(
                    shape = RoundedCornerShape(28.dp),
                    color = MaterialTheme.colorScheme.surfaceBright,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.gesture_test_title),
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = stringResource(R.string.gesture_test_subtitle),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(Modifier.height(4.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            SpringActionButton(
                                text = stringResource(R.string.gesture_test_left),
                                isPrimary = true,
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                                        contentDescription = null,
                                        modifier = Modifier.size(20.dp),
                                    )
                                },
                                onClick = {
                                    view.performHapticFeedback(HapticFeedbackConstants.CONTEXT_CLICK)
                                    onSimulateGesture(true)
                                },
                                modifier = Modifier.weight(1f),
                            )
                            SpringActionButton(
                                text = stringResource(R.string.gesture_test_right),
                                isPrimary = false,
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                        contentDescription = null,
                                        modifier = Modifier.size(20.dp),
                                    )
                                },
                                onClick = {
                                    view.performHapticFeedback(HapticFeedbackConstants.CONTEXT_CLICK)
                                    onSimulateGesture(false)
                                },
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }
            }

            item(key = "open_settings_entry") {
                SettingsCardGroup {
                    SettingsPreferenceItem(
                        title = stringResource(R.string.gesture_test_open_settings),
                        summary = stringResource(R.string.popupview_summary),
                        position = SettingsCardPosition.Single,
                        showChevron = true,
                        icon = {
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.secondaryContainer,
                                modifier = Modifier.size(40.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Settings,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                    modifier = Modifier.padding(10.dp),
                                )
                            }
                        },
                        onClick = onOpenSettings,
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun SpringActionButton(
    text: String,
    isPrimary: Boolean,
    leadingIcon: @Composable () -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.94f else 1f,
        animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
        label = "testButtonPressScale",
    )

    val buttonModifier = modifier
        .defaultMinSize(minHeight = 52.dp)
        .graphicsLayer {
            scaleX = scale
            scaleY = scale
        }

    if (isPrimary) {
        Button(
            onClick = onClick,
            shapes = ButtonDefaults.shapes(),
            interactionSource = interactionSource,
            modifier = buttonModifier,
        ) {
            leadingIcon()
            Spacer(Modifier.width(4.dp))
            Text(text = text)
        }
    } else {
        FilledTonalButton(
            onClick = onClick,
            shapes = ButtonDefaults.shapes(),
            interactionSource = interactionSource,
            modifier = buttonModifier,
        ) {
            leadingIcon()
            Spacer(Modifier.width(4.dp))
            Text(text = text)
        }
    }
}
