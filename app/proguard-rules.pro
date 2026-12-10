# BAGLA PARIVAR — Production R8 / ProGuard Rules

# Preserve Kotlin metadata & annotations for Compose / Firestore reflection
-keepattributes Signature,InnerClasses,EnclosingMethod,RuntimeVisibleAnnotations,RuntimeVisibleParameterAnnotations,SourceFile,LineNumberTable
-keep class kotlin.Metadata { *; }

# Keep all Firestore & domain data models (prevent field renaming during serialization/deserialization)
-keep class com.example.data.** { *; }
-keepclassmembers class com.example.data.** { *; }

# Keep Firebase / Firestore / Auth / Credential Manager reflective classes
-keepattributes *Annotation*
-keep class com.google.firebase.firestore.** { *; }
-keep class com.google.android.libraries.identity.googleid.** { *; }
-keep class androidx.credentials.** { *; }
-dontwarn com.google.android.libraries.identity.googleid.**

# Keep OkHttp / Okio optional platform classes cleanly
-dontwarn okhttp3.**
-dontwarn okio.**
-dontwarn javax.annotation.**
-dontwarn org.conscrypt.**
-dontwarn org.bouncycastle.**
-dontwarn org.openjsse.**
