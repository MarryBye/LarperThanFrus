package com.larper.wod.client;

import java.io.BufferedInputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.InputStream;
import java.nio.file.Files;
import java.util.Arrays;
import java.util.List;
import java.util.Random;

import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;

/**
 * Nobody reads the lines aloud: letters appear one by one and each has a short sound of the one who speaks.
 * A voice is up to four files, voices/NAME_1.wav to NAME_4.wav, in config/wodtabletop/voices or in the resources of the mod; where there are none, the sound is computed.
 */
final class Voices {

    private static final int RATE = 22050;

    /** Name, height in hertz, size of the throat, how much breath, how rough it is. */
    private static final Object[][] ALL = { { "narrator", 92, 0.88, 0.1, 0.25 }, { "man", 128, 1.0, 0.05, 0.1 }, { "woman", 214, 1.16, 0.07, 0.05 }, { "elder", 104, 0.94, 0.12, 0.0 }, { "brute", 78, 0.82, 0.05, 0.55 }, { "nosferatu", 98, 0.9, 0.35, 0.65 },
        { "kira", 268, 1.22, 0.3, 0.1 }, { "leshek", 88, 0.86, 0.1, 0.8 }, { "barrel", 58, 0.72, 0.3, 0.7 }, { "baron", 112, 0.92, 0.08, 0.5 }, { "beast", 64, 0.7, 0.25, 1.0 }, { "child", 330, 1.35, 0.06, 0.0 }, { "granny", 186, 1.05, 0.25, 0.35 }, { "radio", 140, 1.0, 0.4, 0.3 }, { "machine", 220, 1.0, 0.0, 0.0 }, { "flesh", 72, 0.76, 0.5, 0.4 } };

    static final String[] NAMES = new String[ALL.length];
    static {
        for (int i = 0; i < ALL.length; i++) NAMES[i] = (String) ALL[i][0];
    }

    private static final List<String> LADIES = Arrays.asList("lady", "dancer", "scout", "sister", "midwife", "nun", "civ2", "conductor", "director", "kira", "thirsty", "civ6", "civ9", "civ10", "civ12", "civ14", "child", "granny", "avenger3", "police3");

    private Voices() {}

    static boolean woman(String model) {
        return LADIES.contains(model);
    }

    static String of(boolean gm, String who, String model) {
        if (gm || who.isEmpty() && model.isEmpty()) return "narrator";
        if (who.startsWith("Голос из саркофага") || who.startsWith("Сердце") || who.startsWith("Лицо в стене") || who.startsWith("Чёрная складка") || who.startsWith("Голос крови")) return "flesh";
        if (who.startsWith("Терминал")) return "machine";
        if (who.startsWith("Бочкогрей")) return "barrel";
        if (who.startsWith("Принц")) return "elder";
        if (who.startsWith("Барон")) return "baron";
        switch (model) {
            case "watcher":
            case "barabul":
                return "barrel";
            case "kira":
            case "leshek":
            case "child":
            case "granny":
                return model;
            case "midwife":
                return "flesh";
            case "firstborn":
            case "gargoyle":
            case "lupine":
            case "weaver":
            case "tar":
            case "staker":
                return "beast";
            case "swat":
            case "swatlead":
            case "inquisitor":
                return "radio";
            case "overseer":
            case "trooper":
            case "hitmark":
            case "agent":
                return "machine";
            case "hound":
            case "sheriff":
            case "bouncer":
            case "wagner":
            case "orderly":
            case "merc":
                return "brute";
            case "hermit":
            case "nosferatu":
            case "ratghoul":
            case "starved":
            case "risen":
                return "nosferatu";
            default:
        }
        return woman(model) || Arrays.stream(new String[] { "Лаура", "Агата", "Разведчица", "Мария", "Девушка", "Незнакомка", "Ива", "Сестра", "Медсестра", "Мать ", "Студентка", "Ильзе" })
            .anyMatch(who::contains) ? "woman" : "man";
    }

    /** Two men with one voice are still two men: everybody has a height of his own. */
    static float rate(String who, String voice) {
        boolean many = "man woman brute nosferatu radio beast".contains(voice);
        return many ? 0.86F + Math.abs((who + voice).hashCode() % 1009) % 29 / 100F : 1;
    }

    /** "NAME.take" or "NAME.take~", the last one as if through a wall. */
    static float[] make(String full) {
        boolean far = full.endsWith("~");
        String[] p = (far ? full.substring(0, full.length() - 1) : full).split("\\.");
        int take = p.length > 1 ? p[1].charAt(0) - '0' : 0;
        float[] o = null;
        for (int k = take; k >= 0 && o == null; k--) o = file(p[0] + "_" + (k + 1)); // fewer than four files will do
        if (o == null) o = guess(p[0], take);
        if (far) {
            o = o.clone();
            float a = 0, b = 0;
            for (int i = 0; i < o.length; i++) {
                a += (o[i] - a) * 0.17F;
                b += (a - b) * 0.17F;
                o[i] = b * 1.5F;
            }
        }
        return o;
    }

