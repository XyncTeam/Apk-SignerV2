package com.xync.apksigner.helper;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

final class GuardManifest {
    private static final String ANDROID = "http://schemas.android.com/apk/res/android";
    private final byte[] input;
    private final List<byte[]> chunks = new ArrayList<>();
    private final List<String> strings = new ArrayList<>();
    private final List<byte[]> appended = new ArrayList<>();
    private byte[] pool;
    private byte[] resources;
    private int poolIndex = -1;
    private int mapIndex = -1;
    private int originalCount;
    private int androidUri = -1;
    private int applicationEnd = -1;
    private String packageName;
    private int guardCount;
    private boolean currentGuard;
    private int guardChunk = -1;
    private String appProcess;
    private final List<String> processes = new ArrayList<>();

    GuardManifest(byte[] data) throws IOException {
        input = data;
        if (data.length < 8 || u16(data, 0) != 3 || u16(data, 2) != 8
                || i32(data, 4) != data.length) fail("Manifest APK bukan binary XML yang didukung.");
        int offset = 8;
        while (offset < data.length) {
            if (data.length - offset < 8) fail("Header manifest terpotong.");
            int size = i32(data, offset + 4);
            if (size < 8 || size > data.length - offset) fail("Ukuran chunk manifest tidak valid.");
            byte[] chunk = Arrays.copyOfRange(data, offset, offset + size);
            int type = u16(chunk, 0);
            if (type == 1) {
                if (pool != null) fail("String pool manifest ganda.");
                pool = chunk;
                poolIndex = chunks.size();
                readPool();
            } else if (type == 0x180) {
                if (resources != null) fail("Resource map manifest ganda.");
                resources = chunk;
                mapIndex = chunks.size();
                if (u16(chunk, 2) != 8 || (size - 8) % 4 != 0) fail("Resource map tidak valid.");
            }
            chunks.add(chunk);
            offset += size;
        }
        if (pool == null) fail("String pool manifest tidak ditemukan.");
        inspect();
    }

    private void readPool() throws IOException {
        if (pool.length < 28 || u16(pool, 2) != 28) fail("Header string pool tidak didukung.");
        originalCount = i32(pool, 8);
        int styles = i32(pool, 12);
        int start = i32(pool, 20);
        long tableEnd = 28L + 4L * originalCount + 4L * styles;
        if (originalCount < 0 || styles < 0 || tableEnd > pool.length
                || start < tableEnd || start > pool.length) fail("Tabel string pool tidak valid.");
        boolean utf8 = (i32(pool, 16) & 0x100) != 0;
        for (int i = 0; i < originalCount; i++) {
            int relative = i32(pool, 28 + i * 4);
            if (relative < 0 || relative >= pool.length - start) fail("Offset string tidak valid.");
            int[] p = {start + relative};
            if (utf8) {
                length8(pool, p);
                int bytes = length8(pool, p);
                if (bytes > pool.length - p[0] - 1) fail("String UTF-8 terpotong.");
                strings.add(new String(pool, p[0], bytes, StandardCharsets.UTF_8));
            } else {
                int units = length16(pool, p);
                if (units < 0 || units > (pool.length - p[0] - 2) / 2) fail("String UTF-16 terpotong.");
                strings.add(new String(pool, p[0], units * 2, StandardCharsets.UTF_16LE));
            }
        }
    }

