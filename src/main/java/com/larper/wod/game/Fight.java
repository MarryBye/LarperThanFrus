package com.larper.wod.game;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonPrimitive;

/** Turn based fight of those who are near; everybody else stays in real time until they come close. */
public final class Fight {

    private static final class Slot {

        Actor a;
        int init;
        /** The first turn of a fight does not use up what was called before it. */
        boolean fresh = true;
    }

    private final Session s;
    private final List<Slot> order = new ArrayList<>();
    /** Those who were let go. */
    private final List<Actor> spared = new ArrayList<>();
    private int cur = -1, act, bonus, wait, timer, round = 1, stuck;
    private double move;

    Fight(Session s) {
        this.s = s;
    }

    boolean has(Actor a) {
        for (Slot q : order) if (q.a == a) return true;
        return false;
    }

    private Slot slot(Actor a) {
        Slot q = new Slot();
        q.a = a;
        q.init = a.dex + 1 + s.rnd.nextInt(10);
        a.path.clear();
        for (String m : a.magic.split(" ")) if (!m.isEmpty()) a.ready.put(m, round + s.rnd.nextInt(2));
        if (a.hero != null) {
            if (a.hero.clan == 1) a.hero.buff("omen", 99); // insight of the Malkavians: the first blow is no surprise
            s.close(a.hero);
            a.hero.pendingId = null;
            a.sneak = false;
        }
        return q;
    }

    /** Joins at the end of the current round. */
    void add(Actor a) {
        if (a == null || a.down || a.side == Actor.NEUTRAL || has(a)) return;
        order.add(slot(a));
        s.log(a.name + " вступает в бой.");
        s.dirty = true;
    }

    boolean gather(Actor by, Actor target, String group) {
        List<Actor> in = new ArrayList<>();
        for (Actor a : s.actors) {
            if (a.down) continue;
            if (a == by || a == target || a.side == Actor.ENEMY && !a.group.isEmpty() && a.group.equals(group) && a.dist(by) < 22) in.add(a);
        }
        // whoever is within sight or earshot of the first ones; those who hide stay out
        List<Actor> first = new ArrayList<>(in);
        for (Actor a : s.actors) {
            if (a.down || a.side == Actor.NEUTRAL || in.contains(a)) continue;
            for (Actor q : first) {
                double d = a.dist(q);
                if (d < (a.hero != null && a.sneak ? 0 : a.hero != null ? 10 : 6) || d < (a.hero != null ? 20 : 13) && !(a.hero != null && a.sneak) && s.scene.sees(a.x, a.z, q.x, q.z)) {
                    in.add(a);
                    break;
                }
            }
        }
        in.removeIf(a -> a.side == Actor.NEUTRAL);
        for (Actor a : in) order.add(slot(a));
        Collections.sort(order, (a, b) -> b.init - a.init);
        return over() == 0;
    }

    /** Beaten enemies, or the heroes who took part. */
    List<Actor> took(boolean heroes) {
        List<Actor> l = new ArrayList<>();
        for (Slot q : order) if (heroes ? q.a.hero != null : q.a.down && q.a.side == Actor.ENEMY && !q.a.model.equals("deer")) l.add(q.a);
        if (!heroes) l.addAll(spared);
        return l;
    }

    /** 0 goes on, 1 heroes won, 2 heroes lost. */
    private int over() {
        boolean h = false, e = false;
        for (Slot q : order) if (!q.a.down) {
            if (q.a.side == Actor.HERO) h = true;
            if (q.a.side != Actor.HERO || q.a.beast) e = true; // a beast is nobody's friend
        }
        return !e ? 1 : !h ? 2 : 0;
    }

    void begin() {
        for (Slot q : order) if (q.a.hero != null) {
            s.seen(q.a, "драку", 11);
            break;
        }
        s.log("Бой! Порядок ходов определён.");
        s.fx("k", "fight");
        next();
    }

    /** Whoever strikes out of the blue goes first. */
    void first(Actor a) {
        Slot q = null;
        for (Slot e : order) if (e.a == a) q = e;
        if (q == null) return;
        order.remove(q);
        order.add(0, q);
        cur = -1;
        next();
        wait = 0;
    }

    void remove(Actor a) {
        for (int i = 0; i < order.size(); i++) if (order.get(i).a == a) {
            order.remove(i);
            if (i < cur) cur--;
            else if (i == cur) {
                cur--;
                next();
            }
            return;
        }
    }

    /** Whoever comes to himself has nothing left for this turn. */
    void drop(Actor a) {
        if (now() != a) return;
        act = bonus = 0;
        move = 0;
        a.path.clear();
    }

    boolean turn(Actor a) {
        return now() == a;
    }

    private Actor now() {
        return cur >= 0 && cur < order.size() ? order.get(cur).a : null;
    }

    /** The other side leaves the field, and the party has won. */
    void retreat(String why) {
        List<Actor> l = new ArrayList<>();
        for (Slot q : order) if (q.a.side != Actor.HERO && !q.a.down) l.add(q.a);
        order.removeIf(q -> l.contains(q.a));
        cur = -1;
        s.log(why);
        for (Actor a : l) s.withdraw(a);
        s.fightOver(true);
    }

    private void next() {
        s.dirty = true;
        int o = over();
        if (o != 0) {
            s.fightOver(o == 1);
            return;
        }
        for (int guard = 0; guard < 200; guard++) {
            cur++;
            if (cur >= order.size()) {
                cur = 0;
                round++;
                if (round > 30) { // nobody can win this one: the others give up
                    retreat("Враги отступают в темноту.");
                    return;
                }
                for (Actor q : new ArrayList<>(s.actors)) if (q.starve > 0 && q.side == Actor.NEUTRAL && !q.down && !q.beast && s.rnd.nextInt(100) < q.starve) for (Slot e : new ArrayList<>(order)) if (!e.a.down && e.a.dist(q) < 11) { // the smell of blood
                    s.unleash(q);
                    break;
                }
                if (s.scene.name.equals("roof")) {
                    if (round == 9) s.gmLine("hurry");
                    if (round > 20) {
                        s.finish("escaped");
                        return;
                    }
                }
            }
            Actor a = now();
            if (a.down) continue;
            if (a.skip > 0) {
                a.skip--;
                s.log(a.name + " пропускает ход.");
                continue;
            }
            Hero h = a.hero;
            if (h == null) {
                a.guard = 0;
                a.hidden = a.majesty = false;
                if (a.weak > 0) a.weak--;
                if (a.starve > 0 && s.rnd.nextInt(100) < a.starve * (a.hp * 2 < a.max ? 2 : 1)) s.unleash(a);
                if (a.beast) a.guard = 2;
            } else {
                if (!order.get(cur).fresh && h.clock(Hero.TURN)) s.sync(h);
                order.get(cur).fresh = false;
                h.thirst += h.bonus("thirst") > 0 ? 1 : 0;
                if (h.thirst > 2) {
                    h.thirst = 0;
                    if (h.hunger < 5) s.note(h, "Вещь на вас пьёт вашу кровь. Голод +1.");
                    s.hunger(h, 1);
                }
                if (s.craving(h)) s.unleash(a);
            }
            if (a.beast) a.fury++;
            move = 4 + a.dex + (h == null ? 0 : h.bonus("steps") + Math.min(0, h.ease()) + (h.has("haste") ? 3 : 0) + (h.has("wolf") ? 4 : 0) - (h.has("weak") ? 2 : 0)) + (a.beast ? 4 : 0);
            act = h != null && h.buffs.remove("quick") != null ? 2 : 1;
            bonus = 1;
            a.cover = false;
            stuck = 0;
            moved = false;
            door = null;
            wait = a.beast ? 26 : a.hero != null ? 6 : 16;
            timer = 20 * (a.hero != null && a.hero.away ? 12 : 45);
            s.fx("k", "turnof", "id", a.id);
            return;
        }
    }

