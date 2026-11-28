package com.xync.apksigner.helper;

import org.bouncycastle.asn1.pkcs.EncryptedPrivateKeyInfo;
import org.bouncycastle.asn1.pkcs.PrivateKeyInfo;
import org.bouncycastle.jce.provider.BouncyCastleProvider;

import java.io.ByteArrayInputStream;
import java.io.DataInputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.security.Key;
import java.security.KeyFactory;
import java.security.KeyStore;
import java.security.MessageDigest;
import java.security.PrivateKey;
import java.security.Provider;
import java.security.UnrecoverableKeyException;
import java.security.cert.Certificate;
import java.security.cert.CertificateFactory;
import java.security.cert.X509Certificate;
import java.security.spec.PKCS8EncodedKeySpec;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Enumeration;
import java.util.List;

public final class KeystoreHelper {
    private static final int JKS_MAGIC = 0xFEEDFEED;
    private static final int MAX_FILE_SIZE = 64 * 1024 * 1024;
    private static final String JKS_KEY_PROTECTOR = "1.3.6.1.4.1.42.2.17.1.1";
    private static final byte[] JKS_WHITENER = {
            77, 105, 103, 104, 116, 121, 32, 65, 112, 104, 114, 111, 100, 105, 116, 101
    };
    private static Provider provider;

    private KeystoreHelper() {}

    private static synchronized Provider bc() {
        if (provider == null) provider = new BouncyCastleProvider();
        return provider;
    }

    public static final class Loaded {
        public final PrivateKey privateKey;
        public final X509Certificate certificate;
        public final List<X509Certificate> chain;

        public Loaded(PrivateKey key, X509Certificate certificate,
                      List<X509Certificate> chain) {
            this.privateKey = key;
            this.certificate = certificate;
            this.chain = chain;
        }
    }

    public static Loaded load(File file, String alias, String password) throws Exception {
        return load(file, alias, password, password);
    }

    public static Loaded load(File file, String alias, String storePassword,
                              String keyPassword) throws Exception {
        if (file == null || !file.isFile()) {
            throw new IOException("File keystore tidak ditemukan. Impor dan pilih ulang keystore.");
        }
        if (!file.canRead()) throw new IOException("File keystore tidak bisa dibaca.");
        if (alias == null || alias.isEmpty()) {
            throw new IllegalArgumentException("Alias keystore belum diisi.");
        }
        if (storePassword == null || keyPassword == null) {
            throw new IllegalArgumentException("Password keystore/private key belum diisi.");
        }
        char[] storeChars = storePassword.toCharArray();
        char[] keyChars = keyPassword.toCharArray();
        byte[] data = null;
        try {
            data = readFile(file);

            if (data.length >= 4 && readInt(data, 0) == JKS_MAGIC) {
                return loadJks(data, alias, storeChars, keyChars);
            }
            return loadPkcs12(data, alias, storeChars, keyChars);
        } finally {
            Arrays.fill(storeChars, '\0');
            Arrays.fill(keyChars, '\0');
            if (data != null) Arrays.fill(data, (byte) 0);
        }
    }

    private static byte[] readFile(File file) throws IOException {
        long length = file.length();
        if (length <= 0) throw new IOException("File keystore kosong.");
        if (length > MAX_FILE_SIZE) throw new IOException("File keystore melebihi batas 64 MB.");
        byte[] data = new byte[(int) length];
        try (DataInputStream in = new DataInputStream(new FileInputStream(file))) {
            in.readFully(data);
            if (in.read() != -1) throw new IOException("File berubah saat dibaca. Coba impor ulang.");
        }
        return data;
    }

