# Keep Room's generated database implementation (loaded reflectively by Room).
-keep class * extends androidx.room.RoomDatabase { <init>(); }
-keep class com.muntaqa.app.data.local.MuntaqaDatabase_Impl { *; }

# Media3 / ExoPlayer ship their own consumer rules. Keep annotations used by them.
-dontwarn androidx.media3.**
