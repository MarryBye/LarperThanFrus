package com.larper.wod.game;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import com.google.gson.JsonObject;

/** Character sheet of one player. */
public final class Hero {

    public static final String[] CLANS = { "brujah", "malkavian", "gangrel", "ventrue" };
    public static final String[] CLAN_NAMES = { "Бруха", "Малкавиан", "Гангрел", "Вентру" };
    /** strength, dexterity, charisma, wits */
    public static final int[][] STATS = { { 4, 3, 2, 2 }, { 1, 3, 2, 5 }, { 3, 4, 1, 3 }, { 2, 2, 5, 3 } };
    public static final String[] STAT_NAMES = { "Сила", "Ловкость", "Харизма", "Смекалка" };

    public final UUID id;
    public final String user;
    public int index, clan = -1, hp, hunger = 1, vote = -1;
    public String name = "";
    /** id of the secret goal, "" for most. */
    public String secret = "";
    /** Answers of the survey. */
    int[] answers = {};
    public boolean ready, auspex, leaving, secretDone, noticed;
    public final List<String> items = new ArrayList<>();
    public final Set<String> seen = new HashSet<>();
    public Actor actor;
    /** Grown in fights: experience, level of the blood, gifts not chosen yet, what the stats gained. */
    public int xp, level = 1, points, vigor;
    public final int[] extra = new int[4];
    /** Points in shooting, weapons, claws, stealth and will: from the answers at the beginning. */
    public final int[] prof = new int[5];
    /** Disciplines learned beyond the two every one of the clan is born with. */
    public final List<String> arts = new ArrayList<>();
    public final List<Gear> bag = new ArrayList<>();
    public final Gear[] worn = new Gear[Gear.SLOTS];
    /** A turn of a fight; outside of it a minute goes by instead. */
    static final int TURN = 1200;
    /** What works on him, and what has to rest, in ticks that are left. */
    final java.util.Map<String, Integer> buffs = new java.util.LinkedHashMap<>(), cool = new java.util.HashMap<>();
    /** The body whose pockets are open. */
    Actor loot;
    int growAt;
    /** Checks of the Hunger stood in a row, ticks without one outside of a fight, turns under a cursed thing, blood lost with a deep wound in this fight. */
    int stood, crave, thirst;
    /** Innocents on the conscience: people feel it, one die less in a talk for each. */
    int stain;
    boolean bled;
    /** Slept through the last own turn in a fight: the next one is short, so that nobody waits long. */
    boolean away;
    /** Thing used last, for the consequences that are about it. */
    String thing = "";
    /** Dialogue node the player is reading, or null. */
    String node;
    int[] options = {};
    Actor partner;
    /** What to do on arrival. */
    String pendingId, pendingAct;

    Hero(UUID id, String user, int index) {
        this.id = id;
        this.user = user;
        this.index = index;
        name = user;
    }

    public int stat(int i) {
        return clan < 0 ? 2 : STATS[clan][i] + extra[i] + bonus(STAT_IDS[i]);
    }

    private static final String[] STAT_IDS = { "str", "dex", "cha", "wit" };

