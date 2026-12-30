import javax.microedition.lcdui.*;
import java.util.Vector;

public class MenuUI {
    public static Image bgTile = null;
    public static final boolean SINGLE_LANG = true;
    public static final boolean DEFAULT_EN = false;

    public static final int BLOCK_COUNT = 70;
    public static final int ITEM_COUNT = 91;

    private static final int C_BLK = 0xFF000000;
    private static final int C_WHT = 0xFFFFFFFF;
    private static final int C_BG  = 0xFF1E1E1E;
    private static final int C_BTN = 0xFF333333;
    private static final int C_SEL = 0xFF388E3C;
    private static final int C_SLT = 0xFF252525;
    private static final int C_GRY = 0xFF777777;
    private static final int C_GRN = 0xFF4CAF50;
    private static final int TL = Graphics.TOP | Graphics.LEFT;
    private static final int THC = Graphics.TOP | Graphics.HCENTER;

    public static final String[] BLOCK_NAMES = WorldGen.splitChar(
        DEFAULT_EN
            ? "|Grass|Dirt|Stone|Oak Log|Oak Leaves|Birch Log|Birch Leaves|Furnace|Diamond Ore|Iron Ore|" +
              "Coal Ore|Cobblestone|Oak Planks|Sand|Birch Planks|Crafting Table|Iron Block|Water|Chest|Furnace|" +
              "Gravel|Bricks|Clay|Diamond Block|Dry Farmland|Wet Farmland|Sandstone|Smooth Sandstone|Bedrock|" +
              "Obsidian|Netherrack|Lava|Furnace|Furnace|Furnace|Furnace|Chest|Chest|Chest|Wheat (1)|Wheat (2)|" +
              "Wheat (3)|Wheat|Fire|Glass|Tall Grass|Torch|Cactus|Door|Ladder|Nether Portal|Door|" +
              "Nether Bricks|Chis. Nether Bricks|Cracked Nether Bricks|Nether Gold Ore|Raw Gold Block|" +
              "Raw Iron Block|Nether Quartz Ore|Quartz Block|Quartz Pillar|Quartz Bricks|End Stone|" +
              "Mob Spawner|Oak Sapling|Cobweb|End Portal Frame|End Frame (Eye)|End Portal"
            : "|Трава|Земля|Камень|Дуб|Листва дуба|Берёза|Листва берёзы|Печка|Алмазная руда|Железная руда|" +
              "Угольная руда|Булыжник|Доски|Песок|Деревян. блок|Верстак|Железн. блок|Вода|Сундук|Печка|" +
              "Гравий|Кирпичи|Глина|Алмазн. блок|Сухая пашня|Мокрая пашня|Песчаник|Гладк. песчаник|Бедрок|" +
              "Обсидиан|Незерак|Лава|Печка|Печка|Печка|Печка|Сундук|Сундук|Сундук|Пшеница (1)|Пшеница (2)|" +
              "Пшеница (3)|Пшеница|Огонь|Стекло|Трава|Факел|Кактус|Дверь|Лестница|Портал в Ад|Дверь|" +
              "Незер. кирпичи|Резн. незер. кирпичи|Потреск. незер. кирпичи|Незер. золот. руда|Блок рудн. золота|" +
              "Блок рудн. железа|Незер-кварц. руда|Кварцевый блок|Кварцевая колонна|Кварц. кирпичи|Эндерняк|" +
              "Спавнер мобов|Саженец дуба|Паутина|Рамка портала Энда|Рамка Энда (око)|Портал Энда",
        '|');

    public static final int[] CREATIVE_BLOCKS = {
        1, 2, 3, 4, 5, 6, 7, 13, 12, 14, 21, 23, 27, 28,
        8, 16, 19, 17, 24, 22, 30, 31, 18, 32,
        45, 46, 47, 48, 49, 50, 64, 65, 66,
        53, 54, 55, 56, 57, 58, 59, 60, 61, 62, 63,
        67, 68, 69, 29
    };

    public static final String[] ITEM_NAMES = WorldGen.splitChar(
        DEFAULT_EN
            ? "Stick|Egg: Chicken|Wood Axe|Wood Hoe|Iron Axe|Water Bucket|Diamond Legs|Diamond Chest|" +
              "Feather|Egg: Pig|Wood Pickaxe|Wood Shovel|Iron Hoe|Bucket|Diamond Sword|Diamond Boots|" +
              "Raw Porkchop|Stone Shovel|Stone Axe|Wood Sword|Iron Pickaxe|Charcoal|Diamond Pickaxe|Diamond Shovel|" +
              "Cooked Pork|Stone Sword|Stone Pickaxe|Stone Hoe|Iron Shovel|Diamond|Diamond Axe|Diamond Hoe|" +
              "Raw Chicken|Cooked Chicken|Coal|Iron Ingot|Iron Sword|Apple|Rotten Flesh|Clay Ball|" +
              "Iron Nugget|Raw Iron|Iron Boots|Iron Legs|Iron Chest|Iron Helmet|Arrow|" +
              "Bow|Bread|Wheat|Wheat Seeds|Flint & Steel|Flint|Brick|Bone|Diamond Helmet||||Gold Chest||" +
              "String|Nether Quartz|Lava Bucket|Golden Apple|Gold Helmet||||Gold Legs|Egg: Zombie|" +
              "Egg: Skeleton|Egg: Blaze|Blaze Rod|Blaze Powder|Ender Pearl|Eye of Ender|Magma Cream||" +
              "Gold Boots|Gold Sword|Gold Shovel|Gold Pickaxe|Gold Hoe|Gold Axe|" +
              "Gold Nugget|Gold Ingot|Raw Gold||Egg: Magma Cube|End Crystal"
            : "Палка|Яйцо: Курица|Дер. топор|Дер. мотыга|Желез. топор|Ведро воды|Алмаз. поножи|Алмаз. нагрудник|" +
              "Перо|Яйцо: Свинья|Дер. кирка|Дер. лопата|Желез. мотыга|Пустое ведро|Алмаз. меч|Алмаз. ботинки|" +
              "Сырая свинина|Кам. лопата|Кам. топор|Дер. меч|Желез. кирка|Древ. уголь|Алмаз. кирка|Алмаз. лопата|" +
              "Жар. свинина|Кам. меч|Кам. кирка|Кам. мотыга|Желез. лопата|Алмаз|Алмаз. топор|Алмаз. мотыга|" +
              "Сырая курятина|Жар. курятина|Уголь|Желез. слиток|Желез. меч|Яблоко|Гнилая плоть|Комок глины|" +
              "Желез. самородок|Рудное железо|Желез. ботинки|Желез. поножи|Желез. нагрудник|Желез. шлем|Стрела|" +
              "Лук|Хлеб|Пшеница|Семена пшеницы|Огниво|Кремень|Кирпич|Кость|Алмаз. шлем||||Золотой нагрудник||" +
              "Нить|Незер-кварц|Ведро лавы|Золотое яблоко|Золотой шлем||||Золотые поножи|Яйцо: Зомби|" +
              "Яйцо: Скелет|Яйцо: Блейз|Огн. стержень|Огн. порошок|Жемчуг Края|Око Края|Сгусток магмы||" +
              "Золотые ботинки|Золотой меч|Золотая лопата|Золотая кирка|Золотая мотыга|Золотой топор|" +
              "Золотой самородок|Золотой слиток|Рудное золото||Яйцо: Магма-куб|Кристалл Края",
        '|');

