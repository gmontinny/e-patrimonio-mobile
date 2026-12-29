# ==============================================================================
# e-Patrimônio MT — Regras ProGuard / R8 (Release Hardening)
# ==============================================================================

# --- kotlinx.serialization (Entidades locais e DTOs API v1) ---
-keepattributes *Annotation*, InnerClasses, Signature, EnclosingMethod
-dontnote kotlinx.serialization.AnnotationsKt
-keepclassmembers class kotlinx.serialization.json.** {
    *** Companion;
}
-keepclasseswithmembers class kotlinx.serialization.json.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class br.gov.mt.saude.cuiaba.e_patrimonio.data.model.**$$serializer { *; }
-keepclassmembers class br.gov.mt.saude.cuiaba.e_patrimonio.data.model.** {
    *** Companion;
}
-keepclasseswithmembers class br.gov.mt.saude.cuiaba.e_patrimonio.data.model.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class br.gov.mt.saude.cuiaba.e_patrimonio.data.remote.**$$serializer { *; }
-keepclassmembers class br.gov.mt.saude.cuiaba.e_patrimonio.data.remote.** {
    *** Companion;
}
-keepclasseswithmembers class br.gov.mt.saude.cuiaba.e_patrimonio.data.remote.** {
    kotlinx.serialization.KSerializer serializer(...);
}

# --- Ktor & OkHttp ---
-dontwarn io.ktor.**
-dontwarn okhttp3.**
-dontwarn okio.**
-dontwarn org.slf4j.**

# --- SQLDelight ---
-keep class br.gov.mt.saude.cuiaba.e_patrimonio.db.** { *; }

# --- MapLibre Native SDK (consumer rules embutidas no AAR) ---
-dontwarn org.maplibre.**

# --- ML Kit & CameraX (consumer rules embutidas nos AARs) ---
-dontwarn com.google.mlkit.**

# --- AndroidX Security Crypto / Tink ---
-dontwarn com.google.crypto.tink.**
