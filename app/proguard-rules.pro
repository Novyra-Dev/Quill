# Quill release rules. Room, WorkManager and AndroidX ship their own consumer rules.
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile
-keepattributes Signature,InnerClasses,EnclosingMethod,*Annotation*
# WorkManager creates workers by class name.
-keep class dev.quill.app.DailyWorker { <init>(...); }
