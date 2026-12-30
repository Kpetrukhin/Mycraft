import javax.microedition.rms.RecordEnumeration;
import javax.microedition.rms.RecordStore;
import javax.microedition.rms.RecordStoreFullException;
import java.util.Vector;
import java.util.Random;
import java.util.Hashtable;

public class WorldGen {
    public static int W = 16;
    public static final int H = 56;
    public static int D = 16;

    public static int netherFortressChestX = -1, netherFortressChestY = -1, netherFortressChestZ = -1;
    public static int netherFortressSpawnerX = -1, netherFortressSpawnerY = -1, netherFortressSpawnerZ = -1;

    private static int endPortalRx0 = -1, endPortalRz0 = -1, endPortalRx1 = -1, endPortalRz1 = -1;
    public static int dungeonSpawnerX = -1, dungeonSpawnerY = -1, dungeonSpawnerZ = -1;
    public static int dungeonChest1X = -1, dungeonChest1Y = -1, dungeonChest1Z = -1;
    public static int dungeonChest2X = -1, dungeonChest2Y = -1, dungeonChest2Z = -1;

    public static final int END_DEFAULT_MIN_SIZE = 40;
    public static final int END_SURFACE_Y = 20;
    public static final int END_TOWER_COUNT = 8;
    public static final int END_TOWER_HALF_W = 1; // 3x3 блока (от -1 до +1)

    public static int endIslandCenterX = 0;
    public static int endIslandCenterZ = 0;
    public static int endSpawnX = 0, endSpawnY = END_SURFACE_Y + 1, endSpawnZ = 0;
    public static int endReturnPortalX = 0, endReturnPortalY = END_SURFACE_Y, endReturnPortalZ = 0;

    public static int[] endTowerX = new int[END_TOWER_COUNT];
    public static int[] endTowerY = new int[END_TOWER_COUNT]; // Y блока бедрока (кристалл на endTowerY + 1)
    public static int[] endTowerZ = new int[END_TOWER_COUNT];
    public static int endTowerCount = 0;
    public static int endLastLoadedSize = END_DEFAULT_MIN_SIZE;

    public static void setSize(int size) {
        if (size < 8) size = 8;
        if (size > 256) size = 256;
        W = size;
        D = size;
    }

    public static byte[] generate(int size, int templateType, String pattern) {
        setSize(size);
        endPortalRx0 = -1; endPortalRz0 = -1; endPortalRx1 = -1; endPortalRz1 = -1;
        dungeonSpawnerX = -1; dungeonSpawnerY = -1; dungeonSpawnerZ = -1;
        dungeonChest1X = -1; dungeonChest1Y = -1; dungeonChest1Z = -1;
        dungeonChest2X = -1; dungeonChest2Y = -1; dungeonChest2Z = -1;
        byte[] blocks = new byte[W * H * D];
        if (templateType == 0) {
            generateHillsAndRivers(blocks);
            return blocks;
        }
        if (templateType == 1 || pattern == null || pattern.trim().length() == 0) {
            fillPattern(blocks, "bedrock:1,stone:10,dirt:3,grass:1");
            return blocks;
        }
        fillPattern(blocks, pattern);
        return blocks;
    }

    private static void generateHillsAndRivers(byte[] blocks) {
        Random rnd = new Random(System.currentTimeMillis());
        float p1 = rnd.nextFloat() * 6.28f;
        float p2 = rnd.nextFloat() * 6.28f;
        int[][] heightMap = new int[D][W];
        boolean[][] isDesert = new boolean[D][W];
        int waterLevel = 15;

        // Параметры биома пустыни: плавная область примерно на 30-40% карты с органичной границей
        float desertAng = rnd.nextFloat() * 6.2832f;
        float desertCx = W * 0.5f + (float) Math.cos(desertAng) * (W * 0.34f);
        float desertCz = D * 0.5f + (float) Math.sin(desertAng) * (D * 0.34f);
        float desertRad = Math.min(W, D) * 0.42f;
        float noiseAmp = Math.min(3.0f, Math.max(0.8f, Math.min(W, D) * 0.055f));

        // 1. Сначала генерируем плавные холмы и биом пустыни по всей карте
        for (int z = 0; z < D; z++) {
            for (int x = 0; x < W; x++) {
                float ddx = x - desertCx;
                float ddz = z - desertCz;
                float dDist = (float) Math.sqrt(ddx * ddx + ddz * ddz);
                float dNoise = (float) (Math.sin(x * 0.24 + p1) * 0.6 + Math.cos(z * 0.24 + p2) * 0.6) * noiseAmp;
                float dMargin = (desertRad + dNoise) - dDist;
                boolean desert = (dMargin >= 0f);
                isDesert[z][x] = desert;

                double hillNoise = 18.0
                    + Math.sin(x * 0.16 + p1) * 2.5
                    + Math.cos(z * 0.16 + p2) * 2.5
                    + Math.sin((x - z) * 0.10) * 1.2;
                double duneNoise = 17.5
                    + Math.sin(x * 0.14 + p1) * 1.6
                    + Math.cos(z * 0.14 + p2) * 1.6;
                float blend = (dMargin <= -2.0f) ? 0f : ((dMargin >= 2.0f) ? 1f : ((dMargin + 2.0f) * 0.25f));
                int topY = (int) (hillNoise * (1f - blend) + duneNoise * blend);
                if (topY < waterLevel + 1) topY = waterLevel + 1;
                if (topY > 26) topY = 26;
                heightMap[z][x] = topY;

                if (desert) {
                    for (int y = 1; y < topY - 4; y++) setBlk(blocks, x, y, z, (byte) 3);
                    if (topY - 4 >= 1) setBlk(blocks, x, topY - 4, z, (byte) 27); // Песчаник
                    if (topY - 3 >= 1) setBlk(blocks, x, topY - 3, z, (byte) 27); // Песчаник
                    if (topY - 2 >= 1) setBlk(blocks, x, topY - 2, z, (byte) 14); // Песок
                    if (topY - 1 >= 1) setBlk(blocks, x, topY - 1, z, (byte) 14); // Песок
                    setBlk(blocks, x, topY, z, (byte) 14);                         // Песок
                } else {
                    for (int y = 1; y < topY - 2; y++) setBlk(blocks, x, y, z, (byte) 3);
                    setBlk(blocks, x, topY - 2, z, (byte) 2);
                    setBlk(blocks, x, topY - 1, z, (byte) 2);
                    setBlk(blocks, x, topY, z, (byte) 1);
                }
                setBlk(blocks, x, 0, z, (byte) 29); // Бедрок
            }
        }

        // 2. Одна аккуратная извилистая река без закручивания в спираль
        boolean horizontal = (rnd.nextInt(2) == 0);
        float rx = horizontal ? 1.5f : (W * 0.35f + rnd.nextFloat() * (W * 0.3f));
        float rz = horizontal ? (D * 0.35f + rnd.nextFloat() * (D * 0.3f)) : 1.5f;
        float baseYaw = horizontal ? 1.5708f : 0f;
        float yaw = baseYaw;
        float widthPhase = rnd.nextFloat() * 6.28f;
        int steps = (int) ((horizontal ? W : D) * 1.6f);

        for (int s = 0; s < steps; s++) {
            yaw += (rnd.nextFloat() - 0.5f) * 0.30f;
            // Ограничиваем поворот ±50° от курса, чтобы река не закручивалась в спираль
            if (yaw < baseYaw - 0.85f) yaw = baseYaw - 0.85f;
            if (yaw > baseYaw + 0.85f) yaw = baseYaw + 0.85f;

            rx += (float) Math.sin(yaw) * 0.9f;
            rz += (float) Math.cos(yaw) * 0.9f;
            if (rx < 0.5f || rx >= W - 0.5f || rz < 0.5f || rz >= D - 0.5f) break;

            float waterRad = 2.0f + (float) Math.sin(s * 0.22 + widthPhase) * 0.85f;
            float sandRad = waterRad + 1.1f;
            int radCeil = (int) Math.ceil(sandRad);
            int ix = (int) rx, iz = (int) rz;

            for (int dz = -radCeil; dz <= radCeil; dz++) {
                for (int dx = -radCeil; dx <= radCeil; dx++) {
                    int bx = ix + dx, bz = iz + dz;
                    if (bx < 0 || bx >= W || bz < 0 || bz >= D) continue;
                    float dist = (float) Math.sqrt(dx * dx + dz * dz);

                    if (dist <= waterRad) {
                        int depth = (dist < waterRad * 0.5f) ? 3 : 2;
                        heightMap[bz][bx] = waterLevel;
                        for (int y = waterLevel + 1; y < H; y++) setBlk(blocks, bx, y, bz, (byte) 0);
                        for (int y = 1; y <= waterLevel - depth - 2; y++) setBlk(blocks, bx, y, bz, (byte) 3);
                        setBlk(blocks, bx, waterLevel - depth - 1, bz, (byte) 14);
                        setBlk(blocks, bx, waterLevel - depth, bz, (byte) 23);
                        for (int wy = waterLevel - depth + 1; wy <= waterLevel; wy++) {
                            setBlk(blocks, bx, wy, bz, (byte) 18);
                        }
                    } else if (dist <= sandRad && getBlk(blocks, bx, waterLevel, bz) != 18) {
                        heightMap[bz][bx] = waterLevel;
                        for (int y = waterLevel + 1; y < H; y++) setBlk(blocks, bx, y, bz, (byte) 0);
                        for (int y = 1; y <= waterLevel - 2; y++) setBlk(blocks, bx, y, bz, (byte) 3);
                        setBlk(blocks, bx, waterLevel - 1, bz, (byte) 14);
                        setBlk(blocks, bx, waterLevel, bz, (byte) 14);
                    }
                }
            }
        }

        // 3. Руды, гравий, лава и пещеры
        spawnOres(blocks, rnd, (byte) 11, 2, 16, (W * D) / 22, 5);
        spawnOres(blocks, rnd, (byte) 10, 2, 14, (W * D) / 34, 4);
        spawnOres(blocks, rnd, (byte) 9,  1, 7,  (W * D) / 80, 3);
        spawnOres(blocks, rnd, (byte) 21, 1, 14, (W * D) / 45, 4);
        spawnOres(blocks, rnd, (byte) 32, 1, 3,  (W * D) / 95, 3);

        carveCaves(blocks, heightMap, rnd);
        buildEndPortalRoom(blocks, rnd);
        buildMobSpawnerRoom(blocks, heightMap, rnd);

        int mid = W / 2;
        for (int z = 1; z < D - 1; z++) {
            for (int x = 1; x < W - 1; x++) {
                if (Math.abs(x - mid) <= 1 && Math.abs(z - mid) <= 1) continue;
                int gy = heightMap[z][x];
                if (getBlk(blocks, x, gy, z) == 1 && getBlk(blocks, x, gy + 1, z) == 0 && rnd.nextInt(7) == 0) {
                    setBlk(blocks, x, gy + 1, z, (byte) 46);
                }
            }
        }

        // Кактусы в биоме пустыни
        int cactusCount = 0;
        int cactusAttempts = Math.max(6, (W * D) / 36);
        for (int c = 0; c < cactusAttempts; c++) {
            int cx = 1 + rnd.nextInt(Math.max(1, W - 2));
            int cz = 1 + rnd.nextInt(Math.max(1, D - 2));
            if (Math.abs(cx - mid) <= 1 && Math.abs(cz - mid) <= 1) continue;
            if (!isDesert[cz][cx]) continue;
            if (tryPlaceCactus(blocks, heightMap, rnd, cx, cz)) {
                cactusCount++;
            }
        }
        if (cactusCount < 2) {
            cactusCount = ensureMinimumCacti(blocks, heightMap, isDesert, rnd, mid, cactusCount, 2);
        }

        int oakCount = 0;
        int treeCount = Math.max(3, (W * D) / 70);
        for (int t = 0; t < treeCount; t++) {
            int tx = 3 + rnd.nextInt(Math.max(1, W - 6));
            int tz = 3 + rnd.nextInt(Math.max(1, D - 6));
            if (Math.abs(tx - mid) <= 2 && Math.abs(tz - mid) <= 2) continue;
            int groundY = heightMap[tz][tx];
            if (getBlk(blocks, tx, groundY, tz) != 1) continue;
            byte above = getBlk(blocks, tx, groundY + 1, tz);
            if (above != 0 && above != 46) continue;

            boolean isBirch = rnd.nextInt(3) == 0;
            placeTree(blocks, rnd, tx, groundY, tz, isBirch);
            if (!isBirch) oakCount++;
        }

        // Гарантируем минимум 2 дуба независимо от размера мира и генерации реки
        if (oakCount < 2) {
            oakCount = ensureMinimumOaks(blocks, heightMap, rnd, mid, waterLevel, oakCount, 2);
        }
    }

    private static boolean canPlaceCactusAt(byte[] blocks, int x, int gy, int z) {
        if (x < 1 || x >= W - 1 || z < 1 || z >= D - 1) return false;
        if (getBlk(blocks, x, gy, z) != 14) return false;
        if (getBlk(blocks, x, gy + 1, z) != 0) return false;
        if (getBlk(blocks, x, gy + 2, z) != 0) return false;
        if (getBlk(blocks, x + 1, gy + 1, z) == 48 || getBlk(blocks, x - 1, gy + 1, z) == 48 ||
            getBlk(blocks, x, gy + 1, z + 1) == 48 || getBlk(blocks, x, gy + 1, z - 1) == 48) {
            return false;
        }
        return true;
    }

    private static boolean tryPlaceCactus(byte[] blocks, int[][] heightMap, Random rnd, int cx, int cz) {
        int gy = heightMap[cz][cx];
        if (!canPlaceCactusAt(blocks, cx, gy, cz)) return false;
        int ch = 1 + rnd.nextInt(3);
        for (int i = 1; i <= ch; i++) {
            int cy = gy + i;
            if (cy >= H - 1) break;
            if (getBlk(blocks, cx, cy, cz) != 0) break;
            setBlk(blocks, cx, cy, cz, (byte) 48);
        }
        return true;
    }

