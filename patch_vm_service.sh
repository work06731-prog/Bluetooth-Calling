awk '
/bluetoothManager.startListening\(\)/ {
    print
    print "        val context = (db as androidx.room.RoomDatabase).run { \"unused\" }"
    print "        // we dont have context directly in ViewModel, but we can use AppContainer"
    next
}
{print}
' ./app/src/main/java/com/example/presentation/AppViewModel.kt > temp_vm.kt
