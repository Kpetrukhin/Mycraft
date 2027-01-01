import javax.microedition.lcdui.*;
import java.util.Vector;

public class Renderer3D {
    public static final int MAX_BLOCK_ID = 73;
    public static final int ITEM_START = 101;
    public static final int ITEM_COUNT = 91;
    private static final float INV_Z_SCALE = 16777216f;
    private static final float UV_SCALE = 1048576f;
    public static boolean interlace = false;
    private boolean frameIl;
    private int ilParity = 0;
    private boolean lastFrameIl = false;
    private boolean ilNeedFullClear = true;
    private byte[] lastBlocksRef = null;
    private static final int ALPHA_MASK = 0xFF000000;

    private int[] nearGreedyStamp;
    private int[] lodGreedyStamp;
    private int greedyStampCur = 0;
    private int[] visMark;
    private int visStamp = 1;
    private boolean visDirty = true;
    private int lastFfSx = -9999, lastFfSy = -9999, lastFfSz = -9999;
    private int lastFfX0 = -1, lastFfY0 = -1, lastFfZ0 = -1;
    private int lastFfX1 = -1, lastFfY1 = -1, lastFfZ1 = -1;
    private int[] ffQueue;
    private float spinAngle = 0f;
    private Vector currentSpawners = null;

    // Frame-invariant camera state (avoids passing 8 floats through ~90 draw calls)
    private float camX, camY, camZ, camSinY, camCosY, camSinP, camCosP, camFov;

    public int[][][] texRGB = new int[MAX_BLOCK_ID + 1][4][64];
    public int[] furnaceLitFront = new int[64];
    public int[][][] itemTexRGB = new int[ITEM_COUNT][1][64];
    public int[][][] mobTexRGB = new int[10][4][64];

    public int[][] lodBaseRGB = new int[MAX_BLOCK_ID + 1][6];
    public int[][] lodLitRGB = new int[MAX_BLOCK_ID + 1][6];

    public Image[] blockIcons = new Image[MAX_BLOCK_ID + 1];
    public Image[] itemIcons = new Image[ITEM_COUNT];
    public Image playerSprite = null;
    public Image menuBgTile = null;

    private int lastLightBucket = -1;
    private boolean lastInNether = false;
    private boolean lastInEnd = false;
    private float cachedDayLight = 1.0f;
    private int cachedSkyColor = 0xFF87CEEB;

    private int[] smallBuf;
    private int[] fullBuf;
    private int[] screenBuf;
    private int[] invZBuf;
    private int[] hIcKey = new int[5];
    private Image[] hIcImg = new Image[5];
    private int hIcPtr = 0;
    private int sw, sh;

    private float[] cx = new float[8], cy = new float[8], cz = new float[8];
    private float[] cu = new float[8], cv = new float[8];
    private float[] nx = new float[8], ny = new float[8], nz = new float[8];
    private float[] nu = new float[8], nv = new float[8];

    private float[] qwx = new float[4], qwy = new float[4], qwz = new float[4];
    private float[] qsX = new float[8], qsY = new float[8];
    private int[] qIz = new int[8], qUz = new int[8], qVz = new int[8];
    private float[] mWx = new float[8], mWy = new float[8], mWz = new float[8];
    private float[] oRx = new float[8], oRy = new float[8], oRz = new float[8];
    private int[] mobTmpTex = new int[64];

    private static final byte[][] MOB_FIDX = {
        {4, 5, 6, 7}, {3, 2, 1, 0},
        {4, 0, 1, 5}, {6, 2, 3, 7},
        {7, 3, 0, 4}, {5, 1, 2, 6}
    };
    private static final byte[] MOB_TEX_SLOT = {0, 0, 2, 3, 1, 1};
    private static final float[] MOB_FSHADE = {1.0f, 0.6f, 0.9f, 0.8f, 0.78f, 0.78f};
    private static final byte[] OUTLINE_E0 = {0, 1, 2, 3, 4, 5, 6, 7, 0, 1, 2, 3};
    private static final byte[] OUTLINE_E1 = {1, 2, 3, 0, 5, 6, 7, 4, 4, 5, 6, 7};
    private static final byte[] SPAWNER_DIM = {
        15, 22, 19, 24, 16, 42, 13, 44, 16, 42,
        19, 36, 11, 48, 24, 16, 20, 40, 24, 18
    };

    public Renderer3D() {
        loadTextures();
    }

    public void forceLightUpdate() {
        lastLightBucket = -1;
        ilNeedFullClear = true;
    }

    public void markVisDirty() {
        visDirty = true;
    }

    public Image getIcon(int id) {
        if (id >= 1 && id <= MAX_BLOCK_ID) return blockIcons[id];
        if (id >= ITEM_START && id < ITEM_START + ITEM_COUNT) return itemIcons[id - ITEM_START];
        return null;
    }

    public Image getScaledIcon(int id, int sz) {
        Image base = getIcon(id);
        if (base == null || sz == 16 || sz <= 0) return base;
        int k = (id << 9) | sz;
        for (int i = 0; i < 5; i++) if (hIcKey[i] == k) return hIcImg[i];
        int[] src = new int[256], dst = new int[sz * sz];
        base.getRGB(src, 0, 16, 0, 0, 16, 16);
        for (int y = 0; y < sz; y++) {
            int sr = ((y << 4) / sz) << 4, dr = y * sz;
            for (int x = 0; x < sz; x++) dst[dr + x] = src[sr + (x << 4) / sz];
        }
        Image img = Image.createRGBImage(dst, sz, sz, true);
        hIcKey[hIcPtr] = k;
        hIcImg[hIcPtr] = img;
        hIcPtr = (hIcPtr + 1) % 5;
        return img;
    }

    public static boolean isTransparentOrSpecial(int id) {
        return id == 0 || id == 18 || id == 32 || (id >= 40 && id <= 52) || (id >= 64 && id <= 69);
    }

    private static boolean isAlphaBlock(int id) {
        return (id >= 40 && id <= 51) || (id >= 64 && id <= 66);
    }

    private static int getIconFace(int b) {
        if (b == 8 || b == 16 || b == 19 || b == 20 || (b >= 37 && b <= 39) || (b >= 70 && b <= 73)) return 3;
        if (b == 1 || b == 18 || b == 25 || b == 26 || b == 32 || (b >= 64 && b <= 69) ||
            (b >= 40 && b <= 51 && b != 47 && b != 48 && b != 49)) return 0;
        return 1;
    }

    private static Image makeIcon16(int[] src8, boolean alphaZero) {
        int[] dst16 = new int[256];
        for (int y = 0; y < 16; y++) {
            int sr = (y >> 1) << 3;
            int dr = y << 4;
            for (int x = 0; x < 16; x++) {
                int c = src8[sr + (x >> 1)] & 0x00FFFFFF;
                dst16[dr + x] = (alphaZero && c == 0) ? 0 : (ALPHA_MASK | c);
            }
        }
        return Image.createRGBImage(dst16, 16, 16, true);
    }

    private static int shadeRGB(int c, int shInt) {
        int r = (((c >> 16) & 0xFF) * shInt) >> 8;
        int g = (((c >> 8) & 0xFF) * shInt) >> 8;
        int b = ((c & 0xFF) * shInt) >> 8;
        return ALPHA_MASK | (r << 16) | (g << 8) | b;
    }

    private static int tintHurt(int c) {
        int r = ((c >> 16) & 0xFF) + 120;
        if (r > 255) r = 255;
        return ALPHA_MASK | (r << 16) | ((((c >> 8) & 0xFF) >> 1) << 8) | ((c & 0xFF) >> 1);
    }