    private static int ensureMinimumCacti(byte[] blocks, int[][] heightMap, boolean[][] isDesert,
                                            Random rnd, int mid, int cactusCount, int minCacti) {
        int startX = rnd.nextInt(Math.max(1, W));
        int startZ = rnd.nextInt(Math.max(1, D));
        for (int oz = 0; oz < D && cactusCount < minCacti; oz++) {
            int cz = (startZ + oz) % D;
            if (cz < 1 || cz >= D - 1) continue;
            for (int ox = 0; ox < W && cactusCount < minCacti; ox++) {
                int cx = (startX + ox) % W;
                if (cx < 1 || cx >= W - 1) continue;
                if (!isDesert[cz][cx]) continue;
                if (Math.abs(cx - mid) <= 1 && Math.abs(cz - mid) <= 1) continue;
                if (tryPlaceCactus(blocks, heightMap, rnd, cx, cz)) cactusCount++;
            }
        }
        return cactusCount;
    }

    private static void placeTree(byte[] blocks, Random rnd, int tx, int groundY, int tz, boolean isBirch) {
        byte logId = isBirch ? (byte) 6 : (byte) 4;
        byte leafId = isBirch ? (byte) 7 : (byte) 5;

        int baseY = groundY + 1;
        int trunkH = 4 + rnd.nextInt(2);
        for (int y = baseY + trunkH - 2; y <= baseY + trunkH + 1 && y < H; y++) {
            int rad = (y >= baseY + trunkH) ? 1 : 2;
            for (int dz = -rad; dz <= rad; dz++) {
                for (int dx = -rad; dx <= rad; dx++) {
                    if (Math.abs(dx) == 2 && Math.abs(dz) == 2 && rnd.nextInt(2) == 0) continue;
                    byte cur = getBlk(blocks, tx + dx, y, tz + dz);
                    if (cur == 0 || cur == 46) setBlk(blocks, tx + dx, y, tz + dz, leafId);
                }
            }
        }
        for (int y = baseY; y < baseY + trunkH && y < H; y++) {
            setBlk(blocks, tx, y, tz, logId);
        }
    }

    private static boolean hasLogNearby(byte[] blocks, int x, int y, int z, int radius) {
        for (int dz = -radius; dz <= radius; dz++) {
            for (int dx = -radius; dx <= radius; dx++) {
                byte b = getBlk(blocks, x + dx, y, z + dz);
                if (b == 4 || b == 6) return true;
            }
        }
        return false;
    }

    private static int ensureMinimumOaks(byte[] blocks, int[][] heightMap, Random rnd,
                                           int mid, int waterLevel, int oakCount, int minOaks) {
        int startX = rnd.nextInt(Math.max(1, W));
        int startZ = rnd.nextInt(Math.max(1, D));

        // Проход 1: трава подальше от спавна и без соседних деревьев
        for (int pass = 0; pass < 2 && oakCount < minOaks; pass++) {
            int minMidDist = (pass == 0) ? 2 : 1;
            int logGap = (pass == 0) ? 2 : 1;
            int margin = (pass == 0 && W >= 10 && D >= 10) ? 2 : 1;
            for (int oz = 0; oz < D && oakCount < minOaks; oz++) {
                int tz = (startZ + oz) % D;
                if (tz < margin || tz >= D - margin) continue;
                for (int ox = 0; ox < W && oakCount < minOaks; ox++) {
                    int tx = (startX + ox) % W;
                    if (tx < margin || tx >= W - margin) continue;
                    if (Math.abs(tx - mid) < minMidDist && Math.abs(tz - mid) < minMidDist) continue;
                    int groundY = heightMap[tz][tx];
                    if (getBlk(blocks, tx, groundY, tz) != 1) continue;
                    byte above = getBlk(blocks, tx, groundY + 1, tz);
                    if (above != 0 && above != 46) continue;
                    if (hasLogNearby(blocks, tx, groundY + 1, tz, logGap)) continue;
                    placeTree(blocks, rnd, tx, groundY, tz, false);
                    oakCount++;
                }
            }
        }

        // Проход 3: крайний случай для очень маленького мира, залитого рекой
        int[][] fallbacks = {
            {1, 1}, {W - 2, D - 2}, {1, D - 2}, {W - 2, 1}
        };
        for (int i = 0; i < fallbacks.length && oakCount < minOaks; i++) {
            int tx = fallbacks[i][0];
            int tz = fallbacks[i][1];
            if (tx < 0 || tx >= W || tz < 0 || tz >= D) continue;
            if (tx == mid && tz == mid) continue;
            int groundY = Math.max(waterLevel + 1, heightMap[tz][tx]);
            if (hasLogNearby(blocks, tx, groundY + 1, tz, 1)) continue;
            if (getBlk(blocks, tx, groundY, tz) != 1) {
                setBlk(blocks, tx, groundY - 1, tz, (byte) 2);
                setBlk(blocks, tx, groundY, tz, (byte) 1);
                heightMap[tz][tx] = groundY;
                for (int y = groundY + 1; y < H; y++) setBlk(blocks, tx, y, tz, (byte) 0);
            }
            placeTree(blocks, rnd, tx, groundY, tz, false);
            oakCount++;
        }
        return oakCount;
    }

    private static void buildEndPortalRoom(byte[] blocks, Random rnd) {
        if (W < 8 || D < 8) return;
        boolean spacious = (W >= 14 && D >= 14);
        int outerW = spacious ? 9 : 7;
        int outerD = spacious ? 9 : 7;
        int pad = spacious ? 2 : 1;

        int minX = (W > outerW + 2) ? 1 : 0;
        int minZ = (D > outerD + 2) ? 1 : 0;
        int maxSpanX = Math.max(1, W - outerW - minX * 2 + 1);
        int maxSpanZ = Math.max(1, D - outerD - minZ * 2 + 1);
        int rx0 = minX + rnd.nextInt(maxSpanX);
        int rz0 = minZ + rnd.nextInt(maxSpanZ);
        int rx1 = rx0 + outerW - 1;
        int rz1 = rz0 + outerD - 1;
        endPortalRx0 = rx0;
        endPortalRz0 = rz0;
        endPortalRx1 = rx1;
        endPortalRz1 = rz1;

        int floorY = 3;
        int frameY = 4;
        int ceilY = 8;

        int px0 = rx0 + pad;
        int pz0 = rz0 + pad;

        // 1. Основание, пол, стены, потолок и воздух внутри комнаты
        for (int z = rz0; z <= rz1; z++) {
            for (int x = rx0; x <= rx1; x++) {
                boolean isWall = (x == rx0 || x == rx1 || z == rz0 || z == rz1);
                setBlk(blocks, x, floorY - 1, z, (byte) 3); // Каменная подушка под комнатой и лавой
                setBlk(blocks, x, floorY, z, (byte) 12);    // Пол из булыжника
                setBlk(blocks, x, ceilY, z, (byte) 12);     // Потолок из булыжника
                for (int y = frameY; y < ceilY; y++) {
                    setBlk(blocks, x, y, z, isWall ? (byte) 12 : (byte) 0);
                }
            }
        }

        // 2. Озеро лавы 3x3 прямо под отверстием портала
        for (int dz = 1; dz <= 3; dz++) {
            for (int dx = 1; dx <= 3; dx++) {
                setBlk(blocks, px0 + dx, floorY, pz0 + dz, (byte) 32);
            }
        }

        // 3. Рамка портала Энда 5x5 (12 блоков, углы пустые)
        int eyesPlaced = 0;
        for (int i = 1; i <= 3; i++) {
            int[][] ringCoords = {
                {px0 + i, pz0},
                {px0 + i, pz0 + 4},
                {px0, pz0 + i},
                {px0 + 4, pz0 + i}
            };
            for (int k = 0; k < 4; k++) {
                boolean hasEye = (eyesPlaced < 2 && rnd.nextInt(10) == 0);
                if (hasEye) eyesPlaced++;
                setBlk(blocks, ringCoords[k][0], frameY, ringCoords[k][1], hasEye ? (byte) 68 : (byte) 67);
            }
        }

        // 4. Факелы по углам комнаты для атмосферы и видимости
        if (spacious) {
            setBlk(blocks, rx0 + 1, frameY, rz0 + 1, (byte) 47);
            setBlk(blocks, rx1 - 1, frameY, rz0 + 1, (byte) 47);
            setBlk(blocks, rx0 + 1, frameY, rz1 - 1, (byte) 47);
            setBlk(blocks, rx1 - 1, frameY, rz1 - 1, (byte) 47);
        } else {
            setBlk(blocks, px0, frameY, pz0, (byte) 47);
            setBlk(blocks, px0 + 4, frameY, pz0, (byte) 47);
            setBlk(blocks, px0, frameY, pz0 + 4, (byte) 47);
            setBlk(blocks, px0 + 4, frameY, pz0 + 4, (byte) 47);
        }
    }

    // Подземная структура: булыжниковая комната 7x7, внутри 5x5 пусто, в центре спавнер паука и 2 сундука
    private static void buildMobSpawnerRoom(byte[] blocks, int[][] heightMap, Random rnd) {
        if (W < 7 || D < 7) return;
        int outerSize = 7;
        int minX = (W >= 9) ? 1 : 0;
        int minZ = (D >= 9) ? 1 : 0;
        int maxSpanX = Math.max(1, W - outerSize - minX * 2 + 1);
        int maxSpanZ = Math.max(1, D - outerSize - minZ * 2 + 1);

        int dx0 = -1;
        int dz0 = -1;
        int floorY = 9;

        // Проход 1: избегаем воды сверху и пересечения с комнатой портала Энда по XZ
        for (int attempt = 0; attempt < 60; attempt++) {
            int cx0 = minX + rnd.nextInt(maxSpanX);
            int cz0 = minZ + rnd.nextInt(maxSpanZ);
            int cx1 = cx0 + outerSize - 1;
            int cz1 = cz0 + outerSize - 1;

            if (endPortalRx0 != -1 &&
                cx0 <= endPortalRx1 + 1 && cx1 >= endPortalRx0 - 1 &&
                cz0 <= endPortalRz1 + 1 && cz1 >= endPortalRz0 - 1) {
                continue;
            }

            int minTop = H;
            boolean hasWater = false;
            for (int z = cz0; z <= cz1 && !hasWater; z++) {
                for (int x = cx0; x <= cx1; x++) {
                    if (heightMap[z][x] < minTop) minTop = heightMap[z][x];
                    for (int y = 12; y <= 16; y++) {
                        if (getBlk(blocks, x, y, z) == 18) {
                            hasWater = true;
                            break;
                        }
                    }
                    if (hasWater) break;
                }
            }
            if (hasWater || minTop < 16) continue;

            dx0 = cx0;
            dz0 = cz0;
            floorY = (minTop >= 18) ? (9 + rnd.nextInt(2)) : 9;
            break;
        }

        // Проход 2: для небольших миров ставим строго над комнатой портала Энда (ceilY=8 -> floorY=9)
        if (dx0 == -1) {
            for (int attempt = 0; attempt < 40; attempt++) {
                int cx0 = minX + rnd.nextInt(maxSpanX);
                int cz0 = minZ + rnd.nextInt(maxSpanZ);
                int cx1 = cx0 + outerSize - 1;
                int cz1 = cz0 + outerSize - 1;
                int minTop = H;
                for (int z = cz0; z <= cz1; z++) {
                    for (int x = cx0; x <= cx1; x++) {
                        if (heightMap[z][x] < minTop) minTop = heightMap[z][x];
                    }
                }
                if (minTop >= 15) {
                    dx0 = cx0;
                    dz0 = cz0;
                    floorY = 9;
                    break;
                }
            }
        }

        if (dx0 == -1) {
            dx0 = minX;
            dz0 = minZ;
            floorY = 9;
        }

        int dx1 = dx0 + outerSize - 1;
        int dz1 = dz0 + outerSize - 1;
        int ceilY = floorY + 4; // Внутри высота 3 блока (floorY+1 .. floorY+3)

        // 1. Булыжниковый пол, потолок, стены 7x7 и пустой зал 5x5 внутри
        for (int z = dz0; z <= dz1; z++) {
            for (int x = dx0; x <= dx1; x++) {
                boolean isWall = (x == dx0 || x == dx1 || z == dz0 || z == dz1);
                setBlk(blocks, x, floorY, z, (byte) 12); // Пол из булыжника
                setBlk(blocks, x, ceilY, z, (byte) 12);  // Потолок из булыжника
                for (int y = floorY + 1; y < ceilY; y++) {
                    setBlk(blocks, x, y, z, isWall ? (byte) 12 : (byte) 0);
                }
            }
        }

        // 2. В центре комнаты — спавнер (64), тип моба паук задаётся в GameCanvas
        int spX = dx0 + 3;
        int spY = floorY + 1;
        int spZ = dz0 + 3;
        setBlk(blocks, spX, spY, spZ, (byte) 64);

        // 3. Два сундука у стен, повёрнутые лицом к центру комнаты
        int c1X = dx0 + 1;
        int c1Y = floorY + 1;
        int c1Z = dz0 + 3;
        int c2X = dx0 + 3;
        int c2Y = floorY + 1;
        int c2Z = dz0 + 1;
        setBlk(blocks, c1X, c1Y, c1Z, (byte) 73); // Лицом на +X (к центру)
        setBlk(blocks, c2X, c2Y, c2Z, (byte) 19); // Лицом на +Z (к центру)

        dungeonSpawnerX = spX;
        dungeonSpawnerY = spY;
        dungeonSpawnerZ = spZ;
        dungeonChest1X = c1X;
        dungeonChest1Y = c1Y;
        dungeonChest1Z = c1Z;
        dungeonChest2X = c2X;
        dungeonChest2Y = c2Y;
        dungeonChest2Z = c2Z;
    }

