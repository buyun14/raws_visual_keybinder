package com.gmail.rawlxxxviii.visual_keybinder;

import com.gmail.rawlxxxviii.visual_keybinder.config.ClientConfig;
import com.gmail.rawlxxxviii.visual_keybinder.screen.AlternativeKeybindScreen;
import com.gmail.rawlxxxviii.visual_keybinder.util.FileUtil;
import com.mojang.logging.LogUtils;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.ImageButton;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.components.WidgetSprites;
import net.minecraft.client.gui.screens.options.controls.ControlsScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.ScreenEvent;

import java.io.IOException;

@EventBusSubscriber(modid = VisualKeybinderMod.MODID, value = Dist.CLIENT)
public class ClientEvents {
    private static boolean initialized;
    private static final WidgetSprites BUTTON_SPRITES = new WidgetSprites(
            Identifier.fromNamespaceAndPath(VisualKeybinderMod.MODID, "icon"),
            Identifier.fromNamespaceAndPath(VisualKeybinderMod.MODID, "icon_highlighted"));
    private static final Component BUTTON_TITLE = Component.translatable("vk.title");

    @SubscribeEvent
    public static void onScreenInit(ScreenEvent.Init.Post event) {
        if (!(event.getScreen() instanceof ControlsScreen screen)) return;
        var button = new ControlsButton(b ->
                Minecraft.getInstance().gui.setScreen(new AlternativeKeybindScreen(screen)), BUTTON_TITLE);
        button.reposition(screen);
        button.setTooltip(Tooltip.create(BUTTON_TITLE));
        event.addListener(button);
    }

    /**
     * The Controls screen repositions its own widgets on resize but does not know about the
     * button added through the init event. Re-clamp it every frame so configured offsets can
     * never leave it outside the visible screen after the window shrinks.
     */
    @SubscribeEvent
    public static void onScreenRender(ScreenEvent.Render.Pre event) {
        if (!(event.getScreen() instanceof ControlsScreen screen)) return;
        for (var child : screen.children()) {
            if (child instanceof ControlsButton button) button.reposition(screen);
        }
    }

    @SubscribeEvent
    public static void tick(ClientTickEvent.Post event) {
        var client = Minecraft.getInstance();
        if (!initialized) {
            initialized = true;
            FileUtil.initialize(client.options);
        }
        if (client.player == null || client.gui.screen() != null) return;
        if (KeyBinding.open.consumeClick()) {
            client.gui.setScreen(new AlternativeKeybindScreen(null));
            return;
        }
        for (int i = 0; i < KeyBinding.presets.length; i++) {
            if (!KeyBinding.presets[i].consumeClick()) continue;
            try {
                var names = FileUtil.presets();
                if (i >= names.size()) {
                    client.player.sendOverlayMessage(Component.translatable("vk.missing", i + 1));
                    return;
                }
                String name = names.get(i);
                FileUtil.load(client.options, name);
                client.player.sendOverlayMessage(Component.translatable("vk.loaded", name));
            } catch (IOException ex) {
                LogUtils.getLogger().warn("Cannot switch preset", ex);
                client.player.sendOverlayMessage(Component.translatable("vk.error"));
            }
            return;
        }
    }

    private static final class ControlsButton extends ImageButton {
        ControlsButton(Button.OnPress onPress, Component message) {
            super(27, 20, BUTTON_SPRITES, onPress, message);
        }

        void reposition(ControlsScreen screen) {
            int x = Math.clamp(8 + ClientConfig.menuButtonOffsetX.get(), 0, screen.width - 27);
            int y = Math.clamp(6 + ClientConfig.menuButtonOffsetY.get(), 0, screen.height - 20);
            if (getX() != x || getY() != y) setPosition(x, y);
        }
    }
}
