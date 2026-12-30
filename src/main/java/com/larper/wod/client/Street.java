package com.larper.wod.client;

import static com.larper.wod.client.Gfx.*;
import static com.larper.wod.client.Models.b;
import static org.lwjgl.opengl.GL11.*;

import java.util.Random;

/** What stands and lies in the streets: cars of all kinds, windows with somebody behind them, rubbish, puddles, grass in the cracks. */
final class Street {

    /** These differ from one another; the number of the thing in its place decides how. */
    static final int KINDS = 8;
    private static final String VARIED = " sedan jeep van truck pane panelit litter mud tuft puddle tipped bin ";
    /** The one that only the party has. */
    static final int RED = 0x7a1218;
    private static final int[] PAINT = { 0x4a5c74, 0xc4c4c0, 0x3a3a42, 0x56705a, 0x948a78, 0x4a68a4, 0xe8e4d8, 0x6e7a4c }, VANS = { 0xe0dcd0, 0x4a5a74, 0xb8a268, 0x6a8474 }, LOADS = { 0x6c849c, 0xa8906c, 0x80807c, 0x5c7460 };

    private Street() {}

    static boolean varied(String type) {
        return VARIED.contains(" " + type + " ");
    }

    static boolean car(String type) {
        return " car sedan taxi jeep van truck ".contains(" " + type + " ");
    }

    private static void wheel(double x, double z, float r, float w) {
        for (int s = -1; s <= 1; s += 2) {
            glPushMatrix();
            glTranslatef((float) (s * x), r, (float) z);
            glRotatef(-s * 90, 0, 0, 1);
            tex("leather");
            color(0x16161a);
            tube(12, r, r, -w, 0);
            tex("metal");
            color(0x9a9aa2);
            tube(8, r * 0.58F, r * 0.45F, 0, 0.025F);
            glPopMatrix();
        }
    }

    /** A block whose upper side is smaller and stands farther back or in front. */
    private static void slope(String tex, int c, double y0, double w0, double z0, double z1, double y1, double w1, double u0, double u1) {
        tex(tex);
        color(c);
        float[][] a = { { (float) -w0 / 2, (float) y0, (float) z1 }, { (float) w0 / 2, (float) y0, (float) z1 }, { (float) w0 / 2, (float) y0, (float) z0 }, { (float) -w0 / 2, (float) y0, (float) z0 } };
        float[][] q = { { (float) -w1 / 2, (float) y1, (float) u1 }, { (float) w1 / 2, (float) y1, (float) u1 }, { (float) w1 / 2, (float) y1, (float) u0 }, { (float) -w1 / 2, (float) y1, (float) u0 } };
        glBegin(GL_QUADS);
        for (int i = 0; i < 4; i++) quad(a[i], a[(i + 1) % 4], q[(i + 1) % 4], q[i], 0, 1, 1, 0);
        quad(q[0], q[1], q[2], q[3], 0, 1, 1, 0);
        glEnd();
    }

    /** Lamps that are out, bumpers, plates, mirrors: the same on all. */
    private static void fittings(double w, double front, double back, double y) {
        b("metal", 0x8a8a92, 0, y - 0.18, front + 0.02, w, 0.13, 0.1);
        b("metal", 0x8a8a92, 0, y - 0.18, back - 0.02, w, 0.13, 0.1);
        for (int s = -1; s <= 1; s += 2) {
            b("white", 0xb8bcc0, s * (w / 2 - 0.24), y + 0.03, front + 0.01, 0.34, 0.15, 0.05);
            b("white", 0x601014, s * (w / 2 - 0.2), y + 0.05, back - 0.01, 0.28, 0.14, 0.05);
        }
        b("white", 0xd8d8d0, 0, y - 0.15, front + 0.08, 0.44, 0.1, 0.02);
        b("white", 0xd8d8d0, 0, y - 0.15, back - 0.08, 0.44, 0.1, 0.02);
    }

