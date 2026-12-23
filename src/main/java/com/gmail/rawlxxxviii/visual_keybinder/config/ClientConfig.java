package com.gmail.rawlxxxviii.visual_keybinder.config;

import net.neoforged.neoforge.common.ModConfigSpec;

public class ClientConfig {
    public static final ModConfigSpec GENERAL_SPEC;

    public static final ModConfigSpec.IntValue menuButtonOffsetX;
    public static final ModConfigSpec.IntValue menuButtonOffsetY;
    public static final ModConfigSpec.BooleanValue displayConflictContext;
    public static final ModConfigSpec.BooleanValue displayLayoutButtonTooltips;
    public static final ModConfigSpec.BooleanValue displayChangeAndResetButtonTooltips;

    static {
        ModConfigSpec.Builder builder = new ModConfigSpec.Builder();

        builder.push("Preferences");
        displayConflictContext = builder
                .comment("Show whether a binding works in menus, in game, or both. Displayed in binding tooltips.")
                .define("display_conflict_context", false);
        displayLayoutButtonTooltips = builder
                .comment("Show tooltips on the visual keyboard and mouse keys.")
                .define("display_layout_button_tooltip", true);
        displayChangeAndResetButtonTooltips = builder
                .comment("Show tooltips on the change and reset buttons.")
                .define("display_button_tooltip", true);

        menuButtonOffsetX = builder
                .comment("Horizontal offset of the Visual Keybinder button on the Controls screen.")
                .defineInRange("menu_button_offset_x", 0, -10000, 10000);
        menuButtonOffsetY = builder
                .comment("Vertical offset of the Visual Keybinder button on the Controls screen.")
                .defineInRange("menu_button_offset_y", 0, -10000, 10000);

        builder.pop();
        GENERAL_SPEC = builder.build();

    }
}
