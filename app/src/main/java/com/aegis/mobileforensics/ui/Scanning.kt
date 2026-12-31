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

import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.core.graphics.drawable.toBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable private fun Overview(x:State,vm:Guardian,open:()->Unit) {
    val scan=x.deviceScan
    val findings=x.apps.flatMap { it.findings }
    val top=findings.maxByOrNull { levels.indexOf(it.severity) }
    val status=when {
        scan==null -> "Not scanned"
        top!=null -> "Review findings"
        x.apps.any { it.errors.isNotEmpty() } -> "Partial results"
        else -> "No findings"
    }
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(
        Brush.linearGradient(listOf(Color(0xFF12373F),Color(0xFF101F32)))).padding(19.dp),
        verticalArrangement=Arrangement.spacedBy(14.dp)) {
        Row(verticalAlignment=Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("DEVICE OVERVIEW",color=teal,fontSize=11.sp,letterSpacing=1.6.sp,fontWeight=FontWeight.Bold)
                Text(status,fontSize=25.sp,lineHeight=30.sp,fontWeight=FontWeight.Bold,modifier=Modifier.padding(vertical=8.dp))
                Label("${x.visible ?: "—"} visible apps  ·  ${scan?.count ?: 0} scanned")
            }
            Box(Modifier.size(78.dp),contentAlignment=Alignment.Center) {
                Canvas(Modifier.fillMaxSize()) {
                    drawCircle(teal.copy(alpha=.24f),style=Stroke(1.dp.toPx()))
                    drawArc(teal,205f,105f,false,style=Stroke(2.dp.toPx(),cap=StrokeCap.Round))
                    drawArc(sky,35f,47f,false,style=Stroke(2.dp.toPx(),cap=StrokeCap.Round))
                }
                Mark(54)
            }
        }
        Action("Quick scan",true) { vm.scan("Quick") }
        Row(horizontalArrangement=Arrangement.spacedBy(10.dp)) {
            Box(Modifier.weight(1f)) { Action("Full scan") {vm.scan("Full")} }
            Box(Modifier.weight(1f)) { Action("Analyze APK",onClick=open) }
        }
        Label(scan?.let { "${it.mode}  ·  ${local(it.at)}  ·  ${it.duration} ms" } ?: "Choose a scan to establish your first snapshot.")
    }
    Heading("Findings to review")
    Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(9.dp)) {
        listOf("High","Medium","Informational").forEach { level ->
            Column(Modifier.weight(1f).clip(RoundedCornerShape(16.dp)).background(panel).padding(14.dp)) {
                Text(if(scan==null) "—" else findings.count { it.severity==level }.toString(),
                    color=tone(level),fontSize=27.sp,fontWeight=FontWeight.Bold)
                Label(if(level=="Informational") "Info" else level)
            }
        }
    }
    if(scan!=null) Link("View results","${findings.count { it.severity==levels.last() }} exact hashes  ·  ${findings.count {it.severity=="Low"}} low  ·  ${x.apps.count {it.errors.isNotEmpty()}} incomplete") { vm.go("Results") }
    Label("Indicators  /  ${x.feed.version}  ·  ${x.feed.indicators.size} loaded")
    if(x.controls.monitoring) Label("Daily scans enabled • while charging",teal)
}

@Composable private fun AppCard(s:Sample,vm:Guardian,privacy:Boolean=false) {
    val pm=LocalContext.current.packageManager
    val icon by produceState<ImageBitmap?>(null,s.pkg) {
        value=withContext(Dispatchers.IO) { runCatching { pm.getApplicationIcon(s.pkg).toBitmap(96,96).asImageBitmap() }.getOrNull() }
    }
    Panel({vm.go("Details",pkg=s.pkg)}) {
        Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(12.dp)) {
            icon?.let { Image(it,null,Modifier.size(38.dp)) }
            Column(Modifier.weight(1f)) {
                Text(s.label,fontWeight=FontWeight.SemiBold)
                Label(s.pkg)
                if(privacy) Label(s.permissions.keys.map(::category).distinct().joinToString(),sky)
                else Label(s.risk()+"   ·   "+s.findings.size+" findings",tone(s.risk()))
            }
        }
    }
}

