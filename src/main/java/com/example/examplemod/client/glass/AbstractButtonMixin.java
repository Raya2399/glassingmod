package com.finn.glassing.mixin;

import com.finn.glassing.client.glass.GlassButtonRenderer;
import com.finn.glassing.client.glass.GlassPolicy;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractButton;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(AbstractButton.class)
public abstract class AbstractButtonMixin {

    @Unique
    private float liquidglass$hover;

    @Inject(method = "renderWidget", at = @At("HEAD"), cancellable = true)
    private void liquidglass$renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float partialTick, CallbackInfo ci) {
        AbstractButton self = (AbstractButton) (Object) this;
        if (GlassPolicy.isVanillaScreen() || !GlassPolicy.supports(self)) {
            return; // biarkan tampilan aslinya
        }
        liquidglass$hover = GlassButtonRenderer.render(self, graphics, liquidglass$hover);
        ci.cancel(); // lewati gambar tombol vanilla
    }
}