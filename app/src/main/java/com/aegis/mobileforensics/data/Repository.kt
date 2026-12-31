package com.aegis.mobileforensics

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import android.os.Build
import java.io.ByteArrayOutputStream
import java.util.zip.GZIPInputStream
import java.util.zip.GZIPOutputStream

fun device()="${Build.MANUFACTURER} ${Build.MODEL} • Android ${Build.VERSION.RELEASE} • API ${Build.VERSION.SDK_INT} • patch ${Build.VERSION.SECURITY_PATCH}"

// Android 8's SQLiteOpenHelper has close() but does not implement AutoCloseable.
// Declare Closeable here so Kotlin use() works on every supported version.
class Repository(private val context:Context,name:String="aegis.db"):SQLiteOpenHelper(context,name,null,2), java.io.Closeable {
    override fun onCreate(db:SQLiteDatabase) {
        db.execSQL("CREATE TABLE records(kind TEXT, k TEXT, part INTEGER, data BLOB, PRIMARY KEY(kind,k,part))")
    }
    override fun onConfigure(db:SQLiteDatabase) {
        db.rawQuery("PRAGMA secure_delete=ON",null).use { check(it.moveToFirst() && it.getInt(0)==1) }
    }
    private fun aad(kind:String,key:String,part:Int)="AEGIS2/$databaseName/$kind/$key/$part"
    override fun onUpgrade(db:SQLiteDatabase,oldVersion:Int,newVersion:Int) {
        check(oldVersion==1 && newVersion==2)
        // SQLiteOpenHelper wraps the upgrade in one transaction. Failure preserves v1.
        var last=0L
        while(true) {
            val next=db.rawQuery("SELECT rowid,kind,k,part,data FROM records WHERE rowid>? ORDER BY rowid LIMIT 1",arrayOf(last.toString())).use {
                if(!it.moveToFirst()) null else {
                    last=it.getLong(0)
                    Vault.seal(aad(it.getString(1),it.getString(2),it.getInt(3)),it.getBlob(4))
                }
            } ?: break
            db.execSQL("UPDATE records SET data=? WHERE rowid=?",arrayOf(next,last))
        }
    }
    fun transaction(block:()->Unit) {
        val db=writableDatabase
        db.beginTransaction()
        try { block(); db.setTransactionSuccessful() } finally { db.endTransaction() }
    }
    private fun put(kind:String,key:String,value:Any) {
        val db=writableDatabase
        db.delete("records","kind=? AND k=?",arrayOf(kind,key))
        val buffer=ByteArrayOutputStream()
        GZIPOutputStream(buffer).bufferedWriter().use { json.toJson(value,it) }
        val bytes=buffer.toByteArray()
        for(i in bytes.indices step 262144) db.execSQL("INSERT INTO records VALUES(?,?,?,?)",
            arrayOf(kind,key,i,Vault.seal(aad(kind,key,i),bytes.copyOfRange(i,minOf(i+262144,bytes.size)))))
    }
    private inline fun <reified T> rows(kind:String,key:String?=null):List<T> {
        val sql=if(key!=null) "SELECT k,data FROM records WHERE kind=? AND k=? ORDER BY part"
            else "SELECT k,data FROM records WHERE kind=? ORDER BY rowid"
        return readableDatabase.rawQuery(sql,if(key==null) arrayOf(kind) else arrayOf(kind,key)).use { cursor ->
            val result=mutableListOf<T>()
            while(cursor.moveToNext()) {
                val k=cursor.getString(0)
                val bytes=ByteArrayOutputStream()
                do { bytes.write(Vault.open(aad(kind,k,bytes.size()),cursor.getBlob(1))) } while(cursor.moveToNext() && cursor.getString(0)==k)
                cursor.moveToPrevious()
                GZIPInputStream(bytes.toByteArray().inputStream()).bufferedReader().use {
                    result.add(json.fromJson(it,T::class.java))
                }
            }
            result
        }
    }
    fun demo()=context.assets.open("demo.json").bufferedReader().use { parseFeed(it.readText()) }
    private val bundled by lazy {
        verifyPack(readBounded(context.assets.open("baseline.aegis")),context.packKey(),clock=java.time.Instant.MAX)
    }
    fun trusted():SignedPack=rows<SignedPack>("pack").firstOrNull()?.takeIf { it.sequence>bundled.sequence } ?: bundled
    fun custom()=rows<Feed>("feed").firstOrNull()
    fun feed():Feed {
        val base=trusted().feed
        val extra=custom() ?: return base
        return Feed(base.version+" + local",(base.indicators+extra.indicators).distinctBy { it.type to it.value })
    }
    fun controls()=rows<Controls>("controls").firstOrNull() ?: Controls()
    fun configure(transform:(Controls)->Controls)=transaction { put("controls","one",transform(controls())) }
    fun install(raw:String,document:String?=null,scheduled:Boolean=false)=transaction {
        val old=trusted()
        val p=verifyPack(raw,context.packKey())
        require(p.sequence>old.sequence || (p.sequence==old.sequence && p.sha256==old.sha256))
        val current=controls()
        if(scheduled) check(current.monitoring && current.document==document)
        if(p.sequence>old.sequence) {
            put("pack","one",p)
            record(Event(now(),"Signed update","AEGIS","${p.feed.version} • ${p.sha256}"))
        }
        put("controls","one",current.copy(document=document ?: current.document,lastCheck=now(),status="Signature verified"))
    }
    fun prefs():Preferences {
        val p=rows<Preferences>("prefs").firstOrNull() ?: Preferences()
        return p.copy(weights=defaults+p.weights)
    }
    fun history()=rows<Scan>("scan").reversed()
    fun samples(key:String)=rows<Array<Sample>>("samples",key).firstOrNull()?.toList().orEmpty()
    fun cases()=rows<Case>("case").reversed()
    fun evidence()=rows<Evidence>("evidence").reversed()
    fun payload(key:String)=rows<String>("payload",key).first()
    fun reviews()=rows<Review>("review")
    fun logs()=rows<Journal>("audit")
    private fun record(event:Event) {
        val last=writableDatabase.rawQuery("SELECT k FROM records WHERE kind='audit' ORDER BY rowid DESC LIMIT 1",null)
            .use { if(it.moveToFirst()) it.getString(0) else null }
        val prev=last?.let { rows<Journal>("audit",it).single().hash }.orEmpty()
        put("audit",id(),journal(event,prev))
    }
    fun log(event:Event)=transaction { record(event) }
    fun save(p:Preferences)=transaction { put("prefs","one",p) }
    fun importFeed(f:Feed?)=transaction {
        if(f==null) writableDatabase.delete("records","kind='feed'",null) else put("feed","one",f)
        record(Event(now(),"Intelligence","Investigator",if(f==null) "Cleared local list" else "Added local list ${f.version}"))
    }
    fun saveScan(scan:Scan,apps:List<Sample>,scheduled:Boolean=false,check:()->Unit={})=transaction {
        if(scheduled) check(prefs().consent && controls().monitoring)
        put("scan",scan.key,scan)
        put("samples",scan.key,apps)
        record(Event(scan.at,"Scan",if(scheduled) "Scheduled" else "AEGIS","${scan.mode} • ${scan.count} records • ${scan.feed}"))
        check()
    }
    fun transfer(e:Evidence,recipient:String,reason:String)=transaction {
        require(recipient.isNotBlank() && reason.isNotBlank() && verified(payload(e.key),e))
        val owner=rows<Case>("case",e.caseId).single()
        record(Event(now(),"Custody",owner.investigator,
            "Released to $recipient • $reason • ${e.key} • SHA-256 ${e.sha256}",e.source,caseId=e.caseId))
    }
    fun saveCase(c:Case,action:String)=transaction {
        put("case",c.key,c)
        put("prefs","one",prefs().copy(activeCase=c.key))
        record(Event(now(),"Case",c.investigator,"$action • ${c.title} • ${c.status}",caseId=c.key))
    }
    fun review(r:Review,caseId:String)=transaction {
        put("review",id(),r)
        record(Event(r.at,"Review","Investigator","${r.rule} • ${r.decision} • ${r.reason}",r.pkg,caseId=caseId))
    }
    fun acquire(c:Case,scan:Scan,s:Sample)=transaction {
        val raw=json.toJson(mapOf("scan" to scan,"observation" to s))
        val e=Evidence(c.key,s.pkg,scan.key,digest(raw.toByteArray()))
        put("payload",e.key,raw)
        put("evidence",e.key,e)
        record(Event(e.at,"Acquisition",e.method,e.key,s.pkg,caseId=c.key))
    }
    fun verify(e:Evidence)=transaction {
        val result=if(verified(payload(e.key),e)) "Verified" else "Mismatch"
        put("evidence",e.key,e.copy(integrity=result))
        record(Event(now(),"Verification","SHA-256","$result • ${e.key}",e.source,caseId=e.caseId))
    }
    fun erase() {
        writableDatabase.rawQuery("PRAGMA secure_delete=ON",null).use { check(it.moveToFirst() && it.getInt(0)==1) }
        writableDatabase.delete("records",null,null)
    }
}