    void tick() {
        Actor a = now();
        if (a == null) {
            next();
            return;
        }
        for (Hero h : s.heroes.values()) {
            Actor q = h.actor;
            if (q == null || q.down || has(q) || q.sneak) continue;
            for (Slot e : order) if ((e.a.side == Actor.ENEMY || e.a.beast) && !e.a.down && q.dist(e.a) < 8 && s.scene.sees(q.x, q.z, e.a.x, e.a.z)) {
                add(q);
                break;
            }
        }
        if (over() != 0 && wait <= 0) {
            next();
            return;
        }
        if (!a.path.isEmpty() && !a.down) {
            move -= a.walk(Math.min(5.0 / 20, Math.max(0, move)));
            if (move <= 0.01) a.path.clear();
            if (a.path.isEmpty()) s.dirty = true;
            return;
        }
        if (wait > 0) {
            wait--;
            return;
        }
        if (a.down) {
            next();
            return;
        }
        if (a.beast) rage(a);
        else if (a.hero != null && !a.mad) {
            if (door != null) {
                Scene.Thing t = s.scene.thing(door);
                door = null;
                if (t != null && !s.isOpen(t.id)) {
                    if (a.dist(t.x, t.z) <= 2.4) {
                        door(a.hero, t, doorAct);
                        return;
                    }
                    s.note(a.hero, "До двери не хватило шагов.");
                }
            }
            if (timer <= 1) now().hero.away = true;
            if (--timer <= 0 || act == 0 && bonus == 0 && move < 0.6) next();
        } else think(a);
    }

    /** Has already looked for a better place this turn. */
    private boolean moved;

    /** Everybody with blood in him, wherever he is; those who hide only when there is nobody else. */
    private List<Actor> alive(Actor a) {
        List<Actor> l = new ArrayList<>(), dark = new ArrayList<>();
        for (Actor q : s.actors) if (q != a && !q.down && !("marcus".equals(q.key) && q.side == Actor.NEUTRAL)) (q.hidden ? dark : l).add(q);
        return l.isEmpty() ? dark : l;
    }

    /** The way to the nearest of them on foot; the Beast does not forget whom it follows. */
    private Scene.Trail scent(Actor a, List<Actor> l) {
        if (a.prey != null && l.contains(a.prey)) {
            boolean closer = false;
            for (Actor q : l) closer |= q != a.prey && a.dist(q) < 2.5 && a.dist(a.prey) > 4;
            Scene.Trail t = closer ? null : s.scene.trail(a.x, a.z, Collections.singletonList(new double[] { a.prey.x, a.prey.z }));
            if (t != null) return t;
        }
        List<double[]> at = new ArrayList<>();
        for (Actor q : l) at.add(new double[] { q.x, q.z });
        Scene.Trail t = s.scene.trail(a.x, a.z, at);
        Actor was = a.prey;
        a.prey = t == null ? null : l.get(t.goal);
        if (a.prey != was) {
            a.balked = 0;
            a.trail = 1e9F;
            if (a.prey != null && a.dist(a.prey) > 6) s.log(a.name + " чует кровь: " + a.prey.name + ".");
        }
        return t;
    }

    /** A turn of the Beast: to the nearest blood through every door, claws first, and sooner or later it drinks. */
    private void rage(Actor a) {
        if (++stuck > 6) {
            next();
            return;
        }
        List<Actor> l = alive(a);
        Scene.Trail way = scent(a, l);
        if (stuck == 1 && !l.isEmpty()) {
            boolean reach = a.prey != null && a.dist(a.prey) < 1.9 && s.scene.open(a.x, a.z, a.prey.x, a.prey.z);
            a.balked = way == null || !reach && way.length > a.trail - 0.5F ? a.balked + 1 : 0;
            if (way != null) a.trail = way.length;
            if (way == null || a.balked > 1) { // no way at all, or somebody stands in it: over the heads and the walls
                if (a.prey == null) for (Actor q : l) if (a.prey == null || a.dist(q) < a.dist(a.prey)) a.prey = q;
                leap(a, a.prey);
                return;
            }
        }
        Actor t = a.prey;
        if (t == null || l.isEmpty()) { // nobody alive in the whole place: rats are blood too
            s.anim(a, "feed");
            s.log(a.name + " ловит в темноте крысу и пьёт досуха.");
            s.calm(a);
            wait = 20;
            return;
        }
        if (act > 0 && a.dist(t) < 1.9 && s.scene.open(a.x, a.z, t.x, t.z)) {
            act = bonus = 0;
            move = 0;
            boolean meek = t.side == Actor.NEUTRAL; // he does not even fight back
            boolean feed = meek || a.fury > 2 || s.rnd.nextInt(100) < (a.fury == 1 ? 20 : 55);
            int n = attack(a, t, meek ? 6 : 0, 0, feed, feed ? "feed" : "claw");
            s.later(16, () -> {
                if (!a.beast || a.down) return;
                if (feed && n > 0 && meek && !t.down) s.damage(t, t.hp, a);
                if (t.down && t.hero == null) s.log(a.name + " пожирает жертву: " + t.name + ".");
                if (feed && n > 0 || t.down && t.hero == null) s.calm(a);
            });
            return;
        }
        Scene.Thing gate = act > 0 && way != null && way.door != null ? s.scene.thing(way.door) : null;
        if (gate != null && a.dist(gate.x, gate.z) <= 2.2) {
            act--;
            wait = 16;
            a.balked = 0;
            a.trail = 1e9F;
            a.face(gate.x, gate.z);
            s.anim(a, "claw");
            s.fx("k", "sound", "s", "bang");
            s.log(a.name + " сносит дверь с петель.");
            s.open(gate.id);
            return;
        }
        if (act > 0 && move > 0.6) {
            approach(a, gate == null ? t.x : gate.x, gate == null ? t.z : gate.z, gate == null ? 1.3 : 1.2);
            if (!a.path.isEmpty()) return;
        }
        if (act > 0 && bonus > 0) {
            bonus--;
            move += 4;
            return;
        }
        next();
    }

    /** One jump that ends beside the prey, whatever was between. */
    private void leap(Actor a, Actor t) {
        a.balked = 0;
        a.trail = 1e9F;
        float[] to = null;
        for (double r = 0.8; r < 1.85 && to == null; r += 0.2) for (int k = 0; k < 16 && to == null; k++) {
            double b = k * Math.PI / 8, x = t.x + Math.sin(b) * r, z = t.z + Math.cos(b) * r;
            if (!s.scene.walkable(x, z) || !s.scene.open(x, z, t.x, t.z)) continue;
            boolean busy = false;
            for (Actor q : s.actors) busy |= q != a && !q.down && q.dist(x, z) < (r > 1.3 ? 0.3 : 0.6);
            if (!busy) to = new float[] { (float) x, (float) z };
        }
        if (to == null) to = new float[] { (float) t.x, (float) t.z };
        a.path.clear();
        a.face(t.x, t.z);
        a.x = to[0];
        a.z = to[1];
        s.anim(a, "beast");
        s.fx("k", "sound", "s", "bang");
        s.log(a.name + " одним прыжком оказывается рядом с жертвой: " + t.name + ".");
        s.dirty = true;
        wait = 14;
    }

