import javax.microedition.lcdui.*;
import java.util.Vector;

public class MenuUI {
    public static Image bgTile = null;
    public static final String[] BLOCK_NAMES = {
        "", "Трава", "Земля", "Камень", "Дуб", "Листва дуба", "Берёза", "Листва берёзы",
        "Печка", "Алмазная руда", "Железная руда", "Угольная руда", "Булыжник", "Доски",
        "Песок", "Деревян. блок", "Верстак", "Железн. блок", "Вода", "Сундук",
        "Печка", "Гравий", "Кирпичи", "Глина", "Алмазн. блок", "Сухая пашня", "Мокрая пашня",
        "Песчаник", "Гладк. песчаник", "Бедрок", "Обсидиан", "Незерак", "Лава",
        "Печка", "Печка", "Печка", "Печка", "Сундук", "Сундук", "Сундук",
        "Пшеница (1)", "Пшеница (2)", "Пшеница (3)", "Пшеница", "Огонь", "Стекло",
        "Трава", "Факел", "Кактус", "Дверь", "Лестница", "Портал в Ад", "Дверь",
        "Незер. кирпичи", "Резн. незер. кирпичи", "Потреск. незер. кирпичи",
        "Незер. золот. руда", "Блок рудн. золота", "Блок рудн. железа",
        "Незер-кварц. руда", "Кварцевый блок", "Кварцевая колонна", "Кварц. кирпичи",
        "Эндерняк", "Спавнер мобов", "Саженец дуба"
    };

    public static final int[] CREATIVE_BLOCKS = {
        1, 2, 3, 4, 5, 6, 7, 13, 12, 14, 21, 23, 27, 28,
        8, 16, 19, 17, 24, 22, 30, 31, 18, 32,
        45, 46, 47, 48, 49, 50, 64, 65,
        53, 54, 55, 56, 57, 58, 59, 60, 61, 62, 63, 29
    };

    public static final String[] ITEM_NAMES = {
        // 101..110 (r=0 c=0..7, r=1 c=0..1)
        "Палка", "Яйцо: Курица", "Дер. топор", "Дер. мотыга", "Желез. топор", "Ведро воды",
        "Алмаз. поножи", "Алмаз. нагрудник", "Перо", "Яйцо: Свинья",
        // 111..120 (r=1 c=2..7, r=2 c=0..3)
        "Дер. кирка", "Дер. лопата", "Желез. мотыга", "Пустое ведро", "Алмаз. меч", "Алмаз. ботинки",
        "Сырая свинина", "Кам. лопата", "Кам. топор", "Дер. меч",
        // 121..130 (r=2 c=4..7, r=3 c=0..5)
        "Желез. кирка", "Древ. уголь", "Алмаз. кирка", "Алмаз. лопата", "Жар. свинина", "Кам. меч",
        "Кам. кирка", "Кам. мотыга", "Желез. лопата", "Алмаз",
        // 131..140 (r=3 c=6..7, r=4 c=0..7)
        "Алмаз. топор", "Алмаз. мотыга", "Сырая курятина", "Жар. курятина", "Уголь", "Желез. слиток",
        "Желез. меч", "Яблоко", "Гнилая плоть", "Комок глины",
        // 141..150 (r=5 c=0..7, r=6 c=0..1)
        "Желез. самородок", "Рудное железо", "Желез. ботинки", "Желез. поножи", "Желез. нагрудник", "Желез. шлем",
        "Стрела", "Лук", "Хлеб", "Пшеница",
        // 151..160 (r=6 c=2..7, reserved 157..159, r=5 c=8)
        "Семена пшеницы", "Огниво", "Кремень", "Кирпич", "Кость", "Алмаз. шлем",
        "", "", "", "Золотой нагрудник",
        // 161..170 (reserved 161, r=0..4 c=8 -> 162..166, unused 167..169, r=6 c=8 -> 170)
        "", "Нить", "Незер-кварц", "Ведро лавы", "Золотое яблоко", "Золотой шлем",
        "", "", "", "Золотые поножи",
        // 171..180 (r=7 c=0..7, reserved 179, r=7 c=8)
        "Яйцо: Зомби", "Яйцо: Скелет", "Яйцо: Блейз", "Огн. стержень", "Огн. порошок",
        "Жемчуг Края", "Око Края", "Сгусток магмы", "", "Золотые ботинки",
        // 181..190 (r=8 c=0..7, reserved 189, r=8 c=8)
        "Золотой меч", "Золотая лопата", "Золотая кирка", "Золотая мотыга", "Золотой топор",
        "Золотой самородок", "Золотой слиток", "Рудное золото", "", "Яйцо: Магма-куб"
    };

