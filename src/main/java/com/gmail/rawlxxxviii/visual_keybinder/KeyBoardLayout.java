package com.gmail.rawlxxxviii.visual_keybinder;

import java.util.List;

public record KeyBoardLayout(String name, List<KeyboardLayoutKey> keys, int left, int top, int width, int height) {
    public static KeyBoardLayout of(String name, List<KeyboardLayoutKey> keys) {
        int left = keys.stream().mapToInt(KeyboardLayoutKey::x).min().orElseThrow();
        int top = keys.stream().mapToInt(KeyboardLayoutKey::y).min().orElseThrow();
        int right = keys.stream().mapToInt(k -> k.x() + k.width()).max().orElseThrow();
        int bottom = keys.stream().mapToInt(k -> k.y() + 16).max().orElseThrow();
        return new KeyBoardLayout(name, List.copyOf(keys), left, top, right - left, bottom - top);
    }
}