    private void think(Actor a) {
        if (++stuck > 6) {
            a.mad = false;
            next();
            return;
        }
        Actor t = null;
        double best = 1e9;
        for (Slot q : order) {
            if (q.a == a || q.a.down || !a.mad && !q.a.beast && a.charm == (q.a.side != a.side)) continue; // the charmed one turns on his own
            int c = shade(s, a, q.a);
            double d = a.dist(q.a) + (c == 3 ? 6 : c == 2 && a.gun ? 3 : 0) + (q.a.hidden ? 30 : 0);
            if (d < best) {
                best = d;
                t = q.a;
            }
        }
        if (t == null) {
            a.mad = a.charm = false;
            next();
            return;
        }
        if (bonus > 0 && !a.magic.isEmpty() && !a.mad && !a.charm && magic(a)) {
            bonus--;
            return;
        }
        double d = a.dist(t);
        int shade = a.gun ? shade(s, a, t) : 3;
        boolean shoot = d < 12 && shade < 3;
        boolean reach = d < 1.9 && s.scene.open(a.x, a.z, t.x, t.z);
        if (act > 0 && shoot && !reach && shade == 2 && !moved && move > 2 && d > 2.5) { // a better place first
            moved = true;
            approach(a, t.x, t.z, 7);
            if (!a.path.isEmpty()) return;
        }
        if (act > 0 && (reach || shoot)) {
            act--;
            if (a.hero == null && !a.look.isEmpty() && s.rnd.nextInt(4) == 0 && trick(a, t, d)) return;
            Actor m = s.ward;
            if (a.hero == null && !a.beast && m != null && !m.down && s.rnd.nextInt(4) == 0 && (a.gun ? a.dist(m) < 10 && shade(s, a, m) < 3 : a.dist(m) < 1.9 && s.scene.open(a.x, a.z, m.x, m.z))) { // they have come for him
                attack(a, m, 0, 0, false, a.gun ? "shoot" : "attack");
                return;
            }
            attack(a, t, 0, 0, false, shoot && !reach ? "shoot" : a.damage > 2 ? "claw" : "attack");
            return;
        }
        Scene.Thing gate = act > 0 && !reach && !"deer rat wolf dog".contains(a.model) ? gate(a, t) : null;
        if (gate != null && a.dist(gate.x, gate.z) <= 2.2) {
            act--;
            wait = 16;
            a.face(gate.x, gate.z);
            s.anim(a, "attack");
            s.fx("k", "sound", "s", "bang");
            s.log(a.name + " выбивает дверь.");
            s.open(gate.id);
            return;
        }
        if (gate != null && move > 0.6) {
            approach(a, gate.x, gate.z, 1.2);
            if (!a.path.isEmpty()) return;
        }
        if (act > 0 && move > 0.6) {
            approach(a, t.x, t.z, a.gun ? 7 : 1.3);
            if (!a.path.isEmpty()) return;
        }
        if (act > 0 && bonus > 0 && !reach) {
            bonus--;
            move += 4;
            return;
        }
        if (bonus > 0 && a.gun && s.scene.cover(a.x, a.z)) {
            bonus--;
            a.cover = true;
        }
        a.mad = a.charm = false;
        next();
    }

    // ---------------------------------------------------------------- powers of those who lead

    private boolean chief(Actor a) {
        return a.magic.contains(" ");
    }

    /** Whether a foreign will takes hold of this head at all. */
    private boolean mind(Actor t) {
        float k = Session.through(t, "mind");
        if (k >= 1 || s.rnd.nextFloat() < k) return true;
        s.log(t.name + ": чужая воля соскальзывает с него.");
        return false;
    }

    /** Takes turns away. The old ones shake it off every other time. */
    private boolean daze(Actor t, int n) {
        if (t.hero == null && chief(t) && s.rnd.nextBoolean()) {
            s.log(t.name + " стряхивает чужую волю. Кровь старше вашей.");
            return false;
        }
        t.skip = Math.min(Math.max(t.skip, chief(t) ? 1 : n), t.skip + n);
        return true;
    }

    private List<Actor> near(Actor a, double far, boolean foes) {
        List<Actor> l = new ArrayList<>();
        for (Slot q : order) if (q.a != a && !q.a.down && q.a.side == Actor.HERO == foes && q.a.dist(a) <= far && !(foes && q.a.hidden) && s.scene.sees(a.x, a.z, q.a.x, q.a.z)) l.add(q.a);
        Collections.shuffle(l, s.rnd);
        return l;
    }

    private static int pow(Actor a, double n) {
        return Math.max(1, (int) Math.round(n * a.force));
    }

    /** Whether the one it is aimed at stands it. */
    private boolean stands(Actor q, String what, int need) {
        Hero h = q.hero;
        if (h == null) return false;
        if (what.equals("Воля") && h.has("quell")) return true;
        int pool = what.equals("Воля") ? Math.max(q.cha, q.wit) + h.prof[4] : what.equals("Ловкость") ? q.dex + h.prof[3] : q.str + h.prof[2];
        return s.roll(h, h.name, "Устоять: " + what, pool, need).won;
    }

    private void hop(Actor a, Actor t) {
        double l = Math.max(0.1, a.dist(t));
        if (l <= 1.9) return;
        float[] p = s.free(t.x + (a.x - t.x) / l * 1.2, t.z + (a.z - t.z) / l * 1.2, a);
        a.path.clear();
        a.x = p[0];
        a.z = p[1];
    }

    /** One of his own powers, if any is ready and good for something now. */
    private boolean magic(Actor a) {
        List<String> l = new ArrayList<>(java.util.Arrays.asList(a.magic.split(" ")));
        Collections.shuffle(l, s.rnd);
        for (String id : l) {
            if (a.ready.getOrDefault(id, 0) > round) continue;
            JsonObject v = Story.obj("magic", id);
            int r = v.get("r")
                .getAsInt();
            List<Actor> foes = near(a, r == 0 ? 14 : r, true);
            if (foes.isEmpty()) continue;
            int called = 0;
            boolean hurt = a.hp * 5 < a.max * 3, buffed = false;
            for (Slot q : order) {
                if (q.a.summoned && !q.a.down) called++;
                hurt |= q.a.side == Actor.ENEMY && !q.a.down && q.a.hp * 5 < q.a.max * 3;
            }
            for (Actor q : foes) buffed |= q.hero.buffs.size() > (q.hero.clan == 1 ? 1 : 0);
            if (id.equals("anoint") && !hurt || id.equals("primium") && !buffed || (id.equals("birth") || id.equals("dead") || id.equals("rats") || id.equals("edict") || id.equals("second")) && called >= 1 + s.heroes.size() / 2) continue;
            a.ready.put(id, round + v.get("cd")
                .getAsInt());
            Actor t = foes.get(0);
            if (id.equals("rush")) for (Actor q : foes) if (q.hp < t.hp) t = q;
            s.dirty = true;
            wait = 40;
            a.face(t.x, t.z);
            s.anim(a, id.equals("quake") ? "slam" : "cast");
            s.log(a.name + ": " + Story.str(v, "n") + "! (" + Story.str(v, "art") + ")");
            String[] f = Story.str(v, "fx")
                .split(" ");
            boolean wide = "quake faith anoint mass majesty primium birth dead rats oil swap second howl stone edict".contains(id);
            s.fx("k", "power", "id", a.id, "to", wide ? -1 : t.id, "s", f[0], "c", Integer.parseInt(f[1], 16), "big", true);
            unleash(a, t, id, foes);
            return true;
        }
        return false;
    }

