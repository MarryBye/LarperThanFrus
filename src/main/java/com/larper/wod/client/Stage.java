package com.larper.wod.client;

import static com.larper.wod.client.Gfx.*;
import static com.larper.wod.client.WodClient.*;
import static org.lwjgl.opengl.GL11.*;

import java.nio.FloatBuffer;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.shader.Framebuffer;

import org.lwjgl.BufferUtils;
import org.lwjgl.util.glu.GLU;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.larper.wod.game.Hero;
import com.larper.wod.game.Scene;

/** Draws the three dimensional picture: the hall with the table or a location, seen by the camera of the moment. */
final class Stage {

    static final int LINES = 300;
    /** For the search of surfaces that fight for the same place (AutoTest): how equal depths are treated, the near plane, whether corners move to whole pixels. */
    static int equal = GL_LEQUAL;
    static float near = 0.05F;
    static boolean snap = true, lax;
    static Scene shown;
    private static String next = "elysium", spotOf = "club";
    private static float flyAt = -99;
    private static boolean leaving;
    static Framebuffer fbo;
    private static int floors, glow;
    private static final List<Integer> BOXES = new ArrayList<>();
    private static final Map<String, float[]> DOORS = new HashMap<>();

    /** Isometric camera: the point it looks at, turn, distance; follow keeps it on the own character. */
    static double fx, fy, fz;
    static float yaw = 45, dist = 15, wantYaw = 45, wantDist = 15, pitch = 42, tilt;
    /** Things somebody of the party has already had before his eyes. */
    static final java.util.Set<String> KNOWN = new java.util.HashSet<>();
    private static final java.util.Set<String> OPENED = new java.util.HashSet<>();
    private static float lookedAt;
    static boolean follow = true;
    private static double ex, ey, ez, lx, ly, lz;
    private static float fov, turnX, turnY, gmLook, flash, nextFlash;
    private static final FloatBuffer BUF = BufferUtils.createFloatBuffer(16);
    private static final float[] MATRIX = new float[16];
    private static final Puppet GM = new Puppet();
    private static final Map<Integer, Puppet> SEATED = new HashMap<>();
    static {
        GM.model = "gm";
        GM.id = 7;
        GM.sit = true;
    }

    static void reset() {
        next = "elysium";
        flyAt = -99;
        shown = null;
        SEATED.clear();
    }

    /** Takes off from where we are and dives into the next place through the fog. */
    static int seed;

    static void travel(String to, String from) {
        next = to;
        spotOf = to.equals("elysium") ? from : to;
        flyAt = now;
        leaving = true;
    }

    static boolean flying() {
        return now - flyAt < 3.2F;
    }

    static boolean table() {
        return shown != null && shown.name.equals("elysium");
    }

    static void load(String name) {
        shown = new Scene(name, seed);
        if (floors != 0) {
            glDeleteLists(floors, 1);
            glDeleteLists(glow, 1);
            for (int b : BOXES) glDeleteLists(b, 1);
        }
        BOXES.clear();
        DOORS.clear();
        for (Scene.Floor f : shown.floors) tex(f.tex); // painted outside of the list
        for (Scene.Box b : shown.boxes) tex(b.tex);
        floors = glGenLists(1);
        glNewList(floors, GL_COMPILE);
        Models.scenery(shown);
        glEndList();
        glow = glGenLists(1);
        glNewList(glow, GL_COMPILE);
        glEndList();
        for (Scene.Box b : shown.boxes) {
            int l = glGenLists(1);
            glNewList(l, GL_COMPILE);
            tex(b.tex);
            color(0xffffff);
            box(b.x0, b.y0, b.z0, b.x1, b.y1 + BOXES.size() % 8 * 0.003F, b.z1); // walls that meet in a corner do not share one top
            glEndList();
            BOXES.add(l);
        }
        KNOWN.clear();
        there = false;
        goneAt = -9;
        OPENED.clear();
        lookedAt = -9;
        tilt = 0;
        cine = POOL[2] = 0;
        Sky.load(shown);
        fx = shown.spawnX;
        fz = shown.spawnZ;
        fy = shown.smooth(fx, fz);
        follow = true;
        yaw = wantYaw = 45;
        wantDist = 13.5F;
        if (name.equals("elysium")) SEATED.clear();
    }

    /** Seat of a player at the table: x, z, yaw. Everybody sees the table from the south, the others in their order around it, so that all of them are in front; the storyteller has the north side for himself. */
    static double[] seat(int i, int n) {
        int k = (i - mySeat() + n) % n, right = n / 2, left = n - 1 - right;
        double a = Math.toRadians(k == 0 ? 0 : k <= right ? 124 - 25 * (right - k) : 236 + 25 * (k - right - 1)), x = 12 + Math.sin(a) * 3.05, z = 12.2 + Math.cos(a) * 1.95;
        return new double[] { x, z, Math.toDegrees(Math.atan2(12 - x, 11.6 - z)) };
    }

    private static float smooth(float x) {
        x = Math.max(0, Math.min(1, x));
        return x * x * (3 - 2 * x);
    }

    static float pan(double x, double z) {
        double a = Math.toRadians(yaw);
        return table() ? 0 : (float) (((x - fx) * Math.cos(a) - (z - fz) * Math.sin(a)) / 12);
    }

    static int seats() {
        return state == null ? 1 : state.getAsJsonArray("heroes")
            .size();
    }

    static int mySeat() {
        int n = 0;
        if (state != null) for (JsonElement e : state.getAsJsonArray("heroes")) {
            if (i(e.getAsJsonObject(), "i") == i(state, "me")) return n;
            n++;
        }
        return 0;
    }

    private static void camera(float t) {
        float fly = t < 1.6F && leaving ? t / 1.6F : 0, land = !leaving ? smooth((t - 1.6F) / 1.6F) : 1;
        if (table()) {
            double[] s = seat(mySeat(), seats());
            boolean speaks = Audio.gm != null && !Audio.gm.over() || GM.talkEnd > now;
            gmLook += ((speaks ? 1 : 0) - gmLook) * Math.min(1, dt * 2.6F);
            float mx = screen.mx / (float) Math.max(1, MC.displayWidth) - 0.5F, my = screen.my / (float) Math.max(1, MC.displayHeight) - 0.5F;
            float reach = screen.modal() ? 0.12F : 1;
            turnX += (mx * 96 * reach + screen.lookX - turnX) * Math.min(1, dt * 5);
            turnY += (my * 44 * reach - turnY) * Math.min(1, dt * 5);
            double[] map = { 12 - s[0], 0.95 - 1.5, 11.5 - s[1] }, gm = { 12 - s[0], 1.5 - 1.5, 8.9 - s[1] };
            double[] d = new double[3];
            float g = smooth(gmLook);
            for (int k = 0; k < 3; k++) d[k] = map[k] * (1 - g) + gm[k] * g;
            double a = Math.atan2(d[0], d[2]) - Math.toRadians(turnX * (1 - g * 0.75F)), p = Math.atan2(d[1], Math.hypot(d[0], d[2])) - Math.toRadians(turnY * (1 - g * 0.75F));
            ex = s[0] + Math.sin(a) * g * 0.35;
            ey = 1.5 + Math.sin(now * 1.3) * 0.006;
            ez = s[1] + Math.cos(a) * g * 0.35;
            lx = ex + Math.sin(a) * Math.cos(p);
            ly = ey + Math.sin(p);
            lz = ez + Math.cos(a) * Math.cos(p);
            float many = Math.min(1, Math.max(0, seats() - 1) / 3F) * (1 - g); // leans back to have everybody before the eyes
            ez += many * 0.95;
            ey += many * 0.22;
            fov = 66 - 20 * g + 10 * many;
            float k = leaving ? smooth(fly * 1.05F) : 1 - land;
            if (k > 0) { // up over the table and down into the needle on the map
                float[] q = Models.spot(spotOf);
                double tx = 12 + q[0], tz = 11.9 + q[1], up = Math.sin(k * Math.PI) * 1.3;
                ex += (tx + 0.05 - ex) * k;
                ey += (0.98 - ey) * k + up;
                ez += (tz + 0.2 - ez) * k;
                float k2 = Math.min(1, k * 2);
                lx += (tx - lx) * k2;
                ly += (0.8 - ly) * k2;
                lz += (tz - lz) * k2;
            }
            return;
        }
        Puppet m = mine();
        if (inFight()) { // the camera goes to whoever acts
            Puppet acts = PUPPETS.get(i(fight(), "cur"));
            if (acts != null) m = acts;
        }
        boolean staged = b(state, "staged");
        if (staged) for (Puppet q : PUPPETS.values()) if (q.model.equals("watcher")) { // all eyes on him
            m = q;
        }
        if ((follow || staged) && m != null) {
            double k = Math.min(1, dt * 5);
            fx += (m.x - fx) * k;
            fz += (m.z - fz) * k;
        }
        fx = Math.max(0, Math.min(shown.w, fx));
        fz = Math.max(0, Math.min(shown.d, fz));
        fy += (shown.smooth(fx, fz) - fy) * Math.min(1, dt * 5);
        yaw += (wantYaw - yaw) * Math.min(1, dt * 9);
        dist += (wantDist - dist) * Math.min(1, dt * 9);
        double d = dist + (leaving ? smooth(fly) * 26 : (1 - land) * 30), a = Math.toRadians(yaw), p;
        float at = (dist < 13.5F ? 27 + (dist - 7) * 2.3F : 42 + (dist - 13.5F) * 0.8F) + tilt;
        pitch += (Math.max(11, Math.min(66, at)) - pitch) * Math.min(1, dt * 6);
        p = Math.toRadians(pitch);
        double shake = now - beastAt < 0.8F ? (0.8 - (now - beastAt)) * 0.3 : 0;
        lx = fx + Math.sin(now * 61) * shake;
        ly = fy + 0.8;
        lz = fz + Math.cos(now * 53) * shake;
        ex = lx + Math.sin(a) * Math.cos(p) * d;
        ey = ly + Math.sin(p) * d;
        ez = lz + Math.cos(a) * Math.cos(p) * d;
        fov = 36;
        flight();
    }

