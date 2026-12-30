package com.larper.wod.client;

import static com.larper.wod.client.Gfx.*;
import static org.lwjgl.opengl.GL11.*;

import java.util.HashMap;
import java.util.Map;

/** Every thing of the backpack as a low poly model that can be turned in the hands. */
final class Things {

    /** Parts divided by ";": "texture colour x y z w h d [w1 d1]" is a block growing upwards, "o texture colour x y z r0 r1 h n" a prism, "@ a b c" turns the next part around its foot. */
    private static final Map<String, String> ART = new HashMap<>();
    /** How a thing lies before it is turned: yaw, pitch, roll, size. */
    private static final Map<String, float[]> VIEW = new HashMap<>();
    /** Marks: x y z, yaw, pitch, width of the words, colour. */
    private static final Map<String, float[]> MARK = new HashMap<>();

    private static void a(String id, float yaw, float pitch, float roll, float size, String art) {
        ART.put(id, art);
        VIEW.put(id, new float[] { yaw, pitch, roll, size });
    }

    static {
        // what is fixed to weapons
        part("bottle", 1.6F, .18, 0);
        part("silencer", 1.6F, .2, 0);
        part("brake", 2.6F, .09, 0);
        part("choke", 2.8F, .07, 0);
        part("laser", 2.8F, 0, .06);
        part("redsight", 2.7F, 0, .08);
        part("scope", 1.5F, 0, .09);
        part("longmag", 1.6F, 0, -.22);
        part("drum", 1.2F, 0, -.28);
        part("saddle", 1.9F, 0, 0);
        part("quiver", 2, 0, -.08);
        part("foldstock", 1.6F, -.24, -.03);
        part("pad", 2.6F, -.05, 0);
        part("foregrip", 2.2F, 0, -.16);
        part("pearl", 2.3F, 0, -.01);
        StringBuilder nails = new StringBuilder("metal 8a5a40 0 -.3 0 .01 .01 .01");
        for (int i = 0; i < 9; i++) nails.append(String.format(java.util.Locale.ROOT, ";@ %d 0 %d;metal %s %.2f %.2f %.2f .035 .62 .035 .01 .01;@ %d 0 %d;metal a8a49c %.2f %.2f %.2f .1 .025 .1", i * 7 - 28, i * 41 % 150 - 75, i % 3 == 0 ? "8a5a40" : "a8a49c", i % 3 * .16 - .16, i / 3 * .16 - .3, i % 2 * .12 - .06, i * 7 - 28, i * 41 % 150 - 75, i % 3 * .16 - .16, i / 3 * .16 - .3, i % 2 * .12 - .06));
        a("nails", 0, 10, 0, 1, nails.toString());
        a("wire", 20, 28, 0, 1.15F, Rigs.coil());
        a("cog", -25, 12, 10, 1.05F, Rigs.sprocket());
        a("studs", -20, 14, 0, 1.1F, "metal 6a6a72 0 -.3 0 .9 .1 .2;metal 8a5a40 -.3 -.2 0 .18 .05 .16;metal 8a5a40 0 -.2 0 .18 .05 .16;metal 8a5a40 .3 -.2 0 .18 .05 .16;@ 0 0 6;metal b0b4bc -.3 -.17 0 .13 .5 .13 .01 .01;@ 0 0 -3;metal b0b4bc 0 -.17 0 .13 .56 .13 .01 .01;@ 0 0 -8;metal b0b4bc .3 -.17 0 .13 .48 .13 .01 .01");
        a("whet", -25, 24, 14, 1.15F, "stone 80828a 0 -.1 0 .95 .2 .3 .9 .26;stone 9a9ca4 0 .1 0 .6 .012 .2;cloth 5a4a3a -.34 -.12 0 .24 .24 .33");
        a("saw", -20, 12, 24, 1.05F, teeth());
        a("silver", -25, 18, 20, 1.1F, "white c8ccd8 0 -.06 0 1 .06 .2 .96 .16;white ffffff 0 .05 0 1 .16 .03 .98 .006;white 8a8e9c -.3 .0 .1 .12 .012 .01;white 8a8e9c -.36 -.04 .1 .012 .09 .01;white 8a8e9c -.24 -.04 .1 .012 .09 .01;white 8a8e9c -.3 .04 .1 .12 .012 .01");
        a("tape", -30, 24, 0, 1.15F, "@ 90 0 0;o cloth 2a5ad0 0 0 -.12 .42 .42 .24 18;@ 90 0 0;o white b8a07a 0 0 .121 .24 .24 .004 16;@ 90 0 0;o white 14100e 0 0 .126 .2 .2 .004 16;@ 90 0 0;o white b8a07a 0 0 -.13 .24 .24 .004 16;@ 0 0 -72;cloth 2a5ad0 .2 -.4 0 .02 .42 .24");
        a("braid", -20, 24, 0, 1.1F, cord());
        a("bat", 25, 12, -42, 1, "leather 2a1c18 0 -.62 0 .07 .26 .07;wood 8a6a46 0 -.36 0 .07 .4 .07 .13 .13;wood 9a7850 0 .04 0 .13 .5 .13 .15 .15;wood 7a5c3c 0 .54 0 .15 .05 .15 .09 .09;metal 6a6460 0 .2 0 .15 .03 .15;metal 6a6460 0 .38 0 .16 .03 .16;white 5a0c10 .03 .42 .07 .07 .12 .012;white 14100e 0 -.66 0 .1 .05 .1");
        a("blade", 25, 10, -42, 1.15F, "leather 2a1a14 0 -.52 0 .09 .34 .06 .08 .05;white 8a7848 0 -.18 0 .2 .04 .08;white 8e96a4 0 -.14 0 .12 .46 .025 .09 .018;white a8b0bc .02 .32 0 .09 .2 .018 .008 .004;white 560a0e -.01 .16 0 .1 .1 .03 .05 .024;white 8a7848 0 -.56 0 .1 .05 .07");
        a("katana", 25, 10, -42, .95F, "leather 4a1018 0 -.72 0 .065 .34 .055;white 8a7038 0 -.38 0 .19 .03 .15;white 9098a8 0 -.35 0 .06 .6 .02 .055 .018;@ 0 0 -5;white b0b8c4 0 .24 0 .055 .5 .018 .012 .006;white 1a1416 0 -.66 0 .07 .03 .06;white 1a1416 0 -.54 0 .07 .03 .06;white 5a0a10 .01 .02 0 .062 .14 .024");
        a("axe", 25, 10, -40, 1, "wood 7a5a3c 0 -.66 0 .075 .7 .06 .07 .055;wood 7a5a3c 0 .04 0 .07 .46 .055;metal 5a5a62 .02 .26 0 .16 .24 .1;@ 0 0 -90;white 8e949e .1 .38 0 .24 .16 .08 .4 .012;white 5c0c10 .22 .24 0 .06 .16 .05;leather 2a1a14 0 -.6 0 .09 .2 .075");
        a("fireaxe", 25, 10, -40, .92F, "wood a01c1c 0 -.72 0 .07 1.1 .06 .065 .055;wood b02020 0 -.74 0 .09 .2 .075;metal 9a1a1a .02 .28 0 .15 .22 .1;@ 0 0 -90;white a8b0ba .1 .4 0 .2 .18 .08 .44 .012;@ 0 0 90;metal 8a8c94 -.06 .39 0 .1 .26 .09 .02 .02;white 5c0c10 .24 .24 0 .05 .14 .05");
        a("uzi", -28, 12, 8, 1.15F, "metal 2a2a30 .02 .02 0 .56 .2 .13;metal 3e3e46 .36 .08 0 .16 .06 .06;leather 1a1618 -.02 -.3 0 .13 .34 .11;?mag metal 26262c -.02 -.56 0 .1 .3 .08;metal 4a4a52 .04 .22 0 .08 .05 .06;?stock metal 3c3c44 -.34 .04 0 .18 .03 .05;?stock metal 3c3c44 -.42 -.12 0 .03 .2 .08;metal 4a4a52 .14 -.1 0 .14 .025 .04");
        a("tommy", -28, 12, 8, .8F, "metal 34343c 0 .02 0 .64 .15 .085;metal 4a4a54 .08 .17 0 .05 .045 .03;metal 4a4a54 -.26 .17 0 .06 .05 .05;metal 2a2a30 -.1 -.05 0 .4 .08 .07;@ 0 0 -90;o metal 44444e .3 .105 0 .034 .03 .5 8;@ 0 0 -90;o metal 3a3a42 .34 .105 0 .052 .052 .02 10;@ 0 0 -90;o metal 3a3a42 .39 .105 0 .052 .052 .02 10;@ 0 0 -90;o metal 3a3a42 .44 .105 0 .052 .052 .02 10;@ 0 0 -90;o metal 3a3a42 .49 .105 0 .05 .05 .02 10;?muzzle @ 0 0 -90;?muzzle o metal 2c2c34 .78 .105 0 .044 .044 .1 8;metal 3a3a42 .76 .13 0 .03 .06 .014;@ 0 0 -18;wood 74482a -.31 -.36 0 .1 .34 .08 .12 .075;?grip wood 74482a .44 -.2 0 .1 .24 .075 .12 .078;metal 3a3a42 .4 .05 0 .22 .035 .05;?mag @ 0 0 -90;?mag o metal 3a3a42 .04 -.17 0 .2 .2 .17 12;?mag @ 0 0 -90;?mag o metal 54545e .21 -.17 0 .16 .15 .014 12;?mag @ 0 0 -90;?mag o metal 54545e .026 -.17 0 .15 .16 .014 12;?mag metal 8a7038 .235 -.23 0 .016 .12 .035;metal 34343c -.09 -.16 0 .17 .02 .03;@ 0 0 10;metal 5a5a64 -.1 -.13 0 .022 .09 .02;metal 34343c -.36 0 0 .12 .12 .07;@ 0 0 12;wood 74482a -.61 -.1 0 .5 .16 .075 .46 .07;?stock @ 0 0 12;?stock metal 2a2a30 -.862 -.16 0 .02 .17 .08");
        a("gas", 22, 8, 0, 1.1F, "o metal 5a6248 0 -.5 0 .2 .2 .74 10;o metal 3e4432 0 -.3 0 .205 .205 .06 10;o white a89838 0 -.1 0 .206 .206 .1 10;o metal 6a6a72 0 .24 0 .13 .09 .12 8;metal 8a8a94 .1 .28 0 .24 .05 .07;@ 0 0 -14;metal 8a8a94 .24 -.12 0 .035 .42 .07;@ 90 0 0;o metal a0a0aa -.16 .3 -.02 .09 .09 .02 8");
        a("frag", 22, 8, 0, 1.15F, "o metal 3a4430 0 -.42 0 .2 .3 .16 9;o metal 414c36 0 -.26 0 .3 .32 .18 9;o metal 3a4430 0 -.08 0 .32 .28 .16 9;o metal 343e2a 0 .08 0 .28 .14 .12 9;o metal 6a6a72 0 .2 0 .1 .08 .14 8;metal 8a8a94 .08 .3 0 .2 .05 .07;@ 0 0 -20;metal 8a8a94 .26 -.02 0 .035 .36 .07;@ 90 0 0;o metal a0a0aa -.16 .28 -.02 .09 .09 .02 8");
        a("cash", 24, 26, 0, 1.1F, "bone 6a7a58 0 -.2 0 .9 .06 .44;@ 0 8 0;bone 74845e 0 -.14 0 .9 .06 .44;@ 0 -6 0;bone 687a56 .02 -.08 0 .9 .05 .44;white a8b090 0 -.028 0 .2 .004 .24;bone b0a070 0 -.2 0 .12 .2 .46");
        a("cane", 25, 10, -42, .95F, "white 161216 0 -.72 0 .04 .8 .04 .055 .055;white 161216 0 .08 0 .055 .4 .055;white 8c8c98 0 .48 0 .08 .05 .08;o white a8a8b6 0 .53 0 .05 .1 .07 6;o white a8a8b6 0 .6 0 .1 .04 .08 6;white 700c14 .05 .6 .06 .03 .03 .03;white 700c14 -.05 .6 .06 .03 .03 .03;metal 6a6a72 0 -.76 0 .05 .06 .05");
        a("pistol", -28, 12, 8, 1.2F, "metal 34343c .06 .06 0 .74 .14 .11;metal 26262c .04 -.02 0 .68 .09 .1;@ 0 0 -14;leather 1c1618 -.24 -.42 0 .17 .42 .1 .19 .1;metal 4a4a52 -.04 -.16 0 .2 .025 .04;metal 4a4a52 .06 -.15 0 .025 .14 .04;metal 5a5a62 -.03 -.12 0 .025 .1 .03;white 0a080a .435 .1 0 .01 .06 .05;metal 4a4a54 .38 .2 0 .04 .03 .02;metal 4a4a54 -.27 .2 0 .05 .03 .06;metal 5e5e68 .1 .1 .054 .16 .05 .01");
        a("smg", -28, 12, 8, 1, "metal 303038 -.02 .02 0 .72 .18 .12;metal 45454e .44 .08 0 .26 .06 .06;leather 1a1618 -.22 -.3 0 .12 .34 .1;?mag metal 26262c .1 -.46 0 .13 .48 .08 .14 .09;?stock metal 3c3c44 -.52 .1 0 .34 .035 .04;?stock metal 3c3c44 -.68 -.1 0 .035 .26 .1;metal 4a4a54 .3 .2 0 .03 .06 .03;metal 4a4a54 -.2 .2 0 .08 .04 .05;?grip leather 1a1618 .28 -.12 0 .07 .16 .08;white 0a080a .575 .09 0 .01 .04 .04");
        a("shotgun", -28, 12, 8, .95F, "metal 3a3a42 .32 .1 0 .76 .06 .065;metal 2c2c34 .3 .02 0 .68 .06 .06;metal 2c2c34 .6 .05 0 .04 .08 .05;wood 5e3c26 .26 -.01 0 .28 .1 .12;metal 34343c -.16 0 0 .28 .16 .1;@ 0 0 14;wood 5e3c26 -.51 -.1 0 .5 .16 .09 .46 .08;metal 4a4a52 -.09 -.08 0 .16 .02 .03;metal 4a4a52 -.02 -.08 0 .02 .09 .03;metal 5a5a62 -.08 -.07 0 .02 .08 .02;white 0a080a .705 .11 0 .01 .04 .045;leather 7a1a18 -.16 .05 .06 .16 .05 .03;metal 8a7838 -.24 .05 .06 .02 .05 .032");
        a("crossbow", -35, 35, 0, .95F, "wood 5a3c28 0 -.05 0 1.1 .1 .1;leather 1c1614 -.3 -.26 0 .1 .24 .08;metal 5e646e .42 -.02 0 .1 .07 .3;@ 0 -35 0;metal 5e646e .3 -.01 .3 .05 .06 .42;@ 0 35 0;metal 5e646e .3 -.01 -.3 .05 .06 .42;@ 0 -57.7 0;white b0a890 .03 .042 .2375 .57 .014 .014;@ 0 57.7 0;white b0a890 .03 .042 -.2375 .57 .014 .014;wood a08058 .24 .05 0 .66 .03 .03;white a8b0bc .6 .05 0 .08 .04 .04;white 7a1218 -.06 .05 0 .1 .05 .07;wood 4a3020 -.6 -.14 0 .2 .22 .09");
        a("mask", 18, 4, 0, 1.15F, "bone c8bcae 0 -.44 0 .24 .22 .1 .5 .16;bone d0c4b6 0 -.22 0 .5 .36 .16 .56 .18;bone c4b8aa 0 .14 0 .56 .26 .18 .38 .1;white 0a0608 -.13 .02 .085 .15 .1 .02 .11 .02;white 0a0608 .13 .02 .085 .15 .1 .02 .11 .02;bone b4a898 0 -.12 .1 .07 .16 .06 .04 .02;white 5a0a10 0 -.25 .075 .24 .035 .02;white 7a0e14 -.14 -.2 .09 .025 .22 .012;white 7a0e14 .16 -.12 .09 .02 .14 .012;white 1c1416 .08 .1 .1 .012 .3 .012 .03 .01");
        a("helmet", 25, 8, 0, 1.1F, "metal 3c4436 0 -.14 0 .68 .22 .78 .66 .76;metal 444c3c 0 .08 0 .66 .16 .76 .5 .56;metal 48503f 0 .24 0 .5 .1 .56 .24 .28;leather 201a16 0 -.18 .02 .72 .05 .84;leather 2a221c -.3 -.44 .1 .04 .28 .05;leather 2a221c .3 -.44 .1 .04 .28 .05;white 0a0808 .16 .06 .37 .09 .07 .03;white 8a8878 -.12 -.02 .392 .2 .05 .01");
        a("hat", 25, 16, 0, 1, "o cloth 2a2422 0 -.16 0 .58 .56 .04 8;o cloth 2e2826 0 -.12 0 .32 .29 .24 8;o cloth 262020 0 .12 0 .29 .2 .08 8;o cloth 5a1218 0 -.1 0 .33 .325 .07 8;white 8a7a50 .22 -.09 .24 .06 .06 .03");
        a("vest", 22, 6, 0, 1.05F, "armor 3a3e34 0 -.42 0 .66 .42 .3 .7 .32;armor 3e4238 0 0 0 .7 .3 .32 .56 .26;armor 34382e -.2 .3 0 .15 .16 .24;armor 34382e .2 .3 0 .15 .16 .24;leather 24261e -.19 -.32 .17 .2 .18 .07;leather 24261e .06 -.32 .17 .2 .18 .07;leather 24261e .24 -.3 .16 .1 .16 .07;metal 5e5c50 0 .1 .165 .24 .05 .02;white 0a0808 .14 .02 .165 .05 .05 .02;white 5a0c10 .14 -.1 .17 .025 .12 .012");
        a("coat", 22, 6, 0, 1, "coat 3a2e24 0 -.62 0 .76 .72 .36 .52 .26;coat 3e3228 0 .1 0 .52 .34 .26 .6 .24;@ 0 0 14;coat 34291f -.34 -.2 0 .16 .6 .17 .18 .2;@ 0 0 -14;coat 34291f .34 -.2 0 .16 .6 .17 .18 .2;coat 2c221a 0 .42 -.02 .36 .14 .26 .44 .2;leather 1e1814 0 .02 0 .55 .06 .29;white 8a7848 0 .02 .15 .08 .07 .02;white 120c0a 0 -.6 .185 .012 .6 .01 .012 .01");
        a("jacket", 22, 6, 0, 1.1F, "leather 1c181a 0 -.36 0 .56 .4 .28 .6 .3;leather 201b1e 0 .04 0 .6 .32 .3 .54 .24;@ 0 0 16;leather 181416 -.36 -.34 0 .16 .66 .18 .19 .22;@ 0 0 -16;leather 181416 .36 -.34 0 .16 .66 .18 .19 .22;@ 0 0 24;leather 262024 -.1 .14 .13 .16 .24 .03;@ 0 0 -24;leather 262024 .1 .14 .13 .16 .24 .03;white 7a7a84 .02 -.34 .155 .02 .5 .012;metal 7a7a84 0 -.36 0 .58 .05 .31;white 5a1014 -.18 -.02 .155 .12 .12 .01;white 8a8a94 -.28 .34 0 .06 .05 .1 .01 .01;white 8a8a94 .28 .34 0 .06 .05 .1 .01 .01");
        a("ring", 30, 18, 0, 1.2F, ring() + "white 8a6c30 0 .24 0 .2 .1 .18 .28 .24;white 6a0a12 0 .34 0 .22 .06 .2 .14 .12;white a01420 -.03 .39 .03 .06 .02 .05");
        a("rosary", 18, 6, 0, 1.05F, beads() + "wood 3a241a 0 -.62 0 .06 .42 .05;wood 3a241a 0 -.38 0 .28 .07 .05;white 8a8a94 0 -.4 .03 .05 .12 .02");
        a("watch", 25, 10, 0, 1.1F, "@ 90 0 0;o white 8a6c34 0 -.02 -.06 .4 .4 .12 10;@ 90 0 0;o bone b8ac94 0 -.02 .055 .34 .34 .012 10;white 14100e 0 -.02 .075 .025 .24 .01;@ 0 0 -110;white 14100e 0 -.02 .075 .025 .17 .01;white 8a6c34 0 .38 0 .08 .1 .06;white 5a0c12 .1 -.2 .075 .03 .1 .01 .01 .01;white 14100e 0 .27 .075 .04 .05 .01;white 14100e 0 -.34 .075 .04 .05 .01;white 14100e .28 -.04 .075 .05 .04 .01;white 14100e -.28 -.04 .075 .05 .04 .01;metal 6a5a34 0 .48 0 .03 .16 .03");
        a("chalice", 22, 12, 0, 1.1F, "o white 7a7470 0 -.52 0 .25 .16 .06 8;o white 8a8480 0 -.46 0 .05 .05 .3 6;o white 9a9490 0 -.3 0 .08 .08 .06 6;o white 8e8884 0 -.16 0 .1 .3 .3 8;o white a09a96 0 .14 0 .3 .32 .16 8;o white 6a0a12 0 .3 0 .27 .27 .012 8;white 7a0c14 .31 .02 0 .03 .28 .08;white a01420 -.02 .2 .31 .1 .1 .02");
        a("heart", 22, 8, 0, 1.15F, "flesh 7a1420 .02 -.44 0 .16 .2 .16 .46 .36;flesh 8a1824 .02 -.24 0 .46 .3 .36 .5 .36;flesh 7e1622 .02 .06 0 .5 .14 .36 .3 .24;flesh 9a2a34 -.08 .18 0 .13 .24 .13 .1 .1;flesh 5a1424 .1 .18 .02 .12 .18 .12;@ 0 0 38;metal 6a6a74 .0 -.36 .0 .05 .78 .42;@ 0 0 -38;metal 5a5a64 .0 -.36 .0 .05 .78 .43;metal 8a8a94 0 -.1 .21 .14 .12 .05");
        a("thorns", 20, 24, 0, 1.15F, thorns());
        a("skull", 28, 6, 0, 1.1F, "bone b8aa90 0 -.02 -.04 .54 .24 .6 .56 .62;bone bcae94 0 .22 -.04 .56 .18 .62 .34 .36;bone aa9c82 0 -.24 .08 .38 .24 .34 .46 .4;bone a09278 0 -.44 .1 .3 .14 .28 .34 .3;bone a09278 -.15 -.34 .02 .05 .16 .14;bone a09278 .15 -.34 .02 .05 .16 .14;white 0a0606 -.13 -.03 .262 .16 .15 .03;white 0a0606 .13 -.03 .262 .16 .15 .03;white 0a0606 0 -.18 .27 .08 .1 .03 .02 .02;white c8bca0 0 -.3 .262 .26 .06 .02;white 0a0606 0 -.315 .27 .28 .014 .01;white 0a0606 -.07 -.3 .275 .012 .06 .01;white 0a0606 0 -.3 .275 .012 .06 .01;white 0a0606 .07 -.3 .275 .012 .06 .01;white 2a1c18 .14 .18 .2 .012 .2 .1 .03 .02");
        a("blood", 22, 6, 0, 1.1F, "white 5a0a10 0 -.4 0 .5 .5 .14 .52 .16;white 7a7070 0 .1 0 .52 .26 .15 .4 .06;white b0a89c 0 -.22 .085 .34 .24 .012;white 7a0e14 0 -.16 .095 .05 .14 .01;white 7a0e14 0 -.115 .095 .14 .05 .01;white 8a8078 0 .36 0 .12 .06 .05;white 6a0c12 -.14 -.58 0 .035 .2 .035;white 6a0c12 .14 -.52 0 .035 .14 .035");
        a("vitae", 22, 8, 0, 1.1F, "o white 3c0810 0 -.5 0 .24 .28 .1 8;o white 4a0a12 0 -.4 0 .28 .28 .4 8;o white 380810 0 0 0 .28 .1 .16 8;o white 2c1014 0 .16 0 .09 .09 .18 8;o white 6a0e14 0 .3 0 .12 .1 .16 8;bone b0a080 0 -.32 .262 .3 .24 .02;white 5a0a10 0 -.26 .275 .08 .12 .01;white 8a6c34 0 -.02 0 .3 .02 .3");
        a("molotov", 22, 6, 0, 1.1F, "o white 26402a 0 -.5 0 .2 .2 .5 8;o white 22382a 0 0 0 .2 .08 .18 8;o white 1c3022 0 .18 0 .08 .08 .16 8;cloth a89c84 0 .28 0 .13 .14 .12 .1 .08;@ 0 0 30;cloth 8e8268 .04 .4 0 .08 .2 .05 .03 .02;white c05018 -.02 .56 0 .07 .1 .06 .01 .01;bone a08c60 0 -.36 .19 .22 .2 .02;white 5a0c10 0 -.3 .202 .1 .08 .01");
        a("keycard", 24, 8, -6, 1.1F, "white a8a498 0 -.27 0 .86 .54 .03;white 5a0e14 0 .15 .017 .86 .12 .004;white 14100e -.26 -.12 .017 .2 .22 .004;white b08a70 -.26 -.06 .02 .1 .11 .004;white 3a3632 .14 .02 .017 .4 .035 .004;white 3a3632 .1 -.06 .017 .32 .03 .004;white 8a6c34 .24 -.2 .017 .12 .09 .004;white 1a1416 0 .08 -.017 .86 .11 .004");
        a("camera", 28, 24, 0, 1.1F, "o metal 2c2c32 0 -.16 0 .4 .4 .05 12;o white 18100e 0 -.11 0 .3 .3 .2 12;o metal 2c2c32 0 .09 0 .4 .4 .05 12;o metal 5a5a62 0 .14 0 .1 .1 .04 8;white 0a0808 .2 .142 0 .12 .004 .12;white 0a0808 -.2 .142 0 .12 .004 .12;white 0a0808 0 .142 .22 .12 .004 .12;white 0a0808 0 .142 -.22 .12 .004 .12;@ 0 -24 0;white 241a16 .32 -.1 .3 .5 .18 .012;@ 0 -24 0;white 7a6a50 .32 -.06 .308 .4 .1 .004");
        a("amulet", 20, 6, 0, 1.15F, "bone b4a68a 0 -.46 0 .1 .2 .06 .32 .1;bone b8aa8e 0 -.26 0 .32 .28 .1 .36 .1;bone aa9c80 0 .02 0 .36 .12 .1 .14 .07;o leather 2a1c16 0 .12 0 .05 .05 .06 6;white 5a0a10 0 -.2 .055 .1 .16 .01 .02 .01;white 2a1c18 -.1 -.1 .055 .02 .16 .01;white 2a1c18 .1 -.1 .055 .02 .16 .01;@ 0 0 38;leather 2a1c16 -.02 .16 0 .025 .5 .025;@ 0 0 -38;leather 2a1c16 .02 .16 0 .025 .5 .025");
        a("ember", 24, 12, 0, 1.2F, "o white 140c0c 0 -.4 0 .34 .2 .3 7;o white 1c1010 0 -.2 0 .4 .4 .4 7;o white ff7010 .02 -.12 .05 .36 .36 .22 7;o white ffc040 .03 -.02 .1 .28 .28 .1 7;o white 140c0c 0 .16 0 .26 .1 .2 7");
        a("barnote", 20, 6, -4, 1.1F, "bone c0b8a0 0 -.42 0 .7 .84 .012;white 2a2420 -.04 .22 .008 .5 .03 .004;white 2a2420 -.02 .1 .008 .54 .03 .004;white 2a2420 -.06 -.02 .008 .46 .03 .004;white 2a2420 -.12 -.14 .008 .34 .03 .004;white 100c0c .18 -.3 .008 .16 .2 .004");
        a("ticket", 24, 8, -8, 1.1F, "bone a8946a 0 -.24 .006 .92 .48 .01;@ 0 0 5;bone b4a076 .04 -.2 .001 .92 .48 .006;white 5a1014 -.02 .1 .013 .84 .07 .004;white 3a2a1c -.1 -.02 .013 .5 .03 .004;white 3a2a1c -.16 -.1 .013 .38 .03 .004;white 5a1014 .26 -.16 .013 .14 .16 .004;white 1a1210 .39 -.22 .013 .008 .44 .004");
        a("dossier", 22, 8, 0, 1.05F, "bone 8a7048 0 -.44 -.03 .66 .86 .02;bone b0a488 .02 -.41 0 .6 .8 .04;bone 947a50 0 -.44 .035 .66 .82 .02;bone 947a50 -.2 .38 .035 .24 .07 .02;bone b8ac94 .1 -.06 .052 .3 .3 .012;white 2a2220 .1 0 .06 .16 .16 .006;@ 0 0 -40;white 6a0c12 .005 -.035 .066 .03 .3 .006;@ 0 0 40;white 6a0c12 .195 -.035 .066 .03 .3 .006;white 3a2c1c -.06 -.24 .048 .44 .03 .006;white 3a2c1c -.1 -.32 .048 .36 .03 .006;leather 3a1614 0 -.14 .03 .68 .04 .045");
        a("archive", 24, 10, 0, 1.1F, "metal 26262c 0 -.42 0 .6 .84 .12;metal 3c3c44 0 -.36 .062 .52 .72 .01;@ 90 0 0;o white 6a6a74 0 .1 .07 .2 .2 .012 10;@ 90 0 0;o white 2a2a30 0 .1 .084 .06 .06 .01 8;@ 0 0 30;white 8a8a94 .18 -.24 .078 .035 .36 .01;bone a89c80 -.06 -.32 .07 .32 .14 .008;white 3a0c10 -.06 -.25 .076 .24 .03 .006;white 1c3a20 .2 -.32 .07 .04 .04 .02;metal 1a1a1e 0 -.47 0 .4 .06 .06");
        a("panpass", 24, 8, -6, 1.1F, "white c0c0c0 0 -.28 0 .84 .56 .03;white 9a9aa0 0 -.1 .017 .3 .3 .004;white c0c0c0 0 -.04 .02 .18 .18 .004;white 86868e 0 -.2 .017 .6 .025 .004;metal 5a5a62 0 .28 0 .14 .07 .04");
        a("flash", 24, 10, -30, 1.1F, "leather 1a1618 0 -.46 0 .3 .62 .13 .3 .13;metal 7a7a84 0 .16 0 .22 .28 .08;white 0a0808 -.05 .28 .042 .05 .06 .006;white 0a0808 .05 .28 .042 .05 .06 .006;white 7a0c14 0 -.32 .067 .16 .22 .006 .02 .006;white 1a4a24 .1 .06 .067 .03 .03 .01;metal 5a5a62 0 -.5 0 .1 .06 .04");
        a("knuckles", 24, 14, 0, 1.15F, "@ 90 0 0;o metal 7a6230 -.33 0 -.05 .15 .15 .1 8;@ 90 0 0;o metal 7a6230 -.11 .05 -.05 .15 .15 .1 8;@ 90 0 0;o metal 7a6230 .11 .05 -.05 .15 .15 .1 8;@ 90 0 0;o metal 7a6230 .33 0 -.05 .15 .15 .1 8;@ 90 0 0;o white 0a0608 -0.33 0 .052 .09 .09 .004 8;metal 9a8040 -0.33 0.14 0 .1 .1 .1 .03 .06;@ 90 0 0;o white 0a0608 -0.11 0.05 .052 .09 .09 .004 8;metal 9a8040 -0.11 0.19 0 .1 .1 .1 .03 .06;@ 90 0 0;o white 0a0608 0.11 0.05 .052 .09 .09 .004 8;metal 9a8040 0.11 0.19 0 .1 .1 .1 .03 .06;@ 90 0 0;o white 0a0608 0.33 0 .052 .09 .09 .004 8;metal 9a8040 0.33 0.14 0 .1 .1 .1 .03 .06;metal 6a5428 0 -.27 0 .56 .16 .1 .8 .1;white 560a0e .11 .2 .03 .07 .06 .05");
        a("dagger", 25, 10, -42, 1.1F, "leather 1c1420 0 -.5 0 .07 .3 .06;metal 8a7038 0 -.2 0 .34 .05 .08;metal 8a7038 0 -.56 0 .1 .07 .09;white 8e96a4 0 -.15 0 .1 .4 .04 .08 .03;white b0b8c4 0 .25 0 .08 .28 .03 .006 .004;white 3a4048 0 -.14 .021 .02 .4 .004;white 560a0e .015 .3 .012 .05 .1 .012");
        a("hammer", 25, 10, -40, 1.05F, "wood 8a6438 0 -.62 0 .075 .8 .06 .065 .055;leather 2a1a14 0 -.62 0 .09 .24 .075;metal 5a5a64 0 .16 0 .14 .16 .13;@ 0 0 -90;metal 6a6a74 .06 .24 0 .12 .16 .12 .17 .17;@ 0 0 78;metal 5a5a64 -.06 .25 0 .1 .28 .12 .02 .1;white 560a0e .2 .18 .06 .05 .06 .04");
        a("machete", 25, 10, -42, 0.98F, "wood 3a281c 0 -.68 0 .09 .3 .06 .08 .05;metal 6a6a72 0 -.6 .032 .03 .03 .004;metal 6a6a72 0 -.46 .032 .03 .03 .004;white 868e9a 0 -.38 0 .11 .56 .022 .17 .018;white 9aa2ae .01 .18 0 .17 .26 .018 .08 .008;white 5a4030 -.03 -.2 .012 .04 .2 .01;white 560a0e .03 .1 .01 .08 .16 .012");
        a("revolver", -28, 12, 8, 1.1F, "@ 0 0 -90;o metal 62626c .06 .15 0 .046 .04 .46 8;metal 4a4a54 .25 .06 0 .36 .055 .045;metal 5c5c66 .47 .185 0 .05 .05 .016;metal 5c5c66 -.045 .2 0 .33 .045 .06;metal 5c5c66 -.05 -.05 0 .32 .055 .07;metal 5c5c66 .085 -.05 0 .05 .27 .07;metal 5c5c66 -.2 -.05 0 .09 .28 .07;@ 0 0 -90;o metal 74747e -.15 .09 0 .108 .108 .21 8;white 1c1c22 -.03 .085 0 .13 .016 .222;@ 60 0 0;white 1c1c22 -.03 .09 0 .13 .1 .014;@ -60 0 0;white 1c1c22 -.03 .09 0 .13 .1 .014;@ 0 0 -20;wood 6a3824 -.36 -.44 0 .13 .42 .085 .15 .072;@ 0 0 -20;wood 4a2616 -.375 -.48 0 .17 .07 .1;@ 0 0 24;metal 6a6a74 -.235 .19 0 .045 .11 .03;metal 5c5c66 .01 -.18 0 .19 .02 .032;metal 5c5c66 .095 -.175 0 .02 .14 .032;metal 5c5c66 -.075 -.175 0 .02 .14 .032;@ 0 0 10;metal 74747e -.0 -.15 0 .022 .11 .022;white 0a080a .522 .125 0 .006 .05 .05");
        a("sawn", -28, 12, 8, 1.1F, "@ 0 0 -90;o metal 3e3e46 -.02 .12 .045 .05 .05 .6 6;@ 0 0 -90;o metal 3e3e46 -.02 .12 -.045 .05 .05 .6 6;wood 5e3c26 .16 .0 0 .3 .08 .13;metal 4a4a52 -.12 -.02 0 .22 .18 .14;@ 0 0 -28;wood 5e3c26 -.36 -.34 0 .15 .4 .1 .17 .11;metal 4a4a52 -.08 -.13 0 .16 .02 .04;metal 5a5a62 -.18 .16 .03 .06 .06 .03;metal 5a5a62 -.18 .16 -.03 .06 .06 .03;leather 2a1a14 -.4 -.36 0 .18 .05 .13;white 0a080a .585 .1 .045 .01 .05 .05;white 0a080a .585 .1 -.045 .01 .05 .05");
        a("auto", -28, 12, 8, 0.92F, "metal 2e2e34 .02 .02 0 .56 .15 .1;metal 3a3a42 .06 .17 0 .4 .04 .07;wood 5a3a24 .38 .04 0 .26 .11 .1;metal 3a3a42 .62 .09 0 .3 .035 .035;metal 3a3a42 .4 .17 0 .28 .03 .03;metal 34343c .74 .08 0 .04 .12 .03;wood 5a3a24 -.48 -.08 0 .4 .17 .07 .44 .08;leather 1a1618 -.14 -.24 0 .1 .26 .08;?mag @ 0 0 12;?mag metal 3c3428 .1 -.18 0 .13 .22 .07;?mag @ 0 0 30;?mag metal 3c3428 .17 -.36 0 .12 .22 .065 .13 .07;metal 4a4a54 -.12 .19 0 .06 .05 .05;white 0a080a .775 .1 0 .01 .03 .03");
        a("sledge", 25, 10, -40, 0.95F, "wood 6e4c2e 0 -.74 0 .08 1.06 .07 .075 .065;leather 1c1614 0 -.72 0 .1 .28 .09;@ 0 0 -90;metal 4c4c56 -.3 .42 0 .24 .6 .22;@ 0 0 -90;metal 5e5e6a -.36 .42 0 .28 .08 .26;@ 0 0 -90;metal 5e5e6a .28 .42 0 .28 .08 .26;white 560a0e .34 .34 .06 .06 .14 .1;metal 3a3a42 0 .53 0 .1 .05 .09");
        a("sword", 25, 10, -42, 0.95F, "leather 3a1016 0 -.68 0 .07 .28 .06;o metal 8a7038 0 -.78 0 .07 .07 .1 6;metal 8a7038 0 -.4 0 .46 .05 .07;metal 6a0c14 0 -.4 .036 .06 .05 .01;white 8e96a6 0 -.35 0 .1 .78 .026 .08 .02;white b0b8c4 0 .43 0 .08 .22 .02 .006 .004;white 4a505c 0 -.34 .014 .024 .6 .004;metal 8a7038 -.23 -.42 0 .05 .09 .08;metal 8a7038 .23 -.42 0 .05 .09 .08");
        a("rifle", -28, 12, 8, 0.85F, "metal 32323a .06 .04 0 .5 .1 .08;@ 0 0 -90;o metal 3e3e46 .28 .1 0 .03 .025 .5 6;?muzzle @ 0 0 -90;?muzzle o metal 26262c .72 .1 0 .05 .05 .2 6;wood 4e3420 .2 -.02 0 .5 .08 .09;@ 0 0 -8;wood 4e3420 -.44 -.14 0 .5 .18 .08 .5 .09;leather 1a1416 -.14 -.18 0 .09 .22 .07;?sight @ 0 0 -90;?sight o metal 26262c -.14 .23 0 .045 .045 .4 8;?sight @ 0 0 -90;?sight o white 3a5a78 .262 .23 0 .04 .04 .006 8;?sight metal 3a3a42 -.04 .14 0 .04 .06 .04;?sight metal 3a3a42 .16 .14 0 .04 .06 .04;white c8bca0 -0.56 -.04 .044 .015 .07 .004;white c8bca0 -0.51 -.04 .044 .015 .07 .004;white c8bca0 -0.46 -.04 .044 .015 .07 .004;white c8bca0 -0.41 -.04 .044 .015 .07 .004;?mag metal 26262c .06 -.1 0 .12 .14 .06");
        a("dragon", -28, 12, 8, 0.95F, "@ 0 0 -90;o metal 5a2a20 -.02 .12 0 .075 .085 .74 8;metal 34343c .28 0 0 .6 .06 .06;wood 2a1a16 .24 -.03 0 .28 .11 .13;metal 3a3036 -.18 -.02 0 .3 .19 .12;@ 0 0 14;wood 2a1a16 -.52 -.12 0 .5 .17 .09 .46 .08;white b04818 .73 .075 0 .04 .09 .1;white d08030 .75 .095 0 .015 .05 .05;metal 8a7038 -.18 .02 .064 .16 .1 .008;white 6a0c12 -.18 .05 .07 .03 .04 .006;metal 4a4a52 -.1 -.1 0 .16 .02 .04;metal 4a4a52 -.03 -.1 0 .02 .1 .03;metal 5a5a62 -.1 -.09 0 .02 .08 .02;metal 8a7038 0.16 .02 0 .03 .19 .19;metal 8a7038 0.32 .02 0 .03 .19 .19;metal 8a7038 0.48 .02 0 .03 .19 .19");
        a("tome", 24, 14, -6, 1.05F, "bone a89878 .02 -.38 0 .54 .74 .12;leather 34141a 0 -.42 .075 .62 .82 .03;leather 34141a 0 -.42 -.075 .62 .82 .03;leather 260e14 -.3 -.42 0 .04 .82 .18;white 1a0c0e .24 -.44 .076 .16 .2 .034;metal 8a7038 .27 .32 .078 .1 .1 .036;metal 8a7038 .27 -.02 0 .1 .08 .2;@ 0 0 0;white 8a1018 0 -.16 .092 .03 .34 .004;@ 0 0 60;white 8a1018 .14 -.08 .092 .03 .32 .004;@ 0 0 -60;white 8a1018 -.14 -.08 .092 .03 .32 .004");
        a("whistle", 25, 14, -14, 1.1F, "@ 0 0 -90;o bone b8aa8e -.42 .02 0 .06 .1 .6 7;o bone b8aa8e .2 -.12 0 .17 .13 .28 7;white 0a0608 -.06 .084 0 .12 .022 .06;white 0a0608 .2 .16 0 .1 .006 .1;leather 2a1c16 .34 .1 0 .05 .06 .05;@ 0 0 30;leather 2a1c16 .36 .12 0 .02 .4 .02;@ 0 0 -20;leather 2a1c16 .38 .12 0 .02 .42 .02;white 5a0a10 -.24 .02 .08 .02 .06 .01");
        a("locket", 22, 6, 0, 1.1F, "@ 90 0 0;o metal 8a7038 0 -.12 -.05 .32 .32 .1 10;@ 90 0 0;o white 4a1420 0 -.12 .052 .26 .26 .008 10;bone c0b4a4 0 -.26 .06 .1 .12 .012 .17 .012;bone c0b4a4 0 -.14 .06 .17 .1 .012 .1 .012;metal 8a7038 0 .2 0 .07 .08 .05;@ 0 0 26;metal 7a6230 0 .26 0 .018 .42 .018;@ 0 0 -26;metal 7a6230 0 .26 0 .018 .42 .018;white 6a0c14 -.1 -.32 .062 .03 .1 .006");
        for (int k = 0; k < 6; k++) {
            for (String[] q : new String[][] {
                { "jeans", "cloth # -.15 -.62 0 .2 .86 .24 .26 .26;cloth # .15 -.62 0 .2 .86 .24 .26 .26;cloth # 0 .2 0 .56 .24 .28 .5 .26;leather 2a1c14 0 .42 0 .52 .06 .28;white c0a050 0 .35 .15 .03 .03 .01;cloth 8a8a80 -.16 -.2 .125 .12 .14 .01" },
                { "leathers", "leather # -.15 -.62 0 .2 .86 .24 .26 .26;leather # .15 -.62 0 .2 .86 .24 .26 .26;leather # 0 .2 0 .56 .24 .28 .5 .26;leather 2a1c14 0 .42 0 .52 .06 .28" },
                { "cargo", "cloth # -.15 -.62 0 .2 .86 .24 .26 .26;cloth # .15 -.62 0 .2 .86 .24 .26 .26;cloth # 0 .2 0 .56 .24 .28 .5 .26;leather 2a1c14 0 .42 0 .52 .06 .28;cloth # -.29 -.14 0 .06 .26 .2;cloth # .29 -.14 0 .06 .26 .2;leather 2a2018 -.32 .06 0 .02 .06 .2;leather 2a2018 .32 .06 0 .02 .06 .2" },
                { "slacks", "cloth # -.15 -.62 0 .2 .86 .24 .26 .26;cloth # .15 -.62 0 .2 .86 .24 .26 .26;cloth # 0 .2 0 .56 .24 .28 .5 .26;leather 2a1c14 0 .42 0 .52 .06 .28;white 6a6a74 -.15 -.6 .125 .012 .8 .01;white 6a6a74 .15 -.6 .125 .012 .8 .01" },
                { "greaves", "cloth # -.15 -.62 0 .2 .86 .24 .26 .26;cloth # .15 -.62 0 .2 .86 .24 .26 .26;cloth # 0 .2 0 .56 .24 .28 .5 .26;leather 2a1c14 0 .42 0 .52 .06 .28;metal 5a5e58 -.15 -.2 .14 .24 .24 .08 .2 .06;metal 5a5e58 .15 -.2 .14 .24 .24 .08 .2 .06;metal 4a4e48 -.15 -.56 .12 .18 .32 .06 .2 .06;metal 4a4e48 .15 -.56 .12 .18 .32 .06 .2 .06" },
                { "boots", "leather # -.1 -.3 0 .3 0.72 .28 .28 .26;leather # .1 -.36 0 .7 .2 .28 .5 .22;leather 14100e .1 -.4 0 .72 .05 .3;white a8a090 -.02 -.04 .145 .16 .02 .01;white a8a090 -.02 .08 .145 .16 .02 .01;white a8a090 -.02 .2 .145 .16 .02 .01" },
                { "sneakers", "cloth # -.1 -.3 0 .3 0.4 .28 .28 .26;cloth # .1 -.36 0 .7 .2 .28 .5 .22;leather 14100e .1 -.4 0 .72 .05 .3;white d8d4c8 .1 -.42 0 .74 .09 .31;white b02020 .06 -.1 .13 .2 .03 .01;white e8e8e0 .1 -.18 .14 .2 .03 .01" },
                { "oxfords", "leather # -.1 -.3 0 .3 0.3 .28 .28 .26;leather # .1 -.36 0 .7 .2 .28 .5 .22;leather 14100e .1 -.4 0 .72 .05 .3;white 8a8a94 .3 -.18 .06 .16 .01 .08" },
                { "cossacks", "leather # -.1 -.3 0 .3 0.8 .28 .28 .26;leather # .1 -.36 0 .7 .2 .28 .5 .22;leather 14100e .1 -.4 0 .72 .05 .3;leather 2a1a10 -.2 -.46 0 .16 .12 .2;leather # .46 -.36 0 .24 .1 .2 .06 .08;white b0a070 -.1 .3 .14 .16 .02 .01" },
                { "waders", "leather # -.1 -.3 0 .3 0.95 .28 .28 .26;leather # .1 -.36 0 .7 .2 .28 .5 .22;leather 14100e .1 -.4 0 .72 .05 .3;leather 5a4a30 .1 -.4 0 .74 .1 .31;leather 14100e -.1 .6 0 .33 .05 .3" } })
                a(q[0] + (k == 0 ? "" : "." + k), java.util.Arrays.asList(Models.FEET)
                    .contains(q[0]) ? -25 : 20, 8, 0, 1.05F, q[1].replace("#", String.format("%06x", Models.cloth(q[0], k))));
        }
        a("signet", 30, 18, 0, 1.2F, ring() + "metal 9a9aa4 0 .24 0 .24 .12 .22 .32 .28;white 3a3a44 0 .361 0 .2 .008 .16;white c8c8d0 -.02 .37 0 .05 .008 .1");
        a("bonering", 30, 18, 0, 1.2F, ring().replace("7a5e2a", "b0a080")
            .replace("8a6c34", "c8b894") + "bone c8b894 0 .26 0 .14 .1 .16 .1 .1");
        a("wedding", 30, 18, 0, 1.2F, ring());
        a("nut", 30, 24, 0, 1.2F, "@ 90 0 0;o metal 6a6a74 0 0 -.12 .4 .4 .24 6;@ 90 0 0;o white 0c0a0c 0 0 .122 .24 .24 .01 10;@ 90 0 0;o metal 80808a 0 0 .11 .33 .33 .012 6");
        a("dogtags", 20, 6, 0, 1.1F, beads().replace("4a2a1c", "8a8a94")
            .replace("8a7038", "8a8a94") + "metal a0a4ac -.08 -.6 0 .24 .4 .03 .24 .03;metal b0b4bc .1 -.56 .04 .24 .4 .03;white 4a4a52 .1 -.3 .057 .16 .02 .004;white 4a4a52 .1 -.38 .057 .16 .02 .004");
        a("fang", 20, 6, 0, 1.1F, beads().replace("4a2a1c", "2a1c16")
            .replace("8a7038", "2a1c16") + "leather 3a2a20 0 -.26 0 .12 .1 .12;@ 180 0 0;bone d8ccb0 0 -.26 0 .14 .4 .12 .02 .02");
        a("eye", 20, 6, 0, 1.1F, beads().replace("4a2a1c", "8a8a94")
            .replace("8a7038", "8a8a94") + "white d8d8d4 0 -.6 0 .24 .18 .24 .34 .34;white d8d8d4 0 -.42 0 .34 .18 .34 .22 .22;white 2060a0 0 -.5 .168 .16 .16 .012;white 08080c 0 -.46 .176 .07 .08 .01");
        for (String s : Models.HEAD) for (int k = 0; k < 6; k++) a(k == 0 ? s : s + "." + k, 24, 8, 0, s.equals("shades") ? 5 : 2.5F, "");
        for (String s : Models.BODY) for (int k = 0; k < 6; k++) a(k == 0 ? s : s + "." + k, s.equals("pack") ? 200 : 20, 6, 0, s.equals("chain") ? 2.9F : 1.5F, "");
        for (String s : new String[] { "coat", "jacket", "hat" }) for (int k = 1; k < 6; k++) {
            VIEW.put(s + "." + k, VIEW.get(s));
            ART.put(s + "." + k, ART.get(s));
        }
        MARK.put("keycard", new float[] { 0, -.1F, -.018F, 180, 0, .4F, 0x3a1210 });
        MARK.put("camera", new float[] { 0, -.163F, 0, 0, 90, .5F, 0xa8a090 });
        MARK.put("amulet", new float[] { 0, -.13F, -.056F, 180, 0, .3F, 0x5a0c10 });
        MARK.put("ticket", new float[] { .02F, .02F, -.02F, 180, 0, .34F, 0x2a2624 });
        MARK.put("dossier", new float[] { 0, .05F, -.042F, 180, 0, .5F, 0x5a0c10 });
        MARK.put("archive", new float[] { 0, 0, -.062F, 180, 0, .44F, 0xa89c80 });
        MARK.put("vitae", new float[] { 0, -.2F, -.29F, 180, 0, .3F, 0xa08040 });
    }

