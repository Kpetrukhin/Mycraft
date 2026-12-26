package javax.microedition.lcdui;

import android.graphics.Typeface;

public class Font {
    public static final int STYLE_PLAIN = 0;
    public static final int STYLE_BOLD = 1;
    public static final int STYLE_ITALIC = 2;
    public static final int STYLE_UNDERLINED = 4;

    public static final int SIZE_SMALL = 8;
    public static final int SIZE_MEDIUM = 0;
    public static final int SIZE_LARGE = 16;

    public static final int FACE_SYSTEM = 0;
    public static final int FACE_MONOSPACE = 32;
    public static final int FACE_PROPORTIONAL = 64;

    private static final Font DEFAULT_FONT = new Font(FACE_SYSTEM, STYLE_PLAIN, SIZE_MEDIUM);
    private static final Font SMALL_FONT = new Font(FACE_SYSTEM, STYLE_PLAIN, SIZE_SMALL);
    private static final Font LARGE_FONT = new Font(FACE_SYSTEM, STYLE_BOLD, SIZE_LARGE);

    private final int face;
    private final int style;
    private final int size;
    private final Typeface typeface;
    private final float textSizePx;

    private Font(int face, int style, int size) {
        this.face = face;
        this.style = style;
        this.size = size;
        int tfStyle = Typeface.NORMAL;
        if ((style & STYLE_BOLD) != 0 && (style & STYLE_ITALIC) != 0) tfStyle = Typeface.BOLD_ITALIC;
        else if ((style & STYLE_BOLD) != 0) tfStyle = Typeface.BOLD;
        else if ((style & STYLE_ITALIC) != 0) tfStyle = Typeface.ITALIC;
        Typeface base = (face == FACE_MONOSPACE) ? Typeface.MONOSPACE : Typeface.SANS_SERIF;
        this.typeface = Typeface.create(base, tfStyle);
        if (size == SIZE_SMALL) this.textSizePx = 9.0f;
        else if (size == SIZE_LARGE) this.textSizePx = 13.0f;
        else this.textSizePx = 10.5f;
    }

    public static Font getDefaultFont() {
        return DEFAULT_FONT;
    }

    public static Font getFont(int face, int style, int size) {
        if (face == FACE_SYSTEM && style == STYLE_PLAIN) {
            if (size == SIZE_SMALL) return SMALL_FONT;
            if (size == SIZE_MEDIUM) return DEFAULT_FONT;
        }
        if (face == FACE_SYSTEM && style == STYLE_BOLD && size == SIZE_LARGE) {
            return LARGE_FONT;
        }
        return new Font(face, style, size);
    }

    public int getFace() { return face; }
    public int getStyle() { return style; }
    public int getSize() { return size; }
    public Typeface getTypeface() { return typeface; }
    public float getTextSizePx() { return textSizePx; }

    public int getHeight() {
        return Math.round(textSizePx + 3.0f);
    }
}
