# ProGuard / R8 güvenlik ve kod koruma kuralları – Bugün de Doyduk (Red-Team Hardened v0.18.0)
-keepattributes Signature, *Annotation*, InnerClasses

# Tersine mühendislik (JADX / AI Decompiler) zorlaştırma: tüm dahili paketleri düzleştir ve kaynak dosya adlarını gizle
-repackageclasses 'o'
-allowaccessmodification
-optimizationpasses 5
-renamesourcefileattribute SourceFile

# Yayın (Release) paketinde tüm android.util.Log çağrılarını (e ve wtf dahil) sıfır iz kalacak şekilde sil
-assumenosideeffects class android.util.Log {
    public static int v(...);
    public static int d(...);
    public static int i(...);
    public static int w(...);
    public static int e(...);
    public static int wtf(...);
}

# Yalnızca açıkça @Keep ile işaretlenen sınıfları (Firestore yansıma DTO'ları + telif mührü) koru;
# diğer tüm domain/data/security sınıflarının adlarını karart (obfuscate)
-keep @androidx.annotation.Keep class * { *; }

# Enum sabit adlarını (Room / Firestore / SharedPreferences string eşleşmesi için) koru ama Enum SINIF adlarını karart!
-keepclassmembers,allowobfuscation enum com.erencakir.bugundedoyduk.** {
    <fields>;
    public static **[] values();
    public static ** valueOf(java.lang.String);
}

# kotlinx.serialization (derleme zamanı üretilen $$serializer sınıfları — sınıf adları karartılabilir)
-dontnote kotlinx.serialization.AnnotationsKt
-keepclassmembers class kotlinx.serialization.json.** {
    *** Companion;
}
-keepclasseswithmembers class kotlinx.serialization.json.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keepattributes RuntimeVisibleAnnotations, AnnotationDefault
-keepclassmembers class * {
    @kotlinx.serialization.Serializable *;
}
-keepclassmembers,allowobfuscation class * {
    static *** Companion;
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,allowobfuscation @interface kotlinx.serialization.Serializable
