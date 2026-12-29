package com.larper.wod.client;

import java.awt.image.BufferedImage;
import java.util.Random;

/** Textures are painted by code, 64 x 64 and few colours, the way an old console would have them. */
final class Paint {

    private static final int N = 64;

    private static int rgb(float r, float g, float b) {
        return 0xFF000000 | c(r) << 16 | c(g) << 8 | c(b);
    }

    private static int c(float v) {
        return Math.max(0, Math.min(255, Math.round(v / 12) * 12));
    }

    /** Smooth tiling noise, 0..1. */
    private static float[] noise(Random r, int cells) {
        float[] g = new float[cells * cells], o = new float[N * N];
        for (int i = 0; i < g.length; i++) g[i] = r.nextFloat();
        for (int y = 0; y < N; y++) for (int x = 0; x < N; x++) {
            float fx = x * cells / (float) N, fy = y * cells / (float) N;
            int a = (int) fx, b = (int) fy, a1 = (a + 1) % cells, b1 = (b + 1) % cells;
            fx -= a;
            fy -= b;
            o[y * N + x] = (g[b * cells + a] * (1 - fx) + g[b * cells + a1] * fx) * (1 - fy) + (g[b1 * cells + a] * (1 - fx) + g[b1 * cells + a1] * fx) * fy;
        }
        return o;
    }

