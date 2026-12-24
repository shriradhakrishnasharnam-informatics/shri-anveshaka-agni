# ProGuard / R8 rules for Shri Anveshaka Agni (Mozilla GeckoView)
-keep class org.mozilla.** { *; }
-dontwarn org.mozilla.**

-keepattributes *Annotation*,Signature,InnerClasses,EnclosingMethod,Exceptions,SourceFile,LineNumberTable

# Keep JNI native methods
-keepclasseswithmembernames,includedescriptorclasses class * {
    native <methods>;
}

# Keep app runtime, bridge, theme, crash, media, vpn, updater, and data model classes
-keep class in.shriradhakrishnasharnam.anveshaka.agni.ShriAnveshakaAgniApp { *; }
-keep class in.shriradhakrishnasharnam.anveshaka.agni.MainActivity { *; }
-keep class in.shriradhakrishnasharnam.anveshaka.agni.data.** { *; }
-keep class in.shriradhakrishnasharnam.anveshaka.agni.devtools.** { *; }
-keep class in.shriradhakrishnasharnam.anveshaka.agni.extensions.** { *; }
-keep class in.shriradhakrishnasharnam.anveshaka.agni.themes.** { *; }
-keep class in.shriradhakrishnasharnam.anveshaka.agni.crash.** { *; }
-keep class in.shriradhakrishnasharnam.anveshaka.agni.media.** { *; }
-keep class in.shriradhakrishnasharnam.anveshaka.agni.vpn.** { *; }
-keep class in.shriradhakrishnasharnam.anveshaka.agni.updater.** { *; }

# Keep org.json and coroutines
-keep class org.json.** { *; }
-dontwarn org.json.**
-keepclassmembers class kotlinx.coroutines.** { *; }
-dontwarn kotlinx.coroutines.**
