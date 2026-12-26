package javax.microedition.midlet;

import javax.microedition.lcdui.Display;

public abstract class MIDlet {
    public abstract void startApp();
    public abstract void pauseApp();
    public abstract void destroyApp(boolean unconditional);

    public final void notifyDestroyed() {
        Display.notifyDestroyed();
    }
}