    /** How far the camera has left its usual place, and where it looks from and at in the scene of the flight. */
    private static float cine;
    private static final double[] SHOT = new double[6];
    /** The blood that stays on the ground: x, z, how wide. */
    private static final float[] POOL = new float[3];

    /** Round the two while the blood runs, up after them in a spiral, and when they are dust, back to the old place. */
    private static void flight() {
        Puppet p = null;
        for (Puppet q : PUPPETS.values()) if (q.bleed > 0) p = q;
        cine = Math.max(0, Math.min(1, cine + (p != null ? dt / 1.2F : -dt / 1.8F)));
        if (p != null) {
            double b = Math.toRadians(p.yaw + 40) + p.bleed * 0.13 + p.rise * 0.5, far = 5 + p.rise * 0.75;
            SHOT[3] = p.x;
            SHOT[4] = p.y + p.lift + (p.rise > 0 ? 0.3 : Math.max(0.45, 1.1 - p.bleed * 0.6));
            SHOT[5] = p.z;
            SHOT[0] = p.x + Math.sin(b) * far;
            SHOT[1] = p.y + 1.7 + p.lift * 0.68;
            SHOT[2] = p.z + Math.cos(b) * far;
        }
        if (cine <= 0) return;
        double k = smooth(cine);
        ex += (SHOT[0] - ex) * k;
        ey += (SHOT[1] - ey) * k;
        ez += (SHOT[2] - ez) * k;
        lx += (SHOT[3] - lx) * k;
        ly += (SHOT[4] - ly) * k;
        lz += (SHOT[5] - lz) * k;
    }

    /** Blood that pours and does not end, the pool under it, and the dust the two become. */
    private static void gore() {
        for (Puppet p : PUPPETS.values()) {
            if (p.bleed <= 0) continue;
            POOL[0] = (float) p.x;
            POOL[1] = (float) p.z;
            POOL[2] = Math.max(POOL[2], Math.min(5.5F, 0.3F + p.bleed * 0.8F));
            float d = p.dust();
            double y0 = p.y + p.lift + (p.rise > 0 ? 0.05 : Math.max(0.25, 1.15 - p.bleed * 1.5)), spin = p.rise * p.rise * 0.9;
            Random r = new Random(p.id);
            glBegin(GL_QUADS);
            for (int k = 0; k < 420; k++) {
                double off = r.nextDouble(), b = r.nextDouble() * 6.28 + spin, v = 0.25 + r.nextDouble() * (1.1 + p.rise * 0.25), u = r.nextDouble() * (p.rise > 0 ? 2.2 : 2.9), s = 0.035 + 0.05 * r.nextDouble();
                if (d > 0.3F || off * 1.3 > p.bleed) continue;
                double t = (p.bleed * 0.75 + off) % 1 * 1.4, y = y0 + u * t - 4.9 * t * t;
                if (y < p.y + 0.05) continue;
                color(k % 4 == 0 ? 0xc01020 : k % 4 == 1 ? 0x900810 : 0x5a0408);
                bit(p.x + Math.sin(b) * v * t, y, p.z + Math.cos(b) * v * t, (float) s);
            }
            if (d > 0 && d < 1) for (int k = 0; k < 900; k++) {
                double b = r.nextDouble() * 6.28, h = r.nextDouble() * 2 - 1, w = Math.sqrt(1 - h * h), v = (0.3 + r.nextDouble() * 3.4) * Math.sqrt(d), along = (r.nextDouble() - 0.5) * 1.8 * (1 - d), c = Math.toRadians(p.yaw) + p.rise * p.rise * 0.245;
                color(k % 5 == 0 ? 0x8a0a14 : k % 2 == 0 ? 0x55555e : 0x26262c);
                bit(p.x + Math.sin(c) * along + Math.sin(b + d * 2) * w * v, p.y + p.lift + h * v - d * d * 1.5, p.z + Math.cos(c) * along + Math.cos(b + d * 2) * w * v, (float) ((0.03 + 0.05 * r.nextDouble()) * (1 - d * 0.85)));
            }
            glEnd();
        }
        if (POOL[2] <= 0) return;
        float g = ground(POOL[0], POOL[1]) + 0.045F;
        for (int ring = 0; ring < 2; ring++) {
            Models.spill(6 + ring * 3);
            glBegin(GL_QUADS);
            glNormal3f(0, 1, 0);
            color(ring == 0 ? 0x36030a : 0x54060e);
            for (int k = 0; k < 36; k++) {
                double[] at = new double[4];
                for (int e = 0; e < 2; e++) {
                    double b = (k + e) % 36 * Math.PI / 18, q = POOL[2] * (ring == 0 ? 1 : 0.8) * (0.86 + 0.1 * Math.sin(b * 3 + 1) + 0.06 * Math.sin(b * 7));
                    at[e * 2] = POOL[0] + Math.sin(b) * q;
                    at[e * 2 + 1] = POOL[1] + Math.cos(b) * q;
                }
                glVertex3f(POOL[0], g + ring * 0.01F, POOL[1]);
                glVertex3f((float) at[0], g + ring * 0.01F, (float) at[1]);
                glVertex3f((float) at[2], g + ring * 0.01F, (float) at[3]);
                glVertex3f(POOL[0], g + ring * 0.01F, POOL[1]);
            }
            glEnd();
        }
        Models.spill(0);
    }

