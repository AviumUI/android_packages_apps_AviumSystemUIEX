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

package org.avium.systemuiex.ui.settings

import android.view.HapticFeedbackConstants
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import org.avium.systemuiex.R
import org.avium.systemuiex.ui.components.SettingsCardGroup
import org.avium.systemuiex.ui.components.SettingsCardPosition
import org.avium.systemuiex.ui.components.SettingsFooterInfoCard
import org.avium.systemuiex.ui.components.SettingsPreferenceItem
import org.avium.systemuiex.ui.components.SettingsSectionHeader
import org.avium.systemuiex.ui.components.SettingsSingleChoiceDialog
import org.avium.systemuiex.ui.components.SettingsSliderItem
import org.avium.systemuiex.ui.components.SettingsSwitchItem
import org.avium.systemuiex.ui.components.SystemUIEXScaffold
import org.avium.systemuiex.ui.components.animatedCardShape
import org.avium.systemuiex.util.AppLaunchMode
import org.avium.systemuiex.util.Config
import org.avium.systemuiex.util.PreferenceHelper
import kotlin.math.roundToInt

private enum class TapActionDialogTarget {
    SingleTap,
    DoubleTap,
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun MainSettingsScreen(
    refreshTick: Int,
    onBack: () -> Unit,
    onOpenAppSelection: () -> Unit,
    onOpenBlacklist: () -> Unit,
    onOpenGlobalSidebar: () -> Unit,
) {
    val context = LocalContext.current
    val maxShortcuts = Config.MAX_ICONS - 1

    var selectedAppCount by remember { mutableIntStateOf(0) }
    var blacklistCount by remember { mutableIntStateOf(0) }

    var notifJumpPortrait by remember {
        mutableStateOf(PreferenceHelper.isPopupNotificationJumpPortrait(context, false))
    }
    var notifJumpLandscape by remember {
        mutableStateOf(PreferenceHelper.isPopupNotificationJumpLandscape(context, false))
    }
    var singleTapAction by remember {
        mutableIntStateOf(PreferenceHelper.getPopupSingleTapAction(context, 1))
    }
    var doubleTapAction by remember {
        mutableIntStateOf(PreferenceHelper.getPopupDoubleTapAction(context, 2))
    }

    var popupGestureEnabled by remember {
        mutableStateOf(PreferenceHelper.isPopupGestureEnabled(context, false))
    }
    var launcherGestureEnabled by remember {
        mutableStateOf(PreferenceHelper.isLauncherGestureEnabled(context, false))
    }
    var launchMode by remember {
        mutableStateOf(PreferenceHelper.getAppLaunchMode(context))
    }
    var gestureAreaWidth by remember {
        mutableFloatStateOf(PreferenceHelper.getGestureAreaWidth(context, 20f).coerceIn(20f, 100f))
    }
    var gestureAreaHeight by remember {
        mutableFloatStateOf(PreferenceHelper.getGestureAreaHeight(context, 20f).coerceIn(20f, 100f))
    }

    var activeTapDialog by remember { mutableStateOf<TapActionDialogTarget?>(null) }

    LaunchedEffect(refreshTick) {
        selectedAppCount = PreferenceHelper.getSelectedApps(context).size.coerceAtMost(maxShortcuts)
        val rawBlacklist = PreferenceHelper.getPopupNotificationBlacklist(context)
        blacklistCount = if (rawBlacklist.isBlank()) {
            0
        } else {
            rawBlacklist.split(";").count { it.isNotBlank() }
        }
        notifJumpPortrait = PreferenceHelper.isPopupNotificationJumpPortrait(context, false)
        notifJumpLandscape = PreferenceHelper.isPopupNotificationJumpLandscape(context, false)
        singleTapAction = PreferenceHelper.getPopupSingleTapAction(context, 1)
        doubleTapAction = PreferenceHelper.getPopupDoubleTapAction(context, 2)
        popupGestureEnabled = PreferenceHelper.isPopupGestureEnabled(context, false)
        launcherGestureEnabled = PreferenceHelper.isLauncherGestureEnabled(context, false)
        launchMode = PreferenceHelper.getAppLaunchMode(context)
        gestureAreaWidth = PreferenceHelper.getGestureAreaWidth(context, 20f).coerceIn(20f, 100f)
        gestureAreaHeight = PreferenceHelper.getGestureAreaHeight(context, 20f).coerceIn(20f, 100f)
    }

    val tapActionEntries = stringArrayResource(R.array.popup_tap_action_entries)
    val tapActionValues = stringArrayResource(R.array.popup_tap_action_values)
    val tapActionOptions = remember(tapActionEntries, tapActionValues) {
        tapActionValues.zip(tapActionEntries)
    }

    fun tapActionLabel(actionValue: Int): String {
        val idx = tapActionValues.indexOf(actionValue.toString())
        return if (idx in tapActionEntries.indices) tapActionEntries[idx] else ""
    }

    SystemUIEXScaffold(
        title = stringResource(R.string.app_name),
        showBackButton = true,
        onBack = onBack,
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(top = 8.dp, bottom = 32.dp),
        ) {
            item(key = "hero_banner") {
                HeroIllustrationCard()
            }

            item(key = "section_apps") {
                SettingsSectionHeader(title = stringResource(R.string.app_settings_title))
                SettingsCardGroup {
                    SettingsPreferenceItem(
                        title = stringResource(R.string.manage_label_title),
                        summary = stringResource(R.string.manage_label_summary),
                        badgeText = stringResource(
                            R.string.selected_count_format,
                            selectedAppCount,
                            maxShortcuts,
                        ),
                        showChevron = true,
                        position = SettingsCardPosition.First,
                        onClick = onOpenAppSelection,
                    )
                    SettingsPreferenceItem(
                        title = stringResource(R.string.global_sidebar_title),
                        summary = stringResource(R.string.global_sidebar_summary),
                        showChevron = true,
                        position = SettingsCardPosition.Last,
                        onClick = onOpenGlobalSidebar,
                    )
                }
            }

            item(key = "section_behavior") {
                SettingsSectionHeader(title = stringResource(R.string.popup_behavior_settings))
                SettingsCardGroup {
                    SettingsSwitchItem(
                        title = stringResource(R.string.popup_notification_jump_portrait_title),
                        summary = stringResource(R.string.popup_notification_jump_portrait_summary),
                        checked = notifJumpPortrait,
                        position = SettingsCardPosition.First,
                        onCheckedChange = { enabled ->
                            notifJumpPortrait = enabled
                            PreferenceHelper.setPopupNotificationJumpPortrait(context, enabled)
                        },
                    )
                    SettingsSwitchItem(
                        title = stringResource(R.string.popup_notification_jump_landscape_title),
                        summary = stringResource(R.string.popup_notification_jump_landscape_summary),
                        checked = notifJumpLandscape,
                        position = SettingsCardPosition.Middle,
                        onCheckedChange = { enabled ->
                            notifJumpLandscape = enabled
                            PreferenceHelper.setPopupNotificationJumpLandscape(context, enabled)
                        },
                    )
                    SettingsPreferenceItem(
                        title = stringResource(R.string.popup_notification_blacklist_title),
                        summary = stringResource(R.string.popup_notification_blacklist_summary),
                        badgeText = if (blacklistCount > 0) {
                            stringResource(R.string.blacklist_count_format, blacklistCount)
                        } else {
                            null
                        },
                        showChevron = true,
                        position = SettingsCardPosition.Middle,
                        onClick = onOpenBlacklist,
                    )
                    SettingsPreferenceItem(
                        title = stringResource(R.string.popup_single_tap_action_title),
                        summary = tapActionLabel(singleTapAction),
                        showChevron = true,
                        position = SettingsCardPosition.Middle,
                        onClick = { activeTapDialog = TapActionDialogTarget.SingleTap },
                    )
                    SettingsPreferenceItem(
                        title = stringResource(R.string.popup_double_tap_action_title),
                        summary = tapActionLabel(doubleTapAction),
                        showChevron = true,
                        position = SettingsCardPosition.Last,
                        onClick = { activeTapDialog = TapActionDialogTarget.DoubleTap },
                    )
                }
            }

            item(key = "section_gestures") {
                SettingsSectionHeader(title = stringResource(R.string.gesture_settings))
                SettingsCardGroup {
                    SettingsSwitchItem(
                        title = stringResource(R.string.popup_gesture),
                        summary = stringResource(R.string.popup_gesture_summary),
                        checked = popupGestureEnabled,
                        position = SettingsCardPosition.First,
                        onCheckedChange = { enabled ->
                            popupGestureEnabled = enabled
                            PreferenceHelper.setPopupGestureEnabled(context, enabled)
                        },
                    )
                    SettingsSwitchItem(
                        title = stringResource(R.string.launcher_gesture_title),
                        summary = stringResource(R.string.launcher_gesture_summary),
                        checked = launcherGestureEnabled,
                        position = SettingsCardPosition.Middle,
                        onCheckedChange = { enabled ->
                            launcherGestureEnabled = enabled
                            PreferenceHelper.setLauncherGestureEnabled(context, enabled)
                        },
                    )
                    LaunchModeCardItem(
                        selectedMode = launchMode,
                        position = SettingsCardPosition.Middle,
                        onModeSelected = { mode ->
                            launchMode = mode
                            PreferenceHelper.setAppLaunchMode(context, mode)
                        },
                    )
                    GestureZonePreviewCard(
                        widthDp = gestureAreaWidth,
                        heightDp = gestureAreaHeight,
                        gestureEnabled = popupGestureEnabled,
                        position = SettingsCardPosition.Middle,
                    )
                    SettingsSliderItem(
                        title = stringResource(R.string.gesture_area_width_title),
                        value = gestureAreaWidth,
                        valueRange = 20f..100f,
                        position = SettingsCardPosition.Middle,
                        onValueChange = { value ->
                            if (value != gestureAreaWidth) {
                                gestureAreaWidth = value
                                PreferenceHelper.setGestureAreaWidth(context, value)
                            }
                        },
                    )
                    SettingsSliderItem(
                        title = stringResource(R.string.gesture_area_height_title),
                        value = gestureAreaHeight,
                        valueRange = 20f..100f,
                        position = SettingsCardPosition.Last,
                        onValueChange = { value ->
                            if (value != gestureAreaHeight) {
                                gestureAreaHeight = value
                                PreferenceHelper.setGestureAreaHeight(context, value)
                            }
                        },
                    )
                }
                SettingsFooterInfoCard(text = stringResource(R.string.gesture_area_warning))
            }
        }
    }

