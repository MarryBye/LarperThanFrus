package com.larper.wod.game;

import java.util.*;
import com.google.gson.*;

/** Talks: everyone who has something to say is met somewhere, begins himself, the world stands still, the whole table listens, and the dead stay dead. */
public final class Talk {
    static int bad;

    static void check(boolean ok, String t) {
        if (!ok) { bad++; if (bad < 40) System.out.println("GAME TALK " + t); }
    }

    /** Presses the answer with these words, on every page in turn; how the night ends. */
    static String press(String place, String open, String had, String... words) {
        for (int seed = 0; seed < 40; seed++) {
            Map<UUID, JsonObject> page = new HashMap<>();
            Session s = new Session((to, k, o) -> { if (k.equals("dlg")) page.put(to, o); }, seed);
            UUID u = new UUID(6, 0); s.join(u, "E"); s.act(u, Session.o("a", "create", "name", "E", "clan", seed % 4, "ready", true));
            for (int i = 0; i < 40; i++) s.tick();
            Hero h = s.heroes.get(u); s.turn = 5; s.go(place);
            for (Actor q : new ArrayList<>(s.actors)) if (q.hero == null) s.actors.remove(q);
            if (had.equals("agent")) { float[] p = s.free(h.actor.x + 1, h.actor.z, null); Actor d = s.foe("agent", "x", p[0], p[1], 0); s.damage(d, 999, h.actor); s.fight = null; s.act(u, Session.o("a", "do", "id", "#" + d.id, "act", "search")); for (int i = 0; i < 60; i++) s.tick(); s.act(u, Session.o("a", "take", "n", "all")); s.act(u, Session.o("a", "shut")); }
            boolean ok = true;
            for (String w : words) {
                if (w.startsWith("@")) { s.talk(h, null, w.substring(1)); continue; }
                int n = -1; JsonArray l = page.containsKey(u) && page.get(u).has("o") ? page.get(u).getAsJsonArray("o") : new JsonArray();
                for (int i = 0; i < l.size(); i++) if (l.get(i).getAsString().contains(w)) n = i;
                if (n < 0) { ok = false; break; }
                s.act(u, Session.o("a", "choose", "n", n));
                for (int i = 0; i < 90 && s.ending.isEmpty() && (i < 14 || h.node == null); i++) s.tick();
            }
            if (ok && !s.ending.isEmpty() && s.ending.startsWith(open)) return s.ending;
        }
        return "";
    }

    /** The ends that bots hardly ever find. */
    static void rare() {
        String[] e = { press("aurora", "silence", "", "@au_radio", "крыша", "@flash", "начинайте"), press("aurora", "consensus", "agent", "@flash", "белый пропуск"), press("roof", "exiles", "", "@baron_doubt", "хвост уйдёт"), "" };
        for (int seed = 0; seed < 20 && e[3].isEmpty(); seed++) {
            Session s = new Session((to, k, o) -> { }, seed); UUID u = new UUID(6, 0); s.join(u, "E"); s.act(u, Session.o("a", "create", "name", "E", "clan", 0, "ready", true));
            for (int i = 0; i < 40; i++) s.tick();
            s.jump("last:" + (seed % 2 == 0 ? "train" : "dawn")); for (int i = 0; i < 4000 && (s.scene == null || s.mission == null); i++) { if (s.phase.equals("table") && i % 20 == 0) s.act(u, Session.o("a", "vote", "n", 0)); s.tick(); }
            for (Actor a : new ArrayList<>(s.actors)) if ("marcus".equals(a.key) && !a.down) { s.damage(a, 999, null); for (int i = 0; i < 100 && s.ending.isEmpty(); i++) s.tick(); e[3] = s.ending; }
        }
        System.out.println("rare ends: " + Arrays.toString(e));
        for (int i = 0; i < 4; i++) check(!e[i].isEmpty() && (i != 3 || e[i].equals("orphan")), "rare end " + i + " is out of reach " + e[i]);
    }

