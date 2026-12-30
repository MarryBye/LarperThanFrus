package com.larper.wod.client;

import java.lang.reflect.Field;
import java.util.*;

import com.larper.wod.Wod;

/** The mixer without the game, silent: the voice is switched off and on, the sliders go to zero and back, and everything has to sound at its own speed. See tools/sound.js. */
public class Sound {

    static Object field(Object of, Class<?> c, String n) throws Exception {
        Field f = c.getDeclaredField(n);
        f.setAccessible(true);
        return f.get(of);
    }

    static double[] at(String name) throws Exception {
        List<?> l = (List<?>) field(null, Audio.class, "VOICES");
        synchronized (l) {
            for (Object v : l) if (name.equals(field(v, v.getClass(), "name"))) return new double[] { (Double) field(v, v.getClass(), "pos"), ((float[]) field(v, v.getClass(), "data")).length - 1, (Double) field(v, v.getClass(), "rate") };
        }
        return null;
    }

    /** How many times faster than it should a sound goes. */
    static double speed(String name, int ms) throws Exception {
        double sum = 0;
        double[] a = at(name);
        long t = System.nanoTime(), last = t;
        while (System.nanoTime() - t < ms * 1000000L) {
            Thread.sleep(40);
            double[] b = at(name);
            if (a == null || b == null) break;
            sum += b[0] >= a[0] ? b[0] - a[0] : b[0] + b[1] - a[0];
            a = b;
            last = System.nanoTime();
        }
        return a == null ? 0 : sum / ((last - t) / 1e9) / 22050 / a[2];
    }

    static int bad;

    static void check(String what, double v) {
        boolean ok = v > 0.85 && v < 1.15;
        if (!ok) bad++;
        System.out.printf(Locale.ROOT, "%s%s: %.2fx%n", ok ? "" : "FAIL ", what, v);
    }

    static int threads() {
        int n = 0;
        for (Thread t : Thread.getAllStackTraces().keySet()) if (t.getName().equals("WoD mixer") || t.getName().equals("WoD voice")) n++;
        return n;
    }

    static Audio.Speech say(String t) {
        Audio.Speech s = new Audio.Speech();
        s.gm = true;
        s.text = t;
        Audio.say(s);
        return s;
    }

    static boolean starts(Audio.Speech s) throws Exception {
        for (int i = 0; i < 400 && s.start < 0; i++) Thread.sleep(50);
        return s.start >= 0;
    }

    static void wav(String name, float[] o) throws Exception {
        byte[] b = new byte[o.length * 2];
        for (int i = 0; i < o.length; i++) {
            int v = (int) (Math.max(-1, Math.min(1, o[i])) * 32000);
            b[i * 2] = (byte) v;
            b[i * 2 + 1] = (byte) (v >> 8);
        }
        java.io.File d = new java.io.File("build/sound/wav");
        d.mkdirs();
        javax.sound.sampled.AudioSystem.write(new javax.sound.sampled.AudioInputStream(new java.io.ByteArrayInputStream(b), new javax.sound.sampled.AudioFormat(22050, 16, 1, true, false), o.length), javax.sound.sampled.AudioFileFormat.Type.WAVE, new java.io.File(d, name + ".wav"));
    }

    /** How high it is: the strongest repeat of the middle of the loud parts. */
    static double height(float[] o) {
        List<Double> l = new ArrayList<>();
        for (int a = 0; a + 1400 < o.length; a += 2000) {
            double e = 0, best = 0, at = 0;
            for (int i = a; i < a + 800; i++) e += o[i] * o[i];
            if (e / 800 < 0.006) continue;
            for (int k = 55; k < 500; k++) {
                double c = 0, q = 1e-9;
                for (int i = a; i < a + 800; i++) {
                    c += o[i] * o[i + k];
                    q += o[i + k] * o[i + k];
                }
                c /= Math.sqrt(e * q);
                if (c > best + 0.02) {
                    best = c;
                    at = 22050.0 / k;
                }
            }
            if (best > 0.55) l.add(at);
        }
        Collections.sort(l);
        return l.isEmpty() ? 0 : l.get(l.size() / 2);
    }

