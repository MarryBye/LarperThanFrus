package com.larper.wod.game;

import java.util.*;
import com.google.gson.*;

/** Money, the night traders and everything that flies: nothing is doubled, nothing comes from nowhere, both sides see the same furniture. */
public final class Market {
    static int bad;

    static void check(boolean ok, String t) {
        if (!ok) { bad++; System.out.println("GAME MARKET " + t); }
    }

    static void good(String t) { System.out.println(t); }

    static final Map<UUID, JsonObject> shop = new HashMap<>(), loot = new HashMap<>(), things = new HashMap<>(), page = new HashMap<>();

    static Session game(int party, long seed) {
        shop.clear(); loot.clear(); things.clear(); page.clear();
        Session s = new Session((to, k, o) -> { if (System.getenv("NOTES") != null && (k.equals("log") || k.equals("note"))) System.out.println("  " + k + " " + o); if (k.equals("shop")) shop.put(to, o); if (k.equals("loot")) loot.put(to, o); if (k.equals("things")) things.put(to, o); if (k.equals("dlg")) page.put(to, o); }, seed);
        for (int i = 0; i < party; i++) { UUID u = new UUID(5, i); s.join(u, "M" + i); s.act(u, Session.o("a", "create", "name", "M" + i, "clan", i % 4, "ready", true)); }
        for (int i = 0; i < 40; i++) s.tick();
        s.turn = 4;
        return s;
    }

    static Actor key(Session s, String k) { for (Actor a : s.actors) if (k.equals(a.key)) return a; return null; }

    /** Every thing once: in the bags, on the counter and in the pockets of the bodies. */
    static void once(Session s, String at) {
        Set<Gear> all = Collections.newSetFromMap(new IdentityHashMap<>());
        for (Hero h : s.heroes.values()) { for (Gear g : h.bag) check(all.add(g), at + ": doubled " + g.name); for (Gear g : h.worn) check(g == null || h.bag.contains(g), at + ": worn but not owned"); }
        for (Actor a : s.actors) for (Gear g : a.bag) check(all.add(g), at + ": doubled on a body " + g.name);
    }

    static Actor meet(Session s, UUID u, String id) {
        Actor a = key(s, id);
        if (a == null) return null;
        for (Actor q : new ArrayList<>(s.actors)) if (q.side == Actor.ENEMY || q.hero == null && q != a) s.actors.remove(q);
        int k = 0;
        for (Hero h : s.heroes.values()) { float[] p = s.free(a.x + k % 3 - 1, a.z + 1 + k / 3, h.actor); h.actor.x = p[0]; h.actor.z = p[1]; h.node = null; h.host = null; k++; }
        s.act(u, Session.o("a", "do", "id", "#" + a.id, "act", "talk"));
        for (int i = 0; i < 60 && s.node(u) == null; i++) s.tick();
        Hero w = s.heroes.get(u); // put down on the wrong side of a fence: comes in by the door like everybody
        if (s.node(u) == null && w.host == null) { w.actor.x = s.scene.spawnX; w.actor.z = s.scene.spawnZ; s.act(u, Session.o("a", "do", "id", "#" + a.id, "act", "talk")); for (int i = 0; i < 900 && s.node(u) == null; i++) s.tick(); }
        return a;
    }

    static int option(UUID u, String t) {
        JsonArray l = page.containsKey(u) && page.get(u).has("o") ? page.get(u).getAsJsonArray("o") : new JsonArray();
        for (int i = 0; i < l.size(); i++) if (l.get(i).toString().contains(t)) return i;
        return -1;
    }

