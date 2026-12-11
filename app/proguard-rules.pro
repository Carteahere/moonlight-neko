-dontobfuscate

-keep class com.limelight.binding.input.evdev.* {*;}

-keepclassmembers class * extends android.view.SurfaceView {
    protected void onSetSurfacePositionAndScale(android.view.SurfaceControl$Transaction, android.view.SurfaceControl, int, int, float, float);
}

-keep class com.limelight.nvstream.jni.* {*;}

-keep class sun.misc.Unsafe {*;}
-dontwarn java.nio.file.*
-dontwarn org.codehaus.mojo.animal_sniffer.IgnoreJRERequirement
-dontwarn okio.**

-keep class org.bouncycastle.jcajce.provider.asymmetric.* {*;}
-keep class org.bouncycastle.jcajce.provider.asymmetric.util.* {*;}
-keep class org.bouncycastle.jcajce.provider.asymmetric.rsa.* {*;}
-keep class org.bouncycastle.jcajce.provider.digest.** {*;}
-keep class org.bouncycastle.jcajce.provider.symmetric.** {*;}
-keep class org.bouncycastle.jcajce.spec.* {*;}
-keep class org.bouncycastle.jce.** {*;}
-dontwarn javax.naming.**

-dontwarn javax.jmdns.impl.DNSCache
-dontwarn org.slf4j.**
