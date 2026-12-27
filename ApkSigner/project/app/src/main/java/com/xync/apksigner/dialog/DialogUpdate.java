package com.xync.apksigner.dialog;

import android.animation.ValueAnimator;
import android.app.Dialog;
import android.content.Context;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.Window;
import android.view.WindowManager;
import android.view.animation.PathInterpolator;
import android.widget.ScrollView;

import androidx.fragment.app.DialogFragment;
import androidx.fragment.app.FragmentActivity;
import androidx.fragment.app.FragmentManager;

import com.google.android.material.button.MaterialButton;
import com.xync.apksigner.R;

public final class DialogUpdate extends DialogFragment {
    private static final String VERSION = "V1.2.8";
    private static final String TAG = "xync.update.dialog.1.2.8";
    private static final String PREFS = "xync_update_notice";
    private static final String SEEN = "acknowledged_version";
    private ScrollView card;
    private View logo;
    private View version;
    private View details;
    private MaterialButton ok;
    private ValueAnimator dimAnimator;
    private boolean closing;

    public static void showIfNeeded(FragmentActivity activity) {
        if (activity.isFinishing() || activity.isDestroyed()) return;
        if (VERSION.equals(activity.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .getString(SEEN, ""))) return;
        FragmentManager manager = activity.getSupportFragmentManager();
        if (manager.isStateSaved() || manager.findFragmentByTag(TAG) != null) return;
        new DialogUpdate().showNow(manager, TAG);
    }

    @Override
    public void onCreate(Bundle state) {
        super.onCreate(state);
        setCancelable(false);
    }

    @Override
    public Dialog onCreateDialog(Bundle state) {
        Dialog dialog = new Dialog(requireContext());
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        card = (ScrollView) LayoutInflater.from(requireContext()).inflate(R.layout.update_dialog, null, false);
        dialog.setContentView(card);
        dialog.setCanceledOnTouchOutside(false);
        logo = card.findViewById(R.id.updateLogoFrame);
        version = card.findViewById(R.id.updateVersion);
        details = card.findViewById(R.id.updateDetails);
        ok = card.findViewById(R.id.updateOk);
        ((android.widget.TextView) version).setText(VERSION);
        card.setBackground(surface(new int[]{0xFF152735, 0xFF0D1724, 0xFF101D2A}, 30, 0xFF36556B));
        card.setClipToOutline(true);
        card.findViewById(R.id.updateEyebrow).setBackground(
                surface(new int[]{0xFF173B4A, 0xFF17313F}, 40, 0xFF2D6274));
        details.setBackground(surface(new int[]{0xFF172B39, 0xFF132331}, 20, 0xFF294353));
        ok.setAllCaps(false);
        ok.setText("Ok");
        ok.setCornerRadius(dp(17));
        ok.setBackgroundTintList(android.content.res.ColorStateList.valueOf(0xFF8CE0FF));
        ok.setTextColor(0xFF102532);
        ok.setRippleColor(android.content.res.ColorStateList.valueOf(0x44345F73));
        ok.setOnClickListener(v -> closeWithAnimation());
        return dialog;
    }

    @Override
    public void onStart() {
        super.onStart();
        if (VERSION.equals(requireContext().getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .getString(SEEN, ""))) {
            dismissAllowingStateLoss();
            return;
        }
        Dialog dialog = getDialog();
        if (dialog == null || card == null) return;
        Window window = dialog.getWindow();
        if (window == null) return;
        window.setBackgroundDrawableResource(android.R.color.transparent);
        window.addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND);
        WindowManager.LayoutParams attributes = window.getAttributes();
        attributes.dimAmount = 0f;
        attributes.windowAnimations = 0;
        window.setAttributes(attributes);
        android.graphics.Rect bounds = requireActivity().getWindowManager().getCurrentWindowMetrics().getBounds();
        int width = Math.min(dp(420), Math.max(dp(1), bounds.width() - dp(40)));
        android.graphics.Insets bars = requireActivity().getWindowManager().getCurrentWindowMetrics()
                .getWindowInsets().getInsetsIgnoringVisibility(android.view.WindowInsets.Type.systemBars()
                        | android.view.WindowInsets.Type.displayCutout());
        int maxHeight = Math.max(dp(1), bounds.height() - bars.top - bars.bottom - dp(40));
        card.measure(View.MeasureSpec.makeMeasureSpec(width, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(maxHeight, View.MeasureSpec.AT_MOST));
        window.setLayout(width, card.getMeasuredHeight());
        card.scrollTo(0, 0);
        closing = false;
        ok.setEnabled(true);
        if (!ValueAnimator.areAnimatorsEnabled()) {
            resetViews();
            animateDim(0.68f, 0);
            return;
        }
        card.setAlpha(0f);
        card.setScaleX(0.9f);
        card.setScaleY(0.9f);
        card.setTranslationY(dp(24));
        logo.setScaleX(0.72f);
        logo.setScaleY(0.72f);
        logo.setRotation(-8f);
        PathInterpolator easing = new PathInterpolator(0.18f, 0.85f, 0.22f, 1f);
        card.animate().alpha(1f).scaleX(1f).scaleY(1f).translationY(0f)
                .setDuration(380).setInterpolator(easing).start();
        logo.animate().scaleX(1f).scaleY(1f).rotation(0f).setStartDelay(70)
                .setDuration(440).setInterpolator(easing).start();
        reveal(version, 90);
        reveal(details, 140);
        reveal(ok, 190);
        animateDim(0.68f, 300);
    }

