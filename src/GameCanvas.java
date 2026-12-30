import javax.microedition.lcdui.*;
import java.util.Vector;
import java.util.Random;
import java.util.Hashtable;

public class GameCanvas extends Canvas implements Runnable {
    private static final int ST_MENU = 0, ST_SETTINGS = 1, ST_WORLDS = 2;
    private static final int ST_CREATE = 3, ST_GAME = 4, ST_PAUSE = 5;
    private static final int ST_INV = 6, ST_DEL_WORLD = 7, ST_CHEATS = 8, ST_CHAT = 9;
    private static final int ST_WORKBENCH = 10, ST_FURNACE = 11, ST_CHEST = 12, ST_DEAD = 13;
    private static final int ST_GAMERULES = 14;

    private static final int INP_RENDER = 1, INP_WNAME = 2, INP_PATTERN = 3;
    private static final int INP_TIME = 4, INP_CHAT = 5, INP_LOD = 6, INP_WSIZE = 7, INP_ENTITYCOUNT = 8, INP_HUD_SIZE = 9;

    private static final int DROP_HOLD_MAX = 12;
    private static final float PI = 3.1416f, HALF_PI = 1.5708f;

    // Битовая маска нестакаемых предметов (ID 101..191)
    private static final byte[] NON_STACK = {
        (byte)0xFC, (byte)0xFC, (byte)0xDE, (byte)0xDE, (byte)0x10, (byte)0xBC,
        (byte)0x88, (byte)0x88, (byte)0x22, (byte)0x80, (byte)0x1F, (byte)0x00
    };

    private static final short[] CRAFT_SINGLE = { 4,13,4, 6,15,4, 17,136,9, 24,130,9, 136,141,9, 187,186,9, 174,175,2 };
    private static final short[] CRAFT_QUAD = { 14,27,1, 27,28,4, 154,22,1, 140,23,1, 163,60,1 };
    private static final short[] CRAFT_ARMORS = {
        136, 146, 145, 144, 143,
        130, 156, 108, 107, 116,
        187, 166, 160, 170, 180
    };
    private static final short[] CRAFT_TOOLS = {
        0,   111, 103, 112, 104, 120,
        12,  127, 119, 118, 128, 126,
        136, 121, 105, 129, 113, 137,
        130, 123, 131, 124, 132, 115,
        187, 183, 185, 182, 184, 181
    };
    private static final short[] ARMOR_IDS = {
        146, 156, 166,
        145, 108, 160,
        144, 107, 170,
        143, 116, 180
    };
    private static final short[] DUNGEON_LOOT = {
        136,1,5, 187,1,4, 130,1,2, 149,1,3, 162,1,6, 155,1,5,
        147,2,8, 135,2,7, 150,1,5, 151,1,4, 47,2,8,  139,1,5,
        138,1,3, 165,1,1, 148,1,1, 114,1,1, 152,1,1, 137,1,1,
        146,1,1, 166,1,1, 176,1,2, 12,4,16, 14,2,8
    };
    private static final byte[] DIRS_6 = { 1,0,0, -1,0,0, 0,0,1, 0,0,-1, 0,1,0, 0,-1,0 };

    private MainMidlet midlet;
    private Renderer3D renderer;
    private MenuUI chat = new MenuUI();
    private Random rnd = new Random();
    public volatile boolean running = true;
    private int state = ST_MENU;
    private boolean settingsFromPause = false;
    private int liquidTickCounter = 0;

    public boolean showFps = true;
    public int resScale = 25;
    public int hudSize = 100;
    public int renderDist = 5;
    public int lodDist = 8;
    public boolean camTapMode = false;
    public boolean cheatsEnabled = false;
    private int settingsIdx = 0, cheatsIdx = 0, gameruleIdx = 0;
    private boolean inWorldSession = false;

    private int fpsCounter = 0, currentFps = 0;
    private long lastFpsTime = 0;

    private int menuIdx = 0, pauseIdx = 0;
    private Vector worlds = new Vector();
    private int worldIdx = 0;
    private String currentWorldName = "World1";
    private String lastSaveError = null;

    private int createIdx = 0, templateType = 0;
    private int newWorldSize = 16;
    public boolean isCreative = true;
    private String newWorldName = "World1";
    private String customPattern = WorldGen.FLAT_PATTERN;

    private byte[] blocks, overworldBlocks, netherBlocks, endBlocks;
    private int[] overworldRot, netherRot, endRot;
    private int overworldSize = 16;
    private int endSize = WorldGen.END_DEFAULT_MIN_SIZE;
    private boolean inNether = false, inEnd = false;
    private boolean endNeedsCrystalScan = false, endDragonDefeated = false;
    private long lastDragonHealTime = 0L;
    private boolean endReturnFromNether = false;
    private float endReturnX = -1f, endReturnY = -1f, endReturnZ = -1f;
    private boolean portalUpdating = false, portalCooldown = false;
    private int portalTicks = 0, activePortalType = 0;
    private int netherChestX = -1, netherChestY = -1, netherChestZ = -1;
    private int dungeonChest1X = -1, dungeonChest1Y = -1, dungeonChest1Z = -1;
    private int dungeonChest2X = -1, dungeonChest2Y = -1, dungeonChest2Z = -1;
    private int[] roofHeight;
    private Vector overworldDrops = new Vector(), netherDrops = new Vector(), endDrops = new Vector();
    private Vector overworldMobs = new Vector(), netherMobs = new Vector(), endMobs = new Vector();
    private Vector overworldArrows = new Vector(), netherArrows = new Vector(), endArrows = new Vector();
    private Vector overworldSpawners = new Vector(), netherSpawners = new Vector(), endSpawners = new Vector();
    private Vector drops = overworldDrops, mobs = overworldMobs, arrows = overworldArrows, spawners = overworldSpawners;

    public int maxEntities = 20;
    public boolean keepInventory = false;
    public int worldTime = 1000;

    private float px = 8.5f, py = 25.0f, pz = 8.5f;
    private float vy = 0f, yaw = 0f, pitch = 0.2f;
    private boolean onGround = false, crouching = false, isFlying = false;
    private long lastJumpPressTime = 0;

    private int hp = 20, hunger = 20;
    private int hungerTicks = 0, regenTicks = 0, burnTicks = 0, hazardTick = 0;

    private int[] invItem = new int[30], invCount = new int[30], armorItem = new int[4];
    private int selectedSlot = 0, menuSlot = 5;
    private int invTab = 0, invCursor = 0, heldSlot = -1;
    private boolean invOkHeld = false;
    private int dropHoldTicks = 0;

    private int[] craftItem = new int[4], craftCount = new int[4];
    private int craftOutItem = 0, craftOutCount = 0;
    private int[] wbItem = new int[9], wbCount = new int[9];
    private int wbOutItem = 0, wbOutCount = 0, wbCursor = 0;

    private int[] chestItem = new int[35], chestCount = new int[35];
    private int chestCursor = 0;
    private Hashtable overworldChests = new Hashtable(), netherChests = new Hashtable(), endChests = new Hashtable();
    private Hashtable chestStorage = overworldChests;

    private int furnX = -1, furnY = -1, furnZ = -1;
    private int furnInItem = 0, furnInCount = 0, furnFuelItem = 0, furnFuelCount = 0, furnOutItem = 0, furnOutCount = 0;
    private int furnBurnTicks = 0, furnBurnMax = 0, furnCookTicks = 0, furnCookMax = 100, furnCursor = 0;

    private int hitX = -1, hitY = -1, hitZ = -1, placeX = -1, placeY = -1, placeZ = -1;
    private int targetX = -1, targetY = -1, targetZ = -1;
    private int breakTicks = 0, breakMaxTicks = 0;

    private boolean kUp, kDown, kLeft, kRight;
    private boolean k1, k2, k4, k5, k6, k8, k0;

    private static void click() { SoundManager.play(SoundManager.SND_CLICK); }
    private static int fl(float v) { return (int) Math.floor(v); }
    private static float clampF(float v, float lo, float hi) { return v < lo ? lo : (v > hi ? hi : v); }
    private static String posKey(int x, int y, int z) { return x + "," + y + "," + z; }

    private int ga(int keyCode) {
        try { return getGameAction(keyCode); } catch (Exception e) { return 0; }
    }

    private static void dec(int[] it, int[] cnt, int i) {
        cnt[i]--;
        if (cnt[i] <= 0) { cnt[i] = 0; it[i] = 0; }
    }

    private void decSlot(int slot) { dec(invItem, invCount, slot); }

    private int nav(int cur, int n, int act) {
        if (act == UP) { click(); return (cur + n - 1) % n; }
        if (act == DOWN) { click(); return (cur + 1) % n; }
        return cur;
    }

    private static int parseRange(String s, int lo, int hi, int cur) {
        try {
            int v = Integer.parseInt(s);
            return (v >= lo && v <= hi) ? v : cur;
        } catch (Exception e) {
            return cur;
        }
    }

    private static boolean isFurnace(byte b) { return b == 8 || b == 20 || (b >= 70 && b <= 72) || (b >= 33 && b <= 36); }
    private static boolean isChest(byte b) { return b == 19 || (b >= 37 && b <= 39) || b == 73; }
    private static boolean isPlank(int id) { return id == 13 || id == 15; }
    private static boolean isSword(int h) { return h == 115 || h == 137 || h == 126 || h == 120 || h == 181; }
    private static boolean isWood(byte id) {
        return id == 4 || id == 6 || id == 13 || id == 15 || id == 16 || id == 19 ||
               (id >= 37 && id <= 39) || id == 73 || id == 49 || id == 50 || id == 52;
    }

    private static int pickTier(int h) {
        switch (h) {
            case 111: case 183: return 1;
            case 127: return 2;
            case 121: return 3;
            case 123: return 4;
            default: return 0;
        }
    }

    private void resetSessionVars(boolean cooldown) {
        vy = 0f;
        portalTicks = 0;
        activePortalType = 0;
        portalCooldown = cooldown;
        breakTicks = 0;
        targetX = -1;
        burnTicks = 0;
        SoundManager.resetState();
    }

    private void resetPlayerPosToCenter() {
        int cx = WorldGen.W / 2, cz = WorldGen.D / 2;
        px = cx + 0.5f;
        pz = cz + 0.5f;
        py = findSafeSpawnY(cx, cz);
    }

    private void openChestAt(int x, int y, int z) {
        String key = posKey(x, y, z);
        int[][] data = (int[][]) chestStorage.get(key);
        if (data == null) {
            data = new int[2][35];
            chestStorage.put(key, data);
        }
        chestItem = data[0];
        chestCount = data[1];
        chestCursor = 0;
        menuSlot = 5 + selectedSlot;
        state = ST_CHEST;
    }

    public GameCanvas(MainMidlet m) {
        this.midlet = m;
        this.renderer = new Renderer3D();
        MenuUI.bgTile = this.renderer.menuBgTile;
        MenuUI.loadLanguage();
        setFullScreenMode(true);
    }

    protected void hideNotify() {
        if (SoundManager.ENABLE_SOUND) SoundManager.stop();
    }

    public void setGameMode(boolean creative) {
        this.isCreative = creative;
        if (!creative) isFlying = false;
    }

    public void onTextResult(int target, String text) {
        if (text == null) return;
        String tr = text.trim();
        switch (target) {
            case INP_RENDER: renderDist = parseRange(tr, 2, 256, renderDist); break;
            case INP_LOD: lodDist = parseRange(tr, 2, 256, lodDist); break;
            case INP_WSIZE: newWorldSize = parseRange(tr, 8, 256, newWorldSize); break;
            case INP_WNAME: if (tr.length() > 0) newWorldName = tr; break;
            case INP_PATTERN: if (tr.length() > 0) customPattern = tr; break;
            case INP_TIME:
                try { int t = Integer.parseInt(tr); if (t >= 0) { worldTime = t % 24001; renderer.forceLightUpdate(); } } catch (Exception e) {}
                break;
            case INP_ENTITYCOUNT:
                int v = MenuUI.parseClamped(tr, 2, 256, -1);
                if (v != -1) { maxEntities = v; savePlayerState(); }
                break;
            case INP_HUD_SIZE:
                hudSize = MenuUI.parseClamped(tr, 50, 300, hudSize);
                break;
            case INP_CHAT:
                chat.chatDraft = text;
                chat.chatSugIdx = 0;
                break;
        }
    }

    private void initInventoryForMode() {
        for (int i = 0; i < 30; i++) { invItem[i] = 0; invCount[i] = 0; }
        for (int i = 0; i < 4; i++) armorItem[i] = 0;
        hp = 20; hunger = 20; isFlying = false; burnTicks = 0;
        if (isCreative) {
            for (int i = 0; i < 19; i++) { invItem[i] = i + 1; invCount[i] = 64; }
            for (int i = 0; i < 5; i++) { invItem[25 + i] = i + 1; invCount[25 + i] = 64; }
        }
        selectedSlot = 0;
        menuSlot = 5;
        drops.removeAllElements();
        arrows.removeAllElements();
        chestStorage.clear();
    }

    private void resetDimensionState() {
        inNether = false;
        inEnd = false;
        endNeedsCrystalScan = false;
        endDragonDefeated = false;
        lastDragonHealTime = 0L;
        endReturnFromNether = false;
        endReturnX = -1f; endReturnY = -1f; endReturnZ = -1f;
        portalUpdating = false;
        portalTicks = 0;
        activePortalType = 0;
        portalCooldown = false;
        netherChestX = -1; netherChestY = -1; netherChestZ = -1;
        dungeonChest1X = -1; dungeonChest1Y = -1; dungeonChest1Z = -1;
        dungeonChest2X = -1; dungeonChest2Y = -1; dungeonChest2Z = -1;
        overworldDrops.removeAllElements(); netherDrops.removeAllElements(); endDrops.removeAllElements();
        overworldMobs.removeAllElements(); netherMobs.removeAllElements(); endMobs.removeAllElements();
        overworldArrows.removeAllElements(); netherArrows.removeAllElements(); endArrows.removeAllElements();
        overworldSpawners.removeAllElements(); netherSpawners.removeAllElements(); endSpawners.removeAllElements();
        overworldChests.clear(); netherChests.clear(); endChests.clear();
        overworldRot = null; netherRot = null; endRot = null;
        selectDimensionRefs(0);
    }

    private void selectDimensionRefs(int dim) {
        if (dim == 1) {
            drops = netherDrops; mobs = netherMobs; arrows = netherArrows; spawners = netherSpawners; chestStorage = netherChests;
        } else if (dim == 2) {
            drops = endDrops; mobs = endMobs; arrows = endArrows; spawners = endSpawners; chestStorage = endChests;
        } else {
            drops = overworldDrops; mobs = overworldMobs; arrows = overworldArrows; spawners = overworldSpawners; chestStorage = overworldChests;
        }
    }

    public void savePlayerState() {
        if (!inWorldSession || currentWorldName == null) return;
        WorldGen.savePlayerData(currentWorldName, invItem, invCount, armorItem, selectedSlot, keepInventory, maxEntities);
    }

    public synchronized boolean saveWorldState() {
        if (!inWorldSession || currentWorldName == null) return true;
        if (inEnd) { endBlocks = blocks; endRot = WorldGen.extractRotations(blocks); }
        else if (inNether) { netherBlocks = blocks; netherRot = WorldGen.extractRotations(blocks); }
        else { overworldBlocks = blocks; overworldRot = WorldGen.extractRotations(blocks); }

        int savedActiveSize = WorldGen.W;
        boolean ok = true;
        String err = null;
        try {
            WorldGen.setSize(overworldSize);
            if (overworldBlocks != null) {
                if (!WorldGen.saveWorld(currentWorldName, overworldBlocks, overworldSize)) { ok = false; err = WorldGen.lastError; }
                if (dungeonChest1X != -1 || dungeonChest2X != -1) {
                    int[][] d1 = (dungeonChest1X != -1) ? (int[][]) overworldChests.get(posKey(dungeonChest1X, dungeonChest1Y, dungeonChest1Z)) : null;
                    int[][] d2 = (dungeonChest2X != -1) ? (int[][]) overworldChests.get(posKey(dungeonChest2X, dungeonChest2Y, dungeonChest2Z)) : null;
                    if (!WorldGen.saveDungeonChests(currentWorldName,
                        dungeonChest1X, dungeonChest1Y, dungeonChest1Z, d1,
                        dungeonChest2X, dungeonChest2Y, dungeonChest2Z, d2)) {
                        ok = false; if (err == null) err = WorldGen.lastError;
                    }
                }
            }
            if (netherBlocks != null) {
                if (!WorldGen.saveNether(currentWorldName, netherBlocks, overworldSize)) { ok = false; if (err == null) err = WorldGen.lastError; }
                if (netherChestX != -1) {
                    int[][] fcData = (int[][]) netherChests.get(posKey(netherChestX, netherChestY, netherChestZ));
                    if (fcData != null && !WorldGen.saveFortressChest(currentWorldName, netherChestX, netherChestY, netherChestZ, fcData)) {
                        ok = false; if (err == null) err = WorldGen.lastError;
                    }
                }
            }
            if (endBlocks != null && !WorldGen.saveEnd(currentWorldName, endBlocks, endSize)) {
                ok = false; if (err == null) err = WorldGen.lastError;
            }
            if (!WorldGen.saveBlockRotations(currentWorldName, overworldRot, netherRot, endRot)) {
                ok = false; if (err == null) err = WorldGen.lastError;
            }
            if (!WorldGen.savePlayerData(currentWorldName, invItem, invCount, armorItem, selectedSlot, keepInventory, maxEntities)) {
                ok = false; if (err == null) err = WorldGen.lastError;
            }
        } catch (Throwable t) {
            ok = false;
            err = WorldGen.formatRmsError(t, overworldBlocks != null ? overworldBlocks.length : 0, null);
        } finally {
            WorldGen.setSize(savedActiveSize);
        }
        lastSaveError = ok ? null : (err != null ? err : MenuUI.tr("Не удалось сохранить мир", "Failed to save world"));
        return ok;
    }

    private boolean tryPutRange(int start, int end, int step, int itemId, int maxS, boolean stackPass) {
        for (int i = start; i != end; i += step) {
            if (stackPass) {
                if (invItem[i] == itemId && invCount[i] < maxS) { invCount[i]++; return true; }
            } else {
                if (invItem[i] == 0 || invCount[i] <= 0) { invItem[i] = itemId; invCount[i] = 1; return true; }
            }
        }
        return false;
    }

    public boolean addItemToInventory(int itemId) {
        if (itemId <= 0) return false;
        int maxS = getMaxStack(itemId);
        if (maxS > 1) {
            if (tryPutRange(25, 30, 1, itemId, maxS, true) ||
                tryPutRange(20, 25, 1, itemId, maxS, true) ||
                tryPutRange(19, -1, -1, itemId, maxS, true)) return true;
        }
        return tryPutRange(25, 30, 1, itemId, maxS, false) ||
               tryPutRange(20, 25, 1, itemId, maxS, false) ||
               tryPutRange(19, -1, -1, itemId, maxS, false);
    }

    private void spawnDeathDrop(int itemId, int count) {
        if (itemId <= 0 || count <= 0) return;
        Mob d = Mob.createDrop(itemId, px, py + 0.6f, pz,
            (rnd.nextFloat() - 0.5f) * 0.22f, 0.14f + rnd.nextFloat() * 0.08f, (rnd.nextFloat() - 0.5f) * 0.22f);
        d.count = count;
        d.isDeathDrop = true;
        drops.addElement(d);
    }

