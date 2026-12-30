package com.larper.wod.game;

import com.google.gson.JsonObject;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.PriorityQueue;

/** A location read from assets/wodtabletop/scenes/*.txt: geometry for the client, walkable grid for the server. */
public final class Scene {

    /** Solid block; walls are cut into short pieces so that the client can lower those in front of the camera. */
    public static final class Box {

        public String tex, door;
        public float x0, z0, x1, z1, y0, y1;
        public boolean wall;
    }

    public static final class Floor {

        public String tex;
        public float x0, z0, x1, z1, h0, h1;
        public boolean alongX;
    }

    public static final class Prop {

        public String type;
        public float x, y, z, rot, scale = 1;
        /** Taken from its place and thrown. */
        public boolean gone;
    }

    /** kind: obj, npc, door, trap, stash, exit. */
    public static final class Thing {

        public String kind, id, model, label;
        public float x, z, rot;
        public Box door;
    }

    public static final class Foe {

        public String group, type;
        public float x, z, rot, px, pz;
    }

    public static final class Zone {

        public String id;
        public float x0, z0, x1, z1;
    }

    /** half width, half depth, height; low things give cover, tall ones block the view. */
    private static final Map<String, float[]> SOLID = new HashMap<>();
    static {
        String t = "gutwall .75 .45 3,heart .6 .6 2,cyst .5 .5 1,facewall .7 .3 2,car .9 2.1 1.2,dumpster .9 .55 1.2,tree .3 .3 4,deadtree .3 .3 4,tomb .45 .2 .9,crypt 1.2 1.5 2.4,lamp .15 .15 .5,barstool .2 .2 .7,couch 1 .45 .9,table .6 .6 .8,"
            + "bigtable 2.2 1.3 .9,container 1.25 3 2.6,crate .55 .55 1,barrel .35 .35 1,wagon 1.4 7 3,bench .9 .3 .6,pillar .4 .4 4,bed .5 1 .8,cabinet .5 .3 2,server .45 .45 2,desk .9 .4 .9,vent .9 .9 1.3,"
            + "heli 1.2 3 2.4,pew 1.3 .3 .9,altar .9 .5 1.1,optable .5 1.1 .9,fence 1.5 .1 1.1,statue .5 .5 2.6,dj 1.2 .5 1.3,speaker .5 .4 1.8,monitor .4 .3 1.2,crane 1 1 6,hydrant .2 .2 .7,phonebooth .5 .5 2.2,rubble .8 .6 .7,shelf 1 .25 2,safe .4 .4 .9,filmcam .35 .5 1.3,softbox .3 .3 .8,sarcophagus .8 1.4 1.1,winerack 1 .3 2.2,"
            + "plant .3 .3 1.3,toilet .3 .35 .9,sink .4 .3 .9,stove .45 .4 1,fridge .45 .4 1.9,wardrobe .7 .35 2.1,vending .5 .4 1.9,piano .8 .4 1.2,tv .5 .3 1.1,gurney .45 1 .9,pallet .7 .6 .5,trash .5 .45 .6,locker .35 .3 1.9,generator .7 .5 1.1,boiler .6 .6 2.4,"
            + "mirror .4 .15 1.8,counter 1 .4 1.1,kiosk 1 .8 2.4,bike .8 .2 1,workbench .9 .45 1,tires .45 .45 .9,coffin .5 1 .8,cage .6 .6 2,cross .3 .2 2.2,drip .2 .2 1.8,washer .4 .4 1,mannequin .25 .25 1.7,fountain 1.6 1.6 1.2,hedge 1.2 .35 1.2,throne .7 .6 2.4,boat 1.6 4 1.6,stake .25 .25 3,spire .9 .9 6,chair .22 .22 .9,sedan .9 2.1 1.2,taxi .9 2.1 1.2,jeep .9 2.1 1.7,van 1 2.4 2.1,truck 1.2 3.5 2.9,bin .22 .22 .8,tipped .5 .45 .5";
        for (String s : t.split(",")) {
            String[] p = s.split(" ");
            SOLID.put(p[0], new float[] { Float.parseFloat(p[1]), Float.parseFloat(p[2]), Float.parseFloat(p[3]) });
        }
    }

    /** Half the width, half the depth, height; null for what one walks through. */
    public static float[] size(String type) {
        return SOLID.get(type);
    }

    /** How much a piece of furniture shrinks to fit a picture of the size of two. */
    public static float fits(String type) {
        float[] q = SOLID.get(type);
        return q == null ? 1.1F : Math.min(1.5F, 1.25F / Math.max(q[2] * 0.62F, Math.max(q[0], q[1])));
    }

    public static final float CELL = 0.5F;
    public final String name;
    public int w, d;
    public float spawnX, spawnZ;
    public boolean rain, indoor;
    public float[] fog = { 0.05F, 0.06F, 0.1F, 10, 26 }, ambient = { 0.3F, 0.32F, 0.42F }, moon = { 0.25F, 0.3F, 0.45F };
    public final List<Box> boxes = new ArrayList<>();
    public final List<Floor> floors = new ArrayList<>();
    public final List<Prop> props = new ArrayList<>();
    public final List<float[]> lights = new ArrayList<>();
    public final List<Thing> things = new ArrayList<>();
    public final List<Foe> foes = new ArrayList<>();
    public final List<Zone> zones = new ArrayList<>();
    /** Where people are who know nothing: how many, and the corners of the ground they keep to. */
    public final List<float[]> civs = new ArrayList<>();
    private float[] h;
    private byte[] solid;
    private int gw, gd;

    /** Other places where a thing may stand tonight, "alt id x z rot". The seed decides, the same on both sides. */
    private final java.util.Map<String, List<String[]>> alt = new java.util.HashMap<>();
    private final int seed;

    public Scene(String name, int seed) {
        this.name = name;
        this.seed = seed;
        int no = 0;
        String line = "";
        try (BufferedReader r = new BufferedReader(new InputStreamReader(Scene.class.getResourceAsStream("/assets/wodtabletop/scenes/" + name + ".txt"), StandardCharsets.UTF_8))) {
            while ((line = r.readLine()) != null) if (line.startsWith("alt ")) {
                String[] a = line.trim()
                    .split("\\s+");
                alt.computeIfAbsent(a[1], k -> new ArrayList<>())
                    .add(a);
            }
        } catch (Exception e) {
            throw new IllegalStateException("Scene " + name, e);
        }
        try (BufferedReader r = new BufferedReader(new InputStreamReader(Scene.class.getResourceAsStream("/assets/wodtabletop/scenes/" + name + ".txt"), StandardCharsets.UTF_8))) {
            while ((line = r.readLine()) != null) {
                no++;
                line = line.trim();
                if (!line.isEmpty() && line.charAt(0) != '#') parse(line);
            }
            hide();
            watch();
        } catch (Exception e) {
            throw new IllegalStateException("Scene " + name + ":" + no + " " + line, e);
        }
    }

