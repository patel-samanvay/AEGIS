package com.aegis.mobileforensics

import java.io.OutputStream
import java.io.FilterOutputStream
import java.security.DigestOutputStream
import java.security.MessageDigest
import java.util.zip.ZipOutputStream
import java.util.zip.ZipEntry

// Signature covers exact manifest bytes. The manifest binds every exported file and the key.
fun Report.signed(output:OutputStream,auditHead:String,payload:(Evidence)->String) {
    require(auditIntact && evidence.none { it.integrity=="Mismatch" })
    ZipOutputStream(output).use { zip ->
        val manifest=linkedMapOf<String,String>()
        fun file(name:String,write:(OutputStream)->Unit) {
            zip.putNextEntry(ZipEntry(name))
            val digest=MessageDigest.getInstance("SHA-256")
            val stream=DigestOutputStream(object:FilterOutputStream(zip) {
                override fun close() { flush() }
                override fun write(b:ByteArray,off:Int,len:Int) { out.write(b,off,len) }
            },digest)
            write(stream)
            stream.flush()
            zip.closeEntry()
            manifest[name]=digest.digest().hex()
        }
        file("public.der") { it.write(Vault.publicKey()) }
        file("report.json") { write(it,false) }
        file("report.pdf") { write(it,true) }
        file("journal-head.txt") { it.write(auditHead.toByteArray()) }
        for(e in evidence) {
            val data=payload(e)
            check(verified(data,e))
            file("evidence/${e.key}.json") { it.write(data.toByteArray()) }
        }
        val text=json.toJson(manifest).toByteArray()
        val signature=Vault.sign(text)
        file("manifest.json") { it.write(text) }
        file("signature.der") { it.write(signature) }
    }
}
