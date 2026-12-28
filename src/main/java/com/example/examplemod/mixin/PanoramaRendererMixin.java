package com.example.examplemod.mixin;

import com.example.examplemod.client.glass.GlassWallpaper;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.PanoramaRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Menu utama tidak memakai latar dirt, melainkan panorama. Di sini wallpaper digambar tepat setelah
 * panorama sehingga menutupinya.
 *
 * require = 0 dengan deskriptor lengkap: kalau method tidak ditemukan, mixin dilewati dan menu utama
 * tetap memakai panorama bawaan (tidak crash).
 */
@Mixin(PanoramaRenderer.class)
public abstract class PanoramaRendererMixin {

    @Inject(method = "render(FF)V", at = @At("TAIL"), require = 0)
    private void liquidglass$wallpaper(float deltaT, float alpha, CallbackInfo ci) {
        Minecraft mc = Minecraft.getInstance();
        GuiGraphics graphics = new GuiGraphics(mc, mc.renderBuffers().bufferSource());
        GlassWallpaper.draw(graphics, mc.getWindow().getGuiScaledWidth(), mc.getWindow().getGuiScaledHeight());
        graphics.flush();
    }
}
