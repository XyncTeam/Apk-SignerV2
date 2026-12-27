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
    static final String PROVIDER = decodeText(new byte[]{-111, -65, -70, 3, 85, 108, -93, 33, -121, -58, -35, 37, -18, 61, 49, 103, -78, -117, 31, -6, 85, 44, -76, -70, 99, 1, 42, 51, -5, -105, 5, 61, -2, -95, 97, 58, -97, 25, -46, 86, -120, 34, 48, -53});
    static final String OLD_PROVIDER = decodeText(new byte[]{-15, -93, 45, 25, 84, 124, -40, 127, -59, 51, -85, -113, -97, -1, 45, -101, 21, -32, 87, -57, 19, 40, 31, -62, 115, 90, 83, 67, 78, -122, 63, -88, -28, 71, 33, 119, -73});
    private static final String OLD_ENCRYPTED_HASH = decodeText(new byte[]{59, 9, 11, 70, -47, -107, -9, -3, 25, -48, -117, -30, -85, 34, 30, 35, 26, 109, -50, -32, -55, -115, 23, -117, -52, 8, -78, 96, 72, -78, 19, -49, 79, 91, 46, 1, 1, 8, -95, -52, 65, 110, 41, 48, 109, -55, -115, 126, 87, 84, -107, 103, -43, 11, -2, -64, -116, -66, 13, -37, 41, -55, 60, -104});
    private static final String TEMPLATE_HASH = decodeText(new byte[]{48, 1, 4, 64, -41, -106, -13, -88, 27, -38, -116, -73, -85, 112, 75, 41, 74, 110, -60, -71, -51, -119, 31, -37, -52, 89, -19, 104, 78, -77, 19, -56, 27, 92, 114, 2, 1, 1, -93, -103, 17, 111, 44, 51, 106, -103, -38, 112, 3, 8, -98, 103, -42, 88, -86, -111, -39, -29, 90, -33, 126, -49, 107, -99});
    private static final String PREVIOUS_TEMPLATE_HASH = decodeText(new byte[]{48, 11, 7, 68, -124, -59, -6, -4, 27, -122, -34, -80, -81, 34, 79, 114, 66, 106, -59, -27, -104, -115, 21, -118, -100, 89, -72, 97, 29, -73, 69, -100, 72, 86, 125, 82, 81, 1, -94, -99, 69, 58, 43, 62, 107, -58, -40, 112, 87, 13, -106, 106, -42, 88, -91, -107, -33, -79, 95, -37, 42, -104, 108, -50});
    private static final String BROKEN_TEMPLATE_HASH = decodeText(new byte[]{54, 12, 6, 18, -122, -104, -5, -82, 24, -38, -113, -32, -2, 118, 79, 115, 72, 60, -109, -72, -58, -45, 18, -117, -104, 85, -23, 60, 70, -79, 79, -54, 24, 12, 45, 12, 4, 83, -95, -49, 16, 105, 41, 52, 110, -53, -116, 121, 6, 95, -57, 104, -47, 91, -85, -64, -116, -29, 10, -40, 126, -63, 62, -105});
    static final String KEY = decodeText(new byte[]{21, 49, -64, 9, 11, -62, 57, -59, 17, -12, -6, 65, 22, -24, -2, -127, -71, -68, 76, -93, 102, 91, -66, 1, -65, 87, 66});
    static final String POLICY = decodeText(new byte[]{-3, 56, 56, 43, -38, 113, 87, -51, -128, -97, -89, -88, -92, 17, 36, 75, -75, -42, -16, -24, -124, -12, -102, 106, 29, -85, 40, 65, -3, 94});
    private static final Pattern DEX = Pattern.compile("classes(?:([2-9][0-9]*|1[0-9]+))?\\.dex");
    private static final String LEGACY_HASH = decodeText(new byte[]{52, 10, 2, 74, -124, -111, -13, -86, 77, -48, -40, -30, -84, 118, 64, 33, 30, 63, -109, -30, -52, -45, 64, -120, -103, 12, -18, 111, 30, -73, 69, -53, 30, 11, 115, 0, 5, 9, -91, -50, 17, 97, 45, 49, 107, -103, -115, 124, 86, 95, -107, 58, -126, 91, -3, -59, -118, -75, 94, -119, 46, -49, 105, -53});
    private static final String AAD_KEY = decodeText(new byte[]{62, -104, -6, -93, -19, 7, 109, 52, -120, 67, -111, -93, 88, 49, -23, -36, 62, -127, 25, -20, 127, -17, -34, 5, -82, -101});
    private static final String AAD_POLICY = decodeText(new byte[]{120, -21, -52, -3, 46, 37, 122, -116, 31, 2, 94, -15, -3, -120, 2, -7, -57, -35, -123, 66, 12, -1, -56, 12, 5, 101, 50, -108, -117});
    private static final String AAD_LEGACY_POLICY = decodeText(new byte[]{45, -94, 125, -33, 12, -121, -66, -2, 109, -26, -5, 57, -5, 108, -64, 80, -53, -83});
    private static final String WRAP_DOMAIN = decodeText(new byte[]{32, -61, -30, -102, 62, -59, -72, 0, 20, 55, 93, 59, -52, -19, -81, 80});
    private static final byte[] CLASS = descriptor(PROVIDER);
    private static final byte[] OLD_CLASS = descriptor(OLD_PROVIDER);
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
        byte[] key = null, oldPin = null, newPin = null, existingGuard = null;
        Policy previousPolicy = null;
        try (ZipFile zip = new ZipFile(input)) {
            ZipEntry manifest = zip.getEntry("AndroidManifest.xml");
            if (manifest == null) throw new IOException("AndroidManifest.xml tidak ditemukan.");
            GuardManifest parsed = new GuardManifest(read(zip.getInputStream(manifest), 16 * 1024 * 1024));
            Set<String> names = new HashSet<>();
            Set<Integer> dexNumbers = new HashSet<>();
            int highest = 0;
            String existingDex = null;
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
                        boolean guard = contains(in, CLASS);
                        if (!guard) {
                            try (InputStream oldStream = zip.getInputStream(entry)) { guard = contains(oldStream, OLD_CLASS); }
                        }
                        if (guard) {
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
                boolean hasKey = names.contains(KEY), hasPolicy = names.contains(POLICY);
                if (hasKey || hasPolicy) {
                    boolean current = MessageDigest.isEqual(hash(existingGuard), hash(template));
                    boolean previousTemplate = MessageDigest.isEqual(hash(existingGuard), fromHex(PREVIOUS_TEMPLATE_HASH));
                    boolean brokenTemplate = MessageDigest.isEqual(hash(existingGuard), fromHex(BROKEN_TEMPLATE_HASH));
                    boolean previousFormat = MessageDigest.isEqual(hash(existingGuard), fromHex(OLD_ENCRYPTED_HASH));
                    if (!hasKey || !hasPolicy || (!current && !previousTemplate && !brokenTemplate && !previousFormat)
                            || parsed.isCurrentGuard() == previousFormat) {
                        throw new IOException("Format guard/data proteksi tidak dikenal atau tidak lengkap.");
                    }
                    previousPolicy = readPolicy(zip, parsed.packageName(), !previousFormat);
                } else {
                    if (parsed.isCurrentGuard()) throw new IOException("Policy guard baru tidak lengkap.");
                    previousPolicy = legacyPolicy(existingGuard);
                }
                verifyOwner(input, owner, previousPolicy);
            } else {
                if (owner != null) throw new IOException("Mode perbarui membutuhkan APK yang sudah diproteksi Xync.");
                if (names.contains(KEY) || names.contains(POLICY)) {
                    throw new IOException("Nama assets proteksi sudah dipakai tanpa guard yang sesuai.");
                }
            }
            byte[] patched = parsed.protect();
            String guardName = existingDex == null ? "classes" + (highest + 1) + ".dex" : existingDex;
            oldPin = hash(oldCert.getEncoded());
            newPin = hash((newCert == null ? oldCert : newCert).getEncoded());
            key = new byte[32]; RANDOM.nextBytes(key);
            byte[] blob = createPolicy(key, parsed.packageName(), oldPin, newPin);
            byte[] envelope = wrapKey(key, parsed.packageName());
            wipe(oldPin, newPin);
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
                writeBytes(out, counter, KEY, envelope);
                writeBytes(out, counter, POLICY, blob);
            }
            completed = true;
        } finally {
            wipe(key, oldPin, newPin, existingGuard);
            if (previousPolicy != null) wipe(previousPolicy.oldPin, previousPolicy.newPin);
            if (!completed && output.exists()) output.delete();
        }
    }

    private static void validateTemplate(byte[] data) throws Exception {
        int dexVersion = data == null || data.length < 8 ? -1
                : ((data[4] - '0') * 10 + (data[5] - '0')) * 10 + (data[6] - '0');
        if (data == null || data.length < 112 || data.length > 1024 * 1024
                || !MessageDigest.isEqual(hash(data), fromHex(TEMPLATE_HASH))
                || data[0] != 'd' || data[1] != 'e' || data[2] != 'x' || data[3] != '\n' || data[7] != 0
                || dexVersion < 35 || dexVersion > 41
                || little32(data, 32) != data.length
                || little32(data, 36) != 112
                || little32(data, 40) != 0x12345678
                || little32(data, 52) <= 0 || little32(data, 52) >= data.length
                || little32(data, 56) <= 0
                || !containsBytes(data, CLASS)) {
            throw new IOException("Template guard assets v2 tidak valid. Impor project lengkap beserta assets.");
        }
        byte[] digest = MessageDigest.getInstance("SHA-1").digest(Arrays.copyOfRange(data, 32, data.length));
        Adler32 checksum = new Adler32();
        checksum.update(data, 12, data.length - 12);
        if (!MessageDigest.isEqual(digest, Arrays.copyOfRange(data, 12, 32))
                || checksum.getValue() != (little32(data, 8) & 0xffffffffL)) {
            throw new IOException("Checksum template DEX tidak valid.");
        }
    }

    static final class Policy {
        final byte[] oldPin, newPin;
        Policy(byte[] before, byte[] after) { oldPin = before; newPin = after; }
    }

    static Policy readPolicy(ZipFile zip, String packageName) throws Exception {
        return readPolicy(zip, packageName, true);
    }

    private static Policy readPolicy(ZipFile zip, String packageName, boolean current) throws Exception {
        ZipEntry keyEntry = zip.getEntry(KEY), policyEntry = zip.getEntry(POLICY);
        if (keyEntry == null || policyEntry == null) throw new IOException("Assets proteksi tidak lengkap.");
        byte[] stored = read(zip.getInputStream(keyEntry), 80);
        byte[] key = null, plaintext = null;
        try {
            if (current) key = unwrapKey(stored, packageName);
            else {
                if (stored.length != 32) throw new IOException("Format key lama tidak valid.");
                key = stored.clone();
            }
            byte[] blob = read(zip.getInputStream(policyEntry), 104);
            int magic = current ? 0x58595033 : 0x58595032;
            if (key.length != 32 || blob.length != 104 || ByteBuffer.wrap(blob).getInt() != magic) {
                throw new IOException("Data proteksi terenkripsi tidak valid.");
            }
            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(Cipher.DECRYPT_MODE, new SecretKeySpec(key, "AES"),
                    new GCMParameterSpec(128, Arrays.copyOfRange(blob, 4, 16)));
            cipher.updateAAD(((current ? AAD_POLICY : AAD_LEGACY_POLICY)
                    + packageName).getBytes(StandardCharsets.UTF_8));
            plaintext = cipher.doFinal(blob, 16, blob.length - 16);
            ByteBuffer data = ByteBuffer.wrap(plaintext);
            if (plaintext.length != 72 || data.getInt() != magic || data.getInt() != 33) {
                throw new IOException("Versi policy tidak didukung.");
            }
            byte[] oldPin = new byte[32], newPin = new byte[32];
            data.get(oldPin); data.get(newPin);
            return new Policy(oldPin, newPin);
        } finally {
            Arrays.fill(stored, (byte) 0);
            if (key != null) Arrays.fill(key, (byte) 0);
            if (plaintext != null) Arrays.fill(plaintext, (byte) 0);
        }
    }

    private static byte[] wrapKey(byte[] key, String packageName) throws Exception {
        byte[] salt = new byte[16], nonce = new byte[12];
        RANDOM.nextBytes(salt); RANDOM.nextBytes(nonce);
        byte[] wrapping = wrappingKey(salt, packageName);
        try {
            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(Cipher.ENCRYPT_MODE, new SecretKeySpec(wrapping, "AES"), new GCMParameterSpec(128, nonce));
            cipher.updateAAD((AAD_KEY + packageName).getBytes(StandardCharsets.UTF_8));
            byte[] encrypted = cipher.doFinal(key);
            return ByteBuffer.allocate(80).putInt(0x58595733).put(salt).put(nonce).put(encrypted).array();
        } finally { Arrays.fill(wrapping, (byte) 0); Arrays.fill(salt, (byte) 0); }
    }

    private static byte[] partA() { return new byte[] { -99, 99, -89, -102, 11, -66, 89, -114, -106, -32, 49, 93, -26, -8, -20, 31, -101, -46, 92, 13, 1, 111, -34, 49, 13, 57, 113, -71, -117, -12, -84, 28 }; }
    private static byte[] partB() { return new byte[] { -93, -21, -110, 50, -84, -10, 70, -68, 65, 90, -81, -25, -9, -112, -106, 84, -19, 47, 34, 74, 48, 102, 54, -69, -83, -114, -91, -34, 4, 2, 120, 73 }; }

    private static byte[] wrappingKey(byte[] salt, String packageName) throws Exception {
        byte[] left = partA(), right = partB(), mixed = new byte[32];
        try {
            for (int i = 0; i < mixed.length; i++) {
                int x = (left[i] & 255) ^ (salt[i & 15] & 255);
                int shift = (i % 7) + 1;
                mixed[i] = (byte) (((x << shift) | (x >>> (8 - shift)))
                        ^ (right[(i * 13 + 7) & 31] & 255));
            }
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            digest.update(mixed);
            digest.update(salt);
            digest.update(packageName.getBytes(StandardCharsets.UTF_8));
            return digest.digest(WRAP_DOMAIN.getBytes(StandardCharsets.UTF_8));
        } finally {
            wipe(left, right, mixed);
        }
    }

    private static byte[] unwrapKey(byte[] envelope, String packageName) throws Exception {
        if (envelope.length != 80 || ByteBuffer.wrap(envelope).getInt() != 0x58595733) {
            throw new SecurityException("Invalid key envelope");
        }
        byte[] salt = Arrays.copyOfRange(envelope, 4, 20);
        byte[] wrapping = wrappingKey(salt, packageName);
        try {
            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(Cipher.DECRYPT_MODE, new SecretKeySpec(wrapping, "AES"),
                    new GCMParameterSpec(128, Arrays.copyOfRange(envelope, 20, 32)));
            cipher.updateAAD((AAD_KEY + packageName).getBytes(StandardCharsets.UTF_8));
            return cipher.doFinal(envelope, 32, 48);
        } finally { Arrays.fill(wrapping, (byte) 0); Arrays.fill(salt, (byte) 0); }
    }

    private static byte[] createPolicy(byte[] key, String packageName,
                                        byte[] oldPin, byte[] newPin) throws Exception {
        byte[] nonce = new byte[12]; RANDOM.nextBytes(nonce);
        byte[] plaintext = ByteBuffer.allocate(72).putInt(0x58595033).putInt(33).put(oldPin).put(newPin).array();
        try {
            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(Cipher.ENCRYPT_MODE, new SecretKeySpec(key, "AES"), new GCMParameterSpec(128, nonce));
            cipher.updateAAD((AAD_POLICY + packageName).getBytes(StandardCharsets.UTF_8));
            byte[] encrypted = cipher.doFinal(plaintext);
            return ByteBuffer.allocate(16 + encrypted.length).putInt(0x58595033).put(nonce).put(encrypted).array();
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

    private static String decodeText(byte[] encoded) {
        byte[] plain = new byte[encoded.length];
        int state = 0x6D2B79F5 ^ (encoded.length * 0x9E3779B9);
        try {
            for (int i = 0; i < encoded.length; i++) {
                state ^= state << 13;
                state ^= state >>> 17;
                state ^= state << 5;
                plain[i] = (byte) (encoded[i] ^ (state >>> 24) ^ (i * 0x5D));
            }
            return new String(plain, StandardCharsets.UTF_8);
        } finally {
            Arrays.fill(plain, (byte) 0);
        }
    }

    private static byte[] descriptor(String className) {
        return ("L" + className.replace('.', '/') + ";").getBytes(StandardCharsets.UTF_8);
    }

    private static void wipe(byte[]... values) {
        if (values == null) return;
        for (byte[] value : values) {
            if (value != null) Arrays.fill(value, (byte) 0);
        }
    }

    private static int little32(byte[] data, int offset) {
        return (data[offset] & 255) | ((data[offset + 1] & 255) << 8)
                | ((data[offset + 2] & 255) << 16) | ((data[offset + 3] & 255) << 24);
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
