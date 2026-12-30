package com.larper.wod.client;

import static com.larper.wod.client.Gfx.*;
import static com.larper.wod.client.WodClient.*;
import static org.lwjgl.opengl.GL11.*;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import com.larper.wod.game.Scene;

/** Everything beyond the edge of a place: the sky, the city or the forest around, a few late people and cars. */
final class Sky {

    private static final class Block {

        float x, z, r;
        int list;
        boolean lit;
    }

    private static final class Soul {

        Puppet p;
        float at, speed, off;
        boolean car;
        /** Where it is now, for the light before it. */
        float x, z, turn;
        boolean near;
    }

    private static final List<Block> BLOCKS = new ArrayList<>();
    private static final List<Soul> SOULS = new ArrayList<>();
    private static int ground, dome, vault;
    private static String style = "";
    private static Scene scene;
    private static float base;

    static String style(String name) {
        switch (name) {
            case "forest":
                return "forest";
            case "clinic":
                return "port";
            case "metro":
            case "crypt":
                return "under";
            case "aurora":
                return "forest";
            case "womb":
                return "womb";
            case "hearth":
                return "nowhere";
            case "bridge":
                return "port";
            case "roof":
                return "roof";
            default:
                return "city";
        }
    }

    static void load(Scene s) {
        Light.forget();
        Light.paint(s);
        if (vault != 0) glDeleteLists(vault, 1);
        vault = 0;
        for (Block b : BLOCKS) glDeleteLists(b.list, 1);
        if (ground != 0) glDeleteLists(ground, 1);
        if (dome != 0) glDeleteLists(dome, 1);
        ground = dome = 0;
        BLOCKS.clear();
        SOULS.clear();
        scene = s;
        if (s.name.equals("elysium")) return;
        style = style(s.name);
        base = style.equals("roof") ? -34 : style.equals("nowhere") ? -0.16F : s.name.equals("bridge") ? -7.06F : -0.03F;
        for (String t : "stone wood asphalt sidewalk grass water gut flesh concrete city roof white bark fur metal cloth".split(" ")) tex(t); // painted outside of the lists
        Random r = new Random(s.name.hashCode());
        ground = glGenLists(1);
        glNewList(ground, GL_COMPILE);
        ground();
        glEndList();
        if (Gfx.rich) { // the painted sky in place of a coloured one
            vault = glGenLists(1);
            glNewList(vault, GL_COMPILE);
            glBegin(GL_QUADS);
            for (int k = -6; k < 6; k++) for (int i = 0; i < 24; i++) for (float[] q : new float[][] { at(i * 15, k * 15, 100), at(i * 15 + 15, k * 15, 100), at(i * 15 + 15, k * 15 + 15, 100), at(i * 15, k * 15 + 15, 100) }) glVertex3f(q[0], q[1], q[2]);
            glEnd();
            glEndList();
        }
        dome = glGenLists(1);
        glNewList(dome, GL_COMPILE);
        dome(r);
        glEndList();
        switch (style) {
            case "forest":
                forest(r);
                break;
            case "womb":
                for (int i = 0; i < 90; i++) {
                    float[] p = around(r, 2, 34);
                    float h = 4 + r.nextFloat() * 9, w = 0.8F + r.nextFloat() * 1.6F, lean = r.nextFloat() * 4 - 2;
                    boolean bone = r.nextInt(3) == 0;
                    block(p[0], p[1], 2, false, () -> {
                        tex(bone ? "bone" : "flesh");
                        color(bone ? 0xd8c8a8 : 0x9a5450);
                        limb(-0.2F, w, w, h * 0.5F, w * 0.6F, w * 0.6F, lean * 0.5F, 0);
                        glPushMatrix();
                        glTranslatef(lean * 0.5F, h * 0.5F, 0);
                        limb(0, w * 0.6F, w * 0.6F, h * 0.5F, w * 0.12F, w * 0.12F, lean, 0);
                        glPopMatrix();
                    });
                }
                break;
            case "nowhere": // rocks that hang where nothing holds them, and what is as high as a tower and stands in the oil
                for (int i = 0; i < 46; i++) {
                    float[] p = around(r, 5, 60);
                    boolean up = i % 3 > 0;
                    float w = up ? 1.5F + r.nextFloat() * 4 : 0.8F + r.nextFloat() * 1.4F, y = up ? 3 + r.nextFloat() * 15 : -1, turn = r.nextInt(360), lean = r.nextFloat() * 5 - 2.5F, h = 12 + r.nextFloat() * 16;
                    boolean chain = up && r.nextBoolean();
                    block(p[0], p[1], 5, false, () -> {
                        glRotatef(turn, 0, 1, 0);
                        tex("stone");
                        if (!up) {
                            color(0x20261c);
                            limb(0, w * 2.2F, w * 1.7F, h * 0.55F, w, w * 0.9F, lean, 0);
                            glPushMatrix();
                            glTranslatef(lean, h * 0.55F, 0);
                            limb(0, w, w * 0.9F, h * 0.45F, 0.1F, 0.1F, -lean * 1.7F, 1);
                            glPopMatrix();
                            return;
                        }
                        color(0x2c3426);
                        limb(y, w * 0.2F, w * 0.2F, y + w * 0.7F, w * 1.5F, w * 1.2F, 0, 0);
                        limb(y + w * 0.7F, w * 1.5F, w * 1.2F, y + w * 0.95F, w * 1.1F, w * 0.9F, 0, 0);
                        color(0x040604); // the oil runs off them for ever
                        tex("white");
                        for (int k = 0; k < 3; k++) box(w * (k - 1) * 0.35F, base, -0.05F, w * (k - 1) * 0.35F + 0.07F + k * 0.03F, y + w * 0.5F, 0.05F);
                        if (chain) {
                            color(0x181c14);
                            box(-0.06F, y + w * 0.9F, -0.06F, 0.06F, y + 40, 0.06F);
                        }
                    });
                }
                break;
            case "under":
                for (float x = -36; x < s.w + 36; x += 8) for (float z = -36; z < s.d + 36; z += 8) {
                    if (x > -3 && x < s.w + 3 && z > -3 && z < s.d + 3) continue;
                    block(x, z, 1, false, () -> {
                        tex("concrete");
                        color(0x808880);
                        box(-0.6F, 0, -0.6F, 0.6F, 7, 0.6F);
                        box(-1, 6.4F, -1, 1, 7, 1);
                    });
                }
                break;
            default:
                city(r);
        }
        // the road around the place: cars on it, people on its pavement
        if (style.equals("city") || style.equals("port") || style.equals("roof")) {
            int cars = style.equals("roof") ? 10 : 7;
            String[] kinds = { "sedan", "taxi", "truck", "jeep", "sedan", "van", "taxi" };
            for (int i = 0; i < cars; i++) soul(true, i / (float) cars * loop(5) + r.nextFloat() * 9, (i % 2 == 0 ? 1 : -1) * (5 + r.nextFloat() * 4), i % 2 == 0 ? 6.4F : 3.6F, kinds[(i + r.nextInt(3)) % 7]);
            if (!style.equals("roof")) for (int i = 0; i < 9; i++) soul(false, r.nextFloat() * loop(1), (i % 2 == 0 ? 1 : -1) * (0.9F + r.nextFloat() * 0.5F), 1, "civ" + (1 + r.nextInt(16)));
        }
        if (style.equals("forest")) for (int i = 0; i < 3; i++) soul(false, r.nextFloat() * loop(7), 0.8F, 7, "deer");
        if (style.equals("under")) soul(true, 0, 17, 0, "train");
    }

