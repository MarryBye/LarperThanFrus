package com.larper.wod.client;

import static com.larper.wod.client.Gfx.*;
import static org.lwjgl.opengl.GL11.*;

import java.util.HashMap;
import java.util.Map;
import java.util.Random;

import com.larper.wod.game.Scene;

/** Everything low poly: people, beasts and furniture. */
final class Models {

    // ---------------------------------------------------------------- people

    /** face | skin | hair style and colour | chest texture and colour | legs | coat length and colour ("-" none) | height width hunch | extras */
    private static final Map<String, String[]> LOOK = new HashMap<>();
    static {
        String[] all = { "brujah|b03030,scar|d6ccc6|mohawk 2a1512|leather 26262c|2c3444|.18 26262c|1.08 1.12 6|bat boots chain", "malkavian|ff2020|d2d2d0|wild 5e5650|cloth 5a4a5e|34323a|.78 4a3f55|1.03 .86 9|glasses scarf",
            "gangrel|ffe040,beard|b8a494|mane 4a3624|fur 5c5038|3c3a30|.3 57553c|1 1.1 26|claws hood", "ventrue|a0c0ff|e2d8d2|slick 1a1418|suit 2a2a34|24242e|.22 2a2a34|1.05 .98 -2|cane", "gm|ff3018|9a8e8c|none 0|cloth 2a1a24|1a1218|.95 2c1a26|1.12 1.2 10|cowl",
            "guard|505050|c89a80|buzz 2a221e|cloth 2a2a30|22222a|- 0|1.04 1.15 2|earpiece gun", "bouncer|404040,beard|b88a70|none 0|suit 1e1e24|1c1c22|- 0|1.16 1.35 4|earpiece", "ratghoul|ff5030,fangs|8c8a74|none 0|cloth 5a5040|464030|- 0|.8 .95 48|claws tail",
            "inquisitor|80a0ff,mask|d0a890|buzz 3a2a20|armor 3c3e48|2c2e36|.5 4a4c56|1.04 1.08 0|gun lamp", "sister|60d0ff,lips|e0c4b4|veil d8d4cc|armor 2c2c34|26262e|.85 e0dcd4|1.02 .9 0|gun lamp", "anarch|d04040|cfc4be|mohawk b01c1c|anarch 2a2a2e|3a3a44|- 0|1.02 1.05 8|bat",
            "baron|ff3030,scar,fangs|d8ccc6|mane 14100e|anarch 2a1a1a|2a2a30|.7 3a1414|1.14 1.15 4|bat chain", "merc|606060,mask|b08a74|buzz 1a1614|armor 3e4636|30342a|- 0|1.05 1.15 3|gun", "seneschal|c060ff|e6dcd8|slick c8c4c0|suit 2a1c34|221a2a|.8 2a1c34|1.1 .92 -3|cane rose",
            "rocks|50a060,beard|c8b0a0|slick 3a1c12|cloth 5e2024|2a2a30|- 0|1.03 1.05 3|apron", "lady|c0304a,lips|ece0dc|long 2a0e14|velvet c06070|5a1420|.9 7e1428|1.01 .8 -2|pearls", "dancer|40c0ff,lips|e0b8a4|long 8a3ab0|cloth c02a80|2a2a3a|.25 c02a80|.98 .8 0|neon", "punk|40e080|d8b49c|mohawk 30d060|leather 34343c|3a4a5a|- 0|1 .95 5|chain",
            "photo|806040|dcae94|cap 6a5a3a|cloth 7a6a4a|3a3a44|.3 7a6a4a|.98 1.05 10|camera", "scout|e04040,lips|d6c6be|wild 7a1a1a|anarch 302a30|2e2e38|- 0|1 .85 2|scarf", "nosferatu|e0ff60,fangs|a8b098|none 0|cloth 3e3e30|2c2c26|.8 34342a|.98 1 34|claws ears", "hermit|f0f0ff,beard|c6bcae|mane c8c4bc|cloth 6a5a42|4a3e2e|.95 5e503a|1 .95 22|staff",
            "doctor|70a0a0|d8b49e|balding 6a5a4a|cloth e0e6e2|3a4a48|.6 d6dedc|1 .92 8|glassesclear", "marcus|7090b0,stitches|e0ccc0|short 5a4632|cloth 4a5264|33343e|.45 5a5046|1 .9 7|gun flash", "fleshling|ffd0a0,fangs|b06a60|none 0|flesh b86058|7a3a36|- 0|.74 1.05 50|claws tail", "cultist|ff4040,stitches,mask|c8a898|none 0|cloth 5a1a20|2a1014|.9 4a141a|1.04 .95 10|cowl",
            "midwife|ff2020,lips|f4eeea|veil 5a0c14|velvet e0d0c4|6a5a54|.95 c8b8ac|1.28 .9 -4|pearls claws", "nun|705030,lips|e4c8b4|veil 24222c|cloth 34323c|1e1c24|.95 302e38|1 .95 4|pearls", "giovanni|8a7030,beard|d8c4b0|slick 8a8680|suit 24222a|1a181e|.6 3a2228|1.02 .95 8|cane glassesclear",
            "hound|c02020,scar,fangs|cfc0b8|buzz 1a1210|leather 2a2024|241e22|.6 3a1c20|1.12 1.12 14|chain boots", "archon|a08040,scar|e0d8d0|slick 8a8a90|suit 1c1c22|16161a|.95 14141a|1.1 1 -2|rose", "agent|c0d8ff|d8ccc4|short 3a3a3e|suit 5c6068|44484e|.3 5c6068|1.04 .95 -2|glassesclear earpiece",
            "civ1|70604a|d0a890|short 3a2e26|cloth 4a5a6a|2a3038|.4 3c4856|1 1 5|-", "civ2|6080a0,lips|e4c4b0|long 5a3420|cloth b05a50|2a2a38|.7 a04a48|.95 .82 0|scarf", "civ3|507050|b88c70|cap c04a20|cloth c07028|30343c|- 0|1 .95 4|boots", "civ4|806a50,beard|a88874|wild 7a766c|cloth 5a5648|3a362e|.75 4c4638|.97 1.08 20|scarf",
            "civ5|606870|d6b49c|short 2a221c|suit 3a4048|2c3038|.45 4a4c54|1.03 .95 1|briefcase", "civ6|50a0b0,lips|e2c2ae|slick 6a4a2a|cloth 8ac0c0|e0e6e4|.5 50606a|.96 .84 1|scarf", "civ7|705840,beard|b88c70|cap e0a020|vest e06818|3a4450|- 0|1.06 1.16 6|boots", "civ8|506050|cca890|buzz 2a2420|cloth 4a4a58|2c3444|- 0|.99 .92 12|hoodup pack",
            "civ9|705080,lips|e6ccbc|slick 1e1614|velvet 6a3050|241c22|.85 8a7a6a|1 .88 -2|pearls furcollar", "civ10|8090a0|d4b8a4|veil 8a4048|cloth 5a4a6a|4a4040|.75 5a5a48|.84 1 20|bag", "civ11|604838,beard|c49878|mane 3a2a1c|leather 26262a|2c3444|- 0|1.1 1.22 4|boots chain", "civ12|8060a0,lips|ece0dc|long 141014|cloth 221c26|1a161c|.9 1c1820|.98 .8 2|chain boots",
            "civ13|506878,beard|d8bca8|balding b0aca4|suit 5a4a38|3a3430|.6 5c4c3a|1 .96 12|glassesclear briefcase", "civ14|408060,lips|d8ae94|long 7a4a20|cloth d04870|20242c|- 0|.97 .8 -2|-", "civ15|705040|dab49c|cap e8e6e0|cloth e2ded6|3a3c44|- 0|1.02 1.3 3|apron boots", "civ16|506090,beard|c8a088|cap 24406a|cloth 34506a|2a2e38|.35 3a5a7a|1 1.04 8|bag boots",
            "police|506070|d0a890|cap 1c2a4a|cloth 24365c|1c2438|- 0|1.03 1.05 2|earpiece gun lamp", "police2|605040,beard|b88c70|buzz 1a1612|vest 1e2a3c|1a2230|- 0|1.1 1.24 4|earpiece gun boots", "police3|407060,lips|e2c4b0|slick 6a3a1c|leather 2a2c34|1c2438|- 0|.97 .86 0|earpiece gun lamp", "gargoyle|ff5020,fangs|7c7e84|none 0|stone 9a9ca4|7e8088|- 0|1.24 1.5 18|claws tail horns wings", "lupine|ffb020|6a5a48|mane 3e3226|fur 5a4a38|4a3c2e|- 0|1.4 1.35 30|claws tail ears snout",
            "orderly|808070,stitches|b0a088|buzz 2a2620|cloth d4dcd4|c4ccc6|- 0|1.12 1.25 12|apron", "surgeon|ff60a0,stitches,lips|e4d0c8|balding c0a8a0|cloth 8ab0a0|3a4a48|.9 9cc0b0|1.1 .8 16|glassesclear apron claws", "risen|c0d0c0,stitches|94a08c|wild 5a584a|cloth 5a5e50|3a3c34|.4 505448|.98 .84 24|-",
            "court|e0b040|dcd0cc|slick 1a1418|armor 3a1a26|1e161c|.7 5a1a28|1.08 1.12 0|rose", "sheriff|ff2020,scar,beard|cfc4be|mane 1a1414|leather 1c181c|1a161a|.95 24161a|1.18 1.22 4|chain boots", "prince|ffd060|ece4e0|slick c8b070|velvet 6a1424|1c1218|.98 7a1a2c|1.1 .98 -3|rose pearls",
            "granny|8090a0|d8bca8|slick d0ccc8|cloth 7a4a6a|4a3a4a|.55 6a4460|.86 .95 18|pearls", "maestro|b03050|ece2dc|slick d8d4d0|velvet 5a1828|1a141a|.75 1a1218|1.06 .9 -3|rose", "conductor|607050,lips|e0c0a8|cap 2a4470|cloth 2c4878|22304a|.35 2c4878|1 .92 1|-",
            "director|e0b060,lips|e8dcd4|slick 101014|suit 5a1a2a|1a1418|.3 3a1420|1.02 .86 2|glassesclear", "kira|c050ff,scar|dcd6d8|wild 1c1a24|cloth 4a3060|2a2834|.5 5a3a70|1 .86 10|glasses scarf", "leshek|ffc020,scar,fangs|b8a898|mane 2a2018|fur 4a3e30|2c2822|.5 3e3428|1.08 1.1 18|claws boots", "barabul|101010|101010|none 0|cloth 101010|101010|- 0|1.06 .84 6|-", "firstborn|ff7010,fangs|7a3430|none 0|flesh 6a2a28|4a1c1a|- 0|1.45 1.4 24|claws tail", "watcher|101010|101010|none 0|cloth 101010|101010|- 0|1.06 .84 6|-", "starved|ff2818,fangs|b8b4ac|wild 2a2420|cloth 4a4640|302e2c|- 0|.98 .78 30|chain", "thirsty|ff3020,fangs|d0c8c4|long 1c1618|cloth 6a2030|241c20|.8 5a1a28|1 .76 16|scarf", "wagner|ff5030,scar|c8b8ae|buzz 1a1414|anarch 3a2020|2a2a30|- 0|1.16 1.28 6|chain boots", "luka|80c0ff,beard|d8c0a8|buzz 5a4a3a|armor 4a4c58|2c2e36|.9 d8d4cc|1.1 1.1 2|gun lamp", "renard|a060d0,scar|e0d4cc|slick 2a2024|armor 2a2030|1e1a24|.6 3a2440|1.12 1.05 -2|gun rose",
            "avenger1|806040,beard|d0a48c|cap 3a3a3a|cloth 6a4a34|2e2c30|.35 5a4030|1.1 1.22 8|boots photo", "avenger2|607050,beard|c49a80|cap 4a5230|cloth 4a5636|3a3e2c|.3 454e30|1.04 1.1 6|boots bandolier lamp", "avenger3|907060,lips|e0bca8|long 3a2418|leather 5a3a40|2a3040|- 0|.97 .85 4|scarf photo boots",
            "justicar|ffd040|e6dedc|slick e0dcd8|velvet 18141c|100e14|1 1c1420|1.14 1.02 -4|tabard rose chain", "templar|d02020,mask|d8d0cc|none 0|armor 24202a|18161c|.9 7a1420|1.12 1.15 3|cowl tabard boots",
            "swat|ff4020,mask|c0a890|none 0|armor 23262c|1a1c22|- 0|1.12 1.28 5|gasmask tank boots lamp gun", "swatlead|ff4020,mask|c0a890|none 0|armor e0dcd2|2a2c32|.8 e4e0d6|1.16 1.32 2|gasmask tank boots lamp gun tabard",
            "quad|ff2020|303438|none 0|cloth 303438|303438|- 0|1 1 0|-", "overseer|a0f0ff|f0ecea|balding d0d0d4|suit e8ecf0|d8dce0|.9 f0f4f8|1.08 .94 -4|visor halo", "trooper|60e0ff|c8c8d0|none 0|armor d4dae0|8a929c|- 0|1.08 1.15 2|visor gun core", "hitmark|60e0ff|9aa2ac|none 0|armor 5a626c|3a4048|- 0|1.26 1.42 6|visor core boots",
            "tar|ffa020|10140e|none 0|oil 0c100a|0a0e08|- 0|1.16 1.5 26|claws tar", "staker|fff0a0,stitches|8a8a70|none 0|flesh 7a7058|4a4636|- 0|1.3 .74 34|claws quills", "weaver|ff3020,fangs|a08070|none 0|flesh a07068|6a3a38|- 0|1.34 1.5 30|claws chestmaw limbs", "child|60a0ff|e8c8b4|long 6a4a2a|cloth 8a4a50|3a3a4a|.4 8a4a50|.66 .85 2|-" };
        for (String s : all) {
            String[] p = s.split("\\|");
            LOOK.put(p[0], p);
        }
    }

    /** What a player may choose for the looks of his vampire: eyes, their colour, hair, its colour, skin, a mark. */
    static final String[][] FACE = { { "", "round", "narrow", "slit", "slant" }, { "", "b03030", "ffe040", "60c070", "60a0f0", "b070f0", "f0f0f8", "6a4a30" }, { "", "mohawk", "wild", "mane", "long", "slick", "short", "buzz", "none" },
        { "", "14100e", "4a3020", "8a5a30", "c8a860", "a03018", "c8c4bc", "305a8a", "6a2a7a" }, { "", "e8dcd6", "cfc0b4", "b89a80", "8a6650", "5c4236", "a8b0a8" }, { "", "clean", "scar", "beard", "stitches", "lips" } };

    private static final String[] DYES = { "2a2e38", "3a3a44", "2c3444", "443c34", "30382e", "6a3a34", "3c5a5e", "7a6a48", "58405e", "8a8478" };

    /** The model with the looks its player has chosen; a digit for each choice after the "@". */
    static String variant(String model, String look) {
        int at = look.indexOf('@');
        if (at < 0 || !LOOK.containsKey(model) || look.length() < at + 7) return model;
        boolean dyed = look.length() > at + 8 && look.charAt(at + 7) == '~'; // people of the street: the colours of the clothes too
        String id = model + look.substring(at, at + (dyed ? 9 : 7));
        if (LOOK.containsKey(id)) return id;
        String[] l = LOOK.get(model)
            .clone(), v = new String[6], h = l[3].split(" ");
        for (int i = 0; i < 6; i++) {
            int n = id.charAt(model.length() + 1 + i) - '0';
            v[i] = n > 0 && n < FACE[i].length ? FACE[i][n] : "";
        }
        String eyes = l[1].split(",")[0], mark = l[1].substring(eyes.length());
        if (!v[5].isEmpty()) mark = v[5].equals("clean") ? "" : "," + v[5];
        l[1] = (v[1].isEmpty() ? eyes : v[1]) + (v[0].isEmpty() ? "" : "," + v[0]) + mark;
        if (!v[4].isEmpty()) l[2] = v[4];
        l[3] = (v[2].isEmpty() ? h[0] : v[2]) + " " + (v[3].isEmpty() ? h[1] : v[3]);
        int dye = dyed ? look.charAt(at + 8) - '0' : 0;
        if (dye > 0 && !model.equals("civ7") && !model.equals("civ15")) {
            String[] top = l[4].split(" "), coat = l[6].split(" ");
            l[4] = top[0] + " " + DYES[dye];
            l[5] = DYES[(dye * 3 + 1) % 5];
            if (!coat[0].equals("-")) l[6] = coat[0] + " " + DYES[(dye * 7 + 2) % 10];
        }
        LOOK.put(id, l);
        return id;
    }

    /** Texture and colour of the face for the portraits. */
    static String face(String model) {
        return "face:" + LOOK.getOrDefault(model, LOOK.get("guard"))[1];
    }

    static int eyes(String model) {
        return 0xFF000000 | hex(LOOK.getOrDefault(model, LOOK.get("guard"))[1].split(",")[0]);
    }

    static int skin(String model) {
        return hex(LOOK.getOrDefault(model, LOOK.get("guard"))[2]);
    }

    static int hair(String model) {
        return hex(LOOK.getOrDefault(model, LOOK.get("guard"))[3].split(" ")[1]);
    }

    private static int hex(String s) {
        return Integer.parseInt(s, 16);
    }

    private static final Map<String, Integer> LISTS = new HashMap<>();

    static void part(String key, Runnable r) {
        Integer l = LISTS.get(key);
        if (l == null) {
            LISTS.put(key, l = glGenLists(1));
            glNewList(l, GL_COMPILE);
            glEndList();
            // textures have to exist before the list is recorded
            r.run();
            glNewList(l, GL_COMPILE);
            r.run();
            glEndList();
            return;
        }
        glCallList(l);
    }