    static void frame() {
        Gfx.init();
        float t = now - flyAt;
        if (shown == null || leaving && t >= 1.6F) {
            if (shown == null || !shown.name.equals(next)) load(next);
            leaving = false;
        }
        for (Puppet p : PUPPETS.values()) {
            p.move(dt);
            p.y = table() ? 0 : shown.smooth(p.x, p.z);
            int s = (int) Math.floor(p.step / Math.PI);
            if (p.moving > 0.4F && s != p.hashStep) {
                p.hashStep = s;
                if ((p.flags & 2) == 0) Audio.play("step", 0.28F, pan(p.x, p.z), 0.85F + RND.nextFloat() * 0.3F);
            }
        }
        for (Audio.Speech s : new Audio.Speech[] { Audio.npc, Audio.gm }) if (s != null && !s.over() && s.age() >= 0) {
            if (s.gm) GM.talkEnd = now + 0.15F;
            else if (PUPPETS.get(s.actor) != null) PUPPETS.get(s.actor).talkEnd = now + 0.15F;
        }
        sound();
        camera(t);
        watch();

        int w = MC.displayWidth, h = MC.displayHeight, lh = Math.min(h, LINES), lw = Math.max(1, w * lh / Math.max(1, h));
        boolean soft = OpenGlHelper.isFramebufferEnabled();
        if (soft) {
            if (fbo == null || fbo.framebufferWidth != lw || fbo.framebufferHeight != lh) {
                if (fbo != null) fbo.deleteFramebuffer();
                fbo = new Framebuffer(lw, lh, true);
                fbo.setFramebufferFilter(GL_NEAREST);
            }
            fbo.bindFramebuffer(true);
        } else {
            glViewport(0, 0, w, h);
            lw = w;
            lh = h;
        }
        float[] f = shown.fog;
        float r = f[0], g = f[1], b = f[2];
        glClearColor(r, g, b, 1);
        glClearDepth(1);
        glDepthMask(true);
        glClear(GL_COLOR_BUFFER_BIT | GL_DEPTH_BUFFER_BIT);
        glPushAttrib(GL_ALL_ATTRIB_BITS);
        glEnable(GL_DEPTH_TEST);
        glDepthFunc(equal);
        glDisable(GL_BLEND);
        glDisable(GL_CULL_FACE);
        glDisable(GL_LIGHTING);
        glDisable(GL_ALPHA_TEST);
        glDisable(GL_FOG);
        OpenGlHelper.setActiveTexture(OpenGlHelper.lightmapTexUnit);
        glDisable(GL_TEXTURE_2D);
        OpenGlHelper.setActiveTexture(OpenGlHelper.defaultTexUnit);
        glEnable(GL_TEXTURE_2D);
        glMatrixMode(GL_PROJECTION);
        glPushMatrix();
        glLoadIdentity();
        GLU.gluPerspective(fov, w / (float) h, near, 140);
        GLU.gluLookAt((float) ex, (float) ey, (float) ez, (float) lx, (float) ly, (float) lz, 0, 1, 0);
        BUF.clear();
        glGetFloat(GL_PROJECTION_MATRIX, BUF);
        BUF.get(MATRIX);
        glMatrixMode(GL_MODELVIEW);
        glPushMatrix();
        glLoadIdentity();

        use(true);
        uni("lax", lax ? 1 : 0);
        uni("res", snap ? lw / 2F : 99999, snap ? lh / 2F : 99999);
        float veil = leaving ? smooth((t - 0.7F) / 0.8F) : flying() ? 1 - smooth((t - 1.7F) / 1.3F) : 0;
        Puppet m = mine();
        float far = m != null && (m.flags & 4) != 0 || WodScreen.buffed("auspex") ? 1.5F : 1;
        float extra = table() ? 0 : Math.max(0, dist - 15) * 0.7F;
        float wide = table() ? 1 : 1.55F;
        uni("cam", 0, 0, 0, 0);
        if (!table()) {
            uni("amb", shown.ambient[0], shown.ambient[1], shown.ambient[2]);
            uni("moon", shown.moon[0], shown.moon[1], shown.moon[2]);
            uni("tint", 0, 0, 0, 0);
            uni("fogc", r, g, b);
            uni("focus", (float) fx, (float) fy, (float) fz, 0);
            Gfx.lights(burning(), fx, fz, now);
            double q = Math.toRadians(yaw);
            Sky.draw(ex, ey, ez, fx, fz, Math.sin(q), Math.cos(q), (f[4] + extra) * far * wide);
            holes(lw, lh);
        }
        uni("fogv", (f[3] + extra) * far * wide, (f[4] + extra) * far * wide, veil, 1);
        uni("fogc", r, g, b);
        if (table()) uni("focus", (float) ex, (float) ey, (float) ez, 1);
        else uni("focus", (float) fx, (float) fy, (float) fz, 0);
        if (shown.rain && now > nextFlash) {
            nextFlash = now + 9 + RND.nextInt(16);
            flash = now;
            Audio.play("thunder", 0.9F, RND.nextFloat() - 0.5F, 0.8F + RND.nextFloat() * 0.4F);
        }
        float bolt = shown.rain && now - flash < 0.35F && Math.sin(now * 60) > -0.2 ? 0.6F : 0;
        float[] am = shown.ambient, mo = shown.moon, sky = sky();
        if (table()) mo = new float[] { sky[0] * 0.7F, sky[1] * 0.7F, sky[2] * 0.7F };
        uni("amb", am[0] + bolt, am[1] + bolt, am[2] + bolt * 1.2F);
        uni("moon", mo[0], mo[1], mo[2]);
        uni("emit", 0);
        uni("tint", 0, 0, 0, 0);
        List<float[]> lights = burning();
        for (Fx q : FX) {
            float a = now - q.start;
            if (q.kind.equals("fire") && a < 2.5F) lights.add(new float[] { (float) q.x, ground(q.x, q.z) + 1, (float) q.z, 2, 0.9F, 0.2F, 6 * (1 - a / 2.6F), 1 });
            if (q.kind.equals("power") && a < 1.4F) lights.add(new float[] { (float) q.x, ground(q.x, q.z) + 1.4F, (float) q.z, (q.color >> 16 & 255) / 140F * (1 - a / 1.5F), (q.color >> 8 & 255) / 140F * (1 - a / 1.5F), (q.color & 255) / 140F * (1 - a / 1.5F), q.n > 0 ? 8 : 5, 0 });
            if (q.kind.equals("disc") && a < 1.4F) lights.add(new float[] { (float) q.x, ground(q.x, q.z) + 1.4F, (float) q.z, (q.color >> 16 & 255) / 160F, (q.color >> 8 & 255) / 160F, (q.color & 255) / 160F, 5, 0 });
            if (q.kind.equals("shot") && a < 0.09F) lights.add(new float[] { (float) q.x, ground(q.x, q.z) + 1.4F, (float) q.z, 2, 1.6F, 0.8F, 5, 0 });
        }
        Gfx.lights(lights, table() ? 12 : fx, table() ? 12 : fz, now);
        world(sky);
        effects();
        use(false);

        glMatrixMode(GL_PROJECTION);
        glPopMatrix();
        glMatrixMode(GL_MODELVIEW);
        glPopMatrix();
        glPopAttrib();
        if (soft) {
            MC.getFramebuffer()
                .bindFramebuffer(true);
            glMatrixMode(GL_PROJECTION);
            glLoadIdentity();
            glOrtho(0, w, h, 0, -10, 10);
            glMatrixMode(GL_MODELVIEW);
            glLoadIdentity();
            glViewport(0, 0, w, h);
            glDisable(GL_DEPTH_TEST);
            glDisable(GL_BLEND);
            glDisable(GL_ALPHA_TEST);
            glDisable(GL_LIGHTING);
            glDisable(GL_CULL_FACE);
            glEnable(GL_TEXTURE_2D);
            glColor4f(1, 1, 1, 1);
            fbo.bindFramebufferTexture();
            glBegin(GL_QUADS);
            float u = lw / (float) fbo.framebufferTextureWidth, v = lh / (float) fbo.framebufferTextureHeight;
            glTexCoord2f(0, v);
            glVertex2f(0, 0);
            glTexCoord2f(0, 0);
            glVertex2f(0, h);
            glTexCoord2f(u, 0);
            glVertex2f(w, h);
            glTexCoord2f(u, v);
            glVertex2f(w, 0);
            glEnd();
            fbo.unbindFramebufferTexture();
        }
    }

    /** Who and what is in sight of the party: nothing is shown behind a wall. */
    private static void watch() {
        if (table() || now - lookedAt < 0.12F) return;
        lookedAt = now;
        for (String d : OPEN) if (OPENED.add(d)) shown.open(d);
        List<Puppet> eyes = new ArrayList<>();
        for (Puppet p : PUPPETS.values()) if (p.hero >= 0) eyes.add(p);
        for (Puppet p : PUPPETS.values()) {
            boolean v = p.hero >= 0 || eyes.isEmpty() || b(state, "staged");
            if (!v) for (Puppet e : eyes) if (Math.hypot(e.x - p.x, e.z - p.z) < 2 || Math.hypot(e.x - p.x, e.z - p.z) < 45 && shown.sees(e.x, e.z, p.x, p.z)) {
                v = true;
                break;
            }
            if (v) p.seenAt = now;
            p.seen = now - p.seenAt < 0.7F; // somebody who steps behind a corner does not vanish at once
        }
        for (Scene.Thing h : shown.things) if (!KNOWN.contains(h.id)) for (Puppet e : eyes) {
            double d = Math.max(0.1, Math.hypot(e.x - h.x, e.z - h.z)), k = Math.max(0, d - 0.9) / d; // furniture itself does not hide what lies in it
            if (d < 2.5 || d < 45 && shown.sees(e.x, e.z, e.x + (h.x - e.x) * k, e.z + (h.z - e.z) * k)) {
                KNOWN.add(h.id);
                break;
            }
        }
    }