    private static String ring() {
        StringBuilder b = new StringBuilder();
        for (int i = 0; i < 12; i++) {
            double a = Math.PI * 2 * i / 12;
            b.append(String.format(java.util.Locale.ROOT, "@ 0 0 %.0f;white %s %.3f %.3f 0 .16 .06 .12;", Math.toDegrees(a) - 90, i % 3 == 0 ? "7a5e2a" : "8a6c34", Math.cos(a) * 0.27, Math.sin(a) * 0.27 - 0.06));
        }
        return b.toString();
    }

    /** A part of a gun looks alone as it does on the gun. */
    private static void part(String id, float size, double x, double y) {
        a(id, -28, 12, 8, size, Rigs.alone(id, x, y));
    }

    private static String teeth() {
        StringBuilder b = new StringBuilder("metal 8a8078 0 .0 0 1.1 .16 .03;metal d0b060 -.44 .06 0 .05 .05 .05;metal d0b060 .44 .06 0 .05 .05 .05;white 7a3a28 .1 .05 0 .3 .06 .034");
        for (int i = 0; i < 13; i++) b.append(String.format(java.util.Locale.ROOT, ";@ 0 0 190;metal b8bcc4 %.3f .02 0 .085 .13 .026 .008 .012", i * .084 - .5));
        return b.toString();
    }

