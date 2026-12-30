import java.util.*;
import com.google.gson.*;
import com.larper.wod.game.*;

/** Bots play whole campaigns without Minecraft: node tools/sim.js [games]. */
public class Sim {
    public static void main(String[] a) {
        int games = Integer.parseInt(a[0]), bad = 0; Session.blind = true;
        int turnOf = Integer.parseInt(a[1]) / 100000, no = 0; if (System.getenv("TUNE") == null) for (String p : "club metro forest clinic roof womb morgue refuge flat station opera pavilion aurora crypt hearth court pier den bridge street".split(" ")) { if (no++ % 8 != turnOf) continue; Set<String> lost = new TreeSet<>(); for (int k = 0; k < 60; k++) { Scene c = new Scene(p, k * 7919); for (Scene.Thing t : c.things) if (t.kind.equals("door")) c.open(t.id);
            for (Scene.Thing t : c.things) { List<float[]> w = c.path(c.spawnX, c.spawnZ, t.x, t.z); double x = w.isEmpty() ? c.spawnX : w.get(w.size() - 1)[0], z = w.isEmpty() ? c.spawnZ : w.get(w.size() - 1)[1]; if (Math.hypot(x - t.x, z - t.z) > (t.kind.equals("trap") ? .7 : t.kind.equals("npc") ? 1.7 : 2.3)) lost.add(t.id + " " + t.x + " " + t.z); }
            if (p.equals("womb")) for (float[] w : c.path(c.spawnX, c.spawnZ, 1, 1)) if (w[0] < 3 || w[1] < 1 || w[0] > 53) lost.add("leak"); }
            if (!lost.isEmpty()) { bad++; System.out.println("UNREACHABLE " + p + " " + lost); } }
        Map<String, Integer> ends = new TreeMap<>(), stats = new TreeMap<>();
        Set<String> nodes = new TreeSet<>(), marks = new TreeSet<>();
        long ticks = 0; int[][] won = new int[17][4];
        for (int n = 1; n < 9 && a[1].equals("0") && System.getenv("TUNE") == null; n++) { // Marcus falls in the middle of a fight and nobody touches anything any more
            Session s = new Session((to, k, o) -> {}, n);
            for (int i = 0; i < n; i++) { UUID u = new UUID(9, i); s.join(u, "B" + i); s.act(u, o("a", "create", "name", "B" + i, "clan", i % 4, "ready", true)); }
            for (int i = 0; i < 100; i++) s.tick();
            s.jump("roof"); for (int i = 0; i < 200; i++) s.tick();
            s.jump("marcus"); boolean was = s.fight != null, ok = false;
            for (int i = 0; i < 160 && !ok; i++) { s.tick(); for (Hero h : s.heroes.values()) ok |= "flash".equals(s.node(h.id)); }
            if (!was || !ok) throw new IllegalStateException("GAME stands still after the death of Marcus, players " + n + " fight " + was);
            System.out.println("GAME marcus dies in a fight, players " + n + ": the choice opens");
        }
        for (int g = Integer.parseInt(a[1]), last = g + games; g < last; g++) {
            Random r = new Random(g * 31L + 7);
            Map<UUID, JsonObject> state = new HashMap<>();
            int[] fights = new int[3], turn = { 1, g };
            List<String> tail = new ArrayList<>();
            Session s = new Session((to, k, o) -> {
                if (k.equals("shop")) shops.put(to, o);
                if (k.equals("mark")) { marks.add(o.get("id").getAsString()); if (o.get("id").getAsString().startsWith("f:prey") && to.equals(new UUID(turn[1], 0))) stats.merge(o.get("id").getAsString(), 1, Integer::sum); }
                if (k.equals("state")) { state.put(to, o); int t = o.get("turn").getAsInt(), was = turn[0]; if (FOCUS == null && t > was + 1 && t != Session.TURNS) throw new IllegalStateException("turn jumps " + was + " -> " + t); turn[0] = t; }
                if (TRACE != null && k.equals("log") && to.equals(new UUID(turn[1], 0))) System.out.println("L " + turn[0] + " " + o);
                if (k.equals("dice") && ours(state.get(to), o.get("who").getAsString()) && to.equals(state.keySet().stream().findFirst().orElse(null))) { String b = "dice t" + (turn[0] < 4 ? "01-03" : turn[0] < 7 ? "04-06" : turn[0] < 10 ? "07-09" : "10-12"); int d = o.getAsJsonArray("d").size(); String l = o.get("l").getAsString(); if (l.startsWith("Удар") || l.startsWith("Выстрел")) { stats.merge(b + " sum", d, Integer::sum); stats.merge(b + " n", 1, Integer::sum); if (d >= 10) stats.merge(b + " big", 1, Integer::sum); } }
                if (k.equals("log")) { tail.add(o.toString()); if (tail.size() > 12) tail.remove(0); }
                if (k.equals("fx")) { String f = o.get("k").getAsString(); if (f.equals("fight")) fights[0]++; if (f.equals("beast")) fights[1]++; if (to.equals(new UUID(turn[1], 0)) && f.equals("frenzy")) { boolean me = false; for (JsonElement e : state.containsKey(to) ? state.get(to).getAsJsonArray("heroes") : new JsonArray()) me |= e.getAsJsonObject().has("actor") && e.getAsJsonObject().get("actor").getAsInt() == o.get("id").getAsInt(); frenzy[me ? 0 : 1]++; } if (to.equals(new UUID(turn[1], 0)) && f.equals("sober")) frenzy[2]++; if (f.equals("fightend") && o.get("won").getAsBoolean()) fights[2]++; if (f.equals("fightend") && o.get("fled").getAsBoolean()) fights[0]--; }
            }, g);
            int n = System.getenv("PARTY") == null ? 1 + g % 8 : Integer.parseInt(System.getenv("PARTY"));
            List<UUID> ids = new ArrayList<>();
            for (int i = 0; i < n; i++) { UUID u = new UUID(g, i); ids.add(u); s.join(u, "Bot" + i); }
            int style = r.nextInt(3); kind = style; curious = g / 8 % 2 == 1; gentle = g / 8 % 4 == 3; if (gentle) style = kind = 0; wise = g / 8 % 3 == 0 && !gentle; int w = wise ? n + 8 : n; // 0 talks, 1 fights, 2 anything
            Map<UUID, Set<String>> done = new HashMap<>();
            String scene = "";
            Map<String, String> need = new HashMap<>(); need.put("pavilion", "hint_camera"); need.put("aurora", "hint_dossier"); need.put("crypt", "hint_vitae hint_amulet");
            shops.clear(); String card = ""; int since = 0, leg = 0; Map<Actor, int[]> life = new IdentityHashMap<>(); int[] seen = new int[2];
            try {
                for (;;) {
                    s.tick(); ticks++; since++;
                    String band = (n == 1 ? "solo" : n < 5 ? "few" : "many") + " t" + (s.turn < 4 ? "01-03" : s.turn < 7 ? "04-06" : s.turn < 10 ? "07-09" : "10-12") + " ";
                    if (s.fight != null) for (Actor x : s.actors) if (x.side == 1) { int[] q = life.computeIfAbsent(x, k -> new int[] { k.hp, 0, 0 }); if (x.hp < q[0]) { q[1]++; if (x.down && q[2] == 0) { q[2] = 1; stats.merge("blow " + band + "killed", 1, Integer::sum); stats.merge("blow " + band + "hits", q[1], Integer::sum); if (q[1] == 1) stats.merge("blow " + band + "once", 1, Integer::sum); } } q[0] = x.hp; }
                    if (fights[0] > seen[0] && s.fight != null) { int foes = 0, us = 0; for (Actor x : s.took()) if (x.hero != null) us++; else if (x.side == 1) foes++; stats.merge("blow " + band + "foes", foes, Integer::sum); stats.merge("blow " + band + "heroes", us, Integer::sum); stats.merge("blow " + band + "starts", 1, Integer::sum); }
                    if (fights[0] != seen[0]) { stats.merge("blow " + band + "fights", fights[0] - seen[0], Integer::sum); seen[0] = fights[0]; } if (fights[2] > seen[1]) { stats.merge("blow " + band + "won", fights[2] - seen[1], Integer::sum); seen[1] = fights[2]; }
                    if (TRACE != null && s.beat % 1200 == 0) { System.out.println("T " + s.beat / 1200 + " " + s.phase + " " + s.fight); for (Hero q : s.heroes.values()) System.out.println("H " + q.name + " " + (q.actor == null ? "-" : q.actor.x + "," + q.actor.z + " down " + q.actor.down + " path " + q.actor.path.size() + " beast " + q.actor.beast) + " leaving " + q.leaving + " node " + s.node(q.id) + " walk " + (q.actor == null ? "" : s.scene.walkable(q.actor.x, q.actor.z))); }
                    if (s.over >= 0 && s.ticks >= s.over) break;
                    if (s.beat > 20 * 60 * 240) throw new IllegalStateException("hangs in " + s.phase + " turn " + s.turn + " fights " + fights[0] + " " + s.fight + " ending " + s.ending);
                    if (s.beat % 6 != 0) continue;
                    if (STRONG && s.ending.isEmpty() && !(FOCUS != null && s.masq > 9)) { int cap = new int[] { 3, 7, 9 }[g % 3]; s.masq = Math.min(s.masq, cap); for (Hero q : s.heroes.values()) if (q.actor != null && !q.actor.down) q.actor.hp = Math.max(q.actor.hp, q.actor.max * 3 / 4); }
                    if ("6".equals(FOCUS) && leg == 0 && s.turn >= 6 && s.ending.isEmpty()) { leg++; s.masq = 10; }
                    if (FOCUS != null && !FOCUS.equals("6") && (FOCUS.equals("1") || leg == 0) && s.phase.equals("table") && s.ending.isEmpty() && s.beat % 60 == 0) { if (FOCUS.equals("5")) { leg++; s.jump("last:" + "prince monster anarch elder dawn betrayal train premiere rats baron sister seneschal".split(" ")[(g + g / 100000) % 12]); } else if (FOCUS.equals("3")) { leg++; s.jump("gift"); s.jump("roof"); } else if (FOCUS.equals("4")) { leg++; s.jump("womb"); s.jump("open:womb_fold"); for (Hero q : s.heroes.values()) { q.actor.x = 11 + q.index % 3; q.actor.z = 5 + q.index / 3; } } else if (leg < 2) s.jump(leg++ == 0 ? FOCUS.equals("2") ? "hearth" : new String[] { "pavilion", "aurora", "crypt" }[g % 3] : "roof"); }
                    String now = s.scene == null ? "" : s.scene.name;
                    if (s.phase.equals("table") && !s.eventId.isEmpty() && !s.eventId.equals(card)) { card = s.eventId; stats.merge("way " + s.path() + " e:" + card, 1, Integer::sum); }
                    if (!now.equals(scene) && !now.isEmpty() && s.ending.isEmpty()) stats.merge("way " + s.path() + " p:" + now, 1, Integer::sum);
                    if (!now.equals(scene)) { scene = now; since = 0; done.clear(); if (FOCUS == null && s.turn < 12 && need.containsKey(now)) for (String q : need.get(now).split(" ")) if (!s.flags.contains(q)) throw new IllegalStateException("came to " + now + " without " + q); }
                    if (r.nextInt(30000) == 0 && s.heroes.size() > 1) { s.leave(ids.get(r.nextInt(ids.size()))); stats.merge("left", 1, Integer::sum); }
                    for (UUID u : ids) {
                        Hero h = s.heroes.get(u);
                        if (h == null) continue;
                        if (r.nextInt(500) == 0) s.act(u, o("a", "chat", "t", "hi"));
                        if (s.phase.equals("create")) { if (!h.ready) s.act(u, o("a", "create", "name", "Бот " + h.index, "clan", r.nextInt(4), "ready", true, "q", arr(r))); continue; }
                        if (s.phase.equals("end")) { s.act(u, o("a", "home")); continue; }
                        if (s.phase.equals("table")) { if (h.vote < 0 && s.voteCount() > 0) s.act(u, o("a", "vote", "n", lair(state.get(u), pick("vote" + s.turn, s.voteCount(), r), r))); if (r.nextInt(50) == 0) s.act(u, o("a", "ask", "q", "l1")); continue; }
                        if (r.nextInt(h.auto() ? 900 : 6000) == 0) { s.act(u, o("a", "auto")); stats.merge("auto", 1, Integer::sum); }
                        int ears = s.hears(u); if (ears > 0) { stats.merge("listening", 1, Integer::sum); if (r.nextInt(4) == 0) s.act(u, o("a", "hint", "n", r.nextInt(ears))); if (r.nextInt(40) == 0) s.act(u, o("a", "close")); if (r.nextInt(10) == 0) s.act(u, o("a", "move", "x", 5, "z", 5)); if (h.actor != null && !h.actor.path.isEmpty() && s.hears(u) > 0) throw new IllegalStateException("walks while he listens"); continue; }
                        String node = s.node(u);
                        if (node != null) { nodes.add(node); int c = s.optionCount(u); s.act(u, o("a", "choose", "n", style == 1 && r.nextBoolean() ? c - 1 : pick(node + c + "/", c, r))); continue; }
                        if (h.actor == null || h.actor.down || h.auto()) continue;
                        if (shops.containsKey(u) && shops.get(u).has("name")) { market(s, u, h, r); continue; }
                        JsonObject f = state.containsKey(u) && state.get(u).has("fight") ? state.get(u).getAsJsonObject("fight") : null;
                        if (s.fight != null && f != null && f.get("flee").getAsString().isEmpty() && s.fight.has(h.actor) && r.nextInt(h.actor.hp * 3 < h.actor.max ? 4 : 120) == 0) { s.act(u, o("a", "flee")); if (s.fight == null || !s.fight.has(h.actor)) stats.merge("fled", 1, Integer::sum); continue; }
                        if (s.fight != null && f != null && f.get("cur").getAsInt() == h.actor.id) { cur = state.get(u); fight(s, u, h, f, r); continue; }
                        if (f != null) for (JsonElement e : f.getAsJsonArray("order")) if (e.getAsInt() == h.actor.id) f = null;
                        if (!h.actor.path.isEmpty() || r.nextInt(3) > 0) continue;
                        explore(s, u, h, r, done.computeIfAbsent(u, q -> new HashSet<>()), since, style);
                    }
                }
                stats.merge("way " + s.path() + " end:" + s.ending, 1, Integer::sum); ends.merge(s.ending, 1, Integer::sum); if (wise) stats.merge("careful end " + s.ending, 1, Integer::sum); else stats.merge("careless end " + s.ending, 1, Integer::sum);
                for (String q : "dead_firstborn bara_gift hearth_seen".split(" ")) if (s.flags.contains(q)) stats.merge("secret " + q, 1, Integer::sum); if (nodes.contains("kira_told")) stats.merge("kira told", 1, Integer::sum); stats.merge("path " + s.path(), 1, Integer::sum); stats.merge("kills", s.kills, Integer::sum); stats.merge("spared", s.spared, Integer::sum); for (String p : "morgue refuge womb flat station opera clinic pavilion aurora crypt".split(" ")) if (s.flags.contains("key_" + p)) stats.merge("been " + p, 1, Integer::sum);
                String z = "size " + n + " "; stats.merge(z + "lost fights%", 0, Integer::sum); won[w][0] += fights[0]; won[w][1] += fights[2]; won[w][2]++; if (Arrays.asList("ashes", "caul", "late", "escaped", "vivisect", "fallen", "orphan").contains(s.ending)) won[w][3]++;
                stats.merge("frenzy heroes", frenzy[0], Integer::sum); stats.merge("frenzy others", frenzy[1], Integer::sum); stats.merge("sober", frenzy[2], Integer::sum); if (frenzy[0] > 0) stats.merge("games with a beast", 1, Integer::sum); for (Hero h : s.heroes.values()) stats.merge("last hunger " + h.hunger, 1, Integer::sum); Arrays.fill(frenzy, 0);
                for (Hero h : s.heroes.values()) { stats.merge("things sum", h.bag.size() + h.items.size(), Integer::sum); stats.merge("things n", 1, Integer::sum); stats.merge("cash left", h.cash, Integer::sum); int most = 0; for (String q : h.items) most = Math.max(most, Collections.frequency(h.items, q)); if (most > 9) stats.merge("ten of one kind", 1, Integer::sum); }
                stats.merge("fights", fights[0], Integer::sum); stats.merge("won", fights[2], Integer::sum); stats.merge("beasts", fights[1], Integer::sum); stats.merge("masq", s.masq, Integer::sum); stats.merge("patron " + s.patron, 1, Integer::sum);
                if (s.flags.contains("womb_in")) stats.merge("womb in", 1, Integer::sum); if (s.flags.contains("womb_out")) stats.merge("womb out", 1, Integer::sum); for (Hero h : s.heroes.values()) stats.merge("level " + h.level, 1, Integer::sum); for (Hero h : s.heroes.values()) { String b = n == 1 ? "solo" : n < 5 ? "few" : "many"; stats.merge("grown " + b + " sum", h.level, Integer::sum); stats.merge("grown " + b + " n", 1, Integer::sum); }
                for (String q : "mob inq arch tech".split(" ")) if (s.flags.contains("hunt_" + q)) stats.merge("hunt " + q, 1, Integer::sum); if (s.masq >= 10) stats.merge("fallen", 1, Integer::sum); if (s.flags.contains("hushed")) stats.merge("hushed", 1, Integer::sum); if (s.flags.contains("wiped")) stats.merge("wiped", 1, Integer::sum);
                for (String c : s.clues) stats.merge("clue " + c, 1, Integer::sum);
                for (Hero h : s.heroes.values()) if (!h.secret.isEmpty()) stats.merge("secret " + h.secret + (h.secretDone ? " done" : " failed"), 1, Integer::sum);
            } catch (Exception e) { bad++; if (bad < 6) { System.out.println("GAME " + g + " players " + n + " scene " + scene + " " + tail); e.printStackTrace(System.out); } }
        }
        for (int i = 1; i < 17; i++) { stats.remove("size " + i + " lost fights%"); if (won[i][0] > 0) System.out.println("  players " + i + ": fights won " + won[i][1] + " " + won[i][0] + ", campaign lost by strength " + won[i][3] + "/" + won[i][2]); }
        System.out.println("games " + games + " broken " + bad + " avg minutes " + ticks / Math.max(1, games) / 1200 + "\nhints " + stats2 + "\nendings " + ends + "\n" + stats);
        Set<String> all = new TreeSet<>(); for (Map.Entry<String, JsonElement> e : Story.ROOT.getAsJsonObject("nodes").entrySet()) { JsonElement x = e.getValue().getAsJsonObject().get("fx"); if (x == null || !x.toString().contains("fight:")) all.add(e.getKey()); }
        Set<String> tree = new TreeSet<>(); for (JsonElement e : Story.list("tree")) { tree.add(Story.str(e.getAsJsonObject(), "id")); for (JsonElement q : e.getAsJsonObject().getAsJsonArray("sub")) tree.add(q.getAsJsonArray().get(0).getAsString()); } tree.removeAll(marks); System.out.println("never marked [" + String.join(", ", tree) + "]"); System.out.println("casts " + casts);
        all.removeAll(nodes); System.out.println("never seen nodes " + all);
        System.exit(bad > 0 ? 1 : 0);
    }