    private void unleash(Actor a, Actor t, String id, List<Actor> foes) {
        switch (id) {
            case "quake":
                for (Actor q : foes) if (!stands(q, "Ловкость", 2)) {
                    s.wound(q, pow(a, 4), false, a);
                    push(a, q, 2);
                }
                break;
            case "storm":
                for (int i = 0; i < 3; i++) {
                    Actor q = foes.get(i % foes.size());
                    if (q.down) continue;
                    hop(a, q);
                    attack(a, q, -1, 0, false, "leap");
                }
                break;
            case "rush":
                hop(a, t);
                attack(a, t, 2, 0, false, "leap");
                break;
            case "faith":
                for (Actor q : foes) if (!stands(q, "Воля", 2)) {
                    s.wound(q, pow(a, 2), true, a);
                    q.scared = 2;
                }
                break;
            case "anoint":
                for (Slot q : order) if (q.a.side == Actor.ENEMY && !q.a.down && q.a.dist(a) < 9 && q.a.hp < q.a.max) s.damage(q.a, -Math.max(2, q.a.max / 4), null);
                break;
            case "mass":
                for (int i = 0; i < Math.min(foes.size(), 1 + s.heroes.size() / 2); i++) if (!stands(foes.get(i), "Воля", 2)) foes.get(i).skip = 1;
                break;
            case "majesty":
                a.majesty = true;
                break;
            case "cauldron":
                if (stands(t, "Сила", 2)) s.wound(t, pow(a, 1.5), true, a);
                else {
                    s.wound(t, pow(a, 3), true, a);
                    s.hunger(t.hero, 1);
                }
                break;
            case "drain": {
                int n = pow(a, 2);
                s.wound(t, n, true, a);
                s.damage(a, -n, null);
                break;
            }
            case "phosphor":
                s.fx("k", "fire", "x", t.x, "z", t.z);
                for (Actor q : new ArrayList<>(s.actors)) if (!q.down && q.side == Actor.HERO && by(q, t, 2.6)) s.wound(q, pow(a, 2.5), true, a);
                break;
            case "stasis":
                if (!stands(t, "Ловкость", 3)) t.skip = 1;
                break;
            case "primium":
                for (Actor q : foes) {
                    q.hero.buffs.clear();
                    s.sync(q.hero);
                }
                break;
            case "oil":
                for (Actor q : foes) if (!stands(q, "Ловкость", 2)) {
                    s.fx("k", "fire", "x", q.x, "z", q.z);
                    s.wound(q, pow(a, 2), true, a);
                }
                break;
            case "seat":
                if (!stands(t, "Воля", 3)) {
                    t.skip = 1;
                    s.hunger(t.hero, 1);
                    s.log(t.name + " уже сидит у огня и не помнит, как сел.");
                }
                break;
            case "unmake":
                s.wound(t, pow(a, 2.5), true, a);
                for (String m : t.hero.moves()) t.hero.rest(m, 2);
                break;
            case "swap": {
                List<double[]> at = new ArrayList<>();
                for (Actor q : foes) at.add(new double[] { q.x, q.z });
                for (int i = 0; i < foes.size(); i++) {
                    Actor q = foes.get(i);
                    double[] p = at.get((i + 1) % at.size());
                    q.path.clear();
                    q.x = p[0];
                    q.z = p[1];
                }
                for (Actor q : foes) if (!stands(q, "Смекалка", 1)) s.wound(q, pow(a, 1.5), true, a);
                break;
            }
            case "second": {
                Actor q = s.call(a, "shade");
                q.name = "Тень: " + t.name;
                q.model = t.model;
                add(q);
                break;
            }
            case "birth":
                add(s.call(a, "fleshling"));
                break;
            case "dead":
                add(s.call(a, "shade"));
                break;
            case "howl":
                for (Actor q : foes) if (!stands(q, "Воля", 2)) {
                    q.hero.buff("fear", 2);
                    s.log(q.name + " хочет бежать. Просто бежать.");
                }
                break;
            case "stone":
                a.guard = 3;
                break;
            case "carve":
                if (!stands(t, "Сила", 2)) {
                    s.wound(t, pow(a, 2), true, a);
                    t.hero.buff("weak", 2);
                    s.sync(t.hero);
                }
                break;
            case "edict":
                for (int i = 0; i <= s.heroes.size() / 4; i++) add(s.call(a, "court"));
                break;
            case "rats":
                add(s.call(a, "ratghoul"));
                break;
            case "lullaby":
            case "rapture":
                if (!stands(t, "Воля", 2)) {
                    t.mad = true;
                    s.log(t.name + (id.equals("rapture") ? " заслоняет " + a.name + " собой." : " слышит колыбельную и не узнаёт своих."));
                }
                break;
            case "withering":
                s.wound(t, pow(a, 2), true, a);
                t.hero.buff("wither", 3);
                break;
            default:
                throw new IllegalArgumentException(id);
        }
    }

    /** The other side knows what its weapons are good for. */
    private boolean trick(Actor a, Actor t, double d) {
        String w = a.look.split("[,.]")[0];
        switch (w) {
            case "auto":
            case "smg":
                s.log(a.name + " поливает всё очередью!");
                spray(a, t, 2.2, -1);
                return true;
            case "sawn":
            case "dragon":
            case "shotgun":
                if (d > 5) return false;
                s.log(a.name + " стреляет дробью!");
                spray(a, t, 1.8, 0);
                return true;
            case "bat":
            case "katana":
                if (d > 1.9) return false;
                s.log(a.name + " бьёт с размаху!");
                sweep(a, -1);
                return true;
            case "revolver":
                if (d < 1.9) return false;
                s.log(a.name + " стреляет веером!");
                attack(a, t, -1, 0, false, "shoot");
                attack(a, t, -1, 0, false, "shoot");
                return true;
            case "knuckles":
            case "dagger":
                if (d > 1.9) return false;
                attack(a, t, -1, 0, true, "attack");
                attack(a, t, -1, 0, true, "attack");
                return true;
            case "sledge":
            case "hammer":
            case "machete":
            case "sword":
            case "axe":
                if (d > 1.9) return false;
                attack(a, t, 0, 1, true, "slam");
                return true;
            default:
                return false;
        }
    }

    private boolean against(Actor a, Actor q) {
        return q != a && !q.down && q.side != a.side && q.side != Actor.NEUTRAL;
    }

    /** Near enough for a blow, and no wall between. */
    private boolean by(Actor a, Actor b, double r) {
        return a.dist(b) <= r && s.scene.open(a.x, a.z, b.x, b.z);
    }

    private void sweep(Actor a, int dice) {
        for (Actor q : new ArrayList<>(s.actors)) if (against(a, q) && by(q, a, 2.5)) attack(a, q, dice, 0, false, "slam");
    }

    private void spray(Actor a, Actor t, double wide, int dice) {
        attack(a, t, dice, 0, false, "shoot");
        for (Actor q : new ArrayList<>(s.actors)) if (q != t && against(a, q) && by(q, t, wide) && shade(s, a, q) < 3) attack(a, q, dice, 0, false, "shoot");
    }

    private void approach(Actor a, double x, double z, double stop) {
        List<float[]> p = s.scene.path(a.x, a.z, x, z);
        a.path.clear();
        double px = a.x, pz = a.z;
        for (float[] q : p) {
            double l = Math.hypot(q[0] - px, q[1] - pz);
            // walk in short pieces so that one can stop at the right distance
            for (double t = 0.5; t <= l + 0.49; t += 0.5) {
                double k = Math.min(1, t / Math.max(l, 1e-6)), nx = px + (q[0] - px) * k, nz = pz + (q[1] - pz) * k;
                a.path.add(new float[] { (float) nx, (float) nz });
                if (Math.hypot(nx - x, nz - z) < stop && (stop < 2 ? s.scene.open(nx, nz, x, z) : s.scene.aim(nx, nz, x, z, 1.75, false) < 2)) {
                    settle(a);
                    return;
                }
            }
            px = q[0];
            pz = q[1];
        }
        settle(a);
    }

