package com.larper.wod.client;

import static org.lwjgl.opengl.GL11.*;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;
import java.awt.image.BufferedImage;
import java.util.HashMap;
import java.util.Map;

import com.larper.wod.game.Story;

/** Pictures of skills, actions and things. Every one is a line: colour, width of the line (0 = filled), path on a grid of 24. */
final class Icons {

    private static final Map<String, String> ART = new HashMap<>();
    private static final Map<String, Integer> TEX = new HashMap<>();
    private static final String HEART = "r0 M12 22 Q1 13 3 7 Q7 1 12 7 Q17 1 21 7 Q23 13 12 22", FIST = "w0 M6 9 L18 7 L20 14 L16 19 L8 19 L5 15;k1 M10 9 L10 13;k1 M14 8 L14 13;t0 M8 19 L16 19 L16 23 L8 23";
    static {
        String[] a = { "celerity=g0 M13 1 L6 13 L11 13 L9 23 L20 9 L14 9 L17 1;b1.6 M1 7 L7 7;b1.6 M0 13 L4 13;b1.6 M1 19 L7 19", "auspex=w0 M1 14 Q12 3 23 14 Q12 23 1 14;v0 O12 14 4.6;k0 O12 14 2;v1.7 M12 1 L12 5;v1.7 M4 3 L6 7;v1.7 M20 3 L18 7", "shape=r3 M6 1 Q10 12 4 23;r3 M13 1 Q17 12 11 23;r3 M20 1 Q24 12 18 23",
            "dominate=g0 M3 7 L8 12 L12 3 L16 12 L21 7 L19 18 L5 18;r0 O12 14 2;g2 M5 21.5 L19 21.5", "crush=" + FIST + ";o1.8 M3 3 L6 7;o1.8 M12 1 L12 5;o1.8 M21 2 L18 5", "madness=v2.2 M12 12 Q14 10 15 13 Q14 17 10 16 Q6 13 9 8 Q14 4 19 9 Q21 17 14 21 Q5 22 3 13 Q3 5 10 2", "leap=o0 O12 16 5;o0 O5 10 2.6;o0 O10 5 2.8;o0 O16.5 5.5 2.7;o0 O20 11.5 2.4",
            "terror=w0 M4 10 Q4 2 12 2 Q20 2 20 10 L18 16 L16 22 L8 22 L6 16;r0 O8.5 10 2.4;r0 O15.5 10 2.4;k0 O12 17.5 2.3", "attack=s0 M19 1 L22 2 L23 5 L11 17 L7 13;g2.6 M4 12 L12 20;t3.4 M7 17 L2 22", "dash=n0 M12 3 L23 12 L12 21 L12 15 L8 15 L8 9 L12 9;n2 M4 9 L4 15;n1.4 M1 10 L1 14", "cover=s0 M12 1 L21 4 L20 14 Q18 20 12 23 Q6 20 4 14 L3 4;k1.8 M12 4 L12 20;k1.8 M6 10 L18 10",
            "blood=r0 M12 1 Q20 12 19 16 Q18 23 12 23 Q6 23 5 16 Q4 12 12 1;w1.7 M8.5 15 Q9 18.5 12 19.5", "vitae=s0 M9 1 L15 1 L15 6 L20 12 L20 21 L17 23 L7 23 L4 21 L4 12 L9 6;r0 M6 13 L18 13 L18 20 L16 21 L8 21 L6 20;g2.4 M8 3 L16 3", "molotov=n0 M8 11 L10 8 L14 8 L16 11 L16 23 L8 23;o0 M12 0 Q18 4 14 8 L10 8 Q6 5 12 0;g0 M12 3 Q14 5 13 8 L11 8 Q10 5 12 3", "fire=o0 M12 1 Q22 12 18 19 Q12 25 6 19 Q3 13 8 9 Q10 10 10 12 Q13 7 12 1;g0 M12 11 Q17 17 14 21 Q9 23 8 18 Q9 14 12 11",
            "raise=" + HEART + ";w2.4 M12 18 L12 9;w2.4 M8 12.5 L12 8.5 L16 12.5", "hp=" + HEART + ";w2.4 M12 8 L12 17;w2.4 M7.5 12.5 L16.5 12.5", "end=w1.6 M7 3 Q7 9 12 12 Q17 15 17 21 L7 21 Q7 15 12 12 Q17 9 17 3;r0 M8.5 20.5 Q12 14 15.5 20.5;g2.4 M5 2 L19 2;g2.4 M5 22 L19 22", "sneak=v0 M12 0 Q23 6 21 23 L3 23 Q1 6 12 0;k0 M12 5 Q19 9 17 19 L7 19 Q5 9 12 5;r0 O9.5 12 1.4;r0 O14.5 12 1.4", "mercy=w0 M4 11 L7 10 L9 13 L8.5 4 L10.6 3.5 L11.4 11 L11.8 1.5 L14 1.5 L14 11 L16 3.5 L18 4 L17 12 L19.5 8 L21.5 9 L18 21 L10 23",
            "talk=w0 M2 3 L22 3 L22 16 L11 16 L6 22 L6 16 L2 16;k0 O7.5 9.5 1.5;k0 O12 9.5 1.5;k0 O16.5 9.5 1.5", "feed=d0 M1 6 Q12 0 23 6 Q20 15 12 15 Q4 15 1 6;w0 M5 6 L10 6 L7.5 15;w0 M14 6 L19 6 L16.5 15;r0 M7.5 16 Q10 21 7.5 23 Q5 21 7.5 16", "search=s2.6 O10 9 7;t3.6 M15 14.5 L21.5 21.5", "look=w0 M1 12 Q12 1 23 12 Q12 23 1 12;b0 O12 12 4.6;k0 O12 12 2", "open=k0 M6 2 L20 2 L20 23 L6 23;t2 M6 2 L20 2 L20 22 L6 22;t0 M6 2 L14 5 L14 24 L6 22;g0 O11.5 13 1.2",
            "pick=s2.4 M7 11 L7 7 Q7 2 12 2 Q17 2 17 7 L17 11;g0 M4 11 L20 11 L20 22 L4 22;k0 O12 15 2;k2 M12 16 L12 19", "break=t0 M5 1 L19 1 L19 23 L5 23;k2 M13 1 L10 8 L15 12 L9 17 L12 23;o2 M0 12 L4 12;o2 M20 12 L24 12;o2 M1 6 L4 8;o2 M23 6 L20 8", "leave=s2 M12 3 L2 3 L2 21 L12 21;g0 M14 5 L23 12 L14 19 L14 14.5 L7 14.5 L7 9.5 L14 9.5", "disarm=w0 M4 11 L6 4 L9 10;w0 M9.5 9 L12 2 L14.5 9;w0 M15 10 L18 4 L20 11;s2.2 O12 15 6.5;r2.4 M4 22 L20 7",
            "str=" + FIST, "dex=n2.4 M2 22 L17 7;n0 M22 2 L21 12 L12 3;w1.8 M2 16 L8 22;w1.8 M5 13 L11 19", "cha=g0 M3 3 Q12 0 21 3 Q22 16 12 23 Q2 16 3 3;k0 O8 9 2;k0 O16 9 2;k1.9 M7 14.5 Q12 20 17 14.5", "wit=b0 M1 4 Q8 2 12 6 Q16 2 23 4 L23 20 Q16 18 12 22 Q8 18 1 20;k1.5 M12 6 L12 21;w1.4 M4 8.5 L9 9.5;w1.4 M4 12.5 L9 13.5;w1.4 M15 9.5 L20 8.5;w1.4 M15 13.5 L20 12.5", "disc=g2.8 O12 6 4;g2.8 M12 10 L12 23;g2.8 M5 14 L19 14",
            "skull=w0 M3 10 Q3 1 12 1 Q21 1 21 10 L18 16 L17 22 L7 22 L6 16;k0 O8 10.5 2.7;k0 O16 10.5 2.7;k0 M12 13 L13.5 16 L10.5 16;k1.3 M10 19 L10 22;k1.3 M14 19 L14 22", "pistol=s0 M1 6 L23 6 L23 11 L12 11 L10 15 L9 21 L3 21 L5 11 L1 11;k1.2 M5 8.5 L21 8.5", "amulet=t1.6 M4 0 Q12 15 20 0;w0 M12 7 L17 13 L12 24 L7 13;r0 O12 13 2", "keycard=b0 M1 5 L23 5 L23 20 L1 20;k0 M1 8 L23 8 L23 11 L1 11;w1.6 M4 15.5 L12 15.5", "camera=s0 M1 3 L23 3 L23 21 L1 21;w0 M5 6 L19 6 L19 18 L5 18;d0 O12 10 2.6;d0 M7 18 Q12 11 17 18",
            "flash=s0 M8 0 L16 0 L16 7 L8 7;k1.6 M10.4 2 L10.4 4.5;k1.6 M13.6 2 L13.6 4.5;r0 M6 7 L18 7 L18 23 L6 23;w0 O12 15 2.4", "vest=s0 M5 1 L9 1 Q12 6 15 1 L19 1 L19 7 L22 10 L21 23 L3 23 L2 10 L5 7;g2.2 M12 8 L12 20;g2.2 M8 12 L16 12", "blade=w0 M21 0 L23 7 L11 17 L7 13;g2.4 M4 12 L12 20;d3.4 M7 17 L2 22", "xp=g0 M12 1 L15 9 L23 9 L17 14 L19 22 L12 17 L5 22 L7 14 L1 9 L9 9" };
        String[] more = { "claw=t0 M5 23 L8 13 L17 13 L19 23;t2.6 M8 13 L6 7;t2.6 M12.5 13 L12.5 6;t2.6 M17 13 L19 7;w0 M4.5 8 L5 1 L8 7;w0 M11 7 L12.5 0 L14 7;w0 M17 7 L20 1 L20.5 8",
            "ember=k0 M12 3 Q20 6 21 13 Q19 21 12 21 Q4 20 3 13 Q5 5 12 3;r0 M12 7 Q17 9 17 14 Q15 18 12 18 Q7 17 7 13 Q8 9 12 7;g0 M12 10 Q14 12 14 14 Q12 16 10 14 Q10 12 12 10",
            "barnote=w0 M4 3 L20 4 L19 21 L5 20 L4 3;d1.4 M7 8 L16 8.5;d1.4 M7 11.5 L15 12;d1.4 M7 15 L12 15.2;k0 M14 15 Q17 14 17 17 Q15 19 14 17 Q13 16 14 15",
            "ticket=g0 M1 6 L23 6 L23 10 Q20 12 23 14 L23 18 L1 18 L1 14 Q4 12 1 10;d1.4 M16 7 L16 17;d1.8 M5 10 L13 10;d1.8 M5 14 L11 14",
            "mask=w0 M3 3 Q12 0 21 3 Q22 16 12 23 Q2 16 3 3;k0 M5.5 9 Q8 6 10.5 10 Q8 12 5.5 9;k0 M13.5 10 Q16 6 18.5 9 Q16 12 13.5 10;r1.8 M8 17 Q12 19 16 17",
            "ring=g2.8 O12 15 7;r0 M8 5 L12 1 L16 5 L12 10;w1 M10.5 4.5 L12 3",
            "panpass=w0 M2 4 L22 4 L22 20 L2 20;s0 O8 11 3;s0 M3.5 18 Q8 12 12.5 18;s1.6 M15 9 L20 9;s1.6 M15 13 L20 13",
            "archive=k0 M2 2 L18 2 L22 6 L22 22 L2 22;s0 M7 2 L17 2 L17 9 L7 9;k0 M13 3.5 L15.5 3.5 L15.5 7.5 L13 7.5;n0 M5 13 L19 13 L19 22 L5 22;w1.4 M7 16 L17 16;w1.4 M7 19 L14 19",
            "dossier=t0 M2 4 L10 4 L12 7 L22 7 L22 21 L2 21;w0 M5 9 L19 9 L19 19 L5 19;r2 M8 11 L16 17;r2 M16 11 L8 17",
            "heart=r0 M12 22 Q1 13 3 7 Q7 1 12 7 Q17 1 21 7 Q23 13 12 22;d1.6 M8 9 L11 13 L9 16 L13 20",
            "eyes=w0 M1 7 Q7 1 13 7 Q7 13 1 7;r0 O7 7 2.4;w0 M10 17 Q16 11 23 17 Q16 23 10 17;r0 O16.5 17 2.4",
            "bat=t0 M19 1 Q23 1 23 5 L9 18 L6 15;t2 M8 16 L3 21;k2.6 M2 20 L4 22",
            "katana=s0 M22 0 Q22 9 9 17 L7 15 Q18 7 22 0;g2.4 M5 13 L11 19;r3 M7 17 L2 22",
            "toss=n0 M13 9 L21 12 L18 21 L10 18;s1.2 M13 9 L18 21;w1.7 M1 20 Q2 8 11 4;g1.6 M8 1 L12 4 L8 8", "fireaxe=r2.4 M17 4 L4 23;s0 M12 4 L17 1 L20 9 L15 9;s0 M20 0 Q26 6 21 13 L18 8 L17 3;s1.6 M12 5 L7 3",
            "axe=t2.6 M17 4 L4 22;r0 M12 4 L17 1 L20 9 L15 9;s0 M20 0 Q25 6 21 12 L18 8 L17 3",
            "cane=k2.4 M10 5 L15 23;s0 O9 3.6 3;g2 M9.6 7.4 L12 6.8",
            "smg=s0 M1 7 L17 7 L17 5 L20 5 L20 8 L23 8 L23 10 L15 10 L15 13 L13 13 L13 20 L10 20 L10 13 L8 13 L6 19 L3 19 L5 12 L1 12",
            "shotgun=s2.4 M10 11 L23 5;s2.4 M10 14 L23 8;t0 M12 10 L13 15 L4 20 L1 20 L1 15",
            "crossbow=t2.8 M4 20 L19 5;s2.2 M10 3 Q21 3 21 14;w1.2 M10 3 L9 15 L21 14;g1.6 M16 8 L23 1",
            "helmet=n0 M2 15 Q2 3 12 3 Q22 3 22 15;k0 M1 14 L23 14 L23 18 L1 18;w1.6 M7 8 Q9 6 12 6",
            "hat=k0 M1 16 Q12 21 23 16 Q21 13 18 13 L6 13 Q3 13 1 16;t0 M6 14 L7 4 Q12 7 17 4 L18 14;r0 M6 11 L18 11 L18 14 L6 14",
            "coat=t0 M8 1 L16 1 L21 7 L19 11 L17 9 L20 23 L4 23 L7 9 L5 11 L3 7;k1.4 M12 4 L12 23;g0 O14 12 1;g0 O14 16 1",
            "jacket=k0 M7 2 L17 2 L23 9 L20 13 L18 10 L18 22 L6 22 L6 10 L4 13 L1 9;s1.6 M12 5 L12 22;s1.4 M8 3 L12 8 L16 3;r1.4 M14.5 14 L17 14",
            "rosary=t2 O12 8 7;g0 O5 8 1.6;g0 O19 8 1.6;g0 O12 1.5 1.6;g2.4 M12 15 L12 23;g2.4 M9 18.5 L15 18.5",
            "watch=g0 O12 14 9;w0 O12 14 7;k1.6 M12 14 L12 9;k1.6 M12 14 L16 16;g2 O12 3 2",
            "sweep=s2 M3 19 Q3 3 20 4;s0 M17 0 L24 4 L18 9;r2 M8 21 Q9 11 21 12",
            "stun=w0 M6 11 L18 9 L20 16 L16 21 L8 21 L5 17;k1 M10 11 L10 15;k1 M14 10 L14 15;g0 M5 0 L6.5 3 L10 3.2 L7.5 5.3 L8.5 8.5 L5 6.5 L2 8.5 L3 5.3 L0.5 3.2 L4 3;g0 O17 4 1.6",
            "flurry=s2 M3 14 L15 2;s2 M6 19 L20 5;s2 M11 22 L22 11;r1.4 M2 20 L4 22",
            "throw=w0 M23 1 L20 9 L15 4;g2.4 M13 7 L17 11;b1.6 M1 15 L8 8;b1.6 M3 21 L12 12;b1.6 M9 23 L16 16",
            "lunge=s0 M23 1 L20 8 L16 4;s2.2 M17 7 L8 16;o2 M1 12 L6 12;o2 M5 21 L9 17;o2 M12 23 L12 18",
            "cleave=s0 M4 2 Q14 0 20 6 L12 12;t2.6 M13 9 L4 22;r2.2 M12 14 L15 18 L13 20 L17 23",
            "double=s0 M1 3 L15 3 L15 7 L8 7 L6 12 L2 12 L3 7 L1 7;g2 M18 5 L23 5;g2 M10 16 L23 16;s0 M1 14 L9 14 L9 18 L5 18 L4 22 L1 22",
            "burst=g0 M1 4 L7 4 L9 6 L7 8 L1 8;g0 M8 10 L14 10 L16 12 L14 14 L8 14;g0 M15 16 L21 16 L23 18 L21 20 L15 20;o1.4 M1 12 L5 12;o1.4 M5 18 L11 18;o1.4 M13 6 L18 6",
            "blast=s0 M0 10 L7 10 L7 14 L0 14;o0 O11 12 2;g0 O16 6 1.6;g0 O17 12 1.6;g0 O16 18 1.6;g0 O21 3 1.4;g0 O22 9 1.4;g0 O22 15 1.4;g0 O21 21 1.4",
            "stake=t2.6 M2 22 L16 8;s0 M23 1 L20 11 L13 4;r1.8 M2 17 L7 22",
            "fright=w0 M3 10 Q3 1 12 1 Q21 1 21 10 L21 23 L17 19 L14.5 23 L12 19 L9.5 23 L7 19 L3 23;k0 O8.5 9 2;k0 O15.5 9 2;k0 O12 15 2.4",
            "shove=n0 M1 8 Q9 3 11 12 Q9 21 1 16;s2.4 M13 3 L13 21;o2 M16 12 L22 12;o2 M16 6 L20 4;o2 M16 18 L20 20",
            "aim=r2 O12 12 8;w2 M12 0 L12 7;w2 M12 17 L12 24;w2 M0 12 L7 12;w2 M17 12 L24 12;r0 O12 12 1.6",
            "brace=s0 M3 3 L12 1 L21 3 L20 14 Q18 20 12 23 Q6 20 4 14;g2.6 M12 6 L12 17;g2.6 M7 11 L17 11",
            "vanish=v0 M12 1 Q20 3 19 12 L17 23 L14 18 L12 23 L10 18 L7 23 L5 12 Q4 3 12 1;k0 O12 8 3.4;b1.4 M1 9 L3 9;b1.4 M21 9 L23 9;b1.4 M0 15 L3 15;b1.4 M21 15 L24 15",
            "tumble=n2.4 M4 16 Q2 4 13 4 Q21 5 19 13;n0 M14 12 L24 12 L19 20;w0 O11 12 3",
            "gift=r0 M12 1 Q19 10 18 14 Q17 19 12 19 Q7 19 6 14 Q5 10 12 1;g2.2 M2 19 Q12 27 22 19;w1.6 M12 10 L12 16;w1.6 M9 13 L15 13",
            "calm=g2.6 M12 1 L12 23;g2.6 M5 8 L19 8;w1.4 O12 8 7",
            "second=g0 O12 12 10;w0 O12 12 8;r2.2 M12 12 L12 5;k2 M12 12 L16 12;r1.6 M18 2 L22 6",
            "hex=v2 O12 12 10;v1.8 M12 2 L18 20 L2 9 L22 9 L6 20 L12 2;r0 O12 12 2",
            "rend=r3 M4 1 Q9 12 3 23;r3 M11 1 Q16 12 10 23;r3 M18 1 Q23 12 17 23;w1.2 M7 6 L10 18",
            "parry=s2.2 M2 2 L19 19;s2.2 M22 2 L5 19;g2.4 M15 21 L21 15;g2.4 M3 15 L9 21;o0 O12 12 2",
            "focus=r0 M12 0 Q18 8 17 12 Q16 16 12 16 Q8 16 7 12 Q6 8 12 0;v2 M3 12 Q3 22 12 22 Q21 22 21 12;v0 M17 13 L24 13 L21 8",
            "unknown=s3 M7 8 Q7 2 12 2 Q18 2 18 7 Q18 11 12 13 L12 16;s0 O12 21 2",
            "bag=t0 M8 7 L16 7 Q23 14 21 22 L3 22 Q1 14 8 7;t2 M8 7 L6 2 L18 2 L16 7;g0 O12 15 3",
            "map=t0 M1 4 L8 1 L16 4 L23 1 L23 20 L16 23 L8 20 L1 23;k1.2 M8 1 L8 20;k1.2 M16 4 L16 23;r1.8 M4 8 L10 12 L13 9 L20 15;r0 O20 15 2" };
        String[] blood = {
            "knuckles=g3 O4.5 8 2.6;g3 O10 6.5 2.6;g3 O15.5 7.5 2.6;g3 O20 10.5 2.4;g3 M4 13 Q11 21 20 14;r1.4 M9 2 L7 0;r1.4 M16 3 L18 0",
            "dagger=s0 M22 1 L21 8 L11 16 L8 13 L15 3;k1 M20 3 L11 14;g2.4 M6 11 L13 18;d3 M8 16 L4 20;g0 O3 21 2",
            "hammer=t2.8 M14 9 L4 22;s0 M8 5 L12 1 L22 9 L19 13;s0 M8 5 L3 4 L1 8 L6 8;r1.4 M20 13 L21 18",
            "machete=s0 M20 0 Q25 5 21 9 L11 18 L7 14;t3.4 M8 16 L2 22;r1.6 M18 11 L18 17;k1 M20 3 L10 13",
            "revolver=s0 M10 5 L24 5 L24 9 L13 9 L12 13 L6 12;n0 O9 9 4.4;k0 O9 7 1.1;k0 O7.2 10 1.1;k0 O10.8 10 1.1;t0 M5 11 L10 14 L7 23 L1 21",
            "sawn=s2.6 M11 10 L22 5;s2.6 M12 14 L23 9;t0 M12 9 L14 14 L8 18 L4 23 L1 20 L4 14;o1.4 M21 2 L23 0;o1.4 M22 13 L24 15",
            "auto=s0 M4 8 L18 8 L18 6 L20 6 L20 9 L24 9 L24 11 L4 12;t0 M4 8 L0 9 L0 15 L5 12;n0 M12 12 L16 12 Q16 18 19 21 L15 22 Q12 18 12 12;t0 M6 12 L9 12 L8 18 L5 18",
            "sledge=t2.8 M14 10 L3 23;n0 M8 5 L14 0 L23 9 L17 14;s1.4 M8 5 L17 14;r1.6 M19 13 L20 19;r1.4 M16 15 L16 19",
            "sword=s0 M24 0 L22 6 L10 17 L7 14 L18 2;g2.6 M4 11 L13 20;g1.6 O4 11 1;g1.6 O13 20 1;d3 M7 17 L3 21;g0 O2 22 2;k1 M22 2 L9 15",
            "rifle=t0 M0 15 L8 11 L10 14 L5 19 L1 20;s0 M7 11 L16 8 L17 10 L9 14;s1.6 M16 9 L24 6;n0 M9 7 L17 4 L18 6 L10 9;b0 O17.5 5 1.4;w0 M9 16 L10.6 16 L10 19;w0 M12 15 L13.6 15 L13 18",
            "dragon=s2.6 M8 14 L15 11;t0 M9 12 L10 16 L3 21 L0 21 L0 17;o0 M14 9 Q22 2 24 4 Q21 9 24 12 Q20 14 23 19 Q15 18 14 13;g0 M15 10 Q20 7 21 10 Q19 12 20 15 Q16 15 15 12",
            "tome=d0 M2 4 L20 1 L22 19 L5 23;w0 M20 3 L23 4 L23 20 L6 24 L5 22 L22 19;r1.8 O11.5 11 4.6;r1.4 M11.5 5 L14 14 L7 9 L16 9 L9 15 L11.5 5",
            "whistle=w0 M1 9 L14 7 Q22 6 22 13 Q22 19 16 19 Q11 19 11 13 L2 14;k0 O16.5 13 2.4;k0 M6 8.4 L9 8 L8 11;d1.4 M20 6 Q24 3 22 0",
            "locket=g1.4 M3 0 Q12 9 21 0;g0 O12 14 8;d0 O12 14 6;w0 M8 12 Q8 8.6 12 8.6 Q16 8.6 16 12 Q16 18 12 19 Q8 18 8 12;r1.2 M12 9 L12 19",
            "combo=w0 M1 5 L9 2 L12 6 L10 11 L4 12;w0 M12 14 L20 11 L23 15 L21 20 L15 21;k1 M5 4 L6 9;k1 M16 13 L17 18;r1.8 M12 5 L18 4;r1.8 M12 9 L16 10;r1.8 M2 16 L10 17",
            "backstab=k0 M6 24 L6 12 Q6 6 12 6 Q18 6 18 12 L18 24;n0 O12 5 4;s0 M22 5 L13 15 L11 13 L20 3;g2 M19 2 L24 7;r0 M11 15 Q14 20 11 22 Q8 20 11 15",
            "dent=s0 M3 4 L12 1 L21 4 L20 15 Q18 21 12 23 Q6 21 4 15;k0 O13 11 4.6;k1.4 M13 11 L7 6;k1.4 M13 11 L19 8;k1.4 M13 11 L10 20;o1.4 O13 11 1",
            "smash=n0 M7 1 L17 1 L17 9 L7 9;t2.6 M17 5 L24 5;o2 M12 11 L12 15;t0 M0 18 L9 17 L12 21 L15 17 L24 18 L24 24 L0 24;k1.8 M12 19 L8 24;k1.8 M12 19 L17 24",
            "fan=n0 O5 19 4;s2.4 M7 16 L12 5;s2.4 M8 18 L18 11;s2.4 M9 20 L21 19;o1.8 M12.6 3 L13.6 0;o1.8 M20 9.6 L23 7.6;o1.8 M22.6 19 L24 19",
            "point=s0 M0 7 L9 7 L9 11 L0 11;s0 M0 13 L9 13 L9 17 L0 17;o0 M10 2 L15 8 L23 5 L18 12 L23 19 L15 16 L10 22 L12 12;g0 O14 12 3",
            "volley=g2.4 M1 3 L6 5;g2.4 M9 6 L14 8;g2.4 M17 9 L22 11;g2.4 M1 10 L6 12;g2.4 M9 13 L14 15;g2.4 M17 16 L22 18;o2 M1 17 L6 19;o2 M9 20 L14 22",
            "snipe=k0 O12 12 11;n1.8 O12 12 10;r1.2 M12 1 L12 23;r1.2 M1 12 L23 12;w0 M9 9 Q12 6 15 9 L14 15 L10 15;k0 O10.6 10.4 1;k0 O13.4 10.4 1;r0 O12 12 1",
            "flame=g0 O6 12 3;o0 M8 9 Q18 -1 24 3 Q20 8 24 12 Q20 16 24 21 Q17 24 8 15;g0 M9 10 Q16 5 20 7 Q17 12 20 17 Q15 18 9 14;w2 M0 12 L3 12;w1.6 M2 5 L4 8;w1.6 M2 19 L4 16",
            "feast=g0 M4 2 L20 2 Q20 13 13.6 14 L13.6 19 L18 22 L6 22 L10.4 19 L10.4 14 Q4 13 4 2;r0 M6 4 L18 4 Q17 8 12 8 Q7 8 6 4;r0 M20 9 Q23 13 20.5 15 Q18 13 20 9", "rage=" + HEART + ";k1.8 M5 5 L19 18;k1.8 M19 5 L5 18;s1.2 M5 5 L19 18;s1.2 M19 5 L5 18",
            "nova=r0 O12 12 4.4;r0 M12 0 L14 8 L10 8;r0 M12 24 L14 16 L10 16;r0 M0 12 L8 10 L8 14;r0 M24 12 L16 10 L16 14;o0 M3 3 L10 7.5 L7.5 10;o0 M21 3 L14 7.5 L16.5 10;o0 M3 21 L10 16.5 L7.5 14;o0 M21 21 L14 16.5 L16.5 14;k0 O12 12 1.8", "mend=" + HEART + ";w1.6 M6 9 L18 17;w1.4 M8 14 L10.5 9;w1.4 M11 16.5 L13.5 11;w1.4 M14 18.5 L16.5 13.5",
            "frenzy=k0 M2 1 L8 6 L16 6 L22 1 L22 14 L16 23 L8 23 L2 14;r0 M5 10 L10 12 L6.5 14.5;r0 M19 10 L14 12 L17.5 14.5;w0 M7 17 L17 17 L15.5 20 L14 17.6 L12 21 L10 17.6 L8.5 20",
            "prowess=w0 M4 13 Q3 5 9 4 L12 7 Q18 4 21 10 Q23 18 16 22 L5 21;r1.8 M9 8 Q12 12 9 17;r1.4 M12 11 L18 10;r1.4 M10 15 L17 17;o1.6 M2 3 L0 0;o1.6 M15 2 L16 0",
            "blink=n0 O5 6 2.6;n0 M3 9 L8 9 L9 16 L6 22 L3 22 L3 15;w0 O18 6 2.8;w0 M16 9 L21 9 L22 16 L20 23 L16 23 L16 15;d1.8 M8 7 L14 7;d1.8 M9 12 L14 12;d1.8 M8 18 L14 18",
            "soar=w0 O14 4 2.6;w0 M10 7 L17 7 L20 12 L15 12 L18 17 L12 14 L7 17;n1.8 M2 20 Q4 9 9 8;t0 M0 21 L9 20 L12 23 L16 20 L24 21 L24 24 L0 24",
            "quicken=w0 M0 14 L9 10 L13 13 L9 17 L0 19;r0 M14 12 Q17 17 14 19 Q11 17 14 12;g0 M18 0 L13 7 L17 7 L15 13 L23 5 L19 5 L21 0;d1.6 M9 12 L13 14",
            "omen=w0 M1 12 Q12 2 23 12 Q12 22 1 12;v0 O12 12 5;k0 M12 5 L14 12 L12 19 L10 12;s1.8 M2 1 L9 7;r1.6 M9 7 L5 7;r1.6 M9 7 L9 3",
            "unseen=v0 M12 1 Q19 3 18 11 L20 23 L4 23 L6 11 Q5 3 12 1;k0 O12 8 3.6;r0 O10.6 8 1;r0 O13.4 8 1;w2 M4 19 L2 23;w2 M20 19 L22 23;k1.4 M0 20 L24 20",
            "mesmer=w2 O12 12 10;b2 O12 12 6.6;w2 O12 12 3.4;k0 O12 12 2;r1.4 M12 0 L12 3;r1.4 M12 21 L12 24",
            "senses=w0 M0 8 Q6 2 12 8 Q6 14 0 8;v0 O6 8 2.6;w0 M12 16 Q18 10 24 16 Q18 22 12 16;v0 O18 16 2.6;d1.8 M9 11 L15 13;d1.6 M6 13 L6 17;d1.6 M18 21 L18 24",
            "cloak=v0 M12 1 Q24 6 23 23 L1 23 Q0 6 12 1;k0 O12 9 3;k0 O6 14 2.6;k0 O18 14 2.6;r0 O11 9 .7;r0 O13 9 .7;r0 O5 14 .7;r0 O19 14 .7",
            "swarm=n0 M1 12 Q4 6 9 9 L12 6 L11 11 Q9 15 3 14;r0 O9 10 .9;d1.4 M2 13 Q-1 17 2 20;k0 M12 4 Q15 1 18 4 Q21 1 24 4 Q21 4 18 7 Q15 4 12 4;k0 M10 18 Q14 15 17 18 Q20 15 24 18 Q20 19 17 21 Q14 19 10 18;r0 O18 5 .8;r0 O17 19 .8",
            "quell=n0 M3 13 L4 4 L8 8 L16 8 L20 4 L21 13 L15 22 L9 22;w1.6 M6 13 L10 13;w1.6 M14 13 L18 13;k0 O12 19 1.8;b2 M2 1 Q12 6 22 1",
            "wolf=n0 M2 1 L8 6 L16 6 L22 1 L21 13 L15 23 L9 23 L3 13;g0 M6 11 L10 12 L7 14;g0 M18 11 L14 12 L17 14;k0 O12 19 2;w0 M9 21 L11 21 L10 24;w0 M13 21 L15 21 L14 24",
            "mist=w0 O12 6 3.6;k0 O10.8 6 .9;k0 O13.2 6 .9;n2.4 M4 12 Q9 8 13 12 Q17 16 22 11;n2.4 M2 17 Q8 13 12 17 Q17 21 23 16;n2.2 M5 22 Q10 18 14 22 Q17 24 20 21",
            "flesh=n0 M7 23 L6 10 Q5 2 12 2 Q19 2 18 10 L17 23;k1.4 M9 8 L12 11 L10 16;k1.4 M15 6 L14 12 L16 18;s1.8 M0 12 L5 12;o1.6 M4 9 L6 7;o1.6 M4 15 L6 17",
            "entrance=r0 M12 23 Q2 15 3 8 Q6 1 12 7 Q18 1 21 8 Q22 15 12 23;w0 M6 11 Q12 6 18 11 Q12 16 6 11;k0 O12 11 2;g1.4 M12 0 L12 3;g1.4 M3 1 L5 4;g1.4 M21 1 L19 4",
            "defy=w0 M5 9 Q5 1 12 1 Q19 1 19 9 L17 15 L7 15;k0 O9 8 1.8;k0 O15 8 1.8;o0 M0 24 Q2 14 6 17 Q9 10 12 17 Q15 10 18 17 Q22 14 24 24;g0 M6 24 Q9 18 12 21 Q15 18 18 24",
            "endure=w0 M0 14 L8 10 L12 13 L8 17 L0 19;r0 M13 13 Q16 18 13 20 Q10 18 13 13;n0 M13 2 L18 0 L23 2 L23 8 Q21 12 18 13 Q15 12 13 8;k1.4 M18 3 L18 10",
            "share=w0 M0 4 L12 7 L16 11 L12 14 L0 12;r1.8 M9 7 L12 12;r0 M12 13 Q15.3 18.5 12 20.700000000000003 Q8.7 18.5 12 13;w0 M14 24 Q14 17 19 17 Q24 17 24 24;k0 O19 21 1.8",
            "theft=w0 M1 9 Q9 4 14 9 Q9 14 1 12;r0 O8 9 2.6;r0 M17 3 Q19.7 7.5 17 9.3 Q14.3 7.5 17 3;r0 M20 10 Q22.7 14.5 20 16.3 Q17.3 14.5 20 10;r0 M14 14 Q16.7 18.5 14 20.3 Q11.3 18.5 14 14;r1.6 M22 22 Q12 24 5 17" };
        String[] wear = { "cap=r0 M3 14 Q4 4 12 4 Q19 4 20 13 L20 15 L3 15;k0 M12 14 L24 15 L23 18 L12 17", "beanie=n0 M4 15 Q4 3 12 3 Q20 3 20 15;s0 M3 14 L21 14 L21 19 L3 19;s0 O12 3 2.4", "tophat=k0 M6 2 L18 2 L17 17 L7 17;r0 M7 13 L17 13 L17 16 L7 16;k0 M1 17 L23 17 L22 20 L2 20",
            "shades=k0 M1 8 L11 8 L10 15 L4 16;k0 M13 8 L23 8 L20 16 L14 15;s1.6 M1 8 L23 8;w1 M4 10 L7 10", "gasmask=n0 M4 3 L20 3 L21 14 L16 20 L8 20 L3 14;w0 O8 10 3;w0 O16 10 3;s0 O12 19 4;k1.4 M10 19 L14 19", "plague=t0 M3 4 L14 3 L17 9 L24 19 L13 16 L5 16;r0 O10 9 2.4;k0 M1 2 L20 1 L20 4 L1 5",
            "crown=g0 M2 19 L2 6 L7 12 L12 3 L17 12 L22 6 L22 19;r0 O12 15 2", "suit=k0 M4 2 L20 2 L22 23 L2 23;w0 M8 2 L16 2 L12 14;r0 M11 3 L13 3 L14 11 L12 14 L10 11", "hoodie=v0 M4 7 Q5 1 12 1 Q19 1 20 7 L22 23 L2 23;k0 M8 8 Q8 3 12 3 Q16 3 16 8 L12 11;w1.2 M10 11 L10 16;w1.2 M14 11 L14 16",
            "fur=t0 M3 8 L21 8 L23 23 L1 23;s0 M2 4 Q12 0 22 4 L21 11 Q12 7 3 11;d1.4 M12 10 L12 22", "robe=k0 M7 2 L17 2 L22 23 L2 23;w0 M9 2 L15 2 L14 5 L10 5;r0 M4 13 L20 13 L20 15 L4 15", "trench=k0 M5 3 L19 3 L22 23 L2 23;s1.6 M12 5 L12 22;t0 M4 12 L20 12 L20 14 L4 14;g0 O16 8 2",
            "scarf=r0 M3 5 Q12 1 21 5 L20 10 Q12 13 4 10;r0 M12 9 L18 9 L19 22 L13 22;w1.4 M13 20 L19 20", "chain=g2.4 M3 2 Q4 14 12 15 Q20 14 21 2;g0 O12 19 4;d0 O12 19 1.6", "belt=t3.6 M3 3 L21 21;g2 M6 9 L10 5;g2 M10 13 L14 9;g2 M14 17 L18 13", "pack=n0 M5 7 Q5 2 12 2 Q19 2 19 7 L20 22 L4 22;t0 M7 13 L17 13 L17 20 L7 20;t1.8 M9 2 Q12 -1 15 2" };
        for (String q : wear) ART.put(q.substring(0, q.indexOf('=')), q.substring(q.indexOf('=') + 1));
        for (String q : blood) ART.put(q.substring(0, q.indexOf('=')), q.substring(q.indexOf('=') + 1));
        String[] grim = { "celerity=w0 M9 3 Q15 0 18 5 L17 9 L15 12 L10 11 L8 7;k0 O12 6 1.5;k0 O15.6 6.4 1.4;k1.2 M11 9.6 L15 10;w1.6 M12 12 L10 18 L5 23;w1.6 M10 18 L16 23;w1.4 M12 13 L20 16;w1.4 M12 13 L5 14;d1.6 M0 4 L6 5;d1.6 M0 8 L6 8;d1.6 M0 18 L5 17;d1.2 M1 21 L4 20",
            "auspex=w0 M1 11 Q12 0 23 11 Q12 21 1 11;r0 O12 11 5;k0 M12 5.5 L13.6 11 L12 16.5 L10.4 11;d1 M2 11 L6 9;d1 M22 11 L18 9;d1 M3 13 L7 13;r1.8 M7 16 L7 23;r1.4 M12 18 L12 22;r1.8 M17 16 L17 24;k1.6 M3 5 L6 7;k1.6 M12 0 L12 4;k1.6 M21 5 L18 7",
            "shape=d0 M3 1 Q8 10 5 23 Q1 12 3 1;r0 M10 0 Q16 11 12 24 Q7 12 10 0;d0 M17 1 Q23 11 20 23 Q15 12 17 1;w0 M3 1 L4.4 5 L2 5;w0 M10 0 L11.6 4.5 L8.6 4.5;w0 M17 1 L18.6 5 L15.6 5",
            "dominate=w0 M1 13 Q12 4 23 13 Q12 22 1 13;v0 O12 13 5;k0 O12 13 2.4;r0 O12 13 1;t1.6 M1 7 L6 4 L10 7 L14 3 L18 7 L23 4;t1.4 M4 3 L6 8;t1.4 M13 1 L14 7;t1.4 M20 2 L18 8;d1.6 M9 20 L9 24;d1.6 M15 20 L15 23",
            "crush=w0 M4 9 Q4 1 12 1 Q20 1 20 9 L18 14 L17 19 L7 19 L6 14;k0 O8.5 9.5 2.3;k0 O15.5 9.5 2.3;k1.6 M12 0 L10.5 4 L13.5 7 L11 11;k1.2 M10.5 4 L6 5;k1.2 M13.5 7 L18 5;r1.8 M8 19 L7 24;r1.8 M13 19 L14 23;k1 M10 16 L10 19;k1 M14 16 L14 19",
            "madness=w0 M5 8 Q5 1 12 1 Q19 1 19 8 L18 17 Q12 25 6 17;k0 M6.5 8 L11 10 L7 12;k0 M17.5 8 L13 10 L17 12;k0 M8.5 14 Q12 12 15.5 14 L14 21 L10 21;r1.6 M8 12 L7 18;r1.6 M16 12 L17 18;v1.6 M2 3 L0 8 L3 12 L1 17;v1.6 M22 3 L24 8 L21 12 L23 17",
            "terror=k0 M1 4 Q12 0 23 4 L22 20 Q12 24 2 20;d0 M3 7 Q12 3 21 7 L20 18 Q12 21 4 18;w0 M4 6 L7 6 L5.8 13;w0 M8 5 L11 5 L9.6 10;w0 M13 5 L16 5 L14.4 10;w0 M17 6 L20 6 L18.2 13;w0 M5 19 L8 20 L6.4 14;w0 M10 20.4 L13 20.4 L11.6 15.6;w0 M16 20 L19 19 L17.6 14",
            "stone=n0 M5 23 L5 8 Q5 1 12 1 Q19 1 19 8 L19 23;k1.8 M12 5 L12 15;k1.8 M8.5 8.5 L15.5 8.5;k1.2 M5 16 L9 18 L8 23;k1.2 M19 12 L16 15 L18 19;r1.6 M12 15 L12 21",
            "surge=r0 M12 23 Q2 15 4 8 Q7 2 12 8 Q17 2 20 8 Q22 15 12 23;d1.8 M12 8 L12 22;d1.4 M12 13 L7 10;d1.4 M12 16 L17 12;r2 M9 6 L8 0;r2 M14 6 L16 0;k1.6 M6 11 L8 14 L6 17",
            "akimbo=s0 M0 4 L13 4 L13 8 L7 8 L6 13 L2 13 L3 8 L0 8;s0 M24 13 L11 13 L11 17 L17 17 L18 22 L22 22 L21 17 L24 17;o1.6 M15 6 L20 6;o1.6 M9 15 L4 15",
            "twin=s0 M2 0 L5 1 L17 16 L14 18;s0 M22 0 L19 1 L7 16 L10 18;t2.4 M13 16 L19 23;t2.4 M11 16 L5 23;r1.4 M12 7 L12 12",
            "close=s0 M1 1 L4 1 L13 12 L11 14;t2.4 M10 11 L15 17;s0 M23 11 L10 17 L11 20 L17 19 L19 23 L23 22 L21 17 L24 15;r2 M7 16 L3 21;r1.6 M8 19 L6 23" };
        for (String s : more) ART.put(s.substring(0, s.indexOf('=')), s.substring(s.indexOf('=') + 1));
        for (String s : a) ART.put(s.substring(0, s.indexOf('=')), s.substring(s.indexOf('=') + 1));
        for (String s : grim) ART.put(s.substring(0, s.indexOf('=')), s.substring(s.indexOf('=') + 1));
    }

