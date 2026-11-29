# Retrofit / Gson
-keepattributes Signature, InnerClasses, EnclosingMethod
-dontwarn okhttp3.**
-dontwarn okio.**
-keep class com.clipone.app.data.api.** { *; }
-keep class com.clipone.app.data.templates.** { *; }
-keep class com.clipone.app.data.api.** { *; }
-keepclassmembers class * { @com.google.gson.annotations.SerializedName <fields>; }
