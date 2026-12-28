package com.example.examplemod.mixin;

import com.example.examplemod.client.glass.GlassLockRenderer;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.LockIconButton;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Tombol kunci difficulty di menu Options punya cara gambar sendiri (bukan AbstractButton biasa),
 * jadi perlu mixin tersendiri.
 */
@Mixin(LockIconButton.class)
public abstract class LockIconButtonMixin {

    @Unique
    private float liquidglass$hover;

    @Inject(method = "renderWidget", at = @At("HEAD"), cancellable = true)
    private void liquidglass$renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float partialTick, CallbackInfo ci) {
        LockIconButton self = (LockIconButton) (Object) this;
        liquidglass$hover = GlassLockRenderer.render(self, graphics, liquidglass$hover);
        ci.cancel(); // lewati gambar tombol vanilla
    }
}