    private static final String KEYS = "wrdgskvbnot";
    private static final int[] COLORS = { 0xE8DCC8, 0xC82830, 0x7A1018, 0xE0B860, 0xA8B0C0, 0x1C1418, 0xB070E0, 0x70A0E0, 0x60B880, 0xF08030, 0x8A5E40 };

    static java.util.Set<String> all() {
        return ART.keySet();
    }

    static boolean has(String id) {
        return ART.containsKey(id);
    }

    private static int texture(String id) {
        return TEX.computeIfAbsent(id, k -> {
            BufferedImage im = new BufferedImage(64, 64, BufferedImage.TYPE_INT_ARGB);
            Graphics2D g = im.createGraphics();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.translate(4, 4);
            g.scale(56 / 24.0, 56 / 24.0);
            for (String s : ART.get(k)
                .split(";")) {
                String[] a = s.split(" ");
                Path2D.Float p = new Path2D.Float();
                java.awt.Shape shape = p;
                float width = Float.parseFloat(a[0].substring(1));
                for (int i = 1; i < a.length;) {
                    char c = a[i].charAt(0);
                    float x = Float.parseFloat(a[i].substring(1)), y = Float.parseFloat(a[i + 1]);
                    i += 2;
                    if (c == 'M') p.moveTo(x, y);
                    else if (c == 'L') p.lineTo(x, y);
                    else if (c == 'Q') {
                        p.quadTo(x, y, Float.parseFloat(a[i]), Float.parseFloat(a[i + 1]));
                        i += 2;
                    } else {
                        float r = Float.parseFloat(a[i++]);
                        shape = new Ellipse2D.Float(x - r, y - r, r * 2, r * 2);
                    }
                }
                Color c = new Color(COLORS[KEYS.indexOf(a[0].charAt(0))]);
                if (width > 0) {
                    g.setStroke(new BasicStroke(width, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                    g.setColor(c);
                    g.draw(shape);
                } else {
                    if (shape == p) p.closePath();
                    g.setPaint(new java.awt.GradientPaint(0, 0, c, 0, 24, new Color(c.getRed() * 3 / 5, c.getGreen() * 3 / 5, c.getBlue() * 3 / 5)));
                    g.fill(shape);
                }
            }
            g.dispose();
            return Gfx.upload(rot(im, k.hashCode()), false);
        });
    }

    /** Coarse pixels, dull colours, cracks, a black edge and something that has run down from it. */
    private static BufferedImage rot(BufferedImage im, int seed) {
        java.util.Random r = new java.util.Random(seed);
        int n = 32;
        int[][] c = new int[n][n];
        for (int y = 0; y < n; y++) for (int x = 0; x < n; x++) {
            int a = 0, red = 0, green = 0, blue = 0;
            for (int i = 0; i < 4; i++) {
                int p = im.getRGB(x * 2 + i % 2, y * 2 + i / 2), q = p >>> 24;
                a += q;
                red += (p >> 16 & 255) * q;
                green += (p >> 8 & 255) * q;
                blue += (p & 255) * q;
            }
            if (a < 440) continue;
            float grey = (red * 0.35F + green * 0.45F + blue * 0.2F) / a, k = (0.82F - 0.36F * y / n) * (0.86F + r.nextFloat() * 0.22F), old = 0.56F;
            if (r.nextInt(17) == 0) k *= 0.55F;
            c[y][x] = 0xFF000000 | (int) Math.min(255, (red / (float) a * (1 - old) + grey * old * 1.08F) * k) << 16 | (int) ((green / (float) a * (1 - old) + grey * old * 0.95F) * k) << 8 | (int) ((blue / (float) a * (1 - old) + grey * old * 0.86F) * k);
        }
        for (int i = 0; i < 3; i++) { // cracks
            int x = 6 + r.nextInt(20), y = 4 + r.nextInt(14);
            for (int j = 0; j < 7; j++) {
                if (x >= 0 && x < n && y < n && c[y][x] != 0) c[y][x] = 0xFF120A0A;
                y++;
                x += r.nextInt(3) - 1;
            }
        }
        for (int i = 0; i < 3; i++) { // drops
            int x = 5 + r.nextInt(22), y = n - 1;
            while (y > 0 && c[y][x] == 0) y--;
            for (int j = 0, l = 2 + r.nextInt(5); j < l && y > 8 && y + j < n; j++) c[y + j][x] = j == l - 1 ? 0xFF7A0C12 : 0xFF520A0E;
        }
        BufferedImage o = new BufferedImage(n, n, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < n; y++) for (int x = 0; x < n; x++) {
            boolean edge = false;
            for (int i = 0; i < 4; i++) {
                int a = x + (i == 0 ? 1 : i == 1 ? -1 : 0), b = y + (i == 2 ? 1 : i == 3 ? -1 : 0);
                edge |= a >= 0 && b >= 0 && a < n && b < n && c[b][a] != 0;
            }
            o.setRGB(x, y, c[y][x] != 0 ? c[y][x] : edge ? 0xE0080405 : 0);
        }
        return o;
    }

    /** The picture of a move: its own or the one the story names for it. */
    static String move(String id) {
        com.google.gson.JsonObject v = Story.obj("moves", id);
        return v != null && v.has("ic") ? Story.str(v, "ic") : id;
    }

    static void draw(String id, float x, float y, float s, float light) {
        if (!has(id)) return;
        glBindTexture(GL_TEXTURE_2D, texture(id));
        glColor4f(light, light, light, light < 0.6F ? 0.8F : 1);
        glBegin(GL_QUADS);
        glTexCoord2f(0, 0);
        glVertex2f(x, y);
        glTexCoord2f(0, 1);
        glVertex2f(x, y + s);
        glTexCoord2f(1, 1);
        glVertex2f(x + s, y + s);
        glTexCoord2f(1, 0);
        glVertex2f(x + s, y);
        glEnd();
    }

    static final String[] STAT = { "str", "dex", "cha", "wit" };
}
