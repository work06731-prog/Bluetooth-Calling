awk '
/if \(isDiscovering\) \{/ {
    skip = 1
    brace_count = 0
}
skip == 1 {
    if ($0 ~ /\{/) brace_count++
    if ($0 ~ /\}/) brace_count--
    if (brace_count == 0) {
        skip = 0
    }
    next
}
/if \(scannedDevices.isNotEmpty\(\)\) \{/ {
    skip_scan = 1
    brace_count_scan = 0
}
skip_scan == 1 {
    if ($0 ~ /\{/) brace_count_scan++
    if ($0 ~ /\}/) brace_count_scan--
    if (brace_count_scan == 0) {
        skip_scan = 0
    }
    next
}
{print}
' ./app/src/main/java/com/example/presentation/HomeScreen.kt > temp_home2.kt && mv temp_home2.kt ./app/src/main/java/com/example/presentation/HomeScreen.kt
