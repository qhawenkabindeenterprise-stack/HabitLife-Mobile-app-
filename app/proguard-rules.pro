# Preserve source file and line numbers for readable Play Console crash & ANR deobfuscation
-keepattributes SourceFile,LineNumberTable,*Annotation*,Signature,InnerClasses,EnclosingMethod
-renamesourcefileattribute SourceFile

# Keep Firestore & data model classes serialized via reflection
-keep class com.example.data.model.** { *; }
-keep class com.example.calendar.** { *; }
-keep class com.example.payment.** { *; }
-keep class com.example.subscription.** { *; }
-keep class com.example.shield.** { *; }
-keep class com.example.ai.** { *; }

# Keep Moshi generated adapters & annotations
-keepclassmembers class * {
    @com.squareup.moshi.FromJson <methods>;
    @com.squareup.moshi.ToJson <methods>;
}
-keep @com.squareup.moshi.JsonClass class * { *; }

# Keep Retrofit service interfaces
-keepattributes RuntimeVisibleAnnotations,RuntimeVisibleParameterAnnotations
-keepclassmembers,allowshrinking,allowobfuscation interface * {
    @retrofit2.http.* <methods>;
}
-dontwarn kotlin.Unit
-dontwarn retrofit2.Platform$Java8
-dontwarn okhttp3.**
-dontwarn okio.**