fun LazyListScope.scanning(x:State,vm:Guardian,open:()->Unit,write:(String)->Unit) {
    val scan=x.selected
    when(x.page) {
        "Home" -> {
            item { Column(verticalArrangement=Arrangement.spacedBy(11.dp)) { Overview(x,vm,open) } }
            item { Link("Scan history","${x.scans.size} saved scans") { vm.go("History") } }
            item { Link("Scan options","Scope, privacy and coverage") { vm.go("Device scan") } }
            if(x.deviceScan!=null) {
                item { Heading("Recent findings") }
                items(x.apps.filter { it.findings.isNotEmpty() }.take(4)) { AppCard(it,vm) }
                if(x.apps.none { it.findings.isNotEmpty() }) item { Label("No rule hits in the last device scan.") }
            }
        }
        "Device scan" -> {
            item { Label("Both modes examine all packages visible to this Android profile. Stay in AEGIS until the scan completes.") }
            item { Link("Quick scan","Package metadata, grants, components, signers and local rules") { vm.scan("Quick") } }
            item { Link("Full scan","Quick checks plus SHA-256 for accessible base and split APKs. Limit of 1 GiB per package.") { vm.scan("Full") } }
        }
        "Lab" -> {
            item { Panel {
                Mark(56)
                Heading("Static APK inspection")
                Text("Inspect a package without installing it. Files are read locally and limited to 256 MiB.")
                Label("For a signature check, you can also choose a non-APK file. Only its hashes will be available.")
                Action("Choose file",true,onClick=open)
            } }
            item { Heading("File history") }
            if(x.scans.none { it.mode=="File" }) item { Label("Your file observations will appear here.") }
            items(x.scans.filter { it.mode=="File" }) { r -> Link(local(r.at),r.feed) { vm.select(r,"File results") } }
        }
        "History" -> {
            if(x.scans.isEmpty()) item { Label("Run a device scan or analyze a file first.") }
            items(x.scans) { r -> Link((if(r.automatic) "Scheduled " else "")+"${r.mode}   ·   ${r.count} examined",local(r.at)+"  ·  "+r.feed+
                if(r.key==x.prefs.baseline) "  ·  Baseline" else "") { vm.select(r,if(r.mode=="File") "File results" else "Results") } }
        }
        "Apps","Privacy","Results" -> {
            if(scan==null || scan.mode=="File") {
                item { Link("No device scan","Review available scan modes") { vm.go("Device scan") } }
                return
            }
            val privacy=x.page=="Privacy"
            item { Label("${scan.mode}   /   ${local(scan.at)}   /   ${scan.duration} ms") }
            if(x.page=="Results") {
                item { Panel {
                    Heading("${scan.count} applications examined")
                    Label("Priorities are review prompts. High alone does not confirm infection.")
                    val hits=x.apps.flatMap { it.findings }
                    levels.reversed().forEach { level -> Label("$level   ${hits.count { it.severity==level }}",tone(level)) }
                    Label("${x.apps.count { it.errors.isNotEmpty() }} incomplete  ·  ${scan.feed}")
                    Action(if(x.prefs.baseline==scan.key) "Clear baseline" else "Set as baseline") {
                        vm.preferences(x.prefs.copy(baseline=if(x.prefs.baseline==scan.key) "" else scan.key))
                    }
                    Action("Compare snapshots") { vm.go("Comparison") }
                    Action("Reports") { vm.go("Reports") }
                } }
            }
            if(!privacy) item { Link("Privacy auditor","Filter capabilities and inspect grant flags") { vm.go("Privacy") } }
            else item { Label("Search by category, permission or app. Declarations and grant flags cannot establish actual use.") }
            val q=vm.search
            item { Field(q,if(privacy) "Camera, SMS, location…" else "Search apps or risk") { vm.search=it } }
            val apps=x.apps.filter { s -> q.isBlank() || s.pkg.contains(q,true) || s.label.contains(q,true) ||
                if(privacy) s.permissions.keys.any { it.contains(q,true) || category(it).contains(q,true) } else s.risk().contains(q,true) }
                .sortedByDescending { levels.indexOf(it.risk()) }
            item { Label("${apps.size} applications") }
            items(apps) { AppCard(it,vm,privacy) }
        }
        else -> {
            val s=if(scan?.mode=="File") x.apps.firstOrNull() else x.sample
            if(s!=null) details(x,s,vm)
        }
    }
}

@Composable private fun Fold(title:String,values:List<String>) {
    var limit by rememberSaveable { mutableIntStateOf(0) }
    Panel({limit=if(limit==0) 15 else 0}) {
        Text("$title   ·   ${values.size}    ${if(limit>0) "−" else "+"}",color=sky)
        if(limit>0) {
            values.take(limit).forEach { Label(it) }
            if(values.size>limit) TextButton(onClick={limit+=25}) {Text("Show more")}
            if(values.isEmpty()) Label("None reported")
        }
    }
}

