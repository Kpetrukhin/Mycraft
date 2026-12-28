import javax.microedition.lcdui.*;
import java.util.Vector;

public class MenuUI {
    public static Image bgTile = null;
    public static final boolean SINGLE_LANG = false; // build script sets true for RUS/ENG-only JAR
    public static final boolean DEFAULT_EN = false;  // build script sets true for ENG, false for RUS
    private static boolean dynLangEn = DEFAULT_EN;

    public static final int BLOCK_COUNT = 70;
    public static final int ITEM_COUNT = 91;

    public static final String[] BLOCK_NAMES = (!SINGLE_LANG || !DEFAULT_EN) ? WorldGen.splitChar(
        "|Трава|Земля|Камень|Дуб|Листва дуба|Берёза|Листва берёзы|Печка|Алмазная руда|Железная руда|" +
        "Угольная руда|Булыжник|Доски|Песок|Деревян. блок|Верстак|Железн. блок|Вода|Сундук|Печка|" +
        "Гравий|Кирпичи|Глина|Алмазн. блок|Сухая пашня|Мокрая пашня|Песчаник|Гладк. песчаник|Бедрок|" +
        "Обсидиан|Незерак|Лава|Печка|Печка|Печка|Печка|Сундук|Сундук|Сундук|Пшеница (1)|Пшеница (2)|" +
        "Пшеница (3)|Пшеница|Огонь|Стекло|Трава|Факел|Кактус|Дверь|Лестница|Портал в Ад|Дверь|" +
        "Незер. кирпичи|Резн. незер. кирпичи|Потреск. незер. кирпичи|Незер. золот. руда|Блок рудн. золота|" +
        "Блок рудн. железа|Незер-кварц. руда|Кварцевый блок|Кварцевая колонна|Кварц. кирпичи|Эндерняк|" +
        "Спавнер мобов|Саженец дуба|Паутина|Рамка портала Энда|Рамка Энда (око)|Портал Энда", '|') : null;

    public static final String[] BLOCK_NAMES_EN = (!SINGLE_LANG || DEFAULT_EN) ? WorldGen.splitChar(
        "|Grass|Dirt|Stone|Oak Log|Oak Leaves|Birch Log|Birch Leaves|Furnace|Diamond Ore|Iron Ore|" +
        "Coal Ore|Cobblestone|Oak Planks|Sand|Birch Planks|Crafting Table|Iron Block|Water|Chest|Furnace|" +
        "Gravel|Bricks|Clay|Diamond Block|Dry Farmland|Wet Farmland|Sandstone|Smooth Sandstone|Bedrock|" +
        "Obsidian|Netherrack|Lava|Furnace|Furnace|Furnace|Furnace|Chest|Chest|Chest|Wheat (1)|Wheat (2)|" +
        "Wheat (3)|Wheat|Fire|Glass|Tall Grass|Torch|Cactus|Door|Ladder|Nether Portal|Door|" +
        "Nether Bricks|Chis. Nether Bricks|Cracked Nether Bricks|Nether Gold Ore|Raw Gold Block|" +
        "Raw Iron Block|Nether Quartz Ore|Quartz Block|Quartz Pillar|Quartz Bricks|End Stone|" +
        "Mob Spawner|Oak Sapling|Cobweb|End Portal Frame|End Frame (Eye)|End Portal", '|') : null;

    public static final int[] CREATIVE_BLOCKS = {
        1, 2, 3, 4, 5, 6, 7, 13, 12, 14, 21, 23, 27, 28,
        8, 16, 19, 17, 24, 22, 30, 31, 18, 32,
        45, 46, 47, 48, 49, 50, 64, 65, 66,
        53, 54, 55, 56, 57, 58, 59, 60, 61, 62, 63,
        67, 68, 69, 29
    };

    public static final String[] ITEM_NAMES = (!SINGLE_LANG || !DEFAULT_EN) ? WorldGen.splitChar(
        "Палка|Яйцо: Курица|Дер. топор|Дер. мотыга|Желез. топор|Ведро воды|Алмаз. поножи|Алмаз. нагрудник|" +
        "Перо|Яйцо: Свинья|Дер. кирка|Дер. лопата|Желез. мотыга|Пустое ведро|Алмаз. меч|Алмаз. ботинки|" +
        "Сырая свинина|Кам. лопата|Кам. топор|Дер. меч|Желез. кирка|Древ. уголь|Алмаз. кирка|Алмаз. лопата|" +
        "Жар. свинина|Кам. меч|Кам. кирка|Кам. мотыга|Желез. лопата|Алмаз|Алмаз. топор|Алмаз. мотыга|" +
        "Сырая курятина|Жар. курятина|Уголь|Желез. слиток|Желез. меч|Яблоко|Гнилая плоть|Комок глины|" +
        "Желез. самородок|Рудное железо|Желез. ботинки|Желез. поножи|Желез. нагрудник|Желез. шлем|Стрела|" +
        "Лук|Хлеб|Пшеница|Семена пшеницы|Огниво|Кремень|Кирпич|Кость|Алмаз. шлем||||Золотой нагрудник||" +
        "Нить|Незер-кварц|Ведро лавы|Золотое яблоко|Золотой шлем||||Золотые поножи|Яйцо: Зомби|" +
        "Яйцо: Скелет|Яйцо: Блейз|Огн. стержень|Огн. порошок|Жемчуг Края|Око Края|Сгусток магмы||" +
        "Золотые ботинки|Золотой меч|Золотая лопата|Золотая кирка|Золотая мотыга|Золотой топор|" +
        "Золотой самородок|Золотой слиток|Рудное золото||Яйцо: Магма-куб|Кристалл Края", '|') : null;

    public static final String[] ITEM_NAMES_EN = (!SINGLE_LANG || DEFAULT_EN) ? WorldGen.splitChar(
        "Stick|Egg: Chicken|Wood Axe|Wood Hoe|Iron Axe|Water Bucket|Diamond Legs|Diamond Chest|" +
        "Feather|Egg: Pig|Wood Pickaxe|Wood Shovel|Iron Hoe|Bucket|Diamond Sword|Diamond Boots|" +
        "Raw Porkchop|Stone Shovel|Stone Axe|Wood Sword|Iron Pickaxe|Charcoal|Diamond Pickaxe|Diamond Shovel|" +
        "Cooked Pork|Stone Sword|Stone Pickaxe|Stone Hoe|Iron Shovel|Diamond|Diamond Axe|Diamond Hoe|" +
        "Raw Chicken|Cooked Chicken|Coal|Iron Ingot|Iron Sword|Apple|Rotten Flesh|Clay Ball|" +
        "Iron Nugget|Raw Iron|Iron Boots|Iron Legs|Iron Chest|Iron Helmet|Arrow|" +
        "Bow|Bread|Wheat|Wheat Seeds|Flint & Steel|Flint|Brick|Bone|Diamond Helmet||||Gold Chest||" +
        "String|Nether Quartz|Lava Bucket|Golden Apple|Gold Helmet||||Gold Legs|Egg: Zombie|" +
        "Egg: Skeleton|Egg: Blaze|Blaze Rod|Blaze Powder|Ender Pearl|Eye of Ender|Magma Cream||" +
        "Gold Boots|Gold Sword|Gold Shovel|Gold Pickaxe|Gold Hoe|Gold Axe|" +
        "Gold Nugget|Gold Ingot|Raw Gold||Egg: Magma Cube|End Crystal", '|') : null;

