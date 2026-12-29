package com.larper.wod.client;

import java.io.BufferedReader;
import java.io.File;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Base64;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;

import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.SourceDataLine;

import com.larper.wod.Wod;

/** Own sound: a small mixer, sounds computed at the first use, and the voice of the storyteller from the speech engine of the system. */
final class Audio {

    private static final int RATE = 22050;

    /** One line that is being said; start is negative until it sounds. */
    static final class Speech {

        String who = "", text = "";
        boolean gm;
        int actor = -1;
        volatile long start = -1;
        volatile float length;

        float age() {
            return start < 0 ? -1 : (System.currentTimeMillis() - start) / 1000F;
        }

        boolean over() {
            return start >= 0 && age() > length + 0.4F;
        }
    }

    private static final class Voice {

        float[] data;
        double pos, rate = 1;
        float vol, pan, target;
        boolean loop, speech;
        String name;
        Tape tape;
    }

    /** Recorded music, unpacked while it plays; see tools/tape.js. It goes on from where it was left. */
    private static final class Tape {

        private static final int[] STEP = new int[89], TURN = { -1, -1, -1, -1, 2, 4, 6, 8 };
        volatile byte[] data;
        int pos;
        final int[] at = new int[2], step = new int[2];

        static {
            String s = "7 8 9 10 11 12 13 14 16 17 19 21 23 25 28 31 34 37 41 45 50 55 60 66 73 80 88 97 107 118 130 143 157 173 190 209 230 253 279 307 337 371 408 449 494 544 598 658 724 796 876 963 1060 1166 1282 1411 1552 1707 1878 2066 2272 2499 2749 3024 3327 3660 4026 4428 4871 5358 5894 6484 7132 7845 8630 9493 10442 11487 12635 13899 15289 16818 18500 20350 22385 24623 27086 29794 32767";
            String[] p = s.split(" ");
            for (int i = 0; i < 89; i++) STEP[i] = Integer.parseInt(p[i]);
        }