    private void dropAllInventoryItems() {
        returnGridItems(craftItem, craftCount);
        returnGridItems(wbItem, wbCount);
        for (int i = 0; i < 30; i++) {
            if (invItem[i] > 0 && invCount[i] > 0) {
                spawnDeathDrop(invItem[i], invCount[i]);
                invItem[i] = 0; invCount[i] = 0;
            }
        }
        for (int i = 0; i < 4; i++) {
            if (armorItem[i] > 0) { spawnDeathDrop(armorItem[i], 1); armorItem[i] = 0; }
        }
        heldSlot = -1;
    }

    private void dropItemFromSlot(int slot) {
        int id = invItem[slot];
        if (id <= 0 || invCount[slot] <= 0) return;
        decSlot(slot);
        float sin = (float) Math.sin(yaw), cos = (float) Math.cos(yaw);
        drops.addElement(Mob.createDrop(id, px + sin * 0.7f, py + getEyeHeight() - 0.2f, pz + cos * 0.7f, sin * 0.18f, 0.12f, cos * 0.18f));
    }

    private int getMaxStack(int id) {
        if (id >= 101 && id <= 191) {
            int k = id - 101;
            if (((NON_STACK[k >> 3] >> (k & 7)) & 1) != 0) return 1;
        }
        return 64;
    }

    private boolean isInLoadedZoneAt(float x, float z, float refX, float refZ) {
        float dx = x - refX, dz = z - refZ;
        return dx * dx + dz * dz <= renderDist * renderDist;
    }

    private boolean isInLoadedZone(float x, float z) { return isInLoadedZoneAt(x, z, px, pz); }

    private int countInLoaded(Vector list, float refX, float refZ) {
        int loadedRSq = renderDist * renderDist, count = 0;
        for (int i = list.size() - 1; i >= 0; i--) {
            Mob m = (Mob) list.elementAt(i);
            float dx = m.x - refX, dz = m.z - refZ;
            if (dx * dx + dz * dz <= loadedRSq) count++;
        }
        return count;
    }

    private int countMobsInLoadedZoneAt(float refX, float refZ) { return countInLoaded(mobs, refX, refZ); }
    private int countMobsInLoadedZone() { return countInLoaded(mobs, px, pz); }
    private int countArrowsInLoadedZone() { return countInLoaded(arrows, px, pz); }

    private void spawnInitialMobs() {
        mobs.removeAllElements();
        int cx = WorldGen.W / 2, cz = WorldGen.D / 2;
        int count = Math.min(Math.max(64, maxEntities), Math.max(6, (WorldGen.W * WorldGen.D) / 80));
        float refX = cx + 0.5f, refZ = cz + 0.5f;
        int loadedAtSpawn = 0;
        for (int i = 0; i < count; i++) {
            int mx = (i < 2) ? (cx + (i == 0 ? 3 : -3)) : (2 + rnd.nextInt(Math.max(1, WorldGen.W - 4)));
            int mz = (i < 2) ? (cz + 3) : (2 + rnd.nextInt(Math.max(1, WorldGen.D - 4)));
            float fx = mx + 0.5f, fz = mz + 0.5f;
            boolean nearSpawn = isInLoadedZoneAt(fx, fz, refX, refZ);
            if ((nearSpawn && loadedAtSpawn >= maxEntities) || countMobsInLoadedZoneAt(fx, fz) >= maxEntities) continue;
            mobs.addElement(new Mob((i % 2 == 0) ? Mob.TYPE_CHICKEN : Mob.TYPE_PIG, fx, findGroundY(mx, mz), fz));
            if (nearSpawn) loadedAtSpawn++;
        }
    }

    public int summonMobs(int mobType, int count) {
        if (count < 1) count = 1;
        if (count > 64) count = 64;
        float sin = (float) Math.sin(yaw), cos = (float) Math.cos(yaw);
        int baseY = fl(py + 0.1f), loadedMobs = countMobsInLoadedZone(), spawned = 0;
        for (int i = 0; i < count && loadedMobs < maxEntities; i++) {
            float ox = (count == 1) ? 0f : (rnd.nextFloat() - 0.5f) * 2.0f;
            float oz = (count == 1) ? 0f : (rnd.nextFloat() - 0.5f) * 2.0f;
            float fx = clampF(px + sin * 2.5f + ox, 1.2f, WorldGen.W - 1.2f);
            float fz = clampF(pz + cos * 2.5f + oz, 1.2f, WorldGen.D - 1.2f);
            int mx = fl(fx), mz = fl(fz);
            float my = (baseY >= 1 && baseY < WorldGen.H - 2 && isPassableBlock(getBlock(mx, baseY, mz)) &&
                        isPassableBlock(getBlock(mx, baseY + 1, mz))) ? (baseY + 0.05f) : findGroundY(mx, mz);
            if (mobType == Mob.TYPE_CRYSTAL) { fx = mx + 0.5f; fz = mz + 0.5f; my = fl(my); }
            else if (mobType == Mob.TYPE_DRAGON) { my = Math.min(WorldGen.H - 4, my + 3.0f); }
            mobs.addElement(new Mob(mobType, fx, my, fz));
            loadedMobs++;
            spawned++;
        }
        return spawned;
    }

    private float findGroundY(int sx, int sz) {
        if (sx < 0) sx = 0; if (sx >= WorldGen.W) sx = WorldGen.W - 1;
        if (sz < 0) sz = 0; if (sz >= WorldGen.D) sz = WorldGen.D - 1;
        for (int y = WorldGen.H - 1; y >= 0; y--) {
            byte b = getBlock(sx, y, sz);
            if (!Renderer3D.isTransparentOrSpecial(b) && b != 4 && b != 5 && b != 6 && b != 7) return y + 1.05f;
        }
        return 20.0f;
    }

    private void checkCraftingGrid(int[] g, int[] cnt, int w, boolean isWb) {
        int nonEmpty = 0, singleItem = 0, planks = 0, cobble = 0, iron = 0, nugget = 0, diamond = 0, gold = 0, goldNug = 0;
        for (int i = 0; i < w * w; i++) {
            int it = g[i];
            if (it > 0 && cnt[i] > 0) {
                nonEmpty++; singleItem = it;
                if (isPlank(it)) planks++;
                else if (it == 12) cobble++;
                else if (it == 136) iron++;
                else if (it == 141) nugget++;
                else if (it == 130) diamond++;
                else if (it == 187) gold++;
                else if (it == 186) goldNug++;
            }
        }
        int outId = 0, outCnt = 0;
        if (nonEmpty == 1) {
            for (int i = 0; i < CRAFT_SINGLE.length; i += 3) {
                if (singleItem == CRAFT_SINGLE[i]) { outId = CRAFT_SINGLE[i + 1]; outCnt = CRAFT_SINGLE[i + 2]; break; }
            }
        } else if (nonEmpty == 2 && planks == 2) {
            if (w == 2 && ((isPlank(g[0]) && isPlank(g[2])) || (isPlank(g[1]) && isPlank(g[3])))) { outId = 101; outCnt = 4; }
            else if (w == 3) {
                for (int c = 0; c < 3; c++)
                    if ((isPlank(g[c]) && isPlank(g[c + 3])) || (isPlank(g[c + 3]) && isPlank(g[c + 6]))) { outId = 101; outCnt = 4; }
            }
        } else if (nonEmpty == 4 && planks == 4) {
            if (w == 2) { outId = 16; outCnt = 1; }
            else {
                for (int o = 0; o < 4; o++) {
                    int p = o + (o >> 1); // 0, 1, 3, 4
                    if (isPlank(g[p]) && isPlank(g[p + 1]) && isPlank(g[p + 3]) && isPlank(g[p + 4])) { outId = 16; outCnt = 1; break; }
                }
            }
        } else if (nonEmpty == 4 && w == 2) {
            for (int i = 0; i < CRAFT_QUAD.length; i += 3) {
                if (singleItem == CRAFT_QUAD[i]) { outId = CRAFT_QUAD[i + 1]; outCnt = CRAFT_QUAD[i + 2]; break; }
            }
        } else if (nonEmpty == 2 && ((g[0] == 135 || g[0] == 122) && g[2] == 101 && w == 2)) {
            outId = 47; outCnt = 4;
        } else if (nonEmpty == 2 && ((g[0] == 136 && g[1] == 153) || (g[0] == 153 && g[1] == 136))) {
            outId = 152; outCnt = 1;
        } else if (nonEmpty == 2 && ((g[0] == 176 && g[1] == 175) || (g[0] == 175 && g[1] == 176))) {
            outId = 177; outCnt = 1;
        } else if (w == 3) {
            if (nonEmpty == 9 && iron == 9) { outId = 17; outCnt = 1; }
            else if (nonEmpty == 9 && diamond == 9) { outId = 24; outCnt = 1; }
            else if (nonEmpty == 9 && nugget == 9) { outId = 136; outCnt = 1; }
            else if (nonEmpty == 9 && goldNug == 9) { outId = 187; outCnt = 1; }
            else if (nonEmpty == 9 && goldNug == 8 && g[4] == 138) { outId = 165; outCnt = 1; }
            else if (nonEmpty == 8 && cobble == 8 && g[4] == 0) { outId = 8; outCnt = 1; }
            else if (nonEmpty == 8 && planks == 8 && g[4] == 0) { outId = 19; outCnt = 1; }
            else if (nonEmpty == 3 && g[3] == 150 && g[4] == 150 && g[5] == 150) { outId = 149; outCnt = 1; }
            else if (nonEmpty == 6 && planks == 6 && isPlank(g[0]) && isPlank(g[1]) && isPlank(g[3]) && isPlank(g[4]) && isPlank(g[6]) && isPlank(g[7])) { outId = 49; outCnt = 1; }
            else if (nonEmpty == 7 && g[0] == 101 && g[2] == 101 && g[3] == 101 && g[4] == 101 && g[5] == 101 && g[6] == 101 && g[8] == 101) { outId = 50; outCnt = 3; }
            else if (nonEmpty == 3 && iron == 3 && g[3] == 136 && g[5] == 136 && g[7] == 136) { outId = 114; outCnt = 1; }
            else if (nonEmpty == 6 && g[1] == 101 && g[3] == 101 && g[7] == 101 && g[2] == 162 && g[5] == 162 && g[8] == 162) { outId = 148; outCnt = 1; }
            else if (nonEmpty == 3 && g[1] == 153 && g[4] == 101 && g[7] == 109) { outId = 147; outCnt = 4; }
            else {
                for (int i = 0; i < CRAFT_ARMORS.length && outId == 0; i += 5) {
                    int m = CRAFT_ARMORS[i];
                    int mc = (m == 136) ? iron : (m == 130 ? diamond : gold);
                    if (nonEmpty == 5 && mc == 5 && g[0] == m && g[1] == m && g[2] == m && g[3] == m && g[5] == m) outId = CRAFT_ARMORS[i + 1];
                    else if (nonEmpty == 8 && mc == 8 && g[1] == 0) outId = CRAFT_ARMORS[i + 2];
                    else if (nonEmpty == 7 && mc == 7 && g[4] == 0 && g[7] == 0) outId = CRAFT_ARMORS[i + 3];
                    else if (nonEmpty == 4 && mc == 4 && g[3] == m && g[5] == m && g[6] == m && g[8] == m) outId = CRAFT_ARMORS[i + 4];
                }
                if (outId == 0 && g[7] == 101) {
                    for (int i = 0; i < CRAFT_TOOLS.length && outId == 0; i += 6) {
                        int m = CRAFT_TOOLS[i];
                        boolean m0 = (m == 0) ? isPlank(g[0]) : g[0] == m;
                        boolean m1 = (m == 0) ? isPlank(g[1]) : g[1] == m;
                        boolean m2 = (m == 0) ? isPlank(g[2]) : g[2] == m;
                        boolean m3 = (m == 0) ? isPlank(g[3]) : g[3] == m;
                        boolean m4 = (m == 0) ? isPlank(g[4]) : g[4] == m;
                        if (g[4] == 101) {
                            if (nonEmpty == 5 && m0 && m1 && m2) outId = CRAFT_TOOLS[i + 1];
                            else if (nonEmpty == 5 && m0 && m1 && m3) outId = CRAFT_TOOLS[i + 2];
                            else if (nonEmpty == 3 && m1) outId = CRAFT_TOOLS[i + 3];
                            else if (nonEmpty == 4 && m0 && m1) outId = CRAFT_TOOLS[i + 4];
                        } else if (nonEmpty == 3 && m1 && m4) {
                            outId = CRAFT_TOOLS[i + 5];
                        }
                    }
                }
                if (outId != 0) outCnt = 1;
            }
        }
        if (isWb) { wbOutItem = outId; wbOutCount = outCnt; }
        else { craftOutItem = outId; craftOutCount = outCnt; }
    }

    private void swapGridSlot(int[] gi, int[] gc, int slot, int hotIdx) {
        if (gi[slot] > 0 && gc[slot] > 0) {
            addItemToInventory(gi[slot]);
            dec(gi, gc, slot);
        } else if (invItem[hotIdx] > 0 && invCount[hotIdx] > 0) {
            gi[slot] = invItem[hotIdx];
            gc[slot] = 1;
            decSlot(hotIdx);
        }
        click();
    }

    private void takeCraftOut(int[] gi, int[] gc, int outItem, int outCnt, int gridLen, boolean isWb) {
        if (outItem <= 0 || outCnt <= 0) return;
        for (int i = 0; i < outCnt; i++) addItemToInventory(outItem);
        for (int i = 0; i < gridLen; i++) if (gc[i] > 0) dec(gi, gc, i);
        SoundManager.play(SoundManager.SND_CRAFT);
        checkCraftingGrid(gi, gc, isWb ? 3 : 2, isWb);
    }

    private void returnGridItems(int[] gridItem, int[] gridCount) {
        for (int i = 0; i < gridItem.length; i++) {
            while (gridItem[i] > 0 && gridCount[i] > 0) {
                addItemToInventory(gridItem[i]);
                gridCount[i]--;
            }
            gridItem[i] = 0;
        }
    }

    private int getFuelTicks(int id) {
        switch (id) {
            case 135: case 122: return 800;
            case 4: case 6: return 200;
            case 13: case 15: return 100;
            case 101: return 50;
            default: return 0;
        }
    }

    private int getSmeltResult(int id) {
        switch (id) {
            case 12: return 3;
            case 14: return 45;
            case 4: case 6: return 122;
            case 10: case 142: return 136;
            case 140: return 154;
            case 117: return 125;
            case 133: return 134;
            default: return 0;
        }
    }

    private void tickFurnace() {
        boolean wasBurning = (furnBurnTicks > 0);
        if (furnBurnTicks > 0) furnBurnTicks--;

        int res = getSmeltResult(furnInItem);
        furnCookMax = (furnInItem == 133) ? 80 : 100;
        boolean canCook = (furnInItem > 0 && furnInCount > 0 && res > 0 &&
                          (furnOutItem == 0 || (furnOutItem == res && furnOutCount < 64)));
        if (canCook && furnBurnTicks <= 0 && furnFuelItem > 0 && furnFuelCount > 0) {
            int fTicks = getFuelTicks(furnFuelItem);
            if (fTicks > 0) {
                furnBurnTicks = fTicks; furnBurnMax = fTicks;
                if (--furnFuelCount <= 0) furnFuelItem = 0;
            }
        }

        if (canCook && furnBurnTicks > 0) {
            if (++furnCookTicks >= furnCookMax) {
                furnCookTicks = 0;
                if (--furnInCount <= 0) furnInItem = 0;
                furnOutItem = res;
                furnOutCount++;
            }
        } else {
            furnCookTicks = 0;
        }

        boolean isBurning = (furnBurnTicks > 0);
        if (wasBurning != isBurning && furnX != -1) {
            byte b = getBlock(furnX, furnY, furnZ), nb = b;
            if (isBurning) {
                switch (b) {
                    case 70: nb = 33; break;
                    case 8: case 20: nb = 34; break;
                    case 71: nb = 35; break;
                    case 72: nb = 36; break;
                }
            } else {
                switch (b) {
                    case 33: nb = 70; break;
                    case 34: nb = 20; break;
                    case 35: nb = 71; break;
                    case 36: nb = 72; break;
                }
            }
            if (nb != b) setBlock(furnX, furnY, furnZ, nb);
        }
    }

    public void run() {
        lastFpsTime = System.currentTimeMillis();
        while (running) {
            long t0 = System.currentTimeMillis();
            if (state == ST_GAME || state == ST_FURNACE) {
                tickFurnace();
                if (state == ST_GAME) tickGame();
            } else if (state == ST_INV && invTab == 0 && invOkHeld && invCursor < 30 && invItem[invCursor] > 0) {
                if (++dropHoldTicks >= DROP_HOLD_MAX) {
                    dropItemFromSlot(invCursor);
                    dropHoldTicks = 0;
                    invOkHeld = false;
                }
            }
            repaint();
            serviceRepaints();

            fpsCounter++;
            long now = System.currentTimeMillis();
            if (now - lastFpsTime >= 1000) {
                currentFps = fpsCounter;
                fpsCounter = 0;
                lastFpsTime = now;
            }
            long dt = now - t0;
            if (dt < 50) {
                try { Thread.sleep(50 - dt); } catch (Exception e) {}
            }
        }
    }

    private int getBreakTimeTicks(byte id) {
        if (id == 29 || id == 67 || id == 68 || id == 69) return isCreative ? 2 : 999999;
        if (isCreative) return 2;
        if (id == 5 || id == 7 || (id >= 40 && id <= 44) || id == 46 || id == 47) return 1;

        int base = 25;
        int held = invItem[25 + selectedSlot];
        boolean wood = isWood(id);
        boolean dirt = (id == 1 || id == 2 || id == 14 || id == 21 || id == 23 || id == 25 || id == 26);
        if (dirt) base = 6;
        else if (wood) base = 12;
        else {
            switch (id) {
                case 45: base = 4; break;
                case 48: base = 5; break;
                case 30: case 51: base = 80; break;
                case 9: case 10: case 17: case 24: base = 36; break;
                case 31: base = 8; break;
                case 66: base = isSword(held) ? 4 : 12; break;
            }
        }

        int bonus = 0;
        boolean stone = (id == 3 || id == 8 || id == 9 || id == 10 || id == 11 || id == 12 || id == 17 || id == 20 ||
                         id == 22 || id == 24 || id == 27 || id == 28 || id == 30 || id == 31 ||
                         (id >= 33 && id <= 36) || (id >= 53 && id <= 63) || (id >= 70 && id <= 72));
        if (wood) bonus = getToolBonus(held, 103, 119, 105, 131, 185);
        else if (stone) bonus = getToolBonus(held, 111, 127, 121, 123, 183);
        else if (dirt) bonus = getToolBonus(held, 112, 118, 129, 124, 182);
        return Math.max(1, (base * 100) / (100 + bonus));
    }

    private int getToolBonus(int held, int wood, int stone, int iron, int diam, int gold) {
        if (held == wood) return 15;
        if (held == stone) return 30;
        if (held == iron) return 45;
        if (held == diam) return 65;
        if (held == gold) return 80;
        return 0;
    }

    private int getArmorDefense() {
        int def = 0;
        if (armorItem[0] == 166 || armorItem[0] == 146) def += 2; else if (armorItem[0] == 156) def += 3;
        if (armorItem[1] == 160) def += 5; else if (armorItem[1] == 145) def += 6; else if (armorItem[1] == 108) def += 8;
        if (armorItem[2] == 170) def += 3; else if (armorItem[2] == 144) def += 5; else if (armorItem[2] == 107) def += 6;
        if (armorItem[3] == 180) def += 1; else if (armorItem[3] == 143) def += 2; else if (armorItem[3] == 116) def += 3;
        return def;
    }

    private int getSwordDamage() {
        switch (invItem[25 + selectedSlot]) {
            case 115: return 8;
            case 137: return 7;
            case 126: return 6;
            case 120: case 181: return 5;
            default: return 2;
        }
    }

