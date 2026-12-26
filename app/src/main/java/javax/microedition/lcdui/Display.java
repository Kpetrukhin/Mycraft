package javax.microedition.lcdui;

import android.content.Context;
import android.content.res.AssetManager;
import android.graphics.Bitmap;
import javax.microedition.midlet.MIDlet;

public class Display {
    public interface HostListener {
        void onFrame(Bitmap frame, long frameId);
        void onShowTextBox(TextBox box);
        void onHideTextBox();
        void onDestroyed();
    }

    private static final Display INSTANCE = new Display();
    private static volatile AssetManager assetManager;
    private static volatile HostListener hostListener;
    private static volatile Displayable current;
    private static long frameCounter = 0L;

    public static void init(Context context) {
        assetManager = context.getApplicationContext().getAssets();
    }

    public static AssetManager getAssets() {
        return assetManager;
    }

    public static void setHostListener(HostListener listener) {
        hostListener = listener;
    }

    public static Display getDisplay(MIDlet midlet) {
        return INSTANCE;
    }

    public void setCurrent(Displayable next) {
        current = next;
        HostListener listener = hostListener;
        if (listener == null) return;
        if (next instanceof TextBox) {
            listener.onShowTextBox((TextBox) next);
        } else {
            listener.onHideTextBox();
            if (next instanceof Canvas) {
                Canvas.activeCanvas = (Canvas) next;
            }
        }
    }

    public Displayable getCurrent() {
        return current;
    }

    public static void notifyFrame(Bitmap bmp) {
        HostListener listener = hostListener;
        if (listener != null && bmp != null) {
            long id;
            synchronized (INSTANCE) {
                id = ++frameCounter;
            }
            listener.onFrame(bmp, id);
        }
    }

    public static void notifyDestroyed() {
        HostListener listener = hostListener;
        if (listener != null) {
            listener.onDestroyed();
        }
    }
}
