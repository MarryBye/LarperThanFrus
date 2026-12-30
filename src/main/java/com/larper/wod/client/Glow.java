package com.larper.wod.client;

import static com.larper.wod.client.Gfx.*;
import static com.larper.wod.client.WodClient.*;
import static org.lwjgl.opengl.GL11.*;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;

import net.minecraft.client.shader.Framebuffer;

import com.larper.wod.Wod;
import com.larper.wod.game.Scene;

/** Light that can be seen in the air: cones under the lamps, windows, headlights, the beams of a club, steam; and the last pass over the picture. */
final class Glow {

    private static final String NOISE = "float h2(vec2 p){ return fract(sin(dot(p,vec2(12.98,78.23)))*43758.5); } float vn(vec2 p){ vec2 i=floor(p), f=fract(p); f=f*f*(3.0-2.0*f); return mix(mix(h2(i),h2(i+vec2(1.0,0.0)),f.x),mix(h2(i+vec2(0.0,1.0)),h2(i+vec2(1.0,1.0)),f.x),f.y); }\n";
    private static final String V = "#version 120\nvarying vec3 p, n, c; varying vec2 uv; void main(){ vec4 w=gl_ModelViewMatrix*gl_Vertex; p=w.xyz; n=mat3(gl_ModelViewMatrix)*gl_Normal; c=gl_Color.rgb; uv=gl_MultiTexCoord0.xy; gl_Position=gl_ProjectionMatrix*w; }";
    /** kind 0: the side of a cone, uv.x along it; 1: a sheet that fades to its edges; 2: a round spot. */
    private static final String F = "#version 120\nvarying vec3 p, n, c; varying vec2 uv; uniform vec3 eye, focus; uniform float time, kind, far;\n" + NOISE
        + "void main(){ float a; if(kind<0.5){ float f=abs(dot(normalize(n),normalize(eye-p))); a=f*f*pow(max(0.0,1.0-uv.x),1.25)*min(1.0,uv.x*14.0+0.35); a*=0.62+0.55*vn(p.xz*0.9+vec2(time*0.35,p.y*1.4-time*0.2)); }\n"
        + " else if(kind<1.5){ float e=1.0-abs(uv.y*2.0-1.0); a=pow(max(0.0,1.0-uv.x),1.4)*smoothstep(0.0,0.5,e); }\n"
        + " else { float d=length(uv); a=max(0.0,1.0-d); a*=a; }\n"
        + " a*=1.0-smoothstep(far*0.55,far,distance(p.xz,focus.xz)); gl_FragColor=vec4(c*a,0.0); }";
    private static final String Q = "#version 120\nvarying vec2 uv; void main(){ uv=gl_MultiTexCoord0.xy; gl_Position=gl_ModelViewProjectionMatrix*gl_Vertex; }";
    /** Only what is bright, blurred along one side. */
    private static final String BLUR = "#version 120\nvarying vec2 uv; uniform sampler2D tex; uniform vec2 dir; uniform float cut;\n"
        + "vec3 g(vec2 q){ vec3 c=texture2D(tex,q).rgb; float m=max(c.r,max(c.g,c.b)); return c*max(0.0,m-cut)/max(m,0.001); }\n"
        + "void main(){ vec3 s=g(uv)*0.2; s+=(g(uv+dir*1.4)+g(uv-dir*1.4))*0.17; s+=(g(uv+dir*3.3)+g(uv-dir*3.3))*0.125; s+=(g(uv+dir*5.3)+g(uv-dir*5.3))*0.07; s+=(g(uv+dir*7.6)+g(uv-dir*7.6))*0.035; gl_FragColor=vec4(s,1.0); }";
    /** Enlarges with soft seams between the points instead of coarse squares; glow, a colder dark, darker corners, a little grain. */
    private static final String LAST = "#version 120\nvarying vec2 uv; uniform sampler2D tex, soft; uniform vec4 size; uniform vec2 rim; uniform float time, mood;\n"
        + "void main(){ vec2 p=uv*size.xy, i=floor(p-0.5)+0.5, f=p-i, k=max(vec2(1.0),size.zw); f=clamp((f-0.5)*k+0.5,0.0,1.0); vec3 c=texture2D(tex,(i+f)/size.xy).rgb;\n"
        + " vec3 b=texture2D(soft,uv/rim).rgb; vec2 v=uv/(rim)-0.5; if(mood>0.5){ c+=b*0.85; float l=dot(c,vec3(0.3,0.59,0.11)); c=mix(c,c*vec3(0.92,0.99,1.1),1.0-smoothstep(0.0,0.45,l)); c=mix(vec3(l),c,1.1); c*=1.0-dot(v,v)*0.62; }\n"
        + " float g=fract(sin(dot(floor(gl_FragCoord.xy)+fract(time)*61.0,vec2(12.98,78.23)))*43758.5)-0.5; c+=g*0.012; gl_FragColor=vec4(c,1.0); }";