    private static String cord() {
        StringBuilder b = new StringBuilder();
        for (int k = 0; k < 3; k++) for (int i = 0; i < 16; i++) {
            double a = Math.PI * i / 8, r = .4 - k * .07;
            b.append(String.format(java.util.Locale.ROOT, "@ 0 0 %.1f;leather %s %.3f %.3f %.3f .07 %.3f .07;", Math.toDegrees(a) + 11, (i + k) % 2 == 0 ? "1c161c" : "6a5030", Math.cos(a) * r, Math.sin(a) * r, k * .07 - .07, r * .42));
        }
        return b + "@ 0 0 30;leather 1c161c .3 -.55 .1 .06 .3 .06;leather 6a5030 .3 -.62 .1 .1 .1 .1";
    }

    /** Makes the picture of a weapon with everything that is fixed to it. */
    private static boolean known(String id) {
        if (VIEW.containsKey(id)) return true;
        int k = id.indexOf('+');
        if (k < 0 || !VIEW.containsKey(id.substring(0, k))) return false;
        String base = id.substring(0, k);
        float[] v = VIEW.get(base)
            .clone();
        if (id.matches(".*\\+(silencer|bottle|foldstock|drum|longmag).*")) v[3] *= 0.84F;
        ART.put(id, Rigs.art(id, ART.get(base)));
        VIEW.put(id, v);
        return true;
    }

