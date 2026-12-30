package com.larper.wod.client;

import java.util.Arrays;
import java.util.Random;

/**
 * Sounds of blows, shots, magic and throats, built of layers as a foley artist would: air, the thing that strikes, what it strikes and the room.
 * Everything goes through the four-bit samples and the short echo of the old console at the end.
 */
final class Sfx {

    private static final int RATE = 22050;

    /** How many different takes there are, so that the same blow does not sound twice. */
    static int takes(String n) {
        if (TAPED.contains(n)) return " murmur breach rift bond ".contains(" " + n + " ") ? 3 : 4;
        if (n.startsWith("step_")) return 4;
        return "swing_blade swing_heavy swing_fist swing_claw hit_blade hit_blunt hit_fist hit_claw hit_gun clang hurt_m hurt_f hurt_b die_m die_f die_b bite gore smg pistol dice whisper".contains(n) ? 3 : 1;
    }

    /** What a learned move or a rite of a chief sounds like. */
    static String magic(String id, String shape) {
        switch (id) {
            case "gas":
                return "m_gas";
            case "quake":
            case "stone":
                return "m_stone";
            case "storm":
                return "m_storm";
            case "faith":
            case "anoint":
            case "mass":
                return "m_faith";
            case "phosphor":
            case "flame":
            case "nova":
                return "m_fire";
            case "stasis":
            case "primium":
                return "m_ice";
            case "cauldron":
                return "m_rite";
            case "drain":
            case "feast":
            case "gift":
                return "m_blood";
            case "birth":
            case "carve":
                return "m_flesh";
            case "oil":
            case "mire":
            case "seat":
                return "m_oil";
            case "lullaby":
            case "dead":
            case "rapture":
            case "second":
            case "hex":
            case "omen":
            case "mesmer":
            case "fright":
                return "m_mind";
            case "rats":
            case "swarm":
                return "m_swarm";
            case "howl":
            case "wolf":
                return "m_howl";
            case "edict":
            case "majesty":
            case "entrance":
            case "quell":
            case "defy":
                return "m_word";
            case "rush":
            case "swap":
            case "blink":
            case "quicken":
            case "prowess":
            case "soar":
                return "m_haste";
            case "unseen":
            case "cloak":
            case "mist":
            case "vanish":
                return "m_veil";
            case "flesh":
            case "endure":
                return "m_bone";
            case "unmake":
            case "withering":
                return "m_rot";
            default:
        }
        switch (shape) {
            case "quake":
                return "m_stone";
            case "flash":
                return "m_fire";
            case "chains":
                return "m_ice";
            case "drops":
                return "m_blood";
            case "ring":
                return "m_haste";
            case "cloud":
                return "m_veil";
            case "swarm":
                return "m_swarm";
            case "beam":
                return "m_storm";
            default:
                return "m_word";
        }
    }

    private float[] o;
    private final Random r;
    /** Of this take: a little higher or lower, a little longer or shorter. */
    private final double tone, pace;

    private Sfx(String name, int take) {
        r = new Random(name.hashCode() * 31L + take);
        tone = take == 0 ? 1 : 0.9 + r.nextDouble() * 0.22;
        pace = take == 0 ? 1 : 0.9 + r.nextDouble() * 0.22;
    }

    /** Recorded sounds, see tools/foley.js; everything else is computed. */
    private static final java.util.Set<String> TAPED = new java.util.HashSet<>(Arrays.asList(("hit_blade hit_knife hit_slash hit_axe hit_blunt hit_fist hit_knuckles hit_claw hit_stake bite drink bag pistol revolver smg auto shotgun drone fire hurt_m die_m scream panic beast murmur disc0 disc1 disc2 disc3 m_word m_haste m_veil m_blood m_rite m_rot m_oil m_faith m_fire m_ice m_storm m_gas "
        + "leap auspex breach rift bond radio servo scan").split(" ")));

    /** What a record lacks is laid under it from the computed sounds: the crack of a dull blow, the tail of a dry shot. Name of the other sound and how much of it. */
    private static String under(String n) {
        switch (n) {
            case "hit_blunt":
                return "hit_blunt 0.55";
            case "hit_fist":
            case "hit_knuckles":
                return "hit_fist 0.8";
            case "hit_blade":
            case "hit_slash":
            case "hit_knife":
            case "hit_axe":
            case "hit_stake":
                return "hit_blade 0.6";
            case "hit_claw":
                return "hit_claw 0.7";
            case "bite":
                return "bite 0.5";
            case "pistol":
            case "revolver":
            case "shotgun":
            case "smg":
                return n + " 0.5";
            case "auto":
                return "smg 0.5";
            case "m_ice":
                return "m_ice 0.8";
            case "m_word":
                return "m_word 0.5";
            default:
                return "";
        }
    }

    private static float[] taped(String n, int take) {
        try (java.io.InputStream in = Sfx.class.getResourceAsStream("/assets/wodtabletop/sounds/" + n + "." + take + ".tape")) {
            java.io.ByteArrayOutputStream b = new java.io.ByteArrayOutputStream(1 << 15);
            byte[] q = new byte[1 << 13];
            for (int k; (k = in.read(q)) > 0;) b.write(q, 0, k);
            float[] a = Audio.unpack(b.toByteArray());
            String[] u = under(n).split(" ");
            if (u.length < 2) return a;
            float k = Float.parseFloat(u[1]), top = 0.9F;
            Sfx s = new Sfx(u[0], take % 3);
            if (!s.build(u[0])) return a;
            float[] o = Arrays.copyOf(a, Math.max(a.length, s.o.length));
            for (int i = 0; i < s.o.length; i++) o[i] += s.o[i] * k;
            for (float v : o) top = Math.max(top, Math.abs(v));
            for (int i = 0; i < o.length; i++) o[i] *= 0.9F / top;
            return o;
        } catch (Exception | LinkageError e) {
            com.larper.wod.Wod.LOG.warn("No record of " + n + ": " + e);
            return null;
        }
    }