    private static int beam, blur, last;
    private static boolean broken;
    private static Framebuffer a, b;

    /** One lamp of the street: where the light leaves it, its colour, how it burns. */
    private static final class Lamp {

        float x, y, z, r, g, b;
        float[] light;
    }

    private static final List<Lamp> LAMPS = new ArrayList<>();
    private static final List<float[]> PANES = new ArrayList<>(), GRATES = new ArrayList<>(), DISCO = new ArrayList<>(), DJ = new ArrayList<>(), LIT = new ArrayList<>();
    private static float[] car;
    /** Lamps of the street nobody has mended. */
    static final Set<Scene.Prop> DEAD = new HashSet<>();
    /** The night is darker between the lamps than it was drawn before. */
    static float dim = 1;
    static boolean outside;

    private Glow() {}

    static final int[] WARM = { 0xffc070, 0xffb060, 0xf0c890, 0x88a8ff, 0xffd8a0, 0xff9a58, 0xffc880, 0xc8d8f0 };

    /** Sorts the lights of a place: those of the lamps shine down in a cone, some do not shine at all. */
    static void load(Scene s) {
        LAMPS.clear();
        PANES.clear();
        GRATES.clear();
        DISCO.clear();
        DJ.clear();
        LIT.clear();
        DEAD.clear();
        car = null;
        outside = s.rain || "metro forest morgue".contains(s.name);
        dim = s.name.equals("elysium") || s.name.equals("womb") || s.name.equals("hearth") ? 1 : s.rain ? 0.92F : 0.95F;
        List<Scene.Prop> posts = new ArrayList<>();
        int n = 0;
        for (Scene.Prop p : s.props) {
            n++;
            float sin = (float) Math.sin(Math.toRadians(p.rot)), cos = (float) Math.cos(Math.toRadians(p.rot));
            if (p.type.equals("lamp")) posts.add(p);
            else if (p.type.equals("grate")) GRATES.add(new float[] { p.x, p.y, p.z });
            else if (p.type.equals("dj")) DJ.add(new float[] { p.x, p.y + 1.7F, p.z, sin, cos });
            else if (p.type.equals("panelit")) {
                int c = WARM[n % Street.KINDS];
                float r = (c >> 16 & 255) / 255F, g = (c >> 8 & 255) / 255F, l = (c & 255) / 255F;
                PANES.add(new float[] { p.x, p.y, p.z, sin, cos, r, g, l, n % Street.KINDS });
                LIT.add(new float[] { p.x + sin * 0.7F, p.y + 0.5F, p.z + cos * 0.7F, r * 0.62F, g * 0.62F, l * 0.62F, 3.6F, 0 });
            }
        }
        for (float[] l : s.lights) {
            Scene.Prop post = null;
            for (Scene.Prop p : posts) if (Math.abs(p.x - l[0]) < 0.4F && Math.abs(p.z - l[2]) < 0.9F) post = p;
            if (post == null) {
                if (l[7] == 2) DISCO.add(l);
                LIT.add(l);
                continue;
            }
            Random r = new Random((long) (post.x * 131 + post.z * 977) + s.name.hashCode());
            if (r.nextInt(6) == 0 && Math.hypot(post.x - s.spawnX, post.z - s.spawnZ) > 9) {
                DEAD.add(post);
                continue;
            }
            Lamp q = new Lamp();
            boolean cold = r.nextInt(4) == 0;
            q.x = post.x + (float) Math.sin(Math.toRadians(post.rot)) * 0.78F;
            q.z = post.z + (float) Math.cos(Math.toRadians(post.rot)) * 0.78F;
            q.y = post.y + 3.7F;
            q.r = cold ? 0.72F : 1;
            q.g = cold ? 0.86F : 0.74F;
            q.b = cold ? 1 : 0.42F;
            q.light = new float[] { q.x, q.y, q.z, q.r * 2.1F, q.g * 2.1F, q.b * 2.1F, 9.5F, l[7] == 1 ? 1 : 0, 0, -1, 0, 0.6F };
            LAMPS.add(q);
            LIT.add(q.light);
        }
        for (Scene.Prop p : posts) { // a post without a light of its own is a dead one
            boolean lit = DEAD.contains(p);
            for (Lamp q : LAMPS) lit |= Math.hypot(q.x - p.x, q.z - p.z) < 1;
            if (!lit) DEAD.add(p);
        }
        for (Scene.Thing t : s.things) if (t.kind.equals("exit") && t.model.equals("car")) car = new float[] { t.x, s.height(t.x, t.z), t.z, (float) Math.toRadians(t.rot) };
        if (car != null) LIT.add(new float[] { car[0] + (float) Math.sin(car[3]) * 2.1F, car[1] + 0.8F, car[2] + (float) Math.cos(car[3]) * 2.1F, 1.7F, 1.55F, 1.2F, 9, 0, (float) Math.sin(car[3]), -0.13F, (float) Math.cos(car[3]), 0.86F });
    }

