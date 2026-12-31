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

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts.*
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.List
import java.time.*
import java.time.format.DateTimeFormatter
import kotlinx.coroutines.delay

val navy=Color(0xFF080F19)
val panel=Color(0xFF111E2D)
val teal=Color(0xFF50E1CA)
val sky=Color(0xFF76CEFF)
val muted=Color(0xFFA3B7CE)
val amber=Color(0xFFFFC370)
val red=Color(0xFFFF8589)
val green=Color(0xFF71E4A5)
fun tone(risk:String)=when(risk) {
    "High",levels.last(),"Mismatch" -> red
    "Medium","Low","Inconclusive" -> amber
    "Verified","No findings" -> green
    else -> sky
}
fun local(t:String?)=t?.let { DateTimeFormatter.ofPattern("dd MMM yyyy · HH:mm:ss")
    .withZone(ZoneId.systemDefault()).format(Instant.parse(it)) } ?: "Unavailable"

@Composable fun Label(value:String,color:Color=muted) {
    Text(value,color=color,fontSize=13.sp,lineHeight=19.sp)
}
@Composable fun Heading(value:String) {
    Text(value,fontSize=18.sp,fontWeight=FontWeight.SemiBold,modifier=Modifier.padding(top=7.dp))
}
@Composable fun Panel(click:(()->Unit)?=null,content:@Composable ColumnScope.()->Unit) {
    val m=Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(panel)
    Column((if(click!=null) m.clickable(onClick=click) else m).padding(16.dp),
        verticalArrangement=Arrangement.spacedBy(6.dp),content=content)
}
@Composable fun Link(title:String,caption:String="",action:()->Unit) {
    Panel(action) {
        Row(verticalAlignment=Alignment.CenterVertically) {
            Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(3.dp)) {
                Text(title,fontWeight=FontWeight.SemiBold)
                if(caption.isNotEmpty()) Label(caption)
            }
            Text("›",color=teal,fontSize=24.sp)
        }
    }
}
@Composable fun Action(title:String,primary:Boolean=false,enabled:Boolean=true,onClick:()->Unit) {
    Button(onClick,Modifier.fillMaxWidth().heightIn(min=50.dp),enabled=enabled,shape=RoundedCornerShape(14.dp),
        colors=ButtonDefaults.buttonColors(containerColor=if(primary) teal else Color(0xFF193347),
            contentColor=if(primary) navy else Color(0xFFADEFEA))) { Text(title,fontWeight=FontWeight.Bold) }
}
@Composable fun Field(value:String,name:String,max:Int=200,change:(String)->Unit) {
    OutlinedTextField(value,{ change(it.take(max)) },Modifier.fillMaxWidth(),label={ Text(name) },
        shape=RoundedCornerShape(14.dp),singleLine=max<=200)
}
@Composable fun Confirm(title:String,detail:String,dismiss:()->Unit,accept:()->Unit) {
    AlertDialog(onDismissRequest=dismiss,title={Text(title)},text={Text(detail)},
        confirmButton={ TextButton(onClick={dismiss();accept()}) {Text("Continue")} },
        dismissButton={ TextButton(onClick=dismiss) {Text("Cancel")} })
}
@Composable fun Mark(size:Int) {
    Image(painterResource(R.drawable.mark),null,Modifier.size(size.dp).clip(RoundedCornerShape((size/4).dp)))
}

