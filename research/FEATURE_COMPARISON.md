# Functional comparison, v2

The [public reference listing](https://play.google.com/store/apps/details?id=com.eScanAV.certin) advertises cloud signatures, scanning for Android threats, privacy review and user-selected removal. These are publisher claims. There has been no head-to-head detection study.

| Area | AEGIS 2.0 | Comparison limit |
|---|---|---|
| Inventory and triage | Metadata, base and split file SHA-256, rule evidence and Android settings | Different implementations and coverage |
| Signatures | 153 published campaign digests plus optional local data | No commercial-scale cloud backend or continuously refreshed reputation service |
| Updates | Maintainer-signed files, optional scheduled refresh of a linked document | An operator must distribute the reviewed data |
| Automation | Daily charging-dependent checks and optional high-priority notifications | No live interception, runtime malware removal or guarantee of prevention |
| Investigation | Case records, signed ZIPs, evidence verification, timeline and snapshot comparison | Reference support unknown |
| Effectiveness | Deterministic known-answer and benign regression tests | No representative live-corpus sensitivity, specificity or comparative benchmark |

See [reference assessment](REFERENCE_ANALYSIS.md). No proprietary code or threat database was used. ESET's public indicator files were separately licensed and are credited in the application.