    static void trade() {
        int met = 0, bought = 0, sold = 0;
        for (JsonElement e : Story.list("fences")) for (int party : new int[] { 1, 3, 8 }) for (long seed = 1; seed < 6; seed++) {
            JsonObject f = e.getAsJsonObject(); String id = Story.str(f, "id"), at = id + " party " + party;
            Session s = game(party, seed * 101 + party); s.go(Story.str(f, "place"));
            UUID u = new UUID(5, 0), v = new UUID(5, 1); Hero h = s.heroes.get(u);
            Actor a = key(s, id);
            check(a != null, at + ": nobody has come"); if (a == null) continue;
            check(s.scene.path(s.scene.spawnX, s.scene.spawnZ, a.x, a.z).size() > 0, at + ": cannot be reached");
            meet(s, u, id); met++; Hero says = h.host != null ? h.host : h; // he may have spoken to another one first
            int n = option(u, "Показать товар"); check(n >= 0, at + ": does not trade " + page.get(u) + " " + h.actor.dist(a) + " " + s.phase + s.fight + a.side + a.panic + a.flee + h.node + h.pendingId + h.actor.path.size()); if (n < 0) continue;
            s.act(says.id, Session.o("a", "choose", "n", n));
            check(shop.containsKey(u) && shop.get(u).has("gear"), at + ": the goods are not shown " + page.get(u) + n + shop + h.actor.dist(a)); if (!shop.containsKey(u) || !shop.get(u).has("gear")) continue;
            if (party > 1) check(shop.containsKey(v) && shop.get(v).has("gear"), at + ": those who listened do not see the goods");
            int t0 = s.ticks; for (int i = 0; i < 40; i++) s.tick(); check(s.ticks == t0, at + ": the world goes on behind the back");
            int cash = 0; for (Hero q : s.heroes.values()) { q.cash = 5000; cash += 5000; } cash += shop.get(u).get("cash").getAsInt();
            s.give(h, "camera"); s.act(u, Session.o("a", "sell", "n", "camera")); check(h.items.contains("camera"), at + ": has bought a part of the story");
            int k = 0; for (JsonElement g : shop.get(u).getAsJsonArray("gear")) { String x = "g" + g.getAsJsonObject().get("u"); int was = h.bag.size(); s.act(u, Session.o("a", "buy", "n", x)); if (party > 1) s.act(v, Session.o("a", "buy", "n", x)); check(h.bag.size() == was + 1, at + ": not got " + x); bought++; if (k++ == 0) { int c = h.cash; s.act(u, Session.o("a", "sell", "n", x)); check(h.bag.size() == was && h.cash > c, at + ": not sold"); s.act(u, Session.o("a", "buy", "n", x)); check(h.cash < c, at + ": buys back at a gain"); sold++; } }
            for (JsonElement i : shop.get(u).getAsJsonArray("items")) { s.act(u, Session.o("a", "buy", "n", i.getAsJsonObject().get("id").getAsString())); bought++; }
            check(shop.get(u).getAsJsonArray("gear").size() == 0 && shop.get(u).getAsJsonArray("items").size() == 0, at + ": the counter is not empty");
            int after = shop.get(u).get("cash").getAsInt(); for (Hero q : s.heroes.values()) after += q.cash; check(after == cash, at + ": money from nowhere " + cash + " -> " + after);
            once(s, at); h.cash = 0; int size = h.bag.size(); s.act(u, Session.o("a", "buy", "n", "blood")); check(h.bag.size() == size, at + ": on credit");
            s.act(u, Session.o("a", "shut")); if (party > 1) for (Hero q : s.heroes.values()) s.act(q.id, Session.o("a", "shut")); s.tick(); check(!s.paused(), at + ": the world stands after the deal");
            // struck down: everything is on him, he does not come again and the others ask more
            Session.blind = true; s.damage(a, 999, h.actor); check(s.flags.contains("dead_" + id), at + ": no trace of the murder");
        }
        good("traders met " + met + ", bought " + bought + ", sold " + sold);
        Session s = game(1, 3); s.go("club"); UUID u = new UUID(5, 0); meet(s, u, "fence_club"); s.act(u, Session.o("a", "choose", "n", option(u, "Показать товар"))); int cheap = ask(u, "blood"); Session z = game(1, 3); z.flags.add("dead_fence_opera"); z.go("club"); meet(z, u, "fence_club"); z.act(u, Session.o("a", "choose", "n", option(u, "Показать товар"))); check(ask(u, "blood") > cheap, "the death of a trader changes nothing " + cheap + " " + ask(u, "blood"));
        Session q = game(1, 4); q.flags.add("dead_fence_club"); q.go("club"); check(key(q, "fence_club") == null, "a dead trader trades");
    }

    static int ask(UUID u, String id) { for (JsonElement e : shop.get(u).getAsJsonArray("items")) if (Story.str(e.getAsJsonObject(), "id").equals(id)) return e.getAsJsonObject().get("ask").getAsInt(); return -1; }

