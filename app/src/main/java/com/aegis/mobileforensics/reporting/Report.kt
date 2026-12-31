package com.aegis.mobileforensics

import android.graphics.Paint
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import java.io.OutputStream

data class Report(val title:String="AEGIS • Investigation report", val version:String="2.0.0",
    val generated:String=now(), val case:Case?, val device:String, val scan:Scan,
    val applications:List<Sample>, val evidence:List<Evidence>, val timeline:List<Event>,
    val baseline:Scan?, val differences:List<Event>, val reviews:List<Review>, val auditIntact:Boolean,
    val limitations:String="Visible packages or one selected file only. Static observations, not behavior. Full v2 checks accessible base and split APKs within limits. Indicators require review. Case evidence may refer to other scans. Integrity checks cover local copies only.") {
    val summary=applications.flatMap { it.findings }.groupingBy { it.severity }.eachCount()
    val scope="Selected ${scan.mode} scan • ${applications.size} observations • ${applications.count { it.errors.isNotEmpty() }} incomplete • active case records if selected"
    fun write(output:OutputStream,pdf:Boolean) {
        if(!pdf) output.bufferedWriter().use { json.toJson(this,it) }
        else render(output)
    }

    private fun render(output:OutputStream) {
        val doc=PdfDocument()
        try {
            val paint=Paint(Paint.ANTI_ALIAS_FLAG)
            var page:PdfDocument.Page?=null
            var number=0
            var y=830f
            fun next() {
                page?.let(doc::finishPage)
                require(++number<=400) { "Report too long for PDF. Use JSON." }
                val p=doc.startPage(PdfDocument.PageInfo.Builder(595,842,number).create())
                page=p
                paint.textSize=10f
                paint.typeface=Typeface.DEFAULT_BOLD
                paint.color=Color.rgb(0,91,99)
                p.canvas.drawText("AEGIS    /    INVESTIGATION     •     $generated",36f,34f,paint)
                p.canvas.drawText("AEGIS  2.0.0      /      PRIVATE                                      $number",36f,820f,paint)
                y=65f
            }
            fun line(value:String,head:Boolean=false) {
                var s=value.replace(Regex("[\\p{Cntrl}]")," ")
                if(head) y+=8f
                while(s.isNotEmpty()) {
                    if(y>790f) next()
                    paint.textSize=if(head) 14f else 10f
                    paint.typeface=if(head) Typeface.DEFAULT_BOLD else Typeface.DEFAULT
                    paint.color=if(head) Color.rgb(0,91,99) else Color.rgb(22,37,55)
                    val end=paint.breakText(s,true,510f,null).coerceAtLeast(1)
                    val n=if(end<s.length) s.lastIndexOf(' ',end).takeIf { it>end/2 } ?: end else end
                    page!!.canvas.drawText(s.substring(0,n),36f,y,paint)
                    y+=if(head) 21 else 15
                    s=s.substring(n).trimStart()
                }
            }
            try {
                line(title,true)
                line(case?.let { "${it.title} • ${it.key} • ${it.investigator} • ${it.status} • ${it.description}" } ?: "Unassigned scan")
                line(device)
                line(scope)
                line("${scan.at} • ${scan.key} • ${scan.feed} • ${scan.duration} ms")
                scan.feedDigest?.let { line("Effective indicator list SHA-256   $it") }
                line("Findings by severity",true)
                levels.reversed().forEach { line("$it   ${summary[it] ?: 0}") }
                line(limitations)
                for(s in applications) {
                    line("${s.label}  /  ${s.risk()}",true)
                    if(s.target>0) line("${s.pkg} • ${s.version} (${s.code}) • target ${s.target}")
                    line("${s.bytes ?: "Unknown"} bytes")
                    line("SHA-256   ${s.sha256 ?: "Unavailable"}")
                    s.sha1?.let { line("Legacy SHA-1   $it    MD5   ${s.md5}") }
                    s.splitHashes?.forEach { (name,hash) -> line("Split $name   $hash") }
                    s.signers.forEach { line("Certificate SHA-256   $it") }
                    s.errors.forEach { line(it) }
                    s.findings.forEach {
                        line("${it.severity} • ${it.rule} • ${it.description} • ${it.confidence} confidence")
                        line(it.evidence)
                        line(it.action+" "+it.limitation)
                    }
                }
                line("Evidence   /   journal intact = $auditIntact",true)
                evidence.forEach { line("${it.at} • ${it.key} • ${it.source} • ${it.method} • ${it.integrity} • ${it.sha256}") }
                reviews.forEach { line("${it.pkg} • ${it.rule} • ${it.decision} • ${it.reason}") }
                line("Comparison   /   ${baseline?.at ?: "No compatible baseline"}",true)
                differences.forEach { line("${it.pkg} • ${it.detail}") }
                line("Timeline   /   UTC",true)
                timeline.forEach { line("${it.at} • ${it.type} • ${it.source} • ${it.pkg} • ${it.severity} • ${it.detail}") }
            } finally { page?.let(doc::finishPage) }
            doc.writeTo(output)
        } finally { doc.close() }
    }
}