    public static final int[] CREATIVE_ITEMS = buildCreativeItems(ITEM_NAMES);

    private static int[] buildCreativeItems(String[] names) {
        int n = 0;
        for (int i = 0; i < names.length; i++) if (names[i].length() > 0) n++;
        int[] out = new int[n];
        int k = 0;
        for (int i = 0; i < names.length; i++) if (names[i].length() > 0) out[k++] = 101 + i;
        return out;
    }

    public static final long MSG_DURATION_MS = 2000L;
    private static final int MSG_MAX_MESSAGES = 3;

    public static String MSG_CHEATS_DISABLED, MSG_USAGE_GM, MSG_MODE_SURVIVAL, MSG_MODE_CREATIVE;
    public static String MSG_UNKNOWN_MODE, MSG_TIME_SET, MSG_ERR_TIME, MSG_USAGE_TIME;
    public static String MSG_USAGE_GIVE, MSG_UNKNOWN_BLOCK, MSG_GIVEN, MSG_USAGE_GAMERULE;
    public static String MSG_USAGE_ENTITYCOUNT, MSG_USAGE_KEEPINVENTORY, MSG_ERR_RANGE_2_256;
    public static String MSG_ERR_NUM_2_256, MSG_UNKNOWN_RULE, MSG_UNKNOWN_CMD, MSG_PLAYER_PREFIX;
    public static String MSG_ENTITY_LIMIT, MSG_ARROW_LIMIT, MSG_NO_ARROWS, MSG_SPAWNER_SET;
    public static String MSG_PORTAL_LIT, MSG_ENTER_NETHER, MSG_ENTER_END, MSG_ENTER_OVERWORLD;
    public static String MSG_USAGE_SUMMON, MSG_UNKNOWN_MOB, MSG_SUMMONED, MSG_CRYSTAL_NEED_BASE;
    public static String MSG_DRAGON_DEFEATED, MSG_END_EYE_INSERTED, MSG_END_PORTAL_LIT, MSG_END_FRAME_NOT_FOUND;

    private static String[] msgTexts = new String[MSG_MAX_MESSAGES];
    private static long[] msgExpireTimes = new long[MSG_MAX_MESSAGES];
    private static int msgCount = 0;

    private static final String CHAT_NON_GIVE =
        "/gm 0;/gm 1;/gm s;/gm c;/time set 0;/time set 6000;/time set 13000;/time set 18000;" +
        "/gamerule entitycount 20;/gamerule entitycount 64;/gamerule keepinventory true;/gamerule keepinventory false;" +
        "/summon chicken 1;/summon pig 1;/summon zombie 1;/summon skeleton 1;/summon blaze 1;/summon magma 1;" +
        "/summon enderman 1;/summon spider 1;/summon crystal 1;/summon dragon 1";

    public Vector chatLog = new Vector();
    public String chatDraft = "";
    public int chatSugIdx = 0;

    // ==================== Компактные хелперы отрисовки и парсинга ====================
    public static void fill(Graphics g, int c, int x, int y, int w, int h) {
        g.setColor(c);
        g.fillRect(x, y, w, h);
    }

    public static void rect(Graphics g, int c, int x, int y, int w, int h) {
        g.setColor(c);
        g.drawRect(x, y, w, h);
    }

    public static void box(Graphics g, int bg, int fg, int x, int y, int w, int h) {
        fill(g, bg, x, y, w, h);
        rect(g, fg, x, y, w, h);
    }

    public static void str(Graphics g, int c, String s, int x, int y, int anchor) {
        g.setColor(c);
        g.drawString(s, x, y, anchor);
    }

    public static void setFs(Graphics g, int sz) {
        g.setFont(Font.getFont(Font.FACE_SYSTEM, Font.STYLE_PLAIN, sz));
    }

    private static void drawSlotBorder(Graphics g, int x, int y, int sz, int c, boolean dbl) {
        rect(g, c, x, y, sz - 1, sz - 1);
        if (dbl) g.drawRect(x + 1, y + 1, sz - 3, sz - 3);
    }

    public static int parseClamped(String s, int min, int max, int def) {
        try {
            int v = Integer.parseInt(s);
            return v < min ? min : (v > max ? max : v);
        } catch (Exception e) {
            return def;
        }
    }

    public static String tr(String ru, String en) {
        return DEFAULT_EN ? en : ru;
    }

    public static void loadLanguage() {
        applyMsgLanguage();
    }

    public static String getItemName(int id) {
        if (id >= 1 && id < BLOCK_NAMES.length) return BLOCK_NAMES[id];
        if (id >= 101 && (id - 101) < ITEM_NAMES.length) return ITEM_NAMES[id - 101];
        return tr("Предмет #", "Item #") + id;
    }

    public static void drawErrorBanner(Graphics g, int sw, int sh, String err) {
        setFs(g, Font.SIZE_SMALL);
        int boxY = sh - 34;
        box(g, 0xFF7A1414, C_WHT, 4, boxY, sw - 8, 30);
        int len = err.length(), mid = len / 2, split = -1, best = len;
        for (int i = 1; i < len - 1; i++) {
            if (err.charAt(i) == ' ') {
                int d = Math.abs(i - mid);
                if (d < best) { best = d; split = i; }
            }
        }
        String l1 = err, l2 = "";
        if (split > 0) { l1 = err.substring(0, split); l2 = err.substring(split + 1); }
        else if (len > 28) { l1 = err.substring(0, mid); l2 = err.substring(mid); }
        int cx = g.getClipX(), cy = g.getClipY(), cw = g.getClipWidth(), ch = g.getClipHeight();
        g.setClip(6, boxY + 1, sw - 12, 28);
        if (l2.length() > 0) {
            g.drawString(l1, 8, boxY + 2, TL);
            g.drawString(l2, 8, boxY + 15, TL);
        } else {
            g.drawString(l1, 8, boxY + 9, TL);
        }
        g.setClip(cx, cy, cw, ch);
        g.setFont(Font.getDefaultFont());
    }

