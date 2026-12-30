package com.larper.wod.game;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonPrimitive;

/** A thing one can wear: a base from story.json with rolled strength, rarity and affixes. No two campaigns have the same. */
public final class Gear {

    public static final int MELEE = 0, RANGED = 1, HEAD = 2, BODY = 3, CHARM = 4, LEGS = 5, FEET = 6, RING = 7, SLOTS = 9;
    /** Not worn: it is fixed to a weapon. */
    public static final int PART = 9;
    private static int nextId = 1;

    public final int id = nextId++;
    public String base, name;
    public int slot, dmg, armor, rare;
    /** Held in both hands, where the owner may choose. */
    public boolean both;
    public final Map<String, Integer> affix = new LinkedHashMap<>();
    /** What is fixed to it, one thing for every place of the weapon. */
    public final List<Gear> parts = new ArrayList<>();
    /** Broken together with its owner: nobody can take it, only what is fixed to it. */
    boolean junk;

    private Gear(String base) {
        this.base = base;
        JsonObject o = Story.obj("gear", base);
        name = Story.str(o, "name");
        slot = o.get("slot")
            .getAsInt();
        dmg = o.has("dmg") ? o.get("dmg")
            .getAsInt() : 0;
        armor = o.has("armor") ? o.get("armor")
            .getAsInt() : 0;
        if (o.has("own")) for (Map.Entry<String, JsonElement> e : o.getAsJsonObject("own")
            .entrySet()) affix.put(e.getKey(), e.getValue()
                .getAsInt());
        if (num(o, "thirst", 0) > 0) affix.put("thirst", 1);
    }

    public static boolean is(String id) {
        return Story.obj("gear", id) != null;
    }

    /** Luck 0 for a man in the street, 3 for a gift of the story, 5 for a chief. */
    public static Gear roll(Random r, String base, int luck) {
        return roll(r, base, luck, 3);
    }

    /** cap: nothing better than that, but a rare base stays rare. */
    static Gear roll(Random r, String base, int luck, int cap) {
        Gear g = new Gear(base);
        int n = r.nextInt(100) + luck * 9;
        g.rare = Math.min(cap, n < 48 ? 0 : n < 82 ? 1 : n < 102 ? 2 : 3);
        if (g.slot == PART) return g.made();
        if (rare(base)) g.rare = Math.max(2, g.rare);
        List<String> l = new ArrayList<>();
        JsonObject all = Story.ROOT.getAsJsonObject("affix");
        for (Map.Entry<String, JsonElement> e : all.entrySet()) if (Story.str(e.getValue()
            .getAsJsonObject(), "on")
            .indexOf('0' + g.slot) >= 0) l.add(e.getKey());
        Collections.shuffle(l, r);
        StringBuilder b = new StringBuilder(g.name);
        for (int i = 0; i < Math.min(g.rare, l.size()); i++) {
            JsonObject a = all.getAsJsonObject(l.get(i));
            int v = a.get("n")
                .getAsInt();
            g.affix.merge(l.get(i), v + (g.rare == 3 && i == 0 || r.nextInt(5) == 0 ? 1 : 0), Integer::sum);
            if (i < 2) b.append(i == 0 ? " " : " и ")
                .append(Story.str(a, "of"));
        }
        if (g.rare == 3 && g.slot < 2) g.dmg++;
        if (g.rare > 0 && r.nextInt(5) == 0 && g.get("thirst") == 0) { // cursed: stronger in everything, and it drinks the owner
            for (Map.Entry<String, Integer> e : g.affix.entrySet()) e.setValue(e.getValue() + 1);
            if (g.slot < 2) g.dmg++;
            g.affix.put("thirst", 1);
            b.append(", на крови");
        }
        g.name = b.toString();
        return g;
    }

    /** A part has no luck in it: every rank of rarity adds what stands in the story. */
    private Gear made() {
        JsonObject o = Story.obj("gear", base);
        rare = Math.max(num(o, "min", 0), Math.min(num(o, "max", 3), rare));
        JsonArray up = o.getAsJsonArray("up");
        for (int i = 0; i < rare && i < up.size(); i++) for (Map.Entry<String, JsonElement> e : up.get(i)
            .getAsJsonObject()
            .entrySet()) affix.merge(e.getKey(), e.getValue()
                .getAsInt(), Integer::sum);
        affix.values()
            .removeIf(v -> v == 0);
        name += ", " + Story.list("make")
            .get(rare)
            .getAsString();
        return this;
    }

