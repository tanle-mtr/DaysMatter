# DaysMatter 混淆规则

# 保留行号，便于崩溃排查
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile
-keepattributes *Annotation*,Signature,Exceptions,InnerClasses,EnclosingMethod

# Room
-keep class * extends androidx.room.RoomDatabase { *; }
-keep @androidx.room.Entity class * { *; }
-keep @androidx.room.Dao class * { *; }
-dontwarn androidx.room.paging.**

# Kotlin
-keepclassmembers class **$WhenMappings {
    <fields>;
}
-keep class kotlin.Metadata { *; }
-dontwarn kotlin.**

# Material / AndroidX
-dontwarn com.google.android.material.**
-keep class com.allever.daymatter.data.** { *; }

# Parcelable
-keepnames class * implements android.os.Parcelable {
    public static final ** CREATOR;
}
