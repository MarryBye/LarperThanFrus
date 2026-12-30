package com.larper.wod.client;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.concurrent.LinkedBlockingQueue;

import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.SourceDataLine;

import com.larper.wod.Wod;

/** Own sound: a small mixer, sounds computed at the first use, and the letters of those who speak. */
final class Audio {

    private static final int RATE = 22050;

    /** One line that is being said, letter by letter; start is negative until it begins. */
    static final class Speech {

        String who = "", text = "", model = "";
        /** weigh: words of the storyteller nobody may miss. */
        boolean gm, weigh;
        int actor = -1;
        volatile long start = -1;
        /** How long the letters take. */
        volatile float length;
        private float[] at;
        private int heard;

        void begin() {
            float t = 0;
            at = new float[text.length()];
            for (int i = 0; i < at.length; i++) {
                char c = text.charAt(i);
                at[i] = t;
                t += 0.027F;
                if (i + 1 == at.length || text.charAt(i + 1) != ' ') continue; // a breath only where a word ends
                if (".!?…".indexOf(c) >= 0) t += 0.2F;
                else if (",:;".indexOf(c) >= 0) t += 0.08F;
            }
            length = t;
            start = System.currentTimeMillis();
        }

        float age() {
            return start < 0 ? -1 : (System.currentTimeMillis() - start) / 1000F;
        }

        /** How many letters can be seen. */
        int shown() {
            if (start < 0) return 0;
            if (done()) return text.length();
            int n = 0;
            for (float t = age(); n < at.length && at[n] <= t;) n++;
            return n;
        }

        boolean done() {
            return start >= 0 && age() >= length;
        }

        /** All of it at once. */
        void finish() {
            if (start >= 0 && !done()) length = Math.max(0, age());
        }

        /** Read as well, and off the screen. */
        boolean over() {
            return start >= 0 && age() > length + 1.4F + text.length() * 0.02F;
        }
    }

    private static final class Voice {

        float[] data;
        double pos, rate = 1;
        float vol, pan, target;
        boolean loop;
        int group = EFFECTS;
        String name;
        Tape tape;
    }

    /** A short record: one channel, two samples in a byte. */
    static float[] unpack(byte[] d) {
        float[] o = new float[d.length * 2];
        for (int i = 0, at = 0, step = 0; i < o.length; i++) {
            int q = d[i >> 1] >> (i & 1) * 4 & 15, s = Tape.STEP[step], v = (s >> 3) + ((q & 4) != 0 ? s : 0) + ((q & 2) != 0 ? s >> 1 : 0) + ((q & 1) != 0 ? s >> 2 : 0);
            at = Math.max(-32768, Math.min(32767, at + ((q & 8) != 0 ? -v : v)));
            step = Math.max(0, Math.min(88, step + Tape.TURN[q & 7]));
            o[i] = at / 32768F;
        }
        return o;
    }

    /**
     * Recorded music, unpacked while it plays; see tools/tape.js. It goes on from where it was left. Every mood has three pieces: one is played LAPS times, then comes the next.
     * The digit in the name is the piece to begin with, "=" keeps to it.
     */
    private static final class Tape {

        private static final int[] STEP = new int[89], TURN = { -1, -1, -1, -1, 2, 4, 6, 8 };
        private static final int LAPS = 4, OUT = RATE * 2, IN = RATE / 2;
        volatile byte[] data;
        private volatile byte[] after;
        private final String mood;
        private final boolean one;
        private int piece, lap;
        private boolean asked;
        int pos;
        /** How loud it is at this moment: one piece goes out before the next one comes in. */
        float gain = 1;
        final int[] at = new int[2], step = new int[2];

        static {
            String s = "7 8 9 10 11 12 13 14 16 17 19 21 23 25 28 31 34 37 41 45 50 55 60 66 73 80 88 97 107 118 130 143 157 173 190 209 230 253 279 307 337 371 408 449 494 544 598 658 724 796 876 963 1060 1166 1282 1411 1552 1707 1878 2066 2272 2499 2749 3024 3327 3660 4026 4428 4871 5358 5894 6484 7132 7845 8630 9493 10442 11487 12635 13899 15289 16818 18500 20350 22385 24623 27086 29794 32767";
            String[] p = s.split(" ");
            for (int i = 0; i < 89; i++) STEP[i] = Integer.parseInt(p[i]);
        }

        Tape(String name) {
            one = name.endsWith("=");
            String n = one ? name.substring(0, name.length() - 1) : name;
            piece = n.charAt(n.length() - 1) - '0';
            mood = n.substring(0, n.length() - 1);
            read(true);
        }

