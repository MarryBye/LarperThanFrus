package com.larper.wod.client;

import static com.larper.wod.client.WodClient.*;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;

import net.minecraft.client.gui.GuiMainMenu;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.settings.KeyBinding;
import net.minecraft.util.ScreenShotHelper;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.larper.wod.Msg;
import com.larper.wod.Wod;
import com.larper.wod.game.Scene;

import cpw.mods.fml.client.FMLClientHandler;
import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;

/** Development only (-Dwod.autotest=host|mate|guest|late|look, see tools/play.js), left out of the released jar: a player without hands. */
public class AutoTest {

    private final String role = System.getProperty("wod.autotest");
    private final Random r = new Random(role.hashCode());
    private int ticks, stage, since, shots, idle;
    private String shot, before, lastScene = "", lastPhase = "", lastShot = "";
    private boolean started, over;
    private final Set<String> done = new HashSet<>(), seen = new HashSet<>();
    private int turns, sinceScene;

    public AutoTest() {
        FMLCommonHandler.instance()
            .bus()
            .register(this);
        MC.gameSettings.pauseOnLostFocus = false;
        MC.gameSettings.renderDistanceChunks = 4;
        MC.gameSettings.limitFramerate = Integer.getInteger("wod.fps", 30);
        MC.gameSettings.enableVsync = false;
    }

    private void say(String s) {
        Wod.LOG.info("[autotest] " + role + " " + s);
    }

    private void check(String what, boolean ok) {
        say((ok ? "PASS " : "FAIL ") + what);
    }

    private void connect() {
        FMLClientHandler.instance()
            .setupServerList();
        FMLClientHandler.instance()
            .connectToServer(new GuiMainMenu(), new ServerData("test", "localhost:" + Integer.getInteger("wod.port")));
    }

    private void shoot(String name) {
        if (!seen.add(name)) return;
        shot = name;
        say("sound at " + name + ": " + Audio.heard());
    }

    @SubscribeEvent
    public void onFrame(TickEvent.RenderTickEvent e) {
        if (e.phase != TickEvent.Phase.END || shot == null) return;
        if (shot.matches("81_[0-9]+")) arms(Integer.parseInt(shot.substring(3)));
        if (shot.matches("80_[0-9]+")) gallery(Integer.parseInt(shot.substring(3)));
        ScreenShotHelper.saveScreenshot(MC.mcDataDir, role + "_" + shot + ".png", MC.displayWidth, MC.displayHeight, MC.getFramebuffer());
        shot = null;
    }

    private String where() {
        int items = 0;
        for (net.minecraft.item.ItemStack q : MC.thePlayer.inventory.mainInventory) if (q != null) items += q.stackSize;
        return MC.thePlayer.dimension + " " + Math.round(MC.thePlayer.posX * 2) / 2.0 + " " + Math.round(MC.thePlayer.posZ * 2) / 2.0 + " items " + items + " level " + MC.thePlayer.experienceLevel + " " + MC.playerController.isInCreativeMode() + " food " + MC.thePlayer.getFoodStats()
            .getFoodLevel();
    }

    private void next() {
        stage++;
        since = 0;
    }

    private void bye(int code) {
        say("END");
        Audio.stop();
        FMLCommonHandler.instance()
            .exitJava(code, false);
    }

    @SubscribeEvent
    public void onTick(TickEvent.ClientTickEvent e) {
        if (e.phase != TickEvent.Phase.END || over) return;
        ticks++;
        since++;
        try {
            if (stage == 0) {
                if (since > 20) {
                    connect();
                    next();
                }
            } else if (stage == 1) {
                if (MC.theWorld != null && MC.thePlayer != null && since > 60) {
                    say("JOINED " + where());
                    next();
                } else if (since > 1200) throw new IllegalStateException("never joined");
            } else if (role.equals("late")) late();
            else play();
        } catch (Exception x) {
            Wod.LOG.error("[autotest] FAIL " + role, x);
            over = true;
            bye(1);
        }
    }

    /** Came after the start: an ordinary Minecraft and nothing else. */
    private void late() {
        if (stage == 2) {
            before = where();
            check("stays in the usual world", !active && MC.thePlayer.dimension == 0 && MC.currentScreen == null);
            KeyBinding.setKeyBindState(MC.gameSettings.keyBindForward.getKeyCode(), true);
            next();
        } else if (stage == 3 && since > 40) {
            KeyBinding.setKeyBindState(MC.gameSettings.keyBindForward.getKeyCode(), false);
            check("walks as usual: " + before + " -> " + where(), !before.equals(where()));
            MC.thePlayer.sendChatMessage("late player is here");
            shoot("world");
            next();
        } else if (stage == 4) {
            if (active || MC.thePlayer.dimension != 0) throw new IllegalStateException("dragged into the game");
            if (since > 600) {
                check("was never disturbed", true);
                next();
                bye(0);
            }
        }
    }

    private void play() {
        if (stage == 2) {
            if (!active) before = MC.thePlayer.dimension == 0 ? where() : before;
            else {
                started = true;
                next();
                check("taken to the table from " + before, true);
            }
        } else if (stage == 3) {
            if (active) {
                if (MC.currentScreen != screen) throw new IllegalStateException("foreign screen " + MC.currentScreen);
                if (role.equals("look")) look();
                else {
                    if (ticks % 2 == 0) bot();
                    int turn = i(state, "turn");
                    if (role.equals("mate") && turn >= 2 && sinceScene > 55 && !Stage.flying()) {
                        say("pulls the plug on turn " + turn);
                        MC.theWorld.sendQuittingDisconnectingPacket();
                        MC.loadWorld(null);
                        MC.displayGuiScreen(new GuiMainMenu());
                        stage = 9;
                        since = 0;
                    } else if (role.equals("guest") && turn >= 3) {
                        say("leaves by the menu on turn " + turn);
                        quit();
                        next();
                    }
                }
            } else {
                say("game is over");
                next();
            }
        } else if (stage == 4 && since > 60) {
            say("calls of other mods held back: " + com.larper.wod.Quiet.held);
            check("home again: " + before + " = " + where(), before.equals(where()) && !active && MC.currentScreen == null);
            shoot("home");
            next();
        } else if (stage == 5 && since > 20) {
            if (active) throw new IllegalStateException("still at the table");
            if (!role.equals("guest") || since > 200) {
                next();
                bye(0);
            }
        } else if (stage == 9 && since > 60) {
            check("off when disconnected", !active);
            connect();
            stage = 10;
            since = 0;
        } else if (stage == 10 && MC.theWorld != null && MC.thePlayer != null && since > 120) {
            stage = 4;
            since = 0;
        }
    }

    // ---------------------------------------------------------------- the bot

    private int tries;
    private String turnMark = "";