    /** Whether a part belongs on this weapon. */
    public static boolean suits(String part, String weapon) {
        JsonObject p = Story.obj("gear", part);
        return p != null && p.has("mod") && (' ' + Story.str(p, "on") + ' ').contains(' ' + weapon + ' ');
    }

    /** The places for parts on a weapon. */
    public static String[] places(String weapon) {
        String s = Story.str(Story.obj("gear", weapon), "at");
        return s.isEmpty() ? new String[0] : s.split(" ");
    }

    public String mod() {
        return Story.str(Story.obj("gear", base), "mod");
    }

    public Gear part(String place) {
        for (Gear g : parts) if (g.mod()
            .equals(place)) return g;
        return null;
    }

    /** Fixes a part; what was in its place comes back, or null. */
    Gear fix(Gear p) {
        Gear was = part(p.mod());
        parts.remove(was);
        parts.add(p);
        List<String> l = java.util.Arrays.asList(places(base));
        parts.sort((a, b) -> l.indexOf(a.mod()) - l.indexOf(b.mod()));
        return was;
    }

    /** A part for this weapon that is not on it yet, or null. */
    Gear find(Random r, int luck, int cap) {
        List<String> l = new ArrayList<>();
        for (Map.Entry<String, JsonElement> e : Story.ROOT.getAsJsonObject("gear")
            .entrySet()) if (suits(e.getKey(), base) && part(Story.str(e.getValue()
                .getAsJsonObject(), "mod")) == null) l.add(e.getKey());
        return l.isEmpty() ? null : roll(r, l.get(r.nextInt(l.size())), luck, cap);
    }

    /** Any part at all. */
    static Gear spare(Random r, int luck) {
        List<String> l = new ArrayList<>();
        for (Map.Entry<String, JsonElement> e : Story.ROOT.getAsJsonObject("gear")
            .entrySet()) if (num(e.getValue()
                .getAsJsonObject(), "slot", 0) == PART) l.add(e.getKey());
        return roll(r, l.get(r.nextInt(l.size())), luck);
    }

    /** The one and only thing of a special person, or null. */
    static Gear unique(String model) {
        JsonObject all = Story.ROOT.getAsJsonObject("unique");
        if (!all.has(model)) return null;
        JsonArray u = all.getAsJsonArray(model);
        Gear g = new Gear(u.get(0)
            .getAsString());
        g.name = u.get(1)
            .getAsString();
        g.rare = 3;
        for (Map.Entry<String, JsonElement> e : u.get(2)
            .getAsJsonObject()
            .entrySet()) g.affix.put(e.getKey(), e.getValue()
                .getAsInt());
        return g;
    }

    /** How others see it: clothes come in six colours. */
    public String shown() {
        if (slot > 1) return base + "." + id % 6;
        StringBuilder b = new StringBuilder(base);
        for (Gear g : parts) b.append('+')
            .append(g.base);
        return full() ? b + ".2" : b.toString();
    }

    /** What may lie in a hiding place: the deeper, the better; the rare things only at the very bottom. */
    static Gear find(Random r, int luck, boolean rare) {
        List<String> l = new ArrayList<>(), best = new ArrayList<>();
        for (Map.Entry<String, JsonElement> e : Story.ROOT.getAsJsonObject("gear")
            .entrySet()) if (num(e.getValue()
                .getAsJsonObject(), "slot", 0) != PART) (rare(e.getKey()) ? best : l).add(e.getKey());
        if (rare) l = best;
        return roll(r, l.get(r.nextInt(l.size())), luck);
    }

    public int get(String k) {
        return affix.getOrDefault(k, 0) + more(k);
    }

    /** What the parts add together, within the limit for one weapon. */
    int more(String k) {
        if (parts.isEmpty()) return 0;
        int n = 0;
        for (Gear g : parts) n += g.affix.getOrDefault(k, 0);
        return Math.min(n, num(Story.ROOT.getAsJsonObject("limits"), k, 9));
    }

    /** Whether a place on the body is for such a thing: the hands take any weapon, a ring goes on either side. */
    public static boolean goes(int kind, int at) {
        return kind == PART ? false : at < 2 ? kind < 2 : at == RING + 1 ? kind == RING : kind == at;
    }

    public String[] moves() {
        String s = Story.str(Story.obj("gear", base), "do");
        return s.isEmpty() ? new String[0] : s.split(" ");
    }

    /** Lies only where luck is good. */
    static boolean rare(String base) {
        return num(Story.obj("gear", base), "rar", 0) > 0;
    }

    static boolean burns(String base) {
        return Story.obj("gear", base) != null && num(Story.obj("gear", base), "fire", 0) > 0;
    }

