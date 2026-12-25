# Regras de ofuscacao e preservacao JNI para Krillion Music
-keepattributes *Annotation*
-keepclasseswithmembernames,includedescriptorclasses class * {
    native <methods>;
}
-keep class com.krillion.music.nativeaudio.KrillionNativeAudio {
    *;
}