    // Все 81 уникальный предмет из items.png (временно убраны: кожаная броня 157..159,161, огн. шар 179, яйцо паука 189)
    public static final int[] CREATIVE_ITEMS = {
        101, 102, 103, 104, 105, 106, 107, 108, 109, 110,
        111, 112, 113, 114, 115, 116, 117, 118, 119, 120,
        121, 122, 123, 124, 125, 126, 127, 128, 129, 130,
        131, 132, 133, 134, 135, 136, 137, 138, 139, 140,
        141, 142, 143, 144, 145, 146, 147, 148, 149, 150,
        151, 152, 153, 154, 155, 156, 160, 162, 163, 164,
        165, 166, 170, 171, 172, 173, 174, 175, 176, 177,
        178, 180, 181, 182, 183, 184, 185, 186, 187, 188,
        190
    };

    public static String getItemName(int id) {
        if (id >= 1 && id < BLOCK_NAMES.length) return BLOCK_NAMES[id];
        if (id >= 101 && (id - 101) < ITEM_NAMES.length) return ITEM_NAMES[id - 101];
        return "Предмет #" + id;
    }


    private static int sc(int v, int hudSize) {
        return (v * hudSize + 50) / 100;
    }

    public static void drawHUD(Graphics g, int sw, int sh,
                               int[] invItem, int[] invCount, int selectedSlot,
                               Renderer3D renderer, boolean crouching,
                               int breakTicks, int breakMax,
                               boolean showFps, int fps,
                               boolean isCreative, int hp, int hunger, int hudSize) {
        if (hudSize < 50) hudSize = 50;
        if (hudSize > 300) hudSize = 300;

        boolean useSmall = (hudSize < 85);
        boolean useLarge = (hudSize >= 145);
        int fontH = useSmall ? 9 : (useLarge ? 13 : 11);
        int charW = useSmall ? 5 : (useLarge ? 7 : 6);
        if (useSmall) {
            g.setFont(Font.getFont(Font.FACE_SYSTEM, Font.STYLE_PLAIN, Font.SIZE_SMALL));
        } else if (useLarge) {
            g.setFont(Font.getFont(Font.FACE_SYSTEM, Font.STYLE_PLAIN, Font.SIZE_LARGE));
        } else {
            g.setFont(Font.getDefaultFont());
        }

        g.setColor(0xFFFFFFFF);
        int cx = sw / 2, cy = sh / 2;
        int arm = Math.max(2, sc(4, hudSize));
        int thick = (hudSize >= 150) ? Math.max(2, sc(1, hudSize)) : 1;
        if (thick <= 1) {
            g.drawLine(cx - arm, cy, cx + arm, cy);
            g.drawLine(cx, cy - arm, cx, cy + arm);
        } else {
            g.fillRect(cx - arm, cy - thick / 2, arm * 2 + 1, thick);
            g.fillRect(cx - thick / 2, cy - arm, thick, arm * 2 + 1);
        }

        if (breakTicks > 0 && breakMax > 0) {
            int bw = Math.min(sw - 8, Math.max(16, sc(40, hudSize)));
            int bh = Math.max(2, sc(4, hudSize));
            int pad = Math.max(1, sc(1, hudSize));
            int by = cy + Math.max(4, sc(8, hudSize));
            int fill = (breakTicks * bw) / breakMax;
            g.setColor(0xFF000000);
            g.fillRect(cx - bw / 2 - pad, by, bw + pad * 2, bh + pad * 2);
            g.setColor(0xFF4CAF50);
            g.fillRect(cx - bw / 2, by + pad, fill, bh);
        }

        int marginX = Math.max(2, sc(3, hudSize));
        int topY = Math.max(2, sc(4, hudSize));
        if (showFps) {
            String fStr = "FPS: " + fps;
            int fpsH = Math.max(fontH + 2, sc(14, hudSize));
            int fpsW = Math.min(sw - marginX * 2, Math.max(sc(54, hudSize), fStr.length() * charW + sc(6, hudSize)));
            g.setColor(0xFF000000);
            g.fillRect(marginX, topY, fpsW, fpsH);
            g.setColor(0xFF00FF00);
            g.drawString(fStr, marginX + Math.max(2, sc(3, hudSize)), topY + Math.max(1, (fpsH - fontH) / 2), Graphics.TOP | Graphics.LEFT);
            topY += fpsH + Math.max(1, sc(2, hudSize));
        }

        ScreenMessage.draw(g, sw, sh, topY, hudSize);

        int hotIdx = 25 + selectedSlot;
        int curItem = invItem[hotIdx];
        int curCnt = invCount[hotIdx];
        String info = (curItem > 0 && curCnt > 0) ? (getItemName(curItem) + " x" + curCnt) : "Пусто";
        if (crouching) info += " [Присед]";

        int gap = Math.max(1, sc(2, hudSize));
        int slotSize = Math.max(10, sc(22, hudSize));
        int maxSlotForWidth = (sw - 4 - 4 * gap) / 5;
        if (slotSize > maxSlotForWidth) {
            gap = 1;
            slotSize = Math.max(10, (sw - 2 - 4 * gap) / 5);
        }
        int totalW = 5 * slotSize + 4 * gap;
        int startX = (sw - totalW) / 2;
        int botMargin = Math.max(2, sc(4, hudSize));
        int barTopY = sh - slotSize - botMargin;

        if (!isCreative) {
            int statH = Math.max(4, sc(7, hudSize));
            int statGap = Math.max(1, sc(2, hudSize));
            int statPad = Math.max(1, sc(1, hudSize));
            int barW = Math.min(Math.max(20, sc(54, hudSize)), (totalW - statGap) / 2);
            int innerW = Math.max(1, barW - statPad * 2);
            int innerH = Math.max(1, statH - statPad * 2);
            int statY = barTopY - statH - statGap;

            g.setColor(0xFF000000);
            g.fillRect(startX, statY, barW, statH);
            g.setColor(0xFFE53935);
            g.fillRect(startX + statPad, statY + statPad, (hp * innerW) / 20, innerH);

            int rightX = startX + totalW - barW;
            g.setColor(0xFF000000);
            g.fillRect(rightX, statY, barW, statH);
            g.setColor(0xFFFB8C00);
            g.fillRect(rightX + statPad, statY + statPad, (hunger * innerW) / 20, innerH);
            barTopY = statY - Math.max(1, sc(1, hudSize));
        }

        int infoX = Math.max(2, sc(4, hudSize));
        int infoH = Math.max(fontH + 3, sc(16, hudSize));
        int infoW = Math.min(sw - infoX * 2, Math.max(sc(80, hudSize), info.length() * charW + sc(10, hudSize)));
        int infoY = barTopY - infoH - Math.max(1, sc(2, hudSize));
        g.setColor(0xFF000000);
        g.fillRect(infoX, infoY, infoW, infoH);
        g.setColor(0xFFFFFFFF);
        g.drawString(info, infoX + Math.max(2, sc(3, hudSize)), infoY + Math.max(1, (infoH - fontH) / 2), Graphics.TOP | Graphics.LEFT);

        drawHotbar(g, sw, sh, invItem, invCount, selectedSlot, renderer, hudSize);
        if (useSmall || useLarge) {
            g.setFont(Font.getDefaultFont());
        }
    }

