package com.xync.apksigner.helper;

import android.content.Context;
import android.database.Cursor;
import android.net.Uri;
import android.provider.OpenableColumns;


import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;

public final class KeystoreStore {

    private static final String DIR_NAME = "keystore";

    private KeystoreStore() {}

    public static File getDir(Context ctx) {
        File base = ctx.getExternalFilesDir(null);
        if (base == null) base = ctx.getFilesDir();
        File dir = new File(base, DIR_NAME);
        if (!dir.isDirectory() && !dir.mkdirs() && !dir.isDirectory()) {
            throw new IllegalStateException("Tidak bisa membuat folder keystore");
        }
        return dir;
    }

    public static synchronized File save(Context ctx, Uri uri, String displayName)
            throws IOException {
        if (uri == null) throw new IOException("File keystore belum dipilih");

        String originalName = resolveDisplayName(ctx, uri, displayName);
        if (!hasKeystoreExt(originalName)) {
            throw new IOException("File ditolak. Pilih keystore dengan ekstensi .jks atau .p12");
        }

        String clean = sanitize(originalName);
        if (!hasKeystoreExt(clean)) {
            throw new IOException("Nama file keystore tidak valid");
        }

        File dir = getDir(ctx);
        File target = uniqueTarget(dir, clean);

        File temp = File.createTempFile("import_", ".tmp", dir);
        boolean committed = false;
        try {
            try (InputStream in = ctx.getContentResolver().openInputStream(uri)) {
                if (in == null) throw new IOException("File keystore tidak bisa dibaca");
                try (FileOutputStream out = new FileOutputStream(temp)) {
                    byte[] buffer = new byte[16 * 1024];
                    int count;
                    while ((count = in.read(buffer)) != -1) {
                        if (count > 0) out.write(buffer, 0, count);
                    }
                }
            }
            if (temp.length() == 0L) {
                throw new IOException("File keystore kosong");
            }
            if (!temp.renameTo(target)) {
                throw new IOException("Gagal menyimpan file keystore");
            }
            committed = true;
            return target;
        } finally {
            if (!committed && temp.exists()) temp.delete();
        }
    }

    public static synchronized File saveBytes(Context ctx, byte[] bytes, String name) throws IOException {
        if (bytes == null || bytes.length == 0 || bytes.length > 256 * 1024) throw new IOException("Ukuran keystore tidak valid");
        if (name == null || !hasKeystoreExt(name)) throw new IOException("Hanya file .jks dan .p12 yang didukung");
        String clean = sanitize(name);
        if (!hasKeystoreExt(clean)) throw new IOException("Nama file tidak valid");
        File dir = getDir(ctx);
        File target = uniqueTarget(dir, clean);
        File temp = File.createTempFile("import_", ".tmp", dir);
        boolean committed = false;
        try {
            try (FileOutputStream out = new FileOutputStream(temp)) {
                out.write(bytes);
                out.flush();
                out.getFD().sync();
            }
            if (!temp.renameTo(target)) throw new IOException("Gagal menyimpan keystore");
            committed = true;
            return target;
        } finally {
            if (!committed && temp.exists()) temp.delete();
        }
    }

    public static List<File> listSaved(Context ctx) {
        File[] files = getDir(ctx).listFiles(
                file -> file.isFile() && hasKeystoreExt(file.getName()));
        List<File> out = new ArrayList<>();
        if (files != null) {
            Arrays.sort(files, (a, b) -> Long.compare(b.lastModified(), a.lastModified()));
            out.addAll(Arrays.asList(files));
        }
        return out;
    }

    public static void delete(File f) {
        if (f != null && f.exists()) {
            f.delete();
        }
    }

    private static String resolveDisplayName(Context ctx, Uri uri, String fallback)
            throws IOException {
        try (Cursor cursor = ctx.getContentResolver().query(
                uri, new String[]{OpenableColumns.DISPLAY_NAME}, null, null, null)) {
            if (cursor != null && cursor.moveToFirst()) {
                int index = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME);
                if (index >= 0 && !cursor.isNull(index)) {
                    String name = cursor.getString(index);
                    if (name != null && !name.isEmpty()) return name;
                }
            }
        } catch (RuntimeException e) {

        }
        if (fallback != null && !fallback.isEmpty()) return fallback;
        String segment = uri.getLastPathSegment();
        if (segment != null && !segment.isEmpty()) return segment;
        throw new IOException("Nama file tidak tersedia. Pilih file .jks atau .p12 dari penyimpanan");
    }

    private static File uniqueTarget(File dir, String name) {
        File target = new File(dir, name);
        int dot = name.lastIndexOf('.');
        String base = name.substring(0, dot);
        String ext = name.substring(dot);
        int suffix = 1;
        while (target.exists()) {
            target = new File(dir, base + "_" + suffix + ext);
            suffix++;
        }
        return target;
    }

    private static String sanitize(String raw) {
        int slash = Math.max(raw.lastIndexOf('/'), raw.lastIndexOf('\\'));
        String base = slash >= 0 ? raw.substring(slash + 1) : raw;
        return base.replaceAll("[^A-Za-z0-9._-]", "_");
    }

    private static boolean hasKeystoreExt(String name) {
        if (name == null) return false;
        int slash = Math.max(name.lastIndexOf('/'), name.lastIndexOf('\\'));
        String base = name.substring(slash + 1).toLowerCase(Locale.ROOT);
        return base.length() > 4 && (base.endsWith(".jks") || base.endsWith(".p12"));
    }
}