    static boolean ours(JsonObject st, String who) { if (st != null) for (JsonElement e : st.getAsJsonArray("heroes")) if (e.getAsJsonObject().get("name").getAsString().equals(who)) return true; return false; }
    static void explore(Session s, UUID u, Hero h, Random r, Set<String> done, int since, int style) {
        if (h.leaving) return;
        if (h.points > 0) { grow(s, u, h, r); return; }
        if (h.items.contains("ember") && r.nextInt(20) == 0) { s.act(u, o("a", "item", "item", "ember")); return; }
        if (r.nextInt(12) == 0) { s.act(u, o("a", "sneak")); return; }
        if (s.fight != null) { Actor near = null; for (Actor q : s.took()) if (q.side == 1 && (near == null || q.dist(h.actor) < near.dist(h.actor))) near = q; if (near != null && r.nextInt(6) > 0) { s.act(u, o("a", "move", "x", near.x, "z", near.z)); return; } } // nobody watches the others fight
        Actor head = null; for (Hero q : s.heroes.values()) if (q.actor != null && !q.actor.down) { head = q.actor; break; } // a party keeps together
        if (head != null && head != h.actor && head.dist(h.actor) > 9 && r.nextInt(5) > 0) { s.act(u, o("a", "move", "x", head.x, "z", head.z)); return; }
        if (r.nextInt(30) == 0) for (Gear g : new ArrayList<>(h.bag)) { if (g.slot == Gear.PART) { for (Gear w : h.bag) if (w.slot < 2 && Gear.suits(g.base, w.base) && w.part(g.mod()) == null) { s.act(u, o("a", "mod", "u", w.id, "part", g.id, "on", true)); stats2.merge("fixed " + g.base, 1, Integer::sum); break; } continue; } Gear w = h.worn[g.slot]; if (h.where(g) < 0 && w != null && g.rare > w.rare) { s.act(u, o("a", "equip", "u", g.id)); } else if (h.where(g) < 0) s.act(u, o("a", r.nextInt(3) == 0 && s.heroes.size() > 1 ? "give" : r.nextInt(6) == 0 ? "drop" : "inspect", "u", g.id, "item", "g" + g.id, "to", r.nextInt(8))); }
        if (r.nextInt(12) == 0) for (Gear g : new ArrayList<>(h.bag)) if (Gear.grip(g.base)) { boolean both = r.nextBoolean(); s.act(u, o("a", "grip", "u", g.id, "both", both)); Gear a = h.worn[0], b = h.worn[1]; if (a != null && b != null && (a.shown().endsWith(".2") || b.shown().endsWith(".2"))) throw new IllegalStateException("GAME both hands and one more " + a.base + " " + b.base); if (h.where(g) >= 0) stats2.merge("grip " + (g.both ? 2 : 1), 1, Integer::sum); break; }
        for (String q : h.items) if (r.nextInt(60) == 0 && Story.obj("hints", q) != null) { s.act(u, o("a", "inspect", "item", q)); stats2.merge("hint " + q, 1, Integer::sum); return; }
        if (r.nextInt(25) == 0) { Actor t = null; for (Actor a : s.actors) if (a != h.actor && !a.down && a.hero == null && (t == null || a.dist(h.actor) < t.dist(h.actor))) t = a; JsonObject q = r.nextInt(3) == 0 ? o("a", "surge") : r.nextBoolean() || h.moves().isEmpty() ? o("a", "skill", "i", r.nextInt(2)) : o("a", "cast", "id", h.moves().get(r.nextInt(h.moves().size()))); if (t != null && r.nextInt(3) > 0 && (style > 0 || t.side == 1)) q.addProperty("to", t.id); s.act(u, q); return; }
        if (r.nextInt(40) == 0 && h.items.contains("blood")) { s.act(u, o("a", "item", "item", "blood")); return; }
        for (Actor a : s.actors) if (a.hero != null && a.down && r.nextInt(4) == 0) { s.act(u, o("a", "do", "id", "#" + a.id, "act", "raise")); return; }
        if (h.hunger < 4 && h.actor.hp * 2 < h.actor.max && r.nextInt(20) == 0) { s.act(u, o("a", "mend")); return; }
        double[] aim = s.aim(); if (aim != null && r.nextInt(5) > 0) { Actor p = null; for (Actor a : s.actors) if (("prince".equals(a.key) || "baron".equals(a.key)) && a.side == 2) p = a; if (aim[2] == 1 && p != null) s.act(u, o("a", "do", "id", "#" + p.id, "act", "talk")); else s.act(u, o("a", "move", "x", aim[0] + r.nextInt(3) - 1, "z", aim[1] + r.nextInt(3) - 1)); for (Scene.Thing t : s.scene.things) if (t.kind.equals("door") && !s.isOpen(t.id) && h.actor.path.isEmpty() && h.actor.dist(t.x, t.z) < 9) { s.act(u, o("a", "do", "id", t.id, "act", r.nextBoolean() ? "break" : "open")); break; } return; }
        List<String[]> l = new ArrayList<>();
        for (Actor a : s.actors) { if (a.hero != null) continue; String i = "#" + a.id;
            if (a.down) { if (a.human && h.hunger > 2) l.add(new String[] { i, "feed" }); l.add(new String[] { i, "search" }); if (a.dist(h.actor) < 4) { s.act(u, o("a", "take", "n", "all")); } } else if (a.panic || "watch".equals(a.key) && a.side == 2 && !a.group.isEmpty() && r.nextInt(3) > 0) { l.clear(); l.add(new String[] { i, "talk" }); done.remove(i + "talk"); break; } else if (a.side == 1) { if (style > 0) l.add(new String[] { i, "attack" }); }
            else { l.add(new String[] { i, "talk" }); if (a.human && r.nextInt(h.hunger > 3 ? 2 : 6) == 0) l.add(new String[] { i, "feed" }); if (style == 1 && r.nextInt(12) == 0) l.add(new String[] { i, "attack" }); } }
        String exit = null;
        for (Scene.Thing t : s.scene.things) { if (t.kind.equals("npc") || !s.can(u, t.id)) continue;
            if (t.kind.equals("exit")) { exit = t.id; continue; }
            if (t.kind.equals("door")) { if (!s.isOpen(t.id)) { l.add(new String[] { t.id, r.nextBoolean() ? "pick" : "break" }); l.add(new String[] { t.id, "open" }); } }
            else l.add(new String[] { t.id, "use" }); }
        boolean key = s.flags.contains("key_" + s.scene.name) && since > 20 * 100 || since > 20 * 60 * 6;
        if (exit != null && key && r.nextInt(3) == 0) { s.act(u, o("a", "do", "id", exit, "act", "leave")); return; }
        if (r.nextInt(8) == 0) { s.act(u, o("a", "move", "x", r.nextInt(s.scene.w), "z", r.nextInt(s.scene.d))); return; }
        if (l.isEmpty()) return;
        List<String[]> tale = new ArrayList<>(); // whoever plays looks for the story first, not for passers-by and wardrobes
        for (String[] q : l) if (!done.contains(q[0] + q[1])) { Actor x = null; if (q[0].startsWith("#")) for (Actor a : s.actors) if (q[0].equals("#" + a.id)) x = a; if (x != null ? x.key != null && !x.key.startsWith("civ") && !x.key.equals("watch") && x.side != 1 && x.kind.isEmpty() : !q[0].startsWith("s_") && !q[0].startsWith("d_")) tale.add(q); }
        if (!tale.isEmpty() && r.nextInt(3) > 0) l = tale;
        String[] p = l.get(r.nextInt(l.size()));
        if (!done.add(p[0] + p[1]) && r.nextInt(4) > 0) return;
        s.act(u, o("a", "do", "id", p[0], "act", p[1]));
    }

