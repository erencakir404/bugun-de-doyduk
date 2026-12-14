# ProGuard / R8 güvenlik ve kod koruma kuralları – Bugün de Doyduk
-keepattributes Signature, *Annotation*

# Tersine mühendislik (JADX vb.) zorlaştırma: dahili paket isimlerini düzleştir ve kaynak dosya adlarını gizle
-repackageclasses 'o'
-allowaccessmodification
-optimizationpasses 5
-renamesourcefileattribute SourceFile

# Yayın (Release) paketinde ayrıntılı debug/verbose/info/warning loglarını temizle
-assumenosideeffects class android.util.Log {
    public static int v(...);
    public static int d(...);
    public static int i(...);
    public static int w(...);
}

# Firestore veri modelleri ve @Keep ile işaretlenen sınıflar korunur
-keep @androidx.annotation.Keep class * { *; }
-keep class com.erencakir.bugundedoyduk.data.remote.** { *; }
-keep class com.erencakir.bugundedoyduk.data.model.** { *; }

# kotlinx.serialization (JSON dönüşümleri için)
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.AnnotationsKt
-keepclassmembers class kotlinx.serialization.json.** {
    *** Companion;
}
-keepclasseswithmembers class kotlinx.serialization.json.** {
    kotlinx.serialization.KSerializer serializer(...);
}