    private void bot() {
        if (state == null) return;
        String ph = phase(), sc = sceneName;
        if (!sc.equals(lastScene) || !ph.equals(lastPhase)) {
            say("turn " + i(state, "turn") + " " + ph + " " + sc);
            lastScene = sc;
            lastPhase = ph;
            done.clear();
            sinceScene = 0;
        }
        sinceScene++;
        JsonObject me = me();
        if (sinceScene % 300 == 299 && ending == null) { // a game that stands still tells why
            StringBuilder b = new StringBuilder("still in " + sc + " for " + sinceScene + ": flying " + Stage.flying() + ", dialog " + (dialog == null ? "no" : s(dialog, "t")) + ", loot " + (loot != null) + ", leaving " + b(me, "leaving") + ", fight " + (fight() == null ? "no" : "round " + i(fight(), "round") + " cur " + i(fight(), "cur") + (inFight() ? " with me" : " without me")) + ";");
            for (Puppet p : PUPPETS.values()) if (p.hero >= 0 || fight() != null && (p.side == 1 || p.id == i(fight(), "cur"))) b.append(" #").append(p.id).append(' ').append(p.name).append(p == mine() ? "(me)" : "").append(p.down() ? " down" : "").append(" flags ").append(p.flags).append(" at ").append((int) p.tx).append(',').append((int) p.tz);
            for (Scene.Thing t : Stage.shown.things) if (t.kind.equals("exit")) b.append("; exit ").append(t.id).append(VISIBLE.contains(t.id) ? " seen" : " unseen");
            say(b.toString());
        }
        if (ending != null) {
            if (sinceScene == 90) {
                say("ENDING " + s(ending, "id") + " letters " + Audio.spoken);
                shoot("ending");
            }
            if (sinceScene > 110) send("a", "home");
            return;
        }
        if (ph.equals("create")) {
            if (sinceScene > 20 && !b(me, "ready")) send("a", "create", "name", "Бот " + role, "clan", role.equals("host") ? 0 : role.equals("mate") ? 1 : 2, "ready", true);
            return;
        }
        if (sinceScene >= (ph.equals("table") ? 4 : 50) && !Stage.flying() && seen.add("sees " + ph + sc + i(state, "turn"))) sees(ph);
        if (!Stage.flying() && i(state, "points") > 0 && r.nextInt(30) == 0) { // spends the step of the blood
            List<String> can = new ArrayList<>();
            JsonObject d = state.getAsJsonObject("sheet");
            for (java.util.Map.Entry<String, JsonElement> e : d.getAsJsonObject("ask")
                .entrySet()) if (e.getValue()
                    .getAsInt() <= i(me, "level")) can.add(e.getKey());
            for (JsonElement e : d.getAsJsonArray("arts")) if (i(e.getAsJsonObject(), "ask") <= i(me, "level")) can.add(s(e.getAsJsonObject(), "id"));
            String what = can.isEmpty() ? "rest" : can.get(r.nextInt(can.size()));
            if (seen.add("grows")) say("PASS spends a step on " + what);
            send("a", "grow", "what", what);
            screen.bagOpen = false;
        }
        if (!Stage.table() && !Stage.flying() && sinceScene > 80 && seen.add("map" + sc + i(state, "turn"))) {
            Puppet p = mine();
            check("the map of " + sc + " is shared: " + Chart.squares(), Chart.squares() > 40 && (p == null || Chart.seen(p.x, p.z)));
            check("the quest is told", state.has("quests") && !s(state.getAsJsonObject("quests"), "step").isEmpty());
        }
        if (!Stage.table() && loot == null && !inFight() && r.nextInt(200) == 0) for (JsonElement a : state.getAsJsonArray("bag")) for (JsonElement b : state.getAsJsonArray("bag")) if (com.larper.wod.game.Gear.suits(s(a.getAsJsonObject(), "b"), s(b.getAsJsonObject(), "b"))) { // hangs a part on a weapon
            if (seen.add("fixes")) say("PASS fixes " + s(a.getAsJsonObject(), "b") + " on " + s(b.getAsJsonObject(), "b"));
            send("a", "mod", "u", i(b.getAsJsonObject(), "u"), "part", i(a.getAsJsonObject(), "u"), "on", true);
            break;
        }
        if (ph.equals("table")) {
            if (state.has("vote") && i(me, "vote") < 0 && r.nextInt(12) == 0 && sinceScene > 5) send("a", "vote", "n", r.nextInt(state.getAsJsonObject("vote")
                .getAsJsonArray("o")
                .size()));
            if (r.nextInt(60) == 0) send("a", "ask", "q", "l" + (1 + r.nextInt(3)));
            return;
        }
        if (dialog != null && dialog.has("host")) { // somebody else speaks: suggests, sometimes goes away
            if (seen.add("listens")) say("PASS listens to hero " + i(dialog, "host"));
            if (hints.size() > 0 && seen.add("marks")) say("PASS sees who suggests what: " + hints);
            if (r.nextInt(4) == 0) send("a", "hint", "n", r.nextInt(dialog.getAsJsonArray("o")
                .size()));
            if (r.nextInt(400) == 0) send("a", "close");
            return;
        }
        if (dialog != null && hints.size() > 0 && seen.add("heard")) say("PASS speaks before the others: " + hints);
        if (dialog != null) {
            if (r.nextInt(hints.size() > 0 ? 8 : 3) == 0) send("a", "choose", "n", r.nextInt(dialog.getAsJsonArray("o")
                .size()));
            return;
        }
        Puppet m = mine();
        if (loot != null) {
            send("a", "take", "n", "all");
            if (r.nextInt(3) == 0) send("a", "shut");
            return;
        }
        if (m == null || m.down()) return;
        if (inFight()) {
            if (sinceScene % 40 == 0) shoot("fight_" + sc);
            if (role.equals("host") && i(fight(), "round") != rounds) say("round " + (rounds = i(fight(), "round")) + " of " + fight().getAsJsonArray("order")
                .size());
            if (!myTurn()) return;
            String mark = i(fight(), "round") + ":" + i(fight(), "cur");
            tries = mark.equals(turnMark) ? tries + 1 : 0;
            turnMark = mark;
            if (tries > 24) { // a wall in between: a door, then whoever is next
                Scene.Thing q = null;
                for (Scene.Thing e : Stage.shown.things) if (e.kind.equals("door") && !OPEN.contains(e.id) && (q == null || Math.hypot(e.x - m.x, e.z - m.z) < Math.hypot(q.x - m.x, q.z - m.z))) q = e;
                if (q != null && tries < 40) {
                    if (tries % 5 == 0) send("a", "do", "id", q.id, "act", r.nextBoolean() ? "open" : "break");
                } else send("a", "end");
                return;
            }
            Puppet t = null;
            for (Puppet p : PUPPETS.values()) if (p.side == 1 && !p.down() && (t == null || d(p, m) < d(t, m))) t = p;
            if (t == null) {
                send("a", "end");
                return;
            }
            JsonObject f = fight();
            int act = i(f, "act"), bonus = i(f, "bonus");
            double l = Math.max(0.1, d(t, m));
            if (act > 0 && (l < 1.8 || (m.flags & 32) != 0 && l < 12)) {
                com.google.gson.JsonArray mv = state.getAsJsonArray("moves");
                String id = mv.size() == 0 ? "" : s(mv.get(r.nextInt(mv.size()))
                    .getAsJsonObject(), "id");
                if (com.larper.wod.game.Story.obj("moves", id) != null && com.larper.wod.game.Story.obj("moves", id)
                    .has("ally")) for (Puppet p : PUPPETS.values()) if (p.hero >= 0 && p != m && !p.down() && d(p, m) < 9) {
                        send("a", "cast", "id", id, "to", p.id);
                        return;
                    }
                send("a", r.nextInt(3) == 0 ? "skill" : id.isEmpty() || r.nextInt(3) == 0 ? "attack" : "cast", "id", id, "i", 1, "to", t.id);
            }
            else if (b(me, "disc") && act > 0) send("a", "skill", "i", 0, "to", t.id);
            else if (act > 0 && f.get("move")
                .getAsFloat() > 1 && idle++ < 14) send("a", "move", "x", t.tx + (m.tx - t.tx) / l * 1.2, "z", t.tz + (m.tz - t.tz) / l * 1.2);
            else {
                idle = 0;
                send("a", bonus > 0 && act > 0 ? "dash" : "end");
            }
            return;
        }
        if ((m.flags & 8) != 0 || r.nextInt(4) > 0) return;
        for (Puppet p : PUPPETS.values()) if (p.hero >= 0 && p.down() && p != m && r.nextInt(3) == 0) { // may be refused by one who is weak himself
            if (r.nextInt(3) == 0) send("a", "mend");
            send("a", "do", "id", "#" + p.id, "act", "raise");
            return;
        }
        if (state.has("bag") && r.nextInt(6) == 0) { // hands, finds and skills between the fights
            com.google.gson.JsonArray bag = state.getAsJsonArray("bag"), has = me.getAsJsonArray("items");
            if (bag.size() > 0) send("a", "equip", "u", i(bag.get(r.nextInt(bag.size()))
                .getAsJsonObject(), "u"), "at", r.nextInt(2));
            if (has.size() > 0) send("a", "inspect", "item", has.get(r.nextInt(has.size()))
                .getAsString());
            if (r.nextInt(3) == 0) send("a", "skill", "i", r.nextInt(2));
            if (r.nextInt(4) == 0) send("a", "surge");
        }
        List<String[]> l = new ArrayList<>();
        for (Puppet p : PUPPETS.values()) if (p.hero < 0) l.add(new String[] { "#" + p.id, p.down() ? "search" : p.side == 1 ? "attack" : "talk" });
        String exit = null;
        if (Stage.shown != null) for (Scene.Thing t : Stage.shown.things) if (VISIBLE.contains(t.id)) {
            if (t.kind.equals("exit")) exit = t.id;
            else if (t.kind.equals("door")) {
                if (!OPEN.contains(t.id)) {
                    l.add(new String[] { t.id, "pick" });
                    l.add(new String[] { t.id, "open" });
                }
            } else l.add(new String[] { t.id, "use" });
        }
        if (exit != null && sinceScene > 260 && !b(me, "leaving") && r.nextInt(4) == 0) send("a", "do", "id", exit, "act", "leave");
        if (b(me, "leaving") || l.isEmpty()) return;
        String[] q = l.get(r.nextInt(l.size()));
        if (sc.equals("roof")) for (Puppet p : PUPPETS.values()) if (p.key.equals("marcus")) q = new String[] { "#" + p.id, p.down() ? "search" : "talk" };
        if (done.add(q[0] + q[1]) || r.nextInt(5) == 0) send("a", "do", "id", q[0], "act", q[1]);
    }

    /** Every client has to have all the others before its eyes: at the table and in the places. */
    private void sees(String ph) {
        int n = state.getAsJsonArray("heroes")
            .size(), k = 0, near = 0;
        for (Puppet p : ph.equals("table") ? Stage.seatedNow() : PUPPETS.values()) if (p.hero >= 0) {
            k++;
            if (p.model != null && !p.model.isEmpty() && !Double.isNaN(p.x)) near++;
        }
        if (ph.equals("table")) check("sees at the table " + k + " of " + (n - 1) + " others", k == n - 1 && near == k);
        else if (ph.equals("scene")) check("sees in " + sceneName + " " + k + " of " + n + " heroes", k == n && near == n);
    }

    private static double d(Puppet a, Puppet b) {
        return Math.hypot(a.tx - b.tx, a.tz - b.tz);
    }

    // ---------------------------------------------------------------- the tour with pictures

    private int step, melt;

    private void jump(String to) {
        Wod.net.sendToServer(new Msg("jump", json("to", to)));
    }

    private void go(double x, double z, float dist, float yaw) {
        Stage.follow = false;
        Stage.fx = x;
        Stage.fz = z;
        Stage.dist = Stage.wantDist = dist;
        Stage.yaw = Stage.wantYaw = yaw;
    }

    private void cursor(double x, double y) {
        screen.mx = (int) (MC.displayWidth * x);
        screen.my = (int) (MC.displayHeight * y);
    }

    /** Dragging, turning in the hands, the mark on a ticket, all models and pictures. */
    private void things(int k) {
        if (k == 0) screen.tryDrag("axe");
        if (k == 5) shoot("05_drag");
        if (k == 6) screen.release();
        if (k == 8) screen.tryLook("ticket", false);
        if (k == 13) shoot("05_inspect");
        if (k == 14) screen.tryLook("ticket", true);
        if (k == 19) shoot("05_hint");
        if (k == 20) {
            screen.release();
        }
        if (k == 34) {
            boolean ok = state.getAsJsonArray("hints")
                .toString()
                .contains("ticket");
            say(ok ? "the mark on the ticket is read" : "FAIL the mark on the ticket was not read");
            shoot("05_found");
        }
        if (k == 36) screen.gallery = 1;
        if (k == 42) shoot("05_things");
        if (k == 43) screen.gallery = 2;
        if (k == 50) shoot("05_icons");
        if (k == 52) {
            screen.gallery = 0;
            screen.keyTyped('ш', org.lwjgl.input.Keyboard.KEY_I);
        }
    }

    /** Every window of the interface with eight at the table: long names, full pockets. */
    private void ui(int s) {
        if (s > 130) {
            if (s < 191) {
                things(s - 131);
                return;
            }
            s -= 60;
        }
        int q = s - 60;
        if (s == 20) jump("bots");
        if (s == 40) cursor(0.32, 0.55);
        if (s == 50) shoot("01_create");
        if (s == 51) screen.keyTyped('\r', org.lwjgl.input.Keyboard.KEY_RETURN);
        if (s == 54) shoot("01_survey");
        if (s == 55 || s == 56 || s == 57) screen.keyTyped('1', 2);
        if (s == 59) jump("rich");
        if (s == 68 || s == 76) Audio.hush();
        if (s == 105) shoot("02_table");
        if (s == 106) cursor(0.05, 0.93);
        if (s == 112) shoot("03_items");
        if (s == 113) screen.keyTyped('й', org.lwjgl.input.Keyboard.KEY_Q);
        if (s == 122) shoot("04_ask");
        if (s == 123) screen.keyTyped('й', org.lwjgl.input.Keyboard.KEY_Q);
        if (s == 124) screen.keyTyped('ш', org.lwjgl.input.Keyboard.KEY_I);
        if (s == 126) screen.tryHover();
        if (s == 130) shoot("05_bag");
        if (s == 131) screen.keyTyped('ш', org.lwjgl.input.Keyboard.KEY_I);
        if (s == 132) {
            result = new com.google.gson.JsonParser().parse("{\"t\":\"Опустить стекло и смотреть ему в глаза\",\"l\":[\"cha|Виктор, Харизма: успех (3 из 2)\",\"sneak|Маскарад +1\",\"feed|Голод +1\",\"search|Улика: Маркус бежал не за деньгами: у него есть дочь, Лиза. Ей девять.\"]}").getAsJsonObject();
            resultAt = now;
        }
        if (s == 178) shoot("06_result");
        if (s == 180) screen.keyTyped('з', org.lwjgl.input.Keyboard.KEY_P);
        if (s == 182) {
            int k = 0;
            for (JsonElement z : com.larper.wod.game.Story.list("tree")) if (k++ % 3 != 1) {
                Progress.SEEN.add(s(z.getAsJsonObject(), "id"));
                int j = 0;
                for (JsonElement w : z.getAsJsonObject()
                    .getAsJsonArray("sub")) if (j++ % 2 == 0) Progress.SEEN.add(w.getAsJsonArray()
                        .get(0)
                        .getAsString());
            }
            cursor(0.2, 0.15);
        }
        if (s == 188) shoot("07_progress");
        if (s == 189) screen.keyTyped('з', org.lwjgl.input.Keyboard.KEY_P);
        if (s == 190) {
            resultAt = -99;
            jump("club");
        }
        if (s == 262) send("a", "surge");
        if (s == 264) send("a", "skill", "i", 1);
        if (s == 280) {
            String on = state.get("buffs")
                .toString();
            say(on.contains("surge") && state.getAsJsonObject("cd")
                .get("1")
                .getAsInt() > 0 ? "skills outside of a fight work: " + on : "FAIL skills outside of a fight: " + on);
        }
        if (s == 275) cursor(0.5, 0.95);
        if (s == 280) shoot("10_scene");
        s -= 60;
        if (s == 221) jump("node:midwife");
        if (s == 232) shoot("11_dialog");
        if (s == 233) send("a", "close");
        if (s == 252) for (Puppet p : PUPPETS.values()) if (p.hero >= 0 && p != mine()) {
            who = p;
            go(p.x, p.z, 12, 40);
            break;
        }
        if (s == 256 && who != null) {
            float[] a = Stage.project(who.x, who.y + 1, who.z);
            if (a != null) cursor(a[0] / MC.displayWidth, a[1] / MC.displayHeight);
        }
        if (s == 258) screen.click(1);
        if (s == 262) shoot("13_context");
        if (s == 263) screen.click(0);
        if (s == 264) jump("fight");
        if (s > 264 && s < 700 && inFight() && fightAt == 0) fightAt = s;
        int f = fightAt == 0 ? -1 : s - fightAt;
        if (f == 10) jump("turn:T_look");
        if (f == 14) cursor(0.42, 0.95);
        if (f == 22) shoot("20_fight");
        if (f == 23) cursor(0.55, 0.95);
        if (f == 28) shoot("21_fight");
        if (f == 30) jump("win");
        if (f == 70) shoot("22_spoils");
        if (f == 71) jump("loot");
        if (f == 85) cursor(0.45, 0.45);
        if (f == 90) shoot("22_loot");
        if (f == 92) jump("womb");
        if (f == 175) shoot("23_womb");
        if (f == 178) jump("end:sealed");
        if (f == 330) Audio.hush();
        if (f == 335) shoot("30_end");
        if (f == 340) bye(0);
        if (s == 820) bye(1);
    }

