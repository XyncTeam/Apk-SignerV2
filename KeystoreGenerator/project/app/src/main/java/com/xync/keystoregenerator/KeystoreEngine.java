package com.xync.keystoregenerator;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataOutputStream;
import java.math.BigInteger;
import java.nio.charset.StandardCharsets;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.KeyStore;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.security.Signature;
import java.security.Provider;
import java.security.spec.ECGenParameterSpec;
import org.spongycastle.jce.provider.BouncyCastleProvider;
import java.security.cert.Certificate;
import java.security.cert.CertificateFactory;
import java.security.cert.X509Certificate;
import java.text.SimpleDateFormat;
import java.util.Arrays;
import java.util.Date;
import java.util.Locale;
import java.util.TimeZone;

public final class KeystoreEngine {
    private KeystoreEngine() {}
    private static final Provider PROVIDER = new BouncyCastleProvider();
    public static byte[] generate(String format, String alias, char[] password, String keyAlg,
                                  String sizeOrCurve, String sigAlg, int years,
                                  String cn, String ou, String org, String city, String state, String country) throws Exception {
        KeyPairGenerator gen = KeyPairGenerator.getInstance(keyAlg, PROVIDER);
        if ("EC".equals(keyAlg)) {
            String curve = "prime256v1".equals(sizeOrCurve) ? "secp256r1" : sizeOrCurve;
            gen.initialize(new ECGenParameterSpec(curve), new SecureRandom());
        } else {
            gen.initialize(Integer.parseInt(sizeOrCurve), new SecureRandom());
        }
        KeyPair pair = gen.generateKeyPair();
        X509Certificate cert = certificate(pair, years, sigAlg, cn, ou, org, city, state, country);
        cert.verify(pair.getPublic(), PROVIDER);
        if ("JKS".equals(format)) return jks(alias, password, pair.getPrivate().getEncoded(), cert);
        if (!"PKCS12".equals(format) && !"BKS".equals(format)) throw new IllegalArgumentException("Format tidak dikenal");
        KeyStore store = KeyStore.getInstance(format, PROVIDER);
        store.load(null, password);
        store.setKeyEntry(alias, pair.getPrivate(), password, new Certificate[]{cert});
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        store.store(out, password);
        return out.toByteArray();
    }
    private static String signatureOid(String sig) {
        switch (sig) {
            case "SHA256withRSA": return "1.2.840.113549.1.1.11";
            case "SHA512withRSA": return "1.2.840.113549.1.1.13";
            case "SHA384withRSA": return "1.2.840.113549.1.1.12";
            case "SHA224withRSA": return "1.2.840.113549.1.1.14";
            case "SHA1withRSA": return "1.2.840.113549.1.1.5";
            case "MD5withRSA": return "1.2.840.113549.1.1.4";
            case "SHA256withECDSA": return "1.2.840.10045.4.3.2";
            case "SHA384withECDSA": return "1.2.840.10045.4.3.3";
            case "SHA512withECDSA": return "1.2.840.10045.4.3.4";
            case "SHA256withDSA": return "2.16.840.1.101.3.4.3.2";
            case "SHA224withDSA": return "2.16.840.1.101.3.4.3.1";
            default: throw new IllegalArgumentException("Signature tidak dikenal");
        }
    }
    private static X509Certificate certificate(KeyPair pair, int years, String sigAlg, String cn, String ou, String org,
                                               String city, String state, String country) throws Exception {
        byte[] name = seq(rdn("2.5.4.3", cn), rdn("2.5.4.11", ou), rdn("2.5.4.10", org),
                rdn("2.5.4.7", city), rdn("2.5.4.8", state), rdn("2.5.4.6", country));
        byte[] alg = sigAlg.endsWith("RSA") ? seq(oid(signatureOid(sigAlg)), tlv(0x05, new byte[0])) : seq(oid(signatureOid(sigAlg)));
        SecureRandom random = new SecureRandom();
        BigInteger serial = new BigInteger(159, random).add(BigInteger.ONE);
        long now = System.currentTimeMillis();
        java.util.Calendar expiry = java.util.Calendar.getInstance(TimeZone.getTimeZone("UTC"));
        expiry.setTimeInMillis(now); expiry.add(java.util.Calendar.YEAR, years);
        byte[] validity = seq(time(new Date(now - 300000L)), time(expiry.getTime()));
        byte[] tbs = seq(tlv(0xa0, integer(BigInteger.valueOf(2))), integer(serial), alg, name, validity, name, pair.getPublic().getEncoded());
        Signature signature = Signature.getInstance(sigAlg, PROVIDER);
        signature.initSign(pair.getPrivate(), random); signature.update(tbs);
        byte[] signed = signature.sign();
        byte[] bits = new byte[signed.length + 1]; System.arraycopy(signed, 0, bits, 1, signed.length);
        return (X509Certificate) CertificateFactory.getInstance("X.509", PROVIDER).generateCertificate(
                new ByteArrayInputStream(seq(tbs, alg, tlv(0x03, bits))));
    }
    private static byte[] time(Date d) {
        java.util.Calendar c = java.util.Calendar.getInstance(TimeZone.getTimeZone("UTC")); c.setTime(d);
        boolean utc = c.get(java.util.Calendar.YEAR) < 2050;
        SimpleDateFormat f = new SimpleDateFormat(utc ? "yyMMddHHmmss'Z'" : "yyyyMMddHHmmss'Z'", Locale.US);
        f.setTimeZone(TimeZone.getTimeZone("UTC"));
        return tlv(utc ? 0x17 : 0x18, f.format(d).getBytes(StandardCharsets.US_ASCII));
    }
    private static byte[] rdn(String oid, String value) {
        if (value == null || value.trim().isEmpty()) return new byte[0];
        return tlv(0x31, seq(oid(oid), tlv("2.5.4.6".equals(oid) ? 0x13 : 0x0c, value.trim().getBytes(StandardCharsets.UTF_8))));
    }
    private static byte[] integer(BigInteger n) { return tlv(0x02, n.toByteArray()); }
    private static byte[] seq(byte[]... parts) { return tlv(0x30, join(parts)); }
    private static byte[] join(byte[]... parts) {
        ByteArrayOutputStream o = new ByteArrayOutputStream();
        for (byte[] p : parts) o.write(p, 0, p.length);
        return o.toByteArray();
    }
    private static byte[] tlv(int tag, byte[] content) {
        ByteArrayOutputStream o = new ByteArrayOutputStream(); o.write(tag);
        int n = content.length;
        if (n < 128) o.write(n); else {
            int count = 0; for (int v = n; v != 0; v >>>= 8) count++;
            o.write(0x80 | count); for (int i = count - 1; i >= 0; i--) o.write((n >>> (8 * i)) & 255);
        }
        o.write(content, 0, content.length); return o.toByteArray();
    }
    private static byte[] oid(String value) {
        String[] a = value.split("\\."); ByteArrayOutputStream o = new ByteArrayOutputStream();
        base128(o, Long.parseLong(a[0]) * 40 + Long.parseLong(a[1]));
        for (int i = 2; i < a.length; i++) base128(o, Long.parseLong(a[i]));
        return tlv(0x06, o.toByteArray());
    }
    private static void base128(ByteArrayOutputStream o, long n) {
        byte[] b = new byte[10]; int p = b.length; b[--p] = (byte)(n & 127);
        while ((n >>>= 7) != 0) b[--p] = (byte)(0x80 | (n & 127));
        o.write(b, p, b.length - p);
    }
    private static byte[] jks(String alias, char[] password, byte[] key, X509Certificate cert) throws Exception {
        byte[] pass = new byte[password.length * 2];
        for (int i = 0; i < password.length; i++) { pass[2*i] = (byte)(password[i] >>> 8); pass[2*i+1] = (byte)password[i]; }
        try {
            SecureRandom random = new SecureRandom(); byte[] seed = new byte[20]; random.nextBytes(seed);
            MessageDigest sha = MessageDigest.getInstance("SHA-1"); byte[] previous = seed;
            byte[] encrypted = new byte[key.length];
            for (int at = 0; at < key.length;) {
                sha.update(pass); byte[] digest = sha.digest(previous); previous = digest;
                for (int j = 0; j < digest.length && at < key.length; j++, at++) encrypted[at] = (byte)(key[at] ^ digest[j]);
            }
            sha.update(pass); byte[] check = sha.digest(key);
            byte[] protectedKey = seq(seq(oid("1.3.6.1.4.1.42.2.17.1.1"), tlv(0x05, new byte[0])), tlv(0x04, join(seed, encrypted, check)));
            ByteArrayOutputStream buffer = new ByteArrayOutputStream(); DataOutputStream data = new DataOutputStream(buffer);
            data.writeInt(0xfeedfeed); data.writeInt(2); data.writeInt(1); data.writeInt(1);
            data.writeUTF(alias.toLowerCase(Locale.ENGLISH)); data.writeLong(System.currentTimeMillis());
            data.writeInt(protectedKey.length); data.write(protectedKey); data.writeInt(1);
            byte[] certBytes = cert.getEncoded(); data.writeUTF("X.509"); data.writeInt(certBytes.length); data.write(certBytes); data.flush();
            byte[] body = buffer.toByteArray(); sha.update(pass); sha.update("Mighty Aphrodite".getBytes(StandardCharsets.UTF_8));
            return join(body, sha.digest(body));
        } finally { Arrays.fill(pass, (byte)0); Arrays.fill(key, (byte)0); }
    }
}
