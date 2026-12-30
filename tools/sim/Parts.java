package com.larper.wod.game;

import java.util.*;
import com.google.gson.*;

/** Parts of weapons, what the dead leave, the dots of the sheet, the quest panel and the map: what a player is told must be so. */
public final class Parts {
    static int bad;

    static void check(boolean ok, String t) {
        if (!ok) { bad++; System.out.println("GAME PARTS " + t); }
    }

    static final Map<UUID, JsonObject> state = new HashMap<>(), loot = new HashMap<>();
    static final Map<UUID, Set<Integer>> paper = new HashMap<>();

    static Session game(int party, long seed) {
        state.clear(); loot.clear(); paper.clear();
        Session s = new Session((to, k, o) -> {
            if (k.equals("state")) state.put(to, o);
            if (k.equals("loot")) loot.put(to, o);
            if (k.equals("scene")) paper.put(to, new HashSet<>());
            if (k.equals("map") && o.has("c")) for (JsonElement e : o.getAsJsonArray("c")) check(paper.computeIfAbsent(to, q -> new HashSet<>()).add(e.getAsInt()), "map: told twice");
            if (k.equals("map") && o.has("all")) { Set<Integer> l = new HashSet<>(); String h = o.get("all").getAsString(); for (int i = 0; i < h.length() * 4; i++) if ((Integer.parseInt(h.substring(i / 8 * 2, i / 8 * 2 + 2), 16) >> i % 8 & 1) > 0) l.add(i); paper.put(to, l); }
        }, seed);
        for (int i = 0; i < party; i++) { UUID u = new UUID(3, i); s.join(u, "P" + i); s.act(u, Session.o("a", "create", "name", "P" + i, "clan", i % 4, "ready", true)); }
        for (int i = 0; i < 40; i++) s.tick();
        return s;
    }

    static final UUID U = new UUID(3, 0);

    /** Everything that exists on the hero, parts on weapons included, once. */
    static int count(Hero h) {
        Set<Gear> l = Collections.newSetFromMap(new IdentityHashMap<>());
        for (Gear g : h.bag) { check(l.add(g), "doubled " + g.name); for (Gear p : g.parts) check(l.add(p), "doubled " + p.name); }
        return l.size();
    }

    static void parts() {
        Session s = game(1, 4); Hero h = s.heroes.get(U); h.level = 9; Arrays.fill(h.prof, 5); h.extra[0] = 2; int fixed = 0;
        Set<String> moves = new HashSet<>();
        for (Map.Entry<String, JsonElement> w : Story.ROOT.getAsJsonObject("gear").entrySet()) if (w.getValue().getAsJsonObject().get("slot").getAsInt() < 2) {
            h.bag.clear(); Arrays.fill(h.worn, null);
            Gear g = Gear.roll(s.rnd, w.getKey(), 0); h.bag.add(g); s.equip(h, g.id, true, 0); check(h.wears(g), "cannot be held " + g.base); moves.clear(); moves.addAll(h.moves());
            int dmg = g.power(), n = h.bag.size();
            for (int rare = 0; rare < 4; rare++) for (Map.Entry<String, JsonElement> e : Story.ROOT.getAsJsonObject("gear").entrySet()) if (e.getValue().getAsJsonObject().has("mod")) {
                Gear p = Gear.roll(s.rnd, e.getKey(), rare * 9); h.bag.add(p); n++;
                s.act(U, Session.o("a", "equip", "u", p.id)); check(!h.wears(p), "worn " + p.name);
                s.act(U, Session.o("a", "mod", "u", g.id, "part", p.id, "on", true));
                check(g.parts.contains(p) == Gear.suits(p.base, g.base), p.base + " on " + g.base + " " + g.parts.contains(p));
                if (g.parts.contains(p)) fixed++;
                check(count(h) == n, "lost or made: " + g.base + " " + p.base);
            }
            check(g.parts.size() <= Gear.places(g.base).length && !g.parts.isEmpty(), "places of " + g.base + " " + g.parts.size());
            check(new HashSet<>(h.moves()).equals(moves) || !h.wears(g), "a part gives a move to " + g.base);
            check(g.power() <= dmg + 1, "damage of " + g.base + " " + dmg + " " + g.power());
            check(h.look().contains(g.base + "+"), "nobody sees the parts of " + g.base + ": " + h.look());
            for (Gear p : new ArrayList<>(g.parts)) s.act(U, Session.o("a", "mod", "u", g.id, "part", p.id, "on", false));
            check(g.parts.isEmpty() && count(h) == n && g.power() == dmg, "cannot be taken off " + g.base);
        }
        // the dice of a blow are held by the common limit
        h.bag.clear(); Arrays.fill(h.worn, null); Gear g = Gear.roll(s.rnd, "pistol", 0); g.rare = 0; h.bag.add(g); s.equip(h, g.id, true, 0); int was = h.help(1, h.bonus("aim"));
        for (String k : "silencer redsight longmag foldstock pearl".split(" ")) { Gear p; do p = Gear.roll(s.rnd, k, 9); while (p.rare < 3); g.fix(p); }
        check(h.help(1, h.bonus("aim")) - was <= 1 && g.get("aim") <= 1, "dice of a pistol with everything on it " + g.get("aim"));
        System.out.println("parts fixed and taken off again: " + fixed + "; a pistol with everything: damage " + g.power() + ", " + g.shown() + ", worth " + g.price());
    }

