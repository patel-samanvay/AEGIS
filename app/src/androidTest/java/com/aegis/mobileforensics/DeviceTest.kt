package com.aegis.mobileforensics
import android.content.Context
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import androidx.test.platform.app.InstrumentationRegistry
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import org.junit.*
import org.junit.Assert.*
import java.io.File

class DeviceTest {
    @get:Rule val compose=createAndroidComposeRule<MainActivity>()
    private val context:Context get()=InstrumentationRegistry.getInstrumentation().targetContext

    @Test fun persistenceAndEvidence() {
        val name="test-"+id()+".db"
        val s=Sample("test.record",target=35)
        val scan=Scan("Full",1,10,"Demo")
        val c=Case("Test","Examiner","Synthetic",device())
        try {
            Repository(context,name).use { db ->
                db.save(Preferences(true,scan.key))
                db.saveScan(scan,listOf(s))
                db.saveCase(c,"Created")
                db.acquire(c,scan,s)
                db.importFeed(db.demo().copy(version="fixture"))
                db.review(Review(scan.key,s.pkg,"TEST","False positive","fixture"),c.key)
            }
            Repository(context,name).use { db ->
                assertEquals(scan,db.history().single())
                assertEquals(s,db.samples(scan.key).single())
                assertEquals(c.key,db.prefs().activeCase)
                assertEquals(scan.key,db.prefs().baseline)
                assertEquals("fixture",db.custom()?.version)
                assertTrue(db.feed().indicators.size>100)
                assertEquals("False positive",db.reviews().single().decision)
                val e=db.evidence().single()
                db.verify(e)
                assertEquals("Verified",db.evidence().single().integrity)
                assertTrue(intact(db.logs()))
                db.erase()
                assertTrue(db.history().isEmpty())
            }
        } finally { context.deleteDatabase(name) }
    }
    @Test fun ownApkAndReport() {
        val scanner=Scanner(context)
        val pkg=context.packageName
        assertTrue(pkg in scanner.visible())
        val installed=scanner.installed(pkg,true) {}
        val sample=File(context.applicationInfo.sourceDir).inputStream().use { scanner.imported(it) {} }
        assertEquals(pkg,sample.pkg)
        assertEquals(installed.sha256,sample.sha256)
        assertTrue(sample.signers.isNotEmpty())
        assertTrue(sample.archive!!.dex().isNotEmpty())
        val invalid=scanner.imported("bad".byteInputStream()) {}
        assertEquals("Inconclusive",invalid.risk())
        val report=Report(case=null,device=device(),scan=Scan("File",1,1,"Demo"),applications=listOf(sample),
            evidence=listOf(),timeline=List(80) {Event(now(),"Note","test","word ".repeat(50))},
            baseline=null,differences=listOf(),reviews=listOf(),auditIntact=true)
        val file=File(context.cacheDir,"test.pdf")
        try {
            file.outputStream().use { report.write(it,true) }
            val renderer=PdfRenderer(ParcelFileDescriptor.open(file,ParcelFileDescriptor.MODE_READ_ONLY))
            try { assertTrue(renderer.pageCount>1) } finally { renderer.close() }
        } finally {file.delete()}
    }
    @Test fun navigationAndScan() {
        fun has(label:String)=compose.onAllNodesWithText(label).fetchSemanticsNodes().isNotEmpty()
        fun await(label:String) { compose.waitUntil(90000) {has(label)} }
        fun click(label:String) {await(label);compose.onAllNodesWithText(label)[0].performClick()}
        compose.waitUntil(30000) { has("Agree and continue") || has("Quick scan") }
        if(has("Agree and continue")) click("Agree and continue")
        click("Quick scan")
        await("Results")
        click("Set as baseline")
        await("Clear baseline")
        click("Home")
        await("Quick scan")
        compose.activityRule.scenario.recreate()
        await("Quick scan")
        click("Quick scan")
        await("Results")
        click("Compare snapshots")
        await("Export comparison in report")
        click("Lab")
        await("Choose file")
        click("Cases")
        await("Create case")
        click("Tools")
        await("Incident timeline")
    }
}
