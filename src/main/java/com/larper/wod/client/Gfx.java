package com.larper.wod.client;

import static org.lwjgl.opengl.GL11.*;

import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.FloatBuffer;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

import org.lwjgl.BufferUtils;
import org.lwjgl.opengl.GL12;
import org.lwjgl.opengl.GL20;

import com.larper.wod.Wod;

/** The whole drawing kit: PS1 shader, painted textures, a font of our own, boxes and flat shapes. */
final class Gfx {

    // ---------------------------------------------------------------- shader

    private static final String VERT = "#version 120\n" + "uniform vec2 res; uniform vec4 fogv; uniform vec4 focus; uniform vec3 amb, moon; uniform vec4 lp[10]; uniform vec3 lc[10]; uniform float emit, flatten, lax;\n"
        + "varying vec3 light; varying vec3 uvw; varying float fog; varying vec2 pos;\n"
        + "void main(){ vec4 w=gl_ModelViewMatrix*gl_Vertex; pos=w.xz; vec4 c=gl_ProjectionMatrix*w; vec3 n=normalize(mat3(gl_ModelViewMatrix)*gl_Normal);\n"
        // a corner moved to a whole pixel takes the depth its own plane has there, or flat things lying close to each other cut one another to triangles
        + " if(c.w>0.1){ vec2 p=c.xy/c.w, s=floor(p*res+0.5)/res; vec3 u=mix(n,vec3(0.0,1.0,0.0),flatten); vec4 q=vec4(u,-dot(u,w.xyz))*gl_ProjectionMatrixInverse; float d=-dot(q.xy,s-p), m=0.0015/c.w; d=lax<0.5 && abs(q.z)*m>abs(d) ? d/q.z : 0.0; c.xy=s*c.w; c.z+=d*c.w; }\n"
        + " vec3 l=amb*(0.75+0.25*n.y)+moon*max(dot(n,normalize(vec3(-0.5,0.8,0.45))),0.0);\n"
        + " for(int i=0;i<10;i++){ vec3 d=lp[i].xyz-w.xyz; float a=max(0.0,1.0-length(d)/max(lp[i].w,0.01)); l+=lc[i]*a*(0.35+0.65*max(dot(n,normalize(d+vec3(0.0,0.001,0.0))),0.0))*1.5; }\n"
        + " light=mix(l,vec3(1.0),emit)*gl_Color.rgb; float dist=length((w.xyz-focus.xyz)*vec3(1.0,focus.w,1.0)); fog=clamp((dist-fogv.x)/(fogv.y-fogv.x),0.0,1.0); fog=max(fog*fog*(3.0-2.0*fog)*fogv.w,fogv.z);\n"
        + " uvw=vec3(gl_MultiTexCoord0.xy,1.0); gl_Position=c; }";
    private static final String FRAG = "#version 120\n" + "uniform sampler2D tex; uniform vec3 fogc; uniform vec4 tint; uniform float sieve;\n" + "varying vec3 light; varying vec3 uvw; varying float fog; varying vec2 pos; uniform vec4 cam; uniform vec4 hole[4]; uniform vec4 spot[4];\n"
        + "float bayer(vec2 p){ vec2 a=floor(mod(p,2.0)); vec2 b=floor(mod(p/2.0,2.0)); return (mod(2.0*a.x+3.0*a.y,4.0)*4.0+mod(2.0*b.x+3.0*b.y,4.0))/16.0-0.47; }\n"
        + "void main(){ if(cam.z>0.5) for(int i=0;i<4;i++){ float a=dot(pos-spot[i].xy,cam.xy); if(a>0.3 && distance(gl_FragCoord.xy,hole[i].xy)/max(hole[i].z,0.01)+bayer(gl_FragCoord.xy)*0.3<1.0) discard; }\n"
        + " vec4 t=texture2D(tex,uvw.xy/uvw.z); if(t.a<0.4 || sieve>0.5 && mod(floor(gl_FragCoord.x)+floor(gl_FragCoord.y),2.0)<0.5) discard; vec3 c=t.rgb*light; c=mix(c,tint.rgb,tint.a); c=mix(c,fogc,fog); c=floor(c*28.0+0.5+bayer(gl_FragCoord.xy)*0.9)/28.0; gl_FragColor=vec4(c,1.0); }";
    static int program;
    private static final Map<String, Integer> UNI = new HashMap<>();