    private static String thorns() {
        StringBuilder b = new StringBuilder();
        for (int i = 0; i < 14; i++) {
            double a = Math.PI * 2 * i / 14;
            b.append(String.format(java.util.Locale.ROOT, "@ 0 0 %.0f;wood %s %.3f %.3f 0 .06 .2 .06;@ 0 0 %.0f;wood %s %.3f %.3f %.2f .045 .17 .045 .005 .005;", Math.toDegrees(a), i % 2 == 0 ? "3a2418" : "4a3020", Math.cos(a) * 0.42, Math.sin(a) * 0.42 - 0.08, Math.toDegrees(a) + (i % 3 == 0 ? 90 : -70), i % 3 == 0 ? "7a0c14" : "6a4a30", Math.cos(a) * 0.42, Math.sin(a) * 0.42, i % 2 == 0 ? 0.05 : -0.05));
        }
        return b.toString();
    }

    private static String beads() {
        StringBuilder b = new StringBuilder();
        for (int i = 0; i < 16; i++) {
            double a = Math.PI * 2 * i / 16;
            b.append(String.format(java.util.Locale.ROOT, "o wood %s %.3f %.3f 0 .035 .035 .08 6;", i % 4 == 0 ? "8a7038" : "4a2a1c", Math.cos(a) * 0.34, Math.sin(a) * 0.36 + 0.16));
            double b1 = a + Math.PI / 8, x = Math.cos(a) * 0.34, y = Math.sin(a) * 0.36 + 0.2, dx = Math.cos(b1) * 0.34 - x, dy = Math.sin(b1) * 0.36 + 0.2 - y; // the string from bead to bead
            b.append(String.format(java.util.Locale.ROOT, "@ 0 0 %.1f;leather 2a1c16 %.3f %.3f 0 .014 %.3f .014;", Math.toDegrees(Math.atan2(-dx, dy)), x, y, Math.hypot(dx, dy)));
        }
        return b.toString();
    }

