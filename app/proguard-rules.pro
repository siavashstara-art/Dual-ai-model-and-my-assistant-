# AFRINA AI MUSE - Release R8 & ProGuard Rules

# Preserve source file and line numbers for readable production stack traces
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile

# Kotlin & Coroutines
-keepclassmembers class kotlinx.coroutines.** {
    volatile <fields>;
}
-dontwarn kotlinx.coroutines.flow.**

# Moshi & Codegen Adapters
-keepclassmembers class * {
    @com.squareup.moshi.FromJson <methods>;
    @com.squareup.moshi.ToJson <methods>;
}
-keep @com.squareup.moshi.JsonClass class * { *; }
-keep class com.afrina.aimuse.network.** { *; }
-keep class com.afrina.aimuse.model.** { *; }

# Retrofit & OkHttp
-keepattributes Signature,InnerClasses,EnclosingMethod
-keepattributes RuntimeVisibleAnnotations,RuntimeVisibleParameterAnnotations
-keepclassmembers,allowshrinking,allowobfuscation interface * {
    @retrofit2.http.* <methods>;
}
-dontwarn org.codehaus.mojo.animal_snuff.IgnoreJRERequirement
-dontwarn javax.annotation.**
-dontwarn okhttp3.internal.platform.**
-dontwarn org.conscrypt.**
-dontwarn org.bouncycastle.**
-dontwarn org.openjsse.**

# Room Database Entities, DAOs & Migrations
-keep class * extends androidx.room.RoomDatabase
-keep class com.afrina.aimuse.data.database.** { *; }
-dontwarn androidx.room.paging.**

# Firebase AI Logic & App Check
-keepattributes *Annotation*
-keep class com.google.firebase.ai.** { *; }
-keep class com.google.firebase.appcheck.** { *; }
-dontwarn com.google.errorprone.annotations.**
-dontwarn javax.lang.model.element.Modifier

# AndroidX DataStore & CameraX
-keep class androidx.datastore.preferences.** { *; }
-keep class androidx.camera.** { *; }