    public static void drawHotbar(Graphics g, int sw, int sh,
                                  int[] invItem, int[] invCount, int selectedSlot, Renderer3D renderer, int hudSize) {
        if (hudSize < 50) hudSize = 50;
        if (hudSize > 300) hudSize = 300;
        int gap = Math.max(1, sc(2, hudSize));
        int slotSize = Math.max(10, sc(22, hudSize));
        int maxSlotForWidth = (sw - 4 - 4 * gap) / 5;
        if (slotSize > maxSlotForWidth) {
            gap = 1;
            slotSize = Math.max(10, (sw - 2 - 4 * gap) / 5);
        }
        int iconSize = Math.max(8, (slotSize * 16 + 11) / 22);
        if (iconSize > slotSize - 2) iconSize = Math.max(1, slotSize - 2);

        int totalW = 5 * slotSize + 4 * gap;
        int startX = (sw - totalW) / 2;
        int startY = sh - slotSize - Math.max(2, sc(4, hudSize));

        for (int i = 0; i < 5; i++) {
            int sx = startX + i * (slotSize + gap);
            int idx = 25 + i;
            drawScaledCell(g, sx, startY, slotSize, iconSize, invItem[idx], invCount[idx], renderer, i == selectedSlot);
        }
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

    private static void drawScaledCell(Graphics g, int sx, int sy, int size, int iconSize,
                                       int item, int count, Renderer3D renderer, boolean selected) {
        g.setColor(0xFF252525);
        g.fillRect(sx, sy, size, size);
        if (item > 0 && count > 0) {
            Image ic = renderer.getScaledIcon(item, iconSize);
            if (ic != null) {
                int off = (size - iconSize) / 2;
                g.drawImage(ic, sx + off, sy + off, Graphics.TOP | Graphics.LEFT);
            }
        }
        g.setColor(selected ? 0xFFFFFFFF : 0xFF777777);
        g.drawRect(sx, sy, size - 1, size - 1);
        if (selected && size >= 12) g.drawRect(sx + 1, sy + 1, size - 3, size - 3);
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
         clearBg(g, sw, sh, "MYCRAFT v1.0");
         String[] items = {"Играть", "Настройки", "Выйти"};
         int startY = Math.max(45, (sh - (items.length * 28)) / 2);
         for (int i = 0; i < items.length; i++) drawBtn(g, sw, items[i], startY + i * 28, menuIdx == i);
     }
     public static void drawDead(Graphics g, int sw, int sh) {
         g.setColor(0xFF3B0A0A);
         g.fillRect(0, 0, sw, sh);
         g.setColor(0xFFFFFFFF);
         g.drawString("ВЫ ПОГИБЛИ!", sw / 2, sh / 2 - 36, Graphics.TOP | Graphics.HCENTER);
         drawBtn(g, sw, "Возродиться [OK / 5]", sh / 2 - 6, true);
     }
 
    public static void drawSettings(Graphics g, int sw, int sh, boolean soundOn, boolean showFps,
                                    int resScale, int hudSize, int texDist, int lodDist, boolean camTapMode,
                                    boolean cheats, boolean inGame, int idx) {
        clearBg(g, sw, sh, "НАСТРОЙКИ");
        g.setFont(Font.getFont(Font.FACE_SYSTEM, Font.STYLE_PLAIN, Font.SIZE_SMALL));
        String resLabel;
        if (resScale == 100) resLabel = "100%";
        else if (resScale == 50) resLabel = "50%";
        else if (resScale == 25) resLabel = "25%";
        else if (resScale == 15) resLabel = "15%";
        else resLabel = "10%";

        boolean showCheatsBtn = (inGame && cheats);
        int count = showCheatsBtn ? 10 : 9;
        String[] labels = new String[count];
        labels[0] = "Звук: " + (soundOn ? "ВКЛ" : "ВЫКЛ");
        labels[1] = "Показ FPS: " + (showFps ? "ВКЛ" : "ВЫКЛ");
        labels[2] = "Разрешение: " + resLabel;
        labels[3] = "Размер HUD: " + hudSize + "% [OK]";
        labels[4] = "Текстуры: " + texDist + " [OK]";
        labels[5] = "ЛОДы: " + lodDist + " [OK]";
        labels[6] = "Камера: " + (camTapMode ? "Тыканье" : "Зажатие");
        labels[7] = "Читы: " + (cheats ? "ВКЛ" : "ВЫКЛ");
        if (showCheatsBtn) {
            labels[8] = "Меню читов";
            labels[9] = "Назад";
        } else {
            labels[8] = "Назад";
        }

        int startY = (sh >= 210) ? 24 : 22;
        int step = (sh >= 235) ? 20 : (sh >= 210 ? 18 : 17);
        int btnH = (sh >= 235) ? 21 : (sh >= 210 ? 17 : 15);
        int availH = sh - startY - 4;
        int maxVis = Math.max(1, availH / step);
        int scroll = 0;
        if (count > maxVis) {
            scroll = idx - maxVis + 1;
            if (scroll < 0) scroll = 0;
            if (scroll > count - maxVis) scroll = count - maxVis;
        }
        int end = Math.min(count, scroll + maxVis);
        for (int i = scroll; i < end; i++) {
            drawBtnH(g, sw, labels[i], startY + (i - scroll) * step, btnH, idx == i);
        }
        g.setFont(Font.getDefaultFont());
    }

    public static void drawCheatsMenu(Graphics g, int sw, int sh, int worldTime, boolean isCreative, int maxEntities, int idx) {
        clearBg(g, sw, sh, "МЕНЮ ЧИТОВ");
        drawBtn(g, sw, "Время (0-24000): " + worldTime + " [OK]", 45, idx == 0);
        drawBtn(g, sw, "Режим: " + (isCreative ? "Творческий" : "Выживание"), 73, idx == 1);
        drawBtn(g, sw, "Сущности (2-256): " + maxEntities + " [OK]", 101, idx == 2);
        drawBtn(g, sw, "Назад", 129, idx == 3);
    }

    public static void drawWorlds(Graphics g, int sw, int sh, Vector worlds, int idx) {
        clearBg(g, sw, sh, "СПИСОК МИРОВ");
        drawBtn(g, sw, "+ Создать мир", 38, idx == 0);
        for (int i = 0; i < worlds.size(); i++) drawBtn(g, sw, (String) worlds.elementAt(i), 64 + i * 25, idx == i + 1);
        g.drawString("* - Удалить | # - Назад", 6, sh - 18, Graphics.TOP | Graphics.LEFT);
    }

    public static void drawDeleteConfirm(Graphics g, int sw, int sh, String worldName) {
        clearBg(g, sw, sh, "УДАЛЕНИЕ МИРА");
        g.drawString("Удалить мир:", sw / 2, 55, Graphics.TOP | Graphics.HCENTER);
        g.drawString("\"" + worldName + "\"?", sw / 2, 75, Graphics.TOP | Graphics.HCENTER);
        drawBtn(g, sw, "OK / 5 — Удалить", 105, true);
        drawBtn(g, sw, "# — Отмена", 133, false);
    }

    public static void drawCreate(Graphics g, int sw, int sh, String name, int wSize, int tpl,
                                  boolean creative, String pat, int idx) {
        clearBg(g, sw, sh, "НОВЫЙ МИР");
        drawBtn(g, sw, "Имя: " + name + " [OK]", 32, idx == 0);
        drawBtn(g, sw, "Размер: " + wSize + "x" + wSize + " [OK]", 56, idx == 1);
        String tName = (tpl == 0) ? "Обычный" : (tpl == 1 ? "Плоский" : "Кастом");
        drawBtn(g, sw, "Шаблон: " + tName, 80, idx == 2);
        drawBtn(g, sw, "Режим: " + (creative ? "Творческий" : "Выживание"), 104, idx == 3);
        String patLabel = (tpl == 2) ? (pat + " [OK]") : "[неактивно]";
        drawBtn(g, sw, "Слои: " + patLabel, 128, idx == 4);
        drawBtn(g, sw, "СОЗДАТЬ И ИГРАТЬ", 154, idx == 5);
        g.drawString("OK/5 - выбрать | # - назад", 6, sh - 18, Graphics.TOP | Graphics.LEFT);
    }

    public static void drawPause(Graphics g, int sw, int sh, int idx) {
        clearBg(g, sw, sh, "ПАУЗА");
        drawBtn(g, sw, "Продолжить", 45, idx == 0);
        drawBtn(g, sw, "Настройки", 73, idx == 1);
        drawBtn(g, sw, "Выйти в меню", 101, idx == 2);
    }

    public static void drawInv(Graphics g, int sw, int sh, boolean isCreative, int tab, int cursor, int heldSlot,
                               int dropHoldTicks, int dropHoldMax,
                               int[] invItem, int[] invCount, int[] armorItem, int activeMenuSlot,
                               int[] craftItem, int[] craftCount, int craftOutItem, int craftOutCount,
                               Renderer3D renderer) {
        g.setColor(0xFF1E1E1E);
        g.fillRect(0, 0, sw, sh);

        g.setFont(Font.getFont(Font.FACE_SYSTEM, Font.STYLE_PLAIN, Font.SIZE_SMALL));
        String[] tabs = isCreative ? new String[]{"Сумка", "Блоки", "Вещи", "Крафт", "Броня"}
                                   : new String[]{"Сумка", "Крафт", "Броня"};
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
                label = (heldSlot != -1) ? "OK — удалить предмет" : "Корзина (перенеси сюда)";
            } else {
                int it = invItem[cursor];
                label = (it > 0 && invCount[cursor] > 0) ? (getItemName(it) + " x" + invCount[cursor] + " [держ.OK]") : "Пустой слот";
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
                label = (it > 0) ? (getItemName(it) + " x" + craftCount[cursor]) : "Сетка 2x2 [OK]";
            } else {
                label = (craftOutItem > 0) ? (getItemName(craftOutItem) + " x" + craftOutCount) : "Рецепты 2x2";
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
            String[] armorNames = {"Шлем", "Нагрудник", "Поножи", "Ботинки"};
            label = armorNames[cursor] + ": " + getItemName(armorItem[cursor]);
        }
        g.setColor(0xFFFFFFFF);
        g.drawString(label, sw / 2, sh - 64, Graphics.TOP | Graphics.HCENTER);
        drawDualBar(g, sw, sh, invItem, invCount, activeMenuSlot, renderer);
    }