        /** What is played now, for the test. */
        String now() {
            return mood + piece;
        }

        private void read(boolean first) {
            String name = mood + piece;
            Thread t = new Thread(() -> {
                try (java.io.InputStream in = Audio.class.getResourceAsStream("/assets/wodtabletop/music/" + name + ".tape")) {
                    java.io.ByteArrayOutputStream o = new java.io.ByteArrayOutputStream(1 << 22);
                    byte[] b = new byte[1 << 16];
                    for (int n; (n = in.read(b)) > 0;) o.write(b, 0, n);
                    if (first) data = o.toByteArray();
                    else after = o.toByteArray();
                } catch (Exception | LinkageError e) {
                    Wod.LOG.warn("No music " + name + ": " + e);
                }
            }, "WoD tape");
            t.setDaemon(true);
            t.start();
        }

        void next() {
            if (pos >= data.length) {
                pos = 0;
                lap++;
                if (after != null) {
                    data = after;
                    after = null;
                    asked = false;
                    lap = 0;
                }
                at[0] = at[1] = step[0] = step[1] = 0;
            }
            if (!one && lap >= LAPS - 1 && !asked && data.length - pos < RATE * 8) {
                asked = true;
                piece = piece % 3 + 1;
                read(false);
            }
            gain = after != null && data.length - pos < OUT ? (data.length - pos) / (float) OUT : lap == 0 && pos < IN ? pos / (float) IN : 1;
            int b = data[pos++];
            for (int c = 0; c < 2; c++) {
                int q = b >> c * 4 & 15, s = STEP[step[c]], v = (s >> 3) + ((q & 4) != 0 ? s : 0) + ((q & 2) != 0 ? s >> 1 : 0) + ((q & 1) != 0 ? s >> 2 : 0);
                at[c] = Math.max(-32768, Math.min(32767, at[c] + ((q & 8) != 0 ? -v : v)));
                step[c] = Math.max(0, Math.min(88, step[c] + TURN[q & 7]));
            }
        }
    }

    /** ambient chapel club combat dungeon escape forest plan tension, and a digit. */
    private static boolean taped(String name) {
        char c = name.charAt(name.length() - 1);
        return c == '=' || c >= '1' && c <= '3';
    }

    /** Places keep their music while a fight is on. */
    private static final Map<String, Tape> LEFT = new HashMap<>();

    /** For the tests: what can be heard. */
    static String heard() {
        StringBuilder b = new StringBuilder();
        synchronized (VOICES) {
            for (Voice v : VOICES) if (v.loop && v.target > 0) b.append(b.length() > 0 ? " " : "")
                .append(v.name)
                .append(v.tape == null ? "" : v.tape.data == null ? "(silent)" : "(" + v.tape.now() + " " + v.tape.pos / RATE + "s)");
        }
        return b.toString();
    }

    private static final List<Voice> VOICES = new ArrayList<>();
    private static final Map<String, float[]> SOUNDS = new HashMap<>();
    /** What the sliders of the menu are for. */
    static final int VOICE = 0, MUSIC = 1, WEATHER = 2, EFFECTS = 3, STEPS = 4;

    private static int group(String name) {
        return taped(name) || name.equals("dread") ? MUSIC : name.equals("rain") || name.equals("wind") || name.equals("city") ? WEATHER : EFFECTS;
    }

    private static float loud(int group) {
        float v = Wod.VOLUME[group] / 100F;
        return v * v;
    }

    /** The mixer and the voice work while this is the one they were started with: those of the last time can never go on beside the new ones. */
    private static volatile Object life;
    static volatile float master = 1;
    /** For the test: how many letters have sounded. */
    static volatile int spoken;
    private static final LinkedBlockingQueue<Speech> LINES = new LinkedBlockingQueue<>();
    static volatile Speech gm, npc;

    static synchronized void start() {
        if (life != null) return;
        Object me = life = new Object();
        LINES.clear();
        gm = npc = null;
        Thread m = new Thread(() -> mix(me), "WoD mixer");
        m.setDaemon(true);
        m.start();
        Thread v = new Thread(() -> speak(me), "WoD voice");
        v.setDaemon(true);
        v.start();
        Thread p = new Thread(() -> {
            sound("city");
            for (String n : Voices.NAMES) for (int i = 0; i < 8 && life == me; i++) sound("talk_" + n + "." + i / 2 + (i % 2 == 0 ? "" : "~"));
            for (String n : Sfx.ALL) for (int i = 0; i < Sfx.takes(n) && life == me; i++) sound(i == 0 ? n : n + "." + i);
        }, "WoD foley");
        p.setDaemon(true);
        p.setPriority(Thread.MIN_PRIORITY);
        p.start();
    }

