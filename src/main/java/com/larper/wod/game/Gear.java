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

    public static final int MELEE = 0, RANGED = 1, HEAD = 2, BODY = 3, CHARM = 4, SLOTS = 5, ROOM = 14;
    private static int nextId = 1;

    public final int id = nextId++;
    public String base, name;
    public int slot, dmg, armor, rare;
    /** Held in both hands, where the owner may choose. */
    public boolean both;
    public final Map<String, Integer> affix = new LinkedHashMap<>();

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
        if (num(o, "thirst", 0) > 0) affix.put("thirst", 1);
    }

    public static boolean is(String id) {
        return Story.obj("gear", id) != null;
    }

    /** Luck 0 for a man in the street, 3 for a gift of the story, 5 for a chief. */
    public static Gear roll(Random r, String base, int luck) {
        Gear g = new Gear(base);
        int n = r.nextInt(100) + luck * 9;
        g.rare = n < 48 ? 0 : n < 82 ? 1 : n < 102 ? 2 : 3;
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
            g.affix.put(l.get(i), v + (g.rare == 3 && i == 0 || r.nextInt(5) == 0 ? 1 : 0));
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
        return slot > 1 ? base + "." + id % 6 : full() ? base + ".2" : base;
    }

    /** What may lie in a hiding place: the deeper, the better; the rare things only at the very bottom. */
    static Gear find(Random r, int luck, boolean rare) {
        List<String> l = new ArrayList<>(), best = new ArrayList<>();
        for (Map.Entry<String, JsonElement> e : Story.ROOT.getAsJsonObject("gear")
            .entrySet()) (rare(e.getKey()) ? best : l).add(e.getKey());
        if (rare) l = best;
        return roll(r, l.get(r.nextInt(l.size())), luck);
    }

    public int get(String k) {
        return affix.getOrDefault(k, 0);
    }

    public String[] moves() {
        return Story.str(Story.obj("gear", base), "do")
            .split(" ");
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

    static JsonObject trait(int clan) {
        return Story.list("traits")
            .get(clan)
            .getAsJsonObject();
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

    int power() {
        return dmg + get("dmg") + (both ? 1 : 0);
    }

    /** Blades and bullets kill mortals at once; a club only bruises. */
    static boolean cuts(String base) {
        return Story.obj("gear", base) != null && num(Story.obj("gear", base), "cut", 0) > 0;
    }

    /** How a thing suits somebody: n dice more or less, ban when he cannot wear it, t the reasons ("+" good, "-" bad, "!" forbidden). other: what the other hand holds. Used on both sides. */
    public static JsonObject fit(String base, int clan, int str, int[] prof, String other, boolean both) {
        JsonObject b = Story.obj("gear", base);
        int n = 0, p = num(b, "p", -1), slot = num(b, "slot", 0), hard = num(b, "hard", 0);
        boolean ban = false;
        JsonArray t = new JsonArray(), names = Story.list("prof");
        String skill = p < 0 ? "" : Story.str(names.get(p)
            .getAsJsonObject(), "n");
        boolean grip = grip(base);
        int lift = heavy(base) - (grip && both ? 1 : 0);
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
            t.add(new JsonPrimitive("-Нет навыка «" + skill + "»: штраф 2"));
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
            .contains(Hero.CLANS[clan])) {
            n += 1;
            t.add(new JsonPrimitive("+" + Hero.CLAN_NAMES[clan] + " умеет с этим обращаться: бонус 1"));
        }
        if (grip) {
            t.add(new JsonPrimitive(both ? "+В двух руках: урон 1" : " В одной руке: вторая свободна"));
            int g = clan < 0 ? 0 : trait(clan).getAsJsonArray("grip")
                .get(both ? 1 : 0)
                .getAsInt();
            if (g != 0) t.add(new JsonPrimitive((g > 0 ? "+" : "-") + "Хват клана " + Hero.CLAN_NAMES[clan] + (g > 0 ? ": бонус 1" : ": штраф 1")));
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
            List<String> pair = clan < 0 ? new ArrayList<>() : java.util.Arrays.asList(Story.str(trait(clan), "pair")
                .split(" "));
            int ask = pair.contains(base) && pair.contains(other) ? 1 : 2, best = Math.max(prof[Math.max(0, p)], prof[Math.max(0, num(Story.obj("gear", other), "p", 1))]);
            String need = slot == 1 && o == 1 ? clan >= 0 && trait(clan).has("nogun") ? Hero.CLAN_NAMES[clan] + " не стреляет с двух рук: лапы не те" : prof[0] >= ask ? "" : "Стрельба с двух рук: нужна Стрельба " + ask + ", у вас " + prof[0] : slot == 0 && o == 0 ? best >= ask ? "" : "Оружие в обеих руках: нужен навык " + ask + ", у вас " + best : prof[0] + prof[1] >= 2 ? "" : "Клинок и ствол вместе: Стрельба и Оружие в сумме 2, у вас " + (prof[0] + prof[1]);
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
        return Session.o("u", id, "b", base, "n", name, "s", slot, "h", both ? 1 : 0, "r", rare, "d", dmg, "ar", armor, "a", a);
    }
}
