package com.larper.wod.game;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

/**
 * What the rules know about anybody, player or not: a faction, a clan, a level, skills, powers and things. Everything in it comes from story.json,
 * and no name of a clan or a faction is written here; how to add one is told in WOD.md.
 */
public class Sheet {

    /** All clans, those a player may choose first; ids, names and own traits (strength, dexterity, charisma, wits). */
    public static final String[] CLANS, CLAN_NAMES;
    public static final int[][] STATS;
    /** How many of them stand on the first page. */
    public static final int PLAY;
    public static final String[] STAT_NAMES = { "Сила", "Ловкость", "Харизма", "Смекалка" };
    static final String[] STAT_IDS = { "str", "dex", "cha", "wit" };

    static {
        JsonArray l = Story.list("clans");
        CLANS = new String[l.size()];
        CLAN_NAMES = new String[l.size()];
        STATS = new int[l.size()][];
        int play = 0;
        for (int i = 0; i < l.size(); i++) {
            JsonObject c = l.get(i)
                .getAsJsonObject();
            CLANS[i] = Story.str(c, "id");
            CLAN_NAMES[i] = Story.str(c, "n");
            STATS[i] = four(c.getAsJsonArray("st"));
            if (c.has("play")) play++;
        }
        PLAY = play;
    }

    /** Dice that all the things together may add to one check. */
    static final int THINGS = 2;
    /** A trait of one's own and a skill end here. */
    public static final int TOP = 5;
    /** A turn of a fight; outside of it a minute goes by instead. */
    static final int TURN = 1200;
    /** The most powers of his kind that a foe carries into a fight, beside what the things give. */
    static final int BODY = 12;

    public String faction = "kindred";
    public int clan = -1, level = 1, hunger = 1;
    /** Health before Strength, gifts and things; skin that turns a blow; damage of the bare hand beside the first point. */
    int body = BODY, hide, hit;
    /** Own traits where there is no clan to give them, or null. */
    int[] base;
    /** Health that the gifts of the blood have added, and how many of them there were: dots of Stamina above the first two. */
    public int vigor, sta;
    public final int[] extra = new int[4];
    /** Points in shooting, weapons, claws, stealth and will. */
    public final int[] prof = new int[5];
    /** Powers learned beyond those everybody of the clan has; what the faction has taught; what belongs to this one alone. */
    public final List<String> arts = new ArrayList<>(), kit = new ArrayList<>(), own = new ArrayList<>();
    public final Gear[] worn = new Gear[Gear.SLOTS];
    /** What works on him, and what has to rest, in ticks that are left. */
    final Map<String, Integer> buffs = new LinkedHashMap<>(), cool = new HashMap<>();
    /** The body in the place, or null at the table. */
    public Actor actor;
    /** Checks of the Hunger stood in a row, turns under a cursed thing, blood lost with a deep wound in this fight. */
    int stood, thirst;
    boolean bled;
    /** How a party of many makes him tougher. */
    double swell = 1;

    static int[] four(JsonArray a) {
        int[] v = new int[4];
        for (int i = 0; i < 4; i++) v[i] = a.get(i)
            .getAsInt();
        return v;
    }

    // ---------------------------------------------------------------- where he comes from

    static JsonObject clan(int i) {
        return Story.list("clans")
            .get(i)
            .getAsJsonObject();
    }

    static int clan(String id) {
        for (int i = 0; i < CLANS.length; i++) if (CLANS[i].equals(id)) return i;
        throw new IllegalArgumentException("No clan " + id);
    }

    JsonObject faction() {
        JsonObject f = Story.obj("factions", faction);
        if (f == null) throw new IllegalStateException("No faction " + faction);
        return f;
    }

    boolean is(String mark) {
        return faction().has(mark);
    }

    /** Lives on blood: he has Hunger, wakes the Blood and carries a Beast. */
    public boolean vitae() {
        return is("vitae");
    }

