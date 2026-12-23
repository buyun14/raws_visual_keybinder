package com.gmail.rawlxxxviii.visual_keybinder.util;

import com.gmail.rawlxxxviii.visual_keybinder.KeyBoardLayout;
import com.gmail.rawlxxxviii.visual_keybinder.KeyboardLayoutKey;
import com.mojang.logging.LogUtils;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Options;
import net.minecraft.network.chat.Component;
import net.neoforged.fml.loading.FMLPaths;
import org.slf4j.Logger;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;

public class FileUtil {
    private static final Logger LOG = LogUtils.getLogger();
    private static final Path BASE = FMLPaths.GAMEDIR.get().resolve("visual_keybinder");
    private static final Path LAYOUTS = BASE.resolve("layouts");
    private static final PresetStore STORE = new PresetStore(BASE.resolve("presets"));
    private static final String SUFFIX = ".layout.txt";
    private static final List<String> DEFAULTS = List.of("1.Full Keyboard and mouse", "2.Mouse",
            "3.Keyboard", "4.Keypad", "5.Function keys");
    private static final String LEGACY_MOUSE_LAYOUT = """
            key.mouse.left;627;16;wide
            key.mouse.middle;659;0;wide
            key.mouse.right;691;16;wide
            key.mouse.5;643;37;wide
            key.mouse.4;659;53;wide
            """;

    public static void initialize(Options options) {
        try {
            Files.createDirectories(LAYOUTS);
            if (files().isEmpty()) {
                for (String name : DEFAULTS) {
                    try (var stream = resource(name)) {
                        Files.copy(stream, LAYOUTS.resolve(name + SUFFIX));
                    }
                }
            } else {
                migrateLegacyMouseLayout();
            }
            initializePresetOnce(options);
        } catch (IOException ex) {
            LOG.warn("Could not initialize Visual Keybinder", ex);
        }
    }

    /**
     * The 1.21.1 default mouse layout used 60-pixel wide keys spaced only 32 pixels apart, so
     * they overlapped. Upgrade only an unmodified copy of that old default; custom layouts are
     * left untouched.
     */
    private static void migrateLegacyMouseLayout() {
        Path mouseLayout = LAYOUTS.resolve("2.Mouse" + SUFFIX);
        if (Files.notExists(mouseLayout, LinkOption.NOFOLLOW_LINKS)) return;
        try {
            String current = Files.readString(mouseLayout, StandardCharsets.UTF_8)
                    .replace("\r\n", "\n").strip();
            if (!current.equals(LEGACY_MOUSE_LAYOUT.strip())) return;
            try (var stream = resource("2.Mouse")) {
                Files.copy(stream, mouseLayout, StandardCopyOption.REPLACE_EXISTING);
            }
            LOG.info("Updated the legacy default mouse layout");
        } catch (IOException ex) {
            LOG.warn("Could not migrate the legacy mouse layout", ex);
        }
    }

    private static void initializePresetOnce(Options options) throws IOException {
        Path marker = BASE.resolve("initialized.dat");
        if (Files.exists(marker, LinkOption.NOFOLLOW_LINKS)) return;
        Path startup = BASE.resolve("preset to load on first startup.txt");
        if (Files.notExists(startup, LinkOption.NOFOLLOW_LINKS)) {
            Files.writeString(startup, "// Preset name on line two, without .preset.txt\n", StandardOpenOption.CREATE_NEW);
        }
        var lines = Files.readAllLines(startup);
        if (lines.size() > 1) {
            String name = stripBom(lines.get(1)).strip();
            if (!name.isEmpty()) {
                try {
                    load(options, name);
                } catch (IOException ex) {
                    // The marker below still records the one-time attempt. Otherwise a typo or
                    // deleted preset would be retried (and logged) on every launch.
                    LOG.warn("Could not load startup preset '{}'; delete initialized.dat to retry", name, ex);
                }
            }
        }
        Files.createFile(marker);
    }

    private static String stripBom(String value) {
        return !value.isEmpty() && value.charAt(0) == '\uFEFF' ? value.substring(1) : value;
    }

