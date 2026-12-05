# Keep classes in the models package to ensure Room and Firestore can map them
-keep class lk.kdu.ac.mc.edureachcensus.models.** { *; }

# Keep Firebase library classes from being obfuscated or removed
-keep class com.google.firebase.** { *; }

# Keep Room library classes to prevent database mapping errors
-keep class androidx.room.** { *; }

# Keep WorkManager classes to ensure background sync works correctly
-keep class androidx.work.** { *; }
