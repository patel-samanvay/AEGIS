# Preserve stored field names, enum names and Gson generic types across upgrades.
-keepattributes Signature,InnerClasses,EnclosingMethod
-keep class com.aegis.mobileforensics.** { *; }
# Room builds the WorkManager database through a no-argument constructor.
-keep class androidx.work.impl.WorkDatabase_Impl { *; }
-keep class * extends androidx.room.RoomDatabase { public <init>(); }
-keep class * extends androidx.work.ListenableWorker { public <init>(android.content.Context,androidx.work.WorkerParameters); }
