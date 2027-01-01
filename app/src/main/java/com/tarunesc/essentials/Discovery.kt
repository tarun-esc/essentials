package com.tarunesc.essentials

import android.content.Context
import android.net.nsd.NsdManager
import android.net.nsd.NsdServiceInfo
import android.os.Handler
import android.os.Looper
import java.net.NetworkInterface

@Suppress("DEPRECATION")
internal class Discovery(context:Context,private val result:(Boolean,Int?)->Unit) {
    private val nsd=context.getSystemService(NsdManager::class.java)
    private val main=Handler(Looper.getMainLooper())
    private val pending=ArrayDeque<Pair<Boolean,NsdServiceInfo>>()
    private val listeners=mutableListOf<NsdManager.DiscoveryListener>()
    private val active=mutableMapOf<Boolean,String>()
    private val seen=mutableSetOf<Pair<Boolean,String>>()
    private var resolving=false
    private var closed=false
    fun start() {
        for(pairing in listOf(false,true)) {
            val kind=if(pairing) "_adb-tls-pairing._tcp" else "_adb-tls-connect._tcp"
            val listener=object:NsdManager.DiscoveryListener {
                override fun onDiscoveryStarted(type:String) {}
                override fun onDiscoveryStopped(type:String) {}
                override fun onStartDiscoveryFailed(type:String,code:Int) {}
                override fun onStopDiscoveryFailed(type:String,code:Int) {}
                override fun onServiceFound(info:NsdServiceInfo) {
                    main.post {
                        if(!closed && seen.add(pairing to info.serviceName)) {
                            pending.addLast(pairing to info)
                            next()
                        }
                    }
                }
                override fun onServiceLost(info:NsdServiceInfo) {
                    main.post {
                        seen.remove(pairing to info.serviceName)
                        if(!closed && active[pairing]==info.serviceName) {
                            active.remove(pairing)
                            result(pairing,null)
                        }
                    }
                }
            }
            listeners.add(listener)
            runCatching { nsd.discoverServices(kind,NsdManager.PROTOCOL_DNS_SD,listener) }
        }
    }
    private fun next() {
        if(closed || resolving || pending.isEmpty()) return
        val (pairing,found)=pending.removeFirst()
        resolving=true
        fun done(info:NsdServiceInfo?) {
            main.post {
                if(!closed && info!=null && (pairing to found.serviceName) in seen &&
                    info.port in 1024..65535 && runCatching { info.host!=null &&
                        NetworkInterface.getByInetAddress(info.host)!=null }.getOrDefault(false)) {
                    active[pairing]=found.serviceName
                    result(pairing,info.port)
                }
                resolving=false
                next()
            }
        }
        try {
            nsd.resolveService(found,object:NsdManager.ResolveListener {
                override fun onResolveFailed(s:NsdServiceInfo,code:Int)=done(null)
                override fun onServiceResolved(s:NsdServiceInfo)=done(s)
            })
        } catch (_:Exception) { done(null) }
    }
    fun close() {
        closed=true
        listeners.forEach { runCatching { nsd.stopServiceDiscovery(it) } }
        listeners.clear()
        pending.clear()
    }
}
