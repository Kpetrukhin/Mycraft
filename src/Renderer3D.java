import javax.microedition.lcdui.*;
import java.util.Vector;

public class Renderer3D {
    public static final int MAX_BLOCK_ID = 69;
    public static final int ITEM_START = 101;
    public static final int ITEM_COUNT = 91;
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

    // Pre-allocated scratch buffers (zero GC allocations per frame/face)
    private float[] qwx = new float[4], qwy = new float[4], qwz = new float[4];
    private float[] qsX = new float[8], qsY = new float[8];
    private int[] qIz = new int[8], qUz = new int[8], qVz = new int[8];
    private float[] mWx = new float[8], mWy = new float[8], mWz = new float[8];
    private float[] oRx = new float[8], oRy = new float[8], oRz = new float[8];
    private int[] mobTmpTex = new int[64];

    private static final int[][] MOB_FIDX = {
        {4, 5, 6, 7}, {3, 2, 1, 0},
        {4, 5, 1, 0}, {6, 7, 3, 2},
        {7, 4, 0, 3}, {5, 6, 2, 1}
    };
    private static final int[] MOB_TEX_SLOT = {0, 0, 2, 3, 1, 1};
    private static final float[] MOB_FSHADE = {1.0f, 0.6f, 0.9f, 0.8f, 0.78f, 0.78f};
    private static final int[] OUTLINE_E0 = {0, 1, 2, 3, 4, 5, 6, 7, 0, 1, 2, 3};
    private static final int[] OUTLINE_E1 = {1, 2, 3, 0, 5, 6, 7, 4, 4, 5, 6, 7};

    public Renderer3D() {
        loadTextures();
    }

    public void forceLightUpdate() {
        lastLightBucket = -1;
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

    private void loadTextures() {
        try {
            Image img = Image.createImage("/blocks.png");
            int[][] map1to32 = {
                {0,0,0},
                // Ряд 1 (y = 0):
                {0,0,1},   // 1 Трава
                {8,0,1},   // 2 Земля
                {16,0,1},  // 3 Камень
                {24,0,1},  // 4 Дуб
                {32,0,1},  // 5 Листва дуба
                {40,0,1},  // 6 Берёза
                {48,0,1},  // 7 Листва берёзы
                {56,0,2},  // 8 Печка (лицо на 64,0)
                {0,24,1},  // 9 Алмазная руда
                {8,24,1},  // 10 Железная руда
                // Ряд 2 (y = 24):
                {16,24,1}, // 11 Угольная руда
                {24,24,1}, // 12 Булыжник
                {32,24,1}, // 13 Доски
                {40,24,1}, // 14 Песок
                {48,24,1}, // 15 Деревян. блок
                {56,24,2}, // 16 Верстак (лицо на 64,24)
                {72,0,1},  // 17 Железный блок
                {0,0,0},   // 18 Вода (загружается из blocksa.png)
                {72,24,2}, // 19 Сундук (лицо на 80,24)
                {56,0,2},  // 20 Печка (поворот)
                // Ряд 3 (y = 48):
                {80,0,1},  // 21 Гравий
                {0,48,1},  // 22 Кирпичи
                {8,48,1},  // 23 Глина
                {16,48,1}, // 24 Алмазный блок
                {24,48,1}, // 25 Сухая пашня
                {32,48,1}, // 26 Мокрая пашня
                {40,48,1}, // 27 Песчаник
                {48,48,1}, // 28 Гладкий песчаник
                {56,48,1}, // 29 Бедрок
                {64,48,1}, // 30 Обсидиан
                {72,48,1}, // 31 Незерак
                {80,48,1}  // 32 Лава
            };
            for (int id = 1; id <= 32; id++) {
                if (id == 18) continue;
                int bx = map1to32[id][0], by = map1to32[id][1], hasFront = map1to32[id][2];
                img.getRGB(texRGB[id][0], 0, 8, bx, by, 8, 8);
                img.getRGB(texRGB[id][1], 0, 8, bx, by + 8, 8, 8);
                img.getRGB(texRGB[id][2], 0, 8, bx, by + 16, 8, 8);
                if (hasFront == 2 && bx + 8 <= img.getWidth()) {
                    img.getRGB(texRGB[id][3], 0, 8, bx + 8, by, 8, 8);
                } else {
                    img.getRGB(texRGB[id][3], 0, 8, bx, by + 8, 8, 8);
                }
            }
            // Ряд 4 (y = 72..95): ID 53..63 (Незерские и кварцевые блоки + Эндерняк)
            if (img.getHeight() >= 96 && img.getWidth() >= 88) {
                for (int k = 0; k < 11; k++) {
                    int bid = 53 + k;
                    int bx = k * 8;
                    img.getRGB(texRGB[bid][0], 0, 8, bx, 72, 8, 8);
                    img.getRGB(texRGB[bid][1], 0, 8, bx, 80, 8, 8);
                    img.getRGB(texRGB[bid][2], 0, 8, bx, 88, 8, 8);
                    img.getRGB(texRGB[bid][3], 0, 8, bx, 80, 8, 8);
                }
            }
            // Горящая печка (33..36) — лицевая грань с огнём на (64, 8)
            if (img.getWidth() >= 72 && img.getHeight() >= 16) {
                img.getRGB(furnaceLitFront, 0, 8, 64, 8, 8, 8);
            }
            // Лава (32): в blocks.png заполнена только верхняя клетка (80, 48)
            System.arraycopy(texRGB[32][0], 0, texRGB[32][1], 0, 64);
            System.arraycopy(texRGB[32][0], 0, texRGB[32][2], 0, 64);
            System.arraycopy(texRGB[32][0], 0, texRGB[32][3], 0, 64);
        } catch (Exception e) {}

        // Спецблоки из blocksa.png (40x32)
        try {
            Image aImg = Image.createImage("/blocksa.png");
            // 40..43 Пшеница (0,0; 8,0; 16,0; 24,0)
            for (int st = 0; st < 4; st++) aImg.getRGB(texRGB[40 + st][0], 0, 8, st * 8, 0, 8, 8);
            // 44 Огонь (32,0), 45 Стекло (16,8), 46 Трава (32,8)
            aImg.getRGB(texRGB[44][0], 0, 8, 32, 0, 8, 8);
            aImg.getRGB(texRGB[45][0], 0, 8, 16, 8, 8, 8);
            aImg.getRGB(texRGB[46][0], 0, 8, 32, 8, 8, 8);
            // 47 Факел (верх 0,8; бок 0,16)
            aImg.getRGB(texRGB[47][0], 0, 8, 0, 8, 8, 8);
            aImg.getRGB(texRGB[47][1], 0, 8, 0, 16, 8, 8);
            // 48 Кактус (верх 8,8; бок 8,16; низ 8,24)
            aImg.getRGB(texRGB[48][0], 0, 8, 8, 8, 8, 8);
            aImg.getRGB(texRGB[48][1], 0, 8, 8, 16, 8, 8);
            aImg.getRGB(texRGB[48][2], 0, 8, 8, 24, 8, 8);
            // 49 Дверь (верх 24,8; низ 24,16; торец 24,24)
            aImg.getRGB(texRGB[49][0], 0, 8, 24, 8, 8, 8);
            aImg.getRGB(texRGB[49][1], 0, 8, 24, 16, 8, 8);
            aImg.getRGB(texRGB[49][2], 0, 8, 24, 24, 8, 8);
            // 50 Лестница (32,16), 51 Портал в Ад (32,24)
            aImg.getRGB(texRGB[50][0], 0, 8, 32, 16, 8, 8);
            aImg.getRGB(texRGB[51][0], 0, 8, 32, 24, 8, 8);
            // 18 Вода (0,24), 64 Спавнер мобов (16,16), 65 Саженец дуба (16,24)
            aImg.getRGB(texRGB[18][0], 0, 8, 0, 24, 8, 8);
            aImg.getRGB(texRGB[18][1], 0, 8, 0, 24, 8, 8);
            System.arraycopy(texRGB[18][0], 0, texRGB[18][2], 0, 64);
            aImg.getRGB(texRGB[64][0], 0, 8, 16, 16, 8, 8);
            aImg.getRGB(texRGB[65][0], 0, 8, 16, 24, 8, 8);
            if (aImg.getHeight() >= 40) {
                // 66 Паутина (0, 32)
                aImg.getRGB(texRGB[66][0], 0, 8, 0, 32, 8, 8);
                // 67 Рамка портала Энда (пустая): верх (8, 32), бок (24, 32), низ = эндерняк (63)
                aImg.getRGB(texRGB[67][0], 0, 8, 8, 32, 8, 8);
                aImg.getRGB(texRGB[67][1], 0, 8, 24, 32, 8, 8);
                System.arraycopy(texRGB[63][0], 0, texRGB[67][2], 0, 64);
                System.arraycopy(texRGB[67][1], 0, texRGB[67][3], 0, 64);
                // 68 Рамка портала Энда (с оком): верх (16, 32), бок (24, 32), низ = эндерняк (63)
                aImg.getRGB(texRGB[68][0], 0, 8, 16, 32, 8, 8);
                aImg.getRGB(texRGB[68][1], 0, 8, 24, 32, 8, 8);
                System.arraycopy(texRGB[63][0], 0, texRGB[68][2], 0, 64);
                System.arraycopy(texRGB[68][1], 0, texRGB[68][3], 0, 64);
                // 69 Портал Энда (32, 32)
                aImg.getRGB(texRGB[69][0], 0, 8, 32, 32, 8, 8);
                System.arraycopy(texRGB[69][0], 0, texRGB[69][1], 0, 64);
                System.arraycopy(texRGB[69][0], 0, texRGB[69][2], 0, 64);
            }
        } catch (Exception e) {}


        // Генерация иконок блоков 16x16 и усреднённых цветов для ЛОДов
        for (int b = 1; b <= MAX_BLOCK_ID; b++) {
            int tb = getTexBlock((byte) b);
            for (int side = 0; side < 6; side++) {
                int face = (side == 0) ? 0 : (side == 1 ? 2 : 1);
                long r = 0, g = 0, bl = 0;
                for (int i = 0; i < 64; i++) {
                    int c = texRGB[tb][face][i];
                    r += (c >> 16) & 0xFF; g += (c >> 8) & 0xFF; bl += c & 0xFF;
                }
                int mult = (side == 0) ? 256 : (side == 1 ? 140 : (side <= 3 ? 210 : 185));
                int rr = (int) ((r >> 6) * mult) >> 8;
                int gg = (int) ((g >> 6) * mult) >> 8;
                int bb = (int) ((bl >> 6) * mult) >> 8;
                lodBaseRGB[b][side] = 0xFF000000 | (rr << 16) | (gg << 8) | bb;
            }
            int iconFace = 1;
            if (b == 8 || b == 16 || b == 19 || b == 20) iconFace = 3;
            else if (b == 1 || b == 18 || b == 25 || b == 26 || b == 32 || (b >= 64 && b <= 69) || (b >= 40 && b <= 51 && b != 47 && b != 48 && b != 49)) iconFace = 0;
            int[] src8 = texRGB[tb][iconFace];
            int[] dst16 = new int[256];
            for (int y = 0; y < 16; y++) {
                for (int x = 0; x < 16; x++) {
                    int c = src8[((y >> 1) << 3) + (x >> 1)];
                    if ((b >= 40 && b <= 51 || b == 64 || b == 65 || b == 66) && (c & 0x00FFFFFF) == 0) dst16[y * 16 + x] = 0x00000000;
                    else dst16[y * 16 + x] = 0xFF000000 | (c & 0x00FFFFFF);
                }
            }
            blockIcons[b] = Image.createRGBImage(dst16, 16, 16, true);
        }

        // Предметы из items.png (поддержка 72x72 = 9x9 и 80x72 = 10x9)
        try {
            Image iImg = Image.createImage("/items.png");
            int cols = iImg.getWidth() / 8;
            int rows = iImg.getHeight() / 8;
            for (int r = 0; r < rows && r < 9; r++) {
                for (int c = 0; c < cols; c++) {
                    int idx;
                    if (cols == 9) {
                        if (c == 8) {
                            // Колонка 8: r=0..4 -> 162..166 (Нить, Кварц, Ведро лавы, Золотое яблоко, Золотой шлем)
                            // r=5..8 -> 160, 170, 180, 190 (Золотая броня и Яйцо магма-куба)
                            if (r < 5) idx = 61 + r;
                            else idx = (r - 5) * 10 + 59;
                        } else if (r < 7) {
                            idx = r * 8 + c;
                        } else {
                            idx = r * 10 + c;
                        }
                    } else {
                        idx = r * cols + c;
                    }
                    if (idx < 0 || idx >= ITEM_COUNT) continue;
                    int[] raw8 = itemTexRGB[idx][0];
                    iImg.getRGB(raw8, 0, 8, c * 8, r * 8, 8, 8);
                    int[] dst16 = new int[256];
                    for (int y = 0; y < 16; y++) {
                        for (int x = 0; x < 16; x++) {
                            int col = raw8[((y >> 1) << 3) + (x >> 1)];
                            if ((col & 0x00FFFFFF) == 0) dst16[y * 16 + x] = 0x00000000;
                            else dst16[y * 16 + x] = 0xFF000000 | (col & 0x00FFFFFF);
                        }
                    }
                    itemIcons[idx] = Image.createRGBImage(dst16, 16, 16, true);
                }
            }
        } catch (Exception e) {}

        // Спрайты 10 мобов из mobs.png (80x32)
        try {
            Image mImg = Image.createImage("/mobs.png");
            int[][] coords = {
                {0, 0}, {16, 0}, {0, 16}, {16, 16}, {32, 0}, {32, 16},
                {48, 0}, {64, 0}, {48, 16}, {64, 16}
            };
            for (int m = 0; m < 10; m++) {
                int ox = coords[m][0], oy = coords[m][1];
                if (ox + 16 <= mImg.getWidth() && oy + 16 <= mImg.getHeight()) {
                    mImg.getRGB(mobTexRGB[m][0], 0, 8, ox,     oy,     8, 8);
                    mImg.getRGB(mobTexRGB[m][1], 0, 8, ox + 8, oy,     8, 8);
                    mImg.getRGB(mobTexRGB[m][2], 0, 8, ox,     oy + 8, 8, 8);
                    mImg.getRGB(mobTexRGB[m][3], 0, 8, ox + 8, oy + 8, 8, 8);
                }
            }
            // Иконка Кристалла Края (ID 191, idx 90): передняя 8x8 текстура из mobs.png
            int cIdx = 90;
            System.arraycopy(mobTexRGB[Mob.TYPE_CRYSTAL][2], 0, itemTexRGB[cIdx][0], 0, 64);
            int[] cDst16 = new int[256];
            for (int y = 0; y < 16; y++) {
                for (int x = 0; x < 16; x++) {
                    int col = itemTexRGB[cIdx][0][((y >> 1) << 3) + (x >> 1)];
                    cDst16[y * 16 + x] = 0xFF000000 | (col & 0x00FFFFFF);
                }
            }
            itemIcons[cIdx] = Image.createRGBImage(cDst16, 16, 16, true);
        } catch (Exception e) {}

        // Фон меню из wall.png
        try {
            Image rawW = Image.createImage("/wall.png");
            int ww = rawW.getWidth(), wh = rawW.getHeight();
            int[] wBuf = new int[ww * wh];
            rawW.getRGB(wBuf, 0, ww, 0, 0, ww, wh);
            for (int i = 0; i < wBuf.length; i++) {
                int c = wBuf[i];
                int r = ((c >> 16) & 0xFF) >> 1;
                int g = ((c >> 8) & 0xFF) >> 1;
                int b = (c & 0xFF) >> 1;
                wBuf[i] = 0xFF000000 | (r << 16) | (g << 8) | b;
            }
            menuBgTile = Image.createRGBImage(wBuf, ww, wh, false);
        } catch (Exception e) { menuBgTile = null; }
    }

    private int computeAvgColor(int[] pixels) {
        int sr = 0, sg = 0, sb = 0;
        for (int i = 0; i < 64; i++) {
            int c = pixels[i];
            sr += (c >> 16) & 0xFF;
            sg += (c >> 8) & 0xFF;
            sb += c & 0xFF;
        }
        return 0xFF000000 | ((sr >> 6) << 16) | ((sg >> 6) << 8) | (sb >> 6);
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
            cachedSkyColor = 0xFF000000 | (sr << 16) | (sg << 8) | sb;
        }

        float[] sideShades = {1.0f, 0.55f, 0.82f, 0.82f, 0.72f, 0.72f};
        for (int b = 1; b <= MAX_BLOCK_ID; b++) {
            for (int side = 0; side < 6; side++) {
                int face = (side == 0) ? 0 : (side == 1 ? 2 : 1);
                int c = lodBaseRGB[b][face];
                int shInt = (int) (sideShades[side] * cachedDayLight * 256);
                int r = (((c >> 16) & 0xFF) * shInt) >> 8;
                int g = (((c >> 8) & 0xFF) * shInt) >> 8;
                int bl = ((c & 0xFF) * shInt) >> 8;
                lodLitRGB[b][side] = 0xFF000000 | (r << 16) | (g << 8) | bl;
            }
        }
    }
     private int getTexBlock(byte id) {
        if (id == 20 || (id >= 33 && id <= 36)) return 8;
        if (id >= 37 && id <= 39) return 19;
        return id;
    }
    
