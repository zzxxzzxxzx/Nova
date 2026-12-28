# ProGuard / R8 configuration for NOVA Browser
# R8 shrinking & optimization enabled for release builds.

# Preserve line numbers and annotations for diagnostics and reflection-based libraries
-keepattributes SourceFile,LineNumberTable,*Annotation*,Signature,InnerClasses,EnclosingMethod
-renamesourcefileattribute SourceFile

# Keep WebView JavaScript interfaces
-keepclassmembers class * {
    @android.webkit.JavascriptInterface <methods>;
}

# Keep Room Database and DAOs
-keep class * extends androidx.room.RoomDatabase { <init>(); }
-keep class com.example.data.db.** { *; }

# Keep Moshi-annotated models and generated adapters
-keep @com.squareup.moshi.JsonClass class * { *; }
-keepclassmembers class * {
    @com.squareup.moshi.* <fields>;
    @com.squareup.moshi.* <methods>;
}
-keep class * extends com.squareup.moshi.JsonAdapter { *; }

# Keep ML Kit & ComponentRegistrars required at runtime via reflection
-keep class * implements com.google.firebase.components.ComponentRegistrar {
    <init>();
    *;
}
-keep class com.google.mlkit.common.** { *; }
-keep class com.google.mlkit.vision.common.** { *; }
-keep class com.google.mlkit.vision.barcode.** { *; }

# Suppress known harmless warnings from transitive libraries
-dontwarn okio.**
-dontwarn retrofit2.**
-dontwarn com.google.mlkit.**
-dontwarn androidx.camera.**
-dontwarn com.google.errorprone.annotations.**
-dontwarn javax.annotation.**
-dontwarn org.conscrypt.**
-dontwarn org.openjsse.**
-dontwarn org.bouncycastle.**
