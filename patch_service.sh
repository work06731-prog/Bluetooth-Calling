sed -i 's/return START_NOT_STICKY/return START_STICKY/g' ./app/src/main/java/com/example/service/call/CallForegroundService.kt
sed -i 's/Ongoing Bluetooth Call/Waiting for Bluetooth calls/g' ./app/src/main/java/com/example/service/call/CallForegroundService.kt
