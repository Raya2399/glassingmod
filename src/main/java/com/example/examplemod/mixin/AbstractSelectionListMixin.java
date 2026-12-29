package com.example.examplemod.mixin;

import com.example.examplemod.client.glass.GlassScrollbar;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractSelectionList;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** Mengganti gambar scrollbar vanilla. Posisi, klik, dan drag tetap milik vanilla. */
@Mixin(AbstractSelectionList.class)
public abstract class AbstractSelectionListMixin {

    @Redirect(method = "render", require = 0,
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/GuiGraphics;fill(IIIII)V"))
    private void liquidglass$scrollbar(GuiGraphics g, int x1, int y1, int x2, int y2, int color) {
        if (!GlassScrollbar.replace(g, x1, y1, x2, y2, color)) {
            g.fill(x1, y1, x2, y2, color);
        }
    }
}
