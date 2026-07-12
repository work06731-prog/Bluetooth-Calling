awk '
/actions = \{/ {
    print
    in_actions = 1
    next
}
in_actions == 1 && /IconButton\(onClick = onSettingsClick\)/ {
    in_actions = 0
    print
    next
}
in_actions == 1 {
    next
}
{print}
' ./app/src/main/java/com/example/presentation/HomeScreen.kt > temp_home3.kt && mv temp_home3.kt ./app/src/main/java/com/example/presentation/HomeScreen.kt
