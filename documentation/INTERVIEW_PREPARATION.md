# Interview preparation

## Two-minute walkthrough

AEGIS is an offline Android triage application. Show consent and the unscanned dashboard first. Run Quick to demonstrate PackageManager observations. Open an app, distinguish grants from capabilities and show how a finding can be reviewed. Set the scan as baseline. Run another Quick scan after a controlled change on the emulator. Explain why disappearance is ambiguous. Import the optional analyst demo JSON, then in the lab choose the synthetic file and distinguish hash identity from malware attribution. Preserve its observation in a case, verify it, add a note and export a report.

The engineering focus is explainability and repeatability. The app ships a small, signed historical sample of public indicators. It does not have a continuously updated reputation service. Its highest-risk inputs are untrusted archives and case exports. Its most important limitations are visibility, static analysis, local trust and user-controlled device time.

## 30 technical questions and answers

1. **Where does the UI get its data?** Guardian exposes StateFlow. Compose displays the selected scan, active case, visible count and current operation. The initial device status has no scan until one completes.
2. **Why one activity?** The routes share one selected observation and case. A small stack and a single ViewModel reduce coordination across Android components.
3. **How is work kept off the main thread?** The ViewModel launches scan, persistence and export tasks on Dispatchers.IO. Busy state blocks simultaneous workspace mutations.
4. **What survives recreation?** Rotation preserves the ViewModel. A new process reloads SQLite records and preferences. It does not resume the previous operation.
5. **What is Quick scanning?** It enumerates visible packages, reads metadata, component declarations, grant flags and signer fingerprints, then evaluates the rules.
6. **What does Full add?** It streams readable installed base and split APKs through SHA-256 under a 1 GiB per-package budget. It does not traverse private app storage.
7. **Why request broad visibility?** The inventory must include non-launcher packages visible to the current profile. Policy review would be necessary before Play distribution.
8. **Can AEGIS recover other apps' private databases?** No. It respects Android application isolation and reads public package metadata, readable code files and user-selected documents.
9. **How does cancellation work?** Cooperative checks run between packages, hash chunks and ZIP entries. Blocking platform calls can delay cancellation. The database transaction checks before commit.
10. **How are file imports handled?** The system picker grants access to a URI. AEGIS streams to a private temporary file while hashing, checks the container and asks Android for archive metadata.
11. **Why not parse a text manifest?** APK manifests commonly use binary Android XML. PackageManager handles the platform format and can reject unsupported packages.
12. **How do you address malicious ZIP entries?** Bound directory and entry counts, sizes, ratios and samples. Reject unsafe paths and duplicates. Never write a file using an entry name.
13. **What does an entropy finding mean?** The sampled bytes have a near-uniform distribution. Compression is a benign explanation. Entropy alone has low evidentiary value.
14. **How do you identify signing keys?** The app hashes encoded signing certificates returned by Android. Current signers are compared as sorted lists. Signing history is shown when Android reports it. Automatic attribution of key rotation remains out of scope.
15. **Why retain MD5 and SHA-1?** Legacy lab identification only. SHA-256 drives exact matching and evidence verification.
16. **Does a matching hash prove malware?** No. It ties bytes to a local list entry. The optional demo entry matches harmless text. The signed collection is limited to 153 published hashes. Feed selection and source confidence determine interpretation.
17. **How do heuristic weights work?** Each enabled weight maps directly to severity. Maximum severity drives the headline. Related declarations collapse into groups so repeated permissions do not inflate scores.
18. **What changed during emulator testing?** A broad combination check elevated ordinary system packages. It now defaults to Low. A precise SMS plus guarded service or admin receiver combination takes precedence. It defaults to High for non-system apps and Medium for system apps.
19. **How is confidence different?** Confidence expresses support for a signal or supplied assessment. Severity orders review. A matching low-confidence feed item can still be important to investigate.
20. **How are false positives stored?** A review references the scan, package and rule. A reason is required. The original finding remains available for audit.
21. **Does a requested permission prove use?** No. An installed grant flag is a snapshot. Special access may be disabled. An imported APK has no observed grants.
22. **How does passive intelligence work?** Match normalized candidate identifiers locally, skip expired indicators and never contact extracted hosts. Signed updates advance a version floor. Local additions are separate and do not replace the signed list.
23. **Why SQLite and chunking?** Transactions tie related records together. Chunking compressed JSON and encrypting individual parts avoids placing an entire large inventory in one cursor cell. Loading a selected snapshot still costs memory.
24. **What exactly is evidence?** A separately preserved JSON payload containing a scan header and a selected application observation. The case record stores its identifier, metadata, expected digest and verification status.
25. **How can an examiner verify an export?** Hash the exact exported JSON bytes with SHA-256 and compare to the evidence record. Whitespace changes will change the digest. Secure the expected value independently.
26. **What does the journal protect?** Recomputing chained hashes exposes ordinary edits. It cannot detect a complete rewrite or prove the chain end without an independently trusted reference.
27. **How are timeline entries interpreted?** Package timestamps come from Android. Scan and review times are recorded locally. Differences are inferred at comparison time from two observations.
28. **Which snapshot changes matter?** Check visibility, version, signers, available base hashes, new or removed declarations, grant flags and findings. Check for updates and rotation before escalating.
29. **How is reporting bounded?** JSON streams structured content. PdfDocument wraps lines based on measured width, starts new pages and limits the page count. The system document provider controls storage.
30. **What would you improve before operational use?** Validate against an authorized representative corpus, measure false positives, isolate parsers, protect case data with stronger authentication and key management, validate the signing operation independently and test more devices.