    /** Nobody ends the walk inside somebody else. */
    private void settle(Actor a) {
        double left = move, px = a.x, pz = a.z;
        List<float[]> keep = new ArrayList<>();
        for (float[] q : a.path) {
            double l = Math.hypot(q[0] - px, q[1] - pz);
            if (l > left) {
                keep.add(new float[] { (float) (px + (q[0] - px) * left / l), (float) (pz + (q[1] - pz) * left / l) });
                break;
            }
            left -= l;
            keep.add(q);
            px = q[0];
            pz = q[1];
        }
        while (!keep.isEmpty()) {
            float[] e = keep.get(keep.size() - 1);
            boolean busy = false;
            for (Actor q : s.actors) if (q != a && !q.down && q.dist(e[0], e[1]) < 0.6) busy = true;
            if (!busy) break;
            keep.remove(keep.size() - 1);
        }
        a.path.clear();
        a.path.addAll(keep);
    }

    /** Net successes of the blow, -1 when the Beast got in the way. */
    private int attack(Actor a, Actor b, int dice, int more, boolean pierce, String how) {
        wait = 26;
        s.dirty = true;
        a.face(b.x, b.z);
        int n = strike(s, a, b, dice, more, pierce, how);
        if (n < 0) act = bonus = 0;
        if (b == s.ward) return n;
        if (b.side == Actor.NEUTRAL && !a.beast) s.hostile(b);
        add(b);
        return n;
    }

    /** How many shots of a hundred that would have hit are caught by what the target hides behind. */
    private static final int[] STOPS = { 0, 30, 60 };

    /** How well the target is hidden from the one who shoots: 0 open, 1 half, 2 almost whole, 3 out of reach. */
    static int shade(Session s, Actor a, Actor b) {
        int c = s.scene.aim(a.x, a.z, b.x, b.z, Scene.tall(b.model), b.cover);
        return a.steady && c < 3 ? 0 : c;
    }

    /** Chance in percent that a plain shot hits: one success is needed on dice that succeed from six up, and then the cover may still catch it. */
    int chance(Actor a, Actor b, int shade) {
        Hero h = a.hero;
        Gear g = h.ranged();
        int pool = a.dex - (a.scared > 0 ? 2 : 0) + (a.hidden ? 2 : 0) + h.prof[0] + h.bonus("aim") + h.suits(g) + h.gift(g, true) + (h.has("aim") ? 3 : 0) - (b.majesty ? 3 : 0) + (h.has("surge") ? 2 : 0) - (h.has("fear") ? 2 : 0) - (h.has("weak") ? 2 : 0) - (a.weak > 0 ? 2 : 0);
        pool = Math.max(1, Math.min(14, pool));
        return (int) Math.min(99, Math.round((1 - Math.pow(0.5, pool)) * (100 - STOPS[Math.min(2, shade)])));
    }

    /** What finds its own way to the target needs no line, only a way that is not shut. */
    private boolean finds(Actor a, Actor b, double range) {
        double l = 0, px = a.x, pz = a.z;
        for (float[] q : s.scene.path(a.x, a.z, b.x, b.z)) {
            l += Math.hypot(q[0] - px, q[1] - pz);
            px = q[0];
            pz = q[1];
        }
        return b.dist(px, pz) < 1.6 && l <= range * 1.8;
    }

    /** One blow with dice: net successes, -1 when the Beast has taken the rest of the turn. */
    static int strike(Session s, Actor a, Actor b, int dice, int more, boolean pierce, String how) {
        boolean shot = how.equals("shoot");
        int pool = (shot ? a.dex : a.str) + dice - (a.scared > 0 ? 2 : 0) - (a.weak > 0 ? 2 : 0) + (a.beast ? 3 : 0) + (a.hidden ? 2 : 0);
        Hero h = a.hero;
        Gear held = h == null || !shot && (a.claws || a.beast) ? null : shot ? h.ranged() : h.melee();
        if (h != null) pool += (shot ? h.prof[0] + h.bonus("aim") : h.prof[held == null ? 2 : Gear.skill(held.base)] + h.bonus("edge")) + h.suits(held) + h.gift(held, shot) + (h.has("aim") ? 3 : 0) + (!shot && h.has("wolf") ? 1 : 0);
        else pool += a.skill;
        if (b.majesty) pool -= 3;
        int shade = shot || how.equals("throw") ? Math.min(2, shade(s, a, b)) : 0;
        int dark = a.hidden && h != null ? (h.clan == 1 ? 2 : 0) + (h.master(3) ? 2 : 0) : 0, thin = h != null && held != null && !shot && h.master(1) ? 1 : 0;
        a.hidden = false;
        if (h != null && (h.buffs.remove("hidden") != null | h.buffs.remove("aim") != null | h.buffs.remove("mist") != null)) s.sync(h);
        if (h != null && shot && h.bonus("quiet") == 0) s.seen(a, "стрельбу", 13);
        if (a.scared > 0) a.scared--;
        a.face(b.x, b.z);
        s.anim(a, how);
        Session.Roll r = s.roll(a.beast ? null : a.hero, a.name, (shot ? "Выстрел: Ловкость" : "Удар: Сила") + (shade == 0 ? "" : shade == 1 ? ", цель за укрытием" : ", цель почти не видна"), pool, 1);
        if (r.beast && s.beast(a.hero)) return -1;
        boolean caught = r.ok > 0 && s.rnd.nextInt(100) < STOPS[shade];
        if (caught) s.log((how.equals("throw") ? "Нож" : "Выстрел") + " принимает на себя укрытие.");
        int n = caught ? 0 : r.ok;
        // superficial damage is halved for everybody; claws, fangs and fire are aggravated, and so are blades and bullets for mortals
        String base = held != null ? held.base : a.look.split("[,.]")[0];
        boolean whole = a.claws || a.beast || how.equals("feed") || how.equals("claw") || shot && Gear.burns(base) || b.human && (shot || Gear.cuts(base));
        if (r.messy && h != null) s.seen(a, "расправу", 12);
        String kind = a.claws || a.beast || how.equals("feed") || how.equals("claw") ? "" : shot && Gear.burns(base) ? "fire" : shot ? "gun" : how.equals("throw") || Gear.cuts(base) ? "blade" : h != null && held == null ? "fist" : "blunt";
        float skin = Session.through(b, kind);
        s.later(shot ? 4 : 8, () -> {
            if (shot) s.fx("k", "shot", "id", a.id, "to", b.id, "miss", n <= 0);
            if (n <= 0) {
                s.fx("k", "miss", "id", b.id);
                return;
            }
            int sure = h == null || a.beast ? n : Math.min(n, Session.SOFT) + Math.max(0, n - Session.SOFT + 1) / 2;
            int dmg = Math.round((sure + (a.beast ? h == null ? a.damage + 2 : 3 + h.level / 3 : (shot ? a.shot : a.damage) + (a.claws ? 2 : 0)) + more + dark + (r.messy ? 1 : 0)) * a.force * skin) - (pierce || a.claws ? 0 : Math.max(0, b.armor - thin));
            if (h != null) s.feel(b, kind, skin);
            s.wound(b, dmg, whole, a);
            if (h != null && !shot && h.bonus("leech") > 0 && !a.down && a.hp < a.max) s.damage(a, -h.bonus("leech"), null);
        });
        return Math.max(0, n);
    }

    /** The door a hero walks to in his turn, and what he wants to do with it. */
    private String door, doorAct;

    /** An open lock costs nothing, a locked one takes the main action. */
    private void door(Hero h, Scene.Thing t, String what) {
        JsonObject c = Story.obj("things", t.id);
        boolean locked = c != null && !Story.str(c, "lock").isEmpty(), force = what.equals("break") || what.equals("pick");
        if (locked && force) {
            if (act < 1) {
                s.note(h, "Основное действие потрачено.");
                return;
            }
            act--;
        }
        h.actor.face(t.x, t.z);
        wait = 12;
        s.dirty = true;
        s.use(h, t, what);
    }

