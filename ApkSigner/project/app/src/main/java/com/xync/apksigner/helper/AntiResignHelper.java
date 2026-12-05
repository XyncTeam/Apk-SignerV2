package com.xync.apksigner.helper;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.FilterOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.cert.X509Certificate;
import java.util.Arrays;
import java.util.Enumeration;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.zip.Adler32;
import java.util.zip.CRC32;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;
import java.util.zip.ZipOutputStream;

public final class AntiResignHelper {
    static final String PROVIDER = "com.xync.guard.SignatureGuardProvider";
    private static final Pattern DEX = Pattern.compile("classes(?:([2-9][0-9]*|1[0-9]+))?\\.dex");
    private static final String OLD = "XYNC_CERT_SHA256_OLD_";
    private static final String NEW = "XYNC_CERT_SHA256_NEW_";

    private AntiResignHelper() {}

    public static void prepare(File input, File output, byte[] template,
                               X509Certificate oldCert, X509Certificate newCert) throws Exception {
        if (input.getCanonicalFile().equals(output.getCanonicalFile())) {
            throw new IOException("Input dan output proteksi harus berbeda.");
        }
        byte[] guard = pinnedDex(template, oldCert, newCert == null ? oldCert : newCert);
        boolean completed = false;
        try (ZipFile zip = new ZipFile(input)) {
            ZipEntry manifest = zip.getEntry("AndroidManifest.xml");
            if (manifest == null) throw new IOException("AndroidManifest.xml tidak ditemukan.");
            byte[] patched = new GuardManifest(read(zip.getInputStream(manifest), 16 * 1024 * 1024)).protect();
            Set<String> names = new HashSet<>();
            Set<Integer> dexNumbers = new HashSet<>();
            int highest = 0;
            Enumeration<? extends ZipEntry> scan = zip.entries();
            while (scan.hasMoreElements()) {
                ZipEntry entry = scan.nextElement();
                String name = entry.getName();
                if (!names.add(name)) throw new IOException("APK memiliki entry ZIP ganda: " + name);
                if (names.size() > 60000) throw new IOException("APK memiliki terlalu banyak entry ZIP.");
                if (name.startsWith("/") || name.contains("\\") || name.contains("../")) {
                    throw new IOException("Nama entry ZIP tidak didukung: " + name);
                }
                Matcher matcher = DEX.matcher(name);
                if (matcher.matches()) {
                    int number;
                    try { number = matcher.group(1) == null ? 1 : Integer.parseInt(matcher.group(1)); }
                    catch (NumberFormatException error) { throw new IOException("Nomor DEX tidak valid.", error); }
                    if (number > 999) throw new IOException("Terlalu banyak file DEX.");
                    dexNumbers.add(number);
                    highest = Math.max(highest, number);
                    try (InputStream in = zip.getInputStream(entry)) {
                        if (contains(in, "Lcom/xync/guard/SignatureGuardProvider;".getBytes(StandardCharsets.UTF_8))) {
                            throw new IOException("Class anti-resign sudah ada. Gunakan APK asli yang belum diproteksi.");
                        }
                    }
                }
            }
            if (!dexNumbers.contains(1) || dexNumbers.size() != highest) {
                throw new IOException("Anti-resign Beta membutuhkan urutan classes.dex yang lengkap.");
            }
            String guardName = "classes" + (highest + 1) + ".dex";
            try (CountingOutputStream counter = new CountingOutputStream(new FileOutputStream(output));
                 ZipOutputStream out = new ZipOutputStream(counter)) {
                Enumeration<? extends ZipEntry> entries = zip.entries();
                byte[] buffer = new byte[64 * 1024];
                long total = 0;
                while (entries.hasMoreElements()) {
                    ZipEntry original = entries.nextElement();
                    String name = original.getName();
                    if (isSignature(name)) continue;
                    if ("AndroidManifest.xml".equals(name)) {
                        writeBytes(out, counter, name, patched);
                        continue;
                    }
                    ZipEntry copy = entry(name);
                    if (original.getMethod() == ZipEntry.STORED) {
                        copy.setMethod(ZipEntry.STORED);
                        copy.setSize(original.getSize()); copy.setCompressedSize(original.getSize());
                        copy.setCrc(original.getCrc());
                        align(copy, counter.count, name.startsWith("lib/") && name.endsWith(".so") ? 16384 : 4);
                    }
                    out.putNextEntry(copy);
                    try (InputStream in = zip.getInputStream(original)) {
                        int n;
                        while ((n = in.read(buffer)) != -1) {
                            total += n;
                            if (total > 0xc0000000L) throw new IOException("Isi APK terlalu besar untuk Anti-resign Beta.");
                            out.write(buffer, 0, n);
                        }
                    }
                    out.closeEntry();
                }
                writeBytes(out, counter, guardName, guard);
            }
            completed = true;
        } finally {
            if (!completed && output.exists()) output.delete();
        }
    }