    /** A mark of the clan, 0 when there is none. */
    int mark(String k) {
        return clan < 0 ? 0 : Gear.num(clan(clan), k, 0);
    }

    String bane() {
        return clan < 0 ? "" : Story.str(clan(clan), "bane");
    }

    /**
     * Reads a creature of the story: f faction, c clans (one of them is taken), lv level, st traits, body, hide, hit, prof, like (powers he learns first), own (only his), hunger.
     * More steps of the night grow him in the same way as a player grows.
     */
    void read(JsonObject c, Random r, int more) {
        faction = c.has("f") ? Story.str(c, "f") : "mortal";
        String[] l = Story.str(c, "c")
            .split(" ");
        clan = l[0].isEmpty() ? -1 : clan(l[r.nextInt(l.length)]);
        base = c.has("st") ? four(c.getAsJsonArray("st")) : null;
        body = Gear.num(c, "body", 4);
        hide = Gear.num(c, "hide", 0);
        hit = Gear.num(c, "hit", 0);
        boolean chief = c.has("chief");
        JsonArray p = c.has("prof") ? c.getAsJsonArray("prof") : faction().getAsJsonArray("prof");
        for (int i = 0; i < 5; i++) prof[i] = p.get(i)
            .getAsInt() + (chief ? 2 : 0);
        hunger = !vitae() ? 0 : c.has("hunger") ? Gear.num(c, "hunger", 1) : 1 + r.nextInt(2);
        for (String q : Story.str(c, "own")
            .split(" ")) if (!q.isEmpty()) own.add(q);
        level = 1;
        List<String> like = java.util.Arrays.asList(Story.str(c, "like")
            .split(" "));
        if (vitae() && clan >= 0) first();
        else if (is("ghoul") && clan >= 0) { // one power of the first level
            List<String> all = can(1);
            if (!all.isEmpty()) arts.add(all.get(r.nextInt(all.size())));
        }
        for (int i = Gear.num(c, "lv", 1) - 1 + more; i > 0; i--) step(r, like);
        List<String> all = new ArrayList<>();
        for (JsonElement e : faction().getAsJsonArray("kit")) if (e.getAsJsonArray()
            .get(0)
            .getAsInt() <= level) all.add(
                e.getAsJsonArray()
                    .get(1)
                    .getAsString());
        Collections.shuffle(all, r);
        int keep = Gear.num(c, "keep", Gear.num(faction(), "keep", 1));
        kit.addAll(all.subList(0, Math.min(keep, all.size())));
    }

    /** What the way of fighting gives on the first evening. */
    void first() {
        int way = 0;
        for (int i = 1; i < 5; i++) if (prof[i] > prof[way]) way = i;
        String a = clan(clan).getAsJsonArray("first")
            .get(way)
            .getAsString();
        if (!has(clan(clan).getAsJsonArray("born"), a) && !arts.contains(a)) arts.add(a);
    }

    /** One step of the blood without a player: a power he can learn, then flesh, then the hand. The same gifts a player chooses from. */
    private void step(Random r, List<String> like) {
        level++;
        String art = null;
        for (String q : like) if (art == null && !q.isEmpty() && learns(q)) art = q;
        if (art == null && level % 3 == 2) {
            List<String> all = can(level + 1);
            if (!all.isEmpty()) art = all.get(r.nextInt(all.size()));
        }
        if (art != null) take(art);
        else if (level % 3 == 1) take(new String[] { "guns", "melee", "brawl" }[r.nextInt(3)]);
        else take("hp");
    }

    static final List<String> PROF = java.util.Arrays.asList("guns", "melee", "brawl", "stealth", "will");

    /** A gift of the blood; false when there is no such one for him. */
    boolean take(String what) {
        int s = java.util.Arrays.asList(STAT_IDS)
            .indexOf(what);
        if (s >= 0) extra[s] += own(s) < TOP ? 1 : 0;
        else if (PROF.contains(what)) prof[PROF.indexOf(what)] = Math.min(TOP, prof[PROF.indexOf(what)] + 1);
        else if (what.equals("hp")) {
            vigor += Gear.num(Story.ROOT.getAsJsonObject("steps"), "hp", 5);
            sta++;
        }
        else if (learns(what)) arts.add(what);
        else return false;
        return true;
    }

