package com.larper.wod.client;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.LinkedHashSet;
import java.util.Set;

import com.larper.wod.Wod;

/** Everything this player has ever reached, campaign after campaign: a plain list in the config folder. */
final class Progress {

    static final Set<String> SEEN = new LinkedHashSet<>();
    /** Reached for the first time in this campaign. */
    static final Set<String> FRESH = new LinkedHashSet<>();

    private static File file() {
        return new File(WodClient.MC.mcDataDir, "config/wodtabletop-progress.txt");
    }

    static void load() {
        FRESH.clear();
        try {
            if (file().exists()) for (String s : Files.readAllLines(file().toPath(), StandardCharsets.UTF_8)) if (!s.trim()
                .isEmpty()) SEEN.add(s.trim());
        } catch (Exception e) {
            Wod.LOG.warn("Progress is not readable", e);
        }
    }

    static void add(String id) {
        if (!SEEN.add(id)) return;
        FRESH.add(id);
        try {
            file().getParentFile()
                .mkdirs();
            Files.write(file().toPath(), SEEN, StandardCharsets.UTF_8);
        } catch (Exception e) {
            Wod.LOG.warn("Progress is not saved", e);
        }
    }
}
