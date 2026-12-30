package com.larper.wod.client;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

/**
 * What is fixed to a weapon, and where. The words are those of Things: pieces divided by ";". "pistol+silencer" is the pistol without the
 * pieces that begin with "?place", and every part at the place of its own. The same model is turned in the hands, worn and held.
 */
final class Rigs {

    /** Of guns: how big a metre is, the point the fist holds, then places: x, y and the slope. A new gun needs a line here and a picture in Things. */
    private static final Map<String, float[]> HAND = new HashMap<>();
    private static final Map<String, Map<String, float[]>> AT = new HashMap<>();
    /** Parts of guns, drawn from their foot; parts of blades and clubs grow with the thing they are on. */
    private static final Map<String, String> PIECE = new HashMap<>();

    private static void gun(String id, double size, double x, double y, String at) {
        HAND.put(id, new float[] { (float) size, (float) x, (float) y });
        places(id, at);
    }

    /** head: x, foot, radius, length. edge: from x y to x y. wrap: foot, length, radius. */
    private static void club(String id, double size, double y, String at) {
        HAND.put(id, new float[] { (float) size, 0, (float) y });
        places(id, at);
    }

    private static void places(String id, String at) {
        Map<String, float[]> m = new HashMap<>();
        for (String s : at.split(",")) {
            String[] p = s.trim()
                .split(" ");
            float[] f = new float[p.length - 1];
            for (int i = 0; i < f.length; i++) f[i] = Float.parseFloat(p[i + 1]);
            m.put(p[0], f);
        }
        AT.put(id, m);
    }