    private int[] getFacePixels(byte id, int side) {
        if (id == 8 || id == 20) {
            if (side == 3) return texRGB[8][3];
        } else if (id >= 33 && id <= 36) {
            if (side == (id - 33) + 2) return furnaceLitFront;
        } else if (id == 16) {
            if (side == 3) return texRGB[16][3];
        } else if (id == 19) {
            if (side == 3) return texRGB[19][3];
        } else if (id >= 37 && id <= 39) {
            if (side == (id - 37) + 2) return texRGB[19][3];
        }
        int tb = getTexBlock(id);
        int face = 1;
        if (side == 0) face = 0;
        else if (side == 1) face = 2;
        return texRGB[tb][face];
    }


    private boolean isRotUV(byte id, int side) {
        return false;
    }

    private void drawSpecialBlock(byte[] blocks, int id, int x, int y, int z, float light,
                                  float ex, float ey, float ez, float sinY, float cosY, float sinP, float cosP, float fov) {
        // 40..44 (пшеница 0..3, огонь) и 46 (трава) — крест X
        if ((id >= 40 && id <= 44) || id == 46) {
            int[] tex = texRGB[id][0];
            float sh = (id == 44) ? 1.0f : light;
            drawFaceTexAlpha(x + 0.15f, y + 1f, z + 0.15f, x + 0.85f, y + 1f, z + 0.85f, x + 0.85f, y, z + 0.85f, x + 0.15f, y, z + 0.15f, tex, false, sh, ex, ey, ez, sinY, cosY, sinP, cosP, fov);
            drawFaceTexAlpha(x + 0.85f, y + 1f, z + 0.85f, x + 0.15f, y + 1f, z + 0.15f, x + 0.15f, y, z + 0.15f, x + 0.85f, y, z + 0.85f, tex, false, sh, ex, ey, ez, sinY, cosY, sinP, cosP, fov);
            drawFaceTexAlpha(x + 0.15f, y + 1f, z + 0.85f, x + 0.85f, y + 1f, z + 0.15f, x + 0.85f, y, z + 0.15f, x + 0.15f, y, z + 0.85f, tex, false, sh, ex, ey, ez, sinY, cosY, sinP, cosP, fov);
            drawFaceTexAlpha(x + 0.85f, y + 1f, z + 0.15f, x + 0.15f, y + 1f, z + 0.85f, x + 0.15f, y, z + 0.85f, x + 0.85f, y, z + 0.15f, tex, false, sh, ex, ey, ez, sinY, cosY, sinP, cosP, fov);
            return;
        }
        // 45 Стекло
        if (id == 45) {
            int[] tex = texRGB[45][0];
            if (ey > y + 1) drawFaceTexAlpha(x, y + 1, z + 1, x + 1, y + 1, z + 1, x + 1, y + 1, z, x, y + 1, z, tex, false, light, ex, ey, ez, sinY, cosY, sinP, cosP, fov);
            if (ey < y) drawFaceTexAlpha(x, y, z, x + 1, y, z, x + 1, y, z + 1, x, y, z + 1, tex, false, 0.7f * light, ex, ey, ez, sinY, cosY, sinP, cosP, fov);
            if (ez < z) drawFaceTexAlpha(x + 1, y + 1, z, x, y + 1, z, x, y, z, x + 1, y, z, tex, false, 0.9f * light, ex, ey, ez, sinY, cosY, sinP, cosP, fov);
            if (ez > z + 1) drawFaceTexAlpha(x, y + 1, z + 1, x + 1, y + 1, z + 1, x + 1, y, z + 1, x, y, z + 1, tex, false, 0.9f * light, ex, ey, ez, sinY, cosY, sinP, cosP, fov);
            if (ex < x) drawFaceTexAlpha(x, y + 1, z, x, y + 1, z + 1, x, y, z + 1, x, y, z, tex, false, 0.8f * light, ex, ey, ez, sinY, cosY, sinP, cosP, fov);
            if (ex > x + 1) drawFaceTexAlpha(x + 1, y + 1, z + 1, x + 1, y + 1, z, x + 1, y, z, x + 1, y, z + 1, tex, false, 0.8f * light, ex, ey, ez, sinY, cosY, sinP, cosP, fov);
            return;
        }
        // 47 Факел: текстура 8x8 без сжатия, грани сдвинуты к центру на 0.4375 (1/16 от центра), макушка опущена на 6/8 = 0.75f
                // 47 Факел: 2x6x2 пикселя (ширина/глубина 0.25, высота 0.75)
        if (id == 47) {
            float off = 0.375f;
            drawFaceTexAlpha(x, y + 0.75f, z + 1, x + 1, y + 0.75f, z + 1, x + 1, y + 0.75f, z, x, y + 0.75f, z, texRGB[47][0], false, 1.0f, ex, ey, ez, sinY, cosY, sinP, cosP, fov);
            drawFaceTexAlpha(x + 1, y + 1, z + off, x, y + 1, z + off, x, y, z + off, x + 1, y, z + off, texRGB[47][1], false, 1.0f, ex, ey, ez, sinY, cosY, sinP, cosP, fov);
            drawFaceTexAlpha(x, y + 1, z + 1 - off, x + 1, y + 1, z + 1 - off, x + 1, y, z + 1 - off, x, y, z + 1 - off, texRGB[47][1], false, 1.0f, ex, ey, ez, sinY, cosY, sinP, cosP, fov);
            drawFaceTexAlpha(x + off, y + 1, z, x + off, y + 1, z + 1, x + off, y, z + 1, x + off, y, z, texRGB[47][1], false, 1.0f, ex, ey, ez, sinY, cosY, sinP, cosP, fov);
            drawFaceTexAlpha(x + 1 - off, y + 1, z + 1, x + 1 - off, y + 1, z, x + 1 - off, y, z, x + 1 - off, y, z + 1, texRGB[47][1], false, 1.0f, ex, ey, ez, sinY, cosY, sinP, cosP, fov);
            return;
        }
                        // 48 Кактус: макушка и дно сдвинуты на x + e, z - e — ровно в центр стенок
        if (id == 48) {
            float e = 0.0625f;
            if (ey > y + 1) drawFaceTexAlpha(x + e, y + 1, z + 1 - e, x + 1 + e, y + 1, z + 1 - e, x + 1 + e, y + 1, z - e, x + e, y + 1, z - e, texRGB[48][0], false, light, ex, ey, ez, sinY, cosY, sinP, cosP, fov);
            if (ey < y) drawFaceTexAlpha(x + e, y, z - e, x + 1 + e, y, z - e, x + 1 + e, y, z + 1 - e, x + e, y, z + 1 - e, texRGB[48][2], false, 0.55f * light, ex, ey, ez, sinY, cosY, sinP, cosP, fov);
            drawFaceTexAlpha(x + 1 - e, y + 1, z + e, x - e, y + 1, z + e, x - e, y, z + e, x + 1 - e, y, z + e, texRGB[48][1], false, 0.85f * light, ex, ey, ez, sinY, cosY, sinP, cosP, fov);
            drawFaceTexAlpha(x + e, y + 1, z + 1 - e, x + 1 + e, y + 1, z + 1 - e, x + 1 + e, y, z + 1 - e, x + e, y, z + 1 - e, texRGB[48][1], false, 0.85f * light, ex, ey, ez, sinY, cosY, sinP, cosP, fov);
            drawFaceTexAlpha(x + e, y + 1, z + e, x + e, y + 1, z + 1 + e, x + e, y, z + 1 + e, x + e, y, z + e, texRGB[48][1], false, 0.75f * light, ex, ey, ez, sinY, cosY, sinP, cosP, fov);
            drawFaceTexAlpha(x + 1 - e, y + 1, z + 1 - e, x + 1 - e, y + 1, z - e, x + 1 - e, y, z - e, x + 1 - e, y, z + 1 - e, texRGB[48][1], false, 0.75f * light, ex, ey, ez, sinY, cosY, sinP, cosP, fov);
            return;
        }
        // 49 Дверь закрытая: торцы сжаты в 2 раза (ширина 0.5) и сдвинуты к полотну двери
        if (id == 49) {
            float z0 = z + 0.875f, z1 = z + 1.0f;
            float tz0 = z + 0.6875f, tz1 = z + 1.1875f;
            drawFaceTexAlpha(x, y + 2, z1, x + 1, y + 2, z1, x + 1, y + 1, z1, x, y + 1, z1, texRGB[49][0], false, light, ex, ey, ez, sinY, cosY, sinP, cosP, fov);
            drawFaceTexAlpha(x, y + 1, z1, x + 1, y + 1, z1, x + 1, y, z1, x, y, z1, texRGB[49][1], false, light, ex, ey, ez, sinY, cosY, sinP, cosP, fov);
            drawFaceTexAlpha(x + 1, y + 2, z0, x, y + 2, z0, x, y + 1, z0, x + 1, y + 1, z0, texRGB[49][0], false, 0.85f * light, ex, ey, ez, sinY, cosY, sinP, cosP, fov);
            drawFaceTexAlpha(x + 1, y + 1, z0, x, y + 1, z0, x, y, z0, x + 1, y, z0, texRGB[49][1], false, 0.85f * light, ex, ey, ez, sinY, cosY, sinP, cosP, fov);
            // Торцы шириной 0.5 (сжатие в 2 раза)
            drawFaceTexAlpha(x, y + 2, tz0, x, y + 2, tz1, x, y + 1, tz1, x, y + 1, tz0, texRGB[49][2], false, 0.75f * light, ex, ey, ez, sinY, cosY, sinP, cosP, fov);
            drawFaceTexAlpha(x, y + 1, tz0, x, y + 1, tz1, x, y, tz1, x, y, tz0, texRGB[49][2], false, 0.75f * light, ex, ey, ez, sinY, cosY, sinP, cosP, fov);
            drawFaceTexAlpha(x + 1, y + 2, tz1, x + 1, y + 2, tz0, x + 1, y + 1, tz0, x + 1, y + 1, tz1, texRGB[49][2], false, 0.75f * light, ex, ey, ez, sinY, cosY, sinP, cosP, fov);
            drawFaceTexAlpha(x + 1, y + 1, tz1, x + 1, y + 1, tz0, x + 1, y, tz0, x + 1, y, tz1, texRGB[49][2], false, 0.75f * light, ex, ey, ez, sinY, cosY, sinP, cosP, fov);
                      drawFaceTexAlpha(x, y + 2, tz1, x + 1, y + 2, tz1, x + 1, y + 2, tz0, x, y + 2, tz0, texRGB[49][2], true, light, ex, ey, ez, sinY, cosY, sinP, cosP, fov);
            return;
        }
        // 52 Дверь открытая: торцы сжаты в 2 раза (ширина 0.5) и сдвинуты к полотну двери
        if (id == 52) {
            float x0 = x, x1 = x + 0.125f;
            float tx0 = x - 0.1875f, tx1 = x + 0.3125f;
            drawFaceTexAlpha(x0, y + 2, z, x0, y + 2, z + 1, x0, y + 1, z + 1, x0, y + 1, z, texRGB[49][0], false, light, ex, ey, ez, sinY, cosY, sinP, cosP, fov);
            drawFaceTexAlpha(x0, y + 1, z, x0, y + 1, z + 1, x0, y, z + 1, x0, y, z, texRGB[49][1], false, light, ex, ey, ez, sinY, cosY, sinP, cosP, fov);
            drawFaceTexAlpha(x1, y + 2, z + 1, x1, y + 2, z, x1, y + 1, z, x1, y + 1, z + 1, texRGB[49][0], false, 0.85f * light, ex, ey, ez, sinY, cosY, sinP, cosP, fov);
            drawFaceTexAlpha(x1, y + 1, z + 1, x1, y + 1, z, x1, y, z, x1, y, z + 1, texRGB[49][1], false, 0.85f * light, ex, ey, ez, sinY, cosY, sinP, cosP, fov);
            drawFaceTexAlpha(tx1, y + 2, z, tx0, y + 2, z, tx0, y + 1, z, tx1, y + 1, z, texRGB[49][2], false, 0.75f * light, ex, ey, ez, sinY, cosY, sinP, cosP, fov);
            drawFaceTexAlpha(tx1, y + 1, z, tx0, y + 1, z, tx0, y, z, tx1, y, z, texRGB[49][2], false, 0.75f * light, ex, ey, ez, sinY, cosY, sinP, cosP, fov);
            drawFaceTexAlpha(tx0, y + 2, z + 1, tx1, y + 2, z + 1, tx1, y + 1, z + 1, tx0, y + 1, z + 1, texRGB[49][2], false, 0.75f * light, ex, ey, ez, sinY, cosY, sinP, cosP, fov);
            drawFaceTexAlpha(tx0, y + 1, z + 1, tx1, y + 1, z + 1, tx1, y, z + 1, tx0, y, z + 1, texRGB[49][2], false, 0.75f * light, ex, ey, ez, sinY, cosY, sinP, cosP, fov);
                      drawFaceTexAlpha(tx0, y + 2, z + 1, tx1, y + 2, z + 1, tx1, y + 2, z, tx0, y + 2, z, texRGB[49][2], false, light, ex, ey, ez, sinY, cosY, sinP, cosP, fov);
            return;
        }
        // 50 Лестница
        if (id == 50) {
            int[] tex = texRGB[50][0];
            drawFaceTexAlpha(x, y + 1, z + 0.92f, x + 1, y + 1, z + 0.92f, x + 1, y, z + 0.92f, x, y, z + 0.92f, tex, false, light, ex, ey, ez, sinY, cosY, sinP, cosP, fov);
            drawFaceTexAlpha(x + 1, y + 1, z + 0.92f, x, y + 1, z + 0.92f, x, y, z + 0.92f, x + 1, y, z + 0.92f, tex, false, 0.85f * light, ex, ey, ez, sinY, cosY, sinP, cosP, fov);
            return;
        }
        // 51 Портал в Ад (ориентация по X или Z в зависимости от рамки)
        if (id == 51) {
            int[] tex = texRGB[51][0];
            byte xM = getRawBlk(blocks, x - 1, y, z);
            byte xP = getRawBlk(blocks, x + 1, y, z);
            byte zM = getRawBlk(blocks, x, y, z - 1);
            byte zP = getRawBlk(blocks, x, y, z + 1);
            boolean hasX = (xM == 51 || xM == 30 || xP == 51 || xP == 30);
            boolean hasZ = (zM == 51 || zM == 30 || zP == 51 || zP == 30);
            if (hasZ && !hasX) {
                drawFaceTex(x + 0.5f, y + 1, z, x + 0.5f, y + 1, z + 1, x + 0.5f, y, z + 1, x + 0.5f, y, z, tex, false, 1.0f, ex, ey, ez, sinY, cosY, sinP, cosP, fov);
                drawFaceTex(x + 0.5f, y + 1, z + 1, x + 0.5f, y + 1, z, x + 0.5f, y, z, x + 0.5f, y, z + 1, tex, false, 1.0f, ex, ey, ez, sinY, cosY, sinP, cosP, fov);
            } else {
                drawFaceTex(x, y + 1, z + 0.5f, x + 1, y + 1, z + 0.5f, x + 1, y, z + 0.5f, x, y, z + 0.5f, tex, false, 1.0f, ex, ey, ez, sinY, cosY, sinP, cosP, fov);
                drawFaceTex(x + 1, y + 1, z + 0.5f, x, y + 1, z + 0.5f, x, y, z + 0.5f, x + 1, y, z + 0.5f, tex, false, 1.0f, ex, ey, ez, sinY, cosY, sinP, cosP, fov);
            }
            return;
        }
        // 64 Спавнер мобов: прозрачная решётка со всех 6 сторон + крутящийся мини-Блейз внутри
        if (id == 64) {
            int[] tex = texRGB[64][0];
            drawFaceTexAlpha(x, y + 1, z + 1, x + 1, y + 1, z + 1, x + 1, y + 1, z, x, y + 1, z, tex, false, light, ex, ey, ez, sinY, cosY, sinP, cosP, fov);
            drawFaceTexAlpha(x, y, z, x + 1, y, z, x + 1, y, z + 1, x, y, z + 1, tex, false, 0.7f * light, ex, ey, ez, sinY, cosY, sinP, cosP, fov);
            drawFaceTexAlpha(x + 1, y + 1, z, x, y + 1, z, x, y, z, x + 1, y, z, tex, false, 0.9f * light, ex, ey, ez, sinY, cosY, sinP, cosP, fov);
            drawFaceTexAlpha(x, y + 1, z + 1, x + 1, y + 1, z + 1, x + 1, y, z + 1, x, y, z + 1, tex, false, 0.9f * light, ex, ey, ez, sinY, cosY, sinP, cosP, fov);
            drawFaceTexAlpha(x, y + 1, z, x, y + 1, z + 1, x, y, z + 1, x, y, z, tex, false, 0.8f * light, ex, ey, ez, sinY, cosY, sinP, cosP, fov);
            drawFaceTexAlpha(x + 1, y + 1, z + 1, x + 1, y + 1, z, x + 1, y, z, x + 1, y, z + 1, tex, false, 0.8f * light, ex, ey, ez, sinY, cosY, sinP, cosP, fov);

            // Крутящаяся мини-моделька моба внутри спавнера
            drawMiniMobInSpawner(getSpawnerMobType(x, y, z), x + 0.5f, y + 0.22f, z + 0.5f, spinAngle, ex, ey, ez, sinY, cosY, sinP, cosP, fov);
            return;
        }
        // 65 Саженец дуба и 66 Паутина: крест X (как высокая трава)
        if (id == 65 || id == 66) {
            int[] tex = texRGB[id][0];
            drawFaceTexAlpha(x + 0.15f, y + 1f, z + 0.15f, x + 0.85f, y + 1f, z + 0.85f, x + 0.85f, y, z + 0.85f, x + 0.15f, y, z + 0.15f, tex, false, light, ex, ey, ez, sinY, cosY, sinP, cosP, fov);
            drawFaceTexAlpha(x + 0.85f, y + 1f, z + 0.85f, x + 0.15f, y + 1f, z + 0.15f, x + 0.15f, y, z + 0.15f, x + 0.85f, y, z + 0.85f, tex, false, light, ex, ey, ez, sinY, cosY, sinP, cosP, fov);
            drawFaceTexAlpha(x + 0.15f, y + 1f, z + 0.85f, x + 0.85f, y + 1f, z + 0.15f, x + 0.85f, y, z + 0.15f, x + 0.15f, y, z + 0.85f, tex, false, light, ex, ey, ez, sinY, cosY, sinP, cosP, fov);
            drawFaceTexAlpha(x + 0.85f, y + 1f, z + 0.15f, x + 0.15f, y + 1f, z + 0.85f, x + 0.15f, y, z + 0.85f, x + 0.85f, y, z + 0.15f, tex, false, light, ex, ey, ez, sinY, cosY, sinP, cosP, fov);
            return;
        }
        // 67 Рамка портала Энда (пустая) и 68 (с Оком Края): высота 7/8 = 0.875f
        if (id == 67 || id == 68) {
            float topY = y + 0.875f;
            if (ey > topY) drawFaceTex(x, topY, z + 1, x + 1, topY, z + 1, x + 1, topY, z, x, topY, z, texRGB[id][0], false, light, ex, ey, ez, sinY, cosY, sinP, cosP, fov);
            if (ey < y) drawFaceTex(x, y, z, x + 1, y, z, x + 1, y, z + 1, x, y, z + 1, texRGB[id][2], false, 0.55f * light, ex, ey, ez, sinY, cosY, sinP, cosP, fov);
            if (ez < z) drawFaceTexAlpha(x + 1, y + 1, z, x, y + 1, z, x, y, z, x + 1, y, z, texRGB[id][1], false, 0.82f * light, ex, ey, ez, sinY, cosY, sinP, cosP, fov);
            if (ez > z + 1) drawFaceTexAlpha(x, y + 1, z + 1, x + 1, y + 1, z + 1, x + 1, y, z + 1, x, y, z + 1, texRGB[id][1], false, 0.82f * light, ex, ey, ez, sinY, cosY, sinP, cosP, fov);
            if (ex < x) drawFaceTexAlpha(x, y + 1, z, x, y + 1, z + 1, x, y, z + 1, x, y, z, texRGB[id][1], false, 0.72f * light, ex, ey, ez, sinY, cosY, sinP, cosP, fov);
            if (ex > x + 1) drawFaceTexAlpha(x + 1, y + 1, z + 1, x + 1, y + 1, z, x + 1, y, z, x + 1, y, z + 1, texRGB[id][1], false, 0.72f * light, ex, ey, ez, sinY, cosY, sinP, cosP, fov);
            return;
        }
        // 69 Портал Энда: непрозрачная тёмная звёздная плоскость на высоте 0.75f
        if (id == 69) {
            float pyTop = y + 0.75f;
            int[] tex = texRGB[69][0];
            drawFaceTex(x, pyTop, z + 1, x + 1, pyTop, z + 1, x + 1, pyTop, z, x, pyTop, z, tex, false, 1.0f, ex, ey, ez, sinY, cosY, sinP, cosP, fov);
            return;
        }
    }
    