    private static void soul(boolean car, float at, float speed, float off, String model) {
        Soul q = new Soul();
        q.car = car;
        q.at = at;
        q.speed = speed;
        q.off = off;
        q.p = new Puppet();
        q.p.model = model;
        q.p.id = 9000 + SOULS.size();
        q.p.fresh = false;
        SOULS.add(q);
    }

    private static void block(float x, float z, float r, boolean lit, Runnable draw) {
        Block b = new Block();
        b.x = x;
        b.z = z;
        b.r = r;
        b.lit = lit;
        b.list = glGenLists(1);
        glNewList(b.list, GL_COMPILE);
        draw.run();
        glEndList();
        BLOCKS.add(b);
    }

    /** A random point outside of the place, not farther than "far" from its edge. */
    private static float[] around(Random r, float near, float far) {
        for (;;) {
            float x = -far + r.nextFloat() * (scene.w + far * 2), z = -far + r.nextFloat() * (scene.d + far * 2);
            if (x < -near || x > scene.w + near || z < -near || z > scene.d + near) return new float[] { x, z };
        }
    }

    private static void plane(String tex, int color, float x0, float z0, float x1, float z1, float y) {
        tex(tex);
        color(color);
        glBegin(GL_QUADS);
        flat(x0, z0, x1, z1, y, y, false, true);
        glEnd();
    }

