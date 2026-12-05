# ProGuard / R8 kuralları – Bugün de Doyduk
-keepattributes Signature, *Annotation*

# Firestore veri modelleri ve @Keep ile işaretlenen sınıflar korunur
-keep @androidx.annotation.Keep class * { *; }
-keep class com.erencakir.bugundedoyduk.data.remote.** { *; }
-keep class com.erencakir.bugundedoyduk.data.model.** { *; }

# kotlinx.serialization (ileride/JSON dönüşümleri için)
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.AnnotationsKt
-keepclassmembers class kotlinx.serialization.json.** {
    *** Companion;
}
-keepclasseswithmembers class kotlinx.serialization.json.** {
    kotlinx.serialization.KSerializer serializer(...);
}
