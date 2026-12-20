# Obfuscate package hierarchy & strip debug logs in Release builds
-repackageclasses 'o'
-allowaccessmodification

-assumenosideeffects class android.util.Log {
    public static boolean isLoggable(java.lang.String, int);
    public static int v(...);
    public static int i(...);
    public static int w(...);
    public static int d(...);
    public static int e(...);
}

# Keep XML-inflated custom Views
-keep class com.example.expensetracker.CurvedBottomNavView { <init>(...); }
-keep class com.example.expensetracker.DonutChartView { <init>(...); }
-keep class com.example.expensetracker.SplashLogoView { <init>(...); }
-keep class com.example.expensetracker.CircleCropView { <init>(...); }
-keep class com.example.expensetracker.ScanOverlayView { <init>(...); }
-keep class com.example.expensetracker.VoiceWaveView { <init>(...); }

# Keep Manifest-registered Service & Receiver
-keep class com.example.expensetracker.MfsNotificationListenerService { *; }
-keep class com.example.expensetracker.ReminderReceiver { *; }

# Keep model enums/classes used with serialization or reflection
-keep class com.example.expensetracker.Transaction { *; }
-keep class com.example.expensetracker.Category { *; }
