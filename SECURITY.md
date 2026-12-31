# Security and deployment

The 2.0 release candidate uses private encrypted records, a device-local signing identity and signed indicator packs. The local upload certificate is distinct from Android's debug certificate. The source is public. The app has not been submitted to Google Play. Limit deployment to controlled evaluation until the [release gates](play/DECLARATIONS.md) are met.

Use only authorized data. Treat all inbound files, app labels, feed descriptions, URLs and providers as untrusted. Reports leave the app in plaintext even when signed. Verify signatures against an independently recorded public fingerprint. Maintain separate original evidence and external chain records. Keep operator keys and credential backups outside source control.

Report defects privately to the maintainer using the support channel of your distribution. Supply the version, Android API level, sanitized reproduction steps and a benign minimal fixture. Never include a private key, real user inventory or case material in a public issue.

See [review and assumptions](documentation/THREAT_MODEL.md) and [operational guidance](documentation/RELEASE_OPERATIONS.md).
