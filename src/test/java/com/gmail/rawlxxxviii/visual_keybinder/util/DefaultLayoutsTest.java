package com.gmail.rawlxxxviii.visual_keybinder.util;

import com.gmail.rawlxxxviii.visual_keybinder.KeyboardLayoutKey;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class DefaultLayoutsTest {
    private static final List<String> DEFAULTS = List.of(
            "1.Full Keyboard and mouse", "2.Mouse", "3.Keyboard", "4.Keypad", "5.Function keys");

    private static List<KeyboardLayoutKey> load(String name) throws IOException {
        try (var stream = DefaultLayoutsTest.class.getResourceAsStream("/defaults/" + name + ".layout.txt")) {
            assertNotNull(stream, "missing bundled layout " + name);
            List<KeyboardLayoutKey> keys = new ArrayList<>();
            for (String line : new String(stream.readAllBytes(), StandardCharsets.UTF_8).lines().toList()) {
                String trimmed = line.strip();
                if (trimmed.isEmpty() || trimmed.startsWith("//")) continue;
                keys.add(KeyboardLayoutKey.parse(trimmed));
            }
            return keys;
        }
    }

    @Test
    void bundledLayoutsParseWithoutDuplicateKeysOrOverlaps() throws IOException {
        for (String name : DEFAULTS) {
            var keys = load(name);
            assertFalse(keys.isEmpty(), name);
            assertEquals(keys.size(), keys.stream().map(KeyboardLayoutKey::key).distinct().count(),
                    "duplicate key in " + name);
            for (int i = 0; i < keys.size(); i++) {
                var first = keys.get(i);
                for (int j = i + 1; j < keys.size(); j++) {
                    var second = keys.get(j);
                    boolean overlap = first.x() < second.x() + second.width()
                            && second.x() < first.x() + first.width()
                            && first.y() < second.y() + 16
                            && second.y() < first.y() + 16;
                    assertFalse(overlap, () -> "overlapping keys " + first.key().getName() + " and "
                            + second.key().getName() + " in " + name);
                }
            }
        }
    }
}