    /** The ground goes on where the map ends, and lies under the holes of the map itself. */
    private static String s() {
        return style;
    }

    private static void ground() {
        float w = scene.w, d = scene.d, f = 72;
        if (s().equals("nowhere") || scene.name.equals("bridge")) { // oil, or the river far below, to the very edge
            int oil = s().equals("nowhere") ? 0x0c120a : 0x8090a0;
            plane("water", oil, -f, -f, w + f, d + f, base);
            return;
        }
        String t = style.equals("forest") ? "grass" : style.equals("womb") ? "gut" : style.equals("under") ? "concrete" : "asphalt";
        int c = style.equals("under") ? 0x4a5048 : style.equals("forest") ? 0xb0b8b0 : 0xffffff;
        plane(t, c, -f, -f, w + f, 0, base);
        plane(t, c, -f, d, w + f, d + f, base);
        plane(t, c, -f, 0, 0, d, base);
        plane(t, c, w, 0, w + f, d, base);
        if (style.equals("roof")) {
            tex("city");
            color(0xffffff);
            facade(true, w / 2F, d / 2F, base, -0.05F);
            return;
        }
        for (int z = 0; z < d; z++) { // holes between the floors, joined in rows
            int from = -1;
            for (int x = 0; x <= w; x++) {
                boolean hole = x < w;
                if (hole) for (Scene.Floor q : scene.floors) if (x + 0.5F > q.x0 && x + 0.5F < q.x1 && z + 0.5F > q.z0 && z + 0.5F < q.z1) hole = false;
                if (hole && from < 0) from = x;
                if (!hole && from >= 0) {
                    plane(t, c, from, z, x, z + 1, base);
                    from = -1;
                }
            }
        }
        if (style.equals("city") || style.equals("port")) {
            ring("sidewalk", 0xffffff, 0, 2, 0.02F);
            ring("white", 0x8a8460, 4.94F, 5.06F, 0.01F);
            ring("sidewalk", 0xffffff, 8, 10, 0.02F);
        }
        if (style.equals("port")) plane("water", 0xffffff, w + 10, -f, w + f, d + f, 0.03F);
    }

    private static void ring(String t, int c, float a, float b, float y) {
        float w = scene.w, d = scene.d;
        plane(t, c, -b, -b, w + b, -a, y);
        plane(t, c, -b, d + a, w + b, d + b, y);
        plane(t, c, -b, -a, -a, d + a, y);
        plane(t, c, w + a, -a, w + b, d + a, y);
    }

    /** Walls with windows around a point; the texture has eight windows, one for every two and a half metres. */
    private static void facade(boolean corner, float w, float d, float y0, float y1) {
        float x0 = corner ? 0 : -w, z0 = corner ? 0 : -d, x1 = x0 + w * 2, z1 = z0 + d * 2;
        float[][] c = { { x0, z1 }, { x1, z1 }, { x1, z0 }, { x0, z0 } };
        glBegin(GL_QUADS);
        for (int i = 0; i < 4; i++) {
            float[] a = c[i], b = c[(i + 1) % 4];
            float l = Math.max(1, Math.round((Math.abs(a[0] - b[0]) + Math.abs(a[1] - b[1])) / 2.5F)) / 8F, h = Math.max(1, Math.round((y1 - y0) / 3F)) / 8F, s = i * 0.375F;
            quad(new float[] { a[0], y0, a[1] }, new float[] { b[0], y0, b[1] }, new float[] { b[0], y1, b[1] }, new float[] { a[0], y1, a[1] }, s, h, s + l, 0);
        }
        glEnd();
    }

