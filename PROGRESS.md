# AEGIS development log

## Environment and research
Started in an empty project directory on Windows. No reference APK was supplied. Checked public references and initialized local Git. Verified Gradle and Microsoft JDK distributions against SHA-256 and SDK archives against Google's repository metadata. Prepared API 37, Java 17 and project-local tools.

## Scanner and detection
Built wrapper and initial project. First assemble failed to recognize the manually unpacked API 37 platform. Checking 37.0 package path. Added package parser, bounded ZIP preflight, stream hashes, rules and privacy classification.

## Build and investigation layer
Registered installed SDK using platform metadata from Google's repository XML. Wrapper assembleDebug succeeded with scanner code. Emulator API 35 booted. Implemented SQLite records, case audit chain, baseline comparisons, indicator validation, JSON and PDF export. Rebuilding.

## Automated core tests
14 JVM tests passed. Fixed PdfDocument lifecycle. Lint analysis crashed in AndroidX lifecycle detector, investigating. ADB confirmed test emulator boot. Compose shell, privacy consent and ViewModel in progress.

## Full UI and emulator
20 routes implemented. Debug APK assembled. Lint rerun completed with no errors. REA recognized the locally built APK. Initial connected suite passed navigation/scan and APK/PDF tests, exposed SQLite pragma misuse during deletion. Corrected query and added persistence regression for null grants, adjacent scan deltas and more UI coverage.

## Emulator verification and refinement
15 JVM and 3 connected tests passed. Installed APK, ran Full on 242 visible emulator packages (one incomplete), selected synthetic.txt via Downloads and confirmed the custom demo signature. Saved a real PDF and JSON through DocumentsUI and retrieved both for inspection. Refined permission weights after observing noisy results and fixed dark system bar contrast. Extended tests.

## Release verification
Final assemble, 16 JVM tests and three API 35 connected tests passed. Forced lint rerun gave zero errors and eight version notices. Verified the debug V2 signature and package metadata. Full baseline of 242 packages versus 243 detected the sole newly installed test package. Ten emulator screenshots, technical guides and research are under documentation and research. Packaging through scripts/package.py. Remaining limits are documented in TEST_REPORT.md.

## Packaging complete
Validated the packaged files against the working tree, recomputed both SHA-256 checksums and verified the staged APK's V2 signature. Extracted sources compiled offline using cached dependencies, and all 16 JVM tests passed again. Read back the differential JSON, confirmed 243 observations, a 242-package baseline, one newly visible package and a consistent audit chain. Stopped the test emulator. No publication.

## 2.0 foundation
Verified the v1 project and retained the v1 distributions. Preparing the API 35 test device, Android WorkManager, release minification, private signing material and pinned public threat intelligence.

## 2.0 detection, forensics and controls
Verified the pinned ESET source blobs and signed 153 indicators across 14 campaign directories. Integrated encrypted records, copy migration, signed case ZIPs, credential gate, custody logging, charging-only daily scans, optional notifications and signed document refresh. Updated full scan to read splits under a 1 GiB package budget. Initial emulator regression succeeded. Addressed the LocalActivity lint finding.

## 2.0 verification
22 JVM and 8 instrumented cases executed on API 35. First optimized release built and signed but cold launch failed in the generated AndroidX WorkDatabase constructor. Added explicit R8 protection and removed the unused foreground service permission. Release runtime checks pending.

## 2.0 release candidate
R8 fix verified in a signed cold launch. Final API 35 direct APK Full scanned 242 visible records with zero incomplete. API 37 bundletool split installation used 16 KiB pages and scanned 261 with zero incomplete. Both split digests matched the APKS archive. Verified a signed case ZIP and rejection of an edited payload. Fixed Android 17 Espresso incompatibility and reran eight instrumented cases each on 35 and 37 successfully. JVM 22 passed and lint has zero errors. Prepared Play assets and distribution docs. Android 8 runtime testing still pending.

## 2.0 packaging checks
Rebuilt the extracted sources offline and passed 22 JVM tests. Repeated the signed APK scan on 242 packages in 7,221 ms. Verified the upload certificate on 99 AAB payload entries and validated all eight Play screenshots, icon and feature graphic. Closed the Android 15 and 17 test emulators. No public upload or account changes.

## 20 December 2026 — corrected 2.0 candidate
Completed Android 8 runtime testing. Fixed the repository Closeable contract and Keystore handling of large records. Added a boundary regression with seven record lengths, rebuilt and signed with the original v2 identity. All nine device tests passed on each of API 26, 35 and 37 with zero skips. All 22 JVM tests passed, including an offline rerun from the extracted source. Debug lint has zero errors and nine warnings. Rechecked the release APK on API 35 and device-specific sets from the rebuilt AAB on API 26 and 37. Full scans examined 98, 242 and 261 visible apps respectively in ascending API order, with no incomplete observations. A system UI timeout on API 37 was cleared before a successful release retest. Preserved the R8 mapping privately. The new APK and AAB replace the earlier v2 builds. No publication.