private fun LazyListScope.details(x:State,s:Sample,vm:Guardian) {
    val file=x.selected?.mode=="File"
    item { Panel {
        Label(s.risk(),tone(s.risk()))
        Heading(s.label)
        if(s.label!=s.pkg) Label(s.pkg)
        if(s.target>0) Label("Version ${s.version} (${s.code})   ·   SDK ${s.min} → ${s.target}")
        Label("${s.bytes ?: "Unknown"} bytes  ·  ${if(file) "Selected file" else if(s.system) "System" else "User"}")
        if(!file) {
            Label("Installed   ${local(s.installed)}")
            Label("Updated   ${local(s.updated)}")
            Label("Installer   ${s.installer ?: "Unavailable"}")
        }
        s.errors.forEach { Label(it,amber) }
    } }
    item { Panel {
        Text("Preserve this observation")
        Label(x.active?.title ?: "Create or select an investigation case to collect evidence.")
        if(x.active?.status=="Open") Action("Collect evidence",true) { vm.collect() }
        else Action("Manage cases") { vm.go("Cases") }
        if(file) Action("Reports") {vm.go("Reports")}
    } }
    if(!file) item { Remediation(s,vm) }
    items(s.findings) { f ->
        val r=x.reviews.lastOrNull { it.scan==x.selected?.key && it.pkg==s.pkg && it.rule==f.rule }
        Panel {
            Label("${f.rule}   /   ${f.severity}",tone(f.severity))
            Text(f.description,fontWeight=FontWeight.Bold)
            Text(f.evidence)
            Label("Confidence   ${f.confidence} • ${f.limitation}")
            Label(f.action,teal)
            if(r!=null) Label("${r.decision} • ${r.reason}",amber)
            else {
                var reason by rememberSaveable { mutableStateOf("") }
                Field(reason,"Review reason") {reason=it}
                Row {
                    listOf("Dismissed","False positive").forEach { d ->
                        TextButton(enabled=reason.isNotBlank(),onClick={vm.review(f,d,reason)}) { Text(if(d=="Dismissed") "Dismiss" else d) }
                    }
                }
            }
        }
    }
    item { Panel {
        Text("File identifiers")
        Label("SHA-256   ${s.sha256 ?: "Not collected"}")
        if(file) { Label("Legacy SHA-1   ${s.sha1}"); Label("Legacy MD5   ${s.md5}") }
        s.signers.forEach { Label("Signer SHA-256   $it",sky) }
    } }
    item { Heading("Privacy & permissions") }
    if(s.permissions.isEmpty()) item {Label("No permission metadata returned.")}
    s.permissions.entries.groupBy { category(it.key) }.forEach { (cat,entries) ->
        item { Panel {
            Text(cat,color=teal)
            Label(categories.getValue(cat))
            entries.forEach { Text(it.key,fontSize=13.sp);Label(permissionState(it.key,it.value),sky) }
        } }
    }
    item { Fold("Components",s.components) }
    item { Fold("Exported",s.components.filter { it.startsWith("Exported") }) }
    item { Fold("Manifest metadata keys",s.metadata) }
    item { Fold("Split names",s.splits) }
    if(!s.splitHashes.isNullOrEmpty()) item { Fold("Split SHA-256",s.splitHashes.map { it.key+" • "+it.value }) }
    if(!s.signingHistory.isNullOrEmpty()) item { Fold("Certificate history",s.signingHistory) }
    s.archive?.let { a ->
        item { Panel {
            Heading("Archive inspection")
            Label("${a.count} entries • first 500 plus DEX, nested APK and native entries listed")
            Label("Entropy %.3f bits per byte • %d sampled bytes".format(a.entropy,a.sampled))
            Label("Architectures   "+a.abis().joinToString().ifBlank { "None detected" })
        } }
        item { Fold("DEX files",a.dex()) }
        item { Fold("Native libraries",a.native()) }
        item { Fold("URL sample",a.urls) }
        item { Fold("Hosts",a.hosts) }
        item { Fold("Archive paths",a.entries) }
    }
}

@Suppress("DEPRECATION")
@Composable private fun Remediation(s:Sample,vm:Guardian) {
    val context=LocalContext.current
    var ask by rememberSaveable { mutableStateOf(false) }
    fun launch(action:String) {
        try { context.startActivity(Intent(action,Uri.fromParts("package",s.pkg,null))) }
        catch(e:Exception) {vm.message("Android could not open this action. The package may no longer be visible.")}
    }
    Action("Open Android app settings") { launch(Settings.ACTION_APPLICATION_DETAILS_SETTINGS) }
    if(!s.system && s.pkg!=context.packageName) {
        TextButton(onClick={ask=true}) { Text("Request uninstall",color=red) }
        if(ask) Confirm("Uninstall ${s.pkg}?","Preserve evidence first. Android will ask for confirmation and may delete app data.",{ask=false}) {
            launch(Intent.ACTION_UNINSTALL_PACKAGE)
        }
    }
}
