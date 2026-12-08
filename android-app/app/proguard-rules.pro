# Keep Jellyfin Retrofit & Gson model classes
-keep class com.reelfin.android.data.** { *; }
-keepattributes Signature
-keepattributes *Annotation*

# Keep Media3 FFmpeg all-codec decoder (loaded via reflection by DefaultRenderersFactory & JNI)
-keep class androidx.media3.decoder.ffmpeg.** { *; }
-keep class org.jellyfin.media3.** { *; }
-dontwarn androidx.media3.decoder.ffmpeg.**
-dontwarn org.jellyfin.media3.**

# Keep SMBJ & BouncyCastle for SMB2/SMB3 network share streaming
-keep class com.reelfin.android.smb.** { *; }
-keep class com.hierynomus.** { *; }
-keep class org.bouncycastle.** { *; }
-dontwarn com.hierynomus.**
-dontwarn org.bouncycastle.**
-dontwarn javax.naming.**
-dontwarn org.slf4j.**