    static byte[] pinnedDex(byte[] template, X509Certificate oldCert,
                            X509Certificate newCert) throws Exception {
        if (template == null || template.length < 112 || template.length > 1024 * 1024
                || template[0] != 'd' || template[1] != 'e' || template[2] != 'x') {
            throw new IOException("Template anti-resign hilang atau tidak valid.");
        }
        byte[] bytes = template.clone();
        replace(bytes, OLD + repeat('1', 64), OLD + fingerprint(oldCert));
        replace(bytes, NEW + repeat('2', 64), NEW + fingerprint(newCert));
        MessageDigest sha1 = MessageDigest.getInstance("SHA-1");
        sha1.update(bytes, 32, bytes.length - 32);
        System.arraycopy(sha1.digest(), 0, bytes, 12, 20);
        Adler32 checksum = new Adler32();
        checksum.update(bytes, 12, bytes.length - 12);
        long value = checksum.getValue();
        for (int i = 0; i < 4; i++) bytes[8 + i] = (byte) (value >>> (i * 8));
        return bytes;
    }

    private static String fingerprint(X509Certificate certificate) throws Exception {
        byte[] digest = MessageDigest.getInstance("SHA-256").digest(certificate.getEncoded());
        StringBuilder hex = new StringBuilder(64);
        for (byte b : digest) hex.append(String.format(Locale.ROOT, "%02x", b & 255));
        return hex.toString();
    }

    private static String repeat(char c, int length) {
        char[] chars = new char[length]; Arrays.fill(chars, c); return new String(chars);
    }

    private static void replace(byte[] data, String from, String to) throws IOException {
        byte[] search = from.getBytes(StandardCharsets.UTF_8), value = to.getBytes(StandardCharsets.UTF_8);
        int found = -1;
        for (int p = 0; p <= data.length - search.length; p++) {
            boolean same = true;
            for (int i = 0; i < search.length; i++) if (data[p + i] != search[i]) { same = false; break; }
            if (same) {
                if (found >= 0) throw new IOException("Template fingerprint tidak unik.");
                found = p;
            }
        }
        if (found < 0 || value.length != search.length) throw new IOException("Template fingerprint tidak cocok.");
        System.arraycopy(value, 0, data, found, value.length);
    }

    private static boolean contains(InputStream in, byte[] needle) throws IOException {
        byte[] buffer = new byte[64 * 1024 + needle.length];
        int carry = 0, read;
        while ((read = in.read(buffer, carry, buffer.length - carry)) != -1) {
            int length = carry + read;
            for (int i = 0; i <= length - needle.length; i++) {
                int j = 0;
                while (j < needle.length && buffer[i + j] == needle[j]) j++;
                if (j == needle.length) return true;
            }
            carry = Math.min(needle.length - 1, length);
            System.arraycopy(buffer, length - carry, buffer, 0, carry);
        }
        return false;
    }

    private static boolean isSignature(String name) {
        String upper = name.toUpperCase(Locale.ROOT);
        if (!upper.startsWith("META-INF/")) return false;
        String leaf = upper.substring(9);
        return leaf.equals("MANIFEST.MF") || (!leaf.contains("/") && (leaf.endsWith(".SF")
                || leaf.endsWith(".RSA") || leaf.endsWith(".DSA") || leaf.endsWith(".EC") || leaf.startsWith("SIG-")));
    }

    private static byte[] read(InputStream input, int limit) throws IOException {
        try (InputStream in = input; ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            byte[] buffer = new byte[8192]; int n;
            while ((n = in.read(buffer)) != -1) {
                if (out.size() + n > limit) throw new IOException("Data APK melebihi batas.");
                out.write(buffer, 0, n);
            }
            return out.toByteArray();
        }
    }

    private static ZipEntry entry(String name) {
        ZipEntry result = new ZipEntry(name);
        result.setTime(946684800000L);
        return result;
    }

    private static void writeBytes(ZipOutputStream out, CountingOutputStream counter,
                                   String name, byte[] bytes) throws IOException {
        ZipEntry e = entry(name);
        e.setMethod(ZipEntry.STORED); e.setSize(bytes.length); e.setCompressedSize(bytes.length);
        CRC32 crc = new CRC32(); crc.update(bytes); e.setCrc(crc.getValue());
        align(e, counter.count, 4);
        out.putNextEntry(e); out.write(bytes); out.closeEntry();
    }

    private static void align(ZipEntry entry, long position, int alignment) {
        long start = position + 30 + entry.getName().getBytes(StandardCharsets.UTF_8).length;
        int padding = (int) ((alignment - start % alignment) % alignment);
        if (padding == 0) return;
        if (padding < 4) padding += alignment;
        byte[] extra = new byte[padding];
        extra[0] = (byte) 0xff; extra[1] = (byte) 0xff;
        extra[2] = (byte) (padding - 4); extra[3] = (byte) ((padding - 4) >>> 8);
        entry.setExtra(extra);
    }

    private static final class CountingOutputStream extends FilterOutputStream {
        long count;
        CountingOutputStream(OutputStream out) { super(out); }
        @Override public void write(int value) throws IOException { out.write(value); count++; }
        @Override public void write(byte[] data, int offset, int length) throws IOException {
            out.write(data, offset, length); count += length;
        }
    }
}
