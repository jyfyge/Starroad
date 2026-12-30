-keepattributes *Annotation*,Signature,InnerClasses,EnclosingMethod
-keep class kotlinx.serialization.** { *; }
-keepclassmembers class * {
    @kotlinx.serialization.Serializable <fields>;
}
-keep class androidx.room.** { *; }
-keep class com.github.mikephil.charting.** { *; }
-keep class ai.onnxruntime.** { *; }
-dontwarn ai.onnxruntime.**
-dontwarn io.realm.**
-dontwarn org.bouncycastle.**
-dontwarn javax.annotation.**
-dontwarn org.lsposed.hiddenapibypass.**
# mochi-compose 0.8.5 compiles its unused DefaultLightColorScheme lazy fallback against
# material-color-utilities 4.x while Miuix 0.9.5-rc08 resolves 6.1.0; Starroad always supplies
# MochiColorScheme directly via MochiHostTheme so DynamicScheme is never invoked at runtime.
-dontwarn com.materialkolor.scheme.DynamicScheme
-dontwarn com.materialkolor.scheme.DynamicScheme$Platform
