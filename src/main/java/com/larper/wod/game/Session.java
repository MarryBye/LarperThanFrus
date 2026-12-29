package com.larper.wod.game;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.UUID;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonPrimitive;

/** One campaign. Knows nothing about Minecraft: messages go out through {@link Out}, commands come in through act(). */
public final class Session {

    public interface Out {

        void send(UUID to, String kind, JsonObject o);
    }

    public static final String CREATE = "create", TABLE = "table", SCENE = "scene", END = "end";
    public static final String[] PATRONS = { "anarch", "inquisition", "elders" };

    final Out out;
    final Random rnd;
    public final Map<UUID, Hero> heroes = new LinkedHashMap<>();
    public final Set<String> flags = new LinkedHashSet<>(), clues = new LinkedHashSet<>();
    public final String patron;
    final int[] npcRoll = new int[3];
    public String phase = CREATE, ending = "";
    public int turn = 1, masq, ticks, over = -1;
    public Scene scene;
    public final List<Actor> actors = new ArrayList<>();
    public Fight fight;
    boolean dirty = true;
    /** The way through the Womb: contraction 1 or 2 (0 = not there), ticks left in it, turn on which the party fell in, cords cut. */
    public int wombTurn;
    private int wombLeft, cuts;
    private boolean falling;
    private static final int WOMB = 20 * 400;
    private final int seed;
    private String twist = "";
    private final java.util.Map<String, String> loot = new java.util.HashMap<>();
    private final Set<String> dealt = new HashSet<>();
    /** The trail of the party: how many were killed and let go face to face; it decides who waits for them later. Whoever was never met knows nothing. */
    public int kills, spared;
    private final List<String> deadNames = new ArrayList<>(), sparedNames = new ArrayList<>();
    /** The Masquerade falls at this mark. */
    public static final int MASQ = 10, TURNS = 12, ROOF = 11, LEAKS = 2;
    private static final List<String> OPEN = Arrays.asList("club", "metro", "forest");
    /** What was reached tonight, for the map of the progress; witnesses that got away from this place. */
    private final Set<String> marked = new HashSet<>();
    private static final Set<String> MARKS = new LinkedHashSet<>();
    static {
        for (JsonElement e : Story.list("tree")) {
            MARKS.add(Story.str(e.getAsJsonObject(), "id"));
            for (JsonElement q : e.getAsJsonObject()
                .getAsJsonArray("sub")) MARKS.add(q.getAsJsonArray()
                    .get(0)
                    .getAsString());
        }
    }
    private final JsonArray route = new JsonArray();
    /** For the bots: nobody looks at the figures, so they are not sent. */
    public static boolean blind;
    private int leaks;
    /** Guards who talk before they strike: the tick at which a group loses patience (0 = it does not wait) and how often it has warned; groups that were talked round. */
    private final Map<String, int[]> watch = new java.util.HashMap<>();
    private final Set<String> passed = new HashSet<>();
    /** The last hour: what was chosen on the roof, how it is to be done, those who stand in the way and the one who has to live. */
    private String wish = "";
    private JsonObject mission;
    private final List<Actor> bosses = new ArrayList<>();
    Actor ward;
    private int nextId = 1, phaseTicks, leaveAt = -1, sceneTicks;
    private final Set<String> opened = new HashSet<>(), revealed = new HashSet<>();
    final Set<String> used = new HashSet<>();
    private final List<String> events = new ArrayList<>(), visited = new ArrayList<>();
    private String lastActors = "", secretKind;

    /** What the table is deciding: kind is loc, event, ready or plan. */
    private String voteKind, voteTitle;
    private JsonArray voteOptions;
    private int voteEnd;
    private String eventId;

    /** How things stood before a choice, to tell afterwards what it has brought. */
    private final class Before {

        final int masq = Session.this.masq, clues = Session.this.clues.size();
        final Map<Hero, int[]> h = new LinkedHashMap<>();

        Before() {
            for (Hero q : heroes.values()) h.put(q, new int[] { q.hunger, q.items.size(), q.bag.size() });
        }
    }

    private void result(String choice, String proof, Before was) {
        List<String> found = new ArrayList<>(clues);
        for (Hero h : new ArrayList<>(heroes.values())) {
            int[] b = was.h.get(h);
            if (b == null) continue;
            JsonArray l = new JsonArray();
            if (!proof.isEmpty()) l.add(new JsonPrimitive("cha|" + proof));
            if (masq != was.masq) l.add(new JsonPrimitive("sneak|Маскарад " + (masq > was.masq ? "+" : "") + (masq - was.masq)));
            if (h.hunger != b[0]) l.add(new JsonPrimitive("feed|Голод " + (h.hunger > b[0] ? "+" : "") + (h.hunger - b[0])));
            for (int i = b[1]; i < h.items.size(); i++) l.add(new JsonPrimitive(h.items.get(i) + "|Получено: " + Story.item(h.items.get(i))));
            for (int i = b[2]; i < h.bag.size(); i++) l.add(new JsonPrimitive(h.bag.get(i).base + "|Получено: " + h.bag.get(i).name));
            for (int i = was.clues; i < found.size(); i++) l.add(new JsonPrimitive("search|Улика: " + fill(Story.str(Story.ROOT.getAsJsonObject("clues"), found.get(i)), h)));
            if (falling) l.add(new JsonPrimitive("open|Дверь открывается."));
            if (l.size() == 0) l.add(new JsonPrimitive("end|Ничего не изменилось."));
            out.send(h.id, "result", o("t", fill(choice, null), "l", l));
        }
    }

    private static final class Later {

        int at;
        Runnable what;
    }

    private final List<Later> later = new ArrayList<>();
    /** Codes that the terminal of the clinic knows about, and the one that opens it. */
    private final String[] codes = new String[3];
    private final int right;

    public Session(Out out, long seed) {
        this.out = out;
        rnd = new Random(seed);
        right = rnd.nextInt(3);
        for (int i = 0; i < 3; i++) codes[i] = String.valueOf(100 + 300 * i + rnd.nextInt(290));
        this.seed = rnd.nextInt();
        patron = PATRONS[rnd.nextInt(3)];
        for (int i = 0; i < 3; i++) npcRoll[i] = 1 + rnd.nextInt(3);
        secretKind = new String[] { "evidence", "save", "steal" }[rnd.nextInt(3)];
        for (JsonElement e : Story.list("events")) events.add(Story.str(e.getAsJsonObject(), "id"));
        Collections.shuffle(events, rnd);
        if (rnd.nextInt(5) < 2) { // the red door is met more often than the other cards
            events.remove("door");
            events.add(rnd.nextInt(2), "door");
        }
        int hatch = rnd.nextInt(10);
        if (hatch < 5) flags.add(hatch < 3 ? "hatch_clinic" : "hatch_metro");
    }

    public Hero join(UUID id, String user) {
        Hero h = new Hero(id, user, heroes.size());
        heroes.put(id, h);
        dirty = true;
        return h;
    }

    /** The player is gone for good; the rest goes on without them. */
    public void leave(UUID id) {
        Hero h = heroes.remove(id);
        if (h == null) return;
        if (h.actor != null) {
            if (fight != null) fight.remove(h.actor);
            // whatever the campaign cannot go on without stays with the party
            for (String it : new String[] { "archive", "panpass", "ticket", "ember", "barnote" }) if (h.items.contains(it) && !heroes.isEmpty()) heroes.values()
                .iterator()
                .next().items.add(it);
            if (h.items.contains("flash") && !heroes.isEmpty()) {
                Hero next = heroes.values()
                    .iterator()
                    .next();
                next.items.add("flash");
                openFlash(next);
            }
            actors.remove(h.actor);
        }
        log(h.name + " покидает стол.");
        dirty = true;
    }

    // ---------------------------------------------------------------- helpers

    void later(int t, Runnable r) {
        Later l = new Later();
        l.at = ticks + t;
        l.what = r;
        later.add(l);
    }

    static JsonObject o(Object... kv) {
        JsonObject j = new JsonObject();
        for (int i = 0; i < kv.length; i += 2) {
            Object v = kv[i + 1];
            if (v instanceof JsonElement) j.add((String) kv[i], (JsonElement) v);
            else if (v instanceof Number) j.addProperty((String) kv[i], (Number) v);
            else if (v instanceof Boolean) j.addProperty((String) kv[i], (Boolean) v);
            else j.addProperty((String) kv[i], String.valueOf(v));
        }
        return j;
    }

    void all(String kind, JsonObject o) {
        for (UUID u : new ArrayList<>(heroes.keySet())) out.send(u, kind, o);
    }

    void log(String s) {
        all("log", o("t", s));
    }

    void note(Hero h, String s) {
        if (h != null) out.send(h.id, "note", o("t", s));
    }

    void fx(Object... kv) {
        all("fx", o(kv));
    }

    void anim(Actor a, String name) {
        fx("k", "anim", "id", a.id, "a", name);
    }

    String fill(String s, Hero h) {
        if (s.indexOf('{') < 0) return s;
        Hero first = h != null ? h : heroes.isEmpty() ? null
            : heroes.values()
                .iterator()
                .next();
        StringBuilder party = new StringBuilder();
        for (Hero q : heroes.values()) party.append(party.length() == 0 ? "" : ", ")
            .append(q.name);
        s = s.replace("{player_name}", first == null ? "" : first.name)
            .replace("{party}", party)
            .replace("{spared}", sparedNames.isEmpty() ? "незнакомец" : sparedNames.get(0)
                .split("\\|")[1]);
        for (int i = 0; i < 3; i++) s = s.replace("{code" + i + "}", codes[i]);
        s = s.replace("{code}", codes[right]);
        JsonObject p = Story.obj("patrons", patron);
        for (Map.Entry<String, JsonElement> e : p.entrySet()) s = s.replace("{" + e.getKey() + "}", e.getValue()
            .getAsString());
        return s;
    }

    /** The storyteller speaks: every client voices it and looks at him. */
    void gm(String text) {
        all("say", o("gm", true, "who", "Рассказчик", "t", fill(text, null)));
    }

    void gmLine(String id) {
        gm(Story.str(Story.ROOT.getAsJsonObject("gm"), id));
    }

    boolean is(String cond, Hero h) {
        if (cond.isEmpty()) return true;
        for (String t : cond.split(" ")) {
            boolean no = t.startsWith("!");
            if (no) t = t.substring(1);
            int c = t.indexOf(':');
            String k = c < 0 ? t : t.substring(0, c), v = c < 0 ? "" : t.substring(c + 1);
            boolean r;
            switch (k) {
                case "clan":
                    r = h != null && h.clan >= 0 && Hero.CLANS[h.clan].equals(v);
                    break;
                case "patron":
                    r = patron.equals(v);
                    break;
                case "arts":
                    r = h != null && h.learns();
                    break;
                case "art":
                    r = h != null && h.learns(v);
                    break;
                case "item":
                    r = h != null && h.items.contains(v);
                    break;
                case "any":
                    r = false;
                    for (Hero q : heroes.values()) r |= q.items.contains(v);
                    break;
                case "disc":
                    r = h != null && h.disc();
                    break;
                case "auspex":
                    r = h != null && h.auspex;
                    break;
                case "secret":
                    r = h != null && h.secret.equals(v);
                    break;
                case "clues":
                    r = clues.size() >= Integer.parseInt(v);
                    break;
                case "clue":
                    r = clues.contains(v);
                    break;
                case "masq":
                    r = masq >= Integer.parseInt(v);
                    break;
                case "turn":
                    r = turn >= Integer.parseInt(v);
                    break;
                case "n":
                    r = used.contains(t);
                    break;
                case "path":
                    r = path().equals(v);
                    break;
                case "kills":
                    r = kills >= Integer.parseInt(v);
                    break;
                case "hungry":
                    r = h != null && h.hunger >= 3;
                    break;
                case "code":
                    r = v.equals("" + right);
                    break;
                default:
                    r = flags.contains(t);
            }
            if (r == no) return false;
        }
        return true;
    }

    /** Runs a list of consequences: "flag:x item:blood hunger-1 masq+1 clue:x fight:x turn:3 reveal:x open:x give:x". */
    void run(String fx, Hero h) {
        if (fx.isEmpty()) return;
        for (String t : fx.split(" ")) {
            int c = t.indexOf(':');
            String k = c < 0 ? t : t.substring(0, c), v = c < 0 ? "" : t.substring(c + 1);
            if (c < 0 && t.matches("[a-z]+[+-]\\d+")) {
                int at = Math.max(t.indexOf('+'), t.indexOf('-')), n = Integer.parseInt(t.substring(t.charAt(at) == '+' ? at + 1 : at));
                k = t.substring(0, at);
                if (k.equals("masq")) masq(n);
                else for (Hero q : h != null ? Collections.singletonList(h) : new ArrayList<>(heroes.values())) {
                    if (k.equals("hunger")) hunger(q, n);
                    else if (k.equals("hp")) hurt(q, -n);
                    else throw new IllegalArgumentException(t);
                }
                continue;
            }
            switch (k) {
                case "flag":
                    flags.add(v);
                    break;
                case "unflag":
                    flags.remove(v);
                    break;
                case "clue":
                    if (clues.add(v)) {
                        log("Новая улика: " + fill(Story.str(Story.ROOT.getAsJsonObject("clues"), v), null));
                        fx("k", "sound", "s", "clue");
                    }
                    break;
                case "item":
                    for (Hero q : h != null ? Collections.singletonList(h) : heroes.values()) {
                        give(q, v);
                        if (v.equals("flash")) openFlash(q);
                    }
                    break;
                case "take":
                    if (h != null) h.items.remove(v);
                    break;
                case "disc":
                    if (h != null) pay(h, 0);
                    break;
                case "turn":
                    turn(Integer.parseInt(v));
                    break;
                case "open":
                    open(v);
                    break;
                case "reveal":
                    revealed.add(v);
                    things();
                    break;
                case "sate": // fed, or talked back into himself
                    for (Actor a : actors) if (v.equals(a.key)) a.starve = 0;
                    break;
                case "beast": // hunger was stronger than words
                    later(6, () -> { for (Actor a : new ArrayList<>(actors)) if (v.equals(a.key)) unleash(a); });
                    break;
                case "fight": {
                    Actor by = h == null ? null : h.actor;
                    for (Actor a : actors) if (a.group.equals(v) || v.equals(a.key)) hostile(a);
                    later(5, () -> { if (by != null) startFight(by, null, v); });
                    break;
                }
                case "gone":
                    actors.removeIf(a -> v.equals(a.key));
                    break;
                case "follow": // the ghoul walks away in peace
                    for (Actor a : actors) if (v.equals(a.key)) {
                        a.path.addAll(scene.path(a.x, a.z, scene.spawnX, scene.spawnZ));
                        a.still = true;
                    }
                    break;
                case "womb":
                    if (falling || wombTurn > 0 || mission != null) break;
                    falling = true;
                    for (Hero q : heroes.values()) if (q != h) note(q, h == null ? "Дверь открывается внутрь." : "Пол под ногами становится мягким. " + h.name + " разбудил то, что под ним.");
                    later(70, this::enterWomb);
                    break;
                case "cut":
                    if (h != null && flags.add("cut_" + h.thing)) {
                        cuts++;
                        fx("k", "pulse");
                        int left = Math.min(3, 1 + heroes.size()) - cuts;
                        if (left <= 0) flags.add("key_womb");
                        log(left > 0 ? "Пуповина порвана. Осталось: " + left + "." : "Последняя пуповина порвана. Зев на севере открыт!");
                        if (rnd.nextInt(5) < 2) raid(1, "fleshling", "Из стены выпадает что-то живое.", 6);
                        things();
                    }
                    break;
                case "lay": // a shade goes to rest
                    if (h != null && h.partner != null) {
                        actors.remove(h.partner);
                        h.partner = null;
                        spared++;
                        boolean left = false;
                        for (Actor q : actors) left |= "shade".equals(q.key) && !q.down;
                        if (!left) flags.add("key_morgue");
                    }
                    break;
                case "rest":
                    actors.removeIf(q -> "shade".equals(q.key));
                    break;
                case "calm":
                    twist = "";
                    break;
                case "raid":
                    raid(Integer.parseInt(v), "", "На шум уже идут.", 9);
                    break;
                case "grow":
                    grow(h, v);
                    break;
                case "leave":
                    if (h != null) {
                        h.leaving = true;
                        flags.add("cold");
                        log(h.name + " готов уходить.");
                    }
                    break;
                case "hush": // the witness believes it was nothing
                    if (h != null && h.partner != null) {
                        h.partner.panic = false;
                        h.partner.path.clear();
                        flags.add("hushed");
                        note(h, "Свидетель успокоился. Маскарад цел.");
                    }
                    break;
                case "away": // somebody walks home and forgets
                    if (h != null && h.partner != null) away(h, h.partner);
                    break;
                case "panic":
                    if (h != null && h.partner != null) h.partner.panic = true;
                    break;
                case "pass":
                    if (h != null && h.partner != null && watch.containsKey(h.partner.group)) {
                        passed.add(h.partner.group);
                        watch.get(h.partner.group)[0] = 0;
                        note(h, "Вас пропускают.");
                    }
                    break;
                case "backoff":
                    if (h != null && h.partner != null && watch.containsKey(h.partner.group)) watch.get(h.partner.group)[0] = ticks + 20 * 12;
                    break;
                case "brawl": {
                    Actor to = h == null ? null : h.partner;
                    if (to != null) later(3, () -> { if (h.actor != null && !h.actor.down && !to.down && scene != null) ambush(h, to); });
                    break;
                }
                case "treason": {
                    Actor to = keyed("prince");
                    if (to == null || mission == null) break;
                    wish = "monster";
                    mission = o("place", "court", "to", "prince", "kill", 1, "goal", "Убейте Принца.");
                    bosses.clear();
                    bosses.add(to);
                    to.kind = "prince";
                    to.look = "sword";
                    to.group = "boss";
                    for (Actor a : actors) if (a == to || a.group.equals("friends")) {
                        a.side = Actor.ENEMY;
                        a.group = "boss";
                    }
                    later(5, () -> { if (h != null && h.actor != null) startFight(h.actor, to, "boss"); });
                    break;
                }
                case "secret":
                    if (h != null && h.secret.equals(v)) secret(h);
                    break;
                case "end":
                    finish(v);
                    break;
                default:
                    throw new IllegalArgumentException(t);
            }
        }
        dirty = true;
    }

    void secret(Hero h) {
        if (h.secretDone) return;
        h.secretDone = true;
        note(h, "Тайная цель выполнена.");
    }

    void masq(int n) {
        masq = Math.max(0, masq + n);
        if (n > 0) log("Маскарад под угрозой (" + masq + "/" + MASQ + ").");
        dirty = true;
    }

    void hunger(Hero h, int n) {
        h.hunger = Math.max(1, Math.min(5, h.hunger + n));
        dirty = true;
    }

    void hurt(Hero h, int n) {
        if (h.actor == null) {
            h.hp = Math.max(1, Math.min(h.max(), h.hp - n));
            return;
        }
        damage(h.actor, n, null);
    }

    void damage(Actor a, int n, Actor by) {
        if (a.down) return;
        a.hp = Math.min(a.max, a.hp - n);
        fx("k", n > 0 ? "hit" : "heal", "id", a.id, "n", Math.abs(n));
        if (a.hero != null) a.hero.hp = Math.max(0, a.hp);
        if (a.hp <= 0) {
            a.hp = 0;
            a.down = true;
            a.path.clear();
            anim(a, "die");
            if (a.hero != null) {
                log(a.name + " впадает в торпор! Поднять может только чужая кровь.");
                if (a.beast) calm(a);
                close(a.hero);
                a.hero.pendingId = null;
            } else {
                log(a.name + (by == null ? " падает." : " повержен."));
                flags.add("dead_" + a.key);
                if (Story.obj("boss", a.kind) != null) flags.add("dead_" + a.kind);
                if (by != null && by.hero != null && innocent(a)) {
                    kills += 2;
                    flags.add("innocent");
                    if (!by.beast) {
                        by.hero.stain++;
                        hunger(by.hero, 1);
                        note(by.hero, "Кровь невинного не смывается. Люди чувствуют её на тебе: -1 кубик к разговорам. Голод +1.");
                    }
                }
                if (by != null && by.hero != null && !a.model.equals("deer") && yields(a) && !"shade".equals(a.key)) {
                    kills += a.side == Actor.NEUTRAL ? 2 : 1;
                    deadNames.add(a.model + "|" + a.name);
                }
                if (a.human && a.side == Actor.NEUTRAL && !a.model.equals("deer")) masq(1);
                if ("marcus".equals(a.key)) for (Hero h : heroes.values()) if (h.secret.equals("save")) note(h, "Маркус мёртв. Тайная цель провалена.");
            }
        } else if (n > 0 && a.hero != null && !a.hero.bled && !a.beast && a.hp * 3 <= a.max && a.hero.hunger < 5) {
            a.hero.bled = true;
            hunger(a.hero, 1);
            note(a.hero, "Кровь уходит вместе с ранами. Голод +1.");
        }
        dirty = true;
    }

    // ---------------------------------------------------------------- the Beast

    /** With nothing left but Hunger the will has to hold, harder every time. True when it has given way. */
    boolean craving(Hero h) {
        if (h.hunger < 5) h.stood = 0;
        if (h.hunger < 5 || h.has("quell") || h.has("weak") || h.actor == null || h.actor.beast) return false;
        Roll r = roll(h, h.name, "Голод: Воля", Math.max(h.stat(2), h.stat(3)) + h.prof[4] + h.bonus("calm"), h.stood > 2 ? 3 : 2);
        h.stood++;
        if (r.won) {
            note(h, "Зверь скребётся изнутри. Пока вы сильнее.");
            return false;
        }
        if (h.items.remove("amulet")) {
            note(h, "Амулет рассыпается в прах, удержав Зверя.");
            return false;
        }
        return true;
    }

    /** The Beast takes the body: stronger, deaf to everything, an enemy to all until it has drunk. */
    void unleash(Actor a) {
        if (scene == null || a.beast || a.down) return;
        a.beast = true;
        a.prey = null;
        a.balked = 0;
        a.fury = a.skip = a.scared = 0;
        a.mad = a.charm = a.hidden = a.sneak = a.panic = a.flee = a.still = false;
        a.path.clear();
        if (a.hero != null) {
            a.hero.stood = a.hero.crave = 0;
            a.hero.pendingId = null;
            a.hero.leaving = false;
            close(a.hero);
            shut(a.hero);
            sync(a.hero);
        } else if (a.side == Actor.NEUTRAL) {
            a.tame = true;
            a.side = Actor.ENEMY;
            if (a.group.isEmpty()) a.group = "beast_" + a.id;
            for (Hero h : heroes.values()) if (h.partner == a) close(h);
        }
        damage(a, -Math.max(4, a.max / 4), null);
        log(a.name + ": Зверь вырвался наружу!");
        fx("k", "frenzy", "id", a.id);
        anim(a, "beast");
        for (Actor q : actors) if (q != a && !q.down && !q.beast && q.dist(a) < 14 && scene.sees(a.x, a.z, q.x, q.z)) {
            if (q.hero == null) q.scared = Math.max(q.scared, 1);
            else if (!q.hero.has("quell")) q.hero.buff("fear", 2);
        }
        seen(a, "Зверя", 14);
        dirty = true;
        if (fight != null) {
            fight.add(a);
            return;
        }
        Actor t = null;
        for (Hero h : heroes.values()) if (h.actor != null && h.actor != a && !h.actor.down && (t == null || h.actor.dist(a) < t.dist(a))) t = h.actor;
        startFight(a, t != null && t.dist(a) < 16 ? t : null, a.side == Actor.ENEMY ? a.group : "");
        if (fight != null) fight.first(a);
    }

