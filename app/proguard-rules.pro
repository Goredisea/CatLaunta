# CatLaunta release rules (R8 optimize).
# Manifest-bound entry points must keep their names:
-keep class com.catlaunta.ui.MainActivity { *; }
-keep class com.catlaunta.ui.SettingsActivity { *; }
-keep class com.catlaunta.data.CatNotificationListener { *; }
-keep class com.catlaunta.data.CatLockAccessibilityService { *; }
-keep class com.catlaunta.data.PackageChangedReceiver { *; }

# Enum names are persisted (settings DataStore, JSON backups): never rename.
-keepclassmembers enum * {
    public static **[] values();
    public static ** valueOf(java.lang.String);
}

-keepattributes Signature,InnerClasses,*Annotation*
-dontwarn org.xmlpull.**
