sed -i 's/val toastMessages = bluetoothManager.toastMessages/private val _toastMessages = MutableSharedFlow<String>(extraBufferCapacity = 1)\n    val toastMessages = _toastMessages.asSharedFlow()/' ./app/src/main/java/com/example/presentation/AppViewModel.kt

awk '
/init \{/ {
    print
    print "        viewModelScope.launch {"
    print "            bluetoothManager.toastMessages.collect { msg ->"
    print "                _toastMessages.tryEmit(msg)"
    print "            }"
    print "        }"
    next
}
/audioEngine.stopAudio\(\)/ {
    if (in_end_call == 1) {
        print "        _toastMessages.tryEmit(\"Call ended\")"
    }
}
/fun endCall\(\) \{/ {
    in_end_call = 1
}
/val dev = connectedDevice.value/ {
    in_end_call = 0
}
{print}
' ./app/src/main/java/com/example/presentation/AppViewModel.kt > temp.kt && mv temp.kt ./app/src/main/java/com/example/presentation/AppViewModel.kt
