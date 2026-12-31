package com.aegis.mobileforensics

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.shape.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.*
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*

fun LazyListScope.investigations(x:State,vm:Guardian,write:(String)->Unit,load:()->Unit) {
    val c=x.active
    val scan=x.selected
    when(x.page) {
        "Tools" -> {
            item { Heading("Investigation tools") }
            item { Label(scan?.let { "Selected   /   ${it.mode}   ·   ${local(it.at)}" } ?: "No scan selected") }
            item { Link("Scan history","Select a snapshot or file analysis") { vm.go("History") } }
            item { Link("Incident timeline","Review observations and investigator actions") {vm.go("Timeline")} }
            item { Link("Snapshot comparison","Compare a later device scan with your baseline") {vm.go("Comparison")} }
            item { Link("Threat intelligence","${x.feed.version}   ·   ${x.feed.indicators.size} local indicators") {vm.go("Indicators")} }
            item { Link("Reports","PDF and JSON export") {vm.go("Reports")} }
            item { Link("Settings","Daily scans, alerts, lock and rule weights") {vm.go("Settings")} }
            item { Link("About AEGIS","Version 2.0.0 and limitations") {vm.go("About")} }
        }
        "Cases" -> {
            item { Action("Create case",true) {vm.go("New case")} }
            if(x.cases.isEmpty()) item {Label("Start an investigation to preserve observations, verify evidence and add notes.")}
            items(x.cases) { row -> Link(row.title, (if(row==c) "Selected   ·   " else "")+row.status+"   ·   "+row.investigator+"\n"+local(row.at)) {vm.case(row,"Selected")} }
            if(c!=null) item {Action("Deselect case") {vm.preferences(x.prefs.copy(activeCase=""))}}
        }
        "New case" -> item {
            var title by rememberSaveable { mutableStateOf("") }
            var name by rememberSaveable { mutableStateOf("") }
            var description by rememberSaveable { mutableStateOf("") }
            Field(title,"Case title") {title=it}
            Field(name,"Investigator") {name=it}
            Field(description,"Scope and description",2000) {description=it}
            Action("Save case",true,title.isNotBlank() && name.isNotBlank() && description.isNotBlank()) {
                vm.case(Case(title.trim(),name.trim(),description,device()),"Created")
            }
        }
        "Case" -> if(c!=null) {
            item { Panel {
                Label("${c.status}   /   ${local(c.at)}",teal)
                Heading(c.title)
                Text(c.description)
                Label(c.investigator)
                Label(c.device)
                Label(c.key)
                Action(if(c.status=="Open") "Close case" else "Reopen case") {
                    vm.case(c.copy(status=if(c.status=="Open") "Closed" else "Open"),"Status changed")
                }
            } }
            if(c.status=="Open") item {
                var note by rememberSaveable { mutableStateOf("") }
                Field(note,"Investigator note",3000) {note=it}
                Action("Add note",enabled=note.isNotBlank()) {vm.note(note); note=""}
            }
            item { Heading("Evidence   ·   ${x.caseEvidence.size}") }
            if(c.status=="Open") item { Link("Select an observation","Open a scan, choose an app and tap Collect evidence") {vm.go("History")} }
            items(x.caseEvidence) { e -> Link(e.source,"${e.integrity}   ·   ${local(e.at)}") {vm.go("Evidence",key=e.key)} }
            item { Action("Reports") {vm.go("Reports")} }
            item { Heading("Case history") }
            items(x.audit.map {it.event}.filter { it.caseId==c.key }.reversed()) { EventRow(it) }
        }
        "Evidence" -> x.evidence.find { it.key==x.evidenceId }?.let { e ->
            item { Panel {
                Label(e.type,teal)
                Heading(e.source)
                Label("Evidence ID   ${e.key}")
                Label("Case   ${e.caseId}")
                Label("Source scan   ${e.scan}")
                Label(local(e.at)+"   ·   "+e.method)
                Text("SHA-256")
                Label(e.sha256)
                Text(e.integrity,color=tone(e.integrity))
                Action("Verify stored copy",true) {vm.verify(e)}
                Custody(e,vm)
                Action("Export exact JSON",enabled=e.integrity!="Mismatch") {write("evidence.json")}
                x.scans.find { it.key==e.scan }?.let { source ->
                    Action("Open source scan") {vm.select(source,if(source.mode=="File") "File results" else "Results")}
                }
            } }
        }
        "Timeline" -> {
            item { Label("All journal entries plus package observations and differences for the selected scan. Dates below are local. Filter by UTC date.") }
            item { Label(if(intact(x.audit)) "Journal chain consistent" else "Journal mismatch",if(intact(x.audit)) teal else red) }
            item { Column(verticalArrangement=Arrangement.spacedBy(6.dp)) {
                listOf("Date (YYYY-MM-DD)","Package","Severity","Event type","Case ID").forEachIndexed { i,k ->
                    Field(vm.filters[i],k) { value -> vm.filters=vm.filters.toMutableList().apply { set(i,value) } }
                }
                TextButton(onClick={vm.filters=List(5){""}}) {Text("Clear filters")}
            } }
            val rows=x.events.filter { e -> listOf(e.at.take(10),e.pkg,e.severity,e.type,e.caseId)
                .mapIndexed { i,v -> v.contains(vm.filters[i],true) }.all { it } }
            item { Heading("${rows.size} events") }
            items(rows) {EventRow(it)}
        }
        "Comparison" -> {
            item { Label("Set a baseline from Results, then open a later scan of the same mode. Changes may reflect updates, visibility or different rules.") }
            item { Link("Choose scan",scan?.let { "Selected   ·   ${it.mode}   ·   ${local(it.at)}" } ?: "No scans yet") {vm.go("History")} }
            val base=x.scans.find { it.key==x.prefs.baseline }
            item { Label(base?.let { "Baseline   ·   ${it.mode}   ·   ${local(it.at)}" } ?: "No baseline selected",teal) }
            if(x.baseline==null) item {Label("A compatible later scan is required.")}
            else {
                item { Action("Export comparison in report",true) {vm.go("Reports")} }
                item { Heading("${x.differences.size} differences") }
                items(x.differences) {EventRow(it)}
            }
        }
        "Indicators" -> {
            item { UpdatePanel(x,vm) }
            item { Panel {
                Heading("Local additions")
                Text("${x.localFeed?.indicators?.size ?: 0} analyst indicators")
                Label("Unsigned lists supplement the signed pack. Export saves your additions, or the signed collection as plain data when no additions exist. Maximum import 1 MiB.")
                var ask by rememberSaveable { mutableStateOf(false) }
                Action("Import JSON or CSV",true) {ask=true}
                if(ask) Confirm("Replace local additions?","Export a copy first if needed. Invalid imports leave the current list unchanged.",{ask=false},load)
                Action("Export JSON") {write("indicators.json")}
                Action("Export CSV") {write("indicators.csv")}
                var reset by rememberSaveable { mutableStateOf(false) }
                if(x.localFeed!=null) TextButton(onClick={reset=true}) {Text("Clear local additions")}
                if(reset) Confirm("Remove analyst list?","The signed pack remains active.",{reset=false}) {vm.importFeed(null)}
            } }
            items(x.feed.indicators) { i -> Panel {
                Label(i.type+"   /   "+i.confidence+" confidence",sky)
                Text(i.value)
                Label(i.description)
                Label(i.source+"   ·   "+local(i.added))
                if(i.expires.isNotEmpty()) Label("Expires "+local(i.expires))
            } }
        }
        "Reports" -> {
            item { Link("Select scan",scan?.let { "${it.mode}   ·   ${local(it.at)}" } ?: "No saved scans") {vm.go("History")} }
            item { Link("Case",c?.title ?: "Unassigned") {vm.go("Cases")} }
            if(scan!=null) item { Panel {
                Heading("Investigation report")
                Label("Observations   ${scan.count}  •  Evidence records   ${x.caseEvidence.size}")
                Label(x.baseline?.let { "${x.differences.size} differences from ${local(it.at)}" } ?: "No compatible baseline")
                Text("Includes the entire selected scan, shared journal events and selected case records. JSON also includes all collected metadata.")
                Label("Exports are unencrypted. Choose a private destination. A cloud document provider can sync this data.",amber)
                Label("Signing key SHA-256   ${x.reportKey}",sky)
                Label("Record this fingerprint separately. A signed ZIP includes PDF, JSON, public key and all selected case evidence.")
                Action("Save signed ZIP",true) {write("signed.zip")}
                Action("Save PDF") {write("investigation.pdf")}
                Action("Save JSON") {write("investigation.json")}
            } }
        }
        "Settings" -> {
            item { ProtectionPanel(x,vm) }
            item { Heading("Heuristic weights") }
            item { Label("Changes apply to future scans. Each weight sets one finding's severity. Zero disables the rule.") }
            items(defaults.keys.toList()) { rule ->
                val w=x.prefs.weights.getValue(rule)
                Panel {
                    Label(rule,teal)
                    Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.SpaceBetween) {
                        fun set(n:Int)=vm.preferences(x.prefs.copy(weights=x.prefs.weights+(rule to n)))
                        TextButton(enabled=w>0,onClick={set(w-1)}) {Text("−")}
                        Text("$w   "+(levels.getOrNull(w-1) ?: "Off"))
                        TextButton(enabled=w<4,onClick={set(w+1)}) {Text("+")}
                    }
                }
            }
            item { Action("Reset weights") {vm.preferences(x.prefs.copy(weights=defaults))} }
            item {
                var erase by rememberSaveable { mutableStateOf(false) }
                TextButton(onClick={erase=true}) {Text("Erase local data",color=red)}
                if(erase) Confirm("Erase workspace?","Deletes scans, cases, notes, evidence, indicators and settings. Exports remain. This cannot be undone.",{erase=false},vm::erase)
            }
        }
        "About" -> item { Panel {
            Mark(70)
            Heading("AEGIS   /   2.0.0")
            Text("Android Endpoint Guardian and Investigation Suite")
            Label(device())
            Text("Offline triage of visible package metadata and selected files. No real-time protection, process monitoring, private data recovery or physical acquisition.")
            Label("Static findings are leads. No hits cannot establish safety. Visibility can change. Imported files are never launched. Hashes identify bytes and cannot prove provenance.")
            Label("MIT licensed • Open source")
            val ctx=LocalContext.current
            Heading("Privacy policy")
            Text(remember { ctx.assets.open("privacy.txt").bufferedReader().use {it.readText()} },fontSize=14.sp)
            Heading("ESET indicator license")
            Label(remember { ctx.assets.open("ESET-LICENSE.txt").bufferedReader().use {it.readText()} })
        } }
    }
}
@Composable private fun EventRow(e:Event) {
    Panel {
        Label(local(e.at)+"  /  "+e.type,teal)
        if(e.pkg.isNotEmpty()) Text(e.pkg)
        Text(e.detail)
        Label(listOf(e.source,e.severity,if(e.inferred) "Inferred" else "Recorded",e.caseId).filter {it.isNotEmpty()}.joinToString("  ·  "))
    }
}
