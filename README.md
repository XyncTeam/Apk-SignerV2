<p align="center">
  <img src=".github/assets/apksigner.svg" width="112" alt="Logo Xync APK Signer" />
</p>

<h1 align="center">Xync APK Signer V2</h1>

<p align="center">Sign APK, rotasi key, cek signature — langsung dari HP, nggak perlu PC segala. Gas!</p>

<p align="center">
  <a href="https://github.com/XyncTeam/Apk-SignerV2/releases/tag/Beta"><img src="https://img.shields.io/badge/ApkSigner-1.2.8%20Pre-Release-6C63E8?style=flat-square" /></a>
  <a href="https://github.com/XyncTeam/Apk-SignerV2/releases/tag/KeystoreGen"><img src="https://img.shields.io/badge/KeyGen-1.1.1-2BAA94?style=flat-square" /></a>
  <a href="https://developer.android.com/about/versions/11"><img src="https://img.shields.io/badge/Android-11%2B-3DDC84?style=flat-square&logo=android&logoColor=white" /></a>
  <a href="https://github.com/tyron12233/CodeAssist"><img src="https://img.shields.io/badge/Built%20with-CodeAssist-3979C6?style=flat-square" /></a>
  <a href="LICENSE"><img src="https://img.shields.io/badge/License-Apache%202.0-DB8B45?style=flat-square" /></a>
</p>

<p align="center"><strong>Bahasa Indonesia</strong> · <a href="README.en.md">English</a></p>

---

## ApkSigner

**Xync APK Signer V2** itu aplikasi Android buat nge-sign APK sekaligus ngecek signature APK lain. Mau pakai keystore sendiri, rotasi dari key lama ke key baru, atau cuma pengen liat fingerprint sertifikat? Semua bisa langsung dari HP, tanpa root, tanpa ribet, tanpa drama kabel USB.

Semua proses signing dan verifikasi jalan di perangkat lu sendiri. Project-nya dibangun pakai **Java** dengan format native **CodeAssist**.

## Download

Versi sekarang: **1.2.8 Pre-Release** (versionCode **12**). Di update ini proteksinya diketatin lagi: policy tetap pakai **AES-256-GCM**, key-nya dibungkus enkripsi, template guard `protectV2.dex` divalidasi lebih galak, dan dex guard `protectV2.dex` sendiri sekarang dibangun pakai **R8** biar kode decrypt di dalem APK terproteksi nggak gampang dibaca orang luar. Build signer-nya sendiri sengaja **tanpa R8/minify** biar enteng pas di-build di HP.

> Ini rilis **Beta**, bukan final yang sok suci. Proteksi masih dikembangin dan belum tentu cocok sama semua APK. Backup APK asli sama keystore lu, bos.

