package de.tripletap;

import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

/** Einfache Config: .minecraft/config/tripletap.properties (Hotbar-Slots 1-9). */
public final class Config {
    public static int slotSword = 1;
    public static int slotCrystal = 5;
    public static int slotObsidian = 6;
    public static int slotTotem = 8;
    /** Ticks Pause zwischen zwei Schritten (1 Tick = 50 ms). */
    public static int stepDelay = 1;
    /** Maximale Ticks, die auf Server-Antworten / Ziel in der Luft gewartet wird. */
    public static int timeout = 30;

    private Config() {}

    public static void load() {
        Path file = FabricLoader.getInstance().getConfigDir().resolve("tripletap.properties");
        Properties p = new Properties();
        if (Files.exists(file)) {
            try (InputStream in = Files.newInputStream(file)) {
                p.load(in);
            } catch (IOException ignored) {}
        }
        slotSword = slot(p, "slot_sword", slotSword);
        slotCrystal = slot(p, "slot_crystal", slotCrystal);
        slotObsidian = slot(p, "slot_obsidian", slotObsidian);
        slotTotem = slot(p, "slot_totem", slotTotem);
        stepDelay = Math.max(0, num(p, "step_delay_ticks", stepDelay));
        timeout = Math.max(5, num(p, "timeout_ticks", timeout));

        p.setProperty("slot_sword", String.valueOf(slotSword));
        p.setProperty("slot_crystal", String.valueOf(slotCrystal));
        p.setProperty("slot_obsidian", String.valueOf(slotObsidian));
        p.setProperty("slot_totem", String.valueOf(slotTotem));
        p.setProperty("step_delay_ticks", String.valueOf(stepDelay));
        p.setProperty("timeout_ticks", String.valueOf(timeout));
        try (OutputStream out = Files.newOutputStream(file)) {
            p.store(out, "Tripple Tap - Hotbar-Slots 1 bis 9");
        } catch (IOException ignored) {}
    }

    private static int slot(Properties p, String key, int def) {
        return Math.max(1, Math.min(9, num(p, key, def)));
    }

    private static int num(Properties p, String key, int def) {
        try {
            return Integer.parseInt(p.getProperty(key, String.valueOf(def)).trim());
        } catch (NumberFormatException e) {
            return def;
        }
    }
}
