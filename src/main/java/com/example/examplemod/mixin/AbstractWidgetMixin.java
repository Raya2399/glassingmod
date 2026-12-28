package com.example.examplemod.mixin;

import com.example.examplemod.client.glass.GenericWidgetGlass;
import com.example.examplemod.client.glass.GlassTextFields;
import com.example.examplemod.client.glass.WidgetRegistry;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.EditBox;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Tidak mengubah cara widget digambar. Hanya memberi tahu WidgetRegistry (layar container) dan
 * GenericWidgetGlass (layar lain) kapan sebuah widget mulai dan selesai digambar, supaya tampilan
 * vanilla-nya bisa diganti kaca.
 */
@Mixin(AbstractWidget.class)
public abstract class AbstractWidgetMixin {

    @Inject(method = "render", at = @At("HEAD"), cancellable = true)
    private void liquidglass$before(GuiGraphics graphics, int mouseX, int mouseY, float partialTick, CallbackInfo ci) {
        AbstractWidget self = (AbstractWidget) (Object) this;
        if (self instanceof EditBox box && GlassTextFields.handles(box)) {
            ci.cancel(); // digambar sendiri sebagai pil kaca
            return;
        }
        WidgetRegistry.record(self);          // layar container
        GenericWidgetGlass.before(self, graphics); // layar lain (menu utama, daftar dunia, dst.)
    }

    @Inject(method = "render", at = @At("RETURN"))
    private void liquidglass$after(GuiGraphics graphics, int mouseX, int mouseY, float partialTick, CallbackInfo ci) {
        AbstractWidget self = (AbstractWidget) (Object) this;
        WidgetRegistry.afterRender(self, graphics);
        GenericWidgetGlass.after(self, graphics);
    }
}
