package com.example.examplemod.mixin;

import com.example.examplemod.client.glass.WidgetRegistry;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Tidak mengubah cara tekstur digambar. Hanya memberi tahu WidgetRegistry saat tab dan gagang scrollbar
 * creative inventory (sprite dari tabs.png) digambar, supaya posisinya diketahui dan bisa diganti kaca.
 *
 * require = 0: kalau method blit tidak ditemukan, mixin ini dilewati dan game tetap jalan
 * (tab creative saja yang tidak berubah).
 */
@Mixin(GuiGraphics.class)
public abstract class GuiGraphicsMixin {

    @Inject(method = "blit(Lnet/minecraft/resources/ResourceLocation;IIIIII)V", at = @At("HEAD"), require = 0)
    private void liquidglass$blit(ResourceLocation atlas, int x, int y, int u, int v, int w, int h, CallbackInfo ci) {
        WidgetRegistry.recordBlit(atlas, x, y, u, v, w, h);
    }
}