    static synchronized void stop() {
        life = null;
        LINES.clear();
        gm = npc = null;
        synchronized (VOICES) {
            VOICES.clear();
            LEFT.clear();
        }
    }

    static void play(String name, float vol, float pan, float rate) {
        play(name, vol, pan, rate, EFFECTS);
    }

    static void play(String name, float vol, float pan, float rate, int group) {
        if (life == null) return;
        int takes = Sfx.takes(name), take = takes > 1 ? java.util.concurrent.ThreadLocalRandom.current()
            .nextInt(takes) : 0;
        if (take > 0) name += "." + take;
        Voice v = new Voice();
        v.name = name;
        v.data = sound(name);
        v.vol = v.target = vol;
        v.pan = Math.max(-0.8F, Math.min(0.8F, pan));
        v.rate = rate;
        v.group = group;
        synchronized (VOICES) {
            if (VOICES.size() < 40) VOICES.add(v);
        }
    }

    /** The beds of sound that have to be heard now, "name:volume"; the rest fades out. */
    static void beds(String... want) {
        synchronized (VOICES) {
            for (Voice v : VOICES) if (v.loop) v.target = 0;
            for (String s : want) {
                String[] p = s.split(":");
                Voice f = null;
                for (Voice v : VOICES) if (v.loop && v.name.equals(p[0])) f = v;
                if (f == null) {
                    if (Float.parseFloat(p[1]) <= 0) continue;
                    f = new Voice();
                    f.name = p[0];
                    f.group = group(p[0]);
                    if (!taped(p[0])) f.data = sound(p[0]);
                    else {
                        f.tape = LEFT.remove(p[0]);
                        if (f.tape == null) f.tape = new Tape(p[0]);
                    }
                    f.loop = true;
                    VOICES.add(f);
                }
                f.target = Float.parseFloat(p[1]);
            }
        }
    }

    private static void mix(Object me) {
        SourceDataLine line = null;
        try {
            AudioFormat f = new AudioFormat(RATE, 16, 2, true, false);
            line = AudioSystem.getSourceDataLine(f);
            line.open(f, RATE / 10 * 4);
            line.start();
        } catch (Exception | LinkageError e) {
            Wod.LOG.warn("No sound device, the campaign is silent: " + e);
        }
        int n = 512;
        float[] l = new float[n], r = new float[n], echo = new float[RATE / 3];
        int ep = 0;
        byte[] b = new byte[n * 4];
        while (life == me) {
            java.util.Arrays.fill(l, 0);
            java.util.Arrays.fill(r, 0);
            boolean talking = typing(gm) || typing(npc);
            synchronized (VOICES) {
                for (int k = 0; k < VOICES.size(); k++) {
                    Voice v = VOICES.get(k);
                    v.vol += (v.target - v.vol) * 0.03F;
                    float g = v.vol * loud(v.group) * (talking && v.group != VOICE ? 0.7F : 1);
                    boolean end = false;
                    if (v.tape != null) {
                        if (v.tape.data != null) for (int i = 0; i < n; i++) {
                            v.tape.next();
                            l[i] += v.tape.at[0] * g * v.tape.gain / 20000;
                            r[i] += v.tape.at[1] * g * v.tape.gain / 20000;
                        }
                    } else for (int i = 0; i < n; i++) {
                        int p = (int) v.pos;
                        if (p >= v.data.length - 1) {
                            if (!v.loop) {
                                end = true;
                                break;
                            }
                            v.pos -= v.data.length - 1;
                            p = (int) v.pos;
                        }
                        float q = (float) (v.pos - p), s = (v.data[p] * (1 - q) + v.data[p + 1] * q) * g;
                        l[i] += s * (1 - Math.max(0, v.pan));
                        r[i] += s * (1 + Math.min(0, v.pan));
                        v.pos += v.rate;
                    }
                    if (end || v.loop && v.target == 0 && v.vol < 0.002F) {
                        if (v.tape != null && !v.name.startsWith("combat") && !v.name.startsWith("escape")) LEFT.put(v.name, v.tape);
                        VOICES.remove(k--);
                    }
                }
            }
            for (int i = 0; i < n; i++) {
                float e = echo[(ep + i + 1) % echo.length];
                echo[(ep + i) % echo.length] *= 1;
                l[i] += e;
                r[i] += e * 0.8F;
                echo[(ep + i + 1) % echo.length] = e * 0.32F;
                for (int c = 0; c < 2; c++) {
                    float s = (float) Math.tanh((c == 0 ? l[i] : r[i]) * master);
                    int w = (int) (s * 30000);
                    b[i * 4 + c * 2] = (byte) w;
                    b[i * 4 + c * 2 + 1] = (byte) (w >> 8);
                }
            }
            ep = (ep + n) % echo.length;
            if (line != null) line.write(b, 0, b.length);
            else try {
                Thread.sleep(n * 1000L / RATE);
            } catch (InterruptedException e) {
                break;
            }
        }
        if (line != null) {
            line.flush();
            line.close();
        }
    }

