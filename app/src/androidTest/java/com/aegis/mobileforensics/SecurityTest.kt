package com.aegis.mobileforensics

import android.content.Context
import androidx.test.platform.app.InstrumentationRegistry
import java.io.ByteArrayOutputStream
import java.util.zip.GZIPOutputStream
import java.util.zip.ZipInputStream
import java.security.KeyFactory
import java.security.Signature
import java.security.spec.X509EncodedKeySpec
import com.google.gson.JsonParser
import kotlinx.coroutines.runBlocking
import org.junit.*
import org.junit.Assert.*

class SecurityTest {
    private val context get()=InstrumentationRegistry.getInstrumentation().targetContext
    private val name="test-"+id()+".db"
    @After fun cleanup() { context.deleteDatabase(name) }

    @Test fun encryptedMigration() {
        val secret=Case("Confidential case","Test","fixture","device")
        val old=ByteArrayOutputStream()
        GZIPOutputStream(old).bufferedWriter().use {it.write(json.toJson(secret))}
        context.openOrCreateDatabase(name,Context.MODE_PRIVATE,null).use { db ->
            db.execSQL("CREATE TABLE records(kind TEXT,k TEXT,part INTEGER,data BLOB,PRIMARY KEY(kind,k,part))")
            db.execSQL("INSERT INTO records VALUES('case',?,0,?)",arrayOf(secret.key,old.toByteArray()))
            db.version=1
        }
        Repository(context,name).use { db ->
            assertEquals(secret,db.cases().single())
            val stored=db.readableDatabase.rawQuery("SELECT data FROM records WHERE kind='case'",null).use {
                assertTrue(it.moveToFirst())
                it.getBlob(0)
            }
            assertFalse(stored.contentEquals(old.toByteArray()))
            stored[stored.lastIndex]=(stored.last().toInt() xor 1).toByte()
            db.writableDatabase.execSQL("UPDATE records SET data=?",arrayOf(stored))
            assertThrows(Exception::class.java) { db.cases() }
        }
    }

    @Test fun encryptedChunksAndBinding() {
        val bytes=ByteArray(262144).also { java.security.SecureRandom().nextBytes(it) }
        val record=Vault.seal("a",bytes)
        assertFalse(record.contentEquals(Vault.seal("a",bytes)))
        assertArrayEquals(bytes,Vault.open("a",record))
        assertThrows(Exception::class.java) {Vault.open("b",record)}
    }

    @Test fun recordBoundaries() {
        // Cover both sides of the older provider's update boundary, including
        // records where the 16-byte authentication tag crosses that boundary.
        for (size in listOf(16368,16369,16383,16384,16385,65537,262143)) {
            val payload=ByteArray(size) { (it*31).toByte() }
            val record=Vault.seal("row",payload)
            assertArrayEquals("size=$size",payload,Vault.open("row",record))
            record[record.lastIndex]=(record.last().toInt() xor 1).toByte()
            assertThrows(javax.crypto.AEADBadTagException::class.java) { Vault.open("row",record) }
        }
    }

    @Test fun signedEvidence() {
        Repository(context,name).use { db ->
            val scan=Scan("File",1,10,"fixture")
            val c=Case("Test","Examiner","scope","emulator")
            val sample=Sample("org.example")
            db.saveCase(c,"Created")
            db.acquire(c,scan,sample)
            val e=db.evidence().single()
            db.verify(e)
            db.transfer(e,"Test recipient","Offline handoff")
            val log=db.logs()
            assertTrue(intact(log))
            assertEquals("Custody",log.last().event.type)
            val report=Report(case=c,device=device(),scan=scan,applications=listOf(sample),
                evidence=db.evidence(),timeline=log.map {it.event},baseline=null,differences=emptyList(),
                reviews=emptyList(),auditIntact=true)
            val bytes=ByteArrayOutputStream()
            report.signed(bytes,log.last().hash) { db.payload(it.key) }
            val entries=mutableMapOf<String,ByteArray>()
            ZipInputStream(bytes.toByteArray().inputStream()).use { z ->
                while(true) { val entry=z.nextEntry ?: break; entries[entry.name]=z.readBytes() }
            }
            val manifest=entries.getValue("manifest.json")
            val public=entries.getValue("public.der")
            assertArrayEquals(Vault.publicKey(),public)
            val key=KeyFactory.getInstance("EC").generatePublic(X509EncodedKeySpec(public))
            val verifier=Signature.getInstance("SHA256withECDSA")
            verifier.initVerify(key)
            verifier.update(manifest)
            assertTrue(verifier.verify(entries.getValue("signature.der")))
            val hashes=JsonParser.parseString(String(manifest)).asJsonObject
            assertEquals(5,hashes.size())
            hashes.entrySet().forEach { (k,v) -> assertEquals(v.asString,digest(entries.getValue(k))) }
            assertEquals(e.sha256,digest(entries.getValue("evidence/${e.key}.json")))
        }
    }

    @Test fun consentAndScheduledScan()=runBlocking {
        Repository(context,name).use { db ->
            Monitoring.run(context,db)
            assertTrue(db.history().isEmpty())
            db.save(Preferences(consent=true))
            db.configure {it.copy(monitoring=true)}
            Monitoring.run(context,db)
            val scan=db.history().single()
            assertTrue(scan.automatic)
            assertEquals("Full",scan.mode)
            val apps=db.samples(scan.key)
            assertTrue(apps.first { it.pkg==context.packageName }.sha256!=null)
            println("Scheduled ${apps.size} packages in ${scan.duration} ms, ${apps.count {it.errors.isNotEmpty()}} incomplete")
            db.configure {it.copy(monitoring=false)}
            Monitoring.run(context,db)
            assertEquals(1,db.history().size)
        }
    }
    @Test fun signedUpdates() {
        Repository(context,name).use { db ->
            val pack=readBounded(context.assets.open("baseline.aegis"))
            db.install(pack)
            val saved=db.trusted()
            assertThrows(Exception::class.java) { db.install(pack.dropLast(6)) }
            db.importFeed(db.demo())
            assertEquals(saved,db.trusted())
            assertEquals(saved.feed.indicators.size+1,db.feed().indicators.size)
            db.importFeed(null)
            assertEquals(saved.feed,db.feed())
        }
    }
}
