# Reference assessment

## Verified public information

The [Cyber Swachhta Kendra tools page](https://www.csk.gov.in/security-tools.html) points Android users to MicroWorld's eScan offering. Its [Play listing](https://play.google.com/store/apps/details?id=com.eScanAV.certin) describes device scanning, bot and malware detection, cloud signatures, a consolidated list of detections, user-selected removal and a privacy advisor. These are publisher statements, not independent efficacy measurements.

## Limits of the assessment

No authorized reference binary was present. Package com.eScanAV.certin comes from the listing URL. Its manifest, framework, permissions, signing keys, storage, network behavior, internal architecture, detection algorithms, database provenance and practical coverage remain unverified. No reference resources, traffic, binaries, disassembly or private services were used.

## Tooling

Read the [upstream REA documentation](https://github.com/morluto/rea) and inspected the existing local rea-agents 3.2.1 installation, CLI help and package support. The local checkout includes the built CLI and dependencies. Used its documented inspect-artifact command with JSON output on an intermediate **AEGIS** debug build only. It recognized an APK, calculated a digest and catalogued AndroidManifest.xml and classes.dex. This establishes container inspection, not verified semantic parsing of binary manifests or decompilation. No global installation, MCP registration, extraction, agent changes or live instrumentation were needed. To repeat with a configured REA CLI, run `rea inspect-artifact releases/AEGIS-v1.0.0-debug.apk --format json`. JADX and Apktool were absent from PATH. No proprietary binary required them. AEGIS uses Android's package parser and ZIP APIs independently of REA.

Keep any future authorized samples and extracted material outside this project. Research results here concern observable functions only.
