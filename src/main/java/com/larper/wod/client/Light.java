package com.larper.wod.client;

import static com.larper.wod.client.Gfx.*;
import static com.larper.wod.client.WodClient.*;
import static org.lwjgl.opengl.GL11.*;
import static org.lwjgl.opengl.GL30.*;

import java.nio.FloatBuffer;
import java.util.List;
import java.util.Random;

import org.lwjgl.BufferUtils;
import org.lwjgl.opengl.GL12;
import org.lwjgl.opengl.GL13;
import org.lwjgl.opengl.GL14;
import org.lwjgl.opengl.GL20;
import org.lwjgl.opengl.GLContext;

import com.larper.wod.Wod;
import com.larper.wod.game.Scene;

/**
 * What an old console never had: maps of shadows from the moon and the nearest lamps, a mirrored picture for wet ground, a painted sky that lights and is reflected,
 * and after the scene the shade in the corners, reflections found on the screen, light that hangs in the air, and the colours of the place. The picture stays coarse, its light does not.
 */
final class Light {

    /** Texture units: the relief of a surface, the depth from the moon and from the lamps, the mirror, the sky. */
    static final int RELIEF = 3, MOON = 4, LAMPS = 5, MIRROR = 6, SKY = 7;
    static final int SLOTS = 4;
    private static final int SIDE = 2048;

    /** 3 everything, 2 no mirror and two lamps with shadows, 1 shadows of the moon only, 0 the plain picture. */
    static int level = Integer.getInteger("wod.light", com.larper.wod.Wod.light);
    private static boolean broken;

    /** As chosen in the menu; the game itself only goes down from there. */
    static void choose(int l) {
        level = l;
        if (l < 1) forget();
    }

    static String name(int l) {
        return broken ? "не поддерживается" : l == 3 ? "полная" : l == 2 ? "без зеркал" : l == 1 ? "только тени" : "простая";
    }

    private static int cast, air, last, scene, sceneColor, sceneDepth, sw, sh, half, halfColor, hw, hh, moonBuf, moonTex, lampBuf, lampTex, mirrorBuf, mirrorTex, mirrorDepth, mw, mh, sky;
    static float cx, cy, cz, span;
    private static int turn, next, drawnLast;
    private static Scene moonOf;
    /** The place of the mirror, the height of the ground under it. */
    static float plane;

    /** To the moon, and two sides across; the same numbers stand in the shader of the scene. */
    static final float[] L = { -0.4783F, 0.7653F, 0.4305F }, R = { 0.669F, 0, 0.7433F }, U = { 0.5688F, 0.6435F, -0.512F };

    static final String SHARED = "uniform sampler2D moonmap, lampmap; uniform vec4 moonv; uniform vec4 lp[" + LIGHTS + "], lc[" + LIGHTS + "], ld[" + LIGHTS + "], ls[" + LIGHTS + "];\n"
        + "const vec3 ML=vec3(-0.4783,0.7653,0.4305), MR=vec3(0.669,0.0,0.7433), MU=vec3(0.5688,0.6435,-0.512);\n"
        + "float ign(vec2 p){ return fract(52.9829189*fract(dot(floor(p),vec2(0.06711056,0.00583715)))); }\n"
        + "float lampz(float h){ return ((14.15*h-4.2)/13.85/h)*0.5+0.5; }\n"
        + "vec3 lampat(vec3 d, float s){ return vec3((clamp(d.xz/max(-d.y,0.01)/2.9,-0.985,0.985)*0.5+0.5+vec2(mod(s,2.0),floor(s/2.0)))*0.5,-d.y); }\n";
    /** Shadows with soft edges: first how far away what stands in the light is, then so much wider the search. */
    static final String SOFT = "float moonshade(vec3 p, vec3 n, float r){ if(moonv.w<=0.0) return 1.0; vec3 q=p+n*0.05-vec3(0.0); q-=moonc.xyz; vec2 u=vec2(dot(q,MR),dot(q,MU))*moonv.x*0.5+0.5; float z=0.5-dot(q,ML)/moonv.y*0.5-0.0006; if(u.x<0.01||u.y<0.01||u.x>0.99||u.y>0.99) return 1.0;\n"
        + " float c=0.0, k=0.0; for(int i=0;i<5;i++){ float a=(float(i)+r)*2.4, e=sqrt((float(i)+0.5)/5.0)*0.012; float d=texture2D(moonmap,u+vec2(cos(a),sin(a))*e).r; if(d<z){ c+=z-d; k+=1.0; } } if(k<0.5) return 1.0; float w=clamp(c/k*moonv.y*moonv.x*0.035,0.0007,0.012);\n"
        + " float s=0.0; for(int i=0;i<10;i++){ float a=(float(i)+r)*2.4, e=sqrt((float(i)+r)/10.0)*w; s+=step(z,texture2D(moonmap,u+vec2(cos(a),sin(a))*e).r); } return mix(1.0,s/10.0,moonv.w); }\n"
        + "float lampshade(vec3 p, vec3 n, vec4 l, vec4 s, float r){ vec3 d=p+n*0.04-l.xyz; if(d.y>-0.3) return 1.0; float edge=max(abs(d.x),abs(d.z))/-d.y/2.9; if(edge>0.97) return 1.0; vec3 q=lampat(d,s.x); float z=lampz(q.z)-0.00025-0.0012/max(q.z,0.5), w=0.0035/max(q.z,0.6), k=0.0; vec2 lo=vec2(mod(s.x,2.0),floor(s.x/2.0))*0.5+0.001, hi=lo+0.498;\n"
        + " for(int i=0;i<8;i++){ float a=(float(i)+r)*2.4, e=sqrt((float(i)+r)/8.0)*(w+0.0022); k+=step(z,texture2D(lampmap,clamp(q.xy+vec2(cos(a),sin(a))*e,lo,hi)).r); } return mix(1.0,k/8.0,s.y*(1.0-smoothstep(0.8,0.97,edge))); }\n";

