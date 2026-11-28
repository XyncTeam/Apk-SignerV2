<p align="center">
  <img src=".github/assets/apksigner.svg" width="112" alt="Xync APK Signer logo" />
</p>

<h1 align="center">Xync APK Signer V2</h1>

<p align="center">Sign APKs, rotate keys, and check signatures right from your phone.</p>

<p align="center"><a href="README.md">Bahasa Indonesia</a> · <strong>English</strong></p>

---

## ApkSigner

**Xync APK Signer V2** is an Android app for signing APKs and checking the signatures of other APKs. Want to use your own keystore, rotate from an old key to a new one, or just look up a certificate fingerprint? You can do it all from your phone, without root.

All signing and verification happens on your device. The project is built with **Java** using **CodeAssist's native project format**.

## Downloads

ApkSigner release: **1.1.7** — updated app icon.

- **[Download APK 1.1.7](https://github.com/XyncTeam/Apk-SignerV2/releases/download/Release/Apk.Signer_1.1.7.Release.apk)** — ready to install and use.
- **[Download the CodeAssist project 1.1.7](https://github.com/XyncTeam/Apk-SignerV2/releases/download/Release/apksigner-1-1-7.caproj)** — ready to import and tinker with.
- **[All releases](https://github.com/XyncTeam/Apk-SignerV2/releases)** — see release notes and files.

**Requires Android 11 / API 30 or newer.** The ApkSigner source in `ApkSigner/project/` currently lists version **1.1.7**.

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
| Interface | Material 3, an animated checkmark, and a bottom status area that disappears after about three seconds. |
| Debug switch | Turn application logging on or off through `DEBUG_ENABLED`. |

## Keystore Generator

<img src=".github/assets/keystore-generator.svg" width="88" alt="Xync KeyGen logo" />

**Xync KeyGen** is a separate companion app for creating keystores on Android. Its CodeAssist source is in [`KeystoreGenerator/project/`](KeystoreGenerator/project/), with version **1.0.8 Release** listed in the project configuration.

- **[Download Keystore Generator 1.0.8](https://github.com/XyncTeam/Apk-SignerV2/releases/download/KeystoreGen/Keystore.Generator_1.0.8.Release.apk)** — ready-to-use APK.
- **[Download the CodeAssist KeyGen project 1.0.8](https://github.com/XyncTeam/Apk-SignerV2/releases/download/KeystoreGen/keystore-generator-1-0-8.caproj.zip)** — archive ready to import.
- **[View the KeyGen release](https://github.com/XyncTeam/Apk-SignerV2/releases/tag/KeystoreGen)** — release details and files.

KeyGen offers JKS, PKCS12 (`.p12` / `.pfx`), and BKS formats with RSA, EC, or DSA. Results are saved to `/storage/emulated/0/Xync KeyGen/` after all files access is granted. Format and algorithm support can vary between tools; this repository's ApkSigner accepts `.jks` and `.p12` files, not `.bks` or `.pfx`. Keep keystores and passwords safe, and avoid legacy or weak algorithms for new releases.

## How to sign an APK

1. Open the app. If prompted, allow **all files access** so the output can be saved to shared storage.
2. Select the APK you want to sign.
3. Import a `.jks` / `.p12` keystore, or choose one from your saved keystores.
4. Enter the matching alias and password.
5. Choose the signing schemes, then tap **Sign APK**.
6. Find the result in the output folder.

**V4 requires V2 or V3 to be enabled.** The V4 file is saved separately from the APK, not embedded in it.

### Want to rotate keys with V3.1?

1. Enable **V3.1**.
2. Use the main keystore fields for the **old key**.
3. Select the **new key**, then enter its alias and password.
4. If a private-key password is different, fill in the optional key password field.
5. Start signing. The app will create a signing lineage from the old key to the new one.

Rotation starts at **Android 13 / API 33**. The new key is used from that version onward; earlier Android versions supported by the APK keep using the old key through the relevant signing schemes.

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

### Turn debug logging on or off

In [`DebugApp.java`](ApkSigner/project/app/src/main/java/com/xync/apksigner/DebugApp.java):

```java
public static final boolean DEBUG_ENABLED = false;
```

- `true`: enables application debug logging, including log files and logcat capture for the app's process.
- `false`: turns those debug logging features off.

Rebuild after changing the value. The source checked for this README uses `false`.

## Running into trouble?

| Problem | Try this |
| --- | --- |
| Cannot write output | Check all files access and available storage. |
| Cannot open a keystore | Check the file, alias, keystore password, and private-key password. Store and key passwords can differ. |
| V4 is not checked | Make sure the matching `.idsig` is available, or select it manually from the result dialog. |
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