    /** One may look through the walls only at his own hero and at those the party sees. */
    private static void holes(int lw, int lh) {
        List<float[]> l = new ArrayList<>();
        Puppet m = mine();
        if (m != null) hole(l, m, lw, lh, 0.27F);
        JsonObject f = fight();
        Puppet c = f == null ? null : PUPPETS.get(i(f, "cur"));
        if (c != null && c != m && c.seen) hole(l, c, lw, lh, 0.17F);
        List<Puppet> near = new ArrayList<>();
        for (Puppet p : PUPPETS.values()) if (p != m && p != c && p.seen && !p.down() && Math.hypot(p.x - fx, p.z - fz) < 16) near.add(p);
        near.sort((a, b) -> Double.compare(Math.hypot(a.x - fx, a.z - fz) - (a.side == 1 ? 6 : 0), Math.hypot(b.x - fx, b.z - fz) - (b.side == 1 ? 6 : 0)));
        for (Puppet p : near) if (l.size() < 4) hole(l, p, lw, lh, 0.13F);
        double a = Math.toRadians(yaw);
        Gfx.holes(l, Math.sin(a), Math.cos(a));
    }

    private static void hole(List<float[]> l, Puppet p, int lw, int lh, float r) {
        float[] q = project(p.x, p.y + 0.9, p.z);
        if (q != null) l.add(new float[] { q[0] / MC.displayWidth * lw, lh - q[1] / MC.displayHeight * lh, r * lh, (float) p.x, (float) p.z });
    }

    /** One figure in a window of the interface, turned by an angle. */
    /** A small stage of its own inside the interface. */
    static void port(float x, float y, float w, float h, float up, float at, float far, float aside) {
        int sh = MC.displayHeight;
        glPushAttrib(GL_ALL_ATTRIB_BITS);
        glViewport((int) x, (int) (sh - y - h), (int) w, (int) h);
        glEnable(GL_SCISSOR_TEST);
        glScissor((int) x, (int) (sh - y - h), (int) w, (int) h);
        glDepthMask(true);
        glClearDepth(1);
        glClear(GL_DEPTH_BUFFER_BIT);
        glEnable(GL_DEPTH_TEST);
        glDepthFunc(GL_LEQUAL);
        glDisable(GL_BLEND);
        glMatrixMode(GL_PROJECTION);
        glPushMatrix();
        glLoadIdentity();
        GLU.gluPerspective(30, w / h, 0.1F, 30);
        GLU.gluLookAt(aside, up, far, 0, at, 0, 0, 1, 0);
        glMatrixMode(GL_MODELVIEW);
        glPushMatrix();
        glLoadIdentity();
        use(true);
        uni("res", 9999, 9999);
        uni("fogv", 50, 60, 0, 0);
        uni("cam", 0, 0, 0, 0);
        uni("focus", 0, 0, 0, 0);
        uni("amb", 0.62F, 0.58F, 0.6F);
        uni("moon", 0.35F, 0.4F, 0.6F);
        uni("emit", 0);
        uni("tint", 0, 0, 0, 0);
    }

    static void doll(Puppet p, float x, float y, float w, float h, float turn) {
        port(x, y, w, h, 1.45F, 1.02F, 4.7F, 0);
        List<float[]> l = new ArrayList<>();
        l.add(new float[] { 1.5F, 2.2F, 2.4F, 1, 0.7F, 0.45F, 5, 0 });
        Gfx.lights(l, 0, 0, now);
        glRotatef(turn, 0, 1, 0);
        Models.draw(p, now);
        unport();
    }

    static void unport() {
        use(false);
        glPopMatrix();
        glMatrixMode(GL_PROJECTION);
        glPopMatrix();
        glMatrixMode(GL_MODELVIEW);
        glPopAttrib();
    }

    /** The night outside the windows grows older with every turn. */
    private static float[] sky() {
        int turn = state == null ? 1 : i(state, "turn");
        int all = state == null ? 12 : i(state, "turns");
        if (dawn || turn >= all) return new float[] { 1.3F, 0.75F, 0.4F };
        float k = Math.max(0, (turn - all / 2F) / (all / 2F - 1));
        return new float[] { 0.2F + 0.15F * k, 0.26F + 0.3F * k, 0.5F + 0.45F * k };
    }

    private static int war;
    private static String warcry = "";

    /** What a fight sounds like: leaders have their own theme, old and rotten places too; chosen once for each fight. */
    private static String warcry(String n) {
        if (fight() == null) return warcry = "";
        if (warcry.isEmpty()) {
            war++;
            String l = "crypt metro morgue womb pavilion".contains(n) ? "crypt twisted" : "clinic aurora forest".contains(n) ? "twisted combat" : "combat battle twisted";
            warcry = l.split(" ")[war % l.split(" ").length];
        }
        for (Puppet p : PUPPETS.values()) if (p.side == 1 && !p.down() && p.magic.contains(" ")) warcry = "boss";
        return warcry + (warcry.equals("battle") ? ":0.5" : ":0.8");
    }

    private static void sound() {
        String n = shown.name, rain = shown.rain ? "rain:0.5" : "rain:0", music = warcry(n);
        boolean war = !music.isEmpty();
        if (n.equals("elysium")) {
            boolean first = state == null || s(state, "phase").equals("create");
            Audio.beds(dawn ? "rain:0" : "rain:0.13", first || ending != null ? "menu:0.6" : "organ:0.55");
        } else if (n.equals("club")) {
            boolean in = fx > 4 && fx < 36 && fz > 4 && fz < 26;
            Audio.beds(rain, war ? music : in ? "dread:0.1" : "downtown:0.4", "club:" + (war ? 0.12 : in ? 0.6 : 0.12));
        } else if (n.equals("forest")) Audio.beds("wind:0.6", war ? music : "creepy:0.55");
        else if (n.equals("metro")) Audio.beds("drip:0.5", "hum:0.2", war ? music : "creepy:0.55");
        else if (n.equals("clinic")) Audio.beds(rain, "hum:0.35", war ? music : "dread:0.5");
        else if (n.equals("hearth")) Audio.beds("wind:0.5", "heart:0.6", war ? music : "dread:0.5");
        else if (n.equals("womb")) Audio.beds("heart:0.8", "drip:0.4", war ? music : "dread:0.5");
        else if (n.equals("crypt")) Audio.beds("drip:0.4", "heart:0.25", war ? music : "dread:0.5");
        else if (n.equals("aurora")) Audio.beds(rain, "hum:0.4", war ? music : "asylum:0.5");
        else if (n.equals("pavilion")) Audio.beds(rain, war ? music : "creepy:0.55");
        else if (n.equals("morgue")) Audio.beds("hum:0.45", "drip:0.25", war ? music : "creepy:0.5");
        else if (n.equals("station")) Audio.beds(rain, "wind:0.25", "hum:0.2", war ? music : "downtown:0.55");
        else if (n.equals("refuge")) Audio.beds(rain, war ? music : "asylum:0.5");
        else if (n.equals("opera")) Audio.beds(rain, war ? music : "vesuvius:0.55");
        else if (n.equals("court")) Audio.beds(rain, war ? music : "vesuvius:0.5");
        else if (n.equals("pier")) Audio.beds(rain, "wind:0.55", war ? music : "creepy:0.5");
        else if (n.equals("roof")) Audio.beds(rain, "wind:0.3", "heli:" + Math.max(0.05, 0.5 - Math.hypot(fx - 43, fz - 20) / 60), war ? music : "dread:0.5");
        else Audio.beds(rain, war ? music : "downtown:0.55");
    }

    static float ground(double x, double z) {
        return table() ? 0 : shown.smooth(x, z);
    }

    private static boolean tall(String type) {
        return "fridge wardrobe vending locker boiler kiosk cage throne deadtree crypt container wagon crane pillar statue lamp phonebooth shelf cabinet server speaker gutwall ribs cord eyes facewall maw".contains(type);
    }

