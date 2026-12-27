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

import android.app.ActivityOptions
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.IntentSender
import android.content.pm.PackageManager
import android.graphics.drawable.Drawable
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.RemoteCallback
import android.os.SystemClock
import android.os.UserHandle
import android.view.MotionEvent
import android.view.WindowManager
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.rememberTransition
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import org.avium.systemuiex.R
import org.avium.systemuiex.ui.components.DrawableImage
import org.avium.systemuiex.ui.components.animatedCardShape
import org.avium.systemuiex.ui.components.cardPositionFor
import org.avium.systemuiex.ui.theme.SystemUIEXTheme

/** The system server owns the launch capabilities; this activity only returns the user decision. */
class AppLaunchApprovalActivity : ComponentActivity() {

    private class ApprovalRequestViewModel : ViewModel() {
        var initialized = false
        var reply: RemoteCallback? = null
        var replied by mutableStateOf(false)
        var selection = -1
        var approvalAction by mutableIntStateOf(0)
        var result: Bundle? = null
        var activity: AppLaunchApprovalActivity? = null
    }

    private data class CandidateItem(
        val displayLabel: String,
        val icon: Drawable?,
    )

    private lateinit var request: ApprovalRequestViewModel
    private val replied: Boolean get() = ::request.isInitialized && request.replied
    private val mainHandler = Handler(Looper.getMainLooper())
    private val expiryCallback = Runnable { expireRequestIfNeeded() }
    private val finishCallback = Runnable {
        if (!isFinishing && !isDestroyed) finish()
    }
    private val expiresAt: Long
        get() = intent.getLongExtra("expiresAtElapsedRealtime", Long.MAX_VALUE)

