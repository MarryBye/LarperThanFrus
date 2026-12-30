package com.larper.wod.game;

import java.util.ArrayDeque;
import java.util.Deque;

import com.google.gson.JsonArray;
import com.google.gson.JsonPrimitive;

/** Anybody who stands in a location: vampire of a player, bystander or enemy. */
public final class Actor {

    public static final int HERO = 0, ENEMY = 1, NEUTRAL = 2;

    public int id, side = NEUTRAL, hp = 5, max = 5, str = 2, dex = 2, cha = 2, wit = 2, armor, damage = 1, skip, scared;
    /** What the rules know about him; a hero is a sheet himself. */
    public Sheet sheet = new Sheet();
    /** key: id of the thing it came from, group: who fights together. */
    public String key, model, name, group = "";
    public double x, z, yaw, homeX, homeZ, patrolX, patrolZ;
    /** Which of the foes in the story it is. */
    public String kind = "";
    /** Let go alive: runs away and is gone. */
    public boolean flee;
    public boolean human = true, gun, down, sneak, claws, cover, mad, still, sitting, rising, bleeding;
    public Hero hero;
    /** Leads the others: harder to daze and to run from. */
    public boolean chief;
    /** Turned aside from every wound now; what he is worth as a teacher; the round in which a foreign will last took a turn from him. */
    int guard, worth, dazed = -9;
    boolean charm, summoned;
    /** The Beast has taken the body; it was nobody's enemy before; turns it has raged. */
    public boolean beast;
    boolean tame;
    int fury;
    /** Whom the Beast has smelt, how far he was at the last turn, and how many turns have brought it no nearer. */
    Actor prey;
    float trail;
    int balked;
    /** The powers an old eye can see in him. */
    public String magic = "";
    boolean hidden;
    /** Takes such careful aim that only a wall helps against it. */
    boolean steady;
    /** What lies in the pockets, and the things that can be seen from outside. */
    public final java.util.List<Gear> bag = new java.util.ArrayList<>();
    public final java.util.List<String> pocket = new java.util.ArrayList<>();
    public String look = "";

    /** What one can take from him: what broke with him stays, but not the parts that are fixed to it. */
    java.util.List<Gear> spoils() {
        java.util.List<Gear> l = new java.util.ArrayList<>();
        for (Gear g : bag) if (!g.junk || !g.parts.isEmpty()) l.add(g);
        return l;
    }

    boolean bare() {
        return pocket.isEmpty() && spoils().isEmpty();
    }
    /** A mortal who has seen too much and runs to tell it. */
    public boolean panic;
    /** What a witness will tell: 1 a crime of men, 2 what no man can do. One who has been calmed sees nothing any more and goes home. */
    int saw;
    boolean calmed;
    /** Had done nothing to the party when it began. */
    boolean folk;
    /** He walks at the side of this one. */
    Actor mate;
    /** Goes after the party and does not lose it. */
    boolean hunts;
    /** How sure he is that somebody is there: at 1 he has noticed; the tick until which he looks for those who got away. */
    float notice;
    int search;
    public final Deque<float[]> path = new ArrayDeque<>();
    public int rest;

    /** Nothing left in him but Hunger. */
    boolean starved() {
        return sheet.vitae() && sheet.hunger > 4;
    }

    boolean moving() {
        return !path.isEmpty();
    }

    public double dist(double a, double b) {
        return Math.hypot(a - x, b - z);
    }

    public double dist(Actor a) {
        return dist(a.x, a.z);
    }

    public void face(double a, double b) {
        if (dist(a, b) > 0.01) yaw = Math.toDegrees(Math.atan2(a - x, b - z));
    }

    /** One step along the path; returns the distance made. */
    double walk(double speed) {
        double made = 0;
        while (speed > 1e-6 && !path.isEmpty()) {
            float[] p = path.peek();
            double l = dist(p[0], p[1]);
            face(p[0], p[1]);
            if (l <= speed) {
                x = p[0];
                z = p[1];
                path.poll();
                speed -= l;
                made += l;
            } else {
                x += (p[0] - x) * speed / l;
                z += (p[1] - z) * speed / l;
                made += speed;
                speed = 0;
            }
        }
        return made;
    }

    JsonArray pack() {
        JsonArray a = new JsonArray();
        int f = (down ? 1 : 0) | (sneak ? 2 : 0) | (claws ? 4 : 0) | (path.isEmpty() ? 0 : 8) | (cover ? 16 : 0) | (gun && !beast ? 32 : 0) | (human ? 64 : 0) | (panic && saw > 0 ? 128 : 0) | (bare() ? 0 : 256) | (beast ? 512 : 0) | (starved() && hero == null && !beast ? 1024 : 0) | ((hero == null && scared > 0 || sheet.has("fear")) && !beast ? 2048 : 0) | (sitting ? 4096 : 0) | (rising ? 8192 : 0) | (bleeding ? 16384 : 0) | (chief ? 32768 : 0);
        a.add(new JsonPrimitive(id));
        a.add(new JsonPrimitive(model));
        a.add(new JsonPrimitive(name));
        a.add(new JsonPrimitive(Math.round(x * 100) / 100.0));
        a.add(new JsonPrimitive(Math.round(z * 100) / 100.0));
        a.add(new JsonPrimitive(Math.round(yaw)));
        a.add(new JsonPrimitive(hp));
        a.add(new JsonPrimitive(max));
        a.add(new JsonPrimitive(side));
        a.add(new JsonPrimitive(f));
        a.add(new JsonPrimitive(hero == null ? -1 : hero.index));
        a.add(new JsonPrimitive(key == null ? "" : key));
        a.add(new JsonPrimitive(hero == null ? look : hero.look()));
        a.add(new JsonPrimitive(hero == null ? magic : ""));
        a.add(new JsonPrimitive((side == ENEMY || hero != null) && !down ? Math.min(100, Math.round(notice * 20) * 5) : 0));
        return a;
    }
}
