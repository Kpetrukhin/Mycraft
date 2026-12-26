import javax.microedition.lcdui.*;
import java.util.Vector;

public class Renderer3D {
    public static final int MAX_BLOCK_ID = 65;
    public static final int ITEM_START = 101;
    public static final int ITEM_COUNT = 90;
    private boolean[] nearGreedyVis;
    private byte[] visMark;
    private int[] ffQueue;
    private float spinAngle = 0f;
    private Vector currentSpawners = null;

    public int[][][] texRGB = new int[MAX_BLOCK_ID + 1][4][64];
    public int[] furnaceLitFront = new int[64];
    public int[][][] itemTexRGB = new int[ITEM_COUNT][1][64];
    public int[][][] mobTexRGB = new int[6][4][64];

    public int[][] lodBaseRGB = new int[MAX_BLOCK_ID + 1][6];
    public int[][] lodLitRGB = new int[MAX_BLOCK_ID + 1][6];

    public Image[] blockIcons = new Image[MAX_BLOCK_ID + 1];
    public Image[] itemIcons = new Image[ITEM_COUNT];
    public Image playerSprite = null;
    public Image menuBgTile = null;

    private int lastLightBucket = -1;
    private float cachedDayLight = 1.0f;
    private int cachedSkyColor = 0xFF87CEEB;

    private int[] smallBuf;
    private int[] fullBuf;
    private int[] screenBuf;
    private int[] invZBuf;
    private boolean[] greedyVis;
    private int sw, sh;

    private float[] cx = new float[8], cy = new float[8], cz = new float[8];
    private float[] cu = new float[8], cv = new float[8];
    private float[] nx = new float[8], ny = new float[8], nz = new float[8];
    private float[] nu = new float[8], nv = new float[8];

    public Renderer3D() {
        loadTextures();
    }

    public void forceLightUpdate() {
        lastLightBucket = -1;
    }

    public Image getIcon(int id) {
        if (id >= 1 && id <= MAX_BLOCK_ID) return blockIcons[id];
        if (id >= ITEM_START && id < ITEM_START + ITEM_COUNT) return itemIcons[id - ITEM_START];
        return null;
    }