    static BufferedImage make(String name) {
        if (name.startsWith("face:")) return face(name.substring(5));
        Random r = new Random(name.hashCode());
        float[] big = noise(r, 6), mid = noise(r, 16), fine = noise(r, 32);
        BufferedImage im = new BufferedImage(N, N, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < N; y++) for (int x = 0; x < N; x++) {
            int i = y * N + x;
            float n = big[i] * 0.45F + mid[i] * 0.35F + fine[i] * 0.4F - 0.6F; // about -0.6..0.6
            float k = 1 + n * 0.55F, v = 0;
            int p;
            switch (name) {
                case "asphalt":
                    v = 62 * k + (fine[i] > 0.86F ? 26 : 0) - (Math.abs(big[i] - 0.5F) < 0.012F ? 26 : 0);
                    p = rgb(v, v, v * 1.12F);
                    break;
                case "sidewalk":
                    v = (x % 32 < 1 || y % 32 < 1 ? 48 : 104) * k;
                    p = rgb(v, v * 0.97F, v * 0.95F);
                    break;
                case "brick": {
                    int row = y / 8, bx = (x + (row % 2) * 8) % N;
                    boolean gap = y % 8 == 0 || bx % 16 == 0;
                    float t = ((row * 7 + bx / 16 * 13) % 5) * 7;
                    p = gap ? rgb(40, 36, 38) : rgb((104 + t) * k, (46 + t * 0.6F) * k, (42 + t * 0.5F) * k);
                    break;
                }
                case "ruin":
                case "stone":
                case "gothic": {
                    int h = name.equals("gothic") ? 32 : 16, row = y / h, bx = (x + row % 2 * h) % N;
                    boolean gap = y % h < 1 || bx % (h * 2) < 1;
                    v = (gap ? 34 : 92 + (row * 5 + bx / (h * 2) * 11) % 4 * 8) * k;
                    float moss = name.equals("ruin") && big[i] > 0.62F ? 16 : 0;
                    p = name.equals("gothic") ? rgb(v * 0.8F, v * 0.68F, v * 0.8F) : rgb(v - moss, v + moss * 0.4F, v * 1.02F - moss);
                    break;
                }
                case "club": {
                    boolean a = (x / 32 + y / 32) % 2 == 0;
                    v = x % 32 == 0 || y % 32 == 0 ? 20 : a ? 60 : 36;
                    p = rgb(v * k * 1.2F, v * k * 0.8F, v * k * 1.35F);
                    break;
                }
                case "concrete":
                case "roof":
                    v = (name.equals("roof") ? 74 : 96) * k - (Math.abs(mid[i] - 0.5F) < 0.01F ? 18 : 0) - (name.equals("roof") && y % 32 == 0 ? 22 : 0);
                    p = rgb(v, v, v * 1.05F);
                    break;
                case "carpet": {
                    boolean orn = Math.abs(x % 32 - 16) + Math.abs(y % 32 - 16) == 11 || Math.abs(x % 32 - 16) + Math.abs(y % 32 - 16) < 3;
                    p = orn ? rgb(142 * k, 96 * k, 48 * k) : rgb(104 * k, 22 * k, 30 * k);
                    break;
                }
                case "plaster":
                    v = 118 * k;
                    p = y > 40 ? rgb(v * 0.62F, v * 0.75F, v * 0.68F) : y == 40 ? rgb(50, 50, 48) : rgb(v, v * 0.98F, v * 0.88F);
                    break;
                case "velvet":
                    v = 60 + 46 * (float) Math.sin(x * Math.PI / 8);
                    p = rgb(v * 1.3F * k, v * 0.22F, v * 0.35F);
                    break;
                case "wood":
                case "planks":
                    v = ((x / 16 * 37 % 5) * 6 + 66 + 26 * (float) Math.sin(y * 0.25F + mid[i] * 7)) * (x % 16 == 0 ? 0.4F : 1) * k;
                    p = name.equals("wood") ? rgb(v * 1.15F, v * 0.72F, v * 0.46F) : rgb(v, v * 0.86F, v * 0.72F);
                    break;
                case "metal":
                    v = (x % 32 < 2 || y % 32 < 2 ? 52 : (x % 32 == 5 || x % 32 == 28) && (y % 32 == 5 || y % 32 == 28) ? 150 : 98) * k;
                    p = big[i] > 0.68F ? rgb(v * 1.1F, v * 0.68F, v * 0.45F) : rgb(v * 0.92F, v, v * 1.08F);
                    break;
                case "stairs":
                    v = x % 12 < 3 ? 128 : 58 + x % 12 * 3;
                    p = rgb(v * k, v * k, v * k * 1.05F);
                    break;
                case "tile":
                case "tilewall":
                case "metro": {
                    int s = name.equals("metro") ? 32 : 16;
                    boolean gap = x % s == 0 || y % s == 0;
                    v = (gap ? 58 : name.equals("metro") ? 78 : 138) * (0.9F + n * 0.4F) - (big[i] > 0.66F ? 34 : 0);
                    p = rgb(v * 0.92F, v, v * 0.92F);
                    break;
                }
                case "gravel":
                    v = 70 * k + (fine[i] > 0.6F ? 30 : -10);
                    p = x % 32 > 26 && y % 32 > 3 && y % 32 < 28 ? rgb(66, 50, 38) : rgb(v, v * 0.94F, v * 0.86F);
                    break;
                case "grass":
                    v = 58 * k + (fine[i] > 0.7F ? 22 : 0);
                    p = rgb(v * 0.72F, v * 0.92F, v * 0.7F);
                    break;
                case "dirt":
                    v = 74 * k;
                    p = rgb(v * 1.05F, v * 0.86F, v * 0.7F);
                    break;
                case "water":
                    v = 62 + 70 * (float) Math.max(0, Math.sin(y * 0.4F + mid[i] * 6) - 0.6F);
                    p = rgb(v * 0.6F, v * 0.95F, v * 1.2F);
                    break;
                case "helipad": {
                    float dx = x - 31.5F, dy = y - 31.5F;
                    v = 80 * k;
                    p = x < 3 || y < 3 ? rgb(170 * k, 150 * k, 40) : rgb(v, v, v);
                    break;
                }
                case "bark":
                    v = 62 * k + 22 * (float) Math.sin(x * 0.8F + big[i] * 8);
                    p = rgb(v, v * 0.9F, v * 0.84F);
                    break;
                case "glass": { // gothic window: lead lines over the night sky
                    boolean lead = x % 16 < 2 || (x + y) % 32 < 2 || (x - y + 64) % 32 < 2;
                    p = lead ? rgb(24, 22, 28) : (x / 16 + y / 16) % 3 == 0 ? rgb(170, 60, 70) : (x / 16 + y / 16) % 3 == 1 ? rgb(90, 110, 190) : rgb(120, 130, 170);
                    break;
                }
                case "city": // facades with some lit windows
                    v = x % 8 > 2 && y % 8 > 2 ? r.nextInt(100) : 0;
                    boolean lit = (x / 8 * 91 + y / 8 * 57 + (x / 8) * (y / 8) * 13) % 7 < 2;
                    p = x % 8 > 2 && y % 8 > 2 ? lit ? rgb(236, 190, 96) : rgb(38, 42, 62) : rgb(26, 27, 38);
                    break;
                case "leather":
                    v = 190 * (0.8F + n * 0.5F) + (Math.abs(mid[i] - 0.5F) < 0.03F ? 60 : 0) - (Math.abs(x - 32) < 2 ? 90 : 0);
                    p = rgb(v, v, v);
                    break;
                case "coat":
                    v = 205 * (0.85F + n * 0.4F) - (Math.abs(x - 32) < 1 ? 110 : 0) - (Math.abs(x - 26) < 2 && y % 16 < 3 ? -40 : 0);
                    p = rgb(v, v, v);
                    break;
                case "suit": // shirt, tie and lapels on the chest
                    v = 200 * (0.9F + n * 0.25F);
                    float half = (64 - y) * 0.24F;
                    p = Math.abs(x - 32) < 3 && y < 46 ? 0xFF781428 : Math.abs(x - 32) < half ? rgb(222, 218, 214) : Math.abs(Math.abs(x - 32) - half) < 2.5F ? rgb(v * 0.6F, v * 0.6F, v * 0.6F) : rgb(v, v, v);
                    break;
                case "armor": // vest with a cross
                    v = 190 * (0.85F + n * 0.4F) - (y % 14 < 2 ? 70 : 0);
                    p = Math.abs(x - 32) < 3 && y > 12 && y < 42 || Math.abs(y - 21) < 3 && Math.abs(x - 32) < 11 ? rgb(236, 226, 190) : rgb(v, v, v);
                    break;
                case "anarch": // red A in a circle
                    float d = (float) Math.hypot(x - 32, y - 28);
                    v = 190 * (0.8F + n * 0.5F);
                    p = Math.abs(d - 16) < 2.2F || Math.abs(Math.abs(x - 32) - (y - 10) * 0.32F) < 2 && y > 10 && y < 46 || Math.abs(y - 32) < 2 && Math.abs(x - 32) < 10 ? rgb(226, 30, 34) : rgb(v, v, v);
                    break;
                case "flesh": {
                    float vein = Math.abs(mid[i] - 0.5F) < 0.035F ? 1 : 0, wet = fine[i] > 0.88F ? 40 : 0;
                    v = 170 * (0.8F + n * 0.7F) + 26 * (float) Math.sin(y * 0.4F + big[i] * 9);
                    p = rgb(v * 1.15F + wet - vein * 50, v * 0.72F + wet - vein * 60, v * 0.7F + wet - vein * 10);
                    break;
                }
                case "gut": { // wet dark floor
                    v = 92 * (0.85F + n * 0.5F) + 16 * (float) Math.sin(y * 0.4F + big[i] * 8) + (Math.abs(mid[i] - 0.5F) < 0.02F ? 22 : 0);
                    p = rgb(v, v * 0.6F, v * 0.62F);
                    break;
                }
                case "bone":
                    v = 200 * k - (Math.abs(big[i] - 0.5F) < 0.02F ? 60 : 0);
                    p = rgb(v, v * 0.94F, v * 0.8F);
                    break;
                case "white":
                    p = -1;
                    break;
                default: // cloth, skin, fur: grey, coloured by the vertices
                    v = (name.equals("fur") ? 150 + 90 * (fine[i] - 0.4F) + 30 * (float) Math.sin(y * 0.9F + mid[i] * 6) : 212 * (0.86F + n * 0.4F)) - (name.equals("cloth") && y > 50 ? (y - 50) * 4 : 0);
                    p = rgb(v, v, v);
            }
            im.setRGB(x, y, p);
        }
        return im;
    }