    /** Dots that stand in the sheet now: a trait, Stamina or a skill; -1 for anything else. */
    public int dots(String what) {
        int s = java.util.Arrays.asList(STAT_IDS)
            .indexOf(what);
        return s >= 0 ? own(s) : what.equals("hp") ? 2 + sta : PROF.contains(what) ? prof[PROF.indexOf(what)] : -1;
    }

    /** The step of the blood that allows one more dot, or one more power; 99 when there is nothing more to learn. */
    public int ask(String what) {
        int n = dots(what);
        if (n < 0) return !vitae() || !ours(clan, what) || knows(what) ? 99 : Math.max(1, Gear.num(Story.obj("moves", what), "lv", 9) - 1);
        JsonArray up = Story.ROOT.getAsJsonObject("dots")
            .getAsJsonObject(PROF.contains(what) ? "skill" : "trait")
            .getAsJsonArray("up");
        return n >= up.size() ? 99 : up.get(n)
            .getAsInt();
    }

    /** Everything of his clan that he has not learned, the nearest first. */
    List<String> ahead() {
        List<String> l = can(9);
        l.sort((a, b) -> ask(a) - ask(b));
        return l;
    }

    // ---------------------------------------------------------------- Disciplines

    private static boolean has(JsonArray a, String k) {
        for (JsonElement e : a) if (e.getAsString()
            .equals(k)) return true;
        return false;
    }

    /** What everybody of the clan can do. A ghoul has only what he was given. */
    public String born(int i) {
        return clan < 0 || !vitae() ? ""
            : clan(clan).getAsJsonArray("born")
                .get(i)
                .getAsString();
    }

    private boolean knows(String art) {
        return arts.contains(art) || kit.contains(art) || own.contains(art) || art.equals(born(0)) || art.equals(born(1));
    }

    /** Whether a move belongs to the Disciplines of this clan, both of them where two are needed. */
    public static boolean ours(int clan, String art) {
        JsonObject v = Story.obj("moves", art);
        if (clan < 0 || v == null || !v.has("lv") || v.has("kit")) return false;
        JsonArray l = clan(clan).getAsJsonArray("arts");
        return has(l, Story.str(v, "art")) && (!v.has("am") || has(l, Story.str(v, "am")));
    }

    /** What the blood of the clan can still be taught on this step: a power one level above the step at most. */
    public boolean learns(String art) {
        return vitae() && ours(clan, art) && !knows(art) && Gear.num(Story.obj("moves", art), "lv", 9) <= level + 1;
    }

    private List<String> can(int lv) {
        List<String> l = new ArrayList<>();
        for (Map.Entry<String, JsonElement> e : Story.ROOT.getAsJsonObject("moves")
            .entrySet()) if (ours(clan, e.getKey()) && !knows(e.getKey()) && Gear.num(
                e.getValue()
                    .getAsJsonObject(),
                "lv",
                9) <= lv) l.add(e.getKey());
        return l;
    }

    public boolean learns() {
        return vitae() && !can(level + 1).isEmpty();
    }

    /** Works by itself and is never called. */
    static boolean passive(String move) {
        return Story.str(Story.obj("moves", move), "c")
            .equals("p");
    }

    /** Everything he can do in a fight beside a plain blow: the clan, the way of fighting, what he has learned, what the things can do. */
    public List<String> moves() {
        List<String> l = new ArrayList<>();
        for (int i = 0; i < 2; i++) if (!born(i).isEmpty() && !passive(born(i))) l.add(born(i));
        l.addAll(more());
        return l;
    }

