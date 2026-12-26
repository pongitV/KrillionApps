# Shared consumer ProGuard/R8 rules propagated to all Krillion apps
-keepattributes *Annotation*
-keepclasseswithmembernames,includedescriptorclasses class * {
    native <methods>;
}
-keep class com.krillion.core.common.shizuku.KrillionShizukuUserService { *; }
-keep class com.krillion.core.common.shizuku.IKrillionShizukuService { *; }
-keep class com.krillion.core.common.shizuku.IKrillionShizukuService$** { *; }
-keep class rikka.shizuku.** { *; }
-dontwarn rikka.shizuku.**
