package com.vores.launcher;

import android.animation.ValueAnimator;
import android.annotation.SuppressLint;
import android.os.Build;
import android.view.MotionEvent;
import android.view.View;
import android.view.animation.DecelerateInterpolator;

/** Small, allocation-light UI animations. They switch off when the system animation scale is 0. */
public final class UiAnim {
    private static final DecelerateInterpolator DECELERATE = new DecelerateInterpolator(1.6f);

    private UiAnim() {}

    public static boolean enabled() {
        return Build.VERSION.SDK_INT < 26 || ValueAnimator.areAnimatorsEnabled();
    }

    /** Gives views a short press-in / release feedback without touching their click handlers. */
    @SuppressLint("ClickableViewAccessibility")
    public static void pressable(View... views) {
        for (View v : views) {
            if (v == null) continue;
            v.setOnTouchListener((view, event) -> {
                switch (event.getActionMasked()) {
                    case MotionEvent.ACTION_DOWN:
                        scaleTo(view, 0.96f, 80L);
                        break;
                    case MotionEvent.ACTION_UP:
                    case MotionEvent.ACTION_CANCEL:
                        scaleTo(view, 1f, 140L);
                        break;
                    default:
                        break;
                }
                return false;
            });
        }
    }

    private static void scaleTo(View view, float scale, long duration) {
        if (!enabled()) return;
        view.animate().scaleX(scale).scaleY(scale).setDuration(duration)
                .setInterpolator(DECELERATE).start();
    }

    /** Fades and slides the given views in one after another. */
    public static void staggerIn(View... views) {
        if (!enabled()) return;
        float offset = 14f * views[0].getResources().getDisplayMetrics().density;
        long delay = 0L;
        for (View v : views) {
            if (v == null) continue;
            v.setAlpha(0f);
            v.setTranslationY(offset);
            v.animate().alpha(1f).translationY(0f).setStartDelay(delay).setDuration(280L)
                    .setInterpolator(DECELERATE).withLayer().start();
            delay += 55L;
        }
    }
}