    // Все 82 уникальных предмета (автоматически из непустых имён)
    public static final int[] CREATIVE_ITEMS = buildCreativeItems(ITEM_NAMES != null ? ITEM_NAMES : ITEM_NAMES_EN);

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

    // Шаблоны и тексты экранных сообщений (инициализируются в applyMsgLanguage)
    public static String MSG_CHEATS_DISABLED;
    public static String MSG_USAGE_GM;
    public static String MSG_MODE_SURVIVAL;
    public static String MSG_MODE_CREATIVE;
    public static String MSG_UNKNOWN_MODE;
    public static String MSG_TIME_SET;
    public static String MSG_ERR_TIME;
    public static String MSG_USAGE_TIME;
    public static String MSG_USAGE_GIVE;
    public static String MSG_UNKNOWN_BLOCK;
    public static String MSG_GIVEN;
    public static String MSG_USAGE_GAMERULE;
    public static String MSG_USAGE_ENTITYCOUNT;
    public static String MSG_USAGE_KEEPINVENTORY;
    public static String MSG_KEEPINVENTORY_SET = "keepinventory = ";
    public static String MSG_ERR_RANGE_2_256;
    public static String MSG_ENTITYCOUNT_SET = "entitycount = ";
    public static String MSG_ERR_NUM_2_256;
    public static String MSG_UNKNOWN_RULE;
    public static String MSG_UNKNOWN_CMD;
    public static String MSG_PLAYER_PREFIX;
    public static String MSG_ENTITY_LIMIT;
    public static String MSG_ARROW_LIMIT;
    public static String MSG_NO_ARROWS;
    public static String MSG_SPAWNER_SET;
    public static String MSG_PORTAL_LIT;
    public static String MSG_ENTER_NETHER;
    public static String MSG_ENTER_END;
    public static String MSG_ENTER_OVERWORLD;
    public static String MSG_USAGE_SUMMON;
    public static String MSG_UNKNOWN_MOB;
    public static String MSG_SUMMONED;
    public static String MSG_CRYSTAL_NEED_BASE;
    public static String MSG_DRAGON_DEFEATED;
    public static String MSG_END_EYE_INSERTED;
    public static String MSG_END_PORTAL_LIT;
    public static String MSG_END_FRAME_NOT_FOUND;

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

    public static boolean isEn() {
        return SINGLE_LANG ? DEFAULT_EN : dynLangEn;
    }

    public static void setLanguage(boolean en) {
        if (SINGLE_LANG) return;
        dynLangEn = en;
        applyMsgLanguage(en);
        try {
            WorldGen.saveSingleRecord("cfg_lang", new byte[]{ (byte) (en ? 1 : 0) });
        } catch (Throwable t) {}
    }

    public static void loadLanguage() {
        if (SINGLE_LANG) {
            applyMsgLanguage(DEFAULT_EN);
            return;
        }
        boolean en = DEFAULT_EN;
        try {
            byte[] rec = WorldGen.loadLatestRecord("cfg_lang");
            if (rec != null && rec.length >= 1) en = (rec[0] != 0);
        } catch (Throwable t) {}
        dynLangEn = en;
        applyMsgLanguage(en);
    }

    public static String getItemName(int id) {
        boolean en = isEn();
        String[] blocks = en ? BLOCK_NAMES_EN : BLOCK_NAMES;
        String[] items = en ? ITEM_NAMES_EN : ITEM_NAMES;
        if (id >= 1 && id < blocks.length) return blocks[id];
        if (id >= 101 && (id - 101) < items.length) return items[id - 101];
        return (en ? "Item #" : "Предмет #") + id;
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
        g.setFont(Font.getFont(Font.FACE_SYSTEM, Font.STYLE_PLAIN, fSz));

        g.setColor(0xFFFFFFFF);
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
            g.setColor(0xFF000000);
            g.fillRect(cx - bw / 2 - 1, by, bw + 2, bh + 2);
            g.setColor(0xFF4CAF50);
            g.fillRect(cx - bw / 2, by + 1, (breakTicks * bw) / breakMax, bh);
        }

        int mX = Math.max(2, (3 * hs + 50) / 100), topY = Math.max(2, (4 * hs + 50) / 100);
        if (dragonHp >= 0 && dragonMaxHp > 0) {
            int shownHp = dragonHp;
            if (shownHp > dragonMaxHp) shownHp = dragonMaxHp;
            String dName = isEn() ? (sw <= 140 ? "Dragon " : "Ender Dragon ")
                                    : (sw <= 140 ? "Дракон " : "Эндер Дракон ");
            String dTitle = dName + shownHp + "/" + dragonMaxHp;
            if (dragonHealing) dTitle = dTitle + " +2";
            int bossFs = (sw <= 140 || hs < 85) ? Font.SIZE_SMALL : fSz;
            int bossFH = bossFs == Font.SIZE_SMALL ? 9 : (bossFs == Font.SIZE_LARGE ? 13 : 11);
            g.setFont(Font.getFont(Font.FACE_SYSTEM, Font.STYLE_PLAIN, bossFs));
            int barW = Math.min(sw - 10, Math.max(76, (sw * 76) / 100));
            int barX = (sw - barW) / 2;
            int barH = Math.max(5, (7 * hs + 50) / 100);
            g.setColor(0xFF000000);
            g.drawString(dTitle, cx + 1, topY + 1, Graphics.TOP | Graphics.HCENTER);
            g.setColor(dragonHealing ? 0xFFF3B5FF : 0xFFE6C6FF);
            g.drawString(dTitle, cx, topY, Graphics.TOP | Graphics.HCENTER);
            topY += bossFH + 2;
            int innerW = Math.max(1, barW - 2);
            int fillW = (shownHp * innerW) / dragonMaxHp;
            if (fillW < 0) fillW = 0;
            if (fillW > innerW) fillW = innerW;
            g.setColor(0xFF000000);
            g.fillRect(barX, topY, barW, barH);
            g.setColor(0xFF281036);
            g.fillRect(barX + 1, topY + 1, innerW, Math.max(1, barH - 2));
            if (fillW > 0) {
                g.setColor(0xFF9C27B0);
                g.fillRect(barX + 1, topY + 1, fillW, Math.max(1, barH - 2));
                if (barH >= 5) {
                    g.setColor(0xFFCE93D8);
                    g.fillRect(barX + 1, topY + 1, fillW, 1);
                }
            }
            g.setColor(dragonHealing ? 0xFFE040FB : 0xFF6A1B9A);
            g.drawRect(barX, topY, barW - 1, barH - 1);
            topY += barH + 3;
            g.setFont(Font.getFont(Font.FACE_SYSTEM, Font.STYLE_PLAIN, fSz));
        }

        if (showFps) {
            String fStr = "FPS: " + fps;
            int fpsH = Math.max(fH + 2, (14 * hs + 50) / 100);
            int fpsW = Math.min(sw - mX * 2, Math.max((54 * hs + 50) / 100, fStr.length() * cW + 6));
            g.setColor(0xFF000000);
            g.fillRect(mX, topY, fpsW, fpsH);
            g.setColor(0xFF00FF00);
            g.drawString(fStr, mX + 3, topY + (fpsH - fH) / 2, Graphics.TOP | Graphics.LEFT);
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
            g.setColor(0xFF000000);
            g.fillRect(sX, barY, bW, stH);
            g.fillRect(sX + totW - bW, barY, bW, stH);
            g.setColor(0xFFE53935);
            g.fillRect(sX + 1, barY + 1, (hp * (bW - 2)) / 20, stH - 2);
            g.setColor(0xFFFB8C00);
            g.fillRect(sX + totW - bW + 1, barY + 1, (hunger * (bW - 2)) / 20, stH - 2);
            barY -= 2;
        }