        // Flood-Fill от головы камеры: помечает только блоки, реально достижимые по воздуху/прозрачным блокам.
    // Закрытые пещеры и толща камня под землёй полностью отсекаются до рендера!

    private int computeVisibleFloodFill(byte[] blocks, int x0, int y0, int z0, int x1, int y1, int z1,
                                        float px, float eyeY, float pz, int W, int H, int D, int strideY) {
        int spanX = x1 - x0 + 1;
        int spanY = y1 - y0 + 1;
        int spanZ = z1 - z0 + 1;
        int total = spanX * spanY * spanZ;

        int sx = Math.max(x0, Math.min(x1, (int) Math.floor(px)));
        int sy = Math.max(y0, Math.min(y1, (int) Math.floor(eyeY)));
        int sz = Math.max(z0, Math.min(z1, (int) Math.floor(pz)));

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

        int solidMark = visStamp;
        int airMark = visStamp + 1;
        visStamp += 2;

        lastFfSx = sx; lastFfSy = sy; lastFfSz = sz;
        lastFfX0 = x0; lastFfY0 = y0; lastFfZ0 = z0;
        lastFfX1 = x1; lastFfY1 = y1; lastFfZ1 = z1;
        visDirty = false;

        int slx = sx - x0, sly = sy - y0, slz = sz - z0;
        int startIdx = (sly * spanZ + slz) * spanX + slx;
        visMark[startIdx] = airMark;
        int head = 0, tail = 0;
        ffQueue[tail++] = slx | (sly << 10) | (slz << 20);

        int layerSize = spanX * spanZ;
        int maxLX = spanX - 1, maxLY = spanY - 1, maxLZ = spanZ - 1;

        while (head < tail) {
            int packed = ffQueue[head++];
            int lx = packed & 1023;
            int ly = (packed >> 10) & 1023;
            int lz = (packed >> 20) & 1023;
            int baseIdx = ly * layerSize + lz * spanX + lx;
            int wBase = (y0 + ly) * strideY + (z0 + lz) * W + (x0 + lx);

            if (lx < maxLX) {
                int nIdx = baseIdx + 1;
                if (visMark[nIdx] < solidMark) {
                    if (isTransparentOrSpecial(blocks[wBase + 1])) {
                        visMark[nIdx] = airMark;
                        ffQueue[tail++] = (lx + 1) | (ly << 10) | (lz << 20);
                    } else {
                        visMark[nIdx] = solidMark;
                    }
                }
            }
            if (lx > 0) {
                int nIdx = baseIdx - 1;
                if (visMark[nIdx] < solidMark) {
                    if (isTransparentOrSpecial(blocks[wBase - 1])) {
                        visMark[nIdx] = airMark;
                        ffQueue[tail++] = (lx - 1) | (ly << 10) | (lz << 20);
                    } else {
                        visMark[nIdx] = solidMark;
                    }
                }
            }
            if (ly < maxLY) {
                int nIdx = baseIdx + layerSize;
                if (visMark[nIdx] < solidMark) {
                    if (isTransparentOrSpecial(blocks[wBase + strideY])) {
                        visMark[nIdx] = airMark;
                        ffQueue[tail++] = lx | ((ly + 1) << 10) | (lz << 20);
                    } else {
                        visMark[nIdx] = solidMark;
                    }
                }
            }
            if (ly > 0) {
                int nIdx = baseIdx - layerSize;
                if (visMark[nIdx] < solidMark) {
                    if (isTransparentOrSpecial(blocks[wBase - strideY])) {
                        visMark[nIdx] = airMark;
                        ffQueue[tail++] = lx | ((ly - 1) << 10) | (lz << 20);
                    } else {
                        visMark[nIdx] = solidMark;
                    }
                }
            }
            if (lz < maxLZ) {
                int nIdx = baseIdx + spanX;
                if (visMark[nIdx] < solidMark) {
                    if (isTransparentOrSpecial(blocks[wBase + W])) {
                        visMark[nIdx] = airMark;
                        ffQueue[tail++] = lx | (ly << 10) | ((lz + 1) << 20);
                    } else {
                        visMark[nIdx] = solidMark;
                    }
                }
            }
            if (lz > 0) {
                int nIdx = baseIdx - spanX;
                if (visMark[nIdx] < solidMark) {
                    if (isTransparentOrSpecial(blocks[wBase - W])) {
                        visMark[nIdx] = airMark;
                        ffQueue[tail++] = lx | (ly << 10) | ((lz - 1) << 20);
                    } else {
                        visMark[nIdx] = solidMark;
                    }
                }
            }
        }
        return solidMark;
    }