    private void inspect() throws IOException {
        int minSdk = 1;
        int depth = 0;
        int applicationDepth = -1;
        boolean appSeen = false;
        boolean androidNamespace = false;
        for (int k = 0; k < chunks.size(); k++) {
            byte[] c = chunks.get(k);
            int type = u16(c, 0);
            if (type == 0x100 && c.length >= 24) {
                int uri = i32(c, 20);
                if (ANDROID.equals(text(uri))) {
                    androidUri = uri;
                    androidNamespace = true;
                }
            }
            if (type == 0x102) {
                if (c.length < 36 || u16(c, 2) != 16) fail("Elemen manifest tidak valid.");
                String tag = text(i32(c, 20));
                int attrs = u16(c, 28);
                int attrSize = u16(c, 26);
                int attrStart = 16 + u16(c, 24);
                if (attrSize < 20 || attrStart < 36
                        || (long) attrStart + (long) attrs * attrSize > c.length) fail("Atribut manifest tidak valid.");
                if ("manifest".equals(tag)) {
                    packageName = attribute(c, null, "package");
                    String split = attribute(c, null, "split");
                    if (split != null && !split.isEmpty()) fail("Anti-resign Beta belum mendukung split APK.");
                    if (attribute(c, ANDROID, "sharedUserId") != null) fail("Anti-resign Beta belum mendukung sharedUserId.");
                }
                if ("uses-split".equals(tag)) fail("Anti-resign Beta belum mendukung split APK.");
                if ("uses-sdk".equals(tag)) {
                    String value = attribute(c, ANDROID, "minSdkVersion");
                    try { minSdk = value == null ? 1 : Integer.parseInt(value); }
                    catch (NumberFormatException e) { fail("minSdk APK harus berupa angka."); }
                }
                if ("application".equals(tag)) {
                    if (appSeen || depth != 1) fail("Elemen application tidak didukung.");
                    appSeen = true;
                    applicationDepth = depth;
                    appProcess = attribute(c, ANDROID, "process");
                    if ("false".equals(attribute(c, ANDROID, "hasCode"))) fail("APK tanpa kode belum didukung.");
                    if ("true".equals(attribute(c, ANDROID, "isSplitRequired"))) fail("APK membutuhkan split tambahan.");
                } else if (applicationDepth >= 0 && ("activity".equals(tag)
                        || "service".equals(tag) || "receiver".equals(tag) || "provider".equals(tag))) {
                    String process = attribute(c, ANDROID, "process");
                    if (process != null) processes.add(process);
                    if ("true".equals(attribute(c, ANDROID, "isolatedProcess"))) fail("Anti-resign Beta belum mendukung isolated process.");
                    if ("provider".equals(tag)
                            && (AntiResignHelper.PROVIDER.equals(attribute(c, ANDROID, "name"))
                            || AntiResignHelper.OLD_PROVIDER.equals(attribute(c, ANDROID, "name")))) {
                        currentGuard = AntiResignHelper.PROVIDER.equals(attribute(c, ANDROID, "name"));
                        guardChunk = k;
                        guardCount++;
                        if (guardCount > 1) fail("Provider guard ganda tidak didukung.");
                    }
                }
                depth++;
            } else if (type == 0x103) {
                if (c.length < 24) fail("Penutup elemen manifest terpotong.");
                depth--;
                if ("application".equals(text(i32(c, 20))) && depth == applicationDepth) {
                    applicationEnd = k;
                    applicationDepth = -1;
                }
                if (depth < 0) fail("Susunan manifest tidak valid.");
            }
        }
        if (depth != 0 || !appSeen || applicationEnd < 0 || !androidNamespace
                || packageName == null || !packageName.matches("[A-Za-z_][A-Za-z0-9_]*(\\.[A-Za-z_][A-Za-z0-9_]*)+")) {
            fail("Struktur manifest APK tidak didukung.");
        }
        if (minSdk < 21) fail("Anti-resign Beta membutuhkan APK dengan minSdk 21 atau lebih, tanpa mengubah minSdk aslinya.");
        String main = resolveProcess(appProcess);
        for (String process : processes) {
            if (!resolveProcess(process).equals(main)) fail("Anti-resign Beta belum mendukung APK multi-process.");
        }
    }

    private String resolveProcess(String value) throws IOException {
        if (value == null || value.isEmpty()) return packageName;
        if (value.startsWith("@")) fail("Nama process berbasis resource belum didukung.");
        return value.startsWith(":") ? packageName + value : value;
    }

    private String attribute(byte[] c, String namespace, String name) throws IOException {
        int count = u16(c, 28), size = u16(c, 26), start = 16 + u16(c, 24);
        for (int i = 0; i < count; i++) {
            int p = start + i * size;
            String ns = text(i32(c, p));
            if ((namespace == null ? ns == null : namespace.equals(ns)) && name.equals(text(i32(c, p + 4)))) {
                int raw = i32(c, p + 8);
                if (raw != -1) return text(raw);
                int type = c[p + 15] & 255;
                int value = i32(c, p + 16);
                if (type == 3) return text(value);
                if (type == 18) return value == 0 ? "false" : "true";
                if (type == 16 || type == 17) return Integer.toString(value);
                return "@" + value;
            }
        }
        return null;
    }