    private void loadTextures() {
        try {
            Image img = Image.createImage("/blocks.png");
            byte[] map1to32 = {
                0, 0, 8, 16, 24, 32, 40, 48, 57, 2, 10,
                18, 26, 34, 42, 50, 59, 72, 0, 75, 57,
                80, 4, 12, 20, 28, 36, 44, 52, 60, 68, 76, 84
            };
            for (int id = 1; id <= 32; id++) {
                if (id == 18) continue;
                int v = map1to32[id];
                int bx = ((v >> 3) & 15) * 8;
                int by = ((v >> 1) & 3) * 24;
                img.getRGB(texRGB[id][0], 0, 8, bx, by, 8, 8);
                img.getRGB(texRGB[id][1], 0, 8, bx, by + 8, 8, 8);
                img.getRGB(texRGB[id][2], 0, 8, bx, by + 16, 8, 8);
                if ((v & 1) != 0 && bx + 8 <= img.getWidth()) {
                    img.getRGB(texRGB[id][3], 0, 8, bx + 8, by, 8, 8);
                } else {
                    img.getRGB(texRGB[id][3], 0, 8, bx, by + 8, 8, 8);
                }
            }
            if (img.getHeight() >= 96 && img.getWidth() >= 88) {
                for (int k = 0; k < 11; k++) {
                    int bid = 53 + k, bx = k * 8;
                    img.getRGB(texRGB[bid][0], 0, 8, bx, 72, 8, 8);
                    img.getRGB(texRGB[bid][1], 0, 8, bx, 80, 8, 8);
                    img.getRGB(texRGB[bid][2], 0, 8, bx, 88, 8, 8);
                    img.getRGB(texRGB[bid][3], 0, 8, bx, 80, 8, 8);
                }
            }
            if (img.getWidth() >= 72 && img.getHeight() >= 16) {
                img.getRGB(furnaceLitFront, 0, 8, 64, 8, 8, 8);
            }
            for (int f = 1; f < 4; f++) System.arraycopy(texRGB[32][0], 0, texRGB[32][f], 0, 64);
        } catch (Exception e) {}

        try {
            Image aImg = Image.createImage("/blocksa.png");
            byte[] aMap = {
                40,0,0,0, 41,0,1,0, 42,0,2,0, 43,0,3,0,
                44,0,4,0, 45,0,2,1, 46,0,4,1,
                47,0,0,1, 47,1,0,2,
                48,0,1,1, 48,1,1,2, 48,2,1,3,
                49,0,3,1, 49,1,3,2, 49,2,3,3,
                50,0,4,2, 51,0,4,3,
                18,0,0,3, 18,1,0,3, 64,0,2,2, 65,0,2,3
            };
            for (int i = 0; i < aMap.length; i += 4) {
                aImg.getRGB(texRGB[aMap[i]][aMap[i + 1]], 0, 8, aMap[i + 2] * 8, aMap[i + 3] * 8, 8, 8);
            }
            System.arraycopy(texRGB[18][0], 0, texRGB[18][2], 0, 64);
            if (aImg.getHeight() >= 40) {
                byte[] eMap = { 66,0,0,4, 67,0,1,4, 67,1,3,4, 68,0,2,4, 68,1,3,4, 69,0,4,4 };
                for (int i = 0; i < eMap.length; i += 4) {
                    aImg.getRGB(texRGB[eMap[i]][eMap[i + 1]], 0, 8, eMap[i + 2] * 8, eMap[i + 3] * 8, 8, 8);
                }
                System.arraycopy(texRGB[63][0], 0, texRGB[67][2], 0, 64);
                System.arraycopy(texRGB[67][1], 0, texRGB[67][3], 0, 64);
                System.arraycopy(texRGB[63][0], 0, texRGB[68][2], 0, 64);
                System.arraycopy(texRGB[68][1], 0, texRGB[68][3], 0, 64);
                System.arraycopy(texRGB[69][0], 0, texRGB[69][1], 0, 64);
                System.arraycopy(texRGB[69][0], 0, texRGB[69][2], 0, 64);
            }
        } catch (Exception e) {}

        for (int b = 1; b <= MAX_BLOCK_ID; b++) {
            int tb = getTexBlock((byte) b);
            for (int side = 0; side < 6; side++) {
                int face = (side == 0) ? 0 : (side == 1 ? 2 : 1);
                int r = 0, g = 0, bl = 0;
                for (int i = 0; i < 64; i++) {
                    int c = texRGB[tb][face][i];
                    r += (c >> 16) & 0xFF; g += (c >> 8) & 0xFF; bl += c & 0xFF;
                }
                int mult = (side == 0) ? 256 : (side == 1 ? 140 : (side <= 3 ? 210 : 185));
                lodBaseRGB[b][side] = ALPHA_MASK
                    | ((((r >> 6) * mult) >> 8) << 16)
                    | ((((g >> 6) * mult) >> 8) << 8)
                    | (((bl >> 6) * mult) >> 8);
            }
            blockIcons[b] = makeIcon16(texRGB[tb][getIconFace(b)], isAlphaBlock(b));
        }

        try {
            Image iImg = Image.createImage("/items.png");
            int cols = iImg.getWidth() / 8;
            int rows = iImg.getHeight() / 8;
            for (int r = 0; r < rows && r < 9; r++) {
                for (int c = 0; c < cols; c++) {
                    int idx;
                    if (cols == 9) {
                        if (c == 8) idx = (r < 5) ? (61 + r) : ((r - 5) * 10 + 59);
                        else idx = ((r < 7) ? r * 8 : r * 10) + c;
                    } else {
                        idx = r * cols + c;
                    }
                    if (idx < 0 || idx >= ITEM_COUNT) continue;
                    int[] raw8 = itemTexRGB[idx][0];
                    iImg.getRGB(raw8, 0, 8, c * 8, r * 8, 8, 8);
                    itemIcons[idx] = makeIcon16(raw8, true);
                }
            }
        } catch (Exception e) {}

        try {
            Image mImg = Image.createImage("/mobs.png");
            byte[] coords = { 0,0, 16,0, 0,16, 16,16, 32,0, 32,16, 48,0, 64,0, 48,16, 64,16 };
            for (int m = 0; m < 10; m++) {
                int ox = coords[m * 2], oy = coords[m * 2 + 1];
                if (ox + 16 <= mImg.getWidth() && oy + 16 <= mImg.getHeight()) {
                    mImg.getRGB(mobTexRGB[m][0], 0, 8, ox,     oy,     8, 8);
                    mImg.getRGB(mobTexRGB[m][1], 0, 8, ox + 8, oy,     8, 8);
                    mImg.getRGB(mobTexRGB[m][2], 0, 8, ox,     oy + 8, 8, 8);
                    mImg.getRGB(mobTexRGB[m][3], 0, 8, ox + 8, oy + 8, 8, 8);
                }
            }
            System.arraycopy(mobTexRGB[Mob.TYPE_CRYSTAL][2], 0, itemTexRGB[90][0], 0, 64);
            itemIcons[90] = makeIcon16(itemTexRGB[90][0], false);
        } catch (Exception e) {}

        try {
            Image rawW = Image.createImage("/wall.png");
            int ww = rawW.getWidth(), wh = rawW.getHeight();
            int[] wBuf = new int[ww * wh];
            rawW.getRGB(wBuf, 0, ww, 0, 0, ww, wh);
            for (int i = 0; i < wBuf.length; i++) wBuf[i] = shadeRGB(wBuf[i], 128);
            menuBgTile = Image.createRGBImage(wBuf, ww, wh, false);
        } catch (Exception e) { menuBgTile = null; }
    }

    private float calcDayLight(int worldTime) {
        if (worldTime < 12000) return 1.0f;
        if (worldTime < 14000) return 1.0f - 0.75f * ((worldTime - 12000) / 2000f);
        if (worldTime < 22000) return 0.25f;
        return 0.25f + 0.75f * ((worldTime - 22000) / 2000f);
    }

    private void updateLazyLightIfNeeded(int worldTime, boolean inNether, boolean inEnd) {
        int bucket = inEnd ? -3 : (inNether ? -2 : (worldTime / 200));
        if (bucket == lastLightBucket && inNether == lastInNether && inEnd == lastInEnd) return;
        lastLightBucket = bucket;
        lastInNether = inNether;
        lastInEnd = inEnd;

        if (inEnd) {
            cachedDayLight = 0.78f;
            cachedSkyColor = 0xFF0A0614;
        } else if (inNether) {
            cachedDayLight = 0.72f;
            cachedSkyColor = 0xFF3E0A0A;
        } else {
            cachedDayLight = calcDayLight(bucket * 200);
            int sr = (int) (135 * cachedDayLight);
            int sg = (int) (206 * cachedDayLight);
            int sb = (int) (235 * cachedDayLight + 20 * (1f - cachedDayLight));
            cachedSkyColor = ALPHA_MASK | (sr << 16) | (sg << 8) | sb;
        }

        float[] sideShades = {1.0f, 0.55f, 0.82f, 0.82f, 0.72f, 0.72f};
        for (int b = 1; b <= MAX_BLOCK_ID; b++) {
            for (int side = 0; side < 6; side++) {
                int face = (side == 0) ? 0 : (side == 1 ? 2 : 1);
                lodLitRGB[b][side] = shadeRGB(lodBaseRGB[b][face], (int) (sideShades[side] * cachedDayLight * 256));
            }
        }
    }

    private int getTexBlock(byte id) {
        if (id == 20 || (id >= 33 && id <= 36) || (id >= 70 && id <= 72)) return 8;
        if ((id >= 37 && id <= 39) || id == 73) return 19;
        return id;
    }

    private int[] getFacePixels(byte id, int side) {
        switch (id) {
            case 8: case 16: case 19: case 20:
                if (side == 3) return texRGB[getTexBlock(id)][3];
                break;
            case 70: if (side == 2) return texRGB[8][3]; break;
            case 71: if (side == 4) return texRGB[8][3]; break;
            case 72: if (side == 5) return texRGB[8][3]; break;
            case 73: if (side == 5) return texRGB[19][3]; break;
            default:
                if (id >= 33 && id <= 36 && side == (id - 33) + 2) return furnaceLitFront;
                if (id >= 37 && id <= 39 && side == (id - 37) + 2) return texRGB[19][3];
                break;
        }
        return texRGB[getTexBlock(id)][(side == 0) ? 0 : (side == 1 ? 2 : 1)];
    }

    private void drawRotFaceAlpha(float lx0, float y0, float lz0, float lx1, float y1, float lz1,
                                  float lx2, float y2, float lz2, float lx3, float y3, float lz3,
                                  int x, int z, int dir, int[] tex, float light, boolean cullBackface) {
        float x0, z0, x1, z1, x2, z2, x3, z3;
        if (dir == 1) {
            x0 = x + 1f - lx0; z0 = z + 1f - lz0; x1 = x + 1f - lx1; z1 = z + 1f - lz1;
            x2 = x + 1f - lx2; z2 = z + 1f - lz2; x3 = x + 1f - lx3; z3 = z + 1f - lz3;
        } else if (dir == 2) {
            x0 = x + lz0; z0 = z + 1f - lx0; x1 = x + lz1; z1 = z + 1f - lx1;
            x2 = x + lz2; z2 = z + 1f - lx2; x3 = x + lz3; z3 = z + 1f - lx3;
        } else if (dir == 3) {
            x0 = x + 1f - lz0; z0 = z + lx0; x1 = x + 1f - lz1; z1 = z + lx1;
            x2 = x + 1f - lz2; z2 = z + lx2; x3 = x + 1f - lz3; z3 = z + lx3;
        } else {
            x0 = x + lx0; z0 = z + lz0; x1 = x + lx1; z1 = z + lz1;
            x2 = x + lx2; z2 = z + lz2; x3 = x + lx3; z3 = z + lz3;
        }
        drawFaceTexAlpha(x0, y0, z0, x1, y1, z1, x2, y2, z2, x3, y3, z3, tex, light, cullBackface);
    }

    private void drawDoorSide(float x0, float z0, float x1, float z1, int x, int y, int z, int rot,
                              int[] topTex, int[] botTex, float sh) {
        drawRotFaceAlpha(x0, y + 2, z0, x1, y + 2, z1, x1, y + 1, z1, x0, y + 1, z0, x, z, rot, topTex, sh, false);
        drawRotFaceAlpha(x0, y + 1, z0, x1, y + 1, z1, x1, y,     z1, x0, y,     z0, x, z, rot, botTex, sh, false);
    }

    private void drawBox6(int x, int y, int z, int[] tex, float light, boolean cullView) {
        if (!cullView || camY > y + 1) drawFaceTexAlpha(x, y + 1, z + 1, x + 1, y + 1, z + 1, x + 1, y + 1, z, x, y + 1, z, tex, light, false);
        if (!cullView || camY < y) drawFaceTexAlpha(x, y, z, x + 1, y, z, x + 1, y, z + 1, x, y, z + 1, tex, 0.7f * light, false);
        if (!cullView || camZ < z) drawFaceTexAlpha(x + 1, y + 1, z, x, y + 1, z, x, y, z, x + 1, y, z, tex, 0.9f * light, false);
        if (!cullView || camZ > z + 1) drawFaceTexAlpha(x, y + 1, z + 1, x + 1, y + 1, z + 1, x + 1, y, z + 1, x, y, z + 1, tex, 0.9f * light, false);
        if (!cullView || camX < x) drawFaceTexAlpha(x, y + 1, z, x, y + 1, z + 1, x, y, z + 1, x, y, z, tex, 0.8f * light, false);
        if (!cullView || camX > x + 1) drawFaceTexAlpha(x + 1, y + 1, z + 1, x + 1, y + 1, z, x + 1, y, z, x + 1, y, z + 1, tex, 0.8f * light, false);
    }