    private void clearBuffersFast(int skyColor) {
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
        if (smallBuf == null || smallBuf.length != bufLen) {
            smallBuf = new int[bufLen];
            invZBuf = new int[bufLen];
        }
        screenBuf = smallBuf;

        updateLazyLightIfNeeded(worldTime, inNether, inEnd);
        float liveDayLight = cachedDayLight;
        spinAngle = worldTime * 0.18f;

        clearBuffersFast(cachedSkyColor);

        float sinY = (float) Math.sin(yaw), cosY = (float) Math.cos(yaw);
        float sinP = (float) Math.sin(pitch), cosP = (float) Math.cos(pitch);
        float fov = sw * 0.85f;

        int W = WorldGen.W;
        int H = WorldGen.H;
        int D = WorldGen.D;
        int strideY = W * D;

        int maxR = Math.max(texDist, lodDist);
        int texDistSq = texDist * texDist;

        int x0 = Math.max(0, (int) px - maxR), x1 = Math.min(W - 1, (int) px + maxR);
        int y0 = Math.max(0, (int) eyeY - maxR), y1 = Math.min(H - 1, (int) eyeY + maxR);
        int z0 = Math.max(0, (int) pz - maxR), z1 = Math.min(D - 1, (int) pz + maxR);

        // 1. Кэшированный Flood-Fill со штампом кадра и упакованной очередью
        int solidMark = computeVisibleFloodFill(blocks, x0, y0, z0, x1, y1, z1, px, eyeY, pz, W, H, D, strideY);

        int spanW = x1 - x0 + 1;
        int spanD = z1 - z0 + 1;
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

        float lookX = sinY, lookZ = cosY;
        float rightX = cosY, rightZ = -sinY;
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
                float dzLook = dz * lookZ;
                float dzRight = dz * rightZ;
                float dzSq = dz * dz;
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

                    // Вода (18) и Лава (32): верх + боковые стенки на ступеньках и водопадах
                    if (id == 18 || id == 32) {
                        float topH = getFluidTopH(blocks, liqLvl, x, y, z, id);
                        float liqLight = (id == 32) ? 1.0f : liveDayLight;

                        if (getRawBlk(blocks, x, y + 1, z) != id && eyeY > y + topH) {
                            if (isLod) drawFaceLod(x, y + topH, z + 1, x + 1, y + topH, z + 1, x + 1, y + topH, z, x, y + topH, z, lodLitRGB[id][0], px, eyeY, pz, sinY, cosY, sinP, cosP, fov);
                            else drawFaceTex(x, y + topH, z + 1, x + 1, y + topH, z + 1, x + 1, y + topH, z, x, y + topH, z, texRGB[id][0], false, liqLight, px, eyeY, pz, sinY, cosY, sinP, cosP, fov);
                        }

                        if (pz < z && getBlk(blocks, x, y, z - 1) == 0) {
                            byte nb = getRawBlk(blocks, x, y, z - 1);
                            float botY = (nb == id) ? (y + getFluidTopH(blocks, liqLvl, x, y, z - 1, id)) : y;
                            if (y + topH > botY + 0.01f) {
                                if (isLod) drawFaceLod(x + 1, y + topH, z, x, y + topH, z, x, botY, z, x + 1, botY, z, lodLitRGB[id][2], px, eyeY, pz, sinY, cosY, sinP, cosP, fov);
                                else drawFaceTex(x + 1, y + topH, z, x, y + topH, z, x, botY, z, x + 1, botY, z, texRGB[id][1], false, 0.85f * liqLight, px, eyeY, pz, sinY, cosY, sinP, cosP, fov);
                            }
                        }
                        if (pz > z + 1 && getBlk(blocks, x, y, z + 1) == 0) {
                            byte nb = getRawBlk(blocks, x, y, z + 1);
                            float botY = (nb == id) ? (y + getFluidTopH(blocks, liqLvl, x, y, z + 1, id)) : y;
                            if (y + topH > botY + 0.01f) {
                                if (isLod) drawFaceLod(x, y + topH, z + 1, x + 1, y + topH, z + 1, x + 1, botY, z + 1, x, botY, z + 1, lodLitRGB[id][3], px, eyeY, pz, sinY, cosY, sinP, cosP, fov);
                                else drawFaceTex(x, y + topH, z + 1, x + 1, y + topH, z + 1, x + 1, botY, z + 1, x, botY, z + 1, texRGB[id][1], false, 0.85f * liqLight, px, eyeY, pz, sinY, cosY, sinP, cosP, fov);
                            }
                        }
                        if (px < x && getBlk(blocks, x - 1, y, z) == 0) {
                            byte nb = getRawBlk(blocks, x - 1, y, z);
                            float botY = (nb == id) ? (y + getFluidTopH(blocks, liqLvl, x - 1, y, z, id)) : y;
                            if (y + topH > botY + 0.01f) {
                                if (isLod) drawFaceLod(x, y + topH, z, x, y + topH, z + 1, x, botY, z + 1, x, botY, z, lodLitRGB[id][4], px, eyeY, pz, sinY, cosY, sinP, cosP, fov);
                                else drawFaceTex(x, y + topH, z, x, y + topH, z + 1, x, botY, z + 1, x, botY, z, texRGB[id][1], false, 0.75f * liqLight, px, eyeY, pz, sinY, cosY, sinP, cosP, fov);
                            }
                        }
                        if (px > x + 1 && getBlk(blocks, x + 1, y, z) == 0) {
                            byte nb = getRawBlk(blocks, x + 1, y, z);
                            float botY = (nb == id) ? (y + getFluidTopH(blocks, liqLvl, x + 1, y, z, id)) : y;
                            if (y + topH > botY + 0.01f) {
                                if (isLod) drawFaceLod(x + 1, y + topH, z + 1, x + 1, y + topH, z, x + 1, botY, z, x + 1, botY, z + 1, lodLitRGB[id][5], px, eyeY, pz, sinY, cosY, sinP, cosP, fov);
                                else drawFaceTex(x + 1, y + topH, z + 1, x + 1, y + topH, z, x + 1, botY, z, x + 1, botY, z + 1, texRGB[id][1], false, 0.75f * liqLight, px, eyeY, pz, sinY, cosY, sinP, cosP, fov);
                            }
                        }
                        continue;
                    }

                    if ((id >= 40 && id <= 52) || (id >= 64 && id <= 69)) {
                        if (!isLod) drawSpecialBlock(blocks, id, x, y, z, liveDayLight, px, eyeY, pz, sinY, cosY, sinP, cosP, fov);
                        continue;
                    }

                    boolean isInner = yInner && zInner && (x > 0 && x < W - 1);

                    // Верхняя грань: Greedy Meshing со штампами без обнуления массива
                    if (checkTopFace && (isInner ? isTransparentOrSpecial(blocks[wIdx + strideY]) : (getBlk(blocks, x, y + 1, z) == 0))) {
                        if (!isLod) {
                            if (nearGreedyStamp[gIdx] != gStamp) {
                                if (distSq > 6.25f && !isRotUV(id, 0) && id != 8 && id != 16 && id != 19 && !(id >= 20 && id <= 39)) {
                                    int runW = 1;
                                    while (runW < 4 && x + runW <= x1 && nearGreedyStamp[gIdx + runW] != gStamp && canMergeNearTop(blocks, x + runW, y, z, id, px, pz, texDistSq)) runW++;
                                    int runD = 1;
                                    boolean canGrowZ = true;
                                    while (runD < 4 && z + runD <= z1 && canGrowZ) {
                                        int rowOff = (z + runD - z0) * spanW + (x - x0);
                                        for (int kx = 0; kx < runW; kx++) {
                                            if (nearGreedyStamp[rowOff + kx] == gStamp || !canMergeNearTop(blocks, x + kx, y, z + runD, id, px, pz, texDistSq)) { canGrowZ = false; break; }
                                        }
                                        if (canGrowZ) runD++;
                                    }
                                    for (int kz = 0; kz < runD; kz++) {
                                        int rowOff = (z + kz - z0) * spanW + (x - x0);
                                        for (int kx = 0; kx < runW; kx++) nearGreedyStamp[rowOff + kx] = gStamp;
                                    }
                                    drawFaceTexTiled(x, y + 1, z + runD, x + runW, y + 1, z + runD, x + runW, y + 1, z, x, y + 1, z, getFacePixels(id, 0), liveDayLight, (float) runW, (float) runD, px, eyeY, pz, sinY, cosY, sinP, cosP, fov);
                                } else {
                                    drawFaceTex(x, y + 1, z + 1, x + 1, y + 1, z + 1, x + 1, y + 1, z, x, y + 1, z, getFacePixels(id, 0), isRotUV(id, 0), liveDayLight, px, eyeY, pz, sinY, cosY, sinP, cosP, fov);
                                }
                            }
                        } else if (lodGreedyStamp[gIdx] != gStamp) {
                            int runW = 1;
                            while (x + runW <= x1 && lodGreedyStamp[gIdx + runW] != gStamp && canMergeLodTop(blocks, x + runW, y, z, tb, px, pz, texDistSq)) runW++;
                            int runD = 1;
                            boolean canGrowZ = true;
                            while (z + runD <= z1 && canGrowZ) {
                                int rowOff = (z + runD - z0) * spanW + (x - x0);
                                for (int kx = 0; kx < runW; kx++) {
                                    if (lodGreedyStamp[rowOff + kx] == gStamp || !canMergeLodTop(blocks, x + kx, y, z + runD, tb, px, pz, texDistSq)) { canGrowZ = false; break; }
                                }
                                if (canGrowZ) runD++;
                            }
                            for (int kz = 0; kz < runD; kz++) {
                                int rowOff = (z + kz - z0) * spanW + (x - x0);
                                for (int kx = 0; kx < runW; kx++) lodGreedyStamp[rowOff + kx] = gStamp;
                            }
                            drawFaceLod(x, y + 1, z + runD, x + runW, y + 1, z + runD, x + runW, y + 1, z, x, y + 1, z, lodLitRGB[tb][0], px, eyeY, pz, sinY, cosY, sinP, cosP, fov);
                        }
                    }

                    if (checkBotFace && (isInner ? isTransparentOrSpecial(blocks[wIdx - strideY]) : (getBlk(blocks, x, y - 1, z) == 0))) {
                        if (isLod) drawFaceLod(x, y, z, x + 1, y, z, x + 1, y, z + 1, x, y, z + 1, lodLitRGB[tb][1], px, eyeY, pz, sinY, cosY, sinP, cosP, fov);
                        else drawFaceTex(x, y, z, x + 1, y, z, x + 1, y, z + 1, x, y, z + 1, getFacePixels(id, 1), isRotUV(id, 1), 0.55f * liveDayLight, px, eyeY, pz, sinY, cosY, sinP, cosP, fov);
                    }
                    if (pz < z && (isInner ? isTransparentOrSpecial(blocks[wIdx - W]) : (getBlk(blocks, x, y, z - 1) == 0))) {
                        if (isLod) drawFaceLod(x + 1, y + 1, z, x, y + 1, z, x, y, z, x + 1, y, z, lodLitRGB[tb][2], px, eyeY, pz, sinY, cosY, sinP, cosP, fov);
                        else drawFaceTex(x + 1, y + 1, z, x, y + 1, z, x, y, z, x + 1, y, z, getFacePixels(id, 2), isRotUV(id, 2), 0.82f * liveDayLight, px, eyeY, pz, sinY, cosY, sinP, cosP, fov);
                    }
                    if (pz > z + 1 && (isInner ? isTransparentOrSpecial(blocks[wIdx + W]) : (getBlk(blocks, x, y, z + 1) == 0))) {
                        if (isLod) drawFaceLod(x, y + 1, z + 1, x + 1, y + 1, z + 1, x + 1, y, z + 1, x, y, z + 1, lodLitRGB[tb][3], px, eyeY, pz, sinY, cosY, sinP, cosP, fov);
                        else drawFaceTex(x, y + 1, z + 1, x + 1, y + 1, z + 1, x + 1, y, z + 1, x, y, z + 1, getFacePixels(id, 3), isRotUV(id, 3), 0.82f * liveDayLight, px, eyeY, pz, sinY, cosY, sinP, cosP, fov);
                    }
                    if (px < x && (isInner ? isTransparentOrSpecial(blocks[wIdx - 1]) : (getBlk(blocks, x - 1, y, z) == 0))) {
                        if (isLod) drawFaceLod(x, y + 1, z, x, y + 1, z + 1, x, y, z + 1, x, y, z, lodLitRGB[tb][4], px, eyeY, pz, sinY, cosY, sinP, cosP, fov);
                        else drawFaceTex(x, y + 1, z, x, y + 1, z + 1, x, y, z + 1, x, y, z, getFacePixels(id, 4), isRotUV(id, 4), 0.72f * liveDayLight, px, eyeY, pz, sinY, cosY, sinP, cosP, fov);
                    }
                    if (px > x + 1 && (isInner ? isTransparentOrSpecial(blocks[wIdx + 1]) : (getBlk(blocks, x + 1, y, z) == 0))) {
                        if (isLod) drawFaceLod(x + 1, y + 1, z + 1, x + 1, y + 1, z, x + 1, y, z, x + 1, y, z + 1, lodLitRGB[tb][5], px, eyeY, pz, sinY, cosY, sinP, cosP, fov);
                        else drawFaceTex(x + 1, y + 1, z + 1, x + 1, y + 1, z, x + 1, y, z, x + 1, y, z + 1, getFacePixels(id, 5), isRotUV(id, 5), 0.72f * liveDayLight, px, eyeY, pz, sinY, cosY, sinP, cosP, fov);
                    }
                }
            }
        }

        if (hitX != -1) drawBlockOutline(hitX, hitY, hitZ, px, eyeY, pz, sinY, cosY, sinP, cosP, fov);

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
                drawMob(m, mdSq > texDistSq, liveDayLight, px, eyeY, pz, sinY, cosY, sinP, cosP, fov);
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
                        float x0w = nearC.x - px, y0w = (nearC.y + 0.5f) - eyeY, z0w = nearC.z - pz;
                        float bx0 = x0w * cosY - z0w * sinY, bz0t = x0w * sinY + z0w * cosY;
                        float by0 = y0w * cosP + bz0t * sinP, bz0 = -y0w * sinP + bz0t * cosP;

                        float x1w = m.x - px, y1w = (m.y + m.height * 0.5f) - eyeY, z1w = m.z - pz;
                        float bx1 = x1w * cosY - z1w * sinY, bz1t = x1w * sinY + z1w * cosY;
                        float by1 = y1w * cosP + bz1t * sinP, bz1 = -y1w * sinP + bz1t * cosP;
                        drawLine3DColor(bx0, by0, bz0, bx1, by1, bz1, fov, 0xFFE040FB);
                    }
                }
            }
        }

        int dropCount = drops.size();
        for (int i = 0; i < dropCount; i++) {
            drawDropSprite((DroppedItem) drops.elementAt(i), px, eyeY, pz, sinY, cosY, sinP, cosP, fov, liveDayLight);
        }

        int arrowCount = arrows.size();
        for (int i = 0; i < arrowCount; i++) {
            Arrow a = (Arrow) arrows.elementAt(i);
            float dx0 = a.x - px, dy0 = a.y - eyeY, dz0 = a.z - pz;
            float rx0 = dx0 * cosY - dz0 * sinY, rz0t = dx0 * sinY + dz0 * cosY;
            float ry0 = dy0 * cosP + rz0t * sinP, rz0 = -dy0 * sinP + rz0t * cosP;

            float dx1 = (a.x - a.vx * 1.4f) - px, dy1 = (a.y - a.vy * 1.4f) - eyeY, dz1 = (a.z - a.vz * 1.4f) - pz;
            float rx1 = dx1 * cosY - dz1 * sinY, rz1t = dx1 * sinY + dz1 * cosY;
            float ry1 = dy1 * cosP + rz1t * sinP, rz1 = -dy1 * sinP + rz1t * cosP;
            drawLine3D(rx0, ry0, rz0, rx1, ry1, rz1, fov);
        }

        if (headInWater) {
            for (int i = 0; i < bufLen; i++) {
                int c = screenBuf[i];
                int r = ((c >> 16) & 0xFF) >> 2;
                int gr = ((c >> 8) & 0xFF) >> 1;
                int b = (((c & 0xFF) * 3) >> 2) + 64;
                if (b > 255) b = 255;
                screenBuf[i] = 0xFF000000 | (r << 16) | (gr << 8) | b;
            }
        }

        if (portalTicks > 0) {
            int pProg = (portalTicks > 100) ? 100 : portalTicks;
            int alpha = (pProg * 240) / 100;
            int invA = 256 - alpha;
            int pulse = (int) (Math.sin(portalTicks * 0.35f) * 18);
            int pR, pG, pB;
            if (portalType == 69) {
                pR = 18 + (pulse >> 1);
                pG = 10 + (pulse >> 2);
                pB = 48 + pulse;
            } else {
                pR = 162 + pulse;
                pG = 20;
                pB = 224 + (pulse >> 1);
            }
            if (pR < 0) pR = 0; else if (pR > 255) pR = 255;
            if (pG < 0) pG = 0; else if (pG > 255) pG = 255;
            if (pB < 0) pB = 0; else if (pB > 255) pB = 255;
            int prA = pR * alpha;
            int pgA = pG * alpha;
            int pbA = pB * alpha;
            for (int i = 0; i < bufLen; i++) {
                int c = screenBuf[i];
                int r = ((((c >> 16) & 0xFF) * invA) + prA) >> 8;
                int gr = ((((c >> 8) & 0xFF) * invA) + pgA) >> 8;
                int b = (((c & 0xFF) * invA) + pbA) >> 8;
                screenBuf[i] = 0xFF000000 | (r << 16) | (gr << 8) | b;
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

    private boolean canMergeNearTop(byte[] blocks, int x, int y, int z, byte targetId, float px, float pz, int texDistSq) {
        byte id = blocks[(y * WorldGen.D + z) * WorldGen.W + x];
        if (id != targetId) return false;
        if (getBlk(blocks, x, y + 1, z) != 0) return false;
        float dx = (x + 0.5f) - px, dz = (z + 0.5f) - pz;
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

    private void drawMiniMobInSpawner(int mobType, float mx, float my, float mz, float angle,
        float ex, float ey, float ez, float sinY, float cosY, float sinP, float cosP, float fov) {
        if (mobType < 0 || mobType >= 10) mobType = Mob.TYPE_BLAZE;
        float hw = 0.16f, hh = 0.42f;
        if (mobType == Mob.TYPE_CHICKEN) { hw = 0.15f; hh = 0.22f; }
        else if (mobType == Mob.TYPE_PIG) { hw = 0.19f; hh = 0.24f; }
        else if (mobType == Mob.TYPE_MAGMA) { hw = 0.19f; hh = 0.36f; }
        else if (mobType == Mob.TYPE_SKELETON) { hw = 0.13f; hh = 0.44f; }
        else if (mobType == Mob.TYPE_ENDERMAN) { hw = 0.11f; hh = 0.48f; }
        else if (mobType == Mob.TYPE_SPIDER) { hw = 0.24f; hh = 0.16f; }
        else if (mobType == Mob.TYPE_CRYSTAL) { hw = 0.20f; hh = 0.40f; }
        else if (mobType == Mob.TYPE_DRAGON) { hw = 0.24f; hh = 0.18f; }
        float s = (float) Math.sin(angle), c = (float) Math.cos(angle);
        float rx1 = -hw * c - (-hw) * s, rz1 = -hw * s + (-hw) * c;
        float rx2 =  hw * c - (-hw) * s, rz2 =  hw * s + (-hw) * c;
        float rx3 =  hw * c -   hw  * s, rz3 =  hw * s +   hw  * c;
        float rx4 = -hw * c -   hw  * s, rz4 = -hw * s +   hw  * c;

        int[] topTex   = mobTexRGB[mobType][0];
        int[] sideTex  = mobTexRGB[mobType][1];
        int[] frontTex = mobTexRGB[mobType][2];
        int[] backTex  = mobTexRGB[mobType][3];
        drawFaceTexAlpha(mx + rx1, my + hh, mz + rz1, mx + rx2, my + hh, mz + rz2, mx + rx2, my, mz + rz2, mx + rx1, my, mz + rz1, frontTex, false, 1.0f, ex, ey, ez, sinY, cosY, sinP, cosP, fov);
        drawFaceTexAlpha(mx + rx3, my + hh, mz + rz3, mx + rx4, my + hh, mz + rz4, mx + rx4, my, mz + rz4, mx + rx3, my, mz + rz3, backTex,  false, 0.9f, ex, ey, ez, sinY, cosY, sinP, cosP, fov);
        drawFaceTexAlpha(mx + rx4, my + hh, mz + rz4, mx + rx1, my + hh, mz + rz1, mx + rx1, my, mz + rz1, mx + rx4, my, mz + rz4, sideTex,  false, 0.85f, ex, ey, ez, sinY, cosY, sinP, cosP, fov);
        drawFaceTexAlpha(mx + rx2, my + hh, mz + rz2, mx + rx3, my + hh, mz + rz3, mx + rx3, my, mz + rz3, mx + rx2, my, mz + rz2, sideTex,  false, 0.85f, ex, ey, ez, sinY, cosY, sinP, cosP, fov);
        drawFaceTexAlpha(mx + rx4, my + hh, mz + rz4, mx + rx3, my + hh, mz + rz3, mx + rx2, my + hh, mz + rz2, mx + rx1, my + hh, mz + rz1, topTex, false, 1.0f, ex, ey, ez, sinY, cosY, sinP, cosP, fov);
    }

    
    private void drawMob(Mob m, boolean isLod, float light,
                         float ex, float ey, float ez, float sinY, float cosY, float sinP, float cosP, float fov) {
        float hwFront = m.frontWidth * 0.5f;
        float hwBack = m.width * 0.5f;
        float hd = m.depth * 0.5f;
        float h = m.height;
        if (m.type == Mob.TYPE_MAGMA) {
            if (!m.onGround) {
                if (m.vy > 0.05f) {
                    h *= 1.18f; hwFront *= 0.90f; hwBack *= 0.90f; hd *= 0.90f;
                } else if (m.vy < -0.10f) {
                    h *= 1.08f; hwFront *= 0.95f; hwBack *= 0.95f; hd *= 0.95f;
                }
            } else if (m.jumpCooldown > 0 && m.jumpCooldown <= 4) {
                h *= 0.78f; hwFront *= 1.13f; hwBack *= 1.13f; hd *= 1.13f;
            }
        }
        float sM = (float) Math.sin(m.yaw);
        float cM = (float) Math.cos(m.yaw);

        float hcf = hwFront * cM, hsf = hwFront * sM;
        float hcb = hwBack * cM, hsb = hwBack * sM;
        float dc = hd * cM, ds = hd * sM;
        float mx = m.x, my = m.y, mz = m.z;

        // Передние вершины (0,1,4,5) используют hwFront, задние (2,3,6,7) — hwBack (трапеция для дракона)
        mWx[0] = mx - hcf + ds; mWy[0] = my;     mWz[0] = mz + hsf + dc;
        mWx[1] = mx + hcf + ds; mWy[1] = my;     mWz[1] = mz - hsf + dc;
        mWx[2] = mx + hcb - ds; mWy[2] = my;     mWz[2] = mz - hsb - dc;
        mWx[3] = mx - hcb - ds; mWy[3] = my;     mWz[3] = mz + hsb - dc;
        mWx[4] = mWx[0];        mWy[4] = my + h; mWz[4] = mWz[0];
        mWx[5] = mWx[1];        mWy[5] = my + h; mWz[5] = mWz[1];
        mWx[6] = mWx[2];        mWy[6] = my + h; mWz[6] = mWz[2];
        mWx[7] = mWx[3];        mWy[7] = my + h; mWz[7] = mWz[3];

        boolean isHurt = m.hurtTicks > 0;
        for (int f = 0; f < 6; f++) {
            int i0 = MOB_FIDX[f][0], i1 = MOB_FIDX[f][1], i2 = MOB_FIDX[f][2], i3 = MOB_FIDX[f][3];
            float sh = MOB_FSHADE[f] * light;
            if (isLod) {
                int c = isHurt ? 0xFFFF3333 : mobTexRGB[m.type][MOB_TEX_SLOT[f]][27];
                int shInt = (int) (sh * 256);
                int r = (((c >> 16) & 0xFF) * shInt) >> 8;
                int g = (((c >> 8) & 0xFF) * shInt) >> 8;
                int b = ((c & 0xFF) * shInt) >> 8;
                drawFaceLod(mWx[i0], mWy[i0], mWz[i0], mWx[i1], mWy[i1], mWz[i1],
                            mWx[i2], mWy[i2], mWz[i2], mWx[i3], mWy[i3], mWz[i3],
                            0xFF000000 | (r << 16) | (g << 8) | b, ex, ey, ez, sinY, cosY, sinP, cosP, fov);
            } else {
                int[] srcTex = mobTexRGB[m.type][MOB_TEX_SLOT[f]];
                int[] tex = srcTex;
                if (f == 5 || isHurt) {
                    tex = mobTmpTex;
                    for (int ty = 0; ty < 8; ty++) {
                        int row = ty << 3;
                        for (int tx = 0; tx < 8; tx++) {
                            int sx = (f == 5) ? (7 - tx) : tx;
                            int c = srcTex[row + sx];
                            if (isHurt) {
                                int r = ((c >> 16) & 0xFF) + 120;
                                if (r > 255) r = 255;
                                int g = ((c >> 8) & 0xFF) >> 1;
                                int b = (c & 0xFF) >> 1;
                                c = 0xFF000000 | (r << 16) | (g << 8) | b;
                            }
                            tex[row + tx] = c;
                        }
                    }
                }
                drawFaceTex(mWx[i0], mWy[i0], mWz[i0], mWx[i1], mWy[i1], mWz[i1],
                            mWx[i2], mWy[i2], mWz[i2], mWx[i3], mWy[i3], mWz[i3],
                            tex, false, sh, ex, ey, ez, sinY, cosY, sinP, cosP, fov);
            }
        }
    }

    private void upscale(int[] src, int rw, int rh, int[] dst, int fw, int fh, int scale) {
        if (scale == 50) {
            int maxFillX = (rw << 1);
            if (maxFillX > fw) maxFillX = fw;
            for (int sy = 0; sy < rh; sy++) {
                int fy0 = sy << 1;
                if (fy0 >= fh) break;
                int srcRow = sy * rw;
                int dstRow = fy0 * fw;
                int fx = 0;
                for (int sx = 0; sx < rw && fx < fw; sx++) {
                    int c = src[srcRow + sx];
                    dst[dstRow + fx++] = c;
                    if (fx < fw) dst[dstRow + fx++] = c;
                }
                if (maxFillX < fw) {
                    int lastC = dst[dstRow + maxFillX - 1];
                    while (fx < fw) dst[dstRow + fx++] = lastC;
                }
                if (fy0 + 1 < fh) {
                    System.arraycopy(dst, dstRow, dst, dstRow + fw, fw);
                }
            }
            int lastValidY = (rh << 1) - 1;
            if (lastValidY < fh - 1) {
                int srcOff = lastValidY * fw;
                for (int fy = lastValidY + 1; fy < fh; fy++) {
                    System.arraycopy(dst, srcOff, dst, fy * fw, fw);
                }
            }
            return;
        }
        if (scale == 25) {
            int maxFillX = (rw << 2);
            if (maxFillX > fw) maxFillX = fw;
            for (int sy = 0; sy < rh; sy++) {
                int fy0 = sy << 2;
                if (fy0 >= fh) break;
                int srcRow = sy * rw;
                int dstRow = fy0 * fw;
                int fx = 0;
                for (int sx = 0; sx < rw && fx < fw; sx++) {
                    int c = src[srcRow + sx];
                    dst[dstRow + fx++] = c;
                    if (fx < fw) dst[dstRow + fx++] = c;
                    if (fx < fw) dst[dstRow + fx++] = c;
                    if (fx < fw) dst[dstRow + fx++] = c;
                }
                if (maxFillX < fw) {
                    int lastC = dst[dstRow + maxFillX - 1];
                    while (fx < fw) dst[dstRow + fx++] = lastC;
                }
                for (int r = 1; r < 4 && fy0 + r < fh; r++) {
                    System.arraycopy(dst, dstRow, dst, dstRow + r * fw, fw);
                }
            }
            int lastValidY = (rh << 2) - 1;
            if (lastValidY < fh - 1) {
                int srcOff = lastValidY * fw;
                for (int fy = lastValidY + 1; fy < fh; fy++) {
                    System.arraycopy(dst, srcOff, dst, fy * fw, fw);
                }
            }
            return;
        }
        for (int fy = 0; fy < fh; fy++) {
            int srcRow = ((fy * rh) / fh) * rw;
            int dstRow = fy * fw;
            for (int fx = 0; fx < fw; fx++) dst[dstRow + fx] = src[srcRow + (fx * rw) / fw];
        }
    }

    private void drawBlockOutline(int bx, int by, int bz, float ex, float ey, float ez,
                                  float sinY, float cosY, float sinP, float cosP, float fov) {
        float e = 0.004f;
        float x0 = bx - e - ex, y0 = by - e - ey, z0 = bz - e - ez;
        float x1 = bx + 1 + e - ex, y1 = by + 1 + e - ey, z1 = bz + 1 + e - ez;

        mWx[0] = x0; mWy[0] = y0; mWz[0] = z0;
        mWx[1] = x1; mWy[1] = y0; mWz[1] = z0;
        mWx[2] = x1; mWy[2] = y1; mWz[2] = z0;
        mWx[3] = x0; mWy[3] = y1; mWz[3] = z0;
        mWx[4] = x0; mWy[4] = y0; mWz[4] = z1;
        mWx[5] = x1; mWy[5] = y0; mWz[5] = z1;
        mWx[6] = x1; mWy[6] = y1; mWz[6] = z1;
        mWx[7] = x0; mWy[7] = y1; mWz[7] = z1;

        for (int i = 0; i < 8; i++) {
            float dx = mWx[i], dy = mWy[i], dz = mWz[i];
            float tz1 = dx * sinY + dz * cosY;
            oRx[i] = dx * cosY - dz * sinY;
            oRy[i] = dy * cosP + tz1 * sinP;
            oRz[i] = -dy * sinP + tz1 * cosP;
        }

        for (int i = 0; i < 12; i++) {
            int a = OUTLINE_E0[i], b = OUTLINE_E1[i];
            drawLine3D(oRx[a], oRy[a], oRz[a], oRx[b], oRy[b], oRz[b], fov);
        }
    }

    private void drawLine3D(float x0, float y0, float z0, float x1, float y1, float z1, float fov) {
        drawLine3DColor(x0, y0, z0, x1, y1, z1, fov, 0xFF000000);
    }

    private void drawLine3DColor(float x0, float y0, float z0, float x1, float y1, float z1, float fov, int color) {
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
        int sx0 = (int) (sw * 0.5f + x0 * fov * iz0);
        int sy0 = (int) (sh * 0.5f - y0 * fov * iz0);
        int sx1 = (int) (sw * 0.5f + x1 * fov * iz1);
        int sy1 = (int) (sh * 0.5f - y1 * fov * iz1);

        int dx = sx1 - sx0;
        int dy = sy1 - sy0;
        int adx = dx < 0 ? -dx : dx;
        int ady = dy < 0 ? -dy : dy;
        int steps = adx > ady ? adx : ady;
        if (steps == 0) return;
        if (steps > 400) steps = 400;

        int iz0Fp = (int) (iz0 * 16777216f);
        int iz1Fp = (int) (iz1 * 16777216f);
        int xFp = sx0 << 12;
        int yFp = sy0 << 12;
        int dxFp = (dx << 12) / steps;
        int dyFp = (dy << 12) / steps;
        int dizFp = (iz1Fp - iz0Fp) / steps;
        int izFp = iz0Fp;
        for (int s = 0; s <= steps; s++) {
            int px = xFp >> 12;
            int py = yFp >> 12;
            if (px >= 0 && px < sw && py >= 0 && py < sh) {
                int idx = py * sw + px;
                if (izFp + 134217 >= invZBuf[idx]) screenBuf[idx] = color;
            }
            xFp += dxFp;
            yFp += dyFp;
            izFp += dizFp;
        }
    }

    private boolean canMergeLodTop(byte[] blocks, int x, int y, int z, int targetTb, float px, float pz, int texDistSq) {
        byte id = blocks[(y * WorldGen.D + z) * WorldGen.W + x];
        if (isTransparentOrSpecial(id) || getTexBlock(id) != targetTb) return false;
        if (getBlk(blocks, x, y + 1, z) != 0) return false;
        float dx = (x + 0.5f) - px, dz = (z + 0.5f) - pz;
        return (dx * dx + dz * dz) > texDistSq;
    }

    private void drawDropSprite(DroppedItem d, float ex, float ey, float ez,
                                float sinY, float cosY, float sinP, float cosP, float fov, float light) {
        boolean flyingEye = d.isFlyingEye;
        float bob = flyingEye ? 0f : (float) Math.sin(d.ageTicks * 0.2f) * 0.06f;
        float dx = d.x - ex, dy = (d.y + (flyingEye ? 0f : 0.22f) + bob) - ey, dz = d.z - ez;
        float rx = dx * cosY - dz * sinY;
        float rz1 = dx * sinY + dz * cosY;
        float ry = dy * cosP + rz1 * sinP;
        float rz = -dy * sinP + rz1 * cosP;
        if (rz <= 0.2f) return;

        float invZ = 1.0f / rz;
        int invZFp = (int) (invZ * 16777216f);
        int cxScr = (int) (sw * 0.5f + rx * fov * invZ);
        int cyScr = (int) (sh * 0.5f - ry * fov * invZ);
        int size = (int) ((flyingEye ? 0.44f : 0.34f) * fov * invZ);
        if (flyingEye) {
            if (size < 4) size = 4;
        } else if (size < 3) {
            return;
        }
        if (size > 80) size = 80;

        int x0 = cxScr - size / 2, y0 = cyScr - size / 2;
        int x1 = x0 + size, y1 = y0 + size;
        int minX = Math.max(0, x0), maxX = Math.min(sw - 1, x1);
        int minY = Math.max(0, y0), maxY = Math.min(sh - 1, y1);
        if (minX >= maxX || minY >= maxY) return;

        boolean isItem = (d.itemId >= ITEM_START);
        boolean alphaDrop = isItem || (d.itemId >= 40 && d.itemId <= 51) || d.itemId == 64 || d.itemId == 65 || d.itemId == 66;
        int[] tex;
        if (isItem) {
            int idx = d.itemId - ITEM_START;
            if (idx < 0 || idx >= ITEM_COUNT) return;
            tex = itemTexRGB[idx][0];
        } else {
            int iconFace = (d.itemId == 8 || d.itemId == 16 || d.itemId == 19 || d.itemId == 20) ? 3
                : ((d.itemId == 1 || d.itemId == 18 || d.itemId == 25 || d.itemId == 26 || d.itemId == 32 || (d.itemId >= 64 && d.itemId <= 69) || (d.itemId >= 40 && d.itemId <= 51 && d.itemId != 47 && d.itemId != 48 && d.itemId != 49)) ? 0 : 1);
            tex = texRGB[d.itemId][iconFace];
        }
        int shInt = flyingEye ? 256 : (int) (light * 256);
        int stepFp = (8 << 12) / size;
        int vStartFp = (minY - y0) * stepFp;
        int uStartFp = (minX - x0) * stepFp;

        if (shInt >= 256 && !alphaDrop) {
            int vFp = vStartFp;
            for (int py = minY; py < maxY; py++) {
                int row = py * sw;
                int tvOff = ((vFp >> 12) & 7) << 3;
                int uFp = uStartFp;
                for (int px = minX; px < maxX; px++) {
                    int idx = row + px;
                    if (invZFp > invZBuf[idx]) {
                        invZBuf[idx] = invZFp;
                        screenBuf[idx] = 0xFF000000 | tex[tvOff | ((uFp >> 12) & 7)];
                    }
                    uFp += stepFp;
                }
                vFp += stepFp;
            }
            return;
        }

        int vFp = vStartFp;
        for (int py = minY; py < maxY; py++) {
            int row = py * sw;
            int tvOff = ((vFp >> 12) & 7) << 3;
            int uFp = uStartFp;
            for (int px = minX; px < maxX; px++) {
                int idx = row + px;
                if (flyingEye || invZFp > invZBuf[idx]) {
                    int c = tex[tvOff | ((uFp >> 12) & 7)];
                    if (alphaDrop && (c & 0x00FFFFFF) == 0) {
                        uFp += stepFp;
                        continue;
                    }
                    if (invZFp > invZBuf[idx]) invZBuf[idx] = invZFp;
                    if (shInt >= 256) {
                        screenBuf[idx] = 0xFF000000 | c;
                    } else {
                        int r = (((c >> 16) & 0xFF) * shInt) >> 8;
                        int g = (((c >> 8) & 0xFF) * shInt) >> 8;
                        int b = ((c & 0xFF) * shInt) >> 8;
                        screenBuf[idx] = 0xFF000000 | (r << 16) | (g << 8) | b;
                    }
                }
                uFp += stepFp;
            }
            vFp += stepFp;
        }
    }

    private byte getBlk(byte[] blocks, int x, int y, int z) {
        if (x < 0 || x >= WorldGen.W || y < 0 || y >= WorldGen.H || z < 0 || z >= WorldGen.D) return 0;
        byte b = blocks[(y * WorldGen.D + z) * WorldGen.W + x];
        return isTransparentOrSpecial(b) ? 0 : b;
    }
    private byte getRawBlk(byte[] blocks, int x, int y, int z) {
        if (x < 0 || x >= WorldGen.W || y < 0 || y >= WorldGen.H || z < 0 || z >= WorldGen.D) return 0;
        return blocks[(y * WorldGen.D + z) * WorldGen.W + x];
    }
    private float getFluidTopH(byte[] blocks, byte[] liqLvl, int x, int y, int z, byte id) {
        if (getRawBlk(blocks, x, y + 1, z) == id) return 1.0f;
        int lvl = (liqLvl != null) ? (liqLvl[(y * WorldGen.D + z) * WorldGen.W + x] & 0xFF) : 0;
        return (lvl == 0) ? 0.88f : Math.max(0.14f, 0.85f - lvl * 0.10f);
    }
    
 
    private void drawFaceLod(float x0, float y0, float z0, float x1, float y1, float z1,
                             float x2, float y2, float z2, float x3, float y3, float z3,
                             int solidColor, float ex, float ey, float ez,
                             float sinY, float cosY, float sinP, float cosP, float fov) {
        qwx[0] = x0; qwy[0] = y0; qwz[0] = z0;
        qwx[1] = x1; qwy[1] = y1; qwz[1] = z1;
        qwx[2] = x2; qwy[2] = y2; qwz[2] = z2;
        qwx[3] = x3; qwy[3] = y3; qwz[3] = z3;
        for (int i = 0; i < 4; i++) {
            float dx = qwx[i] - ex, dy = qwy[i] - ey, dz = qwz[i] - ez;
            float rx = dx * cosY - dz * sinY, rz1 = dx * sinY + dz * cosY;
            cx[i] = rx; cy[i] = dy * cosP + rz1 * sinP; cz[i] = -dy * sinP + rz1 * cosP;
        }
        int n = clipNear(4, 0.15f, false);
        if (n < 3) return;
        float halfW = sw * 0.5f, halfH = sh * 0.5f;
        for (int i = 0; i < n; i++) {
            float inv = 1.0f / nz[i];
            qIz[i] = (int) (inv * 16777216f);
            qsX[i] = halfW + nx[i] * fov * inv;
            qsY[i] = halfH - ny[i] * fov * inv;
        }
        for (int i = 1; i < n - 1; i++) {
            drawTriSolid(qsX[0], qsY[0], qIz[0], qsX[i], qsY[i], qIz[i], qsX[i + 1], qsY[i + 1], qIz[i + 1], solidColor);
        }
    }

    private void drawFaceTex(float x0, float y0, float z0, float x1, float y1, float z1,
                             float x2, float y2, float z2, float x3, float y3, float z3,
                             int[] tex, boolean rotUV, float shade,
                             float ex, float ey, float ez, float sinY, float cosY, float sinP, float cosP, float fov) {
        drawFaceTexInternal(x0, y0, z0, x1, y1, z1, x2, y2, z2, x3, y3, z3, tex, rotUV, shade, 0, 8f, 8f, ex, ey, ez, sinY, cosY, sinP, cosP, fov);
    }

    private void drawFaceTexTiled(float x0, float y0, float z0, float x1, float y1, float z1,
                                  float x2, float y2, float z2, float x3, float y3, float z3,
                                  int[] tex, float shade, float tilesU, float tilesV,
                                  float ex, float ey, float ez, float sinY, float cosY, float sinP, float cosP, float fov) {
        drawFaceTexInternal(x0, y0, z0, x1, y1, z1, x2, y2, z2, x3, y3, z3, tex, false, shade, 0, tilesU * 8f, tilesV * 8f, ex, ey, ez, sinY, cosY, sinP, cosP, fov);
    }

    private void drawFaceTexAlpha(float x0, float y0, float z0, float x1, float y1, float z1,
                                  float x2, float y2, float z2, float x3, float y3, float z3,
                                  int[] tex, boolean rotUV, float shade,
                                  float ex, float ey, float ez, float sinY, float cosY, float sinP, float cosP, float fov) {
        drawFaceTexInternal(x0, y0, z0, x1, y1, z1, x2, y2, z2, x3, y3, z3, tex, rotUV, shade, 1, 8f, 8f, ex, ey, ez, sinY, cosY, sinP, cosP, fov);
    }

    private void drawFaceTexInternal(float x0, float y0, float z0, float x1, float y1, float z1,
                                     float x2, float y2, float z2, float x3, float y3, float z3,
                                     int[] tex, boolean rotUV, float shade, int alphaMode, float maxU, float maxV,
                                     float ex, float ey, float ez, float sinY, float cosY, float sinP, float cosP, float fov) {
        qwx[0] = x0; qwy[0] = y0; qwz[0] = z0;
        qwx[1] = x1; qwy[1] = y1; qwz[1] = z1;
        qwx[2] = x2; qwy[2] = y2; qwz[2] = z2;
        qwx[3] = x3; qwy[3] = y3; qwz[3] = z3;
        if (rotUV) {
            cu[0] = 0f;   cv[0] = maxV;
            cu[1] = 0f;   cv[1] = 0f;
            cu[2] = maxU; cv[2] = 0f;
            cu[3] = maxU; cv[3] = maxV;
        } else {
            cu[0] = 0f;   cv[0] = 0f;
            cu[1] = maxU; cv[1] = 0f;
            cu[2] = maxU; cv[2] = maxV;
            cu[3] = 0f;   cv[3] = maxV;
        }

        for (int i = 0; i < 4; i++) {
            float dx = qwx[i] - ex, dy = qwy[i] - ey, dz = qwz[i] - ez;
            float rx = dx * cosY - dz * sinY, rz1 = dx * sinY + dz * cosY;
            cx[i] = rx; cy[i] = dy * cosP + rz1 * sinP; cz[i] = -dy * sinP + rz1 * cosP;
        }
        int n = clipNear(4, 0.15f, true);
        if (n < 3) return;
        float halfW = sw * 0.5f, halfH = sh * 0.5f;
        for (int i = 0; i < n; i++) {
            float inv = 1.0f / nz[i];
            qIz[i] = (int) (inv * 16777216f);
            qUz[i] = (int) (nu[i] * inv * 1048576f);
            qVz[i] = (int) (nv[i] * inv * 1048576f);
            qsX[i] = halfW + nx[i] * fov * inv;
            qsY[i] = halfH - ny[i] * fov * inv;
        }
        for (int i = 1; i < n - 1; i++) {
            drawTriTex(qsX[0], qsY[0], qIz[0], qUz[0], qVz[0],
                       qsX[i], qsY[i], qIz[i], qUz[i], qVz[i],
                       qsX[i + 1], qsY[i + 1], qIz[i + 1], qUz[i + 1], qVz[i + 1], tex, shade, alphaMode);
        }
    }

    private int clipNear(int count, float nearZ, boolean withUV) {
        int out = 0;
        for (int i = 0; i < count; i++) {
            int j = i + 1;
            if (j == count) j = 0;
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
                              float x2, float y2, int iz2, int solidColor) {
        float dx1 = x1 - x0, dy1 = y1 - y0;
        float dx2 = x2 - x0, dy2 = y2 - y0;
        float area = dx1 * dy2 - dy1 * dx2;
        if (area < 0.5f && area > -0.5f) return;
        float invArea = 1.0f / area;

        float d1iz = (float) (iz1 - iz0);
        float d2iz = (float) (iz2 - iz0);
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
        if (yStart > yEnd) return;

        float dy02 = y2 - y0;
        if (dy02 < 0.0001f) return;
        float dxLong = (x2 - x0) / dy02;
        float dy01 = y1 - y0;
        float dxTop = (dy01 > 0.0001f) ? ((x1 - x0) / dy01) : 0f;
        float dy12 = y2 - y1;
        float dxBot = (dy12 > 0.0001f) ? ((x2 - x1) / dy12) : 0f;

        for (int scrY = yStart; scrY <= yEnd; scrY++) {
            float py = scrY + 0.5f;
            float xa = x0 + (py - y0) * dxLong;
            float xb = (py < y1) ? (x0 + (py - y0) * dxTop) : (x1 + (py - y1) * dxBot);
            if (xa > xb) { t = xa; xa = xb; xb = t; }
            if (xa < 0f) xa = 0f;
            if (xb > sw) xb = sw;
            int xStart = (int) (xa + 0.49999f);
            int xEnd = (int) (xb + 0.49999f) - 1;
            if (xStart > xEnd) continue;
            if (xEnd >= sw) xEnd = sw - 1;

            int iz = rIz0 + (int) (((xStart + 0.5f) - rx0) * dizDxF + (py - ry0) * dizDyF);
            int idx = scrY * sw + xStart;
            int endIdx = scrY * sw + xEnd;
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
                            int[] tex, float shade, int alphaMode) {
        float dx1 = x1 - x0, dy1 = y1 - y0;
        float dx2 = x2 - x0, dy2 = y2 - y0;
        float area = dx1 * dy2 - dy1 * dx2;
        if (area < 0.5f && area > -0.5f) return;
        float invArea = 1.0f / area;

        float d1iz = (float) (iz1 - iz0), d2iz = (float) (iz2 - iz0);
        float d1uz = (float) (uz1 - uz0), d2uz = (float) (uz2 - uz0);
        float d1vz = (float) (vz1 - vz0), d2vz = (float) (vz2 - vz0);

        float dizDxF = (d1iz * dy2 - d2iz * dy1) * invArea;
        float dizDyF = (d2iz * dx1 - d1iz * dx2) * invArea;
        float duzDxF = (d1uz * dy2 - d2uz * dy1) * invArea;
        float duzDyF = (d2uz * dx1 - d1uz * dx2) * invArea;
        float dvzDxF = (d1vz * dy2 - d2vz * dy1) * invArea;
        float dvzDyF = (d2vz * dx1 - d1vz * dx2) * invArea;

        int dizDx = (int) dizDxF;
        int duzDx = (int) duzDxF;
        int dvzDx = (int) dvzDxF;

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
        if (yStart > yEnd) return;

        float dy02 = y2 - y0;
        if (dy02 < 0.0001f) return;
        float dxLong = (x2 - x0) / dy02;
        float dy01 = y1 - y0;
        float dxTop = (dy01 > 0.0001f) ? ((x1 - x0) / dy01) : 0f;
        float dy12 = y2 - y1;
        float dxBot = (dy12 > 0.0001f) ? ((x2 - x1) / dy12) : 0f;

        boolean fastOpaque = (alphaMode == 0 && shInt >= 256);

        for (int scrY = yStart; scrY <= yEnd; scrY++) {
            float py = scrY + 0.5f;
            float xa = x0 + (py - y0) * dxLong;
            float xb = (py < y1) ? (x0 + (py - y0) * dxTop) : (x1 + (py - y1) * dxBot);
            if (xa > xb) { t = xa; xa = xb; xb = t; }
            if (xa < 0f) xa = 0f;
            if (xb > sw) xb = sw;
            int xStart = (int) (xa + 0.49999f);
            int xEnd = (int) (xb + 0.49999f) - 1;
            if (xStart > xEnd) continue;
            if (xEnd >= sw) xEnd = sw - 1;

            float fdx = (xStart + 0.5f) - rx0;
            float fdy = py - ry0;
            int iz = rIz0 + (int) (fdx * dizDxF + fdy * dizDyF);
            int uz = rUz0 + (int) (fdx * duzDxF + fdy * duzDyF);
            int vz = rVz0 + (int) (fdx * dvzDxF + fdy * dvzDyF);

            int idx = scrY * sw + xStart;
            int rem = xEnd - xStart + 1;

            int den0 = iz >> 12;
            if (den0 < 1) den0 = 1;
            int u0 = (uz / den0) << 8;
            int v0 = (vz / den0) << 8;

            while (rem > 0) {
                int stepCnt;
                int spanPixels;
                int nextIz, nextUz, nextVz;
                int u1, v1, duStep, dvStep;

                if (rem == 1) {
                    stepCnt = 1;
                    spanPixels = 1;
                    nextIz = iz; nextUz = uz; nextVz = vz;
                    u1 = u0; v1 = v0;
                    duStep = 0; dvStep = 0;
                } else if (rem > 16) {
                    stepCnt = 16;
                    spanPixels = 16;
                    nextIz = iz + (dizDx << 4);
                    nextUz = uz + (duzDx << 4);
                    nextVz = vz + (dvzDx << 4);
                    int den1 = nextIz >> 12;
                    if (den1 < 1) den1 = 1;
                    u1 = (nextUz / den1) << 8;
                    v1 = (nextVz / den1) << 8;
                    duStep = (u1 - u0) >> 4;
                    dvStep = (v1 - v0) >> 4;
                } else {
                    stepCnt = rem - 1;
                    spanPixels = rem;
                    nextIz = iz + dizDx * stepCnt;
                    nextUz = uz + duzDx * stepCnt;
                    nextVz = vz + dvzDx * stepCnt;
                    int den1 = nextIz >> 12;
                    if (den1 < 1) den1 = 1;
                    u1 = (nextUz / den1) << 8;
                    v1 = (nextVz / den1) << 8;
                    duStep = (u1 - u0) / stepCnt;
                    dvStep = (v1 - v0) / stepCnt;
                }

                int curIz = iz;
                int uFp = u0;
                int vFp = v0;
                if (fastOpaque) {
                    for (int k = 0; k < spanPixels; k++) {
                        if (curIz > invZBuf[idx] && curIz > 16) {
                            invZBuf[idx] = curIz;
                            screenBuf[idx] = 0xFF000000 | tex[((vFp >> 13) & 56) | ((uFp >> 16) & 7)];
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
                            if (shInt >= 256) {
                                screenBuf[idx] = 0xFF000000 | c;
                            } else {
                                int r = (((c >> 16) & 0xFF) * shInt) >> 8;
                                int g = (((c >> 8) & 0xFF) * shInt) >> 8;
                                int b = ((c & 0xFF) * shInt) >> 8;
                                screenBuf[idx] = 0xFF000000 | (r << 16) | (g << 8) | b;
                            }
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