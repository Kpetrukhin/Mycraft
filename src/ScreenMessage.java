import javax.microedition.lcdui.Font;
import javax.microedition.lcdui.Graphics;

public class ScreenMessage {
    public static final long DURATION_MS = 2000L;
    private static final int MAX_MESSAGES = 3;

    // Шаблоны и тексты экранных сообщений
    public static String MSG_CHEATS_DISABLED = "Читы выключены в настройках!";
    public static String MSG_USAGE_GM = "Исп: /gm <0|1|s|c>";
    public static String MSG_MODE_SURVIVAL = "Режим: Выживание";
    public static String MSG_MODE_CREATIVE = "Режим: Творческий";
    public static String MSG_UNKNOWN_MODE = "Неизвестный режим: ";
    public static String MSG_TIME_SET = "Время установлено: ";
    public static String MSG_ERR_TIME = "Ошибка числа времени";
    public static String MSG_USAGE_TIME = "Исп: /time set <0-24000>";
    public static String MSG_USAGE_GIVE = "Исп: /give <блок> [кол-во]";
    public static String MSG_UNKNOWN_BLOCK = "Неизвестный блок: ";
    public static String MSG_GIVEN = "Выдано: ";
    public static String MSG_USAGE_GAMERULE = "Исп: /gamerule <entitycount|keepinventory> <знач>";
    public static String MSG_USAGE_ENTITYCOUNT = "Исп: /gamerule entitycount <2-256>";
    public static String MSG_USAGE_KEEPINVENTORY = "Исп: /gamerule keepinventory <true|false>";
    public static String MSG_KEEPINVENTORY_SET = "keepinventory = ";
    public static String MSG_ERR_RANGE_2_256 = "Значение: от 2 до 256!";
    public static String MSG_ENTITYCOUNT_SET = "entitycount = ";
    public static String MSG_ERR_NUM_2_256 = "Ошибка числа (2-256)";
    public static String MSG_UNKNOWN_RULE = "Неизвестное правило: ";
    public static String MSG_UNKNOWN_CMD = "Неизвестная команда: ";
    public static String MSG_PLAYER_PREFIX = "<Игрок> ";
    public static String MSG_ENTITY_LIMIT = "Лимит сущностей: ";
    public static String MSG_ARROW_LIMIT = "Лимит стрел: ";
    public static String MSG_NO_ARROWS = "Нет стрел!";
    public static String MSG_SPAWNER_SET = "Спавнер обновлён";
    public static String MSG_PORTAL_LIT = "Портал в Ад зажжён!";
    public static String MSG_ENTER_NETHER = "Вы попали в Ад!";
    public static String MSG_ENTER_END = "Вы попали в Энд!";
    public static String MSG_ENTER_OVERWORLD = "Вы вернулись в обычный мир";
    public static String MSG_USAGE_SUMMON = "Исп: /summon <моб> [кол-во]";
    public static String MSG_UNKNOWN_MOB = "Неизвестный моб: ";
    public static String MSG_SUMMONED = "Заспавнено: ";
    public static String MSG_CRYSTAL_NEED_BASE = "Нужен обсидиан или бедрок!";
    public static String MSG_DRAGON_DEFEATED = "Дракон Края повержен!";
    public static String MSG_END_EYE_INSERTED = "Око Края вставлено";
    public static String MSG_END_PORTAL_LIT = "Портал в Энд активирован!";
    public static String MSG_END_FRAME_NOT_FOUND = "Рамка портала не найдена!";

    public static void applyLanguage(boolean en) {
        if (en) {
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

    private static String[] messages = new String[MAX_MESSAGES];
    private static long[] expireTimes = new long[MAX_MESSAGES];
    private static int count = 0;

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
        return mob + " x" + amount + (MenuUI.langEn ? " (limit " : " (лимит ") + limit + ")";
    }

    public static void show(String text) {
        if (text == null || text.length() == 0) return;
        long now = System.currentTimeMillis();
        pruneExpired(now);

        for (int i = 0; i < count; i++) {
            if (messages[i].equals(text)) {
                expireTimes[i] = now + DURATION_MS;
                return;
            }
        }

        if (count >= MAX_MESSAGES) {
            for (int i = 1; i < MAX_MESSAGES; i++) {
                messages[i - 1] = messages[i];
                expireTimes[i - 1] = expireTimes[i];
            }
            count = MAX_MESSAGES - 1;
        }
        messages[count] = text;
        expireTimes[count] = now + DURATION_MS;
        count++;
    }

    public static void clear() {
        for (int i = 0; i < MAX_MESSAGES; i++) {
            messages[i] = null;
            expireTimes[i] = 0L;
        }
        count = 0;
    }

    public static boolean hasActive() {
        pruneExpired(System.currentTimeMillis());
        return count > 0;
    }

    private static void pruneExpired(long now) {
        int write = 0;
        for (int read = 0; read < count; read++) {
            if (messages[read] != null && now < expireTimes[read]) {
                messages[write] = messages[read];
                expireTimes[write] = expireTimes[read];
                write++;
            }
        }
        for (int i = write; i < count; i++) {
            messages[i] = null;
            expireTimes[i] = 0L;
        }
        count = write;
    }

    public static void draw(Graphics g, int sw, int sh, int startY, int hs) {
        long now = System.currentTimeMillis();
        pruneExpired(now);
        if (count == 0) return;

        int fSz = (sw <= 176 || hs < 85) ? Font.SIZE_SMALL : (hs >= 145 ? Font.SIZE_LARGE : Font.SIZE_MEDIUM);
        int lineH = Math.max(10, ((fSz == Font.SIZE_SMALL ? 12 : (fSz == Font.SIZE_LARGE ? 16 : 14)) * hs + 50) / 100);
        int charW = fSz == Font.SIZE_SMALL ? 5 : (fSz == Font.SIZE_LARGE ? 7 : 6);
        int padX = Math.max(2, (3 * hs + 50) / 100);
        g.setFont(Font.getFont(Font.FACE_SYSTEM, Font.STYLE_PLAIN, fSz));

        int y = startY, maxW = sw - padX * 2;
        for (int i = 0; i < count; i++) {
            String msg = messages[i];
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
}
