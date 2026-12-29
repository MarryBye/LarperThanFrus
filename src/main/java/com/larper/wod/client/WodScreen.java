package com.larper.wod.client;

import static com.larper.wod.client.Gfx.*;
import static com.larper.wod.client.WodClient.*;
import static org.lwjgl.opengl.GL11.*;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import net.minecraft.client.gui.GuiScreen;

import org.lwjgl.input.Keyboard;
import org.lwjgl.input.Mouse;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.larper.wod.game.Fight;
import com.larper.wod.game.Hero;
import com.larper.wod.game.Scene;
import com.larper.wod.game.Story;

/** All input and everything flat: sheets, votes, dialogues, the bar of skills. Works in real pixels. */
public class WodScreen extends GuiScreen {

    private static final class Btn {

        float x, y, w, h;
        Runnable act, alt;
        String tip;
    }

    private static final int RED = 0xFFC83232, GOLD = 0xFFE0C080, TEXT = 0xFFE4DCD4, DIM = 0xFF9A9088;
    int mx, my, W = 1, H = 1;
    float lookX;
    /** What is under the cursor: id of a thing, "#5" for an actor, "place:club" for a needle on the map. */
    String hover = "";
    double[] ground;
    private List<Btn> buttons = new ArrayList<>(), drawn = buttons;
    private String tip = "";
    private float tipY;
    private int clan;
    private StringBuilder name;
    /** Windows of the belongings and of the progress; the survey at the beginning: number of the question, -1 when closed. */
    boolean bagOpen, mapOpen;
    private int survey = -1;
    private int[] answers = {};
    private String node = "";
    private int tipColor = GOLD;
    private boolean typing, asking, menu, orbit, logOpen, home;
    private final StringBuilder chat = new StringBuilder();
    private String tab = "lore", aim = "", give = "";
    /** Context menu: where, about what. */
    String about;
    private float aboutX, aboutY;
    private List<float[]> route = Collections.emptyList();
    private float routeAt;

    boolean modal() {
        return dialog != null || asking || menu || bagOpen || mapOpen || loot != null || phase().equals("create") || ending != null;
    }

    @Override
    public void initGui() {
        Keyboard.enableRepeatEvents(true);
    }

    @Override
    public void onGuiClosed() {
        Keyboard.enableRepeatEvents(false);
    }

    @Override
    public boolean doesGuiPauseGame() {
        return false;
    }

    /** Someone else may still draw us the usual way; the picture is made in paint(). */
    @Override
    public void drawScreen(int x, int y, float f) {}

    List<float[]> route() {
        if (now - routeAt > 0.12F && ground != null && mine() != null && Stage.shown != null) {
            routeAt = now;
            route = Stage.shown.path(mine().x, mine().z, ground[0], ground[1]);
        }
        return route;
    }

    List<String> places() {
        List<String> l = new ArrayList<>();
        if (state != null && state.has("vote") && s(state.getAsJsonObject("vote"), "kind").equals("loc")) for (JsonElement e : state.getAsJsonObject("vote")
            .getAsJsonArray("o")) l.add(s(e.getAsJsonObject(), "id"));
        return l;
    }

    // ---------------------------------------------------------------- input

    @Override
    public void handleMouseInput() {
        mx = Mouse.getEventX();
        my = mc.displayHeight - Mouse.getEventY() - 1;
        int b = Mouse.getEventButton(), wheel = Mouse.getEventDWheel();
        if (!inspect.isEmpty()) near = Math.max(0.7F, Math.min(2.6F, near + Math.signum(wheel) * 0.15F));
        else if (wheel != 0) Stage.wantDist = Math.max(7, Math.min(24, Stage.wantDist - Math.signum(wheel) * 1.6F));
        if (b == 2) orbit = Mouse.getEventButtonState();
        if (orbit && b == -1) {
            Stage.tilt = Math.max(-30, Math.min(30, Stage.tilt - Mouse.getEventDY() * 0.25F));
            Stage.wantYaw -= Mouse.getEventDX() * 0.4F;
            lookX += Mouse.getEventDX() * 0.2F;
        }
        if (b == -1 && Mouse.isButtonDown(0) && (drag != null || !inspect.isEmpty())) pull(Mouse.getEventDX(), Mouse.getEventDY());
        if (b >= 0 && Mouse.getEventButtonState()) click(b);
        else if (b == 0) release();
    }

    void click(int b) {
        if (b < 2) for (int i = drawn.size() - 1; i >= 0; i--) {
            Btn q = drawn.get(i);
            if (mx >= q.x && my >= q.y && mx < q.x + q.w && my < q.y + q.h) {
                Runnable act = b == 0 ? q.act : q.alt;
                if (act != null) {
                    Audio.play("click", 0.6F, 0, 1);
                    act.run();
                }
                if (b == 1 && q.alt == null && !modal()) break;
                return;
            }
        }
        if (about != null) {
            about = null;
            if (b == 0) return;
        }
        if (Stage.flying() || state == null || modal()) return;
        if (Stage.table()) {
            if (b == 0 && hover.startsWith("place:")) votePlace(hover.substring(6));
            return;
        }
        if (!aim.isEmpty()) {
            if (b == 0 && hover.startsWith("#") && (mine() == null || !hover.equals("#" + mine().id) || helps(aim) && Story.obj("moves", aim.substring(5))
                .has("self"))) aimed(Integer.parseInt(hover.substring(1)));
            else if (b == 0 && aim.equals("skill1") && !inFight()) send("a", "skill", "i", 1); // on oneself
            aim = "";
            return;
        }
        if (b == 1) {
            if (!hover.isEmpty()) {
                about = hover;
                aboutX = mx;
                aboutY = my;
            }
            return;
        }
        if (b != 0) return;
        if (hover.startsWith("#")) {
            Puppet p = PUPPETS.get(Integer.parseInt(hover.substring(1)));
            if (p == null || p == mine()) return;
            if (p.hero >= 0 && p.down()) {
                if (inFight()) send("a", "raise", "to", p.id);
                else send("a", "do", "id", hover, "act", "raise");
            } else if (p.beast()) send("a", "attack", "to", p.id);
            else if (p.down()) send("a", "do", "id", hover, "act", "search");
            else if (p.side == 1) send("a", "do", "id", hover, "act", "attack");
            else if (p.side == 2) send("a", "do", "id", hover, "act", p.model.equals("deer") ? "feed" : "talk");
            Stage.follow = true;
        } else if (!hover.isEmpty()) {
            Scene.Thing t = Stage.shown.thing(hover);
            send("a", "do", "id", hover, "act", t.kind.equals("door") ? "open" : t.kind.equals("exit") ? "leave" : t.kind.equals("trap") ? "use" : "use");
            Stage.follow = true;
        } else if (ground != null && (!inFight() || myTurn())) {
            send("a", "move", "x", ground[0], "z", ground[1]);
            Stage.follow = true;
            Fx f = new Fx();
            f.kind = "mark";
            f.start = now;
            f.x = ground[0];
            f.z = ground[1];
            f.color = 0xe0c070;
            FX.add(f);
        }
    }

    /** Whether what is being aimed is for a friend. */
    private static boolean helps(String aim) {
        return aim.startsWith("cast:") && Story.obj("moves", aim.substring(5))
            .has("ally");
    }

    /** Own powers of a chief, for the tooltips. */
    private static String magic(Puppet p) {
        StringBuilder t = new StringBuilder();
        if (!p.magic.isEmpty()) for (String m : p.magic.split(" ")) {
            JsonObject v = Story.obj("magic", m);
            t.append("|")
                .append(s(v, "n"))
                .append(" (")
                .append(s(v, "art"))
                .append("): ")
                .append(s(v, "d"));
        }
        return t.toString();
    }

    /** Good and bad sides of a clan and what its blood can learn. */
    private static String traits(int clan) {
        StringBuilder t = new StringBuilder("Черты клана: " + Hero.CLAN_NAMES[clan]);
        for (JsonElement e : Story.list("traits")
            .get(clan)
            .getAsJsonObject()
            .getAsJsonArray("t")) t.append("|")
                .append(e.getAsString()
                    .startsWith("+") ? "Плюс: " : "Минус: ")
                .append(e.getAsString()
                    .substring(1))
                .append(".");
        t.append("|Кровь может вспомнить: ");
        int n = 0;
        for (JsonElement e : Story.list("arts")
            .get(clan)
            .getAsJsonArray()) {
            JsonObject v = Story.obj("moves", e.getAsString());
            t.append(n++ > 0 ? ", " : "")
                .append(s(v, "n"))
                .append(" (")
                .append(i(v, "lv"))
                .append(")");
        }
        return t + ". В скобках ступень крови.";
    }

    private void aimed(int id) {
        if (aim.startsWith("cast:")) {
            send("a", "cast", "id", aim.substring(5), "to", id);
            return;
        }
        switch (aim) {
            case "bite":
                send("a", "bite", "to", id);
                break;
            case "skill0":
                send("a", "skill", "i", 0, "to", id);
                break;
            case "skill1":
                send("a", "skill", "i", 1, "to", id);
                break;
            case "molotov":
                send("a", "item", "item", "molotov", "to", id);
                break;
            case "mercy":
                send("a", "mercy", "to", id);
                break;
            case "raise":
                send("a", "raise", "to", id);
                break;
            default:
                send("a", "attack", "to", id);
        }
    }

    private void votePlace(String id) {
        JsonArray o = state.getAsJsonObject("vote")
            .getAsJsonArray("o");
        for (int i = 0; i < o.size(); i++) if (s(o.get(i)
            .getAsJsonObject(), "id").equals(id)) send("a", "vote", "n", i);
    }

    @Override
    protected void keyTyped(char c, int key) {
        StringBuilder to = typing ? chat : phase().equals("create") && !menu && !asking && !mapOpen && survey < 0 ? name : null;
        if (key == Keyboard.KEY_ESCAPE) {
            if (typing) typing = false;
            else if (about != null) about = null;
            else if (!aim.isEmpty()) aim = "";
            else if (mapOpen) mapOpen = false;
            else if (survey >= 0) survey = -1;
            else if (loot != null) shut();
            else if (!inspect.isEmpty()) inspect = "";
            else if (bagOpen) bagOpen = false;
            else if (asking) asking = false;
            else if (dialog != null && !menu) send("a", "close");
            else {
                menu = !menu;
                home = false;
            }
            return;
        }
        if (to != null) {
            if (key == Keyboard.KEY_BACK) {
                if (to.length() > 0) to.setLength(to.length() - 1);
            } else if (key == Keyboard.KEY_RETURN || key == Keyboard.KEY_NUMPADENTER) {
                if (typing) {
                    if (chat.length() > 0) send("a", "chat", "t", chat.toString());
                    chat.setLength(0);
                    typing = false;
                } else ready();
            } else if (c >= ' ' && to.length() < (typing ? 110 : 16)) to.append(c);
            return;
        }
        if (menu || state == null) return;
        if (survey >= 0) {
            if (c >= '1' && c <= '3') answer(c - '1');
            return;
        }
        if (key == Keyboard.KEY_P) mapOpen = !mapOpen;
        if (mapOpen) return;
        if (key == Keyboard.KEY_RETURN || key == Keyboard.KEY_T) {
            typing = true;
            return;
        }
        if (key == Keyboard.KEY_L) logOpen = !logOpen;
        if (dialog != null) {
            if (c >= '1' && c <= '9' && c - '1' < dialog.getAsJsonArray("o")
                .size()) send("a", "choose", "n", c - '1');
            return;
        }
        if (key == Keyboard.KEY_X) Audio.skip();
        if (loot != null) {
            if (key == Keyboard.KEY_SPACE) send("a", "take", "n", "all");
            return;
        }
        if (key == Keyboard.KEY_I && ending == null) {
            if (inspect.isEmpty()) bagOpen = !bagOpen;
            inspect = "";
        }
        if (bagOpen) return;
        if (Stage.table()) {
            if (key == Keyboard.KEY_Q) asking = !asking;
            return;
        }
        if (c >= '0' && c <= '9') {
            List<Slot> l = powers();
            int n = c == '0' ? 9 : c - '1';
            if (n < l.size() && l.get(n).act != null) l.get(n).act.run();
            return;
        }
        for (Slot q : basics()) if (q.code == key && q.act != null) {
            q.act.run();
            return;
        }
        if (key == Keyboard.KEY_C) send("a", "sneak");
        if (key == Keyboard.KEY_F) Stage.follow = true;
    }

    private static String skill(int clan, int i) {
        JsonObject v = Story.list("powers")
            .get(clan)
            .getAsJsonArray()
            .get(i)
            .getAsJsonObject();
        return s(v, "n") + "|" + s(v, "d");
    }

    private void skill(int i) {
        int c = i(me(), "clan");
        boolean aims = i == 0 ? c == 3 : c < 2;
        if (aims) aim = "skill" + i;
        else send("a", "skill", "i", i);
    }

    private static JsonArray questions(int clan) {
        return Story.ROOT.getAsJsonObject("survey")
            .getAsJsonArray(Hero.CLANS[clan]);
    }

    /** Three questions of the clan come before the seat at the table. */
    private void ready() {
        if (b(me(), "ready")) return;
        survey = 0;
        answers = new int[questions(clan).size()];
    }

    private void answer(int n) {
        if (survey < 0 || n >= questions(clan).get(survey)
            .getAsJsonObject()
            .getAsJsonArray("o")
            .size()) return;
        answers[survey++] = n;
        if (survey < answers.length) return;
        survey = -1;
        JsonObject o = json("a", "create", "name", name.toString(), "clan", clan, "ready", true);
        JsonArray q = new JsonArray();
        for (int i : answers) q.add(new com.google.gson.JsonPrimitive(i));
        o.add("q", q);
        com.larper.wod.Wod.net.sendToServer(new com.larper.wod.Msg("act", o));
    }

    private void survey() {
        JsonObject q = questions(clan).get(survey)
            .getAsJsonObject();
        JsonArray o = q.getAsJsonArray("o");
        area(0, 0, W, H, null, () -> {});
        rect(0, 0, W, H, 0xA0000000);
        float w = Math.max(Math.min(W - 40, 480), W * 0.44F), u = normal.line, x = W / 2F - w / 2, h = 60 + small.line + big.line;
        List<String> t = big.wrap(s(q, "q"), w - 40);
        h += t.size() * big.line + o.size() * (u * 1.9F + 8);
        float y = H / 2F - h / 2;
        panel(x, y, w, h);
        small.mid(Hero.CLAN_NAMES[clan] + ": вопрос " + (survey + 1) + " из " + answers.length, W / 2F, y + 12, DIM);
        float yy = y + 20 + small.line;
        for (String l : t) {
            big.mid(l, W / 2F, yy, GOLD);
            yy += big.line;
        }
        yy += 12;
        for (int i = 0; i < o.size(); i++) {
            int n = i;
            button(i + 1 + ". " + s(o.get(i)
                .getAsJsonObject(), "t"), x + 20, yy, w - 40, u * 1.9F, false, null, () -> answer(n));
            yy += u * 1.9F + 8;
        }
        small.mid("Ответы решат, как вы дерётесь и с чем придёте.", W / 2F, yy + 2, DIM);
    }

    private void shut() {
        send("a", "shut");
        loot = null;
    }

    private void steer() {
        if (typing || modal() || Stage.table() || Stage.flying()) return;
        float x = 0, z = 0;
        if (Keyboard.isKeyDown(Keyboard.KEY_A) || mx <= 2) x--;
        if (Keyboard.isKeyDown(Keyboard.KEY_D) || mx >= W - 3) x++;
        if (Keyboard.isKeyDown(Keyboard.KEY_W) || my <= 2) z--;
        if (Keyboard.isKeyDown(Keyboard.KEY_S) || my >= H - 3) z++;
        if (x == 0 && z == 0 || !org.lwjgl.opengl.Display.isActive()) return;
        double a = Math.toRadians(Stage.yaw), v = dt * 13;
        Stage.follow = false;
        Stage.fx += (Math.cos(a) * x + Math.sin(a) * z) * v;
        Stage.fz += (-Math.sin(a) * x + Math.cos(a) * z) * v;
    }