    private static void carveCaves(byte[] blocks, int[][] heightMap, Random rnd) {
        int caveCount = Math.max(1, (W * D) / 450);
        for (int c = 0; c < caveCount; c++) {
            boolean surfaceEntrance = (c % 3 == 0); // Каждая третья пещера выходит на поверхность!
            int startX = 2 + rnd.nextInt(Math.max(1, W - 4));
            int startZ = 2 + rnd.nextInt(Math.max(1, D - 4));
            float cx = startX + 0.5f;
            float cz = startZ + 0.5f;
            float cy = surfaceEntrance ? (heightMap[startZ][startX] + 0.5f) : (4 + rnd.nextInt(7));
            float yaw = rnd.nextFloat() * 6.28f;
            float pitch = surfaceEntrance ? -0.55f : ((rnd.nextFloat() - 0.5f) * 0.4f);
            int steps = 18 + rnd.nextInt(14);

            for (int s = 0; s < steps; s++) {
                yaw += (rnd.nextFloat() - 0.5f) * 0.65f;
                if (surfaceEntrance && s < 10) {
                    pitch = -0.50f; // Уводим вход с поверхности под землю
                } else {
                    pitch = Math.max(-0.35f, Math.min(0.35f, pitch + (rnd.nextFloat() - 0.5f) * 0.3f));
                }
                cx += (float) Math.sin(yaw) * 1.1f;
                cz += (float) Math.cos(yaw) * 1.1f;
                cy += pitch;
                if (cy < 3f) cy = 3f;
                if (cy > 24f) cy = 24f;

                int ix = (int) cx, iy = (int) cy, iz = (int) cz;
                for (int dy = -1; dy <= 2; dy++) {
                    for (int dz = -1; dz <= 1; dz++) {
                        for (int dx = -1; dx <= 1; dx++) {
                            if (dx * dx + dy * dy + dz * dz > 2) continue;
                            int bx = ix + dx, by = iy + dy, bz = iz + dz;
                            if (by < 2 || by >= H - 2) continue;
                            byte cur = getBlk(blocks, bx, by, bz);
                            // Вырезаем камень, землю, траву, песок и песчаник, но не трогаем реку и бедрок
                            if (cur == 3 || cur == 2 || cur == 1 || cur == 9 || cur == 10 || cur == 11 || cur == 14 || cur == 21 || cur == 27) {
                                boolean nearWater = false;
                                for (int wy = 0; wy <= 3; wy++) {
                                    if (getBlk(blocks, bx, by + wy, bz) == 18 ||
                                        getBlk(blocks, bx + 1, by + wy, bz) == 18 ||
                                        getBlk(blocks, bx - 1, by + wy, bz) == 18 ||
                                        getBlk(blocks, bx, by + wy, bz + 1) == 18 ||
                                        getBlk(blocks, bx, by + wy, bz - 1) == 18) {
                                        nearWater = true;
                                        break;
                                    }
                                }
                                if (!nearWater) setBlk(blocks, bx, by, bz, (byte) 0);
                            }
                        }
                    }
                }
            }
        }

        // У руд (9, 10, 11), оказавшихся на виду рядом с воздухом, 50% шанс замениться обратно на камень (3)
        for (int y = 1; y < 22; y++) {
            for (int z = 1; z < D - 1; z++) {
                for (int x = 1; x < W - 1; x++) {
                    byte b = getBlk(blocks, x, y, z);
                    if (b == 9 || b == 10 || b == 11) {
                        if (getBlk(blocks, x + 1, y, z) == 0 || getBlk(blocks, x - 1, y, z) == 0 ||
                            getBlk(blocks, x, y + 1, z) == 0 || getBlk(blocks, x, y - 1, z) == 0 ||
                            getBlk(blocks, x, y, z + 1) == 0 || getBlk(blocks, x, y, z - 1) == 0) {
                            if (rnd.nextInt(2) == 0) setBlk(blocks, x, y, z, (byte) 3);
                        }
                    }
                }
            }
        }
    }

    private static void spawnOres(byte[] blocks, Random rnd, byte oreId, int minY, int maxY, int veins, int veinSize) {
        for (int v = 0; v < veins; v++) {
            int vx = rnd.nextInt(W);
            int vy = minY + rnd.nextInt(Math.max(1, maxY - minY + 1));
            int vz = rnd.nextInt(D);
            for (int s = 0; s < veinSize; s++) {
                if (getBlk(blocks, vx, vy, vz) == 3) setBlk(blocks, vx, vy, vz, oreId);
                vx += rnd.nextInt(3) - 1;
                vy += rnd.nextInt(3) - 1;
                vz += rnd.nextInt(3) - 1;
            }
        }
    }

    private static void fillPattern(byte[] blocks, String pattern) {
        int currentY = 0, start = 0;
        while (start <= pattern.length() && currentY < H) {
            int comma = pattern.indexOf(',', start);
            String token = (comma == -1) ? pattern.substring(start) : pattern.substring(start, comma);
            start = (comma == -1) ? pattern.length() + 1 : comma + 1;
            int colon = token.indexOf(':');
            if (colon != -1) {
                String name = token.substring(0, colon).trim().toLowerCase();
                int count = 1;
                try { count = Integer.parseInt(token.substring(colon + 1).trim()); } catch (Exception e) {}
                byte id = (byte) getItemIdByName(name);
                for (int layer = 0; layer < count && currentY < H; layer++, currentY++) {
                    if (id > 0 && id <= 69) {
                        for (int z = 0; z < D; z++)
                            for (int x = 0; x < W; x++)
                                blocks[(currentY * D + z) * W + x] = id;
                    }
                }
            }
        }
    }

    private static byte getBlk(byte[] blocks, int x, int y, int z) {
        if (x < 0 || x >= W || y < 0 || y >= H || z < 0 || z >= D) return 0;
        return blocks[(y * D + z) * W + x];
    }

    private static void setBlk(byte[] blocks, int x, int y, int z, byte id) {
        if (x >= 0 && x < W && y >= 0 && y < H && z >= 0 && z < D)
            blocks[(y * D + z) * W + x] = id;
    }

    // Единственная таблица имён/ID (общая с автодополнением ChatSystem):
    // префикс '!' => кол-во по умолчанию 1 в /give, '*' => алиас (скрыт из автодополнения)
    public static final String ITEM_TABLE =
        "grass=1;dirt=2;stone=3;log=4;leaves=5;birch_log=6;birch_leaves=7;furnace=8;diamond_ore=9;iron_ore=10;" +
        "coal_ore=11;cobblestone=12;planks=13;sand=14;birch_planks=15;workbench=16;iron_block=17;water=18;chest=19;" +
        "gravel=21;bricks=22;clay=23;diamond_block=24;farmland=25;farmland_wet=26;sandstone=27;smooth_sandstone=28;" +
        "bedrock=29;obsidian=30;netherrack=31;lava=32;wheat_stage1=40;wheat_stage2=41;wheat_stage3=42;wheat_crop=43;" +
        "fire=44;glass=45;tall_grass=46;torch=47;cactus=48;door=49;ladder=50;portal=51;nether_bricks=53;" +
        "chiseled_nether_bricks=54;cracked_nether_bricks=55;nether_gold_ore=56;raw_gold_block=57;raw_iron_block=58;" +
        "nether_quartz_ore=59;quartz_block=60;quartz_pillar=61;quartz_bricks=62;end_stone=63;spawner=64;" +
        "oak_sapling=65;cobweb=66;end_portal_frame=67;end_portal_frame_eye=68;end_portal=69;stick=101;string=162;" +
        "feather=109;porkchop=117;cooked_porkchop=125;chicken=133;cooked_chicken=134;apple=138;golden_apple=165;" +
        "bread=149;wheat=150;seeds=151;rotten_flesh=139;bone=155;arrow=147;!bow=148;!flint_and_steel=152;flint=153;" +
        "clay_ball=140;brick=154;coal=135;charcoal=122;raw_iron=142;iron_nugget=141;iron_ingot=136;raw_gold=188;" +
        "gold_nugget=186;gold_ingot=187;diamond=130;nether_quartz=163;blaze_rod=174;blaze_powder=175;ender_pearl=176;" +
        "ender_eye=177;magma_cream=178;!bucket=114;!water_bucket=106;!lava_bucket=164;!wood_sword=120;" +
        "!wood_pickaxe=111;!wood_axe=103;!wood_shovel=112;!wood_hoe=104;!stone_sword=126;!stone_pickaxe=127;" +
        "!stone_axe=119;!stone_shovel=118;!stone_hoe=128;!iron_sword=137;!iron_pickaxe=121;!iron_axe=105;" +
        "!iron_shovel=129;!iron_hoe=113;!golden_sword=181;!golden_pickaxe=183;!golden_axe=185;!golden_shovel=182;" +
        "!golden_hoe=184;!diamond_sword=115;!diamond_pickaxe=123;!diamond_axe=131;!diamond_shovel=124;" +
        "!diamond_hoe=132;!iron_helmet=146;!iron_chestplate=145;!iron_leggings=144;!iron_boots=143;" +
        "!golden_helmet=166;!golden_chestplate=160;!golden_leggings=170;!golden_boots=180;!diamond_helmet=156;" +
        "!diamond_chestplate=108;!diamond_leggings=107;!diamond_boots=116;spawn_chicken=102;spawn_pig=110;" +
        "spawn_zombie=171;spawn_skeleton=172;spawn_blaze=173;spawn_magma=190;end_crystal=191;" +
        "*wood=4;*birch=6;*cobble=12;*crafting_table=16;*sapling=65;*web=66;*паутина=66;" +
        "*gold_chestplate=160;*gold_helmet=166;*gold_leggings=170;*gold_boots=180;*gold_sword=181;" +
        "*gold_shovel=182;*gold_pickaxe=183;*gold_hoe=184;*gold_axe=185;*crystal=191;*ender_crystal=191;*кристалл=191";

    public static String[] splitChar(String s, char sep) {
        int count = 1;
        for (int i = 0; i < s.length(); i++) {
            if (s.charAt(i) == sep) count++;
        }
        String[] res = new String[count];
        int start = 0, idx = 0;
        for (int i = 0; i < s.length(); i++) {
            if (s.charAt(i) == sep) {
                res[idx++] = s.substring(start, i);
                start = i + 1;
            }
        }
        res[idx] = s.substring(start);
        return res;
    }

    public static int getItemIdByName(String name) {
        int len = ITEM_TABLE.length();
        int start = 0;
        while (start < len) {
            int eq = ITEM_TABLE.indexOf('=', start);
            int end = ITEM_TABLE.indexOf(';', eq + 1);
            if (end == -1) end = len;
            int ns = start;
            char first = ITEM_TABLE.charAt(ns);
            if (first == '!' || first == '*') ns++;
            if (end > eq + 1 && eq - ns == name.length() && ITEM_TABLE.substring(ns, eq).equals(name)) {
                return Integer.parseInt(ITEM_TABLE.substring(eq + 1, end));
            }
            start = end + 1;
        }
        return 0;
    }

    private static final String MAIN_STORE = "mc_data";

    private static final int TAG_WORLD_HEADER   = 0x10; // [0x10, hash(4B), size(2B), nameLen(1B), nameUTF8...]
    private static final int TAG_WORLD_CHUNK    = 0x11; // [0x11, hash(4B), chunkIdx(2B), totalChunks(2B), size(2B), rleData...]
    private static final int TAG_PLAYER_DATA    = 0x12; // [0x12, hash(4B), playerBytes(104B)]
    private static final int TAG_NETHER_CHUNK   = 0x13; // [0x13, hash(4B), chunkIdx(2B), totalChunks(2B), size(2B), rleData...]
    private static final int TAG_FORTRESS_CHEST = 0x14; // [0x14, hash(4B), chestBytes(77B)]
    private static final int TAG_END_CHUNK      = 0x15; // [0x15, hash(4B), chunkIdx(2B), totalChunks(2B), size(2B), rleData...]
    private static final int TAG_BLOCK_ROT      = 0x16; // [0x16, hash(4B), 0xFB, 1, dimCounts + packed (dir<<24)|idx]
    private static final int TAG_DUNGEON_CHESTS = 0x17; // [0x17, hash(4B), 0xFD, count, chestEntries(76B each)]

    private static final int RMS_TAG_PREFIX = 5;            // tag(1B) + hash(4B)
    private static final int RMS_CHUNK_HEADER = 11;         // tag(1B) + hash(4B) + chunkIdx(2B) + totalChunks(2B) + size(2B)
    private static final int RMS_CHUNK_MAX = 2048;          // Лимит 2 КБ на запись для Nokia Series 40
    private static final int RMS_CHUNK_PAYLOAD = RMS_CHUNK_MAX - RMS_CHUNK_HEADER;
    private static final int WORLD_NAME_MAX_UTF8 = 255;

    public static int lastLoadedChunkSize = 16;
    public static int lastSavedCompressedBytes = 0;
    public static int lastSavedChunkCount = 0;
    public static String lastError = null;

    private static int hashWorldName(String name) {
        if (name == null) return 0;
        int h = 0x811c9dc5;
        for (int i = 0; i < name.length(); i++) {
            h ^= name.charAt(i);
            h *= 0x01000193;
        }
        return h;
    }

    private static void writeInt(byte[] buf, int off, int val) {
        buf[off]     = (byte) ((val >> 24) & 0xFF);
        buf[off + 1] = (byte) ((val >> 16) & 0xFF);
        buf[off + 2] = (byte) ((val >> 8) & 0xFF);
        buf[off + 3] = (byte) (val & 0xFF);
    }

    private static int readInt(byte[] buf, int off) {
        return ((buf[off] & 0xFF) << 24)
             | ((buf[off + 1] & 0xFF) << 16)
             | ((buf[off + 2] & 0xFF) << 8)
             | (buf[off + 3] & 0xFF);
    }

    private static byte[] encodeUtf8(String s, int maxBytes) {
        if (s == null) return new byte[0];
        byte[] tmp = new byte[maxBytes];
        int p = 0;
        for (int i = 0; i < s.length(); i++) {
            int c = s.charAt(i) & 0xFFFF;
            if (c < 0x80) {
                if (p + 1 > maxBytes) break;
                tmp[p++] = (byte) c;
            } else if (c < 0x800) {
                if (p + 2 > maxBytes) break;
                tmp[p++] = (byte) (0xC0 | (c >> 6));
                tmp[p++] = (byte) (0x80 | (c & 0x3F));
            } else {
                if (p + 3 > maxBytes) break;
                tmp[p++] = (byte) (0xE0 | (c >> 12));
                tmp[p++] = (byte) (0x80 | ((c >> 6) & 0x3F));
                tmp[p++] = (byte) (0x80 | (c & 0x3F));
            }
        }
        if (p == tmp.length) return tmp;
        byte[] out = new byte[p];
        System.arraycopy(tmp, 0, out, 0, p);
        return out;
    }