    /** Joints: 0 height, 1 pitch of the body, 2 roll, 3 torso pitch, 4 torso yaw, 5 head pitch, 6 head yaw, 7-9 left arm forward/out/elbow, 10-12 right arm, 13-14 left leg/knee, 15-16 right. */
    private static float[] target(Puppet p, float t, boolean claws) {
        float[] q = new float[17];
        float s = p.step, m = p.moving, breath = (float) Math.sin(t * 1.6 + p.id);
        boolean sneak = (p.flags & 2) != 0, cover = (p.flags & 16) != 0, armed = claws;
        String[] look = LOOK.getOrDefault(p.model, LOOK.get("guard"));
        float hunch = Float.parseFloat(look[7].split(" ")[2]);
        float sw = (float) Math.sin(s) * m;
        q[3] = hunch + breath * 1.5F + m * 5;
        q[5] = -hunch * 0.8F + breath;
        q[6] = (float) Math.sin(t * 0.5 + p.id * 1.7) * 14 * (1 - m);
        q[7] = -sw * 34 + hunch * 0.5F + 3;
        q[10] = sw * 34 + hunch * 0.5F + 3;
        q[8] = q[11] = 7 + breath;
        q[9] = q[12] = 16 + m * 22;
        q[13] = sw * 36;
        q[15] = -sw * 36;
        q[14] = Math.max(0, (float) -Math.cos(s)) * 46 * m + 3;
        q[16] = Math.max(0, (float) Math.cos(s)) * 46 * m + 3;
        q[0] = Math.abs((float) Math.cos(s)) * 0.05F * m;
        if ((holds(p, "sword") || holds(p, "katana") || holds(p, "machete")) && m < 0.5F) {
            q[10] = 26;
            q[12] = 62;
        }
        if ((holds(p, "bat") || holds(p, "axe") || holds(p, "fireaxe") || holds(p, "sledge")) && m < 0.5F) {
            q[10] = 60;
            q[12] = 100;
        }
        if (holds(p, "cane")) {
            q[10] = 14 + sw * 10;
            q[12] = 30;
        }
        String club = claws ? "" : first(p, MELEE), gun = claws ? "" : first(p, GUNS);
        boolean long2 = !gun.isEmpty() && club.isEmpty() && both(p, gun), club2 = both(p, club);
        if (long2) { // across the chest, the muzzle a little down
            q[10] = 14 + sw * 5;
            q[11] = -20;
            q[12] = 46 + breath * 2;
            q[4] = -14;
        } else if (club2) {
            boolean heavy = club.equals("sledge") || club.equals("axe") || club.equals("fireaxe") || club.equals("bat");
            q[10] = (heavy ? 34 : 30) + sw * 6;
            q[11] = -24;
            q[12] = (heavy ? 92 : 64) + breath * 2;
            q[4] = -10;
        }
        if (armed) {
            q[8] = q[11] = 28;
            q[9] = q[12] = 45;
            q[3] += 14;
            q[5] -= 14;
        }
        if (p.beast()) { // bent double, the hands never rest
            float w = (float) Math.sin(t * 23 + p.id) * 3 + (float) Math.sin(t * 7.3) * 5;
            q[0] -= 0.16F;
            q[3] += 24 + w;
            q[5] -= 30 - w;
            q[6] = (float) Math.sin(t * 3.1 + p.id) * 26 + (float) Math.sin(t * 29) * 5;
            q[7] = 34 + w * 2 + sw * 50;
            q[10] = 34 - w * 2 - sw * 50;
            q[8] = q[11] = 40;
            q[9] = q[12] = 30;
            q[13] += 26;
            q[15] += 18;
            q[14] += 44;
            q[16] += 40;
        } else if ((p.flags & 1024) != 0) { // has not fed for too long
            q[5] += 14 + (float) Math.sin(t * 27) * 3;
            q[6] += (float) Math.sin(t * 2.3) > 0.6 ? (float) Math.sin(t * 33) * 14 : 0;
            q[8] = q[11] = -4;
            q[9] = q[12] = 70;
        }
        if (sneak || cover) {
            q[0] -= cover ? 0.34F : 0.2F;
            q[3] += 26;
            q[5] -= 24;
            q[13] += 44;
            q[15] += 30;
            q[14] += 76;
            q[16] += 64;
        }
        if (p.model.equals("dancer") || p.model.equals("punk")) {
            float b = t * 6.2F;
            q[0] = -0.05F + Math.abs((float) Math.sin(b)) * 0.07F;
            q[4] = (float) Math.sin(b / 2) * 26;
            q[7] = 120 + (float) Math.sin(b + p.id) * 40;
            q[10] = 60 + (float) Math.cos(b) * 50;
            q[9] = q[12] = 60;
            q[13] = q[15] = 10 + (float) Math.sin(b) * 9;
            q[14] = q[16] = 22;
        }
        if (p.sit) {
            q[0] = -0.42F;
            q[13] = q[15] = 86;
            q[14] = q[16] = 88;
            q[3] = 6 + breath;
            q[7] = q[10] = 42 + breath * 2;
            q[9] = q[12] = 62;
            q[8] = q[11] = 10;
        }
        if (t < p.talkEnd) {
            q[10] = 46 + (float) Math.sin(t * 5.3) * 24;
            q[12] = 72 + (float) Math.sin(t * 4.1) * 24;
            q[5] += (float) Math.sin(t * 7) * 4;
            q[4] = (float) Math.sin(t * 2.1) * 9;
        }
        float a = t - p.animStart, st = (t - p.stowAt) / Puppet.STOW;
        if (st >= 0 && st < 1 && !p.sit) { // the hand goes over the shoulder or to the belt
            float k = (float) Math.sin(st * Math.PI);
            String w = carried(p, MELEE).isEmpty() ? carried(p, GUNS) : carried(p, MELEE);
            boolean belt = BELT.contains(" " + w + " ");
            if (!w.isEmpty()) {
                q[10] += ((belt ? 34 : 176) - q[10]) * k;
                q[11] += ((belt ? -42 : 4) - q[11]) * k;
                q[12] += ((belt ? 64 : 118) - q[12]) * k;
                q[4] += (belt ? 14 : -8) * k;
            }
        }
        switch (p.anim) {
            case "attack": // back swing, then the whole body behind the blow
                if (a < 0.65F && club2) { // over the head and down with both hands
                    float k = a < 0.28F ? -a / 0.28F : Math.min(1, (a - 0.28F) / 0.12F);
                    q[4] = k < 0 ? k * 24 : 14;
                    q[10] = k < 0 ? 150 : 48;
                    q[11] = -24;
                    q[12] = k < 0 ? 62 : 8;
                    q[3] += k * 24;
                    q[15] += 24 * k;
                } else if (a < 0.65F) {
                    float k = a < 0.28F ? -a / 0.28F : Math.min(1, (a - 0.28F) / 0.12F);
                    q[4] = k * 55;
                    q[10] = k < 0 ? 170 : 40;
                    q[11] = 30;
                    q[12] = k < 0 ? 90 : 10;
                    q[3] += k * 22;
                    q[15] += 20 * k;
                }
                break;
            case "slam":
                if (a < 0.9F) {
                    boolean up = a < 0.42F;
                    q[7] = q[10] = up ? 185 : 30;
                    q[9] = q[12] = up ? 40 : 4;
                    q[3] = up ? -22 : 52;
                    q[0] += up ? 0.18F : -0.2F;
                }
                break;
            case "claw":
                if (a < 0.6F) {
                    boolean first = a < 0.3F;
                    q[7] = first ? 140 : 20;
                    q[10] = first ? 20 : 140;
                    q[8] = q[11] = 34;
                    q[4] = first ? -48 : 48;
                    q[3] += 22;
                }
                break;
            case "leap":
                if (a < 0.7F) {
                    q[0] += (float) Math.sin(Math.min(1, a / 0.45F) * Math.PI) * 0.9F;
                    q[1] = 34;
                    q[7] = q[10] = a < 0.42F ? 165 : 50;
                    q[13] = -40;
                    q[15] = 50;
                    q[14] = q[16] = 70;
                }
                break;
            case "shoot":
                if (a < 0.6F) {
                    q[10] = a > 0.18F && a < 0.32F ? 112 : 90;
                    q[7] = 84;
                    q[8] = -22;
                    q[11] = -6;
                    q[9] = 14;
                    q[12] = 2;
                    if (long2) { // the stock against the shoulder
                        q[10] = 52;
                        q[11] = -16;
                        q[12] = a > 0.18F && a < 0.32F ? 52 : 40;
                        q[4] = -12;
                    }
                    q[3] = 2;
                    q[5] = 0;
                }
                break;
            case "throw":
                if (a < 0.8F) {
                    q[10] = a < 0.45F ? 200 : 40;
                    q[12] = a < 0.45F ? 80 : 5;
                    q[3] += a < 0.45F ? -20 : 30;
                    q[7] = 70;
                }
                break;
            case "cast": // the hand reaches out, the head bows and then looks up
                if (a < 1.1F) {
                    q[10] = 96;
                    q[11] = 0;
                    q[12] = 6 + (float) Math.sin(a * 24) * 5;
                    q[7] = -24;
                    q[8] = 26;
                    q[3] = a < 0.3F ? 24 : -8;
                    q[5] = a < 0.3F ? 30 : -10;
                    q[0] += 0.04F;
                }
                break;
            case "feed":
                if (a < 1.4F) {
                    q[3] = 34;
                    q[5] = 24 + (float) Math.sin(a * 11) * 6;
                    q[7] = q[10] = 78;
                    q[9] = q[12] = 74;
                }
                break;
            case "use":
                if (a < 0.9F) {
                    q[3] += 28;
                    q[7] = 60;
                    q[10] = 60 + (float) Math.sin(a * 16) * 16;
                    q[13] = 40;
                    q[14] = 60;
                }
                break;
            case "snap": // the hand goes up over the shoulder of the other, and the fingers click
                if (a < 1.8F) {
                    float up = Math.min(1, a / 0.45F), hit = a > 0.6F && a < 0.75F ? 14 : 0;
                    q[10] = 150 * up;
                    q[11] = 24 * up;
                    q[12] = 40 * up + hit;
                    q[5] = -14 * up;
                    q[7] = 50 * up;
                    q[9] = 70 * up;
                }
                break;
            case "beast":
                if (a < 1.4F) {
                    q[3] = -28 + (float) Math.sin(a * 40) * 6;
                    q[5] = -36;
                    q[8] = q[11] = 74 + (float) Math.sin(a * 34) * 8;
                    q[7] = q[10] = 20;
                    q[9] = q[12] = 78;
                    q[0] -= 0.12F;
                    q[14] = q[16] = 40;
                    q[13] = q[15] = 24;
                }
                break;
            case "rise":
                if (a < 0.5F) {
                    q[1] = 60;
                    q[0] = -0.6F;
                }
                break;
            default:
        }
        if (t - p.hitAt < 0.3F) {
            q[3] -= 34;
            q[5] -= 20;
            q[7] = q[10] = 60;
            q[4] = 26;
        }
        if (p.rise > 0) { // carried away on the back, the arms hang in the air
            java.util.Arrays.fill(q, 0);
            float w = (float) Math.sin(t * 5 + p.id) * 8;
            q[8] = 58 + w;
            q[11] = 58 - w;
            q[9] = q[12] = 20;
            q[13] = 10 + w;
            q[15] = -6 - w;
            q[14] = q[16] = 18;
            if (p.rise < 0.12F) System.arraycopy(q, 0, p.pose, 0, 17); // no getting up in between
            return q;
        }
        if (p.down()) {
            java.util.Arrays.fill(q, 0);
            float f = Math.min(1, a / 0.6F);
            if (!p.anim.equals("die")) f = 1;
            q[1] = -88 * f * f;
            q[0] = -0.8F * f * f;
            q[8] = 60;
            q[11] = 38;
            q[13] = 14;
            q[14] = 30;
            q[6] = 40;
        }
        return q;
    }

    private static final String[] MELEE = { "bat", "blade", "katana", "axe", "cane", "knuckles", "dagger", "hammer", "machete", "sledge", "sword", "fireaxe" }, GUNS = { "pistol", "smg", "shotgun", "crossbow", "revolver", "sawn", "auto", "rifle", "dragon", "uzi", "tommy" };

    /** Only heroes and armed foes show what they really have; the rest are dressed as their model is. */
    private static boolean dressed(Puppet p) {
        return p.hero >= 0 || !p.look.isEmpty() && p.look.charAt(0) != '@';
    }

    private static String first(Puppet p, String[] l) {
        if (dressed(p) && !p.stowed) for (String s : l) if (wears(p, s)) return s;
        return "";
    }

    private static final String BELT = " blade pistol dagger hammer machete revolver sawn cane uzi ";

    /** What is not in the hands hangs where its size lets it: the long things across the back, the short ones on the belt. */
    private static void hang(Puppet p) {
        if (!p.stowed || !dressed(p)) return;
        int back = 0, belt = 0;
        java.util.List<String> guns = java.util.Arrays.asList(GUNS), all = new java.util.ArrayList<>(guns);
        all.addAll(java.util.Arrays.asList(MELEE));
        for (String s : p.look.split(",")) {
            String full = s.indexOf('.') < 0 ? s : s.substring(0, s.indexOf('.')), id = full.indexOf('+') < 0 ? full : full.substring(0, full.indexOf('+'));
            if (!all.contains(id) || id.equals("knuckles") || back + belt > 1) continue;
            glPushMatrix();
            if (BELT.contains(" " + id + " ")) {
                int side = belt++ == 0 ? 1 : -1; // under the other hand
                glTranslatef(side * 0.235F, 0.04F, 0.02F);
                glRotatef(side * 5, 0, 0, 1);
                glRotatef(guns.contains(id) ? 6 : id.equals("cane") ? 44 : 192 - HOLD, 1, 0, 0); // point down, a little to the back
            } else {
                int side = back++ == 0 ? 1 : -1;
                glTranslatef(side * 0.12F, guns.contains(id) ? 0.4F : 0.5F, -0.19F - back * 0.03F);
                glRotatef(side * 28, 0, 0, 1);
                glRotatef(guns.contains(id) ? 0 : 180 - HOLD, 1, 0, 0); // the handle over the shoulder
            }
            weapon(full);
            glPopMatrix();
        }
    }

    private static String carried(Puppet p, String[] l) {
        if (dressed(p)) for (String s : l) if (wears(p, s)) return s;
        return "";
    }

    private static String first(String[] l, Puppet p) {
        if (dressed(p)) for (String s : l) if (wears(p, s)) return s;
        return "";
    }

    /** In the joint of the knee; the sole is at -0.47. */
    private static void shoe(String id, int c) {
        tex(id.equals("sneakers") ? "cloth" : "leather");
        color(c);
        switch (id) {
            case "boots":
                limb(-0.14F, 0.165F, 0.18F, -0.42F, 0.15F, 0.17F, 0, 0);
                limb(-0.37F, 0.15F, 0.18F, -0.45F, 0.165F, 0.32F, 0, 0.06F);
                color(0x14100e);
                at(-0.45F, 0.175F, 0.33F, -0.475F, 0.175F, 0.33F, 0, 0.06F);
                break;
            case "sneakers":
                limb(-0.37F, 0.13F, 0.16F, -0.45F, 0.145F, 0.29F, 0, 0.055F);
                tex("white");
                color(0xd8d4c8);
                at(-0.445F, 0.155F, 0.3F, -0.475F, 0.155F, 0.3F, 0, 0.055F);
                break;
            case "oxfords":
                tex("white");
                limb(-0.38F, 0.125F, 0.15F, -0.455F, 0.135F, 0.31F, 0, 0.065F);
                color(0x0c0a0a);
                at(-0.455F, 0.14F, 0.315F, -0.475F, 0.14F, 0.315F, 0, 0.065F);
                break;
            case "cossacks":
                limb(-0.08F, 0.175F, 0.19F, -0.4F, 0.14F, 0.16F, 0, 0);
                limb(-0.38F, 0.14F, 0.16F, -0.46F, 0.12F, 0.37F, 0, 0.09F);
                color(0x2a1a10);
                at(-0.43F, 0.11F, 0.07F, -0.475F, 0.09F, 0.06F, 0, -0.06F);
                break;
            default: // to the knee
                limb(0, 0.19F, 0.21F, -0.42F, 0.155F, 0.18F, 0, 0);
                limb(-0.37F, 0.155F, 0.18F, -0.475F, 0.175F, 0.33F, 0, 0.06F);
        }
    }

    private static boolean wears(Puppet p, String s) {
        return p.plain().contains("," + s + ",") || p.plain().contains("," + s + ".");
    }

    /** Which of the six colours. */
    private static int hue(Puppet p, String s) {
        int i = p.plain()
            .indexOf("," + s + ".");
        return i < 0 ? 0 : p.plain()
            .charAt(i + s.length() + 2) - '0';
    }

    /** The weapon is held in both hands: always for long guns, by choice for blades and clubs. */
    private static boolean both(Puppet p, String s) {
        return dressed(p) && !s.isEmpty() && p.plain()
            .contains("," + s + ".2");
    }

    /** Lays the left hand on the weapon in the right one, whatever the right arm does. off: where to hold, in the joint of the right hand. */
    private static void grab(float[] q, float oy, float oz) {
        double a = -Math.toRadians(q[10]), b = -Math.toRadians(q[11]), e = -Math.toRadians(q[12]);
        double y = -0.32 + oy, z = 0.02 + oz, y1 = -0.28 + y * Math.cos(e) - z * Math.sin(e), z1 = y * Math.sin(e) + z * Math.cos(e);
        double x2 = -y1 * Math.sin(b), y2 = y1 * Math.cos(b), x = x2 - 0.5, ty = y2 * Math.cos(a) - z1 * Math.sin(a), tz = y2 * Math.sin(a) + z1 * Math.cos(a);
        double l = Math.min(0.595, Math.sqrt(x * x + ty * ty + tz * tz)), lo = 0, hi = 2.6; // the elbow
        for (int i = 0; i < 14; i++) {
            double m = (lo + hi) / 2, my = -0.28 - 0.32 * Math.cos(m) + 0.02 * Math.sin(m), mz = 0.32 * Math.sin(m) + 0.02 * Math.cos(m);
            if (Math.hypot(my, mz) > l) lo = m;
            else hi = m;
        }
        double uy = -0.28 - 0.32 * Math.cos(lo) + 0.02 * Math.sin(lo), uz = 0.32 * Math.sin(lo) + 0.02 * Math.cos(lo);
        double s = Math.max(-0.95, Math.min(0.95, -x / uy)), vy = uy * Math.sqrt(1 - s * s);
        double turn = Math.atan2(tz, ty) - Math.atan2(uz, vy);
        q[7] = (float) -Math.toDegrees(turn);
        q[8] = (float) Math.toDegrees(Math.asin(s));
        q[9] = (float) Math.toDegrees(lo);
    }

    private static boolean holds(Puppet p, String s) {
        if (dressed(p)) return first(p, MELEE).equals(s);
        return LOOK.getOrDefault(p.model, LOOK.get("guard"))[8].contains(s);
    }

    /** A weapon in the fist: the hand looks down along -y, the blade goes forward along +z and a little down, so that it rises when the arm does. */
    private static final float HOLD = 112;

    /** With what is fixed to it: "pistol+silencer". It is the model that the owner turns in the bag. */
    private static void weapon(String id) {
        String base = id.indexOf('+') < 0 ? id : id.substring(0, id.indexOf('+'));
        part("arm." + id, () -> {
            glPushMatrix();
            float[] h = Rigs.hand(base);
            if (h == null) { // over the fingers
                glTranslatef(0, -0.02F, 0.02F);
                glRotatef(180, 1, 0, 0);
                glScalef(0.17F, 0.2F, 0.3F);
            } else {
                if (Rigs.gun(base)) {
                    glRotatef(-90, 0, 0, 1);
                    glRotatef(90, 1, 0, 0);
                } else {
                    glRotatef(base.equals("cane") ? -34 : HOLD, 1, 0, 0);
                    glRotatef(-90, 0, 1, 0);
                }
                glScalef(h[0], h[0], h[0]);
                glTranslatef(-h[1], -h[2], 0);
            }
            Things.raw(id);
            glPopMatrix();
        });
    }

    static final String[] HEAD = { "cap", "beanie", "tophat", "shades", "gasmask", "plague", "crown", "bandana" }, LEGS = { "jeans", "leathers", "cargo", "slacks", "greaves" }, FEET = { "boots", "sneakers", "oxfords", "cossacks", "waders" }, RINGS = { "ring", "signet", "bonering", "wedding", "nut" }, HUNG = { "dogtags", "fang", "eye", "locket" }, BODY = { "sweater", "biker", "suit", "hoodie", "fur", "robe", "trench", "scarf", "chain", "belt", "pack" };
    /** Length of the skirt under each. */
    private static final String[] SKIRT = { "coat .8", "trench .9", "robe .92", "fur .55", "suit .2" };

    private static String[] skirt(Puppet p, String own) {
        for (String s : SKIRT) {
            String[] a = s.split(" ");
            if (wears(p, a[0])) return new String[] { a[1], Integer.toHexString(cloth(a[0], hue(p, a[0]))) };
        }
        return own.split(" ");
    }

    static int cloth(String id, int hue) {
        String l;
        switch (id) {
            case "coat":
                l = "4a3a2c 3a3e46 5a4a34 2c3a30 4a2428 2a2830";
                break;
            case "jacket":
                l = "3a3436 4a2c22 2c2c38 5a2020 34402c 504838";
                break;
            case "trench":
                l = "1e1c22 2a1a1c 1c2028 26221c 1a2420 301418";
                break;
            case "robe":
                l = "1c1a20 3a2a1c 40181c 2c3038 4a4640 241a30";
                break;
            case "fur":
                l = "6a5a48 4a4642 8a7a62 3a2c22 9a948a 5a3a28";
                break;
            case "jeans":
                l = "2c3c58 3e4c68 1e2432 4e5c6c 263650 4a463e";
                break;
            case "leathers":
            case "biker":
                l = "201c20 2e1e18 1c1e28 341a1a 26241c 2a2a2e";
                break;
            case "cargo":
                l = "4a4a34 3a3c30 5a4e38 2e3234 443a2e 5a5a4c";
                break;
            case "greaves":
                l = "26282c 2a2622 20242c 2c2c28 241e20 303034";
                break;
            case "boots":
            case "cossacks":
                l = "241c18 3a2416 1a1a1e 4a2e1c 2a2c20 3c1c18";
                break;
            case "oxfords":
                l = "141214 2e1812 1a1c26 3a1a16 1e1e1e 28201a";
                break;
            case "waders":
                l = "3a3c2c 2c2a24 34383a 443a28 26302a 302824";
                break;
            case "sweater":
                l = "1e1c22 3a2024 24303c 34362a 4a443c 2c2434";
                break;
            case "slacks":
            case "suit":
            case "hat":
            case "tophat":
                l = "2a2a34 3a3230 40202a 2a3a34 5a5248 1c1a20";
                break;
            default:
                l = "6a2024 34465a 4a5638 6a5630 4a3a5a 5a5a60";
        }
        return hex(l.split(" ")[hue % 6]);
    }

    private static void torso(String tex, int color, float fat) {
        tex(tex);
        color(color);
        at(-0.05F, 0.36F + fat, 0.25F + fat, 0.3F, 0.41F + fat, 0.27F + fat, 0, -0.01F);
        at(0.3F, 0.41F + fat, 0.27F + fat, 0.57F, 0.47F + fat, 0.25F + fat, 0, -0.01F);
    }

    /** The two of something, left and right. */
    private static void pair(float x, float y0, float w0, float d0, float y1, float w1, float d1, float z) {
        at(y0, w0, d0, y1, w1, d1, -x, z);
        at(y0, w0, d0, y1, w1, d1, x, z);
    }

    /** The same as a limb, but all of it stands aside, not only the upper end. */
    private static void at(float y0, float w0, float d0, float y1, float w1, float d1, float x, float z) {
        glPushMatrix();
        glTranslatef(x, 0, z);
        limb(y0, w0, d0, y1, w1, d1, 0, 0);
        glPopMatrix();
    }

