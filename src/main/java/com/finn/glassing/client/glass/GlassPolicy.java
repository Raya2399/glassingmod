package com.finn.glassing.client.glass;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;

/**
 * Menentukan di mana efek kaca boleh dipakai. Layar dan widget buatan mod lain sengaja
 * dibiarkan apa adanya, karena tekstur dan tata letaknya tidak bisa ditebak.
 */
public final class GlassPolicy {

    public static final boolean TITLE_SCREEN_GLASS = true;

    private GlassPolicy() {}

    public static boolean supports(Screen screen) {
        return screen != null && isBuiltIn(screen.getClass());
    }

    public static boolean supports(AbstractWidget widget) {
        return supports(Minecraft.getInstance().screen) && isBuiltIn(widget.getClass());
    }

    private static boolean isBuiltIn(Class<?> type) {
        String name = type.getName();
        return name.startsWith("net.minecraft.") || name.startsWith("net.minecraftforge.")
                || name.startsWith("com.mojang.") || name.startsWith("com.finn.glassing.");
    }

    public static boolean isVanillaScreen() {
        return !TITLE_SCREEN_GLASS && Minecraft.getInstance().screen instanceof TitleScreen;
    }
}