    boolean hasGuard() { return guardCount == 1; }
    boolean isCurrentGuard() { return currentGuard; }
    String packageName() { return packageName; }

    byte[] protect() throws IOException {
        if (hasGuard()) {
            if (currentGuard) return input.clone();
            int clazz = add(AntiResignHelper.PROVIDER);
            byte[] c = chunks.get(guardChunk).clone();
            int count = u16(c, 28), size = u16(c, 26), start = 16 + u16(c, 24);
            boolean replaced = false;
            for (int i = 0; i < count; i++) {
                int p = start + i * size;
                if (ANDROID.equals(text(i32(c, p))) && "name".equals(text(i32(c, p + 4)))) {
                    put32(c, p + 8, clazz); c[p + 15] = 3; put32(c, p + 16, clazz);
                    replaced = true;
                }
            }
            if (!replaced) throw new IOException("Nama provider lama tidak ditemukan.");
            ByteArrayOutputStream migrated = new ByteArrayOutputStream();
            migrated.write(new byte[8]);
            for (int k = 0; k < chunks.size(); k++) {
                migrated.write(k == poolIndex ? buildPool() : k == guardChunk ? c : chunks.get(k));
            }
            byte[] result = migrated.toByteArray();
            put16(result, 0, 3); put16(result, 2, 8); put32(result, 4, result.length);
            return result;
        }
        int tag = add("provider");
        int name = add("name"), exported = add("exported"), authorities = add("authorities");
        int initOrder = add("initOrder"), directBoot = add("directBootAware");
        int clazz = add(AntiResignHelper.PROVIDER);
        int authority = add(packageName + ".xync.signatureguard");
        int[] ids = resources == null ? new int[0] : new int[(resources.length - 8) / 4];
        for (int i = 0; i < ids.length; i++) ids[i] = i32(resources, 8 + i * 4);
        ids = Arrays.copyOf(ids, Math.max(ids.length, directBoot + 1));
        ids[name] = 0x01010003;
        ids[exported] = 0x01010010;
        ids[authorities] = 0x01010018;
        ids[initOrder] = 0x0101001a;
        ids[directBoot] = 0x01010505;
        ByteArrayOutputStream map = new ByteArrayOutputStream();
        shortLE(map, 0x180); shortLE(map, 8); intLE(map, 8 + ids.length * 4);
        for (int id : ids) intLE(map, id);
        byte[] provider = new byte[36 + 5 * 20];
        put16(provider, 0, 0x102); put16(provider, 2, 16); put32(provider, 4, provider.length);
        put32(provider, 8, 1); put32(provider, 12, -1);
        put32(provider, 16, -1); put32(provider, 20, tag);
        put16(provider, 24, 20); put16(provider, 26, 20); put16(provider, 28, 5);
        setAttr(provider, 36, name, 3, clazz, clazz);
        setAttr(provider, 56, exported, 18, 0, -1);
        setAttr(provider, 76, authorities, 3, authority, authority);
        setAttr(provider, 96, initOrder, 16, Integer.MAX_VALUE, -1);
        setAttr(provider, 116, directBoot, 18, -1, -1);
        byte[] end = new byte[24];
        put16(end, 0, 0x103); put16(end, 2, 16); put32(end, 4, 24);
        put32(end, 8, 1); put32(end, 12, -1); put32(end, 16, -1); put32(end, 20, tag);
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        out.write(new byte[8]);
        for (int k = 0; k < chunks.size(); k++) {
            if (k == applicationEnd) { out.write(provider); out.write(end); }
            if (k == poolIndex) {
                out.write(buildPool());
                if (mapIndex < 0) out.write(map.toByteArray());
            } else if (k == mapIndex) out.write(map.toByteArray());
            else out.write(chunks.get(k));
        }
        byte[] result = out.toByteArray();
        put16(result, 0, 3); put16(result, 2, 8); put32(result, 4, result.length);
        return result;
    }

    private void setAttr(byte[] b, int at, int name, int type, int value, int raw) {
        put32(b, at, androidUri); put32(b, at + 4, name); put32(b, at + 8, raw);
        put16(b, at + 12, 8); b[at + 15] = (byte) type; put32(b, at + 16, value);
    }

