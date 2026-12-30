package com.larper.wod.client;

import static com.larper.wod.client.WodClient.*;
import static org.lwjgl.opengl.GL11.*;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.AffineTransform;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Rectangle2D;
import java.awt.image.BufferedImage;
import java.util.BitSet;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.larper.wod.game.Scene;
import com.larper.wod.game.Story;

/** The map of the place as the party has walked it: ink on old paper. The server says which squares have been seen, one sheet for everybody. */
final class Chart {

    /** Pixels of the picture for a metre, and an empty margin round it. */
    private static final int K = 8;
    private static final BitSet SEEN = new BitSet();
    private static String place = "";
    private static Scene drawn;
    /** The whole place, and what of it has been seen. */
    private static BufferedImage whole, paper;
    private static int tex, doors = -1;
    private static float at = -9, asked = -9;
    private static boolean dirty;
    /** Where those who are out of sight were seen last. */
    private static final Map<Integer, double[]> LAST = new HashMap<>();
    private static final Set<Integer> FOUND = new HashSet<>();

    private Chart() {}

    static void clear() {
        SEEN.clear();
        place = "";
        drawn = null;
        LAST.clear();
        FOUND.clear();
    }

    static void take(JsonObject o) {
        String p = s(o, "p");
        if (o.has("all")) {
            place = p;
            SEEN.clear();
            String h = s(o, "all");
            for (int i = 0; i + 1 < h.length(); i += 2) {
                int b = Integer.parseInt(h.substring(i, i + 2), 16);
                for (int k = 0; k < 8; k++) if ((b >> k & 1) != 0) SEEN.set(i * 4 + k);
            }
            drawn = null;
        } else if (p.equals(place)) {
            for (JsonElement e : o.getAsJsonArray("c")) {
                SEEN.set(e.getAsInt());
                if (drawn != null) reveal(e.getAsInt());
            }
            dirty = true;
        }
    }

    static boolean seen(double x, double z) {
        Scene s = Stage.shown;
        return s != null && x >= 0 && z >= 0 && x < s.w && z < s.d && SEEN.get((int) z * s.w + (int) x);
    }

    static int squares() {
        return SEEN.cardinality();
    }

    /** Makes the sheet of the place that is on the screen. */
    static boolean ready() {
        Scene s = Stage.shown;
        if (s == null || Stage.table() || !s.name.equals(sceneName)) return false;
        if (!place.equals(s.name)) { // came in the middle, or the word was lost
            if (now - asked > 2) {
                asked = now;
                send("a", "chart");
            }
            return false;
        }
        for (Puppet p : PUPPETS.values()) {
            if (p.seen) FOUND.add(p.id);
            if (p.seen && p.hero < 0 && p.side != 1 || p.down() && p.seen) LAST.put(p.id, new double[] { p.x, p.z });
        }
        if (drawn != s) {
            drawn = s;
            whole = new BufferedImage((s.w + 2) * K, (s.d + 2) * K, BufferedImage.TYPE_INT_ARGB);
            paper = new BufferedImage(whole.getWidth(), whole.getHeight(), BufferedImage.TYPE_INT_ARGB);
            ink(s);
            for (int i = SEEN.nextSetBit(0); i >= 0; i = SEEN.nextSetBit(i + 1)) reveal(i);
            dirty = true;
            at = -9;
            doors = OPEN.hashCode();
        }
        if (doors != OPEN.hashCode()) {
            doors = OPEN.hashCode();
            ink(s);
            for (int i = SEEN.nextSetBit(0); i >= 0; i = SEEN.nextSetBit(i + 1)) reveal(i);
            dirty = true;
        }
        if (dirty && now - at > 0.4F) {
            dirty = false;
            at = now;
            if (tex != 0) glDeleteTextures(tex);
            tex = Gfx.upload(paper, true);
        }
        return tex != 0;
    }

    private static void reveal(int i) {
        int x = (i % drawn.w + 1) * K, y = (i / drawn.w + 1) * K;
        if (x + K > whole.getWidth() || y + K > whole.getHeight()) return;
        paper.setRGB(x, y, K, K, whole.getRGB(x, y, K, K, null, 0, K), 0, K);
    }

    private static int tone(String t) {
        switch (t) {
            case "asphalt":
                return 0x9a917d;
            case "sidewalk":
            case "gravel":
                return 0xb3a98f;
            case "grass":
                return 0x98996c;
            case "dirt":
                return 0xa28c66;
            case "water":
                return 0x7f979f;
            case "carpet":
            case "velvet":
            case "club":
                return 0xc49a8a;
            case "wood":
            case "planks":
                return 0xc8a673;
            case "tile":
            case "metro":
                return 0xd2ccb4;
            case "gut":
            case "flesh":
                return 0xbd7f78;
            default:
                return 0xc3b592;
        }
    }

