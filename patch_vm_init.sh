awk '
/audioEngine.onDisconnected = \{/ {
    print "        if (bluetoothManager.connectedDevice.value != null) {"
    print "            _isCallActive.value = true"
    print "        }"
    print
    next
}
{print}
' ./app/src/main/java/com/example/presentation/AppViewModel.kt > temp_vm.kt && mv temp_vm.kt ./app/src/main/java/com/example/presentation/AppViewModel.kt
