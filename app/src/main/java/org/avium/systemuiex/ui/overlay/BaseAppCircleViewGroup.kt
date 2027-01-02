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

import android.animation.Animator
import android.animation.AnimatorListenerAdapter
import android.animation.ValueAnimator
import android.content.Context
import android.content.res.Configuration
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.PixelFormat
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.text.TextUtils
import android.util.TypedValue
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.view.WindowInsets
import android.view.WindowManager
import android.view.animation.AccelerateInterpolator
import android.view.animation.DecelerateInterpolator
import android.widget.ImageView
import android.widget.TextView
import androidx.core.graphics.drawable.toDrawable
import androidx.dynamicanimation.animation.DynamicAnimation
import androidx.dynamicanimation.animation.SpringAnimation
import androidx.dynamicanimation.animation.SpringForce
import org.avium.systemuiex.util.Config.CIRCLE_CENTER_Y_LAND
import org.avium.systemuiex.util.Config.CIRCLE_CENTER_Y_PORT
import org.avium.systemuiex.util.Config.CIRCLE_OFFSET_X_LAND
import org.avium.systemuiex.util.Config.CIRCLE_OFFSET_X_PORT
import org.avium.systemuiex.util.Config.ICON_SIZE_RATIO
import org.avium.systemuiex.util.Config.ICON_SPACING_MULTIPLIER
import org.avium.systemuiex.util.Config.getCircleRadiusRatioArray
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.min
import kotlin.math.sin

abstract class BaseAppCircleViewGroup(
    context: Context,
) : ViewGroup(context) {

    private data class IconSlot(
        val view: ImageView,
        val label: String,
        var centerX: Float = 0f,
        var centerY: Float = 0f,
        var unitDirX: Float = 0f,
        var unitDirY: Float = 0f,
        var animTx: SpringAnimation? = null,
        var animTy: SpringAnimation? = null,
        var animSx: SpringAnimation? = null,
        var animSy: SpringAnimation? = null,
    )

    private val windowManager = context.getSystemService(Context.WINDOW_SERVICE) as WindowManager
    private val vibrator: Vibrator? =
        context.getSystemService(VibratorManager::class.java)?.defaultVibrator

    private val density = resources.displayMetrics.density
    private val iconSlots = mutableListOf<IconSlot>()
    private val labelPill: TextView

    private var hasAnimatedIntro = false
    private var hasLaidOut = false
    private var isDismissing = false
    private val pendingTouchEvents = ArrayDeque<Triple<Float, Float, Boolean>>()
    private var selectedChildIndex = -1
    private var lastVibratedIndex = -1
    private var isTouching = false
    private var hasReceivedTouch = false
    private var isFirstTouchUp = true

    private var initialTouchX = -1f
    private var initialTouchY = -1f
    private var hasInitialTouchPoint = false

    private var anchorCenterX = 0f
    private var anchorCenterY = 0f
    private var arcRadius = 0f
    private var iconRadius = 0f

    private var introProgress = 0f
    private var haloAlpha = 0f
    private var haloCenterX = 0f
    private var haloCenterY = 0f
    private var haloRadius = 0f

    private var scrimAnimator: ValueAnimator? = null
    private var introProgressAnimator: ValueAnimator? = null
    private var haloAnimator: ValueAnimator? = null
    private val pendingIntroRunnables = mutableListOf<Runnable>()

    private val iconLaunchListeners = mutableListOf<(Int) -> Unit>()
    private val dismissListeners = mutableListOf<() -> Unit>()

    private val isNightMode: Boolean
        get() = (resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
            Configuration.UI_MODE_NIGHT_YES

    private val md3PrimaryContainer: Int
    private val md3OnPrimaryContainer: Int
    private val md3ArcStrokeColor: Int

    private val arcPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
    }
    private val haloPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }
    private val haloRingPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 2f * density
    }
    private val arcBounds = RectF()

    init {
        setWillNotDraw(false)
        clipChildren = false
        clipToPadding = false
        background = Color.BLACK.toDrawable().apply { alpha = 0 }
        isClickable = true
        isFocusable = true

        val night = isNightMode
        md3PrimaryContainer = resolveSystemColor(
            if (night) android.R.color.system_accent1_700 else android.R.color.system_accent1_100,
            if (night) 0xFF38475C.toInt() else 0xFFD3E3FD.toInt(),
        )
        md3OnPrimaryContainer = resolveSystemColor(
            if (night) android.R.color.system_accent1_100 else android.R.color.system_accent1_900,
            if (night) 0xFFE8F0FE.toInt() else 0xFF041E49.toInt(),
        )
        md3ArcStrokeColor = resolveSystemColor(
            if (night) android.R.color.system_accent1_200 else android.R.color.system_accent1_500,
            0xFFFFFFFF.toInt(),
        )

        arcPaint.color = md3ArcStrokeColor
        arcPaint.strokeWidth = 2.5f * density
        haloPaint.color = md3PrimaryContainer
        haloRingPaint.color = md3ArcStrokeColor

        labelPill = TextView(context).apply {
            setTextColor(md3OnPrimaryContainer)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
            typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
            maxLines = 1
            ellipsize = TextUtils.TruncateAt.END
            gravity = Gravity.CENTER
            val padH = (18 * density).toInt()
            val padV = (9 * density).toInt()
            setPadding(padH, padV, padH, padV)
            background = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = 999f * density
                setColor(md3PrimaryContainer)
            }
            elevation = 8f * density
            alpha = 0f
            scaleX = 0.85f
            scaleY = 0.85f
            visibility = View.INVISIBLE
        }
        addView(labelPill)
    }

    private fun resolveSystemColor(resId: Int, fallback: Int): Int =
        try {
            context.getColor(resId)
        } catch (_: Exception) {
            fallback
        }

    abstract fun isLeft(): Boolean

    fun addIconItem(drawable: Drawable?, label: String) {
        val imageView = ImageView(context).apply {
            setImageDrawable(drawable)
            scaleType = ImageView.ScaleType.FIT_CENTER
            contentDescription = label
        }
        val slot = IconSlot(view = imageView, label = label)
        iconSlots.add(slot)
        // Insert icons before labelPill so the floating pill always renders on top.
        addView(imageView, iconSlots.size - 1)
    }

    fun setOnIconLaunchListener(listener: (Int) -> Unit) {
        iconLaunchListeners.add(listener)
    }

    fun setOnDismissListener(listener: () -> Unit) {
        dismissListeners.add(listener)
    }

    fun setInitialTouchPoint(x: Float, y: Float) {
        initialTouchX = x
        initialTouchY = y
        hasInitialTouchPoint = true
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val widthSize = MeasureSpec.getSize(widthMeasureSpec)
        val heightSize = MeasureSpec.getSize(heightMeasureSpec)
        measureChildren(widthMeasureSpec, heightMeasureSpec)
        val maxPillWidth = (widthSize * 0.62f).toInt().coerceAtLeast(1)
        labelPill.measure(
            MeasureSpec.makeMeasureSpec(maxPillWidth, MeasureSpec.AT_MOST),
            MeasureSpec.makeMeasureSpec(heightSize, MeasureSpec.AT_MOST),
        )
        setMeasuredDimension(widthSize, heightSize)
    }

    private fun getNavbarHeight(): Int {
        return windowManager.currentWindowMetrics.windowInsets
            .getInsets(WindowInsets.Type.navigationBars()).bottom
    }

    override fun onLayout(changed: Boolean, l: Int, t: Int, r: Int, b: Int) {
        val count = iconSlots.size
        if (count == 0) return

        val bounds = windowManager.currentWindowMetrics.bounds
        val screenWidth = bounds.width()
        val screenHeight = bounds.height()
        val navbarHeight = getNavbarHeight()

        iconRadius = min(screenWidth, screenHeight) * ICON_SIZE_RATIO / 2f
        val circleXOffset = if (screenWidth > screenHeight) CIRCLE_OFFSET_X_LAND else CIRCLE_OFFSET_X_PORT
        val circleCenterY = if (screenWidth > screenHeight) CIRCLE_CENTER_Y_LAND else CIRCLE_CENTER_Y_PORT
        val circleRadiusRatioArray = getCircleRadiusRatioArray(count)

        anchorCenterX = if (isLeft()) screenWidth * circleXOffset else screenWidth * (1f - circleXOffset)
        anchorCenterY = screenHeight * circleCenterY - navbarHeight
        arcRadius = min(screenWidth, screenHeight) * circleRadiusRatioArray[0]

        for (i in 0 until count) {
            val currentCircleIdx = i + 1
            val angleDeg = 45f + ((count + 1) / 2f - currentCircleIdx) *
                (90f / (count + 1)) * ICON_SPACING_MULTIPLIER
            val angleRad = Math.toRadians(angleDeg.toDouble())
            val cosA = cos(angleRad).toFloat()
            val sinA = sin(angleRad).toFloat()

            val cx = if (isLeft()) {
                anchorCenterX + arcRadius * cosA + iconRadius
            } else {
                anchorCenterX - arcRadius * cosA - iconRadius
            }
            val cy = anchorCenterY - arcRadius * sinA - iconRadius

            val slot = iconSlots[i]
            slot.centerX = cx
            slot.centerY = cy
            val dx = cx - anchorCenterX
            val dy = cy - anchorCenterY
            val dist = hypot(dx, dy).coerceAtLeast(1f)
            slot.unitDirX = dx / dist
            slot.unitDirY = dy / dist

            slot.view.layout(
                (cx - iconRadius).toInt(),
                (cy - iconRadius).toInt(),
                (cx + iconRadius).toInt(),
                (cy + iconRadius).toInt(),
            )
        }

        layoutLabelPill(screenWidth)
        hasLaidOut = true

        if (!hasAnimatedIntro) {
            hasAnimatedIntro = true
            startIntroAnimation()
        }

        if (pendingTouchEvents.isNotEmpty()) {
            post {
                while (pendingTouchEvents.isNotEmpty() && !isDismissing) {
                    val (px, py, isUp) = pendingTouchEvents.removeFirst()
                    dispatchTouchCoordinates(px, py, isUp)
                }
            }
        }
    }

    private fun layoutLabelPill(screenWidth: Int) {
        val pillW = labelPill.measuredWidth
        val pillH = labelPill.measuredHeight
        val pillCenterY = (anchorCenterY - arcRadius - iconRadius * 2.7f)
            .coerceAtLeast(64f * density + pillH / 2f)
        val idealCenterX = if (isLeft()) {
            (anchorCenterX + arcRadius * 0.48f).coerceIn(pillW / 2f + 16f * density, screenWidth - pillW / 2f - 16f * density)
        } else {
            (anchorCenterX - arcRadius * 0.48f).coerceIn(pillW / 2f + 16f * density, screenWidth - pillW / 2f - 16f * density)
        }
        val left = (idealCenterX - pillW / 2f).toInt()
        val top = (pillCenterY - pillH / 2f).toInt()
        labelPill.layout(left, top, left + pillW, top + pillH)
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        if (arcRadius <= 0f) return

        // Subtle MD3 dynamic-colored arc track expanding from the gesture origin.
        if (introProgress > 0.01f) {
            val currentR = arcRadius * (0.45f + 0.55f * introProgress)
            val arcCenterX = if (isLeft()) anchorCenterX + iconRadius else anchorCenterX - iconRadius
            val arcCenterY = anchorCenterY - iconRadius
            arcBounds.set(
                arcCenterX - currentR,
                arcCenterY - currentR,
                arcCenterX + currentR,
                arcCenterY + currentR,
            )
            arcPaint.alpha = (introProgress * 42f).toInt().coerceIn(0, 255)
            // Expand symmetrically upward from the bottom edge on both left and right sides.
            val startAngle = if (isLeft()) -4f else -176f
            val sweepAngle = if (isLeft()) -84f * introProgress else 84f * introProgress
            canvas.drawArc(arcBounds, startAngle, sweepAngle, false, arcPaint)
        }

        // Soft glowing MD3 selection container halo behind the focused icon.
        if (haloAlpha > 0.01f && haloRadius > 0f) {
            haloPaint.alpha = (haloAlpha * 170f).toInt().coerceIn(0, 255)
            canvas.drawCircle(haloCenterX, haloCenterY, haloRadius, haloPaint)

            haloRingPaint.alpha = (haloAlpha * 140f).toInt().coerceIn(0, 255)
            canvas.drawCircle(haloCenterX, haloCenterY, haloRadius, haloRingPaint)
        }
    }

    private fun startIntroAnimation() {
        scrimAnimator?.apply {
            removeAllListeners()
            cancel()
        }
        scrimAnimator = ValueAnimator.ofInt(0, SCRIM_MAX_ALPHA).apply {
            duration = INTRO_SCRIM_MS
            interpolator = DecelerateInterpolator(1.5f)
            addUpdateListener { anim ->
                background?.alpha = anim.animatedValue as Int
            }
            start()
        }

        introProgressAnimator?.cancel()
        introProgressAnimator = ValueAnimator.ofFloat(0f, 1f).apply {
            duration = INTRO_ARC_MS
            interpolator = DecelerateInterpolator(2.0f)
            addUpdateListener { anim ->
                introProgress = anim.animatedValue as Float
                invalidate()
            }
            start()
        }

        iconSlots.forEachIndexed { i, slot ->
            val child = slot.view
            val startTx = anchorCenterX - slot.centerX
            val startTy = anchorCenterY - slot.centerY

            child.alpha = 0f
            child.translationX = startTx
            child.translationY = startTy
            child.scaleX = 0.35f
            child.scaleY = 0.35f

            val delay = i * INTRO_STAGGER_MS
            val runnable = Runnable {
                if (isDismissing) return@Runnable
                val hasFocus = selectedChildIndex in iconSlots.indices
                val isFocused = i == selectedChildIndex
                val popOffset = FOCUS_RADIAL_OFFSET_DP * density
                val targetScale = when {
                    isFocused -> FOCUS_SCALE
                    hasFocus -> UNFOCUSED_SCALE
                    else -> 1f
                }
                val targetTx = if (isFocused) slot.unitDirX * popOffset else 0f
                val targetTy = if (isFocused) slot.unitDirY * popOffset else 0f
                val targetAlpha = if (hasFocus && !isFocused) UNFOCUSED_ALPHA else 1f

                child.animate()
                    .alpha(targetAlpha)
                    .setDuration(150L)
                    .setInterpolator(DecelerateInterpolator())
                    .start()

                animateSpring(slot, DynamicAnimation.TRANSLATION_X, targetTx, INTRO_STIFFNESS, INTRO_DAMPING)
                animateSpring(slot, DynamicAnimation.TRANSLATION_Y, targetTy, INTRO_STIFFNESS, INTRO_DAMPING)
                animateSpring(slot, DynamicAnimation.SCALE_X, targetScale, INTRO_STIFFNESS, INTRO_DAMPING)
                animateSpring(slot, DynamicAnimation.SCALE_Y, targetScale, INTRO_STIFFNESS, INTRO_DAMPING)
            }
            pendingIntroRunnables.add(runnable)
            postDelayed(runnable, delay)
        }
    }

    private fun clearPendingIntroRunnables() {
        pendingIntroRunnables.forEach { removeCallbacks(it) }
        pendingIntroRunnables.clear()
        pendingTouchEvents.clear()
    }

    fun playOutroAndFinish(launchedIndex: Int = -1, onComplete: () -> Unit) {
        if (isDismissing) return
        isDismissing = true
        clearPendingIntroRunnables()
        cancelAllSprings()
        hideLabelPill()
        animateHaloVisibility(visible = false)

        val currentBgAlpha = background?.alpha ?: SCRIM_MAX_ALPHA
        scrimAnimator?.apply {
            removeAllListeners()
            cancel()
        }
        scrimAnimator = ValueAnimator.ofInt(currentBgAlpha, 0).apply {
            duration = OUTRO_DURATION_MS
            interpolator = AccelerateInterpolator(1.4f)
            addUpdateListener { anim ->
                background?.alpha = anim.animatedValue as Int
            }
            addListener(object : AnimatorListenerAdapter() {
                private var cancelled = false

                override fun onAnimationCancel(animation: Animator) {
                    cancelled = true
                }

                override fun onAnimationEnd(animation: Animator) {
                    if (!cancelled) {
                        onComplete()
                    }
                }
            })
            start()
        }

        introProgressAnimator?.cancel()
        introProgressAnimator = ValueAnimator.ofFloat(introProgress, 0f).apply {
            duration = OUTRO_DURATION_MS
            interpolator = AccelerateInterpolator(1.4f)
            addUpdateListener { anim ->
                introProgress = anim.animatedValue as Float
                invalidate()
            }
            start()
        }

        iconSlots.forEachIndexed { index, slot ->
            val child = slot.view
            child.animate().cancel()
            if (index == launchedIndex) {
                // Focused icon pops outward lightly before fading out.
                child.animate()
                    .scaleX(1.46f)
                    .scaleY(1.46f)
                    .alpha(0f)
                    .setDuration(OUTRO_DURATION_MS)
                    .setInterpolator(DecelerateInterpolator(1.6f))
                    .start()
            } else {
                val targetTx = (anchorCenterX - slot.centerX) * 0.55f
                val targetTy = (anchorCenterY - slot.centerY) * 0.55f
                child.animate()
                    .translationX(targetTx)
                    .translationY(targetTy)
                    .scaleX(0.45f)
                    .scaleY(0.45f)
                    .alpha(0f)
                    .setDuration(OUTRO_DURATION_MS)
                    .setInterpolator(AccelerateInterpolator(1.4f))
                    .start()
            }
        }
    }

    override fun onDetachedFromWindow() {
        super.onDetachedFromWindow()
        cancelAnimations()
    }

    fun cancelAnimations() {
        isDismissing = true
        clearPendingIntroRunnables()
        cancelAllSprings()
        scrimAnimator?.apply {
            removeAllListeners()
            cancel()
        }
        scrimAnimator = null
        introProgressAnimator?.apply {
            removeAllListeners()
            cancel()
        }
        introProgressAnimator = null
        haloAnimator?.apply {
            removeAllListeners()
            cancel()
        }
        haloAnimator = null
        labelPill.animate().setListener(null).withEndAction(null).cancel()
        iconSlots.forEach { it.view.animate().setListener(null).withEndAction(null).cancel() }
    }

    private fun animateSpring(
        slot: IconSlot,
        property: DynamicAnimation.ViewProperty,
        target: Float,
        stiffness: Float,
        dampingRatio: Float,
    ) {
        val spring = when (property) {
            DynamicAnimation.TRANSLATION_X -> slot.animTx ?: SpringAnimation(slot.view, property).also { slot.animTx = it }
            DynamicAnimation.TRANSLATION_Y -> slot.animTy ?: SpringAnimation(slot.view, property).also { slot.animTy = it }
            DynamicAnimation.SCALE_X -> slot.animSx ?: SpringAnimation(slot.view, property).also { slot.animSx = it }
            DynamicAnimation.SCALE_Y -> slot.animSy ?: SpringAnimation(slot.view, property).also { slot.animSy = it }
            else -> SpringAnimation(slot.view, property)
        }
        val force = spring.spring ?: SpringForce().also { spring.setSpring(it) }
        force.setStiffness(stiffness)
        force.setDampingRatio(dampingRatio)
        spring.animateToFinalPosition(target)
    }

    private fun cancelAllSprings() {
        iconSlots.forEach { slot ->
            slot.animTx?.cancel()
            slot.animTy?.cancel()
            slot.animSx?.cancel()
            slot.animSy?.cancel()
        }
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (isDismissing) return true
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                isTouching = true
                hasReceivedTouch = true
                updateSelectedIcon(event.x, event.y)
                if (hasInitialTouchPoint && selectedChildIndex < 0) {
                    checkIconAlongPath(initialTouchX, initialTouchY, event.x, event.y)
                }
                return true
            }
            MotionEvent.ACTION_MOVE -> {
                if (isTouching) {
                    updateSelectedIcon(event.x, event.y)
                }
                return true
            }
            MotionEvent.ACTION_UP -> {
                if (isTouching) {
                    updateSelectedIcon(event.x, event.y)
                    handleTouchUp()
                }
                return true
            }
            MotionEvent.ACTION_CANCEL -> {
                if (isTouching) {
                    resetTouchState()
                }
                return true
            }
        }
        return super.onTouchEvent(event)
    }

    private fun handleTouchUp() {
        val launched = selectedChildIndex
        if (launched in iconSlots.indices) {
            performConfirmHaptic()
            resetTouchState(restoreVisuals = false)
            iconLaunchListeners.forEach { it(launched) }
        } else if (hasReceivedTouch && !isFirstTouchUp) {
            resetTouchState(restoreVisuals = false)
            dismissListeners.forEach { it() }
        } else {
            resetTouchState(restoreVisuals = true)
        }
        isFirstTouchUp = false
    }

    private fun checkIconAlongPath(startX: Float, startY: Float, endX: Float, endY: Float) {
        val steps = 6
        for (i in 1 until steps) {
            val ratio = i.toFloat() / steps
            val checkX = startX + (endX - startX) * ratio
            val checkY = startY + (endY - startY) * ratio
            val hit = findHitIconIndex(checkX, checkY)
            if (hit >= 0) {
                setSelectedIndex(hit)
                return
            }
        }
    }

    private fun resetTouchState(restoreVisuals: Boolean = true) {
        isTouching = false
        selectedChildIndex = -1
        lastVibratedIndex = -1
        if (restoreVisuals && !isDismissing) {
            updateIconVisualStates()
            hideLabelPill()
            animateHaloVisibility(visible = false)
        }
    }

    private fun findHitIconIndex(x: Float, y: Float): Int {
        val hitRadius = iconRadius * HIT_RADIUS_MULTIPLIER
        var bestIdx = -1
        var bestDist = Float.MAX_VALUE
        for (i in iconSlots.indices) {
            val slot = iconSlots[i]
            val dist = hypot(x - slot.centerX, y - slot.centerY)
            if (dist <= hitRadius && dist < bestDist) {
                bestDist = dist
                bestIdx = i
            }
        }
        return bestIdx
    }

    private fun updateSelectedIcon(x: Float, y: Float) {
        if (isDismissing) return
        val hit = findHitIconIndex(x, y)
        if (hit != selectedChildIndex) {
            setSelectedIndex(hit)
        }
    }

    private fun setSelectedIndex(newIndex: Int) {
        selectedChildIndex = newIndex
        updateIconVisualStates()
        if (newIndex in iconSlots.indices) {
            val slot = iconSlots[newIndex]
            showLabelPill(slot.label)
            val popOffset = FOCUS_RADIAL_OFFSET_DP * density
            haloCenterX = slot.centerX + slot.unitDirX * popOffset
            haloCenterY = slot.centerY + slot.unitDirY * popOffset
            haloRadius = iconRadius * 1.48f
            animateHaloVisibility(visible = true)
            if (newIndex != lastVibratedIndex) {
                performTickHaptic()
                lastVibratedIndex = newIndex
            }
        } else {
            lastVibratedIndex = -1
            hideLabelPill()
            animateHaloVisibility(visible = false)
        }
    }

    private fun updateIconVisualStates() {
        val hasFocus = selectedChildIndex in iconSlots.indices
        val popOffset = FOCUS_RADIAL_OFFSET_DP * density

        iconSlots.forEachIndexed { index, slot ->
            val isFocused = index == selectedChildIndex
            val targetScale = when {
                isFocused -> FOCUS_SCALE
                hasFocus -> UNFOCUSED_SCALE
                else -> 1f
            }
            val targetTx = if (isFocused) slot.unitDirX * popOffset else 0f
            val targetTy = if (isFocused) slot.unitDirY * popOffset else 0f
            val targetAlpha = when {
                isFocused -> 1f
                hasFocus -> UNFOCUSED_ALPHA
                else -> 1f
            }

            animateSpring(slot, DynamicAnimation.SCALE_X, targetScale, FOCUS_STIFFNESS, FOCUS_DAMPING)
            animateSpring(slot, DynamicAnimation.SCALE_Y, targetScale, FOCUS_STIFFNESS, FOCUS_DAMPING)
            animateSpring(slot, DynamicAnimation.TRANSLATION_X, targetTx, FOCUS_STIFFNESS, FOCUS_DAMPING)
            animateSpring(slot, DynamicAnimation.TRANSLATION_Y, targetTy, FOCUS_STIFFNESS, FOCUS_DAMPING)

            slot.view.animate()
                .alpha(targetAlpha)
                .setDuration(120L)
                .start()
        }
    }

    private fun showLabelPill(text: String) {
        val wasVisible = labelPill.visibility == View.VISIBLE && labelPill.alpha > 0.2f
        labelPill.text = text
        val screenWidth = windowManager.currentWindowMetrics.bounds.width()
        val maxPillWidth = (screenWidth * 0.62f).toInt().coerceAtLeast(1)
        labelPill.measure(
            MeasureSpec.makeMeasureSpec(maxPillWidth, MeasureSpec.AT_MOST),
            MeasureSpec.makeMeasureSpec(height.coerceAtLeast(1), MeasureSpec.AT_MOST),
        )
        layoutLabelPill(screenWidth)

        labelPill.visibility = View.VISIBLE
        labelPill.animate().cancel()
        if (wasVisible) {
            labelPill.scaleX = 0.93f
            labelPill.scaleY = 0.93f
        } else {
            labelPill.alpha = 0f
            labelPill.scaleX = 0.84f
            labelPill.scaleY = 0.84f
        }
        labelPill.animate()
            .alpha(1f)
            .scaleX(1f)
            .scaleY(1f)
            .setDuration(140L)
            .setInterpolator(DecelerateInterpolator(1.6f))
            .start()
    }

    private fun hideLabelPill() {
        if (labelPill.visibility != View.VISIBLE) return
        labelPill.animate().cancel()
        labelPill.animate()
            .alpha(0f)
            .scaleX(0.86f)
            .scaleY(0.86f)
            .setDuration(110L)
            .setInterpolator(AccelerateInterpolator())
            .withEndAction {
                if (selectedChildIndex !in iconSlots.indices) {
                    labelPill.visibility = View.INVISIBLE
                }
            }
            .start()
    }

    private fun animateHaloVisibility(visible: Boolean) {
        val target = if (visible) 1f else 0f
        haloAnimator?.cancel()
        haloAnimator = ValueAnimator.ofFloat(haloAlpha, target).apply {
            duration = if (visible) 140L else 110L
            interpolator = DecelerateInterpolator()
            addUpdateListener { anim ->
                haloAlpha = anim.animatedValue as Float
                invalidate()
            }
            start()
        }
    }

    private fun performTickHaptic() {
        vibrator?.vibrate(VibrationEffect.createPredefined(VibrationEffect.EFFECT_TICK))
    }

    private fun performConfirmHaptic() {
        vibrator?.vibrate(VibrationEffect.createPredefined(VibrationEffect.EFFECT_CLICK))
    }

    fun dispatchTouchCoordinates(x: Float, y: Float, isUp: Boolean) {
        if (isDismissing) return
        if (!hasLaidOut) {
            pendingTouchEvents.addLast(Triple(x, y, isUp))
            return
        }
        when {
            !isTouching && !isUp -> {
                isTouching = true
                hasReceivedTouch = true
                updateSelectedIcon(x, y)
            }
            isTouching && !isUp -> {
                updateSelectedIcon(x, y)
            }
            isUp -> {
                if (x >= 0f && y >= 0f) {
                    hasReceivedTouch = true
                    updateSelectedIcon(x, y)
                }
                handleTouchUp()
            }
        }
    }

    companion object {
        private const val SCRIM_MAX_ALPHA = 132
        private const val INTRO_SCRIM_MS = 200L
        private const val INTRO_ARC_MS = 260L
        private const val INTRO_STAGGER_MS = 20L
        private const val OUTRO_DURATION_MS = 165L

        private const val INTRO_STIFFNESS = 420f
        private const val INTRO_DAMPING = 0.68f
        private const val FOCUS_STIFFNESS = 520f
        private const val FOCUS_DAMPING = 0.65f

        private const val FOCUS_SCALE = 1.28f
        private const val UNFOCUSED_SCALE = 0.90f
        private const val UNFOCUSED_ALPHA = 0.78f
        private const val FOCUS_RADIAL_OFFSET_DP = 11f
        private const val HIT_RADIUS_MULTIPLIER = 1.38f

        @Suppress("DEPRECATION")
        fun createWindowLayoutParams(): WindowManager.LayoutParams = WindowManager.LayoutParams().apply {
            type = WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
            format = PixelFormat.RGBA_8888
            flags = WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS or
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
                WindowManager.LayoutParams.FLAG_FULLSCREEN or
                WindowManager.LayoutParams.FLAG_LAYOUT_INSET_DECOR or
                WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS or
                WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON or
                WindowManager.LayoutParams.FLAG_HARDWARE_ACCELERATED
            layoutInDisplayCutoutMode =
                WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
            width = WindowManager.LayoutParams.MATCH_PARENT
            height = WindowManager.LayoutParams.MATCH_PARENT
            systemUiVisibility = View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN or
                View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION or
                View.SYSTEM_UI_FLAG_LAYOUT_STABLE
        }
    }
}
