package com.larper.wod.game;
import java.util.*;

/** Lines of fire: nothing solid is ever shot through. */
public class Lines {
    public static void main(String[] a) {
        int all = 0, bad = 0; int[] lv = new int[4], low = new int[4];
        for (String p : "club metro forest clinic roof morgue refuge flat station opera pavilion aurora crypt elysium womb hearth".split(" ")) {
            Scene s = new Scene(p, 7);
            for (Scene.Thing t : s.things) if (t.kind.equals("door")) s.open(t.id);
            Random r = new Random(5); int n = 0;
            for (int i = 0; i < 400000 && n < 4000; i++) {
                double x0 = r.nextDouble() * s.w, z0 = r.nextDouble() * s.d, x1 = x0 + r.nextDouble() * 24 - 12, z1 = z0 + r.nextDouble() * 24 - 12, d = Math.hypot(x1 - x0, z1 - z0);
                if (d < 2 || d > 12 || !s.walkable(x0, z0) || !s.walkable(x1, z1) || !free(s, x0, z0)) continue; // nobody stands with his face in the end of a wall
                n++;
                int c = s.aim(x0, z0, x1, z1, 1.75, false); lv[c]++; low[s.aim(x0, z0, x1, z1, 1.75, true)]++;
                if (c < 3) { // an independent check with small steps: at least one of the rays must stay in the air
                    boolean ok = false; double ux = (z1 - z0) / d * 0.22, uz = -(x1 - x0) / d * 0.22;
                    for (int k = 0; k < 4 && !ok; k++) { int e = k == 1 ? 1 : k == 2 ? -1 : 0; ok = air(s, x0, s.height(x0, z0) + 1.5, z0, x1 + ux * e, s.height(x1, z1) + 1.75 * (k == 0 ? .92 : k < 3 ? .68 : .4), z1 + uz * e); }
                    if (!ok) { bad++; if (bad < 6) System.out.println("GAME THROUGH A WALL " + p + " " + x0 + " " + z0 + " " + x1 + " " + z1); }
                }
            }
            all += n;
        }
        System.out.println("GAME lines of fire " + all + ": open/half/most/none " + Arrays.toString(lv) + " crouched " + Arrays.toString(low) + ", through walls " + bad);
        // the number on the screen against real throws, and a shot at a wall that must cost nothing
        for (String p : "metro clinic club".split(" ")) {
            Session s = new Session((to, k, o) -> {}, 7); UUID u = new UUID(1, 1); s.join(u, "A");
            s.act(u, Session.o("a", "create", "name", "A", "clan", 0, "ready", true));
            for (int i = 0; i < 100; i++) s.tick(); s.jump(p); for (int i = 0; i < 100; i++) s.tick(); s.jump("range");
            Hero h = s.heroes.get(u); StringBuilder out = new StringBuilder("GAME shots in the " + p + ":"); Set<Integer> seen = new TreeSet<>();
            for (int i = 0; i < 400 && (s.fight == null || !s.fight.turn(h.actor)); i++) s.tick();
            if (s.fight == null || !s.fight.turn(h.actor)) { System.out.println("GAME BAD no turn in the " + p); bad++; continue; }
            for (int i = 0; i < 40; i++) s.tick();
            for (Actor e : new ArrayList<>(s.actors)) if (e.hero == null) {
                int c = Fight.shade(s, h.actor, e); seen.add(c);
                if (c == 3) { // every way to hurt him from here
                    int hp = e.hp, skip = e.skip, act = s.fight.state(h).get("act").getAsInt(); h.items.add("molotov");
                    s.act(u, Session.o("a", "attack", "to", e.id)); s.act(u, Session.o("a", "do", "id", "#" + e.id, "act", "attack")); s.act(u, Session.o("a", "item", "item", "molotov", "to", e.id));
                    boolean same = e.hp == hp && s.fight.state(h).get("act").getAsInt() == act && h.items.remove("molotov");
                    out.append(" wall ").append(same ? "refused" : "SHOT"); if (!same) bad++;
                    for (int clan = 0; clan < 4; clan++) for (int i = 0; i < 2; i++) { if (clan == 0 || clan == 2 || clan == 1 && i == 0 || clan == 3 && i == 1) continue; h.clan = clan; h.hunger = 0; s.act(u, Session.o("a", "skill", "i", i, "to", e.id)); if (e.skip != skip || e.mad || e.hp != hp || s.fight.state(h).get("act").getAsInt() != act) { bad++; out.append(" SPELL " + clan + i); } }
                    h.clan = 0; continue;
                }
                int say = s.fight.chance(h.actor, e, c), hit = 0, n = 4000;
                for (int i = 0; i < n; i++) { h.hunger = 0; h.actor.scared = 0; if (Fight.strike(s, h.actor, e, 0, 0, false, "shoot") > 0) hit++; }
                int real = Math.round(100F * hit / n); out.append(" cover ").append(c).append(" says ").append(say).append("% throws ").append(real).append("%;");
                if (Math.abs(real - say) > 3) { bad++; out.append(" WRONG"); }
            }
            if (seen.size() < 4) { bad++; out.append(" BAD only covers " + seen); }
            System.out.println(out);
        }
        if (bad > 0) System.exit(1);
    }
    /** A palm of air around the head. */
    static boolean free(Scene s, double x, double z) { double y = s.height(x, z) + 1.5; return air(s, x - .1, y, z, x + .1, y, z) && air(s, x, y, z - .1, x, y, z + .1); }

    static boolean air(Scene s, double x0, double y0, double z0, double x1, double y1, double z1) {
        for (double t = 0; t <= 1; t += 0.004) { double x = x0 + (x1 - x0) * t, y = y0 + (y1 - y0) * t, z = z0 + (z1 - z0) * t;
            for (Scene.Box b : s.boxes) if (b.door == null && x > b.x0 + .01 && x < b.x1 - .01 && z > b.z0 + .01 && z < b.z1 - .01 && y > b.y0 + .01 && y < b.y1 - .01) return false; }
        return true;
    }
}