    /** An eye under the ceiling that turns from side to side. */
    public static final class Cam {

        public float x, y, z, yaw, phase;
        /** What it sees now is the same on both sides: only the tick is needed. */
        public double turn(double t) {
            return yaw + Math.sin(t * 0.018 + phase) * SWING;
        }
    }

    public static final double EYE = 9, LENS = 24, SWING = 46;
    public final List<Cam> cams = new ArrayList<>();
    private int[] reach;
    private List<Integer> edges;

    public boolean films(Cam c, double t, double x, double z) {
        double d = Math.hypot(x - c.x, z - c.z), a = Math.toDegrees(Math.atan2(x - c.x, z - c.z)) - c.turn(t);
        return d < EYE && (d < 0.8 || Math.abs((a % 360 + 540) % 360 - 180) < LENS) && sees(c.x, c.z, x, z);
    }

    /** Where the wall is behind the back, in degrees to look away from it; NaN when there is none, or more than one. */
    private double back(float x, float z) {
        double at = Double.NaN;
        for (int k = 0; k < 4; k++) if (aim(x, z, x + Math.sin(k * Math.PI / 2) * 1.2, z + Math.cos(k * Math.PI / 2) * 1.2, 1.75, false) == 3) {
            if (!Double.isNaN(at)) return Double.NaN;
            at = k * 90 + 180;
        }
        return at;
    }

    /** The eyes of the guards and the one computer all of them write to. The seed decides, the same on both sides. */
    private void watch() {
        JsonObject o = Story.ROOT.getAsJsonObject("cams");
        if (o == null || !o.has(name) || edges == null || edges.isEmpty()) return;
        java.util.Random r = new java.util.Random(seed * 53L + name.hashCode());
        Thing pc = null;
        for (int i = 0; i < 700 && pc == null; i++) {
            int c = edges.get(r.nextInt(edges.size()));
            float x = (c % gw + 0.5F) * CELL, z = (c / gw + 0.5F) * CELL;
            String on = "";
            for (Floor f : floors) if (x > f.x0 && x < f.x1 && z > f.z0 && z < f.z1) on = f.tex;
            if (reach[c] < 30 || i < 500 && "asphalt sidewalk dirt grass water planks".contains(on)) continue;
            double a = back(x, z);
            boolean ok = !Double.isNaN(a);
            for (Thing t : things) ok &= Math.hypot(t.x - x, t.z - z) > 2;
            for (Foe f : foes) ok &= Math.hypot(f.x - x, f.z - z) > 2;
            if (!ok) continue;
            pc = new Thing();
            pc.kind = "obj";
            pc.id = "guardpc";
            pc.model = "monitor";
            pc.x = x;
            pc.z = z;
            pc.rot = (float) a;
            pc.label = "Компьютер охраны";
        }
        if (pc == null) return;
        things.add(pc);
        int n = o.get(name)
            .getAsInt();
        for (int i = 0; i < 900 && cams.size() < n; i++) {
            int c = edges.get(r.nextInt(edges.size()));
            float x = (c % gw + 0.5F) * CELL, z = (c / gw + 0.5F) * CELL;
            boolean ok = Math.hypot(x - spawnX, z - spawnZ) > 9;
            for (Cam q : cams) ok &= Math.hypot(q.x - x, q.z - z) > (i < 600 ? 15 : 9);
            double a = ok ? back(x, z) : Double.NaN;
            if (Double.isNaN(a)) continue;
            int open = 0;
            for (int k = -4; k <= 4; k++) if (stop(x, z, x + Math.sin(Math.toRadians(a + k * 15)) * 5, z + Math.cos(Math.toRadians(a + k * 15)) * 5) > 1) open++;
            if (open < (i < 600 ? 7 : 5)) continue;
            Cam q = new Cam();
            q.x = x;
            q.z = z;
            q.y = height(x, z) + 2.35F;
            q.yaw = (float) a;
            q.phase = r.nextFloat() * 6;
            cams.add(q);
        }
    }

