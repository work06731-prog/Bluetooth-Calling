sed -i 's/fun HomeScreen(viewModel: AppViewModel, onSettingsClick: () -> Unit) {/fun HomeScreen(viewModel: AppViewModel, onSettingsClick: () -> Unit) {\n    val snackbarHostState = remember { androidx.compose.material3.SnackbarHostState() }\n    LaunchedEffect(Unit) {\n        viewModel.toastMessages.collect { msg ->\n            snackbarHostState.showSnackbar(msg)\n        }\n    }/' ./app/src/main/java/com/example/presentation/HomeScreen.kt

sed -i 's/Scaffold(/Scaffold(\n        snackbarHost = { androidx.compose.material3.SnackbarHost(snackbarHostState) },/' ./app/src/main/java/com/example/presentation/HomeScreen.kt

# Vibrator logic
awk '
/var ringtone by remember/ {
    print
    print "    val vibrator = context.getSystemService(android.content.Context.VIBRATOR_SERVICE) as? android.os.Vibrator"
    next
}
/ringtone\?\.play\(\)/ {
    print
    print "                    if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {"
    print "                        vibrator?.vibrate(android.os.VibrationEffect.createWaveform(longArrayOf(0, 1000, 1000), 0))"
    print "                    } else {"
    print "                        @Suppress(\"DEPRECATION\")"
    print "                        vibrator?.vibrate(longArrayOf(0, 1000, 1000), 0)"
    print "                    }"
    next
}
/ringtone\?\.stop\(\)/ {
    print
    print "            vibrator?.cancel()"
    next
}
{print}
' ./app/src/main/java/com/example/presentation/HomeScreen.kt > temp_home.kt && mv temp_home.kt ./app/src/main/java/com/example/presentation/HomeScreen.kt