    /** Every weapon and all the clothes from near by; the hiding places. */
    private void look(double dx, double dz, float dist, float yaw) {
        for (Puppet p : PUPPETS.values()) if (p.hero == 1) go(p.x + dx, p.z + dz, dist, yaw);
    }

    /** The beasts of the four clans, those who are afraid of them, a real fit of rage and the one by the barrel. */
    private void beasts(int s) {
        if (s == 0) jump("bots");
        if (s == 50) Audio.hush();
        if (s == 90) jump("club");
        if (s == 170) jump("frenzy");
        if (s == 178) look(2, 0, 9, 10);
        if (s == 188) shoot("70_beasts");
        for (int k = 0; k < 4; k++) {
            int n = k;
            if (s == 190 + k * 12) for (Puppet p : PUPPETS.values()) if (p.hero == n + 1) go(p.x, p.z, 4.6F, 20);
            if (s == 200 + k * 12) shoot("71_beast" + k);
        }
        if (s == 240) for (Puppet p : PUPPETS.values()) if (p.model.equals("starved")) go(p.x, p.z, 5, 20);
        if (s == 250) shoot("72_hungry");
        if (s == 252) jump("rage");
        if (s == 256) {
            Stage.follow = true;
            Stage.wantDist = Stage.dist = 9;
        }
        if (s > 256 && s < 380 && s % 12 == 0) shoot("73_rage_" + s);
        if (s == 262) say(raging() ? "the Beast has the body" : "FAIL no Beast");
        if (s == 264) send("a", "move", "x", 3, "z", 3);
        if (s == 380) say("after the rage: hunger " + i(me(), "hunger") + (WodScreen.buffed("weak") ? " weak" : "") + (raging() ? " still raging" : ""));
        String[] at = { "club", "refuge", "forest", "opera" };
        for (int k = 0; k < at.length; k++) {
            int a = s - 390 - k * 120;
            if (a == 6 && k > 0) jump(at[k]);
            if (a == 0 && k == 0) jump("peace");
            if (a == 64) for (com.larper.wod.game.Scene.Thing t : Stage.shown.things) if (t.model.equals("watcher")) {
                double q = Math.toRadians(t.rot);
                jump("at:" + (t.x + Math.sin(q) * 5.8) + ":" + (t.z + Math.cos(q) * 5.8));
                go(t.x, t.z, 7, t.rot + 150 > 360 ? t.rot - 210 : t.rot + 150);
                say("watcher of " + at[k] + " at " + t.x + " " + t.z + " rot " + t.rot);
            }
            if (a > 66 && a < 80) for (com.larper.wod.game.Scene.Thing t : Stage.shown.things) if (t.model.equals("watcher")) {
                float[] q = Stage.project(t.x, Stage.shown.smooth(t.x, t.z) + 0.6, t.z);
                if (q != null) {
                    screen.mx = (int) q[0];
                    screen.my = (int) q[1];
                }
            }
            if (a == 78) say(WodClient.VISIBLE.contains("barrel_" + at[k]) ? "the mirage is there, under the cursor: " + screen.hover : "FAIL no mirage");
            if (a == 78) shoot("74_barrel_" + at[k]);
            if (a == 80) send("a", "do", "id", "barrel_" + at[k], "act", "use");
            if (a == 100 && WodClient.VISIBLE.contains("barrel_" + at[k])) for (com.larper.wod.game.Scene.Thing t : Stage.shown.things) if (t.model.equals("watcher")) jump("at:" + t.x + ":" + t.z); // the test had put the party behind a fence
            if (a > 80 && a < 118 && WodClient.VISIBLE.contains("barrel_" + at[k])) melt = a;
            if (a > 88 && a < 112 && a % 4 == 0) shoot("75_mirage_" + at[k] + a);
            if (a == 118) say(WodClient.VISIBLE.contains("barrel_" + at[k]) ? "FAIL the mirage stays" : "the mirage is gone after " + (melt - 80));
        }
        if (s == 890) bye(0);
    }

    private boolean met;
    private int said;

    private static final String[] ALL = { "club", "metro", "forest", "clinic", "roof", "station", "opera", "pavilion", "aurora", "crypt", "flat", "morgue", "refuge", "womb", "last:prince", "last:dawn" };

