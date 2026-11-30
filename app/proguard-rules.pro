# Keep enum names and service entrypoints intact under R8 minification
-keepclassmembers enum app.voxa.prototype.** {
    public static **[] values();
    public static ** valueOf(java.lang.String);
}
-keep public class app.voxa.prototype.MainActivity
-keep public class app.voxa.prototype.OverlayService
-keep public class app.voxa.prototype.VoxaControlService
-keep public class app.voxa.prototype.VoxaWakeService
