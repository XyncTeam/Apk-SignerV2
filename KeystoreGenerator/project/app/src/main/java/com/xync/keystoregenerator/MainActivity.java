package com.xync.keystoregenerator;

import android.animation.ValueAnimator;
import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.content.pm.ActivityInfo;
import android.graphics.Color;
import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.Paint;
import android.graphics.PixelFormat;
import android.graphics.drawable.Drawable;
import android.widget.FrameLayout;
import android.graphics.drawable.LayerDrawable;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Bundle;
import android.os.Environment;
import android.provider.Settings;
import android.text.InputType;
import android.view.Gravity;
import android.view.animation.LinearInterpolator;
import android.view.View;
import android.view.WindowManager;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.Spinner;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.util.Arrays;
import java.util.Locale;

public class MainActivity extends Activity {
    private static final int STORAGE_REQUEST = 741;
    private Button generate;
    private Spinner format, bits, algorithm, signature;
    private boolean working;
    private boolean pendingSaveAfterPermission;
    private ValueAnimator progressAnimator;
    private View progressPanel;
    private final android.os.Handler uiHandler = new android.os.Handler(android.os.Looper.getMainLooper());
    private int dp(float n) { return (int)(n * getResources().getDisplayMetrics().density + 0.5f); }
    private int color(String s) { return Color.parseColor(s); }
    private GradientDrawable bg(String fill, String stroke, float radius) {
        GradientDrawable d = new GradientDrawable(); d.setColor(color(fill)); d.setCornerRadius(dp(radius));
        if (stroke != null) d.setStroke(dp(1), color(stroke)); return d;
    }
    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        if (state != null) pendingSaveAfterPermission = state.getBoolean("pendingSaveAfterPermission", false);
        if (getActionBar() != null) getActionBar().hide();
        getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);
        getWindow().setStatusBarColor(color("#0B1020")); getWindow().setNavigationBarColor(color("#0B1020"));
        setContentView(R.layout.activity_main);
        View root = findViewById(R.id.root);
        root.setOnApplyWindowInsetsListener((v, insets) -> {
            v.setPadding(insets.getSystemWindowInsetLeft(), insets.getSystemWindowInsetTop(),
                    insets.getSystemWindowInsetRight(), insets.getSystemWindowInsetBottom());
            return insets;
        });
        styleCard(R.id.cardKey, "#121B2E", "#26334B");
        styleCard(R.id.cardCert, "#121B2E", "#26334B");
        styleCard(R.id.cardNotice, "#2B2524", "#554534");
        findViewById(R.id.chip).setBackground(bg("#1C2243", "#333A69", 12));
        findViewById(R.id.iconKey).setBackground(bg("#292E5E", null, 13));
        findViewById(R.id.iconCert).setBackground(bg("#26365D", null, 13));
        findViewById(R.id.iconNotice).setBackground(bg("#4A3926", null, 11));
        findViewById(R.id.saveHint).setBackground(bg("#101B2D", "#253650", 13));
        progressPanel = findViewById(R.id.progressPanel);
        progressPanel.setBackground(bg("#171F3B", "#3D477D", 13));
        findViewById(R.id.status).setBackground(bg("#102F28", "#255B48", 13));
        int[] fields = {R.id.filename,R.id.alias,R.id.password,R.id.confirm,R.id.years,R.id.cn,R.id.ou,R.id.org,R.id.city,R.id.state,R.id.country};
        for (int id : fields) findViewById(id).setBackground(bg("#0D1526", "#303D57", 12));
        format = findViewById(R.id.format); bits = findViewById(R.id.bits);
        algorithm = findViewById(R.id.algorithm); signature = findViewById(R.id.signature);
        setupSpinner(format, new String[]{"JKS  ·  .jks", "PKCS12  ·  .p12", "PKCS12  ·  .pfx", "BKS  ·  .bks"});
        setupSpinner(algorithm, new String[]{"RSA", "EC", "DSA"});
        algorithm.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                updateAlgorithmOptions(position);
            }
            @Override public void onNothingSelected(AdapterView<?> parent) { }
        });
        updateAlgorithmOptions(0);
        generate = findViewById(R.id.generate);
        GradientDrawable gradient = new GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT,
                new int[]{color("#7967F8"),color("#515EF0")}); gradient.setCornerRadius(dp(15));
        generate.setBackground(gradient); generate.setElevation(dp(6));
        generate.setOnClickListener(v -> {
            v.animate().scaleX(0.97f).scaleY(0.97f).setDuration(90).withEndAction(() -> v.animate().scaleX(1f).scaleY(1f).setDuration(140).start()).start();
            if (!working && validate()) {
                String keyAlg = algorithm.getSelectedItem().toString();
                String strength = bits.getSelectedItem().toString();
                String sig = signature.getSelectedItem().toString();
                if ("DSA".equals(keyAlg) || "1024".equals(strength) || sig.startsWith("MD5") || sig.startsWith("SHA1")) {
                    new AlertDialog.Builder(this).setTitle("Pilihan legacy / lemah")
                            .setMessage("Pilihan ini bisa tidak aman atau tidak kompatibel buat signing APK modern. Buat rilis baru, pakai RSA 2048 atau lebih dan SHA256withRSA. Lanjut cuma kalau memang butuh kompatibilitas legacy.")
                            .setNegativeButton("Batal", null).setPositiveButton("Tetap lanjut", (dialog, which) -> chooseDestination()).show();
                } else chooseDestination();
            }
        });
        if (state == null) {
            View header = findViewById(R.id.header); View first = findViewById(R.id.cardKey);
            header.setAlpha(0f); header.setTranslationY(dp(18));
            header.animate().alpha(1f).translationY(0).setDuration(480).start();
            first.setAlpha(0f); first.setTranslationY(dp(24));
            first.animate().alpha(1f).translationY(0).setStartDelay(130).setDuration(500).start();
            if (!Environment.isExternalStorageManager()) root.post(() -> openStorageSettings(false));
        }
    }
    private void updateAlgorithmOptions(int position) {
        if (position == 1) {
            setupSpinner(bits, new String[]{"secp256r1", "secp384r1", "secp521r1", "prime256v1"});
            setupSpinner(signature, new String[]{"SHA256withECDSA", "SHA384withECDSA", "SHA512withECDSA"});
        } else if (position == 2) {
            setupSpinner(bits, new String[]{"2048", "1024"});
            setupSpinner(signature, new String[]{"SHA256withDSA", "SHA224withDSA"});
        } else {
            setupSpinner(bits, new String[]{"2048", "1024", "4096", "8192", "3072"});
            setupSpinner(signature, new String[]{"SHA256withRSA", "SHA512withRSA", "SHA384withRSA", "SHA224withRSA", "SHA1withRSA", "MD5withRSA"});
        }
    }
    private void styleCard(int id, String fill, String stroke) { findViewById(id).setBackground(bg(fill, stroke, 20)); }
    private void setupSpinner(Spinner spinner, String[] options) {
        LayerDrawable background = new LayerDrawable(new Drawable[]{bg("#0D1526", "#303D57", 12), new ChevronDrawable()});
        background.setLayerSize(1, dp(18), dp(18));
        background.setLayerGravity(1, Gravity.RIGHT | Gravity.CENTER_VERTICAL);
        background.setLayerInsetRight(1, dp(15));
        spinner.setBackground(background);
        ArrayAdapter<String> adapter = new ArrayAdapter<String>(this, android.R.layout.simple_spinner_item, options) {
            @Override public View getView(int position, View convert, android.view.ViewGroup parent) {
                TextView v = (TextView) super.getView(position, convert, parent);
                v.setTextColor(Color.WHITE); v.setTextSize(14); v.setGravity(Gravity.CENTER_VERTICAL); return v;
            }
            @Override public View getDropDownView(int position, View convert, android.view.ViewGroup parent) {
                TextView v = (TextView) super.getDropDownView(position, convert, parent);
                v.setTextColor(Color.WHITE); v.setTextSize(14); v.setPadding(dp(16),dp(14),dp(16),dp(14));
                v.setBackgroundColor(color("#1B2740")); return v;
            }
        };
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item); spinner.setAdapter(adapter);
    }
    private static class ChevronDrawable extends Drawable {
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        ChevronDrawable() {
            paint.setColor(Color.rgb(147, 162, 192));
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeCap(Paint.Cap.ROUND);
            paint.setStrokeJoin(Paint.Join.ROUND);
            paint.setStrokeWidth(2.5f);
        }
        @Override public void draw(Canvas canvas) {
            float x = getBounds().centerX(), y = getBounds().centerY();
            float span = getBounds().width() * 0.23f;
            android.graphics.Path path = new android.graphics.Path();
            path.moveTo(x - span, y - span * 0.45f);
            path.lineTo(x, y + span * 0.45f);
            path.lineTo(x + span, y - span * 0.45f);
            canvas.drawPath(path, paint);
        }
        @Override public void setAlpha(int alpha) { paint.setAlpha(alpha); }
        @Override public void setColorFilter(ColorFilter filter) { paint.setColorFilter(filter); }
        @Override public int getOpacity() { return PixelFormat.TRANSLUCENT; }
    }
    private String text(int id) { return ((EditText)findViewById(id)).getText().toString().trim(); }
    private String textOr(int id, String fallback) { String value = text(id); return value.isEmpty() ? fallback : value; }
    private String raw(int id) { return ((EditText)findViewById(id)).getText().toString(); }
    private boolean error(int id, String message) { EditText field = findViewById(id); field.setError(message); field.requestFocus(); return false; }
    private boolean validate() {
        if (!text(R.id.filename).matches("[A-Za-z0-9][A-Za-z0-9._-]{0,79}")) return error(R.id.filename,"Pakai huruf, angka, titik, strip, atau underscore.");
        if (!text(R.id.alias).matches("[A-Za-z0-9][A-Za-z0-9._-]{0,63}")) return error(R.id.alias,"Pakai huruf, angka, titik, strip, atau underscore.");
        String pass = raw(R.id.password);
        if (pass.length() < 6 || !pass.matches("[\\x20-\\x7E]+")) return error(R.id.password,"Minimal 6 karakter ASCII (huruf, angka, simbol).");
        if (!pass.equals(raw(R.id.confirm))) return error(R.id.confirm,"Password belum sama.");
        int years;
        try { years = Integer.parseInt(text(R.id.years)); } catch (Exception e) { return error(R.id.years,"Isi angka 1 sampai 100."); }
        if (years < 1 || years > 100) return error(R.id.years,"Isi angka 1 sampai 100.");
        String country = text(R.id.country);
        if (!country.isEmpty() && !country.matches("[A-Za-z]{2}")) return error(R.id.country,"Pakai 2 huruf, misalnya ID.");
        return true;
    }
    @Override protected void onSaveInstanceState(Bundle outState) {
        outState.putBoolean("pendingSaveAfterPermission", pendingSaveAfterPermission);
        super.onSaveInstanceState(outState);
    }
    private void chooseDestination() {
        if (!Environment.isExternalStorageManager()) {
            openStorageSettings(true);
            return;
        }
        createKeystore();
    }
    private void openStorageSettings(boolean saveAfterPermission) {
        pendingSaveAfterPermission = saveAfterPermission;
        try {
            Intent intent = new Intent(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION);
            intent.setData(Uri.parse("package:" + getPackageName()));
            startActivityForResult(intent, STORAGE_REQUEST);
        } catch (Exception first) {
            try {
                startActivityForResult(new Intent(Settings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION), STORAGE_REQUEST);
            } catch (Exception second) {
                pendingSaveAfterPermission = false;
                Toast.makeText(this, "Gagal membuka pengaturan izin penyimpanan.", Toast.LENGTH_LONG).show();
            }
        }
    }
    @Override protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode != STORAGE_REQUEST) return;
        boolean shouldSave = pendingSaveAfterPermission;
        pendingSaveAfterPermission = false;
        if (!Environment.isExternalStorageManager()) {
            Toast.makeText(this, "Gagal: izin akses semua file belum diberikan.", Toast.LENGTH_LONG).show();
        } else if (shouldSave && !working && validate()) {
            createKeystore();
        }
    }
    private void setInputsEnabled(boolean enabled) {
        int[] fields = {R.id.filename, R.id.alias, R.id.password, R.id.confirm, R.id.years,
                R.id.cn, R.id.ou, R.id.org, R.id.city, R.id.state, R.id.country,
                R.id.format, R.id.algorithm, R.id.bits, R.id.signature, R.id.generate};
        for (int id : fields) findViewById(id).setEnabled(enabled);
    }
    private void resetInputs() {
        ((EditText)findViewById(R.id.filename)).setText("release-key");
        ((EditText)findViewById(R.id.alias)).setText("release");
        ((EditText)findViewById(R.id.years)).setText("100");
        int[] fields = {R.id.password, R.id.confirm, R.id.cn, R.id.ou, R.id.org, R.id.city, R.id.state, R.id.country};
        for (int id : fields) {
            EditText field = findViewById(id);
            field.setText("");
            field.setError(null);
        }
        format.setSelection(0);
        algorithm.setSelection(0);
        updateAlgorithmOptions(0);
        bits.setSelection(0);
        signature.setSelection(0);
        findViewById(R.id.content).clearFocus();
    }
    private void startProgress() {
        FrameLayout holder = findViewById(R.id.progressIcon);
        holder.removeAllViews();
        RingView ring = new RingView();
        holder.addView(ring, new FrameLayout.LayoutParams(-1, -1));
        progressPanel.setVisibility(View.VISIBLE);
        progressPanel.setAlpha(0f);
        progressPanel.setTranslationY(dp(8));
        progressPanel.animate().alpha(1f).translationY(0f).setDuration(220).start();
        progressAnimator = ValueAnimator.ofFloat(0f, 360f);
        progressAnimator.setDuration(900);
        progressAnimator.setInterpolator(new LinearInterpolator());
        progressAnimator.setRepeatCount(ValueAnimator.INFINITE);
        progressAnimator.addUpdateListener(animation -> {
            ring.angle = (Float) animation.getAnimatedValue();
            ring.invalidate();
        });
        progressAnimator.start();
        ScrollView scroll = findViewById(R.id.scroll);
        scroll.post(() -> scroll.smoothScrollTo(0, progressPanel.getBottom()));
    }
    private void stopProgress() {
        if (progressAnimator != null) {
            progressAnimator.cancel();
            progressAnimator = null;
        }
        progressPanel.animate().cancel();
        progressPanel.setVisibility(View.GONE);
    }
    private class RingView extends View {
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        float angle;
        RingView() { super(MainActivity.this); }
        @Override protected void onDraw(Canvas canvas) {
            super.onDraw(canvas);
            float stroke = dp(3);
            float pad = stroke / 2f + dp(1);
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(stroke);
            paint.setStrokeCap(Paint.Cap.ROUND);
            paint.setColor(color("#3B4474"));
            canvas.drawCircle(getWidth() / 2f, getHeight() / 2f, getWidth() / 2f - pad, paint);
            paint.setColor(color("#B6C0FF"));
            canvas.drawArc(pad, pad, getWidth() - pad, getHeight() - pad, angle, 105f, false, paint);
        }
    }
    @Override protected void onDestroy() {
        uiHandler.removeCallbacksAndMessages(null);
        if (progressAnimator != null) progressAnimator.cancel();
        super.onDestroy();
    }
    private void createKeystore() {
        int selection = format.getSelectedItemPosition();
        final String ext = selection == 0 ? ".jks" : selection == 1 ? ".p12" : selection == 2 ? ".pfx" : ".bks";
        String name = text(R.id.filename);
        String lower = name.toLowerCase(Locale.US);
        if (lower.endsWith(".jks") || lower.endsWith(".p12") || lower.endsWith(".pfx") || lower.endsWith(".bks")) name = name.substring(0, name.lastIndexOf('.'));
        final String fileBase = name;
        final String type = selection == 0 ? "JKS" : selection == 3 ? "BKS" : "PKCS12";
        final String keyAlg = algorithm.getSelectedItem().toString();
        final String keySize = bits.getSelectedItem().toString();
        final String sigAlg = signature.getSelectedItem().toString();
        final int years = Integer.parseInt(text(R.id.years));
        final String alias = text(R.id.alias);
        final String cn = textOr(R.id.cn, "Unknown"), ou = textOr(R.id.ou, "Unknown"), org = textOr(R.id.org, "Unknown"), city = textOr(R.id.city, "Unknown"), state = textOr(R.id.state, "Unknown"), country = text(R.id.country).isEmpty() ? "Unknown" : text(R.id.country).toUpperCase(Locale.US);
        final char[] pass = raw(R.id.password).toCharArray();
        final TextView status = findViewById(R.id.status);
        status.setVisibility(View.GONE);
        working = true;
        setInputsEnabled(false);
        generate.setText("SEDANG MEMBUAT KEY…");
        startProgress();
        setRequestedOrientation(ActivityInfo.SCREEN_ORIENTATION_LOCKED);
        new Thread(() -> {
            String failure = null;
            String savedPath = null;
            byte[] bytes = null;
            File destination = null;
            boolean completed = false;
            try {
                File dir = new File(Environment.getExternalStorageDirectory(), "Xync KeyGen");
                if ((!dir.exists() && !dir.mkdirs()) || !dir.isDirectory()) throw new IOException("Folder Xync KeyGen tidak bisa dibuat.");
                bytes = KeystoreEngine.generate(type, alias, pass, keyAlg, keySize, sigAlg, years, cn, ou, org, city, state, country);
                for (int i = 0; i < 10000; i++) {
                    File candidate = new File(dir, fileBase + (i == 0 ? "" : "_" + i) + ext);
                    if (candidate.createNewFile()) { destination = candidate; break; }
                }
                if (destination == null) throw new IOException("Nama file tidak tersedia.");
                try (FileOutputStream output = new FileOutputStream(destination)) {
                    output.write(bytes);
                    output.flush();
                    output.getFD().sync();
                }
                savedPath = destination.getAbsolutePath();
                completed = true;
            } catch (Exception e) {
                failure = e.getMessage() == null ? e.getClass().getSimpleName() : e.getMessage();
            } finally {
                if (!completed && destination != null) destination.delete();
                Arrays.fill(pass, '\0');
                if (bytes != null) Arrays.fill(bytes, (byte) 0);
            }
            final String result = failure;
            final String path = savedPath;
            runOnUiThread(() -> {
                if (isFinishing() || isDestroyed()) return;
                stopProgress();
                generate.setText("BUAT KEYSTORE   →");
                if (result == null) {
                    status.setText("✓  Keystore berhasil disimpan\n" + path);
                    status.setVisibility(View.VISIBLE);
                    status.setAlpha(0f);
                    status.setTranslationY(dp(8));
                    status.animate().alpha(1f).translationY(0).setDuration(250).start();
                    ScrollView scroll = findViewById(R.id.scroll);
                    scroll.post(() -> scroll.smoothScrollTo(0, status.getBottom()));
                    uiHandler.postDelayed(() -> {
                        status.animate().alpha(0f).setDuration(250).withEndAction(() -> status.setVisibility(View.GONE)).start();
                    }, 2750);
                    uiHandler.postDelayed(() -> {
                        resetInputs();
                        working = false;
                        setInputsEnabled(true);
                        setRequestedOrientation(ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED);
                    }, 4000);
                } else {
                    working = false;
                    setInputsEnabled(true);
                    setRequestedOrientation(ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED);
                    Toast.makeText(this, "Gagal membuat keystore: " + result, Toast.LENGTH_LONG).show();
                }
            });
        }).start();
    }
}
