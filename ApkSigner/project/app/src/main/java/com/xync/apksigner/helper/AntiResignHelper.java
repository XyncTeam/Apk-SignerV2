package com.xync.apksigner.helper;

import com.android.apksig.ApkVerifier;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.FilterOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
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
import javax.crypto.Cipher;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;

public final class AntiResignHelper {
    static final String PROVIDER = "com.xync.guard.SignatureGuardProvider";
    static final String KEY = "assets/xync_protect/key.bin";
    static final String POLICY = "assets/xync_protect/policy.bin";
    private static final Pattern DEX = Pattern.compile("classes(?:([2-9][0-9]*|1[0-9]+))?\\.dex");
    private static final String LEGACY_HASH = "6309111403ccb180e0ec28ff1ae6a3352e84b95cd866cf44333ebfaa63eff6cd";
    private static final byte[] CLASS = "Lcom/xync/guard/SignatureGuardProvider;".getBytes(StandardCharsets.UTF_8);
    private static final SecureRandom RANDOM = new SecureRandom();

    private AntiResignHelper() {}

    public static void prepare(File input, File output, byte[] template,
                               X509Certificate oldCert, X509Certificate newCert) throws Exception {
        prepare(input, output, template, oldCert, newCert, null);
    }

    public static void prepare(File input, File output, byte[] template,
                               X509Certificate oldCert, X509Certificate newCert,
                               KeystoreHelper.Loaded owner) throws Exception {
        if (input.getCanonicalFile().equals(output.getCanonicalFile())) {
            throw new IOException("Input dan output proteksi harus berbeda.");
        }
        validateTemplate(template);
        boolean completed = false;
        byte[] key = null;
        try (ZipFile zip = new ZipFile(input)) {
            ZipEntry manifest = zip.getEntry("AndroidManifest.xml");
            if (manifest == null) throw new IOException("AndroidManifest.xml tidak ditemukan.");
            GuardManifest parsed = new GuardManifest(read(zip.getInputStream(manifest), 16 * 1024 * 1024));
            Set<String> names = new HashSet<>();
            Set<Integer> dexNumbers = new HashSet<>();
            int highest = 0;
            String existingDex = null;
            byte[] existingGuard = null;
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
                        if (contains(in, CLASS)) {
                            if (existingDex != null) throw new IOException("Lebih dari satu DEX guard ditemukan.");
                            existingDex = name;
                            existingGuard = read(zip.getInputStream(entry), 2 * 1024 * 1024);
                        }
                    }
                }
            }
            if (!dexNumbers.contains(1) || dexNumbers.size() != highest) {
                throw new IOException("Anti-resign membutuhkan urutan classes.dex yang lengkap.");
            }
            if (parsed.hasGuard() != (existingDex != null)) {
                throw new IOException("Provider dan DEX proteksi tidak cocok. Gunakan APK yang utuh.");
            }
            if (parsed.hasGuard()) {
                if (owner == null) throw new IOException("APK sudah diproteksi. Aktifkan Perbarui key proteksi dan masukkan keystore PEMILIK.");
                Policy previous;
                boolean hasKey = names.contains(KEY), hasPolicy = names.contains(POLICY);
                if (hasKey || hasPolicy) {
                    if (!hasKey || !hasPolicy || !MessageDigest.isEqual(hash(existingGuard), hash(template))) {
                        throw new IOException("Format guard/data proteksi tidak dikenal atau tidak lengkap.");
                    }
                    previous = readPolicy(zip, parsed.packageName());
                } else {
                    previous = legacyPolicy(existingGuard);
                }
                verifyOwner(input, owner, previous);
            } else {
                if (owner != null) throw new IOException("Mode perbarui membutuhkan APK yang sudah diproteksi Xync.");
                if (names.contains(KEY) || names.contains(POLICY)) {
                    throw new IOException("Nama assets proteksi sudah dipakai tanpa guard yang sesuai.");
                }
            }
            byte[] patched = parsed.protect();
            String guardName = existingDex == null ? "classes" + (highest + 1) + ".dex" : existingDex;
            byte[] oldPin = hash(oldCert.getEncoded());
            byte[] newPin = hash((newCert == null ? oldCert : newCert).getEncoded());
            key = new byte[32]; RANDOM.nextBytes(key);
            byte[] blob = createPolicy(key, parsed.packageName(), oldPin, newPin);
            try (CountingOutputStream counter = new CountingOutputStream(new FileOutputStream(output));
                 ZipOutputStream out = new ZipOutputStream(counter)) {
                Enumeration<? extends ZipEntry> entries = zip.entries();
                byte[] buffer = new byte[64 * 1024];
                long total = 0;
                while (entries.hasMoreElements()) {
                    ZipEntry original = entries.nextElement();
                    String name = original.getName();
                    if (isSignature(name) || name.equals(KEY) || name.equals(POLICY)) continue;
                    if (name.equals(guardName)) {
                        writeBytes(out, counter, name, template);
                        continue;
                    }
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
                if (existingDex == null) writeBytes(out, counter, guardName, template);
                writeBytes(out, counter, KEY, key);
                writeBytes(out, counter, POLICY, blob);
            }
            completed = true;
        } finally {
            if (key != null) Arrays.fill(key, (byte) 0);
            if (!completed && output.exists()) output.delete();
        }
    }

    private static void validateTemplate(byte[] data) throws Exception {
        if (data == null || data.length < 112 || data.length > 1024 * 1024
                || data[0] != 'd' || data[1] != 'e' || data[2] != 'x'
                || !containsBytes(data, "xync_protect/policy.bin".getBytes(StandardCharsets.UTF_8))) {
            throw new IOException("Template guard assets v2 tidak valid. Impor project lengkap beserta assets.");
        }
        byte[] digest = MessageDigest.getInstance("SHA-1").digest(Arrays.copyOfRange(data, 32, data.length));
        if (!MessageDigest.isEqual(digest, Arrays.copyOfRange(data, 12, 32))) {
            throw new IOException("Checksum template DEX tidak valid.");
        }
    }

    static final class Policy {
        final byte[] oldPin, newPin;
        Policy(byte[] before, byte[] after) { oldPin = before; newPin = after; }
    }

    static Policy readPolicy(ZipFile zip, String packageName) throws Exception {
        byte[] key = read(zip.getInputStream(zip.getEntry(KEY)), 32);
        byte[] plaintext = null;
        try {
            byte[] blob = read(zip.getInputStream(zip.getEntry(POLICY)), 104);
            if (key.length != 32 || blob.length != 104 || ByteBuffer.wrap(blob).getInt() != 0x58595032) {
                throw new IOException("Data proteksi terenkripsi tidak valid.");
            }
            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(Cipher.DECRYPT_MODE, new SecretKeySpec(key, "AES"),
                    new GCMParameterSpec(128, Arrays.copyOfRange(blob, 4, 16)));
            cipher.updateAAD(("com.xync.guard.v2:" + packageName).getBytes(StandardCharsets.UTF_8));
            plaintext = cipher.doFinal(blob, 16, blob.length - 16);
            ByteBuffer data = ByteBuffer.wrap(plaintext);
            if (plaintext.length != 72 || data.getInt() != 0x58595032 || data.getInt() != 33) {
                throw new IOException("Versi policy tidak didukung.");
            }
            byte[] oldPin = new byte[32], newPin = new byte[32];
            data.get(oldPin); data.get(newPin);
            return new Policy(oldPin, newPin);
        } finally {
            Arrays.fill(key, (byte) 0);
            if (plaintext != null) Arrays.fill(plaintext, (byte) 0);
        }
    }

    private static byte[] createPolicy(byte[] key, String packageName,
                                        byte[] oldPin, byte[] newPin) throws Exception {
        byte[] nonce = new byte[12]; RANDOM.nextBytes(nonce);
        byte[] plaintext = ByteBuffer.allocate(72).putInt(0x58595032).putInt(33).put(oldPin).put(newPin).array();
        try {
            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(Cipher.ENCRYPT_MODE, new SecretKeySpec(key, "AES"), new GCMParameterSpec(128, nonce));
            cipher.updateAAD(("com.xync.guard.v2:" + packageName).getBytes(StandardCharsets.UTF_8));
            byte[] encrypted = cipher.doFinal(plaintext);
            return ByteBuffer.allocate(16 + encrypted.length).putInt(0x58595032).put(nonce).put(encrypted).array();
        } finally { Arrays.fill(plaintext, (byte) 0); }
    }

    private static void verifyOwner(File input, KeystoreHelper.Loaded owner, Policy policy) throws Exception {
        if (owner.privateKey == null || owner.certificate == null
                || !MessageDigest.isEqual(hash(owner.certificate.getEncoded()), policy.newPin)) {
            throw new IOException("Keystore PEMILIK tidak cocok dengan sertifikat proteksi terkini (Android 13+).");
        }
        String type = owner.privateKey.getAlgorithm();
        String algorithm;
        if ("RSA".equalsIgnoreCase(type)) algorithm = "SHA256withRSA";
        else if ("EC".equalsIgnoreCase(type) || "ECDSA".equalsIgnoreCase(type)) algorithm = "SHA256withECDSA";
        else if ("DSA".equalsIgnoreCase(type)) algorithm = "SHA256withDSA";
        else throw new IOException("Algoritma key pemilik belum didukung: " + type);
        byte[] challenge = new byte[32]; RANDOM.nextBytes(challenge);
        java.security.Signature signer = java.security.Signature.getInstance(algorithm);
        signer.initSign(owner.privateKey); signer.update(challenge);
        byte[] proof = signer.sign();
        signer.initVerify(owner.certificate.getPublicKey()); signer.update(challenge);
        if (!signer.verify(proof)) throw new IOException("Private key PEMILIK tidak cocok dengan sertifikat.");
        ApkVerifier.Result verified = new ApkVerifier.Builder(input).setMinCheckedPlatformVersion(36)
                .setMaxCheckedPlatformVersion(36).build().verify();
        if (!verified.isVerified() || verified.getSignerCertificates().size() != 1
                || !MessageDigest.isEqual(hash(verified.getSignerCertificates().get(0).getEncoded()), policy.newPin)) {
            throw new IOException("Signature APK input rusak atau tidak cocok dengan pin proteksi terkini. Gunakan APK terproteksi yang masih valid.");
        }
    }

    private static Policy legacyPolicy(byte[] guard) throws Exception {
        byte[] canonical = guard.clone();
        byte[] oldPin = legacyPin(canonical, "XYNC_CERT_SHA256_OLD_", '1');
        byte[] newPin = legacyPin(canonical, "XYNC_CERT_SHA256_NEW_", '2');
        byte[] sha1 = MessageDigest.getInstance("SHA-1").digest(Arrays.copyOfRange(canonical, 32, canonical.length));
        System.arraycopy(sha1, 0, canonical, 12, 20);
        Adler32 crc = new Adler32(); crc.update(canonical, 12, canonical.length - 12);
        for (int i = 0; i < 4; i++) canonical[8 + i] = (byte) (crc.getValue() >>> (i * 8));
        if (!MessageDigest.isEqual(hash(canonical), fromHex(LEGACY_HASH))) {
            throw new IOException("DEX guard lama tidak dikenal atau digabung dengan kode lain; pembaruan aman ditolak.");
        }
        return new Policy(oldPin, newPin);
    }

    private static byte[] legacyPin(byte[] data, String prefix, char fill) throws IOException {
        byte[] marker = prefix.getBytes(StandardCharsets.UTF_8);
        int found = -1;
        for (int at = 0; at < data.length - marker.length - 64; at++) {
            boolean same = true;
            for (int i = 0; i < marker.length; i++) if (data[at + i] != marker[i]) { same = false; break; }
            if (same) {
                if (found >= 0) throw new IOException("Pin guard lama ganda.");
                found = at + marker.length;
            }
        }
        if (found < 0 || data[found + 64] != 0) throw new IOException("Pin guard lama tidak ditemukan.");
        String hex = new String(data, found, 64, StandardCharsets.US_ASCII);
        byte[] result = fromHex(hex);
        Arrays.fill(data, found, found + 64, (byte) fill);
        return result;
    }

    private static byte[] fromHex(String text) throws IOException {
        if (!text.matches("[0-9a-f]{64}")) throw new IOException("Fingerprint guard tidak valid.");
        byte[] bytes = new byte[32];
        for (int i = 0; i < 32; i++) bytes[i] = (byte) Integer.parseInt(text.substring(i * 2, i * 2 + 2), 16);
        return bytes;
    }

    private static byte[] hash(byte[] input) throws Exception { return MessageDigest.getInstance("SHA-256").digest(input); }

    private static boolean containsBytes(byte[] bytes, byte[] needle) throws IOException {
        return contains(new java.io.ByteArrayInputStream(bytes), needle);
    }

    private static boolean contains(InputStream in, byte[] needle) throws IOException {
        byte[] buffer = new byte[64 * 1024 + needle.length];
        int carry = 0, count;
        while ((count = in.read(buffer, carry, buffer.length - carry)) != -1) {
            int length = carry + count;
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
