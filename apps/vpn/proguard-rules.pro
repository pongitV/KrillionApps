# Keep WireGuard tunnel engine JNI and config classes intact under R8
-keep class com.wireguard.** { *; }
-dontwarn com.wireguard.**
