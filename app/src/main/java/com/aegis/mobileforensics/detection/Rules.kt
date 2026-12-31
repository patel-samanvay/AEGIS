package com.aegis.mobileforensics

import java.time.Instant

val defaults = linkedMapOf("CONTROL_SMS" to 4, "COMBINATION" to 2, "DEBUG" to 2, "TARGET" to 2, "SOURCE" to 1,
    "DENSITY" to 1, "SIGNER" to 1, "CONTROL_OVERLAY" to 3, "BUNDLED_APK" to 2,
    "SYSTEM_CONTROL" to 3)

class IndicatorIndex(feed:Feed, at:Instant) {
    private val byValue=feed.indicators.asSequence()
        .filter { it.expires.isBlank() || Instant.parse(it.expires).isAfter(at) }
        .groupBy { it.value }
    fun candidates(s:Sample)=sequence {
        yield(s.pkg)
        s.sha256?.let { yield(it) }
        yieldAll(s.splitHashes.orEmpty().values)
        yieldAll(s.signers)
        yieldAll(s.archive?.hosts.orEmpty())
    }.flatMap { byValue[it].orEmpty() }
}
fun assess(s:Sample, feed:Feed, weights:Map<String,Int> = defaults, at:Instant=Instant.now(),
    index:IndicatorIndex=IndicatorIndex(feed,at)): Sample {
    val out = mutableListOf<Finding>()
    val seen = mutableSetOf<String>()
    for(i in index.candidates(s)) {
        val hit = when(i.type) {
            "sha256" -> i.value == s.sha256 || i.value in s.splitHashes.orEmpty().values
            "package" -> i.value == s.pkg
            "certificate" -> i.value in s.signers
            else -> i.value in s.archive?.hosts.orEmpty()
        }
        if(!hit || !seen.add(i.type)) continue
        val exact = i.type == "sha256"
        val origin=if(exact && i.value!=s.sha256) "Split ${s.splitHashes?.entries?.find {it.value==i.value}?.key} • " else ""
        out += Finding("IOC-${i.type}", i.description, "$origin${i.value} • ${i.source}",
            if(exact) levels.last() else "Medium", i.confidence,
            "Validate the source and preserve evidence before acting.",
            if(exact) "Exact local hash only. A match does not prove malware." else "Static identifiers may be shared or unused.")
    }
    fun flag(rule:String, title:String, evidence:String, limit:String, action:String) {
        val w = weights[rule] ?: defaults.getValue(rule)
        if(w>0) out += Finding(rule,title,evidence,levels[w-1],if(w==1) "Low" else "Medium",action,limit)
    }
    val groups = s.permissions.keys.filter { it.startsWith("android.permission.") ||
        it.startsWith("Capability:android.permission.") || '.' !in it }.map(::category).toSet()
    val sensitive = groups.intersect(setOf("SMS","Overlay","Accessibility","Device admin","Contacts","Microphone","Camera","Location"))
    val access="Capability:android.permission.BIND_ACCESSIBILITY_SERVICE" in s.permissions
    val admin="Capability:android.permission.BIND_DEVICE_ADMIN" in s.permissions
    val sms=s.permissions.keys.any {
        it.removePrefix("android.permission.") in setOf("READ_SMS","RECEIVE_SMS","SEND_SMS","RECEIVE_MMS","WRITE_SMS")
    }
    val overlay="android.permission.SYSTEM_ALERT_WINDOW" in s.permissions
    if(s.system && sms && (access || admin))
        flag("SYSTEM_CONTROL","Messaging and control in a system app",sensitive.sorted().joinToString(),
            "Preinstalled services can legitimately declare these roles. System status does not establish safety.",
            "Check system updates and review special access.")
    else if(sms && (access || admin))
        flag("CONTROL_SMS","Messaging with a control capability",sensitive.sorted().joinToString(),
            "A declared service may be inactive. Verify the actual special access state.","Review accessibility and admin settings.")
    else if(access && overlay)
        flag("CONTROL_OVERLAY","Accessibility and overlays","Accessibility service and SYSTEM_ALERT_WINDOW",
            "These can support assistive interfaces. Declarations do not establish use.","Review both special access settings.")
    else if(sensitive.size >= 2) flag("COMBINATION","Multiple sensitive capabilities",sensitive.sorted().joinToString(),
        "Declarations do not establish use. Legitimate apps may need these together.","Review each capability in Settings.")
    val nested=s.archive?.entries.orEmpty().filter { it.endsWith(".apk",true) }
    if(nested.isNotEmpty()) flag("BUNDLED_APK","Embedded Android packages",nested.take(4).joinToString(),
        "Installers and test suites may bundle apps.","Confirm package provenance. Embedded code was not run.")
    if(s.debug) flag("DEBUG","Debug build","FLAG_DEBUGGABLE","Common in development.","Check the distribution channel.")
    if(s.target in 1..27) flag("TARGET","Legacy target","API ${s.target}","Compatibility alone is inconclusive.","Check for an update.")
    if(!s.system && s.installed!=null && s.installer==null) flag("SOURCE","Installer unavailable","No source returned",
        "Visibility or device migration can obscure the source.","Verify provenance.")
    if((s.archive?.entropy ?: 0.0)>7.8) flag("DENSITY","Dense byte sample","Entropy ${s.archive?.entropy}",
        "Compression and media can explain this.","Review archive contents.")
    if(s.signers.size>1) flag("SIGNER","Multiple signers",s.signers.joinToString(),
        "Multiple signers may be intentional.","Compare with the publisher's fingerprints.")
    return s.copy(findings=out.sortedByDescending { levels.indexOf(it.severity) })
}