    public static void drawHUD(Graphics g, int sw, int sh,
                               int[] invItem, int[] invCount, int selectedSlot,
                               Renderer3D renderer, boolean crouching,
                               int breakTicks, int breakMax,
                               boolean showFps, int fps,
                               boolean isCreative, int hp, int hunger, int hs,
                               int dragonHp, int dragonMaxHp, boolean dragonHealing) {
        if (hs < 50) hs = 50;
        else if (hs > 300) hs = 300;
        int fSz = hs < 85 ? Font.SIZE_SMALL : (hs >= 145 ? Font.SIZE_LARGE : Font.SIZE_MEDIUM);
        int fH = fSz == Font.SIZE_SMALL ? 9 : (fSz == Font.SIZE_LARGE ? 13 : 11);
        int cW = fSz == Font.SIZE_SMALL ? 5 : (fSz == Font.SIZE_LARGE ? 7 : 6);
        setFs(g, fSz);

        g.setColor(C_WHT);
        int cx = sw / 2, cy = sh / 2, arm = Math.max(2, (4 * hs + 50) / 100);
        if (hs < 150) {
            g.drawLine(cx - arm, cy, cx + arm, cy);
            g.drawLine(cx, cy - arm, cx, cy + arm);
        } else {
            int th = Math.max(2, (hs + 50) / 100);
            g.fillRect(cx - arm, cy - th / 2, arm * 2 + 1, th);
            g.fillRect(cx - th / 2, cy - arm, th, arm * 2 + 1);
        }

        if (breakTicks > 0 && breakMax > 0) {
            int bw = Math.min(sw - 8, Math.max(16, (40 * hs + 50) / 100));
            int bh = Math.max(2, (4 * hs + 50) / 100), by = cy + Math.max(4, (8 * hs + 50) / 100);
            fill(g, C_BLK, cx - bw / 2 - 1, by, bw + 2, bh + 2);
            fill(g, C_GRN, cx - bw / 2, by + 1, (breakTicks * bw) / breakMax, bh);
        }

        int mX = Math.max(2, (3 * hs + 50) / 100), topY = Math.max(2, (4 * hs + 50) / 100);
        if (dragonHp >= 0 && dragonMaxHp > 0) {
            int shownHp = Math.min(dragonHp, dragonMaxHp);
            String dTitle = (sw <= 140 ? tr("Дракон ", "Dragon ") : tr("Эндер Дракон ", "Ender Dragon "))
                + shownHp + "/" + dragonMaxHp + (dragonHealing ? " +2" : "");
            int bossFs = (sw <= 140 || hs < 85) ? Font.SIZE_SMALL : fSz;
            int bossFH = bossFs == Font.SIZE_SMALL ? 9 : (bossFs == Font.SIZE_LARGE ? 13 : 11);
            setFs(g, bossFs);
            int barW = Math.min(sw - 10, Math.max(76, (sw * 76) / 100));
            int barX = (sw - barW) / 2, barH = Math.max(5, (7 * hs + 50) / 100);
            str(g, C_BLK, dTitle, cx + 1, topY + 1, THC);
            str(g, dragonHealing ? 0xFFF3B5FF : 0xFFE6C6FF, dTitle, cx, topY, THC);
            topY += bossFH + 2;
            int innerW = Math.max(1, barW - 2), fillW = Math.max(0, Math.min(innerW, (shownHp * innerW) / dragonMaxHp));
            fill(g, C_BLK, barX, topY, barW, barH);
            fill(g, 0xFF281036, barX + 1, topY + 1, innerW, Math.max(1, barH - 2));
            if (fillW > 0) {
                fill(g, 0xFF9C27B0, barX + 1, topY + 1, fillW, Math.max(1, barH - 2));
                if (barH >= 5) fill(g, 0xFFCE93D8, barX + 1, topY + 1, fillW, 1);
            }
            rect(g, dragonHealing ? 0xFFE040FB : 0xFF6A1B9A, barX, topY, barW - 1, barH - 1);
            topY += barH + 3;
            setFs(g, fSz);
        }

        if (showFps) {
            String fStr = "FPS: " + fps;
            int fpsH = Math.max(fH + 2, (14 * hs + 50) / 100);
            int fpsW = Math.min(sw - mX * 2, Math.max((54 * hs + 50) / 100, fStr.length() * cW + 6));
            fill(g, C_BLK, mX, topY, fpsW, fpsH);
            str(g, 0xFF00FF00, fStr, mX + 3, topY + (fpsH - fH) / 2, TL);
            topY += fpsH + 2;
        }
        drawScreenMsg(g, sw, sh, topY, hs);

        int gap = Math.max(1, (2 * hs + 50) / 100), sSz = Math.max(10, (22 * hs + 50) / 100);
        if (5 * sSz + 4 * gap > sw - 4) { gap = 1; sSz = Math.max(10, (sw - 6) / 5); }
        int iSz = Math.min(sSz - 2, Math.max(8, (sSz * 16 + 11) / 22));
        int totW = 5 * sSz + 4 * gap, sX = (sw - totW) / 2, sY = sh - sSz - Math.max(2, (4 * hs + 50) / 100);
        int barY = sY;

        if (!isCreative) {
            int stH = Math.max(4, (7 * hs + 50) / 100), bW = Math.min(Math.max(20, (54 * hs + 50) / 100), (totW - 2) / 2);
            barY = sY - stH - Math.max(1, (2 * hs + 50) / 100);
            fill(g, C_BLK, sX, barY, bW, stH);
            g.fillRect(sX + totW - bW, barY, bW, stH);
            fill(g, 0xFFE53935, sX + 1, barY + 1, (hp * (bW - 2)) / 20, stH - 2);
            fill(g, 0xFFFB8C00, sX + totW - bW + 1, barY + 1, (hunger * (bW - 2)) / 20, stH - 2);
            barY -= 2;
        }

        int hi = 25 + selectedSlot, ci = invItem[hi], cc = invCount[hi];
        String info = ((ci > 0 && cc > 0) ? (getItemName(ci) + " x" + cc) : tr("Пусто", "Empty"))
            + (crouching ? tr(" [Присед]", " [Sneak]") : "");
        int iX = Math.max(2, (4 * hs + 50) / 100), iH = Math.max(fH + 3, (16 * hs + 50) / 100);
        int iW = Math.min(sw - iX * 2, Math.max((80 * hs + 50) / 100, info.length() * cW + 10));
        int iY = barY - iH - 2;
        fill(g, C_BLK, iX, iY, iW, iH);
        str(g, C_WHT, info, iX + 3, iY + (iH - fH) / 2, TL);

        for (int i = 0; i < 5; i++) {
            int sx = sX + i * (sSz + gap), idx = 25 + i;
            fill(g, C_SLT, sx, sY, sSz, sSz);
            if (invItem[idx] > 0 && invCount[idx] > 0) {
                Image ic = renderer.getScaledIcon(invItem[idx], iSz);
                if (ic != null) g.drawImage(ic, sx + (sSz - iSz) / 2, sY + (sSz - iSz) / 2, TL);
            }
            drawSlotBorder(g, sx, sY, sSz, i == selectedSlot ? C_WHT : C_GRY, i == selectedSlot && sSz >= 12);
        }
        g.setFont(Font.getDefaultFont());
    }

    public static void drawDualBar(Graphics g, int sw, int sh,
                                   int[] invItem, int[] invCount, int activeMenuSlot, Renderer3D renderer) {
        int slotSize = 20, startX = (sw - (5 * slotSize + 8)) / 2, topY = sh - slotSize * 2 - 8;
        for (int r = 0; r < 2; r++) {
            int ry = topY + r * (slotSize + 2);
            for (int c = 0; c < 5; c++) {
                int slot10 = r * 5 + c, idx = 20 + slot10;
                drawCell(g, startX + c * (slotSize + 2), ry, slotSize,
                         invItem[idx], invCount[idx], renderer, slot10 == activeMenuSlot, false, r == 0);
            }
        }
    }

    public static void drawCell(Graphics g, int sx, int sy, int size,
                                int item, int count, Renderer3D renderer,
                                boolean selected, boolean held, boolean pocketHighlight) {
        fill(g, held ? 0xFF4E342E : (pocketHighlight ? 0xFF1E323D : C_SLT), sx, sy, size, size);
        if (item > 0 && count > 0) {
            Image ic = renderer.getIcon(item);
            if (ic != null) {
                int off = (size - 16) / 2;
                g.drawImage(ic, sx + off, sy + off, TL);
            }
        }
        drawSlotBorder(g, sx, sy, size, selected ? C_WHT : (pocketHighlight ? 0xFF4FC3F7 : C_GRY), selected);
    }

