# Created by reflection, which R8 can't see: WorkManager's Room database and input mergers (via Glance) and ML Kit's components (via the QR code scanner).
-keep class * extends androidx.room.RoomDatabase { <init>(); }
-keep class * extends androidx.work.InputMerger { <init>(); }
-keep class * implements com.google.firebase.components.ComponentRegistrar { <init>(); }