    private void damagePlayer(int rawDmg) {
        if (isCreative || rawDmg <= 0) return;
        int finalDmg = Math.max(1, rawDmg - (rawDmg * getArmorDefense()) / 25);
        hp = Math.max(0, hp - finalDmg);
        if (hp == 0) {
            SoundManager.play(SoundManager.SND_PORTAL);
            burnTicks = 0;
            k1 = k2 = k4 = k5 = k6 = k8 = k0 = false;
            kUp = kDown = kLeft = kRight = false;
            if (!keepInventory) dropAllInventoryItems();
            savePlayerState();
            state = ST_DEAD;
        } else {
            SoundManager.play(SoundManager.SND_HURT);
        }
    }

    private void tickGame() {
        liquidTickCounter++;
        if (liquidTickCounter % 4 == 0) {
            WorldGen.tickWater(blocks, (liquidTickCounter % 8 == 0));
            if (WorldGen.waterSolidChanged) {
                WorldGen.waterSolidChanged = false;
                rebuildRoofHeight();
                renderer.markVisDirty();
            }
        }
        worldTime = (worldTime + 1) % 24000;
        if (worldTime % 25 == 0) {
            int rx = rnd.nextInt(WorldGen.W);
            int rz = rnd.nextInt(WorldGen.D);
            int ry = 10 + rnd.nextInt(Math.max(1, WorldGen.H - 12));
            byte b = getBlock(rx, ry, rz);
            if (b >= 40 && b <= 42) {
                setBlock(rx, ry, rz, (byte) (b + 1));
            } else if (b == 25 || b == 26) {
                boolean hasWater = false;
                for (int dz = -3; dz <= 3 && !hasWater; dz++)
                    for (int dx = -3; dx <= 3 && !hasWater; dx++)
                        if (getBlock(rx + dx, ry, rz + dz) == 18) hasWater = true;
                if (hasWater) {
                    if (b == 25) setBlock(rx, ry, rz, (byte) 26);
                } else {
                    if (b == 26) setBlock(rx, ry, rz, (byte) 25);
                    else if (getBlock(rx, ry + 1, rz) == 0) setBlock(rx, ry, rz, (byte) 2);
                }
            } else if (b == 2) {
                if (Renderer3D.isTransparentOrSpecial(getBlock(rx, ry + 1, rz))) {
                    boolean nearGrass = false;
                    for (int dz = -1; dz <= 1 && !nearGrass; dz++)
                        for (int dx = -1; dx <= 1 && !nearGrass; dx++)
                            for (int dy = -1; dy <= 1 && !nearGrass; dy++)
                                if (getBlock(rx + dx, ry + dy, rz + dz) == 1) nearGrass = true;
                    if (nearGrass) setBlock(rx, ry, rz, (byte) 1);
                }
            } else if (b == 65 && rnd.nextInt(4) == 0) {
                byte below = getBlock(rx, ry - 1, rz);
                if (below == 1 || below == 2) {
                    int trunkH = 4 + rnd.nextInt(2);
                    for (int ly = ry + trunkH - 2; ly <= ry + trunkH + 1 && ly < WorldGen.H; ly++) {
                        int rad = (ly >= ry + trunkH) ? 1 : 2;
                        for (int dz = -rad; dz <= rad; dz++) {
                            for (int dx = -rad; dx <= rad; dx++) {
                                if (Math.abs(dx) == 2 && Math.abs(dz) == 2 && rnd.nextInt(2) == 0) continue;
                                byte cur = getBlock(rx + dx, ly, rz + dz);
                                if (cur == 0 || cur == 46 || cur == 65) setBlock(rx + dx, ly, rz + dz, (byte) 5);
                            }
                        }
                    }
                    for (int ly = ry; ly < ry + trunkH && ly < WorldGen.H; ly++) setBlock(rx, ly, rz, (byte) 4);
                }
            }
        }
        if (!inNether && !inEnd) {
            if (worldTime >= 13000 && worldTime <= 23000 && rnd.nextInt(160) == 0 && countMobsInLoadedZone() < Math.min(12, maxEntities)) {
                float ang = rnd.nextFloat() * WorldGen.TWO_PI;
                float dist = 7f + rnd.nextFloat() * 6f;
                int zx = (int) (px + (float) Math.sin(ang) * dist);
                int zz = (int) (pz + (float) Math.cos(ang) * dist);
                if (zx >= 1 && zx < WorldGen.W - 1 && zz >= 1 && zz < WorldGen.D - 1) {
                    int roll = rnd.nextInt(16);
                    int mType = (roll == 0) ? Mob.TYPE_ENDERMAN : (roll <= 6 ? Mob.TYPE_ZOMBIE : (roll <= 11 ? Mob.TYPE_SKELETON : Mob.TYPE_SPIDER));
                    mobs.addElement(new Mob(mType, zx + 0.5f, findGroundY(zx, zz), zz + 0.5f));
                }
            }
        } else if (inNether) {
            if (rnd.nextInt(260) == 0 && countMobsInLoadedZone() < Math.min(12, maxEntities)) trySpawnEndermanNear(5f, 12f, true);
        } else {
            if (rnd.nextInt(55) == 0 && countMobsInLoadedZone() < Math.min(16, maxEntities)) trySpawnEndermanNear(4f, 14f, false);
        }

        int pbx = fl(px), pby = fl(py + 0.2f), pbz = fl(pz);
        byte feetB = getBlock(pbx, pby, pbz);
        if (feetB == 32) {
            burnTicks = 80;
            if (++hazardTick >= 10) { hazardTick = 0; damagePlayer(4); }
        } else if (feetB == 44) {
            burnTicks = 60;
        } else if (feetB == 18) {
            burnTicks = 0;
        }

        boolean nearCactus = false;
        for (int dir = 0; dir < 4; dir++) {
            int cx = (dir < 2) ? fl(px + (dir == 0 ? 0.35f : -0.35f)) : pbx;
            int cz = (dir >= 2) ? fl(pz + (dir == 2 ? 0.35f : -0.35f)) : pbz;
            if (getBlock(cx, pby, cz) == 48) { nearCactus = true; break; }
        }
        if (nearCactus && ++hazardTick >= 15) { hazardTick = 0; damagePlayer(1); }

        if (burnTicks > 0 && (--burnTicks) % 20 == 0) damagePlayer(1);

        if (!isCreative) {
            isFlying = false;
            if (++hungerTicks >= 600) {
                hungerTicks = 0;
                if (hunger > 0) hunger--;
                else if (hp > 1) hp--;
            }
            if (hunger >= 18 && hp < 20) {
                if (++regenTicks >= 80) { regenTicks = 0; hp++; }
            } else regenTicks = 0;
        }

        if (!camTapMode) {
            float rotSpd = 0.11f;
            if (kLeft) yaw -= rotSpd;
            if (kRight) yaw += rotSpd;
            if (kUp) pitch -= rotSpd;
            if (kDown) pitch += rotSpd;
            pitch = clampF(pitch, -1.4f, 1.4f);
        }

        boolean inWater = isPlayerInWater();
        boolean inCobweb = (feetB == 66 || getBlock(pbx, fl(py + 1.0f), pbz) == 66);
        boolean onLadder = (feetB == 50 || getBlock(pbx, fl(py + 1.0f), pbz) == 50);
        float sin = (float) Math.sin(yaw), cos = (float) Math.cos(yaw);
        float dx = 0, dz = 0;
        float spd = isFlying ? 0.36f : (inWater ? 0.15f : (crouching ? 0.14f : 0.28f));
        if (inCobweb && !isFlying) spd *= 0.28f;
        if (k2) { dx += sin * spd; dz += cos * spd; }
        if (k5) { dx -= sin * spd; dz -= cos * spd; }
        if (k4) { dx -= cos * spd; dz += sin * spd; }
        if (k6) { dx += cos * spd; dz -= sin * spd; }

        float oldPx = px, oldPz = pz;
        if (!collides(px + dx, py, pz) && (!crouching || !onGround || inWater || isFlying || hasSupport(px + dx, py, pz))) px += dx;
        if (!collides(px, py, pz + dz) && (!crouching || !onGround || inWater || isFlying || hasSupport(px, py, pz + dz))) pz += dz;
        if (SoundManager.ENABLE_SOUND) {
            SoundManager.tickMove(inWater || feetB == 32, inWater, (px != oldPx || pz != oldPz), onGround, isFlying, crouching, k8);
        }

        if (isFlying) {
            vy = k8 ? 0.28f : (k0 ? -0.28f : 0f);
            if (!collides(px, py + vy, pz)) py += vy;
            else if (vy < 0) { isFlying = false; onGround = true; }
        } else if (onLadder) {
            vy = k8 ? 0.20f : (crouching ? 0f : -0.10f);
            if (!collides(px, py + vy, pz)) py += vy;
            else { if (vy < 0) onGround = true; vy = 0; }
        } else if (inCobweb) {
            vy = k8 ? 0.12f : Math.max(-0.05f, vy - 0.015f);
            if (!collides(px, py + vy, pz)) { py += vy; onGround = false; }
            else { if (vy < 0) onGround = true; vy = 0; }
        } else if (inWater) {
            vy = k8 ? 0.22f : Math.max(-0.15f, vy - 0.02f);
            if (!collides(px, py + vy, pz)) { py += vy; onGround = false; }
            else { if (vy < 0) onGround = true; vy = 0; }
        } else {
            if (k8 && onGround) { vy = 0.42f; onGround = false; }
            vy = Math.max(-0.8f, vy - 0.06f);
            if (!collides(px, py + vy, pz)) { py += vy; onGround = false; }
            else {
                if (vy < -0.18f) {
                    int fx = fl(px), fy = fl(py - 0.1f), fz = fl(pz);
                    byte under = getBlock(fx, fy, fz);
                    if (under == 25 || under == 26) {
                        setBlock(fx, fy, fz, (byte) 2);
                        byte crop = getBlock(fx, fy + 1, fz);
                        if (crop >= 40 && crop <= 43) {
                            setBlock(fx, fy + 1, fz, (byte) 0);
                            drops.addElement(Mob.createDrop(151, fx + 0.5f, fy + 1.2f, fz + 0.5f, 0f, 0.15f, 0f));
                        }
                    }
                }
                if (vy < 0) onGround = true;
                vy = 0;
            }
        }
        if (py < -5) { py = findSafeSpawnY((int) px, (int) pz); vy = 0; }

        int[] touchedPortal = findTouchedPortalBlock();
        if (touchedPortal != null) {
            if (!portalCooldown) {
                int pType = touchedPortal[3];
                if (pType == 69) { switchEndDimension(); return; }
                if (activePortalType != pType) { portalTicks = 0; activePortalType = pType; }
                if (++portalTicks >= 100) { switchDimension(touchedPortal[0], touchedPortal[1], touchedPortal[2]); return; }
            }
        } else {
            portalCooldown = false;
            if (portalTicks > 0) portalTicks = Math.max(0, portalTicks - 4);
            if (portalTicks == 0) activePortalType = 0;
        }

        updateRaycast();
        updateDrops();
        tickSpawners();
        updateMobs();
        updateArrows();

        if (k1 && tryHitMob()) { k1 = false; return; }

        if (k1 && hitX != -1) {
            byte targetBlk = getBlock(hitX, hitY, hitZ);
            if ((targetBlk == 29 || targetBlk == 67 || targetBlk == 68 || targetBlk == 69) && !isCreative) { breakTicks = 0; return; }
            if (hitX != targetX || hitY != targetY || hitZ != targetZ) {
                targetX = hitX; targetY = hitY; targetZ = hitZ;
                breakTicks = 0;
                breakMaxTicks = getBreakTimeTicks(targetBlk);
            }
            if (++breakTicks >= breakMaxTicks) {
                setBlock(hitX, hitY, hitZ, (byte) 0);
                if (targetBlk != 0) SoundManager.play(SoundManager.SND_BREAK);
                settleSandColumn(hitX, hitY + 1, hitZ);
                if (!isCreative && targetBlk != 0) {
                    int dropId = getItemDropForBlock(targetBlk);
                    if (dropId > 0) {
                        drops.addElement(Mob.createDrop(dropId, hitX + 0.5f, hitY + 0.3f, hitZ + 0.5f,
                            (rnd.nextFloat() - 0.5f) * 0.12f, 0.18f, (rnd.nextFloat() - 0.5f) * 0.12f));
                    }
                    if (targetBlk == 43) drops.addElement(Mob.createDrop(151, hitX + 0.5f, hitY + 0.3f, hitZ + 0.5f, 0.06f, 0.18f, 0f));
                    if ((targetBlk == 5 || targetBlk == 7) && rnd.nextInt(6) == 0) drops.addElement(Mob.createDrop(138, hitX + 0.5f, hitY + 0.3f, hitZ + 0.5f, 0f, 0.18f, 0f));
                }
                breakTicks = 0; targetX = -1;
            } else if (SoundManager.ENABLE_SOUND && targetBlk != 0) {
                SoundManager.playDig();
            }
        } else {
            breakTicks = 0; targetX = -1;
        }
    }

    private void handleMobKilled(Mob m) {
        int dropId = 0, bonusDropId = 0;
        switch (m.type) {
            case Mob.TYPE_CHICKEN: dropId = 133; if (rnd.nextInt(2) == 0) bonusDropId = 109; break;
            case Mob.TYPE_PIG: dropId = 117; break;
            case Mob.TYPE_ZOMBIE: dropId = 139; break;
            case Mob.TYPE_SKELETON: dropId = 155; if (rnd.nextInt(2) == 0) bonusDropId = 147; break;
            case Mob.TYPE_MAGMA: dropId = 178; break;
            case Mob.TYPE_ENDERMAN: dropId = 176; break;
            case Mob.TYPE_SPIDER: dropId = 162; break;
            case Mob.TYPE_DRAGON:
                if (inEnd) { endDragonDefeated = true; setEndReturnPortalLit(true); }
                SoundManager.play(SoundManager.SND_PORTAL);
                MenuUI.showMsg(MenuUI.MSG_DRAGON_DEFEATED);
                return;
        }
        if (dropId > 0) drops.addElement(Mob.createDrop(dropId, m.x, m.y + 0.3f, m.z, 0f, 0.2f, 0f));
        if (bonusDropId > 0) drops.addElement(Mob.createDrop(bonusDropId, m.x, m.y + 0.3f, m.z, 0.05f, 0.2f, 0f));
    }

    private void teleportEnderman(Mob m) {
        for (int attempt = 0; attempt < 8; attempt++) {
            float tx = clampF(m.x + (rnd.nextFloat() - 0.5f) * 10.0f, 1.5f, WorldGen.W - 1.5f);
            float tz = clampF(m.z + (rnd.nextFloat() - 0.5f) * 10.0f, 1.5f, WorldGen.D - 1.5f);
            int bx = fl(tx), bz = fl(tz), baseY = fl(m.y);
            for (int dy = -2; dy <= 3; dy++) {
                int by = baseY + dy;
                if (by < 1 || by >= WorldGen.H - 3) continue;
                byte cur = getBlock(bx, by, bz);
                if (!isPassableBlock(getBlock(bx, by - 1, bz)) && isPassableBlock(cur) &&
                    isPassableBlock(getBlock(bx, by + 1, bz)) && isPassableBlock(getBlock(bx, by + 2, bz)) && cur != 18) {
                    m.x = tx; m.y = by + 0.05f; m.z = tz;
                    m.vy = 0f; m.onGround = true;
                    return;
                }
            }
        }
    }

    private boolean hitsMob(Mob m, float rx, float ry, float rz) {
        float hw = (m.type == Mob.TYPE_DRAGON || m.type == Mob.TYPE_SPIDER) ? Math.max(m.width, m.depth) * 0.55f : m.width * 0.6f;
        float yLo = (m.type == Mob.TYPE_DRAGON) ? (m.y - 0.35f) : m.y;
        float yHi = (m.type == Mob.TYPE_DRAGON) ? (m.y + m.height + 0.45f) : (m.y + m.height);
        return Math.abs(rx - m.x) <= hw && Math.abs(rz - m.z) <= hw && ry >= yLo && ry <= yHi;
    }

    private void hitMobCommon(Mob m, int dmg, float knockVy) {
        m.hp -= dmg;
        m.hurtTicks = 5;
        m.panicTicks = 50;
        if (m.type != Mob.TYPE_DRAGON) m.vy = knockVy;
    }

    private boolean tryHitMob() {
        float sinY = (float) Math.sin(yaw), cosY = (float) Math.cos(yaw);
        float sinP = (float) Math.sin(pitch), cosP = (float) Math.cos(pitch);
        float vx = sinY * cosP, vyDir = -sinP, vz = cosY * cosP;
        float rx = px, ry = py + getEyeHeight(), rz = pz;
        for (int step = 0; step < 35; step++) {
            rx += vx * 0.1f; ry += vyDir * 0.1f; rz += vz * 0.1f;
            for (int i = mobs.size() - 1; i >= 0; i--) {
                Mob m = (Mob) mobs.elementAt(i);
                if (hitsMob(m, rx, ry, rz)) {
                    SoundManager.playMobHit(m.type);
                    if (m.type == Mob.TYPE_CRYSTAL) { mobs.removeElementAt(i); return true; }
                    hitMobCommon(m, getSwordDamage(), 0.25f);
                    m.targetX = m.x + sinY * 6f;
                    m.targetZ = m.z + cosY * 6f;
                    if (m.hp <= 0) { handleMobKilled(m); mobs.removeElementAt(i); }
                    else if (m.type == Mob.TYPE_ENDERMAN) teleportEnderman(m);
                    return true;
                }
            }
        }
        return false;
    }

    private void rebuildRoofHeight() {
        int W = WorldGen.W, H = WorldGen.H, D = WorldGen.D, cols = W * D;
        if (roofHeight == null || roofHeight.length != cols) roofHeight = new int[cols];
        if (blocks == null) { for (int i = 0; i < cols; i++) roofHeight[i] = -1; return; }
        for (int z = 0; z < D; z++) {
            int rowOff = z * W;
            for (int x = 0; x < W; x++) {
                int col = rowOff + x, top = -1;
                for (int y = H - 1; y >= 0; y--) {
                    if (!Renderer3D.isTransparentOrSpecial(blocks[y * cols + col])) { top = y; break; }
                }
                roofHeight[col] = top;
            }
        }
    }

    private boolean hasRoofAbove(int bx, int by, int bz) {
        if (bx < 0 || bx >= WorldGen.W || bz < 0 || bz >= WorldGen.D) return false;
        if (roofHeight == null) rebuildRoofHeight();
        return roofHeight[bz * WorldGen.W + bx] > by;
    }

    private void pickWanderTarget(Mob m) {
        m.waitTicks = 12 + rnd.nextInt(25);
        float ang = rnd.nextFloat() * WorldGen.TWO_PI, r = 2.0f + rnd.nextFloat() * 3.5f;
        m.targetX = clampF(m.x + (float) Math.sin(ang) * r, 2f, WorldGen.W - 2f);
        m.targetZ = clampF(m.z + (float) Math.cos(ang) * r, 2f, WorldGen.D - 2f);
    }

