package javax.microedition.lcdui;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;

public class Graphics {
    public static final int HCENTER = 1;
    public static final int VCENTER = 2;
    public static final int LEFT = 4;
    public static final int RIGHT = 8;
    public static final int TOP = 16;
    public static final int BOTTOM = 32;
    public static final int BASELINE = 64;

    private final Bitmap targetBitmap;
    private final Canvas canvas;
    private final Paint paint;
    private final Paint bitmapPaint;
    private final Paint textPaint;
    private Font currentFont;
    private Bitmap scratchBitmap;
    private int currentColor = 0xFF000000;

    public Graphics(Bitmap targetBitmap) {
        this.targetBitmap = targetBitmap;
        this.canvas = new Canvas(targetBitmap);
        this.paint = new Paint();
        this.paint.setAntiAlias(false);
        this.paint.setDither(false);
        this.paint.setStrokeWidth(1.0f);

        this.bitmapPaint = new Paint();
        this.bitmapPaint.setAntiAlias(false);
        this.bitmapPaint.setFilterBitmap(false);
        this.bitmapPaint.setDither(false);

        this.textPaint = new Paint();
        this.textPaint.setAntiAlias(true);
        this.textPaint.setFilterBitmap(false);

        setFont(Font.getDefaultFont());
        setColor(0xFF000000);
    }

    public void setColor(int rgb) {
        this.currentColor = 0xFF000000 | (rgb & 0x00FFFFFF);
        this.paint.setColor(this.currentColor);
        this.textPaint.setColor(this.currentColor);
    }

    public void setColor(int red, int green, int blue) {
        setColor(((red & 0xFF) << 16) | ((green & 0xFF) << 8) | (blue & 0xFF));
    }

    public int getColor() {
        return currentColor;
    }

    public void setFont(Font font) {
        this.currentFont = font != null ? font : Font.getDefaultFont();
        this.textPaint.setTypeface(this.currentFont.getTypeface());
        this.textPaint.setTextSize(this.currentFont.getTextSizePx());
    }

    public Font getFont() {
        return currentFont;
    }

    private int clipX = 0;
    private int clipY = 0;
    private int clipW = -1;
    private int clipH = -1;
    private int clipSaveCount = -1;

    private void ensureClipInit() {
        if (clipW < 0) {
            clipW = targetBitmap.getWidth();
            clipH = targetBitmap.getHeight();
        }
    }

    public int getClipX() {
        ensureClipInit();
        return clipX;
    }

    public int getClipY() {
        ensureClipInit();
        return clipY;
    }

    public int getClipWidth() {
        ensureClipInit();
        return clipW;
    }

    public int getClipHeight() {
        ensureClipInit();
        return clipH;
    }

    public void setClip(int x, int y, int width, int height) {
        ensureClipInit();
        if (clipSaveCount >= 0) {
            canvas.restoreToCount(clipSaveCount);
            clipSaveCount = -1;
        }
        clipX = x;
        clipY = y;
        clipW = Math.max(0, width);
        clipH = Math.max(0, height);
        int fullW = targetBitmap.getWidth();
        int fullH = targetBitmap.getHeight();
        if (clipX != 0 || clipY != 0 || clipW != fullW || clipH != fullH) {
            clipSaveCount = canvas.save();
            canvas.clipRect(clipX, clipY, clipX + clipW, clipY + clipH);
        }
    }

    public void fillRect(int x, int y, int width, int height) {
        if (width <= 0 || height <= 0) return;
        paint.setStyle(Paint.Style.FILL);
        canvas.drawRect(x, y, x + width, y + height, paint);
    }

    public void drawRect(int x, int y, int width, int height) {
        if (width < 0 || height < 0) return;
        paint.setStyle(Paint.Style.STROKE);
        canvas.drawRect(x + 0.5f, y + 0.5f, x + width + 0.5f, y + height + 0.5f, paint);
    }

    public void drawLine(int x1, int y1, int x2, int y2) {
        paint.setStyle(Paint.Style.STROKE);
        canvas.drawLine(x1 + 0.5f, y1 + 0.5f, x2 + 0.5f, y2 + 0.5f, paint);
    }

    public void drawString(String str, int x, int y, int anchor) {
        if (str == null || str.isEmpty()) return;
        if ((anchor & HCENTER) != 0) textPaint.setTextAlign(Paint.Align.CENTER);
        else if ((anchor & RIGHT) != 0) textPaint.setTextAlign(Paint.Align.RIGHT);
        else textPaint.setTextAlign(Paint.Align.LEFT);

        Paint.FontMetrics fm = textPaint.getFontMetrics();
        float drawY;
        if ((anchor & VCENTER) != 0) {
            drawY = y - (fm.ascent + fm.descent) * 0.5f;
        } else if ((anchor & BOTTOM) != 0) {
            drawY = y - fm.descent;
        } else if ((anchor & BASELINE) != 0) {
            drawY = y;
        } else {
            drawY = y - fm.ascent;
        }
        canvas.drawText(str, x, drawY, textPaint);
    }

    public void drawImage(Image img, int x, int y, int anchor) {
        if (img == null) return;
        Bitmap bmp = img.getBitmap();
        int w = bmp.getWidth();
        int h = bmp.getHeight();
        int dx = x;
        int dy = y;
        if ((anchor & HCENTER) != 0) dx -= w / 2;
        else if ((anchor & RIGHT) != 0) dx -= w;
        if ((anchor & VCENTER) != 0) dy -= h / 2;
        else if ((anchor & BOTTOM) != 0) dy -= h;
        canvas.drawBitmap(bmp, dx, dy, bitmapPaint);
    }

    public void drawRGB(int[] rgbData, int offset, int scanlength, int x, int y, int width, int height, boolean processAlpha) {
        if (rgbData == null || width <= 0 || height <= 0) return;
        int tw = targetBitmap.getWidth();
        int th = targetBitmap.getHeight();
        if (!processAlpha && offset == 0 && scanlength == width && x == 0 && y == 0 && width == tw && height == th) {
            targetBitmap.setPixels(rgbData, 0, scanlength, 0, 0, width, height);
            return;
        }
        if (scratchBitmap == null || scratchBitmap.getWidth() != width || scratchBitmap.getHeight() != height) {
            if (scratchBitmap != null) scratchBitmap.recycle();
            scratchBitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888);
        }
        scratchBitmap.setPixels(rgbData, offset, scanlength, 0, 0, width, height);
        canvas.drawBitmap(scratchBitmap, x, y, bitmapPaint);
    }
}