    static void foes() {
        Map<String, int[]> d = new TreeMap<>(); // all, weapon left, with a part, white, blue, more, nothing
        for (int g = 0; g < 400; g++) {
            Session s = game(1 + g % 8, g); s.turn = 2 + g % 9; s.go("club");
            for (Map.Entry<String, JsonElement> e : Story.ROOT.getAsJsonObject("foes").entrySet()) {
                Actor a = s.foe(e.getKey(), "x", 5, 5, 0); int[] n = d.computeIfAbsent(a.chief ? "named" : "ordinary", k -> new int[8]); boolean armed = false, part = false, left = false;
                for (Gear q : a.bag) if (q.slot < 2 && a.sheet.on(q)) { armed = true; part |= !q.parts.isEmpty(); left |= !q.junk; if (!q.parts.isEmpty()) check(a.look.contains("+"), "a part nobody sees " + a.look + " " + q.shown()); }
                n[0]++; if (armed) { n[1]++; if (left) n[2]++; if (part) n[3]++; else check(!a.chief, e.getKey() + " goes without parts " + a.bag.get(0).base); }
                int k = 0; for (Gear q : a.bag) if (!q.junk) { k++; n[q.rare < 2 ? 4 : 5]++; }
                if (k == 0) n[6]++; if (k > 1) n[7]++;
                if (a.chief) check(!a.bare(), e.getKey() + " leaves nothing"); s.actors.remove(a);
            }
        }
        for (Map.Entry<String, int[]> e : d.entrySet()) { int[] n = e.getValue(); System.out.println(e.getKey() + " foes " + n[0] + ": the weapon is left by " + n[2] * 100 / n[1] + "%, has a part " + n[3] * 100 / n[1] + "%, things for one white and blue " + n[4] * 100 / n[0] / 100. + " better " + n[5] * 100 / n[0] / 100. + ", nothing " + n[6] * 100 / n[0] + "%, more than one " + n[7] * 100 / n[0] + "%"); }
        int[] o = d.get("ordinary"); check(o[2] * 100 / o[1] < 15 && o[4] > o[5] * 5, "ordinary foes leave too much");
        // the parts come off a broken weapon, the weapon does not
        Session s = game(2, 7); s.go("club"); Hero h = s.heroes.get(U); s.actors.removeIf(a -> a.hero == null); float[] p = s.free(h.actor.x + 1, h.actor.z, null); Actor a = s.foe("sheriff", "x", p[0], p[1], 0); a.pocket.clear(); for (Gear q : a.bag) q.junk = true; Gear w = a.sheet.worn[0]; int n = w.parts.size(); check(n > 0, "an agent without parts"); s.damage(a, 999, null);
        s.act(U, Session.o("a", "do", "id", "#" + a.id, "act", "search")); for (int i = 0; i < 60; i++) s.tick(); check(h.loot == a && loot.get(U).getAsJsonArray("gear").size() == 1, "the broken weapon is not shown " + loot.get(U));
        int bag = h.bag.size(); s.act(U, Session.o("a", "mod", "u", w.id, "part", w.parts.get(0).id, "on", false)); check(h.bag.size() == bag + 1 && w.parts.size() == n - 1, "cannot be taken off a foreign weapon"); s.act(U, Session.o("a", "take", "n", "all")); check(h.bag.size() == bag + n && !h.bag.contains(w) && a.bare(), "all: " + (h.bag.size() - bag) + " of " + n);
        // traders: nothing above blue
        int[] sold = new int[4]; int part = 0; for (JsonElement e : Story.list("fences")) for (int g = 0; g < 12; g++) { s = game(3, g * 7); s.turn = 9; for (Hero q : s.heroes.values()) q.level = 6; s.go(Story.str(e.getAsJsonObject(), "place")); for (Actor q : s.actors) if (Story.str(e.getAsJsonObject(), "id").equals(q.key)) for (Gear q2 : q.bag) { sold[q2.rare]++; if (q2.slot == Gear.PART) part++; } }
        check(sold[2] + sold[3] == 0 && sold[1] > sold[0] / 5 && part > 100, "traders keep " + Arrays.toString(sold) + " parts " + part); System.out.println("on the counters, white and blue: " + sold[0] + " " + sold[1] + ", of them parts " + part);
    }

