# ProGuard rules for AngoMercado

# Keep Room entities, DAOs and database builders
-keep class com.example.data.** { *; }
-keepclassmembers class com.example.data.** { *; }
-keep class com.example.BuildConfig { *; }

# Keep WorkManager Workers instantiated via reflection
-keep class * extends androidx.work.ListenableWorker {
    public <init>(android.content.Context, androidx.work.WorkerParameters);
}
-keep class * extends androidx.work.CoroutineWorker {
    public <init>(android.content.Context, androidx.work.WorkerParameters);
}
-keep class com.example.worker.** { *; }

# Keep serialization and models
-keepattributes *Annotation*,Signature,InnerClasses,EnclosingMethod,RuntimeVisibleAnnotations
-keep class kotlin.Metadata { *; }
-keepclassmembers class * {
    @androidx.room.* <methods>;
}

# Keep OkHttp, Retrofit, Moshi and Kotlinx serialization / JSON parsers
-dontwarn okhttp3.**
-dontwarn okio.**
-dontwarn retrofit2.**
-keep class okhttp3.** { *; }
-keep interface okhttp3.** { *; }
-keepclassmembers,allowshrinking,allowobfuscation interface * {
    @retrofit2.http.* <methods>;
}
-keep class com.squareup.moshi.** { *; }

# Keep data classes and Parcelable implementations
-keepclassmembers public class * implements android.os.Parcelable {
    public static final android.os.Parcelable$Creator CREATOR;
}

# Suppress warnings for unreferenced optional libraries
-dontwarn kotlinx.coroutines.**
-dontwarn com.google.gson.**
-dontwarn org.bouncycastle.**
-dontwarn org.conscrypt.**
-dontwarn org.openjsse.**

# --- REGRAS KONEXAO (R8 & TINK) ---
# Ignorar classes em falta da biblioteca de criptografia
-dontwarn com.google.errorprone.annotations.**
-dontwarn com.google.crypto.tink.**
-dontwarn javax.annotation.**
-dontwarn javax.inject.**

# Manter as classes do Tink (criptografia)
-keep class com.google.crypto.tink.** { *; }
-keep class androidx.security.crypto.** { *; }
