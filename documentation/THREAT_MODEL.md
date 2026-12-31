# Threat model and security review

The review uses [OWASP MASVS control groups](https://mas.owasp.org/MASVS/) as guidance. It is an internal design and code review without certification or independent penetration testing.

| Boundary | Exposure | Implemented control | Residual risk |
|---|---|---|---|
| STORAGE | Installed apps, documents, notes and reports | Encrypted SQLite record bodies, backup exclusions, opt-in secure screen, temporary file cleanup and deletion | Metadata, working memory, temporary files and exports remain sensitive. |
| CRYPTO | Substitution of evidence | SHA-256 over exact bytes, local hash chain, legacy hashes for display only | Offline signed ZIP requires separately trusted device fingerprint |
| AUTH | Unauthorized operator | Optional credential prompt on entry and after leaving, plus screenshot blocking while enabled | No per-investigator identity, MFA or hardware attestation |
| NETWORK | Data leakage, indicator callbacks | No INTERNET permission or active requests | Document providers may sync data separately |
| PLATFORM | Untrusted input, exported components, removal | Single launcher, system pickers, explicit package URI, system confirmation, no shell execution | External app identity can change between review and action |
| CODE | Malformed APKs, resource exhaustion, hostile feeds | Size limits, [ZIP path validation](https://developer.android.com/privacy-and-security/risks/zip-path-traversal), bounded reads, CSV/JSON checks and bound SQL arguments | Platform parsers run on device. No isolated parser process. Complex files, large inventories or slow providers may exhaust resources or delay cancellation. |
| RESILIENCE | Local tampering | Digest checks, transactional records, provenance fields | The release is signed and shrunk. No remote integrity attestation or external audit anchor |
| PRIVACY | Unintended collection | Initial consent, explicit optional scheduling and document linking, no silent telemetry, named export destination | Broad visibility and exported app lists are sensitive |

Assets include incident details and device metadata. Treat APKs, app labels, app icons, indicators, timestamps and provider responses as untrusted. Do not import unknown feeds into consequential cases. Files are not executed. Use an isolated test device with current patches for unknown samples. No adversarial malware corpus was evaluated.

Before operational distribution, evaluate organizational key recovery, parser isolation, authenticated analyst identity, dependency maintenance, accessibility, localization and device-specific performance. Signed update validation does not make an unsigned analyst list trusted. A compromised local process could use app keys even if it cannot extract them. The package visibility policy must be evaluated before any store submission.
