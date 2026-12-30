package com.larper.wod.game;
import java.util.*;

/** One player, the Beast and a single passer-by somewhere in the place: it must come through and drink, whatever is between. */
public class Beast {
    public static void main(String[] a) {
        int n = 0, bad = 0, far = 0, worst = 0, doors = 0, leaps = 0, rats = 0;
        Random r = new Random(11);
        for (String p : "club metro forest clinic roof morgue refuge flat station opera pavilion aurora crypt".split(" ")) for (int c = 0; c < 24; c++) {
            int[] seen = new int[3];
            Session s = new Session((to, k, o) -> { if (k.equals("log")) { String l = o.toString(); if (l.contains("сносит дверь")) seen[0]++; if (l.contains("одним прыжком")) seen[1]++; if (l.contains("крысу")) seen[2]++; } }, 7 + c);
            UUID u = new UUID(1, 1);
            s.join(u, "A");
            s.act(u, Session.o("a", "create", "name", "A", "clan", c % 4, "ready", true));
            for (int i = 0; i < 100; i++) s.tick();
            s.jump(p);
            for (int i = 0; i < 200; i++) s.tick();
            Hero h = s.heroes.get(u);
            Actor who = null;
            for (Actor e : s.actors) if (e.hero == null && !e.down && e.human && !"marcus".equals(e.key) && (who == null || r.nextInt(3) == 0)) who = e;
            Actor t = who;
            s.fight = null;
            h.node = null;
            s.actors.removeIf(e -> e != h.actor && e != t);
            for (Actor e : s.actors) e.path.clear();
            boolean none = c == 23 || t == null, walled = c == 22;
            if (none) s.actors.removeIf(e -> e != h.actor);
            else {
                t.side = Actor.NEUTRAL; t.gun = false; t.sheet.hunger = 2;
                if (c > 2) for (int i = 0; i < 9000; i++) { double x = r.nextDouble() * s.scene.w, z = r.nextDouble() * s.scene.d; if (s.scene.walkable(x, z) && (i > 6000 || h.actor.dist(x, z) > 18)) { t.x = x; t.z = z; break; } }
                if (walled) for (int k = 0; k < 8; k++) { Actor q = new Actor(); q.id = 900 + k; q.key = "marcus"; q.model = "elder"; q.name = "wall"; q.hp = q.max = 9; q.side = Actor.NEUTRAL; q.x = t.x + Math.sin(k * Math.PI / 4); q.z = t.z + Math.cos(k * Math.PI / 4); s.actors.add(q); }
            }
            double l = none ? 0 : h.actor.dist(t);
            if (l > 18) far++;
            h.actor.hp = 2;
            s.unleash(h.actor);
            int i = 0, turns = 0;
            for (; i < 20 * 240 && h.actor != null && h.actor.beast; i++) { s.tick(); if (i > 100 && s.fight == null) break; }
            n++; worst = Math.max(worst, i); if (seen[0] > 0) doors++; if (seen[1] > 0) leaps++; if (seen[2] > 0) rats++;
            boolean ok = h.actor != null && !h.actor.beast && (none ? seen[2] == 1 : seen[2] == 0 && t.down);
            if (!ok) { bad++; System.out.println("GAME BAD BEAST " + p + " case " + c + " after " + i / 20 + " s, distance " + l + " -> " + (none ? 0 : h.actor.dist(t)) + " beast " + h.actor.beast + " fight " + (s.fight != null) + " rat " + seen[2] + " eaten " + (t != null && t.down)); }
        }
        System.out.println("GAME beasts " + n + ": farther than 18 m " + far + ", through doors " + doors + ", leaps " + leaps + ", rats " + rats + ", longest " + worst / 20 + " s, never sober " + bad);
        // hiding places: one try for each hero in a turn of the night, a failure hurts, a bad one can bring down the wounded
        int won = 0, hurt = 0, fell = 0, again = 0, odd = 0;
        for (int g = 0; g < 300; g++) {
            Session s = new Session((to, k, o) -> {}, g);
            UUID u = new UUID(1, 1);
            s.join(u, "A");
            s.act(u, Session.o("a", "create", "name", "A", "clan", g % 4, "ready", true));
            for (int i = 0; i < 100; i++) s.tick();
            s.jump("aurora");
            for (int i = 0; i < 200; i++) s.tick();
            Hero h = s.heroes.get(u);
            s.fight = null; s.actors.removeIf(e -> e != h.actor); h.node = null; h.hunger = 0;
            if (g % 2 == 0) h.actor.hp = h.hp = 3;
            Scene.Thing t = null;
            for (Scene.Thing q : s.scene.things) if (q.kind.equals("cache") && q.id.endsWith("3")) t = q;
            int hp = h.actor.hp;
            s.use(h, t, "use");
            if (s.used.contains(t.id)) { won++; continue; }
            if (h.actor.hp < hp) hurt++; else odd++;
            if (h.actor.down) { fell++; continue; }
            hp = h.actor.hp;
            for (int i = 0; i < 20; i++) s.use(h, t, "use");
            if (s.used.contains(t.id) || h.actor.hp != hp) odd++;
            s.turn++;
            h.hunger = 0; h.actor.hp = h.hp = h.actor.max; s.use(h, t, "use");
            if (s.used.contains(t.id) || h.actor.hp < h.actor.max) again++; else odd++;
        }
        System.out.println("GAME hiding places 300: opened " + won + ", hurt " + hurt + ", fell " + fell + ", another try next turn " + again + ", wrong " + odd);
        if (bad + odd > 0) System.exit(1);
    }
}