    private static final String CASTV = "#version 120\nuniform vec4 at; uniform vec4 moonv; varying vec2 uv; const vec3 ML=vec3(-0.4783,0.7653,0.4305), MR=vec3(0.669,0.0,0.7433), MU=vec3(0.5688,0.6435,-0.512);\n"
        + "void main(){ vec4 w=gl_ModelViewMatrix*gl_Vertex; vec3 d=w.xyz-at.xyz; uv=gl_MultiTexCoord0.xy+gl_Color.rg*0.0+gl_Normal.xy*0.0; gl_Position=at.w>0.5 ? vec4(d.x/2.9,d.z/2.9,(-d.y*14.15-4.2)/13.85,-d.y) : vec4(dot(d,MR)*moonv.x,dot(d,MU)*moonv.x,-dot(d,ML)/moonv.y,1.0); }";
    private static final String CASTF = "#version 120\nuniform sampler2D tex; varying vec2 uv; void main(){ if(texture2D(tex,uv).a<0.4) discard; gl_FragColor=vec4(1.0); }";

    private static final String Q = "#version 120\nvarying vec2 uv; void main(){ uv=gl_MultiTexCoord0.xy; gl_Position=gl_ModelViewProjectionMatrix*gl_Vertex; }";
    private static final String VIEW = "varying vec2 uv; uniform sampler2D depth; uniform vec3 eye, ahead, across, above; uniform vec2 lens; uniform vec4 size;\n"
        + "float lin(vec2 q){ float z=texture2D(depth,q).r*2.0-1.0; return 2.0*lens.x*lens.y/(lens.y+lens.x-z*(lens.y-lens.x)); }\n"
        + "vec3 spot3(vec2 q){ return eye+(ahead+across*(q.x*2.0-1.0)+above*(q.y*2.0-1.0))*lin(q); }\n"
        + "float bay(vec2 p){ vec2 a=floor(mod(p,2.0)); vec2 b=floor(mod(p/2.0,2.0)); return (mod(2.0*a.x+3.0*a.y,4.0)*4.0+mod(2.0*b.x+3.0*b.y,4.0))/16.0; }\n";
    /** At half the size: the shade in corners (a) and the light in the air (rgb), which knows the shadows. */
    private static final String AIR = "#version 120\n" + SHARED + VIEW + "uniform vec4 moonc, ground; uniform vec3 moon, fogc; uniform float time;\n"
        + "void main(){ vec3 p=spot3(uv); float z=lin(uv), r=bay(gl_FragCoord.xy); vec2 px=size.zw; vec3 a=spot3(uv+vec2(px.x,0.0))-p, b=p-spot3(uv-vec2(px.x,0.0)), c=spot3(uv+vec2(0.0,px.y))-p, d=p-spot3(uv-vec2(0.0,px.y));\n"
        + " vec3 n=normalize(cross(dot(a,a)<dot(b,b)?a:b,dot(c,c)<dot(d,d)?c:d)); if(dot(n,eye-p)<0.0) n=-n; float o=0.0, w=0.75/max(z,0.5)/length(above); if(z<lens.y*0.9) for(int i=0;i<11;i++){ float f=(float(i)+r+0.3)/11.3, t=float(i)*2.4+r*6.283; vec2 q=uv+vec2(cos(t)*length(above)/length(across),sin(t))*f*min(w,0.25)*0.5; vec3 e=spot3(q)-p; float l=dot(e,e); o+=max(0.0,dot(n,e)-0.02-0.0015*z)/(l+0.03)*smoothstep(0.9,0.2,l); }\n"
        + " o=1.0-min(0.85,o*0.24); vec3 g=vec3(0.0); if(ground.w>0.0){ vec3 v=p-eye; float len=length(v); v/=len; float t0=0.0, top=ground.x+4.0; if(eye.y>top) t0=(top-eye.y)/min(v.y,-0.001); float t1=min(len,t0+26.0); if(t1>t0){ float st=(t1-t0)/14.0; for(int i=0;i<14;i++){ vec3 q=eye+v*(t0+(float(i)+r)*st); float den=(0.35+0.65*exp(-max(q.y-ground.x,0.0)*0.7))*st*ground.w;\n"
        + "   vec3 m=q-moonc.xyz; vec2 u=vec2(dot(m,MR),dot(m,MU))*moonv.x*0.5+0.5; float s=1.0; if(moonv.w>0.0 && u.x>0.0 && u.y>0.0 && u.x<1.0 && u.y<1.0) s=step(0.5-dot(m,ML)/moonv.y*0.5,texture2D(moonmap,u).r); g+=moon*s*den*0.035;\n"
        + "   for(int k=0;k<6;k++) if(ls[k].x>-0.5){ vec3 e=q-lp[k].xyz; float l=length(e); if(l<lp[k].w*1.1 && e.y<-0.12){ e/=l; float c=ld[k].w>-0.5 ? smoothstep(ld[k].w,mix(ld[k].w,1.0,0.6),dot(e,ld[k].xyz)) : 0.35; vec3 h=lampat(q-lp[k].xyz,ls[k].x); float y=h.z>0.3 ? step(lampz(h.z)-0.0004,texture2D(lampmap,h.xy).r) : 1.0; g+=lc[k].rgb*c*y*ls[k].y*den*0.075/(0.35+l*l*0.22); } } } } }\n"
        + " gl_FragColor=vec4(g,o); }";
    /** Puts all of it together: reflections, tone, the colours of the place, and in the end the few shades of an old console. */
    private static final String LAST = "#version 120\n" + VIEW + "uniform sampler2D tex, air; uniform vec4 fit; uniform vec3 dark, bright; uniform float ssr, few, light; uniform vec3 fogc;\n"
        + "void main(){ vec4 t=texture2D(tex,uv); vec3 c=t.rgb; float z=lin(uv); vec4 s=vec4(0.0); float k=0.0; vec2 h=floor(uv*fit.xy-0.5)+0.5; for(int y=0;y<4;y++) for(int x=0;x<4;x++){ vec2 q=(h+vec2(float(x),float(y))-1.0)*fit.zw; float w=0.0001+max(0.0,1.0-abs(lin(q)-z)*2.2/(0.2+z*0.05)); s+=texture2D(air,q)*w; k+=w; } s/=k;\n"
        + " if(ssr>0.5 && t.a>0.03){ vec3 p=spot3(uv), n=normalize(cross(dFdx(p),dFdy(p))); if(dot(n,eye-p)<0.0) n=-n; vec3 r=reflect(normalize(p-eye),n); float j=bay(gl_FragCoord.xy), st=0.09; vec3 q=p+n*0.03; vec3 fw=normalize(ahead); float hit=0.0; vec2 u=uv; for(int i=0;i<26;i++){ q+=r*st*(i==0 ? 0.3+j : 1.0); st*=1.13; vec3 d=q-eye; float e=dot(d,fw)/length(ahead); d/=e; u=vec2(dot(d,across)/dot(across,across),dot(d,above)/dot(above,above))*0.5+0.5; if(e<0.1 || u.x<0.0 || u.y<0.0 || u.x>1.0 || u.y>1.0) break; float b=e-lin(u); if(b>0.02 && b<0.25+st){ hit=1.0-float(i)/26.0; break; } }\n"
        + "  if(hit>0.0){ vec2 e=min(u,1.0-u); c=mix(c,min(texture2D(tex,u).rgb,vec3(1.6)),min(0.75,t.a)*hit*smoothstep(0.0,0.1,min(e.x,e.y))); } }\n"
        + " float l=dot(c,vec3(0.3,0.59,0.11)); c*=mix(s.a,1.0,smoothstep(0.45,1.3,l)*0.75); c+=s.rgb;\n"
        + " c=max(c,0.0)*light; c=c*(1.0+c*0.16)/(1.0+c*0.42+c*c*0.16)*1.12; l=dot(c,vec3(0.3,0.59,0.11)); c*=mix(dark,bright,smoothstep(0.02,0.6,l)); c=mix(vec3(l),c,1.08); c+=(c-0.5)*0.05*smoothstep(0.0,0.5,l);\n"
        + " c=floor(max(c,0.0)*few+0.5+(bay(gl_FragCoord.xy)-0.47)*0.95)/few; gl_FragColor=vec4(c,1.0); }";

