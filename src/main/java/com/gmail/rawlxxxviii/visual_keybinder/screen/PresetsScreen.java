package com.gmail.rawlxxxviii.visual_keybinder.screen;

import com.gmail.rawlxxxviii.visual_keybinder.util.FileUtil;
import com.mojang.logging.LogUtils;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;

import java.io.IOException;

class PresetsScreen extends PagedScreen {
    private static final int ACTIVE_COLOR = 0xff53dfff;
    private static final int SUCCESS_COLOR = 0xff91e6b5;
    private static final int ERROR_COLOR = 0xffff8080;

    private String draft = "";
    private Component status = CommonComponents.EMPTY;
    private int statusColor = SUCCESS_COLOR;
    private boolean empty;

    PresetsScreen(Screen parent) {
        super(parent, "presets");
    }

    @Override
    protected void init() {
        int left = Math.max(6, (width - 520) / 2);
        int right = width - left;
        int listWidth = right - left;

        var saveNew = button(right - 80, 27, 80, tr("save"), this::saveNew);
        saveNew.active = !draft.isBlank();
        var nameBox = input(left, 28, listWidth - 85, "new", draft, value -> {
            draft = value;
            saveNew.active = !draft.isBlank();
            status = CommonComponents.EMPTY;
        });
        nameBox.setMaxLength(FileUtil.maxPresetNameLength());
        button(right - 80, height - 25, 80, CommonComponents.GUI_DONE, this::onClose);

        rows = Math.max(1, (height - 97) / 23);
        try {
            var names = FileUtil.presets();
            empty = names.isEmpty();
            pager(left, names.size());
            int nameWidth = Math.max(20, listWidth - 174 - 12 - font.width("99. ") - font.width(" · " + tr("readonly").getString()));
            for (int i = 0; i < rows && page * rows + i < names.size(); i++) {
                int index = page * rows + i;
                String name = names.get(index);
                int y = 52 + i * 23;
                boolean locked;
                try {
                    locked = FileUtil.readOnly(name);
                } catch (IOException ex) {
                    failure(ex);
                    locked = true;
                }
                boolean active = false;
                try {
                    active = FileUtil.isActive(minecraft.options, name);
                } catch (IOException ex) {
                    LogUtils.getLogger().warn("Cannot read preset {} while checking active state", name, ex);
                }
                String suffix = locked ? " · " + tr("readonly").getString() : "";
                var label = Component.literal((index + 1) + ". " + fitName(name, nameWidth) + suffix);
                var select = button(left, y, listWidth - 174, label, () -> {
                    draft = name;
                    rebuildWidgets();
                });
                if (active) select.setLabelTextColor(ACTIVE_COLOR);
                var tip = Component.literal(name);
                if (active) tip.append("\n").append(tr("active"));
                if (locked) tip.append("\n").append(tr("readonly_hint"));
                select.setTooltip(Tooltip.create(tip));

                button(right - 170, y, 54, tr("load"), () -> {
                    if (perform(() -> FileUtil.load(minecraft.options, name), tr("loaded", name))) {
                        rebuildWidgets();
                    }
                });
                button(right - 112, y, 54, tr("save"), () -> confirm(tr("overwrite", name), () ->
                        perform(() -> FileUtil.save(minecraft.options, name, true), tr("saved", name)))).active = !locked;
                button(right - 54, y, 54, tr("delete"), () -> confirm(tr("remove", name), () ->
                        perform(() -> FileUtil.delete(name), tr("deleted", name)))).active = !locked;
            }
        } catch (IOException ex) {
            failure(ex);
        }
    }

    private void saveNew() {
        String name = draft.strip();
        if (!FileUtil.isValidPresetName(name)) {
            status = tr("invalid_name");
            statusColor = ERROR_COLOR;
            return;
        }
        try {
            if (FileUtil.readOnly(name)) {
                status = tr("readonly_error", name);
                statusColor = ERROR_COLOR;
                return;
            }
            if (FileUtil.presetExists(name)) {
                confirm(tr("overwrite", name), () -> save(name, true));
                return;
            }
        } catch (IOException ex) {
            failure(ex);
            return;
        }
        save(name, false);
    }

    private void save(String name, boolean overwrite) {
        if (perform(() -> FileUtil.save(minecraft.options, name, overwrite), tr("saved", name))) {
            draft = "";
            rebuildWidgets();
        }
    }

    private String fitName(String name, int width) {
        if (font.width(name) <= width) return name;
        String ellipsis = "…";
        return font.plainSubstrByWidth(name, Math.max(0, width - font.width(ellipsis))) + ellipsis;
    }

    private interface Operation { void run() throws IOException; }

    private boolean perform(Operation operation, Component success) {
        try {
            operation.run();
            status = success;
            statusColor = SUCCESS_COLOR;
            return true;
        } catch (IOException ex) {
            failure(ex);
            return false;
        }
    }

    private void failure(IOException ex) {
        status = tr("error");
        statusColor = ERROR_COLOR;
        LogUtils.getLogger().warn("Preset operation failed", ex);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int x, int y, float delta) {
        super.extractRenderState(g, x, y, delta);
        g.centeredText(font, title, width / 2, 10, -1);
        if (empty) {
            g.centeredText(font, tr("no_presets"), width / 2, 64, 0xffa0a0a0);
        }
        g.centeredText(font, status, width / 2, height - 39, statusColor);
    }
}
