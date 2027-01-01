package com.tarunesc.essentials

import android.app.*
import android.content.*
import android.os.Build

class PairReply : BroadcastReceiver() {
    override fun onReceive(context:Context,intent:Intent) {
        if(intent.action!="com.tarunesc.essentials.PAIR") return
        val code=RemoteInput.getResultsFromIntent(intent)?.getCharSequence("code")?.toString()?.trim() ?: return
        Bridge.reply(intent.getIntExtra("port",-1),code)
    }
    companion object {
        private const val CHANNEL="wireless_pair"
        private const val ID=315
        fun cancel(context:Context)=context.getSystemService(NotificationManager::class.java).cancel(ID)
        fun show(context:Context,port:Int?) {
            val nm=context.getSystemService(NotificationManager::class.java)
            if(!nm.areNotificationsEnabled()) return
            nm.createNotificationChannel(NotificationChannel(CHANNEL,"Wireless pairing",NotificationManager.IMPORTANCE_DEFAULT))
            val note=Notification.Builder(context,CHANNEL)
                .setSmallIcon(R.drawable.ic_wifi)
                .setContentTitle(if(port==null) "Waiting for a pairing code" else "Pair Essentials · port $port")
                .setContentText(if(port==null) "Choose Pair device with pairing code." else "Keep the code open and tap Enter code below.")
                .setVisibility(Notification.VISIBILITY_SECRET).setOnlyAlertOnce(true).setTimeoutAfter(120000)
            if(port!=null) {
                val reply=Intent(context,PairReply::class.java).setAction("com.tarunesc.essentials.PAIR").putExtra("port",port)
                val action=PendingIntent.getBroadcast(context,port,reply,PendingIntent.FLAG_CANCEL_CURRENT or PendingIntent.FLAG_MUTABLE)
                val builder=Notification.Action.Builder(null,"Enter code",action)
                    .addRemoteInput(RemoteInput.Builder("code").setLabel("Six-digit pairing code").build())
                if(Build.VERSION.SDK_INT>=31) builder.setAuthenticationRequired(true)
                note.addAction(builder.build())
            }
            runCatching { nm.notify(ID,note.build()) }
        }
    }
}
