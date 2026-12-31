package com.aegis.mobileforensics
import org.junit.Assert.*
import org.junit.Test
import java.io.File
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import java.time.Instant
import java.util.concurrent.CancellationException

class CoreTest {
    private val demo=parseFeed(File("src/main/assets/demo.json").readText())
    private val app=Sample("org.example.test",target=35)
    private val t="2026-01-01T00:00:00Z"
    private val scan=Scan("Quick",1,12,demo.version)
    @Test fun sha() { assertEquals("ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad",hashes("abc".byteInputStream()).first()) }
    @Test fun fixture() {
        val hash=File("../test-data/synthetic.txt").inputStream().use { hashes(it).first() }
        assertEquals(levels.last(),assess(app.copy(sha256=hash),demo).risk())
        assertEquals("No findings",assess(app,demo).risk())
    }
    @Test fun badFeed() {
        listOf("", "{}",csv(demo).replace("sha256","fake"),json.toJson(demo).replace("Harmless","=test"),
            json.toJson(demo).replace("209c","FFFF")).forEach { assertThrows(Exception::class.java) { parseFeed(it) } }
        assertEquals(demo.indicators,parseFeed(csv(demo)).indicators)
    }
    @Test fun passiveIndicators() {
        val cert="a".repeat(64)
        val hosts=listOf("demo.example","192.0.2.1")
        val f=Feed("Local",listOf("certificate" to cert,"domain" to hosts[0],"ip" to hosts[1]).map {
            Indicator(it.first,it.second,"test","Low","passive",t)
        })
        val s=app.copy(signers=listOf(cert),archive=Archive(emptyList(),emptyList(),hosts,0.0,0,1))
        assertEquals(3,assess(s,parseFeed(csv(f))).findings.size)
        assertThrows(Exception::class.java) { parseFeed(csv(f).replace("192.0.2.1","999.0.0.1")) }
    }
    @Test fun expiry() {
        val f=Feed("local",listOf(Indicator("package",app.pkg,"test","Low","sample",t,"2026-02-01T00:00:00Z")))
        assertEquals("Medium",assess(app,f,at=Instant.parse(t)).risk())
        assertEquals("No findings",assess(app,f,at=Instant.parse("2026-03-01T00:00:00Z")).risk())
    }
    @Test fun scoring() {
        val s=app.copy(permissions=mapOf("CAMERA" to false,"READ_SMS" to false,"SEND_SMS" to true))
        assertEquals(1,assess(s,demo).findings.size)
        assertEquals("Low",assess(s,demo).risk())
        val control=s.copy(permissions=s.permissions+("Capability:android.permission.BIND_DEVICE_ADMIN" to null))
        assertEquals("High",assess(control,demo).findings.single().severity)
        assertEquals("Medium",assess(s,demo,defaults+("COMBINATION" to 3)).risk())
        assertEquals("No findings",assess(app.copy(permissions=mapOf("CAMERA" to true)),demo).risk())
    }
    @Test fun classification() {
        assertEquals("Call logs",category("android.permission.READ_CALL_LOG"))
        assertEquals("Microphone",category("android.permission.RECORD_AUDIO"))
        assertTrue(permissionState("CAMERA",null).contains("unknown"))
    }
    @Test fun disposition() {
        assertThrows(IllegalArgumentException::class.java) { Review("s","p","r","Dismissed"," ") }
        assertEquals("False positive",Review("s","p","r","False positive","expected").decision)
    }
    @Test fun integrity() {
        val e=Evidence("c","s","k",digest("raw".toByteArray()))
        assertTrue(verified("raw",e))
        assertFalse(verified("edit",e))
        val j=journal(Event(t,"Note","test","ok"),"")
        assertTrue(intact(listOf(j)))
        assertFalse(intact(listOf(j.copy(hash="x"))))
    }
    @Test fun changes() {
        val a=app.copy(signers=listOf("a"),sha256="1",permissions=mapOf("CAMERA" to true))
        val b=a.copy(code=3,signers=listOf("b"),sha256="2",permissions=mapOf("CAMERA" to false,"READ_SMS" to true))
        assertEquals(6,compare(listOf(a),listOf(assess(b,demo)),t).size)
        assertTrue(compare(listOf(a),emptyList(),t).single().detail.contains("unconfirmed"))
        assertTrue(compare(emptyList(),listOf(b),t).single().detail.contains("Newly"))
    }
    @Test fun order() {
        val first=Event(t,"Scan","test","")
        assertEquals(first,chronological(listOf(first.copy(at="2026-01-01T00:00:00.123Z"),first)).first())
    }
    @Test fun serialization() {
        val r=Report(case=null,device="local",scan=scan,applications=listOf(app),evidence=listOf(),
            timeline=listOf(),baseline=null,differences=listOf(),reviews=listOf(),auditIntact=true)
        assertEquals(app,json.fromJson(json.toJson(r),Report::class.java).applications.single())
    }
    @Test fun invalidInput() {
        assertThrows(Exception::class.java) { hashes("".byteInputStream()) }
        assertThrows(Exception::class.java) { hashes("ab".byteInputStream(),limit=1) }
    }
    @Test fun archives() {
        val file=File.createTempFile("triage",".apk")
        try {
            file.writeText("broken")
            assertThrows(Exception::class.java) { inspect(file) }
            for(name in listOf("../x","classes.dex")) {
                ZipOutputStream(file.outputStream()).use { z ->
                    for(path in listOf("AndroidManifest.xml",name)) {
                        z.putNextEntry(ZipEntry(path))
                        z.write("https://example.org/demo".toByteArray())
                        z.closeEntry()
                    }
                }
                if(name.startsWith(".")) assertThrows(Exception::class.java) { inspect(file) }
                else assertEquals("example.org",inspect(file).hosts.single())
            }
        } finally { file.delete() }
    }
    @Test fun unknownGrantSurvivesStorage() {
        val saved=app.copy(permissions=mapOf("CAMERA" to null))
        assertEquals(saved,json.fromJson(json.toJson(saved),Sample::class.java))
    }
    @Test fun cancellation() {
        var iterations=0
        assertThrows(CancellationException::class.java) {
            hashes(ByteArray(70000).inputStream()) { if(++iterations>1) throw CancellationException() }
        }
    }
}