    /** Finds what the cursor points at; the interface is above the world. */
    private void look() {
        hover = "";
        ground = null;
        if (Stage.shown == null || Stage.flying() || modal() || about != null || film()) return;
        for (Btn b : drawn) if (mx >= b.x && my >= b.y && mx < b.x + b.w && my < b.y + b.h) return;
        float best = H * 0.05F;
        if (Stage.table()) {
            for (String p : places()) {
                float[] s = Models.spot(p), q = Stage.project(12 + s[0], 1.1, 11.9 + s[1]);
                if (q == null) continue;
                float d = (float) Math.hypot(q[0] - mx, q[1] - my);
                if (d < best) {
                    best = d;
                    hover = "place:" + p;
                }
            }
            return;
        }
        ground = Stage.pick(mx, my);
        float near = 1e9F;
        for (Puppet p : PUPPETS.values()) {
            if (p == mine() && aim.isEmpty() || !p.seen) continue;
            float[] a = Stage.project(p.x, p.y, p.z), b = Stage.project(p.x, p.y + (p.down() ? 0.5 : Models.eyeHeight(p)), p.z);
            if (a == null || b == null) continue;
            float wide = Math.max(8, (a[1] - b[1]) * (p.down() ? 1.2F : 0.26F));
            if (Math.abs(mx - a[0]) < wide && my < a[1] + 6 && my > b[1] - 4 && a[2] < near) {
                near = a[2];
                hover = "#" + p.id;
            }
        }
        if (!hover.isEmpty() || !aim.isEmpty()) return;
        for (Scene.Thing t : Stage.shown.things) {
            if (t.kind.equals("npc") || !VISIBLE.contains(t.id) || !Stage.KNOWN.contains(t.id) || t.kind.equals("door") && OPEN.contains(t.id)) continue;
            float[] q = Stage.project(t.x, Stage.shown.smooth(t.x, t.z) + (t.kind.equals("door") ? 1.1 : t.kind.equals("trap") ? 0.1 : 0.6), t.z);
            if (q == null) continue;
            float d = (float) Math.hypot(q[0] - mx, (q[1] - my) * 0.8F);
            if (d < best) {
                best = d;
                hover = t.id;
            }
        }
    }

    // ---------------------------------------------------------------- drawing

    private boolean over(float x, float y, float w, float h) {
        return mx >= x && my >= y && mx < x + w && my < y + h;
    }

    private void area(float x, float y, float w, float h, String tip, Runnable act) {
        Btn b = new Btn();
        b.x = x;
        b.y = y;
        b.w = w;
        b.h = h;
        b.act = act;
        b.tip = tip;
        buttons.add(b);
        if (tip != null && over(x, y, w, h)) {
            this.tip = tip;
            tipColor = GOLD;
            tipY = y;
        }
    }

    /** The biggest font in which the text fits, small if none does. */
    private static Type font(String t, float w, Type... l) {
        for (Type q : l) if (q.width(t) <= w) return q;
        return small;
    }

    /** Cut with dots when even the small font is too wide. */
    private static String cut(Type t, String s, float w) {
        if (t.width(s) <= w) return s;
        while (s.length() > 1 && t.width(s + "…") > w) s = s.substring(0, s.length() - 1);
        return s.trim() + "…";
    }

    /** One line that never leaves its place. */
    private static void fit(String s, float x, float y, float w, int color) {
        Type t = font(s, w, normal);
        t.draw(cut(t, s, w), x, y + (normal.line - t.line) / 2F, color);
    }

    private static void fitMid(String s, float cx, float y, float w, int color, Type... l) {
        Type t = font(s, w, l);
        t.mid(cut(t, s, w), cx, y + (l[0].line - t.line) / 2F, color);
    }

    private void button(String t, float x, float y, float w, float h, boolean on, String tip, Runnable act) {
        boolean hot = act != null && over(x, y, w, h);
        grad(x, y, w, h, hot ? 0xF0601A1E : on ? 0xF0501418 : 0xE01C1216, hot ? 0xF0340A0E : on ? 0xF02A080C : 0xE00E080B);
        Gfx.frame(x, y, w, h, hot || on ? 0xFFC87850 : 0xFF54383A);
        fitMid(t, x + w / 2, y + (h - normal.line) / 2, w - 8, act == null ? 0xFF6A6260 : hot ? 0xFFFFF0D8 : TEXT, normal);
        area(x, y, w, h, tip, act);
    }

    private void bar(float x, float y, float w, float h, float k, int color) {
        rect(x, y, w, h, 0xFF120A0C);
        rect(x + 1, y + 1, (w - 2) * Math.max(0, Math.min(1, k)), h - 2, color);
        Gfx.frame(x, y, w, h, 0xFF3A2628);
    }

    /** Face of a model in a frame. */
    private void portrait(String model, float x, float y, float s, int edge, boolean dead) {
        grad(x, y, s, s, 0xFF2A1A20, 0xFF0C080C);
        tex(Models.face(model));
        color(dead ? 0x505058 : Models.skin(model));
        glBegin(GL_QUADS);
        float a = x + s * 0.18F, w = s * 0.64F, t = y + s * 0.16F, h = s * 0.8F;
        glTexCoord2f(0, 0);
        glVertex2f(a, t);
        glTexCoord2f(0, 1);
        glVertex2f(a + w * 0.12F, t + h);
        glTexCoord2f(1, 1);
        glVertex2f(a + w * 0.88F, t + h);
        glTexCoord2f(1, 0);
        glVertex2f(a + w, t);
        glEnd();
        int hair = 0xFF000000 | Models.hair(model);
        if (hair != 0xFF000000) rect(a - s * 0.02F, y + s * 0.08F, w + s * 0.04F, s * 0.16F, hair);
        if (model.equals("malkavian")) for (int i = 0; i < 2; i++) rect(a + w * (0.14F + 0.42F * i), t + h * 0.38F, w * 0.28F, h * 0.17F, 0xFFFF2020);
        Gfx.frame(x, y, s, s, edge);
        Gfx.frame(x + 1, y + 1, s - 2, s - 2, edge);
    }

    /** Hunger as five drops. */
    private void hunger(float x, float y, float s, int n) {
        for (int i = 0; i < 5; i++) {
            rect(x + i * (s + 3), y, s, s, i < n ? 0xFFB01018 : 0xFF241418);
            Gfx.frame(x + i * (s + 3), y, s, s, 0xFF5A2A2C);
        }
    }

    void paint() {
        W = MC.displayWidth;
        H = MC.displayHeight;
        fonts(H);
        if (name == null) name = new StringBuilder(MC.getSession()
            .getUsername());
        steer();
        look();
        buttons = new ArrayList<>();
        tip = "";
        if (!bagOpen || loot != null) tipGear = null;
        glShadeModel(GL_SMOOTH);
        glEnable(GL_BLEND);
        glBlendFunc(GL_SRC_ALPHA, GL_ONE_MINUS_SRC_ALPHA);
        glEnable(GL_TEXTURE_2D);
        // vignette, red when the Beast is awake
        float red = Math.max(raging() ? 0.62F + 0.3F * (float) Math.pow(Math.abs(Math.sin(now * 2.6)), 3) : 0, Math.min(1, 1 - (now - beastAt) / 1.6F));
        int edge = red > 0 ? (int) (red * 170) << 24 | 0x900008 : 0x90000000;
        grad(0, 0, W, H * 0.16F, edge, edge & 0xFFFFFF);
        grad(0, H * 0.8F, W, H * 0.2F, edge & 0xFFFFFF, edge);
        if (film()) {
            reel();
            if (typing) log();
        } else if (state != null) {
            if (phase().equals("create")) {
                create();
                if (survey >= 0) survey();
            }
            else if (ending != null && !Stage.flying()) ending();
            else {
                top();
                party();
                if (!Stage.flying()) {
                    if (Stage.table()) atTable();
                    else inScene();
                }
                sheet();
            }
            subtitles();
            dice();
            if (dialog != null) dialogue();
            if (asking) ask();
            log();
            banners();
            if (bagOpen && dialog == null && ending == null) bag();
            else {
                bagOpen = false;
                inspect = "";
                drag = null;
            }
            if (bagOpen && !inspect.isEmpty()) inspector();
            if (loot != null && dialog == null) loot();
            if (about != null) context();
            if (mapOpen) progress();
        } else normal.mid("Свечи зажигаются...", W / 2F, H / 2F, GOLD);
        if (menu) menu();
        if (gallery > 0) gallery();
        tooltip();
        drawn = buttons;
        glColor4f(1, 1, 1, 1);
    }

    /** "Title|what it does|what it costs" next to the cursor. */
    private void tooltip() {
        if (tipGear != null && tip.isEmpty() && !menu && !mapOpen && dialog == null) card(tipGear);
        if (tip.isEmpty()) return;
        String[] t = tip.split("\\|");
        float max = Math.min(Math.max(W * 0.3F, 220), W - 40), w = 0, h = 0;
        List<List<String>> l = new ArrayList<>();
        for (int i = 0; i < t.length; i++) {
            Type f = i < 2 ? normal : small;
            l.add(f.wrap(t[i], max));
            for (String q : l.get(i)) w = Math.max(w, f.width(q));
            h += l.get(i)
                .size() * f.line + (i > 0 ? 3 : 0);
        }
        float x = Math.max(12, Math.min(mx + 16, W - w - 16)), y = Math.max(10, Math.min(tipY > H * 0.5F ? tipY - h - 14 : my - h - 20, H - h - 12));
        panel(x - 8, y - 6, w + 16, h + 12);
        for (int i = 0; i < t.length; i++) {
            Type f = i < 2 ? normal : small;
            for (String q : l.get(i)) {
                f.draw(q, x, y, i == 0 && t.length > 1 ? tipColor : i >= 2 ? DIM : TEXT);
                y += f.line;
            }
            y += 3;
        }
    }

    private void top() {
        float u = normal.line;
        String place = Stage.table() ? "Зал Элизиума" : Story.str(Story.obj("places", Stage.shown.name), "name");
        big.draw("Ход " + i(state, "turn") + " из " + i(state, "turns"), 18, 12, GOLD);
        fit(place, 18, 12 + big.line, W * 0.24F, TEXT);
        int m = i(state, "masq");
        float y = 14 + big.line + u;
        small.draw("Маскарад", 18, y, DIM);
        float x = 24 + small.width("Маскарад");
        for (int i = 0; i < i(state, "top"); i++) {
            rect(x + i * 11, y + 3, 8, small.line - 7, i < m ? RED : 0xFF201418);
            Gfx.frame(x + i * 11, y + 3, 8, small.line - 7, 0xFF5A3A3C);
        }
        area(18, y, x + 100, small.line, "Маскарад " + m + " из " + i(state, "top") + "|Отметки дают за шум и свидетелей: сбежавший прохожий всё расскажет. С трёх отметок за вами приходит Инквизиция, с пяти архонт, с семи Технократия. На десятой вы проиграли.", null);
        if (i(state, "kills") + i(state, "spared") > 0) { // the trail of the party
            float is = small.line + 2, y2 = y + small.line + 2;
            String p = s(state, "path"), word = p.equals("blood") ? "Кровавый след" : p.equals("mercy") ? "Чистые руки" : p.equals("none") ? "Следа нет" : "Ни то ни сё";
            Icons.draw("skull", 18, y2, is, 1);
            String k = String.valueOf(i(state, "kills")), m2 = String.valueOf(i(state, "spared"));
            small.draw(k, 21 + is, y2, TEXT);
            float x2 = 32 + is + small.width(k);
            Icons.draw("mercy", x2, y2, is, 1);
            small.draw(m2, x2 + is + 3, y2, TEXT);
            area(18, y2, x2 + is + 20, is, word + "|Убито: " + k + ", пощажено: " + m2 + ". След меняет события, места, разговоры и концовки.", null);
        }
        if (state.has("womb") && !Stage.flying()) {
            JsonObject v = state.getAsJsonObject("womb");
            int left = i(v, "left"), n = i(v, "n");
            boolean hot = left < 45 && now % 1 < 0.5;
            String t = "Сокращение " + n + " из 2:  " + left / 60 + ":" + (left % 60 < 10 ? "0" : "") + left % 60;
            float w = big.width(t) + 30, yy = H * 0.19F;
            grad(W / 2F - w / 2, yy, w, big.line + 8, 0xD0300408, 0xD0100204);
            big.mid(t, W / 2F, yy + 4, hot ? 0xFFFF8060 : n == 2 ? RED : GOLD);
            area(W / 2F - w / 2, yy, w, big.line + 8, "Утроба|Два сокращения на побег. Каждое съедает ход ночи. Не успеете: плохая концовка.", null);
        }
        String g = s(state, "goal");
        if (!g.isEmpty() && !Stage.table()) {
            float w = W * 0.27F, x0 = W - w - 18;
            float yy = normal.text(g, x0, 12, w, TEXT);
            if (state.has("secret")) small.text("Тайная цель: " + s(state, "secret"), x0, yy + 4, w, 0xFFD06060);
        } else if (state.has("secret") && !state.has("vote")) small.text("Тайная цель: " + s(state, "secret"), W * 0.73F - 18, 12, W * 0.27F, 0xFFD06060);
    }

    private void party() {
        JsonArray l = state.getAsJsonArray("heroes");
        float y = 36 + big.line + normal.line + small.line * 2, end = H - (!Stage.table() && inFight() ? slot() * 2 + 60 : sheetHeight() + 24);
        float row = Math.min(H * 0.075F + 10, (end - y) / Math.max(1, l.size())), s = Math.max(12, row - 6);
        boolean tight = s < small.line + 24;
        for (JsonElement e : l) {
            JsonObject h = e.getAsJsonObject();
            boolean me = i(h, "i") == i(state, "me"), dead = !Stage.table() && i(h, "hp") <= 0;
            int c = Math.max(0, i(h, "clan"));
            portrait(Hero.CLANS[c], 18, y, s, me ? GOLD : dead ? 0xFF602020 : 0xFF6A5A5C, dead);
            float x = 26 + s, w = Math.max(60, W * 0.085F), room = W * 0.15F;
            String n = cut(small, s(h, "name"), room);
            small.draw(n, x, tight ? y - 2 : y, dead ? RED : me ? GOLD : TEXT);
            float by = tight ? Math.min(y + small.line - 2, y + s - 5) : y + small.line, ix = x + small.width(n) + 4;
            boolean tiny = s < small.line + 5; // no room under the name: a thin line on the portrait
            bar(tiny ? 18 : x, tiny ? y + s - 4 : by, tiny ? s : w, tiny ? 4 : tight ? 5 : 7, i(h, "hp") / (float) Math.max(1, i(h, "max")), 0xFFA82028);
            if (!tight) hunger(x, y + small.line + 11, 7, i(h, "hunger"));
            if (b(h, "flash")) Icons.draw("flash", ix, y, small.line, 1);
            if (b(h, "leaving")) Icons.draw("leave", ix + (b(h, "flash") ? small.line : 0), y, small.line, 1);
            int actor = i(h, "actor");
            area(18, y, s + 8 + w, s, s(h, "name") + "|" + Hero.CLAN_NAMES[c] + ", играет " + s(h, "user") + ". Здоровье " + i(h, "hp") + "/" + i(h, "max") + ", Голод " + i(h, "hunger") + ", ступень крови " + i(h, "level") + (b(h, "flash") ? ". Несёт флешку" : "") + (b(h, "leaving") ? ". Готов уходить" : ""), () -> {
                if (!aim.isEmpty()) {
                    aimed(actor);
                    aim = "";
                } else if (!give.isEmpty() && !me) {
                    send("a", "give", "item", give, "to", i(h, "i"));
                    give = "";
                } else if (PUPPETS.get(actor) != null) {
                    Stage.follow = me;
                    Stage.fx = PUPPETS.get(actor).x;
                    Stage.fz = PUPPETS.get(actor).z;
                }
            });
            if ((!give.isEmpty() || helps(aim)) && !me) Gfx.frame(16, y - 2, s + 4, s + 4, 0xFF60FF90);
            y += row;
        }
    }

    private float sheetHeight() {
        return normal.line * 3.5F + small.line * 2 + 30;
    }

    /** Own sheet with the belongings, bottom left. */
    private void sheet() {
        if (dialog != null) return;
        JsonObject h = me();
        if (h == null || b(state, "staged") || !Stage.table() && inFight()) return;
        int c = Math.max(0, i(h, "clan"));
        float w = Math.max(190, Math.min(W * 0.23F, 360)), bh = normal.line * 1.5F, hh = sheetHeight() - bh - 6, x = 18, y = H - hh - 16, cw = small.width(Hero.CLAN_NAMES[c]), u = normal.line;
        button("Вещи (I)", x, y - bh - 6, w / 2 - 3, bh, bagOpen, "Инвентарь|Оружие, одежда, находки. Надетое даёт умения и видно на персонаже.", () -> bagOpen = !bagOpen);
        button("История (P)", x + w / 2 + 3, y - bh - 6, w / 2 - 3, bh, mapOpen, "Ход истории|Все развилки и концовки: что уже видели и что ещё скрыто.", () -> mapOpen = true);
        panel(x, y, w, hh);
        fit(s(h, "name"), x + 10, y + 6, w - 30 - cw, GOLD);
        small.draw(Hero.CLAN_NAMES[c], x + w - 10 - cw, y + 8, DIM);
        String[] what = { "удары вблизи, выбивание дверей, запас здоровья", "выстрелы, ловушки, первый ход в бою, шаги", "разговоры, пощада, приказы", "замки, тайники, загадки, видения" };
        for (int i = 0; i < 4; i++) {
            float ix = x + 10 + i * (w - 20) / 4;
            String n = state.getAsJsonArray("st")
                .get(i)
                .getAsString();
            Icons.draw(Icons.STAT[i], ix, y + 8 + u, u + 4, 1);
            normal.draw(n, ix + u + 8, y + 10 + u, TEXT);
            area(ix, y + 8 + u, (w - 20) / 4, u + 4, Hero.STAT_NAMES[i] + " " + n + "|" + "Кубики проверок: " + what[i] + ".", null);
        }
        float yy = y + 18 + u * 2;
        Icons.draw("blood", x + 9, yy - 1, small.line + 2, 1);
        hunger(x + 14 + small.line, yy + 1, small.line - 4, i(h, "hunger"));
        area(x + 10, yy, 20 + small.line * 6, small.line, "Голод " + i(h, "hunger") + " из 5|При 5 Воля каждый ход держит Зверя, и однажды не удержит. Раны, Дисциплины и жадные вещи растят Голод. Охота, укусы, пакеты крови и тёплые тела снижают.", null);
        float bx = x + 34 + small.line * 6;
        if (bx + 40 < x + w) {
            String lv = String.valueOf(i(h, "level"));
            Icons.draw("xp", bx, yy - 1, small.line + 2, 1);
            small.draw(lv, bx + small.line + 4, yy, GOLD);
            float b0 = bx + small.line + 9 + small.width(lv);
            bar(b0, yy + 2, x + w - 10 - b0, small.line - 5, i(state, "xp") / (float) Math.max(1, i(state, "need")), 0xFFB08030);
            area(bx, yy, x + w - bx, small.line, "Ступень крови " + lv + "|Опыт " + i(state, "xp") + " из " + i(state, "need") + ". Его дают победы." + (i(state, "points") > 0 ? " Дар ждёт!" : ""), null);
        }
        giving(x, y - bh - 12);
    }