    /** null when there is no such sound here. */
    static float[] make(String full) {
        int dot = full.indexOf('.');
        String n = dot < 0 ? full : full.substring(0, dot);
        float[] a = TAPED.contains(n) ? taped(n, dot < 0 ? 0 : full.charAt(dot + 1) - '0') : null;
        if (a != null) return a;
        Sfx s = new Sfx(n, dot < 0 ? 0 : full.charAt(dot + 1) - '0');
        return s.build(n) ? s.o : null;
    }

    // ---------------------------------------------------------------- layers

    private void open(double sec) {
        o = new float[(int) (sec * RATE)];
    }

    /** Puts a layer in, its loudest point at vol. */
    private void lay(float[] l, double at, double vol) {
        float top = 1e-6F;
        for (float v : l) top = Math.max(top, Math.abs(v));
        int a = (int) (at * RATE);
        for (int i = 0; i < l.length && a + i < o.length; i++) if (a + i >= 0) o[a + i] += l[i] / top * vol;
    }

    /** Band of noise from f0 to f1: quick to come in "up" seconds, then it falls; fall 0 is an even swell and ebb. */
    private void air(double at, double len, double f0, double f1, double q, double up, double fall, double vol) {
        len *= pace;
        float[] l = new float[(int) (len * RATE)];
        double lo = 0, bp = 0;
        for (int i = 0; i < l.length; i++) {
            double t = i / (double) RATE, u = t / len, f = Math.min(5600, f0 * Math.pow(f1 / f0, u) * tone), g = Math.sin(Math.PI * f / RATE / 2) * 2, w = r.nextDouble() * 2 - 1;
            for (int k = 0; k < 2; k++) {
                lo += g * bp;
                bp += g * (w - lo - bp / q);
            }
            double e = fall == 0 ? Math.sin(Math.PI * u) : Math.min(1, t / Math.max(1e-4, up)) * Math.exp(-Math.max(0, t - up) * fall);
            l[i] = (float) (bp * e * Math.min(1, (len - t) * 60));
        }
        lay(l, at, vol);
    }

    /** A dull body: a drop in pitch that dies away. */
    private void thump(double at, double f0, double f1, double fall, double vol) {
        float[] l = new float[(int) (Math.min(3, 5 / fall) * RATE)];
        double p = 0;
        for (int i = 0; i < l.length; i++) {
            double t = i / (double) RATE;
            p += (f1 + (f0 - f1) * Math.exp(-t * 28)) * tone / RATE;
            l[i] = (float) (Math.tanh(Math.sin(p * 2 * Math.PI) * 1.8) * Math.exp(-t * fall) * Math.min(1, t * 900));
        }
        lay(l, at, vol);
    }

    /** Something hard that rings after a blow: its own frequencies, the high ones die first. */
    private void ring(double at, double fall, double vol, double... f) {
        float[] l = new float[(int) (Math.min(3, 5.5 / fall) * RATE)];
        for (int k = 0; k < f.length; k++) {
            double w = f[k] * tone * (1 + (r.nextDouble() - 0.5) * 0.015), d = fall * (1 + k * 0.45), a = 1 / (1 + k * 0.35), ph = r.nextDouble() * 6;
            if (w < RATE * 0.46) for (int i = 0; i < l.length; i++) {
                double t = i / (double) RATE;
                l[i] += (float) (Math.sin(t * w * 2 * Math.PI + ph) * Math.exp(-t * d) * a);
            }
        }
        for (int i = 0; i < 60 && i < l.length; i++) l[i] *= i / 60F;
        lay(l, at, vol);
    }

    /** Small separate cracks: splinters, bones, coals, drops. */
    private void grains(double at, double len, int n, double lo, double hi, double fall, double vol) {
        float[] l = new float[(int) ((len + 0.06) * RATE)];
        for (int k = 0; k < n; k++) {
            double u = Math.pow(r.nextDouble(), 1.5), f = lo * Math.pow(hi / lo, r.nextDouble()) * tone, a = (0.3 + r.nextDouble() * 0.7) * (1 - u * 0.6);
            int s = (int) (u * len * RATE);
            for (int i = 0; s + i < l.length && i < 0.05 * RATE; i++) {
                double t = i / (double) RATE;
                l[s + i] += (float) ((Math.sin(t * f * 2 * Math.PI) * 0.7 + (r.nextDouble() - 0.5) * 0.9) * Math.exp(-t * fall) * a);
            }
        }
        lay(l, at, vol);
    }

    /** Bubbles in something thick: each one rises in pitch as it bursts. */
    private void bubbles(double at, double len, int n, double lo, double hi, double vol) {
        float[] l = new float[(int) ((len + 0.12) * RATE)];
        for (int k = 0; k < n; k++) {
            double f = lo * Math.pow(hi / lo, r.nextDouble()) * tone, d = 0.03 + r.nextDouble() * 0.08, a = 0.3 + r.nextDouble() * 0.7, p = 0;
            int s = (int) (r.nextDouble() * len * RATE);
            for (int i = 0; s + i < l.length && i < d * RATE; i++) {
                double u = i / (d * RATE);
                p += f * (1 + u * u * 1.3) / RATE;
                l[s + i] += (float) (Math.sin(p * 2 * Math.PI) * Math.sin(u * Math.PI) * a);
            }
        }
        lay(l, at, vol);
    }

    private static final double[][] MOUTH = { { 730, 1090, 2440 }, { 570, 840, 2410 }, { 300, 870, 2240 }, { 530, 1840, 2480 }, { 270, 2290, 3010 }, { 640, 1190, 2390 } };
    private static final int A = 0, O = 1, U = 2, E = 3, I = 4, UH = 5;

