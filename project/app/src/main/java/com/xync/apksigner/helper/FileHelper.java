package com.xync.apksigner.helper;

import android.content.Context;
import android.net.Uri;

import com.xync.apksigner.DebugApp;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;

public final class FileHelper {

    private FileHelper() {}

    public static File copyUriToCache(Context ctx, Uri uri, String prefix) throws IOException {
        String name = prefix + "_" + System.currentTimeMillis();
        String guessed = guessExtension(ctx, uri);
        if (guessed != null) name = name + guessed;
        File out = new File(ctx.getCacheDir(), name);
        try (InputStream in = ctx.getContentResolver().openInputStream(uri);
             OutputStream os = new FileOutputStream(out)) {
            if (in == null) throw new IOException("ContentResolver stream null");
            copy(in, os);
        }
        DebugApp.i("copyUri -> " + out.getAbsolutePath() + " (" + out.length() + " bytes)");
        return out;
    }

    public static File ensureDir(File dir) {
        if (dir != null && !dir.exists()) dir.mkdirs();
        return dir;
    }

    public static String sanitizeName(String raw) {
        if (raw == null || raw.isEmpty()) return "output";
        int slash = raw.lastIndexOf('/');
        String base = slash >= 0 ? raw.substring(slash + 1) : raw;
        return base.replaceAll("[^A-Za-z0-9._-]", "_");
    }

    public static String stripApkExt(String name) {
        if (name == null) return "output";
        return name.replaceAll("(?i)\\.apk$", "");
    }

    public static long copy(InputStream in, OutputStream out) throws IOException {
        byte[] buf = new byte[16 * 1024];
        long total = 0;
        int n;
        while ((n = in.read(buf)) > 0) {
            out.write(buf, 0, n);
            total += n;
        }
        out.flush();
        return total;
    }

    public static boolean deleteQuiet(File f) {
        return f != null && f.exists() && f.delete();
    }

    private static String guessExtension(Context ctx, Uri uri) {
        String mime = ctx.getContentResolver().getType(uri);
        if (mime == null) return null;
        switch (mime) {
            case "application/vnd.android.package-archive": return ".apk";
            case "application/x-java-keystore": return ".jks";
            case "application/x-pkcs12": return ".p12";
            case "application/octet-stream": return null;
            default: return null;
        }
    }
}
