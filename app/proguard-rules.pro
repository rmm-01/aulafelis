# ──── DTOs de red (kotlinx.serialization) ────
# Hace falta aunque kotlinx no use reflexión para *leer los campos*: el punto de entrada sí es
# reflexivo. Ktor resuelve el serializador desde el `TypeInfo` de `body<T>()` en runtime, no con
# una llamada estática a `T.serializer()`, así que R8 no ve ninguna arista hacia los DTOs.
#
# Medido: al quitar esta regla R8 borró 27 `$$serializer`, entre ellos `EstudianteDiaDto` y
# `ConsultaAsistenciaResponse`, que la app usa a diario. Habría fallado **solo en release**.
-keep class com.aulafelis.app.data.network.dto.** { *; }
-keep class com.aulafelis.app.data.network.extensions.** { *; }

# ──── Genéricos y anotaciones ────
# Signature es imprescindible para kotlinx.serialization: sin ella `ApiResponse<T>` pierde su
# genérico y la deserialización falla, otra vez solo en release.
-keepattributes Signature
-keepattributes Exceptions
-keepattributes *Annotation*
-keep,allowobfuscation,allowshrinking class kotlin.coroutines.Continuation

# ──── OkHttp ────
-dontwarn okhttp3.internal.platform.**
-dontwarn org.conscrypt.**
-dontwarn org.bouncycastle.**
-dontwarn org.openjsse.**

# ──── Stack traces legibles en reportes de errores ────
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile
