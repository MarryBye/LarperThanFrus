package com.larper.wod.game;

import java.util.*;
import com.google.gson.*;

/** The man at the door of the club, people who see a hand on what is not its own, and what the city hears of: witnesses, cameras, murder. */
public final class Post {
    static int bad;

    static void check(boolean ok, String t) {
        if (!ok) { bad++; System.out.println("GAME POST " + t); }
    }

    static List<String> said = new ArrayList<>();

    static Session at(String place, int seed, int clan) {
        said.clear(); UUID u = new UUID(9, 0);
        Session s = new Session((to, k, o) -> { if (k.equals("say") && o.has("actor")) said.add(o.get("t").getAsString()); }, seed);
        s.join(u, "T"); s.act(u, Session.o("a", "create", "name", "T", "clan", clan, "ready", true));
        for (int i = 0; i < 40; i++) s.tick();
        s.turn = 3; s.go(place); for (int i = 0; i < 20; i++) s.tick();
        s.stirred = true; hero(s).hunger = 1; return s;
    }

    static Hero hero(Session s) { return s.heroes.values().iterator().next(); }
    static Actor one(Session s, String key) { for (Actor a : s.actors) if (key.equals(a.key)) return a; return null; }
    static void put(Session s, Actor a, double x, double z) { float[] p = s.free(x, z, a); a.path.clear(); a.x = p[0]; a.z = p[1]; }
    static void run(Session s, int n) { Hero h = hero(s); for (int i = 0; i < n && s.scene != null; i++) { s.stirred = true; h.hunger = 1; s.tick(); } }
    /** Only those who are named stay. */
    static void alone(Session s, String... keep) { s.actors.removeIf(a -> a.hero == null && !Arrays.asList(keep).contains(a.key)); s.later.clear(); }

