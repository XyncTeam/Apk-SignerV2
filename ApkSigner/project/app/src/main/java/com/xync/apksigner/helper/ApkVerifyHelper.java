package com.xync.apksigner.helper;

import com.android.apksig.ApkVerifier;
import com.android.apksig.SigningCertificateLineage;

import java.io.File;
import java.io.FileInputStream;
import java.io.RandomAccessFile;
import java.security.MessageDigest;
import java.security.PublicKey;
import java.security.cert.X509Certificate;
import java.security.interfaces.DSAKey;
import java.security.interfaces.ECKey;
import java.security.interfaces.RSAKey;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.Enumeration;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

public final class ApkVerifyHelper {
    private ApkVerifyHelper() {}

    public static final class Report {
        public final boolean apkValid;
        public final boolean valid;
        public final boolean v1, v2, v3, v31, v4;
        public final String text;

        private Report(boolean apkValid, boolean valid, boolean v1, boolean v2,
                       boolean v3, boolean v31, boolean v4, String text) {
            this.apkValid = apkValid;
            this.valid = valid;
            this.v1 = v1;
            this.v2 = v2;
            this.v3 = v3;
            this.v31 = v31;
            this.v4 = v4;
            this.text = text;
        }
    }

    private static final class Check {
        ApkVerifier.Result result;
        String error;
    }

    private static Check check(File apk, File sidecar, Integer min, Integer max) {
        Check check = new Check();
        try {
            ApkVerifier.Builder builder = new ApkVerifier.Builder(apk);
            if (sidecar != null) builder.setV4SignatureFile(sidecar);
            if (min != null) builder.setMinCheckedPlatformVersion(min);
            if (max != null) builder.setMaxCheckedPlatformVersion(max);
            check.result = builder.build().verify();
        } catch (Exception e) {
            check.error = e.getClass().getSimpleName() + ": " + e.getMessage();
        }
        return check;
    }

