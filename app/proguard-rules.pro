-keepattributes *Annotation*
-keepclassmembers class * {
    @kotlinx.serialization.SerialName <fields>;
}
-keep,includedescriptorclasses class dev.keyops.hid.model.** { *; }
-dontwarn kotlinx.serialization.**