    private static void drawLabelAndDual(Graphics g, int sw, int sh, String label,
                                         int[] invItem, int[] invCount, int activeMenuSlot, Renderer3D renderer) {
        str(g, C_WHT, label, sw / 2, sh - 64, THC);
        drawDualBar(g, sw, sh, invItem, invCount, activeMenuSlot, renderer);
    }

    public static void drawMenu(Graphics g, int sw, int sh, int menuIdx) {
        clearBg(g, sw, sh, "MYCRAFT v1.3b");
        String[] items = { tr("Играть", "Play"), tr("Настройки", "Settings"), tr("Выйти", "Quit") };
        int startY = Math.max(45, (sh - items.length * 28) / 2);
        for (int i = 0; i < items.length; i++) drawBtn(g, sw, items[i], startY + i * 28, menuIdx == i);
    }

    public static void drawDead(Graphics g, int sw, int sh) {
        fill(g, 0xFF3B0A0A, 0, 0, sw, sh);
        str(g, C_WHT, tr("ВЫ ПОГИБЛИ!", "YOU DIED!"), sw / 2, sh / 2 - 36, THC);
        drawBtn(g, sw, tr("Возродиться [OK / 5]", "Respawn [OK / 5]"), sh / 2 - 6, true);
    }

    public static void drawSettings(Graphics g, int sw, int sh, boolean soundOn, boolean showFps,
                                    int resScale, int hudSize, int texDist, int lodDist, boolean camTapMode,
                                    boolean cheats, boolean inGame, int idx) {
        clearBg(g, sw, sh, tr("НАСТРОЙКИ", "SETTINGS"));
        setFs(g, Font.SIZE_SMALL);
        boolean sc = inGame && cheats;
        int n = (sc ? 10 : 9) + (SoundManager.ENABLE_SOUND ? 1 : 0);
        String[] l = new String[n];
        int k = 0;
        String on = tr("ВКЛ", "ON"), off = tr("ВЫКЛ", "OFF");
        if (SoundManager.ENABLE_SOUND) l[k++] = tr("Звук: ", "Sound: ") + (soundOn ? on : off);
        l[k++] = tr("Показ FPS: ", "Show FPS: ") + (showFps ? on : off);
        l[k++] = tr("Разрешение: ", "Resolution: ") + resScale + "%";
        l[k++] = tr("Чересстрочный: ", "Interlace: ") + (Renderer3D.interlace ? on : off);
        l[k++] = tr("Размер HUD: ", "HUD Size: ") + hudSize + "% [OK]";
        l[k++] = tr("Текстуры: ", "Textures: ") + texDist + " [OK]";
        l[k++] = tr("ЛОДы: ", "LODs: ") + lodDist + " [OK]";
        l[k++] = tr("Камера: ", "Camera: ") + (camTapMode ? tr("Тыканье", "Tap") : tr("Зажатие", "Hold"));
        l[k++] = tr("Читы: ", "Cheats: ") + (cheats ? on : off);
        if (sc) l[k++] = tr("Меню читов", "Cheats Menu");
        l[k++] = tr("Назад", "Back");
        int step = sh >= 235 ? 20 : (sh >= 210 ? 18 : 17);
        int maxVis = Math.max(1, (sh - 28) / step);
        int scr = Math.max(0, Math.min(n - maxVis, idx - maxVis + 1));
        int h = sh >= 235 ? 21 : (sh >= 210 ? 17 : 15);
        for (int i = scr; i < n && i < scr + maxVis; i++) {
            drawBtnBox(g, 12, 24 + (i - scr) * step, sw - 24, h, l[i], 18, h > 16 ? 3 : 1, idx == i, TL);
        }
        g.setFont(Font.getDefaultFont());
    }

    public static void drawCheatsMenu(Graphics g, int sw, int sh, int worldTime, boolean isCreative, int idx) {
        clearBg(g, sw, sh, tr("МЕНЮ ЧИТОВ", "CHEATS MENU"));
        drawBtn(g, sw, tr("Время (0-24000): ", "Time (0-24000): ") + worldTime + " [OK]", 45, idx == 0);
        drawBtn(g, sw, tr("Режим: ", "Mode: ") + (isCreative ? tr("Творческий", "Creative") : tr("Выживание", "Survival")), 73, idx == 1);
        drawBtn(g, sw, "gamerule", 101, idx == 2);
        drawBtn(g, sw, tr("Назад", "Back"), 129, idx == 3);
    }

    public static void drawGamerulesMenu(Graphics g, int sw, int sh, int maxEntities, boolean keepInventory, int idx) {
        clearBg(g, sw, sh, "GAMERULE");
        setFs(g, Font.SIZE_SMALL);
        drawBtn(g, sw, tr("Сущности (2-256): ", "Entities (2-256): ") + maxEntities + " [OK]", 45, idx == 0);
        drawBtn(g, sw, "keepinventory: " + (keepInventory ? tr("ВКЛ", "ON") : tr("ВЫКЛ", "OFF")), 73, idx == 1);
        drawBtn(g, sw, tr("Назад", "Back"), 101, idx == 2);
        g.setFont(Font.getDefaultFont());
    }

    public static void drawWorlds(Graphics g, int sw, int sh, Vector worlds, int idx) {
        clearBg(g, sw, sh, tr("СПИСОК МИРОВ", "WORLDS"));
        drawBtn(g, sw, tr("+ Создать мир", "+ Create World"), 38, idx == 0);
        for (int i = 0; i < worlds.size(); i++) drawBtn(g, sw, (String) worlds.elementAt(i), 64 + i * 25, idx == i + 1);
        g.drawString(tr("* - Удалить | # - Назад", "* - Delete | # - Back"), 6, sh - 18, TL);
    }

    public static void drawDeleteConfirm(Graphics g, int sw, int sh, String worldName) {
        clearBg(g, sw, sh, tr("УДАЛЕНИЕ МИРА", "DELETE WORLD"));
        g.drawString(tr("Удалить мир:", "Delete world:"), sw / 2, 55, THC);
        g.drawString("\"" + worldName + "\"?", sw / 2, 75, THC);
        drawBtn(g, sw, tr("OK / 5 — Удалить", "OK / 5 — Delete"), 105, true);
        drawBtn(g, sw, tr("# — Отмена", "# — Cancel"), 133, false);
    }

