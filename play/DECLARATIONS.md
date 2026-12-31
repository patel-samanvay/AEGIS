# Play submission worksheet

This file is a draft for the account holder. No Play listing, public policy URL, account or distribution track was created.

## Account and content

1. Confirm com.aegis.mobileforensics is available to this developer account. Version code is 2. The upload certificate belongs to this local project. Back up the signing material in a controlled location before enrollment. Use Play App Signing. Keep upload credentials separate from the Play app signing key. Directly installed APKs may require a separate installation from a Play-signed version.
2. Supply the verified developer name, real support email, privacy contact and any required verification details. Publish privacy.html at a stable, public HTTPS URL after adding your contact information. Update the in-app policy if operator or practices change.
3. Upload the release AAB on an internal track. Review pre-launch reports and test the delivered, Play-signed splits. Complete the app access, ads, content rating, target audience, country availability, privacy and permissions declarations using the actual final build.
4. If the personal developer account was created after November 13, 2023, follow the current closed-testing requirements. At review time the requirement was 12 testers continuously opted in for at least 14 days before applying for production access. See [Google Play testing](https://support.google.com/googleplay/android-developer/answer/14151465?hl=en).
5. Upload the 512 px icon, 1024 × 500 feature graphic and real phone screenshots. Review [listing requirements](https://support.google.com/googleplay/android-developer/answer/9866151?hl=en). Begin with a limited rollout after review and fix any platform-specific reliability problems.

## Permissions declaration draft

Installed app security review is the central user-facing function. After consent, AEGIS enumerates packages available to the current Android profile to examine their package metadata, signing identities, requested permissions, components and readable app files. It compares identifiers with local security indicators and helps users recognize changes between scans. Filtering to launcher activities or a predefined set of packages would omit unknown or non-launcher packages and prevent a meaningful security inventory. AEGIS does not use this information for advertising, analytics or resale. It has no INTERNET permission. Users control reports and can erase local records.

QUERY_ALL_PACKAGES requires a declaration and a positive eligibility decision by Google. Antivirus is among the permitted use cases. This does not assure approval for this specific product. Do not select or claim functionality the app does not perform. If Google requires narrower visibility, redesign the inventory, disclosure and coverage statements before submission. [Policy](https://support.google.com/googleplay/android-developer/answer/10158779?hl=en)

REQUEST_DELETE_PACKAGES is used only for the user-requested uninstall flow. POST_NOTIFICATIONS is optional for local scheduled review notices. WorkManager merges wake lock, boot and connectivity-state permissions for scheduling. The app does not use an Internet client or a foreground service. There is no accessibility service, VPN, contact access, general storage permission or device administration component.

## Review instructions

No login is required. Accept the inventory disclosure and tap Quick scan or Full scan. Open Results, Privacy auditor and an app to see review details. Tap Set as baseline, run the same mode again and open Compare snapshots. In Tools → Threat intelligence review the signed list. In Cases create a local case. Select a saved observation and collect evidence. Reports can be exported through a user-selected document provider. Workspace lock and scheduling are optional and off by default. A reviewer can access all primary screens without special credentials.

If Play requests a demonstration video, use an isolated test device with a synthetic case, show the full disclosure and scan workflow, explain non-launcher visibility and show Android's confirmation step. Never upload real investigations or installed app lists from personal devices.

## Data safety draft

No data is sent to the developer or an analytics or advertising platform by this build. All processing is local. For the form, review on-device processing and user-initiated transfer exceptions in the [Data safety guidance](https://support.google.com/googleplay/android-developer/answer/10787469?hl=en). Confirm final distribution, bundled SDKs, document providers and any operator-controlled services before declaring no collection or sharing. Do not describe the plaintext exports as encrypted. Personal data may appear in installed app inventories, notes and URLs. Network providers selected by the user operate separately. No online account exists. Local deletion is in Tools → Settings. External exports must be deleted separately.

## Release gates

Physical device and OEM testing, long-duration battery and thermal measurements, accessible screen-reader flows, credential enrollment and recovery, representative detection benchmarking, independent assessment, a public privacy policy, signing backup and Play review remain required for the proposed production rollout. No enterprise certification, antivirus efficacy percentage or government association is asserted.