    private void updateMobs() {
        int activeDistSq = renderDist * renderDist;
        boolean isDay = (worldTime < 12500 || worldTime > 23500);
        boolean burnTick = (worldTime % 25 == 0);
        int W = WorldGen.W, D = WorldGen.D;
        if (isDay && roofHeight == null) rebuildRoofHeight();

        for (int i = 0; i < mobs.size(); i++) {
            Mob m = (Mob) mobs.elementAt(i);
            if (m.hurtTicks > 0) m.hurtTicks--;
            if (m.panicTicks > 0) m.panicTicks--;
            if (m.attackCooldown > 0) m.attackCooldown--;
            if (m.jumpCooldown > 0 && m.onGround) m.jumpCooldown--;
            if (m.flyTicks > 0) m.flyTicks--;
            if (m.webCooldown > 0) m.webCooldown--;

            if (m.type == Mob.TYPE_CRYSTAL) {
                m.yaw += 0.08f;
                if (m.yaw > WorldGen.TWO_PI) m.yaw -= WorldGen.TWO_PI;
                continue;
            }

            boolean isBlaze = (m.type == Mob.TYPE_BLAZE);
            boolean isMagma = (m.type == Mob.TYPE_MAGMA);
            boolean isEnderman = (m.type == Mob.TYPE_ENDERMAN);
            boolean isSpider = (m.type == Mob.TYPE_SPIDER);
            boolean isDragon = (m.type == Mob.TYPE_DRAGON);
            boolean blazeRetreating = false, blazeClimb = false, blazeLockYaw = false;
            boolean magmaAggro = false, endermanAggro = false, spiderClimb = false;

            if (isDragon) {
                long nowMs = System.currentTimeMillis();
                if (countEndCrystals() > 0 && m.hp > 0) {
                    if (lastDragonHealTime == 0L || nowMs - lastDragonHealTime > 2500L) lastDragonHealTime = nowMs;
                    else if (nowMs - lastDragonHealTime >= 1000L) {
                        lastDragonHealTime = nowMs;
                        if (m.hp < Mob.DRAGON_MAX_HP) m.hp = Math.min(Mob.DRAGON_MAX_HP, m.hp + 2);
                    }
                } else lastDragonHealTime = nowMs;

                float centerX = inEnd ? (WorldGen.endIslandCenterX + 0.5f) : (W * 0.5f);
                float centerZ = inEnd ? (WorldGen.endIslandCenterZ + 0.5f) : (D * 0.5f);
                float perchY = inEnd ? (WorldGen.END_SURFACE_Y + 1.15f) : Math.max(4.0f, findGroundY(fl(centerX), fl(centerZ)));
                float orbitR = clampF(Math.min(W, D) * 0.25f, 6.0f, 11.0f);
                float cruiseY = Math.min(WorldGen.H - 4.0f, perchY + 8.0f);

                m.dragonTimer--;
                if (m.dragonState == 0) {
                    m.dragonAngle += 0.024f;
                    if (m.dragonAngle > WorldGen.TWO_PI) m.dragonAngle -= WorldGen.TWO_PI;
                    float dynR = orbitR + (float) Math.sin(worldTime * 0.05f) * 1.8f;
                    m.targetX = clampF(centerX + (float) Math.cos(m.dragonAngle) * dynR, 2.5f, W - 2.5f);
                    m.targetZ = clampF(centerZ + (float) Math.sin(m.dragonAngle) * dynR, 2.5f, D - 2.5f);
                    float ddx = m.targetX - m.x, ddz = m.targetZ - m.z;
                    float dDist = (float) Math.sqrt(Math.max(0.01f, ddx * ddx + ddz * ddz));
                    m.x = clampF(m.x + (ddx / dDist) * 0.24f, 2.0f, W - 2.0f);
                    m.z = clampF(m.z + (ddz / dDist) * 0.24f, 2.0f, D - 2.0f);
                    m.yaw = fastAtan2(ddx, ddz);
                    float targetY = clampF(cruiseY + (float) Math.sin(m.dragonAngle * 2.0f) * 2.0f, perchY + 4.0f, WorldGen.H - 3.5f);
                    if (m.y < targetY - 0.12f) m.y += 0.12f;
                    else if (m.y > targetY + 0.12f) m.y -= 0.12f;
                    if (m.dragonTimer <= 0) { m.dragonState = 1; m.dragonTimer = 200; }
                } else if (m.dragonState == 1) {
                    float ddx = centerX - m.x, ddz = centerZ - m.z;
                    float dDistSq = ddx * ddx + ddz * ddz;
                    float dDist = (float) Math.sqrt(Math.max(0.01f, dDistSq));
                    if (dDist > 0.35f) {
                        float dSpd = Math.min(0.22f, dDist);
                        m.x += (ddx / dDist) * dSpd; m.z += (ddz / dDist) * dSpd;
                        m.yaw = fastAtan2(ddx, ddz);
                    }
                    if (m.y > perchY + 0.16f) m.y -= 0.16f;
                    else if (m.y < perchY - 0.16f) m.y += 0.16f;
                    else m.y = perchY;
                    if ((dDistSq < 1.2f && Math.abs(m.y - perchY) < 0.35f) || m.dragonTimer <= 0) {
                        m.x = centerX; m.y = perchY; m.z = centerZ;
                        m.dragonState = 2; m.dragonTimer = 110 + rnd.nextInt(50);
                    }
                } else if (m.dragonState == 2) {
                    m.x = centerX; m.z = centerZ;
                    m.y = perchY + (float) Math.sin(worldTime * 0.15f) * 0.06f;
                    m.yaw = fastAtan2(px - m.x, pz - m.z);
                    if (m.dragonTimer <= 0) { m.dragonState = 3; m.dragonTimer = 55; }
                } else {
                    float ddx = centerX + (float) Math.cos(m.dragonAngle) * orbitR - m.x;
                    float ddz = centerZ + (float) Math.sin(m.dragonAngle) * orbitR - m.z;
                    float dDist = (float) Math.sqrt(Math.max(0.01f, ddx * ddx + ddz * ddz));
                    m.x = clampF(m.x + (ddx / dDist) * 0.18f, 2.0f, W - 2.0f);
                    m.z = clampF(m.z + (ddz / dDist) * 0.18f, 2.0f, D - 2.0f);
                    m.yaw = fastAtan2(ddx, ddz);
                    if (m.y < cruiseY - 0.15f) m.y += 0.16f;
                    if (m.y >= cruiseY - 0.8f || m.dragonTimer <= 0) { m.dragonState = 0; m.dragonTimer = 220 + rnd.nextInt(120); }
                }
                if (!isCreative && m.attackCooldown == 0) {
                    float toPx = px - m.x, toPz = pz - m.z;
                    if (toPx * toPx + toPz * toPz < (m.dragonState == 2 ? 3.2f : 5.2f) && Math.abs(py - m.y) < 2.2f) {
                        damagePlayer(6);
                        m.attackCooldown = (m.dragonState == 2) ? 48 : 38;
                    }
                }
                continue;
            }

            if (isEnderman) {
                if (getBlock(fl(m.x), fl(m.y + 0.2f), fl(m.z)) == 18 && burnTick) {
                    m.hp -= 1; m.hurtTicks = 4;
                    if (m.hp <= 0) { handleMobKilled(m); mobs.removeElementAt(i); i--; continue; }
                    teleportEnderman(m);
                }
                if (!isCreative) {
                    float toPx = px - m.x, toPz = pz - m.z, dSq = toPx * toPx + toPz * toPz;
                    boolean stared = false;
                    if (dSq > 1.0f && dSq <= 49f) {
                        float dist = (float) Math.sqrt(dSq);
                        float dot = ((-toPx) / dist) * (float) Math.sin(yaw) + ((-toPz) / dist) * (float) Math.cos(yaw);
                        if (dot > 0.94f && Math.abs((py + getEyeHeight()) - (m.y + 2.0f)) < 1.8f) stared = true;
                    }
                    if (m.panicTicks > 0 || stared) {
                        endermanAggro = true;
                        m.targetX = px; m.targetZ = pz; m.waitTicks = 0;
                        if (dSq < 2.6f && Math.abs(py - m.y) < 2.0f && m.attackCooldown == 0) { damagePlayer(5); m.attackCooldown = 25; }
                        else if (dSq > 36f && rnd.nextInt(40) == 0) teleportEnderman(m);
                    }
                }
            }

            if (m.isHostile()) {
                if (isDay && (m.type == Mob.TYPE_ZOMBIE || m.type == Mob.TYPE_SKELETON)) {
                    int mxBlk = fl(m.x), myBlk = fl(m.y + 0.5f), mzBlk = fl(m.z);
                    if (!hasRoofAbove(mxBlk, myBlk, mzBlk)) {
                        if (burnTick) {
                            m.hp -= 2; m.hurtTicks = 4;
                            if (SoundManager.ENABLE_SOUND && m.type == Mob.TYPE_ZOMBIE) SoundManager.playZombieBurn(rnd);
                            if (m.hp <= 0) { mobs.removeElementAt(i); i--; continue; }
                        }
                        if (m.waitTicks <= 0) {
                            boolean foundShade = false;
                            int zMin = Math.max(0, mzBlk - 5), zMax = Math.min(D - 1, mzBlk + 5);
                            int xMin = Math.max(0, mxBlk - 5), xMax = Math.min(W - 1, mxBlk + 5);
                            for (int bz = zMin; bz <= zMax && !foundShade; bz++) {
                                int rowOff = bz * W;
                                for (int bx = xMin; bx <= xMax && !foundShade; bx++) {
                                    if (roofHeight[rowOff + bx] > myBlk) { m.targetX = bx + 0.5f; m.targetZ = bz + 0.5f; foundShade = true; }
                                }
                            }
                            m.waitTicks = 15;
                        }
                    }
                }

                if (!isCreative) {
                    float toPx = px - m.x, toPz = pz - m.z, dSq = toPx * toPx + toPz * toPz;
                    if (m.type == Mob.TYPE_ZOMBIE || isSpider || isMagma) {
                        if (dSq <= (isSpider ? 49f : 25f)) {
                            if (isMagma) magmaAggro = true;
                            m.targetX = px; m.targetZ = pz; m.waitTicks = 0;
                            if (dSq < (isSpider ? 2.8f : 1.3f) && Math.abs(py - m.y) < 1.5f && m.attackCooldown == 0) {
                                damagePlayer(isSpider ? 2 : (isMagma ? 3 : 4));
                                m.attackCooldown = 25;
                            }
                        }
                    } else if ((m.type == Mob.TYPE_SKELETON || isBlaze) && dSq <= 64f) {
                        float dist = (float) Math.sqrt(Math.max(0.01f, dSq));
                        m.yaw = fastAtan2(toPx, toPz);
                        if (isBlaze) blazeLockYaw = true;
                        if (dist < 2.0f) {
                            float backX = -(toPx / dist), backZ = -(toPz / dist);
                            m.targetX = clampF(m.x + backX * 2.5f, 1.5f, W - 1.5f);
                            m.targetZ = clampF(m.z + backZ * 2.5f, 1.5f, D - 1.5f);
                            m.waitTicks = 0;
                            if (isBlaze) {
                                blazeRetreating = true;
                                float cd = m.width * 0.5f + 0.45f;
                                int rxB = fl(m.x + backX * cd), rzB = fl(m.z + backZ * cd);
                                int rxF = fl(m.x + backX * (cd + 0.5f)), rzF = fl(m.z + backZ * (cd + 0.5f));
                                int myF = fl(m.y + 0.1f);
                                boolean wallBehind = !isPassableBlock(getBlock(rxB, myF, rzB)) || !isPassableBlock(getBlock(rxB, myF + 1, rzB));
                                boolean noGround = isPassableBlock(getBlock(rxB, myF - 1, rzB)) || isPassableBlock(getBlock(rxF, myF - 1, rzF));
                                if (wallBehind || noGround || m.isFlying) {
                                    m.isFlying = true; m.flyTicks = 50;
                                    if (wallBehind) blazeClimb = true;
                                }
                            }
                        } else if (dist > 5.0f) {
                            m.targetX = px; m.targetZ = pz; m.waitTicks = 0;
                        } else m.waitTicks = 5;

                        if (dist <= 5.2f && m.attackCooldown == 0) {
                            float dy = (py + 1.1f) - (m.y + 1.25f), spdA = 0.45f;
                            arrows.addElement(Mob.createArrow(m.x, m.y + 1.25f, m.z,
                                (toPx / dist) * spdA, (dy / dist) * spdA + 0.04f, (toPz / dist) * spdA, false));
                            m.attackCooldown = 35;
                        }
                    }
                }
            }

            float pdx = m.x - px, pdz = m.z - pz, pDistSq = pdx * pdx + pdz * pdz;
            if (pDistSq > activeDistSq) continue;
            if (SoundManager.ENABLE_SOUND) SoundManager.tickMobAmbient(m.type, pDistSq, rnd);

            boolean mobInWeb = (!isSpider) && (getBlock(fl(m.x), fl(m.y + 0.2f), fl(m.z)) == 66);

            if (isMagma) {
                if (m.waitTicks > 0 && m.panicTicks <= 0 && !magmaAggro && m.onGround) m.waitTicks--;
                else {
                    float dx = m.targetX - m.x, dz = m.targetZ - m.z, distSq = dx * dx + dz * dz;
                    if (m.onGround && !magmaAggro && distSq < 0.25f) pickWanderTarget(m);
                    else if (distSq >= 0.01f) {
                        float dist = (float) Math.sqrt(distSq);
                        m.yaw = fastAtan2(dx, dz);
                        if (m.onGround && m.jumpCooldown == 0) { m.vy = (m.panicTicks > 0) ? 0.43f : 0.39f; m.onGround = false; }
                        if (!m.onGround) {
                            float spd = (m.panicTicks > 0) ? 0.16f : (magmaAggro ? 0.12f : 0.10f);
                            if (mobInWeb) spd *= 0.28f;
                            if (spd > dist) spd = dist;
                            float mx = (dx / dist) * spd, mz = (dz / dist) * spd, hw = m.width * 0.45f;
                            if (isPassableBlock(getBlock(fl(m.x + mx + (mx > 0 ? hw : -hw)), fl(m.y + 0.1f), fl(m.z)))) m.x += mx;
                            if (isPassableBlock(getBlock(fl(m.x), fl(m.y + 0.1f), fl(m.z + mz + (mz > 0 ? hw : -hw))))) m.z += mz;
                        }
                    }
                }
            } else if (m.waitTicks > 0 && m.panicTicks <= 0 && !endermanAggro) {
                m.waitTicks--;
            } else {
                float dx = m.targetX - m.x, dz = m.targetZ - m.z, distSq = dx * dx + dz * dz;
                if (distSq < 0.25f) pickWanderTarget(m);
                else {
                    float dist = (float) Math.sqrt(distSq);
                    float spd = endermanAggro ? 0.16f : (m.panicTicks > 0 ? 0.14f : (isSpider ? 0.12f : (m.isHostile() ? 0.09f : 0.06f)));
                    if (mobInWeb) spd *= 0.28f;
                    float mx = (dx / dist) * spd, mz = (dz / dist) * spd;
                    if (!blazeLockYaw) m.yaw = fastAtan2(dx, dz);
                    float hw = isSpider ? Math.min(m.width * 0.35f, 0.48f) : (m.width * 0.45f);
                    int nbx = fl(m.x + mx + (mx > 0 ? hw : -hw)), nbz = fl(m.z + mz + (mz > 0 ? hw : -hw));
                    int mxf = fl(m.x), myf = fl(m.y + 0.1f), mzf = fl(m.z);
                    boolean blockedX = !isPassableBlock(getBlock(nbx, myf, mzf));
                    boolean blockedZ = !isPassableBlock(getBlock(mxf, myf, nbz));
                    if (isBlaze || isEnderman) {
                        int myt = fl(m.y + 1.1f);
                        if (!isPassableBlock(getBlock(nbx, myt, mzf))) blockedX = true;
                        if (!isPassableBlock(getBlock(mxf, myt, nbz))) blockedZ = true;
                    }
                    if (!blockedX) m.x += mx;
                    if (!blockedZ) m.z += mz;
                    if (blockedX || blockedZ) {
                        if (isBlaze) { m.isFlying = true; m.flyTicks = 50; blazeClimb = true; }
                        else if (isSpider) { if (m.y < WorldGen.H - 2) { m.vy = 0.22f; m.onGround = false; spiderClimb = true; } }
                        else if (m.onGround) { m.vy = 0.36f; m.onGround = false; }
                    }
                }
            }

            if (isSpider && m.webCooldown <= 0 && rnd.nextInt(180) == 0) {
                int wbx = fl(m.x), wby = fl(m.y + 0.1f), wbz = fl(m.z);
                if (wbx >= 1 && wbx < W - 1 && wby >= 1 && wby < WorldGen.H - 1 && wbz >= 1 && wbz < D - 1 && getBlock(wbx, wby, wbz) == 0) {
                    setBlock(wbx, wby, wbz, (byte) 66);
                    m.webCooldown = 220;
                }
            }

            if (isBlaze) {
                if (m.isFlying) {
                    if (m.flyTicks <= 0 && !blazeRetreating) m.isFlying = false;
                    else if (blazeClimb) m.vy = (m.y < WorldGen.H - 3) ? 0.14f : 0f;
                    else if (blazeRetreating) {
                        float thY = py + 1.2f;
                        m.vy = (m.y < thY && m.y < WorldGen.H - 3) ? 0.08f : (m.y > thY + 0.8f ? -0.04f : 0f);
                    } else if (isPassableBlock(getBlock(fl(m.x), fl(m.y - 0.35f), fl(m.z)))) {
                        m.vy = (m.flyTicks > 15) ? 0f : -0.05f;
                    } else { m.vy = 0f; m.isFlying = false; m.flyTicks = 0; }
                }
                if (!m.isFlying) m.vy = Math.max(-0.22f, m.vy - 0.025f);
            } else if (!spiderClimb) {
                m.vy = Math.max(mobInWeb ? -0.06f : -0.6f, m.vy - 0.05f);
            }

            float nextY = m.y + m.vy;
            if ((isBlaze || spiderClimb) && m.vy > 0f) {
                if (isPassableBlock(getBlock(fl(m.x), fl(nextY + m.height), fl(m.z)))) { m.y = nextY; m.onGround = false; }
                else m.vy = 0f;
            } else {
                if (isPassableBlock(getBlock(fl(m.x), fl(nextY), fl(m.z)))) { m.y = nextY; m.onGround = false; }
                else {
                    if (m.vy < 0) {
                        m.y = fl(nextY) + 1.0f;
                        if (isMagma && !m.onGround) m.jumpCooldown = (m.panicTicks > 0 || magmaAggro) ? 5 : (10 + rnd.nextInt(12));
                        m.onGround = true;
                        if (isBlaze && !blazeClimb) { m.isFlying = false; m.flyTicks = 0; }
                    }
                    m.vy = 0;
                }
            }
        }
    }

    private boolean isPassableBlock(byte b) {
        return b == 0 || b == 18 || b == 32 || (b >= 40 && b <= 44) || b == 46 || b == 47 || b == 50 || b == 51 || b == 52 || b == 66 || b == 69;
    }

    private float fastAtan2(float y, float x) {
        if (x == 0f) return (y > 0f) ? HALF_PI : (y < 0f ? -HALF_PI : 0f);
        float atan, z = y / x;
        if (Math.abs(z) < 1f) {
            atan = z / (1f + 0.28f * z * z);
            if (x < 0f) return (y < 0f) ? (atan - PI) : (atan + PI);
        } else {
            atan = HALF_PI - z / (z * z + 0.28f);
            if (y < 0f) return atan - PI;
        }
        return atan;
    }

