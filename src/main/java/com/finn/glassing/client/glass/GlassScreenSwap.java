package com.finn.glassing.client.glass;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.BeaconScreen;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ScreenEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Mengganti layar vanilla dengan versi desain liquid glass saat dibuka. */
@Mod.EventBusSubscriber(modid = LiquidGlassShaders.MODID, value = Dist.CLIENT)
public final class GlassScreenSwap {

    private GlassScreenSwap() {}

    @SubscribeEvent
    public static void onOpening(ScreenEvent.Opening event) {
        Minecraft mc = Minecraft.getInstance();
        // shader gagal dimuat: biarkan beacon vanilla
        if (event.getNewScreen() instanceof BeaconScreen screen && screen.getClass() == BeaconScreen.class && mc.player != null
                && LiquidGlassShaders.get() != null && GlassContainerScreens.shaderReady()) {
            event.setNewScreen(new GlassBeaconScreen(screen.getMenu(), mc.player.getInventory(), screen.getTitle()));
        }
    }
}
