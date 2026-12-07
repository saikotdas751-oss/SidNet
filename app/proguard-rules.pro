# SidNet release rules (R8). Most libraries ship their own consumer rules.
-keepattributes *Annotation*,Signature,InnerClasses,EnclosingMethod
-dontwarn org.bouncycastle.**
-dontwarn org.conscrypt.**
-dontwarn org.openjsse.**
-dontwarn okhttp3.internal.platform.**
