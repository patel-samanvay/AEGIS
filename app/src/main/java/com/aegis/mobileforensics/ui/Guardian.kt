package com.aegis.mobileforensics

import androidx.compose.runtime.*
import android.app.Application
import android.net.Uri
import androidx.core.net.toUri
import android.os.SystemClock
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*

data class State(
    val controls:Controls=Controls(), val pack:SignedPack?=null,val localFeed:Feed?=null,
    val reportKey:String="", val ready:Boolean=false, val prefs:Preferences=Preferences(), val visible:Int?=null,
    val feed:Feed=Feed("",emptyList()), val scans:List<Scan> = emptyList(), val selected:Scan?=null,
    val apps:List<Sample> = emptyList(), val cases:List<Case> = emptyList(),
    val evidence:List<Evidence> = emptyList(), val reviews:List<Review> = emptyList(),
    val audit:List<Journal> = emptyList(), val differences:List<Event> = emptyList(),
    val baseline:Scan?=null, val events:List<Event> = emptyList(), val stack:List<String> = listOf("Home"),
    val pkg:String="", val evidenceId:String="", val busy:String="", val done:Int=0,val total:Int=0,
    val message:String="", val cancellable:Boolean=false
) {
    val page get()=stack.last()
    val active get()=cases.find { it.key==prefs.activeCase }
    val sample get()=apps.find { it.pkg==pkg }
    val caseEvidence get()=evidence.filter { it.caseId==prefs.activeCase }
    val deviceScan get()=scans.firstOrNull { it.mode!="File" }
}

class Guardian(app:Application):AndroidViewModel(app) {
    var search by mutableStateOf("")
    var filters by mutableStateOf(List(5) { "" })
    private val context=app
    private val repo=Repository(app)
    private val scanner=Scanner(app)
    private val resolver=app.contentResolver
    private val flow=MutableStateFlow(State())
    val state=flow.asStateFlow()
    private val s get()=flow.value
    private var job:Job?=null
    init {
        task("Opening workspace") {
            app.cacheDir.listFiles()?.filter { it.name.startsWith("triage-") && it.extension=="apk" }?.forEach { it.delete() }
            refresh()
        }
    }
    override fun onCleared() { repo.close() }
    fun message(text:String) { flow.update { it.copy(message=text) } }
    fun go(page:String,root:Boolean=false,pkg:String=s.pkg,key:String=s.evidenceId) {
        search=""
        flow.update { it.copy(stack=if(root) listOf(page) else it.stack+page,pkg=pkg,evidenceId=key) }
    }
    fun back() {
        if(s.busy.isEmpty() && (s.stack.size<=1 || s.stack.dropLast(1).lastOrNull()=="Home")) {
            select(s.deviceScan,"Home",true)
            return
        }
        if(s.busy.isEmpty()) flow.update { it.copy(stack=it.stack.dropLast(1).ifEmpty { listOf("Home") }) }
    }
    fun cancel() { if(s.cancellable) job?.cancel() }

    private fun task(title:String,cancellable:Boolean=false,block:suspend CoroutineScope.()->Unit) {
        if(s.busy.isNotEmpty()) return
        flow.update { it.copy(busy=title,done=0,total=0,cancellable=cancellable,message="") }
        job=viewModelScope.launch(Dispatchers.IO) {
            try { block() }
            catch(e:CancellationException) { message("Scan cancelled") }
            catch(e:Exception) {
                message(when {
                    title.contains("Import") -> "Import failed. Check the schema, size and file access."
                    e is SecurityException -> "Android denied access. Select the document again."
                    e is IllegalArgumentException && title=="Export" -> "Export exceeded limits. Try JSON."
                    else -> "$title failed (${e.javaClass.simpleName}). Check file access and available storage."
                })
            } finally { flow.update { it.copy(busy="",cancellable=false) } }
        }
    }

