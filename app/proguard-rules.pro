# Gson
-keepattributes Signature
-keepattributes *Annotation*, InnerClasses, EnclosingMethod
-keep class com.google.gson.reflect.TypeToken { *; }
-keep class * extends com.google.gson.reflect.TypeToken
-keep class com.playhm.android.core.model.** { *; }
-keep class com.playhm.android.core.network.dto.** { *; }

# OkHttp & Okio
-dontwarn okhttp3.**
-dontwarn okio.**
-dontwarn javax.annotation.**
-dontwarn org.conscrypt.**

# Glide
-keep public class * implements com.bumptech.glide.module.GlideModule
-keep class * extends com.bumptech.glide.module.AppGlideModule {
    <init>(...);
}
-keep public enum com.bumptech.glide.load.ImageHeaderParser$** {
    **[] $VALUES;
    public *;
}

# Jsoup HTML parser
-keeppackagenames org.jsoup.nodes

# Room
-keep class * extends androidx.room.RoomDatabase
-dontwarn androidx.room.paging.**
