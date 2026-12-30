package com.larper.wod.game;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

/** Those who are not heroes talk to each other: about the bus and the rent, or in half words about older things. Nothing of the rules depends on it. */
final class Gossip {

    private static final JsonObject ALL = Story.ROOT.getAsJsonObject("gossip"), WHO = ALL.getAsJsonObject("who"), TALK = ALL.getAsJsonObject("talk");
    private static final int MOST = 3;
    /** How far from a hero it still makes sense to speak. */
    private static final double HEARD = 19;

    private static final class Talk {

        Actor a, b;
        JsonArray lines;
        int n, at, until;
        double yawA, yawB;
        boolean walking;
    }

    private final Session s;
    /** Numbers of its own: talk must not move the dice of the game. */
    private final Random rnd = new Random();
    private final List<Talk> talks = new ArrayList<>();
    private final Map<Actor, Integer> silent = new HashMap<>();
    private final List<Object> told = new ArrayList<>();
    /** How many were begun, for the checks. */
    int begun;

    Gossip(Session s) {
        this.s = s;
    }

    void clear() {
        talks.clear();
        silent.clear();
    }

    static String kind(Actor a) {
        return Story.str(WHO, a.model);
    }

    private boolean free(Actor a) {
        if (a.hero != null || a.down || a.panic || a.flee || a.beast || a.hunts || a.sitting || a.rising || a.bleeding || a == s.ward || a.notice > 0.15F || a.search > s.ticks || a.side != Actor.NEUTRAL && a.side != Actor.ENEMY || kind(a).isEmpty()) return false;
        for (Hero h : s.heroes.values()) if (h.partner == a) return false;
        return true;
    }

    private double heard(Actor a) {
        double d = 99;
        for (Hero h : s.heroes.values()) if (h.actor != null) d = Math.min(d, h.actor.dist(a));
        return d;
    }

    private JsonArray topic(Actor a, Actor b) {
        List<String> keys = new ArrayList<>();
        String k = kind(a) + (b == null ? "" : " " + kind(b));
        keys.add(k);
        if (b != null) {
            keys.add(k + " " + s.scene.name);
            if (s.masq > 2) keys.add(k + " fear");
        }
        List<JsonArray> l = new ArrayList<>();
        for (String q : keys) if (TALK.has(q)) for (JsonElement e : TALK.getAsJsonArray(q)) for (int i = q.equals(k) ? 1 : 0; i < 2; i++) l.add(e.getAsJsonArray()); // what belongs to the place comes twice as often
        List<JsonArray> fresh = new ArrayList<>(l);
        fresh.removeAll(told);
        if (fresh.isEmpty()) fresh = l;
        if (fresh.isEmpty()) return null;
        JsonArray t = fresh.get(rnd.nextInt(fresh.size()));
        told.add(t);
        if (told.size() > 40) told.remove(0);
        return t;
    }

    void tick() {
        if (s.fight != null || s.staged || s.scene == null || s.wombTurn > 0) {
            talks.clear();
            return;
        }
        for (Talk t : new ArrayList<>(talks)) if (!go(t)) {
            talks.remove(t);
            for (Actor a : new Actor[] { t.a, t.b }) if (a != null) {
                silent.put(a, s.ticks + 20 * (14 + rnd.nextInt(30)));
                if (free(a) && !t.walking && a.path.isEmpty()) a.yaw = a == t.a ? t.yawA : t.yawB;
            }
        }
        if (s.ticks % 20 == 7 && talks.size() < MOST) begin();
    }

    private boolean mates(Actor a, Actor b) {
        return a.mate == b || b.mate == a;
    }

    private void begin() {
        List<Actor> l = new ArrayList<>();
        for (Actor a : s.actors) if (free(a) && silent.getOrDefault(a, 0) < s.ticks && heard(a) < HEARD && (s.fight == null || !s.fight.has(a))) {
            boolean busy = false;
            for (Talk t : talks) busy |= t.a == a || t.b == a;
            if (!busy) l.add(a);
        }
        Collections.shuffle(l, rnd);
        for (Actor a : l) {
            if (rnd.nextInt(4) > 0) continue;
            Actor with = a.mate != null && l.contains(a.mate) ? a.mate : null;
            if (with == null) for (Actor b : l) {
                if (b == a || a.side != b.side || a.side == Actor.ENEMY && !a.group.equals(b.group) || a.dist(b) > (a.side == Actor.ENEMY ? 5 : 8) || !s.scene.sees(a.x, a.z, b.x, b.z)) continue;
                if (!TALK.has(kind(a) + " " + kind(b)) || with != null && with.dist(a) < b.dist(a)) continue;
                with = b;
            }
            if (with == null && (!kind(a).equals("folk") || a.mate != null || rnd.nextInt(3) > 0)) continue;
            JsonArray t = topic(a, with);
            if (t == null) continue;
            Talk q = new Talk();
            q.a = a;
            q.b = with;
            q.lines = t;
            q.yawA = a.yaw;
            q.yawB = with == null ? 0 : with.yaw;
            q.walking = with == null || mates(a, with);
            q.until = s.ticks + 20 * 9;
            q.at = s.ticks;
            if (!q.walking && a.side == Actor.NEUTRAL && !a.still && a.dist(with) > 1.7) {
                double d = a.dist(with);
                float[] p = s.free(with.x + (a.x - with.x) / d * 1.1, with.z + (a.z - with.z) / d * 1.1, a);
                a.rest = 0;
                s.go(a, p[0], p[1]);
            }
            talks.add(q);
            begun++;
            return;
        }
    }

    /** False when it is over. */
    private boolean go(Talk t) {
        if (!s.actors.contains(t.a) || !free(t.a) || t.b != null && (!s.actors.contains(t.b) || !free(t.b)) || heard(t.a) > HEARD + 6) return false;
        if (!t.walking) {
            t.b.rest = Math.max(t.b.rest, 25);
            t.b.face(t.a.x, t.a.z);
            if (t.n == 0 && t.a.side == Actor.NEUTRAL && t.a.dist(t.b) > 1.7 && !t.a.path.isEmpty()) return s.ticks < t.until; // still on his way over
            if (t.a.dist(t.b) > 5.5) return false;
            t.a.rest = Math.max(t.a.rest, 25);
            t.a.face(t.b.x, t.b.z);
        }
        if (s.ticks < t.at) return true;
        if (t.n >= t.lines.size()) return false;
        Actor by = t.b == null || t.n % 2 == 0 ? t.a : t.b;
        if (heard(by) > HEARD + 6) return false;
        String text = t.lines.get(t.n++)
            .getAsString();
        float time = 1.7F + text.length() * 0.055F;
        t.at = s.ticks + Math.round(time * 20) + 6;
        JsonObject o = Session.o("who", by.name, "t", text, "actor", by.id, "hero", -1, "npc", true, "low", (" " + Story.str(ALL, "low") + " ").contains(" " + kind(by) + " "));
        o.addProperty("time", time);
        s.all("chat", o);
        return true;
    }
}