    private void giving(float x, float y) {
        if (give.isEmpty()) return;
        String t = "Кому? Щёлкните портрет.";
        float h = normal.line * 1.6F, w = small.width(t) + 16;
        rect(x, y - h, w, h, 0xE0101810);
        small.draw(t, x + 8, y - h + (h - small.line) / 2, 0xFF80E090);
        button("Отмена", x + w + 6, y - h, Math.max(80, normal.width("Отмена") + 16), h, false, null, () -> give = "");
    }

    // ---------------------------------------------------------------- windows

    private void create() {
        rect(0, 0, W, H, 0x70000000);
        title.mid("До рассвета", W / 2F, H * 0.04F, RED);
        fitMid("Мир Тьмы. Выберите бланк и впишите имя своего вампира.", W / 2F, H * 0.04F + title.line, W - 30, DIM, normal);
        float w = W * 0.21F, h = H * 0.56F, x0 = W / 2F - w * 2 - 18, y = Math.max(H * 0.17F, H * 0.04F + title.line + normal.line + 10);
        h = Math.min(h, H - y - normal.line * 4.2F - 40);
        for (int i = 0; i < 4; i++) {
            int c = i;
            float x = x0 + i * (w + 12);
            panel(x, y, w, h);
            if (clan == i) Gfx.frame(x - 2, y - 2, w + 4, h + 4, GOLD);
            float s = Math.min(w * 0.5F, Math.min(h * 0.3F, h - big.line - small.line * 5 - normal.line * 2.8F - 50));
            if (s < 24) s = 0;
            else portrait(Hero.CLANS[i], x + (w - s) / 2, y + 12, s, clan == i ? GOLD : 0xFF5A4244, false);
            fitMid(Hero.CLAN_NAMES[i], x + w / 2, y + s + 16, w - 12, clan == i ? GOLD : TEXT, big, normal);
            float yy = y + s + 20 + big.line;
            for (int k = 0; k < 4; k++) {
                Icons.draw(Icons.STAT[k], x + 11, yy - 1, small.line + 1, 1);
                if (w > 160) small.draw(cut(small, Hero.STAT_NAMES[k], w - 98 - small.line), x + 16 + small.line, yy, DIM);
                for (int q = 0; q < 5; q++) rect(x + w - 14 - (5 - q) * 13, yy + 3, 9, 9, q < Hero.STATS[i][k] ? RED : 0xFF2A1A1E);
                yy += small.line;
            }
            area(x, y, w, h, null, () -> clan = c);
            yy += 5;
            if (s > 0) {
                area(x + (w - s) / 2, y + 12, s, s, traits(i), () -> clan = c);
                small.draw("?", x + (w + s) / 2 + 5, y + 12, GOLD);
            }
            for (int k = 0; k < 2; k++) { // both skills of the clan
                float is = normal.line * 1.4F;
                String t = skill(i, k);
                Icons.draw(k == 0 ? Icons.DISC[i] : Icons.SKILL[i], x + 11, yy, is, 1);
                fit(t.substring(0, t.indexOf('|')), x + 17 + is, yy + is * 0.15F, w - 28 - is, 0xFFE0C8B0);
                area(x + 8, yy, w - 16, is, t, () -> clan = c);
                yy += is;
                List<String> d = small.wrap(t.substring(t.indexOf('|') + 1), w - 24);
                float rest = y + h - small.line * 1.6F - yy - (k == 0 ? is + small.line * small.wrap(skill(i, 1).substring(skill(i, 1).indexOf('|') + 1), w - 24)
                    .size() : 0);
                if (d.size() * small.line <= rest) for (String q : d) {
                    small.draw(q, x + 12, yy, 0xFFB8A090);
                    yy += small.line;
                }
                yy += 3;
            }
            StringBuilder who = new StringBuilder();
            for (JsonElement e : state.getAsJsonArray("heroes")) if (i(e.getAsJsonObject(), "clan") == i && b(e.getAsJsonObject(), "ready")) who.append(who.length() > 0 ? ", " : "")
                .append(s(e.getAsJsonObject(), "name"));
            fitMid(who.toString(), x + w / 2, y + h - small.line - 6, w - 14, 0xFF80C080, small);
            if (small.width(who.toString()) > w - 14) area(x, y + h - small.line - 8, w, small.line, who.toString(), () -> clan = c);
        }
        float bw = W * 0.26F, by = y + h + 22;
        panel(W / 2F - bw / 2, by, bw, normal.line * 2);
        normal.mid(name + (now % 1 < 0.5 ? "_" : " "), W / 2F, by + normal.line / 2F, 0xFFFFF0D8);
        boolean ok = b(me(), "ready");
        button(ok ? "Ждём остальных..." : "Сесть за стол", W / 2F - bw / 2, by + normal.line * 2 + 10, bw, normal.line * 1.9F, ok, null, this::ready);
        button("История", W / 2F + bw / 2 + 12, by + normal.line * 2 + 10, bw * 0.4F, normal.line * 1.9F, false, "Ход истории|Все развилки и концовки прошлых ночей.", () -> mapOpen = true);
    }

    private void atTable() {
        float u = normal.line;
        for (JsonElement e : state.getAsJsonArray("heroes")) { // names over the others
            JsonObject h = e.getAsJsonObject();
            if (i(h, "i") == i(state, "me")) continue;
            int n = 0;
            for (JsonElement k : state.getAsJsonArray("heroes")) {
                if (k == e) break;
                n++;
            }
            double[] s = Stage.seat(n, Stage.seats());
            float[] q = Stage.project(s[0], 1.72, s[1]);
            if (q != null && q[0] > W * 0.17F && !(state.has("vote") && q[0] + small.width(s(h, "name")) / 2 > W - Math.min(W * 0.29F, 460) - 24 && q[1] < H * 0.33F)) small.mid(s(h, "name"), q[0], q[1] - small.line, TEXT);
            bubble(-1, i(h, "i"), q);
        }
        if (state.has("vote")) {
            JsonObject v = state.getAsJsonObject("vote");
            JsonArray o = v.getAsJsonArray("o");
            float w = Math.min(W * 0.29F, 460), x = W - w - 18, y = 16;
            String t = s(v, "title");
            y = big.text(t, x, y, w, GOLD);
            small.draw("Голосование: " + i(v, "left") + " с", x, y, DIM);
            y += small.line + 6;
            int mine = i(me(), "vote");
            float all = 0;
            for (JsonElement e : o) all += normal.wrap(s(e.getAsJsonObject(), "t"), w - 60)
                .size() * u + (s(e.getAsJsonObject(), "d").isEmpty() ? 0 : small.wrap(s(e.getAsJsonObject(), "d"), w - 60)
                    .size() * small.line) + 20;
            boolean brief = y + all > H - 60; // descriptions move into the tooltips
            for (int i = 0; i < o.size(); i++) {
                JsonObject q = o.get(i)
                    .getAsJsonObject();
                int n = i;
                List<String> a = normal.wrap(s(q, "t"), w - 60), d = brief || s(q, "d").isEmpty() ? Collections.emptyList() : small.wrap(s(q, "d"), w - 60);
                float h = a.size() * u + d.size() * small.line + 14;
                boolean hot = over(x, y, w, h) || hover.equals("place:" + s(q, "id"));
                grad(x, y, w, h, hot ? 0xF0501418 : mine == i ? 0xF03A1014 : 0xE0181014, 0xE00A0608);
                Gfx.frame(x, y, w, h, mine == i ? GOLD : hot ? 0xFFC87850 : 0xFF54383A);
                float yy = y + 6;
                for (String l : a) {
                    normal.draw(l, x + 12, yy, TEXT);
                    yy += u;
                }
                for (String l : d) {
                    small.draw(l, x + 12, yy, DIM);
                    yy += small.line;
                }
                int k = 0;
                for (JsonElement e : state.getAsJsonArray("heroes")) if (i(e.getAsJsonObject(), "vote") == i) k++;
                if (k > 0) big.draw(String.valueOf(k), x + w - 26, y + 5, RED);
                area(x, y, w, h, brief && !s(q, "d").isEmpty() ? s(q, "t") + "|" + s(q, "d") : null, () -> send("a", "vote", "n", n));
                y += h + 6;
            }
            float panelEnd = y;
            for (String p : places()) {
                float[] s = Models.spot(p), q = Stage.project(12 + s[0], 1.27, 11.9 + s[1]);
                if (q == null || q[0] > W - Math.min(W * 0.29F, 460) - 40 && q[1] < panelEnd) continue;
                String l = Story.str(Story.obj("places", p), "name");
                float lw = small.width(l) + 10;
                rect(q[0] - lw / 2, q[1] - small.line, lw, small.line, 0xB0100808);
                small.mid(l, q[0], q[1] - small.line, hover.equals("place:" + p) ? GOLD : TEXT);
            }
        }
        float bw = normal.width("[Спросить ГМа]") + 40;
        button("[Спросить ГМа]", W / 2F - bw / 2, H - u * 1.8F - 14, bw, u * 1.7F, asking, "Лор, правила и подсказки (Q)", () -> asking = !asking);
        if (Audio.busy()) small.mid("X: пропустить речь", W / 2F, H - u * 1.8F - 18 - small.line, 0xFF706860);
    }

    private void ask() {
        if (!state.has("ask") || !Stage.table()) {
            asking = false;
            return;
        }
        float w = Math.max(Math.min(W * 0.42F, 700), Math.min(W - 40, 420)), x = W / 2F - w / 2, u = normal.line, h = u * 1.7F + 34;
        for (JsonElement e : state.getAsJsonArray("ask")) if (s(e.getAsJsonObject(), "tab").equals(tab)) h += u + 8;
        if (tab.equals("lore")) for (JsonElement e : state.getAsJsonArray("clues")) h += small.wrap("Улика: " + e.getAsString(), w - 44)
            .size() * small.line;
        h = Math.min(H - 40, Math.max(H * 0.34F, h));
        float y = Math.min(H * 0.5F - h / 2, H - h - u * 1.8F - 26);
        y = Math.max(16, y);
        area(x, y, w, h, null, () -> {});
        panel(x, y, w, h);
        String[][] tabs = { { "lore", "Дело и Лор" }, { "rules", "Правила" } };
        for (int i = 0; i < tabs.length; i++) {
            String id = tabs[i][0];
            button(tabs[i][1], x + 12 + i * (w - 24) / 2, y + 12, (w - 24) / 2 - 6, u * 1.6F, tab.equals(id), null, () -> tab = id);
        }
        float yy = y + 20 + u * 1.7F;
        int n = 0;
        for (JsonElement e : state.getAsJsonArray("ask")) {
            JsonObject q = e.getAsJsonObject();
            if (!s(q, "tab").equals(tab)) continue;
            String id = s(q, "id");
            boolean hot = over(x + 14, yy, w - 28, u + 6);
            if (hot) rect(x + 14, yy, w - 28, u + 6, 0x60802020);
            fit("• " + s(q, "q"), x + 22, yy + 3, w - 44, hot ? 0xFFFFF0D8 : b(q, "seen") ? DIM : TEXT);
            area(x + 14, yy, w - 28, u + 6, null, () -> {
                send("a", "ask", "q", id);
                asking = false;
            });
            yy += u + 8;
            n++;
        }
        if (n == 0) normal.draw("Рассказчик загадочно молчит.", x + 22, yy, DIM);
        if (tab.equals("lore")) {
            yy += 6;
            for (JsonElement e : state.getAsJsonArray("clues")) if (yy < y + h - small.line * 1.5F) yy = small.text("Улика: " + e.getAsString(), x + 22, yy, w - 44, 0xFFC0A070);
        }
    }

    private void bubble(int actor, int hero, float[] q) {
        if (q == null) return;
        for (Fx f : FX) if (f.kind.equals("chat") && now - f.start < 5 && (actor >= 0 ? f.id == actor : f.n == hero)) {
            List<String> l = small.wrap(f.text, Math.max(240, W * 0.2F));
            float w = 0, y = q[1] - small.line * (l.size() + 1) - 8;
            for (String s : l) w = Math.max(w, small.width(s));
            q = new float[] { Math.max(w / 2 + 8, Math.min(W - w / 2 - 8, q[0])), q[1] };
            y = Math.max(6, y);
            rect(q[0] - w / 2 - 6, y - 3, w + 12, l.size() * small.line + 6, 0xD0101820);
            for (String s : l) {
                small.mid(s, q[0], y, 0xFFB0E0FF);
                y += small.line;
            }
        }
    }

    private void inScene() {
        Puppet me = mine();
        for (Puppet p : PUPPETS.values()) {
            if (!p.seen) continue;
            boolean hot = hover.equals("#" + p.id), fighting = false;
            if (fight() != null) for (JsonElement e : fight().getAsJsonArray("order")) fighting |= e.getAsInt() == p.id;
            float[] q = Stage.project(p.x, p.y + (p.down() ? 0.7 : Models.eyeHeight(p) + 0.15), p.z);
            if (q == null || q[2] > 60) continue;
            if ((p.flags & 128) != 0 && !p.down()) normal.mid("! свидетель !", q[0], q[1] - small.line - normal.line, now % 0.8 < 0.5 ? 0xFFFF6040 : 0xFFFFD040);
            if ((p.flags & 2048) != 0 && !p.down()) Icons.draw("terror", q[0] - small.line / 2F, q[1] - small.line * 2 - 4 + 2 * (float) Math.sin(now * 14 + p.id), small.line, 1);
            if (p.down() && p.hero >= 0 && p != me) Icons.draw("raise", q[0] - small.line / 2F, q[1] - small.line * 2 - 4, small.line, 1);
            if (p.down() && (p.flags & 256) != 0 && fight() == null) Icons.draw("bag", q[0] - small.line / 2F, q[1] - small.line - (hot ? small.line : 0), small.line, 1);
            if (hot || p.hero >= 0 || fighting) {
                small.mid(p.name, q[0], q[1] - small.line, p.side == 1 || p.beast() ? 0xFFF06050 : p.hero >= 0 ? GOLD : TEXT);
                if (!p.down() && (fighting || p.hp < p.max)) bar(q[0] - 26, q[1], 52, 6, p.hp / (float) p.max, p.side == 1 ? 0xFFB02020 : 0xFF409048);
            }
            bubble(p.id, -1, q);
            Audio.Speech n = Audio.npc;
            if (n != null && n.actor == p.id && !n.over() && n.age() >= 0 && dialog == null) {
                float bw = Math.max(320, W * 0.26F);
                List<String> l = small.wrap(n.text, bw);
                q[0] = Math.max(bw / 2 + 14, Math.min(W - bw / 2 - 14, q[0]));
                float y = q[1] - small.line * (l.size() + 1) - 6;
                y = Math.max(8, y);
                rect(q[0] - bw / 2 - 10, y - 4, bw + 20, l.size() * small.line + 8, 0xD0140C10);
                for (String s : l) {
                    small.mid(s, q[0], y, TEXT);
                    y += small.line;
                }
            }
        }
        for (Fx f : FX) {
            float a = now - f.start;
            Puppet p = PUPPETS.get(f.id);
            if (p == null || a > 1.3F) continue;
            float[] q = Stage.project(p.x, p.y + 1.9 + a * 0.7, p.z);
            if (q == null) continue;
            int alpha = (int) (255 * Math.min(1, (1.3F - a) * 2)) << 24;
            if (f.kind.equals("hit")) big.mid("-" + f.n, q[0], q[1], alpha | 0xFF4030);
            else if (f.kind.equals("heal")) big.mid("+" + f.n, q[0], q[1], alpha | 0x60E070);
            else if (f.kind.equals("miss")) normal.mid("мимо", q[0], q[1], alpha | 0xC0C0C0);
            else if (f.kind.equals("alert")) title.mid("!", q[0], q[1] - 20, alpha | 0xFFD040);
        }
        if (!hover.isEmpty() && !hover.startsWith("#")) {
            Scene.Thing t = Stage.shown.thing(hover);
            if (t != null) {
                float w = normal.width(t.label) + 16;
                float lx = Math.min(mx + 14, W - w - 6);
                rect(lx, my - 6, w, normal.line + 4, 0xC0100808);
                normal.draw(t.label, lx + 8, my - 4, USED.contains(t.id) && !t.kind.equals("exit") ? DIM : GOLD);
            }
        }
        JsonObject f = fight();
        if (f != null) order(f);
        sight();
        if (b(state, "staged")) return;
        if (raging()) {
            float a = 6 * (float) Math.sin(now * 31) * (float) Math.max(0, Math.sin(now * 2.6));
            fitMid("ЗВЕРЬ", W / 2F + a, H - 150, W * 0.9F, 0xFFE02010, title, big);
            fitMid("Тело больше не слушается. Он уйдёт, когда напьётся.", W / 2F, H - 90, W * 0.9F, RED, big, normal);
        } else if (me != null && !me.down() && dialog == null) hotbar(f);
        else if (me != null && dialog == null) fitMid("Торпор. Поднять вас может только чужая кровь.", W / 2F, H - 90, W * 0.9F, RED, big, normal);
        if (!aim.isEmpty()) normal.mid(aim.equals("raise") ? "Кого поднять?" : aim.equals("mercy") ? "Кого пощадить? Он должен быть ранен." : helps(aim) ? "Кому помочь? Щёлкните союзника или его портрет. Правая кнопка: отмена." : "Выберите цель. Правая кнопка: отмена.", W / 2F, H * 0.76F, GOLD);
    }