    private static void sedan(int c, boolean cab) {
        int glass = 0x18222c;
        slope("cloth", c, 0.26, 1.62, -2.04, 2.04, 0.52, 1.76, -2.08, 2.08);
        slope("cloth", c, 0.52, 1.76, -2.08, 2.08, 0.84, 1.62, -2.02, 1.98);
        slope("white", glass, 0.84, 1.56, -1.5, 0.92, 1.27, 1.26, -1.02, 0.28);
        slope("cloth", c, 1.27, 1.27, -1.04, 0.3, 1.34, 1.16, -0.94, 0.2);
        for (int s = -1; s <= 1; s += 2) {
            b("cloth", c, s * 0.71, 0.84, -0.3, 0.05, 0.44, 0.09);
            b("cloth", c, s * 0.93, 0.86, 0.62, 0.2, 0.12, 0.1);
            b("white", 0x101014, s * 0.885, 0.6, 0.35, 0.012, 0.03, 0.16);
            b("white", 0x101014, s * 0.885, 0.6, -0.75, 0.012, 0.03, 0.16);
        }
        b("white", 0x141418, 0, 0.54, 2.06, 0.8, 0.16, 0.05);
        fittings(1.7, 2.06, -2.06, 0.6);
        wheel(0.86, 1.28, 0.33F, 0.22F);
        wheel(0.86, -1.3, 0.33F, 0.22F);
        if (!cab) return;
        for (int s = -1; s <= 1; s += 2) for (int i = 0; i < 12; i++) b("white", i % 2 == 0 ? 0x101010 : 0xf0ecd8, s * 0.875, 0.66, -1.32 + i * 0.24, 0.02, 0.1, 0.24);
        b("white", 0x201c10, 0, 1.34, -0.35, 0.72, 0.05, 0.3);
    }

    private static void jeep(int c) {
        slope("cloth", c, 0.42, 1.68, -2, 2, 1.06, 1.72, -2.02, 1.98);
        slope("white", 0x18222c, 1.06, 1.62, -1.94, 0.86, 1.62, 1.44, -1.8, 0.44);
        slope("cloth", c, 1.62, 1.48, -1.84, 0.48, 1.72, 1.4, -1.76, 0.38);
        for (int s = -1; s <= 1; s += 2) {
            for (double z : new double[] { -1.05, -0.12 }) b("cloth", c, s * 0.77, 1.06, z, 0.07, 0.57, 0.1);
            b("metal", 0x24242a, s * 0.9, 0.42, 0, 0.12, 0.08, 2.1);
            b("cloth", c, s * 0.94, 1.1, 0.72, 0.2, 0.18, 0.1);
            b("metal", 0x303038, s * 0.62, 1.75, -0.7, 0.05, 0.05, 1.7);
        }
        for (int i = 0; i < 6; i++) b("white", 0x101014, -0.38 + i * 0.15, 0.66, 1.99, 0.07, 0.3, 0.05);
        b("metal", 0x303038, 0, 0.44, 2.16, 1.3, 0.12, 0.12);
        fittings(1.72, 2.02, -2.02, 0.78);
        wheel(0.88, 1.26, 0.42F, 0.28F);
        wheel(0.88, -1.28, 0.42F, 0.28F);
        glPushMatrix(); // the spare one on the back
        glTranslatef(0, 0.98F, -2.04F);
        glRotatef(-90, 1, 0, 0);
        tex("leather");
        color(0x16161a);
        tube(12, 0.36F, 0.36F, 0, 0.18F);
        glPopMatrix();
    }

    private static void van(int c, int n) {
        slope("cloth", c, 0.34, 1.84, -2.35, 2.35, 1.05, 1.9, -2.38, 2.38);
        slope("cloth", c, 1.05, 1.9, -2.38, 1.9, 2.05, 1.76, -2.34, 1.05);
        slope("white", 0x18222c, 1.12, 1.76, 1.2, 1.9, 1.9, 1.62, 1, 1.2);
        for (int s = -1; s <= 1; s += 2) {
            b("white", 0x18222c, s * 0.905, 1.12, 1.02, 0.05, 0.5, 0.62);
            b("white", 0x101014, s * 0.945, 0.98, -0.6, 0.02, 0.03, 1.9);
            b("cloth", c, s * 1.02, 1.12, 1.62, 0.2, 0.3, 0.1);
            if (n % 2 == 0) b("white", new int[] { 0x8a2020, 0x2a5a8a, 0x3a7a4a, 0x8a6a20 }[n / 2 % 4], s * 0.95, 0.72, -0.6, 0.02, 0.16, 3.2);
        }
        b("white", 0x101014, 0, 0.5, -2.39, 0.03, 1.5, 0.03);
        b("white", 0x18222c, 0, 1.3, -2.38, 1.4, 0.5, 0.04);
        fittings(1.84, 2.38, -2.38, 0.66);
        wheel(0.95, 1.5, 0.36F, 0.24F);
        wheel(0.95, -1.5, 0.36F, 0.24F);
    }