    private void drawSpecialBlock(byte[] blocks, int id, int x, int y, int z, int rot, float light) {
        if ((id >= 40 && id <= 44) || id == 46 || id == 65 || id == 66) {
            int[] tex = texRGB[id][0];
            float sh = (id == 44) ? 1.0f : light;
            float a = 0.15f, b = 0.85f;
            drawFaceTexAlpha(x + a, y + 1f, z + a, x + b, y + 1f, z + b, x + b, y, z + b, x + a, y, z + a, tex, sh, false);
            drawFaceTexAlpha(x + b, y + 1f, z + b, x + a, y + 1f, z + a, x + a, y, z + a, x + b, y, z + b, tex, sh, false);
            drawFaceTexAlpha(x + a, y + 1f, z + b, x + b, y + 1f, z + a, x + b, y, z + a, x + a, y, z + b, tex, sh, false);
            drawFaceTexAlpha(x + b, y + 1f, z + a, x + a, y + 1f, z + b, x + a, y, z + b, x + b, y, z + a, tex, sh, false);
            return;
        }
        if (id == 45) {
            drawBox6(x, y, z, texRGB[45][0], light, true);
            return;
        }
        if (id == 47) {
            float off = 0.375f;
            drawFaceTexAlpha(x, y + 0.75f, z + 1, x + 1, y + 0.75f, z + 1, x + 1, y + 0.75f, z, x, y + 0.75f, z, texRGB[47][0], 1.0f, false);
            drawFaceTexAlpha(x + 1, y + 1, z + off, x, y + 1, z + off, x, y, z + off, x + 1, y, z + off, texRGB[47][1], 1.0f, false);
            drawFaceTexAlpha(x, y + 1, z + 1 - off, x + 1, y + 1, z + 1 - off, x + 1, y, z + 1 - off, x, y, z + 1 - off, texRGB[47][1], 1.0f, false);
            drawFaceTexAlpha(x + off, y + 1, z, x + off, y + 1, z + 1, x + off, y, z + 1, x + off, y, z, texRGB[47][1], 1.0f, false);
            drawFaceTexAlpha(x + 1 - off, y + 1, z + 1, x + 1 - off, y + 1, z, x + 1 - off, y, z, x + 1 - off, y, z + 1, texRGB[47][1], 1.0f, false);
            return;
        }
        if (id == 48) {
            float e = 0.0625f;
            if (camY > y + 1) drawFaceTexAlpha(x + e, y + 1, z + 1 - e, x + 1 + e, y + 1, z + 1 - e, x + 1 + e, y + 1, z - e, x + e, y + 1, z - e, texRGB[48][0], light, true);
            if (camY < y) drawFaceTexAlpha(x + e, y, z - e, x + 1 + e, y, z - e, x + 1 + e, y, z + 1 - e, x + e, y, z + 1 - e, texRGB[48][2], 0.55f * light, true);
            drawFaceTexInternal(x + 1 - e, y + 1, z + e, x + 1 - e, y, z + e, x - e, y, z + e, x - e, y + 1, z + e, texRGB[48][1], 2, 0.85f * light, 1, 8f, 8f, true);
            drawFaceTexInternal(x + e, y + 1, z + 1 - e, x + e, y, z + 1 - e, x + 1 + e, y, z + 1 - e, x + 1 + e, y + 1, z + 1 - e, texRGB[48][1], 2, 0.85f * light, 1, 8f, 8f, true);
            drawFaceTexInternal(x + e, y + 1, z + e, x + e, y, z + e, x + e, y, z + 1 + e, x + e, y + 1, z + 1 + e, texRGB[48][1], 2, 0.75f * light, 1, 8f, 8f, true);
            drawFaceTexInternal(x + 1 - e, y + 1, z + 1 - e, x + 1 - e, y, z + 1 - e, x + 1 - e, y, z - e, x + 1 - e, y + 1, z - e, texRGB[48][1], 2, 0.75f * light, 1, 8f, 8f, true);
            return;
        }
        if (id == 49 || id == 52) {
            int[] t0 = texRGB[49][0], t1 = texRGB[49][1], t2 = texRGB[49][2];
            if (id == 49) {
                float tz0 = 0.6875f, tz1 = 1.1875f;
                drawDoorSide(0f, 1.0f, 1f, 1.0f, x, y, z, rot, t0, t1, light);
                drawDoorSide(1f, 0.875f, 0f, 0.875f, x, y, z, rot, t0, t1, 0.85f * light);
                drawDoorSide(0f, tz0, 0f, tz1, x, y, z, rot, t2, t2, 0.75f * light);
                drawDoorSide(1f, tz1, 1f, tz0, x, y, z, rot, t2, t2, 0.75f * light);
                drawRotFaceAlpha(0f, y + 2, tz1, 1f, y + 2, tz1, 1f, y + 2, tz0, 0f, y + 2, tz0, x, z, rot, t2, light, true);
            } else {
                float tx0 = -0.1875f, tx1 = 0.3125f;
                drawDoorSide(0f, 0f, 0f, 1f, x, y, z, rot, t0, t1, light);
                drawDoorSide(0.125f, 1f, 0.125f, 0f, x, y, z, rot, t0, t1, 0.85f * light);
                drawDoorSide(tx1, 0f, tx0, 0f, x, y, z, rot, t2, t2, 0.75f * light);
                drawDoorSide(tx0, 1f, tx1, 1f, x, y, z, rot, t2, t2, 0.75f * light);
                drawRotFaceAlpha(tx0, y + 2, 1f, tx1, y + 2, 1f, tx1, y + 2, 0f, tx0, y + 2, 0f, x, z, rot, t2, light, false);
            }
            return;
        }
        if (id == 50) {
            int[] tex = texRGB[50][0];
            drawRotFaceAlpha(0f, y + 1, 0.92f, 1f, y + 1, 0.92f, 1f, y, 0.92f, 0f, y, 0.92f, x, z, rot, tex, light, false);
            drawRotFaceAlpha(1f, y + 1, 0.92f, 0f, y + 1, 0.92f, 0f, y, 0.92f, 1f, y, 0.92f, x, z, rot, tex, 0.85f * light, false);
            return;
        }
        if (id == 51) {
            int[] tex = texRGB[51][0];
            byte xM = getRawBlk(blocks, x - 1, y, z), xP = getRawBlk(blocks, x + 1, y, z);
            byte zM = getRawBlk(blocks, x, y, z - 1), zP = getRawBlk(blocks, x, y, z + 1);
            boolean hasX = (xM == 51 || xM == 30 || xP == 51 || xP == 30);
            boolean hasZ = (zM == 51 || zM == 30 || zP == 51 || zP == 30);
            if (hasZ && !hasX) {
                drawFaceTex(x + 0.5f, y + 1, z, x + 0.5f, y + 1, z + 1, x + 0.5f, y, z + 1, x + 0.5f, y, z, tex, 1.0f, false);
                drawFaceTex(x + 0.5f, y + 1, z + 1, x + 0.5f, y + 1, z, x + 0.5f, y, z, x + 0.5f, y, z + 1, tex, 1.0f, false);
            } else {
                drawFaceTex(x, y + 1, z + 0.5f, x + 1, y + 1, z + 0.5f, x + 1, y, z + 0.5f, x, y, z + 0.5f, tex, 1.0f, false);
                drawFaceTex(x + 1, y + 1, z + 0.5f, x, y + 1, z + 0.5f, x, y, z + 0.5f, x + 1, y, z + 0.5f, tex, 1.0f, false);
            }
            return;
        }
        if (id == 64) {
            drawBox6(x, y, z, texRGB[64][0], light, false);
            drawMiniMobInSpawner(getSpawnerMobType(x, y, z), x + 0.5f, y + 0.22f, z + 0.5f, spinAngle);
            return;
        }
        if (id == 67 || id == 68) {
            float topY = y + 0.875f;
            if (camY > topY) drawFaceTex(x, topY, z + 1, x + 1, topY, z + 1, x + 1, topY, z, x, topY, z, texRGB[id][0], light, true);
            if (camY < y) drawFaceTex(x, y, z, x + 1, y, z, x + 1, y, z + 1, x, y, z + 1, texRGB[id][2], 0.55f * light, true);
            if (camZ < z) drawFaceTexInternal(x + 1, y + 1, z, x + 1, y, z, x, y, z, x, y + 1, z, texRGB[id][1], 2, 0.82f * light, 1, 8f, 8f, true);
            if (camZ > z + 1) drawFaceTexInternal(x, y + 1, z + 1, x, y, z + 1, x + 1, y, z + 1, x + 1, y + 1, z + 1, texRGB[id][1], 2, 0.82f * light, 1, 8f, 8f, true);
            if (camX < x) drawFaceTexInternal(x, y + 1, z, x, y, z, x, y, z + 1, x, y + 1, z + 1, texRGB[id][1], 2, 0.72f * light, 1, 8f, 8f, true);
            if (camX > x + 1) drawFaceTexInternal(x + 1, y + 1, z + 1, x + 1, y, z + 1, x + 1, y, z, x + 1, y + 1, z, texRGB[id][1], 2, 0.72f * light, 1, 8f, 8f, true);
            return;
        }
        if (id == 69) {
            float pyTop = y + 0.75f;
            drawFaceTex(x, pyTop, z + 1, x + 1, pyTop, z + 1, x + 1, pyTop, z, x, pyTop, z, texRGB[69][0], 1.0f, false);
        }
    }

    private int computeVisibleFloodFill(byte[] blocks, int x0, int y0, int z0, int x1, int y1, int z1,
                                        int W, int D, int strideY) {
        int spanX = x1 - x0 + 1, spanY = y1 - y0 + 1, spanZ = z1 - z0 + 1;
        int total = spanX * spanY * spanZ;
        int sx = Math.max(x0, Math.min(x1, (int) Math.floor(camX)));
        int sy = Math.max(y0, Math.min(y1, (int) Math.floor(camY)));
        int sz = Math.max(z0, Math.min(z1, (int) Math.floor(camZ)));

        if (!visDirty && visMark != null && visMark.length >= total &&
            sx == lastFfSx && sy == lastFfSy && sz == lastFfSz &&
            x0 == lastFfX0 && y0 == lastFfY0 && z0 == lastFfZ0 &&
            x1 == lastFfX1 && y1 == lastFfY1 && z1 == lastFfZ1) {
            return visStamp - 2;
        }
        if (visMark == null || visMark.length < total) {
            visMark = new int[total];
            visStamp = 1;
        } else if (visStamp > 1000000000) {
            for (int i = 0; i < visMark.length; i++) visMark[i] = 0;
            visStamp = 1;
        }
        if (ffQueue == null || ffQueue.length < total) ffQueue = new int[total];

        int solidMark = visStamp, airMark = visStamp + 1;
        visStamp += 2;
        lastFfSx = sx; lastFfSy = sy; lastFfSz = sz;
        lastFfX0 = x0; lastFfY0 = y0; lastFfZ0 = z0;
        lastFfX1 = x1; lastFfY1 = y1; lastFfZ1 = z1;
        visDirty = false;

        int slx = sx - x0, sly = sy - y0, slz = sz - z0;
        visMark[(sly * spanZ + slz) * spanX + slx] = airMark;
        int head = 0, tail = 0;
        ffQueue[tail++] = slx | (sly << 10) | (slz << 20);
        int layerSize = spanX * spanZ;
        int maxLX = spanX - 1, maxLY = spanY - 1, maxLZ = spanZ - 1;

        while (head < tail) {
            int packed = ffQueue[head++];
            int lx = packed & 1023, ly = (packed >> 10) & 1023, lz = (packed >> 20) & 1023;
            int baseIdx = ly * layerSize + lz * spanX + lx;
            int wBase = (y0 + ly) * strideY + (z0 + lz) * W + (x0 + lx);

            if (lx < maxLX) tail = checkNeighbor(blocks, baseIdx + 1, wBase + 1, (lx + 1) | (ly << 10) | (lz << 20), solidMark, airMark, tail);
            if (lx > 0) tail = checkNeighbor(blocks, baseIdx - 1, wBase - 1, (lx - 1) | (ly << 10) | (lz << 20), solidMark, airMark, tail);
            if (ly < maxLY) tail = checkNeighbor(blocks, baseIdx + layerSize, wBase + strideY, lx | ((ly + 1) << 10) | (lz << 20), solidMark, airMark, tail);
            if (ly > 0) tail = checkNeighbor(blocks, baseIdx - layerSize, wBase - strideY, lx | ((ly - 1) << 10) | (lz << 20), solidMark, airMark, tail);
            if (lz < maxLZ) tail = checkNeighbor(blocks, baseIdx + spanX, wBase + W, lx | (ly << 10) | ((lz + 1) << 20), solidMark, airMark, tail);
            if (lz > 0) tail = checkNeighbor(blocks, baseIdx - spanX, wBase - W, lx | (ly << 10) | ((lz - 1) << 20), solidMark, airMark, tail);
        }
        return solidMark;
    }

