package javax.microedition.lcdui;

import android.graphics.Bitmap;

public abstract class Canvas extends Displayable {
    public static final int UP = 1;
    public static final int LEFT = 2;
    public static final int RIGHT = 5;
    public static final int DOWN = 6;
    public static final int FIRE = 8;

    public static final int KEY_NUM0 = 48;
    public static final int KEY_NUM1 = 49;
    public static final int KEY_NUM2 = 50;
    public static final int KEY_NUM3 = 51;
    public static final int KEY_NUM4 = 52;
    public static final int KEY_NUM5 = 53;
    public static final int KEY_NUM6 = 54;
    public static final int KEY_NUM7 = 55;
    public static final int KEY_NUM8 = 56;
    public static final int KEY_NUM9 = 57;
    public static final int KEY_STAR = 42;
    public static final int KEY_POUND = 35;

    public static volatile Canvas activeCanvas;

    private static volatile int screenWidth = 240;
    private static volatile int screenHeight = 320;

    private final Object bufferLock = new Object();
    private Bitmap backBitmap;
    private Graphics backGraphics;
    private Bitmap frontBitmap;
    private int bufW = 0;
    private int bufH = 0;

    protected Canvas() {
        activeCanvas = this;
        ensureBuffers(screenWidth, screenHeight);
    }

    private void ensureBuffers(int w, int h) {
        if (backBitmap != null && bufW == w && bufH == h) return;
        bufW = w;
        bufH = h;
        backBitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        backGraphics = new Graphics(backBitmap);
        frontBitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
    }

    public int getWidth() {
        return screenWidth;
    }

    public int getHeight() {
        return screenHeight;
    }

    public void setFullScreenMode(boolean mode) {
        // Always fullscreen in the Nokia LCD frame.
    }

    public int getGameAction(int keyCode) {
        switch (keyCode) {
            case -1:
            case UP:
                return UP;
            case -2:
            case DOWN:
                return DOWN;
            case -3:
            case LEFT:
                return LEFT;
            case -4:
            case RIGHT:
                return RIGHT;
            case -5:
            case FIRE:
                return FIRE;
            default:
                return 0;
        }
    }

    protected abstract void paint(Graphics g);
    protected void keyPressed(int keyCode) {}
    protected void keyRepeated(int keyCode) {}
    protected void keyReleased(int keyCode) {}
    protected void sizeChanged(int w, int h) {}

    public final void repaint() {
        Bitmap published;
        synchronized (bufferLock) {
            int w = screenWidth;
            int h = screenHeight;
            ensureBuffers(w, h);
            try {
                paint(backGraphics);
            } catch (Throwable t) {
                t.printStackTrace();
            }
            // Swap front/back so UI always reads a complete frame without tearing.
            Bitmap tmp = frontBitmap;
            frontBitmap = backBitmap;
            backBitmap = tmp;
            backGraphics = new Graphics(backBitmap);
            published = frontBitmap;
        }
        Display.notifyFrame(published);
    }

    public final void serviceRepaints() {
        // Repaint executes synchronously into the double buffer.
    }

    public void dispatchKeyPressed(int keyCode) {
        keyPressed(keyCode);
    }

    public void dispatchKeyRepeated(int keyCode) {
        keyRepeated(keyCode);
    }

    public void dispatchKeyReleased(int keyCode) {
        keyReleased(keyCode);
    }

    public static void updateScreenSize(int w, int h) {
        if (w <= 0 || h <= 0) return;
        screenWidth = w;
        screenHeight = h;
        Canvas c = activeCanvas;
        if (c != null) {
            c.sizeChanged(w, h);
            c.repaint();
        }
    }
}
