# R8 / ProGuard surgical keep rules for KerfCraft (io.appfactory.kerfcraft)
# Keep only attributes required by runtime reflection/serialization (avoid wildcard *Annotation*).
-keepattributes Signature,InnerClasses,EnclosingMethod,RuntimeVisibleAnnotations,AnnotationDefault

-dontwarn kotlin.annotations.jvm.**
-dontwarn kotlinx.coroutines.debug.**
-dontwarn kotlinx.serialization.**

# kotlinx.serialization models serialized at runtime (CutModels & backup payloads)
-keep,includedescriptorclasses class io.appfactory.kerfcraft.domain.model.**$$serializer { *; }
-keepclassmembers class io.appfactory.kerfcraft.domain.model.** {
    *** Companion;
}

# Room Database: keep subclass names + no-arg constructor for Room.getGeneratedImplementation Class.forName(*_Impl)
-keep class * extends androidx.room.RoomDatabase {
    <init>();
}

# Glance AppWidget & Receiver (keep <init> only)
-keep class * extends androidx.glance.appwidget.GlanceAppWidgetReceiver {
    <init>();
}
-keep class io.appfactory.kerfcraft.platform.ActiveCutListWidgetReceiver {
    <init>();
}

# Firebase / Play Billing / Guava R8 guards
-dontwarn com.google.firebase.**
-dontwarn com.google.android.gms.**
-dontwarn com.android.billingclient.**
-dontwarn com.google.errorprone.annotations.**
-dontwarn javax.annotation.**
-dontwarn org.codehaus.mojo.animal_sniffer.**
-dontwarn javax.lang.model.**
-dontwarn com.google.auto.value.**
-dontwarn autovalue.shaded.**