    /** A throat: buzz of the cords and breath through a mouth that goes from one vowel to another. size: 1 a man, 1.17 a woman, .7 something huge. */
    private void throat(double at, double len, double f0, double f1, int from, int to, double size, double rough, double breath, double up, double fall, double vol) {
        len *= pace;
        float[] l = new float[(int) (len * RATE)];
        double[] lo = new double[3], bp = new double[3];
        double p = 0, shake = 0, sub = 1;
        for (int i = 0; i < l.length; i++) {
            double t = i / (double) RATE, u = t / len;
            shake += (r.nextDouble() * 2 - 1 - shake) * 0.02;
            p += f0 * Math.pow(f1 / f0, u) * tone * (1 + shake * (0.35 + rough * 2.2)) / RATE;
            if (p >= 1) {
                p -= 1;
                sub = 1 - rough * r.nextDouble() * 0.9;
            }
            double open = p < 0.6 ? Math.sin(p / 0.6 * Math.PI) : 0, x = (open * open * (p < 0.42 ? 1 : 0.35) - 0.22) * sub + (r.nextDouble() * 2 - 1) * (breath * (0.4 + open) + rough * 0.18), v = 0;
            for (int k = 0; k < 3; k++) {
                double f = (MOUTH[from][k] * (1 - u) + MOUTH[to][k] * u) * size, g = Math.sin(Math.PI * Math.min(5400, f) / RATE / 2) * 2;
                for (int j = 0; j < 2; j++) {
                    lo[k] += g * bp[k];
                    bp[k] += g * (x - lo[k] - bp[k] / (5 + k * 2));
                }
                v += bp[k] * (k == 0 ? 1 : k == 1 ? 0.7 : 0.4);
            }
            l[i] = (float) (Math.tanh(v * (1 + rough * 3)) * Math.min(1, t / up) * Math.exp(-Math.max(0, t - up) * fall) * Math.min(1, (len - t) * 25));
        }
        lay(l, at, vol);
    }

    /** Words without words: breath cut into syllables. */
    private void whisper(double at, double len, double size, double vol) {
        float[] l = new float[(int) (len * RATE)];
        double[] lo = new double[3], bp = new double[3];
        double end = 0, start = 0, loud = 0, hiss = 0;
        int m = 0;
        for (int i = 0; i < l.length; i++) {
            double t = i / (double) RATE;
            if (t >= end) {
                start = t;
                end = t + 0.07 + r.nextDouble() * 0.13;
                loud = r.nextInt(5) == 0 ? 0 : 0.5 + r.nextDouble() * 0.5;
                m = r.nextInt(6);
                hiss = r.nextInt(3) == 0 ? 1 : 0;
            }
            double w = r.nextDouble() * 2 - 1, v = 0;
            for (int k = 0; k < 3; k++) {
                double f = hiss > 0 ? 3600 + k * 700 : MOUTH[m][k] * size, g = Math.sin(Math.PI * Math.min(5400, f) / RATE / 2) * 2;
                for (int j = 0; j < 2; j++) {
                    lo[k] += g * bp[k];
                    bp[k] += g * (w - lo[k] - bp[k] / 6);
                }
                v += bp[k];
            }
            l[i] = (float) (v * loud * Math.sin(Math.PI * (t - start) / (end - start)) * Math.sin(Math.PI * t / len));
        }
        lay(l, at, vol);
    }

    /** Many voices on one chord, far away. */
    private void choir(double at, double len, int mouth, double vol, double... f) {
        float[] l = new float[(int) (len * RATE)];
        for (double q : f) for (int k = 0; k < 3; k++) {
            double w = q * (1 + (k - 1) * 0.006), ph = r.nextDouble(), v = 4 + r.nextDouble() * 2;
            for (int h = 1; h < 26 && w * h < 5000; h++) {
                double a = 0;
                for (int j = 0; j < 3; j++) a += Math.exp(-Math.pow((w * h - MOUTH[mouth][j]) / (110 + j * 60), 2)) / (1 + j);
                if (a > 0.01) for (int i = 0; i < l.length; i++) {
                    double t = i / (double) RATE;
                    l[i] += (float) (Math.sin(2 * Math.PI * h * (w * t + ph + 0.0025 * w / v * Math.sin(v * t * 6.28) / 6.28)) * a);
                }
            }
        }
        for (int i = 0; i < l.length; i++) l[i] *= Math.pow(Math.sin(Math.PI * Math.pow(i / (double) l.length, 0.6)), 1.2);
        lay(l, at, vol);
    }

    /** The room it all happens in. */
    private void room(double size, double keep, double wet) {
        hall(o, size, keep, wet);
    }

    static float[] hall(float[] o, double size, double keep, double wet) {
        int[] d = { (int) (0.0297 * size * RATE), (int) (0.0371 * size * RATE), (int) (0.0411 * size * RATE), (int) (0.0437 * size * RATE) };
        float[] sum = new float[o.length];
        for (int k = 0; k < 4; k++) {
            float[] b = new float[d[k]];
            float damp = 0;
            for (int i = 0, p = 0; i < o.length; i++, p = (p + 1) % b.length) {
                float v = b[p];
                damp += (v - damp) * 0.42F;
                b[p] = o[i] + damp * (float) keep;
                sum[i] += v * 0.3F;
            }
        }
        for (int n : new int[] { 113, 37 }) {
            float[] b = new float[n];
            for (int i = 0, p = 0; i < sum.length; i++, p = (p + 1) % n) {
                float v = b[p], x = sum[i] + v * 0.6F;
                b[p] = x;
                sum[i] = v - x * 0.6F;
            }
        }
        for (int i = 0; i < o.length; i++) o[i] += sum[i] * (float) wet;
        return o;
    }

    private void drive(double k) {
        for (int i = 0; i < o.length; i++) o[i] = (float) Math.tanh(o[i] * k);
    }

    /** Backwards, for what is drawn in instead of let out. */
    private void turn() {
        for (int i = 0, j = o.length - 1; i < j; i++, j--) {
            float v = o[i];
            o[i] = o[j];
            o[j] = v;
        }
    }

    /** Four bits a sample in blocks of twenty-eight, as the sound chip of the console kept them. */
    static void console(float[] o, float top) {
        float max = 1e-6F, was = 0;
        for (float v : o) max = Math.max(max, Math.abs(v));
        for (int i = 0; i < o.length; i++) o[i] *= top / max;
        for (int b = 0; b < o.length; b += 28) {
            int e = Math.min(o.length, b + 28);
            float wide = 1e-4F, p = was;
            for (int i = b; i < e; i++) {
                wide = Math.max(wide, Math.abs(o[i] - p * 0.9375F));
                p = o[i];
            }
            float step = (float) Math.pow(2, Math.ceil(Math.log(wide / 7) / Math.log(2)));
            for (int i = b; i < e; i++) {
                float base = was * 0.9375F;
                was = base + Math.max(-8, Math.min(7, Math.round((o[i] - base) / step))) * step;
                o[i] = was;
            }
        }
        for (int i = 0, n = Math.min(400, o.length); i < n; i++) o[o.length - 1 - i] *= i / (float) n;
    }

