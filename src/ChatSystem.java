import java.util.Vector;

public class ChatSystem {
    public static final String[] SUGGESTIONS = {
        "/gm 0", "/gm 1", "/gm s", "/gm c",
        "/time set 0", "/time set 6000", "/time set 13000", "/time set 18000",
        "/gamerule entitycount 20", "/gamerule entitycount 64",
        "/gamerule keepinventory true", "/gamerule keepinventory false",
        "/summon chicken 1", "/summon pig 1", "/summon zombie 1",
        "/summon skeleton 1", "/summon blaze 1", "/summon magma 1",
        "/summon enderman 1", "/summon spider 1", "/summon crystal 1", "/summon dragon 1",
        "/give grass 64", "/give dirt 64", "/give stone 64", "/give log 64", "/give leaves 64",
        "/give birch_log 64", "/give birch_leaves 64", "/give furnace 64",
        "/give diamond_ore 64", "/give iron_ore 64", "/give coal_ore 64",
        "/give cobblestone 64", "/give planks 64", "/give sand 64", "/give birch_planks 64",
        "/give workbench 64", "/give iron_block 64", "/give water 64", "/give chest 64",
        "/give gravel 64", "/give bricks 64", "/give clay 64", "/give diamond_block 64",
        "/give farmland 64", "/give farmland_wet 64", "/give sandstone 64",
        "/give smooth_sandstone 64", "/give bedrock 64", "/give obsidian 64",
        "/give netherrack 64", "/give lava 64",
        "/give wheat_stage1 64", "/give wheat_stage2 64", "/give wheat_stage3 64", "/give wheat_crop 64",
        "/give fire 64", "/give glass 64", "/give tall_grass 64", "/give torch 64",
        "/give cactus 64", "/give door 64", "/give ladder 64", "/give portal 64",
        "/give nether_bricks 64", "/give chiseled_nether_bricks 64", "/give cracked_nether_bricks 64",
        "/give nether_gold_ore 64", "/give raw_gold_block 64", "/give raw_iron_block 64",
        "/give nether_quartz_ore 64", "/give quartz_block 64", "/give quartz_pillar 64",
        "/give quartz_bricks 64", "/give end_stone 64", "/give spawner 64", "/give oak_sapling 64", "/give cobweb 64",
        "/give end_portal_frame 64", "/give end_portal_frame_eye 64", "/give end_portal 64",
        "/give stick 64", "/give string 64", "/give feather 64", "/give porkchop 64", "/give cooked_porkchop 64",
        "/give chicken 64", "/give cooked_chicken 64", "/give apple 64", "/give golden_apple 64",
        "/give bread 64", "/give wheat 64", "/give seeds 64", "/give rotten_flesh 64",
        "/give bone 64", "/give arrow 64", "/give bow 1", "/give flint_and_steel 1",
        "/give flint 64", "/give clay_ball 64", "/give brick 64",
        "/give coal 64", "/give charcoal 64", "/give raw_iron 64", "/give iron_nugget 64",
        "/give iron_ingot 64", "/give raw_gold 64", "/give gold_nugget 64", "/give gold_ingot 64",
        "/give diamond 64", "/give nether_quartz 64",
        "/give blaze_rod 64", "/give blaze_powder 64", "/give ender_pearl 64",
        "/give ender_eye 64", "/give magma_cream 64",
        "/give bucket 1", "/give water_bucket 1", "/give lava_bucket 1",
        "/give wood_sword 1", "/give wood_pickaxe 1", "/give wood_axe 1", "/give wood_shovel 1", "/give wood_hoe 1",
        "/give stone_sword 1", "/give stone_pickaxe 1", "/give stone_axe 1", "/give stone_shovel 1", "/give stone_hoe 1",
        "/give iron_sword 1", "/give iron_pickaxe 1", "/give iron_axe 1", "/give iron_shovel 1", "/give iron_hoe 1",
        "/give golden_sword 1", "/give golden_pickaxe 1", "/give golden_axe 1", "/give golden_shovel 1", "/give golden_hoe 1",
        "/give diamond_sword 1", "/give diamond_pickaxe 1", "/give diamond_axe 1", "/give diamond_shovel 1", "/give diamond_hoe 1",
        "/give iron_helmet 1", "/give iron_chestplate 1", "/give iron_leggings 1", "/give iron_boots 1",
        "/give golden_helmet 1", "/give golden_chestplate 1", "/give golden_leggings 1", "/give golden_boots 1",
        "/give diamond_helmet 1", "/give diamond_chestplate 1", "/give diamond_leggings 1", "/give diamond_boots 1",
        "/give spawn_chicken 64", "/give spawn_pig 64", "/give spawn_zombie 64",
        "/give spawn_skeleton 64", "/give spawn_blaze 64", "/give spawn_magma 64",
        "/give end_crystal 64"
    };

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