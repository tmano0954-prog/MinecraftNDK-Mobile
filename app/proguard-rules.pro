# Keep line numbers for easier crash debugging
-keepattributes SourceFile,LineNumberTable

# Keep Shizuku classes intact so permission/binder calls work in release builds
-keep class rikka.shizuku.** { *; }
-dontwarn rikka.shizuku.**

# Keep your app's main classes
-keep class com.mcndk.mobile.** { *; }
