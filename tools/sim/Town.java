package com.larper.wod.game;

import java.util.*;
import com.google.gson.*;

/** The town lives: people walk in pairs, talk to one another near the heroes, fall silent in a fight, and move no dice of the game. */
public final class Town {
    static int bad;

    static void check(boolean ok, String t) {
        if (!ok) { bad++; if (bad < 40) System.out.println("GAME TOWN " + t); }
    }

    public static void main(String[] x) {
        int talks = 0, lines = 0, pairs = 0, close = 0, seen = 0; Map<String, Integer> by = new TreeMap<>(), kinds = new TreeMap<>(); Set<String> models = new TreeSet<>();
        for (String at : "club metro forest clinic roof station opera pavilion flat morgue refuge aurora crypt".split(" ")) for (int seed = 0; seed < 4; seed++) {
            List<JsonObject> chat = new ArrayList<>(); UUID u = new UUID(9, 0);
            Session s = new Session((to, k, o) -> { if (k.equals("chat") && o.has("npc") && u.equals(to)) chat.add(o); }, seed);
            s.join(u, "T"); s.act(u, Session.o("a", "create", "name", "T", "clan", seed, "ready", true));
            for (int i = 0; i < 40; i++) s.tick();
            Hero h = s.heroes.get(u); s.turn = 3; s.go(at);
            for (int i = 0; i < 40; i++) s.tick();
            List<Actor> two = new ArrayList<>(); for (Actor a : s.actors) { if (a.mate != null) two.add(a); if (a.model.startsWith("civ")) models.add(a.model); }
            pairs += two.size();
            // stands beside one after another, unseen and unhurt
            List<Actor> l = new ArrayList<>(); for (Actor a : s.actors) if (a.hero == null && !a.down && !Gossip.kind(a).isEmpty()) l.add(a);
            for (int i = 0; i < 2400 && s.fight == null && !l.isEmpty(); i++) {
                if (i % 400 == 0) { Actor a = l.get(i / 400 % l.size()); float[] p = s.free(a.x + 9, a.z, h.actor); h.actor.path.clear(); h.actor.x = p[0]; h.actor.z = p[1]; h.actor.sneak = true; }
                for (Actor a : s.actors) a.notice = Math.min(a.notice, 0.05F);
                h.node = null; h.page = null; int had = chat.size(); s.tick();
                if (i % 40 == 0) for (Actor a : two) if (a.mate != null) { seen++; if (a.dist(a.mate) < 2.6) close++; }
                if (chat.size() > had) for (Actor a : s.actors) if (a.id == chat.get(chat.size() - 1).get("actor").getAsInt()) { check(!a.down && a.hero == null, at + ": a wrong one speaks"); check(a.dist(h.actor) < 26, at + ": talk nobody can hear"); kinds.merge(Gossip.kind(a), 1, Integer::sum); }
            }
            talks += s.gossip.begun; lines += chat.size(); by.merge(at, s.gossip.begun, Integer::sum);
            for (JsonObject o : chat) check(o.get("t").getAsString().length() < 110 && !o.get("t").getAsString().isEmpty(), at + ": a line does not fit " + o.get("t"));
            Actor foe = null; for (Actor a : s.actors) if (a.side == Actor.ENEMY && !a.down) foe = a;
            if (foe != null && s.fight == null) { float[] p = s.free(foe.x + 2, foe.z, h.actor); h.actor.x = p[0]; h.actor.z = p[1]; s.damage(foe, 1, h.actor); }
            for (int i = 0; i < 3; i++) s.tick();
            int n = chat.size(); for (int i = 0; i < 200 && s.fight != null; i++) { s.tick(); if (s.fight != null) check(chat.size() == n, at + ": gossip in a fight"); }
        }
        check(talks > 60, "hardly anybody talks: " + talks); check(pairs > 10, "nobody walks in two: " + pairs); check(close * 10 >= seen * 7, "pairs fall apart: " + close + " of " + seen); check(models.size() > 12, "few faces: " + models); check(kinds.size() > 5, "few kinds talk: " + kinds);
        System.out.println("town: talks " + talks + " " + by + ", lines " + lines + " " + kinds + ", pairs " + pairs + " together " + close + "/" + seen + ", people " + models.size() + "; wrong " + bad);
        if (bad > 0) System.exit(1);
    }
}
