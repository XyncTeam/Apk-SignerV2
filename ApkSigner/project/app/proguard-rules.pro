-allowaccessmodification
-overloadaggressively
-flattenpackagehierarchy ''
-renamesourcefileattribute SourceFile
-keepattributes !SourceFile,!LineNumberTable,!LocalVariableTable,!LocalVariableTypeTable
-dontnote
-keep class com.xync.apksigner.MainActivity { public <init>(); }
-keep class com.xync.apksigner.KeystoreImportProvider { *; }
-keep class androidx.core.content.FileProvider { public <init>(); }
-keep class com.xync.apksigner.CheckMarkView {
    public <init>(android.content.Context);
    public <init>(android.content.Context, android.util.AttributeSet);
    public <init>(android.content.Context, android.util.AttributeSet, int);
}
-keep class com.xync.apksigner.dialog.DialogUpdate { public <init>(); }
-keepattributes Signature,*Annotation*,InnerClasses,EnclosingMethod
-assumenosideeffects class android.util.Log {
    public static int v(...);
    public static int d(...);
    public static int i(...);
    public static int w(...);
    public static int e(...);
    public static int wtf(...);
    public static boolean isLoggable(java.lang.String, int);
}