    /** A closed door that keeps the two apart, or null when there is a way round. */
    private Scene.Thing gate(Actor a, Actor t) {
        List<float[]> p = s.scene.path(a.x, a.z, t.x, t.z);
        double x = p.isEmpty() ? a.x : p.get(p.size() - 1)[0], z = p.isEmpty() ? a.z : p.get(p.size() - 1)[1];
        if (t.dist(x, z) < 1.3 && s.scene.open(x, z, t.x, t.z)) return null;
        Scene.Thing best = null;
        double far = 1e9;
        for (Scene.Thing q : s.scene.things) if (q.kind.equals("door") && !s.isOpen(q.id)) {
            double l = a.dist(q.x, q.z) + t.dist(q.x, q.z);
            if (l >= far) continue;
            List<float[]> w = s.scene.path(a.x, a.z, q.x, q.z);
            if (a.dist(q.x, q.z) > 2 && (w.isEmpty() || Math.hypot(w.get(w.size() - 1)[0] - q.x, w.get(w.size() - 1)[1] - q.z) > 2)) continue;
            far = l;
            best = q;
        }
        return best;
    }

    void act(Hero h, String a, JsonObject m) {
        Actor me = h.actor;
        if (now() != me && now() != null && (a.equals("do") || a.equals("move") || a.equals("attack") || a.equals("cast") || a.equals("skill"))) s.note(h, "Сейчас ходит " + now().name + ".");
        if (now() != me || !me.path.isEmpty() || wait > 0 || me.mad || me.beast) return;
        Actor to = s.actor(m, "to");
        s.dirty = true;
        switch (a) {
            case "end":
                next();
                return;
            case "move": {
                if (move < 0.3) return;
                float[] p = s.free(m.get("x")
                    .getAsDouble(), m.get("z")
                        .getAsDouble(), me);
                me.path.addAll(s.scene.path(me.x, me.z, p[0], p[1]));
                settle(me);
                return;
            }
            case "dash":
                if (bonus < 1) return;
                bonus--;
                move += 4;
                s.fx("k", "sound", "s", "whoosh");
                return;
            case "cover":
                if (bonus < 1) return;
                if (!s.scene.cover(me.x, me.z)) {
                    s.note(h, "Рядом нет укрытия.");
                    return;
                }
                bonus--;
                me.cover = true;
                return;
            case "do": {
                String what = Story.str(m, "act"), ref = Story.str(m, "id");
                if (!ref.startsWith("#")) {
                    Scene.Thing t = s.scene.thing(ref);
                    if (t == null) return;
                    if (!t.kind.equals("door")) s.note(h, "Не сейчас: идёт бой.");
                    else if (s.isOpen(t.id)) return;
                    else if (me.dist(t.x, t.z) <= 2.4) door(h, t, what);
                    else if (move < 0.6) s.note(h, "На этот ход шагов не осталось.");
                    else {
                        me.path.addAll(s.scene.path(me.x, me.z, t.x, t.z));
                        settle(me);
                        door = ref;
                        doorAct = what;
                    }
                    return;
                }
                to = s.actor(Integer.parseInt(ref.substring(1)));
                if (!what.equals("attack")) return;
            }
            // fall through
            case "attack": {
                if (act < 1) {
                    s.note(h, "Основное действие потрачено.");
                    return;
                }
                if (to == null || to.down || to == me) return;
                double d = me.dist(to);
                boolean sees = shade(s, me, to) < 3, shoot = me.gun && !me.claws && d > 1.9;
                boolean wall = !shoot && d <= 1.9 && !by(me, to, 1.9);
                if (shoot ? d > 14 || !sees : d > 1.9 || wall) {
                    s.note(h, shoot ? sees ? "Слишком далеко для выстрела." : "Цель за преградой: выстрел невозможен." : wall ? "Между вами стена." : "Слишком далеко.");
                    return;
                }
                act--;
                attack(me, to, 0, 0, false, shoot ? "shoot" : me.claws ? "claw" : "attack");
                return;
            }
            case "item": {
                String it = Story.str(m, "item");
                if (!it.equals("molotov")) {
                    if (bonus < 1 || !h.items.contains(it)) return;
                    bonus--;
                    wait = 14;
                    s.item(h, it);
                } else if (it.equals("molotov")) {
                    if (act < 1 || to == null || to.down || me.dist(to) > 12 || shade(s, me, to) > 2 || !h.items.remove(it)) {
                        s.note(h, to != null && !to.down && act > 0 && me.dist(to) <= 12 && shade(s, me, to) > 2 ? "Цель за преградой: бутылка не долетит." : "Выбери цель для бутылки.");
                        return;
                    }
                    act--;
                    wait = 30;
                    me.face(to.x, to.z);
                    s.anim(me, "throw");
                    double x = to.x, z = to.z;
                    s.later(12, () -> {
                        s.fx("k", "fire", "x", x, "z", z);
                        for (Actor q : new ArrayList<>(s.actors)) if (!q.down && q.dist(x, z) < 2.6 && s.scene.open(x, z, q.x, q.z) && !"marcus".equals(q.key)) {
                            s.hostile(q);
                            s.burn(q, q.human ? 4 : 5, me);
                        }
                    });
                }
                return;
            }
            case "mercy": {
                if (act < 1) {
                    s.note(h, "Основное действие потрачено.");
                    return;
                }
                if (to == null || to.down || to.side != Actor.ENEMY || !Session.yields(to) || to.beast || to.hp * 2 > to.max || me.dist(to) > 9 || shade(s, me, to) > 2) {
                    s.note(h, Session.yields(to) ? "Сдаётся только раненый враг: половина здоровья и меньше, на виду, до девяти шагов." : "Это не знает слова «пощада».");
                    return;
                }
                act--;
                wait = 26;
                me.face(to.x, to.z);
                s.anim(me, "cast");
                Session.Roll r = s.roll(h, h.name, "Пощада: Харизма", me.cha + h.bonus("mercy") + (to.scared > 0 ? 2 : 0) + (to.hp * 4 <= to.max ? 1 : 0), 1);
                if (r.beast && s.beast(h)) return;
                if (!r.won) {
                    s.log(to.name + " сплёвывает кровь и не сдаётся.");
                    return;
                }
                spared.add(to);
                remove(to);
                s.spare(to, h);
                return;
            }
            case "raise":
                if (act < 1 || to == null || !to.down || to.hero == null || !by(me, to, 2.2)) return;
                if (!s.raise(h, to)) return;
                act--;
                wait = 20;
                return;
            case "mend":
                if (bonus < 1 || s.noMend(h) != null) {
                    s.note(h, bonus < 1 ? "Бонусное действие потрачено." : s.noMend(h));
                    return;
                }
                bonus--;
                wait = 14;
                s.mend(h);
                return;
            case "cast":
                cast(h, Story.str(m, "id"), to);
                return;
            case "bite": {
                if (act < 1 || to == null || to.down || to.side != Actor.ENEMY && !to.beast || !by(me, to, 2)) {
                    s.note(h, "Подойди к врагу вплотную, основное действие должно быть цело.");
                    return;
                }
                act--;
                if (attack(me, to, 0, -1, false, "feed") > 0) {
                    if (to.human) s.hunger(h, -1);
                    s.damage(me, -2, null);
                }
                return;
            }
            case "equip":
            case "unequip":
                if (bonus < 1) {
                    s.note(h, "Сменить вещь в бою: бонусное действие.");
                    return;
                }
                if (s.equip(h, m.get("u")
                    .getAsInt(), a.equals("equip"), m.has("at") ? m.get("at")
                        .getAsInt() : -1)) bonus--;
                return;
            case "grip":
                if (bonus < 1) s.note(h, "Сменить хват в бою: бонусное действие.");
                else if (s.grip(h, m.get("u")
                    .getAsInt(), m.get("both")
                        .getAsBoolean())) bonus--;
                return;
            case "surge":
                s.surge(h);
                return;
            case "skill":
                skill(h, m.get("i")
                    .getAsInt(), to);
                return;
            default:
        }
    }

