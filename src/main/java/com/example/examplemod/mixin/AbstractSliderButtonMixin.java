package com.finn.glassing.mixin;

import com.finn.glassing.client.glass.GlassPolicy;
import com.finn.glassing.client.glass.GlassSliderRenderer;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractSliderButton;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(AbstractSliderButton.class)
public abstract class AbstractSliderButtonMixin {

    @Shadow
    protected double value;

    @Unique
    private float liquidglass$hover;

    @Inject(method = "renderWidget", at = @At("HEAD"), cancellable = true)
    private void liquidglass$renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float partialTick, CallbackInfo ci) {
        AbstractSliderButton self = (AbstractSliderButton) (Object) this;
        if (!GlassPolicy.supports(self)) {
            return;
        }
        liquidglass$hover = GlassSliderRenderer.render(self, this.value, graphics, liquidglass$hover);
        ci.cancel(); // lewati gambar slider vanilla
    }
}