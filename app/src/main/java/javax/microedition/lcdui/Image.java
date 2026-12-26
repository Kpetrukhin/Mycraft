package javax.microedition.lcdui;

import android.content.res.AssetManager;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import java.io.IOException;
import java.io.InputStream;

public class Image {
    private final Bitmap bitmap;

    private Image(Bitmap bitmap) {
        this.bitmap = bitmap;
    }

    public Bitmap getBitmap() {
        return bitmap;
    }

    public int getWidth() {
        return bitmap.getWidth();
    }

    public int getHeight() {
        return bitmap.getHeight();
    }

    public static Image createImage(String name) throws IOException {
        AssetManager assets = Display.getAssets();
        if (assets == null) {
            throw new IOException("Display assets not initialized");
        }
        String clean = name != null && name.startsWith("/") ? name.substring(1) : name;
        try (InputStream is = assets.open(clean)) {
            BitmapFactory.Options opts = new BitmapFactory.Options();
            opts.inScaled = false;
            opts.inPreferredConfig = Bitmap.Config.ARGB_8888;
            Bitmap decoded = BitmapFactory.decodeStream(is, null, opts);
            if (decoded == null) {
                throw new IOException("Failed to decode image: " + name);
            }
            if (decoded.getConfig() != Bitmap.Config.ARGB_8888) {
                Bitmap copy = decoded.copy(Bitmap.Config.ARGB_8888, false);
                decoded.recycle();
                decoded = copy;
            }
            return new Image(decoded);
        }
    }

    public static Image createRGBImage(int[] rgb, int width, int height, boolean processAlpha) {
        int[] buf;
        if (processAlpha) {
            buf = rgb;
        } else {
            int len = width * height;
            buf = new int[len];
            for (int i = 0; i < len; i++) {
                buf[i] = rgb[i] | 0xFF000000;
            }
        }
        Bitmap bmp = Bitmap.createBitmap(buf, width, height, Bitmap.Config.ARGB_8888);
        return new Image(bmp);
    }

    public void getRGB(int[] rgbData, int offset, int scanlength, int x, int y, int width, int height) {
        int bw = bitmap.getWidth();
        int bh = bitmap.getHeight();
        int sx = Math.max(0, x);
        int sy = Math.max(0, y);
        int ex = Math.min(bw, x + width);
        int ey = Math.min(bh, y + height);
        if (sx >= ex || sy >= ey) return;
        int rw = ex - sx;
        int rh = ey - sy;
        int off = offset + (sy - y) * scanlength + (sx - x);
        bitmap.getPixels(rgbData, off, scanlength, sx, sy, rw, rh);
    }
}
