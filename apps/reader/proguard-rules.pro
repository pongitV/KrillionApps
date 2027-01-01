# Krillion Reader R8 rules
-keepattributes Signature,InnerClasses,EnclosingMethod,*Annotation*
-keep class * extends uy.kohesive.injekt.api.FullTypeReference { *; }
-keep class * implements uy.kohesive.injekt.api.TypeReference { *; }
-keep class eu.kanade.tachiyomi.** { *; }
-keep class tachiyomi.** { *; }
-keep class com.squareup.zstd.** { *; }
-keep class uy.kohesive.injekt.** { *; }
-keep class okhttp3.** { *; }
-keep class okio.** { *; }
-keep class org.jsoup.** { *; }
-keep class rx.** { *; }
-keep class kotlinx.serialization.** { *; }
-keep class androidx.preference.** { *; }
-keepclasseswithmembernames,includedescriptorclasses class * {
    native <methods>;
}
-dontwarn com.squareup.zstd.**
-dontwarn org.jsoup.**
-dontwarn rx.**
-dontwarn okhttp3.**
-dontwarn okio.**

# Binary API used by external extension APKs, invisible to R8 reachability.
-keep class kotlin.** { *; }
-keep class kotlinx.coroutines.** { *; }