    private static String decodeUtf8(byte[] data, int off, int len) {
        if (data == null || len <= 0 || off < 0 || off + len > data.length) return null;
        String out = "";
        int p = off;
        int end = off + len;
        while (p < end) {
            int b0 = data[p++] & 0xFF;
            int ch;
            if ((b0 & 0x80) == 0) {
                ch = b0;
            } else if ((b0 & 0xE0) == 0xC0 && p < end) {
                int b1 = data[p++] & 0xFF;
                ch = ((b0 & 0x1F) << 6) | (b1 & 0x3F);
            } else if ((b0 & 0xF0) == 0xE0 && p + 1 < end) {
                int b1 = data[p++] & 0xFF;
                int b2 = data[p++] & 0xFF;
                ch = ((b0 & 0x0F) << 12) | ((b1 & 0x3F) << 6) | (b2 & 0x3F);
            } else {
                ch = '?';
            }
            out = out + String.valueOf((char) ch);
        }
        return out;
    }

    private static void safeClose(RecordStore rs) {
        if (rs != null) {
            try { rs.closeRecordStore(); } catch (Throwable t) {}
        }
    }

    private static void safeDestroy(RecordEnumeration re) {
        if (re != null) {
            try { re.destroy(); } catch (Throwable t) {}
        }
    }

    private static void sortIds(int[] ids, int n) {
        for (int i = 1; i < n; i++) {
            int v = ids[i];
            int j = i - 1;
            while (j >= 0 && ids[j] > v) {
                ids[j + 1] = ids[j];
                j--;
            }
            ids[j + 1] = v;
        }
    }

    private static int[] appendInt(int[] arr, int count, int val) {
        if (count >= arr.length) {
            int[] bigger = new int[arr.length == 0 ? 8 : arr.length * 2];
            System.arraycopy(arr, 0, bigger, 0, count);
            arr = bigger;
        }
        arr[count] = val;
        return arr;
    }

    private static int[] trimInts(int[] arr, int count) {
        if (count == 0) return new int[0];
        if (count == arr.length) return arr;
        int[] out = new int[count];
        System.arraycopy(arr, 0, out, 0, count);
        return out;
    }

    private static int[] findRecordIdsByTagAndHash(RecordStore rs, int tag, int worldHash) {
        RecordEnumeration re = null;
        try {
            int[] ids = new int[8];
            int n = 0;
            re = rs.enumerateRecords(null, null, false);
            while (re.hasNextElement()) {
                int id = re.nextRecordId();
                if (rs.getRecordSize(id) < RMS_TAG_PREFIX) continue;
                byte[] rec = rs.getRecord(id);
                if (rec != null && rec.length >= RMS_TAG_PREFIX
                        && (rec[0] & 0xFF) == tag && readInt(rec, 1) == worldHash) {
                    ids = appendInt(ids, n, id);
                    n++;
                }
            }
            sortIds(ids, n);
            return trimInts(ids, n);
        } catch (Throwable t) {
            return new int[0];
        } finally {
            safeDestroy(re);
        }
    }

    private static void writeChunkHeader(byte[] buf, int tag, int worldHash,
                                         int chunkIdx, int totalChunks, int size) {
        buf[0] = (byte) (tag & 0xFF);
        writeInt(buf, 1, worldHash);
        buf[5] = (byte) ((chunkIdx >> 8) & 0xFF);
        buf[6] = (byte) (chunkIdx & 0xFF);
        buf[7] = (byte) ((totalChunks >> 8) & 0xFF);
        buf[8] = (byte) (totalChunks & 0xFF);
        buf[9] = (byte) ((size >> 8) & 0xFF);
        buf[10] = (byte) (size & 0xFF);
    }

    public static String formatRmsError(Throwable t, int neededBytes, RecordStore rs) {
        int avail = -1;
        if (rs != null) {
            try { avail = rs.getSizeAvailable(); } catch (Throwable ig) {}
        }
        String raw = (t != null) ? t.toString() : null;
        boolean isFull = (t instanceof RecordStoreFullException)
            || (raw != null && (raw.indexOf("RecordStoreFullException") >= 0 || raw.indexOf("Full") >= 0));
        if (isFull) {
            String msg = "RMS Full: " + neededBytes + "B";
            if (avail >= 0) {
                msg = msg + MenuUI.tr(" (св.", " (free ") + avail + "B)";
            }
            return msg;
        }
        String shortName = (raw != null && raw.length() > 0) ? raw : "Error";
        int col = shortName.indexOf(':');
        int cut = 0;
        int p = 0;
        while ((p = shortName.indexOf('.', p)) >= 0) {
            if (col >= 0 && p >= col) break;
            cut = p + 1;
            p++;
        }
        if (cut > 0 && cut < shortName.length()) shortName = shortName.substring(cut);
        return MenuUI.tr("RMS: ", "RMS Err: ") + shortName + " (" + neededBytes + "B)";
    }

    private static int countPackedBytes(byte[] blocks) {
        int total = 0;
        int idx = 0;
        int len = blocks.length;
        while (idx < len) {
            byte val = blocks[idx];
            int run = 1;
            while (idx + run < len && blocks[idx + run] == val && run < 255) run++;
            int u = val & 0xFF;
            if (u <= 126) total += (run == 1 ? 1 : 2);
            else total += 3;
            idx += run;
        }
        return total;
    }

    private static byte[] unpackRleBits(byte[] packed, int expectedLen) {
        byte[] blocks = new byte[expectedLen];
        int p = 0;
        int pos = 0;
        int plen = packed.length;
        while (p < plen && pos < expectedLen) {
            int b0 = packed[p++] & 0xFF;
            if (b0 <= 126) {
                blocks[pos++] = (byte) b0;
            } else if (b0 == 0xFF) {
                if (p + 1 >= plen) break;
                int run = packed[p++] & 0xFF;
                byte val = packed[p++];
                for (int k = 0; k < run && pos < expectedLen; k++) blocks[pos++] = val;
            } else if ((b0 & 0x80) != 0) {
                if (p >= plen) break;
                byte val = (byte) (b0 & 0x7F);
                int run = packed[p++] & 0xFF;
                for (int k = 0; k < run && pos < expectedLen; k++) blocks[pos++] = val;
            }
        }
        return blocks;
    }

    private static int inferBlockSize(byte[] blocks) {
        if (blocks == null || blocks.length < H) return W;
        if (W >= 8 && W <= 256 && W * H * W == blocks.length) return W;
        int sq = blocks.length / H;
        if (sq * H != blocks.length) return W;
        int s = (int) Math.sqrt(sq);
        if (s * s == sq && s >= 8 && s <= 256) return s;
        if ((s + 1) * (s + 1) == sq && s + 1 >= 8 && s + 1 <= 256) return s + 1;
        return W;
    }

    private static boolean saveSingleTaggedRecord(int tag, int worldHash, byte[] payload) {
        if (payload == null) return false;
        byte[] rec = new byte[RMS_TAG_PREFIX + payload.length];
        rec[0] = (byte) (tag & 0xFF);
        writeInt(rec, 1, worldHash);
        System.arraycopy(payload, 0, rec, RMS_TAG_PREFIX, payload.length);

        RecordStore rs = null;
        try {
            rs = RecordStore.openRecordStore(MAIN_STORE, true);
            int[] ids = findRecordIdsByTagAndHash(rs, tag, worldHash);
            if (ids.length > 0) {
                rs.setRecord(ids[ids.length - 1], rec, 0, rec.length);
                for (int i = 0; i < ids.length - 1; i++) {
                    rs.deleteRecord(ids[i]);
                }
            } else {
                rs.addRecord(rec, 0, rec.length);
            }
            return true;
        } catch (Throwable t) {
            lastError = formatRmsError(t, rec.length, rs);
            return false;
        } finally {
            safeClose(rs);
        }
    }

    private static byte[] loadSingleTaggedRecord(int tag, int worldHash, int minPayloadLen) {
        RecordStore rs = null;
        RecordEnumeration re = null;
        try {
            rs = RecordStore.openRecordStore(MAIN_STORE, false);
            int bestId = -1;
            byte[] bestPayload = null;
            int minRecLen = RMS_TAG_PREFIX + minPayloadLen;
            re = rs.enumerateRecords(null, null, false);
            while (re.hasNextElement()) {
                int id = re.nextRecordId();
                if (rs.getRecordSize(id) < minRecLen) continue;
                byte[] rec = rs.getRecord(id);
                if (rec != null && rec.length >= minRecLen
                        && (rec[0] & 0xFF) == tag && readInt(rec, 1) == worldHash) {
                    if (id > bestId) {
                        int plen = rec.length - RMS_TAG_PREFIX;
                        byte[] payload = new byte[plen];
                        System.arraycopy(rec, RMS_TAG_PREFIX, payload, 0, plen);
                        bestId = id;
                        bestPayload = payload;
                    }
                }
            }
            return bestPayload;
        } catch (Throwable t) {
            return null;
        } finally {
            safeDestroy(re);
            safeClose(rs);
        }
    }

    private static void deleteRecordsByTags(int worldHash, int tag1, int tag2) {
        RecordStore rs = null;
        RecordEnumeration re = null;
        try {
            rs = RecordStore.openRecordStore(MAIN_STORE, false);
            int[] toDelete = new int[8];
            int n = 0;
            re = rs.enumerateRecords(null, null, false);
            while (re.hasNextElement()) {
                int id = re.nextRecordId();
                if (rs.getRecordSize(id) < RMS_TAG_PREFIX) continue;
                byte[] rec = rs.getRecord(id);
                if (rec == null || rec.length < RMS_TAG_PREFIX) continue;
                int t = rec[0] & 0xFF;
                if ((t == tag1 || (tag2 >= 0 && t == tag2)) && readInt(rec, 1) == worldHash) {
                    toDelete = appendInt(toDelete, n, id);
                    n++;
                }
            }
            safeDestroy(re);
            re = null;
            for (int i = 0; i < n; i++) {
                rs.deleteRecord(toDelete[i]);
            }
        } catch (Throwable t) {
        } finally {
            safeDestroy(re);
            safeClose(rs);
        }
    }

    private static boolean saveChunkedBlocks(int chunkTag, String worldName, byte[] blocks, int size, boolean writeHeader) {
        if (worldName == null || blocks == null || blocks.length == 0) return false;
        if (size < 8 || size > 256 || size * H * size != blocks.length) {
            size = inferBlockSize(blocks);
        }
        int worldHash = hashWorldName(worldName);
        RecordStore rs = null;
        RecordEnumeration re = null;
        int totalBytes = 0;
        int totalChunks = 0;
        try {
            // 1. Точный подсчёт размера потока RLE + 7-битная упаковка (без лишних аллокаций)
            totalBytes = countPackedBytes(blocks);
            totalChunks = (totalBytes + RMS_CHUNK_PAYLOAD - 1) / RMS_CHUNK_PAYLOAD;
            if (totalChunks < 1) totalChunks = 1;
            lastSavedCompressedBytes = totalBytes;
            lastSavedChunkCount = totalChunks;

            // 2. Открываем общий mc_data ОДИН раз и одним проходом собираем ID существующих записей этого мира
            rs = RecordStore.openRecordStore(MAIN_STORE, true);
            int[] chunkIds = new int[totalChunks];
            int chunkIdCount = 0;
            int[] headerIds = new int[2];
            int headerIdCount = 0;

            re = rs.enumerateRecords(null, null, false);
            while (re.hasNextElement()) {
                int id = re.nextRecordId();
                if (rs.getRecordSize(id) < RMS_TAG_PREFIX) continue;
                byte[] rec = rs.getRecord(id);
                if (rec == null || rec.length < RMS_TAG_PREFIX) continue;
                if (readInt(rec, 1) != worldHash) continue;
                int t = rec[0] & 0xFF;
                if (t == chunkTag) {
                    chunkIds = appendInt(chunkIds, chunkIdCount, id);
                    chunkIdCount++;
                } else if (writeHeader && t == TAG_WORLD_HEADER) {
                    headerIds = appendInt(headerIds, headerIdCount, id);
                    headerIdCount++;
                }
            }
            safeDestroy(re);
            re = null;
            sortIds(chunkIds, chunkIdCount);
            if (writeHeader) sortIds(headerIds, headerIdCount);

            // 3. Пишем непрерывный RLE-поток кусками строго <= 2048 байт (включая 11-байтный заголовок)
            byte[] buf = new byte[RMS_CHUNK_MAX];
            int pos = RMS_CHUNK_HEADER;
            int chunkIdx = 0;
            int idx = 0;
            int len = blocks.length;
            byte[] enc = new byte[3];

            while (idx < len) {
                byte val = blocks[idx];
                int run = 1;
                while (idx + run < len && blocks[idx + run] == val && run < 255) run++;
                int u = val & 0xFF;
                int encLen;
                if (u <= 126) {
                    if (run == 1) {
                        enc[0] = (byte) u;
                        encLen = 1;
                    } else {
                        enc[0] = (byte) (0x80 | u);
                        enc[1] = (byte) (run & 0xFF);
                        encLen = 2;
                    }
                } else {
                    enc[0] = (byte) 0xFF;
                    enc[1] = (byte) (run & 0xFF);
                    enc[2] = val;
                    encLen = 3;
                }
                for (int e = 0; e < encLen; e++) {
                    if (pos >= RMS_CHUNK_MAX) {
                        writeChunkHeader(buf, chunkTag, worldHash, chunkIdx, totalChunks, size);
                        if (chunkIdx < chunkIdCount) {
                            rs.setRecord(chunkIds[chunkIdx], buf, 0, pos);
                        } else {
                            rs.addRecord(buf, 0, pos);
                        }
                        chunkIdx++;
                        pos = RMS_CHUNK_HEADER;
                    }
                    buf[pos++] = enc[e];
                }
                idx += run;
            }
            if (pos > RMS_CHUNK_HEADER || chunkIdx == 0) {
                writeChunkHeader(buf, chunkTag, worldHash, chunkIdx, totalChunks, size);
                if (chunkIdx < chunkIdCount) {
                    rs.setRecord(chunkIds[chunkIdx], buf, 0, pos);
                } else {
                    rs.addRecord(buf, 0, pos);
                }
                chunkIdx++;
            }
            for (int i = chunkIdx; i < chunkIdCount; i++) {
                rs.deleteRecord(chunkIds[i]);
            }

            // 4. Обновляем/добавляем заголовок мира [0x10, hash(4B), size(2B), nameLen(1B), nameUTF8...]
            // после успешной записи всех чанков (в том же открытом RecordStore)
            if (writeHeader) {
                byte[] nameUtf8 = encodeUtf8(worldName, WORLD_NAME_MAX_UTF8);
                byte[] hdr = new byte[8 + nameUtf8.length];
                hdr[0] = (byte) TAG_WORLD_HEADER;
                writeInt(hdr, 1, worldHash);
                hdr[5] = (byte) ((size >> 8) & 0xFF);
                hdr[6] = (byte) (size & 0xFF);
                hdr[7] = (byte) (nameUtf8.length & 0xFF);
                if (nameUtf8.length > 0) {
                    System.arraycopy(nameUtf8, 0, hdr, 8, nameUtf8.length);
                }
                if (headerIdCount > 0) {
                    rs.setRecord(headerIds[headerIdCount - 1], hdr, 0, hdr.length);
                    for (int i = 0; i < headerIdCount - 1; i++) {
                        rs.deleteRecord(headerIds[i]);
                    }
                } else {
                    rs.addRecord(hdr, 0, hdr.length);
                }
            }
            return true;
        } catch (Throwable t) {
            int reportedBytes = totalBytes > 0 ? totalBytes : blocks.length;
            if (totalBytes > 0) {
                int chunks = totalChunks > 0 ? totalChunks : ((totalBytes + RMS_CHUNK_PAYLOAD - 1) / RMS_CHUNK_PAYLOAD);
                if (chunks < 1) chunks = 1;
                reportedBytes = totalBytes + chunks * RMS_CHUNK_HEADER;
            }
            lastError = formatRmsError(t, reportedBytes, rs);
            return false;
        } finally {
            safeDestroy(re);
            safeClose(rs);
        }
    }