    private static void ink(Scene s) {
        Graphics2D g = whole.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.scale(K, K);
        g.translate(1, 1);
        g.setColor(new Color(0xb5a684));
        g.fill(new Rectangle2D.Float(0, 0, s.w, s.d));
        for (Scene.Floor f : s.floors) {
            g.setColor(new Color(tone(f.tex)));
            g.fill(new Rectangle2D.Float(f.x0, f.z0, f.x1 - f.x0, f.z1 - f.z0));
            if (f.h0 == f.h1) continue;
            g.setColor(new Color(0x80503820, true)); // steps
            g.setStroke(new BasicStroke(0.12F));
            if (f.alongX) for (float x = f.x0; x < f.x1; x += 0.6F) g.fill(new Rectangle2D.Float(x, f.z0, 0.14F, f.z1 - f.z0));
            else for (float z = f.z0; z < f.z1; z += 0.6F) g.fill(new Rectangle2D.Float(f.x0, z, f.x1 - f.x0, 0.14F));
        }
        for (Scene.Prop p : s.props) {
            float[] q = Scene.size(p.type);
            if (q == null || p.gone) continue;
            boolean round = p.type.contains("tree") || p.type.equals("lamp") || p.type.equals("pillar") || p.type.equals("barrel") || p.type.equals("tires") || p.type.equals("fountain") || p.type.equals("table") || p.type.equals("barstool") || p.type.equals("plant");
            float k = p.type.contains("tree") ? 2.6F : p.scale, a = Math.max(q[0] * k, 0.22F), b = Math.max(q[1] * k, 0.18F);
            AffineTransform was = g.getTransform();
            g.translate(p.x, p.z);
            g.rotate(-Math.toRadians(p.rot));
            java.awt.Shape form = round ? new Ellipse2D.Float(-a, -a, a * 2, a * 2) : new Rectangle2D.Float(-a, -b, a * 2, b * 2);
            g.setColor(p.type.contains("tree") || p.type.equals("hedge") || p.type.equals("plant") ? new Color(0x70485A2C, true) : new Color(0x707A5A3C, true));
            g.fill(form);
            g.setColor(new Color(0xB0422C1C, true));
            g.setStroke(new BasicStroke(0.14F));
            g.draw(form);
            g.setTransform(was);
        }
        for (Scene.Box b : s.boxes) {
            float w = Math.max(0.34F, b.x1 - b.x0), d = Math.max(0.34F, b.z1 - b.z0), x = (b.x0 + b.x1 - w) / 2, z = (b.z0 + b.z1 - d) / 2;
            if (b.door != null) {
                boolean open = OPEN.contains(b.door);
                g.setColor(new Color(open ? 0xd8c8a0 : 0xa03a20));
                g.fill(new Rectangle2D.Float(x - (w < d ? 0.1F : 0), z - (w < d ? 0 : 0.1F), w + (w < d ? 0.2F : 0), d + (w < d ? 0 : 0.2F)));
                g.setColor(new Color(0x5a2412));
                g.setStroke(new BasicStroke(0.13F));
                g.draw(new Rectangle2D.Float(x, z, w, d));
            } else if (b.wall || b.y1 - b.y0 > 1.6F) {
                g.setColor(new Color(0x2c1c14));
                g.fill(new Rectangle2D.Float(x, z, w, d));
            } else {
                g.setColor(new Color(0x907A5A3C, true));
                g.fill(new Rectangle2D.Float(x, z, w, d));
            }
        }
        g.dispose();
    }

    // ---------------------------------------------------------------- on the screen

    /** From the ground to the window: turned by an angle, a metre is so many pixels. */
    private static float cx, cy, px, pz, scale, sin, cos, edge;
    private static boolean disc;

    private static float[] spot(double x, double z) {
        double dx = (x - px) * scale, dz = (z - pz) * scale;
        float a = (float) (dx * cos - dz * sin), b = (float) (dx * sin + dz * cos);
        if (disc && Math.hypot(a, b) > edge) return null;
        return new float[] { cx + a, cy + b };
    }

    private static void corner(double a, double b) {
        double dx = (a * cos + b * sin) / scale + px, dz = (-a * sin + b * cos) / scale + pz;
        glTexCoord2f((float) ((dx + 1) / (drawn.w + 2)), (float) ((dz + 1) / (drawn.d + 2)));
        glVertex2f((float) (cx + a), (float) (cy + b));
    }

