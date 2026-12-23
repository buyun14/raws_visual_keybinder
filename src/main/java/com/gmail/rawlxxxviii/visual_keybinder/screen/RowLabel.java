package com.gmail.rawlxxxviii.visual_keybinder.screen;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.narration.NarratedElementType;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.network.chat.Component;

/**
 * A non-interactive row label. Binding rows intentionally require clicking the dedicated key
 * button to start capture: clicking a label and then pressing Esc must never unbind an action.
 */
final class RowLabel extends AbstractWidget {
    private final Font font;

    RowLabel(int x, int y, int width, int height, Component message, Font font) {
        super(x, y, width, height, message);
        this.font = font;
        this.active = false;
    }

    @Override
    protected void extractWidgetRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
        int left = getX();
        int top = getY();
        int right = getX() + width;
        int bottom = getY() + height;
        g.fill(left, top, right - 1, bottom - 1, isHovered() ? 0xff5d6a86 : 0xff39445a);
        g.fill(left + 1, top + 1, right - 2, bottom - 2, 0xff1b2230);
        g.centeredText(font, getMessage(), left + width / 2, top + (height - 9) / 2, 0xffe6edf8);
    }

    @Override
    protected void updateWidgetNarration(NarrationElementOutput output) {
        output.add(NarratedElementType.TITLE, getMessage());
    }
}
