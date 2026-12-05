<p align="center">
  <img src=".github/assets/apksigner.svg" width="112" alt="Xync APK Signer logo" />
</p>

<h1 align="center">Xync APK Signer V2</h1>

<p align="center">Sign APKs, rotate keys, and check signatures right from your phone.</p>

<p align="center">
  <a href="https://github.com/XyncTeam/Apk-SignerV2/releases/tag/Beta"><img src="https://img.shields.io/badge/ApkSigner-1.2.5%20Beta-6C63E8?style=flat-square" alt="ApkSigner 1.2.5 Beta" /></a>
  <a href="https://github.com/XyncTeam/Apk-SignerV2/releases/tag/KeystoreGen"><img src="https://img.shields.io/badge/KeyGen-1.1.1-2BAA94?style=flat-square" alt="KeyGen 1.1.1" /></a>
  <a href="https://developer.android.com/about/versions/11"><img src="https://img.shields.io/badge/Android-11%2B-3DDC84?style=flat-square&amp;logo=android&amp;logoColor=white" alt="Android 11 or newer" /></a>
  <a href="https://github.com/tyron12233/CodeAssist"><img src="https://img.shields.io/badge/Built%20with-CodeAssist-3979C6?style=flat-square" alt="Built with CodeAssist" /></a>
  <a href="LICENSE"><img src="https://img.shields.io/badge/License-Apache%202.0-DB8B45?style=flat-square" alt="License Apache 2.0" /></a>
</p>

<p align="center"><a href="README.md">Bahasa Indonesia</a> · <strong>English</strong></p>

---

## ApkSigner

**Xync APK Signer V2** is an Android app for signing APKs and checking the signatures of other APKs. Want to use your own keystore, rotate from an old key to a new one, or just look up a certificate fingerprint? You can do it all from your phone, without root.

All signing and verification happens on your device. The project is built with **Java** using **CodeAssist's native project format**.

## Downloads

Current ApkSigner release: **1.2.5 Beta** — **anti-resign protection** can now be updated to a new key after the current owner key is validated. Protection pins are also stored using **AES-256-GCM** in assets.

> This is a **Beta release**, not a stable version. Protection is still being developed and may not work with every APK.