    private static void city(Random r) {
        float w = scene.w, d = scene.d, step = 17;
        boolean roof = style.equals("roof");
        for (float x = -76; x < w + 76; x += step) for (float z = -76; z < d + 76; z += step) {
            float hw = 4.6F + r.nextFloat() * 1.8F, hd = 4.6F + r.nextFloat() * 1.8F, away = Math.max(Math.max(-x, x - w), Math.max(-z, z - d));
            if (away < 11 + 6.5F || r.nextInt(9) == 0) continue;
            if (style.equals("port") && x > w + 2) continue;
            float h = roof ? 14 + r.nextFloat() * 24 : 6 + r.nextFloat() * 9 + Math.max(0, away - 24) * r.nextFloat() * 0.5F;
            int c = new int[] { 0xffffff, 0xd8c8c0, 0xc0ccdc, 0xe0d8c0 }[r.nextInt(4)];
            boolean tank = r.nextInt(3) == 0;
            float tx = r.nextFloat() * 4 - 2;
            block(x, z, Math.max(hw, hd), true, () -> {
                tex("city");
                color(c);
                facade(false, hw, hd, base, base + h);
                tex("roof");
                color(0x707078);
                glBegin(GL_QUADS);
                flat(-hw, -hd, hw, hd, base + h, base + h, false, true);
                glEnd();
                if (tank) {
                    tex("metal");
                    color(0x6a6058);
                    glPushMatrix();
                    glTranslatef(tx, 0, 0);
                    tube(7, 1.1F, 1.1F, base + h, base + h + 2.2F);
                    glPopMatrix();
                }
            });
        }
        if (style.equals("port")) for (int i = 0; i < 5; i++) { // cranes over the black water and ships behind them
            float z = -14 + i * 18, x = w + 13;
            block(x, z, 2, false, () -> {
                tex("metal");
                color(0xa87830);
                for (int k = 0; k < 4; k++) box(k % 2 * 4 - 2.2F, 0, k / 2 * 5 - 2.7F, k % 2 * 4 - 1.8F, 11, k / 2 * 5 - 2.3F);
                box(-9, 11, -0.6F, 12, 12, 0.6F);
                box(-1.4F, 12, -1.2F, 1.4F, 14.5F, 1.2F);
            });
            if (i % 2 == 0) block(w + 34, z + 6, 6, true, () -> {
                tex("metal");
                color(0x503028);
                box(-3.4F, 0, -15, 3.4F, 3.4F, 15);
                tex("city");
                color(0xffffff);
                facade(false, 2.4F, 3, 3.4F, 9);
            });
        }
    }

    private static void forest(Random r) {
        for (int i = 0; i < 230; i++) {
            float[] p = around(r, 1.2F, i < 110 ? 14 : 46);
            float h = 5 + r.nextFloat() * 6, w = h * (0.2F + r.nextFloat() * 0.08F);
            int c = new int[] { 0x2c4438, 0x344e3c, 0x283c38 }[r.nextInt(3)];
            block(p[0], p[1], 1, false, () -> {
                tex("bark");
                color(0x5a4c40);
                tube(5, 0.22F, 0.12F, -0.1F, h * 0.5F);
                tex("fur");
                color(c);
                for (int k = 0; k < 3; k++) tube(6, w * (1 - k * 0.27F), 0.02F, h * (0.18F + k * 0.24F), h * (0.52F + k * 0.24F));
            });
        }
    }

    private static int mix(float[] c, float k, float add) {
        int v = 0;
        for (int i = 0; i < 3; i++) v = v << 8 | (int) Math.max(0, Math.min(255, (c[i] * k + add) * 255));
        return v;
    }

