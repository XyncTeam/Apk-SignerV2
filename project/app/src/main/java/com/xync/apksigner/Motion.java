package com.xync.apksigner;

import android.animation.ValueAnimator;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.PathInterpolator;

final class Motion {
    static final PathInterpolator STANDARD = new PathInterpolator(0.2f, 0f, 0f, 1f);
    static final PathInterpolator EXIT = new PathInterpolator(0.4f, 0f, 1f, 1f);

    private Motion() { }

    static boolean enabled() { return ValueAnimator.areAnimatorsEnabled(); }

    static float dp(View view, float value) {
        return value * view.getResources().getDisplayMetrics().density;
    }

    static void cancel(View view) {
        view.animate().withEndAction(null);
        view.animate().cancel();

        view.animate().setStartDelay(0);
    }

    static void entrance(ViewGroup group) {
        for (int i = 0; i < group.getChildCount(); i++) {
            View child = group.getChildAt(i);
            if (child.getVisibility() != View.VISIBLE) continue;
            cancel(child);
            if (!enabled()) {
                child.setAlpha(1f);
                child.setTranslationY(0f);
                continue;
            }
            child.setAlpha(0f);
            child.setTranslationY(dp(child, 18));
            child.animate().alpha(1f).translationY(0f)
                    .setStartDelay(Math.min(i, 7) * 45L)
                    .setDuration(440).setInterpolator(STANDARD)
                    .withEndAction(() -> child.animate().setStartDelay(0)).start();
        }
    }

    static void pressFeedback(View view) {
        view.setOnTouchListener((v, event) -> {
            if (!v.isEnabled() || !enabled()) return false;
            switch (event.getActionMasked()) {
                case MotionEvent.ACTION_DOWN:
                    v.animate().scaleX(0.975f).scaleY(0.975f).setStartDelay(0)
                            .setDuration(100).setInterpolator(STANDARD).start();
                    break;
                case MotionEvent.ACTION_UP:
                case MotionEvent.ACTION_CANCEL:
                    v.animate().scaleX(1f).scaleY(1f).setStartDelay(0)
                            .setDuration(240).setInterpolator(STANDARD).start();
                    break;
                default:
                    break;
            }
            return false;
        });
    }

    static void reveal(View view) {
        cancel(view);
        view.setAlpha(enabled() ? 0f : 1f);
        view.setTranslationY(enabled() ? dp(view, 10) : 0f);
        if (enabled()) {
            view.animate().alpha(1f).translationY(0f).setDuration(300)
                    .setInterpolator(STANDARD).start();
        }
    }

    static void shake(View view) {
        view.clearAnimation();
        if (!enabled()) return;

        android.view.animation.TranslateAnimation shake =
                new android.view.animation.TranslateAnimation(0f, dp(view, 5), 0f, 0f);
        shake.setDuration(280);
        shake.setInterpolator(new android.view.animation.CycleInterpolator(2f));
        view.startAnimation(shake);
    }

    static void cancelTree(View view) {
        view.clearAnimation();
        cancel(view);
        if (view instanceof ViewGroup) {
            ViewGroup group = (ViewGroup) view;
            for (int i = 0; i < group.getChildCount(); i++) cancelTree(group.getChildAt(i));
        }
    }
}
