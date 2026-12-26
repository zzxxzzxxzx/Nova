# ProGuard / R8 configuration for NOVA Browser
# Preserve un-obfuscated symbols while stripping unused library code (especially material-icons-extended)
-dontobfuscate
-dontoptimize

# Preserve line numbers and source annotations
-keepattributes SourceFile,LineNumberTable,*Annotation*,Signature,InnerClasses,EnclosingMethod

# Keep WebView JavaScript interfaces
-keepclassmembers class * {
    @android.webkit.JavascriptInterface <methods>;
}

# Keep Room Database and DAOs
-keep class * extends androidx.room.RoomDatabase
-keep class com.example.data.db.** { *; }
-keepclassmembers class com.example.data.db.** { *; }

# Keep Moshi and data models
-keep class com.example.data.settings.** { *; }
-keep class com.example.browser.** { *; }
-keep class com.example.media.** { *; }
-keep class com.example.diagnostics.** { *; }
-keep class com.example.security.** { *; }
-keep class com.example.ui.** { *; }
-keep class com.example.update.** { *; }
-keepclassmembers class * {
    @com.squareup.moshi.* <fields>;
    @com.squareup.moshi.* <methods>;
}

# Keep ML Kit & Firebase ComponentRegistrars with constructors/methods intact under R8 full mode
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
