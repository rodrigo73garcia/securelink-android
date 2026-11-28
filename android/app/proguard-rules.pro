# ProGuard rules for SecureLink (release)

# App inteiro do pacote — app pequeno, manter tudo evita quebrar reflection/serialização
-keep class com.securelink.** { *; }

# WorkManager: workers são instanciados por reflection
-keep class androidx.work.** { *; }
-keep class * extends androidx.work.Worker
-keep class * extends androidx.work.CoroutineWorker

# Gson (parse do resultado FFI do motor nativo)
-keep class com.google.gson.** { *; }
-keepattributes Signature
-keepattributes *Annotation*

# Kotlin coroutines
-keep class kotlinx.coroutines.** { *; }
-keepnames class kotlinx.coroutines.internal.** { *; }

# DataStore preferences
-keep class androidx.datastore.** { *; }

# Serializable passado entre activities via Intent extras
-keep class com.securelink.ui.SerializableAnalysisResult { *; }

# Evita avisos de libs opcionais não presentes
-dontwarn org.conscrypt.**
-dontwarn org.bouncycastle.**
-dontwarn org.openjsse.**
