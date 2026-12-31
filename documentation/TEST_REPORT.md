# AEGIS v2.0.0 verification

Test environment on 19–20 December 2026 used Windows x64, Microsoft JDK 17.0.21, Android SDK Platform 37.0, Build Tools 36.0.0, Gradle 9.4.1, AGP 9.2.0, Kotlin 2.2.10 and bundletool 1.18.3. Tested on dedicated hardware-accelerated Android emulators. No physical handset was connected.

## Automated checks

| Task | Result |
|---|---|
| assembleDebug, assembleRelease, bundleRelease | Passed. Release code and resources shrunk with R8. Debuggable absent from release. |
| testDebugUnitTest | 22 tests passed across CoreTest and V2Test. |
| connectedDebugAndroidTest on API 26 | 9 tests passed, zero skips, including seven additional AES-GCM boundary sizes. |
| connectedDebugAndroidTest on API 35 | 9 tests passed, zero skips. |
| connectedDebugAndroidTest on API 37 | Same 9 tests passed, zero skips. 16,384-byte system pages verified. |
| lintDebug | Zero errors, nine version availability notices. Gradle also reports upcoming Gradle 10 compatibility work. |
| Signed APK | Android v2 signing scheme verified. AAPT reports min 26, target 37, version 2.0.0 (2). |
| Signed AAB | bundletool validated, generated APK sets and installed a device-specific set on API 37. This used a temporary Android test signing key for the generated splits. No Play-managed certificate was involved. |
| Play assets | Verified the 512 × 512 icon, 1024 × 500 graphic and eight RGB PNG screenshots captured from the release at 1080 × 1920. |
| Extracted source | Clean offline debug build passed using the local dependency cache. All 22 JVM tests passed again. |

The JDK jarsigner verification exited successfully with warnings about a self-signed certificate, absent timestamp, file attributes and JAR stream entry order. The verifying JarFile reader checked all 99 non-META-INF entries against the upload certificate fingerprint. META-INF contains only the JAR signing metadata. These local checks cannot predict Google Play acceptance.

The tests exercise stream limits and cancellation, malformed ZIP rejection, static archive inventory, grant persistence, CSV and JSON validation, expiry, overlap rules, explanation priority, disposition handling, split hashing logic, report serialization, event order, snapshot deltas and tamper checks. The nine instrumentation cases cover navigation, recreation, scan comparison, real package parsing, PDF pagination, encrypted migration from a synthetic v1 database, AES-GCM row binding and alteration rejection, custody and signed reports, consent and scheduled collection, and authenticated update rollback and retention behavior. Unit tests cover rejection of old revisions. The scheduled job's body was also exercised independently of WorkManager.

## Observations on optimized builds

* The rebuilt AAB-derived installation on Android 8 examined 98 visible packages. Quick took 832 ms and Full took 1,847 ms. Both completed without incomplete observations. Priority counts describe findings and can exceed the number of packages.

* The rebuilt directly signed APK on Android 15 examined 242 visible packages. Quick took 1,234 ms and Full took 8,711 ms. Both returned no incomplete observations, zero High, one Medium, 32 Low and one Informational result. Full found no exact hits. Earlier candidate Full runs took 9,637 ms and 7,221 ms on this emulator.
* The rebuilt AAB-derived installation on Android 17 examined 261 packages in 854 ms for Quick and 5,561 ms for Full, with zero incomplete observations. On the previous candidate the same flows took 1,823 ms and 9,432 ms. In that run both English and x86_64 split SHA-256 values displayed by the app matched independently hashed entries in the generated APKS archive.
* The previous v1 build examined 242 visible packages in 9,878 ms and skipped one large base file. These isolated times are descriptive only. Hardware load, OS caches, emulator image and scan scope vary. No controlled speedup or battery claim follows.
* A training case was created using the 19 December release candidate UI, an observation collected and verified, then a signed ZIP saved using DocumentsUI. The verifier used a fingerprint recorded separately from Reports. All five signed files matched. Altering the JSON by one byte caused rejection.
* On an earlier optimized v2 candidate, the real periodic worker completed an initial scheduled scan after enabling daily scans. Android controls timing. No multi-day reliability study or physical device notification delivery study was run.
* In the deterministic matcher regression, all 153 listed SHA-256 values matched and 1,000 different synthetic string hashes did not match. This checks exact lookup only. These are not measurements of sensitivity, specificity or false positive rates for real apps. No live malware was used.

## Failures discovered and corrected

Testing the minimum API exposed a ClassCastException in Kotlin use() on SQLiteOpenHelper, which affected the scheduled worker. Repository now explicitly implements Closeable. The Android 8 Keystore provider also failed to read a valid 256 KiB encrypted database part in a single call. Bounded 16 KiB calls on API 26 and 27 restored round trips without changing the stored format. Tests verified the original 256 KiB part, wrong-row rejection and seven additional sizes from 16,368 through 262,143 bytes. Each modified tag was rejected. API 27 was not tested separately.

The first minified build lost a reflective constructor used by WorkManager's generated Room database and crashed on startup. Added targeted R8 rules and repeated cold-start tests. Lint caught an activity lookup issue. The lock gate now uses LocalActivity. A broad permission grouping elevated platform management permissions on the test image. High-priority rules now require explicit service or receiver guards and differentiate preinstalled components. On API 37 Espresso 3.5.0 failed at InputManager.getInstance before three tests could run. Updating the test-only dependency to 3.7.0 resolved this on both devices.

During a later API 37 boot, the emulator logged timeouts in System UI, Google Play services and Android System Intelligence. A System UI dialog obscured the release consent screen. The event log identified those system processes and showed no AEGIS crash or timeout. The nine instrumented tests passed independently. After choosing Wait and relaunching, disclosure, Quick, Lab and Full all completed.

## Boundaries

The runtime checks cover three emulator images. They exclude a physical OEM matrix, enrolled device credential success and recovery tests, a 24-hour soak, independent MASVS assessment, Play pre-launch reports, signed remote operator rollout, production detection benchmarks and an adversarial parser campaign. No user apps were removed. The lab may omit a debug flag that Android exposes for the installed package. The app does not claim complete APK coverage or antivirus equivalence.