    private int checkNeighbor(byte[] blocks, int nIdx, int wIdx, int packedCoord, int solidMark, int airMark, int tail) {
        if (visMark[nIdx] < solidMark) {
            if (isTransparentOrSpecial(blocks[wIdx])) {
                visMark[nIdx] = airMark;
                ffQueue[tail++] = packedCoord;
            } else {
                visMark[nIdx] = solidMark;
            }
        }
        return tail;
    }

    private void drawFluidSide(byte[] blocks, byte[] liqLvl, byte id, float topH, int y,
                               int nx, int nz, float qx0, float qz0, float qx1, float qz1,
                               boolean isLod, int side, float shade) {
        if (getBlk(blocks, nx, y, nz) != 0) return;
        byte nb = getRawBlk(blocks, nx, y, nz);
        float botY = (nb == id) ? (y + getFluidTopH(blocks, liqLvl, nx, y, nz, id)) : y;
        float topY = y + topH;
        if (topY > botY + 0.01f) {
            if (isLod) drawFaceLod(qx0, topY, qz0, qx1, topY, qz1, qx1, botY, qz1, qx0, botY, qz0, lodLitRGB[id][side], false);
            else drawFaceTex(qx0, topY, qz0, qx1, topY, qz1, qx1, botY, qz1, qx0, botY, qz0, texRGB[id][1], shade, false);
        }
    }

    private void clearBuffersFast(int skyColor, boolean fullClear) {
        if (!frameIl || fullClear) {
            int len = screenBuf.length;
            int seed = (len < 32) ? len : 32;
            for (int i = 0; i < seed; i++) {
                screenBuf[i] = skyColor;
                invZBuf[i] = 0;
            }
            int filled = seed;
            while (filled < len) {
                int copyLen = len - filled;
                if (copyLen > filled) copyLen = filled;
                System.arraycopy(screenBuf, 0, screenBuf, filled, copyLen);
                System.arraycopy(invZBuf, 0, invZBuf, filled, copyLen);
                filled += copyLen;
            }
            return;
        }
        int startOff = ilParity * sw;
        int seed = (sw < 32) ? sw : 32;
        for (int i = 0; i < seed; i++) {
            screenBuf[startOff + i] = skyColor;
            invZBuf[startOff + i] = 0;
        }
        int filled = seed;
        while (filled < sw) {
            int copyLen = sw - filled;
            if (copyLen > filled) copyLen = filled;
            System.arraycopy(screenBuf, startOff, screenBuf, startOff + filled, copyLen);
            System.arraycopy(invZBuf, startOff, invZBuf, startOff + filled, copyLen);
            filled += copyLen;
        }
        for (int y = ilParity + 2; y < sh; y += 2) {
            int off = y * sw;
            System.arraycopy(screenBuf, startOff, screenBuf, off, sw);
            System.arraycopy(invZBuf, startOff, invZBuf, off, sw);
        }
    }

    private static void markStamp(int[] stamp, int gStamp, int x0, int z0, int spanW, int x, int z, int runW, int runD) {
        for (int kz = 0; kz < runD; kz++) {
            int rowOff = (z + kz - z0) * spanW + (x - x0);
            for (int kx = 0; kx < runW; kx++) stamp[rowOff + kx] = gStamp;
        }
    }

