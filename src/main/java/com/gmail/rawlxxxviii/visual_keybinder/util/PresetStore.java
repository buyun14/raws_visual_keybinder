package com.gmail.rawlxxxviii.visual_keybinder.util;

import com.gmail.rawlxxxviii.visual_keybinder.KeyboardLayoutKey;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.neoforged.neoforge.client.settings.KeyModifier;

import java.io.IOException;
import java.nio.file.*;
import java.util.*;

import static java.nio.file.LinkOption.NOFOLLOW_LINKS;

record PresetStore(Path directory) {
    private static final String SUFFIX = ".preset.txt";
    static final int MAX_NAME_LENGTH = 64;
    private static final Set<String> RESERVED_NAMES = Set.of(
            "CON", "PRN", "AUX", "NUL",
            "COM1", "COM2", "COM3", "COM4", "COM5", "COM6", "COM7", "COM8", "COM9",
            "LPT1", "LPT2", "LPT3", "LPT4", "LPT5", "LPT6", "LPT7", "LPT8", "LPT9");
    private record Binding(InputConstants.Key key, KeyModifier modifier) {}

    /**
     * Names are used as file names, so reject path separators, characters Windows cannot store,
     * control characters, reserved device names and names that would exceed common file system
     * limits once {@code .preset.txt} is appended.
     */
    static boolean isValidName(String name) {
        if (name == null || name.isBlank() || name.length() > MAX_NAME_LENGTH) return false;
        if (name.equals(".") || name.equals("..")) return false;
        if (name.matches(".*[\\\\/:*?\"<>|].*")) return false;
        if (name.chars().anyMatch(Character::isISOControl)) return false;
        int dot = name.indexOf('.');
        String base = (dot < 0 ? name : name.substring(0, dot)).toUpperCase(Locale.ROOT);
        return !RESERVED_NAMES.contains(base);
    }

    private Path path(String name) throws IOException {
        if (!isValidName(name)) throw new IOException("Invalid preset name");
        Path file = directory.resolve(name + SUFFIX);
        if (Files.exists(file, NOFOLLOW_LINKS) && !Files.isRegularFile(file, NOFOLLOW_LINKS)) {
            throw new IOException("Invalid preset file");
        }
        return file;
    }

    List<String> names() throws IOException {
        Files.createDirectories(directory);
        try (var files = Files.list(directory)) {
            return files.filter(p -> Files.isRegularFile(p, NOFOLLOW_LINKS))
                    .map(p -> p.getFileName().toString())
                    .filter(n -> n.endsWith(SUFFIX) && n.length() > SUFFIX.length())
                    .map(n -> n.substring(0, n.length() - SUFFIX.length()))
                    .filter(PresetStore::isValidName).sorted().toList();
        }
    }

    boolean exists(String name) throws IOException {
        return Files.exists(path(name), NOFOLLOW_LINKS);
    }

    boolean readOnly(String name) throws IOException {
        Path file = path(name);
        if (Files.notExists(file, NOFOLLOW_LINKS)) return false;
        try (var reader = Files.newBufferedReader(file)) {
            String firstLine = reader.readLine();
            return firstLine != null && stripBom(firstLine).strip().equals("readonly");
        }
    }

    void delete(String name) throws IOException {
        if (readOnly(name)) throw new IOException("Read-only preset");
        Files.delete(path(name));
    }

    void save(String name, KeyMapping[] mappings, boolean overwrite) throws IOException {
        Files.createDirectories(directory);
        Path file = path(name);
        if (readOnly(name)) throw new IOException("Read-only preset");
        Path temp = Files.createTempFile(directory, "vk-", ".tmp");
        try {
            try (var writer = Files.newBufferedWriter(temp)) {
                for (var mapping : mappings) {
                    var mod = mapping.getKeyModifier();
                    writer.write(mapping.getName() + ":" + mapping.saveString() + (mod == KeyModifier.NONE ? "" : ":" + mod));
                    writer.newLine();
                }
            }
            if (!overwrite) {
                Files.move(temp, file);
            } else {
                try {
                    Files.move(temp, file, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
                } catch (AtomicMoveNotSupportedException ex) {
                    Files.move(temp, file, StandardCopyOption.REPLACE_EXISTING);
                }
            }
        } finally {
            Files.deleteIfExists(temp);
        }
    }

    void apply(String name, KeyMapping[] mappings) throws IOException {
        Map<String, Binding> bindings = read(name);
        boolean matched = false;
        for (var mapping : mappings) {
            Binding binding = bindings.get(mapping.getName());
            if (binding == null) continue;
            mapping.setKeyModifierAndCode(binding.modifier(), binding.key());
            matched = true;
        }
        if (!matched) throw new IOException("No matching bindings");
    }

    /**
     * Whether every binding listed in the preset currently matches the live options. Mappings
     * that are not mentioned by the preset are ignored, so several partial presets can match at
     * the same time.
     */
    boolean matches(String name, KeyMapping[] mappings) throws IOException {
        Map<String, Binding> bindings = read(name);
        boolean matched = false;
        for (var mapping : mappings) {
            Binding binding = bindings.get(mapping.getName());
            if (binding == null) continue;
            if (!binding.key().equals(mapping.getKey()) || binding.modifier() != mapping.getKeyModifier()) {
                return false;
            }
            matched = true;
        }
        return matched;
    }

    private Map<String, Binding> read(String name) throws IOException {
        return parse(Files.readAllLines(path(name)));
    }

    private static Map<String, Binding> parse(List<String> lines) throws IOException {
        Map<String, Binding> bindings = new HashMap<>();
        for (String raw : lines) {
            String line = stripBom(raw.strip()).strip();
            if (line.isEmpty() || line.equals("readonly") || line.startsWith("//") || line.startsWith("#")) continue;
            // Mapping IDs may contain a namespace separator. Split at the key token.
            int split = line.lastIndexOf(":key.");
            if (split < 1) throw new IOException("Invalid preset entry: " + line);
            String[] value = line.substring(split + 1).split(":", -1);
            if (value.length > 2) throw new IOException("Invalid preset entry: " + line);
            try {
                var key = KeyboardLayoutKey.parseKey(value[0]);
                var modifier = value.length == 2 ? KeyModifier.valueOf(value[1]) : KeyModifier.NONE;
                bindings.put(line.substring(0, split), new Binding(key, modifier));
            } catch (IllegalArgumentException | IndexOutOfBoundsException ex) {
                throw new IOException("Invalid preset entry: " + line, ex);
            }
        }
        return bindings;
    }

    private static String stripBom(String value) {
        return !value.isEmpty() && value.charAt(0) == '\uFEFF' ? value.substring(1) : value;
    }
}