    /**
     * Hiding places of the evening, found only by those who look: one near the ways, one farther off, one as far from the
     * entrance and behind as many doors as the place allows. The seed decides, the same on both sides.
     */
    private void hide() {
        JsonObject o = Story.ROOT.getAsJsonObject("caches");
        if (o == null || h == null || name.equals("hearth")) return;
        boolean[] door = new boolean[gw * gd];
        for (Box b : boxes) if (b.door != null) for (int z = 0; z < gd; z++) for (int x = 0; x < gw; x++) {
            float cx = (x + 0.5F) * CELL, cz = (z + 0.5F) * CELL;
            if (cx > b.x0 - 0.25F && cx < b.x1 + 0.25F && cz > b.z0 - 0.25F && cz < b.z1 + 0.25F) door[z * gw + x] = true;
        }
        int[] far = reach = new int[gw * gd];
        Arrays.fill(far, -1);
        java.util.PriorityQueue<int[]> q = new java.util.PriorityQueue<>((a, b) -> a[0] != b[0] ? Integer.compare(a[0], b[0]) : Integer.compare(a[1], b[1]));
        int s = cell(spawnX, spawnZ);
        if (s < 0) return;
        q.add(new int[] { 0, s });
        while (!q.isEmpty()) {
            int[] c = q.poll();
            if (far[c[1]] >= 0) continue;
            far[c[1]] = c[0];
            for (int k = 0; k < 4; k++) {
                int x = c[1] % gw + (k == 0 ? 1 : k == 1 ? -1 : 0), z = c[1] / gw + (k == 2 ? 1 : k == 3 ? -1 : 0), n = z * gw + x;
                if (x < 0 || z < 0 || x >= gw || z >= gd || far[n] >= 0 || Float.isNaN(h[n]) || solid[n] != 0 && !door[n] || Math.abs(h[n] - h[c[1]]) > 0.7F) continue;
                q.add(new int[] { c[0] + (door[n] ? 9 : 1), n });
            }
        }
        List<Integer> l = edges = new ArrayList<>();
        for (int z = 1; z < gd - 1; z++) for (int x = 1; x < gw - 1; x++) {
            int c = z * gw + x;
            if (far[c] < 8 || solid[c] != 0) continue;
            boolean wall = false, gate = false;
            for (int a = -1; a <= 1; a++) for (int b = -1; b <= 1; b++) {
                wall |= solid[c + a * gw + b] != 0 && !door[c + a * gw + b];
                gate |= door[c + a * gw + b];
            }
            boolean ok = wall && !gate;
            float px = (x + 0.5F) * CELL, pz = (z + 0.5F) * CELL;
            for (Thing t : things) ok &= Math.hypot(t.x - px, t.z - pz) > 2;
            if (ok) l.add(c);
        }
        l.sort((a, b) -> far[a] != far[b] ? Integer.compare(far[a], far[b]) : Integer.compare(a, b));
        java.util.Random r = new java.util.Random(seed * 131L + name.hashCode());
        double[][] part = { { 0.1, 0.45 }, { 0.45, 0.8 }, { 0.88, 1 } };
        for (int k = 0; k < 3; k++) for (int i = 0; i < 60 && !l.isEmpty(); i++) {
            int c = l.get((int) Math.min(l.size() - 1, l.size() * (part[k][0] + r.nextDouble() * (part[k][1] - part[k][0]))));
            float px = (c % gw + 0.5F) * CELL, pz = (c / gw + 0.5F) * CELL;
            boolean ok = true;
            for (Thing t : things) ok &= Math.hypot(t.x - px, t.z - pz) > 2;
            if (!ok) continue;
            Thing t = new Thing();
            t.kind = "cache";
            t.id = "c_" + name + "_" + (k + 1);
            t.model = "cache" + (k + 1);
            t.x = px;
            t.z = pz;
            t.rot = r.nextInt(4) * 90 + r.nextInt(9) - 4;
            t.label = o.getAsJsonArray("names")
                .get(k)
                .getAsString();
            things.add(t);
            break;
        }
        // the one who watches: far from the ways, his back to a wall, with room for a chair and a barrel
        JsonObject w = o.getAsJsonObject("barrel");
        if (w == null || !w.getAsJsonArray("places")
            .toString()
            .contains("\"" + name + "\"")) return;
        for (int i = 0; i < 400 && !l.isEmpty(); i++) {
            int c = l.get((int) Math.min(l.size() - 1, l.size() * (Math.max(0, 0.55 - i / 300D) + r.nextDouble() * 0.42)));
            float px = (c % gw + 0.5F) * CELL, pz = (c / gw + 0.5F) * CELL;
            boolean ok = true;
            for (Thing t : things) ok &= Math.hypot(t.x - px, t.z - pz) > (i < 200 ? 4 : 2.5);
            for (Foe f : foes) ok &= Math.hypot(f.x - px, f.z - pz) > (i < 200 ? 5 : 3);
            int free = 0;
            for (int k = 0; k < 12; k++) if (walkable(px + Math.cos(k * Math.PI / 6) * 1.1, pz + Math.sin(k * Math.PI / 6) * 1.1)) free++;
            if (!ok || free < (i < 200 ? 6 : 4)) continue;
            Thing t = new Thing();
            t.kind = "obj";
            t.id = "barrel_" + name;
            t.model = "watcher";
            t.x = px;
            t.z = pz;
            t.label = Story.str(w, "name");
            double best = -1;
            for (int k = 0; k < 12; k++) { // he looks into the open
                double n = 0;
                while (n < 5 && walkable(px + Math.sin(k * Math.PI / 6) * (n + 0.5), pz + Math.cos(k * Math.PI / 6) * (n + 0.5))) n += 0.5;
                if (n > best) {
                    best = n;
                    t.rot = k * 30;
                }
            }
            things.add(t);
            lights.add(new float[] { px, height(px, pz) + 1.5F, pz, 1.7F, 0.75F, 0.22F, 6, 1 });
            break;
        }
    }

    private static float f(String s) {
        return Float.parseFloat(s);
    }

