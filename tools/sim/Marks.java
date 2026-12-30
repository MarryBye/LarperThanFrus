package com.larper.wod.game;

import java.util.*;

/** What the marks of the Masquerade do: witnesses, cameras, the dead of the city, the empty street, the ends of the night. */
public final class Marks {

    static boolean bad;
    static final String[] ALL = "club metro forest clinic morgue refuge flat station opera pavilion aurora crypt".split(" ");

    static void say(boolean ok, String t) {
        bad |= !ok;
        System.out.println((ok ? "" : "GAME ") + t);
    }

    static Session at(int party, long seed, String place) {
        Session s = Ways.game(party, seed, new HashMap<>());
        s.jump(place);
        for (int i = 0; i < 30; i++) s.tick();
        return s;
    }

    static int civs(Session s) {
        int n = 0;
        for (Actor a : s.actors) if (Session.innocent(a) && !a.down) n++;
        return n;
    }

    public static void main(String[] args) {
        // cameras
        StringBuilder t = new StringBuilder("cameras least/most, no way to the computer:");
        boolean ok = true;
        for (String p : ALL) {
            int lo = 99, hi = 0, lost = 0, want = Story.ROOT.getAsJsonObject("cams").has(p) ? Story.ROOT.getAsJsonObject("cams").get(p).getAsInt() : 0;
            for (int k = 0; k < 25; k++) {
                Scene c = new Scene(p, k * 7717 + 3);
                lo = Math.min(lo, c.cams.size());
                hi = Math.max(hi, c.cams.size());
                Scene.Thing pc = c.thing("guardpc");
                if (want > 0 && pc == null) lost++;
                if (pc != null) {
                    for (Scene.Thing q : c.things) if (q.kind.equals("door")) c.open(q.id);
                    List<float[]> w = c.path(c.spawnX, c.spawnZ, pc.x, pc.z);
                    if (w.isEmpty() || Math.hypot(w.get(w.size() - 1)[0] - pc.x, w.get(w.size() - 1)[1] - pc.z) > 1.5) lost++;
                }
            }
            t.append(" ").append(p).append(" ").append(lo).append("/").append(hi).append("/").append(lost);
            ok &= lost == 0 && (want == 0 || lo >= Math.min(2, want));
        }
        say(ok, t.toString());
        // a witness
        t = new StringBuilder("one witness gone:");
        ok = true;
        for (int[] m : new int[][] { { 0, 1 }, { 2, 3 }, { 6, 7 }, { 8, 9 } }) {
            Session s = at(2, 11, "club");
            s.jump("marks:" + m[0]);
            Actor w = null, w2 = null;
            for (Actor a : s.actors) if (Session.innocent(a)) if (w == null) w = a; else w2 = a;
            s.told(w);
            int one = s.masq;
            s.told(w2);
            t.append(" ").append(m[0]).append("->").append(one).append("->").append(s.masq);
            ok &= one == m[1] && s.masq == m[1] + 1;
        }
        say(ok, t.toString());
        // the record
        t = new StringBuilder("record:");
        ok = true;
        for (int m : new int[] { 0, 4, 8, 9 }) for (int how = 0; how < 4; how++) {
            Session s = at(1, 17 + how, "station");
            Hero h = s.heroes.values().iterator().next();
            s.masq = m;
            Scene.Cam c = s.scene.cams.get(0);
            for (int i = 0; i < 700 && !s.taped; i++) {
                h.actor.path.clear();
                h.actor.claws = true;
                double far = 1.5 + i / 7 % 5 * 0.7, turn = Math.toRadians(c.yaw + (i / 35 % 5 - 2) * 14);
                h.actor.x = c.x + Math.sin(turn) * far;
                h.actor.z = c.z + Math.cos(turn) * far;
                s.fight = null;
                s.close(h);
                s.masq = m;
                s.tick();
            }
            if (!s.taped) System.out.println("  not taped, sees " + s.scene.sees(c.x, c.z, h.actor.x, h.actor.z) + " walk " + s.scene.walkable(h.actor.x, h.actor.z));
            ok &= s.taped;
            h.actor.claws = false;
            int on = s.masq;
            if (how == 0) s.tape(true);
            if (how == 1) s.tape(false);
            if (how == 2) s.backToTable();
            if (how == 3) {
                h.hunger = 0; // the Beast must not take the hand away from the keys
                s.jump("node:guardpc");
                s.act(h.id, Session.o("a", "choose", "n", 0));
                ok &= s.pc == 1 || s.pc == 2;
            }
            int end = s.masq;
            t.append(" ").append(m).append("->").append(on).append("->").append(end).append(how == 0 ? "(wiped)" : how == 1 ? "(locked)" : how == 2 ? "(left)" : "(asked)");
            ok &= on == Math.min(Math.max(9, m), m + 2) && (how == 0 ? end == m : how == 3 ? end == (s.pc == 1 ? m : Math.min(10, m + 2)) : end == Math.min(10, m + 2));
        }
        say(ok, t.toString());
        // the dead who live here
        for (int m : new int[] { 0, 3, 6 }) for (String path : new String[] { "mercy", "none", "blood" }) {
            Map<String, Integer> n = new TreeMap<>();
            int early = 0;
            for (int k = 0; k < 60; k++) {
                Session s = at(1, 900 + k * 31, "station");
                Hero h = s.heroes.values().iterator().next();
                s.masq = m;
                if (path.equals("blood")) s.kills = 12;
                if (path.equals("mercy")) s.spared = 12;
                boolean folk = k % 2 == 0;
                s.actors.removeIf(a -> a.hero == null);
                s.later.clear();
                Actor v = s.foe("hound", "dead", h.actor.x, h.actor.z + 5, 180), v2 = s.foe("hound", "dead", h.actor.x + 1.5, h.actor.z + 5, 180);
                float[] q = s.free(h.actor.x + 2, h.actor.z + 2, null);
                Actor civ = folk ? s.spawn("civ" + 7000 + k, "civ1", "Прохожий", q[0], q[1], 0) : null;
                if (civ != null) civ.still = true;
                String end = "nothing";
                for (int i = 0; i < 20 * 60 && end.equals("nothing"); i++) {
                    s.stirred = true;
                    s.tick();
                    if (s.fight != null) {
                        end = "fight";
                        if (folk && i < 20 * 24) early++;
                    } else if ("watch".equals(v.key)) end = v.side == 2 ? s.calls(v) : end;
                }
                n.merge((folk ? "seen:" : "alone:") + end, 1, Integer::sum);
            }
            int f = n.getOrDefault("alone:fight", 0);
            say(early == 0 && (m == 6 ? n.getOrDefault("alone:fight", 0) == 30 && n.getOrDefault("seen:fight", 0) == 30 : f < 30), "vampires, marks " + m + ", path " + path + ": " + n + ", struck before witnesses at once " + early);
        }
        Map<String, Integer> met = new TreeMap<>();
        for (String p : ALL) for (int k = 0; k < 12; k++) {
            Session s = at(1, 70 + k * 13, p);
            Hero h = s.heroes.values().iterator().next();
            Actor v = null;
            for (Actor a : s.actors) if (a.side == 1 && !a.human && Story.obj("foes", a.kind) != null && Story.obj("foes", a.kind).has("veil")) v = a;
            if (v == null) continue;
            float[] q = s.free(v.x + 2.5, v.z, null);
            h.actor.x = q[0];
            h.actor.z = q[1];
            s.stirred = true;
            String end = "nothing";
            for (int i = 0; i < 400 && end.equals("nothing"); i++) {
                s.tick();
                if (s.fight != null) end = "fight";
                else if ("watch".equals(v.key)) end = s.calls(v);
            }
            if (end.equals("fight") && k < 3) { StringBuilder w = new StringBuilder("  " + p + " " + v.group + ":"); for (Actor a : s.actors) if (a.group.equals(v.group)) w.append(" " + a.kind + (a.starved() ? "(dry)" : "") + (a.chief ? "(chief)" : "") + (a.hunts ? "(hunts)" : "")); System.out.println(w + " fights with " + s.used.contains("mood:" + v.group + s.turn)); }
            met.merge(p + " " + end, 1, Integer::sum);
        }
        say(met.size() > 4, "vampires where they live: " + met);
        // the empty street
        int all = 0, came = 0, won = 0, there = 0, lost = 0;
        for (int m : new int[] { 2, 6, 8 }) for (int party : new int[] { 1, 3, 8 }) for (int k = 0; k < 4; k++) for (int lose = 0; lose < 2; lose++) {
            Session s = Ways.game(party, 40 + k * 17 + m, new HashMap<>());
            s.masq = m;
            int turn = s.turn;
            s.jump("waylay:metro");
            all++;
            boolean war = false;
            for (int i = 0; i < 20 * 90 && !war; i++) {
                s.tick();
                for (Hero h : s.heroes.values()) if (h.node != null && i % 20 == 0) s.act(h.id, Session.o("a", "choose", "n", 0));
                war = s.fight != null;
            }
            if (!war) continue;
            came++;
            if (lose == 0) {
                for (int i = 0; i < 5 && s.fight != null; i++) s.jump("win");
                won++;
            } else for (Hero h : s.heroes.values()) s.damage(h.actor, 9999, null);
            boolean on = false;
            for (int i = 0; i < 20 * 70 && !on; i++) {
                s.tick();
                for (Hero h : s.heroes.values()) if (h.node != null && i % 20 == 0) s.act(h.id, Session.o("a", "choose", "n", 0));
                on = s.scene != null && s.scene.name.equals("metro");
            }
            if (on && s.turn == turn) if (lose == 0) there++;
            else lost++;
            else System.out.println("  street " + m + "/" + party + " lose " + lose + " stuck in " + (s.scene == null ? s.phase : s.scene.name) + " turn " + turn + ">" + s.turn + " fight " + (s.fight != null) + " masq " + s.masq);
        }
        say(came == all && there == won && lost == all - won, "street: " + all + ", caught " + came + ", went on after a victory " + there + "/" + won + ", after a defeat " + lost);
        // the ends
        Map<String, Set<String>> ends = new TreeMap<>();
        for (String e : Story.ROOT.getAsJsonObject("fall").entrySet().stream().map(Map.Entry::getKey).toArray(String[]::new)) for (int m : new int[] { 0, 6, 9 }) for (int k = 0; k < 6; k++) {
            Session s = Ways.game(1, 5 + k, new HashMap<>());
            boolean talk = e.equals("prince") || e.equals("anarch");
            s.masq = m;
            s.jump(talk ? "last:" + e : "roof");
            for (int i = 0; i < 20; i++) s.tick();
            s.masq = m;
            if (talk) {
                for (Actor a : s.actors) if (a.side == 1) a.down = true;
                s.fight = null;
            } else s.mission = null;
            s.conclude(e);
            for (int i = 0; i < 20 * 40 && s.ending.isEmpty(); i++) {
                s.tick();
                for (Hero h : s.heroes.values()) if (h.node != null && i % 10 == 0) s.act(h.id, Session.o("a", "choose", "n", k % Math.max(1, h.options.length)));
                if (s.fight != null) {
                    ends.computeIfAbsent(e + " " + m, x -> new TreeSet<>()).add("(fight)");
                    break;
                }
            }
            if (!s.ending.isEmpty()) ends.computeIfAbsent(e + " " + m, x -> new TreeSet<>()).add(s.ending);
        }
        ok = true;
        for (String e : new ArrayList<>(ends.keySet())) if (!e.endsWith(" 0")) ok &= !ends.get(e).equals(ends.get(e.split(" ")[0] + " 0")) || e.equals("friend 6");
        ok &= ends.size() == Story.ROOT.getAsJsonObject("fall").entrySet().size() * 3;
        say(ok, "ends by marks: " + ends);
        System.exit(bad ? 1 : 0);
    }
}