    static List<float[]> lights() {
        List<float[]> l = new ArrayList<>(LIT);
        for (float[] d : DISCO) for (int i = 0; i < 4; i++) {
            float[] v = swing(i);
            int c = hue(i);
            l.add(new float[] { d[0], 3.6F, d[2], (c >> 16 & 255) / 85F, (c >> 8 & 255) / 85F, (c & 255) / 85F, 9, 0, v[0], v[1], v[2], 0.945F });
        }
        return l;
    }

    private static int hue(int i) {
        int[] all = { 0xff2070, 0x3050ff, 0xa030ff, 0x20d0c0, 0xff7020 };
        return all[(i + (int) (now / 3.7F)) % 5];
    }

    /** Where a head under the ceiling of the club looks now. */
    private static float[] swing(int i) {
        double a = now * (0.7 + i * 0.13) + i * 1.7, w = 0.55 + 0.35 * Math.sin(now * 0.9 + i * 2), l = Math.sqrt(1 + w * w);
        return new float[] { (float) (Math.sin(a) * w / l), (float) (-1 / l), (float) (Math.cos(a) * w / l) };
    }

    private static int program(String v, String f) {
        int p = Gfx.link(v, f);
        return p;
    }

    private static boolean ready() {
        if (broken || Gfx.program <= 0) return false;
        if (beam == 0) try {
            beam = program(V, F);
            blur = program(Q, BLUR);
            last = program(Q, LAST);
        } catch (Exception e) {
            broken = true;
            Wod.LOG.error("No glow, the picture stays plain", e);
            return false;
        }
        return true;
    }

    private static void kind(float k) {
        Gfx.set(beam, "kind", k);
    }

    private static void tint(float r, float g, float b, float k) {
        glColor3f(Math.min(1, r * k), Math.min(1, g * k), Math.min(1, b * k));
    }

    /** The side of a cone from a point along a direction. */
    private static void cone(double x, double y, double z, double dx, double dy, double dz, double len, double r0, double r1) {
        double hx = Math.abs(dy) > 0.9 ? 1 : 0, hy = Math.abs(dy) > 0.9 ? 0 : 1; // two sides across
        double ux = dy * 0 - dz * hy, uy = dz * hx - dx * 0, uz = dx * hy - dy * hx, l = Math.sqrt(ux * ux + uy * uy + uz * uz);
        ux /= l;
        uy /= l;
        uz /= l;
        double vx = dy * uz - dz * uy, vy = dz * ux - dx * uz, vz = dx * uy - dy * ux;
        int n = 20;
        glBegin(GL_QUAD_STRIP);
        for (int i = 0; i <= n; i++) {
            double a = i * Math.PI * 2 / n, c = Math.cos(a), s = Math.sin(a), nx = ux * c + vx * s, ny = uy * c + vy * s, nz = uz * c + vz * s;
            glNormal3f((float) nx, (float) ny, (float) nz);
            glTexCoord2f(0, 0);
            glVertex3f((float) (x + nx * r0), (float) (y + ny * r0), (float) (z + nz * r0));
            glTexCoord2f(1, 0);
            glVertex3f((float) (x + dx * len + nx * r1), (float) (y + dy * len + ny * r1), (float) (z + dz * len + nz * r1));
        }
        glEnd();
    }

