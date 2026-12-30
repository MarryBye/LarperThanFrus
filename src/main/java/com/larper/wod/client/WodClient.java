package com.larper.wod.client;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Queue;
import java.util.Set;
import java.util.TreeMap;
import java.util.concurrent.ConcurrentLinkedQueue;

import net.minecraft.client.Minecraft;
import net.minecraft.client.audio.SoundCategory;
import net.minecraft.client.gui.GuiDisconnected;
import net.minecraft.client.gui.GuiMainMenu;
import net.minecraftforge.client.event.FOVUpdateEvent;
import net.minecraftforge.client.event.GuiOpenEvent;
import net.minecraftforge.client.event.GuiScreenEvent;
import net.minecraftforge.client.event.MouseEvent;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import net.minecraftforge.client.event.sound.PlaySoundEvent17;
import net.minecraftforge.client.event.sound.SoundEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.living.LivingEvent;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.larper.wod.Msg;
import com.larper.wod.Quiet;
import com.larper.wod.Wod;
import com.larper.wod.game.Scene;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.eventhandler.Event;
import cpw.mods.fml.common.eventhandler.EventPriority;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.InputEvent;
import cpw.mods.fml.common.gameevent.TickEvent;
import cpw.mods.fml.common.network.FMLNetworkEvent;

/** What the client knows about the campaign, and the switch that turns Minecraft off. */
public class WodClient extends Wod.Proxy {

    static final Minecraft MC = Minecraft.getMinecraft();

    static final class Fx {

        String kind;
        float start;
        double x, y, z, tx, ty, tz;
        int id = -1, n, color = 0xffffff, said;
        String text = "", shape = "";
    }

    static final class Line {

        String text;
        float at;
        int color;
    }

    private static final class In {

        String kind;
        JsonObject o;
    }

    private static final Queue<In> INBOX = new ConcurrentLinkedQueue<>();
    public static boolean active;
    static WodScreen screen;
    static JsonObject state;
    static final Map<Integer, Puppet> PUPPETS = new TreeMap<>();
    static final List<Fx> FX = new ArrayList<>();
    static final List<Line> LOG = new ArrayList<>(), NOTES = new ArrayList<>();
    static final Set<String> VISIBLE = new HashSet<>(), OPEN = new HashSet<>(), USED = new HashSet<>();
    static JsonObject dialog, dice, ending;
    /** Who listens to the talk with this player and what each of them would say; what the one who speaks has said last. */
    static JsonArray hints = new JsonArray();
    static JsonObject picked;
    static float pickedAt = -99;
    static String secret, card = "";
    static JsonObject spoils, loot, result;
    static float resultAt = -99, spoilsAt = -99, pulseAt = -99, diceAt = -99, secretAt = -99, turnAt = -99, cardAt = -99, beastAt = -99, now, dt;
    static String sceneName = "elysium";
    static boolean dawn;
    private static long born = System.nanoTime();
    private static long last;

    @Override
    public void init() {
        MinecraftForge.EVENT_BUS.register(this);
        FMLCommonHandler.instance()
            .bus()
            .register(this);
        String test = System.getProperty("wod.autotest");
        if (test != null) try {
            Class.forName("com.larper.wod.client.AutoTest")
                .newInstance();
        } catch (Exception e) {
            Wod.LOG.error("No autotest", e);
        }
    }

    @Override
    public void receive(String kind, JsonObject o) {
        In i = new In();
        i.kind = kind;
        i.o = o;
        INBOX.add(i);
    }

    @Override
    public boolean mutes(Event e) {
        return active && MC.func_152345_ab() && !Quiet.keeps(e)
            && (e instanceof TickEvent || e instanceof InputEvent || e instanceof MouseEvent || e instanceof GuiOpenEvent || e instanceof GuiScreenEvent || e instanceof RenderGameOverlayEvent || e instanceof SoundEvent || e instanceof PlaySoundEvent17 || e instanceof LivingEvent || e instanceof FOVUpdateEvent);
    }