    private static byte[] loadChunkedBlocks(int chunkTag, String worldName, int expectedSize) {
        if (worldName == null) return null;
        int worldHash = hashWorldName(worldName);
        RecordStore rs = null;
        RecordEnumeration re = null;
        try {
            rs = RecordStore.openRecordStore(MAIN_STORE, false);

            int[] recIds = new int[16];
            int[] recIdx = new int[16];
            int[] recTc = new int[16];
            int[] recSz = new int[16];
            int n = 0;

            re = rs.enumerateRecords(null, null, false);
            while (re.hasNextElement()) {
                int id = re.nextRecordId();
                if (rs.getRecordSize(id) < RMS_CHUNK_HEADER) continue;
                byte[] rec = rs.getRecord(id);
                if (rec == null || rec.length < RMS_CHUNK_HEADER) continue;
                if ((rec[0] & 0xFF) != chunkTag || readInt(rec, 1) != worldHash) continue;
                int cIdx = ((rec[5] & 0xFF) << 8) | (rec[6] & 0xFF);
                int tc = ((rec[7] & 0xFF) << 8) | (rec[8] & 0xFF);
                int sz = ((rec[9] & 0xFF) << 8) | (rec[10] & 0xFF);
                if (tc < 1 || tc > 4096 || sz < 8 || sz > 256 || cIdx < 0 || cIdx >= tc) continue;
                if (n >= recIds.length) {
                    int cap = recIds.length * 2;
                    int[] nIds = new int[cap];
                    int[] nIdx = new int[cap];
                    int[] nTc = new int[cap];
                    int[] nSz = new int[cap];
                    System.arraycopy(recIds, 0, nIds, 0, n);
                    System.arraycopy(recIdx, 0, nIdx, 0, n);
                    System.arraycopy(recTc, 0, nTc, 0, n);
                    System.arraycopy(recSz, 0, nSz, 0, n);
                    recIds = nIds;
                    recIdx = nIdx;
                    recTc = nTc;
                    recSz = nSz;
                }
                recIds[n] = id;
                recIdx[n] = cIdx;
                recTc[n] = tc;
                recSz[n] = sz;
                n++;
            }
            safeDestroy(re);
            re = null;
            if (n == 0) return null;

            // Сортируем по recordId (последняя запись имеет приоритет)
            for (int i = 1; i < n; i++) {
                int vId = recIds[i];
                int vIdx = recIdx[i];
                int vTc = recTc[i];
                int vSz = recSz[i];
                int j = i - 1;
                while (j >= 0 && recIds[j] > vId) {
                    recIds[j + 1] = recIds[j];
                    recIdx[j + 1] = recIdx[j];
                    recTc[j + 1] = recTc[j];
                    recSz[j + 1] = recSz[j];
                    j--;
                }
                recIds[j + 1] = vId;
                recIdx[j + 1] = vIdx;
                recTc[j + 1] = vTc;
                recSz[j + 1] = vSz;
            }

            int totalChunks = recTc[n - 1];
            int savedSize = recSz[n - 1];
            if (expectedSize > 0 && savedSize != expectedSize) return null;

            int[] chunkIds = new int[totalChunks];
            for (int i = 0; i < n; i++) {
                if (recTc[i] == totalChunks && recSz[i] == savedSize) {
                    chunkIds[recIdx[i]] = recIds[i];
                }
            }
            for (int c = 0; c < totalChunks; c++) {
                if (chunkIds[c] == 0) return null;
            }

            // Склеиваем все 2 КБ чанки в один сжатый массив перед распаковкой RLE
            int packedLen = 0;
            for (int c = 0; c < totalChunks; c++) {
                int recSize = rs.getRecordSize(chunkIds[c]);
                if (recSize < RMS_CHUNK_HEADER) return null;
                packedLen += (recSize - RMS_CHUNK_HEADER);
            }
            byte[] packed = new byte[packedLen];
            int off = 0;
            for (int c = 0; c < totalChunks; c++) {
                byte[] rec = rs.getRecord(chunkIds[c]);
                if (rec == null || rec.length < RMS_CHUNK_HEADER) return null;
                int partLen = rec.length - RMS_CHUNK_HEADER;
                if (partLen > 0) {
                    System.arraycopy(rec, RMS_CHUNK_HEADER, packed, off, partLen);
                    off += partLen;
                }
            }
            int expectedLen = savedSize * H * savedSize;
            lastLoadedChunkSize = savedSize;
            return unpackRleBits(packed, expectedLen);
        } catch (Throwable t) {
            return null;
        } finally {
            safeDestroy(re);
            safeClose(rs);
        }
    }

    public static Vector listWorlds() {
        Vector list = new Vector();
        RecordStore rs = null;
        RecordEnumeration re = null;
        try {
            rs = RecordStore.openRecordStore(MAIN_STORE, false);
            re = rs.enumerateRecords(null, null, false);
            while (re.hasNextElement()) {
                int id = re.nextRecordId();
                if (rs.getRecordSize(id) < 8) continue;
                byte[] rec = rs.getRecord(id);
                if (rec == null || rec.length < 8 || (rec[0] & 0xFF) != TAG_WORLD_HEADER) continue;
                int nameLen = rec[7] & 0xFF;
                if (nameLen <= 0 || 8 + nameLen > rec.length) continue;
                String display = decodeUtf8(rec, 8, nameLen);
                if (display == null || display.length() == 0) continue;
                boolean exists = false;
                for (int i = 0; i < list.size(); i++) {
                    if (display.equals(list.elementAt(i))) {
                        exists = true;
                        break;
                    }
                }
                if (!exists) list.addElement(display);
            }
        } catch (Throwable t) {
        } finally {
            safeDestroy(re);
            safeClose(rs);
        }
        return list;
    }

    public static boolean saveWorld(String name, byte[] blocks) {
        return saveWorld(name, blocks, inferBlockSize(blocks));
    }

    public static boolean saveWorld(String name, byte[] blocks, int size) {
        lastError = null;
        return saveChunkedBlocks(TAG_WORLD_CHUNK, name, blocks, size, true);
    }

    public static void deleteWorld(String name) {
        if (name == null) return;
        int h = hashWorldName(name);
        deleteRecordsByTags(h, TAG_WORLD_HEADER, TAG_WORLD_CHUNK);
        deleteRecordsByTags(h, TAG_BLOCK_ROT, TAG_DUNGEON_CHESTS);
    }

    public static byte[] loadWorld(String name) {
        byte[] blocks = loadChunkedBlocks(TAG_WORLD_CHUNK, name, 0);
        if (blocks != null) setSize(lastLoadedChunkSize);
        return blocks;
    }

    public static boolean savePlayerData(String name, int[] invItem, int[] invCount, int[] armorItem,
                                         int selectedSlot, boolean keepInventory, int maxEntities) {
        if (name == null || invItem == null || invCount == null || armorItem == null) return false;
        byte[] packed = new byte[104];
        packed[0] = (byte) 0xFB;
        packed[1] = 1;
        packed[2] = (byte) (selectedSlot & 0xFF);
        packed[3] = (byte) (keepInventory ? 1 : 0);
        packed[4] = (byte) ((maxEntities >> 8) & 0xFF);
        packed[5] = (byte) (maxEntities & 0xFF);
        int pos = 6;
        for (int i = 0; i < 30; i++) {
            int id = invItem[i];
            int cnt = invCount[i];
            if (id < 0 || cnt <= 0) { id = 0; cnt = 0; }
            packed[pos++] = (byte) ((id >> 8) & 0xFF);
            packed[pos++] = (byte) (id & 0xFF);
            packed[pos++] = (byte) (cnt & 0xFF);
        }
        for (int i = 0; i < 4; i++) {
            int aid = armorItem[i];
            if (aid < 0) aid = 0;
            packed[pos++] = (byte) ((aid >> 8) & 0xFF);
            packed[pos++] = (byte) (aid & 0xFF);
        }
        return saveSingleTaggedRecord(TAG_PLAYER_DATA, hashWorldName(name), packed);
    }

    public static int[] loadPlayerData(String name, int[] invItem, int[] invCount, int[] armorItem) {
        if (name == null || invItem == null || invCount == null || armorItem == null) return null;
        try {
            byte[] packed = loadSingleTaggedRecord(TAG_PLAYER_DATA, hashWorldName(name), 104);
            if (packed == null || packed.length < 104) return null;
            if ((packed[0] & 0xFF) != 0xFB || (packed[1] & 0xFF) != 1) return null;
            int selectedSlot = packed[2] & 0xFF;
            int keepInv = packed[3] & 0xFF;
            int maxEnt = ((packed[4] & 0xFF) << 8) | (packed[5] & 0xFF);
            int pos = 6;
            for (int i = 0; i < 30; i++) {
                int id = ((packed[pos] & 0xFF) << 8) | (packed[pos + 1] & 0xFF);
                int cnt = packed[pos + 2] & 0xFF;
                pos += 3;
                if (id <= 0 || cnt <= 0) { id = 0; cnt = 0; }
                invItem[i] = id;
                invCount[i] = cnt;
            }
            for (int i = 0; i < 4; i++) {
                int aid = ((packed[pos] & 0xFF) << 8) | (packed[pos + 1] & 0xFF);
                pos += 2;
                armorItem[i] = aid > 0 ? aid : 0;
            }
            return new int[]{selectedSlot, keepInv, maxEnt};
        } catch (Throwable t) {
            return null;
        }
    }

    public static void deletePlayerData(String name) {
        if (name == null) return;
        deleteRecordsByTags(hashWorldName(name), TAG_PLAYER_DATA, -1);
    }

    // ==================== ГЕНЕРАЦИЯ И ХРАНЕНИЕ АДА (NETHER) ====================

    public static byte[] generateNether(int size, int portalX, int portalY, int portalZ,
                                        boolean portalAxisX, int portalW, int portalH) {
        setSize(size);

        netherFortressChestX = -1; netherFortressChestY = -1; netherFortressChestZ = -1;
        netherFortressSpawnerX = -1; netherFortressSpawnerY = -1; netherFortressSpawnerZ = -1;

        byte[] blocks = new byte[W * H * D];
        Random rnd = new Random(System.currentTimeMillis() ^ 0x5A3C9E1L);

        int lavaLevel = 11;
        float p1 = rnd.nextFloat() * 6.28f;
        float p2 = rnd.nextFloat() * 6.28f;
        float p3 = rnd.nextFloat() * 6.28f;

        // 1. Рельеф Ада: бедрок снизу и сверху, холмы незерака, море лавы, свод потолка
        for (int z = 0; z < D; z++) {
            for (int x = 0; x < W; x++) {
                double floorNoise = 14.0
                    + Math.sin(x * 0.22 + p1) * 3.0
                    + Math.cos(z * 0.22 + p2) * 3.0
                    + Math.sin((x + z) * 0.14 + p3) * 1.6;
                int floorY = (int) floorNoise;
                if (floorY < 8) floorY = 8;
                if (floorY > 21) floorY = 21;

                double ceilNoise = 42.0
                    + Math.sin(x * 0.18 + p2) * 3.5
                    + Math.cos(z * 0.18 + p3) * 3.5;
                int ceilY = (int) ceilNoise;
                if (ceilY < 35) ceilY = 35;
                if (ceilY > H - 6) ceilY = H - 6;

                setBlk(blocks, x, 0, z, (byte) 29); // Бедрок дна
                for (int y = 1; y <= floorY; y++) {
                    setBlk(blocks, x, y, z, (byte) 31); // Незерак
                }
                for (int y = floorY + 1; y <= lavaLevel; y++) {
                    setBlk(blocks, x, y, z, (byte) 32); // Море лавы
                }
                for (int y = ceilY; y < H - 1; y++) {
                    setBlk(blocks, x, y, z, (byte) 31); // Свод из незерака
                }
                setBlk(blocks, x, H - 1, z, (byte) 29); // Бедрок потолка
            }
        }

        // 2. Незерские руды (золотая руда 56 и кварц 59) и немного гравия (21)
        spawnNetherOres(blocks, rnd, (byte) 56, 2, 20, Math.max(2, (W * D) / 36), 4);
        spawnNetherOres(blocks, rnd, (byte) 59, 2, 20, Math.max(2, (W * D) / 30), 4);
        spawnNetherOres(blocks, rnd, (byte) 56, 36, H - 3, Math.max(1, (W * D) / 60), 3);
        spawnNetherOres(blocks, rnd, (byte) 59, 36, H - 3, Math.max(1, (W * D) / 50), 4);
        spawnNetherOres(blocks, rnd, (byte) 21, lavaLevel - 1, lavaLevel + 2, Math.max(1, (W * D) / 90), 4);

        // 3. Границы зоны портала (чтобы не затереть портал крепостью)
        int px0 = portalAxisX ? (portalX - 1) : portalX;
        int px1 = portalAxisX ? (portalX + portalW) : portalX;
        int pz0 = portalAxisX ? portalZ : (portalZ - 1);
        int pz1 = portalAxisX ? portalZ : (portalZ + portalW);
        int py0 = portalY - 1;
        int py1 = portalY + portalH;
        int pCx = (px0 + px1) / 2;
        int pCz = (pz0 + pz1) / 2;

        // 4. Незерские колонны для атмосферы (только в мирах >= 20x20, вдали от портала)
        if (W >= 20) {
            int pillarCount = Math.max(2, (W * D) / 260);
            for (int p = 0; p < pillarCount; p++) {
                int cx = 2 + rnd.nextInt(Math.max(1, W - 4));
                int cz = 2 + rnd.nextInt(Math.max(1, D - 4));
                if (cx >= px0 - 3 && cx <= px1 + 3 && cz >= pz0 - 3 && cz <= pz1 + 3) continue;
                for (int y = 8; y < H - 3; y++) {
                    if (getBlk(blocks, cx, y, cz) == 0 || getBlk(blocks, cx, y, cz) == 32) {
                        setBlk(blocks, cx, y, cz, (byte) 31);
                    }
                }
            }
        }

        // 5. Адская крепость — генерируется ВСЕГДА, независимо от размера мира!
        buildNetherFortress(blocks, rnd, px0, py0, pz0, px1, py1, pz1, pCx, pCz, lavaLevel);

        return blocks;
    }

