cat << 'SVC' > ./app/src/main/java/com/example/service/call/CallForegroundService.kt
package com.example.service.call

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import com.example.MainActivity
import com.example.BlueCallApplication
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

class CallForegroundService : Service() {
    private val scope = CoroutineScope(Dispatchers.Main + Job())
    
    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == "STOP") {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                stopForeground(STOP_FOREGROUND_REMOVE)
            } else {
                @Suppress("DEPRECATION")
                stopForeground(true)
            }
            stopSelf()
            return START_NOT_STICKY
        }
        
        createNotificationChannel()
        updateNotification("Waiting for Bluetooth calls")
        
        val app = application as? BlueCallApplication
        val bm = app?.container?.bluetoothManager
        
        scope.launch {
            bm?.incomingCallRequest?.collect { dev ->
                if (dev != null) {
                    updateNotification("Incoming call from ${dev.name}")
                    val fullScreenIntent = Intent(this@CallForegroundService, MainActivity::class.java).apply {
                        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                    }
                    startActivity(fullScreenIntent)
                } else {
                    if (bm.connectedDevice.value == null) {
                        updateNotification("Waiting for Bluetooth calls")
                    }
                }
            }
        }
        
        scope.launch {
            bm?.connectedDevice?.collect { dev ->
                if (dev != null) {
                    updateNotification("Ongoing Call with ${dev.name}")
                } else if (bm.incomingCallRequest.value == null) {
                    updateNotification("Waiting for Bluetooth calls")
                }
            }
        }

        return START_STICKY
    }
    
    private fun updateNotification(text: String) {
        val pendingIntent = Intent(this, MainActivity::class.java).let { notificationIntent ->
            PendingIntent.getActivity(this, 0, notificationIntent, PendingIntent.FLAG_IMMUTABLE)
        }
        
        val notification: Notification = NotificationCompat.Builder(this, "bluecall_channel")
            .setContentTitle("BlueCall")
            .setContentText(text)
            .setSmallIcon(android.R.drawable.ic_menu_call)
            .setContentIntent(pendingIntent)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setOngoing(true)
            .build()
            
        startForeground(1, notification)
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val serviceChannel = NotificationChannel(
                "bluecall_channel",
                "BlueCall Service Channel",
                NotificationManager.IMPORTANCE_HIGH
            )
            val manager = getSystemService(NotificationManager::class.java)
            manager?.createNotificationChannel(serviceChannel)
        }
    }
}
SVC
