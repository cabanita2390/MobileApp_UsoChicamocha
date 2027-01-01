# Reglas de R8 para el release (minify activado).
#
# Código propio: no se quita ni se renombra. Los DTO viajan con Gson y Moshi por reflexión,
# Room guarda JSON de clases propias (presiones de llantas, elementos marcados, medidas…) y
# varios enums se leen por nombre; renombrar cualquiera de ellos rompe la app sin error de
# compilación. R8 sigue reduciendo y ofuscando las librerías.
-keep class com.example.testusoandroidstudio_1_usochicamocha.** { *; }
-keepattributes Signature, InnerClasses, EnclosingMethod, *Annotation*, Exceptions

# Retrofit 2.9 con funciones suspend en modo completo de R8 (versiones nuevas ya lo traen).
-keep,allowobfuscation,allowshrinking interface retrofit2.Call
-keep,allowobfuscation,allowshrinking class retrofit2.Response
-keep,allowobfuscation,allowshrinking class kotlin.coroutines.Continuation

# Gson: TypeToken con genéricos (List<…>) necesita su firma.
-keep,allowobfuscation,allowshrinking class com.google.gson.reflect.TypeToken
-keep,allowobfuscation,allowshrinking class * extends com.google.gson.reflect.TypeToken

# Moshi (KotlinJsonAdapterFactory) lee los metadatos de Kotlin.
-keep class kotlin.Metadata { *; }

# Trazas de error legibles en los reportes de fallos.
-keepattributes SourceFile, LineNumberTable
-renamesourcefileattribute SourceFile
