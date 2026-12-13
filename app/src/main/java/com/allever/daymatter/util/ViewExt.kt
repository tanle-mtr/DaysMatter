package com.allever.daymatter.util

import android.animation.Animator
import android.animation.AnimatorListenerAdapter
import android.animation.ValueAnimator
import android.view.View
import android.view.animation.DecelerateInterpolator
import android.view.animation.OvershootInterpolator
import android.widget.TextView

/**
 * 丝滑动画扩展集合。所有动画均使用 Property Animation，避免频繁重绘。
 */

private val DEFAULT_INTERPOLATOR = DecelerateInterpolator(1.6f)

/** 按压回弹：轻按缩小，抬起或取消时弹性恢复。 */
fun View.pressSpring(
    pressedScale: Float = 0.94f,
    duration: Long = 150L
) {
    setOnTouchListener { v, event ->
        when (event.actionMasked) {
            android.view.MotionEvent.ACTION_DOWN -> {
                v.animate().cancel()
                v.animate().scaleX(pressedScale).scaleY(pressedScale)
                    .setDuration(duration).setInterpolator(DEFAULT_INTERPOLATOR).start()
            }
            android.view.MotionEvent.ACTION_UP, android.view.MotionEvent.ACTION_CANCEL -> {
                v.animate().cancel()
                v.animate().scaleX(1f).scaleY(1f)
                    .setDuration(260L).setInterpolator(OvershootInterpolator(1.4f)).start()
            }
        }
        false
    }
}

/** 点击时的一次弹性脉冲（不改变最终状态）。 */
fun View.bounceOnClick(strength: Float = 0.06f, action: (View) -> Unit) {
    setOnClickListener { v ->
        animate().cancel()
        animate().scaleX(1f - strength).scaleY(1f - strength).setDuration(90L)
            .withEndAction {
                animate().scaleX(1f).scaleY(1f).setDuration(320L)
                    .setInterpolator(OvershootInterpolator(2f)).start()
            }.start()
        action(v)
    }
}

/** 淡入 + 上浮进入动画，用于列表项/页面首次出现。 */
fun View.slideInUp(delay: Long = 0L, fromY: Float = 32f, duration: Long = 380L) {
    alpha = 0f
    translationY = fromY
    animate().cancel()
    animate().alpha(1f).translationY(0f)
        .setStartDelay(delay)
        .setDuration(duration)
        .setInterpolator(DEFAULT_INTERPOLATOR)
        .setListener(object : AnimatorListenerAdapter() {
            override fun onAnimationEnd(animation: Animator) {
                alpha = 1f; translationY = 0f
            }
        })
        .start()
}

/** 数字滚动动画：从当前值平滑过渡到目标值。 */
fun TextView.animateNumber(target: Int, duration: Long = 700L) {
    val start = text.toString().toIntOrNull() ?: 0
    if (start == target) { text = target.toString(); return }
    ValueAnimator.ofInt(start, target).apply {
        this.duration = duration
        interpolator = DEFAULT_INTERPOLATOR
        addUpdateListener { anim ->
            text = (anim.animatedValue as Int).toString()
        }
        start()
    }
}

/** FAB 旋转切换动画（展开/收起图标状态）。 */
fun View.rotateTo(degrees: Float, duration: Long = 260L) {
    animate().cancel()
    animate().rotation(degrees).setDuration(duration)
        .setInterpolator(OvershootInterpolator(1.2f)).start()
}

/** 卡片按压的 elevation 变化，模拟 Material 抬升。 */
fun View.liftOnPress(restElevation: Float, pressedElevation: Float) {
    setOnTouchListener { v, e ->
        when (e.actionMasked) {
            android.view.MotionEvent.ACTION_DOWN ->
                v.animate().translationZ(pressedElevation - restElevation).setDuration(120L).start()
            android.view.MotionEvent.ACTION_UP, android.view.MotionEvent.ACTION_CANCEL ->
                v.animate().translationZ(0f).setDuration(220L).start()
        }
        false
    }
}

/** 供 RecyclerView 交错动画计算延迟。 */
fun itemDelay(position: Int, step: Long = 28L, max: Long = 280L): Long =
    (position * step).coerceAtMost(max)