    /** Every piece of furniture that can be thrown is thrown; then the place is the same on both sides. */
    static void toss() {
        Map<String, int[]> how = new TreeMap<>(); int heavy = 0, thrown = 0;
        for (String p : "club metro forest clinic morgue refuge flat station opera pavilion aurora crypt".split(" ")) for (int g = 0; g < 4; g++) {
            Session s = game(1, g * 13 + 1); s.go(p); Hero h = s.heroes.values().iterator().next(); Actor me = h.actor; me.max = me.hp = h.hp = 9999;
            for (Actor q : new ArrayList<>(s.actors)) if (q.hero == null) s.actors.remove(q);
            for (int i = 0; i < s.scene.props.size(); i++) {
                JsonObject o = Story.ROOT.getAsJsonObject("toss").getAsJsonObject("props").getAsJsonObject(s.scene.props.get(i).type); Scene.Prop pr = s.scene.props.get(i);
                if (o == null || g > 0 && i % 4 != g) continue;
                float[] at = null; for (double r = .4; r < 2.4 && at == null; r += .3) for (int k = 0; k < 12 && at == null; k++) { double x = pr.x + Math.sin(k * .524) * r, z = pr.z + Math.cos(k * .524) * r; if (s.scene.walkable(x, z) && s.scene.reach(i, x, z)) at = new float[] { (float) x, (float) z }; }
                if (at == null) continue;
                me.x = at[0]; me.z = at[1]; h.node = null; h.hunger = 1; h.extra[0] = o.get("st").getAsInt() - h.own(0) + h.extra[0]; h.clan = 0; s.dress(me); me.max = me.hp = h.hp = 9999;
                float[] to = null; for (int k = 0; k < 40 && to == null; k++) { double r = 3 + k % 3, x = me.x + Math.sin(k * .61) * r, z = me.z + Math.cos(k * .61) * r; if (s.scene.walkable(x, z) && s.scene.sees(me.x, me.z, x, z)) to = new float[] { (float) x, (float) z }; }
                if (to == null) continue;
                Actor e = s.foe("guard", "x" + i, to[0], to[1], 0); e.hp = e.max = 500; s.dirty = true;
                if (o.get("st").getAsInt() > 1) { h.extra[0]--; s.dress(me); s.act(h.id, Session.o("a", "toss", "what", "p" + i, "to", e.id)); check(!pr.gone, p + ": lifted without the strength " + pr.type); heavy++; h.extra[0]++; s.dress(me); }
                s.act(h.id, Session.o("a", "toss", "what", "p" + i, "to", e.id));
                if (!pr.gone) { if (s.scene.aim(me.x, me.z, e.x, e.z, Scene.tall(e.model), e.cover) < 3) check(false, p + ": did not fly " + pr.type + " " + Fight.lift(s, h, "p" + i)); s.fight = null; s.actors.remove(e); continue; }
                for (int k = 0; k < 40; k++) s.tick();
                int[] c = how.computeIfAbsent(pr.type, k -> new int[3]); c[0]++; if (e.hp < 500) { c[1]++; c[2] += 500 - e.hp; } thrown++;
                check(s.scene.taken.contains(i), p + ": not told");
                s.fight = null; s.actors.remove(e); me.path.clear();
            }
            Scene b = null; // the client reads the same file and hears only the numbers
            for (int seed : new int[] { s.seed ^ p.hashCode() }) b = new Scene(p, seed);
            JsonObject t = things.get(h.id); s.things(); t = things.get(h.id); for (JsonElement i : t.getAsJsonArray("gone")) b.take(i.getAsInt()); for (String d : s.opened) b.open(d);
            int off = 0; for (double x = .25; x < b.w; x += .5) for (double z = .25; z < b.d; z += .5) if (b.walkable(x, z) != s.scene.walkable(x, z)) off++; check(off == 0, p + ": the client walks differently in " + off + " cells");
        }
        StringBuilder l = new StringBuilder(); for (Map.Entry<String, int[]> e : how.entrySet()) l.append(e.getKey()).append(' ').append(e.getValue()[1]).append('/').append(e.getValue()[0]).append(" for ").append(e.getValue()[2] / Math.max(1, e.getValue()[1])).append(", ");
        good("thrown " + thrown + ", too heavy " + heavy + "\nhits/throws and the mean wound: " + l);
    }