    private static float[] file(String name) {
        File own = new File("config/wodtabletop/voices/" + name + ".wav");
        try (InputStream raw = own.isFile() ? Files.newInputStream(own.toPath()) : Voices.class.getResourceAsStream("/assets/wodtabletop/voices/" + name + ".wav")) {
            if (raw == null) return null;
            try (AudioInputStream a = AudioSystem.getAudioInputStream(new BufferedInputStream(raw))) {
                AudioFormat f = a.getFormat();
                int ch = f.getChannels(), size = f.getSampleSizeInBits() / 8;
                if (size < 2 || size > 3 || f.isBigEndian()) throw new IllegalStateException("wants 16 or 24 bits");
                ByteArrayOutputStream all = new ByteArrayOutputStream();
                byte[] b = new byte[8190 * ch * size / 6 * 6 / (ch * size) * ch * size];
                for (int n; (n = a.read(b)) > 0 && all.size() < 4000000;) all.write(b, 0, n);
                byte[] d = all.toByteArray();
                float[] in = new float[d.length / size / ch];
                for (int i = 0; i < in.length; i++) for (int c = 0; c < ch; c++) {
                    int at = (i * ch + c) * size + size - 2;
                    in[i] += (short) (d[at] & 255 | d[at + 1] << 8) / 32768F / ch;
                }
                return trim(in, f.getSampleRate() / RATE);
            }
        } catch (Exception e) {
            com.larper.wod.Wod.LOG.warn("No voice from " + name + ".wav: " + e);
            return null;
        }
    }

    /** No silence before it, not longer than a quarter of a second, one loudness for all. */
    private static float[] trim(float[] in, double step) {
        float top = 0;
        for (float v : in) top = Math.max(top, Math.abs(v));
        if (top < 0.001F) return null;
        int from = 0;
        while (Math.abs(in[from]) < top * 0.03F) from++;
        int n = (int) Math.min(RATE / 4, (in.length - from - 2) / step), tail = Math.min(n / 2, RATE / 30);
        if (n < 60) return null;
        float[] o = new float[n];
        for (int i = 0; i < n; i++) {
            double p = from + i * step;
            int a = (int) p;
            float q = (float) (p - a);
            o[i] = (in[a] * (1 - q) + in[a + 1] * q) * Math.min(1, (n - 1 - i) / (float) tail);
        }
        return level(o);
    }

    private static float[] level(float[] o) {
        double sum = 0;
        float top = 0;
        for (float v : o) {
            sum += v * v;
            top = Math.max(top, Math.abs(v));
        }
        float k = (float) Math.min(0.9 / top, 0.2 / Math.sqrt(sum / o.length));
        for (int i = 0; i < o.length; i++) o[i] *= k;
        return o;
    }

    /** One syllable without a word in it. */
    private static float[] guess(String name, int take) {
        Object[] v = ALL[1];
        for (Object[] q : ALL) if (q[0].equals(name)) v = q;
        double f = ((Number) v[1]).doubleValue() * (1 + (take - 1.5) * 0.05), size = (Double) v[2], air = (Double) v[3], rough = (Double) v[4];
        double[][] vowel = { { 700, 1150 }, { 480, 1700 }, { 420, 900 }, { 330, 2050 } };
        boolean cold = name.equals("machine");
        Random r = new Random(name.hashCode() + take);
        int n = (int) (RATE * (f < 90 ? 0.1 : 0.075));
        float[] o = new float[n];
        double ph = 0;
        double[][] z = new double[2][2];
        for (int i = 0; i < n; i++) {
            double t = i / (double) n, wob = 1 + rough * 0.25 * Math.sin(i * 2 * Math.PI * 41 / RATE);
            ph += f * (1.06 - 0.12 * t) * wob / RATE;
            double src = cold ? Math.signum(Math.sin(ph * 2 * Math.PI)) * 0.5 : 1 - 2 * (ph % 1), s = src * (1 - air) + (r.nextDouble() * 2 - 1) * air, sum = src * 0.12;
            for (int k = 0; k < 2; k++) { // two hollows of the mouth
                double w = 2 * Math.PI * vowel[take % 4][k] * size / RATE, q = 0.965, y = s * 0.1 + 2 * q * Math.cos(w) * z[k][0] - q * q * z[k][1];
                z[k][1] = z[k][0];
                z[k][0] = y;
                sum += y * (k == 0 ? 1 : 0.6);
            }
            o[i] = (float) (Math.tanh(sum * (1 + rough)) * Math.min(1, i / 90.0) * Math.pow(1 - t, 0.7));
        }
        return level(o);
    }
}