    public static void drawCreate(Graphics g, int sw, int sh, String name, int wSize, int tpl,
                                  boolean creative, String pat, int idx) {
        clearBg(g, sw, sh, tr("НОВЫЙ МИР", "NEW WORLD"));
        drawBtn(g, sw, tr("Имя: ", "Name: ") + name + " [OK]", 32, idx == 0);
        drawBtn(g, sw, tr("Размер: ", "Size: ") + wSize + "x" + wSize + " [OK]", 56, idx == 1);
        String tName = tpl == 0 ? tr("Обычный", "Normal") : (tpl == 1 ? tr("Плоский", "Flat") : tr("Кастом", "Custom"));
        drawBtn(g, sw, tr("Шаблон: ", "Template: ") + tName, 80, idx == 2);
        drawBtn(g, sw, tr("Режим: ", "Mode: ") + (creative ? tr("Творческий", "Creative") : tr("Выживание", "Survival")), 104, idx == 3);
        drawBtn(g, sw, tr("Слои: ", "Layers: ") + (tpl == 2 ? (pat + " [OK]") : tr("[неактивно]", "[inactive]")), 128, idx == 4);
        drawBtn(g, sw, tr("СОЗДАТЬ И ИГРАТЬ", "CREATE & PLAY"), 154, idx == 5);
        g.drawString(tr("OK/5 - выбрать | # - назад", "OK/5 - select | # - back"), 6, sh - 18, TL);
    }

    public static void drawPause(Graphics g, int sw, int sh, int idx) {
        clearBg(g, sw, sh, tr("ПАУЗА", "PAUSE"));
        drawBtn(g, sw, tr("Продолжить", "Resume"), 45, idx == 0);
        drawBtn(g, sw, tr("Настройки", "Settings"), 73, idx == 1);
        drawBtn(g, sw, tr("Выйти в меню", "Main Menu"), 101, idx == 2);
    }

    public static void drawInv(Graphics g, int sw, int sh, boolean isCreative, int tab, int cursor, int heldSlot,
                               int dropHoldTicks, int dropHoldMax,
                               int[] invItem, int[] invCount, int[] armorItem, int activeMenuSlot,
                               int[] craftItem, int[] craftCount, int craftOutItem, int craftOutCount,
                               Renderer3D renderer) {
        fill(g, C_BG, 0, 0, sw, sh);

        setFs(g, Font.SIZE_SMALL);
        String[] tabs = isCreative
            ? new String[]{ tr("Сумка", "Bag"), tr("Блоки", "Block"), tr("Вещи", "Item"), tr("Крафт", "Craft"), tr("Броня", "Armor") }
            : new String[]{ tr("Сумка", "Bag"), tr("Крафт", "Craft"), tr("Броня", "Armor") };
        int tabCount = tabs.length, tabW = (sw - 8) / tabCount;
        for (int t = 0; t < tabCount; t++) {
            int tx = 4 + t * tabW;
            drawBtnBox(g, tx, 4, tabW - 2, 18, tabs[t], tx + (tabW - 2) / 2, 2, t == tab, THC);
        }
        g.setFont(Font.getDefaultFont());

        int effTab = isCreative ? tab : (tab == 0 ? 0 : (tab == 1 ? 3 : 4));
        String label = "";
        int cell = 20;

        if (effTab == 0) {
            int startX = (sw - (5 * cell + 8)) / 2, startY = 25;
            for (int r = 0; r < 6; r++) {
                int ry = startY + r * (cell + 1) + (r == 5 ? 5 : 0);
                for (int c = 0; c < 5; c++) {
                    int idx = r * 5 + c;
                    drawCell(g, startX + c * (cell + 2), ry, cell,
                             invItem[idx], invCount[idx], renderer, cursor == idx, heldSlot == idx, r == 4);
                }
            }
            if (isCreative) {
                int tx = startX + 5 * (cell + 2) + 3, ty = startY + 5 * (cell + 1) + 5;
                fill(g, 0xFF6D1B1B, tx, ty, cell, cell);
                drawSlotBorder(g, tx, ty, cell, cursor == 30 ? C_WHT : 0xFFE57373, cursor == 30);
                str(g, C_WHT, "X", tx + cell / 2, ty + 3, THC);
            }

            if (cursor < 30 && dropHoldTicks > 0 && invItem[cursor] > 0) {
                int curR = cursor / 5, sx = startX + (cursor % 5) * (cell + 2);
                int ry = startY + curR * (cell + 1) + (curR == 5 ? 5 : 0);
                int fillH = Math.min(cell - 2, (dropHoldTicks * (cell - 2)) / dropHoldMax);
                rect(g, C_WHT, sx + cell + 1, ry, 4, cell - 1);
                fill(g, C_BLK, sx + cell + 2, ry + 1, 3, cell - 2);
                fill(g, 0xFFFF3D00, sx + cell + 2, ry + 1 + ((cell - 2) - fillH), 3, fillH);
            }

            setFs(g, Font.SIZE_SMALL);
            if (cursor == 30 && isCreative) {
                label = heldSlot != -1 ? tr("OK — удалить предмет", "OK — delete item")
                                       : tr("Корзина (перенеси сюда)", "Trash (move here)");
            } else {
                int it = invItem[cursor];
                label = (it > 0 && invCount[cursor] > 0)
                    ? (getItemName(it) + " x" + invCount[cursor] + tr(" [держ.OK]", " [hold OK]"))
                    : tr("Пустой слот", "Empty slot");
            }
            str(g, C_WHT, label, sw / 2, sh - 16, THC);
            g.setFont(Font.getDefaultFont());
            return;
        } else if (effTab == 1 || effTab == 2) {
            int[] arr = effTab == 1 ? CREATIVE_BLOCKS : CREATIVE_ITEMS;
            int cSmall = 16, startX = (sw - (10 * cSmall + 9)) / 2, startY = effTab == 1 ? 26 : 25;
            for (int i = 0; i < arr.length; i++) {
                drawCell(g, startX + (i % 10) * (cSmall + 1), startY + (i / 10) * (cSmall + 1), cSmall,
                         arr[i], 64, renderer, cursor == i, false, false);
            }
            label = getItemName(arr[cursor]) + " [OK]";
        } else if (effTab == 3) {
            int startX = sw / 2 - 46, startY = 28;
            for (int i = 0; i < 4; i++) {
                drawCell(g, startX + (i % 2) * (cell + 2), startY + (i / 2) * (cell + 2), cell,
                         craftItem[i], craftCount[i], renderer, cursor == i, false, false);
            }
            str(g, C_WHT, "->", startX + 48, startY + 13, TL);
            drawCell(g, startX + 66, startY + 10, cell + 2,
                     craftOutItem, craftOutCount, renderer, cursor == 4, false, false);
            label = cursor < 4
                ? (craftItem[cursor] > 0 ? (getItemName(craftItem[cursor]) + " x" + craftCount[cursor]) : tr("Сетка 2x2 [OK]", "2x2 Grid [OK]"))
                : (craftOutItem > 0 ? (getItemName(craftOutItem) + " x" + craftOutCount) : tr("Рецепты 2x2", "2x2 Recipes"));
        } else {
            int startX = sw / 2 - 44, startY = 25;
            for (int r = 0; r < 4; r++) {
                drawCell(g, startX, startY + r * (cell - 1), cell - 2, armorItem[r], 1, renderer, cursor == r, false, false);
            }
            int boxX = startX + 30;
            box(g, 0xFF111111, C_GRY, boxX, startY, 54, 74);
            if (renderer.playerSprite != null) g.drawImage(renderer.playerSprite, boxX + 27, startY + 37, Graphics.HCENTER | Graphics.VCENTER);
            String[] armorNames = { tr("Шлем", "Helmet"), tr("Нагрудник", "Chest"), tr("Поножи", "Legs"), tr("Ботинки", "Boots") };
            label = armorNames[cursor] + ": " + getItemName(armorItem[cursor]);
        }
        drawLabelAndDual(g, sw, sh, label, invItem, invCount, activeMenuSlot, renderer);
    }