    /** It has drunk, or there is no strength left in it. */
    void calm(Actor a) {
        if (!a.beast) return;
        a.beast = false;
        a.fury = a.starve = 0;
        fx("k", "sober", "id", a.id);
        dirty = true;
        if (a.hero != null) {
            a.hero.hunger = 4;
            a.hero.stood = 0;
            a.hero.buff("weak", 4);
            sync(a.hero);
            if (!a.down) log(a.name + " приходит в себя с чужой кровью на губах.");
        } else {
            a.weak = 3;
            if (!a.down) log(a.name + ": в глазах снова кто-то есть.");
        }
        if (fight != null) fight.drop(a);
        if (a.tame && !a.down) {
            a.tame = false;
            a.side = Actor.NEUTRAL;
            a.group = "";
            a.still = true;
            flags.add("calm_" + a.key);
            if (fight != null) fight.remove(a);
        }
    }

    /** Own blood wakes the one in torpor: a fifth of the health of the giver goes, a fifth of his own comes back. */
    boolean raise(Hero h, Actor to) {
        Actor me = h.actor;
        int cost = Math.max(1, (me.max + 4) / 5);
        if (me.hp > cost) damage(me, cost, null);
        else if (!h.items.remove("blood")) {
            note(h, "Вам нечем поделиться: нужно больше " + cost + " здоровья или пакет крови.");
            return false;
        }
        to.down = false;
        to.hp = to.hero.hp = Math.max(1, (to.max + 4) / 5);
        to.skip = 0;
        if (to.hero.hunger > 4) to.hero.hunger = 4;
        me.face(to.x, to.z);
        anim(me, "use");
        anim(to, "rise");
        fx("k", "power", "id", me.id, "to", to.id, "s", "drops", "c", 0xa01020);
        log(me.name + " вскрывает себе запястье. " + to.name + " открывает глаза.");
        dirty = true;
        return true;
    }

    /** The oldest use of vitae: wounds close at once, and the Hunger grows. */
    void mend(Hero h) {
        hunger(h, 1);
        damage(h.actor, -Math.max(3, (h.actor.max * 3 + 9) / 10), null);
        anim(h.actor, "cast");
        fx("k", "power", "id", h.actor.id, "to", -1, "s", "rise", "c", 0xa01020);
        dirty = true;
    }

    /** Why the wounds cannot be closed now, or null. */
    String noMend(Hero h) {
        return h.hunger > 4 ? "Голод 5: Кровь не слушается. Сначала поешь." : h.actor.hp >= h.actor.max ? "Раны уже закрыты." : null;
    }

    // ---------------------------------------------------------------- the trail

    /** A wound as it lands: the skin, the fog and the foresight first, then half of it unless it burns. */
    void wound(Actor b, int n, boolean whole, Actor by) {
        if (b.down) return;
        Hero h = b.hero;
        if (h != null && n - b.guard > 0 && h.buffs.remove("omen") != null) {
            log(b.name + " знает этот удар заранее. Мимо.");
            fx("k", "miss", "id", b.id);
            dirty = true;
            return;
        }
        if (h != null && h.has("defy")) whole = false;
        n = Math.max(0, n - b.guard);
        damage(b, Math.max(1, whole ? n : (n + 1) / 2), by);
    }

    /** What is left of humans in it can give up; the brood of the Womb and shades cannot. */
    static boolean yields(Actor a) {
        return a != null && !Arrays.asList("fleshling", "cultist", "midwife", "deer", "firstborn", "watcher", "lupine", "gargoyle", "risen")
            .contains(a.model) && !"shade".equals(a.key);
    }

    /** "blood", "mercy", "grey" or "none": by what was done to those who stood face to face with the party. Who slips by unseen leaves no trail. */
    public String path() {
        if (kills + spared == 0) return "none";
        double q = kills / (double) (kills + spared);
        return kills >= 3 && q > 0.6 ? "blood" : spared > 0 && kills <= 2 + heroes.size() / 2 && q <= 0.4 ? "mercy" : "grey";
    }

    void spare(Actor a, Hero by) {
        spared++;
        sparedNames.add(0, a.model + "|" + a.name);
        flags.add("spared_one");
        a.side = Actor.NEUTRAL;
        a.group = "";
        a.gun = false;
        a.flee = true;
        a.rest = 0;
        if ("marcus".equals(a.key)) { // he gives up what he holds
            a.flee = false;
            for (Hero h : heroes.values()) if (h.actor != null && !h.actor.down) {
                run("flag:flash_taken flag:marcus_free item:flash follow:marcus", h);
                break;
            }
        } else a.path.addAll(scene.path(a.x, a.z, scene.spawnX, scene.spawnZ));
        if (!a.bag.isEmpty()) take(by, a.bag.remove(0)); // the weapon stays with the one who let him go
        for (String i : new String[] { "archive", "panpass" }) if (a.pocket.remove(i)) give(by, i);
        a.look = "";
        log(a.name + " бросает оружие и бежит. Вы даёте ему уйти.");
        dirty = true;
    }

    /** Leaves for good, neither killed nor spared. */
    void withdraw(Actor a) {
        a.side = Actor.NEUTRAL;
        a.group = "";
        a.gun = false;
        a.flee = true;
        a.rest = 0;
        a.path.addAll(scene.path(a.x, a.z, scene.spawnX, scene.spawnZ));
        dirty = true;
    }

    private void verdict() {
        String p = path();
        later(150, () -> gmLine("path_" + p));
    }

    // ---------------------------------------------------------------- dice

    static final class Roll {

        int ok, need;
        boolean beast, won, messy;
    }

    /** d10 pool, 6 and more is a success; as many dice as the hunger are red, and a red 1 wakes the Beast. */
    Roll roll(Hero h, String who, String label, int pool, int need) {
        if (h != null) { // what works on him now
            if (h.buffs.remove("surge") != null) pool += 2;
            if (h.has("might") && label.contains("Сила")) pool += 2;
            if (h.has("wither") && label.contains("Сила")) pool -= 2;
            if (h.has("fear")) pool -= 2;
            if (h.has("weak") && (label.contains("Сила") || label.contains("Ловкость"))) pool -= 2;
            if (h.has("awe") && label.contains("Харизма")) pool += 2;
            if (h.has("crack") && label.contains("Смекалка") || h.has("beastly") && label.contains("Харизма")) pool--;
        }
        pool = Math.max(1, Math.min(14, pool));
        int red = h == null || label.startsWith("Голод:") ? 0 : Math.min(pool, h.hunger);
        Roll r = new Roll();
        JsonArray d = new JsonArray();
        int[] v = new int[pool];
        for (int i = 0; i < pool; i++) v[i] = 1 + rnd.nextInt(10);
        if (h != null && h.has("will") && hits(v) < need) { // willpower turns up to three dice, never those of the Hunger
            h.buffs.remove("will");
            int n = 0;
            for (int i = red; i < pool && n < 3; i++) if (v[i] < 6) {
                v[i] = 1 + rnd.nextInt(10);
                n++;
            }
            log(h.name + " собирает волю в кулак: переброшено кубиков " + n + ".");
        }
        int tens = 0;
        boolean one = false, blood = false;
        for (int i = 0; i < pool; i++) {
            d.add(new JsonPrimitive(v[i]));
            if (v[i] == 10) tens++;
            one |= i < red && v[i] == 1;
            blood |= i < red && v[i] == 10;
        }
        r.ok = hits(v);
        r.messy = tens > 1 && blood && r.ok >= need;
        r.beast = one && r.ok < need;
        if (r.beast && h.bonus("calm") > rnd.nextInt(4)) {
            r.beast = false;
            note(h, "Вещь на вас холодеет и удерживает Зверя.");
        }
        if (r.beast && h.items.contains("amulet") && h.items.remove("amulet")) {
            r.beast = false;
            note(h, "Амулет рассыпается в прах, удержав Зверя.");
        }
        if (r.beast && h.has("quell")) r.beast = false;
        r.need = need;
        r.won = r.ok >= need;
        all("dice", o("who", who, "l", label, "d", d, "red", red, "ok", r.ok, "need", need, "beast", r.beast, "messy", r.messy, "crit", tens > 1));
        return r;
    }

    /** Six and more is a success, a pair of tens is four of them. */
    private static int hits(int[] v) {
        int n = 0, tens = 0;
        for (int q : v) {
            if (q >= 6) n++;
            if (q == 10) tens++;
        }
        return n + tens / 2 * 2;
    }

    /** Scripted loss of control. Returns true when the turn is lost. */
    boolean beast(Hero h) {
        Actor a = h.actor;
        fx("k", "beast", "id", a == null ? -1 : a.id);
        int kind = rnd.nextInt(3);
        if (h.clan == 0 && rnd.nextInt(2) == 0) kind = 0; // banes of the clans: the Brujah rage, the Malkavians crack, the Gangrel turn into beasts
        if (h.clan == 1) h.buff("crack", 3);
        if (h.clan == 2) h.buff("beastly", 3);
        if (a == null) {
            log("Зверь " + h.name + " рвётся наружу прямо за столом.");
            hunger(h, 1);
            return false;
        }
        if (kind == 0) {
            Actor near = null;
            for (Actor q : actors) if (q != a && !q.down && q.dist(a) < 5 && scene.sees(a.x, a.z, q.x, q.z) && !"marcus".equals(q.key) && (near == null || q.dist(a) < near.dist(a))) near = q;
            if (near != null) {
                log("Зверь берёт верх: " + h.name + " бросается на " + near.name + "!");
                a.face(near.x, near.z);
                anim(a, "claw");
                damage(near, 2, a);
                hunger(h, -1);
                if (near.side != Actor.HERO && !near.down) hostile(near);
                if (fight == null && near.side != Actor.HERO && !near.down) startFight(a, near, near.group);
                return true;
            }
            kind = 1;
        }
        if (kind == 1) {
            log(h.name + " замирает, вцепившись в себя: Зверь почти вырвался.");
            anim(a, "beast");
            if (h.hunger < 4) hunger(h, 1);
            return true;
        }
        log(h.name + " издаёт нечеловеческий вопль. Его слышали все вокруг.");
        anim(a, "beast");
        seen(a, "Зверя", 14);
        if (fight == null) for (Actor q : actors) if (q.side == Actor.ENEMY && !q.down && q.dist(a) < 18) {
            Actor e = q;
            later(10, () -> startFight(e, a, e.group));
            break;
        }
        return false;
    }

    // ---------------------------------------------------------------- flow

    private void turn(int t) {
        if (t <= turn) return;
        turn = t;
        dirty = true;
        fx("k", "turn", "n", t);
        if (t >= 3 && !flags.contains("secret_given") && heroes.size() > 0) {
            flags.add("secret_given");
            List<Hero> l = new ArrayList<>(heroes.values());
            Hero h = l.get(rnd.nextInt(l.size()));
            h.secret = secretKind;
            out.send(h.id, "secret", o("t", fill(Story.str(Story.ROOT.getAsJsonObject("secrets"), secretKind), h)));
        }
    }

    private void begin() {
        int free = 0;
        Set<Integer> taken = new HashSet<>();
        for (Hero h : heroes.values()) if (h.clan >= 0) taken.add(h.clan);
        for (Hero h : heroes.values()) {
            if (h.clan < 0) {
                while (taken.contains(free) && taken.size() < 4) free = (free + 1) % 4;
                h.clan = free;
                taken.add(free);
                free = (free + 1) % 4;
            }
            h.ready = true;
            for (JsonElement e : Story.ROOT.getAsJsonObject("survey")
                .getAsJsonArray(Hero.CLANS[h.clan])) {
                int n = Story.ROOT.getAsJsonObject("survey")
                    .getAsJsonArray(Hero.CLANS[h.clan])
                    .size(), k = 0;
                for (JsonElement q : Story.ROOT.getAsJsonObject("survey")
                    .getAsJsonArray(Hero.CLANS[h.clan])) {
                    if (q == e) break;
                    k++;
                }
                JsonArray o = e.getAsJsonObject()
                    .getAsJsonArray("o");
                JsonObject pick = o.get(k < h.answers.length && k < n ? Math.max(0, Math.min(o.size() - 1, h.answers[k])) : rnd.nextInt(o.size()))
                    .getAsJsonObject();
                h.prof[PROF.indexOf(Story.str(pick, "p"))]++;
                if (!Story.str(pick, "g")
                    .isEmpty()) take(h, Gear.roll(rnd, Story.str(pick, "g"), 1));
            }
            if (heroes.size() == 1) { // the one who goes alone is an older vampire
                h.vigor = 8;
                h.items.add("vitae");
            }
            int way = 0;
            for (int i = 1; i < 5; i++) if (h.prof[i] > h.prof[way]) way = i;
            h.arts.add(Story.list("first")
                .get(h.clan)
                .getAsJsonArray()
                .get(way)
                .getAsString());
            h.hp = h.max();
        }
        phase = TABLE;
        gmLine("intro");
        locationVote("Куда направится котерия?", "club", "metro", "forest");
    }

    private void vote(String kind, String title, JsonArray options, int seconds) {
        voteKind = kind;
        voteTitle = title;
        voteOptions = options;
        voteEnd = ticks + seconds * 20;
        for (Hero h : heroes.values()) h.vote = -1;
        dirty = true;
    }

    private void locationVote(String title, String... ids) {
        JsonArray a = new JsonArray();
        for (String s : ids) a.add(o("id", s, "t", Story.str(Story.obj("places", s), "name"), "d", Story.str(Story.obj("places", s), "text")));
        vote("loc", title, a, 150);
    }

    private void readyVote(String place, String title) {
        JsonArray a = new JsonArray();
        a.add(o("id", place, "t", Story.str(Story.obj("places", place), "go"), "d", Story.str(Story.obj("places", place), "text")));
        vote("loc", title, a, 150);
    }

    private static JsonObject card(String id) {
        for (JsonElement e : Story.list("events")) if (Story.str(e.getAsJsonObject(), "id")
            .equals(id)) return e.getAsJsonObject();
        return null;
    }

    private void event() {
        if (!ending.isEmpty() || !phase.equals(TABLE)) return;
        if (events.get(0)
            .equals("door") && flags.contains("womb_in")) events.remove(0);
        if (events.isEmpty()) events.add("mist");
        // cards that answer to what the party has done come first
        List<String> mine = new ArrayList<>();
        for (JsonElement e : Story.list("events")) if (e.getAsJsonObject()
            .has("if") && events.contains(Story.str(e.getAsJsonObject(), "id"))) {
                if (is(Story.str(e.getAsJsonObject(), "if"), null)) mine.add(Story.str(e.getAsJsonObject(), "id"));
            }
        eventId = "";
        if (!mine.isEmpty() && !events.get(0)
            .equals("door") && rnd.nextInt(3) > 0) eventId = mine.get(rnd.nextInt(mine.size()));
        if (eventId.isEmpty()) for (String q : events) {
            JsonObject v = card(q);
            if (is(Story.str(v, "if"), null)) {
                eventId = q;
                break;
            }
        }
        events.remove(eventId);
        for (JsonElement e : Story.list("events")) {
            JsonObject v = e.getAsJsonObject();
            if (!Story.str(v, "id")
                .equals(eventId)) continue;
            track("e:" + eventId);
            fx("k", "card", "t", Story.str(v, "title"), "event", eventId);
            gm(Story.str(v, "t"));
            JsonArray a = new JsonArray();
            int i = 0;
            for (JsonElement q : v.getAsJsonArray("o")) {
                JsonObject w = q.getAsJsonObject();
                i++;
                if (!is(Story.str(w, "if"), null)) continue;
                a.add(o("id", String.valueOf(i - 1), "t", fill(Story.str(w, "t"), null), "d", Story.str(w, "d")));
            }
            vote("event", Story.str(v, "title"), a, 90);
        }
    }

    static final List<String> STAT_IDS = Arrays.asList("str", "dex", "cha", "wit");

    static String testName(String test) {
        String[] p = test.split(" ");
        return Hero.STAT_NAMES[STAT_IDS.indexOf(p[0])] + ", нужно " + p[1];
    }

    private void voted(int n) {
        JsonObject pick = voteOptions.get(n)
            .getAsJsonObject();
        String kind = voteKind, id = Story.str(pick, "id");
        voteKind = null;
        dirty = true;
        if (kind.equals("loc")) {
            travel(id);
        } else if (kind.equals("event")) {
            for (JsonElement e : Story.list("events")) {
                JsonObject v = e.getAsJsonObject();
                if (!Story.str(v, "id")
                    .equals(eventId)) continue;
                JsonObject w = v.getAsJsonArray("o")
                    .get(Integer.parseInt(id))
                    .getAsJsonObject();
                boolean won = true;
                Before was = new Before();
                String test = Story.str(w, "test"), proof = "";
                if (!test.isEmpty()) {
                    int s = STAT_IDS.indexOf(test.split(" ")[0]);
                    Hero best = null;
                    for (Hero h : heroes.values()) if (best == null || h.stat(s) > best.stat(s)) best = h;
                    Roll r = roll(best, best.name, Hero.STAT_NAMES[s], best.stat(s), Integer.parseInt(test.split(" ")[1]));
                    if (r.beast) beast(best);
                    won = r.won;
                    proof = best.name + ", " + Hero.STAT_NAMES[s] + ": " + (won ? "успех" : "провал") + " (" + r.ok + " из " + r.need + ")";
                }
                gm(Story.str(w, won ? "ok" : "no"));
                used.add("e:" + eventId + ":" + id);
                run(Story.str(w, won ? "okfx" : "nofx"), null);
                result(Story.str(w, "t"), proof, was);
            }
            if (!falling) advance();
        } else if (kind.equals("plan")) {
            flags.add("plan_" + id);
            track("l:" + id);
            Before was = new Before();
            if (id.equals("assault")) run("item:molotov", null);
            result(Story.str(pick, "t"), id.equals("stealth") ? "Охраны на крыше будет меньше, и видит она хуже." : id.equals("talk") ? "На крыше у вас +2 кубика к разговорам." : "", was);
            gm(Story.str(pick, "ok"));
            readyVote("roof", "Последний час перед рассветом");
        }
    }

    /** The next step of the night. Every trip, every event and the council take exactly one turn: 1 the table, 2 4 6 8 trips, 3 5 7 9 events, 10 the council, 11 the roof, 12 the end. */
    private void advance() {
        if (!ending.isEmpty()) return;
        int t = turn + 1;
        turn(Math.min(ROOF, t));
        if (t >= 9 && !flags.contains("patron_known")) { // the party never got to the terminal
            flags.add("patron_known");
            run("clue:patron", null);
            gmLine("late_name");
        }
        if (t < 10 && t % 2 == 1) later(160, this::event);
        else if (t < 8 || t == 8 && visited.contains("clinic")) manoeuvre();
        else if (t == 8) {
            List<String> l = leads(true);
            if (l.isEmpty()) {
                gmLine("to_clinic");
                readyVote("clinic", "Следы ведут в доки");
            } else { // a last chance for what was read from a thing
                l.add(0, "clinic");
                gmLine("lead");
                locationVote("Последняя поездка перед советом", l.toArray(new String[0]));
            }
        } else if (t == 10) plans();
        else {
            flags.add("rush");
            readyVote("roof", "Времени на план нет");
        }
    }

    /** What was found and heard turns into addresses. */
    private List<String> leads(boolean secret) {
        List<String> l = new ArrayList<>();
        for (JsonElement e : Story.list("leads")) {
            JsonObject q = e.getAsJsonObject();
            String id = Story.str(q, "id");
            boolean on = false;
            for (JsonElement c : q.getAsJsonArray("if")) on |= is(c.getAsString(), null);
            if (!on || visited.contains(id) || secret && !q.has("secret")) continue;
            l.add(id);
            if (flags.add("lead_" + id)) log("Новый след: " + Story.str(q, "t"));
        }
        return l;
    }

    private void manoeuvre() {
        List<String> l = new ArrayList<>(OPEN);
        int known = flags.size();
        l.addAll(leads(false));
        if (flags.size() > known) gmLine("lead");
        l.removeAll(visited);
        // the city offers the violent and the merciful a place of their own
        String own = path().equals("blood") ? "morgue" : path().equals("mercy") ? "refuge" : "";
        if (!own.isEmpty() && !visited.contains(own)) l.add(own);
        locationVote(turn < 8 ? "Куда ведёт след?" : "Последняя поездка перед советом", l.toArray(new String[0]));
    }

    /** One more step on the way that the map of the progress shows. */
    private void track(String id) {
        used.add(id);
        route.add(new JsonPrimitive(turn + "|" + id));
    }

    private void plans() {
        later(60, () -> gmLine("council"));
        vote("plan", "План штурма «Олимпа»", Story.list("plans"), 150);
    }

    // ---------------------------------------------------------------- the Womb

    /** A living place out of the way: two contractions to get out, and every one costs a turn of the night. */
    private void enterWomb() {
        falling = false;
        if (!ending.isEmpty() || wombTurn > 0 || phase.equals(END)) return;
        turn(Math.min(ROOF, turn + 1));
        fight = null;
        for (Hero h : heroes.values()) close(h);
        later.clear();
        leaveAt = -1;
        flags.add("womb_in");
        wombTurn = 1;
        wombLeft = WOMB;
        cuts = 0;
        travel("womb");
    }

    private void wombTick() {
        if (fight == null || ticks % 3 == 0) wombLeft--;
        else return;
        if (wombLeft <= 0) {
            if (wombTurn == 1) {
                wombTurn = 2;
                wombLeft = WOMB;
                turn(Math.min(ROOF, turn + 1));
                fx("k", "pulse");
                gmLine("womb_turn");
                raid(1 + heroes.size() / 3, "fleshling", "Стены рожают.", 7);
            } else finish(cuts > 0 || flags.contains("key_womb") ? "late" : "caul");
        } else if (fight == null && wombLeft % (20 * 75) == 0) pulse();
    }

