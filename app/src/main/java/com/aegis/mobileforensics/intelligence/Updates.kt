package com.aegis.mobileforensics

import java.security.KeyFactory
import java.security.Signature
import java.security.spec.X509EncodedKeySpec
import java.util.Base64
import java.io.ByteArrayOutputStream
import java.io.InputStream
import java.time.Instant
import android.content.Context
import android.net.Uri
import com.google.gson.JsonParser

data class SignedPack(val sequence:Long,val feed:Feed,val revision:String,val sha256:String)
data class Controls(val monitoring:Boolean=false,val notifications:Boolean=false,val lock:Boolean=false,
    val document:String="",val lastCheck:String="",val status:String="")
fun readBounded(input:InputStream):String {
    val bytes=ByteArrayOutputStream()
    input.use { hashes(it,bytes,false,1048576) }
    return bytes.toString("UTF-8")
}

fun verifyPack(raw:String,publicKey:String,floor:Long=0,clock:Instant=Instant.now()):SignedPack {
    require(raw.length in 1..1048576)
    val chunks=raw.trim().split('.',limit=2)
    require(chunks.size==2 && chunks[0].length<=128)
    val decode=Base64.getDecoder()
    val key=KeyFactory.getInstance("EC").generatePublic(X509EncodedKeySpec(decode.decode(publicKey.trim())))
    val payload=decode.decode(chunks[1])
    val verifier=Signature.getInstance("SHA256withECDSA")
    verifier.initVerify(key)
    verifier.update(payload)
    require(verifier.verify(decode.decode(chunks[0]))) { "Untrusted update" }
    val rawJson=String(payload,Charsets.UTF_8)
    val obj=JsonParser.parseString(rawJson).asJsonObject
    val seq=obj["sequence"].asLong
    require(seq>floor && seq<=clock.epochSecond+86400) { "Stale or future update" }
    val revision=obj["revision"].asString
    require(revision.matches(Regex("[a-f0-9]{40}")))
    return SignedPack(seq,parseFeed(rawJson),revision,digest(payload))
}
fun Context.packKey()=assets.open("feed-public.txt").bufferedReader().use {it.readText()}
fun Context.readPack(uri:Uri):String {
    require(uri.scheme=="content")
    return readBounded(requireNotNull(contentResolver.openInputStream(uri)))
}
