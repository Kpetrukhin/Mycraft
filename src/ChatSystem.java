import java.util.Vector;

public class ChatSystem {
    private static final String NON_GIVE =
        "/gm 0;/gm 1;/gm s;/gm c;/time set 0;/time set 6000;/time set 13000;/time set 18000;" +
        "/gamerule entitycount 20;/gamerule entitycount 64;/gamerule keepinventory true;/gamerule keepinventory false;" +
        "/summon chicken 1;/summon pig 1;/summon zombie 1;/summon skeleton 1;/summon blaze 1;/summon magma 1;" +
        "/summon enderman 1;/summon spider 1;/summon crystal 1;/summon dragon 1";

    public Vector log = new Vector();
    public String draft = "";
    public int sugIdx = 0;

    public void addMsg(String msg) {
        log.addElement(msg);
        if (log.size() > 6) log.removeElementAt(0);
        ScreenMessage.show(msg);
    }

    public Vector getFilteredSuggestions() {
        Vector res = new Vector();
        if (!draft.startsWith("/")) return res;
        String low = draft.toLowerCase();
        String[] cmds = WorldGen.splitChar(NON_GIVE, ';');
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
            addMsg(ScreenMessage.playerChat(text));
            return;
        }
        if (!game.cheatsEnabled) {
            addMsg(ScreenMessage.MSG_CHEATS_DISABLED);
            return;
        }

        Vector args = splitSpaces(text);
        String cmd = ((String) args.elementAt(0)).toLowerCase();

        if (cmd.equals("/gm")) {
            if (args.size() < 2) { addMsg(ScreenMessage.MSG_USAGE_GM); return; }
            String m = ((String) args.elementAt(1)).toLowerCase();
            if (m.equals("0") || m.equals("s") || m.equals("survival")) {
                game.setGameMode(false);
                addMsg(ScreenMessage.MSG_MODE_SURVIVAL);
            } else if (m.equals("1") || m.equals("c") || m.equals("creative")) {
                game.setGameMode(true);
                addMsg(ScreenMessage.MSG_MODE_CREATIVE);
            } else {
                addMsg(ScreenMessage.unknownMode(m));
            }
        } else if (cmd.equals("/time")) {
            if (args.size() >= 3 && ((String) args.elementAt(1)).equalsIgnoreCase("set")) {
                try {
                    int t = Integer.parseInt((String) args.elementAt(2));
                    if (t < 0) t = 0;
                    if (t > 24000) t = t % 24000;
                    game.worldTime = t;
                    addMsg(ScreenMessage.timeSet(t));
                } catch (Exception e) {
                    addMsg(ScreenMessage.MSG_ERR_TIME);
                }
            } else {
                addMsg(ScreenMessage.MSG_USAGE_TIME);
            }
        } else if (cmd.equals("/give")) {
            if (args.size() < 2) { addMsg(ScreenMessage.MSG_USAGE_GIVE); return; }
            String bName = ((String) args.elementAt(1)).toLowerCase();
            int id = WorldGen.getItemIdByName(bName);
            if (id == 0) {
                try {
                    int numId = Integer.parseInt(bName);
                    if ((numId >= 1 && numId < MenuUI.BLOCK_NAMES.length) ||
                        (numId >= 101 && (numId - 101) < MenuUI.ITEM_NAMES.length)) {
                        id = numId;
                    }
                } catch (Exception e) {}
            }
            if (id == 0) { addMsg(ScreenMessage.unknownBlock(bName)); return; }
            int count = 1;
            if (args.size() >= 3) {
                try {
                    count = Integer.parseInt((String) args.elementAt(2));
                    if (count < 1) count = 1;
                    if (count > 64) count = 64;
                } catch (Exception e) { count = 1; }
            }
            for (int i = 0; i < count; i++) game.addItemToInventory(id);
            addMsg(ScreenMessage.given(bName, count));
        } else if (cmd.equals("/summon")) {
            if (args.size() < 2) { addMsg(ScreenMessage.MSG_USAGE_SUMMON); return; }
            String mobName = ((String) args.elementAt(1)).toLowerCase();
            int mobType = Mob.getMobTypeByName(mobName);
            if (mobType == -1) { addMsg(ScreenMessage.unknownMob(mobName)); return; }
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
                addMsg(ScreenMessage.entityLimit(game.maxEntities));
            } else if (spawned < count) {
                addMsg(ScreenMessage.summonedLimited(mobName, spawned, game.maxEntities));
            } else {
                addMsg(ScreenMessage.summoned(mobName, spawned));
            }
        } else if (cmd.equals("/gamerule")) {
            if (args.size() < 2) {
                addMsg(ScreenMessage.MSG_USAGE_GAMERULE);
                return;
            }
            String rule = ((String) args.elementAt(1)).toLowerCase();
            if (rule.equals("entitycount")) {
                if (args.size() < 3) {
                    addMsg(ScreenMessage.MSG_USAGE_ENTITYCOUNT);
                    return;
                }
                try {
                    int val = Integer.parseInt((String) args.elementAt(2));
                    if (val < 2 || val > 256) {
                        addMsg(ScreenMessage.MSG_ERR_RANGE_2_256);
                        return;
                    }
                    game.maxEntities = val;
                    game.savePlayerState();
                    addMsg(ScreenMessage.entityCountSet(val));
                } catch (Exception e) {
                    addMsg(ScreenMessage.MSG_ERR_NUM_2_256);
                }
            } else if (rule.equals("keepinventory")) {
                if (args.size() < 3) {
                    addMsg(ScreenMessage.keepInventorySet(game.keepInventory));
                    return;
                }
                String v = ((String) args.elementAt(2)).toLowerCase();
                if (v.equals("true") || v.equals("1") || v.equals("on")) {
                    game.keepInventory = true;
                    game.savePlayerState();
                    addMsg(ScreenMessage.keepInventorySet(true));
                } else if (v.equals("false") || v.equals("0") || v.equals("off")) {
                    game.keepInventory = false;
                    game.savePlayerState();
                    addMsg(ScreenMessage.keepInventorySet(false));
                } else {
                    addMsg(ScreenMessage.MSG_USAGE_KEEPINVENTORY);
                }
            } else {
                addMsg(ScreenMessage.unknownRule(rule));
            }
        } else {
            addMsg(ScreenMessage.unknownCommand(cmd));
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