    /** Clothes and trinkets in the joint of the head or of the chest. */
    static void worn(String id, int hue) {
        int c = cloth(id, hue);
        switch (id) {
            case "cap":
                tex("cloth");
                color(c);
                at(0.19F, 0.225F, 0.245F, 0.27F, 0.22F, 0.235F, 0, -0.005F);
                at(0.27F, 0.22F, 0.235F, 0.32F, 0.13F, 0.14F, 0, -0.01F);
                at(0.195F, 0.19F, 0.15F, 0.212F, 0.2F, 0.13F, 0, 0.17F);
                break;
            case "beanie":
                tex("cloth");
                color(c);
                at(0.24F, 0.222F, 0.242F, 0.33F, 0.12F, 0.13F, 0, -0.01F);
                color(0x8a8478);
                at(0.175F, 0.23F, 0.255F, 0.24F, 0.235F, 0.26F, 0, -0.005F);
                at(0.33F, 0.06F, 0.06F, 0.38F, 0.05F, 0.05F, 0, -0.01F);
                break;
            case "tophat":
                tex("cloth");
                color(c);
                at(0.225F, 0.36F, 0.39F, 0.242F, 0.35F, 0.38F, 0, 0);
                at(0.242F, 0.225F, 0.245F, 0.5F, 0.25F, 0.27F, 0, 0);
                color(0x801820);
                at(0.242F, 0.232F, 0.252F, 0.285F, 0.236F, 0.256F, 0, 0);
                break;
            case "shades":
                tex("white");
                color(0x26222e);
                pair(0.05F, 0.112F, 0.075F, 0.016F, 0.16F, 0.085F, 0.016F, 0.122F);
                color(0x8a8a98);
                at(0.148F, 0.215F, 0.012F, 0.158F, 0.215F, 0.012F, 0, 0.118F);
                pair(0.105F, 0.146F, 0.01F, 0.2F, 0.158F, 0.01F, 0.2F, 0.02F);
                break;
            case "gasmask":
                tex("leather");
                color(0x3c4034);
                at(-0.03F, 0.15F, 0.12F, 0.1F, 0.2F, 0.14F, 0, 0.065F);
                at(0.1F, 0.2F, 0.14F, 0.215F, 0.2F, 0.13F, 0, 0.065F);
                at(0.15F, 0.21F, 0.23F, 0.18F, 0.21F, 0.23F, 0, 0);
                tex("metal");
                color(0x70746a);
                at(-0.05F, 0.09F, 0.1F, 0.05F, 0.1F, 0.11F, 0, 0.175F);
                tex("white");
                color(0xa8b890);
                pair(0.05F, 0.105F, 0.06F, 0.02F, 0.165F, 0.06F, 0.02F, 0.135F);
                break;
            case "plague":
                tex("leather");
                color(0x2a2420);
                at(0, 0.17F, 0.12F, 0.1F, 0.205F, 0.13F, 0, 0.065F);
                at(0.1F, 0.205F, 0.13F, 0.23F, 0.205F, 0.13F, 0, 0.065F);
                at(0.225F, 0.4F, 0.42F, 0.24F, 0.38F, 0.4F, 0, 0);
                at(0.24F, 0.23F, 0.25F, 0.34F, 0.2F, 0.22F, 0, 0);
                tex("bone");
                color(0xb0a088);
                glPushMatrix();
                glTranslatef(0, 0.07F, 0.12F);
                glRotatef(108, 1, 0, 0);
                at(0, 0.11F, 0.1F, 0.3F, 0.02F, 0.02F, 0, 0);
                glPopMatrix();
                tex("white");
                color(0xb01820);
                pair(0.052F, 0.12F, 0.05F, 0.02F, 0.168F, 0.05F, 0.02F, 0.128F);
                break;
            case "crown":
                tex("white");
                color(0xb89040);
                at(0.232F, 0.225F, 0.25F, 0.272F, 0.24F, 0.265F, 0, 0);
                for (int i = 0; i < 8; i++) {
                    float a = i * 0.785F;
                    at(0.272F, 0.04F, 0.04F, i % 2 == 0 ? 0.36F : 0.32F, 0.008F, 0.008F, (float) Math.sin(a) * 0.105F, (float) Math.cos(a) * 0.118F);
                }
                color(0x9a1020);
                at(0.24F, 0.03F, 0.02F, 0.266F, 0.03F, 0.02F, 0, 0.13F);
                break;
            case "bandana":
                tex("cloth");
                color(c);
                at(0.2F, 0.222F, 0.242F, 0.25F, 0.224F, 0.244F, 0, -0.005F);
                at(0.25F, 0.222F, 0.242F, 0.302F, 0.14F, 0.15F, 0, -0.01F);
                at(0.1F, 0.1F, 0.02F, 0.22F, 0.05F, 0.03F, 0, -0.13F);
                break;
            case "sweater":
                torso("cloth", c, 0.008F);
                at(0.54F, 0.2F, 0.2F, 0.63F, 0.17F, 0.18F, 0, 0);
                color(c + 0x0c0c0c);
                at(-0.06F, 0.375F, 0.265F, 0, 0.375F, 0.265F, 0, -0.01F);
                break;
            case "biker":
                torso("leather", c, 0.006F);
                tex("white");
                color(0xc8c0a8);
                at(0.26F, 0.22F, 0.02F, 0.44F, 0.26F, 0.02F, 0, -0.15F);
                color(0x9a1c20);
                at(0.3F, 0.1F, 0.02F, 0.4F, 0.08F, 0.02F, 0, -0.157F);
                color(0xa8a8b0);
                at(0, 0.014F, 0.01F, 0.5F, 0.014F, 0.01F, 0, 0.134F);
                break;
            case "suit":
                torso("cloth", c, 0);
                tex("white");
                color(0xd8d4cc);
                at(0.26F, 0.05F, 0.02F, 0.56F, 0.15F, 0.02F, 0, 0.125F);
                color(0x8a1822);
                at(0.24F, 0.05F, 0.02F, 0.52F, 0.035F, 0.02F, 0, 0.138F);
                color(0xc0a050);
                at(0.06F, 0.02F, 0.02F, 0.08F, 0.02F, 0.02F, 0, 0.13F);
                at(0.15F, 0.02F, 0.02F, 0.17F, 0.02F, 0.02F, 0, 0.13F);
                break;
            case "hoodie":
                torso("cloth", c, 0.01F);
                at(0.5F, 0.34F, 0.22F, 0.64F, 0.3F, 0.16F, 0, -0.1F);
                color(0x2a2628);
                at(0.02F, 0.24F, 0.02F, 0.15F, 0.19F, 0.02F, 0, 0.135F);
                color(0xc8c0b0);
                pair(0.05F, 0.4F, 0.012F, 0.02F, 0.54F, 0.012F, 0.02F, 0.13F);
                break;
            case "fur":
                torso("coat", c, 0.05F);
                tex("coat");
                color(c + 0x141414);
                at(0.5F, 0.5F, 0.38F, 0.62F, 0.36F, 0.36F, 0, -0.02F);
                at(-0.08F, 0.46F, 0.35F, 0, 0.45F, 0.34F, 0, -0.01F);
                break;
            case "robe":
                torso("cloth", c, 0.01F);
                tex("white");
                color(0xe0dcd0);
                at(0.55F, 0.17F, 0.17F, 0.6F, 0.16F, 0.16F, 0, 0);
                tex("cloth");
                color(0x6a1820);
                at(0.02F, 0.38F, 0.28F, 0.08F, 0.385F, 0.285F, 0, -0.01F);
                break;
            case "trench":
                torso("leather", c, 0.015F);
                at(0.52F, 0.36F, 0.3F, 0.67F, 0.38F, 0.27F, 0, -0.04F);
                tex("leather");
                color(0x4a3a2c);
                at(0.02F, 0.385F, 0.295F, 0.07F, 0.39F, 0.3F, 0, -0.01F);
                tex("white");
                color(0xc0a050);
                at(0.02F, 0.05F, 0.02F, 0.07F, 0.05F, 0.02F, 0, 0.142F);
                at(0.38F, 0.055F, 0.02F, 0.44F, 0.03F, 0.02F, 0.12F, 0.137F);
                break;
            case "scarf":
                tex("cloth");
                color(c);
                at(0.52F, 0.29F, 0.29F, 0.62F, 0.23F, 0.24F, 0, 0);
                at(0.12F, 0.09F, 0.025F, 0.55F, 0.08F, 0.03F, 0.08F, 0.15F);
                color(0xc8c0b0);
                at(0.12F, 0.092F, 0.027F, 0.15F, 0.092F, 0.027F, 0.08F, 0.15F);
                break;
            case "chain":
                tex("white");
                color(0xc8a040);
                for (int s = -1; s <= 1; s += 2) for (int i = 0; i < 3; i++) { // link after link up to the shoulders
                    glPushMatrix();
                    glTranslatef(s * i * 0.037F, 0, 0.148F);
                    limb(0.345F + i * i * 0.021F, 0.03F, 0.02F, 0.35F + (i + 1) * (i + 1) * 0.021F, 0.03F, 0.02F, s * 0.037F, 0);
                    glPopMatrix();
                }
                at(0.27F, 0.06F, 0.02F, 0.35F, 0.05F, 0.02F, 0, 0.15F);
                break;
            case "belt":
                glPushMatrix();
                glTranslatef(0, 0.27F, 0);
                glRotatef(42, 0, 0, 1);
                tex("leather");
                color(0x5a3c26);
                at(-0.3F, 0.07F, 0.31F, 0.3F, 0.07F, 0.31F, 0, 0);
                tex("white");
                color(0xc09040);
                for (int i = -3; i <= 3; i++) at(i * 0.07F - 0.015F, 0.085F, 0.03F, i * 0.07F + 0.015F, 0.085F, 0.03F, 0, 0.16F);
                glPopMatrix();
                break;
            case "pack":
                tex("cloth");
                color(c);
                at(0.02F, 0.32F, 0.17F, 0.4F, 0.32F, 0.17F, 0, -0.21F);
                at(0.4F, 0.33F, 0.18F, 0.5F, 0.26F, 0.12F, 0, -0.2F);
                at(0.06F, 0.2F, 0.06F, 0.22F, 0.2F, 0.06F, 0, -0.31F);
                tex("leather");
                color(0x3a2a20);
                pair(0.14F, 0.1F, 0.045F, 0.28F, 0.56F, 0.045F, 0.27F, 0);
                break;
            default:
        }
    }

    /** What is worn on the body: over the torso, in its joints. */
    private static void clothes(Puppet p, String spare) {
        if (wears(p, "vest")) part("on.vest", () -> {
            tex("armor");
            color(0x565c4a);
            limb(-0.02F, 0.37F, 0.27F, 0.3F, 0.42F, 0.29F, 0, 0);
            limb(0.3F, 0.42F, 0.29F, 0.53F, 0.4F, 0.26F, 0, 0);
        });
        if (wears(p, "jacket")) part("on.jacket" + hue(p, "jacket"), () -> {
            tex("leather");
            color(cloth("jacket", hue(p, "jacket")));
            at(-0.05F, 0.38F, 0.27F, 0.3F, 0.42F, 0.28F, 0, -0.012F);
            at(0.3F, 0.42F, 0.28F, 0.56F, 0.47F, 0.25F, 0, -0.012F);
            tex("white");
            color(0xb8b8c0);
            for (int i = -1; i <= 1; i += 2) {
                glPushMatrix();
                glTranslatef(i * 0.19F, 0, 0);
                limb(0.5F, 0.05F, 0.2F, 0.6F, 0.02F, 0.12F, 0, 0);
                glPopMatrix();
            }
        });
        if (wears(p, "coat")) part("on.coat" + hue(p, "coat"), () -> {
            tex("coat");
            color(cloth("coat", hue(p, "coat")));
            at(0, 0.38F, 0.27F, 0.3F, 0.42F, 0.28F, 0, -0.01F);
            at(0.3F, 0.42F, 0.28F, 0.56F, 0.47F, 0.25F, 0, -0.01F);
            at(0.52F, 0.3F, 0.27F, 0.66F, 0.34F, 0.24F, 0, -0.04F);
        });
        for (String s : BODY) if (wears(p, s)) part("on." + s + hue(p, s), () -> worn(s, hue(p, s)));
        if (wears(p, "rosary")) part("on.rosary", () -> {
            tex("white");
            color(0xc8a050);
            limb(0.2F, 0.05F, 0.3F, 0.34F, 0.05F, 0.3F, 0, 0);
            limb(0.26F, 0.11F, 0.3F, 0.29F, 0.11F, 0.3F, 0, 0);
            limb(0.34F, 0.02F, 0.3F, 0.56F, 0.22F, 0.24F, 0, 0);
        });
        String hung = first(HUNG, p);
        if (!hung.isEmpty()) part("on." + hung, () -> {
            tex("white");
            color(hung.equals("fang") ? 0x3a2a20 : 0xa8a49a);
            for (int s = -1; s <= 1; s += 2) {
                glPushMatrix();
                glTranslatef(0, 0, 0.142F);
                limb(0.36F, 0.012F, 0.014F, 0.57F, 0.012F, 0.012F, s * 0.085F, -0.03F);
                glPopMatrix();
            }
            color(hung.equals("fang") ? 0xe8dcc0 : hung.equals("eye") ? 0xe8e8e8 : hung.equals("locket") ? 0xc09a40 : 0xb8bcc4);
            at(hung.equals("fang") ? 0.25F : 0.29F, hung.equals("fang") ? 0.01F : 0.055F, 0.02F, 0.365F, hung.equals("fang") ? 0.045F : 0.05F, 0.02F, 0, 0.148F);
            if (hung.equals("eye")) {
                color(0x2060a0);
                at(0.315F, 0.024F, 0.01F, 0.34F, 0.024F, 0.01F, 0, 0.16F);
            }
        });
        if (wears(p, "skull")) part("on.skull", () -> {
            glPushMatrix();
            glTranslatef(0.17F, -0.08F, 0.13F);
            tex("bone");
            color(0xe8dcc0);
            limb(0, 0.09F, 0.1F, 0.12F, 0.13F, 0.13F, 0, 0);
            tex("white");
            color(0x140c0c);
            at(0.05F, 0.03F, 0.142F, 0.08F, 0.03F, 0.142F, -0.03F, 0);
            at(0.05F, 0.03F, 0.142F, 0.08F, 0.03F, 0.142F, 0.03F, 0);
            glPopMatrix();
        });
        if (!spare.isEmpty()) { // the second weapon hangs on the back
            glPushMatrix();
            glTranslatef(0.1F, 0.42F, -0.2F);
            glRotatef(28, 0, 0, 1);
            if (spare.equals("cane")) glRotatef(34, 1, 0, 0);
            else if (!java.util.Arrays.asList(GUNS)
                .contains(spare)) glRotatef(-HOLD, 1, 0, 0);
            weapon(p.rig(spare));
            glPopMatrix();
        }
    }

    private static void hat(Puppet p) {
        for (String s : HEAD) if (wears(p, s)) part("on." + s + hue(p, s), () -> worn(s, hue(p, s)));
        if (wears(p, "mask")) part("on.mask", () -> {
            tex("white");
            color(0xf0e8dc);
            limb(0.01F, 0.13F, 0.245F, 0.1F, 0.2F, 0.262F, 0, 0);
            limb(0.1F, 0.2F, 0.262F, 0.24F, 0.2F, 0.25F, 0, 0);
            color(0x100808);
            for (int i = -1; i <= 1; i += 2) {
                glPushMatrix();
                glTranslatef(i * 0.05F, 0, 0);
                limb(0.13F, 0.05F, 0.27F, 0.165F, 0.04F, 0.268F, 0, 0);
                glPopMatrix();
            }
            color(0xb01020);
            limb(0.045F, 0.09F, 0.262F, 0.06F, 0.12F, 0.265F, 0, 0);
        });
        if (wears(p, "helmet")) part("on.helmet", () -> {
            tex("metal");
            color(0x5a6450);
            limb(0.16F, 0.27F, 0.3F, 0.27F, 0.26F, 0.29F, 0, -0.01F);
            limb(0.27F, 0.26F, 0.29F, 0.36F, 0.14F, 0.16F, 0, -0.01F);
        });
        if (wears(p, "hat")) part("on.hat" + hue(p, "hat"), () -> {
            tex("cloth");
            color(cloth("hat", hue(p, "hat")));
            limb(0.225F, 0.44F, 0.46F, 0.245F, 0.42F, 0.44F, 0, 0);
            limb(0.245F, 0.24F, 0.26F, 0.4F, 0.18F, 0.22F, 0, 0);
            color(0x801820);
            limb(0.245F, 0.246F, 0.266F, 0.28F, 0.24F, 0.26F, 0, 0);
        });
    }

    static float eyeHeight(Puppet p) {
        if (p.model.equals("deer")) return 1.5F;
        return 1.95F * Float.parseFloat(LOOK.getOrDefault(p.model, LOOK.get("guard"))[7].split(" ")[0]);
    }

    /** Joints are moved fifteen times a second, as on the old hardware; the caller has translated to the feet and turned to yaw. */
    static boolean flat;

    static void draw(Puppet p, float t) {
        if (p.model.equals("deer")) {
            deer(p, t);
            return;
        }
        if (p.model.equals("quad")) {
            screws(p, t);
            return;
        }
        boolean claws = (p.flags & 4) != 0;
        if (t - p.lastPose > 1 / 15F || t < p.lastPose) {
            float[] q = target(p, t, claws);
            boolean first = p.lastPose < -90;
            p.lastPose = t;
            for (int i = 0; i < 17; i++) p.pose[i] += (q[i] - p.pose[i]) * (first ? 1 : 0.55F);
            String c2 = claws ? "" : first(p, MELEE), g2 = claws ? "" : first(p, GUNS);
            boolean busy = p.down() || p.sit || t < p.talkEnd || t - p.animStart < 1.1F && !p.anim.equals("attack") && !p.anim.equals("slam") && !p.anim.equals("shoot");
            if (!busy && both(p, c2)) grab(p.pose, 0.045F, -0.11F);
            else if (!busy && c2.isEmpty() && both(p, g2)) grab(p.pose, -0.26F, 0.02F);
        }
        round = 0.24F;
        person(p, t, claws);
        round = 0;
    }