    /** A dot or a gift of the blood, whatever he is old enough for; the way he fights first. */
    static void grow(Session s, UUID u, Hero h, Random r) {
        List<String> l = new ArrayList<>(Arrays.asList("str dex hp hp cha wit guns melee brawl stealth will rest".split(" "))); l.removeIf(k -> !k.equals("rest") && h.ask(k) > h.level); for (Map.Entry<String, JsonElement> e : Story.ROOT.getAsJsonObject("moves").entrySet()) if (h.ask(e.getKey()) <= h.level) l.add(e.getKey());
        String k = l.get(r.nextInt(l.size())); int was = h.points; s.act(u, o("a", "grow", "what", k)); if (h.points < was) stats2.merge("grown " + (h.dots(k) < 0 && !k.equals("rest") ? "art" : k), 1, Integer::sum);
    }

    static final Map<UUID, JsonObject> shops = new HashMap<>();
    /** Sells what he does not wear, buys blood, something that bursts and a better weapon. */
    static void market(Session s, UUID u, Hero h, Random r) {
        for (Gear g : new ArrayList<>(h.bag)) if (h.where(g) < 0 && r.nextInt(6) > 0) { s.act(u, o("a", "sell", "n", "g" + g.id)); stats2.merge("sold", 1, Integer::sum); }
        for (int k = 0; k < 4; k++) { JsonObject q = shops.get(u); if (!q.has("name")) return; JsonArray l = new JsonArray(); l.addAll(q.getAsJsonArray("items")); if (k > 1) for (JsonElement e : q.getAsJsonArray("gear")) if (e.getAsJsonObject().get("r").getAsInt() > 0) l.add(e);
            if (l.size() == 0) break; JsonObject e = l.get(r.nextInt(l.size())).getAsJsonObject(); if (e.get("ask").getAsInt() > h.cash) continue; s.act(u, o("a", "buy", "n", e.has("id") ? e.get("id").getAsString() : "g" + e.get("u").getAsInt())); stats2.merge(e.has("id") ? "bought " + e.get("id").getAsString() : "bought gear", 1, Integer::sum); }
        s.act(u, o("a", "shut")); shops.remove(u);
    }
    /** Something that bursts, or a chair when the arm is too short. */
    static boolean toss(Session s, UUID u, Hero h, Actor t, Random r) {
        Actor me = h.actor; double d = t.dist(me); if (d < 3.6 || d > 12 || s.scene.aim(me.x, me.z, t.x, t.z, Scene.tall(t.model), t.cover) > 2) return false;
        boolean own = false; for (Actor q : s.actors) own |= q.hero != null && !q.down && q.dist(t) < 3.5;
        if (!own) for (String q : new String[] { "frag", "molotov", "gas" }) if (h.items.contains(q)) { s.act(u, o("a", "toss", "what", q, "to", t.id)); stats2.merge("toss " + q, 1, Integer::sum); return true; }
        if (me.gun && !me.claws || d > 6) return false;
        JsonObject all = Story.ROOT.getAsJsonObject("toss").getAsJsonObject("props");
        for (int i = 0; i < s.scene.props.size(); i++) { JsonObject p = all.getAsJsonObject(s.scene.props.get(i).type); if (p != null && s.scene.reach(i, me.x, me.z) && h.stat(0) >= p.get("st").getAsInt()) { s.act(u, o("a", "toss", "what", "p" + i, "to", t.id)); stats2.merge("toss " + s.scene.props.get(i).type, 1, Integer::sum); return true; } }
        return false;
    }