    public static void drawChest(Graphics g, int sw, int sh, int cursor,
                                 int[] chestItem, int[] chestCount,
                                 int[] invItem, int[] invCount, int activeMenuSlot, Renderer3D renderer) {
        clearBg(g, sw, sh, tr("СУНДУК (5x7)", "CHEST (5x7)"));
        int cell = 17, startX = (sw - (7 * cell + 12)) / 2;
        for (int i = 0; i < 35; i++) {
            drawCell(g, startX + (i % 7) * (cell + 2), 25 + (i / 7) * (cell + 1), cell,
                     chestItem[i], chestCount[i], renderer, cursor == i, false, false);
        }
        int it = chestItem[cursor];
        drawLabelAndDual(g, sw, sh, (it > 0 && chestCount[cursor] > 0) ? (getItemName(it) + " x" + chestCount[cursor]) : tr("Пусто [OK]", "Empty [OK]"),
                         invItem, invCount, activeMenuSlot, renderer);
    }

    public static void drawWorkbench(Graphics g, int sw, int sh, int cursor,
                                     int[] wbItem, int[] wbCount, int wbOutItem, int wbOutCount,
                                     int[] invItem, int[] invCount, int activeMenuSlot, Renderer3D renderer) {
        clearBg(g, sw, sh, tr("ВЕРСТАК (3x3)", "CRAFTING (3x3)"));
        int cell = 18, startX = sw / 2 - 50, startY = 26;
        for (int i = 0; i < 9; i++) {
            drawCell(g, startX + (i % 3) * (cell + 2), startY + (i / 3) * (cell + 2), cell,
                     wbItem[i], wbCount[i], renderer, cursor == i, false, false);
        }
        str(g, C_WHT, "->", startX + 62, startY + 21, TL);
        drawCell(g, startX + 80, startY + 18, cell + 3, wbOutItem, wbOutCount, renderer, cursor == 9, false, false);

        String label = cursor < 9
            ? (wbItem[cursor] > 0 ? (getItemName(wbItem[cursor]) + " x" + wbCount[cursor]) : tr("Ячейка (OK)", "Slot (OK)"))
            : (wbOutItem > 0 ? (tr("Забрать: ", "Take: ") + getItemName(wbOutItem) + " x" + wbOutCount) : tr("Пусто", "Empty"));
        drawLabelAndDual(g, sw, sh, label, invItem, invCount, activeMenuSlot, renderer);
    }

    public static void drawFurnace(Graphics g, int sw, int sh, int cursor,
                                   int inItem, int inCount, int fuelItem, int fuelCount,
                                   int outItem, int outCount, int burnTicks, int burnMax,
                                   int cookTicks, int cookMax,
                                   int[] invItem, int[] invCount, int activeMenuSlot, Renderer3D renderer) {
        clearBg(g, sw, sh, tr("ПЕЧКА", "FURNACE"));
        int cell = 20, cx = sw / 2 - 36;
        drawCell(g, cx, 26, cell, inItem, inCount, renderer, cursor == 0, false, false);

        fill(g, C_BTN, cx + 3, 49, 14, 8);
        if (burnTicks > 0 && burnMax > 0) {
            int fh = (burnTicks * 8) / burnMax;
            fill(g, 0xFFFF6D00, cx + 3, 49 + (8 - fh), 14, fh);
        }
        drawCell(g, cx, 60, cell, fuelItem, fuelCount, renderer, cursor == 1, false, false);

        fill(g, C_BTN, cx + 28, 46, 26, 8);
        if (cookTicks > 0 && cookMax > 0) {
            fill(g, C_GRN, cx + 28, 46, (cookTicks * 26) / cookMax, 8);
        }
        drawCell(g, cx + 60, 40, cell + 2, outItem, outCount, renderer, cursor == 2, false, false);

        String emptyStr = tr("Пусто", "Empty");
        String label = cursor == 0
            ? (tr("Сырьё: ", "Input: ") + (inItem > 0 ? getItemName(inItem) + " x" + inCount : emptyStr))
            : (cursor == 1 ? (tr("Топливо: ", "Fuel: ") + (fuelItem > 0 ? getItemName(fuelItem) + " x" + fuelCount : emptyStr))
                           : (tr("Выход: ", "Output: ") + (outItem > 0 ? getItemName(outItem) + " x" + outCount : emptyStr)));
        drawLabelAndDual(g, sw, sh, label, invItem, invCount, activeMenuSlot, renderer);
    }

    public static void drawChat(Graphics g, int sw, int sh, MenuUI chat) {
        clearBg(g, sw, sh, tr("ЧАТ И КОМАНДЫ", "CHAT & COMMANDS"));
        int y = 34;
        for (int i = 0; i < chat.chatLog.size(); i++) {
            str(g, 0xFFCCCCCC, (String) chat.chatLog.elementAt(i), 8, y, TL);
            y += 14;
        }
        Vector sugs = chat.getChatSuggestions();
        if (sugs.size() > 0) {
            int sy = sh - 68, show = Math.min(3, sugs.size());
            for (int i = 0; i < show; i++) {
                int idx = (chat.chatSugIdx + i) % sugs.size();
                int rowY = sy - (show - 1 - i) * 15;
                fill(g, i == 0 ? C_SEL : 0xFF2A2A2A, 8, rowY, sw - 16, 14);
                str(g, C_WHT, (String) sugs.elementAt(idx), 12, rowY + 1, TL);
            }
        }
        box(g, C_BTN, C_WHT, 8, sh - 44, sw - 16, 20);
        g.drawString(chat.chatDraft.length() > 0 ? chat.chatDraft : tr("[OK — открыть клавиатуру]", "[OK — open keyboard]"), 12, sh - 40, TL);
        g.drawString(tr("R - вставка | 5 - отправка | # - выход", "R - paste | 5 - send | # - close"), 6, sh - 18, TL);
    }

    private static void clearBg(Graphics g, int sw, int sh, String title) {
        if (bgTile != null) {
            int tw = bgTile.getWidth(), th = bgTile.getHeight();
            for (int y = 0; y < sh; y += th)
                for (int x = 0; x < sw; x += tw)
                    g.drawImage(bgTile, x, y, TL);
        } else {
            fill(g, C_BG, 0, 0, sw, sh);
        }
        str(g, C_BLK, title, sw / 2 + 1, 13, THC);
        str(g, C_WHT, title, sw / 2, 12, THC);
    }

    private static void drawBtnBox(Graphics g, int x, int y, int w, int h, String text, int tx, int tyOff, boolean sel, int anchor) {
        box(g, sel ? C_SEL : C_BTN, C_WHT, x, y, w, h);
        g.drawString(text, tx, y + tyOff, anchor);
    }

    private static void drawBtn(Graphics g, int sw, String text, int y, boolean sel) {
        drawBtnBox(g, 12, y, sw - 24, 21, text, 18, 3, sel, TL);
    }

