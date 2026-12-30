import javax.microedition.rms.RecordEnumeration;
import javax.microedition.rms.RecordStore;
import javax.microedition.rms.RecordStoreFullException;
import java.util.Vector;
import java.util.Random;
import java.util.Hashtable;

public class WorldGen {
    public static final String FLAT_PATTERN = "bedrock:1,stone:10,dirt:3,grass:1";
    public static final float TWO_PI = 6.2832f;

    public static int W = 16;
    public static final int H = 56;
    public static int D = 16;

    public static int netherFortressChestX = -1, netherFortressChestY = -1, netherFortressChestZ = -1;
    private static int endPortalRx0 = -1, endPortalRz0 = -1, endPortalRx1 = -1, endPortalRz1 = -1;
    public static int dungeonSpawnerX = -1, dungeonSpawnerY = -1, dungeonSpawnerZ = -1;
    public static int dungeonChest1X = -1, dungeonChest1Y = -1, dungeonChest1Z = -1;
    public static int dungeonChest2X = -1, dungeonChest2Y = -1, dungeonChest2Z = -1;

    public static final int END_DEFAULT_MIN_SIZE = 40;
    public static final int END_SURFACE_Y = 20;
    public static final int END_TOWER_COUNT = 8;
    public static final int END_TOWER_HALF_W = 1;

    public static int endIslandCenterX = 0, endIslandCenterZ = 0;
    public static int endSpawnX = 0, endSpawnY = END_SURFACE_Y + 1, endSpawnZ = 0;
    public static int endReturnPortalX = 0, endReturnPortalY = END_SURFACE_Y, endReturnPortalZ = 0;

    public static int[] endTowerX = new int[END_TOWER_COUNT];
    public static int[] endTowerY = new int[END_TOWER_COUNT];
    public static int[] endTowerZ = new int[END_TOWER_COUNT];
    public static int endTowerCount = 0;
    public static int endLastLoadedSize = END_DEFAULT_MIN_SIZE;

    private static final byte[] END_BASE_H = {4, 5, 6, 7, 8, 5, 6, 7};
    private static final byte[] WATER_DXS = {1, -1, 0, 0};
    private static final byte[] WATER_DZS = {0, 0, 1, -1};

    public static boolean inBounds(int x, int y, int z) {
        return x >= 0 && x < W && y >= 0 && y < H && z >= 0 && z < D;
    }

