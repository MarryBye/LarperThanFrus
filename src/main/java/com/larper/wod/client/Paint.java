package com.larper.wod.client;

import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Random;

/** Textures are painted by code, 64 x 64 and 24 colours, the way an old console would have them; the relief and the roughness for the light of today are read from the same picture. */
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

    /** Colours in a picture. */
    private static final int SHADES = 24;

    static BufferedImage make(String name) {
        if (name.startsWith("face:")) return face(name.substring(5));
        if (name.startsWith("pane:")) return pane(name.substring(5));
        BufferedImage im = plain(name);
        return name.equals("white") ? im : age(name, im);
    }

    private static float[] light(BufferedImage im) {
        int w = im.getWidth(), h = im.getHeight();
        float[] l = new float[w * h];
        for (int i = 0; i < l.length; i++) {
            int p = im.getRGB(i % w, i / w);
            l[i] = ((p >> 16 & 255) * 0.3F + (p >> 8 & 255) * 0.59F + (p & 255) * 0.11F) / 255;
        }
        return l;
    }

    private static boolean drawn(String name) {
        return "city glass anarch suit helipad".contains(name);
    }

    /** What an artist of that time did by hand: light and dirt painted into the picture, then everything pressed into few colours with a grid of dots between them. */
    private static BufferedImage age(String name, BufferedImage im) {
        Random r = new Random(name.hashCode() * 7L);
        float[] l = light(im), dirt = noise(r, 4), spots = noise(r, 11);
        float[][] c = new float[N * N][];
        boolean wall = "brick ruin stone gothic concrete plaster tilewall metal".contains(name), worn = !drawn(name);
        for (int y = 0; y < N; y++) for (int x = 0; x < N; x++) {
            int i = y * N + x, p = im.getRGB(x, y);
            float k = 1;
            if (worn) {
                float up = l[(y + N - 1) % N * N + (x + N - 1) % N], down = l[(y + 1) % N * N + (x + 1) % N];
                k += Math.max(-0.22F, Math.min(0.22F, (down - up) * 0.55F));
                k *= 0.8F + 0.42F * dirt[i];
                if (spots[i] > 0.74F) k *= 0.8F;
                if (wall && dirt[(x * 5 % N)] > 0.56F) k *= 1 - 0.2F * spots[(y / 9) * N + x]; // water has run down here
            }
            c[i] = new float[] { (p >> 16 & 255) * k, (p >> 8 & 255) * k * (worn ? 0.99F : 1), (p & 255) * k };
        }
        List<List<float[]>> box = new ArrayList<>();
        box.add(new ArrayList<>(Arrays.asList(c)));
        while (box.size() < SHADES) { // the box with the longest side is cut in the middle
            int best = -1, axis = 0;
            float wide = 2;
            for (int b = 0; b < box.size(); b++) for (int a = 0; a < 3; a++) {
                float lo = 999, hi = -1;
                for (float[] q : box.get(b)) {
                    lo = Math.min(lo, q[a]);
                    hi = Math.max(hi, q[a]);
                }
                if (hi - lo > wide) {
                    wide = hi - lo;
                    best = b;
                    axis = a;
                }
            }
            if (best < 0) break;
            int a = axis;
            List<float[]> b = box.get(best);
            b.sort((p, q) -> Float.compare(p[a], q[a]));
            int half = b.size() / 2;
            box.add(new ArrayList<>(b.subList(half, b.size())));
            box.set(best, new ArrayList<>(b.subList(0, half)));
        }
        List<float[]> few = new ArrayList<>();
        for (List<float[]> b : box) {
            float[] m = new float[3];
            for (float[] q : b) for (int a = 0; a < 3; a++) m[a] += q[a] / b.size();
            few.add(m);
        }
        int[] grid = { 0, 8, 2, 10, 12, 4, 14, 6, 3, 11, 1, 9, 15, 7, 13, 5 };
        BufferedImage o = new BufferedImage(N, N, BufferedImage.TYPE_INT_ARGB);
        for (int i = 0; i < c.length; i++) {
            float d = (grid[i / N % 4 * 4 + i % N % 4] / 15F - 0.5F) * 9, near = 1e9F;
            float[] to = few.get(0);
            for (float[] q : few) {
                float a = q[0] - c[i][0] - d, b = q[1] - c[i][1] - d, e = q[2] - c[i][2] - d, s = a * a * 0.6F + b * b + e * e * 0.4F;
                if (s < near) {
                    near = s;
                    to = q;
                }
            }
            o.setRGB(i % N, i / N, 0xFF000000 | Math.max(0, Math.min(255, Math.round(to[0]))) << 16 | Math.max(0, Math.min(255, Math.round(to[1]))) << 8 | Math.max(0, Math.min(255, Math.round(to[2]))));
        }
        return o;
    }

    /** Depth of the relief, the roughness, and what it is made of: 0 anything, 0.5 skin, 1 metal. */
    private static float[] stuff(String name) {
        if (name.startsWith("face:")) return new float[] { 0.5F, 0.52F, 0.5F };
        if (name.startsWith("pane:")) return new float[] { 0.2F, 0.16F, 0 };
        switch (name) {
            case "skin":
                return new float[] { 0.35F, 0.52F, 0.5F };
            case "flesh":
            case "gut":
                return new float[] { 1.5F, 0.3F, 0.5F };
            case "metal":
                return new float[] { 1.1F, 0.42F, 1 };
            case "club":
                return new float[] { 0.5F, 0.16F, 0 };
            case "tile":
            case "tilewall":
            case "metro":
                return new float[] { 1.1F, 0.24F, 0 };
            case "white":
                return new float[] { 0, 0.5F, 0 };
            case "glass":
                return new float[] { 0.9F, 0.12F, 0 };
            case "water":
                return new float[] { 0.8F, 0.08F, 0 };
            case "leather":
                return new float[] { 0.9F, 0.42F, 0 };
            case "wood":
                return new float[] { 1, 0.4F, 0 };
            case "planks":
                return new float[] { 1.3F, 0.6F, 0 };
            case "city":
                return new float[] { 0.3F, 0.5F, 0 };
            case "mire":
                return new float[] { 1.4F, 0.3F, 0 };
            case "bone":
            case "armor":
                return new float[] { 0.9F, 0.55F, 0 };
            case "brick":
            case "ruin":
            case "stone":
            case "gothic":
            case "stairs":
            case "bark":
                return new float[] { 2.1F, 0.8F, 0 };
            case "velvet":
            case "carpet":
            case "fur":
            case "grass":
            case "dirt":
                return new float[] { 1.3F, 0.96F, 0 };
            default:
                return new float[] { 1.2F, 0.84F, 0 };
        }
    }

    /** Red and green: how the surface leans; blue: how rough it is; alpha: what it is. The higher a point the lighter it is painted. */
    static BufferedImage relief(String name, BufferedImage im) {
        int w = im.getWidth(), h = im.getHeight();
        float[] l = light(im), s = stuff(name);
        BufferedImage o = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        float mean = 0;
        for (float q : l) mean += q / l.length;
        for (int y = 0; y < h; y++) for (int x = 0; x < w; x++) {
            float dx = l[y * w + (x + 1) % w] - l[y * w + (x + w - 1) % w], dy = l[(y + 1) % h * w + x] - l[(y + h - 1) % h * w + x], k = s[0] * 1.6F / (0.25F + mean);
            float rough = s[1] + (mean - l[y * w + x]) * 0.55F * (s[1] > 0.1F ? 1 : 0); // cracks and dirt are dull
            o.setRGB(x, y, Math.round(s[2] * 255) << 24 | lean(-dx * k) << 16 | lean(-dy * k) << 8 | Math.max(10, Math.min(255, Math.round(rough * 255))));
        }
        return o;
    }

    private static int lean(float v) {
        return Math.max(0, Math.min(255, Math.round((v / (float) Math.sqrt(1 + v * v) * 0.5F + 0.5F) * 255)));
    }

    private static BufferedImage plain(String name) {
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
                case "mire": { // dead ground: black mud, oil in the cracks, something pale trodden into it
                    boolean oil = big[i] > 0.6F, crack = Math.abs(mid[i] - 0.5F) < 0.03F;
                    v = 46 * (0.8F + n * 0.7F) + (fine[i] > 0.86F ? 34 : 0);
                    p = oil ? rgb(8 + (fine[i] > 0.8F ? 26 : 0), 11 + (fine[i] > 0.8F ? 40 : 0), 8 + (fine[i] > 0.8F ? 22 : 0)) : crack ? rgb(10, 14, 8) : rgb(v * 0.96F, v * 1.02F, v * 0.72F);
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

    /** A window of the town, seldom washed: 00-03 dark, 1-8 with a light on and now and then somebody behind the curtain. */
    private static BufferedImage pane(String spec) {
        BufferedImage im = new BufferedImage(N, N, BufferedImage.TYPE_INT_ARGB);
        Random r = new Random(spec.hashCode() * 31L);
        float[] big = noise(r, 5), fine = noise(r, 26);
        boolean dark = spec.length() > 1;
        int n = Integer.parseInt(spec), at = 14 + r.nextInt(34), lean = r.nextInt(7) - 3;
        int[] c = { Glow.WARM[(n + 7) % 8] >> 16 & 255, Glow.WARM[(n + 7) % 8] >> 8 & 255, Glow.WARM[(n + 7) % 8] & 255 };
        for (int y = 0; y < N; y++) for (int x = 0; x < N; x++) {
            int i = y * N + x;
            float run = fine[(y / 6 % N) * N + x], dirt = big[i] * 0.5F + run * 0.35F + (y > 50 ? (y - 50) * 0.03F : 0) + (y < 5 ? 0.15F : 0); // streaks run down
            float k = 1 - Math.max(0, Math.min(0.62F, dirt - 0.28F));
            if (dark) {
                float sky = 26 + (N - y) * 0.35F, v = sky * k + ((x + y * 2) % 90 < 9 && n != 2 ? 9 : 0) + (dirt > 0.62F ? 22 : 0);
                if (n == 2 && (y + (x > 31 ? 5 : 0)) % 16 > 1) im.setRGB(x, y, rgb(70 * k, 54 * k, 40 * k)); // nailed up with boards
                else if (n == 3 && Math.abs(Math.abs(x - 40) - (y - 20) * 0.6F) < 1 && y > 20) im.setRGB(x, y, rgb(120, 124, 130)); // cracked
                else im.setRGB(x, y, rgb(v * 0.86F, v * 0.95F, v * 1.35F));
                continue;
            }
            float v = 0.96F - Math.abs(x - 32) * 0.004F - y * 0.0035F;
            boolean curtain = n % 3 == 1 && (x < 15 - y / 9 || x > 48 + y / 9), blind = n % 4 == 2 && y < 40 && y % 5 < 3;
            if (curtain) v *= 0.52F + 0.16F * (float) Math.sin(x * 1.1);
            if (blind) v *= 0.45F;
            float head = (float) Math.hypot((x - at) * 1.05F, (y - 27) * 0.92F);
            boolean man = (n == 1 || n == 5 || n == 6) && (head < 7.4F || y > 33 && Math.abs(x - at - lean * (y - 33) * 0.03F) < 6 + Math.min(9, (y - 33) * 1.4F));
            boolean pot = n == 3 && y > 40 && (Math.abs(x - 46) < 6 && y > 54 || Math.hypot(x - 46 + Math.sin(y) * 3, (y - 47) * 1.1) < 8);
            if (man) v *= 0.16F;
            if (pot) v *= 0.22F;
            v *= k;
            im.setRGB(x, y, rgb(c[0] * v, c[1] * v, c[2] * v));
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
        for (String t : a) for (int s = 0; s < 2; s++) for (int x = 0; x < 4; x++) { // other shapes of the eyes
            int e = s == 0 ? 8 + x : 20 + x, out = s == 0 ? 3 - x : x, dark = rgb(30, 22, 26);
            switch (t) {
                case "round":
                    im.setRGB(e, 13, x == 1 || x == 2 ? eye : dark);
                    im.setRGB(e, 14, eye);
                    im.setRGB(e, 15, eye);
                    im.setRGB(e, 16, x == 1 || x == 2 ? eye : dark);
                    if (x == 1 || x == 2) im.setRGB(e, 15, dark);
                    break;
                case "narrow":
                    im.setRGB(e, 14, dark);
                    im.setRGB(e, 15, eye);
                    im.setRGB(e, 16, dark);
                    break;
                case "slit":
                    im.setRGB(e, 14, x == 1 ? dark : eye);
                    im.setRGB(e, 15, x == 1 ? dark : eye);
                    im.setRGB(e, 16, x == 1 ? dark : x == 2 ? eye : im.getRGB(e, 17));
                    break;
                case "slant":
                    im.setRGB(e, 13, out == 3 ? eye : dark);
                    im.setRGB(e, 14, out > 0 ? eye : dark);
                    im.setRGB(e, 15, out < 2 ? eye : dark);
                    break;
                default:
            }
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