    // ---------------------------------------------------------------- speech

    private static boolean typing(Speech s) {
        return s != null && !s.done();
    }

    /** The storyteller waits for the end of his own line, others begin at once. */
    static void say(Speech s) {
        if (s.gm) {
            if (life != null) LINES.add(s);
        }
        else {
            s.begin();
            npc = s;
        }
    }

    static boolean busy() {
        return !LINES.isEmpty() || gm != null && !gm.over();
    }

    /** The storyteller has not said everything yet. */
    static boolean telling() {
        return !LINES.isEmpty() || typing(gm);
    }

    /** The player reads faster: first the rest of this line, then away with it. */
    static void skip() {
        Speech s = gm;
        if (typing(s)) s.finish();
        else if (s != null) gm = null;
        if (typing(npc)) npc.finish();
    }

    /** For the test: silence. */
    static void hush() {
        LINES.clear();
        gm = npc = null;
    }

    /** People who talk among themselves: letters, how loud, from which side. */
    static void murmur(String who, String model, int letter, char c, float loud, float pan) {
        blip(who, Voices.of(false, who, model), letter, c, loud, pan, true);
    }

    private static void blip(String who, String voice, int i, char c, float loud, float pan, boolean far) {
        if (!Character.isLetterOrDigit(c) || i % 2 != 0 || loud < 0.01F || life == null) return;
        Voice v = new Voice();
        v.name = "talk";
        v.data = sound("talk_" + voice + "." + c % 4 + (far ? "~" : ""));
        v.vol = v.target = loud;
        v.pan = Math.max(-0.8F, Math.min(0.8F, pan));
        v.rate = Voices.rate(who, voice) * (0.95F + c % 7 * 0.017F);
        v.group = VOICE;
        synchronized (VOICES) {
            if (VOICES.size() < 40) VOICES.add(v);
        }
        spoken++;
    }

    /** Begins the lines of the storyteller one after another and gives every second letter its sound. */
    private static void speak(Object me) {
        while (life == me) {
            Speech g = gm;
            if (g == null || g.over() || g.done() && !LINES.isEmpty() && g.age() > g.length + 0.9F) {
                Speech s = LINES.poll();
                if (s != null) {
                    s.begin();
                    gm = s;
                    if (s.weigh) {
                        play("bond", 0.95F, 0, 0.72F);
                        play("murmur", 0.5F, 0, 0.8F);
                    }
                }
            }
            for (Speech s : new Speech[] { gm, npc }) if (s != null && s.start >= 0) {
                boolean cut = s.done();
                for (int n = s.shown(); s.heard < n; s.heard++) if (!cut || n - s.heard < 3) blip(s.who, Voices.of(s.gm, s.who, s.model), s.heard, s.text.charAt(s.heard), s.gm ? 0.5F : 0.55F, 0, false);
            }
            try {
                Thread.sleep(12);
            } catch (InterruptedException e) {
                break;
            }
        }
    }

    // ---------------------------------------------------------------- sounds

    private static float[] sound(String name) {
        synchronized (SOUNDS) {
            float[] s = SOUNDS.get(name);
            if (s != null) return s;
        }
        float[] s;
        if (name.startsWith("talk_")) s = Voices.make(name.substring(5));
        else s = Sfx.make(name); // not under the lock: the game must not wait for the one who prepares the rest
        if (s == null) s = synth(name);
        synchronized (SOUNDS) {
            SOUNDS.putIfAbsent(name, s);
            return SOUNDS.get(name);
        }
    }

