package com.vores.launcher;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.AnimatorSet;
import android.animation.ObjectAnimator;
import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.View;
import android.view.animation.AccelerateDecelerateInterpolator;
import android.view.animation.OvershootInterpolator;
import android.widget.FrameLayout;
import android.widget.ImageView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import net.kdt.pojavlaunch.LauncherActivity;
import net.kdt.pojavlaunch.R;

/** Short branded startup animation: logo settles in, a thin line fills, then the launcher opens. */
public final class VoresHomeActivity extends AppCompatActivity {
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable openLauncher = this::openLauncher;
    private boolean opened;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);

        FrameLayout root = new FrameLayout(this);
        root.setBackgroundColor(ContextCompat.getColor(this, R.color.vores_splash_bg));

        ImageView logo = new ImageView(this);
        logo.setImageResource(R.drawable.vores_logo);
        logo.setScaleType(ImageView.ScaleType.FIT_CENTER);
        root.addView(logo, new FrameLayout.LayoutParams(dp(168), dp(168), Gravity.CENTER));

        View bar = new View(this);
        bar.setBackgroundColor(ContextCompat.getColor(this, R.color.vores_accent));
        FrameLayout.LayoutParams barParams = new FrameLayout.LayoutParams(dp(96), dp(3), Gravity.CENTER);
        barParams.topMargin = dp(118);
        root.addView(bar, barParams);

        logo.setAlpha(0f);
        logo.setScaleX(0.8f);
        logo.setScaleY(0.8f);
        bar.setPivotX(0f);
        bar.setScaleX(0f);

        ObjectAnimator fade = ObjectAnimator.ofFloat(logo, View.ALPHA, 0f, 1f).setDuration(380L);
        ObjectAnimator scaleX = ObjectAnimator.ofFloat(logo, View.SCALE_X, 0.8f, 1f).setDuration(520L);
        ObjectAnimator scaleY = ObjectAnimator.ofFloat(logo, View.SCALE_Y, 0.8f, 1f).setDuration(520L);
        scaleX.setInterpolator(new OvershootInterpolator(1.05f));
        scaleY.setInterpolator(new OvershootInterpolator(1.05f));
        ObjectAnimator fill = ObjectAnimator.ofFloat(bar, View.SCALE_X, 0f, 1f).setDuration(650L);
        fill.setInterpolator(new AccelerateDecelerateInterpolator());

        AnimatorSet logoIn = new AnimatorSet();
        logoIn.playTogether(fade, scaleX, scaleY);
        AnimatorSet all = new AnimatorSet();
        all.playSequentially(logoIn, fill);
        all.addListener(new AnimatorListenerAdapter() {
            @Override
            public void onAnimationEnd(Animator animation) {
                handler.postDelayed(openLauncher, 120L);
            }
        });

        root.setOnClickListener(v -> openLauncher());
        setContentView(root);
        all.start();
    }

    private void openLauncher() {
        if (opened || isFinishing()) return;
        opened = true;
        handler.removeCallbacks(openLauncher);
        startActivity(new Intent(this, LauncherActivity.class));
        overridePendingTransition(R.anim.vores_enter, R.anim.vores_exit);
        finish();
    }

    private int dp(float value) {
        return (int) (value * getResources().getDisplayMetrics().density + 0.5f);
    }

    @Override
    protected void onDestroy() {
        handler.removeCallbacks(openLauncher);
        super.onDestroy();
    }
}
