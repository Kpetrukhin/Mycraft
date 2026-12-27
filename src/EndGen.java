import javax.microedition.rms.RecordStore;
import java.util.Random;
import java.io.ByteArrayOutputStream;

public class EndGen {
    public static final int DEFAULT_MIN_SIZE = 40;
    public static final int SURFACE_Y = 20;
    public static final int TOWER_COUNT = 8;
    public static final int TOWER_HALF_W = 1; // 3x3 блока (от -1 до +1)

    public static int islandCenterX = 0;
    public static int islandCenterZ = 0;
    public static int spawnX = 0, spawnY = SURFACE_Y + 1, spawnZ = 0;
    public static int returnPortalX = 0, returnPortalY = SURFACE_Y, returnPortalZ = 0;

    public static int[] towerX = new int[TOWER_COUNT];
    public static int[] towerY = new int[TOWER_COUNT]; // Y блока бедрока (кристалл на towerY + 1)
    public static int[] towerZ = new int[TOWER_COUNT];
    public static int towerCount = 0;
    public static int lastLoadedSize = DEFAULT_MIN_SIZE;

    public static int getEndSize(int baseSize) {
        if (baseSize < DEFAULT_MIN_SIZE) return DEFAULT_MIN_SIZE;
        if (baseSize > 256) return 256;
        return baseSize;
    }