    static final int[] frenzy = new int[3];
    static final Map<String, Integer> stats2 = new TreeMap<>();
    /** STRONG=1: heroes who do not die, to see every end of the story that a good table may reach. */
    static final boolean STRONG = System.getenv("STRONG") != null;
    /** FOCUS=1: only the hidden places and then the roof, to see every branch in them. */
    static final String FOCUS = System.getenv("FOCUS");
    static final String TRACE = System.getenv("TRACE");
    static int kind; static JsonObject cur; static final Map<String, Integer> casts = new TreeMap<>();
    static JsonArray arr(Random r) { JsonArray a = new JsonArray(); for (int i = 0; i < 3; i++) a.add(new JsonPrimitive(r.nextInt(3))); return a; }
    /** Every second campaign takes what was taken least so far. */
    static boolean curious, gentle, wise; static final Map<String, Integer> taken = new HashMap<>();
    /** Half of the parties go after the one they have heard of. */
    static int lair(JsonObject st, int n, Random r) { if (st != null && st.has("vote") && r.nextInt(3) > 0) { JsonArray l = st.getAsJsonObject("vote").getAsJsonArray("o"); for (int i = 0; i < l.size(); i++) if (l.get(i).toString().contains("Здесь охотится")) return i; } return n; }
    static int pick(String of, int n, Random r) { int b = r.nextInt(Math.max(1, n)); if (curious && r.nextInt(5) > 0) for (int i = 0; i < n; i++) if (taken.getOrDefault(of + i, 0) < taken.getOrDefault(of + b, 0)) b = i; taken.merge(of + b, 1, Integer::sum); return b; }
    static void fight(Session s, UUID u, Hero h, JsonObject f, Random r) {
        Actor me = h.actor, t = null;
        for (Actor a : s.actors) if (a.side == 1 && !a.down && (t == null || a.dist(me) < t.dist(me))) t = a;
        if (t == null) { s.act(u, o("a", "end")); return; }
        int act = f.get("act").getAsInt(), bonus = f.get("bonus").getAsInt(); double mv = f.get("move").getAsDouble();
        for (Actor a : s.actors) if (a.hero != null && a.down && a.dist(me) < 2 && act > 0) s.act(u, o("a", "raise", "to", a.id));
        if (wise && me.path.isEmpty()) { wise(s, u, h, f, r, act, bonus, mv); return; }
        if (act > 0 && t.hp * 2 <= t.max && r.nextInt(5) < 4 - kind * 2) { s.act(u, o("a", "mercy", "to", t.id)); return; }
        if (gentle && act > 0 && t.hp * 2 <= t.max && t.human) { if (t.dist(me) < 9) s.act(u, o("a", "mercy", "to", t.id)); else s.act(u, o("a", "move", "x", t.x, "z", t.z)); if (r.nextInt(6) == 0) s.act(u, o("a", "end")); return; }
        if (gentle && act > 0) { if (t.dist(me) < 1.9 || can(s, me, t)) s.act(u, o("a", "attack", "to", t.id)); else if (mv > 1 && me.path.isEmpty()) s.act(u, o("a", "move", "x", t.x, "z", t.z)); if (r.nextInt(6) == 0) s.act(u, o("a", "end")); return; }
        if (act > 0 && toss(s, u, h, t, r)) return;
        if (h.disc() && r.nextInt(3) == 0) { s.act(u, o("a", "skill", "i", 0, "to", t.id)); return; }
        if (r.nextInt(2) == 0) for (JsonElement q : cur.getAsJsonArray("moves")) if (q.getAsJsonObject().get("left").getAsInt() == 0 && r.nextInt(3) == 0) { String id = q.getAsJsonObject().get("id").getAsString(); casts.merge(id, 1, Integer::sum); s.act(u, o("a", "cast", "id", id, "to", t.id)); return; }
        if (bonus > 0 && me.hp * 3 < me.max && r.nextInt(3) == 0) { s.act(u, o("a", "mend")); }
        if (r.nextInt(12) == 0) { s.act(u, o("a", "bite", "to", t.id)); return; }
        if (act > 0 && r.nextInt(3) == 0) { s.act(u, o("a", "skill", "i", 1, "to", t.id)); }
        if (act > 0 && (t.dist(me) < 1.9 || can(s, me, t))) { s.act(u, o("a", "attack", "to", t.id)); if (r.nextInt(4) > 0) return; }
        if (act > 0 && mv > 1 && me.path.isEmpty()) { double l = Math.max(.1, me.dist(t)); s.act(u, o("a", "move", "x", t.x + (me.x - t.x) / l * 1.2, "z", t.z + (me.z - t.z) / l * 1.2)); if (r.nextInt(8) > 0) return; }
        if (bonus > 0) { s.act(u, o("a", r.nextBoolean() ? "dash" : "cover")); return; }
        s.act(u, o("a", "end"));
    }