    /** Which skill holds it. */
    static int skill(String base) {
        return num(Story.obj("gear", base), "p", 1);
    }

    static int num(JsonObject b, String k, int no) {
        return b.has(k) ? b.get(k)
            .getAsInt() : no;
    }

    static boolean two(String base) {
        return num(Story.obj("gear", base), "two", 0) > 0;
    }

    /** May be held in one hand or in both. */
    public static boolean grip(String base) {
        return Story.obj("gear", base) != null && num(Story.obj("gear", base), "grip", 0) > 0;
    }

    /** Takes both hands right now. */
    boolean full() {
        return two(base) || both;
    }

    /** Strength for one hand; both hands lift one point more. */
    static int heavy(String base) {
        return num(Story.obj("gear", base), "str", 0);
    }

    /** What it is worth: every rank of rarity costs more than the last. */
    public int price() {
        JsonArray k = Story.ROOT.getAsJsonObject("money")
            .getAsJsonArray("rare");
        double at = k.get(Math.min(k.size() - 1, rare))
            .getAsDouble();
        int n = (int) Math.max(1, Math.round(num(Story.obj("gear", base), "price", 10) * (rare(base) ? Math.max(1, at / 2) : at)));
        for (Gear g : parts) n += g.price();
        return n;
    }

    /** gun, blade, clothes or charm: what the traders ask for. */
    public String sort() {
        return slot == PART ? "muzzle sight mag stock grip".contains(mod()) ? "gun" : "blade" : slot == RANGED ? "gun" : slot == MELEE ? "blade" : slot == CHARM || slot == RING ? "charm" : "clothes";
    }

    int power() {
        return dmg + get("dmg") + (both ? 1 : 0);
    }

    /** Blades and bullets kill mortals at once; a club only bruises. */
    boolean cuts() {
        return cuts(base) || get("cut") > 0;
    }

    static boolean cuts(String base) {
        return Story.obj("gear", base) != null && num(Story.obj("gear", base), "cut", 0) > 0;
    }

    /** How a thing suits somebody: n dice more or less, ban when he cannot wear it, t the reasons ("+" good, "-" bad, "!" forbidden). other: what the other hand holds. Used on both sides. */
    public static JsonObject fit(String base, int clan, int str, int[] prof, String other, boolean both) {
        return fit(base, clan, str, prof, other, both, 0, 9, 0);
    }

    /** What a thing of this rarity asks: the step of the blood, and the dots of its skill where it is a weapon. */
    public static int ask(String what, String base, int rare) {
        JsonObject b = Story.obj("gear", base);
        if (what.equals("skill") && num(b, "slot", 0) > 1) return num(b, "hard", 0);
        return Math.max(what.equals("skill") ? num(b, "hard", 0) : 1, Story.ROOT.getAsJsonObject("asks")
            .getAsJsonArray(what)
            .get(rare)
            .getAsInt());
    }

