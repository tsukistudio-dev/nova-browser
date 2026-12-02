# WireGuard tunnel library
-keep class com.wireguard.** { *; }
-dontwarn com.wireguard.**
# OkHttp
-dontwarn okhttp3.**
-dontwarn okio.**
# Room / Kotlin metadata
-keepattributes *Annotation*
