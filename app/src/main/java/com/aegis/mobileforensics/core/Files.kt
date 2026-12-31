package com.aegis.mobileforensics

import java.io.*
import java.security.MessageDigest
import java.util.zip.ZipFile
import kotlin.math.log2

private const val MIB = 1024*1024
private const val MAX_FILE = 256L*MIB
fun ByteArray.hex() = joinToString("") { (it.toInt() and 255).toString(16).padStart(2,'0') }
fun digest(bytes:ByteArray) = MessageDigest.getInstance("SHA-256").digest(bytes).hex()
fun hashes(input:InputStream, copy:OutputStream?=null, legacy:Boolean=true,
    limit:Long=MAX_FILE, check:()->Unit={}):List<String> {
    val engines = (if(legacy) listOf("SHA-256","SHA-1","MD5") else listOf("SHA-256")).map(MessageDigest::getInstance)
    val buf = ByteArray(65536)
    var total=0L
    while(true) {
        check()
        val n=input.read(buf)
        if(n<0) break
        total+=n
        require(n>0 && total<=limit) { "Invalid read or file exceeds ${limit/MIB} MiB" }
        engines.forEach { it.update(buf,0,n) }
        copy?.write(buf,0,n)
    }
    require(total>0) { "Empty file" }
    return engines.map { it.digest().hex() }
}

// Preflight the central directory before ZipFile allocates entry tables. Reject ZIP64.
private fun directory(file:File):Int = RandomAccessFile(file,"r").use { f ->
    require(f.length() in 22..MAX_FILE)
    val tail = ByteArray(minOf(65557L,f.length()).toInt())
    f.seek(f.length()-tail.size)
    f.readFully(tail)
    val b=java.nio.ByteBuffer.wrap(tail).order(java.nio.ByteOrder.LITTLE_ENDIAN)
    fun u(i:Int)=b.getShort(i).toInt() and 65535
    val end=(tail.size-22 downTo 0).firstOrNull { b.getInt(it)==0x06054b50 && it+22+u(it+20)==tail.size }
        ?: error("Missing ZIP directory")
    val count=u(end+10)
    require(count in 1..12000 && b.getInt(end+12) in 1..(6*MIB) && u(end+8)==count && b.getInt(end+4)==0)
    count
}

fun inspect(file:File, check:()->Unit={}):Archive {
    val expected=directory(file)
    val entries=mutableListOf<String>()
    val names=hashSetOf<String>()
    val urls=linkedSetOf<String>()
    val hosts=linkedSetOf<String>()
    val bins=IntArray(256)
    var sampled=0
    var declared=0L
    var chars=0
    val link=Regex("""https?://([A-Za-z0-9.-]{1,253})(?::[0-9]{1,5})?(?:/[^\s"'<>\x00-\x1f]{0,160})?""",RegexOption.IGNORE_CASE)
    ZipFile(file).use { z ->
        require(z.size()==expected)
        val all=z.entries().asSequence().toList()
        for(e in all) {
            check()
            val n=e.name
            chars+=n.length
            require(n.length in 1..512 && !n.startsWith('/') && '\\' !in n && ':' !in n &&
                ".." !in n.split('/') && n.none { it.isISOControl() } && names.add(n)) { "Unsafe or duplicate path" }
            declared+=e.size
            require(e.size in 0..MAX_FILE && declared<=512L*MIB && e.size<=200L*maxOf(1L,e.compressedSize) && chars<=600000)
            if(n=="AndroidManifest.xml") require(e.size in 1..(2*MIB).toLong())
            if(n=="resources.arsc") require(e.size<=32L*MIB)
            if(entries.size<500 || n.endsWith(".dex") || n.endsWith(".so") || n.endsWith(".apk",true)) entries+=n
        }
        require("AndroidManifest.xml" in names) { "Missing manifest" }
        for(e in all.sortedByDescending { it.name.endsWith(".dex") }) {
            check()
            if(sampled>=4*MIB) break
            if(e.isDirectory) continue
            val buf=ByteArray(minOf(4*MIB-sampled, MIB, e.size.toInt()))
            z.getInputStream(e).use { input -> DataInputStream(input).readFully(buf) }
            sampled+=buf.size
            for(v in buf) bins[v.toInt() and 255]++
            if(urls.size<100) for(m in link.findAll(String(buf,Charsets.ISO_8859_1))) {
                urls+=m.value
                hosts+=m.groupValues[1].lowercase().trimEnd('.')
                if(urls.size>=100) break
            }
        }
    }
    val entropy=bins.filter { it>0 }.sumOf { val p=it.toDouble()/sampled; -p*log2(p) }
    return Archive(entries,urls.toList(),hosts.toList(),entropy,sampled,expected)
}