    when (activeTapDialog) {
        TapActionDialogTarget.SingleTap -> {
            SettingsSingleChoiceDialog(
                title = stringResource(R.string.popup_single_tap_action_title),
                options = tapActionOptions,
                selectedValue = singleTapAction.toString(),
                onSelect = { value ->
                    val parsed = value.toIntOrNull() ?: 1
                    singleTapAction = parsed
                    PreferenceHelper.setPopupSingleTapAction(context, parsed)
                },
                onDismiss = { activeTapDialog = null },
            )
        }
        TapActionDialogTarget.DoubleTap -> {
            SettingsSingleChoiceDialog(
                title = stringResource(R.string.popup_double_tap_action_title),
                options = tapActionOptions,
                selectedValue = doubleTapAction.toString(),
                onSelect = { value ->
                    val parsed = value.toIntOrNull() ?: 2
                    doubleTapAction = parsed
                    PreferenceHelper.setPopupDoubleTapAction(context, parsed)
                },
                onDismiss = { activeTapDialog = null },
            )
        }
        null -> Unit
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun HeroIllustrationCard() {
    var visible by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { visible = true }

    val fastEffects = MaterialTheme.motionScheme.fastEffectsSpec<Float>()
    val defaultSpatial = MaterialTheme.motionScheme.defaultSpatialSpec<Float>()

    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(fastEffects) + scaleIn(initialScale = 0.94f, animationSpec = defaultSpatial),
    ) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 4.dp),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Image(
                    painter = painterResource(R.drawable.ic_home_page),
                    contentDescription = null,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .height(148.dp)
                        .fillMaxWidth(),
                )
                Spacer(Modifier.height(14.dp))
                Text(
                    text = stringResource(R.string.main_hint),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = stringResource(R.string.main_ps),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}

private data class LaunchModeOption(
    val mode: AppLaunchMode,
    val labelRes: Int,
    val descRes: Int,
    val iconRes: Int,
)

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun LaunchModeCardItem(
    selectedMode: AppLaunchMode,
    position: SettingsCardPosition,
    onModeSelected: (AppLaunchMode) -> Unit,
) {
    val shape = animatedCardShape(position)
    val view = LocalView.current
    val options = remember {
        listOf(
            LaunchModeOption(
                mode = AppLaunchMode.BUBBLE,
                labelRes = R.string.app_launch_mode_bubble,
                descRes = R.string.app_launch_mode_bubble_desc,
                iconRes = R.drawable.ic_launch_mode_bubble,
            ),
            LaunchModeOption(
                mode = AppLaunchMode.FREE_WINDOW,
                labelRes = R.string.app_launch_mode_lightweight,
                descRes = R.string.app_launch_mode_window_desc,
                iconRes = R.drawable.ic_launch_mode_window,
            ),
            LaunchModeOption(
                mode = AppLaunchMode.NORMAL,
                labelRes = R.string.app_launch_mode_normal,
                descRes = R.string.app_launch_mode_normal_desc,
                iconRes = R.drawable.ic_launch_mode_normal,
            ),
        )
    }
    val selectedOption = options.first { it.mode == selectedMode }
    val fastEffects = MaterialTheme.motionScheme.fastEffectsSpec<Float>()
    val fastSpatial = MaterialTheme.motionScheme.fastSpatialSpec<Float>()

    Surface(
        shape = shape,
        color = MaterialTheme.colorScheme.surfaceBright,
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .animateContentSize(MaterialTheme.motionScheme.defaultSpatialSpec())
                .padding(horizontal = 16.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.app_launch_mode_title),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primaryContainer,
                ) {
                    AnimatedContent(
                        targetState = selectedOption.labelRes,
                        transitionSpec = {
                            fadeIn(fastEffects) togetherWith fadeOut(fastEffects)
                        },
                        label = "launchModePillLabel",
                    ) { labelRes ->
                        Text(
                            text = stringResource(labelRes),
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp),
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                        )
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .selectableGroup(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                options.forEach { option ->
                    val selected = option.mode == selectedMode
                    val interactionSource = remember { MutableInteractionSource() }
                    val pressed by interactionSource.collectIsPressedAsState()
                    val tileScale by animateFloatAsState(
                        targetValue = when {
                            pressed -> 0.94f
                            selected -> 1f
                            else -> 0.98f
                        },
                        animationSpec = fastSpatial,
                        label = "launchModeTileScale",
                    )
                    val tileBg by animateColorAsState(
                        targetValue = if (selected) {
                            MaterialTheme.colorScheme.primaryContainer
                        } else {
                            MaterialTheme.colorScheme.surfaceContainerHigh
                        },
                        animationSpec = MaterialTheme.motionScheme.fastEffectsSpec(),
                        label = "launchModeTileBg",
                    )
                    val borderColor by animateColorAsState(
                        targetValue = if (selected) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            Color.Transparent
                        },
                        animationSpec = MaterialTheme.motionScheme.fastEffectsSpec(),
                        label = "launchModeTileBorder",
                    )
                    val iconContainerColor by animateColorAsState(
                        targetValue = if (selected) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.surfaceContainerHighest
                        },
                        animationSpec = MaterialTheme.motionScheme.fastEffectsSpec(),
                        label = "launchModeIconBg",
                    )
                    val iconTint by animateColorAsState(
                        targetValue = if (selected) {
                            MaterialTheme.colorScheme.onPrimary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        animationSpec = MaterialTheme.motionScheme.fastEffectsSpec(),
                        label = "launchModeIconTint",
                    )
                    val labelColor by animateColorAsState(
                        targetValue = if (selected) {
                            MaterialTheme.colorScheme.onPrimaryContainer
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        animationSpec = MaterialTheme.motionScheme.fastEffectsSpec(),
                        label = "launchModeLabelColor",
                    )
                    val tileCorner by animateDpAsState(
                        targetValue = if (selected) 20.dp else 14.dp,
                        animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
                        label = "launchModeTileCorner",
                    )
                    val tileShape = RoundedCornerShape(tileCorner.coerceAtLeast(0.dp))

                    Surface(
                        shape = tileShape,
                        color = tileBg,
                        border = BorderStroke(1.5.dp, borderColor),
                        modifier = Modifier
                            .weight(1f)
                            .graphicsLayer {
                                scaleX = tileScale
                                scaleY = tileScale
                            }
                            .clip(tileShape)
                            .selectable(
                                selected = selected,
                                interactionSource = interactionSource,
                                indication = LocalIndication.current,
                                role = Role.RadioButton,
                                onClick = {
                                    if (!selected) {
                                        view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                        onModeSelected(option.mode)
                                    }
                                },
                            ),
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 8.dp, vertical = 14.dp),
                        ) {
                            androidx.compose.animation.AnimatedVisibility(
                                visible = selected,
                                enter = fadeIn(fastEffects) + scaleIn(initialScale = 0.5f, animationSpec = fastSpatial),
                                exit = fadeOut(fastEffects) + scaleOut(targetScale = 0.5f, animationSpec = fastSpatial),
                                modifier = Modifier.align(Alignment.TopEnd),
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(16.dp),
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Filled.Check,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onPrimary,
                                            modifier = Modifier.size(11.dp),
                                        )
                                    }
                                }
                            }

                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = iconContainerColor,
                                    modifier = Modifier.size(40.dp),
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            painter = painterResource(option.iconRes),
                                            contentDescription = null,
                                            tint = iconTint,
                                            modifier = Modifier.size(20.dp),
                                        )
                                    }
                                }
                                Text(
                                    text = stringResource(option.labelRes),
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                    ),
                                    color = labelColor,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    textAlign = TextAlign.Center,
                                )
                            }
                        }
                    }
                }
            }

            AnimatedContent(
                targetState = selectedOption.descRes,
                transitionSpec = {
                    fadeIn(fastEffects) togetherWith fadeOut(fastEffects)
                },
                label = "launchModeDescription",
            ) { descRes ->
                Text(
                    text = stringResource(descRes),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun GestureZonePreviewCard(
    widthDp: Float,
    heightDp: Float,
    gestureEnabled: Boolean,
    position: SettingsCardPosition,
) {
    val shape = animatedCardShape(position)
    val spatialDp = MaterialTheme.motionScheme.defaultSpatialSpec<Dp>()
    val effectsColor = MaterialTheme.motionScheme.fastEffectsSpec<Color>()

    // Map 20..100 dp proportionally into the miniature phone frame preview.
    val previewZoneWidth by animateDpAsState(
        targetValue = (14f + ((widthDp - 20f) / 80f).coerceIn(0f, 1f) * 34f).dp,
        animationSpec = spatialDp,
        label = "previewZoneWidth",
    )
    val previewZoneHeight by animateDpAsState(
        targetValue = (20f + ((heightDp - 20f) / 80f).coerceIn(0f, 1f) * 44f).dp,
        animationSpec = spatialDp,
        label = "previewZoneHeight",
    )
    val zoneColor by animateColorAsState(
        targetValue = if (gestureEnabled) {
            MaterialTheme.colorScheme.primary.copy(alpha = 0.42f)
        } else {
            MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
        },
        animationSpec = effectsColor,
        label = "previewZoneColor",
    )
    val zoneBorderColor by animateColorAsState(
        targetValue = if (gestureEnabled) {
            MaterialTheme.colorScheme.primary
        } else {
            MaterialTheme.colorScheme.outline
        },
        animationSpec = effectsColor,
        label = "previewZoneBorderColor",
    )

    Surface(
        shape = shape,
        color = MaterialTheme.colorScheme.surfaceBright,
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = stringResource(R.string.gesture_area_preview_title),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                AnimatedContent(
                    targetState = widthDp.roundToInt() to heightDp.roundToInt(),
                    transitionSpec = { fadeIn() togetherWith fadeOut() },
                    label = "gestureDimensionsText",
                ) { (w, h) ->
                    Text(
                        text = stringResource(R.string.gesture_area_preview_summary, w, h),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            // Miniature bottom-of-screen schematic showing live left & right trigger zones.
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHighest,
                border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier
                    .width(120.dp)
                    .height(78.dp),
            ) {
                Box(modifier = Modifier.fillMaxSize()) {
                    // Left trigger zone
                    Surface(
                        shape = RoundedCornerShape(topEnd = 10.dp),
                        color = zoneColor,
                        border = BorderStroke(1.dp, zoneBorderColor),
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .width(previewZoneWidth)
                            .height(previewZoneHeight),
                    ) {}

                    // Right trigger zone
                    Surface(
                        shape = RoundedCornerShape(topStart = 10.dp),
                        color = zoneColor,
                        border = BorderStroke(1.dp, zoneBorderColor),
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .width(previewZoneWidth)
                            .height(previewZoneHeight),
                    ) {}

                    // Bottom gesture pill indicator
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = 6.dp)
                            .width(34.dp)
                            .height(3.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)),
                    )
                }
            }
        }
    }
}
