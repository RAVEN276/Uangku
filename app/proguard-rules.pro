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

# Uncomment this to preserve the line number information for
# debugging stack traces.
#-keepattributes SourceFile,LineNumberTable

# If you keep the line number information, uncomment this to
# hide the original source file name.
# Room, Biometric, and ML Kit already ship official consumer ProGuard rules
# (merged automatically into build/outputs/mapping/release/configuration.txt).

# Keep service entry point referenced by AndroidManifest.xml
-keep class com.example.service.MyNotificationListenerService { <init>(); }

# Suppress optional GMS warnings for offline-first builds
-dontwarn com.google.android.gms.**