    private static void person(Puppet p, float t, boolean claws) {
        float[] q = p.pose;
        if (!Float.isNaN(p.gaze)) q[6] = p.gaze;
        String model = LOOK.containsKey(p.model) ? variant(p.model, p.look) : "guard";
        String[] l = LOOK.get(model);
        String[] size = l[7].split(" ");
        float h = Float.parseFloat(size[0]), w = Float.parseFloat(size[1]);
        glPushMatrix();
        glScalef(h * (0.5F + w / 2), h, h * (0.5F + w / 2));
        glTranslatef(0, 0.92F + q[0], 0);
        glRotatef(q[1], 1, 0, 0);
        glRotatef(q[2], 0, 0, 1);
        String leg = first(LEGS, p), foot = first(FEET, p);
        for (int s = -1; s <= 1; s += 2) {
            glPushMatrix();
            glTranslatef(s * 0.11F, 0, 0);
            glRotatef(-q[s < 0 ? 13 : 15], 1, 0, 0);
            part((leg.isEmpty() ? model : leg + hue(p, leg)) + ".thigh", () -> {
                tex(leg.equals("leathers") ? "leather" : "cloth");
                color(leg.isEmpty() ? hex(l[5]) : cloth(leg, hue(p, leg)));
                limb(0.04F, 0.2F, 0.22F, -0.45F, 0.14F, 0.15F, 0, 0);
                if (leg.equals("cargo")) limb(-0.16F, 0.215F, 0.12F, -0.32F, 0.2F, 0.12F, 0, 0);
            });
            glTranslatef(0, -0.45F, 0);
            glRotatef(q[s < 0 ? 14 : 16], 1, 0, 0);
            part(model + ".shin" + leg + hue(p, leg) + foot + hue(p, foot), () -> {
                tex(leg.equals("leathers") ? "leather" : "cloth");
                color(leg.isEmpty() ? hex(l[5]) : cloth(leg, hue(p, leg)));
                limb(0.02F, 0.145F, 0.16F, -0.4F, 0.11F, 0.12F, 0, 0);
                if (leg.equals("greaves")) {
                    tex("metal");
                    color(0x5a5e58);
                    limb(0.05F, 0.15F, 0.12F, -0.12F, 0.15F, 0.1F, 0, 0.05F);
                    limb(-0.13F, 0.13F, 0.1F, -0.32F, 0.11F, 0.09F, 0, 0.045F);
                }
                if (!foot.isEmpty()) {
                    shoe(foot, cloth(foot, hue(p, foot)));
                    return;
                }
                boolean boots = l[8].contains("boots") || l[8].contains("lamp");
                tex("leather");
                color(0x1c1a1e);
                if (boots) limb(-0.18F, 0.18F, 0.19F, -0.42F, 0.15F, 0.17F, 0, 0);
                limb(-0.38F, 0.13F, 0.16F, -0.47F, 0.15F, 0.3F, 0, 0.06F);
            });
            glPopMatrix();
        }
        glRotatef(q[3], 1, 0, 0);
        glRotatef(q[4], 0, 1, 0);
        String melee = claws ? "" : first(p, MELEE), gun = claws ? "" : first(p, GUNS);
        boolean shootNow = p.anim.equals("shoot") && t - p.animStart < 0.6F;
        String held = !gun.isEmpty() && (shootNow || melee.isEmpty()) ? gun : melee;
        String left = "";
        if (p.hero >= 0 && !claws && !p.stowed) { // a weapon in each hand
            String[] both = p.plain()
                .substring(1)
                .split(",");
            java.util.List<String> all = new java.util.ArrayList<>(java.util.Arrays.asList(MELEE));
            all.addAll(java.util.Arrays.asList(GUNS));
            if (both.length > 1 && all.contains(both[0]) && all.contains(both[1])) left = both[0].equals(held) ? both[1] : both[0];
        }
        String second = left;
        clothes(p, "");
        hang(p);
        String[] coat = skirt(p, l[6]);
        part(model + ".torso", () -> {
            String[] c = l[4].split(" ");
            tex(c[0]);
            color(hex(c[1]));
            limb(-0.06F, 0.33F, 0.22F, 0.3F, 0.38F, 0.24F, 0, 0);
            limb(0.3F, 0.38F, 0.24F, 0.54F, 0.44F, 0.22F, 0, -0.01F);
            limb(0.54F, 0.44F, 0.22F, 0.6F, 0.16F, 0.15F, 0, 0);
            tex("leather");
            color(0x201a18);
            limb(-0.03F, 0.345F, 0.235F, 0.03F, 0.345F, 0.235F, 0, 0);
            if (l[8].contains("chain")) {
                tex("white");
                color(0xb0b0b8);
                limb(0.42F, 0.24F, 0.262F, 0.45F, 0.24F, 0.262F, 0, 0);
            }
            if (l[8].contains("pearls") || l[8].contains("scarf")) {
                tex("cloth");
                color(l[8].contains("pearls") ? 0xf0ece4 : 0x8a2030);
                limb(0.53F, 0.25F, 0.25F, 0.6F, 0.2F, 0.2F, 0, 0);
            }
            if (l[8].contains("apron")) {
                tex("cloth");
                color(0xc8c0b0);
                at(-0.3F, 0.32F, 0.02F, 0.34F, 0.26F, 0.02F, 0, 0.14F);
            }
            if (l[8].contains("bag") || l[8].contains("pack")) {
                boolean sack = l[8].contains("pack");
                tex("leather");
                color(sack ? 0x3a4a5a : 0x6a5238);
                if (sack) {
                    at(0.05F, 0.3F, 0.16F, 0.5F, 0.26F, 0.14F, 0, -0.2F);
                    pair(0.13F, 0.1F, 0.04F, 0.27F, 0.55F, 0.04F, 0.24F, 0);
                } else {
                    at(-0.18F, 0.1F, 0.32F, 0.08F, 0.09F, 0.28F, 0.25F, 0);
                    at(0.08F, 0.03F, 0.26F, 0.56F, 0.03F, 0.2F, 0.17F, 0);
                }
            }
            if (l[8].contains("furcollar")) {
                tex("fur");
                color(0xb8a890);
                at(0.46F, 0.4F, 0.3F, 0.6F, 0.3F, 0.27F, 0, 0);
            }
            if (c[0].equals("vest")) { // seen from afar
                tex("white");
                color(0xe8f0a0);
                limb(0.12F, 0.372F, 0.246F, 0.17F, 0.377F, 0.248F, 0, 0);
                limb(0.3F, 0.388F, 0.249F, 0.35F, 0.394F, 0.247F, 0, 0);
            }
            if (l[8].contains("camera")) {
                tex("leather");
                color(0x2a2a30);
                glTranslatef(0, 0.24F, 0.16F);
                limb(0, 0.18F, 0.08F, 0.11F, 0.18F, 0.08F, 0, 0);
                color(0x90a0c0);
                limb(0.02F, 0.07F, 0.14F, 0.09F, 0.07F, 0.14F, 0, 0);
                glTranslatef(0, -0.24F, -0.16F);
            }
            if (l[8].contains("rose")) {
                tex("white");
                color(0x141014);
                at(0.44F, 0.07F, 0.27F, 0.51F, 0.07F, 0.27F, 0.12F, 0);
            }
            if (l[8].contains("lamp")) {
                tex("white");
                color(0xfff6d0);
                at(0.46F, 0.05F, 0.27F, 0.51F, 0.05F, 0.27F, -0.13F, 0);
            }
            if (l[8].contains("photo")) { // whom they have lost
                tex("white");
                color(0xe8e0d0);
                at(0.32F, 0.1F, 0.02F, 0.44F, 0.1F, 0.02F, -0.09F, 0.15F);
                color(0x4a3a34);
                at(0.345F, 0.07F, 0.02F, 0.425F, 0.07F, 0.02F, -0.09F, 0.154F);
                color(0xd8b8a0);
                at(0.37F, 0.03F, 0.02F, 0.41F, 0.03F, 0.02F, -0.09F, 0.158F);
            }
            if (l[8].contains("bandolier")) for (int i = 0; i < 8; i++) {
                tex("metal");
                color(i % 2 == 0 ? 0xb02820 : 0xa03018);
                at(0.1F + i * 0.055F, 0.035F, 0.035F, 0.16F + i * 0.055F, 0.035F, 0.035F, -0.16F + i * 0.045F, 0.145F);
                color(0xc8a040);
                at(0.1F + i * 0.055F, 0.038F, 0.038F, 0.115F + i * 0.055F, 0.038F, 0.038F, -0.16F + i * 0.045F, 0.145F);
            }
            if (l[8].contains("tabard")) {
                boolean red = l[0].equals("templar"), white = l[0].equals("swatlead");
                tex("cloth");
                color(white ? 0xe8e4da : red ? 0x8a1422 : 0x2a1830);
                at(-0.3F, 0.24F, 0.02F, 0.5F, 0.2F, 0.02F, 0, 0.15F);
                tex("white");
                color(white ? 0xb01818 : 0xd8b050); // a cross for some, a crowned key for the others
                at(0.14F, 0.035F, 0.02F, 0.44F, 0.035F, 0.02F, 0, 0.163F);
                at(white ? 0.32F : 0.17F, white ? 0.14F : 0.09F, 0.02F, white ? 0.36F : 0.21F, white ? 0.14F : 0.09F, 0.02F, white ? 0 : 0.03F, 0.163F);
                if (!white) at(0.4F, 0.11F, 0.02F, 0.46F, 0.13F, 0.02F, 0, 0.163F);
            }
            if (l[8].contains("tank")) {
                tex("metal");
                for (int s = -1; s <= 1; s += 2) {
                    color(s < 0 ? 0x8a2018 : 0x6a7058);
                    at(0.08F, 0.13F, 0.13F, 0.5F, 0.13F, 0.13F, s * 0.085F, -0.2F);
                    color(0x9a9ca0);
                    at(0.5F, 0.06F, 0.06F, 0.56F, 0.04F, 0.04F, s * 0.085F, -0.2F);
                }
                color(0x3a3e30); // cans on the belt
                for (int i = -1; i <= 1; i++) at(-0.02F, 0.06F, 0.06F, 0.09F, 0.06F, 0.06F, i * 0.1F, 0.16F);
            }
            if (l[8].contains("core")) {
                tex("metal");
                color(0x2a3038);
                at(0.24F, 0.17F, 0.04F, 0.42F, 0.17F, 0.04F, 0, 0.14F);
                tex("white");
                color(0x70f0ff);
                at(0.29F, 0.08F, 0.02F, 0.37F, 0.08F, 0.02F, 0, 0.168F);
            }
            if (l[8].contains("wings")) for (int s = -1; s <= 1; s += 2) {
                glPushMatrix();
                glTranslatef(s * 0.12F, 0.46F, -0.13F);
                glRotatef(s * 28, 0, 1, 0);
                glRotatef(-s * 48, 0, 0, 1);
                tex("stone");
                color(0x84868e);
                limb(0, 0.08F, 0.07F, 0.62F, 0.05F, 0.05F, 0, -0.02F); // the arm of the wing
                glTranslatef(0, 0.62F, -0.02F);
                glRotatef(-s * 92, 0, 0, 1);
                limb(0, 0.05F, 0.05F, 0.7F, 0.015F, 0.02F, 0, 0);
                glRotatef(-s * 24, 0, 0, 1);
                color(0x5c5a64);
                limb(0, 0.05F, 0.02F, 0.3F, 0.34F, 0.02F, -s * 0.14F, 0);
                limb(0.3F, 0.34F, 0.02F, 0.6F, 0.05F, 0.015F, -s * 0.14F, 0);
                glPopMatrix();
            }
            if (l[8].contains("tar")) { // it has no skin, it only runs down for ever
                tex("white");
                for (int i = 0; i < 11; i++) {
                    double a = i * 0.571;
                    float x = (float) Math.sin(a) * 0.21F, z = (float) Math.cos(a) * 0.15F, y = 0.56F - (i * 7 % 5) * 0.05F, run = 0.25F + (i * 5 % 7) * 0.06F;
                    color(i % 4 == 0 ? 0x1c2814 : 0x070a06);
                    at(y - run, 0.05F, 0.05F, y, 0.09F, 0.08F, x, z);
                }
                color(0x040604);
                at(0.46F, 0.5F, 0.34F, 0.66F, 0.24F, 0.22F, 0, -0.03F);
                color(0xff9020); // an ember somewhere inside
                at(0.24F, 0.05F, 0.02F, 0.3F, 0.08F, 0.02F, 0.03F, 0.125F);
            }
            if (l[8].contains("quills")) for (int i = 0; i < 9; i++) { // stakes that have grown through the back
                glPushMatrix();
                glTranslatef((i % 3 - 1) * 0.13F, 0.18F + i / 3 * 0.17F, -0.1F);
                glRotatef(-62 + i / 3 * 13, 1, 0, 0);
                glRotatef((i % 3 - 1) * -24, 0, 0, 1);
                tex("bark");
                color(0x9a8468);
                limb(0, 0.05F, 0.05F, 0.36F + i * 5 % 4 * 0.09F, 0.008F, 0.008F, 0, 0);
                glPopMatrix();
            }
            if (l[8].contains("chestmaw")) {
                tex("white");
                color(0x240406);
                at(0.06F, 0.12F, 0.03F, 0.46F, 0.15F, 0.03F, 0, 0.115F);
                tex("bone");
                color(0xe8dcb8);
                for (int s = -1; s <= 1; s += 2) for (int i = 0; i < 6; i++) {
                    glPushMatrix();
                    glTranslatef(s * 0.085F, 0.09F + i * 0.065F, 0.135F);
                    glRotatef(s * 78, 0, 0, 1);
                    limb(0, 0.035F, 0.03F, 0.085F, 0.006F, 0.006F, 0, 0.012F);
                    glPopMatrix();
                }
                tex("flesh"); // a second head that did not want to
                color(0xb08878);
                at(0.5F, 0.15F, 0.15F, 0.72F, 0.13F, 0.14F, 0.23F, 0.03F);
                color(0x100404);
                at(0.62F, 0.03F, 0.01F, 0.65F, 0.03F, 0.01F, 0.2F, 0.105F);
                at(0.62F, 0.03F, 0.01F, 0.65F, 0.03F, 0.01F, 0.26F, 0.105F);
                at(0.54F, 0.06F, 0.01F, 0.58F, 0.04F, 0.01F, 0.23F, 0.108F);
            }
            if (l[8].contains("tail")) {
                tex("cloth");
                color(0xa07868);
                glPushMatrix();
                glTranslatef(0, 0, -0.1F);
                glRotatef(-60, 1, 0, 0);
                limb(0, 0.07F, 0.07F, -0.8F, 0.02F, 0.02F, 0.1F, 0);
                glPopMatrix();
            }
        });
        if (l[8].contains("limbs")) for (int s = -1; s <= 1; s += 2) for (int k = 0; k < 3; k++) { // arms of other people out of the back, never still
            boolean pale = k == 1;
            float w2 = (float) Math.sin(t * (1.3 + k * 0.37) + k * 2 + s) * (p.down() ? 0 : 9);
            glPushMatrix();
            glTranslatef(s * 0.13F, 0.2F + k * 0.15F, -0.12F);
            glRotatef(s * (52 + k * 8) + w2, 0, 1, 0);
            glRotatef(-58 + k * 26 + w2, 1, 0, 0);
            part("weaver.arm" + k, () -> {
                tex("flesh");
                color(pale ? 0xc0a090 : 0x9a6a60);
                limb(0, 0.09F, 0.09F, 0.42F, 0.06F, 0.06F, 0, 0);
                glTranslatef(0, 0.42F, 0);
                glRotatef(96, 1, 0, 0);
                limb(0, 0.06F, 0.06F, 0.46F, 0.035F, 0.035F, 0, 0);
                tex("bone");
                color(0xd8c8a0);
                limb(0.46F, 0.03F, 0.03F, 0.74F, 0.004F, 0.004F, 0, 0.05F);
            });
            glPopMatrix();
        }
        if (!coat[0].equals("-")) {
            // the skirt of the coat is hung from the waist and swings with the steps
            float len = Float.parseFloat(coat[0]);
            glPushMatrix();
            glRotatef(-q[3] * 0.8F - (p.sit ? 0 : p.moving * 9), 1, 0, 0);
            float sway = (float) Math.sin(p.step) * 0.07F * p.moving;
            tex("coat");
            color(hex(coat[1]));
            if (p.sit) limb(0.1F, 0.38F, 0.27F, -0.12F, 0.44F, 0.3F, 0, 0);
            else limb(0.12F, 0.37F, 0.26F, -len, 0.46F + len * 0.16F, 0.32F + len * 0.2F, sway, -0.03F);
            glPopMatrix();
        }
        for (int s = -1; s <= 1; s += 2) {
            boolean right = s < 0; // the model looks along +z, its right hand is at -x
            glPushMatrix();
            glTranslatef(s * 0.25F, 0.5F, 0);
            glRotatef(-q[right ? 10 : 7], 1, 0, 0);
            glRotatef(s * q[right ? 11 : 8], 0, 0, 1);
            boolean sleeve = !model.equals("dancer") && !model.equals("lady");
            part(model + ".arm" + sleeve, () -> {
                String[] c = l[4].split(" ");
                boolean print = c[0].equals("suit") || c[0].equals("armor") || c[0].equals("anarch") || c[0].equals("velvet");
                tex(sleeve ? print ? "cloth" : c[0] : "skin");
                color(sleeve ? hex(c[1]) : hex(l[2]));
                limb(0.06F, 0.15F, 0.16F, -0.28F, 0.11F, 0.12F, 0, 0);
            });
            glTranslatef(0, -0.28F, 0);
            glRotatef(-q[right ? 12 : 9], 1, 0, 0);
            part(model + ".fore" + sleeve + claws, () -> {
                String[] c = l[4].split(" ");
                boolean print = c[0].equals("suit") || c[0].equals("armor") || c[0].equals("anarch") || c[0].equals("velvet");
                tex(sleeve ? print ? "cloth" : c[0] : "skin");
                color(sleeve ? hex(c[1]) : hex(l[2]));
                limb(0.02F, 0.115F, 0.125F, -0.24F, 0.09F, 0.1F, 0, 0);
                tex("skin");
                color(hex(l[2]));
                limb(-0.24F, 0.07F, 0.1F, -0.36F, 0.06F, 0.11F, 0, 0.01F);
                if (claws || l[8].contains("claws")) {
                    float n = claws ? 0.24F : 0.12F;
                    tex("white");
                    color(claws ? 0xe8dcc0 : 0x6a604c);
                    for (int i = -1; i <= 1; i++) {
                        glPushMatrix();
                        glTranslatef(i * 0.03F, -0.34F, 0.03F);
                        limb(0, 0.02F, 0.03F, -n, 0.004F, 0.004F, i * 0.03F, 0.05F);
                        glPopMatrix();
                    }
                }
            });
            glTranslatef(0, -0.32F, 0.02F);
            boolean shooting = p.anim.equals("shoot") && t - p.animStart < 0.6F;
            if (dressed(p)) {
                int rings = 0;
                String worn = "";
                for (String s2 : p.look.split(",")) for (String r2 : RINGS) if (s2.equals(r2) || s2.startsWith(r2 + ".")) if (rings++ == (right ? 1 : 0)) worn = r2;
                boolean ring = !worn.isEmpty();
                String on = worn;
                if (ring || !right && wears(p, "watch")) {
                    part("on.hand" + on, () -> {
                        tex("white");
                        color(on.equals("bonering") ? 0xe0d4b8 : on.equals("nut") ? 0x8a8a92 : on.equals("signet") ? 0xb8b8c0 : 0xe0b840);
                        if (ring) limb(-0.01F, 0.075F, 0.125F, 0.012F, 0.075F, 0.125F, 0, -0.01F);
                        else limb(0.09F, 0.105F, 0.115F, 0.13F, 0.105F, 0.115F, 0, -0.02F);
                    });
                }
                if (right && !p.sit && !held.isEmpty()) weapon(p.rig(held));
                if (!right && !p.sit && !second.isEmpty()) weapon(p.rig(second));
            } else if (right && (p.flags & 32) != 0 && !claws && (shooting || !l[8].contains("bat") && !l[8].contains("cane"))) part("gun", () -> {
                tex("leather");
                color(0x4a4a54);
                limb(0.02F, 0.035F, 0.06F, -0.2F, 0.035F, 0.05F, 0, 0);
                limb(0.03F, 0.03F, 0.05F, 0, 0.03F, 0.12F, 0, -0.06F);
            });
            else if (right && !p.sit) {
                if (l[8].contains("bat") && !claws) part("bat", () -> {
                    glPushMatrix();
                    glRotatef(HOLD, 1, 0, 0);
                    tex("wood");
                    color(0xe0c8a0);
                    limb(-0.12F, 0.035F, 0.035F, 0.72F, 0.085F, 0.085F, 0, 0);
                    glPopMatrix();
                });
                if (l[8].contains("cane")) part("cane", () -> {
                    glPushMatrix();
                    glRotatef(-34, 1, 0, 0);
                    tex("white");
                    color(0x1c161c);
                    limb(0.02F, 0.03F, 0.03F, -0.72F, 0.02F, 0.02F, 0, 0);
                    color(0xd8d8e4);
                    limb(0.02F, 0.06F, 0.06F, 0.1F, 0.05F, 0.05F, 0, 0);
                    glPopMatrix();
                });
                if (l[8].contains("staff")) part("staff", () -> {
                    glPushMatrix();
                    glRotatef(25, 1, 0, 0);
                    tex("bark");
                    color(0xd0b890);
                    limb(-0.8F, 0.03F, 0.03F, 0.9F, 0.06F, 0.06F, 0.05F, 0);
                    glPopMatrix();
                });
            }
            if (!right && l[8].contains("flash") && !p.down()) part("flash", () -> {
                tex("white");
                color(0xff4040);
                limb(0, 0.05F, 0.05F, -0.1F, 0.05F, 0.05F, 0, 0);
            });
            glPopMatrix();
        }
        glTranslatef(0, 0.6F, 0);
        glRotatef(q[6], 0, 1, 0);
        glRotatef(q[5], 1, 0, 0);
        part(model + ".head", () -> head(l));
        hat(p);
        if (p.beast() || p.model.equals("watcher") || p.model.equals("barabul")) { // two coals, or nothing at all
            if (!flat && p.beast()) {
                uni("tint", 0, 0, 0, 0);
                uni("emit", 1);
                part("beast.eyes", () -> {
                    tex("white");
                    color(0xff2010);
                    for (int s = -1; s <= 1; s += 2) {
                        glPushMatrix();
                        glTranslatef(s * 0.052F, 0.135F, 0.125F);
                        glRotatef(s * 24, 0, 0, 1);
                        limb(-0.014F, 0.07F, 0.012F, 0.016F, 0.05F, 0.012F, 0, 0);
                        glPopMatrix();
                    }
                });
                uni("emit", 0);
                night();
            }
        } else if (l[8].contains("glasses") || l[1].startsWith("ff") || claws) {
            uni("emit", 1);
            part(model + ".eyes" + claws, () -> {
                tex("white");
                boolean lens = l[8].contains("glasses");
                color(claws ? 0xffe040 : l[8].contains("glassesclear") ? 0xa0c8c8 : hex(l[1].split(",")[0]));
                for (int s = -1; s <= 1; s += 2) {
                    glPushMatrix();
                    glTranslatef(s * 0.05F, 0.135F, 0.112F);
                    if (lens) limb(-0.028F, 0.04F, 0.012F, 0.028F, 0.062F, 0.012F, 0, 0);
                    else limb(-0.009F, 0.03F, 0.008F, 0.009F, 0.03F, 0.008F, 0, 0);
                    glPopMatrix();
                }
            });
            uni("emit", 0);
        }
        glPopMatrix();
    }

    /** The colour of a body the Beast has taken. */
    static void night() {
        uni("tint", 0.012F, 0.004F, 0.016F, 0.97F);
    }

    /** What stands behind it: the bull of the Brujah, the raven of the Malkavians, the wolf of the Gangrel, the lion of the Ventrue, a bat for all others. */
    static void omen(Puppet p, float t) {
        String kind = java.util.Arrays.asList("brujah", "malkavian", "gangrel", "ventrue", "kira", "leshek").contains(p.model) ? p.model.equals("kira") ? "malkavian" : p.model.equals("leshek") ? "gangrel" : p.model : "bat";
        float s = (float) Math.sin(t * 1.9 + p.id), k = 1 + 0.04F * (float) Math.sin(t * 5.3);
        glPushMatrix();
        glTranslatef(0.05F * s, 0, -0.6F);
        glScalef(k, k + 0.02F * s, k);
        glRotatef(9 + 3 * s, 1, 0, 0);
        part("omen", () -> {
            tex("white");
            color(0xffffff);
            limb(0.25F, 0.1F, 0.06F, 1.1F, 0.8F, 0.3F, 0, 0);
            limb(1.1F, 0.8F, 0.3F, 1.75F, 1.35F, 0.4F, 0, 0.05F);
            limb(1.75F, 1.35F, 0.4F, 2.05F, 0.5F, 0.34F, 0, 0.12F);
            for (int i = -3; i <= 3; i++) { // rags of shadow
                glPushMatrix();
                glTranslatef(i * 0.13F, 1.1F, -0.02F);
                glRotatef(i * 7, 0, 0, 1);
                limb(0, 0.16F, 0.1F, i % 2 == 0 ? -1.08F : -0.85F, 0.01F, 0.01F, 0, 0);
                glPopMatrix();
            }
        });
        for (int i = -1; i <= 1; i += 2) { // arms that reach round the prey
            glPushMatrix();
            glTranslatef(i * 0.62F, 1.72F, 0.06F);
            glRotatef(i * (30 + 5 * (float) Math.sin(t * 2.7 + i)), 0, 0, 1);
            glRotatef(-24 + 6 * (float) Math.sin(t * 3.3 + i), 1, 0, 0);
            part("omen.arm", () -> {
                tex("white");
                color(0xffffff);
                limb(0.05F, 0.3F, 0.26F, -0.75F, 0.17F, 0.16F, 0, 0);
                limb(-0.75F, 0.17F, 0.16F, -1.3F, 0.24F, 0.14F, 0, 0.16F);
                for (int f = -1; f <= 2; f++) {
                    glPushMatrix();
                    glTranslatef(f * 0.08F - 0.04F, -1.28F, 0.16F);
                    glRotatef(f * 9, 0, 0, 1);
                    limb(0, 0.05F, 0.06F, -0.42F, 0.006F, 0.006F, 0, 0.1F);
                    glPopMatrix();
                }
            });
            glPopMatrix();
        }
        glTranslatef(0, 2.05F, 0.14F);
        glRotatef(5 * (float) Math.sin(t * 1.3), 0, 1, 0);
        part("omen." + kind, () -> {
            tex("white");
            color(0xffffff);
            switch (kind) {
                case "brujah":
                    limb(0, 0.5F, 0.36F, 0.4F, 0.4F, 0.32F, 0, 0);
                    glPushMatrix();
                    glTranslatef(0, 0.16F, 0.12F);
                    glRotatef(72, 1, 0, 0);
                    limb(0, 0.34F, 0.3F, 0.34F, 0.26F, 0.22F, 0, 0);
                    glPopMatrix();
                    for (int i = -1; i <= 1; i += 2) {
                        spike(i * 0.16F, 0.3F, 0, 0, -i * 78, 0.13F, 0.42F);
                        spike(i * 0.55F, 0.36F, 0, 8, -i * 12, 0.11F, 0.62F);
                    }
                    break;
                case "malkavian":
                    limb(0, 0.3F, 0.32F, 0.34F, 0.26F, 0.3F, 0, 0.02F);
                    spike(0, 0.2F, 0.12F, 104, 0, 0.17F, 0.62F);
                    for (int i = -1; i <= 1; i += 2) for (int f = 0; f < 6; f++) spike(i * (0.3F + f * 0.07F), -0.25F - f * 0.05F, -0.1F, 0, -i * (22 + f * 21), 0.24F, 1.5F - f * 0.13F);
                    for (int f = -2; f <= 2; f++) spike(f * 0.05F, 0.3F, -0.06F, -24, -f * 16, 0.06F, 0.3F);
                    break;
                case "gangrel":
                    limb(0, 0.4F, 0.36F, 0.36F, 0.34F, 0.3F, 0, 0);
                    glPushMatrix();
                    glTranslatef(0, 0.18F, 0.1F);
                    glRotatef(82, 1, 0, 0);
                    limb(0, 0.27F, 0.24F, 0.5F, 0.13F, 0.13F, 0, 0);
                    glPopMatrix();
                    spike(0, 0.06F, 0.12F, 112, 0, 0.17F, 0.4F);
                    for (int i = -1; i <= 1; i += 2) spike(i * 0.14F, 0.3F, -0.02F, -8, -i * 14, 0.17F, 0.44F);
                    for (int f = 0; f < 7; f++) spike((f - 3) * 0.17F, -0.2F - Math.abs(f - 3) * 0.03F, -0.1F, -34, -(f - 3) * 15, 0.16F, 0.5F);
                    break;
                case "ventrue":
                    limb(0, 0.36F, 0.34F, 0.38F, 0.34F, 0.3F, 0, 0);
                    glPushMatrix();
                    glTranslatef(0, 0.14F, 0.12F);
                    glRotatef(80, 1, 0, 0);
                    limb(0, 0.28F, 0.24F, 0.26F, 0.2F, 0.16F, 0, 0);
                    glPopMatrix();
                    for (int f = 0; f < 14; f++) if (f < 6 || f > 8) spike((float) Math.sin(f * Math.PI / 7) * 0.2F, 0.18F + (float) Math.cos(f * Math.PI / 7) * 0.2F, -0.08F, 0, -f * 360F / 14, 0.2F, 0.4F);
                    for (int f = -2; f <= 2; f++) spike(f * 0.1F, 0.36F, 0.1F, 0, -f * 6, 0.08F, f % 2 == 0 ? 0.42F : 0.3F);
                    break;
                default:
                    limb(0, 0.36F, 0.32F, 0.32F, 0.3F, 0.28F, 0, 0);
                    for (int i = -1; i <= 1; i += 2) {
                        spike(i * 0.14F, 0.22F, 0, 0, -i * 20, 0.2F, 0.6F);
                        for (int f = 0; f < 3; f++) spike(i * 0.45F, -0.3F, -0.12F, 0, -i * (48 + f * 34), 0.42F, 1.25F - f * 0.2F);
                    }
            }
        });
        if (!flat) {
            uni("sieve", 0);
            uni("tint", 0, 0, 0, 0);
            uni("emit", 1);
            part("omen.eyes" + kind.equals("malkavian"), () -> {
                tex("white");
                color(0xe01808);
                for (int i = -1; i <= 1; i += 2) for (int f = 0; f < (kind.equals("malkavian") ? 3 : 1); f++) {
                    glPushMatrix();
                    glTranslatef(i * (0.1F + f * 0.035F), 0.24F - f * 0.075F, 0.2F - f * 0.01F);
                    glRotatef(i * 28, 0, 0, 1);
                    limb(-0.02F, 0.11F - f * 0.03F, 0.02F, 0.02F, 0.08F - f * 0.03F, 0.02F, 0, 0);
                    glPopMatrix();
                }
            });
            uni("emit", 0);
        }
        glPopMatrix();
    }