    private void skill(Hero h, int i, Actor to) {
        Actor me = h.actor;
        if (i < 0 || i > 1 || !s.able(h, i)) return;
        JsonObject v = Session.power(h.clan, i);
        String c = Story.str(v, "c");
        if (c.equals("a") && act < 1 || c.equals("b") && bonus < 1) {
            s.note(h, c.equals("a") ? "Основное действие потрачено." : "Бонусное действие потрачено.");
            return;
        }
        if (i == 0) {
            switch (h.clan) {
                case 0:
                    act++;
                    move += 3;
                    s.log(me.name + " размывается в воздухе: Стремительность.");
                    break;
                case 1:
                    h.buff("auspex", 10);
                    h.buff("aim", 1);
                    s.log(me.name + " видит удар раньше, чем он случится: Прорицание.");
                    break;
                case 2:
                    bonus--;
                    h.buff("claws", 10);
                    s.log(me.name + " отращивает когти: Превращение.");
                    break;
                default:
                    if (to == null || to.down || !to.human || to.side != Actor.ENEMY || me.dist(to) > 10 || shade(s, me, to) > 2) {
                        s.note(h, "Нужен смертный враг на виду не дальше десяти шагов.");
                        return;
                    }
                    bonus--;
                    me.face(to.x, to.z);
                    if (mind(to)) {
                        daze(to, 1);
                        s.log(me.name + ": «Стой». " + to.name + " не в силах пошевелиться.");
                    }
            }
            s.pay(h, i);
            s.sync(h);
            s.seen(me, "колдовство", 10);
            wait = 18;
            s.anim(me, "cast");
            s.fx("k", "disc", "id", me.id, "clan", h.clan, "to", to == null ? -1 : to.id);
            return;
        }
        boolean foe = to != null && !to.down && to.side == Actor.ENEMY;
        switch (h.clan) {
            case 0: {
                if (!foe || !by(me, to, 2)) {
                    s.note(h, "Подойди к врагу вплотную.");
                    return;
                }
                act--;
                attack(me, to, 1, 2, true, "slam");
                push(me, to, 1.8);
                break;
            }
            case 1: {
                if (!foe || me.dist(to) > 9 || shade(s, me, to) > 2) {
                    s.note(h, "Нужен враг на виду не дальше девяти шагов.");
                    return;
                }
                act--;
                wait = 26;
                me.face(to.x, to.z);
                s.anim(me, "cast");
                Session.Roll r = s.roll(h, h.name, "Помешательство: Смекалка", me.wit + h.prof[4], 2);
                if (r.beast && s.beast(h)) break;
                s.fx("k", "disc", "id", me.id, "clan", 1, "to", to.id);
                if (r.won && mind(to) && daze(to, 0)) {
                    to.mad = true;
                    s.log(to.name + " смеётся и видит врагов повсюду.");
                } else s.damage(to, 1, me);
                break;
            }
            case 2:
                bonus--;
                wait = 18;
                h.buff("tough", 3);
                s.sync(h);
                s.anim(me, "cast");
                s.fx("k", "disc", "id", me.id, "clan", 2, "to", -1);
                s.log(me.name + ": плоть твердеет, как надгробие. Стойкость.");
                break;
            default: {
                act--;
                wait = 26;
                s.anim(me, "cast");
                Session.Roll r = s.roll(h, h.name, "Устрашение: Харизма", me.cha + h.prof[4], 1);
                if (r.beast && s.beast(h)) break;
                s.fx("k", "disc", "id", me.id, "clan", 3, "to", -1);
                for (Slot q : order) if (r.won && q.a.side == Actor.ENEMY && !q.a.down && q.a.dist(me) < 7 && shade(s, me, q.a) < 3) {
                    boolean again = q.a.scared > 0; // the same fear does not hold twice
                    q.a.scared = 2;
                    if (r.ok >= 3 && !again) daze(q.a, 1);
                }
                s.log(r.won ? "Враги отшатываются: на них смотрит сама Кровь." : "Враги лишь ухмыляются.");
            }
        }
        s.pay(h, i);
    }

