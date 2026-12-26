import javax.microedition.lcdui.*;
import java.util.Vector;
import java.util.Random;
import java.util.Hashtable;

public class GameCanvas extends Canvas implements Runnable {
    private static final int ST_MENU = 0, ST_SETTINGS = 1, ST_WORLDS = 2;
    private static final int ST_CREATE = 3, ST_GAME = 4, ST_PAUSE = 5;
    private static final int ST_INV = 6, ST_DEL_WORLD = 7, ST_CHEATS = 8, ST_CHAT = 9;
    private static final int ST_WORKBENCH = 10, ST_FURNACE = 11, ST_CHEST = 12, ST_DEAD = 13;

    private static final int INP_RENDER = 1, INP_WNAME = 2, INP_PATTERN = 3;
    private static final int INP_TIME = 4, INP_CHAT = 5, INP_LOD = 6, INP_WSIZE = 7, INP_ENTITYCOUNT = 8, INP_HUD_SIZE = 9;

    private MainMidlet midlet;
    private Renderer3D renderer;
    private ChatSystem chat = new ChatSystem();
    private Random rnd = new Random();
    public volatile boolean running = true;
    private int state = ST_MENU;
    private boolean settingsFromPause = false;
    private WaterSystem waterSys = new WaterSystem();
    private int liquidTickCounter = 0;
 

    public boolean soundOn = false;
    public boolean showFps = true;
    public int resScale = 25;
    public int hudSize = 100;
    public int renderDist = 5;
    public int lodDist = 8;
    public boolean camTapMode = false;
    public boolean cheatsEnabled = false;
    private int settingsIdx = 0, cheatsIdx = 0;

    private int fpsCounter = 0, currentFps = 0;
    private long lastFpsTime = 0;

    private int menuIdx = 0, pauseIdx = 0;
    private Vector worlds = new Vector();
    private int worldIdx = 0;
    private String currentWorldName = "World1";

    private int createIdx = 0, templateType = 0;
    private int newWorldSize = 16;
    public boolean isCreative = true;
    private String newWorldName = "World1";
    private String customPattern = "bedrock:1,stone:10,dirt:3,grass:1";

    private byte[] blocks;
    private byte[] overworldBlocks;
    private byte[] netherBlocks;
    private boolean inNether = false;
    private boolean portalUpdating = false;
    private int portalTicks = 0;
    private boolean portalCooldown = false;
    private int netherChestX = -1, netherChestY = -1, netherChestZ = -1;
    private int[] roofHeight;
    private Vector overworldDrops = new Vector();
    private Vector netherDrops = new Vector();
    private Vector overworldMobs = new Vector();
    private Vector netherMobs = new Vector();
    private Vector overworldArrows = new Vector();
    private Vector netherArrows = new Vector();
    private Vector overworldSpawners = new Vector();
    private Vector netherSpawners = new Vector();
    private Vector drops = overworldDrops;
    private Vector mobs = overworldMobs;
    private Vector arrows = overworldArrows;
    private Vector spawners = overworldSpawners;