    public void render(Graphics g, int fullW, int fullH, int resScale, byte[] blocks, byte[] liqLvl, Vector drops, Vector mobs, Vector arrows, Vector spawners,
                       float px, float eyeY, float pz, float yaw, float pitch,
                       int texDist, int lodDist, int worldTime,
                       int hitX, int hitY, int hitZ, boolean headInWater,
                       int portalTicks, boolean inNether, boolean inEnd, int portalType) {
        this.currentSpawners = spawners;
        if (resScale < 10 || resScale > 100) resScale = 100;
        sw = Math.max(12, (fullW * resScale + 50) / 100);
        sh = Math.max(12, (fullH * resScale + 50) / 100);

        int bufLen = sw * sh;
        boolean resized = (smallBuf == null || smallBuf.length != bufLen);
        if (resized) {
            smallBuf = new int[bufLen];
            invZBuf = new int[bufLen];
        }
        frameIl = interlace;
        if (frameIl) {
            ilParity ^= 1;
        } else {
            ilParity = 0;
        }
        boolean fullClear = resized || (frameIl != lastFrameIl) || ilNeedFullClear || (blocks != lastBlocksRef);
        lastFrameIl = frameIl;
        ilNeedFullClear = false;
        lastBlocksRef = blocks;
        screenBuf = smallBuf;

        updateLazyLightIfNeeded(worldTime, inNether, inEnd);
        float liveDayLight = cachedDayLight;
        spinAngle = worldTime * 0.18f;
        clearBuffersFast(cachedSkyColor, fullClear);

        camX = px; camY = eyeY; camZ = pz;
        camSinY = (float) Math.sin(yaw); camCosY = (float) Math.cos(yaw);
        camSinP = (float) Math.sin(pitch); camCosP = (float) Math.cos(pitch);
        camFov = sw * 0.85f;

        int W = WorldGen.W, H = WorldGen.H, D = WorldGen.D;
        int strideY = W * D;
        int maxR = Math.max(texDist, lodDist);
        int texDistSq = texDist * texDist;

        int x0 = Math.max(0, (int) px - maxR), x1 = Math.min(W - 1, (int) px + maxR);
        int y0 = Math.max(0, (int) eyeY - maxR), y1 = Math.min(H - 1, (int) eyeY + maxR);
        int z0 = Math.max(0, (int) pz - maxR), z1 = Math.min(D - 1, (int) pz + maxR);

        int solidMark = computeVisibleFloodFill(blocks, x0, y0, z0, x1, y1, z1, W, D, strideY);

        int spanW = x1 - x0 + 1, spanD = z1 - z0 + 1;
        int layerSize = spanW * spanD;
        if (lodGreedyStamp == null || lodGreedyStamp.length < layerSize) {
            lodGreedyStamp = new int[layerSize];
            nearGreedyStamp = new int[layerSize];
            greedyStampCur = 0;
        } else if (greedyStampCur > 1000000000) {
            for (int i = 0; i < lodGreedyStamp.length; i++) {
                lodGreedyStamp[i] = 0;
                nearGreedyStamp[i] = 0;
            }
            greedyStampCur = 0;
        }

        float lookX = camSinY, lookZ = camCosY;
        float rightX = camCosY, rightZ = -camSinY;
        float absP = Math.abs(pitch);
        float backLimit = -2.2f - absP * 6.0f;
        float sideMult = 1.25f + absP * 2.5f;

        for (int y = y0; y <= y1; y++) {
            int yLayerOff = (y - y0) * layerSize;
            int yWorldOff = y * strideY;
            boolean yInner = (y > 0 && y < H - 1);
            int gStamp = ++greedyStampCur;
            boolean checkTopFace = (eyeY > y + 1);
            boolean checkBotFace = (eyeY < y);

            for (int z = z0; z <= z1; z++) {
                float dz = (z + 0.5f) - pz;
                float dzLook = dz * lookZ, dzRight = dz * rightZ, dzSq = dz * dz;
                int zOff = (z - z0) * spanW;
                int zWorldOff = yWorldOff + z * W;
                boolean zInner = (z > 0 && z < D - 1);

                for (int x = x0; x <= x1; x++) {
                    int gIdx = zOff + (x - x0);
                    if (visMark[yLayerOff + gIdx] < solidMark) continue;

                    float dx = (x + 0.5f) - px;
                    float fwd = dx * lookX + dzLook;
                    if (fwd < backLimit) continue;
                    float sideOff = dx * rightX + dzRight;
                    if (fwd > 2.5f && (sideOff > fwd * sideMult + 2.5f || sideOff < -fwd * sideMult - 2.5f)) continue;

                    int wIdx = zWorldOff + x;
                    byte id = blocks[wIdx];
                    if (id == 0) continue;

                    float distSq = dx * dx + dzSq;
                    boolean isLod = distSq > texDistSq;
                    int tb = getTexBlock(id);

                    if (id == 18 || id == 32) {
                        float topH = getFluidTopH(blocks, liqLvl, x, y, z, id);
                        float liqLight = (id == 32) ? 1.0f : liveDayLight;
                        if (getRawBlk(blocks, x, y + 1, z) != id && eyeY > y + topH) {
                            if (isLod) drawFaceLod(x, y + topH, z + 1, x + 1, y + topH, z + 1, x + 1, y + topH, z, x, y + topH, z, lodLitRGB[id][0], false);
                            else drawFaceTex(x, y + topH, z + 1, x + 1, y + topH, z + 1, x + 1, y + topH, z, x, y + topH, z, texRGB[id][0], liqLight, false);
                        }
                        if (pz < z) drawFluidSide(blocks, liqLvl, id, topH, y, x, z - 1, x + 1, z, x, z, isLod, 2, 0.85f * liqLight);
                        if (pz > z + 1) drawFluidSide(blocks, liqLvl, id, topH, y, x, z + 1, x, z + 1, x + 1, z + 1, isLod, 3, 0.85f * liqLight);
                        if (px < x) drawFluidSide(blocks, liqLvl, id, topH, y, x - 1, z, x, z, x, z + 1, isLod, 4, 0.75f * liqLight);
                        if (px > x + 1) drawFluidSide(blocks, liqLvl, id, topH, y, x + 1, z, x + 1, z + 1, x + 1, z, isLod, 5, 0.75f * liqLight);
                        continue;
                    }

                    if ((id >= 40 && id <= 52) || (id >= 64 && id <= 69)) {
                        if (!isLod) {
                            int rot = (liqLvl != null && wIdx >= 0 && wIdx < liqLvl.length) ? (liqLvl[wIdx] & 3) : 0;
                            drawSpecialBlock(blocks, id, x, y, z, rot, liveDayLight);
                        }
                        continue;
                    }

                    boolean isInner = yInner && zInner && (x > 0 && x < W - 1);

                    if (checkTopFace && (isInner ? isTransparentOrSpecial(blocks[wIdx + strideY]) : (getBlk(blocks, x, y + 1, z) == 0))) {
                        if (!isLod) {
                            if (nearGreedyStamp[gIdx] != gStamp) {
                                if (distSq > 6.25f && id != 8 && id != 16 && id != 19 && id != 20 && !(id >= 33 && id <= 39) && !(id >= 70 && id <= 73)) {
                                    int runW = 1;
                                    while (runW < 4 && x + runW <= x1 && nearGreedyStamp[gIdx + runW] != gStamp && canMergeNearTop(blocks, x + runW, y, z, id, texDistSq)) runW++;
                                    int runD = 1;
                                    boolean canGrowZ = true;
                                    while (runD < 4 && z + runD <= z1 && canGrowZ) {
                                        int rowOff = (z + runD - z0) * spanW + (x - x0);
                                        for (int kx = 0; kx < runW; kx++) {
                                            if (nearGreedyStamp[rowOff + kx] == gStamp || !canMergeNearTop(blocks, x + kx, y, z + runD, id, texDistSq)) { canGrowZ = false; break; }
                                        }
                                        if (canGrowZ) runD++;
                                    }
                                    markStamp(nearGreedyStamp, gStamp, x0, z0, spanW, x, z, runW, runD);
                                    drawFaceTexInternal(x, y + 1, z + runD, x + runW, y + 1, z + runD, x + runW, y + 1, z, x, y + 1, z, getFacePixels(id, 0), 0, liveDayLight, 0, runW * 8f, runD * 8f, true);
                                } else {
                                    drawFaceTex(x, y + 1, z + 1, x + 1, y + 1, z + 1, x + 1, y + 1, z, x, y + 1, z, getFacePixels(id, 0), liveDayLight, true);
                                }
                            }
                        } else if (lodGreedyStamp[gIdx] != gStamp) {
                            int runW = 1;
                            while (x + runW <= x1 && lodGreedyStamp[gIdx + runW] != gStamp && canMergeLodTop(blocks, x + runW, y, z, tb, texDistSq)) runW++;
                            int runD = 1;
                            boolean canGrowZ = true;
                            while (z + runD <= z1 && canGrowZ) {
                                int rowOff = (z + runD - z0) * spanW + (x - x0);
                                for (int kx = 0; kx < runW; kx++) {
                                    if (lodGreedyStamp[rowOff + kx] == gStamp || !canMergeLodTop(blocks, x + kx, y, z + runD, tb, texDistSq)) { canGrowZ = false; break; }
                                }
                                if (canGrowZ) runD++;
                            }
                            markStamp(lodGreedyStamp, gStamp, x0, z0, spanW, x, z, runW, runD);
                            drawFaceLod(x, y + 1, z + runD, x + runW, y + 1, z + runD, x + runW, y + 1, z, x, y + 1, z, lodLitRGB[tb][0], true);
                        }
                    }

                    if (checkBotFace && (isInner ? isTransparentOrSpecial(blocks[wIdx - strideY]) : (getBlk(blocks, x, y - 1, z) == 0))) {
                        if (isLod) drawFaceLod(x, y, z, x + 1, y, z, x + 1, y, z + 1, x, y, z + 1, lodLitRGB[tb][1], true);
                        else drawFaceTex(x, y, z, x + 1, y, z, x + 1, y, z + 1, x, y, z + 1, getFacePixels(id, 1), 0.55f * liveDayLight, true);
                    }
                    if (pz < z && (isInner ? isTransparentOrSpecial(blocks[wIdx - W]) : (getBlk(blocks, x, y, z - 1) == 0))) {
                        if (isLod) drawFaceLod(x + 1, y + 1, z, x + 1, y, z, x, y, z, x, y + 1, z, lodLitRGB[tb][2], true);
                        else drawFaceTexInternal(x + 1, y + 1, z, x + 1, y, z, x, y, z, x, y + 1, z, getFacePixels(id, 2), 2, 0.82f * liveDayLight, 0, 8f, 8f, true);
                    }
                    if (pz > z + 1 && (isInner ? isTransparentOrSpecial(blocks[wIdx + W]) : (getBlk(blocks, x, y, z + 1) == 0))) {
                        if (isLod) drawFaceLod(x, y + 1, z + 1, x, y, z + 1, x + 1, y, z + 1, x + 1, y + 1, z + 1, lodLitRGB[tb][3], true);
                        else drawFaceTexInternal(x, y + 1, z + 1, x, y, z + 1, x + 1, y, z + 1, x + 1, y + 1, z + 1, getFacePixels(id, 3), 2, 0.82f * liveDayLight, 0, 8f, 8f, true);
                    }
                    if (px < x && (isInner ? isTransparentOrSpecial(blocks[wIdx - 1]) : (getBlk(blocks, x - 1, y, z) == 0))) {
                        if (isLod) drawFaceLod(x, y + 1, z, x, y, z, x, y, z + 1, x, y + 1, z + 1, lodLitRGB[tb][4], true);
                        else drawFaceTexInternal(x, y + 1, z, x, y, z, x, y, z + 1, x, y + 1, z + 1, getFacePixels(id, 4), 2, 0.72f * liveDayLight, 0, 8f, 8f, true);
                    }
                    if (px > x + 1 && (isInner ? isTransparentOrSpecial(blocks[wIdx + 1]) : (getBlk(blocks, x + 1, y, z) == 0))) {
                        if (isLod) drawFaceLod(x + 1, y + 1, z + 1, x + 1, y, z + 1, x + 1, y, z, x + 1, y + 1, z, lodLitRGB[tb][5], true);
                        else drawFaceTexInternal(x + 1, y + 1, z + 1, x + 1, y, z + 1, x + 1, y, z, x + 1, y + 1, z, getFacePixels(id, 5), 2, 0.72f * liveDayLight, 0, 8f, 8f, true);
                    }
                }
            }
        }

        if (hitX != -1) drawBlockOutline(hitX, hitY, hitZ);

        int maxRSq = maxR * maxR;
        int dragonMaxRSq = 48 * 48;
        int mobCount = mobs.size();
        for (int i = 0; i < mobCount; i++) {
            Mob m = (Mob) mobs.elementAt(i);
            float mdx = m.x - px, mdz = m.z - pz;
            float mBackLim = (m.type == Mob.TYPE_DRAGON) ? -4.5f : backLimit;
            if (mdx * lookX + mdz * lookZ < mBackLim) continue;
            float mdSq = mdx * mdx + mdz * mdz;
            int limSq = (m.type == Mob.TYPE_DRAGON && dragonMaxRSq > maxRSq) ? dragonMaxRSq : maxRSq;
            if (mdSq <= limSq) {
                drawMob(m, mdSq > texDistSq, liveDayLight);
                if (m.type == Mob.TYPE_DRAGON && m.hp > 0) {
                    Mob nearC = null;
                    float nearDSq = 999999f;
                    for (int j = 0; j < mobCount; j++) {
                        Mob cm = (Mob) mobs.elementAt(j);
                        if (cm.type == Mob.TYPE_CRYSTAL) {
                            float cdx = cm.x - m.x, cdz = cm.z - m.z;
                            float cdSq = cdx * cdx + cdz * cdz;
                            if (cdSq < nearDSq) { nearDSq = cdSq; nearC = cm; }
                        }
                    }
                    if (nearC != null) {
                        transformAndDrawLine(nearC.x, nearC.y + 0.5f, nearC.z, m.x, m.y + m.height * 0.5f, m.z, 0xFFE040FB);
                    }
                }
            }
        }

        for (int i = 0; i < drops.size(); i++) drawDropSprite((Mob) drops.elementAt(i), liveDayLight);

        for (int i = 0; i < arrows.size(); i++) {
            Mob a = (Mob) arrows.elementAt(i);
            transformAndDrawLine(a.x, a.y, a.z, a.x - a.vx * 1.4f, a.y - a.vy * 1.4f, a.z - a.vz * 1.4f, ALPHA_MASK);
        }

        int rowStart = frameIl ? (ilParity * sw) : 0;
        int rowStep = frameIl ? (sw << 1) : sw;
        if (headInWater) {
            for (int row = rowStart; row < bufLen; row += rowStep) {
                int end = row + sw;
                for (int i = row; i < end; i++) {
                    int c = screenBuf[i];
                    int r = ((c >> 16) & 0xFF) >> 2;
                    int gr = ((c >> 8) & 0xFF) >> 1;
                    int b = (((c & 0xFF) * 3) >> 2) + 64;
                    if (b > 255) b = 255;
                    screenBuf[i] = ALPHA_MASK | (r << 16) | (gr << 8) | b;
                }
            }
        }

        if (portalTicks > 0) {
            int pProg = (portalTicks > 100) ? 100 : portalTicks;
            int alpha = (pProg * 240) / 100;
            int invA = 256 - alpha;
            int pulse = (int) (Math.sin(portalTicks * 0.35f) * 18);
            int pR = (portalType == 69) ? (18 + (pulse >> 1)) : (162 + pulse);
            int pG = (portalType == 69) ? (10 + (pulse >> 2)) : 20;
            int pB = (portalType == 69) ? (48 + pulse) : (224 + (pulse >> 1));
            if (pR < 0) pR = 0; else if (pR > 255) pR = 255;
            if (pG < 0) pG = 0; else if (pG > 255) pG = 255;
            if (pB < 0) pB = 0; else if (pB > 255) pB = 255;
            int prA = pR * alpha, pgA = pG * alpha, pbA = pB * alpha;
            for (int row = rowStart; row < bufLen; row += rowStep) {
                int end = row + sw;
                for (int i = row; i < end; i++) {
                    int c = screenBuf[i];
                    int r = ((((c >> 16) & 0xFF) * invA) + prA) >> 8;
                    int gr = ((((c >> 8) & 0xFF) * invA) + pgA) >> 8;
                    int b = (((c & 0xFF) * invA) + pbA) >> 8;
                    screenBuf[i] = ALPHA_MASK | (r << 16) | (gr << 8) | b;
                }
            }
        }

        if (resScale == 100) {
            fullBuf = null;
            g.drawRGB(smallBuf, 0, fullW, 0, 0, fullW, fullH, false);
        } else {
            if (fullBuf == null || fullBuf.length != fullW * fullH) fullBuf = new int[fullW * fullH];
            upscale(smallBuf, sw, sh, fullBuf, fullW, fullH, resScale);
            g.drawRGB(fullBuf, 0, fullW, 0, 0, fullW, fullH, false);
        }
    }