    private static void spike(float x, float y, float z, float pitch, float roll, float w, float len) {
        glPushMatrix();
        glTranslatef(x, y, z);
        glRotatef(roll, 0, 0, 1);
        glRotatef(pitch, 1, 0, 0);
        limb(0, w, w * 0.7F, len, 0.008F, 0.008F, 0, 0);
        glPopMatrix();
    }

    private static void head(String[] l) {
        round = 0.13F;
        int skin = hex(l[2]);
        tex("skin");
        color(skin);
        limb(-0.06F, 0.1F, 0.11F, 0.04F, 0.1F, 0.11F, 0, 0);
        limb(0.02F, 0.12F, 0.17F, 0.1F, 0.185F, 0.21F, 0, 0);
        limb(0.1F, 0.185F, 0.21F, 0.23F, 0.2F, 0.22F, 0, -0.005F);
        limb(0.23F, 0.2F, 0.22F, 0.28F, 0.14F, 0.15F, 0, -0.01F);
        tex("face:" + l[1]);
        glBegin(GL_QUADS);
        float z = 0.112F;
        quad(new float[] { -0.062F, 0.02F, 0.09F }, new float[] { 0.062F, 0.02F, 0.09F }, new float[] { 0.094F, 0.1F, z }, new float[] { -0.094F, 0.1F, z }, 0.17F, 1, 0.83F, 0.68F);
        quad(new float[] { -0.094F, 0.1F, z }, new float[] { 0.094F, 0.1F, z }, new float[] { 0.1F, 0.23F, 0.108F }, new float[] { -0.1F, 0.23F, 0.108F }, 0, 0.68F, 1, 0.15F);
        glEnd();
        tex("skin");
        glPushMatrix(); // nose
        glTranslatef(0, 0.085F, 0.11F);
        limb(0, 0.034F, 0.05F, 0.06F, 0.018F, 0.012F, 0, 0);
        glPopMatrix();
        if (l[8].contains("ears")) for (int s = -1; s <= 1; s += 2) {
            glPushMatrix();
            glTranslatef(s * 0.1F, 0.14F, 0);
            glRotatef(-s * 50, 0, 0, 1);
            limb(0, 0.04F, 0.07F, 0.2F, 0.005F, 0.01F, 0, -0.05F);
            glPopMatrix();
        }
        if (l[8].contains("horns")) for (int s = -1; s <= 1; s += 2) {
            color(0x4a4a50);
            glPushMatrix();
            glTranslatef(s * 0.07F, 0.22F, 0.03F);
            glRotatef(-s * 34, 0, 0, 1);
            limb(-0.02F, 0.06F, 0.07F, 0.16F, 0.045F, 0.05F, 0, -0.03F);
            glTranslatef(0, 0.15F, -0.03F);
            glRotatef(-38, 1, 0, 0);
            limb(0, 0.045F, 0.05F, 0.17F, 0.008F, 0.008F, 0, 0);
            glPopMatrix();
        }
        if (l[8].contains("snout")) {
            tex("fur");
            color(skin);
            glPushMatrix();
            glTranslatef(0, 0.09F, 0.07F);
            glRotatef(84, 1, 0, 0);
            limb(0, 0.15F, 0.13F, 0.2F, 0.08F, 0.07F, 0, 0);
            tex("white");
            color(0x141010);
            limb(0.19F, 0.06F, 0.05F, 0.225F, 0.045F, 0.035F, 0, 0.02F);
            color(0xe8e0c8);
            for (int s = -1; s <= 1; s += 2) at(0.13F, 0.018F, 0.05F, 0.17F, 0.015F, 0.005F, s * 0.035F, -0.06F);
            glPopMatrix();
        }
        String[] h = l[3].split(" ");
        int c = hex(h[1]);
        tex("fur");
        color(c);
        switch (h[0]) {
            case "mohawk":
                limb(0.24F, 0.05F, 0.24F, 0.4F, 0.02F, 0.3F, 0, -0.03F);
                at(0.08F, 0.05F, 0.05F, 0.26F, 0.05F, 0.06F, 0, -0.12F);
                break;
            case "wild":
                for (int i = 0; i < 7; i++) {
                    glPushMatrix();
                    glTranslatef(0, 0.2F, -0.02F);
                    glRotatef(i * 52, 0, 1, 0);
                    glRotatef(38 + i % 3 * 16, 1, 0, 0);
                    limb(0, 0.15F, 0.12F, 0.24F, 0.02F, 0.02F, 0, 0);
                    glPopMatrix();
                }
                limb(0.21F, 0.22F, 0.23F, 0.32F, 0.15F, 0.15F, 0, -0.01F);
                break;
            case "mane":
            case "long":
            case "veil": {
                float n = h[0].equals("mane") ? -0.14F : -0.3F;
                limb(0.2F, 0.225F, 0.24F, 0.31F, 0.14F, 0.16F, 0, -0.01F);
                glPushMatrix();
                glTranslatef(0, 0, -0.09F);
                limb(0.26F, 0.23F, 0.1F, n, 0.28F, 0.07F, 0, -0.03F);
                glPopMatrix();
                for (int s = -1; s <= 1; s += 2) {
                    glPushMatrix();
                    glTranslatef(s * 0.105F, 0, 0.01F);
                    limb(0.26F, 0.03F, 0.16F, n * 0.6F, 0.04F, 0.1F, 0, -0.02F);
                    glPopMatrix();
                }
                break;
            }
            case "slick":
            case "short":
            case "balding":
                if (!h[0].equals("balding")) limb(0.215F, 0.215F, 0.24F, 0.305F, 0.15F, 0.17F, 0, -0.02F);
                glPushMatrix();
                glTranslatef(0, 0, -0.05F);
                limb(0.06F, 0.19F, 0.15F, 0.25F, 0.216F, 0.16F, 0, 0);
                glPopMatrix();
                break;
            case "buzz":
                limb(0.21F, 0.205F, 0.225F, 0.288F, 0.145F, 0.155F, 0, -0.01F);
                break;
            case "cap":
                limb(0.21F, 0.23F, 0.25F, 0.3F, 0.18F, 0.19F, 0, 0);
                glPushMatrix();
                glTranslatef(0, 0, 0.12F);
                limb(0.21F, 0.2F, 0.14F, 0.23F, 0.2F, 0.1F, 0, 0);
                glPopMatrix();
                break;
            default:
        }
        if (l[8].contains("gasmask")) {
            boolean chief = l[0].equals("swatlead");
            tex("metal");
            color(chief ? 0xd8d4ca : 0x20242a);
            limb(0.13F, 0.27F, 0.3F, 0.27F, 0.27F, 0.29F, 0, -0.01F);
            limb(0.27F, 0.27F, 0.29F, 0.36F, 0.15F, 0.17F, 0, -0.01F);
            tex("leather");
            color(0x16181a);
            limb(0, 0.15F, 0.25F, 0.16F, 0.21F, 0.26F, 0, 0.005F);
            for (int s = -1; s <= 1; s += 2) {
                glPushMatrix();
                glTranslatef(s * 0.075F, 0, 0.13F);
                tex("metal");
                color(0x5a6048);
                limb(0, 0.07F, 0.09F, 0.075F, 0.07F, 0.09F, 0, 0);
                glTranslatef(-s * 0.025F, 0, 0.004F);
                tex("white");
                color(0xff5028);
                limb(0.105F, 0.065F, 0.02F, 0.15F, 0.065F, 0.02F, 0, 0);
                glPopMatrix();
            }
        }
        if (l[8].contains("visor")) {
            boolean bare = l[8].contains("halo");
            tex("metal");
            if (!bare) {
                color(l[0].equals("hitmark") ? 0x59616b : 0xdfe5ea);
                limb(-0.01F, 0.19F, 0.24F, 0.14F, 0.25F, 0.28F, 0, 0);
                limb(0.14F, 0.25F, 0.28F, 0.3F, 0.24F, 0.27F, 0, 0);
                limb(0.3F, 0.24F, 0.27F, 0.36F, 0.13F, 0.15F, 0, 0);
            }
            tex("white");
            color(0x0a1418);
            limb(0.1F, bare ? 0.2F : 0.24F, bare ? 0.25F : 0.29F, 0.18F, bare ? 0.2F : 0.24F, bare ? 0.25F : 0.29F, 0, 0.002F);
            color(0x80f4ff);
            limb(0.13F, bare ? 0.19F : 0.2F, bare ? 0.255F : 0.297F, 0.15F, bare ? 0.19F : 0.2F, bare ? 0.255F : 0.297F, 0, 0.003F);
            if (bare) for (int i = 0; i < 12; i++) { // what they do not notice themselves
                double a = i * Math.PI / 6;
                glPushMatrix();
                glTranslatef((float) Math.sin(a) * 0.2F, 0.42F, (float) Math.cos(a) * 0.2F);
                limb(0, 0.05F, 0.05F, 0.015F, 0.05F, 0.05F, 0, 0);
                glPopMatrix();
            }
        }
        if (l[8].contains("hoodup")) { // the face stays free
            tex("cloth");
            color(hex(l[4].split(" ")[1]));
            limb(0.18F, 0.25F, 0.27F, 0.31F, 0.19F, 0.2F, 0, -0.02F);
            glPushMatrix();
            glTranslatef(0, 0, -0.1F);
            limb(-0.08F, 0.28F, 0.16F, 0.22F, 0.25F, 0.14F, 0, 0);
            glPopMatrix();
            for (int q = -1; q <= 1; q += 2) at(-0.04F, 0.04F, 0.2F, 0.24F, 0.035F, 0.22F, q * 0.115F, -0.01F);
        } else if (l[8].contains("cowl") || l[8].contains("hood")) {
            boolean up = l[8].contains("cowl");
            tex("cloth");
            color(up ? 0x3a2430 : 0x57553c);
            if (up) { // deep hood: only the eyes glow in it
                for (int s = -1; s <= 1; s += 2) {
                    glPushMatrix();
                    glTranslatef(s * 0.13F, 0, 0.03F);
                    limb(-0.08F, 0.05F, 0.32F, 0.3F, 0.04F, 0.3F, -s * 0.05F, 0);
                    glPopMatrix();
                }
                limb(0.28F, 0.25F, 0.36F, 0.4F, 0.06F, 0.2F, 0, -0.06F);
                glPushMatrix();
                glTranslatef(0, 0, -0.12F);
                limb(-0.1F, 0.32F, 0.08F, 0.34F, 0.2F, 0.08F, 0, 0);
                glPopMatrix();
            } else {
                glPushMatrix();
                glTranslatef(0, 0, -0.13F);
                limb(-0.08F, 0.34F, 0.2F, 0.1F, 0.26F, 0.1F, 0, 0);
                glPopMatrix();
            }
        }
    }

    /** Four screws, a gun and a red eye that does not blink. */
    private static void screws(Puppet p, float t) {
        glPushMatrix();
        glTranslatef(0, p.down() ? 0.14F : 1.75F + (float) Math.sin(t * 2.1 + p.id) * 0.1F, 0);
        glRotatef(p.down() ? 24 : p.moving * 14, 1, 0, p.down() ? 0.6F : 0);
        part("quad.body", () -> {
            tex("metal");
            color(0x2c3036);
            limb(-0.08F, 0.26F, 0.4F, 0.06F, 0.34F, 0.5F, 0, 0);
            limb(0.06F, 0.34F, 0.5F, 0.12F, 0.18F, 0.26F, 0, 0);
            color(0x7a8088);
            for (int i = 0; i < 4; i++) {
                glPushMatrix();
                glRotatef(45 + i * 90, 0, 1, 0);
                glTranslatef(0, 0.03F, 0.3F);
                glRotatef(90, 1, 0, 0);
                limb(-0.2F, 0.05F, 0.05F, 0.26F, 0.035F, 0.035F, 0, 0);
                glPopMatrix();
            }
            color(0x16181c); // the barrel
            glPushMatrix();
            glTranslatef(0, -0.13F, 0.1F);
            limb(-0.03F, 0.09F, 0.24F, 0.05F, 0.09F, 0.24F, 0, 0);
            glRotatef(90, 1, 0, 0);
            limb(0, 0.045F, 0.045F, 0.34F, 0.035F, 0.035F, 0, 0);
            glPopMatrix();
            tex("white");
            color(0xb81818);
            at(0.122F, 0.03F, 0.14F, 0.126F, 0.03F, 0.14F, 0, 0);
            at(0.122F, 0.09F, 0.03F, 0.126F, 0.09F, 0.03F, 0, 0.03F);
        });
        for (int i = 0; i < 4; i++) {
            glPushMatrix();
            glRotatef(45 + i * 90, 0, 1, 0);
            glTranslatef(0, 0.07F, 0.54F);
            glRotatef(p.down() ? i * 40 : t * 1900 % 360 * (i % 2 == 0 ? 1 : -1), 0, 1, 0);
            tex("white");
            color(0x50565e);
            limb(0, 0.5F, 0.035F, 0.012F, 0.5F, 0.035F, 0, 0);
            glPopMatrix();
        }
        uni("emit", p.down() ? 0 : 1);
        tex("white");
        color(p.down() ? 0x300808 : 0xff2818);
        at(-0.03F, 0.08F, 0.03F, 0.04F, 0.08F, 0.03F, 0, 0.25F);
        uni("emit", 0);
        glPopMatrix();
    }

    private static void deer(Puppet p, float t) {
        float s = (float) Math.sin(p.step * 1.4) * p.moving, a = p.down() ? 1 : 0;
        glPushMatrix();
        glTranslatef(0, a * 0.25F, 0);
        glRotatef(a * 88, 0, 0, 1);
        tex("fur");
        color(0xa07850);
        glPushMatrix();
        glTranslatef(0, 0.98F, 0);
        glRotatef(90, 1, 0, 0);
        limb(-0.55F, 0.3F, 0.34F, 0.5F, 0.34F, 0.42F, 0, 0);
        glPopMatrix();
        for (int i = 0; i < 4; i++) {
            glPushMatrix();
            glTranslatef(i % 2 == 0 ? -0.12F : 0.12F, 0.9F, i < 2 ? 0.4F : -0.42F);
            glRotatef((i == 0 || i == 3 ? s : -s) * 32, 1, 0, 0);
            limb(0, 0.12F, 0.16F, -0.9F, 0.05F, 0.05F, 0, 0);
            glPopMatrix();
        }
        glTranslatef(0, 1.08F, 0.44F);
        glRotatef(28 + (p.moving < 0.2F ? Math.max(0, (float) Math.sin(t * 0.4 + p.id)) * 80 : 0), 1, 0, 0);
        limb(0, 0.2F, 0.22F, 0.55F, 0.12F, 0.14F, 0, 0);
        glTranslatef(0, 0.55F, 0);
        glRotatef(70, 1, 0, 0);
        limb(-0.08F, 0.15F, 0.17F, 0.3F, 0.08F, 0.09F, 0, 0);
        tex("bark");
        color(0xe0d0b0);
        for (int i = -1; i <= 1; i += 2) {
            glPushMatrix();
            glTranslatef(i * 0.05F, 0, -0.06F);
            glRotatef(-80, 1, 0, 0);
            glRotatef(-i * 26, 0, 0, 1);
            limb(0, 0.035F, 0.035F, 0.5F, 0.015F, 0.015F, 0, 0);
            glTranslatef(0, 0.22F, 0);
            glRotatef(50, 1, 0, 0);
            limb(0, 0.025F, 0.025F, 0.25F, 0.01F, 0.01F, 0, 0);
            glPopMatrix();
        }
        glPopMatrix();
    }

    // ---------------------------------------------------------------- things

    static void b(String tex, int color, double x, double y, double z, double w, double h, double d) {
        tex(tex);
        color(color);
        box((float) (x - w / 2), (float) y, (float) (z - d / 2), (float) (x + w / 2), (float) (y + h), (float) (z + d / 2));
    }

    static void t(String tex, int color, double x, double z, int n, double r0, double r1, double y0, double y1) {
        tex(tex);
        color(color);
        glPushMatrix();
        glTranslatef((float) x, 0, (float) z);
        tube(n, (float) r0, (float) r1, (float) y0, (float) y1);
        glPopMatrix();
    }

    /**
     * Something spilt on the floor. The corners of everything are moved to whole pixels but their depth is not, so that two flat
     * things one upon the other cut each other to triangles: the upper one has to be brought a few pixels nearer.
     */
    static void spill(float px) {
        if (px > 0) {
            glEnable(GL_POLYGON_OFFSET_FILL);
            glPolygonOffset(-px, -px * 2);
        } else glDisable(GL_POLYGON_OFFSET_FILL);
    }

    /** Glowing thing. The uniform cannot live in a display list, so bright parts are drawn as a second list. */
    static void prop(String type, int seed, boolean glow) {
        if (Street.varied(type)) {
            int n = seed % Street.KINDS;
            part("prop." + type + n + glow, () -> Street.build(type, n, new Random(n * 77L + type.hashCode()), glow));
            return;
        }
        part("prop." + type + (type.equals("deadtree") || type.equals("stake") || type.equals("tomb") || type.equals("skyline") || type.equals("bush") ? seed % 4 : "") + glow, () -> build(type, new Random(seed % 4 * 77L + type.hashCode()), glow));
    }

    private static final int W = 0xffffff;

    /** The next thing drawn is water. */
    static boolean wet;

