# ==============================================================================
# ReelFin R8 Full-Mode Minification & Resource Shrinking Rules
# ==============================================================================

-repackageclasses 'rf'
-allowaccessmodification

# Preserve generic type signatures & annotations required by Gson, Retrofit & R8 Full Mode
-keepattributes Signature,InnerClasses,EnclosingMethod,RuntimeVisibleAnnotations,RuntimeVisibleParameterAnnotations,AnnotationDefault

# Keep Kotlin Metadata for Gson/Retrofit reflection on data classes & suspend endpoints
-keep class kotlin.Metadata { *; }

# Keep ReelFin data models, Retrofit service interfaces & SMB records
-keep class com.reelfin.android.data.** { *; }
-keep class com.reelfin.android.smb.** { *; }

# Keep Gson TypeToken subclasses (used for SMB cast JSON deserialization)
-keep class com.google.gson.reflect.TypeToken { *; }
-keep class * extends com.google.gson.reflect.TypeToken

# Keep FileProvider for in-app APK updater
-keep class androidx.core.content.FileProvider { *; }

# Keep Media3 ExoPlayer & Jellyfin FFmpeg JNI native methods & reflection-loaded renderers
-keep class androidx.media3.decoder.ffmpeg.** { *; }
-keep class org.jellyfin.media3.** { *; }
-keepclasseswithmembernames class * {
    native <methods>;
}
-dontwarn androidx.media3.decoder.ffmpeg.**
-dontwarn org.jellyfin.media3.**

# Keep SMBJ & BouncyCastle classes used via reflection for SMB2/SMB3 negotiation & auth
-keep class com.hierynomus.** { *; }
-keep class org.bouncycastle.** { *; }
-dontwarn com.hierynomus.**
-dontwarn org.bouncycastle.**
-dontwarn javax.naming.**
-dontwarn org.slf4j.**

# Keep Tink / AndroidX EncryptedSharedPreferences proto & key manager reflection
-keep class com.google.crypto.tink.** { *; }
-keep class androidx.security.crypto.** { *; }
-dontwarn com.google.crypto.tink.**

# Retrofit / OkHttp / Okio optional platform classes
-dontwarn retrofit2.**
-dontwarn okhttp3.**
-dontwarn okio.**
-dontwarn org.codehaus.mojo.animal_sniffer.**

# Strip verbose debug/trace logging in release APKs
-assumenosideeffects class android.util.Log {
    public static int v(...);
    public static int d(...);
}