    /** look 290..293: four places from ALL, beginning with K * 4: the whole plan and six halts in the rooms at the edge. */
    private void plans(int s, int first) {
        if (s == 0 && first != 6 && first != 8) jump("bots");
        if (s == 50) Audio.hush();
        int k = (s - 90) / 200, q = (s - 90) % 200;
        if (s < 90) return;
        if (first == 4) {
            if (s == 90) jump("refuge");
            if (s == 170) jump("strange");
            if (s == 180) for (Puppet p : PUPPETS.values()) if (p.model.equals("gargoyle")) go(p.x, p.z + 1, 8, 0);
            if (s == 200) shoot("91_front");
            if (s == 202) Stage.yaw = Stage.wantYaw = 150;
            if (s == 220) shoot("91_back");
            if (s == 222) bye(0);
            return;
        }
        if (first == 5) { // a guard who talks first, a passer-by and the way to the last hour
            Puppet g = null, c = null;
            for (Puppet p : PUPPETS.values()) {
                if (p.key.equals("watch") && !p.down() && g == null) g = p;
                if (p.key.startsWith("civ") && !p.down() && p.seen && c == null) c = p;
            }
            if (s == 90) jump("club");
            if (s == 170) Audio.hush();
            if (s == 180) jump("guard");
            if (s == 200) shoot("92_warn");
            if (s == 200) say("guard " + (g != null));
            if (s == 205 && g != null) send("a", "do", "id", "#" + g.id, "act", "talk");
            if (s == 240) shoot("92_words");
            if (s == 244) send("a", "leave");
            if (s == 250) jump("metro");
            if (s == 330) Audio.hush();
            if (s == 335) jump("passer");
            if (s == 360) say("passer-by " + (c != null));
            if (s == 360 && c != null) WodClient.screen.about = "#" + c.id;
            if (s == 372) shoot("92_menu");
            if (s == 374) WodClient.screen.about = null;
            if (s == 376 && c != null) send("a", "do", "id", "#" + c.id, "act", "talk");
            if (s == 410) shoot("92_civ");
            if (s == 414) jump("roof");
            if (s == 480) jump("done:prince");
            if (s == 520) shoot("92_vote");
            if (s >= 520 && s < 900 && s % 40 == 0) send("a", "vote", "n", 0);
            if (s == 700) shoot("92_way_" + s);
            if (s == 704) bye(0);
            return;
        }
        if (first == 6) { // those who come for the marks, and the talk they begin
            if (s == 90) jump("refuge");
            if (s == 170) jump("squads");
            if (s == 180) for (Puppet p : PUPPETS.values()) if (p.model.equals("swatlead")) go(p.x, p.z + 1, 8, 0);
            for (int i = 0; i < 4; i++) {
                if (s == 196 + i * 12) shoot("93_squads_" + i);
                if (s == 198 + i * 12) Stage.yaw = Stage.wantYaw = 90 * (i + 1);
            }
            String[] p = { "forest", "metro", "station", "clinic" };
            int[] m = { 2, 6, 8, 10 };
            for (int i = 0; i < 4; i++) {
                int a = s - 250 - i * 330;
                if (a == 0) {
                    met = false;
                    jump(p[i]);
                }
                if (a == 60) Audio.hush();
                if (a == 70) jump("hunt:" + m[i]);
                if ((a == 160 || a == 290) && !met) for (Puppet g : PUPPETS.values()) if (g.key.equals("posse")) { // the way of a whole minute is not for a test
                    jump("at:" + (g.x + 3) + ":" + g.z);
                    break;
                }
                if (a > 70 && a < (i == 3 ? 420 : 260) && dialog != null && !met) {
                    met = true;
                    said = s;
                }
                if (a < 0 || a > (i == 3 ? 490 : 326)) continue;
                if (met && s == said + 12) shoot("93_talk_" + i);
                if (met && s == said + 16) send("a", "choose", "n", 0);
                if (met && s == said + 60) shoot("93_fight_" + i);
                if (met && s == said + 60) check("they came with " + m[i] + " marks, spoke and struck", inFight());
                if (a == (i == 3 ? 485 : 325)) check("somebody came with " + m[i] + " marks", met);
            }
            if (s == 1740) bye(0);
            return;
        }
        if (first == 7) { // what the right button opens, and the world of the barrelman
            Puppet c = null;
            for (Puppet p : PUPPETS.values()) if (p.hero < 0 && !p.down() && p.side != 1 && p.seen && !p.model.equals("deer") && (c == null || p.key.startsWith("fedor"))) c = p;
            if (s == 130) jump("rich");
            if (s == 90) jump("club");
            if (s == 170) Audio.hush();
            if (s == 172) screen.tryBag("");
            if (s == 176) check("menu of a thing", screen.tryWare(true));
            if (s == 182) shoot("94_ware_gear");
            if (s == 184) check("looks at a thing", screen.tryPick(0));
            if (s == 190) shoot("94_ware_look");
            if (s == 192) screen.keyTyped((char) 27, org.lwjgl.input.Keyboard.KEY_ESCAPE);
            if (s == 194) check("menu of a find", screen.tryWare(false));
            if (s == 200) shoot("94_ware_find");
            if (s == 202) screen.keyTyped((char) 27, org.lwjgl.input.Keyboard.KEY_ESCAPE);
            if (s == 204) screen.keyTyped((char) 27, org.lwjgl.input.Keyboard.KEY_ESCAPE);
            if (s == 206) say("npc " + (c != null));
            if (s == 206 && c != null) WodClient.screen.about = "#" + c.id;
            if (s == 212) shoot("94_npc_menu");
            if (s == 214) check("looks at somebody", screen.tryPick(-1));
            if (s == 226) check("the window about somebody", studied != null);
            if (s == 228) shoot("94_npc");
            if (s == 230) screen.turn(150);
            if (s == 236) shoot("94_npc_back");
            if (s == 238) screen.keyTyped((char) 27, org.lwjgl.input.Keyboard.KEY_ESCAPE);
            if (s == 240) check("the window is closed", studied == null);
            if (s == 242) jump("squads");
            String[] m = { "swatlead", "weaver", "quad", "overseer" };
            for (int i = 0; i < 4; i++) {
                if (s == 262 + i * 24) for (Puppet p : PUPPETS.values()) if (p.model.equals(m[i])) send("a", "study", "to", p.id);
                if (s == 276 + i * 24) shoot("94_npc_" + m[i]);
                if (s == 278 + i * 24) screen.keyTyped((char) 27, org.lwjgl.input.Keyboard.KEY_ESCAPE);
            }
            String[] p = { "hearth", "den", "bridge" };
            for (int k2 = 0; k2 < 3; k2++) {
                int a = s - 370 - k2 * 220;
                if (a == 0) jump(k2 == 0 ? p[k2] : k2 == 1 ? "last:anarch" : "last:betrayal");
                if (a == 60 || a == 74) Audio.hush();
                if (a == 80) shoot("95_" + p[k2] + "_come");
                if (a == 82) go(Stage.shown.w / 2F, Stage.shown.d / 2F, 60, 0);
                if (a == 94) shoot("95_" + p[k2] + "_plan");
                for (int i = 0; i < 5; i++) {
                    if (a == 98 + i * 20) go(Stage.shown.w * (i % 2 == 0 ? 0.45 : 0.6), Stage.shown.d * (0.9 - i * 0.18), 13, 20 + i * 25);
                    if (a == 98 + i * 20) Stage.tilt = i % 2 == 0 ? -26 : 0;
                    if (a == 114 + i * 20) shoot("95_" + p[k2] + "_" + i);
                }
                if (a == 210) Stage.tilt = 0;
            }
            if (s == 1040) bye(0);
            return;
        }
        if (first == 9) { // the police, a witness and a drink from the dead
            if (s == 90) jump("station");
            if (s == 130) Audio.hush();
            if (s == 140) jump("cops");
            if (s == 146) for (Puppet p : PUPPETS.values()) if (p.hero >= 0) go(p.x, p.z - 1, 9, 10);
            if (s == 170) shoot("97_cops");
            if (s == 170) check("he drinks", PUPPETS.values().stream().anyMatch(p -> p.hero >= 0 && p.notice > 0));
            if (s == 170) check("the crime is shown", i(state, "crime") == 3);
            if (s == 200) shoot("97_drink");
            if (s == 260) check("he has drunk", PUPPETS.values().stream().noneMatch(p -> p.hero >= 0 && p.notice > 0));
            if (s == 270) bye(0);
            return;
        }
        if (first == 8) { // eyes that do not sleep, the empty street, the price of the marks
            Scene.Cam eye = Stage.shown == null || Stage.shown.cams.isEmpty() ? null : Stage.shown.cams.get(0);
            if (s == 90) jump("station");
            if (s == 130) Audio.hush();
            if (s == 140 && eye != null) for (int i = 0; i < 45; i++) {
                double t = Math.toRadians(eye.yaw + (i % 9 - 4) * 9), r = 2.5 + i / 9 * 0.8, x = eye.x + Math.sin(t) * r, z = eye.z + Math.cos(t) * r;
                if (!Stage.shown.walkable(x, z) || !Stage.shown.sees(eye.x, eye.z, x, z)) continue;
                jump("at:" + x + ":" + z);
                break;
            }
            if (s == 146 && eye != null) go(eye.x, eye.z, 13, 25);
            for (int i = 0; i < 3; i++) if (s == 170 + i * 50) shoot("96_eye_" + i);
            if (s == 168) check("cameras are here and seen", eye != null && !Stage.LENSES.isEmpty() && Stage.lens != null && b(Stage.lens, "on"));
            if (s == 280) jump("fight");
            if (s == 330) shoot("96_eye_fight");
            if (s == 400) check("a mere fight is not on record", !b(Stage.lens, "red"));
            if (s > 400 && s < 638 && s % 6 == 0) jump("bite"); // until the eye looks this way
            if (s == 640) check("the bite is on record", b(Stage.lens, "red"));
            if (s == 640) shoot("96_eye_red");
            if (s == 644) jump("win");
            Scene.Thing pc = Stage.shown == null ? null : Stage.shown.thing("guardpc");
            if (s == 660) Audio.hush();
            if (s == 664 && pc != null) jump("at:" + (pc.x + Math.sin(Math.toRadians(pc.rot)) * 1.2) + ":" + (pc.z + Math.cos(Math.toRadians(pc.rot)) * 1.2));
            if (s == 670 && pc != null) go(pc.x, pc.z, 7, 25);
            if (s == 684) shoot("96_pc");
            if (s == 686) send("a", "do", "id", "guardpc", "act", "use");
            if (s == 710) check("the computer answers", dialog != null);
            if (s == 710) shoot("96_pc_ask");
            if (s == 714) send("a", "choose", "n", 0);
            if (s == 770) shoot("96_pc_done");
            if (s == 774) send("a", "choose", "n", 0);
            if (s == 780) say("cameras on: " + b(Stage.lens, "on"));
            if (s == 790) {
                met = false;
                jump("marks:6");
                jump("waylay:clinic");
            }
            if (s == 850) check("stopped on the way", sceneName.equals("street"));
            if (s == 850) shoot("96_street");
            if (s == 852) go(46, 22, 34, 0);
            if (s == 866) shoot("96_street_plan");
            if (s == 868) Audio.hush();
            if (s == 960 && !met) for (Puppet g : PUPPETS.values()) if (g.key.equals("posse")) {
                jump("at:" + (g.x + 3) + ":" + g.z);
                break;
            }
            if (s > 868 && s < 1290 && dialog != null && s % 24 == 0) { // the blood may want to grow first
                shoot("96_street_talk");
                send("a", "choose", "n", 0);
            }
            if (s > 868 && s < 1160 && inFight() && !met) {
                met = true;
                said = s;
            }
            if (met && s == said + 30) shoot("96_street_fight");
            if (s == 1158) check("the hunters of the road strike", met);
            if (s == 1160 || s == 1170) jump("win");
            if (s == 1200) jump("at:85:22");
            if (s == 1204) send("a", "do", "id", "exit_street", "act", "leave");
            if (s == 1240 && sceneName.equals("street")) send("a", "do", "id", "exit_street", "act", "leave");
            if (s == 1290) check("went on to the place of the vote", sceneName.equals("clinic"));
            if (s == 1290) shoot("96_onward");
            if (s == 1294) jump("last:prince");
            if (s == 1370) Audio.hush();
            if (s == 1374) jump("marks:9");
            if (s == 1376) jump("node:prince_doom");
            if (s == 1400) shoot("96_prince");
            if (s == 1404) send("a", "choose", "n", 1);
            if (s == 1440) send("a", "choose", "n", 0);
            if (s == 1600) check("the price of the marks", ending != null && s(ending, "id").equals("scapegoat"));
            if (s == 1600) shoot("96_end");
            if (s == 1610) bye(0);
            return;
        }
        if (k > 3) {
            bye(0);
            return;
        }
        String to = ALL[first * 4 + k], n = "90_" + to.replace("last:", "last_");
        if (q == 0) jump(to);
        if (q == 40) Audio.hush();
        if (q == 60) go(Stage.shown.w / 2F, Stage.shown.d / 2F, 76, 0);
        if (q == 74) {
            shoot(n + "_plan");
            say(to + " people " + PUPPETS.size() + ", frames a second " + MC.debug.split(",")[0]);
        }
        double[][] at = { { 0.2, 0.2 }, { 0.5, 0.2 }, { 0.8, 0.25 }, { 0.8, 0.75 }, { 0.5, 0.8 }, { 0.22, 0.78 } };
        for (int i = 0; i < 6; i++) {
            if (q == 80 + i * 18) go(Stage.shown.w * at[i][0], Stage.shown.d * at[i][1], 17, 25);
            if (q == 94 + i * 18) {
                shoot(n + "_" + i);
                say(to + " " + i + ": " + MC.debug.split(",")[0]);
            }
        }
    }

    /** Twenty things of the backpack on a page, each from the front and from behind. */
    /** Every weapon with its parts on a man: from the side, half turned, and put away. */
    private static void arms(int page) {
        MC.getFramebuffer()
            .bindFramebuffer(true);
        org.lwjgl.opengl.GL11.glClearColor(0.42F, 0.45F, 0.5F, 1);
        org.lwjgl.opengl.GL11.glClear(org.lwjgl.opengl.GL11.GL_COLOR_BUFFER_BIT);
        List<String> l = Rigs.samples();
        float w = MC.displayWidth / 9F, h = MC.displayHeight / 3F;
        for (int i = page * 9; i < Math.min(l.size() / 2, page * 9 + 9); i++) for (int k = 0; k < 3; k++) {
            Puppet p = new Puppet();
            p.id = 900 + i;
            p.model = "ventrue";
            p.hero = 0;
            String id = l.get(i * 2);
            boolean gun = Rigs.gun(id.split("\\+")[0]);
            p.look = id + (id.startsWith("pistol") || id.startsWith("dagger") ? "" : ".2");
            p.stowed = k == 2;
            p.fresh = false;
            if (k < 2 && gun) p.play("shoot", now - 0.12F);
            Stage.doll(p, (i % 9 % 3 * 3 + k) * w, i % 9 / 3 * h, w, h, k == 0 ? 62 : k == 1 ? -40 : 150, 0, 1.12F);
        }
    }

