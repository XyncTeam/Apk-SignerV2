<p align="center">
  <img src=".github/assets/apksigner.svg" width="112" alt="Logo Xync APK Signer" />
</p>

<h1 align="center">Xync APK Signer V2</h1>

<p align="center">Sign APK, rotasi key, dan cek signature langsung dari HP.</p>

<p align="center">
  <a href="https://github.com/XyncTeam/Apk-SignerV2/releases/tag/Release"><img src="https://img.shields.io/badge/ApkSigner-1.1.9-6C63E8?style=flat-square" alt="ApkSigner 1.1.9" /></a>
  <a href="https://github.com/XyncTeam/Apk-SignerV2/releases/tag/KeystoreGen"><img src="https://img.shields.io/badge/KeyGen-1.1.1-2BAA94?style=flat-square" alt="KeyGen 1.1.1" /></a>
  <a href="https://developer.android.com/about/versions/11"><img src="https://img.shields.io/badge/Android-11%2B-3DDC84?style=flat-square&amp;logo=android&amp;logoColor=white" alt="Android 11 atau lebih baru" /></a>
  <a href="https://github.com/tyron12233/CodeAssist"><img src="https://img.shields.io/badge/Built%20with-CodeAssist-3979C6?style=flat-square" alt="Built with CodeAssist" /></a>
  <a href="LICENSE"><img src="https://img.shields.io/badge/License-Apache%202.0-DB8B45?style=flat-square" alt="License Apache 2.0" /></a>
</p>

<p align="center"><strong>Bahasa Indonesia</strong> · <a href="README.en.md">English</a></p>

---

## ApkSigner

**Xync APK Signer V2** itu aplikasi Android buat nandatanganin APK sekaligus ngecek signature APK lain. Mau pakai keystore sendiri, rotasi dari key lama ke key baru, atau sekadar lihat fingerprint sertifikat? Semua bisa dari HP, tanpa root.

Semua proses signing dan verifikasi dikerjain langsung di perangkat. Project ini dibangun pakai **Java** dengan format project native **CodeAssist**.

## Download

Rilis ApkSigner: **1.1.9** — pembaruan ikon dan dukungan impor keystore dari KeyGen.