    private fun refresh(select:String?=s.selected?.key,collected:List<Sample>?=null) {
        val p=repo.prefs()
        val scans=repo.history()
        val scan=scans.find { it.key==select } ?: scans.find { it.mode!="File" } ?: scans.firstOrNull()
        val apps=collected ?: if(scan!=null && scan.key==s.selected?.key) s.apps else scan?.let { repo.samples(it.key) }.orEmpty()
        val baseline=scans.find { it.key==p.baseline && it.mode==scan?.mode && it.key!=scan.key &&
            java.time.Instant.parse(it.at)<java.time.Instant.parse(scan.at) }
        val diff=if(baseline!=null && scan!=null) compare(repo.samples(baseline.key),apps,scan.at) else emptyList()
        val audit=repo.logs()
        val prior=scans.dropWhile { it.key!=scan?.key }.drop(1)
            .firstOrNull { it.mode==scan?.mode && it.mode!="File" }
        val adjacent=if(prior!=null && scan!=null && prior!=baseline)
            compare(repo.samples(prior.key),apps,scan.at).map { it.copy(source="Previous ${scan.mode} scan") } else emptyList()
        val events=chronological(audit.map { it.event }+diff+adjacent+if(scan==null) emptyList() else observations(scan,apps))
        val cases=repo.cases()
        val evidence=repo.evidence()
        val reviews=repo.reviews()
        val feed=repo.feed()
        val visible=if(p.consent) runCatching { scanner.visible().size }.getOrNull() else null
        val config=repo.controls()
        val key=s.reportKey.ifEmpty { digest(Vault.publicKey()) }
        val pack=repo.trusted()
        val custom=repo.custom()
        flow.update { it.copy(reportKey=key,controls=config,pack=pack,localFeed=custom,ready=true,prefs=p,visible=visible,feed=feed,scans=scans,selected=scan,apps=apps,
            cases=cases,evidence=evidence,reviews=reviews,audit=audit,differences=diff,baseline=baseline,events=events) }
    }
    fun preferences(p:Preferences)=task("Saving preferences") {
        repo.save(p)
        if(p.baseline!=s.prefs.baseline) repo.log(Event(now(),"Baseline","Investigator",p.baseline))
        refresh()
    }
    fun erase()=task("Erasing workspace") { Monitoring.configure(context,false)
        releaseDocument(s.controls.document)
        repo.erase(); filters=List(5) { "" }; go("Home",true,"",""); refresh(null) }
    fun select(scan:Scan?,page:String,root:Boolean=false)=task("Loading scan") {
        // A scheduled scan may have completed while the dashboard was in the background.
        refresh(if(page=="Home" || page=="Apps") null else scan?.key)
        go(page,root,if(scan?.mode=="File") s.apps.first().pkg else "")
    }
    fun scan(mode:String,uri:Uri?=null)=task("Preparing $mode scan",true) {
        val scan:Scan
        val apps:List<Sample>
        if(uri!=null) {
            require(uri.scheme=="content")
            val started=SystemClock.elapsedRealtime()
            val feed=s.feed
            flow.update { it.copy(busy="Reading selected file") }
            val sample=requireNotNull(resolver.openInputStream(uri)).use { input -> scanner.imported(input) { ensureActive() } }
            apps=listOf(assess(sample,feed,s.prefs.weights))
            scan=Scan(mode,1,SystemClock.elapsedRealtime()-started,feed.version,weights=s.prefs.weights,
                feedDigest=digest(json.toJson(feed).toByteArray()))
            repo.saveScan(scan,apps) { ensureActive() }
        } else {
            val result=DeviceRun.collect(scanner,mode,repo) { pkg,n,total ->
                flow.update { it.copy(busy=if(n==total) "Saving observations" else pkg,done=maxOf(n,it.done),total=total) }
            }
            scan=result.first
            apps=result.second
        }
        flow.update { it.copy(busy="Opening results",cancellable=false) }
        refresh(scan.key,apps)
        go(if(uri==null) "Results" else "File results",true,apps.first().pkg)
    }
    fun case(c:Case,action:String)=task("Saving case") {
        repo.saveCase(c,action)
        refresh()
        go("Case",true)
    }
    fun note(value:String)=task("Adding note") {
        val c=requireNotNull(s.active)
        repo.log(Event(now(),"Note",c.investigator,value,caseId=c.key))
        refresh()
    }
    fun collect()=task("Collecting evidence") {
        repo.acquire(requireNotNull(s.active),requireNotNull(s.selected),requireNotNull(s.sample))
        refresh()
        go("Evidence",key=s.caseEvidence.first().key)
    }
    fun verify(e:Evidence)=task("Verifying evidence") { repo.verify(e); refresh() }
    fun review(f:Finding,decision:String,reason:String)=task("Saving review") {
        repo.review(Review(s.selected!!.key,s.pkg,f.rule,decision,reason),s.prefs.activeCase)
        refresh()
    }
    fun transfer(e:Evidence,to:String,reason:String)=task("Recording transfer") {
        repo.transfer(e,to,reason)
        refresh()
        message("Custody entry recorded")
    }
    fun configure(transform:(Controls)->Controls)=task("Saving controls") {
        repo.configure(transform)
        val controls=repo.controls()
        if(controls.monitoring!=s.controls.monitoring) Monitoring.configure(context,controls.monitoring)
        refresh()
    }
    private fun releaseDocument(old:String) {
        if(old.isNotEmpty()) runCatching { resolver.releasePersistableUriPermission(old.toUri(),android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION) }
    }
    fun disconnect()=task("Disconnecting updates") {
        repo.configure {it.copy(document="",status="Update file disconnected")}
        releaseDocument(s.controls.document)
        refresh()
    }
    fun signedUpdate(uri:Uri,link:Boolean)=task("Import signed update") {
        val old=s.controls.document
        val raw=context.readPack(uri)
        if(link) resolver.takePersistableUriPermission(uri,android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION)
        try { repo.install(raw,if(link) uri.toString() else null) }
        catch(e:Exception) {
            if(link && old!=uri.toString()) releaseDocument(uri.toString())
            throw e
        }
        if(link && old!=uri.toString()) releaseDocument(old)
        refresh()
        message("Signed pack verified. Run another scan to apply it.")
    }
    fun importFeed(uri:Uri?)=task("Import indicators") {
        val f=uri?.let { parseFeed(context.readPack(it)) }
        repo.importFeed(f)
        refresh()
        message("Local indicators updated. Run a new scan to apply.")
    }
    fun export(uri:Uri,kind:String)=task("Export") {
        val x=s
        require(uri.scheme=="content")
        requireNotNull(resolver.openOutputStream(uri,"wt")).use { output ->
            when(kind) {
                "indicators.csv" -> output.write(csv(x.localFeed ?: x.feed).toByteArray())
                "indicators.json" -> output.write(json.toJson(x.localFeed ?: x.feed).toByteArray())
                "evidence.json" -> {
                    val e=x.evidence.first { it.key==x.evidenceId }
                    val raw=repo.payload(e.key)
                    require(verified(raw,e))
                    output.write(raw.toByteArray())
                }
                else -> {
                    val scan=requireNotNull(x.selected)
                    val ev=x.caseEvidence.map { it.copy(integrity=if(verified(repo.payload(it.key),it)) "Verified" else "Mismatch") }
                    val report=Report(case=x.active,device=device(),scan=scan,applications=x.apps,evidence=ev,
                        timeline=x.events.filter { it.caseId.isEmpty() || it.caseId==x.prefs.activeCase },
                        baseline=x.baseline,differences=x.differences,reviews=x.reviews.filter { it.scan==scan.key },
                        auditIntact=intact(x.audit))
                    if(kind=="signed.zip") report.signed(output,x.audit.lastOrNull()?.hash.orEmpty()) { repo.payload(it.key) }
                    else report.write(output,kind.endsWith("pdf"))
                }
            }
        }
        repo.log(Event(now(),"Export","Investigator",kind,caseId=x.prefs.activeCase))
        refresh()
        message("Saved $kind")
    }
}
