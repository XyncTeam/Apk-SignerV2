package com.xync.apksigner;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PathMeasure;
import android.graphics.RectF;
import android.util.AttributeSet;
import android.view.View;

public class CheckMarkView extends View {
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path source = new Path();
    private final Path segment = new Path();
    private final RectF ring = new RectF();
    private final PathMeasure measure = new PathMeasure();
    private float progress;
    private float unit;
    private float cx;
    private float cy;
    private ValueAnimator animator;

    public CheckMarkView(Context c) { super(c); init(); }
    public CheckMarkView(Context c, AttributeSet a) { super(c, a); init(); }
    public CheckMarkView(Context c, AttributeSet a, int s) { super(c, a, s); init(); }

    private void init() {
        paint.setStrokeCap(Paint.Cap.ROUND);
        paint.setStrokeJoin(Paint.Join.ROUND);
        setContentDescription("APK berhasil di-sign");
        setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_YES);
    }

    @Override
    protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        super.onSizeChanged(w, h, oldw, oldh);
        unit = Math.min(w - getPaddingLeft() - getPaddingRight(),
                h - getPaddingTop() - getPaddingBottom());
        unit = Math.max(0f, unit);
        cx = getPaddingLeft() + (w - getPaddingLeft() - getPaddingRight()) / 2f;
        cy = getPaddingTop() + (h - getPaddingTop() - getPaddingBottom()) / 2f;
        float radius = unit * 0.37f;
        ring.set(cx - radius, cy - radius, cx + radius, cy + radius);
        source.reset();
        source.moveTo(cx - unit * 0.18f, cy);
        source.lineTo(cx - unit * 0.045f, cy + unit * 0.135f);
        source.lineTo(cx + unit * 0.205f, cy - unit * 0.135f);
        measure.setPath(source, false);
    }

    private float clamp(float value) { return Math.max(0f, Math.min(1f, value)); }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        if (unit <= 0f || progress <= 0f) return;
        float circle = clamp(progress / 0.60f);
        float check = clamp((progress - 0.36f) / 0.64f);
        float halo = clamp(progress / 0.42f);
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(0xFF69E0B5);
        paint.setAlpha((int) (25 * halo));
        canvas.drawCircle(cx, cy, unit * (0.35f + 0.13f * halo), paint);
        paint.setAlpha(255);
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(unit * 0.028f);
        paint.setColor(0xFF69E0B5);
        canvas.drawArc(ring, -90f, 360f * circle, false, paint);
        if (check > 0f) {
            segment.reset();
            measure.getSegment(0f, measure.getLength() * check, segment, true);
            paint.setStrokeWidth(unit * 0.060f);
            canvas.drawPath(segment, paint);
        }
    }

    public void animateCheck() {
        reset();
        if (!Motion.enabled()) {
            progress = 1f;
            invalidate();
            return;
        }
        animator = ValueAnimator.ofFloat(0f, 1f);
        animator.setDuration(820);
        animator.setInterpolator(Motion.STANDARD);
        animator.addUpdateListener(value -> {
            progress = (float) value.getAnimatedValue();
            invalidate();
        });
        animator.start();
    }

    public void reset() {
        if (animator != null) {
            animator.cancel();
            animator.removeAllUpdateListeners();
            animator = null;
        }
        progress = 0f;
        invalidate();
    }

    @Override
    protected void onDetachedFromWindow() {
        if (animator != null) {
            animator.cancel();
            animator.removeAllUpdateListeners();
            animator = null;
        }
        super.onDetachedFromWindow();
    }
}
