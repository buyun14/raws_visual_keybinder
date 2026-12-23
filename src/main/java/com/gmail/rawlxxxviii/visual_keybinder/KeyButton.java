package com.gmail.rawlxxxviii.visual_keybinder;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;

public class KeyButton extends Button {
    private final int color;
    private final boolean selected;
    private final String label;

    public KeyButton(int x, int y, int width, int height, InputConstants.Key key, int color, boolean selected, Runnable action) {
        super(x, y, width, height, key.getDisplayName(), b -> action.run(), DEFAULT_NARRATION);
        this.color = color;
        this.selected = selected;
        String name = getMessage().getString();
        this.label = Minecraft.getInstance().font.width(name) <= width - 3 ? name : compact(key, name);
    }

    private static String compact(InputConstants.Key key, String name) {
        if (key.getType() == InputConstants.Type.MOUSE) return "M" + key.getValue();
        return switch (key.getName()) {
            case "key.keyboard.keypad.divide" -> "/";
            case "key.keyboard.keypad.multiply" -> "*";
            case "key.keyboard.keypad.subtract" -> "-";
            case "key.keyboard.keypad.add" -> "+";
            case "key.keyboard.keypad.decimal" -> ".";
            case "key.keyboard.keypad.enter" -> "↵";
            default -> key.getName().startsWith("key.keyboard.keypad.")
                    ? key.getName().substring("key.keyboard.keypad.".length()) : name;
        };
    }

    @Override
    protected void extractContents(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
        int x = getX(), y = getY();
        var font = Minecraft.getInstance().font;
        g.fill(x, y, x + width - 1, y + height - 1, isHoveredOrFocused() ? -1 : selected ? 0xff53dfff : color);
        g.fill(x + 1, y + 1, x + width - 2, y + height - 2, selected ? 0xff125675 : 0xff202634);
        float scale = Math.min(1.0f, Math.min((width - 3f) / Math.max(1, font.width(label)), (height - 3f) / 9));
        if (scale < 0.35f) return;
        g.pose().pushMatrix();
        g.pose().translate(x + (width - 1) / 2f, y + (height - 1) / 2f);
        g.pose().scale(scale);
        g.centeredText(font, label, 0, -4, selected ? -1 : color);
        g.pose().popMatrix();
    }
}