    /** Whether anything within r of the point can be on the screen now. */
    private static boolean onScreen(double x, double y, double z, double r) {
        float[] m = MATRIX;
        double w = m[3] * x + m[7] * y + m[11] * z + m[15];
        for (int k = 0; k < 2; k++) {
            double v = m[k] * x + m[4 + k] * y + m[8 + k] * z + m[12 + k];
            for (int s = -1; s <= 1; s += 2) {
                double a = m[3] + s * m[k], b = m[7] + s * m[4 + k], c = m[11] + s * m[8 + k];
                if (w + s * v < -r * Math.sqrt(a * a + b * b + c * c)) return false;
            }
        }
        return w > -r;
    }

    private static void world(float[] sky) {
        glCallList(floors);
        boolean iso = !table();
        double edge = shown.fog[4] * 2.4 + Math.max(0, dist - 15) * 1.7 + 6; // the fog has swallowed everything behind it
        if (iso) through(true);
        for (int i = 0; i < BOXES.size(); i++) {
            Scene.Box b = shown.boxes.get(i);
            if (iso) {
                double hx = (b.x1 - b.x0) / 2, hz = (b.z1 - b.z0) / 2, l = Math.sqrt(hx * hx + hz * hz);
                if (Math.hypot(b.x0 + hx - fx, b.z0 + hz - fz) - l > edge * 1.5 || !onScreen(b.x0 + hx, (b.y0 + b.y1) / 2, b.z0 + hz, (b.door != null ? l * 3 : l) + (b.y1 - b.y0) / 2 + 0.3)) continue;
            }
            if (b.door != null) {
                float[] d = DOORS.computeIfAbsent(b.door, k -> new float[1]);
                d[0] += ((OPEN.contains(b.door) ? 1 : 0) - d[0]) * Math.min(1, dt * 5);
                boolean ax = b.x1 - b.x0 > b.z1 - b.z0;
                glPushMatrix();
                glTranslatef(b.x0, 0, b.z0);
                glRotatef(d[0] * 86 * (ax ? 1 : -1), 0, 1, 0);
                glTranslatef(-b.x0, 0, -b.z0);
                if (!OPEN.contains(b.door) && screen.hover.equals(b.door)) uni("tint", 1, 0.8F, 0.4F, 0.25F);
                glCallList(BOXES.get(i));
                uni("tint", 0, 0, 0, 0);
                glPopMatrix();
                continue;
            }
            glCallList(BOXES.get(i));
        }
        int n = 0;
        for (Scene.Prop p : shown.props) {
            n++;
            double mx = p.x - fx, mz = p.z - fz;
            if (iso && !p.type.equals("skyline") && Math.hypot(mx, mz) > shown.fog[4] * 2 + Math.max(0, dist - 15)) continue;
            if (iso && !onScreen(p.x, p.y + 1.5, p.z, 5 * Math.max(1, p.scale))) continue;
            if (iso) through(tall(p.type));
            if (p.type.equals("skyline")) continue;
            place(p.type, p.x, p.y, p.z, p.rot, p.scale, n, sky);
            if (p.type.equals("pyre") || p.type.equals("watcher")) {
                glPushMatrix();
                glTranslatef(p.x, p.y, p.z);
                glRotatef(p.rot, 0, 1, 0);
                blaze(p.type.equals("pyre") ? 0 : 1.15F);
                glPopMatrix();
            }
        }
        if (iso) through(false);
        for (Scene.Thing h : shown.things) {
            if (h.model.equals("watcher")) {
                if (KNOWN.contains(h.id)) mirage(h, sky);
                continue;
            }
            if (h.kind.equals("npc") || h.kind.equals("door") || !VISIBLE.contains(h.id) || iso && !KNOWN.contains(h.id)) continue;
            if (iso && !onScreen(h.x, shown.smooth(h.x, h.z) + 1, h.z, 5)) continue;
            boolean hot = screen.hover.equals(h.id);
            float pulse = 0.12F + 0.1F * (float) Math.sin(now * 4);
            boolean secretly = h.kind.equals("stash") || h.kind.equals("trap") || h.kind.equals("cache") && !USED.contains(h.id) && WodScreen.buffed("auspex");
            if (hot) uni("tint", 1, 0.8F, 0.4F, 0.35F);
            else if (secretly) uni("tint", 0.7F, 0.3F, 1, 0.25F + pulse);
            place(h.model, h.x, shown.smooth(h.x, h.z), h.z, h.rot, 1, 1, sky);
            uni("tint", 0, 0, 0, 0);
        }
        if (table()) {
            hall();
            return;
        }
        for (Puppet p : PUPPETS.values()) {
            if (!p.seen || !onScreen(p.x, p.y + 1 + p.lift, p.z, 3.5)) continue;
            glPushMatrix();
            if (p.dust() > 0.22F) {
                glPopMatrix();
                continue;
            }
            glTranslatef((float) p.x, (float) p.y, (float) p.z);
            boolean hot = screen.hover.equals("#" + p.id);
            glPushMatrix();
            shadow();
            glRotatef(p.yaw, 0, 1, 0);
            Models.flat = true;
            Models.draw(p, now);
            Models.flat = false;
            unshadow();
            glPopMatrix();
            glTranslatef(0, p.lift, 0);
            float turn = p.rise * p.rise;
            glRotatef(p.yaw + turn * 14, 0, 1, 0);
            if (p.rise > 0) { // both lie on the air, one upon the other, and are wrung like a rope
                glRotatef(-88, 1, 0, 0);
                glRotatef(turn * 38, 0, 1, 0);
                glTranslatef(0, -0.95F, p.model.equals("barabul") ? 0.3F : -0.1F * smooth(p.rise));
            }
            if (hot) uni("tint", p.side == 1 ? 1 : 0.9F, p.side == 1 ? 0.1F : 0.8F, p.side == 1 ? 0.1F : 0.5F, 0.3F);
            float[] am = shown.ambient;
            uni("amb", am[0] * 1.5F + 0.26F, am[1] * 1.5F + 0.25F, am[2] * 1.5F + 0.25F); // figures stand out of the dark
            if ((p.flags & 2) != 0) {
                uni("sieve", 1);
            }
            if (p.beast() && !p.down()) {
                uni("sieve", 1);
                uni("tint", 0.2F, 0, 0.03F, 1);
                Models.omen(p, now);
                uni("sieve", 0);
                Models.night();
            }
            if (p.model.equals("watcher")) { // not a colour but the want of one; in a fight the dark behind him stands up as well
                uni("tint", hot ? 0.12F : 0, hot ? 0.05F : 0, 0, 1);
                if (p.side == 1 && !p.down()) {
                    uni("sieve", 1);
                    glPushMatrix();
                    glTranslatef(0, 0, -0.9F);
                    float k = 1.9F + 0.08F * (float) Math.sin(now * 2.3);
                    glScalef(k, k, k);
                    Models.draw(p, now);
                    glPopMatrix();
                    uni("sieve", 0);
                }
            }
            if (p.model.equals("barabul")) uni("tint", 0, 0, 0, 1);
            if (p.dust() > 0) uni("sieve", 1);
            Models.draw(p, now);
            uni("sieve", 0);
            uni("tint", 0, 0, 0, 0);
            uni("amb", am[0], am[1], am[2]);
            glPopMatrix();
        }
        if (shown.name.equals("roof")) rotor();
    }

    /** Living fire over the rim of a barrel. */
    private static void blaze(float at) {
        uni("emit", 1);
        for (int i = 0; i < 2; i++) {
            float k = 1 + 0.16F * (float) Math.sin(now * 11 + i * 2) + 0.09F * (float) Math.sin(now * 17.3 + i);
            glPushMatrix();
            glTranslatef(0, 0.86F, at);
            glRotatef(now * 40 % 360 * (i == 0 ? 1 : -1) + i * 40, 0, 1, 0);
            glScalef(1 - i * 0.25F, k * (1 + i * 0.35F), 1 - i * 0.25F);
            Models.prop("blaze", 0, false);
            glPopMatrix();
        }
        uni("emit", 0);
    }

    private static final Puppet WATCHER = new Puppet();

    /** He was seen here; when he went. */
    private static boolean there;
    private static float goneAt = -9;