- **[Download APK 1.1.9](https://github.com/XyncTeam/Apk-SignerV2/releases/download/Release/Apk.Signer_1.1.9.Release.apk)** — buat langsung dipakai.
- **[Download project CodeAssist 1.1.9](https://github.com/XyncTeam/Apk-SignerV2/releases/download/Release/apksigner-1-1-9.caproj)** — buat diimpor dan dioprek.
- **[Semua rilis](https://github.com/XyncTeam/Apk-SignerV2/releases)** — lihat catatan dan file rilis.

**Minimal Android 11 / API 30.** Source ApkSigner di `ApkSigner/project/` saat ini mencantumkan versi **1.1.9**.

## Bisa ngapain aja

| Fitur | Detail |
| --- | --- |
| Sign APK | Pilih skema V1, V2, V3, V3.1, dan V4 sesuai kebutuhan. |
| Keystore sendiri | Impor file `.jks` atau `.p12`. |
| Daftar keystore | Pilih atau hapus key lewat dialog, maksimal 10 item per halaman pakai tombol Prev/Next. |
| Rotasi key V3.1 | Input key lama dan key baru, masing-masing pakai alias dan password sendiri. |
| Password key terpisah | Pas rotasi, ada kolom opsional kalau password private key beda dari password keystore. |
| Cek signature | Periksa V1, V2, V3, V3.1, dan V4 kalau file pendampingnya tersedia. |
| Detail sertifikat | Lihat subject, issuer, serial, algoritma, masa berlaku, fingerprint SHA-256/SHA-1, plus riwayat rotasi kalau ada. |
| Deteksi file V4 | Cari `.idsig`/`.idsign` di folder APK yang bisa diakses, atau pilih manual kalau perlu. |
| Tampilan | Material 3, animasi centang, dan status bawah yang auto-hilang sekitar 3 detik. |
| Impor dari KeyGen | Terima keystore langsung dari KeyGen yang kompatibel dan ditandatangani dengan key aplikasi yang sama. |

## Keystore Generator

<img src=".github/assets/keystore-generator.svg" width="88" alt="Logo Xync KeyGen" />

**Xync KeyGen** adalah aplikasi pendamping terpisah buat bikin keystore langsung di Android. Source CodeAssist-nya ada di [`KeystoreGenerator/project/`](KeystoreGenerator/project/), dengan versi **1.1.1 Release** di konfigurasi project.

- **[Download Keystore Generator 1.1.1](https://github.com/XyncTeam/Apk-SignerV2/releases/download/KeystoreGen/Keystore.Generator_1.1.1.Release.apk)** — APK siap dipakai.
- **[Download project CodeAssist KeyGen 1.1.1](https://github.com/XyncTeam/Apk-SignerV2/releases/download/KeystoreGen/keystore-generator-1-1-1.caproj)** — arsip buat diimpor.
- **[Lihat rilis KeyGen](https://github.com/XyncTeam/Apk-SignerV2/releases/tag/KeystoreGen)** — detail dan file rilis.

KeyGen menyediakan format JKS, PKCS12 (`.p12` / `.pfx`), dan BKS, dengan pilihan RSA, EC, atau DSA. Saat membuat key:

- Kalau ApkSigner terpasang, pilih **penyimpanan lokal** atau **ApkSigner**. Kalau nggak terpasang, hasilnya langsung disimpan lokal di `/storage/emulated/0/Xync KeyGen/` setelah izin akses semua file diberikan.
- Pengiriman langsung butuh ApkSigner yang mendukung impor dan kedua aplikasi ditandatangani dengan **key signing aplikasi yang sama**. Ini beda dari key baru yang dibuat di KeyGen.
- ApkSigner menerima `.jks` dan `.p12`. Kalau pilih `.pfx` buat dikirim, KeyGen mengirimnya sebagai `.p12`, BKS cuma bisa disimpan ke lokal.
- Pilihan ApkSigner menyimpan key di folder milik aplikasi ApkSigner, **bukan sekaligus membuat salinan lokal**.

## Cara sign APK

1. Buka aplikasinya. Kalau diminta, izinkan **akses semua file** biar hasilnya bisa disimpan ke penyimpanan bersama.
2. Pilih APK yang mau di-sign.
3. Impor keystore `.jks` / `.p12`, atau pilih dari daftar keystore tersimpan.
4. Isi alias dan password yang sesuai.
5. Pilih skema signing, lalu tekan **Sign APK**.
6. Cek hasilnya di folder output.

**V4 butuh V2 atau V3 aktif.** File V4 disimpan terpisah dari APK, bukan dimasukin ke dalam APK.

### Mau rotasi key V3.1?

1. Aktifin **V3.1**.
2. Pakai input keystore utama buat **key lama**.
3. Pilih **key baru**, lalu isi alias dan password-nya.
4. Kalau password private key beda, isi kolom password key yang opsional.
5. Jalanin signing. Aplikasi bakal bikin lineage dari key lama ke key baru.

Rotasi ditargetin mulai **Android 13 / API 33**. Key baru dipakai mulai versi tersebut; versi Android sebelumnya yang didukung APK tetap pakai key lama lewat skema yang sesuai.

## Cara cek signature APK

1. Tekan **Cek Signature APK · V1–V4**.
2. Pilih APK yang mau dicek.
3. Baca status skema, detail sertifikat, dan fingerprint di dialog hasil. Tombol **Salin** bisa dipakai buat nyalin laporan.
4. Kalau file V4 ada di folder yang bisa diakses, aplikasi bakal nyoba nemuin otomatis. Kalau provider membatasi akses folder, pakai **Pilih .idsig**.

Tanpa file pendamping, V1/V2/V3/V3.1 tetap diperiksa. **V4 ditandai tidak diperiksa**, bukan langsung dianggap gagal. Signature yang valid juga bukan jaminan APK aman atau berasal dari pengembang yang kamu percaya.

## Hasilnya disimpan di mana?

**Tanpa V4:**

```text
/storage/emulated/0/Xync ApkSigner/
└── nama_signed.apk
```

**Dengan V4:**

```text
/storage/emulated/0/Xync ApkSigner/V4_Signed/
├── nama_signed.apk
└── nama_signed.apk.idsig
```

Kalau nama file udah dipakai, aplikasi nambahin nomor biar hasil sebelumnya nggak ketimpa. Lokasi di atas cuma contoh buat penyimpanan utama pengguna Android.

## Mau build sendiri?

### Lewat file project rilis

Download arsip project dari [Releases](https://github.com/XyncTeam/Apk-SignerV2/releases), lalu impor lewat fitur import project CodeAssist. Paketnya pakai format `.caproj` / `.caproj.zip`.

Konfigurasi build saat ini:

| Komponen | Versi |
| --- | --- |
| Java language level | 11 |
| compileSdk / targetSdk | 36 / 36 |
| minSdk | 30 |
| Android apksig | 8.7.2 |
| Material Components | 1.14.0, pakai tema Material 3 |
| Bouncy Castle | 1.78.1 |

Ini **bukan project Gradle standar**: repo saat ini pakai `module.toml` dan nggak nyertain Gradle Wrapper. Jadi, jangan langsung ngandelin `./gradlew` atau workflow Android Studio tanpa adaptasi konfigurasi build.

ZIP dari tombol **Code → Download ZIP** bukan otomatis arsip `.caproj`; ekstrak dulu, lalu buka `ApkSigner/project/` atau `KeystoreGenerator/project/` sesuai aplikasi yang mau dioprek.

## Kalau ada kendala

| Kendala | Coba ini |
| --- | --- |
| Output nggak bisa ditulis | Cek izin akses semua file dan ketersediaan penyimpanan. |
| Pengiriman KeyGen ke ApkSigner gagal | Update kedua app dan pastikan keduanya ditandatangani pakai key signing aplikasi yang sama. ApkSigner belum mendukung BKS. |
| Keystore gagal dibuka | Cek file, alias, password keystore, dan password private key. Password store sama key bisa beda. |
| V4 belum diperiksa | Pastiin `.idsig` yang cocok tersedia, atau pilih manual dari dialog hasil. |
| APK nggak bisa meng-update aplikasi lama | Pastiin signing identity cocok atau rotasinya memang mendukung jalur update tersebut. |
| D8 ngeluh soal `nest mates` / `project-changed.jar` | Hentikan build, clean project atau hapus **`ApkSigner/project/app/build/`** dari root repo, lalu buka ulang project dan build lagi. Jangan hapus `src/`. |

## Struktur singkat

```text
Apk-SignerV2/
├── .github/assets/
│   ├── apksigner.svg
│   └── keystore-generator.svg
├── ApkSigner/
│   └── project/
│       └── app/
│           ├── module.toml
│           └── src/main/
├── KeystoreGenerator/
│   └── project/
│       └── app/
│           ├── module.toml
│           └── src/main/
├── LICENSE
├── README.md
└── README.en.md
```

## Kontribusi & laporan bug

Ada bug atau ide fitur? [Buka issue](https://github.com/XyncTeam/Apk-SignerV2/issues) atau kirim pull request. Biar gampang dicek, sertakan versi aplikasi, versi Android, langkah reproduksi, dan pesan error yang relevan. Kalau perlu log, bersihin dulu data sensitifnya.

## Lisensi

Project ini pakai **[Apache License 2.0](LICENSE)**. Dependency pihak ketiga tetap ikut lisensi masing-masing.

Created By **[XyncTeam](https://github.com/XyncTeam)**.
