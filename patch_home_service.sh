awk '
/viewModel.initializeBluetooth\(\)/ {
    print
    print "        val serviceIntent = android.content.Intent(context, com.example.service.call.CallForegroundService::class.java)"
    print "        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {"
    print "            context.startForegroundService(serviceIntent)"
    print "        } else {"
    print "            context.startService(serviceIntent)"
    print "        }"
    next
}
{print}
' ./app/src/main/java/com/example/presentation/HomeScreen.kt > temp_home.kt && mv temp_home.kt ./app/src/main/java/com/example/presentation/HomeScreen.kt