    public static void drawChest(Graphics g, int sw, int sh, int cursor,
                                 int[] chestItem, int[] chestCount,
                                 int[] invItem, int[] invCount, int activeMenuSlot, Renderer3D renderer) {
        clearBg(g, sw, sh, "СУНДУК (5x7)");
        int cell = 17;
        int startX = (sw - (7 * cell + 12)) / 2;
        int startY = 25;
        for (int i = 0; i < 35; i++) {
            int r = i / 7, c = i % 7;
            drawCell(g, startX + c * (cell + 2), startY + r * (cell + 1), cell,
                     chestItem[i], chestCount[i], renderer, cursor == i, false, false);
        }
        int it = chestItem[cursor];
        String label = (it > 0 && chestCount[cursor] > 0) ? (getItemName(it) + " x" + chestCount[cursor]) : "Пусто [OK]";
        g.setColor(0xFFFFFFFF);
        g.drawString(label, sw / 2, sh - 64, Graphics.TOP | Graphics.HCENTER);
        drawDualBar(g, sw, sh, invItem, invCount, activeMenuSlot, renderer);
    }

    public static void drawWorkbench(Graphics g, int sw, int sh, int cursor,
                                     int[] wbItem, int[] wbCount, int wbOutItem, int wbOutCount,
                                     int[] invItem, int[] invCount, int activeMenuSlot, Renderer3D renderer) {
        clearBg(g, sw, sh, "ВЕРСТАК (3x3)");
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
            label = (it > 0) ? (getItemName(it) + " x" + wbCount[cursor]) : "Ячейка (OK)";
        } else {
            label = (wbOutItem > 0) ? ("Забрать: " + getItemName(wbOutItem) + " x" + wbOutCount) : "Пусто";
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
        clearBg(g, sw, sh, "ПЕЧКА");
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

        String label;
        if (cursor == 0) label = "Сырьё: " + (inItem > 0 ? getItemName(inItem) + " x" + inCount : "Пусто");
        else if (cursor == 1) label = "Топливо: " + (fuelItem > 0 ? getItemName(fuelItem) + " x" + fuelCount : "Пусто");
        else label = "Выход: " + (outItem > 0 ? getItemName(outItem) + " x" + outCount : "Пусто");

        g.setColor(0xFFFFFFFF);
        g.drawString(label, sw / 2, sh - 64, Graphics.TOP | Graphics.HCENTER);
        drawDualBar(g, sw, sh, invItem, invCount, activeMenuSlot, renderer);
    }

