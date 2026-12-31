# Detection methodology

## Scope and interpretation

The default is an AEGIS-signed snapshot of 153 unique SHA-256 values curated from 14 public [ESET campaign folders](https://github.com/eset/malware-ioc/tree/b32ec0c4fba9c45421d72749fe09ae8b703d318f). Revision b32ec0c4fba9c45421d72749fe09ae8b703d318f is pinned. The operator verified repository blob identities and format. No original malware files were acquired. AEGIS did not independently verify each sample classification. Some entries may represent campaign artifacts rather than installable APKs. The optional demo JSON contains one harmless training hash and is inactive by default. A positive exact match verifies equality with a listed digest. It cannot establish maliciousness or validate the publisher. Confidence describes an indicator supplier's assessment or rule context. Severity indicates review priority. Neither is a calibrated probability.

Quick and Full query package metadata. Only Full hashes readable installed base and split APKs with a total 1 GiB per-package budget. A changed update timestamp during acquisition invalidates the hashes. The lab hashes one user-selected stream with SHA-256 and legacy MD5 and SHA-1, then attempts archive parsing. Neither legacy digest drives an integrity or detection decision.

## Heuristics

Settings assigns an integer per rule. Zero disables it. Weights 1, 2, 3 and 4 give Informational, Low, Medium and High respectively. Overall priority takes the maximum, never a sum. The app displays incomplete collection separately. Without hits, missing information yields Inconclusive. A completed evaluation with no hit yields No findings within the scan scope.

| ID | Default | Condition | Common benign explanation |
|---|---:|---|---|
| CONTROL_SMS | 4 | Non-system app declares SMS/MMS plus a guarded accessibility service or admin receiver | Enterprise management or assistive software |
| SYSTEM_CONTROL | 3 | Same combination on an installed system app | Privileged management services |
| CONTROL_OVERLAY | 3 | Accessibility service with overlay permission | Assistive interfaces |
| BUNDLED_APK | 2 | Nested .apk path appears in the archive | App distribution or test fixtures |
| COMBINATION | 2 | Two or more distinct sensitive groups when no more specific permission rule matched | Calling, photography and messaging apps |
| DEBUG | 2 | Debuggable manifest flag | Internal testing |
| TARGET | 2 | Target API 1–27 | Legacy compatibility |
| SOURCE | 1 | Installed non-system package lacks installer attribution | Migration or unavailable metadata |
| DENSITY | 1 | Sample entropy above 7.8 bits per byte | Compressed or encrypted media |
| SIGNER | 1 | Multiple current signer fingerprints | Deliberate co-signing |

Sensitive groups here are SMS, overlay, accessibility, device administration, contacts, microphone, camera and location. Related permissions collapse to one group. The privacy interface groups names heuristically. The higher-priority SMS and overlay rules require specific permission names and component guards. Platform management permissions alone do not qualify. Capabilities are inferred from component guards. They do not prove activation. Weight 1 uses Low confidence. Other enabled heuristics use Medium. A decision requires contextual review. Verify the installed package identity and fingerprint with an independent source. Document dismissals and false positives with a reason. These annotations never rewrite the original observation or reduce raw totals.

## Indicator schema

Tools → Threat intelligence exports analyst additions when present, or the effective signed collection as plain data otherwise. JSON requires a version string and an indicators array. CSV uses this exact header and derives its version from its bytes.

```csv
type,value,source,confidence,description,added,expires
domain,example.org,Training,Low,Example only,2026-01-01T00:00:00Z,
```

Allowed types are sha256, certificate (64 lowercase hex characters for either), package (case-sensitive dotted identifier), domain (lowercase ASCII hostname) and ip (canonical IPv4). Confidence is Low, Medium or High. Times use ISO instants. Expiry can be empty. Reject invalid shapes, repeated type/value pairs, bad dates, unsafe leading spreadsheet characters and excessive sizes. Imports are limited to 1 MiB, 2,000 rows and 300 characters per field. Unsigned imports replace only the local additions. The signed list has precedence on duplicate type/value pairs. Preserve copies for reproducibility. Scan metadata stores a digest of effective feed JSON. A signed .aegis envelope uses ECDSA P-256 with SHA-256 over exact JSON bytes and a pinned public key. Older revisions and revisions more than one day ahead are rejected. The bundled snapshot is trusted as the installation floor. Linked updates require a user-selected document. Packs older than 90 days show a warning but remain available.

SHA-256 hits take priority as Confirmed signature match. Package, certificate and observed URL host hits are Medium. Only the first nonexpired hit of each type is shown per observation. Exact hostname comparisons do not cover subdomains or standalone literals outside sampled HTTP(S) URLs. No DNS resolution occurs. Rules compare static metadata, never network traffic.

## Archive limits

For single-file Lab analysis, at most 256 MiB input, 12,000 ZIP entries, 6 MiB central directory, 512 MiB total declared expansion, 200:1 per-entry ratio, 2 MiB manifest and 32 MiB resources table. No ZIP64, parent steps, absolute names, backslashes or duplicates. Paths are bounded to 512 characters and 600,000 characters in aggregate. No extraction to entry-named paths occurs. Analysis lists the first 500 entries plus DEX, nested APK and native file paths. It samples up to 1 MiB per entry and 4 MiB total, DEX first, keeping at most 100 distinct URLs. Entropy is Shannon entropy over the aggregate byte histogram. This misses obfuscated, dynamically generated, non-ASCII and unsampled content. Parser rejection retains hashes when the input stream itself was valid. A standalone split or unsigned archive may be rejected by Android.