    private static final String GUNS = " double burst blast stake akimbo fan point volley flame throw ";

    /** What the hovered foe looks like over the barrel: { cover 0..3, chance or -1 when it is no shot, -2 too far }, or null. */
    int[] aimed() {
        Puppet m = mine();
        JsonObject f = fight();
        if (m == null || f == null || !myTurn() || m.moving > 0.1F || !hover.startsWith("#") || !f.has("aims")) return null;
        String id = aim.startsWith("cast:") ? aim.substring(5) : aim;
        if (id.equals("bite") || id.equals("raise") || id.equals("swarm") || helps(aim)) return null;
        double range = aim.startsWith("cast:") ? Story.obj("moves", id)
            .get("r")
            .getAsDouble() : id.equals("molotov") ? 12 : id.equals("skill0") ? 10 : id.isEmpty() ? 14 : 9;
        if (range < 2.6) return null;
        for (JsonElement e : f.getAsJsonArray("aims")) {
            JsonObject o = e.getAsJsonObject();
            if (i(o, "id") != Integer.parseInt(hover.substring(1))) continue;
            Puppet p = PUPPETS.get(i(o, "id"));
            if (p == null || id.isEmpty() && i(o, "p") == -1) return null;
            int c = i(o, "c");
            if (c < 3 && Math.hypot(p.x - m.x, p.z - m.z) > range + 0.1) return new int[] { c, -2 };
            if (id.isEmpty()) return new int[] { c, i(o, "p") };
            return new int[] { c == 3 || GUNS.contains(" " + id + " ") ? c : 0, -1 };
        }
        return null;
    }

    /** One word about the line of fire over the head of the target. */
    private void sight() {
        int[] a = aimed();
        Puppet p = a == null ? null : PUPPETS.get(Integer.parseInt(hover.substring(1)));
        float[] q = p == null ? null : Stage.project(p.x, p.y + Models.eyeHeight(p) + 0.55, p.z);
        if (q == null) return;
        String t = a[0] == 3 ? "За преградой" : a[1] == -2 ? "Слишком далеко" : (a[0] == 0 ? "На виду" : a[0] == 1 ? "За укрытием" : "Почти не видно") + (a[1] >= 0 ? ": " + a[1] + "%" : "");
        float w = normal.width(t) + 16, x = Math.max(4, Math.min(W - w - 4, q[0] - w / 2)), y = Math.max(H * 0.15F, q[1] - normal.line - 4); // under the strip of turns
        rect(x, y, w, normal.line + 4, 0xC0100808);
        normal.draw(t, x + 8, y + 2, sightColor(a) | 0xFF000000);
    }

    static int sightColor(int[] a) {
        return a[0] == 3 || a[1] == -2 ? 0xE04030 : a[0] == 0 ? 0xE8D080 : a[0] == 1 ? 0xE8A040 : 0xE07030;
    }

    /** Strip of initiative. */
    private void order(JsonObject f) {
        JsonArray l = f.getAsJsonArray("order");
        float s = Math.min(H * 0.07F, W * 0.39F / Math.max(1, l.size()) - 4), gap = s < 26 ? 4 : 6, x = W / 2F - l.size() * (s + gap) / 2, y = 12;
        for (JsonElement e : l) {
            Puppet p = PUPPETS.get(e.getAsInt());
            boolean cur = e.getAsInt() == i(f, "cur");
            if (p == null) continue;
            float k = cur ? s * 1.18F : s;
            portrait(p.model, x, y, k, cur ? GOLD : p.side == 1 ? 0xFF902020 : 0xFF406048, false);
            bar(x, y + k + 2, k, 6, p.hp / (float) p.max, p.side == 1 ? 0xFFB02020 : 0xFF409048);
            if (p.magic.contains(" ")) Icons.draw("dominate", x + k - s * 0.42F, y - 3, s * 0.42F, 1);
            area(x, y, k, k, p.name + "|Здоровье " + p.hp + "/" + p.max + magic(p), () -> {
                if (!aim.isEmpty()) {
                    aimed(p.id);
                    aim = "";
                    return;
                }
                Stage.follow = false;
                Stage.fx = p.x;
                Stage.fz = p.z;
            });
            x += k + gap;
        }
        Puppet c = PUPPETS.get(i(f, "cur"));
        String t = myTurn() ? "Ваш ход: " + i(f, "left") + " с" : inFight() ? c == null ? "" : "Ходит " + c.name : "Рядом идёт бой. Вы в стороне: подкрадитесь (C) и ударьте.";
        fitMid(t, W / 2F, y + s * 1.18F + 12, W * 0.44F, myTurn() ? GOLD : DIM, normal);
    }

    /** One small slot of the panel. */
    private static final class Slot {

        String key, icon, tip;
        int code, color, count;
        Runnable act;

        Slot(String key, int code, String icon, String tip, int color, int count, Runnable act) {
            this.key = key;
            this.code = code;
            this.icon = icon;
            this.tip = tip;
            this.color = color;
            this.count = count;
            this.act = act;
        }
    }

    private static final int MAIN = 0xFF60C050, EXTRA = 0xFFE09030;

    private float slot() {
        return Math.min(normal.line * 2, (W * 0.62F - 60) / 13);
    }

    private static int has(String item) {
        int n = 0;
        for (JsonElement e : me().getAsJsonArray("items")) if (e.getAsString()
            .equals(item)) n++;
        return n;
    }

    /** What everybody can do; what cannot be done for want of a thing is not shown. */
    private List<Slot> basics() {
        List<Slot> l = new ArrayList<>();
        JsonObject f = fight();
        int blood = has("blood"), fire = has("molotov");
        boolean in = inFight(), my = myTurn(), a = !in || my && i(f, "act") > 0, b = !in || my && i(f, "bonus") > 0, dry = i(me(), "hunger") > 4;
        String m = "|Основное действие", x = "|Бонусное действие";
        if (!in) {
            boolean sneak = mine() != null && (mine().flags & 2) != 0;
            l.add(new Slot("C", 0, "sneak", "Красться: " + (sneak ? "да" : "нет") + "|Враги замечают вдвое хуже. Удар из тени идёт до инициативы.", sneak ? 0xFF60FF90 : 0, 0, () -> send("a", "sneak")));
        }
        l.add(new Slot("E", Keyboard.KEY_E, "attack", "Удар|Тем, что в руках: вблизи или выстрелом. Можно просто щёлкнуть врага." + m, MAIN, 0, a ? () -> aim = "attack" : null));
        l.add(new Slot("V", Keyboard.KEY_V, "feed", "Укус|Вплотную. Клыки ранят целиком. Живая кровь утоляет Голод." + m, MAIN, 0, a ? () -> aim = "bite" : null));
        if (in) l.add(new Slot("G", Keyboard.KEY_G, "mercy", "Пощада|Предложить сдаться врагу, у которого осталась половина здоровья или меньше, до 9 шагов. Харизма." + m, MAIN, 0, a ? () -> aim = "mercy" : null));
        if (fire > 0) l.add(new Slot("B", Keyboard.KEY_B, "molotov", "Коктейль Молотова: " + fire + "|Огонь по площади, раны от него не делятся пополам. Своих тоже жжёт." + m, MAIN, fire, a ? () -> aim = "molotov" : null));
        if (in) for (Puppet p : PUPPETS.values()) if (p.hero >= 0 && p.down() && p != mine()) {
            l.add(new Slot("N", Keyboard.KEY_N, "raise", "Поднять|Отдать кровь соседу в торпоре: вы теряете пятую часть здоровья, он встаёт с пятой частью своего." + m, MAIN, 0, a ? () -> aim = "raise" : null));
            break;
        }
        if (mine() != null && mine().hp < mine().max) l.add(new Slot("Q", Keyboard.KEY_Q, "mend", "Заживить раны|Кровь возвращает треть здоровья. Голод +1.|" + (dry ? "Голод 5: Кровь не слушается" : in ? "Бонусное действие" : ""), in ? EXTRA : 0, 0, !dry && b ? () -> send("a", "mend") : null));
        l.add(new Slot("Y", Keyboard.KEY_Y, "surge", "Прилив Крови|+2 кубика к следующей проверке. Проверка Пробуждения: Голод может вырасти.|" + (dry ? "Голод 5: Кровь не слушается" : "Не тратит действий"), 0xFF9A2028, 0, !dry && (!in || my) && !buffed("surge") ? () -> send("a", "surge") : null));
        if (in) {
            l.add(new Slot("R", Keyboard.KEY_R, "dash", "Рывок|Ещё 4 шага в этот ход." + x, EXTRA, 0, b ? () -> send("a", "dash") : null));
            l.add(new Slot("Z", Keyboard.KEY_Z, "cover", "Укрытие|Присесть за препятствием: если оно между вами и стрелком, в вас труднее попасть до вашего следующего хода." + x, EXTRA, 0, b ? () -> send("a", "cover") : null));
        }
        if (blood > 0) l.add(new Slot("H", Keyboard.KEY_H, "blood", "Пакет крови: " + blood + "|" + Story.str(Story.obj("items", "blood"), "d") + (in ? x : ""), in ? EXTRA : 0, blood, b ? () -> send("a", "item", "item", "blood") : null));
        if (in) l.add(new Slot("␣", Keyboard.KEY_SPACE, "end", "Конец хода|Передать ход следующему.|Пробел", 0, 0, my ? () -> send("a", "end") : null));
        return l;
    }

    static boolean buffed(String id) {
        if (state != null && state.has("buffs")) for (JsonElement e : state.getAsJsonArray("buffs")) if (s(e.getAsJsonObject(), "id").equals(id)) return true;
        return false;
    }

    /** What the clan, the way of fighting and the things have given. Outside of a fight a turn is a minute. */
    private List<Slot> powers() {
        List<Slot> l = new ArrayList<>();
        if (me() == null || !state.has("cd")) return l;
        int c = Math.max(0, i(me(), "clan"));
        JsonObject f = fight();
        boolean in = inFight(), my = myTurn(), a = !in || my && i(f, "act") > 0, b = !in || my && i(f, "bonus") > 0, dry = i(me(), "hunger") > 4;
        String unit = in ? "Готово через ходов: " : "Готово через минут: ";
        for (int i = 0; i < 2; i++) {
            JsonObject v = Story.list("powers")
                .get(c)
                .getAsJsonArray()
                .get(i)
                .getAsJsonObject();
            int left = i(state.getAsJsonObject("cd"), "" + i), n = i;
            String k = s(v, "c");
            l.add(new Slot("" + (i + 1), 0, i == 0 ? Icons.DISC[c] : Icons.SKILL[c], s(v, "n") + "|" + s(v, "d") + "|Дисциплина клана, проверка Пробуждения. " + (dry ? "Голод 5: Кровь не слушается" : left > 0 ? unit + left : k.equals("a") ? "Основное действие" : k.equals("b") ? "Бонусное действие" : "Не тратит действий"), k.equals("a") ? MAIN : k.equals("b") ? EXTRA : 0xFF9050C0, left, left == 0 && !dry && (k.equals("a") ? a : k.equals("b") ? b : !in || my) ? () -> skill(n) : null));
        }
        if (state.has("moves")) for (JsonElement e : state.getAsJsonArray("moves")) {
            String id = s(e.getAsJsonObject(), "id");
            JsonObject v = Story.obj("moves", id);
            int left = i(e.getAsJsonObject(), "left"), n = l.size() + 1;
            boolean main = s(v, "c").equals("a");
            l.add(new Slot(n < 10 ? "" + n : n == 10 ? "0" : "", 0, id, s(v, "n") + "|" + s(v, "d") + "|" + source(id) + ". " + (main ? "Основное действие" : "Бонусное действие") + (left > 0 ? ". " + unit + left : ""), main ? MAIN : EXTRA, left, left == 0 && (main ? a : b) ? i(v, "r") == 0 ? () -> send("a", "cast", "id", id) : () -> aim = "cast:" + id : null));
        }
        return l;
    }

    /** What works on us now and for how long. */
    private void buffs(float x, float y) {
        if (!state.has("buffs")) return;
        float s = normal.line + 8;
        for (JsonElement e : state.getAsJsonArray("buffs")) {
            JsonObject q = e.getAsJsonObject();
            JsonArray v = Story.ROOT.getAsJsonObject("buffs")
                .getAsJsonArray(s(q, "id"));
            int sec = i(q, "s"), turns = (sec + 59) / 60;
            String t = inFight() ? turns + " х." : sec / 60 + ":" + (sec % 60 < 10 ? "0" : "") + sec % 60;
            boolean bad = s(q, "id").equals("wither") || s(q, "id").equals("crack") || s(q, "id").equals("beastly");
            float w = s + small.width(t) + 8;
            rect(x, y, w, s, 0xD0140A0E);
            Icons.draw(v.get(0)
                .getAsString(), x + 2, y + 2, s - 4, 1);
            small.draw(t, x + s + 2, y + (s - small.line) / 2, bad ? BAD : TEXT);
            Gfx.frame(x, y, w, s, bad ? 0xFF8A2020 : 0xFF7A6040);
            area(x, y, w, s, v.get(1)
                .getAsString() + "|" + v.get(2)
                    .getAsString() + ".|" + (inFight() ? "Осталось ходов: " + turns : "Осталось " + t), null);
            x += w + 5;
        }
    }

    /** Where a move comes from. */
    private String source(String move) {
        for (JsonElement e : state.getAsJsonArray("bag")) if (i(e.getAsJsonObject(), "w") >= 0) for (String m : Story.str(Story.obj("gear", s(e.getAsJsonObject(), "b")), "do")
            .split(" ")) if (m.equals(move)) return s(e.getAsJsonObject(), "n");
        JsonObject v = Story.obj("moves", move);
        if (v.has("art")) return s(v, "art") + ", ступень крови " + i(v, "lv");
        return move.equals("akimbo") || move.equals("twin") || move.equals("close") ? "Оружие в обеих руках" : "Ваш стиль боя";
    }