    private static Loaded loadJks(byte[] data, String alias, char[] storePassword,
                                  char[] keyPassword) throws Exception {
        if (data.length < 32) throw new IOException("File JKS terpotong atau rusak.");
        int payloadSize = data.length - 20;
        byte[] pwBytes = passwordBytes(storePassword);
        byte[] expected = Arrays.copyOfRange(data, payloadSize, data.length);
        byte[] actual = null;
        try {
            MessageDigest sha1 = MessageDigest.getInstance("SHA-1");
            sha1.update(pwBytes);
            sha1.update(JKS_WHITENER);
            sha1.update(data, 0, payloadSize);
            actual = sha1.digest();
            if (!MessageDigest.isEqual(actual, expected)) {
                throw new IOException("Password penyimpanan JKS salah atau integritas file rusak. "
                        + "Gunakan store password, bukan hanya password private key.");
            }
        } finally {
            Arrays.fill(pwBytes, (byte) 0);
            Arrays.fill(expected, (byte) 0);
            if (actual != null) Arrays.fill(actual, (byte) 0);
        }

        byte[] chosenKey = null;
        List<X509Certificate> chosenChain = null;
        byte[] caseKey = null;
        List<X509Certificate> caseChain = null;
        boolean exactFound = false;
        boolean caseFound = false;
        boolean ambiguousCase = false;
        try (DataInputStream in = new DataInputStream(
                new ByteArrayInputStream(data, 0, payloadSize))) {
            if (in.readInt() != JKS_MAGIC) throw new IOException("Header JKS tidak valid.");
            int version = in.readInt();
            if (version != 1 && version != 2) {
                throw new IOException("Versi JKS tidak didukung: " + version);
            }
            int entries = in.readInt();
            if (entries < 0 || entries > in.available() / 14) {
                throw new IOException("Jumlah entri JKS tidak valid.");
            }
            for (int i = 0; i < entries; i++) {
                int tag = in.readInt();
                String name = in.readUTF();
                in.readLong();
                boolean exact = name.equals(alias);
                boolean folded = name.equalsIgnoreCase(alias);
                byte[] key = null;
                List<X509Certificate> chain = null;
                if (tag == 1) {
                    key = readBlock(in);
                    int chainLength = in.readInt();
                    if (chainLength < 0 || chainLength > in.available() / 4) {
                        Arrays.fill(key, (byte) 0);
                        throw new IOException("Panjang certificate chain JKS tidak valid.");
                    }
                    chain = new ArrayList<>();
                    for (int j = 0; j < chainLength; j++) {
                        chain.add(readCertificate(in, version));
                    }
                } else if (tag == 2) {
                    readCertificate(in, version);
                } else {
                    throw new IOException("Tipe entri JKS tidak dikenal: " + tag);
                }
                if (exact) {
                    if (chosenKey != null) Arrays.fill(chosenKey, (byte) 0);
                    chosenKey = key;
                    chosenChain = chain;
                    exactFound = true;
                } else if (folded) {
                    if (caseFound) ambiguousCase = true;
                    caseFound = true;
                    if (caseKey != null) Arrays.fill(caseKey, (byte) 0);
                    caseKey = key;
                    caseChain = chain;
                } else if (key != null) {
                    Arrays.fill(key, (byte) 0);
                }
            }
            if (in.available() != 0) throw new IOException("Struktur file JKS tidak valid.");
            if (!exactFound) {
                if (ambiguousCase) throw new IOException("Alias ambigu. Gunakan huruf besar/kecil yang persis.");
                if (!caseFound) throw new IllegalArgumentException("Alias '" + alias + "' tidak ditemukan.");
                chosenKey = caseKey;
                caseKey = null;
                chosenChain = caseChain;
            }
            if (chosenKey == null) {
                throw new IllegalArgumentException("Alias tersebut hanya sertifikat, bukan private key untuk signing.");
            }
            if (chosenChain == null || chosenChain.isEmpty()) {
                throw new IOException("Private key tidak memiliki certificate chain.");
            }
            PrivateKey privateKey = decryptJksKey(chosenKey, keyPassword);
            return new Loaded(privateKey, chosenChain.get(0), chosenChain);
        } finally {
            if (chosenKey != null) Arrays.fill(chosenKey, (byte) 0);
            if (caseKey != null) Arrays.fill(caseKey, (byte) 0);
        }
    }

    private static X509Certificate readCertificate(DataInputStream in, int version)
            throws Exception {
        String type = version == 2 ? in.readUTF() : "X.509";
        byte[] encoded = readBlock(in);
        Certificate cert = CertificateFactory.getInstance(type)
                .generateCertificate(new ByteArrayInputStream(encoded));
        if (!(cert instanceof X509Certificate)) {
            throw new IOException("Sertifikat signing harus berformat X.509.");
        }
        return (X509Certificate) cert;
    }

    private static byte[] readBlock(DataInputStream in) throws IOException {
        int size = in.readInt();
        if (size <= 0 || size > in.available()) {
            throw new IOException("Data keystore terpotong atau panjang data tidak valid.");
        }
        byte[] block = new byte[size];
        in.readFully(block);
        return block;
    }