    private int getItemDropForBlock(byte b) {
        if (isFurnace(b)) return 8;
        if (isChest(b)) return 19;
        switch (b) {
            case 1: case 25: case 26: return 2;
            case 5: case 7: case 44: case 45: case 51: case 64: case 67: case 68: case 69: return 0;
            case 49: case 52: return 49;
            case 46: return (rnd.nextInt(3) == 0) ? 151 : 0;
            case 40: case 41: case 42: return 151;
            case 43: return 150;
            case 21: return (rnd.nextInt(4) == 0) ? 153 : 21;
            case 23: return 140;
            case 16: return 16;
            case 66: return 162;
        }
        int tier = pickTier(invItem[25 + selectedSlot]);
        switch (b) {
            case 3: return tier >= 1 ? 12 : 0;
            case 11: return tier >= 1 ? 135 : 0;
            case 56: return tier >= 1 ? 188 : 0;
            case 59: return tier >= 1 ? 163 : 0;
            case 10: return tier >= 2 ? 142 : 0;
            case 9: return tier >= 3 ? 130 : 0;
            case 17: case 57: case 58: return tier >= 2 ? b : 0;
            case 24: return tier >= 3 ? 24 : 0;
            case 30: return tier >= 4 ? 30 : 0;
            case 12: case 22: case 27: case 28: case 31:
            case 53: case 54: case 55: case 60: case 61: case 62: case 63: return tier >= 1 ? b : 0;
            default: return b;
        }
    }

    private void settleSandColumn(int x, int startY, int z) {
        for (int y = startY; y < WorldGen.H; y++) {
            byte b = getBlock(x, y, z);
            if (b != 14 && b != 21) break;
            int landY = y;
            while (landY > 1 && isPassableBlock(getBlock(x, landY - 1, z))) landY--;
            if (landY != y) { setBlock(x, y, z, (byte) 0); setBlock(x, landY, z, b); }
        }
    }

    private float findSafeSpawnY(int sx, int sz) {
        if (sx < 0) sx = 0; if (sx >= WorldGen.W) sx = WorldGen.W - 1;
        if (sz < 0) sz = 0; if (sz >= WorldGen.D) sz = WorldGen.D - 1;
        for (int y = WorldGen.H - 1; y >= 0; y--) {
            if (!isPassableBlock(getBlock(sx, y, sz))) return y + 1.1f;
        }
        return 25.0f;
    }

    private void updateArrows() {
        for (int i = arrows.size() - 1; i >= 0; i--) {
            Mob a = (Mob) arrows.elementAt(i);
            a.ageTicks++;
            a.vy -= 0.015f;
            a.x += a.vx; a.y += a.vy; a.z += a.vz;
            if (!isPassableBlock(getBlock(fl(a.x), fl(a.y), fl(a.z))) || a.ageTicks > 80) {
                arrows.removeElementAt(i); continue;
            }
            if (!a.fromPlayer) {
                if (Math.abs(a.x - px) < 0.45f && Math.abs(a.z - pz) < 0.45f && a.y >= py && a.y <= py + getPlayerHeight()) {
                    damagePlayer(3);
                    arrows.removeElementAt(i);
                }
            } else {
                for (int j = mobs.size() - 1; j >= 0; j--) {
                    Mob m = (Mob) mobs.elementAt(j);
                    if (hitsMob(m, a.x, a.y, a.z)) {
                        if (m.type == Mob.TYPE_ENDERMAN) { teleportEnderman(m); arrows.removeElementAt(i); break; }
                        if (m.type == Mob.TYPE_CRYSTAL) {
                            SoundManager.play(SoundManager.SND_HIT);
                            mobs.removeElementAt(j); arrows.removeElementAt(i); break;
                        }
                        SoundManager.playMobHit(m.type);
                        hitMobCommon(m, 6, 0.22f);
                        if (m.hp <= 0) { handleMobKilled(m); mobs.removeElementAt(j); }
                        arrows.removeElementAt(i);
                        break;
                    }
                }
            }
        }
    }

    private float getEyeHeight() { return crouching ? 1.05f : 1.5f; }
    private float getPlayerHeight() { return crouching ? 1.2f : 1.65f; }
    private boolean isPlayerInWater() { return getBlock(fl(px), fl(py + 0.3f), fl(pz)) == 18; }

    private boolean hasSupport(float x, float y, float z) {
        float r = 0.26f;
        int by = fl(y - 0.15f);
        for (int zz = fl(z - r); zz <= fl(z + r); zz++)
            for (int xx = fl(x - r); xx <= fl(x + r); xx++)
                if (!isPassableBlock(getBlock(xx, by, zz))) return true;
        return false;
    }

    private boolean collides(float x, float y, float z) {
        float r = 0.28f, h = getPlayerHeight();
        for (int yy = fl(y); yy <= fl(y + h); yy++)
            for (int zz = fl(z - r); zz <= fl(z + r); zz++)
                for (int xx = fl(x - r); xx <= fl(x + r); xx++) {
                    if (!isPassableBlock(getBlock(xx, yy, zz)) || getBlock(xx, yy - 1, zz) == 49) return true;
                }
        return false;
    }

    private boolean blockOverlapsPlayer(int bx, int by, int bz) {
        float r = 0.28f, h = getPlayerHeight();
        if (bx + 1 > px - r && bx < px + r && by + 1 > py && by < py + h && bz + 1 > pz - r && bz < pz + r) return true;
        if (invItem[25 + selectedSlot] == 49) {
            return (bx + 1 > px - r && bx < px + r && by + 2 > py && by + 1 < py + h && bz + 1 > pz - r && bz < pz + r);
        }
        return false;
    }

    private byte getBlock(int x, int y, int z) {
        return WorldGen.inBounds(x, y, z) ? blocks[(y * WorldGen.D + z) * WorldGen.W + x] : 0;
    }

    private void setBlock(int x, int y, int z, byte id) {
        if (!WorldGen.inBounds(x, y, z)) return;
        int W = WorldGen.W, D = WorldGen.D;
        int col = z * W + x, strideY = W * D, idx = y * strideY + col;
        byte oldId = blocks[idx];
        blocks[idx] = id;
        if (oldId != id) {
            boolean keepRot = ((oldId == 49 && id == 52) || (oldId == 52 && id == 49));
            if (!keepRot && (WorldGen.isRotatableBlock(oldId) || WorldGen.isRotatableBlock(id))) {
                WorldGen.setWaterLevel(x, y, z, 0);
            }
            renderer.markVisDirty();
            if (roofHeight != null && roofHeight.length == strideY) {
                if (!Renderer3D.isTransparentOrSpecial(id)) {
                    if (y > roofHeight[col]) roofHeight[col] = y;
                } else if (y == roofHeight[col]) {
                    int top = -1;
                    for (int yy = y - 1; yy >= 0; yy--) {
                        if (!Renderer3D.isTransparentOrSpecial(blocks[yy * strideY + col])) { top = yy; break; }
                    }
                    roofHeight[col] = top;
                }
            }
        }
        if (oldId == 64 && id != 64) removeSpawner(x, y, z);
        else if (oldId != 64 && id == 64) setSpawnerMob(x, y, z, Mob.TYPE_BLAZE);
        WorldGen.notifyWaterAround(blocks, x, y, z);
        if (!portalUpdating) {
            if (id == 44) tryLightPortal(x, y, z);
            else if (id == 68) tryLightEndPortal(x, y, z);
            else if ((oldId == 30 && id != 30) || (oldId == 51 && id == 0)) extinguishPortals(x, y, z, (byte) 51, true);
            else if ((oldId == 68 && id != 68) || (oldId == 67 && id != 67 && id != 68)) extinguishPortals(x, y, z, (byte) 69, false);
        }
    }

    private boolean isPortalInteriorReplaceable(byte b) { return b == 0 || b == 44 || b == 51; }

    private boolean tryLightPortal(int fx, int fy, int fz) {
        return tryLightPortalAxis(fx, fy, fz, true) || tryLightPortalAxis(fx, fy, fz, false);
    }

    private boolean tryLightPortalAxis(int fx, int fy, int fz, boolean axisX) {
        int W = WorldGen.W, H = WorldGen.H, D = WorldGen.D;
        if (!WorldGen.inBounds(fx, fy, fz) || !isPortalInteriorReplaceable(getBlock(fx, fy, fz))) return false;
        int maxSpan = 21;
        int minY = fy, steps = 0;
        while (minY > 0 && isPortalInteriorReplaceable(getBlock(fx, minY - 1, fz)) && steps < maxSpan) { minY--; steps++; }
        if (minY <= 0 || getBlock(fx, minY - 1, fz) != 30) return false;
        int maxY = fy; steps = 0;
        while (maxY < H - 1 && isPortalInteriorReplaceable(getBlock(fx, maxY + 1, fz)) && steps < maxSpan) { maxY++; steps++; }
        if (maxY >= H - 1 || getBlock(fx, maxY + 1, fz) != 30) return false;
        if (maxY - minY + 1 < 3 || maxY - minY + 1 > maxSpan) return false;

        int fH = axisX ? fx : fz, maxHBound = axisX ? (W - 1) : (D - 1);
        int minH = fH; steps = 0;
        while (minH > 0 && steps < maxSpan) {
            if (!isPortalInteriorReplaceable(getBlock(axisX ? (minH - 1) : fx, fy, axisX ? fz : (minH - 1)))) break;
            minH--; steps++;
        }
        int lx = axisX ? (minH - 1) : fx, lz = axisX ? fz : (minH - 1);
        if (minH <= 0 || getBlock(lx, fy, lz) != 30) return false;

        int maxH = fH; steps = 0;
        while (maxH < maxHBound && steps < maxSpan) {
            if (!isPortalInteriorReplaceable(getBlock(axisX ? (maxH + 1) : fx, fy, axisX ? fz : (maxH + 1)))) break;
            maxH++; steps++;
        }
        int rx = axisX ? (maxH + 1) : fx, rz = axisX ? fz : (maxH + 1);
        if (maxH >= maxHBound || getBlock(rx, fy, rz) != 30) return false;
        if (maxH - minH + 1 < 2 || maxH - minH + 1 > maxSpan) return false;

        for (int h = minH; h <= maxH; h++) {
            int cx = axisX ? h : fx, cz = axisX ? fz : h;
            if (getBlock(cx, minY - 1, cz) != 30 || getBlock(cx, maxY + 1, cz) != 30) return false;
        }
        for (int y = minY; y <= maxY; y++) {
            if (getBlock(lx, y, lz) != 30 || getBlock(rx, y, rz) != 30) return false;
        }
        for (int y = minY; y <= maxY; y++)
            for (int h = minH; h <= maxH; h++)
                if (!isPortalInteriorReplaceable(getBlock(axisX ? h : fx, y, axisX ? fz : h))) return false;

        portalUpdating = true;
        for (int y = minY; y <= maxY; y++)
            for (int h = minH; h <= maxH; h++)
                setBlock(axisX ? h : fx, y, axisX ? fz : h, (byte) 51);
        portalUpdating = false;
        MenuUI.showMsg(MenuUI.MSG_PORTAL_LIT);
        return true;
    }

    private void extinguishPortals(int x, int y, int z, byte portalId, boolean allowY) {
        int dirCnt = allowY ? 6 : 4;
        int cap = allowY ? 65 : 17;
        boolean hasNeighbor = false;
        for (int d = 0; d < dirCnt; d++) {
            int o = d * 3;
            if (getBlock(x + DIRS_6[o], y + DIRS_6[o + 1], z + DIRS_6[o + 2]) == portalId) { hasNeighbor = true; break; }
        }
        if (!hasNeighbor) return;
        int[] qx = new int[cap], qy = new int[cap], qz = new int[cap];
        int head = 0, tail = 0;
        portalUpdating = true;
        qx[tail] = x; qy[tail] = y; qz[tail] = z; tail++;
        while (head < tail) {
            int cx = qx[head], cy = qy[head], cz = qz[head];
            head++;
            for (int d = 0; d < dirCnt; d++) {
                int o = d * 3;
                int nx = cx + DIRS_6[o], ny = cy + DIRS_6[o + 1], nz = cz + DIRS_6[o + 2];
                if (getBlock(nx, ny, nz) == portalId && tail < cap) {
                    setBlock(nx, ny, nz, (byte) 0);
                    qx[tail] = nx; qy[tail] = ny; qz[tail] = nz; tail++;
                }
            }
        }
        portalUpdating = false;
    }

    private boolean isEndPortalRingComplete(int ox, int fy, int oz) {
        if (ox < 0 || oz < 0 || ox + 4 >= WorldGen.W || oz + 4 >= WorldGen.D) return false;
        for (int i = 1; i <= 3; i++) {
            if (getBlock(ox + i, fy, oz) != 68 || getBlock(ox + i, fy, oz + 4) != 68 ||
                getBlock(ox, fy, oz + i) != 68 || getBlock(ox + 4, fy, oz + i) != 68) return false;
        }
        return true;
    }

    private boolean tryLightEndPortal(int fx, int fy, int fz) {
        if (fy < 0 || fy >= WorldGen.H) return false;
        for (int ox = fx - 4; ox <= fx; ox++) {
            for (int oz = fz - 4; oz <= fz; oz++) {
                boolean onEdge = ((fz == oz || fz == oz + 4) && fx >= ox + 1 && fx <= ox + 3) ||
                                 ((fx == ox || fx == ox + 4) && fz >= oz + 1 && fz <= oz + 3);
                if (!onEdge || !isEndPortalRingComplete(ox, fy, oz)) continue;
                portalUpdating = true;
                for (int dz = 1; dz <= 3; dz++)
                    for (int dx = 1; dx <= 3; dx++)
                        setBlock(ox + dx, fy, oz + dz, (byte) 69);
                portalUpdating = false;
                MenuUI.showMsg(MenuUI.MSG_END_PORTAL_LIT);
                return true;
            }
        }
        return false;
    }

    private int[] findTouchedPortalBlock() {
        int y0 = fl(py + 0.05f), y1 = fl(py + getPlayerHeight() - 0.1f);
        float r = 0.28f;
        int x0 = fl(px - r), x1 = fl(px + r), z0 = fl(pz - r), z1 = fl(pz + r);
        for (int yy = y0; yy <= y1; yy++)
            for (int zz = z0; zz <= z1; zz++)
                for (int xx = x0; xx <= x1; xx++) {
                    byte b = getBlock(xx, yy, zz);
                    if (b == 51 || b == 69) return new int[]{xx, yy, zz, b};
                }
        return null;
    }

    private int[] findPortalFrame(int tx, int ty, int tz) {
        int W = WorldGen.W, H = WorldGen.H, D = WorldGen.D;
        boolean hasX = (getBlock(tx - 1, ty, tz) == 51 || getBlock(tx + 1, ty, tz) == 51);
        boolean hasZ = (getBlock(tx, ty, tz - 1) == 51 || getBlock(tx, ty, tz + 1) == 51);
        boolean axisX = !(hasZ && !hasX);
        int minY = ty, maxY = ty;
        while (minY > 1 && getBlock(tx, minY - 1, tz) == 51) minY--;
        while (maxY < H - 2 && getBlock(tx, maxY + 1, tz) == 51) maxY++;
        int ph = Math.max(3, Math.min(21, maxY - minY + 1));

        int minH = axisX ? tx : tz, maxH = minH;
        if (axisX) {
            while (minH > 1 && getBlock(minH - 1, ty, tz) == 51) minH--;
            while (maxH < W - 2 && getBlock(maxH + 1, ty, tz) == 51) maxH++;
        } else {
            while (minH > 1 && getBlock(tx, ty, minH - 1) == 51) minH--;
            while (maxH < D - 2 && getBlock(tx, ty, maxH + 1) == 51) maxH++;
        }
        int pw = Math.max(2, Math.min(21, maxH - minH + 1));
        int minX = axisX ? minH : tx, minZ = axisX ? tz : minH;
        if (axisX) {
            minX = Math.max(1, Math.min(minX, Math.max(1, W - 1 - pw)));
            minZ = Math.max(1, Math.min(minZ, D - 2));
        } else {
            minZ = Math.max(1, Math.min(minZ, Math.max(1, D - 1 - pw)));
            minX = Math.max(1, Math.min(minX, W - 2));
        }
        minY = Math.max(2, Math.min(minY, Math.max(2, H - 2 - ph)));
        return new int[]{minX, minY, minZ, axisX ? 1 : 0, pw, ph};
    }

    private static boolean isProtectedStructureBlock(byte b) { return isChest(b) || b == 64; }

    private void ensurePortalAt(int minX, int minY, int minZ, boolean axisX, int pw, int ph) {
        boolean alreadyExists = true;
        for (int y = minY; y < minY + ph && alreadyExists; y++)
            for (int h = 0; h < pw; h++)
                if (getBlock(axisX ? (minX + h) : minX, y, axisX ? minZ : (minZ + h)) != 51) { alreadyExists = false; break; }
        if (alreadyExists) return;

        portalUpdating = true;
        for (int h = -1; h <= pw; h++) {
            int cx = axisX ? (minX + h) : minX, cz = axisX ? minZ : (minZ + h);
            if (!isProtectedStructureBlock(getBlock(cx, minY - 1, cz))) setBlock(cx, minY - 1, cz, (byte) 30);
            if (!isProtectedStructureBlock(getBlock(cx, minY + ph, cz))) setBlock(cx, minY + ph, cz, (byte) 30);
        }
        for (int y = minY; y < minY + ph; y++) {
            int lx = axisX ? (minX - 1) : minX, lz = axisX ? minZ : (minZ - 1);
            int rx = axisX ? (minX + pw) : minX, rz = axisX ? minZ : (minZ + pw);
            if (!isProtectedStructureBlock(getBlock(lx, y, lz))) setBlock(lx, y, lz, (byte) 30);
            if (!isProtectedStructureBlock(getBlock(rx, y, rz))) setBlock(rx, y, rz, (byte) 30);
        }
        for (int h = 0; h < pw; h++) {
            int cx = axisX ? (minX + h) : minX, cz = axisX ? minZ : (minZ + h);
            for (int y = minY; y < minY + ph; y++)
                if (!isProtectedStructureBlock(getBlock(cx, y, cz))) setBlock(cx, y, cz, (byte) 51);
            int s1x = axisX ? cx : (cx - 1), s1z = axisX ? (cz - 1) : cz;
            int s2x = axisX ? cx : (cx + 1), s2z = axisX ? (cz + 1) : cz;
            if (isPassableBlock(getBlock(s1x, minY - 1, s1z))) setBlock(s1x, minY - 1, s1z, (byte) 30);
            if (isPassableBlock(getBlock(s2x, minY - 1, s2z))) setBlock(s2x, minY - 1, s2z, (byte) 30);
            for (int y = minY; y < minY + Math.min(2, ph); y++) {
                if (!isProtectedStructureBlock(getBlock(s1x, y, s1z))) setBlock(s1x, y, s1z, (byte) 0);
                if (!isProtectedStructureBlock(getBlock(s2x, y, s2z))) setBlock(s2x, y, s2z, (byte) 0);
            }
        }
        portalUpdating = false;
    }

    private void activateDim(byte[] target, int[] rots, int dimIdx) {
        blocks = target;
        WorldGen.initWater(WorldGen.W * WorldGen.H * WorldGen.D);
        if (rots != null) WorldGen.applyRotations(blocks, rots);
        rebuildRoofHeight();
        selectDimensionRefs(dimIdx);
    }