    static {
        gun("pistol", 0.38, -0.2, -0.2, "muzzle .43 .13, sight .02 .2, mag -.235 -.4 -14, stock -.3 .03, grip -.19 -.2 -14");
        gun("revolver", 0.38, -0.28, -0.24, "sight -.04 .245, grip -.285 -.24 -20");
        gun("uzi", 0.44, -0.02, -0.16, "muzzle .53 .11, sight .14 .22, mag -.02 -.24, stock -.3 .06");
        gun("smg", 0.46, -0.21, -0.16, "muzzle .57 .11, sight .06 .2, mag .1 .02, stock -.38 .1, grip .28 .03");
        gun("tommy", 0.62, -0.25, -0.2, "muzzle .8 .105, mag .12 .03, stock -.865 -.08 12, grip .44 .05");
        gun("shotgun", 0.62, -0.32, -0.02, "muzzle .7 .13, sight -.12 .16, mag -.14 .08, stock -.77 -.08 14");
        gun("sawn", 0.44, -0.27, -0.14, "muzzle .58 .12, mag -.12 .07, grip -.27 -.16 -28");
        gun("auto", 0.6, -0.12, -0.1, "muzzle .76 .108, sight -.02 .21, mag .12 .04, stock -.7 -.02, grip .4 .04");
        gun("rifle", 0.68, -0.14, -0.07, "muzzle .78 .1, sight .06 .14, mag .06 .02, stock -.69 -.09 -8");
        gun("dragon", 0.56, -0.28, -0.03, "muzzle .75 .12, mag -.18 .08, stock -.78 -.1 14");
        gun("crossbow", 0.5, -0.27, -0.13, "sight -.1 .09, mag .12 -.05, stock -.71 -.02");
        club("bat", 0.67, -0.46, "head 0 .1 .075 .42, wrap -.6 .26 .045");
        club("hammer", 0.52, -0.42, "head 0 -.06 .045 .2, wrap -.6 .24 .055");
        club("sledge", 0.76, -0.42, "head 0 .06 .05 .22, wrap -.7 .28 .06");
        club("cane", 0.56, 0.5, "head 0 .5 .05 .12, wrap .1 .3 .036");
        club("blade", 0.44, -0.36, "edge .058 -.12 .045 .3, wrap -.5 .3 .05");
        club("dagger", 0.46, -0.36, "edge .05 -.13 .038 .25, wrap -.48 .26 .044");
        club("katana", 0.76, -0.52, "edge .032 -.33 .028 .23, wrap -.7 .3 .042");
        club("sword", 0.76, -0.54, "edge .05 -.33 .04 .42, wrap -.66 .24 .045");
        club("machete", 0.62, -0.54, "edge .056 -.36 .094 .18, wrap -.66 .26 .054");
        club("axe", 0.7, -0.46, "edge .262 .19 .262 .57, wrap -.6 .2 .055");
        club("fireaxe", 0.78, -0.44, "edge .282 .19 .282 .61, wrap -.72 .2 .055");
        places("knuckles", "head 0 .24 0 0");

        String x = "@ 0 0 -90;o ";
        PIECE.put("bottle", x + "cloth 2a50a0 -.05 0 0 .07 .07 .1 8;" + x + "white 8aa4b0 .03 0 0 .05 .105 .09 10;" + x + "white 9ab4c0 .12 0 0 .105 .105 .26 10;" + x + "white 3a70c0 .18 0 0 .108 .108 .1 10;" + x + "white e8e4dc .38 0 0 .1 .08 .04 10;" + x + "white 14100e .42 0 0 .03 .03 .003 8");
        PIECE.put("silencer", x + "metal 24242a -.02 0 0 .066 .066 .44 10;" + x + "metal 4a4a54 .02 0 0 .071 .071 .05 10;" + x + "metal 4a4a54 .34 0 0 .071 .071 .03 10;" + x + "white 0a080a .42 0 0 .03 .03 .003 8");
        PIECE.put("brake", x + "metal 50505a -.02 0 0 .055 .06 .22 8;white 0a080a .04 -.07 0 .022 .14 .07;white 0a080a .09 -.07 0 .022 .14 .07;white 0a080a .14 -.07 0 .022 .14 .07;" + x + "white 0a080a .2 0 0 .028 .028 .003 8");
        PIECE.put("choke", x + "metal 8a7038 -.04 -.01 0 .075 .075 .06 8;" + x + "metal 5a5a64 .02 -.01 0 .07 .055 .16 8;" + x + "white 0a080a .18 -.01 0 .036 .036 .003 8");
        PIECE.put("laser", "metal 2a2a30 0 -.01 0 .1 .05 .06;" + x + "metal b89a48 -.1 .07 0 .036 .036 .22 8;" + x + "white ff2828 .12 .07 0 .024 .024 .008 6;metal 2a2a30 -.02 .1 0 .03 .02 .02");
        PIECE.put("redsight", "metal 24242a 0 -.01 0 .24 .05 .075;metal 2e2e36 -.06 .04 0 .1 .035 .06;metal 2a2a30 .06 .04 .04 .05 .14 .012;metal 2a2a30 .06 .04 -.04 .05 .14 .012;metal 2a2a30 .06 .175 0 .05 .015 .092;white 7a2a34 .06 .045 0 .006 .13 .068;white ff3838 .055 .1 0 .012 .02 .02");
        PIECE.put("scope", x + "metal 24242a -.24 .11 0 .042 .042 .46 8;" + x + "metal 2e2e36 .14 .11 0 .05 .068 .1 8;" + x + "metal 2e2e36 .24 .11 0 .068 .068 .05 8;" + x + "white 4a7898 .288 .11 0 .056 .056 .004 8;" + x + "metal 2e2e36 -.3 .11 0 .058 .05 .09 8;metal 3a3a42 -.1 -.01 0 .05 .1 .05;metal 3a3a42 .08 -.01 0 .05 .1 .05;metal 3a3a42 0 .14 0 .05 .05 .05;metal 3a3a42 0 .09 .05 .05 .04 .04");
        PIECE.put("longmag", "metal 2c2c34 0 -.42 0 .13 .44 .075;metal 4a4a54 0 -.34 0 .135 .014 .08;metal 4a4a54 0 -.26 0 .135 .014 .08;metal 4a4a54 0 -.18 0 .135 .014 .08;leather 1a1618 .01 -.46 0 .17 .05 .09;white b09040 .068 -.3 0 .004 .16 .03");
        PIECE.put("drum", x + "metal 32323a -.16 -.3 0 .3 .3 .3 14;" + x + "metal 5a5a64 .14 -.3 0 .25 .23 .02 14;" + x + "metal 5a5a64 -.18 -.3 0 .23 .25 .02 14;" + x + "metal 8a7038 .16 -.3 0 .06 .05 .03 8;metal 8a7038 .19 -.38 0 .02 .16 .04;metal 2a2a30 0 -.06 0 .16 .1 .09");
        StringBuilder b = new StringBuilder("leather 3a2418 0 -.05 .055 .4 .1 .025");
        for (int i = 0; i < 6; i++) b.append(f(";o white %s %.3f -.055 .085 .026 .026 .12 6;o white b89a48 %.3f -.075 .085 .028 .028 .03 6", i == 3 ? "c8b89a" : "a82020", -0.16 + i * 0.064, -0.16 + i * 0.064));
        PIECE.put("saddle", b.toString());
        PIECE.put("quiver", "metal 4a4238 0 -.17 0 .36 .17 .12;metal 6a604c 0 -.03 0 .38 .02 .13;leather 2a1a14 0 -.18 0 .06 .19 .125;white a8b0bc .2 -.06 .03 .06 .03 .03;white a8b0bc .2 -.06 -.03 .06 .03 .03;white a8b0bc .2 -.12 0 .06 .03 .03");
        PIECE.put("foldstock", "metal 3a3a42 -.02 -.05 0 .07 .1 .09;metal 5a5a64 -.24 .02 .03 .44 .022 .022;metal 5a5a64 -.24 .02 -.03 .44 .022 .022;@ 0 0 20;metal 5a5a64 -.25 -.1 0 .42 .022 .03;leather 1a1618 -.46 -.2 0 .035 .26 .09;metal 3a3a42 -.24 .015 0 .03 .03 .09");
        PIECE.put("pad", "metal 8a8c94 .0 -.11 0 .02 .22 .1;" + x + "metal b0b4bc -.05 -.05 0 .03 .03 .05 6;" + x + "metal b0b4bc -.05 .05 0 .03 .03 .05 6;leather 14100e -.08 -.13 0 .06 .26 .12;leather 2a2420 -.115 -.12 0 .02 .24 .11");
        PIECE.put("foregrip", "metal 3a3a42 0 -.05 0 .14 .05 .07;leather 1e1a1c 0 -.3 0 .075 .27 .075 .09 .08;leather 34302e 0 -.24 0 .09 .015 .09;leather 34302e 0 -.18 0 .092 .015 .092;leather 34302e 0 -.12 0 .094 .015 .094;metal 8a7038 0 -.32 0 .085 .025 .085");
        String z = "white %s 0 -.16 %.3f .11 .3 .014;white c8a050 0 .0 %.3f .035 .035 .01;white 8a8078 .02 -.13 %.3f .006 .16 .004";
        PIECE.put("pearl", f(z, "e8e0d8", 0.058, 0.064, 0.066) + ";" + f(z, "e8e0d8", -0.058, -0.064, -0.066));
    }