    private static void buildNetherFortress(byte[] blocks, Random rnd,
                                            int px0, int py0, int pz0, int px1, int py1, int pz1,
                                            int pCx, int pCz, int lavaLevel) {
        int fw = (W >= 24) ? 7 : ((W >= 14) ? 5 : 4);
        int fd = (D >= 24) ? 7 : ((D >= 14) ? 5 : 4);
        if (fw > W - 2) fw = W - 2;
        if (fd > D - 2) fd = D - 2;
        if (fw < 4) fw = 4;
        if (fd < 4) fd = 4;

        // Размещаем крепость в самом дальнем от портала углу/квадранте карты
        int fx0 = (pCx < W / 2) ? (W - 1 - fw) : 1;
        int fz0 = (pCz < D / 2) ? (D - 1 - fd) : 1;
        if (fx0 < 1) fx0 = 1;
        if (fz0 < 1) fz0 = 1;
        if (fx0 + fw > W - 1) fx0 = W - 1 - fw;
        if (fz0 + fd > D - 1) fz0 = D - 1 - fd;

        int fx1 = fx0 + fw - 1;
        int fz1 = fz0 + fd - 1;

        // Высота пола крепости (над морем лавы, не перекрывается с порталом даже в мире 8x8)
        int fy = lavaLevel + 5; // 16
        boolean overlapsPortalXZ = (fx0 <= px1 + 1 && fx1 >= px0 - 1 && fz0 <= pz1 + 1 && fz1 >= pz0 - 1);
        if (overlapsPortalXZ) {
            if (py1 + 2 <= 27) {
                fy = py1 + 2;
            } else {
                fy = Math.max(lavaLevel + 1, py0 - 6);
            }
        }
        if (fy < 4) fy = 4;
        if (fy + 6 > H - 3) fy = H - 9;

        // Опорные колонны по 4 углам вниз до самого дна
        for (int y = 1; y < fy; y++) {
            setBlk(blocks, fx0, y, fz0, (byte) 53);
            setBlk(blocks, fx1, y, fz0, (byte) 53);
            setBlk(blocks, fx0, y, fz1, (byte) 53);
            setBlk(blocks, fx1, y, fz1, (byte) 53);
        }

        // Расчистка внутреннего пространства и пространства над крепостью
        for (int z = fz0; z <= fz1; z++) {
            for (int x = fx0; x <= fx1; x++) {
                // Пол крепости
                byte floorBlk = (rnd.nextInt(5) == 0) ? (byte) 55 : (byte) 53;
                setBlk(blocks, x, fy, z, floorBlk);
                // Воздух внутри (4 блока) + запас над стенами
                for (int y = fy + 1; y <= fy + 6 && y < H - 1; y++) {
                    setBlk(blocks, x, y, z, (byte) 0);
                }
            }
        }

        // Определяем, в какую сторону от крепости находится портал — там делаем входы
        int fCx = fx0 + fw / 2;
        int fCz = fz0 + fd / 2;
        int doorOffsetX = fw / 2;
        int doorOffsetZ = fd / 2;
        boolean doorNorth = (pCz <= fCz);
        boolean doorSouth = (pCz > fCz);
        boolean doorWest = (pCx <= fCx);
        boolean doorEast = (pCx > fCx);

        // Стены из адских кирпичей (53 / 55) и резные угловые башни (54)
        for (int z = fz0; z <= fz1; z++) {
            for (int x = fx0; x <= fx1; x++) {
                boolean isCorner = ((x == fx0 || x == fx1) && (z == fz0 || z == fz1));
                boolean isEdge = (x == fx0 || x == fx1 || z == fz0 || z == fz1);
                if (!isEdge) continue;

                boolean isDoor = false;
                if (z == fz0 && doorNorth && x == fx0 + doorOffsetX) isDoor = true;
                if (z == fz1 && doorSouth && x == fx0 + doorOffsetX) isDoor = true;
                if (x == fx0 && doorWest && z == fz0 + doorOffsetZ) isDoor = true;
                if (x == fx1 && doorEast && z == fz0 + doorOffsetZ) isDoor = true;

                if (isCorner) {
                    for (int y = fy + 1; y <= fy + 4; y++) {
                        setBlk(blocks, x, y, z, (byte) 54); // Резной незер-кирпич
                    }
                    setBlk(blocks, x, fy + 5, z, (byte) 53); // Зубец угла
                } else if (isDoor) {
                    // Арочный вход высотой 2 блока
                    setBlk(blocks, x, fy + 1, z, (byte) 0);
                    setBlk(blocks, x, fy + 2, z, (byte) 0);
                    setBlk(blocks, x, fy + 3, z, (byte) 53);
                    setBlk(blocks, x, fy + 4, z, (byte) 53);
                } else {
                    for (int y = fy + 1; y <= fy + 4; y++) {
                        byte wallBlk = (rnd.nextInt(6) == 0) ? (byte) 55 : (byte) 53;
                        setBlk(blocks, x, y, z, wallBlk);
                    }
                    // Зубцы крепости через один блок
                    if (((x - fx0) + (z - fz0)) % 2 == 0) {
                        setBlk(blocks, x, fy + 5, z, (byte) 53);
                    }
                }
            }
        }

        // Поперечные балки наверху (красивый открытый свод, чтобы крепость хорошо просматривалась)
        for (int x = fx0 + 1; x < fx1; x++) {
            setBlk(blocks, x, fy + 4, fz0 + doorOffsetZ, (byte) 53);
        }

        // Мост от входа крепости к центру/порталу в больших мирах (>= 20x20)
        if (W >= 20 && D >= 20) {
            int stepX = (pCx > fCx) ? 1 : -1;
            int bx = (stepX > 0) ? (fx1 + 1) : (fx0 - 1);
            int bz = fz0 + doorOffsetZ;
            int maxLen = Math.min(8, Math.abs(pCx - bx) - 2);
            for (int s = 0; s < maxLen; s++) {
                int cx = bx + stepX * s;
                if (cx < 1 || cx >= W - 1) break;
                if (cx >= px0 - 1 && cx <= px1 + 1 && bz >= pz0 - 2 && bz <= pz1 + 2) break;
                // Настил моста шириной 3
                for (int dz = -1; dz <= 1; dz++) {
                    int cz = bz + dz;
                    if (cz < 1 || cz >= D - 1) continue;
                    setBlk(blocks, cx, fy, cz, (byte) 53);
                    setBlk(blocks, cx, fy + 1, cz, (byte) 0);
                    setBlk(blocks, cx, fy + 2, cz, (byte) 0);
                    setBlk(blocks, cx, fy + 3, cz, (byte) 0);
                }
                if (bz - 1 >= 1) setBlk(blocks, cx, fy + 1, bz - 1, (byte) 53);
                if (bz + 1 < D - 1) setBlk(blocks, cx, fy + 1, bz + 1, (byte) 53);
                if (s % 4 == 2) {
                    for (int y = 1; y < fy; y++) {
                        setBlk(blocks, cx, y, bz, (byte) 53);
                    }
                }
            }
        }

        // 1 СУНДУК (19) и 1 СПАВНЕР ИФРИТОВ (64) строго внутри крепости
        int chX = fx0 + 1;
        int chY = fy + 1;
        int chZ = fz0 + 1;
        int spX = fx1 - 1;
        int spY = fy + 1;
        int spZ = fz1 - 1;

        setBlk(blocks, chX, chY - 1, chZ, (byte) 54);
        setBlk(blocks, chX, chY, chZ, (byte) 19); // Сундук крепости

        setBlk(blocks, spX, spY - 1, spZ, (byte) 54);
        setBlk(blocks, spX, spY, spZ, (byte) 64); // Спавнер ифритов

        netherFortressChestX = chX;
        netherFortressChestY = chY;
        netherFortressChestZ = chZ;
        netherFortressSpawnerX = spX;
        netherFortressSpawnerY = spY;
        netherFortressSpawnerZ = spZ;
    }

    private static void spawnNetherOres(byte[] blocks, Random rnd, byte oreId, int minY, int maxY, int veins, int veinSize) {
        for (int v = 0; v < veins; v++) {
            int vx = rnd.nextInt(W);
            int vy = minY + rnd.nextInt(Math.max(1, maxY - minY + 1));
            int vz = rnd.nextInt(D);
            for (int s = 0; s < veinSize; s++) {
                if (getBlk(blocks, vx, vy, vz) == 31) {
                    setBlk(blocks, vx, vy, vz, oreId);
                }
                vx += rnd.nextInt(3) - 1;
                vy += rnd.nextInt(3) - 1;
                vz += rnd.nextInt(3) - 1;
            }
        }
    }

    public static boolean saveNether(String worldName, byte[] blocks) {
        return saveNether(worldName, blocks, W);
    }

    public static boolean saveNether(String worldName, byte[] blocks, int size) {
        if (blocks == null) return true;
        return saveChunkedBlocks(TAG_NETHER_CHUNK, worldName, blocks, size, false);
    }

    public static void deleteNether(String worldName) {
        if (worldName == null) return;
        deleteRecordsByTags(hashWorldName(worldName), TAG_NETHER_CHUNK, TAG_FORTRESS_CHEST);
    }

    public static boolean saveFortressChest(String worldName, int cx, int cy, int cz, int[][] data) {
        if (worldName == null || cx < 0 || cy < 0 || cz < 0 || data == null) return false;
        byte[] packed = new byte[77];
        packed[0] = (byte) 0xFC;
        packed[1] = (byte) ((cx >> 8) & 0xFF);
        packed[2] = (byte) (cx & 0xFF);
        packed[3] = (byte) ((cy >> 8) & 0xFF);
        packed[4] = (byte) (cy & 0xFF);
        packed[5] = (byte) ((cz >> 8) & 0xFF);
        packed[6] = (byte) (cz & 0xFF);
        int pos = 7;
        for (int i = 0; i < 35; i++) {
            packed[pos++] = (byte) (data[0][i] & 0xFF);
            packed[pos++] = (byte) (data[1][i] & 0xFF);
        }
        return saveSingleTaggedRecord(TAG_FORTRESS_CHEST, hashWorldName(worldName), packed);
    }

    public static int[] loadFortressChest(String worldName, Hashtable targetChests) {
        if (worldName == null || targetChests == null) return null;
        try {
            byte[] packed = loadSingleTaggedRecord(TAG_FORTRESS_CHEST, hashWorldName(worldName), 77);
            if (packed == null || packed.length < 77 || (packed[0] & 0xFF) != 0xFC) return null;
            int cx = ((packed[1] & 0xFF) << 8) | (packed[2] & 0xFF);
            int cy = ((packed[3] & 0xFF) << 8) | (packed[4] & 0xFF);
            int cz = ((packed[5] & 0xFF) << 8) | (packed[6] & 0xFF);
            int[][] data = new int[2][35];
            int pos = 7;
            for (int i = 0; i < 35; i++) {
                data[0][i] = packed[pos++] & 0xFF;
                data[1][i] = packed[pos++] & 0xFF;
            }
            targetChests.put(cx + "," + cy + "," + cz, data);
            return new int[]{cx, cy, cz};
        } catch (Throwable t) {
            return null;
        }
    }

    public static byte[] loadNether(String worldName) {
        return loadChunkedBlocks(TAG_NETHER_CHUNK, worldName, W);
    }

    public static boolean saveDungeonChests(String worldName, int c1x, int c1y, int c1z, int[][] d1,
                                            int c2x, int c2y, int c2z, int[][] d2) {
        if (worldName == null) return false;
        int count = 0;
        if (c1x != -1 && d1 != null) count++;
        if (c2x != -1 && d2 != null) count++;
        if (count == 0) {
            deleteRecordsByTags(hashWorldName(worldName), TAG_DUNGEON_CHESTS, -1);
            return true;
        }
        byte[] packed = new byte[2 + count * 76];
        packed[0] = (byte) 0xFD;
        packed[1] = (byte) count;
        int pos = 2;
        for (int k = 0; k < 2; k++) {
            int cx = (k == 0) ? c1x : c2x;
            int cy = (k == 0) ? c1y : c2y;
            int cz = (k == 0) ? c1z : c2z;
            int[][] data = (k == 0) ? d1 : d2;
            if (cx == -1 || data == null) continue;
            packed[pos++] = (byte) ((cx >> 8) & 0xFF);
            packed[pos++] = (byte) (cx & 0xFF);
            packed[pos++] = (byte) ((cy >> 8) & 0xFF);
            packed[pos++] = (byte) (cy & 0xFF);
            packed[pos++] = (byte) ((cz >> 8) & 0xFF);
            packed[pos++] = (byte) (cz & 0xFF);
            for (int i = 0; i < 35; i++) {
                packed[pos++] = (byte) (data[0][i] & 0xFF);
                packed[pos++] = (byte) (data[1][i] & 0xFF);
            }
        }
        return saveSingleTaggedRecord(TAG_DUNGEON_CHESTS, hashWorldName(worldName), packed);
    }