    private synchronized void switchDimension(int tx, int ty, int tz) {
        if (inEnd) {
            endBlocks = blocks; endRot = WorldGen.extractRotations(blocks);
            inEnd = false; WorldGen.setSize(overworldSize);
            if (overworldBlocks == null) overworldBlocks = WorldGen.generate(overworldSize, 0, null);
            blocks = overworldBlocks;
            WorldGen.initWater(WorldGen.W * WorldGen.H * WorldGen.D);
            WorldGen.applyRotations(blocks, overworldRot);
        }
        int[] frame = findPortalFrame(tx, ty, tz);
        int minX = frame[0], minY = frame[1], minZ = frame[2], pw = frame[4], ph = frame[5];
        boolean axisX = (frame[3] == 1);

        if (!inNether) {
            overworldBlocks = blocks; overworldRot = WorldGen.extractRotations(blocks);
            inNether = true; WorldGen.setSize(overworldSize);
            boolean freshlyGenerated = false;
            if (netherBlocks == null) {
                netherBlocks = WorldGen.generateNether(overworldSize, minX, minY, minZ, axisX, pw, ph);
                netherChests.clear();
                if (WorldGen.netherFortressChestX != -1) {
                    netherChestX = WorldGen.netherFortressChestX;
                    netherChestY = WorldGen.netherFortressChestY;
                    netherChestZ = WorldGen.netherFortressChestZ;
                    int[][] cData = new int[2][35];
                    cData[0][0] = 176; cData[1][0] = 16;
                    netherChests.put(posKey(netherChestX, netherChestY, netherChestZ), cData);
                    WorldGen.saveFortressChest(currentWorldName, netherChestX, netherChestY, netherChestZ, cData);
                }
                freshlyGenerated = true;
            }
            activateDim(netherBlocks, netherRot, 1);
            if (freshlyGenerated || spawners.size() == 0) scanSpawners();
            ensurePortalAt(minX, minY, minZ, axisX, pw, ph);
            MenuUI.showMsg(MenuUI.MSG_ENTER_NETHER);
        } else {
            netherBlocks = blocks; netherRot = WorldGen.extractRotations(blocks);
            inNether = false; WorldGen.setSize(overworldSize);
            if (overworldBlocks == null) overworldBlocks = WorldGen.generate(overworldSize, 0, null);
            activateDim(overworldBlocks, overworldRot, 0);
            ensurePortalAt(minX, minY, minZ, axisX, pw, ph);
            MenuUI.showMsg(MenuUI.MSG_ENTER_OVERWORLD);
        }
        renderer.markVisDirty(); renderer.forceLightUpdate();
        px = axisX ? (minX + pw * 0.5f) : (minX + 0.5f);
        pz = axisX ? (minZ + 0.5f) : (minZ + pw * 0.5f);
        py = minY + 0.05f;
        resetSessionVars(true);
        SoundManager.play(SoundManager.SND_PORTAL);
    }

    private boolean trySpawnEndermanNear(float minDist, float maxDist, boolean isNether) {
        int W = WorldGen.W, H = WorldGen.H, D = WorldGen.D;
        for (int attempt = 0; attempt < 8; attempt++) {
            float ang = rnd.nextFloat() * WorldGen.TWO_PI;
            float dist = minDist + rnd.nextFloat() * Math.max(0.5f, maxDist - minDist);
            int mx = fl(px + (float) Math.sin(ang) * dist), mz = fl(pz + (float) Math.cos(ang) * dist);
            if (mx < 1 || mx >= W - 1 || mz < 1 || mz >= D - 1) continue;
            int yStart = isNether ? 30 : Math.min(H - 4, WorldGen.END_SURFACE_Y + 3);
            int yEnd = isNether ? 8 : Math.max(2, WorldGen.END_SURFACE_Y - 3);
            for (int y = yStart; y >= yEnd; y--) {
                byte ground = getBlock(mx, y - 1, mz);
                if (ground == 0 || ground == 18 || ground == 32 || ground == 44 || ground == 51 || ground == 69 || isPassableBlock(ground)) continue;
                if (!isNether && ground != 63) continue;
                if (getBlock(mx, y, mz) == 0 && getBlock(mx, y + 1, mz) == 0 && getBlock(mx, y + 2, mz) == 0) {
                    mobs.addElement(new Mob(Mob.TYPE_ENDERMAN, mx + 0.5f, y + 0.05f, mz + 0.5f));
                    return true;
                }
            }
        }
        return false;
    }

    private void spawnEndCrystalsFromTowers() {
        for (int i = 0; i < WorldGen.endTowerCount; i++) {
            mobs.addElement(new Mob(Mob.TYPE_CRYSTAL, WorldGen.endTowerX[i] + 0.5f, WorldGen.endTowerY[i] + 1.0f, WorldGen.endTowerZ[i] + 0.5f));
        }
    }

    private int countEndCrystals() {
        int cnt = 0;
        for (int i = 0; i < mobs.size(); i++) if (((Mob) mobs.elementAt(i)).type == Mob.TYPE_CRYSTAL) cnt++;
        return cnt;
    }

    private Mob findActiveDragon() {
        for (int i = 0; i < mobs.size(); i++) {
            Mob m = (Mob) mobs.elementAt(i);
            if (m.type == Mob.TYPE_DRAGON) return m;
        }
        return null;
    }

    private void spawnEnderDragon() {
        if (findActiveDragon() != null) return;
        Mob dragon = new Mob(Mob.TYPE_DRAGON, WorldGen.endIslandCenterX + 0.5f,
            Math.min(WorldGen.H - 4.0f, WorldGen.END_SURFACE_Y + 9.0f),
            Math.max(3.0f, WorldGen.endIslandCenterZ + 0.5f - 8.0f));
        dragon.dragonState = 0;
        dragon.dragonTimer = 240 + rnd.nextInt(100);
        dragon.dragonAngle = rnd.nextFloat() * WorldGen.TWO_PI;
        mobs.addElement(dragon);
        lastDragonHealTime = System.currentTimeMillis();
    }

    private void setEndReturnPortalLit(boolean lit) {
        if (blocks == null || blocks.length < WorldGen.W * WorldGen.H * WorldGen.D) return;
        int cx = WorldGen.endReturnPortalX, cy = WorldGen.endReturnPortalY, cz = WorldGen.endReturnPortalZ;
        if (cx <= 0 || cz <= 0 || cx >= WorldGen.W - 1 || cz >= WorldGen.D - 1) {
            cx = WorldGen.W / 2; cy = WorldGen.END_SURFACE_Y; cz = WorldGen.D / 2;
            WorldGen.endReturnPortalX = cx; WorldGen.endReturnPortalY = cy; WorldGen.endReturnPortalZ = cz;
        }
        byte innerId = lit ? (byte) 69 : (byte) 0;
        portalUpdating = true;
        for (int dz = -1; dz <= 1; dz++)
            for (int dx = -1; dx <= 1; dx++)
                setBlock(cx + dx, cy, cz + dz, innerId);
        portalUpdating = false;
        WorldGen.setEndReturnPortalLit(blocks, WorldGen.W, lit);
    }

    private void spawnInitialEndermen() {
        int W = WorldGen.W, D = WorldGen.D, target = Math.min(6, Math.max(2, maxEntities / 3)), spawned = 0;
        for (int attempt = 0; attempt < 32 && spawned < target; attempt++) {
            float ang = rnd.nextFloat() * WorldGen.TWO_PI, dist = 5f + rnd.nextFloat() * 9f;
            int mx = fl(WorldGen.endIslandCenterX + (float) Math.sin(ang) * dist);
            int mz = fl(WorldGen.endIslandCenterZ + (float) Math.cos(ang) * dist);
            if (mx < 2 || mx >= W - 2 || mz < 2 || mz >= D - 2) continue;
            for (int y = WorldGen.END_SURFACE_Y + 3; y >= WorldGen.END_SURFACE_Y - 2; y--) {
                if (getBlock(mx, y - 1, mz) == 63 && getBlock(mx, y, mz) == 0 && getBlock(mx, y + 1, mz) == 0 && getBlock(mx, y + 2, mz) == 0) {
                    mobs.addElement(new Mob(Mob.TYPE_ENDERMAN, mx + 0.5f, y + 0.05f, mz + 0.5f));
                    spawned++; break;
                }
            }
        }
    }

    private synchronized void switchEndDimension() {
        if (!inEnd) {
            endReturnFromNether = inNether;
            endReturnX = px; endReturnY = py; endReturnZ = pz;
            if (inNether) { netherBlocks = blocks; netherRot = WorldGen.extractRotations(blocks); inNether = false; }
            else { overworldBlocks = blocks; overworldRot = WorldGen.extractRotations(blocks); }
            inEnd = true;
            if (endBlocks == null || endBlocks.length < WorldGen.getEndSize(endSize) * WorldGen.H * WorldGen.getEndSize(endSize)) {
                endSize = WorldGen.getEndSize(overworldSize);
                endBlocks = WorldGen.generateEnd(endSize);
                WorldGen.setSize(endSize);
                endRot = null;
                endMobs.removeAllElements(); endDrops.removeAllElements(); endArrows.removeAllElements();
                endSpawners.removeAllElements(); endChests.clear();
                endNeedsCrystalScan = false;
                activateDim(endBlocks, null, 2);
                spawnEndCrystalsFromTowers();
                spawnInitialEndermen();
                if (!endDragonDefeated) { setEndReturnPortalLit(false); spawnEnderDragon(); }
            } else {
                endSize = WorldGen.getEndSize(endSize);
                WorldGen.setSize(endSize);
                activateDim(endBlocks, endRot, 2);
                if (endNeedsCrystalScan) {
                    WorldGen.scanEndTowers(endBlocks, endSize);
                    if (endMobs.size() == 0) { spawnEndCrystalsFromTowers(); spawnInitialEndermen(); }
                    endNeedsCrystalScan = false;
                }
                if (!endDragonDefeated) { setEndReturnPortalLit(false); if (findActiveDragon() == null) spawnEnderDragon(); }
                lastDragonHealTime = System.currentTimeMillis();
            }
            px = WorldGen.endSpawnX + 0.5f; py = WorldGen.endSpawnY + 0.05f; pz = WorldGen.endSpawnZ + 0.5f;
            yaw = PI; pitch = 0.08f;
            MenuUI.showMsg(MenuUI.MSG_ENTER_END);
        } else {
            endBlocks = blocks; endRot = WorldGen.extractRotations(blocks);
            inEnd = false; WorldGen.setSize(overworldSize);
            if (endReturnFromNether && netherBlocks != null) {
                inNether = true; activateDim(netherBlocks, netherRot, 1); MenuUI.showMsg(MenuUI.MSG_ENTER_NETHER);
            } else {
                inNether = false;
                if (overworldBlocks == null) overworldBlocks = WorldGen.generate(overworldSize, 0, null);
                activateDim(overworldBlocks, overworldRot, 0); MenuUI.showMsg(MenuUI.MSG_ENTER_OVERWORLD);
            }
            if (endReturnX >= 0f && endReturnZ >= 0f && endReturnX < WorldGen.W && endReturnZ < WorldGen.D) {
                px = endReturnX; py = endReturnY; pz = endReturnZ;
            } else resetPlayerPosToCenter();
        }
        renderer.markVisDirty(); renderer.forceLightUpdate();
        resetSessionVars(true);
        SoundManager.play(SoundManager.SND_PORTAL);
    }

    private int getMobTypeFromEgg(int item) {
        switch (item) {
            case 102: return Mob.TYPE_CHICKEN;
            case 110: return Mob.TYPE_PIG;
            case 171: return Mob.TYPE_ZOMBIE;
            case 172: return Mob.TYPE_SKELETON;
            case 173: return Mob.TYPE_BLAZE;
            case 190: return Mob.TYPE_MAGMA;
            default: return -1;
        }
    }

    private void setSpawnerMob(int x, int y, int z, int mobType) {
        for (int i = 0; i < spawners.size(); i++) {
            int[] sp = (int[]) spawners.elementAt(i);
            if (sp[0] == x && sp[1] == y && sp[2] == z) { sp[3] = mobType; sp[4] = 40; return; }
        }
        spawners.addElement(new int[]{x, y, z, mobType, 40});
    }

    private void removeSpawner(int x, int y, int z) {
        for (int i = spawners.size() - 1; i >= 0; i--) {
            int[] sp = (int[]) spawners.elementAt(i);
            if (sp[0] == x && sp[1] == y && sp[2] == z) spawners.removeElementAt(i);
        }
    }

    private void fillDungeonChestLoot(int[][] data) {
        if (data == null || data.length < 2) return;
        int nLoot = DUNGEON_LOOT.length / 3;
        int stacks = 5 + rnd.nextInt(5);
        for (int s = 0; s < stacks; s++) {
            int slot = rnd.nextInt(35);
            for (int tries = 0; tries < 10 && data[0][slot] != 0; tries++) slot = rnd.nextInt(35);
            if (data[0][slot] != 0) continue;
            int idx = rnd.nextInt(nLoot) * 3;
            int itemId = DUNGEON_LOOT[idx], minC = DUNGEON_LOOT[idx + 1], maxC = DUNGEON_LOOT[idx + 2];
            data[0][slot] = itemId;
            data[1][slot] = (getMaxStack(itemId) == 1) ? 1 : (minC + rnd.nextInt(maxC - minC + 1));
        }
    }

    private void populateDungeonChests() {
        dungeonChest1X = WorldGen.dungeonChest1X; dungeonChest1Y = WorldGen.dungeonChest1Y; dungeonChest1Z = WorldGen.dungeonChest1Z;
        dungeonChest2X = WorldGen.dungeonChest2X; dungeonChest2Y = WorldGen.dungeonChest2Y; dungeonChest2Z = WorldGen.dungeonChest2Z;
        int[][] d1 = null, d2 = null;
        if (dungeonChest1X != -1) {
            d1 = new int[2][35]; fillDungeonChestLoot(d1);
            overworldChests.put(posKey(dungeonChest1X, dungeonChest1Y, dungeonChest1Z), d1);
        }
        if (dungeonChest2X != -1) {
            d2 = new int[2][35]; fillDungeonChestLoot(d2);
            overworldChests.put(posKey(dungeonChest2X, dungeonChest2Y, dungeonChest2Z), d2);
        }
        if (dungeonChest1X != -1 || dungeonChest2X != -1) {
            WorldGen.saveDungeonChests(currentWorldName,
                dungeonChest1X, dungeonChest1Y, dungeonChest1Z, d1,
                dungeonChest2X, dungeonChest2Y, dungeonChest2Z, d2);
        }
    }

    private void scanSpawners() {
        spawners.removeAllElements();
        if (blocks == null) return;
        int idx = 0;
        for (int y = 0; y < WorldGen.H; y++)
            for (int z = 0; z < WorldGen.D; z++)
                for (int x = 0; x < WorldGen.W; x++, idx++)
                    if (blocks[idx] == 64) {
                        int mType = (!inNether && !inEnd &&
                            ((x == WorldGen.dungeonSpawnerX && y == WorldGen.dungeonSpawnerY && z == WorldGen.dungeonSpawnerZ) ||
                             (y > 0 && getBlock(x, y - 1, z) == 12))) ? Mob.TYPE_SPIDER : Mob.TYPE_BLAZE;
                        spawners.addElement(new int[]{x, y, z, mType, 40});
                    }
    }

    private void tickSpawners() {
        if (spawners.size() == 0) return;
        float eyeY = py + getEyeHeight();
        int loadedR = renderDist, loadedRSq = loadedR * loadedR, loadedMobs = -1;
        for (int i = spawners.size() - 1; i >= 0; i--) {
            int[] sp = (int[]) spawners.elementAt(i);
            int sx = sp[0], sy = sp[1], sz = sp[2];
            if (!WorldGen.inBounds(sx, sy, sz) || getBlock(sx, sy, sz) != 64) { spawners.removeElementAt(i); continue; }
            float dx = (sx + 0.5f) - px, dy = (sy + 0.5f) - eyeY, dz = (sz + 0.5f) - pz;
            float horizDistSq = dx * dx + dz * dz;
            if (horizDistSq > loadedRSq || Math.abs(dx) > loadedR || Math.abs(dy) > loadedR || Math.abs(dz) > loadedR || horizDistSq + dy * dy > 25.0f) continue;
            if (loadedMobs < 0) loadedMobs = countMobsInLoadedZone();
            if (loadedMobs >= maxEntities) continue;
            if (--sp[4] <= 0) {
                sp[4] = 80 + rnd.nextInt(60);
                for (int attempt = 0; attempt < 6; attempt++) {
                    int mx = sx + rnd.nextInt(5) - 2, my = sy + rnd.nextInt(3) - 1, mz = sz + rnd.nextInt(5) - 2;
                    if (!WorldGen.inBounds(mx, my, mz) || my < 1 || my >= WorldGen.H - 2) continue;
                    if (isPassableBlock(getBlock(mx, my, mz)) && isPassableBlock(getBlock(mx, my + 1, mz))) {
                        float mxF = mx + 0.5f, mzF = mz + 0.5f;
                        mobs.addElement(new Mob(sp[3], mxF, my + 0.05f, mzF));
                        if (isInLoadedZone(mxF, mzF)) loadedMobs++;
                        break;
                    }
                }
            }
        }
    }

    private void updateRaycast() {
        hitX = -1; placeX = -1;
        float sinY = (float) Math.sin(yaw), cosY = (float) Math.cos(yaw);
        float sinP = (float) Math.sin(pitch), cosP = (float) Math.cos(pitch);
        float vx = sinY * cosP, vyDir = -sinP, vz = cosY * cosP;
        float rx = px, ry = py + getEyeHeight(), rz = pz;
        int lastX = fl(rx), lastY = fl(ry), lastZ = fl(rz);
        for (int i = 0; i < 45; i++) {
            rx += vx * 0.1f; ry += vyDir * 0.1f; rz += vz * 0.1f;
            int bx = fl(rx), by = fl(ry), bz = fl(rz);
            byte b = getBlock(bx, by, bz), below = getBlock(bx, by - 1, bz);
            if ((b != 0 && b != 18 && b != 32) || below == 49 || below == 52) {
                hitX = bx; hitY = by; hitZ = bz;
                placeX = lastX; placeY = lastY; placeZ = lastZ;
                return;
            }
            lastX = bx; lastY = by; lastZ = bz;
        }
    }

    protected synchronized void paint(Graphics g) {
        int sw = getWidth(), sh = getHeight();
        switch (state) {
            case ST_GAME:
                boolean headInWater = (getBlock(fl(px), fl(py + getEyeHeight()), fl(pz)) == 18);
                renderer.render(g, sw, sh, resScale, blocks, WorldGen.liqLvl, drops, mobs, arrows, spawners, px, py + getEyeHeight(), pz, yaw, pitch, renderDist, lodDist, worldTime, hitX, hitY, hitZ, headInWater, portalTicks, inNether, inEnd, activePortalType);
                Mob activeDragon = findActiveDragon();
                int dragonHp = activeDragon != null ? Math.max(0, Math.min(Mob.DRAGON_MAX_HP, activeDragon.hp)) : -1;
                boolean dragonHealing = (dragonHp > 0 && countEndCrystals() > 0);
                MenuUI.drawHUD(g, sw, sh, invItem, invCount, selectedSlot, renderer, crouching, breakTicks, breakMaxTicks, showFps, currentFps, isCreative, hp, hunger, hudSize, dragonHp, Mob.DRAGON_MAX_HP, dragonHealing);
                break;
            case ST_MENU:
                MenuUI.drawMenu(g, sw, sh, menuIdx);
                if (lastSaveError != null) MenuUI.drawErrorBanner(g, sw, sh, lastSaveError);
                break;
            case ST_SETTINGS:
                MenuUI.drawSettings(g, sw, sh, SoundManager.ENABLE_SOUND && SoundManager.enabled, showFps, resScale, hudSize, renderDist, lodDist, camTapMode, cheatsEnabled, settingsFromPause, settingsIdx);
                break;
            case ST_CHEATS: MenuUI.drawCheatsMenu(g, sw, sh, worldTime, isCreative, cheatsIdx); break;
            case ST_GAMERULES: MenuUI.drawGamerulesMenu(g, sw, sh, maxEntities, keepInventory, gameruleIdx); break;
            case ST_WORLDS: MenuUI.drawWorlds(g, sw, sh, worlds, worldIdx); break;
            case ST_DEL_WORLD: MenuUI.drawDeleteConfirm(g, sw, sh, (String) worlds.elementAt(worldIdx - 1)); break;
            case ST_CREATE: MenuUI.drawCreate(g, sw, sh, newWorldName, newWorldSize, templateType, isCreative, customPattern, createIdx); break;
            case ST_PAUSE: MenuUI.drawPause(g, sw, sh, pauseIdx); break;
            case ST_INV: MenuUI.drawInv(g, sw, sh, isCreative, invTab, invCursor, heldSlot, dropHoldTicks, DROP_HOLD_MAX, invItem, invCount, armorItem, menuSlot, craftItem, craftCount, craftOutItem, craftOutCount, renderer); break;
            case ST_WORKBENCH: MenuUI.drawWorkbench(g, sw, sh, wbCursor, wbItem, wbCount, wbOutItem, wbOutCount, invItem, invCount, menuSlot, renderer); break;
            case ST_FURNACE: MenuUI.drawFurnace(g, sw, sh, furnCursor, furnInItem, furnInCount, furnFuelItem, furnFuelCount, furnOutItem, furnOutCount, furnBurnTicks, furnBurnMax, furnCookTicks, furnCookMax, invItem, invCount, menuSlot, renderer); break;
            case ST_CHEST: MenuUI.drawChest(g, sw, sh, chestCursor, chestItem, chestCount, invItem, invCount, menuSlot, renderer); break;
            case ST_CHAT: MenuUI.drawChat(g, sw, sh, chat); break;
            case ST_DEAD: MenuUI.drawDead(g, sw, sh); break;
        }
    }

