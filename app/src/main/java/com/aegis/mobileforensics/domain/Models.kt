package com.aegis.mobileforensics

import java.time.Instant
import java.util.UUID
import com.google.gson.GsonBuilder

val json = GsonBuilder().serializeNulls().disableHtmlEscaping().create()
fun id() = UUID.randomUUID().toString()
fun now() = Instant.now().toString()

data class Finding(val rule:String, val description:String, val evidence:String,
    val severity:String, val confidence:String, val action:String, val limitation:String)

data class Sample(
    val pkg:String, val label:String=pkg, val version:String="", val code:Long=0,
    val min:Int=0, val target:Int=0, val system:Boolean=false, val installer:String?=null,
    val installed:String?=null, val updated:String?=null, val bytes:Long?=null,
    val sha256:String?=null, val sha1:String?=null, val md5:String?=null,
    val signers:List<String> = emptyList(), val splits:List<String> = emptyList(),
    val permissions:Map<String,Boolean?> = emptyMap(), val components:List<String> = emptyList(),
    val metadata:List<String> = emptyList(), val debug:Boolean=false,
    val archive:Archive?=null, val errors:List<String> = emptyList(),
    val findings:List<Finding> = emptyList(),
    val splitHashes:Map<String,String>?=null, val signingHistory:List<String>?=null
) {
    fun risk() = findings.maxByOrNull { levels.indexOf(it.severity) }?.severity
        ?: if(errors.isEmpty()) "No findings" else "Inconclusive"
}

data class Archive(val entries:List<String>, val urls:List<String>, val hosts:List<String>,
    val entropy:Double, val sampled:Int, val count:Int) {
    fun dex() = entries.filter { it.endsWith(".dex") }
    fun native() = entries.filter { it.endsWith(".so") }
    fun abis() = native().filter { it.startsWith("lib/") }.map { it.split('/')[1] }.distinct()
}

val levels = listOf("Informational","Low","Medium","High","Confirmed signature match")
data class Scan(val mode:String, val count:Int, val duration:Long, val feed:String,
    val key:String=id(), val at:String=now(), val weights:Map<String,Int> = defaults,
    val feedDigest:String?=null, val automatic:Boolean=false)
data class Case(val title:String, val investigator:String, val description:String, val device:String,
    val key:String=id(), val at:String=now(), val status:String="Open")
data class Evidence(val caseId:String, val source:String, val scan:String, val sha256:String,
    val key:String=id(), val at:String=now(), val method:String="Local snapshot • UTF-8 JSON",
    val type:String="Application observation", val integrity:String="Unchecked")
data class Event(val at:String, val type:String, val source:String, val detail:String,
    val pkg:String="", val severity:String="", val caseId:String="", val inferred:Boolean=false)
data class Review(val scan:String, val pkg:String, val rule:String, val decision:String, val reason:String,
    val at:String=now()) {
    init { require(reason.isNotBlank() && decision in listOf("Dismissed","False positive")) }
}
data class Indicator(val type:String, val value:String, val source:String, val confidence:String,
    val description:String, val added:String=now(), val expires:String="")
data class Feed(val version:String, val indicators:List<Indicator>)
data class Journal(val event:Event, val previous:String, val hash:String)
data class Preferences(val consent:Boolean=false, val baseline:String="", val activeCase:String="",
    val weights:Map<String,Int> = defaults)
