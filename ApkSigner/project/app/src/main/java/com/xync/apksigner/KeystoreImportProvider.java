package com.xync.apksigner;

import android.content.ContentProvider;
import android.content.ContentValues;
import android.content.Context;
import android.content.pm.PackageManager;
import android.database.Cursor;
import android.net.Uri;
import android.os.Binder;
import android.os.Bundle;
import android.os.Process;
import com.xync.apksigner.helper.KeystoreStore;
import java.io.File;
import java.util.Arrays;

public final class KeystoreImportProvider extends ContentProvider {
    private static final String PERMISSION = "com.xync.apksigner.permission.IMPORT_KEYSTORE";
    private static final String KEYGEN = "com.xync.keystoregenerator";
    private static final int MAX_BYTES = 256 * 1024;

    @Override public boolean onCreate() { return true; }

    @Override public Bundle call(String method, String arg, Bundle extras) {
        Context context = getContext();
        if (context == null) throw new SecurityException("Context tidak tersedia");
        context.enforceCallingPermission(PERMISSION, "Izin impor keystore dibutuhkan");
        int uid = Binder.getCallingUid();
        PackageManager pm = context.getPackageManager();
        if (pm.checkSignatures(uid, Process.myUid()) != PackageManager.SIGNATURE_MATCH) {
            throw new SecurityException("Signature aplikasi berbeda");
        }
        String[] packages = pm.getPackagesForUid(uid);
        boolean allowed = false;
        if (packages != null) for (String name : packages) if (KEYGEN.equals(name)) allowed = true;
        if (!allowed) throw new SecurityException("Hanya Xync KeyGen yang diizinkan");
        if (!"import_keystore".equals(method)) throw new IllegalArgumentException("Metode tidak dikenal");
        Bundle result = new Bundle();
        byte[] bytes = extras == null ? null : extras.getByteArray("bytes");
        try {
            if (bytes == null || bytes.length == 0 || bytes.length > MAX_BYTES) throw new IllegalArgumentException("Ukuran keystore tidak valid");
            String name = extras.getString("name");
            File saved = KeystoreStore.saveBytes(context, bytes, name);
            result.putBoolean("ok", true);
            result.putString("name", saved.getName());
        } catch (Exception e) {
            result.putBoolean("ok", false);
            result.putString("error", e.getMessage() == null ? "Impor gagal" : e.getMessage());
        } finally {
            if (bytes != null) Arrays.fill(bytes, (byte) 0);
        }
        return result;
    }
    @Override public String getType(Uri uri) { return null; }
    @Override public Cursor query(Uri uri, String[] projection, String selection, String[] args, String order) { return null; }
    @Override public Uri insert(Uri uri, ContentValues values) { throw new SecurityException("Tidak didukung"); }
    @Override public int delete(Uri uri, String selection, String[] args) { throw new SecurityException("Tidak didukung"); }
    @Override public int update(Uri uri, ContentValues values, String selection, String[] args) { throw new SecurityException("Tidak didukung"); }
}