    static java.util.Set<String> all() {
        java.util.Set<String> l = new java.util.HashSet<>(ART.keySet());
        l.removeIf(s -> s.contains(".") || s.contains("+"));
        return l;
    }

    static boolean has(String id) {
        return ART.containsKey(id);
    }

    private static void build(String id) {
        if (ART.get(id)
            .isEmpty()) { // clothes are drawn as they are worn
            String base = id.split("\\.")[0];
            glTranslatef(0, base.equals("shades") ? -0.14F : base.equals("chain") ? -0.42F : java.util.Arrays.asList(Models.HEAD)
                .contains(base) ? -0.2F : -0.28F, 0);
            Models.worn(base, id.equals(base) ? 0 : id.charAt(id.length() - 1) - '0');
            return;
        }
        float[] turn = null;
        for (String s : ART.get(id)
            .split(";")) {
            String[] p = s.trim()
                .split(" ");
            if (p[0].startsWith("?")) p = java.util.Arrays.copyOfRange(p, 1, p.length);
            if (p[0].equals("[")) { // a part in a place of its own
                glPushMatrix();
                glTranslatef(Float.parseFloat(p[1]), Float.parseFloat(p[2]), 0);
                glRotatef(Float.parseFloat(p[3]), 0, 0, 1);
                glScalef(Float.parseFloat(p[4]), Float.parseFloat(p[4]), Float.parseFloat(p[4]));
                continue;
            }
            if (p[0].equals("]")) {
                glPopMatrix();
                continue;
            }
            if (p[0].equals("@")) {
                turn = new float[] { Float.parseFloat(p[1]), Float.parseFloat(p[2]), Float.parseFloat(p[3]) };
                continue;
            }
            boolean round = p[0].equals("o");
            int k = round ? 1 : 0;
            float[] n = new float[p.length - k - 2];
            for (int i = 0; i < n.length; i++) n[i] = Float.parseFloat(p[k + 2 + i]);
            tex(p[k]);
            int c = Integer.parseInt(p[k + 1], 16), lift = p[k].equals("white") ? 0 : 1; // dull stuff must still be seen on black
            color(c + lift * 0x202022);
            glPushMatrix();
            glTranslatef(n[0], n[1], n[2]);
            if (turn != null) {
                glRotatef(turn[2], 0, 0, 1);
                glRotatef(turn[1], 0, 1, 0);
                glRotatef(turn[0], 1, 0, 0);
            }
            turn = null;
            if (round) {
                int sides = (int) n[6];
                tube(sides, n[3], n[4], 0, n[5]);
                glFrontFace(GL_CW);
                tube(sides, n[3], 0, 0, 0.0001F);
                glFrontFace(GL_CCW);
            } else limb(0, n[3], n[5], n[4], n.length > 6 ? n[6] : n[3], n.length > 7 ? n[7] : n[5], 0, 0);
            glPopMatrix();
        }
    }