    private static void gallery(int page) {
        MC.getFramebuffer()
            .bindFramebuffer(true);
        org.lwjgl.opengl.GL11.glClearColor(0.42F, 0.45F, 0.5F, 1);
        org.lwjgl.opengl.GL11.glClear(org.lwjgl.opengl.GL11.GL_COLOR_BUFFER_BIT);
        List<String> l = new ArrayList<>(new java.util.TreeSet<>(Things.all()));
        float w = MC.displayWidth / 8F, h = MC.displayHeight / 5F;
        for (int i = page * 20; i < Math.min(l.size(), page * 20 + 20); i++) for (int k = 0; k < 2; k++) Things.draw(l.get(i), ((i % 4) * 2 + k) * w, i % 20 / 4 * h, w, h, Things.yaw(l.get(i)) + (k == 0 ? 0 : 160), k == 0 ? 8 : 24, 1.1F, "", false);
        if (page == 0) Wod.LOG.info("[autotest] things " + l);
    }

    /** Every place from above, step by step: a picture may depend neither on the order of equal depths nor on the grain of the depth buffer, and hardly on whether corners move to whole pixels. */
    private void audit() {
        float keep = now;
        List<Object[]> worst = new ArrayList<>();
        dt = 1;
        PUPPETS.clear();
        for (String p : "club metro forest clinic roof womb morgue refuge flat station opera pavilion aurora crypt hearth court pier den bridge street".split(" ")) {
            Stage.load(p);
            for (Scene.Thing t : Stage.shown.things) {
                Stage.KNOWN.add(t.id);
                VISIBLE.add(t.id);
            }
            List<Object[]> here = new ArrayList<>();
            int views = 0, equal = 0, grain = 0, snap = 0, old = 0;
            for (int yaw = 20; yaw < 360; yaw += 115) for (double x = 5; x < Stage.shown.w; x += 9) for (double z = 5; z < Stage.shown.d; z += 9) {
                Stage.follow = false;
                Stage.tilt = 0;
                now = keep;
                go(x, z, 10 + views % 3 * 4, yaw);
                dt = 1;
                Stage.frame();
                dt = 0;
                for (int k = 0; k < 4; k++) Stage.frame(); // the maps of shadows come one a frame
                int[] a = see(), b;
                Stage.equal = org.lwjgl.opengl.GL11.GL_LESS;
                b = see();
                Stage.equal = org.lwjgl.opengl.GL11.GL_LEQUAL;
                int e = blots(a, b, 1);
                Stage.near = 0.0513F;
                int g = blots(a, see(), 1);
                Stage.near = 0.05F;
                Stage.snap = false;
                int[] c = see();
                int n = blots(a, c, 1);
                Stage.snap = true;
                Stage.lax = true;
                old += blots(see(), c, 1);
                Stage.lax = false;
                views++;
                if (views % 20 == 0) org.lwjgl.opengl.Display.processMessages(); // or the system takes the game for a hung one and closes it
                equal += e;
                grain += g;
                snap += n;
                here.add(new Object[] { e + g + n, p + " " + x + " " + z + " yaw " + yaw + " dist " + (10 + (views - 1) % 3 * 4) + ": equal " + e + " grain " + g + " snap " + n, a, n > e ? c : b, p });
                here.sort((q, w) -> (Integer) w[0] - (Integer) q[0]);
                if (here.size() > 3) here.remove(3);
            }
            say("AUDIT " + p + " views " + views + ": equal " + equal + ", grain " + grain + ", snap " + snap + ", before " + old);
            worst.addAll(here);
        }
        java.util.Map<Object, Integer> n = new java.util.HashMap<>();
        for (Object[] q : worst) if (n.merge(q[4], 1, Integer::sum) < 4 && (Integer) q[0] > 0) {
            say("AUDIT worst " + q[1]);
            int w = Stage.fbo.framebufferWidth, h = Stage.fbo.framebufferHeight;
            java.awt.image.BufferedImage im = new java.awt.image.BufferedImage(w * 2, h, 1);
            for (int i = 0; i < w * h; i++) for (int k = 0; k < 2; k++) im.setRGB(i % w + k * w, h - 1 - i / w, k == 0 ? ((int[]) q[2])[i] : ((int[]) q[2])[i] == ((int[]) q[3])[i] ? ((int[]) q[2])[i] >> 2 & 0x3f3f3f : 0xffff00);
            try {
                javax.imageio.ImageIO.write(im, "png", new java.io.File(MC.mcDataDir, "audit_" + q[4] + n.get(q[4]) + ".png"));
            } catch (java.io.IOException x) {
                say("FAIL " + x);
            }
        }
        bye(0);
    }

    private int[] see() {
        Stage.frame();
        int w = Stage.fbo.framebufferWidth, h = Stage.fbo.framebufferHeight;
        java.nio.IntBuffer b = org.lwjgl.BufferUtils.createIntBuffer(w * h);
        Stage.fbo.bindFramebuffer(false);
        org.lwjgl.opengl.GL11.glReadPixels(0, 0, w, h, org.lwjgl.opengl.GL12.GL_BGRA, org.lwjgl.opengl.GL11.GL_UNSIGNED_BYTE, b);
        MC.getFramebuffer()
            .bindFramebuffer(true);
        int[] a = new int[w * h];
        b.get(a);
        return a;
    }

    /** Pixels that differ, together with everything around them. */
    private static int blots(int[] a, int[] b, int r) {
        int w = Stage.fbo.framebufferWidth, h = Stage.fbo.framebufferHeight, n = 0;
        boolean[] d = new boolean[a.length];
        for (int i = 0; i < a.length; i++) d[i] = Math.abs((a[i] >> 16 & 255) - (b[i] >> 16 & 255)) + Math.abs((a[i] >> 8 & 255) - (b[i] >> 8 & 255)) + Math.abs((a[i] & 255) - (b[i] & 255)) > 24;
        for (int y = r; y < h - r; y++) for (int x = r; x < w - r; x++) {
            boolean all = true;
            for (int i = -r; i <= r && all; i++) for (int k = -r; k <= r && all; k++) all = d[(y + i) * w + x + k];
            if (all) n++;
        }
        return n;
    }

    /** The line of fire: over an open one, two behind something and one behind a wall. */
    private void range(int s) {
        String[] at = { "metro", "clinic", "club" };
        for (int k = 0; k < at.length; k++) {
            int a = s - k * 260;
            if (a == 2) jump(at[k]);
            if (a == 50) Audio.hush();
            if (a == 84) jump("range");
            if (a == 100) {
                Stage.follow = true;
                Stage.wantDist = Stage.dist = 15;
            }
            if (a < 130 || a > 249 || (a - 130) % 30 > 28) continue;
            int n = (a - 130) / 30, i = 0;
            for (Puppet p : PUPPETS.values()) if (p.side == 1 && i++ == n) {
                if (n == 3) { // as if a friend saw him
                    p.seen = true;
                    p.seenAt = WodClient.now;
                }
                if (mine() != null) go(p.x, p.z, 13, 20);
                float[] q = Stage.project(p.x, p.y + 1, p.z);
                if (q == null) continue;
                screen.mx = (int) q[0];
                screen.my = (int) q[1];
                if ((a - 130) % 30 == 28) {
                    int[] w = screen.aimed();
                    say(at[k] + " " + n + ": " + (w == null ? p.seen ? "FAIL no line" : "not seen, no target" : "cover " + w[0] + " chance " + w[1]));
                    shoot("76_" + at[k] + n);
                }
            }
        }
        if (s == 780) bye(0);
    }

    /** The seam, the first of the brood, the place at the barrel to the very end, the present and Kira. */
    private void secret(int s) {
        if (s == 0) jump("bots");
        if (s == 50) Audio.hush();
        if (s == 60) jump("womb");
        if (s == 150) jump("at:24.6:7");
        if (s == 156) go(23, 6, 6, 40);
        if (s == 168) shoot("80_seam");
        if (s == 170) jump("open:womb_fold");
        if (s == 172) jump("at:12:6");
        if (s == 176) go(8, 6, 7, 40);
        if (s == 192) shoot("81_firstborn");
        if (s >= 194 && s < 334) { // the ember comes by itself, the button in the bag leads to the barrel
            s -= 194;
            if (s == 0) jump("win"); // whoever has noticed the party
            if (s == 4) jump("node:firstborn_wake");
            if (s == 40) say(inFight() ? "the Firstborn wakes" : "FAIL the Firstborn sleeps");
            if (s == 41) for (Puppet p : PUPPETS.values()) if (p.model.equals("firstborn")) jump("at:" + p.x + ":" + p.z); // the first at the table gets the nearest place
            if (s == 43) jump("win");
            if (s == 80) shoot("81_ember");
            if (s == 90) {
                check("the ember without a search", me().getAsJsonArray("items")
                    .toString()
                    .contains("ember"));
                if (dialog != null) send("a", "close");
            }
            if (s == 110) screen.tryBag("ember");
            if (s == 118) shoot("81_bag");
            if (s == 120) check("the button in the bag", screen.tryPress("Сжать"));
            return;
        }
        if (s >= 334) s -= 120;
        if (s == 330) {
            Stage.follow = true;
            Stage.wantDist = Stage.dist = 17;
        }
        if (s == 334) shoot("82_hearth");
        if (s == 336) go(24, 18, 7, 20);
        if (s == 340) for (Puppet p : PUPPETS.values()) if (p.model.equals("watcher")) jump("at:" + (p.x + 2) + ":" + p.z); // the road there is a walk of its own
        if (s == 346) shoot("83_barrelman");
        if (s == 348) for (Puppet p : PUPPETS.values()) if (p.model.equals("watcher")) send("a", "attack", "to", p.id);
        if (s == 348) for (Puppet p : PUPPETS.values()) if (p.model.equals("watcher")) send("a", "do", "id", "#" + p.id, "act", "attack");
        if (s == 352) jump("node:barrelman_fight");
        if (s > 380 && s < 480 && s % 20 == 0) shoot("84_fight_" + s);
        if (s == 480) say(inFight() ? "the fight goes on" : "FAIL no fight");
        if (s == 482) jump("win");
        if (s > 484 && s < 830) for (Puppet p : PUPPETS.values()) if (p.model.equals("watcher")) go(p.x, p.z, 9, 30);
        for (int k : new int[] { 570, 760, 785, 815, 890, 904, 912, 925, 950, 1000, 1034, 1046, 1070, 1100, 1146, 1152, 1165, 1190, 1210, 1230, 1245, 1258, 1266, 1274, 1284, 1300, 1320, 1345 }) if (s == k) shoot("85_end_" + s);
        if (s == 1460) shoot("86_back");
        if (s == 1461) say((sceneName.equals("womb") ? "" : "FAIL ") + "back in " + sceneName + ", present " + me().getAsJsonArray("items"));
        if (s == 1464) jump("opera");
        if (s == 1540) {
            send("a", "close");
            send("a", "choose", "n", 1);
        }
        if (s == 1550) for (Puppet p : PUPPETS.values()) if (p.model.equals("kira")) {
            say("kira at " + p.x + " " + p.z);
            jump("at:" + p.x + ":" + p.z);
            go(p.x, p.z, 5, 20);
        }
        if (s == 1562) for (Puppet p : PUPPETS.values()) if (p.model.equals("kira")) send("a", "do", "id", "#" + p.id, "act", "talk");
        if (s == 1580) say(dialog == null || !s(dialog, "who").startsWith("Кира") ? "FAIL Kira is silent" : "Kira says " + s(dialog, "t"));
        if (s == 1582) shoot("87_kira");
        if (s == 1584) send("a", "choose", "n", 0);
        if (s == 1600) shoot("88_kira_told");
        if (s == 1610) bye(0);
    }