    private static void truck(int c, int n) {
        b("metal", 0x2a2a30, 0, 0.5, -0.4, 1.1, 0.22, 6.2);
        slope("cloth", c, 0.45, 2.2, 1.85, 3.45, 1.35, 2.24, 1.8, 3.5);
        slope("cloth", c, 1.35, 2.24, 1.8, 3.5, 2.45, 2.1, 1.85, 3.1);
        slope("white", 0x18222c, 1.42, 1.98, 3, 3.5, 2.22, 1.86, 2.9, 3.22);
        for (int s = -1; s <= 1; s += 2) {
            b("white", 0x18222c, s * 1.09, 1.45, 2.65, 0.07, 0.6, 0.7);
            b("metal", 0x303038, s * 1.24, 1.4, 3.25, 0.16, 0.5, 0.08);
            b("metal", 0x3a3a40, s * 1.02, 0.4, 0.1, 0.14, 0.3, 1.3);
        }
        int load = LOADS[n % 4];
        if (n % 3 == 1) { // open boards with sacks under a sheet
            b("planks", 0xa09080, 0, 0.74, -1, 2.3, 0.12, 4.9);
            for (int s = -1; s <= 1; s += 2) b("planks", 0xb0a090, s * 1.12, 0.84, -1, 0.07, 0.62, 4.9);
            b("planks", 0xb0a090, 0, 0.84, -3.42, 2.3, 0.62, 0.07);
            b("planks", 0xb0a090, 0, 0.84, 1.42, 2.3, 0.62, 0.07);
            slope("cloth", load, 0.86, 2.1, -3.2, 0.9, 1.75, 1.2, -2.7, 0.3);
        } else {
            b("cloth", load, 0, 0.74, -1, 2.34, 2.1, 4.9);
            for (int s = -1; s <= 1; s += 2) b("white", n % 2 == 0 ? 0xc8b060 : 0xa8a8a0, s * 1.175, 1.6, -1, 0.02, 0.24, 4.2);
            b("white", 0x18181c, 0, 0.9, -3.46, 0.04, 1.8, 0.03);
        }
        b("white", 0x141418, 0, 0.72, 3.5, 1.5, 0.4, 0.05);
        fittings(2.2, 3.5, -3.42, 0.66);
        wheel(1.14, 2.55, 0.48F, 0.3F);
        wheel(1.14, -1.7, 0.48F, 0.42F);
        wheel(1.14, -2.72, 0.48F, 0.42F);
    }

    /** Head and tail lights that burn, for those on the way. */
    static void lit(String type) {
        double f = type.equals("truck") ? 3.54 : type.equals("van") ? 2.42 : 2.08, w = type.equals("truck") ? 0.86 : type.equals("van") ? 0.68 : 0.61, y = type.equals("jeep") ? 0.8 : type.equals("van") || type.equals("truck") ? 0.69 : 0.62;
        for (int s = -1; s <= 1; s += 2) {
            b("white", 0xfff2cc, s * w, y, f, 0.36, 0.17, 0.05);
            b("white", 0xe01818, s * w, y + 0.02, -f, 0.3, 0.15, 0.05);
        }
    }