    /** Words scratched into a thing. */
    private static void words(String s, int color, float wide) {
        java.awt.image.BufferedImage im = new java.awt.image.BufferedImage(120, 14, java.awt.image.BufferedImage.TYPE_INT_ARGB);
        java.awt.Graphics2D g = im.createGraphics();
        g.setFont(new java.awt.Font(java.awt.Font.SANS_SERIF, java.awt.Font.BOLD, 13));
        g.setColor(java.awt.Color.WHITE);
        g.drawString(s, 1, 12);
        int w = Math.min(120, g.getFontMetrics()
            .stringWidth(s) + 2);
        g.dispose();
        float k = wide / w;
        tex("white");
        color(color);
        glBegin(GL_QUADS);
        glNormal3f(0, 0, 1);
        glTexCoord2f(0.5F, 0.5F);
        for (int a = 0; a < w; a++) for (int b = 0; b < 14; b++) if ((im.getRGB(a, b) >>> 24) > 110) {
            float x = (a - w / 2F) * k, y = (7 - b) * k;
            glVertex3f(x, y - k, 0);
            glVertex3f(x + k, y - k, 0);
            glVertex3f(x + k, y, 0);
            glVertex3f(x, y, 0);
        }
        glEnd();
    }

    /** Draws a thing into a part of the window. mark: words to scratch into it, or "". */
    static void draw(String id, float x, float y, float w, float h, float yaw, float pitch, float zoom, String mark, boolean lit) {
        if (id.startsWith("prop.")) { // a piece of furniture out of the place itself
            Stage.port(x, y, w, h, 0, 0, 3.1F / zoom, 0);
            uni("res", w / 1.4F, h / 1.4F);
            uni("amb", 0.95F, 0.88F, 0.9F);
            uni("moon", 0.5F, 0.5F, 0.62F);
            java.util.List<float[]> q = new java.util.ArrayList<>();
            q.add(new float[] { -1.2F, 1.4F, 1.6F, 1, 0.86F, 0.66F, 4, 0 });
            Gfx.lights(q, 0, 0, 0);
            glRotatef(18, 1, 0, 0);
            glRotatef(30 + yaw, 0, 1, 0);
            float s = com.larper.wod.game.Scene.fits(id.substring(5));
            glScalef(s, s, s);
            glTranslatef(0, -0.6F / s, 0);
            Models.prop(id.substring(5), 1, false);
            Stage.unport();
            return;
        }
        known(id);
        float[] v = VIEW.get(id);
        if (v == null) return;
        Stage.port(x, y, w, h, 0, 0, 3.1F / zoom, 0);
        uni("res", w / 1.4F, h / 1.4F);
        uni("amb", 0.95F, 0.88F, 0.9F);
        uni("moon", 0.5F, 0.5F, 0.62F);
        java.util.List<float[]> l = new java.util.ArrayList<>();
        l.add(new float[] { -1.2F, 1.4F, 1.6F, 1, 0.86F, 0.66F, 4, 0 });
        l.add(new float[] { 1.4F, -0.8F, 0.6F, 0.8F, 0.08F, 0.1F, 3, 0 });
        Gfx.lights(l, 0, 0, 0);
        glRotatef(pitch, 1, 0, 0);
        glRotatef(yaw, 0, 1, 0);
        glRotatef(v[2], 0, 0, 1);
        glScalef(v[3], v[3], v[3]);
        int dye = id.matches("(coat|jacket|hat)\\.\\d") ? Models.cloth(id.substring(0, id.length() - 2), id.charAt(id.length() - 1) - '0') + 0x202022 : -1;
        if (dye >= 0) uni("tint", (dye >> 16) / 255F, (dye >> 8 & 255) / 255F, (dye & 255) / 255F, 0.5F);
        Models.part("thing." + id, () -> build(id));
        uni("tint", 0, 0, 0, 0);
        float[] m = MARK.get(id);
        if (m != null && !mark.isEmpty()) {
            glTranslatef(m[0], m[1], m[2]);
            glRotatef(m[3], 0, 1, 0);
            glRotatef(m[4], 1, 0, 0);
            if (lit) uni("emit", 1);
            Models.part("mark." + id + mark + lit, () -> words(mark, lit ? 0xffd070 : (int) m[6], m[5]));
            uni("emit", 0);
        }
        Stage.unport();
    }