    /** The same without the two that everybody of the clan has. */
    public List<String> more() {
        List<String> l = new ArrayList<>();
        if (style() >= 0) l.add(Story.str(Story.list("prof")
            .get(style())
            .getAsJsonObject(), "do"));
        for (List<String> q : java.util.Arrays.asList(arts, kit, own)) for (String m : q) if (!passive(m) && !l.contains(m) && !m.equals(born(0)) && !m.equals(born(1))) l.add(m);
        if (worn[0] != null && worn[1] != null) l.add(worn[0].slot != worn[1].slot ? "close" : worn[0].slot == Gear.RANGED ? "akimbo" : "twin");
        for (Gear g : worn) if (g != null) for (String m : g.moves()) if (!l.contains(m) && !m.equals(born(0)) && !m.equals(born(1))) l.add(m);
        return l;
    }

    /** What an old eye sees: Disciplines, rites and natures, but not the tricks of the hands. */
    String powers() {
        StringBuilder b = new StringBuilder();
        for (String m : moves()) if (Story.obj("moves", m)
            .has("art")) b.append(b.length() > 0 ? " " : "")
                .append(m);
        return b.toString();
    }

    // ---------------------------------------------------------------- numbers

    /** Without the things. */
    int own(int i) {
        int[] b = base != null ? base : clan < 0 ? null : STATS[clan];
        return b == null ? 2 : b[i] + extra[i];
    }

    public int stat(int i) {
        return clan < 0 && base == null ? 2 : own(i) + Math.min(THINGS, bonus(STAT_IDS[i]));
    }

    /** Dice of a skill: the first, the third and the fifth point; the second gives the style, the fourth makes a master. */
    public int dice(int skill) {
        return (prof[skill] + 1) / 2;
    }

    /** What the things still add beside their share in the trait. */
    int help(int stat, int more) {
        return more < 0 ? more : Math.min(more, Math.max(0, THINGS - bonus(STAT_IDS[stat])));
    }

    /** What the things and the powers that are always at work add. */
    public int bonus(String affix) {
        int n = 0;
        for (Gear g : worn) if (g != null) n += g.get(affix);
        for (int i = 0; i < 2; i++) n += give(born(i), affix);
        for (String m : arts) n += give(m, affix);
        return n;
    }

    private static int give(String move, String affix) {
        JsonObject v = move.isEmpty() ? null : Story.obj("moves", move);
        return v == null || !v.has("give") ? 0 : Gear.num(v.getAsJsonObject("give"), affix, 0);
    }

    /** The weapon of a kind, from either hand. */
    Gear melee() {
        return hand(Gear.MELEE);
    }

    Gear ranged() {
        return hand(Gear.RANGED);
    }

    private Gear hand(int kind) {
        for (int i = 0; i < 2; i++) if (worn[i] != null && worn[i].slot == kind) return worn[i];
        return null;
    }

    /** Only a hero has to grow up to a thing: whoever comes with it into the story has done so. */
    boolean grows() {
        return false;
    }

    JsonObject fit(Gear g, Gear other) {
        return Gear.fit(g.base, clan, own(0), prof, other == null || other == g ? "" : other.base, g.both || must(g), grows() ? g.rare : 0, level, g.get("light"));
    }

    /** Too heavy for one hand. */
    boolean must(Gear g) {
        return Gear.grip(g.base) && own(0) < Gear.heavy(g.base) - g.get("light");
    }

    /** Dice the clan adds to a way of fighting: near, far or fist. */
    int gift(Gear held, boolean shot) {
        if (clan < 0) return 0;
        JsonObject t = clan(clan);
        if (shot && held != null && t.has("nogun") && (held.base.equals("crossbow") || held.base.equals("rifle"))) return 0;
        return Gear.num(t, shot ? "far" : held == null || Gear.skill(held.base) == 2 ? "fist" : "near", 0);
    }

    boolean master(int skill) {
        return prof[skill] >= 4;
    }

    int suits(Gear g) {
        return g == null ? 0
            : fit(g, null).get("n")
                .getAsInt();
    }