    public static void applyMsgLanguage() {
        MSG_CHEATS_DISABLED = tr("Читы выключены в настройках!", "Cheats are disabled in settings!");
        MSG_USAGE_GM = tr("Исп: /gm <0|1|s|c>", "Use: /gm <0|1|s|c>");
        MSG_MODE_SURVIVAL = tr("Режим: Выживание", "Mode: Survival");
        MSG_MODE_CREATIVE = tr("Режим: Творческий", "Mode: Creative");
        MSG_UNKNOWN_MODE = tr("Неизвестный режим: ", "Unknown mode: ");
        MSG_TIME_SET = tr("Время установлено: ", "Time set: ");
        MSG_ERR_TIME = tr("Ошибка числа времени", "Invalid time number");
        MSG_USAGE_TIME = tr("Исп: /time set <0-24000>", "Use: /time set <0-24000>");
        MSG_USAGE_GIVE = tr("Исп: /give <блок> [кол-во]", "Use: /give <item> [count]");
        MSG_UNKNOWN_BLOCK = tr("Неизвестный блок: ", "Unknown item: ");
        MSG_GIVEN = tr("Выдано: ", "Given: ");
        MSG_USAGE_GAMERULE = tr("Исп: /gamerule <entitycount|keepinventory> <знач>", "Use: /gamerule <entitycount|keepinventory> <val>");
        MSG_USAGE_ENTITYCOUNT = tr("Исп: /gamerule entitycount <2-256>", "Use: /gamerule entitycount <2-256>");
        MSG_USAGE_KEEPINVENTORY = tr("Исп: /gamerule keepinventory <true|false>", "Use: /gamerule keepinventory <true|false>");
        MSG_ERR_RANGE_2_256 = tr("Значение: от 2 до 256!", "Value: from 2 to 256!");
        MSG_ERR_NUM_2_256 = tr("Ошибка числа (2-256)", "Invalid number (2-256)");
        MSG_UNKNOWN_RULE = tr("Неизвестное правило: ", "Unknown rule: ");
        MSG_UNKNOWN_CMD = tr("Неизвестная команда: ", "Unknown command: ");
        MSG_PLAYER_PREFIX = tr("<Игрок> ", "<Player> ");
        MSG_ENTITY_LIMIT = tr("Лимит сущностей: ", "Entity limit: ");
        MSG_ARROW_LIMIT = tr("Лимит стрел: ", "Arrow limit: ");
        MSG_NO_ARROWS = tr("Нет стрел!", "No arrows!");
        MSG_SPAWNER_SET = tr("Спавнер обновлён", "Spawner updated");
        MSG_PORTAL_LIT = tr("Портал в Ад зажжён!", "Nether portal lit!");
        MSG_ENTER_NETHER = tr("Вы попали в Ад!", "Entered the Nether!");
        MSG_ENTER_END = tr("Вы попали в Энд!", "Entered the End!");
        MSG_ENTER_OVERWORLD = tr("Вы вернулись в обычный мир", "Returned to Overworld");
        MSG_USAGE_SUMMON = tr("Исп: /summon <моб> [кол-во]", "Use: /summon <mob> [count]");
        MSG_UNKNOWN_MOB = tr("Неизвестный моб: ", "Unknown mob: ");
        MSG_SUMMONED = tr("Заспавнено: ", "Summoned: ");
        MSG_CRYSTAL_NEED_BASE = tr("Нужен обсидиан или бедрок!", "Needs obsidian or bedrock!");
        MSG_DRAGON_DEFEATED = tr("Дракон Края повержен!", "Ender Dragon defeated!");
        MSG_END_EYE_INSERTED = tr("Око Края вставлено", "Eye of Ender placed");
        MSG_END_PORTAL_LIT = tr("Портал в Энд активирован!", "End portal activated!");
        MSG_END_FRAME_NOT_FOUND = tr("Рамка портала не найдена!", "Portal frame not found!");
    }

    public static String entityLimit(int max) { return MSG_ENTITY_LIMIT + max; }
    public static String arrowLimit(int max) { return MSG_ARROW_LIMIT + max; }
    public static String playerChat(String text) { return MSG_PLAYER_PREFIX + text; }
    public static String unknownMode(String mode) { return MSG_UNKNOWN_MODE + mode; }
    public static String timeSet(int time) { return MSG_TIME_SET + time; }
    public static String unknownBlock(String name) { return MSG_UNKNOWN_BLOCK + name; }
    public static String given(String name, int amount) { return MSG_GIVEN + name + " x" + amount; }
    public static String entityCountSet(int value) { return "entitycount = " + value; }
    public static String keepInventorySet(boolean value) { return "keepinventory = " + value; }
    public static String unknownRule(String rule) { return MSG_UNKNOWN_RULE + rule; }
    public static String unknownCommand(String cmd) { return MSG_UNKNOWN_CMD + cmd; }
    public static String unknownMob(String mob) { return MSG_UNKNOWN_MOB + mob; }
    public static String summoned(String mob, int amount) { return MSG_SUMMONED + mob + " x" + amount; }
    public static String summonedLimited(String mob, int amount, int limit) { return mob + " x" + amount + tr(" (лимит ", " (limit ") + limit + ")"; }

    public static void showMsg(String text) {
        if (text == null || text.length() == 0) return;
        long now = System.currentTimeMillis();
        pruneExpiredMsg(now);
        for (int i = 0; i < msgCount; i++) {
            if (msgTexts[i].equals(text)) { msgExpireTimes[i] = now + MSG_DURATION_MS; return; }
        }
        if (msgCount >= MSG_MAX_MESSAGES) {
            for (int i = 1; i < MSG_MAX_MESSAGES; i++) {
                msgTexts[i - 1] = msgTexts[i];
                msgExpireTimes[i - 1] = msgExpireTimes[i];
            }
            msgCount = MSG_MAX_MESSAGES - 1;
        }
        msgTexts[msgCount] = text;
        msgExpireTimes[msgCount] = now + MSG_DURATION_MS;
        msgCount++;
    }

    public static void clearMsg() {
        for (int i = 0; i < MSG_MAX_MESSAGES; i++) { msgTexts[i] = null; msgExpireTimes[i] = 0L; }
        msgCount = 0;
    }

    public static boolean hasActiveMsg() {
        pruneExpiredMsg(System.currentTimeMillis());
        return msgCount > 0;
    }

    private static void pruneExpiredMsg(long now) {
        int write = 0;
        for (int read = 0; read < msgCount; read++) {
            if (msgTexts[read] != null && now < msgExpireTimes[read]) {
                msgTexts[write] = msgTexts[read];
                msgExpireTimes[write] = msgExpireTimes[read];
                write++;
            }
        }
        for (int i = write; i < msgCount; i++) { msgTexts[i] = null; msgExpireTimes[i] = 0L; }
        msgCount = write;
    }

    public static void drawScreenMsg(Graphics g, int sw, int sh, int startY, int hs) {
        pruneExpiredMsg(System.currentTimeMillis());
        if (msgCount == 0) return;
        int fSz = (sw <= 176 || hs < 85) ? Font.SIZE_SMALL : (hs >= 145 ? Font.SIZE_LARGE : Font.SIZE_MEDIUM);
        int lineH = Math.max(10, ((fSz == Font.SIZE_SMALL ? 12 : (fSz == Font.SIZE_LARGE ? 16 : 14)) * hs + 50) / 100);
        int charW = fSz == Font.SIZE_SMALL ? 5 : (fSz == Font.SIZE_LARGE ? 7 : 6);
        int padX = Math.max(2, (3 * hs + 50) / 100);
        setFs(g, fSz);
        int y = startY, maxW = sw - padX * 2;
        for (int i = 0; i < msgCount; i++) {
            String msg = msgTexts[i];
            int boxW = Math.min(maxW, Math.max(24, msg.length() * charW + padX * 2 + 2));
            fill(g, C_BLK, padX, y, boxW, lineH);
            rect(g, C_BTN, padX, y, boxW - 1, lineH - 1);
            str(g, C_WHT, msg, padX * 2, y + 1, TL);
            y += lineH + Math.max(1, (2 * hs + 50) / 100);
        }
        g.setFont(Font.getDefaultFont());
    }