    private void parse(String line) {
        String label = "";
        int bar = line.indexOf('|');
        if (bar >= 0) {
            label = line.substring(bar + 1).trim();
            line = line.substring(0, bar).trim();
        }
        String[] a = line.split("\\s+");
        switch (a[0]) {
            case "alt":
                break;
            case "ring": { // ring x z r nesw : round wall of flesh, open to the given sides
                float cx = f(a[1]), cz = f(a[2]), rr = f(a[3]);
                int n = Math.round(rr * 6.283F / 1.25F);
                for (int i = 0; i < n; i++) {
                    double t = i * Math.PI * 2 / n, sx = Math.sin(t), sz = Math.cos(t);
                    boolean gap = false;
                    for (char c : a[4].toCharArray()) gap |= c == 'n' && sz < 0 && Math.abs(sx * rr) < 1.9 || c == 's' && sz > 0 && Math.abs(sx * rr) < 1.9 || c == 'w' && sx < 0 && Math.abs(sz * rr) < 1.9 || c == 'e' && sx > 0 && Math.abs(sz * rr) < 1.9;
                    if (!gap) parse("prop gutwall " + (float) (cx + sx * rr) + " " + (float) (cz + sz * rr) + " " + (float) Math.toDegrees(t));
                }
                break;
            }
            case "gut": { // gut x0 z0 x1 z1 : straight passage of flesh around the line
                float x0 = f(a[1]), z0 = f(a[2]), x1 = f(a[3]), z1 = f(a[4]), len = (float) Math.hypot(x1 - x0, z1 - z0), ux = (x1 - x0) / len, uz = (z1 - z0) / len;
                int n = Math.max(1, Math.round(len / 1.25F));
                for (int i = 0; i <= n; i++) for (int s = -1; s <= 1; s += 2) parse("prop gutwall " + (x0 + ux * len * i / n + uz * 2.1F * s) + " " + (z0 + uz * len * i / n + ux * 2.1F * s) + " " + (Math.abs(ux) > 0.5F ? s * 90 - 90 : s * 90));
                break;
            }
            case "size":
                w = Integer.parseInt(a[1]);
                d = Integer.parseInt(a[2]);
                gw = (int) (w / CELL);
                gd = (int) (d / CELL);
                h = new float[gw * gd];
                Arrays.fill(h, Float.NaN);
                solid = new byte[gw * gd];
                break;
            case "spawn":
                spawnX = f(a[1]);
                spawnZ = f(a[2]);
                break;
            case "rain":
                rain = true;
                break;
            case "indoor":
                indoor = true;
                break;
            case "fog":
                for (int i = 0; i < 5; i++) fog[i] = f(a[i + 1]);
                break;
            case "ambient":
                for (int i = 0; i < 3; i++) ambient[i] = f(a[i + 1]);
                break;
            case "moon":
                for (int i = 0; i < 3; i++) moon[i] = f(a[i + 1]);
                break;
            case "deco":
            case "floor": // floor tex x0 z0 x1 z1 h
            case "ramp": { // ramp tex x0 z0 x1 z1 h0 h1 x|z
                Floor q = new Floor();
                q.tex = a[1];
                q.x0 = f(a[2]);
                q.z0 = f(a[3]);
                q.x1 = f(a[4]);
                q.z1 = f(a[5]);
                q.h0 = q.h1 = a.length > 6 ? f(a[6]) : 0;
                if (a.length > 8) {
                    q.h1 = f(a[7]);
                    q.alongX = a[8].equals("x");
                }
                floors.add(q);
                if (a[0].equals("deco")) break;
                for (int z = 0; z < gd; z++) for (int x = 0; x < gw; x++) {
                    float cx = (x + 0.5F) * CELL, cz = (z + 0.5F) * CELL;
                    if (cx < q.x0 || cx > q.x1 || cz < q.z0 || cz > q.z1) continue;
                    float t = q.alongX ? (cx - q.x0) / (q.x1 - q.x0) : (cz - q.z0) / (q.z1 - q.z0);
                    h[z * gw + x] = q.h0 + (q.h1 - q.h0) * t;
                }
                break;
            }
            case "wall": { // wall tex x0 z0 x1 z1 height [base]
                float x0 = Math.min(f(a[2]), f(a[4])), z0 = Math.min(f(a[3]), f(a[5])), x1 = Math.max(f(a[2]), f(a[4])), z1 = Math.max(f(a[3]), f(a[5]));
                float base = a.length > 7 ? f(a[7]) : 0, len = Math.max(x1 - x0, z1 - z0);
                boolean ax = x1 - x0 > z1 - z0;
                int n = Math.max(1, Math.round(len / 3));
                for (int i = 0; i < n; i++) {
                    float p = len * i / n, q = len * (i + 1) / n;
                    box(a[1], ax ? x0 + p : x0 - 0.15F, ax ? z0 - 0.15F : z0 + p, ax ? x0 + q : x0 + 0.15F, ax ? z0 + 0.15F : z0 + q, base, base + f(a[6])).wall = true;
                }
                break;
            }
            case "box": // box tex x0 z0 x1 z1 height [base]
                float b = a.length > 7 ? f(a[7]) : 0;
                box(a[1], f(a[2]), f(a[3]), f(a[4]), f(a[5]), b, b + f(a[6]));
                break;
            case "prop": { // prop type x z rot [scale] [y]
                Prop p = new Prop();
                p.type = a[1];
                p.x = f(a[2]);
                p.z = f(a[3]);
                p.rot = a.length > 4 ? f(a[4]) : 0;
                if (a.length > 5) p.scale = f(a[5]);
                p.y = a.length > 6 ? f(a[6]) : height(p.x, p.z);
                props.add(p);
                float[] s = SOLID.get(p.type);
                if (s != null) block(p.x, p.z, s[0] * p.scale, s[1] * p.scale, p.rot, s[2] * p.scale);
                break;
            }
            case "trees": { // trees count seed : scattered over free grass, the same on both sides
                java.util.Random r = new java.util.Random(Integer.parseInt(a[2]));
                for (int i = 0, n = Integer.parseInt(a[1]); i < 400 && n > 0; i++) {
                    float x = 1 + r.nextFloat() * (w - 2), z = 1 + r.nextFloat() * (d - 2);
                    String on = "";
                    for (Floor q : floors) if (x > q.x0 && x < q.x1 && z > q.z0 && z < q.z1) on = q.tex;
                    boolean ok = on.equals("grass") && Math.hypot(x - spawnX, z - spawnZ) > 5;
                    for (int c = 0; c < 9 && ok; c++) ok = walkable(x + c % 3 - 1, z + c / 3 - 1);
                    for (Thing t : things) ok &= Math.hypot(t.x - x, t.z - z) > 2.5;
                    for (Foe t : foes) ok &= Math.hypot(t.x - x, t.z - z) > 2;
                    for (Prop t : props) ok &= !t.type.equals("deadtree") || Math.hypot(t.x - x, t.z - z) > 2.4;
                    if (!ok) continue;
                    parse("prop deadtree " + x + " " + z + " " + r.nextInt(360) + " " + (0.8F + r.nextFloat() * 0.6F));
                    n--;
                    i = 0;
                }
                break;
            }
            case "light": { // light x y z r g b radius [flicker]
                float[] l = new float[8];
                for (int i = 0; i < 8 && i + 1 < a.length; i++) l[i] = f(a[i + 1]);
                lights.add(l);
                break;
            }
            case "obj": // obj id model x z rot | label
            case "npc":
            case "trap":
            case "stash":
            case "exit":
            case "door": { // door id tex x z x|z | label
                List<String[]> l = alt.get(a[1]);
                if (l != null) {
                    int k = new java.util.Random(seed * 31L + a[1].hashCode()).nextInt(l.size() + 1);
                    if (k > 0) {
                        String[] q = l.get(k - 1);
                        a = java.util.Arrays.copyOf(a, Math.max(a.length, 6));
                        a[3] = q[2];
                        a[4] = q[3];
                        a[5] = q.length > 4 ? q[4] : "0";
                    }
                }
                Thing t = new Thing();
                t.kind = a[0];
                t.id = a[1];
                t.model = a[2];
                t.x = f(a[3]);
                t.z = f(a[4]);
                t.label = label;
                if (a[0].equals("door")) {
                    boolean ax = a[5].equals("x");
                    float y = height(t.x, t.z);
                    t.door = box(a[2], t.x - (ax ? 0.75F : 0.1F), t.z - (ax ? 0.1F : 0.75F), t.x + (ax ? 0.75F : 0.1F), t.z + (ax ? 0.1F : 0.75F), y, y + 2.3F);
                    t.door.door = t.id;
                } else {
                    t.rot = a.length > 5 ? f(a[5]) : 0;
                    float[] s = SOLID.get(t.model);
                    if (s != null) block(t.x, t.z, s[0], s[1], t.rot, s[2]);
                }
                things.add(t);
                break;
            }
            case "foe": { // foe group type x z rot [px pz]
                Foe q = new Foe();
                q.group = a[1];
                q.type = a[2];
                q.x = q.px = f(a[3]);
                q.z = q.pz = f(a[4]);
                q.rot = f(a[5]);
                if (a.length > 7) {
                    q.px = f(a[6]);
                    q.pz = f(a[7]);
                }
                foes.add(q);
                break;
            }
            case "civs":
                civs.add(new float[] { f(a[1]), f(a[2]), f(a[3]), f(a[4]), f(a[5]) });
                break;
            case "zone": {
                Zone q = new Zone();
                q.id = a[1];
                q.x0 = f(a[2]);
                q.z0 = f(a[3]);
                q.x1 = f(a[4]);
                q.z1 = f(a[5]);
                zones.add(q);
                break;
            }
            default:
                throw new IllegalArgumentException(a[0]);
        }
    }

