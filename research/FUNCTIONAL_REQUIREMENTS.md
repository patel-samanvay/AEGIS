# Functional verification targets

| Workflow | Observable acceptance condition |
|---|---|
| Start | Consent precedes app enumeration. An empty workspace displays an unscanned state. |
| Inventory | PackageManager supplies visible packages. Errors and missing hashes remain visible. |
| Quick vs full | Quick uses metadata. Full adds bounded base file hashing. Both can be cancelled. |
| File lab | System picker reads one document, hashes its bytes and attempts bounded static parsing. |
| Detection | Explain each hit. Keep exact hash identity, behavior assumptions, severity and analyst opinions separate. |
| Privacy | Group declarations and show unknown grant states. Allow review through Android settings. |
| Cases | Associate a selected observation with an investigator and retain its independent JSON digest. |
| Comparison | Compare like modes in time order. Treat disappearance as a visibility change. |
| Reports | Include scope, timestamps, case evidence status, observations, limitations and available changes. |
| Local control | No automatic uploads, root privileges, silent removal or persistent monitoring. |

See [test scope](../documentation/TEST_REPORT.md) for actual verification boundaries.