    private static void dome(Random r) {
        float[] f = scene.fog;
        boolean open = !style.equals("under") && !style.equals("womb");
        tex("white");
        if (vault == 0) glBegin(GL_QUADS);
        float[] el = { -90, -4, 3, 10, 22, 45, 90 };
        int[] col = { mix(f, 1, 0), mix(f, 1, 0), mix(f, 1.7F, 0.05F), mix(f, 1.35F, 0.03F), mix(f, 0.9F, 0.02F), mix(f, 0.6F, 0.01F), mix(f, 0.4F, 0) };
        for (int k = 0; k < (vault == 0 ? 6 : 0); k++) for (int i = 0; i < 24; i++) {
            float[][] q = { at(i * 15, el[k], 100), at(i * 15 + 15, el[k], 100), at(i * 15 + 15, el[k + 1], 100), at(i * 15, el[k + 1], 100) };
            glNormal3f(0, 1, 0);
            for (int v = 0; v < 4; v++) {
                color(open ? col[v < 2 ? k : k + 1] : mix(f, k < 2 ? 1 : 0.6F, 0));
                glTexCoord2f(0, 0);
                glVertex3f(q[v][0], q[v][1], q[v][2]);
            }
        }
        if (vault == 0) glEnd();
        if (!open) return;
        if (style.equals("nowhere")) { // no moon and no stars: a bog instead of the sky, and it turns
            for (int i = 0; i < 70; i++) {
                float a = r.nextFloat() * 360, e = 6 + r.nextFloat() * 70, w = 16 + r.nextFloat() * 30, k = 1.5F + r.nextFloat() * 1.6F;
                glBegin(GL_QUADS);
                color(i % 6 == 0 ? mix(f, 0.35F, 0) : mix(f, k, 0.01F));
                for (float[] q : new float[][] { at(a, e, 95), at(a + w, e + 5, 95), at(a + w * 0.8F, e + 7.5F, 95), at(a + w * 0.15F, e + 3.4F, 95) }) {
                    glTexCoord2f(0, 0);
                    glVertex3f(q[0], q[1], q[2]);
                }
                glEnd();
            }
            spot(180, 34, 13, mix(f, 0.12F, 0), 18, 94); // a hole where something else would hang
            spot(180, 34, 14.6F, mix(f, 3.4F, 0.03F), 18, 94.5F);
            return;
        }
        for (int i = 0; i < (vault == 0 ? 170 : 0); i++) {
            float a = r.nextFloat() * 360, e = 8 + r.nextFloat() * 75, s = 0.1F + r.nextFloat() * 0.16F;
            spot(a, e, s, new int[] { 0xb8c4e0, 0x8088a0, 0xe0d0b0 }[r.nextInt(3)], 4, 98);
        }
        if (vault == 0) {
            spot(205, 24, 5.4F, 0xe8e4d0, 14, 97); // the moon and its seas
            spot(203.8F, 25, 1.1F, 0xc4c0b0, 7, 96.5F);
            spot(206.4F, 23, 0.8F, 0xc8c4b4, 7, 96.5F);
        }
        for (int i = 0; i < (vault == 0 ? 26 : 0); i++) { // ragged clouds
            float a = r.nextFloat() * 360, e = 9 + r.nextFloat() * 26, w = 9 + r.nextFloat() * 14;
            glBegin(GL_QUADS);
            color(mix(f, 1.25F, 0.03F + r.nextFloat() * 0.02F));
            for (float[] q : new float[][] { at(a, e, 95), at(a + w, e + 0.5F, 95), at(a + w * 0.8F, e + 1.6F, 95), at(a + w * 0.2F, e + 2.2F, 95) }) {
                glTexCoord2f(0, 0);
                glVertex3f(q[0], q[1], q[2]);
            }
            glEnd();
        }
        boolean trees = style.equals("forest"); // the farthest line: roofs or tops of the trees
        tex(trees ? "white" : "city");
        glBegin(GL_QUADS);
        for (float a = 0; a < 360;) {
            float w = trees ? 1.6F : 2.5F + r.nextFloat() * 4, h = trees ? 3 + r.nextFloat() * 3.4F : 3 + r.nextFloat() * 9;
            float[] p = at(a, -4, 92), q = at(a + w, -4, 92), u = at(a + w * (trees ? 0.55F : 1), h, 92), v = at(a + w * (trees ? 0.45F : 0), h, 92);
            color(trees ? mix(f, 0.55F, 0) : 0x9098a8);
            float t = Math.round(w * 1.6F) / 8F, o = r.nextInt(8) / 8F;
            quad(p, q, u, v, o, Math.round(h + 4) / 8F, o + t, 0);
            a += w * (trees ? 0.6F : 1);
        }
        glEnd();
    }

    private static float[] at(float a, float e, float r) {
        double y = Math.toRadians(a), p = Math.toRadians(e);
        return new float[] { (float) (Math.sin(y) * Math.cos(p) * r), (float) (Math.sin(p) * r), (float) (Math.cos(y) * Math.cos(p) * r) };
    }

    private static void spot(float a, float e, float s, int c, int n, float far) {
        color(c);
        glBegin(GL_TRIANGLE_FAN);
        glTexCoord2f(0, 0);
        float k = 57.3F / far;
        for (int i = 0; i < n; i++) {
            float[] q = at(a + (float) Math.sin(i * Math.PI * 2 / n) * s * k / (float) Math.cos(Math.toRadians(e)), e + (float) Math.cos(i * Math.PI * 2 / n) * s * k, far);
            glVertex3f(q[0], q[1], q[2]);
        }
        glEnd();
    }

    /** Length of the way around the place at a distance from its edge. */
    private static float loop(float off) {
        return 2 * (scene.w + scene.d) + 8 * off;
    }