    public static void main(String[] x) {
        for (int seed = 1; seed < 9; seed++) {
            // he speaks first, then again and again, then he has had enough
            Session s = at("club", seed, 2); Hero h = hero(s); alone(s, "fedor"); Actor f = one(s, "fedor"); Scene.Thing d = s.scene.thing("club_front");
            put(s, h.actor, d.x, d.z + 1.4); run(s, 30);
            check(h.node != null && h.partner == f, seed + ": he lets a stranger walk up to the door");
            s.close(h); said.clear(); int fight = -1;
            for (int i = 0; i < 20 * 90 && fight < 0; i++) { if (h.node != null) s.close(h); h.actor.path.clear(); if (h.actor.dist(d.x, d.z) > 2) put(s, h.actor, d.x, d.z + 1.4); run(s, 1); if (s.fight != null) fight = i; }
            check(said.size() >= 4 && fight > 20 * 20, seed + ": at the door he said " + said.size() + ", fight at " + fight);
            // a hand on the lock, with the key too
            for (String how : new String[] { "pick", "break", "open" }) {
                s = at("club", seed, 2); h = hero(s); alone(s, "fedor"); f = one(s, "fedor"); s.used.add("hail:fedor"); if (how.equals("open")) h.items.add("keycard");
                put(s, h.actor, d.x, d.z + 1); run(s, 3); f.face(h.actor.x, h.actor.z);
                s.use(h, s.scene.thing("club_front"), how); check(!s.isOpen("club_front") && "fedor_hands".equals(h.node), seed + ": " + how + " the lock before his eyes, he " + h.node); s.close(h); f.face(h.actor.x, h.actor.z);
                s.use(h, s.scene.thing("club_front"), how); check(s.fight != null && !s.isOpen("club_front"), seed + ": the second time he does not fight, " + how);
            }
            // past him through an open door
            s = at("club", seed, 2); h = hero(s); alone(s, "fedor"); f = one(s, "fedor"); s.used.add("hail:fedor"); s.open("club_front"); put(s, h.actor, d.x, d.z + 3); f.face(h.actor.x, h.actor.z); s.go(h.actor, d.x, d.z - 9);
            boolean asked = false; for (int i = 0; i < 20 * 12 && !asked; i++) { run(s, 1); asked = "fedor_in".equals(h.node); }
            check(asked, seed + ": walked past him into the club"); s.close(h); for (int i = 0; i < 20 * 45 && s.fight == null; i++) run(s, 1); check(s.fight != null, seed + ": he lets them stay inside");
            s = at("club", seed, 2); h = hero(s); alone(s, "fedor"); f = one(s, "fedor"); s.flags.add("fedor_ok"); s.open("club_front"); put(s, h.actor, d.x, d.z - 2.2); run(s, 20 * 30); check(s.fight == null && h.node == null, seed + ": the invited are not left in peace " + h.node + " fight " + (s.fight != null) + " " + s.actors.size());
            // boxes before the eyes of people
            s = at("station", seed, 2); h = hero(s); alone(s); float[] p = s.free(h.actor.x + 2, h.actor.z, null); Actor c = s.spawn("civ777", "civ1", "Прохожий", p[0], p[1], 0); c.still = true; said.clear();
            for (int i = 0; i < 9; i++) { c.face(h.actor.x, h.actor.z); s.wrong(h, "box"); }
            check(new HashSet<>(said).size() >= 3 && said.size() == 9, seed + ": people look on, words " + said.size());
            int was = s.actors.size(); for (int i = 0; i < 20 * 40 && s.actors.size() == was; i++) { c.panic = false; run(s, 1); } check(s.actors.size() > was, seed + ": nobody comes when they call");
        }
        // a witness has to get beyond the edge, one mark for each
        int ran = 0, stay = 0; long far = 0; StringBuilder b = new StringBuilder();
        for (String place : "club metro forest clinic station opera pavilion flat morgue refuge aurora crypt".split(" ")) for (int seed = 1; seed < 4; seed++) {
            Session s = at(place, seed, 2); Hero h = hero(s); s.actors.removeIf(a -> a.hero == null && !Session.innocent(a)); s.later.clear(); s.masq = 0;
            Actor w = null; for (Actor a : s.actors) if (Session.innocent(a)) { w = a; break; } if (w == null) continue;
            Actor keep = w; s.actors.removeIf(a -> a.hero == null && a != keep); double x0 = w.x, z0 = w.z; w.panic = true; w.still = w.sitting = false; int i = 0; double lx = 0, lz = 0;
            for (; i < 20 * 120 && s.actors.contains(w); i++) { h.actor.hidden = true; s.later.clear(); lx = w.x; lz = w.z; run(s, 1); if (s.masq > 0 && s.actors.contains(w)) check(false, place + ": a mark before he is away"); }
            if (s.actors.contains(w)) { stay++; b.append(" ").append(place).append(" ").append((int) w.x).append("/").append((int) w.z); continue; }
            ran++; far += i; check(s.masq == 1, place + ": a witness costs " + s.masq);
            check(lx < 0 || lz < 0 || lx > s.scene.w || lz > s.scene.d || Math.hypot(lx - s.scene.spawnX, lz - s.scene.spawnZ) < 2, place + ": he was gone at " + (int) lx + " " + (int) lz);
        }
        check(ran > 20 && stay < 4, "witnesses who find no way out:" + b);
        // murder: in the street one mark, in a room none
        int open = 0, shut = 0;
        for (String place : "club station flat morgue opera".split(" ")) for (int seed = 1; seed < 4; seed++) for (int k = 0; k < 60; k++) {
            Session s = k == 0 || true ? at(place, seed, 2) : null; Random r = new Random(k * 31 + seed); double px = r.nextDouble() * s.scene.w, pz = r.nextDouble() * s.scene.d; if (!s.scene.walkable(px, pz)) continue; if (k > 12) break;
            Hero h = hero(s); alone(s); s.scene.cams.clear(); s.masq = 0; boolean street = s.street(px, pz);
            h.actor.x = px; h.actor.z = pz; float[] p = s.free(px + 1, pz, null); street = s.street(p[0], p[1]); Actor c = s.spawn("civ778", "civ1", "Прохожий", p[0], p[1], 0); s.hostile(c); s.damage(c, 99, h.actor);
            check(s.masq == (street ? 1 : 0), place + ": murder " + (street ? "in the street" : "behind walls") + " costs " + s.masq); if (street) open++; else shut++;
        }
        check(open > 5 && shut > 5, "streets " + open + " rooms " + shut);
        System.out.println("GAME posts: witnesses gone " + ran + " in " + far / Math.max(1, ran) / 20 + " s, stayed " + stay + b + "; murder in the street " + open + ", behind walls " + shut + "; wrong " + bad);
        if (bad > 0) System.exit(1);
    }
}
