package com.gmail.rawlxxxviii.visual_keybinder.screen;

import com.gmail.rawlxxxviii.visual_keybinder.KeyBoardLayout;
import com.gmail.rawlxxxviii.visual_keybinder.KeyButton;
import com.gmail.rawlxxxviii.visual_keybinder.config.ClientConfig;
import com.gmail.rawlxxxviii.visual_keybinder.util.BindingIndex;
import com.gmail.rawlxxxviii.visual_keybinder.util.FileUtil;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.client.settings.KeyConflictContext;
import net.neoforged.neoforge.client.settings.KeyModifier;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class AlternativeKeybindScreen extends PagedScreen {
    private static final int FREE = 0xff98a2b3, USED = 0xff91e6b5, CONFLICT = 0xffffae55;
    private final List<KeyBoardLayout> layouts = FileUtil.layouts();
    private BindingIndex index = BindingIndex.of(new KeyMapping[0]);
    private int layoutIndex;
    private InputConstants.Key selected;
    private KeyMapping editing;
    private InputConstants.Key modifier;
    private String name = "", category = "";
    private int listTop;
    private final List<GuiEventListener> resultWidgets = new ArrayList<>();

    public AlternativeKeybindScreen(Screen parent) {
        super(parent, "title");
    }

    private void rebuildIndex() {
        index = BindingIndex.of(minecraft.options.keyMappings);
    }

    @Override
    protected void init() {
        rebuildIndex();
        resultWidgets.clear();
        button(6, 5, 72, tr("presets"), () -> {
            minecraft.gui.setScreen(new PresetsScreen(this));
        });
        button(width - 78, 5, 72, CommonComponents.GUI_DONE, this::onClose);
        int keyboardHeight = Math.clamp(height / 3, 55, 170);
        if (!layouts.isEmpty()) {
            var layout = layouts.get(layoutIndex);
            var layoutLabel = FileUtil.layoutName(layout).copy()
                    .append("  " + (layoutIndex + 1) + "/" + layouts.size())
                    .append("  >");
            button(width / 2 - 76, 5, 152, layoutLabel, () -> {
                layoutIndex = (layoutIndex + 1) % layouts.size();
                selected = null;
                page = 0;
                rebuildWidgets();
            });
            keyboard(layout, keyboardHeight);
        }
        int y = 35 + keyboardHeight;
        int third = (width - 20) / 3;
        input(7, y, third, "name", name, value -> { name = value; filter(); });
        input(11 + third, y, third, "category", category, value -> { category = value; filter(); });
        button(14 + third * 2, y - 1, third, selected == null ? tr("clear") :
                selected.getDisplayName().copy().append(" ×"), () -> {
            if (selected == null) name = category = "";
            selected = null;
            page = 0;
            rebuildWidgets();
        });
        listTop = y + 24;
        rows = Math.max(1, (height - 28 - listTop) / 23);
        refreshRows();
    }

    private void refreshRows() {
        resultWidgets.forEach(this::removeWidget);
        resultWidgets.clear();
        int start = children().size();
        var results = index.bindings().stream().filter(b -> selected == null || BindingIndex.usesKey(b, selected))
                .filter(b -> matches(Component.translatable(b.getName()), name) && matches(b.getCategory().label(), category))
                .toList();
        pager(6, results.size());
        for (int i = 0; i < rows && page * rows + i < results.size(); i++) {
            row(results.get(page * rows + i), listTop + 23 * i);
        }
        if (results.isEmpty()) {
            var message = selected != null && index.bindingsFor(selected).isEmpty() ? tr("free_key") : tr("empty");
            button(6, listTop, width - 12, message, () -> {}).active = false;
        }
        int size = Math.min(112, (width - 125) / 2);
        var resetAll = button(width - 10 - 2 * size, height - 25, size, tr("reset_all"), () -> bulk(true));
        resetAll.active = index.bindings().stream().anyMatch(binding -> !binding.isDefault());
        var unbindAll = button(width - 6 - size, height - 25, size, tr("unbind_all"), () -> bulk(false));
        unbindAll.active = index.bindings().stream().anyMatch(binding -> !binding.isUnbound());
        resultWidgets.addAll(children().subList(start, children().size()));
    }

    private static boolean matches(Component text, String query) {
        return query.isBlank() || text.getString().toLowerCase(Locale.ROOT).contains(query.toLowerCase(Locale.ROOT));
    }

    private void filter() {
        page = 0;
        refreshRows();
    }

    private void keyboard(KeyBoardLayout layout, int area) {
        float scale = Math.min(2f, Math.min((width - 12f) / layout.width(), (float)area / layout.height()));
        float left = (width - layout.width() * scale) / 2;
        float top = 30 + (area - layout.height() * scale) / 2;
        for (var item : layout.keys()) {
            var key = item.key();
            var group = index.bindingsFor(key);
            int color = group.isEmpty() ? FREE : group.stream().anyMatch(index::isConflicting) ? CONFLICT : USED;
            float x = left + (item.x() - layout.left()) * scale;
            float y = top + (item.y() - layout.top()) * scale;
            int w = Math.round(x + item.width() * scale) - Math.round(x);
            int h = Math.round(y + 16 * scale) - Math.round(y);
            if (w < 4 || h < 4) continue;
            var button = addRenderableWidget(new KeyButton(Math.round(x), Math.round(y), w, h,
                    key, color, key.equals(selected), () -> {
                selected = key.equals(selected) ? null : key;
                name = category = "";
                page = 0;
                rebuildWidgets();
            }));
            if (ClientConfig.displayLayoutButtonTooltips.get()) {
                var tip = key.getDisplayName().copy().append(" · ").append(tr(color == FREE ? "free" : color == USED ? "used" : "conflict"));
                for (var mapping : group) {
                    tip.append("\n").append(Component.translatable(mapping.getName()));
                    if (mapping.getKeyModifier() != KeyModifier.NONE || !mapping.getKey().equals(key)) {
                        tip.append(" (").append(mapping.getTranslatedKeyMessage()).append(")");
                    }
                }
                button.setTooltip(Tooltip.create(tip));
            }
        }
    }

    private void row(KeyMapping mapping, int y) {
        int resetWidth = Math.clamp(width / 7, 48, 80);
        int keyWidth = Math.clamp(width / 4, 76, 150);
        int keyX = width - 10 - resetWidth - keyWidth;
        var label = Component.translatable(mapping.getName());
        var tip = mapping.getCategory().label().copy().append("\n").append(label);
        if (ClientConfig.displayConflictContext.get()) {
            var context = mapping.getKeyConflictContext();
            tip.append("\n").append(tr(context == KeyConflictContext.GUI ? "gui" :
                    context == KeyConflictContext.IN_GAME ? "game" : "both"));
        }
        var action = (Runnable) () -> { editing = mapping; modifier = null; };
        var description = addRenderableWidget(new RowLabel(6, y, keyX - 10, 20, label, font));
        description.setTooltip(Tooltip.create(tip));
        var change = button(keyX, y, keyWidth, mapping.getTranslatedKeyMessage(), action);
        if (index.isConflicting(mapping)) change.setLabelTextColor(CONFLICT);
        var reset = button(width - 6 - resetWidth, y, resetWidth, tr("reset"), () -> {
            mapping.setToDefault();
            changed();
        });
        reset.active = !mapping.isDefault();
        boolean resetConflict = index.wouldConflictIfReset(mapping);
        if (resetConflict) reset.setLabelTextColor(CONFLICT);
        if (ClientConfig.displayChangeAndResetButtonTooltips.get()) {
            change.setTooltip(Tooltip.create(tr("change")));
            var resetTip = mapping.getDefaultKeyModifier().getCombinedName(
                    mapping.getDefaultKey(), () -> mapping.getDefaultKey().getDisplayName()).copy();
            if (resetConflict) resetTip.append("\n").append(tr("reset_conflict"));
            reset.setTooltip(Tooltip.create(resetTip));
        }
    }

    private void bulk(boolean reset) {
        confirm(tr(reset ? "confirm_reset" : "confirm_unbind"), () -> {
            for (var mapping : index.bindings()) {
                if (reset) mapping.setToDefault();
                else mapping.setKeyModifierAndCode(KeyModifier.NONE, InputConstants.UNKNOWN);
            }
            changed();
        });
    }

    private void changed() {
        KeyMapping.resetMapping();
        minecraft.options.save();
        rebuildWidgets();
    }

    @Override
    public boolean mouseScrolled(double x, double y, double dx, double dy) {
        return editing != null || super.mouseScrolled(x, y, dx, dy);
    }

    /**
     * Resolves the modifier at the moment a key or mouse button is captured. Prefer the modifier
     * that was pressed during capture, then fall back to the live modifier state so combinations
     * that were already held when capture started are not lost.
     */
    private KeyModifier captureModifier() {
        if (modifier != null) {
            KeyModifier pending = KeyModifier.getKeyModifier(modifier);
            if (pending != KeyModifier.NONE && pending.isActive(null)) return pending;
        }
        var active = KeyModifier.getActiveModifiers();
        return active.isEmpty() ? KeyModifier.NONE : active.getFirst();
    }

    private InputConstants.Key displayedModifier() {
        if (modifier != null && KeyModifier.getKeyModifier(modifier).isActive(null)) return modifier;
        var active = KeyModifier.getActiveModifiers();
        return active.isEmpty() ? null : active.getFirst().codes()[0];
    }

    private void bind(InputConstants.Key key, KeyModifier effectiveModifier) {
        editing.setKeyModifierAndCode(key.equals(InputConstants.UNKNOWN) ? KeyModifier.NONE : effectiveModifier, key);
        editing = null;
        modifier = null;
        changed();
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (editing == null) return super.keyPressed(event);
        var key = InputConstants.getKey(event);
        if (event.isEscape()) {
            bind(InputConstants.UNKNOWN, KeyModifier.NONE);
        } else if (KeyModifier.isKeyCodeModifier(key)) {
            // Wait for release so a single tap binds the modifier itself, while a following
            // key/mouse button becomes a modifier combination.
            modifier = key;
        } else {
            bind(key, captureModifier());
        }
        return true;
    }

    @Override
    public boolean keyReleased(KeyEvent event) {
        if (editing == null) return super.keyReleased(event);
        // Releasing the pending modifier binds it as a normal key, unless another modifier is
        // still held (in which case the user is still composing a combination).
        if (InputConstants.getKey(event).equals(modifier)) {
            if (KeyModifier.getActiveModifiers().isEmpty()) bind(modifier, KeyModifier.NONE);
            else modifier = null;
        }
        return true;
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (editing == null) return super.mouseClicked(event, doubleClick);
        bind(InputConstants.Type.MOUSE.getOrCreate(event.button()), captureModifier());
        return true;
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int x, int y, float delta) {
        super.extractRenderState(g, x, y, delta);
        if (editing != null) {
            g.fill(0, 0, width, height, 0xe0101420);
            var target = Component.translatable(editing.getName());
            var shownModifier = displayedModifier();
            if (shownModifier != null) {
                target = shownModifier.getDisplayName().copy().append(" + ").append(target);
            }
            g.centeredText(font, target, width / 2, height / 2 - 14, USED);
            g.centeredText(font, tr("capture"), width / 2, height / 2 + 4, -1);
        }
    }
}
