# R8 / ProGuard keep rules for KerfCraft (io.appfactory.kerfcraft)
-keepattributes *Annotation*, Signature, InnerClasses, EnclosingMethod
-dontwarn kotlin.annotations.jvm.**

# Application & Activity entry points
-keep class io.appfactory.kerfcraft.KerfCraftApplication { *; }
-keep class io.appfactory.kerfcraft.MainActivity { *; }

# kotlinx.serialization
-keepattributes RuntimeVisibleAnnotations,AnnotationDefault
-dontwarn kotlinx.serialization.**
-keepclassmembers class kotlinx.serialization.json.** {
    *** Companion;
}
-keepclasseswithmembers class kotlinx.serialization.json.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class io.appfactory.kerfcraft.**.**$$serializer { *; }
-keepclassmembers class io.appfactory.kerfcraft.**.** {
    *** Companion;
}
-keepclasseswithmembers class io.appfactory.kerfcraft.**.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-if @kotlinx.serialization.Serializable class **
-keepclassmembers class <1> {
    static <1>$Companion Companion;
}
-keep @kotlinx.serialization.Serializable class io.appfactory.kerfcraft.domain.model.** { *; }

# Room Database, Entities & DAOs
-keep class * extends androidx.room.RoomDatabase { *; }
-keep @androidx.room.Entity class * { *; }
-keep @androidx.room.Dao class * { *; }
-keep class io.appfactory.kerfcraft.data.local.** { *; }

# Jetpack Glance AppWidget & Receivers
-keep class * extends androidx.glance.appwidget.GlanceAppWidget { *; }
-keep class * extends androidx.glance.appwidget.GlanceAppWidgetReceiver { *; }
-keep class io.appfactory.kerfcraft.platform.ActiveCutListWidget { *; }
-keep class io.appfactory.kerfcraft.platform.ActiveCutListWidgetReceiver { *; }

# Domain Engines & Dual-Flavor Platform Implementations
-keep class io.appfactory.kerfcraft.domain.engine.** { *; }
-keep class io.appfactory.kerfcraft.platform.** { *; }

# Coroutines & Play-flavor Firebase Auth / Firestore / AI / Credential Manager
-dontwarn kotlinx.coroutines.debug.**
-dontwarn com.google.firebase.ai.**
-dontwarn com.google.firebase.firestore.**
-dontwarn com.google.android.libraries.identity.googleid.**
-dontwarn androidx.credentials.**