    private void reveal(View view, long delay) {
        view.setAlpha(0f);
        view.setTranslationY(dp(12));
        view.animate().alpha(1f).translationY(0f).setStartDelay(delay).setDuration(300)
                .setInterpolator(new PathInterpolator(0.2f, 0.8f, 0.2f, 1f)).start();
    }

    private void closeWithAnimation() {
        if (closing || card == null) return;
        closing = true;
        ok.setEnabled(false);
        requireContext().getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .edit().putString(SEEN, VERSION).apply();
        cancelMotion();
        if (!ValueAnimator.areAnimatorsEnabled()) {
            dismissAllowingStateLoss();
            return;
        }
        ok.animate().scaleX(0.96f).scaleY(0.96f).setStartDelay(0).setDuration(100).start();
        logo.animate().scaleX(0.9f).scaleY(0.9f).rotation(4f).setStartDelay(0).setDuration(210).start();
        card.animate().alpha(0f).scaleX(0.94f).scaleY(0.94f).translationY(dp(18))
                .setStartDelay(0).setDuration(220)
                .setInterpolator(new PathInterpolator(0.4f, 0f, 1f, 1f))
                .withEndAction(() -> {
                    if (isAdded()) dismissAllowingStateLoss();
                }).start();
        animateDim(0f, 220);
    }

    private void animateDim(float target, long duration) {
        Dialog dialog = getDialog();
        Window window = dialog == null ? null : dialog.getWindow();
        if (window == null) return;
        if (dimAnimator != null) dimAnimator.cancel();
        if (duration == 0) {
            WindowManager.LayoutParams attributes = window.getAttributes();
            attributes.dimAmount = target;
            window.setAttributes(attributes);
            return;
        }
        dimAnimator = ValueAnimator.ofFloat(window.getAttributes().dimAmount, target);
        dimAnimator.setDuration(duration);
        dimAnimator.addUpdateListener(animation -> {
            if (getDialog() == null || !getDialog().isShowing()) return;
            WindowManager.LayoutParams attributes = window.getAttributes();
            attributes.dimAmount = (float) animation.getAnimatedValue();
            window.setAttributes(attributes);
        });
        dimAnimator.start();
    }

    private GradientDrawable surface(int[] colors, int radius, int border) {
        GradientDrawable shape = new GradientDrawable(GradientDrawable.Orientation.TL_BR, colors);
        shape.setCornerRadius(dp(radius));
        shape.setStroke(dp(1), border);
        return shape;
    }

    private void resetViews() {
        for (View view : new View[]{card, logo, version, details, ok}) {
            if (view == null) continue;
            view.setAlpha(1f);
            view.setScaleX(1f);
            view.setScaleY(1f);
            view.setTranslationY(0f);
            view.setRotation(0f);
        }
    }

    private void cancelMotion() {
        if (dimAnimator != null) {
            dimAnimator.cancel();
            dimAnimator.removeAllUpdateListeners();
            dimAnimator = null;
        }
        for (View view : new View[]{card, logo, version, details, ok}) {
            if (view != null) view.animate().cancel();
        }
    }

    @Override
    public void onDestroyView() {
        cancelMotion();
        card = null;
        logo = null;
        version = null;
        details = null;
        ok = null;
        super.onDestroyView();
    }

    private int dp(float value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }
}