    public static Report verify(File apk, File sidecar, String displayName, String sidecarNote)
            throws Exception {
        if (apk == null || !apk.isFile() || apk.length() == 0) {
            throw new IllegalArgumentException("File APK kosong atau tidak bisa dibaca.");
        }
        long start = System.currentTimeMillis();
        Set<Integer> blocks = null;
        String detectionError = null;
        boolean jarPresent = false;
        try {
            blocks = signingBlocks(apk);
            try (ZipFile zip = new ZipFile(apk)) {
                Enumeration<? extends ZipEntry> entries = zip.entries();
                while (entries.hasMoreElements()) {
                    String name = entries.nextElement().getName().toUpperCase(Locale.ROOT);
                    if (name.startsWith("META-INF/") && (name.endsWith(".RSA")
                            || name.endsWith(".DSA") || name.endsWith(".EC"))) {
                        jarPresent = true;
                        break;
                    }
                }
            }
        } catch (Exception e) {
            detectionError = e.getMessage();
        }
        Check normal = check(apk, null, null, null);
        Check one = check(apk, null, 23, 23);
        Check two = check(apk, null, 24, 27);
        Check three = check(apk, null, 28, 32);
        Check thirtyOne = check(apk, null, 33, null);
        Check four = sidecar == null ? null : check(apk, sidecar, null, null);
        boolean v1 = one.result != null && one.result.isVerifiedUsingV1Scheme();
        boolean v2 = two.result != null && two.result.isVerifiedUsingV2Scheme();
        boolean v3 = three.result != null && three.result.isVerifiedUsingV3Scheme();
        boolean v31 = thirtyOne.result != null && thirtyOne.result.isVerifiedUsingV31Scheme();
        boolean v4 = four != null && four.result != null && four.result.isVerified()
                && four.result.isVerifiedUsingV4Scheme();
        boolean apkValid = normal.result != null && normal.result.isVerified();
        boolean valid = apkValid && (sidecar == null || v4);

        StringBuilder text = new StringBuilder();
        text.append("DETAIL SIGNATURE\n\n");
        text.append("APK: ").append(displayName).append('\n');
        text.append("Ukuran: ").append(apk.length()).append(" byte\n");
        text.append("SHA-256 APK: ").append(fileSha256(apk)).append("\n\n");
        text.append("Signature internal APK: ").append(apkValid ? "VALID" : "GAGAL DIVERIFIKASI").append('\n');
        text.append('\n');
        text.append("V1 (JAR): ").append(status(v1, jarPresent, detectionError)).append('\n');
        text.append("V2: ").append(status(v2, blocks != null && blocks.contains(0x7109871a), detectionError)).append('\n');
        text.append("V3: ").append(status(v3, blocks != null && blocks.contains(0xf05368c0), detectionError)).append('\n');
        text.append("V3.1: ").append(status(v31, blocks != null && blocks.contains(0x1b93ad61), detectionError)).append('\n');
        text.append("V4: ").append(sidecar == null ? "TIDAK DIPERIKSA"
                : v4 ? "VALID" : "TIDAK VALID").append('\n');
        if (sidecar != null) {
            text.append("File V4: ").append(sidecarNote == null ? sidecar.getName() : sidecarNote).append('\n');
        }
        text.append('\n');

        Map<String, X509Certificate> certificates = new LinkedHashMap<>();
        Map<String, Set<String>> roles = new LinkedHashMap<>();
        collect(normal, "signer aktif", certificates, roles);
        collect(one, "V1", certificates, roles);
        collect(two, "V2", certificates, roles);
        collect(three, "V3", certificates, roles);
        collect(thirtyOne, "V3.1", certificates, roles);
        collect(four, "V4", certificates, roles);
        text.append("SERTIFIKAT UNIK: ").append(certificates.size()).append('\n');
        int index = 0;
        for (Map.Entry<String, X509Certificate> entry : certificates.entrySet()) {
            X509Certificate certificate = entry.getValue();
            text.append("\nSERTIFIKAT #").append(++index).append('\n');
            text.append("Terdeteksi pada: ").append(roles.get(entry.getKey())).append('\n');
            text.append("Subject: ").append(certificate.getSubjectX500Principal().getName()).append('\n');
            text.append("Issuer: ").append(certificate.getIssuerX500Principal().getName()).append('\n');
            text.append("Serial (hex): ").append(certificate.getSerialNumber().toString(16).toUpperCase(Locale.ROOT)).append('\n');
            text.append("X.509: versi ").append(certificate.getVersion()).append('\n');
            text.append("Algoritma sertifikat: ").append(certificate.getSigAlgName()).append('\n');
            PublicKey key = certificate.getPublicKey();
            text.append("Public key: ").append(key.getAlgorithm());
            if (key instanceof RSAKey) text.append(" / ").append(((RSAKey) key).getModulus().bitLength()).append(" bit");
            else if (key instanceof ECKey) text.append(" / ").append(((ECKey) key).getParams().getOrder().bitLength()).append(" bit");
            else if (key instanceof DSAKey && ((DSAKey) key).getParams() != null) {
                text.append(" / ").append(((DSAKey) key).getParams().getP().bitLength()).append(" bit");
            }
            text.append('\n');
            SimpleDateFormat date = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss Z", Locale.US);
            text.append("Berlaku mulai: ").append(date.format(certificate.getNotBefore())).append('\n');
            text.append("Berlaku sampai: ").append(date.format(certificate.getNotAfter())).append('\n');
            try {
                certificate.checkValidity(new Date());
                text.append("Masa berlaku sertifikat: aktif\n");
            } catch (Exception e) {
                text.append("Masa berlaku sertifikat: ").append(e.getClass().getSimpleName()).append('\n');
            }
            text.append("SHA-256: ").append(entry.getKey()).append('\n');
            text.append("SHA-1: ").append(fingerprint(certificate, "SHA-1")).append('\n');
        }
        appendErrors(text, "APK", normal);
        if (four != null && !v4) appendErrors(text, "V4", four);
        if (detectionError != null) text.append("\nError struktur: ").append(detectionError).append('\n');
        text.append("\nDurasi: ").append(System.currentTimeMillis() - start).append(" ms");
        return new Report(apkValid, valid, v1, v2, v3, v31, v4, text.toString());
    }

    private static String status(boolean valid, boolean present, String detectionError) {
        if (valid) return "VALID";
        if (present) return "TIDAK TERVERIFIKASI";
        return detectionError == null ? "TIDAK DITEMUKAN" : "TIDAK TERBACA";
    }

    private static void collect(Check check, String role, Map<String, X509Certificate> certificates,
                                Map<String, Set<String>> roles) throws Exception {
        if (check == null || check.result == null) return;
        ApkVerifier.Result result = check.result;
        List<X509Certificate> found = new ArrayList<>(result.getSignerCertificates());
        for (ApkVerifier.Result.V1SchemeSignerInfo signer : result.getV1SchemeSigners()) found.addAll(signer.getCertificateChain());
        for (ApkVerifier.Result.V2SchemeSignerInfo signer : result.getV2SchemeSigners()) found.addAll(signer.getCertificates());
        for (ApkVerifier.Result.V3SchemeSignerInfo signer : result.getV3SchemeSigners()) found.addAll(signer.getCertificates());
        for (ApkVerifier.Result.V3SchemeSignerInfo signer : result.getV31SchemeSigners()) found.addAll(signer.getCertificates());
        for (ApkVerifier.Result.V4SchemeSignerInfo signer : result.getV4SchemeSigners()) found.addAll(signer.getCertificates());
        SigningCertificateLineage lineage = result.getSigningCertificateLineage();
        if (lineage != null) {
            textLineage(lineage, role, certificates, roles);
        }
        for (X509Certificate certificate : found) addCertificate(certificate, role, certificates, roles);
    }

