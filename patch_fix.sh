# Fix HomeScreen.kt
sed -i '/import com.example.presentation.components.ActiveCallScreen/d' ./app/src/main/java/com/example/presentation/HomeScreen.kt
sed -i '/import com.example.presentation.components.IncomingCallDialog/d' ./app/src/main/java/com/example/presentation/HomeScreen.kt
sed -i '/package com.example.presentation/a import com.example.presentation.components.ActiveCallScreen\nimport com.example.presentation.components.IncomingCallDialog' ./app/src/main/java/com/example/presentation/HomeScreen.kt

# Fix CallForegroundService.kt line 47
sed -i 's/val fullScreenIntent = Intent(this@CallForegroundService, MainActivity::class.java).apply {/val fullScreenIntent = Intent(this@CallForegroundService, MainActivity::class.java).apply {/g' ./app/src/main/java/com/example/service/call/CallForegroundService.kt