    /** The panel at the bottom: on the left what everybody can do, on the right what this vampire has gained. */
    private void hotbar(JsonObject f) {
        List<Slot> l = basics(), q = powers();
        boolean in = inFight(), my = myTurn();
        float left = in ? 14 : 28 + Math.max(190, Math.min(W * 0.23F, 360));
        int all = Math.max(1, l.size() + q.size());
        float g = 4, s = Math.min(slot(), (W - left - 48) / all - g), lw = l.size() * (s + g), rw = q.size() * (s + g), w = Math.max(lw, small.width("Базовые")) + Math.max(rw, small.width("Умения")) + 34, h = s + small.line + 16, x = W / 2F - w / 2, y = H - h - 10;
        x = Math.max(left, x); // the sheet stands on the left
        grad(x, y, w, h, 0xF02A1A1C, 0xF40C0608);
        for (int i = 0; i < 3; i++) Gfx.frame(x + i, y + i, w - i * 2, h - i * 2, new int[] { 0xFF120A0A, 0xFF8A6038, 0xFF3A2220 }[i]);
        for (int i = 0; i < 4; i++) rect(i % 2 == 0 ? x - 2 : x + w - 6, i < 2 ? y - 2 : y + h - 6, 8, 8, 0xFF9A7040);
        area(x, y, w, h, null, () -> {});
        float mid = x + 14 + Math.max(lw, small.width("Базовые")) + 1;
        rect(mid, y + 6, 2, h - 12, 0xFF6A4830);
        small.draw("Базовые", x + 12, y + 5, DIM);
        small.draw("Умения", mid + 10, y + 5, DIM);
        slots(l, x + 12, y + small.line + 7, s, g);
        slots(q, mid + 10, y + small.line + 7, s, g);
        buffs(x, y - (in ? normal.line * 2 + 24 : normal.line + 14));
        if (!in) return;
        String r = "Шагов: " + s(f, "move");
        float d = normal.line * 0.8F, a = W / 2F - (normal.width(r) + 60 + d * 4) / 2, yy = y - normal.line - 8;
        rect(a - 10, yy - 2, normal.width(r) + 80 + d * 4, normal.line + 4, 0xA0100A0C);
        normal.draw(r, a, yy, my ? TEXT : DIM);
        a += normal.width(r) + 24;
        for (int i = 0; i < 2; i++) {
            int n = i(f, i == 0 ? "act" : "bonus");
            rect(a, yy + 2, d, d, my && n > 0 ? i == 0 ? MAIN : EXTRA : 0xFF2A2022);
            Gfx.frame(a, yy + 2, d, d, 0xFF8A7A70);
            if (n > 1) small.draw("×" + n, a + d + 3, yy, TEXT);
            area(a, yy, d + 16, d + 4, i == 0 ? "Основное действие: " + n + "|Удар, укус, пощада, зелёные умения." : "Бонусное действие: " + n + "|Рывок, укрытие, кровь, смена вещи, оранжевые умения.", null);
            a += d + 24;
        }
    }

    private void slots(List<Slot> l, float x, float y, float s, float g) {
        for (Slot q : l) {
            boolean hot = q.act != null && over(x, y, s, s);
            grad(x, y, s, s, hot ? 0xFF601A1E : 0xFF2C2024, 0xFF0A0608);
            Icons.draw(q.icon, x + 3, y + 3, s - 6, q.act == null ? 0.32F : hot ? 1 : 0.92F);
            if (q.color != 0) rect(x + 2, y + s - 4, s - 4, 2, q.act == null ? 0xFF3A3032 : q.color);
            Gfx.frame(x, y, s, s, hot ? GOLD : q.act == null ? 0xFF3A3032 : 0xFF8A5A50);
            if (q.key.equals("␣")) rect(x + 4, y + 4, 9, 2, GOLD);
            else small.draw(q.key, x + 3, y - 1, q.act == null ? 0xFF7A706A : GOLD);
            if (q.count > 0) small.draw("" + q.count, x + s - small.width("" + q.count) - 3, y + s - small.line, 0xFFFFF0C0);
            area(x, y, s + g, s, q.tip, q.act == null ? () -> {} : q.act);
            x += s + g;
        }
    }

    // ---------------------------------------------------------------- belongings

    private static final int[] RARE = { 0xFFC8C0B8, 0xFF6AA8F0, 0xFFC080F0, 0xFFF0A040 };

    private JsonObject worn(int slot) {
        for (JsonElement e : state.getAsJsonArray("bag")) if (i(e.getAsJsonObject(), "w") == slot) return e.getAsJsonObject();
        return null;
    }

    private static String power(JsonObject g) {
        StringBuilder t = new StringBuilder();
        if (i(g, "d") > 0) t.append("Урон +")
            .append(i(g, "d"))
            .append(". ");
        if (i(g, "ar") > 0) t.append("Броня ")
            .append(i(g, "ar"))
            .append(". ");
        for (java.util.Map.Entry<String, JsonElement> e : g.getAsJsonObject("a")
            .entrySet()) t.append(Story.str(Story.obj("affix", e.getKey()), "t"))
                .append(" +")
                .append(e.getValue()
                    .getAsInt())
                .append(". ");
        return t.toString()
            .trim();
    }

    private Puppet doll;
    /** Chosen thing: "g12" is worn or lies in the backpack, a word is a find. What is being dragged, and what is turned in the hands. */
    private String chosen = "", inspect = "";
    private JsonObject drag, tipGear;
    private float dragX, dragY, turnX, turnY, near = 1;
    private boolean moved;
    /** Places for things on the picture of the vampire, and the backpack: x y w h. */
    private final float[][] place = new float[5][4];
    private final float[] pack = new float[4];

    private static int[] prof() {
        int[] p = new int[5];
        for (int i = 0; i < 5; i++) p[i] = state.getAsJsonArray("prof")
            .get(i)
            .getAsInt();
        return p;
    }

    private JsonObject gear(String id) {
        if (id.matches("g\\d+")) for (JsonElement e : state.getAsJsonArray("bag")) if (id.equals("g" + i(e.getAsJsonObject(), "u"))) return e.getAsJsonObject();
        return null;
    }

    /** Whether a thing fits a place: null when it is not for it at all. */
    private JsonObject fit(JsonObject g, int slot) {
        return fit(g, slot, i(g, "h") > 0 || must(g));
    }

    private static boolean must(JsonObject g) {
        return com.larper.wod.game.Gear.grip(s(g, "b")) && i(state, "str") < i(Story.obj("gear", s(g, "b")), "str");
    }

    private JsonObject fit(JsonObject g, int slot, boolean both) {
        int s = i(g, "s");
        if (slot >= 0 && (slot < 2 ? s > 1 : s != slot)) return null;
        JsonObject o = slot == 0 || slot == 1 ? worn(1 - slot) : null;
        return com.larper.wod.game.Gear.fit(s(g, "b"), i(me(), "clan"), i(state, "str"), prof(), o == null || i(o, "u") == i(g, "u") ? "" : s(o, "b"), both);
    }

    /** The best place for a thing right now. */
    private JsonObject fit(JsonObject g) {
        if (i(g, "s") > 1) return fit(g, i(g, "s"));
        JsonObject a = fit(g, 0), b = fit(g, 1);
        if (b(a, "ban")) a = b;
        return b(a, "ban") ? fit(g, -1) : a;
    }

    private static String why(JsonObject f) {
        for (JsonElement e : f.getAsJsonArray("t")) if (e.getAsString()
            .startsWith("!")) return e.getAsString()
                .substring(1);
        return "";
    }

    private void press(String id, JsonObject g) {
        chosen = id;
        drag = g;
        dragX = mx;
        dragY = my;
        moved = false;
    }

    /** The button of the mouse goes up: a dragged thing falls where it is. */
    void release() {
        if (!inspect.isEmpty()) {
            if (!moved && spot()) send("a", "inspect", "item", inspect);
            return;
        }
        JsonObject g = drag;
        drag = null;
        if (g == null || !moved || !bagOpen) return;
        for (int i = 0; i < 5; i++) if (over(place[i][0] - 6, place[i][1] - 6, place[i][2] + 12, place[i][3] + 12)) {
            JsonObject f = fit(g, i);
            if (f == null) note("Это место для другого: " + Story.list("slots")
                .get(i)
                .getAsString()
                .toLowerCase() + ".");
            else if (b(f, "ban")) note("Нельзя надеть: " + why(f) + ".");
            else send("a", "equip", "u", i(g, "u"), "at", i);
            return;
        }
        if (i(g, "w") >= 0 && over(pack[0], pack[1], pack[2], pack[3])) send("a", "unequip", "u", i(g, "u"));
        else if (i(g, "w") < 0 && over(place[0][0] - 8, place[2][1] - 8, place[2][0] + place[2][2] - place[0][0] + 16, H * 0.5F)) send("a", "equip", "u", i(g, "u")); // dropped on the vampire
    }

    /** The mouse moves with the button held. */
    private void pull(float dx, float dy) {
        if (Math.hypot(mx - dragX, my - dragY) > 7) moved = true;
        if (inspect.isEmpty()) return;
        turnX += dx * 0.6F;
        turnY = Math.max(-100, Math.min(100, turnY - dy * 0.6F));
    }

    private void cell(String icon, float x, float y, float s, int edge, boolean lit, float light) {
        boolean hot = over(x, y, s, s);
        grad(x, y, s, s, hot ? 0xFF3A2022 : 0xFF1A1216, edge >> 3 & 0x1F1F1F | 0xFF000000);
        Things.icon(icon, x + 2, y + 2, s - 4, hot || lit ? (float) Math.sin(now * 2) * 30 : 0);
        if (light < 1) rect(x + 1, y + 1, s - 2, s - 2, (int) ((1 - light) * 255) << 24 | 0x080406);
        Gfx.frame(x, y, s, s, edge);
        if (lit) Gfx.frame(x - 2, y - 2, s + 4, s + 4, GOLD);
    }

    private void thing(JsonObject g, float x, float y, float s, boolean lit, Runnable act, Runnable alt) {
        int c = RARE[i(g, "r")];
        boolean mine = g.has("w"), ban = mine && i(g, "w") < 0 && b(fit(g), "ban");
        cell(Things.look(g), x, y, s, c, lit, drag != null && moved && i(drag, "u") == i(g, "u") ? 0.4F : 1);
        if (ban) {
            rect(x + 1, y + 1, s - 2, s - 2, 0x50900010);
            rect(x + 1, y + s - 4, s - 2, 3, 0xFFB01820);
        }
        area(x, y, s, s, null, act);
        buttons.get(buttons.size() - 1).alt = alt;
        if (over(x, y, s, s) && (drag == null || !moved)) tipGear = g;
    }

    private static final int GOOD = 0xFF80C070, BAD = 0xFFD84038;

    /** Name, bars with numbers, skills and how it suits: next to the cursor. */
    private void card(JsonObject g) {
        List<Object[]> l = new ArrayList<>(); // text, colour, font | label, value, top, colour, worn
        float w = Math.max(230, Math.min(W * 0.27F, 420)), in = w - 24;
        int kind = i(g, "s"), c = RARE[i(g, "r")];
        for (String q : normal.wrap(s(g, "n"), in)) l.add(new Object[] { q, c, normal });
        l.add(new Object[] { Story.list("rare")
            .get(i(g, "r"))
            .getAsString() + ". " + Story.list("kinds")
                .get(kind)
                .getAsString(), DIM, small });
        for (String q : small.wrap(s(Story.obj("gear", s(g, "b")), "d"), in)) l.add(new Object[] { q, 0xFFB0A498, small });
        JsonObject o = null;
        if (g.has("w") && i(g, "w") < 0) for (int i = 0; i < 5 && o == null; i++) if (worn(i) != null && i(worn(i), "s") == kind) o = worn(i);
        java.util.Map<String, int[]> v = new java.util.LinkedHashMap<>();
        for (int i = 0; i < 2; i++) {
            JsonObject q = i == 0 ? g : o;
            if (q == null) continue;
            if (i(q, "d") > 0) v.computeIfAbsent("dmg", k -> new int[2])[i] += i(q, "d") + i(q, "h");
            if (i(q, "ar") > 0) v.computeIfAbsent("armor", k -> new int[2])[i] += i(q, "ar");
            for (java.util.Map.Entry<String, JsonElement> e : q.getAsJsonObject("a")
                .entrySet()) v.computeIfAbsent(e.getKey(), k -> new int[2])[i] += e.getValue()
                    .getAsInt();
        }
        for (java.util.Map.Entry<String, int[]> e : v.entrySet()) {
            String k = e.getKey();
            l.add(new Object[] { Story.str(Story.obj("affix", k), "t")
                .split("[:,]")[0], e.getValue()[0], k.equals("hp") ? 10 : k.equals("steps") ? 6 : k.equals("dmg") ? 6 : 4, k.equals("dmg") || k.equals("leech") ? 0xFF9A2028 : k.equals("armor") || k.equals("hp") ? 0xFF607088 : 0xFF9A7838, o == null ? null : e.getValue()[1] });
        }
        for (String m : Story.str(Story.obj("gear", s(g, "b")), "do")
            .split(" ")) for (String q : small.wrap("Умение «" + s(Story.obj("moves", m), "n") + "»: " + s(Story.obj("moves", m), "d"), in)) l.add(new Object[] { q, 0xFFC0B090, small });
        for (JsonElement e : fit(g).getAsJsonArray("t")) {
            char k = e.getAsString()
                .charAt(0);
            for (String q : small.wrap(e.getAsString()
                .substring(1), in)) l.add(new Object[] { q, k == '+' ? GOOD : k == ' ' ? DIM : BAD, small });
        }
        if (o != null) for (String q : small.wrap("Сравнение с надетым: " + s(o, "n"), in)) l.add(new Object[] { q, DIM, small });
        float h = 16;
        for (Object[] q : l) h += q.length == 3 ? ((Type) q[2]).line : small.line + 5;
        float x = mx + 18 + w > W - 8 ? mx - 18 - w : mx + 18, y = Math.max(8, Math.min(my - 20, H - h - 8));
        x = Math.max(8, x);
        panel(x, y, w, h);
        rect(x + 4, y + 4, w - 8, 2, c);
        y += 9;
        for (Object[] q : l) {
            if (q.length == 3) {
                ((Type) q[2]).draw((String) q[0], x + 12, y, (Integer) q[1]);
                y += ((Type) q[2]).line;
                continue;
            }
            int n = (Integer) q[1], top = (Integer) q[2], was = q[4] == null ? n : (Integer) q[4];
            float b0 = x + 12 + in * 0.46F, bw = in * 0.34F;
            small.draw(cut(small, (String) q[0], in * 0.44F), x + 12, y + 1, TEXT);
            bar(b0, y + 3, bw, small.line - 3, n / (float) top, (Integer) q[3]);
            for (int i = 1; i < top; i++) rect(b0 + bw * i / top, y + 4, 1, small.line - 5, 0xFF120A0C);
            small.draw("" + n, b0 + bw + 8, y + 1, TEXT);
            if (n != was) small.draw((n > was ? "+" : "") + (n - was), b0 + bw + 12 + small.width("" + n) + 4, y + 1, n > was ? GOOD : BAD);
            y += small.line + 5;
        }
    }

    private void quick(JsonObject g) {
        send("a", i(g, "w") >= 0 ? "unequip" : "equip", "u", i(g, "u"));
    }

    /** Right button: what can be held in one hand or in both asks how. */
    private void take(JsonObject g) {
        if (!com.larper.wod.game.Gear.grip(s(g, "b"))) {
            quick(g);
            return;
        }
        hold = "g" + i(g, "u");
        holdX = mx;
        holdY = my;
    }

    private String hold = "";
    private float holdX, holdY;

    private void hold() {
        JsonObject g = gear(hold);
        if (g == null) return;
        tip = "";
        tipGear = null;
        boolean worn = i(g, "w") >= 0, full = i(g, "h") > 0;
        String[] n = { "Взять в одну руку", "Взять в две руки", worn ? "Убрать в рюкзак" : "" };
        float u = normal.line * 1.5F, w = 24, x, y;
        for (String q : n) w = Math.max(w, normal.width(q) + 28);
        x = Math.min(holdX, W - w - 8);
        y = Math.min(holdY, H - u * 3 - 60);
        area(0, 0, W, H, null, () -> hold = "");
        buttons.get(buttons.size() - 1).alt = () -> hold = "";
        panel(x, y, w, u * (worn ? 3 : 2) + 8);
        for (int i = 0; i < (worn ? 3 : 2); i++) {
            float yy = y + 4 + i * u;
            boolean two = i == 1, off = i < 2 && (worn && full == two || i == 0 && must(g)), hot = !off && over(x, yy, w, u);
            if (hot) rect(x + 3, yy, w - 6, u, 0x60A02028);
            normal.draw(n[i], x + 14, yy + u * 0.16F, off ? DIM : hot ? 0xFFFFF0D8 : TEXT);
            int k = i;
            StringBuilder why = new StringBuilder(n[i]);
            if (i < 2) for (JsonElement e : fit(g, -1, two).getAsJsonArray("t")) why.append("|")
                .append(e.getAsString()
                    .substring(1));
            area(x, yy, w, u, i < 2 ? why.toString() : null, off ? () -> {} : () -> {
                hold = "";
                if (k == 2) quick(g);
                else send("a", "grip", "u", i(g, "u"), "both", k == 1);
            });
        }
    }

    void tryHold(String base) {
        for (JsonElement e : state.getAsJsonArray("bag")) if (s(e.getAsJsonObject(), "b").equals(base)) {
            mx = (int) (place[0][0] + 10);
            my = (int) (place[0][1] + 10);
            take(e.getAsJsonObject());
            my += normal.line;
            mx += 12;
        }
    }

    private static boolean usable(String id) {
        return id.equals("blood") || id.equals("vitae") || id.equals("dossier") || id.equals("ember");
    }