    private static void build(String type, Random r, boolean glow) {
        if (Street.build(type, 0, r, glow)) return;
        if (glow) {
            switch (type) {
                case "lamp":
                    b("white", 0xffe2a8, 0, 3.7, 0.78, 0.22, 0.05, 0.42);
                    break;
                case "candles":
                    for (int i = 0; i < 5; i++) t("white", 0xffc860, (i - 2) * 0.16, i % 2 * 0.1, 4, 0.025, 0, 1.24 + i % 3 * 0.1, 1.38 + i % 3 * 0.1);
                    break;
                case "window":
                    break;
                case "sign_velvet":
                    glyphs("БАРХАТ", 0xff2050, 3.1F, 0.5F);
                    b("white", 0xff50a0, 0, 2.9, 0.1, 3.6, 0.06, 0.06);
                    b("white", 0x4060ff, 0, 3.95, 0.1, 3.6, 0.06, 0.06);
                    break;
                case "heart":
                    for (int i = 0; i < 5; i++) t("white", 0xff4030, Math.sin(i * 1.26) * 0.52, Math.cos(i * 1.26) * 0.5, 4, 0.05, 0.02, 0.8 + i % 2 * 0.3, 1.3 + i % 2 * 0.3);
                    break;
                case "eyes":
                    for (int i = 0; i < 4; i++) b("white", 0xffd860, -0.45 + i * 0.3, 0.5 + i * 7 % 4 * 0.28, 0.17, 0.11, 0.05, 0.03);
                    break;
                case "maw":
                    b("white", 0xa0c8ff, 0, 0.2, -0.35, 1.9, 2.1, 0.04);
                    break;
                case "hole":
                    b("white", 0xc01820, 0, 0.012, 0, 0.7, 0.02, 0.7);
                    break;
                case "sign_metro":
                    glyphs("М", 0xff3020, 2.6F, 1);
                    break;
                case "sign_clinic":
                    b("white", 0x40ff80, 0, 2.55, 0.1, 0.8, 0.24, 0.08);
                    b("white", 0x40ff80, 0, 2.27, 0.1, 0.24, 0.8, 0.08);
                    break;
                case "sign_olymp":
                    glyphs("ОЛИМП", 0xffd060, 1.6F, 1.3F);
                    break;
                case "server":
                    for (int i = 0; i < 8; i++) b("white", r.nextInt(3) == 0 ? 0xff3020 : 0x30ff70, -0.28 + r.nextInt(6) * 0.11, 0.3 + i * 0.2, 0.41, 0.05, 0.04, 0.02);
                    break;
                case "softbox":
                    b("white", 0xfff0c8, 0, 1.86, 0.135, 0.7, 0.52, 0.01);
                    break;
                case "screen":
                    b("white", 0x9aa8b8, 0, 1, 0.03, 3.1, 1.8, 0.01);
                    b("white", 0x20242c, -0.3, 1.2, 0.04, 0.5, 1.1, 0.01);
                    b("white", 0x20242c, -0.3, 2.3, 0.04, 0.3, 0.32, 0.01);
                    break;
                case "monitor":
                    b("white", 0x60ffa0, 0, 0.98, 0.13, 0.5, 0.34, 0.02);
                    break;
                case "antenna":
                    b("white", 0xff2020, 0, 6, 0, 0.18, 0.18, 0.18);
                    break;
                case "heli":
                    b("white", 0xff2020, 0, 0.3, -2, 0.14, 0.1, 0.14);
                    b("white", 0x80ffb0, 0, 1.35, 1.75, 0.8, 0.1, 0.05);
                    break;
                case "skyline":
                    tex("city");
                    color(W);
                    for (int i = 0; i < 46; i++) {
                        double a = i * Math.PI * 2 / 46, d = 38 + r.nextInt(22);
                        float x = (float) (Math.sin(a) * d), z = (float) (Math.cos(a) * d), w = 3 + r.nextInt(4), h = -4 - r.nextInt(16);
                        box(x - w, -40, z - w, x + w, h, z + w);
                    }
                    break;
                case "dj":
                    b("white", 0xff30a0, 0, 1.06, 0.42, 2, 0.06, 0.05);
                    break;
                case "bottles":
                    for (int i = 0; i < 18; i++) b("white", new int[] { 0xc04020, 0x40a060, 0xd0a030, 0x4060c0 }[i % 4], -3 + i * 0.34, 1.05 + i % 2 * 0.6, 0.1, 0.12, 0.34, 0.1);
                    break;
                case "dance":
                    for (int i = 0; i < 4; i++) for (int k = 0; k < 4; k++) if ((i + k) % 2 == 0) b("white", (i + k) % 4 == 0 ? 0x701858 : 0x302070, i * 1.6 - 2.4, 0.015, k * 1.6 - 2.4, 1.5, 0.01, 1.5);
                    break;
                case "tv":
                    b("white", 0x7090d0, 0, 0.62, 0.262, 0.72, 0.42, 0.01);
                    b("white", 0xc0d0f0, 0.12, 0.7, 0.268, 0.2, 0.2, 0.01);
                    break;
                case "vending":
                    b("white", 0x50c0ff, -0.12, 0.75, 0.385, 0.56, 0.95, 0.01);
                    for (int i = 0; i < 9; i++) b("white", new int[] { 0xff5040, 0xffd040, 0x40e070 }[i % 3], -0.3 + i % 3 * 0.18, 0.84 + i / 3 * 0.3, 0.395, 0.1, 0.18, 0.01);
                    break;
                case "kiosk":
                    b("white", 0xffd890, 0, 1.2, 0.755, 1.5, 0.7, 0.01);
                    b("white", 0xff4040, 0, 2.2, 0.83, 1.9, 0.16, 0.01);
                    break;
                case "boiler":
                    b("white", 0xff7020, 0, 0.42, 0.57, 0.34, 0.2, 0.02);
                    break;
                case "stove":
                    b("white", 0xff5018, -0.18, 0.952, 0, 0.22, 0.01, 0.22);
                    break;
                case "boat":
                    b("white", 0xffe0a0, 0, 1.75, 0.92, 1, 0.3, 0.01);
                    b("white", 0x40ff60, 1.3, 1.02, 2.4, 0.12, 0.12, 0.12);
                    b("white", 0xff3030, -1.3, 1.02, 2.4, 0.12, 0.12, 0.12);
                    break;
                case "phonebooth":
                    b("white", 0xffe0a0, 0, 2.12, 0, 0.7, 0.05, 0.7);
                    break;
                default:
            }
            return;
        }
        switch (type) {
            case "dumpster":
                b("metal", 0x6a9a78, 0, 0.12, 0, 1.7, 0.95, 1);
                b("metal", 0x48604e, 0, 1.07, -0.05, 1.76, 0.08, 1.1);
                b("cloth", 0x26262c, 0.5, 1.1, 0.1, 0.6, 0.25, 0.5);
                break;
            case "cache1": // a tile that does not lie flat
                b("wood", 0x140e10, 0, 0.005, 0, 0.46, 0.012, 0.46);
                b("stone", 0x8a8480, 0.05, 0.02, 0.03, 0.42, 0.03, 0.42);
                break;
            case "cache2": // a filled crack with something sticking out
                b("wood", 0x120c0e, 0, 0.005, 0, 0.6, 0.014, 0.16);
                b("wood", 0x120c0e, 0.18, 0.006, 0.1, 0.1, 0.014, 0.24);
                b("cloth", 0x5a1c20, -0.12, 0.012, 0.03, 0.14, 0.025, 0.1);
                break;
            case "cache3": // a slab with scratches of being moved
                b("stone", 0x6a6468, 0, 0.005, 0, 0.8, 0.035, 0.6);
                b("white", 0xa09890, 0.52, 0.006, 0.12, 0.2, 0.008, 0.02);
                b("white", 0xa09890, 0.55, 0.006, -0.1, 0.26, 0.008, 0.02);
                b("metal", 0x504440, 0, 0.04, 0, 0.14, 0.02, 0.05);
                break;
            case "crate":
                b("planks", W, 0, 0, 0, 1, 0.95, 1);
                b("wood", 0xb0a090, 0, 0.42, 0, 1.04, 0.12, 1.04);
                break;
            case "barrel":
                t("metal", 0xa06048, 0, 0, 7, 0.32, 0.32, 0, 0.95);
                t("metal", 0x503028, 0, 0, 7, 0.35, 0.35, 0.44, 0.52);
                break;
            case "lamp":
                t("metal", 0x4c4c54, 0, 0, 8, 0.15, 0.13, 0, 0.5);
                t("metal", 0x4c4c54, 0, 0, 8, 0.08, 0.05, 0.5, 3.86);
                b("metal", 0x4c4c54, 0, 3.84, 0.32, 0.07, 0.07, 0.72);
                b("metal", 0x3c3c44, 0, 3.75, 0.78, 0.32, 0.12, 0.56);
                break;
            case "hydrant":
                t("metal", 0xe04030, 0, 0, 6, 0.16, 0.13, 0, 0.6);
                b("metal", 0xe04030, 0, 0.34, 0, 0.5, 0.14, 0.14);
                break;
            case "phonebooth":
                for (int i = 0; i < 4; i++) b("metal", 0xa02828, i % 2 == 0 ? -0.45 : 0.45, 0, i < 2 ? -0.45 : 0.45, 0.09, 2.2, 0.09);
                b("metal", 0xa02828, 0, 2.17, 0, 1, 0.16, 1);
                b("leather", 0x2a2a30, 0, 1, -0.36, 0.34, 0.5, 0.14);
                break;
            case "sign_velvet":
                b("metal", 0x30202a, 0, 2.85, 0, 3.8, 1.2, 0.12);
                break;
            case "sign_metro":
                b("metal", 0x303030, 0, 0, -0.1, 0.16, 3.8, 0.16);
                break;
            case "sign_clinic":
                b("metal", 0x284038, 0, 2.1, 0, 1.2, 1.2, 0.1);
                break;
            case "sign_olymp":
                for (int i = -2; i <= 2; i++) b("metal", 0x404048, i * 1.6, 0, -0.2, 0.1, 3, 0.1);
                break;
            case "bottles":
                b("wood", 0x8a6050, 0, 0.95, 0, 6.6, 0.08, 0.5);
                b("wood", 0x8a6050, 0, 1.55, 0, 6.6, 0.08, 0.5);
                b("wood", 0x5a3a34, 0, 0, -0.1, 6.6, 0.95, 0.4);
                break;
            case "barstool":
                t("metal", 0x909098, 0, 0, 5, 0.05, 0.05, 0, 0.7);
                t("leather", 0x8a1c28, 0, 0, 7, 0.2, 0.22, 0.7, 0.8);
                break;
            case "dj":
                b("leather", 0x2a2a34, 0, 0, 0, 2.3, 1.05, 0.8);
                t("leather", 0x101014, -0.6, 0, 9, 0.3, 0.3, 1.05, 1.1);
                t("leather", 0x101014, 0.6, 0, 9, 0.3, 0.3, 1.05, 1.1);
                break;
            case "speaker":
                b("leather", 0x202028, 0, 0, 0, 0.95, 1.8, 0.75);
                b("cloth", 0x50505c, 0, 0.2, 0.36, 0.7, 0.7, 0.06);
                b("cloth", 0x50505c, 0, 1.1, 0.36, 0.45, 0.45, 0.06);
                break;
            case "couch":
                b("velvet", 0xffb0b0, 0, 0, 0, 1.9, 0.45, 0.85);
                b("velvet", 0xffb0b0, 0, 0.45, -0.34, 1.9, 0.5, 0.2);
                b("velvet", 0xe09090, -0.9, 0, 0, 0.18, 0.66, 0.85);
                b("velvet", 0xe09090, 0.9, 0, 0, 0.18, 0.66, 0.85);
                break;
            case "table":
                t("wood", 0xc0a090, 0, 0, 8, 0.55, 0.55, 0.68, 0.76);
                t("wood", 0x806050, 0, 0, 5, 0.12, 0.08, 0, 0.68);
                break;
            case "desk":
                b("wood", 0xc0b0a0, 0, 0.72, 0, 1.7, 0.08, 0.75);
                b("wood", 0x907868, -0.62, 0, 0, 0.4, 0.72, 0.65);
                b("wood", 0x907868, 0.62, 0, 0, 0.4, 0.72, 0.65);
                break;
            case "monitor":
                b("metal", 0x8a8a90, 0, 0, 0, 0.7, 0.84, 0.45);
                b("leather", 0xc0b8a8, 0, 0.84, -0.06, 0.62, 0.56, 0.36);
                break;
            case "safe":
                b("metal", 0x6a6a78, 0, 0, 0, 0.8, 0.9, 0.75);
                t("metal", 0xe0c060, 0, 0.36, 7, 0.12, 0.12, 0.4, 0.5);
                break;
            case "pillar":
                t("stone", 0xb0a8b0, 0, 0, 8, 0.36, 0.3, 0.3, 6);
                b("stone", 0x9a929a, 0, 0, 0, 0.9, 0.35, 0.9);
                break;
            case "candles":
                t("metal", 0xb09050, 0, 0, 5, 0.18, 0.04, 0, 0.14);
                t("metal", 0xb09050, 0, 0, 5, 0.035, 0.035, 0.1, 1);
                b("metal", 0xb09050, 0, 1, 0, 0.8, 0.05, 0.08);
                for (int i = 0; i < 5; i++) t("skin", 0xf0e6d0, (i - 2) * 0.16, i % 2 * 0.1, 5, 0.035, 0.03, 1.04, 1.24 + i % 3 * 0.1);
                break;
            case "window":
                tex("glass");
                color(W);
                glBegin(GL_QUADS);
                quad(new float[] { -0.9F, 1.2F, 0 }, new float[] { 0.9F, 1.2F, 0 }, new float[] { 0.9F, 4, 0 }, new float[] { -0.9F, 4, 0 }, 0, 3, 1.8F, 0);
                quad(new float[] { -0.9F, 4, 0 }, new float[] { 0.9F, 4, 0 }, new float[] { 0.04F, 5.4F, 0 }, new float[] { -0.04F, 5.4F, 0 }, 0, 1.4F, 1.8F, 0);
                glEnd();
                b("stone", 0x8a808a, 0, 1.02, 0.05, 2.2, 0.18, 0.4);
                b("stone", 0x8a808a, -1, 1.1, 0.02, 0.2, 3, 0.25);
                b("stone", 0x8a808a, 1, 1.1, 0.02, 0.2, 3, 0.25);
                break;
            case "shelf":
                b("wood", 0x8a6a58, 0, 0, 0, 2.6, 3.2, 0.4);
                for (int i = 0; i < 4; i++) for (int k = 0; k < 12; k++) if (r.nextInt(7) > 0) b("leather", new int[] { 0x7a2020, 0x205030, 0x303a70, 0x705020 }[r.nextInt(4)], -1.12 + k * 0.2, 0.2 + i * 0.75, 0.2, 0.16, 0.4 + r.nextInt(3) * 0.06, 0.16);
                break;
            case "statue": // weeping angel
                b("stone", 0x9a96a0, 0, 0, 0, 0.9, 0.7, 0.9);
                tex("stone");
                color(0xb8b6c0);
                limb(0.7F, 0.6F, 0.5F, 1.9F, 0.36F, 0.3F, 0, 0);
                limb(1.9F, 0.22F, 0.24F, 2.2F, 0.18F, 0.2F, 0, 0.08F);
                for (int s = -1; s <= 1; s += 2) {
                    glPushMatrix();
                    glTranslatef(s * 0.2F, 1.8F, -0.15F);
                    glRotatef(-s * 24, 0, 0, 1);
                    limb(0, 0.3F, 0.08F, 0.9F, 0.06F, 0.04F, s * 0.1F, -0.1F);
                    limb(0, 0.3F, 0.08F, -1, 0.1F, 0.04F, s * 0.2F, 0);
                    glPopMatrix();
                }
                break;
            case "bigtable":
                b("wood", 0xb08a78, 0, 0.72, 0, 4.4, 0.1, 2.5);
                b("wood", 0x6a4c40, 0, 0.6, 0, 4.1, 0.13, 2.2);
                for (int i = 0; i < 4; i++) t("wood", 0x7a5a4a, i % 2 == 0 ? -1.9 : 1.9, i < 2 ? -0.95 : 0.95, 6, 0.14, 0.1, 0, 0.62);
                for (int i = -1; i <= 1; i++) { // the screen of the storyteller
                    glPushMatrix();
                    glTranslatef(i * 0.52F, 0.82F, -1.02F + Math.abs(i) * -0.12F);
                    glRotatef(i * 28, 0, 1, 0);
                    b("velvet", 0xc0a0a0, 0, 0, 0, 0.55, 0.34, 0.02);
                    b("metal", 0xc0a050, 0, 0.34, 0, 0.55, 0.02, 0.03);
                    glPopMatrix();
                }
                for (int i = 0; i < 6; i++) b("white", i % 3 == 0 ? 0xa01818 : 0x201c24, 1.2 + r.nextFloat() * 0.5, 0.82, 1.0 + r.nextFloat() * 0.16, 0.05, 0.05, 0.05);
                break;
            case "server":
                b("metal", 0x3a3e4a, 0, 0, 0, 0.85, 2, 0.8);
                break;
            case "pipes":
                for (int i = 0; i < 3; i++) b("metal", i == 1 ? 0xc07850 : 0x8a8a80, 0, 1.4 + i * 0.4, 0, 4.4, 0.2, 0.2);
                b("metal", 0xb03020, 0.5, 1.7, 0.14, 0.4, 0.4, 0.06);
                break;
            case "wagon":
                b("metal", 0x7a8aa0, 0, 0.5, 0, 2.6, 0.9, 13.6);
                b("metal", 0x7a8aa0, 0, 2.3, 0, 2.6, 0.4, 13.6);
                b("metal", 0x40505a, 0, 2.7, 0, 2.2, 0.2, 13.2);
                for (int i = 0; i < 8; i++) for (int s = -1; s <= 1; s += 2) b("metal", 0x7a8aa0, s * 1.2, 1.4, -6.6 + i * 1.88, 0.2, 0.9, i % 2 == 0 ? 0.5 : 0.24);
                b("white", 0x10141c, 0, 1.4, 0, 2.3, 0.9, 13.2);
                b("leather", 0x202024, 0, 0, 4, 2, 0.5, 2);
                b("leather", 0x202024, 0, 0, -4, 2, 0.5, 2);
                break;
            case "bench":
            case "pew":
                double l = type.equals("pew") ? 2.6 : 1.8;
                b("wood", 0xa08a78, 0, 0.42, 0, l, 0.07, 0.45);
                b("wood", 0xa08a78, 0, 0.6, -0.22, l, 0.4, 0.06);
                b("wood", 0x605048, -l / 2 + 0.1, 0, 0, 0.1, 0.9, 0.5);
                b("wood", 0x605048, l / 2 - 0.1, 0, 0, 0.1, 0.9, 0.5);
                break;
            case "rubble":
                for (int i = 0; i < 7; i++) {
                    glPushMatrix();
                    glTranslatef(r.nextFloat() * 1.4F - 0.7F, 0, r.nextFloat() - 0.5F);
                    glRotatef(r.nextInt(90), 0, 1, 0);
                    tex("stone");
                    color(0xb0b0b0);
                    limb(0, 0.6F, 0.5F, 0.2F + r.nextFloat() * 0.45F, 0.3F, 0.2F, 0.05F, 0);
                    glPopMatrix();
                }
                break;
            case "graffiti":
                b("white", 0x80c040, 0, 1.2, 0.02, 0.1, 0.9, 0.02);
                b("white", 0x80c040, 0.3, 1.1, 0.02, 0.1, 1, 0.02);
                b("white", 0x80c040, 0.6, 1.3, 0.02, 0.1, 0.8, 0.02);
                b("white", 0xc04030, -0.5, 1.5, 0.02, 0.5, 0.08, 0.02);
                b("white", 0xc04030, -0.5, 1.2, 0.02, 0.3, 0.3, 0.02);
                break;
            case "bush":
            case "vine":
                tex("bark");
                color(0x5a6a50);
                for (int i = 0; i < 9; i++) {
                    glPushMatrix();
                    glTranslatef(r.nextFloat() * 0.6F - 0.3F, 0, r.nextFloat() * 0.6F - 0.3F);
                    glRotatef(r.nextInt(360), 0, 1, 0);
                    glRotatef(20 + r.nextInt(40), 1, 0, 0);
                    limb(0, 0.05F, 0.05F, 0.6F + r.nextFloat() * 0.6F, 0.22F, 0.02F, 0, 0);
                    glPopMatrix();
                }
                break;
            case "deadtree":
                tex("bark");
                color(0xa098a0);
                branch(r, 0, 2.2F + r.nextFloat(), 0.27F);
                break;
            case "tomb":
                tex("ruin");
                color(0xc0c4cc);
                if (r.nextInt(3) == 0) {
                    limb(0, 0.24F, 0.2F, 1.3F, 0.2F, 0.16F, 0, 0);
                    b("ruin", 0xc0c4cc, 0, 0.8, 0, 0.8, 0.2, 0.18);
                } else {
                    limb(0, 0.8F, 0.2F, 0.8F, 0.76F, 0.17F, 0, 0);
                    limb(0.8F, 0.76F, 0.17F, 1.05F, 0.35F, 0.14F, 0, 0);
                }
                b("dirt", 0xb0b0b0, 0, 0, 0.9, 0.9, 0.12, 1.5);
                break;
            case "crypt":
                b("ruin", W, 0, 0, 0, 2.5, 2.1, 3);
                b("white", 0x08080c, 0, 0, 1.45, 0.9, 1.7, 0.14);
                tex("ruin");
                color(0xb0b0b8);
                limb(2.1F, 2.8F, 3.3F, 3, 0.2F, 3.1F, 0, 0);
                b("ruin", W, 0, 2.9, 1.3, 0.12, 0.8, 0.12);
                b("ruin", W, 0, 3.3, 1.3, 0.5, 0.12, 0.12);
                break;
            case "fence":
                for (int i = 0; i < 10; i++) b("metal", 0x3a3a42, -1.4 + i * 0.31, 0, 0, 0.05, i % 3 == 0 ? 1.4 : 1.15, 0.05);
                b("metal", 0x3a3a42, 0, 0.9, 0, 3, 0.06, 0.06);
                b("metal", 0x3a3a42, 0, 0.25, 0, 3, 0.06, 0.06);
                break;
            case "altar":
                b("stone", 0xc0b8b0, 0, 0, 0, 1.8, 0.95, 0.9);
                b("velvet", W, 0, 0.96, 0, 0.7, 0.03, 0.94);
                b("stone", 0xd0c8c0, 0, 1, -0.3, 0.12, 1, 0.12);
                b("stone", 0xd0c8c0, 0, 1.6, -0.3, 0.6, 0.12, 0.12);
                break;
            case "bed":
                b("metal", 0xa0a8a8, 0, 0.35, 0, 0.95, 0.12, 2);
                b("cloth", 0xd8dcd4, 0, 0.47, 0, 0.9, 0.16, 1.9);
                b("cloth", 0x7a2024, 0.1, 0.632, 0.3, 0.5, 0.01, 0.5);
                b("metal", 0xa0a8a8, 0, 0, -1, 0.95, 1, 0.06);
                break;
            case "filmcam":
                for (int i = 0; i < 3; i++) {
                    glPushMatrix();
                    glRotatef(i * 120, 0, 1, 0);
                    glTranslatef(0, 0, 0.36F);
                    glRotatef(-20, 1, 0, 0);
                    b("metal", 0x4a4a50, 0, 0, 0, 0.05, 1.05, 0.05);
                    glPopMatrix();
                }
                b("leather", 0x2a2a30, 0, 1, 0, 0.26, 0.34, 0.6);
                t("metal", 0x5a5a64, 0, 0, 6, 0.09, 0.09, 0.96, 1.02);
                b("metal", 0x3a3a42, 0, 1.08, 0.38, 0.17, 0.17, 0.2);
                b("white", 0x101820, 0, 1.11, 0.482, 0.11, 0.11, 0.01);
                b("metal", 0x3a3a42, 0, 1.34, -0.14, 0.09, 0.3, 0.34);
                b("metal", 0x3a3a42, 0, 1.34, 0.18, 0.09, 0.26, 0.3);
                break;
            case "softbox":
                t("metal", 0x3a3a40, 0, 0, 3, 0.34, 0.05, 0, 0.3);
                b("metal", 0x3a3a40, 0, 0, 0, 0.06, 2, 0.06);
                b("leather", 0x1a1a1e, 0, 1.8, 0, 0.8, 0.64, 0.26);
                break;
            case "screen":
                b("cloth", W, 0, 0.9, 0, 3.4, 2, 0.05);
                b("metal", 0x2a2a30, 0, 2.9, 0, 3.7, 0.1, 0.12);
                break;
            case "sarcophagus":
                b("stone", 0x8a8088, 0, 0, 0, 1.7, 0.2, 3);
                b("stone", 0xa49aa0, 0, 0.2, 0, 1.4, 0.6, 2.7);
                b("ruin", 0xb0a8ac, 0, 0.8, 0, 1.6, 0.16, 2.9);
                b("stone", 0xb8b0b0, 0, 0.96, 0.1, 0.56, 0.16, 1.7); // the one who lies carved on the lid
                b("stone", 0xb8b0b0, 0, 0.96, -0.98, 0.3, 0.2, 0.34);
                for (int i = 0; i < 3; i++) {
                    b("metal", 0x4a4440, 0, 1.13, -0.75 + i * 0.8, 1.7, 0.06, 0.1);
                    for (int k = -1; k <= 1; k += 2) b("metal", 0x4a4440, k * 0.84, 0.1, -0.75 + i * 0.8, 0.06, 1.06, 0.1);
                }
                b("white", 0x5a0a10, 0.3, 0.965, 0.9, 0.3, 0.01, 0.5);
                break;
            case "plant":
                t("stone", 0xa06a50, 0, 0, 7, 0.2, 0.26, 0, 0.42);
                tex("cloth");
                for (int i = 0; i < 7; i++) {
                    glPushMatrix();
                    glTranslatef(0, 0.4F, 0);
                    glRotatef(i * 51, 0, 1, 0);
                    glRotatef(16 + i % 3 * 14, 1, 0, 0);
                    color(i % 2 == 0 ? 0x3c6a3a : 0x2c5230);
                    limb(0, 0.05F, 0.03F, 0.5F, 0.16F, 0.03F, 0, 0);
                    limb(0.5F, 0.16F, 0.03F, 0.86F, 0.02F, 0.02F, 0, 0.08F);
                    glPopMatrix();
                }
                break;
            case "toilet":
                b("white", 0xd8dcd6, 0, 0, 0.02, 0.26, 0.36, 0.4);
                b("white", 0xe8ece6, 0, 0.36, 0.06, 0.4, 0.08, 0.5);
                b("white", 0xd8dcd6, 0, 0.36, -0.26, 0.44, 0.5, 0.18);
                b("white", 0x3a4a50, 0, 0.442, 0.1, 0.2, 0.004, 0.24);
                break;
            case "sink":
                b("white", 0xc8ccc8, 0, 0, -0.06, 0.18, 0.72, 0.18);
                b("white", 0xe0e4e0, 0, 0.72, 0, 0.7, 0.16, 0.46);
                b("white", 0x5a686c, 0, 0.882, 0.03, 0.46, 0.004, 0.26);
                b("metal", 0xc0c0c8, 0, 0.88, -0.18, 0.05, 0.2, 0.05);
                break;
            case "stove":
                b("metal", 0xb8b8b4, 0, 0, 0, 0.86, 0.94, 0.72);
                b("leather", 0x202024, 0, 0.2, 0.362, 0.6, 0.42, 0.01);
                b("metal", 0x88888c, 0, 0.7, 0.38, 0.62, 0.05, 0.05);
                b("metal", 0x909090, 0, 0.94, -0.33, 0.86, 0.26, 0.06);
                break;
            case "fridge":
                b("metal", 0xd8dcd8, 0, 0, 0, 0.86, 1.86, 0.74);
                b("leather", 0x30343a, 0, 1.26, 0.372, 0.86, 0.025, 0.01);
                b("metal", 0x707478, 0.32, 0.8, 0.4, 0.05, 0.36, 0.05);
                b("metal", 0x707478, 0.32, 1.36, 0.4, 0.05, 0.24, 0.05);
                b("white", 0xc04040, -0.16, 1.5, 0.374, 0.12, 0.1, 0.01);
                break;
            case "wardrobe":
                b("wood", 0x8a6450, 0, 0.08, 0, 1.36, 1.96, 0.62);
                b("wood", 0x5a3c30, 0, 0, 0, 1.28, 0.08, 0.56);
                b("wood", 0x6a4a3c, 0, 2.04, 0, 1.44, 0.08, 0.68);
                b("wood", 0x3a2820, 0, 0.14, 0.312, 0.025, 1.84, 0.01);
                for (int s = -1; s <= 1; s += 2) b("metal", 0xc0a060, s * 0.09, 1, 0.33, 0.04, 0.16, 0.04);
                break;
            case "vending":
                b("metal", 0xa02a30, 0, 0, 0, 0.98, 1.9, 0.76);
                b("leather", 0x18181c, 0, 0.22, 0.382, 0.66, 0.24, 0.01);
                b("metal", 0xc0c0c0, 0.34, 0.95, 0.39, 0.14, 0.4, 0.02);
                break;
            case "piano":
                b("wood", 0x2a1c1c, 0, 0, -0.14, 1.56, 1.2, 0.46);
                b("wood", 0x2a1c1c, 0, 0.6, 0.2, 1.56, 0.1, 0.36);
                for (int s = -1; s <= 1; s += 2) b("wood", 0x2a1c1c, s * 0.7, 0, 0.3, 0.1, 0.6, 0.1);
                b("white", 0xe8e4d8, 0, 0.7, 0.24, 1.4, 0.02, 0.2);
                for (int i = 0; i < 10; i++) b("white", 0x101014, -0.62 + i * 0.138, 0.72, 0.19, 0.05, 0.025, 0.1);
                break;
            case "tv":
                b("wood", 0x7a5a48, 0, 0, 0, 0.98, 0.46, 0.5);
                b("leather", 0x3a3a40, 0, 0.46, 0, 0.9, 0.66, 0.52);
                b("metal", 0xa0a0a0, -0.12, 1.12, 0, 0.02, 0.36, 0.02);
                b("metal", 0xa0a0a0, 0.12, 1.12, 0, 0.02, 0.3, 0.02);
                break;
            case "gurney":
                for (int i = 0; i < 4; i++) b("metal", 0x9aa0a4, i % 2 == 0 ? -0.34 : 0.34, 0, i < 2 ? -0.8 : 0.8, 0.05, 0.62, 0.05);
                b("metal", 0x9aa0a4, 0, 0.62, 0, 0.8, 0.06, 1.9);
                b("cloth", 0xb8ccc4, 0, 0.68, 0, 0.74, 0.14, 1.86);
                b("cloth", 0xe0e4e0, 0, 0.82, -0.7, 0.54, 0.1, 0.34);
                b("cloth", 0x7a1c22, 0.1, 0.822, 0.2, 0.3, 0.006, 0.5);
                break;
            case "pallet":
                for (int i = 0; i < 3; i++) b("planks", 0xb09a80, 0, i * 0.15, 0, 1.3, 0.05, 1.1);
                for (int i = 0; i < 6; i++) b("wood", 0x8a7460, -0.55 + i % 3 * 0.55, 0.05 + i / 3 * 0.15, 0, 0.12, 0.1, 1.1);
                break;
            case "trash":
                for (int i = 0; i < 4; i++) {
                    glPushMatrix();
                    glTranslatef(-0.24F + i % 2 * 0.46F, 0, -0.18F + i / 2 * 0.36F);
                    tex("cloth");
                    color(i % 2 == 0 ? 0x26262c : 0x34343c);
                    limb(0, 0.36F, 0.34F, 0.24F, 0.46F, 0.42F, 0, 0);
                    limb(0.24F, 0.46F, 0.42F, 0.46F, 0.12F, 0.12F, 0, 0);
                    limb(0.46F, 0.12F, 0.12F, 0.56F, 0.2F, 0.16F, 0, 0);
                    glPopMatrix();
                }
                break;
            case "locker":
                b("metal", 0x6a7c8c, 0, 0, 0, 0.66, 1.9, 0.52);
                b("leather", 0x28303a, 0, 0.06, 0.262, 0.02, 1.78, 0.01);
                for (int i = 0; i < 6; i++) b("leather", 0x28303a, i % 2 == 0 ? -0.16 : 0.16, 1.5 + i / 2 * 0.09, 0.264, 0.18, 0.03, 0.01);
                b("metal", 0xd0c080, 0.07, 0.95, 0.275, 0.04, 0.12, 0.03);
                break;
            case "generator":
                b("metal", 0xc0902c, 0, 0.12, 0, 1.3, 0.72, 0.8);
                b("leather", 0x202024, 0, 0, 0, 1.36, 0.12, 0.86);
                t("metal", 0x606068, -0.36, 0, 7, 0.17, 0.17, 0.84, 1.1);
                b("metal", 0x40444a, 0.34, 0.84, 0, 0.44, 0.16, 0.5);
                for (int i = 0; i < 4; i++) b("leather", 0x202024, 0, 0.26 + i * 0.12, 0.402, 0.8, 0.05, 0.01);
                break;
            case "boiler":
                t("metal", 0x9a5a40, 0, 0, 9, 0.56, 0.56, 0.1, 1.8);
                t("metal", 0x7a4430, 0, 0, 9, 0.56, 0.2, 1.8, 2.1);
                t("metal", 0x606068, 0, 0, 6, 0.14, 0.14, 2.1, 3.2);
                t("metal", 0x503028, 0, 0, 9, 0.59, 0.59, 0.86, 0.96);
                b("metal", 0x40302c, 0, 0.32, 0.5, 0.5, 0.42, 0.12);
                break;
            case "mirror":
                b("wood", 0xa08040, 0, 0.1, 0, 0.8, 1.7, 0.06);
                b("white", 0x9ab0c0, 0, 0.18, 0.034, 0.64, 1.54, 0.01);
                b("wood", 0x705828, 0, 0, -0.04, 0.6, 0.1, 0.26);
                b("white", 0xd0e0e8, -0.12, 0.9, 0.041, 0.06, 0.6, 0.004);
                break;
            case "counter":
                b("wood", 0x7a5040, 0, 0, -0.04, 1.96, 0.98, 0.66);
                b("wood", 0xb08a68, 0, 0.98, 0, 2.04, 0.08, 0.8);
                b("metal", 0x303038, 0.55, 1.06, -0.05, 0.4, 0.24, 0.34);
                t("white", 0xd0d0c8, -0.5, 0.1, 6, 0.06, 0.07, 1.06, 1.2);
                break;
            case "kiosk":
                b("metal", 0x4a6a80, 0, 0, 0, 1.96, 2.1, 1.5);
                b("metal", 0x38505f, 0, 2.1, 0.06, 2.1, 0.3, 1.7);
                b("wood", 0xa08868, 0, 1.06, 0.84, 1.7, 0.08, 0.26);
                for (int i = 0; i < 5; i++) b("white", new int[] { 0xd8d0c0, 0xc04040, 0x4060a0 }[i % 3], -0.7 + i * 0.35, 0.5, 0.757, 0.24, 0.34, 0.01);
                break;
            case "bike":
                for (int s = -1; s <= 1; s += 2) {
                    glPushMatrix();
                    glTranslatef(s * 0.52F, 0.34F, -0.03F);
                    glRotatef(90, 1, 0, 0);
                    tex("leather");
                    color(0x202024);
                    tube(9, 0.33F, 0.33F, 0, 0.06F);
                    color(0x90949a);
                    tube(9, 0.08F, 0.08F, -0.02F, 0.08F);
                    glPopMatrix();
                }
                b("metal", 0x3a7a6a, -0.05, 0.66, 0, 0.74, 0.05, 0.05);
                b("metal", 0x3a7a6a, -0.05, 0.34, 0, 0.9, 0.05, 0.05);
                b("metal", 0x3a7a6a, 0.34, 0.36, 0, 0.05, 0.6, 0.05);
                b("metal", 0x3a7a6a, -0.3, 0.36, 0, 0.05, 0.46, 0.05);
                b("leather", 0x18181c, -0.3, 0.82, 0, 0.26, 0.07, 0.14);
                b("metal", 0xa0a0a8, 0.34, 0.94, 0, 0.05, 0.05, 0.5);
                break;
            case "workbench":
                b("wood", 0xa08468, 0, 0.8, 0, 1.76, 0.1, 0.84);
                for (int i = 0; i < 4; i++) b("wood", 0x70563f, i % 2 == 0 ? -0.78 : 0.78, 0, i < 2 ? -0.32 : 0.32, 0.12, 0.8, 0.12);
                b("wood", 0x70563f, 0, 0.24, 0, 1.6, 0.05, 0.7);
                b("metal", 0x505a68, -0.52, 0.9, 0.1, 0.24, 0.2, 0.3);
                b("metal", 0xc04030, 0.3, 0.9, -0.1, 0.44, 0.18, 0.24);
                b("metal", 0xb0b0b8, 0.62, 0.9, 0.2, 0.3, 0.03, 0.06);
                break;
            case "tires":
                for (int i = 0; i < 4; i++) {
                    t("leather", 0x222226, i % 2 * 0.05, i / 2 * 0.04, 9, 0.4, 0.4, i * 0.21, i * 0.21 + 0.19);
                    t("leather", 0x0c0c0e, i % 2 * 0.05, i / 2 * 0.04, 9, 0.3, 0.3, i * 0.21 + 0.19, i * 0.21 + 0.21);
                }
                break;
            case "painting":
                b("wood", 0xb08c40, 0, 1.25, 0, 1.16, 1.14, 0.06);
                b("white", new int[] { 0x4a2028, 0x243448, 0x3c3a22, 0x40304a }[r.nextInt(4)], 0, 1.33, 0.033, 0.98, 0.96, 0.01);
                b("white", 0xc8b0a0, 0.05, 1.72, 0.041, 0.24, 0.3, 0.004);
                b("white", 0x1c1418, 0.05, 1.4, 0.041, 0.5, 0.32, 0.004);
                break;
            case "rug":
                b("carpet", 0xffffff, 0, 0.022, 0, 2.6, 0.012, 1.8);
                b("cloth", 0xb08850, 0, 0.02, 0, 2.76, 0.008, 1.96);
                break;
            case "coffin":
                tex("wood");
                color(0x6a4230);
                b("wood", 0x6a4230, 0, 0.14, -0.15, 0.86, 0.5, 1.1);
                b("wood", 0x6a4230, 0, 0.14, 0.62, 0.62, 0.5, 0.5);
                b("wood", 0x6a4230, 0, 0.14, -0.8, 0.62, 0.5, 0.24);
                b("wood", 0x8a5c40, 0.1, 0.64, 0, 0.8, 0.07, 1.8);
                b("metal", 0xc0a050, 0.1, 0.712, -0.35, 0.08, 0.01, 0.6);
                b("metal", 0xc0a050, 0.1, 0.712, -0.45, 0.34, 0.012, 0.08);
                b("wood", 0x3a2820, 0, 0, 0, 0.6, 0.14, 1.5);
                break;
            case "cage":
                for (int i = 0; i < 5; i++) for (int s = -1; s <= 1; s += 2) {
                    b("metal", 0x70666a, -0.56 + i * 0.28, 0, s * 0.56, 0.05, 2, 0.05);
                    if (i > 0 && i < 4) b("metal", 0x70666a, s * 0.56, 0, -0.56 + i * 0.28, 0.05, 2, 0.05);
                }
                b("metal", 0x584e52, 0, 1.96, 0, 1.2, 0.07, 1.2);
                b("metal", 0x584e52, 0, 0, 0, 1.2, 0.06, 1.2);
                break;
            case "cross":
                b("wood", 0x7a5a44, 0, 0, 0, 0.18, 2.2, 0.14);
                b("wood", 0x7a5a44, 0, 1.46, 0, 1, 0.18, 0.13);
                b("stone", 0x80787a, 0, 0, 0, 0.56, 0.2, 0.4);
                break;
            case "drip":
                t("metal", 0xb0b4b8, 0, 0, 5, 0.2, 0.05, 0, 0.1);
                t("metal", 0xb0b4b8, 0, 0, 5, 0.025, 0.025, 0.1, 1.76);
                b("metal", 0xb0b4b8, 0, 1.74, 0, 0.4, 0.03, 0.03);
                b("white", 0x9a1420, 0.17, 1.42, 0, 0.14, 0.3, 0.06);
                b("white", 0xc8d8d8, -0.17, 1.44, 0, 0.14, 0.28, 0.06);
                break;
            case "washer":
                b("white", 0xd0d4d0, 0, 0, 0, 0.78, 0.96, 0.74);
                b("metal", 0x90989c, 0, 0.8, 0.375, 0.7, 0.1, 0.01);
                glPushMatrix();
                glTranslatef(0, 0.44F, 0.37F);
                glRotatef(90, 1, 0, 0);
                tex("metal");
                color(0x808890);
                tube(9, 0.26F, 0.24F, 0, 0.04F);
                color(0x1c2a38);
                tube(9, 0.19F, 0.17F, 0.02F, 0.055F);
                glPopMatrix();
                break;
            case "mannequin":
                t("metal", 0x606060, 0, 0, 7, 0.22, 0.18, 0, 0.05);
                t("metal", 0x606060, 0, 0, 5, 0.03, 0.03, 0.05, 0.86);
                tex("cloth");
                color(0xd8c4ac);
                limb(0.84F, 0.32F, 0.2F, 1.1F, 0.24F, 0.17F, 0, 0);
                limb(1.1F, 0.24F, 0.17F, 1.38F, 0.42F, 0.2F, 0, 0);
                limb(1.38F, 0.42F, 0.2F, 1.44F, 0.1F, 0.1F, 0, 0);
                limb(1.44F, 0.1F, 0.1F, 1.52F, 0.1F, 0.1F, 0, 0);
                limb(1.52F, 0.13F, 0.15F, 1.74F, 0.15F, 0.17F, 0, 0);
                break;
            case "fountain":
                t("stone", 0xa09898, 0, 0, 10, 1.6, 1.6, 0, 0.5);
                t("water", 0xa0b8e0, 0, 0, 10, 1.42, 1.42, 0.5, 0.52);
                t("stone", 0xb0a8a8, 0, 0, 7, 0.3, 0.2, 0.5, 1.3);
                t("stone", 0xa09898, 0, 0, 8, 0.3, 0.72, 1.3, 1.5);
                t("water", 0xa0b8e0, 0, 0, 8, 0.6, 0.6, 1.5, 1.52);
                t("stone", 0xb0a8a8, 0, 0, 5, 0.12, 0.05, 1.5, 2.1);
                break;
            case "hedge":
                b("grass", 0x5a8a58, 0, 0, 0, 2.4, 1.1, 0.7);
                b("grass", 0x6a9a62, 0.1, 1.1, 0.02, 2.1, 0.1, 0.56);
                break;
            case "throne":
                b("stone", 0x5a4c56, 0, 0, 0.05, 1.4, 0.2, 1.3);
                b("velvet", 0xffffff, 0, 0.62, 0.08, 0.86, 0.14, 0.8);
                b("wood", 0x3a2028, 0, 0.2, 0.06, 0.96, 0.42, 0.88);
                b("wood", 0x3a2028, 0, 0.2, -0.42, 1.06, 2, 0.16);
                b("velvet", 0xffffff, 0, 0.8, -0.33, 0.74, 1.14, 0.04);
                for (int s = -1; s <= 1; s += 2) {
                    b("wood", 0x3a2028, s * 0.5, 0.2, 0.04, 0.14, 0.9, 0.86);
                    t("metal", 0xd0a848, s * 0.46, -0.42, 4, 0.1, 0, 2.2, 2.56);
                }
                t("metal", 0xd0a848, 0, -0.42, 4, 0.14, 0, 2.2, 2.74);
                break;
            case "boat":
                b("planks", 0xc8b8a8, 0, 0.1, -0.5, 2.9, 0.8, 6);
                tex("planks");
                color(0xb0a090);
                glPushMatrix();
                glTranslatef(0, 0, 3);
                glRotatef(90, 1, 0, 0);
                glTranslatef(0, -0.5F, -0.5F);
                limb(0, 2.9F, 0.8F, 1.4F, 0.3F, 0.7F, 0, -0.05F);
                glPopMatrix();
                b("metal", 0x8a2a28, 0, 0.42, -0.5, 2.96, 0.14, 6.04);
                b("planks", 0xe0d8c8, 0, 0.9, -0.3, 1.9, 1.3, 2.4);
                b("wood", 0x6a4a38, 0, 2.2, -0.3, 2.1, 0.1, 2.6);
                b("leather", 0x202028, 0, 0.7, -3.6, 0.6, 0.9, 0.4);
                break;
            case "winerack":
                b("wood", 0x6a4a38, 0, 0, -0.24, 2, 2.2, 0.06);
                for (int i = 0; i < 5; i++) b("wood", 0x7a5840, 0, i * 0.53, 0, 2, 0.06, 0.5);
                for (int i = -1; i <= 1; i += 2) b("wood", 0x7a5840, i * 0.98, 0, 0, 0.06, 2.2, 0.5);
                for (int i = 0; i < 4; i++) for (int k = 0; k < 6; k++) if (r.nextInt(5) > 0) b("white", new int[] { 0x24382a, 0x3a0c14, 0x2a2420 }[r.nextInt(3)], -0.78 + k * 0.31, 0.06 + i * 0.53, 0.04, 0.13, 0.34, 0.13);
                break;
            case "optable":
                t("metal", W, 0, 0, 6, 0.2, 0.14, 0, 0.8);
                b("cloth", 0x90b0a8, 0, 0.8, 0, 0.8, 0.12, 2.1);
                b("cloth", 0x801820, 0, 0.922, -0.3, 0.4, 0.01, 0.6);
                break;
            case "cabinet":
                b("metal", 0xb0bab4, 0, 0, 0, 1, 1.9, 0.5);
                for (int i = 0; i < 4; i++) b("metal", 0x606a64, 0, 0.42 + i * 0.44, 0.26, 0.24, 0.05, 0.04);
                break;
            case "container":
                b("metal", 0x9a4a34, 0, 0, 0, 2.5, 2.6, 6);
                for (int i = 0; i < 12; i++) b("metal", 0x7a3828, 0, 0.1, -2.8 + i * 0.5, 2.58, 2.4, 0.12);
                break;
            case "crane":
                b("metal", 0xc09030, 0, 0, 0, 1.4, 9, 1.4);
                b("metal", 0xc09030, 0, 8.4, 5, 0.8, 0.8, 12);
                break;
            case "vent":
                b("metal", W, 0, 0, 0, 1.7, 1.15, 1.7);
                b("leather", 0x28282e, 0, 0.3, 0.86, 1.2, 0.6, 0.02);
                t("metal", 0x909098, 0, 0, 7, 0.45, 0.45, 1.15, 1.35);
                break;
            case "antenna":
                t("metal", 0x808088, 0, 0, 4, 0.2, 0.04, 0, 6);
                break;
            case "heli":
                b("metal", 0x707c98, 0, 0.4, -0.1, 1.7, 1.6, 3);
                b("metal", 0x707c98, 0, 0.45, 1.75, 1.3, 0.8, 0.8);
                b("metal", 0x8a2020, 0, 0.95, -0.1, 1.74, 0.16, 3.04);
                b("metal", 0x707c98, 0, 1.15, -2.2, 0.8, 0.7, 1.4);
                b("metal", 0x707c98, 0, 1.4, -4.1, 0.34, 0.36, 2.6);
                b("white", 0x182838, 0, 1.2, 1.35, 1.74, 0.6, 0.5);
                b("metal", 0x8a2020, 0, 1.6, -5.1, 0.1, 1.1, 0.5);
                b("metal", 0x606068, 0, 2.05, 0, 0.3, 0.4, 0.3);
                for (int s = -1; s <= 1; s += 2) b("metal", 0x606068, s * 0.8, 0.02, 0, 0.1, 0.1, 3.4);
                break;
            case "gutwall": // folds of the living wall
                for (int i = 0; i < 3; i++) {
                    glPushMatrix();
                    glTranslatef(-0.5F + i * 0.5F, 0, r.nextFloat() * 0.2F - 0.1F);
                    tex("flesh");
                    color(i == 1 ? 0xc07068 : 0x9a5450);
                    float h = 2.4F + r.nextFloat() * 0.8F, lean = r.nextFloat() * 0.3F - 0.15F;
                    limb(0, 0.7F, 0.6F, h * 0.55F, 0.52F, 0.45F, 0, 0);
                    limb(h * 0.55F, 0.52F, 0.45F, h, 0.34F, 0.3F, lean, -0.25F);
                    glPopMatrix();
                }
                t("flesh", 0x702830, 0.2, 0.3, 5, 0.09, 0.05, 0, 2.2);
                break;
            case "ribs": // an arch of bone above the passage
                tex("bone");
                color(0xe8dcc0);
                for (int s = -1; s <= 1; s += 2) for (int k = 0; k < 2; k++) {
                    float x = 1.7F;
                    for (int i = 0; i < 5; i++) {
                        double a = i * 0.31, a1 = (i + 1) * 0.31;
                        glPushMatrix();
                        glTranslatef((float) (s * Math.cos(a) * x), (float) (Math.sin(a) * 3), k * 0.7F - 0.35F);
                        glRotatef((float) Math.toDegrees(Math.atan2(-s * (Math.cos(a1) - Math.cos(a)) * x, (Math.sin(a1) - Math.sin(a)) * 3)), 0, 0, 1);
                        limb(0, 0.2F - i * 0.02F, 0.2F, 0.95F, 0.18F - i * 0.02F, 0.18F, 0, 0);
                        glPopMatrix();
                    }
                }
                break;
            case "cord":
                t("flesh", 0xd08078, 0, 0, 6, 0.13, 0.05, 0, 1.6);
                t("flesh", 0xb05850, 0, 0, 6, 0.05, 0.11, 1.6, 4.2);
                t("flesh", 0x8a3a3a, 0, 0, 7, 0.4, 0.12, 0, 0.22);
                break;
            case "cyst":
                t("flesh", 0xe0a088, 0, 0, 7, 0.34, 0.5, 0, 0.35);
                t("flesh", 0xf0c0a0, 0, 0, 7, 0.5, 0.36, 0.35, 0.75);
                t("flesh", 0xd08070, 0, 0, 7, 0.36, 0.05, 0.75, 0.95);
                break;
            case "eyes":
                t("flesh", 0x9a5450, 0, 0, 6, 0.55, 0.42, 0, 1.1);
                t("flesh", 0x8a4a48, 0, 0, 6, 0.42, 0.1, 1.1, 1.7);
                for (int i = 0; i < 4; i++) b("bone", W, -0.45 + i * 0.3, 0.44 + i * 7 % 4 * 0.28, 0.05, 0.2, 0.17, 0.2);
                break;
            case "heart":
                t("flesh", 0xb03038, 0, 0, 8, 0.25, 0.62, 0.35, 0.95);
                t("flesh", 0xc03840, 0, 0, 8, 0.62, 0.45, 0.95, 1.5);
                t("flesh", 0x902830, -0.2, 0, 6, 0.24, 0.16, 1.5, 2);
                t("flesh", 0xa04858, 0.22, 0.05, 6, 0.2, 0.1, 1.5, 4.2);
                t("flesh", 0x702028, 0, 0, 7, 0.7, 0.22, 0, 0.36);
                break;
            case "facewall":
                b("flesh", 0x9a5450, 0, 0, -0.12, 1.5, 2.3, 0.4);
                tex("face:ffd860,fangs,stitches");
                color(0xd8a090);
                glBegin(GL_QUADS);
                glNormal3f(0, 0, 1);
                glTexCoord2f(0, 1);
                glVertex3f(-0.55F, 0.6F, 0.13F);
                glTexCoord2f(1, 1);
                glVertex3f(0.55F, 0.6F, 0.13F);
                glTexCoord2f(1, 0);
                glVertex3f(0.6F, 1.95F, 0.09F);
                glTexCoord2f(0, 0);
                glVertex3f(-0.6F, 1.95F, 0.09F);
                glEnd();
                break;
            case "maw":
                for (int s = -1; s <= 1; s += 2) {
                    b("flesh", 0xb05058, s * 1.15, 0, 0, 0.5, 2.6, 0.6);
                    for (int i = 0; i < 4; i++) b("bone", W, s * 0.84, 0.4 + i * 0.5, 0.1, 0.24, 0.14, 0.14);
                }
                b("flesh", 0xb05058, 0, 2.4, 0, 2.8, 0.5, 0.6);
                break;
            case "hole":
                t("flesh", 0xb04a48, 0, 0, 9, 0.72, 0.5, 0, 0.07);
                for (int i = 0; i < 7; i++) t("flesh", 0xd07068, Math.sin(i * 0.9) * 0.62, Math.cos(i * 0.9) * 0.62, 4, 0.12, 0.03, 0, 0.2);
                break;
            case "trapdoor":
                b("planks", 0xb09070, 0, 0, 0, 1.2, 0.07, 1.2);
                b("metal", 0x606068, 0, 0.07, 0.4, 0.3, 0.05, 0.08);
                b("metal", 0x606068, 0, 0.07, -0.3, 1.2, 0.03, 0.1);
                break;
            case "trap":
                t("metal", 0xc0a090, 0, 0, 8, 0.4, 0.4, 0, 0.05);
                for (int i = 0; i < 8; i++) t("metal", 0xe0e0e0, Math.sin(i * 0.785) * 0.36, Math.cos(i * 0.785) * 0.36, 3, 0.05, 0, 0.05, 0.26);
                break;
            case "watcher": // a folding chair, a barrel and what runs out of it
                b("cloth", 0x3a4038, 0, 0.44, 0, 0.48, 0.03, 0.42);
                b("cloth", 0x3a4038, 0, 0.72, -0.24, 0.48, 0.22, 0.03);
                for (int s = -1; s <= 1; s += 2) for (int k = -1; k <= 1; k += 2) {
                    glPushMatrix();
                    glTranslatef(s * 0.24F, 0.24F, 0);
                    glRotatef(k * 40, 1, 0, 0);
                    b("metal", 0x9a9aa2, 0, -0.32, 0, 0.03, k < 0 ? 0.64 : 0.98, 0.03);
                    glPopMatrix();
                }
                t("metal", 0x6a3c28, 0, 1.15, 9, 0.34, 0.34, 0, 0.92);
                t("metal", 0x3a2018, 0, 1.15, 9, 0.37, 0.37, 0.28, 0.34);
                t("metal", 0x3a2018, 0, 1.15, 9, 0.37, 0.37, 0.6, 0.66);
                for (int i = 0; i < 9; i++) { // oil over the rim, down the side and across the floor
                    double a = i * 0.7 + r.nextDouble() * 0.3, run = 0.3 + r.nextDouble() * 0.6;
                    glPushMatrix();
                    glTranslatef((float) Math.sin(a) * 0.35F, 0, 1.15F + (float) Math.cos(a) * 0.35F);
                    glRotatef((float) Math.toDegrees(a), 0, 1, 0);
                    b("white", 0x060508, 0, 0.93 - run, 0.01, 0.07 + r.nextDouble() * 0.06, run, 0.03);
                    spill(4);
                    for (int k = 0; k < 3; k++) t("white", 0x060508, r.nextDouble() * 0.16 - 0.08, 0.3 + run * (0.35 + k * 0.4), 7, 0.24 - k * 0.055, 0.2 - k * 0.05, 0.002, 0.02);
                    spill(0);
                    glPopMatrix();
                }
                spill(4);
                t("white", 0x060508, 0, 1.15, 11, 0.95, 0.9, 0.002, 0.024);
                t("white", 0x060508, 0.5, 0.7, 9, 0.5, 0.46, 0.002, 0.023);
                spill(0);
                break;
            case "pyre":
                t("metal", 0x6a3c28, 0, 0, 9, 0.34, 0.34, 0, 0.92);
                t("metal", 0x3a2018, 0, 0, 9, 0.37, 0.37, 0.28, 0.34);
                t("metal", 0x3a2018, 0, 0, 9, 0.37, 0.37, 0.6, 0.66);
                spill(4);
                t("white", 0x060508, 0, 0, 11, 1.2, 1.1, 0.002, 0.024);
                spill(0);
                break;
            case "stake": { // he was brought here alive
                int[] cloth = { 0x4a4650, 0x6a3028, 0x3a4a5a, 0x8a8478 };
                int c = cloth[r.nextInt(4)];
                float tilt = r.nextInt(16) - 8, head = 26 + r.nextInt(40), high = 1.15F + r.nextFloat() * 0.5F;
                tex("bark");
                color(0x8a7458);
                glPushMatrix();
                glRotatef(tilt * 0.4F, 0, 0, 1);
                limb(-0.5F, 0.17F, 0.17F, high + 0.55F, 0.12F, 0.12F, 0, 0);
                glTranslatef(0, high, 0);
                tex("white");
                color(0x3a0608); // what has run down
                limb(-0.7F, 0.13F, 0.18F, 0.05F, 0.16F, 0.21F, 0, 0);
                glRotatef(tilt, 0, 0, 1);
                glRotatef(10, 1, 0, 0);
                tex("cloth");
                color(c);
                limb(0, 0.32F, 0.22F, 0.56F, 0.42F, 0.24F, 0, -0.03F);
                color(0x26242c);
                for (int s = -1; s <= 1; s += 2) {
                    glPushMatrix();
                    glTranslatef(s * 0.11F, 0.04F, 0);
                    glRotatef(s * (6 + r.nextInt(12)), 0, 0, 1);
                    glRotatef(r.nextInt(24) - 6, 1, 0, 0);
                    limb(0, 0.17F, 0.18F, -0.8F, 0.1F, 0.11F, 0, 0);
                    tex("skin");
                    color(0xa09a88);
                    limb(-0.8F, 0.09F, 0.1F, -0.88F, 0.08F, 0.2F, 0, 0.05F);
                    tex("cloth");
                    glPopMatrix();
                }
                for (int s = -1; s <= 1; s += 2) {
                    glPushMatrix();
                    glTranslatef(s * 0.24F, 0.5F, -0.02F);
                    glRotatef(s * (12 + r.nextInt(26)), 0, 0, 1);
                    glRotatef(-r.nextInt(30), 1, 0, 0);
                    color(c);
                    limb(0, 0.12F, 0.12F, -0.34F, 0.1F, 0.1F, 0, 0);
                    tex("skin");
                    color(0xa09a88);
                    limb(-0.34F, 0.08F, 0.08F, -0.7F, 0.06F, 0.07F, 0, 0);
                    tex("cloth");
                    glPopMatrix();
                }
                tex("bark");
                color(0x5a2a20);
                limb(0.4F, 0.1F, 0.1F, 0.98F, 0.012F, 0.012F, 0.05F, 0.1F); // and out again
                glTranslatef(0, 0.58F, -0.03F);
                glRotatef(-head, 1, 0, 0);
                tex("skin");
                color(0xaaa490);
                limb(0, 0.1F, 0.1F, 0.08F, 0.12F, 0.13F, 0, 0);
                limb(0.06F, 0.15F, 0.17F, 0.3F, 0.17F, 0.2F, 0, 0);
                tex("white");
                color(0x0c0406);
                at(0.09F, 0.07F, 0.02F, 0.15F, 0.08F, 0.02F, 0, 0.09F);
                at(0.2F, 0.03F, 0.02F, 0.23F, 0.03F, 0.02F, -0.04F, 0.095F);
                at(0.2F, 0.03F, 0.02F, 0.23F, 0.03F, 0.02F, 0.04F, 0.095F);
                glPopMatrix();
                spill(4);
                t("white", 0x24060a, 0.1, 0.05, 9, 0.55, 0.45, 0.002, 0.02);
                spill(0);
                break;
            }
            case "spire":
                tex("stone");
                color(0x343c2c);
                limb(-0.4F, 2.2F, 1.8F, 3, 1.3F, 1.1F, 0.3F, 0);
                glPushMatrix();
                glTranslatef(0.3F, 3, 0);
                limb(0, 1.3F, 1.1F, 3.4F, 0.12F, 0.12F, -0.9F, 0.3F);
                glPopMatrix();
                for (int i = 0; i < 6; i++) b("white", 0x050705, Math.sin(i) * 0.7, -0.3, Math.cos(i) * 0.6, 0.12, 1 + r.nextDouble() * 2.4, 0.12);
                break;
            case "oilring": { // a ring of oil, and nobody pours it
                spill(4);
                tex("white");
                for (int ring = 0; ring < 2; ring++) {
                    color(ring == 0 ? 0x050705 : 0x18220f);
                    double in = ring == 0 ? 5.6 : 6.15, wide = ring == 0 ? 1.9 : 0.35;
                    glBegin(GL_QUADS);
                    glNormal3f(0, 1, 0);
                    for (int i = 0; i < 72; i++) {
                        double a = i * Math.PI / 36, e = (i + 1) * Math.PI / 36, w1 = wide + Math.sin(i * 1.7) * wide * 0.16, w2 = wide + Math.sin((i + 1) * 1.7) * wide * 0.16;
                        if (i == 71) w2 = wide;
                        double[][] q = { { a, in }, { a, in + w1 }, { e, in + w2 }, { e, in } };
                        for (double[] v : q) {
                            glTexCoord2f(0, 0);
                            glVertex3f((float) (Math.sin(v[0]) * v[1]), 0.022F + ring * 0.006F, (float) (Math.cos(v[0]) * v[1]));
                        }
                    }
                    glEnd();
                }
                spill(0);
                break;
            }
            case "fallen": // somebody has left in a hurry
                glPushMatrix();
                glTranslatef(0, 0.3F, 0);
                glRotatef(-92, 1, 0, 0);
                build("chair", r, glow);
                glPopMatrix();
                break;
            case "slick": // oil that has found its way
                spill(4);
                for (int i = 0; i < 5; i++) t("white", 0x050407, (i - 2) * 0.5 + r.nextDouble() * 0.2, r.nextDouble() * 0.7 - 0.35, 9, 0.35 + r.nextDouble() * 0.3, 0.3, 0.002, 0.02 + i * 0.002);
                spill(0);
                break;
            case "seam": // a fold that does not breathe
                for (int s = -1; s <= 1; s += 2) {
                    glPushMatrix();
                    glTranslatef(s * 0.3F, 0, -0.1F);
                    glRotatef(s * 5, 0, 0, 1);
                    tex("flesh");
                    color(0x6a3a3c);
                    limb(0, 0.36F, 0.3F, 2.3F, 0.22F, 0.2F, 0, -0.1F);
                    glPopMatrix();
                }
                b("white", 0x040305, 0, 0.1, -0.1, 0.16, 2, 0.12);
                for (int i = 0; i < 4; i++) b("white", 0x060508, -0.2 + i * 0.13, 0, 0.06, 0.05, 0.6 + r.nextDouble() * 1.1, 0.05);
                spill(4);
                t("white", 0x060508, 0, 0.4, 9, 0.5, 0.42, 0.002, 0.024);
                spill(0);
                break;
            case "blaze":
                for (int i = 0; i < 7; i++) {
                    double a = i * 0.9;
                    float x = (float) Math.sin(a) * 0.17F, z = (float) Math.cos(a) * 0.17F;
                    glPushMatrix();
                    glTranslatef(x, 0, z);
                    tex("white");
                    color(i % 3 == 0 ? 0xffd060 : i % 3 == 1 ? 0xff8a20 : 0xe04810);
                    limb(0, 0.16F, 0.16F, 0.5F + i % 3 * 0.17F, 0.01F, 0.01F, -x * 0.7F, -z * 0.7F);
                    glPopMatrix();
                }
                break;
            case "chair":
                b("wood", 0x7a5444, 0, 0.44, 0, 0.6, 0.08, 0.6);
                b("velvet", W, 0, 0.52, 0.02, 0.5, 0.05, 0.5);
                b("wood", 0x7a5444, 0, 0.5, -0.28, 0.6, 1.1, 0.07);
                b("velvet", W, 0, 0.7, -0.24, 0.42, 0.7, 0.04);
                for (int i = 0; i < 4; i++) b("wood", 0x5a3c30, i % 2 == 0 ? -0.26 : 0.26, 0, i < 2 ? -0.26 : 0.26, 0.07, 0.44, 0.07);
                break;
            default:
        }
    }