    private boolean canMergeNearTop(byte[] blocks, int x, int y, int z, byte targetId, int texDistSq) {
        if (blocks[(y * WorldGen.D + z) * WorldGen.W + x] != targetId || getBlk(blocks, x, y + 1, z) != 0) return false;
        float dx = (x + 0.5f) - camX, dz = (z + 0.5f) - camZ;
        float dSq = dx * dx + dz * dz;
        return dSq > 6.25f && dSq <= texDistSq;
    }

    private int getSpawnerMobType(int x, int y, int z) {
        if (currentSpawners != null) {
            for (int i = 0; i < currentSpawners.size(); i++) {
                int[] sp = (int[]) currentSpawners.elementAt(i);
                if (sp[0] == x && sp[1] == y && sp[2] == z) return sp[3];
            }
        }
        return Mob.TYPE_BLAZE;
    }

    private void drawMiniMobInSpawner(int mobType, float mx, float my, float mz, float angle) {
        if (mobType < 0 || mobType >= 10) mobType = Mob.TYPE_BLAZE;
        float hw = SPAWNER_DIM[mobType * 2] * 0.01f;
        float hh = SPAWNER_DIM[mobType * 2 + 1] * 0.01f;
        float s = (float) Math.sin(angle), c = (float) Math.cos(angle);
        float rx1 = -hw * c + hw * s, rz1 = -hw * s - hw * c;
        float rx2 =  hw * c + hw * s, rz2 =  hw * s - hw * c;
        float rx3 =  hw * c - hw * s, rz3 =  hw * s + hw * c;
        float rx4 = -hw * c - hw * s, rz4 = -hw * s + hw * c;
        int[][] mt = mobTexRGB[mobType];
        drawFaceTexAlpha(mx + rx1, my + hh, mz + rz1, mx + rx2, my + hh, mz + rz2, mx + rx2, my, mz + rz2, mx + rx1, my, mz + rz1, mt[2], 1.0f, true);
        drawFaceTexAlpha(mx + rx3, my + hh, mz + rz3, mx + rx4, my + hh, mz + rz4, mx + rx4, my, mz + rz4, mx + rx3, my, mz + rz3, mt[3], 0.9f, true);
        drawFaceTexAlpha(mx + rx4, my + hh, mz + rz4, mx + rx1, my + hh, mz + rz1, mx + rx1, my, mz + rz1, mx + rx4, my, mz + rz4, mt[1], 0.85f, true);
        drawFaceTexAlpha(mx + rx2, my + hh, mz + rz2, mx + rx3, my + hh, mz + rz3, mx + rx3, my, mz + rz3, mx + rx2, my, mz + rz2, mt[1], 0.85f, true);
        drawFaceTexAlpha(mx + rx4, my + hh, mz + rz4, mx + rx3, my + hh, mz + rz3, mx + rx2, my + hh, mz + rz2, mx + rx1, my + hh, mz + rz1, mt[0], 1.0f, true);
    }

    private void drawMob(Mob m, boolean isLod, float light) {
        float hwFront = m.frontWidth * 0.5f, hwBack = m.width * 0.5f, hd = m.depth * 0.5f, h = m.height;
        if (m.type == Mob.TYPE_MAGMA) {
            float sy = 1f, sxz = 1f;
            if (!m.onGround) {
                if (m.vy > 0.05f) { sy = 1.18f; sxz = 0.90f; }
                else if (m.vy < -0.10f) { sy = 1.08f; sxz = 0.95f; }
            } else if (m.jumpCooldown > 0 && m.jumpCooldown <= 4) {
                sy = 0.78f; sxz = 1.13f;
            }
            h *= sy; hwFront *= sxz; hwBack *= sxz; hd *= sxz;
        }
        float sM = (float) Math.sin(m.yaw), cM = (float) Math.cos(m.yaw);
        float hcf = hwFront * cM, hsf = hwFront * sM;
        float hcb = hwBack * cM, hsb = hwBack * sM;
        float dc = hd * cM, ds = hd * sM;
        float mx = m.x, my = m.y, mz = m.z;

        mWx[0] = mx - hcf + ds; mWy[0] = my;     mWz[0] = mz + hsf + dc;
        mWx[1] = mx + hcf + ds; mWy[1] = my;     mWz[1] = mz - hsf + dc;
        mWx[2] = mx + hcb - ds; mWy[2] = my;     mWz[2] = mz - hsb - dc;
        mWx[3] = mx - hcb - ds; mWy[3] = my;     mWz[3] = mz + hsb - dc;
        for (int i = 0; i < 4; i++) {
            mWx[i + 4] = mWx[i]; mWy[i + 4] = my + h; mWz[i + 4] = mWz[i];
        }

        boolean isHurt = m.hurtTicks > 0;
        int lastSlot = -1;
        for (int f = 0; f < 6; f++) {
            int i0 = MOB_FIDX[f][0], i1 = MOB_FIDX[f][1], i2 = MOB_FIDX[f][2], i3 = MOB_FIDX[f][3];
            float sh = MOB_FSHADE[f] * light;
            int slot = MOB_TEX_SLOT[f];
            if (isLod) {
                int c = isHurt ? 0xFFFF3333 : mobTexRGB[m.type][slot][27];
                drawFaceLod(mWx[i0], mWy[i0], mWz[i0], mWx[i1], mWy[i1], mWz[i1],
                            mWx[i2], mWy[i2], mWz[i2], mWx[i3], mWy[i3], mWz[i3],
                            shadeRGB(c, (int) (sh * 256)), true);
            } else {
                int[] srcTex = mobTexRGB[m.type][slot];
                int[] tex = srcTex;
                if (f == 5) {
                    tex = mobTmpTex;
                    if (isHurt && lastSlot == slot) {
                        for (int ty = 0; ty < 8; ty++) {
                            int row = ty << 3;
                            for (int tx = 0; tx < 4; tx++) {
                                int tmp = tex[row + tx];
                                tex[row + tx] = tex[row + (7 - tx)];
                                tex[row + (7 - tx)] = tmp;
                            }
                        }
                    } else {
                        for (int ty = 0; ty < 8; ty++) {
                            int row = ty << 3;
                            for (int tx = 0; tx < 8; tx++) {
                                int c = srcTex[row + (7 - tx)];
                                tex[row + tx] = isHurt ? tintHurt(c) : c;
                            }
                        }
                    }
                    lastSlot = -1;
                } else if (isHurt) {
                    if (slot != lastSlot) {
                        for (int i = 0; i < 64; i++) mobTmpTex[i] = tintHurt(srcTex[i]);
                        lastSlot = slot;
                    }
                    tex = mobTmpTex;
                }
                drawFaceTexInternal(mWx[i0], mWy[i0], mWz[i0], mWx[i1], mWy[i1], mWz[i1],
                                    mWx[i2], mWy[i2], mWz[i2], mWx[i3], mWy[i3], mWz[i3],
                                    tex, (f >= 2) ? 2 : 0, sh, 0, 8f, 8f, true);
            }
        }
    }

    private void upscale(int[] src, int rw, int rh, int[] dst, int fw, int fh, int scale) {
        if (scale == 50 || scale == 25) {
            int shift = (scale == 50) ? 1 : 2;
            int factor = 1 << shift;
            int maxFillX = rw << shift;
            if (maxFillX > fw) maxFillX = fw;
            for (int sy = 0; sy < rh; sy++) {
                int fy0 = sy << shift;
                if (fy0 >= fh) break;
                int srcRow = sy * rw, dstRow = fy0 * fw, fx = 0;
                for (int sx = 0; sx < rw && fx < fw; sx++) {
                    int c = src[srcRow + sx];
                    for (int k = 0; k < factor && fx < fw; k++) dst[dstRow + fx++] = c;
                }
                if (maxFillX < fw) {
                    int lastC = dst[dstRow + maxFillX - 1];
                    while (fx < fw) dst[dstRow + fx++] = lastC;
                }
                for (int r = 1; r < factor && fy0 + r < fh; r++) {
                    System.arraycopy(dst, dstRow, dst, dstRow + r * fw, fw);
                }
            }
            int lastValidY = (rh << shift) - 1;
            if (lastValidY < fh - 1) {
                int srcOff = lastValidY * fw;
                for (int fy = lastValidY + 1; fy < fh; fy++) System.arraycopy(dst, srcOff, dst, fy * fw, fw);
            }
            return;
        }
        for (int fy = 0; fy < fh; fy++) {
            int srcRow = ((fy * rh) / fh) * rw, dstRow = fy * fw;
            for (int fx = 0; fx < fw; fx++) dst[dstRow + fx] = src[srcRow + (fx * rw) / fw];
        }
    }

    private void drawBlockOutline(int bx, int by, int bz) {
        float e = 0.004f;
        float x0 = bx - e - camX, y0 = by - e - camY, z0 = bz - e - camZ;
        float x1 = bx + 1 + e - camX, y1 = by + 1 + e - camY, z1 = bz + 1 + e - camZ;
        for (int i = 0; i < 8; i++) {
            float dx = ((i == 1 || i == 2 || i == 5 || i == 6) ? x1 : x0);
            float dy = (((i & 2) != 0) ? y1 : y0);
            float dz = (((i & 4) != 0) ? z1 : z0);
            float tz1 = dx * camSinY + dz * camCosY;
            oRx[i] = dx * camCosY - dz * camSinY;
            oRy[i] = dy * camCosP + tz1 * camSinP;
            oRz[i] = -dy * camSinP + tz1 * camCosP;
        }
        for (int i = 0; i < 12; i++) {
            int a = OUTLINE_E0[i], b = OUTLINE_E1[i];
            drawLine3DColor(oRx[a], oRy[a], oRz[a], oRx[b], oRy[b], oRz[b], ALPHA_MASK);
        }
    }

    private void transformAndDrawLine(float wx0, float wy0, float wz0, float wx1, float wy1, float wz1, int color) {
        float dx0 = wx0 - camX, dy0 = wy0 - camY, dz0 = wz0 - camZ;
        float rz0t = dx0 * camSinY + dz0 * camCosY;
        float dx1 = wx1 - camX, dy1 = wy1 - camY, dz1 = wz1 - camZ;
        float rz1t = dx1 * camSinY + dz1 * camCosY;
        drawLine3DColor(dx0 * camCosY - dz0 * camSinY, dy0 * camCosP + rz0t * camSinP, -dy0 * camSinP + rz0t * camCosP,
                        dx1 * camCosY - dz1 * camSinY, dy1 * camCosP + rz1t * camSinP, -dy1 * camSinP + rz1t * camCosP, color);
    }

