# Keep the JNI bridge: native code resolves these methods by their exact Java names.
-keep class io.github.codingparsa.orb.engine.NativeBridge { *; }
-keepclasseswithmembernames class * { native <methods>; }

# Compose/AndroidX ship their own consumer rules; keep the app's entry points.
-keep class io.github.codingparsa.orb.OrbApp { *; }
-keep class io.github.codingparsa.orb.MainActivity { *; }
-keep class io.github.codingparsa.orb.ime.OrbImeService { *; }
