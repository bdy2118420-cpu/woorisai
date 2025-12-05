package com.team6.woorisai

import android.animation.ValueAnimator
import android.view.MotionEvent
import android.view.View
import android.view.animation.AccelerateDecelerateInterpolator
import android.widget.TextView

object AnimationUtils {
    // 점수 카운팅 애니메이션
    fun animateScore(textView: TextView, start: Int, end: Int, duration: Long = 1500) {
        val animator = ValueAnimator.ofInt(start, end)
        animator.duration = duration
        animator.interpolator = AccelerateDecelerateInterpolator()

        animator.addUpdateListener { animation ->
            textView.text = "${animation.animatedValue}점"
        }
        animator.start()
    }

    // 뷰 등장 애니메이션
    fun slideUp(view: View, duration: Long = 800, startDelay: Long = 0) {
        view.alpha = 0f
        view.translationY = 100f

        view.animate()
            .alpha(1f)
            .translationY(0f)
            .setDuration(duration)
            .setStartDelay(startDelay)
            .setInterpolator(AccelerateDecelerateInterpolator())
            .start()
    }

    // 🔴 [수정됨] 버튼 쫀득한 효과 (performClick 오류 해결)
    fun setBouncyClickEffect(view: View) {
        view.setOnTouchListener { v, event ->
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    v.animate().scaleX(0.95f).scaleY(0.95f).setDuration(100).start()
                }
                MotionEvent.ACTION_UP -> {
                    v.animate().scaleX(1f).scaleY(1f).setDuration(100).start()
                    v.performClick() // 🔴 이 줄이 있어야 접근성 경고가 사라집니다.
                }
                MotionEvent.ACTION_CANCEL -> {
                    v.animate().scaleX(1f).scaleY(1f).setDuration(100).start()
                }
            }
            true // 이벤트를 소비함 (onClick이 performClick에 의해 호출됨)
        }
    }
    // 리사이클러뷰 아이템이 아래에서 위로 순차적으로 올라오는 효과
    fun runLayoutAnimation(recyclerView: androidx.recyclerview.widget.RecyclerView) {
        val context = recyclerView.context
        val controller = android.view.animation.LayoutAnimationController(
            android.view.animation.AnimationUtils.loadAnimation(context, android.R.anim.slide_in_left) // 또는 커스텀 애니메이션
        )
        controller.delay = 0.15f // 각 아이템 간의 딜레이 (15%)
        controller.order = android.view.animation.LayoutAnimationController.ORDER_NORMAL

        // 커스텀 애니메이션 설정 (아래에서 위로, 투명도 포함)
        val animation = android.view.animation.TranslateAnimation(
            android.view.animation.Animation.RELATIVE_TO_SELF, 0f,
            android.view.animation.Animation.RELATIVE_TO_SELF, 0f,
            android.view.animation.Animation.RELATIVE_TO_PARENT, 0.5f, // 50% 아래에서 시작
            android.view.animation.Animation.RELATIVE_TO_SELF, 0f
        )
        animation.duration = 400
        animation.interpolator = android.view.animation.DecelerateInterpolator()

        val fadeAnim = android.view.animation.AlphaAnimation(0f, 1f)
        fadeAnim.duration = 400

        val set = android.view.animation.AnimationSet(true)
        set.addAnimation(animation)
        set.addAnimation(fadeAnim)

        val layoutController = android.view.animation.LayoutAnimationController(set, 0.15f)

        recyclerView.layoutAnimation = layoutController
        recyclerView.scheduleLayoutAnimation()
    }

}