    /** The window of the belongings: the vampire with two hands and three places for clothes, and everything found. */
    private void bag() {
        if (!state.has("bag") || !state.has("str")) return;
        JsonObject h = me();
        float u = normal.line, w = Math.min(W - 24, Math.max(600, W * 0.68F)), hh = Math.min(H - 24, Math.max(330, H * 0.78F)), x = W / 2F - w / 2, y = H / 2F - hh / 2, dw = w * 0.4F, s = Math.min(u * 3.1F, (hh - big.line - 70) / 6.4F);
        area(0, 0, W, H, null, () -> bagOpen = false);
        rect(0, 0, W, H, 0xB0060304);
        area(x, y, w, hh, null, () -> chosen = "");
        panel(x, y, w, hh);
        fitMid(s(h, "name") + ", " + Hero.CLAN_NAMES[Math.max(0, i(h, "clan"))], x + dw / 2 + 8, y + 10, dw - 10, GOLD, big, normal);
        float dy = y + big.line + 18, dh = hh - big.line - small.line * 6 - 42;
        grad(x + 12, dy, dw, dh, 0xFF120C10, 0xFF241418);
        if (doll == null) doll = new Puppet();
        doll.id = 77;
        doll.model = Hero.CLANS[Math.max(0, i(h, "clan"))];
        doll.hero = i(h, "i");
        doll.look = s(h, "look");
        Stage.doll(doll, x + 14 + s, dy + 1, dw - s * 2 - 4, dh - 2, 18 + (float) Math.sin(now * 0.7) * 26);
        Gfx.frame(x + 12, dy, dw, dh, 0xFF5A4244);
        String[] ghost = { "blade", "pistol", "hat", "vest", "ring" };
        JsonObject over = drag != null && moved ? drag : tipGear != null ? tipGear : gear(chosen);
        tipGear = null;
        String deny = "";
        for (int i = 0; i < 5; i++) { // hands on the left, clothes on the right
            float sx = i < 2 ? x + 18 : x + 6 + dw - s, sy = i < 2 ? dy + dh * 0.3F + i * (s + small.line + 12) : dy + small.line + 6 + (i - 2) * (s + small.line + 8);
            place[i] = new float[] { sx, sy, s, s };
            JsonObject g = worn(i);
            String n = Story.list("slots")
                .get(i)
                .getAsString();
            small.draw(cut(small, n, dw * 0.45F), i < 2 ? sx : sx + s - small.width(cut(small, n, dw * 0.45F)), sy - small.line - 1, DIM);
            if (g != null) {
                JsonObject q = g;
                thing(g, sx, sy, s, chosen.equals("g" + i(g, "u")), () -> press("g" + i(q, "u"), q), () -> take(q));
            } else {
                rect(sx, sy, s, s, 0xFF100A0D);
                Icons.draw(ghost[i], sx + s * 0.2F, sy + s * 0.2F, s * 0.6F, 0.16F);
                Gfx.frame(sx, sy, s, s, 0xFF3A2A2C);
                JsonObject o = i < 2 ? worn(1 - i) : null;
                boolean strict = o != null && Story.obj("gear", s(o, "b"))
                    .has("two"), full = strict || o != null && i(o, "h") > 0;
                if (full) rect(sx + 1, sy + 1, s - 2, s - 2, 0x40806040);
                area(sx, sy, s, s, drag != null && moved ? null : n + "|" + (full ? strict ? "Занята: оружие двуручное." : "Занята: оружие в двух руках. Хват меняется правой кнопкой по нему." : "Пусто. Перетащите сюда вещь."), () -> {});
            }
            JsonObject f = over == null ? null : fit(over, i);
            if (f == null) continue;
            boolean ban = b(f, "ban"), at = over(sx - 6, sy - 6, s + 12, s + 12) && drag != null && moved;
            int col = ban ? 0xFFD02028 : i(f, "n") < 0 ? 0xFFD09030 : 0xFF60B060;
            if (ban) rect(sx, sy, s, s, at ? 0x90C01018 : 0x48C01018);
            for (int k = 1; k < (at ? 4 : 3); k++) Gfx.frame(sx - k, sy - k, s + k * 2, s + k * 2, col);
            if (at) for (JsonElement e : f.getAsJsonArray("t")) deny += (deny.isEmpty() ? "" : "|") + e.getAsString();
        }
        float ty = dy + dh + 6;
        JsonObject sum = state.getAsJsonObject("sum");
        ty = small.text("Урон вблизи " + i(sum, "melee") + (i(sum, "shot") > 0 ? ", выстрел " + i(sum, "shot") : "") + ", броня " + i(sum, "armor") + ", шаги " + i(sum, "steps"), x + 12, ty, dw, TEXT);
        StringBuilder b = new StringBuilder();
        for (int i = 0; i < 5; i++) if (prof()[i] > 0) b.append(b.length() > 0 ? ", " : "")
            .append(s(Story.list("prof")
                .get(i)
                .getAsJsonObject(), "n"))
            .append(" ")
            .append(prof()[i]);
        if (b.length() > 0) {
            float t0 = ty;
            ty = small.text("Навыки: " + b, x + 12, ty, dw, 0xFFC0A070);
            area(x + 12, t0, dw, ty - t0, "Навыки|Выбраны в опросе в начале ночи, растут на ступенях крови. Каждое очко: кубик к проверке. Без навыка сложное оружие мешает, а с двух очков открываются приём и бой с двух рук.", null);
        }
        int clan = Math.max(0, i(h, "clan"));
        small.draw("Черты клана", x + 12, ty, 0xFFC08070);
        area(x + 12, ty, dw, small.line, traits(clan), null);
        // everything found, in one place
        float bx = x + dw + 30, bw = w - dw - 44, by = y + 14, fy = y + hh - u * 1.7F - 14, g0 = 6;
        normal.draw("Рюкзак", bx, by, GOLD);
        by += u + 6;
        java.util.Map<String, Integer> it = new java.util.LinkedHashMap<>();
        for (JsonElement e : h.getAsJsonArray("items")) it.merge(e.getAsString(), 1, Integer::sum);
        int loose = 0;
        for (JsonElement e : state.getAsJsonArray("bag")) if (i(e.getAsJsonObject(), "w") < 0) loose++;
        float room = fy - by - u - small.line - 22, cs = s;
        int cols, rows, finds;
        do { // cells shrink until everything has a place
            cols = Math.max(4, (int) ((bw + g0) / (cs + g0)));
            rows = Math.max(2, (loose + cols - 1) / cols);
            finds = Math.max(1, (it.size() + cols - 1) / cols);
            if ((rows + finds) * (cs + g0) <= room) break;
            cs -= 2;
        } while (cs > 18);
        pack[0] = bx - 8;
        pack[1] = by - 4;
        pack[2] = bw + 16;
        pack[3] = rows * (cs + g0) + 8;
        int k = 0;
        for (JsonElement e : state.getAsJsonArray("bag")) {
            JsonObject g = e.getAsJsonObject();
            if (i(g, "w") >= 0) continue;
            String id = "g" + i(g, "u");
            thing(g, bx + k % cols * (cs + g0), by + k / cols * (cs + g0), cs, chosen.equals(id), () -> press(id, g), () -> take(g));
            k++;
        }
        for (; k < rows * cols; k++) {
            rect(bx + k % cols * (cs + g0), by + k / cols * (cs + g0), cs, cs, 0xFF100A0D);
            Gfx.frame(bx + k % cols * (cs + g0), by + k / cols * (cs + g0), cs, cs, 0xFF2E2022);
        }
        by += rows * (cs + g0) + 6;
        normal.draw("Находки", bx, by, GOLD);
        by += u + 4;
        if (it.isEmpty()) small.draw("Пусто", bx, by, DIM);
        k = 0;
        for (String id : it.keySet()) {
            float px = bx + k % cols * (cs + g0), py = by + k++ / cols * (cs + g0);
            boolean secret = Story.obj("hints", id) != null, found = found(id);
            cell(id, px, py, cs, secret && found ? 0xFFB08838 : 0xFF5A4244, chosen.equals(id), 1);
            if (it.get(id) > 1) small.draw("" + it.get(id), px + cs - small.width("" + it.get(id)) - 3, py + cs - small.line, 0xFFFFF0C0);
            area(px, py, cs, cs, about(id), () -> {
                chosen = id;
                drag = null;
            });
            buttons.get(buttons.size() - 1).alt = () -> look(id);
        }
        // what to do with the chosen thing
        JsonObject g = gear(chosen);
        if (g == null && !it.containsKey(chosen)) {
            small.text("Перетащите вещь на персонажа. Правая кнопка: надеть, сменить хват или осмотреть.", bx, fy + 2, bw, DIM);
        } else {
            String id = chosen;
            List<Object[]> l = new ArrayList<>();
            l.add(new Object[] { "Осмотреть", (Runnable) () -> look(id) });
            if (g != null) l.add(new Object[] { i(g, "w") >= 0 ? "Снять" : "Надеть", b(fit(g), "ban") && i(g, "w") < 0 ? null : (Runnable) () -> quick(g) });
            else if (usable(id)) l.add(new Object[] { id.equals("dossier") ? "Сжечь" : "Выпить", Stage.table() ? null : (Runnable) () -> send("a", "item", "item", id) });
            if (!id.equals("flash") && state.getAsJsonArray("heroes")
                .size() > 1) l.add(new Object[] { "Отдать", (Runnable) () -> {
                    give = id;
                    chosen = "";
                    bagOpen = false;
                } });
            if (g != null) l.add(new Object[] { "Выбросить", (Runnable) () -> {
                send("a", "drop", "u", i(g, "u"));
                chosen = "";
            } });
            float q = (bw + 6) / l.size();
            for (int i = 0; i < l.size(); i++) button((String) l.get(i)[0], bx + i * q, fy, q - 6, u * 1.6F, false, null, (Runnable) l.get(i)[1]);
        }
        hold();
        if (drag != null && moved) {
            tip = "";
            tipGear = null;
            Things.icon(Things.look(drag), mx - s / 2, my - s / 2, s, (float) Math.sin(now * 3) * 20);
            if (!deny.isEmpty()) {
                String[] t = deny.split("\\|");
                float tw = 0;
                for (String q : t) tw = Math.max(tw, small.width(q.substring(1)));
                float tx = Math.min(mx + s / 2 + 8, W - tw - 24), t0 = my - s / 2;
                panel(tx, t0, tw + 20, t.length * small.line + 12);
                for (String q : t) {
                    small.draw(q.substring(1), tx + 10, t0 + 6, q.charAt(0) == '+' ? GOOD : q.charAt(0) == ' ' ? DIM : BAD);
                    t0 += small.line;
                }
            }
        }
    }

    private static boolean found(String id) {
        for (JsonElement e : state.getAsJsonArray("hints")) if (e.getAsString()
            .equals(id)) return true;
        return false;
    }

    private static String code(String s) {
        return s.replace("{code}", s(state, "code"));
    }

    private static String about(String id) {
        JsonObject v = Story.obj("hints", id);
        return Story.item(id) + "|" + Story.str(Story.obj("items", id), "d") + (v == null || !found(id) ? "" : "|" + code(s(v, "t")));
    }

    /** For the tests: all things or all pictures at once. */
    int gallery;

    private void gallery() {
        rect(0, 0, W, H, 0xFF0C080A);
        tip = "";
        tipGear = null;
        List<String> l = new ArrayList<>(gallery == 1 ? Things.all() : Icons.all());
        Collections.sort(l);
        int n = gallery == 1 ? 8 : 14;
        float s = Math.min(W / (float) n, H / (float) ((l.size() + n - 1) / n));
        for (int i = 0; i < l.size(); i++) {
            float x = i % n * s, y = i / n * s;
            if (gallery == 1) Things.icon(l.get(i), x, y, s - 14, 0);
            else Icons.draw(l.get(i), x + 6, y, s - 16, 1);
            small.draw(l.get(i), x + 4, y + s - 15, DIM);
        }
    }

    /** For the tests: aims a move and, with nobody, clicks the one who was aimed at. */
    void aimAt(String move, Puppet p) {
        if (p != null) {
            aim = "cast:" + move;
            float[] a = Stage.project(p.x, p.y + 1, p.z);
            mx = (int) a[0];
            my = (int) a[1];
        } else click(0);
    }

    /** For the tests: drags a thing over a hand, turns the marked side of a find to the eye. */
    void tryDrag(String base) {
        for (JsonElement e : state.getAsJsonArray("bag")) if (s(e.getAsJsonObject(), "b").equals(base)) {
            press("g" + i(e.getAsJsonObject(), "u"), e.getAsJsonObject());
            moved = true;
            mx = (int) (place[1][0] + 10);
            my = (int) (place[1][1] + 10);
        }
    }

    void tryHover() {
        for (JsonElement e : state.getAsJsonArray("bag")) if (i(e.getAsJsonObject(), "w") == 0) {
            mx = (int) (place[0][0] + 10);
            my = (int) (place[0][1] + 10);
        }
    }

    void tryLook(String id, boolean back) {
        look(id);
        if (!back) return;
        turnX = 200;
        float[] v = view(), m = Things.mark(id, v[0], v[1], v[2], v[3], turnX, turnY, near);
        mx = (int) m[0];
        my = (int) m[1];
        moved = false;
    }

    // ---------------------------------------------------------------- a thing in the hands

    private void look(String id) {
        JsonObject g = gear(id);
        inspect = id;
        turnX = Things.yaw(g == null ? id : s(g, "b"));
        turnY = 12;
        near = 1;
        moved = true;
        drag = null;
    }

    private float[] view() {
        return new float[] { W * 0.03F, H * 0.1F, W * 0.6F, H * 0.8F };
    }

    /** The cursor is on a mark that has not been read yet. */
    private boolean spot() {
        if (Story.obj("hints", inspect) == null || found(inspect)) return false;
        float[] v = view(), m = Things.mark(inspect, v[0], v[1], v[2], v[3], turnX, turnY, near);
        return m != null && Math.abs(mx - m[0]) < m[2] + 10 && Math.abs(my - m[1]) < m[2] * 0.5F + 12;
    }

    private void inspector() {
        JsonObject g = gear(inspect);
        boolean mine = g != null;
        for (JsonElement e : me().getAsJsonArray("items")) mine |= e.getAsString()
            .equals(inspect);
        if (!mine) { // given away or used up meanwhile
            inspect = "";
            return;
        }
        tip = "";
        tipGear = null;
        buttons.clear();
        area(0, 0, W, H, null, () -> {
            dragX = mx;
            dragY = my;
            moved = false;
        });
        grad(0, 0, W, H, 0xF0050304, 0xF8140A0C);
        String base = g == null ? inspect : Things.look(g);
        JsonObject v = Story.obj("hints", inspect);
        float[] r = view();
        boolean hot = spot();
        Things.draw(base, r[0], r[1], r[2], r[3], turnX, turnY, near, v == null ? "" : code(s(v, "w")), hot);
        if (hot) {
            float[] m = Things.mark(inspect, r[0], r[1], r[2], r[3], turnX, turnY, near);
            for (int i = 0; i < 2; i++) Gfx.frame(m[0] - m[2] - 8 - i, m[1] - m[2] * 0.5F - 8 - i, m[2] * 2 + 16 + i * 2, m[2] + 16 + i * 2, GOLD);
            small.mid("Рассмотреть", m[0], m[1] + m[2] * 0.5F + 12, GOLD);
        }
        float x = W * 0.65F, w = W * 0.32F, y = H * 0.16F;
        String name = g == null ? Story.item(inspect) : s(g, "n");
        for (String q : big.wrap(name, w)) {
            big.draw(q, x, y, g == null ? GOLD : RARE[i(g, "r")]);
            y += big.line;
        }
        rect(x, y + 4, w, 1, 0xFF6A4038);
        y = normal.text(g == null ? Story.str(Story.obj("items", inspect), "d") : s(Story.obj("gear", s(g, "b")), "d"), x, y + 12, w, TEXT) + 10;
        if (g != null) {
            if (!power(g).isEmpty()) y = normal.text(power(g), x, y, w, 0xFFC0A070) + 6;
            for (JsonElement e : fit(g).getAsJsonArray("t")) y = small.text(e.getAsString()
                .substring(1), x, y, w, e.getAsString()
                    .charAt(0) == '+' ? GOOD : e.getAsString()
                        .charAt(0) == ' ' ? DIM : BAD) + 2;
        } else if (v != null && found(inspect)) {
            y = normal.text(code(s(v, "t")), x, y, w, 0xFFFFD890);
        }
        small.mid("Тяните мышью: повернуть. Колесо: ближе", r[0] + r[2] / 2, H - small.line - 16, DIM);
        button("Назад", x, H * 0.84F, Math.min(w, 200), normal.line * 1.8F, false, null, () -> inspect = "");
    }

