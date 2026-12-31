package com.aegis.mobileforensics

import android.app.Activity
import android.app.KeyguardManager
import android.Manifest
import android.os.Build
import android.view.WindowManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts.*
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver

@Suppress("DEPRECATION")
@Composable fun workspaceGate(state:State,vm:Guardian):Boolean {
    val activity=androidx.activity.compose.LocalActivity.current as MainActivity
    var unlocked by remember(state.controls.lock) { mutableStateOf(false) }
    val prompt=rememberLauncherForActivityResult(StartActivityForResult()) {
        unlocked=it.resultCode==Activity.RESULT_OK
    }
    DisposableEffect(activity,state.controls.lock) {
        val observer=LifecycleEventObserver { _,event -> if(event==Lifecycle.Event.ON_STOP) unlocked=false }
        activity.lifecycle.addObserver(observer)
        if(state.controls.lock) activity.window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        else activity.window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
        onDispose { activity.lifecycle.removeObserver(observer) }
    }
    if(!state.controls.lock || unlocked) return false
    Surface(Modifier.fillMaxSize(),color=navy) {
        Column(Modifier.padding(28.dp),verticalArrangement=Arrangement.Center) {
            Mark(64)
            Heading("Workspace locked")
            Label("Use the device screen lock to open AEGIS. Background scans follow your saved settings.")
            Spacer(Modifier.height(20.dp))
            Action("Unlock workspace",true) {
                val intent=activity.getSystemService(KeyguardManager::class.java)
                    .createConfirmDeviceCredentialIntent("Unlock AEGIS","Confirm your device credential")
                if(intent!=null) prompt.launch(intent) else vm.message("Restore the Android screen lock first.")
            }
        }
    }
    return true
}

@Composable fun ProtectionPanel(x:State,vm:Guardian) {
    val ctx=LocalContext.current
    val c=x.controls
    val request=rememberLauncherForActivityResult(RequestPermission()) { allowed ->
        if(allowed) vm.configure { it.copy(notifications=true) }
        else vm.message("Alerts remain off. You can allow notifications in Android settings.")
    }
    var confirm by remember { mutableStateOf(false) }
    Panel {
        Heading("Scheduled protection")
        Label(if(c.monitoring) "Enabled • daily when charging" else "Off • manual scans only",if(c.monitoring) teal else muted)
        Label("Android chooses the time. Each run saves a Full snapshot. A linked update document is checked before scanning.")
        x.scans.firstOrNull { it.automatic }?.let { Label("Last automatic scan   "+local(it.at)) }
        Action(if(c.monitoring) "Stop daily scans" else "Enable daily scans") {
            if(c.monitoring) vm.configure {it.copy(monitoring=false,notifications=false)}
            else confirm=true
        }
        if(confirm) Confirm("Allow daily local scans?","AEGIS will inventory and hash visible applications in the background while charging. Saved results use device storage. Stop here at any time.",{confirm=false}) {
            vm.configure {it.copy(monitoring=true)}
        }
        if(c.monitoring) Action(if(c.notifications) "Turn off review alerts" else "Notify on High or exact hits") {
            if(!c.notifications && Build.VERSION.SDK_INT>=33) request.launch(Manifest.permission.POST_NOTIFICATIONS)
            else vm.configure { it.copy(notifications=!it.notifications) }
        }
    }
    Spacer(Modifier.height(12.dp))
    Panel {
        Heading("Workspace lock")
        Label("Require the device credential after leaving AEGIS. Anyone who can unlock this Android profile can access cases. Screenshots are blocked while enabled.")
        val secure=ctx.getSystemService(KeyguardManager::class.java).isDeviceSecure
        if(!secure) Label("Set an Android device screen lock first.",amber)
        Action(if(c.lock) "Disable workspace lock" else "Use device screen lock",enabled=secure) {
            vm.configure { it.copy(lock=!it.lock) }
        }
    }
}

@Composable fun UpdatePanel(x:State,vm:Guardian) {
    val pack=x.pack ?: return
    val once=rememberLauncherForActivityResult(OpenDocument()) { it?.let { vm.signedUpdate(it,false) } }
    val link=rememberLauncherForActivityResult(OpenDocument()) { it?.let { vm.signedUpdate(it,true) } }
    Panel {
        Label("SIGNATURE VERIFIED",teal)
        Heading(pack.feed.version)
        Text("${pack.feed.indicators.size} published indicators")
        Label("ESET malware-ioc  /  ${pack.revision.take(10)}")
        Label("Signed by the AEGIS maintainer • "+local(java.time.Instant.ofEpochSecond(pack.sequence).toString()))
        if(java.time.Instant.now().epochSecond-pack.sequence>90L*86400) Label("Pack older than 90 days. Check for an update.",amber)
        Label("This is a limited historical collection. A match needs independent review.")
        if(x.controls.lastCheck.isNotBlank()) Label(x.controls.status+" • "+local(x.controls.lastCheck))
        Action("Verify and install .aegis") { once.launch(arrayOf("*/*")) }
        Label("Link one document to recheck its signature before daily scans. Replace its contents with a newer signed pack. A provider may sync the file.")
        if(x.controls.document.isEmpty()) Action("Link update document") { link.launch(arrayOf("*/*")) }
        else Action("Disconnect update document") { vm.disconnect() }
    }
}

@Composable fun Custody(e:Evidence,vm:Guardian) {
    var to by remember { mutableStateOf("") }
    var reason by remember { mutableStateOf("") }
    Heading("Custody handoff")
    Label("Record a completed handoff. This entry does not transmit files.")
    Field(to,"Recipient or custodian") {to=it}
    Field(reason,"Purpose and transfer method",500) {reason=it}
    Action("Record handoff",enabled=to.isNotBlank() && reason.isNotBlank() && e.integrity=="Verified") {
        vm.transfer(e,to,reason)
    }
}
