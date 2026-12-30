package com.larper.wod.game;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonPrimitive;

/** Those who sell at night what is not sold by day. Who they are, what they keep and what things cost stands in the story ("fences", "money"). */
final class Trade {

    /** What a trader has with him tonight; it does not grow back when the party returns. */
    private static final class Stall {

        final List<Gear> gear = new ArrayList<>();
        final List<String> items = new ArrayList<>();
        int cash;
    }

    private final Session s;
    private final Map<String, Stall> stalls = new HashMap<>();

    Trade(Session s) {
        this.s = s;
    }

    private static JsonObject money() {
        return Story.ROOT.getAsJsonObject("money");
    }

    private static JsonObject who(Actor a) {
        for (JsonElement e : Story.list("fences")) if (Story.str(e.getAsJsonObject(), "id")
            .equals(a.key)) return e.getAsJsonObject();
        return null;
    }

    /** The money found on somebody. */
    void purse(Hero h) {
        JsonArray l = money().getAsJsonArray("body");
        int lo = l.get(0)
            .getAsInt(), n = lo + s.rnd.nextInt(l.get(1)
                .getAsInt() - lo + 1);
        h.cash += n;
        s.note(h, "Наличные: +" + n + ". Всего " + h.cash + ".");
        s.dirty = true;
    }

    /** The traders of this place take their corners. */
    void arrive(String place) {
        for (JsonElement e : Story.list("fences")) {
            JsonObject f = e.getAsJsonObject();
            String id = Story.str(f, "id");
            if (!Story.str(f, "place")
                .equals(place) || s.flags.contains("dead_" + id)) continue;
            float[] p = corner();
            if (p == null) continue;
            Actor a = s.spawn(id, Story.str(f, "model"), Story.str(f, "name"), p[0], p[1], p[2]);
            s.embody(a, Story.obj("cast", id), false);
            a.still = true;
            Stall t = stalls.computeIfAbsent(id, k -> stock(f));
            a.bag.addAll(t.gear); // who kills him finds everything on him
            a.pocket.addAll(t.items);
            for (int i = 0; i < 4; i++) a.pocket.add("cash");
        }
    }

    private Stall stock(JsonObject f) {
        Stall t = new Stall();
        int party = s.heroes.size();
        String[] l = Story.str(f, "items")
            .split(" "), g = Story.str(f, "gear")
                .split(" ");
        for (int i = 0; i < l.length + (party - 1) / 2; i++) t.items.add(l[i % l.length]);
        List<String> all = new ArrayList<>(java.util.Arrays.asList(g));
        all.removeIf(Gear::rare); // the best is not for sale
        java.util.Collections.shuffle(all, s.rnd);
        for (int i = 0; i < Gear.num(f, "n", 3) + party / 4 && i < all.size(); i++) t.gear.add(Gear.roll(s.rnd, all.get(i), 1, 1));
        List<String> parts = new ArrayList<>(java.util.Arrays.asList(Story.str(f, "parts")
            .split(" ")));
        java.util.Collections.shuffle(parts, s.rnd);
        for (int i = 0; i < Gear.num(f, "pn", 0) + party / 4 && i < parts.size(); i++) t.gear.add(Gear.roll(s.rnd, parts.get(i), 1, 1));
        t.cash = 90 + 40 * party;
        return t;
    }

    /** A quiet place on the way in, away from the guards and with something behind his back. */
    private float[] corner() {
        Actor door = new Actor();
        door.x = s.scene.spawnX;
        door.z = s.scene.spawnZ;
        for (int k = 0; k < 900; k++) {
            float x = 2 + s.rnd.nextFloat() * (s.scene.w - 4), z = 2 + s.rnd.nextFloat() * (s.scene.d - 4);
            if (!s.scene.walkable(x, z) || !s.scene.cover(x, z) && k < 500 || s.gates(x, z)) continue;
            double d = Math.hypot(x - door.x, z - door.z);
            if (d < 5 || d > (k < 400 ? 22 : 45)) continue;
            boolean ok = true;
            for (Actor a : s.actors) ok &= a.dist(x, z) > (a.side == Actor.ENEMY ? k < 600 ? 9 : 6 : 2.5);
            for (Scene.Thing t : s.scene.things) ok &= Math.hypot(t.x - x, t.z - z) > 1.6;
            if (!ok) continue;
            double way = s.way(door, x, z);
            if (way < 0 || way > 60 || !s.stands(door, x, z)) continue;
            return new float[] { x, z, (float) Math.toDegrees(Math.atan2(door.x - x, door.z - z)) };
        }
        return null;
    }