    /** A move given by the way of fighting or by a thing. */
    private void cast(Hero h, String id, Actor to) {
        Actor me = h.actor;
        JsonObject v = Story.obj("moves", id);
        if (v == null || !h.moves()
            .contains(id)) return;
        int left = h.left(id), range = v.get("r")
            .getAsInt();
        if (left > 0) {
            s.note(h, "Будет готово через ходов: " + left + ".");
            return;
        }
        boolean main = Story.str(v, "c")
            .equals("a");
        if (main ? act < 1 : bonus < 1) {
            s.note(h, main ? "Основное действие потрачено." : "Бонусное действие потрачено.");
            return;
        }
        if (range > 0) {
            if (v.has("ally")) {
                String no = s.thirsts(h, v) ? "" : s.aid(h, id, to);
                if (no == null) {
                    if (main) act--;
                    else bonus--;
                    h.rest(id, v.get("cd")
                        .getAsInt());
                    wait = 20;
                    s.anim(me, "cast");
                    s.toll(h, id, v, to);
                } else if (!no.isEmpty()) s.note(h, no);
                return;
            }
            if (to == null || to.down || to.side != Actor.ENEMY || me.dist(to) > range + 0.1 || !(range < 2.6 ? s.scene.open(me.x, me.z, to.x, to.z) : id.equals("swarm") ? finds(me, to, range) : shade(s, me, to) < 3)) {
                s.note(h, range <= 2 ? "Подойди к врагу вплотную." : to != null && !to.down && to.side == Actor.ENEMY && me.dist(to) <= range ? id.equals("swarm") ? "Туда нет дороги даже для крыс." : "Цель за преградой." : "Нужен враг на виду не дальше " + range + " шагов.");
                return;
            }
            me.face(to.x, to.z);
        }
        if (id.equals("mesmer") && !to.human) {
            s.note(h, "Мертвецы не слушаются взгляда. Нужен смертный.");
            return;
        }
        if (s.thirsts(h, v)) return;
        int extra = 0;
        if (main) act--;
        else bonus--;
        h.rest(id, v.get("cd")
            .getAsInt());
        wait = 20;
        s.log(me.name + ": " + Story.str(v, "n") + ".");
        switch (id) {
            case "sweep":
                s.anim(me, "slam");
                sweep(me, extra - 1);
                break;
            case "stun":
                if (attack(me, to, extra, 0, false, "slam") >= 2) daze(to, 1);
                break;
            case "flurry":
                if (attack(me, to, extra - 1, 0, false, "attack") >= 0) attack(me, to, -1, 0, false, "attack");
                break;
            case "rend":
                if (attack(me, to, extra - 1, 0, true, "claw") >= 0) attack(me, to, -1, 0, true, "claw");
                break;
            case "throw":
                attack(me, to, extra, 0, false, "throw");
                break;
            case "lunge": {
                double l = Math.max(0.1, me.dist(to));
                if (l > 1.9) {
                    float[] p = s.free(to.x + (me.x - to.x) / l * 1.2, to.z + (me.z - to.z) / l * 1.2, me);
                    me.x = p[0];
                    me.z = p[1];
                }
                attack(me, to, extra, 0, false, "leap");
                break;
            }
            case "cleave":
                attack(me, to, extra, 2, true, "slam");
                break;
            case "double":
                if (attack(me, to, extra - 1, 0, false, "shoot") >= 0) attack(me, to, -1, 0, false, "shoot");
                break;
            case "burst":
                if (attack(me, to, extra - 1, 0, false, "shoot") >= 0) spray(me, to, 2.6, -1);
                break;
            case "blast":
                spray(me, to, 2.2, extra);
                push(me, to, 1.6);
                break;
            case "stake": {
                int n = attack(me, to, extra + 1, to.human ? 1 : 0, true, "shoot");
                if (n >= 3 && !to.human) daze(to, 1);
                break;
            }
            case "fright":
                s.anim(me, "cast");
                to.scared = 2;
                break;
            case "shove":
                s.anim(me, "slam");
                to.scared = Math.max(to.scared, 1);
                push(me, to, 2.4);
                break;
            case "hex": {
                s.anim(me, "cast");
                Session.Roll r = s.roll(h, h.name, "Сглаз: Смекалка", me.wit + h.prof[4], 2);
                to.scared = 2;
                if (r.beast && s.beast(h)) return;
                if (r.won && mind(to) && daze(to, 0)) to.mad = true;
                break;
            }
            case "akimbo":
                for (int i = 0; i < 3 && attack(me, to, -1, 0, false, "shoot") >= 0; i++);
                break;
            case "twin":
                for (int i = 0; i < 3 && attack(me, to, -1, 0, false, "attack") >= 0; i++);
                break;
            case "close":
                if (attack(me, to, 0, 0, true, "attack") >= 0) attack(me, to, 0, 0, true, "shoot");
                break;
            case "tumble":
                move += 6;
                break;
            case "combo":
                if (attack(me, to, -1, 0, true, "attack") >= 0) attack(me, to, -1, 0, true, "attack");
                break;
            case "backstab": {
                boolean open = to.skip > 0 || to.scared > 0 || to.mad || to.charm || me.hidden;
                attack(me, to, open ? 2 : 0, open ? 3 : 0, false, "attack");
                break;
            }
            case "dent":
                if (attack(me, to, 0, 0, false, "slam") > 0) to.armor = Math.max(0, to.armor - 1);
                break;
            case "smash":
                if (attack(me, to, 0, 2, true, "slam") >= 3) daze(to, 1);
                push(me, to, 1.8);
                break;
            case "fan":
                for (int i = 0; i < 3 && attack(me, to, -2, 0, false, "shoot") >= 0; i++);
                break;
            case "point":
                attack(me, to, 0, 3, false, "shoot");
                push(me, to, 1.8);
                break;
            case "volley":
                for (int i = 0; i < 2 && attack(me, to, -1, 0, false, "shoot") >= 0; i++);
                spray(me, to, 3, -1);
                break;
            case "snipe":
                me.steady = true;
                attack(me, to, 3, 0, true, "shoot");
                me.steady = false;
                break;
            case "flame":
                spray(me, to, 2.4, 0);
                for (Actor q : new ArrayList<>(s.actors)) if (against(me, q) && by(q, to, 2.4)) q.scared = Math.max(q.scared, 1);
                break;
            case "blink":
                hop(me, to);
                s.fx("k", "sound", "s", "whoosh");
                break;
            case "soar":
                hop(me, to);
                attack(me, to, 0, 1, false, "slam");
                for (Actor q : new ArrayList<>(s.actors)) if (q != to && against(me, q) && by(q, me, 2.6)) attack(me, q, -1, 0, false, "slam");
                break;
            case "mesmer": {
                s.anim(me, "cast");
                Session.Roll r = s.roll(h, h.name, "Гипноз: " + (me.wit > me.cha ? "Смекалка" : "Харизма"), Math.max(me.wit, me.cha) + h.prof[4], 2);
                if (r.beast && s.beast(h)) break;
                if (r.won && mind(to) && daze(to, 2)) s.log(to.name + " смотрит в пустоту и ждёт приказа.");
                break;
            }
            case "entrance": {
                s.anim(me, "cast");
                Session.Roll r = s.roll(h, h.name, "Очарование: Харизма", me.cha + h.prof[4], 2);
                if (r.beast && s.beast(h)) break;
                if (r.won && mind(to) && daze(to, 0)) {
                    to.charm = true;
                    s.log(to.name + " заслоняет собой того, кого любит. Любит вас.");
                }
                break;
            }
            case "swarm":
                s.anim(me, "cast");
                for (Actor q : new ArrayList<>(s.actors)) if (against(me, q) && by(q, to, 2.5)) {
                    s.damage(q, 2, me);
                    q.scared = 2;
                }
                break;
            case "theft": {
                s.anim(me, "cast");
                Session.Roll r = s.roll(h, h.name, "Похищение витэ: Смекалка", me.wit + h.prof[4], 1);
                if (r.beast && s.beast(h)) break;
                if (!r.won) break;
                s.wound(to, r.ok + 1, true, me);
                s.damage(me, -3, null);
                if (to.human) s.hunger(h, -1);
                break;
            }
            case "unseen":
                move += 4;
                s.self(h, id);
                break;
            case "second":
                act++;
                break;
            case "rage":
                act++;
                s.self(h, id);
                break;
            default:
                s.self(h, id);
                break;
        }
        if (v.has("fx")) {
            if (!main || range == 0) s.anim(me, "cast");
            s.toll(h, id, v, to != null && range > 0 ? to : null);
        } else if (!main && range == 0) {
            s.anim(me, "cast");
            s.fx("k", "disc", "id", me.id, "clan", h.clan, "to", -1);
        }
    }

    private void push(Actor me, Actor t, double far) {
        s.later(9, () -> {
            if (s.scene == null || t.down) return;
            double l = Math.max(0.1, me.dist(t)), x = t.x + (t.x - me.x) / l * far, z = t.z + (t.z - me.z) / l * far;
            if (s.scene.walkable(x, z) && s.scene.open(t.x, t.z, x, z) && Math.abs(s.scene.height(x, z) - s.scene.height(t.x, t.z)) < 0.7) {
                t.x = x;
                t.z = z;
            }
        });
    }

    /** For the tests: the others pass until it is the turn of this player. */
    void until(String user) {
        for (int i = 0; i < 60 && now() != null && (now().hero == null || !now().hero.user.equals(user)); i++) next();
    }

    @Override
    public String toString() {
        StringBuilder b = new StringBuilder("round " + round + " cur " + cur + " act " + act + " wait " + wait + " timer " + timer);
        for (Slot q : order) b.append(" | ").append(q.a.name).append(' ').append(q.a.hp).append(q.a.down ? " down" : "").append(" skip ").append(q.a.skip).append(" at ").append((int) q.a.x).append(',').append((int) q.a.z);
        return b.toString();
    }

    JsonObject state() {
        JsonArray l = new JsonArray();
        for (Slot q : order) if (!q.a.down) l.add(new JsonPrimitive(q.a.id));
        Actor a = now();
        JsonArray aims = new JsonArray(); // what the one whose turn it is could hit from here
        if (a != null && a.hero != null && !a.beast && !a.down) for (Actor q : s.actors) if (!q.down && q != a && (q.side == Actor.ENEMY || q.beast) && a.dist(q) < 22) {
            int c = shade(s, a, q);
            boolean gun = a.gun && !a.claws && a.hero.ranged() != null && a.dist(q) > 1.9;
            aims.add(Session.o("id", q.id, "c", c, "p", !gun ? -1 : a.dist(q) > 14 ? -2 : c == 3 ? 0 : chance(a, q, c)));
        }
        return Session.o("aims", aims, "order", l, "cur", a == null ? -1 : a.id, "move", Math.round(move * 10) / 10.0, "act", act, "bonus", bonus, "left", timer / 20, "round", round);
    }
}
