package com.aegis.mobileforensics

import java.time.Instant

fun compare(old:List<Sample>, fresh:List<Sample>,at:String):List<Event> = buildList {
    val a=old.associateBy { it.pkg }
    val b=fresh.associateBy { it.pkg }
    for(pkg in (a.keys+b.keys).sorted()) {
        val left=a[pkg]
        val right=b[pkg]
        fun change(detail:String) { add(Event(at,"Difference","Snapshot comparison",detail,pkg,inferred=true)) }
        when {
            left==null -> change("Newly visible • installation time may differ")
            right==null -> change("No longer visible • removal is unconfirmed")
            left.target==0 || right.target==0 -> change("Metadata incomplete • cannot compare reliably")
            else -> {
                fun delta(label:String,x:Any?,y:Any?) {
                    if(x!=null && y!=null && x!=y) change("$label • $x → $y")
                }
                delta("Version",left.version+" ("+left.code+")",right.version+" ("+right.code+")")
                if(left.signers.isNotEmpty() && right.signers.isNotEmpty())
                    delta("Signer • verify possible key rotation",left.signers,right.signers)
                delta("Base hash • may reflect update",left.sha256,right.sha256)
                delta("Split inventory",left.splits.sorted(),right.splits.sorted())
                right.splitHashes?.forEach { (name,hash) -> delta("Split hash • $name",left.splitHashes?.get(name),hash) }
                (right.permissions.keys-left.permissions.keys).forEach { change("New declaration • $it") }
                (left.permissions.keys-right.permissions.keys).forEach { change("Declaration gone • $it") }
                (left.permissions.keys intersect right.permissions.keys).forEach {
                    delta("Grant flag $it",left.permissions[it],right.permissions[it])
                }
                delta("Findings",left.findings.map { it.rule+":"+it.severity+":"+it.evidence }.sorted(),
                    right.findings.map { it.rule+":"+it.severity+":"+it.evidence }.sorted())
            }
        }
    }
}

fun observations(scan:Scan, samples:List<Sample>)=buildList {
    add(Event(scan.at,"Scan","AEGIS", "${scan.mode} • ${scan.count} records • ${scan.feed}"))
    for(s in samples) {
        s.installed?.let { add(Event(it,"Installation","PackageManager","First install timestamp",s.pkg)) }
        s.updated?.takeIf { it!=s.installed }?.let { add(Event(it,"Update","PackageManager","Last update timestamp",s.pkg)) }
        s.findings.forEach { add(Event(scan.at,"Detection",it.rule,it.description,s.pkg,it.severity)) }
    }
}
fun chronological(events:List<Event>)=events.distinct().sortedBy { Instant.parse(it.at) }
fun journal(event:Event,prev:String)=Journal(event,prev,digest((prev+json.toJson(event)).toByteArray()))
fun intact(rows:List<Journal>):Boolean {
    var prev=""
    for(row in rows) {
        if(row!=journal(row.event,prev)) return false
        prev=row.hash
    }
    return true
}
fun verified(payload:String,e:Evidence)=digest(payload.toByteArray())==e.sha256
