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

package org.avium.systemuiex.ui.overlay

import android.annotation.SuppressLint
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.hardware.display.DisplayManager
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.view.Display
import android.util.Log
import android.view.WindowManager
import androidx.core.content.ContextCompat
import org.avium.systemuiex.R
import org.avium.systemuiex.ui.selection.AppLaunchPickerActivity
import org.avium.systemuiex.ui.selection.AppSelectionActivity
import org.avium.systemuiex.util.AppLauncher
import org.avium.systemuiex.util.AppListProvider
import org.avium.systemuiex.util.Config
import org.avium.systemuiex.util.PreferenceHelper
import java.util.concurrent.ConcurrentLinkedQueue

@SuppressLint("StaticFieldLeak")
object OverlayManager {

    private const val TAG = "OverlayManager"

    private var overlayView: BaseAppCircleViewGroup? = null
    private val dismissingViews = mutableSetOf<BaseAppCircleViewGroup>()
    private var appContext: Context? = null
    private var windowContext: Context? = null
    private var receiverRegistered = false
    private const val MAX_QUEUED_TOUCH_EVENTS = 64
    private const val MAX_QUEUED_TOUCH_AGE_MS = 500L

    private data class QueuedTouchEvent(
        val x: Float,
        val y: Float,
        val isUp: Boolean,
        val uptimeMs: Long,
    )

    private val mainHandler = Handler(Looper.getMainLooper())
    private val touchCoordinatesQueue = ConcurrentLinkedQueue<QueuedTouchEvent>()
    private var isGestureActive = false
    private var onOverlayHiddenListener: (() -> Unit)? = null
    private var cachedSelectionKeys: List<String> = emptyList()
    private var cachedResolvedApps: List<Pair<String, org.avium.systemuiex.model.AppInfo>> = emptyList()

    fun setOnOverlayHiddenListener(listener: (() -> Unit)?) {
        onOverlayHiddenListener = listener
    }

    fun invalidateAppCache() {
        cachedSelectionKeys = emptyList()
        cachedResolvedApps = emptyList()
    }

    private fun resolveSelectedAppsCached(
        context: Context,
        selectedApps: List<String>,
    ): List<Pair<String, org.avium.systemuiex.model.AppInfo>> {
        val targetKeys = selectedApps.take(Config.MAX_ICONS - 1)
        if (targetKeys == cachedSelectionKeys && cachedResolvedApps.size == targetKeys.size) {
            return cachedResolvedApps
        }
        val resolved = mutableListOf<Pair<String, org.avium.systemuiex.model.AppInfo>>()
        targetKeys.forEach { selectionKey ->
            try {
                val appInfo = AppListProvider.resolveApp(context, selectionKey) ?: return@forEach
                resolved.add(selectionKey to appInfo)
            } catch (e: Exception) {
                Log.w(TAG, "Unable to load gesture shortcut", e)
            }
        }
        cachedSelectionKeys = targetKeys
        cachedResolvedApps = resolved
        return resolved
    }