    /** A round spot that looks at the eye. */
    private static void halo(double x, double y, double z, double s) {
        double a = Math.toRadians(Stage.yaw), p = Math.toRadians(Stage.pitch), rx = Math.cos(a) * s, rz = -Math.sin(a) * s, ux = -Math.sin(a) * Math.sin(p) * s, uy = Math.cos(p) * s, uz = -Math.cos(a) * Math.sin(p) * s;
        glBegin(GL_QUADS);
        for (int i = 0; i < 4; i++) {
            int u = i == 0 || i == 3 ? -1 : 1, v = i < 2 ? -1 : 1;
            glTexCoord2f(u, v);
            glVertex3f((float) (x + rx * u + ux * v), (float) (y + uy * v), (float) (z + rz * u + uz * v));
        }
        glEnd();
    }

    static void headlights(double x, double y, double z, double turn, double w, double k) {
        double dx = Math.sin(turn), dz = Math.cos(turn);
        for (int s = -1; s <= 1; s += 2) {
            tint(1, 0.92F, 0.72F, (float) (0.3 * k));
            kind(0);
            cone(x + dz * w * s, y, z - dx * w * s, dx * 0.993, -0.115, dz * 0.993, 6.6, 0.1, 1.25);
            tint(1, 0.94F, 0.8F, (float) (0.8 * k));
            kind(2);
            halo(x + dz * w * s + dx * 0.08, y, z - dx * w * s + dz * 0.08, 0.5);
        }
    }

