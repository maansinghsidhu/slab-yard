# Keep kotlinx.serialization models & companion serializers under R8 fullMode
-keepattributes *Annotation*,Signature,InnerClasses,EnclosingMethod
-keepclassmembers class * {
    @kotlinx.serialization.Serializable <fields>;
}
-keep,includedescriptorclasses class com.northfield.slabyard.domain.model.** { *; }
-keep,includedescriptorclasses class com.northfield.slabyard.data.export.** { *; }
-keep,includedescriptorclasses class com.northfield.slabyard.data.ai.** { *; }
-keepclassmembers class com.northfield.slabyard.**$$serializer { *; }

# Keep Room entities & generated implementations
-keep class * extends androidx.room.RoomDatabase
-keep @androidx.room.Entity class *
-dontwarn androidx.room.paging.**

# Keep Google Play Billing v8 AIDL/API classes
-keep class com.android.billingclient.api.** { *; }

# Keep Glance widget receiver
-keep class com.northfield.slabyard.widget.** { *; }

# Keep Firebase AI & Firestore models
-keepclassmembers class com.google.firebase.ai.** { *; }
