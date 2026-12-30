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

    private MainMidlet midlet;
    private Renderer3D renderer;
    private MenuUI chat = new MenuUI();
    private Random rnd = new Random();
    public volatile boolean running = true;
    private int state = ST_MENU;
    private boolean settingsFromPause = false;
    private int liquidTickCounter = 0;
 

    public boolean soundOn = true;
    private long lastStepSoundTime = 0L;
    private long lastDigSoundTime = 0L;
    private long lastSwimSoundTime = 0L;
    private long lastMobAmbientSoundTime = 0L;
    private boolean wasInLiquid = false;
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
    private String customPattern = "bedrock:1,stone:10,dirt:3,grass:1";

    private byte[] blocks;
    private byte[] overworldBlocks;
    private byte[] netherBlocks;
    private byte[] endBlocks;
    private int[] overworldRot;
    private int[] netherRot;
    private int[] endRot;
    private int overworldSize = 16;
    private int endSize = WorldGen.END_DEFAULT_MIN_SIZE;
    private boolean inNether = false;
    private boolean inEnd = false;
    private boolean endNeedsCrystalScan = false;
    private boolean endDragonDefeated = false;
    private long lastDragonHealTime = 0L;
    private boolean endReturnFromNether = false;
    private float endReturnX = -1f, endReturnY = -1f, endReturnZ = -1f;
    private boolean portalUpdating = false;
    private int portalTicks = 0;
    private int activePortalType = 0;
    private boolean portalCooldown = false;
    private int netherChestX = -1, netherChestY = -1, netherChestZ = -1;
    private int dungeonChest1X = -1, dungeonChest1Y = -1, dungeonChest1Z = -1;
    private int dungeonChest2X = -1, dungeonChest2Y = -1, dungeonChest2Z = -1;
    private int[] roofHeight;
    private Vector overworldDrops = new Vector();
    private Vector netherDrops = new Vector();
    private Vector endDrops = new Vector();
    private Vector overworldMobs = new Vector();
    private Vector netherMobs = new Vector();
    private Vector endMobs = new Vector();
    private Vector overworldArrows = new Vector();
    private Vector netherArrows = new Vector();
    private Vector endArrows = new Vector();
    private Vector overworldSpawners = new Vector();
    private Vector netherSpawners = new Vector();
    private Vector endSpawners = new Vector();
    private Vector drops = overworldDrops;
    private Vector mobs = overworldMobs;
    private Vector arrows = overworldArrows;
    private Vector spawners = overworldSpawners;

    public int maxEntities = 20;
    public boolean keepInventory = false;
    public int worldTime = 1000;

    private float px = 8.5f, py = 25.0f, pz = 8.5f;
    private float vy = 0f, yaw = 0f, pitch = 0.2f;
    private boolean onGround = false, crouching = false;
    private boolean isFlying = false;
    private long lastJumpPressTime = 0;

    private int hp = 20, hunger = 20;
    private int hungerTicks = 0, regenTicks = 0, burnTicks = 0, hazardTick = 0;

    private int[] invItem = new int[30];
    private int[] invCount = new int[30];
    private int[] armorItem = new int[4];
    private int selectedSlot = 0;
    private int menuSlot = 5;

    private int invTab = 0, invCursor = 0, heldSlot = -1;
    private boolean invOkHeld = false;
    private int dropHoldTicks = 0;
    private static final int DROP_HOLD_MAX = 12;

    private int[] craftItem = new int[4];
    private int[] craftCount = new int[4];
    private int craftOutItem = 0, craftOutCount = 0;

    private int[] wbItem = new int[9];
    private int[] wbCount = new int[9];
    private int wbOutItem = 0, wbOutCount = 0;
    private int wbCursor = 0;

    private int[] chestItem = new int[35];
    private int[] chestCount = new int[35];
    private int chestCursor = 0;
    private Hashtable overworldChests = new Hashtable();
    private Hashtable netherChests = new Hashtable();
    private Hashtable endChests = new Hashtable();
    private Hashtable chestStorage = overworldChests;
    private int openChestX = -1, openChestY = -1, openChestZ = -1;
    private void openChestAt(int x, int y, int z) {
        openChestX = x; openChestY = y; openChestZ = z;
        String key = x + "," + y + "," + z;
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



    private int furnX = -1, furnY = -1, furnZ = -1;
    private int furnInItem = 0, furnInCount = 0;
    private int furnFuelItem = 0, furnFuelCount = 0;
    private int furnOutItem = 0, furnOutCount = 0;
    private int furnBurnTicks = 0, furnBurnMax = 0;
    private int furnCookTicks = 0, furnCookMax = 100;
    private int furnCursor = 0;

    private int hitX = -1, hitY = -1, hitZ = -1;
    private int placeX = -1, placeY = -1, placeZ = -1;
    private int targetX = -1, targetY = -1, targetZ = -1;
    private int breakTicks = 0, breakMaxTicks = 0;

    private boolean kUp, kDown, kLeft, kRight;
    private boolean k1, k2, k4, k5, k6, k8, k0;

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
        if (target == INP_RENDER) {
            try { int val = Integer.parseInt(tr); if (val >= 2 && val <= 256) renderDist = val; } catch (Exception e) {}
        } else if (target == INP_LOD) {
            try { int val = Integer.parseInt(tr); if (val >= 2 && val <= 256) lodDist = val; } catch (Exception e) {}
        } else if (target == INP_WSIZE) {
            try { int val = Integer.parseInt(tr); if (val >= 8 && val <= 256) newWorldSize = val; } catch (Exception e) {}
        } else if (target == INP_WNAME && tr.length() > 0) {
            newWorldName = tr;
        } else if (target == INP_PATTERN && tr.length() > 0) {
            customPattern = tr;
        } else if (target == INP_TIME) {
            try { int t = Integer.parseInt(tr); if (t >= 0) { worldTime = t % 24001; renderer.forceLightUpdate(); } } catch (Exception e) {}
        } else if (target == INP_ENTITYCOUNT) {
            try {
                int val = Integer.parseInt(tr);
                if (val < 2) val = 2;
                if (val > 256) val = 256;
                maxEntities = val;
                savePlayerState();
            } catch (Exception e) {}
        } else if (target == INP_HUD_SIZE) {
            try { hudSize = Math.max(50, Math.min(300, Integer.parseInt(tr))); } catch (Exception e) {}
        } else if (target == INP_CHAT) {
            chat.chatDraft = text;
            chat.chatSugIdx = 0;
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
        overworldDrops.removeAllElements();
        netherDrops.removeAllElements();
        endDrops.removeAllElements();
        overworldMobs.removeAllElements();
        netherMobs.removeAllElements();
        endMobs.removeAllElements();
        overworldArrows.removeAllElements();
        netherArrows.removeAllElements();
        endArrows.removeAllElements();
        overworldSpawners.removeAllElements();
        netherSpawners.removeAllElements();
        endSpawners.removeAllElements();
        overworldChests.clear();
        netherChests.clear();
        endChests.clear();
        overworldRot = null;
        netherRot = null;
        endRot = null;
        selectDimensionRefs(0);
    }

    private void selectDimensionRefs(int dim) {
        if (dim == 1) {
            drops = netherDrops;
            mobs = netherMobs;
            arrows = netherArrows;
            spawners = netherSpawners;
            chestStorage = netherChests;
        } else if (dim == 2) {
            drops = endDrops;
            mobs = endMobs;
            arrows = endArrows;
            spawners = endSpawners;
            chestStorage = endChests;
        } else {
            drops = overworldDrops;
            mobs = overworldMobs;
            arrows = overworldArrows;
            spawners = overworldSpawners;
            chestStorage = overworldChests;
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
                if (!WorldGen.saveWorld(currentWorldName, overworldBlocks, overworldSize)) {
                    ok = false;
                    err = WorldGen.lastError;
                }
                if (dungeonChest1X != -1 || dungeonChest2X != -1) {
                    int[][] d1 = (dungeonChest1X != -1) ? (int[][]) overworldChests.get(dungeonChest1X + "," + dungeonChest1Y + "," + dungeonChest1Z) : null;
                    int[][] d2 = (dungeonChest2X != -1) ? (int[][]) overworldChests.get(dungeonChest2X + "," + dungeonChest2Y + "," + dungeonChest2Z) : null;
                    if (!WorldGen.saveDungeonChests(currentWorldName,
                        dungeonChest1X, dungeonChest1Y, dungeonChest1Z, d1,
                        dungeonChest2X, dungeonChest2Y, dungeonChest2Z, d2)) {
                        ok = false;
                        if (err == null) err = WorldGen.lastError;
                    }
                }
            }
            if (netherBlocks != null) {
                if (!WorldGen.saveNether(currentWorldName, netherBlocks, overworldSize)) {
                    ok = false;
                    if (err == null) err = WorldGen.lastError;
                }
                if (netherChestX != -1) {
                    int[][] fcData = (int[][]) netherChests.get(netherChestX + "," + netherChestY + "," + netherChestZ);
                    if (fcData != null) {
                        if (!WorldGen.saveFortressChest(currentWorldName, netherChestX, netherChestY, netherChestZ, fcData)) {
                            ok = false;
                            if (err == null) err = WorldGen.lastError;
                        }
                    }
                }
            }
            if (endBlocks != null) {
                if (!WorldGen.saveEnd(currentWorldName, endBlocks, endSize)) {
                    ok = false;
                    if (err == null) err = WorldGen.lastError;
                }
            }
            if (!WorldGen.saveBlockRotations(currentWorldName, overworldRot, netherRot, endRot)) {
                ok = false;
                if (err == null) err = WorldGen.lastError;
            }
            if (!WorldGen.savePlayerData(currentWorldName, invItem, invCount, armorItem, selectedSlot, keepInventory, maxEntities)) {
                ok = false;
                if (err == null) err = WorldGen.lastError;
            }
        } catch (Throwable t) {
            ok = false;
            int est = overworldBlocks != null ? overworldBlocks.length : 0;
            err = WorldGen.formatRmsError(t, est, null);
        } finally {
            WorldGen.setSize(savedActiveSize);
        }
        lastSaveError = ok ? null : (err != null ? err : MenuUI.tr("Не удалось сохранить мир", "Failed to save world"));
        return ok;
    }

    public boolean addItemToInventory(int itemId) {
        if (itemId <= 0) return false;
        int maxS = getMaxStack(itemId);
        if (maxS > 1) {
            for (int i = 25; i < 30; i++) if (invItem[i] == itemId && invCount[i] < maxS) { invCount[i]++; return true; }
            for (int i = 20; i < 25; i++) if (invItem[i] == itemId && invCount[i] < maxS) { invCount[i]++; return true; }
            for (int i = 19; i >= 0; i--) if (invItem[i] == itemId && invCount[i] < maxS) { invCount[i]++; return true; }
        }
        for (int i = 25; i < 30; i++) if (invItem[i] == 0 || invCount[i] <= 0) { invItem[i] = itemId; invCount[i] = 1; return true; }
        for (int i = 20; i < 25; i++) if (invItem[i] == 0 || invCount[i] <= 0) { invItem[i] = itemId; invCount[i] = 1; return true; }
        for (int i = 19; i >= 0; i--) if (invItem[i] == 0 || invCount[i] <= 0) { invItem[i] = itemId; invCount[i] = 1; return true; }
        return false;
    }

    private void spawnDeathDrop(int itemId, int count) {
        if (itemId <= 0 || count <= 0) return;
        float vx = (rnd.nextFloat() - 0.5f) * 0.22f;
        float vz = (rnd.nextFloat() - 0.5f) * 0.22f;
        float vyDrop = 0.14f + rnd.nextFloat() * 0.08f;
        Mob d = Mob.createDrop(itemId, px, py + 0.6f, pz, vx, vyDrop, vz);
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
                invItem[i] = 0;
                invCount[i] = 0;
            }
        }
        for (int i = 0; i < 4; i++) {
            if (armorItem[i] > 0) {
                spawnDeathDrop(armorItem[i], 1);
                armorItem[i] = 0;
            }
        }
        heldSlot = -1;
    }

    private void dropItemFromSlot(int slot) {
        int id = invItem[slot];
        if (id <= 0 || invCount[slot] <= 0) return;
        invCount[slot]--;
        if (invCount[slot] <= 0) { invCount[slot] = 0; invItem[slot] = 0; }
        float sin = (float) Math.sin(yaw), cos = (float) Math.cos(yaw);
        drops.addElement(Mob.createDrop(id, px + sin * 0.7f, py + getEyeHeight() - 0.2f, pz + cos * 0.7f, sin * 0.18f, 0.12f, cos * 0.18f));
    }

    private int getMaxStack(int id) {
        // Инструменты, мечи, ведро, огниво, лук и броня не стакаются
        if (id == 103 || id == 104 || id == 105 || id == 106 || id == 107 || id == 108 ||
            id == 111 || id == 112 || id == 113 || id == 114 || id == 115 || id == 116 ||
            id == 118 || id == 119 || id == 120 || id == 121 || id == 123 || id == 124 ||
            id == 126 || id == 127 || id == 128 || id == 129 || id == 131 || id == 132 ||
            id == 137 || (id >= 143 && id <= 146) || id == 148 || id == 152 || id == 156 ||
            id == 160 || id == 164 || id == 166 || id == 170 || (id >= 180 && id <= 185)) return 1;
        return 64;
    }
    private boolean isInLoadedZoneAt(float x, float z, float refX, float refZ) {
        int loadedRSq = renderDist * renderDist;
        float dx = x - refX;
        float dz = z - refZ;
        return dx * dx + dz * dz <= loadedRSq;
    }

    private boolean isInLoadedZone(float x, float z) {
        return isInLoadedZoneAt(x, z, px, pz);
    }

    private int countMobsInLoadedZoneAt(float refX, float refZ) {
        int loadedRSq = renderDist * renderDist;
        int count = 0;
        for (int i = mobs.size() - 1; i >= 0; i--) {
            Mob m = (Mob) mobs.elementAt(i);
            float dx = m.x - refX;
            float dz = m.z - refZ;
            if (dx * dx + dz * dz <= loadedRSq) count++;
        }
        return count;
    }

    private int countMobsInLoadedZone() {
        return countMobsInLoadedZoneAt(px, pz);
    }

    private int countArrowsInLoadedZone() {
        int loadedRSq = renderDist * renderDist;
        int count = 0;
        for (int i = arrows.size() - 1; i >= 0; i--) {
            Mob a = (Mob) arrows.elementAt(i);
            float dx = a.x - px;
            float dz = a.z - pz;
            if (dx * dx + dz * dz <= loadedRSq) count++;
        }
        return count;
    }

    private void spawnInitialMobs() {
        mobs.removeAllElements();
        int cx = WorldGen.W / 2, cz = WorldGen.D / 2;
        int count = Math.max(6, (WorldGen.W * WorldGen.D) / 80);
        int maxInitial = Math.max(64, maxEntities);
        if (count > maxInitial) count = maxInitial;
        float refX = cx + 0.5f, refZ = cz + 0.5f;
        int loadedAtSpawn = 0;
        for (int i = 0; i < count; i++) {
            int mx, mz;
            if (i == 0) { mx = cx + 3; mz = cz + 3; }
            else if (i == 1) { mx = cx - 3; mz = cz + 3; }
            else {
                mx = 2 + rnd.nextInt(Math.max(1, WorldGen.W - 4));
                mz = 2 + rnd.nextInt(Math.max(1, WorldGen.D - 4));
            }
            float fx = mx + 0.5f, fz = mz + 0.5f;
            boolean nearSpawn = isInLoadedZoneAt(fx, fz, refX, refZ);
            if (nearSpawn && loadedAtSpawn >= maxEntities) continue;
            if (countMobsInLoadedZoneAt(fx, fz) >= maxEntities) continue;
            float my = findGroundY(mx, mz);
            int type = (i % 2 == 0) ? Mob.TYPE_CHICKEN : Mob.TYPE_PIG;
            mobs.addElement(new Mob(type, fx, my, fz));
            if (nearSpawn) loadedAtSpawn++;
        }
    }

    public int summonMobs(int mobType, int count) {
        if (count < 1) count = 1;
        if (count > 64) count = 64;
        float sin = (float) Math.sin(yaw);
        float cos = (float) Math.cos(yaw);
        int baseY = (int) Math.floor(py + 0.1f);
        int loadedMobs = countMobsInLoadedZone();
        int spawned = 0;
        for (int i = 0; i < count; i++) {
            if (loadedMobs >= maxEntities) break;
            float ox = (count == 1) ? 0f : (rnd.nextFloat() - 0.5f) * 2.0f;
            float oz = (count == 1) ? 0f : (rnd.nextFloat() - 0.5f) * 2.0f;
            float fx = px + sin * 2.5f + ox;
            float fz = pz + cos * 2.5f + oz;
            if (fx < 1.2f) fx = 1.2f;
            if (fx > WorldGen.W - 1.2f) fx = WorldGen.W - 1.2f;
            if (fz < 1.2f) fz = 1.2f;
            if (fz > WorldGen.D - 1.2f) fz = WorldGen.D - 1.2f;
            int mx = (int) Math.floor(fx);
            int mz = (int) Math.floor(fz);
            float my;
            if (baseY >= 1 && baseY < WorldGen.H - 2 &&
                isPassableBlock(getBlock(mx, baseY, mz)) &&
                isPassableBlock(getBlock(mx, baseY + 1, mz))) {
                my = baseY + 0.05f;
            } else {
                my = findGroundY(mx, mz);
            }
            if (mobType == Mob.TYPE_CRYSTAL) {
                fx = mx + 0.5f;
                fz = mz + 0.5f;
                my = (float) Math.floor(my);
            } else if (mobType == Mob.TYPE_DRAGON) {
                my = Math.min(WorldGen.H - 4, my + 3.0f);
            }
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

    private boolean isPlank(int id) { return id == 13 || id == 15; }

    private void checkCraftingGrid(int[] g, int[] cnt, int w, boolean isWb) {
        int nonEmpty = 0, singleItem = 0, planks = 0, cobble = 0, iron = 0, nugget = 0, diamond = 0, gold = 0, goldNug = 0;
        for (int i = 0; i < w * w; i++) {
            int it = g[i];
            if (it > 0 && cnt[i] > 0) {
                nonEmpty++; singleItem = it;
                if (isPlank(it)) planks++;
                if (it == 12) cobble++;
                if (it == 136) iron++;
                if (it == 141) nugget++;
                if (it == 130) diamond++;
                if (it == 187) gold++;
                if (it == 186) goldNug++;
            }
        }
        int outId = 0, outCnt = 0;
        if (nonEmpty == 1) {
            int[] s1 = { 4,13,4, 6,15,4, 17,136,9, 24,130,9, 136,141,9, 187,186,9, 174,175,2 };
            for (int i = 0; i < s1.length; i += 3) {
                if (singleItem == s1[i]) { outId = s1[i + 1]; outCnt = s1[i + 2]; break; }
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
                int[] offs = {0, 1, 3, 4};
                for (int o = 0; o < 4; o++) {
                    int p = offs[o];
                    if (isPlank(g[p]) && isPlank(g[p + 1]) && isPlank(g[p + 3]) && isPlank(g[p + 4])) { outId = 16; outCnt = 1; break; }
                }
            }
        } else if (nonEmpty == 4 && w == 2) {
            int[] q = { 14,27,1, 27,28,4, 154,22,1, 140,23,1, 163,60,1 };
            for (int i = 0; i < q.length; i += 3) {
                if (singleItem == q[i]) { outId = q[i + 1]; outCnt = q[i + 2]; break; }
            }
        } else if (nonEmpty == 2 && ((g[0] == 135 || g[0] == 122) && g[2] == 101 && w == 2)) {
            outId = 47; outCnt = 4; // Уголь + палка -> 4 факела
        } else if (nonEmpty == 2 && ((g[0] == 136 && g[1] == 153) || (g[0] == 153 && g[1] == 136))) {
            outId = 152; outCnt = 1; // Железо + кремень -> Огниво
        } else if (nonEmpty == 2 && ((g[0] == 176 && g[1] == 175) || (g[0] == 175 && g[1] == 176))) {
            outId = 177; outCnt = 1; // Жемчуг Края + Огн. порошок -> Око Края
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
                // Броня: {mat, cnt, шлем, нагрудник, поножи, ботинки}
                int[] armors = {
                    136, iron,    146, 145, 144, 143,
                    130, diamond, 156, 108, 107, 116,
                    187, gold,    166, 160, 170, 180
                };
                for (int i = 0; i < armors.length && outId == 0; i += 6) {
                    int m = armors[i], mc = armors[i + 1];
                    if (nonEmpty == 5 && mc == 5 && g[0] == m && g[1] == m && g[2] == m && g[3] == m && g[5] == m) outId = armors[i + 2];
                    else if (nonEmpty == 8 && mc == 8 && g[1] == 0) outId = armors[i + 3];
                    else if (nonEmpty == 7 && mc == 7 && g[4] == 0 && g[7] == 0) outId = armors[i + 4];
                    else if (nonEmpty == 4 && mc == 4 && g[3] == m && g[5] == m && g[6] == m && g[8] == m) outId = armors[i + 5];
                }
                // Инструменты/мечи: {mat(0=любые доски), кирка, топор, лопата, мотыга, меч}
                if (outId == 0 && g[7] == 101) {
                    int[] tools = {
                        0,   111, 103, 112, 104, 120,
                        12,  127, 119, 118, 128, 126,
                        136, 121, 105, 129, 113, 137,
                        130, 123, 131, 124, 132, 115,
                        187, 183, 185, 182, 184, 181
                    };
                    for (int i = 0; i < tools.length && outId == 0; i += 6) {
                        int m = tools[i];
                        boolean m0 = (m == 0) ? isPlank(g[0]) : g[0] == m;
                        boolean m1 = (m == 0) ? isPlank(g[1]) : g[1] == m;
                        boolean m2 = (m == 0) ? isPlank(g[2]) : g[2] == m;
                        boolean m3 = (m == 0) ? isPlank(g[3]) : g[3] == m;
                        boolean m4 = (m == 0) ? isPlank(g[4]) : g[4] == m;
                        if (g[4] == 101) {
                            if (nonEmpty == 5 && m0 && m1 && m2) outId = tools[i + 1];
                            else if (nonEmpty == 5 && m0 && m1 && m3) outId = tools[i + 2];
                            else if (nonEmpty == 3 && m1) outId = tools[i + 3];
                            else if (nonEmpty == 4 && m0 && m1) outId = tools[i + 4];
                        } else if (nonEmpty == 3 && m1 && m4) {
                            outId = tools[i + 5];
                        }
                    }
                }
                if (outId != 0) outCnt = 1;
            }
        }
        if (isWb) { wbOutItem = outId; wbOutCount = outCnt; }
        else { craftOutItem = outId; craftOutCount = outCnt; }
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
        if (id == 135 || id == 122) return 800;
        if (id == 4 || id == 6) return 200;
        if (id == 13 || id == 15) return 100;
        if (id == 101) return 50;
        return 0;
    }

    private int getSmeltResult(int id) {
        if (id == 12) return 3;    // Булыжник -> Камень
        if (id == 14) return 45;   // Песок -> Стекло
        if (id == 4 || id == 6) return 122; // Бревно -> Древ. уголь
        if (id == 10 || id == 142) return 136; // Железная руда / Рудное железо -> Железный слиток
        if (id == 140) return 154; // Комок глины -> Кирпич
        if (id == 117) return 125; // Сырая свинина -> Жареная свинина
        if (id == 133) return 134; // Сырая курятина -> Жареная курятина
        return 0;
    }

    private int getSmeltDuration(int id) {
        if (id == 133) return 80;
        return 100;
    }

    private void tickFurnace() {
        boolean wasBurning = (furnBurnTicks > 0);
        if (furnBurnTicks > 0) furnBurnTicks--;

        int res = getSmeltResult(furnInItem);
        furnCookMax = getSmeltDuration(furnInItem);
        boolean canCook = (furnInItem > 0 && furnInCount > 0 && res > 0 &&
                          (furnOutItem == 0 || (furnOutItem == res && furnOutCount < 64)));
        if (canCook && furnBurnTicks <= 0 && furnFuelItem > 0 && furnFuelCount > 0) {
            int fTicks = getFuelTicks(furnFuelItem);
            if (fTicks > 0) {
                furnBurnTicks = fTicks;
                furnBurnMax = fTicks;
                furnFuelCount--;
                if (furnFuelCount <= 0) furnFuelItem = 0;
            }
        }

        if (canCook && furnBurnTicks > 0) {
            furnCookTicks++;
            if (furnCookTicks >= furnCookMax) {
                furnCookTicks = 0;
                furnInCount--;
                if (furnInCount <= 0) furnInItem = 0;
                furnOutItem = res;
                furnOutCount++;
            }
        } else {
            furnCookTicks = 0;
        }

        boolean isBurning = (furnBurnTicks > 0);
        if (wasBurning != isBurning && furnX != -1) {
            byte b = getBlock(furnX, furnY, furnZ);
            if (isBurning) {
                if (b == 70) setBlock(furnX, furnY, furnZ, (byte) 33);
                else if (b == 8 || b == 20) setBlock(furnX, furnY, furnZ, (byte) 34);
                else if (b == 71) setBlock(furnX, furnY, furnZ, (byte) 35);
                else if (b == 72) setBlock(furnX, furnY, furnZ, (byte) 36);
            } else {
                if (b == 33) setBlock(furnX, furnY, furnZ, (byte) 70);
                else if (b == 34) setBlock(furnX, furnY, furnZ, (byte) 20);
                else if (b == 35) setBlock(furnX, furnY, furnZ, (byte) 71);
                else if (b == 36) setBlock(furnX, furnY, furnZ, (byte) 72);
            }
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
                dropHoldTicks++;
                if (dropHoldTicks >= DROP_HOLD_MAX) {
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
        if (id == 29 || id == 67 || id == 68 || id == 69) return isCreative ? 2 : 999999; // Бедрок и портал Энда не ломаются в выживании
        if (isCreative) return 2;
        if (id == 5 || id == 7 || (id >= 40 && id <= 44) || id == 46 || id == 47) return 1;

        int base = 25;
        if (id == 1 || id == 2 || id == 14 || id == 21 || id == 23 || id == 25 || id == 26) base = 6;
        else if (id == 45) base = 4; // Стекло
        else if (id == 48) base = 5; // Кактус
        else if (id == 4 || id == 6 || id == 13 || id == 15 || id == 16 || id == 19 || (id >= 37 && id <= 39) || id == 73 || id == 49 || id == 50 || id == 52) base = 12;
        else if (id == 30 || id == 51) base = 80; // Обсидиан
        else if (id == 9 || id == 10 || id == 17 || id == 24) base = 36;
        else if (id == 31) base = 8; // Незерак
        else if (id == 66) {
            int heldS = invItem[25 + selectedSlot];
            base = (heldS == 115 || heldS == 137 || heldS == 126 || heldS == 120 || heldS == 181) ? 4 : 12; // Паутина
        }

        int held = invItem[25 + selectedSlot];
        int bonus = 0; // +15% дер, +30% кам, +45% жел, +65% алм
        boolean isWoodBlock = (id == 4 || id == 6 || id == 13 || id == 15 || id == 16 || id == 19 || (id >= 37 && id <= 39) || id == 73 || id == 49 || id == 50 || id == 52);
        boolean isStoneBlock = (id == 3 || id == 8 || id == 9 || id == 10 || id == 11 || id == 12 || id == 17 || id == 20 || id == 22 || id == 24 || id == 27 || id == 28 || id == 30 || id == 31 || (id >= 33 && id <= 36) || (id >= 53 && id <= 63) || (id >= 70 && id <= 72));
        boolean isDirtBlock = (id == 1 || id == 2 || id == 14 || id == 21 || id == 23 || id == 25 || id == 26);

        if (isWoodBlock) bonus = getToolBonus(held, 103, 119, 105, 131, 185);
        else if (isStoneBlock) bonus = getToolBonus(held, 111, 127, 121, 123, 183);
        else if (isDirtBlock) bonus = getToolBonus(held, 112, 118, 129, 124, 182);
        int ticks = (base * 100) / (100 + bonus);
        return Math.max(1, ticks);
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
        int held = invItem[25 + selectedSlot];
        if (held == 115) return 8; // Алмазный
        if (held == 137) return 7; // Железный
        if (held == 126) return 6; // Каменный
        if (held == 120 || held == 181) return 5; // Деревянный и Золотой
        return 2;
    }

    private void damagePlayer(int rawDmg) {
        if (isCreative || rawDmg <= 0) return;
        int def = getArmorDefense();
        int finalDmg = Math.max(1, rawDmg - (rawDmg * def) / 25);
        hp = Math.max(0, hp - finalDmg);
        if (hp == 0) {
            SoundManager.play(SoundManager.SND_PORTAL);
            burnTicks = 0;
            k1 = k2 = k4 = k5 = k6 = k8 = k0 = false;
            kUp = kDown = kLeft = kRight = false;
            if (!keepInventory) {
                dropAllInventoryItems();
            }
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
                    else if (getBlock(rx, ry + 1, rz) == 0) setBlock(rx, ry, rz, (byte) 2); // Сухая пашня без семян и воды -> земля
                }
            } else if (b == 2) {
                byte above = getBlock(rx, ry + 1, rz);
                if (Renderer3D.isTransparentOrSpecial(above)) {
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
        // Спавн мобов по измерениям:
        // - Обычный мир (ночью): зомби, скелеты, пауки, минимум эндерменов
        // - Ад: чуть больше эндерменов
        // - Энд: повышенный спавн эндерменов
        if (!inNether && !inEnd) {
            if (worldTime >= 13000 && worldTime <= 23000 && rnd.nextInt(160) == 0 && countMobsInLoadedZone() < Math.min(12, maxEntities)) {
                float ang = rnd.nextFloat() * 6.28f;
                float dist = 7f + rnd.nextFloat() * 6f;
                int zx = (int) (px + (float) Math.sin(ang) * dist);
                int zz = (int) (pz + (float) Math.cos(ang) * dist);
                if (zx >= 1 && zx < WorldGen.W - 1 && zz >= 1 && zz < WorldGen.D - 1) {
                    float zy = findGroundY(zx, zz);
                    int roll = rnd.nextInt(16);
                    int mType;
                    if (roll == 0) mType = Mob.TYPE_ENDERMAN;
                    else if (roll <= 6) mType = Mob.TYPE_ZOMBIE;
                    else if (roll <= 11) mType = Mob.TYPE_SKELETON;
                    else mType = Mob.TYPE_SPIDER;
                    mobs.addElement(new Mob(mType, zx + 0.5f, zy, zz + 0.5f));
                }
            }
        } else if (inNether) {
            if (rnd.nextInt(260) == 0 && countMobsInLoadedZone() < Math.min(12, maxEntities)) {
                trySpawnEndermanNear(5f, 12f, true);
            }
        } else {
            if (rnd.nextInt(55) == 0 && countMobsInLoadedZone() < Math.min(16, maxEntities)) {
                trySpawnEndermanNear(4f, 14f, false);
            }
        }

        // Проверка опасных блоков (лава 32, огонь 44, кактус 48)
        int pbx = (int) Math.floor(px), pby = (int) Math.floor(py + 0.2f), pbz = (int) Math.floor(pz);
        byte feetB = getBlock(pbx, pby, pbz);
        if (feetB == 32) {
            burnTicks = 80;
            if (++hazardTick >= 10) { hazardTick = 0; damagePlayer(4); }
        } else if (feetB == 44) {
            burnTicks = 60;
        } else if (feetB == 18) {
            burnTicks = 0; // Вода тушит огонь
        }

        // Урон от кактуса рядом с игроком
        boolean nearCactus = false;
        for (int dir = 0; dir < 4; dir++) {
            int cx = (dir < 2) ? (int) Math.floor(px + (dir == 0 ? 0.35f : -0.35f)) : pbx;
            int cz = (dir >= 2) ? (int) Math.floor(pz + (dir == 2 ? 0.35f : -0.35f)) : pbz;
            if (getBlock(cx, pby, cz) == 48) { nearCactus = true; break; }
        }
        if (nearCactus && ++hazardTick >= 15) { hazardTick = 0; damagePlayer(1); }

        if (burnTicks > 0) {
            burnTicks--;
            if (burnTicks % 20 == 0) damagePlayer(1);
        }

        if (!isCreative) {
            isFlying = false;
            hungerTicks++;
            if (hungerTicks >= 600) {
                hungerTicks = 0;
                if (hunger > 0) hunger--;
                else if (hp > 1) hp--;
            }
            if (hunger >= 18 && hp < 20) {
                regenTicks++;
                if (regenTicks >= 80) { regenTicks = 0; hp++; }
            } else {
                regenTicks = 0;
            }
        }

        if (!camTapMode) {
            float rotSpd = 0.11f;
            if (kLeft) yaw -= rotSpd;
            if (kRight) yaw += rotSpd;
            if (kUp) pitch -= rotSpd;
            if (kDown) pitch += rotSpd;
            if (pitch < -1.4f) pitch = -1.4f;
            if (pitch > 1.4f) pitch = 1.4f;
        }

        boolean inWater = isPlayerInWater();
        boolean inLiquidNow = inWater || (feetB == 32);
        if (SoundManager.ENABLE_SOUND) {
            if (inLiquidNow && !wasInLiquid) {
                SoundManager.play(SoundManager.SND_SPLASH);
            }
            wasInLiquid = inLiquidNow;
        }
        boolean inCobweb = (feetB == 66 || getBlock(pbx, (int) Math.floor(py + 1.0f), pbz) == 66);
        boolean onLadder = (feetB == 50 || getBlock(pbx, (int) Math.floor(py + 1.0f), pbz) == 50);
        float sin = (float) Math.sin(yaw), cos = (float) Math.cos(yaw);
        float dx = 0, dz = 0;
        float spd = isFlying ? 0.36f : (inWater ? 0.15f : (crouching ? 0.14f : 0.28f));
        if (inCobweb && !isFlying) spd *= 0.28f;
        if (k2) { dx += sin * spd; dz += cos * spd; }
        if (k5) { dx -= sin * spd; dz -= cos * spd; }
        if (k4) { dx -= cos * spd; dz += sin * spd; }
        if (k6) { dx += cos * spd; dz -= sin * spd; }

        float oldPx = px, oldPz = pz;
        if (!collides(px + dx, py, pz)) {
            if (!crouching || !onGround || inWater || isFlying || hasSupport(px + dx, py, pz)) px += dx;
        }
        if (!collides(px, py, pz + dz)) {
            if (!crouching || !onGround || inWater || isFlying || hasSupport(px, py, pz + dz)) pz += dz;
        }
        if (SoundManager.ENABLE_SOUND) {
            boolean movedHoriz = (px != oldPx || pz != oldPz);
            long moveNow = System.currentTimeMillis();
            if (movedHoriz && onGround && !isFlying && !inLiquidNow) {
                long stepGap = crouching ? 450L : 380L;
                if (moveNow - lastStepSoundTime >= stepGap) {
                    lastStepSoundTime = moveNow;
                    SoundManager.play(SoundManager.SND_STEP);
                }
            } else if (inWater && (movedHoriz || k8)) {
                if (moveNow - lastSwimSoundTime >= 470L) {
                    lastSwimSoundTime = moveNow;
                    SoundManager.play(SoundManager.SND_SWIM);
                }
            }
        }

                if (isFlying) {
            vy = 0f;
            if (k8) vy = 0.28f;
            if (k0) vy = -0.28f;
            if (!collides(px, py + vy, pz)) py += vy;
            else if (vy < 0) { isFlying = false; onGround = true; }
        } else if (onLadder) {
            vy = k8 ? 0.20f : (crouching ? 0f : -0.10f);
            if (!collides(px, py + vy, pz)) py += vy;
            else { if (vy < 0) onGround = true; vy = 0; }
        } else if (inCobweb) {
            if (k8) vy = 0.12f;
            else vy -= 0.015f;
            if (vy < -0.05f) vy = -0.05f;
            if (!collides(px, py + vy, pz)) { py += vy; onGround = false; }
            else { if (vy < 0) onGround = true; vy = 0; }
        } else if (inWater) {
            if (k8) vy = 0.22f;
            else vy -= 0.02f;
            if (vy < -0.15f) vy = -0.15f;
            if (!collides(px, py + vy, pz)) { py += vy; onGround = false; }
            else { if (vy < 0) onGround = true; vy = 0; }
        } else {
            if (k8 && onGround) { vy = 0.42f; onGround = false; }
            vy -= 0.06f;
            if (vy < -0.8f) vy = -0.8f;
            if (!collides(px, py + vy, pz)) {
                py += vy;
                onGround = false;
            } else {
                if (vy < -0.18f) {
                    int fx = (int) Math.floor(px), fy = (int) Math.floor(py - 0.1f), fz = (int) Math.floor(pz);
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
                if (pType == 69) {
                    // Моментальная телепортация через блок портала в Энд
                    switchEndDimension();
                    return;
                }
                if (activePortalType != pType) {
                    portalTicks = 0;
                    activePortalType = pType;
                }
                portalTicks++;
                if (portalTicks >= 100) {
                    switchDimension(touchedPortal[0], touchedPortal[1], touchedPortal[2]);
                    return;
                }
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
                

        if (k1 && tryHitMob()) {
            k1 = false;
            return;
        }

        if (k1 && hitX != -1) {
            byte targetBlk = getBlock(hitX, hitY, hitZ);
            if ((targetBlk == 29 || targetBlk == 67 || targetBlk == 68 || targetBlk == 69) && !isCreative) { breakTicks = 0; return; }
            if (hitX != targetX || hitY != targetY || hitZ != targetZ) {
                targetX = hitX; targetY = hitY; targetZ = hitZ;
                breakTicks = 0;
                breakMaxTicks = getBreakTimeTicks(targetBlk);
            }
            breakTicks++;
            if (breakTicks >= breakMaxTicks) {
                setBlock(hitX, hitY, hitZ, (byte) 0);
                if (targetBlk != 0) SoundManager.play(SoundManager.SND_BREAK);
                settleSandColumn(hitX, hitY + 1, hitZ);
                if (!isCreative && targetBlk != 0) {
                    int dropId = getItemDropForBlock(targetBlk);
                    if (dropId > 0) {
                        float vx = (rnd.nextFloat() - 0.5f) * 0.12f;
                        float vz = (rnd.nextFloat() - 0.5f) * 0.12f;
                        drops.addElement(Mob.createDrop(dropId, hitX + 0.5f, hitY + 0.3f, hitZ + 0.5f, vx, 0.18f, vz));
                    }
                    if (targetBlk == 43) {
                        drops.addElement(Mob.createDrop(151, hitX + 0.5f, hitY + 0.3f, hitZ + 0.5f, 0.06f, 0.18f, 0f));
                    }
                    if ((targetBlk == 5 || targetBlk == 7) && rnd.nextInt(6) == 0) {
                        drops.addElement(Mob.createDrop(138, hitX + 0.5f, hitY + 0.3f, hitZ + 0.5f, 0f, 0.18f, 0f));
                    }
                }
                breakTicks = 0;
                targetX = -1;
            } else if (SoundManager.ENABLE_SOUND && targetBlk != 0) {
                long digNow = System.currentTimeMillis();
                if (digNow - lastDigSoundTime >= 220L) {
                    lastDigSoundTime = digNow;
                    SoundManager.play(SoundManager.SND_DIG);
                }
            }
        } else {
            breakTicks = 0;
            targetX = -1;
        }
    }

    private void handleMobKilled(Mob m) {
        int dropId = 0;
        int bonusDropId = 0;
        if (m.type == Mob.TYPE_CHICKEN) { dropId = 133; if (rnd.nextInt(2) == 0) bonusDropId = 109; }
        else if (m.type == Mob.TYPE_PIG) dropId = 117;
        else if (m.type == Mob.TYPE_ZOMBIE) dropId = 139; // Гнилая плоть
        else if (m.type == Mob.TYPE_SKELETON) { dropId = 155; if (rnd.nextInt(2) == 0) bonusDropId = 147; }
        else if (m.type == Mob.TYPE_MAGMA) dropId = 178; // Сгусток магмы
        else if (m.type == Mob.TYPE_ENDERMAN) dropId = 176; // Жемчуг Края
        else if (m.type == Mob.TYPE_SPIDER) dropId = 162; // Нить
        else if (m.type == Mob.TYPE_DRAGON) {
            if (inEnd) {
                endDragonDefeated = true;
                setEndReturnPortalLit(true);
            }
            SoundManager.play(SoundManager.SND_PORTAL);
            MenuUI.showMsg(MenuUI.MSG_DRAGON_DEFEATED);
            return;
        }
        if (dropId > 0) drops.addElement(Mob.createDrop(dropId, m.x, m.y + 0.3f, m.z, 0f, 0.2f, 0f));
        if (bonusDropId > 0) drops.addElement(Mob.createDrop(bonusDropId, m.x, m.y + 0.3f, m.z, 0.05f, 0.2f, 0f));
    }

    private void teleportEnderman(Mob m) {
        for (int attempt = 0; attempt < 8; attempt++) {
            float tx = m.x + (rnd.nextFloat() - 0.5f) * 10.0f;
            float tz = m.z + (rnd.nextFloat() - 0.5f) * 10.0f;
            if (tx < 1.5f) tx = 1.5f;
            if (tx > WorldGen.W - 1.5f) tx = WorldGen.W - 1.5f;
            if (tz < 1.5f) tz = 1.5f;
            if (tz > WorldGen.D - 1.5f) tz = WorldGen.D - 1.5f;
            int bx = (int) Math.floor(tx), bz = (int) Math.floor(tz);
            int baseY = (int) Math.floor(m.y);
            for (int dy = -2; dy <= 3; dy++) {
                int by = baseY + dy;
                if (by < 1 || by >= WorldGen.H - 3) continue;
                byte under = getBlock(bx, by - 1, bz);
                if (!isPassableBlock(under) &&
                    isPassableBlock(getBlock(bx, by, bz)) &&
                    isPassableBlock(getBlock(bx, by + 1, bz)) &&
                    isPassableBlock(getBlock(bx, by + 2, bz)) &&
                    getBlock(bx, by, bz) != 18) {
                    m.x = tx; m.y = by + 0.05f; m.z = tz;
                    m.vy = 0f; m.onGround = true;
                    return;
                }
            }
        }
    }

    private boolean hitsMob(Mob m, float rx, float ry, float rz) {
        float hw = (m.type == Mob.TYPE_DRAGON || m.type == Mob.TYPE_SPIDER)
            ? Math.max(m.width, m.depth) * 0.55f : m.width * 0.6f;
        float yLo = (m.type == Mob.TYPE_DRAGON) ? (m.y - 0.35f) : m.y;
        float yHi = (m.type == Mob.TYPE_DRAGON) ? (m.y + m.height + 0.45f) : (m.y + m.height);
        return Math.abs(rx - m.x) <= hw && Math.abs(rz - m.z) <= hw && ry >= yLo && ry <= yHi;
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
                    if (SoundManager.ENABLE_SOUND) {
                        if (m.type == Mob.TYPE_CHICKEN) SoundManager.play(SoundManager.SND_CHICKEN, 2);
                        else if (m.type == Mob.TYPE_PIG) SoundManager.play(SoundManager.SND_PIG, 2);
                        else if (m.type == Mob.TYPE_ZOMBIE) SoundManager.play(SoundManager.SND_ZOMBIE, 2);
                        else SoundManager.play(SoundManager.SND_HIT);
                    }
                    if (m.type == Mob.TYPE_CRYSTAL) {
                        // Кристалл: 1 HP, не взрывается, не отталкивает и не наносит урон
                        mobs.removeElementAt(i);
                        return true;
                    }
                    m.hp -= getSwordDamage();
                    m.hurtTicks = 5;
                    m.panicTicks = 50;
                    if (m.type != Mob.TYPE_DRAGON) m.vy = 0.25f;
                    m.targetX = m.x + sinY * 6f;
                    m.targetZ = m.z + cosY * 6f;
                    if (m.hp <= 0) {
                        handleMobKilled(m);
                        mobs.removeElementAt(i);
                    } else if (m.type == Mob.TYPE_ENDERMAN) {
                        teleportEnderman(m);
                    }
                    return true;
                }
            }
        }
        return false;
    }

    private void rebuildRoofHeight() {
        int W = WorldGen.W, H = WorldGen.H, D = WorldGen.D;
        int cols = W * D;
        if (roofHeight == null || roofHeight.length != cols) roofHeight = new int[cols];
        if (blocks == null) {
            for (int i = 0; i < cols; i++) roofHeight[i] = -1;
            return;
        }
        int strideY = cols;
        for (int z = 0; z < D; z++) {
            int rowOff = z * W;
            for (int x = 0; x < W; x++) {
                int col = rowOff + x;
                int top = -1;
                for (int y = H - 1; y >= 0; y--) {
                    if (!Renderer3D.isTransparentOrSpecial(blocks[y * strideY + col])) {
                        top = y;
                        break;
                    }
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
                // Эндер кристалл стоит на блоке и крутится
                m.yaw += 0.08f;
                if (m.yaw > 6.2832f) m.yaw -= 6.2832f;
                continue;
            }

            boolean isBlaze = (m.type == Mob.TYPE_BLAZE);
            boolean isMagma = (m.type == Mob.TYPE_MAGMA);
            boolean isEnderman = (m.type == Mob.TYPE_ENDERMAN);
            boolean isSpider = (m.type == Mob.TYPE_SPIDER);
            boolean isDragon = (m.type == Mob.TYPE_DRAGON);
            boolean blazeRetreating = false;
            boolean blazeClimb = false;
            boolean blazeLockYaw = false;
            boolean magmaAggro = false;
            boolean endermanAggro = false;
            boolean spiderClimb = false;

            if (isDragon) {
                long nowMs = System.currentTimeMillis();
                int crystalCount = countEndCrystals();
                if (crystalCount > 0 && m.hp > 0) {
                    if (lastDragonHealTime == 0L || nowMs - lastDragonHealTime > 2500L) {
                        lastDragonHealTime = nowMs;
                    } else if (nowMs - lastDragonHealTime >= 1000L) {
                        lastDragonHealTime = nowMs;
                        if (m.hp < Mob.DRAGON_MAX_HP) {
                            m.hp += 2;
                            if (m.hp > Mob.DRAGON_MAX_HP) m.hp = Mob.DRAGON_MAX_HP;
                        }
                    }
                } else {
                    lastDragonHealTime = nowMs;
                }

                float centerX = inEnd ? (WorldGen.endIslandCenterX + 0.5f) : (W * 0.5f);
                float centerZ = inEnd ? (WorldGen.endIslandCenterZ + 0.5f) : (D * 0.5f);
                float perchY = inEnd ? (WorldGen.END_SURFACE_Y + 1.15f) : Math.max(4.0f, findGroundY((int) Math.floor(centerX), (int) Math.floor(centerZ)));
                float orbitR = Math.min(11.0f, Math.max(6.0f, Math.min(W, D) * 0.25f));
                float cruiseY = Math.min(WorldGen.H - 4.0f, perchY + 8.0f);

                m.dragonTimer--;
                if (m.dragonState == 0) {
                    // Полёт кругами над островом
                    m.dragonAngle += 0.024f;
                    if (m.dragonAngle > 6.2832f) m.dragonAngle -= 6.2832f;
                    float dynR = orbitR + (float) Math.sin(worldTime * 0.05f) * 1.8f;
                    m.targetX = Math.max(2.5f, Math.min(W - 2.5f, centerX + (float) Math.cos(m.dragonAngle) * dynR));
                    m.targetZ = Math.max(2.5f, Math.min(D - 2.5f, centerZ + (float) Math.sin(m.dragonAngle) * dynR));
                    float ddx = m.targetX - m.x, ddz = m.targetZ - m.z;
                    float dDist = (float) Math.sqrt(Math.max(0.01f, ddx * ddx + ddz * ddz));
                    float dSpd = 0.24f;
                    m.x = Math.max(2.0f, Math.min(W - 2.0f, m.x + (ddx / dDist) * dSpd));
                    m.z = Math.max(2.0f, Math.min(D - 2.0f, m.z + (ddz / dDist) * dSpd));
                    m.yaw = fastAtan2(ddx, ddz);

                    float targetY = Math.min(WorldGen.H - 3.5f, Math.max(perchY + 4.0f, cruiseY + (float) Math.sin(m.dragonAngle * 2.0f) * 2.0f));
                    if (m.y < targetY - 0.12f) m.y += 0.12f;
                    else if (m.y > targetY + 0.12f) m.y -= 0.12f;

                    if (m.dragonTimer <= 0) {
                        m.dragonState = 1;
                        m.dragonTimer = 200;
                    }
                } else if (m.dragonState == 1) {
                    // Подлёт и посадка на центр острова
                    float ddx = centerX - m.x, ddz = centerZ - m.z;
                    float dDistSq = ddx * ddx + ddz * ddz;
                    float dDist = (float) Math.sqrt(Math.max(0.01f, dDistSq));
                    if (dDist > 0.35f) {
                        float dSpd = 0.22f;
                        if (dSpd > dDist) dSpd = dDist;
                        m.x += (ddx / dDist) * dSpd;
                        m.z += (ddz / dDist) * dSpd;
                        m.yaw = fastAtan2(ddx, ddz);
                    }
                    if (m.y > perchY + 0.16f) m.y -= 0.16f;
                    else if (m.y < perchY - 0.16f) m.y += 0.16f;
                    else m.y = perchY;

                    if ((dDistSq < 1.2f && Math.abs(m.y - perchY) < 0.35f) || m.dragonTimer <= 0) {
                        m.x = centerX;
                        m.y = perchY;
                        m.z = centerZ;
                        m.dragonState = 2;
                        m.dragonTimer = 110 + rnd.nextInt(50);
                    }
                } else if (m.dragonState == 2) {
                    // Сидит на центре острова
                    m.x = centerX;
                    m.z = centerZ;
                    m.y = perchY + (float) Math.sin(worldTime * 0.15f) * 0.06f;
                    m.yaw = fastAtan2(px - m.x, pz - m.z);
                    if (m.dragonTimer <= 0) {
                        m.dragonState = 3;
                        m.dragonTimer = 55;
                    }
                } else {
                    // Взлёт обратно над островом
                    float tx = centerX + (float) Math.cos(m.dragonAngle) * orbitR;
                    float tz = centerZ + (float) Math.sin(m.dragonAngle) * orbitR;
                    float ddx = tx - m.x, ddz = tz - m.z;
                    float dDist = (float) Math.sqrt(Math.max(0.01f, ddx * ddx + ddz * ddz));
                    float dSpd = 0.18f;
                    m.x = Math.max(2.0f, Math.min(W - 2.0f, m.x + (ddx / dDist) * dSpd));
                    m.z = Math.max(2.0f, Math.min(D - 2.0f, m.z + (ddz / dDist) * dSpd));
                    m.yaw = fastAtan2(ddx, ddz);
                    if (m.y < cruiseY - 0.15f) m.y += 0.16f;
                    if (m.y >= cruiseY - 0.8f || m.dragonTimer <= 0) {
                        m.dragonState = 0;
                        m.dragonTimer = 220 + rnd.nextInt(120);
                    }
                }

                if (!isCreative && m.attackCooldown == 0) {
                    float toPx = px - m.x, toPz = pz - m.z;
                    float hitDistSq = (m.dragonState == 2) ? 3.2f : 5.2f;
                    if (toPx * toPx + toPz * toPz < hitDistSq && Math.abs(py - m.y) < 2.2f) {
                        damagePlayer(6);
                        m.attackCooldown = (m.dragonState == 2) ? 48 : 38;
                    }
                }
                continue;
            }

            if (isEnderman) {
                byte eFeet = getBlock((int) Math.floor(m.x), (int) Math.floor(m.y + 0.2f), (int) Math.floor(m.z));
                if (eFeet == 18 && burnTick) {
                    m.hp -= 1;
                    m.hurtTicks = 4;
                    if (m.hp <= 0) { handleMobKilled(m); mobs.removeElementAt(i); i--; continue; }
                    teleportEnderman(m);
                }
                if (!isCreative) {
                    float toPx = px - m.x, toPz = pz - m.z;
                    float dSq = toPx * toPx + toPz * toPz;
                    boolean stared = false;
                    if (dSq > 1.0f && dSq <= 49f) {
                        float dist = (float) Math.sqrt(dSq);
                        float lookX = (float) Math.sin(yaw), lookZ = (float) Math.cos(yaw);
                        float dot = ((-toPx) / dist) * lookX + ((-toPz) / dist) * lookZ;
                        if (dot > 0.94f && Math.abs((py + getEyeHeight()) - (m.y + 2.0f)) < 1.8f) stared = true;
                    }
                    if (m.panicTicks > 0 || stared) {
                        endermanAggro = true;
                        m.targetX = px;
                        m.targetZ = pz;
                        m.waitTicks = 0;
                        if (dSq < 2.6f && Math.abs(py - m.y) < 2.0f && m.attackCooldown == 0) {
                            damagePlayer(5);
                            m.attackCooldown = 25;
                        } else if (dSq > 36f && rnd.nextInt(40) == 0) {
                            teleportEnderman(m);
                        }
                    }
                }
            }

            if (m.isHostile()) {
                if (isDay && (m.type == Mob.TYPE_ZOMBIE || m.type == Mob.TYPE_SKELETON)) {
                    int mxBlk = (int) Math.floor(m.x);
                    int myBlk = (int) Math.floor(m.y + 0.5f);
                    int mzBlk = (int) Math.floor(m.z);
                    if (!hasRoofAbove(mxBlk, myBlk, mzBlk)) {
                        if (burnTick) {
                            m.hp -= 2;
                            m.hurtTicks = 4;
                            if (SoundManager.ENABLE_SOUND && m.type == Mob.TYPE_ZOMBIE && rnd.nextInt(2) == 0) {
                                SoundManager.play(SoundManager.SND_ZOMBIE, 2);
                            }
                            if (m.hp <= 0) { mobs.removeElementAt(i); i--; continue; }
                        }
                        if (m.waitTicks <= 0) {
                            boolean foundShade = false;
                            int zMin = mzBlk - 5; if (zMin < 0) zMin = 0;
                            int zMax = mzBlk + 5; if (zMax >= D) zMax = D - 1;
                            int xMin = mxBlk - 5; if (xMin < 0) xMin = 0;
                            int xMax = mxBlk + 5; if (xMax >= W) xMax = W - 1;
                            for (int bz = zMin; bz <= zMax && !foundShade; bz++) {
                                int rowOff = bz * W;
                                for (int bx = xMin; bx <= xMax && !foundShade; bx++) {
                                    if (roofHeight[rowOff + bx] > myBlk) {
                                        m.targetX = bx + 0.5f;
                                        m.targetZ = bz + 0.5f;
                                        foundShade = true;
                                    }
                                }
                            }
                            m.waitTicks = 15;
                        }
                    }
                }

                if (!isCreative) {
                    float toPx = px - m.x, toPz = pz - m.z;
                    float dSq = toPx * toPx + toPz * toPz;
                    if (m.type == Mob.TYPE_ZOMBIE || isSpider || isMagma) {
                        float aggroSq = isSpider ? 49f : 25f;
                        if (dSq <= aggroSq) {
                            if (isMagma) magmaAggro = true;
                            m.targetX = px;
                            m.targetZ = pz;
                            m.waitTicks = 0;
                            float hitSq = isSpider ? 2.8f : 1.3f;
                            if (dSq < hitSq && Math.abs(py - m.y) < 1.5f && m.attackCooldown == 0) {
                                damagePlayer(isSpider ? 2 : (isMagma ? 3 : 4));
                                m.attackCooldown = 25;
                            }
                        }
                    } else if (m.type == Mob.TYPE_SKELETON || isBlaze) {
                        if (dSq <= 64f) { // Видит игрока на 8 блоков и держит дистанцию 2..5 блоков
                            float dist = (float) Math.sqrt(Math.max(0.01f, dSq));
                            m.yaw = fastAtan2(toPx, toPz);
                            if (isBlaze) blazeLockYaw = true;
                            if (dist < 2.0f) {
                                float backX = -(toPx / dist);
                                float backZ = -(toPz / dist);
                                m.targetX = Math.max(1.5f, Math.min(WorldGen.W - 1.5f, m.x + backX * 2.5f));
                                m.targetZ = Math.max(1.5f, Math.min(WorldGen.D - 1.5f, m.z + backZ * 2.5f));
                                m.waitTicks = 0;
                                if (isBlaze) {
                                    blazeRetreating = true;
                                    // Если позади стена или нет блоков (обрыв/воздух) — взлетает и отлетает
                                    float checkDist = m.width * 0.5f + 0.45f;
                                    int rxBlk = (int) Math.floor(m.x + backX * checkDist);
                                    int rzBlk = (int) Math.floor(m.z + backZ * checkDist);
                                    int rxFar = (int) Math.floor(m.x + backX * (checkDist + 0.5f));
                                    int rzFar = (int) Math.floor(m.z + backZ * (checkDist + 0.5f));
                                    int myFloor = (int) Math.floor(m.y + 0.1f);
                                    boolean wallBehind = !isPassableBlock(getBlock(rxBlk, myFloor, rzBlk)) ||
                                                         !isPassableBlock(getBlock(rxBlk, myFloor + 1, rzBlk));
                                    boolean noGroundBehind = isPassableBlock(getBlock(rxBlk, myFloor - 1, rzBlk)) ||
                                                             isPassableBlock(getBlock(rxFar, myFloor - 1, rzFar));
                                    if (wallBehind || noGroundBehind || m.isFlying) {
                                        m.isFlying = true;
                                        m.flyTicks = 50;
                                        if (wallBehind) blazeClimb = true;
                                    }
                                }
                            } else if (dist > 5.0f) {
                                // Подходит ближе к дистанции 5 блоков
                                m.targetX = px;
                                m.targetZ = pz;
                                m.waitTicks = 0;
                            } else {
                                // На дистанции 2..5 блоков стоит и прицеливается
                                m.waitTicks = 5;
                            }

                            // Стреляет, если дистанция <= 5.2 блока
                            if (dist <= 5.2f && m.attackCooldown == 0) {
                                float dy = (py + 1.1f) - (m.y + 1.25f);
                                float spdA = 0.45f;
                                arrows.addElement(Mob.createArrow(m.x, m.y + 1.25f, m.z,
                                    (toPx / dist) * spdA, (dy / dist) * spdA + 0.04f, (toPz / dist) * spdA, false));
                                m.attackCooldown = 35;
                            }
                        }
                    }
                }
            }

            float pdx = m.x - px, pdz = m.z - pz;
            float pDistSq = pdx * pdx + pdz * pdz;
            if (pDistSq > activeDistSq) continue;

            if (SoundManager.ENABLE_SOUND) {
                int mType = m.type;
                if ((mType == Mob.TYPE_CHICKEN || mType == Mob.TYPE_PIG) && pDistSq <= 64f) {
                    int chance = (mType == Mob.TYPE_CHICKEN) ? 120 : 140;
                    if (rnd.nextInt(chance) == 0) {
                        long ambNow = System.currentTimeMillis();
                        if (ambNow - lastMobAmbientSoundTime >= 1500L) {
                            lastMobAmbientSoundTime = ambNow;
                            SoundManager.play(mType == Mob.TYPE_CHICKEN ? SoundManager.SND_CHICKEN : SoundManager.SND_PIG);
                        }
                    }
                } else if (mType == Mob.TYPE_ZOMBIE && pDistSq <= 81f) {
                    int zChance = (pDistSq <= 25f) ? 75 : 130;
                    if (rnd.nextInt(zChance) == 0) {
                        long ambNow = System.currentTimeMillis();
                        if (ambNow - lastMobAmbientSoundTime >= 1500L) {
                            lastMobAmbientSoundTime = ambNow;
                            SoundManager.play(SoundManager.SND_ZOMBIE);
                        }
                    }
                }
            }

            boolean mobInWeb = (!isSpider) && (getBlock((int) Math.floor(m.x), (int) Math.floor(m.y + 0.2f), (int) Math.floor(m.z)) == 66);

            if (isMagma) {
                if (m.waitTicks > 0 && m.panicTicks <= 0 && !magmaAggro && m.onGround) {
                    m.waitTicks--;
                } else {
                    float dx = m.targetX - m.x, dz = m.targetZ - m.z;
                    float distSq = dx * dx + dz * dz;
                    if (m.onGround && !magmaAggro && distSq < 0.25f) {
                        m.waitTicks = 12 + rnd.nextInt(25);
                        float ang = rnd.nextFloat() * 6.28f;
                        float r = 2.0f + rnd.nextFloat() * 3.5f;
                        m.targetX = Math.max(2f, Math.min(WorldGen.W - 2f, m.x + (float) Math.sin(ang) * r));
                        m.targetZ = Math.max(2f, Math.min(WorldGen.D - 2f, m.z + (float) Math.cos(ang) * r));
                    } else if (distSq >= 0.01f) {
                        float dist = (float) Math.sqrt(distSq);
                        m.yaw = fastAtan2(dx, dz);
                        if (m.onGround && m.jumpCooldown == 0) {
                            m.vy = (m.panicTicks > 0) ? 0.43f : 0.39f;
                            m.onGround = false;
                        }
                        if (!m.onGround) {
                            float spd = (m.panicTicks > 0) ? 0.16f : (magmaAggro ? 0.12f : 0.10f);
                            if (mobInWeb) spd *= 0.28f;
                            if (spd > dist) spd = dist;
                            float mx = (dx / dist) * spd;
                            float mz = (dz / dist) * spd;
                            float hw = m.width * 0.45f;
                            byte bx = getBlock((int) Math.floor(m.x + mx + (mx > 0 ? hw : -hw)), (int) Math.floor(m.y + 0.1f), (int) Math.floor(m.z));
                            byte bz = getBlock((int) Math.floor(m.x), (int) Math.floor(m.y + 0.1f), (int) Math.floor(m.z + mz + (mz > 0 ? hw : -hw)));
                            if (isPassableBlock(bx)) m.x += mx;
                            if (isPassableBlock(bz)) m.z += mz;
                        }
                    }
                }
            } else if (m.waitTicks > 0 && m.panicTicks <= 0 && !endermanAggro) {
                m.waitTicks--;
            } else {
                float dx = m.targetX - m.x, dz = m.targetZ - m.z;
                float distSq = dx * dx + dz * dz;
                if (distSq < 0.25f) {
                    m.waitTicks = 12 + rnd.nextInt(25);
                    float ang = rnd.nextFloat() * 6.28f;
                    float r = 2.0f + rnd.nextFloat() * 3.5f;
                    m.targetX = Math.max(2f, Math.min(WorldGen.W - 2f, m.x + (float) Math.sin(ang) * r));
                    m.targetZ = Math.max(2f, Math.min(WorldGen.D - 2f, m.z + (float) Math.cos(ang) * r));
                } else {
                    float dist = (float) Math.sqrt(distSq);
                    float spd = endermanAggro ? 0.16f : (m.panicTicks > 0 ? 0.14f : (isSpider ? 0.12f : (m.isHostile() ? 0.09f : 0.06f)));
                    if (mobInWeb) spd *= 0.28f;
                    float mx = (dx / dist) * spd;
                    float mz = (dz / dist) * spd;
                    if (!blazeLockYaw) m.yaw = fastAtan2(dx, dz);

                    float hw = isSpider ? Math.min(m.width * 0.35f, 0.48f) : (m.width * 0.45f);
                    byte bx = getBlock((int) Math.floor(m.x + mx + (mx > 0 ? hw : -hw)), (int) Math.floor(m.y + 0.1f), (int) Math.floor(m.z));
                    byte bz = getBlock((int) Math.floor(m.x), (int) Math.floor(m.y + 0.1f), (int) Math.floor(m.z + mz + (mz > 0 ? hw : -hw)));
                    boolean blockedX = !isPassableBlock(bx);
                    boolean blockedZ = !isPassableBlock(bz);
                    if (isBlaze || isEnderman) {
                        byte bxTop = getBlock((int) Math.floor(m.x + mx + (mx > 0 ? hw : -hw)), (int) Math.floor(m.y + 1.1f), (int) Math.floor(m.z));
                        byte bzTop = getBlock((int) Math.floor(m.x), (int) Math.floor(m.y + 1.1f), (int) Math.floor(m.z + mz + (mz > 0 ? hw : -hw)));
                        if (!isPassableBlock(bxTop)) blockedX = true;
                        if (!isPassableBlock(bzTop)) blockedZ = true;
                    }

                    if (!blockedX) m.x += mx;
                    if (!blockedZ) m.z += mz;
                    if (blockedX || blockedZ) {
                        if (isBlaze) {
                            m.isFlying = true;
                            m.flyTicks = 50;
                            blazeClimb = true;
                        } else if (isSpider) {
                            // Паук умеет лазать по стенам
                            if (m.y < WorldGen.H - 2) {
                                m.vy = 0.22f;
                                m.onGround = false;
                                spiderClimb = true;
                            }
                        } else if (m.onGround) {
                            m.vy = 0.36f;
                            m.onGround = false;
                        }
                    }
                }
            }

            if (isSpider && m.webCooldown <= 0 && rnd.nextInt(180) == 0) {
                int wbx = (int) Math.floor(m.x);
                int wby = (int) Math.floor(m.y + 0.1f);
                int wbz = (int) Math.floor(m.z);
                if (wbx >= 1 && wbx < W - 1 && wby >= 1 && wby < WorldGen.H - 1 && wbz >= 1 && wbz < D - 1) {
                    if (getBlock(wbx, wby, wbz) == 0) {
                        setBlock(wbx, wby, wbz, (byte) 66);
                        m.webCooldown = 220;
                    }
                }
            }

            if (isBlaze) {
                if (m.isFlying) {
                    if (m.flyTicks <= 0 && !blazeRetreating) {
                        m.isFlying = false;
                    } else if (blazeClimb) {
                        if (m.y < WorldGen.H - 3) m.vy = 0.14f;
                        else m.vy = 0f;
                    } else if (blazeRetreating) {
                        float targetHoverY = py + 1.2f;
                        if (m.y < targetHoverY && m.y < WorldGen.H - 3) m.vy = 0.08f;
                        else if (m.y > targetHoverY + 0.8f) m.vy = -0.04f;
                        else m.vy = 0f;
                    } else {
                        byte underNow = getBlock((int) Math.floor(m.x), (int) Math.floor(m.y - 0.35f), (int) Math.floor(m.z));
                        if (isPassableBlock(underNow)) {
                            m.vy = (m.flyTicks > 15) ? 0f : -0.05f;
                        } else {
                            m.vy = 0f;
                            m.isFlying = false;
                            m.flyTicks = 0;
                        }
                    }
                }
                if (!m.isFlying) {
                    m.vy -= 0.025f;
                    if (m.vy < -0.22f) m.vy = -0.22f;
                }
            } else if (!spiderClimb) {
                m.vy -= 0.05f;
                if (mobInWeb && m.vy < -0.06f) m.vy = -0.06f;
                else if (m.vy < -0.6f) m.vy = -0.6f;
            }

            float nextY = m.y + m.vy;
            if ((isBlaze || spiderClimb) && m.vy > 0f) {
                byte above = getBlock((int) Math.floor(m.x), (int) Math.floor(nextY + m.height), (int) Math.floor(m.z));
                if (isPassableBlock(above)) {
                    m.y = nextY;
                    m.onGround = false;
                } else {
                    m.vy = 0f;
                }
            } else {
                byte below = getBlock((int) Math.floor(m.x), (int) Math.floor(nextY), (int) Math.floor(m.z));
                if (isPassableBlock(below)) {
                    m.y = nextY;
                    m.onGround = false;
                } else {
                    if (m.vy < 0) {
                        m.y = (float) Math.floor(nextY) + 1.0f;
                        if (isMagma && !m.onGround) {
                            m.jumpCooldown = (m.panicTicks > 0 || magmaAggro) ? 5 : (10 + rnd.nextInt(12));
                        }
                        m.onGround = true;
                        if (isBlaze && !blazeClimb) {
                            m.isFlying = false;
                            m.flyTicks = 0;
                        }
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
        if (x == 0f) return (y > 0f) ? 1.5708f : (y < 0f ? -1.5708f : 0f);
        float atan, z = y / x;
        if (Math.abs(z) < 1f) {
            atan = z / (1f + 0.28f * z * z);
            if (x < 0f) return (y < 0f) ? (atan - 3.1416f) : (atan + 3.1416f);
        } else {
            atan = 1.5708f - z / (z * z + 0.28f);
            if (y < 0f) return atan - 3.1416f;
        }
        return atan;
    }

        private int getItemDropForBlock(byte b) {
        if (b == 1 || b == 25 || b == 26) return 2; // Трава / пашня -> Земля
        if (b == 5 || b == 7 || b == 44 || b == 45 || b == 51 || b == 67 || b == 68 || b == 69) return 0; // Листва, огонь, стекло, порталы и рамки без дропа
        if (b == 49 || b == 52) return 49;
        if (b == 46) return (rnd.nextInt(3) == 0) ? 151 : 0; // Высокая трава -> Семена (шанс 33%)
        if (b >= 40 && b <= 42) return 151; // Незрелая пшеница -> Семена
        if (b == 43) return 150; // Зрелая пшеница -> Пшеница (+семена добавлены отдельно)
        if (b == 21) return (rnd.nextInt(4) == 0) ? 153 : 21; // Гравий -> Кремень (25%) или гравий
        if (b == 23) return 140; // Глина -> Комок глины

        // Повернутые печки (20, 70..72 обычные, 33..36 горящие) -> Печка (8)
        if (b == 20 || (b >= 70 && b <= 72) || (b >= 33 && b <= 36)) return 8;
        // Верстак (16) -> Верстак (16)
        if (b == 16) return 16;
        // Сундуки (19 и повернутые 37..39, 73) -> Сундук (19)
        if (b == 19 || (b >= 37 && b <= 39) || b == 73) return 19;

        int held = invItem[25 + selectedSlot];
        boolean hasWoodPick = (held == 111 || held == 183);
        boolean hasStonePick = (held == 127);
        boolean hasIronPick = (held == 121);
        boolean hasDiamPick = (held == 123);
        boolean hasAnyPick = (hasWoodPick || hasStonePick || hasIronPick || hasDiamPick);

        if (b == 3) return hasAnyPick ? 12 : 0; // Камень -> Булыжник
        if (b == 12 || b == 22 || b == 27 || b == 28 || b == 31) return hasAnyPick ? b : 0; // Булыжник, кирпичи, песчаник, гладк. песчаник, незерак
        if (b == 11) return hasAnyPick ? 135 : 0; // Уголь
        if (b == 10) return (hasStonePick || hasIronPick || hasDiamPick) ? 142 : 0; // Рудное железо
        if (b == 17) return (hasStonePick || hasIronPick || hasDiamPick) ? 17 : 0; // Желез. блок
        if (b == 9) return (hasIronPick || hasDiamPick) ? 130 : 0; // Алмаз
        if (b == 24) return (hasIronPick || hasDiamPick) ? 24 : 0; // Алмаз. блок
        if (b == 30) return hasDiamPick ? 30 : 0; // Обсидиан — только алмазной киркой!
        if (b == 56) return hasAnyPick ? 188 : 0; // Незер золотая руда -> Рудное золото (188)
        if (b == 59) return hasAnyPick ? 163 : 0; // Незер-кварц руда -> Кварц (163)
        if ((b >= 53 && b <= 55) || (b >= 60 && b <= 63)) return hasAnyPick ? b : 0;
        if (b == 57) return (hasStonePick || hasIronPick || hasDiamPick) ? 57 : 0;
        if (b == 58) return (hasStonePick || hasIronPick || hasDiamPick) ? 58 : 0;
        if (b == 64) return 0; // Спавнер без дропа
        if (b == 66) return 162; // Паутина -> Нить
        

        return b;
    }
    
    private void settleSandColumn(int x, int startY, int z) {
        for (int y = startY; y < WorldGen.H; y++) {
            byte b = getBlock(x, y, z);
            if (b != 14 && b != 21) break;
            int landY = y;
            while (landY > 1 && isPassableBlock(getBlock(x, landY - 1, z))) {
                landY--;
            }
            if (landY != y) {
                setBlock(x, y, z, (byte) 0);
                setBlock(x, landY, z, b);
            }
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
            a.x += a.vx;
            a.y += a.vy;
            a.z += a.vz;

            byte hitB = getBlock((int) Math.floor(a.x), (int) Math.floor(a.y), (int) Math.floor(a.z));
            if (!isPassableBlock(hitB) || a.ageTicks > 80) {
                arrows.removeElementAt(i);
                continue;
            }

            if (!a.fromPlayer) {
                if (Math.abs(a.x - px) < 0.45f && Math.abs(a.z - pz) < 0.45f &&
                    a.y >= py && a.y <= py + getPlayerHeight()) {
                    damagePlayer(3);
                    arrows.removeElementAt(i);
                }
            } else {
                for (int j = mobs.size() - 1; j >= 0; j--) {
                    Mob m = (Mob) mobs.elementAt(j);
                    if (hitsMob(m, a.x, a.y, a.z)) {
                        if (m.type == Mob.TYPE_ENDERMAN) {
                            // Эндермен уворачивается от стрел телепортацией
                            teleportEnderman(m);
                            arrows.removeElementAt(i);
                            break;
                        }
                        if (m.type == Mob.TYPE_CRYSTAL) {
                            SoundManager.play(SoundManager.SND_HIT);
                            mobs.removeElementAt(j);
                            arrows.removeElementAt(i);
                            break;
                        }
                        if (SoundManager.ENABLE_SOUND) {
                            if (m.type == Mob.TYPE_CHICKEN) SoundManager.play(SoundManager.SND_CHICKEN, 2);
                            else if (m.type == Mob.TYPE_PIG) SoundManager.play(SoundManager.SND_PIG, 2);
                            else if (m.type == Mob.TYPE_ZOMBIE) SoundManager.play(SoundManager.SND_ZOMBIE, 2);
                            else SoundManager.play(SoundManager.SND_HIT);
                        }
                        m.hp -= 6;
                        m.hurtTicks = 5;
                        m.panicTicks = 50;
                        if (m.type != Mob.TYPE_DRAGON) m.vy = 0.22f;
                        if (m.hp <= 0) {
                            handleMobKilled(m);
                            mobs.removeElementAt(j);
                        }
                        arrows.removeElementAt(i);
                        break;
                    }
                }
            }
        }
    }

    private float getEyeHeight() { return crouching ? 1.05f : 1.5f; }
    private float getPlayerHeight() { return crouching ? 1.2f : 1.65f; }

    private boolean isPlayerInWater() {
        return getBlock((int) Math.floor(px), (int) Math.floor(py + 0.3f), (int) Math.floor(pz)) == 18;
    }

    private boolean hasSupport(float x, float y, float z) {
        float r = 0.26f;
        int by = (int) Math.floor(y - 0.15f);
        for (int zz = (int) Math.floor(z - r); zz <= (int) Math.floor(z + r); zz++)
            for (int xx = (int) Math.floor(x - r); xx <= (int) Math.floor(x + r); xx++)
                if (!isPassableBlock(getBlock(xx, by, zz))) return true;
        return false;
    }

        private boolean collides(float x, float y, float z) {
        float r = 0.28f, h = getPlayerHeight();
        for (int yy = (int) Math.floor(y); yy <= (int) Math.floor(y + h); yy++)
            for (int zz = (int) Math.floor(z - r); zz <= (int) Math.floor(z + r); zz++)
                for (int xx = (int) Math.floor(x - r); xx <= (int) Math.floor(x + r); xx++) {
                    if (!isPassableBlock(getBlock(xx, yy, zz))) return true;
                    if (getBlock(xx, yy - 1, zz) == 49) return true; // Верхняя половина закрытой двери
                }
        return false;
    }

    private boolean blockOverlapsPlayer(int bx, int by, int bz) {
        float r = 0.28f, h = getPlayerHeight();
        boolean ov = (bx + 1 > px - r && bx < px + r && by + 1 > py && by < py + h && bz + 1 > pz - r && bz < pz + r);
        if (ov) return true;
        // Для 2-блочной двери (49) проверяем перекрытие и с верхней клеткой by + 1
        int hotIdx = 25 + selectedSlot;
        if (invItem[hotIdx] == 49) {
            return (bx + 1 > px - r && bx < px + r && by + 2 > py && by + 1 < py + h && bz + 1 > pz - r && bz < pz + r);
        }
        return false;
    }

    private byte getBlock(int x, int y, int z) {
        if (x < 0 || x >= WorldGen.W || y < 0 || y >= WorldGen.H || z < 0 || z >= WorldGen.D) return 0;
        return blocks[(y * WorldGen.D + z) * WorldGen.W + x];
    }

    private void setBlock(int x, int y, int z, byte id) {
        int W = WorldGen.W, H = WorldGen.H, D = WorldGen.D;
        if (x < 0 || x >= W || y < 0 || y >= H || z < 0 || z >= D) return;
        int col = z * W + x;
        int strideY = W * D;
        int idx = y * strideY + col;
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
                        if (!Renderer3D.isTransparentOrSpecial(blocks[yy * strideY + col])) {
                            top = yy;
                            break;
                        }
                    }
                    roofHeight[col] = top;
                }
            }
        }
        if (oldId == 64 && id != 64) {
            removeSpawner(x, y, z);
        } else if (oldId != 64 && id == 64) {
            setSpawnerMob(x, y, z, Mob.TYPE_BLAZE);
        }
        WorldGen.notifyWaterAround(blocks, x, y, z);
        if (!portalUpdating) {
            if (id == 44) {
                tryLightPortal(x, y, z);
            } else if (id == 68) {
                tryLightEndPortal(x, y, z);
            } else if ((oldId == 30 && id != 30) || (oldId == 51 && id == 0)) {
                extinguishAdjacentPortals(x, y, z);
            } else if ((oldId == 68 && id != 68) || (oldId == 67 && id != 67 && id != 68)) {
                extinguishAdjacentEndPortals(x, y, z);
            }
        }
    }

    private boolean isPortalInteriorReplaceable(byte b) {
        return b == 0 || b == 44 || b == 51;
    }

    private boolean tryLightPortal(int fx, int fy, int fz) {
        if (tryLightPortalAxis(fx, fy, fz, true)) return true;
        return tryLightPortalAxis(fx, fy, fz, false);
    }

    private boolean tryLightPortalAxis(int fx, int fy, int fz, boolean axisX) {
        int W = WorldGen.W, H = WorldGen.H, D = WorldGen.D;
        if (fx < 0 || fx >= W || fy < 0 || fy >= H || fz < 0 || fz >= D) return false;
        if (!isPortalInteriorReplaceable(getBlock(fx, fy, fz))) return false;

        int maxSpan = 21;
        // Поиск нижней и верхней границы из обсидиана (30)
        int minY = fy;
        int steps = 0;
        while (minY > 0 && isPortalInteriorReplaceable(getBlock(fx, minY - 1, fz)) && steps < maxSpan) {
            minY--; steps++;
        }
        if (minY <= 0 || getBlock(fx, minY - 1, fz) != 30) return false;

        int maxY = fy;
        steps = 0;
        while (maxY < H - 1 && isPortalInteriorReplaceable(getBlock(fx, maxY + 1, fz)) && steps < maxSpan) {
            maxY++; steps++;
        }
        if (maxY >= H - 1 || getBlock(fx, maxY + 1, fz) != 30) return false;

        int ph = maxY - minY + 1;
        if (ph < 3 || ph > maxSpan) return false;

        // Поиск левой и правой границы из обсидиана (30)
        int fH = axisX ? fx : fz;
        int maxHBound = axisX ? (W - 1) : (D - 1);
        int minH = fH;
        steps = 0;
        while (minH > 0 && steps < maxSpan) {
            int cx = axisX ? (minH - 1) : fx;
            int cz = axisX ? fz : (minH - 1);
            if (!isPortalInteriorReplaceable(getBlock(cx, fy, cz))) break;
            minH--; steps++;
        }
        int lx = axisX ? (minH - 1) : fx;
        int lz = axisX ? fz : (minH - 1);
        if (minH <= 0 || getBlock(lx, fy, lz) != 30) return false;

        int maxH = fH;
        steps = 0;
        while (maxH < maxHBound && steps < maxSpan) {
            int cx = axisX ? (maxH + 1) : fx;
            int cz = axisX ? fz : (maxH + 1);
            if (!isPortalInteriorReplaceable(getBlock(cx, fy, cz))) break;
            maxH++; steps++;
        }
        int rx = axisX ? (maxH + 1) : fx;
        int rz = axisX ? fz : (maxH + 1);
        if (maxH >= maxHBound || getBlock(rx, fy, rz) != 30) return false;

        int pw = maxH - minH + 1;
        if (pw < 2 || pw > maxSpan) return false;

        // Проверка рамки (углы необязательны, как в оригинале)
        for (int h = minH; h <= maxH; h++) {
            int cx = axisX ? h : fx;
            int cz = axisX ? fz : h;
            if (getBlock(cx, minY - 1, cz) != 30) return false;
            if (getBlock(cx, maxY + 1, cz) != 30) return false;
        }
        for (int y = minY; y <= maxY; y++) {
            if (getBlock(lx, y, lz) != 30) return false;
            if (getBlock(rx, y, rz) != 30) return false;
        }

        // Проверка, что внутри только воздух, огонь или уже портал
        for (int y = minY; y <= maxY; y++) {
            for (int h = minH; h <= maxH; h++) {
                int cx = axisX ? h : fx;
                int cz = axisX ? fz : h;
                if (!isPortalInteriorReplaceable(getBlock(cx, y, cz))) return false;
            }
        }

        // Заполняем внутреннее пространство блоками портала (51)
        portalUpdating = true;
        for (int y = minY; y <= maxY; y++) {
            for (int h = minH; h <= maxH; h++) {
                int cx = axisX ? h : fx;
                int cz = axisX ? fz : h;
                setBlock(cx, y, cz, (byte) 51);
            }
        }
        portalUpdating = false;
        MenuUI.showMsg(MenuUI.MSG_PORTAL_LIT);
        return true;
    }

    private void extinguishAdjacentPortals(int x, int y, int z) {
        int[][] dirs = {{1,0,0},{-1,0,0},{0,1,0},{0,-1,0},{0,0,1},{0,0,-1}};
        boolean hasPortalNeighbor = false;
        for (int d = 0; d < 6; d++) {
            if (getBlock(x + dirs[d][0], y + dirs[d][1], z + dirs[d][2]) == 51) {
                hasPortalNeighbor = true;
                break;
            }
        }
        if (!hasPortalNeighbor) return;

        int[] qx = new int[64];
        int[] qy = new int[64];
        int[] qz = new int[64];
        int head = 0, tail = 0;
        portalUpdating = true;
        for (int d = 0; d < 6; d++) {
            int nx = x + dirs[d][0], ny = y + dirs[d][1], nz = z + dirs[d][2];
            if (getBlock(nx, ny, nz) == 51 && tail < 64) {
                setBlock(nx, ny, nz, (byte) 0);
                qx[tail] = nx; qy[tail] = ny; qz[tail] = nz;
                tail++;
            }
        }
        while (head < tail) {
            int cx = qx[head], cy = qy[head], cz = qz[head];
            head++;
            for (int d = 0; d < 6; d++) {
                int nx = cx + dirs[d][0], ny = cy + dirs[d][1], nz = cz + dirs[d][2];
                if (getBlock(nx, ny, nz) == 51 && tail < 64) {
                    setBlock(nx, ny, nz, (byte) 0);
                    qx[tail] = nx; qy[tail] = ny; qz[tail] = nz;
                    tail++;
                }
            }
        }
        portalUpdating = false;
    }

    private boolean isEndPortalRingComplete(int ox, int fy, int oz) {
        if (ox < 0 || oz < 0 || ox + 4 >= WorldGen.W || oz + 4 >= WorldGen.D) return false;
        for (int i = 1; i <= 3; i++) {
            if (getBlock(ox + i, fy, oz) != 68) return false;
            if (getBlock(ox + i, fy, oz + 4) != 68) return false;
            if (getBlock(ox, fy, oz + i) != 68) return false;
            if (getBlock(ox + 4, fy, oz + i) != 68) return false;
        }
        return true;
    }

    private boolean tryLightEndPortal(int fx, int fy, int fz) {
        if (fy < 0 || fy >= WorldGen.H) return false;
        for (int ox = fx - 4; ox <= fx; ox++) {
            for (int oz = fz - 4; oz <= fz; oz++) {
                boolean onEdge =
                    ((fz == oz || fz == oz + 4) && fx >= ox + 1 && fx <= ox + 3) ||
                    ((fx == ox || fx == ox + 4) && fz >= oz + 1 && fz <= oz + 3);
                if (!onEdge) continue;
                if (!isEndPortalRingComplete(ox, fy, oz)) continue;

                portalUpdating = true;
                for (int dz = 1; dz <= 3; dz++) {
                    for (int dx = 1; dx <= 3; dx++) {
                        setBlock(ox + dx, fy, oz + dz, (byte) 69);
                    }
                }
                portalUpdating = false;
                MenuUI.showMsg(MenuUI.MSG_END_PORTAL_LIT);
                return true;
            }
        }
        return false;
    }

    private void extinguishAdjacentEndPortals(int x, int y, int z) {
        int[][] dirs = {{1,0,0},{-1,0,0},{0,0,1},{0,0,-1}};
        boolean hasPortalNeighbor = false;
        for (int d = 0; d < 4; d++) {
            if (getBlock(x + dirs[d][0], y, z + dirs[d][2]) == 69) {
                hasPortalNeighbor = true;
                break;
            }
        }
        if (!hasPortalNeighbor) return;

        int[] qx = new int[16];
        int[] qz = new int[16];
        int head = 0, tail = 0;
        portalUpdating = true;
        for (int d = 0; d < 4; d++) {
            int nx = x + dirs[d][0], nz = z + dirs[d][2];
            if (getBlock(nx, y, nz) == 69 && tail < 16) {
                setBlock(nx, y, nz, (byte) 0);
                qx[tail] = nx; qz[tail] = nz;
                tail++;
            }
        }
        while (head < tail) {
            int cx = qx[head], cz = qz[head];
            head++;
            for (int d = 0; d < 4; d++) {
                int nx = cx + dirs[d][0], nz = cz + dirs[d][2];
                if (getBlock(nx, y, nz) == 69 && tail < 16) {
                    setBlock(nx, y, nz, (byte) 0);
                    qx[tail] = nx; qz[tail] = nz;
                    tail++;
                }
            }
        }
        portalUpdating = false;
    }

    private int[] findTouchedPortalBlock() {
        int y0 = (int) Math.floor(py + 0.05f);
        int y1 = (int) Math.floor(py + getPlayerHeight() - 0.1f);
        float r = 0.28f;
        int x0 = (int) Math.floor(px - r), x1 = (int) Math.floor(px + r);
        int z0 = (int) Math.floor(pz - r), z1 = (int) Math.floor(pz + r);
        for (int yy = y0; yy <= y1; yy++) {
            for (int zz = z0; zz <= z1; zz++) {
                for (int xx = x0; xx <= x1; xx++) {
                    byte b = getBlock(xx, yy, zz);
                    if (b == 51 || b == 69) {
                        return new int[]{xx, yy, zz, b};
                    }
                }
            }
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
        int ph = maxY - minY + 1;

        int minH = axisX ? tx : tz;
        int maxH = minH;
        if (axisX) {
            while (minH > 1 && getBlock(minH - 1, ty, tz) == 51) minH--;
            while (maxH < W - 2 && getBlock(maxH + 1, ty, tz) == 51) maxH++;
        } else {
            while (minH > 1 && getBlock(tx, ty, minH - 1) == 51) minH--;
            while (maxH < D - 2 && getBlock(tx, ty, maxH + 1) == 51) maxH++;
        }
        int pw = maxH - minH + 1;

        if (pw < 2) pw = 2;
        if (pw > 21) pw = 21;
        if (ph < 3) ph = 3;
        if (ph > 21) ph = 21;

        int minX = axisX ? minH : tx;
        int minZ = axisX ? tz : minH;

        if (axisX) {
            if (minX < 1) minX = 1;
            if (minX + pw > W - 1) minX = Math.max(1, W - 1 - pw);
            if (minZ < 1) minZ = 1;
            if (minZ >= D - 1) minZ = D - 2;
        } else {
            if (minZ < 1) minZ = 1;
            if (minZ + pw > D - 1) minZ = Math.max(1, D - 1 - pw);
            if (minX < 1) minX = 1;
            if (minX >= W - 1) minX = W - 2;
        }
        if (minY < 2) minY = 2;
        if (minY + ph > H - 2) minY = Math.max(2, H - 2 - ph);

        return new int[]{minX, minY, minZ, axisX ? 1 : 0, pw, ph};
    }

    private boolean isProtectedStructureBlock(byte b) {
        return b == 19 || (b >= 37 && b <= 39) || b == 73 || b == 64;
    }

    private void ensurePortalAt(int minX, int minY, int minZ, boolean axisX, int pw, int ph) {
        // Если на этих координатах уже есть активный портал — не перестраиваем
        boolean alreadyExists = true;
        for (int y = minY; y < minY + ph; y++) {
            for (int h = 0; h < pw; h++) {
                int cx = axisX ? (minX + h) : minX;
                int cz = axisX ? minZ : (minZ + h);
                if (getBlock(cx, y, cz) != 51) {
                    alreadyExists = false;
                    break;
                }
            }
            if (!alreadyExists) break;
        }
        if (alreadyExists) return;

        portalUpdating = true;
        // Обсидиановая рамка (не затирает сундук или спавнер крепости)
        for (int h = -1; h <= pw; h++) {
            int cx = axisX ? (minX + h) : minX;
            int cz = axisX ? minZ : (minZ + h);
            if (!isProtectedStructureBlock(getBlock(cx, minY - 1, cz))) setBlock(cx, minY - 1, cz, (byte) 30);
            if (!isProtectedStructureBlock(getBlock(cx, minY + ph, cz))) setBlock(cx, minY + ph, cz, (byte) 30);
        }
        for (int y = minY; y < minY + ph; y++) {
            int lx = axisX ? (minX - 1) : minX;
            int lz = axisX ? minZ : (minZ - 1);
            int rx = axisX ? (minX + pw) : minX;
            int rz = axisX ? minZ : (minZ + pw);
            if (!isProtectedStructureBlock(getBlock(lx, y, lz))) setBlock(lx, y, lz, (byte) 30);
            if (!isProtectedStructureBlock(getBlock(rx, y, rz))) setBlock(rx, y, rz, (byte) 30);
        }

        // Заполнение порталом + безопасная площадка спереди и сзади
        for (int h = 0; h < pw; h++) {
            int cx = axisX ? (minX + h) : minX;
            int cz = axisX ? minZ : (minZ + h);
            for (int y = minY; y < minY + ph; y++) {
                if (!isProtectedStructureBlock(getBlock(cx, y, cz))) setBlock(cx, y, cz, (byte) 51);
            }
            // Площадка и воздух для безопасного выхода из портала (в сторону ±1 по нормали)
            int s1x = axisX ? cx : (cx - 1);
            int s1z = axisX ? (cz - 1) : cz;
            int s2x = axisX ? cx : (cx + 1);
            int s2z = axisX ? (cz + 1) : cz;
            if (isPassableBlock(getBlock(s1x, minY - 1, s1z))) setBlock(s1x, minY - 1, s1z, (byte) 30);
            if (isPassableBlock(getBlock(s2x, minY - 1, s2z))) setBlock(s2x, minY - 1, s2z, (byte) 30);
            for (int y = minY; y < minY + Math.min(2, ph); y++) {
                if (!isProtectedStructureBlock(getBlock(s1x, y, s1z))) setBlock(s1x, y, s1z, (byte) 0);
                if (!isProtectedStructureBlock(getBlock(s2x, y, s2z))) setBlock(s2x, y, s2z, (byte) 0);
            }
        }
        portalUpdating = false;
    }

    private synchronized void switchDimension(int tx, int ty, int tz) {
        if (inEnd) {
            endBlocks = blocks;
            endRot = WorldGen.extractRotations(blocks);
            inEnd = false;
            WorldGen.setSize(overworldSize);
            if (overworldBlocks == null) overworldBlocks = WorldGen.generate(overworldSize, 0, null);
            blocks = overworldBlocks;
            WorldGen.initWater(WorldGen.W * WorldGen.H * WorldGen.D);
            WorldGen.applyRotations(blocks, overworldRot);
        }
        int[] frame = findPortalFrame(tx, ty, tz);
        int minX = frame[0], minY = frame[1], minZ = frame[2];
        boolean axisX = (frame[3] == 1);
        int pw = frame[4], ph = frame[5];

        if (!inNether) {
            overworldBlocks = blocks;
            overworldRot = WorldGen.extractRotations(blocks);
            inNether = true;
            WorldGen.setSize(overworldSize);
            boolean freshlyGenerated = false;
            if (netherBlocks == null) {
                netherBlocks = WorldGen.generateNether(overworldSize, minX, minY, minZ, axisX, pw, ph);
                netherChests.clear();
                if (WorldGen.netherFortressChestX != -1) {
                    netherChestX = WorldGen.netherFortressChestX;
                    netherChestY = WorldGen.netherFortressChestY;
                    netherChestZ = WorldGen.netherFortressChestZ;
                    String cKey = netherChestX + "," + netherChestY + "," + netherChestZ;
                    int[][] cData = new int[2][35];
                    cData[0][0] = 176; // Жемчуг Края (ender_pearl)
                    cData[1][0] = 16;  // 16 штук
                    netherChests.put(cKey, cData);
                    WorldGen.saveFortressChest(currentWorldName, netherChestX, netherChestY, netherChestZ, cData);
                }
                freshlyGenerated = true;
            }
            blocks = netherBlocks;
            WorldGen.initWater(WorldGen.W * WorldGen.H * WorldGen.D);
            WorldGen.applyRotations(blocks, netherRot);
            rebuildRoofHeight();
            selectDimensionRefs(1);
            if (freshlyGenerated || spawners.size() == 0) scanSpawners();
            ensurePortalAt(minX, minY, minZ, axisX, pw, ph);
            MenuUI.showMsg(MenuUI.MSG_ENTER_NETHER);
        } else {
            netherBlocks = blocks;
            netherRot = WorldGen.extractRotations(blocks);
            inNether = false;
            WorldGen.setSize(overworldSize);
            if (overworldBlocks == null) overworldBlocks = WorldGen.generate(overworldSize, 0, null);
            blocks = overworldBlocks;
            WorldGen.initWater(WorldGen.W * WorldGen.H * WorldGen.D);
            WorldGen.applyRotations(blocks, overworldRot);
            rebuildRoofHeight();
            selectDimensionRefs(0);
            ensurePortalAt(minX, minY, minZ, axisX, pw, ph);
            MenuUI.showMsg(MenuUI.MSG_ENTER_OVERWORLD);
        }

        renderer.markVisDirty();
        renderer.forceLightUpdate();

        px = axisX ? (minX + pw * 0.5f) : (minX + 0.5f);
        pz = axisX ? (minZ + 0.5f) : (minZ + pw * 0.5f);
        py = minY + 0.05f;
        vy = 0f;
        portalTicks = 0;
        activePortalType = 0;
        portalCooldown = true;
        breakTicks = 0;
        targetX = -1;
        burnTicks = 0;
        if (SoundManager.ENABLE_SOUND) wasInLiquid = false;
        SoundManager.play(SoundManager.SND_PORTAL);
    }

    private boolean trySpawnEndermanNear(float minDist, float maxDist, boolean isNether) {
        int W = WorldGen.W, H = WorldGen.H, D = WorldGen.D;
        for (int attempt = 0; attempt < 8; attempt++) {
            float ang = rnd.nextFloat() * 6.2832f;
            float dist = minDist + rnd.nextFloat() * Math.max(0.5f, maxDist - minDist);
            int mx = (int) Math.floor(px + (float) Math.sin(ang) * dist);
            int mz = (int) Math.floor(pz + (float) Math.cos(ang) * dist);
            if (mx < 1 || mx >= W - 1 || mz < 1 || mz >= D - 1) continue;

            int yStart = isNether ? 30 : Math.min(H - 4, WorldGen.END_SURFACE_Y + 3);
            int yEnd = isNether ? 8 : Math.max(2, WorldGen.END_SURFACE_Y - 3);
            for (int y = yStart; y >= yEnd; y--) {
                byte ground = getBlock(mx, y - 1, mz);
                if (ground == 0 || ground == 18 || ground == 32 || ground == 44 || ground == 51 || ground == 69) continue;
                if (isPassableBlock(ground)) continue;
                if (!isNether && ground != 63) continue;
                byte b0 = getBlock(mx, y, mz);
                byte b1 = getBlock(mx, y + 1, mz);
                byte b2 = getBlock(mx, y + 2, mz);
                if (b0 == 0 && b1 == 0 && b2 == 0) {
                    mobs.addElement(new Mob(Mob.TYPE_ENDERMAN, mx + 0.5f, y + 0.05f, mz + 0.5f));
                    return true;
                }
            }
        }
        return false;
    }

    private void spawnEndCrystalsFromTowers() {
        for (int i = 0; i < WorldGen.endTowerCount; i++) {
            float cx = WorldGen.endTowerX[i] + 0.5f;
            float cy = WorldGen.endTowerY[i] + 1.0f;
            float cz = WorldGen.endTowerZ[i] + 0.5f;
            mobs.addElement(new Mob(Mob.TYPE_CRYSTAL, cx, cy, cz));
        }
    }

    private int countEndCrystals() {
        int cnt = 0;
        for (int i = 0; i < mobs.size(); i++) {
            Mob m = (Mob) mobs.elementAt(i);
            if (m.type == Mob.TYPE_CRYSTAL) cnt++;
        }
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
        float dx = WorldGen.endIslandCenterX + 0.5f;
        float dy = Math.min(WorldGen.H - 4.0f, WorldGen.END_SURFACE_Y + 9.0f);
        float dz = Math.max(3.0f, WorldGen.endIslandCenterZ + 0.5f - 8.0f);
        Mob dragon = new Mob(Mob.TYPE_DRAGON, dx, dy, dz);
        dragon.dragonState = 0;
        dragon.dragonTimer = 240 + rnd.nextInt(100);
        dragon.dragonAngle = rnd.nextFloat() * 6.2832f;
        mobs.addElement(dragon);
        lastDragonHealTime = System.currentTimeMillis();
    }

    private void setEndReturnPortalLit(boolean lit) {
        if (blocks == null || blocks.length < WorldGen.W * WorldGen.H * WorldGen.D) return;
        int cx = WorldGen.endReturnPortalX;
        int cy = WorldGen.endReturnPortalY;
        int cz = WorldGen.endReturnPortalZ;
        if (cx <= 0 || cz <= 0 || cx >= WorldGen.W - 1 || cz >= WorldGen.D - 1) {
            cx = WorldGen.W / 2;
            cy = WorldGen.END_SURFACE_Y;
            cz = WorldGen.D / 2;
            WorldGen.endReturnPortalX = cx;
            WorldGen.endReturnPortalY = cy;
            WorldGen.endReturnPortalZ = cz;
        }
        byte innerId = lit ? (byte) 69 : (byte) 0;
        portalUpdating = true;
        for (int dz = -1; dz <= 1; dz++) {
            for (int dx = -1; dx <= 1; dx++) {
                setBlock(cx + dx, cy, cz + dz, innerId);
            }
        }
        portalUpdating = false;
        WorldGen.setEndReturnPortalLit(blocks, WorldGen.W, lit);
    }

    private void spawnInitialEndermen() {
        int W = WorldGen.W, D = WorldGen.D;
        int target = Math.min(6, Math.max(2, maxEntities / 3));
        int spawned = 0;
        for (int attempt = 0; attempt < 32 && spawned < target; attempt++) {
            float ang = rnd.nextFloat() * 6.2832f;
            float dist = 5f + rnd.nextFloat() * 9f;
            int mx = (int) Math.floor(WorldGen.endIslandCenterX + (float) Math.sin(ang) * dist);
            int mz = (int) Math.floor(WorldGen.endIslandCenterZ + (float) Math.cos(ang) * dist);
            if (mx < 2 || mx >= W - 2 || mz < 2 || mz >= D - 2) continue;
            for (int y = WorldGen.END_SURFACE_Y + 3; y >= WorldGen.END_SURFACE_Y - 2; y--) {
                if (getBlock(mx, y - 1, mz) == 63 &&
                    getBlock(mx, y, mz) == 0 &&
                    getBlock(mx, y + 1, mz) == 0 &&
                    getBlock(mx, y + 2, mz) == 0) {
                    mobs.addElement(new Mob(Mob.TYPE_ENDERMAN, mx + 0.5f, y + 0.05f, mz + 0.5f));
                    spawned++;
                    break;
                }
            }
        }
    }

    private synchronized void switchEndDimension() {
        if (!inEnd) {
            endReturnFromNether = inNether;
            endReturnX = px;
            endReturnY = py;
            endReturnZ = pz;
            if (inNether) {
                netherBlocks = blocks;
                netherRot = WorldGen.extractRotations(blocks);
                inNether = false;
            } else {
                overworldBlocks = blocks;
                overworldRot = WorldGen.extractRotations(blocks);
            }

            inEnd = true;
            if (endBlocks == null || endBlocks.length < WorldGen.getEndSize(endSize) * WorldGen.H * WorldGen.getEndSize(endSize)) {
                endSize = WorldGen.getEndSize(overworldSize);
                endBlocks = WorldGen.generateEnd(endSize);
                WorldGen.setSize(endSize);
                blocks = endBlocks;
                endRot = null;
                WorldGen.initWater(WorldGen.W * WorldGen.H * WorldGen.D);
                rebuildRoofHeight();
                endMobs.removeAllElements();
                endDrops.removeAllElements();
                endArrows.removeAllElements();
                endSpawners.removeAllElements();
                endChests.clear();
                endNeedsCrystalScan = false;
                selectDimensionRefs(2);
                spawnEndCrystalsFromTowers();
                spawnInitialEndermen();
                if (!endDragonDefeated) {
                    setEndReturnPortalLit(false);
                    spawnEnderDragon();
                }
            } else {
                endSize = WorldGen.getEndSize(endSize);
                WorldGen.setSize(endSize);
                blocks = endBlocks;
                WorldGen.initWater(WorldGen.W * WorldGen.H * WorldGen.D);
                WorldGen.applyRotations(blocks, endRot);
                rebuildRoofHeight();
                selectDimensionRefs(2);
                if (endNeedsCrystalScan) {
                    WorldGen.scanEndTowers(endBlocks, endSize);
                    if (endMobs.size() == 0) {
                        spawnEndCrystalsFromTowers();
                        spawnInitialEndermen();
                    }
                    endNeedsCrystalScan = false;
                }
                if (!endDragonDefeated) {
                    setEndReturnPortalLit(false);
                    if (findActiveDragon() == null) spawnEnderDragon();
                }
                lastDragonHealTime = System.currentTimeMillis();
            }

            px = WorldGen.endSpawnX + 0.5f;
            py = WorldGen.endSpawnY + 0.05f;
            pz = WorldGen.endSpawnZ + 0.5f;
            yaw = 3.14159f;
            pitch = 0.08f;
            MenuUI.showMsg(MenuUI.MSG_ENTER_END);
        } else {
            endBlocks = blocks;
            endRot = WorldGen.extractRotations(blocks);
            inEnd = false;
            WorldGen.setSize(overworldSize);

            if (endReturnFromNether && netherBlocks != null) {
                inNether = true;
                blocks = netherBlocks;
                selectDimensionRefs(1);
                MenuUI.showMsg(MenuUI.MSG_ENTER_NETHER);
            } else {
                inNether = false;
                if (overworldBlocks == null) overworldBlocks = WorldGen.generate(overworldSize, 0, null);
                blocks = overworldBlocks;
                selectDimensionRefs(0);
                MenuUI.showMsg(MenuUI.MSG_ENTER_OVERWORLD);
            }
            WorldGen.initWater(WorldGen.W * WorldGen.H * WorldGen.D);
            WorldGen.applyRotations(blocks, inNether ? netherRot : overworldRot);
            rebuildRoofHeight();

            if (endReturnX >= 0f && endReturnZ >= 0f && endReturnX < WorldGen.W && endReturnZ < WorldGen.D) {
                px = endReturnX;
                py = endReturnY;
                pz = endReturnZ;
            } else {
                int cx = WorldGen.W / 2, cz = WorldGen.D / 2;
                px = cx + 0.5f;
                pz = cz + 0.5f;
                py = findSafeSpawnY(cx, cz);
            }
        }

        renderer.markVisDirty();
        renderer.forceLightUpdate();

        vy = 0f;
        portalTicks = 0;
        activePortalType = 0;
        portalCooldown = true;
        breakTicks = 0;
        targetX = -1;
        burnTicks = 0;
        if (SoundManager.ENABLE_SOUND) wasInLiquid = false;
        SoundManager.play(SoundManager.SND_PORTAL);
    }

    private int getMobTypeFromEgg(int item) {
        if (item == 102) return Mob.TYPE_CHICKEN;
        if (item == 110) return Mob.TYPE_PIG;
        if (item == 171) return Mob.TYPE_ZOMBIE;
        if (item == 172) return Mob.TYPE_SKELETON;
        if (item == 173) return Mob.TYPE_BLAZE;
        if (item == 190) return Mob.TYPE_MAGMA;
        return -1;
    }

    private void setSpawnerMob(int x, int y, int z, int mobType) {
        for (int i = 0; i < spawners.size(); i++) {
            int[] sp = (int[]) spawners.elementAt(i);
            if (sp[0] == x && sp[1] == y && sp[2] == z) {
                sp[3] = mobType;
                sp[4] = 40;
                return;
            }
        }
        spawners.addElement(new int[]{x, y, z, mobType, 40});
    }

    private void removeSpawner(int x, int y, int z) {
        for (int i = spawners.size() - 1; i >= 0; i--) {
            int[] sp = (int[]) spawners.elementAt(i);
            if (sp[0] == x && sp[1] == y && sp[2] == z) {
                spawners.removeElementAt(i);
            }
        }
    }

    private void fillDungeonChestLoot(int[][] data) {
        if (data == null || data.length < 2) return;
        // Пул лута: {itemId, minCount, maxCount}
        int[][] pool = {
            {136, 1, 5},  // Железный слиток
            {187, 1, 4},  // Золотой слиток
            {130, 1, 2},  // Алмаз
            {149, 1, 3},  // Хлеб
            {162, 1, 6},  // Нить
            {155, 1, 5},  // Кость
            {147, 2, 8},  // Стрелы
            {135, 2, 7},  // Уголь
            {150, 1, 5},  // Пшеница
            {151, 1, 4},  // Семена
            {47,  2, 8},  // Факелы
            {139, 1, 5},  // Гнилая плоть
            {138, 1, 3},  // Яблоко
            {165, 1, 1},  // Золотое яблоко
            {148, 1, 1},  // Лук
            {114, 1, 1},  // Пустое ведро
            {152, 1, 1},  // Огниво
            {137, 1, 1},  // Железный меч
            {146, 1, 1},  // Железный шлем
            {166, 1, 1},  // Золотой шлем
            {176, 1, 2},  // Жемчуг Края
            {12,  4, 16}, // Булыжник
            {14,  2, 8}   // Песок
        };
        int stacks = 5 + rnd.nextInt(5); // 5..9 случайных предметов
        for (int s = 0; s < stacks; s++) {
            int slot = rnd.nextInt(35);
            for (int tries = 0; tries < 10 && data[0][slot] != 0; tries++) {
                slot = rnd.nextInt(35);
            }
            if (data[0][slot] != 0) continue;
            int[] entry = pool[rnd.nextInt(pool.length)];
            int itemId = entry[0];
            int minC = entry[1];
            int maxC = entry[2];
            int cnt = (getMaxStack(itemId) == 1) ? 1 : (minC + rnd.nextInt(maxC - minC + 1));
            data[0][slot] = itemId;
            data[1][slot] = cnt;
        }
    }

    private void populateDungeonChests() {
        dungeonChest1X = WorldGen.dungeonChest1X;
        dungeonChest1Y = WorldGen.dungeonChest1Y;
        dungeonChest1Z = WorldGen.dungeonChest1Z;
        dungeonChest2X = WorldGen.dungeonChest2X;
        dungeonChest2Y = WorldGen.dungeonChest2Y;
        dungeonChest2Z = WorldGen.dungeonChest2Z;

        int[][] d1 = null;
        int[][] d2 = null;
        if (dungeonChest1X != -1) {
            d1 = new int[2][35];
            fillDungeonChestLoot(d1);
            overworldChests.put(dungeonChest1X + "," + dungeonChest1Y + "," + dungeonChest1Z, d1);
        }
        if (dungeonChest2X != -1) {
            d2 = new int[2][35];
            fillDungeonChestLoot(d2);
            overworldChests.put(dungeonChest2X + "," + dungeonChest2Y + "," + dungeonChest2Z, d2);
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
        for (int y = 0; y < WorldGen.H; y++) {
            for (int z = 0; z < WorldGen.D; z++) {
                for (int x = 0; x < WorldGen.W; x++, idx++) {
                    if (blocks[idx] == 64) {
                        int mType = Mob.TYPE_BLAZE;
                        if (!inNether && !inEnd) {
                            if ((x == WorldGen.dungeonSpawnerX && y == WorldGen.dungeonSpawnerY && z == WorldGen.dungeonSpawnerZ) ||
                                (y > 0 && getBlock(x, y - 1, z) == 12)) {
                                mType = Mob.TYPE_SPIDER;
                            }
                        }
                        spawners.addElement(new int[]{x, y, z, mType, 40});
                    }
                }
            }
        }
    }

    private void tickSpawners() {
        if (spawners.size() == 0) return;
        float eyeY = py + getEyeHeight();
        int loadedR = renderDist;
        int loadedRSq = loadedR * loadedR;
        int loadedMobs = -1;
        for (int i = spawners.size() - 1; i >= 0; i--) {
            int[] sp = (int[]) spawners.elementAt(i);
            int sx = sp[0], sy = sp[1], sz = sp[2];
            if (sx < 0 || sx >= WorldGen.W || sy < 0 || sy >= WorldGen.H || sz < 0 || sz >= WorldGen.D ||
                getBlock(sx, sy, sz) != 64) {
                spawners.removeElementAt(i);
                continue;
            }
            float dx = (sx + 0.5f) - px;
            float dy = (sy + 0.5f) - eyeY;
            float dz = (sz + 0.5f) - pz;
            float horizDistSq = dx * dx + dz * dz;
            float dist3DSq = horizDistSq + dy * dy;

            // Спавнер работает только в прогруженной зоне и максимум в 5 блоках от игрока
            boolean inLoadedZone = (horizDistSq <= loadedRSq) &&
                                   (Math.abs(dx) <= loadedR) &&
                                   (Math.abs(dy) <= loadedR) &&
                                   (Math.abs(dz) <= loadedR);
            if (!inLoadedZone || dist3DSq > 25.0f) continue;

            if (loadedMobs < 0) loadedMobs = countMobsInLoadedZone();
            if (loadedMobs >= maxEntities) continue;

            sp[4]--;
            if (sp[4] <= 0) {
                sp[4] = 80 + rnd.nextInt(60);
                int mType = sp[3];
                for (int attempt = 0; attempt < 6; attempt++) {
                    int mx = sx + rnd.nextInt(5) - 2;
                    int my = sy + rnd.nextInt(3) - 1;
                    int mz = sz + rnd.nextInt(5) - 2;
                    if (mx < 0 || mx >= WorldGen.W || my < 1 || my >= WorldGen.H - 2 || mz < 0 || mz >= WorldGen.D) continue;
                    if (isPassableBlock(getBlock(mx, my, mz)) && isPassableBlock(getBlock(mx, my + 1, mz))) {
                        float mxF = mx + 0.5f;
                        float mzF = mz + 0.5f;
                        mobs.addElement(new Mob(mType, mxF, my + 0.05f, mzF));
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
        int lastX = (int) Math.floor(rx), lastY = (int) Math.floor(ry), lastZ = (int) Math.floor(rz);

        for (int i = 0; i < 45; i++) {
            rx += vx * 0.1f; ry += vyDir * 0.1f; rz += vz * 0.1f;
            int bx = (int) Math.floor(rx), by = (int) Math.floor(ry), bz = (int) Math.floor(rz);
            byte b = getBlock(bx, by, bz);
                        byte below = getBlock(bx, by - 1, bz);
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
        if (state == ST_GAME) {
            boolean headInWater = (getBlock((int) Math.floor(px), (int) Math.floor(py + getEyeHeight()), (int) Math.floor(pz)) == 18);
            renderer.render(g, sw, sh, resScale, blocks, WorldGen.liqLvl, drops, mobs, arrows, spawners, px, py + getEyeHeight(), pz, yaw, pitch, renderDist, lodDist, worldTime, hitX, hitY, hitZ, headInWater, portalTicks, inNether, inEnd, activePortalType);
            int dragonHp = -1;
            boolean dragonHealing = false;
            Mob activeDragon = findActiveDragon();
            if (activeDragon != null) {
                dragonHp = activeDragon.hp;
                if (dragonHp < 0) dragonHp = 0;
                if (dragonHp > Mob.DRAGON_MAX_HP) dragonHp = Mob.DRAGON_MAX_HP;
                dragonHealing = (dragonHp > 0 && countEndCrystals() > 0);
            }
            MenuUI.drawHUD(g, sw, sh, invItem, invCount, selectedSlot, renderer, crouching, breakTicks, breakMaxTicks, showFps, currentFps, isCreative, hp, hunger, hudSize, dragonHp, Mob.DRAGON_MAX_HP, dragonHealing);
        } else if (state == ST_MENU) {
            MenuUI.drawMenu(g, sw, sh, menuIdx);
            if (lastSaveError != null) {
                g.setFont(Font.getFont(Font.FACE_SYSTEM, Font.STYLE_PLAIN, Font.SIZE_SMALL));
                int boxY = sh - 34;
                g.setColor(0xFF7A1414);
                g.fillRect(4, boxY, sw - 8, 30);
                g.setColor(0xFFFFFFFF);
                g.drawRect(4, boxY, sw - 8, 30);
                String line1 = lastSaveError;
                String line2 = "";
                int errLen = lastSaveError.length();
                int mid = errLen / 2;
                int splitIdx = -1;
                int bestDist = errLen;
                for (int i = 1; i < errLen - 1; i++) {
                    if (lastSaveError.charAt(i) == ' ') {
                        int d = Math.abs(i - mid);
                        if (d < bestDist) {
                            bestDist = d;
                            splitIdx = i;
                        }
                    }
                }
                if (splitIdx > 0) {
                    line1 = lastSaveError.substring(0, splitIdx);
                    line2 = lastSaveError.substring(splitIdx + 1);
                } else if (errLen > 28) {
                    line1 = lastSaveError.substring(0, mid);
                    line2 = lastSaveError.substring(mid);
                }
                int cx = g.getClipX(), cy = g.getClipY(), cw = g.getClipWidth(), ch = g.getClipHeight();
                g.setClip(6, boxY + 1, sw - 12, 28);
                if (line2.length() > 0) {
                    g.drawString(line1, 8, boxY + 2, Graphics.TOP | Graphics.LEFT);
                    g.drawString(line2, 8, boxY + 15, Graphics.TOP | Graphics.LEFT);
                } else {
                    g.drawString(line1, 8, boxY + 9, Graphics.TOP | Graphics.LEFT);
                }
                g.setClip(cx, cy, cw, ch);
                g.setFont(Font.getDefaultFont());
            }
        } else if (state == ST_SETTINGS) {
            boolean curSound = false;
            if (SoundManager.ENABLE_SOUND) curSound = SoundManager.enabled;
            MenuUI.drawSettings(g, sw, sh, curSound, showFps, resScale, hudSize, renderDist, lodDist, camTapMode, cheatsEnabled, settingsFromPause, settingsIdx);
        } else if (state == ST_CHEATS) {
            MenuUI.drawCheatsMenu(g, sw, sh, worldTime, isCreative, cheatsIdx);
        } else if (state == ST_GAMERULES) {
            MenuUI.drawGamerulesMenu(g, sw, sh, maxEntities, keepInventory, gameruleIdx);
        } else if (state == ST_WORLDS) {
            MenuUI.drawWorlds(g, sw, sh, worlds, worldIdx);
        } else if (state == ST_DEL_WORLD) {
            MenuUI.drawDeleteConfirm(g, sw, sh, (String) worlds.elementAt(worldIdx - 1));
        } else if (state == ST_CREATE) {
            MenuUI.drawCreate(g, sw, sh, newWorldName, newWorldSize, templateType, isCreative, customPattern, createIdx);
        } else if (state == ST_PAUSE) {
            MenuUI.drawPause(g, sw, sh, pauseIdx);
        } else if (state == ST_INV) {
            MenuUI.drawInv(g, sw, sh, isCreative, invTab, invCursor, heldSlot, dropHoldTicks, DROP_HOLD_MAX,
                           invItem, invCount, armorItem, menuSlot, craftItem, craftCount, craftOutItem, craftOutCount, renderer);
        } else if (state == ST_WORKBENCH) {
            MenuUI.drawWorkbench(g, sw, sh, wbCursor, wbItem, wbCount, wbOutItem, wbOutCount,
                                 invItem, invCount, menuSlot, renderer);
        } else if (state == ST_FURNACE) {
            MenuUI.drawFurnace(g, sw, sh, furnCursor, furnInItem, furnInCount, furnFuelItem, furnFuelCount,
                               furnOutItem, furnOutCount, furnBurnTicks, furnBurnMax, furnCookTicks, furnCookMax,
                               invItem, invCount, menuSlot, renderer);
        } else if (state == ST_CHEST) {
            MenuUI.drawChest(g, sw, sh, chestCursor, chestItem, chestCount, invItem, invCount, menuSlot, renderer);
        } else if (state == ST_CHAT) {
            MenuUI.drawChat(g, sw, sh, chat);
        } else if (state == ST_DEAD) {
            MenuUI.drawDead(g, sw, sh);
        }
    }

    private int getFacingDir() {
        float sx = (float) Math.sin(yaw);
        float cz = (float) Math.cos(yaw);
        if (Math.abs(cz) >= Math.abs(sx)) return (cz > 0) ? 0 : 1;
        return (sx > 0) ? 2 : 3;
    }
    private boolean consumeItemFromInv(int itemId) {
        for (int i = 29; i >= 0; i--) {
            if (invItem[i] == itemId && invCount[i] > 0) {
                invCount[i]--;
                if (invCount[i] <= 0) { invCount[i] = 0; invItem[i] = 0; }
                return true;
            }
        }
        return false;
    }
        protected synchronized void keyPressed(int keyCode) {
        boolean isRightSoft = (keyCode == -7);

        if (state == ST_GAME) {
            if (isRightSoft) { SoundManager.play(SoundManager.SND_CLICK); state = ST_CHAT; return; }
            if (keyCode == KEY_NUM1) {
                k1 = true;
                return;
            }
            if (keyCode == KEY_NUM2) { k2 = true; return; }
            if (keyCode == KEY_NUM3) {
                int hotIdx = 25 + selectedSlot;
                int item = invItem[hotIdx], cnt = invCount[hotIdx];
                boolean emptyHand = (item <= 0 || cnt <= 0);

                if ((!crouching || emptyHand) && hitX != -1) {
                    byte targetB = getBlock(hitX, hitY, hitZ);
                    if (targetB == 49 || targetB == 52) { setBlock(hitX, hitY, hitZ, (byte) (targetB == 49 ? 52 : 49)); if (SoundManager.ENABLE_SOUND) SoundManager.play(SoundManager.SND_DOOR); return; }
                    byte belowB = getBlock(hitX, hitY - 1, hitZ);
                    if (belowB == 49 || belowB == 52) { setBlock(hitX, hitY - 1, hitZ, (byte) (belowB == 49 ? 52 : 49)); if (SoundManager.ENABLE_SOUND) SoundManager.play(SoundManager.SND_DOOR); return; }
                    if (targetB == 16) { wbCursor = 0; menuSlot = 5 + selectedSlot; SoundManager.play(SoundManager.SND_CLICK); state = ST_WORKBENCH; return; }
                    if (targetB == 8 || targetB == 20 || (targetB >= 70 && targetB <= 72) || (targetB >= 33 && targetB <= 36)) {
 furnX = hitX; furnY = hitY; furnZ = hitZ; furnCursor = 0; menuSlot = 5 + selectedSlot; SoundManager.play(SoundManager.SND_CLICK); state = ST_FURNACE; return; }
                    if (targetB == 19 || (targetB >= 37 && targetB <= 39) || targetB == 73) { SoundManager.play(SoundManager.SND_CLICK); openChestAt(hitX, hitY, hitZ); return; }
                }
                if (emptyHand) return;

                if ((item == 104 || item == 128 || item == 113 || item == 132 || item == 184) && hitX != -1) {
                    byte hb = getBlock(hitX, hitY, hitZ);
                    if ((hb == 1 || hb == 2) && getBlock(hitX, hitY + 1, hitZ) == 0) {
                        setBlock(hitX, hitY, hitZ, (byte) 25);
                        SoundManager.play(SoundManager.SND_PLACE);
                        return;
                    }
                }
                if (item == 151 && hitX != -1) {
                    byte hb = getBlock(hitX, hitY, hitZ);
                    if ((hb == 25 || hb == 26) && getBlock(hitX, hitY + 1, hitZ) == 0) {
                        setBlock(hitX, hitY + 1, hitZ, (byte) 40);
                        SoundManager.play(SoundManager.SND_PLACE);
                        if (!isCreative) { invCount[hotIdx]--; if (invCount[hotIdx] <= 0) invItem[hotIdx] = 0; }
                        return;
                    }
                }

                // Зажигалка / огниво (152): поджигает блоки, создавая огонь (44)
                if (item == 152) {
                    if (hitX != -1) {
                        byte hb = getBlock(hitX, hitY, hitZ);
                        if (hb == 46 || hb == 65 || (hb >= 40 && hb <= 43)) {
                            setBlock(hitX, hitY, hitZ, (byte) 44);
                            SoundManager.play(SoundManager.SND_PLACE);
                            return;
                        }
                    }
                    if (placeX != -1 && placeY >= 0 && placeY < WorldGen.H &&
                        placeX >= 0 && placeX < WorldGen.W && placeZ >= 0 && placeZ < WorldGen.D) {
                        byte pb = getBlock(placeX, placeY, placeZ);
                        if (pb == 0 || pb == 46 || pb == 65 || (pb >= 40 && pb <= 43)) {
                            setBlock(placeX, placeY, placeZ, (byte) 44);
                            SoundManager.play(SoundManager.SND_PLACE);
                            return;
                        }
                    }
                    return;
                }
                // Лук (148): стреляет стрелой (147) по нажатию 3
                if (item == 148) {
                    if (countArrowsInLoadedZone() < maxEntities) {
                        if (isCreative || consumeItemFromInv(147)) {
                            float sinY = (float) Math.sin(yaw), cosY = (float) Math.cos(yaw);
                            float sinP = (float) Math.sin(pitch), cosP = (float) Math.cos(pitch);
                            float spdA = 0.65f;
                            arrows.addElement(Mob.createArrow(
                                px + sinY * 0.4f, py + getEyeHeight() - 0.1f, pz + cosY * 0.4f,
                                sinY * cosP * spdA, -sinP * spdA + 0.05f, cosY * cosP * spdA, true
                            ));
                        } else {
                            MenuUI.showMsg(MenuUI.MSG_NO_ARROWS);
                        }
                    } else {
                        MenuUI.showMsg(MenuUI.arrowLimit(maxEntities));
                    }
                    return;
                }

    
                if (item == 165) {
                    hp = 20;
                    hunger = 20;
                    SoundManager.play(SoundManager.SND_EAT);
                    if (!isCreative) { invCount[hotIdx]--; if (invCount[hotIdx] <= 0) invItem[hotIdx] = 0; }
                    return;
                }

                int foodGain = 0;
                

                if (item == 125 || item == 149) foodGain = 3;
                else if (item == 134 || item == 138) foodGain = 2;
                else if (item == 117 || item == 133 || item == 139) foodGain = 1;
                if (foodGain > 0 && (isCreative || hunger < 20)) {
                    hunger = Math.min(20, hunger + foodGain);
                    SoundManager.play(SoundManager.SND_EAT);
                    if (!isCreative) { invCount[hotIdx]--; if (invCount[hotIdx] <= 0) invItem[hotIdx] = 0; }
                    return;
                }

                int eggMobType = getMobTypeFromEgg(item);
                if (eggMobType != -1) {
                    // Нажатие яйцом по спавнеру (64) меняет спавнящегося моба
                    if (hitX != -1 && getBlock(hitX, hitY, hitZ) == 64) {
                        setSpawnerMob(hitX, hitY, hitZ, eggMobType);
                        if (!isCreative) { invCount[hotIdx]--; if (invCount[hotIdx] <= 0) invItem[hotIdx] = 0; }
                        MenuUI.showMsg(MenuUI.MSG_SPAWNER_SET);
                        return;
                    }
                    if (placeX != -1) {
                        if (countMobsInLoadedZone() >= maxEntities) {
                            MenuUI.showMsg(MenuUI.entityLimit(maxEntities));
                            return;
                        }
                        mobs.addElement(new Mob(eggMobType, placeX + 0.5f, placeY + 0.05f, placeZ + 0.5f));
                        if (!isCreative) { invCount[hotIdx]--; if (invCount[hotIdx] <= 0) invItem[hotIdx] = 0; }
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
                    if (belowBase != 29 && belowBase != 30) {
                        MenuUI.showMsg(MenuUI.MSG_CRYSTAL_NEED_BASE);
                        return;
                    }
                    if (!isPassableBlock(getBlock(placeX, placeY, placeZ))) return;
                    if (countMobsInLoadedZone() >= maxEntities) {
                        MenuUI.showMsg(MenuUI.entityLimit(maxEntities));
                        return;
                    }
                    mobs.addElement(new Mob(Mob.TYPE_CRYSTAL, placeX + 0.5f, placeY, placeZ + 0.5f));
                    if (!isCreative) { invCount[hotIdx]--; if (invCount[hotIdx] <= 0) { invCount[hotIdx] = 0; invItem[hotIdx] = 0; } }
                    return;
                }

                // Око Края (177): вставляется в пустую рамку портала Энда (67) -> (68),
                // иначе бросается и летит к ближайшему блоку рамки портала
                if (item == 177) {
                    if (hitX != -1 && getBlock(hitX, hitY, hitZ) == 67) {
                        portalUpdating = true;
                        setBlock(hitX, hitY, hitZ, (byte) 68);
                        portalUpdating = false;
                        SoundManager.play(SoundManager.SND_PLACE);
                        if (!isCreative) {
                            invCount[hotIdx]--;
                            if (invCount[hotIdx] <= 0) { invCount[hotIdx] = 0; invItem[hotIdx] = 0; }
                        }
                        if (!tryLightEndPortal(hitX, hitY, hitZ)) {
                            MenuUI.showMsg(MenuUI.MSG_END_EYE_INSERTED);
                        }
                    } else {
                        throwEnderEye(hotIdx);
                    }
                    return;
                }

                if (item >= 1 && item <= Renderer3D.MAX_BLOCK_ID && placeX != -1) {
                    boolean needCollisionCheck = !isPassableBlock((byte) item);
                    if (needCollisionCheck && blockOverlapsPlayer(placeX, placeY, placeZ)) return;
                    byte blk = (byte) item;
                    if (item == 8) {
                        int dir = getFacingDir();
                        if (dir == 0) blk = 70;
                        else if (dir == 1) blk = 20;
                        else if (dir == 2) blk = 71;
                        else blk = 72;
                    } else if (item == 19) {
                        int dir = getFacingDir();
                        if (dir == 3) blk = 73;
                        else blk = (byte) (37 + dir);
                    }
                    int placeRot = -1;
                    if (blk == 49) {
                        placeRot = getFacingDir();
                    } else if (blk == 50) {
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
                    if (!isCreative) {
                        invCount[hotIdx]--;
                        if (invCount[hotIdx] <= 0) { invCount[hotIdx] = 0; invItem[hotIdx] = 0; }
                    }
                }
                return;
            }
            if (keyCode == KEY_NUM4) { k4 = true; return; }
            if (keyCode == KEY_NUM5) { k5 = true; return; }
            if (keyCode == KEY_NUM6) { k6 = true; return; }
            if (keyCode == KEY_NUM7) { selectedSlot = (selectedSlot + 4) % 5; SoundManager.play(SoundManager.SND_CLICK); return; }
            if (keyCode == KEY_NUM8) {
                if (isCreative && !k8) {
                    long now = System.currentTimeMillis();
                    if (now - lastJumpPressTime < 350) { isFlying = !isFlying; crouching = false; lastJumpPressTime = 0; }
                    else lastJumpPressTime = now;
                }
                k8 = true; return;
            }
            if (keyCode == KEY_NUM9) { selectedSlot = (selectedSlot + 1) % 5; SoundManager.play(SoundManager.SND_CLICK); return; }
            if (keyCode == KEY_NUM0) {
                k0 = true;
                if (!isFlying) { crouching = !crouching; if (!crouching && collides(px, py, pz)) crouching = true; }
                return;
            }
            if (keyCode == KEY_STAR) {
                invTab = 0; invCursor = 25 + selectedSlot; menuSlot = 5 + selectedSlot;
                heldSlot = -1; invOkHeld = false; dropHoldTicks = 0;
                SoundManager.play(SoundManager.SND_CLICK);
                state = ST_INV; return;
            }
            if (keyCode == KEY_POUND) { savePlayerState(); pauseIdx = 0; SoundManager.play(SoundManager.SND_CLICK); state = ST_PAUSE; return; }

            int action = 0;
            try { action = getGameAction(keyCode); } catch (Exception e) {}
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

        int action = 0;
        try { action = getGameAction(keyCode); } catch (Exception e) {}

        if (state == ST_CHEST) {
            if (keyCode == KEY_POUND || keyCode == KEY_STAR) { SoundManager.play(SoundManager.SND_CLICK); state = ST_GAME; return; }
            if (keyCode == KEY_NUM7) { menuSlot = (menuSlot + 9) % 10; SoundManager.play(SoundManager.SND_CLICK); return; }
            if (keyCode == KEY_NUM9) { menuSlot = (menuSlot + 1) % 10; SoundManager.play(SoundManager.SND_CLICK); return; }
            if (action == LEFT) { chestCursor = (chestCursor + 34) % 35; SoundManager.play(SoundManager.SND_CLICK); }
            else if (action == RIGHT) { chestCursor = (chestCursor + 1) % 35; SoundManager.play(SoundManager.SND_CLICK); }
            else if (action == UP) { chestCursor = (chestCursor + 28) % 35; SoundManager.play(SoundManager.SND_CLICK); }
            else if (action == DOWN) { chestCursor = (chestCursor + 7) % 35; SoundManager.play(SoundManager.SND_CLICK); }
            else if (action == FIRE || keyCode == KEY_NUM5) {
                int hotIdx = 20 + menuSlot;
                int ti = chestItem[chestCursor], tc = chestCount[chestCursor];
                chestItem[chestCursor] = invItem[hotIdx]; chestCount[chestCursor] = invCount[hotIdx];
                invItem[hotIdx] = ti; invCount[hotIdx] = tc;
                SoundManager.play(SoundManager.SND_CLICK);
            }
            return;
        }

        if (state == ST_WORKBENCH) {
            if (keyCode == KEY_POUND || keyCode == KEY_STAR) {
                returnGridItems(wbItem, wbCount);
                wbOutItem = 0; wbOutCount = 0; SoundManager.play(SoundManager.SND_CLICK); state = ST_GAME; return;
            }
            if (keyCode == KEY_NUM7) { menuSlot = (menuSlot + 9) % 10; SoundManager.play(SoundManager.SND_CLICK); return; }
            if (keyCode == KEY_NUM9) { menuSlot = (menuSlot + 1) % 10; SoundManager.play(SoundManager.SND_CLICK); return; }
            if (action == LEFT) { wbCursor = (wbCursor + 9) % 10; SoundManager.play(SoundManager.SND_CLICK); }
            else if (action == RIGHT) { wbCursor = (wbCursor + 1) % 10; SoundManager.play(SoundManager.SND_CLICK); }
            else if (action == UP) { wbCursor = (wbCursor < 9) ? ((wbCursor + 6) % 9) : 0; SoundManager.play(SoundManager.SND_CLICK); }
            else if (action == DOWN) { wbCursor = (wbCursor < 9) ? ((wbCursor + 3) % 9) : 0; SoundManager.play(SoundManager.SND_CLICK); }
            else if (action == FIRE || keyCode == KEY_NUM5) {
                if (wbCursor < 9) {
                    int hotIdx = 20 + menuSlot;
                    if (wbItem[wbCursor] > 0 && wbCount[wbCursor] > 0) {
                        addItemToInventory(wbItem[wbCursor]); wbCount[wbCursor]--;
                        if (wbCount[wbCursor] <= 0) wbItem[wbCursor] = 0;
                    } else if (invItem[hotIdx] > 0 && invCount[hotIdx] > 0) {
                        wbItem[wbCursor] = invItem[hotIdx]; wbCount[wbCursor] = 1;
                        invCount[hotIdx]--; if (invCount[hotIdx] <= 0) invItem[hotIdx] = 0;
                    }
                    SoundManager.play(SoundManager.SND_CLICK);
                    checkCraftingGrid(wbItem, wbCount, 3, true);
                } else if (wbCursor == 9 && wbOutItem > 0 && wbOutCount > 0) {
                    for (int i = 0; i < wbOutCount; i++) addItemToInventory(wbOutItem);
                    for (int i = 0; i < 9; i++) {
                        if (wbCount[i] > 0) { wbCount[i]--; if (wbCount[i] <= 0) wbItem[i] = 0; }
                    }
                    SoundManager.play(SoundManager.SND_CRAFT);
                    checkCraftingGrid(wbItem, wbCount, 3, true);
                }
            }
            return;
        }

        if (state == ST_FURNACE) {
            if (keyCode == KEY_POUND || keyCode == KEY_STAR) { SoundManager.play(SoundManager.SND_CLICK); state = ST_GAME; return; }
            if (keyCode == KEY_NUM7) { menuSlot = (menuSlot + 9) % 10; SoundManager.play(SoundManager.SND_CLICK); return; }
            if (keyCode == KEY_NUM9) { menuSlot = (menuSlot + 1) % 10; SoundManager.play(SoundManager.SND_CLICK); return; }
            if (action == UP || action == DOWN) { furnCursor = (furnCursor == 0) ? 1 : 0; SoundManager.play(SoundManager.SND_CLICK); }
            else if (action == RIGHT) { furnCursor = 2; SoundManager.play(SoundManager.SND_CLICK); }
            else if (action == LEFT && furnCursor == 2) { furnCursor = 0; SoundManager.play(SoundManager.SND_CLICK); }
            else if (action == FIRE || keyCode == KEY_NUM5) {
                int hotIdx = 20 + menuSlot;
                if (furnCursor == 0) {
                    if (furnInItem > 0 && furnInCount > 0) {
                        addItemToInventory(furnInItem); furnInCount--; if (furnInCount <= 0) furnInItem = 0;
                    } else if (invItem[hotIdx] > 0 && invCount[hotIdx] > 0) {
                        furnInItem = invItem[hotIdx]; furnInCount = 1;
                        invCount[hotIdx]--; if (invCount[hotIdx] <= 0) invItem[hotIdx] = 0;
                    }
                    SoundManager.play(SoundManager.SND_CLICK);
                } else if (furnCursor == 1) {
                    if (furnFuelItem > 0 && furnFuelCount > 0) {
                        addItemToInventory(furnFuelItem); furnFuelCount--; if (furnFuelCount <= 0) furnFuelItem = 0;
                    } else if (invItem[hotIdx] > 0 && invCount[hotIdx] > 0) {
                        furnFuelItem = invItem[hotIdx]; furnFuelCount = 1;
                        invCount[hotIdx]--; if (invCount[hotIdx] <= 0) invItem[hotIdx] = 0;
                    }
                    SoundManager.play(SoundManager.SND_CLICK);
                } else if (furnCursor == 2 && furnOutItem > 0 && furnOutCount > 0) {
                    addItemToInventory(furnOutItem); furnOutCount--; if (furnOutCount <= 0) furnOutItem = 0;
                    SoundManager.play(SoundManager.SND_CRAFT);
                }
            }
            return;
        }

        if (state == ST_INV) {
            int maxTabs = isCreative ? 5 : 3;
            if (keyCode == KEY_STAR || keyCode == KEY_POUND) {
                returnGridItems(craftItem, craftCount);
                craftOutItem = 0; craftOutCount = 0; heldSlot = -1;
                invOkHeld = false; dropHoldTicks = 0; SoundManager.play(SoundManager.SND_CLICK); state = ST_GAME; return;
            }
            if (keyCode == KEY_NUM1) { invTab = (invTab + maxTabs - 1) % maxTabs; invCursor = 0; heldSlot = -1; invOkHeld = false; dropHoldTicks = 0; SoundManager.play(SoundManager.SND_CLICK); return; }
            if (keyCode == KEY_NUM3) { invTab = (invTab + 1) % maxTabs; invCursor = 0; heldSlot = -1; invOkHeld = false; dropHoldTicks = 0; SoundManager.play(SoundManager.SND_CLICK); return; }
            if (keyCode == KEY_NUM7) { menuSlot = (menuSlot + 9) % 10; SoundManager.play(SoundManager.SND_CLICK); return; }
            if (keyCode == KEY_NUM9) { menuSlot = (menuSlot + 1) % 10; SoundManager.play(SoundManager.SND_CLICK); return; }
            handleInventoryAction(action, keyCode);
            return;
        }

        if (state == ST_CHAT) {
            if (keyCode == KEY_POUND) { SoundManager.play(SoundManager.SND_CLICK); state = ST_GAME; return; }
            if (isRightSoft) { chat.insertChatSuggestion(); SoundManager.play(SoundManager.SND_CLICK); return; }
            Vector sugs = chat.getChatSuggestions();
            if (action == UP && sugs.size() > 0) { chat.chatSugIdx = (chat.chatSugIdx + sugs.size() - 1) % sugs.size(); SoundManager.play(SoundManager.SND_CLICK); }
            else if (action == DOWN && sugs.size() > 0) { chat.chatSugIdx = (chat.chatSugIdx + 1) % sugs.size(); SoundManager.play(SoundManager.SND_CLICK); }
            else if (keyCode == KEY_NUM5) { SoundManager.play(SoundManager.SND_CLICK); chat.submitChat(this); renderer.forceLightUpdate(); state = ST_GAME; }
            else if (action == FIRE) { SoundManager.play(SoundManager.SND_CLICK); midlet.openInput(MenuUI.tr("Чат / команда", "Chat / command"), chat.chatDraft, 80, false, INP_CHAT); }
            return;
        }
        if (state == ST_PAUSE) {
            if (action == UP) { pauseIdx = (pauseIdx + 2) % 3; SoundManager.play(SoundManager.SND_CLICK); }
            else if (action == DOWN) { pauseIdx = (pauseIdx + 1) % 3; SoundManager.play(SoundManager.SND_CLICK); }
            else if (action == FIRE || keyCode == KEY_NUM5) {
                SoundManager.play(SoundManager.SND_CLICK);
                if (pauseIdx == 0) state = ST_GAME;
                else if (pauseIdx == 1) { settingsFromPause = true; settingsIdx = 0; state = ST_SETTINGS; }
                else {
                    saveWorldState();
                    inWorldSession = false;
                    MenuUI.clearMsg();
                    state = ST_MENU;
                }
            }
        } else if (state == ST_MENU) {
            if (action == UP) { menuIdx = (menuIdx + 2) % 3; SoundManager.play(SoundManager.SND_CLICK); }
            else if (action == DOWN) { menuIdx = (menuIdx + 1) % 3; SoundManager.play(SoundManager.SND_CLICK); }
            else if (action == FIRE || keyCode == KEY_NUM5) {
                SoundManager.play(SoundManager.SND_CLICK);
                if (menuIdx == 0) { worlds = WorldGen.listWorlds(); worldIdx = 0; state = ST_WORLDS; }
                else if (menuIdx == 1) { settingsFromPause = false; settingsIdx = 0; state = ST_SETTINGS; }
                else midlet.destroyApp(true);
            }
        } else if (state == ST_SETTINGS) {
            int sndOff = SoundManager.ENABLE_SOUND ? 1 : 0;
            int maxOpt = ((settingsFromPause && cheatsEnabled) ? 9 : 8) + sndOff;
            if (keyCode == KEY_POUND) { SoundManager.play(SoundManager.SND_CLICK); state = settingsFromPause ? ST_PAUSE : ST_MENU; return; }
            if (action == UP) { settingsIdx = (settingsIdx + maxOpt - 1) % maxOpt; SoundManager.play(SoundManager.SND_CLICK); }
            else if (action == DOWN) { settingsIdx = (settingsIdx + 1) % maxOpt; SoundManager.play(SoundManager.SND_CLICK); }
            else if (action == FIRE || keyCode == KEY_NUM5) {
                int opt = settingsIdx;
                if (SoundManager.ENABLE_SOUND && opt == 0) {
                    SoundManager.enabled = !SoundManager.enabled;
                    soundOn = SoundManager.enabled;
                    if (SoundManager.enabled) SoundManager.play(SoundManager.SND_CLICK);
                    else SoundManager.stop();
                    return;
                }
                opt -= sndOff;
                SoundManager.play(SoundManager.SND_CLICK);
                if (opt == 0) showFps = !showFps;
                else if (opt == 1) resScale = resScale == 100 ? 50 : (resScale == 50 ? 25 : (resScale == 25 ? 15 : (resScale == 15 ? 10 : 100)));
                else if (opt == 2) midlet.openInput(MenuUI.tr("Размер HUD (50-300)", "HUD Size (50-300)"), String.valueOf(hudSize), 3, true, INP_HUD_SIZE);
                else if (opt == 3) midlet.openInput(MenuUI.tr("Текстуры (2-256)", "Textures (2-256)"), String.valueOf(renderDist), 3, true, INP_RENDER);
                else if (opt == 4) midlet.openInput(MenuUI.tr("ЛОДы (2-256)", "LODs (2-256)"), String.valueOf(lodDist), 3, true, INP_LOD);
                else if (opt == 5) camTapMode = !camTapMode;
                else if (opt == 6) cheatsEnabled = !cheatsEnabled;
                else if (opt == 7 && settingsFromPause && cheatsEnabled) { cheatsIdx = 0; state = ST_CHEATS; }
                else state = settingsFromPause ? ST_PAUSE : ST_MENU;
            }
        } else if (state == ST_CHEATS) {
            if (keyCode == KEY_POUND) { SoundManager.play(SoundManager.SND_CLICK); state = ST_SETTINGS; return; }
            if (action == UP) { cheatsIdx = (cheatsIdx + 3) % 4; SoundManager.play(SoundManager.SND_CLICK); }
            else if (action == DOWN) { cheatsIdx = (cheatsIdx + 1) % 4; SoundManager.play(SoundManager.SND_CLICK); }
            else if (action == FIRE || keyCode == KEY_NUM5) {
                SoundManager.play(SoundManager.SND_CLICK);
                if (cheatsIdx == 0) midlet.openInput(MenuUI.tr("Время (0-24000)", "Time (0-24000)"), String.valueOf(worldTime), 5, true, INP_TIME);
                else if (cheatsIdx == 1) { isCreative = !isCreative; if (!isCreative) isFlying = false; }
                else if (cheatsIdx == 2) { gameruleIdx = 0; state = ST_GAMERULES; }
                else state = ST_SETTINGS;
            }
        } else if (state == ST_GAMERULES) {
            if (keyCode == KEY_POUND) { SoundManager.play(SoundManager.SND_CLICK); state = ST_CHEATS; return; }
            if (action == UP) { gameruleIdx = (gameruleIdx + 2) % 3; SoundManager.play(SoundManager.SND_CLICK); }
            else if (action == DOWN) { gameruleIdx = (gameruleIdx + 1) % 3; SoundManager.play(SoundManager.SND_CLICK); }
            else if (action == FIRE || keyCode == KEY_NUM5) {
                SoundManager.play(SoundManager.SND_CLICK);
                if (gameruleIdx == 0) midlet.openInput(MenuUI.tr("Сущности (2-256)", "Entities (2-256)"), String.valueOf(maxEntities), 3, true, INP_ENTITYCOUNT);
                else if (gameruleIdx == 1) {
                    keepInventory = !keepInventory;
                    savePlayerState();
                } else state = ST_CHEATS;
            }
        } else if (state == ST_WORLDS) {
            int max = worlds.size() + 1;
            if (keyCode == KEY_POUND) { SoundManager.play(SoundManager.SND_CLICK); state = ST_MENU; return; }
            if (keyCode == KEY_STAR && worldIdx > 0) { SoundManager.play(SoundManager.SND_CLICK); state = ST_DEL_WORLD; return; }
            if (action == UP) { worldIdx = (worldIdx + max - 1) % max; SoundManager.play(SoundManager.SND_CLICK); }
            else if (action == DOWN) { worldIdx = (worldIdx + 1) % max; SoundManager.play(SoundManager.SND_CLICK); }
            else if (action == FIRE || keyCode == KEY_NUM5) {
                SoundManager.play(SoundManager.SND_CLICK);
                if (worldIdx == 0) { newWorldName = "World" + (worlds.size() + 1); createIdx = 0; state = ST_CREATE; }
                else {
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
                        if (fc != null) {
                            netherChestX = fc[0]; netherChestY = fc[1]; netherChestZ = fc[2];
                        }
                    }
                    endBlocks = WorldGen.loadEnd(currentWorldName);
                    if (endBlocks != null && endBlocks.length == WorldGen.endLastLoadedSize * WorldGen.H * WorldGen.endLastLoadedSize) {
                        endSize = WorldGen.endLastLoadedSize;
                        endNeedsCrystalScan = true;
                    } else {
                        endBlocks = null;
                        endSize = WorldGen.getEndSize(overworldSize);
                        endNeedsCrystalScan = false;
                    }
                    WorldGen.setSize(overworldSize);
                    blocks = overworldBlocks;
                    rebuildRoofHeight();
                    renderer.markVisDirty();
                    renderer.forceLightUpdate();
                    WorldGen.initWater(WorldGen.W * WorldGen.H * WorldGen.D);
                    int[][] loadedRots = new int[3][];
                    WorldGen.loadBlockRotations(currentWorldName, loadedRots);
                    overworldRot = loadedRots[0];
                    netherRot = loadedRots[1];
                    endRot = loadedRots[2];
                    WorldGen.applyRotations(blocks, overworldRot);
                    scanSpawners();
                    int[] savedPlayer = WorldGen.loadPlayerData(currentWorldName, invItem, invCount, armorItem);
                    if (savedPlayer != null) {
                        selectedSlot = savedPlayer[0];
                        if (selectedSlot < 0 || selectedSlot > 4) selectedSlot = 0;
                        menuSlot = 5 + selectedSlot;
                        keepInventory = (savedPlayer[1] != 0);
                        if (savedPlayer[2] >= 2 && savedPlayer[2] <= 256) maxEntities = savedPlayer[2];
                        hp = 20; hunger = 20; isFlying = false; burnTicks = 0;
                        heldSlot = -1;
                        invOkHeld = false;
                        dropHoldTicks = 0;
                    } else {
                        keepInventory = false;
                        initInventoryForMode();
                    }
                    inWorldSession = true;
                    spawnInitialMobs();
                    int cx = WorldGen.W / 2, cz = WorldGen.D / 2;
                    px = cx + 0.5f; pz = cz + 0.5f; py = findSafeSpawnY(cx, cz); crouching = false;
                    if (SoundManager.ENABLE_SOUND) wasInLiquid = false;
                    MenuUI.clearMsg();
                    if (loadFailed) MenuUI.showMsg(MenuUI.tr("Ошибка загрузки мира!", "Failed to load world!"));
                    state = ST_GAME;
                }
            }
        } else if (state == ST_DEL_WORLD) {
            if (keyCode == KEY_POUND) { SoundManager.play(SoundManager.SND_CLICK); state = ST_WORLDS; return; }
            if (action == FIRE || keyCode == KEY_NUM5) {
                SoundManager.play(SoundManager.SND_CLICK);
                String delName = (String) worlds.elementAt(worldIdx - 1);
                WorldGen.deleteWorld(delName);
                WorldGen.deletePlayerData(delName);
                WorldGen.deleteNether(delName);
                WorldGen.deleteEnd(delName);
                worlds = WorldGen.listWorlds();
                worldIdx = 0;
                state = ST_WORLDS;
            }
        } else if (state == ST_CREATE) {        
            if (keyCode == KEY_POUND) { SoundManager.play(SoundManager.SND_CLICK); state = ST_WORLDS; return; }
            if (action == UP) { createIdx = (createIdx + 5) % 6; SoundManager.play(SoundManager.SND_CLICK); }
            else if (action == DOWN) { createIdx = (createIdx + 1) % 6; SoundManager.play(SoundManager.SND_CLICK); }
            else if (action == FIRE || keyCode == KEY_NUM5) {
                SoundManager.play(SoundManager.SND_CLICK);
                if (createIdx == 0) midlet.openInput(MenuUI.tr("Название мира", "World Name"), newWorldName, 20, false, INP_WNAME);
                else if (createIdx == 1) midlet.openInput(MenuUI.tr("Размер мира (8-256)", "World Size (8-256)"), String.valueOf(newWorldSize), 3, true, INP_WSIZE);
                else if (createIdx == 2) templateType = (templateType + 1) % 3;
                else if (createIdx == 3) isCreative = !isCreative;
                else if (createIdx == 4 && templateType == 2) midlet.openInput(MenuUI.tr("Слои", "Layers"), customPattern, 120, false, INP_PATTERN);
                else if (createIdx == 5) {
                    currentWorldName = newWorldName;
                    resetDimensionState();
                    overworldBlocks = WorldGen.generate(newWorldSize, templateType, customPattern);
                    overworldSize = WorldGen.W;
                    netherBlocks = null;
                    endBlocks = null;
                    endSize = WorldGen.getEndSize(overworldSize);
                    endNeedsCrystalScan = false;
                    blocks = overworldBlocks;
                    rebuildRoofHeight();
                    renderer.markVisDirty();
                    renderer.forceLightUpdate();
                    WorldGen.initWater(WorldGen.W * WorldGen.H * WorldGen.D);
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
                    int cx = WorldGen.W / 2, cz = WorldGen.D / 2;
                    px = cx + 0.5f; pz = cz + 0.5f; py = findSafeSpawnY(cx, cz); crouching = false;
                    if (SoundManager.ENABLE_SOUND) wasInLiquid = false;
                    MenuUI.clearMsg();
                    if (!savedOk) MenuUI.showMsg(lastSaveError);
                    state = ST_GAME;
                }
            }
        } else if (state == ST_DEAD) {
             if (action == FIRE || keyCode == KEY_NUM5) {
                 SoundManager.play(SoundManager.SND_CLICK);
                 hp = 20; hunger = 20; burnTicks = 0; portalTicks = 0; activePortalType = 0; portalCooldown = false;
                 if (SoundManager.ENABLE_SOUND) wasInLiquid = false;
                 if ((inNether || inEnd) && overworldBlocks != null) {
                     if (inNether) { netherBlocks = blocks; netherRot = WorldGen.extractRotations(blocks); }
                     if (inEnd) { endBlocks = blocks; endRot = WorldGen.extractRotations(blocks); }
                     inNether = false;
                     inEnd = false;
                     WorldGen.setSize(overworldSize);
                     blocks = overworldBlocks;
                     selectDimensionRefs(0);
                     WorldGen.initWater(WorldGen.W * WorldGen.H * WorldGen.D);
                     WorldGen.applyRotations(blocks, overworldRot);
                     rebuildRoofHeight();
                     renderer.markVisDirty();
                     renderer.forceLightUpdate();
                 }
                 int cx = WorldGen.W / 2, cz = WorldGen.D / 2;
                 px = cx + 0.5f; pz = cz + 0.5f; py = findSafeSpawnY(cx, cz);
                 savePlayerState();
                 state = ST_GAME;
             }
        return;
        }
    }     
    
    private int[] findNearestEndPortalFrame(float sx, float sy, float sz) {
        int W = WorldGen.W, H = WorldGen.H, D = WorldGen.D;
        int strideY = W * D;
        int total = H * strideY;
        int bestX = -1, bestY = -1, bestZ = -1;
        float bestDistSq = 1.0e30f;
        for (int i = 0; i < total; i++) {
            byte b = blocks[i];
            if (b != 67 && b != 68) continue;
            int y = i / strideY;
            int rem = i - y * strideY;
            int z = rem / W;
            int x = rem - z * W;
            float dx = (x + 0.5f) - sx;
            float dy = (y + 0.5f) - sy;
            float dz = (z + 0.5f) - sz;
            float dSq = dx * dx + dy * dy + dz * dz;
            if (dSq < bestDistSq) {
                bestDistSq = dSq;
                bestX = x;
                bestY = y;
                bestZ = z;
            }
        }
        if (bestX == -1) return null;
        return new int[]{bestX, bestY, bestZ};
    }

    private void throwEnderEye(int hotIdx) {
        float sinY = (float) Math.sin(yaw), cosY = (float) Math.cos(yaw);
        float sx = px + sinY * 0.45f;
        float sy = py + getEyeHeight() - 0.12f;
        float sz = pz + cosY * 0.45f;

        int[] target = findNearestEndPortalFrame(sx, sy, sz);
        if (target == null) {
            MenuUI.showMsg(MenuUI.MSG_END_FRAME_NOT_FOUND);
            return;
        }

        float tx = target[0] + 0.5f;
        float ty = target[1] + 0.5f;
        float tz = target[2] + 0.5f;
        float dx = tx - sx, dy = ty - sy, dz = tz - sz;
        float dist = (float) Math.sqrt(dx * dx + dy * dy + dz * dz);
        float speed = 0.28f;
        float vx = 0f, vy = 0f, vz = 0f;
        if (dist > 0.001f) {
            vx = (dx / dist) * speed;
            vy = (dy / dist) * speed;
            vz = (dz / dist) * speed;
        }

        Mob eye = Mob.createDrop(177, sx, sy, sz, vx, vy, vz);
        eye.isFlyingEye = true;
        eye.targetX = tx;
        eye.targetY = ty;
        eye.targetZ = tz;
        drops.addElement(eye);

        if (!isCreative) {
            invCount[hotIdx]--;
            if (invCount[hotIdx] <= 0) {
                invCount[hotIdx] = 0;
                invItem[hotIdx] = 0;
            }
        }
    }

    private void updateDrops() {
        int loadedDrops = 0;
        int dropsSize = drops.size();
        for (int i = 0; i < dropsSize; i++) {
            Mob d = (Mob) drops.elementAt(i);
            if (!d.isFlyingEye && !d.isDeathDrop && isInLoadedZone(d.x, d.z)) loadedDrops++;
        }
        int idx = 0;
        while (loadedDrops > maxEntities && idx < drops.size()) {
            Mob d = (Mob) drops.elementAt(idx);
            if (!d.isFlyingEye && !d.isDeathDrop && isInLoadedZone(d.x, d.z)) {
                drops.removeElementAt(idx);
                loadedDrops--;
            } else {
                idx++;
            }
        }
        for (int i = drops.size() - 1; i >= 0; i--) {
            Mob d = (Mob) drops.elementAt(i);
            if (d.isFlyingEye) {
                d.ageTicks++;
                d.x += d.vx;
                d.y += d.vy;
                d.z += d.vz;
                float rdx = d.targetX - d.x;
                float rdy = d.targetY - d.y;
                float rdz = d.targetZ - d.z;
                float rSq = rdx * rdx + rdy * rdy + rdz * rdz;
                if (rSq <= 0.45f || d.ageTicks >= 50) {
                    if (rSq <= 0.45f) {
                        d.x = d.targetX;
                        d.y = d.targetY + 0.55f;
                        d.z = d.targetZ;
                    }
                    d.isFlyingEye = false;
                    d.vx = 0f;
                    d.vy = 0.1f;
                    d.vz = 0f;
                    d.ageTicks = 0;
                }
                continue;
            }
            d.ageTicks++;
            d.vy -= 0.04f;
            float nx = d.x + d.vx, ny = d.y + d.vy, nz = d.z + d.vz;
            int ix = (int) Math.floor(d.x), iy = (int) Math.floor(d.y), iz = (int) Math.floor(d.z);
            byte inBlk = getBlock(ix, iy, iz);
            // Предметы сгорают и пропадают при попадании в лаву (32) или огонь (44)
            if (inBlk == 32 || inBlk == 44) {
                drops.removeElementAt(i);
                continue;
            }
            byte bx = getBlock((int) Math.floor(nx), iy, iz);
            byte bz = getBlock(ix, iy, (int) Math.floor(nz));
            byte by = getBlock(ix, (int) Math.floor(ny), iz);
            if (isPassableBlock(bx)) d.x = nx;
            if (isPassableBlock(bz)) d.z = nz;
            if (isPassableBlock(by)) d.y = ny;
            else { d.vy = 0; d.vx *= 0.6f; d.vz *= 0.6f; }
            if (d.ageTicks > 10) {
                float ddx = d.x - px, ddy = d.y - (py + 0.8f), ddz = d.z - pz;
                if (ddx * ddx + ddy * ddy + ddz * ddz < 1.5f) {
                    int remaining = 0;
                    for (int c = 0; c < d.count; c++) {
                        if (!addItemToInventory(d.itemId)) remaining++;
                    }
                    if (remaining < d.count) {
                        SoundManager.play(SoundManager.SND_PICKUP);
                    }
                    if (remaining <= 0) {
                        drops.removeElementAt(i);
                    } else {
                        d.count = remaining;
                    }
                }
            }
        }
    }

    private void handleInventoryAction(int action, int keyCode) {
        int effTab = isCreative ? invTab : (invTab == 0 ? 0 : (invTab == 1 ? 3 : 4));

        if (effTab == 0) {
            int maxSlots = isCreative ? 31 : 30;
            if (action == LEFT) { invCursor = (invCursor + maxSlots - 1) % maxSlots; invOkHeld = false; dropHoldTicks = 0; SoundManager.play(SoundManager.SND_CLICK); }
            else if (action == RIGHT) { invCursor = (invCursor + 1) % maxSlots; invOkHeld = false; dropHoldTicks = 0; SoundManager.play(SoundManager.SND_CLICK); }
            else if (action == UP) {
                if (invCursor == 30) invCursor = 24;
                else invCursor = (invCursor + 25) % 30;
                invOkHeld = false; dropHoldTicks = 0;
                SoundManager.play(SoundManager.SND_CLICK);
            } else if (action == DOWN) {
                if (invCursor == 30) invCursor = 4;
                else invCursor = (invCursor + 5) % 30;
                invOkHeld = false; dropHoldTicks = 0;
                SoundManager.play(SoundManager.SND_CLICK);
            } else if (action == FIRE || keyCode == KEY_NUM5) {
                if (invCursor == 30 && isCreative) {
                    if (heldSlot != -1) {
                        invItem[heldSlot] = 0;
                        invCount[heldSlot] = 0;
                        heldSlot = -1;
                        SoundManager.play(SoundManager.SND_CLICK);
                    }
                    return;
                }
                if (!invOkHeld) {
                    invOkHeld = true;
                    dropHoldTicks = 0;
                }
            }
        } else if (effTab == 1 || effTab == 2) {
            int[] src = (effTab == 1) ? MenuUI.CREATIVE_BLOCKS : MenuUI.CREATIVE_ITEMS;
            int max = src.length;
            if (action == LEFT) { invCursor = (invCursor + max - 1) % max; SoundManager.play(SoundManager.SND_CLICK); }
            else if (action == RIGHT) { invCursor = (invCursor + 1) % max; SoundManager.play(SoundManager.SND_CLICK); }
            else if (action == UP) {
                if (invCursor >= 10) invCursor -= 10;
                else {
                    int target = ((max - 1) / 10) * 10 + (invCursor % 10);
                    invCursor = (target < max) ? target : (target - 10);
                }
                SoundManager.play(SoundManager.SND_CLICK);
            } else if (action == DOWN) {
                if (invCursor + 10 < max) invCursor += 10;
                else invCursor = invCursor % 10;
                SoundManager.play(SoundManager.SND_CLICK);
            } else if (action == FIRE || keyCode == KEY_NUM5) {
                int id = src[invCursor];
                int hotIdx = 20 + menuSlot;
                invItem[hotIdx] = id;
                invCount[hotIdx] = (effTab == 1) ? 64 : getMaxStack(id);
                SoundManager.play(SoundManager.SND_CLICK);
            }
        } else if (effTab == 3) {
            if (action == LEFT) { invCursor = (invCursor + 4) % 5; SoundManager.play(SoundManager.SND_CLICK); }
            else if (action == RIGHT) { invCursor = (invCursor + 1) % 5; SoundManager.play(SoundManager.SND_CLICK); }
            else if (action == UP || action == DOWN) { invCursor = (invCursor < 4) ? (invCursor ^ 2) : 0; SoundManager.play(SoundManager.SND_CLICK); }
            else if (action == FIRE || keyCode == KEY_NUM5) {
                if (invCursor < 4) {
                    int hotIdx = 20 + menuSlot;
                    if (craftItem[invCursor] > 0 && craftCount[invCursor] > 0) {
                        addItemToInventory(craftItem[invCursor]); craftCount[invCursor]--;
                        if (craftCount[invCursor] <= 0) craftItem[invCursor] = 0;
                    } else if (invItem[hotIdx] > 0 && invCount[hotIdx] > 0) {
                        craftItem[invCursor] = invItem[hotIdx]; craftCount[invCursor] = 1;
                        invCount[hotIdx]--; if (invCount[hotIdx] <= 0) invItem[hotIdx] = 0;
                    }
                    SoundManager.play(SoundManager.SND_CLICK);
                    checkCraftingGrid(craftItem, craftCount, 2, false);
                } else if (invCursor == 4 && craftOutItem > 0 && craftOutCount > 0) {
                    for (int i = 0; i < craftOutCount; i++) addItemToInventory(craftOutItem);
                    for (int i = 0; i < 4; i++) {
                        if (craftCount[i] > 0) { craftCount[i]--; if (craftCount[i] <= 0) craftItem[i] = 0; }
                    }
                    SoundManager.play(SoundManager.SND_CRAFT);
                    checkCraftingGrid(craftItem, craftCount, 2, false);
                }
            }
        } else if (effTab == 4) {
            if (action == UP) { invCursor = (invCursor + 3) % 4; SoundManager.play(SoundManager.SND_CLICK); }
            else if (action == DOWN) { invCursor = (invCursor + 1) % 4; SoundManager.play(SoundManager.SND_CLICK); }
            else if (action == FIRE || keyCode == KEY_NUM5) {
                int hotIdx = 20 + menuSlot;
                int expectedIron = 146 - invCursor;
                int expectedDiam = (invCursor == 0) ? 156 : (invCursor == 1 ? 108 : (invCursor == 2 ? 107 : 116));
                int expectedGold = (invCursor == 0) ? 166 : (invCursor == 1 ? 160 : (invCursor == 2 ? 170 : 180));
                if (armorItem[invCursor] > 0) {
                    addItemToInventory(armorItem[invCursor]);
                    armorItem[invCursor] = 0;
                    SoundManager.play(SoundManager.SND_CLICK);
                } else if (invItem[hotIdx] == expectedIron || invItem[hotIdx] == expectedDiam || invItem[hotIdx] == expectedGold) {
                    armorItem[invCursor] = invItem[hotIdx];
                    invCount[hotIdx]--; if (invCount[hotIdx] <= 0) invItem[hotIdx] = 0;
                    SoundManager.play(SoundManager.SND_CLICK);
                }
            }
        }
    }

    protected synchronized void keyRepeated(int keyCode) {
        if (state == ST_INV && invTab == 0 && invCursor < 30) {
            int action = 0;
            try { action = getGameAction(keyCode); } catch (Exception e) {}
            if (action == FIRE || keyCode == KEY_NUM5) {
                if (invItem[invCursor] > 0 && invCount[invCursor] > 0) {
                    invOkHeld = true;
                    dropHoldTicks++;
                    if (dropHoldTicks >= DROP_HOLD_MAX) {
                        dropItemFromSlot(invCursor);
                        dropHoldTicks = 0;
                        invOkHeld = false;
                    }
                }
            }
        }
    }

    protected synchronized void keyReleased(int keyCode) {
        int action = 0;
        try { action = getGameAction(keyCode); } catch (Exception e) {}

        if (state == ST_INV && invTab == 0 && (action == FIRE || keyCode == KEY_NUM5)) {
            if (invOkHeld && dropHoldTicks < DROP_HOLD_MAX && invCursor < 30) {
                if (heldSlot == -1) {
                    if (invItem[invCursor] > 0 && invCount[invCursor] > 0) { heldSlot = invCursor; SoundManager.play(SoundManager.SND_CLICK); }
                } else {
                    int ti = invItem[invCursor], tc = invCount[invCursor];
                    invItem[invCursor] = invItem[heldSlot]; invCount[invCursor] = invCount[heldSlot];
                    invItem[heldSlot] = ti; invCount[heldSlot] = tc;
                    heldSlot = -1;
                    SoundManager.play(SoundManager.SND_CLICK);
                }
            }
            invOkHeld = false;
            dropHoldTicks = 0;
        }

        if (keyCode == KEY_NUM1) { k1 = false; breakTicks = 0; return; }
        if (keyCode == KEY_NUM2) { k2 = false; return; }
        if (keyCode == KEY_NUM4) { k4 = false; return; }
        if (keyCode == KEY_NUM5) { k5 = false; return; }
        if (keyCode == KEY_NUM6) { k6 = false; return; }
        if (keyCode == KEY_NUM8) { k8 = false; return; }
        if (keyCode == KEY_NUM0) { k0 = false; return; }

        if (action == UP) kUp = false;
        else if (action == DOWN) kDown = false;
        else if (action == LEFT) kLeft = false;
        else if (action == RIGHT) kRight = false;
    }
}