    private static void branch(Random r, int depth, float len, float w) {
        limb(0, w, w, len, w * 0.6F, w * 0.6F, 0, 0);
        if (depth > 2) return;
        glPushMatrix();
        glTranslatef(0, len, 0);
        int n = depth == 0 ? 3 : 2;
        for (int i = 0; i < n; i++) {
            glPushMatrix();
            glRotatef(i * 360F / n + r.nextInt(70), 0, 1, 0);
            glRotatef(24 + r.nextInt(38), 1, 0, 0);
            branch(r, depth + 1, len * (0.5F + r.nextFloat() * 0.25F), w * 0.58F);
            glPopMatrix();
        }
        glPopMatrix();
    }

    /** Neon letters out of the bitmap of a font. */
    private static void glyphs(String s, int color, float y, float size) {
        java.awt.image.BufferedImage im = new java.awt.image.BufferedImage(96, 14, java.awt.image.BufferedImage.TYPE_INT_ARGB);
        java.awt.Graphics2D g = im.createGraphics();
        g.setFont(new java.awt.Font(java.awt.Font.SANS_SERIF, java.awt.Font.BOLD, 13));
        g.setColor(java.awt.Color.WHITE);
        g.drawString(s, 1, 12);
        int w = g.getFontMetrics()
            .stringWidth(s) + 2;
        g.dispose();
        float k = size / 9;
        tex("white");
        color(color);
        for (int a = 0; a < Math.min(96, w); a++) for (int b = 0; b < 14; b++) if ((im.getRGB(a, b) >>> 24) > 110) box((a - w / 2F) * k, y + (12 - b) * k, 0.08F, (a + 1 - w / 2F) * k, y + (13 - b) * k, 0.16F);
    }

