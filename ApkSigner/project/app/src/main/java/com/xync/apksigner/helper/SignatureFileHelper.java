package com.xync.apksigner.helper;

import android.content.Context;
import android.database.Cursor;
import android.net.Uri;
import android.os.Environment;
import android.provider.DocumentsContract;
import android.provider.OpenableColumns;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.LinkedHashSet;
import java.util.Locale;
import java.util.Set;

public final class SignatureFileHelper {
    private SignatureFileHelper() {}

    public static final class Sidecar {
        public final File cachedFile;
        public final String note;

        private Sidecar(File cachedFile, String note) {
            this.cachedFile = cachedFile;
            this.note = note;
        }
    }

    public static String displayName(Context context, Uri uri) {
        try (Cursor cursor = context.getContentResolver().query(uri,
                new String[]{OpenableColumns.DISPLAY_NAME}, null, null, null)) {
            if (cursor != null && cursor.moveToFirst()) {
                int column = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME);
                if (column >= 0 && !cursor.isNull(column)) {
                    String name = cursor.getString(column);
                    if (name != null && !name.isEmpty()) return name;
                }
            }
        } catch (RuntimeException ignored) { }
        String fallback = uri.getLastPathSegment();
        if (fallback == null || fallback.isEmpty()) return "unknown";
        int slash = Math.max(fallback.lastIndexOf('/'), fallback.lastIndexOf('\\'));
        return fallback.substring(slash + 1);
    }

    public static Sidecar find(Context context, Uri apkUri, String apkName, Uri manual)
            throws IOException {
        if (manual != null) {
            String name = displayName(context, manual);
            return new Sidecar(copy(context, manual), name + " (dipilih manual)");
        }
        Set<String> candidates = candidates(apkName);
        String localIssue = null;
        File original = localFile(context, apkUri);
        if (original != null && original.getParentFile() != null) {
            try {
                File nearby = neighboringSidecar(original, candidates);
                if (nearby != null) {
                    return new Sidecar(copy(context, Uri.fromFile(nearby)), nearby.getAbsolutePath());
                }
                return new Sidecar(null, "Tidak ditemukan .idsig/.idsign di " + original.getParentFile().getAbsolutePath());
            } catch (IOException | SecurityException e) {
                localIssue = "Pencarian V4 belum lengkap: " + e.getMessage();
            }
        }

        try {
            if (DocumentsContract.isTreeUri(apkUri) && DocumentsContract.isDocumentUri(context, apkUri)) {
                String id = DocumentsContract.getDocumentId(apkUri);
                int slash = id.lastIndexOf('/');
                String parent = slash >= 0 ? id.substring(0, slash)
                        : id.contains(":") ? id.substring(0, id.indexOf(':') + 1) : null;
                if (parent != null) {
                    Uri children = DocumentsContract.buildChildDocumentsUriUsingTree(apkUri, parent);
                    try (Cursor cursor = context.getContentResolver().query(children,
                            new String[]{DocumentsContract.Document.COLUMN_DOCUMENT_ID,
                                    DocumentsContract.Document.COLUMN_DISPLAY_NAME}, null, null, null)) {
                        if (cursor != null) {
                            int idColumn = cursor.getColumnIndexOrThrow(DocumentsContract.Document.COLUMN_DOCUMENT_ID);
                            int nameColumn = cursor.getColumnIndexOrThrow(DocumentsContract.Document.COLUMN_DISPLAY_NAME);
                            while (cursor.moveToNext()) {
                                String name = cursor.getString(nameColumn);
                                if (name != null && candidates.contains(name.toLowerCase(Locale.ROOT))) {
                                    Uri sidecar = DocumentsContract.buildDocumentUriUsingTree(apkUri, cursor.getString(idColumn));
                                    return new Sidecar(copy(context, sidecar), name + " (folder SAF)");
                                }
                            }
                            return new Sidecar(null, "Tidak ditemukan .idsig/.idsign di folder SAF APK");
                        }
                    }
                }
            }
        } catch (RuntimeException | IOException e) {
            localIssue = "Folder provider tidak bisa diperiksa: " + e.getMessage();
        }
        return new Sidecar(null, localIssue != null ? localIssue
                : "Folder asal tidak bisa diakses lewat provider ini. Gunakan Pilih .idsig untuk memeriksa V4. Signature internal tetap diperiksa.");
    }

    public static boolean isSidecarName(String name) {
        String lower = name.toLowerCase(Locale.ROOT);
        return lower.endsWith(".idsig") || lower.endsWith(".idsign");
    }

    private static Set<String> candidates(String apkName) {
        int slash = Math.max(apkName.lastIndexOf('/'), apkName.lastIndexOf('\\'));
        String lower = apkName.substring(slash + 1).toLowerCase(Locale.ROOT);
        String stem = lower.endsWith(".apk") ? lower.substring(0, lower.length() - 4) : lower;
        Set<String> names = new LinkedHashSet<>();
        names.add(lower + ".idsig");
        names.add(lower + ".idsign");
        names.add(stem + ".idsig");
        names.add(stem + ".idsign");
        return names;
    }

    private static File neighboringSidecar(File original, Set<String> names) throws IOException {
        File parent = original.getParentFile();
        if (parent == null) throw new IOException("Folder APK tidak tersedia");
        for (String name : names) {
            File file = new File(parent, name);
            if (file.isFile()) {
                if (!file.canRead()) throw new IOException("File V4 tidak bisa dibaca: " + file);
                return file;
            }
        }
        File[] siblings = parent.listFiles();
        if (siblings == null) throw new IOException("Folder APK tidak bisa diperiksa: " + parent);
        for (String name : names) {
            for (File file : siblings) {
                if (file.isFile() && file.getName().equalsIgnoreCase(name)) {
                    if (!file.canRead()) throw new IOException("File V4 tidak bisa dibaca: " + file);
                    return file;
                }
            }
        }
        return null;
    }

    private static File localFile(Context context, Uri uri) {
        try {
            if ("file".equalsIgnoreCase(uri.getScheme()) && uri.getPath() != null) {
                return new File(uri.getPath()).getCanonicalFile();
            }
            if ("com.android.externalstorage.documents".equals(uri.getAuthority())
                    && DocumentsContract.isDocumentUri(context, uri)) {
                String id = DocumentsContract.getDocumentId(uri);
                int colon = id.indexOf(':');
                if (colon >= 0) {
                    String volume = id.substring(0, colon);
                    File root = volume.equalsIgnoreCase("primary")
                            ? Environment.getExternalStorageDirectory() : new File("/storage", volume);
                    File realRoot = root.getCanonicalFile();
                    File candidate = new File(root, id.substring(colon + 1)).getCanonicalFile();
                    if (candidate.getPath().startsWith(realRoot.getPath() + File.separator)) return candidate;
                }
            }
            if ("com.android.providers.downloads.documents".equals(uri.getAuthority())
                    && DocumentsContract.isDocumentUri(context, uri)) {
                String id = DocumentsContract.getDocumentId(uri);
                if (id.startsWith("raw:")) return new File(id.substring(4)).getCanonicalFile();
            }
            try (Cursor cursor = context.getContentResolver().query(uri,
                    new String[]{"_data"}, null, null, null)) {
                if (cursor != null && cursor.moveToFirst()) {
                    int column = cursor.getColumnIndex("_data");
                    if (column >= 0 && !cursor.isNull(column)) {
                        String path = cursor.getString(column);
                        if (path != null && path.startsWith("/")) return new File(path).getCanonicalFile();
                    }
                }
            }
        } catch (RuntimeException | IOException ignored) { }
        return null;
    }

    private static File copy(Context context, Uri uri) throws IOException {
        File temp = File.createTempFile("verify-v4-", ".idsig", context.getCacheDir());
        boolean complete = false;
        try {
            try (InputStream input = context.getContentResolver().openInputStream(uri)) {
                if (input == null) throw new IOException("File V4 tidak bisa dibaca");
                try (FileOutputStream output = new FileOutputStream(temp)) {
                    byte[] buffer = new byte[65536];
                    long total = 0;
                    int count;
                    while ((count = input.read(buffer)) != -1) {
                        total += count;
                        if (total > 128L * 1024 * 1024) throw new IOException("File V4 melebihi 128 MB");
                        if (count > 0) output.write(buffer, 0, count);
                    }
                }
            }
            complete = true;
            return temp;
        } finally {
            if (!complete) temp.delete();
        }
    }
}