    public static int[] loadDungeonChests(String worldName, Hashtable targetChests) {
        if (worldName == null || targetChests == null) return null;
        try {
            byte[] packed = loadSingleTaggedRecord(TAG_DUNGEON_CHESTS, hashWorldName(worldName), 78);
            if (packed == null || packed.length < 78 || (packed[0] & 0xFF) != 0xFD) return null;
            int count = packed[1] & 0xFF;
            if (count < 1 || count > 2 || 2 + count * 76 > packed.length) return null;
            int[] coords = new int[]{-1, -1, -1, -1, -1, -1};
            int pos = 2;
            for (int k = 0; k < count; k++) {
                int cx = ((packed[pos] & 0xFF) << 8) | (packed[pos + 1] & 0xFF);
                int cy = ((packed[pos + 2] & 0xFF) << 8) | (packed[pos + 3] & 0xFF);
                int cz = ((packed[pos + 4] & 0xFF) << 8) | (packed[pos + 5] & 0xFF);
                pos += 6;
                int[][] data = new int[2][35];
                for (int i = 0; i < 35; i++) {
                    data[0][i] = packed[pos++] & 0xFF;
                    data[1][i] = packed[pos++] & 0xFF;
                }
                targetChests.put(cx + "," + cy + "," + cz, data);
                coords[k * 3] = cx;
                coords[k * 3 + 1] = cy;
                coords[k * 3 + 2] = cz;
            }
            return coords;
        } catch (Throwable t) {
            return null;
        }
    }

    // ==================== ГЕНЕРАЦИЯ И ХРАНЕНИЕ КРАЯ (END) ====================

    public static int getEndSize(int baseSize) {
        if (baseSize < END_DEFAULT_MIN_SIZE) return END_DEFAULT_MIN_SIZE;
        if (baseSize > 256) return 256;
        return baseSize;
    }

    public static byte[] generateEnd(int size) {
        size = getEndSize(size);
        int endW = size;
        int endD = size;

        byte[] blocks = new byte[endW * H * endD];
        Random rnd = new Random(System.currentTimeMillis() ^ 0x3E7D5A1CL);

        int cx = endW / 2;
        int cz = endD / 2;
        int surfaceY = END_SURFACE_Y;
        endIslandCenterX = cx;
        endIslandCenterZ = cz;

        int rad = Math.min(Math.min(endW, endD) / 2 - 3, 28);
        if (rad < 16) rad = 16;

        float p1 = rnd.nextFloat() * 6.2832f;
        float p2 = rnd.nextFloat() * 6.2832f;
        float p3 = rnd.nextFloat() * 6.2832f;

        // 1. Парящий остров Энда из эндерняка (ID 63)
        for (int z = 1; z < endD - 1; z++) {
            for (int x = 1; x < endW - 1; x++) {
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
                    setEndBlk(blocks, endW, H, endD, x, y, z, (byte) 63); // Эндерняк
                }
            }
        }

        // 2. 8 обсидиановых башен шириной 3x3, высотой 4..8 блоков, сверху бедрок (29) и кристалл Края
        int ringR = (rad * 58) / 100;
        if (ringR < 8) ringR = 8;
        if (ringR > rad - 4) ringR = rad - 4;

        int[] baseHeights = {4, 5, 6, 7, 8, 5, 6, 7};
        int startShift = rnd.nextInt(END_TOWER_COUNT);
        endTowerCount = 0;

        for (int i = 0; i < END_TOWER_COUNT; i++) {
            double ang = i * (Math.PI / 4.0);
            int tx = cx + (int) Math.floor(Math.cos(ang) * ringR + 0.5);
            int tz = cz + (int) Math.floor(Math.sin(ang) * ringR + 0.5);
            if (tx < 2) tx = 2;
            if (tx > endW - 3) tx = endW - 3;
            if (tz < 2) tz = 2;
            if (tz > endD - 3) tz = endD - 3;

            int towerH = baseHeights[(i + startShift) % END_TOWER_COUNT];
            if (towerH < 4) towerH = 4;
            if (towerH > 8) towerH = 8;
            int topObsY = surfaceY + towerH;
            if (topObsY > H - 5) topObsY = H - 5;

            int baseY = surfaceY - 5;
            if (baseY < 3) baseY = 3;

            // Тело башни 3x3 из обсидиана (ID 30)
            for (int dz = -END_TOWER_HALF_W; dz <= END_TOWER_HALF_W; dz++) {
                for (int dx = -END_TOWER_HALF_W; dx <= END_TOWER_HALF_W; dx++) {
                    int bx = tx + dx;
                    int bz = tz + dz;
                    // Подложка из эндерняка, если край башни выходит над скосом острова
                    int underY = baseY - 1;
                    if (underY >= 2 && getEndBlk(blocks, endW, H, endD, bx, underY, bz) == 0) {
                        setEndBlk(blocks, endW, H, endD, bx, underY, bz, (byte) 63);
                    }
                    for (int y = baseY; y <= topObsY; y++) {
                        setEndBlk(blocks, endW, H, endD, bx, y, bz, (byte) 30);
                    }
                    // Чистое пространство над вершиной башни
                    for (int y = topObsY + 1; y <= topObsY + 4 && y < H; y++) {
                        setEndBlk(blocks, endW, H, endD, bx, y, bz, (byte) 0);
                    }
                }
            }

            // Сверху в центре башни — блок бедрока (ID 29), над ним спавнится кристалл Края
            int bedrockY = topObsY + 1;
            setEndBlk(blocks, endW, H, endD, tx, bedrockY, tz, (byte) 29);

            endTowerX[endTowerCount] = tx;
            endTowerY[endTowerCount] = bedrockY;
            endTowerZ[endTowerCount] = tz;
            endTowerCount++;
        }

        // 3. Обратный портал в центре острова (рамка бедрока 29; внутренние 3x3 загорятся только после победы над драконом)
        endReturnPortalX = cx;
        endReturnPortalY = surfaceY;
        endReturnPortalZ = cz;
        for (int dz = -2; dz <= 2; dz++) {
            for (int dx = -2; dx <= 2; dx++) {
                int bx = cx + dx;
                int bz = cz + dz;
                setEndBlk(blocks, endW, H, endD, bx, surfaceY - 1, bz, (byte) 63);
                boolean isInner = (dx >= -1 && dx <= 1 && dz >= -1 && dz <= 1);
                if (isInner) {
                    setEndBlk(blocks, endW, H, endD, bx, surfaceY, bz, (byte) 0); // Загорается после победы над драконом
                } else {
                    setEndBlk(blocks, endW, H, endD, bx, surfaceY, bz, (byte) 29); // Рамка бедрока
                }
                for (int y = surfaceY + 1; y <= surfaceY + 4 && y < H; y++) {
                    setEndBlk(blocks, endW, H, endD, bx, y, bz, (byte) 0);
                }
            }
        }

        // 4. Безопасная площадка спавна игрока рядом с центральным порталом
        endSpawnX = cx;
        endSpawnY = surfaceY + 1;
        endSpawnZ = cz + 4;
        for (int dz = -1; dz <= 1; dz++) {
            for (int dx = -1; dx <= 1; dx++) {
                int sx = endSpawnX + dx;
                int sz = endSpawnZ + dz;
                if (getEndBlk(blocks, endW, H, endD, sx, surfaceY, sz) == 0) {
                    setEndBlk(blocks, endW, H, endD, sx, surfaceY, sz, (byte) 63);
                }
                setEndBlk(blocks, endW, H, endD, sx, surfaceY + 1, sz, (byte) 0);
                setEndBlk(blocks, endW, H, endD, sx, surfaceY + 2, sz, (byte) 0);
            }
        }