    static void init() {
        if (program != 0) return;
        program = -1;
        try {
            int v = compile(GL20.GL_VERTEX_SHADER, VERT), f = compile(GL20.GL_FRAGMENT_SHADER, FRAG), p = GL20.glCreateProgram();
            GL20.glAttachShader(p, v);
            GL20.glAttachShader(p, f);
            GL20.glLinkProgram(p);
            if (GL20.glGetProgrami(p, GL20.GL_LINK_STATUS) == 0) throw new IllegalStateException(GL20.glGetProgramInfoLog(p, 2000));
            program = p;
        } catch (Exception e) {
            Wod.LOG.error("No PS1 shader, plain drawing instead", e);
        }
    }

    private static int compile(int type, String src) {
        int s = GL20.glCreateShader(type);
        GL20.glShaderSource(s, src);
        GL20.glCompileShader(s);
        if (GL20.glGetShaderi(s, GL20.GL_COMPILE_STATUS) == 0) throw new IllegalStateException(GL20.glGetShaderInfoLog(s, 2000));
        return s;
    }

    static void use(boolean on) {
        if (program > 0) GL20.glUseProgram(on ? program : 0);
    }

    static void uni(String name, float... v) {
        if (program <= 0) return;
        int l = UNI.computeIfAbsent(name, n -> GL20.glGetUniformLocation(program, n));
        if (v.length == 1) GL20.glUniform1f(l, v[0]);
        else if (v.length == 2) GL20.glUniform2f(l, v[0], v[1]);
        else if (v.length == 3) GL20.glUniform3f(l, v[0], v[1], v[2]);
        else GL20.glUniform4f(l, v[0], v[1], v[2], v[3]);
    }

    private static final FloatBuffer LP = BufferUtils.createFloatBuffer(40), LC = BufferUtils.createFloatBuffer(30);

    /** Ten nearest lights: x y z r g b radius flicker(1 lamp, 2 disco, 3 beacon). */
    static void lights(List<float[]> all, double fx, double fz, float t) {
        if (program <= 0) return;
        all.sort((a, b) -> Double.compare(Math.hypot(a[0] - fx, a[2] - fz) - a[6], Math.hypot(b[0] - fx, b[2] - fz) - b[6]));
        LP.clear();
        LC.clear();
        for (int i = 0; i < 10; i++) {
            float[] l = i < all.size() ? all.get(i) : new float[] { 0, -99, 0, 0, 0, 0, 0.1F, 0 };
            float k = 1, r = l[3], g = l[4], b = l[5];
            if (l[7] == 1) k = 0.88F + 0.12F * (float) Math.sin(t * 9 + i * 3) - (Math.sin(t * 1.7 + l[0]) > 0.985 ? 0.6F : 0);
            else if (l[7] == 2) {
                r = 0.5F + 0.5F * (float) Math.sin(t * 2.6);
                g = 0.15F;
                b = 0.5F + 0.5F * (float) Math.sin(t * 2.6 + 2.4);
            } else if (l[7] == 3) k = Math.sin(t * 3) > 0 ? 1 : 0.1F;
            LP.put(l[0]).put(l[1]).put(l[2]).put(l[6]);
            LC.put(r * k).put(g * k).put(b * k);
        }
        LP.flip();
        LC.flip();
        GL20.glUniform4(UNI.computeIfAbsent("lp", n -> GL20.glGetUniformLocation(program, n)), LP);
        GL20.glUniform3(UNI.computeIfAbsent("lc", n -> GL20.glGetUniformLocation(program, n)), LC);
    }

    private static final FloatBuffer HP = BufferUtils.createFloatBuffer(16), SP = BufferUtils.createFloatBuffer(16);

    /** Round holes in the walls that stand between the eye and somebody: centre in the window x y, radius, then his x z. */
    static void holes(List<float[]> l, double cx, double cz) {
        if (program <= 0) return;
        HP.clear();
        SP.clear();
        for (int i = 0; i < 4; i++) {
            float[] h = i < l.size() ? l.get(i) : new float[] { -9999, -9999, 0.01F, 0, 0 };
            HP.put(h[0]).put(h[1]).put(h[2]).put(0);
            SP.put(h[3]).put(h[4]).put(0).put(0);
        }
        HP.flip();
        SP.flip();
        GL20.glUniform4(UNI.computeIfAbsent("hole", n -> GL20.glGetUniformLocation(program, n)), HP);
        GL20.glUniform4(UNI.computeIfAbsent("spot", n -> GL20.glGetUniformLocation(program, n)), SP);
        CAM[0] = (float) cx;
        CAM[1] = (float) cz;
    }

    private static final float[] CAM = new float[2];

    static void through(boolean on) {
        uni("cam", CAM[0], CAM[1], on ? 1 : 0, 0);
    }

    // ---------------------------------------------------------------- textures

    private static final Map<String, Integer> TEX = new HashMap<>();