    /** What lies on a body or in its pockets. */
    private void loot() {
        JsonArray g = loot.getAsJsonArray("gear"), it = loot.getAsJsonArray("items");
        float u = normal.line, row = Math.min(u * 2.2F, (H * 0.6F) / Math.max(1, g.size() + it.size())), w = Math.min(W - 30, Math.max(360, W * 0.32F)), h = big.line + 34 + (g.size() + it.size()) * (row + 4) + u * 1.9F, x = W / 2F - w / 2, y = H / 2F - h / 2;
        area(0, 0, W, H, null, this::shut);
        area(x, y, w, h, null, () -> {});
        panel(x, y, w, h);
        fitMid("Добыча: " + s(loot, "name"), W / 2F, y + 10, w - 20, GOLD, big, normal);
        float yy = y + big.line + 18;
        for (JsonElement e : g) {
            JsonObject q = e.getAsJsonObject();
            String n = "g" + i(q, "u");
            Runnable take = () -> send("a", "take", "n", n);
            boolean hot = over(x + 10, yy, w - 20, row);
            rect(x + 10, yy, w - 20, row, hot ? 0x80601A1E : 0x60201418);
            area(x + 10, yy, w - 20, row, null, take);
            thing(q, x + 12, yy + 2, row - 4, false, take, null);
            if (hot) tipGear = q;
            fit(s(q, "n"), x + 18 + row, yy + (row - u) / 2 - (power(q).isEmpty() ? 0 : small.line * 0.4F), w - row - 36, RARE[i(q, "r")]);
            if (!power(q).isEmpty()) small.draw(cut(small, power(q), w - row - 36), x + 18 + row, yy + row - small.line - 1, DIM);
            yy += row + 4;
        }
        for (JsonElement e : it) {
            String id = e.getAsString();
            boolean hot = over(x + 10, yy, w - 20, row);
            rect(x + 10, yy, w - 20, row, hot ? 0x80601A1E : 0x60201418);
            Things.icon(id, x + 14, yy + 2, row - 4, 0);
            fit(Story.item(id), x + 18 + row, yy + (row - u) / 2, w - row - 36, TEXT);
            area(x + 10, yy, w - 20, row, Story.item(id) + "|" + Story.str(Story.obj("items", id), "d"), () -> send("a", "take", "n", id));
            yy += row + 4;
        }
        button("Забрать всё", x + 12, yy + 4, w * 0.6F - 16, u * 1.7F, false, "Пробел", () -> send("a", "take", "n", "all"));
        button("Закрыть", x + w * 0.6F + 4, yy + 4, w * 0.4F - 16, u * 1.7F, false, null, this::shut);
    }

    // ---------------------------------------------------------------- the map of the progress

    private static void curve(float x0, float y0, float x1, float y1, int c, float wide) {
        glDisable(GL_TEXTURE_2D);
        glLineWidth(wide);
        glBegin(GL_LINE_STRIP);
        argb(c);
        for (int i = 0; i <= 14; i++) {
            float k = i / 14F, e = k * k * (3 - 2 * k);
            glVertex2f(x0 + (x1 - x0) * k, y0 + (y1 - y0) * e);
        }
        glEnd();
        glEnable(GL_TEXTURE_2D);
    }

    /** All forks of all nights: what was reached is lit and named, the rest is a grey question. */
    private void progress() {
        JsonArray cols = Story.list("cols"), tree = Story.list("tree");
        area(0, 0, W, H, null, () -> {});
        rect(0, 0, W, H, 0xF00A0608);
        int n = cols.size(), seen = 0, all = 0, ends = 0, endAll = 0;
        int[] count = new int[n];
        for (JsonElement e : tree) {
            JsonObject t = e.getAsJsonObject();
            String id = s(t, "id");
            count[i(t, "col")]++;
            boolean y = Progress.SEEN.contains(id);
            all++;
            if (y) seen++;
            if (id.startsWith("end:")) {
                endAll++;
                if (y) ends++;
            }
            for (JsonElement q : t.getAsJsonArray("sub")) {
                all++;
                if (Progress.SEEN.contains(q.getAsJsonArray()
                    .get(0)
                    .getAsString())) seen++;
            }
        }
        big.draw("Ход истории", 20, 10, RED);
        fit("Открыто " + seen + " из " + all + ", концовок " + ends + " из " + endAll, 36 + big.width("Ход истории"), 13, W * 0.5F, TEXT);
        button("Закрыть (P)", W - normal.width("Закрыть (P)") - 44, 8, normal.width("Закрыть (P)") + 26, normal.line * 1.5F, false, null, () -> mapOpen = false);
        java.util.Map<String, Integer> route = new java.util.LinkedHashMap<>();
        if (state.has("route")) for (JsonElement e : state.getAsJsonArray("route")) {
            String[] p = e.getAsString()
                .split("\\|", 2);
            route.put(p[1], Integer.parseInt(p[0]));
        }
        float top = big.line + normal.line + 18, info = Math.max(H * 0.2F, small.line * 5 + normal.line + 24), low = H - info - 10, cw = (W - 24F) / n, bw = cw * 0.87F;
        java.util.Map<String, float[]> at = new java.util.HashMap<>();
        int[] k = new int[n];
        float tall = Math.min(normal.line * 2, (low - top - small.line - 6) / 18 - 3);
        for (int c = 0; c < n; c++) fitMid(cols.get(c)
            .getAsString(), 12 + c * cw + bw / 2, top - normal.line + 4, cw - 8, GOLD, small);
        for (JsonElement e : tree) {
            JsonObject t = e.getAsJsonObject();
            int c = i(t, "col");
            float step = Math.min(tall * 2.1F, (low - top - small.line - 6) / count[c]);
            float y0 = top + small.line + (low - top - small.line - 6 - step * count[c]) / 2;
            at.put(s(t, "id"), new float[] { 12 + c * cw, y0 + k[c]++ * step + (step - tall) / 2 });
        }
        String hot = "";
        for (java.util.Map.Entry<String, float[]> e : at.entrySet()) if (over(e.getValue()[0], e.getValue()[1], bw, tall)) hot = e.getKey();
        if (!hot.isEmpty()) node = hot;
        for (int pass = 0; pass < 2; pass++) for (JsonElement e : tree) { // the bright ways above the dark ones
            JsonObject t = e.getAsJsonObject();
            for (JsonElement q : t.getAsJsonArray("from")) {
                String from = q.getAsString(), to = s(t, "id");
                float[] a = at.get(from), b = at.get(to);
                if (a == null || b == null) continue;
                boolean lit = Progress.SEEN.contains(from) && Progress.SEEN.contains(to), mine = from.equals(node) || to.equals(node);
                if ((lit || mine) != (pass == 1)) continue;
                boolean side = Math.abs(a[0] - b[0]) < 1;
                curve(a[0] + bw, a[1] + tall / 2, side ? b[0] + bw : b[0], b[1] + tall / 2, mine ? 0xFFFFE090 : lit ? 0xC0C06A40 : 0x50504848, mine ? 2.5F : lit ? 2 : 1);
            }
        }
        JsonObject show = null;
        for (JsonElement e : tree) {
            JsonObject t = e.getAsJsonObject();
            String id = s(t, "id");
            boolean y = Progress.SEEN.contains(id), sel = id.equals(node);
            float[] p = at.get(id);
            if (sel) show = t;
            grad(p[0], p[1], bw, tall, y ? 0xFF4A1A1E : 0xFF1C1A1C, y ? 0xFF260C10 : 0xFF121012);
            Gfx.frame(p[0], p[1], bw, tall, sel ? 0xFFFFE090 : route.containsKey(id) ? 0xFF60FF90 : y ? 0xFFB07848 : 0xFF3A3638);
            Icons.draw(y ? s(t, "ic") : "unknown", p[0] + 3, p[1] + 2, tall - 4, y ? 1 : 0.35F);
            String name = y ? s(t, "name") : "???";
            JsonArray sub = t.getAsJsonArray("sub");
            int got = 0;
            for (JsonElement q : sub) if (Progress.SEEN.contains(q.getAsJsonArray()
                .get(0)
                .getAsString())) got++;
            String c = sub.size() > 0 && y ? got + "/" + sub.size() : "";
            float room = bw - tall - 10 - (c.isEmpty() ? 0 : small.width(c) + 4);
            small.draw(cut(small, name, room), p[0] + tall + 2, p[1] + (tall - small.line) / 2, y ? TEXT : 0xFF6A6466);
            if (!c.isEmpty()) small.draw(c, p[0] + bw - small.width(c) - 4, p[1] + (tall - small.line) / 2, got == sub.size() ? 0xFF80E090 : DIM);
            area(p[0], p[1], bw, tall, null, () -> node = id);
        }
        float y = low + 4;
        panel(12, y, W - 24, info - 4);
        if (show == null) {
            normal.mid("Наведите курсор на развилку. Зелёная рамка: путь этой ночи.", W / 2F, y + info / 2 - normal.line, DIM);
            return;
        }
        String id = s(show, "id");
        boolean yes = Progress.SEEN.contains(id);
        float is = info - 40;
        is = Math.min(is, normal.line * 4);
        Icons.draw(yes ? s(show, "ic") : "unknown", 26, y + 12, is, yes ? 1 : 0.35F);
        float tx = 40 + is, tw = W * 0.26F;
        normal.draw(cut(normal, yes ? s(show, "name") : "???", tw), tx, y + 10, yes ? GOLD : DIM);
        float yy = small.text(yes ? s(show, "d") : "???", tx, y + 14 + normal.line, tw, yes ? TEXT : DIM);
        if (route.containsKey(id)) small.draw("Этой ночью: ход " + route.get(id), tx, yy + 2, 0xFF80E090);
        JsonArray sub = show.getAsJsonArray("sub");
        float sx = tx + tw + 20, sw = (W - sx - 26) / 2, line = Math.min(small.line + 6, (info - 24) / Math.max(1, (sub.size() + 1) / 2));
        for (int i = 0; i < sub.size(); i++) {
            JsonArray q = sub.get(i)
                .getAsJsonArray();
            boolean got = Progress.SEEN.contains(q.get(0)
                .getAsString());
            float px = sx + i % 2 * sw, py = y + 12 + i / 2 * line;
            Icons.draw(got ? "disc" : "unknown", px, py, line - 4, got ? 1 : 0.35F);
            small.draw(cut(small, got ? q.get(1)
                .getAsString() : "???", sw - line - 6), px + line + 2, py + (line - 4 - small.line) / 2, got ? TEXT : 0xFF6A6466);
        }
        if (sub.size() == 0 && yes) small.draw("Других развилок здесь нет.", sx, y + 12, DIM);
    }

    private void context() {
        List<String[]> l = new ArrayList<>();
        String head;
        if (about.startsWith("#")) {
            Puppet p = PUPPETS.get(Integer.parseInt(about.substring(1)));
            if (p == null) {
                about = null;
                return;
            }
            head = p.name;
            if (p.down()) {
                if (p.hero < 0) l.add(new String[] { "Обыскать тело", "search" });
                else l.add(new String[] { "Отдать кровь", "raise" });
                if (p.hero < 0 && (p.flags & 64) != 0 && !p.model.equals("deer") && fight() == null) {
                    l.add(new String[] { "Выпить остаток", "feed" });
                    l.add(new String[] { "Спрятать тело", "hide" });
                }
            } else if (p.hero < 0) {
                if (p.side == 2 && !p.model.equals("deer")) l.add(new String[] { "Поговорить", "talk" });
                if ((p.flags & 64) != 0 && p.side == 2 && !p.key.equals("marcus")) l.add(new String[] { "Покормиться", "feed" });
                if (p.side == 2 && !p.down() && p.key.startsWith("civ")) l.add(new String[] { "Прогнать", "away" });
                if (b(me(), "disc")) l.add(new String[] { "Применить Дисциплину", "disc" });
                l.add(new String[] { "Атаковать", "attack" });
            }
            l.add(new String[] { "Осмотреть", "look" });
        } else {
            Scene.Thing t = Stage.shown.thing(about);
            head = t.label;
            switch (t.kind) {
                case "door":
                    l.add(new String[] { "Открыть", "open" });
                    l.add(new String[] { "Взломать (Смекалка)", "pick" });
                    l.add(new String[] { "Выбить (Сила)", "break" });
                    break;
                case "exit":
                    l.add(new String[] { b(me(), "leaving") ? "Остаться" : "Уехать", "leave" });
                    break;
                case "trap":
                    l.add(new String[] { "Обезвредить (Ловкость)", "use" });
                    break;
                default:
                    l.add(new String[] { t.model.equals("watcher") ? "Подойти" : "Обыскать", "use" });
            }
            if (!t.model.equals("watcher")) l.add(new String[] { "Осмотреть", "look" });
        }
        float u = normal.line + 8, w = normal.width(head) + 30;
        for (String[] s : l) w = Math.max(w, normal.width(s[0]) + 44 + normal.line);
        float h = u * (l.size() + 1) + 8, x = Math.min(aboutX, W - w - 4), y = Math.min(aboutY, H - h - 4);
        panel(x, y, w, h);
        normal.draw(head, x + 12, y + 6, GOLD);
        String id = about;
        for (int i = 0; i < l.size(); i++) {
            String[] s = l.get(i);
            float by = y + u * (i + 1) + 2;
            button("", x + 6, by, w - 12, u - 3, false, null, () -> {
                about = null;
                if (s[1].equals("disc")) send("a", "skill", "i", 0, "to", Integer.parseInt(id.substring(1)));
                else send("a", "do", "id", id, "act", s[1]);
                Stage.follow = true;
            });
            String ic = s[1].equals("disc") ? Icons.DISC[Math.max(0, i(me(), "clan"))] : s[1].equals("use") ? s[0].startsWith("Обез") ? "disarm" : "search" : s[1].equals("away") ? "leave" : s[1].equals("hide") ? "vanish" : s[1];
            Icons.draw(ic, x + 10, by + 1, u - 5, 1);
            normal.draw(s[0], x + 16 + u, by + (u - 3 - normal.line) / 2, over(x + 6, by, w - 12, u - 3) ? 0xFFFFF0D8 : TEXT);
        }
    }

    private void dialogue() {
        JsonArray o = dialog.getAsJsonArray("o"), ic = dialog.has("ic") ? dialog.getAsJsonArray("ic") : new JsonArray();
        String who = s(dialog, "who");
        Puppet a = PUPPETS.get(i(dialog, "actor"));
        boolean face = a != null && !who.isEmpty();
        Type f = normal;
        float w, x, u, p, tw, body, h;
        List<String> text;
        List<List<String>> opts;
        for (;;) {
            w = Math.min(Math.max(W * 0.56F, Math.min(W - 40, 480)), 900);
            if (f == small) w = Math.min(W - 40, w * 1.35F);
            x = W / 2F - w / 2;
            u = f.line;
            p = H * (f == small ? 0.1F : 0.13F);
            tw = w - 32 - (face ? p + 14 : 0);
            text = f.wrap(s(dialog, "t"), tw);
            body = Math.max(face ? p : 0, (who.isEmpty() ? 0 : big.line) + text.size() * u);
            h = body + 40;
            opts = new ArrayList<>();
            for (JsonElement e : o) {
                List<String> q = f.wrap(opts.size() + 1 + ". " + e.getAsString(), w - 54 - u);
                opts.add(q);
                h += q.size() * u + 9;
            }
            if (h < H * 0.86F || f == small) break;
            f = small;
        }
        float y = Math.max(8, H - h - 24);
        area(0, 0, W, H, null, () -> {});
        panel(x, y, w, h);
        float tx = x + 16, yy = y + 14;
        if (face) {
            portrait(a.model, x + 16, y + 14, p, 0xFF8A5A50, a.down());
            tx += p + 14;
        }
        if (!who.isEmpty()) {
            Type t = font(who, tw, big, normal);
            t.draw(cut(t, who, tw), tx, yy, GOLD);
            yy += big.line;
        }
        for (String l : text) {
            f.draw(l, tx, yy, TEXT);
            yy += u;
        }
        yy = y + 26 + body;
        for (int i = 0; i < opts.size(); i++) {
            int n = i;
            float hh = opts.get(i)
                .size() * u + 6;
            boolean hot = over(x + 12, yy, w - 24, hh);
            rect(x + 12, yy, w - 24, hh, hot ? 0xB0601A1E : 0x60201418);
            String first = opts.get(i)
                .get(0), id = i < ic.size() ? ic.get(i)
                    .getAsString() : "";
            int col = first.contains("[Доминирование]") ? 0xFF90B0FF : first.contains("[Прорицание]") ? 0xFFD090FF : first.contains("[Бруха]") ? 0xFFFF9070 : first.contains("[Гангрел]") ? 0xFFE0D060 : TEXT;
            if (id.isEmpty()) id = first.contains("[Доминирование]") ? "dominate" : first.contains("[Прорицание]") ? "auspex" : first.contains("[Бруха]") ? "crush" : first.contains("[Гангрел]") ? "leap" : first.contains("[Малкавиан]") ? "madness" : i == opts.size() - 1 ? "leave" : "talk";
            Icons.draw(id, x + 16, yy + 2, u + 2, hot ? 1 : 0.9F);
            float ly = yy + 3;
            for (String l : opts.get(i)) {
                f.draw(l, x + 24 + u, ly, hot ? 0xFFFFF0D8 : col);
                ly += u;
            }
            area(x + 12, yy, w - 24, hh, null, () -> send("a", "choose", "n", n));
            yy += hh + 3;
        }
    }

