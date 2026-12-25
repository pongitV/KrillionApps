# Shared consumer ProGuard/R8 rules propagated to all Krillion apps
-keepattributes *Annotation*
-keepclasseswithmembernames,includedescriptorclasses class * {
    native <methods>;
}