    static void tex(String name) {
        Integer t = TEX.get(name);
        if (t == null) TEX.put(name, t = upload(Paint.make(name), false));
        glBindTexture(GL_TEXTURE_2D, t);
    }

    static int upload(BufferedImage im, boolean smooth) {
        int w = im.getWidth(), h = im.getHeight();
        ByteBuffer b = ByteBuffer.allocateDirect(w * h * 4)
            .order(ByteOrder.nativeOrder());
        for (int p : im.getRGB(0, 0, w, h, null, 0, w)) b.put((byte) (p >> 16))
            .put((byte) (p >> 8))
            .put((byte) p)
            .put((byte) (p >>> 24));
        b.flip();
        int t = glGenTextures();
        glBindTexture(GL_TEXTURE_2D, t);
        glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MIN_FILTER, smooth ? GL_LINEAR : GL_NEAREST);
        glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MAG_FILTER, smooth ? GL_LINEAR : GL_NEAREST);
        int wrap = smooth ? GL12.GL_CLAMP_TO_EDGE : GL_REPEAT;
        glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_WRAP_S, wrap);
        glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_WRAP_T, wrap);
        glPixelStorei(GL_UNPACK_ROW_LENGTH, 0);
        glPixelStorei(GL_UNPACK_SKIP_PIXELS, 0);
        glPixelStorei(GL_UNPACK_SKIP_ROWS, 0);
        glTexImage2D(GL_TEXTURE_2D, 0, GL_RGBA8, w, h, 0, GL_RGBA, GL_UNSIGNED_BYTE, b);
        return t;
    }

    // ---------------------------------------------------------------- solids

    static void color(int rgb) {
        glColor3f((rgb >> 16 & 255) / 255F, (rgb >> 8 & 255) / 255F, (rgb & 255) / 255F);
    }

    /** Box between two corners, a texture repeats every two metres; faces are cut so that the light has corners to stand on. */
    static void box(float x0, float y0, float z0, float x1, float y1, float z1) {
        glBegin(GL_QUADS);
        side(x0, y0, z1, x1 - x0, 0, y1 - y0, 0, 0, 1);
        side(x1, y0, z0, x0 - x1, 0, y1 - y0, 0, 0, -1);
        side(x1, y0, z1, 0, z0 - z1, y1 - y0, 1, 0, 0);
        side(x0, y0, z0, 0, z1 - z0, y1 - y0, -1, 0, 0);
        flat(x0, z0, x1, z1, y1, y1, false, true);
        glEnd();
    }

    private static void side(float x, float y, float z, float dx, float dz, float h, float nx, float ny, float nz) {
        float l = Math.abs(dx + dz);
        int n = Math.max(1, Math.round(l / 1.5F)), m = Math.max(1, Math.round(h / 1.5F));
        glNormal3f(nx, ny, nz);
        for (int i = 0; i < n; i++) for (int j = 0; j < m; j++) for (int k = 0; k < 4; k++) {
            float u = (i + (k == 1 || k == 2 ? 1 : 0)) / (float) n, v = (j + (k > 1 ? 1 : 0)) / (float) m;
            glTexCoord2f(u * l / 2, -(y + v * h) / 2);
            glVertex3f(x + dx * u, y + h * v, z + dz * u);
        }
    }

    /** Horizontal or sloping rectangle; call inside glBegin(GL_QUADS). */
    static void flat(float x0, float z0, float x1, float z1, float h0, float h1, boolean alongX, boolean coarse) {
        float s = coarse ? 2 : 1;
        int n = Math.max(1, Math.round((x1 - x0) / s)), m = Math.max(1, Math.round((z1 - z0) / s));
        glNormal3f(0, 1, 0);
        for (int i = 0; i < n; i++) for (int j = 0; j < m; j++) for (int k = 0; k < 4; k++) {
            float u = (i + (k == 1 || k == 2 ? 1 : 0)) / (float) n, v = (j + (k < 2 ? 1 : 0)) / (float) m;
            float x = x0 + (x1 - x0) * u, z = z0 + (z1 - z0) * v;
            glTexCoord2f(x / 2, z / 2);
            glVertex3f(x, h0 + (h1 - h0) * (alongX ? u : v), z);
        }
    }

    /** Four sided limb growing from y0 (w0 x d0) to y1 (w1 x d1), the centre may shift; whole texture on every face. */
    static void limb(float y0, float w0, float d0, float y1, float w1, float d1, float dx, float dz) {
        float[][] a = { { -w0 / 2, y0, d0 / 2 }, { w0 / 2, y0, d0 / 2 }, { w0 / 2, y0, -d0 / 2 }, { -w0 / 2, y0, -d0 / 2 } };
        float[][] b = { { dx - w1 / 2, y1, dz + d1 / 2 }, { dx + w1 / 2, y1, dz + d1 / 2 }, { dx + w1 / 2, y1, dz - d1 / 2 }, { dx - w1 / 2, y1, dz - d1 / 2 } };
        if (y1 < y0) {
            float[][] c = a;
            a = b;
            b = c;
        }
        glBegin(GL_QUADS);
        for (int i = 0; i < 4; i++) {
            int j = (i + 1) % 4;
            quad(a[i], a[j], b[j], b[i], 0, 1, 1, 0);
        }
        quad(b[0], b[1], b[2], b[3], 0, 1, 1, 0);
        quad(a[3], a[2], a[1], a[0], 0, 1, 1, 0);
        glEnd();
    }

    /** Quad with a computed normal; u0 v0 at the first corner, u1 v1 at the third. */
    static void quad(float[] a, float[] b, float[] c, float[] d, float u0, float v0, float u1, float v1) {
        float x1 = c[0] - a[0], y1 = c[1] - a[1], z1 = c[2] - a[2], x2 = d[0] - b[0], y2 = d[1] - b[1], z2 = d[2] - b[2];
        float nx = y1 * z2 - z1 * y2, ny = z1 * x2 - x1 * z2, nz = x1 * y2 - y1 * x2, l = (float) Math.sqrt(nx * nx + ny * ny + nz * nz) + 1e-6F;
        glNormal3f(nx / l, ny / l, nz / l);
        glTexCoord2f(u0, v0);
        glVertex3f(a[0], a[1], a[2]);
        glTexCoord2f(u1, v0);
        glVertex3f(b[0], b[1], b[2]);
        glTexCoord2f(u1, v1);
        glVertex3f(c[0], c[1], c[2]);
        glTexCoord2f(u0, v1);
        glVertex3f(d[0], d[1], d[2]);
    }

    /** Upright prism with n sides, for barrels, poles and trunks. */
    static void tube(int n, float r0, float r1, float y0, float y1) {
        glBegin(GL_QUADS);
        for (int i = 0; i < n; i++) {
            double a = Math.PI * 2 * i / n, b = Math.PI * 2 * (i + 1) / n;
            float[] p = { (float) Math.sin(a) * r0, y0, (float) Math.cos(a) * r0 }, q = { (float) Math.sin(b) * r0, y0, (float) Math.cos(b) * r0 };
            float[] s = { (float) Math.sin(b) * r1, y1, (float) Math.cos(b) * r1 }, t = { (float) Math.sin(a) * r1, y1, (float) Math.cos(a) * r1 };
            quad(p, q, s, t, i / (float) n * 2, y1 - y0, (i + 1) / (float) n * 2, 0);
            quad(t, s, new float[] { 0, y1, 0 }, new float[] { 0, y1, 0 }, 0, 0, 1, 1);
        }
        glEnd();
    }

    // ---------------------------------------------------------------- flat drawing for the interface

    static void argb(int c) {
        glColor4f((c >> 16 & 255) / 255F, (c >> 8 & 255) / 255F, (c & 255) / 255F, (c >>> 24) / 255F);
    }

    static void rect(float x, float y, float w, float h, int c) {
        grad(x, y, w, h, c, c);
    }

    static void grad(float x, float y, float w, float h, int top, int bottom) {
        glDisable(GL_TEXTURE_2D);
        glBegin(GL_QUADS);
        argb(top);
        glVertex2f(x + w, y);
        glVertex2f(x, y);
        argb(bottom);
        glVertex2f(x, y + h);
        glVertex2f(x + w, y + h);
        glEnd();
        glEnable(GL_TEXTURE_2D);
    }

    static void frame(float x, float y, float w, float h, int c) {
        rect(x, y, w, 1, c);
        rect(x, y + h - 1, w, 1, c);
        rect(x, y, 1, h, c);
        rect(x + w - 1, y, 1, h, c);
    }

    /** Dark panel with a double border and blood red corners. */
    static void panel(float x, float y, float w, float h) {
        grad(x, y, w, h, 0xE8140C12, 0xF0080509);
        frame(x, y, w, h, 0xFF4A2A2C);
        frame(x + 3, y + 3, w - 6, h - 6, 0x60804038);
        for (int i = 0; i < 4; i++) rect(i % 2 == 0 ? x - 1 : x + w - 5, i < 2 ? y - 1 : y + h - 5, 6, 6, 0xFF8E1A1A);
    }

    // ---------------------------------------------------------------- font

    private static final String CHARS = " !\"#$%&'()*+,-./0123456789:;<=>?@ABCDEFGHIJKLMNOPQRSTUVWXYZ[\\]^_`abcdefghijklmnopqrstuvwxyz{|}~АБВГДЕЖЗИЙКЛМНОПРСТУФХЦЧШЩЪЫЬЭЮЯабвгдежзийклмнопрстуфхцчшщъыьэюяЁёІіЇїЄєҐґ«»—–…•№“”’×";

    static final class Type {

        final int tex, size, line;
        final float[] x = new float[CHARS.length()], y = new float[CHARS.length()], w = new float[CHARS.length()];
        static final int SIDE = 1024;

        Type(int size, boolean bold) {
            BufferedImage im = new BufferedImage(SIDE, SIDE, BufferedImage.TYPE_INT_ARGB);
            Graphics2D g = im.createGraphics();
            Font f = new Font("Georgia", bold ? Font.BOLD : Font.PLAIN, size);
            if (f.canDisplayUpTo(CHARS.substring(0, 160)) >= 0) f = new Font(Font.SERIF, bold ? Font.BOLD : Font.PLAIN, size);
            g.setFont(f);
            g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            g.setColor(Color.WHITE);
            FontMetrics m = g.getFontMetrics();
            this.size = size;
            line = m.getHeight();
            float px = 2, py = 2;
            for (int i = 0; i < CHARS.length(); i++) {
                w[i] = m.charWidth(CHARS.charAt(i));
                if (px + w[i] + 4 > SIDE) {
                    px = 2;
                    py += line + 2;
                }
                x[i] = px;
                y[i] = py;
                g.drawString(CHARS.substring(i, i + 1), px, py + m.getAscent());
                px += w[i] + 4;
            }
            g.dispose();
            tex = upload(im, true);
        }

        float width(String s) {
            float n = 0;
            for (int i = 0; i < s.length(); i++) n += w[at(s.charAt(i))];
            return n;
        }

        private static int at(char c) {
            int i = CHARS.indexOf(c);
            return i < 0 ? CHARS.indexOf('?') : i;
        }

        void draw(String s, float px, float py, int color) {
            glBindTexture(GL_TEXTURE_2D, tex);
            glBegin(GL_QUADS);
            for (int pass = 0; pass < 2; pass++) {
                argb(pass == 0 ? (color >>> 24) * 3 / 4 << 24 : color);
                float cx = Math.round(px) + (pass == 0 ? 1 : 0), cy = Math.round(py) + (pass == 0 ? 1 : 0);
                for (int i = 0; i < s.length(); i++) {
                    int k = at(s.charAt(i));
                    float u0 = (x[k] - 1) / SIDE, v0 = y[k] / SIDE, u1 = (x[k] + w[k] + 2) / SIDE, v1 = (y[k] + line) / SIDE;
                    glTexCoord2f(u0, v0);
                    glVertex2f(cx - 1, cy);
                    glTexCoord2f(u0, v1);
                    glVertex2f(cx - 1, cy + line);
                    glTexCoord2f(u1, v1);
                    glVertex2f(cx + w[k] + 2, cy + line);
                    glTexCoord2f(u1, v0);
                    glVertex2f(cx + w[k] + 2, cy);
                    cx += w[k];
                }
            }
            glEnd();
        }

        void mid(String s, float cx, float y, int color) {
            draw(s, cx - width(s) / 2, y, color);
        }

        List<String> wrap(String s, float max) {
            List<String> out = new java.util.ArrayList<>();
            StringBuilder b = new StringBuilder();
            for (String word : s.split(" ")) {
                if (b.length() > 0 && width(b + " " + word) > max) {
                    out.add(b.toString());
                    b.setLength(0);
                }
                b.append(b.length() == 0 ? "" : " ")
                    .append(word);
            }
            out.add(b.toString());
            return out;
        }

        /** Draws wrapped text and returns the y below it. */
        float text(String s, float x, float y, float max, int color) {
            for (String l : wrap(s, max)) {
                draw(l, x, y, color);
                y += line;
            }
            return y;
        }
    }

    static Type small, normal, big, title;

    /** Fonts follow the height of the window. */
    static void fonts(int height) {
        int s = Math.max(11, Math.round(height / 52F));
        if (normal != null && normal.size == s) return;
        for (Type t : new Type[] { small, normal, big, title }) if (t != null) glDeleteTextures(t.tex);
        small = new Type(Math.max(10, Math.round(s * 0.85F)), false);
        normal = new Type(s, false);
        big = new Type(Math.round(s * 1.35F), true);
        title = new Type(Math.min(64, Math.round(s * 2.4F)), true);
    }

    static final Random RND = new Random();
}