    private Light() {}

    /** Whether the card can do all this; asked before the first program is built. */
    static boolean able() {
        return !broken && GLContext.getCapabilities().OpenGL30 && !Boolean.getBoolean("wod.plain");
    }

    static void fail(String what, Throwable e) {
        broken = true;
        Wod.LOG.warn("The plain picture instead: " + what, e);
    }

    static boolean on() {
        return !broken && Gfx.rich && level > 0;
    }

    private static int texture(int w, int h, int inner, int format, int filter) {
        int t = glGenTextures();
        glBindTexture(GL_TEXTURE_2D, t);
        glTexImage2D(GL_TEXTURE_2D, 0, inner, w, h, 0, format, GL_FLOAT, (FloatBuffer) null);
        glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MIN_FILTER, filter);
        glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MAG_FILTER, filter);
        glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_WRAP_S, GL12.GL_CLAMP_TO_EDGE);
        glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_WRAP_T, GL12.GL_CLAMP_TO_EDGE);
        return t;
    }

    private static int buffer(int color, int depth) {
        int f = glGenFramebuffers();
        glBindFramebuffer(GL_FRAMEBUFFER, f);
        if (color != 0) glFramebufferTexture2D(GL_FRAMEBUFFER, GL_COLOR_ATTACHMENT0, GL_TEXTURE_2D, color, 0);
        else {
            glDrawBuffer(GL_NONE);
            glReadBuffer(GL_NONE);
        }
        if (depth != 0) glFramebufferTexture2D(GL_FRAMEBUFFER, GL_DEPTH_ATTACHMENT, GL_TEXTURE_2D, depth, 0);
        int s = glCheckFramebufferStatus(GL_FRAMEBUFFER);
        if (s != GL_FRAMEBUFFER_COMPLETE) throw new IllegalStateException("picture buffer " + s);
        return f;
    }

    private static void drop(int buffer, int... textures) {
        if (buffer != 0) glDeleteFramebuffers(buffer);
        for (int t : textures) if (t != 0) glDeleteTextures(t);
    }

    /** Buffers of the right size; false when the plain way has to do. */
    static boolean ready(int w, int h) {
        if (!on()) return false;
        try {
            if (cast == 0) {
                cast = Gfx.link(CASTV, CASTF);
                air = Gfx.link(Q, AIR);
                last = Gfx.link(Q, LAST);
                moonTex = texture(SIDE, SIDE, GL14.GL_DEPTH_COMPONENT24, GL_DEPTH_COMPONENT, GL_NEAREST);
                moonBuf = buffer(0, moonTex);
                lampTex = texture(SIDE, SIDE, GL14.GL_DEPTH_COMPONENT24, GL_DEPTH_COMPONENT, GL_NEAREST);
                lampBuf = buffer(0, lampTex);
            }
            if (sw != w || sh != h) {
                drop(scene, sceneColor, sceneDepth);
                drop(half, halfColor);
                drop(mirrorBuf, mirrorTex, mirrorDepth);
                sw = w;
                sh = h;
                hw = Math.max(1, w / 2);
                hh = Math.max(1, h / 2);
                sceneColor = texture(w, h, GL_RGBA16F, GL_RGBA, GL_LINEAR);
                sceneDepth = texture(w, h, GL14.GL_DEPTH_COMPONENT24, GL_DEPTH_COMPONENT, GL_NEAREST);
                scene = buffer(sceneColor, sceneDepth);
                halfColor = texture(hw, hh, GL_RGBA16F, GL_RGBA, GL_NEAREST);
                half = buffer(halfColor, 0);
                mw = hw;
                mh = hh;
                mirrorTex = texture(mw, mh, GL_RGBA16F, GL_RGBA, GL_LINEAR);
                glGenerateMipmap(GL_TEXTURE_2D);
                glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MIN_FILTER, GL_LINEAR_MIPMAP_LINEAR);
                mirrorDepth = texture(mw, mh, GL14.GL_DEPTH_COMPONENT24, GL_DEPTH_COMPONENT, GL_NEAREST);
                mirrorBuf = buffer(mirrorTex, mirrorDepth);
            }
            return true;
        } catch (Exception e) {
            fail("no buffers for it", e);
            MC.getFramebuffer()
                .bindFramebuffer(true);
            return false;
        }
    }

    static void bind(int unit, int texture) {
        GL13.glActiveTexture(GL13.GL_TEXTURE0 + unit);
        glBindTexture(GL_TEXTURE_2D, texture);
        GL13.glActiveTexture(GL13.GL_TEXTURE0);
    }

    // ---------------------------------------------------------------- lamps with shadows

    /** One quarter of the map: which light has it, how strong its shadow is by now. */
    private static final class Slot {

        float x, y, z, k;
        boolean wanted, drawn;
    }

    private static final Slot[] SLOT = new Slot[SLOTS];
    static {
        for (int i = 0; i < SLOTS; i++) SLOT[i] = new Slot();
    }

    static void forget() {
        for (Slot s : SLOT) s.k = s.y = 0;
        for (Slot s : SLOT) s.drawn = false;
    }

    /** Number of the quarter and the strength for a light, -1 for one without. */
    static float[] slot(float[] l) {
        if (on() && level > 1) for (int i = 0; i < SLOTS; i++) if (SLOT[i].drawn && SLOT[i].k > 0 && SLOT[i].x == l[0] && SLOT[i].y == l[1] && SLOT[i].z == l[2]) return new float[] { i, SLOT[i].k };
        return new float[] { -1, 0 };
    }

    /** The nearest lamps that hang above somebody get a quarter; a new one comes and an old one goes little by little. */
    private static void choose(List<float[]> lights, double fx, double fz, double fy, float dt) {
        java.util.ArrayList<float[]> l = new java.util.ArrayList<>();
        for (float[] q : lights) {
            boolean twin = false;
            for (float[] o : l) twin |= o[0] == q[0] && o[1] == q[1] && o[2] == q[2];
            if (!twin && q[1] - fy > 1.75 && q[1] - fy < 9 && q[6] > 2.5F && q[3] + q[4] + q[5] > 0.5F && Math.hypot(q[0] - fx, q[2] - fz) < q[6] + 9) l.add(q);
        }
        l.sort((a, b) -> Double.compare(Math.hypot(a[0] - fx, a[2] - fz), Math.hypot(b[0] - fx, b[2] - fz)));
        int max = level > 2 ? SLOTS : 2;
        for (Slot s : SLOT) s.wanted = false;
        for (int pass = 0; pass < 2; pass++) for (int i = 0; i < Math.min(max, l.size()); i++) {
            float[] q = l.get(i);
            Slot own = null, free = null;
            for (int k = 0; k < max; k++) {
                Slot s = SLOT[k];
                if (s.x == q[0] && s.y == q[1] && s.z == q[2]) own = s;
                else if (!s.wanted && s.k <= 0) free = s;
            }
            if (own != null) own.wanted = true;
            else if (pass == 1 && free != null) {
                free.x = q[0];
                free.y = q[1];
                free.z = q[2];
                free.wanted = true;
                free.drawn = false;
            }
        }
        for (Slot s : SLOT) s.k = Math.max(0, Math.min(1, s.k + (s.wanted ? s.drawn ? dt * 3 : 0 : -dt * 3)));
    }

    /** Draws the maps: that of the moon always, those of the lamps in turns. */
    static void shadows(List<float[]> lights, double fx, double fy, double fz, float dist, float dt, boolean table) {
        choose(lights, fx, fz, fy, dt);
        boolean lamp = false;
        for (Slot s : SLOT) lamp |= s.wanted || s.k > 0;
        turn++;
        boolean moon = !table && (turn % 3 == 0 || !lamp && turn % 2 == 0 || moonOf != Stage.shown), all = moonOf != Stage.shown; // one map in a frame is enough, nobody runs that fast
        moonOf = Stage.shown;
        Gfx.mute = true;
        GL20.glUseProgram(cast);
        glEnable(GL_POLYGON_OFFSET_FILL);
        glDepthMask(true);
        glClearDepth(1);
        if (moon) {
            span = table ? 9 : Math.min(34, 10 + dist * 0.85F);
            float step = span * 2 / SIDE * 4; // the map moves by whole points, or the edges would crawl
            float a = Math.round((fx * R[0] + fz * R[2]) / step) * step, b = Math.round((fx * U[0] + fy * U[1] + fz * U[2]) / step) * step, c = (float) (fx * L[0] + fy * L[1] + fz * L[2]);
            cx = R[0] * a + U[0] * b + L[0] * c;
            cy = R[1] * a + U[1] * b + L[1] * c;
            cz = R[2] * a + U[2] * b + L[2] * c;
            glBindFramebuffer(GL_FRAMEBUFFER, moonBuf);
            glViewport(0, 0, SIDE, SIDE);
            glClear(GL_DEPTH_BUFFER_BIT);
            glPolygonOffset(1.6F, 3);
            Gfx.set(cast, "moonv", 1 / span, 40, 0, 0);
            Gfx.set(cast, "at", cx, cy, cz, 0);
            Stage.casters(fx, fz, span * 1.15);
        }
        if (level > 1 && lamp && (turn % 3 == 1 || all)) {
            glBindFramebuffer(GL_FRAMEBUFFER, lampBuf);
            glEnable(GL_SCISSOR_TEST);
            glPolygonOffset(1.2F, 2);
            int done = 0;
            for (int i = 0; i < SLOTS; i++) {
                int n = (next + i) % SLOTS;
                Slot s = SLOT[n];
                if (!s.wanted && s.k <= 0) continue;
                if (done >= 1 && (s.drawn || !all)) continue;
                done++;
                drawnLast = n;
                int q = SIDE / 2;
                glViewport(n % 2 * q, n / 2 * q, q, q);
                glScissor(n % 2 * q, n / 2 * q, q, q);
                glClear(GL_DEPTH_BUFFER_BIT);
                Gfx.set(cast, "at", s.x, s.y, s.z, 1);
                Stage.casters(s.x, s.z, 7.5);
                s.drawn = true;
            }
            next = (drawnLast + 1) % SLOTS;
            glDisable(GL_SCISSOR_TEST);
        }
        glDisable(GL_POLYGON_OFFSET_FILL);
        Gfx.mute = false;
    }

    /** Into the mirror: the world under the ground, turned over. False when there is none to be drawn. */
    static boolean mirror() {
        if (level < 3) return false;
        glBindFramebuffer(GL_FRAMEBUFFER, mirrorBuf);
        glViewport(0, 0, mw, mh);
        glClearColor(0, 0, 0, 0);
        glClear(GL_COLOR_BUFFER_BIT | GL_DEPTH_BUFFER_BIT);
        return true;
    }

    static void mirrored() {
        GL13.glActiveTexture(GL13.GL_TEXTURE0 + MIRROR);
        glBindTexture(GL_TEXTURE_2D, mirrorTex);
        glGenerateMipmap(GL_TEXTURE_2D);
        GL13.glActiveTexture(GL13.GL_TEXTURE0);
    }

    static void begin() {
        glBindFramebuffer(GL_FRAMEBUFFER, scene);
        glViewport(0, 0, sw, sh);
    }

    /** What the shader of the scene has to know of all this. */
    static void uniforms(boolean table, boolean mirror) {
        bind(MOON, moonTex);
        bind(LAMPS, lampTex);
        if (!mirror) bind(MIRROR, mirrorTex);
        bind(SKY, sky);
        uni("post", 1);
        uni("moonv", 1 / span, 40, 0, table ? 0 : shade());
        uni("moonc", cx, cy, cz, 0);
        uni("plane", plane, mirror || table || level < 3 ? 0 : 1, 1F / sw, 1F / sh);
        uni("envk", table ? 0.12F : Glow.outside ? 1 : 0.3F);
        uni("affine", table ? 0 : 0.4F);
    }

    /** Where there is no sky the "moon" is only a light from somewhere above. */
    private static float shade() {
        return Glow.outside && !shown().name.equals("metro") ? 0.9F : 0.5F;
    }

    private static final float[][] GRADES = { { 0.93F, 1.02F, 1.06F, 1.09F, 1.0F, 0.88F }, { 0.96F, 1.05F, 1.0F, 1.07F, 1.02F, 0.88F }, { 1.1F, 0.94F, 0.94F, 1.09F, 0.99F, 0.9F }, { 1.03F, 0.98F, 1.0F, 1.1F, 1.0F, 0.87F }, { 0.96F, 1.08F, 0.9F, 1.0F, 1.05F, 0.86F } };

    private static float[] grade(Scene s) {
        String n = " " + s.name + " ";
        return GRADES[" metro morgue clinic aurora ".contains(n) ? 1 : " womb crypt court ".contains(n) ? 2 : " club den opera refuge elysium pavilion ".contains(n) ? 3 : " hearth ".contains(n) ? 4 : 0];
    }

    /** From the scene to the coarse picture that is enlarged afterwards; the matrices are those of a flat sheet when it returns. */
    static void finish(net.minecraft.client.shader.Framebuffer to, List<float[]> lights, double[] eye, double[] at, float fov, float near, float far, boolean table) {
        double x = at[0] - eye[0], y = at[1] - eye[1], z = at[2] - eye[2], l = Math.sqrt(x * x + y * y + z * z), t = Math.tan(Math.toRadians(fov / 2)), w = t * MC.displayWidth / MC.displayHeight, g = Math.hypot(x, z);
        x /= l;
        y /= l;
        z /= l;
        g /= l;
        float[] ahead = { (float) x, (float) y, (float) z }, across = { (float) (-z / g * w), 0, (float) (x / g * w) }, above = { (float) (-x * y / g * t), (float) (g * t), (float) (-z * y / g * t) };
        glDisable(GL_DEPTH_TEST);
        glDisable(GL_BLEND);
        glDisable(GL_CULL_FACE);
        glDepthMask(false);
        glColor4f(1, 1, 1, 1);
        boolean deep = level > 1;
        for (int p = deep ? 0 : 1; p < 2; p++) {
            int q = p == 0 ? air : last;
            GL20.glUseProgram(q);
            if (p == 0) {
                glBindFramebuffer(GL_FRAMEBUFFER, half);
                glViewport(0, 0, hw, hh);
                Gfx.unit(q, "moonmap", MOON);
                Gfx.unit(q, "lampmap", LAMPS);
                Gfx.set(q, "size", hw, hh, 1F / sw, 1F / sh);
                Gfx.set(q, "moonv", 1 / span, 40, 0, table ? 0 : shade());
                Gfx.set(q, "moonc", cx, cy, cz, 0);
                Gfx.set(q, "moon", shown().moon[0], shown().moon[1], shown().moon[2]);
                Gfx.set(q, "ground", (float) Stage.fy, 0, 0, table ? 0.5F : Glow.outside ? 1 : 0.6F);
                Gfx.lights(q);
            } else {
                to.bindFramebuffer(true);
                Gfx.unit(q, "tex", 0);
                Gfx.unit(q, "air", LAMPS);
                Gfx.set(q, "fit", hw, hh, 1F / hw, 1F / hh);
                float[] c = grade(shown());
                Gfx.set(q, "dark", c[0], c[1], c[2]);
                Gfx.set(q, "bright", c[3], c[4], c[5]);
                Gfx.set(q, "ssr", deep ? 1F : 0);
                Gfx.set(q, "few", 52F);
                Gfx.set(q, "light", table ? 1.15F : " metro forest crypt ".contains(" " + shown().name + " ") ? 1.7F : 1.3F);
                bind(LAMPS, deep ? halfColor : blank());
                bind(0, sceneColor);
            }
            Gfx.unit(q, "depth", MOON - 2);
            bind(MOON - 2, sceneDepth);
            Gfx.set(q, "eye", (float) eye[0], (float) eye[1], (float) eye[2]);
            Gfx.set(q, "ahead", ahead);
            Gfx.set(q, "across", across);
            Gfx.set(q, "above", above);
            Gfx.set(q, "lens", near, far);
            sheet();
        }
        GL20.glUseProgram(0);
        for (int u = 2; u <= SKY; u++) bind(u, 0);
        glDepthMask(true);
    }

    private static Scene shown() {
        return Stage.shown;
    }

    private static int blank;

    /** No light in the air and no shade: for a card that has no time for them. */
    private static int blank() {
        if (blank == 0) {
            blank = glGenTextures();
            glBindTexture(GL_TEXTURE_2D, blank);
            FloatBuffer b = BufferUtils.createFloatBuffer(4);
            b.put(new float[] { 0, 0, 0, 1 })
                .flip();
            glTexImage2D(GL_TEXTURE_2D, 0, GL_RGBA16F, 1, 1, 0, GL_RGBA, GL_FLOAT, b);
            glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MIN_FILTER, GL_NEAREST);
            glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MAG_FILTER, GL_NEAREST);
        }
        return blank;
    }

    private static void sheet() {
        glMatrixMode(GL_PROJECTION);
        glPushMatrix();
        glLoadIdentity();
        glOrtho(0, 1, 0, 1, -10, 10);
        glMatrixMode(GL_MODELVIEW);
        glPushMatrix();
        glLoadIdentity();
        glBegin(GL_QUADS);
        glTexCoord2f(0, 0);
        glVertex2f(0, 0);
        glTexCoord2f(1, 0);
        glVertex2f(1, 0);
        glTexCoord2f(1, 1);
        glVertex2f(1, 1);
        glTexCoord2f(0, 1);
        glVertex2f(0, 1);
        glEnd();
        glPopMatrix();
        glMatrixMode(GL_PROJECTION);
        glPopMatrix();
        glMatrixMode(GL_MODELVIEW);
    }

    // ---------------------------------------------------------------- the sky

    private static final int ENV = 512;

    private static float value(float[] g, int n, float x, float y) {
        int a = (int) Math.floor(x), b = (int) Math.floor(y);
        float u = x - a, v = y - b;
        u = u * u * (3 - 2 * u);
        v = v * v * (3 - 2 * v);
        a &= n - 1;
        b &= n - 1;
        int c = a + 1 & n - 1, d = b + 1 & n - 1;
        return (g[b * n + a] * (1 - u) + g[b * n + c] * u) * (1 - v) + (g[d * n + a] * (1 - u) + g[d * n + c] * u) * v;
    }

    /** The whole sky in one square, brighter than white where the moon stands: the middle is above the head, the edge the horizon, and what is below is its mirror image. */
    static void paint(Scene s) {
        if (!Gfx.rich) return;
        if (sky != 0) glDeleteTextures(sky);
        Random r = new Random(s.name.hashCode());
        float[] g = new float[64 * 64], f = s.fog;
        for (int i = 0; i < g.length; i++) g[i] = r.nextFloat();
        String style = Sky.style(s.name);
        boolean under = style.equals("under") || style.equals("womb"), odd = style.equals("nowhere"), town = !under && !odd && !style.equals("forest");
        float wet = s.rain ? 0.42F : 0.56F;
        FloatBuffer b = BufferUtils.createFloatBuffer(ENV * ENV * 3);
        for (int j = 0; j < ENV; j++) for (int i = 0; i < ENV; i++) {
            float u = (i + 0.5F) / ENV * 2 - 1, v = (j + 0.5F) / ENV * 2 - 1, q = Math.min(1, u * u + v * v), y = (1 - q) / (1 + q), x = u * (1 + y), z = v * (1 + y);
            float low = (float) Math.exp(-y * 5), k = under ? 0.5F + 0.5F * y : 0.45F + 1.25F * low;
            float R = f[0] * k, G = f[1] * k, B = f[2] * k;
            if (!under) {
                float h = 1 / (y + 0.18F), px = x * h * 2.6F + 20, pz = z * h * 2.6F + 20, c = 0, a = 0.5F, m = 1;
                for (int o = 0; o < 5; o++, a *= 0.5F, m *= 2.03F) c += value(g, 64, px * m, pz * m) * a;
                float cover = Math.max(0, Math.min(1, (c - wet) * 4.2F)), moon = x * L[0] + y * L[1] + z * L[2], halo = (float) Math.pow(Math.max(0, moon), 24), thin = 1 - cover * 0.88F;
                float star = r.nextFloat() > 0.9988F && y > 0.1F ? 0.25F + r.nextFloat() * 0.8F : 0;
                float disc = odd ? 0 : Math.max(0, Math.min(1, (moon - 0.9975F) * 900)) * (0.75F + 0.35F * value(g, 64, x * 60, z * 60)), glow = town ? low * 0.11F * (0.6F + 0.8F * cover) : 0, lit = cover * (0.035F + halo * 0.5F) * (1.25F - c);
                R += (star * 0.9F + disc * 7) * thin + lit * (s.moon[0] + 0.35F) + glow * 1.25F + halo * 0.06F;
                G += (star * 0.95F + disc * 6.8F) * thin + lit * (s.moon[1] + 0.35F) + glow * 0.78F + halo * 0.065F;
                B += (star + disc * 6) * thin + lit * (s.moon[2] + 0.35F) + glow * 0.5F + halo * 0.085F;
                if (odd) {
                    float t = (float) Math.max(0, Math.sin(Math.atan2(x, z) * 3 + y * 9 + c * 9)) * 0.1F;
                    R += t * f[0] * 6;
                    G += t * f[1] * 7;
                    B += t * f[2] * 5;
                }
            }
            b.put(R)
                .put(G)
                .put(B);
        }
        b.flip();
        sky = glGenTextures();
        glBindTexture(GL_TEXTURE_2D, sky);
        glPixelStorei(GL_UNPACK_ROW_LENGTH, 0);
        glTexImage2D(GL_TEXTURE_2D, 0, GL_RGB16F, ENV, ENV, 0, GL_RGB, GL_FLOAT, b);
        glGenerateMipmap(GL_TEXTURE_2D);
        glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MIN_FILTER, GL_LINEAR_MIPMAP_LINEAR);
        glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MAG_FILTER, GL_LINEAR);
        glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_WRAP_S, GL12.GL_CLAMP_TO_EDGE);
        glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_WRAP_T, GL12.GL_CLAMP_TO_EDGE);
    }
}
