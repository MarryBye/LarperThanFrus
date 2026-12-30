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
    final Gossip gossip = new Gossip(this);
    public Fight fight;
    boolean dirty = true;
    /** The way through the Womb: contraction 1 or 2 (0 = not there), ticks left in it, turn on which the party fell in, cords cut. */
    public int wombTurn;
    private int wombLeft, cuts;
    private boolean falling;
    private static final int WOMB = 20 * 400;
    final int seed;
    private String twist = "";
    private final java.util.Map<String, String> loot = new java.util.HashMap<>();
    private final Set<String> dealt = new HashSet<>();
    /** The trail of the party: how many were killed and let go face to face; it decides who waits for them later. Whoever was never met knows nothing. */
    public int kills, spared;
    private final List<String> deadNames = new ArrayList<>(), sparedNames = new ArrayList<>();
    /** The Masquerade falls at this mark. */
    public static final int MASQ = 10, TURNS = 12, ROOF = 11;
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
    /** Guards who talk before they strike: the tick at which a group loses patience (0 = it does not wait) and how often it has warned; groups that were talked round. */
    private final Map<String, int[]> watch = new java.util.HashMap<>();
    private final Set<String> passed = new HashSet<>();
    /** The last hour: what was chosen on the roof, how it is to be done, those who stand in the way and the one who has to live. */
    private String wish = "";
    JsonObject mission;
    private final List<Actor> bosses = new ArrayList<>();
    Actor ward;
    private int nextId = 1, phaseTicks, leaveAt = -1, sceneTicks;
    final Set<String> opened = new HashSet<>(), revealed = new HashSet<>();
    final Set<String> used = new HashSet<>();
    private final List<String> events = new ArrayList<>();
    final List<String> visited = new ArrayList<>();
    private String lastActors = "", secretKind;

    /** What the table is deciding: kind is loc, event, ready or plan. */
    String voteKind, voteTitle;
    private JsonArray voteOptions;
    private int voteEnd;
    public String eventId = "";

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

    final List<Later> later = new ArrayList<>();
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
        prey = Story.list("breakers")
            .get(rnd.nextInt(Story.list("breakers")
                .size()))
            .getAsJsonObject();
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
        Hero h = heroes.get(id);
        if (h == null) return;
        close(h);
        release(h);
        heroes.remove(id);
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

    /** A word for the player alone; the others have nobody to read it. */
    void note(Sheet h, String s) {
        if (h instanceof Hero) out.send(((Hero) h).id, "note", o("t", s));
    }

    void fx(Object... kv) {
        all("fx", o(kv));
    }

    /** A sound with a place of its own: only those who are near can hear it. */
    void noise(String name, double x, double z) {
        fx("k", "sound", "s", name, "x", x, "z", z);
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
        if (s.contains("{prey")) s = s.replace("{prey_crime}", Story.str(prey, "crime"))
            .replace("{prey_name}", Story.str(prey, "name"))
            .replace("{prey_place}", haunt().isEmpty() && preyAt.isEmpty() ? "" : Story.str(Story.obj("places", preyAt.isEmpty() ? haunt() : preyAt), "name"));
        for (int i = 0; i < 3; i++) s = s.replace("{code" + i + "}", codes[i]);
        s = s.replace("{code}", codes[right]);
        JsonObject p = Story.obj("patrons", patron);
        for (Map.Entry<String, JsonElement> e : p.entrySet()) s = s.replace("{" + e.getKey() + "}", e.getValue()
            .getAsString());
        return s;
    }

    /** The storyteller speaks: every client voices it and looks at him. */
    void gm(String text) {
        if (text.isEmpty()) return;
        all("say", o("gm", true, "who", "Рассказчик", "t", fill(text, null)));
    }

    /** A line may have other words for those who kill and those who let go, and several of them: one that has not been said yet. */
    void gmLine(String id) {
        String t = words(id);
        if (t.isEmpty()) return;
        boolean weigh = !id.startsWith("after_") && !"intro empty cold to_clinic street_clear council".contains(id);
        all("say", o("gm", true, "who", "Рассказчик", "weigh", weigh, "t", fill(t, null)));
    }

    private String words(String id) {
        JsonObject g = Story.ROOT.getAsJsonObject("gm");
        JsonElement e = g.has(id + "@" + path()) ? g.get(id + "@" + path()) : g.get(id);
        if (e == null) return "";
        if (!e.isJsonArray()) return e.getAsString();
        List<Integer> l = new ArrayList<>();
        for (int i = 0; i < e.getAsJsonArray()
            .size(); i++) if (!used.contains("g:" + id + i)) l.add(i);
        if (l.isEmpty()) return "";
        int n = l.get(id.startsWith("path_") && !used.contains("g:" + id + 0) ? 0 : rnd.nextInt(l.size()));
        used.add("g:" + id + n);
        return e.getAsJsonArray()
            .get(n)
            .getAsString();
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
                case "item":
                    r = h != null && h.items.contains(v);
                    break;
                case "any":
                    r = false;
                    for (Hero q : heroes.values()) r |= q.items.contains(v);
                    break;
                case "cash":
                    r = h != null && h.cash >= Integer.parseInt(v);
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
                case "prey":
                    r = v.equals("free") && preyAt.isEmpty() && turn < 8 && !mission() && !haunt().isEmpty();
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
                case "grow":
                    gain(h, v);
                    break;
                case "item":
                    for (Hero q : h != null ? Collections.singletonList(h) : heroes.values()) {
                        give(q, v);
                        if (v.equals("flash")) openFlash(q);
                    }
                    break;
                case "pay":
                    if (h != null) h.cash = Math.max(0, h.cash - Integer.parseInt(v));
                    break;
                case "take":
                    if (h != null) h.items.remove(v);
                    break;
                case "disc":
                    if (h != null) pay(h, h.born(0));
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
                    for (Actor a : actors) if (v.equals(a.key)) a.sheet.hunger = Math.min(2, a.sheet.hunger);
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
                case "trade":
                    if (h != null) trade.open(h, h.partner);
                    break;
                case "prey":
                    prey(v, h);
                    break;
                case "womb":
                    if (falling || doom || wombTurn > 0 || mission != null) break;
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
                case "leave":
                    if (h != null) {
                        h.leaving = true;
                        flags.add("cold");
                        log(h.name + " готов уходить.");
                    }
                    break;
                case "hush": // the witness believes it was nothing
                    if (h != null && h.partner != null) {
                        for (Actor q : actors) if (q == h.partner || q.panic && !q.down && q.dist(h.partner) < 7) { // whoever stands near believes it as well
                            soothe(q);
                        }
                        flags.add("hushed");
                        note(h, "Свидетель успокоился и уходит домой.");
                    }
                    break;
                case "away": // somebody walks home and forgets
                    if (h != null && h.partner != null) away(h, h.partner);
                    break;
                case "panic":
                    if (h != null && h.partner != null) {
                        h.partner.saw = 2;
                        h.partner.panic = true;
                    }
                    break;
                case "pass":
                    if (h != null && h.partner != null && watch.containsKey(h.partner.group)) {
                        passed.add(h.partner.group);
                        watch.get(h.partner.group)[0] = 0;
                        note(h, "Вас пропускают.");
                    }
                    break;
                case "part": // they leave, and nobody has died
                    if (h != null && h.partner != null) {
                        String g = h.partner.group;
                        watch.computeIfAbsent(g, q -> new int[2])[0] = 0;
                        for (Actor q : new ArrayList<>(actors)) if (!q.down && q.hero == null && (q == h.partner || !g.isEmpty() && q.group.equals(g))) withdraw(q);
                        log("Разошлись без крови.");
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
                    if (mission == null || !mission.has("last")) break;
                    Actor to = keyed(Story.str(mission, "to"));
                    if (to == null) break;
                    boolean crown = "prince".equals(to.key);
                    wish = crown ? "monster" : "baron";
                    mission = o("place", scene.name, "to", to.key, "kill", 1, "goal", crown ? "Убейте Принца." : "Убейте Барона.");
                    bosses.clear();
                    bosses.add(to);
                    to.kind = crown ? "prince" : "anarch_boss";
                    wield(to, crown ? "sword" : "sledge");
                    to.group = "boss";
                    for (Actor a : actors) if (a == to || a.group.equals("friends")) {
                        a.side = Actor.ENEMY;
                        a.group = "boss";
                    }
                    later(5, () -> { if (h != null && h.actor != null) startFight(h.actor, to, "boss"); });
                    break;
                }
                case "tape":
                    tape(v.equals("off"));
                    break;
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
        if (doom) return;
        int was = level();
        masq = Math.max(0, Math.min(wombTurn > 0 || held != null ? MASQ - 1 : MASQ, masq + n)); // what happens there nobody in the city sees
        int now = level();
        if (now != was && now < 4 && ending.isEmpty()) {
            if (now > was && used.add("masq" + now)) later(60, () -> gmLine("masq" + now));
            if (was > 1 && now < 2) later(60, () -> gmLine("masq_calm"));
            if (now > was && now > 1 && phase.equals(SCENE) && mission == null && wombTurn == 0 && held == null) later(20 * (20 + rnd.nextInt(20)), this::dispatch);
        }
        if (n > 0) noisy = true;
        if (n > 0 && masq > 0) fx("k", "sound", "s", now > was ? "level" : "breach");
        if (n > 0) log("Маскарад под угрозой (" + masq + "/" + MASQ + ").");
        dirty = true;
    }

    /** What the police of men know, 0 to 5. No end of the night in it: only patrols, one man more for every point. */
    int crime;
    /** Something has been reported in this place; when the next patrol comes; the cameras have a plain murder; how many people of the street have been killed here. */
    private boolean hot, crimed;
    private int copsAt, slain;

    void crime(int n) {
        if (doom || wombTurn > 0 || held != null) return;
        crime = Math.max(0, Math.min(5, crime + n));
        dirty = true;
        if (n < 1) return;
        noisy = true;
        if (!hot) copsAt = ticks + 20 * (20 + rnd.nextInt(15));
        hot = true;
        fx("k", "sound", "s", "breach");
        log("Вас ищет полиция. Криминал " + crime + "/5.");
    }

    /** While they stay where it has happened, a new patrol comes when the last one is gone. */
    private void patrol() {
        if (!hot || crime < 1 || ticks < copsAt || fight != null || mission != null || wombTurn > 0 || held != null || doom) return;
        for (Actor a : actors) if (a.hunts && !a.down && a.kind.startsWith("police")) return;
        int was = actors.size();
        raid(crime + 1, "police", "", 15);
        if (actors.size() == was) raid(crime + 1, "police", "", 8);
        boolean came = actors.size() > was;
        if (came) log("Сирена. Наряд полиции: " + (crime + 1) + ".");
        copsAt = ticks + (came ? 20 * (110 + rnd.nextInt(60)) : 60);
    }

    /** Remembers nothing, sees nothing more and goes home. */
    void soothe(Actor a) {
        a.panic = a.flee = false;
        a.calmed = true;
        a.saw = 0;
        a.path.clear();
        a.rest = 40;
        if (a.key == null || !a.key.startsWith("civ")) return;
        a.still = a.sitting = false;
        a.mate = null;
        a.rest = 0;
        double[] to = null;
        for (double[] g : rim()) if (to == null || a.dist(g[0], g[1]) < a.dist(to[0], to[1])) to = g;
        a.path.addAll(scene.path(a.x, a.z, to[0], to[1]));
        a.flee = !a.path.isEmpty();
    }

    /** Drinks from a dead body: it takes time, and whoever comes by sees it. */
    private void sip(Hero h) {
        Actor a = h.actor, b = h.sip;
        if (b == null) return;
        if (a == null || a.down || a.beast || fight != null || !a.path.isEmpty() || h.node != null || !actors.contains(b) || a.dist(b) > 3) {
            h.sip = null;
            if (a != null) a.notice = 0;
            return;
        }
        h.sipT++;
        a.notice = Math.min(1, h.sipT / 70F);
        if (h.sipT % 25 == 1) anim(a, "feed");
        if (h.sipT % 10 == 1) seen(a, "как пьют кровь из тела", 9);
        if (h.sipT < 70) return;
        h.sip = null;
        a.notice = 0;
        used.add("drained:" + b.id);
        bitten.add(b);
        hunger(h, -3);
        damage(a, -Math.max(5, a.max * 3 / 10), null);
        note(h, "Выпито до дна. Голод -3, раны затянулись. Тело лучше спрятать.");
    }

    /** One who has seen it and got away beyond the edge of the place costs one mark: of the Masquerade, or of the police if it was a crime of men. */
    void told(Actor a) {
        actors.remove(a);
        log("Свидетель ушёл: " + a.name + (a.saw == 1 ? " звонит в полицию." : " всё расскажет."));
        if (a.saw == 1) crime(1);
        else masq(1);
    }

    /** What is under the feet there. */
    private String under(double x, double z) {
        String t = "";
        for (Scene.Floor f : scene.floors) if (x > f.x0 && x < f.x1 && z > f.z0 && z < f.z1) t = f.tex;
        return t;
    }

    private boolean indoors(double x, double z) {
        return !" asphalt sidewalk dirt grass gravel roof helipad mire ".contains(" " + under(x, z) + " ");
    }

    /** A street, where whatever happens is known by the morning. Rooms are not one, nor the woods, nor a yard with walls on nearly all sides. */
    boolean street(double x, double z) {
        if (scene.name.equals("forest") || !" asphalt sidewalk gravel dirt ".contains(" " + under(x, z) + " ")) return false;
        int shut = 0;
        for (int i = 0; i < 8; i++) {
            double a = i * Math.PI / 4, tx = x + Math.sin(a) * 8, tz = z + Math.cos(a) * 8;
            if (tx > 0 && tz > 0 && tx < scene.w && tz < scene.d && !scene.sees(x, z, tx, tz)) shut++;
        }
        return shut < 5;
    }

    /** The ends of the place: beyond them nobody of the party can follow. x z and which way out. Where walls stand all round it is the way by which the party has come. */
    private List<double[]> rim;

    private List<double[]> rim() {
        if (rim != null) return rim;
        rim = new ArrayList<>();
        for (int side = 0; side < 4; side++) for (double k = 1; k < (side < 2 ? scene.w : scene.d) - 0.5; k += 1.5) for (double in = 0.4; in < 1.8; in += 0.45) {
            double x = side < 2 ? k : side == 2 ? in : scene.w - in, z = side < 2 ? side == 0 ? in : scene.d - in : k;
            if (!scene.walkable(x, z) || indoors(x, z)) continue;
            rim.add(new double[] { x, z, side == 2 ? -1 : side == 3 ? 1 : 0, side == 0 ? -1 : side == 1 ? 1 : 0 });
            break;
        }
        if (rim.isEmpty()) rim.add(new double[] { scene.spawnX, scene.spawnZ, 0, 0 });
        return rim;
    }

    /** A witness runs for the nearest end of the place and opens the doors on his way. */
    private void bolt(Actor a) {
        a.flee = true;
        Scene.Trail t = scene.trail(a.x, a.z, rim());
        if (t == null) {
            a.search = ticks + 20 * 5; // sits where he is
            return;
        }
        Scene.Thing d = t.door == null ? null : scene.thing(t.door);
        a.patrolX = a.patrolZ = -99;
        if (d != null) {
            if (a.dist(d.x, d.z) > 1.7) go(a, d.x, d.z);
            if (a.path.isEmpty() || a.dist(d.x, d.z) < 2.2) open(t.door);
            return;
        }
        double[] g = rim().get(t.goal);
        go(a, g[0], g[1]);
        a.patrolX = (float) (g[0] + g[2] * 3);
        a.patrolZ = (float) (g[1] + g[3] * 3);
        a.path.add(new float[] { (float) a.patrolX, (float) a.patrolZ });
    }

    // ---------------------------------------------------------------- eyes that do not sleep

    /** The cameras of this place have the party on record; what became of the computer: 0 nobody has touched it, 1 it is wiped, 2 it is locked. What the record has cost and will still cost. */
    boolean taped;
    int pc, tapeCost, tapeOwed;
    /** Whom somebody has drunk dry here. */
    private final Set<Actor> bitten = new HashSet<>();

    private boolean watched() {
        return scene != null && !scene.cams.isEmpty() && mission == null && wombTurn == 0 && held == null && pc != 1;
    }

    void filmed(Actor by, int what) {
        if (what < 1 || (what > 1 ? taped : crimed) || doom || !watched() || by.down) return;
        boolean on = false;
        for (Scene.Cam c : scene.cams) on |= scene.films(c, ticks, by.x, by.z);
        if (!on) return;
        if (what == 1) { // once for a place, like the other record
            crimed = true;
            log("Камера сняла преступление: " + by.name + ".");
            crime(1);
            cams();
            return;
        }
        taped = true;
        flags.add("taped");
        tapeCost = pc == 2 ? 2 : Math.max(0, Math.min(2, MASQ - 1 - masq)); // nothing is lost for good while it can still be wiped
        tapeOwed = 2 - tapeCost;
        fx("k", "sound", "s", "scan");
        log("Камера сняла " + by.name + ".");
        masq(tapeCost);
        if (pc == 0) {
            log("Запись ещё можно стереть. Ищите компьютер охраны, пока вы здесь.");
            gmLine("taped");
        }
        cams();
    }

    void tape(boolean clean) {
        pc = clean ? 1 : 2;
        if (clean) {
            log(taped ? "Записи стёрты. Камеры слепы." : "Камеры слепы.");
            if (taped) masq(-tapeCost);
            if (crimed) crime(-1);
        } else {
            log(taped ? "Система заблокирована. Запись уже не стереть." : "Система заблокирована.");
            if (taped) masq(tapeOwed);
        }
        tapeOwed = 0;
        cams();
    }

    private void cams() {
        if (scene != null) all("cams", o("on", watched(), "t", ticks, "red", taped || crimed));
    }

    /** What stays behind and is found in the morning. */
    private void traces() {
        if (taped && pc == 0) {
            log("Запись осталась на сервере.");
            masq(tapeOwed);
        }
        tapeOwed = 0;
        taped = crimed = false;
        if (!noisy && masq > 0 && !doom && wombTurn == 0 && !scene.name.equals("street")) {
            log("Вы не оставили следов. В городе о вас говорят чуть тише.");
            masq(-1);
        }
        bitten.clear();
    }

    void hunger(Sheet h, int n) {
        if (!h.vitae()) return;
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

    /** What the blow that lands now is made of, for the ear: blade blunt fist gun fire claw bite magic. */
    String blow = "";

    void damage(Actor a, int n, Actor by) {
        if (a.down) return;
        a.hp = Math.min(a.max, a.hp - n);
        fx("k", n > 0 ? "hit" : "heal", "id", a.id, "n", Math.abs(n), "w", blow, "last", n > 0 && a.hp <= 0);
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
                if ("prey".equals(a.key)) prey("dead", null);
                if (a.chief && !a.kind.isEmpty()) flags.add("dead_" + a.kind);
                if (by != null && by.hero != null && !a.human && Story.obj("foes", a.kind) != null && Story.obj("foes", a.kind)
                    .has("veil")) {
                    fangs++;
                    seen(a, "как тело рассыпается пеплом", 10);
                }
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
                if (by != null && by.hero != null && !a.model.equals("deer") && wombTurn == 0 && scene != null) {
                    boolean power = by.beast || by.claws || !blow.isEmpty() && "claw bite magic".contains(blow);
                    if (blow.equals("bite") && a.human) bitten.add(a);
                    if (!a.kind.startsWith("police") || power) seen(by, power ? "убийство не по-людски" : "убийство", 12, power ? 2 : 1);
                    if (a.human && mission == null && (a.folk || a.side == Actor.NEUTRAL || innocent(a)) && ++slain > 3) {
                        log("Слишком много трупов для одной ночи. Следствие задаёт вопросы.");
                        masq(1);
                    }
                }
                if ("marcus".equals(a.key)) for (Hero h : heroes.values()) if (h.secret.equals("save")) note(h, "Маркус мёртв. Тайная цель провалена.");
            }
        } else if (n > 0 && a.sheet.vitae() && !a.sheet.bled && !a.beast && a.hp * 3 <= a.max && a.sheet.hunger < 5) {
            a.sheet.bled = true;
            hunger(a.sheet, 1);
            note(a.sheet, "Кровь уходит вместе с ранами. Голод +1.");
        }
        dirty = true;
    }

    // ---------------------------------------------------------------- the Beast

    /** With nothing left but Hunger the will has to hold, harder every time. True when it has given way. */
    boolean craving(Sheet h) {
        if (!h.vitae() || h.hunger < 5) h.stood = 0;
        if (!h.vitae() || h.hunger < 5 || h.has("quell") || h.has("weak") || h.actor == null || h.actor.down || h.actor.beast) return false;
        Roll r = roll(h, h.actor.name, "Голод: Воля", Math.max(h.stat(2), h.stat(3)) + h.dice(4) + h.bonus("calm"), h.stood > 2 ? 3 : 2);
        h.stood++;
        if (r.won) {
            note(h, "Зверь скребётся изнутри. Пока вы сильнее.");
            return false;
        }
        return !amulet(h);
    }

    private boolean amulet(Sheet h) {
        if (!(h instanceof Hero) || !((Hero) h).items.remove("amulet")) return false;
        note(h, "Амулет рассыпается в прах, удержав Зверя.");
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
        } else if (a.side == Actor.NEUTRAL) {
            a.tame = true;
            a.side = Actor.ENEMY;
            if (a.group.isEmpty()) a.group = "beast_" + a.id;
            for (Hero h : heroes.values()) if (h.partner == a) close(h);
        }
        a.sheet.stood = 0;
        sync(a.sheet);
        damage(a, -Math.max(4, a.max / 4), null);
        log(a.name + ": Зверь вырвался наружу!");
        fx("k", "frenzy", "id", a.id);
        anim(a, "beast");
        for (Actor q : actors) if (q != a && !q.down && !q.beast && q.dist(a) < 14 && scene.sees(a.x, a.z, q.x, q.z)) {
            if (q.hero == null) q.scared = Math.max(q.scared, 1);
            else if (!q.sheet.has("quell")) q.sheet.buff("fear", 2);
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
        a.fury = 0;
        fx("k", "sober", "id", a.id);
        dirty = true;
        a.sheet.hunger = Math.min(4, a.sheet.hunger);
        a.sheet.stood = 0;
        a.sheet.buff("weak", 4);
        sync(a.sheet);
        if (!a.down) log(a.name + (a.hero != null ? " приходит в себя с чужой кровью на губах." : ": в глазах снова кто-то есть."));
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
    void mend(Sheet h) {
        hunger(h, 1);
        damage(h.actor, -Math.max(3, (h.actor.max * 3 + 9) / 10), null);
        anim(h.actor, "cast");
        fx("k", "power", "id", h.actor.id, "to", -1, "s", "rise", "c", 0xa01020);
        dirty = true;
    }

    /** Why the wounds cannot be closed now, or null. */
    String noMend(Sheet h) {
        return h.hunger > 4 ? "Голод 5: Кровь не слушается. Сначала поешь." : h.actor.hp >= h.actor.max ? "Раны уже закрыты." : null;
    }

    // ---------------------------------------------------------------- the trail

    /** A wound as it lands: the skin, the fog and the foresight first, then half of it unless it burns. */
    void wound(Actor b, int n, boolean whole, Actor by) {
        if (b.down) return;
        Sheet h = b.sheet;
        if (n - b.guard > 0 && h.buffs.remove("omen") != null) {
            log(b.name + " знает этот удар заранее. Мимо.");
            fx("k", "miss", "id", b.id);
            dirty = true;
            return;
        }
        if (h.has("defy")) whole = false;
        n = Math.max(0, n - b.guard);
        damage(b, Math.max(1, whole ? n : (n + 1) / 2), by);
    }

    /** What is left of humans in it can give up; the brood of the Womb and shades cannot. */
    static boolean yields(Actor a) {
        return a != null && !Arrays.asList("tar", "staker", "weaver", "quad", "hitmark", "fleshling", "cultist", "midwife", "deer", "firstborn", "watcher", "lupine", "gargoyle", "risen")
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
        if ("prey".equals(a.key)) prey("taken", by);
        if ("marcus".equals(a.key)) { // he gives up what he holds
            a.flee = false;
            for (Hero h : heroes.values()) if (h.actor != null && !h.actor.down) {
                run("flag:flash_taken flag:marcus_free item:flash follow:marcus", h);
                break;
            }
        } else a.path.addAll(scene.path(a.x, a.z, scene.spawnX, scene.spawnZ));
        for (Gear g : new ArrayList<>(a.bag)) { // what is worth something stays with the one who let him go
            if (g.junk) strip(by, g, null);
            else take(by, g);
            a.bag.remove(g);
            if (!g.junk) break;
        }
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

    /** Nobody ever throws more dice than this. */
    static final int DICE = 8;

    /** d10 pool, 6 and more is a success; as many dice as the hunger are red, and a red 1 wakes the Beast. */
    Roll roll(Sheet h, String who, String label, int pool, int need) {
        if (h != null) { // what works on him now
            if (h.buffs.remove("surge") != null) pool += 2;
            if (h.has("might") && label.contains("Сила")) pool += 2;
            if (h.has("wither") && label.contains("Сила")) pool -= 2;
            if (h.has("fear")) pool -= 2;
            if (h.has("weak") && (label.contains("Сила") || label.contains("Ловкость"))) pool -= 2;
            if (h.has("awe") && label.contains("Харизма")) pool += 2;
            if (h.has("crack") && label.contains("Смекалка") || h.has("beastly") && label.contains("Харизма")) pool--;
        }
        pool = Math.max(1, Math.min(DICE, pool));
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
            log(who + " собирает волю в кулак: переброшено кубиков " + n + ".");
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
        if (r.beast && amulet(h)) r.beast = false;
        if (r.beast && h.has("quell")) r.beast = false;
        r.need = need;
        r.won = r.ok >= need;
        if (h instanceof Hero || !label.startsWith("Устоять") && !label.startsWith("Голод:")) all("dice", o("who", who, "l", label, "d", d, "red", red, "ok", r.ok, "need", need, "beast", r.beast, "messy", r.messy, "crit", tens > 1));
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
    boolean beast(Sheet h) {
        Actor a = h.actor;
        fx("k", "beast", "id", a == null ? -1 : a.id);
        int kind = rnd.nextInt(3);
        String bane = h.bane(), name = a == null ? ((Hero) h).name : a.name; // banes of the clans
        if (bane.equals("rage") && rnd.nextInt(2) == 0) kind = 0;
        if (bane.equals("crack") || bane.equals("beastly")) h.buff(bane, 3);
        if (a == null) {
            log("Зверь " + name + " рвётся наружу прямо за столом.");
            hunger(h, 1);
            return false;
        }
        if (kind == 0) {
            Actor near = null;
            for (Actor q : actors) if (q != a && !q.down && q.dist(a) < 5 && scene.sees(a.x, a.z, q.x, q.z) && !"marcus".equals(q.key) && (near == null || q.dist(a) < near.dist(a))) near = q;
            if (near != null) {
                log("Зверь берёт верх: " + name + " бросается на " + near.name + "!");
                a.face(near.x, near.z);
                anim(a, "claw");
                damage(near, 2, a);
                hunger(h, -1);
                if (a.hero == null) return true;
                if (near.side != Actor.HERO && !near.down) hostile(near);
                if (fight == null && near.side != Actor.HERO && !near.down) startFight(a, near, near.group);
                return true;
            }
            kind = 1;
        }
        if (kind == 1) {
            log(name + " замирает, вцепившись в себя: Зверь почти вырвался.");
            anim(a, "beast");
            if (h.hunger < 4) hunger(h, 1);
            return true;
        }
        log(name + " издаёт нечеловеческий вопль. Его слышали все вокруг.");
        anim(a, "beast");
        if (a.hero != null) {
            seen(a, "Зверя", 14);
            noise(a, 18, "вопль");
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
                while (taken.contains(free) && taken.size() < Sheet.PLAY) free = (free + 1) % Sheet.PLAY;
                h.clan = free;
                taken.add(free);
                free = (free + 1) % Sheet.PLAY;
            }
            h.ready = true;
            h.cash = Gear.num(Story.ROOT.getAsJsonObject("money"), "start", 0);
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
                    .isEmpty()) take(h, Gear.roll(rnd, Story.str(pick, "g"), 1, 1));
            }
            if (heroes.size() == 1) { // the one who goes alone is an older vampire
                h.vigor = 8;
                h.items.add("vitae");
            }
            h.first();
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
        for (String s : ids) a.add(o("id", s, "t", Story.str(Story.obj("places", s), "name"), "d", Story.str(Story.obj("places", s), "text") + (s.equals(preyAt) && hunted() ? " Здесь охотится " + Story.str(prey, "name") + "." : "")));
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
                if (comes(e.getAsJsonObject())) mine.add(Story.str(e.getAsJsonObject(), "id"));
            }
        eventId = "";
        if (mine.contains("breaker") && rnd.nextInt(3) == 0) eventId = "breaker"; // there is always somebody louder than the party
        else if (!mine.isEmpty() && rnd.nextInt(3) > 0) eventId = mine.get(rnd.nextInt(mine.size()));
        if (eventId.isEmpty()) for (String q : events) {
            JsonObject v = card(q);
            if (comes(v)) {
                eventId = q;
                break;
            }
        }
        if (eventId.isEmpty()) eventId = "mist";
        events.remove(eventId);
        for (JsonElement e : Story.list("events")) {
            JsonObject v = e.getAsJsonObject();
            if (!Story.str(v, "id")
                .equals(eventId)) continue;
            track("e:" + eventId);
            fx("k", "card", "t", Story.str(v, "title"), "event", eventId);
            gm(v.has("by") && v.getAsJsonObject("by")
                .has(path()) ? Story.str(v.getAsJsonObject("by"), path()) : Story.str(v, "t"));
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

    /** Whether the night has a reason to bring this: "if" is one condition or a list of them, any of which is enough. */
    boolean comes(JsonObject event) {
        if (!event.has("if")) return true;
        if (!event.get("if")
            .isJsonArray()) return is(Story.str(event, "if"), null);
        for (JsonElement e : event.getAsJsonArray("if")) if (is(e.getAsString(), null)) return true;
        return false;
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
            if (!waylaid(id)) travel(id);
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
        } else if (kind.equals("prey")) {
            paid(id);
            advance();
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
            lair(l);
            l.remove("clinic");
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
        String own = path().equals("blood") ? "morgue" : path().equals("mercy") ? "refuge" : path().equals("grey") ? "opera" : "";
        if (!own.isEmpty() && !visited.contains(own) && !l.contains(own)) l.add(own);
        lair(l);
        locationVote(turn < 8 ? "Куда ведёт след?" : "Последняя поездка перед советом", l.toArray(new String[0]));
    }

    /** One more step on the way that the map of the progress shows. */
    private void track(String id) {
        used.add(id);
        route.add(new JsonPrimitive(turn + "|" + id));
    }

    private void plans() {
        later(60, () -> gmLine("council"));
        if (flags.contains("prey_bribe") || flags.contains("prey_job") && hunted()) { // he was somebody's business
            masq(1);
            later(400, () -> gmLine(flags.contains("prey_bribe") ? "prey_bribe" : "prey_failed"));
        }
        vote("plan", "План штурма «Олимпа»", Story.list("plans"), 150);
    }

    // ---------------------------------------------------------------- one more who breaks the Masquerade

    /** The culprit of this campaign, and the place where he can be found; "" while nobody has told the party of him. */
    private final JsonObject prey;
    private String preyAt = "";

    private boolean mission() {
        return mission != null || doom;
    }

    /** Known, and still at large. */
    private boolean hunted() {
        return !preyAt.isEmpty() && !flags.contains("prey_dead") && !flags.contains("prey_taken") && !flags.contains("prey_bribe");
    }

    /** One of his places where the party has not been, or "". */
    private String haunt() {
        List<String> l = new ArrayList<>();
        for (JsonElement e : prey.getAsJsonArray("places")) l.add(e.getAsString());
        for (String p : l) if (!visited.contains(p) && !p.equals(scene == null ? "" : scene.name) && OPEN.contains(p)) return p;
        for (String p : l) if (!visited.contains(p) && !p.equals(scene == null ? "" : scene.name)) return p;
        return "";
    }

    /** His address opens like any other. */
    private void lair(List<String> l) {
        if (hunted() && !visited.contains(preyAt) && !l.contains(preyAt)) l.add(preyAt);
    }

    /** What has become of him: known and job from the talks and the cards, dead, taken or bribe from the meeting. */
    private void prey(String what, Hero h) {
        if (what.equals("known") || what.equals("job")) {
            if (preyAt.isEmpty()) preyAt = haunt();
            flags.add("prey_known");
            flags.add("prey_" + what);
            log("Нарушитель Маскарада: " + Story.str(prey, "name") + ". Где искать: " + Story.str(Story.obj("places", preyAt), "name") + ".");
            return;
        }
        if (!hunted()) return;
        flags.add("prey_" + what);
        Actor a = keyed("prey");
        if (what.equals("bribe") && h != null) {
            h.items.add("vitae");
            take(h, Gear.find(rnd, 5, true));
        }
        if (!what.equals("dead") && a != null) {
            if (a.side == Actor.NEUTRAL && fight == null) withdraw(a);
            log(what.equals("taken") ? a.name + " сдаётся. За ним уже едет чёрная машина." : a.name + " исчезает раньше, чем вы успеваете обернуться.");
        }
    }

    /** He stands deep in the place, where he has always hunted. */
    private void lurk() {
        float[] best = null;
        Actor door = new Actor();
        door.x = scene.spawnX;
        door.z = scene.spawnZ;
        for (int k = 0; k < 400; k++) {
            float x = 2 + rnd.nextFloat() * (scene.w - 4), z = 2 + rnd.nextFloat() * (scene.d - 4);
            if (!scene.walkable(x, z) || gates(x, z)) continue;
            double way = way(door, x, z);
            boolean ok = true;
            for (Actor a : actors) ok &= a.dist(x, z) > (a.side == Actor.ENEMY ? 8 : 2);
            if (ok && way > 12 && way < 60 && stands(door, x, z)) {
                best = new float[] { x, z };
                break;
            }
        }
        if (best == null) best = free(scene.spawnX, scene.spawnZ, null);
        Actor a = spawn("prey", Story.str(prey, "model"), Story.str(prey, "name"), best[0], best[1], rnd.nextInt(360));
        embody(a, prey, false);
        arm(a, prey);
        a.still = true;
    }

    /** The employer keeps his word: the table chooses what to take. True when there is something to choose. */
    private boolean reward() {
        if (!flags.contains("prey_dead") && !flags.contains("prey_taken") || !flags.add("prey_paid")) return false;
        gmLine("prey_done");
        vote("prey", "Благодарность Двора", Story.list("prey"), 90);
        return true;
    }

    private void paid(String what) {
        Before was = new Before();
        int n = flags.contains("prey_more") ? 2 : 1; // the price that was agreed on
        if (what.equals("word")) masq(-1 - n);
        else for (Hero h : heroes.values()) for (int i = 0; i < n; i++) if (what.equals("blood")) h.items.add("vitae");
        else take(h, Gear.find(rnd, 4, i == 0));
        for (Hero h : heroes.values()) h.xp += flags.contains("prey_taken") ? 6 : 4; // one brought alive can be asked
        result("Благодарность Двора", "", was);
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
        if (type.isEmpty() && scene != null) type = Story.str(Story.obj("places", scene.name), "raid");
        float[] at = behind(far);
        if (at == null) return;
        if (!line.isEmpty()) log(line);
        fx("k", "sound", "s", "bang");
        String g = "raid" + nextId;
        for (int i = 0; i < n; i++) {
            float[] f = free(at[0], at[1], null);
            Actor a = foe(type.equals("police") ? new String[] { "police", "police2", "police3" }[i % 3] : type, g, f[0], f[1], 0);
            a.hunts = true;
            a.patrolX = at[2];
            a.patrolZ = at[3];
            go(a, at[2], at[3]);
        }
        dirty = true;
    }

    /** They wait until a fight or a talk is over, and then they still come. */
    private void comes(int n, String type, String line, double far) {
        if (scene == null || !ending.isEmpty()) return;
        int was = actors.size();
        if (fight == null) raid(n, type, line, far);
        if (scene != null && actors.size() == was) later(60, () -> comes(n, type, line, Math.max(6, far - 1)));
    }

    /** Where somebody can come from who was not here a minute ago, and whom he goes to; null when there is no such place now. */
    private float[] behind(double far) {
        if (scene == null || !phase.equals(SCENE) || !ending.isEmpty()) return null;
        List<Actor> up = new ArrayList<>();
        for (Hero h : heroes.values()) if (h.actor != null && !h.actor.down) up.add(h.actor);
        if (up.isEmpty()) return null;
        for (int k = 0; k < 140; k++) {
            double x = rnd.nextFloat() * scene.w, z = rnd.nextFloat() * scene.d;
            if (!scene.walkable(x, z)) continue;
            Actor to = up.get(0);
            for (Actor q : up) if (q.dist(x, z) < to.dist(x, z)) to = q;
            if (to.dist(x, z) < far || to.dist(x, z) > far + 14) continue;
            boolean open = false; // nobody steps out of thin air before their eyes
            for (Actor q : up) open |= k < 60 && far > 7 && scene.sees(x, z, q.x, q.z);
            if (open) continue;
            List<float[]> p = scene.path(x, z, to.x, to.z);
            if (p.isEmpty() || to.dist(p.get(p.size() - 1)[0], p.get(p.size() - 1)[1]) > 1.5) continue;
            return new float[] { (float) x, (float) z, (float) to.x, (float) to.z };
        }
        return null;
    }

    /** What is different here tonight. */
    private void surprise(String place, int party) {
        boolean cold = flags.remove("cold");
        int n = many(cold ? 2 : 1);
        twist = "";
        hunt();
        switch (cold ? 1 : rnd.nextInt(place.equals("roof") ? 3 : 5)) {
            case 1:
                stir(20 * (40 + rnd.nextInt(50)), () -> comes(n, "", "Патруль, о котором никто не предупреждал.", 16));
                break;
            case 2:
                stir(20 * (60 + rnd.nextInt(80)), () -> comes(n, "", "За вами шли от самого Элизиума.", 14));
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

    /** 0 nobody asks; 1 mortals with somebody to avenge, 2 the Archon and the blood hunt, 3 the assault group of the Inquisition, 4 the Technocracy and no way back. */
    private int level() {
        return doom || masq >= MASQ ? 4 : masq >= 8 ? 3 : masq >= 5 ? 2 : masq >= 1 ? 1 : 0;
    }

    /** Ten marks: nothing can be taken back, and there are only two ends left. */
    private boolean doom;
    private String posse = "";
    /** Whom their leader talks to; how many quiet places there have been since the last time. */
    private Hero asked;
    private int quiet;

    private Actor near(Actor a) {
        Actor to = null;
        for (Hero h : heroes.values()) if (h.actor != null && !h.actor.down && (to == null || h.actor.dist(a) < to.dist(a))) to = h.actor;
        return to;
    }

    private void doom() {
        doom = true;
        masq = MASQ;
        log("Маскарад пал. Теперь о вас знают все.");
        gmLine("masq4");
        dirty = true;
        for (Hero h : heroes.values()) {
            close(h);
            h.leaving = false;
        }
        asked = null;
        if (phase.equals(SCENE)) {
            if (leaveAt != Integer.MAX_VALUE) leaveAt = -1;
            later(20 * 10, this::dispatch);
            return;
        }
        later.clear();
        voteKind = null;
        mission = null;
        wish = "";
        String[] l = { "forest", "station", "metro", "clinic" };
        String to = l[rnd.nextInt(l.length)];
        later(20 * 9, () -> readyVote(to, "Бежать"));
    }

    /** They set out now, or as soon as there is quiet; whoever is on the way already is not sent twice. */
    private void dispatch() {
        if (scene == null || !ending.isEmpty() || wombTurn > 0 || held != null || level() == 0 || !doom && (mission != null || scene.name.equals("roof"))) return;
        boolean here = false;
        for (Actor a : actors) here |= !a.down && !posse.isEmpty() && a.group.equals(posse);
        if (here && !(doom && !posse.startsWith("tech"))) return;
        float[] at = fight != null || staged || falling ? null : behind(13);
        if (at == null && fight == null && !staged && !falling && doom) at = new float[] { (float) scene.spawnX, (float) scene.spawnZ, 0, 0 };
        if (at == null) {
            later(50, this::dispatch);
            return;
        }
        for (Actor a : actors) if (!posse.isEmpty() && a.group.equals(posse)) a.flee = true; // they make way for those
        JsonObject w = Story.list("hunt")
            .get(level() == 3 && flags.contains("aurora_off") ? 1 : level() - 1)
            .getAsJsonObject();
        String id = Story.str(w, "id");
        posse = id + nextId;
        flags.add("hunt_" + id);
        quiet = 0;
        found = true;
        asked = null;
        log(any(w, "t"));
        fx("k", "sound", "s", "alert");
        if (doom) for (Hero h : heroes.values()) if (h.actor != null && !h.actor.down) { // there is nothing left to save it for
            h.actor.hp = h.hp = h.actor.max;
            hunger(h, -2);
        }
        String[] men = any(w, "squads").split(" ");
        int n = Math.max(2, many(level() == 3 ? 2 : 1));
        for (int i = 0; i < n; i++) {
            float[] f = free(at[0], at[1], null);
            Actor a = foe(men[i < men.length ? i : 1 + (i - 1) % (men.length - 1)], posse, f[0], f[1], 0);
            a.key = "posse";
            a.side = Actor.NEUTRAL;
            a.hunts = true;
        }
        dirty = true;
    }

    private String any(JsonObject w, String k) {
        JsonArray l = w.getAsJsonArray(k);
        return l.get(rnd.nextInt(l.size()))
            .getAsString();
    }

    private JsonObject hunters() {
        for (JsonElement e : Story.list("hunt")) if (posse.startsWith(Story.str(e.getAsJsonObject(), "id"))) return e.getAsJsonObject();
        return null;
    }

    /** They walk after the party wherever it goes, say what they have come to say, and then there is a fight, whatever the answer was. */
    private void pursue() {
        if (posse.isEmpty()) return;
        List<Actor> up = new ArrayList<>();
        for (Actor a : actors) if (a.group.equals(posse) && !a.down && !a.flee) up.add(a);
        if (up.isEmpty()) {
            boolean last = doom && posse.startsWith("tech");
            posse = "";
            asked = null;
            if (last) conclude("hunted");
            else if (scene.name.equals("street")) {
                flags.add("road_clear");
                flags.add("key_street");
                gmLine("street_clear");
                log("Дорога свободна.");
                later(20 * 45, this::onward);
            }
            return;
        }
        if (asked != null) {
            Hero h = asked;
            close(h);
            assail(up, h.actor == null || h.actor.down ? near(up.get(0)) : h.actor);
            return;
        }
        Actor lead = up.get(0), to = near(lead);
        if (to == null) return;
        boolean face = lead.dist(to) < 4.6 && scene.sees(lead.x, lead.z, to.x, to.z);
        if (!face) {
            if (ticks % 20 == 0) for (Actor a : up) {
                a.rest = 0;
                if (a == lead || a.dist(lead) > 2.5 || a.dist(to) > 5) go(a, to.x, to.z);
            }
            return;
        }
        for (Actor a : up) {
            a.path.clear();
            a.face(to.x, to.z);
        }
        if (lead.side == Actor.ENEMY || to.beast) {
            assail(up, to);
            return;
        }
        Hero h = to.hero;
        for (Hero q : heroes.values()) if (h.auto && !q.auto && q.actor != null && !q.actor.down && q.actor.dist(lead) < 12) h = q;
        if (h.auto) {
            assail(up, to);
            return;
        }
        List<String> l = new ArrayList<>();
        for (JsonElement e : hunters().getAsJsonArray("talk")) if (!used.contains("n:" + e.getAsString())) l.add(e.getAsString());
        if (l.isEmpty()) for (JsonElement e : hunters().getAsJsonArray("talk")) l.add(e.getAsString());
        for (Hero q : heroes.values()) {
            q.pendingId = null;
            q.loot = null;
            if (q.actor != null) q.actor.path.clear();
        }
        close(h);
        asked = h;
        talk(h, lead, l.get(rnd.nextInt(l.size())));
    }

    private void assail(List<Actor> up, Actor to) {
        asked = null;
        if (to == null) return;
        for (Actor a : up) a.side = Actor.ENEMY;
        speak(up.get(0), any(hunters(), "cry"));
        startFight(up.get(0), to, posse);
    }

    /** The blood hunt is called: every dead of the city may drink the party, and most of them would like to. Those it has made its friends do not. */
    private boolean shuns(Actor a) {
        if (level() < 2 || a.human || a.down || a.side != Actor.NEUTRAL || a.hero != null || a.key == null || mission != null || wombTurn > 0 || held != null || a == ward || a.group.startsWith("raid") || a.key.equals("posse")) return false;
        if (Arrays.asList("prey", "captive", "rnd1_child", "firstborn", "barrelman", "prince", "baron", "marcus", "friend", "shade").contains(a.key) || a.kind.isEmpty() && cast(a) == null) return false;
        return !flags.contains(a.key + "_friend") && !flags.contains(a.key + "_ok") && !flags.contains(a.key + "_spare") && !(a.key.equals("rnd1_hermit") && flags.contains("hermit_friend")) && !(a.key.startsWith("rnd2_") && flags.contains("scout_friend")) && !(a.key.equals("kira") && flags.contains("bara_gift"));
    }

    private boolean shun(Actor a, Actor to) {
        if (!shuns(a)) return false;
        if (veiled(a, to)) {
            if (used.add("veil:" + a.key + turn)) speak(a, Story.list("veil")
                .get(rnd.nextInt(Story.list("veil")
                    .size()))
                .getAsString());
            return false;
        }
        speak(a, Story.list("shun")
            .get(rnd.nextInt(Story.list("shun")
                .size()))
            .getAsString());
        hostile(a);
        startFight(a, to, a.group);
        return true;
    }

    /** Where the party was going when it was stopped; whether the hunters have found it in the last place; whether they have just been beaten. */
    private String bound = "";
    private boolean found, rested;
    /** Whether anything has been given away in this place. */
    private boolean noisy;

    /** Those who have missed the party in one place wait for it on the way to the next. */
    private boolean waylaid(String place) {
        int l = level();
        if (l == 0 || doom || found || mission != null || visited.isEmpty() || rnd.nextInt(100) >= 15 + 15 * l + 20 * quiet) return false;
        waylay(place);
        return true;
    }

    private void waylay(String place) {
        bound = place;
        flags.add("waylaid");
        flags.remove("road_clear");
        flags.remove("key_street");
        travel("street");
    }

    private void onward() {
        if (scene == null || !scene.name.equals("street") || !ending.isEmpty() || leaveAt == Integer.MAX_VALUE) return;
        boolean busy = fight != null;
        for (Hero h : heroes.values()) busy |= h.node != null || h.loot != null;
        if (busy) later(40, this::onward);
        else backToTable();
    }

    /** Whether anybody is sent to this place; the longer it has been quiet, the likelier. */
    private void hunt() {
        int l = level();
        if (l == 0 || doom) return;
        if (rested) {
            rested = false;
            return;
        }
        if (rnd.nextInt(100) >= (l == 1 ? 35 : l == 2 ? 55 : 75) + 25 * quiet) {
            quiet++;
            return;
        }
        stir(20 * (25 + rnd.nextInt(50)), this::dispatch);
    }

    // ---------------------------------------------------------------- eyes and ears

    /** Whether the party has done anything here yet; until then the place does not know of it. What waits for that moment. */
    boolean stirred;
    private final List<Later> waiting = new ArrayList<>();

    /** So many ticks after the party has begun to move. */
    private void stir(int t, Runnable r) {
        if (stirred) {
            later(t, r);
            return;
        }
        Later l = new Later();
        l.at = t;
        l.what = r;
        waiting.add(l);
    }

    private void stirred() {
        if (stirred) return;
        boolean on = fight != null || !opened.isEmpty();
        for (Hero h : heroes.values()) on |= h.actor != null && h.actor.dist(h.actor.homeX, h.actor.homeZ) > 7;
        if (!on) return;
        stirred = true;
        for (Later l : waiting) later(l.at, l.what);
        waiting.clear();
    }

    /** Too near to where the party comes in. */
    boolean gates(double x, double z) {
        double d = Math.hypot(x - scene.spawnX, z - scene.spawnZ);
        return d < 11 || d < 18 && scene.sees(x, z, scene.spawnX, scene.spawnZ);
    }

    /** Nobody stands or walks where the party comes in: he keeps to the other end of his round, or to the nearest place farther off. */
    private void clearWay() {
        for (Actor a : actors) {
            if (a.side != Actor.ENEMY || bosses.contains(a)) continue;
            boolean here = gates(a.homeX, a.homeZ), there = gates(a.patrolX, a.patrolZ);
            if (here && !there) {
                a.homeX = a.patrolX;
                a.homeZ = a.patrolZ;
            } else if (here) {
                float[] best = null;
                double far = 1e9;
                for (int i = 0; i < 400; i++) {
                    double x = rnd.nextFloat() * scene.w, z = rnd.nextFloat() * scene.d, d = a.dist(x, z);
                    if (d >= far || !scene.walkable(x, z) || gates(x, z)) continue;
                    List<float[]> p = scene.path(a.x, a.z, x, z);
                    if (p.isEmpty() || Math.hypot(p.get(p.size() - 1)[0] - x, p.get(p.size() - 1)[1] - z) > 1) continue;
                    far = d;
                    best = new float[] { (float) x, (float) z };
                }
                if (best != null) {
                    a.homeX = a.patrolX = best[0];
                    a.homeZ = a.patrolZ = best[1];
                }
            } else {
                boolean by = there;
                double px = a.homeX, pz = a.homeZ;
                for (float[] q : scene.path(a.homeX, a.homeZ, a.patrolX, a.patrolZ)) for (double t = Math.hypot(q[0] - px, q[1] - pz), k = 0; ; k += 1.5) {
                    double m = t < 1e-6 ? 1 : Math.min(1, k / t);
                    by |= gates(px + (q[0] - px) * m, pz + (q[1] - pz) * m);
                    if (m < 1) continue;
                    px = q[0];
                    pz = q[1];
                    break;
                }
                if (by) {
                    a.patrolX = a.homeX;
                    a.patrolZ = a.homeZ;
                }
            }
            if (a.dist(a.homeX, a.homeZ) > 0.1) {
                float[] f = free(a.homeX, a.homeZ, a);
                a.x = f[0];
                a.z = f[1];
            }
        }
    }

    /** How far it is on foot; a shut door counts for four steps more. */
    /** Whether one can walk right up to this place, not only near it. */
    boolean stands(Actor from, double x, double z) {
        List<float[]> p = scene.path(from.x, from.z, x, z);
        return !p.isEmpty() && Math.hypot(p.get(p.size() - 1)[0] - x, p.get(p.size() - 1)[1] - z) < 0.8;
    }

    double way(Actor a, double x, double z) {
        Scene.Trail t = scene.trail(a.x, a.z, Collections.singletonList(new double[] { x, z }));
        return t == null ? 99 : t.length + (t.door == null ? 0 : 4);
    }

    /** Whoever hears it goes to look. Walls and shut doors muffle. */
    private void noise(Actor by, double far, String what) {
        if (fight != null || scene == null) return;
        boolean told = false;
        for (Actor e : actors) {
            if (e.side != Actor.ENEMY || e.down || e.rest > 200 || e.dist(by) > far || way(e, by.x, by.z) > far) continue;
            e.rest = 0;
            e.notice = Math.max(e.notice, 0.2F);
            go(e, by.x, by.z);
            fx("k", "alert", "id", e.id);
            if (!told) log(e.name + " слышит " + what + " и идёт проверить.");
            told = true;
        }
    }

    /** The first Tradition: those who keep it begin nothing where mortals would see it. The anarchs forget it when they have dead of their own. */
    boolean veiled(Actor e, Actor to) {
        JsonObject c = Story.obj("foes", e.kind);
        int n = c == null ? cast(e) != null && !e.human ? 2 : 0 : Gear.num(c, "veil", 0);
        if (level() > 1 && n > 0 && lured.computeIfAbsent(e.group.isEmpty() ? e.key : e.group, k -> ticks + 20 * 25) < ticks) return false; // the blood hunt does not wait for ever
        if (n == 0 || mission != null || wombTurn > 0 || scene.name.equals("roof") || to.beast || n == 1 && path().equals("blood")) return false;
        for (Actor a : actors) if (a.hero == null && !a.down && (innocent(a) || "watch".equals(a.key) || a.kind.startsWith("police") || a.kind.equals("guard")) && a.human && !a.group.equals(e.group.isEmpty() ? "-" : e.group)) for (Actor q : new Actor[] { e, to }) if (a.dist(q) < 10 && scene.sees(a.x, a.z, q.x, q.z)) return true;
        return false;
    }

    private final Map<String, Integer> lured = new java.util.HashMap<>();
    /** How many of the dead the party has put to ash, how often it has struck those who did nothing. */
    private int fangs, provoked;

    /** While no blood hunt is called, one of the dead has no duty to touch the party: it depends on what he has heard of it whether he strikes, warns, talks or looks away. */
    private boolean wary(Actor e, Actor who) {
        if (e.human || level() > 1 || mission != null || wombTurn > 0 || e.hunts || who.beast || e.search > ticks || e.group.isEmpty() || e.group.startsWith("raid") || "roof court pier hearth womb street".contains(scene.name) || watch.containsKey(e.group)) return false;
        for (Actor a : actors) if (a.group.equals(e.group) && !a.down && a.hero == null) {
            if (a == e && (Story.obj("foes", a.kind) == null || !Story.obj("foes", a.kind)
                .has("veil")) || a.chief || a.beast || a.starved()) return false; // his servants do as he does
        }
        if (!used.add("mood:" + e.group + turn)) return false;
        String p = path();
        int anger = 20 + masq * 4 + 12 * Math.min(3, fangs) + 8 * Math.min(3, provoked) + (flags.contains("innocent") ? 15 : 0) + (p.equals("blood") ? 40 : p.equals("grey") ? 10 : p.equals("mercy") ? -15 : 0), r = rnd.nextInt(100);
        if (r < anger) return false;
        r = (r - anger) * 100 / Math.max(1, 100 - anger);
        e.notice = 0;
        if (r < 35) {
            talks.add(e.group);
            warn(e, who);
        } else {
            warn(e, who);
            if (r >= 65) {
                passed.add(e.group);
                watch.get(e.group)[0] = 0;
                for (Actor a : actors) if (a.group.equals(e.group)) {
                    a.path.clear();
                    a.rest = 40;
                }
                log(e.name + " отводит глаза.");
            }
        }
        return true;
    }

    /** Looks around: whom he sees he notices not at once, the farther the slower. True when he is sure. */
    private boolean notices(Actor e) {
        Actor seen = null;
        for (Hero h : heroes.values()) if (h.actor != null && !h.actor.down && (seen == null || h.actor.dist(e) < seen.dist(e)) && spots(e, h.actor)) seen = h.actor;
        if (seen == null) {
            e.notice = Math.max(0, e.notice - 0.012F);
            return false;
        }
        double d = seen.dist(e);
        boolean first = e.notice < 0.3F;
        e.notice += (float) (0.8 * (d < 2.5 ? 0.12 : 0.055 - 0.0035 * d) * (seen.sneak ? 0.55 : 1) * (e.search > ticks ? 1.6 : 1));
        if (first && e.notice >= 0.3F) { // he stops and looks closer
            e.path.clear();
            e.rest = Math.max(e.rest, 30);
            e.face(seen.x, seen.z);
        }
        if (e.notice < 1) return false;
        if (wary(e, seen)) return true;
        if (veiled(e, seen)) {
            e.notice = 0.9F;
            e.face(seen.x, seen.z);
            if (d > 7) {
                e.rest = 0;
                if (e.path.isEmpty()) go(e, seen.x, seen.z);
            } else {
                e.path.clear();
                e.rest = 20;
            }
            if (used.add("veil:" + e.group + turn)) {
                fx("k", "alert", "id", e.id);
                log(e.name + " узнаёт вас, но рядом смертные.");
                speak(e, Story.list("veil")
                    .get(rnd.nextInt(Story.list("veil")
                        .size()))
                    .getAsString());
            }
            return false;
        }
        e.notice = 0;
        int n = Math.max(1, (int) Math.round(d));
        String who = seen.name, why = seen.beast ? "Зверя не скрыть" : e.search > ticks ? "вас искали" : seen.sneak ? "вы крались у него на виду" : seen.moving() ? "вы шли в открытую" : "вы стояли на виду";
        log(e.name + " замечает: " + who + ", шагов " + n + ", " + why + ".");
        if (warns(e) || parley(e)) warn(e, seen);
        else {
            fx("k", "alert", "id", e.id);
            JsonObject c = Story.obj("foes", e.kind);
            if (path().equals("blood") && c != null && c.has("talks")) speak(e, Story.list("known")
                .get(rnd.nextInt(Story.list("known")
                    .size()))
                .getAsString());
            startFight(e, seen, e.group);
        }
        return true;
    }

    boolean held() {
        return held != null;
    }

    /** Out of the fight: for a while nobody knows where he is. */
    void slip(Hero h) {
        h.slip = ticks + 20 * 10;
        h.actor.sneak = true;
        h.actor.path.clear();
        noise("whoosh", h.actor.x, h.actor.z);
        log(h.name + " выходит из боя.");
    }

    /** The others are left without a foe: they catch their breath and look for those who ran. */
    private void search(Fight f) {
        Hero to = null;
        for (Hero h : f.fled) if (h.actor != null && !h.actor.down) to = h;
        List<Actor> l = f.foes();
        if (to == null || l.isEmpty()) return;
        for (Actor a : l) {
            a.hp += (a.max - a.hp) / 2;
            a.notice = 0;
            a.search = ticks + 20 * 45;
            a.mad = a.charm = false;
            a.sheet.buffs.clear();
            sync(a.sheet);
            watch.computeIfAbsent(a.group, k -> new int[2])[1] = 9;
            a.rest = 20 * 3;
            if (!a.still) go(a, to.actor.x, to.actor.z);
        }
        log("Место поднято по тревоге: вас ищут.");
    }

    // ---------------------------------------------------------------- people in the street

    static boolean innocent(Actor a) {
        return a.key != null && (a.key.startsWith("civ") || a.key.startsWith("dancer") || a.key.equals("rnd1_photo"));
    }

    /** How much of a wound of this kind gets through the skin of this one: 1 is as usual. */
    static float through(Actor a, String how) {
        JsonObject c = a.hero != null ? null : Story.obj("foes", a.kind.isEmpty() ? a.model : a.kind);
        for (JsonObject q : new JsonObject[] { c, a.sheet.faction() }) if (q != null && q.has("res") && q.getAsJsonObject("res")
            .has(how)) return q.getAsJsonObject("res")
                .get(how)
                .getAsFloat();
        return 1;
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
        soothe(a);
        if (!a.flee) {
            a.still = a.sitting = false;
            a.flee = true;
            a.rest = 0;
            a.path.addAll(scene.path(a.x, a.z, scene.spawnX, scene.spawnZ));
        }
        note(h, a.name + " уходит.");
    }

    /** An order to all who stand near, by the blood; or only a hard word to one of them. */
    private void order(Hero h, Actor a) {
        if (a.down || a.side != Actor.NEUTRAL || !a.human || !innocent(a)) return;
        if (h.disc()) {
            pay(h, h.born(0));
            glow(h, a);
            for (Actor q : new ArrayList<>(actors)) if (!q.down && innocent(q) && q.side == Actor.NEUTRAL && q.dist(a) < 4 && scene.sees(a.x, a.z, q.x, q.z)) away(h, q);
            return;
        }
        Roll r = roll(h, h.name, "Прогнать: Харизма", h.stat(2) + h.dice(4) - Math.min(3, h.stain), 2);
        if (r.beast && beast(h)) return;
        if (r.won) away(h, a);
        else {
            note(h, a.name + " смотрит на твои зубы.");
            a.saw = 2;
            a.panic = true;
        }
    }

    /** The dead are seen too. */
    private void bodies() {
        for (Actor b : new ArrayList<>(actors)) if (b.down && b.hero == null && !b.model.equals("deer")) for (Actor a : actors) {
            if (a.down || a.side != Actor.NEUTRAL || a.panic || a.flee || a.calmed || !innocent(a) || a.dist(b) > 7 || !scene.sees(a.x, a.z, b.x, b.z) || !used.add("saw:" + a.key + ":" + b.id)) continue;
            boolean dry = bitten.contains(b);
            alarm(a, dry ? 2 : 1);
            log(a.name + (dry ? " находит тело без капли крови и бежит!" : " находит тело и бежит!"));
            return;
        }
    }

    private void alarm(Actor a, int what) {
        a.saw = Math.max(a.saw, what);
        if (a.panic) return;
        a.panic = true;
        a.rest = 0;
        a.still = a.sitting = false;
        a.path.clear();
        fx("k", "alert", "id", a.id, "s", "scream");
    }

    // ---------------------------------------------------------------- guards who talk first

    /** Mortals on their shift do not shoot at strangers at once, where nobody has told them of vampires. */
    private boolean warns(Actor e) {
        if (level() > 1 && !e.human) return false; // the blood hunt
        if (path().equals("blood")) return false; // those who are known to kill are not asked for their papers
        if (mission != null || wombTurn > 0 || e.group.startsWith("raid") || e.group.isEmpty() || "roof court pier den bridge hearth".contains(scene.name)) return false;
        for (Actor a : actors) if (a.group.equals(e.group) && !a.down && a.hero == null) {
            JsonObject c = Story.obj("foes", a.kind);
            if (c == null || !c.has("warn")) return false;
        }
        return !watch.containsKey(e.group) || watch.get(e.group)[1] < 2;
    }

    /** Armed people who have come to kill may still listen, once, unless the party is known for its dead. */
    private boolean parley(Actor e) {
        String p = path();
        if (level() > 1 && !e.human || e.hunts || p.equals("blood") || mission != null || wombTurn > 0 || e.group.isEmpty() || "roof court pier hearth womb".contains(scene.name) || watch.containsKey(e.group)) return false;
        for (Actor a : actors) if (a.group.equals(e.group) && !a.down && a.hero == null) {
            JsonObject c = Story.obj("foes", a.kind);
            if (c == null || !c.has("talks") || a.chief || a.beast || a.starved()) return false;
        }
        return used.add("parley:" + e.group + turn) && rnd.nextInt(100) < (p.equals("mercy") ? 55 : 30) && talks.add(e.group);
    }

    /** For the tests: what this group has chosen to do instead of a fight. */
    String calls(Actor a) {
        return passed.contains(a.group) ? "pass" : talks.contains(a.group) ? "talk" : "warn";
    }

    /** Groups that listen, whose talk is not about papers. */
    private final Set<String> talks = new HashSet<>();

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
        String mood = talks.contains(e.group) ? "talk" : w[1] == 1 && used.contains("mood:" + e.group + turn) ? "warn" : "";
        JsonArray l = e.human || mood.isEmpty() ? Story.list(talks.contains(e.group) ? "parley" : "warns") : Story.ROOT.getAsJsonObject("mood")
            .getAsJsonArray(mood);
        speak(e, l.get(rnd.nextInt(l.size()))
            .getAsString());
        log(talks.contains(e.group) ? e.name + (e.human ? " держит вас на прицеле, но не стреляет." : " хочет поговорить.") : e.name + " требует уйти.");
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
        if (fight == null && !paused()) for (Actor a : actors) if ("watch".equals(a.key) && !a.group.isEmpty() && !a.down && a.side == Actor.NEUTRAL && a.dist(h.actor) < 8 && spots(a, h.actor)) {
            log(a.name + " видит вашу руку на чужом замке.");
            speak(a, "Руки! Руки, чтобы я видел!");
            angry(a, h.actor);
            return true;
        }
        return false;
    }

    // ---------------------------------------------------------------- doorkeepers, and those who see a hand on what is not its own

    /** What a doorkeeper has against the party in this place: 0 how often they were inside uninvited, 1 when he may speak again, 2 when they have to be out, 3 hands on the lock, 4 words at the door, 5 till when he remembers whom he has seen at the open door. */
    private final Map<String, int[]> posts = new java.util.HashMap<>();
    /** How much the people here have already seen the party do: a lock counts for two, a box for one. */
    int wrongs;

    private boolean keeps(Actor a) {
        JsonObject c = a.hero != null || a.down || a.panic || a.flee || a.side != Actor.NEUTRAL ? null : cast(a);
        return c != null && c.has("post") && !flags.contains(Story.str(c, "pass"));
    }

    private static String any(JsonObject c, String k, int n) {
        JsonArray l = c.getAsJsonArray(k);
        return l.get(Math.min(n, l.size() - 1))
            .getAsString();
    }

    private void posts() {
        for (Actor a : actors) if (keeps(a)) {
            JsonObject c = cast(a);
            int[] p = posts.computeIfAbsent(a.key, k -> new int[6]);
            boolean busy = false;
            Hero in = null, at = null;
            for (Hero h : heroes.values()) {
                busy |= h.partner == a;
                if (!free(h) || h.actor.hidden) continue;
                boolean sees = spots(a, h.actor);
                if (indoors(h.actor.x, h.actor.z)) {
                    if ((sees || Math.max(p[2], p[5]) > ticks && a.dist(h.actor) < 14) && (in == null || a.dist(h.actor) < a.dist(in.actor))) in = h;
                } else if (sees) for (String d : Story.str(c, "post")
                    .split(" ")) {
                    Scene.Thing t = scene.thing(d);
                    if (t == null || h.actor.dist(t.x, t.z) > 2.6) continue;
                    if (opened.contains(d)) p[5] = ticks + 20 * 15;
                    else at = h;
                }
            }
            if (busy) continue;
            a.rest = Math.min(a.rest, 10);
            if (in != null) {
                Actor who = in.actor;
                if (p[0] > 1 || p[0] == 1 && p[2] > 0 && p[2] < ticks) {
                    enough(a, who, c);
                    return;
                }
                if (a.dist(who) > 2.4) go(a, who.x + (a.x - who.x) / a.dist(who) * 1.6, who.z + (a.z - who.z) / a.dist(who) * 1.6);
                else {
                    a.path.clear();
                    a.face(who.x, who.z);
                    if (p[0] == 0) {
                        p[0] = 1;
                        p[2] = ticks + 20 * 25;
                        who.path.clear();
                        in.pendingId = null;
                        used.add("hail:" + a.key);
                        talk(in, a, Story.str(c, "inside"));
                    }
                }
                return;
            }
            if (p[0] == 1 && p[2] > 0) { // out again; the next time he does not ask
                boolean left = true;
                for (Hero h : heroes.values()) left &= h.actor == null || h.actor.down || !indoors(h.actor.x, h.actor.z);
                if (left) {
                    p[0] = 2;
                    p[2] = 0;
                }
            }
            if (at != null) {
                a.face(at.actor.x, at.actor.z);
                if (!used.contains("hail:" + a.key) || p[1] > ticks) continue; // the first talk comes by itself
                p[1] = ticks + 20 * 11;
                if (p[4] >= c.getAsJsonArray("barks")
                    .size()) {
                    enough(a, at.actor, c);
                    return;
                }
                speak(a, any(c, "barks", p[4]++));
                Scene.Thing t = scene.thing(Story.str(c, "post")
                    .split(" ")[0]);
                if (a.dist(at.actor) < 8 && t != null && a.dist(t.x, t.z) < 6) go(a, (t.x + at.actor.x) / 2, (t.z + at.actor.z) / 2);
            } else if (a.path.isEmpty() && a.dist(a.homeX, a.homeZ) > 1.2) go(a, a.homeX, a.homeZ);
        }
    }

    /** He has nothing against a fight, and those behind the door hear him. */
    private void enough(Actor a, Actor who, JsonObject c) {
        a.path.clear();
        speak(a, any(c, "enough", rnd.nextInt(3)));
        log(a.name + " больше не разговаривает.");
        noise(a, 16, "крик у двери");
        hostile(a);
        startFight(a, who, a.group);
    }

    /** A hand on the door in front of him who stands there; true when he has stopped it. */
    private boolean barred(Hero h, Scene.Thing t) {
        if (fight != null || mission != null) return false;
        for (Actor a : actors) if (keeps(a) && (" " + Story.str(cast(a), "post") + " ").contains(" " + t.id + " ") && spots(a, h.actor)) {
            int[] p = posts.computeIfAbsent(a.key, k -> new int[6]);
            used.add("hail:" + a.key);
            if (p[3]++ == 0) talk(h, a, Story.str(cast(a), "stop"));
            else enough(a, h.actor, cast(a));
            return true;
        }
        return false;
    }

    /** People who live here do not look on in silence: a question, a warning, and then somebody calls. Again and again, not only the first time. */
    void wrong(Hero h, String what) {
        if (fight != null || mission != null || wombTurn > 0 || held != null || scene == null || h.actor == null) return;
        Actor by = null;
        for (Actor a : actors) {
            if (a.hero != null || a.down || a.panic || a.flee || a.calmed || !a.human || a.side != Actor.NEUTRAL || a == ward || "watch posse friend".contains(a.key == null ? "-" : a.key) || a.model.equals("deer") || !innocent(a) && cast(a) == null) continue;
            boolean busy = false;
            for (Hero q : heroes.values()) busy |= q.partner == a;
            if (!busy && spots(a, h.actor) && (by == null || a.dist(h.actor) < by.dist(h.actor))) by = a;
        }
        if (by == null) return;
        int was = wrongs;
        wrongs += what.equals("lock") ? 2 : 1;
        int step = wrongs < 3 ? 0 : wrongs < 6 ? 1 : 2;
        by.face(h.actor.x, h.actor.z);
        by.rest = Math.max(by.rest, 40);
        by.path.clear();
        JsonArray l = Story.ROOT.getAsJsonObject("wrong")
            .getAsJsonArray(what)
            .get(step)
            .getAsJsonArray();
        speak(by, l.get(rnd.nextInt(l.size()))
            .getAsString());
        if (step < 2) return;
        JsonObject c = cast(by);
        if (c != null && c.has("post")) {
            enough(by, h.actor, c);
            return;
        }
        if (was < 6 || rnd.nextInt(3) == 0) {
            log(by.name + " зовёт на помощь.");
            if (Story.ROOT.getAsJsonObject("crowd")
                .has(scene.name) && !scene.name.equals("forest") && used.add("called:" + scene.name + turn)) crime(1);
            else for (Actor e : actors) if (e.side == Actor.ENEMY && !e.down && e.rest < 200 && e.dist(h.actor) < 24) {
                e.rest = 0;
                go(e, h.actor.x, h.actor.z);
            }
        }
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
            mission = turned(m);
            turn(TURNS);
            gm(Story.str(mission, "table"));
            later(120, () -> readyVote(Story.str(m, "place"), "Последний час"));
        });
        dirty = true;
    }

    /** The same errand told otherwise when somebody has not lived to see it. */
    private JsonObject turned(JsonObject m) {
        if (level() > 1 && m.has("seen")) {
            JsonObject q = new JsonObject();
            for (Map.Entry<String, JsonElement> e : m.entrySet()) if (!e.getKey()
                .equals("seen")) q.add(e.getKey(), e.getValue());
            q.add("table", m.get("seen"));
            m = q;
        }
        if (!m.has("alt") || !is(Story.str(m.getAsJsonObject("alt"), "if"), null)) return m;
        JsonObject n = new JsonObject();
        for (Map.Entry<String, JsonElement> e : m.entrySet()) n.add(e.getKey(), e.getValue());
        for (Map.Entry<String, JsonElement> e : m.getAsJsonObject("alt")
            .entrySet()) n.add(e.getKey(), e.getValue());
        return n;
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
        if (kill) actors.removeIf(a -> "prince baron".contains(String.valueOf(a.key)) && a.key.equals(Story.str(mission, "to")));
        int i = 0;
        for (String b : Story.str(mission, "boss")
            .split(" ")) {
            float[] p = free(x + i * 2, z + (kill || !scene.name.equals("court") ? i : 7), null);
            Actor a = foe(b.equals("patron") ? patron + "_boss" : b, "boss", p[0], p[1], 0);
            a.still = true;
            bosses.add(a);
            i++;
        }
        for (int n = many(0) + (level() > 2 ? 1 : 0); n > 0; n--) { // the whole city knows where to look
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
            embody(ward, Story.obj("cast", "marcus"), false);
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
        if (mission.has("last")) { // he takes it himself
            if (keyed(to) == null || keyed(to).down) conclude(to.equals("prince") ? "monster" : "baron");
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

    /** The player is away: the hero walks after the nearest of those who are not. */
    private void tag(Hero h) {
        Actor a = h.actor, to = null;
        for (Hero q : heroes.values()) if (q != h && !q.auto && q.actor != null && !q.actor.down && !q.actor.beast && (to == null || q.actor.dist(a) < to.dist(a))) to = q.actor;
        h.pendingId = null;
        if (to == null) return;
        a.sneak = to.sneak;
        if (a.dist(to) < 3) a.path.clear();
        else if (a.dist(to) > 4.5) go(a, to.x, to.z);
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

    private JsonObject cast(Actor a) {
        String k = a.key == null ? "" : a.key;
        if (k.equals("prey")) return prey;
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
            boolean ok = scene.walkable(a[0], a[1]) && scene.walkable(a[2], a[3]) && Math.hypot(a[0] - scene.spawnX, a[1] - scene.spawnZ) > 7;
            for (Actor b : actors) ok &= b.dist(a[0], a[1]) > 1.2;
            if (!ok) continue;
            Actor one = civ(a[0], a[1], a[2], a[3]);
            n++;
            if (n < q[0] && rnd.nextInt(5) < 2) n += pair(one);
        }
        String w = Story.str(Story.ROOT.getAsJsonObject("crowd"), place);
        if (w.isEmpty()) return;
        List<String> on = Arrays.asList(w.split(" "));
        int n = Integer.parseInt(on.get(0)) + rnd.nextInt(2);
        for (int i = 0; i < 400 && n > 0; i++) {
            float[] p = street(on), q = street(on);
            if (p == null || q == null) continue;
            boolean ok = Math.hypot(p[0] - scene.spawnX, p[1] - scene.spawnZ) > 8 && Math.hypot(p[0] - q[0], p[1] - q[1]) > 4;
            for (Actor a : actors) ok &= a.dist(p[0], p[1]) > (a.side == Actor.ENEMY ? 7 : 1.5);
            if (!ok) continue;
            List<float[]> l = scene.path(scene.spawnX, scene.spawnZ, p[0], p[1]);
            if (l.isEmpty() || Math.hypot(l.get(l.size() - 1)[0] - p[0], l.get(l.size() - 1)[1] - p[1]) > 1) continue;
            Actor one = civ(p[0], p[1], q[0], q[1]);
            n--;
            if (n > 0 && rnd.nextInt(5) < 2) n -= pair(one);
        }
    }

    /** Not everybody walks alone at night. */
    private int pair(Actor a) {
        float[] p = free(a.x + 0.8, a.z, a);
        if (a.dist(p[0], p[1]) > 2.5) return 0;
        civ(p[0], p[1], (float) a.patrolX, (float) a.patrolZ).mate = a;
        return 1;
    }

    /** Hair, skin and clothes of this one: the same for all who look at him. */
    private static final String[] MALE = { "5678", "1234" }, FEMALE = { "3455", "234567" };

    private static String guise(int id, String model) {
        java.util.Random r = new java.util.Random(id * 7919L);
        boolean w = " civ2 civ6 civ9 civ10 civ12 civ14 ".contains(" " + model + " "), hat = " civ3 civ7 civ8 civ10 civ15 civ16 ".contains(" " + model + " ");
        String[] l = w ? FEMALE : MALE;
        return "@00" + (hat ? '0' : l[0].charAt(r.nextInt(l[0].length()))) + (model.equals("civ10") ? '0' : l[1].charAt(r.nextInt(l[1].length()))) + (r.nextInt(3) == 0 ? 0 : 2 + r.nextInt(4)) + (w ? 0 : new int[] { 0, 0, 1, 3 }[r.nextInt(4)]) + "~" + r.nextInt(10);
    }

    private Actor civ(float x, float z, float px, float pz) {
        JsonArray who = Story.list("civs"), c = who.get(rnd.nextInt(who.size()))
            .getAsJsonArray();
        Actor a = spawn("civ" + nextId, c.get(0)
            .getAsString(), c.get(1)
                .getAsString(), x, z, rnd.nextInt(360));
        embody(a, cast(a), false);
        a.patrolX = px;
        a.patrolZ = pz;
        a.rest = rnd.nextInt(160);
        if (rnd.nextInt(4) == 0) a.pocket.add("blood");
        if (rnd.nextInt(4) == 0) a.bag.add(Gear.roll(rnd, Story.list("dress")
            .get(rnd.nextInt(Story.list("dress")
                .size()))
            .getAsString(), 0));
        a.look = guise(a.id, a.model);
        return a;
    }

    private float[] street(List<String> on) {
        float x = 1 + rnd.nextFloat() * (scene.w - 2), z = 1 + rnd.nextFloat() * (scene.d - 2);
        String tex = "";
        for (Scene.Floor q : scene.floors) if (x > q.x0 && x < q.x1 && z > q.z0 && z < q.z1) tex = q.tex;
        return on.contains(tex) && scene.walkable(x, z) ? new float[] { x, z } : null;
    }

    /** Something no mortal should see. Whoever has seen it runs to tell the others; the party may still catch and calm him. */
    int seen(Actor by, String what, double far) {
        return seen(by, what, far, what.equals("драку") || what.equals("стрельбу") ? 0 : 2);
    }

    /** kind: 0 a brawl, people only hide until it is over; 1 a crime for the police; 2 a breach of the Masquerade. */
    int seen(Actor by, String what, double far, int kind) {
        if (scene == null || wombTurn > 0 || !phase.equals(SCENE)) return 0;
        if (by.hero != null) filmed(by, kind); // a brawl is nothing for the city
        double r = far * (by.hero == null ? 1 : Math.max(0.4, 1 - 0.2 * by.hero.bonus("quiet")));
        int ran = 0;
        Actor shift = null;
        for (Actor a : actors) {
            if ("watch".equals(a.key) && !a.group.isEmpty() && a.side == Actor.NEUTRAL && !a.down && (a.human || what.equals("расправу")) && a.dist(by) <= r && scene.sees(a.x, a.z, by.x, by.z)) shift = a;
            if (a.side != Actor.NEUTRAL || a.down || a.calmed || (a.panic ? a.saw >= kind : a.flee) || !a.human || !innocent(a)) continue;
            if (a.dist(by) > r || !scene.sees(a.x, a.z, by.x, by.z)) continue;
            boolean busy = false;
            for (Hero h : heroes.values()) busy |= h.partner == a;
            if (busy) continue;
            alarm(a, kind);
            if (kind > 0 && ran++ == 0) log(a.name + " видит " + what + " и бежит! " + (kind > 1 ? "Это уже Маскарад. Догоните, пока не поздно." : "Догоните, пока не позвонил в полицию."));
        }
        if (ran > 1) log("Свидетелей: " + ran + ".");
        if (shift != null) { // whoever was talked round changes his mind
            Actor g = shift;
            later(1, () -> { if (scene != null && !g.down && g.side == Actor.NEUTRAL && !by.down) angry(g, by); });
        }
        return ran;
    }

    // ---------------------------------------------------------------- things

    static final List<String> PROF = Arrays.asList("guns", "melee", "brawl", "stealth", "will");

    int beat() {
        return (int) beat;
    }

    void tellOne(Hero h, String kind, JsonObject o) {
        out.send(h.id, kind, o);
    }

    /** Money, prices and those who trade at night. */
    final Trade trade = new Trade(this);

    /** A plain thing goes into the pocket, a thing to wear is rolled. */
    void give(Hero h, String id) {
        if (Gear.is(id)) {
            take(h, Gear.roll(rnd, id, 3, h.node != null && h.node.startsWith("loot_") ? 1 : 2));
            return;
        }
        if (id.equals("cash")) {
            trade.purse(h);
            return;
        }
        h.items.add(id);
        if (Arrays.asList("archive", "panpass", "ticket")
            .contains(id)) used.add("i:" + id);
        note(h, "Получено: " + Story.item(id));
        if (h.actor != null) dress(h.actor);
        if (id.equals("flash")) openFlash(h);
        dirty = true;
    }

    boolean take(Hero h, Gear g) {
        h.bag.add(g);
        if (g.slot != Gear.PART && auto(h, g, false)) refresh(h);
        note(h, "Получено: " + g.name + (h.wears(g) ? " (надето)" : ""));
        refresh(h);
        return true;
    }

    /** Finds a hand or a place for a thing. force: other things may be taken off for it. */
    private boolean auto(Hero h, Gear g, boolean force) {
        if (g.slot > 1) {
            int at = g.slot == Gear.RING && h.worn[Gear.RING] != null && h.worn[Gear.RING + 1] == null ? Gear.RING + 1 : g.slot;
            if (h.worn[at] != null && !force) return false;
            return put(h, g, at, force);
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
        if (g != null && g.slot == Gear.PART) {
            note(h, "Это крепят на оружие: правая кнопка по оружию, «Модифицировать».");
            return false;
        }
        if (g == null || !on && !h.wears(g) || on && h.wears(g) && (at < 0 || h.worn[at] == g)) return false;
        if (on) {
            if (at >= 0 && (at >= Gear.SLOTS || !Gear.goes(g.slot, at))) return false;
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
        if (h.actor != null) noise("click", h.actor.x, h.actor.z);
        refresh(h);
        return true;
    }

    /** One hand or both; a thing out of the bag is taken into the hand at once. */
    boolean grip(Hero h, int id, boolean both) {
        Gear g = h.gear(id);
        if (g == null || !Gear.grip(g.base)) return false;
        if (!both && h.must(g)) {
            note(h, "Одной рукой не удержать: нужна Сила " + (Gear.heavy(g.base) - g.get("light")) + ".");
            return false;
        }
        boolean had = h.wears(g);
        if (had && g.both == both || !had && !equip(h, id, true, -1)) return false;
        g.both = both;
        if (both) for (int i = 0; i < 2; i++) if (h.worn[i] != g) h.worn[i] = null;
        if (h.actor != null) noise("click", h.actor.x, h.actor.z);
        refresh(h);
        return true;
    }

    // ---------------------------------------------------------------- parts of weapons

    /** A weapon he may work on: his own, or one on the body he searches. */
    private Gear bench(Hero h, int id) {
        Gear g = h.gear(id);
        if (g == null && h.loot != null) for (Gear q : h.loot.bag) if (q.id == id) g = q;
        return g != null && g.slot < 2 ? g : null;
    }

    /** Takes one part off, or all of them. */
    private boolean strip(Hero h, Gear g, Gear one) {
        List<Gear> l = one == null ? new ArrayList<>(g.parts) : java.util.Collections.singletonList(one);
        for (Gear p : l) if (g.parts.remove(p)) {
            h.bag.add(p);
            note(h, "Снято: " + p.name + ".");
        }
        return !l.isEmpty();
    }

    /** Fixes a part of his bag to a weapon, or takes it off into the bag. */
    void mod(Hero h, int weapon, int part, boolean on) {
        Gear g = bench(h, weapon);
        if (g == null) return;
        if (on) {
            Gear p = h.gear(part);
            if (p == null || p.slot != Gear.PART) return;
            if (!Gear.suits(p.base, g.base) || g.junk) {
                note(h, "Сюда это не крепится.");
                return;
            }
            Gear was = g.fix(p);
            h.bag.remove(p);
            if (was != null) h.bag.add(was);
            note(h, g.name + ": " + p.name + ".");
        } else {
            Gear p = null;
            for (Gear q : g.parts) if (q.id == part) p = q;
            if (p == null || !strip(h, g, p)) return;
        }
        for (int i = 0; i < 2; i++) if (h.worn[i] == g && h.fit(g, h.worn[1 - i])
            .get("ban")
            .getAsBoolean()) { // without the tape it is too heavy again
                h.worn[i] = null;
                note(h, "Теперь это не удержать: " + g.name + ".");
            }
        if (h.wears(g) && h.must(g)) {
            g.both = true;
            for (int i = 0; i < 2; i++) if (h.worn[i] != g) h.worn[i] = null;
        }
        if (h.actor != null) noise("click", h.actor.x, h.actor.z);
        if (h.loot != null) showLoot(h.loot);
        refresh(h);
    }

    private static int drop(String k) {
        return Gear.num(Story.ROOT.getAsJsonObject("drop"), k, 0);
    }

    private boolean luck(String k) {
        return rnd.nextInt(100) < drop(k);
    }

    /** What the things change in the one who wears them. */
    private void refresh(Hero h) {
        Actor a = h.actor;
        if (a != null) {
            dress(a);
            if (!a.down) h.hp = a.hp = Math.min(a.hp, a.max);
        } else h.hp = Math.min(h.hp, h.max());
        dirty = true;
    }

    /** What a foe has on him: the weapon can be seen, the rest is found on the body. */
    private void arm(Actor a, JsonObject c) {
        String w = Story.str(c, "w");
        boolean boss = a.chief;
        Gear u = Gear.unique(a.model);
        if (u != null) a.bag.add(u);
        else if (!w.isEmpty()) {
            String[] l = w.split(" ");
            a.bag.add(Gear.roll(rnd, l[rnd.nextInt(l.length)], boss ? 4 : 0, boss ? 3 : 2));
        }
        for (Gear g : a.bag) for (int i = boss ? 2 + rnd.nextInt(2) : luck("part") ? 1 : 0; i > 0; i--) { // those with a name never go without
            Gear p = g.find(rnd, boss ? 4 : 0, boss ? 3 : 1);
            if (p != null) g.fix(p);
        }
        StringBuilder look = new StringBuilder();
        for (Gear g : a.bag) if (g.slot < 2) {
            look.append(look.length() > 0 ? "," : "")
                .append(g.shown())
                .append(Gear.grip(g.base) && a.id % 2 == 0 ? ".2" : "");
        }
        if (yields(a) && rnd.nextInt(2) == 0) a.pocket.add("cash");
        if (yields(a) && rnd.nextInt(10) < (boss ? 8 : 3)) {
            List<String> all = new ArrayList<>();
            for (Map.Entry<String, JsonElement> e : Story.ROOT.getAsJsonObject("gear")
                .entrySet()) if (e.getValue()
                    .getAsJsonObject()
                    .get("slot")
                    .getAsInt() > 1 && e.getValue()
                        .getAsJsonObject()
                        .get("slot")
                        .getAsInt() != Gear.PART && (boss || !Gear.rare(e.getKey()))) all.add(e.getKey());
            Gear g = Gear.roll(rnd, all.get(rnd.nextInt(all.size())), boss ? 4 : 0, boss ? 3 : 2);
            a.bag.add(g);
            if (g.slot == Gear.HEAD || g.slot == Gear.BODY || g.slot == Gear.LEGS || g.slot == Gear.FEET) look.append(look.length() > 0 ? "," : "")
                .append(g.shown());
        }
        a.look = look.toString();
        for (Gear g : a.bag) a.sheet.wear(g);
        dress(a);
        a.hp = a.max;
        JsonObject t = Story.ROOT.getAsJsonObject("trophies");
        JsonArray l = t.getAsJsonArray(boss ? "boss" : t.has(a.model) ? a.model : "guard");
        String it = l.get(rnd.nextInt(l.size()))
            .getAsString();
        if (boss || rnd.nextInt(2) == 0) {
            if (!Gear.is(it)) a.pocket.add(it);
            else if (boss || luck("trophy") && !Gear.rare(it)) a.bag.add(Gear.roll(rnd, it, boss ? 3 : 0, boss ? 3 : 1));
        }
        // what he carries is not what he leaves: most of it breaks with him
        List<Gear> hold = new ArrayList<>();
        for (Gear g : a.bag) {
            g.junk = rnd.nextInt(100) >= (boss ? drop("boss") : a.sheet.on(g) ? drop(g.slot < 2 ? "weapon" : "wear") : 100);
            if (!g.junk) hold.add(g);
        }
        if (boss && !a.bag.isEmpty() && hold.isEmpty()) a.bag.get(rnd.nextInt(a.bag.size())).junk = false; // but never nothing
        if (boss && hold.size() > 2) hold.get(rnd.nextInt(hold.size())).junk = true;
        if ((a.model.equals("inquisitor") || a.model.startsWith("avenger")) && masq > 0 && rnd.nextInt(3) == 0) a.pocket.add("dossier");
        if (a.kind.equals("agent") || a.kind.equals("overseer")) a.pocket.add("panpass");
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

    /** STEP: how many more foes there are for every other vampire, SWELL: how much more health each of them has. GROW: turns of the night in which a foe comes one level higher, as the party does; the chiefs stand on their own level from the beginning. ALONE: how much longer it takes when there is only one hero, DUEL: the health of a chief against him. */
    static final double STEP = num("step", 1.2), SWELL = num("swell", 1.01), GROW = num("grow", 5.5), XP = num("xp", 4.5), ALONE = num("alone", 1.4), DUEL = num("duel", 0.7);
    /** One more foe at every post of the scene, and the part of the health that comes back after a won fight. */
    static final double MORE = num("more", 0.3), REST = num("rest", 0.4), LAST = num("last", 0.6);
    /** From this success on only every second one adds to a blow. */
    static final int SOFT = (int) num("soft", 3);

    /** Gives a body what stands in the story about it: faction, clan, level and everything that follows from them. */
    void embody(Actor a, JsonObject c, boolean late) {
        Sheet h = new Sheet();
        a.chief = c.has("chief");
        h.read(c, rnd, late && !a.chief ? (int) ((turn - 1) / (heroes.size() < 2 ? GROW * ALONE : GROW)) : 0);
        h.swell = a.chief && heroes.size() < 2 ? DUEL : a.chief || late ? Math.pow(SWELL, Math.max(0, heroes.size() - 1)) : 1;
        h.actor = a;
        a.sheet = h;
        a.human = h.is("human");
        a.gun = c.has("gun");
        dress(a);
        a.hp = a.max;
        a.worth = (int) Math.round(a.max / 1.45);
        if (h.hunger > 4) sync(h);
    }

    /** What the sheet and the things on it make of the body. */
    void dress(Actor a) {
        Sheet h = a.sheet;
        a.str = h.stat(0);
        a.dex = h.stat(1);
        a.cha = h.stat(2);
        a.wit = h.stat(3);
        a.max = h.max();
        a.armor = h.armor();
        a.damage = h.blow(h.melee());
        a.gun = h.ranged() != null || a.hero == null && a.gun;
        a.magic = a.hero == null ? h.powers() : "";
    }

    /** Takes this very thing in hand, whatever he held before. */
    private void wield(Actor a, String base) {
        a.look = base;
        a.sheet.worn[0] = a.sheet.worn[1] = null;
        a.sheet.wear(Gear.roll(rnd, base, 0));
        dress(a);
        a.hp = a.max;
    }

    /** One more who comes at the call of the one who leads. */
    Actor call(Actor by, String type) {
        float[] p = free(by.x + rnd.nextInt(5) - 2, by.z + rnd.nextInt(5) - 2, null);
        Actor a;
        if (type.equals("shade")) {
            a = spawn("called", "shade", "Тень", p[0], p[1], by.yaw);
            embody(a, Story.obj("foes", "shade"), true);
            a.group = by.group;
        } else a = foe(type, by.group, p[0], p[1], by.yaw);
        a.side = by.side;
        a.summoned = true;
        a.worth = 0;
        fx("k", "power", "id", a.id, "to", -1, "s", "cloud", "c", 0x604060);
        return a;
    }

    /** Special people carry things nobody else has. */
    private void keep(Actor a) {
        Gear u = Gear.unique(a.model);
        if (u != null) {
            a.bag.add(u);
            for (int i = u.slot < 2 ? 2 : 0; i > 0; i--) {
                Gear p = u.find(rnd, 4, 3);
                if (p != null) u.fix(p);
            }
            a.sheet.wear(u);
            if (u.slot < 2) a.look = a.look.isEmpty() ? u.shown() : a.look;
            u.junk = rnd.nextInt(100) < 35;
            if (u.junk) a.bag.add(Gear.find(rnd, 3, false)); // another thing of his instead
            dress(a);
            a.hp = a.max;
        }
        if ("broker".equals(a.key)) a.pocket.add("archive");
        if (a.human && u == null && !a.model.equals("deer") && rnd.nextInt(3) == 0) a.pocket.add(rnd.nextBoolean() ? "blood" : "cash");
    }

    private void openLoot(Hero h, Actor a) {
        if (a.bare()) {
            note(h, "Ничего ценного.");
            return;
        }
        for (Hero q : heroes.values()) if (q != h && q.loot == a) {
            note(h, "Здесь уже роется " + q.name + ".");
            return;
        }
        h.loot = a;
        showLoot(a);
    }

    private void showLoot(Actor a) {
        JsonArray g = new JsonArray(), p = new JsonArray();
        for (Gear q : a.spoils()) g.add(q.pack());
        for (String q : a.pocket) p.add(new JsonPrimitive(q));
        boolean empty = a.bare();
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
        for (Gear g : a.spoils()) if (what.equals("all") || what.equals("g" + g.id)) {
            if (g.junk) strip(h, g, null);
            else if (take(h, g)) a.bag.remove(g);
        }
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
            for (Gear g : box.bag) if (g.slot < 2 && luck("box")) {
                Gear p = g.find(rnd, luck, 3);
                if (p != null) g.fix(p);
            }
            if (tier > 0 && luck("box")) box.bag.add(Gear.spare(rnd, luck));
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

    private void reward(Fight f, boolean won) {
        List<Actor> dead = f.took(false);
        List<Hero> who = new ArrayList<>();
        for (Actor a : f.took(true)) if (heroes.containsValue(a.hero)) who.add(a.hero);
        if (!won) for (Hero h : f.fled) if (heroes.containsValue(h) && !who.contains(h)) who.add(h);
        if (dead.isEmpty() || who.isEmpty()) return;
        int xp = 0;
        int full = 0;
        for (Actor a : dead) {
            boolean boss = a.chief;
            xp += a.summoned ? 0 : 1 + (int) (a.worth / XP) + (a.gun ? 1 : 0) + (boss ? 5 : 0);
            if (a.down && !a.bare()) full++;
        }
        xp = Math.max(1, (int) Math.round(xp / crowd())); // a crowd of foes teaches each of many no more than a few teach one
        boolean hush = won && masq > 0 && rnd.nextInt(5) == 0;
        if (hush) masq--;
        for (Hero h : who) {
            h.xp += xp;
            boolean up = false;
            if (h.xp >= h.need()) { // one step at a time
                h.xp = Math.min(h.xp - h.need(), h.need() / 2);
                h.level++;
                h.points++;
                up = true;
            }
            boolean fed = h.hunger > 3; // what was spilled is not wasted
            if (fed) hunger(h, -1);
            out.send(h.id, "spoils", o("fed", fed, "xp", xp, "level", h.level, "up", up, "bodies", full, "hush", hush, "fled", !won));
        }
        log((won ? "Победа!" : "Вы ушли живыми.") + " Опыт крови +" + xp + (hush ? ", следы заметены: Маскарад -1." : "."));
        dirty = true;
    }

    private void grow(Hero h, String what) {
        if (h == null || h.points <= 0 || h.clan < 0) return;
        if (fight != null && h.actor != null && fight.has(h.actor)) {
            note(h, "Не в бою. Кровь подождёт.");
            return;
        }
        int ask = what.equals("rest") ? 1 : h.ask(what);
        if (h.level < ask) {
            note(h, ask > 90 ? "Выше некуда." : "Рано: нужна ступень крови " + ask + ".");
            return;
        }
        h.points--;
        gain(h, what);
    }

    /** A gift that asks for nothing: a story gives it past the steps of the blood, but never above five dots. */
    private void gain(Hero h, String what) {
        if (h == null) return;
        if (h.dots(what) >= Hero.TOP) what = "rest";
        int s = STAT_IDS.indexOf(what);
        if (!h.take(what)) {
            h.hunger = 1;
            h.cool.clear();
        }
        Actor a = h.actor;
        if (a != null) {
            int was = a.max;
            dress(a);
            if (!a.down) a.hp = what.equals("rest") ? a.max : Math.min(a.max, a.hp + a.max - was);
            h.hp = a.hp;
            fx("k", "disc", "id", a.id, "clan", h.clan);
        } else h.hp = h.max();
        String got = s >= 0 ? Hero.STAT_NAMES[s] + " +1." : PROF.contains(what) ? Story.str(Story.list("prof")
            .get(PROF.indexOf(what))
            .getAsJsonObject(), "n") + " +1." : what.equals("hp") ? "Выносливость +1, здоровье +5." : h.arts.contains(what) ? Story.str(Story.obj("moves", what), "n") + ". " + Story.str(Story.obj("moves", what), "d") : "Голод 1, раны закрыты, Дисциплина готова.";
        note(h, "Кровь крепнет. " + got);
        dirty = true;
    }

    /** For tests: the night goes on to this turn, or a trip begins. */
    void advanceTo(int t) {
        turn = t - 1;
        voteKind = null;
        advance();
    }

    void go(String place) {
        travel(place);
    }

    private void clearScene() {
        fight = null;
        waiting.clear();
        for (Hero h : heroes.values()) {
            close(h);
            h.host = h.deaf = null;
            h.leaving = false;
            h.auspex = false;
            h.pendingId = null;
            h.loot = null;
            trade.shut(h);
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

    void backToTable() {
        if (!ending.isEmpty()) return; // the last words are already on their way
        if (wombTurn > 0) {
            leaveWomb();
            return;
        }
        String from = scene.name;
        traces();
        if (from.equals("street")) { // the trip was only broken, it has not been made yet
            boolean lost = flags.remove("wiped");
            clearScene();
            if (lost) gmLine("street_lost");
            rested = true;
            travel(bound);
            return;
        }
        clearScene();
        boolean empty = !flags.contains("key_" + from), wiped = flags.remove("wiped");
        gmLine(wiped ? "wiped" : flags.contains("cold") && empty ? "cold" : empty && OPEN.contains(from) ? "empty" : "after_" + from);
        if (from.equals("clinic") && !flags.contains("patron_known")) {
            flags.add("patron_known");
            run("clue:patron", null);
        }
        if (from.equals("clinic")) gm("{reveal}");
        verdict();
        if (reward()) return;
        advance();
    }

    private void travel(String place) {
        boolean road = place.equals("street");
        if (turn == 1) turn(2);
        if (place.equals("roof")) turn(ROOF);
        if (!road) {
            visited.add(place);
            track("p:" + place);
        }
        if (!road && crime > 0) {
            crime--;
            log("Полиция потеряла след. Криминал " + crime + "/5.");
        }
        hot = crimed = false;
        slain = 0;
        pc = tapeCost = tapeOwed = 0;
        taped = found = noisy = false;
        rim = null;
        posts.clear();
        wrongs = 0;
        bitten.clear();
        lured.clear();
        used.remove("guardpc");
        flags.remove("taped");
        watch.clear();
        passed.clear();
        ward = null;
        phase = SCENE;
        phaseTicks = sceneTicks = 0;
        posse = "";
        asked = null;
        if (doom) later(20 * 14, this::dispatch);
        scene = new Scene(place, seed ^ place.hashCode());
        opened.clear();
        revealed.clear();
        actors.clear();
        gossip.clear();
        lastActors = "";
        stirred = false;
        waiting.clear();
        int i = 0;
        for (Hero h : heroes.values()) {
            h.slip = 0;
            Actor a = spawn(null, Story.str(o("m", Hero.CLANS[h.clan]), "m"), h.name, 0, 0, 0);
            float[] p = free(scene.spawnX + (i % 3 - 1) * 1.2, scene.spawnZ + i / 3 * 1.2, a);
            a.x = a.homeX = p[0];
            a.z = a.homeZ = p[1];
            a.side = Actor.HERO;
            a.human = false;
            a.hero = h;
            a.sheet = h;
            h.actor = a;
            dress(a);
            a.hp = h.hp = Math.max(1, h.hp);
            h.leaving = h.bled = false;
            h.crave = h.stood = 0;
            if (turn > 2 && h.hunger < 4 && !road) rouse(h); // every waking costs blood
            sync(h);
            i++;
        }
        int variant = place.equals("club") ? npcRoll[0] : place.equals("forest") ? npcRoll[1] : npcRoll[2];
        for (Scene.Thing t : scene.things) {
            if (!t.kind.equals("npc")) continue;
            // "rnd1_x" exists only in the first variant of the evening
            if (t.id.startsWith("rnd") && t.id.charAt(3) - '0' != variant) continue;
            if (used.contains("gone:" + t.id) || flags.contains("dead_" + t.id)) continue;
            Actor a = spawn(t.id, t.model, t.label, t.x, t.z, t.rot);
            JsonObject c = Story.obj("cast", t.id);
            if (c != null) {
                embody(a, c, false);
                a.group = Story.str(c, "group");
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
            String type = f.type.equals("patron") ? patron : f.type.equals("boss") ? patron + "_hand" : f.type;
            if (mission != null) type = mission.has("friends") && f.group.equals("west") ? Story.str(mission, "friends") : sent(f.type);
            boolean far = rnd.nextBoolean(); // on either end of the round
            float[] q = free(far ? f.px : f.x, far ? f.pz : f.z, null);
            Actor a = foe(type, f.group.equals("extra") ? "guards" : f.group, q[0], q[1], f.rot);
            a.patrolX = far ? f.x : f.px;
            a.patrolZ = far ? f.z : f.pz;
        }
        List<Actor> dry = new ArrayList<>();
        for (Actor a : actors) if (a.side == Actor.ENEMY && a.sheet.vitae()) dry.add(a);
        if (!dry.isEmpty() && rnd.nextInt(5) < 2) dry.get(rnd.nextInt(dry.size())).sheet.hunger = 5; // one of them has not fed for days
        if (mission != null) lastHour();
        if (place.equals(preyAt) && hunted() && mission == null) lurk();
        clearWay();
        if (mission == null) trade.arrive(place);
        if (place.equals("roof")) roofTrail();
        if (place.equals("morgue")) shades();
        deal(place);
        crowd(place);
        if (mission != null || place.equals("womb") || place.equals("morgue")) twist = "";
        else if (road) {
            twist = "";
            later(20 * 3, this::dispatch);
        } else if (place.equals("refuge")) twist = "back";
        else surprise(place, party);
        all("scene", o("name", place, "from", "elysium", "seed", seed ^ place.hashCode()));
        chartDue = true;
        things();
        cams();
        JsonObject p = Story.obj("places", place);
        if (flags.contains("bara_gift") && !flags.contains("dead_kira") && !place.equals("womb") && !road && mission == null) meetKira();
        if (place.equals("roof") && flags.contains("bara_gift")) gmLine("roof_gift");
        else gm(Story.str(mission != null ? mission : p, "enter") + (mission == null && !road && !place.equals("womb") && !place.equals("roof") && rnd.nextInt(3) > 0 ? (" " + words("way_" + path())).trim()
            .replaceFirst("^(?=.)", " ") : ""));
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
        if (scene == null || doom || fight != null || !ending.isEmpty() || falling || staged || held != null || mission != null || scene.name.equals("roof") || scene.name.equals("street") || leaveAt == Integer.MAX_VALUE) {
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
            embody(a, Story.obj("cast", t.id), false);
            a.sitting = a.still = true;
        }
        Map<String, List<Scene.Foe>> posts = new LinkedHashMap<>();
        for (Scene.Foe f : scene.foes) posts.computeIfAbsent(f.group, k -> new ArrayList<>())
            .add(f);
        for (List<Scene.Foe> l : posts.values()) for (int k = 0, n = Math.min(9, (int) Math.round(l.size() * 0.6 * crowd() + 0.2)); k < n; k++) {
            Scene.Foe f = l.get(k % l.size());
            float[] p = free(f.x + k / l.size(), f.z, null);
            Actor a = foe(f.type, f.group, p[0], p[1], f.rot);
            a.patrolX = f.px;
            a.patrolZ = f.pz;
        }
        waited = 0;
        stirred = true;
        lastActors = "";
        all("scene", o("name", "hearth", "from", "elysium", "seed", seed));
        chartDue = true;
        things();
        gm(Story.str(Story.obj("places", "hearth"), "enter"));
        dirty = true;
    }

    private int waited;

    /** He does not wait for ever for those who have come up to his fire. */
    private void invite() {
        Actor b = keyed("barrelman");
        if (b == null || b.down || b.side == Actor.ENEMY) return;
        for (Hero h : heroes.values()) if (h.actor != null && !h.actor.down && h.actor.dist(b) < 10) {
            if (++waited < 90) return;
            close(h);
            speak(b, "Насмотрелись. Теперь садитесь.");
            hostile(b);
            startFight(b, h.actor, b.group);
            return;
        }
    }

    private Actor keyed(String key) {
        for (Actor a : actors) if (key.equals(a.key)) return a;
        return null;
    }

    private String keyedName(String key) {
        Actor a = keyed(key);
        return a == null ? "Он" : a.name;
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
            if (pal == null) hunger(h, 1);
        }
        lastActors = "";
        all("scene", o("name", scene.name, "from", "elysium", "seed", seed ^ scene.name.hashCode()));
        chartDue = true;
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
        embody(a, Story.obj("cast", "kira"), false);
        a.still = true;
    }

    /** The living remember mercy, the dead remember everything. */
    private void roofTrail() {
        List<Actor> l = new ArrayList<>();
        for (Actor a : actors) if (a.side == Actor.ENEMY && !a.chief) l.add(a);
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
            embody(a, Story.obj("cast", "shade"), true);
            a.group = "shades";
            a.still = true;
        }
    }

    Actor foe(String type, String group, double x, double z, double rot) {
        if (type.equals("patron")) type = patron;
        JsonObject c = Story.obj("foes", type);
        String name = c.has("names") ? any(c, "names") : Story.str(c, "name");
        Actor a = spawn(group + "_" + nextId, Story.str(c, "model"), name, x, z, rot);
        embody(a, c, true);
        a.kind = type;
        arm(a, c);
        a.side = Actor.ENEMY;
        a.group = group;
        return a;
    }

    Actor spawn(String key, String model, String name, double x, double z, double rot) {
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

    void things() {
        if (scene == null) return;
        for (Hero h : heroes.values()) {
            JsonArray a = new JsonArray();
            for (Scene.Thing t : scene.things) if (!t.kind.equals("npc") && visible(t, h)) a.add(new JsonPrimitive(t.id));
            JsonArray op = new JsonArray(), us = new JsonArray();
            for (String s : opened) op.add(new JsonPrimitive(s));
            for (String s : used) us.add(new JsonPrimitive(s));
            JsonArray gone = new JsonArray();
            for (int i : scene.taken) gone.add(new JsonPrimitive(i));
            out.send(h.id, "things", o("on", a, "open", op, "used", us, "gone", gone));
        }
    }

    private boolean visible(Scene.Thing t, Hero h) {
        if (t.kind.equals("trap")) return !used.contains(t.id) && (h.auspex || revealed.contains(t.id) || h.actor != null && h.actor.claws);
        if (t.id.equals("womb_fold")) return false; // looks like any other wall
        if (t.kind.equals("stash")) return h.auspex || revealed.contains(t.id);
        if (t.model.equals("watcher")) return !used.contains(t.id);
        if (t.id.equals("guardpc")) return mission == null;
        JsonObject o = Story.obj("things", t.id);
        return o == null || is(Story.str(o, "if"), h);
    }

    void open(String door) {
        if (scene == null || !opened.add(door)) return;
        scene.open(door);
        Scene.Thing leaf = scene.thing(door);
        if (leaf == null) fx("k", "sound", "s", "door");
        else noise("door", leaf.x, leaf.z);
        things();
    }

    /** A hero struck somebody who was already leaving: this fight nobody calls off. */
    private boolean grudge;

    void hostile(Actor a) {
        if (a.side == Actor.NEUTRAL && a.human && !"watch".equals(a.key) && !"posse".equals(a.key)) a.folk = true;
        if (a.side == Actor.NEUTRAL && a.flee && !a.panic) {
            grudge = true;
            a.flee = false;
        }
        if (a.side == Actor.NEUTRAL && "watch".equals(a.key) && !a.group.isEmpty()) {
            watch.computeIfAbsent(a.group, k -> new int[2])[1] = 9;
            watch.get(a.group)[0] = 0;
            for (Actor q : actors) if (q.group.equals(a.group) && !q.down && q.hero == null) q.side = Actor.ENEMY;
            return;
        }
        if ("posse".equals(a.key)) for (Actor q : actors) if (q.group.equals(a.group) && !q.down) q.side = Actor.ENEMY;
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
        grudge = false;
        dirty = true;
        for (Hero h : heroes.values()) if (h.buffs.remove("omen") != null | h.buffs.remove("quick") != null) sync(h);
        fx("k", "fightend", "won", won, "fled", !won && f != null && !f.fled.isEmpty());
        for (Actor a : new ArrayList<>(actors)) if (a.beast && !a.down) calm(a);
        for (Hero h : heroes.values()) {
            h.bled = false;
            if (won && h.actor != null && h.actor.down) log(h.name + " в торпоре. Подойдите и поделитесь кровью.");
        }
        if (won) for (Hero h : heroes.values()) if (h.actor != null && !h.actor.down && h.actor.hp < h.actor.max) { // the night is long: a breath between the fights
            h.actor.hp = h.hp = Math.min(h.actor.max, h.actor.hp + Math.max(1, (int) Math.round(h.actor.max * REST * (mission != null || wombTurn > 0 || scene.name.equals("roof") ? 2 : 1))));
        }
        if (f != null && (won || !f.fled.isEmpty())) reward(f, won);
        if (!won && f != null && scene != null) search(f);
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
        if (fight == null || grudge || !settled()) return;
        for (Hero h : heroes.values()) if (h.items.contains("flash")) {
            fight.retreat("Флешка у котерии. Охране больше нечего здесь защищать, она уходит.");
            return;
        }
    }

    /** The ember does not wait for a search: once the Firstborn lies still, the nearest one picks it up. */
    private void ember() {
        if (used.contains("n:firstborn_body")) return;
        for (Actor a : actors) if ("firstborn".equals(a.key) && a.down) {
            Hero near = null;
            for (Hero h : heroes.values()) if (h.actor != null && !h.actor.down && !h.actor.beast && (near == null || h.actor.dist(a) < near.actor.dist(a))) near = h;
            if (near == null) return;
            used.add("n:firstborn_body");
            run("item:ember", near);
            gm(Story.str(Story.node("firstborn_body"), "t"));
            log(near.name + " поднимает негаснущий уголь.");
            dirty = true;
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
        if (doom) {
            conclude("vivisect");
            return;
        }
        if (flags.add("beaten") && !scene.name.equals("street")) masq(1); // somebody has seen them lying there; the second time nobody is surprised
        flags.add("wiped");
        for (Hero h : heroes.values()) h.hunger = Math.max(h.hunger, 3);
        fight = null;
        later(60, () -> { if (phase.equals(SCENE)) backToTable(); });
        leaveAt = Integer.MAX_VALUE;
    }

    /** With the present in the pocket nobody has to decide before Marcus has been seen. */
    private boolean settled() {
        return !doom && (!flags.contains("bara_gift") || flags.contains("marcus_met") || flags.contains("dead_marcus"));
    }

    /** The holder of the flash drive decides the fate of the city. */
    void openFlash(Hero h) {
        if (phase.equals(SCENE) && scene.name.equals("roof") && settled()) later(30, () -> { if (fight == null && heroes.containsKey(h.id) && h.node == null && h.items.contains("flash") && ending.isEmpty()) talk(h, null, "flash"); });
    }

    void finish(String id) {
        if (doom) {
            conclude(id);
            return;
        }
        if (!ending.isEmpty() || !wish.isEmpty() && mission == null) return;
        if (mission == null && scene != null && scene.name.equals("roof") && Story.ROOT.getAsJsonObject("after")
            .has(id) && !(flags.contains("dead_marcus") && Story.ROOT.getAsJsonObject("after")
                .getAsJsonObject(id)
                .has("escort"))) last(id);
        else conclude(id);
    }

    /** What the marks of the night make of an end that was otherwise earned; "node:" when somebody has still something to say to it. */
    private String fate(String id) {
        JsonObject f = Story.obj("fall", id);
        int l = level();
        return doom || f == null || l < 2 ? "" : l > 2 && f.has("3") ? Story.str(f, "3") : Story.str(f, "2");
    }

    /** He has what he wanted, and now he looks at those who have brought it. */
    private void judge(String node, String end, int n) {
        if (!ending.isEmpty() || scene == null || mission == null || fight != null) return;
        Actor to = keyed(Story.str(mission, "to"));
        Hero h = null;
        for (Hero q : heroes.values()) if (to != null && q.actor != null && !q.actor.down && (h == null || h.auto && !q.auto || h.auto == q.auto && q.actor.dist(to) < h.actor.dist(to))) h = q;
        if (h == null || to.down) {
            conclude(end);
            return;
        }
        if (n < 12) for (Hero q : heroes.values()) if (q.node != null) {
            later(10, () -> judge(node, end, n + 1));
            return;
        }
        for (Hero q : heroes.values()) close(q);
        talk(h, to, node);
    }

    void conclude(String id) {
        if (!ending.isEmpty()) return;
        String f = fate(id);
        if (f.startsWith("node:")) {
            String[] p = f.substring(5)
                .split(" ");
            if (scene != null && mission != null && mission.has("last")) {
                later(12, () -> judge(p[0], p[1], 0));
                return;
            }
            id = p[1];
        } else if (!f.isEmpty()) id = f;
        if (doom && !id.equals("hunted")) { // whatever else was wanted, those have to be passed first
            if (!Arrays.asList("ashes", "caul", "late", "fallen", "orphan", "vivisect")
                .contains(id)) return;
            id = "vivisect";
        }
        String from = scene == null ? "roof" : scene.name;
        wombTurn = 0;
        if (id.equals("prince")) id = patron.equals("elders") && clues.size() >= 4 ? "throne" : "camarilla";
        ending = id;
        for (Hero h : heroes.values()) close(h);
        fight = null;
        leaveAt = -1;
        String e = id;
        later(70, () -> {
            boolean marcus = flags.contains("dead_marcus");
            for (Hero h : heroes.values()) if (h.secret.equals("save") && !marcus && !Arrays.asList("ashes", "hunted", "vivisect", "caul", "late", "nefandi", "birth", "fallen", "orphan", "dawn_seen", "dawn_cordon", "train_seen", "train_cordon")
                .contains(e)) secret(h);
            else if (h.secret.equals("steal") && (e.equals("betrayal") || e.equals("wanted")) && h.items.contains("flash")) secret(h);
            phase = END;
            turn = TURNS;
            for (Hero h : heroes.values()) h.actor = null;
            actors.clear();
            scene = null;
            JsonObject d = Story.obj("endings", e);
            JsonArray ep = new JsonArray();
            for (Hero h : heroes.values()) ep.add(new JsonPrimitive(fill(Story.str(Story.ROOT.getAsJsonObject("epilogue"), h.secret.isEmpty() ? h.level >= 4 ? "veteran" : h.hunger >= 4 ? "hungry" : Hero.CLANS[h.clan] : h.secretDone ? "secret_done" : "secret_failed"), h)));
            for (String k : new String[] { "dead_midwife", "womb_out", "dead_army", "friends", "shades_free", "dead_marcus", "dead_rocks", "dead_broker", "evidence_burned", "hermit_friend", "scout_friend", "photo_free", "liza_photo", "orsini_ok", "pavilion_reel", "aurora_free", "diablerie", "elder_chained", "bara_gift", "innocent", "prey_dead", "prey_taken", "prey_bribe", "marks" + Math.min(3, level()) }) if (flags.contains(k) || k.startsWith("marks")) ep.add(new JsonPrimitive(Story.str(Story.ROOT.getAsJsonObject("epilogue"), k)));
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
        h.page = null;
        out.send(h.id, "dlg", o());
        for (Hero q : heroes.values()) {
            if (q.host == h) release(q);
            if (q.deaf == h) q.deaf = null;
        }
    }

    /** A talk that the others hear: with somebody who matters, or with a choice to make. Growing and the flash drive are one's own business. */
    private boolean shared(Hero h, Actor with, String id) {
        if (heroes.size() < 2 || h.actor == null || id.equals("flash")) return false;
        JsonObject n = Story.node(id);
        return with != null && !with.down || n.has("o") && n.getAsJsonArray("o")
            .size() > 1;
    }

    private boolean free(Hero q) {
        return q.node == null && q.host == null && q.actor != null && !q.actor.down && !q.actor.beast && !(fight != null && fight.has(q.actor));
    }

    /** Stops what he was doing and listens. */
    private void listen(Hero q, Hero h) {
        q.host = h;
        q.hint = -1;
        q.pendingId = null;
        q.actor.path.clear();
        if (h.partner != null) q.actor.face(h.partner.x, h.partner.z);
        else q.actor.face(h.actor.x, h.actor.z);
        if (q.loot != null) shut(q);
    }

    void release(Hero q) {
        if (q.host == null) return;
        Hero h = q.host;
        q.host = null;
        q.hint = -1;
        out.send(q.id, "dlg", o());
        if (h.node != null) hints(h);
    }

    /** The same page for the one who speaks and for those who listen. */
    private void page(Hero h) {
        if (h.page == null) return;
        out.send(h.id, "dlg", h.page);
        for (Hero q : heroes.values()) if (q.host == h) {
            JsonObject p = new JsonObject();
            for (Map.Entry<String, JsonElement> e : h.page.entrySet()) p.add(e.getKey(), e.getValue());
            p.addProperty("host", h.index);
            out.send(q.id, "dlg", p);
        }
    }

    /** Who listens and what each of them would say. */
    private void hints(Hero h) {
        JsonArray l = new JsonArray();
        for (Hero q : heroes.values()) if (q.host == h) l.add(o("i", q.index, "n", q.hint));
        JsonObject m = o("l", l);
        out.send(h.id, "hints", m);
        for (Hero q : heroes.values()) if (q.host == h) out.send(q.id, "hints", m);
    }

    void talk(Hero h, Actor with, String id) {
        release(h);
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
        pageAt = beat;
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
        h.page = o("who", who, "t", text, "o", opts, "ic", icons, "actor", with == null ? -1 : with.id, "talk", with != null && !with.down || n.has("who") && !who.equals("Флешка") && !who.equals("Машина котерии"));
        if (shared(h, with, id)) for (Hero q : heroes.values()) if (q != h && q.deaf != h && !q.auto && free(q)) listen(q, h);
        for (Hero q : heroes.values()) if (q.host == h) q.hint = -1;
        page(h);
        hints(h);
        // the others hear the conversation when they are near
        if (with != null && !with.down && h.actor != null) for (Hero q : heroes.values()) if (q != h && q.host != h && q.actor != null && q.actor.dist(with) < 9) out.send(q.id, "say", o("who", with.name, "actor", with.id, "t", text));
    }

    private void choose(Hero h, int n) {
        if (h.node == null || n < 0 || n >= h.options.length) return;
        int i = h.options[n];
        Actor with = h.partner;
        if (h.page != null) for (Hero q : heroes.values()) if (q.host == h) out.send(q.id, "pick", o("who", h.name, "hero", h.index, "n", n, "t", h.page.getAsJsonArray("o")
            .get(n)
            .getAsString()));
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
            pay(h, h.born(0));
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
                h.clan = Math.max(-1, Math.min(Sheet.PLAY - 1, m.get("clan")
                    .getAsInt()));
                if (m.has("q")) {
                    JsonArray q = m.getAsJsonArray("q");
                    h.answers = new int[Math.min(8, q.size())];
                    for (int i = 0; i < h.answers.length; i++) h.answers[i] = q.get(i)
                        .getAsInt();
                }
                String f = Story.str(m, "face");
                h.face = f.matches("[0-9-]{6}") && !f.equals("------") ? f : "";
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
            case "study": {
                Actor t = actor(m, "to");
                if (t != null && t.hero == null && scene != null && t.dist(h.actor == null ? t : h.actor) < 40) study(h, t);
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
            case "chart":
                chart(h);
                return;
            case "grow":
                grow(h, Story.str(m, "what"));
                return;
            case "mod":
                if (!fights) mod(h, m.get("u")
                    .getAsInt(), m.get("part")
                        .getAsInt(), m.get("on")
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
            case "put": { // back into the pockets of the body
                String it = Story.str(m, "item");
                Actor box = h.loot;
                if (box == null || h.actor == null || fights || !h.items.contains(it)) return;
                if (Story.obj("items", it) == null || !Story.obj("items", it)
                    .has("price")) {
                    note(h, Story.item(it) + ": такое лучше держать при себе.");
                    return;
                }
                h.items.remove(it);
                box.pocket.add(it);
                if (h.actor != null) dress(h.actor);
                showLoot(box);
                return;
            }
            case "shut":
                shut(h);
                trade.shut(h);
                return;
            case "buy":
            case "sell":
                if (!fights) trade.deal(h, Story.str(m, "n"), a.equals("buy"));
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
                if (it.equals("cash")) {
                    for (Hero q : heroes.values()) if (q != h && q.index == to && h.cash > 0 && (h.actor == null || q.actor == null || h.actor.dist(q.actor) < 4)) {
                        int n = Math.min(20, h.cash);
                        h.cash -= n;
                        q.cash += n;
                        note(q, h.name + " передаёт деньги: " + n + ".");
                        dirty = true;
                    }
                    return;
                }
                for (Hero q : heroes.values()) if (q != h && q.index == to && !it.equals("flash") && (h.actor == null || q.actor == null || h.actor.dist(q.actor) < 4) && h.items.remove(it)) {
                    q.items.add(it);
                    if (h.actor != null) dress(h.actor);
                    dress(q.actor);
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
            case "hint": { // what he would answer, for the one who speaks to see
                int n = m.get("n")
                    .getAsInt();
                if (h.host == null || n < 0 || h.host.options == null || n >= h.host.options.length) return;
                h.hint = h.hint == n ? -1 : n;
                hints(h.host);
                return;
            }
            case "auto":
                h.auto = !h.auto;
                if (h.auto) {
                    release(h);
                    if (h.node != null && !h.node.equals("flash")) close(h);
                    if (h.actor != null && !(fight != null && fight.has(h.actor))) h.actor.path.clear();
                }
                log(h.name + (h.auto ? " отходит от стола. Герой пока сам за себя." : " снова за столом."));
                dirty = true;
                return;
            case "close":
                if (h.host != null) {
                    h.deaf = h.host;
                    release(h);
                    return;
                }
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
        if (h.auto) {
            note(h, "Включён автобой. Сначала выключите его.");
            return;
        }
        if (fight != null && fight.has(h.actor)) {
            fight.act(h, a, m);
            return;
        }
        if (h.node != null || h.host != null) return;
        if (h.shop != null) trade.shut(h); // walks away from the counter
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
                m.addProperty("id", h.born(m.get("i")
                    .getAsInt() & 1));
                cast(h, Story.str(m, "id"), m);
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
                cast(h, Story.str(m, "id"), m);
                return;
            case "item":
                if (Story.str(m, "item")
                    .equals("molotov")) opener(h, actor(m, "to"), 12, "item", m);
                else if (Fight.bomb(Story.str(m, "item"))) note(h, "Это бросают.");
                else item(h, Story.str(m, "item"));
                return;
            case "toss": {
                String no = Fight.lift(this, h, Story.str(m, "what"));
                if (no != null) note(h, no);
                else opener(h, actor(m, "to"), Fight.far(h, Story.str(m, "what"), scene), "toss", m);
                return;
            }
            case "do": { // do act on a thing or an actor
                h.pendingId = Story.str(m, "id");
                h.pendingAct = Story.str(m, "act");
                approach(h);
                return;
            }
            default:
        }
    }

    /** All the clothes together stop no more than this. */
    static final int ARMOR = 4;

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

    /** Everything an old eye can read in somebody who stands before it, but not what he carries. */
    private void study(Hero h, Actor a) {
        JsonObject c = cast(a);
        JsonObject q = o("id", a.id, "name", a.name, "model", a.model, "face", a.look.indexOf('@') < 0 ? "" : a.look.substring(a.look.indexOf('@')), "hp", Math.max(0, a.hp), "max", a.max, "armor", a.armor, "down", a.down, "side", a.side, "starve", a.starved(), "beast", a.beast, "magic", a.magic, "damage", a.damage);
        q.add("st", new JsonArray());
        for (int v : new int[] { a.str, a.dex, a.cha, a.wit }) q.getAsJsonArray("st")
            .add(new JsonPrimitive(v));
        q.addProperty("race", Story.str(a.sheet.faction(), "race") + (a.sheet.vitae() && a.sheet.clan >= 0 ? ", " + Sheet.CLAN_NAMES[a.sheet.clan] : "") + ", ступень " + a.sheet.level);
        JsonObject res = new JsonObject();
        for (String k : new String[] { "gun", "blade", "blunt", "fist", "fire", "mind" }) res.addProperty(k, through(a, k));
        q.add("res", res);
        String t = c != null && c.has("look") ? Story.str(c, "look") : Story.str(Story.obj("lore", a.kind.isEmpty() ? a.model : a.kind), "t");
        q.addProperty("t", t.isEmpty() ? a.human ? "Смертный. Сердце бьётся слишком быстро." : "Мертвец, как и ты." : fill(t, h));
        out.send(h.id, "study", q);
    }

    private void with(Hero h, Actor a, String act) {
        if (act.equals("look") && a.hero == null) {
            study(h, a);
            return;
        }
        JsonObject c = cast(a);
        switch (act) {
            case "attack":
                if (a.hero != null || a.down) return;
                if (paused()) {
                    note(h, "Идёт разговор. Сначала пусть договорят.");
                    return;
                }
                ambush(h, a);
                return;
            case "raise":
                if (a.hero != null && a.down) raise(h, a);
                return;
            case "look":
                note(h, c != null && c.has("look") ? fill(Story.str(c, "look"), h) : a.down ? "Не дышит." : a.human ? "Смертный. Сердце бьётся слишком быстро." : "Мертвец, как и ты.");
                return;
            case "talk":
                if (a.down || a.side == Actor.ENEMY || a.hero != null || a.key != null && a.key.equals("posse") || shun(a, h.actor)) return;
                for (Hero q : heroes.values()) if (q.partner == a) {
                    if (q != h && q.page != null && shared(q, a, q.node) && free(h)) { // sits down with them
                        h.deaf = null;
                        listen(h, q);
                        page(q);
                        hints(q);
                        return;
                    }
                    note(h, a.name + " сейчас говорит с " + q.name + ".");
                    return;
                }
                if (a.panic) {
                    a.path.clear();
                    talk(h, a, a.saw == 1 ? "witness_plain" : "witness");
                    return;
                }
                if ("watch".equals(a.key) && a.group.isEmpty()) {
                    note(h, "Ему уже не до разговоров.");
                    return;
                }
                if ("watch".equals(a.key) && talks.contains(a.group)) {
                    talk(h, a, Story.node("parley@" + path()) != null ? "parley@" + path() : "parley");
                    return;
                }
                if ("watch".equals(a.key)) {
                    talk(h, a, (a.human ? "watch" : "vamp") + (passed.contains(a.group) ? "_pass" : a.human ? "" : "_warn"));
                    return;
                }
                if (a == ward) {
                    talk(h, a, "marcus_run");
                    return;
                }
                if (mission != null && mission.has("last") && Story.str(mission, "to")
                    .equals(a.key)) {
                    talk(h, a, flags.contains("path_clear") ? Story.str(mission, "last") : a.key + "_wait");
                    return;
                }
                if (a.key != null && a.key.startsWith("civ")) {
                    String by = "civ" + a.id % 4 + "@" + path();
                    talk(h, a, a.id % 3 > 0 && Story.node(by) != null ? by : "civ" + a.id % 12);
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
                String news = c == null ? "" : Story.str(c, "talk") + "@seen";
                if (level() > 1 && c != null && Story.node(news) != null && used.add("met:" + a.key)) {
                    talk(h, a, news);
                    return;
                }
                String first = c == null ? "" : Story.str(c, "talk") + "@" + path(); // the first words depend on what is said about the party
                if (c != null && Story.node(first) != null && used.add("met:" + a.key)) talk(h, a, first);
                else if (c != null && c.has("talk")) talk(h, a, used.contains("n:" + Story.str(c, "talk")) && c.has("again") ? Story.str(c, "again") : Story.str(c, "talk"));
                else note(h, "Ему нечего тебе сказать.");
                return;
            case "away":
                order(h, a);
                return;
            case "hide":
                if (!a.down || a.hero != null) return;
                if (Story.node(a.key + "_body") != null && !used.contains("n:" + a.key + "_body")) {
                    note(h, "Сначала осмотрите его.");
                    return;
                }
                anim(h.actor, "use");
                actors.remove(a);
                note(h, "Тела больше нет. Никто его не найдёт.");
                dirty = true;
                return;
            case "search":
                if (!a.down) return;
                ember();
                if (Story.node(a.key + "_body") != null && !used.contains("n:" + a.key + "_body")) talk(h, a, a.key + "_body");
                else openLoot(h, a);
                return;
            case "feed":
                if (a.down && a.human && a.hero == null && !a.model.equals("deer")) { // the blood is still warm
                    for (Hero q : heroes.values()) if (q != h && q.sip == a) return;
                    if (used.contains("drained:" + a.id)) {
                        note(h, "Здесь уже пусто.");
                        return;
                    }
                    h.actor.path.clear();
                    h.actor.face(a.x, a.z);
                    h.sip = a;
                    h.sipT = 0;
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
                if (r.won) {
                    note(h, "Поцелуй стирает ему память. Голод отступает.");
                    soothe(a);
                }
                else {
                    note(h, "Он вырывается с криком.");
                    a.saw = 2;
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
        boolean mortal = a.side == Actor.NEUTRAL && !"watch".equals(a.key) && !"posse".equals(a.key) && a.human && !a.model.equals("deer");
        hostile(a);
        if (mortal || "watch".equals(a.key)) provoked++;
        if (hidden) {
            log(h.name + " бьёт из засады!");
            Fight.strike(this, h.actor, a, 2 + h.dice(3), 1, false, h.actor.gun && h.actor.dist(a) > 2 ? "shoot" : h.actor.claws ? "claw" : "attack");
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
        if (t.id.equals("guardpc") && (pc != 0 || caught(h))) {
            if (pc == 1) note(h, "Экраны пусты.");
            else if (pc == 2) note(h, "Доступ закрыт. Клавиатура не отвечает.");
            return;
        }
        if (t.kind.equals("cache")) {
            if (caught(h)) return;
            wrong(h, "lock");
            if (fight != null) return;
            cache(h, t);
            return;
        }
        if (t.kind.equals("exit")) {
            if (fight != null) {
                note(h, "Не сейчас: идёт бой.");
                return;
            }
            if (doom) {
                note(h, "Выходы оцеплены. Отсюда уже не уйти.");
                return;
            }
            if (mission != null) {
                note(h, t.id.equals(Story.str(mission, "to")) ? "Рано. Дорога ещё не свободна." : "Назад дороги нет.");
                return;
            }
            if (scene.name.equals("street") && !flags.contains("road_clear")) {
                note(h, "Дорога перекрыта.");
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
            if (barred(h, t)) return;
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
            wrong(h, "lock");
            if (fight != null) return;
            Roll r = roll(h, h.name, force ? "Выбить дверь: Сила" : "Взлом: Смекалка", h.stat(force ? 0 : 3) + (used.contains("try:" + t.id) ? 2 : 0), Integer.parseInt(lock));
            used.add("try:" + t.id);
            anim(h.actor, force ? "attack" : "use");
            if (force) {
                noise("bang", t.x, t.z);
                noise(h.actor, 13, "удары в дверь");
                for (Actor a : actors) if (keeps(a) && a.dist(t.x, t.z) < 16) {
                    a.rest = 0;
                    go(a, t.x, t.z);
                }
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
        if (loot.containsKey(t.id)) wrong(h, "box");
        if (fight != null) return;
        talk(h, null, node);
        if (h.actor != null) dress(h.actor);
    }

    // ---------------------------------------------------------------- powers of the blood

    /** The price of a move by the rules of the blood: Rouse checks as the book says, and a drink for the things that are cursed. */
    void pay(Sheet h, String id) {
        JsonObject v = Story.obj("moves", id);
        h.rest(id);
        if (v.has("blood")) hunger(h, Gear.num(v, "blood", 0));
        for (int i = Gear.num(v, "rouse", 0); i > 0; i--) rouse(h);
        dirty = true;
    }

    /** How it looks from outside. */
    void show(Actor a, String id, JsonObject v, Actor to) {
        String[] f = Story.str(v, "fx")
            .split(" ");
        int at = to == null || to == a ? -1 : to.id;
        if (f.length > 1) fx("k", "power", "id", a.id, "to", at, "s", f[0], "c", Integer.parseInt(f[1], 16), "m", id, "big", a.chief);
        else if (v.has("glow")) fx("k", "disc", "id", a.id, "clan", Gear.num(v, "glow", 0), "to", at);
        else if (Gear.num(v, "r", 0) == 0) fx("k", "disc", "id", a.id, "clan", Math.max(0, Math.min(3, a.sheet.clan)), "to", -1);
    }

    /** The Rouse check: one die, six and more costs nothing. */
    void rouse(Sheet h) {
        if (h.is("ghoul") && h.actor != null) damage(h.actor, 1, null); // borrowed blood is paid for with flesh
        if (!h.vitae()) return;
        int d = 1 + rnd.nextInt(10);
        if (d >= 6) return;
        hunger(h, 1);
        note(h, "Проверка Пробуждения: " + d + ". Голод растёт.");
    }

    void surge(Sheet h) {
        if (h.has("surge")) return;
        if (h.hunger >= 5) {
            note(h, "Голод 5: Кровь не слушается. Сначала поешь.");
            return;
        }
        h.buff("surge", 3);
        rouse(h);
        fx("k", "disc", "id", h.actor.id, "clan", Math.max(0, Math.min(3, h.clan)), "to", -1);
        note(h, "Прилив Крови: следующая проверка +2 кубика.");
        dirty = true;
    }

    /** What works on somebody shows on his body. */
    void sync(Sheet h) {
        Actor a = h.actor;
        dirty = true;
        Hero me = h instanceof Hero ? (Hero) h : null;
        boolean was = me != null && me.auspex;
        if (me != null) me.auspex = h.has("auspex");
        if (a == null) return;
        a.guard = (a.beast ? 2 : 0) + (h.has("guard") ? 2 : 0) + (h.has("tough") ? 2 : 0) + (h.has("marble") ? 3 : 0) + (h.has("mist") ? 6 : 0);
        a.hidden = h.has("hidden");
        boolean claws = h.has("claws") || h.has("wolf") || a.beast;
        boolean look = me != null && (was != me.auspex || a.claws != claws);
        a.claws = claws;
        if (look) things();
    }

    /** Moves on oneself; the same in a fight and outside of it. */
    void self(Sheet h, String id) {
        switch (id) {
            case "majesty":
                h.buff(id, 1);
                break;
            case "marble":
                h.buff(id, 2);
                break;
            case "awe":
                h.buff(id, 3);
                break;
            case "shape":
                h.buff("claws", 10);
                break;
            case "aim":
                h.buff("aim", 1);
                break;
            case "brace":
            case "parry":
                h.buff("guard", 1);
                break;
            case "vanish":
                h.buff("hidden", 1);
                if (fight == null || !fight.has(h.actor)) h.actor.sneak = h.actor.hero != null;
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
                if (fight == null || !fight.has(h.actor)) h.actor.sneak = h.actor.hero != null;
                break;
            case "wolf":
                h.buff("wolf", 4);
                if (h.actor.hero != null) seen(h.actor, "зверя", 10);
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
                for (Actor q : new ArrayList<>(actors)) if (q.side != h.actor.side && q.side != Actor.NEUTRAL && !q.down && q.dist(h.actor) < 3.5 && scene.open(h.actor.x, h.actor.z, q.x, q.z)) wound(q, 4 + h.level / 3, true, h.actor);
                break;
            case "cloak":
                for (Actor q : actors) if (!q.down && q.side == h.actor.side && q.dist(h.actor) < 6) {
                    q.sheet.buff("hidden", 2);
                    if (q.hero != null && (fight == null || !fight.has(q))) q.sneak = true;
                    sync(q.sheet);
                }
                break;
            default:
                throw new IllegalArgumentException(id);
        }
        sync(h);
    }

    /** What one vampire can do for another. Says why not, or null. */
    String aid(Sheet h, String id, Actor to) {
        JsonObject v = Story.obj("moves", id);
        int r = v.get("r")
            .getAsInt();
        if (to == null && v.has("self")) to = h.actor;
        if (to == null || to.side != h.actor.side || to.down || to == h.actor && !v.has("self")) return "Выберите союзника: щёлкните его или его портрет.";
        if (h.actor.dist(to) > r + 0.1) return "Союзник должен быть не дальше " + r + " шагов.";
        if (r < 4 && to != h.actor && !scene.open(h.actor.x, h.actor.z, to.x, to.z)) return "Между вами преграда.";
        Sheet t = to.sheet;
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
                break;
            default:
                throw new IllegalArgumentException(id);
        }
        if (to != h.actor) {
            h.actor.face(to.x, to.z);
            log(h.actor.name + " и " + to.name + ": " + Story.str(v, "n") + ".");
            note(t, h.actor.name + " помогает вам: " + Story.str(v, "n") + ".");
        }
        sync(t);
        return null;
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
        Roll r = roll(h, h.name, label, h.stat(label.contains("Смекалка") ? 3 : 2) + h.dice(4), need);
        if (r.beast && beast(h)) return true;
        if (!r.won) {
            note(h, to.name + " пятится, но помнит всё.");
            return true;
        }
        if (to.panic) flags.add("hushed");
        soothe(to);
        log(to.name + " моргает и не помнит последнего часа.");
        if (label.startsWith(Story.str(Story.obj("moves", "madness"), "n"))) for (Actor q : new ArrayList<>(actors)) // the lunatic clouds everybody around
            if (q != to && !q.down && q.side == Actor.NEUTRAL && q.panic && q.human && q.dist(to) < 6) {
                soothe(q);
                log(q.name + " тоже забывает, зачем бежал.");
            }
        return true;
    }

    private void glow(Hero h, Actor to) {
        anim(h.actor, "cast");
        fx("k", "disc", "id", h.actor.id, "clan", Math.max(0, Math.min(3, h.clan)), "to", to == null ? -1 : to.id);
    }

    /** Any move outside of a fight: what is meant for oneself works for minutes, what is meant for a foe begins the fight. */
    private void cast(Hero h, String id, JsonObject m) {
        JsonObject v = id.isEmpty() ? null : Story.obj("moves", id);
        if (v == null || !h.moves()
            .contains(id)) return;
        if (h.left(id) > 0) {
            note(h, "«" + Story.str(v, "n") + "» вернётся через минут: " + h.left(id) + ".");
            return;
        }
        if (h.dry(id)) {
            note(h, "Голод 5: Кровь не слушается. Сначала поешь.");
            return;
        }
        int range = v.get("r")
            .getAsInt();
        Actor to = actor(m, "to");
        boolean foe = to != null && !to.down && to.side == Actor.ENEMY;
        if (v.has("ally")) {
            String no = aid(h, id, to);
            if (no != null) {
                note(h, no);
                return;
            }
        } else switch (id) {
            case "celerity":
                h.buff("haste", 2);
                seen(h.actor, "смазанный силуэт", 10);
                break;
            case "crush":
                if (to != null) {
                    opener(h, to, 2, "cast", m);
                    return;
                }
                h.buff("might", 3);
                break;
            case "auspex":
                h.buff("auspex", 10);
                note(h, "Туман расступается. Скрытое шепчет тебе.");
                break;
            case "shape":
                self(h, id);
                note(h, "Кости ломаются и срастаются иначе. Когти и глаза зверя.");
                seen(h.actor, "когти", 10);
                break;
            case "terror":
                h.buff("awe", 3);
                break;
            case "dominate":
                if (to == null || !to.human || to.side == Actor.HERO || to.down || to.dist(h.actor) > 9) {
                    note(h, "Нужен смертный рядом, который смотрит тебе в глаза.");
                    return;
                }
                to.skip = 2;
                to.rest = 20 * 60;
                to.path.clear();
                h.actor.face(to.x, to.z);
                if (to.panic) {
                    soothe(to);
                    flags.add("hushed");
                }
                log(h.name + " приказывает: «Замри». " + to.name + " повинуется.");
                break;
            case "madness":
            case "mesmer":
            case "entrance":
            case "fright":
            case "hex": {
                if (foe) {
                    opener(h, to, range, "cast", m);
                    return;
                }
                boolean wit = id.equals("madness") || id.equals("hex") || id.equals("mesmer");
                if (!forget(h, to, range, Story.str(v, "n") + (wit ? ": Смекалка" : ": Харизма"), id.equals("madness") ? 2 : 1)) {
                    note(h, "Нужен враг или смертный на виду, до " + range + " шагов.");
                    return;
                }
                break;
            }
            default:
                if (v.has("call")) {
                    note(h, "Некого звать: вокруг тихо.");
                    return;
                }
                if (id.equals("cloak") || range == 0 && !Story.str(v, "c")
                    .equals("a")) {
                    self(h, id);
                    break;
                }
                if (range == 0 || v.has("wide")) { // around oneself
                    double far = range == 0 ? 2.5 : range;
                    to = null;
                    for (Actor q : actors) if (q.side == Actor.ENEMY && !q.down && q.dist(h.actor) < far && scene.sees(h.actor.x, h.actor.z, q.x, q.z)) to = q;
                    if (to == null) {
                        note(h, "Рядом нет врагов.");
                        return;
                    }
                    range = (int) Math.ceil(far);
                }
                opener(h, to, range, "cast", m);
                return;
        }
        pay(h, id);
        anim(h.actor, "cast");
        show(h.actor, id, v, to);
        sync(h);
        dirty = true;
    }

    /** Blood out of a bag, or somebody very old; the picky ones get little from it. */
    void drink(Sheet h, boolean old) {
        hunger(h, old ? -4 : h.bane()
            .equals("picky") ? -1 : -2);
        damage(h.actor, old ? -h.actor.max : -3, null);
        fx("k", "anim", "id", h.actor.id, "a", "feed", "w", "bag");
    }

    void item(Hero h, String it) {
        if (!h.items.contains(it)) return;
        if (it.equals("blood") || it.equals("vitae")) {
            boolean old = it.equals("vitae");
            h.items.remove(it);
            if (h.actor.hp * 2 < h.actor.max) seen(h.actor, "как раны закрываются сами", 7);
            drink(h, old);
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
        beat++;
        if (paused()) {
            still();
            return;
        }
        ticks++;
        phaseTicks++;
        if (masq >= MASQ && !doom && ending.isEmpty() && !phase.equals(CREATE) && !phase.equals(END) && wombTurn == 0 && held == null && !falling && !staged) doom();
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
                boolean here = false;
                for (Hero h : heroes.values()) here |= !h.auto;
                for (Hero h : heroes.values()) if (h.vote >= 0) {
                    n[h.vote]++;
                    sum++;
                } else if (h.auto && here) sum++; // agrees with whatever the others say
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
        for (Hero h : heroes.values()) if (h.loot != null && (h.actor == null || h.actor.down || h.auto || h.actor.dist(h.loot) > 4 || fight != null && fight.has(h.actor))) shut(h);
        trade.check();
        tell();
    }

    private void tell() {
        if (phase.equals(SCENE) && beat % 2 == 0 && !blind) {
            JsonArray a = new JsonArray();
            for (Actor q : actors) a.add(q.pack());
            String s = a.toString();
            if (!s.equals(lastActors)) {
                lastActors = s;
                all("actors", o("l", a));
            }
        }
        if (dirty || beat % 40 == 0) {
            dirty = false;
            for (Hero h : new ArrayList<>(heroes.values())) out.send(h.id, "state", state(h));
        }
    }

    // ---------------------------------------------------------------- the world waits while somebody speaks

    /** Counts always; "ticks" is the clock of the night and stands still during a talk, and with it everything that was to happen by it. */
    public int beat;
    private int pageAt;
    private static final int PATIENCE = 20 * 150;

    /** At a table of several one silent player cannot hold the night for ever. */
    boolean paused() {
        if (!phase.equals(SCENE) || fight != null || staged || scene == null || !ending.isEmpty()) return false;
        for (Hero h : heroes.values()) if (h.shop != null && h.actor != null && !h.actor.down && (heroes.size() == 1 || beat - h.shopAt < PATIENCE)) return true;
        for (Hero h : heroes.values()) if (h.node != null && h.actor != null && !h.actor.down && (heroes.size() == 1 || beat - pageAt < PATIENCE)) return true;
        return false;
    }

    /** Only those who are not in the talk may still walk and look around. */
    private void still() {
        for (Hero h : new ArrayList<>(heroes.values())) {
            if (h.host != null && (h.host.node == null || h.actor == null || h.actor.down)) release(h);
            Actor a = h.actor;
            if (a == null || a.down || a.beast || h.node != null || h.host != null) continue;
            a.walk((a.sneak ? 1.7 : 3.4) / 20);
            if (h.pendingId != null && !h.pendingAct.equals("attack")) approach(h);
            if (!paused()) return;
        }
        trade.check();
        tell();
    }

    /** Those who have something to say do not wait to be asked: the first who comes near and is seen is spoken to. */
    private void hail() {
        for (Actor a : actors) {
            if (shuns(a)) {
                Actor by = near(a);
                if (by != null && by.dist(a) < 6 && !by.sneak && scene.sees(a.x, a.z, by.x, by.z)) {
                    if (shun(a, by)) return;
                }
                continue;
            }
            if (a.down || a.side != Actor.NEUTRAL || a.panic || a == ward || a.key == null || a.key.equals("watch") || a.key.equals("friend") || used.contains("hail:" + a.key)) continue;
            JsonObject c = cast(a);
            if (c == null || !c.has("talk") || c.has("pass") && flags.contains(Story.str(c, "pass")) || c.has("silent") || used.contains("n:" + Story.str(c, "talk"))) continue;
            Hero to = null;
            for (Hero h : heroes.values()) if (free(h) && !h.auto && h.loot == null && !h.actor.sneak && h.actor.dist(a) < 5.5 && (to == null || h.actor.dist(a) < to.actor.dist(a)) && scene.sees(a.x, a.z, h.actor.x, h.actor.z)) to = h;
            if (to == null || to.pendingId != null && !to.pendingAct.equals("talk")) continue;
            used.add("hail:" + a.key);
            to.pendingId = null;
            to.actor.path.clear();
            with(to, a, "talk");
            return;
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
                    yes = flags.contains("hunt_mob") || flags.contains("hunt_inq") || flags.contains("hunt_arch") || flags.contains("hunt_tech");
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
        if (leaving > 0) for (Hero h : heroes.values()) if (h.auto && !h.leaving && h.actor != null && !h.actor.down) up--; // whoever is away goes with the others
        stirred();
        for (Hero h : heroes.values()) if (h.host != null && (h.host.node == null || h.actor == null || h.actor.down || h.actor.beast || h.host.actor == null)) release(h);
        if (up == 0 && !heroes.isEmpty() && ending.isEmpty()) {
            wipe();
            return;
        }
        if (held != null && fight == null && flags.contains("dead_barrelman")) {
            finale();
            return;
        }
        if (ticks % 20 == 0 && scene.name.equals("roof")) prize();
        if (ticks % 20 == 0 && fight == null) ember();
        if (ticks % 20 == 0 && fight == null && held != null) invite();
        if (ticks % 5 == 0 && fight == null && stirred && ending.isEmpty() && scene != null) hail();
        if (ticks % 10 == 0 && fight == null && ending.isEmpty() && scene != null && held == null && wombTurn == 0) pursue();
        if (scene == null) return;
        if (ticks % 6 == 0 || chartDue) chart();
        if (ticks % 10 == 0 && mission != null && ending.isEmpty()) lastTick();
        if (fight == null && ending.isEmpty()) {
            if (ticks % 10 == 0) patience();
            if (ticks % 5 == 0 && stirred && mission == null && wombTurn == 0) posts();
            if (ticks % 20 == 7) bodies();
            if (ticks % 20 == 17) patrol();
        }
        if (ticks % 4 == 0) mirage();
        if (!scene.cams.isEmpty()) {
            if (ticks % 40 == 0) cams();
            if (ticks % 5 == 0) for (Hero h : heroes.values()) if (h.actor != null && !h.actor.down && (h.actor.beast || h.actor.claws)) filmed(h.actor, 2);
        }
        if (fight != null) fight.tick();
        if (scene == null || !ending.isEmpty()) return;
        if (wombTurn > 0) wombTick();
        if (scene == null || !ending.isEmpty()) return;
        if (fight == null && ticks % 20 == 0) {
            // whoever holds the flash drive has to decide; asked again and again until he does
            if (scene.name.equals("roof") && settled()) for (Hero h : heroes.values()) if (h.items.contains("flash") && h.node == null && h.actor != null) {
                if (h.actor.down || h.auto) for (Hero q : heroes.values()) if (q != h && q.actor != null && !q.actor.down && (!q.auto || h.actor.down)) {
                    h.items.remove("flash");
                    q.items.add("flash");
                    log(q.name + " поднимает флешку.");
                    break;
                }
                if (!h.actor.down && h.items.contains("flash")) talk(h, null, "flash");
                break;
            }
            if (!twist.isEmpty() && flags.contains("key_" + scene.name)) {
                int n = 1 + heroes.size() / 2 + (twist.equals("quiet") ? 1 : 0);
                twist = "";
                later(20 * (6 + rnd.nextInt(20)), () -> comes(n, "", "Это была приманка. Выход отрезают!", 9));
            }
        }
        for (Hero h : new ArrayList<>(heroes.values())) {
            Actor a = h.actor;
            sip(h);
            if (a == null || a.down || fight != null && fight.has(a)) continue;
            if (h.clock(1)) {
                sync(h);
                things();
            }
            if (h.hunger < 5) h.crave = 0;
            else if (h.node == null && h.host == null && ++h.crave >= Hero.TURN) {
                h.crave = 0;
                if (craving(h)) {
                    unleash(a);
                    continue;
                }
            }
            if (h.auto && ticks % 20 == 0) tag(h);
            if (h.node == null && h.host == null) {
                if (a.walk((a.sneak ? 1.7 : 3.4) * (h.has("haste") ? 2 : 1) / 20) > 0) step(h);
                if (h.pendingId != null) approach(h);
            }
            if (scene == null) return;
        }
        for (Actor a : new ArrayList<>(actors)) if (a.panic && !a.down && a.dist(a.patrolX, a.patrolZ) < 1.2 && a.flee) {
            told(a);
        }
        actors.removeIf(a -> a.flee && !a.panic && a.path.isEmpty() && (fight == null || !fight.has(a)));
        for (Actor a : actors) if (a.hero == null && !a.down && (fight == null || !fight.has(a))) idle(a);
        gossip.tick();
        if (fight == null) for (Actor e : new ArrayList<>(actors)) {
            if (e.side != Actor.ENEMY || e.down || e.rest > 200) continue;
            if (notices(e)) break;
            if (e.hunts && !e.key.equals("posse") && ticks % 40 == e.id % 40 && e.notice < 0.3F) {
                Actor to = near(e);
                if (to != null && e.dist(to) > 3) {
                    e.rest = 0;
                    go(e, to.x, to.z);
                }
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
        if (!stirred || a.hero != null && (a.hero.slip > ticks || a.hero.node != null || a.hero.host != null)) return false;
        if (a.hero != null) r *= 1 - 0.1 * Math.min(5, a.hero.prof[3]);
        if (e.search > ticks) r *= 1.25;
        if (flags.contains("plan_stealth") && scene.name.equals("roof")) r *= 0.65;
        if (d > r) return false;
        int c = scene.aim(e.x, e.z, a.x, a.z, 1.75, a.sneak); // behind a crate one is harder to make out
        if (c == 3 || d > r * (c == 0 ? 1 : c == 1 ? a.sneak ? 0.6 : 0.85 : a.sneak ? 0.3 : 0.55)) return false;
        double t = Math.toDegrees(Math.atan2(a.x - e.x, a.z - e.z)) - e.yaw;
        t = Math.abs(((t % 360) + 540) % 360 - 180);
        return t < 75 || d < (a.sneak ? 1 : 2.5);
    }

    /** Two go together: he keeps to the side of the other, waits when the other waits and turns to him. */
    private boolean beside(Actor a) {
        Actor m = a.mate;
        if (m.down || m.panic || m.flee || !actors.contains(m) || a.dist(m) > 14) {
            a.mate = null; // from here on he goes alone
            return false;
        }
        for (Hero h : heroes.values()) if (h.partner == a) return true;
        double r = Math.toRadians(m.yaw), px = m.x + Math.cos(r) * 0.75, pz = m.z - Math.sin(r) * 0.75;
        if (!scene.walkable(px, pz) || !scene.walkable((px + m.x) / 2, (pz + m.z) / 2)) { // no room for two in the door
            px = m.x - Math.sin(r) * 0.85;
            pz = m.z - Math.cos(r) * 0.85;
        }
        double d = a.dist(px, pz);
        if (d > 2.2 || !scene.walkable(px, pz)) {
            if (a.path.isEmpty() || ticks % 10 == a.id % 10) go(a, m.x, m.z);
            a.walk(1.8 / 20);
            return true;
        }
        a.path.clear();
        if (m.rest > 0 || m.path.isEmpty()) {
            if (d > 0.5) a.path.add(new float[] { (float) px, (float) pz });
            a.walk(1.2 / 20);
            if (d <= 0.5) a.face(m.x, m.z);
            return true;
        }
        if (d < 0.02) return true;
        a.path.add(new float[] { (float) px, (float) pz });
        a.walk(Math.min(1.9 / 20, 1.3 / 20 + d * 0.06));
        a.yaw = m.yaw;
        return true;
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
            if (a.saw == 0 && fight == null) { // it was only a brawl
                a.panic = a.flee = false;
                a.path.clear();
                a.rest = 60;
                return;
            }
            if (fight != null) { // while blood is shed they only hide; whoever is left standing has time to look for them
                a.flee = false;
                a.search = ticks + 20 * 20;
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
            if (a.search > ticks) return; // does not dare to move yet
            if (!a.flee || a.path.isEmpty()) bolt(a);
            a.walk(2.3 / 20);
            return;
        }
        if (a.flee && !a.panic && a.key != null && a.key.startsWith("civ") && a.path.isEmpty()) a.flee = false;
        if (a.mate != null && beside(a)) return;
        if (a.still && a.path.isEmpty()) return;
        if (a.path.isEmpty() && a.side == Actor.ENEMY && a.patrolX == a.homeX && a.patrolZ == a.homeZ && a.dist(a.homeX, a.homeZ) > 1.5) go(a, a.homeX, a.homeZ); // back to his post
        if (!a.path.isEmpty()) {
            for (Hero h : heroes.values()) if (h.partner == a) return;
            a.walk((a.flee ? 4.5 : a.hunts ? 2.9 : a.model.equals("deer") ? 1.4 : 1.3) / 20);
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
            flags.add("barrel_seen");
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
                noise("trap", t.x, t.z);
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

    /** The dots of the sheet, and the step of the blood that the next ones ask for. */
    private JsonObject dots(Hero me) {
        JsonObject d = o("sta", 2 + me.sta, "hp", me.max());
        if (me.clan < 0) return d;
        JsonArray own = new JsonArray(), arts = new JsonArray(), known = new JsonArray();
        JsonObject ask = new JsonObject();
        for (int i = 0; i < 4; i++) own.add(new JsonPrimitive(me.own(i)));
        for (String k : "str dex cha wit hp guns melee brawl stealth will".split(" ")) ask.addProperty(k, me.ask(k));
        for (String k : me.ahead()) arts.add(o("id", k, "ask", me.ask(k)));
        for (int i = 0; i < 2; i++) known.add(new JsonPrimitive(me.born(i)));
        for (String k : me.arts) known.add(new JsonPrimitive(k));
        d.add("own", own);
        d.add("ask", ask);
        d.add("arts", arts);
        d.add("known", known);
        return d;
    }

    /** What the party is about, and what it has come across. Nothing here that has not been said or found. */
    private JsonObject quests(Hero me) {
        JsonObject q = Story.ROOT.getAsJsonObject("quest"), r = o("name", Story.str(q, "name"), "why", Story.str(q, "why"));
        if (phase.equals(SCENE) && scene != null) {
            r.addProperty("where", Story.str(Story.obj("places", scene.name), "name"));
            r.addProperty("step", goal(me));
            String why = Story.str(q.getAsJsonObject("why_at"), scene.name);
            r.addProperty("why", mission != null || why.isEmpty() ? Story.str(q, "last") : why);
        } else r.addProperty("step", Story.str(q, voteKind == null ? "wait" : voteKind.equals("plan") ? "plan" : "table"));
        JsonArray l = new JsonArray();
        if (!me.secret.isEmpty()) l.add(o("id", "secret", "t", "Тайная цель", "d", fill(Story.str(Story.ROOT.getAsJsonObject("secrets"), me.secret), me), "icon", "mask", "done", me.secretDone, "own", true));
        for (JsonElement e : Story.list("leads")) {
            JsonObject v = e.getAsJsonObject();
            String id = Story.str(v, "id");
            boolean on = flags.contains("lead_" + id);
            for (JsonElement c : v.getAsJsonArray("if")) on |= is(c.getAsString(), null);
            if (on && !visited.contains(id) && turn < 10) l.add(o("id", id, "t", (v.has("secret") ? "Тайное место: " : "Новый след: ") + Story.str(Story.obj("places", id), "name"), "d", fill(Story.str(v, "t"), me), "icon", v.has("secret") ? "open" : "look"));
        }
        if (hunted()) l.add(o("id", "prey", "t", "Нарушитель Маскарада: " + Story.str(prey, "name"), "d", (visited.contains(preyAt) && !(scene != null && scene.name.equals(preyAt)) ? "Вы искали его здесь: " : "Где его видели: ") + Story.str(Story.obj("places", preyAt), "name") + "." + (flags.contains("prey_job") ? " Двор ждёт его." : ""), "icon", "claw"));
        for (JsonElement e : Story.list("sides")) {
            JsonObject v = e.getAsJsonObject();
            if (is(Story.str(v, "if"), me) && (!v.has("off") || !is(Story.str(v, "off"), me))) l.add(o("id", Story.str(v, "id"), "t", Story.str(v, "t"), "d", fill(Story.str(v, "d"), me), "icon", v.has("icon") ? Story.str(v, "icon") : "search", "low", v.has("low")));
        }
        for (Map.Entry<String, JsonElement> e : Story.ROOT.getAsJsonObject("hints")
            .entrySet()) if (flags.contains("hint_" + e.getKey())) l.add(o("id", "hint_" + e.getKey(), "t", "Надпись: " + Story.item(e.getKey()), "d", fill(Story.str(e.getValue()
                .getAsJsonObject(), "t"), me), "icon", e.getKey(), "low", true));
        r.add("side", l);
        return r;
    }

    private String goal(Hero me) {
        if (mission != null) return flags.contains("path_clear") && ward == null && mission.has("last") ? keyedName(Story.str(mission, "to")) + " ждёт." : Story.str(mission, "goal");
        for (JsonElement e : Story.obj("places", scene.name)
            .getAsJsonArray("goals")) {
            JsonObject g = e.getAsJsonObject();
            if (is(Story.str(g, "if"), me)) return fill(Story.str(g, "t"), me);
        }
        return "";
    }

    // ---------------------------------------------------------------- the map that the party draws while it walks

    /** What has been seen of every place, a bit for a square metre. One map for all: whoever comes later or walks another way finds it drawn. */
    private final Map<String, java.util.BitSet> charts = new java.util.HashMap<>();
    private final Map<Hero, double[]> stood = new java.util.HashMap<>();
    private boolean chartDue;

    private void chart() {
        if (scene == null) return;
        java.util.BitSet b = charts.computeIfAbsent(scene.name, k -> new java.util.BitSet());
        List<Integer> fresh = new ArrayList<>();
        for (Hero h : heroes.values()) {
            Actor a = h.actor;
            if (a == null || a.down) continue;
            double[] p = stood.get(h);
            if (!chartDue && p != null && Math.hypot(p[0] - a.x, p[1] - a.z) < 0.8 && ticks % 80 != 0) continue;
            stood.put(h, new double[] { a.x, a.z });
            scene.chart(b, a.x, a.z, scene.indoor ? 10 : 13, fresh);
        }
        if (chartDue) for (Hero h : heroes.values()) chart(h);
        else if (!fresh.isEmpty()) {
            JsonArray c = new JsonArray();
            for (int i : fresh) c.add(new JsonPrimitive(i));
            all("map", o("p", scene.name, "c", c));
        }
        chartDue = false;
    }

    /** All of it again, for one who has nothing on the paper yet. */
    private void chart(Hero h) {
        if (scene == null) return;
        StringBuilder s = new StringBuilder();
        byte[] l = charts.getOrDefault(scene.name, new java.util.BitSet())
            .toByteArray();
        for (byte b : l) s.append(Character.forDigit(b >> 4 & 15, 16))
            .append(Character.forDigit(b & 15, 16));
        out.send(h.id, "map", o("p", scene.name, "all", s.toString()));
    }

    private JsonObject state(Hero me) {
        JsonObject s = o("turn", turn, "phase", phase, "scene", scene == null ? "elysium" : scene.name, "masq", masq, "crime", crime, "top", MASQ, "turns", TURNS, "me", me.index, "time", ticks);
        JsonArray l = new JsonArray();
        for (Hero h : heroes.values()) {
            JsonArray it = new JsonArray();
            if (h == me) for (String i : h.items) it.add(new JsonPrimitive(i));
            l.add(o("i", h.index, "user", h.user, "name", h.name, "clan", h.clan, "ready", h.ready, "hp", h.actor == null ? h.hp : h.actor.hp, "max", h.max(), "hunger", h.hunger, "disc", h.disc(), "vote", h.vote, "leaving", h.leaving, "actor", h.actor == null ? -1 : h.actor.id, "flash", h.items.contains("flash"), "auto", h.auto, "level", h.level, "items", it, "look", h.look()));
        }
        s.add("heroes", l);
        JsonArray st = new JsonArray();
        for (int i = 0; i < 4; i++) st.add(new JsonPrimitive(me.stat(i)));
        s.add("st", st);
        s.add("route", route);
        JsonArray bag = new JsonArray(), mv = new JsonArray(), pr = new JsonArray();
        s.addProperty("cash", me.cash);
        s.addProperty("st0", me.stat(0));
        for (Gear g : me.bag) {
            JsonObject q = g.pack();
            q.addProperty("w", me.where(g));
            bag.add(q);
        }
        for (String q : me.more()) mv.add(o("id", q, "left", me.left(q)));
        for (int q : me.prof) pr.add(new JsonPrimitive(q));
        s.add("sheet", dots(me));
        s.add("quests", quests(me));
        JsonArray bf = new JsonArray(), hn = new JsonArray();
        for (Map.Entry<String, Integer> e : me.buffs.entrySet()) bf.add(o("id", e.getKey(), "s", (e.getValue() + 19) / 20));
        for (String q : flags) if (q.startsWith("hint_")) hn.add(new JsonPrimitive(q.substring(5)));
        s.add("buffs", bf);
        s.add("hints", hn);
        s.addProperty("code", codes[right]);
        s.addProperty("str", me.own(0));
        s.add("cd", o("0", me.left(me.born(0)), "1", me.left(me.born(1))));
        s.add("bag", bag);
        s.add("moves", mv);
        s.add("prof", pr);
        Gear melee = me.melee(), ranged = me.ranged();
        s.add("sum", o("melee", me.blow(melee), "shot", ranged == null ? 0 : me.shot(), "armor", me.armor(), "steps", 4 + me.stat(1) + me.bonus("steps") + Math.min(0, me.ease())));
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
        }
        if (fight != null) s.add("fight", fight.state(me));
        return s;
    }

    /** For the tests: straight to a place or an ending. */
    String dealt() {
        return new java.util.TreeMap<>(loot).toString();
    }

    public void jump(String to) {
        if (to.equals("kit")) { // a hero with every weapon, the parts for them, two steps of the blood to spend and half of the secrets
            Hero h = heroes.values()
                .iterator()
                .next();
            h.level = 4;
            h.points = 2;
            for (int i = 0; i < 5; i++) h.prof[i] = i % 3;
            for (String s : "pistol tommy revolver bat katana".split(" ")) h.bag.add(Gear.roll(rnd, s, 4));
            for (String s : "silencer redsight longmag foldstock pearl nails wire tape whet drum foregrip".split(" ")) h.bag.add(Gear.roll(rnd, s, 3));
            for (String s : "clue:car clue:letter clue:story prey:known".split(" ")) run(s, h);
            flags.addAll(Arrays.asList("debt", "hint_vitae", "hint_amulet"));
            h.secret = "save";
            refresh(h);
            return;
        }
        if (to.equals("junk")) { // a named foe on the ground whose weapon has broken
            Hero h = heroes.values()
                .iterator()
                .next();
            float[] p = free(h.actor.x + 1, h.actor.z, null);
            Actor a = foe("sheriff", "x", p[0], p[1], 0);
            damage(a, 999, null);
            a.bag.get(0).junk = true;
            openLoot(h, a);
            return;
        }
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
                if (h.actor != null) dress(h.actor);
                for (String c : "ledger letter doctor net nefandi".split(" ")) run("clue:" + c, null);
            }
            return;
        }
        if (to.startsWith("arms")) { // everybody gets something new to hold
            String[] l = (to.equals("arms:0") ? "fireaxe!,cap,scarf,jeans,boots axe!,beanie,suit,belt,slacks,oxfords,signet katana!,tophat,trench sledge,crown,fur sword,plague,robe machete,shades,hoodie,chain hammer,gasmask,vest,pack cane,hat,coat"
                : to.equals("arms:1") ? "auto,shades,trench,cargo,cossacks shotgun,bandana,biker,dogtags,leathers,waders rifle,beanie,fur,pack dragon,gasmask,robe,belt smg,hat,suit crossbow,plague,coat tommy,tophat,hoodie,scarf uzi,crown,suit"
                : to.equals("arms:4") ? "pistol+ revolver+ uzi+! smg+! tommy+! shotgun+! sawn+ auto+!" : to.equals("arms:5") ? "rifle+! crossbow+! dragon+! bat+! sledge+! axe+! katana+! knuckles+" : to.equals("arms:6") ? "hammer+ cane+ dagger+ blade+ sword+! machete+ fireaxe+! tommy" : to.equals("arms:2") ? "bat,beanie,sweater,greaves,sneakers axe,shades,vest,pack,jeans,waders katana,mask,trench blade,cap,suit,scarf dagger,helmet,robe,chain knuckles,crown,jacket pistol,tophat,fur sword,pistol,gasmask,coat,belt" : "uzi,uzi dagger,hammer revolver,machete fireaxe sword,sawn tommy rifle fireaxe!").split(" ");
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
                    Gear g = Gear.roll(rnd, s.replace("!", "")
                        .replace("+", ""), 5);
                    for (int k = 0; k < 5 && s.contains("+"); k++) {
                        Gear p = g.find(rnd, 5, 3);
                        if (p != null) g.fix(p);
                    }
                    g.both = s.endsWith("!");
                    h.bag.add(g);
                    h.worn[g.slot < 2 ? at++ : g.slot] = g;
                }
                if (i == 0) {
                    h.arts.addAll(Arrays.asList("share", "swarm"));
                    for (String s : "rifle dragon tome locket whistle knuckles".split(" ")) h.bag.add(Gear.roll(rnd, s, 5));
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
        if (to.equals("market")) { // before the trader of this place, with a full purse and a heavy bag
            Hero h = heroes.values()
                .iterator()
                .next();
            actors.removeIf(a -> a.hero == null && (a.key == null || !a.key.startsWith("fence_")));
            for (Actor a : actors) if (a.hero == null) {
                float[] p = free(a.x + 1, a.z + 1, h.actor);
                h.actor.x = p[0];
                h.actor.z = p[1];
                h.cash = 300;
                for (int i = 0; i < 260; i++) h.bag.add(Gear.find(rnd, i % 6, false));
                for (String i : "blood blood molotov gas frag vitae amulet camera ticket keycard".split(" ")) h.items.add(i);
                talk(h, a, a.key);
                dirty = true;
                return;
            }
            return;
        }
        if (to.startsWith("toss")) { // somebody strong between the furniture, a foe a few steps away
            Hero h = heroes.values()
                .iterator()
                .next();
            fight = null;
            actors.removeIf(a -> a.hero == null);
            h.items.addAll(Arrays.asList("molotov", "gas", "frag"));
            h.extra[0] = 6 - h.own(0) + h.extra[0];
            h.hunger = 0;
            dress(h.actor);
            String want = to.substring(4);
            for (int i = 0; i < scene.props.size(); i++) if (!scene.props.get(i).gone && scene.props.get(i).type.equals(want)) {
                Scene.Prop p = scene.props.get(i);
                for (int k = 0; k < 400; k++) {
                    double b = rnd.nextDouble() * 6.283, c = rnd.nextDouble() * 6.283, x = p.x + Math.sin(b) * 1.3, z = p.z + Math.cos(b) * 1.3, tx = x + Math.sin(c) * 5, tz = z + Math.cos(c) * 5;
                    if (!scene.walkable(x, z) || !scene.reach(i, x, z) || !scene.walkable(tx, tz) || scene.aim(x, z, tx, tz, 1.75, false) > 0) continue;
                    h.actor.path.clear();
                    h.actor.x = x;
                    h.actor.z = z;
                    Actor a = foe("guard", "range", tx, tz, 0);
                    a.hp = a.max = 90;
                    a.skip = 99;
                    startFight(h.actor, a, "range");
                    if (fight != null) fight.first(h.actor);
                    return;
                }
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
            a.sheet.hunger = 5;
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
        if (to.startsWith("waylay:")) { // stopped on the way to that place
            fight = null;
            later.clear();
            if (scene != null) clearScene();
            voteKind = null;
            waylay(to.substring(7));
            return;
        }
        if (to.startsWith("marks:")) {
            masq = Integer.parseInt(to.substring(6));
            dirty = true;
            return;
        }
        if (to.startsWith("hunt:")) { // so many marks, and those who come for them are on their way
            masq = Math.min(MASQ, Integer.parseInt(to.substring(5)));
            if (masq >= MASQ) doom();
            else dispatch();
            return;
        }
        if (to.equals("strange") || to.equals("squads")) { // the new ones side by side
            Actor me = null;
            fight = null;
            later.clear();
            actors.removeIf(a -> a.hero == null);
            for (Hero h : heroes.values()) if (h.actor != null && me == null) me = h.actor;
            int i = 0;
            for (String s : (to.equals("squads") ? "av_father av_hunter av_sister justicar templar swat_lead swat swat_fire quad overseer trooper hitmark tar staker weaver" : "police lupine gargoyle surgeon orderly risen starveling court sheriff prince").split(" ")) {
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
            for (Hero h : heroes.values()) close(h);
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
            boolean any = false;
            for (Actor a : actors) any |= a.down && a.hero == null && !a.spoils().isEmpty();
            if (!any) for (Actor a : actors) if (a.down && a.hero == null) for (Gear g : a.bag) g.junk = false;
            for (Actor a : actors) if (a.down && a.hero == null && !a.spoils().isEmpty()) for (Hero h : heroes.values()) if (!h.user.startsWith("Player_") && h.actor != null) {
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
        if (to.equals("cops")) { // three officers, a body and somebody who drinks from it
            Hero h = heroes.values()
                .iterator()
                .next();
            Actor me = h.actor;
            later.clear();
            actors.removeIf(a -> a.hero == null);
            String[] l = { "police", "police2", "police3" };
            for (int i = 0; i < 3; i++) {
                float[] p = free(me.x - 2 + i * 2, me.z - 2.5, null);
                Actor a = foe(l[i], "", p[0], p[1], 0);
                a.side = Actor.NEUTRAL;
                a.still = true;
            }
            float[] p = free(me.x + 1, me.z, null);
            Actor b = civ(p[0], p[1], p[0], p[1]);
            b.down = true;
            b.hp = 0;
            crime = 3;
            hot = false;
            me.path.clear();
            me.face(b.x, b.z);
            h.sip = b;
            h.sipT = 0;
            dirty = true;
            return;
        }
        if (to.equals("bite")) {
            seen(heroes.values()
                .iterator()
                .next().actor, "укус", 12);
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
            mission = turned(Story.ROOT.getAsJsonObject("after")
                .getAsJsonObject(wish));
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

    /** For the tests: whether he listens to somebody else, and how many answers there are. */
    public int hears(UUID id) {
        Hero h = heroes.get(id);
        return h == null || h.host == null || h.host.node == null ? 0 : h.host.options.length;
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
