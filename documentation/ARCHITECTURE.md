# Architecture

AEGIS v2 has one application module and one exported launcher activity. Kotlin files share a namespace and are organized into directories by responsibility. This keeps the testable rules free of Android UI dependencies.

```mermaid
flowchart TD
  UI[Compose screens] --> VM[Guardian ViewModel and StateFlow]
  VM --> Scanner
  Scanner --> PM[PackageManager]
  Scanner --> ZIP[Bounded streams and ZipFile]
  VM --> Rules[Rules and active indicator feed]
  VM --> Repo[Repository]
  Repo --> DB[(Private SQLite)]
  VM --> Diff[Timeline and snapshot comparison]
  VM --> Report[Report]
  Report --> SAF[User chosen output stream]
```

Guardian owns foreground work in viewModelScope on Dispatchers.IO. A single busy state serializes operations. The UI receives immutable snapshots through StateFlow. The screen stack survives configuration changes via the ViewModel. Process recreation reloads consent, settings, cases, scans, reviews and the baseline. It returns to the dashboard. An unfinished scan is not resumed. Opt-in scheduled Full scans run through a unique WorkManager request. DailyScan reads the encrypted controls, checks any linked signed document, performs a local scan when charging and issues an optional private alert. Android controls timing. The app has no INTERNET permission.

## Data layout

The records table has a composite key (kind, k, part) and a blob column. Each logical value is Gson JSON compressed with gzip and divided into 256 KiB parts to avoid large SQLite cursor cells. Rows for one write are inserted consecutively. Reading a keyed value orders parts by offset. Reading a category orders by insertion rowid. Schema revision 2 encrypts every compressed part with Android Keystore AES-256-GCM using an independent provider-generated IV and authenticated database name, row kind, key and offset. A transaction upgrades version 1 records in place. Opaque keys and row categories are visible.

| Kind | Key and contents |
|---|---|
| prefs, controls, pack, feed | Rules, consent, schedule, optional linked document, signed revision and local additions |
| scan, samples | Shared scan UUID links summary to the array of package observations |
| case | Case UUID, scope, investigator, state and device summary |
| evidence, payload | Shared evidence UUID links record to the preserved JSON string |
| review | Unique review with scan, package, rule, reason and decision |
| audit | Append-only application events, previous digest and entry digest |

Scan header, samples and audit entry commit together. Evidence and payload use another transaction. The application loads complete selected snapshots for comparison and report generation. Large inventories, many journal entries and long retention increase RAM and disk use. No automatic retention or background pruning. Export and erase when appropriate.

## Toolchain

[AGP 9.2 compatibility](https://developer.android.com/build/releases/agp-9-2-0-release-notes) specifies JDK 17, Gradle 9.4.1, Build Tools 36.0.0, built-in KGP 2.2.10 and support through API 37.0. The [Compose compiler plugin](https://developer.android.com/develop/ui/compose/compiler) matches Kotlin. Stable libraries are pinned in app/build.gradle. The Gradle distribution hash is pinned in the wrapper. DeviceRun shares collection logic. A coroutine mutex serializes installed scans, two foreground workers or one scheduled worker fill results in stable package order, and a per-scan lookup table indexes valid indicators. Report signing streams each file through a digest into a ZIP. The device signer signs the manifest. Android Keystore is independent of the Windows upload and feed signing keys. No remote APIs are included.
