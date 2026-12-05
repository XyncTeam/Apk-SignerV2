<p align="center">
  <img src=".github/assets/apksigner.svg" width="112" alt="Logo Xync APK Signer" />
</p>

<h1 align="center">Xync APK Signer V2</h1>

<p align="center">Sign APK, rotasi key, cek signature — langsung dari HP, nggak perlu PC segala.</p>

<p align="center">
  <a href="https://github.com/XyncTeam/Apk-SignerV2/releases/tag/Beta"><img src="https://img.shields.io/badge/ApkSigner-1.2.5%20Beta-6C63E8?style=flat-square" /></a>
  <a href="https://github.com/XyncTeam/Apk-SignerV2/releases/tag/KeystoreGen"><img src="https://img.shields.io/badge/KeyGen-1.1.1-2BAA94?style=flat-square" /></a>
  <a href="https://developer.android.com/about/versions/11"><img src="https://img.shields.io/badge/Android-11%2B-3DDC84?style=flat-square&logo=android&logoColor=white" /></a>
  <a href="https://github.com/tyron12233/CodeAssist"><img src="https://img.shields.io/badge/Built%20with-CodeAssist-3979C6?style=flat-square" /></a>
  <a href="LICENSE"><img src="https://img.shields.io/badge/License-Apache%202.0-DB8B45?style=flat-square" /></a>
</p>

<p align="center"><strong>Bahasa Indonesia</strong> · <a href="README.en.md">English</a></p>

---

## ApkSigner

**Xync APK Signer V2** itu aplikasi Android buat nge-sign APK sekaligus ngecek signature APK lain. Mau pakai keystore sendiri, rotasi dari key lama ke key baru, atau cuma pengen liat fingerprint sertifikat? Semua bisa langsung dari HP, tanpa root, tanpa ribet.

Semua proses signing dan verifikasi jalan di perangkat lu sendiri. Dibangun pakai **Java** dengan format project native **CodeAssist**.

## Download

Versi sekarang: **1.2.5 Beta** — fitur **anti-resign** sekarang bisa diperbarui ke key baru, asal lu bisa buktiin lu emang pemilik key-nya. Data pin proteksinya juga udah pakai enkripsi **AES-256-GCM** di assets.

> Ini masih **Beta** ya, bukan versi stabil. Fitur proteksinya masih dikembangin dan belum tentu cocok buat semua APK. Jangan expect sempurna.

