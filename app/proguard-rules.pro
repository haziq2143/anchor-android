# Keep Room, Kotlinx Serialization, DataStore, Glance, and WorkManager classes
-keepattributes *Annotation*, InnerClasses, Signature, EnclosingMethod
-dontnote kotlinx.serialization.AnnotationsKt
-keepclassmembers class kotlinx.serialization.json.** { *** Companion; }
-keepclasseswithmembers class kotlinx.serialization.json.** { kotlinx.serialization.KSerializer serializer(...); }
-keep,includedescriptorclasses class com.anchor.app.data.local.**$$serializer { *; }
-keepclassmembers class com.anchor.app.data.local.** { *** Companion; }
-keep class com.anchor.app.data.local.** { *; }

# Keep AccessibilityService, Services, Receivers, Workers, Widgets
-keep class com.anchor.app.service.** { *; }
-keep class com.anchor.app.widget.** { *; }
-keep class * extends androidx.work.ListenableWorker { *; }
-keep class * extends androidx.room.RoomDatabase { *; }

# Glance / Biometric / Coil safe rules
-dontwarn androidx.glance.**
-dontwarn coil.**
-dontwarn okhttp3.**
-dontwarn okio.**