    private int getFacingDir() {
        float sx = (float) Math.sin(yaw), cz = (float) Math.cos(yaw);
        return (Math.abs(cz) >= Math.abs(sx)) ? (cz > 0 ? 0 : 1) : (sx > 0 ? 2 : 3);
    }

    private boolean consumeItemFromInv(int itemId) {
        for (int i = 29; i >= 0; i--) {
            if (invItem[i] == itemId && invCount[i] > 0) { decSlot(i); return true; }
        }
        return false;
    }

    private void furnSlot(int slot, int hotIdx) {
        if (slot == 0) {
            if (furnInItem > 0 && furnInCount > 0) { addItemToInventory(furnInItem); if (--furnInCount <= 0) furnInItem = 0; }
            else if (invItem[hotIdx] > 0 && invCount[hotIdx] > 0) { furnInItem = invItem[hotIdx]; furnInCount = 1; decSlot(hotIdx); }
        } else {
            if (furnFuelItem > 0 && furnFuelCount > 0) { addItemToInventory(furnFuelItem); if (--furnFuelCount <= 0) furnFuelItem = 0; }
            else if (invItem[hotIdx] > 0 && invCount[hotIdx] > 0) { furnFuelItem = invItem[hotIdx]; furnFuelCount = 1; decSlot(hotIdx); }
        }
        click();
    }

    private void loadSelectedWorld() {
        currentWorldName = (String) worlds.elementAt(worldIdx - 1);
        lastSaveError = null;
        resetDimensionState();
        overworldBlocks = WorldGen.loadWorld(currentWorldName);
        boolean loadFailed = (overworldBlocks == null);
        if (loadFailed) overworldBlocks = WorldGen.generate(16, 0, null);
        overworldSize = WorldGen.W;
        int[] dc = WorldGen.loadDungeonChests(currentWorldName, overworldChests);
        if (dc != null) {
            dungeonChest1X = dc[0]; dungeonChest1Y = dc[1]; dungeonChest1Z = dc[2];
            dungeonChest2X = dc[3]; dungeonChest2Y = dc[4]; dungeonChest2Z = dc[5];
        }
        netherBlocks = WorldGen.loadNether(currentWorldName);
        if (netherBlocks != null) {
            int[] fc = WorldGen.loadFortressChest(currentWorldName, netherChests);
            if (fc != null) { netherChestX = fc[0]; netherChestY = fc[1]; netherChestZ = fc[2]; }
        }
        endBlocks = WorldGen.loadEnd(currentWorldName);
        if (endBlocks != null && endBlocks.length == WorldGen.endLastLoadedSize * WorldGen.H * WorldGen.endLastLoadedSize) {
            endSize = WorldGen.endLastLoadedSize; endNeedsCrystalScan = true;
        } else {
            endBlocks = null; endSize = WorldGen.getEndSize(overworldSize); endNeedsCrystalScan = false;
        }
        WorldGen.setSize(overworldSize);
        int[][] loadedRots = new int[3][];
        WorldGen.loadBlockRotations(currentWorldName, loadedRots);
        overworldRot = loadedRots[0]; netherRot = loadedRots[1]; endRot = loadedRots[2];
        activateDim(overworldBlocks, overworldRot, 0);
        renderer.markVisDirty(); renderer.forceLightUpdate();
        scanSpawners();
        int[] savedPlayer = WorldGen.loadPlayerData(currentWorldName, invItem, invCount, armorItem);
        if (savedPlayer != null) {
            selectedSlot = (savedPlayer[0] >= 0 && savedPlayer[0] <= 4) ? savedPlayer[0] : 0;
            menuSlot = 5 + selectedSlot;
            keepInventory = (savedPlayer[1] != 0);
            if (savedPlayer[2] >= 2 && savedPlayer[2] <= 256) maxEntities = savedPlayer[2];
            hp = 20; hunger = 20; isFlying = false; burnTicks = 0;
            heldSlot = -1; invOkHeld = false; dropHoldTicks = 0;
        } else {
            keepInventory = false;
            initInventoryForMode();
        }
        inWorldSession = true;
        spawnInitialMobs();
        resetPlayerPosToCenter();
        crouching = false;
        resetSessionVars(false);
        MenuUI.clearMsg();
        if (loadFailed) MenuUI.showMsg(MenuUI.tr("Ошибка загрузки мира!", "Failed to load world!"));
        state = ST_GAME;
    }

    private void createNewWorld() {
        currentWorldName = newWorldName;
        resetDimensionState();
        overworldBlocks = WorldGen.generate(newWorldSize, templateType, customPattern);
        overworldSize = WorldGen.W;
        netherBlocks = null; endBlocks = null;
        endSize = WorldGen.getEndSize(overworldSize); endNeedsCrystalScan = false;
        activateDim(overworldBlocks, null, 0);
        renderer.markVisDirty(); renderer.forceLightUpdate();
        spawners.removeAllElements();
        boolean savedOk = WorldGen.saveWorld(currentWorldName, overworldBlocks, overworldSize);
        lastSaveError = savedOk ? null : (WorldGen.lastError != null ? WorldGen.lastError : MenuUI.tr("Не удалось сохранить мир", "Failed to save world"));
        keepInventory = false;
        initInventoryForMode();
        populateDungeonChests();
        scanSpawners();
        inWorldSession = true;
        savePlayerState();
        spawnInitialMobs();
        resetPlayerPosToCenter();
        crouching = false;
        resetSessionVars(false);
        MenuUI.clearMsg();
        if (!savedOk) MenuUI.showMsg(lastSaveError);
        state = ST_GAME;
    }

    protected synchronized void keyPressed(int keyCode) {
        boolean isRightSoft = (keyCode == -7);

        if (state == ST_GAME) {
            if (isRightSoft) { click(); state = ST_CHAT; return; }
            switch (keyCode) {
                case KEY_NUM1: k1 = true; return;
                case KEY_NUM2: k2 = true; return;
                case KEY_NUM4: k4 = true; return;
                case KEY_NUM5: k5 = true; return;
                case KEY_NUM6: k6 = true; return;
                case KEY_NUM7: selectedSlot = (selectedSlot + 4) % 5; click(); return;
                case KEY_NUM9: selectedSlot = (selectedSlot + 1) % 5; click(); return;
                case KEY_NUM8:
                    if (isCreative && !k8) {
                        long now = System.currentTimeMillis();
                        if (now - lastJumpPressTime < 350) { isFlying = !isFlying; crouching = false; lastJumpPressTime = 0; }
                        else lastJumpPressTime = now;
                    }
                    k8 = true; return;
                case KEY_NUM0:
                    k0 = true;
                    if (!isFlying) { crouching = !crouching; if (!crouching && collides(px, py, pz)) crouching = true; }
                    return;
                case KEY_STAR:
                    invTab = 0; invCursor = 25 + selectedSlot; menuSlot = 5 + selectedSlot;
                    heldSlot = -1; invOkHeld = false; dropHoldTicks = 0;
                    click(); state = ST_INV; return;
                case KEY_POUND:
                    savePlayerState(); pauseIdx = 0; click(); state = ST_PAUSE; return;
                case KEY_NUM3:
                    handleUseKey(); return;
            }
            int action = ga(keyCode);
            if (camTapMode) {
                float step = 0.26f;
                if (action == UP) pitch = Math.max(-1.4f, pitch - step);
                else if (action == DOWN) pitch = Math.min(1.4f, pitch + step);
                else if (action == LEFT) yaw -= step;
                else if (action == RIGHT) yaw += step;
            } else {
                if (action == UP) kUp = true;
                else if (action == DOWN) kDown = true;
                else if (action == LEFT) kLeft = true;
                else if (action == RIGHT) kRight = true;
            }
            return;
        }

        int action = ga(keyCode);
        boolean ok = (action == FIRE || keyCode == KEY_NUM5);

        if (state == ST_CHEST || state == ST_WORKBENCH || state == ST_FURNACE || state == ST_INV) {
            if (keyCode == KEY_NUM7) { menuSlot = (menuSlot + 9) % 10; click(); return; }
            if (keyCode == KEY_NUM9) { menuSlot = (menuSlot + 1) % 10; click(); return; }
        }

        if (state == ST_CHEST) {
            if (keyCode == KEY_POUND || keyCode == KEY_STAR) { click(); state = ST_GAME; return; }
            if (action == LEFT) { chestCursor = (chestCursor + 34) % 35; click(); }
            else if (action == RIGHT) { chestCursor = (chestCursor + 1) % 35; click(); }
            else if (action == UP) { chestCursor = (chestCursor + 28) % 35; click(); }
            else if (action == DOWN) { chestCursor = (chestCursor + 7) % 35; click(); }
            else if (ok) {
                int hotIdx = 20 + menuSlot;
                int ti = chestItem[chestCursor], tc = chestCount[chestCursor];
                chestItem[chestCursor] = invItem[hotIdx]; chestCount[chestCursor] = invCount[hotIdx];
                invItem[hotIdx] = ti; invCount[hotIdx] = tc;
                click();
            }
            return;
        }
        if (state == ST_WORKBENCH) {
            if (keyCode == KEY_POUND || keyCode == KEY_STAR) {
                returnGridItems(wbItem, wbCount); wbOutItem = 0; wbOutCount = 0; click(); state = ST_GAME; return;
            }
            if (action == LEFT) { wbCursor = (wbCursor + 9) % 10; click(); }
            else if (action == RIGHT) { wbCursor = (wbCursor + 1) % 10; click(); }
            else if (action == UP) { wbCursor = (wbCursor < 9) ? ((wbCursor + 6) % 9) : 0; click(); }
            else if (action == DOWN) { wbCursor = (wbCursor < 9) ? ((wbCursor + 3) % 9) : 0; click(); }
            else if (ok) {
                if (wbCursor < 9) { swapGridSlot(wbItem, wbCount, wbCursor, 20 + menuSlot); checkCraftingGrid(wbItem, wbCount, 3, true); }
                else takeCraftOut(wbItem, wbCount, wbOutItem, wbOutCount, 9, true);
            }
            return;
        }
        if (state == ST_FURNACE) {
            if (keyCode == KEY_POUND || keyCode == KEY_STAR) { click(); state = ST_GAME; return; }
            if (action == UP || action == DOWN) { furnCursor = (furnCursor == 0) ? 1 : 0; click(); }
            else if (action == RIGHT) { furnCursor = 2; click(); }
            else if (action == LEFT && furnCursor == 2) { furnCursor = 0; click(); }
            else if (ok) {
                if (furnCursor < 2) furnSlot(furnCursor, 20 + menuSlot);
                else if (furnOutItem > 0 && furnOutCount > 0) {
                    addItemToInventory(furnOutItem);
                    if (--furnOutCount <= 0) furnOutItem = 0;
                    SoundManager.play(SoundManager.SND_CRAFT);
                }
            }
            return;
        }
        if (state == ST_INV) {
            int maxTabs = isCreative ? 5 : 3;
            if (keyCode == KEY_STAR || keyCode == KEY_POUND) {
                returnGridItems(craftItem, craftCount); craftOutItem = 0; craftOutCount = 0;
                heldSlot = -1; invOkHeld = false; dropHoldTicks = 0; click(); state = ST_GAME; return;
            }
            if (keyCode == KEY_NUM1 || keyCode == KEY_NUM3) {
                invTab = (invTab + (keyCode == KEY_NUM1 ? maxTabs - 1 : 1)) % maxTabs;
                invCursor = 0; heldSlot = -1; invOkHeld = false; dropHoldTicks = 0; click(); return;
            }
            handleInventoryAction(action, keyCode);
            return;
        }
        if (state == ST_CHAT) {
            if (keyCode == KEY_POUND) { click(); state = ST_GAME; return; }
            if (isRightSoft) { chat.insertChatSuggestion(); click(); return; }
            Vector sugs = chat.getChatSuggestions();
            if (sugs.size() > 0) chat.chatSugIdx = nav(chat.chatSugIdx, sugs.size(), action);
            if (keyCode == KEY_NUM5) { click(); chat.submitChat(this); renderer.forceLightUpdate(); state = ST_GAME; }
            else if (action == FIRE) { click(); midlet.openInput(MenuUI.tr("Чат / команда", "Chat / command"), chat.chatDraft, 80, false, INP_CHAT); }
            return;
        }

        if (state == ST_PAUSE) {
            pauseIdx = nav(pauseIdx, 3, action);
            if (ok) {
                click();
                if (pauseIdx == 0) state = ST_GAME;
                else if (pauseIdx == 1) { settingsFromPause = true; settingsIdx = 0; state = ST_SETTINGS; }
                else { saveWorldState(); inWorldSession = false; MenuUI.clearMsg(); state = ST_MENU; }
            }
        } else if (state == ST_MENU) {
            menuIdx = nav(menuIdx, 3, action);
            if (ok) {
                click();
                if (menuIdx == 0) { worlds = WorldGen.listWorlds(); worldIdx = 0; state = ST_WORLDS; }
                else if (menuIdx == 1) { settingsFromPause = false; settingsIdx = 0; state = ST_SETTINGS; }
                else midlet.destroyApp(true);
            }
        } else if (state == ST_SETTINGS) {
            int sndOff = SoundManager.ENABLE_SOUND ? 1 : 0;
            int maxOpt = ((settingsFromPause && cheatsEnabled) ? 10 : 9) + sndOff;
            if (keyCode == KEY_POUND) { click(); state = settingsFromPause ? ST_PAUSE : ST_MENU; return; }
            settingsIdx = nav(settingsIdx, maxOpt, action);
            if (ok) {
                int opt = settingsIdx;
                if (SoundManager.ENABLE_SOUND && opt == 0) {
                    SoundManager.enabled = !SoundManager.enabled;
                    if (SoundManager.enabled) click(); else SoundManager.stop();
                    return;
                }
                opt -= sndOff; click();
                switch (opt) {
                    case 0: showFps = !showFps; break;
                    case 1: resScale = resScale == 100 ? 50 : (resScale == 50 ? 25 : (resScale == 25 ? 15 : (resScale == 15 ? 10 : 100))); break;
                    case 2: Renderer3D.interlace = !Renderer3D.interlace; break;
                    case 3: midlet.openInput(MenuUI.tr("Размер HUD (50-300)", "HUD Size (50-300)"), String.valueOf(hudSize), 3, true, INP_HUD_SIZE); break;
                    case 4: midlet.openInput(MenuUI.tr("Текстуры (2-256)", "Textures (2-256)"), String.valueOf(renderDist), 3, true, INP_RENDER); break;
                    case 5: midlet.openInput(MenuUI.tr("ЛОДы (2-256)", "LODs (2-256)"), String.valueOf(lodDist), 3, true, INP_LOD); break;
                    case 6: camTapMode = !camTapMode; break;
                    case 7: cheatsEnabled = !cheatsEnabled; break;
                    case 8:
                        if (settingsFromPause && cheatsEnabled) { cheatsIdx = 0; state = ST_CHEATS; break; }
                    default: state = settingsFromPause ? ST_PAUSE : ST_MENU; break;
                }
            }
        } else if (state == ST_CHEATS) {
            if (keyCode == KEY_POUND) { click(); state = ST_SETTINGS; return; }
            cheatsIdx = nav(cheatsIdx, 4, action);
            if (ok) {
                click();
                if (cheatsIdx == 0) midlet.openInput(MenuUI.tr("Время (0-24000)", "Time (0-24000)"), String.valueOf(worldTime), 5, true, INP_TIME);
                else if (cheatsIdx == 1) { isCreative = !isCreative; if (!isCreative) isFlying = false; }
                else if (cheatsIdx == 2) { gameruleIdx = 0; state = ST_GAMERULES; }
                else state = ST_SETTINGS;
            }
        } else if (state == ST_GAMERULES) {
            if (keyCode == KEY_POUND) { click(); state = ST_CHEATS; return; }
            gameruleIdx = nav(gameruleIdx, 3, action);
            if (ok) {
                click();
                if (gameruleIdx == 0) midlet.openInput(MenuUI.tr("Сущности (2-256)", "Entities (2-256)"), String.valueOf(maxEntities), 3, true, INP_ENTITYCOUNT);
                else if (gameruleIdx == 1) { keepInventory = !keepInventory; savePlayerState(); }
                else state = ST_CHEATS;
            }
        } else if (state == ST_WORLDS) {
            if (keyCode == KEY_POUND) { click(); state = ST_MENU; return; }
            if (keyCode == KEY_STAR && worldIdx > 0) { click(); state = ST_DEL_WORLD; return; }
            worldIdx = nav(worldIdx, worlds.size() + 1, action);
            if (ok) {
                click();
                if (worldIdx == 0) { newWorldName = "World" + (worlds.size() + 1); createIdx = 0; state = ST_CREATE; }
                else loadSelectedWorld();
            }
        } else if (state == ST_DEL_WORLD) {
            if (keyCode == KEY_POUND) { click(); state = ST_WORLDS; return; }
            if (ok) {
                click();
                String delName = (String) worlds.elementAt(worldIdx - 1);
                WorldGen.deleteWorld(delName); WorldGen.deletePlayerData(delName);
                WorldGen.deleteNether(delName); WorldGen.deleteEnd(delName);
                worlds = WorldGen.listWorlds(); worldIdx = 0; state = ST_WORLDS;
            }
        } else if (state == ST_CREATE) {
            if (keyCode == KEY_POUND) { click(); state = ST_WORLDS; return; }
            createIdx = nav(createIdx, 6, action);
            if (ok) {
                click();
                switch (createIdx) {
                    case 0: midlet.openInput(MenuUI.tr("Название мира", "World Name"), newWorldName, 20, false, INP_WNAME); break;
                    case 1: midlet.openInput(MenuUI.tr("Размер мира (8-256)", "World Size (8-256)"), String.valueOf(newWorldSize), 3, true, INP_WSIZE); break;
                    case 2: templateType = (templateType + 1) % 3; break;
                    case 3: isCreative = !isCreative; break;
                    case 4: if (templateType == 2) midlet.openInput(MenuUI.tr("Слои", "Layers"), customPattern, 120, false, INP_PATTERN); break;
                    case 5: createNewWorld(); break;
                }
            }
        } else if (state == ST_DEAD && ok) {
            click();
            hp = 20; hunger = 20;
            resetSessionVars(false);
            if ((inNether || inEnd) && overworldBlocks != null) {
                if (inNether) { netherBlocks = blocks; netherRot = WorldGen.extractRotations(blocks); }
                if (inEnd) { endBlocks = blocks; endRot = WorldGen.extractRotations(blocks); }
                inNether = false; inEnd = false;
                WorldGen.setSize(overworldSize);
                activateDim(overworldBlocks, overworldRot, 0);
                renderer.markVisDirty(); renderer.forceLightUpdate();
            }
            resetPlayerPosToCenter();
            savePlayerState();
            state = ST_GAME;
        }
    }

