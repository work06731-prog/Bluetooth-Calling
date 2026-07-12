awk '
/if \(bluetoothManager.connectedDevice.value != null\) \{/ {
    print
    print "            timerJob = viewModelScope.launch {"
    print "                while (true) {"
    print "                    kotlinx.coroutines.delay(1000)"
    print "                    _callDurationSeconds.value++"
    print "                }"
    print "            }"
    next
}
{print}
' ./app/src/main/java/com/example/presentation/AppViewModel.kt > temp_vm2.kt && mv temp_vm2.kt ./app/src/main/java/com/example/presentation/AppViewModel.kt