    private Box box(String tex, float x0, float z0, float x1, float z1, float y0, float y1) {
        Box b = new Box();
        b.tex = tex;
        b.x0 = x0;
        b.z0 = z0;
        b.x1 = x1;
        b.z1 = z1;
        b.y0 = y0;
        b.y1 = y1;
        boxes.add(b);
        shape((x0 + x1) / 2, (z0 + z1) / 2, (x1 - x0) / 2, (z1 - z0) / 2, 0, y0, y1).box = b;
        fill(b, (byte) (y1 - height((x0 + x1) / 2, (z0 + z1) / 2) > 1.4F ? 2 : 1));
        return b;
    }

    private void fill(Box b, byte v) {
        for (int z = Math.max(0, (int) (b.z0 / CELL) - 1); z < gd && z * CELL < b.z1 + 0.5F; z++) for (int x = Math.max(0, (int) (b.x0 / CELL) - 1); x < gw && x * CELL < b.x1 + 0.5F; x++) {
            float cx = (x + 0.5F) * CELL, cz = (z + 0.5F) * CELL;
            if (cx > b.x0 - 0.25F && cx < b.x1 + 0.25F && cz > b.z0 - 0.25F && cz < b.z1 + 0.25F) solid[z * gw + x] = v == 0 ? 0 : (byte) Math.max(v, solid[z * gw + x]);
        }
    }

    private void block(float x, float z, float hw, float hd, float rot, float height) {
        shape(x, z, hw, hd, rot, height(x, z), height(x, z) + height);
        double a = Math.toRadians(rot), c = Math.cos(a), s = Math.sin(a);
        double far = hw + hd + 1;
        for (int k = Math.max(0, (int) ((z - far) / CELL)); k < gd && k * CELL < z + far; k++) for (int i = Math.max(0, (int) ((x - far) / CELL)); i < gw && i * CELL < x + far; i++) {
            double dx = (i + 0.5) * CELL - x, dz = (k + 0.5) * CELL - z, u = dx * c - dz * s, v = dx * s + dz * c;
            if (Math.abs(u) < hw + 0.2 && Math.abs(v) < hd + 0.2) solid[k * gw + i] = (byte) Math.max(height > 1.4F ? 2 : 1, solid[k * gw + i]);
        }
    }

    public void open(String door) {
        parts = null;
        for (Box b : boxes) if (door.equals(b.door)) {
            fill(b, (byte) 0);
            for (Box q : boxes) if (q.wall && q.y0 < 1.4F && q.x1 > b.x0 - 1 && q.x0 < b.x1 + 1 && q.z1 > b.z0 - 1 && q.z0 < b.z1 + 1) for (int z = Math.max(0, (int) (Math.max(q.z0, b.z0 - 1) / CELL) - 1); z < gd && z * CELL < Math.min(q.z1, b.z1 + 1) + 0.5F; z++) for (int x = Math.max(0, (int) (Math.max(q.x0, b.x0 - 1) / CELL) - 1); x < gw && x * CELL < Math.min(q.x1, b.x1 + 1) + 0.5F; x++) { // the jambs stay
                float cx = (x + 0.5F) * CELL, cz = (z + 0.5F) * CELL;
                if (cx > q.x0 - 0.12F && cx < q.x1 + 0.12F && cz > q.z0 - 0.12F && cz < q.z1 + 0.12F && !(cx > b.x0 && cx < b.x1 && Math.abs(cz - (b.z0 + b.z1) / 2) < 0.6F || cz > b.z0 && cz < b.z1 && Math.abs(cx - (b.x0 + b.x1) / 2) < 0.6F)) solid[z * gw + x] = 2;
            }
            if (!shapes.removeIf(q -> q.box == b)) continue;
            // the leaf swings on its hinge and stays there: one shoots through the doorway, not through the leaf
            boolean ax = b.x1 - b.x0 > b.z1 - b.z0;
            float n = Math.max(b.x1 - b.x0, b.z1 - b.z0) / 2;
            shape(b.x0 + (ax ? 0.1F : -n), b.z0 + (ax ? -n : 0.1F), ax ? 0.06 : n, ax ? n : 0.06, 0, b.y0, b.y1).leaf = true;
        }
    }

    /** Furniture that has been taken away tonight, by its number in the list; the same on both sides. */
    public final List<Integer> taken = new ArrayList<>();

    /** Whether somebody who stands here can lay hands on it. */
    public boolean reach(int i, double x, double z) {
        if (i < 0 || i >= props.size()) return false;
        Prop p = props.get(i);
        float[] q = SOLID.get(p.type);
        return !p.gone && Math.abs(p.y - height(p.x, p.z)) < 0.3F && Math.hypot(p.x - x, p.z - z) < 1.7 + (q == null ? 0.2 : Math.max(q[0], q[1]) * p.scale);
    }