    /** Lights of the place; the fire of the mirage goes out with it. */
    private static List<float[]> burning() {
        List<float[]> l = new ArrayList<>(shown.lights);
        for (Scene.Thing h : shown.things) if (h.model.equals("watcher") && !VISIBLE.contains(h.id) && !there && now - goneAt > 0.8F) l.removeIf(q -> q[0] == (float) h.x && q[2] == (float) h.z);
        return l;
    }

    /** Chair, barrel and man; when somebody comes near, all of it trembles like hot air, is drawn upwards and is no more. */
    private static void mirage(Scene.Thing h, float[] sky) {
        if (VISIBLE.contains(h.id)) there = true;
        else if (there) {
            there = false;
            goneAt = now;
        }
        float a = there ? 0 : (now - goneAt) / 1.5F, y = shown.smooth(h.x, h.z);
        if (a >= 1) return;
        boolean hot = there && screen.hover.equals(h.id);
        glPushMatrix();
        if (a > 0) {
            uni("sieve", 1);
            glTranslatef((float) (h.x + Math.sin(now * 23) * 0.14 * a), y, (float) h.z);
            float k = 1 - a * a;
            glScalef(k, 1 + a * 1.3F, k);
            glTranslatef((float) -h.x, -y, (float) -h.z);
        }
        if (hot) uni("tint", 1, 0.55F, 0.15F, 0.22F);
        place(h.model, h.x, y, h.z, h.rot, 1, 1, sky);
        watcher(h, hot);
        uni("sieve", 0);
        glPopMatrix();
    }

    /** The one by the barrel: blacker than the night around him, and only his head moves. */
    private static void watcher(Scene.Thing h, boolean hot) {
        float y = shown.smooth(h.x, h.z);
        glPushMatrix();
        glTranslatef((float) h.x, y, (float) h.z);
        glRotatef(h.rot, 0, 1, 0);
        blaze(1.15F);
        Puppet m = mine(), p = WATCHER;
        p.id = 7;
        p.model = "watcher";
        p.sit = true;
        float g = m == null ? 0 : (float) Math.toDegrees(Math.atan2(m.x - h.x, m.z - h.z)) - h.rot;
        g = ((g % 360) + 540) % 360 - 180;
        p.gaze = Math.max(-115, Math.min(115, g));
        uni("tint", hot ? 0.16F : 0, hot ? 0.07F : 0, hot ? 0.02F : 0, 1);
        glTranslatef(0, -0.02F, 0);
        Models.draw(p, now);
        uni("tint", 0, 0, 0, 0);
        glPopMatrix();
    }

    /** The figure is pressed flat along the moonlight and drawn through a sieve. */
    private static void shadow() {
        BUF.clear();
        BUF.put(new float[] { 1, 0, 0, 0, 0.55F, 0, -0.5F, 0, 0, 0, 1, 0, 0, 0.035F, 0, 1 });
        BUF.flip();
        glMultMatrix(BUF);
        uni("tint", 0, 0, 0.02F, 1);
        uni("sieve", 1);
        uni("flatten", 1);
        Models.spill(2);
    }

    private static void unshadow() {
        Models.spill(0);
        uni("flatten", 0);
        uni("sieve", 0);
        uni("tint", 0, 0, 0, 0);
    }

    private static void place(String type, double x, double y, double z, float rot, float scale, int seed, float[] sky) {
        glPushMatrix();
        glTranslatef((float) x, (float) y, (float) z);
        glRotatef(rot, 0, 1, 0);
        glScalef(scale, scale, scale);
        if (type.equals("window")) {
            uni("emit", 0.75F);
            uni("tint", sky[0], sky[1], sky[2], 0.45F);
        }
        Models.prop(type, seed, false);
        if (type.equals("window")) uni("tint", 0, 0, 0, 0);
        uni("emit", 1);
        Models.prop(type, seed, true);
        uni("emit", 0);
        glPopMatrix();
    }

    private static void rotor() {
        glPushMatrix();
        glTranslatef(43.5F, 5, 20);
        glRotatef(now * 700 % 360, 0, 1, 0);
        tex("metal");
        color(0x505058);
        box(-4.4F, 0, -0.12F, 4.4F, 0.05F, 0.12F);
        box(-0.12F, 0, -4.4F, 0.12F, 0.05F, 4.4F);
        glPopMatrix();
    }

    private static void hall() {
        glPushMatrix();
        glTranslatef(12, 0.83F, 11.9F);
        uni("emit", 0.38F);
        Models.town();
        uni("emit", 0);
        glPopMatrix();
        GM.model = "gm";
        seated(GM, 12, 8.95, 0);
        if (state == null) return;
        int k = 0, n = seats();
        for (JsonElement e : state.getAsJsonArray("heroes")) {
            JsonObject h = e.getAsJsonObject();
            double[] s = seat(k++, n);
            int id = i(h, "i"), clan = i(h, "clan");
            Puppet p = SEATED.computeIfAbsent(id, q -> new Puppet());
            p.id = id * 13 + 3;
            p.sit = true;
            p.model = clan < 0 ? "hermit" : Hero.CLANS[clan];
            p.name = s(h, "name");
            p.x = s[0];
            p.z = s[1];
            p.hero = id;
            p.look = s(h, "look");
            if (id != i(state, "me") || leaving && now - flyAt > 0.5F) seated(p, s[0], s[1], (float) s[2]);
            // the sheet of paper before everybody
            glPushMatrix();
            double dx = 12 - s[0], dz = 11.9 - s[1], l = Math.hypot(dx, dz);
            glTranslatef((float) (s[0] + dx / l * 1.3), 0.835F, (float) (s[1] + dz / l * 1.22));
            glRotatef((float) s[2], 0, 1, 0);
            tex("skin");
            color(0xe8dcc0);
            box(-0.14F, -0.002F, -0.2F, 0.14F, 0.002F, 0.2F);
            glPopMatrix();
        }
        // needles of the places that can be chosen now
        for (String q : screen.places()) {
            float[] s = Models.spot(q);
            boolean hot = screen.hover.equals("place:" + q);
            glPushMatrix();
            glTranslatef(12 + s[0], 0.86F, 11.9F + s[1]);
            uni("emit", 1);
            tex("white");
            color(hot ? 0xffe080 : 0xe02020);
            limb(0, 0.004F, 0.004F, 0.3F, 0.012F, 0.012F, 0, 0);
            glTranslatef(0, 0.32F + 0.02F * (float) Math.sin(now * 3 + s[0]), 0);
            glRotatef(now * 60, 0, 1, 0);
            limb(-0.05F, 0.005F, 0.005F, 0, 0.06F, 0.06F, 0, 0);
            limb(0, 0.06F, 0.06F, 0.05F, 0.005F, 0.005F, 0, 0);
            uni("emit", 0);
            glPopMatrix();
        }
    }

    /** The others at the table that are drawn now. */
    static java.util.List<Puppet> seatedNow() {
        java.util.List<Puppet> l = new java.util.ArrayList<>();
        for (JsonElement e : state.getAsJsonArray("heroes")) {
            int id = i(e.getAsJsonObject(), "i");
            Puppet p = SEATED.get(id);
            if (p != null && id != i(state, "me")) l.add(p);
        }
        return l;
    }

    private static void seated(Puppet p, double x, double z, float yaw) {
        glPushMatrix();
        glTranslatef((float) x, 0, (float) z);
        glRotatef(yaw, 0, 1, 0);
        Models.prop("chair", 0, false);
        Models.draw(p, now);
        glPopMatrix();
    }

    private static void bit(double x, double y, double z, float s) {
        double a = Math.toRadians(yaw);
        float rx = (float) Math.cos(a) * s, rz = (float) -Math.sin(a) * s;
        glVertex3f((float) x - rx, (float) y - s, (float) z - rz);
        glVertex3f((float) x + rx, (float) y - s, (float) z + rz);
        glVertex3f((float) x + rx, (float) y + s, (float) z + rz);
        glVertex3f((float) x - rx, (float) y + s, (float) z - rz);
    }

