package com.tarunesc.essentials

import android.content.Context
import android.os.Build
import android.os.SystemClock
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import io.github.muntashirakon.adb.AbsAdbConnectionManager
import kotlinx.coroutines.*
import org.bouncycastle.asn1.x500.X500Name
import org.bouncycastle.cert.jcajce.JcaX509v3CertificateBuilder
import org.bouncycastle.operator.jcajce.JcaContentSignerBuilder
import java.io.IOException
import java.math.BigInteger
import java.security.*
import java.security.cert.Certificate
import java.security.cert.CertificateFactory
import java.security.spec.PKCS8EncodedKeySpec
import java.util.Date
import java.util.concurrent.TimeUnit
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

internal data class Identity(val privateKey:PrivateKey,val certificate:Certificate)

internal object PairingKeys {
    private const val ALIAS="essentials-adb-wrap-v1"
    private const val AES="AES/GCM/NoPadding"
    private fun encode(data:ByteArray)=Base64.encodeToString(data,Base64.NO_WRAP)
    private fun decode(data:String)=Base64.decode(data,Base64.NO_WRAP)
    @Synchronized fun load(context:Context):Identity {
        val store=KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        val saved=context.getSharedPreferences("local_adb",Context.MODE_PRIVATE)
        val existing=store.getKey(ALIAS,null) as? SecretKey
        val wrap=existing ?: KeyGenerator.getInstance("AES","AndroidKeyStore").apply {
            init(KeyGenParameterSpec.Builder(ALIAS,KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
                .setKeySize(256).setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE).build())
        }.generateKey()
        val factory=CertificateFactory.getInstance("X.509")
        val ciphertext=saved.getString("key",null)
        if(existing!=null && ciphertext!=null) {
            val cipher=Cipher.getInstance(AES)
            cipher.init(Cipher.DECRYPT_MODE,wrap,GCMParameterSpec(128,decode(saved.getString("iv","")!!)))
            val raw=cipher.doFinal(decode(ciphertext))
            val privateKey=try {
                KeyFactory.getInstance("RSA").generatePrivate(PKCS8EncodedKeySpec(raw))
            } finally { raw.fill(0) }
            val cert=factory.generateCertificate(decode(saved.getString("cert","")!!).inputStream())
            return Identity(privateKey,cert)
        }
        val fresh=generate()
        val cert=fresh.certificate.encoded
        val cipher=Cipher.getInstance(AES).apply { init(Cipher.ENCRYPT_MODE,wrap) }
        val raw=fresh.privateKey.encoded
        val sealed=try { cipher.doFinal(raw) } finally { raw.fill(0) }
        check(saved.edit().putString("key",encode(sealed)).putString("cert",encode(cert))
            .putString("iv",encode(cipher.iv)).commit())
        return fresh
    }
    internal fun generate():Identity {
        val key=KeyPairGenerator.getInstance("RSA").apply { initialize(2048) }.generateKeyPair()
        val subject=X500Name("CN=Essentials")
        val now=System.currentTimeMillis()
        val cert=JcaX509v3CertificateBuilder(subject,BigInteger.valueOf(now),Date(now-86400000L),
            Date(now+315360000000L),subject,key.public).build(JcaContentSignerBuilder("SHA256withRSA").build(key.private)).encoded
        return Identity(key.private,CertificateFactory.getInstance("X.509").generateCertificate(cert.inputStream()))
    }
}

internal class AdbLocal(identity:Identity) {
    private val adb=object:AbsAdbConnectionManager() {
        override fun getPrivateKey()=identity.privateKey
        override fun getCertificate()=identity.certificate
        override fun getDeviceName()="Essentials"
    }.apply {
        setApi(Build.VERSION.SDK_INT)
        setTimeout(7,TimeUnit.SECONDS)
        setThrowOnUnauthorised(true)
    }
    val connected get()=adb.isConnected
    fun close() { runCatching { adb.disconnect() } }
    fun pair(port:Int,code:String) {
        require(port in 1024..65535 && validCode(code))
        check(adb.pair("127.0.0.1",port,code))
    }
    suspend fun connect(port:Int) {
        require(port in 1024..65535)
        check(runInterruptible(Dispatchers.IO) { adb.connect("127.0.0.1",port) })
        check(command("id -u && getprop ro.product.model").lines()==listOf("2000",Build.MODEL))
    }
    private suspend fun command(fixed:String):String=withTimeout(7500L) {
        runInterruptible(Dispatchers.IO) {
            adb.openStream("shell:$fixed; echo; echo ESSENTIALS_DONE").use { stream ->
                val text=StringBuilder()
                val reader=stream.openInputStream().bufferedReader()
                while(text.length<32768) {
                    val line=reader.readLine() ?: throw IOException("Connection lost")
                    if(line=="ESSENTIALS_DONE") return@runInterruptible text.toString().trim()
                    text.appendLine(line)
                }
                throw IOException("Unexpected response")
            }
        }
    }
    suspend fun setSpace(name:String,enable:Boolean):Boolean {
        require(name in spacePackages)
        val action=if(enable) "enable" else "disable-user"
        val expected=if(enable) "enabled" else "disabled-user"
        return command("pm $action --user 0 $name").lines().any { it.trim()=="Package $name new state: $expected" }
    }
    suspend fun silentAllowed()=safeMutePolicy(command("dumpsys audio | grep -m 1 'mVolumePolicy='"))
    suspend fun applyInternalMode(mode:RingState) {
        val target=when(mode) {
            RingState.MUTE -> "SILENT"
            RingState.VIBRATE -> "VIBRATE"
            RingState.RING -> "NORMAL"
        }
        check(command("cmd audio set-ringer-mode $target && echo APPLIED").lines().lastOrNull()=="APPLIED")
    }
    suspend fun watch(started:()->Unit,edge:(Boolean,Long)->Unit) {
        val input=gpioDevice(command("getevent -p | grep -E '^(add device|[[:space:]]*name:)'"))
            ?: throw IOException("Button input unavailable")
        runInterruptible(Dispatchers.IO) {
            adb.openStream("shell:getevent $input | while read -r type key value; do if [ \$type = 0001 ] && [ \$key = 00fa ]; then echo 0001 00fa \$value; fi; done").use { stream ->
                val reader=stream.openInputStream().bufferedReader()
                started()
                while(!Thread.currentThread().isInterrupted) {
                    val line=reader.readLine() ?: break
                    val down=essentialEdge(line) ?: continue
                    edge(down,SystemClock.uptimeMillis())
                }
            }
        }
    }
}