    /** Lifts a piece of furniture out of the place: what it covered is free ground again. */
    public void take(int i) {
        if (i < 0 || i >= props.size() || props.get(i).gone) return;
        Prop p = props.get(i);
        p.gone = true;
        taken.add(i);
        parts = null;
        float[] q = SOLID.get(p.type);
        if (q == null) return;
        Shape me = null;
        for (Shape t : shapes) if (t.box == null && !t.leaf && t.x == p.x && t.z == p.z && t.hw == q[0] * p.scale) me = t;
        if (me == null) return;
        shapes.remove(me);
        double far = me.hw + me.hd + 1;
        for (int z = Math.max(0, (int) ((p.z - far) / CELL)); z < gd && z * CELL < p.z + far; z++) for (int x = Math.max(0, (int) ((p.x - far) / CELL)); x < gw && x * CELL < p.x + far; x++) {
            double cx = (x + 0.5) * CELL, cz = (z + 0.5) * CELL;
            if (!me.fills(cx, cz)) continue;
            boolean held = false;
            for (Shape t : shapes) held |= t.fills(cx, cz);
            if (!held) solid[z * gw + x] = 0;
        }
    }

    public Thing thing(String id) {
        for (Thing t : things) if (t.id.equals(id)) return t;
        return null;
    }

    private int cell(double x, double z) {
        int a = (int) Math.floor(x / CELL), b = (int) Math.floor(z / CELL);
        return a < 0 || b < 0 || a >= gw || b >= gd ? -1 : b * gw + a;
    }

    public float height(double x, double z) {
        int c = h == null ? -1 : cell(x, z);
        return c < 0 || Float.isNaN(h[c]) ? 0 : h[c];
    }

    /** Height for drawing: smooth on ramps. */
    public float smooth(double x, double z) {
        for (int i = floors.size() - 1; i >= 0; i--) {
            Floor q = floors.get(i);
            if (x >= q.x0 && x <= q.x1 && z >= q.z0 && z <= q.z1) return (float) (q.h0 + (q.h1 - q.h0) * (q.alongX ? (x - q.x0) / (q.x1 - q.x0) : (z - q.z0) / (q.z1 - q.z0)));
        }
        return 0;
    }

    /** Marks what can be seen from here: free ground, and the walls and things that stand next to it. fresh gets the new squares. */
    void chart(java.util.BitSet seen, double x, double z, double r, List<Integer> fresh) {
        List<Integer> l = new ArrayList<>();
        for (int b = Math.max(0, (int) (z - r)); b < d && b <= z + r; b++) for (int a = Math.max(0, (int) (x - r)); a < w && a <= x + r; a++) {
            double m = Math.hypot(a + 0.5 - x, b + 0.5 - z);
            if (m > r || seen.get(b * w + a) && m > 2) continue;
            if (m < 1.5 || clear(x, z, a + 0.5, b + 0.5)) l.add(b * w + a);
        }
        for (int i : l) for (int k = 0; k < 9; k++) {
            int a = i % w + k % 3 - 1, b = i / w + k / 3 - 1;
            if (a < 0 || b < 0 || a >= w || b >= d || k != 4 && walkable(a + 0.5, b + 0.5) || seen.get(b * w + a)) continue;
            seen.set(b * w + a);
            fresh.add(b * w + a);
        }
    }

    /** A quick look over the walking grid, for the map only. */
    private boolean clear(double x0, double z0, double x1, double z1) {
        int n = (int) Math.ceil(Math.hypot(x1 - x0, z1 - z0) / 0.4);
        for (int i = 1; i <= n; i++) {
            int c = cell(x0 + (x1 - x0) * i / n, z0 + (z1 - z0) * i / n);
            if (c < 0 || solid[c] == 2) return false;
        }
        return true;
    }

    public boolean walkable(double x, double z) {
        int c = cell(x, z);
        return c >= 0 && solid[c] == 0 && !Float.isNaN(h[c]);
    }

    /** Something waist high next to the point. */
    public boolean cover(double x, double z) {
        for (int a = -2; a <= 2; a++) for (int b = -2; b <= 2; b++) {
            int c = cell(x + a * CELL, z + b * CELL);
            if (c >= 0 && solid[c] != 0) return true;
        }
        return false;
    }

    /** What stops a bullet: an exact block, not the coarse walking grid. */
    private static final class Shape {

        float x, z, hw, hd, y0, y1;
        double c, s;
        Box box;
        boolean leaf;

        boolean holds(double px, double pz) {
            double dx = px - x, dz = pz - z;
            return Math.abs(dx * c - dz * s) < hw + 0.05 && Math.abs(dx * s + dz * c) < hd + 0.05;
        }

        /** The cells of the walking grid it takes, by the same rule as fill() and block(). */
        boolean fills(double px, double pz) {
            if (box != null) return px > box.x0 - 0.25F && px < box.x1 + 0.25F && pz > box.z0 - 0.25F && pz < box.z1 + 0.25F;
            double dx = px - x, dz = pz - z;
            return !leaf && Math.abs(dx * c - dz * s) < hw + 0.2 && Math.abs(dx * s + dz * c) < hd + 0.2;
        }

        /** A thin wall with the two on its different sides, however tightly one of them is pressed to it. */
        boolean parts(double ax, double az, double bx, double bz) {
            return box != null && Math.min(hw, hd) < 0.2F && (hw < hd ? (ax - x) * (bx - x) : (az - z) * (bz - z)) < 0;
        }

        /** Where along the ray (0..1) it goes in, 2 = past it. */
        double hit(double ax, double ay, double az, double bx, double by, double bz) {
            double px = (ax - x) * c - (az - z) * s, pz = (ax - x) * s + (az - z) * c, qx = (bx - x) * c - (bz - z) * s, qz = (bx - x) * s + (bz - z) * c;
            double[] at = { 0, 1 };
            return slab(at, px, qx, -hw, hw) && slab(at, pz, qz, -hd, hd) && slab(at, ay, by, y0, y1) ? at[0] : 2;
        }

        private static boolean slab(double[] at, double p, double q, double lo, double hi) {
            double d = q - p;
            if (Math.abs(d) < 1e-9) return p > lo && p < hi;
            double a = (lo - p) / d, b = (hi - p) / d;
            at[0] = Math.max(at[0], Math.min(a, b));
            at[1] = Math.min(at[1], Math.max(a, b));
            return at[0] < at[1];
        }
    }

    private final List<Shape> shapes = new ArrayList<>();

    private Shape shape(double x, double z, double hw, double hd, double rot, double y0, double y1) {
        Shape q = new Shape();
        q.x = (float) x;
        q.z = (float) z;
        q.hw = (float) hw;
        q.hd = (float) hd;
        q.c = Math.cos(Math.toRadians(rot));
        q.s = Math.sin(Math.toRadians(rot));
        q.y0 = (float) y0;
        q.y1 = (float) y1;
        shapes.add(q);
        return q;
    }

