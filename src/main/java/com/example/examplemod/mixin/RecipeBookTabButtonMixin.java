package com.finn.glassing.mixin;

import com.finn.glassing.client.glass.GlassPolicy;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.recipebook.RecipeBookTabButton;
import net.minecraft.client.renderer.entity.ItemRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Memperkecil ikon di tab recipe book (supaya tidak sesak di dalam lingkaran) dan memusatkannya.
 * Vanilla menggeser ikon tab terpilih 2 px ke kiri; di sini geseran itu dibatalkan karena lingkaran
 * kaca semua tab sekarang sejajar.
 *
 * require = 0 dengan deskriptor lengkap: kalau method tidak ditemukan, mixin dilewati dan ikon
 * tetap tampil normal (tidak ada crash).
 */
@Mixin(RecipeBookTabButton.class)
public abstract class RecipeBookTabButtonMixin {

    /** Skala ikon (1.0 = ukuran vanilla 16 px). */
    private static final float ICON_SCALE = 0.78f;

    private static final String RENDER_ICON =
            "renderIcon(Lnet/minecraft/client/gui/GuiGraphics;Lnet/minecraft/client/renderer/entity/ItemRenderer;)V";

    @Inject(method = RENDER_ICON, at = @At("HEAD"), require = 0)
    private void liquidglass$iconBegin(GuiGraphics graphics, ItemRenderer renderer, CallbackInfo ci) {
        RecipeBookTabButton self = (RecipeBookTabButton) (Object) this;
        if (!GlassPolicy.supports(self)) {
            return;
        }
        // pusat lingkaran kaca: kotak 27x27 di (x + 3, y)
        float cx = self.getX() + 3f + 13.5f;
        float cy = self.getY() + 13.5f;
        float compensate = self.isStateTriggered() ? 2f : 0f;

        graphics.pose().pushPose();
        graphics.pose().translate(cx, cy, 0f);
        graphics.pose().scale(ICON_SCALE, ICON_SCALE, 1f);
        graphics.pose().translate(-cx + compensate, -cy, 0f);
    }

    @Inject(method = RENDER_ICON, at = @At("RETURN"), require = 0)
    private void liquidglass$iconEnd(GuiGraphics graphics, ItemRenderer renderer, CallbackInfo ci) {
        if (GlassPolicy.supports((RecipeBookTabButton) (Object) this)) {
            graphics.pose().popPose();
        }
    }
}