    static void bombs() {
        for (String k : "molotov gas frag".split(" ")) for (String foe : "guard anarch".split(" ")) { int hit = 0, sum = 0, weak = 0, n = 60;
            for (int g = 0; g < n; g++) { Session s = game(1, g); s.go("club"); Hero h = s.heroes.values().iterator().next(); for (Actor q : new ArrayList<>(s.actors)) if (q.hero == null) s.actors.remove(q); h.actor.hp = h.actor.max = h.hp = 999; float[] to = null; for (int i = 0; i < 40 && to == null; i++) { double x = h.actor.x + Math.sin(i * .61) * 6, z = h.actor.z + Math.cos(i * .61) * 6; if (s.scene.walkable(x, z) && s.scene.sees(h.actor.x, h.actor.z, x, z)) to = new float[] { (float) x, (float) z }; } if (to == null) continue;
                Actor e = s.foe(foe, "x", to[0], to[1], 0); e.hp = e.max = 500; h.items.add(k); s.act(h.id, Session.o("a", "toss", "what", k, "to", e.id)); check(!h.items.contains(k), k + " is not spent"); s.act(h.id, Session.o("a", "toss", "what", k, "to", e.id)); for (int i = 0; i < 26; i++) s.tick(); if (e.hp < 500) { hit++; sum += 500 - e.hp; } if (e.sheet.has("weak")) weak++; }
            good(k + " at " + foe + ": hit " + hit + " of " + n + ", mean wound " + sum / Math.max(1, hit) + ", choking " + weak); check(hit > 15 || k.equals("gas"), k + " does nothing"); }
        // a blade flies away for good and lies on the one it has hit
        int stuck = 0; for (int g = 0; g < 30; g++) { Session s = game(1, g); s.go("club"); Hero h = s.heroes.values().iterator().next(); for (Actor q : new ArrayList<>(s.actors)) if (q.hero == null) s.actors.remove(q); float[] to = s.free(h.actor.x, h.actor.z + 3, null); Actor e = s.foe("guard", "x", to[0], to[1], 0); e.hp = e.max = 500; Gear d = Gear.roll(s.rnd, "dagger", 0); h.bag.add(d); s.act(h.id, Session.o("a", "toss", "what", "g" + d.id, "to", e.id)); check(!h.bag.contains(d) || !s.scene.sees(h.actor.x, h.actor.z, e.x, e.z), "a thrown dagger stays in the hand"); for (int i = 0; i < 26; i++) s.tick(); if (e.bag.contains(d)) stuck++; once(s, "dagger"); }
        good("daggers in the body " + stuck + " of 30"); check(stuck > 8, "daggers do not stick");
        // the others do it too
        int used = 0, chairs = 0; for (int g = 0; g < 60; g++) { Session s = game(1, g); s.go("club"); Hero h = s.heroes.values().iterator().next(); for (Actor q : new ArrayList<>(s.actors)) if (q.hero == null) s.actors.remove(q); h.actor.hp = h.actor.max = h.hp = 999; Actor e = null; for (int i = 0; i < 40 && e == null; i++) { double x = h.actor.x + Math.sin(i * .61) * 7, z = h.actor.z + Math.cos(i * .61) * 7; if (s.scene.walkable(x, z) && s.scene.sees(h.actor.x, h.actor.z, x, z)) e = s.foe("guard", "x", (float) x, (float) z, 0); } if (e == null) continue; e.pocket.clear(); e.pocket.add("gas"); e.hp = e.max = 300; s.startFight(e, h.actor, "x"); for (int i = 0; i < 900 && s.fight != null; i++) { s.tick(); if (i % 30 == 0) s.act(h.id, Session.o("a", "end")); } if (!e.pocket.contains("gas")) used++; chairs += s.scene.taken.size(); }
        good("a guard with a grenade has thrown it in " + used + " of 60 fights, furniture " + chairs); check(used > 10, "foes never throw");
    }

    /** One pair of hands on a body, and what is left stays there. */
    static void body() {
        Session s = game(3, 9); s.go("club"); Iterator<Hero> it = s.heroes.values().iterator(); Hero a = it.next(), b = it.next(); for (Actor q : new ArrayList<>(s.actors)) if (q.hero == null) s.actors.remove(q);
        float[] p = s.free(a.actor.x + 1, a.actor.z, null); Actor d = s.foe("guard", "x", p[0], p[1], 0); d.pocket.clear(); d.pocket.addAll(Arrays.asList("blood", "cash", "molotov")); s.damage(d, 999, null); float[] q = s.free(d.x, d.z + 1, b.actor); b.actor.x = q[0]; b.actor.z = q[1];
        s.act(a.id, Session.o("a", "do", "id", "#" + d.id, "act", "search")); for (int i = 0; i < 60; i++) s.tick(); check(a.loot == d, "cannot search a body"); s.act(b.id, Session.o("a", "do", "id", "#" + d.id, "act", "search")); for (int i = 0; i < 60; i++) s.tick(); check(b.loot == null, "two at one body");
        int c = a.cash; s.act(a.id, Session.o("a", "take", "n", "cash")); check(a.cash > c && !d.pocket.contains("cash"), "money is not taken"); s.act(a.id, Session.o("a", "take", "n", "blood")); check(!d.pocket.contains("blood") && d.pocket.contains("molotov"), "takes more than asked"); s.act(a.id, Session.o("a", "put", "item", "blood")); check(d.pocket.contains("blood"), "cannot leave a thing"); s.act(a.id, Session.o("a", "shut"));
        s.act(b.id, Session.o("a", "do", "id", "#" + d.id, "act", "search")); for (int i = 0; i < 60; i++) s.tick(); check(b.loot == d, "the second cannot come after the first"); s.act(b.id, Session.o("a", "take", "n", "all")); check(b.items.contains("blood") && b.items.contains("molotov"), "the rest is lost");
        for (int i = 0; i < 300; i++) b.bag.add(Gear.find(s.rnd, 1, false)); Gear g = Gear.find(s.rnd, 1, false); check(s.take(b, g) && b.bag.contains(g), "the backpack has a bottom"); good("one body, one pair of hands; three hundred things in a backpack");
    }

    public static void main(String[] x) {
        trade(); toss(); bombs(); body();
        System.out.println("market: wrong " + bad); System.exit(bad > 0 ? 1 : 0);
    }
}
