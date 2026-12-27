# Keep kotlinx.serialization models & companion serializers under R8 fullMode
-keepattributes *Annotation*,Signature,InnerClasses,EnclosingMethod
-keepclassmembers class * {
    @kotlinx.serialization.Serializable <fields>;
}
-if @kotlinx.serialization.Serializable class **
-keepclassmembers class <1> {
    static <1>$Companion Companion;
}
-if @kotlinx.serialization.Serializable class **
-keepclassmembers class <1>$Companion {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class com.northfield.slabyard.domain.model.** { *; }
-keep,includedescriptorclasses class com.northfield.slabyard.data.export.** { *; }
-keep,includedescriptorclasses class com.northfield.slabyard.data.ai.** { *; }
-keepclassmembers class com.northfield.slabyard.**$$serializer { *; }

# Keep Room entities & generated database implementations
-keep class * extends androidx.room.RoomDatabase {
    <init>();
}
-keep @androidx.room.Entity class * { *; }
-dontwarn androidx.room.paging.**

# Keep Google Play Billing v8 AIDL/API classes
-keep class com.android.billingclient.api.** { *; }

# Keep Credential Manager & Google ID reflection-loaded providers
-keep class androidx.credentials.** { *; }
-keep class com.google.android.libraries.identity.googleid.** { *; }

# Keep Glance widget receiver
-keep class com.northfield.slabyard.widget.** { *; }

# Keep Firebase AI & Firestore models
-keep class com.google.firebase.ai.** { *; }
-keepclassmembers class com.google.firebase.ai.** { *; }