    private val availabilityReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            val user = intent.getParcelableExtra(Intent.EXTRA_USER, UserHandle::class.java) ?: return
            val candidates = this@AppLaunchApprovalActivity.intent.getIntArrayExtra("spaceUserIds") ?: return
            val selectedUser = candidates.getOrNull(request.selection)
            if (user.identifier == selectedUser ||
                (selectedUser == null && candidates.contains(user.identifier))
            ) {
                respond(-1, ACTION_DENY, animateExit = false)
            }
        }
    }

    override fun dispatchTouchEvent(ev: MotionEvent): Boolean {
        val obscured = (ev.flags and
            (MotionEvent.FLAG_WINDOW_IS_OBSCURED or MotionEvent.FLAG_WINDOW_IS_PARTIALLY_OBSCURED)) != 0
        if (obscured) {
            return true
        }
        return super.dispatchTouchEvent(ev)
    }

    private fun expireRequestIfNeeded(): Boolean {
        if (SystemClock.elapsedRealtime() < expiresAt) return false
        if (!isFinishing && !isDestroyed) {
            if (::request.isInitialized) request.result = null
            Toast.makeText(this, R.string.app_launch_expired, Toast.LENGTH_LONG).show()
            if (!replied) respond(-1, ACTION_DENY, animateExit = false) else finish()
        }
        return true
    }

    override fun onStart() {
        super.onStart()
        if (!::request.isInitialized) return
        request.activity = this
        registerReceiver(
            availabilityReceiver,
            IntentFilter().apply {
                addAction(Intent.ACTION_PROFILE_UNAVAILABLE)
                addAction(Intent.ACTION_PROFILE_INACCESSIBLE)
                addAction(Intent.ACTION_PROFILE_REMOVED)
            },
            RECEIVER_EXPORTED,
        )
        if (expireRequestIfNeeded()) return
        if (expiresAt != Long.MAX_VALUE) {
            mainHandler.postDelayed(
                expiryCallback,
                (expiresAt - SystemClock.elapsedRealtime()).coerceAtLeast(0L),
            )
        }
        deliverResponse()
    }

    override fun onStop() {
        mainHandler.removeCallbacks(expiryCallback)
        if (::request.isInitialized) {
            runCatching { unregisterReceiver(availabilityReceiver) }
            if (request.activity === this) request.activity = null
            if (!isChangingConfigurations && !replied) respond(-1, ACTION_DENY, animateExit = false)
        }
        super.onStop()
    }

    private fun targetIcon(userId: Int? = null, selection: Int = -1): Drawable? {
        val packageName = intent.getStringArrayExtra("targetPackages")?.getOrNull(selection)
            ?: intent.getStringExtra("targetPackage")
            ?: return null
        return try {
            val targetContext = if (userId == null || userId < 0) {
                this
            } else {
                createContextAsUser(UserHandle.of(userId), 0)
            }
            val base = targetContext.packageManager.getApplicationIcon(packageName)
            if (userId == null || userId < 0) {
                base
            } else {
                packageManager.getUserBadgedIcon(base, UserHandle.of(userId))
            }
        } catch (_: PackageManager.NameNotFoundException) {
            null
        } catch (_: SecurityException) {
            null
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        overrideActivityTransition(OVERRIDE_TRANSITION_OPEN, 0, 0)
        overrideActivityTransition(OVERRIDE_TRANSITION_CLOSE, 0, 0)
        super.onCreate(savedInstanceState)

        request = ViewModelProvider(
            this,
            object : ViewModelProvider.Factory {
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    @Suppress("UNCHECKED_CAST")
                    return ApprovalRequestViewModel() as T
                }
            },
        )[ApprovalRequestViewModel::class.java]
        val freshRequest = !request.initialized
        if (freshRequest) {
            request.initialized = true
            request.reply = intent.getParcelableExtra("callback", RemoteCallback::class.java)
            request.selection = savedInstanceState?.getInt("selection", -1) ?: -1
        }

        window.addSystemFlags(WindowManager.LayoutParams.SYSTEM_FLAG_HIDE_NON_SYSTEM_OVERLAY_WINDOWS)

        val rawLabels = intent.getStringArrayExtra("labels")?.copyOf()
        if (request.reply == null ||
            rawLabels.isNullOrEmpty() ||
            (freshRequest && savedInstanceState?.getBoolean("replied", false) == true)
        ) {
            finish()
            return
        }
        if (expireRequestIfNeeded()) return

        val spaces = intent.getIntArrayExtra("spaces")
        val spaceUserIds = intent.getIntArrayExtra("spaceUserIds")
        val candidates = rawLabels.indices.map { index ->
            val spaceRes = when (spaces?.getOrNull(index)) {
                1 -> R.string.profile_clone
                2 -> R.string.profile_private
                3 -> R.string.profile_work
                else -> R.string.profile_main
            }
            val displayLabel = "${getString(spaceRes)} · ${rawLabels[index]}"
            val uid = spaceUserIds?.getOrNull(index)
            CandidateItem(displayLabel = displayLabel, icon = targetIcon(uid, index))
        }

        val isSingle = candidates.size == 1
        val destination = if (isSingle) {
            candidates[0].displayLabel
        } else {
            getString(R.string.app_launch_another_app)
        }
        val sourceLabel = intent.getCharSequenceExtra("source") ?: ""
        val titleText = getString(R.string.app_launch_request, sourceLabel, destination)
        val subtitleText = if (isSingle) {
            destination
        } else {
            getString(R.string.app_launch_choose_after_approval)
        }
        val singleIcon = if (isSingle) candidates[0].icon else null

        setContent {
            SystemUIEXTheme {
                ApprovalOverlay(
                    animateEntrance = savedInstanceState == null,
                    replied = request.replied,
                    approvalAction = request.approvalAction,
                    candidates = candidates,
                    singleIcon = singleIcon,
                    titleText = titleText,
                    subtitleText = subtitleText,
                    onDeny = { respond(-1, ACTION_DENY, animateExit = true) },
                    onApprove = { action ->
                        if (replied || request.approvalAction != ACTION_DENY) return@ApprovalOverlay
                        request.approvalAction = action
                        if (candidates.size == 1) {
                            request.selection = 0
                            respond(0, action, animateExit = true)
                        }
                    },
                    onSelectDestination = { choice ->
                        if (replied || request.approvalAction == ACTION_DENY) return@ApprovalOverlay
                        request.selection = choice
                        respond(choice, request.approvalAction, animateExit = true)
                    },
                )
            }
        }
    }

    private fun respond(choice: Int, action: Int, animateExit: Boolean) {
        if (replied || (action != ACTION_DENY && expireRequestIfNeeded())) return
        request.replied = true
        val pending = request
        pending.reply?.sendResult(
            Bundle().apply {
                putInt("choice", choice)
                putInt("action", action)
                putParcelable(
                    "response",
                    RemoteCallback(
                        { result ->
                            pending.result = (result ?: Bundle()).apply { putInt("action", action) }
                            pending.activity?.deliverResponse()
                        },
                        Handler(mainLooper),
                    ),
                )
            },
        )
        if (action == ACTION_DENY) {
            if (animateExit) {
                mainHandler.postDelayed(finishCallback, EXIT_ANIMATION_MS)
            } else {
                finish()
            }
        }
    }

    private fun deliverResponse() {
        if (isFinishing || isDestroyed || expireRequestIfNeeded()) return
        val result = request.result ?: return
        request.result = null
        val action = result.getInt("action", ACTION_DENY)
        val sender = result.getParcelable("sender", IntentSender::class.java)
        if (sender != null) {
            if (action == ACTION_ALLOW_ALWAYS && !result.getBoolean("persisted", false)) {
                Toast.makeText(this, R.string.app_launch_save_failed, Toast.LENGTH_LONG).show()
            }
            try {
                startIntentSenderForResult(
                    sender,
                    -1,
                    null,
                    Intent.FLAG_ACTIVITY_FORWARD_RESULT,
                    Intent.FLAG_ACTIVITY_FORWARD_RESULT,
                    0,
                    ActivityOptions.makeBasic().apply {
                        setPendingIntentBackgroundActivityStartMode(
                            ActivityOptions.MODE_BACKGROUND_ACTIVITY_START_ALLOWED,
                        )
                    }.toBundle(),
                )
            } catch (_: IntentSender.SendIntentException) {
                Toast.makeText(this, R.string.cannot_launch_app, Toast.LENGTH_SHORT).show()
            }
        } else if (action != ACTION_DENY) {
            Toast.makeText(this, R.string.app_launch_expired, Toast.LENGTH_LONG).show()
        }
        finish()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        if (::request.isInitialized) {
            outState.putInt("selection", request.selection)
            outState.putBoolean("replied", replied)
        }
        super.onSaveInstanceState(outState)
    }

    override fun onDestroy() {
        mainHandler.removeCallbacks(expiryCallback)
        mainHandler.removeCallbacks(finishCallback)
        if (::request.isInitialized) {
            if (!isChangingConfigurations && !replied) respond(-1, ACTION_DENY, animateExit = false)
            if (request.activity === this) request.activity = null
        }
        super.onDestroy()
    }

    @OptIn(ExperimentalMaterial3ExpressiveApi::class)
    @Composable
    private fun ApprovalOverlay(
        animateEntrance: Boolean,
        replied: Boolean,
        approvalAction: Int,
        candidates: List<CandidateItem>,
        singleIcon: Drawable?,
        titleText: String,
        subtitleText: String,
        onDeny: () -> Unit,
        onApprove: (Int) -> Unit,
        onSelectDestination: (Int) -> Unit,
    ) {
        val visibleState = remember {
            MutableTransitionState(initialState = !animateEntrance && !replied).apply {
                targetState = !replied
            }
        }
        SideEffect {
            visibleState.targetState = !replied
        }

        val fastEffects = MaterialTheme.motionScheme.fastEffectsSpec<Float>()
        val fastSpatialFloat = MaterialTheme.motionScheme.fastSpatialSpec<Float>()
        val defaultSpatialFloat = MaterialTheme.motionScheme.defaultSpatialSpec<Float>()
        val defaultSpatialOffset = MaterialTheme.motionScheme.defaultSpatialSpec<IntOffset>()
        val transition = rememberTransition(visibleState, label = "approvalOverlayTransition")
        val scrimAlpha by transition.animateFloat(
            transitionSpec = { fastEffects },
            label = "approvalScrimAlpha",
        ) { visible -> if (visible) 0.36f else 0f }

        BackHandler(enabled = !replied, onBack = onDeny)

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = scrimAlpha.coerceIn(0f, 1f)))
                .clickable(
                    enabled = !replied,
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDeny,
                )
                .safeDrawingPadding(),
            contentAlignment = Alignment.Center,
        ) {
            transition.AnimatedVisibility(
                visible = { it },
                enter = fadeIn(fastEffects) +
                    scaleIn(initialScale = 0.90f, animationSpec = defaultSpatialFloat) +
                    slideInVertically(animationSpec = defaultSpatialOffset) { it / 20 },
                exit = fadeOut(fastEffects) +
                    scaleOut(targetScale = 0.93f, animationSpec = fastSpatialFloat),
            ) {
                Surface(
                    shape = RoundedCornerShape(28.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    tonalElevation = 6.dp,
                    modifier = Modifier
                        .padding(24.dp)
                        .widthIn(min = 280.dp, max = 380.dp)
                        .fillMaxWidth()
                        .animateContentSize(MaterialTheme.motionScheme.defaultSpatialSpec())
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = {},
                        ),
                ) {
                    AnimatedContent(
                        targetState = approvalAction == ACTION_DENY,
                        transitionSpec = {
                            (fadeIn(fastEffects) + slideInHorizontally(defaultSpatialOffset) { it / 6 }) togetherWith
                                (fadeOut(fastEffects) + slideOutHorizontally(defaultSpatialOffset) { -it / 6 })
                        },
                        label = "approvalStepTransition",
                    ) { isPromptStep ->
                        if (isPromptStep) {
                            ApprovalPromptStep(
                                icon = singleIcon,
                                titleText = titleText,
                                subtitleText = subtitleText,
                                onAllowOnce = { onApprove(ACTION_ALLOW_ONCE) },
                                onAllowAlways = { onApprove(ACTION_ALLOW_ALWAYS) },
                                onDeny = onDeny,
                            )
                        } else {
                            DestinationChooserStep(
                                candidates = candidates,
                                onSelect = onSelectDestination,
                                onDeny = onDeny,
                            )
                        }
                    }
                }
            }
        }
    }

    @OptIn(ExperimentalMaterial3ExpressiveApi::class)
    @Composable
    private fun ApprovalPromptStep(
        icon: Drawable?,
        titleText: String,
        subtitleText: String,
        onAllowOnce: () -> Unit,
        onAllowAlways: () -> Unit,
        onDeny: () -> Unit,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            if (icon != null) {
                DrawableImage(
                    drawable = icon,
                    contentDescription = null,
                    size = 52.dp,
                    modifier = Modifier.clip(RoundedCornerShape(14.dp)),
                )
                Spacer(Modifier.height(16.dp))
            }
            Text(
                text = titleText,
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .semantics { heading() },
            )
            Spacer(Modifier.height(10.dp))
            Text(
                text = subtitleText,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(22.dp))
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Button(
                    onClick = onAllowOnce,
                    shapes = ButtonDefaults.shapes(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 48.dp),
                ) {
                    Text(text = stringResource(R.string.app_launch_allow_once))
                }
                FilledTonalButton(
                    onClick = onAllowAlways,
                    shapes = ButtonDefaults.shapes(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 48.dp),
                ) {
                    Text(text = stringResource(R.string.app_launch_allow_always))
                }
                TextButton(
                    onClick = onDeny,
                    shapes = ButtonDefaults.shapes(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 48.dp),
                ) {
                    Text(text = stringResource(R.string.app_launch_deny))
                }
            }
        }
    }

    @OptIn(ExperimentalMaterial3ExpressiveApi::class)
    @Composable
    private fun DestinationChooserStep(
        candidates: List<CandidateItem>,
        onSelect: (Int) -> Unit,
        onDeny: () -> Unit,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = stringResource(R.string.app_launch_choose_app),
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .semantics { heading() },
            )
            Spacer(Modifier.height(16.dp))
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                candidates.forEachIndexed { index, candidate ->
                    val interactionSource = remember { MutableInteractionSource() }
                    val pressed by interactionSource.collectIsPressedAsState()
                    val shape = animatedCardShape(
                        position = cardPositionFor(index, candidates.size),
                        pressed = pressed,
                    )
                    Surface(
                        shape = shape,
                        color = MaterialTheme.colorScheme.surfaceBright,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(shape),
                    ) {
                        ListItem(
                            headlineContent = {
                                Text(
                                    text = candidate.displayLabel,
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Medium),
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            },
                            leadingContent = candidate.icon?.let { drawable ->
                                {
                                    DrawableImage(
                                        drawable = drawable,
                                        contentDescription = null,
                                        size = 36.dp,
                                        modifier = Modifier.clip(RoundedCornerShape(10.dp)),
                                    )
                                }
                            },
                            colors = ListItemDefaults.colors(
                                containerColor = Color.Transparent,
                                headlineColor = MaterialTheme.colorScheme.onSurface,
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(
                                    interactionSource = interactionSource,
                                    indication = LocalIndication.current,
                                    onClick = { onSelect(index) },
                                ),
                        )
                    }
                }
            }
            Spacer(Modifier.height(16.dp))
            TextButton(
                onClick = onDeny,
                shapes = ButtonDefaults.shapes(),
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 48.dp),
            ) {
                Text(text = stringResource(R.string.app_launch_deny))
            }
        }
    }

    companion object {
        private const val ACTION_DENY = 0
        private const val ACTION_ALLOW_ONCE = 1
        private const val ACTION_ALLOW_ALWAYS = 2
        private const val EXIT_ANIMATION_MS = 180L
    }
}
