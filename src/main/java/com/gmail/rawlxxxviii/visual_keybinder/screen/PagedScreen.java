package com.gmail.rawlxxxviii.visual_keybinder.screen;

import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.ConfirmScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import org.jspecify.annotations.Nullable;

import java.util.function.Consumer;

abstract class PagedScreen extends Screen {
    private final Screen parent;
    protected int page;
    protected int rows;
    private int pages;

    PagedScreen(Screen parent, String title) {
        super(tr(title));
        this.parent = parent;
    }

    static MutableComponent tr(String key, Object... args) {
        return Component.translatable("vk." + key, args);
    }

    protected Button button(int x, int y, int width, Component label, Runnable action) {
        return addRenderableWidget(Button.builder(label, b -> action.run()).bounds(x, y, width, 20).build());
    }

    protected EditBox input(int x, int y, int width, String hint, String value, Consumer<String> update) {
        var box = addRenderableWidget(new EditBox(font, x, y, width, 18, tr(hint)));
        box.setHint(tr(hint));
        box.setMaxLength(128);
        box.setValue(value);
        box.setResponder(update);
        return box;
    }

    protected void pager(int x, int size) {
        pages = Math.max(1, Math.ceilDiv(size, Math.max(1, rows)));
        page = Math.clamp(page, 0, pages - 1);
        button(x, height - 25, 22, Component.literal("<"), () -> turn(-1)).active = page > 0;
        button(x + 24, height - 25, 60, Component.literal((page + 1) + " / " + pages), () -> turn(-page));
        button(x + 86, height - 25, 22, Component.literal(">"), () -> turn(1)).active = page + 1 < pages;
    }

    private void turn(int offset) {
        if (page + offset < 0 || page + offset >= pages) return;
        page += offset;
        rebuildWidgets();
    }

    @Override
    public boolean mouseScrolled(double x, double y, double dx, double dy) {
        if (dy == 0 || pages <= 1) return false;
        turn(dy > 0 ? -1 : 1);
        return true;
    }

    protected void confirm(Component question, Runnable action) {
        minecraft.gui.setScreen(new ConfirmScreen(yes -> {
            if (yes) action.run();
            minecraft.gui.setScreen(this);
        }, title, question));
    }

    /**
     * A button callback may rebuild the screen while the original click is still being
     * dispatched. 26.3 focuses the clicked widget after the callback returns, so reject
     * widgets that are no longer part of this screen instead of focusing a removed button.
     */
    @Override
    public void setFocused(@Nullable GuiEventListener focused) {
        if (focused == null || children().contains(focused)) super.setFocused(focused);
    }

    @Override
    public void onClose() {
        minecraft.gui.setScreen(parent);
    }
}