    private static InputStream resource(String name) throws IOException {
        // Use the mod file contents rather than Class.getResourceAsStream; see ModResources for
        // why the class-loader route fails on Windows paths containing non-ASCII characters.
        return new ByteArrayInputStream(ModResources.readBundled("defaults/" + name + SUFFIX));
    }

    private static int order(String name) {
        int dot = name.indexOf('.');
        if (dot < 1) return Integer.MAX_VALUE;
        try {
            return Integer.parseInt(name.substring(0, dot));
        } catch (NumberFormatException ignored) {
            return Integer.MAX_VALUE;
        }
    }

    private static List<String> files() throws IOException {
        try (var paths = Files.list(LAYOUTS)) {
            return paths.filter(p -> Files.isRegularFile(p, LinkOption.NOFOLLOW_LINKS))
                    .map(p -> p.getFileName().toString()).filter(n -> n.endsWith(SUFFIX))
                    .map(n -> n.substring(0, n.length() - SUFFIX.length()))
                    .sorted(Comparator.comparingInt(FileUtil::order).thenComparing(Comparator.naturalOrder())).toList();
        }
    }

    static void parseLayout(List<KeyBoardLayout> layouts, String name, List<String> lines) {
        var keys = new LinkedHashSet<KeyboardLayoutKey>();
        for (String line : lines) {
            String trimmed = stripBom(line.strip()).strip();
            if (trimmed.isEmpty() || trimmed.startsWith("//")) continue;
            try {
                keys.add(KeyboardLayoutKey.parse(trimmed));
            } catch (IllegalArgumentException | IndexOutOfBoundsException ex) {
                LOG.warn("Ignoring invalid entry in {}: {}", name, trimmed);
            }
        }
        if (!keys.isEmpty()) layouts.add(KeyBoardLayout.of(name.replaceFirst("^\\d+\\.", ""), List.copyOf(keys)));
    }

    public static Component layoutName(KeyBoardLayout layout) {
        for (int i = 0; i < DEFAULTS.size(); i++) {
            if (DEFAULTS.get(i).equals((i + 1) + "." + layout.name())) {
                return Component.translatable("vk.layout." + (i + 1));
            }
        }
        return Component.literal(layout.name());
    }

    public static List<KeyBoardLayout> layouts() {
        var result = new ArrayList<KeyBoardLayout>();
        try {
            for (String name : files()) {
                try {
                    parseLayout(result, name, Files.readAllLines(LAYOUTS.resolve(name + SUFFIX)));
                } catch (IOException ex) {
                    LOG.warn("Cannot read layout {}", name, ex);
                }
            }
        } catch (IOException ex) {
            LOG.warn("Cannot list layouts", ex);
        }
        if (result.isEmpty()) {
            for (String name : DEFAULTS) {
                try (var stream = resource(name)) {
                    parseLayout(result, name, new String(stream.readAllBytes(), StandardCharsets.UTF_8).lines().toList());
                } catch (IOException ex) {
                    LOG.warn("Cannot read bundled layout", ex);
                }
            }
        }
        return result;
    }

    public static List<String> presets() throws IOException { return STORE.names(); }
    public static int maxPresetNameLength() { return PresetStore.MAX_NAME_LENGTH; }
    public static boolean isValidPresetName(String name) { return PresetStore.isValidName(name); }
    public static boolean presetExists(String name) throws IOException { return STORE.exists(name); }
    public static boolean isActive(Options options, String name) throws IOException { return STORE.matches(name, options.keyMappings); }
    public static boolean readOnly(String name) throws IOException { return STORE.readOnly(name); }
    public static void delete(String name) throws IOException { STORE.delete(name); }

    public static void save(Options options, String name, boolean overwrite) throws IOException {
        STORE.save(name, options.keyMappings, overwrite);
    }

    public static void load(Options options, String name) throws IOException {
        STORE.apply(name, options.keyMappings);
        KeyMapping.resetMapping();
        options.save();
    }
}
