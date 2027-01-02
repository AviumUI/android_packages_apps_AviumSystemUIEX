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
    private var appContext: Context? = null
    private var windowContext: Context? = null
    private var receiverRegistered = false
    private var onHiddenCallback: (() -> Unit)? = null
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

    private val profileReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            hide(animate = false)
        }
    }

    fun show(
        context: Context,
        isLeft: Boolean,
        initialTouchX: Float = -1f,
        initialTouchY: Float = -1f,
        onHidden: (() -> Unit)? = null,
    ) {
        val applicationContext = context.applicationContext
        this.appContext = applicationContext

        if (overlayView != null) {
            hide(animate = false, notifyHidden = false)
        }
        onHiddenCallback = onHidden

        val overlayCtx = createOverlayWindowContext(applicationContext)
        this.windowContext = overlayCtx

        val selectedApps = PreferenceHelper.getSelectedApps(applicationContext)

        registerProfileReceiver(applicationContext)

        val circleView: BaseAppCircleViewGroup = if (isLeft) {
            LeftAppCircleViewGroup(overlayCtx)
        } else {
            RightAppCircleViewGroup(overlayCtx)
        }
        overlayView = circleView

        val visibleApps = mutableListOf<String>()
        selectedApps.take(Config.MAX_ICONS - 1).forEach { selectionKey ->
            try {
                val appInfo = AppListProvider.resolveApp(applicationContext, selectionKey)
                    ?: return@forEach
                visibleApps.add(selectionKey)
                circleView.addIconItem(appInfo.icon, appInfo.appName)
            } catch (e: Exception) {
                Log.w(TAG, "Unable to load gesture shortcut", e)
            }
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

    fun hide(animate: Boolean = false, launchedIndex: Int = -1, notifyHidden: Boolean = true) {
        val viewToRemove = overlayView
        val hiddenCallback = onHiddenCallback
        onHiddenCallback = null
        if (viewToRemove == null) {
            if (notifyHidden) hiddenCallback?.invoke()
            return
        }
        overlayView = null
        isGestureActive = false
        touchCoordinatesQueue.clear()
        unregisterProfileReceiver()

        if (animate) {
            viewToRemove.playOutroAndFinish(launchedIndex = launchedIndex) {
                removeViewSafely(viewToRemove)
                if (notifyHidden) hiddenCallback?.invoke()
            }
        } else {
            viewToRemove.cancelAnimations()
            removeViewSafely(viewToRemove)
            if (notifyHidden) hiddenCallback?.invoke()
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

    private fun removeViewSafely(view: BaseAppCircleViewGroup) {
        try {
            val ctx = windowContext ?: view.context
            val windowManager = ctx.getSystemService(Context.WINDOW_SERVICE) as WindowManager
            windowManager.removeView(view)
        } catch (_: Exception) {
            // View may already be detached.
        } finally {
            if (overlayView == null) {
                windowContext = null
            }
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
        }

        if (isUp) {
            isGestureActive = false
            if (currentView != null) {
                touchCoordinatesQueue.clear()
            }
        }
    }
}
