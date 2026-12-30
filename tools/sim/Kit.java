package com.larper.wod.game;

import java.util.*;
import com.google.gson.*;

/** One set of rules for all: a new clan, faction and thing written as data only, the same powers and the same Hunger for a hero and for a foe. */
public final class Kit {
    static int bad;

    static void check(boolean ok, String t) {
        if (!ok) bad++;
        System.out.println((ok ? "" : "GAME KIT ") + t);
    }

    static JsonElement js(String s) {
        return new JsonParser().parse(s.replace('\'', '"'));
    }

    public static void main(String[] x) {
        // data of another campaign: nothing of it is named in the code
        JsonObject root = Story.ROOT;
        root.getAsJsonArray("clans").add(js("{'id':'moon','n':'Дети Луны','model':'thirsty','st':[2,3,3,4],'arts':['Стойкость','Стремительность','Луна'],'born':['resil','moonbeam'],'first':['reflex','reflex','flesh','reflex','flesh'],'hp':3}"));
        root.getAsJsonObject("moves").add("moonbeam", js("{'n':'Лунный луч','c':'a','r':8,'cd':2,'art':'Луна','lv':1,'d':'Свет режет.','fx':'beam cfe0ff'}"));
        root.getAsJsonObject("factions").add("circle", js("{'n':'Круг','race':'kindred','prof':[1,3,0,0,1],'kit':[[1,'moonbeam']],'vitae':1}"));
        root.getAsJsonObject("gear").add("moonknife", root.getAsJsonObject("gear").get("dagger"));
        root.getAsJsonObject("foes").add("moonchild", js("{'name':'Дитя Луны','model':'thirsty','f':'circle','c':'moon','lv':3,'st':[3,3,2,3],'body':8,'w':'moonknife'}"));
        check(Sheet.CLANS.length == 15 && Sheet.CLAN_NAMES[14].equals("Дети Луны"), "a clan from data alone: " + Sheet.CLAN_NAMES[14]);
        Session s = Ways.game(2, 5, new HashMap<>());
        s.jump("club");
        for (int i = 0; i < 30; i++) s.tick();
        s.actors.removeIf(a -> a.hero == null);
        Hero h = s.heroes.values().iterator().next();
        Actor f = s.foe("moonchild", "kit", h.actor.x + 2, h.actor.z, 0);
        check(f.sheet.moves().contains("moonbeam") && f.sheet.vitae() && f.sheet.level >= 3 && f.sheet.worn[0] != null && f.sheet.arts.size() >= 1, "his creature: step " + f.sheet.level + ", " + f.sheet.moves() + ", " + f.sheet.arts);
        // every kind of foe has something of its own to use, and nobody's powers are outside his clan or his own list
        StringBuilder t = new StringBuilder("powers of foes at 1, 6 and 11:");
        boolean ok = true;
        for (Map.Entry<String, JsonElement> e : root.getAsJsonObject("foes").entrySet()) {
            int[] n = new int[3];
            for (int k = 0; k < 3; k++) for (int r = 0; r < 20; r++) {
                s.turn = 1 + 5 * k;
                Actor a = s.foe(e.getKey(), "kit", 5, 5, 0);
                n[k] += a.sheet.moves().size();
                for (String m : a.sheet.arts) if (!Sheet.ours(a.sheet.clan, m)) { ok = false; t.append(" !").append(e.getKey()).append(":").append(m); }
                s.actors.remove(a);
            }
            t.append(" ").append(e.getKey()).append(" ").append(n[0] / 20).append("/").append(n[1] / 20).append("/").append(n[2] / 20);
            ok &= n[2] >= n[0] - 12;
        }
        check(ok, t.toString());
        // the same body by the same rules: a hero and a foe of one clan, one step and the same things
        Actor twin = s.foe("anarch", "kit", 6, 6, 0);
        Sheet a = twin.sheet, b = h;
        a.clan = b.clan; a.level = b.level; a.base = null; a.body = b.body; a.hide = a.hit = 0; a.swell = 1; a.vigor = b.vigor; a.arts.clear(); a.arts.addAll(b.arts); a.kit.clear(); a.own.clear(); a.buffs.clear();
        for (int i = 0; i < 4; i++) a.extra[i] = b.extra[i];
        for (int i = 0; i < 5; i++) a.prof[i] = b.prof[i];
        for (int i = 0; i < b.worn.length; i++) a.worn[i] = b.worn[i];
        check(Math.abs(a.max() - b.max() - (b.body + b.mark("hp") + b.stat(0) * 2) * (1 - b.flesh())) <= 1.6 && a.moves().equals(b.moves()) && a.armor() == b.armor() && a.stat(0) == b.stat(0) && a.blow(a.melee()) == b.blow(b.melee()), "twins: health " + a.max() + " " + b.max() + ", powers " + a.moves() + " " + b.moves());
        // Hunger: the Rouse check raises it for both alike, bagged blood lowers it, at five the Beast can come to a foe
        int[] up = new int[2];
        for (int i = 0; i < 4000; i++) for (int k = 0; k < 2; k++) { Sheet q = k == 0 ? a : b; q.hunger = 1; s.rouse(q); up[k] += q.hunger - 1; }
        check(Math.abs(up[0] - up[1]) < 200 && up[0] > 1700 && up[0] < 2300, "Rouse checks failed of 4000: a foe " + up[0] + ", a hero " + up[1]);
        a.hunger = b.hunger = 4;
        s.drink(a, false); s.drink(b, false);
        check(a.hunger == b.hunger && a.hunger < 4, "a pack of blood: " + a.hunger + " " + b.hunger);
        // a long fight without blood
        int beasts = 0, bites = 0, mends = 0, casts = 0;
        for (int g = 0; g < 24; g++) {
            int[] c = new int[4];
            Session q = new Session((to, k, o) -> { if (!to.equals(new UUID(5, 0))) return; String l = o.toString(); if (k.equals("fx") && l.contains("frenzy")) c[0]++; if (k.equals("log")) { if (l.contains("раны закрываются сами")) c[2]++; if (l.contains("пакет с кровью")) c[1]++; } if (k.equals("fx") && l.contains("\"disc\"")) c[3]++; }, g);
            q.join(new UUID(5, 0), "S0");
            q.act(new UUID(5, 0), Session.o("a", "create", "name", "S0", "clan", g % 4, "ready", true));
            for (int i = 0; i < 40; i++) q.tick();
            q.turn = 6;
            q.jump("club");
            for (int i = 0; i < 30; i++) q.tick();
            q.actors.removeIf(z -> z.hero == null);
            Hero me = q.heroes.values().iterator().next();
            me.body = 200; me.hunger = 0; me.actor.max = me.max(); me.actor.hp = me.hp = me.actor.max;
            Actor foe = q.foe("anarch", "kit", me.actor.x + 1.5, me.actor.z, 0);
            foe.sheet.body = 60; foe.max = foe.hp = foe.sheet.max(); foe.sheet.hunger = 4; foe.pocket.add("blood");
            q.startFight(foe, me.actor, "kit");
            for (int i = 0; i < 20 * 60 * 3 && q.fight != null; i++) { q.tick(); if (i % 30 == 0) q.act(new UUID(5, 0), Session.o("a", "end")); }
            beasts += c[0]; bites += c[1]; mends += c[2]; casts += c[3];
        }
        check(beasts > 0 && bites + mends > 0, "hungry foes in 24 long fights: the Beast " + beasts + ", packs of blood " + bites + ", wounds closed " + mends + ", Blood called " + casts);
        // a ghoul pays with flesh and has one power of his master
        Actor gh = s.foe("ratghoul", "kit", 7, 7, 0);
        int hp = gh.hp;
        s.rouse(gh.sheet);
        check(gh.hp == hp - 1 && gh.sheet.hunger == 0 && !gh.sheet.vitae(), "a ghoul pays with a wound: " + hp + " " + gh.hp + ", powers " + gh.sheet.moves());
        System.exit(bad > 0 ? 1 : 0);
    }
}
