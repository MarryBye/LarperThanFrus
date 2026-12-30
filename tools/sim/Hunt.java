package com.larper.wod.game;

import java.util.*;
import com.google.gson.*;

/** One more who breaks the Masquerade: every one of the list in every one of his places, every way it can end, and what the employer does then. */
public final class Hunt {
    static int bad;

    static void check(boolean ok, String t) {
        if (!ok) { bad++; System.out.println("GAME HUNT " + t); }
    }

    static Session game(int party, String who, String at, long seed) {
        for (long g = seed;; g++) {
            Session s = Ways.game(party, g, new HashMap<>());
            if (!s.fill("{prey_name}", null).equals(who)) continue;
            JsonObject b = null;
            for (JsonElement e : Story.list("breakers")) if (Story.str(e.getAsJsonObject(), "name").equals(who)) b = e.getAsJsonObject();
            for (JsonElement e : b.getAsJsonArray("places")) if (!e.getAsString().equals(at)) s.visited.add(e.getAsString());
            return s;
        }
    }

    static Actor find(Session s) {
        for (Actor a : s.actors) if ("prey".equals(a.key)) return a;
        return null;
    }

    public static void main(String[] x) {
        int n = 0, far = 0;
        Map<String, Integer> how = new TreeMap<>();
        for (JsonElement e : Story.list("breakers")) for (JsonElement p : e.getAsJsonObject().getAsJsonArray("places")) for (String end : "dead taken bribe left late".split(" ")) {
            String who = Story.str(e.getAsJsonObject(), "name"), at = p.getAsString(), id = who + " " + at + " " + end;
            int party = 1 + n++ % 8;
            Session s = game(party, who, at, n * 31L);
            Hero h = s.heroes.values().iterator().next();
            check(s.is("prey:free", null), id + ": nobody can hear of him");
            if (end.equals("late")) { // heard at the table and never met
                s.run("prey:job", null);
                int m = s.masq;
                s.advanceTo(10);
                for (int i = 0; i < 800; i++) s.tick();
                check(s.masq == m + 1, id + ": the promise was forgotten " + m + " " + s.masq);
                continue;
            }
            s.run(n % 2 == 0 ? "prey:job" : "prey:known", null);
            check(!s.is("prey:free", null), id + ": heard twice");
            s.voteKind = null;
            s.go(at);
            for (int i = 0; i < 60; i++) s.tick();
            Actor a = find(s);
            if (a == null) { check(false, id + ": is not there"); continue; }
            check(a.side == Actor.NEUTRAL && a.chief && a.sheet.moves().size() > 2 && a.sheet.worn[0] != null, id + ": is not ready");
            double way = s.way(h.actor, a.x, a.z);
            check(way < 99, id + ": no way to him");
            if (way > 12) far++;
            s.fight = null;
            s.actors.removeIf(q -> q.side == Actor.ENEMY);
            for (Hero q : s.heroes.values()) { q.items.clear(); q.xp = 0; }
            int vitae = 0, bag = h.bag.size();
            if (end.equals("dead")) { h.actor.x = a.x; h.actor.z = a.z;
                s.talk(h, a, "br_fight");
                for (int i = 0; i < 12; i++) s.tick();
                check(s.fight != null && s.fight.has(a) && a.side == Actor.ENEMY, id + ": does not fight");
                s.damage(a, 999, h.actor);
                for (int i = 0; i < 200; i++) s.tick();
            } else if (end.equals("taken")) s.talk(h, a, "br_yield");
            else if (end.equals("bribe")) {
                s.talk(h, a, "br_price");
                s.run("prey:bribe", h);
                check(h.items.contains("vitae") && h.bag.size() == bag + 1, id + ": pays nothing");
            }
            for (int i = 0; i < 20 * 40; i++) s.tick();
            s.fight = null;
            if (!end.equals("dead") && !end.equals("left")) check(find(s) == null || find(s).flee, id + ": still stands there");
            for (Hero q : s.heroes.values()) { q.items.clear(); s.close(q); }
            bag = h.bag.size();
            int xp = h.xp, masq = s.masq;
            s.backToTable();
            if (end.equals("left") || end.equals("bribe")) {
                check(!"prey".equals(s.voteKind), id + ": paid for nothing");
                check(!s.is("prey:free", null), id + ": can be heard of again");
                masq = s.masq;
                s.advanceTo(10);
                for (int i = 0; i < 800; i++) s.tick();
                check(s.masq == masq + (end.equals("bribe") || n % 2 == 0 ? 1 : 0), id + ": the council, marks " + masq + " " + s.masq);
            } else {
                check("prey".equals(s.voteKind), id + ": no thanks, " + s.voteKind);
                if (!"prey".equals(s.voteKind)) continue;
                int k = n % 3, turn = s.turn;
                s.masq = 5;
                for (UUID u : new ArrayList<>(s.heroes.keySet())) s.act(u, Session.o("a", "vote", "n", k));
                for (int i = 0; i < 200 && "prey".equals(s.voteKind); i++) s.tick();
                String got = k == 0 ? "vitae" : k == 1 ? "thing" : "word";
                how.merge(got, 1, Integer::sum);
                for (Hero q : s.heroes.values()) check(k == 0 ? q.items.contains("vitae") : k != 1 || q.bag.size() > 0, id + ": " + q.name + " got no " + got);
                check(k != 2 || s.masq == 3, id + ": the word of the court " + s.masq);
                check(h.xp > xp || h.level > 1, id + ": learned nothing");
                check(s.turn == turn + 1, id + ": the night stands still " + turn + " " + s.turn);
            }
        }
        System.out.println("hunt: " + n + " meetings, far from the door " + far + ", thanks " + how + ", wrong " + bad);
        System.exit(bad > 0 ? 1 : 0);
    }
}
