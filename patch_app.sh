awk '
/container = AppContainer\(this\)/ {
    print
    print "        if (hasBluetoothPermissions()) {"
    print "            container.bluetoothManager.startListening()"
    print "            val serviceIntent = android.content.Intent(this, com.example.service.call.CallForegroundService::class.java)"
    print "            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {"
    print "                startForegroundService(serviceIntent)"
    print "            } else {"
    print "                startService(serviceIntent)"
    print "            }"
    print "        }"
    next
}
/}$/ {
    if (in_end == 0) {
        in_end = 1
        print "    private fun hasBluetoothPermissions(): Boolean {"
        print "        val required = mutableListOf(android.Manifest.permission.RECORD_AUDIO)"
        print "        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S) {"
        print "            required.add(android.Manifest.permission.BLUETOOTH_CONNECT)"
        print "        }"
        print "        return required.all { androidx.core.content.ContextCompat.checkSelfPermission(this, it) == android.content.pm.PackageManager.PERMISSION_GRANTED }"
        print "    }"
        print "}"
        next
    }
}
{print}
' ./app/src/main/java/com/example/BlueCallApplication.kt > temp_app.kt && mv temp_app.kt ./app/src/main/java/com/example/BlueCallApplication.kt
