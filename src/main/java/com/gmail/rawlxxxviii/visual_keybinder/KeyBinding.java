package com.gmail.rawlxxxviii.visual_keybinder;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.resources.Identifier;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.settings.KeyConflictContext;

@EventBusSubscriber(modid = VisualKeybinderMod.MODID, value = Dist.CLIENT)
public class KeyBinding {
    static KeyMapping open;
    static final KeyMapping[] presets = new KeyMapping[5];

    @SubscribeEvent
    public static void register(RegisterKeyMappingsEvent event) {
        var category = new KeyMapping.Category(Identifier.fromNamespaceAndPath(VisualKeybinderMod.MODID, "main"));
        event.registerCategory(category);
        open = new KeyMapping("key.raws_visual_keybinder.open_screen", KeyConflictContext.IN_GAME,
                InputConstants.Type.KEYBOARD, InputConstants.KEY_F10, category);
        event.register(open);
        for (int i = 0; i < presets.length; i++) {
            presets[i] = new KeyMapping("key.raws_visual_keybinder.switch_to_preset_" + (i + 1),
                    KeyConflictContext.IN_GAME, InputConstants.UNKNOWN, category);
            event.register(presets[i]);
        }
    }
}