- **[Download APK 1.2.8 Pre-Release](https://github.com/XyncTeam/Apk-SignerV2/releases/download/Beta/Apk.Signer_1.2.8.PreRelease.apk)** — langsung install dan pakai.
- **[Download project CodeAssist 1.2.8 Pre-Release](https://github.com/XyncTeam/Apk-SignerV2/releases/download/Beta/apksigner-1-2-8-pre-release-12.caproj.zip)** — buat yang mau ngoprek sendiri.
- **[Semua rilis](https://github.com/XyncTeam/Apk-SignerV2/releases)** — liat semua versi dan file-nya di sini.

**Butuh Android 11 / API 30 ke atas.** Source ApkSigner di `ApkSigner/project/` sekarang ngelist versi **1.2.8 Pre-Release**.

## Yang baru di 1.2.8 Pre-Release

- **Fix FC dex guard.** Di build 1.2.7 kemarin, dex guard-nya ngeref `PackageInfo$SigningInfo` yang nested, padahal di framework Android aslinya class itu top-level: `android.content.pm.SigningInfo`. Akibatnya APK terproteksi force close pas dibuka. Di 1.2.8 dex guard di-rebuild pakai android.jar asli dari SDK, jadi semua ref framework-nya sekarang bener dan cocok sama dex lama yang aman.
- **Enkripsi + R8 guard dipertahankan.** Format `key.bin` / `policy.bin` tetap sama biar APK yang udah terproteksi versi lama masih bisa di-update key-nya. `protectV2.dex` tetap dibangun terpisah pakai R8 — nama helper decrypt diobok-abrik dan string wrap/AAD/path nggak polosan di dalem DEX. Sisi signer juga diketatin: string sensitif nggak ditulis polosan, hash template dipin ke dex baru, header DEX + SHA-1 signature + Adler32 checksum dicek semua, dan buffer key/pin di-wipe abis dipakai.
- **Signer tetap tanpa R8.** Release build ApkSigner sekarang `minifyEnabled = false` dan `shrinkResources = false`, `proguard-rules.pro` kosong — enteng dan kuat di HP low-end. Yang kena R8 cuma dex guard-nya.
- **APK rusak kemarin bisa diselamatin.** Signer 1.2.8 nerima hash dex guard FC build sebelumnya sebagai template yang dikenal di jalur Perbarui key proteksi. Jadi APK yang udah terlanjur FC bisa diganti dex guard-nya tanpa balik ke APK asli, asal signature input masih valid dan key pemiliknya bener.
- **Dialog update + versi naik.** Dialog sekarang labelnya V1.2.8 dan ngejelasin fix FC ini pakai bahasa gaul. `versionName` jadi **1.2.8 Pre-Release**, `versionCode` jadi **12**.

## Fiturnya apa aja sih?

| Fitur | Keterangan |
| --- | --- |
| Signing APK fleksibel | Pilih skema V1, V2, V3, V3.1, dan V4 sesuai kebutuhan. |
| Keystore sendiri | Import file `.jks` atau `.p12`. |
| Keystore tersimpan | Pilih/hapus key dari dialog, maksimal 10 per halaman, ada tombol Prev/Next. |
| Rotasi key V3.1 | Sediain key lama dan key baru, masing-masing pakai alias + password sendiri. |
| Password private key terpisah | Pas rotasi ada field opsional buat password private key yang beda dari password keystore. |
| Cek signature APK | Periksa V1, V2, V3, V3.1, dan V4 kalau file pendampingnya tersedia. |
| Detail sertifikat | Subject, issuer, nomor seri, algoritma, masa berlaku, fingerprint SHA-256/SHA-1, sampai riwayat rotasi kalau ada. |
| Deteksi file V4 | Cari file `.idsig` / `.idsign` di folder APK kalau bisa diakses, atau pilih manual sesuka lu. |
| Anti-resign · Beta | Tambahin cek sertifikat di APK output. Kalau APK di-resign pakai sertifikat lain dan guard-nya masih utuh, startup bakal ditolak. |
| Update key proteksi | Sign ulang APK yang udah terproteksi ke key target setelah validasi key owner + signature APK input, tanpa numpuk guard baru. |
| Policy terenkripsi | Pin sertifikat disimpen pakai AES-256-GCM, key dibungkus enkripsi lagi, salt + nonce random di setiap output. Ini ngobfuscate, bukan mantra anti-bypass. |
| Dialog update | Info versi baru muncul sekali pas app dibuka pertama kali di versi itu. |
| Import dari KeyGen | Terima keystore langsung dari app KeyGen yang kompatibel dan ditandatangani pakai app signing key yang sama. |
| Interface | Material 3, status bar bawah yang ilang sendiri setelah ±3 detik. |

## Keystore Generator

<img src=".github/assets/keystore-generator.svg" width="88" alt="Xync KeyGen logo" />

**Xync KeyGen** itu app pendamping terpisah buat bikin keystore langsung di Android. Source CodeAssist-nya ada di [`KeystoreGenerator/project/`](KeystoreGenerator/project/), versinya **1.1.1 Release**.

- **[Download Keystore Generator 1.1.1](https://github.com/XyncTeam/Apk-SignerV2/releases/download/KeystoreGen/Keystore.Generator_1.1.1.Release.apk)** — langsung pakai.
- **[Download project CodeAssist KeyGen 1.1.1](https://github.com/XyncTeam/Apk-SignerV2/releases/download/KeystoreGen/keystore-generator-1-1-1.caproj)** — buat yang mau ngoprek.
- **[Lihat rilis KeyGen](https://github.com/XyncTeam/Apk-SignerV2/releases/tag/KeystoreGen)** — detail dan file rilis.

KeyGen support format JKS, PKCS12 (`.p12` / `.pfx`), dan BKS dengan RSA, EC, atau DSA. Cara nyimpennya:

- Kalau ApkSigner kepasang, pilih **local storage** atau **ApkSigner**. Kalau nggak, file disimpan lokal di `/storage/emulated/0/Xync KeyGen/` setelah izin akses file dikasih.
- Transfer langsung itu wajib ApkSigner yang support import dan kedua app ditandatangani pakai **app signing key yang sama**. Ini beda sama key baru yang dibikin KeyGen ya, bos.
- ApkSigner terima `.jks` dan `.p12`. KeyGen ngirim `.pfx` sebagai `.p12`, BKS cuma bisa disimpan lokal.
- Kalau pilih ApkSigner, keystore disimpan di folder khusus app ApkSigner dan **nggak** bikin salinan lokal juga.

## Cara sign APK

1. Buka app. Kalau diminta, izinin **akses semua file** biar output bisa disimpan ke storage utama.
2. Pilih APK yang mau di-sign.
3. Import keystore `.jks` / `.p12`, atau pilih dari keystore tersimpan.
4. Isi alias dan password yang cocok.
5. Pilih skema signing yang lu butuhin.
6. Kalau mau proteksi, aktifin **Anti-resign** dan baca dialog Beta-nya. Ini opsional dan default-nya OFF.
7. Tap **Sign APK**, terus cari hasilnya di folder output.

**V4 wajib bareng V2 atau V3.** File V4 disimpan terpisah dari APK, bukan ditempel di dalem APK.

### Mau rotasi key V3.1?

1. Aktifin **V3.1**.
2. Field keystore utama pakai buat **key lama**.
3. Pilih **key baru**, terus isi alias dan password-nya.
4. Kalau password private key beda, isi field password key opsionalnya.
5. Gas sign. App bakal bikin signing lineage dari key lama ke key baru.

Rotasi mulai jalan di **Android 13 / API 33**. Key baru dipakai mulai versi itu; Android lebih lama yang disupport APK tetap pakai key lama lewat skema yang relevan.

## Proteksi anti-resign · Beta

Mau APK hasil sign lu nolak jalan kalau di-resign orang pakai sertifikat lain? Aktifin **Anti-resign** sebelum sign. App bakal nyuntikin startup provider + DEX guard ke APK output, terus nge-pin **fingerprint SHA-256 sertifikat** dari keystore pilihan lu. Private key lu **nggak dimasukin ke APK**, aman.

### Pasang proteksi pertama kali

1. Pilih **APK asli yang belum punya proteksi Xync Anti-Resign**.
2. Pilih keystore, isi alias/password, atur skema signing.
3. Aktifin **Anti-resign**.
4. Baca dialog Beta-nya, terus pilih **Mengerti** buat lanjut. Kalau lu pilih **Batal** atau nutup dialog tanpa setuju, switch balik ke OFF otomatis.
5. Biarin **Perbarui key proteksi APK ini** nggak dicentang kalau input-nya APK asli yang belum ada guard-nya. Sign seperti biasa, terus install dan uji hasilnya dulu sebelum disebarkan.

Pesan dialog proteksinya kira-kira begini:

> Fitur ini masih beta, jadi belum sempurna dan di beberapa apk kadang work kadang juga gagal, saya sebagai developer masih mengembangkan proyek ini, jadi mohon bersabar

### Apa yang bakal terjadi

| Kondisi APK | Perilaku guard |
| --- | --- |
| Sertifikat aktif cocok sama pin | Guard ngizinin startup. APK tetap harus kompatibel sama modifikasinya. |
| Di-resign pakai sertifikat lain, guard masih utuh | Startup ditolak; app nggak bisa dibuka normal. Android belum tentu nampilin dialog force close. |
| Pakai rotasi V3.1 | Key lama dicek sebelum API 33, key baru mulai API 33. |
| Anti-resign OFF di APK asli | Signing biasa, nggak ada guard yang ditambah. |

### Mau pindah key tanpa balik ke APK asli?

Kalau APK input udah terproteksi Xync dan lu mau pindahin proteksinya ke key lain:

1. Aktifin **Anti-resign**.
2. Centang **Perbarui key proteksi APK ini**.
3. Pilih keystore **PEMILIK** yang sekarang aktif — alias, password keystore, dan password private key-nya harus bener. Jangan ketuker sama key target.
4. Pilih keystore target buat sign output dan pin proteksi baru, terus atur skema signing.
5. Tap **Sign APK**.

App bakal verifikasi dua lapis: bukti private key owner harus cocok sama sertifikat yang di-pin, dan signature APK input harus masih valid + cocok sama pin terakhir. Kalau lolos, guard lama diganti sama template `protectV2.dex` yang sama dan policy di-rewrap. Guard nggak ditumpuk, tenang.

### Pin proteksinya disimpan di mana?

Guard baru nggak lagi nulis fingerprint spesifik APK sebagai string langsung di DEX. Pin disimpen dalam policy **AES-256-GCM**, dengan key AES 32 byte yang dibungkus (wrapped) sekali lagi pakai AES-256-GCM, salt 16 byte + nonce 12 byte yang diacak tiap proteksi dibuat/diperbarui:

```text
assets/xync_protect/
├── key.bin
└── policy.bin
```

Ciphertext-nya diiket ke nama package lewat AAD. Kalau datanya hilang, rusak, atau gagal autentikasi, guard langsung nolak startup. **Key AES ini bukan private key signing lu** — private key dan password signing lu nggak masuk ke output.

Di 1.2.8 Pre-Release, sisi signer-nya diketatin lagi: template `protectV2.dex` wajib lolos hash pin SHA-256 + cek header DEX + SHA-1 signature + Adler32 checksum sebelum dipakai. String sensitif buat wrap/AAD nggak lagi ditulis polosan di kode signer, dan material key/pin di memory di-wipe abis dipakai. Dex guard-nya sendiri dibangun terpisah pakai R8 + android.jar asli SDK (semua ref framework-nya bener, nggak ada lagi SigningInfo nested yang bikin FC), jadi kode decrypt di dalem APK terproteksi nggak disimpen polosan nungguin diintip orang — sementara build signer-nya sendiri nggak pakai R8 biar enteng di HP.

Tapi jangan salah paham: karena key AES ikut ada di APK, orang yang ngebongkar APK masih bisa mendekripsi atau bikin ulang policy. Ini **ngehambat orang males**, buat naikin effort reversing — bukan tempat nyimpen rahasia yang beneran aman. Sertifikat Android sendiri juga publik dan fingerprint-nya bisa dihitung dari signature APK.

**Batas dukungan Beta:** APK tunggal/standalone, satu process, punya `classes.dex` dengan urutan DEX lengkap, dan minSdk APK **21+**. Ini syarat APK yang diproses, **bukan** syarat Android 11+ buat app ApkSigner-nya sendiri.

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

Kalau nama file udah ada sebelumnya, app otomatis nambahin nomor biar nggak ketimpa.

## Mau build sendiri?

### Lewat file project rilis

Download arsip project dari [Releases](https://github.com/XyncTeam/Apk-SignerV2/releases), terus import lewat fitur import project CodeAssist. Formatnya `.caproj` / `.caproj.zip`.

Konfigurasi build sekarang:

| Komponen | Versi / setting |
| --- | --- |
| Java language level | 11 |
| compileSdk / targetSdk | 36 / 36 |
| minSdk | 30 |
| Versi app | 1.2.8 Pre-Release (12) |
| Build signer | Tanpa R8: `minifyEnabled = false`, `shrinkResources = false` (HP-friendly). `protectV2.dex` dibangun terpisah pakai R8 |
| Android apksig | 8.7.2 |
| Material Components | 1.14.0, pakai tema Material 3 |
| Bouncy Castle | 1.78.1 |

Catatan soal R8: build ApkSigner-nya sendiri **nggak pakai R8** (minify/shrink mati, `proguard-rules.pro` kosong) biar kuat di HP spek bawah. Yang di-R8 itu `protectV2.dex` guard-nya, dibangun terpisah dari source aslinya sebelum dimasukin ke assets — class provider tetep pakai nama asli, helper decrypt-nya yang diobok-abrik R8. Jadi APK hasil proteksi tetep susah dibongkar, signer-nya sendiri tetep enteng.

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
│           ├── proguard-rules.pro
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

Ada bug atau ide fitur? [Buka issue](https://github.com/XyncTeam/Apk-SignerV2/issues) atau kirim pull request. Biar gampang dicek, sertakan versi app, versi Android, langkah reproduksi, dan pesan error yang relevan. Kalau perlu nyertain log, bersihin dulu data sensitifnya — password keystore jangan ikut ditempel, bos.

## Lisensi

Project ini pakai **[Apache License 2.0](LICENSE)**. Dependency pihak ketiga tetap ikut lisensi masing-masing.

Created By **[XyncTeam](https://github.com/XyncTeam)**.
