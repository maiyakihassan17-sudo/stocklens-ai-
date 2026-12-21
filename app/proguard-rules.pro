# Add project specific ProGuard rules here.
# You can control the set of applied configuration files using the
# proguardFiles setting in build.gradle.
#
# For more details, see
#   http://developer.android.com/guide/developing/tools/proguard.html

# If your project uses WebView with JS, uncomment the following
# and specify the fully qualified class name to the JavaScript interface
# class:
#-keepclassmembers class fqcn.of.javascript.interface.for.webview {
#   public *;
#}

# Preserve @Keep annotations and Firestore DTO classes for reflection deserialization
-keep @androidx.annotation.Keep class * { *; }
-keepclassmembers class com.example.data.remote.** { *; }
-keepclassmembers class com.example.data.local.*Entity { *; }

# Preserve Room generated database and DAO implementations
-keep class * extends androidx.room.RoomDatabase
-dontwarn androidx.room.paging.**

# Preserve kotlinx.serialization metadata
-keepattributes *Annotation*, InnerClasses
-keepclassmembers class kotlinx.serialization.json.** { *; }
-keepclassmembers class **$$serializer { *; }

# Preserve line numbers for Crashlytics / diagnostics
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile
