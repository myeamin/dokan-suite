# Normalize source file names in obfuscated stack traces for crash reporting tools
-renamesourcefileattribute SourceFile

# Preserve class and field names for JSON backup data models to ensure restore compatibility across builds
-keep class com.dokansuite.app.data.RecordCounts {
    <fields>;
}
-keep class com.dokansuite.app.data.*Backup {
    <fields>;
}