    private static float[] onLoop(float s, float off) {
        float w = scene.w + 2 * off, d = scene.d + 2 * off, l = 2 * (w + d);
        s = (s % l + l) % l;
        if (s < w) return new float[] { s - off, -off };
        if ((s -= w) < d) return new float[] { w - off, s - off };
        if ((s -= d) < w) return new float[] { w - off - s, d - off };
        return new float[] { -off, d - off - (s - w) };
    }

    /** Headlights of those who drive by. */
    static void beams(double fx, double fz, double far) {
        if (ground == 0) return;
        for (Soul s : SOULS) if (s.car && s.near && Math.hypot(s.x - fx, s.z - fz) < far) {
            boolean big = s.p.model.equals("truck") || s.p.model.equals("van");
            Glow.headlights(s.x + Math.sin(s.turn) * (big ? 3 : 2.1), base + 0.75, s.z + Math.cos(s.turn) * (big ? 3 : 2.1), s.turn, big ? 0.8 : 0.61, 1);
        }
    }

    static void draw(double ex, double ey, double ez, double fx, double fz, double cx, double cz, float fogEnd) {
        if (ground == 0) return;
        float[] f = scene.fog;
        uni("emit", 1);
        uni("fogv", 0, 1, 0, 0);
        glDepthMask(false);
        glPushMatrix();
        glTranslatef((float) ex, (float) ey, (float) ez);
        if (vault != 0) {
            uni("vault", 1);
            tex("white");
            glCallList(vault);
            uni("vault", 0);
        }
        glCallList(dome);
        glPopMatrix();
        glDepthMask(true);
        boolean roof = style.equals("roof");
        uni("fogv", fogEnd * 0.8F, roof ? 95 : fogEnd + 34, 0, roof ? 0.85F : 1);
        uni("emit", roof ? 0.3F : 0);
        glCallList(ground);
        float[] am = scene.ambient;
        for (Block b : BLOCKS) {
            double mx = b.x - fx, mz = b.z - fz, along = mx * cx + mz * cz, side = Math.abs(mx * cz - mz * cx);
            if (Math.hypot(mx, mz) > fogEnd + 36 + b.r && !roof) continue;
            if (!roof && along > 1 && side < b.r + 5 + along * 0.55) continue; // would stand between the eye and the players
            uni("emit", b.lit ? 0.5F : 0);
            glPushMatrix();
            glTranslatef(b.x, 0, b.z);
            glCallList(b.list);
            glPopMatrix();
        }
        uni("emit", 0);
        uni("amb", am[0] * 1.3F + 0.1F, am[1] * 1.3F + 0.1F, am[2] * 1.3F + 0.1F);
        for (Soul s : SOULS) {
            float at = s.at + now * s.speed;
            s.near = false;
            if (s.p.model.equals("train")) {
                float x = at % 260 - 90;
                for (int i = 0; i < 4; i++) {
                    glPushMatrix();
                    glTranslatef(x - i * 14, 0, -9);
                    glRotatef(90, 0, 1, 0);
                    Models.prop("wagon", 0, false);
                    uni("emit", 1);
                    tex("white");
                    color(0xe8c070);
                    box(-1.16F, 1.45F, -6.4F, 1.16F, 2.2F, 6.4F);
                    uni("emit", 0);
                    glPopMatrix();
                }
                continue;
            }
            float[] a = onLoop(at - 1.6F, s.off), b = onLoop(at + 1.6F, s.off);
            float x = (a[0] + b[0]) / 2, z = (a[1] + b[1]) / 2, dir = Math.signum(s.speed);
            if (Math.hypot(x - fx, z - fz) > fogEnd + 36 && !roof) continue;
            glPushMatrix();
            glTranslatef(x, base, z);
            glRotatef((float) Math.toDegrees(Math.atan2((b[0] - a[0]) * dir, (b[1] - a[1]) * dir)), 0, 1, 0);
            if (s.car) {
                s.near = true;
                s.x = x;
                s.z = z;
                s.turn = (float) Math.atan2((b[0] - a[0]) * dir, (b[1] - a[1]) * dir);
                int no = s.p.id % Street.KINDS;
                Models.prop(s.p.model, no, false);
                uni("emit", 1);
                Models.prop(s.p.model, no, true);
                Models.part("lit." + s.p.model, () -> Street.lit(s.p.model));
                uni("emit", 0);
            } else {
                s.p.moving = 0.75F;
                s.p.step = now * Math.abs(s.speed) * 2.7F + s.at;
                Models.draw(s.p, now);
            }
            glPopMatrix();
        }
        uni("amb", am[0], am[1], am[2]);
    }
}