    public static boolean isTransparentOrSpecial(int id) {
        return id == 0 || id == 18 || id == 32 || (id >= 40 && id <= 52) || id == 64 || id == 65;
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
            else if (b == 1 || b == 18 || b == 25 || b == 26 || b == 32 || b == 64 || b == 65 || (b >= 40 && b <= 51 && b != 47 && b != 48 && b != 49)) iconFace = 0;
            int[] src8 = texRGB[tb][iconFace];
            int[] dst16 = new int[256];
            for (int y = 0; y < 16; y++) {
                for (int x = 0; x < 16; x++) {
                    int c = src8[((y >> 1) << 3) + (x >> 1)];
                    if ((b >= 40 && b <= 51 || b == 64 || b == 65) && (c & 0x00FFFFFF) == 0) dst16[y * 16 + x] = 0x00000000;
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
                        if (c == 8) idx = r * 10 + 9;
                        else if (r < 7) idx = r * 8 + c;
                        else idx = r * 10 + c;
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
            // Дублирующиеся позиции в ITEM_NAMES (162..169)
            int[][] aliases = {
                {61, 41}, {62, 50}, {63, 51}, {64, 54},
                {65, 38}, {66, 46}, {67, 47}, {68, 54}
            };
            for (int i = 0; i < aliases.length; i++) {
                int dst = aliases[i][0], src = aliases[i][1];
                if (itemIcons[dst] == null && itemIcons[src] != null) {
                    itemIcons[dst] = itemIcons[src];
                    itemTexRGB[dst][0] = itemTexRGB[src][0];
                }
            }
        } catch (Exception e) {}

        // Спрайты 6 мобов из mobs.png (48x32)
        try {
            Image mImg = Image.createImage("/mobs.png");
            int[][] coords = {{0, 0}, {16, 0}, {0, 16}, {16, 16}, {32, 0}, {32, 16}};
            for (int m = 0; m < 6; m++) {
                int ox = coords[m][0], oy = coords[m][1];
                if (ox + 16 <= mImg.getWidth() && oy + 16 <= mImg.getHeight()) {
                    mImg.getRGB(mobTexRGB[m][0], 0, 8, ox,     oy,     8, 8);
                    mImg.getRGB(mobTexRGB[m][1], 0, 8, ox + 8, oy,     8, 8);
                    mImg.getRGB(mobTexRGB[m][2], 0, 8, ox,     oy + 8, 8, 8);
                    mImg.getRGB(mobTexRGB[m][3], 0, 8, ox + 8, oy + 8, 8, 8);
                }
            }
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

    private void updateLazyLightIfNeeded(int worldTime) {
        int bucket = worldTime / 200;
        if (bucket == lastLightBucket) return;
        lastLightBucket = bucket;
        cachedDayLight = calcDayLight(bucket * 200);

        int sr = (int) (135 * cachedDayLight);
        int sg = (int) (206 * cachedDayLight);
        int sb = (int) (235 * cachedDayLight + 20 * (1f - cachedDayLight));
        cachedSkyColor = 0xFF000000 | (sr << 16) | (sg << 8) | sb;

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

    private void drawSpecialBlock(int id, int x, int y, int z, float light,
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
        // 51 Портал в Ад
        if (id == 51) {
            int[] tex = texRGB[51][0];
            drawFaceTex(x, y + 1, z + 0.5f, x + 1, y + 1, z + 0.5f, x + 1, y, z + 0.5f, x, y, z + 0.5f, tex, false, 1.0f, ex, ey, ez, sinY, cosY, sinP, cosP, fov);
            drawFaceTex(x + 1, y + 1, z + 0.5f, x, y + 1, z + 0.5f, x, y, z + 0.5f, x + 1, y, z + 0.5f, tex, false, 1.0f, ex, ey, ez, sinY, cosY, sinP, cosP, fov);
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
        // 65 Саженец дуба: крест X (как высокая трава)
        if (id == 65) {
            int[] tex = texRGB[65][0];
            drawFaceTexAlpha(x + 0.15f, y + 1f, z + 0.15f, x + 0.85f, y + 1f, z + 0.85f, x + 0.85f, y, z + 0.85f, x + 0.15f, y, z + 0.15f, tex, false, light, ex, ey, ez, sinY, cosY, sinP, cosP, fov);
            drawFaceTexAlpha(x + 0.85f, y + 1f, z + 0.85f, x + 0.15f, y + 1f, z + 0.15f, x + 0.15f, y, z + 0.15f, x + 0.85f, y, z + 0.85f, tex, false, light, ex, ey, ez, sinY, cosY, sinP, cosP, fov);
            drawFaceTexAlpha(x + 0.15f, y + 1f, z + 0.85f, x + 0.85f, y + 1f, z + 0.15f, x + 0.85f, y, z + 0.15f, x + 0.15f, y, z + 0.85f, tex, false, light, ex, ey, ez, sinY, cosY, sinP, cosP, fov);
            drawFaceTexAlpha(x + 0.85f, y + 1f, z + 0.15f, x + 0.15f, y + 1f, z + 0.85f, x + 0.15f, y, z + 0.85f, x + 0.85f, y, z + 0.15f, tex, false, light, ex, ey, ez, sinY, cosY, sinP, cosP, fov);
            return;
        }
    }
    
        // Flood-Fill от головы камеры: помечает только блоки, реально достижимые по воздуху/прозрачным блокам.
    // Закрытые пещеры и толща камня под землёй полностью отсекаются до рендера!

    private void computeVisibleFloodFill(byte[] blocks, int x0, int y0, int z0, int x1, int y1, int z1,
                                         float px, float eyeY, float pz) {
        int spanX = x1 - x0 + 1;
        int spanY = y1 - y0 + 1;
        int spanZ = z1 - z0 + 1;
        int total = spanX * spanY * spanZ;
        if (visMark == null || visMark.length < total) visMark = new byte[total];
        if (ffQueue == null || ffQueue.length < total) ffQueue = new int[total];
        for (int i = 0; i < total; i++) visMark[i] = 0;

        int sx = Math.max(x0, Math.min(x1, (int) Math.floor(px)));
        int sy = Math.max(y0, Math.min(y1, (int) Math.floor(eyeY)));
        int sz = Math.max(z0, Math.min(z1, (int) Math.floor(pz)));

        int startIdx = ((sy - y0) * spanZ + (sz - z0)) * spanX + (sx - x0);
        visMark[startIdx] = 2; // 2 = воздух/прозрачный блок (волна идёт дальше), 1 = видимый твёрдый блок
        int head = 0, tail = 0;
        ffQueue[tail++] = startIdx;

        int strideZ = spanX;
        int strideY = spanX * spanZ;

        while (head < tail) {
            int cur = ffQueue[head++];
            int rem = cur % strideY;
            int ly = cur / strideY;
            int lz = rem / strideZ;
            int lx = rem % strideZ;

            // 6 соседей (без создания объектов!)
            for (int dir = 0; dir < 6; dir++) {
                int nx = lx, ny = ly, nz = lz;
                if (dir == 0) nx++;
                else if (dir == 1) nx--;
                else if (dir == 2) ny++;
                else if (dir == 3) ny--;
                else if (dir == 4) nz++;
                else nz--;

                if (nx < 0 || nx >= spanX || ny < 0 || ny >= spanY || nz < 0 || nz >= spanZ) continue;
                int nIdx = (ny * spanZ + nz) * spanX + nx;
                if (visMark[nIdx] != 0) continue;

                byte id = blocks[((y0 + ny) * WorldGen.D + (z0 + nz)) * WorldGen.W + (x0 + nx)];
                if (isTransparentOrSpecial(id)) {
                    visMark[nIdx] = 2;
                    ffQueue[tail++] = nIdx;
                } else {
                    visMark[nIdx] = 1; // Упёрлись в твёрдый блок — он видим, но глубже не идём
                }
            }
        }
    }

    public void render(Graphics g, int fullW, int fullH, int resScale, byte[] blocks, byte[] liqLvl, Vector drops, Vector mobs, Vector arrows, Vector spawners,
                       float px, float eyeY, float pz, float yaw, float pitch,
                       int texDist, int lodDist, int worldTime,
                       int hitX, int hitY, int hitZ, boolean headInWater) {
        this.currentSpawners = spawners;
        if (resScale != 1 && resScale != 2 && resScale != 4) resScale = 1;
        sw = Math.max(16, fullW / resScale);
        sh = Math.max(16, fullH / resScale);

        if (smallBuf == null || smallBuf.length != sw * sh) {
            smallBuf = new int[sw * sh];
            invZBuf = new int[sw * sh];
        }
        screenBuf = smallBuf;

        updateLazyLightIfNeeded(worldTime);
        float liveDayLight = calcDayLight(worldTime);
        spinAngle = worldTime * 0.18f;
             

        for (int i = 0; i < screenBuf.length; i++) {
            screenBuf[i] = cachedSkyColor;
            invZBuf[i] = 0;
        }

        float sinY = (float) Math.sin(yaw), cosY = (float) Math.cos(yaw);
        float sinP = (float) Math.sin(pitch), cosP = (float) Math.cos(pitch);
        float fov = sw * 0.85f;

        int maxR = Math.max(texDist, lodDist);
        int texDistSq = texDist * texDist;

        int x0 = Math.max(0, (int) px - maxR), x1 = Math.min(WorldGen.W - 1, (int) px + maxR);
        int y0 = Math.max(0, (int) eyeY - maxR), y1 = Math.min(WorldGen.H - 1, (int) eyeY + maxR);
        int z0 = Math.max(0, (int) pz - maxR), z1 = Math.min(WorldGen.D - 1, (int) pz + maxR);

        // 1. Flood-Fill от головы игрока: отсекает все закрытые пещеры и толщу земли
        computeVisibleFloodFill(blocks, x0, y0, z0, x1, y1, z1, px, eyeY, pz);

        int spanW = x1 - x0 + 1;
        int spanD = z1 - z0 + 1;
        int layerSize = spanW * spanD;
        if (greedyVis == null || greedyVis.length < layerSize) greedyVis = new boolean[layerSize];
        if (nearGreedyVis == null || nearGreedyVis.length < layerSize) nearGreedyVis = new boolean[layerSize];

        float lookX = sinY, lookZ = cosY;
        float rightX = cosY, rightZ = -sinY;
        float absP = Math.abs(pitch);
        float backLimit = -2.2f - absP * 6.0f;
        float sideMult = 1.25f + absP * 2.5f;

        for (int y = y0; y <= y1; y++) {
            int yLayerOff = (y - y0) * layerSize;
            if (eyeY > y + 1) {
                for (int i = 0; i < layerSize; i++) {
                    greedyVis[i] = false;
                    nearGreedyVis[i] = false;
                }
            }
            for (int z = z0; z <= z1; z++) {
                float dz = (z + 0.5f) - pz;
                float dzLook = dz * lookZ;
                float dzRight = dz * rightZ;
                int zOff = (z - z0) * spanW;
                for (int x = x0; x <= x1; x++) {
                    int gIdx = zOff + (x - x0);
                    // Мгновенно пропускаем всё, куда не дошла волна воздуха от камеры
                    if (visMark[yLayerOff + gIdx] == 0) continue;

                    float dx = (x + 0.5f) - px;
                    float fwd = dx * lookX + dzLook;
                    if (fwd < backLimit) continue;
                    float sideOff = dx * rightX + dzRight;
                    if (fwd > 2.5f && (sideOff > fwd * sideMult + 2.5f || sideOff < -fwd * sideMult - 2.5f)) continue;

                    byte id = blocks[(y * WorldGen.D + z) * WorldGen.W + x];
                    if (id == 0) continue;

                    boolean isLod = (dx * dx + dz * dz) > texDistSq;
                    int tb = getTexBlock(id);

                    // Вода (18) и Лава (32): верх + боковые стенки на ступеньках и водопадах
                    if (id == 18 || id == 32) {
                        float topH = getFluidTopH(blocks, liqLvl, x, y, z, id);
                        float liqLight = (id == 32) ? 1.0f : liveDayLight;

                        // Верхняя грань (только если сверху нет такой же жидкости)
                        if (getRawBlk(blocks, x, y + 1, z) != id && eyeY > y + topH) {
                            if (isLod) drawFaceLod(x, y + topH, z + 1, x + 1, y + topH, z + 1, x + 1, y + topH, z, x, y + topH, z, lodLitRGB[id][0], px, eyeY, pz, sinY, cosY, sinP, cosP, fov);
                            else drawFaceTex(x, y + topH, z + 1, x + 1, y + topH, z + 1, x + 1, y + topH, z, x, y + topH, z, texRGB[id][0], false, liqLight, px, eyeY, pz, sinY, cosY, sinP, cosP, fov);
                        }

                        // Боковые грани (рисуются только на ступеньках течения и краях водопада)
                        if (getBlk(blocks, x, y, z - 1) == 0 && pz < z) {
                            byte nb = getRawBlk(blocks, x, y, z - 1);
                            float botY = (nb == id) ? (y + getFluidTopH(blocks, liqLvl, x, y, z - 1, id)) : y;
                            if (y + topH > botY + 0.01f) {
                                if (isLod) drawFaceLod(x + 1, y + topH, z, x, y + topH, z, x, botY, z, x + 1, botY, z, lodLitRGB[id][2], px, eyeY, pz, sinY, cosY, sinP, cosP, fov);
                                else drawFaceTex(x + 1, y + topH, z, x, y + topH, z, x, botY, z, x + 1, botY, z, texRGB[id][1], false, 0.85f * liqLight, px, eyeY, pz, sinY, cosY, sinP, cosP, fov);
                            }
                        }
                        if (getBlk(blocks, x, y, z + 1) == 0 && pz > z + 1) {
                            byte nb = getRawBlk(blocks, x, y, z + 1);
                            float botY = (nb == id) ? (y + getFluidTopH(blocks, liqLvl, x, y, z + 1, id)) : y;
                            if (y + topH > botY + 0.01f) {
                                if (isLod) drawFaceLod(x, y + topH, z + 1, x + 1, y + topH, z + 1, x + 1, botY, z + 1, x, botY, z + 1, lodLitRGB[id][3], px, eyeY, pz, sinY, cosY, sinP, cosP, fov);
                                else drawFaceTex(x, y + topH, z + 1, x + 1, y + topH, z + 1, x + 1, botY, z + 1, x, botY, z + 1, texRGB[id][1], false, 0.85f * liqLight, px, eyeY, pz, sinY, cosY, sinP, cosP, fov);
                            }
                        }
                        if (getBlk(blocks, x - 1, y, z) == 0 && px < x) {
                            byte nb = getRawBlk(blocks, x - 1, y, z);
                            float botY = (nb == id) ? (y + getFluidTopH(blocks, liqLvl, x - 1, y, z, id)) : y;
                            if (y + topH > botY + 0.01f) {
                                if (isLod) drawFaceLod(x, y + topH, z, x, y + topH, z + 1, x, botY, z + 1, x, botY, z, lodLitRGB[id][4], px, eyeY, pz, sinY, cosY, sinP, cosP, fov);
                                else drawFaceTex(x, y + topH, z, x, y + topH, z + 1, x, botY, z + 1, x, botY, z, texRGB[id][1], false, 0.75f * liqLight, px, eyeY, pz, sinY, cosY, sinP, cosP, fov);
                            }
                        }
                        if (getBlk(blocks, x + 1, y, z) == 0 && px > x + 1) {
                            byte nb = getRawBlk(blocks, x + 1, y, z);
                            float botY = (nb == id) ? (y + getFluidTopH(blocks, liqLvl, x + 1, y, z, id)) : y;
                            if (y + topH > botY + 0.01f) {
                                if (isLod) drawFaceLod(x + 1, y + topH, z + 1, x + 1, y + topH, z, x + 1, botY, z, x + 1, botY, z + 1, lodLitRGB[id][5], px, eyeY, pz, sinY, cosY, sinP, cosP, fov);
                                else drawFaceTex(x + 1, y + topH, z + 1, x + 1, y + topH, z, x + 1, botY, z, x + 1, botY, z + 1, texRGB[id][1], false, 0.75f * liqLight, px, eyeY, pz, sinY, cosY, sinP, cosP, fov);
                            }
                        }
                        continue;
                    }

                    // Нестандартные/прозрачные блоки (40..52, 64, 65) в ЛОДах скрыты
                    if ((id >= 40 && id <= 52) || id == 64 || id == 65) {
                        if (!isLod) drawSpecialBlock(id, x, y, z, liveDayLight, px, eyeY, pz, sinY, cosY, sinP, cosP, fov);
                        continue;
                    }

                    // Верхняя грань: Greedy Meshing работает И в ближней текстурной зоне, И в ЛОДах!
                                        if (getBlk(blocks, x, y + 1, z) == 0 && eyeY > y + 1) {
                        if (!isLod) {
                            float distSq = dx * dx + dz * dz;
                            if (distSq > 6.25f && !nearGreedyVis[gIdx] && !isRotUV(id, 0) && id != 8 && id != 16 && id != 19 && !(id >= 20 && id <= 39)) {
                                int runW = 1;
                                while (runW < 4 && x + runW <= x1 && !nearGreedyVis[gIdx + runW] && canMergeNearTop(blocks, x + runW, y, z, id, px, pz, texDistSq)) runW++;
                                int runD = 1;
                                boolean canGrowZ = true;
                                while (runD < 4 && z + runD <= z1 && canGrowZ) {
                                    int rowOff = (z + runD - z0) * spanW + (x - x0);
                                    for (int kx = 0; kx < runW; kx++) {
                                        if (nearGreedyVis[rowOff + kx] || !canMergeNearTop(blocks, x + kx, y, z + runD, id, px, pz, texDistSq)) { canGrowZ = false; break; }
                                    }
                                    if (canGrowZ) runD++;
                                }
                                for (int kz = 0; kz < runD; kz++) {
                                    int rowOff = (z + kz - z0) * spanW + (x - x0);
                                    for (int kx = 0; kx < runW; kx++) nearGreedyVis[rowOff + kx] = true;
                                }
                                drawFaceTexTiled(x, y + 1, z + runD, x + runW, y + 1, z + runD, x + runW, y + 1, z, x, y + 1, z, getFacePixels(id, 0), 1.0f * liveDayLight, (float) runW, (float) runD, px, eyeY, pz, sinY, cosY, sinP, cosP, fov);
                            } else if (!nearGreedyVis[gIdx]) {
                                drawFaceTex(x, y + 1, z + 1, x + 1, y + 1, z + 1, x + 1, y + 1, z, x, y + 1, z, getFacePixels(id, 0), isRotUV(id, 0), 1.0f * liveDayLight, px, eyeY, pz, sinY, cosY, sinP, cosP, fov);
                            }
                        } else {
                            if (!greedyVis[gIdx]) {
                                int runW = 1;
                                while (x + runW <= x1 && !greedyVis[gIdx + runW] && canMergeLodTop(blocks, x + runW, y, z, tb, px, pz, texDistSq)) runW++;
                                int runD = 1;
                                boolean canGrowZ = true;
                                while (z + runD <= z1 && canGrowZ) {
                                    int rowOff = (z + runD - z0) * spanW + (x - x0);
                                    for (int kx = 0; kx < runW; kx++) {
                                        if (greedyVis[rowOff + kx] || !canMergeLodTop(blocks, x + kx, y, z + runD, tb, px, pz, texDistSq)) { canGrowZ = false; break; }
                                    }
                                    if (canGrowZ) runD++;
                                }
                                for (int kz = 0; kz < runD; kz++) {
                                    int rowOff = (z + kz - z0) * spanW + (x - x0);
                                    for (int kx = 0; kx < runW; kx++) greedyVis[rowOff + kx] = true;
                                }
                                drawFaceLod(x, y + 1, z + runD, x + runW, y + 1, z + runD, x + runW, y + 1, z, x, y + 1, z, lodLitRGB[tb][0], px, eyeY, pz, sinY, cosY, sinP, cosP, fov);
                            }
                        }
                    }

                    if (getBlk(blocks, x, y - 1, z) == 0 && eyeY < y) {
                        if (isLod) drawFaceLod(x, y, z, x + 1, y, z, x + 1, y, z + 1, x, y, z + 1, lodLitRGB[tb][1], px, eyeY, pz, sinY, cosY, sinP, cosP, fov);
                        else drawFaceTex(x, y, z, x + 1, y, z, x + 1, y, z + 1, x, y, z + 1, getFacePixels(id, 1), isRotUV(id, 1), 0.55f * liveDayLight, px, eyeY, pz, sinY, cosY, sinP, cosP, fov);
                    }
                    if (getBlk(blocks, x, y, z - 1) == 0 && pz < z) {
                        if (isLod) drawFaceLod(x + 1, y + 1, z, x, y + 1, z, x, y, z, x + 1, y, z, lodLitRGB[tb][2], px, eyeY, pz, sinY, cosY, sinP, cosP, fov);
                        else drawFaceTex(x + 1, y + 1, z, x, y + 1, z, x, y, z, x + 1, y, z, getFacePixels(id, 2), isRotUV(id, 2), 0.82f * liveDayLight, px, eyeY, pz, sinY, cosY, sinP, cosP, fov);
                    }
                    if (getBlk(blocks, x, y, z + 1) == 0 && pz > z + 1) {
                        if (isLod) drawFaceLod(x, y + 1, z + 1, x + 1, y + 1, z + 1, x + 1, y, z + 1, x, y, z + 1, lodLitRGB[tb][3], px, eyeY, pz, sinY, cosY, sinP, cosP, fov);
                        else drawFaceTex(x, y + 1, z + 1, x + 1, y + 1, z + 1, x + 1, y, z + 1, x, y, z + 1, getFacePixels(id, 3), isRotUV(id, 3), 0.82f * liveDayLight, px, eyeY, pz, sinY, cosY, sinP, cosP, fov);
                    }
                    if (getBlk(blocks, x - 1, y, z) == 0 && px < x) {
                        if (isLod) drawFaceLod(x, y + 1, z, x, y + 1, z + 1, x, y, z + 1, x, y, z, lodLitRGB[tb][4], px, eyeY, pz, sinY, cosY, sinP, cosP, fov);
                        else drawFaceTex(x, y + 1, z, x, y + 1, z + 1, x, y, z + 1, x, y, z, getFacePixels(id, 4), isRotUV(id, 4), 0.72f * liveDayLight, px, eyeY, pz, sinY, cosY, sinP, cosP, fov);
                    }
                    if (getBlk(blocks, x + 1, y, z) == 0 && px > x + 1) {
                        if (isLod) drawFaceLod(x + 1, y + 1, z + 1, x + 1, y + 1, z, x + 1, y, z, x + 1, y, z + 1, lodLitRGB[tb][5], px, eyeY, pz, sinY, cosY, sinP, cosP, fov);
                        else drawFaceTex(x + 1, y + 1, z + 1, x + 1, y + 1, z, x + 1, y, z, x + 1, y, z + 1, getFacePixels(id, 5), isRotUV(id, 5), 0.72f * liveDayLight, px, eyeY, pz, sinY, cosY, sinP, cosP, fov);
                    }
                }
            }
        }

        if (hitX != -1) drawBlockOutline(hitX, hitY, hitZ, px, eyeY, pz, sinY, cosY, sinP, cosP, fov);

        for (int i = 0; i < mobs.size(); i++) {
            Mob m = (Mob) mobs.elementAt(i);
            float mdx = m.x - px, mdz = m.z - pz;
            if (mdx * lookX + mdz * lookZ < backLimit) continue;
            if (mdx * mdx + mdz * mdz <= maxR * maxR) {
                drawMob(m, (mdx * mdx + mdz * mdz) > texDistSq, liveDayLight, px, eyeY, pz, sinY, cosY, sinP, cosP, fov);
            }
        }

        for (int i = 0; i < drops.size(); i++) {
            drawDropSprite((DroppedItem) drops.elementAt(i), px, eyeY, pz, sinY, cosY, sinP, cosP, fov, liveDayLight);
        }

        for (int i = 0; i < arrows.size(); i++) {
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
            for (int i = 0; i < screenBuf.length; i++) {
                int c = screenBuf[i];
                int r = ((c >> 16) & 0xFF) >> 2;
                int gr = ((c >> 8) & 0xFF) >> 1;
                int b = Math.min(255, (((c & 0xFF) * 3) >> 2) + 64);
                screenBuf[i] = 0xFF000000 | (r << 16) | (gr << 8) | b;
            }
        }

        if (resScale == 1) {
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
        if (mobType < 0 || mobType >= 6) mobType = Mob.TYPE_BLAZE;
        float hw = 0.16f, hh = 0.42f;
        if (mobType == Mob.TYPE_CHICKEN) { hw = 0.15f; hh = 0.22f; }
        else if (mobType == Mob.TYPE_PIG) { hw = 0.19f; hh = 0.24f; }
        else if (mobType == Mob.TYPE_MAGMA) { hw = 0.19f; hh = 0.36f; }
        else if (mobType == Mob.TYPE_SKELETON) { hw = 0.13f; hh = 0.44f; }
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
        float hw = m.width * 0.5f;
        float hd = m.depth * 0.5f;
        float h = m.height;
        float sM = (float) Math.sin(m.yaw);
        float cM = (float) Math.cos(m.yaw);

        float[] lx = {-hw,  hw,  hw, -hw, -hw,  hw,  hw, -hw};
        float[] ly = {  0,   0,   0,   0,   h,   h,   h,   h};
        float[] lz = { hd,  hd, -hd, -hd,  hd,  hd, -hd, -hd};
        float[] wx = new float[8], wy = new float[8], wz = new float[8];

        for (int i = 0; i < 8; i++) {
            wx[i] = m.x + lx[i] * cM + lz[i] * sM;
            wy[i] = m.y + ly[i];
            wz[i] = m.z - lx[i] * sM + lz[i] * cM;
        }

        int[][] fIdx = {
            {4, 5, 6, 7}, {3, 2, 1, 0},
            {4, 5, 1, 0}, {6, 7, 3, 2},
            {7, 4, 0, 3}, {5, 6, 2, 1}
        };
        int[] texSlot = {0, 0, 2, 3, 1, 1};
        float[] fShade = {1.0f, 0.6f, 0.9f, 0.8f, 0.78f, 0.78f};

        for (int f = 0; f < 6; f++) {
            int i0 = fIdx[f][0], i1 = fIdx[f][1], i2 = fIdx[f][2], i3 = fIdx[f][3];
            float sh = fShade[f] * light;
            if (isLod) {
                int c = mobTexRGB[m.type][texSlot[f]][27];
                if (m.hurtTicks > 0) c = 0xFFFF3333;
                int shInt = (int) (sh * 256);
                int r = (((c >> 16) & 0xFF) * shInt) >> 8;
                int g = (((c >> 8) & 0xFF) * shInt) >> 8;
                int b = ((c & 0xFF) * shInt) >> 8;
                drawFaceLod(wx[i0], wy[i0], wz[i0], wx[i1], wy[i1], wz[i1],
                            wx[i2], wy[i2], wz[i2], wx[i3], wy[i3], wz[i3],
                            0xFF000000 | (r << 16) | (g << 8) | b, ex, ey, ez, sinY, cosY, sinP, cosP, fov);
            } else {
                int[] srcTex = mobTexRGB[m.type][texSlot[f]];
                int[] tex = srcTex;
                if (f == 5 || m.hurtTicks > 0) {
                    tex = new int[64];
                    for (int ty = 0; ty < 8; ty++) {
                        for (int tx = 0; tx < 8; tx++) {
                            int sx = (f == 5) ? (7 - tx) : tx;
                            int c = srcTex[(ty << 3) + sx];
                            if (m.hurtTicks > 0) {
                                int r = Math.min(255, ((c >> 16) & 0xFF) + 120);
                                int g = ((c >> 8) & 0xFF) >> 1;
                                int b = (c & 0xFF) >> 1;
                                c = 0xFF000000 | (r << 16) | (g << 8) | b;
                            }
                            tex[(ty << 3) + tx] = c;
                        }
                    }
                }
                drawFaceTex(wx[i0], wy[i0], wz[i0], wx[i1], wy[i1], wz[i1],
                            wx[i2], wy[i2], wz[i2], wx[i3], wy[i3], wz[i3],
                            tex, false, sh, ex, ey, ez, sinY, cosY, sinP, cosP, fov);
            }
        }
    }

    private void upscale(int[] src, int rw, int rh, int[] dst, int fw, int fh, int scale) {
        for (int fy = 0; fy < fh; fy++) {
            int sy = fy / scale;
            if (sy >= rh) sy = rh - 1;
            int srcRow = sy * rw;
            int dstRow = fy * fw;
            for (int fx = 0; fx < fw; fx++) {
                int sx = fx / scale;
                if (sx >= rw) sx = rw - 1;
                dst[dstRow + fx] = src[srcRow + sx];
            }
        }
    }

    private void drawBlockOutline(int bx, int by, int bz, float ex, float ey, float ez,
                                  float sinY, float cosY, float sinP, float cosP, float fov) {
        float e = 0.004f;
        float x0 = bx - e, y0 = by - e, z0 = bz - e;
        float x1 = bx + 1 + e, y1 = by + 1 + e, z1 = bz + 1 + e;
        float[] vx = {x0, x1, x1, x0, x0, x1, x1, x0};
        float[] vy = {y0, y0, y1, y1, y0, y0, y1, y1};
        float[] vz = {z0, z0, z0, z0, z1, z1, z1, z1};
        float[] rx = new float[8], ry = new float[8], rz = new float[8];

        for (int i = 0; i < 8; i++) {
            float dx = vx[i] - ex, dy = vy[i] - ey, dz = vz[i] - ez;
            float tx = dx * cosY - dz * sinY;
            float tz1 = dx * sinY + dz * cosY;
            rx[i] = tx;
            ry[i] = dy * cosP + tz1 * sinP;
            rz[i] = -dy * sinP + tz1 * cosP;
        }

        int[] e0 = {0, 1, 2, 3, 4, 5, 6, 7, 0, 1, 2, 3};
        int[] e1 = {1, 2, 3, 0, 5, 6, 7, 4, 4, 5, 6, 7};
        for (int i = 0; i < 12; i++) {
            drawLine3D(rx[e0[i]], ry[e0[i]], rz[e0[i]], rx[e1[i]], ry[e1[i]], rz[e1[i]], fov);
        }
    }

    private void drawLine3D(float x0, float y0, float z0, float x1, float y1, float z1, float fov) {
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

        int steps = Math.max(Math.abs(sx1 - sx0), Math.abs(sy1 - sy0));
        if (steps == 0) return;
        if (steps > 400) steps = 400;
        int iz0Fp = (int) (iz0 * 16777216f);
        int iz1Fp = (int) (iz1 * 16777216f);
        for (int s = 0; s <= steps; s++) {
            int px = sx0 + ((sx1 - sx0) * s) / steps;
            int py = sy0 + ((sy1 - sy0) * s) / steps;
            if (px >= 0 && px < sw && py >= 0 && py < sh) {
                int izFp = iz0Fp + ((iz1Fp - iz0Fp) * s) / steps;
                int idx = py * sw + px;
                if (izFp + 134217 >= invZBuf[idx]) screenBuf[idx] = 0xFF000000;
            }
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
        float bob = (float) Math.sin(d.ageTicks * 0.2f) * 0.06f;
        float dx = d.x - ex, dy = (d.y + 0.22f + bob) - ey, dz = d.z - ez;
        float rx = dx * cosY - dz * sinY;
        float rz1 = dx * sinY + dz * cosY;
        float ry = dy * cosP + rz1 * sinP;
        float rz = -dy * sinP + rz1 * cosP;
        if (rz <= 0.2f) return;

        float invZ = 1.0f / rz;
        int invZFp = (int) (invZ * 16777216f);
        int cxScr = (int) (sw * 0.5f + rx * fov * invZ);
        int cyScr = (int) (sh * 0.5f - ry * fov * invZ);
        int size = (int) (0.34f * fov * invZ);
        if (size < 3) return;
        if (size > 80) size = 80;

        int x0 = cxScr - size / 2, y0 = cyScr - size / 2;
        int x1 = x0 + size, y1 = y0 + size;
        int minX = Math.max(0, x0), maxX = Math.min(sw - 1, x1);
        int minY = Math.max(0, y0), maxY = Math.min(sh - 1, y1);
        if (minX >= maxX || minY >= maxY) return;

        boolean isItem = (d.itemId >= ITEM_START);
        boolean alphaDrop = isItem || (d.itemId >= 40 && d.itemId <= 51) || d.itemId == 64 || d.itemId == 65;
        int[] tex;
        if (isItem) {
            int idx = d.itemId - ITEM_START;
            if (idx < 0 || idx >= ITEM_COUNT) return;
            tex = itemTexRGB[idx][0];
        } else {
            int iconFace = (d.itemId == 8 || d.itemId == 16 || d.itemId == 19 || d.itemId == 20) ? 3
                : ((d.itemId == 1 || d.itemId == 18 || d.itemId == 25 || d.itemId == 26 || d.itemId == 32 || d.itemId == 64 || d.itemId == 65 || (d.itemId >= 40 && d.itemId <= 51 && d.itemId != 47 && d.itemId != 48 && d.itemId != 49)) ? 0 : 1);
            tex = texRGB[d.itemId][iconFace];
        }
        int shInt = (int) (light * 256);

        for (int py = minY; py < maxY; py++) {
            int row = py * sw;
            int tv = ((py - y0) * 8 / size) & 7;
            for (int px = minX; px < maxX; px++) {
                int idx = row + px;
                if (invZFp > invZBuf[idx]) {
                    int tu = ((px - x0) * 8 / size) & 7;
                    int c = tex[(tv << 3) + tu];
                    if (alphaDrop && (c & 0x00FFFFFF) == 0) continue;
                    invZBuf[idx] = invZFp;
                    int r = (((c >> 16) & 0xFF) * shInt) >> 8;
                    int g = (((c >> 8) & 0xFF) * shInt) >> 8;
                    int b = ((c & 0xFF) * shInt) >> 8;
                    screenBuf[idx] = 0xFF000000 | (r << 16) | (g << 8) | b;
                }
            }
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
        float[] wx = {x0, x1, x2, x3}, wy = {y0, y1, y2, y3}, wz = {z0, z1, z2, z3};
        for (int i = 0; i < 4; i++) {
            float dx = wx[i] - ex, dy = wy[i] - ey, dz = wz[i] - ez;
            float rx = dx * cosY - dz * sinY, rz1 = dx * sinY + dz * cosY;
            cx[i] = rx; cy[i] = dy * cosP + rz1 * sinP; cz[i] = -dy * sinP + rz1 * cosP;
        }
        int n = clipNear(4, 0.15f, false);
        if (n < 3) return;
        float[] sx = new float[n], sy = new float[n];
        int[] izFp = new int[n];
        for (int i = 0; i < n; i++) {
            float inv = 1.0f / nz[i];
            izFp[i] = (int) (inv * 16777216f);
            sx[i] = sw * 0.5f + nx[i] * fov * inv;
            sy[i] = sh * 0.5f - ny[i] * fov * inv;
        }
        for (int i = 1; i < n - 1; i++) {
            drawTriSolid(sx[0], sy[0], izFp[0], sx[i], sy[i], izFp[i], sx[i + 1], sy[i + 1], izFp[i + 1], solidColor);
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
        float[] wx = {x0, x1, x2, x3}, wy = {y0, y1, y2, y3}, wz = {z0, z1, z2, z3};
        float[] u = rotUV ? new float[]{0f, 0f, maxU, maxU} : new float[]{0f, maxU, maxU, 0f};
        float[] v = rotUV ? new float[]{maxV, 0f, 0f, maxV} : new float[]{0f, 0f, maxV, maxV};

        for (int i = 0; i < 4; i++) {
            float dx = wx[i] - ex, dy = wy[i] - ey, dz = wz[i] - ez;
            float rx = dx * cosY - dz * sinY, rz1 = dx * sinY + dz * cosY;
            cx[i] = rx; cy[i] = dy * cosP + rz1 * sinP; cz[i] = -dy * sinP + rz1 * cosP;
            cu[i] = u[i]; cv[i] = v[i];
        }
        int n = clipNear(4, 0.15f, true);
        if (n < 3) return;
        float[] sx = new float[n], sy = new float[n];
        int[] izFp = new int[n], uzFp = new int[n], vzFp = new int[n];
                for (int i = 0; i < n; i++) {
            float inv = 1.0f / nz[i];
            izFp[i] = (int) (inv * 16777216f);
            uzFp[i] = (int) (nu[i] * inv * 1048576f);
            vzFp[i] = (int) (nv[i] * inv * 1048576f);
            sx[i] = sw * 0.5f + nx[i] * fov * inv;
            sy[i] = sh * 0.5f - ny[i] * fov * inv;
        }
        for (int i = 1; i < n - 1; i++) {
            drawTriTex(sx[0], sy[0], izFp[0], uzFp[0], vzFp[0],
                       sx[i], sy[i], izFp[i], uzFp[i], vzFp[i],
                       sx[i + 1], sy[i + 1], izFp[i + 1], uzFp[i + 1], vzFp[i + 1], tex, shade, alphaMode);
        }
    }

    private int clipNear(int count, float nearZ, boolean withUV) {
        int out = 0;
        for (int i = 0; i < count; i++) {
            int j = (i + 1) % count;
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
        float area = (x1 - x0) * (y2 - y0) - (y1 - y0) * (x2 - x0);
        if (Math.abs(area) < 0.5f) return;
        float invArea = 1.0f / area;

        int minX = Math.max(0, (int) Math.min(x0, Math.min(x1, x2)));
        int maxX = Math.min(sw - 1, (int) Math.max(x0, Math.max(x1, x2)));
        int minY = Math.max(0, (int) Math.min(y0, Math.min(y1, y2)));
        int maxY = Math.min(sh - 1, (int) Math.max(y0, Math.max(y1, y2)));
        if (minX > maxX || minY > maxY) return;

        int dw0dx = (int) (((y1 - y2) * invArea) * 65536f);
        int dw0dy = (int) (((x2 - x1) * invArea) * 65536f);
        int dw1dx = (int) (((y2 - y0) * invArea) * 65536f);
        int dw1dy = (int) (((x0 - x2) * invArea) * 65536f);

        float ppx0 = minX + 0.5f, ppy0 = minY + 0.5f;
        int w0Row = (int) (((x1 - ppx0) * (y2 - ppy0) - (y1 - ppy0) * (x2 - ppx0)) * invArea * 65536f);
        int w1Row = (int) (((x2 - ppx0) * (y0 - ppy0) - (y2 - ppy0) * (x0 - ppx0)) * invArea * 65536f);

        int diz0 = (iz0 - iz2) >> 8, diz1 = (iz1 - iz2) >> 8;

        for (int scrY = minY; scrY <= maxY; scrY++) {
            int row = scrY * sw;
            int w0 = w0Row, w1 = w1Row;
            for (int scrX = minX; scrX <= maxX; scrX++) {
                int w2 = 65536 - w0 - w1;
                if (w0 >= -128 && w1 >= -128 && w2 >= -128) {
                    int iz = iz2 + ((w0 >> 8) * diz0) + ((w1 >> 8) * diz1);
                    int idx = row + scrX;
                    if (iz > invZBuf[idx]) {
                        invZBuf[idx] = iz;
                        screenBuf[idx] = solidColor;
                    }
                }
                w0 += dw0dx; w1 += dw1dx;
            }
            w0Row += dw0dy; w1Row += dw1dy;
        }
    }

    private void drawTriTex(float x0, float y0, int iz0, int uz0, int vz0,
                            float x1, float y1, int iz1, int uz1, int vz1,
                            float x2, float y2, int iz2, int uz2, int vz2,
                            int[] tex, float shade, int alphaMode) {
        float area = (x1 - x0) * (y2 - y0) - (y1 - y0) * (x2 - x0);
        if (Math.abs(area) < 0.5f) return;
        float invArea = 1.0f / area;

        int minX = Math.max(0, (int) Math.min(x0, Math.min(x1, x2)));
        int maxX = Math.min(sw - 1, (int) Math.max(x0, Math.max(x1, x2)));
        int minY = Math.max(0, (int) Math.min(y0, Math.min(y1, y2)));
        int maxY = Math.min(sh - 1, (int) Math.max(y0, Math.max(y1, y2)));
        if (minX > maxX || minY > maxY) return;

        int shInt = (int) (shade * 256);

        int dw0dx = (int) (((y1 - y2) * invArea) * 65536f);
        int dw0dy = (int) (((x2 - x1) * invArea) * 65536f);
        int dw1dx = (int) (((y2 - y0) * invArea) * 65536f);
        int dw1dy = (int) (((x0 - x2) * invArea) * 65536f);

        float ppx0 = minX + 0.5f, ppy0 = minY + 0.5f;
        int w0Row = (int) (((x1 - ppx0) * (y2 - ppy0) - (y1 - ppy0) * (x2 - ppx0)) * invArea * 65536f);
        int w1Row = (int) (((x2 - ppx0) * (y0 - ppy0) - (y2 - ppy0) * (x0 - ppx0)) * invArea * 65536f);

        int diz0 = (iz0 - iz2) >> 8, diz1 = (iz1 - iz2) >> 8;
        int duz0 = (uz0 - uz2) >> 8, duz1 = (uz1 - uz2) >> 8;
        int dvz0 = (vz0 - vz2) >> 8, dvz1 = (vz1 - vz2) >> 8;

        for (int scrY = minY; scrY <= maxY; scrY++) {
            int row = scrY * sw;
            int w0 = w0Row, w1 = w1Row;
            for (int scrX = minX; scrX <= maxX; scrX++) {
                int w2 = 65536 - w0 - w1;
                if (w0 >= -128 && w1 >= -128 && w2 >= -128) {
                    int w0s = w0 >> 8, w1s = w1 >> 8;
                    int iz = iz2 + w0s * diz0 + w1s * diz1;
                    int idx = row + scrX;
                    if (iz > invZBuf[idx] && iz > 16) {
                        int izSub = iz >> 4;
                        int uz = uz2 + w0s * duz0 + w1s * duz1;
                        int vz = vz2 + w0s * dvz0 + w1s * dvz1;
                        int tu = (uz / izSub) & 7;
                        int tv = (vz / izSub) & 7;
                        int c = tex[(tv << 3) + tu];
                        if (alphaMode == 1 && (c & 0x00FFFFFF) == 0) {
                            w0 += dw0dx; w1 += dw1dx;
                            continue;
                        }
                        invZBuf[idx] = iz;
                        int r = (((c >> 16) & 0xFF) * shInt) >> 8;
                        int g = (((c >> 8) & 0xFF) * shInt) >> 8;
                        int b = ((c & 0xFF) * shInt) >> 8;
                        screenBuf[idx] = 0xFF000000 | (r << 16) | (g << 8) | b;
                    }
                }
                w0 += dw0dx; w1 += dw1dx;
            }
            w0Row += dw0dy; w1Row += dw1dy;
        }
    }
}