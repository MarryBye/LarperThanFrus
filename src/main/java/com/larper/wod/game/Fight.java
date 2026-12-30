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

    public boolean has(Actor a) {
        for (Slot q : order) if (q.a == a) return true;
        return false;
    }

    private Slot slot(Actor a) {
        Slot q = new Slot();
        q.a = a;
        q.init = a.dex + 1 + s.rnd.nextInt(10);
        a.path.clear();
        a.dazed = -9;
        if (a.sheet.mark("seer") > 0) a.sheet.buff("omen", 99); // insight of the clan: the first blow is no surprise
        if (a.hero == null) for (String m : a.sheet.moves()) if (s.rnd.nextBoolean()) a.sheet.cool.merge(m, Sheet.TURN, Math::max); // nobody shows everything at once
        if (a.hero != null) {
            s.close(a.hero);
            s.release(a.hero);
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

    /** Whether a cry comes through: the way on foot, a shut door counts for four steps more. */
    private boolean hears(Actor a, Actor q, double far) {
        return a.dist(q) < far && s.way(a, q.x, q.z) < far * 1.3;
    }

    private boolean ours;

    boolean gather(Actor by, Actor target, String group) {
        ours = by.hero != null;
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
                if (a.hero != null && (a.sneak || a.hero.slip > s.ticks)) break;
                if (d < (a.hero != null ? 20 : 13) && s.scene.sees(a.x, a.z, q.x, q.z) || hears(a, q, a.hero != null ? 10 : 6)) {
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

    /** Those who have got away from this fight. */
    final List<Hero> fled = new ArrayList<>();
    /** Steps to a foe who sees the one who wants to go, and to one who does not. */
    private static final int FAR = 10, HIDDEN = 5;

    /** Why there is no way out of the fight now, or null. */
    String stuck(Actor me) {
        if (me.beast || me.mad || me.charm) return "Тело вас не слушается.";
        if (s.held()) return "Отсюда не убежать: вокруг только нефть.";
        Actor near = null;
        boolean seen = false;
        for (Slot q : order) {
            Actor e = q.a;
            if (e == me || e.down || e.skip > 0 || e.side != Actor.ENEMY && !e.beast) continue;
            boolean sees = s.scene.sees(e.x, e.z, me.x, me.z);
            if (sees && e.chief && me.dist(e) < 22) return "Главарь смотрит на вас: " + e.name + ". Уйдите из виду.";
            if (me.dist(e) < (sees ? FAR : HIDDEN) && (near == null || me.dist(e) < me.dist(near))) {
                near = e;
                seen = sees;
            }
        }
        return near == null ? null : (seen ? "Враг видит вас: " : "Враг слишком близко: ") + near.name + ", шагов " + (int) me.dist(near) + ". Нужно " + (seen ? FAR + " или скрыться из виду." : HIDDEN + ".");
    }

    List<Actor> foes() {
        List<Actor> l = new ArrayList<>();
        for (Slot q : order) if (!q.a.down && q.a.side == Actor.ENEMY) l.add(q.a);
        return l;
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
        if (ours) for (Slot q : order) if (q.a.hero != null) { // whoever is attacked is a victim, not a monster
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
                for (Actor q : new ArrayList<>(s.actors)) if (q.hero == null && q.starved() && q.side == Actor.NEUTRAL && !q.down && !q.beast) for (Slot e : new ArrayList<>(order)) if (!e.a.down && e.a.dist(q) < 11) { // the smell of blood
                    if (s.craving(q.sheet)) s.unleash(q);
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
            Sheet h = a.sheet;
            if (!order.get(cur).fresh && h.clock(Sheet.TURN)) s.sync(h);
            order.get(cur).fresh = false;
            if (h.vitae() && h.bonus("thirst") > 0 && ++h.thirst > 2) {
                h.thirst = 0;
                if (h.hunger < 5) s.note(h, "Вещь на вас пьёт вашу кровь. Голод +1.");
                s.hunger(h, 1);
            }
            if (s.craving(h)) s.unleash(a);
            if (a.beast) a.fury++;
            move = 4 + a.dex + h.bonus("steps") + Math.min(0, h.ease()) + (h.has("haste") ? 3 : 0) + (h.has("wolf") ? 4 : 0) - (h.has("weak") ? 2 : 0) + (a.beast ? 4 : 0);
            act = h.buffs.remove("quick") != null ? 2 : 1;
            bonus = 1;
            a.cover = false;
            stuck = 0;
            moved = false;
            thought.clear();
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
            if (q == null || q.down || has(q) || q.sneak || h.slip > s.ticks) continue;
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
        else if (a.hero != null && !a.mad && !a.charm) {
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
            if (a.hero.auto) {
                pilot(a.hero);
                return;
            }
            if (timer <= 1) now().hero.away = true;
            if (--timer <= 0 || act == 0 && bonus == 0 && move < 0.6) next();
        } else think(a);
    }

    /** Has already looked for a better place this turn. */
    private boolean moved;
    /** Powers he has already thought about this turn. */
    private final java.util.Set<String> thought = new java.util.HashSet<>();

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
            s.noise("bang", gate.x, gate.z);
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
        s.noise("bang", a.x, a.z);
        s.log(a.name + " одним прыжком оказывается рядом с жертвой: " + t.name + ".");
        s.dirty = true;
        wait = 14;
    }

    /** Plays for somebody who is away: heals and raises in time, strikes the weakest within reach, spends no blood of his on powers. */
    private void pilot(Hero h) {
        Actor me = h.actor, t = null, fallen = null;
        if (++stuck > 9) {
            next();
            return;
        }
        double best = 1e9;
        for (Actor a : s.actors) {
            if (a.hero != null && a.down && (fallen == null || a.dist(me) < fallen.dist(me))) fallen = a;
            if (a == me || a.down || a.side != Actor.ENEMY && !a.beast || !has(a)) continue;
            boolean at = by(me, a, 1.9) || me.gun && !me.claws && me.dist(a) < 14 && shade(s, me, a) < 3;
            double v = a.hp + (at ? 0 : 20 + me.dist(a) * 3) + (a.magic.isEmpty() ? 0 : 4);
            if (v < best) {
                best = v;
                t = a;
            }
        }
        if (t == null) {
            next();
            return;
        }
        if (bonus > 0 && me.hp * 5 < me.max * 2) {
            for (String i : new String[] { "blood", "vitae" }) if (h.items.contains(i)) {
                act(h, "item", Session.o("item", i));
                return;
            }
            if (h.hunger < 4 && s.noMend(h) == null) {
                act(h, "mend", Session.o());
                return;
            }
        }
        if (act > 0 && fallen != null && by(me, fallen, 2.2) && me.hp * 3 > me.max) {
            int was = act;
            act(h, "raise", Session.o("to", fallen.id));
            if (act < was) return;
        }
        double d = me.dist(t);
        boolean near = by(me, t, 1.9), shoot = me.gun && !me.claws && d > 1.9 && d < 14 && shade(s, me, t) < 3;
        if (act > 0 && s.path().equals("mercy") && Session.yields(t) && !t.beast && t.hp * 2 <= t.max && d < 9 && shade(s, me, t) < 3) {
            act(h, "mercy", Session.o("to", t.id));
            return;
        }
        if (act > 0 && (near || shoot)) {
            if (!moved) for (String m : h.moves()) { // what the hands know costs no blood
                JsonObject v = Story.obj("moves", m);
                double r = v.get("r").getAsDouble();
                if (h.left(m) > 0 || v.has("art") || v.has("ally") || !Story.str(v, "c").equals("a") || r <= 0 || (near ? r > 2 : r <= 2) || d > r) continue;
                moved = true;
                int was = act;
                cast(me, m, t);
                if (act != was) return;
                break;
            }
            act(h, "attack", Session.o("to", t.id));
            return;
        }
        if (act > 0) {
            Scene.Thing gate = gate(me, t);
            if (gate != null && me.dist(gate.x, gate.z) <= 2.4) {
                act(h, "do", Session.o("id", gate.id, "act", "break"));
                return;
            }
            if (move > 0.6) {
                approach(me, gate == null ? t.x : gate.x, gate == null ? t.z : gate.z, gate != null ? 1.2 : me.gun && !me.claws ? 7 : 1.3);
                if (!me.path.isEmpty()) return;
            }
            if (bonus > 0) {
                act(h, "dash", Session.o());
                return;
            }
        }
        if (bonus > 0 && me.gun && s.scene.cover(me.x, me.z)) act(h, "cover", Session.o());
        next();
    }

    private void think(Actor a) {
        if (++stuck > 9) {
            a.mad = a.charm = false;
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
        boolean own = !a.mad && !a.charm;
        if (own && blood(a, t) || own && wits(a, t)) return;
        double d = a.dist(t);
        if (own && hurls(a, t, d)) return;
        boolean gun = a.gun && !a.claws;
        int shade = gun ? shade(s, a, t) : 3;
        boolean shoot = d < 12 && shade < 3;
        boolean reach = d < 1.9 && s.scene.open(a.x, a.z, t.x, t.z);
        if (act > 0 && shoot && !reach && shade == 2 && !moved && move > 2 && d > 2.5) { // a better place first
            moved = true;
            approach(a, t.x, t.z, 7);
            if (!a.path.isEmpty()) return;
        }
        if (act > 0 && (reach || shoot)) {
            act--;
            Actor m = s.ward;
            if (a.hero == null && !a.beast && m != null && !m.down && s.rnd.nextInt(4) == 0 && (gun ? a.dist(m) < 10 && shade(s, a, m) < 3 : a.dist(m) < 1.9 && s.scene.open(a.x, a.z, m.x, m.z))) { // they have come for him
                attack(a, m, 0, 0, false, gun ? "shoot" : "attack");
                return;
            }
            attack(a, t, 0, 0, false, shoot && !reach ? "shoot" : bare(a) ? "claw" : "attack");
            return;
        }
        Scene.Thing gate = act > 0 && !reach && !"deer rat wolf dog".contains(a.model) ? gate(a, t) : null;
        if (gate != null && a.dist(gate.x, gate.z) <= 2.2) {
            act--;
            wait = 16;
            a.face(gate.x, gate.z);
            s.anim(a, "attack");
            s.noise("bang", gate.x, gate.z);
            s.log(a.name + " выбивает дверь.");
            s.open(gate.id);
            return;
        }
        if (gate != null && move > 0.6) {
            approach(a, gate.x, gate.z, 1.2);
            if (!a.path.isEmpty()) return;
        }
        if (act > 0 && move > 0.6) {
            approach(a, t.x, t.z, gun ? 7 : 1.3);
            if (!a.path.isEmpty()) return;
        }
        if (act > 0 && bonus > 0 && !reach) {
            bonus--;
            move += 4;
            return;
        }
        if (bonus > 0 && gun && s.scene.cover(a.x, a.z)) {
            bonus--;
            a.cover = true;
        }
        a.mad = a.charm = false;
        next();
    }

    /** Talons that no human hand has: such a wound does not heal like the others. */
    private static boolean bare(Actor a) {
        return a.hero == null && !a.human && a.sheet.hit > 1 && a.sheet.melee() == null;
    }

    // ---------------------------------------------------------------- the blood of the others

    /** Drinks, closes his wounds and wakes the blood by the same rules as the players do. */
    private boolean blood(Actor a, Actor t) {
        Sheet h = a.sheet;
        if (!h.vitae() || !thought.add("blood")) return false;
        boolean low = a.hp * 9 < a.max * 4;
        if (bonus > 0 && (h.hunger > 3 || low) && a.pocket.remove("blood")) {
            bonus--;
            wait = 20;
            s.log(a.name + " рвёт зубами пакет с кровью.");
            s.drink(h, false);
            return true;
        }
        if (act > 0 && h.hunger > 2 && by(a, t, 2) && s.rnd.nextInt(100) < 20 * (h.hunger - 1)) {
            act--;
            bite(a, t);
            return true;
        }
        if (bonus > 0 && low && h.hunger < 4 && s.rnd.nextInt(100) < 60) {
            bonus--;
            wait = 20;
            s.log(a.name + ": раны закрываются сами.");
            s.mend(h);
            return true;
        }
        if (a.chief && act > 0 && h.hunger < 4 && a.dist(t) < 3 && s.rnd.nextInt(3) == 0) s.surge(h);
        return false;
    }

    /** Fangs instead of a blow. The living feed; from one of the dead only a mouthful is stolen, and he feels it. */
    private void bite(Actor a, Actor to) {
        int was = to.hp;
        if (attack(a, to, 0, -1, false, "feed") <= 0) return;
        s.later(9, () -> {
            if (a.down || to.hp >= was) return;
            if (to.human || to.sheet.vitae() && to.hero != null != (a.hero != null)) s.hunger(a.sheet, -1);
            if (!to.human) s.hunger(to.sheet, 1);
            s.damage(a, -2, null);
        });
    }

    // ---------------------------------------------------------------- one book of powers for everybody

    /** Whether a foreign will takes hold of this head at all. */
    private boolean mind(Actor t) {
        float k = Session.through(t, "mind");
        if (t.sheet.has("quell")) k = 0;
        if (k >= 1 || s.rnd.nextFloat() < k) return true;
        s.log(t.name + ": чужая воля соскальзывает с него.");
        return false;
    }

    /** Takes turns away. The old ones shake it off every other time, and nobody is held twice in a row. */
    private boolean daze(Actor t, int n) {
        if (t.chief && s.rnd.nextBoolean()) {
            s.log(t.name + " стряхивает чужую волю. Кровь старше вашей.");
            return false;
        }
        boolean strong = t.chief || t.hero != null;
        if (strong && round - t.dazed < 3) {
            s.log(t.name + " уже знает этот трюк.");
            return false;
        }
        t.dazed = round;
        t.skip = Math.min(Math.max(t.skip, strong ? 1 : n), t.skip + n);
        return true;
    }

    /** Those of the other side who are in the fight and can be seen, in no order. */
    private List<Actor> foes(Actor a, double far) {
        List<Actor> l = new ArrayList<>();
        for (Slot q : order) if (foe(a, q.a) && q.a.dist(a) <= far && !q.a.hidden && s.scene.sees(a.x, a.z, q.a.x, q.a.z)) l.add(q.a);
        Collections.shuffle(l, s.rnd);
        return l;
    }

    private List<Actor> friends(Actor a, double far) {
        List<Actor> l = new ArrayList<>();
        for (Slot q : order) if (!q.a.down && q.a.side == a.side && !q.a.beast && q.a.dist(a) <= far) l.add(q.a);
        return l;
    }

    private boolean foe(Actor a, Actor q) {
        return against(a, q) || q != a && !q.down && q.beast;
    }

    /** Whether the one it is aimed at stands it. */
    private boolean stands(Actor q, String what, int need) {
        Sheet h = q.sheet;
        if (what.equals("Воля") && (h.has("quell") || Session.through(q, "mind") <= 0)) return true;
        int pool = what.equals("Воля") ? Math.max(q.cha, q.wit) + h.dice(4) : what.equals("Смекалка") ? q.wit + h.dice(4) : what.equals("Ловкость") ? q.dex + h.dice(3) : q.str + h.dice(2);
        return s.roll(h, q.name, "Устоять: " + what, pool, need).won;
    }

    /** One will against another: a trained one asks for a success more. */
    private boolean will(Actor me, Actor to, String name, int stat, int need) {
        Session.Roll r = s.roll(me.sheet, me.name, name + ": " + Sheet.STAT_NAMES[stat], me.sheet.stat(stat) + me.sheet.dice(4), need + (to != null && to.sheet.dice(4) > 1 ? 1 : 0));
        if (r.beast && s.beast(me.sheet)) return false;
        return r.won && (to == null || mind(to));
    }

    private void hop(Actor a, Actor t) {
        double l = Math.max(0.1, a.dist(t));
        if (l <= 1.9) return;
        float[] p = s.free(t.x + (a.x - t.x) / l * 1.2, t.z + (a.z - t.z) / l * 1.2, a);
        a.path.clear();
        a.x = p[0];
        a.z = p[1];
    }

    /** One of the things he can do, if any is ready and good for something now. Those who lead think of them more often. */
    private boolean wits(Actor a, Actor t) {
        List<String> l = a.sheet.moves();
        Collections.shuffle(l, s.rnd);
        for (String id : l) {
            JsonObject v = Story.obj("moves", id);
            String c = Story.str(v, "c");
            if (a.sheet.left(id) > 0 || a.sheet.dry(id) || c.equals("a") && act < 1 || c.equals("b") && bonus < 1 || (v.has("rouse") || v.has("blood")) && a.sheet.vitae() && a.sheet.hunger > (a.chief ? 3 : 2)) continue;
            Actor to = good(a, id, v, t);
            if (to == null || !thought.add(id) || s.rnd.nextInt(100) >= (a.chief ? WITS * 2 : v.has("art") ? WITS : WITS * 2 / 3)) continue;
            if (cast(a, id, to)) return true;
        }
        return false;
    }

    /** How often of a hundred a plain foe remembers what he can do. */
    private static final int WITS = Integer.getInteger("wod.wits", 40);

    /** Whom it would help or hurt now; null when it is of no use. New moves without a line here are used by their range alone. */
    private Actor good(Actor a, String id, JsonObject v, Actor t) {
        double d = a.dist(t), r = v.get("r")
            .getAsDouble();
        boolean gun = a.gun && !a.claws, hurt = a.hp * 2 < a.max, reach = by(a, t, 1.9), shot = gun && d < 12 && shade(s, a, t) < 3;
        if (v.has("call")) {
            int n = 0;
            for (Slot q : order) if (q.a.summoned && !q.a.down) n++;
            return n < 1 + s.heroes.size() / 2 ? a : null;
        }
        switch (id) {
            case "celerity":
            case "second":
            case "rage":
                return (reach || shot) && (!v.has("blood") || a.sheet.hunger < 3) ? a : null;
            case "prowess":
                return !gun && d < 4 ? a : null;
            case "aim":
            case "auspex":
                return shot || reach ? a : null;
            case "shape":
            case "wolf":
                return a.gun || a.claws ? null : a;
            case "tumble":
            case "unseen":
                return !gun && d > 5 ? a : null;
            case "vanish":
            case "mist":
            case "gift":
                return hurt ? a : null;
            case "feast":
                return hurt && a.sheet.hunger < 3 ? a : null;
            case "calm":
                return a.sheet.hunger > 2 ? a : null;
            case "awe":
            case "share":
            case "forget":
                return null;
            case "brace":
            case "parry":
            case "flesh":
            case "marble":
            case "majesty":
            case "omen":
                return d < 7 || hurt ? a : null;
            case "defy":
                return hurt && d < 8 ? a : null;
            case "cloak":
                return friends(a, 6).size() > 1 ? a : null;
            case "terror": {
                List<Actor> l = foes(a, 7);
                l.removeIf(q -> q.scared > 0);
                return l.isEmpty() ? null : l.get(0);
            }
            case "nova":
                return a.sheet.hunger < 3 && !foes(a, 3.5).isEmpty() ? a : null;
            case "anoint":
                for (Actor q : friends(a, r)) if (q.hp * 5 < q.max * 3) return a;
                return null;
            case "primium":
                for (Actor q : foes(a, r)) for (String b : q.sheet.buffs.keySet()) if (!b.equals("omen")) return q;
                return null;
            case "quell":
                for (Actor q : friends(a, r)) if (q.mad || q.starved()) return q;
                return null;
            case "endure":
                for (Actor q : friends(a, r)) if (q != a && q.hp * 5 < q.max * 3) return q;
                return null;
            case "rush":
                for (Actor q : foes(a, r)) if (q.hp < t.hp && q.dist(a) > 2.5) t = q;
                return a.dist(t) > 2.5 && a.dist(t) < r ? t : null;
            case "blink":
            case "lunge":
            case "soar":
            case "throw":
                return !gun && d > 2.5 && d <= r && shade(s, a, t) < 3 ? t : null;
            case "fright":
            case "hex":
                return d <= r && t.scared == 0 && shade(s, a, t) < 3 ? t : null;
            case "backstab":
                return reach && (t.skip > 0 || t.scared > 0 || t.mad || a.hidden) ? t : null;
            case "sweep":
                return near(a, 2.5) > 1 ? a : null;
            case "quench":
                for (Actor q : foes(a, r)) if (q.sheet.vitae() && shade(s, a, q) < 3) return q;
                return null;
            case "entrance":
            case "madness":
            case "lullaby":
                for (Actor q : foes(a, r)) if (foes(a, 20).size() > 1 && !q.mad && !q.charm && shade(s, a, q) < 3) return q;
                return null;
            default:
        }
        if (v.has("ally")) {
            for (Actor q : friends(a, r)) if (q != a) return q;
            return null;
        }
        if (v.has("wide")) {
            List<Actor> l = foes(a, r);
            return l.isEmpty() ? null : l.get(0);
        }
        if (r == 0) return d < 7 ? a : null;
        if (r <= 2) return reach && (!id.equals("close") || a.gun) ? t : null;
        if (!v.has("art")) return shot && !reach && d <= r ? t : null; // a shot of some kind
        if (d <= r && shade(s, a, t) < 3) return t;
        for (Actor q : foes(a, r)) if (shade(s, a, q) < 3) return q;
        return null;
    }

    private int near(Actor a, double r) {
        int n = 0;
        for (Actor q : s.actors) if (against(a, q) && by(q, a, r)) n++;
        return n;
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

    /** A sight finds what looks out from behind the cover. */
    private static int stops(int shade, Gear gun) {
        return Math.max(0, STOPS[shade] - (gun == null ? 0 : 10 * gun.get("view")));
    }

    /** How well the target is hidden from the one who shoots: 0 open, 1 half, 2 almost whole, 3 out of reach. */
    static int shade(Session s, Actor a, Actor b) {
        int c = s.scene.aim(a.x, a.z, b.x, b.z, Scene.tall(b.model), b.cover);
        return a.steady && c < 3 ? 0 : c;
    }

    /** Chance in percent that a plain shot hits: one success is needed on dice that succeed from six up, and then the cover may still catch it. */
    int chance(Actor a, Actor b, int shade) {
        Sheet h = a.sheet;
        int pool = pool(a, b, h.ranged(), true) + (h.has("surge") ? 2 : 0) - (h.has("fear") ? 2 : 0) - (h.has("weak") ? 2 : 0);
        pool = Math.max(1, Math.min(Session.DICE, pool));
        return (int) Math.min(99, Math.round((1 - Math.pow(0.5, pool)) * (100 - stops(Math.min(2, shade), h.ranged()))));
    }

    /** Dice of a plain blow or shot, the same count for everybody. */
    private static int pool(Actor a, Actor b, Gear held, boolean shot) {
        Sheet h = a.sheet;
        return (shot ? a.dex : a.str) - (a.scared > 0 ? 2 : 0) + (a.beast ? 3 : 0) + (a.hidden ? 2 : 0) + h.dice(shot ? 0 : held == null ? 2 : Gear.skill(held.base)) + h.help(shot ? 1 : 0, h.bonus(shot ? "aim" : "edge") + h.suits(held)) + h.gift(held, shot) + (h.has("aim") ? 3 : 0) + (!shot && h.has("wolf") ? 1 : 0) - (b.sheet.has("majesty") ? 3 : 0);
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
        boolean shot = how.equals("shoot"), claws = a.claws || a.beast;
        Sheet h = a.sheet;
        Gear held = !shot && claws ? null : shot ? h.ranged() : h.melee();
        if (dice < 0 && held != null) dice = Math.min(0, dice + held.get("kick"));
        int pool = pool(a, b, held, shot) + dice;
        int shade = shot || how.equals("throw") ? Math.min(2, shade(s, a, b)) : 0;
        int dark = a.hidden ? h.mark("shadow") + (h.master(3) ? 2 : 0) : 0, thin = held == null ? 0 : held.get("bore") + (!shot && h.master(1) ? 1 : 0);
        a.hidden = false;
        if ((h.buffs.remove("hidden") != null | h.buffs.remove("aim") != null | h.buffs.remove("mist") != null)) s.sync(h);
        if (a.hero != null && shot && h.bonus("quiet") == 0) s.seen(a, "стрельбу", 13);
        if (a.scared > 0) a.scared--;
        a.face(b.x, b.z);
        s.anim(a, how);
        Session.Roll r = s.roll(a.beast ? null : h, a.name, (shot ? "Выстрел: Ловкость" : "Удар: Сила") + (shade == 0 ? "" : shade == 1 ? ", цель за укрытием" : ", цель почти не видна"), pool, 1);
        if (r.beast && s.beast(h)) return -1;
        boolean caught = r.ok > 0 && s.rnd.nextInt(100) < stops(shade, shot ? held : null);
        if (caught) s.log((how.equals("throw") ? "Нож" : "Выстрел") + " принимает на себя укрытие.");
        int n = caught ? 0 : r.ok;
        // superficial damage is halved for everybody; claws, fangs and fire are aggravated, and so are blades and bullets for mortals
        String base = held != null ? held.base : "";
        boolean whole = claws || how.equals("feed") || how.equals("claw") || shot && Gear.burns(base) || b.human && (shot || held != null && held.cuts());
        if (r.messy && a.hero != null) s.seen(a, "расправу", 12, a.claws || a.beast || how.equals("feed") ? 2 : 0);
        if (a.hero != null && how.equals("feed")) s.seen(a, "клыки", 9);
        String kind = claws || how.equals("feed") || how.equals("claw") ? "" : shot && Gear.burns(base) ? "fire" : shot ? "gun" : how.equals("throw") || held != null && held.cuts() ? "blade" : held == null ? "fist" : "blunt";
        int blow = a.beast ? 3 + h.level / 3 : shot ? h.shot() : h.blow(held) + (a.claws ? 2 : 0);
        float skin = Session.through(b, kind);
        s.later(shot ? 4 : 8, () -> {
            if (shot) s.fx("k", "shot", "id", a.id, "to", b.id, "miss", n <= 0);
            if (n <= 0) {
                s.fx("k", "miss", "id", b.id);
                return;
            }
            int sure = Math.min(n, Session.SOFT) + Math.max(0, n - Session.SOFT + 1) / 2;
            int dmg = Math.round((sure + blow + more + dark + (r.messy ? 1 : 0)) * skin) - (pierce || claws ? 0 : Math.max(0, b.armor - thin));
            if (a.hero != null) s.feel(b, kind, skin);
            s.blow = how.equals("feed") ? "bite" : kind.isEmpty() ? "claw" : kind;
            s.wound(b, dmg, whole, a);
            s.blow = "";
            if (!shot && h.bonus("leech") > 0 && !a.down && a.hp < a.max) s.damage(a, -h.bonus("leech"), null);
        });
        return Math.max(0, n);
    }

    // ---------------------------------------------------------------- what flies out of the hand

    private static JsonObject toss(String kind) {
        return Story.ROOT.getAsJsonObject("toss")
            .getAsJsonObject(kind);
    }

    /** Bursts where it falls. */
    static boolean bomb(String item) {
        return toss("items").has(item);
    }

    private static JsonObject prop(Scene c, String what) {
        int i = Integer.parseInt(what.substring(1));
        return i < 0 || i >= c.props.size() ? null : toss("props").getAsJsonObject(c.props.get(i).type);
    }

    /** Why it cannot be thrown now, or null. what: an item, "g12" a weapon of the backpack, "p45" a piece of furniture. */
    static String lift(Session s, Hero h, String what) {
        if (what.matches("g\\d{1,9}")) {
            Gear g = h.gear(Integer.parseInt(what.substring(1)));
            return g == null || !toss("gear").has(g.base) ? "Этого нет под рукой." : null;
        }
        if (what.matches("p\\d{1,6}")) {
            JsonObject p = prop(s.scene, what);
            if (p == null || !s.scene.reach(Integer.parseInt(what.substring(1)), h.actor.x, h.actor.z)) return "До этого не дотянуться.";
            int need = Gear.num(p, "st", 1);
            return power(h) < need ? "Не поднять: " + Story.str(p, "name")
                .toLowerCase() + ". Нужна Сила " + need + ", у вас " + power(h) + "." : null;
        }
        return bomb(what) && h.items.contains(what) ? null : "Этого нет под рукой.";
    }

    /** Strength for lifting: the blood that has been woken for it counts. */
    static int power(Sheet h) {
        return h.stat(0) + (h.has("might") ? 2 : 0) - (h.has("weak") || h.has("wither") ? 2 : 0);
    }

    /** Heavy things do not fly far. */
    static double far(Hero h, String what, Scene c) {
        int far = Story.ROOT.getAsJsonObject("toss")
            .get("far")
            .getAsInt();
        if (!what.startsWith("p")) return far;
        JsonObject p = prop(c, what);
        return p == null ? 0 : Math.min(far, 6 + 2 * (power(h) - Gear.num(p, "st", 1)));
    }

    private void toss(Hero h, String what, Actor to) {
        Actor me = h.actor;
        if (act < 1) {
            s.note(h, "Основное действие потрачено.");
            return;
        }
        String no = lift(s, h, what);
        if (no != null) {
            s.note(h, no);
            return;
        }
        double far = far(h, what, s.scene);
        if (to == null || to.down || to == me || me.dist(to) > far + 0.1 || shade(s, me, to) > 2) {
            s.note(h, to != null && !to.down && me.dist(to) <= far ? "Цель за преградой: не долетит." : "Нужна цель на виду не дальше " + (int) far + " шагов.");
            return;
        }
        act--;
        if (what.matches("p\\d+")) {
            int i = Integer.parseInt(what.substring(1));
            hurl(me, to, s.scene.props.get(i).type, prop(s.scene, what), i, null);
        } else if (what.matches("g\\d+")) {
            Gear g = h.gear(Integer.parseInt(what.substring(1)));
            if (h.wears(g)) h.worn[h.where(g)] = null;
            h.bag.remove(g);
            s.dress(me);
            hurl(me, to, g.base, null, -1, g);
        } else {
            h.items.remove(what);
            hurl(me, to, what, toss("items").getAsJsonObject(what), -1, null);
        }
    }

    /** By the rules of a shot: Dexterity, the better of the two skills that know how, cover. What misses falls beside, and what bursts bursts there. */
    private void hurl(Actor a, Actor b, String what, JsonObject o, int prop, Gear blade) {
        Sheet h = a.sheet;
        boolean bomb = bomb(what) && prop < 0;
        int st = o == null ? 1 : Gear.num(o, "st", 1), hard = blade != null ? blade.power() : Gear.num(o, "n", 1);
        String name = blade != null ? blade.name : bomb ? Story.item(what) : Story.str(o, "name");
        double x0 = a.x, z0 = a.z;
        if (prop >= 0) {
            Scene.Prop p = s.scene.props.get(prop);
            x0 = p.x;
            z0 = p.z;
            s.scene.take(prop);
            s.things();
        }
        int shade = Math.min(2, shade(s, a, b));
        int pool = a.dex - (a.scared > 0 ? 2 : 0) + (a.hidden ? 2 : 0) + Math.max(h.dice(0), h.dice(blade != null ? 1 : 2)) + h.help(1, h.bonus("aim")) + (h.has("aim") ? 3 : 0) - (b.sheet.has("majesty") ? 3 : 0);
        a.hidden = false;
        if (h.buffs.remove("hidden") != null | h.buffs.remove("aim") != null | h.buffs.remove("mist") != null) s.sync(h);
        if (a.scared > 0) a.scared--;
        a.face(b.x, b.z);
        s.anim(a, "throw");
        s.log(a.name + " бросает: " + name + ".");
        s.dirty = true;
        Session.Roll r = s.roll(h, a.name, "Бросок: Ловкость" + (shade == 0 ? "" : shade == 1 ? ", цель за укрытием" : ", цель почти не видна"), pool, 1);
        boolean caught = r.ok > 0 && s.rnd.nextInt(100) < STOPS[shade], hit = r.won && !caught;
        if (caught) s.log("Укрытие принимает бросок на себя.");
        double x = b.x, z = b.z, d = Math.max(0.5, a.dist(b));
        if (!hit) for (int k = 0; k < 20; k++) { // short of it, past it or beside it
            double w = s.rnd.nextDouble() * Math.PI * 2, far = 1.6 + s.rnd.nextDouble() * 1.4, qx = b.x + Math.sin(w) * far, qz = b.z + Math.cos(w) * far;
            if (!s.scene.open(b.x, b.z, qx, qz)) continue;
            x = qx;
            z = qz;
            break;
        }
        int fly = 8 + (int) (d * 1.3);
        wait = fly + 24;
        s.fx("k", "toss", "id", a.id, "w", what, "p", prop >= 0, "x", x0, "z", z0, "tx", x, "tz", z, "t", fly, "to", hit && !bomb ? b.id : -1, "s", bomb ? Story.str(o, "kind") : blade != null ? "metal" : Story.str(o, "s"));
        if (a.hero != null && (st > 4 || bomb && !what.equals("gas"))) s.seen(a, st > 4 ? "силу, которой у людей нет" : "взрыв", 14, st > 4 ? 2 : 1);
        if (b.side == Actor.NEUTRAL && !a.beast) s.hostile(b);
        add(b);
        final double fx = x, fz = z;
        int ok = r.ok;
        String mat = o == null ? "" : Story.str(o, "s");
        s.later(fly, () -> {
            if (!bomb) s.noise(blade != null ? hit ? "hit_blade" : "clang" : mat.equals("wood") ? "crack" : mat.equals("glass") ? "glass" : mat.equals("metal") ? "clang" : mat.equals("soft") ? "fall" : "slam", fx, fz);
            else if (Story.str(o, "kind").equals("fire")) s.noise("glass", fx, fz);
            if (bomb) burst(a, Story.str(o, "kind"), fx, fz, o.get("r")
                .getAsDouble(), hard);
            else if (hit) {
                if (blade != null) b.bag.add(blade); // stays in him, and can be found on the body
                int sure = Math.min(ok, Session.SOFT) + Math.max(0, ok - Session.SOFT + 1) / 2, dmg = Math.round((sure + hard + Math.max(0, power(h) - st) / 2) * Session.through(b, blade != null ? "blade" : "blunt")) - b.armor;
                s.blow = blade != null ? "blade" : "blunt";
                s.wound(b, dmg, blade != null && b.human, a);
                s.blow = "";
                if (st > 3 && !b.down) daze(b, 1);
            } else s.fx("k", "miss", "id", b.id);
            s.dirty = true;
        });
        if (r.beast) s.later(fly + 6, () -> { if (s.beast(h)) act = bonus = 0; });
    }

    /** Fire burns everybody, splinters tear the living, and gas takes the breath of those who still breathe. */
    private void burst(Actor a, String kind, double x, double z, double r, int n) {
        s.fx("k", kind.equals("fire") ? "fire" : "burst", "x", x, "z", z, "s", kind, "r", r);
        for (Actor q : new ArrayList<>(s.actors)) if (!q.down && q.dist(x, z) < r && s.scene.open(x, z, q.x, q.z) && !"marcus".equals(q.key)) {
            if (q.side == Actor.NEUTRAL) s.hostile(q);
            if (kind.equals("fire")) s.burn(q, q.human ? n : n + 1, a);
            else if (kind.equals("frag")) {
                s.blow = "gun";
                s.wound(q, Math.round((q.dist(x, z) < 1.2 ? n + 2 : n) * Session.through(q, "gun")) - q.armor, q.human, a);
                s.blow = "";
            } else if (q.human && !stands(q, "Сила", 3)) {
                s.wound(q, n + q.armor, false, a);
                if (!q.down) weaken(q, 2);
            } else q.scared = Math.max(q.scared, 1); // the dead do not breathe, but they still have eyes
        }
    }

    /** A bottle or a grenade out of the pocket, or a chair for the one who cannot reach. */
    private boolean hurls(Actor a, Actor t, double d) {
        if (act < 1 || a.beast || a.hero != null || d < 3.4 || !Session.yields(a) || !thought.add("hurl") || shade(s, a, t) > 2) return false;
        for (String i : a.pocket) if (bomb(i) && d <= 12 && s.rnd.nextInt(100) < WITS) {
            JsonObject o = toss("items").getAsJsonObject(i);
            boolean own = a.dist(t) < 4.5;
            for (Actor q : s.actors) own |= !q.down && q.side == a.side && q.dist(t) < o.get("r")
                .getAsDouble() + 1;
            if (own) continue;
            a.pocket.remove(i);
            act--;
            hurl(a, t, i, o, -1, null);
            return true;
        }
        if (a.gun || d > 8 || s.rnd.nextInt(100) >= WITS) return false;
        for (int i = 0; i < s.scene.props.size(); i++) {
            JsonObject p = toss("props").getAsJsonObject(s.scene.props.get(i).type);
            if (p == null || !s.scene.reach(i, a.x, a.z) || power(a.sheet) < Gear.num(p, "st", 1)) continue;
            act--;
            hurl(a, t, s.scene.props.get(i).type, p, i, null);
            return true;
        }
        return false;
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
        if (a.equals("flee")) { // whoever is far enough does not wait for his turn
            String no = stuck(me);
            if (no == null && now() == me && !me.path.isEmpty()) return;
            if (no != null) {
                s.note(h, no);
                return;
            }
            fled.add(h);
            s.slip(h);
            remove(me);
            if (s.fight == this && over() != 0) next();
            s.dirty = true;
            return;
        }
        if (now() != me && now() != null && (a.equals("do") || a.equals("move") || a.equals("attack") || a.equals("cast") || a.equals("skill"))) s.note(h, "Сейчас ходит " + now().name + ".");
        if (now() != me || !me.path.isEmpty() || wait > 0 || me.mad || me.charm || me.beast) return;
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
                s.noise("whoosh", me.x, me.z);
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
                    if (bonus < 1 || !h.items.contains(it) || bomb(it)) return;
                    bonus--;
                    wait = 14;
                    s.item(h, it);
                } else toss(h, it, to);
                return;
            }
            case "toss":
                toss(h, Story.str(m, "what"), to);
                return;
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
                cast(me, Story.str(m, "id"), to);
                return;
            case "bite": {
                if (act < 1 || to == null || to.down || to.side != Actor.ENEMY && !to.beast || !by(me, to, 2)) {
                    s.note(h, "Подойди к врагу вплотную, основное действие должно быть цело.");
                    return;
                }
                act--;
                bite(me, to);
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
                cast(me, h.born(m.get("i")
                    .getAsInt() & 1), to);
                return;
            default:
        }
    }

    /** Any move of the book, by anybody who knows it: a hero, a foe, somebody of the story. False when nothing has come of it. */
    private boolean cast(Actor me, String id, Actor to) {
        Sheet h = me.sheet;
        JsonObject v = id.isEmpty() ? null : Story.obj("moves", id);
        if (v == null || !h.moves()
            .contains(id)) return false;
        int left = h.left(id), range = v.get("r")
            .getAsInt();
        if (left > 0) return no(me, "Будет готово через ходов: " + left + ".");
        String c = Story.str(v, "c");
        if (c.equals("a") && act < 1 || c.equals("b") && bonus < 1) return no(me, c.equals("a") ? "Основное действие потрачено." : "Бонусное действие потрачено.");
        if (h.dry(id)) return no(me, "Голод 5: Кровь не слушается. Сначала поешь.");
        boolean wide = v.has("wide"), aimed = range > 0 && !wide;
        if (v.has("ally")) {
            String no = s.aid(h, id, to);
            if (no != null) return no(me, no);
        } else if (aimed) {
            if (to == null || to.down || !foe(me, to) || me.dist(to) > range + 0.1 || !(range < 2.6 ? s.scene.open(me.x, me.z, to.x, to.z) : id.equals("swarm") ? finds(me, to, range) : shade(s, me, to) < 3)) return no(me, range <= 2 ? "Подойди к врагу вплотную." : to != null && !to.down && foe(me, to) && me.dist(to) <= range ? id.equals("swarm") ? "Туда нет дороги даже для крыс." : "Цель за преградой." : "Нужен враг на виду не дальше " + range + " шагов.");
            me.face(to.x, to.z);
        }
        List<Actor> foes = wide ? foes(me, range) : Collections.emptyList();
        if (wide && foes.isEmpty() && !id.equals("anoint")) return no(me, "Рядом нет врагов.");
        if (c.equals("a")) act--;
        else if (c.equals("b")) bonus--;
        wait = me.hero == null && v.has("art") ? 40 : 20;
        s.log(me.name + ": " + Story.str(v, "n") + (me.hero == null && v.has("art") ? " (" + Story.str(v, "art") + ")." : "."));
        s.pay(h, id);
        if (me.down) return true; // a ghoul has nothing but his own flesh to pay with
        if (v.has("ally")) s.anim(me, "cast");
        else if (v.has("art") || range == 0 && !id.equals("sweep")) s.anim(me, id.equals("quake") ? "slam" : "cast");
        s.show(me, id, v, aimed || v.has("ally") ? to : null);
        s.dirty = true;
        if (v.has("ally")) return true;
        s.blow = v.has("art") ? "magic" : "";
        effect(me, h, id, to, foes);
        s.blow = "";
        return true;
    }

    private boolean no(Actor me, String why) {
        s.note(me.hero, why);
        return false;
    }

    private void again(int times, Actor me, Actor to, int dice, boolean pierce, String how) {
        for (int i = 0; i < times && attack(me, to, dice, 0, pierce, how) >= 0; i++);
    }

    private void weaken(Actor q, int turns) {
        q.sheet.buff("weak", turns + 1);
        s.sync(q.sheet);
    }

    private void effect(Actor me, Sheet h, String id, Actor to, List<Actor> foes) {
        switch (id) {
            // ---------------- what the hands and the things can do
            case "sweep":
                s.anim(me, "slam");
                sweep(me, -1);
                break;
            case "stun":
                if (attack(me, to, 0, 0, false, "slam") >= 2) daze(to, 1);
                break;
            case "flurry":
                again(2, me, to, -1, false, "attack");
                break;
            case "rend":
                again(2, me, to, -1, true, "claw");
                break;
            case "throw":
                attack(me, to, 0, 0, false, "throw");
                break;
            case "lunge":
                hop(me, to);
                attack(me, to, 0, 0, false, "leap");
                break;
            case "cleave":
                attack(me, to, 0, 2, true, "slam");
                break;
            case "double":
                again(2, me, to, -1, false, "shoot");
                break;
            case "burst":
                if (attack(me, to, -1, 0, false, "shoot") >= 0) spray(me, to, 2.6, -1);
                break;
            case "blast":
                spray(me, to, 2.2, 0);
                push(me, to, 1.6);
                break;
            case "stake": {
                int n = attack(me, to, 1, to.human ? 1 : 0, true, "shoot");
                if (n >= 3 && !to.human) daze(to, 1);
                break;
            }
            case "fright":
                to.scared = 2;
                break;
            case "shove":
                s.anim(me, "slam");
                to.scared = Math.max(to.scared, 1);
                push(me, to, 2.4);
                break;
            case "hex":
                to.scared = 2;
                if (will(me, to, "Сглаз", 3, 2) && daze(to, 0)) to.mad = true;
                break;
            case "akimbo":
                again(3, me, to, -1, false, "shoot");
                break;
            case "twin":
                again(3, me, to, -1, false, "attack");
                break;
            case "close":
                if (attack(me, to, 0, 0, true, "attack") >= 0) attack(me, to, 0, 0, true, "shoot");
                break;
            case "tumble":
                move += 6;
                break;
            case "combo":
                again(2, me, to, -1, true, "attack");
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
                again(3, me, to, -2, false, "shoot");
                break;
            case "point":
                attack(me, to, 0, 3, false, "shoot");
                push(me, to, 1.8);
                break;
            case "volley":
                again(2, me, to, -1, false, "shoot");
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
            case "second":
                act++;
                break;
            case "rage":
                act++;
                s.self(h, id);
                break;
            // ---------------- Disciplines
            case "celerity":
                act++;
                move += 3;
                if (me.hero != null) s.seen(me, "колдовство", 10);
                break;
            case "crush":
                attack(me, to, 1, 2, true, "slam");
                push(me, to, 1.8);
                break;
            case "auspex":
                h.buff("auspex", 10);
                h.buff("aim", 1);
                s.sync(h);
                break;
            case "dominate": // the living obey; one of the dead may stand it
                if (to.human ? mind(to) : !stands(to, "Воля", 2)) if (daze(to, 1)) s.log(me.name + ": «Стой». " + to.name + " не в силах пошевелиться.");
                break;
            case "madness":
                if (will(me, to, "Помешательство", 3, 2) && daze(to, 0)) {
                    to.mad = true;
                    s.log(to.name + " смеётся и видит врагов повсюду.");
                } else s.damage(to, 1, me);
                break;
            case "terror": {
                Session.Roll r = s.roll(h, me.name, "Устрашение: Харизма", me.cha + h.dice(4), 1);
                if (r.beast && s.beast(h)) break;
                if (r.won) for (Actor q : foes(me, 7)) if (shade(s, me, q) < 3 && Session.through(q, "mind") > 0 && !q.sheet.has("quell")) {
                    boolean again = q.scared > 0; // the same fear does not hold twice
                    q.scared = 2;
                    if (r.ok >= 3 && !again && q.hero == null) daze(q, 1);
                }
                s.log(r.won ? "Все отшатываются: на них смотрит сама Кровь." : "В ответ лишь ухмыляются.");
                break;
            }
            case "blink":
                hop(me, to);
                s.noise("whoosh", me.x, me.z);
                break;
            case "soar":
                hop(me, to);
                attack(me, to, 0, 1, false, "slam");
                for (Actor q : new ArrayList<>(s.actors)) if (q != to && against(me, q) && by(q, me, 2.6)) attack(me, q, -1, 0, false, "slam");
                break;
            case "mesmer":
                if (will(me, to, "Гипноз", me.wit > me.cha ? 3 : 2, to.human ? 2 : 3) && daze(to, 2)) s.log(to.name + " смотрит в пустоту и ждёт приказа.");
                break;
            case "entrance":
                if (will(me, to, "Очарование", 2, 2) && daze(to, 0)) {
                    to.charm = true;
                    s.log(to.name + " заслоняет собой того, кого любит.");
                }
                break;
            case "swarm":
                for (Actor q : new ArrayList<>(s.actors)) if (against(me, q) && by(q, to, 2.5)) {
                    s.damage(q, 2, me);
                    q.scared = 2;
                }
                break;
            case "dominion":
                for (Actor q : foes) {
                    s.damage(q, 2, me);
                    q.scared = 2;
                }
                break;
            case "theft": {
                Session.Roll r = s.roll(h, me.name, "Похищение витэ: Смекалка", me.wit + h.dice(4), 1);
                if (r.beast && s.beast(h) || !r.won) break;
                s.wound(to, Math.min(5, r.ok + 1), true, me);
                s.damage(me, -3, null);
                if (to.human) s.hunger(h, -1);
                break;
            }
            case "unseen":
                move += 4;
                s.self(h, id);
                break;
            case "corrode":
                s.wound(to, 2, true, me);
                to.armor = Math.max(0, to.armor - 1);
                break;
            case "quench":
                if (!stands(to, "Сила", 2)) {
                    s.hunger(to.sheet, 1);
                    weaken(to, 1);
                }
                break;
            case "arms":
                if (!stands(to, "Сила", 2)) {
                    s.wound(to, 4, false, me);
                    weaken(to, 2);
                }
                break;
            case "servant":
                to.scared = 2;
                break;
            case "quake":
                for (Actor q : foes) if (!stands(q, "Ловкость", 2)) {
                    s.wound(q, 6, false, me);
                    push(me, q, 2);
                }
                break;
            case "storm":
                for (int i = 0; i < 3; i++) {
                    Actor q = foes.get(i % foes.size());
                    if (q.down) continue;
                    hop(me, q);
                    if (attack(me, q, -1, 0, false, "leap") < 0) break;
                }
                break;
            case "mass": {
                int n = 1 + s.heroes.size() / 2;
                for (Actor q : foes) if (n-- > 0 && !stands(q, "Воля", 2) && mind(q)) daze(q, 1);
                break;
            }
            case "cauldron": {
                boolean held = stands(to, "Сила", 2);
                s.wound(to, held ? 2 : 5, true, me);
                if (!held) s.hunger(to.sheet, 1);
                break;
            }
            case "withering":
                s.wound(to, 3, true, me);
                to.sheet.buff("wither", 4);
                break;
            case "carve":
                if (!stands(to, "Сила", 2)) {
                    s.wound(to, 3, true, me);
                    weaken(to, 2);
                }
                break;
            // ---------------- rites, tools and natures
            case "rush":
                hop(me, to);
                attack(me, to, 2, 0, false, "leap");
                break;
            case "faith":
                for (Actor q : foes) if (!q.human && !stands(q, "Воля", 2)) {
                    s.wound(q, 3, true, me);
                    q.scared = 2;
                }
                break;
            case "anoint":
                for (Actor q : friends(me, 9)) if (q.hp < q.max) s.damage(q, -Math.max(2, q.max / 4), null);
                break;
            case "phosphor":
                s.fx("k", "fire", "x", to.x, "z", to.z);
                for (Actor q : new ArrayList<>(s.actors)) if (against(me, q) && (q == to || by(q, to, 2.6))) s.wound(q, Math.round(4 * Session.through(q, "fire")), true, me);
                break;
            case "stasis":
                if (!stands(to, "Ловкость", 3)) daze(to, 1);
                break;
            case "primium":
                for (Actor q : foes) {
                    q.sheet.buffs.clear();
                    s.sync(q.sheet);
                }
                break;
            case "oil":
                for (Actor q : foes) if (!stands(q, "Ловкость", 2)) {
                    s.fx("k", "fire", "x", q.x, "z", q.z);
                    s.wound(q, 3, true, me);
                }
                break;
            case "gas":
                for (Actor q : foes(me, 14)) if ((q == to || q.dist(to) < 3) && !stands(q, "Сила", 2)) {
                    s.wound(q, 2, false, me);
                    weaken(q, 2);
                }
                break;
            case "mire":
                if (!stands(to, "Сила", 2)) {
                    s.wound(to, 3, false, me);
                    weaken(to, 2);
                }
                break;
            case "seat":
                if (!stands(to, "Воля", 3) && daze(to, 1)) {
                    s.hunger(to.sheet, 1);
                    s.log(to.name + " уже сидит у огня и не помнит, как сел.");
                }
                break;
            case "unmake":
                s.wound(to, 4, true, me);
                for (String m : to.sheet.moves()) to.sheet.rest(m, 2);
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
                for (Actor q : foes) if (!stands(q, "Смекалка", 1)) s.wound(q, 2, true, me);
                break;
            }
            case "umbra": {
                List<Actor> l = foes(me, 20);
                Actor q = s.call(me, "shade"), o = l.isEmpty() ? me : l.get(0);
                q.name = "Тень: " + o.name;
                q.model = o.model;
                add(q);
                break;
            }
            case "birth":
                add(s.call(me, "fleshling"));
                break;
            case "dead":
                add(s.call(me, "shade"));
                break;
            case "edict":
                for (int i = 0; i <= s.heroes.size() / 4; i++) add(s.call(me, "court"));
                break;
            case "rats":
                add(s.call(me, "ratghoul"));
                break;
            case "howl":
                for (Actor q : foes) if (!stands(q, "Воля", 2)) {
                    q.sheet.buff("fear", 3);
                    s.log(q.name + " хочет бежать. Просто бежать.");
                }
                break;
            case "lullaby":
                if (!stands(to, "Воля", 2) && daze(to, 0)) {
                    to.mad = true;
                    s.log(to.name + " слышит колыбельную и не узнаёт своих.");
                }
                break;
            default:
                s.self(h, id);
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

    /** What this one sees of the fight. */
    JsonObject state(Hero me) {
        JsonArray l = new JsonArray();
        for (Slot q : order) if (!q.a.down) l.add(new JsonPrimitive(q.a.id));
        Actor a = now();
        JsonArray aims = new JsonArray(); // what the one whose turn it is could hit from here
        if (a != null && a.hero != null && !a.beast && !a.down) for (Actor q : s.actors) if (!q.down && q != a && (q.side == Actor.ENEMY || q.beast) && a.dist(q) < 22) {
            int c = shade(s, a, q);
            boolean gun = a.gun && !a.claws && a.hero.ranged() != null && a.dist(q) > 1.9;
            aims.add(Session.o("id", q.id, "c", c, "p", !gun ? -1 : a.dist(q) > 14 ? -2 : c == 3 ? 0 : chance(a, q, c)));
        }
        String no = me.actor == null || !has(me.actor) ? "" : stuck(me.actor);
        return Session.o("flee", no == null ? "" : no, "aims", aims, "order", l, "cur", a == null ? -1 : a.id, "move", Math.round(move * 10) / 10.0, "act", act, "bonus", bonus, "left", timer / 20, "round", round);
    }
}
