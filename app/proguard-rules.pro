# Attire v1.0.0 R8 / ProGuard rules

# kotlinx.serialization
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.AnnotationsKt
-keepclassmembers class kotlinx.serialization.json.** { *** Companion; }
-keepclasseswithmembers class kotlinx.serialization.json.** { kotlinx.serialization.KSerializer serializer(...); }
-keep,includedescriptorclasses class com.attire.wardrobe.**$$serializer { *; }
-keepclassmembers class com.attire.wardrobe.** { *** Companion; }
-keepclasseswithmembers class com.attire.wardrobe.** { kotlinx.serialization.KSerializer serializer(...); }

# Room database & entities
-keep class * extends androidx.room.RoomDatabase
-keep @androidx.room.Entity class *
-dontwarn androidx.room.paging.**

# WorkManager & BroadcastReceivers (widgets, notification actions)
-keep class * extends androidx.work.CoroutineWorker
-keep class * extends android.appwidget.AppWidgetProvider
-keep class * extends android.content.BroadcastReceiver