    /** The round one in the corner turns with the eye, so that ahead is up. */
    static void small(float x, float y, float r) {
        Puppet m = mine();
        if (!ready() || m == null) return;
        double a = Math.toRadians(Stage.yaw);
        cx = x;
        cy = y;
        px = (float) m.x;
        pz = (float) m.z;
        scale = r / 15F;
        sin = (float) Math.sin(a);
        cos = (float) Math.cos(a);
        edge = r - 4;
        disc = true;
        ring(x, y, r + 5, 0xFF1A1012);
        ring(x, y, r + 3, 0xFF8A6238);
        ring(x, y, r, 0xFF2A1E18);
        glBindTexture(GL_TEXTURE_2D, tex);
        glColor4f(1, 1, 1, 1);
        glBegin(GL_QUADS);
        for (int i = 0; i < 48; i++) {
            double p = Math.PI * i / 24, q = Math.PI * (i + 1) / 24;
            corner(0, 0);
            corner(0, 0);
            corner(Math.sin(q) * r, Math.cos(q) * r);
            corner(Math.sin(p) * r, Math.cos(p) * r);
        }
        glEnd();
        marks(Math.max(4, r * 0.055F), null);
    }

    private static void ring(float x, float y, float r, int c) {
        glDisable(GL_TEXTURE_2D);
        Gfx.argb(c);
        glBegin(GL_QUADS);
        for (int i = 0; i < 48; i++) {
            double p = Math.PI * i / 24, q = Math.PI * (i + 1) / 24;
            glVertex2f(x, y);
            glVertex2f(x, y);
            glVertex2f((float) (x + Math.sin(q) * r), (float) (y + Math.cos(q) * r));
            glVertex2f((float) (x + Math.sin(p) * r), (float) (y + Math.cos(p) * r));
        }
        glEnd();
        glEnable(GL_TEXTURE_2D);
    }

    /** The whole sheet; says what is under the cursor. */
    static String big(float x, float y, float w, float h, float mx, float my) {
        if (!ready()) return "";
        disc = false;
        scale = Math.min(w / (drawn.w + 1F), h / (drawn.d + 1F));
        cx = x + w / 2;
        cy = y + h / 2;
        px = drawn.w / 2F;
        pz = drawn.d / 2F;
        sin = 0;
        cos = 1;
        float a = drawn.w * scale / 2, b = drawn.d * scale / 2;
        Gfx.rect(cx - a - 6, cy - b - 6, a * 2 + 12, b * 2 + 12, 0xFF3A2A1E);
        Gfx.rect(cx - a, cy - b, a * 2, b * 2, 0xFF281C16);
        glBindTexture(GL_TEXTURE_2D, tex);
        glColor4f(1, 1, 1, 1);
        glBegin(GL_QUADS);
        corner(-a, -b);
        corner(-a, b);
        corner(a, b);
        corner(a, -b);
        glEnd();
        return marks(Math.max(6, scale * 0.55F), new float[] { mx, my });
    }

    private static String word;
    private static float best;

    private static void hint(float[] at, float[] q, float r, String s) {
        if (at == null) return;
        float d = (float) Math.hypot(at[0] - q[0], at[1] - q[1]);
        if (d < r + 6 && d < best) {
            best = d;
            word = s;
        }
    }

    static boolean trader(String key) {
        for (JsonElement e : Story.list("fences")) if (s(e.getAsJsonObject(), "id").equals(key)) return true;
        return false;
    }

    private static void icon(String id, float[] q, float r) {
        Icons.draw(id, q[0] - r, q[1] - r, r * 2, 1);
    }

    private static void dot(float[] q, float r, int c) {
        ring(q[0], q[1], r + 1.5F, 0xFF140C0A);
        ring(q[0], q[1], r, c);
    }

    private static void cross(float[] q, float r) {
        glDisable(GL_TEXTURE_2D);
        for (int k = 0; k < 2; k++) {
            glLineWidth(k == 0 ? 5 : 2.4F);
            Gfx.argb(k == 0 ? 0x90E8DCC0 : 0xFF000000);
            glBegin(GL_LINES);
            glVertex2f(q[0] - r, q[1] - r);
            glVertex2f(q[0] + r, q[1] + r);
            glVertex2f(q[0] + r, q[1] - r);
            glVertex2f(q[0] - r, q[1] + r);
            glEnd();
        }
        glEnable(GL_TEXTURE_2D);
    }

