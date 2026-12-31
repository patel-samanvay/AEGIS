# Release operations

## Keys and continuity

The project uses three independent identities.

* The local Windows release APK and Android App Bundle use an RSA upload certificate. This is a new application identity for evaluation and potential Play enrollment. It has not been registered with Google. Before publication the owner must decide who controls updates, back up the material and enroll the upload certificate. Play may use a separate app signing identity.
* A separate P-256 maintainer key signs offline indicator packs. The application pins only its public key. An Android update is necessary to replace this trust anchor. ESET supplies indicator data and does not sign AEGIS packs.
* Each Android installation creates its own Keystore report signer and symmetric record key. Loss of that profile or keys can make records unrecoverable. Capture each signing fingerprint independently. A signature identifies a device-generated key, not a human investigator.

In the original workspace the upload store is .tools/signing/upload.p12 and the pack key is .tools/signing/updates.pem. The corresponding randomly generated passwords use Windows DPAPI for the current Windows user. Files ending in .dpapi alone are not portable backups. Arrange protected, independently recoverable key backups through your organization's key management process before a public release. Keep private keys, passwords and local reports out of Git and distribution archives.

## Build and update

Run scripts/build.ps1 for debug checks and scripts/release.ps1 -Build for a signed local build. The latter invokes assembleRelease and bundleRelease with process-scoped signing variables and clears them afterward. A new developer checkout can initialize its own upload key with scripts/release.ps1 -Initialize. This cannot update an installation using a different certificate. For CI, configure AEGIS_UPLOAD_STORE and AEGIS_UPLOAD_PASSWORD with a PKCS12 store using the aegis-upload alias. No secrets are included in the repository.

Run scripts/release.ps1 -Feed only from the signing workspace after review of the pinned metadata, campaign directories, SHA-256 files and upstream license. The signing helper requires Python, cryptography and curl. Review and update PIN and GROUPS in scripts/feed.py before building a new pack. Re-signing the same data without reviewing new indicators does not improve coverage. The script validates pinned upstream Git blob identities and checks hash syntax, deduplicates entries and signs the payload. Test and archive the result before distribution. A fork that does not own the original key must establish a new trust anchor and distribute a separate build. Never bypass signature verification.

Use Android's document picker to install a .aegis file once or link a document maintained by your organization. Linked files are checked before each scheduled scan. A provider must support persistable read grants and preserve document identity across updates. No server, auto-download feed or polling of ESET is bundled. Check update status on the Indicators screen. Importing an older pack or changing signed bytes is rejected. A signed revision may be rechecked idempotently. Clearing local records resets the accepted revision to the bundled floor.

## Verification and release

1. Review the merged release manifest with aapt2. Confirm identity, version code, SDK levels and absence of INTERNET and debuggable.
2. Run apksigner verify --verbose --print-certs on the APK and zipalign -c -P 16 4 on the signed file. Verify the AAB with jarsigner and bundletool validate. Self-signed Android certificates require fingerprint validation. They are not public Web PKI certificates.
3. Build temporary splits using bundletool, install them on an isolated emulator, and check startup, encrypted storage, Quick and Full and a signed export. Uploader tests with a temporary Android test key do not verify Play's future signing identity.
4. Run python scripts/package.py at the root. It assembles releases/v2.0.0/ using an explicit allowlist. Copy the matching R8 mapping from app/build/outputs/mapping/release before producing another build. The local archive for this candidate is under .tools/mappings with the AAB SHA-256 as its filename and a .txt extension. Keep it private.
5. Follow [Play submission worksheet](../play/DECLARATIONS.md). No credentials, policy hosting, public distribution, review request or Play account changes are automated.

## Report verification

Use Python 3.10+ and the cryptography library. Record the SHA-256 fingerprint independently from Reports before transferring the ZIP. A verifier who trusts only a key supplied inside the archive cannot determine its origin.

```powershell
python scripts/verify_report.py ".\AEGIS-signed.zip" $independentlyRecordedFingerprint
```

The script verifies the fingerprint, ECDSA signature, exact set of files and SHA-256 of every manifest entry without extracting them. Reject mismatches. It does not certify the underlying information, chain end, device integrity, operator identity or time.

## Local distribution checks

The current upload certificate SHA-256 is 5111d3610327b4e6b632db8301deb4aed7d0a5790484300c5cbe2b851fcc3eaa. Check it independently against your own approved signing identity before use. ValidatePlay.java uses Java's verifying JarFile reader to check the signer of each payload entry, plus the PNG dimensions. Its optional --encode-opaque argument stores fully opaque Android frames as RGB with a pixel equality check. The Play kit uses 1080 × 1920 captures from the signed app.

See [Android signing](https://developer.android.com/studio/publish/app-signing), [Play permissions](https://support.google.com/googleplay/android-developer/answer/10158779?hl=en), [Android Keystore](https://developer.android.com/privacy-and-security/keystore) and [WorkManager constraints](https://developer.android.com/develop/background-work/background-tasks/persistent/getting-started/define-work).