    /** The magic of the Nefandi plays with those inside. */
    private void pulse() {
        fx("k", "pulse");
        List<Hero> l = new ArrayList<>();
        for (Hero h : heroes.values()) if (h.actor != null && !h.actor.down) l.add(h);
        if (l.isEmpty()) return;
        Hero h = l.get(rnd.nextInt(l.size()));
        switch (rnd.nextInt(4)) {
            case 0:
                Hero o = l.get(rnd.nextInt(l.size()));
                if (o != h) {
                    double x = h.actor.x, z = h.actor.z;
                    h.actor.x = o.actor.x;
                    h.actor.z = o.actor.z;
                    o.actor.x = x;
                    o.actor.z = z;
                    h.actor.path.clear();
                    o.actor.path.clear();
                    log("Кишка сжимается: " + h.name + " и " + o.name + " меняются местами.");
                    break;
                }
                // fall through
            case 1:
                log("Стены сокращаются. " + h.name + " держит себя в руках.");
                if (!roll(h, h.name, "Не раствориться: Смекалка", h.stat(3), 1).won) hurt(h, 2);
                break;
            case 2:
                raid(1, "fleshling", "Из складки выползает новорождённое.", 8);
                break;
            default:
                note(h, fill(Story.str(Story.list("whispers")
                    .get(rnd.nextInt(Story.list("whispers")
                        .size()))
                    .getAsJsonObject(), "t"), h));
        }
    }

    private void leaveWomb() {
        int spent = wombTurn;
        wombTurn = 0;
        flags.add("womb_out");
        clearScene();
        run("clue:nefandi", null);
        gmLine(spent == 1 ? "womb_out1" : "womb_out2");
        // the night went on without the party: every contraction was a turn
        advance();
    }

    // ---------------------------------------------------------------- surprises

    /** Somebody who was not here a minute ago comes for the heroes. */
    private void raid(int n, String type, String line, double far) {
        if (scene == null || !phase.equals(SCENE) || !ending.isEmpty()) return;
        List<Actor> up = new ArrayList<>();
        for (Hero h : heroes.values()) if (h.actor != null && !h.actor.down) up.add(h.actor);
        if (up.isEmpty()) return;
        if (type.isEmpty()) type = Story.str(Story.obj("places", scene.name), "raid");
        for (int k = 0; k < 80; k++) {
            double x = rnd.nextFloat() * scene.w, z = rnd.nextFloat() * scene.d;
            if (!scene.walkable(x, z)) continue;
            Actor to = up.get(0);
            for (Actor q : up) if (q.dist(x, z) < to.dist(x, z)) to = q;
            if (to.dist(x, z) < far || to.dist(x, z) > far + 14) continue;
            List<float[]> p = scene.path(x, z, to.x, to.z);
            if (p.isEmpty() || to.dist(p.get(p.size() - 1)[0], p.get(p.size() - 1)[1]) > 1.5) continue;
            if (!line.isEmpty()) log(line);
            fx("k", "sound", "s", "bang");
            String g = "raid" + nextId;
            for (int i = 0; i < n; i++) {
                float[] f = free(x, z, null);
                Actor a = foe(type, g, f[0], f[1], 0);
                a.patrolX = to.x;
                a.patrolZ = to.z;
                go(a, to.x, to.z);
            }
            dirty = true;
            return;
        }
    }

    /** What is different here tonight. */
    private void surprise(String place, int party) {
        boolean cold = flags.remove("cold");
        int n = many(cold ? 2 : 1);
        twist = "";
        hunt();
        switch (cold ? 1 : rnd.nextInt(place.equals("roof") ? 3 : 5)) {
            case 1:
                later(30, () -> raid(n, "", "Патруль, о котором никто не предупреждал.", 13));
                break;
            case 2:
                later(20 * (35 + rnd.nextInt(80)), () -> { if (fight == null) raid(n, "", "За вами шли от самого Элизиума.", 10); });
                break;
            case 3:
                twist = "back"; // they wait until the party has found what it came for
                break;
            case 4:
                twist = "quiet";
                List<Actor> l = new ArrayList<>();
                for (Actor a : actors) if (a.side == Actor.ENEMY && !a.group.startsWith("rnd")) l.add(a);
                for (int i = 0; i < l.size(); i += 2) actors.remove(l.get(i));
                later(200, () -> log("Слишком тихо. Кто-то побывал здесь до вас."));
                break;
            default:
        }
    }

    /** Those who keep the secret, or burn it, come for a careless party: the Inquisition, then the Archon, then the Technocracy. */
    private void hunt() {
        JsonObject who = null;
        for (JsonElement e : Story.list("hunt")) if (masq >= e.getAsJsonObject()
            .get("at")
            .getAsInt() && (who == null || !flags.contains("hunt_" + Story.str(e.getAsJsonObject(), "id")))) who = e.getAsJsonObject();
        if (who == null || flags.contains("aurora_off") && Story.str(who, "id")
            .equals("inq") || rnd.nextInt(10) >= 3 + masq) return;
        JsonObject w = who;
        later(20 * (25 + rnd.nextInt(50)), () -> {
            if (fight != null || scene == null) return;
            int was = actors.size();
            raid(1, Story.str(w, "lead"), Story.str(w, "t"), 11);
            if (actors.size() == was) return;
            flags.add("hunt_" + Story.str(w, "id"));
            Actor lead = actors.get(actors.size() - 1);
            for (int i = many(0); i > 0; i--) {
                float[] f = free(lead.x, lead.z, null);
                Actor a = foe(Story.str(w, "men"), lead.group, f[0], f[1], 0);
                a.patrolX = lead.patrolX;
                a.patrolZ = lead.patrolZ;
                a.path.addAll(scene.path(a.x, a.z, a.patrolX, a.patrolZ));
            }
        });
    }

    // ---------------------------------------------------------------- people in the street

    static boolean innocent(Actor a) {
        return a.key != null && (a.key.startsWith("civ") || a.key.startsWith("dancer") || a.key.equals("rnd1_photo"));
    }

    /** How much of a wound of this kind gets through the skin of this one: 1 is as usual. */
    static float through(Actor a, String how) {
        if (a.hero != null) return 1;
        JsonObject c = Story.obj("foes", a.kind.isEmpty() ? a.model : a.kind);
        if (c == null || !c.has("res") || !c.getAsJsonObject("res")
            .has(how)) return 1;
        return c.getAsJsonObject("res")
            .get(how)
            .getAsFloat();
    }

    /** What the hand feels when it strikes stone, or paper. Told once for every kind. */
    void feel(Actor a, String how, float k) {
        if (k == 1 || !used.add("res:" + a.name + ":" + how)) return;
        String t = Story.ROOT.getAsJsonObject("resist")
            .getAsJsonArray(how)
            .get(k < 1 ? 0 : 1)
            .getAsString();
        if (!t.isEmpty()) log(a.name + ": " + t + ".");
    }

    void burn(Actor a, int n, Actor by) {
        float k = through(a, "fire");
        feel(a, "fire", k);
        damage(a, Math.max(1, Math.round(n * k)), by);
    }

    private void away(Hero h, Actor a) {
        if (!a.human || a.down || a.hero != null) return;
        if (a.panic) flags.add("hushed");
        a.panic = a.still = a.sitting = false;
        a.flee = true;
        a.rest = 0;
        a.path.clear();
        a.path.addAll(scene.path(a.x, a.z, scene.spawnX, scene.spawnZ));
        note(h, a.name + " уходит.");
    }

    /** An order to all who stand near, by the blood; or only a hard word to one of them. */
    private void order(Hero h, Actor a) {
        if (a.down || a.side != Actor.NEUTRAL || !a.human || !innocent(a)) return;
        if (h.disc()) {
            pay(h, 0);
            glow(h, a);
            for (Actor q : new ArrayList<>(actors)) if (!q.down && innocent(q) && q.side == Actor.NEUTRAL && q.dist(a) < 4 && scene.sees(a.x, a.z, q.x, q.z)) away(h, q);
            return;
        }
        Roll r = roll(h, h.name, "Прогнать: Харизма", h.stat(2) + h.prof[4] - Math.min(3, h.stain), 2);
        if (r.beast && beast(h)) return;
        if (r.won) away(h, a);
        else {
            note(h, a.name + " смотрит на твои зубы.");
            a.panic = true;
        }
    }

    /** The dead are seen too. */
    private void bodies() {
        for (Actor b : new ArrayList<>(actors)) if (b.down && b.human && b.hero == null && !b.model.equals("deer")) for (Actor a : actors) {
            if (a.down || a.side != Actor.NEUTRAL || a.panic || a.flee || !innocent(a) || a.dist(b) > 7 || !scene.sees(a.x, a.z, b.x, b.z) || !used.add("saw:" + a.key + ":" + b.id)) continue;
            alarm(a);
            log(a.name + " находит тело и бежит!");
            return;
        }
    }

    private void alarm(Actor a) {
        a.panic = true;
        a.rest = 0;
        a.still = a.sitting = false;
        a.path.clear();
        fx("k", "alert", "id", a.id);
    }

    // ---------------------------------------------------------------- guards who talk first

    /** Mortals on their shift do not shoot at strangers at once, where nobody has told them of vampires. */
    private boolean warns(Actor e) {
        if (mission != null || wombTurn > 0 || e.group.startsWith("raid") || e.group.isEmpty() || "roof court pier".contains(scene.name)) return false;
        for (Actor a : actors) if (a.group.equals(e.group) && !a.down && a.hero == null) {
            JsonObject c = Story.obj("foes", a.kind);
            if (c == null || !c.has("warn")) return false;
        }
        return !watch.containsKey(e.group) || watch.get(e.group)[1] < 2;
    }

    private void warn(Actor e, Actor who) {
        int[] w = watch.computeIfAbsent(e.group, k -> new int[2]);
        w[0] = ticks + 20 * (++w[1] == 1 ? 16 : 9);
        for (Actor a : actors) if (a.group.equals(e.group) && !a.down) {
            a.side = Actor.NEUTRAL;
            a.key = "watch";
            a.path.clear();
            a.rest = 60;
            a.face(who.x, who.z);
        }
        if (e.dist(who) > 3.5) {
            double l = e.dist(who);
            go(e, who.x + (e.x - who.x) / l * 2.6, who.z + (e.z - who.z) / l * 2.6);
            e.rest = 0;
        }
        fx("k", "alert", "id", e.id);
        JsonArray l = Story.list("warns");
        speak(e, l.get(rnd.nextInt(l.size()))
            .getAsString());
        log(e.name + " требует уйти.");
        dirty = true;
    }

    /** Enough of words. */
    private void angry(Actor e, Actor who) {
        hostile(e);
        startFight(e, who, e.group);
    }

    private void patience() {
        for (Map.Entry<String, int[]> w : new ArrayList<>(watch.entrySet())) {
            if (w.getValue()[0] == 0) continue;
            Actor one = null, sees = null;
            boolean busy = false;
            for (Actor a : actors) if (a.group.equals(w.getKey()) && !a.down && a.side == Actor.NEUTRAL) {
                if (one == null) one = a;
                for (Hero h : heroes.values()) {
                    busy |= h.partner == a;
                    if (h.actor != null && !h.actor.down && a.dist(h.actor) < 9 && spots(a, h.actor)) {
                        sees = h.actor;
                        one = a;
                    }
                }
            }
            if (busy) w.getValue()[0] = Math.max(w.getValue()[0], ticks + 20 * 5);
            if (one == null || w.getValue()[0] > ticks) continue;
            w.getValue()[0] = 0;
            if (sees != null) {
                log(one.name + ": «Я предупреждал».");
                angry(one, sees);
                return;
            }
            for (Actor a : actors) if (a.group.equals(w.getKey()) && !a.down && a.side == Actor.NEUTRAL) a.side = Actor.ENEMY; // back to the round
        }
    }

    /** A hand on somebody else's lock, in front of the one who guards it. */
    private boolean caught(Hero h) {
        if (fight == null) for (Actor a : actors) if ("watch".equals(a.key) && !a.group.isEmpty() && !a.down && a.side == Actor.NEUTRAL && a.dist(h.actor) < 8 && scene.sees(a.x, a.z, h.actor.x, h.actor.z)) {
            speak(a, "Руки! Руки, чтобы я видел!");
            angry(a, h.actor);
            return true;
        }
        return false;
    }

    // ---------------------------------------------------------------- the last hour

    /** What was chosen on the roof still has to be done. */
    private void last(String id) {
        wish = id;
        JsonObject m = Story.ROOT.getAsJsonObject("after")
            .getAsJsonObject(id);
        fight = null;
        leaveAt = Integer.MAX_VALUE;
        for (Hero h : heroes.values()) close(h);
        later(50, () -> {
            if (!ending.isEmpty()) return; // the secret fell first
            clearScene();
            mission = m;
            turn(TURNS);
            gm(Story.str(m, "table"));
            later(120, () -> readyVote(Story.str(m, "place"), "Последний час"));
        });
        dirty = true;
    }

    /** Who waits there, instead of those who are there on other nights. */
    private String sent(String type) {
        String men = Story.str(mission, "men");
        return men.equals("court") && !type.equals("hunt") ? type : men;
    }

    private void lastHour() {
        bosses.clear();
        Scene.Thing to = scene.thing(Story.str(mission, "to"));
        double x = to.x, z = to.z;
        for (Scene.Foe f : scene.foes) if (f.type.equals("boss")) {
            x = f.x;
            z = f.z;
        }
        boolean kill = mission.has("kill");
        if (kill) actors.removeIf(a -> "prince".equals(a.key));
        int i = 0;
        for (String b : Story.str(mission, "boss")
            .split(" ")) {
            float[] p = free(x + i * 2, z + (kill || !scene.name.equals("court") ? i : 7), null);
            Actor a = foe(b.equals("patron") ? patron + "_boss" : b, "boss", p[0], p[1], 0);
            a.still = true;
            bosses.add(a);
            i++;
        }
        for (int n = many(0); n > 0; n--) {
            float[] p = free(bosses.get(0).x + rnd.nextInt(7) - 3, bosses.get(0).z + 2, null);
            foe(Story.str(mission, "men"), "boss", p[0], p[1], 0).still = true;
        }
        if (mission.has("friends")) {
            for (Actor a : actors) if (a.group.equals("west")) {
                a.side = Actor.NEUTRAL;
                a.group = "friends";
                a.key = "guardian";
            }
        }
        if (mission.has("escort")) {
            actors.removeIf(a -> "marcus".equals(a.key));
            float[] p = free(scene.spawnX + 1, scene.spawnZ + 1, null);
            ward = spawn("marcus", "marcus", "Маркус", p[0], p[1], 0);
            stats(ward, Story.str(Story.obj("cast", "marcus"), "s"));
            ward.max = ward.hp = 26 + 6 * heroes.size();
        }
    }

    private void lastTick() {
        if (ward != null && ward.down) {
            conclude("orphan");
            return;
        }
        if (fight != null || Story.str(mission, "place")
            .isEmpty()) return;
        boolean clear = true;
        for (Actor b : bosses) clear &= b.down || b.side != Actor.ENEMY || !actors.contains(b);
        if (!clear) return;
        if (flags.add("path_clear")) log(mission.has("kill") ? "Больше никто не стоит между вами и рассветом." : "Дорога свободна.");
        if (mission.has("kill")) {
            conclude(wish);
            return;
        }
        String to = Story.str(mission, "to");
        if (to.equals("prince")) {
            if (keyed("prince") == null || keyed("prince").down) conclude("monster");
            return;
        }
        Scene.Thing t = scene.thing(to);
        for (Hero h : heroes.values()) if (h.actor != null && !h.actor.down && h.actor.dist(t.x, t.z) < 3.4 && (ward == null || ward.dist(t.x, t.z) < 7)) {
            if (ward != null) flags.add(scene.name + "_marcus");
            conclude(wish);
            return;
        }
    }

    /** For the tests: where to go now in the last hour, x and z; null when there is nothing to do there. */
    public double[] aim() {
        if (mission == null || scene == null) return null;
        for (Actor b : bosses) if (!b.down && b.side == Actor.ENEMY && actors.contains(b)) return new double[] { b.x, b.z, 0 };
        Scene.Thing t = scene.thing(Story.str(mission, "to"));
        return new double[] { t.x, t.z, 1 };
    }

    /** He keeps close to whoever still stands. */
    private void follow(Actor a) {
        Actor to = null;
        for (Hero h : heroes.values()) if (h.actor != null && !h.actor.down && (to == null || h.actor.dist(a) < to.dist(a))) to = h.actor;
        for (Hero h : heroes.values()) if (h.partner == a) return;
        if (to == null) return;
        if (to.dist(a) < 2.4) a.path.clear();
        else if (a.path.isEmpty() || ticks % 10 == 0) go(a, to.x, to.z);
        a.walk((to.dist(a) > 6 ? 4.2 : 3.2) / 20);
    }

    private static JsonObject cast(Actor a) {
        String k = a.key == null ? "" : a.key;
        return Story.obj("cast", k.startsWith("civ") ? "civ" : k);
    }

    /** Mortals who know nothing and are about their business. */
    private void crowd(String place) {
        for (float[] q : scene.civs) for (int i = 0, n = 0; i < 60 && n < q[0]; i++) {
            float[] a = new float[4];
            for (int k = 0; k < 4; k += 2) {
                a[k] = q[1] + rnd.nextFloat() * (q[3] - q[1]);
                a[k + 1] = q[2] + rnd.nextFloat() * (q[4] - q[2]);
            }
            boolean ok = scene.walkable(a[0], a[1]) && scene.walkable(a[2], a[3]) && Math.hypot(a[0] - scene.spawnX, a[1] - scene.spawnZ) > 4;
            for (Actor b : actors) ok &= b.dist(a[0], a[1]) > 1.2;
            if (!ok) continue;
            civ(a[0], a[1], a[2], a[3]);
            n++;
        }
        String w = Story.str(Story.ROOT.getAsJsonObject("crowd"), place);
        if (w.isEmpty()) return;
        List<String> on = Arrays.asList(w.split(" "));
        int n = Integer.parseInt(on.get(0)) + rnd.nextInt(2);
        for (int i = 0; i < 400 && n > 0; i++) {
            float[] p = street(on), q = street(on);
            if (p == null || q == null) continue;
            boolean ok = Math.hypot(p[0] - scene.spawnX, p[1] - scene.spawnZ) > 5 && Math.hypot(p[0] - q[0], p[1] - q[1]) > 4;
            for (Actor a : actors) ok &= a.dist(p[0], p[1]) > (a.side == Actor.ENEMY ? 7 : 1.5);
            if (!ok) continue;
            List<float[]> l = scene.path(scene.spawnX, scene.spawnZ, p[0], p[1]);
            if (l.isEmpty() || Math.hypot(l.get(l.size() - 1)[0] - p[0], l.get(l.size() - 1)[1] - p[1]) > 1) continue;
            civ(p[0], p[1], q[0], q[1]);
            n--;
        }
    }

    private void civ(float x, float z, float px, float pz) {
        JsonArray who = Story.list("civs"), c = who.get(rnd.nextInt(who.size()))
            .getAsJsonArray();
        Actor a = spawn("civ" + nextId, c.get(0)
            .getAsString(), c.get(1)
                .getAsString(), x, z, rnd.nextInt(360));
        stats(a, Story.str(cast(a), "s"));
        a.patrolX = px;
        a.patrolZ = pz;
        a.rest = rnd.nextInt(160);
        if (rnd.nextInt(4) == 0) a.pocket.add("blood");
        if (rnd.nextInt(6) == 0) a.bag.add(Gear.roll(rnd, new String[] { "watch", "ring", "rosary", "hat", "jacket" }[rnd.nextInt(5)], 0));
    }

    private float[] street(List<String> on) {
        float x = 1 + rnd.nextFloat() * (scene.w - 2), z = 1 + rnd.nextFloat() * (scene.d - 2);
        String tex = "";
        for (Scene.Floor q : scene.floors) if (x > q.x0 && x < q.x1 && z > q.z0 && z < q.z1) tex = q.tex;
        return on.contains(tex) && scene.walkable(x, z) ? new float[] { x, z } : null;
    }

    /** Something no mortal should see. Whoever has seen it runs to tell the others; the party may still catch and calm him. */
    void seen(Actor by, String what, double far) {
        if (scene == null || wombTurn > 0 || !phase.equals(SCENE)) return;
        double r = far * (by.hero == null ? 1 : Math.max(0.4, 1 - 0.2 * by.hero.bonus("quiet")));
        int ran = 0;
        Actor shift = null;
        for (Actor a : actors) {
            if ("watch".equals(a.key) && !a.group.isEmpty() && a.side == Actor.NEUTRAL && !a.down && a.dist(by) <= r && scene.sees(a.x, a.z, by.x, by.z)) shift = a;
            if (a.side != Actor.NEUTRAL || a.down || a.flee || a.panic || !a.human || !innocent(a)) continue;
            if (a.dist(by) > r || !scene.sees(a.x, a.z, by.x, by.z)) continue;
            boolean busy = false;
            for (Hero h : heroes.values()) busy |= h.partner == a;
            if (busy) continue;
            alarm(a);
            if (ran++ == 0) log(a.name + " видит " + what + " и бежит! Догоните и поговорите, пока не поздно.");
        }
        if (ran > 1) log("Свидетелей: " + ran + ".");
        if (shift != null) { // whoever was talked round changes his mind
            Actor g = shift;
            later(1, () -> { if (scene != null && !g.down && g.side == Actor.NEUTRAL && !by.down) angry(g, by); });
        }
    }

    // ---------------------------------------------------------------- things

    static final List<String> PROF = Arrays.asList("guns", "melee", "brawl", "stealth", "will");

    /** A plain thing goes into the pocket, a thing to wear is rolled. */
    void give(Hero h, String id) {
        if (Gear.is(id)) {
            take(h, Gear.roll(rnd, id, 3));
            return;
        }
        h.items.add(id);
        if (Arrays.asList("archive", "panpass", "ticket")
            .contains(id)) used.add("i:" + id);
        note(h, "Получено: " + Story.item(id));
        guns(h);
        if (id.equals("flash")) openFlash(h);
        dirty = true;
    }

    private boolean take(Hero h, Gear g) {
        if (h.bag.size() >= Gear.ROOM) {
            note(h, "Рюкзак полон: " + g.name + " не помещается.");
            return false;
        }
        h.bag.add(g);
        if (auto(h, g, false)) refresh(h);
        note(h, "Получено: " + g.name + (h.wears(g) ? " (надето)" : ""));
        refresh(h);
        return true;
    }

    /** Finds a hand or a place for a thing. force: other things may be taken off for it. */
    private boolean auto(Hero h, Gear g, boolean force) {
        if (g.slot > 1) {
            if (h.worn[g.slot] != null && !force) return false;
            return put(h, g, g.slot, force);
        }
        for (int i = 0; i < 2; i++) if (h.worn[i] == null && put(h, g, i, force)) return true;
        if (!force) return false;
        for (int i = 0; i < 2; i++) if (h.worn[i] != null && h.worn[i].slot == g.slot && put(h, g, i, true)) return true;
        Gear a = h.worn[0], b = h.worn[1];
        h.worn[0] = h.worn[1] = null;
        if (put(h, g, 0, true)) return true;
        h.worn[0] = a;
        h.worn[1] = b;
        return false;
    }

