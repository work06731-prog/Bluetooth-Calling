cat << 'APP' > ./app/src/main/java/com/example/BlueCallApplication.kt
package com.example

import android.app.Application
import com.example.di.AppContainer

class BlueCallApplication : Application() {
    lateinit var container: AppContainer

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        if (hasBluetoothPermissions()) {
            container.bluetoothManager.startListening()
            val serviceIntent = android.content.Intent(this, com.example.service.call.CallForegroundService::class.java)
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
                startForegroundService(serviceIntent)
            } else {
                startService(serviceIntent)
            }
        }
    }

    private fun hasBluetoothPermissions(): Boolean {
        val required = mutableListOf(android.Manifest.permission.RECORD_AUDIO)
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S) {
            required.add(android.Manifest.permission.BLUETOOTH_CONNECT)
        }
        return required.all { androidx.core.content.ContextCompat.checkSelfPermission(this, it) == android.content.pm.PackageManager.PERMISSION_GRANTED }
    }
}
APP