    // ---------------------------------------------------------------- the sounds

    private void wet(double at, double vol) { // flesh that opens
        air(at, 0.2, 900, 260, 1.6, 0.004, 22, vol);
        bubbles(at + 0.01, 0.16, 16, 240, 900, vol * 0.7);
        grains(at, 0.12, 14, 500, 2400, 160, vol * 0.45);
    }

    private void bones(double at, double vol) {
        grains(at, 0.09, 9, 700, 2600, 190, vol);
        air(at, 0.05, 2600, 1200, 1.2, 0.001, 70, vol * 0.7);
    }

    private void gun(double body, double crack, double tail, double fall) {
        air(0, 0.05, 5200, 2600, 0.6, 0.0004, 90, crack);
        air(0, 0.5, 1900, 280, 0.7, 0.001, fall, 1);
        thump(0, 210 * body, 48 * body, 15, 1);
        air(0.02, tail, 700, 160, 0.7, 0.01, 4.5, 0.4);
        drive(2.3);
    }

    /** The heel and the toe: two dull bursts, the second one softer. */
    private void sole(double f0, double f1, double q, double gap, double toe) {
        air(0, 0.07, f0, f1, q, 0.003, 60, 1);
        air(gap * pace, 0.07, f0 * 0.8, f1, q, 0.008, 55, toe);
    }

    /** Without the coarse samples of the console: at each step their hiss would be heard. */
    private boolean soft(double top) {
        float max = 1e-6F, a = 0;
        for (int i = 0; i < o.length; i++) {
            a += (o[i] - a) * 0.55F;
            o[i] = a;
            max = Math.max(max, Math.abs(a));
        }
        int n = o.length, tail = n / 4;
        for (int i = 0; i < n; i++) o[i] *= top / max * Math.min(1, i / 40F) * Math.min(1, (n - 1 - i) / (float) tail);
        return true;
    }