    /** Clothes and charms that suit make tougher, those that do not weigh down. */
    int ease() {
        int n = 0;
        for (int i = 2; i < worn.length; i++) n += suits(worn[i]);
        return Math.min(4, n);
    }

    /** A part of the common measure of health. */
    double flesh() {
        return 1;
    }

    public int max() {
        return Math.max(3, (int) Math.round(((body + mark("hp") + stat(0) * 2) * flesh() + vigor + Math.min(12, bonus("hp")) + 2 * ease()) * swell));
    }

    /** Damage of a blow and of a shot before the dice, the same sum for everybody. Claws and fists need no weapon. */
    int blow(Gear m) {
        return Math.max(0, 1 + mark("hit") + hit + (m == null ? 0 : m.power()) + (master(2) && (m == null || Gear.skill(m.base) == 2) ? 1 : 0));
    }

    int shot() {
        Gear g = ranged();
        return (g == null ? 1 : g.power()) + Math.max(0, hit) + (master(0) ? 1 : 0);
    }

    int armor() {
        int n = hide + bonus("armor");
        for (Gear g : worn) if (g != null) n += g.armor;
        return Math.min(Session.ARMOR, n);
    }

    /** Puts a thing on where there is room for it; whoever carries a weapon has learned to hold it. */
    boolean wear(Gear g) {
        int at = g.slot < 2 ? worn[0] == null ? 0 : 1 : g.slot;
        if (worn[at] != null || g.slot < 2 && at == 1 && (worn[0].full() || g.full())) return false;
        worn[at] = g;
        if (g.slot < 2) {
            JsonObject b = Story.obj("gear", g.base);
            int p = Gear.num(b, "p", 1);
            prof[p] = Math.max(prof[p], Math.max(Gear.num(b, "need", 0), Gear.num(b, "hard", 0)));
            if (must(g)) g.both = true;
        }
        return true;
    }

    boolean on(Gear g) {
        for (Gear q : worn) if (q == g) return true;
        return false;
    }

    /** The best developed way of fighting, or -1. */
    public int style() {
        int b = 0;
        for (int i = 1; i < 5; i++) if (prof[i] > prof[b]) b = i;
        return prof[b] >= 2 ? b : -1;
    }

    // ---------------------------------------------------------------- time and blood

    public boolean has(String buff) {
        return buffs.containsKey(buff);
    }

    void buff(String id, int turns) {
        buffs.put(id, turns * TURN);
    }

    void rest(String id) {
        JsonObject v = Story.obj("moves", id);
        int turns = Gear.num(v, "cd", 1);
        boolean fast = master(4) && v.has("art");
        for (Gear g : worn) fast |= g != null && g.get("mag") > 0 && java.util.Arrays.asList(g.moves())
            .contains(id);
        rest(id, fast && turns > 1 ? turns - 1 : turns);
    }

    void rest(String id, int turns) {
        cool.put(id, turns * TURN);
    }

    /** Turns until it is ready again. */
    public int left(String id) {
        return (cool.getOrDefault(id, 0) + TURN - 1) / TURN;
    }

    /** Whether the Blood has to be woken for it, and cannot be: a starved vampire has none to give. */
    boolean dry(String move) {
        JsonObject v = Story.obj("moves", move);
        return vitae() && hunger > 4 && (v.has("rouse") || v.has("blood"));
    }

    /** The first power of the clan, as a word in a talk. */
    public boolean disc() {
        return !born(0).isEmpty() && !dry(born(0)) && left(born(0)) == 0;
    }

    /** Time goes by; true when something has ended. */
    boolean clock(int n) {
        boolean end = false;
        for (Map<String, Integer> m : java.util.Arrays.asList(buffs, cool)) for (java.util.Iterator<Map.Entry<String, Integer>> i = m.entrySet()
            .iterator(); i.hasNext();) {
            Map.Entry<String, Integer> e = i.next();
            if (e.getValue() <= n) {
                i.remove();
                end = true;
            } else e.setValue(e.getValue() - n);
        }
        return end;
    }
}
