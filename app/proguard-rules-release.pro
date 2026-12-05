# Toolbox Release R8 Rules
# Enables code shrinking and optimization while preserving JNI bindings,
# Android components, ML Kit, MediaPipe, and reflection entry points.

-keepattributes SourceFile,LineNumberTable,*Annotation*,Signature,InnerClasses,EnclosingMethod

# Keep FFmpegKit and Whisper JNI classes and native methods
-keep class com.arthenica.ffmpegkit.** { *; }
-keep class dev.ffmpegkit.whisper.** { *; }

# Keep ML Kit & Google Play Services native/reflective entry points
-keep @com.google.android.gms.common.annotation.KeepName class * { *; }
-keep @androidx.annotation.Keep class * { *; }
-keepclasseswithmembernames class * {
    native <methods>;
}
-keep class com.google.mlkit.** { *; }
-dontwarn com.google.mlkit.**
-keep class com.google.mediapipe.** { *; }
-dontwarn com.google.mediapipe.**
-dontwarn com.google.android.gms.**
-dontwarn com.google.common.**