    /** Weapons with everything that can be fixed to them: in the hands, put away, and all of them at once. */
    private void rigs(int s) {
        if (s == 0) jump("bots");
        if (s == 50) Audio.hush();
        if (s == 60) screen.gallery = 3;
        if (s == 70) shoot("a0_all");
        if (s == 71) screen.gallery = 0;
        if (s == 90) jump("club");
        for (int k = 0; k < 3; k++) {
            int a = s - 170 - k * 110;
            if (a == 0) jump("arms:" + (4 + k));
            for (int r = 0; r < 2; r++) {
                if (a == 10 + r * 30) for (Puppet p : PUPPETS.values()) if (p.hero == 1 + r * 4) go(p.x + 0.7, p.z, 4.6F, 24);
                if (a == 20 + r * 30) shoot("a1_" + k + r + "_away");
                if (a == 21 + r * 30) for (Puppet p : PUPPETS.values()) if (p.hero >= 0) {
                    p.anim = k == 0 || k == 1 && p.hero < 3 ? "shoot" : "attack";
                    p.animStart = now;
                }
                if (a == 23 + r * 30) shoot("a1_" + k + r + "_hand");
                if (a == 27 + r * 30) shoot("a1_" + k + r + "_blow");
            }
        }
        if (s == 505) bye(0);
    }

    /** The quest panel, the maps, the sheet with its dots, the bench for weapons, what lies broken. */
    private void sheets(int s) {
        if (s == 0) shoot("b0_table");
        if (s == 50) Audio.hush();
        if (s == 60) jump("club");
        if (dialog != null && s > 60 && s % 8 == 0) send("a", "close");
        if (s == 150) shoot("b1_quest");
        if (s == 152) jump("at:28:20");
        if (s == 172) jump("at:26:14");
        if (s == 190) {
            check("the map is drawn: " + Chart.squares(), Chart.squares() > 200);
            jump("junk");
        }
        if (s == 196) {
            check("the broken weapon can be seen", loot != null && loot.toString()
                .contains("\"x\":1"));
            for (JsonElement e : loot.getAsJsonArray("gear")) if (i(e.getAsJsonObject(), "x") == 1) foe = i(e.getAsJsonObject(), "u");
            screen.mx = (int) screen.half[4] + 30;
            screen.my = (int) screen.half[1] + 30;
            shoot("b2_broken");
        }
        if (s == 199) screen.rigUp("g" + foe);
        if (s == 204) shoot("b2_strip");
        if (s == 206) screen.keyTyped((char) 27, org.lwjgl.input.Keyboard.KEY_ESCAPE);
        if (s == 208) send("a", "shut");
        if (s == 209) loot = null;
        if (s == 210) jump("kit");
        if (s == 216) shoot("b3_side");
        if (s == 236) check("the sheet opens by itself", screen.bagOpen && screen.page);
        if (s == 238) screen.bagOpen = false;
        if (s == 240) screen.keyTyped('ь', org.lwjgl.input.Keyboard.KEY_M);
        if (s == 246) shoot("b4_map");
        if (s == 248) {
            screen.keyTyped('ь', org.lwjgl.input.Keyboard.KEY_M);
            screen.keyTyped('л', org.lwjgl.input.Keyboard.KEY_K);
        }
        if (s == 254) shoot("b5_sheet");
        if (s == 255) screen.tryWant("wit");
        if (s == 258) shoot("b5_want");
        if (s == 259) {
            foe = i(state, "points");
            send("a", "grow", "what", "wit");
        }
        if (s == 266) check("a dot was bought: " + foe + " -> " + i(state, "points"), i(state, "points") == foe - 1);
        if (s == 267) screen.keyTyped('ш', org.lwjgl.input.Keyboard.KEY_I);
        if (s == 272) shoot("b6_bag");
        for (int k = 0; k < 3; k++) {
            String w = new String[] { "pistol", "bat", "tommy" }[k];
            if (s == 274 + k * 20) check("the bench for " + w, screen.tryRig(w, true));
            if (s == 278 + k * 20) shoot("b7_" + w);
            if (s == 279 + k * 20) for (JsonElement g : state.getAsJsonArray("bag")) if (s(g.getAsJsonObject(), "b").equals(w)) for (JsonElement p : state.getAsJsonArray("bag")) if (com.larper.wod.game.Gear.suits(s(p.getAsJsonObject(), "b"), w)) send("a", "mod", "u", i(g.getAsJsonObject(), "u"), "part", i(p.getAsJsonObject(), "u"), "on", true);
            if (s == 280 + k * 20) screen.tryRig(w, false);
            if (s == 288 + k * 20) shoot("b7_" + w + "_done");
        }
        if (s == 336) screen.keyTyped((char) 27, org.lwjgl.input.Keyboard.KEY_ESCAPE);
        if (s == 338) screen.tryHover("tommy");
        if (s == 342) shoot("b8_tip");
        if (s == 344) screen.tryHover("silencer");
        if (s == 345) screen.tryHover("katana");
        if (s == 349) shoot("b8_tip2");
        if (s == 351) screen.tryHover("whet");
        if (s == 355) shoot("b8_part");
        if (s == 358) bye(0);
    }

    private void wear(int s) {
        if (s == 0) jump("bots");
        if (s == 50) Audio.hush();
        if (s == 90) jump("club");
        for (int k = 0; k < 3; k++) {
            int a = s - 170 - k * 80;
            if (a == 0) jump("arms:" + k);
            for (int r = 0; r < 2; r++) {
                if (a == 12 + r * 30) for (Puppet p : PUPPETS.values()) if (p.hero == 1 + r * 4) go(p.x + 0.7, p.z, 4.6F, 24);
                if (a == 24 + r * 30) shoot("60_" + k + r + "_idle");
                if (a == 25 + r * 30) for (Puppet p : PUPPETS.values()) if (p.hero >= 0) {
                    p.anim = k == 1 ? "shoot" : "attack";
                    p.animStart = now;
                }
                if (a == 29 + r * 30) shoot("60_" + k + r + "_wind");
                if (a == 34 + r * 30) shoot("60_" + k + r + "_hit");
            }
        }
        if (s == 412) screen.keyTyped('ш', org.lwjgl.input.Keyboard.KEY_I);
        if (s == 420) screen.tryHold(mine() == null ? "" : mine().look.split("[,.+]")[0]);
        if (s == 426) shoot("61_hold");
        if (s == 428) screen.keyTyped('ш', org.lwjgl.input.Keyboard.KEY_I);
        if (Stage.shown != null) for (int k = 0; k < 3; k++) for (com.larper.wod.game.Scene.Thing t : Stage.shown.things) if (t.id.equals("c_club_" + (k + 1))) {
            if (s == 432 + k * 30) {
                jump("at:" + t.x + ":" + t.z);
                say("cache " + (k + 1) + " at " + t.x + " " + t.z);
            }
            if (s == 445 + k * 30) go(t.x, t.z, 5, 30);
            if (s == 455 + k * 30) shoot("62_cache" + (k + 1));
            if (s == 456 + k * 30) send("a", "do", "id", t.id, "act", "use");
            if (s == 461 + k * 30) shoot("62_cache" + (k + 1) + "_open");
            if (s == 460 + k * 30 + 1) send("a", "close");
        }
        if (s == 540) bye(0);
    }

    private int foe;
    private String lugged = "";

