package com.aegis.mobileforensics

import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import java.security.KeyStore
import java.security.KeyPairGenerator
import java.security.Signature
import java.security.spec.ECGenParameterSpec
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

object Vault {
    // Keep individual calls small on older Keystore providers. Stage all output
    // locally until doFinal authenticates the complete record, including its AAD.
    private fun Cipher.finishRecord(input:ByteArray, offset:Int):ByteArray {
        val size=input.size-offset
        val block=16*1024
        if (android.os.Build.VERSION.SDK_INT>=28 || size<=block)
            return doFinal(input,offset,size)
        val out=java.io.ByteArrayOutputStream(size+16)
        var start=offset
        while (input.size-start>block) {
            update(input,start,block)?.let { out.write(it) }
            start+=block
        }
        out.write(doFinal(input,start,input.size-start))
        return out.toByteArray()
    }

    private const val STORAGE="aegis-v2-records"
    private const val SIGNING="aegis-v2-reports"
    private fun store()=KeyStore.getInstance("AndroidKeyStore").apply { load(null) }

    private val secret:SecretKey by lazy {
        store().getKey(STORAGE,null) as? SecretKey ?: KeyGenerator.getInstance("AES","AndroidKeyStore").run {
            init(KeyGenParameterSpec.Builder(STORAGE,KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
                .setKeySize(256).setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE).build())
            generateKey()
        }
    }

    fun seal(aad:String,data:ByteArray):ByteArray {
        val c=Cipher.getInstance("AES/GCM/NoPadding")
        c.init(Cipher.ENCRYPT_MODE,secret)
        c.updateAAD(aad.toByteArray())
        check(c.iv.size==12)
        return c.iv+c.finishRecord(data,0)
    }

    fun open(aad:String,data:ByteArray):ByteArray {
        require(data.size>=28)
        val c=Cipher.getInstance("AES/GCM/NoPadding")
        c.init(Cipher.DECRYPT_MODE,secret,GCMParameterSpec(128,data,0,12))
        c.updateAAD(aad.toByteArray())
        return c.finishRecord(data,12)
    }

    @Synchronized private fun identity():KeyStore.PrivateKeyEntry {
        val keys=store()
        if(!keys.containsAlias(SIGNING)) {
            KeyPairGenerator.getInstance("EC","AndroidKeyStore").apply {
                initialize(KeyGenParameterSpec.Builder(SIGNING,KeyProperties.PURPOSE_SIGN or KeyProperties.PURPOSE_VERIFY)
                    .setAlgorithmParameterSpec(ECGenParameterSpec("secp256r1"))
                    .setDigests(KeyProperties.DIGEST_SHA256).build())
            }.generateKeyPair()
        }
        return keys.getEntry(SIGNING,null) as KeyStore.PrivateKeyEntry
    }
    fun publicKey():ByteArray=identity().certificate.publicKey.encoded
    fun sign(message:ByteArray):ByteArray=Signature.getInstance("SHA256withECDSA").run {
        initSign(identity().privateKey)
        update(message)
        sign()
    }
}
