# Keep Jsoup + kotlinx.serialization metadata for reflection-free parsing.
-dontwarn org.jsoup.**
-keep class org.jsoup.** { *; }
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.**
-keepclassmembers class com.onhandrecipes.mobile.data.model.** {
    *** Companion;
}
-keepclasseswithmembers class com.onhandrecipes.mobile.data.model.** {
    kotlinx.serialization.KSerializer serializer(...);
}