    static void dots() {
        for (int clan = 0; clan < 4; clan++) for (int seed = 0; seed < 6; seed++) {
            Session s = game(4, seed); Hero h = null; for (Hero q : s.heroes.values()) if (q.clan == clan) h = q; Random r = new Random(seed); int need = 0;
            for (int l = 2; l < 14; l++) {
                check(h.need() > need, "a step does not get dearer"); need = h.need(); h.level = l; h.points = 1; s.tick();
                for (String k : "str dex cha wit hp guns melee brawl stealth will prowess quake majesty zzz".split(" ")) if (h.ask(k) > l) { int n = h.dots(k), a = h.arts.size(); s.act(h.id, Session.o("a", "grow", "what", k)); check(h.points == 1 && h.dots(k) == n && h.arts.size() == a, "too early " + k + " at " + l); }
                List<String> can = new ArrayList<>(); for (String k : "str dex cha wit hp guns melee brawl stealth will".split(" ")) if (h.ask(k) <= l) can.add(k); for (String k : h.ahead()) if (h.ask(k) <= l) can.add(k); if (can.isEmpty()) can.add("rest");
                String k = can.get(r.nextInt(can.size())); int n = h.dots(k); s.act(h.id, Session.o("a", "grow", "what", k)); check(h.points == 0 && (n < 0 || h.dots(k) == n + 1) && (n >= 0 || k.equals("rest") || h.arts.contains(k)), "not given " + k); check(n < 5, "above five " + k);
                s.act(h.id, Session.o("a", "grow", "what", "hp")); check(h.points == 0, "for nothing");
            }
            s.dirty = true; s.tick(); JsonObject st = state.get(h.id).getAsJsonObject("sheet"); check(st.getAsJsonArray("own").size() == 4 && st.getAsJsonObject("ask").has("will") && st.get("sta").getAsInt() == h.dots("hp"), "the sheet " + st);
        }
        // health: a fifth less of the common measure, nothing else
        Session s = game(2, 1); Hero h = s.heroes.get(U); Arrays.fill(h.worn, null); check(h.max() == Math.round((12 + h.mark("hp") + 2 * h.stat(0)) * .8), "health " + h.max()); System.out.println("health of the four without things: " + hps());
    }

    static String hps() { Session s = game(4, 1); StringBuilder b = new StringBuilder(); for (Hero h : s.heroes.values()) { Arrays.fill(h.worn, null); int a = (int) Math.round(12 + h.mark("hp") + 2 * h.stat(0) + h.bonus("hp")); b.append(Hero.CLAN_NAMES[h.clan]).append(' ').append(a).append(" -> ").append(h.max()).append(", "); } return b.toString(); }