    /** The thing itself, for the one who has set the place: it flies. */
    static void model(String id) {
        if (known(id)) Models.part("thing." + id, () -> build(id));
    }

    /** The picture of a worn thing in its own colour. */
    static String look(com.google.gson.JsonObject g) {
        if (g.has("m") && g.getAsJsonArray("m")
            .size() > 0) {
            StringBuilder b = new StringBuilder(g.get("b")
                .getAsString());
            for (com.google.gson.JsonElement e : g.getAsJsonArray("m")) b.append('+')
                .append(e.getAsJsonObject()
                    .get("b")
                    .getAsString());
            return b.toString();
        }
        String id = g.get("b")
            .getAsString() + "."
            + g.get("u")
                .getAsInt() % 6;
        return ART.containsKey(id) ? id : g.get("b")
            .getAsString();
    }

    static void icon(String id, float x, float y, float s, float turn) {
        known(id);
        float[] v = VIEW.get(id);
        if (id.startsWith("prop.")) draw(id, x, y, s, s, turn, 0, 1.12F, "", false);
        else if (v != null) draw(id, x, y, s, s, v[0] + turn, v[1], 1.12F, "", false);
        else Icons.draw(id, x, y, s, 1);
    }

    /** The same model for the hand; the fist is where the matrix stands. */
    static void raw(String id) {
        if (known(id)) build(id);
    }