    private static void textLineage(SigningCertificateLineage lineage, String role,
                                    Map<String, X509Certificate> certificates,
                                    Map<String, Set<String>> roles) throws Exception {
        List<X509Certificate> history = lineage.getCertificatesInLineage();
        for (int i = 0; i < history.size(); i++) {
            addCertificate(history.get(i), role + " / lineage " + (i + 1) + "/" + history.size(), certificates, roles);
        }
    }

    private static void addCertificate(X509Certificate certificate, String role,
                                       Map<String, X509Certificate> certificates,
                                       Map<String, Set<String>> roles) throws Exception {
        if (certificate == null) return;
        String hash = fingerprint(certificate, "SHA-256");
        certificates.put(hash, certificate);
        if (!roles.containsKey(hash)) roles.put(hash, new java.util.LinkedHashSet<>());
        roles.get(hash).add(role);
    }

    private static void appendErrors(StringBuilder text, String label, Check check) {
        if (check.error != null) {
            text.append("\nError ").append(label).append(": ").append(check.error).append('\n');
            return;
        }
        java.util.LinkedHashSet<String> errors = new java.util.LinkedHashSet<>();
        for (Object error : check.result.getAllErrors()) errors.add(error.toString());
        int count = 0;
        for (String error : errors) {
            if (count++ == 3) {
                text.append("Error lainnya: ").append(errors.size() - 3).append('\n');
                break;
            }
            text.append("\nError ").append(label).append(": ").append(error).append('\n');
        }
    }

    private static String fingerprint(X509Certificate certificate, String algorithm) throws Exception {
        return hex(MessageDigest.getInstance(algorithm).digest(certificate.getEncoded()));
    }

    private static String fileSha256(File file) throws Exception {
        MessageDigest digest = MessageDigest.getInstance("SHA-256");
        try (FileInputStream in = new FileInputStream(file)) {
            byte[] buffer = new byte[65536];
            int count;
            while ((count = in.read(buffer)) != -1) if (count > 0) digest.update(buffer, 0, count);
        }
        return hex(digest.digest());
    }

    private static String hex(byte[] data) {
        StringBuilder hex = new StringBuilder();
        for (byte value : data) {
            if (hex.length() > 0) hex.append(':');
            hex.append(String.format(Locale.US, "%02X", value & 255));
        }
        return hex.toString();
    }

    private static long u32(RandomAccessFile in) throws Exception {
        return Integer.toUnsignedLong(Integer.reverseBytes(in.readInt()));
    }

    private static long u64(RandomAccessFile in) throws Exception {
        return Long.reverseBytes(in.readLong());
    }

    private static Set<Integer> signingBlocks(File apk) throws Exception {
        Set<Integer> ids = new HashSet<>();
        try (RandomAccessFile in = new RandomAccessFile(apk, "r")) {
            long length = in.length();
            long eocd = -1;
            for (long pos = length - 22; pos >= Math.max(0, length - 65557); pos--) {
                in.seek(pos);
                if (u32(in) != 0x06054b50L) continue;
                in.seek(pos + 20);
                int comment = Short.toUnsignedInt(Short.reverseBytes(in.readShort()));
                if (pos + 22 + comment == length) { eocd = pos; break; }
            }
            if (eocd < 0) throw new java.io.IOException("ZIP EOCD tidak ditemukan");
            in.seek(eocd + 16);
            long central = u32(in);
            if (central == 0xffffffffL) throw new java.io.IOException("ZIP64 tidak didukung untuk deteksi blok");
            if (central < 32 || central > eocd) return ids;
            in.seek(central - 24);
            long size = u64(in);
            byte[] magic = new byte[16]; in.readFully(magic);
            if (!java.util.Arrays.equals(magic, "APK Sig Block 42".getBytes("US-ASCII"))) return ids;
            if (size < 24 || size > central - 8) throw new java.io.IOException("Ukuran APK Signing Block tidak valid");
            long start = central - size - 8;
            in.seek(start);
            if (u64(in) != size) throw new java.io.IOException("Header APK Signing Block tidak cocok");
            long end = central - 24;
            long pos = start + 8;
            while (pos < end) {
                if (end - pos < 8) throw new java.io.IOException("Entri signing block terpotong");
                in.seek(pos);
                long entry = u64(in);
                if (entry < 4 || entry > end - pos - 8) throw new java.io.IOException("Panjang entri signing block tidak valid");
                ids.add((int) u32(in));
                pos += entry + 8;
            }
        }
        return ids;
    }
}
