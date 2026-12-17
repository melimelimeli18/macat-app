# kotlinx.serialization: keep generated serializers for template JSON models
-keepattributes *Annotation*, InnerClasses
-keepclassmembers class com.macat.app.** {
    *** Companion;
}
-keepclasseswithmembers class com.macat.app.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class com.macat.app.**$$serializer { *; }

# MapLibre uses JNI callbacks
-keep class org.maplibre.** { *; }
-dontwarn org.maplibre.**

# ML Kit / Play Services vision: components are looked up by class at runtime through
# MlKitContext. R8 full mode merged/stripped them, so MultiFlavorDetectorCreator came back
# null and the camera + gallery import crashed in release builds.
-keep class com.google.mlkit.** { *; }
-keep class com.google.android.gms.internal.mlkit_** { *; }
-keep class com.google.android.gms.vision.** { *; }
-keep class com.google.firebase.components.** { *; }
-keep class * implements com.google.firebase.components.ComponentRegistrar { *; }
-dontwarn com.google.mlkit.**
-dontwarn com.google.android.gms.internal.mlkit_**
