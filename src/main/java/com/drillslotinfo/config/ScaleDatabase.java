package com.drillslotinfo.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import net.fabricmc.loader.api.FabricLoader;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;

public class ScaleDatabase {

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Path DB_PATH =
            FabricLoader.getInstance().getConfigDir().resolve("infoinslot_scales.json");

    // Active maps: lowercase type name → max level / display color (ARGB, no alpha stored)
    private static final LinkedHashMap<String, Integer> SCALES = new LinkedHashMap<>();
    private static final LinkedHashMap<String, Integer> COLORS = new LinkedHashMap<>();

    // Format: "TypeName:MaxLevel:#RRGGBB"  (color segment is optional for hand-edited files)
    public static final List<String> DEFAULTS = List.of(
        "Specialist:15:#FF55FF",   "Bossing:30:#AA00AA",
        "Enchanter:15:#AA00AA",    "Vitality:3:#AAAAAA",
        "Mining:75:#AAAAAA",       "Fishing:75:#5555FF",
        "Trainer:15:#55FFFF",      "Dungeoneer:75:#00AAAA",
        "Merchant:3:#55FF55",      "Farming:75:#00AA00",
        "Skilled:15:#55FF55",      "Zoologist:15:#FFFF55",
        "Grinder:15:#FFFF55",      "Woodcutting:75:#FFAA00",
        "Scholar:15:#FF5555",      "Slaying:75:#AA0000"
    );

    // Pre-built lowercase-key → default color, used to migrate old 2-part JSON entries
    private static final Map<String, Integer> DEFAULT_COLORS = new LinkedHashMap<>();
    static {
        for (String entry : DEFAULTS) {
            String[] p = entry.split(":", 3);
            if (p.length >= 3) {
                try { DEFAULT_COLORS.put(p[0].trim().toLowerCase(),
                        Integer.parseInt(p[2].trim().replace("#",""), 16)); }
                catch (NumberFormatException ignored) {}
            }
        }
        parseInto(SCALES, COLORS, DEFAULTS);
    }

    public static void init() {
        if (!Files.exists(DB_PATH)) { saveToDisk(); } else { loadFromDisk(); }
    }

    public static void applyList(List<String> entries) {
        SCALES.clear(); COLORS.clear();
        parseInto(SCALES, COLORS, entries);
        saveToDisk();
    }

    public static int getMaxLevel(String scaleType) {
        if (scaleType == null || scaleType.isEmpty()) return 0;
        return SCALES.getOrDefault(scaleType.toLowerCase(), 0);
    }

    public static int getColor(String scaleType) {
        if (scaleType == null || scaleType.isEmpty()) return 0xFFFFFF;
        return COLORS.getOrDefault(scaleType.toLowerCase(), 0xFFFFFF);
    }

    public static Set<String> getAllTypeNames() {
        return Collections.unmodifiableSet(SCALES.keySet());
    }

    /** Update the abbreviation color for a single type and persist to disk. */
    public static void setColorAndSave(String scaleType, int color) {
        if (scaleType == null || scaleType.isEmpty()) return;
        COLORS.put(scaleType.toLowerCase(), color);
        saveToDisk();
    }

    public static List<String> toList() {
        List<String> out = new ArrayList<>();
        for (Map.Entry<String, Integer> e : SCALES.entrySet()) {
            String key = e.getKey();
            int col = COLORS.getOrDefault(key, 0xFFFFFF);
            out.add(capitalize(key) + ":" + e.getValue() + ":#" + String.format("%06X", col));
        }
        return out;
    }

    // ── Internal helpers ──────────────────────────────────────────────────────

    private static void parseInto(Map<String, Integer> scales, Map<String, Integer> colors,
                                  List<String> entries) {
        for (String entry : entries) {
            String[] parts = entry.split(":", 3);
            if (parts.length < 2) continue;
            String name = parts[0].trim();
            if (name.isEmpty()) continue;
            try {
                int level = Integer.parseInt(parts[1].trim());
                if (level <= 0) continue;
                String key = name.toLowerCase();
                scales.put(key, level);
                if (parts.length >= 3) {
                    String hex = parts[2].trim().replace("#", "");
                    try { colors.put(key, Integer.parseInt(hex, 16)); }
                    catch (NumberFormatException ignored) { colors.put(key, 0xFFFFFF); }
                } else {
                    // old 2-part entry: migrate to the known default color, or white
                    colors.put(key, DEFAULT_COLORS.getOrDefault(key, 0xFFFFFF));
                }
            } catch (NumberFormatException ignored) {}
        }
    }

    private static void loadFromDisk() {
        try {
            JsonArray array = GSON.fromJson(Files.readString(DB_PATH), JsonArray.class);
            if (array != null && array.size() > 0) {
                List<String> entries = new ArrayList<>();
                for (JsonElement e : array) entries.add(e.getAsString());
                SCALES.clear(); COLORS.clear();
                parseInto(SCALES, COLORS, entries);
                return;
            }
        } catch (Exception ignored) {}
        SCALES.clear(); COLORS.clear();
        parseInto(SCALES, COLORS, DEFAULTS);
        saveToDisk();
    }

    private static void saveToDisk() {
        try { Files.writeString(DB_PATH, GSON.toJson(toList())); }
        catch (Exception ignored) {}
    }

    private static String capitalize(String s) {
        if (s == null || s.isEmpty()) return s;
        return Character.toUpperCase(s.charAt(0)) + s.substring(1);
    }
}