        return blocks;
    }

    public static void scanEndTowers(byte[] blocks, int size) {
        endTowerCount = 0;
        if (blocks == null) return;
        int endW = size;
        int endD = size;
        int cx = endW / 2;
        int cz = endD / 2;
        endIslandCenterX = cx;
        endIslandCenterZ = cz;
        endReturnPortalX = cx;
        endReturnPortalY = END_SURFACE_Y;
        endReturnPortalZ = cz;
        endSpawnX = cx;
        endSpawnY = END_SURFACE_Y + 1;
        endSpawnZ = Math.min(endD - 2, cz + 4);

        for (int y = END_SURFACE_Y + 4; y < H - 1 && endTowerCount < END_TOWER_COUNT; y++) {
            for (int z = 1; z < endD - 1 && endTowerCount < END_TOWER_COUNT; z++) {
                for (int x = 1; x < endW - 1 && endTowerCount < END_TOWER_COUNT; x++) {
                    if (getEndBlk(blocks, endW, H, endD, x, y, z) == 29 &&
                        getEndBlk(blocks, endW, H, endD, x, y - 1, z) == 30 &&
                        getEndBlk(blocks, endW, H, endD, x, y + 1, z) == 0) {
                        endTowerX[endTowerCount] = x;
                        endTowerY[endTowerCount] = y;
                        endTowerZ[endTowerCount] = z;
                        endTowerCount++;
                    }
                }
            }
        }
    }

    public static void setEndReturnPortalLit(byte[] blocks, int size, boolean lit) {
        if (blocks == null) return;
        int endW = size;
        int endD = size;
        int cx = endW / 2;
        int cz = endD / 2;
        endReturnPortalX = cx;
        endReturnPortalY = END_SURFACE_Y;
        endReturnPortalZ = cz;
        byte innerId = lit ? (byte) 69 : (byte) 0;
        for (int dz = -1; dz <= 1; dz++) {
            for (int dx = -1; dx <= 1; dx++) {
                setEndBlk(blocks, endW, H, endD, cx + dx, END_SURFACE_Y, cz + dz, innerId);
            }
        }
    }

    private static byte getEndBlk(byte[] blocks, int w, int h, int d, int x, int y, int z) {
        if (x < 0 || x >= w || y < 0 || y >= h || z < 0 || z >= d) return 0;
        return blocks[(y * d + z) * w + x];
    }

    private static void setEndBlk(byte[] blocks, int w, int h, int d, int x, int y, int z, byte id) {
        if (x >= 0 && x < w && y >= 0 && y < h && z >= 0 && z < d) {
            blocks[(y * d + z) * w + x] = id;
        }
    }

    public static boolean saveEnd(String worldName, byte[] blocks, int size) {
        if (blocks == null) return true;
        return saveChunkedBlocks(TAG_END_CHUNK, worldName, blocks, size, false);
    }

    public static void deleteEnd(String worldName) {
        if (worldName == null) return;
        deleteRecordsByTags(hashWorldName(worldName), TAG_END_CHUNK, -1);
    }

    public static byte[] loadEnd(String worldName) {
        byte[] blocks = loadChunkedBlocks(TAG_END_CHUNK, worldName, 0);
        if (blocks != null) endLastLoadedSize = lastLoadedChunkSize;
        return blocks;
    }

    // ==================== СИСТЕМА ВОДЫ И ЛАВЫ ====================

    public static byte[] liqLvl;
    private static int[] waterQueue = new int[512];
    private static boolean[] waterInQueue;
    private static int waterHead = 0, waterTail = 0;
    private static final int[] WATER_DXS = {1, -1, 0, 0};
    private static final int[] WATER_DZS = {0, 0, 1, -1};
    private static int[] waterSlopeBuf = new int[4];
    public static boolean waterSolidChanged = false;

    public static void initWater(int totalBlocks) {
        liqLvl = new byte[totalBlocks];
        waterInQueue = new boolean[totalBlocks];
        waterHead = 0;
        waterTail = 0;
    }

    public static int getWaterLevel(int x, int y, int z) {
        if (liqLvl == null || x < 0 || x >= W || y < 0 || y >= H || z < 0 || z >= D) return 0;
        int idx = (y * D + z) * W + x;
        if (idx < 0 || idx >= liqLvl.length) return 0;
        return liqLvl[idx] & 0xFF;
    }

    public static void setWaterLevel(int x, int y, int z, int lvl) {
        if (liqLvl == null || x < 0 || x >= W || y < 0 || y >= H || z < 0 || z >= D) return;
        int idx = (y * D + z) * W + x;
        if (idx < 0 || idx >= liqLvl.length) return;
        liqLvl[idx] = (byte) lvl;
    }

    // ==================== ПОВОРОТ ДВЕРЕЙ (49/52) И ЛЕСТНИЦ (50) ====================
    // Направление (0..3) хранится в свободном для этих блоков элементе liqLvl[idx]
    // без добавления лишних ID блоков и без выделения второго массива на весь мир.

    public static boolean isRotatableBlock(byte id) {
        return id == 49 || id == 50 || id == 52;
    }

    public static int getBlockRot(int x, int y, int z) {
        if (liqLvl == null || x < 0 || x >= W || y < 0 || y >= H || z < 0 || z >= D) return 0;
        int idx = (y * D + z) * W + x;
        if (idx < 0 || idx >= liqLvl.length) return 0;
        return liqLvl[idx] & 3;
    }

    public static void setBlockRot(int x, int y, int z, int dir) {
        if (liqLvl == null || x < 0 || x >= W || y < 0 || y >= H || z < 0 || z >= D) return;
        int idx = (y * D + z) * W + x;
        if (idx < 0 || idx >= liqLvl.length) return;
        liqLvl[idx] = (byte) (dir & 3);
    }

    public static int[] extractRotations(byte[] blocks) {
        if (blocks == null || liqLvl == null) return null;
        int len = blocks.length < liqLvl.length ? blocks.length : liqLvl.length;
        int count = 0;
        for (int i = 0; i < len; i++) {
            byte b = blocks[i];
            if ((b == 49 || b == 50 || b == 52) && (liqLvl[i] & 3) != 0) count++;
        }
        if (count == 0) return null;
        int[] packed = new int[count];
        int p = 0;
        for (int i = 0; i < len; i++) {
            byte b = blocks[i];
            if (b == 49 || b == 50 || b == 52) {
                int d = liqLvl[i] & 3;
                if (d != 0 && p < count) packed[p++] = (d << 24) | (i & 0x00FFFFFF);
            }
        }
        return packed;
    }

    public static void applyRotations(byte[] blocks, int[] packed) {
        if (blocks == null || liqLvl == null || packed == null) return;
        int len = blocks.length < liqLvl.length ? blocks.length : liqLvl.length;
        for (int i = 0; i < packed.length; i++) {
            int v = packed[i];
            int idx = v & 0x00FFFFFF;
            int d = (v >> 24) & 3;
            if (idx >= 0 && idx < len) {
                byte b = blocks[idx];
                if (b == 49 || b == 50 || b == 52) liqLvl[idx] = (byte) d;
            }
        }
    }

    public static boolean saveBlockRotations(String name, int[] owRot, int[] nRot, int[] eRot) {
        if (name == null) return true;
        int n0 = (owRot != null) ? owRot.length : 0;
        int n1 = (nRot != null) ? nRot.length : 0;
        int n2 = (eRot != null) ? eRot.length : 0;
        int totalEntries = n0 + n1 + n2;
        if (totalEntries == 0) {
            deleteRecordsByTags(hashWorldName(name), TAG_BLOCK_ROT, -1);
            return true;
        }
        // Лимит RMS 2 КБ на Nokia Series 40: храним максимум 450 записей (1808 байт)
        if (totalEntries > 450) {
            int left = 450;
            if (n0 > left) n0 = left;
            left -= n0;
            if (n1 > left) n1 = left;
            left -= n1;
            if (n2 > left) n2 = left;
            totalEntries = n0 + n1 + n2;
        }
        byte[] buf = new byte[8 + totalEntries * 4];
        buf[0] = (byte) 0xFB;
        buf[1] = 1;
        buf[2] = (byte) ((n0 >> 8) & 0xFF);
        buf[3] = (byte) (n0 & 0xFF);
        buf[4] = (byte) ((n1 >> 8) & 0xFF);
        buf[5] = (byte) (n1 & 0xFF);
        buf[6] = (byte) ((n2 >> 8) & 0xFF);
        buf[7] = (byte) (n2 & 0xFF);
        int pos = 8;
        for (int i = 0; i < n0; i++) { writeInt(buf, pos, owRot[i]); pos += 4; }
        for (int i = 0; i < n1; i++) { writeInt(buf, pos, nRot[i]); pos += 4; }
        for (int i = 0; i < n2; i++) { writeInt(buf, pos, eRot[i]); pos += 4; }
        return saveSingleTaggedRecord(TAG_BLOCK_ROT, hashWorldName(name), buf);
    }

    public static void loadBlockRotations(String name, int[][] outByDim) {
        if (name == null || outByDim == null || outByDim.length < 3) return;
        outByDim[0] = null;
        outByDim[1] = null;
        outByDim[2] = null;
        try {
            byte[] buf = loadSingleTaggedRecord(TAG_BLOCK_ROT, hashWorldName(name), 8);
            if (buf == null || buf.length < 8) return;
            if ((buf[0] & 0xFF) != 0xFB || (buf[1] & 0xFF) != 1) return;
            int n0 = ((buf[2] & 0xFF) << 8) | (buf[3] & 0xFF);
            int n1 = ((buf[4] & 0xFF) << 8) | (buf[5] & 0xFF);
            int n2 = ((buf[6] & 0xFF) << 8) | (buf[7] & 0xFF);
            if (8 + (n0 + n1 + n2) * 4 > buf.length) return;
            int pos = 8;
            if (n0 > 0) {
                int[] a = new int[n0];
                for (int i = 0; i < n0; i++) { a[i] = readInt(buf, pos); pos += 4; }
                outByDim[0] = a;
            }
            if (n1 > 0) {
                int[] a = new int[n1];
                for (int i = 0; i < n1; i++) { a[i] = readInt(buf, pos); pos += 4; }
                outByDim[1] = a;
            }
            if (n2 > 0) {
                int[] a = new int[n2];
                for (int i = 0; i < n2; i++) { a[i] = readInt(buf, pos); pos += 4; }
                outByDim[2] = a;
            }
        } catch (Throwable t) {
            outByDim[0] = null;
            outByDim[1] = null;
            outByDim[2] = null;
        }
    }

    // Вызывается при любом изменении блока — ставит в очередь саму клетку и её соседей
    public static void notifyWaterAround(byte[] blocks, int x, int y, int z) {
        if (liqLvl == null || blocks == null) return;
        waterEnqueue(x, y, z);
        waterEnqueue(x + 1, y, z);
        waterEnqueue(x - 1, y, z);
        waterEnqueue(x, y + 1, z);
        waterEnqueue(x, y - 1, z);
        waterEnqueue(x, y, z + 1);
        waterEnqueue(x, y, z - 1);
    }

    private static void waterEnqueue(int x, int y, int z) {
        if (waterInQueue == null || x < 0 || x >= W || y < 0 || y >= H || z < 0 || z >= D) return;
        int idx = (y * D + z) * W + x;
        if (idx < 0 || idx >= waterInQueue.length) return;
        if (waterInQueue[idx]) return;
        int nextTail = waterTail + 1;
        if (nextTail >= waterQueue.length) nextTail = 0;
        if (nextTail == waterHead) return; // Очередь заполнена
        waterInQueue[idx] = true;
        waterQueue[waterTail] = idx;
        waterTail = nextTail;
    }

    private static boolean waterCanReplace(byte b) {
        return b == 0 || (b >= 40 && b <= 44) || b == 46 || b == 47;
    }

    private static byte waterGetBlk(byte[] blocks, int x, int y, int z) {
        if (blocks == null || x < 0 || x >= W || y < 0 || y >= H || z < 0 || z >= D) return 29;
        int idx = (y * D + z) * W + x;
        if (idx < 0 || idx >= blocks.length) return 29;
        return blocks[idx];
    }

    private static void waterSetBlk(byte[] blocks, int x, int y, int z, byte id) {
        if (blocks == null || x < 0 || x >= W || y < 0 || y >= H || z < 0 || z >= D) return;
        int idx = (y * D + z) * W + x;
        if (idx < 0 || idx >= blocks.length) return;
        blocks[idx] = id;
    }

    private static boolean isWaterDownwardFlow(byte[] blocks, int x, int y, int z, byte b) {
        byte below = waterGetBlk(blocks, x, y - 1, z);
        return waterCanReplace(below) || below == b;
    }

    // Ищет расстояние (1..4 шага) до ближайшего обрыва вниз (y - 1) в заданном направлении
    private static int getWaterSlopeDistance(byte[] blocks, int x, int y, int z, byte b, int dir, int dist) {
        int min = 99;
        for (int d = 0; d < 4; d++) {
            // Не разворачиваемся назад в ту сторону, откуда пришли
            if ((dir == 0 && d == 1) || (dir == 1 && d == 0) || (dir == 2 && d == 3) || (dir == 3 && d == 2)) continue;
            int nx = x + WATER_DXS[d], nz = z + WATER_DZS[d];
            byte nb = waterGetBlk(blocks, nx, y, nz);
            if (!waterCanReplace(nb) && nb != b) continue;
            if (isWaterDownwardFlow(blocks, nx, y, nz, b)) return dist;
            if (dist < 4 && min > dist + 1) {
                int sub = getWaterSlopeDistance(blocks, nx, y, nz, b, d, dist + 1);
                if (sub < min) min = sub;
            }
        }
        return min;
    }

    public static void tickWater(byte[] blocks, boolean moveLava) {
        if (liqLvl == null || blocks == null || waterInQueue == null || waterHead == waterTail) return;
        int qLen = waterQueue.length;
        int count = (waterTail - waterHead + qLen) % qLen;
        int w = W;
        int dSize = D;
        int strideY = w * dSize;

        for (int step = 0; step < count; step++) {
            int idx = waterQueue[waterHead];
            waterHead++;
            if (waterHead >= qLen) waterHead = 0;
            if (idx < 0 || idx >= waterInQueue.length) continue;
            waterInQueue[idx] = false;

            int y = idx / strideY;
            int rem = idx - y * strideY;
            int z = rem / w;
            int x = rem - z * w;

            byte b = waterGetBlk(blocks, x, y, z);
            if (b != 18 && b != 32) continue;
            if (b == 32 && !moveLava) {
                waterEnqueue(x, y, z); // Ждём следующего такта лавы
                continue;
            }

            int lvl = getWaterLevel(x, y, z);
            int maxSpread = (b == 18) ? 7 : 4;

            // 1. Проверка реакций при касании воды и лавы
            boolean reacted = false;
            for (int d = 0; d < 4; d++) {
                int nx = x + WATER_DXS[d], nz = z + WATER_DZS[d];
                byte nb = waterGetBlk(blocks, nx, y, nz);
                int nlvl = getWaterLevel(nx, y, nz);
                if (b == 18 && nb == 32) {
                    waterSetBlk(blocks, nx, y, nz, (byte) (nlvl == 0 ? 30 : (lvl == 0 ? 3 : 12)));
                    setWaterLevel(nx, y, nz, 0);
                    notifyWaterAround(blocks, nx, y, nz);
                    waterSolidChanged = true;
                    reacted = true;
                } else if (b == 32 && nb == 18) {
                    waterSetBlk(blocks, x, y, z, (byte) (lvl == 0 ? 30 : (nlvl == 0 ? 3 : 12)));
                    setWaterLevel(x, y, z, 0);
                    notifyWaterAround(blocks, x, y, z);
                    waterSolidChanged = true;
                    reacted = true;
                    break;
                }
            }
            if (reacted && waterGetBlk(blocks, x, y, z) != b) continue;

            if (b == 18 && waterGetBlk(blocks, x, y - 1, z) == 32) {
                int belowLvl = getWaterLevel(x, y - 1, z);
                waterSetBlk(blocks, x, y - 1, z, (byte) (belowLvl == 0 ? 30 : 12));
                setWaterLevel(x, y - 1, z, 0);
                notifyWaterAround(blocks, x, y - 1, z);
                waterSolidChanged = true;
            }

            // 2. Бесконечный источник воды (2+ стоячих соседа на одном уровне Y + опора снизу)
            if (b == 18 && lvl > 0 && !waterCanReplace(waterGetBlk(blocks, x, y - 1, z))) {
                int srcNeighbors = 0;
                for (int d = 0; d < 4; d++) {
                    if (waterGetBlk(blocks, x + WATER_DXS[d], y, z + WATER_DZS[d]) == 18 && getWaterLevel(x + WATER_DXS[d], y, z + WATER_DZS[d]) == 0) {
                        srcNeighbors++;
                    }
                }
                if (srcNeighbors >= 2) {
                    lvl = 0;
                    setWaterLevel(x, y, z, 0);
                    notifyWaterAround(blocks, x, y, z);
                }
            }

            // 3. Проверка подпитки и высыхания для текучей жидкости (lvl > 0)
            if (lvl > 0) {
                boolean fedAbove = (waterGetBlk(blocks, x, y + 1, z) == b);
                int minNeighbor = 99;
                for (int d = 0; d < 4; d++) {
                    if (waterGetBlk(blocks, x + WATER_DXS[d], y, z + WATER_DZS[d]) == b) {
                        int nl = getWaterLevel(x + WATER_DXS[d], y, z + WATER_DZS[d]);
                        if (nl < minNeighbor) minNeighbor = nl;
                    }
                }
                int expectedLvl = fedAbove ? 1 : (minNeighbor + 1);
                if (expectedLvl > maxSpread) {
                    waterSetBlk(blocks, x, y, z, (byte) 0);
                    setWaterLevel(x, y, z, 0);
                    notifyWaterAround(blocks, x, y, z);
                    continue;
                } else if (expectedLvl != lvl) {
                    lvl = expectedLvl;
                    setWaterLevel(x, y, z, lvl);
                    notifyWaterAround(blocks, x, y, z);
                }
            }

            // 4. Падение вниз или стремление к ближайшему спуску вниз (y - 1)
            byte below = waterGetBlk(blocks, x, y - 1, z);
            if (waterCanReplace(below)) {
                waterSetBlk(blocks, x, y - 1, z, b);
                setWaterLevel(x, y - 1, z, 1);
                notifyWaterAround(blocks, x, y - 1, z);
            } else if (below == b) {
                if (getWaterLevel(x, y - 1, z) > 1) {
                    setWaterLevel(x, y - 1, z, 1);
                    notifyWaterAround(blocks, x, y - 1, z);
                }
            } else if (lvl < maxSpread) {
                int minSlope = 99;
                for (int d = 0; d < 4; d++) {
                    int nx = x + WATER_DXS[d], nz = z + WATER_DZS[d];
                    byte nb = waterGetBlk(blocks, nx, y, nz);
                    if (!waterCanReplace(nb) && nb != b) {
                        waterSlopeBuf[d] = 99;
                    } else if (isWaterDownwardFlow(blocks, nx, y, nz, b)) {
                        waterSlopeBuf[d] = 0;
                    } else {
                        waterSlopeBuf[d] = getWaterSlopeDistance(blocks, nx, y, nz, b, d, 1);
                    }
                    if (waterSlopeBuf[d] < minSlope) minSlope = waterSlopeBuf[d];
                }

                for (int d = 0; d < 4; d++) {
                    if (minSlope < 99 && waterSlopeBuf[d] > minSlope) continue; // Течём только к ближайшему спуску!
                    int nx = x + WATER_DXS[d], nz = z + WATER_DZS[d];
                    if (waterCanReplace(waterGetBlk(blocks, nx, y, nz))) {
                        waterSetBlk(blocks, nx, y, nz, b);
                        setWaterLevel(nx, y, nz, lvl + 1);
                        notifyWaterAround(blocks, nx, y, nz);
                    }
                }
            }
        }
    }
}