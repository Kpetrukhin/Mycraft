import javax.microedition.rms.RecordStore;
import java.util.Vector;
import java.util.Random;
import java.io.ByteArrayOutputStream;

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

        int treeCount = Math.max(3, (W * D) / 70);
        for (int t = 0; t < treeCount; t++) {
            int tx = 3 + rnd.nextInt(Math.max(1, W - 6));
            int tz = 3 + rnd.nextInt(Math.max(1, D - 6));
            if (Math.abs(tx - mid) <= 2 && Math.abs(tz - mid) <= 2) continue;
            int groundY = heightMap[tz][tx];
            if (getBlk(blocks, tx, groundY, tz) != 1) continue;

            boolean isBirch = rnd.nextInt(3) == 0;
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
                    if (id > 0 && id <= 51) {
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

    public static int getItemIdByName(String name) {
        if (name.equals("grass")) return 1;
        if (name.equals("dirt")) return 2;
        if (name.equals("stone")) return 3;
        if (name.equals("wood") || name.equals("log")) return 4;
        if (name.equals("leaves")) return 5;
        if (name.equals("birch_log") || name.equals("birch")) return 6;
        if (name.equals("birch_leaves")) return 7;
        if (name.equals("furnace")) return 8;
        if (name.equals("diamond_ore")) return 9;
        if (name.equals("iron_ore")) return 10;
        if (name.equals("coal_ore")) return 11;
        if (name.equals("cobble") || name.equals("cobblestone")) return 12;
        if (name.equals("planks")) return 13;
        if (name.equals("sand")) return 14;
        if (name.equals("birch_planks")) return 15;
        if (name.equals("crafting_table") || name.equals("workbench")) return 16;
        if (name.equals("iron_block")) return 17;
        if (name.equals("water")) return 18;
        if (name.equals("chest")) return 19;
        if (name.equals("gravel")) return 21;
        if (name.equals("bricks")) return 22;
        if (name.equals("clay")) return 23;
        if (name.equals("diamond_block")) return 24;
        if (name.equals("farmland")) return 25;
        if (name.equals("farmland_wet")) return 26;
        if (name.equals("sandstone")) return 27;
        if (name.equals("smooth_sandstone")) return 28;
        if (name.equals("bedrock")) return 29;
        if (name.equals("obsidian")) return 30;
        if (name.equals("netherrack")) return 31;
        if (name.equals("lava")) return 32;
        if (name.equals("fire")) return 44;
        if (name.equals("glass")) return 45;
        if (name.equals("tall_grass")) return 46;
        if (name.equals("torch")) return 47;
        if (name.equals("cactus")) return 48;
        if (name.equals("door")) return 49;
        if (name.equals("ladder")) return 50;
        if (name.equals("portal")) return 51;
        if (name.equals("wheat_stage1")) return 40;
        if (name.equals("wheat_stage2")) return 41;
        if (name.equals("wheat_stage3")) return 42;
        if (name.equals("wheat_crop")) return 43;
        if (name.equals("nether_bricks")) return 53;
        if (name.equals("chiseled_nether_bricks")) return 54;
        if (name.equals("cracked_nether_bricks")) return 55;
        if (name.equals("nether_gold_ore")) return 56;
        if (name.equals("raw_gold_block")) return 57;
        if (name.equals("raw_iron_block")) return 58;
        if (name.equals("nether_quartz_ore")) return 59;
        if (name.equals("quartz_block")) return 60;
        if (name.equals("quartz_pillar")) return 61;
        if (name.equals("quartz_bricks")) return 62;
        if (name.equals("end_stone")) return 63;
        if (name.equals("spawner")) return 64;
        if (name.equals("oak_sapling") || name.equals("sapling")) return 65;
        if (name.equals("stick")) return 101;
        if (name.equals("spawn_chicken")) return 102;
        if (name.equals("wood_axe")) return 103;
        if (name.equals("wood_hoe")) return 104;
        if (name.equals("iron_axe")) return 105;
        if (name.equals("water_bucket")) return 106;
        if (name.equals("diamond_leggings")) return 107;
        if (name.equals("diamond_chestplate")) return 108;
        if (name.equals("feather")) return 109;
        if (name.equals("spawn_pig")) return 110;
        if (name.equals("wood_pickaxe")) return 111;
        if (name.equals("wood_shovel")) return 112;
        if (name.equals("iron_hoe")) return 113;
        if (name.equals("bucket")) return 114;
        if (name.equals("diamond_sword")) return 115;
        if (name.equals("diamond_boots")) return 116;
        if (name.equals("porkchop")) return 117;
        if (name.equals("stone_shovel")) return 118;
        if (name.equals("stone_axe")) return 119;
        if (name.equals("wood_sword")) return 120;
        if (name.equals("iron_pickaxe")) return 121;
        if (name.equals("charcoal")) return 122;
        if (name.equals("diamond_pickaxe")) return 123;
        if (name.equals("diamond_shovel")) return 124;
        if (name.equals("cooked_porkchop")) return 125;
        if (name.equals("stone_sword")) return 126;
        if (name.equals("stone_pickaxe")) return 127;
        if (name.equals("stone_hoe")) return 128;
        if (name.equals("iron_shovel")) return 129;
        if (name.equals("diamond")) return 130;
        if (name.equals("diamond_axe")) return 131;
        if (name.equals("diamond_hoe")) return 132;
        if (name.equals("chicken")) return 133;
        if (name.equals("cooked_chicken")) return 134;
        if (name.equals("coal")) return 135;
        if (name.equals("iron_ingot")) return 136;
        if (name.equals("iron_sword")) return 137;
        if (name.equals("apple")) return 138;
        if (name.equals("rotten_flesh")) return 139;
        if (name.equals("clay_ball")) return 140;
        if (name.equals("iron_nugget")) return 141;
        if (name.equals("raw_iron")) return 142;
        if (name.equals("iron_boots")) return 143;
        if (name.equals("iron_leggings")) return 144;
        if (name.equals("iron_chestplate")) return 145;
        if (name.equals("iron_helmet")) return 146;
        if (name.equals("arrow")) return 147;
        if (name.equals("bow")) return 148;
        if (name.equals("bread")) return 149;
        if (name.equals("wheat")) return 150;
        if (name.equals("seeds")) return 151;
        if (name.equals("flint_and_steel")) return 152;
        if (name.equals("flint")) return 153;
        if (name.equals("brick")) return 154;
        if (name.equals("bone")) return 155;
        if (name.equals("diamond_helmet")) return 156;
        if (name.equals("golden_chestplate") || name.equals("gold_chestplate")) return 160;
        if (name.equals("string")) return 162;
        if (name.equals("nether_quartz")) return 163;
        if (name.equals("lava_bucket")) return 164;
        if (name.equals("golden_apple")) return 165;
        if (name.equals("golden_helmet") || name.equals("gold_helmet")) return 166;
        if (name.equals("golden_leggings") || name.equals("gold_leggings")) return 170;
        if (name.equals("spawn_zombie")) return 171;
        if (name.equals("spawn_skeleton")) return 172;
        if (name.equals("spawn_blaze")) return 173;
        if (name.equals("blaze_rod")) return 174;
        if (name.equals("blaze_powder")) return 175;
        if (name.equals("ender_pearl")) return 176;
        if (name.equals("ender_eye")) return 177;
        if (name.equals("magma_cream")) return 178;
        if (name.equals("golden_boots") || name.equals("gold_boots")) return 180;
        if (name.equals("golden_sword") || name.equals("gold_sword")) return 181;
        if (name.equals("golden_shovel") || name.equals("gold_shovel")) return 182;
        if (name.equals("golden_pickaxe") || name.equals("gold_pickaxe")) return 183;
        if (name.equals("golden_hoe") || name.equals("gold_hoe")) return 184;
        if (name.equals("golden_axe") || name.equals("gold_axe")) return 185;
        if (name.equals("gold_nugget")) return 186;
        if (name.equals("gold_ingot")) return 187;
        if (name.equals("raw_gold")) return 188;
        if (name.equals("spawn_magma")) return 190;
        return 0;
    }

    public static Vector listWorlds() {
        Vector list = new Vector();
        String[] stores = RecordStore.listRecordStores();
        if (stores != null) {
            for (int i = 0; i < stores.length; i++) {
                if (stores[i].startsWith("w_")) list.addElement(stores[i].substring(2));
            }
        }
        return list;
    }

    public static void saveWorld(String name, byte[] blocks) {
        String rsName = "w_" + name;
        try { RecordStore.deleteRecordStore(rsName); } catch (Exception e) {}
        try {
            ByteArrayOutputStream baos = new ByteArrayOutputStream();
            baos.write(0xFE);
            baos.write((W >> 8) & 0xFF);
            baos.write(W & 0xFF);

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

    public static void deleteWorld(String name) {
        try { RecordStore.deleteRecordStore("w_" + name); } catch (Exception e) {}
    }

    public static byte[] loadWorld(String name) {
        try {
            RecordStore rs = RecordStore.openRecordStore("w_" + name, false);
            byte[] packed = rs.getRecord(1);
            rs.closeRecordStore();
            if (packed == null || packed.length < 4) return null;

            if ((packed[0] & 0xFF) == 0xFE) {
                int savedSize = ((packed[1] & 0xFF) << 8) | (packed[2] & 0xFF);
                if (savedSize < 8 || savedSize > 256) savedSize = 16;
                setSize(savedSize);
                byte[] blocks = new byte[W * H * D];
                int pos = 0;
                for (int p = 3; p + 1 < packed.length && pos < blocks.length; p += 2) {
                    int run = packed[p] & 0xFF;
                    byte val = packed[p + 1];
                    for (int k = 0; k < run && pos < blocks.length; k++) blocks[pos++] = val;
                }
                return blocks;
            }

            int savedSize = ((packed[0] & 0xFF) << 8) | (packed[1] & 0xFF);
            if (savedSize < 8 || savedSize > 256) savedSize = 16;
            setSize(savedSize);
            byte[] blocks = new byte[packed.length - 2];
            System.arraycopy(packed, 2, blocks, 0, blocks.length);
            return blocks;
        } catch (Exception e) {
            return null;
        }
    }
}