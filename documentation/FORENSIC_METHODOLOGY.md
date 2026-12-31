# Forensic methodology

## Collection protocol

1. Document authority, scope and device condition before starting. Installing or running a tool can change the device. Record time accuracy and external observations independently.
2. Create a case with title, investigator and description. AEGIS stores its UUID, device model, OS, patch level and creation instant.
3. Run a device scan or choose a file. Inventory is limited to the current profile and visible packages. Full reads accessible base files and individual split APKs up to 1 GiB total per package. The lab reads the selected file without installing it.
4. Open a result and choose Collect evidence while the case is open. AEGIS retains the UTF-8 JSON observation and scan header in a separate record. **It does not preserve original APK bytes.** Secure any originals separately. The record has its own UUID, timestamp, source, acquisition method and SHA-256. The payload hash normally differs from the APK digest.
5. Verify the stored copy. The verifier hashes the original JSON text again rather than serializing a reconstructed object. The exact JSON export rechecks it before writing. Compare an exported copy with `Get-FileHash -Algorithm SHA256` and document the result. Keep a separate controlled copy of the expected digest.
6. Add notes, review permission declarations and capture the state before remediation. Verify the record before logging a completed custody handoff with its recipient and purpose. The app rechecks the digest and records the statement locally. It cannot confirm delivery or independently authenticate the named people. Closing a case stops collection and note entry until reopened. Selecting or reopening a case leaves a journal record.

## Chronology and difference analysis

Internal times are UTC instants from the device clock. The UI presents local time and accepts UTC date filters. Installation and update dates are values supplied by Android. They can predate collection. Detection timestamps refer to the scan. An inferred change occurred somewhere between observations. The app cannot determine exactly when or why.

Set a Quick or Full baseline from Results. Run another scan of the same mode. The comparator joins observations on package identifier. It checks newly visible and absent packages, versions, current signer sets, permissions added or gone, known grant flags, available SHA-256 digests and rule evidence. Comparison requires a later timestamp. Timeline also includes changes from the preceding same-mode snapshot when distinct from the baseline. File analyses do not participate. A missing package can reflect profile policy, visibility, removal or transient collection errors. Legitimate updates, key rotation or rule changes can explain results. Unknown grant or hash values are never silently equated with revocation or modification.

Timeline combines the shared investigator journal with events for the selected scan. Filter by case UUID to see explicitly associated actions. The journal hash is SHA-256 of the previous hexadecimal digest concatenated with serialized event JSON, beginning with an empty string. Recomputing the sequence detects ordinary edits. Someone able to rewrite storage could replace or truncate the chain. Encrypted database parts add authenticated storage. Signed ZIP exports bind the recorded journal head, selected report and current case payloads to a device key. The ZIP does not contain the complete global journal. Secure an external copy of the head and the signer fingerprint. There is no secure time source or remote witness.

## Reporting boundaries

Reports include the complete selected scan plus metadata for evidence in the active case, case journal entries, common events, reviews for the selected scan and any comparable baseline differences. They do not automatically combine all historical scan payloads in a case. Export individual records or a report per scan as needed. JSON preserves structured details. PDF summarizes observations, wraps lines and caps generation at 400 pages. Use JSON for very large inventories. Ordinary exports are plaintext. The signed ZIP also contains plaintext. It includes a PDF and JSON report, raw evidence JSON for the active case, a public key, the journal head, a hash manifest and an ECDSA signature. It refuses to certify a mismatched chain or evidence record. See [verification](RELEASE_OPERATIONS.md). Review before sharing and record recipient, time and transfer method separately.

No root, physical acquisition, live memory, sandbox bypass, deleted-file recovery, private app databases or continuous monitoring. AEGIS is a triage aid. Its output alone does not establish evidentiary admissibility.