    static boolean can(Session s, Actor me, Actor t) { return me.gun && t.dist(me) < 13 && s.scene.aim(me.x, me.z, t.x, t.z, Scene.tall(t.model), t.cover) < 3; }

    /** Somebody who reads what the powers do: heals in time, helps the others, breaks the weak ones first, spends everything every turn. */
    static void wise(Session s, UUID u, Hero h, JsonObject f, Random r, int act, int bonus, double mv) {
        Actor me = h.actor, t = null, weak = null, fallen = null; double best = 1e9;
        for (Actor a : s.actors) {
            if (a.hero != null && a.down && (fallen == null || a.dist(me) < fallen.dist(me))) fallen = a;
            if (a.hero != null && a != me && !a.down && a.hp * 2 < a.max && a.dist(me) < 3 && (weak == null || a.hp < weak.hp)) weak = a;
            if (a.side != 1 || a.down) continue;
            boolean at = a.dist(me) < 1.9 || can(s, me, a);
            double v = a.hp + (at ? 0 : 20 + a.dist(me) * 3) + (a.chief ? 6 : 0); if (v < best) { best = v; t = a; }
        }
        if (r.nextInt(25) == 0) { s.act(u, o("a", "end")); return; }
        if (me.hp * 5 < me.max * 2 && bonus > 0) for (String q : new String[] { "vitae", "blood" }) if (h.items.contains(q)) { s.act(u, o("a", "item", "item", q)); return; }
        if (me.hp * 5 < me.max * 2 && bonus > 0 && h.hunger < 4) { s.act(u, o("a", "mend")); return; }
        if (h.hunger >= 4 && bonus > 0 && h.items.contains("blood")) { s.act(u, o("a", "item", "item", "blood")); return; }
        if (fallen != null && act > 0 && fallen.dist(me) < 6 + mv) { if (fallen.dist(me) < 2.1) s.act(u, o("a", "raise", "to", fallen.id)); else if (mv > 1) s.act(u, o("a", "move", "x", fallen.x + 1, "z", fallen.z)); else s.act(u, o("a", "end")); return; }
        if (h.hunger < 4 && h.disc() && r.nextInt(4) > 0) { s.act(u, o("a", "skill", "i", 0, "to", t.id)); return; }
        if (act > 0 && (t.hp * 2 <= t.max) && t.human && t.dist(me) < 9 && r.nextInt(3) == 0) { s.act(u, o("a", "mercy", "to", t.id)); return; }
        for (JsonElement q : cur.getAsJsonArray("moves")) { String id = q.getAsJsonObject().get("id").getAsString(); JsonObject v = Story.obj("moves", id); int rr = v.get("r").getAsInt();
            if (q.getAsJsonObject().get("left").getAsInt() > 0 || r.nextInt(4) == 0 || v.has("art") && h.hunger >= 4) continue;
            boolean main = Story.str(v, "c").equals("a"); if (main ? act < 1 : bonus < 1) continue;
            Actor to = t; if (v.has("ally")) { if (weak == null) continue; to = weak; } else if (id.equals("calm") && h.hunger < 3 || id.equals("gift") && me.hp * 2 > me.max || id.equals("mesmer") && !t.human) continue;
            if (rr > 0 && (to.dist(me) > rr || !s.scene.sees(me.x, me.z, to.x, to.z))) continue;
            casts.merge(id, 1, Integer::sum); s.act(u, o("a", "cast", "id", id, "to", to.id)); return; }
        if (h.hunger < 3 && act > 0 && r.nextInt(3) == 0) { s.act(u, o("a", "surge")); }
        if (h.hunger < 4 && h.left(h.born(1)) == 0 && r.nextInt(4) > 0 && (h.clan == 2 ? bonus > 0 : act > 0 && t.dist(me) < (h.clan == 0 ? 2 : h.clan == 1 ? 9 : 6))) { s.act(u, o("a", "skill", "i", 1, "to", t.id)); return; }
        if (act > 0 && t.human && h.hunger >= 3 && t.dist(me) < 2) { s.act(u, o("a", "bite", "to", t.id)); return; }
        if (act > 0 && toss(s, u, h, t, r)) return;
        if (act > 0 && (t.dist(me) < 1.9 || !me.claws && can(s, me, t))) { s.act(u, o("a", "attack", "to", t.id)); return; }
        if (act > 0 && mv > 1) { double l = Math.max(.1, me.dist(t)); s.act(u, o("a", "move", "x", t.x + (me.x - t.x) / l * 1.2, "z", t.z + (me.z - t.z) / l * 1.2)); if (r.nextInt(8) > 0) return; }
        if (bonus > 0) { s.act(u, o("a", act > 0 ? "dash" : "cover")); if (act > 0) return; }
        s.act(u, o("a", "end"));
    }

    static JsonObject o(Object... kv) { JsonObject j = new JsonObject(); for (int i = 0; i < kv.length; i += 2) { Object v = kv[i + 1]; if (v instanceof Number) j.addProperty((String) kv[i], (Number) v); else if (v instanceof Boolean) j.addProperty((String) kv[i], (Boolean) v); else if (v instanceof JsonElement) j.add((String) kv[i], (JsonElement) v); else j.addProperty((String) kv[i], "" + v); } return j; }
}