    private boolean put(Hero h, Gear g, int at, boolean force) {
        Gear other = at < 2 ? h.worn[1 - at] : null;
        JsonObject f = h.fit(g, other);
        if (f.get("ban")
            .getAsBoolean() || !force && f.get("n")
                .getAsInt() < 0) return false;
        boolean pair = at < 2 && other != null && other != g, both = pair && (Gear.two(g.base) || Gear.two(other.base) || h.must(g) || h.must(other));
        if (both && !force) return false;
        if (pair && !both) g.both = other.both = false; // each hand has its own
        if (h.must(g)) g.both = true;
        int was = h.where(g);
        if (was >= 0) h.worn[was] = null;
        if (both) h.worn[1 - at] = null;
        h.worn[at] = g;
        return true;
    }

    boolean equip(Hero h, int id, boolean on, int at) {
        Gear g = h.gear(id);
        if (g == null || !on && !h.wears(g) || on && h.wears(g) && (at < 0 || h.worn[at] == g)) return false;
        if (on) {
            if (at >= 0 && (at >= Gear.SLOTS || (at < 2 ? g.slot > 1 : g.slot != at))) return false;
            if (at < 0 ? !auto(h, g, true) : !put(h, g, at, true)) {
                String why = "";
                for (JsonElement e : h.fit(g, at == 0 || at == 1 ? h.worn[1 - at] : null)
                    .getAsJsonArray("t")) if (e.getAsString()
                        .startsWith("!")) why = e.getAsString()
                            .substring(1);
                note(h, "Нельзя надеть: " + why + ".");
                return false;
            }
        } else h.worn[h.where(g)] = null;
        if (h.actor != null) fx("k", "sound", "s", "click");
        refresh(h);
        return true;
    }

    /** One hand or both; a thing out of the bag is taken into the hand at once. */
    boolean grip(Hero h, int id, boolean both) {
        Gear g = h.gear(id);
        if (g == null || !Gear.grip(g.base)) return false;
        if (!both && h.must(g)) {
            note(h, "Одной рукой не удержать: нужна Сила " + Gear.heavy(g.base) + ".");
            return false;
        }
        boolean had = h.wears(g);
        if (had && g.both == both || !had && !equip(h, id, true, -1)) return false;
        g.both = both;
        if (both) for (int i = 0; i < 2; i++) if (h.worn[i] != g) h.worn[i] = null;
        if (h.actor != null) fx("k", "sound", "s", "click");
        refresh(h);
        return true;
    }

    /** What the things change in the one who wears them. */
    private void refresh(Hero h) {
        guns(h);
        Actor a = h.actor;
        if (a != null) {
            a.str = h.stat(0);
            a.dex = h.stat(1);
            a.cha = h.stat(2);
            a.wit = h.stat(3);
            a.max = h.max();
            if (!a.down) h.hp = a.hp = Math.min(a.hp, a.max);
        } else h.hp = Math.min(h.hp, h.max());
        dirty = true;
    }

    /** What a foe has on him: the weapon can be seen, the rest is found on the body. */
    private void arm(Actor a, JsonObject c) {
        a.magic = Story.str(c, "do");
        harden(a, a.kind);
        String w = Story.str(c, "w");
        boolean boss = Story.obj("boss", a.kind) != null;
        a.skill = boss ? 2 : 1;
        Gear u = Gear.unique(a.model);
        if (u != null) a.bag.add(u);
        else if (!w.isEmpty()) {
            String[] l = w.split(" ");
            a.bag.add(Gear.roll(rnd, l[rnd.nextInt(l.length)], boss ? 4 : 0));
        }
        StringBuilder look = new StringBuilder();
        for (Gear g : a.bag) if (g.slot < 2) {
            look.append(look.length() > 0 ? "," : "")
                .append(g.shown())
                .append(Gear.grip(g.base) && a.id % 2 == 0 ? ".2" : "");
            if (g.slot == Gear.RANGED) a.gun = true;
        }
        if (yields(a) && rnd.nextInt(10) < (boss ? 8 : 3)) {
            List<String> all = new ArrayList<>();
            for (Map.Entry<String, JsonElement> e : Story.ROOT.getAsJsonObject("gear")
                .entrySet()) if (e.getValue()
                    .getAsJsonObject()
                    .get("slot")
                    .getAsInt() > 1 && (boss || !Gear.rare(e.getKey()))) all.add(e.getKey());
            Gear g = Gear.roll(rnd, all.get(rnd.nextInt(all.size())), boss ? 4 : turn / 3);
            a.bag.add(g);
            if (g.slot == Gear.HEAD || g.slot == Gear.BODY) look.append(look.length() > 0 ? "," : "")
                .append(g.shown());
        }
        a.look = look.toString();
        JsonObject t = Story.ROOT.getAsJsonObject("trophies");
        JsonArray l = t.getAsJsonArray(boss ? "boss" : t.has(a.model) ? a.model : "guard");
        String it = l.get(rnd.nextInt(l.size()))
            .getAsString();
        if (boss || rnd.nextInt(2) == 0) {
            if (Gear.is(it)) a.bag.add(Gear.roll(rnd, it, 1));
            else a.pocket.add(it);
        }
        if (a.model.equals("inquisitor") && masq > 0 && rnd.nextInt(3) == 0) a.pocket.add("dossier");
        if (a.kind.equals("agent")) a.pocket.add("panpass");
    }

    /** How much more there is of everything for a party of this size: 1 for the one who goes alone. */
    double crowd() {
        return Math.pow(STEP, Math.max(0, heroes.size() - 1));
    }

    /** So many come where there would have been n. */
    private int many(int n) {
        return (int) Math.min(9, Math.round((n + 1) * crowd()));
    }

    private static double num(String k, double no) {
        String s = System.getProperty("wod." + k);
        return s == null ? no : Double.parseDouble(s);
    }

    /** Measures of the fights: health and blows of a foe against one vampire, and how they grow with every other one. */
    static final double STEP = num("step", 1.2), HP = num("hp", 1.45), BLOW = num("blow", 1.6), BLOWS = num("blows", 1.05), CHIEF = num("chief", 0.5);

    /** How the foes grow with every turn of the campaign, as the party does: health and blows. SOFT: from this success on only every second one adds to a blow of a hero. */
    static final double NIGHT = num("night", 0.07), BITE = num("bite", 0.015);
    /** One more foe at every post of the scene, and the part of the health that comes back after a won fight. */
    static final double MORE = num("more", 0.35), REST = num("rest", 0.25), LAST = num("last", 0.45);
    static final int SOFT = (int) num("soft", 3);

    /** How much more health a foe has for every other vampire; STEP is for the number of foes. */
    static final double SWELL = num("swell", 1.05);

    /** Makes a foe as strong as the party deserves; those who lead get their own powers. */
    private void harden(Actor a, String who) {
        JsonObject b = Story.obj("boss", who);
        double k = HP * Math.pow(SWELL, Math.max(0, heroes.size() - 1)), late = b == null ? Math.max(0, turn - 1) : 0; // the chiefs come late anyway and are made for it
        k *= 1 + NIGHT * late;
        a.worth = a.max;
        if (b != null) {
            k *= b.get("hp")
                .getAsDouble() * CHIEF;
            a.magic = Story.str(b, "do");
        }
        a.hp = a.max = Math.max(4, (int) Math.round(a.max * k));
        a.force = (float) (BLOW * Math.pow(BLOWS, Math.max(0, heroes.size() - 1)) * (1 + BITE * late));
    }

    /** One more who comes at the call of the one who leads. */
    Actor call(Actor by, String type) {
        float[] p = free(by.x + rnd.nextInt(5) - 2, by.z + rnd.nextInt(5) - 2, null);
        Actor a;
        if (type.equals("shade")) {
            a = spawn("called", "shade", "Тень", p[0], p[1], by.yaw);
            stats(a, "4 3 2 2 2 0 1 undead");
            harden(a, "");
            a.side = Actor.ENEMY;
            a.group = by.group;
        } else a = foe(type, by.group, p[0], p[1], by.yaw);
        a.summoned = true;
        a.worth = 0;
        fx("k", "power", "id", a.id, "to", -1, "s", "cloud", "c", 0x604060);
        return a;
    }

    /** Special people carry things nobody else has. */
    private void keep(Actor a) {
        Gear u = Gear.unique(a.model);
        if (u != null) a.bag.add(u);
        if ("broker".equals(a.key)) a.pocket.add("archive");
        if (a.human && u == null && !a.model.equals("deer") && rnd.nextInt(3) == 0) a.pocket.add("blood");
    }

    private void openLoot(Hero h, Actor a) {
        if (a.bag.isEmpty() && a.pocket.isEmpty()) {
            note(h, "Ничего ценного.");
            return;
        }
        h.loot = a;
        showLoot(a);
    }

    private void showLoot(Actor a) {
        JsonArray g = new JsonArray(), p = new JsonArray();
        for (Gear q : a.bag) g.add(q.pack());
        for (String q : a.pocket) p.add(new JsonPrimitive(q));
        boolean empty = a.bag.isEmpty() && a.pocket.isEmpty();
        for (Hero h : heroes.values()) if (h.loot == a) {
            out.send(h.id, "loot", empty ? o() : o("name", a.name, "gear", g, "items", p));
            if (empty) h.loot = null;
        }
        dirty = true;
    }

    private void takeFrom(Hero h, String what) {
        Actor a = h.loot;
        if (a == null || h.actor == null || !actors.contains(a) && !caches.containsValue(a) || a.dist(h.actor) > 4) {
            shut(h);
            return;
        }
        for (Gear g : new ArrayList<>(a.bag)) if ((what.equals("all") || what.equals("g" + g.id)) && take(h, g)) a.bag.remove(g);
        for (String i : new ArrayList<>(a.pocket)) if (what.equals("all") || what.equals(i)) {
            a.pocket.remove(i);
            give(h, i);
            if (!what.equals("all")) break;
        }
        showLoot(a);
    }

    /** Hiding places that have been opened, with what is left in them. */
    private final Map<String, Actor> caches = new java.util.HashMap<>();
    /** Who has tried his hand at which of them, and in what turn of the night: one try for each hero until the next turn. */
    final Map<String, Integer> tries = new java.util.HashMap<>();

    /** The richer the later in the night, the older the blood of the party and the harder the place is to find. */
    private void cache(Hero h, Scene.Thing t) {
        Actor box = caches.get(t.id);
        JsonObject o = Story.ROOT.getAsJsonObject("caches");
        int tier = t.id.charAt(t.id.length() - 1) - '1';
        boolean dear = o.getAsJsonArray("dear")
            .toString()
            .contains('"' + scene.name + '"');
        if (dear) tier = Math.min(2, tier + 1);
        if (box == null) {
            if (tier > 0) {
                Integer tried = tries.get(h.id + t.id);
                if (tried != null && tried == turn) {
                    note(h, "Вы уже пробовали. Этой ночью руки больше не слушаются.");
                    return;
                }
                tries.put(h.id + t.id, turn);
                Roll r = roll(h, h.name, "Вскрыть тайник: Смекалка", h.stat(3), tier);
                anim(h.actor, "use");
                if (r.beast && beast(h)) return;
                if (!r.won) {
                    boolean awful = r.ok == 0;
                    note(h, awful ? "Щелчок. Лезвие на пружине бьёт из темноты." : "Щелчок. Игла вошла в палец раньше, чем тайник поддался.");
                    hurt(h, awful ? Math.max(5, h.actor.max / 3) : 2);
                    return;
                }
            }
            int level = 0;
            for (Hero q : heroes.values()) level += q.level;
            level = Math.round(level / (float) Math.max(1, heroes.size()));
            int luck = tier * 2 + level + turn / 3 + (dear ? 2 : 0);
            box = new Actor();
            box.name = t.label;
            box.x = t.x;
            box.z = t.z;
            if (tier > 0 || rnd.nextInt(3) > 0) box.bag.add(Gear.find(rnd, luck, tier == 2 && rnd.nextInt(dear ? 2 : 4) == 0));
            if (tier == 2) box.bag.add(Gear.find(rnd, luck, false));
            JsonArray l = o.getAsJsonArray("items")
                .get(tier)
                .getAsJsonArray();
            for (int i = 0; i < 1 + (tier + level / 3) / 2; i++) box.pocket.add(l.get(rnd.nextInt(l.size()))
                .getAsString());
            caches.put(t.id, box);
            used.add(t.id);
            things();
            log(h.name + " находит тайник.");
        }
        anim(h.actor, "use");
        openLoot(h, box);
    }

    private void shut(Hero h) {
        if (h.loot == null) return;
        h.loot = null;
        out.send(h.id, "loot", o());
    }

    /** Containers get something else every evening. */
    private void deal(String place) {
        if (!dealt.add(place)) return;
        List<String> pool = new ArrayList<>();
        for (JsonElement e : Story.ROOT.getAsJsonObject("loot")
            .getAsJsonArray(place)) pool.add(e.getAsString());
        Collections.shuffle(pool, rnd);
        for (Scene.Thing t : scene.things) if (t.id.startsWith("s_")) {
            String s = pool.isEmpty() ? "loot_empty" : pool.remove(0);
            used.remove("n:" + s);
            loot.put(t.id, s);
        }
    }

    // ---------------------------------------------------------------- what a won fight is good for

    private void reward(Fight f) {
        List<Actor> dead = f.took(false);
        List<Hero> who = new ArrayList<>();
        for (Actor a : f.took(true)) if (heroes.containsValue(a.hero)) who.add(a.hero);
        if (dead.isEmpty() || who.isEmpty()) return;
        int xp = 0;
        int full = 0;
        for (Actor a : dead) {
            boolean boss = a.magic.contains(" ");
            xp += a.summoned ? 0 : 1 + a.worth / 3 + (a.gun ? 1 : 0) + (boss ? 5 : 0);
            if (a.down && !(a.bag.isEmpty() && a.pocket.isEmpty())) full++;
        }
        boolean hush = masq > 0 && rnd.nextInt(5) < 2;
        if (hush) masq--;
        for (Hero h : who) {
            h.xp += xp;
            boolean up = false;
            while (h.xp >= h.need()) {
                h.xp -= h.need();
                h.level++;
                h.points++;
                h.growAt = ticks + 90;
                up = true;
            }
            boolean fed = h.hunger > 3; // what was spilled is not wasted
            if (fed) hunger(h, -1);
            out.send(h.id, "spoils", o("fed", fed, "xp", xp, "level", h.level, "up", up, "bodies", full, "hush", hush));
        }
        log("Победа! Опыт крови +" + xp + (hush ? ", следы заметены: Маскарад -1." : "."));
        dirty = true;
    }

    private void grow(Hero h, String what) {
        if (h == null || h.points <= 0) return;
        h.points--;
        int s = STAT_IDS.indexOf(what);
        if (s >= 0) h.extra[s]++;
        else if (PROF.contains(what)) h.prof[PROF.indexOf(what)]++;
        else if (what.equals("hp")) h.vigor += 5;
        else if (h.learns(what)) h.arts.add(what);
        else {
            h.hunger = 1;
            h.cool.clear();
        }
        Actor a = h.actor;
        if (a != null) {
            a.str = h.stat(0);
            a.dex = h.stat(1);
            a.cha = h.stat(2);
            a.wit = h.stat(3);
            int was = a.max;
            a.max = h.max();
            if (!a.down) a.hp = what.equals("rest") ? a.max : Math.min(a.max, a.hp + a.max - was);
            h.hp = a.hp;
            fx("k", "disc", "id", a.id, "clan", h.clan);
        } else h.hp = h.max();
        String got = s >= 0 ? Hero.STAT_NAMES[s] + " +1." : PROF.contains(what) ? Story.str(Story.list("prof")
            .get(PROF.indexOf(what))
            .getAsJsonObject(), "n") + " +1." : what.equals("hp") ? "Здоровье +5." : h.arts.contains(what) ? Story.str(Story.obj("moves", what), "n") + ". " + Story.str(Story.obj("moves", what), "d") : "Голод 1, раны закрыты, Дисциплина готова.";
        note(h, "Кровь крепнет. " + got);
        dirty = true;
    }

    private void clearScene() {
        fight = null;
        for (Hero h : heroes.values()) {
            close(h);
            h.leaving = false;
            h.auspex = false;
            h.pendingId = null;
            h.loot = null;
            if (h.actor != null && (h.actor.down || h.hp < h.max() / 2)) hunger(h, 1);
            h.actor = null;
            h.hp = h.max();
            h.buffs.clear();
            h.cool.clear();
        }
        String from = scene.name;
        actors.clear();
        later.clear();
        scene = null;
        leaveAt = -1;
        phase = TABLE;
        phaseTicks = 0;
        dirty = true;
        lastActors = "";
        all("scene", o("name", "elysium", "from", from));
    }

    private void backToTable() {
        if (!ending.isEmpty()) return; // the last words are already on their way
        if (wombTurn > 0) {
            leaveWomb();
            return;
        }
        String from = scene.name;
        clearScene();
        boolean empty = !flags.contains("key_" + from), wiped = flags.remove("wiped");
        gmLine(wiped ? "wiped" : flags.contains("cold") && empty ? "cold" : empty && OPEN.contains(from) ? "empty" : "after_" + from);
        if (from.equals("clinic") && !flags.contains("patron_known")) {
            flags.add("patron_known");
            run("clue:patron", null);
        }
        if (from.equals("clinic")) gm("{reveal}");
        verdict();
        advance();
    }

    private void travel(String place) {
        if (turn == 1) turn(2);
        if (place.equals("roof")) turn(ROOF);
        visited.add(place);
        track("p:" + place);
        leaks = 0;
        watch.clear();
        passed.clear();
        ward = null;
        phase = SCENE;
        phaseTicks = sceneTicks = 0;
        scene = new Scene(place, seed ^ place.hashCode());
        opened.clear();
        revealed.clear();
        actors.clear();
        lastActors = "";
        int i = 0;
        for (Hero h : heroes.values()) {
            Actor a = spawn(null, Story.str(o("m", Hero.CLANS[h.clan]), "m"), h.name, 0, 0, 0);
            float[] p = free(scene.spawnX + (i % 3 - 1) * 1.2, scene.spawnZ + i / 3 * 1.2, a);
            a.x = p[0];
            a.z = p[1];
            a.side = Actor.HERO;
            a.human = false;
            a.hero = h;
            a.str = h.stat(0);
            a.dex = h.stat(1);
            a.cha = h.stat(2);
            a.wit = h.stat(3);
            a.hp = h.hp = Math.max(1, h.hp);
            a.max = h.max();
            h.actor = a;
            guns(h);
            h.leaving = h.bled = false;
            h.crave = h.stood = 0;
            if (turn > 2 && h.hunger < 4) rouse(h); // every waking costs blood
            sync(h);
            i++;
        }
        int variant = place.equals("club") ? npcRoll[0] : place.equals("forest") ? npcRoll[1] : npcRoll[2];
        for (Scene.Thing t : scene.things) {
            if (!t.kind.equals("npc")) continue;
            // "rnd1_x" exists only in the first variant of the evening
            if (t.id.startsWith("rnd") && t.id.charAt(3) - '0' != variant) continue;
            if (used.contains("gone:" + t.id)) continue;
            Actor a = spawn(t.id, t.model, t.label, t.x, t.z, t.rot);
            JsonObject c = Story.obj("cast", t.id);
            if (c != null) {
                stats(a, Story.str(c, "s"));
                a.group = Story.str(c, "group");
                if (c.has("starve")) a.starve = c.get("starve")
                    .getAsInt();
                if (!a.group.isEmpty() || Story.obj("boss", t.model) != null) harden(a, t.model);
            }
            if (t.id.equals("rescued") && !sparedNames.isEmpty()) { // the very one who was let go
                a.model = sparedNames.get(0)
                    .split("\\|")[0];
                a.name = sparedNames.get(0)
                    .split("\\|")[1];
            }
            keep(a);
        }
        int party = heroes.size();
        boolean quiet = flags.contains("plan_stealth");
        Map<String, List<Scene.Foe>> posts = new LinkedHashMap<>();
        List<Scene.Foe> here = new ArrayList<>();
        for (Scene.Foe f : scene.foes) {
            if (mission != null && f.type.equals("boss")) continue;
            if (f.group.startsWith("rnd") && f.group.charAt(3) - '0' != variant || f.group.equals("extra") && quiet) continue;
            if (f.type.equals("boss")) here.add(f);
            else posts.computeIfAbsent(f.group.equals("extra") ? "guards" : f.group, k -> new ArrayList<>())
                .add(f);
        }
        // half of the posts and one or two more against one vampire, a fifth more for everybody who comes with him
        for (Map.Entry<String, List<Scene.Foe>> e : posts.entrySet()) {
            List<Scene.Foe> l = e.getValue();
            int base = 0;
            for (Scene.Foe f : l) if (!f.group.equals("extra")) base++;
            if (!e.getKey()
                .startsWith("rnd")) base = (base + 1) / 2;
            if (mission != null && mission.has("thin")) base = Math.max(1, base / 2);
            double crowd = crowd() * (mission != null || place.equals("roof") ? LAST : 1);
            int n = Math.max(1, (int) Math.min(9, (base + (quiet ? 0.5 : 1) * MORE) * crowd + rnd.nextFloat()));
            for (int k = 0; k < n; k++) here.add(l.get(k % l.size()));
        }
        for (Scene.Foe f : here) {
            String type = f.type.equals("patron") ? patron : f.type.equals("boss") ? patron + "_boss" : f.type;
            if (mission != null) type = mission.has("friends") && f.group.equals("west") ? Story.str(mission, "friends") : sent(f.type);
            boolean far = rnd.nextBoolean(); // on either end of the round
            float[] q = free(far ? f.px : f.x, far ? f.pz : f.z, null);
            Actor a = foe(type, f.group.equals("extra") ? "guards" : f.group, q[0], q[1], f.rot);
            a.patrolX = far ? f.x : f.px;
            a.patrolZ = far ? f.z : f.pz;
        }
        List<Actor> dry = new ArrayList<>();
        for (Actor a : actors) if (a.side == Actor.ENEMY && Arrays.asList("anarch", "hound", "archon", "anarch_boss").contains(a.kind)) dry.add(a);
        if (!dry.isEmpty() && rnd.nextInt(5) < 2) dry.get(rnd.nextInt(dry.size())).starve = 30; // one of them has not fed for days
        if (mission != null) lastHour();
        if (place.equals("roof")) roofTrail();
        if (place.equals("morgue")) shades();
        deal(place);
        crowd(place);
        if (mission != null || place.equals("womb") || place.equals("morgue")) twist = "";
        else if (place.equals("refuge")) twist = "back";
        else surprise(place, party);
        all("scene", o("name", place, "from", "elysium", "seed", seed ^ place.hashCode()));
        things();
        JsonObject p = Story.obj("places", place);
        if (flags.contains("bara_gift") && !flags.contains("dead_kira") && !place.equals("womb") && mission == null) meetKira();
        if (place.equals("roof") && flags.contains("bara_gift")) gmLine("roof_gift");
        else gm(Story.str(mission != null ? mission : p, "enter"));
        dirty = true;
    }

    // ---------------------------------------------------------------- the place of the one by the barrel

    /** What waits, just as it was left, while the party is somewhere that is nowhere. */
    private static final class Held {

