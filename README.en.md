<p align="center">
  <img src=".github/assets/apksigner.svg" width="112" alt="Xync APK Signer logo" />
</p>

<h1 align="center">Xync APK Signer V2</h1>

<p align="center">Sign APKs, rotate keys, check signatures — right from your phone. No PC, no cable drama. Gas!</p>

<p align="center">
  <a href="https://github.com/XyncTeam/Apk-SignerV2/releases/tag/Beta"><img src="https://img.shields.io/badge/ApkSigner-1.2.8%20Pre-Release-6C63E8?style=flat-square" alt="ApkSigner 1.2.8 Pre-Release" /></a>
  <a href="https://github.com/XyncTeam/Apk-SignerV2/releases/tag/KeystoreGen"><img src="https://img.shields.io/badge/KeyGen-1.1.1-2BAA94?style=flat-square" alt="KeyGen 1.1.1" /></a>
  <a href="https://developer.android.com/about/versions/11"><img src="https://img.shields.io/badge/Android-11%2B-3DDC84?style=flat-square&amp;logo=android&amp;logoColor=white" alt="Android 11 or newer" /></a>
  <a href="https://github.com/tyron12233/CodeAssist"><img src="https://img.shields.io/badge/Built%20with-CodeAssist-3979C6?style=flat-square" alt="Built with CodeAssist" /></a>
  <a href="LICENSE"><img src="https://img.shields.io/badge/License-Apache%202.0-DB8B45?style=flat-square" alt="License Apache 2.0" /></a>
</p>

<p align="center"><a href="README.md">Bahasa Indonesia</a> · <strong>English</strong></p>

---

## ApkSigner

**Xync APK Signer V2** is an Android app for signing APKs and checking other APKs' signatures. Wanna use your own keystore, rotate from an old key to a new one, or just peek at a certificate fingerprint? You can do all of that straight from your phone — no root, no PC tethering circus, no USB drama.

All signing and verification runs on your own device. The project is built with **Java** in **CodeAssist's** native project format.

## Download

Current release: **1.2.8 Pre-Release** (versionCode **12**). This update locks protection down harder: the policy still uses **AES-256-GCM**, the key is wrapped with another encryption layer, the `protectV2.dex` guard template gets validated way stricter, and the `protectV2.dex` guard itself is now built with **R8** so the decrypt code inside protected APKs isn't just sitting there begging to be read. The signer's own build deliberately runs **without R8/minify** so it stays light on weak phones.

> Heads up: this is still a **Beta**, not some untouchable final build. Protection is actively developed and may not play nice with every APK. Keep backups of the original APK and your keystore locked in somewhere safe, bos.