    /** Shapes of the disciplines. Those of the chiefs are wider. */
    private static void power(Fx f, float a, float g, Random r) {
        double wide = f.n > 0 ? 1.9 : 1, dx = f.tx - f.x, dz = f.tz - f.z;
        boolean far = f.tx != f.x || f.tz != f.z;
        double cx = far ? f.tx : f.x, cz = far ? f.tz : f.z;
        float cg = ground(cx, cz);
        int dark = f.color >> 1 & 0x7f7f7f;
        switch (f.shape) {
            case "quake": // stones fly up, cracks run away
                for (int k = 0; k < 3; k++) ring(cx, cz, Math.max(0.1, a * 5 * wide - k * 0.7), 0.16, k == 0 ? f.color : dark);
                glBegin(GL_QUADS);
                for (int k = 0; k < 40; k++) {
                    double b = r.nextDouble() * 6.28, d = 0.4 + r.nextDouble() * 2.6 * wide, y = (2 + r.nextDouble() * 3) * a - 5 * a * a;
                    color(k % 3 == 0 ? f.color : 0x6a5a50);
                    if (y > 0) bit(cx + Math.sin(b) * d, cg + y, cz + Math.cos(b) * d, 0.05F + 0.06F * r.nextFloat());
                }
                glEnd();
                return;
            case "flash": // white light and sparks
                if (a < 0.5F) {
                    glBegin(GL_QUADS);
                    color(f.color);
                    for (int k = 0; k < 3; k++) bit(cx, cg + 1.2, cz, (0.9F - k * 0.2F) * (float) wide * (1 - a * 2) * 0.6F);
                    glEnd();
                }
                glLineWidth(2);
                glBegin(GL_LINES);
                for (int k = 0; k < 26; k++) {
                    double b = r.nextDouble() * 6.28, up = r.nextDouble() * 1.6 - 0.4, u = a * 5 * wide, v = u + 0.8;
                    if (a > 0.9F) break;
                    color(k % 2 == 0 ? f.color : 0xfff4d0);
                    glVertex3f((float) (cx + Math.sin(b) * u), (float) (cg + 1.2 + up * a * 2), (float) (cz + Math.cos(b) * u));
                    glVertex3f((float) (cx + Math.sin(b) * v), (float) (cg + 1.2 + up * a * 2.4), (float) (cz + Math.cos(b) * v));
                }
                glEnd();
                return;
            case "chains": // rings close around the one it holds
                for (int k = 0; k < 3; k++) {
                    double y = 0.4 + k * 0.5, q = Math.max(0.45, 1.8 - a * 2.4);
                    glBegin(GL_QUADS);
                    color(k == 1 ? 0xffffff : f.color);
                    for (int i = 0; i < 18; i++) {
                        double b = i * 0.349 + a * (k % 2 == 0 ? 3 : -3);
                        bit(cx + Math.sin(b) * q, cg + y, cz + Math.cos(b) * q, 0.045F);
                    }
                    glEnd();
                }
                break;
            case "beam":
                break;
            case "drops": // blood goes through the air, from the wound to the one who drinks
                glBegin(GL_QUADS);
                for (int k = 0; k < 46; k++) {
                    double t = (a * 1.1 + r.nextDouble()) % 1, b = r.nextDouble() * 6.28, y = 1.2 + Math.sin(t * 3.14) * 0.9;
                    color(k % 3 == 0 ? 0xff3040 : f.color);
                    if (far) bit(cx - dx * t + Math.sin(b) * 0.14, cg + y, cz - dz * t + Math.cos(b) * 0.14, 0.03F + 0.035F * r.nextFloat());
                    else bit(cx + Math.sin(b + a * 2) * (0.5 + t) * wide, cg + 2.2 - t * 2, cz + Math.cos(b + a * 2) * (0.5 + t) * wide, 0.05F);
                }
                glEnd();
                ring(cx, cz, 0.5 + a * 0.6, 0.12, dark);
                return;
            case "swarm": // small dark bodies with red eyes
                glBegin(GL_QUADS);
                for (int k = 0; k < 44; k++) {
                    double b = r.nextDouble() * 6.28 + a * (6 + r.nextInt(5)), d = (0.3 + r.nextDouble() * 1.8) * wide, y = k % 2 == 0 ? 0.12 + Math.abs(Math.sin(a * 9 + k)) * 0.2 : 0.8 + r.nextDouble() * 1.6;
                    color(k % 5 == 0 ? 0xd02020 : k % 2 == 0 ? f.color : 0x1a1418);
                    bit(cx + Math.sin(b) * d, cg + y, cz + Math.cos(b) * d, k % 5 == 0 ? 0.025F : 0.09F);
                }
                glEnd();
                return;
            case "cloud":
                glBegin(GL_QUADS);
                for (int k = 0; k < 40; k++) {
                    double b = r.nextDouble() * 6.28 + a, d = r.nextDouble() * (0.4 + a) * wide;
                    color(k % 3 == 0 ? f.color : dark);
                    bit(cx + Math.sin(b) * d, cg + 0.1 + r.nextDouble() * 1.9, cz + Math.cos(b) * d, 0.2F * (1 - a / 1.5F) * (0.5F + r.nextFloat()));
                }
                glEnd();
                return;
            case "ring":
                for (int k = 0; k < 6; k++) ring(cx, cz, Math.max(0.1, a * 7 - k * 0.8), 0.05, k % 2 == 0 ? f.color : 0xffffff);
                return;
            default: // rise: a column of light and marks going up
                ring(cx, cz, 0.7 * wide, 0.1, f.color);
                glBegin(GL_QUADS);
                for (int k = 0; k < 34; k++) {
                    double b = r.nextDouble() * 6.28 + a * 3, t = (a * 0.9 + r.nextDouble()) % 1;
                    color(k % 4 == 0 ? 0xffffff : f.color);
                    bit(cx + Math.sin(b) * 0.6 * wide * (1 - t * 0.5), cg + t * 2.6, cz + Math.cos(b) * 0.6 * wide * (1 - t * 0.5), 0.05F * (1 - (float) t * 0.6F));
                }
                glEnd();
        }
        if (far) { // the way it went
            glBegin(GL_QUADS);
            for (int k = 0; k < 40; k++) {
                double t = k / 40.0, w = Math.sin(t * 14 + a * 16) * 0.12;
                if (t > a * 2.6 || t < a * 1.4 - 0.7) continue;
                color(k % 3 == 0 ? 0xffffff : f.color);
                bit(f.x + dx * t + w, g + 1.3 + w, f.z + dz * t - w, 0.06F * (float) Math.max(0.2, 1 - a * 0.6));
            }
            glEnd();
            if (a > 0.3F) ring(cx, cz, 0.3 + (a - 0.3) * 1.4, 0.1, f.color);
        }
    }

    private static void ring(double x, double z, double r, double w, int color) {
        color(color);
        glBegin(GL_QUADS);
        glNormal3f(0, 1, 0);
        int n = 40;
        for (int i = 0; i < n; i++) {
            if (r > 2 && i % 2 == 1) continue;
            for (int k = 0; k < 4; k++) {
                double a = (i + (k == 1 || k == 2 ? 1 : 0)) * Math.PI * 2 / n, q = k > 1 ? r - w : r, px = x + Math.sin(a) * q, pz = z + Math.cos(a) * q;
                glVertex3f((float) px, ground(px, pz) + 0.06F, (float) pz);
            }
        }
        glEnd();
    }

