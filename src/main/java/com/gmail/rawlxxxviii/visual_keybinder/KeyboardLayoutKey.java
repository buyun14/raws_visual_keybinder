package com.gmail.rawlxxxviii.visual_keybinder;

import com.mojang.blaze3d.platform.InputConstants;

public record KeyboardLayoutKey(InputConstants.Key key, int x, int y, boolean wide) {
    public int width() {
        return wide ? 60 : 16;
    }

    public static InputConstants.Key parseKey(String name) {
        var key = InputConstants.getKey(name);
        int limit = key.getType() == InputConstants.Type.MOUSE ? 255 : 511;
        if (key.getValue() < 0 || key.getValue() > limit || !name.equals(key.getName())) {
            throw new IllegalArgumentException("Invalid key " + name);
        }
        return key;
    }

    public static KeyboardLayoutKey parse(String line) {
        String[] fields = line.strip().split(";", -1);
        if (fields.length < 3 || fields.length > 4) throw new IllegalArgumentException(line);
        var key = parseKey(fields[0].strip());
        int x = Integer.parseInt(fields[1].strip());
        int y = Integer.parseInt(fields[2].strip());
        if (key.equals(InputConstants.UNKNOWN) || Math.abs((long)x) > 10000 || Math.abs((long)y) > 10000) {
            throw new IllegalArgumentException(line);
        }
        boolean wide = false;
        if (fields.length == 4) {
            String flag = fields[3].strip();
            if (!flag.isEmpty() && !flag.equals("wide")) throw new IllegalArgumentException(line);
            wide = flag.equals("wide");
        }
        return new KeyboardLayoutKey(key, x, y, wide);
    }
}
