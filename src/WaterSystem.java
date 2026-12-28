public class WaterSystem {
    public byte[] liqLvl;
    private int[] queue = new int[512];
    private boolean[] inQueue;
    private int head = 0, tail = 0;
    private static final int[] DXS = {1, -1, 0, 0};
    private static final int[] DZS = {0, 0, 1, -1};
    private int[] slopeBuf = new int[4];
    public boolean solidChanged = false;

    public void init(int totalBlocks) {
        liqLvl = new byte[totalBlocks];
        inQueue = new boolean[totalBlocks];
        head = 0;
        tail = 0;
    }

    public int getLevel(int x, int y, int z) {
        if (liqLvl == null || x < 0 || x >= WorldGen.W || y < 0 || y >= WorldGen.H || z < 0 || z >= WorldGen.D) return 0;
        int idx = (y * WorldGen.D + z) * WorldGen.W + x;
        if (idx < 0 || idx >= liqLvl.length) return 0;
        return liqLvl[idx] & 0xFF;
    }

    public void setLevel(int x, int y, int z, int lvl) {
        if (liqLvl == null || x < 0 || x >= WorldGen.W || y < 0 || y >= WorldGen.H || z < 0 || z >= WorldGen.D) return;
        int idx = (y * WorldGen.D + z) * WorldGen.W + x;
        if (idx < 0 || idx >= liqLvl.length) return;
        liqLvl[idx] = (byte) lvl;
    }

    // Вызывается при любом изменении блока — ставит в очередь саму клетку и её соседей
    public void notifyAround(byte[] blocks, int x, int y, int z) {
        if (liqLvl == null || blocks == null) return;
        enqueue(x, y, z);
        enqueue(x + 1, y, z);
        enqueue(x - 1, y, z);
        enqueue(x, y + 1, z);
        enqueue(x, y - 1, z);
        enqueue(x, y, z + 1);
        enqueue(x, y, z - 1);
    }

    private void enqueue(int x, int y, int z) {
        if (inQueue == null || x < 0 || x >= WorldGen.W || y < 0 || y >= WorldGen.H || z < 0 || z >= WorldGen.D) return;
        int idx = (y * WorldGen.D + z) * WorldGen.W + x;
        if (idx < 0 || idx >= inQueue.length) return;
        if (inQueue[idx]) return;
        int nextTail = tail + 1;
        if (nextTail >= queue.length) nextTail = 0;
        if (nextTail == head) return; // Очередь заполнена
        inQueue[idx] = true;
        queue[tail] = idx;
        tail = nextTail;
    }

    private boolean canReplace(byte b) {
        return b == 0 || (b >= 40 && b <= 44) || b == 46 || b == 47;
    }

    private byte getBlk(byte[] blocks, int x, int y, int z) {
        if (blocks == null || x < 0 || x >= WorldGen.W || y < 0 || y >= WorldGen.H || z < 0 || z >= WorldGen.D) return 29;
        int idx = (y * WorldGen.D + z) * WorldGen.W + x;
        if (idx < 0 || idx >= blocks.length) return 29;
        return blocks[idx];
    }

    private void setBlk(byte[] blocks, int x, int y, int z, byte id) {
        if (blocks == null || x < 0 || x >= WorldGen.W || y < 0 || y >= WorldGen.H || z < 0 || z >= WorldGen.D) return;
        int idx = (y * WorldGen.D + z) * WorldGen.W + x;
        if (idx < 0 || idx >= blocks.length) return;
        blocks[idx] = id;
    }
    private boolean isDownwardFlow(byte[] blocks, int x, int y, int z, byte b) {
        byte below = getBlk(blocks, x, y - 1, z);
        return canReplace(below) || (below == b && getLevel(x, y - 1, z) > 0);
    }

    // Ищет расстояние (1..4 шага) до ближайшего обрыва вниз (y - 1) в заданном направлении
    private int getSlopeDistance(byte[] blocks, int x, int y, int z, byte b, int dir, int dist) {
        int min = 99;
        for (int d = 0; d < 4; d++) {
            // Не разворачиваемся назад в ту сторону, откуда пришли
            if ((dir == 0 && d == 1) || (dir == 1 && d == 0) || (dir == 2 && d == 3) || (dir == 3 && d == 2)) continue;
            int nx = x + DXS[d], nz = z + DZS[d];
            byte nb = getBlk(blocks, nx, y, nz);
            if (!canReplace(nb) && nb != b) continue;
            if (isDownwardFlow(blocks, nx, y, nz, b)) return dist;
            if (dist < 4 && min > dist + 1) {
                int sub = getSlopeDistance(blocks, nx, y, nz, b, d, dist + 1);
                if (sub < min) min = sub;
            }
        }
        return min;
    }

    public void tick(byte[] blocks, boolean moveLava) {
        if (liqLvl == null || blocks == null || inQueue == null || head == tail) return;
        int qLen = queue.length;
        int count = (tail - head + qLen) % qLen;
        int W = WorldGen.W;
        int D = WorldGen.D;
        int strideY = W * D;

        for (int step = 0; step < count; step++) {
            int idx = queue[head];
            head++;
            if (head >= qLen) head = 0;
            if (idx < 0 || idx >= inQueue.length) continue;
            inQueue[idx] = false;

            int y = idx / strideY;
            int rem = idx - y * strideY;
            int z = rem / W;
            int x = rem - z * W;

            byte b = getBlk(blocks, x, y, z);
            if (b != 18 && b != 32) continue;
            if (b == 32 && !moveLava) {
                enqueue(x, y, z); // Ждём следующего такта лавы
                continue;
            }

            int lvl = getLevel(x, y, z);
            int maxSpread = (b == 18) ? 7 : 4;

            // 1. Проверка реакций при касании воды и лавы
            boolean reacted = false;
            for (int d = 0; d < 4; d++) {
                int nx = x + DXS[d], nz = z + DZS[d];
                byte nb = getBlk(blocks, nx, y, nz);
                int nlvl = getLevel(nx, y, nz);
                if (b == 18 && nb == 32) {
                    setBlk(blocks, nx, y, nz, (byte) (nlvl == 0 ? 30 : (lvl == 0 ? 3 : 12)));
                    setLevel(nx, y, nz, 0);
                    notifyAround(blocks, nx, y, nz);
                    solidChanged = true;
                    reacted = true;
                } else if (b == 32 && nb == 18) {
                    setBlk(blocks, x, y, z, (byte) (lvl == 0 ? 30 : (nlvl == 0 ? 3 : 12)));
                    setLevel(x, y, z, 0);
                    notifyAround(blocks, x, y, z);
                    solidChanged = true;
                    reacted = true;
                    break;
                }
            }
            if (reacted && getBlk(blocks, x, y, z) != b) continue;

            if (b == 18 && getBlk(blocks, x, y - 1, z) == 32) {
                int belowLvl = getLevel(x, y - 1, z);
                setBlk(blocks, x, y - 1, z, (byte) (belowLvl == 0 ? 30 : 12));
                setLevel(x, y - 1, z, 0);
                notifyAround(blocks, x, y - 1, z);
                solidChanged = true;
            }

            // 2. Бесконечный источник воды (2+ стоячих соседа на одном уровне Y + опора снизу)
            if (b == 18 && lvl > 0 && !canReplace(getBlk(blocks, x, y - 1, z))) {
                int srcNeighbors = 0;
                for (int d = 0; d < 4; d++) {
                    if (getBlk(blocks, x + DXS[d], y, z + DZS[d]) == 18 && getLevel(x + DXS[d], y, z + DZS[d]) == 0) {
                        srcNeighbors++;
                    }
                }
                if (srcNeighbors >= 2) {
                    lvl = 0;
                    setLevel(x, y, z, 0);
                    notifyAround(blocks, x, y, z);
                }
            }

            // 3. Проверка подпитки и высыхания для текучей жидкости (lvl > 0)
            if (lvl > 0) {
                boolean fedAbove = (getBlk(blocks, x, y + 1, z) == b);
                int minNeighbor = 99;
                for (int d = 0; d < 4; d++) {
                    if (getBlk(blocks, x + DXS[d], y, z + DZS[d]) == b) {
                        int nl = getLevel(x + DXS[d], y, z + DZS[d]);
                        if (nl < minNeighbor) minNeighbor = nl;
                    }
                }
                int expectedLvl = fedAbove ? 1 : (minNeighbor + 1);
                if (expectedLvl > maxSpread) {
                    setBlk(blocks, x, y, z, (byte) 0);
                    setLevel(x, y, z, 0);
                    notifyAround(blocks, x, y, z);
                    continue;
                } else if (expectedLvl != lvl) {
                    lvl = expectedLvl;
                    setLevel(x, y, z, lvl);
                    notifyAround(blocks, x, y, z);
                }
            }

            // 4. Падение вниз или стремление к ближайшему спуску вниз (y - 1)
            byte below = getBlk(blocks, x, y - 1, z);
            if (canReplace(below)) {
                setBlk(blocks, x, y - 1, z, b);
                setLevel(x, y - 1, z, 1);
                notifyAround(blocks, x, y - 1, z);
            } else if ((below != b || getLevel(x, y - 1, z) == 0) && lvl < maxSpread) {
                int minSlope = 99;
                for (int d = 0; d < 4; d++) {
                    int nx = x + DXS[d], nz = z + DZS[d];
                    byte nb = getBlk(blocks, nx, y, nz);
                    if (!canReplace(nb) && nb != b) {
                        slopeBuf[d] = 99;
                    } else if (isDownwardFlow(blocks, nx, y, nz, b)) {
                        slopeBuf[d] = 0;
                    } else {
                        slopeBuf[d] = getSlopeDistance(blocks, nx, y, nz, b, d, 1);
                    }
                    if (slopeBuf[d] < minSlope) minSlope = slopeBuf[d];
                }

                for (int d = 0; d < 4; d++) {
                    if (minSlope < 99 && slopeBuf[d] > minSlope) continue; // Течём только к ближайшему спуску!
                    int nx = x + DXS[d], nz = z + DZS[d];
                    if (canReplace(getBlk(blocks, nx, y, nz))) {
                        setBlk(blocks, nx, y, nz, b);
                        setLevel(nx, y, nz, lvl + 1);
                        notifyAround(blocks, nx, y, nz);
                    }
                }
            }
        }
    }
}