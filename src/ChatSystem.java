import java.util.Vector;

public class ChatSystem {
    public static final String[] SUGGESTIONS = {
        "/gm 0", "/gm 1", "/gm s", "/gm c",
        "/time set 0", "/time set 6000", "/time set 13000", "/time set 18000",
        "/gamerule entitycount 20", "/gamerule entitycount 64",
        "/give grass 64", "/give dirt 64", "/give stone 64", "/give log 64", "/give leaves 64",
        "/give diamond_ore 64", "/give iron_ore 64", "/give coal_ore 64", "/give cobblestone 64", "/give planks 64"
    };

    public Vector log = new Vector();
    public String draft = "";
    public int sugIdx = 0;

    public void addMsg(String msg) {
        log.addElement(msg);
        if (log.size() > 6) log.removeElementAt(0);
    }

    public Vector getFilteredSuggestions() {
        Vector res = new Vector();
        if (!draft.startsWith("/")) return res;
        String low = draft.toLowerCase();
        for (int i = 0; i < SUGGESTIONS.length; i++) {
            if (SUGGESTIONS[i].startsWith(low)) res.addElement(SUGGESTIONS[i]);
        }
        return res;
    }

    public void insertSelectedSuggestion() {
        Vector list = getFilteredSuggestions();
        if (list.size() == 0) return;
        if (sugIdx >= list.size()) sugIdx = 0;
        String chosen = (String) list.elementAt(sugIdx);
        int nextSpace = chosen.indexOf(' ', draft.length());
        if (nextSpace != -1) draft = chosen.substring(0, nextSpace + 1);
        else draft = chosen;
        sugIdx = 0;
    }

    public void submit(GameCanvas game) {
        String text = draft.trim();
        draft = "";
        sugIdx = 0;
        if (text.length() == 0) return;

        if (!text.startsWith("/")) {
            addMsg("<Игрок> " + text);
            return;
        }
        if (!game.cheatsEnabled) {
            addMsg("Читы выключены в настройках!");
            return;
        }

        Vector args = splitSpaces(text);
        String cmd = ((String) args.elementAt(0)).toLowerCase();

        if (cmd.equals("/gm")) {
            if (args.size() < 2) { addMsg("Исп: /gm <0|1|s|c>"); return; }
            String m = ((String) args.elementAt(1)).toLowerCase();
            if (m.equals("0") || m.equals("s") || m.equals("survival")) {
                game.setGameMode(false);
                addMsg("Режим: Выживание");
            } else if (m.equals("1") || m.equals("c") || m.equals("creative")) {
                game.setGameMode(true);
                addMsg("Режим: Творческий");
            } else {
                addMsg("Неизвестный режим: " + m);
            }
        } else if (cmd.equals("/time")) {
            if (args.size() >= 3 && ((String) args.elementAt(1)).equalsIgnoreCase("set")) {
                try {
                    int t = Integer.parseInt((String) args.elementAt(2));
                    if (t < 0) t = 0;
                    if (t > 24000) t = t % 24000;
                    game.worldTime = t;
                    addMsg("Время установлено: " + t);
                } catch (Exception e) {
                    addMsg("Ошибка числа времени");
                }
            } else {
                addMsg("Исп: /time set <0-24000>");
            }
        } else if (cmd.equals("/give")) {
            if (args.size() < 2) { addMsg("Исп: /give <блок> [кол-во]"); return; }
            String bName = ((String) args.elementAt(1)).toLowerCase();
            int id = WorldGen.getItemIdByName(bName);
            if (id == 0) { addMsg("Неизвестный блок: " + bName); return; }
            int count = 1;
            if (args.size() >= 3) {
                try {
                    count = Integer.parseInt((String) args.elementAt(2));
                    if (count < 1) count = 1;
                    if (count > 64) count = 64;
                } catch (Exception e) { count = 1; }
            }
            for (int i = 0; i < count; i++) game.addItemToInventory(id);
            addMsg("Выдано: " + bName + " x" + count);
        } else if (cmd.equals("/gamerule")) {
            if (args.size() < 3) {
                addMsg("Исп: /gamerule entitycount <2-256>");
                return;
            }
            String rule = ((String) args.elementAt(1)).toLowerCase();
            if (rule.equals("entitycount")) {
                try {
                    int val = Integer.parseInt((String) args.elementAt(2));
                    if (val < 2 || val > 256) {
                        addMsg("Значение: от 2 до 256!");
                        return;
                    }
                    game.maxEntities = val;
                    addMsg("entitycount = " + val);
                } catch (Exception e) {
                    addMsg("Ошибка числа (2-256)");
                }
            } else {
                addMsg("Неизвестное правило: " + rule);
            }
        } else {
            addMsg("Неизвестная команда: " + cmd);
        }
    }

    private Vector splitSpaces(String s) {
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