    private static String marks(float r, float[] at) {
        word = "";
        best = 999;
        Scene s = drawn;
        for (Scene.Thing t : s.things) {
            if (!seen(t.x, t.z)) continue;
            float[] q = spot(t.x, t.z);
            if (q == null) continue;
            if (t.kind.equals("exit")) {
                dot(q, r * 1.25F, 0xFF2E6A40);
                icon("leave", q, r * 1.1F);
                hint(at, q, r, t.label);
            } else if (t.kind.equals("door")) hint(at, q, r * 0.6F, t.label);
            else if (t.kind.equals("trap") && VISIBLE.contains(t.id) && !USED.contains(t.id)) {
                dot(q, r * 0.8F, 0xFFD86020);
                hint(at, q, r, t.label);
            } else if (t.kind.equals("cache") && USED.contains(t.id)) {
                icon("bag", q, r);
                hint(at, q, r, t.label);
            }
        }
        boolean live = Stage.lens != null && b(Stage.lens, "on");
        for (Scene.Cam c : s.cams) {
            if (!seen(c.x, c.z)) continue;
            float[] q = spot(c.x, c.z), o = null;
            if (q == null) continue;
            double y = Math.toRadians(Stage.turned(c));
            glDisable(GL_TEXTURE_2D);
            Gfx.argb(live ? 0x60FF3020 : 0x40404040);
            glBegin(GL_QUADS); // what it looks at
            for (int i = -1; i <= 0; i++) {
                float l = Math.min(4.5F, 30 / Math.max(1, scale));
                double a = y + Math.toRadians(i * Scene.LENS), e = y + Math.toRadians((i + 1) * Scene.LENS);
                float dx = (float) (Math.sin(a) * l * scale), dz = (float) (Math.cos(a) * l * scale), ex = (float) (Math.sin(e) * l * scale), ez = (float) (Math.cos(e) * l * scale);
                glVertex2f(q[0], q[1]);
                glVertex2f(q[0], q[1]);
                glVertex2f(q[0] + ex * cos - ez * sin, q[1] + ex * sin + ez * cos);
                glVertex2f(q[0] + dx * cos - dz * sin, q[1] + dx * sin + dz * cos);
            }
            glEnd();
            glEnable(GL_TEXTURE_2D);
            dot(q, r * 0.85F, live ? 0xFFB02418 : 0xFF5A5654);
            ring(q[0], q[1], r * 0.35F, 0xFFF0E0D0);
            hint(at, q, r, live ? "Камера" : "Камера не снимает");
        }
        for (Puppet p : PUPPETS.values()) {
            if (p.hero >= 0 || !FOUND.contains(p.id)) continue;
            double[] l = LAST.get(p.id);
            if (p.down()) {
                if ((p.flags & 256) == 0) continue;
                if (!seen(p.x, p.z)) continue;
                float[] q = l == null ? spot(p.x, p.z) : spot(l[0], l[1]);
                if (q == null) continue;
                cross(q, r * 0.75F);
                hint(at, q, r, p.name + ": не обыскан");
                continue;
            }
            if (!p.seen && (p.side == 1 || l == null)) continue; // where a foe has gone nobody knows
            if (!seen(p.seen ? p.x : l[0], p.seen ? p.z : l[1])) continue;
            float[] q = p.seen ? spot(p.x, p.z) : spot(l[0], l[1]);
            if (q == null) continue;
            if (trader(p.key)) {
                dot(q, r * 1.35F, 0xFFC89020);
                icon("bag", q, r * 1.15F);
                hint(at, q, r, p.name + ": торгует");
            } else {
                dot(q, r * 0.75F, p.side == 1 || p.beast() ? 0xFFD02818 : p.seen ? 0xFFE8E0D0 : 0xFF9A9284);
                hint(at, q, r, p.name + (p.seen ? "" : ": был здесь"));
            }
        }
        for (Puppet p : PUPPETS.values()) {
            float[] q = p.hero < 0 ? null : spot(p.x, p.z);
            if (q == null) continue;
            if (p != mine()) dot(q, r * 0.85F, p.down() ? 0xFF802020 : 0xFF50B0E0);
            else { // an arrow the way he looks
                double y = Math.toRadians(p.yaw);
                float dx = (float) Math.sin(y), dz = (float) Math.cos(y), a = dx * cos - dz * sin, e = dx * sin + dz * cos, k = r * 1.6F;
                glDisable(GL_TEXTURE_2D);
                glDisable(GL_CULL_FACE);
                for (int i = 0; i < 2; i++) {
                    float n = i == 0 ? k + 3 : k;
                    Gfx.argb(i == 0 ? 0xFF140C0A : 0xFFFFD050);
                    glBegin(GL_QUADS);
                    glVertex2f(q[0] + a * n, q[1] + e * n);
                    glVertex2f(q[0] - a * n * 0.8F - e * n * 0.7F, q[1] - e * n * 0.8F + a * n * 0.7F);
                    glVertex2f(q[0] - a * n * 0.35F, q[1] - e * n * 0.35F);
                    glVertex2f(q[0] - a * n * 0.8F + e * n * 0.7F, q[1] - e * n * 0.8F - a * n * 0.7F);
                    glEnd();
                }
                glEnable(GL_TEXTURE_2D);
            }
            hint(at, q, r, p.name);
        }
        return word;
    }
}