        int hi = 25 + selectedSlot, ci = invItem[hi], cc = invCount[hi];
        String emptyStr = isEn() ? "Empty" : "Пусто";
        String sneakStr = isEn() ? " [Sneak]" : " [Присед]";
        String info = ((ci > 0 && cc > 0) ? (getItemName(ci) + " x" + cc) : emptyStr) + (crouching ? sneakStr : "");
        int iX = Math.max(2, (4 * hs + 50) / 100), iH = Math.max(fH + 3, (16 * hs + 50) / 100);
        int iW = Math.min(sw - iX * 2, Math.max((80 * hs + 50) / 100, info.length() * cW + 10));
        int iY = barY - iH - 2;
        g.setColor(0xFF000000);
        g.fillRect(iX, iY, iW, iH);
        g.setColor(0xFFFFFFFF);
        g.drawString(info, iX + 3, iY + (iH - fH) / 2, Graphics.TOP | Graphics.LEFT);

        for (int i = 0; i < 5; i++) {
            int sx = sX + i * (sSz + gap), idx = 25 + i;
            g.setColor(0xFF252525);
            g.fillRect(sx, sY, sSz, sSz);
            if (invItem[idx] > 0 && invCount[idx] > 0) {
                Image ic = renderer.getScaledIcon(invItem[idx], iSz);
                if (ic != null) g.drawImage(ic, sx + (sSz - iSz) / 2, sY + (sSz - iSz) / 2, Graphics.TOP | Graphics.LEFT);
            }
            g.setColor(i == selectedSlot ? 0xFFFFFFFF : 0xFF777777);
            g.drawRect(sx, sY, sSz - 1, sSz - 1);
            if (i == selectedSlot && sSz >= 12) g.drawRect(sx + 1, sY + 1, sSz - 3, sSz - 3);
        }
        g.setFont(Font.getDefaultFont());
    }

    public static void drawDualBar(Graphics g, int sw, int sh,
                                   int[] invItem, int[] invCount, int activeMenuSlot, Renderer3D renderer) {
        int slotSize = 20;
        int totalW = 5 * slotSize + 4 * 2;
        int startX = (sw - totalW) / 2;
        int topY = sh - (slotSize * 2) - 8;

        for (int r = 0; r < 2; r++) {
            int ry = topY + r * (slotSize + 2);
            for (int c = 0; c < 5; c++) {
                int slot10 = r * 5 + c;
                int idx = 20 + slot10;
                drawCell(g, startX + c * (slotSize + 2), ry, slotSize,
                         invItem[idx], invCount[idx], renderer, slot10 == activeMenuSlot, false, r == 0);
            }
        }
    }

    public static void drawCell(Graphics g, int sx, int sy, int size,
                                int item, int count, Renderer3D renderer,
                                boolean selected, boolean held, boolean pocketHighlight) {
        g.setColor(held ? 0xFF4E342E : (pocketHighlight ? 0xFF1E323D : 0xFF252525));
        g.fillRect(sx, sy, size, size);
        if (item > 0 && count > 0) {
            Image ic = renderer.getIcon(item);
            if (ic != null) {
                int off = (size - 16) / 2;
                g.drawImage(ic, sx + off, sy + off, Graphics.TOP | Graphics.LEFT);
            }
        }
        g.setColor(selected ? 0xFFFFFFFF : (pocketHighlight ? 0xFF4FC3F7 : 0xFF777777));
        g.drawRect(sx, sy, size - 1, size - 1);
        if (selected) g.drawRect(sx + 1, sy + 1, size - 3, size - 3);
    }
     public static void drawMenu(Graphics g, int sw, int sh, int menuIdx) {
         clearBg(g, sw, sh, "MYCRAFT v1.1");
         String[] items = isEn() ? new String[]{"Play", "Settings", "Quit"}
                                 : new String[]{"Играть", "Настройки", "Выйти"};
         int startY = Math.max(45, (sh - (items.length * 28)) / 2);
         for (int i = 0; i < items.length; i++) drawBtn(g, sw, items[i], startY + i * 28, menuIdx == i);
     }
     public static void drawDead(Graphics g, int sw, int sh) {
         g.setColor(0xFF3B0A0A);
         g.fillRect(0, 0, sw, sh);
         g.setColor(0xFFFFFFFF);
         g.drawString(isEn() ? "YOU DIED!" : "ВЫ ПОГИБЛИ!", sw / 2, sh / 2 - 36, Graphics.TOP | Graphics.HCENTER);
         drawBtn(g, sw, isEn() ? "Respawn [OK / 5]" : "Возродиться [OK / 5]", sh / 2 - 6, true);
     }
 
    public static void drawSettings(Graphics g, int sw, int sh, boolean soundOn, boolean showFps,
                                    int resScale, int hudSize, int texDist, int lodDist, boolean camTapMode,
                                    boolean cheats, boolean inGame, int idx) {
        boolean en = isEn();
        clearBg(g, sw, sh, en ? "SETTINGS" : "НАСТРОЙКИ");
        g.setFont(Font.getFont(Font.FACE_SYSTEM, Font.STYLE_PLAIN, Font.SIZE_SMALL));
        boolean sc = inGame && cheats;
        int n = (sc ? 10 : 9) + (SINGLE_LANG ? 0 : 1);
        String[] l = new String[n];
        int k = 0;
        String on = en ? "ON" : "ВКЛ";
        String off = en ? "OFF" : "ВЫКЛ";
        l[k++] = (en ? "Sound: " : "Звук: ") + (soundOn ? on : off);
        l[k++] = (en ? "Show FPS: " : "Показ FPS: ") + (showFps ? on : off);
        l[k++] = (en ? "Resolution: " : "Разрешение: ") + resScale + "%";
        l[k++] = (en ? "HUD Size: " : "Размер HUD: ") + hudSize + "% [OK]";
        l[k++] = (en ? "Textures: " : "Текстуры: ") + texDist + " [OK]";
        l[k++] = (en ? "LODs: " : "ЛОДы: ") + lodDist + " [OK]";
        l[k++] = (en ? "Camera: " : "Камера: ") + (en ? (camTapMode ? "Tap" : "Hold") : (camTapMode ? "Тыканье" : "Зажатие"));
        l[k++] = (en ? "Cheats: " : "Читы: ") + (cheats ? on : off);
        if (!SINGLE_LANG) l[k++] = en ? "Language: ENG" : "Язык: RUS";
        if (sc) l[k++] = en ? "Cheats Menu" : "Меню читов";
        l[k++] = en ? "Back" : "Назад";
        int step = sh >= 235 ? 20 : (sh >= 210 ? 18 : 17);
        int maxVis = Math.max(1, (sh - 28) / step);
        int scr = Math.max(0, Math.min(n - maxVis, idx - maxVis + 1));
        int h = sh >= 235 ? 21 : (sh >= 210 ? 17 : 15);
        for (int i = scr; i < n && i < scr + maxVis; i++) {
            int y = 24 + (i - scr) * step;
            g.setColor(idx == i ? 0xFF388E3C : 0xFF333333);
            g.fillRect(12, y, sw - 24, h);
            g.setColor(0xFFFFFFFF);
            g.drawRect(12, y, sw - 24, h);
            g.drawString(l[i], 18, y + (h > 16 ? 3 : 1), Graphics.TOP | Graphics.LEFT);
        }
        g.setFont(Font.getDefaultFont());
    }

    public static void drawCheatsMenu(Graphics g, int sw, int sh, int worldTime, boolean isCreative, int idx) {
        clearBg(g, sw, sh, isEn() ? "CHEATS MENU" : "МЕНЮ ЧИТОВ");
        drawBtn(g, sw, (isEn() ? "Time (0-24000): " : "Время (0-24000): ") + worldTime + " [OK]", 45, idx == 0);
        drawBtn(g, sw, (isEn() ? "Mode: " : "Режим: ") + (isEn() ? (isCreative ? "Creative" : "Survival") : (isCreative ? "Творческий" : "Выживание")), 73, idx == 1);
        drawBtn(g, sw, "gamerule", 101, idx == 2);
        drawBtn(g, sw, isEn() ? "Back" : "Назад", 129, idx == 3);
    }

    public static void drawGamerulesMenu(Graphics g, int sw, int sh, int maxEntities, boolean keepInventory, int idx) {
        clearBg(g, sw, sh, "GAMERULE");
        g.setFont(Font.getFont(Font.FACE_SYSTEM, Font.STYLE_PLAIN, Font.SIZE_SMALL));
        drawBtn(g, sw, (isEn() ? "Entities (2-256): " : "Сущности (2-256): ") + maxEntities + " [OK]", 45, idx == 0);
        drawBtn(g, sw, "keepinventory: " + (isEn() ? (keepInventory ? "ON" : "OFF") : (keepInventory ? "ВКЛ" : "ВЫКЛ")), 73, idx == 1);
        drawBtn(g, sw, isEn() ? "Back" : "Назад", 101, idx == 2);
        g.setFont(Font.getDefaultFont());
    }

    public static void drawWorlds(Graphics g, int sw, int sh, Vector worlds, int idx) {
        clearBg(g, sw, sh, isEn() ? "WORLDS" : "СПИСОК МИРОВ");
        drawBtn(g, sw, isEn() ? "+ Create World" : "+ Создать мир", 38, idx == 0);
        for (int i = 0; i < worlds.size(); i++) drawBtn(g, sw, (String) worlds.elementAt(i), 64 + i * 25, idx == i + 1);
        g.drawString(isEn() ? "* - Delete | # - Back" : "* - Удалить | # - Назад", 6, sh - 18, Graphics.TOP | Graphics.LEFT);
    }

    public static void drawDeleteConfirm(Graphics g, int sw, int sh, String worldName) {
        clearBg(g, sw, sh, isEn() ? "DELETE WORLD" : "УДАЛЕНИЕ МИРА");
        g.drawString(isEn() ? "Delete world:" : "Удалить мир:", sw / 2, 55, Graphics.TOP | Graphics.HCENTER);
        g.drawString("\"" + worldName + "\"?", sw / 2, 75, Graphics.TOP | Graphics.HCENTER);
        drawBtn(g, sw, isEn() ? "OK / 5 — Delete" : "OK / 5 — Удалить", 105, true);
        drawBtn(g, sw, isEn() ? "# — Cancel" : "# — Отмена", 133, false);
    }

    public static void drawCreate(Graphics g, int sw, int sh, String name, int wSize, int tpl,
                                  boolean creative, String pat, int idx) {
        clearBg(g, sw, sh, isEn() ? "NEW WORLD" : "НОВЫЙ МИР");
        drawBtn(g, sw, (isEn() ? "Name: " : "Имя: ") + name + " [OK]", 32, idx == 0);
        drawBtn(g, sw, (isEn() ? "Size: " : "Размер: ") + wSize + "x" + wSize + " [OK]", 56, idx == 1);
        String tName = isEn() ? ((tpl == 0) ? "Normal" : (tpl == 1 ? "Flat" : "Custom"))
                              : ((tpl == 0) ? "Обычный" : (tpl == 1 ? "Плоский" : "Кастом"));
        drawBtn(g, sw, (isEn() ? "Template: " : "Шаблон: ") + tName, 80, idx == 2);
        drawBtn(g, sw, (isEn() ? "Mode: " : "Режим: ") + (isEn() ? (creative ? "Creative" : "Survival") : (creative ? "Творческий" : "Выживание")), 104, idx == 3);
        String patLabel = (tpl == 2) ? (pat + " [OK]") : (isEn() ? "[inactive]" : "[неактивно]");
        drawBtn(g, sw, (isEn() ? "Layers: " : "Слои: ") + patLabel, 128, idx == 4);
        drawBtn(g, sw, isEn() ? "CREATE & PLAY" : "СОЗДАТЬ И ИГРАТЬ", 154, idx == 5);
        g.drawString(isEn() ? "OK/5 - select | # - back" : "OK/5 - выбрать | # - назад", 6, sh - 18, Graphics.TOP | Graphics.LEFT);
    }

    public static void drawPause(Graphics g, int sw, int sh, int idx) {
        clearBg(g, sw, sh, isEn() ? "PAUSE" : "ПАУЗА");
        drawBtn(g, sw, isEn() ? "Resume" : "Продолжить", 45, idx == 0);
        drawBtn(g, sw, isEn() ? "Settings" : "Настройки", 73, idx == 1);
        drawBtn(g, sw, isEn() ? "Main Menu" : "Выйти в меню", 101, idx == 2);
    }

    public static void drawInv(Graphics g, int sw, int sh, boolean isCreative, int tab, int cursor, int heldSlot,
                               int dropHoldTicks, int dropHoldMax,
                               int[] invItem, int[] invCount, int[] armorItem, int activeMenuSlot,
                               int[] craftItem, int[] craftCount, int craftOutItem, int craftOutCount,
                               Renderer3D renderer) {
        g.setColor(0xFF1E1E1E);
        g.fillRect(0, 0, sw, sh);

        g.setFont(Font.getFont(Font.FACE_SYSTEM, Font.STYLE_PLAIN, Font.SIZE_SMALL));
        String[] tabs = isCreative
            ? (isEn() ? new String[]{"Bag", "Block", "Item", "Craft", "Armor"} : new String[]{"Сумка", "Блоки", "Вещи", "Крафт", "Броня"})
            : (isEn() ? new String[]{"Bag", "Craft", "Armor"} : new String[]{"Сумка", "Крафт", "Броня"});
        int tabCount = tabs.length;
        int tabW = (sw - 8) / tabCount;
        for (int t = 0; t < tabCount; t++) {
            int tx = 4 + t * tabW;
            g.setColor(t == tab ? 0xFF388E3C : 0xFF333333);
            g.fillRect(tx, 4, tabW - 2, 18);
            g.setColor(0xFFFFFFFF);
            g.drawRect(tx, 4, tabW - 2, 18);
            g.drawString(tabs[t], tx + (tabW - 2) / 2, 6, Graphics.TOP | Graphics.HCENTER);
        }
        g.setFont(Font.getDefaultFont());

        int effTab = isCreative ? tab : (tab == 0 ? 0 : (tab == 1 ? 3 : 4));

        String label = "";
        int cell = 20;

                if (effTab == 0) {
            int startX = (sw - (5 * cell + 8)) / 2;
            int startY = 25;
            for (int r = 0; r < 6; r++) {
                int ry = startY + r * (cell + 1) + (r == 5 ? 5 : 0);
                for (int c = 0; c < 5; c++) {
                    int idx = r * 5 + c;
                    int sx = startX + c * (cell + 2);
                    drawCell(g, sx, ry, cell,
                             invItem[idx], invCount[idx], renderer, cursor == idx, heldSlot == idx, r == 4);
                }
            }
            // В Креативе справа от сетки рисуем слот-корзину [X] (cursor == 30)
            if (isCreative) {
                int tx = startX + 5 * (cell + 2) + 3;
                int ty = startY + 5 * (cell + 1) + 5;
                g.setColor(0xFF6D1B1B);
                g.fillRect(tx, ty, cell, cell);
                g.setColor(cursor == 30 ? 0xFFFFFFFF : 0xFFE57373);
                g.drawRect(tx, ty, cell - 1, cell - 1);
                if (cursor == 30) g.drawRect(tx + 1, ty + 1, cell - 3, cell - 3);
                g.setColor(0xFFFFFFFF);
                g.drawString("X", tx + cell / 2, ty + 3, Graphics.TOP | Graphics.HCENTER);
            }

            if (cursor < 30 && dropHoldTicks > 0 && invItem[cursor] > 0) {
                int curR = cursor / 5;
                int curC = cursor % 5;
                int sx = startX + curC * (cell + 2);
                int ry = startY + curR * (cell + 1) + (curR == 5 ? 5 : 0);
                int fillH = Math.min(cell - 2, (dropHoldTicks * (cell - 2)) / dropHoldMax);
                g.setColor(0xFFFFFFFF);
                g.drawRect(sx + cell + 1, ry, 4, cell - 1);
                g.setColor(0xFF000000);
                g.fillRect(sx + cell + 2, ry + 1, 3, cell - 2);
                g.setColor(0xFFFF3D00);
                g.fillRect(sx + cell + 2, ry + 1 + ((cell - 2) - fillH), 3, fillH);
            }

            g.setFont(Font.getFont(Font.FACE_SYSTEM, Font.STYLE_PLAIN, Font.SIZE_SMALL));
            if (cursor == 30 && isCreative) {
                label = (heldSlot != -1) ? (isEn() ? "OK — delete item" : "OK — удалить предмет")
                                         : (isEn() ? "Trash (move here)" : "Корзина (перенеси сюда)");
            } else {
                int it = invItem[cursor];
                label = (it > 0 && invCount[cursor] > 0) ? (getItemName(it) + " x" + invCount[cursor] + (isEn() ? " [hold OK]" : " [держ.OK]"))
                                                         : (isEn() ? "Empty slot" : "Пустой слот");
            }
            g.setColor(0xFFFFFFFF);
            g.drawString(label, sw / 2, sh - 16, Graphics.TOP | Graphics.HCENTER);
            g.setFont(Font.getDefaultFont());
            return;
        } else if (effTab == 1) {
            int cSmall = 16;
            int startX = (sw - (10 * cSmall + 9)) / 2;
            int startY = 26;
            for (int i = 0; i < CREATIVE_BLOCKS.length; i++) {
                int r = i / 10, c = i % 10;
                drawCell(g, startX + c * (cSmall + 1), startY + r * (cSmall + 1), cSmall,
                         CREATIVE_BLOCKS[i], 64, renderer, cursor == i, false, false);
            }
            label = getItemName(CREATIVE_BLOCKS[cursor]) + " [OK]";
        } else if (effTab == 2) {
            int cSmall = 16;
            int startX = (sw - (10 * cSmall + 9)) / 2;
            int startY = 25;
            for (int i = 0; i < CREATIVE_ITEMS.length; i++) {
                int r = i / 10, c = i % 10;
                int id = CREATIVE_ITEMS[i];
                drawCell(g, startX + c * (cSmall + 1), startY + r * (cSmall + 1), cSmall,
                         id, 64, renderer, cursor == i, false, false);
            }
            label = getItemName(CREATIVE_ITEMS[cursor]) + " [OK]";
        } else if (effTab == 3) {
            int startX = sw / 2 - 46;
            int startY = 28;
            for (int i = 0; i < 4; i++) {
                int r = i / 2, c = i % 2;
                drawCell(g, startX + c * (cell + 2), startY + r * (cell + 2), cell,
                         craftItem[i], craftCount[i], renderer, cursor == i, false, false);
            }
            g.setColor(0xFFFFFFFF);
            g.drawString("->", startX + 48, startY + 13, Graphics.TOP | Graphics.LEFT);
            drawCell(g, startX + 66, startY + 10, cell + 2,
                     craftOutItem, craftOutCount, renderer, cursor == 4, false, false);

            if (cursor < 4) {
                int it = craftItem[cursor];
                label = (it > 0) ? (getItemName(it) + " x" + craftCount[cursor]) : (isEn() ? "2x2 Grid [OK]" : "Сетка 2x2 [OK]");
            } else {
                label = (craftOutItem > 0) ? (getItemName(craftOutItem) + " x" + craftOutCount) : (isEn() ? "2x2 Recipes" : "Рецепты 2x2");
            }
        } else {
            int startX = sw / 2 - 44;
            int startY = 25;
            for (int r = 0; r < 4; r++) {
                drawCell(g, startX, startY + r * (cell - 1), cell - 2, armorItem[r], 1, renderer, cursor == r, false, false);
            }
            int boxX = startX + 30, boxY = startY;
            g.setColor(0xFF111111);
            g.fillRect(boxX, boxY, 54, 74);
            g.setColor(0xFF777777);
            g.drawRect(boxX, boxY, 54, 74);
            if (renderer.playerSprite != null) g.drawImage(renderer.playerSprite, boxX + 27, boxY + 37, Graphics.HCENTER | Graphics.VCENTER);
            String[] armorNames = isEn() ? new String[]{"Helmet", "Chest", "Legs", "Boots"}
                                         : new String[]{"Шлем", "Нагрудник", "Поножи", "Ботинки"};
            label = armorNames[cursor] + ": " + getItemName(armorItem[cursor]);
        }
        g.setColor(0xFFFFFFFF);
        g.drawString(label, sw / 2, sh - 64, Graphics.TOP | Graphics.HCENTER);
        drawDualBar(g, sw, sh, invItem, invCount, activeMenuSlot, renderer);
    }

    public static void drawChest(Graphics g, int sw, int sh, int cursor,
                                 int[] chestItem, int[] chestCount,
                                 int[] invItem, int[] invCount, int activeMenuSlot, Renderer3D renderer) {
        clearBg(g, sw, sh, isEn() ? "CHEST (5x7)" : "СУНДУК (5x7)");
        int cell = 17;
        int startX = (sw - (7 * cell + 12)) / 2;
        int startY = 25;
        for (int i = 0; i < 35; i++) {
            int r = i / 7, c = i % 7;
            drawCell(g, startX + c * (cell + 2), startY + r * (cell + 1), cell,
                     chestItem[i], chestCount[i], renderer, cursor == i, false, false);
        }
        int it = chestItem[cursor];
        String label = (it > 0 && chestCount[cursor] > 0) ? (getItemName(it) + " x" + chestCount[cursor]) : (isEn() ? "Empty [OK]" : "Пусто [OK]");
        g.setColor(0xFFFFFFFF);
        g.drawString(label, sw / 2, sh - 64, Graphics.TOP | Graphics.HCENTER);
        drawDualBar(g, sw, sh, invItem, invCount, activeMenuSlot, renderer);
    }

    public static void drawWorkbench(Graphics g, int sw, int sh, int cursor,
                                     int[] wbItem, int[] wbCount, int wbOutItem, int wbOutCount,
                                     int[] invItem, int[] invCount, int activeMenuSlot, Renderer3D renderer) {
        clearBg(g, sw, sh, isEn() ? "CRAFTING (3x3)" : "ВЕРСТАК (3x3)");
        int cell = 18;
        int startX = sw / 2 - 50;
        int startY = 26;
        for (int i = 0; i < 9; i++) {
            int r = i / 3, c = i % 3;
            drawCell(g, startX + c * (cell + 2), startY + r * (cell + 2), cell,
                     wbItem[i], wbCount[i], renderer, cursor == i, false, false);
        }
        g.setColor(0xFFFFFFFF);
        g.drawString("->", startX + 62, startY + 21, Graphics.TOP | Graphics.LEFT);
        drawCell(g, startX + 80, startY + 18, cell + 3, wbOutItem, wbOutCount, renderer, cursor == 9, false, false);

        String label;
        if (cursor < 9) {
            int it = wbItem[cursor];
            label = (it > 0) ? (getItemName(it) + " x" + wbCount[cursor]) : (isEn() ? "Slot (OK)" : "Ячейка (OK)");
        } else {
            label = (wbOutItem > 0) ? ((isEn() ? "Take: " : "Забрать: ") + getItemName(wbOutItem) + " x" + wbOutCount) : (isEn() ? "Empty" : "Пусто");
        }
        g.setColor(0xFFFFFFFF);
        g.drawString(label, sw / 2, sh - 64, Graphics.TOP | Graphics.HCENTER);
        drawDualBar(g, sw, sh, invItem, invCount, activeMenuSlot, renderer);
    }

    public static void drawFurnace(Graphics g, int sw, int sh, int cursor,
                                   int inItem, int inCount, int fuelItem, int fuelCount,
                                   int outItem, int outCount, int burnTicks, int burnMax,
                                   int cookTicks, int cookMax,
                                   int[] invItem, int[] invCount, int activeMenuSlot, Renderer3D renderer) {
        clearBg(g, sw, sh, isEn() ? "FURNACE" : "ПЕЧКА");
        int cell = 20;
        int cx = sw / 2 - 36;

        drawCell(g, cx, 26, cell, inItem, inCount, renderer, cursor == 0, false, false);

        g.setColor(0xFF333333);
        g.fillRect(cx + 3, 49, 14, 8);
        if (burnTicks > 0 && burnMax > 0) {
            int fh = (burnTicks * 8) / burnMax;
            g.setColor(0xFFFF6D00);
            g.fillRect(cx + 3, 49 + (8 - fh), 14, fh);
        }

        drawCell(g, cx, 60, cell, fuelItem, fuelCount, renderer, cursor == 1, false, false);

        int barX = cx + 28, barY = 46;
        g.setColor(0xFF333333);
        g.fillRect(barX, barY, 26, 8);
        if (cookTicks > 0 && cookMax > 0) {
            int fw = (cookTicks * 26) / cookMax;
            g.setColor(0xFF4CAF50);
            g.fillRect(barX, barY, fw, 8);
        }

        drawCell(g, cx + 60, 40, cell + 2, outItem, outCount, renderer, cursor == 2, false, false);

        String emptyStr = isEn() ? "Empty" : "Пусто";
        String label;
        if (cursor == 0) label = (isEn() ? "Input: " : "Сырьё: ") + (inItem > 0 ? getItemName(inItem) + " x" + inCount : emptyStr);
        else if (cursor == 1) label = (isEn() ? "Fuel: " : "Топливо: ") + (fuelItem > 0 ? getItemName(fuelItem) + " x" + fuelCount : emptyStr);
        else label = (isEn() ? "Output: " : "Выход: ") + (outItem > 0 ? getItemName(outItem) + " x" + outCount : emptyStr);

        g.setColor(0xFFFFFFFF);
        g.drawString(label, sw / 2, sh - 64, Graphics.TOP | Graphics.HCENTER);
        drawDualBar(g, sw, sh, invItem, invCount, activeMenuSlot, renderer);
    }

    public static void drawChat(Graphics g, int sw, int sh, MenuUI chat) {
        clearBg(g, sw, sh, isEn() ? "CHAT & COMMANDS" : "ЧАТ И КОМАНДЫ");
        int y = 34;
        for (int i = 0; i < chat.chatLog.size(); i++) {
            g.setColor(0xFFCCCCCC);
            g.drawString((String) chat.chatLog.elementAt(i), 8, y, Graphics.TOP | Graphics.LEFT);
            y += 14;
        }

        Vector sugs = chat.getChatSuggestions();
        if (sugs.size() > 0) {
            int sy = sh - 68;
            int show = Math.min(3, sugs.size());
            for (int i = 0; i < show; i++) {
                int idx = (chat.chatSugIdx + i) % sugs.size();
                g.setColor(i == 0 ? 0xFF388E3C : 0xFF2A2A2A);
                g.fillRect(8, sy - (show - 1 - i) * 15, sw - 16, 14);
                g.setColor(0xFFFFFFFF);
                g.drawString((String) sugs.elementAt(idx), 12, sy - (show - 1 - i) * 15 + 1, Graphics.TOP | Graphics.LEFT);
            }
        }

        g.setColor(0xFF333333);
        g.fillRect(8, sh - 44, sw - 16, 20);
        g.setColor(0xFFFFFFFF);
        g.drawRect(8, sh - 44, sw - 16, 20);
        String disp = chat.chatDraft.length() > 0 ? chat.chatDraft : (isEn() ? "[OK — open keyboard]" : "[OK — открыть клавиатуру]");
        g.drawString(disp, 12, sh - 40, Graphics.TOP | Graphics.LEFT);

        g.drawString(isEn() ? "R - paste | 5 - send | # - close" : "R - вставка | 5 - отправка | # - выход", 6, sh - 18, Graphics.TOP | Graphics.LEFT);
    }

    

     private static void clearBg(Graphics g, int sw, int sh, String title) {
         if (bgTile != null) {
             int tw = bgTile.getWidth();
             int th = bgTile.getHeight();
             for (int y = 0; y < sh; y += th) {
                 for (int x = 0; x < sw; x += tw) {
                     g.drawImage(bgTile, x, y, Graphics.TOP | Graphics.LEFT);
                 }
             }
         } else {
             g.setColor(0xFF1E1E1E);
             g.fillRect(0, 0, sw, sh);
         }
         g.setColor(0xFF000000);
         g.drawString(title, sw / 2 + 1, 13, Graphics.TOP | Graphics.HCENTER);
         g.setColor(0xFFFFFFFF);
         g.drawString(title, sw / 2, 12, Graphics.TOP | Graphics.HCENTER);
     }

    private static void drawBtn(Graphics g, int sw, String text, int y, boolean sel) {
        g.setColor(sel ? 0xFF388E3C : 0xFF333333);
        g.fillRect(12, y, sw - 24, 21);
        g.setColor(0xFFFFFFFF);
        g.drawRect(12, y, sw - 24, 21);
        g.drawString(text, 18, y + 3, Graphics.TOP | Graphics.LEFT);
    }

    public static void applyMsgLanguage(boolean en) {
        if (SINGLE_LANG ? DEFAULT_EN : en) {
            MSG_CHEATS_DISABLED = "Cheats are disabled in settings!";
            MSG_USAGE_GM = "Use: /gm <0|1|s|c>";
            MSG_MODE_SURVIVAL = "Mode: Survival";
            MSG_MODE_CREATIVE = "Mode: Creative";
            MSG_UNKNOWN_MODE = "Unknown mode: ";
            MSG_TIME_SET = "Time set: ";
            MSG_ERR_TIME = "Invalid time number";
            MSG_USAGE_TIME = "Use: /time set <0-24000>";
            MSG_USAGE_GIVE = "Use: /give <item> [count]";
            MSG_UNKNOWN_BLOCK = "Unknown item: ";
            MSG_GIVEN = "Given: ";
            MSG_USAGE_GAMERULE = "Use: /gamerule <entitycount|keepinventory> <val>";
            MSG_USAGE_ENTITYCOUNT = "Use: /gamerule entitycount <2-256>";
            MSG_USAGE_KEEPINVENTORY = "Use: /gamerule keepinventory <true|false>";
            MSG_ERR_RANGE_2_256 = "Value: from 2 to 256!";
            MSG_ERR_NUM_2_256 = "Invalid number (2-256)";
            MSG_UNKNOWN_RULE = "Unknown rule: ";
            MSG_UNKNOWN_CMD = "Unknown command: ";
            MSG_PLAYER_PREFIX = "<Player> ";
            MSG_ENTITY_LIMIT = "Entity limit: ";
            MSG_ARROW_LIMIT = "Arrow limit: ";
            MSG_NO_ARROWS = "No arrows!";
            MSG_SPAWNER_SET = "Spawner updated";
            MSG_PORTAL_LIT = "Nether portal lit!";
            MSG_ENTER_NETHER = "Entered the Nether!";
            MSG_ENTER_END = "Entered the End!";
            MSG_ENTER_OVERWORLD = "Returned to Overworld";
            MSG_USAGE_SUMMON = "Use: /summon <mob> [count]";
            MSG_UNKNOWN_MOB = "Unknown mob: ";
            MSG_SUMMONED = "Summoned: ";
            MSG_CRYSTAL_NEED_BASE = "Needs obsidian or bedrock!";
            MSG_DRAGON_DEFEATED = "Ender Dragon defeated!";
            MSG_END_EYE_INSERTED = "Eye of Ender placed";
            MSG_END_PORTAL_LIT = "End portal activated!";
            MSG_END_FRAME_NOT_FOUND = "Portal frame not found!";
        } else {
            MSG_CHEATS_DISABLED = "Читы выключены в настройках!";
            MSG_USAGE_GM = "Исп: /gm <0|1|s|c>";
            MSG_MODE_SURVIVAL = "Режим: Выживание";
            MSG_MODE_CREATIVE = "Режим: Творческий";
            MSG_UNKNOWN_MODE = "Неизвестный режим: ";
            MSG_TIME_SET = "Время установлено: ";
            MSG_ERR_TIME = "Ошибка числа времени";
            MSG_USAGE_TIME = "Исп: /time set <0-24000>";
            MSG_USAGE_GIVE = "Исп: /give <блок> [кол-во]";
            MSG_UNKNOWN_BLOCK = "Неизвестный блок: ";
            MSG_GIVEN = "Выдано: ";
            MSG_USAGE_GAMERULE = "Исп: /gamerule <entitycount|keepinventory> <знач>";
            MSG_USAGE_ENTITYCOUNT = "Исп: /gamerule entitycount <2-256>";
            MSG_USAGE_KEEPINVENTORY = "Исп: /gamerule keepinventory <true|false>";
            MSG_ERR_RANGE_2_256 = "Значение: от 2 до 256!";
            MSG_ERR_NUM_2_256 = "Ошибка числа (2-256)";
            MSG_UNKNOWN_RULE = "Неизвестное правило: ";
            MSG_UNKNOWN_CMD = "Неизвестная команда: ";
            MSG_PLAYER_PREFIX = "<Игрок> ";
            MSG_ENTITY_LIMIT = "Лимит сущностей: ";
            MSG_ARROW_LIMIT = "Лимит стрел: ";
            MSG_NO_ARROWS = "Нет стрел!";
            MSG_SPAWNER_SET = "Спавнер обновлён";
            MSG_PORTAL_LIT = "Портал в Ад зажжён!";
            MSG_ENTER_NETHER = "Вы попали в Ад!";
            MSG_ENTER_END = "Вы попали в Энд!";
            MSG_ENTER_OVERWORLD = "Вы вернулись в обычный мир";
            MSG_USAGE_SUMMON = "Исп: /summon <моб> [кол-во]";
            MSG_UNKNOWN_MOB = "Неизвестный моб: ";
            MSG_SUMMONED = "Заспавнено: ";
            MSG_CRYSTAL_NEED_BASE = "Нужен обсидиан или бедрок!";
            MSG_DRAGON_DEFEATED = "Дракон Края повержен!";
            MSG_END_EYE_INSERTED = "Око Края вставлено";
            MSG_END_PORTAL_LIT = "Портал в Энд активирован!";
            MSG_END_FRAME_NOT_FOUND = "Рамка портала не найдена!";
        }
    }

    public static String entityLimit(int max) {
        return MSG_ENTITY_LIMIT + max;
    }

    public static String arrowLimit(int max) {
        return MSG_ARROW_LIMIT + max;
    }

    public static String playerChat(String text) {
        return MSG_PLAYER_PREFIX + text;
    }

    public static String unknownMode(String mode) {
        return MSG_UNKNOWN_MODE + mode;
    }

    public static String timeSet(int time) {
        return MSG_TIME_SET + time;
    }

    public static String unknownBlock(String name) {
        return MSG_UNKNOWN_BLOCK + name;
    }

    public static String given(String name, int amount) {
        return MSG_GIVEN + name + " x" + amount;
    }

    public static String entityCountSet(int value) {
        return MSG_ENTITYCOUNT_SET + value;
    }

    public static String keepInventorySet(boolean value) {
        return MSG_KEEPINVENTORY_SET + value;
    }

    public static String unknownRule(String rule) {
        return MSG_UNKNOWN_RULE + rule;
    }

    public static String unknownCommand(String cmd) {
        return MSG_UNKNOWN_CMD + cmd;
    }

    public static String unknownMob(String mob) {
        return MSG_UNKNOWN_MOB + mob;
    }

    public static String summoned(String mob, int amount) {
        return MSG_SUMMONED + mob + " x" + amount;
    }

    public static String summonedLimited(String mob, int amount, int limit) {
        return mob + " x" + amount + (isEn() ? " (limit " : " (лимит ") + limit + ")";
    }

    public static void showMsg(String text) {
        if (text == null || text.length() == 0) return;
        long now = System.currentTimeMillis();
        pruneExpiredMsg(now);

        for (int i = 0; i < msgCount; i++) {
            if (msgTexts[i].equals(text)) {
                msgExpireTimes[i] = now + MSG_DURATION_MS;
                return;
            }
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
        for (int i = 0; i < MSG_MAX_MESSAGES; i++) {
            msgTexts[i] = null;
            msgExpireTimes[i] = 0L;
        }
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
        for (int i = write; i < msgCount; i++) {
            msgTexts[i] = null;
            msgExpireTimes[i] = 0L;
        }
        msgCount = write;
    }

    public static void drawScreenMsg(Graphics g, int sw, int sh, int startY, int hs) {
        long now = System.currentTimeMillis();
        pruneExpiredMsg(now);
        if (msgCount == 0) return;

        int fSz = (sw <= 176 || hs < 85) ? Font.SIZE_SMALL : (hs >= 145 ? Font.SIZE_LARGE : Font.SIZE_MEDIUM);
        int lineH = Math.max(10, ((fSz == Font.SIZE_SMALL ? 12 : (fSz == Font.SIZE_LARGE ? 16 : 14)) * hs + 50) / 100);
        int charW = fSz == Font.SIZE_SMALL ? 5 : (fSz == Font.SIZE_LARGE ? 7 : 6);
        int padX = Math.max(2, (3 * hs + 50) / 100);
        g.setFont(Font.getFont(Font.FACE_SYSTEM, Font.STYLE_PLAIN, fSz));

        int y = startY, maxW = sw - padX * 2;
        for (int i = 0; i < msgCount; i++) {
            String msg = msgTexts[i];
            int boxW = Math.min(maxW, Math.max(24, msg.length() * charW + padX * 2 + 2));
            g.setColor(0xFF000000);
            g.fillRect(padX, y, boxW, lineH);
            g.setColor(0xFF333333);
            g.drawRect(padX, y, boxW - 1, lineH - 1);
            g.setColor(0xFFFFFFFF);
            g.drawString(msg, padX * 2, y + 1, Graphics.TOP | Graphics.LEFT);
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
        for (int i = 0; i < cmds.length; i++) {
            if (cmds[i].startsWith(low)) res.addElement(cmds[i]);
        }
        String tbl = WorldGen.ITEM_TABLE;
        int len = tbl.length(), start = 0;
        while (start < len) {
            int eq = tbl.indexOf('=', start);
            int end = tbl.indexOf(';', eq + 1);
            if (end == -1) end = len;
            char first = tbl.charAt(start);
            if (first != '*') {
                boolean single = (first == '!');
                String nm = tbl.substring(single ? start + 1 : start, eq);
                String cand = "/give " + nm + (single ? " 1" : " 64");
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
        if (nextSpace != -1) chatDraft = chosen.substring(0, nextSpace + 1);
        else chatDraft = chosen;
        chatSugIdx = 0;
    }

    public void submitChat(GameCanvas game) {
        String text = chatDraft.trim();
        chatDraft = "";
        chatSugIdx = 0;
        if (text.length() == 0) return;

        if (!text.startsWith("/")) {
            addChatMsg(playerChat(text));
            return;
        }
        if (!game.cheatsEnabled) {
            addChatMsg(MSG_CHEATS_DISABLED);
            return;
        }

        Vector args = splitChatSpaces(text);
        String cmd = ((String) args.elementAt(0)).toLowerCase();

        if (cmd.equals("/gm")) {
            if (args.size() < 2) { addChatMsg(MSG_USAGE_GM); return; }
            String m = ((String) args.elementAt(1)).toLowerCase();
            if (m.equals("0") || m.equals("s") || m.equals("survival")) {
                game.setGameMode(false);
                addChatMsg(MSG_MODE_SURVIVAL);
            } else if (m.equals("1") || m.equals("c") || m.equals("creative")) {
                game.setGameMode(true);
                addChatMsg(MSG_MODE_CREATIVE);
            } else {
                addChatMsg(unknownMode(m));
            }
        } else if (cmd.equals("/time")) {
            if (args.size() >= 3 && ((String) args.elementAt(1)).equalsIgnoreCase("set")) {
                try {
                    int t = Integer.parseInt((String) args.elementAt(2));
                    if (t < 0) t = 0;
                    if (t > 24000) t = t % 24000;
                    game.worldTime = t;
                    addChatMsg(timeSet(t));
                } catch (Exception e) {
                    addChatMsg(MSG_ERR_TIME);
                }
            } else {
                addChatMsg(MSG_USAGE_TIME);
            }
        } else if (cmd.equals("/give")) {
            if (args.size() < 2) { addChatMsg(MSG_USAGE_GIVE); return; }
            String bName = ((String) args.elementAt(1)).toLowerCase();
            int id = WorldGen.getItemIdByName(bName);
            if (id == 0) {
                try {
                    int numId = Integer.parseInt(bName);
                    if ((numId >= 1 && numId < BLOCK_COUNT) ||
                        (numId >= 101 && (numId - 101) < ITEM_COUNT)) {
                        id = numId;
                    }
                } catch (Exception e) {}
            }
            if (id == 0) { addChatMsg(unknownBlock(bName)); return; }
            int count = 1;
            if (args.size() >= 3) {
                try {
                    count = Integer.parseInt((String) args.elementAt(2));
                    if (count < 1) count = 1;
                    if (count > 64) count = 64;
                } catch (Exception e) { count = 1; }
            }
            for (int i = 0; i < count; i++) game.addItemToInventory(id);
            addChatMsg(given(bName, count));
        } else if (cmd.equals("/summon")) {
            if (args.size() < 2) { addChatMsg(MSG_USAGE_SUMMON); return; }
            String mobName = ((String) args.elementAt(1)).toLowerCase();
            int mobType = Mob.getMobTypeByName(mobName);
            if (mobType == -1) { addChatMsg(unknownMob(mobName)); return; }
            int count = 1;
            if (args.size() >= 3) {
                try {
                    count = Integer.parseInt((String) args.elementAt(2));
                    if (count < 1) count = 1;
                    if (count > 64) count = 64;
                } catch (Exception e) { count = 1; }
            }
            int spawned = game.summonMobs(mobType, count);
            if (spawned == 0) {
                addChatMsg(entityLimit(game.maxEntities));
            } else if (spawned < count) {
                addChatMsg(summonedLimited(mobName, spawned, game.maxEntities));
            } else {
                addChatMsg(summoned(mobName, spawned));
            }
        } else if (cmd.equals("/gamerule")) {
            if (args.size() < 2) {
                addChatMsg(MSG_USAGE_GAMERULE);
                return;
            }
            String rule = ((String) args.elementAt(1)).toLowerCase();
            if (rule.equals("entitycount")) {
                if (args.size() < 3) {
                    addChatMsg(MSG_USAGE_ENTITYCOUNT);
                    return;
                }
                try {
                    int val = Integer.parseInt((String) args.elementAt(2));
                    if (val < 2 || val > 256) {
                        addChatMsg(MSG_ERR_RANGE_2_256);
                        return;
                    }
                    game.maxEntities = val;
                    game.savePlayerState();
                    addChatMsg(entityCountSet(val));
                } catch (Exception e) {
                    addChatMsg(MSG_ERR_NUM_2_256);
                }
            } else if (rule.equals("keepinventory")) {
                if (args.size() < 3) {
                    addChatMsg(keepInventorySet(game.keepInventory));
                    return;
                }
                String v = ((String) args.elementAt(2)).toLowerCase();
                if (v.equals("true") || v.equals("1") || v.equals("on")) {
                    game.keepInventory = true;
                    game.savePlayerState();
                    addChatMsg(keepInventorySet(true));
                } else if (v.equals("false") || v.equals("0") || v.equals("off")) {
                    game.keepInventory = false;
                    game.savePlayerState();
                    addChatMsg(keepInventorySet(false));
                } else {
                    addChatMsg(MSG_USAGE_KEEPINVENTORY);
                }
            } else {
                addChatMsg(unknownRule(rule));
            }
        } else {
            addChatMsg(unknownCommand(cmd));
        }
    }

    private Vector splitChatSpaces(String s) {
        Vector v = new Vector();
        int i = 0;
        while (i < s.length()) {
            while (i < s.length() && s.charAt(i) == ' ') i++;
            int j = i;
            while (j < s.length() && s.charAt(j) != ' ') j++;
            if (j > i) v.addElement(s.substring(i, j));
            i = j;
        }
        return v;
    }
}