    private boolean build(String n) {
        double top = 0.85;
        switch (n) {
            // ---- soles: a heel, then the toe a moment later; nothing in them rings or drips
            case "step_stone":
                open(0.2);
                sole(520, 210, 0.75, 0.05, 0.5);
                thump(0, 96, 60, 60, 0.35);
                return soft(0.55);
            case "step_asphalt":
                open(0.2);
                sole(430, 180, 0.7, 0.055, 0.7);
                air(0.03, 0.08, 1500, 900, 0.7, 0.02, 40, 0.16);
                thump(0, 90, 56, 62, 0.3);
                return soft(0.5);
            case "step_tile":
                open(0.24);
                sole(900, 420, 1, 0.045, 0.6);
                thump(0, 150, 90, 80, 0.35);
                hall(o, 0.5, 0.45, 0.16);
                return soft(0.5);
            case "step_wood":
                open(0.26);
                thump(0, 150, 98, 34, 0.8);
                thump(0.06, 122, 90, 42, 0.4);
                sole(420, 200, 0.8, 0.06, 0.4);
                return soft(0.6);
            case "step_carpet":
                open(0.2);
                sole(260, 120, 0.6, 0.06, 0.8);
                return soft(0.36);
            case "step_grass":
                open(0.3);
                air(0, 0.17, 1500, 2300, 0.6, 0.05, 18, 0.7);
                air(0.07, 0.17, 2300, 1300, 0.6, 0.04, 20, 0.5);
                sole(210, 110, 0.7, 0.07, 0.4);
                return soft(0.42);
            case "step_dirt":
                open(0.24);
                sole(300, 130, 0.7, 0.06, 0.8);
                air(0.01, 0.12, 900, 500, 0.6, 0.02, 30, 0.3);
                return soft(0.45);
            case "step_gravel":
                open(0.3);
                for (int k = 0; k < 9; k++) air(r.nextDouble() * 0.13, 0.03, 1300 + r.nextInt(900), 900, 0.8, 0.002, 130, 0.35 + r.nextDouble() * 0.4);
                sole(280, 130, 0.7, 0.07, 0.5);
                return soft(0.46);
            case "step_metal":
                open(0.34);
                sole(480, 220, 0.9, 0.05, 0.5);
                thump(0, 190, 128, 30, 0.6);
                ring(0, 24, 0.16, 311, 497, 742);
                return soft(0.5);
            case "step_mud":
                open(0.3);
                air(0, 0.2, 420, 190, 0.8, 0.03, 16, 0.9);
                air(0.09, 0.12, 240, 520, 1, 0.03, 26, 0.35);
                return soft(0.45);
            // ---- weapons in the air
            case "swing_blade":
                open(0.42);
                air(0, 0.3, 900, 3600, 2.6, 0, 0, 1);
                air(0.05, 0.22, 3200, 5000, 5, 0, 0, 0.3);
                ring(0.1, 13, 0.09, 2730, 4120, 5210);
                top = 0.6;
                break;
            case "swing_heavy":
                open(0.55);
                air(0, 0.42, 190, 760, 1.8, 0, 0, 1);
                air(0.1, 0.28, 700, 1500, 2, 0, 0, 0.35);
                top = 0.7;
                break;
            case "swing_fist":
                open(0.3);
                air(0, 0.2, 420, 1300, 1.6, 0, 0, 1);
                grains(0.02, 0.1, 7, 1500, 3800, 200, 0.16); // the sleeve
                top = 0.5;
                break;
            case "swing_claw":
                open(0.4);
                for (int k = 0; k < 3; k++) air(k * 0.035, 0.2, 1300 + k * 300, 4400, 3.5, 0, 0, 0.8);
                throat(0, 0.3, 90, 70, UH, A, 0.75, 0.9, 0.7, 0.03, 6, 0.5);
                top = 0.65;
                break;
            case "throw":
                open(0.5);
                for (int k = 0; k < 5; k++) air(k * 0.066, 0.075, 2100, 4200, 3, 0, 0, 0.9 - k * 0.13);
                ring(0, 20, 0.12, 3110, 4870);
                top = 0.6;
                break;
            case "whoosh":
                open(0.8);
                air(0, 0.7, 240, 1500, 1.4, 0, 0, 1);
                air(0.1, 0.5, 90, 240, 1, 0, 0, 0.6);
                top = 0.7;
                break;
            case "miss":
                open(0.3);
                air(0, 0.22, 2200, 700, 1.6, 0, 0, 1);
                top = 0.4;
                break;
            // ---- weapons that arrive
            case "hit_blade":
                open(0.5);
                air(0, 0.09, 4200, 1500, 1.4, 0.001, 34, 0.8);
                ring(0, 24, 0.22, 2350, 3710, 5030);
                wet(0.02, 0.95);
                thump(0.005, 150, 70, 26, 0.6);
                break;
            case "hit_blunt":
                open(0.55);
                thump(0, 190, 52, 13, 1);
                air(0, 0.16, 800, 200, 0.9, 0.001, 24, 0.9);
                bones(0.012, 0.65);
                wet(0.03, 0.25);
                drive(1.5);
                break;
            case "hit_fist":
                open(0.35);
                thump(0, 170, 76, 24, 0.9);
                air(0, 0.09, 1700, 420, 0.8, 0.0008, 46, 1);
                grains(0.004, 0.03, 4, 900, 2000, 200, 0.4);
                break;
            case "hit_claw":
                open(0.55);
                for (int k = 0; k < 3; k++) air(k * 0.03, 0.12, 3000, 900, 1.6, 0.003, 22, 0.75);
                wet(0.04, 1);
                thump(0, 130, 60, 22, 0.55);
                break;
            case "hit_gun":
                open(0.4);
                air(0, 0.03, 5000, 2200, 0.8, 0.0004, 120, 0.8);
                thump(0, 240, 80, 32, 0.8);
                wet(0.008, 0.85);
                break;
            case "hit_fire":
                open(0.95);
                air(0, 0.8, 1400, 420, 0.7, 0.02, 4.5, 0.8);
                air(0, 0.7, 5200, 3600, 1.2, 0.03, 5, 0.5); // it fries
                grains(0, 0.7, 60, 1100, 4800, 260, 0.6);
                break;
            case "hit_magic":
                open(0.7);
                thump(0, 140, 38, 8, 1);
                air(0, 0.5, 2400, 300, 2.2, 0.005, 9, 0.7);
                wet(0.03, 0.35);
                room(1.2, 0.72, 0.5);
                break;
            case "clang":
                open(0.8);
                ring(0, 7, 0.8, 612, 1489, 2237, 3391, 4620);
                air(0, 0.03, 5000, 3000, 0.8, 0.0005, 100, 0.6);
                thump(0, 200, 90, 30, 0.5);
                top = 0.65;
                break;
            case "gore": // the last blow
                open(0.95);
                thump(0, 150, 42, 9, 1);
                bones(0, 0.8);
                bones(0.07, 0.5);
                wet(0.03, 1);
                wet(0.14, 0.6);
                bubbles(0.2, 0.6, 26, 160, 700, 0.4);
                drive(1.4);
                break;
            case "fall": // a body on the floor
                open(0.8);
                thump(0, 120, 48, 14, 1);
                air(0, 0.18, 500, 160, 0.8, 0.003, 18, 0.8);
                thump(0.17, 140, 60, 20, 0.55);
                air(0.17, 0.12, 900, 260, 0.8, 0.003, 26, 0.45);
                grains(0.03, 0.3, 14, 900, 3000, 160, 0.14);
                break;
            case "bite":
                open(1.15);
                grains(0, 0.02, 3, 1400, 2600, 150, 0.7); // the skin gives way
                wet(0.01, 0.8);
                for (int k = 0; k < 3; k++) { // and three gulps
                    double t = 0.24 + k * 0.28;
                    air(t, 0.15, 500, 1500, 2.2, 0.05, 16, 0.4);
                    thump(t + 0.11, 230, 95, 34, 0.55);
                    bubbles(t + 0.08, 0.07, 5, 260, 620, 0.5);
                }
                throat(0.12, 0.8, 78, 64, U, UH, 0.85, 0.7, 0.4, 0.15, 1.5, 0.28);
                break;
            // ---- shots
            case "pistol":
                open(0.75);
                gun(1.1, 1, 0.6, 15);
                room(1.3, 0.55, 0.35);
                break;
            case "revolver":
                open(1);
                gun(0.85, 1, 0.85, 10);
                room(1.6, 0.66, 0.45);
                break;
            case "smg":
                open(0.62);
                for (int k = 0; k < 3; k++) {
                    air(k * 0.075, 0.03, 5200, 2600, 0.6, 0.0004, 110, 0.9);
                    air(k * 0.075, 0.16, 1700, 380, 0.7, 0.001, 30, 0.9);
                    thump(k * 0.075, 230, 80, 32, 0.8);
                }
                drive(1.8);
                room(1, 0.5, 0.3);
                break;
            case "rifle":
                open(1.4);
                gun(0.95, 1, 1.2, 9);
                room(2.6, 0.74, 0.6);
                break;
            case "shotgun":
                open(1.35);
                gun(0.7, 0.9, 0.8, 7);
                room(1.7, 0.62, 0.4);
                for (int k = 0; k < 2; k++) { // and the pump
                    air(0.72 + k * 0.17, 0.1, 1800 + k * 700, 1100, 1.6, 0.004, 40, 0.3);
                    ring(0.77 + k * 0.17, 40, 0.2, 1240, 2480, 3650);
                }
                break;
            case "crossbow":
                open(0.6);
                thump(0, 320, 120, 20, 0.7);
                ring(0, 16, 0.6, 196, 402, 633, 905);
                air(0.01, 0.2, 3400, 1500, 2.2, 0.003, 18, 0.65);
                grains(0, 0.015, 3, 1300, 2200, 170, 0.6);
                break;
            case "dragon":
                open(1.5);
                gun(0.75, 0.8, 0.8, 8);
                air(0.04, 1.3, 900, 260, 0.7, 0.08, 2.4, 0.9);
                grains(0.05, 1.2, 90, 900, 4200, 220, 0.5);
                break;
            case "bang":
            case "slam":
                open(1);
                thump(0, 130, 40, 8, 1);
                air(0, 0.4, 1000, 180, 0.7, 0.001, 13, 1);
                grains(0.01, 0.35, 26, 500, 2600, 110, 0.4);
                drive(1.5);
                room(1.6, 0.6, 0.35);
                break;
            case "glass": // a pane and the rain of shards after it
                open(1.1);
                thump(0, 210, 90, 16, 0.5);
                ring(0, 20, 0.7, 2310, 3570, 5120, 6840);
                ring(0.05, 26, 0.5, 2870, 4310, 7020);
                grains(0.01, 0.8, 46, 2600, 7800, 90, 0.6);
                room(1.2, 0.5, 0.2);
                break;
            case "crack": // dry wood gives way
                open(0.9);
                thump(0, 170, 70, 14, 0.9);
                grains(0, 0.3, 30, 500, 2400, 130, 0.8);
                air(0, 0.12, 1800, 600, 1, 0.001, 24, 0.7);
                room(1, 0.4, 0.2);
                break;
            case "coin":
                open(0.5);
                ring(0, 24, 0.5, 3120, 4870, 6630);
                ring(0.09, 26, 0.45, 3390, 5210, 7010);
                ring(0.16, 30, 0.3, 2980, 4650);
                top = 0.4;
                break;
            case "reload":
                open(0.5);
                ring(0, 45, 0.5, 1430, 2710, 3980);
                air(0.1, 0.09, 2000, 900, 1.5, 0.004, 40, 0.5);
                ring(0.24, 38, 0.8, 980, 2130, 3320);
                top = 0.5;
                break;
            // ---- throats
            case "hurt_m":
                open(0.5);
                throat(0, 0.34, 158, 98, UH, O, 1, 0.45, 0.5, 0.012, 7, 1);
                top = 0.62;
                break;
            case "hurt_f":
                open(0.48);
                throat(0, 0.32, 330, 212, A, UH, 1.17, 0.28, 0.5, 0.012, 7, 1);
                top = 0.55;
                break;
            case "hurt_b":
                open(0.8);
                throat(0, 0.6, 92, 58, A, UH, 0.68, 1, 0.8, 0.02, 4, 1);
                throat(0, 0.5, 190, 120, E, A, 0.8, 1, 0.6, 0.02, 6, 0.4);
                top = 0.75;
                break;
            case "die_m":
                open(1.5);
                throat(0, 0.75, 178, 82, A, O, 1, 0.5, 0.45, 0.02, 2.4, 1);
                throat(0.72, 0.6, 72, 56, UH, U, 1, 1, 1.1, 0.06, 3, 0.35); // the last air
                top = 0.75;
                break;
            case "die_f":
                open(1.4);
                throat(0, 0.72, 420, 190, A, UH, 1.17, 0.3, 0.5, 0.02, 2.4, 1);
                throat(0.7, 0.5, 150, 110, UH, U, 1.17, 0.9, 1.2, 0.06, 3, 0.35);
                top = 0.68;
                break;
            case "die_b":
                open(2);
                throat(0, 1.5, 125, 38, A, U, 0.64, 1, 0.8, 0.04, 1.4, 1);
                throat(0.03, 1.1, 260, 80, E, UH, 0.75, 1, 0.8, 0.05, 2, 0.5);
                bubbles(0.7, 1, 30, 120, 480, 0.35);
                room(1.6, 0.6, 0.3);
                break;
            case "beast": // the thing that looks out of the eyes
                open(1.9);
                throat(0, 1.6, 64, 47, UH, A, 0.62, 1, 0.9, 0.18, 1.2, 1);
                throat(0.08, 1.3, 118, 71, O, A, 0.7, 1, 0.8, 0.2, 1.6, 0.65);
                thump(0, 70, 34, 3, 0.45);
                drive(1.7);
                room(1.6, 0.6, 0.3);
                break;
            // ---- blood and what it can
            case "disc0": // the rage of the Brujah: a heart that bursts
                open(1.4);
                thump(0, 95, 45, 9, 0.8);
                thump(0.17, 95, 45, 9, 1);
                thump(0.38, 130, 38, 5, 1);
                air(0.3, 0.8, 300, 1400, 1.1, 0.05, 5, 0.6);
                throat(0.34, 0.7, 120, 84, UH, A, 0.85, 0.9, 0.6, 0.05, 3, 0.6);
                drive(1.5);
                break;
            case "disc1": // the Malkavian: they all speak at once
            case "m_mind":
                open(2.2);
                for (int k = 0; k < 4; k++) whisper(k * 0.12, 1.8 - k * 0.15, 0.85 + k * 0.16, 0.65);
                air(0, 2, 2600, 500, 9, 0, 0, 0.2);
                throat(0.5, 1.2, 210, 196, U, U, 1.1, 0.1, 1.2, 0.4, 1.5, 0.2);
                room(2.2, 0.8, 0.8);
                break;
            case "disc2": // the Gangrel: bones move under the skin
            case "m_bone":
                open(1.3);
                for (int k = 0; k < 5; k++) bones(0.05 + k * 0.1 + r.nextDouble() * 0.05, 0.8);
                wet(0.12, 0.6);
                wet(0.38, 0.6);
                throat(0.1, 1, 72, 88, UH, A, 0.7, 1, 0.8, 0.3, 2, 0.8);
                break;
            case "disc3": // the Ventrue: one word, and the air obeys
            case "m_word":
                open(2);
                throat(0, 0.55, 92, 74, O, A, 0.9, 0.35, 0.3, 0.03, 2.5, 1);
                throat(0, 0.55, 46, 37, O, A, 0.8, 0.35, 0.3, 0.03, 2.5, 0.7);
                thump(0.02, 90, 34, 4, 0.9);
                air(0.05, 0.9, 160, 900, 1.1, 0.03, 4, 0.35);
                room(2.8, 0.82, 0.8);
                break;
            case "m_stone":
                open(2.2);
                thump(0, 95, 28, 2.6, 1);
                air(0, 1.6, 420, 70, 0.7, 0.01, 2.6, 0.9);
                grains(0.03, 1.5, 90, 180, 1500, 70, 0.75);
                thump(0.22, 110, 40, 8, 0.5);
                drive(1.6);
                break;
            case "m_storm":
                open(1.7);
                grains(0, 0.4, 130, 2200, 5400, 420, 0.9);
                air(0, 0.12, 5400, 1800, 0.6, 0.0004, 28, 1);
                air(0.02, 1.4, 900, 90, 0.7, 0.01, 3, 0.9);
                thump(0.01, 170, 34, 4, 0.8);
                drive(1.7);
                break;
            case "m_faith":
                open(2.6);
                choir(0, 2.2, O, 0.8, 146.8, 220, 293.7, 370);
                ring(0, 1.7, 0.4, 294, 588, 705, 882, 1176, 1590);
                air(0.02, 0.6, 3600, 5200, 1, 0.01, 6, 0.25);
                room(3, 0.84, 0.7);
                break;
            case "m_fire":
            case "fire":
                open(1.8);
                air(0, 0.35, 240, 1500, 0.8, 0.09, 8, 1);
                air(0.05, 1.7, 700, 330, 0.7, 0.12, 2.2, 0.9);
                grains(0.08, 1.6, 120, 900, 4600, 240, 0.65);
                thump(0, 80, 40, 7, 0.6);
                break;
            case "m_ice": // everything stops, then cracks
                open(1.8);
                grains(0, 0.55, 60, 2400, 5200, 130, 0.7);
                ring(0.04, 5, 0.32, 1870, 2790, 3560, 4710);
                air(0, 1.4, 5200, 1500, 2, 0.01, 3.4, 0.45);
                thump(0, 85, 42, 8, 0.6);
                for (int k = 0; k < 3; k++) ring(0.3 + k * 0.13, 22, 0.3, 780 + k * 90, 1610, 2530); // links of a chain
                room(2, 0.75, 0.5);
                break;
            case "m_blood":
                open(1.6);
                bubbles(0, 1.2, 60, 170, 760, 1);
                air(0, 1.2, 420, 1500, 1.4, 0, 0, 0.4);
                thump(0.05, 78, 44, 8, 0.7);
                thump(0.5, 78, 44, 8, 0.7);
                wet(0.12, 0.5);
                break;
            case "m_flesh":
                open(1.6);
                for (int k = 0; k < 6; k++) wet(k * 0.16 + r.nextDouble() * 0.06, 0.7);
                bones(0.2, 0.7);
                bones(0.62, 0.6);
                throat(0.25, 1.1, 140, 70, E, UH, 0.7, 1, 0.7, 0.2, 2, 0.5);
                break;
            case "m_oil":
                open(2);
                bubbles(0, 1.6, 46, 70, 300, 1);
                air(0, 1.6, 180, 520, 0.9, 0, 0, 0.5);
                thump(0.1, 62, 30, 3.5, 0.8);
                throat(0.2, 1.3, 52, 44, U, O, 0.6, 1, 0.8, 0.3, 1.5, 0.45);
                room(1.8, 0.66, 0.4);
                break;
            case "m_swarm":
                open(1.7);
                for (int k = 0; k < 26; k++) {
                    double t = r.nextDouble() * 1.3, f = 900 + r.nextDouble() * 1100;
                    throat(t, 0.05 + r.nextDouble() * 0.06, f, f * 0.75, I, E, 1.6, 0.5, 0.4, 0.008, 9, 0.2 + r.nextDouble() * 0.4);
                }
                grains(0, 1.4, 170, 1400, 4600, 300, 0.5); // claws, thousands of them
                air(0, 1.5, 700, 1200, 0.8, 0, 0, 0.35);
                break;
            case "m_howl":
                open(2.6);
                for (int k = 0; k < 3; k++) {
                    throat(k * 0.16, 0.7, 170 + k * 34, 420 + k * 30, U, O, 0.95, 0.15, 0.3, 0.2, 0, 0.6);
                    throat(k * 0.16 + 0.62, 1.3, 420 + k * 30, 250 + k * 20, O, U, 0.95, 0.15, 0.3, 0.05, 1.3, 0.6);
                }
                room(3.2, 0.85, 0.8);
                break;
            case "m_gas": // the pin, the can on the floor, and it hisses
                open(2);
                ring(0, 45, 0.4, 2100, 3650);
                ring(0.22, 24, 0.6, 940, 1710, 2830);
                ring(0.4, 28, 0.35, 990, 1800, 2900);
                air(0.45, 1.5, 4200, 3300, 1.1, 0.03, 1.6, 0.9);
                break;
            case "m_haste":
                open(0.9);
                air(0, 0.32, 180, 4200, 1.7, 0, 0, 1);
                air(0.26, 0.4, 3600, 220, 1.5, 0.004, 9, 0.8);
                thump(0.27, 160, 45, 12, 0.8);
                break;
            case "m_veil":
                open(1.7);
                air(0, 1.6, 500, 1900, 1.6, 0, 0, 0.7);
                whisper(0.1, 1.3, 1, 0.45);
                air(0.2, 1.2, 130, 260, 1, 0, 0, 0.6);
                room(2, 0.76, 0.6);
                top = 0.6;
                break;
            case "m_rot":
                open(1.8);
                throat(0, 1.6, 96, 40, E, U, 0.72, 1, 1.4, 0.1, 1, 0.8);
                grains(0, 1.4, 110, 500, 3400, 200, 0.6);
                air(0, 1.6, 2600, 240, 1, 0.05, 1.8, 0.7);
                break;
            case "heal": // blood goes back where it came from
                open(1.2);
                bubbles(0.1, 0.8, 26, 200, 620, 0.55);
                air(0.05, 1, 1700, 380, 1.6, 0.1, 3, 0.5);
                thump(0.72, 78, 46, 12, 0.8);
                thump(0.88, 78, 46, 12, 0.6);
                turn();
                thump(0.8, 80, 48, 10, 0.8);
                top = 0.6;
                break;
            case "calm": // a long breath, and the heart slows down
                open(1.8);
                throat(0, 1.2, 84, 60, UH, U, 0.9, 0.5, 2.5, 0.25, 1.6, 0.5);
                for (int k = 0; k < 3; k++) thump(0.1 + k * (0.36 + k * 0.08), 74, 44, 11, 0.8 - k * 0.2);
                break;
            // ---- the world and the table
            case "thunder":
                open(4.2);
                air(0, 0.25, 3400, 500, 0.6, 0.002, 12, 0.6);
                for (int k = 0; k < 6; k++) air(0.05 + k * 0.33 + r.nextDouble() * 0.2, 1.8, 330 - k * 25, 60, 0.7, 0.05, 2.2, 0.95 - k * 0.12);
                thump(0.05, 60, 26, 1.6, 0.6);
                drive(1.6);
                break;
            case "door":
                open(1.2);
                for (int k = 0; k < 9; k++) throat(0.02 + k * 0.055, 0.05, 210 + k * 17 + r.nextInt(30), 230 + k * 17, E, I, 0.9, 0.7, 0.1, 0.005, 12, 0.2 + k * 0.02); // the hinges
                air(0, 0.6, 240, 420, 1, 0, 0, 0.3);
                thump(0.62, 130, 56, 15, 1);
                air(0.62, 0.16, 1100, 240, 0.8, 0.001, 26, 0.8);
                ring(0.66, 34, 0.25, 890, 1720, 2910);
                room(1.3, 0.55, 0.3);
                break;
            case "trap": // iron jaws
                open(0.8);
                ring(0, 36, 0.4, 1650, 2900);
                ring(0.05, 8, 0.9, 402, 921, 1630, 2540, 3890);
                air(0.05, 0.05, 4600, 2200, 0.8, 0.0005, 80, 0.8);
                thump(0.05, 170, 60, 20, 0.8);
                break;
            case "alert": // somebody has caught his breath
                open(0.6);
                throat(0, 0.3, 190, 260, UH, A, 1, 0.3, 2.2, 0.08, 5, 0.6);
                grains(0.12, 0.05, 4, 800, 1800, 160, 0.5);
                thump(0.1, 120, 60, 20, 0.6);
                top = 0.55;
                break;
            case "dice": { // bone on an oak table
                open(1.05);
                double t = 0;
                for (int k = 0; k < 13; k++) {
                    double loud = Math.max(0.12, 1 - k * 0.075) * (0.6 + r.nextDouble() * 0.4);
                    ring(t, 95, loud, 1050 + r.nextInt(500), 2350 + r.nextInt(600), 3900);
                    thump(t, 260, 170, 60, loud * 0.45);
                    t += 0.028 + r.nextDouble() * 0.05 + k * 0.003;
                }
                top = 0.7;
                break;
            }
            case "click": // a wooden piece is put down
                open(0.12);
                ring(0, 70, 0.8, 620, 1480, 2310);
                thump(0, 210, 130, 60, 0.6);
                top = 0.4;
                break;
            case "page":
            case "clue":
                open(0.6);
                air(0, 0.24, 2400, 4600, 1, 0, 0, 0.8);
                grains(0.02, 0.2, 30, 2400, 5200, 380, 0.5);
                air(0.27, 0.12, 1500, 700, 1, 0.003, 34, 0.7);
                top = 0.5;
                break;
            case "cloth":
                open(0.5);
                air(0, 0.2, 900, 2300, 1, 0, 0, 0.7);
                air(0.17, 0.2, 1900, 800, 1, 0, 0, 0.8);
                grains(0.05, 0.3, 14, 1300, 3600, 230, 0.2);
                top = 0.5;
                break;
            case "mine": // a hand on the hilt: it is my turn
                open(0.7);
                air(0, 0.24, 2300, 4700, 3.4, 0, 0, 0.8);
                ring(0.17, 7, 0.4, 1980, 3170, 4480);
                top = 0.42;
                break;
            case "turn": { // an old bell in the fog
                open(3);
                ring(0, 1.25, 1, 98, 196, 233, 294, 392, 523, 784, 1046);
                air(0, 0.04, 2600, 1200, 1, 0.0008, 80, 0.4);
                room(3, 0.8, 0.4);
                top = 0.6;
                break;
            }
            case "bog": { // the bed of the place that is nowhere
                open(8);
                bubbles(0, 7.6, 34, 48, 190, 0.8);
                for (int k = 0; k < 4; k++) air(k * 1.9, 2.3, 130 + r.nextInt(80), 90, 1, 0, 0, 0.5);
                for (int k = 0; k < 3; k++) throat(0.8 + k * 2.3, 1.9, 66 - k * 7, 48, U, O, 0.55, 0.9, 0.7, 0.8, 1, 0.24);
                room(3.4, 0.84, 0.8);
                top = 0.5;
                break;
            }
            default:
                return false;
        }
        console(o, (float) top);
        return true;
    }

    /** All the names, for the first minute in the background and for the test. */
    static final String[] ALL = ("step_stone step_asphalt step_tile step_wood step_carpet step_grass step_dirt step_gravel step_metal step_mud swing_blade swing_heavy swing_fist swing_claw throw whoosh miss hit_blade hit_blunt hit_fist hit_claw hit_gun hit_fire hit_magic clang gore fall bite pistol revolver smg rifle shotgun crossbow dragon bang slam reload "
        + "hurt_m hurt_f hurt_b die_m die_f die_b beast disc0 disc1 disc2 disc3 m_mind m_bone m_word m_stone m_storm m_faith m_fire m_ice m_blood m_flesh m_oil m_swarm m_howl m_gas m_haste m_veil m_rot heal calm thunder door trap alert dice click page clue cloth mine turn bog fire hit_knife hit_slash hit_axe hit_knuckles hit_stake drink bag auto drone scream panic murmur m_rite leap auspex breach rift bond radio servo scan").split(" ");

    static {
        Arrays.sort(ALL);
    }
}