    public static void drawChat(Graphics g, int sw, int sh, ChatSystem chat) {
        clearBg(g, sw, sh, "ЧАТ И КОМАНДЫ");
        int y = 34;
        for (int i = 0; i < chat.log.size(); i++) {
            g.setColor(0xFFCCCCCC);
            g.drawString((String) chat.log.elementAt(i), 8, y, Graphics.TOP | Graphics.LEFT);
            y += 14;
        }

        Vector sugs = chat.getFilteredSuggestions();
        if (sugs.size() > 0) {
            int sy = sh - 68;
            int show = Math.min(3, sugs.size());
            for (int i = 0; i < show; i++) {
                int idx = (chat.sugIdx + i) % sugs.size();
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
        String disp = chat.draft.length() > 0 ? chat.draft : "[OK — открыть клавиатуру]";
        g.drawString(disp, 12, sh - 40, Graphics.TOP | Graphics.LEFT);

        g.drawString("R - вставка | 5 - отправка | # - выход", 6, sh - 18, Graphics.TOP | Graphics.LEFT);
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
        drawBtnH(g, sw, text, y, 21, sel);
    }

    private static void drawBtnH(Graphics g, int sw, String text, int y, int h, boolean sel) {
        g.setColor(sel ? 0xFF388E3C : 0xFF333333);
        g.fillRect(12, y, sw - 24, h);
        g.setColor(0xFFFFFFFF);
        g.drawRect(12, y, sw - 24, h);
        g.drawString(text, 18, y + Math.max(1, (h - 14) / 2), Graphics.TOP | Graphics.LEFT);
    }
}