package com.gmail.rawlxxxviii.visual_keybinder.util;

import com.gmail.rawlxxxviii.visual_keybinder.KeyboardLayoutKey;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.neoforged.neoforge.client.settings.KeyConflictContext;
import net.neoforged.neoforge.client.settings.KeyModifier;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;

class BindingIndexTest {
    private static final AtomicInteger IDS = new AtomicInteger();

    private static InputConstants.Key key(String name) {
        return KeyboardLayoutKey.parseKey(name);
    }

    private static KeyMapping mapping(KeyModifier modifier, String keyName) {
        var key = key(keyName);
        return new KeyMapping("binding_index_test_" + IDS.incrementAndGet(), KeyConflictContext.IN_GAME,
                modifier, key.getType(), key.getValue(), KeyMapping.Category.MISC);
    }

    @Test
    void modifierKeysExposeAllBindingsThatUseThem() {
        var direct = mapping(KeyModifier.NONE, "key.keyboard.g");
        var modified = mapping(KeyModifier.SHIFT, "key.keyboard.g");
        var shift = mapping(KeyModifier.NONE, "key.keyboard.left.shift");

        var index = BindingIndex.of(new KeyMapping[]{direct, modified, shift});
        var g = key("key.keyboard.g");

        assertEquals(List.of(direct, modified), index.bindingsFor(g));
        assertTrue(index.bindingsFor(key("key.keyboard.left.shift")).containsAll(List.of(modified, shift)));
        assertEquals(List.of(modified), index.bindingsFor(key("key.keyboard.right.shift")));
        assertTrue(BindingIndex.usesKey(modified, key("key.keyboard.left.shift")));
        assertTrue(BindingIndex.usesKey(modified, key("key.keyboard.right.shift")));
    }

    @Test
    void detectsModifierAndPrimaryKeyConflicts() {
        var direct = mapping(KeyModifier.NONE, "key.keyboard.g");
        var modified = mapping(KeyModifier.SHIFT, "key.keyboard.g");
        var shift = mapping(KeyModifier.NONE, "key.keyboard.left.shift");

        var index = BindingIndex.of(new KeyMapping[]{direct, modified, shift});

        assertTrue(index.isConflicting(direct));
        assertTrue(index.isConflicting(modified));
        assertTrue(index.isConflicting(shift));
    }

    @Test
    void differentKeysSharingAModifierDoNotConflict() {
        var first = mapping(KeyModifier.CONTROL, "key.keyboard.j");
        var second = mapping(KeyModifier.CONTROL, "key.keyboard.k");

        var index = BindingIndex.of(new KeyMapping[]{first, second});

        assertFalse(index.isConflicting(first));
        assertFalse(index.isConflicting(second));
        assertTrue(index.bindingsFor(key("key.keyboard.left.control")).containsAll(List.of(first, second)));
        assertTrue(index.bindingsFor(key("key.keyboard.right.control")).containsAll(List.of(first, second)));
    }

    @Test
    void warnsWhenResettingWouldIntroduceAConflict() {
        var first = mapping(KeyModifier.NONE, "key.keyboard.f10");
        var second = mapping(KeyModifier.NONE, "key.keyboard.g");
        first.setKeyModifierAndCode(KeyModifier.NONE, key("key.keyboard.k"));
        second.setKeyModifierAndCode(KeyModifier.NONE, key("key.keyboard.f10"));

        var index = BindingIndex.of(new KeyMapping[]{first, second});

        assertFalse(index.isConflicting(first));
        assertTrue(index.wouldConflictIfReset(first));
        assertFalse(index.wouldConflictIfReset(second));
    }

    @Test
    void unboundMappingsWithAStaleModifierStillUseNoKeys() {
        var unbound = mapping(KeyModifier.SHIFT, "key.keyboard.unknown");

        var index = BindingIndex.of(new KeyMapping[]{unbound});

        assertFalse(BindingIndex.usesKey(unbound, key("key.keyboard.left.shift")));
        assertTrue(index.bindingsFor(key("key.keyboard.left.shift")).isEmpty());
    }

    @Test
    void unboundMappingsStayOutOfTheIndex() {
        var unbound = mapping(KeyModifier.NONE, "key.keyboard.unknown");

        var index = BindingIndex.of(new KeyMapping[]{unbound});

        assertTrue(index.bindingsFor(key("key.keyboard.unknown")).isEmpty());
        assertFalse(index.isConflicting(unbound));
        assertEquals(List.of(unbound), index.bindings());
    }
}