@Composable fun Workspace(vm:Guardian) {
    val x by vm.state.collectAsState()
    val p=x.page
    val pick=rememberLauncherForActivityResult(OpenDocument()) { it?.let { vm.scan("File",it) } }
    val feed=rememberLauncherForActivityResult(OpenDocument()) { it?.let(vm::importFeed) }
    var export by rememberSaveable { mutableStateOf("") }
    val save=rememberLauncherForActivityResult(CreateDocument("*/*")) { it?.let { vm.export(it,export) } }
    val write:(String)->Unit={ export=it;save.launch("AEGIS-"+it) }
    val open:()->Unit={ pick.launch(arrayOf("*/*")) }
    val host=remember { SnackbarHostState() }
    LaunchedEffect(x.message,x.busy) {
        if(x.message.isNotBlank() && x.busy.isBlank()) { host.showSnackbar(x.message); vm.message("") }
    }
    val tabs=listOf("Home","Apps","Lab","Cases","Tools")
    val icons=listOf(Icons.Default.Home,Icons.AutoMirrored.Filled.List,Icons.Default.Search,Icons.Default.Lock,Icons.Default.Settings)
    BackHandler(x.busy!="" || x.stack.size>1 || p!="Home") { vm.back() }
    MaterialTheme(colorScheme=darkColorScheme(primary=teal,secondary=sky,background=navy,surface=panel,
        onPrimary=navy,onBackground=Color(0xFFF1F6FA),onSurface=Color.White)) {
        if(workspaceGate(x,vm)) return@MaterialTheme
        Scaffold(snackbarHost={SnackbarHost(host)},bottomBar={
            if(x.prefs.consent && x.busy=="") NavigationBar(containerColor=Color(0xFF0E1926)) {
                tabs.forEachIndexed { i,t ->
                    val active=when(x.stack.first()) {
                        "Case","Evidence" -> "Cases"
                        "File results" -> "Lab"
                        "Results" -> "Apps"
                        else -> x.stack.first()
                    }
                    NavigationBarItem(active==t,{
                        if(t=="Home" || t=="Apps") vm.select(x.deviceScan,t,true)
                        else vm.go(t,true)
                    },{Icon(icons[i],null)},label={ Text(t) },
                    colors=NavigationBarItemDefaults.colors(indicatorColor=Color(0xFF173E45),selectedIconColor=teal,
                        selectedTextColor=teal,unselectedIconColor=muted,unselectedTextColor=muted))
                }
            }
        }) { padding ->
            Box(Modifier.fillMaxSize().padding(padding).imePadding(),contentAlignment=Alignment.TopCenter) {
                val frame=Modifier.widthIn(max=680.dp).fillMaxSize().padding(horizontal=20.dp)
                when {
                    x.busy!="" -> Column(frame,verticalArrangement=Arrangement.Center) {
                        Mark(68)
                        Heading(if(x.cancellable) "Examining locally" else "Working locally")
                        Spacer(Modifier.height(18.dp))
                        if(x.total>0) {
                            LinearProgressIndicator({x.done.toFloat()/x.total},Modifier.fillMaxWidth())
                            Text("${x.done} of ${x.total} packages",Modifier.padding(vertical=14.dp))
                        } else LinearProgressIndicator(Modifier.fillMaxWidth().padding(vertical=14.dp))
                        Label(x.busy)
                        if(x.cancellable) TextButton(onClick=vm::cancel) { Text("Cancel scan") }
                    }
                    !x.ready -> Column(frame,verticalArrangement=Arrangement.Center) {
                        Heading("Workspace unavailable")
                        Action("Retry") { vm.select(null,"Home",true) }
                    }
                    !x.prefs.consent -> Column(frame.verticalScroll(rememberScrollState()).padding(vertical=40.dp),
                        verticalArrangement=Arrangement.spacedBy(20.dp)) {
                        Mark(80)
                        Text("AEGIS",fontSize=38.sp,fontWeight=FontWeight.Bold,letterSpacing=4.sp)
                        Text("Android Endpoint Guardian and Investigation Suite",fontSize=22.sp,lineHeight=29.sp)
                        Panel {
                            Text("Private by design",color=teal,fontWeight=FontWeight.Bold)
                            Text("AEGIS reads the visible app list, permissions, signing details and accessible APKs. Scans and cases stay on this device until you export them.")
                            Label("No network permission or root. Daily background scans and alerts are optional. Android confirms uninstall requests.")
                        }
                        Label("Published indicators cover a limited set of samples. Findings require review. Local records are encrypted. Erase them in Settings.")
                        Action("Agree and continue",true) { vm.preferences(x.prefs.copy(consent=true)) }
                    }
                    else -> key(p,x.selected?.key,x.pkg) {
                        Column(frame) {
                            Row(Modifier.fillMaxWidth().padding(vertical=12.dp),verticalAlignment=Alignment.CenterVertically) {
                                if(p=="Home") {
                                    Mark(38)
                                    Text("AEGIS",Modifier.padding(start=10.dp),fontSize=20.sp,letterSpacing=3.sp,fontWeight=FontWeight.Bold)
                                    Spacer(Modifier.weight(1f))
                                    Label("●   LOCAL ONLY",teal)
                                } else {
                                    IconButton(onClick=vm::back) {Icon(Icons.AutoMirrored.Filled.ArrowBack,"Back")}
                                    Text(p,fontSize=22.sp,fontWeight=FontWeight.Bold)
                                }
                            }
                            LazyColumn(verticalArrangement=Arrangement.spacedBy(11.dp),
                                contentPadding=PaddingValues(top=5.dp,bottom=24.dp)) {
                                when(p) {
                                    "Home","Results","Device scan","History","Lab","Apps","Privacy","Details","File results" ->
                                        scanning(x,vm,open,write)
                                    else -> investigations(x,vm,write) { feed.launch(arrayOf("*/*")) }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
