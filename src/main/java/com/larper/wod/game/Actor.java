package com.larper.wod.game;

import java.util.ArrayDeque;
import java.util.Deque;

import com.google.gson.JsonArray;
import com.google.gson.JsonPrimitive;

/** Anybody who stands in a location: vampire of a player, bystander or enemy. */
public final class Actor {

    public static final int HERO = 0, ENEMY = 1, NEUTRAL = 2;

    public int id, side = NEUTRAL, hp = 5, max = 5, str = 2, dex = 2, cha = 2, wit = 2, armor, damage = 1, skip, scared;
    /** key: id of the thing it came from, group: who fights together. */
    public String key, model, name, group = "";
    public double x, z, yaw, homeX, homeZ, patrolX, patrolZ;
    /** Which of the foes in the story it is. */
    public String kind = "";
    /** Let go alive: runs away and is gone. */
    public boolean flee;
    public boolean human = true, gun, down, sneak, claws, cover, mad, still, sitting, rising, bleeding;
    public Hero hero;
    /** Damage of a shot; armour for one round; the others look elsewhere. */
    int shot = 1, guard, skill;
    /** How many times harder a foe hits; what he was worth before the party made him stronger; seconds of the charm; his own powers and the round each is ready in. */
    float force = 1;
    int worth;
    boolean charm, majesty, summoned;
    /** The Beast has taken the body; it was nobody's enemy before; turns it has raged, chance in percent that a starved one breaks loose, turns of weakness afterwards. */
    public boolean beast;
    boolean tame;
    int fury, starve, weak;
    /** Whom the Beast has smelt, how far he was at the last turn, and how many turns have brought it no nearer. */
    Actor prey;
    float trail;
    int balked;
    public String magic = "";
    final java.util.Map<String, Integer> ready = new java.util.HashMap<>();
    boolean hidden;
    /** Takes such careful aim that only a wall helps against it. */
    boolean steady;
    /** What lies in the pockets, and the things that can be seen from outside. */
    public final java.util.List<Gear> bag = new java.util.ArrayList<>();
    public final java.util.List<String> pocket = new java.util.ArrayList<>();
    public String look = "";
    /** A mortal who has seen too much and runs to tell it. */
    public boolean panic;
    public final Deque<float[]> path = new ArrayDeque<>();
    public int rest;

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
        int f = (down ? 1 : 0) | (sneak ? 2 : 0) | (claws ? 4 : 0) | (path.isEmpty() ? 0 : 8) | (cover ? 16 : 0) | (gun && !beast ? 32 : 0) | (human ? 64 : 0) | (panic ? 128 : 0) | (bag.isEmpty() && pocket.isEmpty() ? 0 : 256) | (beast ? 512 : 0) | (starve > 0 && !beast ? 1024 : 0) | ((hero == null ? scared > 0 : hero.has("fear")) && !beast ? 2048 : 0) | (sitting ? 4096 : 0) | (rising ? 8192 : 0) | (bleeding ? 16384 : 0);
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
        a.add(new JsonPrimitive(magic));
        return a;
    }
}