    private int add(String text) throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        boolean utf8 = (i32(pool, 16) & 0x100) != 0;
        if (utf8) {
            byte[] encoded = text.getBytes(StandardCharsets.UTF_8);
            writeLen8(out, text.length()); writeLen8(out, encoded.length);
            out.write(encoded); out.write(0);
        } else {
            int length = text.length();
            if (length > 0x7fff) shortLE(out, (length >>> 16) | 0x8000);
            shortLE(out, length); out.write(text.getBytes(StandardCharsets.UTF_16LE)); shortLE(out, 0);
        }
        appended.add(out.toByteArray());
        strings.add(text);
        return strings.size() - 1;
    }

    private byte[] buildPool() throws IOException {
        int count = strings.size(), styles = i32(pool, 12), oldStart = i32(pool, 20);
        int styleStart = i32(pool, 24);
        int oldEnd = styleStart == 0 ? pool.length : styleStart;
        if (oldEnd < oldStart || oldEnd > pool.length) fail("Offset style manifest tidak valid.");
        ByteArrayOutputStream data = new ByteArrayOutputStream();
        data.write(pool, oldStart, oldEnd - oldStart);
        List<Integer> offsets = new ArrayList<>();
        for (byte[] bytes : appended) { offsets.add(data.size()); data.write(bytes); }
        while ((data.size() & 3) != 0) data.write(0);
        int start = 28 + count * 4 + styles * 4;
        int newStyleStart = styleStart == 0 ? 0 : start + data.size();
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        shortLE(out, 1); shortLE(out, 28);
        intLE(out, start + data.size() + (styleStart == 0 ? 0 : pool.length - styleStart));
        intLE(out, count); intLE(out, styles); intLE(out, i32(pool, 16) & ~1);
        intLE(out, start); intLE(out, newStyleStart);
        for (int i = 0; i < originalCount; i++) intLE(out, i32(pool, 28 + i * 4));
        for (int offset : offsets) intLE(out, offset);
        out.write(pool, 28 + originalCount * 4, styles * 4);
        out.write(data.toByteArray());
        if (styleStart != 0) out.write(pool, styleStart, pool.length - styleStart);
        return out.toByteArray();
    }

    private String text(int index) throws IOException {
        if (index == -1) return null;
        if (index < 0 || index >= strings.size()) { fail("Indeks string manifest tidak valid."); return null; }
        return strings.get(index);
    }

    private static int length8(byte[] b, int[] p) throws IOException {
        if (p[0] >= b.length) { fail("Panjang string terpotong."); }
        int a = b[p[0]++] & 255;
        if ((a & 128) == 0) return a;
        if (p[0] >= b.length) { fail("Panjang string terpotong."); }
        return ((a & 127) << 8) | (b[p[0]++] & 255);
    }

    private static int length16(byte[] b, int[] p) throws IOException {
        if (p[0] > b.length - 2) fail("Panjang string terpotong.");
        int a = u16(b, p[0]); p[0] += 2;
        if ((a & 0x8000) == 0) return a;
        if (p[0] > b.length - 2) fail("Panjang string terpotong.");
        int result = ((a & 0x7fff) << 16) | u16(b, p[0]); p[0] += 2; return result;
    }

    private static void writeLen8(ByteArrayOutputStream out, int n) throws IOException {
        if (n > 0x7fff) fail("String manifest terlalu panjang.");
        if (n > 127) out.write((n >>> 8) | 128);
        out.write(n & 255);
    }

    private static int u16(byte[] b, int p) { return (b[p] & 255) | ((b[p + 1] & 255) << 8); }
    private static int i32(byte[] b, int p) {
        return u16(b, p) | (u16(b, p + 2) << 16);
    }
    private static void put16(byte[] b, int p, int v) { b[p] = (byte) v; b[p + 1] = (byte) (v >>> 8); }
    private static void put32(byte[] b, int p, int v) { put16(b, p, v); put16(b, p + 2, v >>> 16); }
    private static void shortLE(ByteArrayOutputStream o, int v) { o.write(v & 255); o.write((v >>> 8) & 255); }
    private static void intLE(ByteArrayOutputStream o, int v) { shortLE(o, v); shortLE(o, v >>> 16); }
    private static void fail(String message) throws IOException { throw new IOException(message); }
}