    /** Everything that shines through the air; called with the picture still bound. */
    static void draw(double ex, double ey, double ez, double fx, double fy, double fz, float far, boolean flying) {
        if (!ready()) return;
        glDepthMask(false);
        glEnable(GL_BLEND);
        glBlendFunc(GL_ONE, GL_ONE);
        glDisable(GL_CULL_FACE);
        org.lwjgl.opengl.GL20.glUseProgram(beam);
        Gfx.set(beam, "eye", (float) ex, (float) ey, (float) ez);
        Gfx.set(beam, "focus", (float) fx, (float) fy, (float) fz);
        Gfx.set(beam, "time", now % 1000);
        Gfx.set(beam, "far", far);
        for (Lamp q : LAMPS) {
            if (Math.hypot(q.x - fx, q.z - fz) > far) continue;
            float all = Gfx.flicker(q.light, now), k = all * (1 - 0.62F * Light.slot(q.light)[1]); // where the light itself knows the shadows the drawn cone steps back
            tint(q.r, q.g, q.b, 0.52F * k);
            kind(0);
            cone(q.x, q.y, q.z, 0, -1, 0, 3.75, 0.16, 3.1);
            tint(q.r, q.g, q.b, 0.26F * k);
            cone(q.x, q.y, q.z, 0, -1, 0, 3.75, 0.1, 1.9);
            tint(q.r, q.g, q.b, 0.62F * all);
            kind(2);
            halo(q.x, q.y - 0.05, q.z, 0.85);
        }
        for (float[] w : PANES) {
            if (Math.hypot(w[0] - fx, w[2] - fz) > far) continue;
            float k = w[8] == 3 ? 0.7F + 0.3F * (float) Math.sin(now * 7 + Math.sin(now * 3.1) * 4) : 1, sx = w[4], sz = -w[3], ox = w[3], oz = w[4]; // a screen in a dark room is restless
            float x = w[0] + ox * 0.06F, z = w[2] + oz * 0.06F, y0 = w[1] + 0.05F, y1 = w[1] + 1.35F, g = w[1] - 1.05F + 0.05F, a = 0.55F, d = 0.95F, near = 0.7F, wide = 2.9F;
            tint(w[5], w[6], w[7], 0.26F * k);
            kind(1);
            glNormal3f(0, 1, 0);
            glBegin(GL_QUADS); // on the pavement
            glTexCoord2f(0.1F, 0);
            glVertex3f(x + ox * near - sx * a, g, z + oz * near - sz * a);
            glTexCoord2f(0.1F, 1);
            glVertex3f(x + ox * near + sx * a, g, z + oz * near + sz * a);
            glTexCoord2f(1, 1);
            glVertex3f(x + ox * wide + sx * d, g, z + oz * wide + sz * d);
            glTexCoord2f(1, 0);
            glVertex3f(x + ox * wide - sx * d, g, z + oz * wide - sz * d);
            glEnd();
            tint(w[5], w[6], w[7], 0.075F * k);
            glBegin(GL_QUADS); // and in the air, in slices
            for (int i = 0; i < 5; i++) {
                float t = i / 4F * 2 - 1, u = 0.5F + t * 0.3F;
                glTexCoord2f(0, u);
                glVertex3f(x + sx * a * t, y1, z + sz * a * t);
                glTexCoord2f(0, u);
                glVertex3f(x + sx * a * t, y0, z + sz * a * t);
                glTexCoord2f(1, u);
                glVertex3f(x + ox * near + sx * a * t, g, z + oz * near + sz * a * t);
                glTexCoord2f(1, u);
                glVertex3f(x + ox * wide + sx * d * t, g, z + oz * wide + sz * d * t);
            }
            glEnd();
        }
        for (float[] d : DISCO) {
            if (Math.hypot(d[0] - fx, d[2] - fz) > far + 4) continue;
            for (int i = 0; i < 4; i++) {
                float[] v = swing(i);
                int c = hue(i);
                double len = -3.6 / v[1];
                tint((c >> 16 & 255) / 255F, (c >> 8 & 255) / 255F, (c & 255) / 255F, 0.5F);
                kind(0);
                cone(d[0], 3.6, d[2], v[0], v[1], v[2], len * 1.12, 0.06, 0.95);
                tint((c >> 16 & 255) / 255F, (c >> 8 & 255) / 255F, (c & 255) / 255F, 0.7F);
                kind(2);
                halo(d[0], 3.6, d[2], 0.45);
            }
        }
        if (!DISCO.isEmpty()) for (float[] d : DJ) { // a fan of thin beams over the heads
            if (Math.hypot(d[0] - fx, d[2] - fz) > far + 6) continue;
            int c = hue(2);
            kind(1);
            for (int i = 0; i < 9; i++) {
                double a = Math.atan2(d[3], d[4]) + (i - 4) * 0.13 * Math.sin(now * 0.8) + 0.25 * Math.sin(now * 0.37), up = 0.1 + 0.07 * Math.sin(now * 1.3 + i * 0.5), dx = Math.sin(a), dz = Math.cos(a), l = 11;
                tint((c >> 16 & 255) / 255F, (c >> 8 & 255) / 255F, (c & 255) / 255F, 0.8F);
                glBegin(GL_QUADS);
                for (int e = 0; e < 4; e++) {
                    int along = e == 1 || e == 2 ? 1 : 0, side = e < 2 ? 0 : 1;
                    glTexCoord2f(along * 0.8F, side);
                    glVertex3f((float) (d[0] + dx * l * along + dz * (side - 0.5) * 0.045), (float) (d[1] + up * l * along + (side - 0.5) * 0.045), (float) (d[2] + dz * l * along - dx * (side - 0.5) * 0.045));
                }
                glEnd();
            }
        }
        if (car != null && Math.hypot(car[0] - fx, car[2] - fz) < far + 6) headlights(car[0] + Math.sin(car[3]) * 2.1, car[1] + 0.7, car[2] + Math.cos(car[3]) * 2.1, car[3], 0.61, 1);
        kind(2);
        for (float[] g : GRATES) { // the warm breath of the town
            if (Math.hypot(g[0] - fx, g[2] - fz) > far) continue;
            for (int i = 0; i < 7; i++) {
                double t = (now * 0.16 + i / 7.0 + g[0]) % 1, k = Math.sin(t * Math.PI) * 0.085;
                tint(0.8F, 0.86F, 1, (float) k);
                halo(g[0] + Math.sin(now * 0.5 + i * 2.1) * 0.22 * t + t * 0.5, g[1] + 0.1 + t * 2.4, g[2] + Math.cos(now * 0.4 + i * 1.3) * 0.22 * t, 0.35 + t * 0.95);
            }
        }
        if (!flying) Sky.beams(fx, fz, far + 22);
        Gfx.use(false);
        glDisable(GL_BLEND);
        glDepthMask(true);
    }