    private void drawLine3DColor(float x0, float y0, float z0, float x1, float y1, float z1, int color) {
        float nearZ = 0.15f;
        if (z0 < nearZ && z1 < nearZ) return;
        if (z0 < nearZ) {
            float t = (nearZ - z0) / (z1 - z0);
            x0 += (x1 - x0) * t; y0 += (y1 - y0) * t; z0 = nearZ;
        } else if (z1 < nearZ) {
            float t = (nearZ - z1) / (z0 - z1);
            x1 += (x0 - x1) * t; y1 += (y0 - y1) * t; z1 = nearZ;
        }
        float iz0 = 1.0f / z0, iz1 = 1.0f / z1;
        int sx0 = (int) (sw * 0.5f + x0 * camFov * iz0);
        int sy0 = (int) (sh * 0.5f - y0 * camFov * iz0);
        int sx1 = (int) (sw * 0.5f + x1 * camFov * iz1);
        int sy1 = (int) (sh * 0.5f - y1 * camFov * iz1);

        int dx = sx1 - sx0, dy = sy1 - sy0;
        int adx = dx < 0 ? -dx : dx, ady = dy < 0 ? -dy : dy;
        int steps = adx > ady ? adx : ady;
        if (steps == 0) return;
        if (steps > 400) steps = 400;

        int iz0Fp = (int) (iz0 * INV_Z_SCALE), iz1Fp = (int) (iz1 * INV_Z_SCALE);
        int xFp = sx0 << 12, yFp = sy0 << 12;
        int dxFp = (dx << 12) / steps, dyFp = (dy << 12) / steps;
        int dizFp = (iz1Fp - iz0Fp) / steps, izFp = iz0Fp;
        for (int s = 0; s <= steps; s++) {
            int px = xFp >> 12, py = yFp >> 12;
            if (px >= 0 && px < sw && py >= 0 && py < sh && (!frameIl || ((py & 1) == ilParity))) {
                int idx = py * sw + px;
                if (izFp + 134217 >= invZBuf[idx]) screenBuf[idx] = color;
            }
            xFp += dxFp; yFp += dyFp; izFp += dizFp;
        }
    }

    private boolean canMergeLodTop(byte[] blocks, int x, int y, int z, int targetTb, int texDistSq) {
        byte id = blocks[(y * WorldGen.D + z) * WorldGen.W + x];
        if (isTransparentOrSpecial(id) || getTexBlock(id) != targetTb || getBlk(blocks, x, y + 1, z) != 0) return false;
        float dx = (x + 0.5f) - camX, dz = (z + 0.5f) - camZ;
        return (dx * dx + dz * dz) > texDistSq;
    }

    private void drawDropSprite(Mob d, float light) {
        boolean flyingEye = d.isFlyingEye;
        float bob = flyingEye ? 0f : (float) Math.sin(d.ageTicks * 0.2f) * 0.06f;
        float dx = d.x - camX, dy = (d.y + (flyingEye ? 0f : 0.22f) + bob) - camY, dz = d.z - camZ;
        float rx = dx * camCosY - dz * camSinY;
        float rz1 = dx * camSinY + dz * camCosY;
        float ry = dy * camCosP + rz1 * camSinP;
        float rz = -dy * camSinP + rz1 * camCosP;
        if (rz <= 0.2f) return;

        float invZ = 1.0f / rz;
        int invZFp = (int) (invZ * INV_Z_SCALE);
        int cxScr = (int) (sw * 0.5f + rx * camFov * invZ);
        int cyScr = (int) (sh * 0.5f - ry * camFov * invZ);
        int size = (int) ((flyingEye ? 0.44f : 0.34f) * camFov * invZ);
        if (flyingEye) {
            if (size < 4) size = 4;
        } else if (size < 3) return;
        if (size > 80) size = 80;

        int x0 = cxScr - size / 2, y0 = cyScr - size / 2;
        int minX = Math.max(0, x0), maxX = Math.min(sw - 1, x0 + size);
        int minY = Math.max(0, y0), maxY = Math.min(sh - 1, y0 + size);
        if (frameIl && ((minY & 1) != ilParity)) minY++;
        if (minX >= maxX || minY >= maxY) return;

        boolean isItem = (d.itemId >= ITEM_START);
        boolean alphaDrop = isItem || isAlphaBlock(d.itemId);
        int[] tex;
        if (isItem) {
            int idx = d.itemId - ITEM_START;
            if (idx < 0 || idx >= ITEM_COUNT) return;
            tex = itemTexRGB[idx][0];
        } else {
            tex = texRGB[d.itemId][getIconFace(d.itemId)];
        }
        int shInt = flyingEye ? 256 : (int) (light * 256);
        int stepFp = (8 << 12) / size;
        int vFp = (minY - y0) * stepFp;
        int uStartFp = (minX - x0) * stepFp;
        int yStep = frameIl ? 2 : 1;
        int vStepFp = frameIl ? (stepFp << 1) : stepFp;

        if (shInt >= 256 && !alphaDrop) {
            for (int py = minY; py < maxY; py += yStep) {
                int row = py * sw, tvOff = ((vFp >> 12) & 7) << 3, uFp = uStartFp;
                for (int px = minX; px < maxX; px++) {
                    int idx = row + px;
                    if (invZFp > invZBuf[idx]) {
                        invZBuf[idx] = invZFp;
                        screenBuf[idx] = ALPHA_MASK | tex[tvOff | ((uFp >> 12) & 7)];
                    }
                    uFp += stepFp;
                }
                vFp += vStepFp;
            }
            return;
        }
        for (int py = minY; py < maxY; py += yStep) {
            int row = py * sw, tvOff = ((vFp >> 12) & 7) << 3, uFp = uStartFp;
            for (int px = minX; px < maxX; px++) {
                int idx = row + px;
                if (flyingEye || invZFp > invZBuf[idx]) {
                    int c = tex[tvOff | ((uFp >> 12) & 7)];
                    if (alphaDrop && (c & 0x00FFFFFF) == 0) {
                        uFp += stepFp;
                        continue;
                    }
                    if (invZFp > invZBuf[idx]) invZBuf[idx] = invZFp;
                    screenBuf[idx] = (shInt >= 256) ? (ALPHA_MASK | c) : shadeRGB(c, shInt);
                }
                uFp += stepFp;
            }
            vFp += vStepFp;
        }
    }

    private byte getBlk(byte[] blocks, int x, int y, int z) {
        if (!WorldGen.inBounds(x, y, z)) return 0;
        byte b = blocks[(y * WorldGen.D + z) * WorldGen.W + x];
        return isTransparentOrSpecial(b) ? 0 : b;
    }

    private byte getRawBlk(byte[] blocks, int x, int y, int z) {
        if (!WorldGen.inBounds(x, y, z)) return 0;
        return blocks[(y * WorldGen.D + z) * WorldGen.W + x];
    }

    private float getFluidTopH(byte[] blocks, byte[] liqLvl, int x, int y, int z, byte id) {
        if (getRawBlk(blocks, x, y + 1, z) == id) return 1.0f;
        int idx = (y * WorldGen.D + z) * WorldGen.W + x;
        int lvl = (liqLvl != null && idx >= 0 && idx < liqLvl.length) ? (liqLvl[idx] & 0xFF) : 0;
        return (lvl == 0) ? 0.88f : Math.max(0.14f, 0.85f - lvl * 0.10f);
    }

    private int projectQuad(float x0, float y0, float z0, float x1, float y1, float z1,
                            float x2, float y2, float z2, float x3, float y3, float z3, boolean withUV) {
        qwx[0] = x0; qwy[0] = y0; qwz[0] = z0;
        qwx[1] = x1; qwy[1] = y1; qwz[1] = z1;
        qwx[2] = x2; qwy[2] = y2; qwz[2] = z2;
        qwx[3] = x3; qwy[3] = y3; qwz[3] = z3;
        for (int i = 0; i < 4; i++) {
            float dx = qwx[i] - camX, dy = qwy[i] - camY, dz = qwz[i] - camZ;
            float rx = dx * camCosY - dz * camSinY, rz1 = dx * camSinY + dz * camCosY;
            cx[i] = rx; cy[i] = dy * camCosP + rz1 * camSinP; cz[i] = -dy * camSinP + rz1 * camCosP;
        }
        int n = clipNear(4, 0.15f, withUV);
        if (n < 3) return 0;
        float halfW = sw * 0.5f, halfH = sh * 0.5f;
        for (int i = 0; i < n; i++) {
            float inv = 1.0f / nz[i];
            qIz[i] = (int) (inv * INV_Z_SCALE);
            if (withUV) {
                qUz[i] = (int) (nu[i] * inv * UV_SCALE);
                qVz[i] = (int) (nv[i] * inv * UV_SCALE);
            }
            qsX[i] = halfW + nx[i] * camFov * inv;
            qsY[i] = halfH - ny[i] * camFov * inv;
        }
        return n;
    }

    private void drawFaceLod(float x0, float y0, float z0, float x1, float y1, float z1,
                             float x2, float y2, float z2, float x3, float y3, float z3,
                             int solidColor, boolean cullBackface) {
        int n = projectQuad(x0, y0, z0, x1, y1, z1, x2, y2, z2, x3, y3, z3, false);
        for (int i = 1; i < n - 1; i++) {
            drawTriSolid(qsX[0], qsY[0], qIz[0], qsX[i], qsY[i], qIz[i], qsX[i + 1], qsY[i + 1], qIz[i + 1], solidColor, cullBackface);
        }
    }

    private void drawFaceTex(float x0, float y0, float z0, float x1, float y1, float z1,
                             float x2, float y2, float z2, float x3, float y3, float z3,
                             int[] tex, float shade, boolean cullBackface) {
        drawFaceTexInternal(x0, y0, z0, x1, y1, z1, x2, y2, z2, x3, y3, z3, tex, 0, shade, 0, 8f, 8f, cullBackface);
    }

    private void drawFaceTexAlpha(float x0, float y0, float z0, float x1, float y1, float z1,
                                  float x2, float y2, float z2, float x3, float y3, float z3,
                                  int[] tex, float shade, boolean cullBackface) {
        drawFaceTexInternal(x0, y0, z0, x1, y1, z1, x2, y2, z2, x3, y3, z3, tex, 0, shade, 1, 8f, 8f, cullBackface);
    }

    private void drawFaceTexInternal(float x0, float y0, float z0, float x1, float y1, float z1,
                                     float x2, float y2, float z2, float x3, float y3, float z3,
                                     int[] tex, int uvMode, float shade, int alphaMode, float maxU, float maxV,
                                     boolean cullBackface) {
        if (uvMode == 2) {
            cu[0] = 0f;   cv[0] = 0f;
            cu[1] = 0f;   cv[1] = maxV;
            cu[2] = maxU; cv[2] = maxV;
            cu[3] = maxU; cv[3] = 0f;
        } else {
            cu[0] = 0f;   cv[0] = 0f;
            cu[1] = maxU; cv[1] = 0f;
            cu[2] = maxU; cv[2] = maxV;
            cu[3] = 0f;   cv[3] = maxV;
        }
        int n = projectQuad(x0, y0, z0, x1, y1, z1, x2, y2, z2, x3, y3, z3, true);
        for (int i = 1; i < n - 1; i++) {
            drawTriTex(qsX[0], qsY[0], qIz[0], qUz[0], qVz[0],
                       qsX[i], qsY[i], qIz[i], qUz[i], qVz[i],
                       qsX[i + 1], qsY[i + 1], qIz[i + 1], qUz[i + 1], qVz[i + 1], tex, shade, alphaMode, cullBackface);
        }
    }