    private static String f(String s, Object... v) {
        return String.format(Locale.ROOT, s, v);
    }

    /** Barbs or wire go round something of this radius, from the foot up. */
    private static String wire(double x, double y, double r, double l) {
        StringBuilder b = new StringBuilder();
        int n = 40;
        double turns = 5, step = Math.PI * 2 * turns / n, chord = 2 * r * Math.sin(step / 2) * 1.15;
        for (int i = 0; i < n; i++) {
            double a = i * step, m = a + step / 2;
            b.append(f(";@ %.1f %.1f 0;metal %s %.3f %.3f %.3f .014 %.3f .014", 90 - Math.toDegrees(Math.atan2(l / n, chord)), Math.toDegrees(m) + 90, i % 3 == 0 ? "8a6a58" : "a0a4ac", x + Math.sin(a) * r, y + l * i / n, Math.cos(a) * r, chord));
            if (i % 3 == 1) b.append(f(";@ 60 %.1f 0;metal c0c4cc %.3f %.3f %.3f .016 .075 .016 .002 .002;@ 120 %.1f 0;metal c0c4cc %.3f %.3f %.3f .016 .06 .016 .002 .002", Math.toDegrees(a), x + Math.sin(a) * r, y + l * i / n, Math.cos(a) * r, Math.toDegrees(a), x + Math.sin(a) * r, y + l * i / n, Math.cos(a) * r));
        }
        return b.substring(1);
    }