    static boolean build(String type, int n, Random r, boolean glow) {
        if (glow) {
            if (type.equals("taxi")) {
                b("white", 0xffd040, 0, 1.39, -0.35, 0.66, 0.2, 0.22);
                b("white", 0x201808, 0, 1.44, -0.235, 0.46, 0.09, 0.012);
                b("white", 0x201808, 0, 1.44, -0.465, 0.46, 0.09, 0.012);
                return true;
            }
            if (type.equals("panelit")) {
                tex("pane:" + (n + 1));
                color(0xffffff);
                glBegin(GL_QUADS);
                quad(new float[] { -0.55F, 0, 0.03F }, new float[] { 0.55F, 0, 0.03F }, new float[] { 0.55F, 1.35F, 0.03F }, new float[] { -0.55F, 1.35F, 0.03F }, 0, 1, 1, 0);
                glEnd();
                return true;
            }
            if (type.equals("car")) {
                lit("sedan");
                return true;
            }
            return false;
        }
        switch (type) {
            case "car":
                sedan(RED, false);
                return true;
            case "sedan":
                sedan(PAINT[n], false);
                return true;
            case "taxi":
                sedan(0xd89c18, true);
                return true;
            case "jeep":
                jeep(PAINT[(n * 3 + 2) % 8]);
                return true;
            case "van":
                van(VANS[n % 4], n);
                return true;
            case "truck":
                truck(PAINT[(n * 5 + 4) % 8], n);
                return true;
            case "pane":
            case "panelit":
                if (type.equals("pane")) {
                    tex("pane:0" + n % 4);
                    color(0xffffff);
                    glBegin(GL_QUADS);
                    quad(new float[] { -0.55F, 0, 0.03F }, new float[] { 0.55F, 0, 0.03F }, new float[] { 0.55F, 1.35F, 0.03F }, new float[] { -0.55F, 1.35F, 0.03F }, 0, 1, 1, 0);
                    glEnd();
                }
                for (int s = -1; s <= 1; s += 2) b("wood", 0x8a8078, s * 0.6, -0.04, 0.02, 0.1, 1.43, 0.1);
                b("wood", 0x8a8078, 0, 1.35, 0.02, 1.3, 0.09, 0.1);
                b("stone", 0x8a8884, 0, -0.12, 0.08, 1.4, 0.1, 0.26);
                b("wood", 0x8a8078, 0, 0, 0.03, 0.05, 1.35, 0.05);
                b("wood", 0x8a8078, 0, 0.86, 0.03, 1.1, 0.05, 0.05);
                return true;
            case "bin":
                Models.t("metal", new int[] { 0x4a5a4c, 0x50505a, 0x5a4a3c }[n % 3], 0, 0, 9, 0.2, 0.25, 0.05, 0.78);
                Models.t("metal", 0x24242a, 0, 0, 9, 0.27, 0.27, 0.72, 0.8);
                b("white", 0xb8b4a4, 0.05, 0.78, 0.02, 0.2, 0.09, 0.13);
                b("cloth", 0x3a3a44, -0.08, 0.76, -0.04, 0.18, 0.13, 0.2);
                return true;
            case "tipped": // the wind, or somebody who was looking for something
                glPushMatrix();
                glTranslatef(-0.34F, 0.27F, 0);
                glRotatef(-84, 0, 0, 1);
                Models.t("metal", n % 2 == 0 ? 0x5a6a5c : 0x5a5a64, 0, 0, 10, 0.23, 0.28, -0.42, 0.42);
                Models.t("white", 0x0c0c0e, 0, 0, 10, 0.24, 0.24, 0.41, 0.425);
                glPopMatrix();
                rubbish(r, 13, 0.25, 0.75);
                glPushMatrix();
                glTranslatef(0.42F, 0, 0.3F);
                bag(0x24242a, 0.7F);
                glPopMatrix();
                glPushMatrix();
                glTranslatef(-0.2F, 0, -0.62F);
                glRotatef(16, 0, 0, 1);
                Models.t("metal", 0x4a4a52, 0, 0, 10, 0.3, 0.26, 0.02, 0.07);
                glPopMatrix();
                return true;
            case "litter":
                rubbish(r, 9, 0, 1);
                return true;
            case "mud":
                blot(r, "dirt", new int[] { 0x8a765e, 0x7c7060, 0x746e64 }[n % 3], 0.012F, 1.15F);
                blot(r, "dirt", 0x665a4a, 0.018F, 0.6F);
                return true;
            case "puddle":
                Models.wet = true;
                blot(r, "water", 0x8a98b0, 0.026F, 1.35F);
                Models.wet = false;
                return true;
            case "grate":
                b("metal", 0x55555c, 0, 0.004, 0, 0.98, 0.014, 0.98);
                for (int i = 0; i < 7; i++) b("white", 0x08080a, -0.36 + i * 0.12, 0.012, 0, 0.05, 0.012, 0.8);
                return true;
            case "tuft":
                tex("fur");
                glBegin(GL_QUADS);
                for (int i = 0; i < 16; i++) {
                    double a = r.nextDouble() * 6.28, d = Math.sqrt(r.nextDouble()) * 0.24, h = 0.1 + r.nextDouble() * 0.26, l = (r.nextDouble() - 0.5) * 0.2;
                    color(new int[] { 0x4a5c34, 0x5e6a3a, 0x384a2c, 0x6e6a42 }[r.nextInt(4)]);
                    float x = (float) (Math.sin(a) * d), z = (float) (Math.cos(a) * d), cx = (float) Math.cos(a * 3) * 0.022F, cz = (float) Math.sin(a * 3) * 0.022F, tx = (float) (x + Math.sin(a) * 0.08 + l), tz = (float) (z + Math.cos(a) * 0.08);
                    quad(new float[] { x - cx, 0, z - cz }, new float[] { x + cx, 0, z + cz }, new float[] { tx, (float) h, tz }, new float[] { tx, (float) h, tz }, 0, 1, 1, 0);
                }
                glEnd();
                return true;
            default:
                return false;
        }
    }