    /** Everything that may stand between two points; what one of them stands or sits in does not count. */
    private List<Shape> between(double x0, double z0, double x1, double z1, boolean leaves) {
        List<Shape> l = new ArrayList<>();
        double dx = x1 - x0, dz = z1 - z0, n = Math.max(1e-9, dx * dx + dz * dz);
        for (Shape q : shapes) {
            if (q.leaf && !leaves) continue;
            double t = Math.max(0, Math.min(1, ((q.x - x0) * dx + (q.z - z0) * dz) / n)), ex = x0 + dx * t - q.x, ez = z0 + dz * t - q.z, r = q.hw + q.hd + 0.4;
            if (ex * ex + ez * ez > r * r || (q.holds(x0, z0) || q.holds(x1, z1)) && !q.parts(x0, z0, x1, z1)) continue;
            l.add(q);
        }
        return l;
    }

    private double ray(List<Shape> l, double x0, double y0, double z0, double x1, double y1, double z1) {
        double t = 2;
        for (Shape q : l) t = Math.min(t, q.hit(x0, y0, z0, x1, y1, z1));
        double n = Math.hypot(x1 - x0, z1 - z0);
        for (double k = 0.25; k < n - 0.2 && k / n < t; k += 0.25) if (height(x0 + (x1 - x0) * k / n, z0 + (z1 - z0) * k / n) > y0 + (y1 - y0) * k / n) return k / n; // the edge of a storey
        return t;
    }

    /** How tall somebody is, for those who shoot. */
    public static double tall(String model) {
        return model.equals("rat") ? 0.5 : model.equals("dog") || model.equals("wolf") ? 0.95 : 1.75;
    }

    /**
     * How well one is hidden from the other: 0 in the open, 1 half, 2 almost whole, 3 cannot be hit at all. Four rays from
     * the eyes: to the head, to both shoulders and to the belt. He who has crouched behind something is hidden better.
     */
    public int aim(double x0, double z0, double x1, double z1, double tall, boolean low) {
        List<Shape> l = between(x0, z0, x1, z1, true);
        int c = shade(l, x0, z0, x1, z1, tall);
        return low && c < 3 ? Math.max(c, Math.min(2, shade(l, x0, z0, x1, z1, tall * 0.6))) : c;
    }

    private int shade(List<Shape> l, double x0, double z0, double x1, double z1, double tall) {
        double n = Math.max(1e-6, Math.hypot(x1 - x0, z1 - z0)), ux = (z1 - z0) / n * 0.22, uz = -(x1 - x0) / n * 0.22, y0 = height(x0, z0) + 1.5, y1 = height(x1, z1);
        int seen = 0;
        for (int k = 0; k < 4; k++) {
            int e = k == 1 ? 1 : k == 2 ? -1 : 0;
            if (ray(l, x0, y0, z0, x1 + ux * e, y1 + tall * (k == 0 ? 0.92 : k < 3 ? 0.68 : 0.4), z1 + uz * e) > 1) seen++;
        }
        return seen == 4 ? 0 : seen > 1 ? 1 : seen > 0 ? 2 : 3;
    }

    public boolean sees(double x0, double z0, double x1, double z1) {
        return aim(x0, z0, x1, z1, 1.75, false) < 3;
    }

    /** For the line on the screen: where a shot at the chest is stopped, 0..1, or 2. */
    public double stop(double x0, double z0, double x1, double z1) {
        return ray(between(x0, z0, x1, z1, true), x0, height(x0, z0) + 1.5, z0, x1, height(x1, z1) + 1.2, z1);
    }

    /** The way of somebody no door can hold. */
    public static final class Trail {

        /** Which of the goals is the nearest one, how far, and the first shut door on the way there. */
        public int goal;
        public float length;
        public String door;
    }

