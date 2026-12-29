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
        int id = -1, n, color = 0xffffff;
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
            case "scene":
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
            case "spoils":
                spoils = o;
                spoilsAt = now;
                break;
            case "loot":
                loot = o.has("name") ? o : null;
                break;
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
                if (b(o, "narrator")) note(q.text);
                else Audio.say(q);
                log((q.who.isEmpty() ? "" : q.who + ": ") + q.text, q.gm ? 0xFFD09070 : 0xFFB0B8C8);
                break;
            }
            case "dlg": {
                dialog = o.has("t") ? o : null;
                if (dialog != null && b(o, "talk")) {
                    Audio.Speech q = new Audio.Speech();
                    q.who = s(o, "who");
                    q.text = s(o, "t");
                    q.actor = i(o, "actor");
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
                log(s(o, "who") + ": " + s(o, "t"), 0xFF90C8E8);
                Fx f = new Fx();
                f.kind = "chat";
                f.start = now;
                f.id = i(o, "actor");
                f.n = i(o, "hero");
                f.text = s(o, "t");
                FX.add(f);
                Audio.play("click", 0.5F, 0, 1.4F);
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

    private static float pan(Puppet p) {
        return p == null ? 0 : Stage.pan(p.x, p.z);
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
        switch (k) {
            case "anim": {
                String an = s(o, "a");
                if (p != null) p.play(an, now);
                if (an.equals("attack") || an.equals("slam") || an.equals("throw") || an.equals("leap")) Audio.play("whoosh", 0.7F, a, an.equals("slam") ? 0.7F : 1);
                if (an.equals("claw")) Audio.play("claw", 0.8F, a, 1);
                if (an.equals("shoot")) Audio.play("shoot", 1, a, 1);
                if (an.equals("die")) Audio.play("die", 0.8F, a, 1);
                return;
            }
            case "hit":
                if (p != null) p.play("hit", now);
                Audio.play("hit", 1, a, 0.9F + Gfx.RND.nextFloat() * 0.25F);
                break;
            case "heal":
                Audio.play("heal", 0.8F, a, 1);
                break;
            case "miss":
                Audio.play("miss", 0.5F, a, 1.3F);
                break;
            case "shot": {
                Puppet q = PUPPETS.get(i(o, "to"));
                if (q == null) return;
                f.tx = q.tx;
                f.tz = q.tz;
                break;
            }
            case "fire":
                f.x = o.get("x")
                    .getAsDouble();
                f.z = o.get("z")
                    .getAsDouble();
                Audio.play("fire", 1.2F, 0, 0.7F);
                Audio.play("bang", 0.6F, 0, 0.8F);
                break;
            case "disc": {
                f.n = i(o, "clan");
                f.color = new int[] { 0xff5030, 0xb060ff, 0xe0c030, 0x5080ff }[Math.max(0, f.n)];
                Audio.play("disc", 1, a, 1);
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
                boolean loud = f.shape.equals("quake") || f.shape.equals("flash");
                Audio.play(f.shape.equals("quake") ? "thunder" : f.shape.equals("flash") ? "fire" : f.shape.equals("swarm") ? "claw" : f.shape.equals("drops") ? "heal" : "disc", 0.9F, a, f.shape.equals("drops") ? 0.6F : f.shape.equals("cloud") ? 0.6F : f.shape.equals("chains") ? 1.5F : loud ? 1.1F : 1.2F);
                if (f.n > 0) Audio.play("beast", 0.35F, a, 0.7F);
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
                Audio.play("beast", 1.4F, a, 0.62F);
                Audio.play("thunder", 0.6F, a, 0.5F);
                break;
            case "sober":
                Audio.play("heal", 0.7F, a, 0.6F);
                return;
            case "beast":
                beastAt = now;
                Audio.play("beast", 1.2F, a, 1);
                return;
            case "alert":
                Audio.play("bang", 0.4F, a, 2);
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
                if (i(o, "id") == i(me(), "actor")) Audio.play("clue", 0.8F, 0, 0.7F);
                return;
            case "pulse":
                pulseAt = now;
                Audio.play("thunder", 0.7F, 0, 0.6F);
                return;
            case "sound":
                Audio.play(s(o, "s"), 0.9F, 0, 1);
                return;
            default:
                return;
        }
        FX.add(f);
    }
}
