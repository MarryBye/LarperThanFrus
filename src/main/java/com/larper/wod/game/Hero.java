package com.larper.wod.game;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/** Character sheet of one player. */
public final class Hero extends Sheet {

    public final UUID id;
    public final String user;
    public int index, hp, vote = -1;
    public String name = "";
    /** Eyes, their colour, hair, its colour, skin, a mark: a digit each, "-" as the clan has it. */
    String face = "";
    /** id of the secret goal, "" for most. */
    public String secret = "";
    /** Answers of the survey. */
    int[] answers = {};
    public boolean ready, auspex, leaving, secretDone, noticed;
    public final List<String> items = new ArrayList<>();
    public final Set<String> seen = new HashSet<>();
    /** Grown in fights: experience, gifts not chosen yet. */
    public int xp, points;
    public final List<Gear> bag = new ArrayList<>();
    /** The body he drinks from, and for how long. */
    Actor sip;
    int sipT;
    /** The body whose pockets are open. */
    Actor loot;
    /** The trader whose goods lie before him, and since when. */
    Actor shop;
    int shopAt;
    public int cash;
    /** Ticks without a check of the Hunger outside of a fight. */
    int crave;
    /** Innocents on the conscience: people feel it, one die less in a talk for each. */
    int stain;
    /** Slept through the last own turn in a fight: the next one is short, so that nobody waits long. */
    boolean away;
    /** Whose talk he listens to, what he would answer there, and the talk he has walked away from. */
    Hero host, deaf;
    int hint = -1;
    /** The page of his own talk that is open, and the words he can choose from. */
    com.google.gson.JsonObject page;
    /** The player is away from the table: the hero fights for himself and keeps to the others. */
    boolean auto;
    /** Got out of a fight: nobody sees him before this tick. */
    int slip;
    /** Thing used last, for the consequences that are about it. */
    String thing = "";
    /** Dialogue node the player is reading, or null. */
    String node;
    int[] options = {};
    Actor partner;
    /** What to do on arrival. */
    String pendingId, pendingAct;

    Hero(UUID id, String user, int index) {
        this.id = id;
        this.user = user;
        this.index = index;
        name = user;
    }

    public int where(Gear g) {
        for (int i = 0; i < worn.length; i++) if (worn[i] == g) return i;
        return -1;
    }

    Gear gear(int id) {
        for (Gear g : bag) if (g.id == id) return g;
        return null;
    }

    boolean wears(Gear g) {
        return where(g) >= 0;
    }

    /** Bases of the visible things, weapons first. */
    public String look() {
        StringBuilder b = new StringBuilder();
        for (Gear g : worn) if (g != null) b.append(b.length() > 0 ? "," : "")
            .append(g.shown());
        if (!face.isEmpty()) b.append(b.length() > 0 ? ",@" : "@")
            .append(face);
        return b.toString();
    }

    /** A fifth less than everybody else has of the same body. */
    static final double FLESH = Double.parseDouble(System.getProperty("wod.flesh", "0.8"));

    @Override
    double flesh() {
        return FLESH;
    }

    @Override
    boolean grows() {
        return true;
    }

    private static final int NEED = Integer.getInteger("wod.need", 6), MORE = Integer.getInteger("wod.step2", 5);

    public boolean auto() {
        return auto;
    }

    public int need() {
        return NEED + level * MORE;
    }
}