    static void send(Object... kv) {
        Wod.net.sendToServer(new Msg("act", json(kv)));
    }

    static JsonObject json(Object... kv) {
        JsonObject j = new JsonObject();
        for (int i = 0; i < kv.length; i += 2) {
            Object v = kv[i + 1];
            if (v instanceof Number) j.addProperty((String) kv[i], (Number) v);
            else if (v instanceof Boolean) j.addProperty((String) kv[i], (Boolean) v);
            else j.addProperty((String) kv[i], String.valueOf(v));
        }
        return j;
    }

    static void quit() {
        Wod.net.sendToServer(new Msg("quit", new JsonObject()));
    }

    // ---------------------------------------------------------------- the switch

    private static void begin() {
        active = true;
        state = null;
        dialog = dice = ending = null;
        secret = null;
        loot = result = spoils = null;
        Progress.load();
        card = "";
        dawn = false;
        sceneName = "elysium";
        PUPPETS.clear();
        FX.clear();
        LOG.clear();
        NOTES.clear();
        Stage.reset();
        MC.getSoundHandler()
            .stopSounds();
        Audio.start();
        screen = new WodScreen();
        MC.displayGuiScreen(screen);
        Wod.LOG.info("The table is set");
    }

    private static void end() {
        if (!active) return;
        active = false;
        Audio.stop();
        INBOX.clear();
        if (MC.theWorld != null) MC.displayGuiScreen(null);
        Wod.LOG.info("Back to Minecraft");
    }

    @SubscribeEvent
    public void onTick(TickEvent.ClientTickEvent e) {
        if (e.phase != TickEvent.Phase.START) return;
        drain();
        if (!active) return;
        if (MC.theWorld == null && MC.thePlayer == null && !(MC.currentScreen instanceof WodScreen)) return;
        if (MC.theWorld != null && MC.currentScreen != screen) MC.displayGuiScreen(screen);
        MC.thePlayer.motionX = MC.thePlayer.motionZ = 0;
    }