    /** The town on the table: a block for every street and a needle for every place of the campaign. */
    static void town() {
        part("town", () -> {
            Random r = new Random(5);
            tex("asphalt");
            color(0x9aa0b0);
            box(-1.75F, 0, -0.95F, 1.75F, 0.02F, 0.95F);
            for (int i = 0; i < 15; i++) for (int k = 0; k < 8; k++) {
                float x = -1.62F + i * 0.232F, z = -0.82F + k * 0.234F;
                if (Math.abs(z - 0.15F - x * 0.3F) < 0.12F || x < -0.8F && z < -0.1F || r.nextInt(9) == 0) continue;
                float h = 0.07F + r.nextFloat() * 0.17F + Math.max(0, 0.5F - (float) Math.hypot(x - 0.7F, z + 0.35F) * 0.4F) * r.nextFloat();
                tex("city");
                color(0xb0b0c0);
                float w = 0.05F + r.nextFloat() * 0.035F;
                glBegin(GL_QUADS);
                float[][] c = { { x - w, 0, z + w }, { x + w, 0, z + w }, { x + w, 0, z - w }, { x - w, 0, z - w } };
                for (int s = 0; s < 4; s++) {
                    float[] a = c[s], b = c[(s + 1) % 4];
                    quad(a, b, new float[] { b[0], h, b[2] }, new float[] { a[0], h, a[2] }, 0, h * 4, 0.5F, 0);
                }
                glEnd();
                tex("roof");
                box(x - w, h - 0.001F, z - w, x + w, h, z + w);
            }
            tex("bark");
            color(0x4a6a50);
            for (int i = 0; i < 40; i++) {
                glPushMatrix();
                glTranslatef(-0.95F - r.nextFloat() * 0.7F, 0.02F, -0.2F - r.nextFloat() * 0.65F);
                limb(0, 0.05F, 0.05F, 0.1F + r.nextFloat() * 0.07F, 0.004F, 0.004F, 0, 0);
                glPopMatrix();
            }
            tex("water");
            color(W);
            glBegin(GL_QUADS);
            for (int i = 0; i < 8; i++) {
                float x = -1.75F + i * 0.4375F, x1 = x + 0.4375F;
                quad(new float[] { x, 0.026F, x * 0.3F + 0.22F }, new float[] { x1, 0.026F, x1 * 0.3F + 0.22F }, new float[] { x1, 0.026F, x1 * 0.3F + 0.08F }, new float[] { x, 0.026F, x * 0.3F + 0.08F }, 0, 0, 1, 1);
            }
            glEnd();
        });
    }

    /** Where a place stands on the map of the table. */
    static float[] spot(String place) {
        switch (place) {
            case "club":
                return new float[] { 0.1F, -0.35F };
            case "metro":
                return new float[] { -0.35F, 0.62F };
            case "forest":
                return new float[] { -1.3F, -0.5F };
            case "clinic":
                return new float[] { 1.35F, 0.55F };
            case "flat":
                return new float[] { -0.3F, -0.62F };
            case "station":
                return new float[] { -1.3F, 0.55F };
            case "opera":
                return new float[] { 0.95F, 0.1F };
            case "morgue":
                return new float[] { 0.35F, 0.62F };
            case "pavilion":
                return new float[] { 1.35F, -0.45F };
            case "aurora":
                return new float[] { -0.85F, -0.62F };
            case "crypt":
                return new float[] { 0.45F, 0.1F };
            case "court":
                return new float[] { 0.62F, -0.12F };
            case "pier":
                return new float[] { 1.45F, 0.05F };
            case "den":
                return new float[] { -1.45F, 0.15F };
            case "bridge":
                return new float[] { 0.2F, -0.7F };
            case "refuge":
                return new float[] { -0.75F, -0.02F };
            default:
                return new float[] { 0.75F, -0.4F };
        }
    }

    static void scenery(Scene s) {
        // a floor laid upon another lies a hair above it
        Map<Scene.Floor, Float> ups = new HashMap<>();
        for (Scene.Floor f : s.floors) {
            float up = 0;
            for (Map.Entry<Scene.Floor, Float> e : ups.entrySet()) {
                Scene.Floor g = e.getKey();
                if (g.x0 < f.x1 && f.x0 < g.x1 && g.z0 < f.z1 && f.z0 < g.z1) up = Math.max(up, e.getValue() + 0.004F);
            }
            ups.put(f, up);
            tex(f.tex);
            boolean wetted = s.rain && " asphalt sidewalk concrete planks gravel stone roof helipad ".contains(" " + f.tex + " ") && (f.x1 - f.x0) * (f.z1 - f.z0) > (f.tex.equals("asphalt") || f.tex.equals("sidewalk") ? 0 : 150);
            glColor4f(1, 1, 1, wetted ? 0.45F : 1);
            glBegin(GL_QUADS);
            flat(f.x0, f.z0, f.x1, f.z1, f.h0 + up, f.h1 + up, f.alongX, f.x1 - f.x0 > 70);
            glEnd();
        }
    }
}
