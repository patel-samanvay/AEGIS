package com.aegis.mobileforensics

import java.io.File
import java.time.Instant
import java.util.Base64
import org.junit.Test
import org.junit.Assert.*

class V2Test {
    private val raw=File("src/main/assets/baseline.aegis").readText()
    private val key=File("src/main/assets/feed-public.txt").readText()
    private val pack=verifyPack(raw,key,clock=Instant.MAX)
    @Test fun signedSource() {
        assertTrue(pack.feed.indicators.size>=150)
        assertTrue(pack.feed.indicators.all { it.source.startsWith("ESET malware-ioc/") })
        assertEquals(14,pack.feed.indicators.map { it.source }.distinct().size)
        assertTrue(pack.feed.indicators.none { it.value==digest("AEGIS synthetic test v1".toByteArray()) })
    }
    @Test fun rejectUnverified() {
        val chunks=raw.split('.')
        val bytes=Base64.getDecoder().decode(chunks.last())
        bytes[30]=(bytes[30].toInt() xor 1).toByte()
        val modified=chunks.first()+"."+Base64.getEncoder().encodeToString(bytes)
        assertThrows(Exception::class.java) {verifyPack(modified,key,clock=Instant.MAX)}
        assertThrows(Exception::class.java) {verifyPack(raw,key,pack.sequence,Instant.MAX)}
        assertThrows(Exception::class.java) {verifyPack(raw,key,clock=Instant.EPOCH)}
        assertThrows(Exception::class.java) {verifyPack("wrong",key)}
    }
    @Test fun indicatorRegression() {
        val feed=pack.feed
        val index=IndicatorIndex(feed,Instant.MAX)
        val start=System.nanoTime()
        var hits=0
        var spurious=0
        for(item in feed.indicators) {
            val x=Sample("org.example",sha256=item.value)
            if(assess(x,feed,index=index).risk()==levels.last()) hits++
        }
        repeat(1000) {
            val x=Sample("org.example",sha256=digest("training item $it".toByteArray()))
            if(assess(x,feed,index=index).risk()==levels.last()) spurious++
        }
        println("Indexed digest regression: $hits known hits, $spurious hits on 1000 unrelated strings, ${(System.nanoTime()-start)/1000000} ms")
        assertEquals(feed.indicators.size,hits)
        assertEquals(0,spurious)
    }
    @Test fun splitCoverage() {
        val a=Sample("org.demo",target=35,splitHashes=mapOf("module" to pack.feed.indicators.first().value))
        assertTrue(assess(a,pack.feed).findings.single().evidence.contains("Split module"))
        assertTrue(compare(listOf(a),listOf(a.copy(splitHashes=mapOf("module" to "different"))),now())
            .single().detail.contains("Split hash"))
    }
    @Test fun contextAndOverlap() {
        val a=Sample("org.demo",permissions=mapOf("android.permission.SYSTEM_ALERT_WINDOW" to null,
            "Capability:android.permission.BIND_ACCESSIBILITY_SERVICE" to null))
        assertEquals("CONTROL_OVERLAY",assess(a,pack.feed).findings.single().rule)
        val b=a.copy(permissions=a.permissions+("android.permission.READ_SMS" to true))
        assertEquals("CONTROL_SMS",assess(b,pack.feed).findings.single().rule)
        assertEquals("Medium",assess(b.copy(system=true),pack.feed).risk())
        val management=Sample("org.management",permissions=mapOf("android.permission.READ_SMS" to true,
            "android.permission.MANAGE_DEVICE_ADMINS" to true,"android.permission.MANAGE_ACCESSIBILITY" to true))
        assertEquals("Low",assess(management,pack.feed).risk())
        val c=a.copy(permissions=mapOf("custom.company.CAMERA" to true,"custom.company.READ_SMS" to true))
        assertTrue(assess(c,pack.feed).findings.isEmpty())
    }
    @Test fun nestedPackage() {
        val sample=Sample("org.demo",archive=Archive(listOf("assets/example.apk"),listOf(),listOf(),0.0,0,1))
        assertEquals("BUNDLED_APK",assess(sample,pack.feed).findings.single().rule)
    }
}