    @SubscribeEvent
    public void onLeave(FMLNetworkEvent.ClientDisconnectionFromServerEvent e) {
        INBOX.clear();
        active = false;
        Audio.stop();
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public void onScreen(GuiOpenEvent e) {
        if (!active || MC.theWorld == null || e.gui instanceof WodScreen || e.gui instanceof GuiMainMenu || e.gui instanceof GuiDisconnected) return;
        if (e.gui == null && !active) return;
        e.gui = screen;
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public void onSound(PlaySoundEvent17 e) {
        if (active) e.result = null;
    }

    /** Called instead of the whole frame of Minecraft; false gives the frame back. */
    public static boolean frame(float partial) {
        if (!active || MC.theWorld == null) return false;
        drain();
        if (!active) return false;
        long n = System.nanoTime();
        now = (n - born) / 1e9F;
        dt = Math.min(0.1F, (n - last) / 1e9F);
        last = n;
        Audio.master = MC.gameSettings.getSoundLevel(SoundCategory.MASTER);
        Stage.frame();
        screen.paint();
        return true;
    }

    // ---------------------------------------------------------------- messages

    private static void drain() {
        for (In i; (i = INBOX.poll()) != null;) try {
            if (i.kind.equals("start")) begin();
            else if (i.kind.equals("home")) end();
            else if (active) handle(i.kind, i.o);
        } catch (Exception e) {
            Wod.LOG.error("Message " + i.kind + " " + i.o, e);
        }
    }

    static String s(JsonObject o, String k) {
        return o != null && o.has(k) ? o.get(k)
            .getAsString() : "";
    }

    static int i(JsonObject o, String k) {
        return o != null && o.has(k) ? o.get(k)
            .getAsInt() : -1;
    }

    static boolean b(JsonObject o, String k) {
        return o != null && o.has(k) && o.get(k)
            .getAsBoolean();
    }

    static JsonObject me() {
        if (state != null) for (JsonElement e : state.getAsJsonArray("heroes")) if (i(e.getAsJsonObject(), "i") == i(state, "me")) return e.getAsJsonObject();
        return null;
    }

    static Puppet mine() {
        JsonObject m = me();
        return m == null ? null : PUPPETS.get(i(m, "actor"));
    }

    static JsonObject fight() {
        return state != null && state.has("fight") ? state.getAsJsonObject("fight") : null;
    }

    static boolean inFight() {
        JsonObject f = fight();
        if (f != null) for (JsonElement e : f.getAsJsonArray("order")) if (e.getAsInt() == i(me(), "actor")) return true;
        return false;
    }

    /** The Beast has the body of this player: he can only look on. */
    static boolean raging() {
        Puppet p = mine();
        return p != null && p.beast() && !p.down();
    }

    static boolean myTurn() {
        return inFight() && i(fight(), "cur") == i(me(), "actor") && !raging();
    }

    static String phase() {
        return s(state, "phase");
    }

    static void log(String t, int color) {
        Line l = new Line();
        l.text = t;
        l.at = now;
        l.color = color;
        LOG.add(l);
        if (LOG.size() > 60) LOG.remove(0);
    }

    static void note(String t) {
        Line l = new Line();
        l.text = t;
        l.at = now;
        l.color = 0xFFE8D8B0;
        NOTES.add(l);
        if (NOTES.size() > 4) NOTES.remove(0);
        log(t, 0xFFC8B890);
    }

    private static void set(Set<String> to, JsonArray a) {
        to.clear();
        for (JsonElement e : a) to.add(e.getAsString());
    }

    private static void handle(String kind, JsonObject o) {
        switch (kind) {
            case "state":
                state = o;
                break;
            case "cams":
                Stage.lens = o;
                Stage.lensAt = now;
                break;
            case "scene":
                Stage.lens = null;
                Chart.clear();
                sceneName = s(o, "name");
                dawn = b(o, "dawn");
                PUPPETS.clear();
                dialog = loot = null;
                VISIBLE.clear();
                OPEN.clear();
                Stage.seed = i(o, "seed");
                Stage.travel(sceneName, s(o, "from"));
                Audio.play("whoosh", 0.8F, 0, 0.5F);
                break;
            case "map":
                Chart.take(o);
                break;
            case "spoils":
                spoils = o;
                spoilsAt = now;
                break;
            case "study":
                studied = o;
                studiedAt = now;
                break;
            case "loot":
                if (loot == null || !b(loot, "shop") || o.has("name")) loot = o.has("name") ? o : null;
                break;
            case "shop": { // the same window as for a body, with prices
                if (!o.has("name")) {
                    if (loot != null && b(loot, "shop")) loot = null;
                    break;
                }
                JsonArray it = new JsonArray();
                JsonObject ask = new JsonObject();
                for (JsonElement e : o.getAsJsonArray("items")) {
                    it.add(e.getAsJsonObject()
                        .get("id"));
                    ask.add(s(e.getAsJsonObject(), "id"), e.getAsJsonObject()
                        .get("ask"));
                }
                for (JsonElement e : o.getAsJsonArray("gear")) ask.add("g" + i(e.getAsJsonObject(), "u"), e.getAsJsonObject()
                    .get("ask"));
                o.add("items", it);
                o.add("ask", ask);
                o.addProperty("shop", true);
                loot = o;
                break;
            }
            case "result":
                result = o;
                resultAt = now;
                break;
            case "mark":
                Progress.add(s(o, "id"));
                break;
            case "things":
                set(VISIBLE, o.getAsJsonArray("on"));
                set(OPEN, o.getAsJsonArray("open"));
                set(USED, o.getAsJsonArray("used"));
                if (Stage.shown != null && o.has("gone")) for (JsonElement e : o.getAsJsonArray("gone")) Stage.shown.take(e.getAsInt());
                break;
            case "actors": {
                Set<Integer> seen = new HashSet<>();
                for (JsonElement e : o.getAsJsonArray("l")) {
                    JsonArray a = e.getAsJsonArray();
                    int id = a.get(0)
                        .getAsInt();
                    seen.add(id);
                    Puppet p = PUPPETS.computeIfAbsent(id, k -> new Puppet());
                    p.id = id;
                    p.model = a.get(1)
                        .getAsString();
                    p.name = a.get(2)
                        .getAsString();
                    p.tx = a.get(3)
                        .getAsDouble();
                    p.tz = a.get(4)
                        .getAsDouble();
                    p.tyaw = a.get(5)
                        .getAsFloat();
                    p.hp = a.get(6)
                        .getAsInt();
                    p.max = a.get(7)
                        .getAsInt();
                    p.side = a.get(8)
                        .getAsInt();
                    p.flags = a.get(9)
                        .getAsInt();
                    p.sit = (p.flags & 4096) != 0;
                    p.hero = a.get(10)
                        .getAsInt();
                    p.key = a.get(11)
                        .getAsString();
                    p.look = a.get(12)
                        .getAsString();
                    p.magic = a.get(13)
                        .getAsString();
                    p.notice = a.get(14)
                        .getAsInt();
                }
                PUPPETS.keySet()
                    .retainAll(seen);
                break;
            }
            case "say": {
                Audio.Speech q = new Audio.Speech();
                q.gm = b(o, "gm");
                q.who = s(o, "who");
                q.text = s(o, "t");
                q.actor = i(o, "actor");
                q.model = model(q.actor);
                q.weigh = b(o, "weigh");
                if (b(o, "narrator")) note(q.text);
                else Audio.say(q);
                log((q.who.isEmpty() ? "" : q.who + ": ") + q.text, q.gm ? 0xFFD09070 : 0xFFB0B8C8);
                break;
            }
            case "hints":
                hints = o.getAsJsonArray("l");
                break;
            case "pick":
                picked = o;
                pickedAt = now;
                log(s(o, "who") + ": «" + s(o, "t") + "»", 0xFFD8C090);
                Audio.play("click", 0.6F, 0, 1);
                break;
            case "dlg": {
                boolean same = dialog != null && line != null && o.has("t") && s(o, "t").equals(line.text) && i(o, "actor") == line.actor;
                dialog = o.has("t") ? o : null;
                if (dialog == null) hints = new JsonArray();
                if (dialog == null && Audio.npc == line) Audio.npc = null;
                if (dialog != null && !same) {
                    Audio.Speech q = new Audio.Speech();
                    q.who = s(o, "who");
                    q.text = s(o, "t");
                    q.actor = i(o, "actor");
                    q.model = model(q.actor);
                    line = q;
                    Audio.say(q);
                }
                break;
            }
            case "dice":
                dice = o;
                diceAt = now;
                Audio.play("dice", 0.9F, 0, 1);
                log(s(o, "who") + ", " + s(o, "l") + ": успехов " + i(o, "ok") + (b(o, "beast") ? ", Зверь!" : ""), 0xFF9A9AA8);
                break;
            case "log":
                log(s(o, "t"), 0xFFD8D0C8);
                break;
            case "note":
                note(s(o, "t"));
                Audio.play("click", 0.6F, 0, 1);
                break;
            case "chat": {
                boolean npc = b(o, "npc");
                if (!npc) log(s(o, "who") + ": " + s(o, "t"), 0xFF90C8E8);
                Fx f = new Fx();
                f.kind = "chat";
                f.shape = !npc ? "" : b(o, "low") ? "low" : "talk";
                f.tx = npc ? o.get("time")
                    .getAsDouble() : 5;
                f.start = now;
                f.id = i(o, "actor");
                f.n = i(o, "hero");
                f.text = s(o, "t");
                if (npc) FX.removeIf(q -> q.kind.equals("chat") && q.id == f.id);
                FX.add(f);
                if (!npc) Audio.play("click", 0.5F, 0, 1.4F);
                break;
            }
            case "secret":
                secret = s(o, "t");
                secretAt = now;
                Audio.play("turn", 0.9F, 0, 0.6F);
                break;
            case "end":
                ending = o;
                break;
            case "fx":
                effect(o);
                break;
            default:
                Wod.LOG.warn("Unknown message " + kind);
        }
    }

    /** The line of the open dialogue: the answers wait for its last letter. */
    static Audio.Speech line;

    /** Who is being looked at closely, and since when. */
    static JsonObject studied;
    static float studiedAt;

    private static String model(int actor) {
        Puppet p = PUPPETS.get(actor);
        return p == null ? "" : p.model;
    }

    /** Whose throat it is: m, f, b a beast, c something without one. */
    private static String throat(Puppet p) {
        if (p == null) return "m";
        if (p.model.equals("quad") || p.model.equals("hitmark")) return "c";
        if (p.beast() || java.util.Arrays.asList("fleshling", "firstborn", "lupine", "gargoyle", "ratghoul", "risen", "tar", "staker", "weaver", "midwife", "deer").contains(p.model)) return "b";
        return Voices.woman(p.model) ? "f" : "m";
    }

    /** What he holds: the gun or the other thing. */
    private static String held(Puppet p, boolean gun) {
        if (p != null) for (String q : p.look.split(",")) {
            String b = q.split("[.+]")[0];
            if (java.util.Arrays.asList("pistol", "smg", "shotgun", "crossbow", "revolver", "sawn", "auto", "rifle", "dragon", "uzi", "tommy")
                .contains(b)) {
                if (gun) return b;
            } else if (!gun && java.util.Arrays.asList("bat", "blade", "katana", "axe", "cane", "knuckles", "dagger", "hammer", "machete", "sledge", "sword", "fireaxe")
                .contains(b)) return b;
        }
        return "";
    }

    private static float around() {
        return 0.94F + Gfx.RND.nextFloat() * 0.12F;
    }

    private static float pan(Puppet p) {
        return p == null ? 0 : Stage.pan(p.x, p.z);
    }

    /** What the last blow was struck with and when: every weapon lands with its own sound. */
    private static String struck = "";
    private static float struckAt = -9;

    private static String landed(String w) {
        if (now - struckAt > 1.2F) return w;
        if (w.equals("blade")) return struck.equals("dagger") ? Gfx.RND.nextBoolean() ? "knife" : "slash" : "axe fireaxe".contains(struck) && !struck.isEmpty() ? "axe" : struck.equals("blade") ? "knife" : w;
        return w.equals("fist") && struck.equals("knuckles") ? "knuckles" : w;
    }

    /** How well the thing that is told of now can be heard from here. */
    private static float ear = 1;

    private static void cry(String name, float vol, float pan, float rate) {
        if (vol * ear > 0.02F) Audio.play(name, vol * ear, pan, rate);
    }

    private static void effect(JsonObject o) {
        String k = s(o, "k");
        Puppet p = PUPPETS.get(i(o, "id"));
        Fx f = new Fx();
        f.kind = k;
        f.start = now;
        f.id = i(o, "id");
        f.n = i(o, "n");
        if (p != null) {
            f.x = p.tx;
            f.z = p.tz;
        }
        float a = pan(p);
        ear = p == null ? 1 : Math.max(p.id == i(me(), "actor") ? 0.35F : 0, Stage.ear(p.x, p.z, 24, 20));
        switch (k) {
            case "anim": {
                String an = s(o, "a");
                if (p != null) p.play(an, now);
                if (an.equals("attack")) {
                    String w = held(p, false);
                    struck = w;
                    struckAt = now;
                    cry(w.isEmpty() || w.equals("knuckles") ? "swing_fist" : "bat axe sledge hammer cane fireaxe".contains(w) ? "swing_heavy" : "swing_blade", 0.7F, a, around() * (w.equals("sledge") ? 0.8F : 1));
                } else if (an.equals("slam")) cry("slam", 0.8F, a, around());
                else if (an.equals("throw")) cry("throw", 0.8F, a, around());
                else if (an.equals("leap")) cry("leap", 0.7F, a, around());
                else if (an.equals("claw")) cry("swing_claw", 0.8F, a, around());
                else if (an.equals("feed")) {
                    cry(s(o, "w").equals("bag") ? "bag" : "bite", 0.9F, a, around());
                    if (s(o, "w").isEmpty()) cry("drink", 0.6F, a, around());
                }
                else if (an.equals("snap")) cry("m_bone", 0.9F, a, 1);
                else if (an.equals("shoot")) {
                    String w = held(p, true);
                    cry(w.equals("auto") || w.equals("smg") || w.equals("uzi") || w.equals("tommy") || p != null && p.model.equals("quad") ? p != null && p.model.equals("quad") ? "drone" : w.equals("auto") ? "auto" : "smg" : w.equals("sawn") ? "shotgun" : w.isEmpty() ? "pistol" : w, 1, a, around() * (w.equals("tommy") ? 0.8F : w.equals("uzi") ? 1.15F : w.equals("sawn") ? 1.1F : 1));
                } else if (an.equals("die")) {
                    String t = throat(p);
                    if (t.equals("c")) {
                        cry("clang", 1, a, 0.7F);
                        cry("servo", 0.9F, a, 0.8F);
                    }
                    else cry("die_" + t, 0.8F, a, around());
                    cry("fall", 0.8F, a, around());
                }
                return;
            }
            case "hit":
                if (p != null) p.play("hit", now);
                String w = s(o, "w"), t = throat(p);
                cry(w.equals("bite") ? "bite" : "hit_" + landed(w.isEmpty() ? "fist" : w), 1, a, around());
                if (t.equals("c")) {
                    cry("clang", 0.5F, a, around() * 1.2F);
                    if (f.n > 3) cry("servo", 0.5F, a, around());
                }
                if (b(o, "last")) cry("gore", w.equals("fist") || w.equals("blunt") ? 0.6F : 0.9F, a, around());
                else if (!t.equals("c") && (f.n > 3 || Gfx.RND.nextInt(2) == 0)) cry("hurt_" + t, 0.6F, a, around());
                break;
            case "heal":
                cry("heal", 0.8F, a, 1);
                break;
            case "miss":
                cry("miss", 0.5F, a, 1.3F);
                break;
            case "shot": {
                Puppet q = PUPPETS.get(i(o, "to"));
                if (q == null) return;
                f.tx = q.tx;
                f.tz = q.tz;
                break;
            }
            case "toss": // what flies, from where, where it falls and in how many ticks
                f.x = o.get("x")
                    .getAsDouble();
                f.z = o.get("z")
                    .getAsDouble();
                f.tx = o.get("tx")
                    .getAsDouble();
                f.tz = o.get("tz")
                    .getAsDouble();
                f.n = i(o, "t");
                f.text = (b(o, "p") ? "prop." : "") + s(o, "w");
                f.shape = s(o, "s");
                break;
            case "burst":
                f.x = o.get("x")
                    .getAsDouble();
                f.z = o.get("z")
                    .getAsDouble();
                f.shape = s(o, "s");
                ear = Stage.ear(f.x, f.z, 34, 26);
                a = Stage.pan(f.x, f.z);
                cry(f.shape.equals("gas") ? "m_gas" : "bang", 1.2F, a, f.shape.equals("gas") ? 1 : 1.2F);
                break;
            case "fire":
                f.x = o.get("x")
                    .getAsDouble();
                f.z = o.get("z")
                    .getAsDouble();
                ear = Stage.ear(f.x, f.z, 30, 24);
                a = Stage.pan(f.x, f.z);
                cry("fire", 1.2F, a, 0.8F);
                cry("bang", 0.6F, a, 0.8F);
                break;
            case "disc": {
                f.n = i(o, "clan");
                f.color = new int[] { 0xff5030, 0xb060ff, 0xe0c030, 0x5080ff }[Math.max(0, f.n)];
                cry("disc" + Math.max(0, Math.min(3, f.n)), 1, a, around());
                Puppet q = PUPPETS.get(i(o, "to"));
                f.tx = q == null ? f.x : q.tx;
                f.tz = q == null ? f.z : q.tz;
                break;
            }
            case "power": { // what a learned discipline or a chief does: s the shape, c the colour
                Puppet q = PUPPETS.get(i(o, "to"));
                f.shape = s(o, "s");
                f.color = i(o, "c");
                f.n = o.has("big") ? 1 : 0;
                f.tx = q == null ? f.x : q.tx;
                f.tz = q == null ? f.z : q.tz;
                cry(Sfx.magic(s(o, "m"), f.shape), 1, a, around() * (f.n > 0 ? 0.92F : 1.04F));
                break;
            }
            case "frenzy":
                beastAt = now + 1;
                f.kind = "power";
                f.shape = "cloud";
                f.color = 0x30000c;
                f.n = 1;
                f.tx = f.x;
                f.tz = f.z;
                cry("beast", 1.3F, a, 0.8F);
                cry("rift", 0.7F, a, 0.8F);
                break;
            case "sober":
                cry("calm", 0.8F, a, 1);
                return;
            case "beast":
                beastAt = now;
                cry("beast", 1.2F, a, 1);
                return;
            case "alert":
                cry("alert", 0.7F, a, around());
                if (!s(o, "s").isEmpty()) cry(Gfx.RND.nextInt(3) > 0 ? "scream" : "panic", 0.7F, a, throat(p).equals("m") ? 0.84F : 1.04F);
                if (p != null && "hunter inquisition swat swat_fire trooper agent police police2 police3 guard".contains(p.model)) cry("radio", 0.45F, a, 1);
                else if (p != null && (p.model.equals("quad") || p.model.equals("hitmark"))) cry("scan", 0.5F, a, 1);
                break;
            case "turn":
                turnAt = now;
                Audio.play("turn", 1, 0, 1);
                return;
            case "card":
                card = s(o, "t");
                cardAt = now;
                Audio.play("turn", 0.9F, 0, 0.75F);
                return;
            case "fight":
                Audio.play("turn", 1, 0, 0.5F);
                return;
            case "turnof":
                if (i(o, "id") == i(me(), "actor")) Audio.play("mine", 0.8F, 0, 1);
                return;
            case "pulse":
                pulseAt = now;
                Audio.play("bond", 0.8F, 0, 0.9F);
                return;
            case "sound":
                if (o.has("x")) { // it has a place
                    double x = o.get("x")
                        .getAsDouble(), z = o.get("z")
                            .getAsDouble();
                    ear = Stage.ear(x, z, "door click coin trap".contains(s(o, "s")) ? 14 : 24, "door click coin".contains(s(o, "s")) ? 9 : 20);
                    a = Stage.pan(x, z);
                } else ear = 1;
                if (s(o, "s").equals("level")) { // the whole town has turned its head
                    cry("rift", 1, 0, 0.7F);
                    cry("breach", 0.9F, 0, 0.62F);
                    cry("m_rot", 0.7F, 0, 0.6F);
                    break;
                }
                cry(s(o, "s").equals("disc") ? "m_word" : s(o, "s"), 0.9F, a, 1);
                return;
            default:
                return;
        }
        FX.add(f);
    }
}