    public static void main(String[] x) {
        Map<UUID, JsonObject> page = new HashMap<>();
        Set<String> met = new TreeSet<>(), first = new TreeSet<>(), talkers = new TreeSet<>(), gone = new TreeSet<>();
        for (Map.Entry<String, JsonElement> e : Story.ROOT.getAsJsonObject("cast").entrySet()) if (e.getValue().getAsJsonObject().has("talk")) talkers.add(e.getKey());
        int talks = 0, heard = 0, nodes = 0, ends = 0;
        for (long seed = 1; seed < 25; seed++) for (String place : "club metro forest clinic roof morgue refuge flat station opera pavilion aurora crypt".split(" ")) {
            int party = 1 + (int) (seed % 4);
            page.clear();
            Session s = new Session((to, k, o) -> { if (k.equals("dlg")) page.put(to, o); }, seed * 977 + place.hashCode());
            for (int i = 0; i < party; i++) { UUID u = new UUID(6, i); s.join(u, "T" + i); s.act(u, Session.o("a", "create", "name", "T" + i, "clan", i % 4, "ready", true)); }
            for (int i = 0; i < 40; i++) s.tick();
            s.turn = 2 + (int) (seed % 7);
            String at = place + " " + seed + " party " + party;
            try { s.go(place); } catch (RuntimeException e) { check(false, at + " " + e); continue; }
            if (s.scene == null) continue;
            for (int i = 0; i < 20; i++) s.tick();
            Set<String> twice = new HashSet<>();
            for (Actor a : new ArrayList<>(s.actors)) if (a.key != null && talkers.contains(a.key) && !a.key.equals("friend") && !a.key.equals("watch") && !a.key.equals("shade")) check(twice.add(a.key), at + ": two of " + a.key);
            for (Actor a : new ArrayList<>(s.actors)) {
                if (a.key == null || !talkers.contains(a.key) || a.down || a.side == Actor.ENEMY || !s.actors.contains(a)) continue;
                met.add(a.key);
                for (Actor q : new ArrayList<>(s.actors)) if (q.side == Actor.ENEMY) s.actors.remove(q);
                if (s.fight != null || !s.phase.equals(Session.SCENE)) break;
                int k = 0;
                for (Hero h : s.heroes.values()) { if (h.actor == null) continue; float[] p = s.free(a.x + k % 3 - 1, a.z + 1.2 + k / 3, h.actor); h.actor.path.clear(); h.actor.x = p[0]; h.actor.z = p[1]; h.actor.sneak = false; h.node = null; h.host = null; h.partner = null; h.page = null; h.pendingId = null; k++; }
                Hero says = null;
                for (int i = 0; i < 60 && says == null; i++) { s.tick(); for (Hero h : s.heroes.values()) if (h.node != null && h.partner == a) says = h; }
                if (says != null) first.add(a.key);
                else {
                    Hero h = s.heroes.values().iterator().next();
                    s.act(h.id, Session.o("a", "do", "id", "#" + a.id, "act", "talk"));
                    for (int i = 0; i < 100 && says == null; i++) { s.tick(); for (Hero q : s.heroes.values()) if (q.node != null) says = q; }
                }
                if (says == null) continue;
                talks++;
                for (Hero h : s.heroes.values()) if (h.actor != null && !h.actor.down) { check(h == says || h.host == says, at + ": " + h.name + " does not listen to " + a.key); check(page.containsKey(h.id) && page.get(h.id).has("t"), at + ": " + h.name + " sees no words of " + a.key); heard++; }
                int t0 = s.ticks; double[] xy = { a.x, a.z };
                for (int i = 0; i < 40; i++) s.tick();
                check(s.ticks == t0 && a.x == xy[0] && a.z == xy[1], at + ": the world moves during the talk with " + a.key);
                for (int i = 0; i < 25 && says.node != null; i++) { nodes++; int n = says.options.length; s.act(says.id, Session.o("a", "choose", "n", n > 1 && i < 6 ? s.rnd.nextInt(n) : n - 1)); if (says.shop != null) s.act(says.id, Session.o("a", "shut")); for (int j = 0; j < 14; j++) s.tick(); }
                if (says.node != null) { s.act(says.id, Session.o("a", "close")); s.tick(); }
                check(says.node == null, at + ": no way out of " + a.key + " " + says.node);
                if (s.fight == null && s.phase.equals(Session.SCENE)) { t0 = s.ticks; for (Hero h : s.heroes.values()) { h.node = null; h.host = null; h.partner = null; h.page = null; } for (int i = 0; i < 5; i++) s.tick(); for (Hero h : s.heroes.values()) check(h.host == null || h.host.node != null, at + ": still listens to nobody"); }
                if (s.fight != null) break;
            }
            // whoever is killed does not come back
            if (s.fight == null && s.phase.equals(Session.SCENE) && s.ending.isEmpty()) for (Actor a : new ArrayList<>(s.actors)) if (a.key != null && a.hero == null && !a.down && a.side != Actor.ENEMY && talkers.contains(a.key) && a.key.matches("rocks|fedor|laura|broker|doctor|babka|zoya|orsini|director|kira|leshek|fence_.*|vera")) {
                Hero h = s.heroes.values().iterator().next();
                if (h.actor == null) break;
                s.damage(a, 9999, h.actor);
                check(s.flags.contains("dead_" + a.key), at + ": nobody remembers the death of " + a.key);
                s.fight = null;
                try { s.go(place.equals("club") ? "metro" : "club"); s.go(place); } catch (RuntimeException e) { break; }
                for (Actor q : s.actors) check(!a.key.equals(q.key) || q.down, at + ": " + a.key + " is alive again");
                gone.add(a.key); ends++;
                break;
            }
        }
        rare();
        Set<String> never = new TreeSet<>(talkers); never.removeAll(met);
        System.out.println("talks " + talks + ", heard by " + heard + ", pages turned " + nodes + ", killed and gone " + ends + " " + gone + "\nbegan themselves " + first + "\nnot met here " + never + "\ntalks: wrong " + bad);
        if (bad > 0) System.exit(1);
    }
}
