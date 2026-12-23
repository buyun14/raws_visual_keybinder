package com.gmail.rawlxxxviii.visual_keybinder;

import com.gmail.rawlxxxviii.visual_keybinder.config.ClientConfig;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;

@Mod(value = VisualKeybinderMod.MODID, dist = Dist.CLIENT)
public class VisualKeybinderMod {
    public static final String MODID = "visual_keybinder";

    public VisualKeybinderMod(ModContainer container) {
        container.registerConfig(ModConfig.Type.CLIENT, ClientConfig.GENERAL_SPEC, MODID + ".toml");
    }
}
