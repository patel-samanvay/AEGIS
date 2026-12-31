# Engineering decisions

* Use API 37.0 with AGP 9.2, built-in Kotlin and matching Compose compiler. Keep SDK, Gradle home and test device local to this checkout.
* A security inventory needs broad package visibility. Request QUERY_ALL_PACKAGES and explain the scope before scanning. No INTERNET or storage permissions. Use system document pickers and system uninstall prompts.
* Separate installed snapshots from imported APKs. Compare like scan modes and retain uncertainty for missing data. Keep raw observations independent of investigator dispositions.
* Use the platform binary package parser after bounded ZIP checks. Never load imported classes or render imported resources.
* Use a demo-only hash plus analyst-managed local indicators. No production malware claims.

* Keep imported and installed metadata distinct. Android did not expose the archive debug flag in one lab test. Do not infer security from missing flags.
* Keep evidence as a digest-bound JSON copy. This reduces retention of untrusted executables. The audit chain is unkeyed, so an external digest reference remains necessary.
* Keep scans foreground-only. No scheduled or VPN monitoring, ML or automatic actions in this release. Optional features need separate validation.
* MIT license for original code. Debug distribution for evaluation only.

## Version 2.0 changes
* Previous foreground-only and unsigned-demo decisions apply to v1. V2 adds opt-in WorkManager, a separate signed ESET-derived pack and user-local analyst additions. No internet client. Signed packs can be replaced in a linked document, including by an organization's managed provider.
* SQLite schema 2 encrypts every compressed part with a fresh Android Keystore GCM invocation. Device credential locking gates the interface independently so authorized scheduled work can run without an interactive prompt.
* Two manual scan workers and one scheduled worker bound I/O concurrency. Hash budget is 1 GiB per installed application including splits. Lab limits remain 256 MiB. No unverified hash cache.
* Use separate Windows protected upload and maintainer keys and independent Android report signers. Public deployment requires operator backup and Play enrollment.
* Android 8 needs explicit Closeable support for the database helper. For API 26 and 27, send records to Keystore in bounded 16 KiB calls with a single authenticated final result. The IV, tag, row binding and database format stay unchanged. Verified the 256 KiB maximum part and sizes around the provider boundary on API 26.