    /** eyes[,brow][,scar][,beard][,fangs][,glasses][,stitches][,mask]; the skin itself is coloured by the vertices. */
    private static BufferedImage face(String spec) {
        BufferedImage im = new BufferedImage(32, 32, BufferedImage.TYPE_INT_ARGB);
        Random r = new Random(spec.hashCode());
        String[] a = spec.split(",");
        int eye = 0xFF000000 | Integer.parseInt(a[0], 16);
        for (int y = 0; y < 32; y++) for (int x = 0; x < 32; x++) {
            float v = 216 + r.nextInt(18) - Math.abs(x - 15.5F) * 3.2F - (y > 24 ? (y - 24) * 5 : 0);
            if (y > 11 && y < 18 && (Math.abs(x - 9.5F) < 4 || Math.abs(x - 21.5F) < 4)) v -= 74; // sunken eyes
            if (y > 19 && y < 25 && (x < 8 || x > 23)) v -= 48; // hollow cheeks
            if (x == 17 && y > 12 && y < 21) v -= 52; // nose shadow
            if (y == 21 && x > 13 && x < 18) v -= 80;
            im.setRGB(x, y, rgb(v, v, v));
        }
        for (int s = 0; s < 2; s++) for (int x = 0; x < 4; x++) {
            int e = s == 0 ? 8 + x : 20 + x;
            im.setRGB(e, 15, x == 0 || x == 3 ? rgb(30, 22, 26) : eye);
            im.setRGB(e, 14, x == 1 || x == 2 ? eye : rgb(30, 22, 26));
            im.setRGB(e, 11 + (s == 0 ? 3 - x : x) / 2 * -1 + 1, rgb(28, 22, 24));
        }
        for (int x = 11; x < 21; x++) im.setRGB(x, 25, rgb(74, 24, 30));
        for (String t : a) switch (t) {
            case "scar":
                for (int i = 0; i < 13; i++) im.setRGB(20 + i / 4, 10 + i, rgb(150, 60, 62));
                break;
            case "beard":
                for (int y = 21; y < 32; y++) for (int x = 4; x < 28; x++) if ((y > 26 || y < 24 || x < 10 || x > 21) && (y > 22 || x < 8 || x > 23) && r.nextInt(6) > 0) im.setRGB(x, y, rgb(56, 46, 42));
                break;
            case "fangs":
                for (int x = 10; x < 22; x++) for (int y = 24; y < 28; y++) im.setRGB(x, y, rgb(50, 8, 12));
                for (int y = 24; y < 28; y++) {
                    im.setRGB(12, y, rgb(240, 236, 220));
                    im.setRGB(19, y, rgb(240, 236, 220));
                }
                break;
            case "stitches":
                for (int y = 4; y < 30; y++) im.setRGB(24, y, rgb(90, 30, 34));
                for (int y = 5; y < 30; y += 4) for (int x = 22; x < 27; x++) im.setRGB(x, y, rgb(60, 24, 28));
                break;
            case "mask":
                for (int y = 18; y < 32; y++) for (int x = 0; x < 32; x++) im.setRGB(x, y, y == 18 ? rgb(20, 20, 24) : rgb(52, 54, 62));
                break;
            case "lips":
                for (int x = 12; x < 20; x++) for (int y = 24; y < 27; y++) im.setRGB(x, y, rgb(168, 20, 44));
                break;
            default:
        }
        return im;
    }
}