- **[Download APK 1.2.8 Pre-Release](https://github.com/XyncTeam/Apk-SignerV2/releases/download/Beta/Apk.Signer_1.2.8.PreRelease.apk)** — install and go.
- **[Download the CodeAssist project 1.2.8 Pre-Release](https://github.com/XyncTeam/Apk-SignerV2/releases/download/Beta/apksigner-1-2-8-pre-release-12.caproj.zip)** — for the curious tinkerer.
- **[All releases](https://github.com/XyncTeam/Apk-SignerV2/releases)** — every version and file lives here.

**Requires Android 11 / API 30 or newer.** The ApkSigner source in `ApkSigner/project/` now lists version **1.2.8 Pre-Release**.

## What's new in 1.2.8 Pre-Release

- **Guard dex FC fixed.** In the 1.2.7 build, the guard dex referenced a nested `PackageInfo$SigningInfo`, but in the real Android framework that class is top-level: `android.content.pm.SigningInfo`. Protected APKs force-closed on launch because of it. In 1.2.8 the guard dex is rebuilt against the real SDK android.jar, so every framework reference is correct and matches the known-good old dex.
- **Encryption + R8 guard stay.** The `key.bin` / `policy.bin` format is unchanged so APKs protected by older builds can still migrate their keys. `protectV2.dex` is still built separately with R8 — decrypt helper names scrambled, wrap/AAD/path strings no longer plain text inside the DEX. Signer side stays locked down too: sensitive strings not stored in plain text, template hash pinned to the new dex, DEX header + SHA-1 signature + Adler32 checksum all verified, key/pin buffers wiped after use.
- **Signer still skips R8.** The ApkSigner release build stays at `minifyEnabled = false` and `shrinkResources = false` with an empty `proguard-rules.pro` — light and happy on low-end phones. Only the guard dex gets R8.
- **Yesterday's broken APKs can be rescued.** This signer accepts the previous FC build's guard dex hash as a known template in the protection-update flow, so an affected APK can get its guard dex swapped without going back to the original APK, as long as the input signature is still valid and the owner key is correct.
- **Update dialog + version bump.** The dialog now reads V1.2.8 and explains this FC fix in properly unhinged casual language. `versionName` is now **1.2.8 Pre-Release**, `versionCode` is **12**.

## What can it do?

| Feature | Details |
| --- | --- |
| Flexible APK signing | Pick V1, V2, V3, V3.1, and V4 schemes as needed. |
| Your own keystore | Import `.jks` or `.p12` files. |
| Saved keystores | Pick or delete keys in a dialog, up to 10 per page, with Prev/Next buttons. |
| V3.1 key rotation | Supply an old key and a new key, each with its own alias and password. |
| Separate key passwords | Rotation has optional fields for private-key passwords that differ from keystore passwords. |
| Signature checks | Verify V1, V2, V3, V3.1, and V4 when the companion file is available. |
| Certificate details | Subject, issuer, serial number, algorithms, validity dates, SHA-256/SHA-1 fingerprints, and rotation history when available. |
| V4 file discovery | Look for `.idsig` / `.idsign` files in the APK's folder when accessible, or pick one manually. |
| Anti-resign · Beta | Add a certificate check to the output APK. If someone re-signs it with a different cert and the guard is intact, startup gets rejected. |
| Protection-key updates | Re-sign an already-protected APK to a target key after owner-key + input-signature validation, without stacking guards. |
| Encrypted policy | Cert pins are stored with AES-256-GCM, the AES key is wrapped again, and salt + nonce are random for every output. It's obfuscation, not a magic anti-bypass spell. |
| Update dialog | A what's-new dialog shows once on first launch of that version. |
| Import from KeyGen | Receive keystores directly from a compatible KeyGen app signed with the same app signing key. |
| Interface | Material 3, plus a bottom status bar that yeets itself away after ~3 seconds. |

## Keystore Generator

<img src=".github/assets/keystore-generator.svg" width="88" alt="Xync KeyGen logo" />

**Xync KeyGen** is a separate companion app for creating keystores on Android. Its CodeAssist source lives in [`KeystoreGenerator/project/`](KeystoreGenerator/project/), currently at version **1.1.1 Release**.

- **[Download Keystore Generator 1.1.1](https://github.com/XyncTeam/Apk-SignerV2/releases/download/KeystoreGen/Keystore.Generator_1.1.1.Release.apk)** — ready to use.
- **[Download the CodeAssist KeyGen project 1.1.1](https://github.com/XyncTeam/Apk-SignerV2/releases/download/KeystoreGen/keystore-generator-1-1-1.caproj)** — tinkerer edition.
- **[View the KeyGen release](https://github.com/XyncTeam/Apk-SignerV2/releases/tag/KeystoreGen)** — release details and files.

KeyGen supports JKS, PKCS12 (`.p12` / `.pfx`), and BKS formats with RSA, EC, or DSA. Saving works like this:

- If ApkSigner is installed, pick **local storage** or **ApkSigner**. Otherwise the file lands in `/storage/emulated/0/Xync KeyGen/` after you grant all-files access.
- Direct transfer requires an ApkSigner build that supports import, and both apps must be signed with the **same app signing key**. Different thing from the fresh key KeyGen just generated, keep that straight, bos.
- ApkSigner accepts `.jks` and `.p12` files. KeyGen sends `.pfx` as `.p12`; BKS can only be saved locally.
- Choosing ApkSigner stores the keystore in ApkSigner's app-specific folder and does **not** also make a local copy.

## How to sign an APK

1. Open the app. If prompted, allow **all files access** so output can be saved to shared storage.
2. Select the APK you want to sign.
3. Import a `.jks` / `.p12` keystore, or pick one from your saved keystores.
4. Enter the matching alias and password.
5. Choose the signing schemes you need.
6. To add protection, enable **Anti-resign** and read the Beta dialog. Totally optional, defaults to OFF.
7. Tap **Sign APK**, then grab the result from the output folder.

**V4 requires V2 or V3 turned on.** The V4 file is saved next to the APK, not stuffed inside it.

### Wanna rotate keys with V3.1?

1. Enable **V3.1**.
2. Use the main keystore fields for the **old key**.
3. Select the **new key**, then enter its alias and password.
4. If the private-key password is different, fill in the optional key-password field.
5. Hit sign. The app builds a signing lineage from the old key to the new one.

Rotation kicks in at **Android 13 / API 33**. The new key is used from that version onward; older supported Android versions keep using the old key through the relevant schemes.

## Anti-resign protection · Beta

Want your signed APK to refuse to launch after some rando re-signs it with a different certificate? Flip on **Anti-resign** before signing. The app injects a startup provider and a guard DEX into the output APK, then pins the **SHA-256 certificate fingerprint** of your chosen keystore. Your private key is **not** embedded in the APK. Relax.

### Add protection for the first time

1. Select the **original APK without Xync Anti-Resign protection**.
2. Choose your keystore, enter alias/password, and pick signing schemes.
3. Enable **Anti-resign**.
4. Read the Beta dialog and tap **Mengerti** to continue. Tapping **Batal** or dismissing it flips the switch back OFF. No consent, no guard. Fair.
5. Leave **Perbarui key proteksi APK ini** unchecked for a fresh original APK. Sign as usual, install, and test before you yeet it to the world.

The protection dialog message, translated:

> This feature is still in beta, so it's not perfect yet. It may work on some APKs and fail on others. I'm still developing this project, so please be patient.

### What to expect

| APK condition | Guard behavior |
| --- | --- |
| Active certificate matches the pin | Guard lets startup through. The APK still has to be compatible with the modification. |
| Re-signed with a different certificate, guard intact | Startup is rejected; the app can't launch normally. Android might not even show a force-close dialog. It just... won't. |
| V3.1 rotation enabled | Old key checked below API 33, new key from API 33 onward. |
| Anti-resign OFF for an original APK | Normal signing, zero guard added. |

### Move protection to a new key without going back to the original?

If the input APK is already Xync-protected and you wanna move that protection to another key:

1. Enable **Anti-resign**.
2. Check **Perbarui key proteksi APK ini**.
3. Pick the **current OWNER** keystore — its alias, keystore password, and private-key password all have to be right. Don't mix it up with the target key, bos.
4. Pick the target keystore for signing the output and the new protection pin, then choose signing schemes.
5. Tap **Sign APK**.

The app double-checks: the owner private key must prove it matches the pinned certificate, and the input APK's signature must still be valid and match the latest pin. Pass both gates and the old guard is swapped for the same `protectV2.dex` template with a freshly rewrapped policy. No guard stacking. Clean.

### Where are protection pins stored?

The new guard doesn't scribble APK-specific fingerprints into the DEX as plain strings anymore. Pins live in an **AES-256-GCM** policy, with a random 32-byte AES key that gets wrapped again with AES-256-GCM using a random 16-byte salt + 12-byte nonce every time protection is created or updated:

```text
assets/xync_protect/
├── key.bin
└── policy.bin
```

Ciphertext is bound to the package name via AAD. Lose it, corrupt it, or fail authentication and the guard rejects startup on the spot. **That AES key is not your signing private key** — your private key and signing password never enter the output.

In 1.2.8 Pre-Release the signer side got the lockdown treatment: `protectV2.dex` must pass a pinned SHA-256 hash plus DEX-header, SHA-1 signature, and Adler32 checksum verification before it's used. Sensitive wrap/AAD strings are no longer written in plain text in the signer code, key/pin material is wiped from memory after use, and the guard dex itself is built separately with R8 against the real SDK android.jar (every framework reference correct — no more nested SigningInfo causing FCs), so the decrypt path inside protected APKs is not just presented in a nice readable font for reverse engineers — while the signer build itself skips R8 to stay light on weak phones.

Still, don't kid yourself: since the AES key lives inside the APK, anyone determined enough can decrypt or rebuild the policy. This raises the cost of reversing and blocks casual re-signing — it is **not** a vault for real secrets. Android certs are public anyway and fingerprints can be computed straight from the APK signature.

**Beta support limits:** single/standalone APK, one process, a complete `classes.dex` sequence, and target APK minSdk **21+**. That's a limit on the APK being protected, **not** a lowering of ApkSigner's own Android 11+ requirement.

Split APKs, multi-process/isolated process, sharedUserId, and code-less APKs aren't supported yet. APKs with their own packer or integrity protection may fail after modification. APKs with an older guard can migrate through **Perbarui key proteksi**, but only if the guard DEX format is recognized and the owner-key proof matches. Tampered/merged guards or unknown versions get rejected — in that case, go back to the untouched original APK. Turning the switch OFF does **not** automatically strip an existing guard from the input APK.

**This is not bypass-proof.** It stops casual re-signing; it's not a force field. Someone who rewrites code, pins, the provider, or hooks the signature check can still break through. Only use it on APKs you have permission to modify, and keep that original keystore backed up somewhere safe.

## How to check an APK's signatures

1. Tap **Cek Signature APK · V1–V4**.
2. Pick the APK you wanna check.
3. Read the scheme statuses, certificate details, and fingerprints in the result dialog. Hit **Salin** (Copy) to grab the report.
4. If the V4 companion sits in an accessible folder, the app tries to find it automatically. If the file provider won't let it browse there, just use **Pilih .idsig** manually.

Without a companion file, V1/V2/V3/V3.1 still get verified. **V4 is marked as not checked**, not instantly failed. And yeah — a valid signature doesn't magically prove an APK is safe or really from a dev you trust.

## Where are the results saved?

**Without V4:**

```text
/storage/emulated/0/Xync ApkSigner/
└── name_signed.apk
```

**With V4:**

```text
/storage/emulated/0/Xync ApkSigner/V4_Signed/
├── name_signed.apk
└── name_signed.apk.idsig
```

If a filename already exists, the app tacks on a number so nothing gets clobbered.

## Wanna build it yourself?

### From a release project archive

Grab the project archive from [Releases](https://github.com/XyncTeam/Apk-SignerV2/releases) and import it through CodeAssist's project import. Format: `.caproj` / `.caproj.zip`.

Current build config:

| Component | Version / setting |
| --- | --- |
| Java language level | 11 |
| compileSdk / targetSdk | 36 / 36 |
| minSdk | 30 |
| App version | 1.2.8 Pre-Release (12) |
| Signer build | No R8: `minifyEnabled = false`, `shrinkResources = false` (phone-friendly). `protectV2.dex` is built separately with R8 |
| Android apksig | 8.7.2 |
| Material Components | 1.14.0 with the Material 3 theme |
| Bouncy Castle | 1.78.1 |

R8 note: the ApkSigner build itself runs **without R8** (minify/shrink off, `proguard-rules.pro` empty) so it survives low-end phones. What gets R8 is the `protectV2.dex` guard, built separately from its original source before being bundled as an asset — the provider class keeps its real name while its decrypt helpers get scrambled. Protected APKs stay annoying to reverse; the signer stays light.

This is **not a standard Gradle project**: the repo uses `module.toml` and ships no Gradle Wrapper. Don't expect `./gradlew` or a vanilla Android Studio workflow to just work without adapting the build config first.

A ZIP from the **Code → Download ZIP** button isn't automatically a `.caproj` archive — extract it first, then open `ApkSigner/project/` or `KeystoreGenerator/project/` depending on which app you wanna mess with.

## Running into trouble?

| Problem | Try this |
| --- | --- |
| Output can't be written | Check all-files access permission and free storage. |
| KeyGen → ApkSigner transfer fails | Update both apps and make sure both are signed with the same app signing key. ApkSigner doesn't support BKS yet. |
| Keystore won't open | Check the file, alias, keystore password, and private-key password. Store and key passwords can differ — mind the traps. |
| V4 not checked | Make sure the matching `.idsig` is available, or pick it manually from the result dialog. |
| Protected APK won't open | The certificate may differ, or the APK may not tolerate guard injection. To test without protection, re-sign the **original APK** with Anti-resign OFF. |
| Anti-resign rejects the selected APK | Check the Beta support limits. If the APK is already protected in a supported format, enable **Perbarui key proteksi** and enter the correct owner key. |
| Owner key rejected | Check file, alias, password, and private key. For rotated APKs, use the latest key valid from Android 13+. The input APK must also carry a still-valid signature. |
| Protection policy missing or corrupted | Don't just swap asset files around. Use a valid backup of the protected APK, or start over from the original unguarded APK. |
| APK can't update an older install | Make sure the signing identity matches, or that rotation actually supports that update path. |
| D8 complains about `nest mates` / `project-changed.jar` | Stop the build, clean the project or delete **`ApkSigner/project/app/build/`** from the repo root, reopen, and build again. Don't delete `src/`. |

## Project layout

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

## Contributing & reporting bugs

Hit a bug or got a feature idea? [Open an issue](https://github.com/XyncTeam/Apk-SignerV2/issues) or send a pull request. To make it easy to reproduce, include the app version, Android version, repro steps, and the relevant error message. If you paste logs, scrub the sensitive bits first — no keystore passwords in the issue tracker, bos.

## License

This project is released under the **[Apache License 2.0](LICENSE)**. Third-party dependencies keep their own licenses.

Created by **[XyncTeam](https://github.com/XyncTeam)**.
