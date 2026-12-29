package com.larper.wod.game;
import java.util.*;

/** One hero is sent once to everybody and everything of every place: he either comes there or gives up, and never runs for ever. */
public class Chase {
    public static void main(String[] a) {
        int all = 0, bad = 0, came = 0; int longest = 0;
        for (String p : "club metro forest clinic morgue refuge flat station opera pavilion aurora crypt".split(" ")) {
            Session s = new Session((to, k, o) -> {}, 11); UUID u = new UUID(1, 1); s.join(u, "A");
            s.act(u, Session.o("a", "create", "name", "A", "clan", 0, "ready", true));
            for (int i = 0; i < 100; i++) s.tick(); s.jump(p); for (int i = 0; i < 100; i++) s.tick();
            Hero h = s.heroes.get(u); double x = h.actor.x, z = h.actor.z;
            List<String> refs = new ArrayList<>(); for (Actor q : s.actors) if (q.hero == null && q.side == Actor.NEUTRAL) refs.add("#" + q.id);
            for (Actor q : new ArrayList<>(s.actors)) if (q.side == Actor.ENEMY) s.actors.remove(q); // nobody comes in between
            for (Scene.Thing t : s.scene.things) if (t.kind.equals("door")) s.scene.open(t.id); else if (!t.kind.equals("npc") && !t.kind.equals("exit") && !t.kind.equals("trap")) refs.add(t.id);
            for (String r : refs) {
                if (s.scene == null || !s.scene.name.equals(p)) break;
                h.node = null; h.pendingId = null; h.actor.path.clear(); h.actor.x = x; h.actor.z = z; h.actor.hp = h.actor.max; h.actor.down = false; h.hunger = 1; s.fight = null;
                s.actors.removeIf(q -> q.side == Actor.ENEMY);
                all++; h.pendingId = r; h.pendingAct = r.startsWith("#") ? "talk" : "look"; int n = 0;
                for (; n < 20 * 180 && h.pendingId != null && s.scene != null; n++) { s.tick(); s.fight = null; h.hunger = 1; }
                longest = Math.max(longest, n);
                if (h.pendingId != null) { bad++; Actor q = s.byRef(r); System.out.println("GAME BAD " + p + " for ever after " + r + " " + (q == null ? s.scene.thing(r).label : q.name + " " + q.model + " path " + q.path.size() + " far " + (int) (q.dist(h.actor) * 10) / 10.0)); } else came++;
            }
        }
        System.out.println("GAME errands " + all + ": ended " + came + ", longest " + longest / 20 + " s, for ever " + bad);
        if (bad > 0) System.exit(1);
    }
}