    /** rare: rank of the thing where the owner is a hero, 0 for the others; light: Strength it asks less. */
    public static JsonObject fit(String base, int clan, int str, int[] prof, String other, boolean both, int rare, int level, int light) {
        JsonObject b = Story.obj("gear", base);
        int n = 0, p = num(b, "p", -1), slot = num(b, "slot", 0), hard = num(b, "hard", 0), skilled = ask("skill", base, rare), age = ask("level", base, rare);
        boolean ban = false;
        JsonArray t = new JsonArray(), names = Story.list("prof");
        String skill = p < 0 ? "" : Story.str(names.get(p)
            .getAsJsonObject(), "n");
        boolean grip = grip(base);
        int lift = heavy(base) == 0 ? 0 : Math.max(1, heavy(base) - (grip && both ? 1 : 0) - light);
        if (slot == PART) return Session.o("n", 0, "ban", true, "t", t);
        if (level < age) {
            ban = true;
            t.add(new JsonPrimitive("!Старая вещь не слушается молодой крови: нужна ступень " + age + ", у вас " + level));
        }
        if (str < lift) {
            boolean soft = b.has("soft");
            if (soft) n -= 1;
            else ban = true;
            t.add(new JsonPrimitive((soft ? "-Тяжело: " : "!Слишком тяжело: ") + "нужна Сила " + lift + ", у вас " + str));
        }
        if (prof[Math.max(0, p)] < num(b, "need", 0)) {
            ban = true;
            t.add(new JsonPrimitive("!Нужен навык «" + skill + "» " + num(b, "need", 0) + ", у вас " + prof[p]));
        }
        if (prof[Math.max(0, p)] < hard) {
            n -= 2;
            t.add(new JsonPrimitive("-Навык «" + skill + "»: нужно " + Math.max(hard, skilled) + ", у вас " + prof[Math.max(0, p)] + ", штраф 2"));
        } else if (p >= 0 && prof[p] < skilled) {
            int k = Math.min(2, skilled - prof[p]);
            n -= k;
            t.add(new JsonPrimitive("-Навык «" + skill + "»: нужно " + skilled + ", у вас " + prof[p] + ", штраф " + k));
        }
        if (Story.str(b, "clumsy")
            .equals("stealth") && prof[3] > 0) {
            n -= 1;
            t.add(new JsonPrimitive("-Мешает скрытному стилю: штраф 1"));
        }
        if (p >= 0 && prof[p] >= 2) {
            n += 1;
            t.add(new JsonPrimitive("+Ваш стиль «" + skill + "»: бонус 1"));
        }
        if (clan >= 0 && Story.str(b, "love")
            .contains(Sheet.CLANS[clan])) {
            n += 1;
            t.add(new JsonPrimitive("+" + Sheet.CLAN_NAMES[clan] + " умеет с этим обращаться: бонус 1"));
        }
        if (grip) {
            t.add(new JsonPrimitive(both ? "+В двух руках: урон 1" : " В одной руке: вторая свободна"));
            int g = clan < 0 ? 0 : Sheet.clan(clan).getAsJsonArray("grip")
                .get(both ? 1 : 0)
                .getAsInt();
            if (g != 0) t.add(new JsonPrimitive((g > 0 ? "+" : "-") + "Хват клана " + Sheet.CLAN_NAMES[clan] + (g > 0 ? ": бонус 1" : ": штраф 1")));
            n += g;
            if (both && prof[1] >= 2) {
                n += 1;
                t.add(new JsonPrimitive("+Стиль «Оружие», две руки: бонус 1"));
            }
            if (!both && prof[2] >= 2) {
                n += 1;
                t.add(new JsonPrimitive("+Стиль «Драка», рука для захвата: бонус 1"));
            }
            if (prof[3] >= 2) {
                n += both ? -1 : 1;
                t.add(new JsonPrimitive(both ? "-Скрытный стиль, две руки: штраф 1" : "+Скрытный стиль, одна рука: бонус 1"));
            }
        }
        if (slot < 2 && b.has("two")) t.add(new JsonPrimitive(" Двуручное: займёт обе руки"));
        else if (slot < 2 && !other.isEmpty() && !two(other)) {
            int o = num(Story.obj("gear", other), "slot", 0);
            // some clans are born to it and need one point less
            List<String> pair = clan < 0 ? new ArrayList<>() : java.util.Arrays.asList(Story.str(Sheet.clan(clan), "pair")
                .split(" "));
            int ask = pair.contains(base) && pair.contains(other) ? 1 : 2, best = Math.max(prof[Math.max(0, p)], prof[Math.max(0, num(Story.obj("gear", other), "p", 1))]);
            String need = slot == 1 && o == 1 ? clan >= 0 && Sheet.clan(clan).has("nogun") ? Sheet.CLAN_NAMES[clan] + " не стреляет с двух рук: лапы не те" : prof[0] >= ask ? "" : "Стрельба с двух рук: нужна Стрельба " + ask + ", у вас " + prof[0] : slot == 0 && o == 0 ? best >= ask ? "" : "Оружие в обеих руках: нужен навык " + ask + ", у вас " + best : prof[0] + prof[1] >= 2 ? "" : "Клинок и ствол вместе: Стрельба и Оружие в сумме 2, у вас " + (prof[0] + prof[1]);
            if (!need.isEmpty()) {
                ban = true;
                t.add(new JsonPrimitive("!" + need));
            }
        }
        return Session.o("n", n, "ban", ban, "t", t);
    }

    JsonObject pack() {
        JsonObject a = new JsonObject();
        for (Map.Entry<String, Integer> e : affix.entrySet()) a.addProperty(e.getKey(), e.getValue());
        JsonArray m = new JsonArray();
        for (Gear g : parts) m.add(g.pack());
        JsonObject all = new JsonObject(); // with the parts, within their limit
        java.util.Set<String> keys = new java.util.TreeSet<>(affix.keySet());
        for (Gear g : parts) keys.addAll(g.affix.keySet());
        for (String k : keys) if (get(k) != 0) all.addProperty(k, get(k));
        return Session.o("t", all, "x", junk ? 1 : 0, "m", m, "k", shown(), "u", id, "b", base, "n", name, "s", slot, "h", both ? 1 : 0, "r", rare, "d", dmg, "ar", armor, "c", price(), "a", a);
    }
}
