package com.example.tomatoplant.utils;

import android.view.MotionEvent;
import android.view.View;
import android.view.animation.AccelerateDecelerateInterpolator;

public class AnimUtils {

    /**
     * 给 View 添加点击缩放回弹效果 (微交互)
     * @param views 需要添加动画的 View 列表
     */
    public static void addBounceEffect(View... views) {
        for (View view : views) {
            if (view == null) continue;
            view.setOnTouchListener((v, event) -> {
                switch (event.getAction()) {
                    case MotionEvent.ACTION_DOWN:
                        // 按下：缩小到 0.9 倍
                        v.animate()
                                .scaleX(0.92f)
                                .scaleY(0.92f)
                                .setDuration(100)
                                .setInterpolator(new AccelerateDecelerateInterpolator())
                                .start();
                        break;
                    case MotionEvent.ACTION_UP:
                    case MotionEvent.ACTION_CANCEL:
                        // 松开：恢复原状
                        v.animate()
                                .scaleX(1f)
                                .scaleY(1f)
                                .setDuration(100)
                                .setInterpolator(new AccelerateDecelerateInterpolator())
                                .start();
                        // 记得手动触发点击事件，否则 setOnClickListener 会失效
                        if (event.getAction() == MotionEvent.ACTION_UP) {
                            v.performClick();
                        }
                        break;
                }
                return true; // 消费触摸事件
            });
        }
    }
}