    /** The weapons on the back and in the hands, the sliders, the way out of a fight, the hero who plays alone, the talk of many. */
    private void fresh(int s) {
        if (s == 0) jump("bots");
        if (s == 45) jump("rich");
        if (s == 50) Audio.hush();
        if (s == 90) jump("club");
        for (int k = 0; k < 3; k++) {
            int a = s - 170 - k * 40;
            if (a == 0) jump("arms:" + k);
            for (int r = 0; r < 2; r++) {
                if (a == 8 + r * 16) for (Puppet p : PUPPETS.values()) if (p.hero == 1 + r * 4) go(p.x, p.z, 5, p.id * 37 % 360);
                if (a == 8 + r * 16) for (Puppet p : PUPPETS.values()) if (p.hero >= 0) p.gaze = 0;
                if (a == 15 + r * 16) shoot("64_stow" + k + r);
                if (a == 16 + r * 16) Stage.yaw = Stage.wantYaw = Stage.yaw + 180;
                if (a == 21 + r * 16) shoot("64_stow" + k + r + "_back");
            }
        }
        if (s == 290) {
            boolean all = true;
            for (Puppet p : PUPPETS.values()) if (p.hero >= 0) all &= p.stowed;
            check("weapons are put away without a fight", all);
            for (Puppet p : PUPPETS.values()) if (p.side == 1 && !p.down()) foe = p.id;
            Puppet p = PUPPETS.get(foe);
            if (p != null) go(p.x, p.z, 9, 20);
        }
        if (s == 308) screen.keyTyped((char) 27, org.lwjgl.input.Keyboard.KEY_ESCAPE);
        for (int n = 0; n < 6; n++) {
            float[] q = screen.rails[n];
            if (s == 314 + n * 4 && q != null) {
                screen.mx = (int) (q[0] + q[2] * 0.9F);
                screen.my = (int) q[1];
                screen.click(0);
                screen.mx = (int) (q[0] + q[2] * (0.2F + n * 0.1F));
                screen.slide();
                screen.settle();
            }
        }
        if (s == 338) shoot("66_sliders");
        if (s == 339) {
            int[] v = Wod.VOLUME;
            check("sliders: " + java.util.Arrays.toString(v) + " master " + MC.gameSettings.getSoundLevel(net.minecraft.client.audio.SoundCategory.MASTER), Math.abs(v[0] - 30) < 2 && Math.abs(v[1] - 40) < 2 && Math.abs(v[2] - 50) < 2 && Math.abs(v[3] - 60) < 2 && Math.abs(v[4] - 70) < 2);
            for (int i = 0; i < Wod.VOLUME.length; i++) Wod.VOLUME[i] = 100;
            Wod.keepSound();
            MC.gameSettings.setSoundLevel(net.minecraft.client.audio.SoundCategory.MASTER, 1);
        }
        if (s == 340) screen.keyTyped((char) 27, org.lwjgl.input.Keyboard.KEY_ESCAPE);
        if (s == 342) jump("node:midwife");
        if (s == 352) {
            if (dialog == null) say("FAIL no talk");
            else {
                com.google.gson.JsonParser j = new com.google.gson.JsonParser();
                hints = j.parse("[{\"i\":1,\"n\":0},{\"i\":2,\"n\":0},{\"i\":3,\"n\":1},{\"i\":4,\"n\":-1}]").getAsJsonArray();
            }
        }
        if (s == 358) shoot("67_speaks");
        if (s == 360 && dialog != null) {
            dialog.addProperty("host", 1);
            picked = json("who", "Виктор", "t", "Мы пришли поговорить.");
            pickedAt = now;
        }
        if (s == 366) shoot("67_listens");
        if (s == 368 && dialog != null) dialog.remove("host");
        if (s == 369) send("a", "close");
        if (s == 372) jump("fight");
        if (s == 378) Stage.follow = true;
        if (s == 378) Stage.wantDist = Stage.dist = 9;
        for (int k : new int[] { 376, 379, 382, 386, 400 }) if (s == k) shoot("68_draw_" + s);
        if (s == 400) {
            Puppet m = mine();
            check("the weapon is in the hand in a fight", inFight() && m != null && !m.stowed);
            say("flee: " + (s(fight(), "flee").isEmpty() ? "possible" : s(fight(), "flee")));
        }
        if (s == 402) screen.keyTyped('о', org.lwjgl.input.Keyboard.KEY_J);
        if (s == 420) check("plays alone", b(me(), "auto"));
        if (s == 420) shoot("69_auto");
        if (s > 420 && s < 520 && s % 25 == 0) {
            shoot("69_auto_" + s);
            say("round " + i(fight(), "round") + " cur " + i(fight(), "cur") + " me " + i(me(), "actor"));
        }
        if (s == 520) screen.keyTyped('о', org.lwjgl.input.Keyboard.KEY_J);
        if (s == 530) check("back at the table", !b(me(), "auto"));
        if (s >= 532 && s < 580 && s % 12 == 4 && inFight() && !seen.contains("flees")) { // the corner farthest from every foe
            Scene.Thing far = null;
            double best = -1;
            for (Scene.Thing t : Stage.shown.things) {
                double l = 99;
                for (Puppet p : PUPPETS.values()) if (p.side == 1 && !p.down()) l = Math.min(l, Math.hypot(p.x - t.x, p.z - t.z));
                if (l > best) {
                    best = l;
                    far = t;
                }
            }
            if (far != null) jump("at:" + far.x + ":" + far.z);
        }
        if (s > 536 && s < 580 && inFight() && s(fight(), "flee").isEmpty() && seen.add("flees")) {
            say("can flee at " + s);
            foe = s;
            shoot("69_flee");
        }
        if (foe > 536 && s == foe + 3) screen.keyTyped('г', org.lwjgl.input.Keyboard.KEY_U);
        if (s == 590) check("out of the fight", !inFight());
        if (s == 592) shoot("69_free");
        if (s > 294 && s < 304) for (Puppet p : PUPPETS.values()) if (p != mine() && !p.down()) {
            p.side = 1; // only here and until the next word of the server
            p.notice = 45;
            p.seen = true;
            p.seenAt = now;
            go(p.x, p.z, 9, 20);
            if (s == 302) shoot("65_eye");
            break;
        }
        if (s == 594) check("the looks are kept: " + s(me(), "look"), s(me(), "look").endsWith("@331723"));
        if (s == 596) jump("fight");
        if (s == 604 || s == 628 || s == 638) jump("win"); // others may have heard the first one
        if (s == 636) for (JsonElement e : state.getAsJsonArray("bag")) if (i(e.getAsJsonObject(), "w") < 0 && i(e.getAsJsonObject(), "u") % 3 > 0) send("a", "drop", "u", i(e.getAsJsonObject(), "u"));
        if (s == 640) jump("loot");
        if (s == 650) {
            check("the body is open", loot != null);
            shoot("62_body");
        }
        if (s == 652 && loot != null && loot.getAsJsonArray("gear")
            .size() > 0) {
            lugged = "g" + i(loot.getAsJsonArray("gear")
                .get(0)
                .getAsJsonObject(), "u");
            screen.tryLug(lugged, true);
        }
        if (s == 654) shoot("62_lug");
        if (s == 655) screen.release();
        if (s == 665) check("dragged out of the body", state.get("bag")
            .toString()
            .contains("\"u\":" + lugged.replace("g", "") + ","));
        if (s == 666) send("a", "unequip", "u", Integer.parseInt("0" + lugged.replace("g", "")));
        if (s == 670) jump("loot");
        if (s == 676) screen.tryLug("blood", false);
        if (s == 678) screen.release();
        if (s == 688) check("put into the pockets of the body", loot != null && loot.get("items")
            .toString()
            .contains("blood"));
        if (s == 690) send("a", "take", "n", "all");
        if (s == 694) send("a", "shut");
        if (s == 695) loot = null;
        if (s == 700) screen.keyTyped('ш', org.lwjgl.input.Keyboard.KEY_I);
        if (s == 710) shoot("62_worn");
        if (s == 712) bye(0);
    }

    /** New weapons in the hands, shapes of the powers, help for a friend, those who lead. */
    private void arsenal(int s) {
        if (s == 0) jump("bots");
        if (s == 45) jump("rich");
        if (s == 50) Audio.hush();
        if (s == 90) jump("club");
        if (s == 170) jump("arms");
        if (s == 178) for (Puppet p : PUPPETS.values()) if (p.hero == 1) go(p.x, p.z, 5, 70);
        if (s == 186) shoot("50_arms");
        if (s == 187) for (Puppet p : PUPPETS.values()) if (p.hero == 7) go(p.x, p.z, 5, -70);
        String[] f = { "quake", "beam", "rise", "flash", "chains", "cloud", "drops", "swarm", "ring" };
        for (int i = 0; i < f.length; i++) {
            if (s == 189) shoot("50_arms2");
            if (s == 190) {
                Puppet m = mine();
                go(m.x, m.z, 8, 20);
            }
            if (s == 190 + i * 14) jump("power:" + f[i]);
            if (s == 196 + i * 14) shoot("51_" + f[i]);
        }
        if (s == 320) for (Puppet p : PUPPETS.values()) if (p.hero >= 0 && p != mine()) {
            who = p;
            jump("near:" + p.id);
            break;
        }
        if (s == 326) screen.aimAt("share", who);
        if (s == 328) shoot("52_help");
        if (s == 330) screen.aimAt("share", null);
        if (s == 340) {
            boolean rests = false;
            for (JsonElement e : state.getAsJsonArray("moves")) if (s(e.getAsJsonObject(), "id").equals("share")) rests = i(e.getAsJsonObject(), "left") > 0;
            say(rests ? "blood is given to a friend" : "FAIL blood was not given to a friend");
        }
        if (s == 345) screen.keyTyped('ш', org.lwjgl.input.Keyboard.KEY_I);
        if (s == 352) shoot("53_bag");
        if (s == 353) screen.keyTyped('ш', org.lwjgl.input.Keyboard.KEY_I);
        if (s == 370) jump("chief");
        if (s > 380 && s < 620 && s % 14 == 0) shoot("55_chief_" + s);
        if (s > 380 && s < 620 && s % 10 == 0 && myTurn()) send("a", "end");
        if (s == 384) cursor(0.54, 0.05);
        if (s == 440) cursor(0.5, 0.6);
        if (s == 625) bye(0);
    }

    private int fightAt, rounds;
    private Puppet who;

    /** The night trade, the backpack without a bottom and everything that flies. */
    private void market(int s) {
        if (s == 0) jump("club");
        if (s == 60) jump("market");
        if (s == 66) shoot("70_talk");
        if (s == 70) send("a", "choose", "n", 0);
        if (s == 80) {
            check("the counter is open", loot != null && b(loot, "shop") && loot.getAsJsonArray("gear").size() > 0);
            cursor(0.65, 0.4);
            shoot("70_shop");
        }
        if (s == 84) for (int i = 0; i < 9; i++) {
            screen.mx = (int) screen.half[0] + 20;
            screen.my = (int) screen.half[1] + 20;
            screen.roll(1);
        }
        if (s == 88) {
            check("the long list rolls: " + screen.rolled[2], screen.rolled[2] > 0);
            shoot("70_rolled");
            foe = i(state, "cash");
            screen.tryLug("blood", true);
        }
        if (s == 90) {
            shoot("70_carry");
            screen.release();
        }
        if (s == 98) {
            check("bought: " + foe + " -> " + i(state, "cash"), i(state, "cash") < foe);
            foe = i(state, "cash");
            screen.tryLug("molotov", false);
        }
        if (s == 100) screen.release();
        if (s == 108) {
            check("sold: " + foe + " -> " + i(state, "cash"), i(state, "cash") > foe);
            screen.mx = (int) screen.half[4] + 30;
            screen.my = (int) screen.half[1] + 30;
            screen.click(1);
        }
        if (s == 112) shoot("70_menu");
        if (s == 114) screen.keyTyped((char) 27, org.lwjgl.input.Keyboard.KEY_ESCAPE);
        if (s == 116) screen.keyTyped((char) 27, org.lwjgl.input.Keyboard.KEY_ESCAPE);
        if (s == 122) {
            check("the counter is closed", loot == null);
            screen.tryBag("");
        }
        if (s == 126) shoot("71_bag");
        if (s == 128) for (int i = 0; i < 50; i++) {
            screen.mx = (int) screen.lists[0][0] + 20;
            screen.my = (int) screen.lists[0][1] + 20;
            screen.roll(1);
        }
        if (s == 132) {
            check("the backpack rolls: " + screen.rolled[0] + " of " + (int) screen.lists[0][4], screen.rolled[0] > 0 && screen.rolled[0] == (int) screen.lists[0][4]);
            shoot("71_bottom");
            screen.bagOpen = false;
        }
        String[] w = { "chair", "table", "barstool", "crate", "gas", "frag", "molotov", "speaker" };
        int t = s - 140, n = t / 34;
        if (t < 0) return;
        if (n >= w.length) {
            bye(0);
            return;
        }
        String at = "gas frag molotov".contains(w[n]) ? "table" : w[n];
        switch (t % 34) {
            case 0:
                jump("toss" + at);
                break;
            case 7:
                if (inFight()) screen.keyTyped('и', org.lwjgl.input.Keyboard.KEY_B);
                break;
            case 9:
                foe = Stage.shown.taken.size();
                if (!inFight()) break;
                shoot("72_list_" + w[n]);
                java.util.List<String> l = new java.util.ArrayList<>();
                for (String[] q : screen.missiles()) l.add(q[1] + (q[3].isEmpty() ? "" : " (" + q[3] + ")"));
                say("can throw: " + l);
                for (String[] q : screen.missiles()) if (q[1].equals(w[n]) || q[1].equals("prop." + w[n])) for (Puppet p : PUPPETS.values()) if (p.side == 1 && !p.down()) send("a", "toss", "what", q[0], "to", p.id);
                Stage.follow = true;
                Stage.wantDist = 11;
                break;
            case 12: // the foe may have come late
                if (inFight() && w[n].equals(at) && Stage.shown.taken.size() == foe) for (String[] q : screen.missiles()) if (q[1].equals("prop." + w[n])) for (Puppet p : PUPPETS.values()) if (p.side == 1 && !p.down()) {
                    say("once more at " + p.id);
                    send("a", "toss", "what", q[0], "to", p.id);
                }
                screen.tossing = false;
                break;
            case 15:
                shoot("72_fly_" + w[n]);
                break;
            case 20:
                shoot("72_land_" + w[n]);
                break;
            case 26:
                shoot("72_after_" + w[n]);
                break;
            case 32:
                if (inFight()) check("thrown " + w[n], w[n].equals(at) == Stage.shown.taken.size() > foe);
                else say("no room for " + w[n]);
                break;
            default:
        }
    }

