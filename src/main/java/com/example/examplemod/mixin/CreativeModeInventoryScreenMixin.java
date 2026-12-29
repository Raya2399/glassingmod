package com.example.examplemod.mixin;

import com.example.examplemod.client.glass.GlassTextFields;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Di tab search, judul "Search Items" disembunyikan karena sudah diganti search bar selebar panel. */
@Mixin(CreativeModeInventoryScreen.class)
public abstract class CreativeModeInventoryScreenMixin {

    @Inject(method = "renderLabels", at = @At("HEAD"), cancellable = true, require = 0)
    private void liquidglass$hideSearchTitle(GuiGraphics g, int mouseX, int mouseY, CallbackInfo ci) {
        if (GlassTextFields.hidesTitle((Screen) (Object) this)) {
            ci.cancel();
        }
    }
}