        Tape(String name) {
            Thread t = new Thread(() -> {
                try (java.io.InputStream in = Audio.class.getResourceAsStream("/assets/wodtabletop/music/" + name + ".tape")) {
                    java.io.ByteArrayOutputStream o = new java.io.ByteArrayOutputStream(1 << 22);
                    byte[] b = new byte[1 << 16];
                    for (int n; (n = in.read(b)) > 0;) o.write(b, 0, n);
                    data = o.toByteArray();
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
                at[0] = at[1] = step[0] = step[1] = 0;
            }
            int b = data[pos++];
            for (int c = 0; c < 2; c++) {
                int q = b >> c * 4 & 15, s = STEP[step[c]], v = (s >> 3) + ((q & 4) != 0 ? s : 0) + ((q & 2) != 0 ? s >> 1 : 0) + ((q & 1) != 0 ? s >> 2 : 0);
                at[c] = Math.max(-32768, Math.min(32767, at[c] + ((q & 8) != 0 ? -v : v)));
                step[c] = Math.max(0, Math.min(88, step[c] + TURN[q & 7]));
            }
        }
    }

    private static final java.util.Set<String> TAPES = new java.util.HashSet<>(java.util.Arrays.asList("menu", "creepy", "asylum", "downtown", "vesuvius", "twisted", "combat", "crypt", "boss"));
    /** Places keep their music while a fight is on. */
    private static final Map<String, Tape> LEFT = new HashMap<>();

    /** For the tests: what can be heard. */
    static String heard() {
        StringBuilder b = new StringBuilder();
        synchronized (VOICES) {
            for (Voice v : VOICES) if (v.loop && v.target > 0) b.append(b.length() > 0 ? " " : "")
                .append(v.name)
                .append(v.tape == null ? "" : v.tape.data == null ? "(silent)" : "(" + v.tape.pos / RATE + "s)");
        }
        return b.toString();
    }

    private static final List<Voice> VOICES = new ArrayList<>();
    private static final Map<String, float[]> SOUNDS = new HashMap<>();
    private static volatile boolean running;
    static volatile float master = 1;
    static volatile String voiceState = "off";
    static volatile int spoken;
    private static final LinkedBlockingQueue<Speech> LINES = new LinkedBlockingQueue<>();
    static volatile Speech gm, npc;
    private static File dir;

    static synchronized void start() {
        if (running) return;
        running = true;
        LINES.clear();
        gm = npc = null;
        Thread m = new Thread(Audio::mix, "WoD mixer");
        m.setDaemon(true);
        m.start();
        Thread v = new Thread(Audio::speak, "WoD voice");
        v.setDaemon(true);
        v.start();
    }

    static synchronized void stop() {
        running = false;
        LINES.clear();
        gm = npc = null;
        synchronized (VOICES) {
            VOICES.clear();
            LEFT.clear();
        }
    }

    static void play(String name, float vol, float pan, float rate) {
        if (!running) return;
        Voice v = new Voice();
        v.name = name;
        v.data = sound(name);
        v.vol = v.target = vol;
        v.pan = Math.max(-0.8F, Math.min(0.8F, pan));
        v.rate = rate;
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
                    f = new Voice();
                    f.name = p[0];
                    if (!TAPES.contains(p[0])) f.data = sound(p[0]);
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

    private static void mix() {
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
        while (running) {
            java.util.Arrays.fill(l, 0);
            java.util.Arrays.fill(r, 0);
            boolean talking = false;
            synchronized (VOICES) {
                for (Voice v : VOICES) talking |= v.speech;
                for (int k = 0; k < VOICES.size(); k++) {
                    Voice v = VOICES.get(k);
                    v.vol += (v.target - v.vol) * 0.03F;
                    float g = v.vol * (talking && !v.speech ? 0.45F : 1);
                    boolean end = false;
                    if (v.tape != null) {
                        if (v.tape.data != null) for (int i = 0; i < n; i++) {
                            v.tape.next();
                            l[i] += v.tape.at[0] * g / 20000;
                            r[i] += v.tape.at[1] * g / 20000;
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
                        if (v.speech) echo[(ep + i) % echo.length] += s * 0.24F;
                        v.pos += v.rate;
                    }
                    if (end || v.loop && v.target == 0 && v.vol < 0.002F) {
                        if (v.tape != null && !java.util.Arrays.asList("twisted", "combat", "crypt", "boss")
                            .contains(v.name)) LEFT.put(v.name, v.tape);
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

    static void say(Speech s) {
        if (!running) return;
        if (!s.gm) LINES.removeIf(q -> !q.gm);
        LINES.add(s);
    }

    static boolean busy() {
        return !LINES.isEmpty() || gm != null && !gm.over();
    }

    /** The player has read it already. */
    static void skip() {
        synchronized (VOICES) {
            VOICES.removeIf(v -> v.speech);
        }
        if (gm != null) gm.length = 0;
        if (npc != null) npc.length = 0;
    }

    private static final String SCRIPT = "$ErrorActionPreference='Stop';Add-Type -AssemblyName System.Speech;$s=New-Object System.Speech.Synthesis.SpeechSynthesizer;"
        + "$v=$s.GetInstalledVoices()|?{$_.Enabled -and $_.VoiceInfo.Culture.TwoLetterISOLanguageName -eq 'ru'}|select -First 1;if(!$v){[Console]::Out.WriteLine('none');exit};$s.SelectVoice($v.VoiceInfo.Name);"
        + "$f=New-Object System.Speech.AudioFormat.SpeechAudioFormatInfo(22050,[System.Speech.AudioFormat.AudioBitsPerSample]::Sixteen,[System.Speech.AudioFormat.AudioChannel]::Mono);[Console]::Out.WriteLine('ready');"
        + "while(($l=[Console]::In.ReadLine()) -ne $null){$p=$l.Split('|');$t=[Text.Encoding]::UTF8.GetString([Convert]::FromBase64String($p[2]));$s.Rate=[int]$p[1];$s.SetOutputToWaveFile($p[0],$f);$s.Speak($t);$s.SetOutputToNull();[Console]::Out.WriteLine('done')}";

    private static void speak() {
        Process ps = null;
        PrintWriter in = null;
        int line = 0, lost = 0;
        BufferedReader out = null;
        boolean windows = System.getProperty("os.name")
            .startsWith("Windows");
        voiceState = "off";
        if (Wod.voice) try {
            dir = Files.createTempDirectory("wodvoice")
                .toFile();
            if (windows) {
                ps = new ProcessBuilder("powershell", "-NoProfile", "-NonInteractive", "-Command", SCRIPT).redirectError(ProcessBuilder.Redirect.INHERIT)
                    .start();
                in = new PrintWriter(ps.getOutputStream(), true);
                out = new BufferedReader(new InputStreamReader(ps.getInputStream(), StandardCharsets.US_ASCII));
                voiceState = "ready".equals(out.readLine()) ? "sapi" : "none";
            } else {
                new ProcessBuilder("espeak-ng", "--version").start()
                    .waitFor();
                voiceState = "espeak";
            }
        } catch (Exception e) {
            Wod.LOG.warn("No voice for the storyteller, subtitles only: " + e);
            voiceState = "none";
        }
        Wod.LOG.info("Voice of the storyteller: " + voiceState);
        while (running) {
            Speech s;
            try {
                s = LINES.poll(250, TimeUnit.MILLISECONDS);
            } catch (InterruptedException e) {
                break;
            }
            if (s == null) continue;
            float[] wav = null;
            float pitch = s.gm ? 0.74F : pitch(s.who);
            String words = s.text.replace('«', ' ')
                .replace('»', ' ')
                .replaceAll("[()\\[\\]|]", " ");
            if (voiceState.equals("sapi") || voiceState.equals("espeak")) try {
                for (File old : dir.listFiles()) old.delete(); // one that is still held goes next time
                File f = new File(dir, "line" + line++ + ".wav");
                if (ps != null) {
                    in.println(f.getPath() + "|" + (s.gm ? 1 : 2) + "|" + Base64.getEncoder()
                        .encodeToString(words.getBytes(StandardCharsets.UTF_8)));
                    if (!"done".equals(out.readLine())) throw new IllegalStateException("speech engine stopped");
                } else new ProcessBuilder("espeak-ng", "-v", "ru", "-s", "170", "-w", f.getPath(), "--", words).start()
                    .waitFor();
                wav = read(f);
            } catch (Exception e) {
                Wod.LOG.warn("A line without voice: " + e);
                if (++lost > 5 || ps != null && !ps.isAlive()) voiceState = "none";
            }
            if (!running) break;
            s.length = wav != null ? wav.length / pitch / RATE : 1.5F + s.text.length() * 0.055F;
            if (wav != null) {
                Voice v = new Voice();
                v.name = "speech";
                v.data = wav;
                v.rate = pitch;
                v.vol = v.target = s.gm ? 1.15F : 0.95F;
                v.speech = true;
                synchronized (VOICES) {
                    VOICES.removeIf(q -> q.speech);
                    VOICES.add(v);
                }
                spoken++;
            }
            s.start = System.currentTimeMillis();
            if (s.gm) gm = s;
            else npc = s;
            // the storyteller is never interrupted, others give way to the next line
            while (running && !s.over() && (s.gm || LINES.isEmpty())) try {
                Thread.sleep(50);
            } catch (InterruptedException e) {
                break;
            }
        }
        if (ps != null) ps.destroy();
        if (dir != null) {
            for (File f : dir.listFiles()) f.delete();
            dir.delete();
        }
    }

    private static float pitch(String who) {
        for (String f : new String[] { "Лаура", "Агата", "Разведчица", "Мария", "Девушка", "Незнакомка", "Ива" }) if (who.contains(f)) return 1 + (who.length() % 3) * 0.03F;
        return 0.76F + Math.abs(who.hashCode() % 7) * 0.022F;
    }

    private static float[] read(File f) throws Exception {
        try (AudioInputStream a = AudioSystem.getAudioInputStream(f)) {
            AudioFormat q = a.getFormat();
            byte[] b = new byte[(int) (a.getFrameLength() * q.getFrameSize())];
            int n = 0;
            for (int k; n < b.length && (k = a.read(b, n, b.length - n)) > 0;) n += k;
            float[] o = new float[Math.max(2, n / 2)];
            for (int i = 0; i < n / 2; i++) o[i] = (short) (b[i * 2] & 255 | b[i * 2 + 1] << 8) / 32768F * 1.3F;
            return o;
        }
    }

    // ---------------------------------------------------------------- sounds

    private static float[] sound(String name) {
        synchronized (SOUNDS) {
            return SOUNDS.computeIfAbsent(name, Audio::synth);
        }
    }

    private static double saw(double p) {
        return 2 * (p - Math.floor(p + 0.5));
    }

    private static float[] synth(String name) {
        Random r = new Random(name.hashCode());
        double len;
        switch (name) {
            case "rain":
            case "wind":
            case "hum":
            case "heart":
                len = 6;
                break;
            case "organ":
            case "dread":
                len = 24;
                break;
            case "club":
                len = 16;
                break;
            case "battle":
                len = 4.8;
                break;
            case "drip":
                len = 7;
                break;
            case "thunder":
                len = 4;
                break;
            case "beast":
            case "disc":
            case "turn":
            case "die":
                len = 1.8;
                break;
            case "dice":
            case "fire":
            case "door":
                len = 0.9;
                break;
            case "heli":
                len = 1;
                break;
            default:
                len = 0.4;
        }
        int n = (int) (len * RATE);
        float[] o = new float[n];
        double lp = 0, lp2 = 0, ph = 0;
        double[][] chords = name.equals("organ") ? new double[][] { { 110, 130.8, 164.8, 55 }, { 87.3, 110, 130.8, 43.65 }, { 73.4, 87.3, 110, 36.7 }, { 82.4, 103.8, 123.5, 41.2 } }
            : new double[][] { { 55, 58.3, 82.4, 27.5 }, { 51.9, 55, 77.8, 26 }, { 55, 65.4, 82.4, 27.5 }, { 49, 58.3, 73.4, 24.5 } };
        double[] drops = new double[9];
        double[] late = new double[(int) (0.375 * RATE)];
        for (int i = 0; i < drops.length; i++) drops[i] = r.nextDouble() * (len - 0.6);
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
                case "drip":
                    for (double d : drops) if (t > d && t < d + 0.5) v += Math.sin(2 * Math.PI * (900 + d * 90) * (t - d) * (1 + (t - d) * 2)) * Math.exp(-(t - d) * 16) * 0.3;
                    break;
                case "organ":
                case "dread": {
                    int c = (int) (t / 6) % 4;
                    double q = t % 6, a = Math.min(1, q / 1.2) * Math.min(1, (6 - q) / 1.2);
                    for (double f : chords[c]) v += (Math.sin(2 * Math.PI * f * t) + 0.45 * Math.sin(4 * Math.PI * f * t + Math.sin(t * 5) * 0.4) + 0.2 * Math.sin(8 * Math.PI * f * t)) * a * 0.09;
                    if (name.equals("dread")) {
                        lp += (w - lp) * 0.02;
                        v = v * 1.2 + lp * 0.7;
                    } else { // a slow music box above
                        double q2 = t % 1.5;
                        double f = chords[c][(int) (t / 1.5) % 3] * 4;
                        v += Math.sin(2 * Math.PI * f * q2) * Math.exp(-q2 * 3) * 0.11;
                    }
                    break;
                }
                case "club": { // cold dance music for the dead: 120 beats a minute, eight bars
                    int bar = (int) (t / 2), s16 = (int) (t / 0.125);
                    double q = t % 0.5, h = (t + 0.25) % 0.5, c = (t + 0.5) % 1, b = t % 0.125, duck = Math.min(1, 0.25 + q * 2.4);
                    double root = new double[] { 41.2, 41.2, 32.7, 36.7 }[bar % 4];
                    v = bar == 7 && t % 2 > 1.5 ? 0 : Math.sin(2 * Math.PI * (45 * q + 8 * (1 - Math.exp(-q * 34)))) * Math.exp(-q * 7) * 0.95;
                    v += w * Math.exp(-h * 38) * 0.12 + w * Math.exp(-b * 90) * 0.04;
                    v += w * (Math.exp(-c * 17) + (c > 0.02 ? Math.exp(-(c - 0.02) * 24) * 0.6 : 0)) * 0.2;
                    double f = root * (s16 % 8 == 3 || s16 % 8 == 6 ? 2 : 1), open = 0.05 + 0.13 * Math.exp(-b * 18) + 0.05 * Math.sin(Math.PI * t / 16);
                    lp += ((s16 % 4 == 0 ? 0 : saw(t * f) + saw(t * f * 1.007)) * 0.6 - lp) * open;
                    lp2 += (lp - lp2) * 0.5;
                    v += lp2 * 1.1;
                    double pad = 0; // a minor choir that breathes with the drum
                    for (double k : bar % 4 == 2 ? new double[] { 4, 5, 6 } : bar % 4 == 3 ? new double[] { 4, 5, 6 } : new double[] { 4, 4.757, 5.993 }) pad += saw(t * root * k * 1.003) + saw(t * root * k * 0.997);
                    ph += (pad - ph) * 0.07;
                    v += ph * 0.045 * duck;
                    double tone = 0;
                    if (bar >= 4) {
                        int[] notes = { 0, 12, 7, 3, 0, 15, 12, 7 };
                        double p = 329.6 * Math.pow(2, notes[(s16 * 3) % 8] / 12.0);
                        if (s16 % 4 != 1) tone = (saw(t * p) * 0.35 + Math.sin(2 * Math.PI * p * t) * 0.6) * Math.exp(-b * 22) * 0.14;
                    }
                    int at = i % late.length;
                    late[at] = tone + late[at] * 0.45;
                    v = (v + late[at]) * 0.8;
                    break;
                }
                case "battle": {
                    double q = t % 1.2, a = q < 0.6 ? q : q < 0.9 ? q - 0.6 : q - 0.9;
                    v = Math.sin(2 * Math.PI * (52 * a + 5 * (1 - Math.exp(-a * 26)))) * Math.exp(-a * 8) * 0.85;
                    lp += (saw(t * (t % 2.4 < 1.2 ? 41.2 : 43.65)) + saw(t * 61.7) * 0.6 - lp) * 0.05;
                    v += lp * 0.55 + w * Math.exp(-(t % 0.3) * 60) * 0.05;
                    break;
                }
                case "thunder":
                    lp += (w - lp) * (0.012 + 0.16 * Math.exp(-t * 6));
                    v = lp * 7 * Math.exp(-t * 1.1) * Math.min(1, t * 30) * (0.7 + 0.3 * Math.sin(t * 17));
                    break;
                case "heli":
                    e = t * 11 % 1;
                    lp += (w - lp) * 0.09;
                    v = lp * 2.4 * Math.exp(-e * 4);
                    break;
                case "step":
                    lp += (w - lp) * 0.16;
                    v = lp * Math.exp(-t * 34) * 1.4;
                    break;
                case "whoosh":
                case "miss":
                    lp += (w - lp) * (0.1 + 0.4 * Math.sin(Math.min(1, t * 4) * Math.PI));
                    v = lp * Math.sin(Math.min(1, t / 0.3) * Math.PI) * 0.7;
                    break;
                case "hit":
                    lp += (w - lp) * 0.2;
                    v = Math.sin(2 * Math.PI * (70 * t + 3 * (1 - Math.exp(-t * 40)))) * Math.exp(-t * 14) * 0.9 + lp * Math.exp(-t * 26) * 1.6;
                    break;
                case "claw":
                    v = (w * 0.7 + saw(t * 1400 * (1 - t))) * Math.exp(-Math.pow((t - 0.08) * 16, 2)) * 0.4;
                    break;
                case "shoot":
                case "bang":
                    lp += (w - lp) * (0.7 * Math.exp(-t * 12) + 0.04);
                    v = lp * Math.exp(-t * 11) * 2.2;
                    break;
                case "dice":
                    for (int k = 0; k < 7; k++) {
                        double d = t - k * 0.085 - k * k * 0.006;
                        if (d > 0 && d < 0.05) v += (w * 0.5 + Math.sin(d * 2 * Math.PI * (1900 + k * 170))) * Math.exp(-d * 120) * 0.5;
                    }
                    break;
                case "beast":
                    ph += (62 + 38 * Math.exp(-t * 2) + 9 * Math.sin(t * 61)) / RATE;
                    lp += (saw(ph) + saw(ph * 1.51) * 0.7 + w * 0.8 - lp) * 0.22;
                    v = lp * Math.min(1, t * 9) * Math.exp(-t * 1.6) * 0.9;
                    break;
                case "disc":
                    v = (Math.sin(2 * Math.PI * (110 + 60 * t) * t) + Math.sin(2 * Math.PI * (165.5 + 80 * t) * t) + 0.5 * Math.sin(2 * Math.PI * 880 * t + Math.sin(t * 30) * 2)) * Math.sin(Math.min(1, t / 1.7) * Math.PI) * 0.24;
                    break;
                case "turn": // a bell
                    v = (Math.sin(2 * Math.PI * 196 * t) + 0.6 * Math.sin(2 * Math.PI * 466 * t) + 0.4 * Math.sin(2 * Math.PI * 1045 * t)) * Math.exp(-t * 2.6) * 0.3;
                    break;
                case "die":
                    lp += (w - lp) * 0.05;
                    v = Math.sin(2 * Math.PI * (120 * t - 26 * t * t)) * Math.exp(-t * 2.4) * 0.4 + lp * Math.exp(-t * 3);
                    break;
                case "door":
                    v = saw(t * (90 + 50 * Math.sin(t * 9))) * 0.12 * Math.exp(-t * 2) + (t > 0.62 ? w * Math.exp(-(t - 0.62) * 40) * 0.6 : 0);
                    break;
                case "fire":
                    lp += (w - lp) * 0.3;
                    v = lp * Math.exp(-t * 3) * (0.6 + 0.4 * r.nextDouble()) * 1.3;
                    break;
                case "clue":
                case "heal":
                    v = (Math.sin(2 * Math.PI * (t < 0.12 ? 587 : 880) * t)) * Math.exp(-t * 7) * 0.24;
                    break;
                case "click":
                    v = Math.sin(2 * Math.PI * 420 * t) * Math.exp(-t * 90) * 0.4;
                    break;
                case "trap":
                    v = (saw(t * 311) + saw(t * 467) + w) * Math.exp(-t * 13) * 0.35;
                    break;
                default:
                    v = Math.sin(2 * Math.PI * 220 * t) * Math.exp(-t * 12) * 0.3;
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
