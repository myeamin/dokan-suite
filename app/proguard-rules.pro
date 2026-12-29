# ProGuard / R8 Optimization and Shrinking Rules for DokanSuite (DokanKhata2)

# Preserve source file names and line number tables in stack traces for readable crash reports in Google Play Console and bug reporting tools
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile

# Preserve class annotations, generic signatures, inner class attributes, and enclosing method metadata required for Room DB reflection, Compose runtime, and Kotlinx Serialization
-keepattributes *Annotation*,Signature,InnerClasses,EnclosingMethod

# Preserve Kotlinx Serialization @SerialName annotated fields, synthetic serializer instances, companion serializer methods, and custom serializer declarations required for JSON parsing
-keepclassmembers class * {
    @kotlinx.serialization.SerialName <fields>;
}
-keepclassmembers class **$serializer {
    *** INSTANCE;
}
-keepclassmembers class **.Companion {
    *** serializer(...);
}
-keepclassmembers class * {
    @kotlinx.serialization.Serializer *** companion;
}

# Preserve class names and field names of all JSON backup data model classes so backup JSON keys remain stable across builds and legacy backup files can be successfully restored
-keep class com.dokansuite.app.data.DokanKhataBackup {
    <fields>;
}
-keep class com.dokansuite.app.data.RecordCounts {
    <fields>;
}
-keep class com.dokansuite.app.data.AppSettingsBackup {
    <fields>;
}
-keep class com.dokansuite.app.data.*Backup {
    <fields>;
}

# Keep RoomDatabase class hierarchy and generated _Impl database/DAO implementation constructors accessed by Room runtime via reflection
-keep class * extends androidx.room.RoomDatabase
-keep class com.dokansuite.app.data.**_Impl {
    <init>(...);
}

# Preserve static values() and valueOf(String) methods on Enum classes to prevent reflection and iteration failures under R8 optimization
-keepclassmembers enum * {
    public static **[] values();
    public static ** valueOf(java.lang.String);
}

# Preserve ViewModel class hierarchy and public constructors for dynamic ViewModelProvider instantiation
-keep class * extends androidx.lifecycle.ViewModel {
    public <init>(...);
}

# Preserve CREATOR static fields on Parcelable implementations to support Android IPC and Parcel serialization
-keepclassmembers class * implements android.os.Parcelable {
    public static final android.os.Parcelable$Creator CREATOR;
}
