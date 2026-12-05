package com.xync.apksigner;

import androidx.appcompat.app.AlertDialog;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.database.Cursor;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.Environment;
import android.provider.OpenableColumns;
import android.provider.Settings;
import android.text.TextUtils;
import android.text.Layout;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewParent;
import android.view.ViewTreeObserver;
import android.transition.TransitionManager;
import com.google.android.material.button.MaterialButton;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;

import com.xync.apksigner.helper.ApkSignerHelper;
import com.xync.apksigner.helper.ApkVerifyHelper;
import com.xync.apksigner.helper.SignatureFileHelper;
import com.xync.apksigner.helper.FileHelper;
import com.xync.apksigner.helper.KeystoreHelper;
import com.xync.apksigner.helper.KeystoreStore;
import com.xync.apksigner.helper.SignResult;
import com.xync.apksigner.helper.SigningConfig;

import java.io.File;
import java.io.IOException;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class MainActivity extends AppCompatActivity {

    private TextView tvApkPath, tvKeystorePath, tvResult;
    private MaterialButton btnPickApk, btnPickKeystore, btnShowSavedKeystores, btnSign;
    private EditText etAlias, etPassword;
    private CheckBox cbV1, cbV2, cbV3, cbV31, cbV4;
    private com.google.android.material.materialswitch.MaterialSwitch cbAntiResign;
    private AlertDialog antiResignDialog;
    private boolean antiResignNoticeAccepted;
    private android.animation.ValueAnimator protectionAnimator;
    private GradientDrawable protectionBackground;
    private ProtectionBadgeDrawable protectionBadge;
    private android.widget.ImageView protectionCrossIcon, protectionCheckIcon;
    private TextView protectionBeta;
    private View protectionIcon;
    private float protectionProgress;
    private ProgressBar progressBar;
    private CheckMarkView ivSuccess;
    private static final int KEYSTORE_PAGE_SIZE = 10;
    private AlertDialog savedKeystoreDialog;
    private AlertDialog deleteKeystoreDialog;
    private LinearLayout dialogKeystoreList, dialogPagination;
    private ScrollView dialogKeystoreScroll;
    private TextView dialogPageLabel;
    private MaterialButton dialogPrevButton, dialogNextButton;
    private int keystorePage;
    private File rotationKeystoreFile;
    private LinearLayout rotationInputs;
    private TextView tvRotationKeystore;
    private MaterialButton btnPickRotationKeystore, btnSavedRotationKeystore;
    private EditText etRotationAlias, etRotationPassword, etRotationKeyPassword, etOldKeyPassword;
    private boolean choosingRotationKeystore;
    private boolean choosingProtectionOwner;
    private File protectionOwnerFile;
    private CheckBox cbUpdateProtection;
    private LinearLayout protectionUpdatePanel, protectionOwnerInputs;
    private TextView tvProtectionOwner;
    private MaterialButton btnPickProtectionOwner, btnSavedProtectionOwner;
    private EditText etProtectionOwnerAlias, etProtectionOwnerPassword, etProtectionOwnerKeyPassword;
    private MaterialButton btnVerifyApk;
    private boolean isVerifying;
    private Uri lastVerifyUri;
    private String lastVerifyName;
    private AlertDialog signatureReportDialog;

    private Uri apkUri;
    private String apkName = "input.apk";
    private File keystoreFile;
    private static final String OUTPUT_FOLDER = "Xync ApkSigner";
    private boolean pendingSignAfterPermission;
    private boolean storagePermissionInFlight;
    private boolean startupStorageChecked;
    private boolean isSigning = false;
    private ViewGroup container;
    private LinearLayout resultPanel;
    private int resultPresentation;
    private final Handler resultDismissHandler = new Handler(Looper.getMainLooper());
    private Runnable hideResultTask;

    private ScrollView keyboardScroll;
    private int keyboardPaddingLeft, keyboardPaddingTop, keyboardPaddingRight, keyboardPaddingBottom;
    private boolean keyboardOriginalClip, uiEffectsDestroyed;
    private WindowInsetsCompat keyboardInsets;
    private ViewTreeObserver.OnGlobalFocusChangeListener keyboardFocusListener;
    private ViewTreeObserver.OnGlobalLayoutListener keyboardLayoutListener;
    private final java.util.IdentityHashMap<View, Boolean> menuFadeTargets = new java.util.IdentityHashMap<>();
    private final Runnable revealFocusedInputTask = this::revealFocusedInput;

    private final ExecutorService bg = Executors.newSingleThreadExecutor();

    private final ActivityResultLauncher<String[]> pickApk =
            registerForActivityResult(new ActivityResultContracts.OpenDocument(), uri -> {
                if (uri == null || isSigning || isFinishing() || isDestroyed()) return;
                apkUri = uri;
                apkName = resolveApkName(uri);
                tvApkPath.setText(apkName);
                Motion.reveal(tvApkPath);
            });

    private final ActivityResultLauncher<String[]> pickKeystore =
            registerForActivityResult(new ActivityResultContracts.OpenDocument(), uri -> {
                if (uri == null || isSigning || isFinishing() || isDestroyed()) return;
                bg.execute(() -> {
                    try {
                        String rawName = uri.getLastPathSegment();
                        File saved = KeystoreStore.save(this, uri, rawName);
                        runOnUiThread(() -> {
                            if (isFinishing() || isDestroyed()) return;
                            keystoreFile = saved;
                            tvKeystorePath.setText(saved.getName()
                                    + "  (" + formatSize(saved.length()) + ")");
                            Motion.reveal(tvKeystorePath);
                            toast("Keystore disimpan: " + saved.getName());
                            updateSavedButton();
                            if (savedKeystoreDialog != null && savedKeystoreDialog.isShowing()) {
                                populateSavedKeystores();
                            }
                        });
                    } catch (Throwable t) {
                        runOnUiThread(() -> {
                            if (!isFinishing() && !isDestroyed()) toast("Gagal simpan: " + t.getMessage());
                        });
                    }
                });
            });

    private final ActivityResultLauncher<String[]> pickRotationKeystore =
            registerForActivityResult(new ActivityResultContracts.OpenDocument(), uri -> {
                if (uri == null || isSigning || isFinishing() || isDestroyed()) return;
                bg.execute(() -> {
                    try {
                        File saved = KeystoreStore.save(this, uri, uri.getLastPathSegment());
                        runOnUiThread(() -> {
                            if (isFinishing() || isDestroyed()) return;
                            selectRotationKeystore(saved);
                            updateSavedButton();
                        });
                    } catch (Exception e) {
                        runOnUiThread(() -> {
                            if (!isFinishing() && !isDestroyed()) {
                                toast("Gagal impor key baru: " + e.getMessage());
                            }
                        });
                    }
                });
            });

    private final ActivityResultLauncher<String[]> pickProtectionOwner =
            registerForActivityResult(new ActivityResultContracts.OpenDocument(), uri -> {
                if (uri == null || isSigning || isFinishing() || isDestroyed()) return;
                bg.execute(() -> {
                    try {
                        File saved = KeystoreStore.save(this, uri, uri.getLastPathSegment());
                        runOnUiThread(() -> {
                            if (isFinishing() || isDestroyed()) return;
                            selectProtectionOwner(saved);
                            updateSavedButton();
                        });
                    } catch (Exception error) {
                        runOnUiThread(() -> {
                            if (!isFinishing() && !isDestroyed()) toast("Gagal impor key pemilik: " + error.getMessage());
                        });
                    }
                });
            });

    private final ActivityResultLauncher<String[]> pickVerifyApk =
            registerForActivityResult(new ActivityResultContracts.OpenDocument(), uri -> {
                if (uri == null || isSigning || isFinishing() || isDestroyed()) return;
                lastVerifyUri = uri;
                lastVerifyName = SignatureFileHelper.displayName(this, uri);
                verifySelectedApk(null);
            });

    private final ActivityResultLauncher<String[]> pickVerifySidecar =
            registerForActivityResult(new ActivityResultContracts.OpenDocument(), uri -> {
                if (uri == null || isSigning || isFinishing() || isDestroyed()) return;
                if (!SignatureFileHelper.isSidecarName(SignatureFileHelper.displayName(this, uri))) {
                    toast("Pilih file .idsig atau .idsign");
                    return;
                }
                verifySelectedApk(uri);
            });

    private final ActivityResultLauncher<Intent> storageAccess =
            registerForActivityResult(new ActivityResultContracts.StartActivityForResult(), result -> {
                storagePermissionInFlight = false;
                boolean resume = pendingSignAfterPermission;
                pendingSignAfterPermission = false;
                if (isFinishing() || isDestroyed()) return;
                if (Environment.isExternalStorageManager()) {
                    if (resume) startSigning();
                } else {
                    toast("Izin akses semua file belum diaktifkan. Aktifkan sebelum signing.");
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        WindowCompat.setDecorFitsSystemWindows(getWindow(), false);
        getWindow().setSoftInputMode((getWindow().getAttributes().softInputMode
                & ~android.view.WindowManager.LayoutParams.SOFT_INPUT_MASK_ADJUST)
                | android.view.WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);
        setContentView(R.layout.activity_main);
        KeystoreStore.getDir(this);

        bindViews();
        configureRotationInputs();
        wireListeners();
        updateSavedButton();
        restoreSelections(savedInstanceState);

        container = findViewById(R.id.container);
        configureResultPanel();
        configureVerificationButton();
        configureAntiResign(savedInstanceState);
        configureProtectionOwnerInputs(savedInstanceState);
        configureKeyboardVisibility();
        ViewCompat.setOnApplyWindowInsetsListener(container, (v, insets) -> {
            Insets bars = insets.getInsets(
                    WindowInsetsCompat.Type.systemBars() | WindowInsetsCompat.Type.displayCutout());
            int base = (int) dp(16);
            v.setPadding(bars.left + base, bars.top + base, bars.right + base, bars.bottom + base);
            keyboardInsets = insets;
            updateKeyboardViewport();
            scheduleFocusedInput(100);
            return insets;
        });
        ViewCompat.requestApplyInsets(container);

        Motion.entrance(container);
    }

    @Override
    protected void onPostResume() {
        super.onPostResume();

        if (startupStorageChecked || isFinishing() || isDestroyed()) return;
        startupStorageChecked = true;
        if (!storagePermissionInFlight && !Environment.isExternalStorageManager()) {
            openStorageSettings(false);
        }
    }

    private void configureKeyboardVisibility() {
        ViewParent parent = container.getParent();
        while (parent instanceof View) {
            if (parent instanceof ScrollView) {
                keyboardScroll = (ScrollView) parent;
                break;
            }
            parent = parent.getParent();
        }
        if (keyboardScroll == null) return;
        keyboardPaddingLeft = keyboardScroll.getPaddingLeft();
        keyboardPaddingTop = keyboardScroll.getPaddingTop();
        keyboardPaddingRight = keyboardScroll.getPaddingRight();
        keyboardPaddingBottom = keyboardScroll.getPaddingBottom();
        keyboardOriginalClip = keyboardScroll.getClipToPadding();
        keyboardFocusListener = (oldFocus, newFocus) -> {
            if (newFocus instanceof EditText && isInsideView(newFocus, container)) scheduleFocusedInput(100);
        };
        keyboardLayoutListener = () -> {
            if (updateKeyboardViewport()) scheduleFocusedInput(50);
        };
        keyboardScroll.getViewTreeObserver().addOnGlobalFocusChangeListener(keyboardFocusListener);
        keyboardScroll.getViewTreeObserver().addOnGlobalLayoutListener(keyboardLayoutListener);
        ViewCompat.setWindowInsetsAnimationCallback(keyboardScroll,
                new androidx.core.view.WindowInsetsAnimationCompat.Callback(
                        androidx.core.view.WindowInsetsAnimationCompat.Callback.DISPATCH_MODE_CONTINUE_ON_SUBTREE) {
                    @Override
                    public WindowInsetsCompat onProgress(WindowInsetsCompat insets,
                            java.util.List<androidx.core.view.WindowInsetsAnimationCompat> animations) {
                        return insets;
                    }

                    @Override
                    public void onEnd(androidx.core.view.WindowInsetsAnimationCompat animation) {
                        if (uiEffectsDestroyed) return;
                        WindowInsetsCompat current = ViewCompat.getRootWindowInsets(keyboardScroll);
                        if (current != null) keyboardInsets = current;
                        updateKeyboardViewport();
                        scheduleFocusedInput(0);
                    }
                });
    }

    private boolean updateKeyboardViewport() {
        if (keyboardScroll == null || uiEffectsDestroyed || keyboardScroll.getHeight() <= 0) return false;
        int ime = keyboardInsets == null ? 0 : keyboardInsets.getInsets(WindowInsetsCompat.Type.ime()).bottom;
        android.graphics.Rect windowBounds = getWindowManager().getCurrentWindowMetrics().getBounds();
        android.graphics.Rect visible = new android.graphics.Rect();
        keyboardScroll.getWindowVisibleDisplayFrame(visible);
        int keyboardTop = windowBounds.bottom;
        boolean imeVisible = ime > 0;
        if (imeVisible) keyboardTop = windowBounds.bottom - ime;
        if (visible.height() > 0 && windowBounds.bottom - visible.bottom > dp(120)) {
            keyboardTop = Math.min(keyboardTop, visible.bottom);
            imeVisible = true;
        }
        int[] position = new int[2];
        keyboardScroll.getLocationOnScreen(position);
        int overlap = imeVisible
                ? Math.max(0, position[1] + keyboardScroll.getHeight() - keyboardTop) : 0;
        int bottom = keyboardPaddingBottom + overlap;
        boolean changed = keyboardScroll.getPaddingBottom() != bottom;
        if (changed) {
            keyboardScroll.setPadding(keyboardPaddingLeft, keyboardPaddingTop, keyboardPaddingRight, bottom);
        }
        boolean clip = imeVisible || keyboardOriginalClip;
        if (keyboardScroll.getClipToPadding() != clip) keyboardScroll.setClipToPadding(clip);
        return changed;
    }

    private void scheduleFocusedInput(long delay) {
        if (keyboardScroll == null || uiEffectsDestroyed) return;
        keyboardScroll.removeCallbacks(revealFocusedInputTask);
        keyboardScroll.postDelayed(revealFocusedInputTask, delay);
    }

    private void revealFocusedInput() {
        if (keyboardScroll == null || uiEffectsDestroyed || isFinishing() || isDestroyed()) return;
        View focus = getCurrentFocus();
        if (!(focus instanceof EditText) || !focus.isShown() || !isInsideView(focus, container)) return;
        int[] scrollPosition = new int[2];
        int[] fieldPosition = new int[2];
        keyboardScroll.getLocationOnScreen(scrollPosition);
        focus.getLocationOnScreen(fieldPosition);
        android.graphics.Rect visible = new android.graphics.Rect();
        keyboardScroll.getWindowVisibleDisplayFrame(visible);
        int margin = (int) dp(16);
        int top = scrollPosition[1] + keyboardScroll.getPaddingTop() + margin;
        int bottom = scrollPosition[1] + keyboardScroll.getHeight() - keyboardScroll.getPaddingBottom() - margin;
        if (visible.height() > 0) {
            top = Math.max(top, visible.top + margin);
            bottom = Math.min(bottom, visible.bottom - margin);
        }
        if (bottom <= top) return;
        int fieldTop = fieldPosition[1];
        int fieldBottom = fieldTop + focus.getHeight();
        if (fieldBottom - fieldTop > bottom - top) {
            EditText input = (EditText) focus;
            Layout layout = input.getLayout();
            if (layout != null) {
                int selection = Math.max(0, Math.min(input.length(), input.getSelectionEnd()));
                int line = layout.getLineForOffset(selection);
                fieldTop = fieldPosition[1] + input.getTotalPaddingTop()
                        + layout.getLineTop(line) - input.getScrollY();
                fieldBottom = fieldPosition[1] + input.getTotalPaddingTop()
                        + layout.getLineBottom(line) - input.getScrollY();
            }
        }
        int delta = fieldBottom > bottom ? fieldBottom - bottom : fieldTop < top ? fieldTop - top : 0;
        if (delta != 0) keyboardScroll.smoothScrollBy(0, delta);
    }

    private static boolean isInsideView(View child, View ancestor) {
        View current = child;
        while (current != null) {
            if (current == ancestor) return true;
            ViewParent parent = current.getParent();
            current = parent instanceof View ? (View) parent : null;
        }
        return false;
    }

    private void fadeMenuVisibility(View view, boolean visible) {
        menuFadeTargets.put(view, visible);
        view.animate().withEndAction(null);
        view.animate().cancel();
        if (!visible) {
            View focus = getCurrentFocus();
            if (focus != null && isInsideView(focus, view)) {
                android.view.inputmethod.InputMethodManager keyboard =
                        (android.view.inputmethod.InputMethodManager) getSystemService(INPUT_METHOD_SERVICE);
                if (keyboard != null) keyboard.hideSoftInputFromWindow(focus.getWindowToken(), 0);
                focus.clearFocus();
            }
        }
        if (!Motion.enabled() || (!ViewCompat.isLaidOut(view) && !visible) || uiEffectsDestroyed) {
            view.setAlpha(1f);
            view.setVisibility(visible ? View.VISIBLE : View.GONE);
            scheduleFocusedInput(80);
            return;
        }
        if (visible && view.getVisibility() != View.VISIBLE) {
            view.setAlpha(0f);
            view.setVisibility(View.VISIBLE);
        }
        if (!visible && view.getVisibility() != View.VISIBLE) {
            view.setAlpha(1f);
            view.setVisibility(View.GONE);
            return;
        }
        view.animate().alpha(visible ? 1f : 0f).setStartDelay(0)
                .setDuration(visible ? 220 : 160).setInterpolator(Motion.STANDARD)
                .withEndAction(() -> {
                    if (uiEffectsDestroyed || !Boolean.valueOf(visible).equals(menuFadeTargets.get(view))) return;
                    view.setVisibility(visible ? View.VISIBLE : View.GONE);
                    view.setAlpha(1f);
                    scheduleFocusedInput(80);
                }).start();
    }

    private void fadeMenuContent(View view, long duration) {
        if (view == null || uiEffectsDestroyed) return;
        view.animate().withEndAction(null);
        view.animate().cancel();
        if (!Motion.enabled()) {
            view.setAlpha(1f);
            return;
        }
        view.setAlpha(0f);
        view.animate().alpha(1f).setStartDelay(0).setDuration(duration)
                .setInterpolator(Motion.STANDARD).start();
    }

    private void showDialogWithFade(AlertDialog dialog) {
        if (uiEffectsDestroyed || isFinishing() || isDestroyed()) return;
        if (dialog.getWindow() != null) dialog.getWindow().setWindowAnimations(0);
        dialog.show();
        if (dialog.getWindow() != null) {
            fadeMenuContent(dialog.getWindow().getDecorView(), 220);
        }
    }

    private void disposeKeyboardVisibility() {
        uiEffectsDestroyed = true;
        if (keyboardScroll == null) return;
        keyboardScroll.removeCallbacks(revealFocusedInputTask);
        ViewTreeObserver observer = keyboardScroll.getViewTreeObserver();
        if (observer.isAlive()) {
            if (keyboardFocusListener != null) observer.removeOnGlobalFocusChangeListener(keyboardFocusListener);
            if (keyboardLayoutListener != null) observer.removeOnGlobalLayoutListener(keyboardLayoutListener);
        }
        ViewCompat.setWindowInsetsAnimationCallback(keyboardScroll, null);
        if (container != null) ViewCompat.setOnApplyWindowInsetsListener(container, null);
        keyboardFocusListener = null;
        keyboardLayoutListener = null;
    }

    private void configureResultPanel() {

        disableAutomaticLayoutAnimations(container);
        container.setClipChildren(false);
        container.setClipToPadding(false);

        if (ivSuccess.getParent() instanceof ViewGroup) {
            ((ViewGroup) ivSuccess.getParent()).removeView(ivSuccess);
        }
        if (tvResult.getParent() instanceof ViewGroup) {
            ((ViewGroup) tvResult.getParent()).removeView(tvResult);
        }
        resultPanel = new LinearLayout(this);
        resultPanel.setOrientation(LinearLayout.VERTICAL);
        resultPanel.setClipChildren(false);
        resultPanel.setClipToPadding(false);
        resultPanel.setPadding((int) dp(14), (int) dp(16),
                (int) dp(14), (int) dp(24));
        LinearLayout.LayoutParams panelParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        panelParams.topMargin = (int) dp(12);
        resultPanel.setLayoutParams(panelParams);

        LinearLayout.LayoutParams checkParams = new LinearLayout.LayoutParams(
                (int) dp(96), (int) dp(96));
        checkParams.gravity = Gravity.CENTER_HORIZONTAL;
        checkParams.bottomMargin = (int) dp(12);
        ivSuccess.setLayoutParams(checkParams);
        ivSuccess.setVisibility(View.GONE);
        resultPanel.addView(ivSuccess);

        tvResult.setLayoutParams(new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        tvResult.setSingleLine(false);
        tvResult.setMaxLines(Integer.MAX_VALUE);
        tvResult.setEllipsize(null);
        tvResult.setHorizontallyScrolling(false);
        tvResult.setIncludeFontPadding(true);
        tvResult.setBreakStrategy(Layout.BREAK_STRATEGY_SIMPLE);
        tvResult.setHyphenationFrequency(Layout.HYPHENATION_FREQUENCY_NONE);
        tvResult.setGravity(Gravity.START | Gravity.TOP);
        tvResult.setLineSpacing(dp(4), 1f);
        tvResult.setPadding(0, (int) dp(4), 0, (int) dp(8));
        tvResult.setVisibility(View.VISIBLE);
        resultPanel.addView(tvResult);
        resultPanel.setVisibility(View.GONE);
        container.addView(resultPanel);
    }

    private void disableAutomaticLayoutAnimations(ViewGroup group) {
        group.setLayoutTransition(null);
        for (int i = 0; i < group.getChildCount(); i++) {
            View child = group.getChildAt(i);
            if (child instanceof ViewGroup) disableAutomaticLayoutAnimations((ViewGroup) child);
        }
    }

    private void stopResultMotion() {
        resultPresentation++;
        cancelResultDismiss();
        TransitionManager.endTransitions(container);
        Motion.cancel(resultPanel);
        Motion.cancel(tvResult);
        Motion.cancel(ivSuccess);
        resultPanel.setAlpha(1f);
        resultPanel.setTranslationY(0f);
        tvResult.setAlpha(1f);
        tvResult.setTranslationY(0f);
        ivSuccess.setAlpha(1f);
        ivSuccess.setTranslationY(0f);
        ivSuccess.setScaleX(1f);
        ivSuccess.setScaleY(1f);
    }

    private void cancelResultDismiss() {
        if (hideResultTask != null) {
            resultDismissHandler.removeCallbacks(hideResultTask);
            hideResultTask = null;
        }
    }

    private void hideResultStatus(int presentation) {
        if (isFinishing() || isDestroyed() || presentation != resultPresentation) return;
        ivSuccess.reset();
        ivSuccess.setVisibility(View.GONE);
        ivSuccess.setAlpha(1f);
        ivSuccess.setScaleX(1f);
        ivSuccess.setScaleY(1f);
        tvResult.setText("");
        resultPanel.setVisibility(View.GONE);
        resultPanel.setAlpha(1f);
        resultPanel.setTranslationY(0f);
        container.requestLayout();
    }

    private void scheduleResultDismiss(int presentation) {
        cancelResultDismiss();
        boolean animate = Motion.enabled();
        hideResultTask = () -> {
            hideResultTask = null;
            if (isFinishing() || isDestroyed() || presentation != resultPresentation) return;
            if (resultPanel.getVisibility() != View.VISIBLE) return;
            if (!Motion.enabled()) {
                hideResultStatus(presentation);
                return;
            }
            Motion.cancel(resultPanel);
            resultPanel.animate().alpha(0f).translationY(-dp(6))
                    .setStartDelay(0).setDuration(animate ? 200 : 0)
                    .setInterpolator(Motion.STANDARD)
                    .withEndAction(() -> hideResultStatus(presentation)).start();
        };
        resultDismissHandler.postDelayed(hideResultTask, animate ? 2800L : 3000L);
    }

    private void presentResult(boolean success) {
        resultPanel.setVisibility(View.VISIBLE);
        resultPanel.requestLayout();
        tvResult.requestLayout();
        container.requestLayout();
        final int presentation = resultPresentation;

        resultPanel.getViewTreeObserver().addOnPreDrawListener(
                new ViewTreeObserver.OnPreDrawListener() {
                    @Override
                    public boolean onPreDraw() {
                        ViewTreeObserver observer = resultPanel.getViewTreeObserver();
                        if (observer.isAlive()) observer.removeOnPreDrawListener(this);
                        if (isFinishing() || isDestroyed() || presentation != resultPresentation) {
                            return true;
                        }
                        if (success) ivSuccess.animateCheck();
                        scheduleResultDismiss(presentation);
                        if (Motion.enabled()) {
                            resultPanel.setAlpha(0f);
                            resultPanel.animate().alpha(1f).setStartDelay(0).setDuration(240)
                                    .setInterpolator(Motion.STANDARD).start();
                        }
                        ViewParent parent = container.getParent();
                        while (parent instanceof View) {
                            if (parent instanceof ScrollView) {
                                ScrollView scroll = (ScrollView) parent;

                                int top = Math.max(0, resultPanel.getTop() - (int) dp(12));
                                if (Motion.enabled()) scroll.smoothScrollTo(0, top);
                                else scroll.scrollTo(0, top);
                                break;
                            }
                            parent = parent.getParent();
                        }
                        return true;
                    }
                });
    }

    private void bindViews() {
        tvApkPath = findViewById(R.id.tvApkPath);
        tvKeystorePath = findViewById(R.id.tvKeystorePath);
        tvResult = findViewById(R.id.tvResult);
        btnPickApk = findViewById(R.id.btnPickApk);
        btnPickKeystore = findViewById(R.id.btnPickKeystore);
        btnShowSavedKeystores = findViewById(R.id.btnShowSavedKeystores);
        btnSign = findViewById(R.id.btnSign);
        etAlias = findViewById(R.id.etAlias);
        etPassword = findViewById(R.id.etPassword);
        cbV1 = findViewById(R.id.cbV1);
        cbV2 = findViewById(R.id.cbV2);
        cbV3 = findViewById(R.id.cbV3);
        cbV31 = findViewById(R.id.cbV31);
        cbV4 = findViewById(R.id.cbV4);
        progressBar = findViewById(R.id.progressBar);
        ivSuccess = findViewById(R.id.ivSuccess);
        View oldSection = findViewById(R.id.savedKeystoresSection);
        if (oldSection != null) oldSection.setVisibility(View.GONE);
    }

    private void configureAntiResign(Bundle state) {
        LinearLayout panel = new LinearLayout(this);
        panel.setOrientation(LinearLayout.HORIZONTAL);
        panel.setGravity(Gravity.CENTER_VERTICAL);
        panel.setPadding((int) dp(14), (int) dp(12), (int) dp(12), (int) dp(12));
        panel.setMinimumHeight((int) dp(76));
        protectionBackground = new GradientDrawable();
        protectionBackground.setOrientation(GradientDrawable.Orientation.TL_BR);
        protectionBackground.setCornerRadius(dp(22));
        panel.setBackground(protectionBackground);

        android.widget.FrameLayout emblem = new android.widget.FrameLayout(this);
        android.widget.ImageView icon = new android.widget.ImageView(this);
        protectionBadge = new ProtectionBadgeDrawable();
        icon.setImageDrawable(protectionBadge);
        emblem.addView(icon, new android.widget.FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        protectionCrossIcon = new android.widget.ImageView(this);
        protectionCrossIcon.setImageResource(R.drawable.ic_protection_cross);
        protectionCheckIcon = new android.widget.ImageView(this);
        protectionCheckIcon.setImageResource(R.drawable.ic_protection_check);
        for (android.widget.ImageView mark : new android.widget.ImageView[]{
                protectionCrossIcon, protectionCheckIcon}) {
            mark.setScaleType(android.widget.ImageView.ScaleType.FIT_CENTER);
            android.widget.FrameLayout.LayoutParams markParams = new android.widget.FrameLayout.LayoutParams(
                    (int) dp(24), (int) dp(24), Gravity.CENTER);
            emblem.addView(mark, markParams);
        }
        emblem.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS);
        protectionIcon = emblem;
        LinearLayout.LayoutParams iconParams = new LinearLayout.LayoutParams((int) dp(42), (int) dp(46));
        iconParams.rightMargin = (int) dp(12);
        panel.addView(emblem, iconParams);

        LinearLayout labels = new LinearLayout(this);
        labels.setOrientation(LinearLayout.VERTICAL);
        labels.setGravity(Gravity.CENTER_VERTICAL);
        TextView title = new TextView(this);
        title.setText("Anti-resign");
        title.setTextColor(0xFFF0FFF9);
        title.setTextSize(16);
        title.setTypeface(android.graphics.Typeface.DEFAULT, android.graphics.Typeface.BOLD);
        labels.addView(title);
        protectionBeta = new TextView(this);
        protectionBeta.setText("BETA");
        protectionBeta.setTextSize(10);
        protectionBeta.setLetterSpacing(0.16f);
        protectionBeta.setTypeface(android.graphics.Typeface.DEFAULT, android.graphics.Typeface.BOLD);
        LinearLayout.LayoutParams betaParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        betaParams.topMargin = (int) dp(3);
        labels.addView(protectionBeta, betaParams);
        labels.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS);
        panel.addView(labels, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        cbAntiResign = new com.google.android.material.materialswitch.MaterialSwitch(this);
        cbAntiResign.setContentDescription("Anti-resign, fitur beta");
        cbAntiResign.setMinimumWidth((int) dp(64));
        cbAntiResign.setMinimumHeight((int) dp(48));
        cbAntiResign.setShowText(false);
        cbAntiResign.setThumbIconDrawable(null);
        cbAntiResign.setThumbIconTintList(null);
        cbAntiResign.setThumbTintList(new android.content.res.ColorStateList(
                new int[][]{new int[]{-android.R.attr.state_enabled},
                        new int[]{android.R.attr.state_checked}, new int[]{}},
                new int[]{0xFF71889C, 0xFF8CE0FF, 0xFF8CE0FF}));
        cbAntiResign.setTrackTintList(new android.content.res.ColorStateList(
                new int[][]{new int[]{-android.R.attr.state_enabled},
                        new int[]{android.R.attr.state_checked}, new int[]{}},
                new int[]{0xFF293A36, 0xFF25866F, 0xFF303D48}));
        cbAntiResign.setTrackDecorationTintList(new android.content.res.ColorStateList(
                new int[][]{new int[]{android.R.attr.state_checked}, new int[]{}},
                new int[]{0xFF78E8C4, 0xFF60727F}));
        antiResignNoticeAccepted = state != null && state.getBoolean("antiResignEnabled", false);
        cbAntiResign.setChecked(antiResignNoticeAccepted);
        panel.addView(cbAntiResign, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        applyProtectionAppearance(antiResignNoticeAccepted ? 1f : 0f);
        cbAntiResign.setOnCheckedChangeListener((button, checked) -> {
            animateProtection(checked);
            if (protectionUpdatePanel != null) fadeMenuVisibility(protectionUpdatePanel, checked);
            if (checked) {
                antiResignNoticeAccepted = false;
                showProtectionNotice();
            } else {
                antiResignNoticeAccepted = false;
            }
        });
        panel.setOnClickListener(v -> {
            if (cbAntiResign.isEnabled()) cbAntiResign.performClick();
        });
        panel.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        int index = container.indexOfChild(btnSign);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        params.topMargin = (int) dp(4);
        params.bottomMargin = (int) dp(12);
        container.addView(panel, index < 0 ? container.getChildCount() : index, params);
    }

    private void configureProtectionOwnerInputs(Bundle state) {
        protectionUpdatePanel = new LinearLayout(this);
        protectionUpdatePanel.setOrientation(LinearLayout.VERTICAL);
        protectionUpdatePanel.setPadding((int) dp(12), 0, (int) dp(12), (int) dp(12));
        cbUpdateProtection = new com.google.android.material.checkbox.MaterialCheckBox(this);
        cbUpdateProtection.setText("Perbarui key proteksi APK ini");
        cbUpdateProtection.setTextColor(0xFFFFFFFF);
        cbUpdateProtection.setChecked(state != null && state.getBoolean("updateProtection", false));
        protectionUpdatePanel.addView(cbUpdateProtection);
        protectionOwnerInputs = new LinearLayout(this);
        protectionOwnerInputs.setOrientation(LinearLayout.VERTICAL);
        TextView hint = new TextView(this);
        hint.setText("KEY PEMILIK: keystore yang nyocokin sama pin proteksi terbaru. "
                + "Buat APK yang udah dirotasi, pake key paling akhir (Android 13 ke atas). "
                + "Ini cuma buat bukti kepemilikan doang."
                + "\nKEY HASIL: pake keystore utama di atas buat signing biasa, bre. "
                + "Buat V3.1, pake keystore utama sebagai key lama dan bagian rotasi sebagai key baru. "
                + "Jangan ketuker."
                + "\nGanti key biasa tuh bukan jaminan update instalasi lama lo bisa jalan.");
        hint.setTextSize(12);
        hint.setTextColor(0xFFAAB2BD);
        protectionOwnerInputs.addView(hint);
        btnPickProtectionOwner = new MaterialButton(this);
        btnPickProtectionOwner.setText("Pilih keystore PEMILIK (.jks / .p12)");
        btnPickProtectionOwner.setAllCaps(false);
        protectionOwnerInputs.addView(btnPickProtectionOwner);
        btnSavedProtectionOwner = new MaterialButton(this);
        btnSavedProtectionOwner.setText("Pilih key pemilik dari daftar tersimpan");
        btnSavedProtectionOwner.setAllCaps(false);
        protectionOwnerInputs.addView(btnSavedProtectionOwner);
        tvProtectionOwner = new TextView(this);
        tvProtectionOwner.setText("Key pemilik: belum dipilih");
        tvProtectionOwner.setTextColor(0xFFAAB2BD);
        tvProtectionOwner.setTextSize(12);
        protectionOwnerInputs.addView(tvProtectionOwner);
        etProtectionOwnerAlias = rotationField("Alias key PEMILIK", false);
        etProtectionOwnerPassword = rotationField("Password keystore PEMILIK", true);
        etProtectionOwnerKeyPassword = rotationField("Password private key PEMILIK (opsional)", true);
        protectionOwnerInputs.addView(etProtectionOwnerAlias);
        protectionOwnerInputs.addView(etProtectionOwnerPassword);
        protectionOwnerInputs.addView(etProtectionOwnerKeyPassword);
        protectionUpdatePanel.addView(protectionOwnerInputs);
        protectionOwnerInputs.setVisibility(cbUpdateProtection.isChecked() ? View.VISIBLE : View.GONE);
        protectionUpdatePanel.setVisibility(cbAntiResign.isChecked() ? View.VISIBLE : View.GONE);
        cbUpdateProtection.setOnCheckedChangeListener((button, checked) ->
                fadeMenuVisibility(protectionOwnerInputs, checked));
        btnPickProtectionOwner.setOnClickListener(v -> {
            if (!isSigning) pickProtectionOwner.launch(new String[]{"*/*"});
        });
        btnSavedProtectionOwner.setOnClickListener(v -> showSavedKeystoresDialog(false, true));
        Motion.pressFeedback(btnPickProtectionOwner);
        Motion.pressFeedback(btnSavedProtectionOwner);
        int index = container.indexOfChild(btnSign);
        container.addView(protectionUpdatePanel, index < 0 ? container.getChildCount() : index,
                new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT));
        if (state != null) {
            etProtectionOwnerAlias.setText(state.getString("protectionOwnerAlias", ""));
            String name = state.getString("protectionOwnerName");
            if (name != null && name.equals(new File(name).getName()) && !name.equals(".") && !name.equals("..")) {
                File file = new File(KeystoreStore.getDir(this), name);
                if (file.isFile()) selectProtectionOwner(file);
            }
        }
    }

    private void selectProtectionOwner(File file) {
        protectionOwnerFile = file;
        tvProtectionOwner.setText("Key pemilik: " + file.getName() + " (" + formatSize(file.length()) + ")");
        Motion.reveal(tvProtectionOwner);
    }

    private void showProtectionNotice() {
        if (isFinishing() || isDestroyed()
                || (antiResignDialog != null && antiResignDialog.isShowing())) return;
        antiResignDialog = new MaterialAlertDialogBuilder(this)
                .setTitle("Proteksi Anti-resign · Beta")
                .setMessage("Fitur ini masih beta, jadi belum sempurna dan di beberapa apk kadang work kadang juga gagal, saya sebagai developer masih mengembangkan proyek ini, jadi mohon bersabar")
                .setPositiveButton("Mengerti", (dialog, which) -> antiResignNoticeAccepted = true)
                .setNegativeButton("Batal", null)
                .create();
        antiResignDialog.setOnDismissListener(dialog -> {
            antiResignDialog = null;
            if (!antiResignNoticeAccepted && cbAntiResign.isChecked()) cbAntiResign.setChecked(false);
        });
        showDialogWithFade(antiResignDialog);
    }

    private void animateProtection(boolean enabled) {
        if (protectionAnimator != null) protectionAnimator.cancel();
        float end = enabled ? 1f : 0f;
        if (!Motion.enabled()) {
            applyProtectionAppearance(end);
            protectionIcon.setScaleX(1f);
            protectionIcon.setScaleY(1f);
            return;
        }
        protectionAnimator = android.animation.ValueAnimator.ofFloat(protectionProgress, end);
        protectionAnimator.setDuration(360);
        protectionAnimator.setInterpolator(Motion.STANDARD);
        protectionAnimator.addUpdateListener(animation ->
                applyProtectionAppearance((float) animation.getAnimatedValue()));
        protectionAnimator.start();
        Motion.cancel(protectionIcon);
        protectionIcon.setScaleX(0.90f);
        protectionIcon.setScaleY(0.90f);
        protectionIcon.animate().scaleX(1f).scaleY(1f).setDuration(340)
                .setInterpolator(new android.view.animation.OvershootInterpolator(1.3f)).start();
    }

    private void applyProtectionAppearance(float progress) {
        protectionProgress = progress;
        protectionBackground.setColors(new int[]{
                protectionColor(0xFF1B222D, 0xFF173E38, progress),
                protectionColor(0xFF1D2232, 0xFF1C2C3D, progress)});
        protectionBackground.setStroke(Math.max(1, (int) dp(1.2f)),
                protectionColor(0xFF3A4658, 0xFF72E2BF, progress));
        protectionBeta.setTextColor(protectionColor(0xFF9EACC1, 0xFF9AF5D6, progress));
        protectionBadge.setProgress(progress);
        float p = Math.max(0f, Math.min(1f, progress));
        float crossAlpha = 1f - Math.min(1f, p / 0.65f);
        float checkAlpha = Math.max(0f, (p - 0.35f) / 0.65f);
        protectionCrossIcon.setAlpha(crossAlpha);
        protectionCrossIcon.setRotation(45f * p);
        protectionCrossIcon.setScaleX(1f - 0.25f * p);
        protectionCrossIcon.setScaleY(1f - 0.25f * p);
        protectionCheckIcon.setAlpha(checkAlpha);
        protectionCheckIcon.setRotation(-35f * (1f - p));
        protectionCheckIcon.setScaleX(0.75f + 0.25f * p);
        protectionCheckIcon.setScaleY(0.75f + 0.25f * p);
        protectionCrossIcon.setVisibility(p >= 1f ? View.INVISIBLE : View.VISIBLE);
        protectionCheckIcon.setVisibility(p <= 0f ? View.INVISIBLE : View.VISIBLE);
        cbAntiResign.setStateDescription(progress >= 0.5f ? "Aktif" : "Nonaktif");
    }

    private static int protectionColor(int start, int end, float progress) {
        return (Integer) new android.animation.ArgbEvaluator().evaluate(progress, start, end);
    }

    private static final class ProtectionBadgeDrawable extends android.graphics.drawable.Drawable {
        private final android.graphics.Paint paint = new android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG);
        private final android.graphics.Path shield = new android.graphics.Path();
        private float progress;
        private int opacity = 255;
        private android.graphics.ColorFilter filter;

        ProtectionBadgeDrawable() {
            shield.moveTo(24, 3);
            shield.cubicTo(30, 6, 37, 8, 43, 9);
            shield.lineTo(43, 23);
            shield.cubicTo(43, 34, 35, 42, 24, 47);
            shield.cubicTo(13, 42, 5, 34, 5, 23);
            shield.lineTo(5, 9);
            shield.cubicTo(11, 8, 18, 6, 24, 3);
            shield.close();
        }

        void setProgress(float value) { progress = value; invalidateSelf(); }

        @Override public void draw(android.graphics.Canvas canvas) {
            android.graphics.Rect bounds = getBounds();
            int save = canvas.save();
            float scale = Math.min(bounds.width() / 48f, bounds.height() / 50f);
            canvas.translate(bounds.left + (bounds.width() - 48f * scale) / 2f,
                    bounds.top + (bounds.height() - 50f * scale) / 2f);
            canvas.scale(scale, scale);
            paint.setColorFilter(filter);
            paint.setStyle(android.graphics.Paint.Style.FILL);
            paint.setColor(protectionColor(0xFF293345, 0xFF245D50, progress));
            paint.setAlpha(opacity);
            canvas.drawPath(shield, paint);
            paint.setStyle(android.graphics.Paint.Style.STROKE);
            paint.setStrokeWidth(2.3f);
            paint.setStrokeCap(android.graphics.Paint.Cap.ROUND);
            paint.setStrokeJoin(android.graphics.Paint.Join.ROUND);
            paint.setColor(protectionColor(0xFF8293AC, 0xFF88F4CF, progress));
            paint.setAlpha(opacity);
            canvas.drawPath(shield, paint);
            canvas.restoreToCount(save);
        }

        @Override public void setAlpha(int alpha) { opacity = alpha; invalidateSelf(); }
        @Override public void setColorFilter(android.graphics.ColorFilter value) { filter = value; invalidateSelf(); }
        @Override public int getOpacity() { return android.graphics.PixelFormat.TRANSLUCENT; }
    }

    private byte[] loadGuardTemplate() throws IOException {
        try (java.io.InputStream input = getAssets().open("xync_guard.dex");
             java.io.ByteArrayOutputStream output = new java.io.ByteArrayOutputStream()) {
            byte[] buffer = new byte[4096];
            int count;
            while ((count = input.read(buffer)) != -1) {
                if (output.size() + count > 1024 * 1024) throw new IOException("Template anti-resign terlalu besar.");
                output.write(buffer, 0, count);
            }
            return output.toByteArray();
        }
    }

    private void configureVerificationButton() {
        LinearLayout panel = new LinearLayout(this);
        panel.setOrientation(LinearLayout.VERTICAL);
        panel.setPadding(0, 0, 0, (int) dp(12));
        btnVerifyApk = new MaterialButton(this);
        btnVerifyApk.setText("Cek Signature APK · V1–V4");
        btnVerifyApk.setAllCaps(false);
        panel.addView(btnVerifyApk, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        TextView hint = new TextView(this);
        hint.setText("Versi 1.2.0 Beta · Deteksi otomatis .idsig/.idsign di folder APK."
                + " Jika folder dibatasi provider, file V4 bisa dipilih dari dialog hasil.");
        hint.setTextColor(0xFFAAB2BD);
        hint.setTextSize(12);
        hint.setPadding((int) dp(4), (int) dp(4), (int) dp(4), (int) dp(4));
        panel.addView(hint);
        container.addView(panel, Math.min(2, container.getChildCount()),
                new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT));
        btnVerifyApk.setOnClickListener(v -> {
            if (!isSigning) pickVerifyApk.launch(new String[]{"application/vnd.android.package-archive", "*/*"});
        });
        Motion.pressFeedback(btnVerifyApk);
    }

    private void verifySelectedApk(Uri manualSidecar) {
        if (isSigning || lastVerifyUri == null || isFinishing() || isDestroyed()) return;
        final Uri source = lastVerifyUri;
        final String name = lastVerifyName == null ? "input.apk" : lastVerifyName;
        isVerifying = true;
        setSigning(true);
        stopResultMotion();
        resultPanel.setVisibility(View.VISIBLE);
        ivSuccess.reset();
        ivSuccess.setVisibility(View.GONE);
        tvResult.setTextColor(0xFF8CE0FF);
        tvResult.setText("Memeriksa " + name + "…\nSignature V1, V2, V3, V3.1 dan file V4 jika tersedia.");
        progressBar.setVisibility(View.VISIBLE);
        bg.execute(() -> {
            File cachedApk = null;
            SignatureFileHelper.Sidecar sidecar = null;
            try {
                cachedApk = FileHelper.copyUriToCache(this, source, "verify-apk");
                sidecar = SignatureFileHelper.find(this, source, name, manualSidecar);
                ApkVerifyHelper.Report report = ApkVerifyHelper.verify(cachedApk,
                        sidecar.cachedFile, name, sidecar.note);
                String packageDetails = "";
                try {
                    android.content.pm.PackageInfo info = getPackageManager()
                            .getPackageArchiveInfo(cachedApk.getAbsolutePath(), 0);
                    if (info != null) {
                        packageDetails = "Package: " + info.packageName
                                + "\nVersi: " + info.versionName + " (" + info.getLongVersionCode() + ")";
                        if (info.applicationInfo != null) {
                            packageDetails += "\nminSdk: " + info.applicationInfo.minSdkVersion
                                    + " · targetSdk: " + info.applicationInfo.targetSdkVersion;
                        }
                        packageDetails += "\n\n";
                    }
                } catch (RuntimeException ignored) { }
                final String details = packageDetails + report.text;
                runOnUiThread(() -> {
                    if (isFinishing() || isDestroyed()) return;
                    isVerifying = false;
                    stopResultMotion();
                    setSigning(false);
                    progressBar.setVisibility(View.GONE);
                    ivSuccess.setVisibility(report.valid ? View.VISIBLE : View.GONE);
                    tvResult.setTextColor(report.valid ? 0xFF69E0B5 : 0xFFFF939B);
                    tvResult.setText("Hasil cek: " + name + "\nSignature APK: "
                            + (report.apkValid ? "VALID" : "GAGAL DIVERIFIKASI")
                            + "\nV1 " + (report.v1 ? "✓" : "—")
                            + " · V2 " + (report.v2 ? "✓" : "—")
                            + " · V3 " + (report.v3 ? "✓" : "—")
                            + " · V3.1 " + (report.v31 ? "✓" : "—")
                            + " · V4 " + (report.v4 ? "✓" : "—")
                            + "\nLihat detail dialog untuk status, sertifikat dan peringatan.");
                    presentResult(report.valid);
                    showSignatureReport(details);
                });
            } catch (Exception e) {
                runOnUiThread(() -> {
                    if (isFinishing() || isDestroyed()) return;
                    isVerifying = false;
                    showFailure("Pemeriksaan signature: " + e.getMessage());
                });
            } finally {
                FileHelper.deleteQuiet(cachedApk);
                if (sidecar != null) FileHelper.deleteQuiet(sidecar.cachedFile);
            }
        });
    }

    private void showSignatureReport(String report) {
        if (signatureReportDialog != null) signatureReportDialog.dismiss();
        TextView text = new TextView(this);
        text.setText(report);
        text.setTextColor(0xFFE7EDF5);
        text.setTextSize(12);
        text.setTypeface(android.graphics.Typeface.MONOSPACE);
        text.setTextIsSelectable(true);
        text.setSingleLine(false);
        text.setMaxLines(Integer.MAX_VALUE);
        text.setHorizontallyScrolling(false);
        text.setBreakStrategy(Layout.BREAK_STRATEGY_SIMPLE);
        text.setPadding((int) dp(18), (int) dp(12), (int) dp(18), (int) dp(20));
        ScrollView scroll = new ScrollView(this);
        scroll.addView(text, new ScrollView.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        final AlertDialog reportDialog = new MaterialAlertDialogBuilder(this)
                .setTitle("Detail Signature APK")
                .setView(scroll)
                .setPositiveButton("Tutup", null)
                .setNeutralButton("Pilih .idsig", (dialog, which) -> {
                    if (!isSigning) pickVerifySidecar.launch(new String[]{"*/*"});
                })
                .setNegativeButton("Salin", null)
                .create();
        signatureReportDialog = reportDialog;
        reportDialog.setOnDismissListener(dialog -> {
            if (signatureReportDialog == reportDialog) signatureReportDialog = null;
        });
        reportDialog.setOnShowListener(dialog -> {
            AlertDialog current = reportDialog;
            current.getButton(AlertDialog.BUTTON_NEGATIVE).setOnClickListener(v -> {
                android.content.ClipboardManager clipboard = (android.content.ClipboardManager)
                        getSystemService(CLIPBOARD_SERVICE);
                if (clipboard != null) {
                    clipboard.setPrimaryClip(android.content.ClipData.newPlainText("Signature APK", report));
                    toast("Hasil pemeriksaan disalin");
                }
            });
            if (current.getWindow() != null) {
                current.getWindow().setLayout(ViewGroup.LayoutParams.MATCH_PARENT,
                        (int) (getResources().getDisplayMetrics().heightPixels * 0.85f));
            }
        });
        showDialogWithFade(reportDialog);
    }

    private EditText rotationField(String hint, boolean password) {
        EditText field = new EditText(this);
        field.setHint(hint);
        field.setTextSize(14);
        field.setTextColor(0xFFFFFFFF);
        field.setHintTextColor(0xFFAAB2BD);
        field.setSingleLine(true);
        field.setInputType(password
                ? android.text.InputType.TYPE_CLASS_TEXT
                    | android.text.InputType.TYPE_TEXT_VARIATION_PASSWORD
                : android.text.InputType.TYPE_CLASS_TEXT
                    | android.text.InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
        field.setSaveEnabled(false);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        params.topMargin = (int) dp(8);
        field.setLayoutParams(params);
        return field;
    }

    private void configureRotationInputs() {
        LinearLayout card = findViewById(R.id.keystoreCardContent);
        rotationInputs = new LinearLayout(this);
        rotationInputs.setOrientation(LinearLayout.VERTICAL);
        rotationInputs.setPadding(0, (int) dp(16), 0, (int) dp(8));
        TextView title = new TextView(this);
        title.setText("ROTASI V3.1 · ANDROID 13+");
        title.setTextColor(0xFF8CE0FF);
        title.setTextSize(14);
        title.setTypeface(null, android.graphics.Typeface.BOLD);
        rotationInputs.addView(title);
        TextView description = new TextView(this);
        description.setText("KEY LAMA: gunakan keystore, alias dan password di atas."
                + "\nKEY BARU: pilih keystore dan isi data di bawah."
                + "\nAndroid 13+ memakai key baru; Android sebelumnya memakai key lama.");
        description.setTextColor(0xFFAAB2BD);
        description.setTextSize(12);
        description.setPadding(0, (int) dp(8), 0, (int) dp(4));
        rotationInputs.addView(description);
        etOldKeyPassword = rotationField("Password private key LAMA (opsional)", true);
        rotationInputs.addView(etOldKeyPassword);
        btnPickRotationKeystore = new MaterialButton(this);
        btnPickRotationKeystore.setText("Pilih keystore BARU (.jks / .p12)");
        btnPickRotationKeystore.setAllCaps(false);
        rotationInputs.addView(btnPickRotationKeystore, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        btnSavedRotationKeystore = new MaterialButton(this);
        btnSavedRotationKeystore.setText("Pilih key baru dari daftar tersimpan");
        btnSavedRotationKeystore.setAllCaps(false);
        rotationInputs.addView(btnSavedRotationKeystore, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        tvRotationKeystore = new TextView(this);
        tvRotationKeystore.setText("Key baru: belum dipilih");
        tvRotationKeystore.setTextColor(0xFFAAB2BD);
        tvRotationKeystore.setTextSize(12);
        tvRotationKeystore.setPadding(0, (int) dp(6), 0, (int) dp(6));
        rotationInputs.addView(tvRotationKeystore);
        etRotationAlias = rotationField("Alias key BARU", false);
        etRotationPassword = rotationField("Password keystore BARU", true);
        etRotationKeyPassword = rotationField("Password private key BARU (opsional)", true);
        rotationInputs.addView(etRotationAlias);
        rotationInputs.addView(etRotationPassword);
        rotationInputs.addView(etRotationKeyPassword);
        card.addView(rotationInputs, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        rotationInputs.setVisibility(cbV31.isChecked() ? View.VISIBLE : View.GONE);
        cbV31.setOnCheckedChangeListener((button, checked) -> {
            fadeMenuVisibility(rotationInputs, checked);
            btnPickKeystore.setText(checked ? "Pilih keystore LAMA (.jks / .p12)"
                    : "Pilih dari File (.jks / .p12)");
            if (checked) cbV3.setChecked(true);
        });
        btnPickRotationKeystore.setOnClickListener(v -> {
            if (!isSigning) pickRotationKeystore.launch(new String[]{"*/*"});
        });
        btnSavedRotationKeystore.setOnClickListener(v -> showSavedKeystoresDialog(true));
        Motion.pressFeedback(btnPickRotationKeystore);
        Motion.pressFeedback(btnSavedRotationKeystore);
    }

    private void selectRotationKeystore(File file) {
        rotationKeystoreFile = file;
        tvRotationKeystore.setText("Key baru: " + file.getName()
                + " (" + formatSize(file.length()) + ")");
        Motion.reveal(tvRotationKeystore);
    }

    private void wireListeners() {
        btnPickApk.setOnClickListener(v ->
                pickApk.launch(new String[]{"application/vnd.android.package-archive", "*/*"}));
        btnPickKeystore.setOnClickListener(v -> pickKeystore.launch(new String[]{"*/*"}));
        btnShowSavedKeystores.setOnClickListener(v -> showSavedKeystoresDialog());
        btnSign.setOnClickListener(v -> startSigning());
        for (View button : new View[]{btnPickApk, btnPickKeystore,
                btnShowSavedKeystores, btnSign, cbV1, cbV2, cbV3, cbV31, cbV4}) {
            Motion.pressFeedback(button);
        }
    }

    @Override protected void onResume() {
        super.onResume();
        if (btnShowSavedKeystores != null) updateSavedButton();
        if (savedKeystoreDialog != null && savedKeystoreDialog.isShowing()) populateSavedKeystores();
    }

    private void showSavedKeystoresDialog() {
        showSavedKeystoresDialog(false);
    }

    private void showSavedKeystoresDialog(boolean forRotation) {
        showSavedKeystoresDialog(forRotation, false);
    }

    private void showSavedKeystoresDialog(boolean forRotation, boolean forOwner) {
        if (isSigning || isFinishing() || isDestroyed()) return;
        if (savedKeystoreDialog != null && savedKeystoreDialog.isShowing()) return;
        choosingRotationKeystore = forRotation;
        choosingProtectionOwner = forOwner;
        keystorePage = 0;

        LinearLayout content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding((int) dp(16), (int) dp(8), (int) dp(16), (int) dp(8));

        dialogKeystoreList = new LinearLayout(this);
        dialogKeystoreList.setOrientation(LinearLayout.VERTICAL);
        dialogKeystoreScroll = new ScrollView(this);
        dialogKeystoreScroll.setFillViewport(false);
        dialogKeystoreScroll.addView(dialogKeystoreList, new ScrollView.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        int listHeight = Math.min((int) dp(440),
                (int) (getResources().getDisplayMetrics().heightPixels * 0.45f));
        content.addView(dialogKeystoreScroll, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, listHeight));

        dialogPagination = new LinearLayout(this);
        dialogPagination.setGravity(Gravity.CENTER_VERTICAL);
        dialogPagination.setOrientation(LinearLayout.HORIZONTAL);
        dialogPagination.setPadding(0, (int) dp(8), 0, 0);

        dialogPrevButton = new MaterialButton(this);
        dialogPrevButton.setText("Prev");
        dialogPrevButton.setAllCaps(false);
        dialogPrevButton.setContentDescription("Halaman keystore sebelumnya");
        dialogPrevButton.setMinWidth(0);
        dialogPrevButton.setMinimumWidth(0);
        dialogPagination.addView(dialogPrevButton, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        dialogPageLabel = new TextView(this);
        dialogPageLabel.setGravity(Gravity.CENTER);
        dialogPageLabel.setTextColor(0xFFAAB2BD);
        dialogPageLabel.setTextSize(12);
        dialogPageLabel.setPadding((int) dp(6), 0, (int) dp(6), 0);
        dialogPagination.addView(dialogPageLabel, new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        dialogNextButton = new MaterialButton(this);
        dialogNextButton.setText("Next");
        dialogNextButton.setAllCaps(false);
        dialogNextButton.setContentDescription("Halaman keystore berikutnya");
        dialogNextButton.setMinWidth(0);
        dialogNextButton.setMinimumWidth(0);
        dialogPagination.addView(dialogNextButton, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        content.addView(dialogPagination, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        dialogPrevButton.setOnClickListener(v -> {
            if (keystorePage > 0) {
                keystorePage--;
                populateSavedKeystores();
            }
        });
        dialogNextButton.setOnClickListener(v -> {
            if (dialogNextButton.isEnabled()) {
                keystorePage++;
                populateSavedKeystores();
            }
        });
        Motion.pressFeedback(dialogPrevButton);
        Motion.pressFeedback(dialogNextButton);

        savedKeystoreDialog = new MaterialAlertDialogBuilder(this)
                .setTitle("Keystore Tersimpan")
                .setView(content)
                .setNegativeButton("Tutup", null)
                .create();
        savedKeystoreDialog.setOnDismissListener(dialog -> {
            savedKeystoreDialog = null;
            dialogKeystoreList = null;
            dialogKeystoreScroll = null;
            dialogPagination = null;
            dialogPageLabel = null;
            dialogPrevButton = null;
            dialogNextButton = null;
        });
        populateSavedKeystores();
        showDialogWithFade(savedKeystoreDialog);
    }

    private static int keystorePageCount(int total) {
        return Math.max(1, total / KEYSTORE_PAGE_SIZE
                + (total % KEYSTORE_PAGE_SIZE == 0 ? 0 : 1));
    }

    private void populateSavedKeystores() {
        if (savedKeystoreDialog == null || dialogKeystoreList == null) return;
        List<File> list = KeystoreStore.listSaved(this);
        int total = list.size();
        int pages = keystorePageCount(total);
        keystorePage = Math.max(0, Math.min(keystorePage, pages - 1));
        int start = keystorePage * KEYSTORE_PAGE_SIZE;
        int end = Math.min(start + KEYSTORE_PAGE_SIZE, total);
        dialogKeystoreList.removeAllViews();
        savedKeystoreDialog.setTitle((choosingProtectionOwner ? "Pilih Key PEMILIK (" : choosingRotationKeystore ? "Pilih Key BARU (" : "Keystore Tersimpan (")
                + total + ")");

        if (total == 0) {
            TextView empty = new TextView(this);
            empty.setText("Belum ada keystore tersimpan");
            empty.setTextColor(0xFFAAB2BD);
            empty.setTextSize(14);
            empty.setPadding((int) dp(8), (int) dp(24), (int) dp(8), (int) dp(24));
            dialogKeystoreList.addView(empty);
        } else {
            for (int index = start; index < end; index++) {
                dialogKeystoreList.addView(makeKeystoreItem(list.get(index)));
            }
        }

        dialogPagination.setVisibility(total > KEYSTORE_PAGE_SIZE ? View.VISIBLE : View.GONE);
        dialogPrevButton.setEnabled(keystorePage > 0);
        dialogNextButton.setEnabled(keystorePage + 1 < pages);
        dialogPageLabel.setText((keystorePage + 1) + " / " + pages + "\n"
                + (total == 0 ? 0 : start + 1) + "–" + end + " dari " + total);
        dialogKeystoreScroll.scrollTo(0, 0);
        fadeMenuContent(dialogKeystoreList, 160);
        updateSavedButton();
    }

    private View makeKeystoreItem(final File f) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        int p = (int) dp(10);
        row.setPadding(p, p, p, p);
        row.setMinimumHeight((int) dp(64));

        GradientDrawable bg = new GradientDrawable();
        File selected = choosingProtectionOwner ? protectionOwnerFile
                : choosingRotationKeystore ? rotationKeystoreFile : keystoreFile;
        bg.setColor(selected != null && selected.equals(f) ? 0xFF2A3340 : 0xFF232934);
        bg.setCornerRadius(dp(8));
        row.setBackground(bg);

        LinearLayout.LayoutParams rowLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        rowLp.bottomMargin = (int) dp(6);
        row.setLayoutParams(rowLp);
        row.setClickable(true);
        row.setFocusable(true);

        LinearLayout info = new LinearLayout(this);
        info.setOrientation(LinearLayout.VERTICAL);
        info.setLayoutParams(new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        TextView name = new TextView(this);
        name.setText(f.getName());
        name.setTextColor(0xFFFFFFFF);
        name.setTextSize(14);
        name.setSingleLine(true);
        name.setEllipsize(TextUtils.TruncateAt.MIDDLE);

        TextView meta = new TextView(this);
        meta.setText(formatSize(f.length()) + " · " + formatDate(f.lastModified()));
        meta.setTextColor(0xFFAAB2BD);
        meta.setTextSize(11);

        info.addView(name);
        info.addView(meta);
        row.addView(info);

        MaterialButton del = new MaterialButton(this);
        del.setText("");
        del.setIconResource(R.drawable.ic_delete);
        del.setIconTint(android.content.res.ColorStateList.valueOf(0xFFFFB4AB));
        del.setIconSize((int) dp(22));
        del.setIconPadding(0);
        del.setIconGravity(MaterialButton.ICON_GRAVITY_TEXT_START);
        del.setBackgroundTintList(android.content.res.ColorStateList.valueOf(0x00000000));
        del.setStrokeWidth(0);
        del.setInsetTop(0);
        del.setInsetBottom(0);
        del.setMinWidth((int) dp(48));
        del.setMinimumWidth((int) dp(48));
        del.setMinimumHeight((int) dp(48));
        del.setPadding((int) dp(12), (int) dp(12), (int) dp(12), (int) dp(12));
        del.setClickable(true);
        del.setFocusable(true);
        row.addView(del, new LinearLayout.LayoutParams((int) dp(48), (int) dp(48)));
        Motion.pressFeedback(del);

        Motion.pressFeedback(row);
        row.setOnClickListener(v -> {
            if (isSigning) return;
            if (!f.isFile()) {
                toast("File keystore tidak ditemukan");
                populateSavedKeystores();
                return;
            }
            if (choosingProtectionOwner) selectProtectionOwner(f);
            else if (choosingRotationKeystore) selectRotationKeystore(f);
            else selectKeystore(f);
            if (savedKeystoreDialog != null) savedKeystoreDialog.dismiss();
        });

        del.setContentDescription("Hapus keystore " + f.getName());
        del.setOnClickListener(v -> {
            if (isSigning) return;
            if (deleteKeystoreDialog != null && deleteKeystoreDialog.isShowing()) return;
            deleteKeystoreDialog = new MaterialAlertDialogBuilder(this)
                .setTitle("Hapus keystore?")
                .setMessage(f.getName())
                .setPositiveButton("Hapus", (d, w) -> {
                    if (isSigning) return;
                    KeystoreStore.delete(f);
                    if (f.exists()) {
                        toast("Gagal menghapus keystore");
                        return;
                    }
                    if (keystoreFile != null && keystoreFile.equals(f)) {
                        keystoreFile = null;
                        tvKeystorePath.setText("(belum dipilih)");
                    }
                    if (protectionOwnerFile != null && protectionOwnerFile.equals(f)) {
                        protectionOwnerFile = null;
                        tvProtectionOwner.setText("Key pemilik: belum dipilih");
                    }
                    if (rotationKeystoreFile != null && rotationKeystoreFile.equals(f)) {
                        rotationKeystoreFile = null;
                        tvRotationKeystore.setText("Key baru: belum dipilih");
                    }
                    populateSavedKeystores();
                    updateSavedButton();
                })
                .setNegativeButton("Batal", null)
                .create();
            deleteKeystoreDialog.setOnDismissListener(dialog -> deleteKeystoreDialog = null);
            showDialogWithFade(deleteKeystoreDialog);
        });

        return row;
    }

    private void selectKeystore(File f) {
        keystoreFile = f;
        tvKeystorePath.setText(f.getName() + "  (" + formatSize(f.length()) + ")");
        Motion.reveal(tvKeystorePath);
        toast("Keystore dipilih: " + f.getName());
    }

    private void updateSavedButton() {
        int count = KeystoreStore.listSaved(this).size();
        btnShowSavedKeystores.setText("Keystore Tersimpan (" + count + ")");
    }

    private void setSigning(boolean signing) {
        isSigning = signing;
        for (View control : new View[]{btnPickApk, btnPickKeystore,
                btnShowSavedKeystores, btnSign, etAlias, etPassword,
                cbV1, cbV2, cbV3, cbV31, cbV4, cbAntiResign,
                btnPickRotationKeystore, btnSavedRotationKeystore,
                etRotationAlias, etRotationPassword, etRotationKeyPassword, etOldKeyPassword,
                btnVerifyApk, cbUpdateProtection, btnPickProtectionOwner, btnSavedProtectionOwner,
                etProtectionOwnerAlias, etProtectionOwnerPassword, etProtectionOwnerKeyPassword}) {
            control.setEnabled(!signing);
        }
        btnSign.setText(signing ? (isVerifying ? "MEMERIKSA SIGNATURE…"
                : "SEDANG MENANDATANGANI…") : "SIGN APK");
        btnSign.animate().scaleX(1f).scaleY(1f).setStartDelay(0)
                .alpha(signing ? 0.70f : 1f).setDuration(Motion.enabled() ? 180 : 0)
                .setInterpolator(Motion.STANDARD).start();
    }

    private void validationError(View target, String message) {
        Motion.shake(target);
        target.announceForAccessibility(message);
        toast(message);
    }

    private String resolveApkName(Uri uri) {
        String name = null;
        try (Cursor cursor = getContentResolver().query(uri,
                new String[]{OpenableColumns.DISPLAY_NAME}, null, null, null)) {
            if (cursor != null && cursor.moveToFirst()) {
                int column = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME);
                if (column >= 0 && !cursor.isNull(column)) name = cursor.getString(column);
            }
        } catch (RuntimeException e) {
        }
        if (name == null || name.isEmpty()) name = "input.apk";
        return FileHelper.sanitizeName(name);
    }

    private boolean ensureStorageAccess() {
        if (Environment.isExternalStorageManager()) return true;
        if (storagePermissionInFlight) return false;
        AlertDialog permissionDialog = new MaterialAlertDialogBuilder(this)
                .setTitle("Izin penyimpanan hasil APK")
                .setMessage("Untuk menyimpan APK ke penyimpanan internal/" + OUTPUT_FOLDER
                        + ", aktifkan Izinkan akses untuk mengelola semua file di halaman berikutnya."
                        + "\n\nSetelah aktif, kembali ke aplikasi untuk melanjutkan signing.")
                .setPositiveButton("Buka pengaturan", (dialog, which) -> openStorageSettings())
                .setNegativeButton("Batal", null)
                .create();
        showDialogWithFade(permissionDialog);
        return false;
    }

    private void openStorageSettings() {
        openStorageSettings(true);
    }

    private void openStorageSettings(boolean resumeSigning) {
        if (storagePermissionInFlight) return;
        pendingSignAfterPermission = resumeSigning;
        storagePermissionInFlight = true;
        try {
            Intent intent = new Intent(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION,
                    Uri.parse("package:" + getPackageName()));
            storageAccess.launch(intent);
        } catch (ActivityNotFoundException | SecurityException e) {
            try {
                storageAccess.launch(new Intent(Settings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION));
            } catch (ActivityNotFoundException | SecurityException fallbackError) {
                pendingSignAfterPermission = false;
                storagePermissionInFlight = false;
                toast("Buka Setelan > Akses aplikasi khusus > Akses semua file, lalu izinkan aplikasi ini.");
            }
        }
    }

    private File createOutputApk(String inputName, boolean v4) throws IOException {
        if (!Environment.isExternalStorageManager()) {
            throw new IOException("Izin akses semua file belum aktif atau sudah dicabut.");
        }
        if (!Environment.MEDIA_MOUNTED.equals(Environment.getExternalStorageState())) {
            throw new IOException("Penyimpanan internal tidak tersedia untuk ditulis.");
        }
        File directory = new File(Environment.getExternalStorageDirectory(), OUTPUT_FOLDER);
        if (v4) directory = new File(directory, "V4_Signed");
        if (!directory.isDirectory() && !directory.mkdirs() && !directory.isDirectory()) {
            throw new IOException("Tidak bisa membuat folder: " + directory.getAbsolutePath());
        }
        String base = FileHelper.stripApkExt(FileHelper.sanitizeName(inputName));
        if (base.isEmpty() || base.equals(".") || base.equals("..")) base = "output";
        if (base.length() > 160) base = base.substring(0, 160);
        for (int i = 0; i < 10000; i++) {
            String suffix = i == 0 ? "" : "_" + i;
            File candidate = new File(directory, base + "_signed" + suffix + ".apk");

            if (candidate.createNewFile()) return candidate;
        }
        throw new IOException("Terlalu banyak file dengan nama yang sama di folder output.");
    }

    private void removeFailedOutput(File apk) {
        if (apk == null) return;
        FileHelper.deleteQuiet(new File(apk.getAbsolutePath() + ".idsig"));
        FileHelper.deleteQuiet(apk);
    }

    private void restoreSelections(Bundle state) {
        if (state == null) return;
        startupStorageChecked = state.getBoolean("startupStorageChecked", false);
        pendingSignAfterPermission = state.getBoolean("pendingStorageSign", false);
        storagePermissionInFlight = state.getBoolean("storageSettingsOpen", false);
        String uriString = state.getString("selectedApkUri");
        if (uriString != null) {
            apkUri = Uri.parse(uriString);
            apkName = state.getString("selectedApkName", "input.apk");
            tvApkPath.setText(apkName);
        }
        String verifyUri = state.getString("verifyApkUri");
        if (verifyUri != null) {
            lastVerifyUri = Uri.parse(verifyUri);
            lastVerifyName = state.getString("verifyApkName", "input.apk");
        }
        String newKeyName = state.getString("rotationKeystoreName");
        if (newKeyName != null && newKeyName.equals(new File(newKeyName).getName())
                && !newKeyName.equals(".") && !newKeyName.equals("..")) {
            File file = new File(KeystoreStore.getDir(this), newKeyName);
            if (file.isFile()) selectRotationKeystore(file);
        }
        etRotationAlias.setText(state.getString("rotationAlias", ""));
        String keyName = state.getString("selectedKeystoreName");
        if (keyName != null && keyName.equals(new File(keyName).getName())
                && !keyName.equals(".") && !keyName.equals("..")) {
            File saved = new File(KeystoreStore.getDir(this), keyName);
            if (saved.isFile()) {
                keystoreFile = saved;
                tvKeystorePath.setText(saved.getName() + "  (" + formatSize(saved.length()) + ")");
            }
        }
    }

    @Override
    protected void onSaveInstanceState(Bundle state) {
        if (apkUri != null) state.putString("selectedApkUri", apkUri.toString());
        state.putString("selectedApkName", apkName);
        if (keystoreFile != null) state.putString("selectedKeystoreName", keystoreFile.getName());
        if (lastVerifyUri != null) {
            state.putString("verifyApkUri", lastVerifyUri.toString());
            state.putString("verifyApkName", lastVerifyName);
        }
        if (rotationKeystoreFile != null) {
            state.putString("rotationKeystoreName", rotationKeystoreFile.getName());
        }
        state.putString("rotationAlias", etRotationAlias.getText().toString());
        state.putBoolean("startupStorageChecked", startupStorageChecked);
        state.putBoolean("pendingStorageSign", pendingSignAfterPermission);
        state.putBoolean("storageSettingsOpen", storagePermissionInFlight);
        state.putBoolean("antiResignEnabled", cbAntiResign.isChecked() && antiResignNoticeAccepted);
        state.putBoolean("updateProtection", cbUpdateProtection.isChecked());
        state.putString("protectionOwnerAlias", etProtectionOwnerAlias.getText().toString());
        if (protectionOwnerFile != null) state.putString("protectionOwnerName", protectionOwnerFile.getName());
        super.onSaveInstanceState(state);
    }

    private void startSigning() {
        if (isSigning) return;
        if (apkUri == null) { validationError(btnPickApk, "Pilih APK dulu"); return; }
        if (keystoreFile == null || !keystoreFile.exists()) {
            validationError(btnPickKeystore, "Pilih keystore dulu"); return;
        }

        String alias = etAlias.getText().toString().trim();
        String pw = etPassword.getText().toString();
        if (alias.isEmpty() || pw.isEmpty()) {
            EditText field = alias.isEmpty() ? etAlias : etPassword;
            field.requestFocus();
            validationError(field, "Isi alias & password");
            return;
        }

        final boolean v1 = cbV1.isChecked(), v2 = cbV2.isChecked(), v3 = cbV3.isChecked(),
                v31 = cbV31.isChecked(), v4 = cbV4.isChecked();
        if (!v1 && !v2 && !v3 && !v31 && !v4) {
            validationError(cbV1, "Pilih minimal satu skema"); return;
        }

        if (v31) {
            if (rotationKeystoreFile == null || !rotationKeystoreFile.isFile()) {
                validationError(btnPickRotationKeystore, "Pilih keystore BARU untuk rotasi V3.1");
                return;
            }
            if (etRotationAlias.getText().toString().trim().isEmpty()
                    || etRotationPassword.getText().toString().isEmpty()) {
                validationError(etRotationAlias, "Isi alias dan password keystore BARU");
                return;
            }
        }
        if (v4 && !v2 && !v3 && !v31) {
            validationError(cbV2, "V4 membutuhkan V2 atau V3");
            return;
        }
        final boolean updateProtection = cbAntiResign.isChecked() && cbUpdateProtection.isChecked();
        if (updateProtection && (protectionOwnerFile == null || !protectionOwnerFile.isFile())) {
            validationError(btnPickProtectionOwner, "Pilih keystore PEMILIK untuk membuktikan kepemilikan APK");
            return;
        }
        if (updateProtection && (etProtectionOwnerAlias.getText().toString().trim().isEmpty()
                || etProtectionOwnerPassword.getText().toString().isEmpty())) {
            validationError(etProtectionOwnerAlias, "Isi alias dan password keystore PEMILIK");
            return;
        }
        if (cbAntiResign.isChecked() && !antiResignNoticeAccepted) {
            showProtectionNotice();
            return;
        }
        if (!ensureStorageAccess()) return;
        final boolean antiResign = cbAntiResign.isChecked();

        setSigning(true);
        stopResultMotion();
        resultPanel.setVisibility(View.VISIBLE);
        Motion.cancel(tvResult);
        tvResult.setAlpha(1f);
        tvResult.setTranslationY(0f);
        tvResult.setText("Memproses APK… Tunggu sampai selesai.");
        tvResult.setTextColor(0xFF8CE0FF);
        ivSuccess.reset();
        ivSuccess.setVisibility(View.GONE);
        progressBar.setVisibility(View.VISIBLE);

        View focus = getCurrentFocus();
        if (focus != null) {
            android.view.inputmethod.InputMethodManager keyboard =
                    (android.view.inputmethod.InputMethodManager)
                            getSystemService(INPUT_METHOD_SERVICE);
            if (keyboard != null) keyboard.hideSoftInputFromWindow(focus.getWindowToken(), 0);
            focus.clearFocus();
        }

        final File ksFile = keystoreFile;
        final Uri inputUri = apkUri;
        final String inputName = apkName;
        final File newKsFile = rotationKeystoreFile;
        final String newAlias = etRotationAlias.getText().toString().trim();
        final String newPassword = etRotationPassword.getText().toString();
        final String newKeyPassword = etRotationKeyPassword.getText().toString();
        final String oldKeyPassword = etOldKeyPassword.getText().toString();
        final File ownerFile = protectionOwnerFile;
        final String ownerAlias = etProtectionOwnerAlias.getText().toString().trim();
        final String ownerPassword = etProtectionOwnerPassword.getText().toString();
        final String ownerKeyPassword = etProtectionOwnerKeyPassword.getText().toString();

        bg.execute(() -> {
            File inApk = null;
            File outputApk = null;
            boolean signed = false;
            try {
                inApk = FileHelper.copyUriToCache(this, inputUri, "input");
                KeystoreHelper.Loaded loaded = KeystoreHelper.load(ksFile, alias, pw,
                        v31 && !oldKeyPassword.isEmpty() ? oldKeyPassword : pw);
                KeystoreHelper.Loaded next = null;
                if (v31) {
                    next = KeystoreHelper.load(newKsFile, newAlias, newPassword,
                            newKeyPassword.isEmpty() ? newPassword : newKeyPassword);
                }

                KeystoreHelper.Loaded owner = null;
                if (updateProtection) {
                    owner = KeystoreHelper.load(ownerFile, ownerAlias, ownerPassword,
                            ownerKeyPassword.isEmpty() ? ownerPassword : ownerKeyPassword);
                }

                outputApk = createOutputApk(inputName, v4);

                SigningConfig cfg = new SigningConfig.Builder()
                        .input(inApk)
                        .output(outputApk)
                        .rotationSigner(next)
                        .protectionOwner(owner)
                        .antiResign(antiResign ? loadGuardTemplate() : null)
                        .v1(v1).v2(v2).v3(v3).v31(v31).v4(v4)
                        .build();

                SignResult res = ApkSignerHelper.sign(cfg, loaded.privateKey,
                        loaded.certificate, loaded.chain);
                signed = res.success;
                if (!signed) removeFailedOutput(outputApk);

                runOnUiThread(() -> {
                    if (!isFinishing() && !isDestroyed()) onSignResult(res);
                });
            } catch (Throwable t) {
                runOnUiThread(() -> {
                    if (isFinishing() || isDestroyed()) return;
                    showFailure(t.getMessage() != null ? t.getMessage() : t.toString());
                });
            } finally {
                if (!signed) removeFailedOutput(outputApk);
                FileHelper.deleteQuiet(inApk);
            }
        });
    }

    private void onSignResult(SignResult res) {
        if (!res.success) {
            showFailure(res.errorMessage);
            return;
        }
        stopResultMotion();
        setSigning(false);
        progressBar.setVisibility(View.GONE);
        ivSuccess.reset();
        ivSuccess.setVisibility(View.VISIBLE);
        tvResult.setTextColor(0xFF69E0B5);
        tvResult.setText("✅ Sukses (" + res.durationMs + "ms)\n"
                + "Schemes: " + res.schemesUsed + "\n"
                + "APK: " + res.outputApk.getAbsolutePath()
                + (res.v4IdsigFile == null ? "" : "\nIDSIG: " + res.v4IdsigFile.getAbsolutePath()));
        presentResult(true);
        tvResult.announceForAccessibility("APK berhasil di-sign");
        toast("APK berhasil di-sign");
    }

    private void showFailure(String error) {
        stopResultMotion();
        setSigning(false);
        progressBar.setVisibility(View.GONE);
        ivSuccess.reset();
        ivSuccess.setVisibility(View.GONE);
        tvResult.setTextColor(0xFFFF939B);
        tvResult.setText("❌ Gagal:\n" + error);
        presentResult(false);
        tvResult.announceForAccessibility("Signing gagal");
        Motion.shake(btnSign);
        toast("Gagal: " + error);
    }

    @Override
    protected void onDestroy() {
        disposeKeyboardVisibility();
        menuFadeTargets.clear();
        resultPresentation++;
        cancelResultDismiss();
        if (antiResignDialog != null) antiResignDialog.dismiss();
        if (protectionAnimator != null) {
            protectionAnimator.cancel();
            protectionAnimator.removeAllUpdateListeners();
        }
        if (signatureReportDialog != null) signatureReportDialog.dismiss();
        if (deleteKeystoreDialog != null) deleteKeystoreDialog.dismiss();
        if (savedKeystoreDialog != null) savedKeystoreDialog.dismiss();
        if (container != null) {
            TransitionManager.endTransitions(container);
            Motion.cancelTree(container);
        }
        if (ivSuccess != null) ivSuccess.reset();

        bg.shutdown();
        super.onDestroy();
    }

    private void toast(String s) { Toast.makeText(this, s, Toast.LENGTH_SHORT).show(); }

    private float dp(float v) { return v * getResources().getDisplayMetrics().density; }

    private String formatSize(long bytes) {
        if (bytes < 1024) return bytes + " B";
        if (bytes < 1024 * 1024) return String.format(Locale.US, "%.1f KB", bytes / 1024.0);
        return String.format(Locale.US, "%.1f MB", bytes / (1024.0 * 1024));
    }

    private String formatDate(long ts) {
        return new SimpleDateFormat("dd/MM/yy HH:mm", Locale.US).format(new Date(ts));
    }
}