    static JsonObject quest(Session s, UUID u) { s.dirty = true; s.tick(); return state.get(u).getAsJsonObject("quests"); }

    static boolean side(JsonObject q, String id) { for (JsonElement e : q.getAsJsonArray("side")) if (Story.str(e.getAsJsonObject(), "id").equals(id)) return true; return false; }

    static void quests() {
        Session s = game(2, 5); UUID v = new UUID(3, 1); JsonObject q = quest(s, U); check(q.getAsJsonArray("side").size() == 0 && !Story.str(q, "step").isEmpty() && !Story.str(q, "why").isEmpty(), "at the table " + q);
        s.go("club"); q = quest(s, U); check(Story.str(q, "step").contains("Маркус") && Story.str(q, "where").contains("Клуб"), "in the club " + q);
        s.run("clue:car", null); check(side(quest(s, U), "flat") && side(quest(s, v), "flat"), "a trail is not told"); s.visited.add("flat"); check(!side(quest(s, U), "flat"), "a trail that was walked");
        check(!side(quest(s, U), "crypt"), "tells a secret"); s.flags.add("hint_vitae"); check(!side(quest(s, U), "crypt"), "half a secret"); s.flags.add("hint_amulet"); check(side(quest(s, U), "crypt"), "a secret place that was found");
        s.run("prey:known", null); check(side(quest(s, U), "prey"), "the breaker"); s.flags.add("prey_dead"); check(!side(quest(s, U), "prey"), "the breaker is dead");
        s.heroes.get(U).secret = "save"; check(side(quest(s, U), "secret") && !side(quest(s, v), "secret"), "a secret of one is told to the other");
        s.flags.add("debt"); check(side(quest(s, U), "debt"), "a debt");
        for (String p : "club metro forest clinic roof womb morgue refuge flat station opera pavilion aurora crypt".split(" ")) { if (Story.obj("places", p) == null) continue; Session z = game(1, 3); z.go(p); JsonObject w = quest(z, U); check(!Story.str(w, "step").isEmpty() && !Story.str(w, "why").isEmpty() && !Story.str(w, "where").isEmpty(), "no quest in " + p + " " + w); }
    }

    static void map() {
        for (String p : "club metro forest clinic roof crypt station".split(" ")) {
            Session s = game(3, 11); s.go(p); s.actors.removeIf(a -> a.hero == null); s.tick(); UUID v = new UUID(3, 2); int all = 0, first = paper.get(U).size(); check(first > 10, p + ": nothing is drawn at the door " + first);
            Hero h = s.heroes.get(U); for (int i = 0; i < 40; i++) { float[] q = s.free(2 + s.rnd.nextInt(s.scene.w - 4), 2 + s.rnd.nextInt(s.scene.d - 4), h.actor); if (s.scene.path(h.actor.x, h.actor.z, q[0], q[1]).isEmpty()) continue; h.actor.x = q[0]; h.actor.z = q[1]; for (int k = 0; k < 12; k++) s.tick(); }
            for (int i = 0; i < s.scene.w * s.scene.d; i++) if (s.scene.walkable(i % s.scene.w + .5, i / s.scene.w + .5)) all++;
            check(paper.get(U).size() > first, p + ": walking opens nothing"); check(paper.get(U).equals(paper.get(v)), p + ": two maps of one place"); Set<Integer> had = paper.put(v, new HashSet<>()); s.act(v, Session.o("a", "chart")); check(had.equals(paper.get(v)), p + ": the whole map again " + had.size() + " " + paper.get(v).size());
            for (int i : had) check(i < s.scene.w * s.scene.d, p + ": off the paper"); System.out.println("map of " + p + ": at the door " + first + ", after a walk " + had.size() + " of " + all + " free squares");
        }
    }

    public static void main(String[] x) {
        parts(); foes(); dots(); quests(); map();
        System.out.println("parts, spoils, dots, quests and maps: wrong " + bad); System.exit(bad > 0 ? 1 : 0);
    }
}
