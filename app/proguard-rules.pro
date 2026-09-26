# Preserve line numbers and source file names for crash logging
-keepattributes SourceFile,LineNumberTable
-keepattributes Signature,InnerClasses,EnclosingMethod,AnnotationDefault,RuntimeVisibleAnnotations

# Retrofit specific rules
-keep class retrofit2.** { *; }
-keepclassmembers class * {
    @retrofit2.http.** <methods>;
}

# OkHttp rules
-keepattributes Signature
-keepattributes *Annotation*
-keep class okhttp3.** { *; }
-keep interface okhttp3.** { *; }
-dontwarn okhttp3.**

# Moshi specific rules
-keep class com.squareup.moshi.** { *; }
-keepclassmembers class * {
    @com.squareup.moshi.Json *;
}
-keep class * extends com.squareup.moshi.JsonAdapter
-keep class * implements com.squareup.moshi.JsonAdapter

# Keep our project models, DTOs, and Room entities
-keep class com.example.model.** { *; }
-keep class com.example.data.local.entity.** { *; }

# Room database rules
-keep class * extends androidx.room.RoomDatabase
-dontwarn androidx.room.**

# Google Play Billing rules
-keep class com.android.billingclient.** { *; }
-keep class com.android.vending.billing.** { *; }

# Google ML Kit rules
-keep class com.google.mlkit.** { *; }
-keep class com.google.android.gms.vision.** { *; }
