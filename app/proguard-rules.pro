# Keep Jsoup + kotlinx.serialization metadata for reflection-free parsing.
-dontwarn org.jsoup.**
-keep class org.jsoup.** { *; }
-keepattributes *Annotation*, Signature, InnerClasses, EnclosingMethod

# kotlinx.serialization
-dontnote kotlinx.serialization.**
-keepclassmembers class com.onhandrecipes.mobile.data.model.** {
    *** Companion;
}
-keepclasseswithmembers class com.onhandrecipes.mobile.data.model.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class com.onhandrecipes.mobile.data.model.**$$serializer { *; }

# Room database & generated implementations
-keep class * extends androidx.room.RoomDatabase
-dontwarn androidx.room.paging.**
-keepclassmembers class com.onhandrecipes.mobile.data.local.** { *; }

# OkHttp / Conscrypt optional warnings
-dontwarn okhttp3.**
-dontwarn okio.**
-dontwarn org.conscrypt.**
-dontwarn org.bouncycastle.**
-dontwarn org.openjsse.**
