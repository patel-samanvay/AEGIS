package com.aegis.mobileforensics

import android.content.Context
import android.content.pm.*
import android.os.Build
import java.io.File
import java.io.InputStream
import java.time.Instant

@Suppress("DEPRECATION")
class Scanner(private val context:Context) {
    private val pm=context.packageManager
    private val flags=PackageManager.GET_PERMISSIONS or PackageManager.GET_META_DATA or
        PackageManager.GET_ACTIVITIES or PackageManager.GET_PROVIDERS or PackageManager.GET_SERVICES or
        PackageManager.GET_RECEIVERS or PackageManager.MATCH_DISABLED_COMPONENTS or
        (if(Build.VERSION.SDK_INT>=28) PackageManager.GET_SIGNING_CERTIFICATES else PackageManager.GET_SIGNATURES)

    fun visible()=pm.getInstalledApplications(0).map { it.packageName }.sorted()

    private fun parse(p:PackageInfo, installed:Boolean):Sample {
        val a=requireNotNull(p.applicationInfo)
        val certs=if(Build.VERSION.SDK_INT>=28) p.signingInfo?.apkContentsSigners else p.signatures
        val perms=linkedMapOf<String,Boolean?>()
        p.requestedPermissions?.forEachIndexed { i, name ->
            perms[name]=if(installed) p.requestedPermissionsFlags?.getOrNull(i)?.let {
                it and PackageInfo.REQUESTED_PERMISSION_GRANTED != 0
            } else null
        }
        val parts=mutableListOf<String>()
        fun component(c:ComponentInfo,type:String,guard:String?) {
            if((type=="receiver" && guard=="android.permission.BIND_DEVICE_ADMIN") ||
                (type=="service" && guard in listOf("android.permission.BIND_ACCESSIBILITY_SERVICE",
                    "android.permission.BIND_NOTIFICATION_LISTENER_SERVICE"))) perms["Capability:$guard"]=null
            parts+="${if(c.exported) "Exported" else "Internal"} $type • ${c.name}${guard?.let { " • $it" }.orEmpty()}"
        }
        p.activities?.forEach { component(it,"activity",it.permission) }
        p.services?.forEach { component(it,"service",it.permission) }
        p.receivers?.forEach { component(it,"receiver",it.permission) }
        p.providers?.forEach { component(it,"provider",it.readPermission) }
        val installer=if(installed) runCatching {
            if(Build.VERSION.SDK_INT>=30) pm.getInstallSourceInfo(p.packageName).installingPackageName
            else pm.getInstallerPackageName(p.packageName)
        }.getOrNull() else null
        fun date(t:Long)=if(installed && t>0) Instant.ofEpochMilli(t).toString() else null
        val signatures=certs.orEmpty().map { digest(it.toByteArray()) }.sorted()
        return Sample(p.packageName, if(installed) a.loadLabel(pm).toString().take(160) else p.packageName,
            p.versionName.orEmpty().take(150), if(Build.VERSION.SDK_INT>=28) p.longVersionCode else p.versionCode.toLong(),
            a.minSdkVersion,a.targetSdkVersion,a.flags and ApplicationInfo.FLAG_SYSTEM!=0,installer,
            date(p.firstInstallTime),date(p.lastUpdateTime),signers=signatures,
            splits=p.splitNames.orEmpty().toList(),permissions=perms,components=parts,
            metadata=a.metaData?.keySet()?.sorted().orEmpty(),debug=a.flags and ApplicationInfo.FLAG_DEBUGGABLE!=0,
            signingHistory=if(Build.VERSION.SDK_INT>=28) p.signingInfo?.signingCertificateHistory?.map {digest(it.toByteArray())} else null,
            errors=if(signatures.isEmpty()) listOf("Signing identity unavailable") else emptyList())
    }

    fun installed(pkg:String,full:Boolean,check:()->Unit):Sample {
        val p=pm.getPackageInfo(pkg,flags)
        val s=parse(p,true)
        val file=File(requireNotNull(p.applicationInfo).sourceDir)
        val size=file.length().takeIf { it>0 }
        if(!full) return s.copy(bytes=size)
        val errors=s.errors.toMutableList()
        var budget=1024L*1024*1024
        fun hash(part:File,label:String):String? {
            check()
            val n=part.length()
            if(n !in 1..budget) {
                errors+="${label.take(100)} unavailable or exceeds 1 GiB package budget"
                return null
            }
            budget-=n
            return try { part.inputStream().use { hashes(it,legacy=false,limit=n,check=check).first() } }
            catch(e:Exception) { check(); errors+="Unreadable ${label.take(100)}"; null }
        }
        val base=hash(file,"Base APK")
        val parts=linkedMapOf<String,String>()
        val paths=p.applicationInfo?.splitSourceDirs.orEmpty()
        if(paths.size!=s.splits.size) errors+="Split metadata incomplete"
        paths.forEachIndexed { index,path ->
            val name=s.splits.getOrNull(index) ?: File(path).name
            hash(File(path),name)?.let { parts[name]=it }
        }
        if(pm.getPackageInfo(pkg,0).lastUpdateTime!=p.lastUpdateTime)
            return s.copy(errors=errors+"App updated during scan. Repeat scan.")
        return s.copy(bytes=size,sha256=base,splitHashes=parts,errors=errors)
    }

    fun imported(input:InputStream,check:()->Unit):Sample {
        val file=File.createTempFile("triage-", ".apk", context.cacheDir)
        try {
            val h=file.outputStream().use { hashes(input,it,check=check) }
            val base=try {
                val archive=inspect(file,check)
                val p=pm.getPackageArchiveInfo(file.path,flags)
                if(p==null) Sample("Unparsed file",archive=archive,errors=listOf("Android rejected package metadata"))
                else parse(p,false).copy(archive=archive)
            } catch(e:Exception) {
                check()
                Sample("Unparsed file",errors=listOf("Not an APK, malformed or exceeds analysis limits. Hashes only."))
            }
            return base.copy(bytes=file.length(),sha256=h[0],sha1=h[1],md5=h[2])
        } finally { file.delete() }
    }
}
