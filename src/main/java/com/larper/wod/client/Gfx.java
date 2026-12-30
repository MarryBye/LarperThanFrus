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

    /** How many lights a point of the picture can feel at once. */
    static final int LIGHTS = 16;

    private static final String VERT = "#version 120\n" + "uniform vec2 res; uniform vec4 fogv; uniform vec4 focus; uniform float flatten, lax;\n"
        + "varying vec3 wp, nn, vc; varying vec2 uv; varying float fog, wet;\n"
        + "void main(){ vec4 w=gl_ModelViewMatrix*gl_Vertex; wp=w.xyz; vec4 c=gl_ProjectionMatrix*w; vec3 n=normalize(mat3(gl_ModelViewMatrix)*gl_Normal); nn=n;\n"
        // a corner moved to a whole pixel takes the depth its own plane has there, or flat things lying close to each other cut one another to triangles
        + " if(c.w>0.1){ vec2 p=c.xy/c.w, s=floor(p*res+0.5)/res; vec3 u=mix(n,vec3(0.0,1.0,0.0),flatten); vec4 q=vec4(u,-dot(u,w.xyz))*gl_ProjectionMatrixInverse; float d=-dot(q.xy,s-p), m=0.0015/c.w; d=lax<0.5 && abs(q.z)*m>abs(d) ? d/q.z : 0.0; c.xy=s*c.w; c.z+=d*c.w; }\n"
        + " vc=gl_Color.rgb; wet=1.0-gl_Color.a; float dist=length((w.xyz-focus.xyz)*vec3(1.0,focus.w,1.0)); fog=clamp((dist-fogv.x)/(fogv.y-fogv.x),0.0,1.0); fog=max(fog*fog*(3.0-2.0*fog)*fogv.w,fogv.z);\n"
        + " uv=gl_MultiTexCoord0.xy; gl_Position=c; }";
    /** The light is reckoned for every point: lamps with a direction (ld) shine in a cone; what is wet gives the lamps back; a thin mist crawls over the ground. */
    private static final String FRAG = "#version 120\n" + "uniform sampler2D tex; uniform vec3 fogc, amb, moon, eye; uniform vec4 tint, mist; uniform float sieve, emit, time, rain; uniform vec4 lp[" + LIGHTS + "], lc[" + LIGHTS + "], ld[" + LIGHTS + "];\n" + "varying vec3 wp, nn, vc; varying vec2 uv; varying float fog, wet; uniform vec4 cam; uniform vec4 hole[4]; uniform vec4 spot[4];\n"
        + "float bayer(vec2 p){ vec2 a=floor(mod(p,2.0)); vec2 b=floor(mod(p/2.0,2.0)); return (mod(2.0*a.x+3.0*a.y,4.0)*4.0+mod(2.0*b.x+3.0*b.y,4.0))/16.0-0.47; }\n"
        + "float h2(vec2 p){ return fract(sin(dot(p,vec2(12.98,78.23)))*43758.5); } float vn(vec2 p){ vec2 i=floor(p), f=fract(p); f=f*f*(3.0-2.0*f); return mix(mix(h2(i),h2(i+vec2(1.0,0.0)),f.x),mix(h2(i+vec2(0.0,1.0)),h2(i+vec2(1.0,1.0)),f.x),f.y); }\n"
        + "void main(){ if(cam.z>0.5) for(int i=0;i<4;i++){ float a=dot(wp.xz-spot[i].xy,cam.xy); if(a>0.3 && distance(gl_FragCoord.xy,hole[i].xy)/max(hole[i].z,0.01)+bayer(gl_FragCoord.xy)*0.3<1.0) discard; }\n"
        + " vec4 t=texture2D(tex,uv); if(t.a<0.4 || sieve>0.5 && mod(floor(gl_FragCoord.x)+floor(gl_FragCoord.y),2.0)<0.5) discard;\n"
        + " vec3 l=vec3(1.0), g=vec3(0.0); if(emit<0.99){ vec3 n=normalize(nn), v=normalize(eye-wp), m=n; float w=wet*rain; if(w>0.0){ w*=wet>0.9 ? 1.0 : smoothstep(0.32,0.78,vn(wp.xz*0.55)*0.7+vn(wp.xz*2.3)*0.3); vec2 q=wp.xz*3.1+vec2(time*0.5,-time*0.35); m=normalize(n+vec3(vn(q)-0.5,0.0,vn(q+7.7)-0.5)*(wet>0.9 ? 0.05 : 0.16)); }\n"
        + "  l=amb*(0.75+0.25*n.y)+moon*max(dot(n,normalize(vec3(-0.5,0.8,0.45))),0.0);\n"
        + "  for(int i=0;i<" + LIGHTS + ";i++){ vec3 d=lp[i].xyz-wp; float r=length(d), far=max(lp[i].w,0.01); if(r<far*2.2){ d/=max(r,0.001); float a=max(0.0,1.0-r/far), k=1.0; if(ld[i].w>-0.5) k=mix(0.05,1.0,smoothstep(ld[i].w,mix(ld[i].w,1.0,0.5),dot(-d,ld[i].xyz)));\n"
        + "   l+=lc[i].rgb*a*k*(0.35+0.65*max(dot(n,d),0.0))*1.5; if(w>0.0){ float s=max(dot(m,normalize(d+v)),0.0); g+=lc[i].rgb*w*max(0.0,1.0-r/(far*2.2))*(pow(s,90.0)*0.85+pow(s,14.0)*(wet>0.9 ? 0.22 : 0.06)); } } }\n"
        + "  if(w>0.0) g+=(moon*0.5+fogc*0.8)*w*(wet>0.9 ? 0.2+0.8*pow(1.0-max(dot(m,v),0.0),2.0) : 0.55*pow(1.0-max(dot(m,v),0.0),3.0)); l=mix(l,vec3(1.0),emit); }\n"
        + " vec3 c=t.rgb*vc*l*(wet>0.9 ? 0.55 : 1.0)+g; c=mix(c,tint.rgb,tint.a);\n"
        + " if(mist.x>0.0){ float h=exp(-max(wp.y-mist.y,0.0)*1.15), n=vn(wp.xz*0.23+vec2(time*0.11,time*0.05))*0.65+vn(wp.xz*0.7-vec2(time*0.16,0.0))*0.35; c=mix(c,fogc*1.15+l*0.055*(1.0-emit),clamp(mist.x*h*(0.25+1.25*n),0.0,0.6)); }\n"
        + " c=mix(c,fogc,fog); c=floor(c*88.0+0.5+bayer(gl_FragCoord.xy)*0.9)/88.0; gl_FragColor=vec4(c,1.0); }";
    /** The same scene for a card that can do more: relief and roughness of every surface, soft shadows, a sky that is reflected, a mirror under wet ground, light under the skin. */
    private static final String RICHV = VERT.replace("varying vec2 uv;", "varying vec2 uv; varying vec3 uva;")
        .replace("uv=gl_MultiTexCoord0.xy;", "uv=gl_MultiTexCoord0.xy; float ww=max(c.w,0.1); uva=vec3(uv*ww,ww);");
    private static final String RICHF = "#version 120\n" + "uniform sampler2D tex, relief, mirror, env; uniform vec3 fogc, amb, moon, eye; uniform vec4 tint, mist, moonc, plane; uniform vec2 cut; uniform float sieve, emit, time, rain, post, envk, affine, vault;\n"
        + "varying vec3 wp, nn, vc; varying vec2 uv; varying vec3 uva; varying float fog, wet; uniform vec4 cam; uniform vec4 hole[4]; uniform vec4 spot[4];\n" + Light.SHARED + Light.SOFT
        + "float bayer(vec2 p){ vec2 a=floor(mod(p,2.0)); vec2 b=floor(mod(p/2.0,2.0)); return (mod(2.0*a.x+3.0*a.y,4.0)*4.0+mod(2.0*b.x+3.0*b.y,4.0))/16.0-0.47; }\n"
        + "float h2(vec2 p){ return fract(sin(dot(p,vec2(12.98,78.23)))*43758.5); } float vn(vec2 p){ vec2 i=floor(p), f=fract(p); f=f*f*(3.0-2.0*f); return mix(mix(h2(i),h2(i+vec2(1.0,0.0)),f.x),mix(h2(i+vec2(0.0,1.0)),h2(i+vec2(1.0,1.0)),f.x),f.y); }\n"
        + "vec3 heaven(vec3 d, float b){ return texture2D(env,d.xz/(1.0+abs(d.y))*0.5+0.5,b).rgb; }\n"
        + "void main(){ if(cut.y>0.5 && wp.y<cut.x) discard; if(cam.z>0.5) for(int i=0;i<4;i++){ float a=dot(wp.xz-spot[i].xy,cam.xy); if(a>0.3 && distance(gl_FragCoord.xy,hole[i].xy)/max(hole[i].z,0.01)+bayer(gl_FragCoord.xy)*0.3<1.0) discard; }\n"
        + " vec2 q=mix(uv,uva.xy/uva.z,affine); vec4 t=texture2D(tex,q); if(t.a<0.4 || sieve>0.5 && mod(floor(gl_FragCoord.x)+floor(gl_FragCoord.y),2.0)<0.5) discard;\n"
        + " vec3 v=normalize(eye-wp); if(vault>0.5){ gl_FragColor=vec4(heaven(-v,0.0),0.0); return; }\n"
        + " vec3 l=vec3(1.0), g=vec3(0.0); float back=0.0, lose=1.0; if(emit<0.99){ vec3 n=normalize(nn), m=n; vec4 mt=texture2D(relief,q); float ro=mt.b, iron=step(0.9,mt.a), skin=step(0.3,mt.a)*step(mt.a,0.7), w=wet*rain;\n"
        + "  if(w>0.0) w*=wet>0.9 ? 1.0 : smoothstep(0.32,0.78,vn(wp.xz*0.55)*0.7+vn(wp.xz*2.3)*0.3);\n"
        + "  vec3 p1=dFdx(wp), p2=dFdy(wp); vec2 u1=dFdx(q), u2=dFdy(q); vec3 a1=cross(p2,n), a2=cross(n,p1), T=a1*u1.x+a2*u2.x, B=a1*u1.y+a2*u2.y; float big=max(dot(T,T),dot(B,B)); if(big>0.0) m=normalize(n+(T*(mt.x*2.0-1.0)+B*(mt.y*2.0-1.0))*inversesqrt(big)*(1.0-w*0.8));\n"
        + "  if(w>0.0){ vec2 o=wp.xz*3.1+vec2(time*0.5,-time*0.35); m=normalize(m+vec3(vn(o)-0.5,0.0,vn(o+7.7)-0.5)*(wet>0.9 ? 0.05 : 0.14)); } ro=mix(ro,wet>0.9 ? 0.03 : 0.1,w);\n"
        + "  float rnd=ign(gl_FragCoord.xy), ml=dot(m,ML), ms=ml>-0.5*skin ? moonshade(wp,n,rnd) : 1.0; l=amb*(0.85+0.3*m.y)+heaven(m,6.5)*envk*0.5+moon*max(ml,0.0)*ms*1.12+moon*skin*ms*vec3(0.34,0.1,0.06)*smoothstep(-0.5,0.25,ml);\n"
        + "  float hard=exp2(1.0+8.5*(1.0-ro)), dull=(hard+8.0)*0.0042*(1.0+iron*5.0); for(int i=0;i<" + LIGHTS + ";i++){ vec3 d=lp[i].xyz-wp; float r=length(d), far=max(lp[i].w,0.01); if(r<far*2.2){ d/=max(r,0.001); float a=max(0.0,1.0-r/far), k=1.0, s=1.0, nl=dot(m,d); if(ld[i].w>-0.5) k=mix(0.05,1.0,smoothstep(ld[i].w,mix(ld[i].w,1.0,0.5),dot(-d,ld[i].xyz)));\n"
        + "   if(ls[i].x>-0.5) s=lampshade(wp,n,lp[i],ls[i],rnd); vec3 f=vec3(0.24*(0.45+0.55*s)+0.8*max(nl,0.0)*s); if(skin>0.5) f+=s*vec3(0.3,0.08,0.05)*(smoothstep(-0.55,0.25,nl)+pow(max(dot(-v,d),0.0),3.0)); l+=lc[i].rgb*a*k*f*1.5;\n"
        + "   float h=max(dot(m,normalize(d+v)),0.0), o=max(0.0,1.0-r/(far*2.2))*s; g+=lc[i].rgb*o*(min(pow(h,hard)*dull,2.0)*k*a+(w>0.0 ? w*(pow(h,90.0)*0.8+pow(h,14.0)*(wet>0.9 ? 0.16 : 0.05)) : 0.0)); } }\n"
        + "  g+=moon*ms*min(pow(max(dot(m,normalize(ML+v)),0.0),hard)*dull*1.5,1.5); float f0=mix(0.05,0.45,iron), fr=f0+(1.0-f0)*pow(1.0-max(dot(m,v),0.0),5.0), sm=(1.0-ro)*(1.0-ro), up=smoothstep(0.75,0.95,n.y), k=wet>0.9 ? 0.62+0.38*fr : max(w*(0.52+0.45*fr),sm*(fr*1.3+0.75*up)); k=min(k,0.85);\n"
        + "  vec3 e=heaven(reflect(-v,m),ro*6.0)*envk; if(plane.y>0.5 && up>0.5 && abs(wp.y-plane.x)<0.3){ vec4 pr=texture2D(mirror,gl_FragCoord.xy*plane.zw+(m.xz-n.xz)*0.085,ro*4.0); e=mix(e,min(pr.rgb/max(pr.a,0.05),vec3(3.0)),clamp(pr.a,0.0,1.0)); } else back=k; g+=e*k*mix(vec3(1.0),t.rgb*vc*2.0,iron); lose=(1.0-k*0.45-w*0.15)*(wet>0.9 ? 0.6 : 1.0); l=mix(l,vec3(1.0),emit); lose=mix(lose,1.0,emit); g*=1.0-emit; }\n"
        + " vec3 c=t.rgb*vc*l*lose+g; c=mix(c,tint.rgb,tint.a);\n"
        + " if(mist.x>0.0){ float h=exp(-max(wp.y-mist.y,0.0)*1.15), n=vn(wp.xz*0.23+vec2(time*0.11,time*0.05))*0.65+vn(wp.xz*0.7-vec2(time*0.16,0.0))*0.35; c=mix(c,fogc*1.15+l*0.055*(1.0-emit),clamp(mist.x*h*(0.25+1.25*n),0.0,0.6)); }\n"
        + " c=mix(c,fogc,fog); if(post>0.5) gl_FragColor=vec4(c,cut.y>0.5 ? 1.0 : back*(1.0-fog)); else gl_FragColor=vec4(floor(c*88.0+0.5+bayer(gl_FragCoord.xy)*0.9)/88.0,1.0); }";
    /** The better shader is at work; numbers for it are held back while a map of shadows is drawn. */
    static boolean rich, mute;
    static int program;
    private static final Map<String, Integer> UNI = new HashMap<>();

    static void init() {
        if (program != 0) return;
        program = -1;
        if (Light.able()) try {
            program = link(RICHV, RICHF);
            rich = true;
            GL20.glUseProgram(program);
            String[] maps = { "tex", "relief", "moonmap", "lampmap", "mirror", "env" };
            int[] at = { 0, Light.RELIEF, Light.MOON, Light.LAMPS, Light.MIRROR, Light.SKY };
            for (int i = 0; i < maps.length; i++) GL20.glUniform1i(GL20.glGetUniformLocation(program, maps[i]), at[i]);
            GL20.glUseProgram(0);
            return;
        } catch (Exception e) {
            program = -1;
            Light.fail("no shader for it", e);
        }
        try {
            program = link(VERT, FRAG);
        } catch (Exception e) {
            Wod.LOG.error("No PS1 shader, plain drawing instead", e);
        }
    }

    static int link(String vert, String frag) {
        int v = compile(GL20.GL_VERTEX_SHADER, vert), f = compile(GL20.GL_FRAGMENT_SHADER, frag), p = GL20.glCreateProgram();
        GL20.glAttachShader(p, v);
        GL20.glAttachShader(p, f);
        GL20.glLinkProgram(p);
        if (GL20.glGetProgrami(p, GL20.GL_LINK_STATUS) == 0) throw new IllegalStateException(GL20.glGetProgramInfoLog(p, 2000));
        return p;
    }

    /** A number for one of the other programs, which has to be in use. */
    static void set(int p, String name, float... v) {
        int l = UNI.computeIfAbsent(p + "." + name, n -> GL20.glGetUniformLocation(p, name));
        if (v.length == 1) GL20.glUniform1f(l, v[0]);
        else if (v.length == 2) GL20.glUniform2f(l, v[0], v[1]);
        else if (v.length == 3) GL20.glUniform3f(l, v[0], v[1], v[2]);
        else GL20.glUniform4f(l, v[0], v[1], v[2], v[3]);
    }

    static void unit(int p, String name, int n) {
        GL20.glUniform1i(UNI.computeIfAbsent(p + "." + name, q -> GL20.glGetUniformLocation(p, name)), n);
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
        if (program <= 0 || mute) return;
        int l = UNI.computeIfAbsent(name, n -> GL20.glGetUniformLocation(program, n));
        if (v.length == 1) GL20.glUniform1f(l, v[0]);
        else if (v.length == 2) GL20.glUniform2f(l, v[0], v[1]);
        else if (v.length == 3) GL20.glUniform3f(l, v[0], v[1], v[2]);
        else GL20.glUniform4f(l, v[0], v[1], v[2], v[3]);
    }

    private static final FloatBuffer LP = BufferUtils.createFloatBuffer(LIGHTS * 4), LC = BufferUtils.createFloatBuffer(LIGHTS * 4), LD = BufferUtils.createFloatBuffer(LIGHTS * 4), LS = BufferUtils.createFloatBuffer(LIGHTS * 4);

    /** How strongly a light burns at this moment: a lamp trembles and goes out for a blink, a beacon turns. */
    static float flicker(float[] l, float t) {
        float own = l[0] * 1.7F + l[2] * 2.3F;
        if (l[7] == 1) return 0.88F + 0.12F * (float) Math.sin(t * 9 + own) - (Math.sin(t * 1.7 + l[0]) > 0.985 ? 0.6F : 0);
        return l[7] == 3 ? Math.sin(t * 3) > 0 ? 1 : 0.1F : 1;
    }

    /** The nearest lights: x y z r g b radius flicker(1 lamp, 2 disco, 3 beacon) [direction x y z, cosine of the half angle]. */
    static void lights(List<float[]> all, double fx, double fz, float t) {
        if (program <= 0) return;
        all.sort((a, b) -> Double.compare(Math.hypot(a[0] - fx, a[2] - fz) - a[6], Math.hypot(b[0] - fx, b[2] - fz) - b[6]));
        List<float[]> near = new java.util.ArrayList<>(all.subList(0, Math.min(LIGHTS, all.size())));
        if (rich) near.sort((a, b) -> Float.compare(Light.slot(b)[1] > 0 ? 1 : 0, Light.slot(a)[1] > 0 ? 1 : 0)); // those with shadows stand first
        all = near;
        LS.clear();
        LP.clear();
        LC.clear();
        LD.clear();
        for (int i = 0; i < LIGHTS; i++) {
            float[] l = i < all.size() ? all.get(i) : new float[] { 0, -99, 0, 0, 0, 0, 0.1F, 0 };
            float k = flicker(l, t), r = l[3], g = l[4], b = l[5];
            if (l[7] == 2) {
                r = 0.3F + 0.3F * (float) Math.sin(t * 2.6);
                g = 0.08F;
                b = 0.35F + 0.35F * (float) Math.sin(t * 2.6 + 2.4);
            }
            LP.put(l[0]).put(l[1]).put(l[2]).put(l[6]);
            LC.put(r * k).put(g * k).put(b * k).put(1);
            if (l.length > 11) LD.put(l[8]).put(l[9]).put(l[10]).put(l[11]);
            else LD.put(0).put(-1).put(0).put(-1);
            float[] s = Light.slot(l);
            LS.put(s[0]).put(s[1]).put(0).put(0);
        }
        LS.flip();
        LP.flip();
        LC.flip();
        LD.flip();
        lights(program);
    }

    /** The same lights for another program, which has to be in use. */
    static void lights(int p) {
        String[] names = { "lp", "lc", "ld", "ls" };
        FloatBuffer[] of = { LP, LC, LD, LS };
        for (int i = 0; i < (rich ? 4 : 3); i++) {
            String n = names[i];
            of[i].rewind();
            GL20.glUniform4(UNI.computeIfAbsent(p + "." + n, q -> GL20.glGetUniformLocation(p, n)), of[i]);
        }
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

    private static final Map<String, int[]> TEX = new HashMap<>();

    static void tex(String name) {
        int[] t = TEX.get(name);
        if (t == null) {
            BufferedImage im = Paint.make(name);
            TEX.put(name, t = new int[] { upload(im, false), rich ? upload(Paint.relief(name, im), false) : 0 });
        }
        if (rich) {
            org.lwjgl.opengl.GL13.glActiveTexture(org.lwjgl.opengl.GL13.GL_TEXTURE0 + Light.RELIEF);
            glBindTexture(GL_TEXTURE_2D, t[1]);
            org.lwjgl.opengl.GL13.glActiveTexture(org.lwjgl.opengl.GL13.GL_TEXTURE0);
        }
        glBindTexture(GL_TEXTURE_2D, t[0]);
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
        if (!smooth && org.lwjgl.opengl.GLContext.getCapabilities().OpenGL30) { // far away the points melt together instead of glittering
            org.lwjgl.opengl.GL30.glGenerateMipmap(GL_TEXTURE_2D);
            glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MIN_FILTER, GL_LINEAR_MIPMAP_LINEAR);
        }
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
        if (round > 0) {
            if (y1 < y0) limb8(y1, w1, d1, dx, dz, y0, w0, d0, 0, 0);
            else limb8(y0, w0, d0, 0, 0, y1, w1, d1, dx, dz);
            return;
        }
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

    /** How much is cut off the corners of a limb: people are not boxes. */
    static float round;

    private static void limb8(float y0, float w0, float d0, float x0, float z0, float y1, float w1, float d1, float x1, float z1) {
        float[][] a = ring(y0, w0, d0, x0, z0), b = ring(y1, w1, d1, x1, z1);
        glBegin(GL_QUADS);
        for (int i = 0; i < 8; i++) {
            int j = (i + 1) % 8;
            boolean face = i % 2 == 0; // a wide side, then a corner
            quad(a[i], a[j], b[j], b[i], face ? 0.1F : 0.9F, 1, face ? 0.9F : 1.1F, 0);
        }
        for (int k = 0; k < 2; k++) {
            float[][] c = k == 0 ? b : a;
            for (int i = 0; i < 3; i++) if (k == 0) quad(c[0], c[1 + i * 2], c[2 + i * 2], c[3 + i * 2], 0, 1, 1, 0);
            else quad(c[0], c[7 - i * 2], c[6 - i * 2], c[5 - i * 2], 0, 1, 1, 0);
        }
        glEnd();
    }

    private static float[][] ring(float y, float w, float d, float x, float z) {
        float c = Math.min(w, d) * round, a = w / 2, b = d / 2;
        return new float[][] { { x - a + c, y, z + b }, { x + a - c, y, z + b }, { x + a, y, z + b - c }, { x + a, y, z - b + c }, { x + a - c, y, z - b }, { x - a + c, y, z - b }, { x - a, y, z - b + c }, { x - a, y, z + b - c } };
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
    /** A cross of two lines. */
    static void cross(float x, float y, float s, int c) {
        glDisable(GL_TEXTURE_2D);
        argb(c);
        glLineWidth(2);
        glBegin(GL_LINES);
        glVertex2f(x, y);
        glVertex2f(x + s, y + s);
        glVertex2f(x + s, y);
        glVertex2f(x, y + s);
        glEnd();
        glEnable(GL_TEXTURE_2D);
    }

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
