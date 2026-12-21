import android.os.IBinder;
import java.lang.reflect.Method;

/**
 * Run by T8Profile.ensureMediaVolume through app_process, as the app's own uid: it asks AudioService directly,
 * because the TW framework's AudioManager reports a music volume AudioService does not have (21 Dec 2026).
 * Args: callingPackage [music index to set]. Prints "music N/MAX".
 * Rebuild app/src/main/assets/t8vol.dex after any change (JDK 17 + Android SDK, see REPRISE / GUIDE):
 *   javac --release 8 -cp $ANDROID_HOME/platforms/android-34/android.jar -d /tmp/t8vol tools/t8/T8Vol.java
 *   $ANDROID_HOME/build-tools/35.0.0/d8 --min-api 21 --output /tmp/t8vol /tmp/t8vol/T8Vol.class
 *   cp /tmp/t8vol/classes.dex app/src/main/assets/t8vol.dex
 */
public class T8Vol {
    private static final int MUSIC = 3; // AudioManager.STREAM_MUSIC

    public static void main(String[] args) throws Exception {
        IBinder binder = (IBinder) Class.forName("android.os.ServiceManager")
                .getMethod("getService", String.class).invoke(null, "audio");
        Object audio = Class.forName("android.media.IAudioService$Stub")
                .getMethod("asInterface", IBinder.class).invoke(null, binder);
        Class<?> c = audio.getClass();
        Method get = c.getMethod("getStreamVolume", int.class);
        if (args.length > 1) {
            c.getMethod("setStreamVolume", int.class, int.class, int.class, String.class)
                    .invoke(audio, MUSIC, Integer.parseInt(args[1]), 0, args[0]);
        }
        System.out.println("music " + get.invoke(audio, MUSIC) + "/" + c.getMethod("getStreamMaxVolume", int.class).invoke(audio, MUSIC));
    }
}
