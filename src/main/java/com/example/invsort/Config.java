package com.example.invsort;

import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;
import net.fabricmc.loader.api.FabricLoader;

/** Four settings in config/invsort.properties. Read once at start, written only when you change something. */
final class Config {
    private Config() {}

    static final String[] MODES = {"Name", "Type", "Count"};

    static int sortMode = 0;
    static boolean autoRefill = true;
    static boolean showButtons = true;
    static boolean mouseTweaks = true;

    private static Path file() {
        return FabricLoader.getInstance().getConfigDir().resolve("invsort.properties");
    }

    static void cycleSortMode() {
        sortMode = (sortMode + 1) % MODES.length;
        save();
    }

    static void load() {
        try {
            if (!Files.isRegularFile(file())) return;
            Properties p = new Properties();
            try (InputStream in = Files.newInputStream(file())) { p.load(in); }
            int m = Integer.parseInt(p.getProperty("sort_mode", "0").trim());
            sortMode = Math.max(0, Math.min(MODES.length - 1, m));
            autoRefill = Boolean.parseBoolean(p.getProperty("auto_refill", "true"));
            showButtons = Boolean.parseBoolean(p.getProperty("show_buttons", "true"));
            mouseTweaks = Boolean.parseBoolean(p.getProperty("mouse_tweaks", "true"));
        } catch (Exception e) {
            System.err.println("[invsort] could not read config: " + e);
        }
    }

    static void save() {
        try {
            Properties p = new Properties();
            p.setProperty("sort_mode", Integer.toString(sortMode));
            p.setProperty("auto_refill", Boolean.toString(autoRefill));
            p.setProperty("show_buttons", Boolean.toString(showButtons));
            p.setProperty("mouse_tweaks", Boolean.toString(mouseTweaks));
            try (OutputStream out = Files.newOutputStream(file())) {
                p.store(out, "Inventory Sort. sort_mode: 0 Name, 1 Type, 2 Count");
            }
        } catch (Exception e) {
            System.err.println("[invsort] could not save config: " + e);
        }
    }
}