    private static String cog(double x, double y, double z, double r) {
        StringBuilder b = new StringBuilder(f("@ 90 0 0;o metal 9a9ea8 %.3f %.3f %.3f %.3f %.3f .03 16;@ 90 0 0;o white 1a1618 %.3f %.3f %.3f %.3f %.3f .003 12;@ 90 0 0;o metal b0b4bc %.3f %.3f %.3f %.3f %.3f .006 8", x, y, z, r, r, x, y, z + 0.03, r * 0.72, r * 0.72, x, y, z + 0.032, r * 0.34, r * 0.34));
        for (int i = 0; i < 16; i++) b.append(f(";@ 0 0 %.1f;metal 9a9ea8 %.3f %.3f %.3f .05 .05 .026 .016 .02", -i * 22.5, x + Math.sin(i * Math.PI / 8) * r * 0.97, y + Math.cos(i * Math.PI / 8) * r * 0.97, z + 0.015));
        for (int i = 0; i < 5; i++) b.append(f(";@ 0 0 %.1f;metal a8acb4 %.3f %.3f %.3f .035 %.3f .008", -i * 72F, x, y, z + 0.034, r * 0.8));
        return b.toString();
    }

    /** Rounds of tape or cord on a handle. */
    private static String wrap(double y, double l, double r, String a, String c, int n) {
        StringBuilder b = new StringBuilder();
        for (int i = 0; i < n; i++) b.append(f(";@ 0 0 %d;cloth %s 0 %.3f 0 %.3f %.3f %.3f", i % 2 == 0 ? 7 : -5, i % 2 == 0 ? a : c, y + l * i / n, r * 2.3, l / n * 1.1, r * 2.1));
        return b.substring(1);
    }

    private static String rig(String on, String part, String place) {
        float[] p = AT.getOrDefault(on, new HashMap<>())
            .get(place);
        if (p == null) return "";
        String piece = PIECE.get(part);
        if (piece != null) return f("[ %.3f %.3f %.1f %.3f;", p[0], p[1], p.length > 2 ? p[2] : 0, 0.42 / HAND.get(on)[0]) + piece + ";]";
        double dx = p.length > 3 ? p[2] - p[0] : 0, dy = p.length > 3 ? p[3] - p[1] : 0, l = Math.hypot(dx, dy), turn = -Math.toDegrees(Math.atan2(dx, dy));
        StringBuilder b = new StringBuilder();
        switch (part) {
            case "nails":
                for (int i = 0; i < 16; i++) b.append(f(";@ %d %d 0;metal %s 0 %.3f 0 .018 %.3f .018 .008 .008", 78 + i * 7 % 24, i * 137 % 360, i % 4 == 0 ? "8a5a40" : "b4b0a8", p[1] + p[3] * i / 16, p[2] + 0.12));
                return b.substring(1);
            case "wire":
                return wire(p[0], p[1], p[2] + 0.018, p[3]);
            case "cog":
                return cog(p[0], p[1] + p[3] * (on.equals("bat") ? 0.75 : 0.9), p[2] + 0.01, on.equals("sledge") ? 0.13 : 0.17) + f(";metal 4a4a52 0 %.3f 0 .06 .05 %.3f", p[1] + p[3] * (on.equals("bat") ? 0.7 : 0.8), p[2] * 2 + 0.05);
            case "studs":
                if (on.equals("cane")) for (int i = 0; i < 8; i++) b.append(f(";@ 90 %d 0;metal b0b4bc 0 %.3f 0 .035 .15 .035 .004 .004", i * 45, 0.58 + i % 2 * 0.05));
                else for (int i = 0; i < 4; i++) b.append(f(";@ 0 0 %d;metal b0b4bc %.2f %.2f 0 .07 .2 .07 .004 .004;metal 8a5a40 %.2f %.2f 0 .1 .03 .09", 9 - i * 6, -0.33 + i * 0.22, i % 3 == 0 ? 0.22 : 0.27, -0.33 + i * 0.22, i % 3 == 0 ? 0.21 : 0.26));
                return b.substring(1);
            case "whet": // a fresh edge, and the stone on a cord
                return f("@ 0 0 %.1f;white f4faff %.3f %.3f 0 .03 %.3f .03 .016 .018;@ 0 0 8;leather 5a3a24 .03 %.3f .04 .012 .16 .012;stone 8a8c90 .045 %.3f .04 .07 .13 .04", turn, p[0], p[1], l, HAND.get(on)[2] - 0.32, HAND.get(on)[2] - 0.42);
            case "silver":
                return f("@ 0 0 %.1f;white ffffff %.3f %.3f 0 .034 %.3f .032 .02 .02;@ 0 0 %.1f;white d8dce8 0 %.3f 0 .02 %.3f .04 .01 .03", turn, p[0], p[1], l, turn, p[1], l * 0.95);
            case "saw":
                int n = (int) (l / 0.055);
                b.append(f(";@ 0 0 %.1f;metal 8a8078 %.3f %.3f 0 .05 %.3f .034", turn, p[0] - 0.01, p[1], l));
                for (int i = 0; i < n; i++) b.append(f(";@ 0 0 %.1f;metal b8bcc4 %.3f %.3f 0 .05 .075 .022 .004 .01", turn - 104, p[0] + 0.01 + dx * (i + 0.5) / n, p[1] + dy * (i + 0.5) / n));
                for (int i = 0; i < 3; i++) b.append(f(";metal d0b060 %.3f %.3f 0 .025 .025 .05", p[0] - 0.012 + dx * (i + 0.5) / 3, p[1] + dy * (i + 0.5) / 3));
                return b.substring(1);
            case "tape":
                return wrap(p[0], p[1], p[2], "2a5ad0", "1e46a8", 6);
            case "braid":
                return wrap(p[0], p[1], p[2], "18141a", "6a5030", 9) + f(";leather 18141a %.3f %.3f 0 .014 .16 .014;leather 6a5030 %.3f %.3f 0 .035 .05 .035", p[2] + 0.01, p[0] - 0.13, p[2] + 0.01, p[0] - 0.16);
            default:
                return "";
        }
    }

