package com.larper.wod.game;

import java.util.*;

import com.google.gson.*;

/** A party that has just come and does nothing: whether anybody attacks, warns or runs from it, in every place, for one to eight players. */
public final class Start {

    public static void main(String[] args) {
        int bad = 0, runs = Integer.getInteger("runs", 40), secs = Integer.getInteger("secs", 40);
        boolean ask = System.getProperty("ask") != null;
        System.setProperty("wod.start", "1");
        Session.blind = true;
        int all = 0, hit = 0;
        for (String p : "club metro forest clinic roof morgue refuge flat station opera pavilion aurora crypt womb".split(" ")) {
            int fights = 0, warns = 0, saw = 0, early = 999, n = 0;
            double near = 0;
            for (int k = 0; k < runs; k++) for (int party : new int[] { 1, 2, 4, 8 }) {
                int[] c = new int[3];
                Session s = new Session((to, kind, o) -> {
                    if (!kind.equals("log") || !to.equals(new UUID(5, 0))) return;
                    String t = o.get("t").getAsString();
                    if (t.contains("требует уйти")) c[0]++;
                    if (t.contains(" бежит!")) c[1]++;
                }, k * 977L + party * 31 + p.hashCode());
                for (int i = 0; i < party; i++) {
                    UUID u = new UUID(5, i);
                    s.join(u, "S" + i);
                    s.act(u, Session.o("a", "create", "name", "S" + i, "clan", i % 4, "ready", true));
                }
                for (int i = 0; i < 40; i++) s.tick();
                s.turn = 2 + k % 8;
                s.masq = k % 7;
                if (k % 5 == 0) s.flags.add("cold");
                s.jump(p);
                double d = 99;
                for (Actor a : s.actors) if (a.side == Actor.ENEMY) for (Hero h : s.heroes.values()) if (s.scene.sees(a.x, a.z, h.actor.x, h.actor.z)) d = Math.min(d, a.dist(h.actor));
                near += Math.min(30, d);
                n++;
                for (int i = 0; i < 20 * secs; i++) {
                    s.tick();
                    if (s.fight != null) {
                        fights++;
                        early = Math.min(early, i / 20);
                        break;
                    }
                }
                warns += c[0] > 0 ? 1 : 0;
                saw += c[1] > 0 ? 1 : 0;
            }
            all += n;
            hit += fights;
            System.out.printf(Locale.ROOT, "%-9s arrivals %d: attacked %d%% (first after %ds), warned %d%%, witnesses %d%%, nearest foe in sight %.1f%n", p, n, fights * 100 / n, early, warns * 100 / n, saw * 100 / n, near / n);
            if (fights + warns + saw > 0) bad++;
        }
        System.out.println((bad > 0 && !ask ? "GAME " : "") + "arrivals " + all + ", attacked while standing still " + hit + ", places with trouble " + bad);
        System.exit(bad > 0 && !ask ? 1 : 0);
    }
}