    public static byte[] generate(int size) {
        size = getEndSize(size);
        WorldGen.setSize(size);
        int W = WorldGen.W;
        int H = WorldGen.H;
        int D = WorldGen.D;

        byte[] blocks = new byte[W * H * D];
        Random rnd = new Random(System.currentTimeMillis() ^ 0x3E7D5A1CL);

        int cx = W / 2;
        int cz = D / 2;
        int surfaceY = SURFACE_Y;
        islandCenterX = cx;
        islandCenterZ = cz;

        int rad = Math.min(Math.min(W, D) / 2 - 3, 28);
        if (rad < 16) rad = 16;

        float p1 = rnd.nextFloat() * 6.2832f;
        float p2 = rnd.nextFloat() * 6.2832f;
        float p3 = rnd.nextFloat() * 6.2832f;

        // 1. Парящий остров Энда из эндерняка (ID 63)
        for (int z = 1; z < D - 1; z++) {
            for (int x = 1; x < W - 1; x++) {
                float dx = x - cx;
                float dz = z - cz;
                float dist = (float) Math.sqrt(dx * dx + dz * dz);
                float edgeNoise = (float) (Math.sin(x * 0.25 + p1) * 1.0 + Math.cos(z * 0.25 + p2) * 1.0);
                float effRad = rad + edgeNoise;
                if (dist > effRad) continue;

                float rNorm = dist / effRad;
                int topY = surfaceY;
                if (dist > 4.5f) {
                    int bump = (int) Math.floor(Math.sin(x * 0.18 + p2) * 0.75 + Math.cos(z * 0.18 + p1) * 0.75 + 0.5);
                    topY = surfaceY + bump;
                }
                if (topY < surfaceY - 1) topY = surfaceY - 1;
                if (topY > surfaceY + 2) topY = surfaceY + 2;

                int depth = (int) ((1.0f - rNorm * rNorm) * 10.0f + 2.0f + Math.sin((x - z) * 0.3 + p3) * 1.4);
                if (depth < 1) depth = 1;
                int bottomY = topY - depth;
                if (bottomY < 2) bottomY = 2;

                for (int y = bottomY; y <= topY; y++) {
                    setBlk(blocks, W, H, D, x, y, z, (byte) 63); // Эндерняк
                }
            }
        }

        // 2. 8 обсидиановых башен шириной 3x3, высотой 4..8 блоков, сверху бедрок (29) и кристалл Края
        int ringR = (rad * 58) / 100;
        if (ringR < 8) ringR = 8;
        if (ringR > rad - 4) ringR = rad - 4;

        int[] baseHeights = {4, 5, 6, 7, 8, 5, 6, 7};
        int startShift = rnd.nextInt(TOWER_COUNT);
        towerCount = 0;

        for (int i = 0; i < TOWER_COUNT; i++) {
            double ang = i * (Math.PI / 4.0);
            int tx = cx + (int) Math.floor(Math.cos(ang) * ringR + 0.5);
            int tz = cz + (int) Math.floor(Math.sin(ang) * ringR + 0.5);
            if (tx < 2) tx = 2;
            if (tx > W - 3) tx = W - 3;
            if (tz < 2) tz = 2;
            if (tz > D - 3) tz = D - 3;

            int towerH = baseHeights[(i + startShift) % TOWER_COUNT];
            if (towerH < 4) towerH = 4;
            if (towerH > 8) towerH = 8;
            int topObsY = surfaceY + towerH;
            if (topObsY > H - 5) topObsY = H - 5;

            int baseY = surfaceY - 5;
            if (baseY < 3) baseY = 3;

            // Тело башни 3x3 из обсидиана (ID 30)
            for (int dz = -TOWER_HALF_W; dz <= TOWER_HALF_W; dz++) {
                for (int dx = -TOWER_HALF_W; dx <= TOWER_HALF_W; dx++) {
                    int bx = tx + dx;
                    int bz = tz + dz;
                    // Подложка из эндерняка, если край башни выходит над скосом острова
                    int underY = baseY - 1;
                    if (underY >= 2 && getBlk(blocks, W, H, D, bx, underY, bz) == 0) {
                        setBlk(blocks, W, H, D, bx, underY, bz, (byte) 63);
                    }
                    for (int y = baseY; y <= topObsY; y++) {
                        setBlk(blocks, W, H, D, bx, y, bz, (byte) 30);
                    }
                    // Чистое пространство над вершиной башни
                    for (int y = topObsY + 1; y <= topObsY + 4 && y < H; y++) {
                        setBlk(blocks, W, H, D, bx, y, bz, (byte) 0);
                    }
                }
            }

            // Сверху в центре башни — блок бедрока (ID 29), над ним спавнится кристалл Края
            int bedrockY = topObsY + 1;
            setBlk(blocks, W, H, D, tx, bedrockY, tz, (byte) 29);

            towerX[towerCount] = tx;
            towerY[towerCount] = bedrockY;
            towerZ[towerCount] = tz;
            towerCount++;
        }

        // 3. Обратный портал в центре острова (рамка бедрока 29; внутренние 3x3 загорятся только после победы над драконом)
        returnPortalX = cx;
        returnPortalY = surfaceY;
        returnPortalZ = cz;
        for (int dz = -2; dz <= 2; dz++) {
            for (int dx = -2; dx <= 2; dx++) {
                int bx = cx + dx;
                int bz = cz + dz;
                setBlk(blocks, W, H, D, bx, surfaceY - 1, bz, (byte) 63);
                boolean isInner = (dx >= -1 && dx <= 1 && dz >= -1 && dz <= 1);
                if (isInner) {
                    setBlk(blocks, W, H, D, bx, surfaceY, bz, (byte) 0); // Загорается после победы над драконом
                } else {
                    setBlk(blocks, W, H, D, bx, surfaceY, bz, (byte) 29); // Рамка бедрока
                }
                for (int y = surfaceY + 1; y <= surfaceY + 4 && y < H; y++) {
                    setBlk(blocks, W, H, D, bx, y, bz, (byte) 0);
                }
            }
        }

        // 4. Безопасная площадка спавна игрока рядом с центральным порталом
        spawnX = cx;
        spawnY = surfaceY + 1;
        spawnZ = cz + 4;
        for (int dz = -1; dz <= 1; dz++) {
            for (int dx = -1; dx <= 1; dx++) {
                int sx = spawnX + dx;
                int sz = spawnZ + dz;
                if (getBlk(blocks, W, H, D, sx, surfaceY, sz) == 0) {
                    setBlk(blocks, W, H, D, sx, surfaceY, sz, (byte) 63);
                }
                setBlk(blocks, W, H, D, sx, surfaceY + 1, sz, (byte) 0);
                setBlk(blocks, W, H, D, sx, surfaceY + 2, sz, (byte) 0);
            }
        }

        return blocks;
    }