        Scene scene;
        List<Actor> actors;
        List<Later> later;
        final Map<Hero, double[]> at = new java.util.HashMap<>();
        Set<String> opened, revealed;
        String twist;
        int since, ticks, wombTurn, wombLeft;
    }

    private Held held;
    /** The heroes can only watch. */
    boolean staged;

    /** The ember burns through the place where it is pressed. */
    private void hearth(Hero h) {
        if (scene == null || fight != null || !ending.isEmpty() || falling || staged || held != null || mission != null || scene.name.equals("roof") || leaveAt == Integer.MAX_VALUE) {
            note(h, "Уголь лежит в ладони и молчит.");
            return;
        }
        h.items.remove("ember");
        staged = true;
        for (Hero q : heroes.values()) {
            close(q);
            q.pendingId = null;
            if (q.actor != null) q.actor.path.clear();
        }
        log(h.name + " сжимает уголь. Всё вокруг становится дымом.");
        anim(h.actor, "cast");
        fx("k", "power", "id", h.actor.id, "to", -1, "s", "cloud", "c", 0x301808, "big", true);
        later(45, this::descend);
    }

    private void descend() {
        Held q = new Held();
        q.scene = scene;
        q.actors = new ArrayList<>(actors);
        q.later = new ArrayList<>(later);
        q.opened = new java.util.LinkedHashSet<>(opened);
        q.revealed = new java.util.LinkedHashSet<>(revealed);
        q.twist = twist;
        q.since = sceneTicks;
        q.ticks = ticks;
        q.wombTurn = wombTurn;
        q.wombLeft = wombLeft;
        held = q;
        later.clear();
        actors.clear();
        opened.clear();
        revealed.clear();
        twist = "";
        wombTurn = 0;
        leaveAt = -1;
        staged = false;
        track("p:hearth");
        scene = new Scene("hearth", seed);
        int i = 0;
        for (Hero h : heroes.values()) if (h.actor != null) {
            Actor a = h.actor;
            q.at.put(h, new double[] { a.x, a.z });
            h.leaving = false;
            if (a.down) stand(h, 3);
            float[] p = free(scene.spawnX + (i % 4 - 1.5) * 1.3, scene.spawnZ + i / 4 * 1.3, null);
            a.x = p[0];
            a.z = p[1];
            a.yaw = 180;
            actors.add(a);
            i++;
        }
        for (Scene.Thing t : scene.things) if (t.kind.equals("npc")) {
            Actor a = spawn(t.id, t.model, t.label, t.x, t.z, t.rot);
            stats(a, Story.str(Story.obj("cast", t.id), "s"));
            harden(a, t.model);
            a.sitting = a.still = true;
        }
        later(20 * 90, () -> { // he does not wait for ever
            if (held == null || staged || fight != null) return;
            Actor b = keyed("barrelman");
            for (Hero h : heroes.values()) if (b != null && !b.down && h.actor != null && !h.actor.down) {
                close(h);
                speak(b, "Насмотрелись. Теперь садитесь.");
                hostile(b);
                startFight(b, h.actor, b.group);
                return;
            }
        });
        lastActors = "";
        all("scene", o("name", "hearth", "from", "elysium", "seed", seed));
        things();
        gm(Story.str(Story.obj("places", "hearth"), "enter"));
        dirty = true;
    }

    private Actor keyed(String key) {
        for (Actor a : actors) if (key.equals(a.key)) return a;
        return null;
    }

    private void speak(Actor a, String t) {
        all("say", o("who", a.name, "actor", a.id, "narrator", false, "t", t));
    }

    private void stand(Hero h, int part) {
        Actor a = h.actor;
        a.down = a.beast = false;
        a.hp = h.hp = Math.max(a.hp, Math.max(1, h.max() / part));
        sync(h);
    }

    /** He cannot die. But he can be interrupted. */
    private void finale() {
        staged = true;
        Actor b = keyed("barrelman");
        actors.removeIf(a -> a.hero == null && a != b);
        List<Hero> up = new ArrayList<>();
        for (Hero h : heroes.values()) if (h.actor != null) {
            close(h);
            h.actor.path.clear();
            if (!h.actor.down) up.add(h);
        }
        if (b == null || up.isEmpty()) {
            later(1, () -> ascend(null));
            return;
        }
        Hero pal = up.get(rnd.nextInt(up.size()));
        later(70, () -> {
            b.down = false;
            b.hp = b.max;
            b.side = Actor.NEUTRAL;
            b.face(pal.actor.x, pal.actor.z);
            anim(b, "cast");
            fx("k", "power", "id", b.id, "to", -1, "s", "rise", "c", 0xff7010, "big", true);
            speak(b, "Вы не можете убить меня. Моя сила вам неизвестна.");
        });
        later(170, () -> {
            speak(b, "Вы станете отличными экспонатами в моей коллекции.");
            anim(b, "slam");
            for (Hero h : up) if (h.actor != null) {
                fx("k", "power", "id", b.id, "to", h.actor.id, "s", "chains", "c", 0x604838);
                anim(h.actor, "hit");
            }
        });
        later(250, () -> {
            double a = Math.toRadians(b.yaw);
            Actor q = spawn("barabul", "barabul", "Бщграрбар Барабуль", b.x - Math.sin(a) * 5, b.z - Math.cos(a) * 5, b.yaw);
            q.still = q.sneak = true;
            log("За спиной у чёрного человека кто-то есть. Такой же чёрный.");
        });
        for (int k = 0; k <= 25; k++) { // he comes up from behind, a little aside
            double far = 5 - k * 0.148, side = k * 0.02;
            later(262 + k * 2, () -> {
                Actor q = keyed("barabul");
                double a = Math.toRadians(b.yaw);
                if (q == null) return;
                q.x = b.x - Math.sin(a) * far + Math.cos(a) * side;
                q.z = b.z - Math.cos(a) * far - Math.sin(a) * side;
                q.yaw = b.yaw;
            });
        }
        later(318, () -> {
            Actor q = keyed("barabul");
            if (q == null) return;
            q.sneak = false;
            speak(q, "Людвик Вайзер. Пришло время расторгнуть наш договор.");
        });
        later(400, () -> {
            Actor q = keyed("barabul");
            if (q != null) anim(q, "snap");
        });
        later(412, () -> {
            fx("k", "sound", "s", "click");
            fx("k", "sound", "s", "heart");
            b.down = b.bleeding = true;
            anim(b, "die");
            log("Щелчок пальцев. Чёрный человек падает, и из него течёт кровь. Обычная, красная.");
        });
        later(475, () -> speak(b, "Это кровь. Откуда у меня кровь?"));
        later(540, () -> {
            Actor q = keyed("barabul");
            if (q == null) return;
            anim(q, "leap");
            q.x = b.x;
            q.z = b.z;
            speak(q, "Я всегда входил в сломанных людей. Теперь войду в тебя. В последний раз.");
        });
        later(554, () -> {
            actors.removeIf(a -> "barabul".equals(a.key));
            fx("k", "power", "id", b.id, "to", -1, "s", "cloud", "c", 0x18181c, "big", true);
            fx("k", "sound", "s", "disc");
            log("Бщграрбар входит в него, как в распахнутую дверь.");
        });
        later(600, () -> speak(b, "Где кончусь я, там кончишься и ты."));
        later(660, () -> {
            Actor q = spawn("barabul", "barabul", "Бщграрбар Барабуль", b.x, b.z, b.yaw);
            q.still = true;
            b.down = false;
            q.rising = b.rising = true;
            fx("k", "sound", "s", "whoosh");
            log("Их поднимает с земли, как лежали, и закручивает. Всё выше, туда, где должно быть небо.");
        });
        later(720, () -> {
            Actor q = keyed("barabul");
            if (q != null) speak(q, "Знаю, Людвик. Они того стоят.");
        });
        later(766, () -> fx("k", "sound", "s", "thunder"));
        later(812, () -> {
            actors.removeIf(a -> a.hero == null);
            log("Они рассыпаются на сотни чёрных пылинок. В чужом небе одной звездой больше.");
        });
        later(900, () -> ascend(heroes.containsValue(pal) ? pal : heroes.isEmpty() ? null : heroes.values()
            .iterator()
            .next()));
    }

    /** Back to the very step from which they were taken; whoever has a friend finds a present. */
    private void ascend(Hero pal) {
        Held q = held;
        if (q == null || !ending.isEmpty()) return;
        held = null;
        staged = false;
        fight = null;
        leaveAt = -1;
        scene = q.scene;
        actors.clear();
        later.clear();
        opened.clear();
        opened.addAll(q.opened);
        revealed.clear();
        revealed.addAll(q.revealed);
        twist = q.twist;
        sceneTicks = q.since;
        wombTurn = q.wombTurn;
        wombLeft = q.wombLeft;
        for (Actor a : q.actors) if (a.hero == null) actors.add(a);
        for (Later l : q.later) {
            l.at += ticks - q.ticks;
            later.add(l);
        }
        for (Hero h : heroes.values()) if (h.actor != null) {
            double[] p = q.at.get(h);
            float[] f = p == null ? free(scene.spawnX, scene.spawnZ, null) : new float[] { (float) p[0], (float) p[1] };
            h.actor.x = f[0];
            h.actor.z = f[1];
            h.actor.path.clear();
            actors.add(h.actor);
            close(h);
            stand(h, pal == null ? 4 : 1);
            h.growAt = Math.max(h.growAt, ticks + 120);
            if (pal == null) hunger(h, 1);
        }
        lastActors = "";
        all("scene", o("name", scene.name, "from", "elysium", "seed", seed ^ scene.name.hashCode()));
        things();
        gmLine(pal == null ? "hearth_lost" : "hearth_won");
        if (pal != null) {
            flags.add("bara_gift");
            flags.add("flash_taken");
            if (wombTurn > 0) { // nobody keeps the walls any more
                flags.add("key_womb");
                wombLeft = WOMB;
                log("Без хозяина стены обмякают. Зев на севере открыт.");
            }
            give(pal, "flash");
            give(pal, "barnote");
            log(pal.name + " находит в кармане флешку. Ту самую. И сложенный вчетверо листок.");
        }
        dirty = true;
    }

    /** The one for whom the note is sits somewhere on the way. */
    private void meetKira() {
        if (keyed("kira") != null) return;
        float[] best = null;
        for (int k = 0; k < 400 && best == null; k++) {
            float x = 1 + rnd.nextFloat() * (scene.w - 2), z = 1 + rnd.nextFloat() * (scene.d - 2);
            if (!scene.walkable(x, z)) continue;
            double near = k < 200 ? 8 : 4;
            boolean ok = Math.hypot(x - scene.spawnX, z - scene.spawnZ) > (k < 300 ? 5 : 2.5);
            for (Actor a : actors) ok &= a.dist(x, z) > (a.side == Actor.ENEMY ? near : 2);
            if (!ok) continue;
            List<float[]> p = scene.path(scene.spawnX, scene.spawnZ, x, z);
            if (p.isEmpty() || Math.hypot(p.get(p.size() - 1)[0] - x, p.get(p.size() - 1)[1] - z) > 1) continue;
            double way = 0, px = scene.spawnX, pz = scene.spawnZ;
            for (float[] f : p) {
                way += Math.hypot(f[0] - px, f[1] - pz);
                px = f[0];
                pz = f[1];
            }
            if (way < (k < 300 ? 22 : 60)) best = new float[] { x, z };
        }
        if (best == null) best = free(scene.spawnX, scene.spawnZ, null);
        Actor a = spawn("kira", "kira", "Кира Калимари", best[0], best[1], rnd.nextInt(360));
        stats(a, Story.str(Story.obj("cast", "kira"), "s"));
        a.still = true;
    }

    /** The living remember mercy, the dead remember everything. */
    private void roofTrail() {
        List<Actor> l = new ArrayList<>();
        for (Actor a : actors) if (a.side == Actor.ENEMY && a.damage < 2) l.add(a);
        Collections.shuffle(l, rnd);
        int half = l.size() / 2;
        if (flags.contains("friends")) {
            for (int i = 0; i < half; i++) {
                l.get(i).side = Actor.NEUTRAL;
                l.get(i).group = "";
                l.get(i).key = "friend";
            }
            later(120, () -> log("Кто-то из охраны узнаёт вас и опускает оружие."));
        } else if (flags.contains("aurora_free")) {
            for (int i = 0; i < half; i++) actors.remove(l.get(i));
            later(120, () -> log("Узник камеры 7 пришёл первым. Часть охраны сидит у стены и считает: тик, так."));
        } else if (flags.contains("dead_army")) {
            for (int i = 0; i < half; i++) actors.remove(l.get(i));
            later(120, () -> log("Мертвецы пришли раньше вас. Половины охраны уже нет."));
        }
        if (flags.contains("hint_ticket")) {
            l.removeIf(a -> a.side != Actor.ENEMY || !actors.contains(a));
            for (int i = 0; i < Math.min(l.size() - 1, 1 + heroes.size() / 3); i++) actors.remove(l.get(i));
            later(160, () -> log("5:40, смена охраны. Записка на билете не солгала: часть постов пуста."));
        }
        if (path().equals("blood")) for (Actor a : actors) if (a.side == Actor.ENEMY) a.scared = 2;
    }

    /** Those whom the party has killed stand up in the morgue under their own names. */
    private void shades() {
        double[][] at = { { 18, 10 }, { 24, 10 }, { 30, 10 }, { 18, 18 }, { 24, 18 }, { 30, 18 } };
        int n = Math.min(at.length, Math.max(3, Math.min(deadNames.size(), 1 + heroes.size())));
        List<String> l = new ArrayList<>(deadNames);
        Collections.shuffle(l, rnd);
        for (int i = 0; i < n; i++) {
            String[] w = i < l.size() ? l.get(i)
                .split("\\|") : new String[] { "guard", "Неизвестный" };
            Actor a = spawn("shade", w[0], w[1] + ", мёртвый", at[i][0], at[i][1], 0);
            stats(a, "6 3 2 2 2 0 1 undead");
            harden(a, "");
            a.group = "shades";
            a.still = true;
        }
    }

    private Actor foe(String type, String group, double x, double z, double rot) {
        if (type.equals("patron")) type = patron;
        JsonObject c = Story.obj("foes", type);
        Actor a = spawn(group + "_" + nextId, Story.str(c, "model"), Story.str(c, "name"), x, z, rot);
        stats(a, Story.str(c, "s"));
        a.kind = type;
        arm(a, c);
        a.side = Actor.ENEMY;
        a.group = group;
        return a;
    }

    /** "hp str dex cha wit armor damage [gun] [undead]" */
    private static void stats(Actor a, String s) {
        String[] p = s.split(" ");
        a.hp = a.max = Integer.parseInt(p[0]);
        a.str = Integer.parseInt(p[1]);
        a.dex = Integer.parseInt(p[2]);
        a.cha = Integer.parseInt(p[3]);
        a.wit = Integer.parseInt(p[4]);
        a.armor = Integer.parseInt(p[5]);
        a.damage = Integer.parseInt(p[6]);
        a.gun = s.contains("gun");
        a.human = !s.contains("undead");
    }

    private Actor spawn(String key, String model, String name, double x, double z, double rot) {
        Actor a = new Actor();
        a.id = nextId++;
        a.key = key;
        a.model = model;
        a.name = name;
        a.x = a.homeX = a.patrolX = x;
        a.z = a.homeZ = a.patrolZ = z;
        a.yaw = rot;
        actors.add(a);
        return a;
    }

    /** Nearest place where nobody stands. */
    float[] free(double x, double z, Actor me) {
        for (double r = 0; r < 5; r += 0.5) for (int k = 0; k < (r == 0 ? 1 : 12); k++) {
            double a = k * Math.PI / 6, px = x + Math.sin(a) * r, pz = z + Math.cos(a) * r;
            if (!scene.walkable(px, pz)) continue;
            boolean ok = true;
            for (Actor q : actors) if (q != me && !q.down && q.dist(px, pz) < 0.7) ok = false;
            if (ok) return new float[] { (float) px, (float) pz };
        }
        return new float[] { (float) x, (float) z };
    }

    private void things() {
        if (scene == null) return;
        for (Hero h : heroes.values()) {
            JsonArray a = new JsonArray();
            for (Scene.Thing t : scene.things) if (!t.kind.equals("npc") && visible(t, h)) a.add(new JsonPrimitive(t.id));
            JsonArray op = new JsonArray(), us = new JsonArray();
            for (String s : opened) op.add(new JsonPrimitive(s));
            for (String s : used) us.add(new JsonPrimitive(s));
            out.send(h.id, "things", o("on", a, "open", op, "used", us));
        }
    }

    private boolean visible(Scene.Thing t, Hero h) {
        if (t.kind.equals("trap")) return !used.contains(t.id) && (h.auspex || revealed.contains(t.id) || h.actor != null && h.actor.claws);
        if (t.id.equals("womb_fold")) return false; // looks like any other wall
        if (t.kind.equals("stash")) return h.auspex || revealed.contains(t.id);
        if (t.model.equals("watcher")) return !used.contains(t.id);
        JsonObject o = Story.obj("things", t.id);
        return o == null || is(Story.str(o, "if"), h);
    }

    void open(String door) {
        if (scene == null || !opened.add(door)) return;
        scene.open(door);
        fx("k", "sound", "s", "door");
        things();
    }

    void hostile(Actor a) {
        if (a.side == Actor.NEUTRAL && "watch".equals(a.key) && !a.group.isEmpty()) {
            watch.computeIfAbsent(a.group, k -> new int[2])[1] = 9;
            watch.get(a.group)[0] = 0;
            for (Actor q : actors) if (q.group.equals(a.group) && !q.down && q.hero == null) q.side = Actor.ENEMY;
            return;
        }
        if (a.side == Actor.NEUTRAL) {
            a.side = Actor.ENEMY;
            a.sitting = false;
            if (a.group.isEmpty()) a.group = a.key;
        }
    }

    void startFight(Actor by, Actor target, String group) {
        if (scene == null || ending.length() > 0) return;
        if (fight == null) {
            Fight f = new Fight(this);
            if (f.gather(by, target, group)) {
                fight = f;
                fight.begin();
                if (held != null) for (Hero h : heroes.values()) if (h.actor != null && !h.actor.down) fight.add(h.actor); // nobody stands aside there
            }
        } else {
            if (target != null) fight.add(target);
            fight.add(by);
            for (Actor a : actors) if (a.side == Actor.ENEMY && !a.group.isEmpty() && a.group.equals(group)) fight.add(a);
        }
        dirty = true;
    }

    void fightOver(boolean won) {
        Fight f = fight;
        fight = null;
        dirty = true;
        for (Hero h : heroes.values()) if (h.buffs.remove("omen") != null | h.buffs.remove("quick") != null) sync(h);
        fx("k", "fightend", "won", won);
        for (Actor a : new ArrayList<>(actors)) if (a.beast && !a.down) calm(a);
        for (Hero h : heroes.values()) {
            h.bled = false;
            if (won && h.actor != null && h.actor.down) log(h.name + " в торпоре. Подойдите и поделитесь кровью.");
        }
        if (won) for (Hero h : heroes.values()) if (h.actor != null && !h.actor.down && h.actor.hp < h.actor.max) { // the night is long: a breath between the fights
            h.actor.hp = h.hp = Math.min(h.actor.max, h.actor.hp + Math.max(1, (int) Math.round(h.actor.max * REST * (mission != null || wombTurn > 0 || scene.name.equals("roof") ? 2 : 1))));
        }
        if (won && f != null) reward(f);
        if (won) for (Hero h : heroes.values()) if (h.items.contains("flash")) openFlash(h);
        if (won && scene != null && scene.name.equals("roof")) for (Actor a : actors) if ("marcus".equals(a.key) && a.side == Actor.ENEMY && !a.down) a.side = Actor.NEUTRAL;
    }

    /** The night is about one small thing: as soon as it is in the hands of the party, nobody has a reason to fight on. */
    private void prize() {
        Actor m = null;
        for (Actor a : actors) if ("marcus".equals(a.key)) m = a;
        if (m != null && m.down && !flags.contains("flash_taken")) {
            Hero near = null;
            for (Hero h : heroes.values()) if (h.actor != null && !h.actor.down && (near == null || h.actor.dist(m) < near.actor.dist(m))) near = h;
            if (near != null) {
                used.add("n:marcus_body");
                run("flag:flash_taken item:flash", near);
                log(near.name + " снимает флешку с тела Маркуса.");
            }
        }
        if (fight == null || !settled()) return;
        for (Hero h : heroes.values()) if (h.items.contains("flash")) {
            fight.retreat("Флешка у котерии. Охране больше нечего здесь защищать, она уходит.");
            return;
        }
    }

    private void wipe() {
        log("Котерия повержена.");
        if (held != null) {
            staged = true;
            fight = null;
            later(60, () -> ascend(null));
            return;
        }
        if (wombTurn > 0) {
            finish("caul");
            return;
        }
        if (mission != null) {
            conclude("fallen");
            return;
        }
        if (scene != null && scene.name.equals("roof")) {
            finish("ashes");
            return;
        }
        flags.add("wiped");
        masq(1);
        for (Hero h : heroes.values()) h.hunger = Math.max(h.hunger, 3);
        fight = null;
        later(60, () -> { if (phase.equals(SCENE)) backToTable(); });
        leaveAt = Integer.MAX_VALUE;
    }

    /** With the present in the pocket nobody has to decide before Marcus has been seen. */
    private boolean settled() {
        return !flags.contains("bara_gift") || flags.contains("marcus_met") || flags.contains("dead_marcus");
    }

    /** The holder of the flash drive decides the fate of the city. */
    void openFlash(Hero h) {
        if (phase.equals(SCENE) && scene.name.equals("roof") && settled()) later(30, () -> { if (fight == null && heroes.containsKey(h.id) && h.node == null && h.items.contains("flash") && ending.isEmpty()) talk(h, null, "flash"); });
    }

    void finish(String id) {
        if (!ending.isEmpty() || !wish.isEmpty() && mission == null && !id.equals("collapse")) return;
        if (mission == null && masq < MASQ && scene != null && scene.name.equals("roof") && Story.ROOT.getAsJsonObject("after")
            .has(id) && !(flags.contains("dead_marcus") && Story.ROOT.getAsJsonObject("after")
                .getAsJsonObject(id)
                .has("escort"))) last(id);
        else conclude(id);
    }