    public static boolean inBounds(int x, int y, int z, int w, int h, int d) {
        return x >= 0 && x < w && y >= 0 && y < h && z >= 0 && z < d;
    }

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
        } else if (templateType == 1 || pattern == null || pattern.trim().length() == 0) {
            fillPattern(blocks, FLAT_PATTERN);
        } else {
            fillPattern(blocks, pattern);
        }
        return blocks;
    }

    private static void generateHillsAndRivers(byte[] blocks) {
        Random rnd = new Random(System.currentTimeMillis());
        float p1 = rnd.nextFloat() * TWO_PI;
        float p2 = rnd.nextFloat() * TWO_PI;
        int[][] heightMap = new int[D][W];
        boolean[][] isDesert = new boolean[D][W];
        int waterLevel = 15;

        float desertAng = rnd.nextFloat() * TWO_PI;
        float desertCx = W * 0.5f + (float) Math.cos(desertAng) * (W * 0.34f);
        float desertCz = D * 0.5f + (float) Math.sin(desertAng) * (D * 0.34f);
        float desertRad = Math.min(W, D) * 0.42f;
        float noiseAmp = Math.min(3.0f, Math.max(0.8f, Math.min(W, D) * 0.055f));

        for (int z = 0; z < D; z++) {
            for (int x = 0; x < W; x++) {
                float ddx = x - desertCx, ddz = z - desertCz;
                float dDist = (float) Math.sqrt(ddx * ddx + ddz * ddz);
                float dNoise = (float) (Math.sin(x * 0.24 + p1) * 0.6 + Math.cos(z * 0.24 + p2) * 0.6) * noiseAmp;
                float dMargin = (desertRad + dNoise) - dDist;
                boolean desert = (dMargin >= 0f);
                isDesert[z][x] = desert;

                double hillNoise = 18.0 + Math.sin(x * 0.16 + p1) * 2.5 + Math.cos(z * 0.16 + p2) * 2.5 + Math.sin((x - z) * 0.10) * 1.2;
                double duneNoise = 17.5 + Math.sin(x * 0.14 + p1) * 1.6 + Math.cos(z * 0.14 + p2) * 1.6;
                float blend = (dMargin <= -2.0f) ? 0f : ((dMargin >= 2.0f) ? 1f : ((dMargin + 2.0f) * 0.25f));
                int topY = (int) (hillNoise * (1f - blend) + duneNoise * blend);
                if (topY < waterLevel + 1) topY = waterLevel + 1;
                if (topY > 26) topY = 26;
                heightMap[z][x] = topY;

                int stoneEnd = desert ? (topY - 4) : (topY - 2);
                for (int y = 1; y < stoneEnd; y++) setBlk(blocks, x, y, z, (byte) 3);
                if (desert) {
                    if (topY - 4 >= 1) setBlk(blocks, x, topY - 4, z, (byte) 27);
                    if (topY - 3 >= 1) setBlk(blocks, x, topY - 3, z, (byte) 27);
                    setBlk(blocks, x, topY - 2, z, (byte) 14);
                    setBlk(blocks, x, topY - 1, z, (byte) 14);
                    setBlk(blocks, x, topY, z, (byte) 14);
                } else {
                    setBlk(blocks, x, topY - 2, z, (byte) 2);
                    setBlk(blocks, x, topY - 1, z, (byte) 2);
                    setBlk(blocks, x, topY, z, (byte) 1);
                }
                setBlk(blocks, x, 0, z, (byte) 29);
            }
        }

        boolean horizontal = (rnd.nextInt(2) == 0);
        float rx = horizontal ? 1.5f : (W * 0.35f + rnd.nextFloat() * (W * 0.3f));
        float rz = horizontal ? (D * 0.35f + rnd.nextFloat() * (D * 0.3f)) : 1.5f;
        float baseYaw = horizontal ? 1.5708f : 0f;
        float yaw = baseYaw;
        float widthPhase = rnd.nextFloat() * TWO_PI;
        int steps = (int) ((horizontal ? W : D) * 1.6f);

        for (int s = 0; s < steps; s++) {
            yaw += (rnd.nextFloat() - 0.5f) * 0.30f;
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
                        for (int wy = waterLevel - depth + 1; wy <= waterLevel; wy++) setBlk(blocks, bx, wy, bz, (byte) 18);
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

        int area = W * D;
        spawnOres(blocks, rnd, (byte) 11, (byte) 3, 2, 16, area / 22, 5);
        spawnOres(blocks, rnd, (byte) 10, (byte) 3, 2, 14, area / 34, 4);
        spawnOres(blocks, rnd, (byte) 9,  (byte) 3, 1, 7,  area / 80, 3);
        spawnOres(blocks, rnd, (byte) 21, (byte) 3, 1, 14, area / 45, 4);
        spawnOres(blocks, rnd, (byte) 32, (byte) 3, 1, 3,  area / 95, 3);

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

        int cactusCount = 0;
        int cactusAttempts = Math.max(6, area / 36);
        for (int c = 0; c < cactusAttempts; c++) {
            int cx = 1 + rnd.nextInt(Math.max(1, W - 2));
            int cz = 1 + rnd.nextInt(Math.max(1, D - 2));
            if (Math.abs(cx - mid) <= 1 && Math.abs(cz - mid) <= 1) continue;
            if (isDesert[cz][cx] && tryPlaceCactus(blocks, heightMap, rnd, cx, cz)) cactusCount++;
        }
        if (cactusCount < 2) ensureMinimumCacti(blocks, heightMap, isDesert, rnd, mid, cactusCount, 2);

        int oakCount = 0;
        int treeCount = Math.max(3, area / 70);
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
        if (oakCount < 2) ensureMinimumOaks(blocks, heightMap, rnd, mid, waterLevel, oakCount, 2);
    }

    private static boolean canPlaceCactusAt(byte[] blocks, int x, int gy, int z) {
        if (x < 1 || x >= W - 1 || z < 1 || z >= D - 1) return false;
        if (getBlk(blocks, x, gy, z) != 14 || getBlk(blocks, x, gy + 1, z) != 0 || getBlk(blocks, x, gy + 2, z) != 0) return false;
        return getBlk(blocks, x + 1, gy + 1, z) != 48 && getBlk(blocks, x - 1, gy + 1, z) != 48 &&
               getBlk(blocks, x, gy + 1, z + 1) != 48 && getBlk(blocks, x, gy + 1, z - 1) != 48;
    }

    private static boolean tryPlaceCactus(byte[] blocks, int[][] heightMap, Random rnd, int cx, int cz) {
        int gy = heightMap[cz][cx];
        if (!canPlaceCactusAt(blocks, cx, gy, cz)) return false;
        int ch = 1 + rnd.nextInt(3);
        for (int i = 1; i <= ch; i++) {
            int cy = gy + i;
            if (cy >= H - 1 || getBlk(blocks, cx, cy, cz) != 0) break;
            setBlk(blocks, cx, cy, cz, (byte) 48);
        }
        return true;
    }

    private static void ensureMinimumCacti(byte[] blocks, int[][] heightMap, boolean[][] isDesert,
                                           Random rnd, int mid, int cactusCount, int minCacti) {
        int startX = rnd.nextInt(Math.max(1, W)), startZ = rnd.nextInt(Math.max(1, D));
        for (int oz = 0; oz < D && cactusCount < minCacti; oz++) {
            int cz = (startZ + oz) % D;
            if (cz < 1 || cz >= D - 1) continue;
            for (int ox = 0; ox < W && cactusCount < minCacti; ox++) {
                int cx = (startX + ox) % W;
                if (cx < 1 || cx >= W - 1 || !isDesert[cz][cx]) continue;
                if (Math.abs(cx - mid) <= 1 && Math.abs(cz - mid) <= 1) continue;
                if (tryPlaceCactus(blocks, heightMap, rnd, cx, cz)) cactusCount++;
            }
        }
    }

    private static void placeTree(byte[] blocks, Random rnd, int tx, int groundY, int tz, boolean isBirch) {
        byte logId = isBirch ? (byte) 6 : (byte) 4;
        byte leafId = isBirch ? (byte) 7 : (byte) 5;
        int baseY = groundY + 1, trunkH = 4 + rnd.nextInt(2);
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
        for (int y = baseY; y < baseY + trunkH && y < H; y++) setBlk(blocks, tx, y, tz, logId);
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

    private static void ensureMinimumOaks(byte[] blocks, int[][] heightMap, Random rnd,
                                          int mid, int waterLevel, int oakCount, int minOaks) {
        int startX = rnd.nextInt(Math.max(1, W)), startZ = rnd.nextInt(Math.max(1, D));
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
                    if ((above != 0 && above != 46) || hasLogNearby(blocks, tx, groundY + 1, tz, logGap)) continue;
                    placeTree(blocks, rnd, tx, groundY, tz, false);
                    oakCount++;
                }
            }
        }
        for (int i = 0; i < 4 && oakCount < minOaks; i++) {
            int tx = (i == 0 || i == 2) ? 1 : (W - 2);
            int tz = (i == 0 || i == 3) ? 1 : (D - 2);
            if (tx < 0 || tx >= W || tz < 0 || tz >= D || (tx == mid && tz == mid)) continue;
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
    }

    private static void buildCobbleBox(byte[] blocks, int x0, int z0, int x1, int z1, int floorY, int ceilY, boolean stoneUnder) {
        for (int z = z0; z <= z1; z++) {
            for (int x = x0; x <= x1; x++) {
                boolean isWall = (x == x0 || x == x1 || z == z0 || z == z1);
                if (stoneUnder) setBlk(blocks, x, floorY - 1, z, (byte) 3);
                setBlk(blocks, x, floorY, z, (byte) 12);
                setBlk(blocks, x, ceilY, z, (byte) 12);
                for (int y = floorY + 1; y < ceilY; y++) setBlk(blocks, x, y, z, isWall ? (byte) 12 : (byte) 0);
            }
        }
    }

    private static int placePortalFrame(byte[] blocks, Random rnd, int x, int y, int z, int eyesPlaced) {
        boolean hasEye = (eyesPlaced < 2 && rnd.nextInt(10) == 0);
        setBlk(blocks, x, y, z, hasEye ? (byte) 68 : (byte) 67);
        return hasEye ? eyesPlaced + 1 : eyesPlaced;
    }

    private static void buildEndPortalRoom(byte[] blocks, Random rnd) {
        if (W < 8 || D < 8) return;
        boolean spacious = (W >= 14 && D >= 14);
        int outer = spacious ? 9 : 7, pad = spacious ? 2 : 1;
        int minX = (W > outer + 2) ? 1 : 0, minZ = (D > outer + 2) ? 1 : 0;
        int rx0 = minX + rnd.nextInt(Math.max(1, W - outer - minX * 2 + 1));
        int rz0 = minZ + rnd.nextInt(Math.max(1, D - outer - minZ * 2 + 1));
        int rx1 = rx0 + outer - 1, rz1 = rz0 + outer - 1;
        endPortalRx0 = rx0; endPortalRz0 = rz0; endPortalRx1 = rx1; endPortalRz1 = rz1;

        int floorY = 3, frameY = 4, ceilY = 8;
        int px0 = rx0 + pad, pz0 = rz0 + pad;
        buildCobbleBox(blocks, rx0, rz0, rx1, rz1, floorY, ceilY, true);

        for (int dz = 1; dz <= 3; dz++)
            for (int dx = 1; dx <= 3; dx++)
                setBlk(blocks, px0 + dx, floorY, pz0 + dz, (byte) 32);

        int eyesPlaced = 0;
        for (int i = 1; i <= 3; i++) {
            eyesPlaced = placePortalFrame(blocks, rnd, px0 + i, frameY, pz0, eyesPlaced);
            eyesPlaced = placePortalFrame(blocks, rnd, px0 + i, frameY, pz0 + 4, eyesPlaced);
            eyesPlaced = placePortalFrame(blocks, rnd, px0, frameY, pz0 + i, eyesPlaced);
            eyesPlaced = placePortalFrame(blocks, rnd, px0 + 4, frameY, pz0 + i, eyesPlaced);
        }

        int tx0 = spacious ? (rx0 + 1) : px0, tx1 = spacious ? (rx1 - 1) : (px0 + 4);
        int tz0 = spacious ? (rz0 + 1) : pz0, tz1 = spacious ? (rz1 - 1) : (pz0 + 4);
        setBlk(blocks, tx0, frameY, tz0, (byte) 47);
        setBlk(blocks, tx1, frameY, tz0, (byte) 47);
        setBlk(blocks, tx0, frameY, tz1, (byte) 47);
        setBlk(blocks, tx1, frameY, tz1, (byte) 47);
    }

    private static void buildMobSpawnerRoom(byte[] blocks, int[][] heightMap, Random rnd) {
        if (W < 7 || D < 7) return;
        int outerSize = 7;
        int minX = (W >= 9) ? 1 : 0, minZ = (D >= 9) ? 1 : 0;
        int maxSpanX = Math.max(1, W - outerSize - minX * 2 + 1);
        int maxSpanZ = Math.max(1, D - outerSize - minZ * 2 + 1);
        int dx0 = -1, dz0 = -1, floorY = 9;

        for (int attempt = 0; attempt < 60; attempt++) {
            int cx0 = minX + rnd.nextInt(maxSpanX), cz0 = minZ + rnd.nextInt(maxSpanZ);
            int cx1 = cx0 + outerSize - 1, cz1 = cz0 + outerSize - 1;
            if (endPortalRx0 != -1 && cx0 <= endPortalRx1 + 1 && cx1 >= endPortalRx0 - 1 &&
                cz0 <= endPortalRz1 + 1 && cz1 >= endPortalRz0 - 1) continue;
            int minTop = H;
            boolean hasWater = false;
            for (int z = cz0; z <= cz1 && !hasWater; z++) {
                for (int x = cx0; x <= cx1 && !hasWater; x++) {
                    if (heightMap[z][x] < minTop) minTop = heightMap[z][x];
                    for (int y = 12; y <= 16; y++) {
                        if (getBlk(blocks, x, y, z) == 18) { hasWater = true; break; }
                    }
                }
            }
            if (hasWater || minTop < 16) continue;
            dx0 = cx0; dz0 = cz0;
            floorY = (minTop >= 18) ? (9 + rnd.nextInt(2)) : 9;
            break;
        }
        if (dx0 == -1) {
            for (int attempt = 0; attempt < 40; attempt++) {
                int cx0 = minX + rnd.nextInt(maxSpanX), cz0 = minZ + rnd.nextInt(maxSpanZ);
                int minTop = H;
                for (int z = cz0; z < cz0 + outerSize; z++)
                    for (int x = cx0; x < cx0 + outerSize; x++)
                        if (heightMap[z][x] < minTop) minTop = heightMap[z][x];
                if (minTop >= 15) { dx0 = cx0; dz0 = cz0; floorY = 9; break; }
            }
        }
        if (dx0 == -1) { dx0 = minX; dz0 = minZ; floorY = 9; }

        buildCobbleBox(blocks, dx0, dz0, dx0 + outerSize - 1, dz0 + outerSize - 1, floorY, floorY + 4, false);

        dungeonSpawnerX = dx0 + 3; dungeonSpawnerY = floorY + 1; dungeonSpawnerZ = dz0 + 3;
        dungeonChest1X = dx0 + 1; dungeonChest1Y = floorY + 1; dungeonChest1Z = dz0 + 3;
        dungeonChest2X = dx0 + 3; dungeonChest2Y = floorY + 1; dungeonChest2Z = dz0 + 1;
        setBlk(blocks, dungeonSpawnerX, dungeonSpawnerY, dungeonSpawnerZ, (byte) 64);
        setBlk(blocks, dungeonChest1X, dungeonChest1Y, dungeonChest1Z, (byte) 73);
        setBlk(blocks, dungeonChest2X, dungeonChest2Y, dungeonChest2Z, (byte) 19);
    }

    private static void carveCaves(byte[] blocks, int[][] heightMap, Random rnd) {
        int caveCount = Math.max(1, (W * D) / 450);
        for (int c = 0; c < caveCount; c++) {
            boolean surfaceEntrance = (c % 3 == 0);
            int startX = 2 + rnd.nextInt(Math.max(1, W - 4));
            int startZ = 2 + rnd.nextInt(Math.max(1, D - 4));
            float cx = startX + 0.5f, cz = startZ + 0.5f;
            float cy = surfaceEntrance ? (heightMap[startZ][startX] + 0.5f) : (4 + rnd.nextInt(7));
            float yaw = rnd.nextFloat() * TWO_PI;
            float pitch = surfaceEntrance ? -0.55f : ((rnd.nextFloat() - 0.5f) * 0.4f);
            int steps = 18 + rnd.nextInt(14);

            for (int s = 0; s < steps; s++) {
                yaw += (rnd.nextFloat() - 0.5f) * 0.65f;
                pitch = (surfaceEntrance && s < 10) ? -0.50f : Math.max(-0.35f, Math.min(0.35f, pitch + (rnd.nextFloat() - 0.5f) * 0.3f));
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
                            if (cur == 3 || cur == 2 || cur == 1 || cur == 9 || cur == 10 || cur == 11 || cur == 14 || cur == 21 || cur == 27) {
                                boolean nearWater = false;
                                for (int wy = 0; wy <= 3 && !nearWater; wy++) {
                                    if (getBlk(blocks, bx, by + wy, bz) == 18 ||
                                        getBlk(blocks, bx + 1, by + wy, bz) == 18 ||
                                        getBlk(blocks, bx - 1, by + wy, bz) == 18 ||
                                        getBlk(blocks, bx, by + wy, bz + 1) == 18 ||
                                        getBlk(blocks, bx, by + wy, bz - 1) == 18) nearWater = true;
                                }
                                if (!nearWater) setBlk(blocks, bx, by, bz, (byte) 0);
                            }
                        }
                    }
                }
            }
        }
        for (int y = 1; y < 22; y++) {
            for (int z = 1; z < D - 1; z++) {
                for (int x = 1; x < W - 1; x++) {
                    byte b = getBlk(blocks, x, y, z);
                    if ((b == 9 || b == 10 || b == 11) &&
                        (getBlk(blocks, x + 1, y, z) == 0 || getBlk(blocks, x - 1, y, z) == 0 ||
                         getBlk(blocks, x, y + 1, z) == 0 || getBlk(blocks, x, y - 1, z) == 0 ||
                         getBlk(blocks, x, y, z + 1) == 0 || getBlk(blocks, x, y, z - 1) == 0) &&
                        rnd.nextInt(2) == 0) {
                        setBlk(blocks, x, y, z, (byte) 3);
                    }
                }
            }
        }
    }

    private static void spawnOres(byte[] blocks, Random rnd, byte oreId, byte targetId, int minY, int maxY, int veins, int veinSize) {
        for (int v = 0; v < veins; v++) {
            int vx = rnd.nextInt(W);
            int vy = minY + rnd.nextInt(Math.max(1, maxY - minY + 1));
            int vz = rnd.nextInt(D);
            for (int s = 0; s < veinSize; s++) {
                if (getBlk(blocks, vx, vy, vz) == targetId) setBlk(blocks, vx, vy, vz, oreId);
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
                        int off = currentY * D * W;
                        for (int i = 0; i < D * W; i++) blocks[off + i] = id;
                    }
                }
            }
        }
    }

    private static byte getBlk(byte[] blocks, int x, int y, int z) {
        return inBounds(x, y, z) ? blocks[(y * D + z) * W + x] : 0;
    }

    private static void setBlk(byte[] blocks, int x, int y, int z, byte id) {
        if (inBounds(x, y, z)) blocks[(y * D + z) * W + x] = id;
    }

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
        for (int i = 0; i < s.length(); i++) if (s.charAt(i) == sep) count++;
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

    public static int lookupId(String table, String name, int def) {
        if (name == null) return def;
        int len = table.length(), nLen = name.length(), start = 0;
        while (start < len) {
            int eq = table.indexOf('=', start);
            if (eq == -1) break;
            int end = table.indexOf(';', eq + 1);
            if (end == -1) end = len;
            int ns = start;
            char first = table.charAt(ns);
            if (first == '!' || first == '*') ns++;
            if (end > eq + 1 && eq - ns == nLen && table.substring(ns, eq).equals(name)) {
                return Integer.parseInt(table.substring(eq + 1, end));
            }
            start = end + 1;
        }
        return def;
    }

    public static int getItemIdByName(String name) {
        return lookupId(ITEM_TABLE, name, 0);
    }

    private static final String MAIN_STORE = "mc_data";
    private static final int TAG_WORLD_HEADER   = 0x10;
    private static final int TAG_WORLD_CHUNK    = 0x11;
    private static final int TAG_PLAYER_DATA    = 0x12;
    private static final int TAG_NETHER_CHUNK   = 0x13;
    private static final int TAG_FORTRESS_CHEST = 0x14;
    private static final int TAG_END_CHUNK      = 0x15;
    private static final int TAG_BLOCK_ROT      = 0x16;
    private static final int TAG_DUNGEON_CHESTS = 0x17;
    private static final int RMS_TAG_PREFIX = 5;
    private static final int RMS_CHUNK_HEADER = 11;
    private static final int RMS_CHUNK_MAX = 2048;
    private static final int RMS_CHUNK_PAYLOAD = RMS_CHUNK_MAX - RMS_CHUNK_HEADER;
    private static final int WORLD_NAME_MAX_UTF8 = 255;

    public static int lastLoadedChunkSize = 16;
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

    private static void writeU16(byte[] buf, int off, int val) {
        buf[off] = (byte) ((val >> 8) & 0xFF);
        buf[off + 1] = (byte) (val & 0xFF);
    }

    private static int readU16(byte[] buf, int off) {
        return ((buf[off] & 0xFF) << 8) | (buf[off + 1] & 0xFF);
    }

    private static void writeInt(byte[] buf, int off, int val) {
        buf[off]     = (byte) ((val >> 24) & 0xFF);
        buf[off + 1] = (byte) ((val >> 16) & 0xFF);
        buf[off + 2] = (byte) ((val >> 8) & 0xFF);
        buf[off + 3] = (byte) (val & 0xFF);
    }

    private static int readInt(byte[] buf, int off) {
        return ((buf[off] & 0xFF) << 24) | ((buf[off + 1] & 0xFF) << 16) |
               ((buf[off + 2] & 0xFF) << 8) | (buf[off + 3] & 0xFF);
    }

    private static int[] readIntArray(byte[] buf, int pos, int n) {
        if (n <= 0) return null;
        int[] a = new int[n];
        for (int i = 0; i < n; i++) { a[i] = readInt(buf, pos); pos += 4; }
        return a;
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
        String res = "";
        int p = off, end = off + len;
        while (p < end) {
            int b0 = data[p++] & 0xFF, ch;
            if ((b0 & 0x80) == 0) ch = b0;
            else if ((b0 & 0xE0) == 0xC0 && p < end) ch = ((b0 & 0x1F) << 6) | (data[p++] & 0x3F);
            else if ((b0 & 0xF0) == 0xE0 && p + 1 < end) ch = ((b0 & 0x0F) << 12) | ((data[p++] & 0x3F) << 6) | (data[p++] & 0x3F);
            else ch = '?';
            res += String.valueOf((char) ch);
        }
        return res;
    }

    private static void safeClose(RecordStore rs) {
        if (rs != null) try { rs.closeRecordStore(); } catch (Throwable t) {}
    }

    private static void safeDestroy(RecordEnumeration re) {
        if (re != null) try { re.destroy(); } catch (Throwable t) {}
    }

    private static void sortIds(int[] ids, int n) {
        for (int i = 1; i < n; i++) {
            int v = ids[i], j = i - 1;
            while (j >= 0 && ids[j] > v) { ids[j + 1] = ids[j]; j--; }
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

    private static int[] growInts(int[] arr, int n, int cap) {
        int[] out = new int[cap];
        System.arraycopy(arr, 0, out, 0, n);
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
                if (rec != null && rec.length >= RMS_TAG_PREFIX &&
                    (rec[0] & 0xFF) == tag && readInt(rec, 1) == worldHash) {
                    ids = appendInt(ids, n++, id);
                }
            }
            sortIds(ids, n);
            return (n == 0) ? new int[0] : (n == ids.length ? ids : growInts(ids, n, n));
        } catch (Throwable t) {
            return new int[0];
        } finally {
            safeDestroy(re);
        }
    }

    private static void writeChunkHeader(byte[] buf, int tag, int worldHash, int chunkIdx, int totalChunks, int size) {
        buf[0] = (byte) (tag & 0xFF);
        writeInt(buf, 1, worldHash);
        writeU16(buf, 5, chunkIdx);
        writeU16(buf, 7, totalChunks);
        writeU16(buf, 9, size);
    }

    public static String formatRmsError(Throwable t, int neededBytes, RecordStore rs) {
        int avail = -1;
        if (rs != null) try { avail = rs.getSizeAvailable(); } catch (Throwable ig) {}
        String raw = (t != null) ? t.toString() : null;
        if ((t instanceof RecordStoreFullException) ||
            (raw != null && (raw.indexOf("RecordStoreFullException") >= 0 || raw.indexOf("Full") >= 0))) {
            String msg = "RMS Full: " + neededBytes + "B";
            return (avail >= 0) ? (msg + MenuUI.tr(" (св.", " (free ") + avail + "B)") : msg;
        }
        String shortName = (raw != null && raw.length() > 0) ? raw : "Error";
        int col = shortName.indexOf(':'), cut = 0, p = 0;
        while ((p = shortName.indexOf('.', p)) >= 0) {
            if (col >= 0 && p >= col) break;
            cut = p + 1; p++;
        }
        if (cut > 0 && cut < shortName.length()) shortName = shortName.substring(cut);
        return MenuUI.tr("RMS: ", "RMS Err: ") + shortName + " (" + neededBytes + "B)";
    }

    private static int countPackedBytes(byte[] blocks) {
        int total = 0, idx = 0, len = blocks.length;
        while (idx < len) {
            byte val = blocks[idx];
            int run = 1;
            while (idx + run < len && blocks[idx + run] == val && run < 255) run++;
            total += ((val & 0xFF) <= 126) ? (run == 1 ? 1 : 2) : 3;
            idx += run;
        }
        return total;
    }

    private static byte[] unpackRleBits(byte[] packed, int expectedLen) {
        byte[] blocks = new byte[expectedLen];
        int p = 0, pos = 0, plen = packed.length;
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
                for (int i = 0; i < ids.length - 1; i++) rs.deleteRecord(ids[i]);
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
                if (rec != null && rec.length >= minRecLen &&
                    (rec[0] & 0xFF) == tag && readInt(rec, 1) == worldHash && id > bestId) {
                    int plen = rec.length - RMS_TAG_PREFIX;
                    bestPayload = new byte[plen];
                    System.arraycopy(rec, RMS_TAG_PREFIX, bestPayload, 0, plen);
                    bestId = id;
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
                    toDelete = appendInt(toDelete, n++, id);
                }
            }
            safeDestroy(re); re = null;
            for (int i = 0; i < n; i++) rs.deleteRecord(toDelete[i]);
        } catch (Throwable t) {
        } finally {
            safeDestroy(re);
            safeClose(rs);
        }
    }

    private static boolean saveChunkedBlocks(int chunkTag, String worldName, byte[] blocks, int size, boolean writeHeader) {
        if (worldName == null || blocks == null || blocks.length == 0) return false;
        if (size < 8 || size > 256 || size * H * size != blocks.length) size = inferBlockSize(blocks);
        int worldHash = hashWorldName(worldName);
        RecordStore rs = null;
        RecordEnumeration re = null;
        int totalBytes = 0, totalChunks = 0;
        try {
            totalBytes = countPackedBytes(blocks);
            totalChunks = (totalBytes + RMS_CHUNK_PAYLOAD - 1) / RMS_CHUNK_PAYLOAD;
            if (totalChunks < 1) totalChunks = 1;

            rs = RecordStore.openRecordStore(MAIN_STORE, true);
            int[] chunkIds = new int[totalChunks], headerIds = new int[2];
            int chunkIdCount = 0, headerIdCount = 0;

            re = rs.enumerateRecords(null, null, false);
            while (re.hasNextElement()) {
                int id = re.nextRecordId();
                if (rs.getRecordSize(id) < RMS_TAG_PREFIX) continue;
                byte[] rec = rs.getRecord(id);
                if (rec == null || rec.length < RMS_TAG_PREFIX || readInt(rec, 1) != worldHash) continue;
                int t = rec[0] & 0xFF;
                if (t == chunkTag) chunkIds = appendInt(chunkIds, chunkIdCount++, id);
                else if (writeHeader && t == TAG_WORLD_HEADER) headerIds = appendInt(headerIds, headerIdCount++, id);
            }
            safeDestroy(re); re = null;
            sortIds(chunkIds, chunkIdCount);
            if (writeHeader) sortIds(headerIds, headerIdCount);

            byte[] buf = new byte[RMS_CHUNK_MAX], enc = new byte[3];
            int pos = RMS_CHUNK_HEADER, chunkIdx = 0, idx = 0, len = blocks.length;
            while (idx < len) {
                byte val = blocks[idx];
                int run = 1;
                while (idx + run < len && blocks[idx + run] == val && run < 255) run++;
                int u = val & 0xFF, encLen;
                if (u <= 126) {
                    if (run == 1) { enc[0] = (byte) u; encLen = 1; }
                    else { enc[0] = (byte) (0x80 | u); enc[1] = (byte) (run & 0xFF); encLen = 2; }
                } else {
                    enc[0] = (byte) 0xFF; enc[1] = (byte) (run & 0xFF); enc[2] = val; encLen = 3;
                }
                for (int e = 0; e < encLen; e++) {
                    if (pos >= RMS_CHUNK_MAX) {
                        writeChunkHeader(buf, chunkTag, worldHash, chunkIdx, totalChunks, size);
                        if (chunkIdx < chunkIdCount) rs.setRecord(chunkIds[chunkIdx], buf, 0, pos);
                        else rs.addRecord(buf, 0, pos);
                        chunkIdx++;
                        pos = RMS_CHUNK_HEADER;
                    }
                    buf[pos++] = enc[e];
                }
                idx += run;
            }
            if (pos > RMS_CHUNK_HEADER || chunkIdx == 0) {
                writeChunkHeader(buf, chunkTag, worldHash, chunkIdx, totalChunks, size);
                if (chunkIdx < chunkIdCount) rs.setRecord(chunkIds[chunkIdx], buf, 0, pos);
                else rs.addRecord(buf, 0, pos);
                chunkIdx++;
            }
            for (int i = chunkIdx; i < chunkIdCount; i++) rs.deleteRecord(chunkIds[i]);

            if (writeHeader) {
                byte[] nameUtf8 = encodeUtf8(worldName, WORLD_NAME_MAX_UTF8);
                byte[] hdr = new byte[8 + nameUtf8.length];
                hdr[0] = (byte) TAG_WORLD_HEADER;
                writeInt(hdr, 1, worldHash);
                writeU16(hdr, 5, size);
                hdr[7] = (byte) (nameUtf8.length & 0xFF);
                if (nameUtf8.length > 0) System.arraycopy(nameUtf8, 0, hdr, 8, nameUtf8.length);
                if (headerIdCount > 0) {
                    rs.setRecord(headerIds[headerIdCount - 1], hdr, 0, hdr.length);
                    for (int i = 0; i < headerIdCount - 1; i++) rs.deleteRecord(headerIds[i]);
                } else {
                    rs.addRecord(hdr, 0, hdr.length);
                }
            }
            return true;
        } catch (Throwable t) {
            int reportedBytes = blocks.length;
            if (totalBytes > 0) {
                int chunks = totalChunks > 0 ? totalChunks : Math.max(1, (totalBytes + RMS_CHUNK_PAYLOAD - 1) / RMS_CHUNK_PAYLOAD);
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
            int[] recIds = new int[16], recIdx = new int[16], recTc = new int[16], recSz = new int[16];
            int n = 0;
            re = rs.enumerateRecords(null, null, false);
            while (re.hasNextElement()) {
                int id = re.nextRecordId();
                if (rs.getRecordSize(id) < RMS_CHUNK_HEADER) continue;
                byte[] rec = rs.getRecord(id);
                if (rec == null || rec.length < RMS_CHUNK_HEADER ||
                    (rec[0] & 0xFF) != chunkTag || readInt(rec, 1) != worldHash) continue;
                int cIdx = readU16(rec, 5), tc = readU16(rec, 7), sz = readU16(rec, 9);
                if (tc < 1 || tc > 4096 || sz < 8 || sz > 256 || cIdx < 0 || cIdx >= tc) continue;
                if (n >= recIds.length) {
                    int cap = recIds.length * 2;
                    recIds = growInts(recIds, n, cap); recIdx = growInts(recIdx, n, cap);
                    recTc = growInts(recTc, n, cap); recSz = growInts(recSz, n, cap);
                }
                recIds[n] = id; recIdx[n] = cIdx; recTc[n] = tc; recSz[n] = sz;
                n++;
            }
            safeDestroy(re); re = null;
            if (n == 0) return null;

            for (int i = 1; i < n; i++) {
                int vId = recIds[i], vIdx = recIdx[i], vTc = recTc[i], vSz = recSz[i], j = i - 1;
                while (j >= 0 && recIds[j] > vId) {
                    recIds[j + 1] = recIds[j]; recIdx[j + 1] = recIdx[j];
                    recTc[j + 1] = recTc[j]; recSz[j + 1] = recSz[j];
                    j--;
                }
                recIds[j + 1] = vId; recIdx[j + 1] = vIdx; recTc[j + 1] = vTc; recSz[j + 1] = vSz;
            }

            int totalChunks = recTc[n - 1], savedSize = recSz[n - 1];
            if (expectedSize > 0 && savedSize != expectedSize) return null;
            int[] chunkIds = new int[totalChunks];
            for (int i = 0; i < n; i++) {
                if (recTc[i] == totalChunks && recSz[i] == savedSize) chunkIds[recIdx[i]] = recIds[i];
            }
            int packedLen = 0;
            for (int c = 0; c < totalChunks; c++) {
                if (chunkIds[c] == 0) return null;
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
                if (partLen > 0) { System.arraycopy(rec, RMS_CHUNK_HEADER, packed, off, partLen); off += partLen; }
            }
            lastLoadedChunkSize = savedSize;
            return unpackRleBits(packed, savedSize * H * savedSize);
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
                boolean dup = false;
                for (int i = 0; i < list.size(); i++) {
                    if (display.equals(list.elementAt(i))) { dup = true; break; }
                }
                if (!dup) list.addElement(display);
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
        writeU16(packed, 4, maxEntities);
        int pos = 6;
        for (int i = 0; i < 30; i++) {
            int id = invItem[i], cnt = invCount[i];
            if (id < 0 || cnt <= 0) { id = 0; cnt = 0; }
            writeU16(packed, pos, id);
            packed[pos + 2] = (byte) (cnt & 0xFF);
            pos += 3;
        }
        for (int i = 0; i < 4; i++) {
            writeU16(packed, pos, armorItem[i] < 0 ? 0 : armorItem[i]);
            pos += 2;
        }
        return saveSingleTaggedRecord(TAG_PLAYER_DATA, hashWorldName(name), packed);
    }

    public static int[] loadPlayerData(String name, int[] invItem, int[] invCount, int[] armorItem) {
        if (name == null || invItem == null || invCount == null || armorItem == null) return null;
        byte[] packed = loadSingleTaggedRecord(TAG_PLAYER_DATA, hashWorldName(name), 104);
        if (packed == null || packed.length < 104 || (packed[0] & 0xFF) != 0xFB || (packed[1] & 0xFF) != 1) return null;
        int selectedSlot = packed[2] & 0xFF;
        int keepInv = packed[3] & 0xFF;
        int maxEnt = readU16(packed, 4);
        int pos = 6;
        for (int i = 0; i < 30; i++) {
            int id = readU16(packed, pos), cnt = packed[pos + 2] & 0xFF;
            pos += 3;
            if (id <= 0 || cnt <= 0) { id = 0; cnt = 0; }
            invItem[i] = id; invCount[i] = cnt;
        }
        for (int i = 0; i < 4; i++) {
            int aid = readU16(packed, pos);
            pos += 2;
            armorItem[i] = aid > 0 ? aid : 0;
        }
        return new int[]{selectedSlot, keepInv, maxEnt};
    }

    public static void deletePlayerData(String name) {
        if (name != null) deleteRecordsByTags(hashWorldName(name), TAG_PLAYER_DATA, -1);
    }

    private static int packChest(byte[] buf, int pos, int cx, int cy, int cz, int[][] data) {
        writeU16(buf, pos, cx); writeU16(buf, pos + 2, cy); writeU16(buf, pos + 4, cz);
        pos += 6;
        for (int i = 0; i < 35; i++) {
            buf[pos++] = (byte) (data[0][i] & 0xFF);
            buf[pos++] = (byte) (data[1][i] & 0xFF);
        }
        return pos;
    }

    private static void unpackChest(byte[] buf, int pos, Hashtable target, int[] coords, int off) {
        int cx = readU16(buf, pos), cy = readU16(buf, pos + 2), cz = readU16(buf, pos + 4);
        pos += 6;
        int[][] data = new int[2][35];
        for (int i = 0; i < 35; i++) {
            data[0][i] = buf[pos++] & 0xFF;
            data[1][i] = buf[pos++] & 0xFF;
        }
        target.put(cx + "," + cy + "," + cz, data);
        coords[off] = cx; coords[off + 1] = cy; coords[off + 2] = cz;
    }

    // ==================== NETHER ====================

    public static byte[] generateNether(int size, int portalX, int portalY, int portalZ,
                                        boolean portalAxisX, int portalW, int portalH) {
        setSize(size);
        netherFortressChestX = -1; netherFortressChestY = -1; netherFortressChestZ = -1;
        byte[] blocks = new byte[W * H * D];
        Random rnd = new Random(System.currentTimeMillis() ^ 0x5A3C9E1L);
        int lavaLevel = 11;
        float p1 = rnd.nextFloat() * TWO_PI, p2 = rnd.nextFloat() * TWO_PI, p3 = rnd.nextFloat() * TWO_PI;

        for (int z = 0; z < D; z++) {
            for (int x = 0; x < W; x++) {
                int floorY = (int) (14.0 + Math.sin(x * 0.22 + p1) * 3.0 + Math.cos(z * 0.22 + p2) * 3.0 + Math.sin((x + z) * 0.14 + p3) * 1.6);
                if (floorY < 8) floorY = 8; else if (floorY > 21) floorY = 21;
                int ceilY = (int) (42.0 + Math.sin(x * 0.18 + p2) * 3.5 + Math.cos(z * 0.18 + p3) * 3.5);
                if (ceilY < 35) ceilY = 35; else if (ceilY > H - 6) ceilY = H - 6;

                setBlk(blocks, x, 0, z, (byte) 29);
                for (int y = 1; y <= floorY; y++) setBlk(blocks, x, y, z, (byte) 31);
                for (int y = floorY + 1; y <= lavaLevel; y++) setBlk(blocks, x, y, z, (byte) 32);
                for (int y = ceilY; y < H - 1; y++) setBlk(blocks, x, y, z, (byte) 31);
                setBlk(blocks, x, H - 1, z, (byte) 29);
            }
        }

        int area = W * D;
        spawnOres(blocks, rnd, (byte) 56, (byte) 31, 2, 20, Math.max(2, area / 36), 4);
        spawnOres(blocks, rnd, (byte) 59, (byte) 31, 2, 20, Math.max(2, area / 30), 4);
        spawnOres(blocks, rnd, (byte) 56, (byte) 31, 36, H - 3, Math.max(1, area / 60), 3);
        spawnOres(blocks, rnd, (byte) 59, (byte) 31, 36, H - 3, Math.max(1, area / 50), 4);
        spawnOres(blocks, rnd, (byte) 21, (byte) 31, lavaLevel - 1, lavaLevel + 2, Math.max(1, area / 90), 4);

        int px0 = portalAxisX ? (portalX - 1) : portalX, px1 = portalAxisX ? (portalX + portalW) : portalX;
        int pz0 = portalAxisX ? portalZ : (portalZ - 1), pz1 = portalAxisX ? portalZ : (portalZ + portalW);
        int py0 = portalY - 1, py1 = portalY + portalH;
        int pCx = (px0 + px1) / 2, pCz = (pz0 + pz1) / 2;

        if (W >= 20) {
            int pillarCount = Math.max(2, area / 260);
            for (int p = 0; p < pillarCount; p++) {
                int cx = 2 + rnd.nextInt(Math.max(1, W - 4)), cz = 2 + rnd.nextInt(Math.max(1, D - 4));
                if (cx >= px0 - 3 && cx <= px1 + 3 && cz >= pz0 - 3 && cz <= pz1 + 3) continue;
                for (int y = 8; y < H - 3; y++) {
                    byte cb = getBlk(blocks, cx, y, cz);
                    if (cb == 0 || cb == 32) setBlk(blocks, cx, y, cz, (byte) 31);
                }
            }
        }
        buildNetherFortress(blocks, rnd, px0, py0, pz0, px1, py1, pz1, pCx, pCz, lavaLevel);
        return blocks;
    }

    private static void buildNetherFortress(byte[] blocks, Random rnd,
                                            int px0, int py0, int pz0, int px1, int py1, int pz1,
                                            int pCx, int pCz, int lavaLevel) {
        int fw = (W >= 24) ? 7 : ((W >= 14) ? 5 : 4);
        int fd = (D >= 24) ? 7 : ((D >= 14) ? 5 : 4);
        fw = Math.max(4, Math.min(fw, W - 2));
        fd = Math.max(4, Math.min(fd, D - 2));
        int fx0 = Math.max(1, Math.min(W - 1 - fw, (pCx < W / 2) ? (W - 1 - fw) : 1));
        int fz0 = Math.max(1, Math.min(D - 1 - fd, (pCz < D / 2) ? (D - 1 - fd) : 1));
        int fx1 = fx0 + fw - 1, fz1 = fz0 + fd - 1;

        int fy = lavaLevel + 5;
        if (fx0 <= px1 + 1 && fx1 >= px0 - 1 && fz0 <= pz1 + 1 && fz1 >= pz0 - 1) {
            fy = (py1 + 2 <= 27) ? (py1 + 2) : Math.max(lavaLevel + 1, py0 - 6);
        }
        if (fy < 4) fy = 4;
        if (fy + 6 > H - 3) fy = H - 9;

        for (int y = 1; y < fy; y++) {
            setBlk(blocks, fx0, y, fz0, (byte) 53); setBlk(blocks, fx1, y, fz0, (byte) 53);
            setBlk(blocks, fx0, y, fz1, (byte) 53); setBlk(blocks, fx1, y, fz1, (byte) 53);
        }
        for (int z = fz0; z <= fz1; z++) {
            for (int x = fx0; x <= fx1; x++) {
                setBlk(blocks, x, fy, z, (rnd.nextInt(5) == 0) ? (byte) 55 : (byte) 53);
                for (int y = fy + 1; y <= fy + 6 && y < H - 1; y++) setBlk(blocks, x, y, z, (byte) 0);
            }
        }

        int fCx = fx0 + fw / 2, fCz = fz0 + fd / 2;
        int dOx = fw / 2, dOz = fd / 2;
        boolean dN = (pCz <= fCz), dS = !dN, dW = (pCx <= fCx), dE = !dW;
        for (int z = fz0; z <= fz1; z++) {
            for (int x = fx0; x <= fx1; x++) {
                boolean isCorner = ((x == fx0 || x == fx1) && (z == fz0 || z == fz1));
                if (!(x == fx0 || x == fx1 || z == fz0 || z == fz1)) continue;
                boolean isDoor = (z == fz0 && dN && x == fx0 + dOx) || (z == fz1 && dS && x == fx0 + dOx) ||
                                 (x == fx0 && dW && z == fz0 + dOz) || (x == fx1 && dE && z == fz0 + dOz);
                if (isCorner) {
                    for (int y = fy + 1; y <= fy + 4; y++) setBlk(blocks, x, y, z, (byte) 54);
                    setBlk(blocks, x, fy + 5, z, (byte) 53);
                } else if (isDoor) {
                    setBlk(blocks, x, fy + 1, z, (byte) 0); setBlk(blocks, x, fy + 2, z, (byte) 0);
                    setBlk(blocks, x, fy + 3, z, (byte) 53); setBlk(blocks, x, fy + 4, z, (byte) 53);
                } else {
                    for (int y = fy + 1; y <= fy + 4; y++) setBlk(blocks, x, y, z, (rnd.nextInt(6) == 0) ? (byte) 55 : (byte) 53);
                    if (((x - fx0) + (z - fz0)) % 2 == 0) setBlk(blocks, x, fy + 5, z, (byte) 53);
                }
            }
        }
        for (int x = fx0 + 1; x < fx1; x++) setBlk(blocks, x, fy + 4, fz0 + dOz, (byte) 53);

        if (W >= 20 && D >= 20) {
            int stepX = (pCx > fCx) ? 1 : -1;
            int bx = (stepX > 0) ? (fx1 + 1) : (fx0 - 1), bz = fz0 + dOz;
            int maxLen = Math.min(8, Math.abs(pCx - bx) - 2);
            for (int s = 0; s < maxLen; s++) {
                int cx = bx + stepX * s;
                if (cx < 1 || cx >= W - 1 || (cx >= px0 - 1 && cx <= px1 + 1 && bz >= pz0 - 2 && bz <= pz1 + 2)) break;
                for (int dz = -1; dz <= 1; dz++) {
                    int cz = bz + dz;
                    if (cz < 1 || cz >= D - 1) continue;
                    setBlk(blocks, cx, fy, cz, (byte) 53);
                    setBlk(blocks, cx, fy + 1, cz, (byte) 0); setBlk(blocks, cx, fy + 2, cz, (byte) 0); setBlk(blocks, cx, fy + 3, cz, (byte) 0);
                }
                if (bz - 1 >= 1) setBlk(blocks, cx, fy + 1, bz - 1, (byte) 53);
                if (bz + 1 < D - 1) setBlk(blocks, cx, fy + 1, bz + 1, (byte) 53);
                if (s % 4 == 2) for (int y = 1; y < fy; y++) setBlk(blocks, cx, y, bz, (byte) 53);
            }
        }

        netherFortressChestX = fx0 + 1; netherFortressChestY = fy + 1; netherFortressChestZ = fz0 + 1;
        setBlk(blocks, netherFortressChestX, fy, netherFortressChestZ, (byte) 54);
        setBlk(blocks, netherFortressChestX, fy + 1, netherFortressChestZ, (byte) 19);
        setBlk(blocks, fx1 - 1, fy, fz1 - 1, (byte) 54);
        setBlk(blocks, fx1 - 1, fy + 1, fz1 - 1, (byte) 64);
    }

    public static boolean saveNether(String worldName, byte[] blocks) {
        return saveNether(worldName, blocks, W);
    }

    public static boolean saveNether(String worldName, byte[] blocks, int size) {
        return blocks == null || saveChunkedBlocks(TAG_NETHER_CHUNK, worldName, blocks, size, false);
    }

    public static void deleteNether(String worldName) {
        if (worldName != null) deleteRecordsByTags(hashWorldName(worldName), TAG_NETHER_CHUNK, TAG_FORTRESS_CHEST);
    }

    public static boolean saveFortressChest(String worldName, int cx, int cy, int cz, int[][] data) {
        if (worldName == null || cx < 0 || cy < 0 || cz < 0 || data == null) return false;
        byte[] packed = new byte[77];
        packed[0] = (byte) 0xFC;
        packChest(packed, 1, cx, cy, cz, data);
        return saveSingleTaggedRecord(TAG_FORTRESS_CHEST, hashWorldName(worldName), packed);
    }

    public static int[] loadFortressChest(String worldName, Hashtable targetChests) {
        if (worldName == null || targetChests == null) return null;
        byte[] packed = loadSingleTaggedRecord(TAG_FORTRESS_CHEST, hashWorldName(worldName), 77);
        if (packed == null || packed.length < 77 || (packed[0] & 0xFF) != 0xFC) return null;
        int[] coords = new int[3];
        unpackChest(packed, 1, targetChests, coords, 0);
        return coords;
    }

    public static byte[] loadNether(String worldName) {
        return loadChunkedBlocks(TAG_NETHER_CHUNK, worldName, W);
    }

    public static boolean saveDungeonChests(String worldName, int c1x, int c1y, int c1z, int[][] d1,
                                            int c2x, int c2y, int c2z, int[][] d2) {
        if (worldName == null) return false;
        int count = ((c1x != -1 && d1 != null) ? 1 : 0) + ((c2x != -1 && d2 != null) ? 1 : 0);
        if (count == 0) { deleteRecordsByTags(hashWorldName(worldName), TAG_DUNGEON_CHESTS, -1); return true; }
        byte[] packed = new byte[2 + count * 76];
        packed[0] = (byte) 0xFD;
        packed[1] = (byte) count;
        int pos = 2;
        if (c1x != -1 && d1 != null) pos = packChest(packed, pos, c1x, c1y, c1z, d1);
        if (c2x != -1 && d2 != null) packChest(packed, pos, c2x, c2y, c2z, d2);
        return saveSingleTaggedRecord(TAG_DUNGEON_CHESTS, hashWorldName(worldName), packed);
    }

    public static int[] loadDungeonChests(String worldName, Hashtable targetChests) {
        if (worldName == null || targetChests == null) return null;
        byte[] packed = loadSingleTaggedRecord(TAG_DUNGEON_CHESTS, hashWorldName(worldName), 78);
        if (packed == null || packed.length < 78 || (packed[0] & 0xFF) != 0xFD) return null;
        int count = packed[1] & 0xFF;
        if (count < 1 || count > 2 || 2 + count * 76 > packed.length) return null;
        int[] coords = {-1, -1, -1, -1, -1, -1};
        for (int k = 0; k < count; k++) unpackChest(packed, 2 + k * 76, targetChests, coords, k * 3);
        return coords;
    }

    // ==================== END ====================

    public static int getEndSize(int baseSize) {
        return Math.max(END_DEFAULT_MIN_SIZE, Math.min(256, baseSize));
    }

    public static byte[] generateEnd(int size) {
        size = getEndSize(size);
        int endW = size, endD = size;
        byte[] blocks = new byte[endW * H * endD];
        Random rnd = new Random(System.currentTimeMillis() ^ 0x3E7D5A1CL);
        int cx = endW / 2, cz = endD / 2, surfaceY = END_SURFACE_Y;
        endIslandCenterX = cx; endIslandCenterZ = cz;
        int rad = Math.max(16, Math.min(Math.min(endW, endD) / 2 - 3, 28));
        float p1 = rnd.nextFloat() * TWO_PI, p2 = rnd.nextFloat() * TWO_PI, p3 = rnd.nextFloat() * TWO_PI;

        for (int z = 1; z < endD - 1; z++) {
            for (int x = 1; x < endW - 1; x++) {
                float dx = x - cx, dz = z - cz;
                float dist = (float) Math.sqrt(dx * dx + dz * dz);
                float effRad = rad + (float) (Math.sin(x * 0.25 + p1) + Math.cos(z * 0.25 + p2));
                if (dist > effRad) continue;
                float rNorm = dist / effRad;
                int topY = surfaceY;
                if (dist > 4.5f) topY += (int) Math.floor(Math.sin(x * 0.18 + p2) * 0.75 + Math.cos(z * 0.18 + p1) * 0.75 + 0.5);
                if (topY < surfaceY - 1) topY = surfaceY - 1;
                else if (topY > surfaceY + 2) topY = surfaceY + 2;
                int depth = Math.max(1, (int) ((1.0f - rNorm * rNorm) * 10.0f + 2.0f + Math.sin((x - z) * 0.3 + p3) * 1.4));
                for (int y = Math.max(2, topY - depth); y <= topY; y++) setEndBlk(blocks, endW, H, endD, x, y, z, (byte) 63);
            }
        }

        int ringR = Math.max(8, Math.min(rad - 4, (rad * 58) / 100));
        int startShift = rnd.nextInt(END_TOWER_COUNT);
        endTowerCount = 0;
        for (int i = 0; i < END_TOWER_COUNT; i++) {
            double ang = i * (Math.PI / 4.0);
            int tx = Math.max(2, Math.min(endW - 3, cx + (int) Math.floor(Math.cos(ang) * ringR + 0.5)));
            int tz = Math.max(2, Math.min(endD - 3, cz + (int) Math.floor(Math.sin(ang) * ringR + 0.5)));
            int topObsY = Math.min(H - 5, surfaceY + END_BASE_H[(i + startShift) % END_TOWER_COUNT]);
            int baseY = Math.max(3, surfaceY - 5);
            for (int dz = -END_TOWER_HALF_W; dz <= END_TOWER_HALF_W; dz++) {
                for (int dx = -END_TOWER_HALF_W; dx <= END_TOWER_HALF_W; dx++) {
                    int bx = tx + dx, bz = tz + dz;
                    if (baseY - 1 >= 2 && getEndBlk(blocks, endW, H, endD, bx, baseY - 1, bz) == 0)
                        setEndBlk(blocks, endW, H, endD, bx, baseY - 1, bz, (byte) 63);
                    for (int y = baseY; y <= topObsY; y++) setEndBlk(blocks, endW, H, endD, bx, y, bz, (byte) 30);
                    for (int y = topObsY + 1; y <= topObsY + 4 && y < H; y++) setEndBlk(blocks, endW, H, endD, bx, y, bz, (byte) 0);
                }
            }
            setEndBlk(blocks, endW, H, endD, tx, topObsY + 1, tz, (byte) 29);
            endTowerX[endTowerCount] = tx; endTowerY[endTowerCount] = topObsY + 1; endTowerZ[endTowerCount] = tz;
            endTowerCount++;
        }

        endReturnPortalX = cx; endReturnPortalY = surfaceY; endReturnPortalZ = cz;
        for (int dz = -2; dz <= 2; dz++) {
            for (int dx = -2; dx <= 2; dx++) {
                int bx = cx + dx, bz = cz + dz;
                setEndBlk(blocks, endW, H, endD, bx, surfaceY - 1, bz, (byte) 63);
                setEndBlk(blocks, endW, H, endD, bx, surfaceY, bz, (dx >= -1 && dx <= 1 && dz >= -1 && dz <= 1) ? (byte) 0 : (byte) 29);
                for (int y = surfaceY + 1; y <= surfaceY + 4 && y < H; y++) setEndBlk(blocks, endW, H, endD, bx, y, bz, (byte) 0);
            }
        }

        endSpawnX = cx; endSpawnY = surfaceY + 1; endSpawnZ = cz + 4;
        for (int dz = -1; dz <= 1; dz++) {
            for (int dx = -1; dx <= 1; dx++) {
                int sx = endSpawnX + dx, sz = endSpawnZ + dz;
                if (getEndBlk(blocks, endW, H, endD, sx, surfaceY, sz) == 0) setEndBlk(blocks, endW, H, endD, sx, surfaceY, sz, (byte) 63);
                setEndBlk(blocks, endW, H, endD, sx, surfaceY + 1, sz, (byte) 0);
                setEndBlk(blocks, endW, H, endD, sx, surfaceY + 2, sz, (byte) 0);
            }
        }
        return blocks;
    }

    public static void scanEndTowers(byte[] blocks, int size) {
        endTowerCount = 0;
        if (blocks == null) return;
        int cx = size / 2, cz = size / 2;
        endIslandCenterX = cx; endIslandCenterZ = cz;
        endReturnPortalX = cx; endReturnPortalY = END_SURFACE_Y; endReturnPortalZ = cz;
        endSpawnX = cx; endSpawnY = END_SURFACE_Y + 1; endSpawnZ = Math.min(size - 2, cz + 4);
        for (int y = END_SURFACE_Y + 4; y < H - 1 && endTowerCount < END_TOWER_COUNT; y++) {
            for (int z = 1; z < size - 1 && endTowerCount < END_TOWER_COUNT; z++) {
                for (int x = 1; x < size - 1 && endTowerCount < END_TOWER_COUNT; x++) {
                    if (getEndBlk(blocks, size, H, size, x, y, z) == 29 &&
                        getEndBlk(blocks, size, H, size, x, y - 1, z) == 30 &&
                        getEndBlk(blocks, size, H, size, x, y + 1, z) == 0) {
                        endTowerX[endTowerCount] = x; endTowerY[endTowerCount] = y; endTowerZ[endTowerCount] = z;
                        endTowerCount++;
                    }
                }
            }
        }
    }

    public static void setEndReturnPortalLit(byte[] blocks, int size, boolean lit) {
        if (blocks == null) return;
        int cx = size / 2, cz = size / 2;
        endReturnPortalX = cx; endReturnPortalY = END_SURFACE_Y; endReturnPortalZ = cz;
        byte innerId = lit ? (byte) 69 : (byte) 0;
        for (int dz = -1; dz <= 1; dz++)
            for (int dx = -1; dx <= 1; dx++)
                setEndBlk(blocks, size, H, size, cx + dx, END_SURFACE_Y, cz + dz, innerId);
    }

    private static byte getEndBlk(byte[] blocks, int w, int h, int d, int x, int y, int z) {
        return inBounds(x, y, z, w, h, d) ? blocks[(y * d + z) * w + x] : 0;
    }

    private static void setEndBlk(byte[] blocks, int w, int h, int d, int x, int y, int z, byte id) {
        if (inBounds(x, y, z, w, h, d)) blocks[(y * d + z) * w + x] = id;
    }

    public static boolean saveEnd(String worldName, byte[] blocks, int size) {
        return blocks == null || saveChunkedBlocks(TAG_END_CHUNK, worldName, blocks, size, false);
    }

    public static void deleteEnd(String worldName) {
        if (worldName != null) deleteRecordsByTags(hashWorldName(worldName), TAG_END_CHUNK, -1);
    }

    public static byte[] loadEnd(String worldName) {
        byte[] blocks = loadChunkedBlocks(TAG_END_CHUNK, worldName, 0);
        if (blocks != null) endLastLoadedSize = lastLoadedChunkSize;
        return blocks;
    }

    // ==================== WATER / LAVA / BLOCK ROTATIONS ====================

    public static byte[] liqLvl;
    private static int[] waterQueue = new int[512];
    private static boolean[] waterInQueue;
    private static int waterHead = 0, waterTail = 0;
    private static int[] waterSlopeBuf = new int[4];
    public static boolean waterSolidChanged = false;

    public static void initWater(int totalBlocks) {
        liqLvl = new byte[totalBlocks];
        waterInQueue = new boolean[totalBlocks];
        waterHead = 0; waterTail = 0;
    }

    private static int liqIdx(int x, int y, int z) {
        if (liqLvl == null || !inBounds(x, y, z)) return -1;
        int idx = (y * D + z) * W + x;
        return (idx >= 0 && idx < liqLvl.length) ? idx : -1;
    }

    public static int getWaterLevel(int x, int y, int z) {
        int i = liqIdx(x, y, z);
        return (i >= 0) ? (liqLvl[i] & 0xFF) : 0;
    }

    public static void setWaterLevel(int x, int y, int z, int lvl) {
        int i = liqIdx(x, y, z);
        if (i >= 0) liqLvl[i] = (byte) lvl;
    }

    public static boolean isRotatableBlock(byte id) {
        return id == 49 || id == 50 || id == 52;
    }

    public static int getBlockRot(int x, int y, int z) {
        int i = liqIdx(x, y, z);
        return (i >= 0) ? (liqLvl[i] & 3) : 0;
    }

    public static void setBlockRot(int x, int y, int z, int dir) {
        int i = liqIdx(x, y, z);
        if (i >= 0) liqLvl[i] = (byte) (dir & 3);
    }

    public static int[] extractRotations(byte[] blocks) {
        if (blocks == null || liqLvl == null) return null;
        int len = Math.min(blocks.length, liqLvl.length), count = 0;
        for (int i = 0; i < len; i++) if (isRotatableBlock(blocks[i]) && (liqLvl[i] & 3) != 0) count++;
        if (count == 0) return null;
        int[] packed = new int[count];
        int p = 0;
        for (int i = 0; i < len && p < count; i++) {
            if (isRotatableBlock(blocks[i]) && (liqLvl[i] & 3) != 0)
                packed[p++] = ((liqLvl[i] & 3) << 24) | (i & 0x00FFFFFF);
        }
        return packed;
    }

    public static void applyRotations(byte[] blocks, int[] packed) {
        if (blocks == null || liqLvl == null || packed == null) return;
        int len = Math.min(blocks.length, liqLvl.length);
        for (int i = 0; i < packed.length; i++) {
            int idx = packed[i] & 0x00FFFFFF;
            if (idx >= 0 && idx < len && isRotatableBlock(blocks[idx])) liqLvl[idx] = (byte) ((packed[i] >> 24) & 3);
        }
    }

    public static boolean saveBlockRotations(String name, int[] owRot, int[] nRot, int[] eRot) {
        if (name == null) return true;
        int n0 = (owRot != null) ? owRot.length : 0;
        int n1 = (nRot != null) ? nRot.length : 0;
        int n2 = (eRot != null) ? eRot.length : 0;
        if (n0 + n1 + n2 == 0) { deleteRecordsByTags(hashWorldName(name), TAG_BLOCK_ROT, -1); return true; }
        int left = 450;
        if (n0 > left) n0 = left; left -= n0;
        if (n1 > left) n1 = left; left -= n1;
        if (n2 > left) n2 = left;
        byte[] buf = new byte[8 + (n0 + n1 + n2) * 4];
        buf[0] = (byte) 0xFB; buf[1] = 1;
        writeU16(buf, 2, n0); writeU16(buf, 4, n1); writeU16(buf, 6, n2);
        int pos = 8;
        for (int i = 0; i < n0; i++) { writeInt(buf, pos, owRot[i]); pos += 4; }
        for (int i = 0; i < n1; i++) { writeInt(buf, pos, nRot[i]); pos += 4; }
        for (int i = 0; i < n2; i++) { writeInt(buf, pos, eRot[i]); pos += 4; }
        return saveSingleTaggedRecord(TAG_BLOCK_ROT, hashWorldName(name), buf);
    }

    public static void loadBlockRotations(String name, int[][] outByDim) {
        if (name == null || outByDim == null || outByDim.length < 3) return;
        outByDim[0] = null; outByDim[1] = null; outByDim[2] = null;
        byte[] buf = loadSingleTaggedRecord(TAG_BLOCK_ROT, hashWorldName(name), 8);
        if (buf == null || buf.length < 8 || (buf[0] & 0xFF) != 0xFB || (buf[1] & 0xFF) != 1) return;
        int n0 = readU16(buf, 2), n1 = readU16(buf, 4), n2 = readU16(buf, 6);
        if (8 + (n0 + n1 + n2) * 4 > buf.length) return;
        outByDim[0] = readIntArray(buf, 8, n0);
        outByDim[1] = readIntArray(buf, 8 + n0 * 4, n1);
        outByDim[2] = readIntArray(buf, 8 + (n0 + n1) * 4, n2);
    }

    public static void notifyWaterAround(byte[] blocks, int x, int y, int z) {
        if (liqLvl == null || blocks == null) return;
        waterEnqueue(x, y, z);
        waterEnqueue(x + 1, y, z); waterEnqueue(x - 1, y, z);
        waterEnqueue(x, y + 1, z); waterEnqueue(x, y - 1, z);
        waterEnqueue(x, y, z + 1); waterEnqueue(x, y, z - 1);
    }

    private static void waterEnqueue(int x, int y, int z) {
        if (waterInQueue == null || !inBounds(x, y, z)) return;
        int idx = (y * D + z) * W + x;
        if (idx < 0 || idx >= waterInQueue.length || waterInQueue[idx]) return;
        int nextTail = (waterTail + 1 >= waterQueue.length) ? 0 : (waterTail + 1);
        if (nextTail == waterHead) return;
        waterInQueue[idx] = true;
        waterQueue[waterTail] = idx;
        waterTail = nextTail;
    }

    private static boolean waterCanReplace(byte b) {
        return b == 0 || (b >= 40 && b <= 44) || b == 46 || b == 47;
    }

    private static byte waterGetBlk(byte[] blocks, int x, int y, int z) {
        if (blocks == null || !inBounds(x, y, z)) return 29;
        int idx = (y * D + z) * W + x;
        return (idx >= 0 && idx < blocks.length) ? blocks[idx] : 29;
    }

    private static void waterSetBlk(byte[] blocks, int x, int y, int z, byte id) {
        if (blocks == null || !inBounds(x, y, z)) return;
        int idx = (y * D + z) * W + x;
        if (idx >= 0 && idx < blocks.length) blocks[idx] = id;
    }

    private static boolean isWaterDownwardFlow(byte[] blocks, int x, int y, int z, byte b) {
        byte below = waterGetBlk(blocks, x, y - 1, z);
        return waterCanReplace(below) || below == b;
    }

    private static int getWaterSlopeDistance(byte[] blocks, int x, int y, int z, byte b, int dir, int dist) {
        int min = 99;
        for (int d = 0; d < 4; d++) {
            if ((dir ^ 1) == d) continue;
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
        int strideY = W * D;

        for (int step = 0; step < count; step++) {
            int idx = waterQueue[waterHead];
            if (++waterHead >= qLen) waterHead = 0;
            if (idx < 0 || idx >= waterInQueue.length) continue;
            waterInQueue[idx] = false;

            int y = idx / strideY, rem = idx - y * strideY;
            int z = rem / W, x = rem - z * W;
            byte b = waterGetBlk(blocks, x, y, z);
            if (b != 18 && b != 32) continue;
            if (b == 32 && !moveLava) { waterEnqueue(x, y, z); continue; }

            int lvl = getWaterLevel(x, y, z);
            int maxSpread = (b == 18) ? 7 : 4;
            boolean reacted = false;
            for (int d = 0; d < 4; d++) {
                int nx = x + WATER_DXS[d], nz = z + WATER_DZS[d];
                byte nb = waterGetBlk(blocks, nx, y, nz);
                int nlvl = getWaterLevel(nx, y, nz);
                if (b == 18 && nb == 32) {
                    waterSetBlk(blocks, nx, y, nz, (byte) (nlvl == 0 ? 30 : (lvl == 0 ? 3 : 12)));
                    setWaterLevel(nx, y, nz, 0);
                    notifyWaterAround(blocks, nx, y, nz);
                    waterSolidChanged = true; reacted = true;
                } else if (b == 32 && nb == 18) {
                    waterSetBlk(blocks, x, y, z, (byte) (lvl == 0 ? 30 : (nlvl == 0 ? 3 : 12)));
                    setWaterLevel(x, y, z, 0);
                    notifyWaterAround(blocks, x, y, z);
                    waterSolidChanged = true; reacted = true;
                    break;
                }
            }
            if (reacted && waterGetBlk(blocks, x, y, z) != b) continue;

            if (b == 18 && waterGetBlk(blocks, x, y - 1, z) == 32) {
                waterSetBlk(blocks, x, y - 1, z, (byte) (getWaterLevel(x, y - 1, z) == 0 ? 30 : 12));
                setWaterLevel(x, y - 1, z, 0);
                notifyWaterAround(blocks, x, y - 1, z);
                waterSolidChanged = true;
            }
            if (b == 18 && lvl > 0 && !waterCanReplace(waterGetBlk(blocks, x, y - 1, z))) {
                int srcNeighbors = 0;
                for (int d = 0; d < 4; d++) {
                    if (waterGetBlk(blocks, x + WATER_DXS[d], y, z + WATER_DZS[d]) == 18 &&
                        getWaterLevel(x + WATER_DXS[d], y, z + WATER_DZS[d]) == 0) srcNeighbors++;
                }
                if (srcNeighbors >= 2) {
                    lvl = 0; setWaterLevel(x, y, z, 0); notifyWaterAround(blocks, x, y, z);
                }
            }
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
                    waterSetBlk(blocks, x, y, z, (byte) 0); setWaterLevel(x, y, z, 0);
                    notifyWaterAround(blocks, x, y, z);
                    continue;
                } else if (expectedLvl != lvl) {
                    lvl = expectedLvl; setWaterLevel(x, y, z, lvl);
                    notifyWaterAround(blocks, x, y, z);
                }
            }
            byte below = waterGetBlk(blocks, x, y - 1, z);
            if (waterCanReplace(below)) {
                waterSetBlk(blocks, x, y - 1, z, b); setWaterLevel(x, y - 1, z, 1);
                notifyWaterAround(blocks, x, y - 1, z);
            } else if (below == b) {
                if (getWaterLevel(x, y - 1, z) > 1) { setWaterLevel(x, y - 1, z, 1); notifyWaterAround(blocks, x, y - 1, z); }
            } else if (lvl < maxSpread) {
                int minSlope = 99;
                for (int d = 0; d < 4; d++) {
                    int nx = x + WATER_DXS[d], nz = z + WATER_DZS[d];
                    byte nb = waterGetBlk(blocks, nx, y, nz);
                    if (!waterCanReplace(nb) && nb != b) waterSlopeBuf[d] = 99;
                    else if (isWaterDownwardFlow(blocks, nx, y, nz, b)) waterSlopeBuf[d] = 0;
                    else waterSlopeBuf[d] = getWaterSlopeDistance(blocks, nx, y, nz, b, d, 1);
                    if (waterSlopeBuf[d] < minSlope) minSlope = waterSlopeBuf[d];
                }
                for (int d = 0; d < 4; d++) {
                    if (minSlope < 99 && waterSlopeBuf[d] > minSlope) continue;
                    int nx = x + WATER_DXS[d], nz = z + WATER_DZS[d];
                    if (waterCanReplace(waterGetBlk(blocks, nx, y, nz))) {
                        waterSetBlk(blocks, nx, y, nz, b); setWaterLevel(nx, y, nz, lvl + 1);
                        notifyWaterAround(blocks, nx, y, nz);
                    }
                }
            }
        }
    }
}