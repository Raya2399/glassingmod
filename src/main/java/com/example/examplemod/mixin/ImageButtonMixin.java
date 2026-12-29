package com.finn.glassing.mixin;

import com.finn.glassing.client.glass.GlassPolicy;
import com.finn.glassing.client.glass.GlassImageButtonRenderer;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.ImageButton;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Tombol ikon di menu utama (bahasa dan aksesibilitas) digambar sebagai lingkaran kaca.
 * Tombol ikon di tempat lain dibiarkan lewat jalur vanilla.
 */
@Mixin(ImageButton.class)
public abstract class ImageButtonMixin {

    @Unique
    private float liquidglass$hover;

    @Inject(method = "renderWidget", at = @At("HEAD"), cancellable = true, require = 0)
    private void liquidglass$renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float partialTick, CallbackInfo ci) {
        ImageButton self = (ImageButton) (Object) this;
        if (!GlassPolicy.supports(self) || !GlassImageButtonRenderer.appliesTo(self)) {
            return;
        }
        liquidglass$hover = GlassImageButtonRenderer.render(self, graphics, liquidglass$hover);
        ci.cancel(); // lewati gambar tombol vanilla
    }
}