    /** Dice fall one by one; the red ones belong to the Hunger. */
    private void dice() {
        float a = now - diceAt;
        if (dice == null || a > 3.6F) return;
        JsonArray d = dice.getAsJsonArray("d");
        int red = i(dice, "red");
        float s = Math.min(H * 0.05F, W * 0.5F / Math.max(1, d.size()) - 5), w = Math.max(Math.max(d.size() * (s + 5) + 24, normal.width("Провал: 10 из 10") + 24), Math.min(W * 0.6F, normal.width(s(dice, "who") + ": " + s(dice, "l")) + 30)), x = W / 2F - w / 2, y = H * 0.2F;
        panel(x, y, w, s + normal.line * 2 + 26);
        fitMid(s(dice, "who") + ": " + s(dice, "l"), W / 2F, y + 6, w - 20, GOLD, normal);
        float px = W / 2F - d.size() * (s + 5) / 2;
        for (int i = 0; i < d.size(); i++) {
            boolean rolling = a < 0.5F + i * 0.07F;
            int v = rolling ? 1 + ((int) (now * 24) * 7 + i * 3) % 10 : d.get(i)
                .getAsInt();
            float yy = y + normal.line + 12 - (rolling ? Math.abs((float) Math.sin(now * 16 + i)) * 12 : 0);
            boolean bad = !rolling && i < red && v == 1;
            int c = i < red ? 0xFF8A1018 : 0xFF1C1A22;
            grad(px, yy, s, s, bad ? 0xFFFF3020 : c, 0xFF08060A);
            Gfx.frame(px, yy, s, s, !rolling && v >= 6 ? GOLD : 0xFF5A5050);
            (big.width("10") > s - 2 ? small : big).mid(String.valueOf(v), px + s / 2, yy + (s - (big.width("10") > s - 2 ? small : big).line) / 2, !rolling && v >= 6 ? 0xFFFFE8A0 : 0xFFB0A8A4);
            px += s + 5;
        }
        if (a > 0.6F + d.size() * 0.07F) {
            boolean won = i(dice, "ok") >= i(dice, "need");
            normal.mid(b(dice, "beast") ? "Звериный провал!" : (b(dice, "messy") ? "Кровавый триумф" : won && b(dice, "crit") ? "Критический успех" : won ? "Успех" : "Провал") + ": " + i(dice, "ok") + " из " + i(dice, "need"), W / 2F, y + s + normal.line + 18, b(dice, "beast") ? 0xFFFF4030 : won ? 0xFF80D080 : 0xFFC08080);
        }
    }

    /** Where the words of the storyteller begin, the notes stay above them. */
    private float spoken;

    private void subtitles() {
        Audio.Speech s = Audio.gm;
        spoken = H;
        if (s == null || s.over() || s.age() < 0 || dialog != null || ending != null) return;
        // long speeches are cut into sentences that follow the voice
        List<String> l = normal.wrap(s.text, Math.min(W * 0.5F, 860));
        int page = 3, pages = (l.size() + page - 1) / page, at = Math.min(pages - 1, (int) (s.age() / Math.max(0.1F, s.length) * pages));
        l = l.subList(at * page, Math.min(l.size(), at * page + page));
        float w = 0, y = H * 0.7F;
        if (!Stage.table()) y = Math.min(y, H - slot() - small.line - 66 - normal.line * (2 + l.size()));
        spoken = y - 8;
        for (String q : l) w = Math.max(w, normal.width(q));
        grad(W / 2F - w / 2 - 26, y - 8, w + 52, l.size() * normal.line + 16, 0xC0080408, 0xC0140808);
        for (String q : l) {
            normal.mid(q, W / 2F, y, 0xFFF0D8B8);
            y += normal.line;
        }
    }

    private void log() {
        float w = Math.min(W * 0.27F, 420), y = H - 22, x = W - w - 18;
        if (typing) {
            rect(x, y - small.line, w, small.line + 6, 0xE0101820);
            String c = chat.toString();
            while (small.width("> " + c + "_") > w - 12) c = c.substring(1);
            small.draw("> " + c + (now % 1 < 0.5 ? "_" : ""), x + 6, y - small.line + 2, 0xFFB0E0FF);
        } else if (Stage.table()) small.draw("Enter: чат   L: журнал", x, y - small.line + 4, 0xFF5E5654);
        y -= small.line + 8;
        if ((dialog != null || ending != null) && !logOpen) return;
        if (!Stage.table() && !logOpen) y -= slot() + small.line + 20; // above the skills
        if (logOpen) panel(x - 8, H * 0.3F - 8, w + 16, y - H * 0.3F + 12);
        float top = logOpen ? H * 0.3F : H * 0.66F;
        for (int i = LOG.size() - 1; i >= 0 && y > top; i--) {
            Line q = LOG.get(i);
            float age = now - q.at;
            if (!logOpen && !typing && age > 9) break;
            List<String> t = small.wrap(q.text, w);
            if (!logOpen && (t.size() > 3 || q.color == 0xFFD09070)) continue;
            y -= t.size() * small.line;
            if (y < top) break;
            for (int k = 0; k < t.size(); k++) small.draw(t.get(k), x, y + k * small.line, q.color);
        }
    }

    /** A scene that plays by itself. */
    private boolean film() {
        return state != null && ending == null && !Stage.table() && !Stage.flying() && b(state, "staged");
    }

    /** Two black stripes and what is being said, nothing else. */
    private void reel() {
        float h = Math.max(H * 0.12F, normal.line * 2 + 16);
        rect(0, 0, W, h, 0xFF000000);
        rect(0, H - h, W, h, 0xFF000000);
        float y = H - h + 8;
        for (int i = Math.max(0, LOG.size() - 2); i < LOG.size(); i++) {
            Line q = LOG.get(i);
            float a = now - q.at, life = 3 + q.text.length() * 0.035F;
            if (a > life) continue;
            int alpha = Math.max(8, (int) (Math.min(1, Math.min(a * 4, (life - a) * 2)) * 255)) << 24;
            for (String s : normal.wrap(q.text, W * 0.9F)) {
                normal.mid(s, W / 2F, y, alpha | q.color & 0xFFFFFF);
                y += normal.line;
            }
        }
    }

    private void banners() {
        float y = H * 0.36F, all = 0;
        for (Line q : NOTES) if (now - q.at <= 2.5F + q.text.length() * 0.05F) all += normal.wrap(q.text, W * 0.42F)
            .size() * normal.line + 12;
        y = Math.max(H * 0.14F, Math.min(y, spoken - all));
        for (Line q : NOTES) {
            float a = now - q.at, life = 2.5F + q.text.length() * 0.05F;
            if (a > life) continue;
            List<String> l = normal.wrap(q.text, W * 0.42F);
            float w = 0;
            for (String s : l) w = Math.max(w, normal.width(s));
            int alpha = (int) (Math.min(1, (life - a) * 2) * 210);
            rect(W / 2F - w / 2 - 14, y - 4, w + 28, l.size() * normal.line + 8, alpha << 24 | 0x0C0608);
            for (String s : l) {
                normal.mid(s, W / 2F, y, Math.max(8, alpha) << 24 | 0xF0DCB0);
                y += normal.line;
            }
            y += 12;
        }
        float a = now - turnAt;
        if (a < 3 && !Stage.table()) title.mid("Ход " + i(state, "turn"), W / 2F, H * 0.26F, (int) (Math.min(1, 3 - a) * 255) << 24 | 0xC83232);
        a = now - cardAt;
        if (a < 4.5F) { // the card of the event turns over
            float k = Math.min(1, a * 2), h = H * 0.42F, w = h * 0.64F * k, x = W / 2F - w / 2, yy = H * 0.12F;
            panel(x, yy, w, h);
            if (k > 0.9F) {
                small.mid("Событие", W / 2F, yy + 14, DIM);
                float ty = yy + h * 0.4F;
                Type t = big;
                for (String s : big.wrap(card, w - 24)) if (big.width(s) > w - 20) t = normal;
                for (String s : t.wrap(card, w - 24)) {
                    t.mid(s, W / 2F, ty, RED);
                    ty += t.line;
                }
                for (int i = 0; i < 5; i++) rect(W / 2F - 30 + i * 13, yy + h - 30, 8, 8, 0xFF8E1A1A);
            }
        }
        a = now - pulseAt;
        if (a < 1.6F) { // the walls contract
            int v = (int) (Math.sin(Math.min(1, a / 1.6F) * Math.PI) * 150) << 24;
            grad(0, 0, W, H * 0.3F, v | 0x700810, 0x700810);
            grad(0, H * 0.7F, W, H * 0.3F, 0x700810, v | 0x700810);
        }
        spoils();
        result();
        if (secret != null && now - secretAt < 10 && !inFight() && dialog == null) {
            float w = Math.min(W * 0.36F, 560), x = W / 2F - w / 2;
            List<String> l = normal.wrap(secret, w - 40);
            float h = l.size() * normal.line + big.line + small.line + 44, yy = H * 0.2F;
            panel(x, yy, w, h);
            big.mid("Тайная цель", W / 2F, yy + 12, RED);
            float ty = yy + 20 + big.line;
            for (String s : l) {
                normal.mid(s, W / 2F, ty, TEXT);
                ty += normal.line;
            }
            small.mid("Об этом знаете только вы. Щелчок: закрыть.", W / 2F, ty + 8, DIM);
            area(x, yy, w, h, null, () -> secretAt = -99);
        }
    }

    /** What a won fight has given. */
    private void spoils() {
        float a = now - spoilsAt;
        if (spoils == null || a < 1 || a > 8 || dialog != null || ending != null || inFight()) return;
        boolean up = b(spoils, "up");
        List<String[]> l = new ArrayList<>();
        l.add(new String[] { "xp", "Опыт крови +" + i(spoils, "xp") });
        if (b(spoils, "fed")) l.add(new String[] { "blood", "Голод -1" });
        if (i(spoils, "bodies") > 0) l.add(new String[] { "bag", "Тел с добычей: " + i(spoils, "bodies") + ". Осмотрите их" });
        if (b(spoils, "hush")) l.add(new String[] { "sneak", "Следы заметены: Маскарад -1" });
        if (up) l.add(new String[] { "disc", "Ступень крови " + i(spoils, "level") + ": вас ждёт дар" });
        float u = normal.line + 6, w = big.width("Победа") + 40;
        for (String[] s : l) w = Math.max(w, normal.width(s[1]) + u + 44);
        w = Math.min(w, W * 0.6F);
        float h = big.line + 22 + l.size() * u, x = W / 2F - w / 2, y = Math.min(H * 0.2F, H * 0.42F - h / 2);
        panel(x, y, w, h);
        big.mid("Победа", W / 2F, y + 8, GOLD);
        for (int i = 0; i < l.size(); i++) {
            float k = Math.max(0, Math.min(1, (a - 1 - i * 0.2F) * 4)), yy = y + 14 + big.line + i * u;
            if (k <= 0) continue;
            Icons.draw(l.get(i)[0], x + 14 + (1 - k) * 20, yy, u - 2, k);
            fit(l.get(i)[1], x + 22 + u, yy + 2, w - u - 34, l.get(i)[0].equals("disc") ? 0xFFFFD070 : TEXT);
        }
        area(x, y, w, h, null, () -> spoilsAt = -99);
    }

    /** What the common decision has brought. */
    private void result() {
        float a = now - resultAt;
        if (result == null || a < 1.2F || a > 13 || dialog != null || ending != null || bagOpen || mapOpen || asking) return;
        JsonArray l = result.getAsJsonArray("l");
        float u = normal.line + 6, w = Math.min(W * 0.5F, Math.max(360, W * 0.36F));
        List<String> t = normal.wrap(s(result, "t"), w - 40);
        List<Object[]> rows = new ArrayList<>();
        float h = big.line + 24 + t.size() * normal.line + 10;
        for (JsonElement e : l) {
            String[] q = e.getAsString()
                .split("\\|", 2);
            List<String> d = normal.wrap(q[1], w - u - 40);
            rows.add(new Object[] { q[0], d });
            h += d.size() * normal.line + 6;
        }
        float x = W / 2F - w / 2, y = Math.max(10, H * 0.36F - h / 2);
        panel(x, y, w, h);
        big.mid("Решение принято", W / 2F, y + 8, GOLD);
        float yy = y + 12 + big.line;
        for (String q : t) {
            normal.mid(q, W / 2F, yy, DIM);
            yy += normal.line;
        }
        yy += 10;
        for (int i = 0; i < rows.size(); i++) {
            float k = Math.max(0, Math.min(1, (a - 1.5F - i * 0.35F) * 3));
            @SuppressWarnings("unchecked")
            List<String> d = (List<String>) rows.get(i)[1];
            if (k > 0) {
                Icons.draw((String) rows.get(i)[0], x + 14 + (1 - k) * 20, yy - 1, normal.line + 2, k);
                for (int n = 0; n < d.size(); n++) normal.draw(d.get(n), x + 24 + u, yy + n * normal.line, TEXT);
            }
            yy += d.size() * normal.line + 6;
        }
        area(x, y, w, h, null, () -> resultAt = -99);
    }

    private void ending() {
        rect(0, 0, W, H, 0x80000000);
        float w = Math.min(W * 0.62F, 980), x = W / 2F - w / 2, y = H * 0.07F;
        fitMid(s(ending, "title"), W / 2F, y, W - 30, RED, title, big);
        y += title.line + 6;
        y = normal.text(s(ending, "t"), x, y, w, 0xFFF0D8B8) + 14;
        rect(x, y, w, 1, 0xFF8E1A1A);
        y += 12;
        String sum = "Истинный заказчик: " + s(ending, "patron") + ". Улик найдено: " + i(ending, "clues") + ". Маскарад: " + i(ending, "masq") + " из 10. Убито: " + i(ending, "kills") + ", пощажено: " + i(ending, "spared") + ".";
        float end = H * 0.88F - 8 - small.line * small.wrap(sum, w)
            .size(), all = 0;
        for (JsonElement e : ending.getAsJsonArray("epilogue")) all += small.wrap("• " + e.getAsString(), w)
            .size() * small.line + 4;
        boolean two = all > end - y; // two columns when one is too short
        float cw = two ? (W * 0.92F - 20) / 2 : w, cx = two ? W * 0.04F : x, top = y, low = y;
        for (JsonElement e : ending.getAsJsonArray("epilogue")) {
            float eh = small.wrap("• " + e.getAsString(), cw)
                .size() * small.line + 4;
            if (two && y + eh > end && cx < W / 2F) {
                cx += cw + 20;
                y = top;
            }
            if (y + eh <= end + 4) y = small.text("• " + e.getAsString(), cx, y, cw, TEXT) + 4;
            low = Math.max(low, y);
        }
        small.text(sum, x, Math.min(low + 6, end), w, GOLD);
        boolean ok = b(me(), "leaving");
        button(ok ? "Ждём остальных..." : "Вернуться в свой мир", W / 2F - W * 0.12F, H * 0.88F, W * 0.24F, normal.line * 1.9F, ok, null, () -> send("a", "home"));
        button("История (P)", W / 2F + W * 0.13F, H * 0.88F, W * 0.13F, normal.line * 1.9F, false, "Ход истории|Что открыла эта ночь и что ещё скрыто.", () -> mapOpen = true);
    }

    private void menu() {
        area(0, 0, W, H, null, () -> menu = false);
        rect(0, 0, W, H, 0xA0000000);
        float w = Math.max(300, W * 0.24F), u = normal.line * 1.9F, h = u * 5 + big.line + 50, x = W / 2F - w / 2, y = H / 2F - h / 2;
        panel(x, y, w, h);
        area(x, y, w, h, null, () -> {});
        fitMid("Пауза только для вас", W / 2F, y + 14, w - 20, GOLD, big, normal);
        float yy = y + big.line + 26;
        button("Вернуться к игре", x + 20, yy, w - 40, u - 6, false, null, () -> menu = false);
        float v = MC.gameSettings.getSoundLevel(net.minecraft.client.audio.SoundCategory.MASTER);
        button("Громкость: " + Math.round(v * 100) + "%", x + 20, yy + u, w - 40, u - 6, false, "Щелчок меняет по кругу", () -> {
            float n = v >= 0.99F ? 0 : Math.min(1, Math.round((v + 0.2F) * 5) / 5F);
            MC.gameSettings.setSoundLevel(net.minecraft.client.audio.SoundCategory.MASTER, n);
            MC.gameSettings.saveOptions();
        });
        button(Wod.voiceName(), x + 20, yy + u * 2, w - 40, u - 6, false, null, () -> {
            com.larper.wod.Wod.voice = !com.larper.wod.Wod.voice;
            Audio.stop();
            Audio.start();
        });
        button("Ход истории (P)", x + 20, yy + u * 3, w - 40, u - 6, false, null, () -> {
            menu = false;
            mapOpen = true;
        });
        button(home ? "Точно уйти? Назад пути нет" : "Встать из-за стола (домой)", x + 20, yy + u * 4, w - 40, u - 6, home, "Вы вернётесь в свой мир туда, где стояли. Остальные доиграют без вас.", () -> {
            if (home) quit();
            else home = true;
        });
    }

    private static final class Wod {

        static String voiceName() {
            return "Голос Рассказчика: " + (com.larper.wod.Wod.voice ? Audio.voiceState.equals("none") ? "нет в системе" : "вкл" : "выкл");
        }
    }
}