    /** The shortest way on foot, straight through shut doors, to the nearest of the goals; null when none can be reached. */
    public Trail trail(double x0, double z0, List<double[]> goals) {
        int from = cell(x0, z0), n = gw * gd;
        if (from < 0) return null;
        String[] shut = new String[n];
        for (Shape q : shapes) if (q.box != null && q.box.door != null) for (int z = Math.max(0, (int) (q.box.z0 / CELL) - 1); z < gd && z * CELL < q.box.z1 + 0.5F; z++) for (int x = Math.max(0, (int) (q.box.x0 / CELL) - 1); x < gw && x * CELL < q.box.x1 + 0.5F; x++) {
            float cx = (x + 0.5F) * CELL, cz = (z + 0.5F) * CELL;
            if (cx > q.box.x0 - 0.25F && cx < q.box.x1 + 0.25F && cz > q.box.z0 - 0.25F && cz < q.box.z1 + 0.25F) shut[z * gw + x] = q.box.door;
        }
        float[] g = new float[n];
        int[] prev = new int[n];
        Arrays.fill(g, 1e9F);
        g[from] = 0;
        prev[from] = -1;
        PriorityQueue<float[]> q = new PriorityQueue<>((a, b) -> Float.compare(a[0], b[0]));
        q.add(new float[] { 0, from });
        while (!q.isEmpty()) {
            float[] top = q.poll();
            int c = (int) top[1], cx = c % gw, cz = c / gw;
            if (top[0] > g[c]) continue;
            double px = c == from ? x0 : (cx + 0.5) * CELL, pz = c == from ? z0 : (cz + 0.5) * CELL;
            for (int i = 0; i < goals.size(); i++) {
                double[] t = goals.get(i);
                if (Math.hypot(t[0] - px, t[1] - pz) > 1.6 || solid[c] != 0 && c != from || !open(px, pz, t[0], t[1])) continue;
                Trail r = new Trail();
                r.goal = i;
                r.length = g[c];
                for (int k = c; k >= 0; k = prev[k]) if (solid[k] != 0 && shut[k] != null) r.door = shut[k];
                return r;
            }
            for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) {
                int nx = cx + dx, nz = cz + dz;
                if (dx == 0 && dz == 0 || nx < 0 || nz < 0 || nx >= gw || nz >= gd) continue;
                int e = nz * gw + nx;
                if (solid[e] != 0 && shut[e] == null || Float.isNaN(h[e]) || Math.abs(h[e] - (Float.isNaN(h[c]) ? h[e] : h[c])) > 0.7F) continue;
                if (dx != 0 && dz != 0 && (solid[cz * gw + nx] != 0 || solid[nz * gw + cx] != 0)) continue;
                float v = g[c] + (dx != 0 && dz != 0 ? 0.7072F : 0.5F) + (solid[e] != 0 ? 1 : 0);
                if (v >= g[e] - 1e-4F) continue;
                g[e] = v;
                prev[e] = c;
                q.add(new float[] { v, e });
            }
        }
        return null;
    }

    /** Whether a hand can reach: no wall and no closed door between the two, however near they are. */
    public boolean open(double x0, double z0, double x1, double z1) {
        double a = height(x0, z0) + 1.45, b = height(x1, z1) + 1.45;
        for (Shape q : between(x0, z0, x1, z1, false)) if (q.hit(x0, a, z0, x1, b, z1) <= 1) return false;
        return true;
    }

    private boolean straight(double x0, double z0, double x1, double z1) {
        double l = Math.hypot(x1 - x0, z1 - z0);
        float last = height(x0, z0);
        for (double t = 0; t <= l; t += 0.2) {
            double x = x0 + (x1 - x0) * t / Math.max(l, 1e-6), z = z0 + (z1 - z0) * t / Math.max(l, 1e-6);
            if (!walkable(x, z) || Math.abs(height(x, z) - last) > 0.7F) return false;
            last = height(x, z);
        }
        return true;
    }

    /** Which cells hang together while the doors are as they are; 0 = nobody stands there. Made anew after a door has opened. */
    private int[] parts;

    private boolean pass(int c, int cx, int cz, int dx, int dz) {
        int nx = cx + dx, nz = cz + dz;
        if (dx == 0 && dz == 0 || nx < 0 || nz < 0 || nx >= gw || nz >= gd) return false;
        int e = nz * gw + nx;
        if (solid[e] != 0 || Float.isNaN(h[e]) || Math.abs(h[e] - (Float.isNaN(h[c]) ? h[e] : h[c])) > 0.7F) return false;
        return dx == 0 || dz == 0 || solid[cz * gw + nx] == 0 && solid[nz * gw + cx] == 0;
    }

    private int[] parts() {
        if (parts != null) return parts;
        int[] p = new int[gw * gd], todo = new int[gw * gd];
        int id = 0;
        for (int i = 0; i < p.length; i++) if (p[i] == 0 && solid[i] == 0 && !Float.isNaN(h[i])) {
            int n = 0;
            p[todo[n++] = i] = ++id;
            while (n > 0) {
                int c = todo[--n], cx = c % gw, cz = c / gw;
                for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) if (pass(c, cx, cz, dx, dz) && p[c + dz * gw + dx] == 0) p[todo[n++] = c + dz * gw + dx] = id;
            }
        }
        return parts = p;
    }

    /** The cell nearest to a point among those one can walk to; -1 = one stands where nobody can, and has to look for a way out. */
    private int near(int from, double x, double z) {
        int[] p = parts();
        if (p[from] == 0) return -1;
        int cx = (int) Math.floor(x / CELL), cz = (int) Math.floor(z / CELL), best = from;
        double far = 1e18;
        for (int r = 0; r <= gw + gd && (r - 1) * CELL * ((r - 1) * CELL) <= far; r++) for (int b = Math.max(0, cz - r); b <= Math.min(gd - 1, cz + r); b++) for (int a = cx - r; a <= cx + r; a += Math.abs(b - cz) == r ? 1 : Math.max(1, 2 * r)) {
            if (a < 0 || a >= gw || p[b * gw + a] != p[from]) continue;
            double dx = (a + 0.5) * CELL - x, dz = (b + 0.5) * CELL - z;
            if (dx * dx + dz * dz < far) {
                far = dx * dx + dz * dz;
                best = b * gw + a;
            }
        }
        return best;
    }

    /** Way points from one place to another, or as near to it as one can get; empty = already there. */
    public List<float[]> path(double x0, double z0, double x1, double z1) {
        List<float[]> out = new ArrayList<>();
        int from = cell(x0, z0);
        if (from < 0) return out;
        int n = gw * gd, best = from, goal = near(from, x1, z1);
        if (goal == from) return out;
        double ax = goal < 0 ? x1 : (goal % gw + 0.5) * CELL, az = goal < 0 ? z1 : (goal / gw + 0.5) * CELL;
        float[] g = new float[n];
        int[] prev = new int[n];
        Arrays.fill(g, 1e9F);
        PriorityQueue<float[]> q = new PriorityQueue<>((a, b) -> Float.compare(a[0], b[0]));
        g[from] = 0;
        prev[from] = -1;
        q.add(new float[] { 0, from });
        float bestD = 1e9F;
        while (!q.isEmpty()) {
            float[] top = q.poll();
            int c = (int) top[1], cx = c % gw, cz = c / gw;
            float left = (float) Math.hypot((cx + 0.5) * CELL - ax, (cz + 0.5) * CELL - az);
            if (top[0] > g[c] + left + 0.01F) continue;
            if (left < bestD) {
                bestD = left;
                best = c;
                if (left < (goal < 0 ? 0.36F : 0.01F)) break;
            }
            for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) {
                if (!pass(c, cx, cz, dx, dz)) continue;
                int nx = cx + dx, nz = cz + dz, e = nz * gw + nx;
                float v = g[c] + (dx != 0 && dz != 0 ? 0.7072F : 0.5F);
                if (v >= g[e] - 1e-4F) continue;
                g[e] = v;
                prev[e] = c;
                q.add(new float[] { v + (float) Math.hypot((nx + 0.5) * CELL - ax, (nz + 0.5) * CELL - az), e });
            }
        }
        for (int c = best; c >= 0 && c != from; c = prev[c]) out.add(0, new float[] { (c % gw + 0.5F) * CELL, (c / gw + 0.5F) * CELL });
        List<float[]> s = new ArrayList<>();
        double px = x0, pz = z0;
        for (int i = 0; i < out.size();) {
            int k = i;
            for (int j = out.size() - 1; j > i; j--) if (straight(px, pz, out.get(j)[0], out.get(j)[1])) {
                k = j;
                break;
            }
            s.add(out.get(k));
            px = out.get(k)[0];
            pz = out.get(k)[1];
            i = k + 1;
        }
        return s;
    }
}
