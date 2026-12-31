# AEGIS 2.0.0

Android Endpoint Guardian and Investigation Suite is an offline Android app for security review, static APK inspection and local investigation records. Package com.aegis.mobileforensics, version code 2, min SDK 26, target SDK 37. The signed release is a **candidate for controlled testing**. There is no independent antivirus effectiveness assessment or Google Play approval.

## Try it from source

This repository contains the source, tests and documentation. To try it on an isolated emulator, follow [Reproduce the build](#reproduce-the-build) below. With only the test emulator connected, run `./gradlew installDebug` on macOS or Linux, or `.\gradlew.bat installDebug` in PowerShell. The debug build uses a local development certificate.

## Install a separately supplied release APK

Verify the SHA-256 of the APK against releases/v2.0.0/SHA256SUMS.txt. With an authorized, isolated test device selected, run the following command from the project root.

```powershell
adb install -r releases/v2.0.0/AEGIS-v2.0.0-release.apk
```

The previous v1 APK used a debug certificate. Android will not install this release over it in place. Preserve old records externally first. Uninstalling deletes local data and device signing keys. A separate device or profile is preferable for testing. AEGIS cannot restore cases from exported reports. Google Play may use a different app signing certificate from this local APK.

## Workflows

* Review the privacy disclosure before consenting. Quick scans visible metadata. Full adds SHA-256 for readable base and split APKs within a shared 1 GiB per-package budget. A Quick scan does **not** test files against the bundled hash list.
* Open Apps → Privacy auditor. Check each observation, review special access through Android settings, preserve evidence and document any false positive before requesting user-confirmed removal.
* Set a baseline in Results, then run a later scan of the same mode. Compare snapshots and examine the incident timeline. A change in visibility is not proof of uninstallation.
* Lab inspects one selected file up to 256 MiB. It never launches imported code. The bundled signed pack contains 153 public SHA-256 values curated from 14 ESET campaign directories. The small, historical sample set cannot establish a device is safe. Analysts may supplement it with local JSON or CSV.
* Tools → Threat intelligence verifies signed .aegis files. Link one managed document for automatic rechecks before daily scans. AEGIS does not download intelligence from a server. An operator must supply updated, reviewed packs.
* Tools → Settings offers daily Full scans while charging, optional private review alerts, local rule weights, screen credential lock and data erasure. Automated scans are off by default.
* Cases associates an application observation with a case, supports verification, notes and records of completed handoffs. Reports exports unencrypted PDF, JSON or a signed ZIP. Record the displayed fingerprint independently and verify the ZIP with scripts/verify_report.py. A signed report is not an encrypted report.

## Reproduce the build

Use Windows, JDK 17, Android SDK Platform 37.0, Build Tools 36.0.0 and Platform Tools. Set JAVA_HOME and ANDROID_HOME or configure Android Studio. First Gradle sync downloads artifacts from Google and Maven Central. Use dedicated emulators for connected tests because the runner can replace or uninstall packages.

```powershell
.\gradlew.bat assembleDebug testDebugUnitTest lintDebug
.\gradlew.bat connectedDebugAndroidTest
```

In this prepared workspace scripts/build.ps1 selects .tools automatically. scripts/release.ps1 -Build signs the release APK and AAB with the local upload key. A clean checkout requires a new or externally supplied signing identity for release. See [release operations](documentation/RELEASE_OPERATIONS.md) before generating any keys or rebuilding the indicator set. The source archive deliberately excludes private keys, DPAPI files, SDKs, emulator state and user reports.

## Harmless demo

1. On a dedicated emulator run Full, set the baseline, and examine AEGIS itself. Copy the signed APK to Downloads and select it from Lab. Compare SHA-256 with the release checksum.
2. Run the V2Test.contextAndOverlap and CoreTest.scoring tests to exercise synthetic capability combinations. Synthetic inputs are never added to the device inventory.
3. Import app/src/main/assets/demo.json as a **local analyst list**. Select test-data/synthetic.txt in Lab. Only this optional demonstration entry matches the harmless file. Remove local additions afterward.
4. Create a training case. Preserve the observation, verify it, record a note and save a signed report. Use the independent verification procedure in the operations guide.
5. Install a benign test application you own. Run another Full scan. Compare the newly visible package with the baseline. A differential report includes the selected scan and its compatible baseline deltas.

## Project guide

[Architecture](documentation/ARCHITECTURE.md) · [Detection](documentation/DETECTION_METHODOLOGY.md) · [Forensics](documentation/FORENSIC_METHODOLOGY.md) · [Privacy](documentation/PRIVACY.md) · [Threat model](documentation/THREAT_MODEL.md) · [Test report](documentation/TEST_REPORT.md) · [Interview guide](documentation/INTERVIEW_PREPARATION.md) · [Play checklist](play/DECLARATIONS.md) · [Comparison](research/FEATURE_COMPARISON.md)

[Dashboard](play/screenshots/01-overview.png) · [Scan results](play/screenshots/02-results.png) · [Privacy](play/screenshots/04-privacy.png) · [Signed indicators](play/screenshots/07-indicators.png) · [Controls](play/screenshots/08-controls.png)

Original code is MIT licensed. Published indicators retain the [ESET license](app/src/main/assets/ESET-LICENSE.txt). Third-party libraries and the Gradle wrapper retain their respective licenses. No affiliation, endorsement, live protection guarantee or parity with a commercial product is claimed.