    private void handleUseKey() {
        int hotIdx = 25 + selectedSlot;
        int item = invItem[hotIdx], cnt = invCount[hotIdx];
        boolean emptyHand = (item <= 0 || cnt <= 0);

        if ((!crouching || emptyHand) && hitX != -1) {
            byte targetB = getBlock(hitX, hitY, hitZ);
            if (targetB == 49 || targetB == 52) { setBlock(hitX, hitY, hitZ, (byte) (targetB == 49 ? 52 : 49)); SoundManager.play(SoundManager.SND_DOOR); return; }
            byte belowB = getBlock(hitX, hitY - 1, hitZ);
            if (belowB == 49 || belowB == 52) { setBlock(hitX, hitY - 1, hitZ, (byte) (belowB == 49 ? 52 : 49)); SoundManager.play(SoundManager.SND_DOOR); return; }
            if (targetB == 16) { wbCursor = 0; menuSlot = 5 + selectedSlot; click(); state = ST_WORKBENCH; return; }
            if (isFurnace(targetB)) { furnX = hitX; furnY = hitY; furnZ = hitZ; furnCursor = 0; menuSlot = 5 + selectedSlot; click(); state = ST_FURNACE; return; }
            if (isChest(targetB)) { click(); openChestAt(hitX, hitY, hitZ); return; }
        }
        if (emptyHand) return;

        if ((item == 104 || item == 128 || item == 113 || item == 132 || item == 184) && hitX != -1) {
            byte hb = getBlock(hitX, hitY, hitZ);
            if ((hb == 1 || hb == 2) && getBlock(hitX, hitY + 1, hitZ) == 0) {
                setBlock(hitX, hitY, hitZ, (byte) 25); SoundManager.play(SoundManager.SND_PLACE); return;
            }
        }
        if (item == 151 && hitX != -1) {
            byte hb = getBlock(hitX, hitY, hitZ);
            if ((hb == 25 || hb == 26) && getBlock(hitX, hitY + 1, hitZ) == 0) {
                setBlock(hitX, hitY + 1, hitZ, (byte) 40); SoundManager.play(SoundManager.SND_PLACE);
                if (!isCreative) decSlot(hotIdx);
                return;
            }
        }
        if (item == 152) {
            if (hitX != -1) {
                byte hb = getBlock(hitX, hitY, hitZ);
                if (hb == 46 || hb == 65 || (hb >= 40 && hb <= 43)) { setBlock(hitX, hitY, hitZ, (byte) 44); SoundManager.play(SoundManager.SND_PLACE); return; }
            }
            if (placeX != -1 && WorldGen.inBounds(placeX, placeY, placeZ)) {
                byte pb = getBlock(placeX, placeY, placeZ);
                if (pb == 0 || pb == 46 || pb == 65 || (pb >= 40 && pb <= 43)) { setBlock(placeX, placeY, placeZ, (byte) 44); SoundManager.play(SoundManager.SND_PLACE); return; }
            }
            return;
        }
        if (item == 148) {
            if (countArrowsInLoadedZone() < maxEntities) {
                if (isCreative || consumeItemFromInv(147)) {
                    float sinY = (float) Math.sin(yaw), cosY = (float) Math.cos(yaw);
                    float sinP = (float) Math.sin(pitch), cosP = (float) Math.cos(pitch);
                    float spdA = 0.65f;
                    arrows.addElement(Mob.createArrow(px + sinY * 0.4f, py + getEyeHeight() - 0.1f, pz + cosY * 0.4f,
                        sinY * cosP * spdA, -sinP * spdA + 0.05f, cosY * cosP * spdA, true));
                } else MenuUI.showMsg(MenuUI.MSG_NO_ARROWS);
            } else MenuUI.showMsg(MenuUI.arrowLimit(maxEntities));
            return;
        }
        if (item == 165) {
            hp = 20; hunger = 20; SoundManager.play(SoundManager.SND_EAT);
            if (!isCreative) decSlot(hotIdx);
            return;
        }
        int foodGain = 0;
        switch (item) {
            case 125: case 149: foodGain = 3; break;
            case 134: case 138: foodGain = 2; break;
            case 117: case 133: case 139: foodGain = 1; break;
        }
        if (foodGain > 0 && (isCreative || hunger < 20)) {
            hunger = Math.min(20, hunger + foodGain); SoundManager.play(SoundManager.SND_EAT);
            if (!isCreative) decSlot(hotIdx);
            return;
        }
        int eggMobType = getMobTypeFromEgg(item);
        if (eggMobType != -1) {
            if (hitX != -1 && getBlock(hitX, hitY, hitZ) == 64) {
                setSpawnerMob(hitX, hitY, hitZ, eggMobType);
                if (!isCreative) decSlot(hotIdx);
                MenuUI.showMsg(MenuUI.MSG_SPAWNER_SET); return;
            }
            if (placeX != -1) {
                if (countMobsInLoadedZone() >= maxEntities) { MenuUI.showMsg(MenuUI.entityLimit(maxEntities)); return; }
                mobs.addElement(new Mob(eggMobType, placeX + 0.5f, placeY + 0.05f, placeZ + 0.5f));
                if (!isCreative) decSlot(hotIdx);
                return;
            }
        }
        if ((item == 106 || item == 164) && placeX != -1 && !blockOverlapsPlayer(placeX, placeY, placeZ)) {
            WorldGen.setWaterLevel(placeX, placeY, placeZ, 0);
            setBlock(placeX, placeY, placeZ, (byte) (item == 106 ? 18 : 32));
            SoundManager.play(SoundManager.SND_SPLASH);
            if (!isCreative) { invItem[hotIdx] = 114; invCount[hotIdx] = 1; }
            return;
        }
        if (item == 114 && placeX != -1 && WorldGen.getWaterLevel(placeX, placeY, placeZ) == 0) {
            byte fluid = getBlock(placeX, placeY, placeZ);
            if (fluid == 18 || fluid == 32) {
                setBlock(placeX, placeY, placeZ, (byte) 0);
                SoundManager.play(SoundManager.SND_SPLASH);
                if (!isCreative) { invItem[hotIdx] = (fluid == 18) ? 106 : 164; invCount[hotIdx] = 1; }
                return;
            }
        }
        if (item == 191 && placeX != -1) {
            byte belowBase = getBlock(placeX, placeY - 1, placeZ);
            if (belowBase != 29 && belowBase != 30) { MenuUI.showMsg(MenuUI.MSG_CRYSTAL_NEED_BASE); return; }
            if (!isPassableBlock(getBlock(placeX, placeY, placeZ))) return;
            if (countMobsInLoadedZone() >= maxEntities) { MenuUI.showMsg(MenuUI.entityLimit(maxEntities)); return; }
            mobs.addElement(new Mob(Mob.TYPE_CRYSTAL, placeX + 0.5f, placeY, placeZ + 0.5f));
            if (!isCreative) decSlot(hotIdx);
            return;
        }
        if (item == 177) {
            if (hitX != -1 && getBlock(hitX, hitY, hitZ) == 67) {
                portalUpdating = true; setBlock(hitX, hitY, hitZ, (byte) 68); portalUpdating = false;
                SoundManager.play(SoundManager.SND_PLACE);
                if (!isCreative) decSlot(hotIdx);
                if (!tryLightEndPortal(hitX, hitY, hitZ)) MenuUI.showMsg(MenuUI.MSG_END_EYE_INSERTED);
            } else throwEnderEye(hotIdx);
            return;
        }
        if (item >= 1 && item <= Renderer3D.MAX_BLOCK_ID && placeX != -1) {
            if (!isPassableBlock((byte) item) && blockOverlapsPlayer(placeX, placeY, placeZ)) return;
            byte blk = (byte) item;
            if (item == 8) {
                int dir = getFacingDir();
                blk = (byte) (dir == 0 ? 70 : (dir == 1 ? 20 : (dir == 2 ? 71 : 72)));
            } else if (item == 19) {
                int dir = getFacingDir();
                blk = (byte) (dir == 3 ? 73 : (37 + dir));
            }
            int placeRot = -1;
            if (blk == 49) placeRot = getFacingDir();
            else if (blk == 50) {
                if (hitX != -1 && placeZ < hitZ) placeRot = 0;
                else if (hitX != -1 && placeZ > hitZ) placeRot = 1;
                else if (hitX != -1 && placeX < hitX) placeRot = 2;
                else if (hitX != -1 && placeX > hitX) placeRot = 3;
                else placeRot = getFacingDir();
            }
            if (blk == 18 || blk == 32) WorldGen.setWaterLevel(placeX, placeY, placeZ, 0);
            setBlock(placeX, placeY, placeZ, blk);
            if (placeRot >= 0) WorldGen.setBlockRot(placeX, placeY, placeZ, placeRot);
            SoundManager.play(SoundManager.SND_PLACE);
            if (blk == 14 || blk == 21) settleSandColumn(placeX, placeY, placeZ);
            if (!isCreative) decSlot(hotIdx);
        }
    }

    private int[] findNearestEndPortalFrame(float sx, float sy, float sz) {
        int W = WorldGen.W, H = WorldGen.H, D = WorldGen.D, strideY = W * D, total = H * strideY;
        int bestX = -1, bestY = -1, bestZ = -1;
        float bestDistSq = 1.0e30f;
        for (int i = 0; i < total; i++) {
            byte b = blocks[i];
            if (b != 67 && b != 68) continue;
            int y = i / strideY, rem = i - y * strideY, z = rem / W, x = rem - z * W;
            float dx = (x + 0.5f) - sx, dy = (y + 0.5f) - sy, dz = (z + 0.5f) - sz;
            float dSq = dx * dx + dy * dy + dz * dz;
            if (dSq < bestDistSq) { bestDistSq = dSq; bestX = x; bestY = y; bestZ = z; }
        }
        return bestX == -1 ? null : new int[]{bestX, bestY, bestZ};
    }

    private void throwEnderEye(int hotIdx) {
        float sinY = (float) Math.sin(yaw), cosY = (float) Math.cos(yaw);
        float sx = px + sinY * 0.45f, sy = py + getEyeHeight() - 0.12f, sz = pz + cosY * 0.45f;
        int[] target = findNearestEndPortalFrame(sx, sy, sz);
        if (target == null) { MenuUI.showMsg(MenuUI.MSG_END_FRAME_NOT_FOUND); return; }
        float tx = target[0] + 0.5f, ty = target[1] + 0.5f, tz = target[2] + 0.5f;
        float dx = tx - sx, dy = ty - sy, dz = tz - sz;
        float dist = (float) Math.sqrt(dx * dx + dy * dy + dz * dz), speed = 0.28f;
        Mob eye = Mob.createDrop(177, sx, sy, sz,
            dist > 0.001f ? (dx / dist) * speed : 0f,
            dist > 0.001f ? (dy / dist) * speed : 0f,
            dist > 0.001f ? (dz / dist) * speed : 0f);
        eye.isFlyingEye = true; eye.targetX = tx; eye.targetY = ty; eye.targetZ = tz;
        drops.addElement(eye);
        if (!isCreative) decSlot(hotIdx);
    }

    private void updateDrops() {
        int loadedDrops = 0;
        for (int i = 0; i < drops.size(); i++) {
            Mob d = (Mob) drops.elementAt(i);
            if (!d.isFlyingEye && !d.isDeathDrop && isInLoadedZone(d.x, d.z)) loadedDrops++;
        }
        for (int idx = 0; loadedDrops > maxEntities && idx < drops.size(); ) {
            Mob d = (Mob) drops.elementAt(idx);
            if (!d.isFlyingEye && !d.isDeathDrop && isInLoadedZone(d.x, d.z)) { drops.removeElementAt(idx); loadedDrops--; }
            else idx++;
        }
        for (int i = drops.size() - 1; i >= 0; i--) {
            Mob d = (Mob) drops.elementAt(i);
            if (d.isFlyingEye) {
                d.ageTicks++; d.x += d.vx; d.y += d.vy; d.z += d.vz;
                float rdx = d.targetX - d.x, rdy = d.targetY - d.y, rdz = d.targetZ - d.z;
                float rSq = rdx * rdx + rdy * rdy + rdz * rdz;
                if (rSq <= 0.45f || d.ageTicks >= 50) {
                    if (rSq <= 0.45f) { d.x = d.targetX; d.y = d.targetY + 0.55f; d.z = d.targetZ; }
                    d.isFlyingEye = false; d.vx = 0f; d.vy = 0.1f; d.vz = 0f; d.ageTicks = 0;
                }
                continue;
            }
            d.ageTicks++; d.vy -= 0.04f;
            float nx = d.x + d.vx, ny = d.y + d.vy, nz = d.z + d.vz;
            int ix = fl(d.x), iy = fl(d.y), iz = fl(d.z);
            byte inBlk = getBlock(ix, iy, iz);
            if (inBlk == 32 || inBlk == 44) { drops.removeElementAt(i); continue; }
            if (isPassableBlock(getBlock(fl(nx), iy, iz))) d.x = nx;
            if (isPassableBlock(getBlock(ix, iy, fl(nz)))) d.z = nz;
            if (isPassableBlock(getBlock(ix, fl(ny), iz))) d.y = ny;
            else { d.vy = 0; d.vx *= 0.6f; d.vz *= 0.6f; }
            if (d.ageTicks > 10) {
                float ddx = d.x - px, ddy = d.y - (py + 0.8f), ddz = d.z - pz;
                if (ddx * ddx + ddy * ddy + ddz * ddz < 1.5f) {
                    int remaining = 0;
                    for (int c = 0; c < d.count; c++) if (!addItemToInventory(d.itemId)) remaining++;
                    if (remaining < d.count) SoundManager.play(SoundManager.SND_PICKUP);
                    if (remaining <= 0) drops.removeElementAt(i);
                    else d.count = remaining;
                }
            }
        }
    }

    private void handleInventoryAction(int action, int keyCode) {
        int effTab = isCreative ? invTab : (invTab == 0 ? 0 : (invTab == 1 ? 3 : 4));
        boolean ok = (action == FIRE || keyCode == KEY_NUM5);

        if (effTab == 0) {
            int maxSlots = isCreative ? 31 : 30;
            if (action == LEFT) { invCursor = (invCursor + maxSlots - 1) % maxSlots; invOkHeld = false; dropHoldTicks = 0; click(); }
            else if (action == RIGHT) { invCursor = (invCursor + 1) % maxSlots; invOkHeld = false; dropHoldTicks = 0; click(); }
            else if (action == UP) { invCursor = (invCursor == 30) ? 24 : ((invCursor + 25) % 30); invOkHeld = false; dropHoldTicks = 0; click(); }
            else if (action == DOWN) { invCursor = (invCursor == 30) ? 4 : ((invCursor + 5) % 30); invOkHeld = false; dropHoldTicks = 0; click(); }
            else if (ok) {
                if (invCursor == 30 && isCreative) {
                    if (heldSlot != -1) { invItem[heldSlot] = 0; invCount[heldSlot] = 0; heldSlot = -1; click(); }
                    return;
                }
                if (!invOkHeld) { invOkHeld = true; dropHoldTicks = 0; }
            }
        } else if (effTab == 1 || effTab == 2) {
            int[] src = (effTab == 1) ? MenuUI.CREATIVE_BLOCKS : MenuUI.CREATIVE_ITEMS;
            int max = src.length;
            if (action == LEFT) { invCursor = (invCursor + max - 1) % max; click(); }
            else if (action == RIGHT) { invCursor = (invCursor + 1) % max; click(); }
            else if (action == UP) {
                if (invCursor >= 10) invCursor -= 10;
                else { int target = ((max - 1) / 10) * 10 + (invCursor % 10); invCursor = (target < max) ? target : (target - 10); }
                click();
            } else if (action == DOWN) {
                invCursor = (invCursor + 10 < max) ? (invCursor + 10) : (invCursor % 10);
                click();
            } else if (ok) {
                int id = src[invCursor], hotIdx = 20 + menuSlot;
                invItem[hotIdx] = id;
                invCount[hotIdx] = (effTab == 1) ? 64 : getMaxStack(id);
                click();
            }
        } else if (effTab == 3) {
            if (action == LEFT) { invCursor = (invCursor + 4) % 5; click(); }
            else if (action == RIGHT) { invCursor = (invCursor + 1) % 5; click(); }
            else if (action == UP || action == DOWN) { invCursor = (invCursor < 4) ? (invCursor ^ 2) : 0; click(); }
            else if (ok) {
                if (invCursor < 4) { swapGridSlot(craftItem, craftCount, invCursor, 20 + menuSlot); checkCraftingGrid(craftItem, craftCount, 2, false); }
                else takeCraftOut(craftItem, craftCount, craftOutItem, craftOutCount, 4, false);
            }
        } else if (effTab == 4) {
            invCursor = nav(invCursor, 4, action);
            if (ok) {
                int hotIdx = 20 + menuSlot, ao = invCursor * 3, hi = invItem[hotIdx];
                if (armorItem[invCursor] > 0) { addItemToInventory(armorItem[invCursor]); armorItem[invCursor] = 0; click(); }
                else if (hi == ARMOR_IDS[ao] || hi == ARMOR_IDS[ao + 1] || hi == ARMOR_IDS[ao + 2]) {
                    armorItem[invCursor] = hi; decSlot(hotIdx); click();
                }
            }
        }
    }

    protected synchronized void keyRepeated(int keyCode) {
        if (state == ST_INV && invTab == 0 && invCursor < 30 && (ga(keyCode) == FIRE || keyCode == KEY_NUM5)) {
            if (invItem[invCursor] > 0 && invCount[invCursor] > 0) {
                invOkHeld = true;
                if (++dropHoldTicks >= DROP_HOLD_MAX) { dropItemFromSlot(invCursor); dropHoldTicks = 0; invOkHeld = false; }
            }
        }
    }

    protected synchronized void keyReleased(int keyCode) {
        int action = ga(keyCode);
        if (state == ST_INV && invTab == 0 && (action == FIRE || keyCode == KEY_NUM5)) {
            if (invOkHeld && dropHoldTicks < DROP_HOLD_MAX && invCursor < 30) {
                if (heldSlot == -1) {
                    if (invItem[invCursor] > 0 && invCount[invCursor] > 0) { heldSlot = invCursor; click(); }
                } else {
                    int ti = invItem[invCursor], tc = invCount[invCursor];
                    invItem[invCursor] = invItem[heldSlot]; invCount[invCursor] = invCount[heldSlot];
                    invItem[heldSlot] = ti; invCount[heldSlot] = tc;
                    heldSlot = -1; click();
                }
            }
            invOkHeld = false; dropHoldTicks = 0;
        }
        switch (keyCode) {
            case KEY_NUM1: k1 = false; breakTicks = 0; return;
            case KEY_NUM2: k2 = false; return;
            case KEY_NUM4: k4 = false; return;
            case KEY_NUM5: k5 = false; return;
            case KEY_NUM6: k6 = false; return;
            case KEY_NUM8: k8 = false; return;
            case KEY_NUM0: k0 = false; return;
        }
        if (action == UP) kUp = false;
        else if (action == DOWN) kDown = false;
        else if (action == LEFT) kLeft = false;
        else if (action == RIGHT) kRight = false;
    }
}