    /** How much brighter a drop of rain is here because a lamp shines through it. */
    static float inCone(double x, double y, double z) {
        for (Lamp q : LAMPS) {
            double d = q.y - y;
            if (d > 0 && Math.hypot(q.x - x, q.z - z) < d * 0.82) return Gfx.flicker(q.light, now);
        }
        return 0;
    }

    private static Framebuffer fit(Framebuffer f, int w, int h) {
        if (f != null && f.framebufferWidth == w && f.framebufferHeight == h) return f;
        if (f != null) f.deleteFramebuffer();
        f = new Framebuffer(w, h, false);
        f.setFramebufferFilter(GL_LINEAR);
        return f;
    }

    private static void sheet(float w, float h, float u, float v) {
        glMatrixMode(GL_PROJECTION);
        glLoadIdentity();
        glOrtho(0, w, h, 0, -10, 10);
        glMatrixMode(GL_MODELVIEW);
        glLoadIdentity();
        glBegin(GL_QUADS);
        glTexCoord2f(0, v);
        glVertex2f(0, 0);
        glTexCoord2f(0, 0);
        glVertex2f(0, h);
        glTexCoord2f(u, 0);
        glVertex2f(w, h);
        glTexCoord2f(u, v);
        glVertex2f(w, 0);
        glEnd();
    }

    /** From the small picture to the window; false when the card cannot, then it is only enlarged. */
    static boolean finish(Framebuffer from, int lw, int lh, int w, int h, boolean mood) {
        if (!ready()) return false;
        int qw = Math.max(1, lw / 3), qh = Math.max(1, lh / 3);
        a = fit(a, qw, qh);
        b = fit(b, qw, qh);
        float u = lw / (float) from.framebufferTextureWidth, v = lh / (float) from.framebufferTextureHeight, u2 = qw / (float) a.framebufferTextureWidth, v2 = qh / (float) a.framebufferTextureHeight;
        glColor4f(1, 1, 1, 1);
        org.lwjgl.opengl.GL20.glUseProgram(blur);
        Gfx.unit(blur, "tex", 0);
        a.bindFramebuffer(true);
        Gfx.set(blur, "dir", 1F / a.framebufferTextureWidth * u / u2, 0);
        Gfx.set(blur, "cut", 0.62F);
        from.bindFramebufferTexture();
        sheet(qw, qh, u, v);
        b.bindFramebuffer(true);
        Gfx.set(blur, "dir", 0, 1F / a.framebufferTextureHeight);
        Gfx.set(blur, "cut", 0F);
        a.bindFramebufferTexture();
        sheet(qw, qh, u2, v2);
        MC.getFramebuffer()
            .bindFramebuffer(true);
        glViewport(0, 0, w, h);
        org.lwjgl.opengl.GL20.glUseProgram(last);
        Gfx.unit(last, "tex", 0);
        Gfx.unit(last, "soft", 1);
        Gfx.set(last, "size", from.framebufferTextureWidth, from.framebufferTextureHeight, w / (float) lw, h / (float) lh);
        Gfx.set(last, "rim", u, v);
        Gfx.set(last, "time", now % 100);
        Gfx.set(last, "mood", mood ? 1F : 0F);
        net.minecraft.client.renderer.OpenGlHelper.setActiveTexture(org.lwjgl.opengl.GL13.GL_TEXTURE2);
        glBindTexture(GL_TEXTURE_2D, b.framebufferTexture);
        net.minecraft.client.renderer.OpenGlHelper.setActiveTexture(net.minecraft.client.renderer.OpenGlHelper.defaultTexUnit);
        Gfx.unit(last, "soft", 2);
        from.bindFramebufferTexture();
        sheet(w, h, u, v);
        net.minecraft.client.renderer.OpenGlHelper.setActiveTexture(org.lwjgl.opengl.GL13.GL_TEXTURE2);
        glBindTexture(GL_TEXTURE_2D, 0);
        net.minecraft.client.renderer.OpenGlHelper.setActiveTexture(net.minecraft.client.renderer.OpenGlHelper.defaultTexUnit);
        Gfx.use(false);
        from.unbindFramebufferTexture();
        return true;
    }
}
