package io.github.muntashirakon.adb

import android.os.Build
import com.tarunesc.essentials.AdbLocal
import com.tarunesc.essentials.PairingKeys
import com.tarunesc.essentials.RingState
import com.tarunesc.essentials.spacePackages
import kotlinx.coroutines.*
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.net.InetAddress
import java.net.ServerSocket
import java.net.Socket
import java.security.KeyStore
import javax.net.ssl.*

@RunWith(RobolectricTestRunner::class)
@Config(sdk=[35])
class AdbSessionTest {
    private fun read(socket:Socket)=AdbProtocol.Message.parse(socket.getInputStream(),0x01000001,1024*1024)
    private fun Socket.send(bytes:ByteArray) {
        getOutputStream().apply { write(bytes); flush() }
    }
    private fun simulate(server:ServerSocket) {
        val serverId=PairingKeys.generate()
        val password="test-only".toCharArray()
        val store=KeyStore.getInstance("PKCS12").apply {
            load(null,null)
            setKeyEntry("test",serverId.privateKey,password,arrayOf(serverId.certificate))
        }
        val keys=KeyManagerFactory.getInstance(KeyManagerFactory.getDefaultAlgorithm()).apply { init(store,password) }
        val tls=SSLContext.getInstance("TLSv1.3").apply { init(keys.keyManagers,null,null) }
        server.soTimeout=9000
        server.accept().use { raw ->
            raw.soTimeout=7000
            assertEquals(AdbProtocol.A_CNXN,read(raw).command)
            raw.send(AdbProtocol.generateStls())
            assertEquals(AdbProtocol.A_STLS,read(raw).command)
            val socket=tls.socketFactory.createSocket(raw,"127.0.0.1",raw.port,true) as SSLSocket
            socket.use {
                it.useClientMode=false
                it.startHandshake()
                it.send(AdbProtocol.generateConnect(35))
                val space=spacePackages.first()
                val fixtures=listOf(
                    "id -u && getprop ro.product.model" to "2000\r\n${Build.MODEL}",
                    "pm disable-user --user 0 $space" to "Package $space new state: disabled-user",
                    "pm enable --user 0 $space" to "Package $space new state: enabled",
                    "dumpsys audio" to "mVolumePolicy=VolumePolicy[doNotDisturbWhenSilent=false]",
                    "cmd audio set-ringer-mode SILENT" to "APPLIED",
                    "getevent -p" to "add device 7: /dev/input/event0\r\n  name:   \"gpio-keys\"",
                    "getevent /dev/input/event0" to "0001 00fa 00000001\r\n0001 00fa 00000002\r\n0001 00fa 00000000"
                )
                for((n,fixture) in fixtures.withIndex()) {
                    var request=read(it)
                    while(request.command==AdbProtocol.A_CLSE || request.command==AdbProtocol.A_OKAY) request=read(it)
                    assertEquals(AdbProtocol.A_OPEN,request.command)
                    val line=request.payload.decodeToString()
                    assertTrue(line,line.startsWith("shell:"+fixture.first))
                    val id=request.arg0
                    it.send(AdbProtocol.generateReady(n+1,id))
                    val data=(fixture.second+"\r\n\r\nESSENTIALS_DONE\r\n").toByteArray()
                    it.send(AdbProtocol.generateWrite(n+1,id,data,0,data.size))
                    val ack=read(it)
                    assertTrue(ack.command==AdbProtocol.A_OKAY || ack.command==AdbProtocol.A_CLSE)
                    it.send(AdbProtocol.generateClose(n+1,id))
                }
            }
        }
    }
    @Test fun localTlsSession()=runBlocking {
        ServerSocket(0,1,InetAddress.getByName("127.0.0.1")).use { server ->
            val peer=async(Dispatchers.IO) { simulate(server) }
            val session=AdbLocal(PairingKeys.generate())
            try {
                session.connect(server.localPort)
                assertTrue(session.connected)
                assertTrue(session.setSpace(spacePackages.first(),false))
                assertTrue(session.setSpace(spacePackages.first(),true))
                assertTrue(session.silentAllowed())
                session.applyInternalMode(RingState.MUTE)
                val events=mutableListOf<Boolean>()
                var started=false
                try {
                    withTimeout(6000) { session.watch({ started=true }) { down,_ -> events.add(down) } }
                } catch (_:java.io.IOException) { }
                peer.await()
                assertTrue(started)
                assertEquals(listOf(true,false),events)
            } finally { session.close() }
        }
    }
}
