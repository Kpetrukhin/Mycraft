import javax.microedition.rms.RecordEnumeration;
import javax.microedition.rms.RecordStore;
import javax.microedition.rms.RecordStoreFullException;
import java.util.Vector;
import java.util.Random;

public class WorldGen {
    public static int W = 16;
    public static final int H = 56;
    public static int D = 16;

    public static void setSize(int size) {
        if (size < 8) size = 8;
        if (size > 256) size = 256;
        W = size;
        D = size;
    }

    public static byte[] generate(int size, int templateType, String pattern) {
        setSize(size);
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
        int waterLevel = 15;

        // 1. Сначала генерируем плавные холмы по всей карте
        for (int z = 0; z < D; z++) {
            for (int x = 0; x < W; x++) {
                double hillNoise = 18.0
                    + Math.sin(x * 0.16 + p1) * 2.5
                    + Math.cos(z * 0.16 + p2) * 2.5
                    + Math.sin((x - z) * 0.10) * 1.2;
                int topY = (int) hillNoise;
                if (topY < waterLevel + 1) topY = waterLevel + 1;
                if (topY > 26) topY = 26;
                heightMap[z][x] = topY;

                for (int y = 1; y < topY - 2; y++) setBlk(blocks, x, y, z, (byte) 3);
                setBlk(blocks, x, topY - 2, z, (byte) 2);
                setBlk(blocks, x, topY - 1, z, (byte) 2);
                setBlk(blocks, x, topY, z, (byte) 1);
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
                            // Вырезаем камень, землю и траву, но не трогаем реку и бедрок
                            if (cur == 3 || cur == 2 || cur == 1 || cur == 9 || cur == 10 || cur == 11 || cur == 21) {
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

    private static final int RMS_CHUNK_MAGIC = 0xF8;        // RLE + 7-битная упаковка, чанки <= 2048 байт
    private static final int RMS_LEGACY_CHUNK_MAGIC = 0xF9; // Старый чанковый RLE [run, val] (для чтения)
    private static final int RMS_CHUNK_HEADER = 7;
    private static final int RMS_CHUNK_MAX = 2048;          // Лимит 2 КБ на запись для Nokia Series 40
    private static final int RMS_CHUNK_PAYLOAD = RMS_CHUNK_MAX - RMS_CHUNK_HEADER;

    public static int lastLoadedChunkSize = 16;
    public static int lastSavedCompressedBytes = 0;
    public static int lastSavedChunkCount = 0;
    public static String lastError = null;

    private static boolean isSafeAsciiKey(String s) {
        int len = s.length();
        if (len == 0 || len > 28) return false;
        for (int i = 0; i < len; i++) {
            char c = s.charAt(i);
            boolean ok = (c >= 'a' && c <= 'z') || (c >= 'A' && c <= 'Z')
                      || (c >= '0' && c <= '9') || c == '_' || c == '-';
            if (!ok) return false;
        }
        return true;
    }

    public static String getStoreKey(String name) {
        if (name == null) return "default";
        if (isSafeAsciiKey(name)) return name;
        int h = 0x811c9dc5;
        for (int i = 0; i < name.length(); i++) {
            h ^= name.charAt(i);
            h *= 0x01000193;
        }
        int u = h & 0x7FFFFFFF;
        String digits = "0123456789abcdefghijklmnopqrstuvwxyz";
        if (u == 0) return "x_0";
        String out = "";
        while (u > 0) {
            int d = u % 36;
            out = digits.substring(d, d + 1) + out;
            u /= 36;
        }
        return "x_" + out;
    }

    private static boolean storeExists(String rsName) {
        try {
            String[] stores = RecordStore.listRecordStores();
            if (stores == null) return false;
            for (int i = 0; i < stores.length; i++) {
                if (rsName.equals(stores[i])) return true;
            }
        } catch (Throwable t) {}
        return false;
    }

    public static String resolveStoreName(String prefix, String name) {
        String key = getStoreKey(name);
        if (key.equals(name)) return prefix + key;
        if (storeExists(prefix + key)) return prefix + key;
        if (storeExists(prefix + name)) return prefix + name;
        return prefix + key;
    }

    private static byte[] encodeDisplayName(String name) {
        int len = name.length();
        byte[] out = new byte[3 + len * 2];
        out[0] = (byte) 0xFA;
        out[1] = (byte) ((len >> 8) & 0xFF);
        out[2] = (byte) (len & 0xFF);
        for (int i = 0; i < len; i++) {
            int ch = name.charAt(i);
            out[3 + i * 2] = (byte) ((ch >> 8) & 0xFF);
            out[3 + i * 2 + 1] = (byte) (ch & 0xFF);
        }
        return out;
    }

    private static String decodeDisplayName(byte[] data) {
        if (data == null || data.length < 3 || (data[0] & 0xFF) != 0xFA) return null;
        int len = ((data[1] & 0xFF) << 8) | (data[2] & 0xFF);
        if (len <= 0 || 3 + len * 2 > data.length) return null;
        String out = "";
        for (int i = 0; i < len; i++) {
            int ch = ((data[3 + i * 2] & 0xFF) << 8) | (data[3 + i * 2 + 1] & 0xFF);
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

    private static int[] getSortedRecordIds(RecordStore rs) {
        RecordEnumeration re = null;
        try {
            int count = rs.getNumRecords();
            if (count <= 0) return new int[0];
            int[] ids = new int[count];
            int n = 0;
            re = rs.enumerateRecords(null, null, false);
            while (re.hasNextElement()) {
                int id = re.nextRecordId();
                if (n >= ids.length) {
                    int[] bigger = new int[ids.length + 8];
                    System.arraycopy(ids, 0, bigger, 0, n);
                    ids = bigger;
                }
                ids[n++] = id;
            }
            if (n != ids.length) {
                int[] trimmed = new int[n];
                System.arraycopy(ids, 0, trimmed, 0, n);
                ids = trimmed;
            }
            for (int i = 1; i < n; i++) {
                int v = ids[i];
                int j = i - 1;
                while (j >= 0 && ids[j] > v) {
                    ids[j + 1] = ids[j];
                    j--;
                }
                ids[j + 1] = v;
            }
            return ids;
        } catch (Throwable t) {
            return new int[0];
        } finally {
            safeDestroy(re);
        }
    }

    private static void writeChunkHeader(byte[] buf, int chunkIdx, int totalChunks, int size) {
        buf[0] = (byte) RMS_CHUNK_MAGIC;
        buf[1] = (byte) ((chunkIdx >> 8) & 0xFF);
        buf[2] = (byte) (chunkIdx & 0xFF);
        buf[3] = (byte) ((totalChunks >> 8) & 0xFF);
        buf[4] = (byte) (totalChunks & 0xFF);
        buf[5] = (byte) ((size >> 8) & 0xFF);
        buf[6] = (byte) (size & 0xFF);
    }

    public static String formatRmsError(Throwable t, int neededBytes, RecordStore rs) {
        boolean en = MenuUI.isEn();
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
                msg = msg + (en ? " (free " : " (св.") + avail + "B)";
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
        return (en ? "RMS Err: " : "RMS: ") + shortName + " (" + neededBytes + "B)";
    }

    private static void deleteStoreQuietly(String rsName) {
        if (rsName == null) return;
        try { RecordStore.deleteRecordStore(rsName); } catch (Throwable ig) {}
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

    public static boolean saveSingleRecord(String rsName, byte[] data) {
        if (rsName == null || data == null) return false;
        RecordStore rs = null;
        try {
            // Удаляем старый RecordStore, чтобы освободить квоту и убрать фрагментацию на Nokia S40
            deleteStoreQuietly(rsName);
            rs = RecordStore.openRecordStore(rsName, true);
            rs.addRecord(data, 0, data.length);
            return true;
        } catch (Throwable t) {
            lastError = formatRmsError(t, data.length, rs);
            safeClose(rs);
            rs = null;
            deleteStoreQuietly(rsName);
            return false;
        } finally {
            safeClose(rs);
        }
    }

    public static byte[] loadLatestRecord(String rsName) {
        if (rsName == null) return null;
        RecordStore rs = null;
        try {
            rs = RecordStore.openRecordStore(rsName, false);
            int[] ids = getSortedRecordIds(rs);
            for (int i = ids.length - 1; i >= 0; i--) {
                byte[] rec = rs.getRecord(ids[i]);
                if (rec != null && rec.length > 0) return rec;
            }
            return null;
        } catch (Throwable t) {
            return null;
        } finally {
            safeClose(rs);
        }
    }

    public static boolean saveChunkedBlocks(String prefix, String worldName, byte[] blocks, int size) {
        if (worldName == null || blocks == null || blocks.length == 0) return false;
        if (size < 8 || size > 256 || size * H * size != blocks.length) {
            size = inferBlockSize(blocks);
        }
        String key = getStoreKey(worldName);
        String rsName = prefix + key;
        RecordStore rs = null;
        int totalBytes = 0;
        int totalChunks = 0;
        try {
            // 1. Точный подсчёт размера потока RLE + 7-битная упаковка (без лишних аллокаций)
            totalBytes = countPackedBytes(blocks);
            totalChunks = (totalBytes + RMS_CHUNK_PAYLOAD - 1) / RMS_CHUNK_PAYLOAD;
            if (totalChunks < 1) totalChunks = 1;
            lastSavedCompressedBytes = totalBytes;
            lastSavedChunkCount = totalChunks;

            // 2. Сначала удаляем старый RecordStore и возможный legacy-дубликат (освобождает квоту на Nokia Series 40)
            deleteStoreQuietly(rsName);
            if (!key.equals(worldName)) {
                deleteStoreQuietly(prefix + worldName);
            }
            rs = RecordStore.openRecordStore(rsName, true);

            // 3. Пишем непрерывный RLE-поток кусками строго <= 2048 байт (включая заголовок)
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
                        writeChunkHeader(buf, chunkIdx, totalChunks, size);
                        rs.addRecord(buf, 0, pos);
                        chunkIdx++;
                        pos = RMS_CHUNK_HEADER;
                    }
                    buf[pos++] = enc[e];
                }
                idx += run;
            }
            if (pos > RMS_CHUNK_HEADER || chunkIdx == 0) {
                writeChunkHeader(buf, chunkIdx, totalChunks, size);
                rs.addRecord(buf, 0, pos);
            }
            safeClose(rs);
            rs = null;
            if ("w_".equals(prefix) && !key.equals(worldName)) {
                String existingMeta = decodeDisplayName(loadLatestRecord("m_" + key));
                if (!worldName.equals(existingMeta)) {
                    String prevErr = lastError;
                    saveSingleRecord("m_" + key, encodeDisplayName(worldName));
                    lastError = prevErr;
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
            safeClose(rs);
            rs = null;
            // Убираем неполный стор, чтобы он не занимал оставшуюся квоту RMS
            deleteStoreQuietly(rsName);
            return false;
        } finally {
            safeClose(rs);
        }
    }

    public static byte[] loadChunkedBlocks(String prefix, String worldName, int legacyMagic,
                                           boolean allowRawFallback, int expectedSize) {
        if (worldName == null) return null;
        String rsName = resolveStoreName(prefix, worldName);
        RecordStore rs = null;
        try {
            rs = RecordStore.openRecordStore(rsName, false);
            int[] ids = getSortedRecordIds(rs);
            if (ids.length == 0) return null;

            int chunkMagic = 0;
            int totalChunks = 0;
            int savedSize = 0;
            for (int i = ids.length - 1; i >= 0; i--) {
                byte[] rec = rs.getRecord(ids[i]);
                if (rec != null && rec.length >= RMS_CHUNK_HEADER) {
                    int mg = rec[0] & 0xFF;
                    if (mg == RMS_CHUNK_MAGIC || mg == RMS_LEGACY_CHUNK_MAGIC) {
                        int tc = ((rec[3] & 0xFF) << 8) | (rec[4] & 0xFF);
                        int sz = ((rec[5] & 0xFF) << 8) | (rec[6] & 0xFF);
                        if (tc >= 1 && tc <= 4096 && sz >= 8 && sz <= 256) {
                            chunkMagic = mg;
                            totalChunks = tc;
                            savedSize = sz;
                            break;
                        }
                    }
                }
            }

            if (totalChunks > 0) {
                if (expectedSize > 0 && savedSize != expectedSize) return null;
                int[] chunkIds = new int[totalChunks];
                for (int i = 0; i < ids.length; i++) {
                    byte[] rec = rs.getRecord(ids[i]);
                    if (rec != null && rec.length >= RMS_CHUNK_HEADER && (rec[0] & 0xFF) == chunkMagic) {
                        int cIdx = ((rec[1] & 0xFF) << 8) | (rec[2] & 0xFF);
                        int tc = ((rec[3] & 0xFF) << 8) | (rec[4] & 0xFF);
                        int sz = ((rec[5] & 0xFF) << 8) | (rec[6] & 0xFF);
                        if (tc == totalChunks && sz == savedSize && cIdx >= 0 && cIdx < totalChunks) {
                            chunkIds[cIdx] = ids[i];
                        }
                    }
                }
                for (int c = 0; c < totalChunks; c++) {
                    if (chunkIds[c] == 0) return null;
                }
                int expectedLen = savedSize * H * savedSize;
                if (chunkMagic == RMS_CHUNK_MAGIC) {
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
                    lastLoadedChunkSize = savedSize;
                    return unpackRleBits(packed, expectedLen);
                } else {
                    // Обратная совместимость со старыми чанками 0xF9 [run, val]
                    byte[] blocks = new byte[expectedLen];
                    int pos = 0;
                    for (int c = 0; c < totalChunks; c++) {
                        byte[] rec = rs.getRecord(chunkIds[c]);
                        if (rec == null || rec.length < RMS_CHUNK_HEADER) return null;
                        for (int p = RMS_CHUNK_HEADER; p + 1 < rec.length && pos < blocks.length; p += 2) {
                            int run = rec[p] & 0xFF;
                            byte val = rec[p + 1];
                            for (int k = 0; k < run && pos < blocks.length; k++) blocks[pos++] = val;
                        }
                    }
                    lastLoadedChunkSize = savedSize;
                    return blocks;
                }
            }

            for (int i = ids.length - 1; i >= 0; i--) {
                byte[] packed = rs.getRecord(ids[i]);
                if (packed == null || packed.length < 4) continue;
                int b0 = packed[0] & 0xFF;
                if (b0 == legacyMagic) {
                    int sz = ((packed[1] & 0xFF) << 8) | (packed[2] & 0xFF);
                    if (sz < 8 || sz > 256) {
                        if (expectedSize > 0) continue;
                        sz = 16;
                    }
                    if (expectedSize > 0 && sz != expectedSize) return null;
                    byte[] blocks = new byte[sz * H * sz];
                    int pos = 0;
                    for (int p = 3; p + 1 < packed.length && pos < blocks.length; p += 2) {
                        int run = packed[p] & 0xFF;
                        byte val = packed[p + 1];
                        for (int k = 0; k < run && pos < blocks.length; k++) blocks[pos++] = val;
                    }
                    lastLoadedChunkSize = sz;
                    return blocks;
                }
                if (allowRawFallback) {
                    int sz = ((packed[0] & 0xFF) << 8) | (packed[1] & 0xFF);
                    if (sz < 8 || sz > 256) sz = 16;
                    if (expectedSize > 0 && sz != expectedSize) return null;
                    byte[] blocks = new byte[packed.length - 2];
                    System.arraycopy(packed, 2, blocks, 0, blocks.length);
                    lastLoadedChunkSize = sz;
                    return blocks;
                }
            }
            return null;
        } catch (Throwable t) {
            return null;
        } finally {
            safeClose(rs);
        }
    }

    public static Vector listWorlds() {
        Vector list = new Vector();
        try {
            String[] stores = RecordStore.listRecordStores();
            if (stores != null) {
                for (int i = 0; i < stores.length; i++) {
                    String s = stores[i];
                    if (s != null && s.startsWith("w_")) {
                        String suffix = s.substring(2);
                        String display = suffix;
                        if (suffix.startsWith("x_")) {
                            String metaName = decodeDisplayName(loadLatestRecord("m_" + suffix));
                            if (metaName != null && metaName.length() > 0) display = metaName;
                        }
                        list.addElement(display);
                    }
                }
            }
        } catch (Throwable t) {}
        return list;
    }

    public static boolean saveWorld(String name, byte[] blocks) {
        return saveWorld(name, blocks, inferBlockSize(blocks));
    }

    public static boolean saveWorld(String name, byte[] blocks, int size) {
        lastError = null;
        return saveChunkedBlocks("w_", name, blocks, size);
    }

    public static void deleteWorld(String name) {
        String key = getStoreKey(name);
        try { RecordStore.deleteRecordStore("w_" + key); } catch (Throwable t) {}
        try { RecordStore.deleteRecordStore("m_" + key); } catch (Throwable t) {}
        if (!key.equals(name)) {
            try { RecordStore.deleteRecordStore("w_" + name); } catch (Throwable t) {}
        }
    }

    public static byte[] loadWorld(String name) {
        byte[] blocks = loadChunkedBlocks("w_", name, 0xFE, true, 0);
        if (blocks != null) setSize(lastLoadedChunkSize);
        return blocks;
    }

    public static boolean savePlayerData(String name, int[] invItem, int[] invCount, int[] armorItem,
                                         int selectedSlot, boolean keepInventory, int maxEntities) {
        if (name == null || invItem == null || invCount == null || armorItem == null) return false;
        String rsName = resolveStoreName("p_", name);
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
        return saveSingleRecord(rsName, packed);
    }

    public static int[] loadPlayerData(String name, int[] invItem, int[] invCount, int[] armorItem) {
        if (name == null || invItem == null || invCount == null || armorItem == null) return null;
        try {
            byte[] packed = loadLatestRecord(resolveStoreName("p_", name));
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
        String key = getStoreKey(name);
        try { RecordStore.deleteRecordStore("p_" + key); } catch (Throwable t) {}
        if (!key.equals(name)) {
            try { RecordStore.deleteRecordStore("p_" + name); } catch (Throwable t) {}
        }
    }
}