    /** Everybody who stood in the talk sees the goods. */
    void open(Hero h, Actor a) {
        if (a == null || a.down || a.side != Actor.NEUTRAL || !stalls.containsKey(a.key)) return;
        for (Hero q : s.heroes.values()) if ((q == h || q.host == h) && !q.auto && q.actor != null && !q.actor.down) {
            q.shop = a;
            q.shopAt = s.beat();
        }
        show(a);
    }

    void shut(Hero h) {
        if (h.shop == null) return;
        h.shop = null;
        s.tellOne(h, "shop", Session.o());
    }

    /** Nobody trades with a corpse, with an enemy or across the yard. */
    void check() {
        for (Hero h : s.heroes.values()) if (h.shop != null && (s.fight != null || h.actor == null || h.actor.down || h.shop.down || h.shop.side != Actor.NEUTRAL || h.shop.dist(h.actor) > 6)) shut(h);
    }

    /** The word about a dead trader is quick, and the others ask more. */
    private double fear() {
        for (String f : s.flags) if (f.startsWith("dead_fence_")) return 1.5;
        return 1;
    }

    private static int item(String id) {
        JsonObject o = Story.obj("items", id);
        return o == null ? 0 : Gear.num(o, "price", 0);
    }

    /** A good tongue takes a part off the price, no more than a fifth. */
    private int ask(Hero h, int price) {
        return (int) Math.max(1, Math.round(price * fear() * (1 - 0.04 * Math.max(0, Math.min(5, h.stat(2) - 1)))));
    }

    private int bid(Hero h, JsonObject f, int price, String sort) {
        boolean want = Story.str(f, "want")
            .contains(sort);
        return (int) Math.max(1, Math.floor(price * money().get(want ? "want" : "buy")
            .getAsDouble() * (1 + 0.04 * Math.max(0, Math.min(5, h.stat(2) - 1))) / fear()));
    }

    private void show(Actor a) {
        Stall t = stalls.get(a.key);
        JsonObject f = who(a);
        for (Hero h : s.heroes.values()) if (h.shop == a) {
            JsonArray g = new JsonArray(), p = new JsonArray();
            for (Gear q : t.gear) {
                JsonObject o = q.pack();
                o.addProperty("ask", ask(h, q.price()));
                g.add(o);
            }
            for (String q : t.items) {
                p.add(Session.o("id", q, "ask", ask(h, item(q))));
            }
            JsonObject bid = new JsonObject();
            for (Gear q : h.bag) bid.addProperty("g" + q.id, bid(h, f, q.price(), q.sort()));
            for (String q : h.items) if (item(q) > 0) bid.addProperty(q, bid(h, f, item(q), "stuff"));
            s.tellOne(h, "shop", Session.o("name", a.name, "actor", a.id, "cash", t.cash, "gear", g, "items", p, "bid", bid));
        }
        s.dirty = true;
    }

    /** One thing changes hands. n: "g12" a thing to wear, otherwise the id of an item. */
    boolean deal(Hero h, String n, boolean buy) {
        Actor a = h.shop;
        check();
        if (a == null || h.shop == null) return false;
        Stall t = stalls.get(a.key);
        h.shopAt = s.beat();
        Gear g = null;
        if (n.matches("g\\d{1,9}")) {
            int id = Integer.parseInt(n.substring(1));
            for (Gear q : buy ? t.gear : h.bag) if (q.id == id) g = q;
            if (g == null) return false;
        } else if (!(buy ? t.items : h.items).contains(n) || item(n) <= 0) return false;
        int price = g != null ? g.price() : item(n), sum = buy ? ask(h, price) : bid(h, who(a), price, g != null ? g.sort() : "stuff");
        if (sum > (buy ? h.cash : t.cash)) {
            s.note(h, buy ? "Не хватает денег: нужно " + sum + ", у вас " + h.cash + "." : a.name + " разводит руками: наличные кончились.");
            return false;
        }
        h.cash += buy ? -sum : sum;
        t.cash += buy ? sum : -sum;
        if (g != null && buy) {
            t.gear.remove(g);
            a.bag.remove(g);
            s.take(h, g);
        } else if (g != null) {
            if (h.wears(g)) h.worn[h.where(g)] = null;
            h.bag.remove(g);
            g.both = false;
            t.gear.add(g);
            a.bag.add(g);
        } else if (buy) {
            t.items.remove(n);
            a.pocket.remove(n);
            s.give(h, n);
        } else {
            h.items.remove(n);
            t.items.add(n);
            a.pocket.add(n);
        }
        if (h.actor != null) s.dress(h.actor);
        if (h.actor == null) s.fx("k", "sound", "s", "coin");
        else s.noise("coin", h.actor.x, h.actor.z);
        show(a);
        return true;
    }
}