    private static void bag(int c, float k) {
        tex("cloth");
        color(c);
        limb(0, 0.36F * k, 0.34F * k, 0.24F * k, 0.46F * k, 0.42F * k, 0, 0);
        limb(0.24F * k, 0.46F * k, 0.42F * k, 0.46F * k, 0.12F * k, 0.12F * k, 0, 0);
        limb(0.46F * k, 0.12F * k, 0.12F * k, 0.56F * k, 0.2F * k, 0.16F * k, 0, 0);
    }

    /** Papers, cans, bottles, a cup. */
    private static void rubbish(Random r, int n, double x0, double wide) {
        for (int i = 0; i < n; i++) {
            glPushMatrix();
            glTranslatef((float) (x0 + (r.nextDouble() - 0.4) * wide), 0.012F + i * 0.0012F, (float) ((r.nextDouble() - 0.5) * wide * 1.2));
            glRotatef(r.nextInt(360), 0, 1, 0);
            int k = r.nextInt(6);
            if (k < 3) b("skin", new int[] { 0xb8b4a8, 0x9a9484, 0xa89a88 }[k], 0, 0, 0, 0.16 + r.nextDouble() * 0.14, 0.008, 0.2 + r.nextDouble() * 0.12);
            else if (k == 3) {
                glRotatef(90, 0, 0, 1);
                Models.t("metal", r.nextBoolean() ? 0xa03028 : 0x3c6a8a, 0.035, 0, 7, 0.035, 0.035, 0, 0.13);
            } else if (k == 4) {
                glRotatef(90, 0, 0, 1);
                Models.t("white", r.nextBoolean() ? 0x2c4a30 : 0x4a3420, 0.04, 0, 7, 0.04, 0.036, 0, 0.17);
                Models.t("white", 0x2c4a30, 0.04, 0, 6, 0.03, 0.014, 0.17, 0.28);
            } else b("cloth", 0x5a5450, 0, 0, 0, 0.12, 0.06, 0.1);
            glPopMatrix();
        }
    }

    /** Something flat with a ragged edge. */
    private static void blot(Random r, String t, int c, float y, float wide) {
        tex(t);
        if (Models.wet) glColor4f((c >> 16 & 255) / 255F, (c >> 8 & 255) / 255F, (c & 255) / 255F, 0);
        else color(c);
        int n = 40;
        float[] d = new float[n];
        double p = r.nextDouble() * 6, q = r.nextDouble() * 6;
        for (int i = 0; i < n; i++) d[i] = (float) (wide * (0.72 + 0.16 * Math.sin(i * Math.PI / 10 + p) + 0.09 * Math.sin(i * Math.PI / 4 + q) + 0.03 * Math.sin(i * Math.PI / 2 + p)));
        glBegin(GL_TRIANGLE_FAN);
        glNormal3f(0, 1, 0);
        glTexCoord2f(0, 0);
        glVertex3f(0, y, 0);
        for (int i = 0; i <= n; i++) {
            double a = i * Math.PI * 2 / n;
            float x = (float) (Math.sin(a) * d[i % n]), z = (float) (Math.cos(a) * d[i % n] * 0.72);
            glTexCoord2f(x / 2, z / 2);
            glVertex3f(x, y, z);
        }
        glEnd();
    }
}
