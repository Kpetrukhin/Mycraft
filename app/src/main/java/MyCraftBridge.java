import android.content.Context;
import javax.microedition.lcdui.Canvas;
import javax.microedition.lcdui.Display;
import javax.microedition.rms.RecordStore;

public class MyCraftBridge {
    private static MainMidlet midlet;

    public static synchronized void start(Context context, int width, int height) {
        Display.init(context);
        RecordStore.init(context);
        Canvas.updateScreenSize(width, height);
        if (midlet == null) {
            midlet = new MainMidlet();
            midlet.startApp();
        }
    }

    public static synchronized void stop() {
        if (midlet != null) {
            midlet.destroyApp(true);
            midlet = null;
        }
    }

    public static void setScreenSize(int width, int height) {
        Canvas.updateScreenSize(width, height);
    }

    public static void keyPressed(int keyCode) {
        Canvas c = Canvas.activeCanvas;
        if (c != null) c.dispatchKeyPressed(keyCode);
    }

    public static void keyRepeated(int keyCode) {
        Canvas c = Canvas.activeCanvas;
        if (c != null) c.dispatchKeyRepeated(keyCode);
    }

    public static void keyReleased(int keyCode) {
        Canvas c = Canvas.activeCanvas;
        if (c != null) c.dispatchKeyReleased(keyCode);
    }
}