    static float yaw(String id) {
        known(id);
        return VIEW.containsKey(id) ? VIEW.get(id)[0] : 0;
    }

    /** Where the mark is in the window: centre x y and half the width, or null when it looks away. */
    static float[] mark(String id, float x, float y, float w, float h, float yaw, float pitch, float zoom) {
        float[] m = MARK.get(id), v = VIEW.get(id);
        if (m == null) return null;
        double[] p = turn(m[0] * v[3], m[1] * v[3], m[2] * v[3], v[2], yaw, pitch);
        double a = Math.toRadians(m[3]), b = Math.toRadians(m[4]);
        double[] n = turn(Math.sin(a) * Math.cos(b), -Math.sin(b), Math.cos(a) * Math.cos(b), v[2], yaw, pitch);
        double d = 3.1 / zoom, look = -n[0] * p[0] - n[1] * p[1] + n[2] * (d - p[2]);
        if (look < 0.25 * d) return null;
        double f = h / 2 / Math.tan(Math.toRadians(15)) / (d - p[2]);
        return new float[] { (float) (x + w / 2 + p[0] * f), (float) (y + h / 2 - p[1] * f), (float) (m[5] * v[3] * f / 2) };
    }

    private static double[] turn(double x, double y, double z, double roll, double yaw, double pitch) {
        double r = Math.toRadians(roll), a = Math.toRadians(yaw), b = Math.toRadians(pitch), x1 = x * Math.cos(r) - y * Math.sin(r), y1 = x * Math.sin(r) + y * Math.cos(r);
        double x2 = x1 * Math.cos(a) + z * Math.sin(a), z2 = -x1 * Math.sin(a) + z * Math.cos(a);
        return new double[] { x2, y1 * Math.cos(b) - z2 * Math.sin(b), y1 * Math.sin(b) + z2 * Math.cos(b) };
    }
}
