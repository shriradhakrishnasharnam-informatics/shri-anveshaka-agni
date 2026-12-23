# ProGuard / R8 rules for Shri Anveshaka Agni (Mozilla GeckoView)
-keep class org.mozilla.gecko.** { *; }
-keep class org.mozilla.geckoview.** { *; }
-keepattributes *Annotation*,Signature,InnerClasses,EnclosingMethod
-keep class in.shriradhakrishnasharnam.anveshaka.agni.devtools.** { *; }
-dontwarn org.mozilla.gecko.**
-dontwarn org.mozilla.geckoview.**