    private static PrivateKey decryptJksKey(byte[] encoded, char[] password) throws Exception {
        EncryptedPrivateKeyInfo info = EncryptedPrivateKeyInfo.getInstance(encoded);
        if (!JKS_KEY_PROTECTOR.equals(info.getEncryptionAlgorithm().getAlgorithm().getId())) {
            throw new IOException("Algoritma proteksi private key JKS tidak didukung.");
        }
        byte[] protectedKey = info.getEncryptedData();
        if (protectedKey.length <= 40) throw new IOException("Private key JKS rusak.");
        byte[] pw = passwordBytes(password);
        byte[] plain = new byte[protectedKey.length - 40];
        byte[] previous = Arrays.copyOfRange(protectedKey, 0, 20);
        byte[] expected = null;
        byte[] actual = null;
        try {
            MessageDigest sha1 = MessageDigest.getInstance("SHA-1");
            int offset = 0;
            while (offset < plain.length) {
                sha1.update(pw);
                sha1.update(previous);
                byte[] next = sha1.digest();
                Arrays.fill(previous, (byte) 0);
                previous = next;
                int count = Math.min(previous.length, plain.length - offset);
                for (int i = 0; i < count; i++) {
                    plain[offset + i] = (byte) (protectedKey[20 + offset + i] ^ previous[i]);
                }
                offset += count;
            }
            sha1.update(pw);
            actual = sha1.digest(plain);
            expected = Arrays.copyOfRange(protectedKey, protectedKey.length - 20, protectedKey.length);
            if (!MessageDigest.isEqual(actual, expected)) {
                throw new UnrecoverableKeyException("Password private key JKS berbeda/salah. "
                        + "Password penyimpanan sudah benar; gunakan password private key yang sesuai.");
            }
            String oid = PrivateKeyInfo.getInstance(plain).getPrivateKeyAlgorithm().getAlgorithm().getId();
            return KeyFactory.getInstance(oid, bc()).generatePrivate(new PKCS8EncodedKeySpec(plain));
        } finally {
            Arrays.fill(pw, (byte) 0);
            Arrays.fill(plain, (byte) 0);
            Arrays.fill(previous, (byte) 0);
            Arrays.fill(protectedKey, (byte) 0);
            if (actual != null) Arrays.fill(actual, (byte) 0);
            if (expected != null) Arrays.fill(expected, (byte) 0);
        }
    }

    private static Loaded loadPkcs12(byte[] data, String alias, char[] storePassword,
                                     char[] keyPassword) throws Exception {
        KeyStore store = null;
        Exception firstFailure = null;

        for (int attempt = 0; attempt < 2; attempt++) {
            try (InputStream in = new ByteArrayInputStream(data)) {
                KeyStore candidate = attempt == 0
                        ? KeyStore.getInstance("PKCS12", bc()) : KeyStore.getInstance("PKCS12");
                candidate.load(in, storePassword);
                store = candidate;
                break;
            } catch (Exception e) {
                if (firstFailure == null) firstFailure = e;
                else firstFailure.addSuppressed(e);
            }
        }
        if (store == null) {
            throw new IOException("Tidak bisa membuka PKCS12: password penyimpanan salah, "
                    + "file rusak/bukan JKS atau PKCS12, atau algoritma tidak didukung.", firstFailure);
        }
        String resolved = resolveAlias(store, alias);
        if (!store.isKeyEntry(resolved)) {
            throw new IllegalArgumentException("Alias tersebut bukan entri private key untuk signing.");
        }
        Key key;
        try {
            key = store.getKey(resolved, keyPassword);
        } catch (UnrecoverableKeyException e) {
            throw new UnrecoverableKeyException("Password private key salah/berbeda dari password penyimpanan.");
        }
        if (!(key instanceof PrivateKey)) {
            throw new IOException("Alias tersebut tidak memiliki private key.");
        }
        Certificate[] certificates = store.getCertificateChain(resolved);
        if (certificates == null || certificates.length == 0) {
            Certificate single = store.getCertificate(resolved);
            if (single == null) throw new IOException("Sertifikat untuk private key tidak ditemukan.");
            certificates = new Certificate[]{single};
        }
        List<X509Certificate> chain = new ArrayList<>();
        for (Certificate certificate : certificates) {
            if (!(certificate instanceof X509Certificate)) {
                throw new IOException("Certificate chain bukan X.509.");
            }
            chain.add((X509Certificate) certificate);
        }
        return new Loaded((PrivateKey) key, chain.get(0), chain);
    }

    private static String resolveAlias(KeyStore store, String requested) throws Exception {
        if (store.containsAlias(requested)) return requested;
        String match = null;
        Enumeration<String> aliases = store.aliases();
        while (aliases.hasMoreElements()) {
            String current = aliases.nextElement();
            if (current.equalsIgnoreCase(requested)) {
                if (match != null) throw new IllegalArgumentException("Alias ambigu. Gunakan nama alias yang persis.");
                match = current;
            }
        }
        if (match == null) throw new IllegalArgumentException("Alias '" + requested + "' tidak ditemukan.");
        return match;
    }

    private static byte[] passwordBytes(char[] password) {
        byte[] bytes = new byte[password.length * 2];
        for (int i = 0; i < password.length; i++) {
            bytes[i * 2] = (byte) (password[i] >>> 8);
            bytes[i * 2 + 1] = (byte) password[i];
        }
        return bytes;
    }

    private static int readInt(byte[] data, int offset) {
        return ((data[offset] & 255) << 24) | ((data[offset + 1] & 255) << 16)
                | ((data[offset + 2] & 255) << 8) | (data[offset + 3] & 255);
    }
}