    public int maxEntities = 20;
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
        setFullScreenMode(true);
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
            } catch (Exception e) {}
        } else if (target == INP_HUD_SIZE) {
            try {
                int val = Integer.parseInt(tr);
                if (val < 50) val = 50;
                if (val > 300) val = 300;
                hudSize = val;
            } catch (Exception e) {}
        } else if (target == INP_CHAT) {
            chat.draft = text;
            chat.sugIdx = 0;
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
        portalUpdating = false;
        portalTicks = 0;
        portalCooldown = false;
        netherChestX = -1; netherChestY = -1; netherChestZ = -1;
        overworldDrops.removeAllElements();
        netherDrops.removeAllElements();
        overworldMobs.removeAllElements();
        netherMobs.removeAllElements();
        overworldArrows.removeAllElements();
        netherArrows.removeAllElements();
        overworldSpawners.removeAllElements();
        netherSpawners.removeAllElements();
        overworldChests.clear();
        netherChests.clear();
        drops = overworldDrops;
        mobs = overworldMobs;
        arrows = overworldArrows;
        spawners = overworldSpawners;
        chestStorage = overworldChests;
    }

    public void addItemToInventory(int itemId) {
        if (itemId <= 0) return;
        int maxS = getMaxStack(itemId);
        if (maxS > 1) {
            for (int i = 25; i < 30; i++) if (invItem[i] == itemId && invCount[i] < maxS) { invCount[i]++; return; }
            for (int i = 20; i < 25; i++) if (invItem[i] == itemId && invCount[i] < maxS) { invCount[i]++; return; }
            for (int i = 19; i >= 0; i--) if (invItem[i] == itemId && invCount[i] < maxS) { invCount[i]++; return; }
        }
        for (int i = 25; i < 30; i++) if (invItem[i] == 0 || invCount[i] <= 0) { invItem[i] = itemId; invCount[i] = 1; return; }
        for (int i = 20; i < 25; i++) if (invItem[i] == 0 || invCount[i] <= 0) { invItem[i] = itemId; invCount[i] = 1; return; }
        for (int i = 19; i >= 0; i--) if (invItem[i] == 0 || invCount[i] <= 0) { invItem[i] = itemId; invCount[i] = 1; return; }
    }

    private void dropItemFromSlot(int slot) {
        int id = invItem[slot];
        if (id <= 0 || invCount[slot] <= 0) return;
        invCount[slot]--;
        if (invCount[slot] <= 0) { invCount[slot] = 0; invItem[slot] = 0; }
        float sin = (float) Math.sin(yaw), cos = (float) Math.cos(yaw);
        drops.addElement(new DroppedItem(id, px + sin * 0.7f, py + getEyeHeight() - 0.2f, pz + cos * 0.7f, sin * 0.18f, 0.12f, cos * 0.18f));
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
    private void spawnInitialMobs() {
        mobs.removeAllElements();
        int cx = WorldGen.W / 2, cz = WorldGen.D / 2;
        int count = Math.max(6, (WorldGen.W * WorldGen.D) / 80);
        if (count > maxEntities) count = maxEntities;
        for (int i = 0; i < count; i++) {
            int mx, mz;
            if (i == 0) { mx = cx + 3; mz = cz + 3; }
            else if (i == 1) { mx = cx - 3; mz = cz + 3; }
            else {
                mx = 2 + rnd.nextInt(Math.max(1, WorldGen.W - 4));
                mz = 2 + rnd.nextInt(Math.max(1, WorldGen.D - 4));
            }
            float my = findGroundY(mx, mz);
            int type = (i % 2 == 0) ? Mob.TYPE_CHICKEN : Mob.TYPE_PIG;
            mobs.addElement(new Mob(type, mx + 0.5f, my, mz + 0.5f));
        }
    }

    public int summonMobs(int mobType, int count) {
        if (count < 1) count = 1;
        if (count > 64) count = 64;
        float sin = (float) Math.sin(yaw);
        float cos = (float) Math.cos(yaw);
        int baseY = (int) Math.floor(py + 0.1f);
        int spawned = 0;
        for (int i = 0; i < count; i++) {
            if (mobs.size() >= maxEntities) break;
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
            mobs.addElement(new Mob(mobType, fx, my, fz));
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
        if (nonEmpty == 1 && singleItem == 4) { outId = 13; outCnt = 4; }
        else if (nonEmpty == 1 && singleItem == 6) { outId = 15; outCnt = 4; }
        else if (nonEmpty == 1 && singleItem == 17) { outId = 136; outCnt = 9; }
        else if (nonEmpty == 1 && singleItem == 24) { outId = 130; outCnt = 9; }
        else if (nonEmpty == 1 && singleItem == 136) { outId = 141; outCnt = 9; }
        else if (nonEmpty == 1 && singleItem == 187) { outId = 186; outCnt = 9; } // 1 Золотой слиток -> 9 самородков
        else if (nonEmpty == 1 && singleItem == 174) { outId = 175; outCnt = 2; } // 1 Огн. стержень -> 2 огн. порошка
        else if (nonEmpty == 2 && planks == 2) {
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
        } else if (nonEmpty == 4 && singleItem == 14) {
            if (w == 2) { outId = 27; outCnt = 1; } // 4 песка -> Песчаник
        } else if (nonEmpty == 4 && singleItem == 27) {
            if (w == 2) { outId = 28; outCnt = 4; } // 4 песчаника -> Гладкий песчаник
        } else if (nonEmpty == 4 && singleItem == 154) {
            if (w == 2) { outId = 22; outCnt = 1; } // 4 кирпича -> Кирпичи
        } else if (nonEmpty == 4 && singleItem == 140) {
            if (w == 2) { outId = 23; outCnt = 1; } // 4 комка глины -> Глина
        } else if (nonEmpty == 4 && singleItem == 163) {
            if (w == 2) { outId = 60; outCnt = 1; } // 4 незер-кварца -> Кварцевый блок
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
            else if (nonEmpty == 9 && goldNug == 9) { outId = 187; outCnt = 1; } // 9 золотых самородков -> Золотой слиток
            else if (nonEmpty == 9 && goldNug == 8 && g[4] == 138) { outId = 165; outCnt = 1; } // Яблоко + 8 золотых самородков -> Золотое яблоко
            else if (nonEmpty == 8 && cobble == 8 && g[4] == 0) { outId = 8; outCnt = 1; }
            else if (nonEmpty == 8 && planks == 8 && g[4] == 0) { outId = 19; outCnt = 1; }
            else if (nonEmpty == 3 && g[3] == 150 && g[4] == 150 && g[5] == 150) { outId = 149; outCnt = 1; } // 3 пшеницы -> Хлеб
            else if (nonEmpty == 6 && planks == 6 && isPlank(g[0]) && isPlank(g[1]) && isPlank(g[3]) && isPlank(g[4]) && isPlank(g[6]) && isPlank(g[7])) { outId = 49; outCnt = 1; } // Дверь
            else if (nonEmpty == 7 && g[0] == 101 && g[2] == 101 && g[3] == 101 && g[4] == 101 && g[5] == 101 && g[6] == 101 && g[8] == 101) { outId = 50; outCnt = 3; } // Лестница
            else if (nonEmpty == 3 && iron == 3 && g[3] == 136 && g[5] == 136 && g[7] == 136) { outId = 114; outCnt = 1; } // Ведро
            // Броня (железо 136 / алмазы 130 / золото 187)
            else if (nonEmpty == 5 && iron == 5 && g[0] == 136 && g[1] == 136 && g[2] == 136 && g[3] == 136 && g[5] == 136) { outId = 146; outCnt = 1; }
            else if (nonEmpty == 8 && iron == 8 && g[1] == 0) { outId = 145; outCnt = 1; }
            else if (nonEmpty == 7 && iron == 7 && g[4] == 0 && g[7] == 0) { outId = 144; outCnt = 1; }
            else if (nonEmpty == 4 && iron == 4 && g[3] == 136 && g[5] == 136 && g[6] == 136 && g[8] == 136) { outId = 143; outCnt = 1; }
            else if (nonEmpty == 5 && diamond == 5 && g[0] == 130 && g[1] == 130 && g[2] == 130 && g[3] == 130 && g[5] == 130) { outId = 156; outCnt = 1; }
            else if (nonEmpty == 8 && diamond == 8 && g[1] == 0) { outId = 108; outCnt = 1; }
            else if (nonEmpty == 7 && diamond == 7 && g[4] == 0 && g[7] == 0) { outId = 107; outCnt = 1; }
            else if (nonEmpty == 4 && diamond == 4 && g[3] == 130 && g[5] == 130 && g[6] == 130 && g[8] == 130) { outId = 116; outCnt = 1; }
            else if (nonEmpty == 5 && gold == 5 && g[0] == 187 && g[1] == 187 && g[2] == 187 && g[3] == 187 && g[5] == 187) { outId = 166; outCnt = 1; }
            else if (nonEmpty == 8 && gold == 8 && g[1] == 0) { outId = 160; outCnt = 1; }
            else if (nonEmpty == 7 && gold == 7 && g[4] == 0 && g[7] == 0) { outId = 170; outCnt = 1; }
            else if (nonEmpty == 4 && gold == 4 && g[3] == 187 && g[5] == 187 && g[6] == 187 && g[8] == 187) { outId = 180; outCnt = 1; }
            // Инструменты и мечи (дерево / камень / железо / алмаз / золото)
            else if (g[4] == 101 && g[7] == 101 && nonEmpty == 5) {
                if (isPlank(g[0]) && isPlank(g[1]) && isPlank(g[2])) { outId = 111; outCnt = 1; }
                else if (g[0] == 12 && g[1] == 12 && g[2] == 12) { outId = 127; outCnt = 1; }
                else if (g[0] == 136 && g[1] == 136 && g[2] == 136) { outId = 121; outCnt = 1; }
                else if (g[0] == 130 && g[1] == 130 && g[2] == 130) { outId = 123; outCnt = 1; }
                else if (g[0] == 187 && g[1] == 187 && g[2] == 187) { outId = 183; outCnt = 1; }
                else if (isPlank(g[0]) && isPlank(g[1]) && isPlank(g[3])) { outId = 103; outCnt = 1; }
                else if (g[0] == 12 && g[1] == 12 && g[3] == 12) { outId = 119; outCnt = 1; }
                else if (g[0] == 136 && g[1] == 136 && g[3] == 136) { outId = 105; outCnt = 1; }
                else if (g[0] == 130 && g[1] == 130 && g[3] == 130) { outId = 131; outCnt = 1; }
                else if (g[0] == 187 && g[1] == 187 && g[3] == 187) { outId = 185; outCnt = 1; }
            } else if (g[4] == 101 && g[7] == 101 && nonEmpty == 3) {
                if (isPlank(g[1])) { outId = 112; outCnt = 1; }
                else if (g[1] == 12) { outId = 118; outCnt = 1; }
                else if (g[1] == 136) { outId = 129; outCnt = 1; }
                else if (g[1] == 130) { outId = 124; outCnt = 1; }
                else if (g[1] == 187) { outId = 182; outCnt = 1; }
            } else if (g[4] == 101 && g[7] == 101 && nonEmpty == 4) {
                if (isPlank(g[0]) && isPlank(g[1])) { outId = 104; outCnt = 1; }
                else if (g[0] == 12 && g[1] == 12) { outId = 128; outCnt = 1; }
                else if (g[0] == 136 && g[1] == 136) { outId = 113; outCnt = 1; }
                else if (g[0] == 130 && g[1] == 130) { outId = 132; outCnt = 1; }
                else if (g[0] == 187 && g[1] == 187) { outId = 184; outCnt = 1; }
            } else if (g[7] == 101 && nonEmpty == 3) {
                if (isPlank(g[1]) && isPlank(g[4])) { outId = 120; outCnt = 1; }
                else if (g[1] == 12 && g[4] == 12) { outId = 126; outCnt = 1; }
                else if (g[1] == 136 && g[4] == 136) { outId = 137; outCnt = 1; }
                else if (g[1] == 130 && g[4] == 130) { outId = 115; outCnt = 1; }
                else if (g[1] == 187 && g[4] == 187) { outId = 181; outCnt = 1; }
            }
            // Лук (148) — 3 палки дугой + 3 нити (162) справа
            else if (nonEmpty == 6 && g[1] == 101 && g[3] == 101 && g[7] == 101 && g[2] == 162 && g[5] == 162 && g[8] == 162) { outId = 148; outCnt = 1; }
            // Стрелы (147) — кремень сверху, палка по центру, перо снизу -> 4 шт.
            else if (nonEmpty == 3 && g[1] == 153 && g[4] == 101 && g[7] == 109) { outId = 147; outCnt = 4; }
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
            if (isBurning && b >= 20 && b <= 23) setBlock(furnX, furnY, furnZ, (byte) (b + 4));
            else if (!isBurning && b >= 33 && b <= 36) setBlock(furnX, furnY, furnZ, (byte) (b - 4));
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
        if (id == 29) return isCreative ? 2 : 999999; // Бедрок не ломается в выживании
        if (isCreative) return 2;
        if (id == 5 || id == 7 || (id >= 40 && id <= 44) || id == 46 || id == 47) return 1;

        int base = 25;
        if (id == 1 || id == 2 || id == 14 || id == 21 || id == 23 || id == 25 || id == 26) base = 6;
        else if (id == 45) base = 4; // Стекло
        else if (id == 48) base = 5; // Кактус
        else if (id == 4 || id == 6 || id == 13 || id == 15 || id == 16 || id == 19 || (id >= 28 && id <= 39) || id == 49 || id == 50) base = 12;
        else if (id == 30 || id == 51) base = 80; // Обсидиан
        else if (id == 9 || id == 10 || id == 17 || id == 24) base = 36;
        else if (id == 31) base = 8; // Незерак

        int held = invItem[25 + selectedSlot];
        int bonus = 0; // +15% дер, +30% кам, +45% жел, +65% алм
        boolean isWoodBlock = (id == 4 || id == 6 || id == 13 || id == 15 || id == 16 || id == 19 || (id >= 28 && id <= 39) || id == 49 || id == 50);
        boolean isStoneBlock = (id == 3 || id == 8 || id == 9 || id == 10 || id == 11 || id == 12 || id == 17 || (id >= 20 && id <= 27) || id == 24 || id == 27 || id == 28 || id == 30 || id == 31 || (id >= 53 && id <= 63));

        boolean isDirtBlock = (id == 1 || id == 2 || id == 14 || id == 21 || id == 23 || id == 25 || id == 26);

        if (isWoodBlock) {
            if (held == 103) bonus = 15;
            else if (held == 119) bonus = 30;
            else if (held == 105) bonus = 45;
            else if (held == 131) bonus = 65;
            else if (held == 185) bonus = 80; // Золотой топор
        } else if (isStoneBlock) {
            if (held == 111) bonus = 15;
            else if (held == 127) bonus = 30;
            else if (held == 121) bonus = 45;
            else if (held == 123) bonus = 65;
            else if (held == 183) bonus = 80; // Золотая кирка
        } else if (isDirtBlock) {
            if (held == 112) bonus = 15;
            else if (held == 118) bonus = 30;
            else if (held == 129) bonus = 45;
            else if (held == 124) bonus = 65;
            else if (held == 182) bonus = 80; // Золотая лопата
        }
        int ticks = (base * 100) / (100 + bonus);
        return Math.max(1, ticks);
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
            burnTicks = 0;
            k1 = k2 = k4 = k5 = k6 = k8 = k0 = false;
            kUp = kDown = kLeft = kRight = false;
            state = ST_DEAD;
        }
    }


    private void tickGame() {
        liquidTickCounter++;
        if (liquidTickCounter % 4 == 0) {
            waterSys.tick(blocks, (liquidTickCounter % 8 == 0));
            if (waterSys.solidChanged) {
                waterSys.solidChanged = false;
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
        // Рост пшеницы (40 -> 41 -> 42 -> 43) и увлажнение пашни (25 -> 26)
        if (worldTime % 40 == 0) {
            int rx = rnd.nextInt(WorldGen.W);
            int rz = rnd.nextInt(WorldGen.D);
            int ry = 10 + rnd.nextInt(Math.max(1, WorldGen.H - 12));
            byte b = getBlock(rx, ry, rz);
            if (b >= 40 && b <= 42) {
                setBlock(rx, ry, rz, (byte) (b + 1));
            } else if (b == 25) {
                // Если рядом есть вода в пределах 3 блоков — пашня становится влажной (26)
                boolean foundW = false;
                for (int dz = -3; dz <= 3 && !foundW; dz++)
                    for (int dx = -3; dx <= 3 && !foundW; dx++)
                        if (getBlock(rx + dx, ry, rz + dz) == 18) { setBlock(rx, ry, rz, (byte) 26); foundW = true; }
            }
        }

        // Ночной спавн Зомби (13000..23000) только в обычном мире
        if (!inNether && worldTime >= 13000 && worldTime <= 23000 && mobs.size() < Math.min(12, maxEntities) && rnd.nextInt(160) == 0) {
            float ang = rnd.nextFloat() * 6.28f;
            float dist = 7f + rnd.nextFloat() * 6f;
            int zx = (int) (px + (float) Math.sin(ang) * dist);
            int zz = (int) (pz + (float) Math.cos(ang) * dist);
                        if (zx >= 1 && zx < WorldGen.W - 1 && zz >= 1 && zz < WorldGen.D - 1) {
                float zy = findGroundY(zx, zz);
                int mType = (rnd.nextInt(2) == 0) ? Mob.TYPE_ZOMBIE : Mob.TYPE_SKELETON;
                mobs.addElement(new Mob(mType, zx + 0.5f, zy, zz + 0.5f));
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
        if (getBlock((int) Math.floor(px + 0.35f), pby, pbz) == 48 ||
            getBlock((int) Math.floor(px - 0.35f), pby, pbz) == 48 ||
            getBlock(pbx, pby, (int) Math.floor(pz + 0.35f)) == 48 ||
            getBlock(pbx, pby, (int) Math.floor(pz - 0.35f)) == 48) {
            if (++hazardTick >= 15) { hazardTick = 0; damagePlayer(1); }
        }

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
        boolean onLadder = (feetB == 50 || getBlock(pbx, (int) Math.floor(py + 1.0f), pbz) == 50);
        float sin = (float) Math.sin(yaw), cos = (float) Math.cos(yaw);
        float dx = 0, dz = 0;
        float spd = isFlying ? 0.36f : (inWater ? 0.15f : (crouching ? 0.14f : 0.28f));
        if (k2) { dx += sin * spd; dz += cos * spd; }
        if (k5) { dx -= sin * spd; dz -= cos * spd; }
        if (k4) { dx -= cos * spd; dz += sin * spd; }
        if (k6) { dx += cos * spd; dz -= sin * spd; }

        if (!collides(px + dx, py, pz)) {
            if (!crouching || !onGround || inWater || isFlying || hasSupport(px + dx, py, pz)) px += dx;
        }
        if (!collides(px, py, pz + dz)) {
            if (!crouching || !onGround || inWater || isFlying || hasSupport(px, py, pz + dz)) pz += dz;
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
                            drops.addElement(new DroppedItem(151, fx + 0.5f, fy + 1.2f, fz + 0.5f, 0f, 0.15f, 0f));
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
                portalTicks++;
                if (portalTicks >= 100) {
                    switchDimension(touchedPortal[0], touchedPortal[1], touchedPortal[2]);
                    return;
                }
            }
        } else {
            portalCooldown = false;
            if (portalTicks > 0) {
                portalTicks -= 4;
                if (portalTicks < 0) portalTicks = 0;
            }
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
            if (targetBlk == 29 && !isCreative) { breakTicks = 0; return; }
            if (hitX != targetX || hitY != targetY || hitZ != targetZ) {
                targetX = hitX; targetY = hitY; targetZ = hitZ;
                breakTicks = 0;
                breakMaxTicks = getBreakTimeTicks(targetBlk);
            }
            breakTicks++;
            if (breakTicks >= breakMaxTicks) {
                setBlock(hitX, hitY, hitZ, (byte) 0);
                settleSandColumn(hitX, hitY + 1, hitZ);
                if (!isCreative && targetBlk != 0) {
                    int dropId = getItemDropForBlock(targetBlk);
                    if (dropId > 0) {
                        float vx = (rnd.nextFloat() - 0.5f) * 0.12f;
                        float vz = (rnd.nextFloat() - 0.5f) * 0.12f;
                        drops.addElement(new DroppedItem(dropId, hitX + 0.5f, hitY + 0.3f, hitZ + 0.5f, vx, 0.18f, vz));
                    }
                    if (targetBlk == 43) {
                        drops.addElement(new DroppedItem(151, hitX + 0.5f, hitY + 0.3f, hitZ + 0.5f, 0.06f, 0.18f, 0f));
                    }
                    if ((targetBlk == 5 || targetBlk == 7) && rnd.nextInt(6) == 0) {
                        drops.addElement(new DroppedItem(138, hitX + 0.5f, hitY + 0.3f, hitZ + 0.5f, 0f, 0.18f, 0f));
                    }
                }
                breakTicks = 0;
                targetX = -1;
            }
        } else {
            breakTicks = 0;
            targetX = -1;
        }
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
                float hw = m.width * 0.6f;
                if (Math.abs(rx - m.x) <= hw && Math.abs(rz - m.z) <= hw &&
                    ry >= m.y && ry <= m.y + m.height) {
                    m.hp -= getSwordDamage();
                    m.hurtTicks = 5;
                    m.panicTicks = 50;
                    m.vy = 0.25f;
                    m.targetX = m.x + sinY * 6f;
                    m.targetZ = m.z + cosY * 6f;
                    if (m.hp <= 0) {
                        if (m.type == Mob.TYPE_CHICKEN) {
                            drops.addElement(new DroppedItem(133, m.x, m.y + 0.3f, m.z, 0f, 0.2f, 0f));
                            if (rnd.nextInt(2) == 0) drops.addElement(new DroppedItem(109, m.x, m.y + 0.3f, m.z, 0.05f, 0.2f, 0f));
                        } else if (m.type == Mob.TYPE_PIG) {
                            drops.addElement(new DroppedItem(117, m.x, m.y + 0.3f, m.z, 0f, 0.2f, 0f));
                        } else if (m.type == Mob.TYPE_ZOMBIE) {
                            drops.addElement(new DroppedItem(139, m.x, m.y + 0.3f, m.z, 0f, 0.2f, 0f)); // Гнилая плоть
                        } else if (m.type == Mob.TYPE_SKELETON) {
                            drops.addElement(new DroppedItem(155, m.x, m.y + 0.3f, m.z, 0f, 0.2f, 0f));
                            if (rnd.nextInt(2) == 0) drops.addElement(new DroppedItem(147, m.x, m.y + 0.3f, m.z, 0.05f, 0.2f, 0f));
                        } else if (m.type == Mob.TYPE_MAGMA) {
                            drops.addElement(new DroppedItem(178, m.x, m.y + 0.3f, m.z, 0f, 0.2f, 0f)); // Сгусток магмы
                        }
                        mobs.removeElementAt(i);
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

            boolean isBlaze = (m.type == Mob.TYPE_BLAZE);
            boolean isMagma = (m.type == Mob.TYPE_MAGMA);
            boolean blazeRetreating = false;
            boolean blazeClimb = false;
            boolean blazeLockYaw = false;
            boolean magmaAggro = false;

            if (m.isHostile()) {
                if (isDay && (m.type == Mob.TYPE_ZOMBIE || m.type == Mob.TYPE_SKELETON)) {
                    int mxBlk = (int) Math.floor(m.x);
                    int myBlk = (int) Math.floor(m.y + 0.5f);
                    int mzBlk = (int) Math.floor(m.z);
                    if (!hasRoofAbove(mxBlk, myBlk, mzBlk)) {
                        if (burnTick) {
                            m.hp -= 2;
                            m.hurtTicks = 4;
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
                    if (m.type == Mob.TYPE_ZOMBIE) {
                        if (dSq <= 25f) {
                            m.targetX = px;
                            m.targetZ = pz;
                            m.waitTicks = 0;
                            if (dSq < 1.3f && Math.abs(py - m.y) < 1.5f && m.attackCooldown == 0) {
                                damagePlayer(4);
                                m.attackCooldown = 25;
                            }
                        }
                    } else if (isMagma) {
                        if (dSq <= 25f) {
                            magmaAggro = true;
                            m.targetX = px;
                            m.targetZ = pz;
                            m.waitTicks = 0;
                            if (dSq < 1.3f && Math.abs(py - m.y) < 1.5f && m.attackCooldown == 0) {
                                damagePlayer(3);
                                m.attackCooldown = 25;
                            }
                        }
                    } else if (m.type == Mob.TYPE_SKELETON) {
                        if (dSq <= 64f) { // Видит игрока на 8 блоков и подходит на 5
                            float dist = (float) Math.sqrt(Math.max(0.01f, dSq));
                            m.yaw = fastAtan2(toPx, toPz);
                            if (dist < 2.0f) {
                                // Ближе 2 блоков — отходит назад, но смотрит на игрока и стреляет
                                m.targetX = Math.max(1.5f, Math.min(WorldGen.W - 1.5f, m.x - (toPx / dist) * 2.5f));
                                m.targetZ = Math.max(1.5f, Math.min(WorldGen.D - 1.5f, m.z - (toPz / dist) * 2.5f));
                                m.waitTicks = 0;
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
                                arrows.addElement(new Arrow(m.x, m.y + 1.25f, m.z,
                                    (toPx / dist) * spdA, (dy / dist) * spdA + 0.04f, (toPz / dist) * spdA, false));
                                m.attackCooldown = 35;
                            }
                        }
                    } else if (isBlaze) {
                        if (dSq <= 64f) { // Как скелет: видит на 8 блоков и держит дистанцию 2..5 блоков
                            float dist = (float) Math.sqrt(Math.max(0.01f, dSq));
                            m.yaw = fastAtan2(toPx, toPz);
                            blazeLockYaw = true;
                            if (dist < 2.0f) {
                                blazeRetreating = true;
                                float backX = -(toPx / dist);
                                float backZ = -(toPz / dist);
                                m.targetX = Math.max(1.5f, Math.min(WorldGen.W - 1.5f, m.x + backX * 2.5f));
                                m.targetZ = Math.max(1.5f, Math.min(WorldGen.D - 1.5f, m.z + backZ * 2.5f));
                                m.waitTicks = 0;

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
                            } else if (dist > 5.0f) {
                                m.targetX = px;
                                m.targetZ = pz;
                                m.waitTicks = 0;
                            } else {
                                m.waitTicks = 5;
                            }

                            // Стреляет, если дистанция <= 5.2 блока
                            if (dist <= 5.2f && m.attackCooldown == 0) {
                                float dy = (py + 1.1f) - (m.y + 1.25f);
                                float spdA = 0.45f;
                                arrows.addElement(new Arrow(m.x, m.y + 1.25f, m.z,
                                    (toPx / dist) * spdA, (dy / dist) * spdA + 0.04f, (toPz / dist) * spdA, false));
                                m.attackCooldown = 35;
                            }
                        }
                    }
                }
            }

            float pdx = m.x - px, pdz = m.z - pz;
            if (pdx * pdx + pdz * pdz > activeDistSq) continue;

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
            } else if (m.waitTicks > 0 && m.panicTicks <= 0) {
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
                    float spd = (m.panicTicks > 0) ? 0.14f : (m.isHostile() ? 0.09f : 0.06f);
                    float mx = (dx / dist) * spd;
                    float mz = (dz / dist) * spd;
                    if (!blazeLockYaw) m.yaw = fastAtan2(dx, dz);

                    float hw = m.width * 0.45f;
                    byte bx = getBlock((int) Math.floor(m.x + mx + (mx > 0 ? hw : -hw)), (int) Math.floor(m.y + 0.1f), (int) Math.floor(m.z));
                    byte bz = getBlock((int) Math.floor(m.x), (int) Math.floor(m.y + 0.1f), (int) Math.floor(m.z + mz + (mz > 0 ? hw : -hw)));
                    boolean blockedX = !isPassableBlock(bx);
                    boolean blockedZ = !isPassableBlock(bz);
                    if (isBlaze) {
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
                        } else if (m.onGround) {
                            m.vy = 0.36f;
                            m.onGround = false;
                        }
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
            } else {
                m.vy -= 0.05f;
                if (m.vy < -0.6f) m.vy = -0.6f;
            }

            float nextY = m.y + m.vy;
            if (isBlaze && m.vy > 0f) {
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
        return b == 0 || b == 18 || b == 32 || (b >= 40 && b <= 44) || b == 46 || b == 47 || b == 50 || b == 51 || b == 52;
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
        if (b == 5 || b == 7 || b == 44 || b == 45 || b == 51) return 0; // Листва, огонь, стекло, портал без дропа
        if (b == 49 || b == 52) return 49;
        if (b == 46) return (rnd.nextInt(3) == 0) ? 151 : 0; // Высокая трава -> Семена (шанс 33%)
        if (b >= 40 && b <= 42) return 151; // Незрелая пшеница -> Семена
        if (b == 43) return 150; // Зрелая пшеница -> Пшеница (+семена добавлены отдельно)
        if (b == 21) return (rnd.nextInt(4) == 0) ? 153 : 21; // Гравий -> Кремень (25%) или гравий
        if (b == 23) return 140; // Глина -> Комок глины

        // Повернутые печки (20..23 обычные, 33..36 горящие) -> Печка (8)
        if ((b >= 20 && b <= 23) || (b >= 33 && b <= 36)) return 8;
        // Верстак (16) -> Верстак (16)
        if (b == 16) return 16;
        // Сундуки (19 и повернутые 37..39) -> Сундук (19)
        if (b == 19 || (b >= 37 && b <= 39)) return 19;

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
            Arrow a = (Arrow) arrows.elementAt(i);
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
                    float hw = m.width * 0.6f;
                    if (Math.abs(a.x - m.x) <= hw && Math.abs(a.z - m.z) <= hw &&
                        a.y >= m.y && a.y <= m.y + m.height) {
                        m.hp -= 6;
                        m.hurtTicks = 5;
                        m.panicTicks = 50;
                        m.vy = 0.22f;
                        if (m.hp <= 0) {
                            if (m.type == Mob.TYPE_CHICKEN) {
                                drops.addElement(new DroppedItem(133, m.x, m.y + 0.3f, m.z, 0f, 0.2f, 0f));
                                if (rnd.nextInt(2) == 0) drops.addElement(new DroppedItem(109, m.x, m.y + 0.3f, m.z, 0.05f, 0.2f, 0f));
                            } else if (m.type == Mob.TYPE_PIG) {
                                drops.addElement(new DroppedItem(117, m.x, m.y + 0.3f, m.z, 0f, 0.2f, 0f));
                            } else if (m.type == Mob.TYPE_ZOMBIE) {
                                drops.addElement(new DroppedItem(139, m.x, m.y + 0.3f, m.z, 0f, 0.2f, 0f));
                            } else if (m.type == Mob.TYPE_SKELETON) {
                                drops.addElement(new DroppedItem(155, m.x, m.y + 0.3f, m.z, 0f, 0.2f, 0f));
                                if (rnd.nextInt(2) == 0) drops.addElement(new DroppedItem(147, m.x, m.y + 0.3f, m.z, 0.05f, 0.2f, 0f));
                            } else if (m.type == Mob.TYPE_MAGMA) {
                                drops.addElement(new DroppedItem(178, m.x, m.y + 0.3f, m.z, 0f, 0.2f, 0f)); // Сгусток магмы
                            }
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
        waterSys.notifyAround(blocks, x, y, z);
        if (!portalUpdating) {
            if (id == 44) {
                tryLightPortal(x, y, z);
            } else if ((oldId == 30 && id != 30) || (oldId == 51 && id == 0)) {
                extinguishAdjacentPortals(x, y, z);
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
        ScreenMessage.show(ScreenMessage.MSG_PORTAL_LIT);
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

    private int[] findTouchedPortalBlock() {
        int y0 = (int) Math.floor(py + 0.1f);
        int y1 = (int) Math.floor(py + getPlayerHeight() - 0.1f);
        float r = 0.28f;
        int x0 = (int) Math.floor(px - r), x1 = (int) Math.floor(px + r);
        int z0 = (int) Math.floor(pz - r), z1 = (int) Math.floor(pz + r);
        for (int yy = y0; yy <= y1; yy++) {
            for (int zz = z0; zz <= z1; zz++) {
                for (int xx = x0; xx <= x1; xx++) {
                    if (getBlock(xx, yy, zz) == 51) {
                        return new int[]{xx, yy, zz};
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
        return b == 19 || (b >= 37 && b <= 39) || b == 64;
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

    private void switchDimension(int tx, int ty, int tz) {
        int[] frame = findPortalFrame(tx, ty, tz);
        int minX = frame[0], minY = frame[1], minZ = frame[2];
        boolean axisX = (frame[3] == 1);
        int pw = frame[4], ph = frame[5];

        if (!inNether) {
            overworldBlocks = blocks;
            inNether = true;
            boolean freshlyGenerated = false;
            if (netherBlocks == null) {
                netherBlocks = NetherGen.generate(WorldGen.W, minX, minY, minZ, axisX, pw, ph);
                netherChests.clear();
                if (NetherGen.fortressChestX != -1) {
                    netherChestX = NetherGen.fortressChestX;
                    netherChestY = NetherGen.fortressChestY;
                    netherChestZ = NetherGen.fortressChestZ;
                    String cKey = netherChestX + "," + netherChestY + "," + netherChestZ;
                    int[][] cData = new int[2][35];
                    cData[0][0] = 176; // Жемчуг Края (ender_pearl)
                    cData[1][0] = 16;  // 16 штук
                    netherChests.put(cKey, cData);
                    NetherGen.saveFortressChest(currentWorldName, netherChestX, netherChestY, netherChestZ, cData);
                }
                freshlyGenerated = true;
            }
            blocks = netherBlocks;
            drops = netherDrops;
            mobs = netherMobs;
            arrows = netherArrows;
            spawners = netherSpawners;
            chestStorage = netherChests;
            if (freshlyGenerated || spawners.size() == 0) scanSpawners();
            ensurePortalAt(minX, minY, minZ, axisX, pw, ph);
            ScreenMessage.show(ScreenMessage.MSG_ENTER_NETHER);
        } else {
            netherBlocks = blocks;
            inNether = false;
            if (overworldBlocks == null) overworldBlocks = WorldGen.generate(WorldGen.W, 0, null);
            blocks = overworldBlocks;
            drops = overworldDrops;
            mobs = overworldMobs;
            arrows = overworldArrows;
            spawners = overworldSpawners;
            chestStorage = overworldChests;
            ensurePortalAt(minX, minY, minZ, axisX, pw, ph);
            ScreenMessage.show(ScreenMessage.MSG_ENTER_OVERWORLD);
        }

        waterSys.init(WorldGen.W * WorldGen.H * WorldGen.D);
        rebuildRoofHeight();
        renderer.markVisDirty();
        renderer.forceLightUpdate();

        px = axisX ? (minX + pw * 0.5f) : (minX + 0.5f);
        pz = axisX ? (minZ + 0.5f) : (minZ + pw * 0.5f);
        py = minY + 0.05f;
        vy = 0f;
        portalTicks = 0;
        portalCooldown = true;
        breakTicks = 0;
        targetX = -1;
        burnTicks = 0;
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

    private void scanSpawners() {
        spawners.removeAllElements();
        if (blocks == null) return;
        int idx = 0;
        for (int y = 0; y < WorldGen.H; y++) {
            for (int z = 0; z < WorldGen.D; z++) {
                for (int x = 0; x < WorldGen.W; x++, idx++) {
                    if (blocks[idx] == 64) {
                        spawners.addElement(new int[]{x, y, z, Mob.TYPE_BLAZE, 40});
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

            if (mobs.size() >= maxEntities) continue;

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
                        mobs.addElement(new Mob(mType, mx + 0.5f, my + 0.05f, mz + 0.5f));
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
            renderer.render(g, sw, sh, resScale, blocks, waterSys.liqLvl, drops, mobs, arrows, spawners, px, py + getEyeHeight(), pz, yaw, pitch, renderDist, lodDist, worldTime, hitX, hitY, hitZ, headInWater, portalTicks, inNether);
            if (state == ST_GAME) {
                MenuUI.drawHUD(g, sw, sh, invItem, invCount, selectedSlot, renderer, crouching, breakTicks, breakMaxTicks, showFps, currentFps, isCreative, hp, hunger, hudSize);
            }
        } else if (state == ST_MENU) {
            MenuUI.drawMenu(g, sw, sh, menuIdx);
        } else if (state == ST_SETTINGS) {
            MenuUI.drawSettings(g, sw, sh, soundOn, showFps, resScale, hudSize, renderDist, lodDist, camTapMode, cheatsEnabled, settingsFromPause, settingsIdx);
        } else if (state == ST_CHEATS) {
            MenuUI.drawCheatsMenu(g, sw, sh, worldTime, isCreative, maxEntities, cheatsIdx);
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
            if (isRightSoft) { state = ST_CHAT; return; }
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
                    if (targetB == 49) { setBlock(hitX, hitY, hitZ, (byte) 52); return; }
                    if (targetB == 52) { setBlock(hitX, hitY, hitZ, (byte) 49); return; }
                    byte belowB = getBlock(hitX, hitY - 1, hitZ);
                    if (belowB == 49) { setBlock(hitX, hitY - 1, hitZ, (byte) 52); return; }
                    if (belowB == 52) { setBlock(hitX, hitY - 1, hitZ, (byte) 49); return; }
                    if (targetB == 16) { wbCursor = 0; menuSlot = 5 + selectedSlot; state = ST_WORKBENCH; return; }
                    if (targetB == 8 || targetB == 20 || (targetB >= 33 && targetB <= 36)) {
 furnX = hitX; furnY = hitY; furnZ = hitZ; furnCursor = 0; menuSlot = 5 + selectedSlot; state = ST_FURNACE; return; }
                    if (targetB == 19 || (targetB >= 37 && targetB <= 39)) { openChestAt(hitX, hitY, hitZ); return; }
                }
                if (emptyHand) return;

                if ((item == 104 || item == 128 || item == 113 || item == 132 || item == 184) && hitX != -1) {
                    byte hb = getBlock(hitX, hitY, hitZ);
                    if ((hb == 1 || hb == 2) && getBlock(hitX, hitY + 1, hitZ) == 0) {
                        setBlock(hitX, hitY, hitZ, (byte) 25);
                        return;
                    }
                }
                if (item == 151 && hitX != -1) {
                    byte hb = getBlock(hitX, hitY, hitZ);
                    if ((hb == 25 || hb == 26) && getBlock(hitX, hitY + 1, hitZ) == 0) {
                        setBlock(hitX, hitY + 1, hitZ, (byte) 40);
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
                            return;
                        }
                    }
                    if (placeX != -1 && placeY >= 0 && placeY < WorldGen.H &&
                        placeX >= 0 && placeX < WorldGen.W && placeZ >= 0 && placeZ < WorldGen.D) {
                        byte pb = getBlock(placeX, placeY, placeZ);
                        if (pb == 0 || pb == 46 || pb == 65 || (pb >= 40 && pb <= 43)) {
                            setBlock(placeX, placeY, placeZ, (byte) 44);
                            return;
                        }
                    }
                    return;
                }
                // Лук (148): стреляет стрелой (147) по нажатию 3
                if (item == 148) {
                    if (arrows.size() < maxEntities) {
                        if (isCreative || consumeItemFromInv(147)) {
                            float sinY = (float) Math.sin(yaw), cosY = (float) Math.cos(yaw);
                            float sinP = (float) Math.sin(pitch), cosP = (float) Math.cos(pitch);
                            float spdA = 0.65f;
                            arrows.addElement(new Arrow(
                                px + sinY * 0.4f, py + getEyeHeight() - 0.1f, pz + cosY * 0.4f,
                                sinY * cosP * spdA, -sinP * spdA + 0.05f, cosY * cosP * spdA, true
                            ));
                        } else {
                            ScreenMessage.show(ScreenMessage.MSG_NO_ARROWS);
                        }
                    } else {
                        ScreenMessage.show(ScreenMessage.arrowLimit(maxEntities));
                    }
                    return;
                }

    
                if (item == 165) {
                    hp = 20;
                    hunger = 20;
                    if (!isCreative) { invCount[hotIdx]--; if (invCount[hotIdx] <= 0) invItem[hotIdx] = 0; }
                    return;
                }

                int foodGain = 0;
                

                if (item == 125 || item == 149) foodGain = 3;
                else if (item == 134 || item == 138) foodGain = 2;
                else if (item == 117 || item == 133 || item == 139) foodGain = 1;
                if (foodGain > 0 && (isCreative || hunger < 20)) {
                    hunger = Math.min(20, hunger + foodGain);
                    if (!isCreative) { invCount[hotIdx]--; if (invCount[hotIdx] <= 0) invItem[hotIdx] = 0; }
                    return;
                }

                int eggMobType = getMobTypeFromEgg(item);
                if (eggMobType != -1) {
                    // Нажатие яйцом по спавнеру (64) меняет спавнящегося моба
                    if (hitX != -1 && getBlock(hitX, hitY, hitZ) == 64) {
                        setSpawnerMob(hitX, hitY, hitZ, eggMobType);
                        if (!isCreative) { invCount[hotIdx]--; if (invCount[hotIdx] <= 0) invItem[hotIdx] = 0; }
                        ScreenMessage.show(ScreenMessage.MSG_SPAWNER_SET);
                        return;
                    }
                    if (placeX != -1) {
                        if (mobs.size() >= maxEntities) {
                            ScreenMessage.show(ScreenMessage.entityLimit(maxEntities));
                            return;
                        }
                        mobs.addElement(new Mob(eggMobType, placeX + 0.5f, placeY + 0.05f, placeZ + 0.5f));
                        if (!isCreative) { invCount[hotIdx]--; if (invCount[hotIdx] <= 0) invItem[hotIdx] = 0; }
                        return;
                    }
                }

                if (item == 106 && placeX != -1 && !blockOverlapsPlayer(placeX, placeY, placeZ)) {
                    waterSys.setLevel(placeX, placeY, placeZ, 0);
                    setBlock(placeX, placeY, placeZ, (byte) 18);
                    if (!isCreative) { invItem[hotIdx] = 114; invCount[hotIdx] = 1; }
                    return;
                }
                if (item == 164 && placeX != -1 && !blockOverlapsPlayer(placeX, placeY, placeZ)) {
                    waterSys.setLevel(placeX, placeY, placeZ, 0);
                    setBlock(placeX, placeY, placeZ, (byte) 32);
                    if (!isCreative) { invItem[hotIdx] = 114; invCount[hotIdx] = 1; }
                    return;
                }
                if (item == 114 && placeX != -1 && waterSys.getLevel(placeX, placeY, placeZ) == 0) {
                    byte fluid = getBlock(placeX, placeY, placeZ);
                    if (fluid == 18 || fluid == 32) {
                        setBlock(placeX, placeY, placeZ, (byte) 0);
                        if (!isCreative) { invItem[hotIdx] = (fluid == 18) ? 106 : 164; invCount[hotIdx] = 1; }
                        return;
                    }
                }
                
                if (item >= 1 && item <= 65 && placeX != -1) {
                    boolean needCollisionCheck = !isPassableBlock((byte) item);
                    if (needCollisionCheck && blockOverlapsPlayer(placeX, placeY, placeZ)) return;
                    byte blk = (byte) item;
                    if (item == 8) blk = (byte) (20 + getFacingDir());
                    else if (item == 19) blk = (byte) (37 + (getFacingDir() % 3));
                    if (blk == 18 || blk == 32) waterSys.setLevel(placeX, placeY, placeZ, 0);
                    setBlock(placeX, placeY, placeZ, blk);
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
            if (keyCode == KEY_NUM7) { selectedSlot = (selectedSlot + 4) % 5; return; }
            if (keyCode == KEY_NUM8) {
                if (isCreative && !k8) {
                    long now = System.currentTimeMillis();
                    if (now - lastJumpPressTime < 350) { isFlying = !isFlying; crouching = false; lastJumpPressTime = 0; }
                    else lastJumpPressTime = now;
                }
                k8 = true; return;
            }
            if (keyCode == KEY_NUM9) { selectedSlot = (selectedSlot + 1) % 5; return; }
            if (keyCode == KEY_NUM0) {
                k0 = true;
                if (!isFlying) { crouching = !crouching; if (!crouching && collides(px, py, pz)) crouching = true; }
                return;
            }
            if (keyCode == KEY_STAR) {
                invTab = 0; invCursor = 25 + selectedSlot; menuSlot = 5 + selectedSlot;
                heldSlot = -1; invOkHeld = false; dropHoldTicks = 0;
                state = ST_INV; return;
            }
            if (keyCode == KEY_POUND) { pauseIdx = 0; state = ST_PAUSE; return; }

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
            if (keyCode == KEY_POUND || keyCode == KEY_STAR) { state = ST_GAME; return; }
            if (keyCode == KEY_NUM7) { menuSlot = (menuSlot + 9) % 10; return; }
            if (keyCode == KEY_NUM9) { menuSlot = (menuSlot + 1) % 10; return; }
            if (action == LEFT) chestCursor = (chestCursor + 34) % 35;
            else if (action == RIGHT) chestCursor = (chestCursor + 1) % 35;
            else if (action == UP) chestCursor = (chestCursor + 28) % 35;
            else if (action == DOWN) chestCursor = (chestCursor + 7) % 35;
            else if (action == FIRE || keyCode == KEY_NUM5) {
                int hotIdx = 20 + menuSlot;
                int ti = chestItem[chestCursor], tc = chestCount[chestCursor];
                chestItem[chestCursor] = invItem[hotIdx]; chestCount[chestCursor] = invCount[hotIdx];
                invItem[hotIdx] = ti; invCount[hotIdx] = tc;
            }
            return;
        }

        if (state == ST_WORKBENCH) {
            if (keyCode == KEY_POUND || keyCode == KEY_STAR) {
                returnGridItems(wbItem, wbCount);
                wbOutItem = 0; wbOutCount = 0; state = ST_GAME; return;
            }
            if (keyCode == KEY_NUM7) { menuSlot = (menuSlot + 9) % 10; return; }
            if (keyCode == KEY_NUM9) { menuSlot = (menuSlot + 1) % 10; return; }
            if (action == LEFT) wbCursor = (wbCursor + 9) % 10;
            else if (action == RIGHT) wbCursor = (wbCursor + 1) % 10;
            else if (action == UP) wbCursor = (wbCursor < 9) ? ((wbCursor + 6) % 9) : 0;
            else if (action == DOWN) wbCursor = (wbCursor < 9) ? ((wbCursor + 3) % 9) : 0;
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
                    checkCraftingGrid(wbItem, wbCount, 3, true);
                } else if (wbCursor == 9 && wbOutItem > 0 && wbOutCount > 0) {
                    for (int i = 0; i < wbOutCount; i++) addItemToInventory(wbOutItem);
                    for (int i = 0; i < 9; i++) {
                        if (wbCount[i] > 0) { wbCount[i]--; if (wbCount[i] <= 0) wbItem[i] = 0; }
                    }
                    checkCraftingGrid(wbItem, wbCount, 3, true);
                }
            }
            return;
        }

        if (state == ST_FURNACE) {
            if (keyCode == KEY_POUND || keyCode == KEY_STAR) { state = ST_GAME; return; }
            if (keyCode == KEY_NUM7) { menuSlot = (menuSlot + 9) % 10; return; }
            if (keyCode == KEY_NUM9) { menuSlot = (menuSlot + 1) % 10; return; }
            if (action == UP || action == DOWN) furnCursor = (furnCursor == 0) ? 1 : 0;
            else if (action == RIGHT) furnCursor = 2;
            else if (action == LEFT && furnCursor == 2) furnCursor = 0;
            else if (action == FIRE || keyCode == KEY_NUM5) {
                int hotIdx = 20 + menuSlot;
                if (furnCursor == 0) {
                    if (furnInItem > 0 && furnInCount > 0) {
                        addItemToInventory(furnInItem); furnInCount--; if (furnInCount <= 0) furnInItem = 0;
                    } else if (invItem[hotIdx] > 0 && invCount[hotIdx] > 0) {
                        furnInItem = invItem[hotIdx]; furnInCount = 1;
                        invCount[hotIdx]--; if (invCount[hotIdx] <= 0) invItem[hotIdx] = 0;
                    }
                } else if (furnCursor == 1) {
                    if (furnFuelItem > 0 && furnFuelCount > 0) {
                        addItemToInventory(furnFuelItem); furnFuelCount--; if (furnFuelCount <= 0) furnFuelItem = 0;
                    } else if (invItem[hotIdx] > 0 && invCount[hotIdx] > 0) {
                        furnFuelItem = invItem[hotIdx]; furnFuelCount = 1;
                        invCount[hotIdx]--; if (invCount[hotIdx] <= 0) invItem[hotIdx] = 0;
                    }
                } else if (furnCursor == 2 && furnOutItem > 0 && furnOutCount > 0) {
                    addItemToInventory(furnOutItem); furnOutCount--; if (furnOutCount <= 0) furnOutItem = 0;
                }
            }
            return;
        }

        if (state == ST_INV) {
            int maxTabs = isCreative ? 5 : 3;
            if (keyCode == KEY_STAR || keyCode == KEY_POUND) {
                returnGridItems(craftItem, craftCount);
                craftOutItem = 0; craftOutCount = 0; heldSlot = -1;
                invOkHeld = false; dropHoldTicks = 0; state = ST_GAME; return;
            }
            if (keyCode == KEY_NUM1) { invTab = (invTab + maxTabs - 1) % maxTabs; invCursor = 0; heldSlot = -1; invOkHeld = false; dropHoldTicks = 0; return; }
            if (keyCode == KEY_NUM3) { invTab = (invTab + 1) % maxTabs; invCursor = 0; heldSlot = -1; invOkHeld = false; dropHoldTicks = 0; return; }
            if (keyCode == KEY_NUM7) { menuSlot = (menuSlot + 9) % 10; return; }
            if (keyCode == KEY_NUM9) { menuSlot = (menuSlot + 1) % 10; return; }
            handleInventoryAction(action, keyCode);
            return;
        }

        if (state == ST_CHAT) {
            if (keyCode == KEY_POUND) { state = ST_GAME; return; }
            if (isRightSoft) { chat.insertSelectedSuggestion(); return; }
            Vector sugs = chat.getFilteredSuggestions();
            if (action == UP && sugs.size() > 0) chat.sugIdx = (chat.sugIdx + sugs.size() - 1) % sugs.size();
            else if (action == DOWN && sugs.size() > 0) chat.sugIdx = (chat.sugIdx + 1) % sugs.size();
            else if (keyCode == KEY_NUM5) { chat.submit(this); renderer.forceLightUpdate(); state = ST_GAME; }
            else if (action == FIRE) midlet.openInput("Чат / команда", chat.draft, 80, false, INP_CHAT);
            return;
        }
        if (state == ST_PAUSE) {
            if (action == UP) pauseIdx = (pauseIdx + 2) % 3;
            else if (action == DOWN) pauseIdx = (pauseIdx + 1) % 3;
            else if (action == FIRE || keyCode == KEY_NUM5) {
                if (pauseIdx == 0) state = ST_GAME;
                else if (pauseIdx == 1) { settingsFromPause = true; settingsIdx = 0; state = ST_SETTINGS; }
                else {
                    if (!inNether) overworldBlocks = blocks;
                    else netherBlocks = blocks;
                    if (overworldBlocks != null) WorldGen.saveWorld(currentWorldName, overworldBlocks);
                    if (netherBlocks != null) {
                        NetherGen.saveNether(currentWorldName, netherBlocks);
                        if (netherChestX != -1) {
                            int[][] fcData = (int[][]) netherChests.get(netherChestX + "," + netherChestY + "," + netherChestZ);
                            if (fcData != null) NetherGen.saveFortressChest(currentWorldName, netherChestX, netherChestY, netherChestZ, fcData);
                        }
                    }
                    ScreenMessage.clear();
                    state = ST_MENU;
                }
            }
        } else if (state == ST_MENU) {
            if (action == UP) menuIdx = (menuIdx + 2) % 3;
            else if (action == DOWN) menuIdx = (menuIdx + 1) % 3;
            else if (action == FIRE || keyCode == KEY_NUM5) {
                if (menuIdx == 0) { worlds = WorldGen.listWorlds(); worldIdx = 0; state = ST_WORLDS; }
                else if (menuIdx == 1) { settingsFromPause = false; settingsIdx = 0; state = ST_SETTINGS; }
                else midlet.destroyApp(true);
            }
        } else if (state == ST_SETTINGS) {
            int maxOpt = (settingsFromPause && cheatsEnabled) ? 10 : 9;
            if (keyCode == KEY_POUND) { state = settingsFromPause ? ST_PAUSE : ST_MENU; return; }
            if (action == UP) settingsIdx = (settingsIdx + maxOpt - 1) % maxOpt;
            else if (action == DOWN) settingsIdx = (settingsIdx + 1) % maxOpt;
            else if (action == FIRE || keyCode == KEY_NUM5) {
                if (settingsIdx == 0) soundOn = !soundOn;
                else if (settingsIdx == 1) showFps = !showFps;
                else if (settingsIdx == 2) {
                    if (resScale == 100) resScale = 50;
                    else if (resScale == 50) resScale = 25;
                    else if (resScale == 25) resScale = 15;
                    else if (resScale == 15) resScale = 10;
                    else resScale = 100;
                }
                else if (settingsIdx == 3) midlet.openInput("Размер HUD (50-300)", String.valueOf(hudSize), 3, true, INP_HUD_SIZE);
                else if (settingsIdx == 4) midlet.openInput("Текстуры (2-256)", String.valueOf(renderDist), 3, true, INP_RENDER);
                else if (settingsIdx == 5) midlet.openInput("ЛОДы (2-256)", String.valueOf(lodDist), 3, true, INP_LOD);
                else if (settingsIdx == 6) camTapMode = !camTapMode;
                else if (settingsIdx == 7) cheatsEnabled = !cheatsEnabled;
                else if (settingsIdx == 8 && settingsFromPause && cheatsEnabled) { cheatsIdx = 0; state = ST_CHEATS; }
                else state = settingsFromPause ? ST_PAUSE : ST_MENU;
            }
        } else if (state == ST_CHEATS) {
            if (keyCode == KEY_POUND) { state = ST_SETTINGS; return; }
            if (action == UP) cheatsIdx = (cheatsIdx + 3) % 4;
            else if (action == DOWN) cheatsIdx = (cheatsIdx + 1) % 4;
            else if (action == FIRE || keyCode == KEY_NUM5) {
                if (cheatsIdx == 0) midlet.openInput("Время (0-24000)", String.valueOf(worldTime), 5, true, INP_TIME);
                else if (cheatsIdx == 1) { isCreative = !isCreative; if (!isCreative) isFlying = false; }
                else if (cheatsIdx == 2) midlet.openInput("Сущности (2-256)", String.valueOf(maxEntities), 3, true, INP_ENTITYCOUNT);
                else state = ST_SETTINGS;
            }
        } else if (state == ST_WORLDS) {
            int max = worlds.size() + 1;
            if (keyCode == KEY_POUND) { state = ST_MENU; return; }
            if (keyCode == KEY_STAR && worldIdx > 0) { state = ST_DEL_WORLD; return; }
            if (action == UP) worldIdx = (worldIdx + max - 1) % max;
            else if (action == DOWN) worldIdx = (worldIdx + 1) % max;
            else if (action == FIRE || keyCode == KEY_NUM5) {
                if (worldIdx == 0) { newWorldName = "World" + (worlds.size() + 1); createIdx = 0; state = ST_CREATE; }
                else {
                    currentWorldName = (String) worlds.elementAt(worldIdx - 1);
                    resetDimensionState();
                    overworldBlocks = WorldGen.loadWorld(currentWorldName);
                    if (overworldBlocks == null) overworldBlocks = WorldGen.generate(16, 0, null);
                    netherBlocks = NetherGen.loadNether(currentWorldName);
                    if (netherBlocks != null) {
                        int[] fc = NetherGen.loadFortressChest(currentWorldName, netherChests);
                        if (fc != null) {
                            netherChestX = fc[0]; netherChestY = fc[1]; netherChestZ = fc[2];
                        }
                    }
                    blocks = overworldBlocks;
                    rebuildRoofHeight();
                    renderer.markVisDirty();
                    renderer.forceLightUpdate();
                    waterSys.init(WorldGen.W * WorldGen.H * WorldGen.D);
                    scanSpawners();
                    initInventoryForMode();
                    spawnInitialMobs();
                    int cx = WorldGen.W / 2, cz = WorldGen.D / 2;
                    px = cx + 0.5f; pz = cz + 0.5f; py = findSafeSpawnY(cx, cz); crouching = false;
                    ScreenMessage.clear();
                    state = ST_GAME;
                }
            }
        } else if (state == ST_DEL_WORLD) {
            if (keyCode == KEY_POUND) { state = ST_WORLDS; return; }
            if (action == FIRE || keyCode == KEY_NUM5) {
                String delName = (String) worlds.elementAt(worldIdx - 1);
                WorldGen.deleteWorld(delName);
                NetherGen.deleteNether(delName);
                worlds = WorldGen.listWorlds();
                worldIdx = 0;
                state = ST_WORLDS;
            }
        } else if (state == ST_CREATE) {        
            if (keyCode == KEY_POUND) { state = ST_WORLDS; return; }
            if (action == UP) createIdx = (createIdx + 5) % 6;
            else if (action == DOWN) createIdx = (createIdx + 1) % 6;
            else if (action == FIRE || keyCode == KEY_NUM5) {
                if (createIdx == 0) midlet.openInput("Название мира", newWorldName, 20, false, INP_WNAME);
                else if (createIdx == 1) midlet.openInput("Размер мира (8-256)", String.valueOf(newWorldSize), 3, true, INP_WSIZE);
                else if (createIdx == 2) templateType = (templateType + 1) % 3;
                else if (createIdx == 3) isCreative = !isCreative;
                else if (createIdx == 4 && templateType == 2) midlet.openInput("Слои", customPattern, 120, false, INP_PATTERN);
                else if (createIdx == 5) {
                    currentWorldName = newWorldName;
                    resetDimensionState();
                    overworldBlocks = WorldGen.generate(newWorldSize, templateType, customPattern);
                    netherBlocks = null;
                    NetherGen.deleteNether(currentWorldName);
                    blocks = overworldBlocks;
                    rebuildRoofHeight();
                    renderer.markVisDirty();
                    renderer.forceLightUpdate();
                    waterSys.init(WorldGen.W * WorldGen.H * WorldGen.D);
                    spawners.removeAllElements();
                    WorldGen.saveWorld(currentWorldName, overworldBlocks);
                    initInventoryForMode();
                    spawnInitialMobs();
                    int cx = WorldGen.W / 2, cz = WorldGen.D / 2;
                    px = cx + 0.5f; pz = cz + 0.5f; py = findSafeSpawnY(cx, cz); crouching = false;
                    ScreenMessage.clear();
                    state = ST_GAME;
                }
            }
        }
        if (state == ST_DEAD) {
             if (action == FIRE || keyCode == KEY_NUM5) {
                 hp = 20; hunger = 20; burnTicks = 0; portalTicks = 0; portalCooldown = false;
                 if (inNether && overworldBlocks != null) {
                     netherBlocks = blocks;
                     inNether = false;
                     blocks = overworldBlocks;
                     drops = overworldDrops;
                     mobs = overworldMobs;
                     arrows = overworldArrows;
                     spawners = overworldSpawners;
                     chestStorage = overworldChests;
                     waterSys.init(WorldGen.W * WorldGen.H * WorldGen.D);
                     rebuildRoofHeight();
                     renderer.markVisDirty();
                     renderer.forceLightUpdate();
                 }
                 int cx = WorldGen.W / 2, cz = WorldGen.D / 2;
                 px = cx + 0.5f; pz = cz + 0.5f; py = findSafeSpawnY(cx, cz);
                 state = ST_GAME;
             }
        return;
        }
    }     
    
    private void updateDrops() {
        while (drops.size() > maxEntities) {
            drops.removeElementAt(0);
        }
        for (int i = drops.size() - 1; i >= 0; i--) {
            DroppedItem d = (DroppedItem) drops.elementAt(i);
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
                    addItemToInventory(d.itemId);
                    drops.removeElementAt(i);
                }
            }
        }
    }

    private void handleInventoryAction(int action, int keyCode) {
        int effTab = isCreative ? invTab : (invTab == 0 ? 0 : (invTab == 1 ? 3 : 4));

        if (effTab == 0) {
            int maxSlots = isCreative ? 31 : 30;
            if (action == LEFT) { invCursor = (invCursor + maxSlots - 1) % maxSlots; invOkHeld = false; dropHoldTicks = 0; }
            else if (action == RIGHT) { invCursor = (invCursor + 1) % maxSlots; invOkHeld = false; dropHoldTicks = 0; }
            else if (action == UP) {
                if (invCursor == 30) invCursor = 24;
                else invCursor = (invCursor + 25) % 30;
                invOkHeld = false; dropHoldTicks = 0;
            } else if (action == DOWN) {
                if (invCursor == 30) invCursor = 4;
                else invCursor = (invCursor + 5) % 30;
                invOkHeld = false; dropHoldTicks = 0;
            } else if (action == FIRE || keyCode == KEY_NUM5) {
                if (invCursor == 30 && isCreative) {
                    if (heldSlot != -1) {
                        invItem[heldSlot] = 0;
                        invCount[heldSlot] = 0;
                        heldSlot = -1;
                    }
                    return;
                }
                if (!invOkHeld) {
                    invOkHeld = true;
                    dropHoldTicks = 0;
                }
            }
        } else if (effTab == 1) {
            int max = MenuUI.CREATIVE_BLOCKS.length;
            if (action == LEFT) invCursor = (invCursor + max - 1) % max;
            else if (action == RIGHT) invCursor = (invCursor + 1) % max;
            else if (action == UP) {
                if (invCursor >= 10) invCursor -= 10;
                else {
                    int target = ((max - 1) / 10) * 10 + (invCursor % 10);
                    invCursor = (target < max) ? target : (target - 10);
                }
            } else if (action == DOWN) {
                if (invCursor + 10 < max) invCursor += 10;
                else invCursor = invCursor % 10;
            } else if (action == FIRE || keyCode == KEY_NUM5) {
                int hotIdx = 20 + menuSlot;
                invItem[hotIdx] = MenuUI.CREATIVE_BLOCKS[invCursor];
                invCount[hotIdx] = 64;
            }
        } else if (effTab == 2) {
            int max = MenuUI.CREATIVE_ITEMS.length;
            if (action == LEFT) invCursor = (invCursor + max - 1) % max;
            else if (action == RIGHT) invCursor = (invCursor + 1) % max;
            else if (action == UP) {
                if (invCursor >= 10) invCursor -= 10;
                else {
                    int target = ((max - 1) / 10) * 10 + (invCursor % 10);
                    invCursor = (target < max) ? target : (target - 10);
                }
            } else if (action == DOWN) {
                if (invCursor + 10 < max) invCursor += 10;
                else invCursor = invCursor % 10;
            } else if (action == FIRE || keyCode == KEY_NUM5) {
                int id = MenuUI.CREATIVE_ITEMS[invCursor];
                int hotIdx = 20 + menuSlot;
                invItem[hotIdx] = id;
                invCount[hotIdx] = getMaxStack(id);
            }
        } else if (effTab == 3) {
            if (action == LEFT) invCursor = (invCursor + 4) % 5;
            else if (action == RIGHT) invCursor = (invCursor + 1) % 5;
            else if (action == UP || action == DOWN) invCursor = (invCursor < 4) ? (invCursor ^ 2) : 0;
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
                    checkCraftingGrid(craftItem, craftCount, 2, false);
                } else if (invCursor == 4 && craftOutItem > 0 && craftOutCount > 0) {
                    for (int i = 0; i < craftOutCount; i++) addItemToInventory(craftOutItem);
                    for (int i = 0; i < 4; i++) {
                        if (craftCount[i] > 0) { craftCount[i]--; if (craftCount[i] <= 0) craftItem[i] = 0; }
                    }
                    checkCraftingGrid(craftItem, craftCount, 2, false);
                }
            }
        } else if (effTab == 4) {
            if (action == UP) invCursor = (invCursor + 3) % 4;
            else if (action == DOWN) invCursor = (invCursor + 1) % 4;
            else if (action == FIRE || keyCode == KEY_NUM5) {
                int hotIdx = 20 + menuSlot;
                int expectedIron = 146 - invCursor;
                int expectedDiam = (invCursor == 0) ? 156 : (invCursor == 1 ? 108 : (invCursor == 2 ? 107 : 116));
                int expectedGold = (invCursor == 0) ? 166 : (invCursor == 1 ? 160 : (invCursor == 2 ? 170 : 180));
                if (armorItem[invCursor] > 0) {
                    addItemToInventory(armorItem[invCursor]);
                    armorItem[invCursor] = 0;
                } else if (invItem[hotIdx] == expectedIron || invItem[hotIdx] == expectedDiam || invItem[hotIdx] == expectedGold) {
                    armorItem[invCursor] = invItem[hotIdx];
                    invCount[hotIdx]--; if (invCount[hotIdx] <= 0) invItem[hotIdx] = 0;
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
                    if (invItem[invCursor] > 0 && invCount[invCursor] > 0) heldSlot = invCursor;
                } else {
                    int ti = invItem[invCursor], tc = invCount[invCursor];
                    invItem[invCursor] = invItem[heldSlot]; invCount[invCursor] = invCount[heldSlot];
                    invItem[heldSlot] = ti; invCount[heldSlot] = tc;
                    heldSlot = -1;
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