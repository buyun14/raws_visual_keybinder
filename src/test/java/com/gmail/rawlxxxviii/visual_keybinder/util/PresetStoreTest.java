package com.gmail.rawlxxxviii.visual_keybinder.util;

import com.gmail.rawlxxxviii.visual_keybinder.KeyboardLayoutKey;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.neoforged.neoforge.client.settings.KeyModifier;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class PresetStoreTest {
    @TempDir Path dir;

    private KeyMapping mapping(String id) {
        return new KeyMapping(id, InputConstants.KEY_F10, KeyMapping.Category.MISC);
    }

    @Test
    void roundTripAndPartialPreset() throws IOException {
        var store = new PresetStore(dir);
        var first = mapping("test:key.jump");
        var extra = mapping("extra");
        var mouse = InputConstants.getKey("key.mouse.right");
        first.setKeyModifierAndCode(KeyModifier.SHIFT, mouse);
        store.save("中文.1", new KeyMapping[]{first}, false);
        first.setToDefault();
        store.apply("中文.1", new KeyMapping[]{first, extra});
        assertEquals(mouse, first.getKey());
        assertEquals(KeyModifier.SHIFT, first.getKeyModifier());
        assertTrue(extra.isDefault());
        assertEquals(List.of("中文.1"), store.names());
        assertThrows(IOException.class, () -> store.save("中文.1", new KeyMapping[]{extra}, false));
    }

    @Test
    void invalidPresetDoesNotPartiallyApply() throws IOException {
        var first = mapping("first");
        Files.writeString(dir.resolve("bad.preset.txt"), "first:key.keyboard.a\nsecond:key.keyboard.b:BAD");
        assertThrows(IOException.class, () -> new PresetStore(dir).apply("bad", new KeyMapping[]{first}));
        assertTrue(first.isDefault());
    }

    @Test
    void readonlyAndTraversal() throws IOException {
        var store = new PresetStore(dir);
        Files.writeString(dir.resolve("locked.preset.txt"), "readonly\nfirst:key.keyboard.unknown");
        assertThrows(IOException.class, () -> store.delete("locked"));
        assertThrows(IOException.class, () -> store.save("locked", new KeyMapping[0], true));
        assertThrows(IOException.class, () -> store.delete("../other"));
        assertThrows(IOException.class, () -> store.delete("..\\other"));
    }

    @Test
    void matchesReportsActivePreset() throws IOException {
        var store = new PresetStore(dir);
        var first = mapping("first");
        var second = mapping("second");
        first.setKeyModifierAndCode(KeyModifier.SHIFT, InputConstants.getKey("key.keyboard.g"));
        store.save("active", new KeyMapping[]{first, second}, false);

        assertTrue(store.matches("active", new KeyMapping[]{first, second}));
        assertTrue(store.matches("active", new KeyMapping[]{first, second, mapping("extra")}));
        first.setToDefault();
        assertFalse(store.matches("active", new KeyMapping[]{first, second}));
    }

    @Test
    void commentsReadonlyAndUnknownMappingsInPreset() throws IOException {
        var first = mapping("first");
        Files.writeString(dir.resolve("commented.preset.txt"),
                "\uFEFFreadonly\n# comment\n// comment\n\nfirst:key.keyboard.a\nmissing:key.keyboard.b\n");
        var store = new PresetStore(dir);
        assertTrue(store.readOnly("commented"));
        first.setKeyModifierAndCode(KeyModifier.NONE, InputConstants.getKey("key.keyboard.a"));
        assertTrue(store.matches("commented", new KeyMapping[]{first}));
        store.apply("commented", new KeyMapping[]{first});
        assertEquals(InputConstants.getKey("key.keyboard.a"), first.getKey());

        Files.writeString(dir.resolve("no-match.preset.txt"), "missing:key.keyboard.b\n");
        assertThrows(IOException.class, () -> store.apply("no-match", new KeyMapping[]{first}));
    }

    @Test
    void rejectsInvalidPresetNames() throws IOException {
        var store = new PresetStore(dir);
        assertFalse(PresetStore.isValidName(""));
        assertFalse(PresetStore.isValidName("   "));
        assertFalse(PresetStore.isValidName("a".repeat(65)));
        assertFalse(PresetStore.isValidName("CON"));
        assertFalse(PresetStore.isValidName("con.any"));
        assertFalse(PresetStore.isValidName("bad/name"));
        assertFalse(PresetStore.isValidName("bad:name"));
        assertFalse(PresetStore.isValidName("bad\nname"));
        assertTrue(PresetStore.isValidName("中文.1"));
        assertTrue(PresetStore.isValidName("my preset"));
        assertThrows(IOException.class, () -> store.save("bad/name", new KeyMapping[0], false));

        Files.writeString(dir.resolve("a".repeat(65) + ".preset.txt"), "first:key.keyboard.a\n");
        Files.writeString(dir.resolve("visible.preset.txt"), "first:key.keyboard.a\n");
        assertEquals(List.of("visible"), store.names());
    }

    @Test
    void layoutCoordinatesAndInvalidKeys() {
        var key = KeyboardLayoutKey.parse("key.keyboard.space;-45;80;wide");
        assertEquals(-45, key.x());
        assertEquals(60, key.width());
        assertThrows(IllegalArgumentException.class, () -> KeyboardLayoutKey.parse("key.keyboard.99999;1;1;"));
        assertThrows(IllegalArgumentException.class, () -> KeyboardLayoutKey.parse("key.keyboard.a;bad;0;"));
        assertThrows(IllegalArgumentException.class, () -> KeyboardLayoutKey.parse("key.keyboard.a;0;0;nope"));
        assertThrows(IllegalArgumentException.class, () -> KeyboardLayoutKey.parse("key.keyboard.unknown;0;0;"));
        var spaced = KeyboardLayoutKey.parse(" key.keyboard.space ; -45 ; 80 ; wide ");
        assertEquals(key.key(), spaced.key());
        assertEquals(60, spaced.width());
    }
}