    private void conclude(String id) {
        if (!ending.isEmpty()) return;
        String from = scene == null ? "roof" : scene.name;
        if (masq >= MASQ && !Arrays.asList("ashes", "caul", "late", "nefandi", "birth", "friend", "fallen", "orphan")
            .contains(id)) id = "collapse";
        wombTurn = 0;
        if (id.equals("prince")) id = patron.equals("elders") && clues.size() >= 4 ? "throne" : "camarilla";
        ending = id;
        for (Hero h : heroes.values()) close(h);
        fight = null;
        leaveAt = -1;
        String e = id;
        later(70, () -> {
            boolean marcus = flags.contains("dead_marcus");
            for (Hero h : heroes.values()) if (h.secret.equals("save") && !marcus && !Arrays.asList("ashes", "collapse", "caul", "late", "nefandi", "birth", "fallen", "orphan")
                .contains(e)) secret(h);
            else if (h.secret.equals("steal") && e.equals("betrayal") && h.items.contains("flash")) secret(h);
            phase = END;
            turn = TURNS;
            for (Hero h : heroes.values()) h.actor = null;
            actors.clear();
            scene = null;
            JsonObject d = Story.obj("endings", e);
            JsonArray ep = new JsonArray();
            for (Hero h : heroes.values()) ep.add(new JsonPrimitive(fill(Story.str(Story.ROOT.getAsJsonObject("epilogue"), h.secret.isEmpty() ? h.level >= 4 ? "veteran" : h.hunger >= 4 ? "hungry" : Hero.CLANS[h.clan] : h.secretDone ? "secret_done" : "secret_failed"), h)));
            for (String k : new String[] { "dead_midwife", "womb_out", "dead_army", "friends", "shades_free", "dead_marcus", "dead_rocks", "dead_broker", "evidence_burned", "hermit_friend", "scout_friend", "photo_free", "liza_photo", "orsini_ok", "pavilion_reel", "aurora_free", "diablerie", "elder_chained", "bara_gift", "innocent" }) if (flags.contains(k)) ep.add(new JsonPrimitive(Story.str(Story.ROOT.getAsJsonObject("epilogue"), k)));
            all("scene", o("name", "elysium", "from", from, "dawn", true));
            all("end", o("id", e, "title", Story.str(d, "title"), "t", fill(Story.str(d, "t"), null), "epilogue", ep, "patron", fill("{name}", null), "masq", masq, "clues", clues.size(), "path", path(), "kills", kills, "spared", spared));
            gm(Story.str(d, "t"));
            over = ticks + 20 * 90;
            dirty = true;
        });
        dirty = true;
    }

    // ---------------------------------------------------------------- dialogue

    void close(Hero h) {
        if (h.node == null) return;
        h.node = null;
        h.partner = null;
        out.send(h.id, "dlg", o());
    }

    void talk(Hero h, Actor with, String id) {
        JsonObject n = Story.node(id);
        if (n == null) throw new IllegalStateException("No node " + id);
        if (n.has("once") && used.contains("n:" + id)) {
            n = o("t", Story.str(n, "once"));
        } else {
            used.add("n:" + id);
            String fx = Story.str(n, "fx");
            h.node = id;
            h.partner = with;
            run(fx, h);
            if (phase.equals(END) || !ending.isEmpty() || h.actor != null && h.actor.down) {
                close(h);
                return;
            }
        }
        h.node = id;
        h.partner = with;
        if (with != null && h.actor != null && !with.down) {
            with.path.clear();
            with.face(h.actor.x, h.actor.z);
            h.actor.face(with.x, with.z);
        }
        if (Story.str(n, "fx").contains("fight:") && !n.has("once")) {
            // no time to read: the words are heard while the fight begins
            all("say", o("who", with == null ? "" : with.name, "actor", with == null ? -1 : with.id, "narrator", with == null, "t", fill(Story.str(n, "t"), h)));
            close(h);
            return;
        }
        String who = n.has("who") ? fill(Story.str(n, "who"), h) : with != null && !with.down ? with.name : "";
        String text = fill(Story.str(n, "t"), h);
        JsonArray opts = new JsonArray(), icons = new JsonArray();
        List<Integer> map = new ArrayList<>();
        if (n.has("o")) {
            int i = 0;
            for (JsonElement e : n.getAsJsonArray("o")) {
                JsonObject q = e.getAsJsonObject();
                if (is(Story.str(q, "if"), h)) {
                    String cond = Story.str(q, "if");
                    String tag = cond.contains("clan:ventrue") ? "[Доминирование] " : cond.contains("auspex") || cond.contains("clan:malk") ? "[Прорицание] " : cond.contains("clan:brujah") ? "[Бруха] " : cond.contains("clan:gangrel") ? "[Гангрел] " : "";
                    opts.add(new JsonPrimitive(tag + fill(Story.str(q, "t"), h)));
                    icons.add(new JsonPrimitive(Story.str(q, "icon")));
                    map.add(i);
                }
                i++;
            }
        }
        if (opts.size() == 0) {
            opts.add(new JsonPrimitive("Закончить"));
            map.add(-1);
        }
        h.options = new int[map.size()];
        for (int i = 0; i < h.options.length; i++) h.options[i] = map.get(i);
        out.send(h.id, "dlg", o("who", who, "t", text, "o", opts, "ic", icons, "actor", with == null ? -1 : with.id, "talk", with != null && !with.down));
        // the others hear the conversation when they are near
        if (with != null && !with.down && h.actor != null) for (Hero q : heroes.values()) if (q != h && q.actor != null && q.actor.dist(with) < 9) out.send(q.id, "say", o("who", with.name, "actor", with.id, "t", text));
    }

    private void choose(Hero h, int n) {
        if (h.node == null || n < 0 || n >= h.options.length) return;
        int i = h.options[n];
        Actor with = h.partner;
        if (i < 0) {
            close(h);
            return;
        }
        JsonObject q = Story.node(h.node)
            .getAsJsonArray("o")
            .get(i)
            .getAsJsonObject();
        if (!is(Story.str(q, "if"), h)) return;
        String go = Story.str(q, "go");
        if (Story.str(q, "if")
            .contains("disc") && h.disc()) {
            pay(h, 0);
            if (h.actor != null) anim(h.actor, "cast");
        }
        String test = Story.str(q, "test");
        String before = h.node;
        if (!test.isEmpty()) {
            int s = STAT_IDS.indexOf(test.split(" ")[0]);
            int bonus = (s == 2 && scene != null && scene.name.equals("roof") && flags.contains("plan_talk") ? 2 : 0) - (s == 2 && with != null ? Math.min(3, h.stain) : 0);
            Roll r = roll(h, h.name, Hero.STAT_NAMES[s], h.stat(s) + bonus, Integer.parseInt(test.split(" ")[1]));
            if (r.beast && beast(h) && (fight != null || !before.equals("flash"))) {
                close(h);
                return;
            }
            go = Story.str(q, r.won ? "ok" : "no");
            run(Story.str(q, r.won ? "okfx" : "nofx"), h);
        }
        run(Story.str(q, "fx"), h);
        if (!ending.isEmpty() || h.actor != null && h.actor.down) {
            close(h);
            return;
        }
        if (go.isEmpty() || fight != null) close(h);
        else talk(h, with, go);
    }

    // ---------------------------------------------------------------- commands

    public void act(UUID who, JsonObject m) {
        Hero h = heroes.get(who);
        if (h == null) return;
        h.away = false;
        String a = Story.str(m, "a");
        boolean fights = fight != null && h.actor != null && fight.has(h.actor);
        if (staged && !a.equals("chat") && !a.equals("home")) return;
        switch (a) {
            case "create": {
                if (!phase.equals(CREATE)) return;
                String n = Story.str(m, "name")
                    .replaceAll("[^\\p{L}\\p{N} '\\-]", "")
                    .trim();
                if (n.length() > 16) n = n.substring(0, 16)
                    .trim();
                if (!n.isEmpty()) h.name = n;
                h.clan = Math.max(-1, Math.min(3, m.get("clan")
                    .getAsInt()));
                if (m.has("q")) {
                    JsonArray q = m.getAsJsonArray("q");
                    h.answers = new int[Math.min(8, q.size())];
                    for (int i = 0; i < h.answers.length; i++) h.answers[i] = q.get(i)
                        .getAsInt();
                }
                h.ready = h.clan >= 0 && m.has("ready") && m.get("ready")
                    .getAsBoolean();
                dirty = true;
                return;
            }
            case "vote":
                if (voteKind != null) {
                    int n = m.get("n")
                        .getAsInt();
                    if (n >= 0 && n < voteOptions.size()) h.vote = n;
                    dirty = true;
                }
                return;
            case "ask": {
                if (!phase.equals(TABLE) && !phase.equals(CREATE)) return;
                for (JsonElement e : Story.list("ask")) {
                    JsonObject q = e.getAsJsonObject();
                    if (Story.str(q, "id")
                        .equals(Story.str(m, "q")) && is(Story.str(q, "if"), h)) {
                        h.seen.add(Story.str(q, "id"));
                        gm(Story.str(q, "a"));
                    }
                }
                return;
            }
            case "chat": {
                String t = Story.str(m, "t")
                    .trim();
                if (t.length() > 120) t = t.substring(0, 120);
                if (!t.isEmpty()) all("chat", o("who", h.name, "t", t, "actor", h.actor == null ? -1 : h.actor.id, "hero", h.index));
                return;
            }
            case "inspect": { // a mark on a thing that lies in the pocket
                String it = Story.str(m, "item");
                JsonObject v = Story.obj("hints", it);
                if (v == null || !h.items.contains(it) || !flags.add("hint_" + it)) return;
                log(h.name + " рассматривает вещь. " + fill(Story.str(v, "t"), h));
                fx("k", "sound", "s", "clue");
                dirty = true;
                return;
            }
            case "equip":
            case "unequip":
                if (fights) break;
                equip(h, m.get("u")
                    .getAsInt(), a.equals("equip"), m.has("at") ? m.get("at")
                        .getAsInt() : -1);
                return;
            case "grip":
                if (fights) break;
                grip(h, m.get("u")
                    .getAsInt(), m.get("both")
                        .getAsBoolean());
                return;
            case "drop": {
                Gear g = h.gear(m.get("u")
                    .getAsInt());
                if (g == null || fights) return;
                if (h.wears(g)) h.worn[h.where(g)] = null;
                h.bag.remove(g);
                Actor near = h.loot;
                if (near != null) {
                    near.bag.add(g);
                    showLoot(near);
                }
                refresh(h);
                return;
            }
            case "take":
                takeFrom(h, Story.str(m, "n"));
                return;
            case "shut":
                shut(h);
                return;
            case "give": {
                String it = Story.str(m, "item");
                Gear gift = it.matches("g\\d+") ? h.gear(Integer.parseInt(it.substring(1))) : null;
                if (gift != null) {
                    for (Hero q : heroes.values()) if (q != h && q.index == m.get("to")
                        .getAsInt() && !fights && (h.actor == null || q.actor == null || h.actor.dist(q.actor) < 4) && take(q, gift)) {
                            if (h.wears(gift)) h.worn[h.where(gift)] = null;
                            h.bag.remove(gift);
                            refresh(h);
                            break;
                        }
                    return;
                }
                int to = m.get("to")
                    .getAsInt();
                for (Hero q : heroes.values()) if (q != h && q.index == to && !it.equals("flash") && (h.actor == null || q.actor == null || h.actor.dist(q.actor) < 4) && h.items.remove(it)) {
                    q.items.add(it);
                    guns(h);
                    guns(q);
                    note(q, h.name + " передаёт: " + Story.item(it));
                    dirty = true;
                    break;
                }
                return;
            }
            case "choose":
                choose(h, m.get("n")
                    .getAsInt());
                return;
            case "close":
                if (h.node != null && h.node.startsWith("grow")) h.growAt = ticks + 20 * 60;
                if (h.node != null && !h.node.equals("flash")) close(h);
                return;
            case "home":
                if (phase.equals(END)) {
                    h.leaving = true;
                    dirty = true;
                }
                return;
            default:
        }
        if (!phase.equals(SCENE) || h.actor == null || h.actor.down || !ending.isEmpty()) return;
        if (fight != null && fight.has(h.actor)) {
            fight.act(h, a, m);
            return;
        }
        if (h.node != null) return;
        switch (a) {
            case "move": {
                h.pendingId = null;
                go(h.actor, m.get("x")
                    .getAsDouble(), m.get("z")
                        .getAsDouble());
                return;
            }
            case "sneak":
                h.actor.sneak = !h.actor.sneak;
                return;
            case "skill":
                skill(h, m);
                return;
            case "surge":
                surge(h);
                return;
            case "mend":
                if (noMend(h) == null) mend(h);
                else note(h, noMend(h));
                return;
            case "raise":
                if (actor(m, "to") != null) with2(h, "#" + actor(m, "to").id, "raise");
                return;
            case "bite":
            case "mercy":
            case "attack": {
                Actor to = actor(m, "to");
                if (to == null || to.hero != null || to.down) return;
                if (a.equals("bite")) with2(h, "#" + to.id, "feed");
                else if (a.equals("attack")) with2(h, "#" + to.id, "attack");
                return;
            }
            case "cast":
                cast(h, m);
                return;
            case "item":
                if (Story.str(m, "item")
                    .equals("molotov")) opener(h, actor(m, "to"), 12, "item", m);
                else item(h, Story.str(m, "item"));
                return;
            case "do": { // do act on a thing or an actor
                h.pendingId = Story.str(m, "id");
                h.pendingAct = Story.str(m, "act");
                approach(h);
                return;
            }
            default:
        }
    }

    void guns(Hero h) {
        if (h.actor == null) return;
        Gear m = h.melee(), g = h.ranged();
        h.actor.gun = g != null;
        h.actor.shot = g == null ? 1 : g.power() + (h.master(0) ? 1 : 0);
        h.actor.armor = h.bonus("armor");
        for (Gear q : h.worn) if (q != null) h.actor.armor += q.armor;
        h.actor.damage = (h.clan == 0 ? 2 : 1) + (m == null ? 0 : m.power()) + (h.master(2) && (m == null || Gear.skill(m.base) == 2) ? 1 : 0);
    }

    void go(Actor a, double x, double z) {
        a.path.clear();
        a.path.addAll(scene.path(a.x, a.z, x, z));
    }

    Actor actor(int id) {
        for (Actor a : actors) if (a.id == id) return a;
        return null;
    }

    Actor actor(JsonObject m, String k) {
        return m.has(k) ? actor(m.get(k)
            .getAsInt()) : null;
    }

    Actor byRef(String ref) {
        return ref.startsWith("#") ? actor(Integer.parseInt(ref.substring(1))) : null;
    }

    private void with2(Hero h, String id, String act) {
        h.pendingId = id;
        h.pendingAct = act;
        approach(h);
    }

    private void approach(Hero h) {
        Actor me = h.actor, a = byRef(h.pendingId);
        Scene.Thing t = a == null ? scene.thing(h.pendingId) : null;
        if (a == null && (t == null || !visible(t, h))) {
            h.pendingId = null;
            return;
        }
        double x = a != null ? a.x : t.x, z = a != null ? a.z : t.z;
        boolean shoot = h.pendingAct.equals("attack") && me.gun && me.dist(x, z) < 11 && scene.sees(me.x, me.z, x, z);
        double reach = shoot ? 11 : t != null ? scene.name.equals("roof") ? 2.6 : 2.4 : h.pendingAct.equals("talk") && scene.sees(me.x, me.z, x, z) ? 3.2 : 1.8;
        boolean wall = a != null && !shoot && h.pendingAct.equals("attack") && !scene.open(me.x, me.z, x, z);
        if (me.dist(x, z) > reach || wall) {
            if (me.path.isEmpty() || a != null && ticks % 10 == 0) {
                go(me, x, z);
                if (me.path.isEmpty() && wall || me.path.isEmpty() || Math.hypot(me.path.peekLast()[0] - x, me.path.peekLast()[1] - z) > reach + (a == null ? 0.3 : 1.2)) {
                    me.path.clear();
                    note(h, "Туда не добраться.");
                    h.pendingId = null;
                }
            }
            return;
        }
        me.path.clear();
        me.face(x, z);
        String act = h.pendingAct;
        h.pendingId = null;
        if (a != null) with(h, a, act);
        else use(h, t, act);
    }

    private void with(Hero h, Actor a, String act) {
        JsonObject c = cast(a);
        switch (act) {
            case "attack":
                if (a.hero != null || a.down) return;
                ambush(h, a);
                return;
            case "raise":
                if (a.hero != null && a.down) raise(h, a);
                return;
            case "look":
                note(h, c != null && c.has("look") ? fill(Story.str(c, "look"), h) : a.down ? "Не дышит." : a.human ? "Смертный. Сердце бьётся слишком быстро." : "Мертвец, как и ты.");
                return;
            case "talk":
                if (a.down || a.side == Actor.ENEMY || a.hero != null) return;
                for (Hero q : heroes.values()) if (q.partner == a) {
                    note(h, a.name + " сейчас говорит с " + q.name + ".");
                    return;
                }
                if (a.panic) {
                    a.path.clear();
                    talk(h, a, "witness");
                    return;
                }
                if ("watch".equals(a.key) && a.group.isEmpty()) {
                    note(h, "Ему уже не до разговоров.");
                    return;
                }
                if ("watch".equals(a.key)) {
                    talk(h, a, passed.contains(a.group) ? "watch_pass" : "watch");
                    return;
                }
                if (a == ward) {
                    talk(h, a, "marcus_run");
                    return;
                }
                if ("prince".equals(a.key) && mission != null) {
                    talk(h, a, flags.contains("path_clear") ? "prince_last" : "prince_wait");
                    return;
                }
                if (a.key != null && a.key.startsWith("civ")) {
                    talk(h, a, "civ" + a.id % 12);
                    return;
                }
                if ("kira".equals(a.key) && flags.contains("bara_gift")) {
                    talk(h, a, used.contains("n:kira_told") ? "kira_wait" : "kira_friend");
                    return;
                }
                if ("marcus".equals(a.key) && flags.contains("bara_gift") && !flags.contains("marcus_met")) {
                    talk(h, a, "marcus_gift");
                    return;
                }
                if (c != null && Story.node(Story.str(c, "talk") + "_" + path()) != null && !used.contains("n:" + Story.str(c, "talk") + "_" + path())) talk(h, a, Story.str(c, "talk") + "_" + path());
                else if (c != null && c.has("talk")) talk(h, a, used.contains("n:" + Story.str(c, "talk")) && c.has("again") ? Story.str(c, "again") : Story.str(c, "talk"));
                else note(h, "Ему нечего тебе сказать.");
                return;
            case "away":
                order(h, a);
                return;
            case "hide":
                if (!a.down || a.hero != null || !a.human || Story.node(a.key + "_body") != null) return;
                anim(h.actor, "use");
                actors.remove(a);
                note(h, "Тела больше нет. Никто его не найдёт.");
                dirty = true;
                return;
            case "search":
                if (!a.down) return;
                if (Story.node(a.key + "_body") != null && !used.contains("n:" + a.key + "_body")) talk(h, a, a.key + "_body");
                else openLoot(h, a);
                return;
            case "feed":
                if (a.down && a.human && a.hero == null && !a.model.equals("deer")) { // the blood is still warm
                    if (!used.add("drained:" + a.id)) {
                        note(h, "Здесь уже пусто.");
                        return;
                    }
                    anim(h.actor, "feed");
                    hunger(h, -1);
                    seen(h.actor, "клыки", 9);
                    note(h, "Кровь ещё тёплая. Голод -1.");
                    return;
                }
                if (!a.human || a.down || a.side == Actor.HERO || "marcus".equals(a.key)) return;
                anim(h.actor, "feed");
                if (a.model.equals("deer")) {
                    a.down = true;
                    anim(a, "die");
                    hunger(h, -2);
                    note(h, "Тёплая звериная кровь. Голод отступает.");
                    return;
                }
                if (a.side == Actor.ENEMY) {
                    ambush(h, a);
                    return;
                }
                if (!used.add("fed:" + a.key)) {
                    note(h, "Ещё глоток его убьёт.");
                    return;
                }
                a.panic = false;
                Roll r = roll(h, h.name, "Охота: Харизма", h.stat(2) + 1, 1);
                hunger(h, -2);
                seen(h.actor, "клыки", 9);
                if (r.won) note(h, "Поцелуй стирает ему память. Голод отступает.");
                else {
                    note(h, "Он вырывается с криком.");
                    a.panic = true;
                    a.still = false;
                }
                return;
            default:
        }
    }

    /** An attack out of the free roaming: a hidden attacker strikes before the initiative is thrown. */
    private void ambush(Hero h, Actor a) {
        boolean hidden = h.actor.sneak;
        boolean mortal = a.side == Actor.NEUTRAL && !"watch".equals(a.key) && a.human && !a.model.equals("deer");
        hostile(a);
        if (mortal && wombTurn == 0) masq(1);
        if (hidden) {
            log(h.name + " бьёт из засады!");
            Fight.strike(this, h.actor, a, 3 + h.prof[3], 1, false, h.actor.gun && h.actor.dist(a) > 2 ? "shoot" : h.actor.claws ? "claw" : "attack");
        }
        h.actor.sneak = false;
        startFight(h.actor, a.down ? null : a, a.group);
    }

    void use(Hero h, Scene.Thing t, String act) {
        JsonObject c = Story.obj("things", t.id);
        if (act.equals("look")) {
            note(h, t.kind.equals("cache") ? Story.ROOT.getAsJsonObject("caches")
                .getAsJsonArray("look")
                .get(t.id.charAt(t.id.length() - 1) - '1')
                .getAsString() : c != null && c.has("look") ? fill(Story.str(c, "look"), h) : t.label + ".");
            return;
        }
        if (t.kind.equals("cache")) {
            if (caught(h)) return;
            cache(h, t);
            return;
        }
        if (t.kind.equals("exit")) {
            if (fight != null) {
                note(h, "Не сейчас: идёт бой.");
                return;
            }
            if (mission != null) {
                note(h, t.id.equals(Story.str(mission, "to")) ? "Рано. Дорога ещё не свободна." : "Назад дороги нет.");
                return;
            }
            if (!h.leaving && !flags.contains("key_" + scene.name) && !scene.name.equals("womb") && !flags.contains("cold")) {
                talk(h, null, "leave_empty");
                return;
            }
            h.leaving = !h.leaving;
            if (h.leaving) log(h.name + " готов уходить.");
            dirty = true;
            return;
        }
        if (t.kind.equals("door")) {
            if (opened.contains(t.id)) return;
            String lock = c == null ? "" : Story.str(c, "lock");
            if (lock.isEmpty() || h.items.contains("keycard") && !act.equals("break")) {
                open(t.id);
                return;
            }
            boolean force = act.equals("break");
            if (!force && !act.equals("pick")) {
                note(h, "Заперто. Можно взломать, выбить или найти ключ-карту.");
                return;
            }
            if (caught(h)) return;
            Roll r = roll(h, h.name, force ? "Выбить дверь: Сила" : "Взлом: Смекалка", h.stat(force ? 0 : 3) + (used.contains("try:" + t.id) ? 2 : 0), Integer.parseInt(lock));
            used.add("try:" + t.id);
            anim(h.actor, force ? "attack" : "use");
            if (force) {
                fx("k", "sound", "s", "bang");
                for (Actor q : actors) if (q.side == Actor.ENEMY && !q.down && q.dist(h.actor) < 9 && fight == null) go(q, h.actor.x, h.actor.z);
            }
            if (r.beast && beast(h)) return;
            if (r.won) open(t.id);
            else note(h, force ? "Дверь трещит, но держится." : "Замок не поддаётся. Ещё раз будет легче.");
            return;
        }
        if (t.kind.equals("trap")) {
            Roll r = roll(h, h.name, "Обезвредить: Ловкость", h.stat(1), 1);
            used.add(t.id);
            if (r.won) note(h, "Капкан обезврежен.");
            else hurt(h, 2);
            things();
            return;
        }
        String node = loot.containsKey(t.id) ? loot.get(t.id) : c == null ? "" : Story.str(c, "use");
        if (loot.containsKey(t.id) && used.contains(t.id)) {
            note(h, "Здесь уже искали.");
            return;
        }
        h.thing = t.id;
        if (node.isEmpty()) {
            note(h, "Пусто.");
            return;
        }
        anim(h.actor, "use");
        used.add(t.id);
        things();
        talk(h, null, node);
        guns(h);
    }