    /** The streets at night: cars, lamps, windows, rubbish, those who talk; one place at a time. */
    private void town(int s, int which) {
        String place = new String[] { "club", "station", "street", "flat", "pier", "opera", "forest", "morgue", "court", "den", "pavilion", "clinic" }[which], w = "9" + (char) ('a' + which) + "_";
        if (s == 0) jump(place);
        if (s == 40) Audio.hush();
        if (dialog != null && s % 4 == 0) send("a", "close");
        String[] what = { "truck", "taxi", "jeep", "van", "tipped", "panelit", "lamp", "dj", "puddle" };
        for (int k = 0; k < what.length; k++) {
            if (s == 90 + k * 22) {
                com.larper.wod.game.Scene.Prop best = null;
                for (com.larper.wod.game.Scene.Prop p : Stage.shown.props) if (p.type.equals(what[k]) && !Glow.DEAD.contains(p) && (best == null || Math.hypot(p.x - Stage.shown.spawnX, p.z - Stage.shown.spawnZ) < Math.hypot(best.x - Stage.shown.spawnX, best.z - Stage.shown.spawnZ))) best = p;
                if (best == null) {
                    say("no " + what[k] + " in " + place);
                    seen.add(w + what[k]);
                } else {
                    go(best.x, best.z, what[k].equals("tipped") ? 6 : what[k].equals("dj") || what[k].equals("lamp") ? 14 : 10, 35);
                    if (what[k].equals("panelit")) Stage.yaw = Stage.wantYaw = best.rot + 20;
                    jump("at:" + (best.x + 2) + ":" + (best.z + 3));
                    Stage.follow = false;
                }
            }
            if (s == 108 + k * 22) shoot(w + what[k]);
        }
        if (which == 0) for (float[] l : Stage.shown == null ? new ArrayList<float[]>() : Stage.shown.lights) if (l[7] == 2) { // the dance floor
            if (s == 762) {
                jump("at:" + l[0] + ":" + l[2]);
                go(l[0], l[2], 13, 30);
            }
            if (s > 762) Stage.follow = false;
            if (s == 780 || s == 800 || s == 820) shoot(w + "dance" + s);
        }
        if (which == 0) { // what is heard depends on where the camera is and whether a hero stands there
            if (s == 821) {
                Puppet m = PUPPETS.get(i(me(), "actor")), far = null;
                for (Puppet p : PUPPETS.values()) if (p.hero < 0 && (far == null || Math.hypot(p.x - m.x, p.z - m.z) > Math.hypot(far.x - m.x, far.z - m.z))) far = p;
                check("club heard over the floor: " + Audio.heard(), Audio.heard().contains("club"));
                go(m.x, m.z, 12, 30);
                check("own steps by the camera " + Stage.ear(m.x, m.z, 13, 8), Stage.ear(m.x, m.z, 13, 8) > 0.9F);
                go(far.x, far.z, 12, 30);
                check("steps of a stranger with the camera there but no hero " + Stage.ear(far.x, far.z, 13, 8), Stage.ear(far.x, far.z, 13, 8) == 0);
                check("own steps with the camera away " + Stage.ear(m.x, m.z, 13, 8), Stage.ear(m.x, m.z, 13, 8) == 0);
                go(62, 45, 12, 30);
            }
            if (s == 829) check("no club from the far end of the street: " + Audio.heard() + " under " + Stage.floor(62, 45), !Audio.heard().contains("club") && Audio.heard().contains("city"));
        }
        if (s > 290 && s < 760) { // wait for a talk
            if (s % 60 == 0) {
                Puppet a = null;
                int n = 0;
                for (Puppet p : PUPPETS.values()) if (p.model.startsWith("civ") && (a == null || (p.id * 7 + s) % 13 > (a.id * 7 + s) % 13)) a = p;
                if (a != null) jump("at:" + (a.x + 2) + ":" + (a.z + 2));
                Stage.follow = true;
                Stage.wantDist = Stage.dist = 9;
            }
            if (s % 60 > 24 && now - WodScreen.aired < 0.3F) for (int k = 0; k < 4; k++) if (!seen.contains(w + "talk" + k)) {
                if (since(k)) shoot(w + "talk" + k);
                break;
            }
        }
        if (s == (which == 0 ? 830 : 770)) {
            say("talks seen " + WodScreen.gossips);
            bye(0);
        }
    }

    private int lastTalk;

    private boolean since(int k) {
        if (step - lastTalk < 25) return false;
        lastTalk = step;
        return true;
    }

    private void look() {
        step++;
        int s = step;
        if (s == 1) cursor(0.4, 0.5);
        if (s == 50) shoot("01_create");
        boolean fresh = System.getProperty("wod.scenes", "")
            .startsWith("29,");
        if (fresh && s == 20) screen.tryStyle(true, 3, 3, 1, 7, 2, 3);
        if (fresh && s == 32) shoot("63_style");
        if (fresh && s == 34) screen.tryStyle(false);
        if (s == 52) send("a", "create", "name", "Виктор", "clan", 3, "ready", true, "face", fresh ? "331723" : "------");
        if (s == 100) cursor(0.55, 0.6);
        if (s == 150) shoot("02_gm");
        if (s == 155) Audio.hush();
        if (s == 210) shoot("03_table");
        if (s == 212) screen.keyTyped('й', org.lwjgl.input.Keyboard.KEY_Q);
        if (s == 225) shoot("04_ask");
        if (s == 226) screen.keyTyped('й', org.lwjgl.input.Keyboard.KEY_Q);
        String[] sc = { "club", "metro", "forest", "clinic", "roof", "womb", "morgue", "refuge", "flat", "station", "opera", "pavilion", "aurora", "crypt" };
        String[] part = System.getProperty("wod.scenes", "0,5").split(",");
        int from = Integer.parseInt(part[0]), to = Integer.parseInt(part[1]);
        if (from == 30) {
            market(s - 60);
            return;
        }
        if (from == 31) {
            rigs(s - 60);
            return;
        }
        if (from == 32) {
            sheets(s - 60);
            return;
        }
        if (from >= 290) { // every place from far above, then a walk through the new parts
            plans(s - 60, from - 290);
            return;
        }
        if (from == 29) {
            fresh(s - 60);
            return;
        }
        if (from == 23) { // closer than any player gets
            wear(s - 60);
            return;
        }
        if (from >= 40 && from < 60) {
            town(s - 60, from - 40);
            return;
        }
        if (from == 28) {
            for (int k = 0; k < 3; k++) if (s == 168 + k * 6) shoot("81_" + k);
            for (int k = 0; k < 8; k++) if (s == 63 + k * 12) shoot("80_" + k);
            if (s == 190) bye(0);
            return;
        }
        if (from == 27) {
            if (s == 60) jump("club");
            if (s == 150) audit();
            return;
        }
        if (from == 25) {
            secret(s - 60);
            return;
        }
        if (from == 26) {
            range(s - 60);
            return;
        }
        if (from == 24) {
            beasts(s - 60);
            return;
        }
        if (from == 22) {
            arsenal(s - 60);
            return;
        }
        if (from >= 20) {
            ui(s);
            return;
        }
        double[][][] v = { { { 9, 30, 15, 45 }, { 20, 27, 13, 20 }, { 25, 17, 17, 40 }, { 29, 7, 13, 20 } }, { { 8, 17, 14, 45 }, { 34, 12, 18, 30 }, { 30, 29, 13, 20 }, { 13, 29, 11, 45 } }, { { 8, 42, 15, 45 }, { 28, 11, 17, 30 }, { 41, 17, 14, 30 }, { 56, 13, 12, 20 } },
            { { 14, 33, 16, 30 }, { 14, 23, 13, 40 }, { 44, 14, 13, 30 }, { 28, 13, 13, 30 } }, { { 11, 20, 14, 60 }, { 26, 18, 18, 45 }, { 41, 20, 13, 40 } }, { { 28, 39, 14, 30 }, { 28, 22, 15, 45 }, { 9, 22, 13, 20 }, { 28, 7, 13, 0 } }, { { 9, 25, 14, 45 }, { 24, 14, 15, 30 }, { 32, 16, 12, 20 }, { 41, 16, 13, 40 } },
            { { 20, 27, 16, 30 }, { 24, 15, 16, 30 }, { 13, 14, 11, 40 }, { 31, 16, 11, 20 } }, { { 14, 30, 15, 45 }, { 28, 20, 14, 30 }, { 13, 10, 12, 30 }, { 28, 10, 13, 20 } }, { { 24, 32, 16, 45 }, { 18, 20, 16, 30 }, { 43, 20, 14, 30 }, { 30, 10, 14, 25 } }, { { 25, 35, 16, 45 }, { 20, 7, 14, 20 }, { 20, 17, 16, 30 }, { 37, 15, 12, 30 } },
            { { 19, 31, 16, 45 }, { 28, 13, 14, 20 }, { 14, 14, 14, 30 }, { 38, 9, 12, 30 } }, { { 14, 29, 16, 45 }, { 24, 17, 15, 30 }, { 13, 8, 12, 30 }, { 35, 9, 12, 20 } }, { { 20, 38, 14, 30 }, { 20, 28, 13, 20 }, { 20, 12, 13, 30 }, { 12, 14, 13, 40 } } };
        int k = from + (s - 230) / 230, q = (s - 230) % 230;
        if (s >= 230 && k < to) {
            if (q == 0) jump(sc[k]);
            if (q == 22) shoot("1" + k + "_" + sc[k] + "_dive");
            for (int i = 0; i < v[k].length; i++) {
                if (q == 80 + i * 24) {
                    go(v[k][i][0], v[k][i][1], (float) v[k][i][2], (float) v[k][i][3]);
                    Stage.tilt = i == 0 ? -26 : 0;
                    if (i > 0) jump("at:" + v[k][i][0] + ":" + v[k][i][1]);
                }
                if (q == 98 + i * 24) shoot("1" + k + "_" + sc[k] + "_" + i);
            }
            if (q == 178) {
                Stage.follow = true;
                Stage.wantDist = Stage.dist = 12;
                for (Puppet p : PUPPETS.values()) if (sc[k].equals("club") && p.key.equals("fedor") || sc[k].equals("roof") && p.side == 1) {
                    send("a", "do", "id", "#" + p.id, "act", sc[k].equals("club") ? "talk" : "attack");
                    break;
                }
            }
            if (q == 226 && (dialog != null || fight() != null)) shoot("2" + k + "_" + (dialog != null ? "dialog" : "fight"));
            return;
        }
        if (from >= 5) s -= 200;
        s -= 230 * (to - from + 1);
        if (from >= 5) {
            if (s >= 0) bye(0);
            return;
        }
        if (s == 0) shoot("30_fight");
        if (s == 1) for (Puppet p : PUPPETS.values()) if (p.side == 1) {
            send("a", "skill", "i", 0, "to", p.id);
            break;
        }
        if (s == 8) shoot("31_disc");
        if (s == 40) shoot("32_fight");
        if (s > 40 && s < 250) {
            if (s % 6 == 0) bot();
            if (s % 20 == 0) shoot("33_fight_" + s);
        }
        if (s == 255) jump("end:anarch");
        if (s == 420) shoot("40_end");
        if (s == 425) send("a", "home");
        if (s == 424) say("letters " + Audio.spoken);
    }
}