    /** The whole weapon by its name with the parts. */
    static String art(String id, String bare) {
        String[] p = id.split("\\+");
        String taken = " ";
        StringBuilder b = new StringBuilder();
        for (int i = 1; i < p.length; i++) {
            String at = com.larper.wod.game.Story.str(com.larper.wod.game.Story.obj("gear", p[i]), "mod"), s = rig(p[0], p[i], at);
            taken += at + " ";
            if (!s.isEmpty()) b.append(';')
                .append(s);
        }
        StringBuilder a = new StringBuilder();
        for (String s : bare.split(";")) {
            s = s.trim();
            if (s.startsWith("?")) {
                int k = s.indexOf(' ');
                if (taken.contains(" " + s.substring(1, k) + " ")) continue;
                s = s.substring(k + 1);
            }
            a.append(a.length() > 0 ? ";" : "")
                .append(s);
        }
        return a.append(b)
            .toString();
    }

    /** The picture of the part alone. */
    static String alone(String part, double x, double y) {
        return f("[ %.3f %.3f 0 1;", -x, -y) + PIECE.get(part) + ";]";
    }

    static String coil() {
        return wire(0, -0.16, 0.36, 0.12) + ";" + wire(0, -0.04, 0.32, 0.12);
    }

    static String sprocket() {
        return cog(0, 0, 0, 0.44);
    }

    /** For the tests: every weapon with something in every place. */
    static java.util.List<String> samples() {
        java.util.List<String> l = new java.util.ArrayList<>();
        for (String w : AT.keySet()) for (int k = 0; k < 2; k++) {
            StringBuilder b = new StringBuilder(w);
            for (String p : com.larper.wod.game.Gear.places(w)) {
                java.util.List<String> fit = new java.util.ArrayList<>();
                for (Map.Entry<String, com.google.gson.JsonElement> e : com.larper.wod.game.Story.ROOT.getAsJsonObject("gear")
                    .entrySet()) if (com.larper.wod.game.Gear.suits(e.getKey(), w) && com.larper.wod.game.Story.str(e.getValue()
                        .getAsJsonObject(), "mod")
                        .equals(p)) fit.add(e.getKey());
                b.append('+')
                    .append(fit.get(k * 2 % fit.size()));
            }
            l.add(b.toString());
        }
        return l;
    }

    static float[] hand(String id) {
        return HAND.get(id);
    }

    static boolean gun(String id) {
        return !AT.get(id)
            .containsKey("wrap");
    }
}