- **[Download APK 1.2.5 Beta](https://github.com/XyncTeam/Apk-SignerV2/releases/download/Beta/Apk.Signer_1.2.5.Beta.apk)** — langsung install dan pakai.
- **[Download project CodeAssist 1.2.5 Beta](https://github.com/XyncTeam/Apk-SignerV2/releases/download/Beta/apksigner-1-2-5-beta-2.caproj)** — buat yang mau ngoprek sendiri.
- **[Semua rilis](https://github.com/XyncTeam/Apk-SignerV2/releases)** — lihat catatan dan file rilis lengkapnya.

**Minimal Android 11 / API 30.** Source ApkSigner ada di `ApkSigner/project/`, versi saat ini **1.2.5 Beta**.

## Fiturnya apa aja sih?

| Fitur | Penjelasan |
| --- | --- |
| Sign APK | Pilih skema V1, V2, V3, V3.1, atau V4 sesuai kebutuhan lu. |
| Keystore sendiri | Import file `.jks` atau `.p12` punya lu sendiri. |
| Daftar keystore | Pilih atau hapus key lewat dialog, maks 10 item per halaman ada tombol Prev/Next-nya. |
| Rotasi key V3.1 | Masukin key lama dan key baru, masing-masing punya alias dan password sendiri. |
| Password key terpisah | Pas rotasi, ada kolom opsional kalau password private key-nya beda dari password keystore. |
| Cek signature | Periksa V1, V2, V3, V3.1, dan V4 selama file pendampingnya ada. |
| Detail sertifikat | Lihat subject, issuer, serial, algoritma, masa berlaku, fingerprint SHA-256/SHA-1, plus riwayat rotasi kalau ada. |
| Deteksi file V4 | Nyari `.idsig`/`.idsign` otomatis di folder APK, atau lu bisa pilih manual kalau perlu. |
| Anti-resign · Beta | Nyisipin guard ke APK output biar nggak bisa di-resign sembarangan pakai sertifikat lain. |
| Perbarui key proteksi | Sign ulang APK terproteksi ke key baru setelah key pemilik dan signature APK input lolos validasi, tanpa numpuk guard. |
| Policy terenkripsi | Pin sertifikat disimpan pakai AES-256-GCM, key AES dan nonce-nya acak tiap output. Ini obfuscation, bukan proteksi mutlak ya. |
| Tampilan | Material 3 dan status bawah yang otomatis hilang sekitar 3 detik. |
| Import dari KeyGen | Terima keystore langsung dari KeyGen yang kompatibel dan ditandatangani pakai key aplikasi yang sama. |

## Keystore Generator

<img src=".github/assets/keystore-generator.svg" width="88" alt="Logo Xync KeyGen" />

**Xync KeyGen** itu aplikasi pendamping yang berdiri sendiri, khusus buat bikin keystore langsung di Android. Source-nya ada di [`KeystoreGenerator/project/`](KeystoreGenerator/project/), versi **1.1.1 Release**.

- **[Download Keystore Generator 1.1.1](https://github.com/XyncTeam/Apk-SignerV2/releases/download/KeystoreGen/Keystore.Generator_1.1.1.Release.apk)** — langsung pakai.
- **[Download project CodeAssist KeyGen 1.1.1](https://github.com/XyncTeam/Apk-SignerV2/releases/download/KeystoreGen/keystore-generator-1-1-1.caproj)** — buat yang mau ngoprek.
- **[Lihat rilis KeyGen](https://github.com/XyncTeam/Apk-SignerV2/releases/tag/KeystoreGen)** — detail dan file rilis.

KeyGen support format JKS, PKCS12 (`.p12` / `.pfx`), dan BKS, dengan pilihan RSA, EC, atau DSA. Waktu bikin key:

- Kalau ApkSigner udah keinstall, lu bisa pilih **simpan lokal** atau **kirim langsung ke ApkSigner**. Kalau belum keinstall, hasilnya disimpen lokal di `/storage/emulated/0/Xync KeyGen/` setelah lu kasih izin akses semua file.
- Pengiriman langsung butuh ApkSigner yang support import, dan **kedua app harus ditandatangani pakai key signing yang sama**. Ini beda dari key baru yang lu buat di KeyGen.
- ApkSigner nerima `.jks` dan `.p12`. Kalau lu pilih `.pfx` buat dikirim, KeyGen otomatis ngirimnnya sebagai `.p12`. BKS cuma bisa disimpen lokal.
- Kalau lu pilih simpan ke ApkSigner, key-nya nyimpen di folder milik ApkSigner, **bukan sekaligus bikin salinan lokal**.

## Cara sign APK

1. Buka app-nya. Kalau diminta, kasih izin **akses semua file** biar hasil signing bisa disimpen ke penyimpanan bersama.
2. Pilih APK yang mau di-sign.
3. Import keystore `.jks` / `.p12`, atau pilih dari daftar keystore yang udah tersimpan.
4. Isi alias dan password yang sesuai.
5. Pilih skema signing yang lu butuhin.
6. Kalau mau pakai proteksi anti-resign, aktifin **Anti-resign** dan baca dialog Beta-nya dulu. Ini opsional dan default-nya OFF.
7. Tekan **Sign APK**, terus cek hasilnya di folder output.

**V4 butuh V2 atau V3 aktif.** File V4 disimpen terpisah dari APK, bukan dimasukin ke dalem APK.

### Mau rotasi key V3.1?

1. Aktifin **V3.1**.
2. Pakai input keystore utama buat **key lama**.
3. Pilih **key baru**, isi alias dan password-nya.
4. Kalau password private key-nya beda, isi kolom password key yang opsional.
5. Jalanin signing. App bakal otomatis bikin lineage dari key lama ke key baru.

Rotasi ini targetnya mulai **Android 13 / API 33**. Key baru dipake mulai versi tersebut; Android versi lama yang didukung APK tetap pakai key lama lewat skema yang sesuai.

## Proteksi anti-resign · Beta

Mau APK hasil signing lu nggak bisa dibuka setelah di-resign pakai sertifikat lain? Aktifin **Anti-resign** sebelum sign. App bakal nyisipin provider startup dan DEX guard ke APK output, terus nge-pin **fingerprint SHA-256 sertifikat** dari keystore yang lu pilih. Private key lu **nggak dimasukin ke APK** kok, tenang.

### Pasang proteksi pertama kali

1. Pilih **APK asli yang belum punya proteksi Xync Anti-Resign**.
2. Pilih keystore, isi alias/password, atur skema signing.
3. Aktifin **Anti-resign**.
4. Baca dialog Beta-nya, terus pilih **Mengerti** buat lanjut. Kalau lu pilih **Batal** atau nutup dialog tanpa setuju, switch balik ke OFF otomatis.
5. Biarin **Perbarui key proteksi APK ini** nggak dicentang kalau input-nya APK asli yang belum ada guard-nya. Sign seperti biasa, terus instal dan uji hasilnya dulu sebelum disebarkan.

Pesan yang muncul waktu proteksi diaktifin:

> Fitur ini masih beta, jadi belum sempurna dan di beberapa apk kadang work kadang juga gagal, saya sebagai developer masih mengembangkan proyek ini, jadi mohon bersabar

### Apa yang bakal terjadi

| Kondisi APK | Perilaku guard |
| --- | --- |
| Sertifikat aktif cocok sama pin | Guard ngizinin startup. APK tetap harus kompatibel sama modifikasinya. |
| Di-resign pakai sertifikat lain, guard masih utuh | Startup ditolak; app nggak bisa dibuka normal. Android belum tentu nampilin dialog force close. |
| Pakai rotasi V3.1 | Key lama dicek sebelum API 33, key baru mulai API 33. |
| Anti-resign OFF di APK asli | Signing biasa, nggak ada guard yang ditambah. |

### Mau pindah key tanpa balik ke APK asli?

Bisa, selama APK terproteksinya masih valid dan lu masih punya **private key pemilik terkini**. Contoh: APK sekarang diproteksi key **A**, mau dipindah ke **B**:

1. Pilih APK terproteksi A yang masih utuh — bukan hasil resign beda key yang guard-nya udah nolak startup.
2. Di **keystore utama**, pilih **B** beserta alias/password-nya. Ini key buat hasil signing biasa.
3. Aktifin **Anti-resign**, setujui dialog Beta, lalu centang **Perbarui key proteksi APK ini**.
4. Di bagian **KEY PEMILIK**, pilih keystore **A** dari file atau daftar tersimpan. Isi alias, password keystore, dan password private key kalau beda.
5. Sign. Guard lama bakal diganti, bukan ditumpuk.

### Kalau sekalian rotasi V3.1?

Buat APK terproteksi yang mau diperbarui, tetap aktifin **Anti-resign** dan **Perbarui key proteksi APK ini**, terus bedain fungsi tiap key:

| Skenario | Keystore utama / key lama | Key baru di bagian V3.1 | KEY PEMILIK |
| --- | --- | --- | --- |
| Rotasi pertama A → B dari APK terproteksi A | A | B | A |
| Lanjut A → B ke C, sambil nahan A buat Android lama | A | C | B |

Di contoh kedua, lineage diterusin jadi **A → B → C**. Key pemilik ngikutin sertifikat terakhir yang berlaku di Android 13+, bukan key historis lama. Pin guard ngikutin hasilnya: A sebelum API 33, C mulai API 33. **V4 juga tetap butuh V2 atau V3**, bukan skema yang bisa berdiri sendiri.

### Pin proteksinya disimpan di mana?

Guard baru nggak lagi nulis fingerprint spesifik APK sebagai string langsung di DEX. Pin disimpen dalam policy **AES-256-GCM**, dengan key AES 32 byte dan nonce 12 byte yang diacak tiap kali proteksi dibuat atau diperbarui:

```text
assets/xync_protect/
├── key.bin
└── policy.bin
```

Ciphertext-nya diiket ke nama package lewat AAD. Kalau datanya hilang, rusak, atau gagal autentikasi, guard langsung nolak startup. **Key AES ini bukan private key signing lu** — private key dan password signing lu nggak masuk ke output.

Tapi jangan salah paham: karena key AES ikut ada di APK, orang yang ngebongkar APK masih bisa mendekripsi atau bikin ulang policy. Ini **obfuscation**, bukan tempat nyimpen rahasia yang beneran aman. Sertifikat Android sendiri juga publik dan fingerprint-nya bisa dihitung dari signature APK.

**Batas dukungan Beta:** APK tunggal/standalone, satu process, punya `classes.dex` dengan urutan DEX lengkap, dan minSdk APK **21+**. Ini syarat APK yang diproses, **bukan** penurunan syarat Android 11+ buat app ApkSigner-nya sendiri.

Split APK, multi-process/isolated process, sharedUserId, dan APK tanpa kode belum didukung. APK dengan packer atau proteksi integritas sendiri juga bisa gagal setelah dimodifikasi. APK yang udah punya guard lama bisa dimigrasi lewat **Perbarui key proteksi**, tapi cuma kalau format DEX guard-nya dikenal dan bukti key pemilik cocok. Guard hasil modifikasi/merge atau versi yang nggak dikenal ditolak — kalau begini, balik aja ke APK asli yang belum diproteksi. Mematikan switch **nggak otomatis ngehapus guard yang udah ada** di APK input.

**Jangan anggap ini kebal bypass.** Ini buat ngehambat resign biasa, bukan jaminan anti-tamper mutlak. Orang yang ngubah kode, pin, provider, atau nge-hook pemeriksaan signature masih bisa nembus. Pakai cuma buat APK yang lu punya izin buat modifikasi, dan simpan backup keystore asli di tempat yang aman.

## Cara cek signature APK

1. Tekan **Cek Signature APK · V1–V4**.
2. Pilih APK yang mau dicek.
3. Baca status skema, detail sertifikat, dan fingerprint di dialog hasil. Tombol **Salin** bisa dipakai buat nyalin laporan.
4. Kalau file V4 ada di folder yang bisa diakses, app bakal nyoba nemuin otomatis. Kalau provider-nya ngebatasin akses folder, tinggal pakai **Pilih .idsig** manual.

Tanpa file pendamping, V1/V2/V3/V3.1 tetap diperiksa. **V4 ditandai tidak diperiksa**, bukan langsung dianggap gagal. Signature valid juga bukan jaminan APK-nya aman atau beneran dari developer yang lu percaya.

## Hasilnya disimpen di mana?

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

Kalau nama file udah ada sebelumnya, app otomatis nambahin nomor biar nggak ketimpa. Lokasi di atas buat penyimpanan utama pengguna Android.

## Mau build sendiri?

### Lewat file project rilis

Download arsip project dari [Releases](https://github.com/XyncTeam/Apk-SignerV2/releases), terus import lewat fitur import project CodeAssist. Formatnya `.caproj` / `.caproj.zip`.

Konfigurasi build sekarang:

| Komponen | Versi |
| --- | --- |
| Java language level | 11 |
| compileSdk / targetSdk | 36 / 36 |
| minSdk | 30 |
| Android apksig | 8.7.2 |
| Material Components | 1.14.0, pakai tema Material 3 |
| Bouncy Castle | 1.78.1 |

Ini **bukan project Gradle standar**: repo-nya pakai `module.toml` dan nggak nyertain Gradle Wrapper. Jadi jangan langsung ngandelin `./gradlew` atau workflow Android Studio tanpa adaptasi konfigurasi build dulu.

ZIP dari tombol **Code → Download ZIP** bukan otomatis arsip `.caproj` — ekstrak dulu, terus buka `ApkSigner/project/` atau `KeystoreGenerator/project/` sesuai app yang mau lu oprek.

## Ada kendala?

| Masalah | Coba ini |
| --- | --- |
| Output nggak bisa ditulis | Cek izin akses semua file dan sisa penyimpanan. |
| Pengiriman KeyGen ke ApkSigner gagal | Update kedua app dan pastiin keduanya ditandatangani pakai key signing yang sama. ApkSigner belum support BKS. |
| Keystore gagal kebuka | Cek file, alias, password keystore, dan password private key. Password store sama key bisa beda, hati-hati. |
| V4 belum diperiksa | Pastiin `.idsig` yang cocok tersedia, atau pilih manual dari dialog hasil. |
| APK hasil proteksi nggak bisa dibuka | Bisa jadi sertifikatnya beda atau APK-nya nggak cocok sama injeksi guard. Buat ngetes tanpa proteksi, sign ulang **APK asli** dengan Anti-resign OFF. |
| Anti-resign nolak APK yang dipilih | Cek batas dukungan Beta. Kalau APK udah diproteksi dan formatnya didukung, aktifin **Perbarui key proteksi** dan masukin key pemilik yang bener. |
| Key pemilik ditolak | Cek file, alias, password, dan private key-nya. Pada APK hasil rotasi, pakai key terakhir yang berlaku mulai Android 13+. APK input juga harus punya signature yang masih valid. |
| Policy proteksi hilang atau rusak | Jangan asal ganti file assets. Pakai backup APK terproteksi yang masih valid, atau mulai dari APK asli tanpa guard. |
| APK nggak bisa update aplikasi lama | Pastiin signing identity cocok atau rotasinya memang support jalur update tersebut. |
| D8 ngeluh soal `nest mates` / `project-changed.jar` | Stop build, clean project atau hapus **`ApkSigner/project/app/build/`** dari root repo, terus buka ulang project dan build lagi. Jangan hapus `src/`. |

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

Ada bug atau ide fitur? [Buka issue](https://github.com/XyncTeam/Apk-SignerV2/issues) atau kirim pull request. Biar gampang dicek, sertakan versi app, versi Android, langkah reproduksi, dan pesan error yang relevan. Kalau perlu nyertain log, bersihin dulu data sensitifnya.

## Lisensi

Project ini pakai **[Apache License 2.0](LICENSE)**. Dependency pihak ketiga tetap ikut lisensi masing-masing.

Created By **[XyncTeam](https://github.com/XyncTeam)**.
