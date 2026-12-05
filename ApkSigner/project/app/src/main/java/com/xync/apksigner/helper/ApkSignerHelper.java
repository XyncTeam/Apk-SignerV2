package com.xync.apksigner.helper;

import com.android.apksig.ApkSigner;
import com.android.apksig.ApkSigner.SignerConfig;
import com.android.apksig.SigningCertificateLineage;

import java.io.File;
import java.security.PrivateKey;
import java.security.cert.X509Certificate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public final class ApkSignerHelper {

    public static final int MIN_SDK_FOR_ROTATION = 33;
    private static final String SIGNER_NAME = "xync";

    private ApkSignerHelper() {}

    public static SignResult sign(SigningConfig cfg,
                                  PrivateKey privateKey,
                                  X509Certificate cert,
                                  List<X509Certificate> chain) {
        long start = System.currentTimeMillis();
        List<String> schemes = new ArrayList<>();
        File protectedInput = null;

        if (cfg.inputApk == null || !cfg.inputApk.exists()) {
            return SignResult.fail(null, "Input APK tidak ada", 0);
        }
        if (cfg.outputApk == null) {
            return SignResult.fail(null, "Output path null", 0);
        }

        if (cfg.v4 && !cfg.v2 && !cfg.v3 && !cfg.v31) {
            return SignResult.fail(cfg.outputApk,
                    "V4 membutuhkan V2 atau V3. Aktifkan minimal salah satunya.", 0);
        }

        try {
            if (cfg.protectionOwner != null && cfg.guardDexTemplate == null) {
                throw new IllegalArgumentException("Perbarui key proteksi membutuhkan Anti-resign aktif.");
            }
            File parent = cfg.outputApk.getParentFile();
            if (parent != null && !parent.isDirectory()
                    && !parent.mkdirs() && !parent.isDirectory()) {
                throw new java.io.IOException("Tidak bisa membuat folder output: " + parent);
            }
            List<X509Certificate> certChain =
                    (chain != null && !chain.isEmpty())
                            ? chain
                            : Collections.singletonList(cert);

            SignerConfig signer = new SignerConfig.Builder(SIGNER_NAME, privateKey, certChain).build();
            List<SignerConfig> signers = new ArrayList<>();
            signers.add(signer);
            SigningCertificateLineage lineage = null;
            if (cfg.v31) {
                KeystoreHelper.Loaded next = cfg.rotationSigner;
                if (next == null) {
                    throw new IllegalArgumentException("V3.1 membutuhkan keystore lama dan baru.");
                }
                if (java.util.Arrays.equals(cert.getEncoded(), next.certificate.getEncoded())) {
                    throw new IllegalArgumentException("Sertifikat key lama dan baru harus berbeda.");
                }
                SigningCertificateLineage.SignerConfig oldConfig =
                        new SigningCertificateLineage.SignerConfig.Builder(privateKey, cert).build();
                SigningCertificateLineage.SignerConfig newConfig =
                        new SigningCertificateLineage.SignerConfig.Builder(
                                next.privateKey, next.certificate).build();
                SigningCertificateLineage previous = null;
                if (cfg.protectionOwner != null) {
                    try { previous = SigningCertificateLineage.readFromApkFile(cfg.inputApk); }
                    catch (IllegalArgumentException absent) {
                        previous = null;
                    }
                }
                if (previous != null) {
                    KeystoreHelper.Loaded owner = cfg.protectionOwner;
                    if (!previous.isCertificateLatestInLineage(owner.certificate)
                            || !previous.isCertificateInLineage(cert)) {
                        throw new IllegalArgumentException("Rotasi lanjutan membutuhkan pemilik terkini dan keystore utama dari lineage yang sama.");
                    }
                    SigningCertificateLineage.SignerConfig ownerConfig =
                            new SigningCertificateLineage.SignerConfig.Builder(
                                    owner.privateKey, owner.certificate).build();
                    lineage = previous.spawnDescendant(ownerConfig, newConfig);
                } else if (cfg.lineageFile != null && cfg.lineageFile.isFile()) {
                    lineage = SigningCertificateLineage.readFromFile(cfg.lineageFile)
                            .spawnDescendant(oldConfig, newConfig);
                } else {
                    lineage = new SigningCertificateLineage.Builder(oldConfig, newConfig).build();
                }
                signers.add(new SignerConfig.Builder("xync_rotated", next.privateKey,
                        next.chain).build());
            }

            File signingInput = cfg.inputApk;
            if (cfg.guardDexTemplate != null) {
                protectedInput = File.createTempFile("xync_guard_", ".apk", cfg.inputApk.getParentFile());
                AntiResignHelper.prepare(cfg.inputApk, protectedInput, cfg.guardDexTemplate,
                        cert, cfg.v31 ? cfg.rotationSigner.certificate : cert, cfg.protectionOwner);
                signingInput = protectedInput;
            }

            ApkSigner.Builder b = new ApkSigner.Builder(signers)
                    .setInputApk(signingInput)
                    .setOutputApk(cfg.outputApk)
                    .setV1SigningEnabled(cfg.v1)
                    .setV2SigningEnabled(cfg.v2)
                    .setV3SigningEnabled(cfg.v3 || cfg.v31)
                    .setV4SigningEnabled(cfg.v4);

            if (cfg.v1) schemes.add("V1");
            if (cfg.v2) schemes.add("V2");
            if (cfg.v3) schemes.add("V3");

            if (cfg.v31) {
                b.setSigningCertificateLineage(lineage);
                b.setMinSdkVersionForRotation(MIN_SDK_FOR_ROTATION);
                if (!schemes.contains("V3")) schemes.add("V3");
                schemes.add("V3.1 (rotasi Android 13+)");
            }

            File idsig = null;
            if (cfg.v4) {
                idsig = new File(cfg.outputApk.getAbsolutePath() + ".idsig");
                b.setV4SignatureOutputFile(idsig);
            }

            b.build().sign();
            if (cfg.v4) {
                if (!idsig.isFile() || idsig.length() == 0) {
                    throw new java.io.IOException("Signing V4 tidak menghasilkan file .idsig");
                }
                schemes.add("V4");
            }

            if (cfg.guardDexTemplate != null) schemes.add(cfg.protectionOwner == null
                    ? "Anti-resign AES-GCM" : "Perbarui key proteksi + AES-GCM");
            long ms = System.currentTimeMillis() - start;
            return SignResult.ok(cfg.outputApk, idsig, schemes, ms);

        } catch (Throwable t) {
            long ms = System.currentTimeMillis() - start;
            return SignResult.fail(cfg.outputApk, t.getMessage() != null ? t.getMessage() : t.toString(), ms);
        } finally {
            if (protectedInput != null && protectedInput.exists()) protectedInput.delete();
        }
    }
}