    private static void effects() {
        uni("emit", 1);
        tex("white");
        if (!table()) gore();
        for (int i = 0; i < FX.size(); i++) {
            Fx f = FX.get(i);
            float a = now - f.start;
            if (a > 5) {
                FX.remove(i--);
                continue;
            }
            float g = ground(f.x, f.z);
            Random r = new Random(Float.floatToIntBits(f.start) + f.id);
            glNormal3f(0, 1, 0);
            if (f.kind.equals("hit") && a < 0.9F) {
                glBegin(GL_QUADS);
                for (int k = 0; k < 16; k++) {
                    double b = r.nextDouble() * 6.28, v = 0.5 + r.nextDouble() * 2, u = 1 + r.nextDouble() * 2.6;
                    color(k % 3 == 0 ? 0xd01020 : 0x7a0810);
                    bit(f.x + Math.sin(b) * v * a, Math.max(g + 0.04, g + 1.2 + u * a - 6 * a * a), f.z + Math.cos(b) * v * a, 0.045F + 0.03F * r.nextFloat());
                }
                glEnd();
            } else if (f.kind.equals("shot") && a < 0.12F) {
                glLineWidth(2);
                glBegin(GL_LINES);
                color(0xfff0a0);
                glVertex3f((float) f.x, g + 1.4F, (float) f.z);
                glVertex3f((float) f.tx, ground(f.tx, f.tz) + 1.2F, (float) f.tz);
                glEnd();
            } else if (f.kind.equals("fire") && a < 2.6F) {
                glBegin(GL_QUADS);
                for (int k = 0; k < 46; k++) {
                    double b = r.nextDouble() * 6.28, d = Math.sqrt(r.nextDouble()) * 2.4, o = (a * (1 + r.nextDouble()) + r.nextDouble()) % 1;
                    color(o < 0.3 ? 0xffe060 : o < 0.65 ? 0xff7a18 : 0x902010);
                    bit(f.x + Math.sin(b) * d, g + 0.1 + o * 1.3, f.z + Math.cos(b) * d, (float) (0.16 * (1 - o) * (2.6 - a)));
                }
                glEnd();
            } else if (f.kind.equals("disc") && a < 1.3F) {
                for (int k = 0; k < 3; k++) ring(f.x, f.z, Math.max(0.1, a * 3.4 - k * 0.4), 0.09, f.color);
                glBegin(GL_QUADS);
                color(f.color);
                for (int k = 0; k < 22; k++) {
                    double b = r.nextDouble() * 6.28 + a * 5, d = 0.8 - a * 0.4, o = (a + r.nextDouble()) % 1;
                    bit(f.x + Math.sin(b) * d, g + o * 2.2, f.z + Math.cos(b) * d, 0.035F);
                    double q = Math.min(1, a * 1.6 + r.nextDouble() * 0.2);
                    if (f.tx != f.x) bit(f.x + (f.tx - f.x) * q + (r.nextDouble() - 0.5) * 0.4, g + 1.3 + (r.nextDouble() - 0.5) * 0.5, f.z + (f.tz - f.z) * q, 0.05F);
                }
                glEnd();
            } else if (f.kind.equals("power") && a < 1.5F) {
                power(f, a, g, r);
            } else if (f.kind.equals("mark") && a < 0.8F) {
                ring(f.x, f.z, 0.5 - a * 0.45, 0.08, f.color);
                ring(f.x, f.z, 0.2, 0.05, f.color);
            }
        }
        if (!table()) {
            Puppet m = mine();
            JsonObject f = fight();
            if (f != null) {
                Puppet c = PUPPETS.get(i(f, "cur"));
                if (c != null) ring(c.x, c.z, 0.62, 0.09, c.side == 1 ? 0xe02020 : 0xe0c060);
                if (myTurn() && m != null) {
                    float mv = f.get("move")
                        .getAsFloat();
                    if (mv > 0.4F && m.moving < 0.1F) ring(m.x, m.z, mv, 0.1, 0x9a7a40);
                    int[] sight = screen.aimed();
                    Puppet t = sight == null ? null : PUPPETS.get(Integer.parseInt(screen.hover.substring(1)));
                    if (t != null) { // the line of fire, and the place where something stands in its way
                        double l = Math.max(0.1, Math.hypot(t.x - m.x, t.z - m.z)), y0 = ground(m.x, m.z) + 1.4, y1 = ground(t.x, t.z) + 1.1, stop = sight[0] == 3 ? Math.min(1, shown.stop(m.x, m.z, t.x, t.z)) : 1;
                        glBegin(GL_QUADS);
                        for (double k = 0.5; k < l - 0.3; k += 0.28) {
                            if (k / l > stop) break;
                            color(WodScreen.sightColor(sight));
                            bit(m.x + (t.x - m.x) * k / l, y0 + (y1 - y0) * k / l, m.z + (t.z - m.z) * k / l, 0.045F);
                        }
                        if (stop < 1) for (int k = -4; k <= 4; k++) { // a cross on the wall
                            double x = m.x + (t.x - m.x) * stop, y = y0 + (y1 - y0) * stop, z = m.z + (t.z - m.z) * stop, q = Math.toRadians(yaw), e = k * 0.07;
                            color(0xff4030);
                            bit(x + Math.cos(q) * e, y + e, z - Math.sin(q) * e, 0.05F);
                            bit(x + Math.cos(q) * e, y - e, z - Math.sin(q) * e, 0.05F);
                        }
                        glEnd();
                        ring(t.x, t.z, 0.55, 0.08, WodScreen.sightColor(sight));
                    }
                    if (screen.ground != null && m.moving < 0.1F && screen.hover.isEmpty()) {
                        double px = m.x, pz = m.z, left = mv;
                        glBegin(GL_QUADS);
                        for (float[] q : screen.route()) {
                            double l = Math.hypot(q[0] - px, q[1] - pz);
                            for (double k = 0.3; k < l; k += 0.4) {
                                double x = px + (q[0] - px) * k / l, z = pz + (q[1] - pz) * k / l;
                                color(k < left ? 0xf0d890 : 0x802020);
                                bit(x, ground(x, z) + 0.12, z, 0.055F);
                            }
                            left -= l;
                            px = q[0];
                            pz = q[1];
                        }
                        glEnd();
                    }
                }
            } else if (m != null) ring(m.x, m.z, 0.45, 0.05, 0x807050);
            if (shown.rain) {
                Random r = new Random((int) (now * 14));
                glLineWidth(1);
                glBegin(GL_LINES);
                for (int k = 0; k < 420; k++) {
                    double x = fx + (r.nextDouble() - 0.5) * 34, z = fz + (r.nextDouble() - 0.5) * 34;
                    if (under(x, z)) continue;
                    double y = fy + r.nextDouble() * 9;
                    color(0x6a7a98);
                    glVertex3f((float) x, (float) y, (float) z);
                    glVertex3f((float) x + 0.05F, (float) y + 0.7F, (float) z);
                }
                glEnd();
            }
            if ("forest metro womb morgue".contains(shown.name)) { // motes in the light
                glBegin(GL_QUADS);
                Random r = new Random(4);
                color(shown.name.equals("womb") ? 0xc06050 : 0x8090a0);
                for (int k = 0; k < 60; k++) bit(fx + ((r.nextDouble() * 24 + now * 0.3) % 24) - 12, fy + 0.4 + r.nextDouble() * 3 + Math.sin(now + k) * 0.2, fz + r.nextDouble() * 24 - 12, 0.018F);
                glEnd();
            }
        }
        uni("emit", 0);
    }

    /** No rain falls inside the houses. */
    private static boolean under(double x, double z) {
        if (shown.name.equals("roof")) return x < 13;
        String t = "asphalt";
        for (Scene.Floor f : shown.floors) if (x > f.x0 && x < f.x1 && z > f.z0 && z < f.z1) t = f.tex;
        return !"asphalt sidewalk gravel grass dirt water".contains(t);
    }

    /** Window coordinates of a point, or null when it is behind the camera. */
    static float[] project(double x, double y, double z) {
        float[] m = MATRIX;
        double w = m[3] * x + m[7] * y + m[11] * z + m[15];
        if (w < 0.05) return null;
        double a = (m[0] * x + m[4] * y + m[8] * z + m[12]) / w, b = (m[1] * x + m[5] * y + m[9] * z + m[13]) / w;
        return new float[] { (float) (a + 1) / 2 * MC.displayWidth, (float) (1 - b) / 2 * MC.displayHeight, (float) w };
    }

    /** The floor under the cursor. */
    static double[] pick(int mx, int my) {
        double dx = lx - ex, dy = ly - ey, dz = lz - ez, l = Math.sqrt(dx * dx + dy * dy + dz * dz);
        dx /= l;
        dy /= l;
        dz /= l;
        double rl = Math.hypot(dx, dz), rx = -dz / rl, rz = dx / rl;
        double ux = -rz * dy, uy = rz * dx - rx * dz, uz = rx * dy;
        double t = Math.tan(Math.toRadians(fov) / 2), a = (mx * 2.0 / MC.displayWidth - 1) * t * MC.displayWidth / MC.displayHeight, b = (1 - my * 2.0 / MC.displayHeight) * t;
        double vx = dx + rx * a + ux * b, vy = dy + uy * b, vz = dz + rz * a + uz * b;
        if (vy > -0.01) return null;
        double y = fy, x = 0, z = 0;
        for (int i = 0; i < 8; i++) {
            double k = (y - ey) / vy;
            x = ex + vx * k;
            z = ez + vz * k;
            y += (shown.smooth(x, z) - y) * 0.6;
        }
        return new double[] { x, z };
    }
}
