# The system keyring loads backends and native bindings through reflection.
-keepattributes Signature
-keep class com.github.javakeyring.internal.** { *; }
-keep class com.sun.jna.** { *; }
-keep class pt.davidafsilva.apple.** { *; }
-keep class de.swiesend.** { *; }
-keep class org.freedesktop.dbus.** { *; }
-keep interface org.freedesktop.dbus.** { *; }
