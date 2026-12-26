import javax.microedition.rms.RecordStore;
import java.util.Random;
import java.util.Hashtable;
import java.io.ByteArrayOutputStream;

public class NetherGen {
    public static int fortressChestX = -1, fortressChestY = -1, fortressChestZ = -1;
    public static int fortressSpawnerX = -1, fortressSpawnerY = -1, fortressSpawnerZ = -1;

    public static byte[] generate(int size, int portalX, int portalY, int portalZ,
                                  boolean portalAxisX, int portalW, int portalH) {
        WorldGen.setSize(size);
        int W = WorldGen.W;
        int H = WorldGen.H;
        int D = WorldGen.D;

        fortressChestX = -1; fortressChestY = -1; fortressChestZ = -1;
        fortressSpawnerX = -1; fortressSpawnerY = -1; fortressSpawnerZ = -1;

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
        spawnOres(blocks, rnd, (byte) 56, 2, 20, Math.max(2, (W * D) / 36), 4);
        spawnOres(blocks, rnd, (byte) 59, 2, 20, Math.max(2, (W * D) / 30), 4);
        spawnOres(blocks, rnd, (byte) 56, 36, H - 3, Math.max(1, (W * D) / 60), 3);
        spawnOres(blocks, rnd, (byte) 59, 36, H - 3, Math.max(1, (W * D) / 50), 4);
        spawnOres(blocks, rnd, (byte) 21, lavaLevel - 1, lavaLevel + 2, Math.max(1, (W * D) / 90), 4);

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
        buildFortress(blocks, rnd, px0, py0, pz0, px1, py1, pz1, pCx, pCz, lavaLevel);

        return blocks;
    }

    private static void buildFortress(byte[] blocks, Random rnd,
                                      int px0, int py0, int pz0, int px1, int py1, int pz1,
                                      int pCx, int pCz, int lavaLevel) {
        int W = WorldGen.W;
        int H = WorldGen.H;
        int D = WorldGen.D;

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

        fortressChestX = chX;
        fortressChestY = chY;
        fortressChestZ = chZ;
        fortressSpawnerX = spX;
        fortressSpawnerY = spY;
        fortressSpawnerZ = spZ;
    }

    private static void spawnOres(byte[] blocks, Random rnd, byte oreId, int minY, int maxY, int veins, int veinSize) {
        int W = WorldGen.W;
        int D = WorldGen.D;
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

    private static byte getBlk(byte[] blocks, int x, int y, int z) {
        if (x < 0 || x >= WorldGen.W || y < 0 || y >= WorldGen.H || z < 0 || z >= WorldGen.D) return 0;
        return blocks[(y * WorldGen.D + z) * WorldGen.W + x];
    }

    private static void setBlk(byte[] blocks, int x, int y, int z, byte id) {
        if (x >= 0 && x < WorldGen.W && y >= 0 && y < WorldGen.H && z >= 0 && z < WorldGen.D) {
            blocks[(y * WorldGen.D + z) * WorldGen.W + x] = id;
        }
    }

    public static void saveNether(String worldName, byte[] blocks) {
        if (blocks == null) return;
        String rsName = "n_" + worldName;
        try { RecordStore.deleteRecordStore(rsName); } catch (Exception e) {}
        try {
            ByteArrayOutputStream baos = new ByteArrayOutputStream();
            baos.write(0xFE);
            baos.write((WorldGen.W >> 8) & 0xFF);
            baos.write(WorldGen.W & 0xFF);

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

    public static void deleteNether(String worldName) {
        try { RecordStore.deleteRecordStore("n_" + worldName); } catch (Exception e) {}
        try { RecordStore.deleteRecordStore("nc_" + worldName); } catch (Exception e) {}
    }

    public static void saveFortressChest(String worldName, int cx, int cy, int cz, int[][] data) {
        if (cx < 0 || cy < 0 || cz < 0 || data == null) return;
        String rsName = "nc_" + worldName;
        try { RecordStore.deleteRecordStore(rsName); } catch (Exception e) {}
        try {
            ByteArrayOutputStream baos = new ByteArrayOutputStream();
            baos.write(0xFC);
            baos.write((cx >> 8) & 0xFF); baos.write(cx & 0xFF);
            baos.write((cy >> 8) & 0xFF); baos.write(cy & 0xFF);
            baos.write((cz >> 8) & 0xFF); baos.write(cz & 0xFF);
            for (int i = 0; i < 35; i++) {
                baos.write(data[0][i] & 0xFF);
                baos.write(data[1][i] & 0xFF);
            }
            byte[] packed = baos.toByteArray();
            RecordStore rs = RecordStore.openRecordStore(rsName, true);
            rs.addRecord(packed, 0, packed.length);
            rs.closeRecordStore();
        } catch (Exception e) {}
    }

    public static int[] loadFortressChest(String worldName, Hashtable targetChests) {
        try {
            RecordStore rs = RecordStore.openRecordStore("nc_" + worldName, false);
            byte[] packed = rs.getRecord(1);
            rs.closeRecordStore();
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
        } catch (Exception e) {
            return null;
        }
    }

    public static byte[] loadNether(String worldName) {
        try {
            RecordStore rs = RecordStore.openRecordStore("n_" + worldName, false);
            byte[] packed = rs.getRecord(1);
            rs.closeRecordStore();
            if (packed == null || packed.length < 4) return null;

            if ((packed[0] & 0xFF) == 0xFE) {
                int savedSize = ((packed[1] & 0xFF) << 8) | (packed[2] & 0xFF);
                if (savedSize != WorldGen.W) return null;
                byte[] blocks = new byte[WorldGen.W * WorldGen.H * WorldGen.D];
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
