# Toolbox Release R8 Rules
# Enables code shrinking and optimization while preserving JNI bindings,
# Android components, ONNX Runtime, MediaPipe, and reflection entry points.

-keepattributes SourceFile,LineNumberTable,*Annotation*,Signature,InnerClasses,EnclosingMethod

# Keep FFmpegKit, Whisper, and ONNX Runtime JNI classes and native methods
-keep class com.arthenica.ffmpegkit.** { *; }
-keep class dev.ffmpegkit.whisper.** { *; }
-keep class ai.onnxruntime.** { *; }

# Keep MediaPipe & AndroidX native/reflective entry points
-keep @androidx.annotation.Keep class * { *; }
-keepclasseswithmembernames class * {
    native <methods>;
}
-keep class com.google.mediapipe.** { *; }
-dontwarn com.google.mediapipe.**
-dontwarn com.google.common.**
