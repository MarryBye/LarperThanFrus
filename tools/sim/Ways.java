package com.larper.wod.game;

import java.util.*;

import com.google.gson.*;

/** Whether those who are sent for the marks of the Masquerade come, talk and strike, and whether two nights differ. */
public final class Ways {

    static final UUID ME = new UUID(5, 0);

    static Session game(int party, long seed, Map<String, Integer> saw) {
        Session s = new Session((to, kind, o) -> {
            if (to.equals(ME) && kind.equals("dlg") && o.has("t")) saw.merge("talk " + o.get("t")
                .getAsString(), 1, Integer::sum);
        }, seed);
        for (int i = 0; i < party; i++) {
            s.join(new UUID(5, i), "S" + i);
            s.act(new UUID(5, i), Session.o("a", "create", "name", "S" + i, "clan", i % 4, "ready", true));
        }
        for (int i = 0; i < 40; i++) s.tick();
        s.turn = 4;
        return s;
    }

    public static void main(String[] args) {
        boolean bad = false;
        int runs = Integer.getInteger("runs", 5);
        String[] id = { "", "mob", "arch", "inq", "tech" };
        int[] marks = { 0, 2, 6, 8, 10 };
        for (int l = 1; l < 5; l++) {
            int all = 0, came = 0, talked = 0, fought = 0, late = 0;
            Set<String> squads = new TreeSet<>(), words = new TreeSet<>();
            StringBuilder miss = new StringBuilder();
            for (String p : "club metro forest clinic morgue refuge flat station opera pavilion aurora crypt".split(" ")) for (int k = 0; k < runs; k++) for (int party : new int[] { 1, 3, 8 }) {
                Map<String, Integer> saw = new HashMap<>();
                Session s = game(party, k * 7919L + party * 31 + p.hashCode() + l, saw);
                s.jump(p);
                for (int i = 0; i < 60; i++) s.tick();
                s.jump("hunt:" + marks[l]);
                all++;
                boolean here = false, said = false, war = false;
                int at = 0;
                for (int i = 0; i < 20 * 150 && !war; i++) {
                    s.tick();
                    Actor lead = null;
                    StringBuilder q = new StringBuilder();
                    for (Actor a : s.actors) if ("posse".equals(a.key)) {
                        if (lead == null) lead = a;
                        q.append(a.kind.isEmpty() ? a.model : a.kind)
                            .append(' ');
                    }
                    if (lead == null) continue;
                    if (!here) squads.add(q.toString());
                    here = true;
                    for (Hero h : s.heroes.values()) if (h.node != null && h.node.startsWith("hunt_")) {
                        if (!said) at = i;
                        said = true;
                        words.add(h.node);
                        if (i > at + 20) s.act(h.id, Session.o("a", "choose", "n", k % 3));
                    }
                    war = s.fight != null && s.fight.has(lead);
                }
                came += here ? 1 : 0;
                talked += said ? 1 : 0;
                fought += war ? 1 : 0;
                late = Math.max(late, at / 20);
                if (!here || !said || !war) miss.append(' ')
                    .append(p)
                    .append('/')
                    .append(party)
                    .append(here ? said ? ":nofight" : war ? ":notalk" : ":lost" : ":nobody");
            }
            boolean ok = came == all && fought >= all * 0.97 && talked >= all * 0.95 && squads.size() > 2 && words.size() > 1;
            bad |= !ok;
            System.out.println((ok ? "" : "GAME ") + "level " + l + " " + id[l] + ": sent " + all + ", came " + came + ", talked " + talked + ", fought " + fought + ", the longest way " + late + "s, squads " + squads.size() + ", talks " + words.size() + miss);
        }
        Map<String, Set<String>> loot = new TreeMap<>(), folk = new TreeMap<>();
        for (int k = 0; k < 24; k++) for (String p : "club metro forest clinic morgue refuge flat station opera pavilion aurora crypt".split(" ")) {
            Session s = game(2, k * 104729L + 7, new HashMap<>());
            s.jump(p);
            for (int i = 0; i < 20; i++) s.tick();
            loot.computeIfAbsent(p, q -> new HashSet<>())
                .add(s.dealt());
            TreeSet<String> who = new TreeSet<>();
            for (Actor a : s.actors) if (a.hero == null) who.add(a.name + (int) a.x / 3 + ":" + (int) a.z / 3);
            folk.computeIfAbsent(p, q -> new HashSet<>())
                .add(who.toString());
        }
        StringBuilder t = new StringBuilder("24 nights, different layouts of things / of people:");
        for (String p : loot.keySet()) {
            boolean same = loot.get(p)
                .size() < 8 || folk.get(p)
                    .size() < 8;
            bad |= same;
            t.append(' ')
                .append(p)
                .append(' ')
                .append(loot.get(p)
                    .size())
                .append('/')
                .append(folk.get(p)
                    .size())
                .append(same ? " GAME" : "");
        }
        System.out.println(t);
        System.exit(bad ? 1 : 0);
    }
}