    private int clipNear(int count, float nearZ, boolean withUV) {
        int out = 0;
        for (int i = 0; i < count; i++) {
            int j = (i + 1 == count) ? 0 : (i + 1);
            boolean inI = cz[i] >= nearZ, inJ = cz[j] >= nearZ;
            if (inI) {
                nx[out] = cx[i]; ny[out] = cy[i]; nz[out] = cz[i];
                if (withUV) { nu[out] = cu[i]; nv[out] = cv[i]; }
                out++;
            }
            if (inI != inJ) {
                float t = (nearZ - cz[i]) / (cz[j] - cz[i]);
                nx[out] = cx[i] + (cx[j] - cx[i]) * t;
                ny[out] = cy[i] + (cy[j] - cy[i]) * t;
                nz[out] = nearZ;
                if (withUV) { nu[out] = cu[i] + (cu[j] - cu[i]) * t; nv[out] = cv[i] + (cv[j] - cv[i]) * t; }
                out++;
            }
        }
        return out;
    }

    private void drawTriSolid(float x0, float y0, int iz0,
                              float x1, float y1, int iz1,
                              float x2, float y2, int iz2, int solidColor, boolean cullBackface) {
        float dx1 = x1 - x0, dy1 = y1 - y0, dx2 = x2 - x0, dy2 = y2 - y0;
        float area = dx1 * dy2 - dy1 * dx2;
        if (cullBackface ? (area <= 0.5f) : (area < 0.5f && area > -0.5f)) return;
        float invArea = 1.0f / area;

        float d1iz = (float) (iz1 - iz0), d2iz = (float) (iz2 - iz0);
        float dizDxF = (d1iz * dy2 - d2iz * dy1) * invArea;
        float dizDyF = (d2iz * dx1 - d1iz * dx2) * invArea;
        int dizDx = (int) dizDxF;
        float rx0 = x0, ry0 = y0;
        int rIz0 = iz0;

        float t;
        if (y0 > y1) { t = x0; x0 = x1; x1 = t; t = y0; y0 = y1; y1 = t; }
        if (y1 > y2) { t = x1; x1 = x2; x2 = t; t = y1; y1 = y2; y2 = t; }
        if (y0 > y1) { t = x0; x0 = x1; x1 = t; t = y0; y0 = y1; y1 = t; }

        int yStart = (int) Math.ceil(y0 - 0.5f);
        int yEnd = (int) Math.ceil(y2 - 0.5f) - 1;
        if (yStart < 0) yStart = 0;
        if (yEnd >= sh) yEnd = sh - 1;
        if (frameIl && ((yStart & 1) != ilParity)) yStart++;
        if (yStart > yEnd) return;

        float dy02 = y2 - y0;
        if (dy02 < 0.0001f) return;
        float dxLong = (x2 - x0) / dy02;
        float dy01 = y1 - y0, dxTop = (dy01 > 0.0001f) ? ((x1 - x0) / dy01) : 0f;
        float dy12 = y2 - y1, dxBot = (dy12 > 0.0001f) ? ((x2 - x1) / dy12) : 0f;

        int yStep = frameIl ? 2 : 1;
        for (int scrY = yStart; scrY <= yEnd; scrY += yStep) {
            float py = scrY + 0.5f;
            float xa = x0 + (py - y0) * dxLong;
            float xb = (py < y1) ? (x0 + (py - y0) * dxTop) : (x1 + (py - y1) * dxBot);
            if (xa > xb) { t = xa; xa = xb; xb = t; }
            if (xa < 0f) xa = 0f;
            if (xb > sw) xb = sw;
            int xStart = (int) (xa + 0.49999f), xEnd = (int) (xb + 0.49999f) - 1;
            if (xStart > xEnd) continue;
            if (xEnd >= sw) xEnd = sw - 1;

            int iz = rIz0 + (int) (((xStart + 0.5f) - rx0) * dizDxF + (py - ry0) * dizDyF);
            int idx = scrY * sw + xStart, endIdx = scrY * sw + xEnd;
            while (idx <= endIdx) {
                if (iz > invZBuf[idx]) {
                    invZBuf[idx] = iz;
                    screenBuf[idx] = solidColor;
                }
                iz += dizDx;
                idx++;
            }
        }
    }

    private void drawTriTex(float x0, float y0, int iz0, int uz0, int vz0,
                            float x1, float y1, int iz1, int uz1, int vz1,
                            float x2, float y2, int iz2, int uz2, int vz2,
                            int[] tex, float shade, int alphaMode, boolean cullBackface) {
        float dx1 = x1 - x0, dy1 = y1 - y0, dx2 = x2 - x0, dy2 = y2 - y0;
        float area = dx1 * dy2 - dy1 * dx2;
        if (cullBackface ? (area <= 0.5f) : (area < 0.5f && area > -0.5f)) return;
        float invArea = 1.0f / area;

        float d1iz = (float) (iz1 - iz0), d2iz = (float) (iz2 - iz0);
        float d1uz = (float) (uz1 - uz0), d2uz = (float) (uz2 - uz0);
        float d1vz = (float) (vz1 - vz0), d2vz = (float) (vz2 - vz0);

        float dizDxF = (d1iz * dy2 - d2iz * dy1) * invArea, dizDyF = (d2iz * dx1 - d1iz * dx2) * invArea;
        float duzDxF = (d1uz * dy2 - d2uz * dy1) * invArea, duzDyF = (d2uz * dx1 - d1uz * dx2) * invArea;
        float dvzDxF = (d1vz * dy2 - d2vz * dy1) * invArea, dvzDyF = (d2vz * dx1 - d1vz * dx2) * invArea;
        int dizDx = (int) dizDxF, duzDx = (int) duzDxF, dvzDx = (int) dvzDxF;
        float rx0 = x0, ry0 = y0;
        int rIz0 = iz0, rUz0 = uz0, rVz0 = vz0;
        int shInt = (int) (shade * 256);

        float t;
        if (y0 > y1) { t = x0; x0 = x1; x1 = t; t = y0; y0 = y1; y1 = t; }
        if (y1 > y2) { t = x1; x1 = x2; x2 = t; t = y1; y1 = y2; y2 = t; }
        if (y0 > y1) { t = x0; x0 = x1; x1 = t; t = y0; y0 = y1; y1 = t; }

        int yStart = (int) Math.ceil(y0 - 0.5f);
        int yEnd = (int) Math.ceil(y2 - 0.5f) - 1;
        if (yStart < 0) yStart = 0;
        if (yEnd >= sh) yEnd = sh - 1;
        if (frameIl && ((yStart & 1) != ilParity)) yStart++;
        if (yStart > yEnd) return;

        float dy02 = y2 - y0;
        if (dy02 < 0.0001f) return;
        float dxLong = (x2 - x0) / dy02;
        float dy01 = y1 - y0, dxTop = (dy01 > 0.0001f) ? ((x1 - x0) / dy01) : 0f;
        float dy12 = y2 - y1, dxBot = (dy12 > 0.0001f) ? ((x2 - x1) / dy12) : 0f;
        boolean fastOpaque = (alphaMode == 0 && shInt >= 256);

        int yStep = frameIl ? 2 : 1;
        for (int scrY = yStart; scrY <= yEnd; scrY += yStep) {
            float py = scrY + 0.5f;
            float xa = x0 + (py - y0) * dxLong;
            float xb = (py < y1) ? (x0 + (py - y0) * dxTop) : (x1 + (py - y1) * dxBot);
            if (xa > xb) { t = xa; xa = xb; xb = t; }
            if (xa < 0f) xa = 0f;
            if (xb > sw) xb = sw;
            int xStart = (int) (xa + 0.49999f), xEnd = (int) (xb + 0.49999f) - 1;
            if (xStart > xEnd) continue;
            if (xEnd >= sw) xEnd = sw - 1;

            float fdx = (xStart + 0.5f) - rx0, fdy = py - ry0;
            int iz = rIz0 + (int) (fdx * dizDxF + fdy * dizDyF);
            int uz = rUz0 + (int) (fdx * duzDxF + fdy * duzDyF);
            int vz = rVz0 + (int) (fdx * dvzDxF + fdy * dvzDyF);
            int idx = scrY * sw + xStart, rem = xEnd - xStart + 1;
            int den0 = iz >> 12;
            if (den0 < 1) den0 = 1;
            int u0 = (uz / den0) << 8, v0 = (vz / den0) << 8;

            while (rem > 0) {
                int stepCnt, spanPixels, nextIz, nextUz, nextVz, u1, v1, duStep, dvStep;
                if (rem == 1) {
                    stepCnt = 1; spanPixels = 1;
                    nextIz = iz; nextUz = uz; nextVz = vz;
                    u1 = u0; v1 = v0; duStep = 0; dvStep = 0;
                } else if (rem > 16) {
                    stepCnt = 16; spanPixels = 16;
                    nextIz = iz + (dizDx << 4); nextUz = uz + (duzDx << 4); nextVz = vz + (dvzDx << 4);
                    int den1 = nextIz >> 12;
                    if (den1 < 1) den1 = 1;
                    u1 = (nextUz / den1) << 8; v1 = (nextVz / den1) << 8;
                    duStep = (u1 - u0) >> 4; dvStep = (v1 - v0) >> 4;
                } else {
                    stepCnt = rem - 1; spanPixels = rem;
                    nextIz = iz + dizDx * stepCnt; nextUz = uz + duzDx * stepCnt; nextVz = vz + dvzDx * stepCnt;
                    int den1 = nextIz >> 12;
                    if (den1 < 1) den1 = 1;
                    u1 = (nextUz / den1) << 8; v1 = (nextVz / den1) << 8;
                    duStep = (u1 - u0) / stepCnt; dvStep = (v1 - v0) / stepCnt;
                }

                int curIz = iz, uFp = u0, vFp = v0;
                if (fastOpaque) {
                    for (int k = 0; k < spanPixels; k++) {
                        if (curIz > invZBuf[idx] && curIz > 16) {
                            invZBuf[idx] = curIz;
                            screenBuf[idx] = ALPHA_MASK | tex[((vFp >> 13) & 56) | ((uFp >> 16) & 7)];
                        }
                        uFp += duStep; vFp += dvStep; curIz += dizDx; idx++;
                    }
                } else {
                    for (int k = 0; k < spanPixels; k++) {
                        if (curIz > invZBuf[idx] && curIz > 16) {
                            int c = tex[((vFp >> 13) & 56) | ((uFp >> 16) & 7)];
                            if (alphaMode == 1 && (c & 0x00FFFFFF) == 0) {
                                uFp += duStep; vFp += dvStep; curIz += dizDx; idx++;
                                continue;
                            }
                            invZBuf[idx] = curIz;
                            screenBuf[idx] = (shInt >= 256) ? (ALPHA_MASK | c) : shadeRGB(c, shInt);
                        }
                        uFp += duStep; vFp += dvStep; curIz += dizDx; idx++;
                    }
                }
                rem -= spanPixels;
                u0 = u1; v0 = v1;
                iz = nextIz; uz = nextUz; vz = nextVz;
            }
        }
    }
}