    /** Every sound is made once and looked at: something to hear, no break at the end, no broken numbers. */
    static void foley() throws Exception {
        long t = System.nanoTime();
        int n = 0;
        for (String s : Sfx.ALL) for (int i = 0; i < Sfx.takes(s); i++) {
            float[] o = Sfx.make(i == 0 ? s : s + "." + i);
            n++;
            double top = 0, sum = 0;
            for (float v : o) {
                top = Math.max(top, Math.abs(v));
                sum += v * v;
            }
            boolean ok = top > 0.2 && top < 1.05 && Math.sqrt(sum / o.length) > 0.008 && Math.abs(o[o.length - 1]) < 0.02;
            if (!ok) {
                bad++;
                System.out.printf(Locale.ROOT, "FAIL sound %s top %.2f mean %.3f end %.3f%n", s, top, Math.sqrt(sum / o.length), o[o.length - 1]);
            }
            if (i == 0) wav("fx_" + s, o);
        }
        System.out.printf(Locale.ROOT, "sounds %d, made in %.1f s%n", n, (System.nanoTime() - t) / 1e9);
        t = System.nanoTime();
        Class<?> c = Class.forName("com.larper.wod.client.Audio$Tape");
        java.lang.reflect.Constructor<?> make = c.getDeclaredConstructor(String.class);
        java.lang.reflect.Method next = c.getDeclaredMethod("next"), now = c.getDeclaredMethod("now");
        make.setAccessible(true);
        next.setAccessible(true);
        now.setAccessible(true);
        for (String s : "ambient chapel club combat dungeon escape forest plan tension".split(" ")) for (int k = 1; k < 4; k++) { // four rounds of the piece, then the next one, without a jump
            Object q = make.newInstance(s + k), one = make.newInstance(s + k + "=");
            for (int i = 0; i < 200 && (field(q, c, "data") == null || field(one, c, "data") == null); i++) Thread.sleep(10);
            byte[] d = (byte[]) field(q, c, "data");
            if (d == null || d.length < 22050 * 18) {
                bad++;
                System.out.println("FAIL no music " + s + k);
                continue;
            }
            double sum = 0, jump = 0, last = 0;
            int len = d.length;
            for (int i = 0; i < len * 4L + 22050; i++) {
                if (i == len * 4 - 22050 * 7) Thread.sleep(150); // the mixer gives it seconds to be read
                next.invoke(q);
                next.invoke(one);
                double v = ((int[]) field(q, c, "at"))[0] * (double) (Float) field(q, c, "gain");
                sum += v * v;
                if (i % len < 200 || i % len > len - 200) jump = Math.max(jump, Math.abs(v - last));
                last = v;
            }
            String after = (String) now.invoke(q);
            if (!after.equals(s + (k % 3 + 1)) || !now.invoke(one).equals(s + k) || Math.sqrt(sum / len / 4) < 1500 || jump > 9000) {
                bad++;
                System.out.println("FAIL music " + s + k + " goes on as " + after + ", mean " + Math.sqrt(sum / len / 4) + ", jump " + jump);
            }
        }
        System.out.printf(Locale.ROOT, "music looked through in %.1f s%n", (System.nanoTime() - t) / 1e9);
    }

    /** Every voice has its four sounds, near and far, and no two voices are the same. */
    static void cast() throws Exception {
        Set<Integer> all = new HashSet<>();
        for (String v : Voices.NAMES) for (int k = 0; k < 8; k++) {
            float[] o = Voices.make(v + "." + k / 2 + (k % 2 == 0 ? "" : "~"));
            double top = 0;
            for (float s : o) top = Math.max(top, Math.abs(s));
            if (top < 0.05 || top > 1 || o.length > 5600 || !all.add(Arrays.hashCode(o))) { bad++; System.out.println("FAIL voice " + v + " " + k + " top " + top); }
            if (k == 0) wav("voice_" + v, o);
        }
        System.out.println("voices " + Voices.NAMES.length);
    }

    public static void main(String[] x) throws Exception {
        foley();
        cast();
        String line = "За вами тянется красный след. Мёртвые этой ночью сбиваются в очередь и ждут вас. А живые начали прятаться раньше.";
        Audio.master = 0; // nobody has to hear the test
        Audio.start();
        Audio.beds("rain:0.5");
        Thread.sleep(500);
        check("rain at first", speed("rain", 2000));
        Audio.Speech s = say(line), next = say(line);
        starts(s);
        Thread.sleep(1000);
        int n = s.shown();
        if (n < 20 || n > 45 || s.done() || !Audio.telling() || next.start >= 0 || Audio.spoken < 8) { bad++; System.out.println("FAIL after a second " + n + " letters, sounded " + Audio.spoken); }
        Audio.skip();
        if (!s.done() || s.shown() != line.length() || next.start >= 0) { bad++; System.out.println("FAIL the line is not finished by a click"); }
        starts(next);
        if (next.done() || next.shown() > 20) { bad++; System.out.println("FAIL one click has skipped two lines"); }
        Audio.Speech p = new Audio.Speech();
        p.text = "Проходите, раз пришли.";
        Audio.say(p);
        if (p.start < 0) { bad++; System.out.println("FAIL somebody waits for the storyteller"); }
        Audio.hush();
        if (Audio.telling() || Audio.busy()) { bad++; System.out.println("FAIL not silent"); }
        for (int i = 0; i < 3; i++) { // the table is left and taken again
            Audio.stop();
            Audio.start();
        }
        Audio.beds("rain:0.5");
        Thread.sleep(900);
        check("rain after three new games", speed("rain", 2000));
        if (threads() != 2) { bad++; System.out.println("FAIL threads " + threads()); }
        Audio.stop();
        Thread.sleep(600);
        if (threads() != 0) { bad++; System.out.println("FAIL threads are left: " + threads()); }
        System.out.println(bad == 0 ? "SOUND OK" : "SOUND FAILED " + bad);
        System.exit(bad == 0 ? 0 : 1);
    }
}