    public int bonus(String affix) {
        int n = 0;
        for (Gear g : worn) if (g != null) n += g.get(affix);
        return n;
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

    public int where(Gear g) {
        for (int i = 0; i < worn.length; i++) if (worn[i] == g) return i;
        return -1;
    }

    com.google.gson.JsonObject fit(Gear g, Gear other) {
        return Gear.fit(g.base, clan, clan < 0 ? 2 : STATS[clan][0] + extra[0], prof, other == null || other == g ? "" : other.base, g.both || must(g));
    }

    /** Too heavy for one hand. */
    boolean must(Gear g) {
        return Gear.grip(g.base) && (clan < 0 ? 2 : STATS[clan][0] + extra[0]) < Gear.heavy(g.base);
    }

    /** Dice the clan adds to a way of fighting: near, far or fist. */
    int gift(Gear held, boolean shot) {
        if (clan < 0) return 0;
        JsonObject t = Gear.trait(clan);
        if (shot && held != null && t.has("nogun") && (held.base.equals("crossbow") || held.base.equals("rifle"))) return 0;
        return t.get(shot ? "far" : held == null || Gear.skill(held.base) == 2 ? "fist" : "near")
            .getAsInt();
    }

    /** What the blood of the clan can still be taught on this step. */
    public boolean learns(String art) {
        boolean ours = false;
        if (clan >= 0 && !arts.contains(art)) for (com.google.gson.JsonElement e : Story.list("arts")
            .get(clan)
            .getAsJsonArray()) ours |= e.getAsString()
                .equals(art);
        return ours && Story.obj("moves", art)
            .get("lv")
            .getAsInt() <= level;
    }

    public boolean learns() {
        if (clan >= 0) for (com.google.gson.JsonElement e : Story.list("arts")
            .get(clan)
            .getAsJsonArray()) if (learns(e.getAsString())) return true;
        return false;
    }

    boolean master(int skill) {
        return prof[skill] >= 4;
    }

    int suits(Gear g) {
        return g == null ? 0 : fit(g, null).get("n")
            .getAsInt();
    }

    /** Clothes and charms that suit make tougher, those that do not weigh down. */
    int ease() {
        int n = 0;
        for (int i = 2; i < worn.length; i++) n += suits(worn[i]);
        return n;
    }

    public boolean has(String buff) {
        return buffs.containsKey(buff);
    }

    void buff(String id, int turns) {
        buffs.put(id, turns * TURN);
    }

    void rest(String id, int turns) {
        if (master(4) && turns > 1 && (id.equals("disc") || id.equals("skill") || Story.obj("moves", id) != null && Story.obj("moves", id)
            .has("art"))) turns--;
        cool.put(id, turns * TURN);
    }

    /** Turns until it is ready again. */
    public int left(String id) {
        return (cool.getOrDefault(id, 0) + TURN - 1) / TURN;
    }

    /** The discipline costs blood, and a starved vampire has none to give. */
    public boolean disc() {
        return hunger < 5 && left("disc") == 0;
    }

    /** Time goes by; true when something has ended. */
    boolean clock(int n) {
        boolean end = false;
        for (java.util.Map<String, Integer> m : java.util.Arrays.asList(buffs, cool)) for (java.util.Iterator<java.util.Map.Entry<String, Integer>> i = m.entrySet()
            .iterator(); i.hasNext();) {
            java.util.Map.Entry<String, Integer> e = i.next();
            if (e.getValue() <= n) {
                i.remove();
                end = true;
            } else e.setValue(e.getValue() - n);
        }
        return end;
    }

    /** The best developed way of fighting, or -1. */
    public int style() {
        int b = 0;
        for (int i = 1; i < 5; i++) if (prof[i] > prof[b]) b = i;
        return prof[b] >= 2 ? b : -1;
    }

    /** Moves in a fight beyond the two of the clan: the way of fighting first, then what the things can do. */
    public List<String> moves() {
        List<String> l = new ArrayList<>();
        if (style() >= 0) l.add(Story.str(Story.list("prof")
            .get(style())
            .getAsJsonObject(), "do"));
        l.addAll(arts);
        if (worn[0] != null && worn[1] != null) l.add(worn[0].slot != worn[1].slot ? "close" : worn[0].slot == Gear.RANGED ? "akimbo" : "twin");
        for (Gear g : worn) if (g != null) for (String m : g.moves()) if (!l.contains(m)) l.add(m);
        return l;
    }

    Gear gear(int id) {
        for (Gear g : bag) if (g.id == id) return g;
        return null;
    }

    boolean wears(Gear g) {
        return where(g) >= 0;
    }

    /** Bases of the visible things, weapons first. */
    public String look() {
        StringBuilder b = new StringBuilder();
        for (Gear g : worn) if (g != null) b.append(b.length() > 0 ? "," : "")
            .append(g.shown());
        return b.toString();
    }

    public int need() {
        return 6 + level * 4;
    }

    public int max() {
        return 12 + (clan < 0 || !Gear.trait(clan)
            .has("hp") ? 0
                : Gear.trait(clan)
                    .get("hp")
                    .getAsInt())
            + stat(0) * 2 + vigor + bonus("hp") + 2 * ease();
    }
}