- **[Download APK 1.2.5 Beta](https://github.com/XyncTeam/Apk-SignerV2/releases/download/Beta/Apk.Signer_1.2.5.Beta.apk)** — ready to install and use.
- **[Download the CodeAssist project 1.2.5 Beta](https://github.com/XyncTeam/Apk-SignerV2/releases/download/Beta/apksigner-1-2-5-beta-2.caproj)** — ready to import and tinker with.
- **[All releases](https://github.com/XyncTeam/Apk-SignerV2/releases)** — see release notes and files.

**Requires Android 11 / API 30 or newer.** The ApkSigner source in `ApkSigner/project/` currently lists version **1.2.5 Beta**.

## What can it do?

| Feature | Details |
| --- | --- |
| APK signing | Choose V1, V2, V3, V3.1, and V4 as needed. |
| Your own keystore | Import `.jks` or `.p12` files. |
| Saved keystores | Select or delete keys in a dialog, with up to 10 entries per page and Prev/Next buttons. |
| V3.1 key rotation | Provide old and new keys, each with its own alias and password. |
| Separate key passwords | During rotation, optional fields let you enter private-key passwords that differ from the keystore passwords. |
| Signature checks | Check V1, V2, V3, V3.1, and V4 when its companion file is available. |
| Certificate details | View subjects, issuers, serial numbers, algorithms, validity dates, SHA-256/SHA-1 fingerprints, and available rotation history. |
| V4 file discovery | Look for `.idsig`/`.idsign` files in the APK's folder when it is accessible, or select one manually if needed. |
| Anti-resign · Beta | Add a certificate check to the output APK. A normal re-sign with a different certificate is rejected at startup as long as the guard remains unchanged. |
| Update protection keys | Re-sign a protected APK to a target key after owner-key and input APK signature validation, without stacking guards. |
| Encrypted policy | Store certificate pins using AES-256-GCM, with a random AES key and nonce for each output. This is obfuscation, not bypass-proof protection. |
| Interface | Material 3 and a bottom status area that disappears after about three seconds. |
| Import from KeyGen | Receive keystores directly from a compatible KeyGen app signed with the same app signing key. |

## Keystore Generator

<img src=".github/assets/keystore-generator.svg" width="88" alt="Xync KeyGen logo" />

**Xync KeyGen** is a separate companion app for creating keystores on Android. Its CodeAssist source is in [`KeystoreGenerator/project/`](KeystoreGenerator/project/), with version **1.1.1 Release** listed in the project configuration.

- **[Download Keystore Generator 1.1.1](https://github.com/XyncTeam/Apk-SignerV2/releases/download/KeystoreGen/Keystore.Generator_1.1.1.Release.apk)** — ready-to-use APK.
- **[Download the CodeAssist KeyGen project 1.1.1](https://github.com/XyncTeam/Apk-SignerV2/releases/download/KeystoreGen/keystore-generator-1-1-1.caproj)** — archive ready to import.
- **[View the KeyGen release](https://github.com/XyncTeam/Apk-SignerV2/releases/tag/KeystoreGen)** — release details and files.

KeyGen offers JKS, PKCS12 (`.p12` / `.pfx`), and BKS formats with RSA, EC, or DSA. When creating a key:

- If ApkSigner is installed, choose **local storage** or **ApkSigner**. Otherwise, the file is saved locally to `/storage/emulated/0/Xync KeyGen/` after all files access is granted.
- Direct transfer requires an ApkSigner version that supports importing and both apps must be signed with the **same app signing key**. This is different from the new key generated by KeyGen.
- ApkSigner accepts `.jks` and `.p12` files. KeyGen sends `.pfx` as `.p12`, BKS can only be saved locally.
- Choosing ApkSigner saves the key in ApkSigner's app-specific folder and **does not also create a local copy**.

## How to sign an APK

1. Open the app. If prompted, allow **all files access** so the output can be saved to shared storage.
2. Select the APK you want to sign.
3. Import a `.jks` / `.p12` keystore, or choose one from your saved keystores.
4. Enter the matching alias and password.
5. Choose the signing schemes you need.
6. To add protection, enable **Anti-resign** and read the Beta dialog. This is optional and defaults to OFF.
7. Tap **Sign APK**, then find the result in the output folder.

**V4 requires V2 or V3 to be enabled.** The V4 file is saved separately from the APK, not embedded in it.

### Want to rotate keys with V3.1?

1. Enable **V3.1**.
2. Use the main keystore fields for the **old key**.
3. Select the **new key**, then enter its alias and password.
4. If a private-key password is different, fill in the optional key password field.
5. Start signing. The app will create a signing lineage from the old key to the new one.

Rotation starts at **Android 13 / API 33**. The new key is used from that version onward; earlier Android versions supported by the APK keep using the old key through the relevant signing schemes.

## Anti-resign protection · Beta

Want the signed APK to refuse to launch after being re-signed with a different certificate? Enable **Anti-resign** before signing. The app injects a startup provider and a guard DEX into the output APK, then pins the **SHA-256 certificate fingerprint** from your selected keystore. Your private key is **not embedded in the APK**.

### Add protection for the first time

1. Select the **original APK without Xync Anti-Resign protection**.
2. Choose your keystore, enter its alias/password, and select the signing schemes.
3. Enable **Anti-resign**.
4. Read the dialog and tap **Mengerti** to continue. Tapping **Batal** or dismissing the dialog without accepting turns the switch back OFF.
5. Leave **Perbarui key proteksi APK ini** unchecked for an original APK without a guard. Sign as usual, then install and test the result before sharing it.

The protection dialog is currently in Indonesian. Its message translates to:

> This feature is still in beta, so it is not perfect. It may work with some APKs and fail with others. As the developer, I am still working on this project, so please be patient.

### What to expect

| APK condition | Guard behavior |
| --- | --- |
| The active certificate matches the pin | The guard allows startup. The APK must still be compatible with the modification. |
| Re-signed with a different certificate while the guard remains intact | Startup is rejected; the app cannot launch normally. Android may not display a force-close dialog. |
| V3.1 rotation is enabled | The old key is checked below API 33, and the new key from API 33 onward. |
| Anti-resign is OFF for an original APK | Normal signing, without adding a new guard. |

### Change keys without starting from the original APK

You can, provided the protected APK is still valid and you have the **current owner private key**. For example, to move an APK protected with key **A** to key **B**:

1. Select the intact APK protected with A, not a copy re-signed with a different key that the guard already rejects.
2. Select **B** and its alias/password in the **main keystore fields**. This is the output key for normal signing.
3. Enable **Anti-resign**, accept the Beta dialog, and check **Perbarui key proteksi APK ini** (update this APK's protection key).
4. Under **KEY PEMILIK** (owner key), choose keystore **A** from a file or saved keystores. Enter its alias, store password, and private-key password if different.
5. Choose valid signing schemes and sign. The guard and pins are updated in the output APK rather than duplicated.

The signer matches the owner certificate to the current pin, tests the private key through challenge signing, and verifies the input APK's signature. It does not merely match a filename or alias. After moving A → B, another update requires **B** as the owner key, not A.

**A normal key change does not automatically allow an APK to update an existing installation.** Android still checks signing identity; use an appropriate V3.1 rotation path when needed.

### Combine a protection update with V3.1 rotation

For an existing protected APK, keep **Anti-resign** and **Perbarui key proteksi APK ini** enabled, and distinguish each key's role:

| Scenario | Main keystore / old key | New key in the V3.1 section | KEY PEMILIK |
| --- | --- | --- | --- |
| First A → B rotation from an APK protected with A | A | B | A |
| Continue A → B to C while retaining A for older Android versions | A | C | B |

In the second example, the lineage is extended to **A → B → C**. Ownership is proven with the latest certificate used on Android 13+, not merely an older historical key. Guard pins follow the output: A below API 33, C from API 33 onward. Signer/lineage choices must still be valid. **V4 also still requires V2 or V3**; it cannot stand alone.

### Where are protection pins stored?

The new guard no longer writes APK-specific fingerprints directly into DEX strings. Pins are stored in an **AES-256-GCM** policy, with a 32-byte AES key and 12-byte nonce randomized whenever protection is created or updated:

```text
assets/xync_protect/
├── key.bin
└── policy.bin
```

The ciphertext is bound to the package name through AAD. Missing, corrupted, or unauthenticated data causes the guard to reject startup. **This AES key is not the signing private key**; signing private keys and passwords are not embedded in the output.

This is not absolute protection: since the AES key is also inside the APK, someone inspecting it can still decrypt or recreate the policy. It is **obfuscation**, not a place for unextractable secrets. Android signing certificates remain public, and their fingerprints can still be calculated from the APK's signatures.

**Beta support:** standalone APKs using a single process, with a complete sequence starting at `classes.dex`, and an APK minSdk of **21+**. This requirement applies to the APK being processed; the ApkSigner app itself **still requires Android 11+**.

Split APKs, multiple/isolated processes, sharedUserId, and APKs without code are not supported yet. Packers or existing integrity protection may also cause an APK to fail after modification. Older guards can be migrated through **Perbarui key proteksi**, but only when the guard DEX format is recognized and the owner-key proof matches. Modified, merged, or unknown guard versions are rejected; use the original unprotected APK in those cases. Turning the switch OFF **does not remove an existing guard** from the input APK.

**This is not bypass-proof.** It protects against ordinary re-signing, not every form of tampering. Someone who modifies the code, pin, or provider, or hooks signature checks, may bypass it. Only modify APKs you are authorized to change, and keep a secure backup of your original keystore.

## How to check an APK's signatures

1. Tap **Cek Signature APK · V1–V4**.
2. Select the APK you want to check.
3. Read the scheme statuses, certificate details, and fingerprints in the result dialog. Use **Salin** to copy the report.
4. If the V4 file is in an accessible folder, the app will try to find it automatically. If the file provider restricts folder access, use **Pilih .idsig**.

Without a companion file, V1/V2/V3/V3.1 are still checked. **V4 is marked as not checked**, rather than automatically treated as invalid. A valid signature also does not guarantee that an APK is safe or comes from a developer you trust.

## Where are the results saved?

**Without V4:**

```text
/storage/emulated/0/Xync ApkSigner/
└── nama_signed.apk
```

**With V4:**

```text
/storage/emulated/0/Xync ApkSigner/V4_Signed/
├── nama_signed.apk
└── nama_signed.apk.idsig
```

If a filename is already taken, the app adds a number so the previous result is not overwritten. These paths are examples for the primary Android user's shared storage.

## Want to build it yourself?

### From a release project archive

Download the project archive from [Releases](https://github.com/XyncTeam/Apk-SignerV2/releases), then import it using CodeAssist's project import feature. The package uses the `.caproj` / `.caproj.zip` format.

Current build configuration:

| Component | Version |
| --- | --- |
| Java language level | 11 |
| compileSdk / targetSdk | 36 / 36 |
| minSdk | 30 |
| Android apksig | 8.7.2 |
| Material Components | 1.14.0, using a Material 3 theme |
| Bouncy Castle | 1.78.1 |

This is **not a standard Gradle project**: the repository currently uses `module.toml` and does not include a Gradle Wrapper. Don't expect `./gradlew` or a standard Android Studio workflow to work without adapting the build configuration first.

A ZIP from **Code → Download ZIP** is not automatically a `.caproj` archive; extract it first, then open `ApkSigner/project/` or `KeystoreGenerator/project/` for the app you want to work on.

## Running into trouble?

| Problem | Try this |
| --- | --- |
| Cannot write output | Check all files access and available storage. |
| KeyGen transfer to ApkSigner fails | Update both apps and make sure they are signed with the same app signing key. ApkSigner does not support BKS. |
| Cannot open a keystore | Check the file, alias, keystore password, and private-key password. Store and key passwords can differ. |
| V4 is not checked | Make sure the matching `.idsig` is available, or select it manually from the result dialog. |
| A protected APK will not launch | Its certificate may not match, or it may be incompatible with guard injection. To test without protection, sign the **original APK** with Anti-resign OFF. |
| Anti-resign rejects the selected APK | Check the Beta support limits. For an already protected APK with a supported format, enable **Perbarui key proteksi** and provide the correct owner key. |
| The owner key is rejected | Check the file, alias, passwords, and private key. For a rotated APK, use the latest key active from Android 13 onward. The input APK must also have a valid signature. |
| Protection policy is missing or corrupted | Do not replace assets arbitrarily. Use a valid protected APK backup, or start from the original APK without a guard. |
| The APK cannot update an existing app | Make sure the signing identity matches or that rotation supports the intended upgrade path. |
| D8 complains about `nest mates` / `project-changed.jar` | Stop the build, clean the project or remove **`ApkSigner/project/app/build/`** from the repository root, reopen the project, and build again. Do not delete `src/`. |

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

Found a bug or have a feature idea? [Open an issue](https://github.com/XyncTeam/Apk-SignerV2/issues) or send a pull request. To make things easier to check, include the app version, Android version, steps to reproduce, and relevant error messages. If you need to share logs, remove sensitive information first.

## License

This project uses the **[Apache License 2.0](LICENSE)**. Third-party dependencies remain subject to their own licenses.

Created by **[XyncTeam](https://github.com/XyncTeam)**.