    /** The town behind the houses: a far rumble, a car that goes by somewhere, very far a horn. Twenty-four seconds without a seam. */
    private static float[] city(Random r) {
        int n = 24 * RATE, f = RATE;
        float[] o = new float[n + f];
        double[][] cars = { { 4.5, 1.7, 0.8 }, { 11, 2.3, 0.55 }, { 18.2, 1.4, 1 } };
        double lo = 0, lo2 = 0, a = 0, b = 0;
        for (int i = 0; i < o.length; i++) {
            double t = i / (double) RATE, w = r.nextDouble() * 2 - 1, u = t % 24;
            lo += (w - lo) * 0.012;
            lo2 += (lo - lo2) * 0.05;
            double v = lo2 * (5 + 1.4 * Math.sin(t * Math.PI * 2 / 12)), go = 0;
            for (double[] c : cars) go += Math.exp(-Math.pow((u - c[0]) / c[1], 2)) * c[2];
            a += (w - a) * (0.05 + 0.07 * go);
            b += (a - b) * 0.5;
            v += (a - b) * go * 1.5 + b * go * 0.4;
            for (double q : new double[] { 7.6, 8.15 }) if (u > q && u < q + 0.38) v += Math.sin(Math.PI * (u - q) / 0.38) * (Math.sin(2 * Math.PI * 392 * t) + Math.sin(2 * Math.PI * 494 * t)) * 0.012;
            o[i] = (float) v;
        }
        for (int i = 0; i < f; i++) o[i] = o[i] * i / f + o[n + i] * (f - i) / f;
        o = java.util.Arrays.copyOf(o, n);
        float top = 1e-6F;
        for (float v : o) top = Math.max(top, Math.abs(v));
        for (int i = 0; i < n; i++) o[i] *= 0.75F / top;
        return o;
    }

    private static double saw(double p) {
        return 2 * (p - Math.floor(p + 0.5));
    }

    private static float[] synth(String name) {
        Random r = new Random(name.hashCode());
        if (name.equals("city")) return city(r);
        double len;
        switch (name) {
            case "rain":
            case "wind":
            case "hum":
            case "heart":
                len = 6;
                break;
            case "dread":
                len = 24;
                break;
            case "heli":
                len = 1;
                break;
            default:
                len = 0.4;
        }
        int n = (int) (len * RATE);
        float[] o = new float[n];
        double lp = 0, lp2 = 0;
        double[][] chords = new double[][] { { 55, 58.3, 82.4, 27.5 }, { 51.9, 55, 77.8, 26 }, { 55, 65.4, 82.4, 27.5 }, { 49, 58.3, 73.4, 24.5 } };
        for (int i = 0; i < n; i++) {
            double t = i / (double) RATE, w = r.nextDouble() * 2 - 1, e, v = 0;
            switch (name) {
                case "rain":
                    lp += (w - lp) * 0.35;
                    v = (w - lp) * 0.22 + (r.nextInt(900) == 0 ? w * 0.6 : 0);
                    break;
                case "wind":
                    e = 0.03 + 0.02 * Math.sin(t * Math.PI * 2 / 6) + 0.012 * Math.sin(t * Math.PI * 2 / 3);
                    lp += (w - lp) * e;
                    lp2 += (lp - lp2) * 0.1;
                    v = lp2 * 5;
                    break;
                case "hum":
                    v = Math.sin(t * 2 * Math.PI * 50) * 0.16 + Math.sin(t * 2 * Math.PI * 100) * 0.09 + saw(t * 100) * 0.03;
                    break;
                case "heart": { // slow beat of something huge, and breath
                    double q = t % 1.5, a = q < 0.32 ? q : q - 0.32;
                    v = Math.sin(2 * Math.PI * (38 * a + 4 * (1 - Math.exp(-a * 30)))) * Math.exp(-a * 11) * (q < 0.32 ? 0.9 : 0.6);
                    lp += (w - lp) * 0.03;
                    v += lp * (0.5 + 0.5 * Math.sin(t * Math.PI * 2 / 6)) * 1.1;
                    break;
                }
                case "dread": {
                    int c = (int) (t / 6) % 4;
                    double q = t % 6, a = Math.min(1, q / 1.2) * Math.min(1, (6 - q) / 1.2);
                    for (double f : chords[c]) v += (Math.sin(2 * Math.PI * f * t) + 0.45 * Math.sin(4 * Math.PI * f * t + Math.sin(t * 5) * 0.4) + 0.2 * Math.sin(8 * Math.PI * f * t)) * a * 0.09;
                    lp += (w - lp) * 0.02;
                    v = v * 1.2 + lp * 0.7;
                    break;
                }
                case "heli":
                    e = t * 11 % 1;
                    lp += (w - lp) * 0.09;
                    v = lp * 2.4 * Math.exp(-e * 4);
                    break;
                default: // silence is better than a beep
            }
            o[i] = (float) v;
        }
        // the ends of the beds are blended so that they loop without a click
        if (name.equals("rain") || name.equals("wind") || name.equals("dread")) {
            int f = RATE / 4;
            for (int i = 0; i < f; i++) o[i] = o[i] * i / f + o[n - f + i] * (f - i) / f;
            o = java.util.Arrays.copyOf(o, n - f);
        }
        return o;
    }
}
