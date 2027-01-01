# Preserve line numbers for retraceable crash stack traces while obfuscating file names
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile

# Required attributes for Retrofit, Moshi, and Kotlin reflection
-keepattributes Signature,InnerClasses,EnclosingMethod,AnnotationDefault,RuntimeVisibleAnnotations,RuntimeVisibleParameterAnnotations

# Moshi: keep @JsonClass DTOs, generated adapters, and @Json field names
# (Retrofit, OkHttp, Moshi, Room, Billing, AdMob, and ML Kit include their own
# consumer ProGuard rules in their AARs, so avoid blanket -keep rules that lower
# R8 obfuscation percentage in Google Play Console.)
-keep @com.squareup.moshi.JsonClass class * { *; }
-keepclassmembers class * {
    @com.squareup.moshi.Json <fields>;
}
-keep class **JsonAdapter {
    public <init>(com.squareup.moshi.Moshi);
}

# Retrofit: preserve HTTP service interface method annotations
-keepclassmembers interface * {
    @retrofit2.http.** <methods>;
}

# Room: keep Database subclass and @Entity constructors/fields
-keep class * extends androidx.room.RoomDatabase {
    public <init>();
}
-keep @androidx.room.Entity class * { *; }
-dontwarn androidx.room.**

# OkHttp optional platform warnings
-dontwarn okhttp3.**
-dontwarn okio.**
-dontwarn org.conscrypt.**
-dontwarn org.bouncycastle.**
-dontwarn org.openjsse.**

# Google Play / Billing AIDL interfaces
-keep class com.android.vending.billing.** { *; }
