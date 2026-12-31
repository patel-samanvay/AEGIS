# AEGIS · Android Endpoint Guardian and Investigation Suite

AEGIS helps you inspect installed Android apps, compare changes between scans, and document a forensic investigation. It works offline without root or the Android internet permission.

**[Download the signed APK · v2.0.0 · 1.52 MB](https://github.com/patel-samanvay/AEGIS/releases/download/v2.0.0/AEGIS-v2.0.0-release.apk)** · [SHA-256 checksum](https://github.com/patel-samanvay/AEGIS/releases/download/v2.0.0/SHA256SUMS.txt) · [Release notes](https://github.com/patel-samanvay/AEGIS/releases/tag/v2.0.0)

Android 8.0 or later · Target API 37 · Package `com.aegis.mobileforensics` · MIT license

> **Pre-release for controlled testing.** AEGIS has been tested on emulators. Its malware detection effectiveness has not been independently measured. A scan with no matches cannot establish that a device is safe.

<p align="center">
  <img src="play/screenshots/01-overview.png" width="30%" alt="AEGIS dashboard with Quick and Full scan actions">
  <img src="play/screenshots/02-results.png" width="30%" alt="Scan results grouped by review priority">
  <img src="play/screenshots/04-privacy.png" width="30%" alt="Privacy auditor for reviewing app access">
</p>

## Install the APK

1. Download `AEGIS-v2.0.0-release.apk` using the link above. GitHub's source ZIP contains the project code. The installable file is under **Releases → Assets**.
2. Compare the file's SHA-256 with the value below. On Windows, run the following command in the download folder.
3. Open the verified APK on an authorized test device and follow Android's installer prompts. If you temporarily allow your browser or file manager to install apps, revoke that permission afterward.
4. Review the inventory disclosure. Choose **Quick scan** for metadata or **Full scan** for file hashes and indicator matching.

```powershell
Get-FileHash .\AEGIS-v2.0.0-release.apk -Algorithm SHA256
```

| v2.0.0 verification | SHA-256 |
|---|---|
| APK file | `c2b0c2792832a96a2983b28201d3f594c73220dd0c9162e8ecce7622be7d1715` |
| Signing certificate | `5111d3610327b4e6b632db8301deb4aed7d0a5790484300c5cbe2b851fcc3eaa` |

With a single authorized test device connected, you can also run `adb install -r AEGIS-v2.0.0-release.apk` from the download folder.

**Upgrading from v1** — The v1 debug certificate differs from the v2 release certificate. Android blocks an in-place upgrade. Prefer a separate test device. Before uninstalling v1, preserve any important records externally. Uninstalling removes local data and keys, and exported reports cannot restore cases.

## Workflows

* Review the privacy disclosure before consenting. Quick scans visible metadata. Full adds SHA-256 for readable base and split APKs within a shared 1 GiB per-package budget. A Quick scan does **not** test files against the bundled hash list.
* Open Apps → Privacy auditor. Check each observation, review special access through Android settings, preserve evidence and document any false positive before requesting user-confirmed removal.
* Set a baseline in Results, then run a later scan of the same mode. Compare snapshots and examine the incident timeline. A change in visibility is not proof of uninstallation.
* Lab inspects one selected file up to 256 MiB. It never launches imported code. The bundled signed pack contains 153 public SHA-256 values curated from 14 ESET campaign directories. The small, historical sample set cannot establish a device is safe. Analysts may supplement it with local JSON or CSV.
* Tools → Threat intelligence verifies signed .aegis files. Link one managed document for automatic rechecks before daily scans. AEGIS does not download intelligence from a server. An operator must supply updated, reviewed packs.
* Tools → Settings offers daily Full scans while charging, optional private review alerts, local rule weights, screen credential lock and data erasure. Automated scans are off by default.
* Cases associates an application observation with a case, supports verification, notes and records of completed handoffs. Reports exports unencrypted PDF, JSON or a signed ZIP. Record the displayed fingerprint independently and verify the ZIP with scripts/verify_report.py. A signed report is not an encrypted report.

## Test results

All 22 JVM tests passed. The same nine device tests passed on each of three emulators. The final Full scan on each image completed with zero incomplete observations.

| Android emulator | Device tests | Visible apps scanned |
|---|---:|---:|
| Android 8.0 / API 26 | 9 / 9 | 98 |
| Android 15 / API 35 | 9 / 9 | 242 |
| Android 17 / API 37 · 16 KiB pages | 9 / 9 | 261 |

See the [test report](documentation/TEST_REPORT.md) for the test conditions, fixes and remaining gaps. Detection rates require a separate evaluation with a representative sample of apps.

## Reproduce the build

Use Windows, JDK 17, Android SDK Platform 37.0, Build Tools 36.0.0 and Platform Tools. Set JAVA_HOME and ANDROID_HOME or configure Android Studio. First Gradle sync downloads artifacts from Google and Maven Central. Use dedicated emulators for connected tests because the runner can replace or uninstall packages.

```powershell
git clone https://github.com/patel-samanvay/AEGIS.git
cd AEGIS
.\gradlew.bat assembleDebug testDebugUnitTest lintDebug
.\gradlew.bat connectedDebugAndroidTest
```

The debug APK is generated at `app/build/outputs/apk/debug/app-debug.apk`. Run `.\gradlew.bat installDebug` with only your test emulator connected. Debug builds use a separate local signing identity.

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
