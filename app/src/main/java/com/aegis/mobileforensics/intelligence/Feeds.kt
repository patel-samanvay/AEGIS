package com.aegis.mobileforensics

import java.time.Instant
import org.apache.commons.csv.CSVFormat
import com.google.gson.JsonParser
import com.google.gson.Strictness
import com.google.gson.stream.JsonReader

private val fields=listOf("type","value","source","confidence","description","added","expires")
private fun valid(i:Indicator):Boolean {
    if(i.confidence !in setOf("High","Medium","Low") || i.source.isBlank() || i.description.isBlank()) return false
    val added=Instant.parse(i.added)
    if(i.expires.isNotEmpty() && !Instant.parse(i.expires).isAfter(added)) return false
    val v=i.value
    return when(i.type) {
        "certificate","sha256" -> v.matches(Regex("[0-9a-f]{64}"))
        "package" -> v.matches(Regex("""[A-Za-z][A-Za-z0-9_]*(\.[A-Za-z][A-Za-z0-9_]*)+"""))
        "domain" -> v.length<=253 && '.' in v && v.last().isLetter() && v.split('.').all {
            it.matches(Regex("[a-z0-9]([a-z0-9-]{0,61}[a-z0-9])?"))
        }
        "ip" -> v.split('.').let { parts -> parts.size==4 && parts.all { it.toIntOrNull() in 0..255 && it.toInt().toString()==it } }
        else -> false
    }
}
fun parseFeed(raw:String):Feed {
    require(raw.length in 1..1048576)
    val list=mutableListOf<Indicator>()
    fun add(row:List<String>) {
        require(list.size<2000 && row.size==7 && row.all { v ->
            v.length<=300 && v.none { it.isISOControl() } && v.trimStart().firstOrNull() !in listOf('=','+','-','@')
        })
        val i=Indicator(row[0],row[1],row[2],row[3],row[4],row[5],row[6])
        require(valid(i)) { "Invalid indicator at row ${list.size+1}" }
        list+=i
    }
    val version=if(raw.trimStart().startsWith("{")) {
        val reader=JsonReader(raw.reader()).apply { strictness=Strictness.STRICT; nestingLimit=8 }
        val o=JsonParser.parseReader(reader).asJsonObject
        require(reader.peek()==com.google.gson.stream.JsonToken.END_DOCUMENT)
        o.getAsJsonArray("indicators").forEach { item ->
            add(fields.map { k ->
                val value=item.asJsonObject.get(k)
                if(k=="expires" && value==null) "" else {
                    require(value.isJsonPrimitive && value.asJsonPrimitive.isString)
                    value.asString
                }
            })
        }
        require(o.getAsJsonPrimitive("version").isString)
        o["version"].asString
    } else {
        CSVFormat.DEFAULT.parse(raw.reader()).use { rows ->
            val it=rows.iterator()
            require(it.next().toList()==fields)
            while(it.hasNext()) add(it.next().toList())
        }
        "CSV-"+digest(raw.toByteArray()).take(10)
    }
    require(version.matches(Regex("[a-zA-Z0-9 ._-]{1,50}")) && version.isNotBlank() && list.isNotEmpty())
    require(list.distinctBy { it.type to it.value }.size==list.size)
    return Feed(version,list)
}
fun csv(feed:Feed)=buildString {
    CSVFormat.DEFAULT.print(this).use { printer ->
        printer.printRecord(fields)
        feed.indicators.forEach { printer.printRecord(it.type,it.value,it.source,it.confidence,it.description,it.added,it.expires) }
    }
}