    // ---------------------------------------------------------------- powers of the blood

    static JsonObject power(int clan, int i) {
        return Story.list("powers")
            .get(clan)
            .getAsJsonArray()
            .get(i)
            .getAsJsonObject();
    }

    private static final String[] POWER = { "disc", "skill" };

    /** Whether the blood answers now; says why when it does not. */
    boolean able(Hero h, int i) {
        int left = h.left(POWER[i]);
        if (left > 0) note(h, "«" + Story.str(power(h.clan, i), "n") + "» вернётся через ходов: " + left + ".");
        else if (h.hunger >= 5) note(h, "Голод 5: Кровь не слушается. Сначала поешь.");
        return left == 0 && h.hunger < 5;
    }

    void pay(Hero h, int i) {
        h.rest(POWER[i], power(h.clan, i).get("cd")
            .getAsInt());
        rouse(h);
        dirty = true;
    }

    /** The Rouse check: one die, six and more costs nothing. */
    void rouse(Hero h) {
        int d = 1 + rnd.nextInt(10);
        if (d >= 6) return;
        hunger(h, 1);
        note(h, "Проверка Пробуждения: " + d + ". Голод растёт.");
    }

    void surge(Hero h) {
        if (h.has("surge")) return;
        if (h.hunger >= 5) {
            note(h, "Голод 5: Кровь не слушается. Сначала поешь.");
            return;
        }
        h.buff("surge", 3);
        rouse(h);
        fx("k", "disc", "id", h.actor.id, "clan", h.clan, "to", -1);
        note(h, "Прилив Крови: следующая проверка +2 кубика.");
        dirty = true;
    }

    /** What works on a hero shows on his actor. */
    void sync(Hero h) {
        Actor a = h.actor;
        dirty = true;
        boolean was = h.auspex;
        h.auspex = h.has("auspex");
        if (a == null) return;
        a.guard = (a.beast ? 2 : 0) + (h.has("guard") ? 2 : 0) + (h.has("tough") ? 2 : 0) + (h.has("mist") ? 6 : 0);
        a.hidden = h.has("hidden");
        boolean claws = h.has("claws") || h.has("wolf") || a.beast;
        if (was != h.auspex || a.claws != claws) {
            a.claws = claws;
            things();
        }
    }

    /** Moves on oneself; the same in a fight and outside of it. */
    void self(Hero h, String id) {
        switch (id) {
            case "aim":
                h.buff("aim", 1);
                break;
            case "brace":
            case "parry":
                h.buff("guard", 1);
                break;
            case "vanish":
                h.buff("hidden", 1);
                if (fight == null || !fight.has(h.actor)) h.actor.sneak = true;
                break;
            case "tumble":
            case "second":
                h.buff("haste", 1);
                break;
            case "gift":
                damage(h.actor, -5, null);
                rouse(h);
                break;
            case "calm":
                hunger(h, -1);
                break;
            case "focus":
                h.buff("will", 3);
                break;
            case "prowess":
                h.buff("might", 3);
                break;
            case "omen":
                h.buff("omen", 3);
                break;
            case "unseen":
                h.buff("hidden", 1);
                if (fight == null || !fight.has(h.actor)) h.actor.sneak = true;
                break;
            case "wolf":
                h.buff("wolf", 4);
                seen(h.actor, "зверя", 10);
                break;
            case "mist":
                h.buff("mist", 2);
                break;
            case "flesh":
                h.buff("tough", 3);
                break;
            case "defy":
                h.buff("defy", 3);
                break;
            case "feast":
                damage(h.actor, -(h.actor.max + 1) / 2, null);
                break;
            case "rage":
                h.buff("might", 2);
                break;
            case "nova":
                for (Actor q : new ArrayList<>(actors)) if (q.side == Actor.ENEMY && !q.down && q.dist(h.actor) < 3.5 && scene.open(h.actor.x, h.actor.z, q.x, q.z)) wound(q, 4 + h.level / 3, true, h.actor);
                break;
            case "cloak":
                for (Hero q : heroes.values()) if (q.actor != null && !q.actor.down && q.actor.dist(h.actor) < 6) {
                    q.buff("hidden", 2);
                    if (fight == null || !fight.has(q.actor)) q.actor.sneak = true;
                    sync(q);
                }
                break;
            default:
                throw new IllegalArgumentException(id);
        }
        sync(h);
    }

    /** What one vampire can do for another. Says why not, or null. */
    String aid(Hero h, String id, Actor to) {
        JsonObject v = Story.obj("moves", id);
        int r = v.get("r")
            .getAsInt();
        if (to == null && v.has("self")) to = h.actor;
        if (to == null || to.hero == null || to.down || to == h.actor && !v.has("self")) return "Выберите союзника: щёлкните его или его портрет.";
        if (h.actor.dist(to) > r + 0.1) return "Союзник должен быть не дальше " + r + " шагов.";
        if (r < 4 && to != h.actor && !scene.open(h.actor.x, h.actor.z, to.x, to.z)) return "Между вами преграда.";
        Hero t = to.hero;
        switch (id) {
            case "quicken":
                t.buff("quick", 2);
                t.buff("haste", 2);
                break;
            case "senses":
                t.buff("aim", 2);
                t.buff("omen", 2);
                break;
            case "quell":
                t.buff("quell", 5);
                to.mad = false;
                to.scared = 0;
                t.buffs.remove("crack");
                t.buffs.remove("beastly");
                break;
            case "endure":
                t.buff("tough", 3);
                break;
            case "share":
                damage(to, -5, null);
                hunger(t, -1);
                hunger(h, 1);
                break;
            default:
                throw new IllegalArgumentException(id);
        }
        if (to != h.actor) {
            h.actor.face(to.x, to.z);
            log(h.name + " и " + t.name + ": " + Story.str(v, "n") + ".");
            note(t, h.name + " помогает вам: " + Story.str(v, "n") + ".");
        }
        sync(t);
        return null;
    }

    /** A learned discipline costs blood as the inborn ones do; those of the first step are free. */
    boolean thirsts(Hero h, JsonObject v) {
        if (!v.has("art") && !v.has("blood") || h.hunger < 5) return false;
        note(h, "Голод 5: Кровь не слушается. Сначала поешь.");
        return true;
    }

    void toll(Hero h, String id, JsonObject v, Actor to) {
        if (v.has("blood")) hunger(h, v.get("blood")
            .getAsInt());
        else if (v.has("art") && v.get("lv")
            .getAsInt() > 1) rouse(h);
        String[] f = Story.str(v, "fx")
            .split(" ");
        if (f.length > 1) fx("k", "power", "id", h.actor.id, "to", to == null || to == h.actor ? -1 : to.id, "s", f[0], "c", Integer.parseInt(f[1], 16));
    }

    /** A blow out of the free roaming: the fight begins, and whoever began it goes first. */
    private void opener(Hero h, Actor to, double range, String a, JsonObject m) {
        Actor me = h.actor;
        if (to == null || to.down || to.hero != null || to == me) {
            note(h, "Выбери цель.");
            return;
        }
        if (me.dist(to) > range + 0.1 || !scene.sees(me.x, me.z, to.x, to.z)) {
            note(h, range <= 2 ? "Подойди к цели вплотную." : "Нужна цель на виду не дальше " + (int) range + " шагов.");
            return;
        }
        me.path.clear();
        h.pendingId = null;
        if (to.side == Actor.NEUTRAL && to.human && !to.model.equals("deer") && wombTurn == 0) masq(1);
        hostile(to);
        startFight(me, to, to.group);
        if (fight == null || !fight.has(me)) return;
        fight.first(me);
        fight.act(h, a, m);
    }

    /** Somebody who has seen too much loses the last hour. */
    private boolean forget(Hero h, Actor to, double range, String label, int need) {
        if (to == null || to.down || to.side != Actor.NEUTRAL || !to.human || h.actor.dist(to) > range || !scene.sees(h.actor.x, h.actor.z, to.x, to.z)) return false;
        h.actor.face(to.x, to.z);
        Roll r = roll(h, h.name, label, h.stat(label.contains("Смекалка") ? 3 : 2) + h.prof[4], need);
        if (r.beast && beast(h)) return true;
        if (!r.won) {
            note(h, to.name + " пятится, но помнит всё.");
            return true;
        }
        if (to.panic) flags.add("hushed");
        to.panic = to.flee = false;
        to.path.clear();
        to.rest = 100;
        log(to.name + " моргает и не помнит последнего часа.");
        return true;
    }

    private void glow(Hero h, Actor to) {
        anim(h.actor, "cast");
        fx("k", "disc", "id", h.actor.id, "clan", h.clan, "to", to == null ? -1 : to.id);
    }

    private void skill(Hero h, JsonObject m) {
        int i = m.get("i")
            .getAsInt();
        Actor to = actor(m, "to");
        if (i < 0 || i > 1 || !able(h, i)) return;
        boolean foe = to != null && !to.down && to.side == Actor.ENEMY;
        switch (h.clan * 2 + i) {
            case 0:
                h.buff("haste", 2);
                seen(h.actor, "смазанный силуэт", 10);
                break;
            case 1:
                if (to != null) {
                    opener(h, to, 2, "skill", m);
                    return;
                }
                h.buff("might", 3);
                break;
            case 2:
                h.buff("auspex", 10);
                note(h, "Туман расступается. Скрытое шепчет тебе.");
                break;
            case 3:
                if (foe) {
                    opener(h, to, 9, "skill", m);
                    return;
                }
                if (!forget(h, to, 9, "Помешательство: Смекалка", 2)) {
                    note(h, "Нужен враг или смертный на виду, до девяти шагов.");
                    return;
                }
                break;
            case 4:
                h.buff("claws", 10);
                note(h, "Кости ломаются и срастаются иначе. Когти и глаза зверя.");
                seen(h.actor, "когти", 10);
                break;
            case 5:
                h.buff("tough", 3);
                break;
            case 6:
                if (to == null || !to.human || to.side == Actor.HERO || to.down || to.dist(h.actor) > 9) {
                    note(h, "Нужен смертный рядом, который смотрит тебе в глаза.");
                    return;
                }
                to.skip = 2;
                to.rest = 20 * 60;
                to.path.clear();
                h.actor.face(to.x, to.z);
                if (to.panic) {
                    to.panic = to.flee = false;
                    flags.add("hushed");
                }
                log(h.name + " приказывает: «Замри». " + to.name + " повинуется.");
                break;
            default:
                h.buff("awe", 3);
        }
        glow(h, to);
        pay(h, i);
        sync(h);
    }

    /** Moves of the style and of the things outside of a fight. */
    private void cast(Hero h, JsonObject m) {
        String id = Story.str(m, "id");
        JsonObject v = Story.obj("moves", id);
        if (v == null || !h.moves()
            .contains(id)) return;
        if (h.left(id) > 0) {
            note(h, "Будет готово через минут: " + h.left(id) + ".");
            return;
        }
        if (thirsts(h, v)) return;
        int range = v.get("r")
            .getAsInt();
        Actor to = actor(m, "to");
        if (v.has("ally") || id.equals("cloak")) {
            String no = null;
            if (id.equals("cloak")) self(h, id);
            else no = aid(h, id, to);
            if (no != null) {
                note(h, no);
                return;
            }
            h.rest(id, v.get("cd")
                .getAsInt());
            anim(h.actor, "cast");
            toll(h, id, v, to);
            dirty = true;
            return;
        }
        if (range == 0 && Story.str(v, "c")
            .equals("a")) { // around oneself
            for (Actor q : actors) if (q.side == Actor.ENEMY && !q.down && q.dist(h.actor) < 2.5) to = q;
            if (to == null) {
                note(h, "Рядом нет врагов.");
                return;
            }
            range = 2;
        }
        if (range > 0) {
            boolean mind = id.equals("fright") || id.equals("hex") || id.equals("mesmer") || id.equals("entrance");
            if (!mind || to != null && to.side == Actor.ENEMY) {
                opener(h, to, range, "cast", m);
                return;
            }
            if (!forget(h, to, range, id.equals("hex") || id.equals("mesmer") ? "Внушение: Смекалка" : "Внушение: Харизма", 1)) {
                note(h, "Нужен враг или смертный на виду, до " + range + " шагов.");
                return;
            }
        } else self(h, id);
        h.rest(id, v.get("cd")
            .getAsInt());
        if (v.has("fx")) {
            anim(h.actor, "cast");
            toll(h, id, v, to);
        } else glow(h, to);
        dirty = true;
    }

    void item(Hero h, String it) {
        if (!h.items.contains(it)) return;
        if (it.equals("blood") || it.equals("vitae")) {
            boolean old = it.equals("vitae");
            h.items.remove(it);
            hunger(h, old ? -4 : h.clan == 3 ? -1 : -2);
            damage(h.actor, old ? -h.max() : -3, null);
            anim(h.actor, "feed");
        } else if (it.equals("dossier")) {
            h.items.remove(it);
            masq(-2);
            log(h.name + " сжигает досье охотника. Маскарад -2.");
        } else if (it.equals("ember")) hearth(h);
        else note(h, Story.str(Story.obj("items", it), "d"));
        dirty = true;
    }

    // ---------------------------------------------------------------- tick

    public void tick() {
        ticks++;
        phaseTicks++;
        if (masq >= MASQ && ending.isEmpty() && !phase.equals(CREATE) && !phase.equals(END)) { // the secret is out, there is nothing left to save
            log("Маскарад пал. Теперь о вас знают все.");
            finish("collapse");
        }
        if (ticks % 10 == 0) marks();
        for (int i = 0; i < later.size(); i++) if (later.get(i).at <= ticks) {
            Runnable r = later.remove(i--).what;
            r.run();
        }
        if (phase.equals(CREATE)) {
            boolean all = !heroes.isEmpty();
            for (Hero h : heroes.values()) all &= h.ready;
            if (all || phaseTicks > 20 * 180) begin();
        } else if (phase.equals(TABLE)) {
            if (voteKind != null && !heroes.isEmpty()) {
                int[] n = new int[voteOptions.size()];
                int sum = 0;
                for (Hero h : heroes.values()) if (h.vote >= 0) {
                    n[h.vote]++;
                    sum++;
                }
                if (sum * 2 > heroes.size() && voteEnd > ticks + 20 * 20) {
                    voteEnd = ticks + 20 * 20;
                    dirty = true;
                }
                if (sum == heroes.size() && voteEnd > ticks + 30) voteEnd = ticks + 30;
                if (ticks >= voteEnd) {
                    int best = 0, ties = 0;
                    for (int i = 0; i < n.length; i++) if (n[i] > n[best]) best = i;
                    for (int i = 0; i < n.length; i++) if (n[i] == n[best] && rnd.nextInt(++ties) == 0) best = i;
                    voted(best);
                }
            }
        } else if (phase.equals(SCENE)) sceneTick();
        else if (phase.equals(END)) {
            boolean all = true;
            for (Hero h : heroes.values()) all &= h.leaving;
            if (all && over > ticks) over = ticks;
        }
        for (Hero h : heroes.values()) if (h.loot != null && (h.actor == null || h.actor.dist(h.loot) > 4 || fight != null && fight.has(h.actor))) shut(h);
        if (phase.equals(SCENE) && ticks % 2 == 0 && !blind) {
            JsonArray a = new JsonArray();
            for (Actor q : actors) a.add(q.pack());
            String s = a.toString();
            if (!s.equals(lastActors)) {
                lastActors = s;
                all("actors", o("l", a));
            }
        }
        if (dirty || ticks % 40 == 0) {
            dirty = false;
            for (Hero h : new ArrayList<>(heroes.values())) out.send(h.id, "state", state(h));
        }
    }

    private void marks() {
        for (String m : MARKS) {
            if (marked.contains(m)) continue;
            String v = m.substring(m.indexOf(':') + 1);
            boolean yes;
            switch (m.charAt(0)) {
                case 'f':
                    yes = flags.contains(v);
                    break;
                case 'c':
                    yes = clues.contains(v);
                    break;
                case 'n':
                    yes = used.contains(m);
                    break;
                case 'h':
                    yes = flags.contains("hunt_inq") || flags.contains("hunt_arch") || flags.contains("hunt_tech");
                    break;
                default:
                    yes = m.startsWith("end:") ? v.equals(ending) : m.startsWith("e:") || used.contains(m) ? used.contains(m) : m.equals("p:table") && !phase.equals(CREATE);
            }
            if (yes && marked.add(m)) all("mark", o("id", m));
        }
    }

    private void sceneTick() {
        sceneTicks++;
        if (leaveAt == Integer.MAX_VALUE || staged) return;
        int up = 0, leaving = 0;
        for (Hero h : heroes.values()) if (h.actor != null && !h.actor.down) {
            up++;
            if (h.leaving) leaving++;
        }
        if (up == 0 && !heroes.isEmpty() && ending.isEmpty()) {
            wipe();
            return;
        }
        if (held != null && fight == null && flags.contains("dead_barrelman")) {
            finale();
            return;
        }
        if (ticks % 20 == 0 && scene.name.equals("roof")) prize();
        if (ticks % 10 == 0 && mission != null && ending.isEmpty()) lastTick();
        if (fight == null && ending.isEmpty()) {
            if (ticks % 10 == 0) patience();
            if (ticks % 20 == 7) bodies();
        }
        if (ticks % 4 == 0) mirage();
        if (fight != null) fight.tick();
        if (scene == null || !ending.isEmpty()) return;
        if (wombTurn > 0) wombTick();
        if (scene == null || !ending.isEmpty()) return;
        if (fight == null && ticks % 20 == 0) {
            for (Hero h : heroes.values()) if (h.points > 0 && h.node == null && ticks > h.growAt && h.actor != null && !h.actor.down && (!h.items.contains("flash") || !scene.name.equals("roof"))) talk(h, null, "grow");
            // whoever holds the flash drive has to decide; asked again and again until he does
            if (scene.name.equals("roof") && settled()) for (Hero h : heroes.values()) if (h.items.contains("flash") && h.node == null && h.actor != null) {
                if (h.actor.down) for (Hero q : heroes.values()) if (q.actor != null && !q.actor.down) {
                    h.items.remove("flash");
                    q.items.add("flash");
                    log(q.name + " поднимает флешку.");
                    break;
                }
                if (!h.actor.down) talk(h, null, "flash");
                break;
            }
            if (!twist.isEmpty() && flags.contains("key_" + scene.name)) {
                int n = 1 + heroes.size() / 2 + (twist.equals("quiet") ? 1 : 0);
                twist = "";
                later(20 * (6 + rnd.nextInt(20)), () -> { if (fight == null) raid(n, "", "Это была приманка. Выход отрезают!", 9); });
            }
        }
        for (Hero h : new ArrayList<>(heroes.values())) {
            Actor a = h.actor;
            if (a == null || a.down || fight != null && fight.has(a)) continue;
            if (h.clock(1)) {
                sync(h);
                things();
            }
            if (h.hunger < 5) h.crave = 0;
            else if (h.node == null && ++h.crave >= Hero.TURN) {
                h.crave = 0;
                if (craving(h)) {
                    unleash(a);
                    continue;
                }
            }
            if (h.node == null) {
                if (a.walk((a.sneak ? 1.7 : 3.4) * (h.has("haste") ? 2 : 1) / 20) > 0) step(h);
                if (h.pendingId != null) approach(h);
            }
            if (scene == null) return;
        }
        for (Actor a : new ArrayList<>(actors)) if (a.panic && !a.down && a.dist(a.patrolX, a.patrolZ) < 1.2 && a.flee) {
            actors.remove(a);
            if (leaks++ < LEAKS) {
                log("Свидетель ушёл: " + a.name + " всё расскажет.");
                masq(1);
                if (leaks == 1 && mission == null && Story.ROOT.getAsJsonObject("crowd")
                    .has(scene.name) && !scene.name.equals("forest") && rnd.nextInt(2) == 0) later(20 * (15 + rnd.nextInt(20)), () -> { if (fight == null) raid(many(0), "police", "Сирена. Кто-то всё-таки позвонил.", 12); });
            }
        }
        actors.removeIf(a -> a.flee && !a.panic && a.path.isEmpty() && (fight == null || !fight.has(a)));
        for (Actor a : actors) if (a.hero == null && !a.down && (fight == null || !fight.has(a))) idle(a);
        if (fight == null) for (Actor e : new ArrayList<>(actors)) {
            if (e.side != Actor.ENEMY || e.down || e.rest > 200) continue;
            Actor seen = null;
            for (Hero h : heroes.values()) if (h.actor != null && !h.actor.down && spots(e, h.actor)) seen = h.actor;
            if (seen != null) {
                if (warns(e)) {
                    warn(e, seen);
                    break;
                }
                fx("k", "alert", "id", e.id);
                startFight(e, seen, e.group);
                break;
            }
        }
        if (leaving > 0 && fight == null && !scene.name.equals("roof")) {
            if (leaving == up) backToTable();
            else if (leaving * 2 >= up) {
                if (leaveAt < 0) {
                    leaveAt = ticks + 20 * 30;
                    log("Котерия уходит через 30 секунд.");
                } else if (ticks >= leaveAt) backToTable();
            }
        } else if (fight == null) leaveAt = -1;
        if (scene != null && scene.name.equals("roof") && fight == null) {
            int late = flags.contains("rush") ? 20 * 60 * 6 : 0;
            if (sceneTicks == 20 * 60 * 14 - late) gmLine("hurry");
            if (sceneTicks >= 20 * 60 * 20 - late) {
                if (settled()) finish("escaped");
                else flags.add("marcus_met"); // he flies away with empty hands
            }
        }
    }

    boolean spots(Actor e, Actor a) {
        double d = e.dist(a), r = a.hidden ? 1.5 : a.sneak ? 4 : 8.5;
        if (a.hero != null) r *= 1 - 0.1 * a.hero.prof[3];
        if (flags.contains("plan_stealth") && scene.name.equals("roof")) r *= 0.65;
        if (d > r || !scene.sees(e.x, e.z, a.x, a.z)) return false;
        double t = Math.toDegrees(Math.atan2(a.x - e.x, a.z - e.z)) - e.yaw;
        t = Math.abs(((t % 360) + 540) % 360 - 180);
        return t < 75 || d < (a.sneak ? 1 : 2.5);
    }

