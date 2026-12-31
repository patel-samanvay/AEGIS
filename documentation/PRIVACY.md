# Privacy and data lifecycle

[In-app policy](../app/src/main/assets/privacy.txt) · [Static policy page for hosting](../play/privacy.html)

The application reads visible package counts after consent. User-initiated scans inspect package metadata, requested permissions, reported grants, components, available signing identities, readable code bytes and selected documents. The lab records paths and sampled URLs that may contain sensitive values. Cases can contain names, notes, custody statements and device details.

QUERY_ALL_PACKAGES supports the core inventory. Android profile boundaries persist. REQUEST_DELETE_PACKAGES enables a user-confirmed request. POST_NOTIFICATIONS is optional for review notices. WorkManager merges WAKE_LOCK, ACCESS_NETWORK_STATE and RECEIVE_BOOT_COMPLETED. AndroidX also declares a package-specific internal receiver permission. No INTERNET, external storage, camera, contact, location, accessibility service or root permission is requested.

Database record contents are compressed and encrypted with AES-GCM using a nonexportable Android Keystore key. Row types, opaque keys, sizes and timing metadata are not encrypted. The optional credential prompt gates the UI, not background decryption. Anyone able to unlock the Android profile can use it. There are no separate user accounts. Linked update documents grant continued read access until disconnected or erased. Document providers may sync outside AEGIS. Lab working copies are transient private files with best-effort cleanup at completion and next launch.

Scans are retained until local deletion. Tools → Settings → Erase local data cancels scanning, releases a linked document, deletes records and resets consent. Logical deletion cannot guarantee physical flash erasure. Uninstall removes local data and keys. External exports and source documents remain. Signed and ordinary exports are unencrypted. Store them in an approved location and delete or retain them according to your case policy.