    public void addChatMsg(String msg) {
        chatLog.addElement(msg);
        if (chatLog.size() > 6) chatLog.removeElementAt(0);
        showMsg(msg);
    }

    public Vector getChatSuggestions() {
        Vector res = new Vector();
        if (!chatDraft.startsWith("/")) return res;
        String low = chatDraft.toLowerCase();
        String[] cmds = WorldGen.splitChar(CHAT_NON_GIVE, ';');
        for (int i = 0; i < cmds.length; i++) if (cmds[i].startsWith(low)) res.addElement(cmds[i]);
        String tbl = WorldGen.ITEM_TABLE;
        int len = tbl.length(), start = 0;
        while (start < len) {
            int eq = tbl.indexOf('=', start);
            int end = tbl.indexOf(';', eq + 1);
            if (end == -1) end = len;
            char first = tbl.charAt(start);
            if (first != '*') {
                boolean single = (first == '!');
                String cand = "/give " + tbl.substring(single ? start + 1 : start, eq) + (single ? " 1" : " 64");
                if (cand.startsWith(low)) res.addElement(cand);
            }
            start = end + 1;
        }
        return res;
    }

    public void insertChatSuggestion() {
        Vector list = getChatSuggestions();
        if (list.size() == 0) return;
        if (chatSugIdx >= list.size()) chatSugIdx = 0;
        String chosen = (String) list.elementAt(chatSugIdx);
        int nextSpace = chosen.indexOf(' ', chatDraft.length());
        chatDraft = nextSpace != -1 ? chosen.substring(0, nextSpace + 1) : chosen;
        chatSugIdx = 0;
    }

    public void submitChat(GameCanvas game) {
        String text = chatDraft.trim();
        chatDraft = "";
        chatSugIdx = 0;
        if (text.length() == 0) return;
        if (!text.startsWith("/")) { addChatMsg(playerChat(text)); return; }
        if (!game.cheatsEnabled) { addChatMsg(MSG_CHEATS_DISABLED); return; }

        Vector args = splitChatSpaces(text);
        String cmd = ((String) args.elementAt(0)).toLowerCase();

        if (cmd.equals("/gm")) {
            if (args.size() < 2) { addChatMsg(MSG_USAGE_GM); return; }
            String m = ((String) args.elementAt(1)).toLowerCase();
            if (m.equals("0") || m.equals("s") || m.equals("survival")) { game.setGameMode(false); addChatMsg(MSG_MODE_SURVIVAL); }
            else if (m.equals("1") || m.equals("c") || m.equals("creative")) { game.setGameMode(true); addChatMsg(MSG_MODE_CREATIVE); }
            else addChatMsg(unknownMode(m));
        } else if (cmd.equals("/time")) {
            if (args.size() >= 3 && ((String) args.elementAt(1)).equalsIgnoreCase("set")) {
                try {
                    int t = Integer.parseInt((String) args.elementAt(2));
                    if (t < 0) t = 0;
                    if (t > 24000) t %= 24000;
                    game.worldTime = t;
                    addChatMsg(timeSet(t));
                } catch (Exception e) { addChatMsg(MSG_ERR_TIME); }
            } else addChatMsg(MSG_USAGE_TIME);
        } else if (cmd.equals("/give")) {
            if (args.size() < 2) { addChatMsg(MSG_USAGE_GIVE); return; }
            String bName = ((String) args.elementAt(1)).toLowerCase();
            int id = WorldGen.getItemIdByName(bName);
            if (id == 0) {
                int numId = parseClamped(bName, 1, ITEM_COUNT + 100, 0);
                if ((numId >= 1 && numId < BLOCK_COUNT) || (numId >= 101 && numId - 101 < ITEM_COUNT)) id = numId;
            }
            if (id == 0) { addChatMsg(unknownBlock(bName)); return; }
            int count = args.size() >= 3 ? parseClamped((String) args.elementAt(2), 1, 64, 1) : 1;
            for (int i = 0; i < count; i++) game.addItemToInventory(id);
            addChatMsg(given(bName, count));
        } else if (cmd.equals("/summon")) {
            if (args.size() < 2) { addChatMsg(MSG_USAGE_SUMMON); return; }
            String mobName = ((String) args.elementAt(1)).toLowerCase();
            int mobType = Mob.getMobTypeByName(mobName);
            if (mobType == -1) { addChatMsg(unknownMob(mobName)); return; }
            int count = args.size() >= 3 ? parseClamped((String) args.elementAt(2), 1, 64, 1) : 1;
            int spawned = game.summonMobs(mobType, count);
            addChatMsg(spawned == 0 ? entityLimit(game.maxEntities)
                : (spawned < count ? summonedLimited(mobName, spawned, game.maxEntities) : summoned(mobName, spawned)));
        } else if (cmd.equals("/gamerule")) {
            if (args.size() < 2) { addChatMsg(MSG_USAGE_GAMERULE); return; }
            String rule = ((String) args.elementAt(1)).toLowerCase();
            if (rule.equals("entitycount")) {
                if (args.size() < 3) { addChatMsg(MSG_USAGE_ENTITYCOUNT); return; }
                try {
                    int val = Integer.parseInt((String) args.elementAt(2));
                    if (val < 2 || val > 256) { addChatMsg(MSG_ERR_RANGE_2_256); return; }
                    game.maxEntities = val;
                    game.savePlayerState();
                    addChatMsg(entityCountSet(val));
                } catch (Exception e) { addChatMsg(MSG_ERR_NUM_2_256); }
            } else if (rule.equals("keepinventory")) {
                if (args.size() < 3) { addChatMsg(keepInventorySet(game.keepInventory)); return; }
                String v = ((String) args.elementAt(2)).toLowerCase();
                if (v.equals("true") || v.equals("1") || v.equals("on")) {
                    game.keepInventory = true; game.savePlayerState(); addChatMsg(keepInventorySet(true));
                } else if (v.equals("false") || v.equals("0") || v.equals("off")) {
                    game.keepInventory = false; game.savePlayerState(); addChatMsg(keepInventorySet(false));
                } else addChatMsg(MSG_USAGE_KEEPINVENTORY);
            } else addChatMsg(unknownRule(rule));
        } else addChatMsg(unknownCommand(cmd));
    }

    private Vector splitChatSpaces(String s) {
        Vector v = new Vector();
        int i = 0, len = s.length();
        while (i < len) {
            while (i < len && s.charAt(i) == ' ') i++;
            int j = i;
            while (j < len && s.charAt(j) != ' ') j++;
            if (j > i) v.addElement(s.substring(i, j));
            i = j;
        }
        return v;
    }
}
