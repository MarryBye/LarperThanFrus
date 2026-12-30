package com.larper.wod.game;
import java.util.*;
import com.google.gson.*;

/** A closed door between a hero and a foe: the hero must be able to open it in his turn, and the foe must come through. */
public class Doors {
    public static void main(String[] a) {
        int n = 0, bad = 0;
        for (String p : "club metro forest clinic roof morgue refuge flat station opera pavilion aurora crypt".split(" ")) for (Scene.Thing d0 : new Scene(p, 7).things) if (d0.kind.equals("door")) for (int side = -1; side < 2; side += 2) for (int who = 0; who < 2; who++) {
            Session s = new Session((to, k, o) -> {}, 7);
            UUID u = new UUID(1, 1);
            s.join(u, "A");
            s.act(u, Session.o("a", "create", "name", "A", "clan", 0, "ready", true));
            for (int i = 0; i < 100; i++) s.tick();
            s.jump(p);
            for (int i = 0; i < 200; i++) s.tick();
            Scene.Thing d = s.scene.thing(d0.id);
            if (d == null || s.isOpen(d.id)) continue;
            boolean ax = d.door.x1 - d.door.x0 > 1;
            float[][] q = new float[2][];
            for (int k = 0; k < 2; k++) for (double r = 1; r < 4 && q[k] == null; r += 0.25) { double e = (k == 0 ? side : -side) * r, x = d.x + (ax ? 0 : e), z = d.z + (ax ? e : 0); if (s.scene.walkable(x, z)) q[k] = new float[] { (float) x, (float) z }; }
            if (q[0] == null || q[1] == null) continue;
            Hero h = s.heroes.get(u);
            Actor foe = null;
            for (Actor e : s.actors) if (e.side == Actor.ENEMY && !e.down && !"deer rat wolf dog".contains(e.model)) foe = e;
            if (foe == null) for (Actor e : s.actors) if (e.hero == null && !e.down && e.human) foe = e;
            if (foe == null) continue;
            Actor f = foe;
            s.fight = null; s.actors.removeIf(e -> e != h.actor && e != f);
            for (Actor e : s.actors) e.path.clear();
            h.node = null;
            h.actor.x = q[0][0]; h.actor.z = q[0][1]; f.x = q[1][0]; f.z = q[1][1]; f.gun = false; f.sheet = new Sheet(); f.sheet.actor = f; f.max = f.hp = 90; h.actor.max = h.actor.hp = 90;
            s.hostile(f);
            List<float[]> w = s.scene.path(f.x, f.z, h.actor.x, h.actor.z);
            if (!w.isEmpty() && h.actor.dist(w.get(w.size() - 1)[0], w.get(w.size() - 1)[1]) < 1.3) continue; // there is a way round
            s.startFight(h.actor, f, f.group);
            if (s.fight == null) continue;
            n++;
            int t = 0;
            for (; t < 20 * 400 && !s.isOpen(d.id); t++) {
                s.tick();
                if (s.fight == null) break;
                if (t % 5 == 0 && s.fight.turn(h.actor)) s.act(u, who == 0 ? Session.o("a", "do", "id", d.id, "act", t % 10 == 0 ? "open" : "break") : Session.o("a", "end"));
            }
            if (!s.isOpen(d.id)) { bad++; System.out.println("GAME DOOR STAYS SHUT " + p + " " + d.id + " " + (who == 0 ? "hero" : "foe " + f.model)); }
        }
        System.out.println("GAME doors in a fight: " + n + " cases, shut for good " + bad);
        if (bad > 0) System.exit(1);
    }
}
