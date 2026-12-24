-keepattributes *Annotation*, InnerClasses, Signature, Exceptions
-keep class uz.mahalla.beast.core.network.dto.** { *; }
-keepclassmembers class kotlinx.serialization.json.** {
    *** Companion;
}
-keepclasseswithmembers class kotlinx.serialization.json.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class uz.mahalla.beast.**$$serializer { *; }
-keepclassmembers class uz.mahalla.beast.** {
    *** Companion;
}
-keepclasseswithmembers class uz.mahalla.beast.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-dontwarn io.ktor.**
-dontwarn org.slf4j.**
-dontwarn com.google.firebase.**