    private val profileReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            invalidateAppCache()
            hide(animate = false)
        }
    }

    fun show(context: Context, isLeft: Boolean, initialTouchX: Float = -1f, initialTouchY: Float = -1f) {
        val applicationContext = context.applicationContext
        this.appContext = applicationContext

        if (overlayView != null) {
            hide(animate = false, notifyListener = false)
        }
        cancelAndRemoveDismissingViews(notifyListener = false)

        val selectedApps = PreferenceHelper.getSelectedApps(applicationContext)

        registerProfileReceiver(applicationContext)

        val overlayCtx = windowContext ?: createOverlayWindowContext(applicationContext).also {
            windowContext = it
        }
        val circleView: BaseAppCircleViewGroup = if (isLeft) {
            LeftAppCircleViewGroup(overlayCtx)
        } else {
            RightAppCircleViewGroup(overlayCtx)
        }
        overlayView = circleView

        val visibleApps = mutableListOf<String>()
        resolveSelectedAppsCached(applicationContext, selectedApps).forEach { (selectionKey, appInfo) ->
            visibleApps.add(selectionKey)
            circleView.addIconItem(appInfo.icon, appInfo.appName)
        }

        val moreAppsIcon = ContextCompat.getDrawable(applicationContext, R.drawable.ic_more_app_list)
        circleView.addIconItem(moreAppsIcon, applicationContext.getString(R.string.more_apps))

        circleView.setOnIconLaunchListener { index ->
            if (index < visibleApps.size) {
                val targetSelection = visibleApps[index]
                AppLauncher.launchApp(applicationContext, targetSelection)
                hide(animate = true, launchedIndex = index)
            } else {
                val intent = Intent(applicationContext, AppLaunchPickerActivity::class.java)
                    .putExtra(AppSelectionActivity.EXTRA_MODE, AppSelectionActivity.MODE_LAUNCH)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                // Tear down the gesture surface immediately before the picker samples
                // the background for cross-window blur.
                hide(animate = false)
                mainHandler.post { applicationContext.startActivity(intent) }
            }
        }

        circleView.setOnDismissListener {
            hide(animate = true)
        }

        if (initialTouchX >= 0f && initialTouchY >= 0f) {
            circleView.setInitialTouchPoint(initialTouchX, initialTouchY)
        }

        try {
            val windowManager = overlayCtx.getSystemService(Context.WINDOW_SERVICE) as WindowManager
            windowManager.addView(circleView, BaseAppCircleViewGroup.createWindowLayoutParams())

            val now = SystemClock.uptimeMillis()
            while (touchCoordinatesQueue.isNotEmpty()) {
                val touch = touchCoordinatesQueue.poll() ?: break
                if (now - touch.uptimeMs > MAX_QUEUED_TOUCH_AGE_MS) {
                    continue
                }
                circleView.dispatchTouchCoordinates(touch.x, touch.y, touch.isUp)
            }
        } catch (e: Exception) {
            Log.e(TAG, "Unable to show gesture overlay", e)
            hide(animate = false)
        }
    }

    fun hide(animate: Boolean = false, launchedIndex: Int = -1, notifyListener: Boolean = true) {
        if (!animate) {
            cancelAndRemoveDismissingViews(notifyListener = notifyListener)
        }
        val viewToRemove = overlayView ?: return
        overlayView = null
        isGestureActive = false
        touchCoordinatesQueue.clear()
        unregisterProfileReceiver()

        if (animate) {
            dismissingViews.add(viewToRemove)
            viewToRemove.playOutroAndFinish(launchedIndex = launchedIndex) {
                if (dismissingViews.remove(viewToRemove)) {
                    removeViewSafely(viewToRemove, notifyListener = notifyListener)
                }
            }
        } else {
            viewToRemove.cancelAnimations()
            removeViewSafely(viewToRemove, notifyListener = notifyListener)
        }
    }

    private fun cancelAndRemoveDismissingViews(notifyListener: Boolean = true) {
        if (dismissingViews.isEmpty()) return
        val snapshot = dismissingViews.toList()
        dismissingViews.clear()
        snapshot.forEach { view ->
            view.cancelAnimations()
            removeViewSafely(view, notifyListener = notifyListener)
        }
    }

    private fun createOverlayWindowContext(applicationContext: Context): Context {
        return try {
            val dm = applicationContext.getSystemService(DisplayManager::class.java)
            val display = dm?.getDisplay(Display.DEFAULT_DISPLAY)
            if (display != null) {
                applicationContext.createWindowContext(
                    display,
                    WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                    null,
                )
            } else {
                applicationContext
            }
        } catch (_: Exception) {
            applicationContext
        }
    }

    private fun removeViewSafely(view: BaseAppCircleViewGroup, notifyListener: Boolean = true) {
        try {
            val ctx = windowContext ?: appContext ?: view.context
            val windowManager = ctx.getSystemService(Context.WINDOW_SERVICE) as WindowManager
            windowManager.removeView(view)
        } catch (_: Exception) {
            // View may already be detached.
        } finally {
            if (overlayView == null && dismissingViews.isEmpty()) {
                windowContext = null
            }
        }
        if (notifyListener && overlayView == null && dismissingViews.isEmpty()) {
            onOverlayHiddenListener?.invoke()
        }
    }

    private fun registerProfileReceiver(context: Context) {
        if (receiverRegistered) return
        context.registerReceiver(
            profileReceiver,
            IntentFilter().apply {
                addAction(Intent.ACTION_PROFILE_UNAVAILABLE)
                addAction(Intent.ACTION_PROFILE_INACCESSIBLE)
                addAction(Intent.ACTION_PROFILE_REMOVED)
                addAction(Intent.ACTION_MANAGED_PROFILE_UNAVAILABLE)
            },
            Context.RECEIVER_EXPORTED,
        )
        receiverRegistered = true
    }

    private fun unregisterProfileReceiver() {
        if (!receiverRegistered) return
        runCatching { appContext?.unregisterReceiver(profileReceiver) }
        receiverRegistered = false
    }

    fun onTouchCoordinates(x: Float, y: Float, isUp: Boolean) {
        if (!isGestureActive && !isUp) {
            isGestureActive = true
        }

        val currentView = overlayView
        if (currentView == null) {
            // Keep queued coordinates (including isUp=true) so show() replays fast swipes cleanly.
            while (touchCoordinatesQueue.size >= MAX_QUEUED_TOUCH_EVENTS) {
                touchCoordinatesQueue.poll()
            }
            touchCoordinatesQueue.add(
                QueuedTouchEvent(x, y, isUp, SystemClock.uptimeMillis()),
            )
        } else {
            mainHandler.post {
                if (overlayView === currentView) {
                    currentView.dispatchTouchCoordinates(x, y, isUp)
                }
            }
            if (isUp) {
                touchCoordinatesQueue.clear()
            }
        }

        if (isUp) {
            isGestureActive = false
        }
    }
}