    public static void scanTowers(byte[] blocks, int size) {
        towerCount = 0;
        if (blocks == null) return;
        int W = size;
        int H = WorldGen.H;
        int D = size;
        int cx = W / 2;
        int cz = D / 2;
        islandCenterX = cx;
        islandCenterZ = cz;
        returnPortalX = cx;
        returnPortalY = SURFACE_Y;
        returnPortalZ = cz;
        spawnX = cx;
        spawnY = SURFACE_Y + 1;
        spawnZ = Math.min(D - 2, cz + 4);

        for (int y = SURFACE_Y + 4; y < H - 1 && towerCount < TOWER_COUNT; y++) {
            for (int z = 1; z < D - 1 && towerCount < TOWER_COUNT; z++) {
                for (int x = 1; x < W - 1 && towerCount < TOWER_COUNT; x++) {
                    if (getBlk(blocks, W, H, D, x, y, z) == 29 &&
                        getBlk(blocks, W, H, D, x, y - 1, z) == 30 &&
                        getBlk(blocks, W, H, D, x, y + 1, z) == 0) {
                        towerX[towerCount] = x;
                        towerY[towerCount] = y;
                        towerZ[towerCount] = z;
                        towerCount++;
                    }
                }
            }
        }
    }

    public static void setReturnPortalLit(byte[] blocks, int size, boolean lit) {
        if (blocks == null) return;
        int W = size;
        int H = WorldGen.H;
        int D = size;
        int cx = W / 2;
        int cz = D / 2;
        returnPortalX = cx;
        returnPortalY = SURFACE_Y;
        returnPortalZ = cz;
        byte innerId = lit ? (byte) 69 : (byte) 0;
        for (int dz = -1; dz <= 1; dz++) {
            for (int dx = -1; dx <= 1; dx++) {
                setBlk(blocks, W, H, D, cx + dx, SURFACE_Y, cz + dz, innerId);
            }
        }
    }

    private static byte getBlk(byte[] blocks, int W, int H, int D, int x, int y, int z) {
        if (x < 0 || x >= W || y < 0 || y >= H || z < 0 || z >= D) return 0;
        return blocks[(y * D + z) * W + x];
    }

    private static void setBlk(byte[] blocks, int W, int H, int D, int x, int y, int z, byte id) {
        if (x >= 0 && x < W && y >= 0 && y < H && z >= 0 && z < D) {
            blocks[(y * D + z) * W + x] = id;
        }
    }

    public static void saveEnd(String worldName, byte[] blocks, int size) {
        if (blocks == null) return;
        String rsName = "e_" + worldName;
        try { RecordStore.deleteRecordStore(rsName); } catch (Exception e) {}
        try {
            ByteArrayOutputStream baos = new ByteArrayOutputStream();
            baos.write(0xFD);
            baos.write((size >> 8) & 0xFF);
            baos.write(size & 0xFF);

            int i = 0;
            while (i < blocks.length) {
                byte val = blocks[i];
                int run = 1;
                while (i + run < blocks.length && blocks[i + run] == val && run < 255) run++;
                baos.write(run);
                baos.write(val & 0xFF);
                i += run;
            }
            byte[] packed = baos.toByteArray();
            RecordStore rs = RecordStore.openRecordStore(rsName, true);
            rs.addRecord(packed, 0, packed.length);
            rs.closeRecordStore();
        } catch (Exception e) {}
    }

    public static void deleteEnd(String worldName) {
        try { RecordStore.deleteRecordStore("e_" + worldName); } catch (Exception e) {}
    }

    public static byte[] loadEnd(String worldName) {
        try {
            RecordStore rs = RecordStore.openRecordStore("e_" + worldName, false);
            byte[] packed = rs.getRecord(1);
            rs.closeRecordStore();
            if (packed == null || packed.length < 4) return null;

            if ((packed[0] & 0xFF) == 0xFD) {
                int savedSize = ((packed[1] & 0xFF) << 8) | (packed[2] & 0xFF);
                if (savedSize < 8 || savedSize > 256) return null;
                lastLoadedSize = savedSize;
                byte[] blocks = new byte[savedSize * WorldGen.H * savedSize];
                int pos = 0;
                for (int p = 3; p + 1 < packed.length && pos < blocks.length; p += 2) {
                    int run = packed[p] & 0xFF;
                    byte val = packed[p + 1];
                    for (int k = 0; k < run && pos < blocks.length; k++) blocks[pos++] = val;
                }
                return blocks;
            }
            return null;
        } catch (Exception e) {
            return null;
        }
    }
}
