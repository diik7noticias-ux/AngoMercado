# ProGuard rules for AngoMercado

# Keep Room entities, DAOs and database builders
-keep class com.example.data.** { *; }
-keepclassmembers class com.example.data.** { *; }

# Keep serialization and models
-keepattributes *Annotation*,Signature,InnerClasses,EnclosingMethod
-keepclassmembers class * {
    @androidx.room.* <methods>;
}

# Keep OkHttp, Retrofit and Kotlinx serialization / JSON parsers
-dontwarn okhttp3.**
-dontwarn okio.**
-keep class okhttp3.** { *; }
-keep interface okhttp3.** { *; }

# Keep data classes and Parcelable implementations
-keepclassmembers public class * implements android.os.Parcelable {
    public static final android.os.Parcelable$Creator CREATOR;
}

# Suppress warnings for unreferenced optional libraries
-dontwarn kotlinx.coroutines.**
-dontwarn com.google.gson.**