    private void idle(Actor a) {
        if (a == ward) {
            follow(a);
            return;
        }
        if (a.rest > 0) {
            a.rest--;
            return;
        }
        if (a.panic) { // to the way out, faster than a walk and slower than a vampire
            for (Hero h : heroes.values()) if (h.partner == a) {
                a.flee = false;
                return;
            }
            if (fight != null) { // while blood is shed they only hide; whoever is left standing has time to look for them
                a.flee = false;
                Actor near = null;
                for (Actor q : actors) if (!q.down && fight.has(q) && (near == null || q.dist(a) < near.dist(a))) near = q;
                if (near != null && near.dist(a) < 11 && a.path.isEmpty()) for (int i = 0; i < 12; i++) {
                    double x = a.x + rnd.nextInt(17) - 8, z = a.z + rnd.nextInt(17) - 8;
                    if (!scene.walkable(x, z) || near.dist(x, z) < near.dist(a) + 2) continue;
                    go(a, x, z);
                    break;
                }
                a.walk(2.3 / 20);
                return;
            }
            if (!a.flee || a.path.isEmpty()) {
                a.flee = true;
                go(a, scene.spawnX, scene.spawnZ);
                a.patrolX = a.path.isEmpty() ? a.x : a.path.peekLast()[0];
                a.patrolZ = a.path.isEmpty() ? a.z : a.path.peekLast()[1];
            }
            a.walk(2.3 / 20);
            return;
        }
        if (a.flee && !a.panic && a.key != null && a.key.startsWith("civ") && a.path.isEmpty()) a.flee = false;
        if (a.still && a.path.isEmpty()) return;
        if (!a.path.isEmpty()) {
            for (Hero h : heroes.values()) if (h.partner == a) return;
            a.walk((a.flee ? 4.5 : a.model.equals("deer") ? 1.4 : 1.3) / 20);
            if (a.path.isEmpty()) a.rest = 40 + rnd.nextInt(80);
            return;
        }
        if (a.model.equals("deer")) go(a, a.homeX + rnd.nextInt(9) - 4, a.homeZ + rnd.nextInt(9) - 4);
        else if (a.patrolX != a.homeX || a.patrolZ != a.homeZ) {
            boolean home = a.dist(a.homeX, a.homeZ) < 1.2;
            go(a, home ? a.patrolX : a.homeX, home ? a.patrolZ : a.homeZ);
            if (a.path.isEmpty()) a.rest = 100;
        }
    }

    /** The man by the barrel is not there when somebody comes near, in a fight as well. */
    private void mirage() {
        for (Scene.Thing t : scene.things) if (t.model.equals("watcher") && !used.contains(t.id)) for (Hero h : heroes.values()) {
            Actor a = h.actor;
            if (a == null || a.dist(t.x, t.z) > 3.5 || a.dist(t.x, t.z) > 2.7 && !scene.sees(a.x, a.z, t.x, t.z)) continue;
            used.add(t.id);
            things();
            break;
        }
    }

    /** Traps, hidden things and story zones under the feet. */
    private void step(Hero h) {
        Actor a = h.actor;
        for (Scene.Thing t : scene.things) {
            if (t.kind.equals("trap") && !used.contains(t.id) && a.dist(t.x, t.z) < 0.6) {
                if (visible(t, h) || a.sneak && h.stat(3) >= 3) {
                    if (revealed.add(t.id)) things();
                    continue;
                }
                used.add(t.id);
                things();
                fx("k", "sound", "s", "trap");
                log(h.name + " попадает в ловушку!");
                a.path.clear();
                hurt(h, 3);
            } else if (t.kind.equals("stash") && !revealed.contains(t.id) && a.dist(t.x, t.z) < 2 && h.seen.add("stash:" + t.id) && h.stat(3) + rnd.nextInt(6) >= 7) {
                revealed.add(t.id);
                note(h, "Ты замечаешь тайник.");
                things();
            }
        }
        for (Scene.Zone z : scene.zones) if (a.x > z.x0 && a.x < z.x1 && a.z > z.z0 && a.z < z.z1) {
            String gate = "zone:" + scene.name + ":" + z.id;
            JsonObject c = Story.obj("zones", z.id);
            if (c != null && is(Story.str(c, "if"), h) && used.add(gate)) {
                if (c.has("t")) all("say", o("who", "", "narrator", true, "t", fill(Story.str(c, "t"), h)));
                run(Story.str(c, "fx"), h);
            }
        }
    }

    private JsonObject state(Hero me) {
        JsonObject s = o("turn", turn, "phase", phase, "scene", scene == null ? "elysium" : scene.name, "masq", masq, "top", MASQ, "turns", TURNS, "me", me.index, "time", ticks);
        JsonArray l = new JsonArray();
        for (Hero h : heroes.values()) {
            JsonArray it = new JsonArray();
            if (h == me) for (String i : h.items) it.add(new JsonPrimitive(i));
            l.add(o("i", h.index, "user", h.user, "name", h.name, "clan", h.clan, "ready", h.ready, "hp", h.actor == null ? h.hp : h.actor.hp, "max", h.max(), "hunger", h.hunger, "disc", h.disc(), "vote", h.vote, "leaving", h.leaving, "actor", h.actor == null ? -1 : h.actor.id, "flash", h.items.contains("flash"), "level", h.level, "items", it, "look", h.look()));
        }
        s.add("heroes", l);
        JsonArray st = new JsonArray();
        for (int i = 0; i < 4; i++) st.add(new JsonPrimitive(me.stat(i)));
        s.add("st", st);
        s.add("route", route);
        JsonArray bag = new JsonArray(), mv = new JsonArray(), pr = new JsonArray();
        for (Gear g : me.bag) {
            JsonObject q = g.pack();
            q.addProperty("w", me.where(g));
            bag.add(q);
        }
        for (String q : me.moves()) mv.add(o("id", q, "left", me.left(q)));
        for (int q : me.prof) pr.add(new JsonPrimitive(q));
        JsonArray bf = new JsonArray(), hn = new JsonArray();
        for (Map.Entry<String, Integer> e : me.buffs.entrySet()) bf.add(o("id", e.getKey(), "s", (e.getValue() + 19) / 20));
        for (String q : flags) if (q.startsWith("hint_")) hn.add(new JsonPrimitive(q.substring(5)));
        s.add("buffs", bf);
        s.add("hints", hn);
        s.addProperty("code", codes[right]);
        s.addProperty("str", me.clan < 0 ? 2 : Hero.STATS[me.clan][0] + me.extra[0]);
        s.add("cd", o("0", me.left("disc"), "1", me.left("skill")));
        s.add("bag", bag);
        s.add("moves", mv);
        s.add("prof", pr);
        Gear melee = me.melee(), ranged = me.ranged();
        int armor = me.bonus("armor");
        for (Gear g : me.worn) if (g != null) armor += g.armor;
        s.add("sum", o("melee", (me.clan == 0 ? 2 : 1) + (melee == null ? 0 : melee.power()) + (me.master(2) && (melee == null || Gear.skill(melee.base) == 2) ? 1 : 0), "shot", ranged == null ? 0 : ranged.power() + (me.master(0) ? 1 : 0), "armor", armor, "steps", 4 + me.stat(1) + me.bonus("steps") + Math.min(0, me.ease())));
        s.addProperty("path", path());
        s.addProperty("kills", kills);
        s.addProperty("spared", spared);
        s.addProperty("xp", me.xp);
        s.addProperty("need", me.need());
        s.addProperty("points", me.points);
        if (staged) s.addProperty("staged", true);
        if (wombTurn > 0) s.add("womb", o("n", wombTurn, "left", wombLeft / 20));
        if (voteKind != null) s.add("vote", o("kind", voteKind, "title", voteTitle, "o", voteOptions, "left", (voteEnd - ticks) / 20));
        if (me.secret.length() > 0) s.addProperty("secret", fill(Story.str(Story.ROOT.getAsJsonObject("secrets"), me.secret), me) + (me.secretDone ? " (выполнено)" : ""));
        JsonArray c = new JsonArray();
        for (String q : clues) c.add(new JsonPrimitive(fill(Story.str(Story.ROOT.getAsJsonObject("clues"), q), null)));
        s.add("clues", c);
        if (phase.equals(TABLE) || phase.equals(CREATE)) {
            JsonArray q = new JsonArray();
            for (JsonElement e : Story.list("ask")) {
                JsonObject v = e.getAsJsonObject();
                if (is(Story.str(v, "if"), me)) q.add(o("id", Story.str(v, "id"), "tab", Story.str(v, "tab"), "q", Story.str(v, "q"), "seen", me.seen.contains(Story.str(v, "id"))));
            }
            s.add("ask", q);
        } else if (scene != null && mission != null) s.addProperty("goal", flags.contains("path_clear") && ward == null && Story.str(mission, "to").equals("prince") ? "Принц ждёт." : Story.str(mission, "goal"));
        else if (scene != null) for (JsonElement e : Story.obj("places", scene.name)
            .getAsJsonArray("goals")) {
                JsonObject g = e.getAsJsonObject();
                if (is(Story.str(g, "if"), me)) {
                    s.addProperty("goal", fill(Story.str(g, "t"), me));
                    break;
                }
            }
        if (fight != null) s.add("fight", fight.state());
        return s;
    }

    /** For the tests: straight to a place or an ending. */
    public void jump(String to) {
        if (to.equals("bots")) { // seven more at the table
            for (int i = heroes.size(); i < 8; i++) {
                Hero h = join(new UUID(7, i), "Player_Number_" + i);
                h.name = new String[] { "Александр Невский", "Мария", "Константин", "Ольга", "Вильгельмина", "Ян", "Святослав Грозный", "Анна" }[i];
                h.clan = i % 4;
                h.ready = true;
            }
            return;
        }
        if (to.equals("rich")) {
            for (Hero h : heroes.values()) {
                for (String s : "blood blood vitae molotov amulet keycard camera dossier ticket archive panpass pistol smg vest katana mask ring helmet coat axe".split(" ")) give(h, s);
                for (String s : "katana smg mask vest ring".split(" ")) for (Gear g : h.bag) if (g.base.equals(s)) h.worn[g.slot] = g;
                if (h.worn[0] != null && Gear.two(h.worn[0].base)) h.worn[1] = null;
                h.xp = 7;
                guns(h);
                for (String c : "ledger letter doctor net nefandi".split(" ")) run("clue:" + c, null);
            }
            return;
        }
        if (to.startsWith("arms")) { // everybody gets something new to hold
            String[] l = (to.equals("arms:0") ? "bat!,cap,scarf axe!,beanie,suit,belt katana!,tophat,trench sledge,crown,fur sword,plague,robe machete,shades,hoodie,chain hammer,gasmask,vest,pack cane,hat,coat"
                : to.equals("arms:1") ? "auto,shades,trench shotgun,cap,jacket,chain rifle,beanie,fur,pack dragon,gasmask,robe,belt smg,hat,suit crossbow,plague,coat sawn,tophat,hoodie,scarf revolver,crown,suit"
                : to.equals("arms:2") ? "bat,beanie,hoodie axe,shades,vest,pack katana,mask,trench blade,cap,suit,scarf dagger,helmet,robe,chain knuckles,crown,jacket pistol,tophat,fur sword,pistol,gasmask,coat,belt" : "knuckles dagger,hammer revolver,machete sledge sword,sawn auto rifle dragon").split(" ");
            int i = 0;
            Actor me = null;
            fight = null;
            later.clear();
            actors.removeIf(a -> a.hero == null);
            for (Hero h : heroes.values()) if (h.actor != null) {
                if (me == null) me = h.actor;
                java.util.Arrays.fill(h.worn, null);
                h.level = 7;
                h.arts.clear();
                int at = 0;
                for (String s : l[i * l.length / Math.max(8, heroes.size())].split(",")) {
                    Gear g = Gear.roll(rnd, s.replace("!", ""), 5);
                    g.both = s.endsWith("!");
                    h.bag.add(g);
                    h.worn[g.slot < 2 ? at++ : g.slot] = g;
                }
                if (i == 0) {
                    h.arts.addAll(Arrays.asList("share", "swarm"));
                    for (String s : "rifle dragon tome locket whistle knuckles".split(" ")) if (h.bag.size() < Gear.ROOM) h.bag.add(Gear.roll(rnd, s, 5));
                }
                h.actor.path.clear();
                h.actor.x = me.x + (i % 4) * 1.4 - (i == 0 ? 0 : 2);
                h.actor.z = me.z - (i / 4) * 1.6;
                h.actor.yaw = 0;
                refresh(h);
                i++;
            }
            return;
        }
        if (to.equals("range")) { // four foes: in the open, half and almost hidden, behind a wall
            Hero h = heroes.values()
                .iterator()
                .next();
            if (h.actor == null) return;
            fight = null;
            actors.removeIf(a -> a.hero == null);
            Gear g = Gear.roll(rnd, "pistol", 3);
            h.bag.add(g);
            Arrays.fill(h.worn, null);
            h.worn[0] = g;
            h.hunger = 0;
            refresh(h);
            for (int i = 0; i < 40000; i++) {
                double x = rnd.nextDouble() * scene.w, z = rnd.nextDouble() * scene.d;
                if (!scene.walkable(x, z)) continue;
                double[][] at = new double[4][];
                for (int k = 0; k < 300; k++) {
                    double b = rnd.nextDouble() * Math.PI * 2, r = 4 + rnd.nextDouble() * 5, tx = x + Math.sin(b) * r, tz = z + Math.cos(b) * r;
                    if (!scene.walkable(tx, tz)) continue;
                    boolean near = false;
                    for (double[] q : at) near |= q != null && Math.hypot(q[0] - tx, q[1] - tz) < 2;
                    int c = scene.aim(x, z, tx, tz, 1.75, false);
                    if (!near && at[c] == null) at[c] = new double[] { tx, tz };
                }
                if (at[0] == null || at[1] == null || at[2] == null || at[3] == null) continue;
                h.actor.path.clear();
                h.actor.x = x;
                h.actor.z = z;
                Actor first = null;
                for (double[] q : at) {
                    Actor a = foe("hunter", "range", q[0], q[1], 0);
                    a.hp = a.max = 90;
                    a.side = Actor.ENEMY;
                    a.skip = 99;
                    if (first == null) first = a;
                }
                startFight(h.actor, first, "range");
                if (fight == null) return;
                for (Actor a : actors) if (a.hero == null) fight.add(a);
                fight.first(h.actor);
                return;
            }
            return;
        }
        if (to.equals("gift")) {
            flags.add("bara_gift");
            flags.add("flash_taken");
            Hero h = heroes.values()
                .iterator()
                .next();
            if (!h.items.contains("flash")) give(h, "flash");
            return;
        }
        if (to.startsWith("open:")) {
            open(to.substring(5));
            return;
        }
        if (to.equals("peace")) {
            fight = null;
            actors.removeIf(a -> a.hero == null);
            for (Hero h : heroes.values()) if (h.actor != null) {
                h.actor.beast = h.actor.down = false;
                h.actor.hp = h.hp = h.actor.max;
                sync(h);
            }
            return;
        }
        if (to.equals("rage")) {
            for (Hero h : heroes.values()) if (h.actor != null) {
                h.actor.beast = false;
                h.actor.hp = h.actor.max = 60;
                sync(h);
            }
            unleash(heroes.values()
                .iterator()
                .next().actor);
            return;
        }
        if (to.startsWith("frenzy")) { // the beasts of the clans side by side, and one who has nobody
            int i = 0;
            Actor me = null;
            fight = null;
            later.clear();
            actors.removeIf(a -> a.hero == null);
            for (Hero h : heroes.values()) if (h.actor != null) {
                if (me == null) me = h.actor;
                h.actor.path.clear();
                h.actor.x = me.x + (i % 4) * 2.6 - (i == 0 ? 0 : 2);
                h.actor.z = me.z - (i / 4) * 3;
                h.actor.yaw = 0;
                h.actor.beast = i > 0 && i < 5;
                if (i > 4) h.buff("fear", 2);
                sync(h);
                i++;
            }
            Actor a = spawn("starved", "starved", "Лёва", me.x + 5.6, me.z - 3, 0);
            a.starve = 30;
            return;
        }
        if (to.startsWith("power:") || to.startsWith("near:")) {
            Actor a = null, b = to.startsWith("near:") ? actor(Integer.parseInt(to.substring(5))) : null;
            for (Hero h : heroes.values()) if (h.actor != null) {
                if (a == null) a = h.actor;
                else if (b == null) b = h.actor;
            }
            if (to.startsWith("near:")) {
                a.x = b.x + 1.2;
                a.z = b.z;
            } else fx("k", "power", "id", a.id, "to", "beam chains drops".contains(to.substring(6)) ? b.id : -1, "s", to.substring(6), "c", 0xff6040, "big", true);
            return;
        }
        if (to.equals("strange")) { // the new ones side by side
            Actor me = null;
            fight = null;
            later.clear();
            actors.removeIf(a -> a.hero == null);
            for (Hero h : heroes.values()) if (h.actor != null && me == null) me = h.actor;
            int i = 0;
            for (String s : "police lupine gargoyle surgeon orderly risen starveling court sheriff prince".split(" ")) {
                Actor a = foe(s, "", me.x + 1.6 * (i % 5) - 3, me.z - 2.4 - i / 5 * 2.6, 0);
                a.side = Actor.NEUTRAL;
                a.still = true;
                i++;
            }
            return;
        }
        if (to.equals("chief")) {
            Actor me = null, last = null;
            for (Hero h : heroes.values()) if (h.actor != null) {
                if (me == null) me = h.actor;
                else h.actor.sneak = true;
            }
            me.hp = me.max = 90;
            for (String s : "elders_boss inquisition_boss archon anarch_boss".split(" ")) {
                float[] f = free(me.x + rnd.nextInt(7) - 3, me.z + 3 + rnd.nextInt(3), null);
                last = foe(s, "chiefs", f[0], f[1], 180);
            }
            startFight(me, last, "chiefs");
            return;
        }
        if (to.startsWith("node:")) {
            for (Hero h : heroes.values()) if (!h.user.startsWith("Player_")) talk(h, null, to.substring(5));
            return;
        }
        if (to.startsWith("at:")) {
            String[] p = to.split(":");
            for (Hero h : heroes.values()) if (h.actor != null) {
                float[] f = free(Double.parseDouble(p[1]), Double.parseDouble(p[2]), h.actor);
                h.actor.x = f[0];
                h.actor.z = f[1];
                h.actor.path.clear();
            }
            return;
        }
        if (to.startsWith("turn:")) {
            if (fight != null) fight.until(to.substring(5));
            return;
        }
        if (to.equals("fight")) {
            for (Hero h : heroes.values()) if (h.actor != null) {
                raid(4, "", "", 3);
                for (Actor a : new ArrayList<>(actors)) if (a.group.startsWith("raid")) {
                    startFight(h.actor, a, a.group);
                    break;
                }
                for (Hero q : heroes.values()) if (fight != null && !fight.has(q.actor)) fight.add(q.actor);
                return;
            }
        }
        if (to.equals("loot")) {
            for (Actor a : actors) if (a.down && a.bag.size() > 0) for (Hero h : heroes.values()) if (!h.user.startsWith("Player_") && h.actor != null) {
                h.actor.x = a.x + 1;
                h.actor.z = a.z;
                openLoot(h, a);
                return;
            }
            return;
        }
        if (to.equals("marcus")) { // struck down in the middle of a fight
            for (Actor a : new ArrayList<>(actors)) if ("marcus".equals(a.key)) for (Hero h : heroes.values()) if (h.actor != null) {
                startFight(h.actor, a, a.group);
                raid(3, "", "", 3);
                for (Actor q : actors) if (q.side == Actor.ENEMY && fight != null && !fight.has(q)) fight.add(q);
                damage(a, 99, h.actor);
                return;
            }
            return;
        }
        if (to.equals("win")) {
            Fight f = fight;
            for (Actor a : new ArrayList<>(actors)) if (f != null && f.has(a) && a.side == Actor.ENEMY) damage(a, 9999, heroes.values()
                .iterator()
                .next().actor);
            if (fight != null) fightOver(true);
            return;
        }
        if (phase.equals(CREATE)) begin();
        if (to.startsWith("end:")) {
            conclude(to.substring(4));
            return;
        }
        if (to.startsWith("done:")) { // a choice on the roof itself, with the table after it
            finish(to.substring(5));
            return;
        }
        if (to.equals("guard") || to.equals("passer")) { // the first hero comes up to a guard who talks first, or to a passer-by
            Actor me = null;
            fight = null;
            later.clear();
            actors.removeIf(a -> a.hero == null && a.group.startsWith("raid"));
            for (Hero h : heroes.values()) if (h.actor != null && me == null) me = h.actor;
            for (Actor a : actors) if (a.hero == null && !a.down && (to.equals("guard") ? a.side == Actor.ENEMY && warns(a) : a.key != null && a.key.startsWith("civ"))) {
                int i = 0;
                for (Hero h : heroes.values()) if (h.actor != null) {
                    for (; i < 60; i++) {
                        double r = 2 + i / 12 * 0.8, x = a.x + Math.cos(i * 0.52) * r, z = a.z + Math.sin(i * 0.52) * r;
                        if (!scene.walkable(x, z) || !scene.sees(a.x, a.z, x, z)) continue;
                        h.actor.x = x;
                        h.actor.z = z;
                        h.actor.path.clear();
                        i++;
                        break;
                    }
                }
                if (to.equals("guard")) warn(a, me);
                return;
            }
            return;
        }
        if (to.startsWith("last:")) { // what follows a choice on the roof
            if (scene != null) clearScene();
            fight = null;
            wombTurn = 0;
            held = null;
            staged = false;
            voteKind = null;
            later.clear();
            wish = to.substring(5);
            mission = Story.ROOT.getAsJsonObject("after")
                .getAsJsonObject(wish);
            flags.remove("path_clear");
            turn(TURNS);
            travel(Story.str(mission, "place"));
            return;
        }
        fight = null;
        for (Hero h : heroes.values()) close(h);
        voteKind = null;
        later.clear();
        leaveAt = -1;
        wombTurn = 0;
        held = null;
        staged = false;
        mission = null;
        wish = "";
        if (to.equals("womb") || to.equals("hearth")) enterWomb();
        else travel(to);
        if (to.equals("hearth")) {
            Hero h = heroes.values()
                .iterator()
                .next();
            h.items.add("ember");
            hearth(h);
        }
    }

    /** For the tests: everybody who fights now. */
    public List<Actor> took() {
        List<Actor> l = new ArrayList<>();
        for (Actor a : actors) if (fight != null && fight.has(a)) l.add(a);
        return l;
    }

    /** For the tests. */
    public String node(UUID u) {
        Hero h = heroes.get(u);
        return h == null ? null : h.node;
    }

    public int optionCount(UUID u) {
        return heroes.get(u).options.length;
    }

    public int voteCount() {
        return voteKind == null ? 0 : voteOptions.size();
    }

    public boolean can(UUID u, String thing) {
        Scene.Thing t = scene == null ? null : scene.thing(thing);
        return t != null && visible(t, heroes.get(u));
    }

    public boolean isOpen(String door) {
        return opened.contains(door);
    }
}
