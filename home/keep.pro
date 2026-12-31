# The platform calls these by name, and its class is not there when the app is made smaller.
-keep class * extends android.window.ITaskSnapshotListener$Stub { public void onTaskSnapshot*(...); }
